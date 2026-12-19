package foundustry.ui.game;

import foundustry.types.item.Item;
import foundustry.world.player.inventory.Inventory;

/**
 * The stack currently attached to the mouse pointer, plus transient per-frame
 * UI state such as the hovered slot and contextual tooltip data.
 */
public class CursorStack {

    public static final int ACTION_LMB = 1;
    public static final int ACTION_RMB = 1 << 1;
    public static final int ACTION_SHIFT_LMB = 1 << 2;
    public static final int ACTION_CTRL_LMB = 1 << 3;
    public static final int ACTION_CTRL_RMB = 1 << 4;
    public static final int ACTION_Q = 1 << 5;
    public static final int ACTION_CRAFT = 1 << 6;
    public static final int ACTION_SELECT_RECIPE = 1 << 7;
    public static final int ACTION_ASSIGN_HOTBAR = 1 << 8;
    public static final int ACTION_SELECT_HOTBAR = 1 << 9;

    public static class HoverInfo {
        public final Item item;
        public final int amount;
        public final int actions;

        public HoverInfo(Item item, int amount, int actions) {
            this.item = item;
            this.amount = amount;
            this.actions = actions;
        }
    }

    private final Inventory inventory;
    private Hotbar hotbar;

    private Item item;
    private int amount;
    private int transferAmount = 1;

    private HoverInfo hover;
    private boolean pointerConsumed;
    private boolean qHandled;

    public CursorStack(Inventory inventory) {
        this.inventory = inventory;
    }

    public void setHotbar(Hotbar hotbar) {
        this.hotbar = hotbar;
    }

    public Item getItem() {
        return item;
    }

    public int getAmount() {
        return amount;
    }

    public boolean isEmpty() {
        return item == null || amount <= 0;
    }

    public boolean hasItems() {
        return !isEmpty();
    }

    public int getTransferAmount() {
        if (isEmpty()) {
            return 1;
        }

        return Math.max(1, Math.min(transferAmount, amount));
    }

    public void set(Item item, int amount) {
        if (item == null || amount <= 0) {
            clear();
            return;
        }

        this.item = item;
        this.amount = amount;
        this.transferAmount = Math.max(1, Math.min(transferAmount, amount));
    }

    public void add(Item item, int amount) {
        if (item == null || amount <= 0) return;

        if (this.item == item) {
            this.amount += amount;
            transferAmount = Math.max(1, Math.min(transferAmount, this.amount));
        } else if (isEmpty()) {
            set(item, amount);
        }
    }

    public boolean remove(int amountToRemove) {
        if (isEmpty() || amountToRemove <= 0) return false;

        int removed = Math.min(amountToRemove, amount);
        amount -= removed;

        if (amount <= 0) {
            clear();
        } else {
            transferAmount = Math.max(1, Math.min(transferAmount, amount));
        }

        return removed > 0;
    }

    public void clear() {
        item = null;
        amount = 0;
        transferAmount = 1;
    }

    public void adjustTransferAmount(int delta) {
        if (isEmpty() || delta == 0) return;

        int current = getTransferAmount();
        int next = current + delta;

        if (next < 1) {
            next = amount;
        } else if (next > amount) {
            next = 1;
        }

        transferAmount = next;
    }

    public int returnAllToInventory() {
        if (isEmpty()) return 0;

        int returned = amount;
        inventory.add(item, returned);
        clear();
        return returned;
    }

    /**
     * Pipettes the hovered item type into the active hotbar slot (reusing an
     * existing hotbar slot when the item is already assigned). The inventory
     * stack stays untouched so the pipetted block can be placed immediately.
     */
    public boolean pipette(Item target) {
        if (target == null || !isEmpty()) return false;
        if (hotbar == null || inventory.get(target) <= 0) return false;

        return hotbar.selectItem(target);
    }

    public void beginFrame() {
        hover = null;
        pointerConsumed = false;
        qHandled = false;
    }

    public void consumePointer() {
        pointerConsumed = true;
    }

    public boolean wasPointerConsumed() {
        return pointerConsumed;
    }

    public void markQHandled() {
        qHandled = true;
    }

    public boolean wasQHandled() {
        return qHandled;
    }

    public void setHover(Item item, int amount, int actions) {
        if (item == null) {
            hover = null;
            return;
        }

        hover = new HoverInfo(item, Math.max(0, amount), actions);
    }

    public HoverInfo getHover() {
        return hover;
    }

    public void clearHover() {
        hover = null;
    }
}
