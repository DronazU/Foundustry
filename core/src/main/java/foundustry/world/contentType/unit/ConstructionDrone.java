package foundustry.world.contentType.unit;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import foundustry.core.Vars;
import foundustry.math.Mathf;

/**
 * Construction drone with inertia response to movement.
 * All visual offsets/scales are applied only while drawing and never touch
 * the unit's real world position or hitbox.
 */
public class ConstructionDrone extends GroundUnit {
    // Shadow (offsets in tiles, down-right is +X / -Y)
    private static final float SHADOW_OFFSET_X = 0.08f;
    private static final float SHADOW_OFFSET_Y = -0.08f;
    private static final float SHADOW_ALPHA = 0.28f;

    // Movement inertia (sprite response to velocity)
    private static final float INERTIA_OFFSET_TILES = 0.09f;
    private static final float INERTIA_STRETCH = 0.06f;
    private static final float INERTIA_SQUASH = 0.04f;
    private static final float INERTIA_TILT_DEGREES = 4f;

    private final Color previousColor = new Color();

    public ConstructionDrone(String name) {
        super(name);
    }

    @Override
    public void render(SpriteBatch batch) {
        draw(batch);
    }

    public void draw(SpriteBatch batch) {
        if (region == null) return;

        float drawSize = size * Vars.tileSize;

        float speed = (float)Math.sqrt(velocityX * velocityX + velocityY * velocityY);
        float maxSpeed = Math.max(this.speed, 0.0001f);
        float moveFactor = Mathf.clamp(speed / maxSpeed, 0f, 1f);

        float inertiaX = 0f;
        float inertiaY = 0f;

        if (speed > 0.0001f) {
            inertiaX = -(velocityX / speed) * INERTIA_OFFSET_TILES * Vars.tileSize * moveFactor;
            inertiaY = -(velocityY / speed) * INERTIA_OFFSET_TILES * Vars.tileSize * moveFactor;
        }

        float tilt = Mathf.clamp(velocityX / maxSpeed, -1f, 1f) * INERTIA_TILT_DEGREES;

        drawShadow(batch, drawSize, tilt);
        drawBody(batch, drawSize, moveFactor, inertiaX, inertiaY, tilt);
    }

    private void drawShadow(SpriteBatch batch, float drawSize, float tilt) {
        float shadowSize = drawSize;

        float shadowX = x + SHADOW_OFFSET_X * Vars.tileSize;
        float shadowY = y + SHADOW_OFFSET_Y * Vars.tileSize;

        previousColor.set(batch.getColor());

        try {
            batch.setColor(0.04f, 0.05f, 0.07f, SHADOW_ALPHA);

            batch.draw(
                    region,
                    shadowX - shadowSize / 2f,
                    shadowY - shadowSize / 2f,
                    shadowSize / 2f,
                    shadowSize / 2f,
                    shadowSize,
                    shadowSize,
                    1f,
                    1f,
                    rotation + tilt
            );
        } finally {
            batch.setColor(previousColor);
        }
    }

    private void drawBody(
            SpriteBatch batch,
            float drawSize,
            float moveFactor,
            float inertiaX,
            float inertiaY,
            float tilt
    ) {
        // Inertia: stretch forward, squash sideways and tilt into horizontal movement.
        float scaleX = drawSize * (1f - moveFactor * INERTIA_SQUASH);
        float scaleY = drawSize * (1f + moveFactor * INERTIA_STRETCH);

        float drawX = x + inertiaX;
        float drawY = y + inertiaY;

        previousColor.set(batch.getColor());

        try {
            float drown = Mathf.clamp(drownProgress, 0f, 1f);
            batch.setColor(
                    1f + (0.10f - 1f) * drown,
                    1f + (0.28f - 1f) * drown,
                    1f + (0.48f - 1f) * drown,
                    1f
            );

            batch.draw(
                    region,
                    drawX - scaleX / 2f,
                    drawY - scaleY / 2f,
                    scaleX / 2f,
                    scaleY / 2f,
                    scaleX,
                    scaleY,
                    1f,
                    1f,
                    rotation + tilt
            );
        } finally {
            batch.setColor(previousColor);
        }
    }
}
