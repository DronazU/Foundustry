package foundustry.ui.game;

import foundustry.testsupport.ContentTestBase;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.recipe.Recipe;
import foundustry.world.Building;
import foundustry.world.player.inventory.Inventory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MachineTransferTest extends ContentTestBase {

    private static Item fuelItem(String name, int stackSize) {
        Item item = newItem(name);
        item.flammability = 0.5f;
        item.fuelEnergy = 100;
        item.stackSize = stackSize;
        return item;
    }

    private static Block fuelBlock(String name) {
        Block block = newBlock(name);
        block.fuelConsumption = 100f;
        return block;
    }

    @Test
    void isFuelRequiresPositiveFlammabilityAndEnergy() {
        Item fuel = fuelItem("fuel", 10);
        Item noEnergy = newItem("no-energy");
        noEnergy.flammability = 0.5f;
        noEnergy.fuelEnergy = 0;
        Item noFlammability = newItem("no-flammability");
        noFlammability.flammability = 0f;
        noFlammability.fuelEnergy = 100;

        assertFalse(MachineTransfer.isFuel(null));
        assertTrue(MachineTransfer.isFuel(fuel));
        assertFalse(MachineTransfer.isFuel(noEnergy));
        assertFalse(MachineTransfer.isFuel(noFlammability));
    }

    @Test
    void isRecipeInputChecksCurrentRecipeInputs() {
        Item input = newItem("input");
        Item output = newItem("output");
        Item other = newItem("other");
        Block block = fuelBlock("machine");
        Building building = new Building(block, 0, 0, 0, false);

        assertFalse(MachineTransfer.isRecipeInput(null, input));
        assertFalse(MachineTransfer.isRecipeInput(building, null));
        assertFalse(MachineTransfer.isRecipeInput(building, input));

        building.currentRecipe = newRecipe("recipe", 1f)
                .input(input, 1)
                .output(output, 1);

        assertTrue(MachineTransfer.isRecipeInput(building, input));
        assertFalse(MachineTransfer.isRecipeInput(building, other));
    }

    @Test
    void canInsertFuelIntoFuelConsumingBuildingWhenThereIsRoom() {
        Item fuel = fuelItem("fuel", 10);
        Block block = fuelBlock("machine");
        Building building = new Building(block, 0, 0, 0, false);

        assertFalse(MachineTransfer.canInsert(null, fuel));
        assertFalse(MachineTransfer.canInsert(building, null));
        assertTrue(MachineTransfer.canInsert(building, fuel));

        building.fuelInventory.add(fuel, 10);
        assertFalse(MachineTransfer.canInsert(building, fuel));
    }

    @Test
    void canInsertRecipeInputOnlyWhenRoomAvailable() {
        Item input = newItem("input");
        input.stackSize = 5;
        Item output = newItem("output");
        Block block = newBlock("machine");
        Building building = new Building(block, 0, 0, 0, false);
        building.currentRecipe = newRecipe("recipe", 1f)
                .input(input, 1)
                .output(output, 1);

        assertTrue(MachineTransfer.canInsert(building, input));

        building.inputInventory.add(input, 5);
        assertFalse(MachineTransfer.canInsert(building, input));
    }

    @Test
    void insertFromPlayerMovesFuelIntoFuelInventory() {
        Item fuel = fuelItem("fuel", 10);
        Block block = fuelBlock("machine");
        Building building = new Building(block, 0, 0, 0, false);
        Inventory player = new Inventory();
        player.add(fuel, 8);

        int moved = MachineTransfer.insertFromPlayer(player, building, fuel, 100);

        assertEquals(8, moved);
        assertEquals(0, player.get(fuel));
        assertEquals(8, building.fuelInventory.get(fuel));
    }

    @Test
    void insertFromPlayerMovesRecipeInputIntoInputInventory() {
        Item input = newItem("input");
        input.stackSize = 10;
        Item output = newItem("output");
        Block block = newBlock("machine");
        Building building = new Building(block, 0, 0, 0, false);
        building.currentRecipe = newRecipe("recipe", 1f)
                .input(input, 1)
                .output(output, 1);
        Inventory player = new Inventory();
        player.add(input, 6);

        int moved = MachineTransfer.insertFromPlayer(player, building, input, 4);

        assertEquals(4, moved);
        assertEquals(2, player.get(input));
        assertEquals(4, building.inputInventory.get(input));
    }

    @Test
    void insertFromPlayerRespectsCapacityAndRejectsUnknownItems() {
        Item fuel = fuelItem("fuel", 10);
        Item unknown = newItem("unknown");
        Block block = fuelBlock("machine");
        Building building = new Building(block, 0, 0, 0, false);
        building.fuelInventory.add(fuel, 7);
        Inventory player = new Inventory();
        player.add(fuel, 5);
        player.add(unknown, 5);

        int movedFuel = MachineTransfer.insertFromPlayer(player, building, fuel, 5);
        int movedUnknown = MachineTransfer.insertFromPlayer(player, building, unknown, 5);

        assertEquals(3, movedFuel);
        assertEquals(2, player.get(fuel));
        assertEquals(10, building.fuelInventory.get(fuel));
        assertEquals(0, movedUnknown);
        assertEquals(5, player.get(unknown));
    }

    @Test
    void insertFromPlayerReturnsZeroForInvalidArguments() {
        Item fuel = fuelItem("fuel", 10);
        Building building = new Building(fuelBlock("machine"), 0, 0, 0, false);
        Inventory player = new Inventory();

        assertEquals(0, MachineTransfer.insertFromPlayer(null, building, fuel, 1));
        assertEquals(0, MachineTransfer.insertFromPlayer(player, null, fuel, 1));
        assertEquals(0, MachineTransfer.insertFromPlayer(player, building, null, 1));
        assertEquals(0, MachineTransfer.insertFromPlayer(player, building, fuel, 1));
    }

    @Test
    void insertCursorMovesAcceptedItemsAndRemovesThemFromCursor() {
        Item fuel = fuelItem("fuel", 10);
        Building building = new Building(fuelBlock("machine"), 0, 0, 0, false);
        CursorStack cursor = new CursorStack(new Inventory());
        cursor.set(fuel, 6);

        int moved = MachineTransfer.insertCursor(cursor, building, 4);

        assertEquals(4, moved);
        assertEquals(2, cursor.getAmount());
        assertEquals(4, building.fuelInventory.get(fuel));
    }

    @Test
    void insertCursorRejectsInvalidOrUnacceptedItems() {
        Item fuel = fuelItem("fuel", 10);
        Item unknown = newItem("unknown");
        Building building = new Building(fuelBlock("machine"), 0, 0, 0, false);
        CursorStack cursor = new CursorStack(new Inventory());

        assertEquals(0, MachineTransfer.insertCursor(null, building, 1));
        assertEquals(0, MachineTransfer.insertCursor(cursor, null, 1));

        cursor.set(unknown, 3);
        assertEquals(0, MachineTransfer.insertCursor(cursor, building, 3));
        assertEquals(3, cursor.getAmount());

        cursor.set(fuel, 5);
        building.fuelInventory.add(fuel, 10);
        assertEquals(0, MachineTransfer.insertCursor(cursor, building, 5));
        assertEquals(5, cursor.getAmount());
    }

    @Test
    void extractToPlayerMovesItemsFromSource() {
        Item coal = newItem("coal");
        Inventory source = new Inventory();
        source.add(coal, 10);
        Inventory player = new Inventory();

        int extracted = MachineTransfer.extractToPlayer(player, source, coal, 4);

        assertEquals(4, extracted);
        assertEquals(6, source.get(coal));
        assertEquals(4, player.get(coal));
    }

    @Test
    void extractToPlayerClampsToAvailableAndHandlesInvalidArguments() {
        Item coal = newItem("coal");
        Inventory source = new Inventory();
        source.add(coal, 3);
        Inventory player = new Inventory();

        assertEquals(0, MachineTransfer.extractToPlayer(null, source, coal, 1));
        assertEquals(0, MachineTransfer.extractToPlayer(player, null, coal, 1));
        assertEquals(0, MachineTransfer.extractToPlayer(player, source, null, 1));
        assertEquals(0, MachineTransfer.extractToPlayer(player, source, coal, 0));

        int extracted = MachineTransfer.extractToPlayer(player, source, coal, 10);

        assertEquals(3, extracted);
        assertEquals(0, source.get(coal));
        assertEquals(3, player.get(coal));
    }
}
