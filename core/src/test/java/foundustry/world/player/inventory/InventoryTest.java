package foundustry.world.player.inventory;

import foundustry.testsupport.ContentTestBase;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStackList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryTest extends ContentTestBase {

    @Test
    void addStoresAndAccumulatesItems() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();

        inventory.add(coal, 5);
        inventory.add(coal, 3);

        assertEquals(8, inventory.get(coal));
    }

    @Test
    void addIgnoresNullAndNonPositiveAmounts() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();

        inventory.add(null, 5);
        inventory.add(coal, 0);
        inventory.add(coal, -2);

        assertEquals(0, inventory.get(coal));
        assertTrue(inventory.getItems().isEmpty());
    }

    @Test
    void getReturnsZeroForMissingItem() {
        Inventory inventory = new Inventory();

        assertEquals(0, inventory.get(newItem("missing")));
        assertEquals(0, inventory.get(null));
    }

    @Test
    void removeSubtractsPartialAmount() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 10);

        assertTrue(inventory.remove(coal, 4));

        assertEquals(6, inventory.get(coal));
    }

    @Test
    void removeExactAmountDeletesEntry() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 10);

        assertTrue(inventory.remove(coal, 10));

        assertEquals(0, inventory.get(coal));
        assertFalse(inventory.getItems().containsKey(coal));
    }

    @Test
    void removeFailsWhenNotEnoughItems() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 3);

        assertFalse(inventory.remove(coal, 4));

        assertEquals(3, inventory.get(coal));
    }

    @Test
    void removeRejectsInvalidArguments() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 3);

        assertFalse(inventory.remove(null, 1));
        assertFalse(inventory.remove(coal, 0));
        assertFalse(inventory.remove(coal, -1));
        assertEquals(3, inventory.get(coal));
    }

    @Test
    void getCraftableAmountReturnsZeroForInvalidItems() {
        Inventory inventory = new Inventory();
        Item nonCraftable = newItem("non-craftable");
        nonCraftable.inventoryCraftable = false;
        Item noRequirements = newItem("no-requirements");

        assertEquals(0, inventory.getCraftableAmount(null));
        assertEquals(0, inventory.getCraftableAmount(nonCraftable));
        assertEquals(0, inventory.getCraftableAmount(noRequirements));
    }

    @Test
    void getCraftableAmountUsesMinimumAcrossRequirements() {
        Item iron = newItem("iron");
        Item coal = newItem("coal");
        Item plate = newItem("plate");
        plate.requirements.with(iron, 2).with(coal, 1);

        Inventory inventory = new Inventory();
        inventory.add(iron, 7);
        inventory.add(coal, 10);

        assertEquals(3, inventory.getCraftableAmount(plate));
    }

    @Test
    void getCraftableAmountMergesDuplicateRequirements() {
        Item iron = newItem("iron");
        Item plate = newItem("plate");
        plate.requirements.with(iron, 2).with(iron, 3);

        Inventory inventory = new Inventory();
        inventory.add(iron, 9);

        assertEquals(1, inventory.getCraftableAmount(plate));
    }

    @Test
    void getCraftableAmountReturnsZeroWhenMissingResources() {
        Item iron = newItem("iron");
        Item plate = newItem("plate");
        plate.requirements.with(iron, 2);

        Inventory inventory = new Inventory();
        inventory.add(iron, 1);

        assertEquals(0, inventory.getCraftableAmount(plate));
    }

    @Test
    void canRemoveAllChecksCombinedDuplicateRequirements() {
        Item iron = newItem("iron");
        Inventory inventory = new Inventory();
        inventory.add(iron, 4);
        ItemStackList requirements = new ItemStackList().with(iron, 2).with(iron, 3);

        assertFalse(inventory.canRemoveAll(requirements));
    }

    @Test
    void canRemoveAllReturnsTrueWhenRequirementsAreSatisfied() {
        Item iron = newItem("iron");
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(iron, 5);
        inventory.add(coal, 1);
        ItemStackList requirements = new ItemStackList().with(iron, 5).with(coal, 1);

        assertTrue(inventory.canRemoveAll(requirements));
    }

    @Test
    void removeAllConsumesRequirementsOnSuccess() {
        Item iron = newItem("iron");
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(iron, 5);
        inventory.add(coal, 3);
        ItemStackList requirements = new ItemStackList().with(iron, 2).with(coal, 3);

        assertTrue(inventory.removeAll(requirements));

        assertEquals(3, inventory.get(iron));
        assertEquals(0, inventory.get(coal));
    }

    @Test
    void removeAllIsAtomicWhenRequirementsCannotBeMet() {
        Item iron = newItem("iron");
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(iron, 5);
        inventory.add(coal, 1);
        ItemStackList requirements = new ItemStackList().with(iron, 2).with(coal, 3);

        assertFalse(inventory.removeAll(requirements));

        assertEquals(5, inventory.get(iron));
        assertEquals(1, inventory.get(coal));
    }

    @Test
    void getItemsIsUnmodifiableView() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 1);

        assertThrows(UnsupportedOperationException.class,
                () -> inventory.getItems().put(coal, 5));
    }

    @Test
    void clearRemovesEverything() {
        Item coal = newItem("coal");
        Inventory inventory = new Inventory();
        inventory.add(coal, 10);

        inventory.clear();

        assertTrue(inventory.getItems().isEmpty());
        assertEquals(0, inventory.get(coal));
    }
}
