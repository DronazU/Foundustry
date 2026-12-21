package foundustry.world.combat;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import foundustry.core.Init;
import foundustry.core.audio.Sounds;
import foundustry.graphics.particle.Particle;
import foundustry.graphics.particle.ParticleShape;
import foundustry.world.World;

public class ProjectileSystem {
    public static final float SPEED = 920f; /* Projectile speed in pixels per second */
    public static final float LIFETIME = 0.7f; /* Projectile lifetime in seconds */
    public static final float DAMAGE = 14f; /* Damage per projectile hit */
    public static final float RADIUS = 3f; /* Projectile collision and render radius */
    private static final float TRAIL_LENGTH = 22f; /* Visual trail length */

    private static final Color TRAIL_COLOR =
            new Color(1f, 0.62f, 0.16f, 0.75f); /* Trail color */
    private static final Color CORE_COLOR =
            new Color(1f, 0.94f, 0.65f, 1f); /* Projectile core color */

    private final Array<Projectile> projectiles = new Array<>(); /* Active projectiles */
    private final ShapeRenderer renderer = new ShapeRenderer(); /* Projectile renderer */

    // Normalizes aim, creates a projectile and spawns muzzle effects and gunshot sound.
    public void fire(float x, float y, float dirX, float dirY) {
        float length = (float) Math.sqrt(dirX * dirX + dirY * dirY);

        if (length < 0.0001f) return;

        dirX /= length;
        dirY /= length;

        Projectile projectile = new Projectile(
                x,
                y,
                dirX * SPEED,
                dirY * SPEED,
                LIFETIME
        );

        projectiles.add(projectile);
        spawnMuzzleParticles(x, y, dirX, dirY);
        Sounds.playGunshot();
    }

    // Advances projectiles, removes expired ones and resolves hits through World.
    public void update(World world, float delta) {
        if (world == null || delta <= 0f) return;

        for (int i = projectiles.size - 1; i >= 0; i--) {
            Projectile projectile = projectiles.get(i);

            float prevX = projectile.x;
            float prevY = projectile.y;

            projectile.prevX = prevX;
            projectile.prevY = prevY;
            projectile.x += projectile.velocityX * delta;
            projectile.y += projectile.velocityY * delta;
            projectile.time += delta;

            if (projectile.time >= projectile.lifetime) {
                projectiles.removeIndex(i);
                continue;
            }

            if (world.hitProjectile(
                    prevX,
                    prevY,
                    projectile.x,
                    projectile.y,
                    RADIUS,
                    DAMAGE
            )) {
                spawnImpactParticles(projectile.x, projectile.y);
                projectiles.removeIndex(i);
            }
        }
    }

    // Draws glowing trail and core for every active projectile.
    public void render(OrthographicCamera camera) {
        if (projectiles.isEmpty()) return;

        renderer.setProjectionMatrix(camera.combined);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        renderer.begin(ShapeRenderer.ShapeType.Filled);

        for (Projectile projectile : projectiles) {
            float length = (float) Math.sqrt(
                    projectile.velocityX * projectile.velocityX
                            + projectile.velocityY * projectile.velocityY
            );

            if (length > 0.001f) {
                float trailScale = Math.min(1f, projectile.time / 0.04f);
                float trailX = projectile.x
                        - projectile.velocityX / length
                        * TRAIL_LENGTH * trailScale;
                float trailY = projectile.y
                        - projectile.velocityY / length
                        * TRAIL_LENGTH * trailScale;

                renderer.setColor(TRAIL_COLOR);
                renderer.rectLine(
                        trailX,
                        trailY,
                        projectile.x,
                        projectile.y,
                        2.4f
                );
            }

            renderer.setColor(CORE_COLOR);
            renderer.circle(projectile.x, projectile.y, RADIUS, 10);
        }

        renderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    public void clear() {
        projectiles.clear();
    }

    public void dispose() {
        renderer.dispose();
    }

    private void spawnMuzzleParticles(
            float x,
            float y,
            float dirX,
            float dirY
    ) {
        if (Init.particleSystem == null) return;

        for (int i = 0; i < 4; i++) {
            float spread = MathUtils.random(-0.55f, 0.55f);
            float cos = MathUtils.cos(spread);
            float sin = MathUtils.sin(spread);
            float vx = (dirX * cos - dirY * sin) * MathUtils.random(60f, 150f);
            float vy = (dirX * sin + dirY * cos) * MathUtils.random(60f, 150f);

            Init.particleSystem.add(new Particle(
                    x,
                    y,
                    vx,
                    vy,
                    MathUtils.random(0.08f, 0.16f),
                    MathUtils.random(2f, 4f),
                    -8f,
                    new Color(1f, 0.82f, 0.35f, 1f),
                    0.9f,
                    -5f,
                    ParticleShape.CIRCLE
            ));
        }
    }

    private void spawnImpactParticles(float x, float y) {
        if (Init.particleSystem == null) return;

        for (int i = 0; i < 7; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float speed = MathUtils.random(30f, 110f);

            Init.particleSystem.add(new Particle(
                    x,
                    y,
                    MathUtils.cos(angle) * speed,
                    MathUtils.sin(angle) * speed,
                    MathUtils.random(0.12f, 0.3f),
                    MathUtils.random(2f, 4.5f),
                    -6f,
                    i % 2 == 0
                            ? new Color(1f, 0.72f, 0.25f, 1f)
                            : new Color(0.85f, 0.32f, 0.15f, 1f),
                    0.95f,
                    -3f,
                    ParticleShape.CIRCLE
            ));
        }
    }
}
