package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.graphics.Fonts;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import foundustry.types.recipe.Recipe;
import foundustry.ui.UI;
import foundustry.ui.UiLayout;
import foundustry.world.Building;
import foundustry.world.contentType.block.power.Lantern;
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.contentType.block.production.GenericCrafter;
import foundustry.world.player.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;

public class BuildingUI extends UI {

    private static final int COLUMNS = 7;
    private static final int INVENTORY_ROWS = 8;
    private static final int INVENTORY_SLOT_COUNT = COLUMNS * INVENTORY_ROWS;
    private static final int OUTPUT_SLOT_COUNT = COLUMNS;

    private static final float SLOT_SIZE = 48f;
    private static final float SLOT_GAP = 6f;
    private static final float PANEL_SIDE_MARGIN = 20f;
    private static final float PANEL_GAP = 18f;

    private static final float PANEL_WIDTH =
            COLUMNS * SLOT_SIZE
                    + (COLUMNS - 1) * SLOT_GAP
                    + PANEL_SIDE_MARGIN * 2f;

    private static final float INVENTORY_TOP_MARGIN = 82f;

    private static final int RECIPE_COLUMNS = 2;
    private static final int FUEL_COLUMNS = 2;
    private static final float PREVIEW_SIZE = 104f;
    private static final float PREVIEW_GAP = 12f;
    private static final float FLOW_GAP = 8f;
    private static final float FLOW_TOP_MARGIN = 50f;
    private static final float RECIPE_TOP_DEPTH = 92f;
    private static final float FUEL_TOP_DEPTH = PREVIEW_SIZE + 12f;

    private static final class InputSlot {
        final Item item;
        final int required;
        final boolean recipeInput;

        InputSlot(Item item, int required, boolean recipeInput) {
            this.item = item;
            this.required = required;
            this.recipeInput = recipeInput;
        }
    }

    private final Inventory inventory;
    private final CursorStack cursor;

    private final InventoryGrid inventoryGrid = new InventoryGrid(INVENTORY_SLOT_COUNT);
    private final InventoryGrid outputGrid = new InventoryGrid(OUTPUT_SLOT_COUNT);

    private final List<InputSlot> inputSlots = new ArrayList<>();
    private final List<Item> fuelDisplayItems = new ArrayList<>();

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shape = new ShapeRenderer();

    private Building building;
    private Runnable closeAction;

    public BuildingUI(Inventory inventory, CursorStack cursor) {
        this.inventory = inventory;
        this.cursor = cursor;

        setVisible(false);
    }

    public void setBuilding(Building building) {
        this.building = building;
        outputGrid.clear();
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

        syncGrids();

        if (handleInventoryHover()) return;
        if (handleRecipeHover()) return;
        if (handleInputHover()) return;
        if (handleFuelHover()) return;
        if (handleOutputHover()) return;

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
                && !isMouseOverInventoryPanel()
                && !isMouseOverBuildingPanel()) {
            close();
        }
    }

    private void syncGrids() {
        inventoryGrid.sync(inventory);
        outputGrid.sync(building.outputInventory);
        rebuildInputSlots();
        rebuildFuelDisplayItems();
    }

    private boolean handleInventoryHover() {
        for (int i = 0; i < inventoryGrid.size(); i++) {
            if (!UiLayout.mouseOver(
                    inventorySlotX(i),
                    inventorySlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            )) {
                continue;
            }

            Item item = inventoryGrid.get(i);
            int amount = item == null ? 0 : inventoryGrid.getAmount(i);
            boolean canInsert = item != null
                    && amount > 0
                    && MachineTransfer.canInsert(building, item);

            int actions = SlotInteractions.storageHoverActions(
                    cursor,
                    item,
                    amount,
                    canInsert
            );

            if (item != null && amount > 0) {
                cursor.setHover(item, amount, actions);
            } else if (cursor.hasItems()) {
                cursor.setHover(cursor.getItem(), cursor.getAmount(), actions);
            }

            if (SlotInteractions.handleQ(cursor, item, inventory, inventoryGrid)) {
                return true;
            }

            int button = pressedButton();
            if (button >= 0) {
                SlotInteractions.handleStorageSlot(
                        inventory,
                        inventoryGrid,
                        i,
                        cursor,
                        button,
                        SlotInteractions.isShiftDown(),
                        SlotInteractions.isCtrlDown(),
                        (playerInventory, itemType, availableAmount) ->
                                MachineTransfer.insertFromPlayer(
                                        playerInventory,
                                        building,
                                        itemType,
                                        availableAmount
                                )
                );

                syncGrids();
                cursor.consumePointer();
            }

            return true;
        }

        return false;
    }

    private boolean handleRecipeHover() {
        if (!(building.block instanceof GenericCrafter crafter)) return false;

        ArrayList<Recipe> recipes = getRecipes(crafter);

        for (int i = 0; i < recipes.size(); i++) {
            if (!UiLayout.mouseOver(
                    recipeSlotX(i),
                    recipeSlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            )) {
                continue;
            }

            Recipe recipe = recipes.get(i);
            Item icon = recipe.outputs.getItems().isEmpty()
                    ? null
                    : recipe.outputs.getItems().first().item;
            int outputAmount = recipe.outputs.getItems().isEmpty()
                    ? 0
                    : recipe.outputs.getItems().first().amount;

            if (icon != null) {
                int actions = CursorStack.ACTION_SELECT_RECIPE;
                if (cursor.hasItems() || inventory.get(icon) > 0) {
                    actions |= CursorStack.ACTION_Q;
                }
                cursor.setHover(icon, outputAmount, actions);

                if (SlotInteractions.handleQ(cursor, icon, inventory, null)) {
                    return true;
                }
            }

            if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                building.selectRecipe(recipe);
                cursor.consumePointer();
            }

            return true;
        }

        return false;
    }

    private boolean handleInputHover() {
        if (!(building.block instanceof GenericCrafter)) return false;

        rebuildInputSlots();

        for (int i = 0; i < inputSlots.size() && i < COLUMNS; i++) {
            if (!UiLayout.mouseOver(
                    inputSlotX(i),
                    inputSlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            )) {
                continue;
            }

            InputSlot slot = inputSlots.get(i);
            int stored = slot.item == null
                    ? 0
                    : building.inputInventory.get(slot.item);

            boolean cursorMatches = slot.item != null
                    && cursor.hasItems()
                    && cursor.getItem() == slot.item;

            boolean canAccept = slot.recipeInput
                    && cursorMatches
                    && roomFor(building.inputInventory, slot.item) > 0;

            int actions = machineHoverActions(
                    slot.item,
                    stored,
                    canAccept,
                    slot.recipeInput && slot.item != null,
                    slot.item != null
            );

            if (slot.item != null) {
                cursor.setHover(slot.item, stored, actions);
            } else if (cursor.hasItems()) {
                cursor.setHover(cursor.getItem(), cursor.getAmount(), actions);
            }

            if (SlotInteractions.handleQ(cursor, slot.item, inventory, null)) {
                return true;
            }

            int button = pressedButton();
            if (button >= 0) {
                handleMachineSlot(
                        building.inputInventory,
                        slot.item,
                        stored,
                        button,
                        SlotInteractions.isShiftDown(),
                        SlotInteractions.isCtrlDown(),
                        true,
                        slot.recipeInput && slot.item != null
                );

                cursor.consumePointer();
            }

            return true;
        }

        return false;
    }

    private boolean handleFuelHover() {
        if (building.block.fuelConsumption <= 0f) return false;

        rebuildFuelDisplayItems();

        for (int i = 0; i < fuelDisplayItems.size() && i < COLUMNS; i++) {
            if (!UiLayout.mouseOver(
                    fuelSlotX(i),
                    fuelSlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            )) {
                continue;
            }

            Item slotItem = fuelDisplayItems.get(i);
            int stored = slotItem == null
                    ? 0
                    : building.fuelInventory.get(slotItem);
            int displayAmount = stored
                    + (slotItem != null && building.currentFuel == slotItem ? 1 : 0);

            boolean cursorCanInsert = cursor.hasItems()
                    && MachineTransfer.isFuel(cursor.getItem())
                    && (slotItem == null || slotItem == cursor.getItem())
                    && roomFor(building.fuelInventory, cursor.getItem()) > 0;

            int actions = machineHoverActions(
                    slotItem,
                    displayAmount,
                    cursorCanInsert,
                    true,
                    slotItem != null
            );

            if (slotItem != null) {
                cursor.setHover(slotItem, displayAmount, actions);
            } else if (cursor.hasItems()) {
                cursor.setHover(cursor.getItem(), cursor.getAmount(), actions);
            }

            if (SlotInteractions.handleQ(cursor, slotItem, inventory, null)) {
                return true;
            }

            int button = pressedButton();
            if (button >= 0) {
                handleMachineSlot(
                        building.fuelInventory,
                        slotItem,
                        stored,
                        button,
                        SlotInteractions.isShiftDown(),
                        SlotInteractions.isCtrlDown(),
                        true,
                        cursorCanInsert
                );

                cursor.consumePointer();
            }

            return true;
        }

        return false;
    }

    private boolean handleOutputHover() {
        for (int i = 0; i < outputGrid.size(); i++) {
            if (!UiLayout.mouseOver(
                    outputSlotX(i),
                    outputSlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            )) {
                continue;
            }

            Item item = outputGrid.get(i);
            int stored = item == null ? 0 : outputGrid.getAmount(i);

            int actions = machineHoverActions(
                    item,
                    stored,
                    false,
                    false,
                    item != null
            );

            if (item != null) {
                cursor.setHover(item, stored, actions);
            } else if (cursor.hasItems()) {
                cursor.setHover(cursor.getItem(), cursor.getAmount(), actions);
            }

            if (SlotInteractions.handleQ(cursor, item, inventory, null)) {
                return true;
            }

            int button = pressedButton();
            if (button >= 0) {
                handleMachineSlot(
                        building.outputInventory,
                        item,
                        stored,
                        button,
                        SlotInteractions.isShiftDown(),
                        SlotInteractions.isCtrlDown(),
                        true,
                        false
                );

                outputGrid.sync(building.outputInventory);
                cursor.consumePointer();
            }

            return true;
        }

        return false;
    }

    private int machineHoverActions(
            Item slotItem,
            int stored,
            boolean canAcceptCursor,
            boolean canInsert,
            boolean canTake
    ) {
        int actions = 0;

        if (cursor.isEmpty()) {
            if (canTake && slotItem != null && stored > 0) {
                actions |= CursorStack.ACTION_LMB
                        | CursorStack.ACTION_RMB
                        | CursorStack.ACTION_SHIFT_LMB
                        | CursorStack.ACTION_CTRL_LMB
                        | CursorStack.ACTION_CTRL_RMB;
            }
            if (slotItem != null && inventory.get(slotItem) > 0) {
                actions |= CursorStack.ACTION_Q;
            }
        } else {
            if (canInsert && canAcceptCursor) {
                actions |= CursorStack.ACTION_LMB
                        | CursorStack.ACTION_RMB
                        | CursorStack.ACTION_SHIFT_LMB
                        | CursorStack.ACTION_CTRL_LMB
                        | CursorStack.ACTION_CTRL_RMB;
            } else if (canInsert
                    && slotItem != null
                    && cursor.getItem() == slotItem) {
                actions |= CursorStack.ACTION_LMB
                        | CursorStack.ACTION_RMB
                        | CursorStack.ACTION_SHIFT_LMB
                        | CursorStack.ACTION_CTRL_LMB
                        | CursorStack.ACTION_CTRL_RMB;
            }
            actions |= CursorStack.ACTION_Q;
        }

        return actions;
    }

    private void handleMachineSlot(
            Inventory source,
            Item slotItem,
            int storedAmount,
            int button,
            boolean shift,
            boolean ctrl,
            boolean canTake,
            boolean canInsert
    ) {
        if (source == null) return;

        boolean left = button == Input.Buttons.LEFT;
        boolean right = button == Input.Buttons.RIGHT;
        if (!left && !right) return;

        boolean compatibleCursor = cursor.hasItems()
                && canInsert
                && (slotItem == null || cursor.getItem() == slotItem);

        if (shift && left) {
            if (cursor.hasItems()) {
                if (compatibleCursor) {
                    Item held = cursor.getItem();
                    int moved = Math.min(cursor.getAmount(), roomFor(source, held));
                    source.add(held, moved);
                    cursor.remove(moved);
                }
                return;
            }

            if (canTake && slotItem != null && storedAmount > 0) {
                MachineTransfer.extractToPlayer(
                        inventory,
                        source,
                        slotItem,
                        storedAmount
                );
            }
            return;
        }

        if (ctrl && left) {
            if (cursor.hasItems()) {
                if (compatibleCursor) {
                    Item held = cursor.getItem();
                    int moved = Math.min(cursor.getAmount(), roomFor(source, held));
                    source.add(held, moved);
                    cursor.remove(moved);
                }
                return;
            }

            if (canTake && slotItem != null && storedAmount > 0) {
                MachineTransfer.extractToPlayer(
                        inventory,
                        source,
                        slotItem,
                        storedAmount
                );
            }
            return;
        }

        if (ctrl && right) {
            if (cursor.hasItems()) {
                if (compatibleCursor) {
                    Item held = cursor.getItem();
                    int moved = Math.min(
                            (cursor.getAmount() + 1) / 2,
                            roomFor(source, held)
                    );
                    source.add(held, moved);
                    cursor.remove(moved);
                }
                return;
            }

            if (canTake && slotItem != null && storedAmount > 0) {
                MachineTransfer.extractToPlayer(
                        inventory,
                        source,
                        slotItem,
                        (storedAmount + 1) / 2
                );
            }
            return;
        }

        if (cursor.isEmpty()) {
            if (!canTake || slotItem == null || storedAmount <= 0) return;

            int take = left ? storedAmount : (storedAmount + 1) / 2;
            take = Math.min(take, storedAmount);

            if (take > 0 && source.remove(slotItem, take)) {
                cursor.set(slotItem, take);
            }
            return;
        }

        if (!compatibleCursor) return;

        Item held = cursor.getItem();
        int move = left
                ? cursor.getTransferAmount()
                : (cursor.getAmount() + 1) / 2;
        move = Math.min(move, cursor.getAmount());
        move = Math.min(move, roomFor(source, held));

        if (move <= 0) return;

        source.add(held, move);
        cursor.remove(move);
    }

    private int roomFor(Inventory source, Item item) {
        return Math.max(
                0,
                InventoryGrid.maxStack(item) - source.get(item)
        );
    }

    private void rebuildInputSlots() {
        inputSlots.clear();

        if (!(building.block instanceof GenericCrafter)) return;

        if (building.currentRecipe != null) {
            for (ItemStack stack : building.currentRecipe.inputs.getItems()) {
                inputSlots.add(new InputSlot(stack.item, stack.amount, true));
            }
        }

        for (Item item : building.inputInventory.getItems().keySet()) {
            if (building.inputInventory.get(item) <= 0) continue;
            if (containsInputItem(item)) continue;
            inputSlots.add(new InputSlot(item, 0, false));
        }

        if (inputSlots.isEmpty()) {
            inputSlots.add(new InputSlot(null, 0, false));
        }
    }

    private boolean containsInputItem(Item item) {
        for (InputSlot slot : inputSlots) {
            if (slot.item == item) return true;
        }
        return false;
    }

    private void rebuildFuelDisplayItems() {
        fuelDisplayItems.clear();

        if (building.block.fuelConsumption <= 0f) return;

        for (Item item : building.fuelInventory.getItems().keySet()) {
            if (building.fuelInventory.get(item) > 0) {
                fuelDisplayItems.add(item);
            }
        }

        if (building.currentFuel != null
                && !fuelDisplayItems.contains(building.currentFuel)) {
            fuelDisplayItems.add(0, building.currentFuel);
        }

        if (fuelDisplayItems.size() < COLUMNS) {
            fuelDisplayItems.add(null);
        }
    }

    @Override
    public void render() {
        if (!isVisible() || building == null) return;

        syncGrids();

        drawBackgrounds();

        batch.begin();
        drawInventoryContents();
        drawBuildingContents();
        batch.end();
    }

    private void drawBackgrounds() {
        float panelTop = panelTop();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        UiStyle.drawPanel(
                shape,
                leftPanelX(),
                panelBottom(),
                PANEL_WIDTH,
                panelHeight()
        );
        UiStyle.drawPanel(
                shape,
                rightPanelX(),
                panelBottom(),
                PANEL_WIDTH,
                panelHeight()
        );

        UiStyle.drawSlot(
                shape,
                previewX(),
                previewY(),
                PREVIEW_SIZE,
                false,
                false,
                false,
                false,
                false
        );

        for (int i = 0; i < inventoryGrid.size(); i++) {
            Item item = inventoryGrid.get(i);
            int amount = item == null ? 0 : inventory.get(item);
            boolean hovered = UiLayout.mouseOver(
                    inventorySlotX(i),
                    inventorySlotY(i),
                    SLOT_SIZE,
                    SLOT_SIZE
            );
            boolean hasCursor = cursor.hasItems();
            boolean compatible = hasCursor
                    && (item == null || item == cursor.getItem());
            boolean validDrop = hovered && hasCursor && compatible;
            boolean partial = hovered
                    && hasCursor
                    && item == cursor.getItem()
                    && cursor.getTransferAmount() < cursor.getAmount();

            UiStyle.drawSlot(
                    shape,
                    inventorySlotX(i),
                    inventorySlotY(i),
                    SLOT_SIZE,
                    hovered,
                    false,
                    validDrop,
                    false,
                    partial
            );
        }

        if (building.block instanceof GenericCrafter crafter) {
            ArrayList<Recipe> recipes = getRecipes(crafter);

            for (int i = 0; i < recipes.size(); i++) {
                boolean hovered = UiLayout.mouseOver(
                        recipeSlotX(i),
                        recipeSlotY(i),
                        SLOT_SIZE,
                        SLOT_SIZE
                );

                UiStyle.drawSlot(
                        shape,
                        recipeSlotX(i),
                        recipeSlotY(i),
                        SLOT_SIZE,
                        hovered,
                        recipes.get(i) == building.currentRecipe,
                        false,
                        false,
                        false
                );
            }

            for (int i = 0; i < inputSlots.size() && i < COLUMNS; i++) {
                InputSlot slot = inputSlots.get(i);
                float x = inputSlotX(i);
                float y = inputSlotY(i);

                boolean hovered = UiLayout.mouseOver(x, y, SLOT_SIZE, SLOT_SIZE);
                boolean canAccept = slot.recipeInput
                        && slot.item != null
                        && cursor.hasItems()
                        && cursor.getItem() == slot.item
                        && roomFor(building.inputInventory, slot.item) > 0;
                boolean invalid = hovered
                        && cursor.hasItems()
                        && !canAccept;

                UiStyle.drawSlot(
                        shape,
                        x,
                        y,
                        SLOT_SIZE,
                        hovered,
                        false,
                        hovered && canAccept,
                        invalid,
                        false
                );

                if (slot.item != null && slot.required > 0) {
                    int stored = building.inputInventory.get(slot.item);
                    float ratio = Math.min(1f, stored / (float) slot.required);
                    if (ratio > 0f) {
                        shape.setColor(UiStyle.PARTIAL_ACCENT);
                        shape.rect(
                                x + 5f,
                                y + 5f,
                                (SLOT_SIZE - 10f) * ratio,
                                2f
                        );
                    }
                }
            }
        }

        if (building.block.fuelConsumption > 0f) {
            for (int i = 0; i < fuelDisplayItems.size() && i < COLUMNS; i++) {
                Item item = fuelDisplayItems.get(i);
                float x = fuelSlotX(i);
                float y = fuelSlotY(i);

                boolean hovered = UiLayout.mouseOver(x, y, SLOT_SIZE, SLOT_SIZE);
                boolean validDrop = hovered
                        && cursor.hasItems()
                        && MachineTransfer.isFuel(cursor.getItem())
                        && (item == null || item == cursor.getItem())
                        && roomFor(building.fuelInventory, cursor.getItem()) > 0;
                boolean invalid = hovered
                        && cursor.hasItems()
                        && !validDrop;

                UiStyle.drawSlot(
                        shape,
                        x,
                        y,
                        SLOT_SIZE,
                        hovered,
                        false,
                        validDrop,
                        invalid,
                        false
                );
            }
        }

        for (int i = 0; i < outputGrid.size(); i++) {
            float x = outputSlotX(i);
            float y = outputSlotY(i);

            boolean hovered = UiLayout.mouseOver(x, y, SLOT_SIZE, SLOT_SIZE);
            boolean invalid = hovered && cursor.hasItems();

            UiStyle.drawSlot(
                    shape,
                    x,
                    y,
                    SLOT_SIZE,
                    hovered,
                    false,
                    false,
                    invalid,
                    false
            );
        }

        float barX = barsX();
        float barWidth = barsWidth();
        UiStyle.drawProgressBar(
                shape,
                barX,
                progressBarY(),
                barWidth,
                12f,
                getProgress()
        );
        if (building.block.fuelConsumption > 0f) {
            UiStyle.drawProgressBar(
                    shape,
                    barX,
                    fuelBarY(),
                    barWidth,
                    12f,
                    getFuelProgress()
            );
        }

        shape.end();
    }

    private void drawInventoryContents() {
        float panelTop = panelTop();

        UiStyle.drawText(
                batch,
                Fonts.ui,
                "ИНВЕНТАРЬ",
                leftPanelX() + PANEL_SIDE_MARGIN,
                panelTop - 31f,
                UiStyle.TEXT,
                true
        );

        for (int i = 0; i < inventoryGrid.size(); i++) {
            float x = inventorySlotX(i);
            float y = inventorySlotY(i);
            Item item = inventoryGrid.get(i);
            boolean hovered = UiLayout.mouseOver(x, y, SLOT_SIZE, SLOT_SIZE);

            if (item != null) {
                int amount = inventoryGrid.getAmount(i);
                float iconSize = SLOT_SIZE - 10f;

                UiStyle.drawItem(
                        batch,
                        item,
                        x + 5f,
                        y + 5f,
                        iconSize,
                        1f
                );
                UiStyle.drawCount(batch, amount, x, y, SLOT_SIZE, false);

                if (hovered
                        && cursor.hasItems()
                        && cursor.getItem() != item) {
                    UiStyle.drawItem(
                            batch,
                            cursor.getItem(),
                            x + 5f,
                            y + 5f,
                            iconSize,
                            0.22f
                    );
                }
            } else if (hovered && cursor.hasItems()) {
                UiStyle.drawItem(
                        batch,
                        cursor.getItem(),
                        x + 5f,
                        y + 5f,
                        SLOT_SIZE - 10f,
                        0.32f
                );
            }
        }

    }

    private void drawBuildingContents() {
        float x = rightPanelX() + PANEL_SIDE_MARGIN;
        float top = panelTop();

        UiStyle.drawText(
                batch,
                Fonts.ui,
                getDisplayName(building.block.localizedName, building.block.name),
                x,
                top - 31f,
                UiStyle.TEXT,
                true
        );

        drawBlockPreview();

        if (building.block instanceof GenericCrafter crafter) {
            drawRecipes(crafter);
            drawInputs();
        }

        drawFuel();
        drawOutputs();

        drawProgressPercent(getProgress(), progressBarY());
        if (building.block.fuelConsumption > 0f) {
            drawProgressPercent(getFuelProgress(), fuelBarY());
        }
    }

    private void drawBlockPreview() {
        TextureRegion region = building.getDrawRegion();
        if (region == null
                || region.getRegionWidth() <= 0
                || region.getRegionHeight() <= 0) {
            return;
        }

        float padding = 14f;
        float areaSize = PREVIEW_SIZE - padding * 2f;
        float scale = Math.min(
                areaSize / region.getRegionWidth(),
                areaSize / region.getRegionHeight()
        );
        float drawWidth = region.getRegionWidth() * scale;
        float drawHeight = region.getRegionHeight() * scale;
        float drawX = previewX() + padding + (areaSize - drawWidth) / 2f;
        float drawY = previewY() + padding + (areaSize - drawHeight) / 2f;

        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(region, drawX, drawY, drawWidth, drawHeight);
    }

    private void drawProgressPercent(float progress, float barY) {
        String percent = Math.round(progress * 100f) + "%";
        float percentWidth = UiStyle.measure(Fonts.small, percent);
        UiStyle.drawText(
                batch,
                Fonts.small,
                percent,
                barsX() + barsWidth() - percentWidth,
                barY + 26f,
                UiStyle.ACCENT_TEXT,
                true
        );
    }

    private void drawRecipes(GenericCrafter crafter) {
        ArrayList<Recipe> recipes = getRecipes(crafter);

        for (int i = 0; i < recipes.size(); i++) {
            Recipe recipe = recipes.get(i);
            if (recipe.outputs.getItems().isEmpty()) continue;

            ItemStack output = recipe.outputs.getItems().first();
            float slotX = recipeSlotX(i);
            float slotY = recipeSlotY(i);
            boolean selected = recipe == building.currentRecipe;

            UiStyle.drawItem(
                    batch,
                    output.item,
                    slotX + 5f,
                    slotY + 5f,
                    SLOT_SIZE - 10f,
                    selected ? 1f : 0.88f
            );
            UiStyle.drawCount(
                    batch,
                    output.amount,
                    slotX,
                    slotY,
                    SLOT_SIZE,
                    false
            );
        }
    }

    private void drawInputs() {
        for (int i = 0; i < inputSlots.size() && i < COLUMNS; i++) {
            InputSlot slot = inputSlots.get(i);
            float slotX = inputSlotX(i);
            float slotY = inputSlotY(i);
            boolean hovered = UiLayout.mouseOver(
                    slotX,
                    slotY,
                    SLOT_SIZE,
                    SLOT_SIZE
            );

            if (slot.item == null) {
                if (hovered && cursor.hasItems()) {
                    UiStyle.drawItemTinted(
                            batch,
                            cursor.getItem(),
                            slotX + 5f,
                            slotY + 5f,
                            SLOT_SIZE - 10f,
                            UiStyle.INVALID_BORDER,
                            0.30f
                    );
                }
                continue;
            }

            int stored = building.inputInventory.get(slot.item);

            UiStyle.drawItem(
                    batch,
                    slot.item,
                    slotX + 5f,
                    slotY + 5f,
                    SLOT_SIZE - 10f,
                    stored > 0 ? 1f : 0.45f
            );

            if (stored > 0) {
                UiStyle.drawCount(batch, stored, slotX, slotY, SLOT_SIZE, false);
            }

            if (slot.required > 0) {
                UiStyle.drawText(
                        batch,
                        Fonts.small,
                        "/" + slot.required,
                        slotX + 4f,
                        slotY + 4f + Fonts.small.getCapHeight(),
                        UiStyle.TEXT_MUTED,
                        true
                );
            }

            if (hovered && cursor.hasItems()) {
                if (cursor.getItem() == slot.item && slot.recipeInput) {
                    UiStyle.drawItem(
                            batch,
                            cursor.getItem(),
                            slotX + 5f,
                            slotY + 5f,
                            SLOT_SIZE - 10f,
                            0.28f
                    );
                } else {
                    UiStyle.drawItemTinted(
                            batch,
                            cursor.getItem(),
                            slotX + 5f,
                            slotY + 5f,
                            SLOT_SIZE - 10f,
                            UiStyle.INVALID_BORDER,
                            0.28f
                    );
                }
            }
        }
    }

    private void drawFuel() {
        if (building.block.fuelConsumption <= 0f) return;

        for (int i = 0; i < fuelDisplayItems.size() && i < COLUMNS; i++) {
            Item item = fuelDisplayItems.get(i);
            float slotX = fuelSlotX(i);
            float slotY = fuelSlotY(i);
            boolean hovered = UiLayout.mouseOver(
                    slotX,
                    slotY,
                    SLOT_SIZE,
                    SLOT_SIZE
            );

            if (item == null) {
                if (hovered && cursor.hasItems()) {
                    boolean valid = MachineTransfer.isFuel(cursor.getItem());
                    if (valid) {
                        UiStyle.drawItem(
                                batch,
                                cursor.getItem(),
                                slotX + 5f,
                                slotY + 5f,
                                SLOT_SIZE - 10f,
                                0.32f
                        );
                    } else {
                        UiStyle.drawItemTinted(
                                batch,
                                cursor.getItem(),
                                slotX + 5f,
                                slotY + 5f,
                                SLOT_SIZE - 10f,
                                UiStyle.INVALID_BORDER,
                                0.28f
                        );
                    }
                }
                continue;
            }

            int stored = building.fuelInventory.get(item);
            int displayAmount = stored
                    + (building.currentFuel == item ? 1 : 0);

            UiStyle.drawItem(
                    batch,
                    item,
                    slotX + 5f,
                    slotY + 5f,
                    SLOT_SIZE - 10f,
                    displayAmount > 0 ? 1f : 0.45f
            );

            if (displayAmount > 0) {
                UiStyle.drawCount(
                        batch,
                        displayAmount,
                        slotX,
                        slotY,
                        SLOT_SIZE,
                        false
                );
            }

            if (hovered && cursor.hasItems()) {
                boolean valid = MachineTransfer.isFuel(cursor.getItem())
                        && cursor.getItem() == item;
                if (valid) {
                    UiStyle.drawItem(
                            batch,
                            cursor.getItem(),
                            slotX + 5f,
                            slotY + 5f,
                            SLOT_SIZE - 10f,
                            0.28f
                    );
                } else {
                    UiStyle.drawItemTinted(
                            batch,
                            cursor.getItem(),
                            slotX + 5f,
                            slotY + 5f,
                            SLOT_SIZE - 10f,
                            UiStyle.INVALID_BORDER,
                            0.28f
                    );
                }
            }
        }
    }

    private void drawOutputs() {
        for (int i = 0; i < outputGrid.size(); i++) {
            Item item = outputGrid.get(i);
            float slotX = outputSlotX(i);
            float slotY = outputSlotY(i);
            boolean hovered = UiLayout.mouseOver(
                    slotX,
                    slotY,
                    SLOT_SIZE,
                    SLOT_SIZE
            );

            if (item != null) {
                int amount = outputGrid.getAmount(i);
                UiStyle.drawItem(
                        batch,
                        item,
                        slotX + 5f,
                        slotY + 5f,
                        SLOT_SIZE - 10f,
                        1f
                );
                UiStyle.drawCount(batch, amount, slotX, slotY, SLOT_SIZE, false);
            }

            if (hovered && cursor.hasItems()) {
                UiStyle.drawItemTinted(
                        batch,
                        cursor.getItem(),
                        slotX + 5f,
                        slotY + 5f,
                        SLOT_SIZE - 10f,
                        UiStyle.INVALID_BORDER,
                        0.28f
                );
            }
        }
    }

    private int pressedButton() {
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return Input.Buttons.LEFT;
        }
        if (Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT)) {
            return Input.Buttons.RIGHT;
        }
        return -1;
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

        if (building.block instanceof Lantern lantern) {
            return lantern.getLightProgress(building);
        }

        return 0f;
    }

    private float getFuelProgress() {
        if (building.currentFuel == null
                || building.currentFuel.fuelEnergy <= 0f) {
            return 0f;
        }

        return Math.max(
                0f,
                Math.min(1f, building.fuelEnergy / building.currentFuel.fuelEnergy)
        );
    }

    private float flowTop() {
        return panelTop() - FLOW_TOP_MARGIN;
    }

    private float previewX() {
        return rightPanelX() + PANEL_SIDE_MARGIN;
    }

    private float previewY() {
        return flowTop() - PREVIEW_SIZE;
    }

    private float barsX() {
        return inputSlotX(0) + SLOT_SIZE + FLOW_GAP;
    }

    private float barsWidth() {
        return outputSlotX(0) - FLOW_GAP - barsX();
    }

    private float progressBarY() {
        return flowTop() - 38f;
    }

    private float fuelBarY() {
        return flowTop() - 80f;
    }

    private boolean isMouseOverInventoryPanel() {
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

    private ArrayList<Recipe> getRecipes(GenericCrafter crafter) {
        ArrayList<Recipe> recipes = new ArrayList<>();

        for (Recipe recipe : crafter.getAvailableRecipes()) {
            if (!recipe.outputs.getItems().isEmpty()) {
                recipes.add(recipe);
            }
        }

        return recipes;
    }

    private String getDisplayName(String localizedName, String name) {
        return localizedName == null || localizedName.isBlank()
                ? name
                : localizedName;
    }

    private static String displayName(Item item) {
        return CursorOverlay.displayName(item);
    }

    private float panelHeight() {
        return Math.min(540f, Gdx.graphics.getHeight() - 150f);
    }

    private float panelBottom() {
        return Math.max(
                80f,
                (Gdx.graphics.getHeight() - panelHeight()) / 2f - 10f
        );
    }

    private float panelTop() {
        return panelBottom() + panelHeight();
    }

    private float leftPanelX() {
        float totalWidth = PANEL_WIDTH * 2f + PANEL_GAP;
        return (Gdx.graphics.getWidth() - totalWidth) / 2f;
    }

    private float rightPanelX() {
        return leftPanelX() + PANEL_WIDTH + PANEL_GAP;
    }

    private float inventorySlotX(int index) {
        return leftPanelX()
                + PANEL_SIDE_MARGIN
                + (index % COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float inventorySlotY(int index) {
        return panelTop()
                - INVENTORY_TOP_MARGIN
                - SLOT_SIZE
                - (index / COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float recipeSlotX(int index) {
        return barsX()
                + (index % RECIPE_COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float recipeSlotY(int index) {
        return flowTop()
                - RECIPE_TOP_DEPTH
                - SLOT_SIZE
                - (index / RECIPE_COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float inputSlotX(int index) {
        return previewX() + PREVIEW_SIZE + PREVIEW_GAP;
    }

    private float inputSlotY(int index) {
        return flowTop()
                - SLOT_SIZE
                - index * (SLOT_SIZE + SLOT_GAP);
    }

    private float fuelSlotX(int index) {
        return previewX()
                + (index % FUEL_COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float fuelSlotY(int index) {
        return flowTop()
                - FUEL_TOP_DEPTH
                - SLOT_SIZE
                - (index / FUEL_COLUMNS) * (SLOT_SIZE + SLOT_GAP);
    }

    private float outputSlotX(int index) {
        return rightPanelX()
                + PANEL_WIDTH
                - PANEL_SIDE_MARGIN
                - SLOT_SIZE;
    }

    private float outputSlotY(int index) {
        return flowTop()
                - SLOT_SIZE
                - index * (SLOT_SIZE + SLOT_GAP);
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
