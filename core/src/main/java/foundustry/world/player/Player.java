
package foundustry.world.player;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.core.audio.Sounds;
import foundustry.core.game.Settings;
import foundustry.core.game.Time;
import foundustry.graphics.particle.Particle;
import foundustry.graphics.particle.ParticleShape;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.UnitType;
import foundustry.ui.game.GameUI;
import foundustry.world.Building;
import foundustry.world.Tile;
import foundustry.world.World;
import foundustry.world.contentRegister.Blocks;
import foundustry.world.contentRegister.Items;
import foundustry.world.contentRegister.UnitTypes;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.contentType.block.production.GenericCrafter;
import foundustry.world.player.inventory.Inventory;

import java.util.HashSet;
import java.util.Set;

import static foundustry.core.Init.camera;

public class Player {
    private static final float ZOOM_SPEED = 1f;
    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 3f;
    private static final float TICKS_PER_SECOND = 60f;
    private static final float MOVE_SOUND_SPEED_THRESHOLD = 5f;
    private static final float PARTICLE_INTERVAL = 0.1f;
    private static final float WATER_DROWN_TIME = 8f;
    private static final float DEEP_WATER_DROWN_TIME = 4f;

    private boolean blockFlipX = false;
    private long moveSoundId = -1L;
    private float particleTimer = 0f;

    private boolean draggingConveyor = false;
    private int dragTileX;
    private int dragTileY;
    private int dragDirectionX;
    private int dragDirectionY;
    private final Set<Long> dragPlacedTiles = new HashSet<>();

    public final Inventory inventory = new Inventory();
    private final Settings settings;

    public UnitType unit = UnitTypes.constructionDrone;

    private GameUI gameUI;
    private World world;
    private int blockRotation = 0;

    private final Vector3 mouseTile = new Vector3();

    public Player(Settings settings) {
        this.settings = settings;
    }

    public void handleInput() {
        handleZoom();

        float moveX = movementAxis(
                Settings.Action.MOVE_LEFT,
                Settings.Action.MOVE_RIGHT
        );

        float moveY = movementAxis(
                Settings.Action.MOVE_DOWN,
                Settings.Action.MOVE_UP
        );

        float length = (float)Math.sqrt(moveX * moveX + moveY * moveY);

        if (length != 0f) {
            moveX /= length;
            moveY /= length;
        }

        if (Gdx.input.isKeyJustPressed(settings.getKey(Settings.Action.ROTATE_BLOCK))
                && canRotateSelectedBlock()) {
            blockRotation = (blockRotation + 90) % 360;
        }

        if (Gdx.input.isKeyJustPressed(settings.getKey(Settings.Action.FLIP_BLOCK))
                && canFlipSelectedBlock()) {
            blockFlipX = !blockFlipX;
        }

        applyVelocity(moveX, moveY);
        applyRotation(moveX, moveY);

        float speed = (float)Math.sqrt(
                unit.velocityX * unit.velocityX + unit.velocityY * unit.velocityY
        );
        boolean moving = speed > MOVE_SOUND_SPEED_THRESHOLD;
        updateMoveSound(moving);
        updateMoveParticles(moving, speed);

        camera.position.set(unit.x, unit.y, 0);
    }

    public void update() {
        handleInput();
        updateDrowning();
        build();
    }

    private void updateDrowning() {
        if (world == null) {
            return;
        }

        int tileX = MathUtils.floor(unit.x / Vars.tileSize);
        int tileY = MathUtils.floor(unit.y / Vars.tileSize);
        Tile tile = world.getTile(tileX, tileY);
        Block floor = tile == null ? null : tile.floor;

        float drownTime = 0f;

        if (floor == Blocks.water) {
            drownTime = WATER_DROWN_TIME;
        } else if (floor == Blocks.deepWater) {
            drownTime = DEEP_WATER_DROWN_TIME;
        }

        if (drownTime <= 0f) {
            unit.drownProgress = 0f;
            return;
        }

        unit.drownProgress = Math.min(
                1f,
                unit.drownProgress + Time.delta / drownTime
        );

        if (unit.drownProgress >= 1f) {
            kill();
        }
    }

    private void kill() {
        Sounds.unitExplode.play();
        spawnExplosionParticles();
        updateMoveSound(false);
        respawn();
    }

    private void spawnExplosionParticles() {
        int count = 36;

        for (int i = 0; i < count; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float burstSpeed = MathUtils.random(40f, 170f);
            float size = MathUtils.random(4f, 9f);
            float lifetime = MathUtils.random(0.35f, 0.8f);

            int colorIndex = MathUtils.random(0, 2);
            Color color = colorIndex == 0
                    ? new Color(1f, 0.55f, 0.1f, 1f)
                    : colorIndex == 1
                    ? new Color(1f, 0.85f, 0.25f, 1f)
                    : new Color(0.9f, 0.25f, 0.1f, 1f);

            Init.particleSystem.add(new Particle(
                    unit.x,
                    unit.y,
                    MathUtils.cos(angle) * burstSpeed,
                    MathUtils.sin(angle) * burstSpeed,
                    lifetime,
                    size,
                    -4f,
                    color,
                    0.95f,
                    -1.2f,
                    ParticleShape.CIRCLE
            ));
        }
    }

    private void respawn() {
        unit.x = world.getSpawnX();
        unit.y = world.getSpawnY();
        unit.velocityX = 0f;
        unit.velocityY = 0f;
        unit.rotation = 0f;
        unit.drownProgress = 0f;
        particleTimer = 0f;
        camera.position.set(unit.x, unit.y, 0);
    }

    public void build() {
        if (world == null || gameUI == null) {
            return;
        }

        if (gameUI.isBuildingOpen() || gameUI.isInventoryOpen()) {
            endConveyorDrag();
            return;
        }

        int tileX = getMouseTileX();
        int tileY = getMouseTileY();

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
                && !gameUI.isMouseOverHotbar()) {
            Tile tile = world.getTile(tileX, tileY);

            if (tile != null && tile.build != null
                    && (tile.build.block instanceof GenericCrafter
                    || tile.build.block instanceof Drill)) {
                gameUI.openBuilding(tile.build);
                return;
            }
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.MIDDLE)) {
            Building building = world.removeBlock(tileX, tileY);

            if (building != null) {
                Item item = Items.getByBlock(building.block);

                if (item != null) {
                    inventory.add(item, 1);
                }
            }

            return;
        }

        Item item = gameUI.getSelectedItem();

        if (item == null || item.placeableBlock == null
                || item.placeableBlock == Blocks.nothing) {
            endConveyorDrag();
            return;
        }

        Block selectedBlock = item.placeableBlock;

        if (isDraggableConveyor(selectedBlock)) {
            handleConveyorDrag(item, selectedBlock, tileX, tileY);
            return;
        }

        endConveyorDrag();

        if (!Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)
                || gameUI.isMouseOverHotbar()) {
            return;
        }

        if (inventory.get(item) <= 0) {
            return;
        }

        boolean placed = world.placeBlock(
                selectedBlock,
                tileX,
                tileY,
                selectedBlock.canRotate ? blockRotation : 0,
                selectedBlock.canFlip && blockFlipX
        );

        if (placed) {
            inventory.remove(item, 1);
        }
    }

    private void handleConveyorDrag(Item item, Block block, int tileX, int tileY) {
        if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            if (gameUI.isMouseOverHotbar()) {
                return;
            }

            endConveyorDrag();

            draggingConveyor = true;
            dragTileX = tileX;
            dragTileY = tileY;
            dragDirectionX = 0;
            dragDirectionY = 0;

            if (inventory.get(item) > 0
                    && placeConveyor(item, block, tileX, tileY, blockRotation)) {
                dragPlacedTiles.add(tileKey(tileX, tileY));
            }
        }

        if (!draggingConveyor) {
            return;
        }

        if (!Gdx.input.isButtonPressed(Input.Buttons.RIGHT)) {
            endConveyorDrag();
            return;
        }

        if (gameUI.isMouseOverHotbar()) {
            return;
        }

        while (dragTileX != tileX || dragTileY != tileY) {
            int deltaX = tileX - dragTileX;
            int deltaY = tileY - dragTileY;

            int stepX = 0;
            int stepY = 0;

            if (deltaX != 0 && deltaY == 0) {
                stepX = Integer.signum(deltaX);
            } else if (deltaY != 0 && deltaX == 0) {
                stepY = Integer.signum(deltaY);
            } else if (dragDirectionX != 0 && deltaX != 0) {
                stepX = Integer.signum(deltaX);
            } else if (dragDirectionY != 0 && deltaY != 0) {
                stepY = Integer.signum(deltaY);
            } else if (Math.abs(deltaX) >= Math.abs(deltaY)) {
                stepX = Integer.signum(deltaX);
            } else {
                stepY = Integer.signum(deltaY);
            }

            int nextX = dragTileX + stepX;
            int nextY = dragTileY + stepY;
            int rotation = rotationForStep(stepX, stepY);

            boolean rotatePrevious = canRotatePreviousConveyor(dragTileX, dragTileY);

            if (inventory.get(item) <= 0
                    || !placeConveyor(item, block, nextX, nextY, rotation)) {
                endConveyorDrag();
                return;
            }

            if (rotatePrevious) {
                Tile previousTile = world.getTile(dragTileX, dragTileY);

                if (previousTile != null && previousTile.build != null
                        && previousTile.build.block instanceof Conveyor) {
                    previousTile.build.rotation = rotation;
                }
            }

            dragTileX = nextX;
            dragTileY = nextY;
            dragDirectionX = stepX;
            dragDirectionY = stepY;

            dragPlacedTiles.add(tileKey(nextX, nextY));
        }
    }

    private boolean canRotatePreviousConveyor(int tileX, int tileY) {
        if (dragPlacedTiles.contains(tileKey(tileX, tileY))) {
            return true;
        }

        Tile tile = world.getTile(tileX, tileY);

        if (tile == null || tile.build == null
                || !(tile.build.block instanceof Conveyor)) {
            return true;
        }

        int outputX = Conveyor.directionX(tile.build.rotation);
        int outputY = Conveyor.directionY(tile.build.rotation);

        Tile downstream = world.getTile(tileX + outputX, tileY + outputY);

        return downstream == null || downstream.build == null;
    }

    private boolean placeConveyor(Item item, Block block, int tileX, int tileY, int rotation) {
        if (inventory.get(item) <= 0) {
            return false;
        }

        if (!world.placeBlock(block, tileX, tileY, rotation, false)) {
            return false;
        }

        inventory.remove(item, 1);

        return true;
    }

    private void endConveyorDrag() {
        draggingConveyor = false;
        dragDirectionX = 0;
        dragDirectionY = 0;
        dragPlacedTiles.clear();
    }

    private static boolean isDraggableConveyor(Block block) {
        return block == Blocks.conveyor || block == Blocks.cornerConveyor;
    }

    private static int rotationForStep(int stepX, int stepY) {
        if (stepX > 0) return 0;
        if (stepX < 0) return 180;
        if (stepY > 0) return 90;
        return 270;
    }

    private static long tileKey(int x, int y) {
        return ((long) x << 32) | (y & 0xffffffffL);
    }

    public void setGameUI(GameUI gameUI) {
        this.gameUI = gameUI;
    }

    public void setWorld(World world) {
        this.world = world;
    }

    private void handleZoom() {
        if (Gdx.input.isKeyPressed(settings.getKey(Settings.Action.ZOOM_IN))) {
            camera.zoom += ZOOM_SPEED * Time.delta;
        }

        if (Gdx.input.isKeyPressed(settings.getKey(Settings.Action.ZOOM_OUT))) {
            camera.zoom -= ZOOM_SPEED * Time.delta;
        }

        camera.zoom = MathUtils.clamp(camera.zoom, MIN_ZOOM, MAX_ZOOM);
    }

    private void updateMoveParticles(boolean moving, float speed) {
        if (!moving || world == null) {
            particleTimer = 0f;
            return;
        }

        particleTimer += Time.delta;

        while (particleTimer >= PARTICLE_INTERVAL) {
            particleTimer -= PARTICLE_INTERVAL;
            spawnMoveParticle(speed);
        }
    }

    private void spawnMoveParticle(float speed) {
        int tileX = MathUtils.floor(unit.x / Vars.tileSize);
        int tileY = MathUtils.floor(unit.y / Vars.tileSize);
        Tile tile = world.getTile(tileX, tileY);

        if (tile == null || tile.floor == null) {
            return;
        }

        Color floorColor = tile.floor.color;

        Init.particleSystem.add(new Particle(
                unit.x,
                unit.y,
                MathUtils.random(-5f, 5f),
                MathUtils.random(10f, 20f),
                1.5f,
                MathUtils.random(6f, 10f),
                3f,
                new Color(
                        floorColor.r * 0.45f * 1.15f,
                        floorColor.g * 0.45f * 1.15f,
                        floorColor.b * 0.45f * 1.15f,
                        1f
                ),
                0.85f,
                -0.35f,
                ParticleShape.CIRCLE
        ));
    }

    private void updateMoveSound(boolean moving) {
        if (moving) {
            if (moveSoundId < 0L) {
                moveSoundId = Sounds.constructionDroneMove.loop();
            }
        } else if (moveSoundId >= 0L) {
            Sounds.constructionDroneMove.stop(moveSoundId);
            moveSoundId = -1L;
        }
    }

    private void applyVelocity(float moveX, float moveY) {
        float speedMultiplier = getTileMoveSpeedMultiplier();
        float targetX = moveX * unit.speed * speedMultiplier;
        float targetY = moveY * unit.speed * speedMultiplier;

        unit.velocityX += (targetX - unit.velocityX)
                * unit.accel * TICKS_PER_SECOND * Time.delta;
        unit.velocityY += (targetY - unit.velocityY)
                * unit.accel * TICKS_PER_SECOND * Time.delta;

        if (moveX == 0f) {
            unit.velocityX *= 1f - unit.drag * TICKS_PER_SECOND * Time.delta;
        }

        if (moveY == 0f) {
            unit.velocityY *= 1f - unit.drag * TICKS_PER_SECOND * Time.delta;
        }

        unit.x += unit.velocityX * Time.delta;

        if (collidesWithBlock(unit.x, unit.y)) {
            unit.x -= unit.velocityX * Time.delta;
            unit.velocityX = 0f;
        }

        unit.y += unit.velocityY * Time.delta;

        if (collidesWithBlock(unit.x, unit.y)) {
            unit.y -= unit.velocityY * Time.delta;
            unit.velocityY = 0f;
        }
    }

    private float getTileMoveSpeedMultiplier() {
        if (world == null) {
            return 1f;
        }

        int tileX = MathUtils.floor(unit.x / Vars.tileSize);
        int tileY = MathUtils.floor(unit.y / Vars.tileSize);
        Tile tile = world.getTile(tileX, tileY);

        if (tile == null || tile.floor == null) {
            return 1f;
        }

        return tile.floor.moveSpeedMultiplier;
    }

    private boolean collidesWithBlock(float x, float y) {
        if (world == null) {
            return false;
        }

        return world.collidesWithBlock(x, y, unit.size * Vars.tileSize);
    }

    private void applyRotation(float moveX, float moveY) {
        if (moveX == 0f && moveY == 0f) {
            return;
        }

        boolean a = Gdx.input.isKeyPressed(settings.getKey(Settings.Action.MOVE_LEFT));
        boolean d = Gdx.input.isKeyPressed(settings.getKey(Settings.Action.MOVE_RIGHT));
        boolean w = Gdx.input.isKeyPressed(settings.getKey(Settings.Action.MOVE_UP));
        boolean s = Gdx.input.isKeyPressed(settings.getKey(Settings.Action.MOVE_DOWN));

        float targetAngle = MathUtils.atan2(
                (a ? 1 : 0) - (d ? 1 : 0),
                (w ? 1 : 0) - (s ? 1 : 0)
        ) * MathUtils.radiansToDegrees;

        unit.rotation = MathUtils.lerpAngleDeg(
                unit.rotation,
                targetAngle,
                Math.min(1f, unit.rotateSpeed * Time.delta)
        );
    }

    private Vector3 getMouseTile() {
        mouseTile.set(Gdx.input.getX(), Gdx.input.getY(), 0f);

        camera.unproject(mouseTile);

        mouseTile.x = MathUtils.floor(mouseTile.x / Vars.tileSize);
        mouseTile.y = MathUtils.floor(mouseTile.y / Vars.tileSize);

        return mouseTile;
    }

    private boolean canRotateSelectedBlock() {
        if (gameUI == null) {
            return false;
        }

        Item item = gameUI.getSelectedItem();

        return item != null
                && item.placeableBlock != null
                && item.placeableBlock != Blocks.nothing
                && item.placeableBlock.canRotate;
    }

    private float movementAxis(Settings.Action negative, Settings.Action positive) {
        float axis = 0f;

        if (Gdx.input.isKeyPressed(settings.getKey(negative))) axis -= 1f;
        if (Gdx.input.isKeyPressed(settings.getKey(positive))) axis += 1f;

        return axis;
    }

    private boolean canFlipSelectedBlock() {
        if (gameUI == null) {
            return false;
        }

        Item item = gameUI.getSelectedItem();

        return item != null
                && item.placeableBlock != null
                && item.placeableBlock.canFlip;
    }

    public Block getSelectedBlock() {
        if (gameUI == null || gameUI.isInventoryOpen()) {
            return null;
        }

        Item item = gameUI.getSelectedItem();

        if (item == null || item.placeableBlock == null
                || item.placeableBlock == Blocks.nothing) {
            return null;
        }

        return item.placeableBlock;
    }

    public int getBlockRotation() {
        return blockRotation;
    }

    public int getMouseTileX() {
        return (int)getMouseTile().x;
    }

    public int getMouseTileY() {
        return (int)getMouseTile().y;
    }

    public boolean getBlockFlipX() {
        return blockFlipX;
    }

    public boolean isDraggingConveyor() {
        return draggingConveyor;
    }
}