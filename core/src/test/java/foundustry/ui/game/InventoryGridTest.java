package foundustry.ui.game;

import foundustry.testsupport.ContentTestBase;
import foundustry.types.item.Item;
import foundustry.world.player.inventory.Inventory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class InventoryGridTest extends ContentTestBase {

    @Test
    void maxStackHandlesNullAndInvalidValues() {
        Item item = newItem("item");

        assertEquals(1, InventoryGrid.maxStack(null));
        item.stackSize = 0;
        assertEquals(1, InventoryGrid.maxStack(item));
        item.stackSize = -5;
        assertEquals(1, InventoryGrid.maxStack(item));
        item.stackSize = 25;
        assertEquals(25, InventoryGrid.maxStack(item));
    }

    @Test
    void syncPopulatesStacksForInventoryItems() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        Inventory inventory = new Inventory();
        inventory.add(coal, 25);
        InventoryGrid grid = new InventoryGrid(5);

        grid.sync(inventory);

        assertEquals(3, grid.firstEmpty());
        assertSame(coal, grid.get(0));
        assertSame(coal, grid.get(1));
        assertSame(coal, grid.get(2));
        assertNull(grid.get(3));
        assertEquals(10, grid.getAmount(0));
        assertEquals(10, grid.getAmount(1));
        assertEquals(5, grid.getAmount(2));
        assertEquals(0, grid.indexOf(coal));
        assertSame(coal, grid.get(grid.indexOf(coal)));
    }

    @Test
    void syncShrinksStacksWhenItemsAreRemoved() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        Inventory inventory = new Inventory();
        inventory.add(coal, 25);
        InventoryGrid grid = new InventoryGrid(5);
        grid.sync(inventory);

        inventory.remove(coal, 18); // 7 left -> one stack
        grid.sync(inventory);

        assertSame(coal, grid.get(0));
        assertEquals(7, grid.getAmount(0));
        assertNull(grid.get(1));
        assertEquals(1, grid.firstEmpty());
    }

    @Test
    void syncClearsSlotsWhenItemCompletelyRemoved() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 3);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);

        inventory.remove(coal, 3);
        grid.sync(inventory);

        assertNull(grid.get(0));
        assertEquals(0, grid.getAmount(0));
        assertEquals(0, grid.firstEmpty());
    }

    @Test
    void syncHandlesMultipleItemsAndLimitedSlotCount() {
        Item coal = newItem("coal");
        Item iron = newItem("iron");
        coal.stackSize = 10;
        iron.stackSize = 5;
        Inventory inventory = new Inventory();
        inventory.add(coal, 15);
        inventory.add(iron, 7);
        InventoryGrid grid = new InventoryGrid(3);

        grid.sync(inventory);

        int coalSlots = 0;
        int ironSlots = 0;
        int totalCoal = 0;
        int totalIron = 0;
        for (int i = 0; i < grid.size(); i++) {
            if (grid.get(i) == coal) {
                coalSlots++;
                totalCoal += grid.getAmount(i);
            } else if (grid.get(i) == iron) {
                ironSlots++;
                totalIron += grid.getAmount(i);
            }
        }

        // Only 3 slots available; coal takes 2 and iron gets the remaining one.
        assertEquals(2, coalSlots);
        assertEquals(1, ironSlots);
        assertEquals(15, totalCoal);
        assertEquals(5, totalIron);
    }

    @Test
    void syncEmptyInventoryClearsGrid() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 1);
        InventoryGrid grid = new InventoryGrid(2);
        grid.sync(inventory);

        inventory.clear();
        grid.sync(inventory);

        assertNull(grid.get(0));
        assertEquals(0, grid.getAmount(0));
    }

    @Test
    void assignAndClearSlotRespectBounds() {
        Item coal = newItem("coal");
        InventoryGrid grid = new InventoryGrid(2);

        grid.assign(0, coal);
        assertSame(coal, grid.get(0));
        assertEquals(0, grid.getAmount(0));

        grid.assign(-1, coal);
        grid.assign(2, coal);
        assertNull(grid.get(-1));
        assertNull(grid.get(2));
        assertEquals(0, grid.getAmount(-1));
        assertEquals(0, grid.getAmount(2));

        grid.assign(0, null);
        assertNull(grid.get(0));

        grid.assign(1, coal);
        grid.clearSlot(1);
        assertNull(grid.get(1));
        grid.clearSlot(-1);
        grid.clearSlot(5);
    }

    @Test
    void indexOfAndFirstEmptyWorkWithEmptyGrid() {
        Item coal = newItem("coal");
        InventoryGrid grid = new InventoryGrid(3);

        assertEquals(-1, grid.indexOf(coal));
        assertEquals(0, grid.firstEmpty());
        assertEquals(3, grid.size());

        grid.clear();
        assertNull(grid.get(0));
    }
}
