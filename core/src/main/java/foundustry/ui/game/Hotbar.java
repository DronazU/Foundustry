package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import foundustry.core.game.Settings;
import foundustry.graphics.Fonts;
import foundustry.types.item.Item;
import foundustry.ui.UI;
import foundustry.ui.UiLayout;
import foundustry.world.player.inventory.Inventory;

public class Hotbar extends UI {
    public static final int SLOT_COUNT = 10;
    private static final float SLOT_SIZE = 54f;
    private static final float GAP = 5f;
    private static final float Y = 15f;

    private static final float ITEM_INSET = 7f;
    private static final float ITEM_SIZE = SLOT_SIZE - ITEM_INSET * 2f;

    private static final Settings.Action[] HOTBAR_ACTIONS = {
            Settings.Action.HOTBAR_1,
            Settings.Action.HOTBAR_2,
            Settings.Action.HOTBAR_3,
            Settings.Action.HOTBAR_4,
            Settings.Action.HOTBAR_5,
            Settings.Action.HOTBAR_6,
            Settings.Action.HOTBAR_7,
            Settings.Action.HOTBAR_8,
            Settings.Action.HOTBAR_9,
            Settings.Action.HOTBAR_10
    };

    private final Inventory inventory;
    private final Settings settings;
    private final CursorStack cursor;
    private final Item[] slots = new Item[SLOT_COUNT];

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shape = new ShapeRenderer();

    private int selectedSlot;

    public Hotbar(Inventory inventory, Settings settings, CursorStack cursor) {
        this.inventory = inventory;
        this.settings = settings;
        this.cursor = cursor;
    }

    @Override
    public void update() {
        if (!isVisible()) return;

        for (int i = 0; i < SLOT_COUNT; i++) {
            int key = settings.getKey(HOTBAR_ACTIONS[i]);

            if (Gdx.input.isKeyJustPressed(key)) {
                selectedSlot = i;
            }
        }

        int hovered = slotAtMouse();
        if (hovered < 0) return;

        Item item = slots[hovered];
        int amount = item == null ? 0 : inventory.get(item);

        int actions = CursorStack.ACTION_SELECT_HOTBAR;
        if (item != null) {
            if (cursor.hasItems() || amount > 0) {
                actions |= CursorStack.ACTION_Q;
            }
            cursor.setHover(item, amount, actions);
        }

        if (SlotInteractions.handleQ(cursor, item, inventory, null)) {
            return;
        }

        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            selectedSlot = hovered;
            cursor.consumePointer();
        }
    }

    public void scroll(float amountY) {
        if (amountY == 0f || !isVisible()) return;

        int step = amountY > 0f ? 1 : -1;
        selectedSlot = (selectedSlot + step + SLOT_COUNT) % SLOT_COUNT;
    }

    @Override
    public void render() {
        if (!isVisible()) return;

        float startX = startX();
        float totalWidth = SLOT_COUNT * SLOT_SIZE + (SLOT_COUNT - 1) * GAP;
        int hoveredSlot = slotAtMouse();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        float plateX = startX - 8f;
        float plateY = Y - 7f;
        float plateWidth = totalWidth + 16f;
        float plateHeight = SLOT_SIZE + 14f;

        shape.setColor(0f, 0f, 0f, 0.45f);
        shape.rect(plateX + 3f, plateY - 3f, plateWidth, plateHeight);
        shape.setColor(UiStyle.PANEL_BORDER);
        shape.rect(plateX - 2f, plateY - 2f, plateWidth + 4f, plateHeight + 4f);
        shape.setColor(UiStyle.PANEL_BORDER_LIGHT);
        shape.rect(plateX - 1f, plateY - 1f, plateWidth + 2f, plateHeight + 2f);
        shape.setColor(0.07f, 0.077f, 0.085f, 0.95f);
        shape.rect(plateX, plateY, plateWidth, plateHeight);

        for (int i = 0; i < SLOT_COUNT; i++) {
            float x = slotX(i);

            UiStyle.drawSlot(
                    shape,
                    x,
                    Y,
                    SLOT_SIZE,
                    i == hoveredSlot,
                    i == selectedSlot,
                    false,
                    false,
                    false
            );
        }

        shape.end();

        batch.begin();

        for (int i = 0; i < SLOT_COUNT; i++) {
            float x = slotX(i);
            Item item = slots[i];

            UiStyle.drawText(
                    batch,
                    Fonts.small,
                    i == 9 ? "0" : String.valueOf(i + 1),
                    x + 5f,
                    Y + SLOT_SIZE - 6f,
                    i == selectedSlot ? UiStyle.ACCENT_TEXT : UiStyle.TEXT_MUTED,
                    true
            );

            if (item == null) continue;

            int amount = inventory.get(item);
            float alpha = amount > 0 ? 1f : 0.35f;

            UiStyle.drawItem(
                    batch,
                    item,
                    x + ITEM_INSET,
                    Y + ITEM_INSET,
                    ITEM_SIZE,
                    alpha
            );

            if (amount > 0) {
                UiStyle.drawCount(batch, amount, x, Y, SLOT_SIZE, true);
            }
        }

        batch.end();
    }

    private int slotAtMouse() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            float x = slotX(i);

            if (UiLayout.mouseOver(x, Y, SLOT_SIZE, SLOT_SIZE)) {
                return i;
            }
        }

        return -1;
    }

    private float slotX(int index) {
        return startX() + index * (SLOT_SIZE + GAP);
    }

    private static float startX() {
        return UiLayout.centeredStartX(SLOT_COUNT, SLOT_SIZE, GAP);
    }

    public void setItem(int slot, Item item) {
        if (slot < 0 || slot >= SLOT_COUNT) return;

        slots[slot] = item;
    }

    public void reset() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = null;
        }
        selectedSlot = 0;
    }

    public void setSelectedSlot(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) return;

        selectedSlot = slot;
    }

    public boolean selectItem(Item item) {
        if (item == null) return false;

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slots[i] == item) {
                selectedSlot = i;
                return true;
            }
        }

        int target = -1;
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (slots[i] == null) {
                target = i;
                break;
            }
        }

        if (target < 0) {
            target = selectedSlot;
        }

        slots[target] = item;
        selectedSlot = target;
        return true;
    }

    public Item getItem(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) return null;

        return slots[slot];
    }

    public Item getSelectedItem() {
        return slots[selectedSlot];
    }

    public int getSelectedSlot() {
        return selectedSlot;
    }

    @Override
    public void dispose() {
        super.dispose();
        batch.dispose();
        shape.dispose();
    }

    public boolean isMouseOver() {
        return isVisible() && slotAtMouse() >= 0;
    }
}
