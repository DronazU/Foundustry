package foundustry.ui.game;

import foundustry.testsupport.ContentTestBase;
import foundustry.types.item.Item;
import foundustry.world.player.inventory.Inventory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CursorStackTest extends ContentTestBase {

    @Test
    void startsEmptyWithSingleTransferAmount() {
        CursorStack cursor = new CursorStack(new Inventory());

        assertTrue(cursor.isEmpty());
        assertFalse(cursor.hasItems());
        assertNull(cursor.getItem());
        assertEquals(0, cursor.getAmount());
        assertEquals(1, cursor.getTransferAmount());
    }

    @Test
    void setStoresItemAndCapsAmountToStackSize() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        CursorStack cursor = new CursorStack(new Inventory());

        cursor.set(coal, 25);

        assertSame(coal, cursor.getItem());
        assertEquals(10, cursor.getAmount());
        assertTrue(cursor.hasItems());
    }

    @Test
    void setWithInvalidValuesClearsCursor() {
        Item coal = newItem("coal");
        CursorStack cursor = new CursorStack(new Inventory());
        cursor.set(coal, 5);

        cursor.set(null, 1);
        assertTrue(cursor.isEmpty());

        cursor.set(coal, 5);
        cursor.set(coal, 0);
        assertTrue(cursor.isEmpty());

        cursor.set(coal, 5);
        cursor.set(coal, -3);
        assertTrue(cursor.isEmpty());
    }

    @Test
    void addAccumulatesSameItemAndRespectsStackSize() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        CursorStack cursor = new CursorStack(new Inventory());

        cursor.set(coal, 6);
        cursor.add(coal, 8);

        assertEquals(10, cursor.getAmount());
    }

    @Test
    void addSetsItemWhenCursorIsEmptyAndIgnoresDifferentItemWhenOccupied() {
        Item coal = newItem("coal");
        Item iron = newItem("iron");
        CursorStack cursor = new CursorStack(new Inventory());

        cursor.set(coal, 2);
        cursor.add(iron, 3);
        assertSame(coal, cursor.getItem());
        assertEquals(2, cursor.getAmount());

        cursor.clear();
        cursor.add(iron, 3);
        assertSame(iron, cursor.getItem());
        assertEquals(3, cursor.getAmount());
    }

    @Test
    void addIgnoresInvalidArguments() {
        Item coal = newItem("coal");
        CursorStack cursor = new CursorStack(new Inventory());

        cursor.add(null, 1);
        cursor.add(coal, 0);
        cursor.add(coal, -1);

        assertTrue(cursor.isEmpty());
    }

    @Test
    void removePartiallyReducesAmountAndClearsWhenEmpty() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        CursorStack cursor = new CursorStack(new Inventory());
        cursor.set(coal, 5);

        assertTrue(cursor.remove(3));
        assertEquals(2, cursor.getAmount());

        assertTrue(cursor.remove(5));
        assertTrue(cursor.isEmpty());
        assertEquals(0, cursor.getAmount());
    }

    @Test
    void removeRejectsInvalidRequests() {
        Item coal = newItem("coal");
        CursorStack cursor = new CursorStack(new Inventory());

        assertFalse(cursor.remove(1));

        cursor.set(coal, 3);
        assertFalse(cursor.remove(0));
        assertFalse(cursor.remove(-2));
        assertEquals(3, cursor.getAmount());
    }

    @Test
    void clearResetsTransferAmount() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        CursorStack cursor = new CursorStack(new Inventory());
        cursor.set(coal, 10);
        cursor.adjustTransferAmount(1);
        assertEquals(2, cursor.getTransferAmount());

        cursor.clear();

        assertTrue(cursor.isEmpty());
        assertEquals(1, cursor.getTransferAmount());
    }

    @Test
    void adjustTransferAmountWrapsAroundBounds() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        CursorStack cursor = new CursorStack(new Inventory());

        cursor.adjustTransferAmount(1);
        assertEquals(1, cursor.getTransferAmount());

        cursor.set(coal, 5);
        assertEquals(1, cursor.getTransferAmount());

        cursor.adjustTransferAmount(1);
        assertEquals(2, cursor.getTransferAmount());

        cursor.adjustTransferAmount(-2);
        assertEquals(5, cursor.getTransferAmount());

        cursor.adjustTransferAmount(1);
        assertEquals(1, cursor.getTransferAmount());
    }

    @Test
    void transferAmountNeverExceedsCursorAmount() {
        Item coal = newItem("coal");
        coal.stackSize = 10;
        CursorStack cursor = new CursorStack(new Inventory());
        cursor.set(coal, 10);
        cursor.adjustTransferAmount(1);
        cursor.adjustTransferAmount(1);
        assertEquals(3, cursor.getTransferAmount());

        cursor.remove(8);

        assertEquals(2, cursor.getAmount());
        assertEquals(2, cursor.getTransferAmount());
    }

    @Test
    void returnAllToInventoryAddsItemsAndClearsCursor() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        CursorStack cursor = new CursorStack(inventory);
        cursor.set(coal, 5);

        int returned = cursor.returnAllToInventory();

        assertEquals(5, returned);
        assertEquals(5, inventory.get(coal));
        assertTrue(cursor.isEmpty());
    }

    @Test
    void returnAllToInventoryReturnsZeroWhenEmpty() {
        CursorStack cursor = new CursorStack(new Inventory());

        assertEquals(0, cursor.returnAllToInventory());
    }

    @Test
    void hoverAndFrameFlagsWorkCorrectly() {
        Item coal = newItem("coal");
        CursorStack cursor = new CursorStack(new Inventory());

        cursor.setHover(coal, 4, CursorStack.ACTION_LMB);
        assertEquals(coal, cursor.getHover().item);
        assertEquals(4, cursor.getHover().amount);
        assertEquals(CursorStack.ACTION_LMB, cursor.getHover().actions);

        cursor.setHover(null, 5, 0);
        assertNull(cursor.getHover());

        cursor.setHover(coal, -5, 0);
        assertEquals(0, cursor.getHover().amount);

        cursor.consumePointer();
        cursor.markQHandled();
        assertTrue(cursor.wasPointerConsumed());
        assertTrue(cursor.wasQHandled());

        cursor.beginFrame();
        assertNull(cursor.getHover());
        assertFalse(cursor.wasPointerConsumed());
        assertFalse(cursor.wasQHandled());
    }

    @Test
    void clearHoverRemovesHoverOnly() {
        Item coal = newItem("coal");
        CursorStack cursor = new CursorStack(new Inventory());
        cursor.setHover(coal, 1, 0);

        cursor.clearHover();

        assertNull(cursor.getHover());
    }

    @Test
    void pipetteFailsWithoutHotbarOrInventoryItems() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        CursorStack cursor = new CursorStack(inventory);

        assertFalse(cursor.pipette(null));
        assertFalse(cursor.pipette(coal));

        inventory.add(coal, 1);
        assertFalse(cursor.pipette(coal));

        cursor.set(coal, 1);
        assertFalse(cursor.pipette(coal));
    }
}
