package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.graphics.Fonts;
import foundustry.types.item.Item;
import foundustry.ui.UI;
import foundustry.ui.UiLayout;
import foundustry.world.player.inventory.CraftingEntry;
import foundustry.world.player.inventory.CraftingQueue;
import foundustry.world.player.inventory.Inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CraftingUI extends UI {

    private static final int COLUMNS = 8;
    private static final int ROWS = 3;
    private static final int SLOT_COUNT = COLUMNS * ROWS;

    private static final int QUEUE_COLUMNS = 8;
    private static final int QUEUE_MAX_SLOTS = 24;

    private static final float SLOT_SIZE = 56f;
    private static final float GAP = 6f;
    private static final float QUEUE_SLOT_SIZE = 46f;
    private static final float QUEUE_GAP = 6f;

    private static final float PANEL_SIDE_MARGIN = 20f;
    private static final float PANEL_GAP = 18f;
    private static final float GRID_TOP_MARGIN = 78f;

    private static final float GRID_WIDTH =
            COLUMNS * SLOT_SIZE + (COLUMNS - 1) * GAP;

    private static final float PANEL_WIDTH =
            GRID_WIDTH + PANEL_SIDE_MARGIN * 2f;

    private static final Color DISABLED_TINT =
            new Color(0.55f, 0.57f, 0.60f, 1f);

    private final Inventory inventory;
    private final CraftingQueue queue;
    private final CursorStack cursor;

    private final List<Item> sortedItems = new ArrayList<>();

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shape = new ShapeRenderer();

    public CraftingUI(Inventory inventory, CraftingQueue queue, CursorStack cursor) {
        this.inventory = inventory;
        this.queue = queue;
        this.cursor = cursor;

        setVisible(false);
    }

    @Override
    public void update() {
        if (!isVisible()) return;

        int hovered = slotAtMouse();
        if (hovered < 0) return;

        List<Item> items = getSortedItems();
        if (hovered >= items.size()) return;

        Item item = items.get(hovered);
        int craftable = inventory.getCraftableAmount(item);
        boolean validRecipe = isRecipeItem(item);

        int actions = 0;
        if (cursor.hasItems() || inventory.get(item) > 0) {
            actions |= CursorStack.ACTION_Q;
        }
        if (validRecipe && craftable > 0) {
            actions |= CursorStack.ACTION_CRAFT;
        }

        cursor.setHover(item, craftable, actions);

        if (SlotInteractions.handleQ(cursor, item, inventory, null)) {
            return;
        }

        boolean leftClick = Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean rightClick = Gdx.input.isButtonJustPressed(Input.Buttons.RIGHT);

        if ((!leftClick && !rightClick) || !validRecipe || craftable <= 0) {
            return;
        }

        int craftCount = rightClick ? Math.min(5, craftable) : 1;
        if (queue.add(item, craftCount, inventory)) {
            cursor.consumePointer();
        }
    }

    @Override
    public void render() {
        if (!isVisible()) return;

        List<Item> items = getSortedItems();
        float panelX = panelX();
        float panelBottom = panelBottom();
        float panelHeight = panelHeight();
        float panelTop = panelBottom + panelHeight;
        float gridBottom = gridBottom();

        int hoveredSlot = slotAtMouse();

        shape.begin(ShapeRenderer.ShapeType.Filled);
        UiStyle.drawPanel(shape, panelX, panelBottom, PANEL_WIDTH, panelHeight);

        for (int i = 0; i < items.size() && i < SLOT_COUNT; i++) {
            boolean hovered = i == hoveredSlot;
            boolean craftable = isRecipeItem(items.get(i))
                    && inventory.getCraftableAmount(items.get(i)) > 0;

            UiStyle.drawSlot(
                    shape,
                    slotX(i),
                    slotY(i),
                    SLOT_SIZE,
                    hovered,
                    false,
                    false,
                    false,
                    craftable && hovered
            );
        }

        Array<CraftingEntry> entries = queue.getEntries();
        int queueCount = Math.min(entries.size, QUEUE_MAX_SLOTS);

        for (int i = 0; i < queueCount; i++) {
            UiStyle.drawSlot(
                    shape,
                    queueSlotX(i),
                    queueSlotY(i),
                    QUEUE_SLOT_SIZE,
                    false,
                    false,
                    false,
                    false,
                    false
            );
        }
        shape.end();

        batch.begin();

        UiStyle.drawText(
                batch,
                Fonts.ui,
                "СОЗДАНИЕ",
                panelX + PANEL_SIDE_MARGIN,
                panelTop - 31f,
                UiStyle.TEXT,
                true
        );

        for (int i = 0; i < items.size() && i < SLOT_COUNT; i++) {
            Item item = items.get(i);
            float x = slotX(i);
            float y = slotY(i);
            boolean validRecipe = isRecipeItem(item);
            int craftable = validRecipe ? inventory.getCraftableAmount(item) : 0;

            if (validRecipe && craftable > 0) {
                UiStyle.drawItem(
                        batch,
                        item,
                        x + 6f,
                        y + 6f,
                        SLOT_SIZE - 12f,
                        1f
                );
                UiStyle.drawCount(batch, craftable, x, y, SLOT_SIZE, false);
            } else if (validRecipe) {
                UiStyle.drawItemTinted(
                        batch,
                        item,
                        x + 6f,
                        y + 6f,
                        SLOT_SIZE - 12f,
                        DISABLED_TINT,
                        0.55f
                );
            } else {
                UiStyle.drawItem(
                        batch,
                        item,
                        x + 6f,
                        y + 6f,
                        SLOT_SIZE - 12f,
                        0.32f
                );
            }
        }

        UiStyle.drawText(
                batch,
                Fonts.ui,
                "ОЧЕРЕДЬ СОЗДАНИЯ",
                panelX + PANEL_SIDE_MARGIN,
                gridBottom - 25f,
                UiStyle.TEXT,
                true
        );

        for (int i = 0; i < queueCount; i++) {
            CraftingEntry entry = entries.get(i);
            float x = queueSlotX(i);
            float y = queueSlotY(i);

            UiStyle.drawItem(
                    batch,
                    entry.item,
                    x + 5f,
                    y + 5f,
                    QUEUE_SLOT_SIZE - 10f,
                    1f
            );
            UiStyle.drawCount(batch, entry.amount, x, y, QUEUE_SLOT_SIZE, false);

            if (i == 0) {
                UiStyle.drawText(
                        batch,
                        Fonts.small,
                        String.format("%.1f", queue.getRemainingTime()),
                        x + 5f,
                        y + QUEUE_SLOT_SIZE - 6f,
                        UiStyle.ACCENT_TEXT,
                        true
                );
            }
        }

        batch.end();
    }

    private boolean isRecipeItem(Item item) {
        return item != null
                && item.inventoryCraftable
                && item.craftTime > 0f
                && item.requirements.getItems().size > 0;
    }

    private int slotAtMouse() {
        List<Item> items = getSortedItems();
        int limit = Math.min(items.size(), SLOT_COUNT);

        for (int i = 0; i < limit; i++) {
            if (UiLayout.mouseOver(slotX(i), slotY(i), SLOT_SIZE, SLOT_SIZE)) {
                return i;
            }
        }
        return -1;
    }

    private float panelX() {
        float totalWidth = PANEL_WIDTH * 2f + PANEL_GAP;
        float left = (Gdx.graphics.getWidth() - totalWidth) / 2f;
        return left + PANEL_WIDTH + PANEL_GAP;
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

    private float gridBottom() {
        float panelTop = panelBottom() + panelHeight();
        float gridTop = panelTop - GRID_TOP_MARGIN;
        return gridTop - (ROWS * SLOT_SIZE + (ROWS - 1) * GAP);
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

    private float queueSlotX(int index) {
        float queueWidth =
                QUEUE_COLUMNS * QUEUE_SLOT_SIZE
                        + (QUEUE_COLUMNS - 1) * QUEUE_GAP;
        float startX = panelX()
                + PANEL_SIDE_MARGIN
                + (GRID_WIDTH - queueWidth) / 2f;

        return UiLayout.slotX(
                startX,
                index,
                QUEUE_COLUMNS,
                QUEUE_SLOT_SIZE,
                QUEUE_GAP
        );
    }

    private float queueSlotY(int index) {
        float queueTop = gridBottom() - 42f;
        float firstRowY = queueTop - QUEUE_SLOT_SIZE;
        return firstRowY
                - (index / QUEUE_COLUMNS) * (QUEUE_SLOT_SIZE + QUEUE_GAP);
    }

    private List<Item> getSortedItems() {
        sortedItems.clear();

        for (Item item : Vars.items) {
            sortedItems.add(item);
        }

        sortedItems.sort(Comparator
                .comparingInt((Item item) ->
                        item.category == null ? 0 : item.category.ordinal())
                .thenComparing(item -> item.name));

        return sortedItems;
    }

    @Override
    public void dispose() {
        super.dispose();
        batch.dispose();
        shape.dispose();
    }
}
