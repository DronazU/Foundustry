package foundustry.ui.game;

import foundustry.types.item.Item;
import foundustry.world.player.inventory.Inventory;

import java.util.LinkedHashMap;
import java.util.Map;

public class InventoryGrid {

    private final Item[] slots;
    private final int[] amounts;

    public InventoryGrid(int slotCount) {
        slots = new Item[slotCount];
        amounts = new int[slotCount];
    }

    public static int maxStack(Item item) {
        return item == null ? 1 : Math.max(1, item.stackSize);
    }

    public void sync(Inventory inventory) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null && inventory.get(slots[i]) <= 0) {
                slots[i] = null;
                amounts[i] = 0;
            }
        }

        Map<Item, Integer> targetStacks = new LinkedHashMap<>();
        for (Item item : inventory.getItems().keySet()) {
            int total = inventory.get(item);
            if (item == null || total <= 0) continue;
            targetStacks.put(item, stackCount(item, total));
        }

        for (Map.Entry<Item, Integer> entry : targetStacks.entrySet()) {
            Item item = entry.getKey();
            int desired = entry.getValue();
            int current = countSlots(item);

            while (current > desired) {
                int last = lastSlotOf(item);
                if (last < 0) break;
                slots[last] = null;
                amounts[last] = 0;
                current--;
            }
        }

        for (Map.Entry<Item, Integer> entry : targetStacks.entrySet()) {
            Item item = entry.getKey();
            int desired = entry.getValue();
            int current = countSlots(item);

            while (current < desired) {
                int empty = firstEmpty();
                if (empty < 0) break;
                slots[empty] = item;
                amounts[empty] = 0;
                current++;
            }
        }

        for (Map.Entry<Item, Integer> entry : targetStacks.entrySet()) {
            Item item = entry.getKey();
            int remaining = inventory.get(item);
            int maxStack = maxStack(item);

            for (int i = 0; i < slots.length; i++) {
                if (slots[i] != item) continue;
                int stack = Math.min(remaining, maxStack);
                amounts[i] = stack;
                remaining -= stack;
            }
        }
    }

    public int size() {
        return slots.length;
    }

    public Item get(int index) {
        if (index < 0 || index >= slots.length) return null;
        return slots[index];
    }

    public int getAmount(int index) {
        if (index < 0 || index >= slots.length) return 0;
        return amounts[index];
    }

    public void assign(int index, Item item) {
        if (index < 0 || index >= slots.length) return;

        if (item == null) {
            clearSlot(index);
            return;
        }

        slots[index] = item;
        amounts[index] = 0;
    }

    public void clearSlot(int index) {
        if (index < 0 || index >= slots.length) return;
        slots[index] = null;
        amounts[index] = 0;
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
            amounts[i] = 0;
        }
    }

    private int countSlots(Item item) {
        int count = 0;
        for (Item slot : slots) {
            if (slot == item) count++;
        }
        return count;
    }

    private int lastSlotOf(Item item) {
        for (int i = slots.length - 1; i >= 0; i--) {
            if (slots[i] == item) return i;
        }
        return -1;
    }

    private static int stackCount(Item item, int total) {
        int maxStack = maxStack(item);
        return (total + maxStack - 1) / maxStack;
    }
}
