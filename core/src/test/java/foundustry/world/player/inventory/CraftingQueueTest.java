package foundustry.world.player.inventory;

import foundustry.core.audio.Sound;
import foundustry.core.audio.Sounds;
import foundustry.testsupport.ContentTestBase;
import foundustry.types.item.Item;
import foundustry.world.player.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftingQueueTest extends ContentTestBase {

    private Sound previousCraftingSound;

    @BeforeEach
    void stubCraftingSound() {
        previousCraftingSound = Sounds.craftingFinished;
        Sounds.craftingFinished = new Sound("test/crafting-finished.ogg");
        Player.CheatMode = false;
    }

    @AfterEach
    void restoreCraftingSound() {
        Sounds.craftingFinished = previousCraftingSound;
        Player.CheatMode = false;
    }

    private static Item recipeItem(String name, Item input, int inputAmount, float craftTime) {
        Item item = newItem(name);
        item.craftTime = craftTime;
        item.craftAmount = 2;
        item.requirements.with(input, inputAmount);
        return item;
    }

    @Test
    void addRejectsInvalidArgumentsAndInvalidItems() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 1f);
        Inventory inventory = new Inventory();
        inventory.add(input, 10);
        CraftingQueue queue = new CraftingQueue();

        assertFalse(queue.add(null, 1, inventory));
        assertFalse(queue.add(output, 1, null));
        assertFalse(queue.add(output, 0, inventory));
        assertFalse(queue.add(output, -1, inventory));
        assertTrue(queue.isEmpty());

        output.inventoryCraftable = false;
        assertFalse(queue.add(output, 1, inventory));
        output.inventoryCraftable = true;

        output.craftTime = 0f;
        assertFalse(queue.add(output, 1, inventory));
        output.craftTime = -1f;
        assertFalse(queue.add(output, 1, inventory));
        output.craftTime = 1f;

        Item noRequirements = newItem("no-requirements");
        noRequirements.craftTime = 1f;
        assertFalse(queue.add(noRequirements, 1, inventory));
        assertEquals(10, inventory.get(input));
    }

    @Test
    void addFailsWhenResourcesAreInsufficient() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 2, 1f);
        Inventory inventory = new Inventory();
        inventory.add(input, 3);
        CraftingQueue queue = new CraftingQueue();

        assertFalse(queue.add(output, 2, inventory));

        assertTrue(queue.isEmpty());
        assertEquals(3, inventory.get(input));
    }

    @Test
    void addConsumesRequirementsAndEnqueuesEntry() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 2, 4f);
        Inventory inventory = new Inventory();
        inventory.add(input, 10);
        CraftingQueue queue = new CraftingQueue();

        assertTrue(queue.add(output, 2, inventory));

        assertEquals(6, inventory.get(input));
        assertEquals(1, queue.getEntries().size);
        assertEquals(output, queue.getEntries().first().item);
        assertEquals(2, queue.getEntries().first().amount);
        assertEquals(4f, queue.getRemainingTime(), 1e-6f);
    }

    @Test
    void addMergesEntriesForSameItem() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 2f);
        Inventory inventory = new Inventory();
        inventory.add(input, 5);
        CraftingQueue queue = new CraftingQueue();

        assertTrue(queue.add(output, 1, inventory));
        assertTrue(queue.add(output, 2, inventory));

        assertEquals(1, queue.getEntries().size);
        assertEquals(3, queue.getEntries().first().amount);
        assertEquals(2, inventory.get(input));
        assertEquals(2f, queue.getRemainingTime(), 1e-6f);
    }

    @Test
    void addSupportsMultipleDifferentItemsInOrder() {
        Item inputA = newItem("input-a");
        Item inputB = newItem("input-b");
        Item outputA = recipeItem("output-a", inputA, 1, 1f);
        Item outputB = recipeItem("output-b", inputB, 1, 2f);
        Inventory inventory = new Inventory();
        inventory.add(inputA, 2);
        inventory.add(inputB, 2);
        CraftingQueue queue = new CraftingQueue();

        assertTrue(queue.add(outputA, 1, inventory));
        assertTrue(queue.add(outputB, 1, inventory));

        assertEquals(2, queue.getEntries().size);
        assertEquals(outputA, queue.getEntries().get(0).item);
        assertEquals(outputB, queue.getEntries().get(1).item);
    }

    @Test
    void cheatModeBypassesResourceChecksAndConsumption() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 5, 1f);
        Inventory inventory = new Inventory();
        CraftingQueue queue = new CraftingQueue();
        Player.CheatMode = true;
        try {
            assertTrue(queue.add(output, 2, inventory));
        } finally {
            Player.CheatMode = false;
        }

        assertEquals(0, inventory.get(input));
        assertEquals(2, queue.getEntries().first().amount);
    }

    @Test
    void updateIgnoresInvalidState() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 1f);
        Inventory inventory = new Inventory();
        CraftingQueue queue = new CraftingQueue();

        queue.update(1f, inventory);
        assertTrue(queue.isEmpty());

        inventory.add(input, 1);
        queue.add(output, 1, inventory);

        queue.update(0f, inventory);
        queue.update(-1f, inventory);
        queue.update(1f, null);

        assertEquals(1, queue.getEntries().first().amount);
        assertEquals(1f, queue.getRemainingTime(), 1e-6f);
    }

    @Test
    void updateProgressesWithoutFinishing() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 2f);
        output.craftAmount = 3;
        Inventory inventory = new Inventory();
        inventory.add(input, 1);
        CraftingQueue queue = new CraftingQueue();
        queue.add(output, 1, inventory);

        queue.update(0.75f, inventory);

        assertEquals(1, queue.getEntries().first().amount);
        assertEquals(1.25f, queue.getRemainingTime(), 1e-6f);
        assertEquals(0, inventory.get(output));
    }

    @Test
    void updateCompletesCraftAndAddsOutput() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 2f);
        output.craftAmount = 3;
        Inventory inventory = new Inventory();
        inventory.add(input, 1);
        CraftingQueue queue = new CraftingQueue();
        queue.add(output, 1, inventory);

        queue.update(2f, inventory);

        assertTrue(queue.isEmpty());
        assertEquals(0f, queue.getRemainingTime(), 1e-6f);
        assertEquals(3, inventory.get(output));
    }

    @Test
    void updateCraftsMultipleUnitsWithinOneLargeDelta() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 2f);
        output.craftAmount = 2;
        Inventory inventory = new Inventory();
        inventory.add(input, 5);
        CraftingQueue queue = new CraftingQueue();
        queue.add(output, 3, inventory);

        queue.update(4f, inventory);

        assertEquals(1, queue.getEntries().size);
        assertEquals(1, queue.getEntries().first().amount);
        assertEquals(4, inventory.get(output));
        assertEquals(2f, queue.getRemainingTime(), 1e-6f);
    }

    @Test
    void updateMovesToNextEntryAfterCompletingFirst() {
        Item inputA = newItem("input-a");
        Item inputB = newItem("input-b");
        Item outputA = recipeItem("output-a", inputA, 1, 1f);
        outputA.craftAmount = 1;
        Item outputB = recipeItem("output-b", inputB, 1, 2f);
        outputB.craftAmount = 1;
        Inventory inventory = new Inventory();
        inventory.add(inputA, 1);
        inventory.add(inputB, 1);
        CraftingQueue queue = new CraftingQueue();
        queue.add(outputA, 1, inventory);
        queue.add(outputB, 1, inventory);

        queue.update(1.5f, inventory);

        assertEquals(1, queue.getEntries().size);
        assertEquals(outputB, queue.getEntries().first().item);
        assertEquals(1, inventory.get(outputA));
        assertEquals(0, inventory.get(outputB));
        assertEquals(1.5f, queue.getRemainingTime(), 1e-6f);
    }

    @Test
    void updateFinishesAllEntriesAndResetsTime() {
        Item inputA = newItem("input-a");
        Item inputB = newItem("input-b");
        Item outputA = recipeItem("output-a", inputA, 1, 1f);
        outputA.craftAmount = 1;
        Item outputB = recipeItem("output-b", inputB, 1, 2f);
        outputB.craftAmount = 1;
        Inventory inventory = new Inventory();
        inventory.add(inputA, 1);
        inventory.add(inputB, 1);
        CraftingQueue queue = new CraftingQueue();
        queue.add(outputA, 1, inventory);
        queue.add(outputB, 1, inventory);

        queue.update(10f, inventory);

        assertTrue(queue.isEmpty());
        assertEquals(0f, queue.getRemainingTime(), 1e-6f);
        assertEquals(1, inventory.get(outputA));
        assertEquals(1, inventory.get(outputB));
    }

    @Test
    void restoreEntryAddsEntryWithoutConsumingResources() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 1f);
        CraftingQueue queue = new CraftingQueue();

        queue.restoreEntry(null, 1);
        queue.restoreEntry(output, 0);
        queue.restoreEntry(output, -1);
        assertTrue(queue.isEmpty());

        queue.restoreEntry(output, 2);

        assertEquals(1, queue.getEntries().size);
        assertEquals(2, queue.getEntries().first().amount);
    }

    @Test
    void setRemainingTimeClampsToNonNegative() {
        CraftingQueue queue = new CraftingQueue();

        queue.setRemainingTime(3.5f);
        assertEquals(3.5f, queue.getRemainingTime(), 1e-6f);

        queue.setRemainingTime(-2f);
        assertEquals(0f, queue.getRemainingTime(), 1e-6f);
    }

    @Test
    void clearRemovesEntriesAndResetsRemainingTime() {
        Item input = newItem("input");
        Item output = recipeItem("output", input, 1, 5f);
        Inventory inventory = new Inventory();
        inventory.add(input, 1);
        CraftingQueue queue = new CraftingQueue();
        queue.add(output, 1, inventory);

        queue.clear();

        assertTrue(queue.isEmpty());
        assertEquals(0f, queue.getRemainingTime(), 1e-6f);
    }
}
