package foundustry.graphics.particle;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.types.Block;
import foundustry.world.Tile;
import foundustry.world.World;

public final class BlockEffects {

    private static final Color DEFAULT_DUST =
            new Color(0.74f, 0.71f, 0.66f, 1f); /* Fallback dust color */

    private BlockEffects() {
    }

    public static void spawnPlaceEffect(
            World world,
            Block block,
            int tileX,
            int tileY
    ) {
        if (world == null || block == null || Init.particleSystem == null) {
            return;
        }

        int size = Math.max(1, block.size);
        float centerX = (tileX + size / 2f) * Vars.tileSize;
        float centerY = (tileY + size / 2f) * Vars.tileSize;
        float halfSize = size * Vars.tileSize * 0.5f;
        Color dust = groundDustColor(world, block, tileX, tileY);

        int dustCount = 8 + size * 4;
        for (int i = 0; i < dustCount; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float radius = MathUtils.random(0.2f, 0.95f) * halfSize;
            float x = centerX + MathUtils.cos(angle) * radius;
            float y = centerY + MathUtils.sin(angle) * radius * 0.8f;
            float speed = MathUtils.random(14f, 34f);
            float life = MathUtils.random(0.3f, 0.55f);

            addDust(
                    x,
                    y,
                    MathUtils.cos(angle) * speed,
                    MathUtils.sin(angle) * speed * 0.6f
                            + MathUtils.random(6f, 16f),
                    life,
                    MathUtils.random(3f, 5.5f),
                    dust,
                    MathUtils.random(0.55f, 0.8f)
            );
        }

        int sparkCount = 3 + size;
        for (int i = 0; i < sparkCount; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float speed = MathUtils.random(26f, 58f);
            float life = MathUtils.random(0.16f, 0.3f);

            Init.particleSystem.add(new Particle(
                    centerX + MathUtils.cos(angle) * halfSize * 0.35f,
                    centerY + MathUtils.sin(angle) * halfSize * 0.35f,
                    MathUtils.cos(angle) * speed,
                    MathUtils.sin(angle) * speed
                            + MathUtils.random(12f, 26f),
                    life,
                    MathUtils.random(1.6f, 2.8f),
                    -2f,
                    new Color(1f, 0.82f, 0.45f, 1f),
                    MathUtils.random(0.7f, 0.95f),
                    -2.2f,
                    ParticleShape.CIRCLE
            ));
        }
    }

    public static void spawnRemoveEffect(
            World world,
            Block block,
            int tileX,
            int tileY
    ) {
        if (world == null || block == null || Init.particleSystem == null) {
            return;
        }

        int size = Math.max(1, block.size);
        float centerX = (tileX + size / 2f) * Vars.tileSize;
        float centerY = (tileY + size / 2f) * Vars.tileSize;
        float halfSize = size * Vars.tileSize * 0.5f;
        Color dust = groundDustColor(world, block, tileX, tileY);

        int dustCount = 10 + size * 5;
        for (int i = 0; i < dustCount; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float radius = MathUtils.random(0.15f, 0.95f) * halfSize;
            float x = centerX + MathUtils.cos(angle) * radius;
            float y = centerY + MathUtils.sin(angle) * radius * 0.8f;
            float speed = MathUtils.random(18f, 48f);
            float life = MathUtils.random(0.35f, 0.65f);

            addDust(
                    x,
                    y,
                    MathUtils.cos(angle) * speed,
                    MathUtils.sin(angle) * speed * 0.65f
                            + MathUtils.random(8f, 20f),
                    life,
                    MathUtils.random(3.5f, 6.5f),
                    dust,
                    MathUtils.random(0.6f, 0.85f)
            );
        }

        int debrisCount = 6 + size * 2;
        for (int i = 0; i < debrisCount; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float radius = MathUtils.random(0.1f, 0.85f) * halfSize;
            float speed = MathUtils.random(30f, 85f);
            float life = MathUtils.random(0.35f, 0.65f);
            float particleSize = MathUtils.random(2.5f, 4.5f);
            float shade = MathUtils.random(0.5f, 0.72f);

            Init.particleSystem.add(new Particle(
                    centerX + MathUtils.cos(angle) * radius,
                    centerY + MathUtils.sin(angle) * radius * 0.8f,
                    MathUtils.cos(angle) * speed,
                    MathUtils.sin(angle) * speed * 0.7f
                            + MathUtils.random(12f, 28f),
                    life,
                    particleSize,
                    -particleSize / life * 0.8f,
                    new Color(dust).mul(shade, shade, shade, 1f),
                    MathUtils.random(0.7f, 0.9f),
                    -1.6f,
                    ParticleShape.SQUARE
            ));
        }
    }

    private static void addDust(
            float x,
            float y,
            float velocityX,
            float velocityY,
            float life,
            float particleSize,
            Color color,
            float alpha
    ) {
        float shade = MathUtils.random(0.86f, 1.12f);

        Init.particleSystem.add(new Particle(
                x,
                y,
                velocityX,
                velocityY,
                life,
                particleSize,
                -particleSize / life * 0.9f,
                new Color(color).mul(shade, shade, shade, 1f),
                alpha,
                -alpha / life * 0.75f,
                ParticleShape.CIRCLE
        ));
    }

    private static Color groundDustColor(
            World world,
            Block block,
            int tileX,
            int tileY
    ) {
        Color dust = new Color(DEFAULT_DUST);
        Tile tile = world.getTile(tileX, tileY);

        if (tile != null && tile.floor != null && tile.floor.color != null) {
            dust.lerp(tile.floor.color, 0.45f);
        }

        if (block != null && block.color != null
                && !block.color.equals(Color.WHITE)) {
            dust.lerp(block.color, 0.35f);
        }

        dust.lerp(Color.WHITE, 0.18f);
        return dust;
    }
}
