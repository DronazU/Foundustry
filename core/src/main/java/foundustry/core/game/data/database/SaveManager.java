package foundustry.core.game.data.database;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import foundustry.core.Vars;
import foundustry.log.Log;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.recipe.Recipe;
import foundustry.ui.game.Hotbar;
import foundustry.world.Building;
import foundustry.world.Chunk;
import foundustry.world.Tile;
import foundustry.world.WorldGenerationSettings;
import foundustry.world.contentRegister.Blocks;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.logistics.ConveyorItem;
import foundustry.world.contentType.block.logistics.Router;
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.player.inventory.CraftingEntry;
import foundustry.world.player.inventory.CraftingQueue;
import foundustry.world.player.inventory.Inventory;
import org.bson.Document;

import java.util.*;

import static com.mongodb.client.model.Filters.eq;

public class SaveManager implements AutoCloseable {

    private static final String CONNECTION_URI = "mongodb://localhost:27017";
    private static final String DATABASE_NAME = "Foundustry";
    private static final String COLLECTION_NAME = "saves";
    private static final String PLAYER_ID = "player";

    private final MongoClient client;
    private final MongoCollection<Document> saves;
    private final MongoCollection<Document> worlds;
    private final MongoCollection<Document> chunks;

    public SaveManager() {
        client = MongoClients.create(CONNECTION_URI);

        var database = client.getDatabase(DATABASE_NAME);

        saves = database.getCollection(COLLECTION_NAME);
        worlds = database.getCollection("worlds");
        chunks = database.getCollection("chunks");

        Log.info("SaveManager initialized");
    }

    public static class WorldData {
        public final String id;
        public final float seed;
        public final WorldGenerationSettings settings;

        public WorldData(String id, float seed, WorldGenerationSettings settings) {
            this.id = id;
            this.seed = seed;
            this.settings = settings;
        }
    }

    public static class PlayerData {
        public boolean hasPosition;
        public float x;
        public float y;

        public boolean hasInventory;
        public final Map<Item, Integer> inventory = new LinkedHashMap<>();

        public boolean hasHotbar;
        public final List<Item> hotbar = new ArrayList<>();
        public int selectedHotbarSlot;

        public Item cursorItem;
        public int cursorAmount;

        public boolean hasCraftingQueue;
        public final List<CraftingEntry> craftingQueue = new ArrayList<>();
        public float craftingRemainingTime;
    }

    public WorldData loadWorld() {
        try {
            Document document = worlds.find(eq("_id", "active")).first();

            if (document == null) {
                return null;
            }

            String id = document.getString("worldId");
            Number seed = document.get("seed", Number.class);

            if (id == null || seed == null) {
                Log.warn("Saved world is invalid");
                return null;
            }

            float oreFrequency = document.get("oreFrequency", Number.class) != null
                    ? document.get("oreFrequency", Number.class).floatValue()
                    : 1f;

            float oreVeinSize = document.get("oreVeinSize", Number.class) != null
                    ? document.get("oreVeinSize", Number.class).floatValue()
                    : 1f;

            WorldGenerationSettings settings = new WorldGenerationSettings(
                    oreFrequency,
                    oreVeinSize
            );

            Log.info("World loaded: " + id);

            return new WorldData(id, seed.floatValue(), settings);

        } catch (Exception e) {
            Log.errExc("Failed to load world: " + e.getMessage());
            return null;
        }
    }

    public boolean hasWorld() {
        return loadWorld() != null;
    }

    public WorldData createWorld(float seed) {
        return createWorld(seed, new WorldGenerationSettings());
    }

    public WorldData createWorld(float seed, WorldGenerationSettings settings) {
        WorldData world = new WorldData(
                UUID.randomUUID().toString(),
                seed,
                settings
        );

        try {
            Document document = new Document("_id", "active")
                    .append("worldId", world.id)
                    .append("seed", world.seed)
                    .append("oreFrequency", settings.oreFrequency)
                    .append("oreVeinSize", settings.oreVeinSize);

            worlds.replaceOne(
                    eq("_id", "active"),
                    document,
                    new ReplaceOptions().upsert(true)
            );

            saves.deleteOne(eq("playerId", PLAYER_ID));

            Log.info("World created: " + world.id);

        } catch (Exception e) {
            Log.errExc("Failed to create world: " + e.getMessage());
        }

        return world;
    }

    public boolean saveChunk(Chunk chunk, String worldId) {
        try {
            List<Document> blockData = new ArrayList<>();
            Map<Long, Building> buildings = new LinkedHashMap<>();

            for (int x = 0; x < Chunk.SIZE; x++) {
                for (int y = 0; y < Chunk.SIZE; y++) {
                    Tile tile = chunk.tiles[x][y];

                    if (tile == null || tile.build == null) {
                        continue;
                    }

                    Building building = tile.build;
                    long key = buildingKey(building.tileX, building.tileY);

                    buildings.putIfAbsent(key, building);

                    blockData.add(
                            new Document("x", x)
                                    .append("y", y)
                                    .append("anchorX", building.tileX)
                                    .append("anchorY", building.tileY)
                                    .append("block", building.block.name)
                                    .append("rotation", building.rotation)
                                    .append("flipX", building.flipX)
                    );
                }
            }

            List<Document> buildingData = new ArrayList<>();

            for (Building building : buildings.values()) {
                buildingData.add(serializeBuilding(building));
            }

            List<Document> tileData = new ArrayList<>();

            for (int x = 0; x < Chunk.SIZE; x++) {
                for (int y = 0; y < Chunk.SIZE; y++) {
                    Tile tile = chunk.tiles[x][y];

                    if (tile == null) {
                        continue;
                    }

                    boolean hasOre = tile.ore != null;
                    boolean hasItems = tile.conveyorItems.size > 0;

                    if (!hasOre && !hasItems) {
                        continue;
                    }

                    Document data = new Document("x", x).append("y", y);

                    if (hasOre) {
                        data.append("oreAmount", tile.ore.amount);
                    }

                    if (hasItems) {
                        List<Document> items = new ArrayList<>();

                        for (ConveyorItem conveyorItem : tile.conveyorItems) {
                            if (conveyorItem == null || conveyorItem.item == null) {
                                continue;
                            }

                            items.add(
                                    new Document("item", conveyorItem.item.name)
                                            .append("position", conveyorItem.position)
                            );
                        }

                        data.append("items", items);
                    }

                    tileData.add(data);
                }
            }

            String chunkId = worldId + ":" + chunk.x + ":" + chunk.y;

            Document document = new Document("chunkId", chunkId)
                    .append("worldId", worldId)
                    .append("chunkX", chunk.x)
                    .append("chunkY", chunk.y)
                    .append("blocks", blockData)
                    .append("buildings", buildingData)
                    .append("tiles", tileData);

            chunks.replaceOne(
                    eq("chunkId", chunkId),
                    document,
                    new ReplaceOptions().upsert(true)
            );

            return true;

        } catch (Exception e) {
            Log.errExc("Failed to save chunk: " + e.getMessage());
            return false;
        }
    }

    public void loadChunk(
            Chunk chunk,
            String worldId,
            Map<Long, Building> buildingCache
    ) {
        try {
            String chunkId = worldId + ":" + chunk.x + ":" + chunk.y;

            Document document = chunks.find(
                    eq("chunkId", chunkId)
            ).first();

            if (document == null) {
                return;
            }

            List<Document> buildingData = document.getList(
                    "buildings",
                    Document.class
            );

            if (buildingData != null) {
                for (Document data : buildingData) {
                    if (data == null) {
                        continue;
                    }

                    int anchorX = data.getInteger("anchorX", 0);
                    int anchorY = data.getInteger("anchorY", 0);
                    Block block = findBlock(data.getString("block"));

                    if (block == null) {
                        continue;
                    }

                    long key = buildingKey(anchorX, anchorY);

                    if (buildingCache.containsKey(key)) {
                        continue;
                    }

                    int rotation = data.getInteger("rotation", 0);
                    boolean flipX = data.getBoolean("flipX", false);

                    Building building = new Building(
                            block,
                            anchorX,
                            anchorY,
                            rotation,
                            flipX
                    );

                    applyBuildingState(building, data);
                    buildingCache.put(key, building);
                }
            }

            List<Document> blockData = document.getList(
                    "blocks",
                    Document.class
            );

            if (blockData != null) {
                for (Document data : blockData) {
                    if (data == null) {
                        continue;
                    }

                    int x = data.getInteger("x", -1);
                    int y = data.getInteger("y", -1);

                    if (x < 0 || x >= Chunk.SIZE || y < 0 || y >= Chunk.SIZE) {
                        continue;
                    }

                    Block block = findBlock(data.getString("block"));

                    if (block == null) {
                        continue;
                    }

                    int anchorX = data.getInteger(
                            "anchorX",
                            chunk.x * Chunk.SIZE + x
                    );

                    int anchorY = data.getInteger(
                            "anchorY",
                            chunk.y * Chunk.SIZE + y
                    );

                    long key = buildingKey(anchorX, anchorY);
                    Building building = buildingCache.get(key);

                    if (building == null) {
                        int rotation = data.getInteger("rotation", 0);
                        boolean flipX = data.getBoolean("flipX", false);

                        building = new Building(
                                block,
                                anchorX,
                                anchorY,
                                rotation,
                                flipX
                        );

                        buildingCache.put(key, building);
                    }

                    Tile tile = chunk.tiles[x][y];

                    if (tile != null) {
                        tile.build = building;
                    }
                }
            }

            List<Document> tileData = document.getList(
                    "tiles",
                    Document.class
            );

            if (tileData != null) {
                for (Document data : tileData) {
                    if (data == null) {
                        continue;
                    }

                    int x = data.getInteger("x", -1);
                    int y = data.getInteger("y", -1);

                    if (x < 0 || x >= Chunk.SIZE || y < 0 || y >= Chunk.SIZE) {
                        continue;
                    }

                    Tile tile = chunk.tiles[x][y];

                    if (tile == null) {
                        continue;
                    }

                    Number oreAmount = data.get("oreAmount", Number.class);

                    if (oreAmount != null && tile.ore != null) {
                        tile.ore.amount = oreAmount.intValue();
                    }

                    List<Document> items = data.getList("items", Document.class);

                    if (items == null || tile.build == null
                            || !(tile.build.block instanceof Conveyor)) {
                        continue;
                    }

                    tile.conveyorItems.clear();

                    for (Document itemData : items) {
                        if (itemData == null) {
                            continue;
                        }

                        Item item = findItem(itemData.getString("item"));

                        if (item == null) {
                            continue;
                        }

                        float position = getFloat(itemData, "position", 0f);
                        tile.conveyorItems.add(new ConveyorItem(item, position));
                    }
                }
            }

        } catch (Exception e) {
            Log.errExc("Failed to load chunk: " + e.getMessage());
        }
    }

    private Document serializeBuilding(Building building) {
        Document document = new Document("anchorX", building.tileX)
                .append("anchorY", building.tileY)
                .append("block", building.block.name)
                .append("rotation", building.rotation)
                .append("flipX", building.flipX)
                .append("input", inventoryToDocument(building.inputInventory))
                .append("fuel", inventoryToDocument(building.fuelInventory))
                .append("output", inventoryToDocument(building.outputInventory))
                .append("currentFuel", building.currentFuel == null
                        ? ""
                        : building.currentFuel.name)
                .append("fuelEnergy", building.fuelEnergy)
                .append("craftProgress", building.craftProgress)
                .append("isCrafting", building.isCrafting)
                .append("animationTime", building.animationTime)
                .append("health", building.health)
                .append("recipe", building.currentRecipe == null
                        ? ""
                        : building.currentRecipe.displayName);

        if (building.blockData instanceof Drill.DrillState state) {
            document.append("drillProgress", state.drillProgress)
                    .append("drillRotation", state.rotatorRotation);
        }

        if (building.blockData instanceof Router.RouterState state) {
            List<Document> items = new ArrayList<>();

            for (Router.BufferedItem buffered : state.items) {
                if (buffered == null || buffered.item == null) {
                    continue;
                }

                items.add(
                        new Document("item", buffered.item.name)
                                .append("sourceSide", buffered.sourceSide)
                );
            }

            document.append("routerNextSide", state.nextSide)
                    .append("routerItems", items);
        }

        return document;
    }

    private void applyBuildingState(Building building, Document document) {
        applyInventory(
                building.inputInventory,
                document.get("input", Document.class)
        );
        applyInventory(
                building.fuelInventory,
                document.get("fuel", Document.class)
        );
        applyInventory(
                building.outputInventory,
                document.get("output", Document.class)
        );

        String fuelName = document.getString("currentFuel");
        building.currentFuel = fuelName == null || fuelName.isEmpty()
                ? null
                : findItem(fuelName);
        building.fuelEnergy = getFloat(document, "fuelEnergy", 0f);
        building.craftProgress = getFloat(document, "craftProgress", 0f);
        building.isCrafting = document.getBoolean("isCrafting", false);
        building.animationTime = getFloat(document, "animationTime", 0f);
        building.health = getFloat(
                document,
                "health",
                building.block.maxHealth
        );
        if (building.health <= 0f) {
            building.health = building.block.maxHealth;
        }

        String recipeName = document.getString("recipe");

        if (recipeName != null && !recipeName.isEmpty()) {
            building.currentRecipe = findRecipe(recipeName);
        }

        if (building.block instanceof Drill) {
            Drill.DrillState state = new Drill.DrillState();
            state.drillProgress = getFloat(document, "drillProgress", 0f);
            state.rotatorRotation = getFloat(document, "drillRotation", 0f);
            building.blockData = state;
        } else if (building.block instanceof Router) {
            Router.RouterState state = new Router.RouterState();
            state.nextSide = getInt(document, "routerNextSide", 0);

            List<Document> items = document.getList("routerItems", Document.class);

            if (items != null) {
                for (Document itemData : items) {
                    if (itemData == null) {
                        continue;
                    }

                    Item item = findItem(itemData.getString("item"));

                    if (item != null) {
                        state.items.add(new Router.BufferedItem(
                                item,
                                getInt(itemData, "sourceSide", 0)
                        ));
                    }
                }
            }

            building.blockData = state;
        }
    }

    private Document inventoryToDocument(Inventory inventory) {
        Document document = new Document();

        if (inventory == null) {
            return document;
        }

        for (Map.Entry<Item, Integer> entry : inventory.getItems().entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null
                    || entry.getValue() <= 0) {
                continue;
            }

            document.append(entry.getKey().name, entry.getValue());
        }

        return document;
    }

    private void applyInventory(Inventory inventory, Document document) {
        if (inventory == null || document == null) {
            return;
        }

        for (String itemName : document.keySet()) {
            Item item = findItem(itemName);
            Number amount = document.get(itemName, Number.class);

            if (item != null && amount != null && amount.intValue() > 0) {
                inventory.add(item, amount.intValue());
            }
        }
    }

    private Block findBlock(String name) {
        if (name == null) {
            return null;
        }

        if ("conveyor_corner".equals(name)) {
            return Blocks.conveyor;
        }

        for (Block block : Vars.blocks) {
            if (block.name.equals(name)) {
                return block;
            }
        }

        return null;
    }

    private Item findItem(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }

        for (Item item : Vars.items) {
            if (item.name.equals(name)) {
                return item;
            }
        }

        return null;
    }

    private Recipe findRecipe(String displayName) {
        if (displayName == null || displayName.isEmpty()) {
            return null;
        }

        for (Recipe recipe : Vars.recipes) {
            if (displayName.equals(recipe.displayName)) {
                return recipe;
            }
        }

        return null;
    }

    private static long buildingKey(int x, int y) {
        return ((long) x << 32) | (y & 0xffffffffL);
    }

    private static int getInt(Document document, String key, int defaultValue) {
        Number number = document.get(key, Number.class);
        return number == null ? defaultValue : number.intValue();
    }

    private static float getFloat(
            Document document,
            String key,
            float defaultValue
    ) {
        Number number = document.get(key, Number.class);
        return number == null ? defaultValue : number.floatValue();
    }

    public boolean savePlayer(
            String worldId,
            float x,
            float y,
            Inventory inventory,
            Hotbar hotbar,
            Item cursorItem,
            int cursorAmount,
            CraftingQueue craftingQueue
    ) {
        try {
            List<Document> inventoryData = new ArrayList<>();

            if (inventory != null) {
                for (Map.Entry<Item, Integer> entry
                        : inventory.getItems().entrySet()) {
                    if (entry.getKey() == null || entry.getValue() == null
                            || entry.getValue() <= 0) {
                        continue;
                    }

                    inventoryData.add(
                            new Document("item", entry.getKey().name)
                                    .append("amount", entry.getValue())
                    );
                }
            }

            List<String> hotbarData = new ArrayList<>();

            if (hotbar != null) {
                for (int i = 0; i < Hotbar.SLOT_COUNT; i++) {
                    Item item = hotbar.getItem(i);
                    hotbarData.add(item == null ? "" : item.name);
                }
            }

            List<Document> craftingData = new ArrayList<>();
            float craftingRemainingTime = 0f;

            if (craftingQueue != null) {
                craftingRemainingTime = craftingQueue.getRemainingTime();

                for (CraftingEntry entry : craftingQueue.getEntries()) {
                    if (entry == null || entry.item == null
                            || entry.amount <= 0) {
                        continue;
                    }

                    craftingData.add(
                            new Document("item", entry.item.name)
                                    .append("amount", entry.amount)
                    );
                }
            }

            Document document = new Document("playerId", PLAYER_ID)
                    .append("worldId", worldId == null ? "" : worldId)
                    .append("x", x)
                    .append("y", y)
                    .append("inventory", inventoryData)
                    .append("hotbar", hotbarData)
                    .append(
                            "selectedHotbarSlot",
                            hotbar == null ? 0 : hotbar.getSelectedSlot()
                    )
                    .append(
                            "cursorItem",
                            cursorItem == null ? "" : cursorItem.name
                    )
                    .append("cursorAmount", Math.max(0, cursorAmount))
                    .append("craftingQueue", craftingData)
                    .append("craftingRemainingTime", craftingRemainingTime);

            saves.replaceOne(
                    eq("playerId", PLAYER_ID),
                    document,
                    new ReplaceOptions().upsert(true)
            );

            Log.info("Player state saved: x=" + x + ", y=" + y);

            return true;

        } catch (Exception e) {
            Log.errExc("Failed to save player state: " + e.getMessage());
            return false;
        }
    }

    public PlayerData loadPlayer(String worldId) {
        try {
            Document document = saves.find(
                    eq("playerId", PLAYER_ID)
            ).first();

            if (document == null) {
                Log.info("No saved player state found");
                return null;
            }

            String savedWorldId = document.getString("worldId");

            if (savedWorldId != null && !savedWorldId.isEmpty()
                    && worldId != null && !savedWorldId.equals(worldId)) {
                Log.info("Saved player state belongs to another world");
                return null;
            }

            PlayerData data = new PlayerData();

            Number x = document.get("x", Number.class);
            Number y = document.get("y", Number.class);

            if (x != null && y != null) {
                data.hasPosition = true;
                data.x = x.floatValue();
                data.y = y.floatValue();
            }

            List<Document> inventoryData = document.getList(
                    "inventory",
                    Document.class
            );

            if (inventoryData != null) {
                data.hasInventory = true;

                for (Document row : inventoryData) {
                    if (row == null) {
                        continue;
                    }

                    Item item = findItem(row.getString("item"));
                    int amount = getInt(row, "amount", 0);

                    if (item != null && amount > 0) {
                        data.inventory.merge(item, amount, Integer::sum);
                    }
                }
            }

            List<String> hotbarData = document.getList("hotbar", String.class);

            if (hotbarData != null) {
                data.hasHotbar = true;

                for (String name : hotbarData) {
                    data.hotbar.add(
                            name == null || name.isEmpty()
                                    ? null
                                    : findItem(name)
                    );
                }
            }

            data.selectedHotbarSlot = getInt(
                    document,
                    "selectedHotbarSlot",
                    0
            );
            data.cursorItem = findItem(document.getString("cursorItem"));
            data.cursorAmount = Math.max(
                    0,
                    getInt(document, "cursorAmount", 0)
            );

            List<Document> craftingData = document.getList(
                    "craftingQueue",
                    Document.class
            );

            if (craftingData != null) {
                data.hasCraftingQueue = true;

                for (Document row : craftingData) {
                    if (row == null) {
                        continue;
                    }

                    Item item = findItem(row.getString("item"));
                    int amount = getInt(row, "amount", 0);

                    if (item != null && amount > 0) {
                        data.craftingQueue.add(new CraftingEntry(item, amount));
                    }
                }
            }

            data.craftingRemainingTime = Math.max(
                    0f,
                    getFloat(document, "craftingRemainingTime", 0f)
            );

            Log.info("Player state loaded: x=" + data.x + ", y=" + data.y);

            return data;

        } catch (Exception e) {
            Log.errExc("Failed to load player state: " + e.getMessage());
            return null;
        }
    }

    @Override
    public void close() {
        client.close();
        Log.info("SaveManager closed");
    }
}
