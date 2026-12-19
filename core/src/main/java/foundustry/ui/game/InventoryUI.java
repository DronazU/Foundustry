package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.graphics.Fonts;
import foundustry.types.item.Item;
import foundustry.ui.UI;
import foundustry.ui.UiLayout;
import foundustry.world.player.inventory.Inventory;

public class InventoryUI extends UI {

    private static final int COLUMNS = 8;
    private static final int ROWS = 7;
    private static final int SLOT_COUNT = COLUMNS * ROWS;

    private static final float SLOT_SIZE = 56f;
    private static final float GAP = 6f;
    private static final float PANEL_SIDE_MARGIN = 20f;
    private static final float PANEL_GAP = 18f;
    private static final float GRID_TOP_MARGIN = 78f;

    private static final float GRID_WIDTH =
            COLUMNS * SLOT_SIZE + (COLUMNS - 1) * GAP;

    private static final float PANEL_WIDTH =
            GRID_WIDTH + PANEL_SIDE_MARGIN * 2f;

    private final Inventory inventory;
    private final Hotbar hotbar;
    private final CursorStack cursor;
    private final InventoryGrid grid = new InventoryGrid(SLOT_COUNT);

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shape = new ShapeRenderer();

    public InventoryUI(Inventory inventory, Hotbar hotbar, CursorStack cursor) {
        this.inventory = inventory;
        this.hotbar = hotbar;
        this.cursor = cursor;

        setVisible(false);
    }

    @Override
    public void update() {
        if (!isVisible()) return;

        grid.sync(inventory);

        int hovered = slotAtMouse();
        if (hovered < 0) return;

        Item slotItem = grid.get(hovered);
        int slotAmount = slotItem == null ? 0 : inventory.get(slotItem);

        int actions = SlotInteractions.storageHoverActions(
                cursor,
                slotItem,
                slotAmount,
                false
        );

        if (slotItem != null && slotAmount > 0) {
            actions |= CursorStack.ACTION_ASSIGN_HOTBAR;
        }

        if (slotItem != null && slotAmount > 0) {
            cursor.setHover(slotItem, slotAmount, actions);
        } else if (cursor.hasItems()) {
            cursor.setHover(cursor.getItem(), cursor.getAmount(), actions);
        }

        if (SlotInteractions.handleQ(cursor, slotItem, inventory, grid)) {
            return;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.MIDDLE)
                && slotItem != null
                && slotAmount > 0) {
            hotbar.setItem(hotbar.getSelectedSlot(), slotItem);
            cursor.consumePointer();
            return;
        }

        int button = pressedButton();
        if (button < 0) return;

        SlotInteractions.handleStorageSlot(
                inventory,
                grid,
                hovered,
                cursor,
                button,
                SlotInteractions.isShiftDown(),
                SlotInteractions.isCtrlDown(),
                null
        );

        grid.sync(inventory);
        cursor.consumePointer();
    }

    @Override
    public void render() {
        if (!isVisible()) return;

        grid.sync(inventory);

        float panelX = panelX();
        float panelBottom = panelBottom();
        float panelHeight = panelHeight();
        float panelTop = panelBottom + panelHeight;

        int hoveredSlot = slotAtMouse();

        shape.begin(ShapeRenderer.ShapeType.Filled);
        UiStyle.drawPanel(shape, panelX, panelBottom, PANEL_WIDTH, panelHeight);

        for (int i = 0; i < grid.size(); i++) {
            Item item = grid.get(i);
            int amount = item == null ? 0 : inventory.get(item);
            boolean hovered = i == hoveredSlot;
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
                    slotX(i),
                    slotY(i),
                    SLOT_SIZE,
                    hovered,
                    false,
                    validDrop,
                    false,
                    partial
            );
        }
        shape.end();

        batch.begin();

        UiStyle.drawText(
                batch,
                Fonts.ui,
                "ИНВЕНТАРЬ",
                panelX + PANEL_SIDE_MARGIN,
                panelTop - 31f,
                UiStyle.TEXT,
                true
        );

        Item hoveredItem = hoveredSlot >= 0 ? grid.get(hoveredSlot) : null;

        for (int i = 0; i < grid.size(); i++) {
            float x = slotX(i);
            float y = slotY(i);
            Item item = grid.get(i);

            if (item != null) {
                int amount = inventory.get(item);
                float iconSize = SLOT_SIZE - 12f;

                UiStyle.drawItem(
                        batch,
                        item,
                        x + 6f,
                        y + 6f,
                        iconSize,
                        1f
                );
                UiStyle.drawCount(batch, amount, x, y, SLOT_SIZE, false);

                if (i == hoveredSlot
                        && cursor.hasItems()
                        && cursor.getItem() != item) {
                    // Faint replacement preview for a swap.
                    UiStyle.drawItem(
                            batch,
                            cursor.getItem(),
                            x + 6f,
                            y + 6f,
                            iconSize,
                            0.22f
                    );
                }
            } else if (i == hoveredSlot
                    && cursor.hasItems()
                    && hoveredItem == null) {
                // Subtle ghost preview for a valid empty slot.
                float iconSize = SLOT_SIZE - 12f;
                UiStyle.drawItem(
                        batch,
                        cursor.getItem(),
                        x + 6f,
                        y + 6f,
                        iconSize,
                        0.32f
                );
            }
        }

        batch.end();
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

    private int slotAtMouse() {
        for (int i = 0; i < grid.size(); i++) {
            if (UiLayout.mouseOver(slotX(i), slotY(i), SLOT_SIZE, SLOT_SIZE)) {
                return i;
            }
        }
        return -1;
    }

    private float panelX() {
        float totalWidth = PANEL_WIDTH * 2f + PANEL_GAP;
        return (Gdx.graphics.getWidth() - totalWidth) / 2f;
    }

    private float panelHeight() {
        return Math.min(540f, Gdx.graphics.getHeight() - 160f);
    }

    private float panelBottom() {
        return Math.max(
                86f,
                (Gdx.graphics.getHeight() - panelHeight()) / 2f - 10f
        );
    }

    private float slotX(int index) {
        return panelX()
                + PANEL_SIDE_MARGIN
                + (index % COLUMNS) * (SLOT_SIZE + GAP);
    }

    private float slotY(int index) {
        float panelTop = panelBottom() + panelHeight();
        float gridTop = panelTop - GRID_TOP_MARGIN;

        return gridTop
                - SLOT_SIZE
                - (index / COLUMNS) * (SLOT_SIZE + GAP);
    }

    @Override
    public void dispose() {
        super.dispose();
        batch.dispose();
        shape.dispose();
    }
}
