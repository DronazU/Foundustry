package foundustry.graphics.drawers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.world.World;
import foundustry.world.contentType.block.power.Lantern;

import java.util.Arrays;

public class DrawNight {

    private static final float NIGHT_R = 0.035f;
    private static final float NIGHT_G = 0.045f;
    private static final float NIGHT_B = 0.12f;

    private static final float AMBIENT_RADIUS = Vars.tileSize * 2.75f;
    private static final float AMBIENT_DIM = 0.35f;
    private static final float AMBIENT_FADE_START = 0.55f;

    private static final float CONE_FADE_START = 0.25f;

    private static final int ANGLE_SEGMENTS = 120;
    private static final int FADE_BANDS = 5;

    private final ShapeRenderer renderer = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final Color innerColor = new Color();
    private final Color outerColor = new Color();
    private final Color lightInner = new Color();
    private final Color lightOuter = new Color();
    private final float[] sliceAngles = new float[ANGLE_SEGMENTS + 4];

    private World world;

    /**
     * Draws the night overlay with a lit area around the player:
     * a dim ambient circle and a flashlight cone of +-60 degrees
     * in the facing direction.
     *
     * @param facingX X component of the player's facing direction
     * @param facingY Y component of the player's facing direction
     * @param flashlightHalfAngle flashlight half-angle in degrees
     * @param flashlightRange flashlight reach in world units
     */
    public void render(
            float darkness,
            float playerX,
            float playerY,
            float facingX,
            float facingY,
            float flashlightHalfAngle,
            float flashlightRange,
            World world
    ) {
        this.world = world;

        if (darkness <= 0f) {
            renderLanternLights(0f);
            return;
        }

        float halfAngle = MathUtils.clamp(flashlightHalfAngle, 0f, 180f);
        float range = Math.max(0f, flashlightRange);

        float facingAngle = facingX == 0f && facingY == 0f
                ? 90f
                : MathUtils.atan2(facingY, facingX) * MathUtils.radiansToDegrees;

        float outerRadius = getOuterRadius(playerX, playerY, range);
        int angleCount = buildSliceAngles(facingAngle, halfAngle);

        renderer.setProjectionMatrix(Init.camera.combined);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        renderer.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < angleCount - 1; i++) {
            float angle0 = sliceAngles[i];
            float angle1 = sliceAngles[i + 1];

            if (angle1 - angle0 < 0.0001f) {
                continue;
            }

            float midAngle = (angle0 + angle1) * 0.5f;
            float cos0 = MathUtils.cosDeg(angle0);
            float sin0 = MathUtils.sinDeg(angle0);
            float cos1 = MathUtils.cosDeg(angle1);
            float sin1 = MathUtils.sinDeg(angle1);

            if (halfAngle > 0f && range > 0f
                    && angularDistance(midAngle, facingAngle) <= halfAngle) {
                drawConeSlice(
                        playerX, playerY,
                        cos0, sin0, cos1, sin1,
                        darkness, range, outerRadius
                );
            } else {
                drawAmbientSlice(
                        playerX, playerY,
                        cos0, sin0, cos1, sin1,
                        darkness, outerRadius
                );
            }
        }

        renderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);

        renderLanternLights(darkness);
    }

    private void renderLanternLights(float darkness) {
        if (world == null) return;

        float nightFactor = MathUtils.clamp(darkness / 0.75f, 0f, 1f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);

        renderer.setProjectionMatrix(Init.camera.combined);
        renderer.begin(ShapeRenderer.ShapeType.Filled);

        world.forEachTile(tile -> {
            if (!tile.isBuildingAnchor()) return;
            if (!(tile.build.block instanceof Lantern lantern)) return;
            if (!lantern.isLit(tile.build)) return;

            float centerX = tile.x + Vars.tileSize / 2f;
            float centerY = tile.y + Vars.tileSize / 2f;
            float phase = tile.x * 0.13f + tile.y * 0.17f;
            float flicker = 0.86f
                    + 0.09f * MathUtils.sin(tile.build.animationTime * 7.3f + phase)
                    + 0.05f * MathUtils.sin(tile.build.animationTime * 13.7f + phase * 2.1f);

            float alpha = lantern.lightIntensity
                    * (0.6f + 0.4f * nightFactor)
                    * flicker;

            drawLightGlow(
                    centerX,
                    centerY,
                    lantern.lightRadius,
                    1f,
                    0.42f,
                    0.10f,
                    alpha * 0.42f
            );
            drawLightGlow(
                    centerX,
                    centerY,
                    lantern.lightRadius * 0.45f,
                    1f,
                    0.56f,
                    0.18f,
                    alpha * 0.55f
            );
        });

        renderer.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);

        drawLanternTops();
    }

    private void drawLanternTops() {
        if (world == null) return;

        batch.setProjectionMatrix(Init.camera.combined);
        batch.begin();

        try {
            world.forEachTile(tile -> {
                if (!tile.isBuildingAnchor()) return;
                if (!(tile.build.block instanceof Lantern lantern)) return;
                if (lantern.topRegion == null) return;

                batch.draw(
                        lantern.topRegion,
                        tile.x,
                        tile.y,
                        Vars.tileSize,
                        Vars.tileSize
                );
            });
        } finally {
            batch.end();
        }
    }

    private void drawLightGlow(
            float centerX,
            float centerY,
            float radius,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        if (radius <= 0f || alpha <= 0f) return;

        int segments = 28;

        lightInner.set(red, green, blue, alpha);
        lightOuter.set(red, green, blue, 0f);

        for (int i = 0; i < segments; i++) {
            float angle0 = i * (360f / segments);
            float angle1 = (i + 1) * (360f / segments);

            float x0 = centerX + MathUtils.cosDeg(angle0) * radius;
            float y0 = centerY + MathUtils.sinDeg(angle0) * radius;
            float x1 = centerX + MathUtils.cosDeg(angle1) * radius;
            float y1 = centerY + MathUtils.sinDeg(angle1) * radius;

            renderer.triangle(
                    centerX, centerY,
                    x0, y0,
                    x1, y1,
                    lightInner, lightOuter, lightOuter
            );
        }
    }

    private void drawConeSlice(
            float centerX,
            float centerY,
            float cos0,
            float sin0,
            float cos1,
            float sin1,
            float darkness,
            float flashlightRange,
            float outerRadius
    ) {
        float fadeStart = flashlightRange * CONE_FADE_START;

        drawBand(
                centerX, centerY, cos0, sin0, cos1, sin1,
                0f, fadeStart,
                0f, 0f
        );

        for (int band = 0; band < FADE_BANDS; band++) {
            float t0 = band / (float) FADE_BANDS;
            float t1 = (band + 1) / (float) FADE_BANDS;

            float radius0 = MathUtils.lerp(fadeStart, flashlightRange, t0);
            float radius1 = MathUtils.lerp(fadeStart, flashlightRange, t1);

            float alpha0 = darkness * smoothStep(t0);
            float alpha1 = darkness * smoothStep(t1);

            drawBand(
                    centerX, centerY, cos0, sin0, cos1, sin1,
                    radius0, radius1,
                    alpha0, alpha1
            );
        }

        drawBand(
                centerX, centerY, cos0, sin0, cos1, sin1,
                flashlightRange, outerRadius,
                darkness, darkness
        );
    }

    private void drawAmbientSlice(
            float centerX,
            float centerY,
            float cos0,
            float sin0,
            float cos1,
            float sin1,
            float darkness,
            float outerRadius
    ) {
        float fadeStart = AMBIENT_RADIUS * AMBIENT_FADE_START;
        float centerAlpha = darkness * AMBIENT_DIM;

        drawBand(
                centerX, centerY, cos0, sin0, cos1, sin1,
                0f, fadeStart,
                centerAlpha, centerAlpha
        );

        for (int band = 0; band < FADE_BANDS; band++) {
            float t0 = band / (float) FADE_BANDS;
            float t1 = (band + 1) / (float) FADE_BANDS;

            float radius0 = MathUtils.lerp(fadeStart, AMBIENT_RADIUS, t0);
            float radius1 = MathUtils.lerp(fadeStart, AMBIENT_RADIUS, t1);

            float alpha0 = darkness * (AMBIENT_DIM + (1f - AMBIENT_DIM) * smoothStep(t0));
            float alpha1 = darkness * (AMBIENT_DIM + (1f - AMBIENT_DIM) * smoothStep(t1));

            drawBand(
                    centerX, centerY, cos0, sin0, cos1, sin1,
                    radius0, radius1,
                    alpha0, alpha1
            );
        }

        drawBand(
                centerX, centerY, cos0, sin0, cos1, sin1,
                AMBIENT_RADIUS, outerRadius,
                darkness, darkness
        );
    }

    private void drawBand(
            float centerX,
            float centerY,
            float cos0,
            float sin0,
            float cos1,
            float sin1,
            float radius0,
            float radius1,
            float alpha0,
            float alpha1
    ) {
        if (radius1 <= radius0) {
            return;
        }

        float innerX0 = centerX + cos0 * radius0;
        float innerY0 = centerY + sin0 * radius0;
        float innerX1 = centerX + cos1 * radius0;
        float innerY1 = centerY + sin1 * radius0;
        float outerX0 = centerX + cos0 * radius1;
        float outerY0 = centerY + sin0 * radius1;
        float outerX1 = centerX + cos1 * radius1;
        float outerY1 = centerY + sin1 * radius1;

        innerColor.set(NIGHT_R, NIGHT_G, NIGHT_B, alpha0);
        outerColor.set(NIGHT_R, NIGHT_G, NIGHT_B, alpha1);

        renderer.triangle(
                innerX0, innerY0,
                outerX0, outerY0,
                outerX1, outerY1,
                innerColor, outerColor, outerColor
        );
        renderer.triangle(
                innerX0, innerY0,
                outerX1, outerY1,
                innerX1, innerY1,
                innerColor, outerColor, innerColor
        );
    }

    private int buildSliceAngles(float facingAngle, float halfAngle) {
        int count = 0;

        for (int i = 0; i < ANGLE_SEGMENTS; i++) {
            sliceAngles[count++] = i * (360f / ANGLE_SEGMENTS);
        }

        sliceAngles[count++] = normalizeAngle(facingAngle - halfAngle);
        sliceAngles[count++] = normalizeAngle(facingAngle + halfAngle);
        sliceAngles[count++] = 0f;
        sliceAngles[count++] = 360f;

        Arrays.sort(sliceAngles, 0, count);

        int uniqueCount = 0;
        for (int i = 0; i < count; i++) {
            if (uniqueCount == 0
                    || sliceAngles[i] - sliceAngles[uniqueCount - 1] > 0.0001f) {
                sliceAngles[uniqueCount++] = sliceAngles[i];
            }
        }

        return uniqueCount;
    }

    private float getOuterRadius(float playerX, float playerY, float flashlightRange) {
        float halfWidth = Init.camera.viewportWidth * 0.5f * Init.camera.zoom;
        float halfHeight = Init.camera.viewportHeight * 0.5f * Init.camera.zoom;
        float cameraX = Init.camera.position.x;
        float cameraY = Init.camera.position.y;

        float maxDistance = 0f;

        for (int cornerX = -1; cornerX <= 1; cornerX += 2) {
            for (int cornerY = -1; cornerY <= 1; cornerY += 2) {
                float cornerWorldX = cameraX + cornerX * halfWidth;
                float cornerWorldY = cameraY + cornerY * halfHeight;
                float dx = cornerWorldX - playerX;
                float dy = cornerWorldY - playerY;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);

                if (distance > maxDistance) {
                    maxDistance = distance;
                }
            }
        }

        return Math.max(maxDistance, flashlightRange) + Vars.tileSize * 2f;
    }

    private static float angularDistance(float angleA, float angleB) {
        float difference = Math.abs(normalizeAngle(angleA - angleB));
        return Math.min(difference, 360f - difference);
    }

    private static float normalizeAngle(float angle) {
        angle %= 360f;

        if (angle < 0f) {
            angle += 360f;
        }

        return angle;
    }

    private static float smoothStep(float value) {
        value = MathUtils.clamp(value, 0f, 1f);
        return value * value * (3f - 2f * value);
    }

    public void dispose() {
        renderer.dispose();
        batch.dispose();
    }
}
