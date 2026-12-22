package foundustry.world.contentType.unit;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.core.audio.Sounds;
import foundustry.graphics.Atlas;
import foundustry.graphics.particle.Particle;
import foundustry.graphics.particle.ParticleShape;
import foundustry.world.Building;
import foundustry.world.Tile;
import foundustry.world.World;
import foundustry.world.contentRegister.UnitTypes;
import foundustry.world.contentType.block.environment.Hive;
import foundustry.world.player.Player;

public class Biter extends GroundUnit {
    public static final float PLAYER_SPEED_ADVANTAGE = 1.35f; /* Player is 35% faster than biters */
    public static final float DETECT_RANGE = 12f * Vars.tileSize; /* Distance to notice the player */
    public static final float LOSE_RANGE = 18f * Vars.tileSize; /* Distance to stop chasing */
    public static final float ATTACK_RANGE = 1.2f * Vars.tileSize; /* Distance to hit the player */
    public static final float ATTACK_INTERVAL = 1f; /* Seconds between attacks */
    public static final float ATTACK_DAMAGE_PLAYER = 8f; /* Damage per player hit */
    public static final float ATTACK_DAMAGE_BUILDING = 15f; /* Damage per building hit */
    public static final float ROAM_RADIUS = 5f * Vars.tileSize; /* Maximum roam distance from hive */
    public static final float HIVE_RETURN_RADIUS = 4.5f * Vars.tileSize; /* Distance to finish returning */
    public static final float MAX_HEALTH = 40f; /* Biter health */

    private static final float MOVE_FRAME_TIME = 0.14f; /* Move animation frame time */
    private static final float ATTACK_FRAME_TIME = 0.18f; /* Attack animation frame time */
    private static final float WALK_SOUND_INTERVAL_MIN = 0.32f; /* Minimum footstep delay */
    private static final float WALK_SOUND_INTERVAL_MAX = 0.55f; /* Maximum footstep delay */

    private enum State {
        ROAM,
        CHASE,
        RETURN
    }

    private static class MoveResult {
        boolean moved; /* True if the biter changed position */
        Building blockedBuilding; /* Building that stopped the movement */
    }

    private TextureRegion idleRegion; /* Idle sprite frame */
    private TextureRegion moveRegion1; /* Move sprite frame 1 */
    private TextureRegion moveRegion2; /* Move sprite frame 2 */
    private TextureRegion attackRegion1; /* Attack sprite frame 1 */
    private TextureRegion attackRegion2; /* Attack sprite frame 2 */

    private State state = State.ROAM; /* Current AI state */
    private final Building hive; /* Home hive */
    private float homeX; /* Hive center X in pixels */
    private float homeY; /* Hive center Y in pixels */

    private boolean hasRoamTarget; /* True when a roam point is selected */
    private float roamTargetX; /* Current roam target X */
    private float roamTargetY; /* Current roam target Y */
    private float roamWait; /* Idle time before next roam point */

    private float attackCooldown; /* Time until next attack */
    private float animationTime; /* Animation timer */
    private float walkSoundTimer; /* Time until next footstep sound */
    private final float maxHealth; /* Maximum health for this biter */
    private float health; /* Current biter health */
    private boolean dead; /* True after death */

    public Biter(float x, float y, Building hive) {
        this(x, y, hive, 1f, 1f);
    }

    public Biter(
            float x,
            float y,
            Building hive,
            float healthMultiplier,
            float speedMultiplier
    ) {
        super("biter");

        this.hive = hive;
        this.x = x;
        this.y = y;
        this.size = 1;
        this.rotation = 90f;
        this.walkSoundTimer = MathUtils.random(0f, 0.35f);

        this.maxHealth = MAX_HEALTH * Math.max(0f, healthMultiplier);
        this.health = this.maxHealth;

        float playerSpeed = UnitTypes.constructionDrone != null
                ? UnitTypes.constructionDrone.speed
                : 3f * 60f;
        this.speed = playerSpeed / PLAYER_SPEED_ADVANTAGE
                * Math.max(0f, speedMultiplier);

        float hiveSize = hive == null ? 4f : hive.getSize();
        if (hive != null) {
            this.homeX = (hive.tileX + hiveSize / 2f) * Vars.tileSize;
            this.homeY = (hive.tileY + hiveSize / 2f) * Vars.tileSize;
        } else {
            this.homeX = x;
            this.homeY = y;
        }

        loadFrames();
    }

    public Building getHive() {
        return hive;
    }

    public float getHealth() {
        return health;
    }

    public float getMaxHealth() {
        return maxHealth;
    }

    public boolean isDead() {
        return dead;
    }

    // Applies damage and removes the biter from the world on death.
    public void damage(float amount) {
        if (dead || amount <= 0f) return;

        health = Math.max(0f, health - amount);

        if (health <= 0f) {
            dead = true;
            Vars.units.removeValue(this, true);
            Sounds.unitExplode.play(0.55f);
            spawnDeathParticles();
        }
    }

    private void spawnDeathParticles() {
        if (Init.particleSystem == null) return;

        for (int i = 0; i < 18; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float speed = MathUtils.random(35f, 130f);
            int colorPick = MathUtils.random(0, 2);

            Color color = colorPick == 0
                    ? new Color(0.42f, 0.52f, 0.22f, 1f)
                    : colorPick == 1
                    ? new Color(0.62f, 0.48f, 0.22f, 1f)
                    : new Color(0.8f, 0.3f, 0.12f, 1f);

            Init.particleSystem.add(new Particle(
                    x,
                    y,
                    MathUtils.cos(angle) * speed,
                    MathUtils.sin(angle) * speed,
                    MathUtils.random(0.25f, 0.55f),
                    MathUtils.random(3f, 6f),
                    -4f,
                    color,
                    0.9f,
                    -1.5f,
                    ParticleShape.CIRCLE
            ));
        }
    }

    private void loadFrames() {
        idleRegion = Atlas.find("biter-idle1");
        moveRegion1 = Atlas.find("biter-move1");
        moveRegion2 = Atlas.find("biter-move2");
        attackRegion1 = Atlas.find("biter-attack1");
        attackRegion2 = Atlas.find("biter-attack2");
        region = idleRegion;
    }

    // Updates CheatMode behavior, AI state, attacks, movement and animation.
    public void update(World world, Player player, float delta) {
        if (delta <= 0f || dead) return;

        attackCooldown = Math.max(0f, attackCooldown - delta);

        float toPlayerX = 0f;
        float toPlayerY = 0f;
        float playerDistance = Float.MAX_VALUE;

        if (Player.CheatMode) {
            if (state == State.CHASE) {
                state = State.RETURN;
            }
        } else {
            if (player != null) {
                toPlayerX = player.unit.x - x;
                toPlayerY = player.unit.y - y;
                playerDistance = (float) Math.sqrt(
                        toPlayerX * toPlayerX + toPlayerY * toPlayerY
                );
            }

            if (state == State.ROAM
                    && player != null
                    && playerDistance <= DETECT_RANGE) {
                state = State.CHASE;
            } else if (state == State.CHASE
                    && (player == null || playerDistance > LOSE_RANGE)) {
                state = State.RETURN;
            }
        }

        boolean moving = false;
        boolean attacking = false;
        Player playerTarget = null;
        Building buildingTarget = null;

        if (state == State.CHASE) {
            if (playerDistance <= ATTACK_RANGE) {
                face(toPlayerX, toPlayerY);
                attacking = true;
                playerTarget = player;
            } else if (player != null) {
                MoveResult result = moveToward(
                        world,
                        player.unit.x,
                        player.unit.y,
                        delta
                );
                moving = result.moved;
                buildingTarget = result.blockedBuilding;
                if (buildingTarget != null) attacking = true;
            }
        } else if (state == State.RETURN) {
            float dx = homeX - x;
            float dy = homeY - y;
            float distance = (float) Math.sqrt(dx * dx + dy * dy);

            if (distance <= HIVE_RETURN_RADIUS) {
                state = State.ROAM;
                roamWait = 0f;
                hasRoamTarget = false;
            } else {
                MoveResult result = moveToward(world, homeX, homeY, delta);
                moving = result.moved;
                buildingTarget = result.blockedBuilding;
                if (buildingTarget != null) attacking = true;
            }
        }

        if (state == State.ROAM) {
            if (roamWait > 0f) {
                roamWait -= delta;
            } else if (!hasRoamTarget) {
                pickRoamTarget(world);
            } else {
                float dx = roamTargetX - x;
                float dy = roamTargetY - y;

                if (dx * dx + dy * dy <= 6f * 6f) {
                    hasRoamTarget = false;
                    roamWait = MathUtils.random(1f, 3f);
                } else {
                    MoveResult result = moveToward(
                            world,
                            roamTargetX,
                            roamTargetY,
                            delta
                    );
                    moving = result.moved;
                    buildingTarget = result.blockedBuilding;
                    if (buildingTarget != null) {
                        attacking = true;
                    } else if (!moving) {
                        hasRoamTarget = false;
                        roamWait = 0.2f;
                    }
                }
            }
        }

        if (buildingTarget != null
                && !buildingTarget.isDestroyed()
                && !(buildingTarget.block instanceof Hive)) {
            faceBuilding(buildingTarget);
        }

        if (attacking && attackCooldown <= 0f) {
            if (playerTarget != null) {
                Sounds.playBiterAttack();
                playerTarget.damage(ATTACK_DAMAGE_PLAYER);
                attackCooldown = ATTACK_INTERVAL;
            } else if (buildingTarget != null
                    && !buildingTarget.isDestroyed()
                    && world.getTile(buildingTarget.tileX, buildingTarget.tileY) != null
                    && world.getTile(buildingTarget.tileX, buildingTarget.tileY).build
                    == buildingTarget) {
                Sounds.playBiterAttack();
                buildingTarget.damage(ATTACK_DAMAGE_BUILDING);
                world.markAreaDirty(
                        buildingTarget.tileX,
                        buildingTarget.tileY,
                        buildingTarget.getSize()
                );
                if (buildingTarget.isDestroyed()) {
                    world.destroyBuilding(buildingTarget);
                }
                attackCooldown = ATTACK_INTERVAL;
            }
        }

        if (moving && !attacking) {
            walkSoundTimer -= delta;

            if (walkSoundTimer <= 0f) {
                Sounds.playBiterWalk();
                walkSoundTimer = MathUtils.random(
                        WALK_SOUND_INTERVAL_MIN,
                        WALK_SOUND_INTERVAL_MAX
                );
            }
        } else {
            walkSoundTimer = Math.min(walkSoundTimer, 0.15f);
        }

        updateAnimation(delta, moving, attacking);
    }

    // Picks a dry walkable roam point around the hive.
    private void pickRoamTarget(World world) {
        float unitSize = size * Vars.tileSize;
        float minRadius = 3f * Vars.tileSize;
        float maxRadius = ROAM_RADIUS;

        for (int attempt = 0; attempt < 24; attempt++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float radius = MathUtils.random(minRadius, maxRadius);
            float tx = homeX + MathUtils.cos(angle) * radius;
            float ty = homeY + MathUtils.sin(angle) * radius;

            if (world.canEnemyStand(tx, ty, unitSize)) {
                roamTargetX = tx;
                roamTargetY = ty;
                hasRoamTarget = true;
                return;
            }
        }

        roamTargetX = x;
        roamTargetY = y;
        hasRoamTarget = true;
    }

    // Moves on X and Y separately, stops at blockers and slides along solid or water edges.
    private MoveResult moveToward(
            World world,
            float targetX,
            float targetY,
            float delta
    ) {
        MoveResult result = new MoveResult();

        float dx = targetX - x;
        float dy = targetY - y;
        float length = (float) Math.sqrt(dx * dx + dy * dy);

        if (length < 0.001f) {
            return result;
        }

        float dirX = dx / length;
        float dirY = dy / length;

        face(dx, dy);

        float unitSize = size * Vars.tileSize;
        float step = speed * delta;
        float moveX = dirX * step;
        float moveY = dirY * step;
        boolean blocked = false;

        if (moveX != 0f) {
            float nextX = x + moveX;

            if (world.canEnemyStand(nextX, y, unitSize)) {
                x = nextX;
                result.moved = true;
            } else if (world.collidesWithBlock(nextX, y, unitSize)) {
                Building blocking = findBlockingBuilding(
                        world,
                        nextX,
                        y,
                        dirX,
                        dirY
                );

                if (blocking != null) {
                    result.blockedBuilding = blocking;
                    return result;
                }

                blocked = true;
            } else {
                blocked = true;
            }
        }

        if (moveY != 0f) {
            float nextY = y + moveY;

            if (world.canEnemyStand(x, nextY, unitSize)) {
                y = nextY;
                result.moved = true;
            } else if (world.collidesWithBlock(x, nextY, unitSize)) {
                Building blocking = findBlockingBuilding(
                        world,
                        x,
                        nextY,
                        dirX,
                        dirY
                );

                if (blocking != null) {
                    result.blockedBuilding = blocking;
                    return result;
                }

                blocked = true;
            } else {
                blocked = true;
            }
        }

        if (blocked && !result.moved) {
            float sideX = -dirY * step;
            float sideY = dirX * step;

            if (world.canEnemyStand(x + sideX, y + sideY, unitSize)) {
                x += sideX;
                y += sideY;
                result.moved = true;
            } else if (world.canEnemyStand(
                    x - sideX,
                    y - sideY,
                    unitSize
            )) {
                x -= sideX;
                y -= sideY;
                result.moved = true;
            }
        }

        return result;
    }

    // Finds the nearest blocking building so the biter can attack it.
    private Building findBlockingBuilding(
            World world,
            float probeX,
            float probeY,
            float dirX,
            float dirY
    ) {
        Building found = scanForBuilding(world, probeX, probeY);

        if (found != null) return found;

        float lookAhead = size * Vars.tileSize * 0.6f + 2f;
        return scanForBuilding(
                world,
                probeX + dirX * lookAhead,
                probeY + dirY * lookAhead
        );
    }

    private Building scanForBuilding(World world, float probeX, float probeY) {
        float half = size * Vars.tileSize * 0.5f + 2f;
        int minTileX = MathUtils.floor((probeX - half) / Vars.tileSize);
        int maxTileX = MathUtils.floor((probeX + half) / Vars.tileSize);
        int minTileY = MathUtils.floor((probeY - half) / Vars.tileSize);
        int maxTileY = MathUtils.floor((probeY + half) / Vars.tileSize);

        Building nearest = null;
        float bestDistanceSq = Float.MAX_VALUE;

        for (int tileX = minTileX; tileX <= maxTileX; tileX++) {
            for (int tileY = minTileY; tileY <= maxTileY; tileY++) {
                Tile tile = world.getTile(tileX, tileY);

                if (tile == null || tile.build == null) continue;

                Building building = tile.build;

                if (!building.block.solid
                        || building.block instanceof Hive
                        || building.isDestroyed()) {
                    continue;
                }

                float centerX = (building.tileX + building.getSize() / 2f)
                        * Vars.tileSize;
                float centerY = (building.tileY + building.getSize() / 2f)
                        * Vars.tileSize;
                float dx = centerX - probeX;
                float dy = centerY - probeY;
                float distanceSq = dx * dx + dy * dy;

                if (distanceSq < bestDistanceSq) {
                    bestDistanceSq = distanceSq;
                    nearest = building;
                }
            }
        }

        return nearest;
    }

    private void face(float dx, float dy) {
        if (dx == 0f && dy == 0f) return;

        float angle = MathUtils.atan2(dy, dx) * MathUtils.radiansToDegrees;
        rotation = angle + 90f;
    }

    private void faceBuilding(Building building) {
        float centerX = (building.tileX + building.getSize() / 2f)
                * Vars.tileSize;
        float centerY = (building.tileY + building.getSize() / 2f)
                * Vars.tileSize;
        face(centerX - x, centerY - y);
    }

    // Chooses attack, movement or idle sprite frames.
    private void updateAnimation(
            float delta,
            boolean moving,
            boolean attacking
    ) {
        animationTime += delta;

        if (attacking) {
            region = ((int) (animationTime / ATTACK_FRAME_TIME)) % 2 == 0
                    ? attackRegion1
                    : attackRegion2;
        } else if (moving) {
            region = ((int) (animationTime / MOVE_FRAME_TIME)) % 2 == 0
                    ? moveRegion1
                    : moveRegion2;
        } else {
            region = idleRegion;
        }
    }
}
