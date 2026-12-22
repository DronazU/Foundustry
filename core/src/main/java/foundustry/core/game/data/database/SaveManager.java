package foundustry.core.game.data.database;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import foundustry.core.Vars;
import foundustry.core.game.data.GameFiles;
import foundustry.log.Log;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.recipe.Recipe;
import foundustry.ui.game.Hotbar;
import foundustry.world.Building;
import foundustry.world.Chunk;
import foundustry.world.GameMode;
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

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SaveManager implements AutoCloseable {

    private static final String WORLD_FILE = "world.json"; /* Active world metadata file */
    private static final String PLAYER_FILE = "player.json"; /* Saved player state file */
    private static final String CHUNKS_DIRECTORY = "chunks"; /* Directory for saved chunk files */

    private final Path savesDirectory; /* Root directory for all local saves */

    public SaveManager() {
        savesDirectory = GameFiles.SAVES.toPath();
        createDirectories(savesDirectory);
        createDirectories(savesDirectory.resolve(CHUNKS_DIRECTORY));
        Log.info("SaveManager initialized: " + savesDirectory.toAbsolutePath());
    }

    public static class WorldData {
        public final String id; /* World identifier used by chunks and player save */
        public final float seed; /* World generation seed */
        public final WorldGenerationSettings settings; /* World generation settings */

        public WorldData(String id, float seed, WorldGenerationSettings settings) {
            this.id = id;
            this.seed = seed;
            this.settings = settings;
        }
    }

    public static class PlayerData {
        public boolean hasPosition; /* True if saved position was present */
        public float x; /* Saved player X in pixels */
        public float y; /* Saved player Y in pixels */

        public boolean hasInventory; /* True if saved inventory was present */
        public final Map<Item, Integer> inventory = new LinkedHashMap<>(); /* Saved inventory contents */

        public boolean hasHotbar; /* True if saved hotbar was present */
        public final List<Item> hotbar = new ArrayList<>(); /* Saved hotbar slots */
        public int selectedHotbarSlot; /* Saved selected hotbar slot */

        public Item cursorItem; /* Item held on the cursor */
        public int cursorAmount; /* Amount held on the cursor */

        public boolean hasCraftingQueue; /* True if saved crafting queue was present */
        public final List<CraftingEntry> craftingQueue = new ArrayList<>(); /* Saved crafting queue */
        public float craftingRemainingTime; /* Remaining crafting time in seconds */
    }

    // Reads the active world metadata from the local save directory.
    public WorldData loadWorld() {
        Path path = savesDirectory.resolve(WORLD_FILE);

        if (!Files.isRegularFile(path)) {
            return null;
        }

        try {
            JsonValue document = readJson(path);

            if (document == null || !document.isObject()) {
                return null;
            }

            String id = getString(document, "worldId", null);
            JsonValue seedValue = document.get("seed");

            if (id == null || id.isEmpty() || seedValue == null
                    || !seedValue.isNumber()) {
                Log.warn("Saved world is invalid");
                return null;
            }

            float oreFrequency = getFloat(document, "oreFrequency", 1f);
            float oreVeinSize = getFloat(document, "oreVeinSize", 1f);
            GameMode gameMode = GameMode.fromName(
                    getString(document, "gameMode", GameMode.NORMAL.name())
            );

            WorldGenerationSettings settings = new WorldGenerationSettings(
                    oreFrequency,
                    oreVeinSize,
                    gameMode
            );

            Log.info("World loaded: " + id);

            return new WorldData(id, seedValue.asFloat(), settings);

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

    // Creates local world metadata and clears the previous player state.
    public WorldData createWorld(float seed, WorldGenerationSettings settings) {
        WorldData world = new WorldData(
                UUID.randomUUID().toString(),
                seed,
                settings
        );

        try {
            JsonValue document = object();
            putString(document, "worldId", world.id);
            putFloat(document, "seed", world.seed);
            putFloat(document, "oreFrequency", settings.oreFrequency);
            putFloat(document, "oreVeinSize", settings.oreVeinSize);
            putString(document, "gameMode", settings.gameMode.name());

            writeJson(savesDirectory.resolve(WORLD_FILE), document);
            Files.deleteIfExists(savesDirectory.resolve(PLAYER_FILE));

            Log.info("World created: " + world.id);

        } catch (Exception e) {
            Log.errExc("Failed to create world: " + e.getMessage());
        }

        return world;
    }

    // Saves buildings, tiles and conveyor contents of a single chunk locally.
    public boolean saveChunk(Chunk chunk, String worldId) {
        try {
            JsonValue blocks = array();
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

                    JsonValue blockData = object();
                    putInt(blockData, "x", x);
                    putInt(blockData, "y", y);
                    putInt(blockData, "anchorX", building.tileX);
                    putInt(blockData, "anchorY", building.tileY);
                    putString(blockData, "block", building.block.name);
                    putInt(blockData, "rotation", building.rotation);
                    putBoolean(blockData, "flipX", building.flipX);
                    blocks.addChild(blockData);
                }
            }

            JsonValue buildingData = array();

            for (Building building : buildings.values()) {
                buildingData.addChild(serializeBuilding(building));
            }

            JsonValue tiles = array();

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

                    JsonValue tileData = object();
                    putInt(tileData, "x", x);
                    putInt(tileData, "y", y);

                    if (hasOre) {
                        putInt(tileData, "oreAmount", tile.ore.amount);
                    }

                    if (hasItems) {
                        JsonValue items = array();

                        for (ConveyorItem conveyorItem : tile.conveyorItems) {
                            if (conveyorItem == null || conveyorItem.item == null) {
                                continue;
                            }

                            JsonValue itemData = object();
                            putString(itemData, "item", conveyorItem.item.name);
                            putFloat(itemData, "position", conveyorItem.position);
                            items.addChild(itemData);
                        }

                        tileData.addChild("items", items);
                    }

                    tiles.addChild(tileData);
                }
            }

            JsonValue document = object();
            putString(document, "worldId", worldId);
            putInt(document, "chunkX", chunk.x);
            putInt(document, "chunkY", chunk.y);
            document.addChild("blocks", blocks);
            document.addChild("buildings", buildingData);
            document.addChild("tiles", tiles);

            writeJson(chunkPath(worldId, chunk.x, chunk.y), document);

            return true;

        } catch (Exception e) {
            Log.errExc("Failed to save chunk: " + e.getMessage());
            return false;
        }
    }

    // Restores saved buildings, tiles and conveyor contents into a generated chunk.
    public void loadChunk(
            Chunk chunk,
            String worldId,
            Map<Long, Building> buildingCache
    ) {
        try {
            Path path = chunkPath(worldId, chunk.x, chunk.y);

            if (!Files.isRegularFile(path)) {
                return;
            }

            JsonValue document = readJson(path);

            if (document == null || !document.isObject()) {
                return;
            }

            JsonValue buildingData = document.get("buildings");

            if (buildingData != null && buildingData.isArray()) {
                for (JsonValue data = buildingData.child; data != null; data = data.next) {
                    if (data == null || !data.isObject()) {
                        continue;
                    }

                    int anchorX = getInt(data, "anchorX", 0);
                    int anchorY = getInt(data, "anchorY", 0);
                    Block block = findBlock(getString(data, "block", null));

                    if (block == null) {
                        continue;
                    }

                    long key = buildingKey(anchorX, anchorY);

                    if (buildingCache.containsKey(key)) {
                        continue;
                    }

                    int rotation = getInt(data, "rotation", 0);
                    boolean flipX = getBoolean(data, "flipX", false);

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

            JsonValue blockData = document.get("blocks");

            if (blockData != null && blockData.isArray()) {
                for (JsonValue data = blockData.child; data != null; data = data.next) {
                    if (data == null || !data.isObject()) {
                        continue;
                    }

                    int x = getInt(data, "x", -1);
                    int y = getInt(data, "y", -1);

                    if (x < 0 || x >= Chunk.SIZE || y < 0 || y >= Chunk.SIZE) {
                        continue;
                    }

                    Block block = findBlock(getString(data, "block", null));

                    if (block == null) {
                        continue;
                    }

                    int anchorX = getInt(
                            data,
                            "anchorX",
                            chunk.x * Chunk.SIZE + x
                    );

                    int anchorY = getInt(
                            data,
                            "anchorY",
                            chunk.y * Chunk.SIZE + y
                    );

                    long key = buildingKey(anchorX, anchorY);
                    Building building = buildingCache.get(key);

                    if (building == null) {
                        int rotation = getInt(data, "rotation", 0);
                        boolean flipX = getBoolean(data, "flipX", false);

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

            JsonValue tileData = document.get("tiles");

            if (tileData != null && tileData.isArray()) {
                for (JsonValue data = tileData.child; data != null; data = data.next) {
                    if (data == null || !data.isObject()) {
                        continue;
                    }

                    int x = getInt(data, "x", -1);
                    int y = getInt(data, "y", -1);

                    if (x < 0 || x >= Chunk.SIZE || y < 0 || y >= Chunk.SIZE) {
                        continue;
                    }

                    Tile tile = chunk.tiles[x][y];

                    if (tile == null) {
                        continue;
                    }

                    JsonValue oreAmount = data.get("oreAmount");

                    if (oreAmount != null && oreAmount.isNumber()
                            && tile.ore != null) {
                        tile.ore.amount = oreAmount.asInt();
                    }

                    JsonValue items = data.get("items");

                    if (items == null || !items.isArray()
                            || tile.build == null
                            || !(tile.build.block instanceof Conveyor)) {
                        continue;
                    }

                    tile.conveyorItems.clear();

                    for (JsonValue itemData = items.child; itemData != null; itemData = itemData.next) {
                        if (itemData == null || !itemData.isObject()) {
                            continue;
                        }

                        Item item = findItem(getString(itemData, "item", null));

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

    // Converts a building and its inventories/runtime state into JSON.
    private JsonValue serializeBuilding(Building building) {
        JsonValue document = object();
        putInt(document, "anchorX", building.tileX);
        putInt(document, "anchorY", building.tileY);
        putString(document, "block", building.block.name);
        putInt(document, "rotation", building.rotation);
        putBoolean(document, "flipX", building.flipX);
        document.addChild("input", inventoryToJson(building.inputInventory));
        document.addChild("fuel", inventoryToJson(building.fuelInventory));
        document.addChild("output", inventoryToJson(building.outputInventory));
        putString(
                document,
                "currentFuel",
                building.currentFuel == null ? "" : building.currentFuel.name
        );
        putFloat(document, "fuelEnergy", building.fuelEnergy);
        putFloat(document, "craftProgress", building.craftProgress);
        putBoolean(document, "isCrafting", building.isCrafting);
        putFloat(document, "animationTime", building.animationTime);
        putFloat(document, "health", building.health);
        putString(
                document,
                "recipe",
                building.currentRecipe == null
                        ? ""
                        : building.currentRecipe.displayName
        );

        if (building.blockData instanceof Drill.DrillState state) {
            putFloat(document, "drillProgress", state.drillProgress);
            putFloat(document, "drillRotation", state.rotatorRotation);
        }

        if (building.blockData instanceof Router.RouterState state) {
            JsonValue items = array();

            for (Router.BufferedItem buffered : state.items) {
                if (buffered == null || buffered.item == null) {
                    continue;
                }

                JsonValue itemData = object();
                putString(itemData, "item", buffered.item.name);
                putInt(itemData, "sourceSide", buffered.sourceSide);
                items.addChild(itemData);
            }

            putInt(document, "routerNextSide", state.nextSide);
            document.addChild("routerItems", items);
        }

        return document;
    }

    // Restores building inventories, health, recipe and machine-specific state.
    private void applyBuildingState(Building building, JsonValue document) {
        applyInventory(building.inputInventory, document.get("input"));
        applyInventory(building.fuelInventory, document.get("fuel"));
        applyInventory(building.outputInventory, document.get("output"));

        String fuelName = getString(document, "currentFuel", "");
        building.currentFuel = fuelName == null || fuelName.isEmpty()
                ? null
                : findItem(fuelName);
        building.fuelEnergy = getFloat(document, "fuelEnergy", 0f);
        building.craftProgress = getFloat(document, "craftProgress", 0f);
        building.isCrafting = getBoolean(document, "isCrafting", false);
        building.animationTime = getFloat(document, "animationTime", 0f);
        building.health = getFloat(
                document,
                "health",
                building.block.maxHealth
        );

        if (building.health <= 0f) {
            building.health = building.block.maxHealth;
        }

        String recipeName = getString(document, "recipe", "");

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

            JsonValue items = document.get("routerItems");

            if (items != null && items.isArray()) {
                for (JsonValue itemData = items.child; itemData != null; itemData = itemData.next) {
                    if (itemData == null || !itemData.isObject()) {
                        continue;
                    }

                    Item item = findItem(getString(itemData, "item", null));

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

    // Converts an inventory map into a JSON object keyed by item name.
    private JsonValue inventoryToJson(Inventory inventory) {
        JsonValue document = object();

        if (inventory == null) {
            return document;
        }

        for (Map.Entry<Item, Integer> entry : inventory.getItems().entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null
                    || entry.getValue() <= 0) {
                continue;
            }

            putInt(document, entry.getKey().name, entry.getValue());
        }

        return document;
    }

    // Restores inventory contents from a JSON object keyed by item name.
    private void applyInventory(Inventory inventory, JsonValue document) {
        if (inventory == null || document == null || !document.isObject()) {
            return;
        }

        for (JsonValue entry = document.child; entry != null; entry = entry.next) {
            Item item = findItem(entry.name);
            int amount = entry.isNumber() ? entry.asInt() : 0;

            if (item != null && amount > 0) {
                inventory.add(item, amount);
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

    // Saves player position, inventories, hotbar and crafting queue locally.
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
            JsonValue inventoryData = array();

            if (inventory != null) {
                for (Map.Entry<Item, Integer> entry
                        : inventory.getItems().entrySet()) {
                    if (entry.getKey() == null || entry.getValue() == null
                            || entry.getValue() <= 0) {
                        continue;
                    }

                    JsonValue row = object();
                    putString(row, "item", entry.getKey().name);
                    putInt(row, "amount", entry.getValue());
                    inventoryData.addChild(row);
                }
            }

            JsonValue hotbarData = array();

            if (hotbar != null) {
                for (int i = 0; i < Hotbar.SLOT_COUNT; i++) {
                    Item item = hotbar.getItem(i);
                    hotbarData.addChild(new JsonValue(item == null ? "" : item.name));
                }
            }

            JsonValue craftingData = array();
            float craftingRemainingTime = 0f;

            if (craftingQueue != null) {
                craftingRemainingTime = craftingQueue.getRemainingTime();

                for (CraftingEntry entry : craftingQueue.getEntries()) {
                    if (entry == null || entry.item == null
                            || entry.amount <= 0) {
                        continue;
                    }

                    JsonValue row = object();
                    putString(row, "item", entry.item.name);
                    putInt(row, "amount", entry.amount);
                    craftingData.addChild(row);
                }
            }

            JsonValue document = object();
            putString(document, "playerId", "player");
            putString(document, "worldId", worldId == null ? "" : worldId);
            putFloat(document, "x", x);
            putFloat(document, "y", y);
            document.addChild("inventory", inventoryData);
            document.addChild("hotbar", hotbarData);
            putInt(
                    document,
                    "selectedHotbarSlot",
                    hotbar == null ? 0 : hotbar.getSelectedSlot()
            );
            putString(
                    document,
                    "cursorItem",
                    cursorItem == null ? "" : cursorItem.name
            );
            putInt(document, "cursorAmount", Math.max(0, cursorAmount));
            document.addChild("craftingQueue", craftingData);
            putFloat(document, "craftingRemainingTime", craftingRemainingTime);

            writeJson(savesDirectory.resolve(PLAYER_FILE), document);

            Log.info("Player state saved: x=" + x + ", y=" + y);

            return true;

        } catch (Exception e) {
            Log.errExc("Failed to save player state: " + e.getMessage());
            return false;
        }
    }

    // Loads the player state if it belongs to the requested world.
    public PlayerData loadPlayer(String worldId) {
        try {
            Path path = savesDirectory.resolve(PLAYER_FILE);

            if (!Files.isRegularFile(path)) {
                Log.info("No saved player state found");
                return null;
            }

            JsonValue document = readJson(path);

            if (document == null || !document.isObject()) {
                Log.info("No saved player state found");
                return null;
            }

            String savedWorldId = getString(document, "worldId", "");

            if (savedWorldId != null && !savedWorldId.isEmpty()
                    && worldId != null && !savedWorldId.equals(worldId)) {
                Log.info("Saved player state belongs to another world");
                return null;
            }

            PlayerData data = new PlayerData();

            JsonValue x = document.get("x");
            JsonValue y = document.get("y");

            if (x != null && x.isNumber() && y != null && y.isNumber()) {
                data.hasPosition = true;
                data.x = x.asFloat();
                data.y = y.asFloat();
            }

            JsonValue inventoryData = document.get("inventory");

            if (inventoryData != null && inventoryData.isArray()) {
                data.hasInventory = true;

                for (JsonValue row = inventoryData.child; row != null; row = row.next) {
                    if (row == null || !row.isObject()) {
                        continue;
                    }

                    Item item = findItem(getString(row, "item", null));
                    int amount = getInt(row, "amount", 0);

                    if (item != null && amount > 0) {
                        data.inventory.merge(item, amount, Integer::sum);
                    }
                }
            }

            JsonValue hotbarData = document.get("hotbar");

            if (hotbarData != null && hotbarData.isArray()) {
                data.hasHotbar = true;

                for (JsonValue slot = hotbarData.child; slot != null; slot = slot.next) {
                    String name = slot.isString() ? slot.asString() : "";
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
            data.cursorItem = findItem(getString(document, "cursorItem", ""));
            data.cursorAmount = Math.max(
                    0,
                    getInt(document, "cursorAmount", 0)
            );

            JsonValue craftingData = document.get("craftingQueue");

            if (craftingData != null && craftingData.isArray()) {
                data.hasCraftingQueue = true;

                for (JsonValue row = craftingData.child; row != null; row = row.next) {
                    if (row == null || !row.isObject()) {
                        continue;
                    }

                    Item item = findItem(getString(row, "item", null));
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
        Log.info("SaveManager closed");
    }

    private Path chunkPath(String worldId, int chunkX, int chunkY) {
        String safeWorldId = worldId == null
                ? "unknown"
                : worldId.replaceAll("[^a-zA-Z0-9._-]", "_");

        return savesDirectory
                .resolve(CHUNKS_DIRECTORY)
                .resolve(safeWorldId)
                .resolve(chunkX + "_" + chunkY + ".json");
    }

    private void createDirectories(Path directory) {
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Failed to create save directory: " + directory,
                    e
            );
        }
    }

    private JsonValue readJson(Path path) throws IOException {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        return new JsonReader().parse(text);
    }

    // Writes JSON through a temporary file so an interrupted save keeps old data.
    private void writeJson(Path path, JsonValue document) throws IOException {
        Files.createDirectories(path.getParent());

        StringWriter output = new StringWriter();
        document.prettyPrint(JsonWriter.OutputType.json, output);

        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temporary, output.toString(), StandardCharsets.UTF_8);

        try {
            Files.move(
                    temporary,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(
                    temporary,
                    path,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    private static JsonValue object() {
        return new JsonValue(JsonValue.ValueType.object);
    }

    private static JsonValue array() {
        return new JsonValue(JsonValue.ValueType.array);
    }

    private static void putString(JsonValue object, String name, String value) {
        object.addChild(name, new JsonValue(value == null ? "" : value));
    }

    private static void putInt(JsonValue object, String name, int value) {
        object.addChild(name, new JsonValue((long) value));
    }

    private static void putFloat(JsonValue object, String name, float value) {
        object.addChild(name, new JsonValue((double) value));
    }

    private static void putBoolean(JsonValue object, String name, boolean value) {
        object.addChild(name, new JsonValue(value));
    }

    private static String getString(JsonValue object, String name, String defaultValue) {
        JsonValue value = object.get(name);
        return value == null || value.isNull() ? defaultValue : value.asString();
    }

    private static int getInt(JsonValue object, String name, int defaultValue) {
        JsonValue value = object.get(name);
        return value == null || !value.isNumber() ? defaultValue : value.asInt();
    }

    private static float getFloat(JsonValue object, String name, float defaultValue) {
        JsonValue value = object.get(name);
        return value == null || !value.isNumber() ? defaultValue : value.asFloat();
    }

    private static boolean getBoolean(JsonValue object, String name, boolean defaultValue) {
        JsonValue value = object.get(name);
        return value == null ? defaultValue : value.asBoolean();
    }
}
