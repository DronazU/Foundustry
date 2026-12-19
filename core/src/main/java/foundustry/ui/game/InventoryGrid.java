package foundustry.ui.game;

import foundustry.types.item.Item;
import foundustry.world.player.inventory.Inventory;

/**
 * Stable visual slot layout on top of the aggregate player Inventory.
 * Every item type occupies one slot until its count reaches zero.
 */
public class InventoryGrid {

    private final Item[] slots;

    public InventoryGrid(int slotCount) {
        slots = new Item[slotCount];
    }

    public void sync(Inventory inventory) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null && inventory.get(slots[i]) <= 0) {
                slots[i] = null;
            }
        }

        for (Item item : inventory.getItems().keySet()) {
            if (item == null || inventory.get(item) <= 0) continue;
            if (indexOf(item) >= 0) continue;

            int empty = firstEmpty();
            if (empty < 0) break;

            slots[empty] = item;
        }
    }

    public int size() {
        return slots.length;
    }

    public Item get(int index) {
        if (index < 0 || index >= slots.length) return null;
        return slots[index];
    }

    public void assign(int index, Item item) {
        if (index < 0 || index >= slots.length) return;

        if (item != null) {
            int existing = indexOf(item);
            if (existing >= 0 && existing != index) {
                slots[existing] = null;
            }
        }

        slots[index] = item;
    }

    public void clearSlot(int index) {
        if (index < 0 || index >= slots.length) return;
        slots[index] = null;
    }

    public int indexOf(Item item) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == item) return i;
        }
        return -1;
    }

    public int firstEmpty() {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == null) return i;
        }
        return -1;
    }

    public void clear() {
        for (int i = 0; i < slots.length; i++) {
            slots[i] = null;
        }
    }
}
