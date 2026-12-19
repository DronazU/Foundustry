package foundustry.world;

import foundustry.core.Vars;
import foundustry.core.game.Time;
import foundustry.core.game.data.database.SaveManager;
import foundustry.types.Block;

import java.util.HashMap;
import java.util.Map;

public class World {
    public static final int LOAD_RADIUS = 2;

    private final Generator generator;
    private final SaveManager saveManager;
    private final String worldId;

    private final TileAction updateBuildingAction = tile -> tile.updateBuilding(this, Time.delta);

    private final Map<Long, Chunk> chunks = new HashMap<>();

    private float spawnX = Chunk.SIZE * Vars.tileSize / 2f;
    private float spawnY = Chunk.SIZE * Vars.tileSize / 2f;

    private final TileAction moveConveyorAction = tile -> tile.moveConveyorItems(Time.delta);
    private final TileAction transferConveyorAction = tile -> tile.transferConveyorItems(this);

    public World(float seed, String worldId, SaveManager saveManager) {
        this(seed, worldId, saveManager, new WorldGenerationSettings());
    }

    public World(
            float seed,
            String worldId,
            SaveManager saveManager,
            WorldGenerationSettings settings
    ) {
        generator = new Generator(settings);
        generator.seed = seed;

        this.worldId = worldId;
        this.saveManager = saveManager;
    }

    public void update(float worldX, float worldY) {
        int tileX = (int)Math.floor(worldX / Vars.tileSize);
        int tileY = (int)Math.floor(worldY / Vars.tileSize);

        int chunkX = Math.floorDiv(tileX, Chunk.SIZE);
        int chunkY = Math.floorDiv(tileY, Chunk.SIZE);

        for (int x = chunkX - LOAD_RADIUS; x <= chunkX + LOAD_RADIUS; x++) {
            for (int y = chunkY - LOAD_RADIUS; y <= chunkY + LOAD_RADIUS; y++) {
                loadChunk(x, y);
            }
        }

        forEachTile(moveConveyorAction);
        forEachTile(transferConveyorAction);
        forEachTile(updateBuildingAction);
    }

    public void forEachTile(TileAction action) {
        for (Chunk chunk : chunks.values()) {
            chunk.forEachTile(action);
        }
    }

    private void loadChunk(int x, int y) {
        long key = getKey(x, y);

        if (!chunks.containsKey(key)) {
            Chunk chunk = generator.generateChunk(x, y);

            saveManager.loadChunk(chunk, worldId);

            chunks.put(key, chunk);
        }
    }

    public Tile getTile(int worldTileX, int worldTileY) {
        Chunk chunk = getChunk(worldTileX, worldTileY);

        if (chunk == null) {
            return null;
        }

        return chunk.getTile(
                Math.floorMod(worldTileX, Chunk.SIZE),
                Math.floorMod(worldTileY, Chunk.SIZE)
        );
    }

    public boolean collidesWithBlock(float x, float y, float size) {
        float halfSize = size / 2f;
        final float epsilon = 0.001f;

        int minTileX = (int)Math.floor((x - halfSize + epsilon) / Vars.tileSize);
        int maxTileX = (int)Math.floor((x + halfSize - epsilon) / Vars.tileSize);
        int minTileY = (int)Math.floor((y - halfSize + epsilon) / Vars.tileSize);
        int maxTileY = (int)Math.floor((y + halfSize - epsilon) / Vars.tileSize);

        for (int tileX = minTileX; tileX <= maxTileX; tileX++) {
            for (int tileY = minTileY; tileY <= maxTileY; tileY++) {
                Tile tile = getTile(tileX, tileY);

                if (tile != null && tile.build != null
                        && tile.build.block.solid) {
                    return true;
                }
            }
        }

        return false;
    }

    public void save() {
        for (Chunk chunk : chunks.values()) {
            if (!chunk.dirty) {
                continue;
            }

            saveManager.saveChunk(chunk, worldId);
            chunk.dirty = false;
        }
    }

    public Iterable<Chunk> getLoadedChunks() {
        return chunks.values();
    }

    private Chunk getChunk(int worldTileX, int worldTileY) {
        int chunkX = Math.floorDiv(worldTileX, Chunk.SIZE);
        int chunkY = Math.floorDiv(worldTileY, Chunk.SIZE);

        return chunks.get(getKey(chunkX, chunkY));
    }

    private long getKey(int x, int y) {
        return ((long)x << 32) | (y & 0xffffffffL);
    }

    public float getSpawnX() {
        return spawnX;
    }

    public float getSpawnY() {
        return spawnY;
    }

    public void setSpawn(float x, float y) {
        spawnX = x;
        spawnY = y;
    }

    public float getSeed() {
        return generator.seed;
    }

    public boolean canPlaceBlock(Block block, int tileX, int tileY) {
        if (block == null || block.size <= 0) {
            return false;
        }

        for (int x = 0; x < block.size; x++) {
            for (int y = 0; y < block.size; y++) {
                Tile tile = getTile(tileX + x, tileY + y);

                if (tile == null || tile.build != null) {
                    return false;
                }
            }
        }

        return true;
    }

    public boolean placeBlock(
            Block block,
            int tileX,
            int tileY,
            int rotation,
            boolean flipX
    ) {
        if (!canPlaceBlock(block, tileX, tileY)) {
            return false;
        }

        Building building = new Building(
                block,
                tileX,
                tileY,
                rotation,
                flipX
        );

        for (int x = 0; x < block.size; x++) {
            for (int y = 0; y < block.size; y++) {
                Tile tile = getTile(tileX + x, tileY + y);

                tile.build = building;
                tile.conveyorItems.clear();

                getChunk(tileX + x, tileY + y).dirty = true;
            }
        }

        return true;
    }


    public Building removeBlock(int tileX, int tileY) {
        Tile tile = getTile(tileX, tileY);

        if (tile == null || tile.build == null) {
            return null;
        }

        Building building = tile.build;
        building.stopSounds();

        for (int x = 0; x < building.getSize(); x++) {
            for (int y = 0; y < building.getSize(); y++) {
                Tile occupiedTile = getTile(
                        building.tileX + x,
                        building.tileY + y
                );

                if (occupiedTile == null || occupiedTile.build == null) {
                    continue;
                }

                if (occupiedTile.build.tileX != building.tileX
                        || occupiedTile.build.tileY != building.tileY) {
                    continue;
                }

                occupiedTile.build = null;
                occupiedTile.conveyorItems.clear();

                getChunk(
                        building.tileX + x,
                        building.tileY + y
                ).dirty = true;
            }
        }

        return building;
    }

    public void stopBuildingSounds() {
        forEachTile(tile -> {
            if (tile.isBuildingAnchor()) {
                tile.build.stopSounds();
            }
        });
    }
}
