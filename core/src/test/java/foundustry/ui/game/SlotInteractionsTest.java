package foundustry.ui.game;

import com.badlogic.gdx.Input;
import foundustry.testsupport.ContentTestBase;
import foundustry.types.item.Item;
import foundustry.world.player.inventory.Inventory;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotInteractionsTest extends ContentTestBase {

    @Test
    void storageHoverActionsForEmptySlotWithoutCursorItems() {
        CursorStack cursor = new CursorStack(new Inventory());

        assertEquals(0, SlotInteractions.storageHoverActions(cursor, null, 0, false));
        assertEquals(0, SlotInteractions.storageHoverActions(cursor, newItem("item"), 0, true));
        assertEquals(0, SlotInteractions.storageHoverActions(cursor, newItem("item"), -1, true));
    }

    @Test
    void storageHoverActionsForEmptySlotWithCursorItems() {
        Item held = newItem("held");
        CursorStack cursor = new CursorStack(new Inventory());
        cursor.set(held, 1);

        int actions = SlotInteractions.storageHoverActions(cursor, null, 0, false);

        assertTrue((actions & CursorStack.ACTION_LMB) != 0);
        assertTrue((actions & CursorStack.ACTION_RMB) != 0);
        assertTrue((actions & CursorStack.ACTION_Q) != 0);
        assertTrue((actions & CursorStack.ACTION_SHIFT_LMB) == 0);
    }

    @Test
    void storageHoverActionsForFilledSlotWithEmptyCursor() {
        Item coal = newItem("coal");
        CursorStack cursor = new CursorStack(new Inventory());

        int actions = SlotInteractions.storageHoverActions(cursor, coal, 5, false);

        assertTrue((actions & CursorStack.ACTION_LMB) != 0);
        assertTrue((actions & CursorStack.ACTION_RMB) != 0);
        assertTrue((actions & CursorStack.ACTION_Q) != 0);
        assertTrue((actions & CursorStack.ACTION_SHIFT_LMB) == 0);
    }

    @Test
    void storageHoverActionsAddsTransferActionsWhenTargetExists() {
        Item coal = newItem("coal");
        CursorStack cursor = new CursorStack(new Inventory());

        int actions = SlotInteractions.storageHoverActions(cursor, coal, 5, true);

        assertTrue((actions & CursorStack.ACTION_SHIFT_LMB) != 0);
        assertTrue((actions & CursorStack.ACTION_CTRL_LMB) != 0);
        assertTrue((actions & CursorStack.ACTION_CTRL_RMB) != 0);
    }

    @Test
    void storageHoverActionsDependsOnCursorItemMatch() {
        Item coal = newItem("coal");
        Item iron = newItem("iron");
        CursorStack cursor = new CursorStack(new Inventory());

        cursor.set(coal, 3);
        int sameItem = SlotInteractions.storageHoverActions(cursor, coal, 5, false);
        assertTrue((sameItem & CursorStack.ACTION_LMB) != 0);
        assertTrue((sameItem & CursorStack.ACTION_RMB) != 0);

        cursor.set(iron, 3);
        int differentItem = SlotInteractions.storageHoverActions(cursor, coal, 5, false);
        assertTrue((differentItem & CursorStack.ACTION_LMB) != 0);
        assertTrue((differentItem & CursorStack.ACTION_RMB) == 0);
    }

    @Test
    void leftClickPicksUpWholeStackFromSlot() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        Inventory inventory = new Inventory();
        inventory.add(coal, 7);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.LEFT, false, false, null
        );

        assertEquals(7, cursor.getAmount());
        assertSame(coal, cursor.getItem());
        assertEquals(0, inventory.get(coal));
        assertNull(grid.get(0));
    }

    @Test
    void rightClickPicksUpCeilHalfFromSlot() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        Inventory inventory = new Inventory();
        inventory.add(coal, 7);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.RIGHT, false, false, null
        );

        assertEquals(4, cursor.getAmount());
        assertEquals(3, inventory.get(coal));
    }

    @Test
    void placingFromCursorIntoEmptySlotMovesTransferAmount() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        Inventory inventory = new Inventory();
        InventoryGrid grid = new InventoryGrid(3);
        CursorStack cursor = new CursorStack(inventory);
        cursor.set(coal, 5);
        cursor.adjustTransferAmount(1); // transfer amount = 2

        SlotInteractions.handleStorageSlot(
                inventory, grid, 1, cursor, Input.Buttons.LEFT, false, false, null
        );

        assertSame(coal, grid.get(1));
        assertEquals(2, inventory.get(coal));
        assertEquals(3, cursor.getAmount());
    }

    @Test
    void rightClickPlacesHalfFromCursorIntoEmptySlot() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        Inventory inventory = new Inventory();
        InventoryGrid grid = new InventoryGrid(3);
        CursorStack cursor = new CursorStack(inventory);
        cursor.set(coal, 5);

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.RIGHT, false, false, null
        );

        assertEquals(3, inventory.get(coal));
        assertEquals(2, cursor.getAmount());
    }

    @Test
    void shiftLeftClicksTransfersWholeSlotToTarget() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 8);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);
        AtomicInteger inserted = new AtomicInteger();
        SlotInteractions.TransferTarget target = (inv, item, amount) -> {
            inserted.set(amount);
            return amount;
        };

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.LEFT, true, false, target
        );

        assertEquals(8, inserted.get());
    }

    @Test
    void ctrlRightClicksTransfersHalfSlotToTarget() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 8);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);
        AtomicInteger inserted = new AtomicInteger();
        SlotInteractions.TransferTarget target = (inv, item, amount) -> {
            inserted.set(amount);
            return amount;
        };

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.RIGHT, false, true, target
        );

        assertEquals(4, inserted.get());
    }

    @Test
    void shiftOrCtrlClickOnEmptySlotDoesNotPlaceCursorItem() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        InventoryGrid grid = new InventoryGrid(3);
        CursorStack cursor = new CursorStack(inventory);
        cursor.set(coal, 4);

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.LEFT, true, false, null
        );
        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.LEFT, false, true, null
        );

        assertNull(grid.get(0));
        assertEquals(4, cursor.getAmount());
        assertEquals(0, inventory.get(coal));
    }

    @Test
    void clickingSameItemMergesCursorIntoSlot() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        Inventory inventory = new Inventory();
        inventory.add(coal, 6);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);
        cursor.set(coal, 7);

        // Right click moves ceil(7 / 2) = 4 into slot (capacity 4).
        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.RIGHT, false, false, null
        );

        assertEquals(10, inventory.get(coal));
        assertEquals(3, cursor.getAmount());
    }

    @Test
    void leftClickSwapsDifferentItemsBetweenSlotAndCursor() {
        Item coal = newItem("coal");
        Item iron = newItem("iron");
        Inventory inventory = new Inventory();
        inventory.add(coal, 3);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);
        cursor.set(iron, 2);

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.LEFT, false, false, null
        );

        assertEquals(0, inventory.get(coal));
        assertEquals(2, inventory.get(iron));
        assertSame(iron, grid.get(0));
        assertSame(coal, cursor.getItem());
        assertEquals(3, cursor.getAmount());
    }

    @Test
    void otherMouseButtonsAreIgnored() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 3);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.MIDDLE, false, false, null
        );

        assertEquals(3, inventory.get(coal));
        assertTrue(cursor.isEmpty());
        assertSame(coal, grid.get(0));
    }

    @Test
    void ctrlRightWithTargetUsesCeilHalfAndSyncsGrid() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 5);
        InventoryGrid grid = new InventoryGrid(3);
        grid.sync(inventory);
        CursorStack cursor = new CursorStack(inventory);
        AtomicReference<Item> item = new AtomicReference<>();
        AtomicInteger amount = new AtomicInteger();
        SlotInteractions.TransferTarget target = (inv, stack, count) -> {
            item.set(stack);
            amount.set(count);
            inv.remove(stack, count);
            return count;
        };

        SlotInteractions.handleStorageSlot(
                inventory, grid, 0, cursor, Input.Buttons.RIGHT, false, true, target
        );

        assertSame(coal, item.get());
        assertEquals(3, amount.get());
        assertEquals(2, inventory.get(coal));
        assertEquals(2, grid.getAmount(0));
        assertFalse(cursor.hasItems());
    }
}
