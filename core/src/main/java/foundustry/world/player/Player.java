
package foundustry.world.player;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.core.audio.Sounds;
import foundustry.core.game.Settings;
import foundustry.core.game.Time;
import foundustry.graphics.particle.BlockEffects;
import foundustry.graphics.particle.Particle;
import foundustry.graphics.particle.ParticleShape;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import foundustry.types.UnitType;
import foundustry.ui.game.CursorStack;
import foundustry.ui.game.GameUI;
import foundustry.ui.game.MachineTransfer;
import foundustry.ui.game.SlotInteractions;
import foundustry.ui.game.UiStyle;
import foundustry.world.Building;
import foundustry.world.Tile;
import foundustry.world.World;
import foundustry.world.contentRegister.Blocks;
import foundustry.world.contentRegister.Items;
import foundustry.world.contentRegister.UnitTypes;
import foundustry.world.contentType.block.environment.Ore;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.power.Lantern;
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
    private static final float WATER_DROWN_TIME = 8f; /* Time to drown in shallow water */
    private static final float DEEP_WATER_DROWN_TIME = 4f; /* Time to drown in deep water */
    private static final float MINING_TIME = 4f; /* Time required to mine a block */
    private static final float MINING_RANGE = 4f * Vars.tileSize; /* Maximum mining distance in pixels */
    private static final float SHOOT_INTERVAL = 0.17f; /* Delay between player shots */
    private static final float SHOT_OFFSET = 16f; /* Projectile spawn offset from player center */

    private boolean blockFlipX = false;
    private long moveSoundId = -1L;
    private float particleTimer = 0f;

    private boolean draggingConveyor = false;
    private int dragTileX;
    private int dragTileY;
    private int dragDirectionX;
    private int dragDirectionY;
    private final Set<Long> dragPlacedTiles = new HashSet<>();

    private boolean miningActive = false;
    private int miningTileX = Integer.MIN_VALUE;
    private int miningTileY = Integer.MIN_VALUE;
    private float miningProgress = 0f;

    public final Inventory inventory = new Inventory();
    private final Settings settings;

    public static boolean CheatMode = false; /* Temporary test mode: blocks and resources are not consumed */

    public static final float MAX_HEALTH = 100f; /* Player maximum health */
    public float health = MAX_HEALTH; /* Current player health */

    public UnitType unit = UnitTypes.constructionDrone; /* Player unit representation */

    public float flashlightHalfAngle = 22.5f; /* Flashlight half-angle in degrees */

    public float flashlightRange = 12f * Vars.tileSize; /* Flashlight range in pixels */

    public float buildRadius = 8f * Vars.tileSize; /* Maximum block placement distance in pixels */

    private GameUI gameUI;
    private World world;
    private int blockRotation = 0;

    private final Vector3 mouseTile = new Vector3();
    private final Vector3 mouseWorld = new Vector3(); /* Mouse position in world coordinates */
    private float shootCooldown = 0f; /* Time until the next player shot */

    private final ShapeRenderer hoverShape = new ShapeRenderer();
    private final SpriteBatch hoverBatch = new SpriteBatch();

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
        updateShooting();
        updateDrowning();
        build();
        updateMining();
    }

    // Fires minishots toward the mouse cursor while the shoot action is held.
    private void updateShooting() {
        if (shootCooldown > 0f) {
            shootCooldown = Math.max(0f, shootCooldown - Time.delta);
        }

        if (world == null || gameUI == null
                || gameUI.isBuildingOpen()
                || gameUI.isInventoryOpen()) {
            return;
        }

        if (!Gdx.input.isKeyPressed(settings.getKey(Settings.Action.SHOOT))) {
            return;
        }

        updateAimRotation();

        if (shootCooldown > 0f) return;

        float dirX = -MathUtils.sinDeg(unit.rotation);
        float dirY = MathUtils.cosDeg(unit.rotation);

        world.firePlayerShot(
                unit.x + dirX * SHOT_OFFSET,
                unit.y + dirY * SHOT_OFFSET,
                dirX,
                dirY
        );

        shootCooldown = SHOOT_INTERVAL;
    }

    // Converts the mouse screen position to world space and rotates the player toward it.
    private void updateAimRotation() {
        mouseWorld.set(Gdx.input.getX(), Gdx.input.getY(), 0f);
        camera.update();
        camera.unproject(mouseWorld);

        float dx = mouseWorld.x - unit.x;
        float dy = mouseWorld.y - unit.y;

        if (dx * dx + dy * dy < 0.01f) return;

        unit.rotation = MathUtils.atan2(-dx, dy)
                * MathUtils.radiansToDegrees;
    }

    private void resetMining() {
        miningActive = false;
        miningTileX = Integer.MIN_VALUE;
        miningTileY = Integer.MIN_VALUE;
        miningProgress = 0f;
    }

    private void updateMining() {
        if (world == null || gameUI == null
                || gameUI.isBuildingOpen()
                || gameUI.isInventoryOpen()
                || gameUI.isMouseOverHotbar()) {
            resetMining();
            return;
        }

        if (!Gdx.input.isKeyPressed(settings.getKey(Settings.Action.MINE_ORE))) {
            resetMining();
            return;
        }

        int tileX = getMouseTileX();
        int tileY = getMouseTileY();
        Tile tile = world.getTile(tileX, tileY);

        if (tile == null
                || tile.build != null
                || tile.ore == null
                || tile.ore.isDepleted()
                || tile.ore.itemDrop == null) {
            resetMining();
            return;
        }

        Ore ore = tile.ore;
        float centerX = (tileX + 0.5f) * Vars.tileSize;
        float centerY = (tileY + 0.5f) * Vars.tileSize;
        float dx = centerX - unit.x;
        float dy = centerY - unit.y;

        if (dx * dx + dy * dy > MINING_RANGE * MINING_RANGE) {
            resetMining();
            return;
        }

        if (!miningActive || miningTileX != tileX || miningTileY != tileY) {
            miningActive = true;
            miningTileX = tileX;
            miningTileY = tileY;
            miningProgress = 0f;
        }

        miningProgress += Time.delta;

        while (miningProgress >= MINING_TIME) {
            miningProgress -= MINING_TIME;

            int extracted = ore.extract(1);
            if (extracted <= 0) {
                resetMining();
                break;
            }

            inventory.add(ore.itemDrop, extracted);
            world.markTileDirty(tileX, tileY);
            spawnMiningParticles(centerX, centerY, ore.itemDrop);

            if (ore.isDepleted()) {
                resetMining();
                break;
            }
        }
    }

    private void spawnMiningParticles(float x, float y, Item item) {
        Color color = miningParticleColor(item);

        for (int i = 0; i < 7; i++) {
            float angle = MathUtils.random(0f, MathUtils.PI2);
            float speed = MathUtils.random(20f, 70f);

            Init.particleSystem.add(new Particle(
                    x,
                    y,
                    MathUtils.cos(angle) * speed,
                    MathUtils.sin(angle) * speed,
                    MathUtils.random(0.25f, 0.5f),
                    MathUtils.random(3f, 6f),
                    -2f,
                    color,
                    0.9f,
                    -1.5f,
                    ParticleShape.CIRCLE
            ));
        }
    }

    private static Color miningParticleColor(Item item) {
        if (item == Items.unrefinedCopper) {
            return new Color(1f, 0.55f, 0.25f, 1f);
        }
        if (item == Items.coal) {
            return new Color(0.25f, 0.25f, 0.28f, 1f);
        }
        if (item == Items.stone) {
            return new Color(0.75f, 0.72f, 0.65f, 1f);
        }
        return new Color(0.8f, 0.78f, 0.74f, 1f);
    }

    private void drawMiningBeam() {
        if (!miningActive || world == null) return;

        Tile tile = world.getTile(miningTileX, miningTileY);
        if (tile == null || tile.ore == null || tile.ore.isDepleted()) return;

        float endX = (miningTileX + 0.5f) * Vars.tileSize;
        float endY = (miningTileY + 0.5f) * Vars.tileSize;
        float startX = unit.x;
        float startY = unit.y;
        float dx = endX - startX;
        float dy = endY - startY;

        if (dx * dx + dy * dy < 0.0001f) return;

        float progress = MathUtils.clamp(miningProgress / MINING_TIME, 0f, 1f);
        float pulse = 0.85f
                + 0.15f * MathUtils.sin((miningProgress + Time.time) * 16f);
        float coreBoost = 0.55f + 0.45f * progress;
        float tileSize = Vars.tileSize;

        hoverShape.setProjectionMatrix(Init.camera.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        hoverShape.begin(ShapeRenderer.ShapeType.Filled);

        hoverShape.setColor(1f, 0.42f, 0.12f, 0.14f * pulse);
        hoverShape.rectLine(startX, startY, endX, endY, 0.26f * tileSize);

        hoverShape.setColor(1f, 0.58f, 0.18f, 0.55f * pulse * coreBoost);
        hoverShape.rectLine(startX, startY, endX, endY, 0.085f * tileSize);

        hoverShape.setColor(1f, 0.9f, 0.62f, 0.9f * pulse * coreBoost);
        hoverShape.rectLine(startX, startY, endX, endY, 0.032f * tileSize);

        hoverShape.setColor(1f, 0.55f, 0.18f, 0.22f * pulse);
        hoverShape.circle(endX, endY, (0.14f + 0.08f * progress) * tileSize, 20);

        hoverShape.setColor(1f, 0.88f, 0.6f, 0.55f * pulse * coreBoost);
        hoverShape.circle(endX, endY, (0.05f + 0.04f * progress) * tileSize, 16);

        hoverShape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // Tracks drowning progress in water and respawns the player on death.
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

    // Spawns death particles and respawns the player at the world spawn point.
    private void kill() {
        Sounds.unitExplode.play();
        spawnExplosionParticles();
        updateMoveSound(false);
        respawn();
    }

    // Applies player damage and kills the player at zero health.
    public void damage(float amount) {
        if (world == null || amount <= 0f || health <= 0f) return;

        health = Math.max(0f, health - amount);

        if (health <= 0f) {
            kill();
        }
    }

    // Restores full player health.
    public void resetHealth() {
        health = MAX_HEALTH;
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
        health = MAX_HEALTH;
        shootCooldown = 0f;
        particleTimer = 0f;
        resetMining();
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
        Tile tile = world.getTile(tileX, tileY);
        Building targetBuilding = tile == null ? null : tile.build;
        CursorStack cursor = gameUI.getCursor();
        boolean mouseOverHotbar = gameUI.isMouseOverHotbar();

        boolean leftJust = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean rightJust = Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);
        boolean ctrl = SlotInteractions.isCtrlDown();

        if (!mouseOverHotbar) {
            handleWorldQ(tile, cursor);
            updateWorldHover(tile, targetBuilding, cursor);
        }

        if (!mouseOverHotbar
                && ctrl
                && (leftJust || rightJust)
                && targetBuilding != null
                && isProductionMachine(targetBuilding)) {
            boolean half = rightJust && !leftJust;
            quickInsertIntoMachine(targetBuilding, cursor, half);
            return;
        }

        if (leftJust && !ctrl && !mouseOverHotbar) {
            if (targetBuilding != null && isProductionMachine(targetBuilding)) {
                gameUI.openBuilding(targetBuilding);
                return;
            }
        }

        if (!mouseOverHotbar
                && Gdx.input.isButtonJustPressed(Input.Buttons.MIDDLE)) {
            removeHoveredBlock(tileX, tileY);
            return;
        }

        if (Gdx.input.isButtonPressed(Input.Buttons.RIGHT)
                && !mouseOverHotbar
                && targetBuilding != null) {
            endConveyorDrag();
            removeHoveredBlock(tileX, tileY);
            return;
        }

        Item item = getActiveItem();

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

        if (!leftJust || gameUI.isMouseOverHotbar()) {
            return;
        }

        if ((!CheatMode && getPlacementStock(item, cursor) <= 0)
                || !isWithinBuildRange(tileX, tileY, selectedBlock)) {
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
            consumePlacementItem(item, cursor);
            playBlockPlaced(selectedBlock, tileX, tileY);
        }
    }

    private void playBlockPlaced(Block block, int tileX, int tileY) {
        BlockEffects.spawnPlaceEffect(world, block, tileX, tileY);
        Sounds.build.play();
    }

    // Uses the cursor stack before the hotbar selection as the active building item.
    private Item getActiveItem() {
        if (gameUI == null) {
            return null;
        }

        CursorStack cursor = gameUI.getCursor();
        if (cursor != null && cursor.hasItems()) {
            return cursor.getItem();
        }

        return gameUI.getSelectedItem();
    }

    private static boolean isCursorSource(CursorStack cursor, Item item) {
        return cursor != null && cursor.hasItems() && cursor.getItem() == item;
    }

    private int getPlacementStock(Item item, CursorStack cursor) {
        if (isCursorSource(cursor, item)) {
            return cursor.getAmount();
        }

        return inventory.get(item);
    }

    private void consumePlacementItem(Item item, CursorStack cursor) {
        if (CheatMode) {
            return;
        }

        if (isCursorSource(cursor, item)) {
            cursor.remove(1);
        } else {
            inventory.remove(item, 1);
        }
    }

    private void removeHoveredBlock(int tileX, int tileY) {
        Building building = world.removeBlock(tileX, tileY);

        if (building != null) {
            Item item = Items.getByBlock(building.block);

            if (item != null) {
                inventory.add(item, 1);
            }

            BlockEffects.spawnRemoveEffect(
                    world,
                    building.block,
                    building.tileX,
                    building.tileY
            );
            Sounds.buildBreak.play();
        }
    }

    private boolean isProductionMachine(Building building) {
        return building != null
                && (building.block instanceof GenericCrafter
                || building.block instanceof Drill
                || building.block instanceof Lantern);
    }

    private void handleWorldQ(Tile tile, CursorStack cursor) {
        if (!Gdx.input.isKeyJustPressed(Input.Keys.Q)) return;
        if (cursor.wasQHandled()) return;

        if (cursor.hasItems()) {
            cursor.returnAllToInventory();
            cursor.markQHandled();
            return;
        }

        Item pipette = resolveWorldPipetteItem(tile);
        if (pipette != null && cursor.pipette(pipette)) {
            cursor.markQHandled();
        }
    }

    private void updateWorldHover(
            Tile tile,
            Building targetBuilding,
            CursorStack cursor
    ) {
        if (tile == null) return;

        if (cursor.hasItems()) {
            if (isProductionMachine(targetBuilding)) {
                boolean compatible = MachineTransfer.canInsert(
                        targetBuilding,
                        cursor.getItem()
                );
                int actions = CursorStack.ACTION_Q;
                if (compatible) {
                    actions |= CursorStack.ACTION_CTRL_LMB
                            | CursorStack.ACTION_CTRL_RMB;
                }
                cursor.setHover(cursor.getItem(), cursor.getAmount(), actions);
            }
            return;
        }

        Item hoveredItem = resolveWorldPipetteItem(tile);
        if (hoveredItem != null && inventory.get(hoveredItem) > 0) {
            cursor.setHover(
                    hoveredItem,
                    inventory.get(hoveredItem),
                    CursorStack.ACTION_Q
            );
        }
    }

    private Item resolveWorldPipetteItem(Tile tile) {
        if (tile == null) return null;

        if (tile.build != null) {
            Item blockItem = Items.getByBlock(tile.build.block);
            if (blockItem != null && inventory.get(blockItem) > 0) {
                return blockItem;
            }

            if (tile.build.block instanceof GenericCrafter
                    && tile.build.currentRecipe != null) {
                for (ItemStack stack : tile.build.currentRecipe.outputs.getItems()) {
                    if (inventory.get(stack.item) > 0) return stack.item;
                }
                for (ItemStack stack : tile.build.currentRecipe.inputs.getItems()) {
                    if (inventory.get(stack.item) > 0) return stack.item;
                }
            }
        }

        if (tile.conveyorItems.size > 0) {
            for (int i = 0; i < tile.conveyorItems.size; i++) {
                Item item = tile.conveyorItems.get(i).item;
                if (inventory.get(item) > 0) return item;
            }
        }

        if (tile.ore != null
                && !tile.ore.isDepleted()
                && tile.ore.itemDrop != null) {
            return tile.ore.itemDrop;
        }

        return null;
    }

    private int quickInsertIntoMachine(
            Building target,
            CursorStack cursor,
            boolean half
    ) {
        if (cursor.hasItems()) {
            int amount = half
                    ? (cursor.getAmount() + 1) / 2
                    : cursor.getAmount();
            return MachineTransfer.insertCursor(cursor, target, amount);
        }

        Item selected = gameUI.getSelectedItem();
        if (selected == null) return 0;

        int stock = inventory.get(selected);
        if (stock <= 0 || !MachineTransfer.canInsert(target, selected)) {
            return 0;
        }

        int amount = half ? (stock + 1) / 2 : stock;
        return MachineTransfer.insertFromPlayer(
                inventory,
                target,
                selected,
                amount
        );
    }

    // Draws mining beam and machine transfer previews over the world.
    public void renderWorldOverlay() {
        if (world == null || gameUI == null) return;

        drawMiningBeam();

        if (gameUI.isInventoryOpen()) return;
        if (gameUI.isMouseOverHotbar()) return;

        CursorStack cursor = gameUI.getCursor();
        int tileX = getMouseTileX();
        int tileY = getMouseTileY();
        Tile tile = world.getTile(tileX, tileY);
        if (tile == null || tile.build == null) return;

        Building building = tile.build;
        if (!isProductionMachine(building)) return;

        boolean holding = cursor.hasItems();
        boolean compatible = holding
                && MachineTransfer.canInsert(building, cursor.getItem());

        Color highlight = holding
                ? (compatible ? UiStyle.VALID_BORDER : UiStyle.INVALID_BORDER)
                : UiStyle.SELECTED_BORDER;

        float size = Vars.tileSize * building.getSize();
        float x = building.tileX * Vars.tileSize;
        float y = building.tileY * Vars.tileSize;

        hoverShape.setProjectionMatrix(Init.camera.combined);
        hoverShape.begin(ShapeRenderer.ShapeType.Filled);

        hoverShape.setColor(
                highlight.r,
                highlight.g,
                highlight.b,
                0.11f
        );
        hoverShape.rect(x, y, size, size);

        hoverShape.setColor(
                highlight.r,
                highlight.g,
                highlight.b,
                0.85f
        );
        float border = 2f;
        hoverShape.rect(x, y, size, border);
        hoverShape.rect(x, y + size - border, size, border);
        hoverShape.rect(x, y, border, size);
        hoverShape.rect(x + size - border, y, border, size);

        hoverShape.end();

        if (holding) {
            float iconSize = Math.min(size * 0.55f, Vars.tileSize * 1.25f);
            float iconX = x + (size - iconSize) / 2f;
            float iconY = y + (size - iconSize) / 2f;

            hoverBatch.setProjectionMatrix(Init.camera.combined);
            hoverBatch.begin();

            if (compatible) {
                UiStyle.drawItem(
                        hoverBatch,
                        cursor.getItem(),
                        iconX,
                        iconY,
                        iconSize,
                        0.42f
                );
            } else {
                UiStyle.drawItemTinted(
                        hoverBatch,
                        cursor.getItem(),
                        iconX,
                        iconY,
                        iconSize,
                        UiStyle.INVALID_BORDER,
                        0.30f
                );
            }

            hoverBatch.end();
        }
    }

    public void dispose() {
        hoverBatch.dispose();
        hoverShape.dispose();
    }

    private void handleConveyorDrag(Item item, Block block, int tileX, int tileY) {
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            if (gameUI.isMouseOverHotbar()) {
                return;
            }

            endConveyorDrag();

            draggingConveyor = true;
            dragTileX = tileX;
            dragTileY = tileY;
            dragDirectionX = 0;
            dragDirectionY = 0;

            if ((CheatMode || getPlacementStock(item, gameUI.getCursor()) > 0)
                    && placeConveyor(item, block, tileX, tileY, blockRotation)) {
                dragPlacedTiles.add(tileKey(tileX, tileY));
            }
        }

        if (!draggingConveyor) {
            return;
        }

        if (!Gdx.input.isButtonPressed(Input.Buttons.LEFT)) {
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

            if ((!CheatMode && getPlacementStock(item, gameUI.getCursor()) <= 0)
                    || !placeConveyor(item, block, nextX, nextY, rotation)) {
                endConveyorDrag();
                return;
            }

            if (rotatePrevious) {
                Tile previousTile = world.getTile(dragTileX, dragTileY);

                if (previousTile != null && previousTile.build != null
                        && previousTile.build.block instanceof Conveyor) {
                    previousTile.build.rotation = rotation;
                    world.markTileDirty(dragTileX, dragTileY);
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
        CursorStack cursor = gameUI == null ? null : gameUI.getCursor();
        if ((!CheatMode && getPlacementStock(item, cursor) <= 0)
                || !isWithinBuildRange(tileX, tileY, block)) {
            return false;
        }

        if (!world.placeBlock(block, tileX, tileY, rotation, false)) {
            return false;
        }

        consumePlacementItem(item, cursor);
        playBlockPlaced(block, tileX, tileY);

        return true;
    }

    public void endConveyorDrag() {
        draggingConveyor = false;
        dragDirectionX = 0;
        dragDirectionY = 0;
        dragPlacedTiles.clear();
    }

    // Stops movement sounds, mining and conveyor dragging when leaving gameplay.
    public void stopActivities() {
        updateMoveSound(false);
        endConveyorDrag();
        resetMining();
    }

    private static boolean isDraggableConveyor(Block block) {
        return block == Blocks.conveyor;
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
        Item item = getActiveItem();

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
        Item item = getActiveItem();

        return item != null
                && item.placeableBlock != null
                && item.placeableBlock.canFlip;
    }

    public Block getSelectedBlock() {
        if (gameUI == null || gameUI.isInventoryOpen()) {
            return null;
        }

        Item item = getActiveItem();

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

    public boolean isWithinBuildRange(int tileX, int tileY, Block block) {
        float blockSize = block == null ? 1f : Math.max(1f, block.size);
        float blockCenterX = (tileX + blockSize / 2f) * Vars.tileSize;
        float blockCenterY = (tileY + blockSize / 2f) * Vars.tileSize;

        float dx = blockCenterX - unit.x;
        float dy = blockCenterY - unit.y;
        float radius = Math.max(0f, buildRadius);

        return dx * dx + dy * dy <= radius * radius + 0.0001f;
    }

    public boolean isDraggingConveyor() {
        return draggingConveyor;
    }
}