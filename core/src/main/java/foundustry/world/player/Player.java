
package foundustry.world.player;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import foundustry.core.Vars;
import foundustry.core.game.Settings;
import foundustry.core.game.Time;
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
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.contentType.block.production.GenericCrafter;
import foundustry.world.player.inventory.Inventory;

import static foundustry.core.Init.camera;

public class Player {
    private static final float ZOOM_SPEED = 1f;
    private static final float MIN_ZOOM = 0.5f;
    private static final float MAX_ZOOM = 3f;
    private static final float TICKS_PER_SECOND = 60f;

    private boolean blockFlipX = false;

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

        if (gameUI != null && gameUI.isBuildingOpen()) {
            unit.velocityX = 0f;
            unit.velocityY = 0f;
            return;
        }

        if (Gdx.input.isKeyPressed(settings.getKey(Settings.Action.FLY))) {
            unit.flying = true;
        }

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

        camera.position.set(unit.x, unit.y, 0);
    }

    public void update() {
        handleInput();
        build();
    }

    public void build() {
        if (world == null || gameUI == null) {
            return;
        }

        if (gameUI.isBuildingOpen() || gameUI.isInventoryOpen()) {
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

        if (!Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            return;
        }

        Item item = gameUI.getSelectedItem();

        if (item == null || item.placeableBlock == null
                || item.placeableBlock == Blocks.nothing) {
            return;
        }

        if (inventory.get(item) <= 0) {
            return;
        }

        Block selectedBlock = item.placeableBlock;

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

    private void applyVelocity(float moveX, float moveY) {
        float targetX = moveX * unit.speed;
        float targetY = moveY * unit.speed;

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
        unit.y += unit.velocityY * Time.delta;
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
}