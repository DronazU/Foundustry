package foundustry.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.core.audio.Sounds;
import foundustry.core.game.Time;
import foundustry.core.game.data.database.SaveManager;
import foundustry.graphics.particle.BlockEffects;
import foundustry.types.Block;
import foundustry.world.combat.ProjectileSystem;
import foundustry.world.contentRegister.Blocks;
import foundustry.world.contentType.block.environment.Hive;
import foundustry.world.contentType.unit.Biter;
import foundustry.world.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class World {
    public static final int LOAD_RADIUS = 2; /* Chunks loaded around the player */
    public static final float MIN_HIVE_DISTANCE = 10f; /* Minimum hive distance from spawn in tiles */
    public static final float MAX_HIVE_DISTANCE = 25f; /* Maximum hive distance from spawn in tiles */
    private static final int MIN_HIVES = 1; /* Minimum hives generated near spawn */
    private static final int MAX_HIVES = 2; /* Maximum hives generated near spawn */

    private final Generator generator;
    private final SaveManager saveManager;
    private final String worldId;
    private final GameMode gameMode;

    private final TileAction updateBuildingAction = tile -> tile.updateBuilding(this, Time.delta);

    private final Map<Long, Chunk> chunks = new HashMap<>();
    private final Map<Long, Building> buildingCache = new HashMap<>();
    private final Array<Biter> enemies = new Array<>(); /* Live biters in loaded chunks */
    private final Array<Building> hives = new Array<>(); /* Live hives used for spawning */
    private final Array<HivePlacement> hivePlacements = new Array<>(); /* Planned hive sites near spawn */
    private final ProjectileSystem projectiles = new ProjectileSystem(); /* Player projectile simulation */
    private boolean hiveFallbackDone; /* Prevents repeated fallback hive placement */

    private float spawnX = Chunk.SIZE * Vars.tileSize / 2f; /* World spawn X in pixels */
    private float spawnY = Chunk.SIZE * Vars.tileSize / 2f; /* World spawn Y in pixels */

    private final TileAction moveConveyorAction = tile -> tile.moveConveyorItems(Time.delta);
    private final TileAction transferConveyorAction = tile -> tile.transferConveyorItems(this);

    private static class HivePlacement {
        final int tileX;
        final int tileY;
        boolean placed; /* True when the planned hive already exists or was placed */

        HivePlacement(int tileX, int tileY) {
            this.tileX = tileX;
            this.tileY = tileY;
        }
    }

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
        this.gameMode = settings == null || settings.gameMode == null
                ? GameMode.NORMAL
                : settings.gameMode;

        planHives();
    }

    public void update(float worldX, float worldY, Player player) {
        int tileX = (int)Math.floor(worldX / Vars.tileSize);
        int tileY = (int)Math.floor(worldY / Vars.tileSize);

        int chunkX = Math.floorDiv(tileX, Chunk.SIZE);
        int chunkY = Math.floorDiv(tileY, Chunk.SIZE);

        for (int x = chunkX - LOAD_RADIUS; x <= chunkX + LOAD_RADIUS; x++) {
            for (int y = chunkY - LOAD_RADIUS; y <= chunkY + LOAD_RADIUS; y++) {
                loadChunk(x, y);
            }
        }

        if (!hiveFallbackDone && isSpawnAreaLoaded()) {
            hiveFallbackDone = true;
            placeRemainingHivePlans();
        }

        forEachTile(moveConveyorAction);
        forEachTile(transferConveyorAction);
        forEachTile(updateBuildingAction);

        updateEnemies(player, Time.delta);
        projectiles.update(this, Time.delta);
        cleanupDeadEnemies();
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

            saveManager.loadChunk(chunk, worldId, buildingCache);

            chunks.put(key, chunk);

            placePlannedHives(chunk);
            registerHives(chunk);
        }
    }

    // Plans 1-2 hive sites around the spawn inside the allowed distance range.
    private void planHives() {
        hivePlacements.clear();

        Random random = new Random(
                Float.floatToIntBits(generator.seed) * 31L + 17L
        );

        int count = MIN_HIVES + random.nextInt(MAX_HIVES - MIN_HIVES + 1);
        double baseAngle = random.nextDouble() * Math.PI * 2.0;
        float spawnTileX = spawnX / Vars.tileSize;
        float spawnTileY = spawnY / Vars.tileSize;

        for (int i = 0; i < count; i++) {
            double angle = baseAngle
                    + (Math.PI * 2.0 * i) / count
                    + (random.nextDouble() - 0.5) * 0.35;
            float distance = MIN_HIVE_DISTANCE
                    + random.nextFloat()
                    * (MAX_HIVE_DISTANCE - MIN_HIVE_DISTANCE);

            float centerTileX = spawnTileX
                    + (float) Math.cos(angle) * distance;
            float centerTileY = spawnTileY
                    + (float) Math.sin(angle) * distance;

            int anchorX = Math.round(centerTileX - Blocks.spawner.size / 2f);
            int anchorY = Math.round(centerTileY - Blocks.spawner.size / 2f);

            anchorX = alignToChunkInterior(anchorX, Blocks.spawner.size);
            anchorY = alignToChunkInterior(anchorY, Blocks.spawner.size);

            hivePlacements.add(new HivePlacement(anchorX, anchorY));
        }
    }

    private int alignToChunkInterior(int tile, int size) {
        int chunk = Math.floorDiv(tile, Chunk.SIZE);
        int local = Math.floorMod(tile, Chunk.SIZE);
        int minLocal = 5;
        int maxLocal = Chunk.SIZE - size - 5;
        local = MathUtils.clamp(local, minLocal, maxLocal);
        return chunk * Chunk.SIZE + local;
    }

    // Places planned hives when their chunk loads without duplicating saved hives.
    private void placePlannedHives(Chunk chunk) {
        boolean hasHive = chunkHasHive(chunk);

        for (HivePlacement placement : hivePlacements) {
            if (placement.placed) continue;

            if (Math.floorDiv(placement.tileX, Chunk.SIZE) != chunk.x
                    || Math.floorDiv(placement.tileY, Chunk.SIZE) != chunk.y) {
                continue;
            }

            if (hasHive) {
                placement.placed = true;
                continue;
            }

            int[] site = findHiveSite(chunk, placement);

            if (site != null && placeHive(site[0], site[1])) {
                placement.placed = true;
            }
        }
    }

    private boolean placeHive(int tileX, int tileY) {
        if (!placeBlock(Blocks.spawner, tileX, tileY, 0, false)) {
            return false;
        }

        Tile tile = getTile(tileX, tileY);

        if (tile != null && tile.build != null
                && !hives.contains(tile.build, true)) {
            hives.add(tile.build);
        }

        return true;
    }

    private boolean isSpawnAreaLoaded() {
        float radius = (MAX_HIVE_DISTANCE
                + Blocks.spawner.size
                + 8f) * Vars.tileSize;
        int minTileX = MathUtils.floor((spawnX - radius) / Vars.tileSize);
        int maxTileX = MathUtils.floor((spawnX + radius) / Vars.tileSize);
        int minTileY = MathUtils.floor((spawnY - radius) / Vars.tileSize);
        int maxTileY = MathUtils.floor((spawnY + radius) / Vars.tileSize);
        int minChunkX = Math.floorDiv(minTileX, Chunk.SIZE);
        int maxChunkX = Math.floorDiv(maxTileX, Chunk.SIZE);
        int minChunkY = Math.floorDiv(minTileY, Chunk.SIZE);
        int maxChunkY = Math.floorDiv(maxTileY, Chunk.SIZE);

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkY = minChunkY; chunkY <= maxChunkY; chunkY++) {
                if (!chunks.containsKey(getKey(chunkX, chunkY))) {
                    return false;
                }
            }
        }

        return true;
    }

    // Finds the best valid hive site in loaded chunks if planned placement failed.
    private void placeRemainingHivePlans() {
        for (HivePlacement placement : hivePlacements) {
            if (placement.placed) continue;

            int[] bestSite = null;
            long bestDistance = Long.MAX_VALUE;

            for (Chunk chunk : chunks.values()) {
                int[] site = findHiveSite(chunk, placement);

                if (site == null) continue;

                long dx = site[0] - placement.tileX;
                long dy = site[1] - placement.tileY;
                long distance = dx * dx + dy * dy;

                if (distance < bestDistance) {
                    bestDistance = distance;
                    bestSite = site;
                }
            }

            if (bestSite != null
                    && placeHive(bestSite[0], bestSite[1])) {
                placement.placed = true;
            }
        }
    }

    private boolean chunkHasHive(Chunk chunk) {
        for (int x = 0; x < Chunk.SIZE; x++) {
            for (int y = 0; y < Chunk.SIZE; y++) {
                Tile tile = chunk.tiles[x][y];

                if (tile != null
                        && tile.build != null
                        && tile.build.block instanceof Hive
                        && tile.isBuildingAnchor()) {
                    return true;
                }
            }
        }

        return false;
    }

    private int[] findHiveSite(Chunk chunk, HivePlacement placement) {
        int size = Blocks.spawner.size;
        int minLocal = 5;
        int maxLocal = Chunk.SIZE - size - 5;
        int desiredLocalX = Math.floorMod(placement.tileX, Chunk.SIZE);
        int desiredLocalY = Math.floorMod(placement.tileY, Chunk.SIZE);
        int bestLocalX = -1;
        int bestLocalY = -1;
        long bestDistance = Long.MAX_VALUE;

        for (int localX = minLocal; localX <= maxLocal; localX++) {
            for (int localY = minLocal; localY <= maxLocal; localY++) {
                int tileX = chunk.x * Chunk.SIZE + localX;
                int tileY = chunk.y * Chunk.SIZE + localY;

                if (!isValidHiveSite(tileX, tileY, size)) continue;

                long dx = localX - desiredLocalX;
                long dy = localY - desiredLocalY;
                long distance = dx * dx + dy * dy;

                if (distance < bestDistance) {
                    bestDistance = distance;
                    bestLocalX = localX;
                    bestLocalY = localY;
                }
            }
        }

        if (bestLocalX < 0) return null;

        return new int[] {
                chunk.x * Chunk.SIZE + bestLocalX,
                chunk.y * Chunk.SIZE + bestLocalY
        };
    }

    // Checks dry free ground, distance limits and a reachable dry spawn spot.
    private boolean isValidHiveSite(
            int anchorTileX,
            int anchorTileY,
            int size
    ) {
        float spawnTileX = spawnX / Vars.tileSize;
        float spawnTileY = spawnY / Vars.tileSize;
        float centerTileX = anchorTileX + size / 2f;
        float centerTileY = anchorTileY + size / 2f;
        float dx = centerTileX - spawnTileX;
        float dy = centerTileY - spawnTileY;
        float distanceSq = dx * dx + dy * dy;

        if (distanceSq < MIN_HIVE_DISTANCE * MIN_HIVE_DISTANCE
                || distanceSq > MAX_HIVE_DISTANCE * MAX_HIVE_DISTANCE) {
            return false;
        }

        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                Tile tile = getTile(anchorTileX + x, anchorTileY + y);

                if (tile == null
                        || tile.build != null
                        || isWaterTile(tile)) {
                    return false;
                }
            }
        }

        float centerX = centerTileX * Vars.tileSize;
        float centerY = centerTileY * Vars.tileSize;
        float minRadius = (size / 2f + 1.2f) * Vars.tileSize;
        float maxRadius = Hive.SPAWN_RADIUS;
        float halfHive = size * Vars.tileSize * 0.5f + Vars.tileSize * 0.5f;
        float unitSize = Vars.tileSize;

        for (int ring = 0; ring < 4; ring++) {
            float radius = MathUtils.lerp(
                    minRadius,
                    maxRadius,
                    ring / 3f
            );

            for (int i = 0; i < 24; i++) {
                float angle = MathUtils.PI2 * i / 24f;
                float x = centerX + MathUtils.cos(angle) * radius;
                float y = centerY + MathUtils.sin(angle) * radius;

                if (Math.abs(x - centerX) <= halfHive
                        && Math.abs(y - centerY) <= halfHive) {
                    continue;
                }

                if (canEnemyStand(x, y, unitSize)) {
                    return true;
                }
            }
        }

        return false;
    }

    private void registerHives(Chunk chunk) {
        for (int x = 0; x < Chunk.SIZE; x++) {
            for (int y = 0; y < Chunk.SIZE; y++) {
                Tile tile = chunk.tiles[x][y];

                if (tile == null || tile.build == null) continue;

                Building building = tile.build;

                if (building.block instanceof Hive
                        && tile.isBuildingAnchor()
                        && !hives.contains(building, true)) {
                    hives.add(building);
                }
            }
        }
    }

    private void updateEnemies(Player player, float delta) {
        if (delta <= 0f) return;

        updateHives(delta);

        for (int i = enemies.size - 1; i >= 0; i--) {
            Biter biter = enemies.get(i);

            if (biter.isDead()) {
                enemies.removeIndex(i);
                continue;
            }

            biter.update(this, player, delta);
        }
    }

    // Updates hive spawn timers and fills each hive up to its biter limit.
    private void updateHives(float delta) {
        for (int i = hives.size - 1; i >= 0; i--) {
            Building hive = hives.get(i);
            Tile anchorTile = getTile(hive.tileX, hive.tileY);

            if (anchorTile == null
                    || anchorTile.build != hive
                    || hive.isDestroyed()
                    || !(hive.block instanceof Hive hiveBlock)) {
                hives.removeIndex(i);
                continue;
            }

            Hive.HiveState state = hiveBlock.getState(hive);
            state.spawnTimer -= delta;

            if (state.spawnTimer > 0f) continue;

            int alive = 0;
            for (Biter biter : enemies) {
                if (biter.getHive() == hive) alive++;
            }

            if (alive >= Hive.MAX_UNITS) {
                state.spawnTimer = 1f;
                continue;
            }

            state.spawnTimer = MathUtils.random(
                    Hive.MIN_SPAWN_INTERVAL,
                    Hive.MAX_SPAWN_INTERVAL
            );

            spawnBiter(hive);
        }
    }

    // Tries random dry spots first and then deterministic rings around the hive.
    private void spawnBiter(Building hive) {
        float centerX = (hive.tileX + hive.getSize() / 2f) * Vars.tileSize;
        float centerY = (hive.tileY + hive.getSize() / 2f) * Vars.tileSize;
        float minRadius = (hive.getSize() / 2f + 1.2f) * Vars.tileSize;
        float maxRadius = Hive.SPAWN_RADIUS;
        float unitSize = Vars.tileSize;

        for (int attempt = 0; attempt < 32; attempt++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float radius = MathUtils.random(minRadius, maxRadius);
            float x = centerX + MathUtils.cos(angle) * radius;
            float y = centerY + MathUtils.sin(angle) * radius;

            if (canEnemyStand(x, y, unitSize)) {
                spawnBiterAt(x, y, hive);
                return;
            }
        }

        for (int ring = 0; ring < 4; ring++) {
            float radius = MathUtils.lerp(
                    minRadius,
                    maxRadius,
                    ring / 3f
            );

            for (int i = 0; i < 24; i++) {
                float angle = MathUtils.PI2 * i / 24f;
                float x = centerX + MathUtils.cos(angle) * radius;
                float y = centerY + MathUtils.sin(angle) * radius;

                if (canEnemyStand(x, y, unitSize)) {
                    spawnBiterAt(x, y, hive);
                    return;
                }
            }
        }
    }

    private void spawnBiterAt(float x, float y, Building hive) {
        Biter biter = new Biter(
                x,
                y,
                hive,
                gameMode.enemyHealthMultiplier,
                gameMode.enemySpeedMultiplier
        );
        enemies.add(biter);
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public void firePlayerShot(
            float x,
            float y,
            float velocityX,
            float velocityY
    ) {
        projectiles.fire(x, y, velocityX, velocityY);
    }

    public void renderProjectiles(com.badlogic.gdx.graphics.OrthographicCamera camera) {
        projectiles.render(camera);
    }

    // Swept collision against biters first, then solid buildings; only hives take damage.
    public boolean hitProjectile(
            float prevX,
            float prevY,
            float x,
            float y,
            float radius,
            float damage
    ) {
        Biter hitBiter = null;
        float bestT = Float.MAX_VALUE;
        float segX = x - prevX;
        float segY = y - prevY;
        float segLengthSq = segX * segX + segY * segY;

        for (Biter biter : enemies) {
            if (biter == null || biter.isDead()) continue;

            float hitRadius = biter.size * Vars.tileSize * 0.5f + radius;
            float t;

            if (segLengthSq < 0.0001f) {
                t = 0f;
            } else {
                t = ((biter.x - prevX) * segX + (biter.y - prevY) * segY)
                        / segLengthSq;
                t = MathUtils.clamp(t, 0f, 1f);
            }

            float closestX = prevX + segX * t;
            float closestY = prevY + segY * t;
            float dx = biter.x - closestX;
            float dy = biter.y - closestY;

            if (dx * dx + dy * dy <= hitRadius * hitRadius && t < bestT) {
                bestT = t;
                hitBiter = biter;
            }
        }

        if (hitBiter != null) {
            hitBiter.damage(damage);
            return true;
        }

        float length = (float) Math.sqrt(segLengthSq);
        int steps = Math.max(1, (int) Math.ceil(length / (Vars.tileSize * 0.35f)));

        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps;
            float px = prevX + segX * t;
            float py = prevY + segY * t;
            int tileX = MathUtils.floor(px / Vars.tileSize);
            int tileY = MathUtils.floor(py / Vars.tileSize);
            Tile tile = getTile(tileX, tileY);

            if (tile == null || tile.build == null) continue;

            Building building = tile.build;

            if (!building.block.solid || building.isDestroyed()) continue;

            if (building.block instanceof Hive) {
                building.damage(damage);
                markAreaDirty(
                        building.tileX,
                        building.tileY,
                        building.getSize()
                );

                if (building.isDestroyed()) {
                    destroyBuilding(building);
                }
            }

            return true;
        }

        return false;
    }

    // Removes dead enemies after projectile hits so arrays stay in sync.
    private void cleanupDeadEnemies() {
        for (int i = enemies.size - 1; i >= 0; i--) {
            if (enemies.get(i).isDead()) {
                enemies.removeIndex(i);
            }
        }
    }

    // Removes a building with effects and clears hive bookkeeping.
    public void destroyBuilding(Building building) {
        if (building == null) return;

        Tile anchor = getTile(building.tileX, building.tileY);

        if (anchor == null || anchor.build != building) return;

        Building removed = removeBlock(building.tileX, building.tileY);

        if (removed == null) return;

        BlockEffects.spawnRemoveEffect(
                this,
                removed.block,
                removed.tileX,
                removed.tileY
        );
        Sounds.buildBreak.play();

        if (removed.block instanceof Hive) {
            hives.removeValue(removed, true);
        }
    }

    public void dispose() {
        for (Biter biter : enemies) {
            Vars.units.removeValue(biter, true);
        }

        enemies.clear();
        hives.clear();
        projectiles.clear();
        projectiles.dispose();
    }

    public void markTileDirty(int worldTileX, int worldTileY) {
        Chunk chunk = getChunk(worldTileX, worldTileY);

        if (chunk != null) {
            chunk.dirty = true;
        }
    }

    public void markAreaDirty(int tileX, int tileY, int size) {
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                markTileDirty(tileX + x, tileY + y);
            }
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

    public boolean collidesWithWater(float x, float y, float size) {
        float halfSize = size / 2f;
        final float epsilon = 0.001f;

        int minTileX = (int)Math.floor((x - halfSize + epsilon) / Vars.tileSize);
        int maxTileX = (int)Math.floor((x + halfSize - epsilon) / Vars.tileSize);
        int minTileY = (int)Math.floor((y - halfSize + epsilon) / Vars.tileSize);
        int maxTileY = (int)Math.floor((y + halfSize - epsilon) / Vars.tileSize);

        for (int tileX = minTileX; tileX <= maxTileX; tileX++) {
            for (int tileY = minTileY; tileY <= maxTileY; tileY++) {
                if (isWaterTile(getTile(tileX, tileY))) {
                    return true;
                }
            }
        }

        return false;
    }

    public boolean canEnemyStand(float x, float y, float size) {
        return !collidesWithBlock(x, y, size)
                && !collidesWithWater(x, y, size);
    }

    private boolean isWaterTile(Tile tile) {
        return tile != null
                && (tile.floor == Blocks.water
                || tile.floor == Blocks.deepWater);
    }

    public boolean save() {
        boolean success = true;

        for (Chunk chunk : chunks.values()) {
            if (!chunk.dirty) {
                continue;
            }

            if (saveManager.saveChunk(chunk, worldId)) {
                chunk.dirty = false;
            } else {
                success = false;
            }
        }

        return success;
    }

    public String getWorldId() {
        return worldId;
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
