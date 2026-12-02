
package foundustry.world;

import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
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

    private static final float ORE_SCALE = 0.04f;
    private static final float ORE_TYPE_SCALE = 0.025f;
    private static final float ORE_THRESHOLD = 0.55f;
    private static final int ORE_BASE_AMOUNT = 400;
    private static final int ORE_AMOUNT_VARIATION = 900;

    private final Map<String, TextureRegion[]> oreVariants = new HashMap<>();
    private boolean variantsLoaded;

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

        float oreNoise = noise(
                worldX * ORE_SCALE + seed,
                worldY * ORE_SCALE + seed
        );

        if (Math.abs(oreNoise) <= ORE_THRESHOLD) return null;

        float typeNoise = noise(
                worldX * ORE_TYPE_SCALE + seed + 137.5f,
                worldY * ORE_TYPE_SCALE + seed - 251.3f
        );

        int oreIndex = MathUtils.clamp(
                (int) ((typeNoise + 1f) * 0.5f * Vars.ores.size),
                0,
                Vars.ores.size - 1
        );

        Ore template = Vars.ores.get(oreIndex);

        float strength = (Math.abs(oreNoise) - ORE_THRESHOLD)
                / (1f - ORE_THRESHOLD);

        int amount = MathUtils.clamp(
                MathUtils.round(ORE_BASE_AMOUNT + strength * ORE_AMOUNT_VARIATION),
                1,
                ORE_BASE_AMOUNT + ORE_AMOUNT_VARIATION
        );

        Ore ore = new Ore(template.name);
        ore.itemDrop = template.itemDrop;
        ore.amount = amount;
        ore.region = getOreRegion(template, worldX, worldY);

        return ore;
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
}