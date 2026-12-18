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

    private final Hotbar hotbar;
    private final InventoryUI inventoryUI;
    private final CraftingUI craftingUI;
    private final BuildingUI buildingUI;

    private final CraftingQueue craftingQueue = new CraftingQueue();

    public GameUI(Inventory inventory, Settings settings) {
        this.inventory = inventory;
        this.settings = settings;

        hotbar = new Hotbar(inventory, settings);
        inventoryUI = new InventoryUI(inventory, hotbar);
        craftingUI = new CraftingUI(inventory, craftingQueue);
        buildingUI = new BuildingUI(inventory);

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
        if (Gdx.input.isKeyJustPressed(settings.getKey(Settings.Action.OPEN_INVENTORY))) {
            if (buildingUI.isVisible()) {
                closeBuilding();
            } else {
                boolean visible = !inventoryUI.isVisible();

                inventoryUI.setVisible(visible);
                craftingUI.setVisible(visible);
                Sounds.buttonClick.play();
            }
        }

        craftingQueue.update(Time.delta, inventory);

        super.update();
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

    public void scrollHotbar(float amountY) {
        if (!buildingUI.isVisible()) {
            hotbar.scroll(amountY);
        }
    }

    public CraftingQueue getCraftingQueue() {
        return craftingQueue;
    }
}