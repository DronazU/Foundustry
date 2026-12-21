package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import foundustry.core.audio.Sounds;
import foundustry.core.game.Settings;
import foundustry.core.game.Time;
import foundustry.types.item.Item;
import foundustry.ui.UI;
import foundustry.world.Building;
import foundustry.world.player.inventory.CraftingQueue;
import foundustry.world.player.inventory.Inventory;

public class GameUI extends UI {
    private final Inventory inventory;
    private final Settings settings;

    private final CursorStack cursor;
    private final CursorOverlay cursorOverlay = new CursorOverlay();

    private final Hotbar hotbar;
    private final InventoryUI inventoryUI;
    private final CraftingUI craftingUI;
    private final BuildingUI buildingUI;

    private final CraftingQueue craftingQueue = new CraftingQueue();

    public GameUI(Inventory inventory, Settings settings) {
        this.inventory = inventory;
        this.settings = settings;

        cursor = new CursorStack(inventory);

        hotbar = new Hotbar(inventory, settings, cursor);
        cursor.setHotbar(hotbar);
        inventoryUI = new InventoryUI(inventory, hotbar, cursor);
        craftingUI = new CraftingUI(inventory, craftingQueue, cursor);
        buildingUI = new BuildingUI(inventory, cursor);

        craftingUI.setVisible(false);
        buildingUI.setVisible(false);
        buildingUI.setCloseAction(this::closeBuilding);

        children.add(hotbar);
        children.add(inventoryUI);
        children.add(craftingUI);
        children.add(buildingUI);
    }

    @Override
    public void update() {
        cursor.beginFrame();

        if (Gdx.input.isKeyJustPressed(Input.Keys.Q) && cursor.hasItems()) {
            cursor.returnAllToInventory();
            cursor.markQHandled();
        }

        if (Gdx.input.isKeyJustPressed(settings.getKey(Settings.Action.OPEN_INVENTORY))) {
            if (buildingUI.isVisible()) {
                closeBuilding();
            } else {
                boolean visible = !inventoryUI.isVisible();

                inventoryUI.setVisible(visible);
                craftingUI.setVisible(visible);
                Sounds.buttonClick.play();
            }
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                && inventoryUI.isVisible()) {
            inventoryUI.setVisible(false);
            craftingUI.setVisible(false);
            Sounds.buttonClick.play();
        }

        craftingQueue.update(Time.delta, inventory);

        super.update();
    }

    @Override
    public void render() {
        super.render();
        cursorOverlay.render(cursor);
    }

    public void openBuilding(Building building) {
        if (building == null) return;

        inventoryUI.setVisible(false);
        craftingUI.setVisible(false);

        hotbar.setVisible(false);

        buildingUI.setBuilding(building);
        buildingUI.setVisible(true);
        Sounds.buttonClick.play();
    }

    public void closeBuilding() {
        buildingUI.setVisible(false);
        buildingUI.setBuilding(null);

        hotbar.setVisible(true);
        Sounds.buttonClick.play();
    }

    public boolean isBuildingOpen() {
        return buildingUI.isVisible();
    }

    public boolean isInventoryOpen() {
        return inventoryUI.isVisible() || buildingUI.isVisible();
    }

    public boolean isMouseOverHotbar() {
        return hotbar.isVisible() && hotbar.isMouseOver();
    }

    public Item getSelectedItem() {
        return hotbar.getSelectedItem();
    }

    public int getSelectedHotbarSlot() {
        return hotbar.getSelectedSlot();
    }

    public CursorStack getCursor() {
        return cursor;
    }

    public void setWorldHover(Item item, int amount, int actions) {
        if (isInventoryOpen()) return;
        cursor.setHover(item, amount, actions);
    }

    public void scrollHotbar(float amountY) {
        if (amountY == 0f) return;

        if (cursor.hasItems()) {
            cursor.adjustTransferAmount(amountY > 0f ? 1 : -1);
            return;
        }

        if (!buildingUI.isVisible()) {
            hotbar.scroll(amountY);
        }
    }

    public CraftingQueue getCraftingQueue() {
        return craftingQueue;
    }

    public Hotbar getHotbar() {
        return hotbar;
    }

    public void resetForWorldChange() {
        inventoryUI.setVisible(false);
        craftingUI.setVisible(false);
        buildingUI.setVisible(false);
        buildingUI.setBuilding(null);
        hotbar.setVisible(true);

        cursor.clear();
        hotbar.reset();
        craftingQueue.clear();
    }

    @Override
    public void dispose() {
        super.dispose();
        cursorOverlay.dispose();
    }
}
