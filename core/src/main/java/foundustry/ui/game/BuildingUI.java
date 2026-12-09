package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.graphics.Fonts;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import foundustry.types.recipe.Recipe;
import foundustry.ui.UI;
import foundustry.ui.UiLayout;
import foundustry.world.Building;
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.contentType.block.production.GenericCrafter;
import foundustry.world.player.inventory.Inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class BuildingUI extends UI {
    private static final int COLUMNS = 6;

    private static final float SLOT_SIZE = 42f;
    private static final float SLOT_GAP = 7f;
    private static final float PANEL_GAP = 20f;
    private static final float PANEL_WIDTH =
            COLUMNS * SLOT_SIZE + (COLUMNS - 1) * SLOT_GAP + 40f;

    private static final Color PANEL_COLOR =
            new Color(0.12f, 0.12f, 0.12f, 0.9f);

    private static final Color SLOT_COLOR =
            new Color(0.22f, 0.22f, 0.22f, 1f);

    private static final Color SELECTED_COLOR =
            new Color(0.65f, 0.55f, 0.25f, 1f);

    private static final Color PROGRESS_COLOR = Color.GREEN;

    private final Inventory inventory;
    private final List<Item> sortedItems = new ArrayList<>();

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shape = new ShapeRenderer();

    private Building building;
    private Runnable closeAction;

    private String hoveredName;

    public BuildingUI(Inventory inventory) {
        this.inventory = inventory;
        setVisible(false);
    }

    public void setBuilding(Building building) {
        this.building = building;
    }

    public void setCloseAction(Runnable closeAction) {
        this.closeAction = closeAction;
    }

    @Override
    public void update() {
        if (!isVisible() || building == null) return;

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            close();
            return;
        }

        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;

        if (isMouseOverInventory()) {
            transferItem();
            return;
        }

        if (isMouseOverBuildingPanel()) {
            if (!transferOutput()) {
                selectRecipe();
            }

            return;
        }

        close();
    }

    @Override
    public void render() {
        if (!isVisible() || building == null) return;

        hoveredName = null;

        drawBackgrounds();

        batch.begin();

        drawInventory();
        drawBuildingPanel();
        drawHoveredName();

        batch.end();
    }

    private void drawBackgrounds() {
        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(PANEL_COLOR);

        shape.rect(leftPanelX(), panelBottom(), PANEL_WIDTH, panelHeight());
        shape.rect(rightPanelX(), panelBottom(), PANEL_WIDTH, panelHeight());

        drawInventoryBackgrounds();
        drawBuildingBackgrounds();
        drawProgressBackground();

        shape.end();
    }

    private void drawInventoryBackgrounds() {
        List<Item> items = getSortedItems();

        for (int i = 0; i < items.size(); i++) {
            drawSlotBackground(
                    inventorySlotX(i),
                    inventorySlotY(i),
                    false
            );
        }
    }

    private void drawBuildingBackgrounds() {
        float x = rightPanelX() + 20f;
        float top = panelTop();

        if (building.block instanceof GenericCrafter crafter) {
            ArrayList<Recipe> recipes = getRecipes(crafter);

            for (int i = 0; i < recipes.size(); i++) {
                float slotX = x + (i % COLUMNS) * (SLOT_SIZE + SLOT_GAP);
                float slotY = recipeSlotY(i);

                drawSlotBackground(
                        slotX,
                        slotY,
                        recipes.get(i) == building.currentRecipe
                );
            }

            if (building.currentRecipe == null
                    || building.currentRecipe.inputs.getItems().isEmpty()) {
                drawSlotBackground(x, inputSlotY(), false);
            } else {
                for (int i = 0; i < building.currentRecipe.inputs.getItems().size; i++) {
                    drawSlotBackground(
                            x + i * (SLOT_SIZE + SLOT_GAP),
                            inputSlotY(),
                            false
                    );
                }
            }
        }

        if (building.block instanceof Drill) {
            drawSlotBackground(x, inputSlotY(), false);
        }

        if (building.block.fuelConsumption > 0f) {
            drawSlotBackground(x, fuelSlotY(), false);
        }

        int outputCount = building.outputInventory.getItems().size();

        if (outputCount == 0) {
            drawSlotBackground(x, outputSlotY(), false);
        } else {
            for (int i = 0; i < outputCount; i++) {
                drawSlotBackground(
                        x + (i % COLUMNS) * (SLOT_SIZE + SLOT_GAP),
                        outputSlotY() - (i / COLUMNS) * (SLOT_SIZE + SLOT_GAP),
                        false
                );
            }
        }
    }

    private void drawSlotBackground(float x, float y, boolean selected) {
        shape.setColor(selected ? SELECTED_COLOR : SLOT_COLOR);
        shape.rect(x, y, SLOT_SIZE, SLOT_SIZE);
    }

    private void drawProgressBackground() {
        float x = rightPanelX() + 20f;
        float y = panelBottom() + 25f;
        float width = PANEL_WIDTH - 40f;

        shape.setColor(SLOT_COLOR);
        shape.rect(x, y, width, 9f);

        shape.setColor(PROGRESS_COLOR);
        shape.rect(x, y, width * getProgress(), 9f);
    }

    private void drawInventory() {
        List<Item> items = getSortedItems();

        float top = panelTop();

        Fonts.ui.draw(
                batch,
                "Инвентарь",
                leftPanelX() + 20f,
                top - 30f
        );

        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);

            drawSlot(
                    inventorySlotX(i),
                    inventorySlotY(i),
                    item,
                    inventory.get(item)
            );
        }
    }

    private void drawBuildingPanel() {
        float x = rightPanelX() + 20f;
        float top = panelTop();

        Fonts.ui.draw(
                batch,
                getDisplayName(building.block.localizedName, building.block.name),
                x,
                top - 30f
        );

        if (building.block instanceof GenericCrafter crafter) {
            drawRecipes(crafter, x, top);
            drawInputs(x, top);
        } else if (building.block instanceof Drill) {
            Fonts.ui.draw(batch, "Добыча", x, top - 100f);
        }

        drawFuel(x, top);
        drawOutputs(x, top);

        Fonts.ui.draw(
                batch,
                "Прогресс",
                x,
                panelBottom() + 48f
        );
    }

    private void drawRecipes(GenericCrafter crafter, float x, float top) {
        Fonts.ui.draw(batch, "Рецепты", x, top - 75f);

        ArrayList<Recipe> recipes = getRecipes(crafter);

        for (int i = 0; i < recipes.size(); i++) {
            Recipe recipe = recipes.get(i);

            if (recipe.outputs.getItems().isEmpty()) continue;

            Item icon = recipe.outputs.getItems().first().item;

            drawSlot(
                    x + (i % COLUMNS) * (SLOT_SIZE + SLOT_GAP),
                    recipeSlotY(i),
                    icon,
                    0
            );
        }
    }

    private void drawInputs(float x, float top) {
        Fonts.ui.draw(batch, "Вход", x, top - 175f);

        if (building.currentRecipe == null) {
            drawSlot(x, inputSlotY(), null, 0);
            return;
        }

        int index = 0;

        for (ItemStack stack : building.currentRecipe.inputs.getItems()) {
            float slotX = x + index * (SLOT_SIZE + SLOT_GAP);
            int amount = building.inputInventory.get(stack.item);

            drawSlot(slotX, inputSlotY(), stack.item, amount);

            Fonts.small.draw(
                    batch,
                    amount + "/" + stack.amount,
                    slotX + 3f,
                    inputSlotY() + 9f
            );

            index++;
        }

        if (index == 0) {
            drawSlot(x, inputSlotY(), null, 0);
        }
    }

    private void drawFuel(float x, float top) {
        if (building.block.fuelConsumption <= 0f) return;

        Fonts.ui.draw(batch, "Топливо", x, top - 300f);

        Item fuel = building.currentFuel;

        if (fuel == null && !building.fuelInventory.getItems().isEmpty()) {
            fuel = building.fuelInventory.getItems().keySet().iterator().next();
        }

        int amount = fuel == null ? 0 : building.fuelInventory.get(fuel);

        if (fuel != null && building.currentFuel == fuel) {
            amount++;
        }

        drawSlot(x, fuelSlotY(), fuel, amount);

        if (fuel != null) {
            Fonts.small.draw(
                    batch,
                    "Энергия: " + (int)building.fuelEnergy,
                    x + SLOT_SIZE + 12f,
                    fuelSlotY() + SLOT_SIZE / 2f
            );
        }
    }

    private void drawOutputs(float x, float top) {
        Fonts.ui.draw(
                batch,
                "Выход",
                x,
                outputSlotY() + SLOT_SIZE + 13f
        );

        int index = 0;

        for (Map.Entry<Item, Integer> entry
                : building.outputInventory.getItems().entrySet()) {
            float slotX = x + (index % COLUMNS) * (SLOT_SIZE + SLOT_GAP);
            float slotY = outputSlotY()
                    - (index / COLUMNS) * (SLOT_SIZE + SLOT_GAP);

            drawSlot(
                    slotX,
                    slotY,
                    entry.getKey(),
                    entry.getValue()
            );

            index++;
        }

        if (index == 0) {
            drawSlot(x, outputSlotY(), null, 0);
        }
    }

    private void drawSlot(float x, float y, Item item, int amount) {
        if (item == null) return;

        if (item.region != null) {
            batch.draw(
                    item.region,
                    x + 5f,
                    y + 5f,
                    SLOT_SIZE - 10f,
                    SLOT_SIZE - 10f
            );
        }

        if (amount > 0) {
            Fonts.small.draw(
                    batch,
                    String.valueOf(amount),
                    x + 3f,
                    y + 10f
            );
        }

        if (UiLayout.mouseOver(x, y, SLOT_SIZE, SLOT_SIZE)) {
            hoveredName = getDisplayName(item.localizedName, item.name);
        }
    }

    private void drawHoveredName() {
        if (hoveredName == null) return;

        Fonts.ui.draw(
                batch,
                hoveredName,
                Gdx.input.getX() + 15f,
                Gdx.graphics.getHeight() - Gdx.input.getY() - 10f
        );
    }

    private void transferItem() {
        List<Item> items = getSortedItems();

        for (int i = 0; i < items.size(); i++) {
            if (!UiLayout.mouseOver(
                    inventorySlotX(i),
                    inventorySlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            )) {
                continue;
            }

            Item item = items.get(i);

            if (inventory.get(item) <= 0) return;

            if (building.block.fuelConsumption > 0f
                    && item.flammability > 0f
                    && item.fuelEnergy > 0f) {
                if (building.addFuel(item, 1)) {
                    inventory.remove(item, 1);
                }

                return;
            }

            if (building.block instanceof GenericCrafter
                    && building.currentRecipe != null
                    && isRecipeInput(item)) {
                building.inputInventory.add(item, 1);
                inventory.remove(item, 1);
            }

            return;
        }
    }

    private boolean transferOutput() {
        float x = rightPanelX() + 20f;
        int index = 0;

        for (Map.Entry<Item, Integer> entry
                : building.outputInventory.getItems().entrySet()) {
            float slotX = x + (index % COLUMNS) * (SLOT_SIZE + SLOT_GAP);
            float slotY = outputSlotY()
                    - (index / COLUMNS) * (SLOT_SIZE + SLOT_GAP);

            if (UiLayout.mouseOver(slotX, slotY, SLOT_SIZE, SLOT_SIZE)) {
                if (building.outputInventory.remove(entry.getKey(), 1)) {
                    inventory.add(entry.getKey(), 1);
                }

                return true;
            }

            index++;
        }

        return false;
    }

    private boolean isRecipeInput(Item item) {
        if (building.currentRecipe == null) return false;

        for (ItemStack stack : building.currentRecipe.inputs.getItems()) {
            if (stack.item == item) return true;
        }

        return false;
    }

    private void selectRecipe() {
        if (!(building.block instanceof GenericCrafter crafter)) return;
        if (building.isCrafting) return;

        ArrayList<Recipe> recipes = getRecipes(crafter);

        for (int i = 0; i < recipes.size(); i++) {
            float slotX = rightPanelX() + 20f
                    + (i % COLUMNS) * (SLOT_SIZE + SLOT_GAP);
            float slotY = recipeSlotY(i);

            if (UiLayout.mouseOver(slotX, slotY, SLOT_SIZE, SLOT_SIZE)) {
                building.selectRecipe(recipes.get(i));
                return;
            }
        }
    }

    private float getProgress() {
        if (building.block instanceof GenericCrafter
                && building.currentRecipe != null
                && building.currentRecipe.craftTime > 0f) {
            return Math.min(
                    1f,
                    building.craftProgress / building.currentRecipe.craftTime
            );
        }

        if (building.block instanceof Drill
                && building.blockData instanceof Drill.DrillState state) {
            return Math.min(1f, state.drillProgress);
        }

        return 0f;
    }

    private boolean isMouseOverInventory() {
        return UiLayout.mouseOver(
                leftPanelX(),
                panelBottom(),
                PANEL_WIDTH,
                panelHeight()
        );
    }

    private boolean isMouseOverBuildingPanel() {
        return UiLayout.mouseOver(
                rightPanelX(),
                panelBottom(),
                PANEL_WIDTH,
                panelHeight()
        );
    }

    private List<Item> getSortedItems() {
        sortedItems.clear();
        sortedItems.addAll(inventory.getItems().keySet());

        sortedItems.sort(Comparator
                .comparingInt((Item item) ->
                        item.category == null ? 0 : item.category.ordinal())
                .thenComparing(item -> item.name));

        return sortedItems;
    }

    private ArrayList<Recipe> getRecipes(GenericCrafter crafter) {
        ArrayList<Recipe> recipes = new ArrayList<>();

        for (Recipe recipe : crafter.getAvailableRecipes()) {
            recipes.add(recipe);
        }

        return recipes;
    }

    private String getDisplayName(String localizedName, String name) {
        return localizedName == null || localizedName.isBlank()
                ? name
                : localizedName;
    }

    private float panelHeight() {
        return (Gdx.graphics.getHeight() - 50f) * 0.75f;
    }

    private float panelBottom() {
        return (Gdx.graphics.getHeight() - panelHeight()) / 2f;
    }

    private float panelTop() {
        return panelBottom() + panelHeight();
    }

    private float leftPanelX() {
        return (Gdx.graphics.getWidth() - PANEL_WIDTH * 2f - PANEL_GAP) / 2f;
    }

    private float rightPanelX() {
        return leftPanelX() + PANEL_WIDTH + PANEL_GAP;
    }

    private float inventorySlotX(int index) {
        return leftPanelX() + 20f
                + (index % COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float inventorySlotY(int index) {
        return panelTop() - 65f
                - (index / COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float recipeSlotY(int index) {
        return panelTop() - 125f
                - (index / COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float inputSlotY() {
        return panelTop() - 235f;
    }

    private float fuelSlotY() {
        return panelTop() - 360f;
    }

    private float outputSlotY() {
        return panelBottom() + 65f;
    }

    private void close() {
        if (closeAction != null) {
            closeAction.run();
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        batch.dispose();
        shape.dispose();
    }
}