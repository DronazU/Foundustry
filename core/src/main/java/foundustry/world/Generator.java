
package foundustry.world;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.graphics.Atlas;
import foundustry.types.Block;
import foundustry.world.contentRegister.Blocks;
import foundustry.world.contentType.block.environment.Ore;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static foundustry.world.SimplexNoise.noise;

public class Generator {
    public float scale = 0.01f;
    public float seed;

    private static final int ORE_SPACING = 80;
    private static final int ORE_BASE_AMOUNT = 400;
    private static final int ORE_AMOUNT_VARIATION = 900;

    private final WorldGenerationSettings settings;

    private final Map<String, TextureRegion[]> oreVariants = new HashMap<>();
    private boolean variantsLoaded;

    public Generator() {
        this(new WorldGenerationSettings());
    }

    public Generator(WorldGenerationSettings settings) {
        this.settings = settings;
    }

    public Chunk generateChunk(int chunkX, int chunkY) {
        Chunk chunk = new Chunk(chunkX, chunkY);

        ensureVariantsLoaded();

        for (int x = 0; x < Chunk.SIZE; x++) {
            for (int y = 0; y < Chunk.SIZE; y++) {
                int worldX = chunkX * Chunk.SIZE + x;
                int worldY = chunkY * Chunk.SIZE + y;

                float value = noise(
                        worldX * scale + seed,
                        worldY * scale + seed
                );

                Block floor;

                if (value < -0.5f) {
                    floor = Blocks.deepWater;
                } else if (value < -0.3f) {
                    floor = Blocks.water;
                } else if (value < -0.1f) {
                    floor = Blocks.sandWater;
                } else if (value < 0.1f) {
                    floor = Blocks.sandFloor;
                } else if (value < 0.3f) {
                    floor = Blocks.dirt;
                } else if (value < 0.6f) {
                    floor = Blocks.grass;
                } else {
                    floor = Blocks.stone;
                }

                Tile tile = new Tile(
                        worldX * Vars.tileSize,
                        worldY * Vars.tileSize,
                        floor
                );

                tile.chunk = chunk;
                tile.ore = generateOre(worldX, worldY, floor);
                chunk.tiles[x][y] = tile;
            }
        }

        return chunk;
    }

    private Ore generateOre(int worldX, int worldY, Block floor) {
        if (floor == Blocks.water
                || floor == Blocks.deepWater
                || floor == Blocks.sandWater
                || floor == Blocks.nothing
                || Vars.ores.size == 0) {
            return null;
        }

        int spacing = getOreSpacing();

        int cellX = Math.floorDiv(worldX, spacing);
        int cellY = Math.floorDiv(worldY, spacing);

        for (int x = cellX - 1; x <= cellX + 1; x++) {
            for (int y = cellY - 1; y <= cellY + 1; y++) {
                Ore ore = generateVeinOre(worldX, worldY, x, y);

                if (ore != null) return ore;
            }
        }

        return null;
    }

    private Ore generateVeinOre(int worldX, int worldY, int cellX, int cellY) {
        int spacing = getOreSpacing();
        float centerOffset = spacing * 0.175f;

        float centerX = cellX * spacing
                + random(cellX, cellY, 1) * centerOffset * 2f
                - centerOffset;

        float centerY = cellY * spacing
                + random(cellX, cellY, 2) * centerOffset * 2f
                - centerOffset;

        float radius = 12f * getOreVeinSize()
                + random(cellX, cellY, 3) * 2f * getOreVeinSize();

        float dx = worldX - centerX;
        float dy = worldY - centerY;

        float angle = random(cellX, cellY, 5) * (float) (Math.PI * 2f);
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);

        float rotatedX = dx * cos - dy * sin;
        float rotatedY = dx * sin + dy * cos;

        float stretch = 0.75f + random(cellX, cellY, 6) * 0.5f;

        float distance = (float) Math.sqrt(
                rotatedX * rotatedX / (stretch * stretch)
                        + rotatedY * rotatedY * stretch * stretch
        );

        float edgeNoise = noise(
                worldX * 0.08f + cellX * 17f + seed,
                worldY * 0.08f + cellY * 17f + seed
        );

        float adjustedRadius = radius * (1f + edgeNoise * 0.18f);

        if (distance > adjustedRadius) return null;

        int oreIndex = (int) Math.floorMod(
                hash(cellX, cellY, 4),
                Vars.ores.size
        );

        Ore template = Vars.ores.get(oreIndex);

        float strength = 1f - distance / adjustedRadius;

        int amount = ORE_BASE_AMOUNT
                + Math.round(strength * ORE_AMOUNT_VARIATION);

        Ore ore = new Ore(template.name, false);
        ore.itemDrop = template.itemDrop;
        ore.amount = amount;
        ore.region = getOreRegion(template, worldX, worldY);

        return ore;
    }

    private int getOreSpacing() {
        float frequency = Math.max(0.5f, Math.min(2f, settings.oreFrequency));
        return Math.max(1, Math.round(ORE_SPACING / frequency));
    }

    private float getOreVeinSize() {
        return Math.max(0.5f, Math.min(2f, settings.oreVeinSize));
    }

    private TextureRegion getOreRegion(Ore template, int worldX, int worldY) {
        TextureRegion[] variants = oreVariants.get(template.name);

        if (variants == null || variants.length == 0) return template.region;

        int variant = Math.floorMod(
                worldX * 1000003 + worldY * 98245163,
                variants.length
        );

        return variants[variant];
    }

    private void ensureVariantsLoaded() {
        if (variantsLoaded || !Atlas.isLoaded()) return;

        oreVariants.clear();

        for (Ore ore : Vars.ores) {
            Array<TextureAtlas.AtlasRegion> regions = Atlas.findRegions(ore.name);
            oreVariants.put(ore.name, toSortedVariants(regions));
        }

        variantsLoaded = true;
    }

    private static TextureRegion[] toSortedVariants(
            Array<TextureAtlas.AtlasRegion> regions
    ) {
        TextureRegion[] variants = new TextureRegion[regions.size];

        for (int i = 0; i < regions.size; i++) {
            variants[i] = regions.get(i);
        }

        Arrays.sort(variants, (a, b) -> {
            int indexA = ((TextureAtlas.AtlasRegion) a).index;
            int indexB = ((TextureAtlas.AtlasRegion) b).index;

            return Integer.compare(indexA, indexB);
        });

        return variants;
    }

    private float random(int x, int y, int salt) {
        return (hash(x, y, salt) & 0xFFFFFFL) / (float) 0x1000000;
    }

    private long hash(int x, int y, int salt) {
        long value = x * 341873128712L
                + y * 132897987541L
                + Float.floatToIntBits(seed)
                + salt * 42317861L;

        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;

        return value ^ (value >>> 31);
    }
}