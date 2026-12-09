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

    private static final float SLOT_SIZE = 52f;
    private static final float SLOT_GAP = 7f;
    private static final float PANEL_GAP = 20f;
    private static final float PANEL_WIDTH =
            COLUMNS * SLOT_SIZE + (COLUMNS - 1) * SLOT_GAP + 40f;

    private static final float PANEL_BOTTOM = 60f;
    private static final float PANEL_TOP_MARGIN = 60f;

    private static final Color PANEL_COLOR =
            new Color(0.12f, 0.12f, 0.12f, 0.85f);

    private static final Color SLOT_COLOR =
            new Color(0.22f, 0.22f, 0.22f, 1f);

    private static final Color SELECTED_COLOR =
            new Color(0.65f, 0.55f, 0.25f, 1f);

    private final Inventory inventory;
    private final List<Item> sortedItems = new ArrayList<>();

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shape = new ShapeRenderer();

    private Building building;
    private Runnable closeAction;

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

        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return;
        }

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

        drawPanels();
        drawInventory();
        drawBuildingPanel();
    }

    private void drawPanels() {
        float panelY = PANEL_BOTTOM;
        float panelHeight = Gdx.graphics.getHeight()
                - PANEL_BOTTOM - PANEL_TOP_MARGIN;

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(PANEL_COLOR);

        shape.rect(leftPanelX(), panelY, PANEL_WIDTH, panelHeight);
        shape.rect(rightPanelX(), panelY, PANEL_WIDTH, panelHeight);

        shape.end();
    }

    private void drawInventory() {
        List<Item> items = getSortedItems();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < items.size(); i++) {
            shape.setColor(SLOT_COLOR);

            shape.rect(
                    inventorySlotX(i),
                    inventorySlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            );
        }

        shape.end();

        batch.begin();

        Fonts.ui.draw(
                batch,
                "Инвентарь",
                leftPanelX() + 20f,
                Gdx.graphics.getHeight() - 90f
        );

        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);

            float x = inventorySlotX(i);
            float y = inventorySlotY(i);

            if (item.region != null) {
                batch.draw(
                        item.region,
                        x + 7f,
                        y + 7f,
                        38f,
                        38f
                );
            }

            Fonts.ui.draw(
                    batch,
                    String.valueOf(inventory.get(item)),
                    x + SLOT_SIZE - 23f,
                    y + 8f
            );
        }

        batch.end();
    }

    private void drawBuildingPanel() {
        float x = rightPanelX() + 20f;
        float top = Gdx.graphics.getHeight();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        if (building.block instanceof GenericCrafter crafter) {
            ArrayList<Recipe> recipes = getRecipes(crafter);

            for (int i = 0; i < recipes.size(); i++) {
                shape.setColor(recipes.get(i) == building.currentRecipe
                        ? SELECTED_COLOR
                        : SLOT_COLOR);

                shape.rect(
                        x,
                        top - 155f - i * 42f,
                        PANEL_WIDTH - 40f,
                        34f
                );
            }
        }

        shape.setColor(SLOT_COLOR);
        shape.rect(x, 205f, PANEL_WIDTH - 40f, 12f);

        float progress = getProgress();

        shape.setColor(Color.GREEN);
        shape.rect(
                x,
                205f,
                (PANEL_WIDTH - 40f) * progress,
                12f
        );

        shape.end();

        batch.begin();

        Fonts.ui.draw(
                batch,
                building.block.name,
                x,
                top - 90f
        );

        if (building.block instanceof GenericCrafter crafter) {
            drawRecipes(crafter, x, top);
            drawRecipeContents(x, top);
            Fonts.ui.draw(batch, "Прогресс", x, 235f);
        } else if (building.block instanceof Drill) {
            Fonts.ui.draw(batch, "Бур", x, top - 130f);
            Fonts.ui.draw(batch, "Прогресс добычи", x, 235f);
        }

        drawFuel(x, top);
        drawOutputs(x);

        batch.end();
    }

    private void drawRecipes(GenericCrafter crafter, float x, float top) {
        ArrayList<Recipe> recipes = getRecipes(crafter);

        Fonts.ui.draw(batch, "Рецепты", x, top - 125f);

        for (int i = 0; i < recipes.size(); i++) {
            Recipe recipe = recipes.get(i);

            Fonts.ui.draw(
                    batch,
                    recipe.displayName,
                    x + 8f,
                    top - 155f - i * 42f + 24f
            );
        }
    }

    private void drawRecipeContents(float x, float top) {
        Recipe recipe = building.currentRecipe;

        float y = top - 190f;

        if (recipe == null) {
            Fonts.ui.draw(batch, "Выберите рецепт", x, y);
            return;
        }

        Fonts.ui.draw(batch, "Ингредиенты", x, y);

        y -= 28f;

        for (ItemStack stack : recipe.inputs.getItems()) {
            drawItemLine(
                    stack.item,
                    building.inputInventory.get(stack.item),
                    stack.amount,
                    x,
                    y
            );

            y -= 28f;
        }

        y -= 5f;

        Fonts.ui.draw(batch, "Результат", x, y);

        y -= 28f;

        for (ItemStack stack : recipe.outputs.getItems()) {
            drawItemLine(
                    stack.item,
                    building.outputInventory.get(stack.item),
                    stack.amount,
                    x,
                    y
            );

            y -= 28f;
        }
    }

    private void drawFuel(float x, float top) {
        if (building.block.fuelConsumption <= 0f) return;

        float y = building.block instanceof GenericCrafter
                ? 300f
                : top - 190f;

        Fonts.ui.draw(batch, "Топливо", x, y);

        y -= 28f;

        if (building.currentFuel != null) {
            drawItemLine(
                    building.currentFuel,
                    1,
                    0,
                    x,
                    y
            );

            Fonts.ui.draw(
                    batch,
                    "Энергия: " + (int)building.fuelEnergy,
                    x + 180f,
                    y
            );

            y -= 28f;
        }

        for (Map.Entry<Item, Integer> entry
                : building.fuelInventory.getItems().entrySet()) {
            drawItemLine(
                    entry.getKey(),
                    entry.getValue(),
                    0,
                    x,
                    y
            );

            y -= 28f;
        }
    }

    private void drawOutputs(float x) {
        float y = 145f;

        Fonts.ui.draw(batch, "Выходной инвентарь", x, y);

        y -= 28f;

        for (Map.Entry<Item, Integer> entry
                : building.outputInventory.getItems().entrySet()) {
            drawItemLine(
                    entry.getKey(),
                    entry.getValue(),
                    0,
                    x,
                    y
            );

            y -= 28f;
        }
    }

    private void drawItemLine(
            Item item,
            int amount,
            int required,
            float x,
            float y
    ) {
        if (item.region != null) {
            batch.draw(item.region, x, y - 18f, 22f, 22f);
        }

        String text = item.name + ": " + amount;

        if (required > 0) {
            text += " / " + required;
        }

        Fonts.ui.draw(batch, text, x + 30f, y);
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

        float top = Gdx.graphics.getHeight();

        for (int i = 0; i < recipes.size(); i++) {
            float y = top - 155f - i * 42f;

            if (UiLayout.mouseOver(
                    rightPanelX() + 20f,
                    y,
                    PANEL_WIDTH - 40f,
                    34f
            )) {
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

        if (building.blockData instanceof Drill.DrillState state) {
            return Math.min(1f, state.drillProgress);
        }

        return 0f;
    }

    private boolean isMouseOverInventory() {
        return UiLayout.mouseOver(
                leftPanelX(),
                PANEL_BOTTOM,
                PANEL_WIDTH,
                Gdx.graphics.getHeight() - PANEL_BOTTOM - PANEL_TOP_MARGIN
        );
    }

    private boolean isMouseOverBuildingPanel() {
        return UiLayout.mouseOver(
                rightPanelX(),
                PANEL_BOTTOM,
                PANEL_WIDTH,
                Gdx.graphics.getHeight() - PANEL_BOTTOM - PANEL_TOP_MARGIN
        );
    }

    private List<Item> getSortedItems() {
        sortedItems.clear();
        sortedItems.addAll(inventory.getItems().keySet());

        sortedItems.sort(Comparator
                .comparingInt((Item item) -> item.category.ordinal())
                .thenComparing(item -> item.name));

        return sortedItems;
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
        return Gdx.graphics.getHeight() - 160f
                - (index / COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private void close() {
        if (closeAction != null) {
            closeAction.run();
        }
    }

    private ArrayList<Recipe> getRecipes(GenericCrafter crafter) {
        ArrayList<Recipe> recipes = new ArrayList<>();

        for (Recipe recipe : crafter.getAvailableRecipes()) {
            recipes.add(recipe);
        }

        return recipes;
    }

    private boolean transferOutput() {
        float x = rightPanelX() + 20f;
        float y = 117f;

        for (Map.Entry<Item, Integer> entry
                : building.outputInventory.getItems().entrySet()) {
            if (UiLayout.mouseOver(
                    x,
                    y - 22f,
                    PANEL_WIDTH - 40f,
                    26f
            )) {
                if (building.outputInventory.remove(entry.getKey(), 1)) {
                    inventory.add(entry.getKey(), 1);
                }

                return true;
            }

            y -= 28f;
        }

        return false;
    }

    @Override
    public void dispose() {
        super.dispose();
        batch.dispose();
        shape.dispose();
    }
}