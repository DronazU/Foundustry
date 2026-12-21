package foundustry.ui.game;

import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import foundustry.types.recipe.Recipe;
import foundustry.world.Building;
import foundustry.world.player.inventory.Inventory;

public final class MachineTransfer {

    private MachineTransfer() {
    }

    public static boolean isFuel(Item item) {
        return item != null && item.flammability > 0f && item.fuelEnergy > 0;
    }

    private static boolean hasRoom(Inventory inventory, Item item) {
        return inventory.get(item) < InventoryGrid.maxStack(item);
    }

    public static boolean isRecipeInput(Building building, Item item) {
        if (building == null || item == null) return false;

        Recipe recipe = building.currentRecipe;
        if (recipe == null) return false;

        for (ItemStack stack : recipe.inputs.getItems()) {
            if (stack.item == item) return true;
        }

        return false;
    }

    public static boolean canInsert(Building building, Item item) {
        if (building == null || item == null) return false;

        if (building.block.fuelConsumption > 0f && isFuel(item)) {
            return hasRoom(building.fuelInventory, item);
        }

        return isRecipeInput(building, item)
                && hasRoom(building.inputInventory, item);
    }

    public static int insertFromPlayer(
            Inventory playerInventory,
            Building building,
            Item item,
            int maxAmount
    ) {
        if (playerInventory == null || building == null || item == null) return 0;

        int available = Math.min(maxAmount, playerInventory.get(item));
        int capacity = InventoryGrid.maxStack(item) - targetInventory(building, item).get(item);
        available = Math.min(available, Math.max(0, capacity));
        if (available <= 0) return 0;

        if (building.block.fuelConsumption > 0f && isFuel(item)) {
            building.fuelInventory.add(item, available);
            playerInventory.remove(item, available);
            return available;
        }

        if (isRecipeInput(building, item)) {
            building.inputInventory.add(item, available);
            playerInventory.remove(item, available);
            return available;
        }

        return 0;
    }

    private static Inventory targetInventory(Building building, Item item) {
        if (building.block.fuelConsumption > 0f && isFuel(item)) {
            return building.fuelInventory;
        }
        return building.inputInventory;
    }

    public static int insertCursor(
            CursorStack cursor,
            Building building,
            int maxAmount
    ) {
        if (cursor == null || cursor.isEmpty() || building == null) return 0;

        Item item = cursor.getItem();
        if (!canInsert(building, item)) return 0;

        int available = Math.min(maxAmount, cursor.getAmount());
        Inventory target = targetInventory(building, item);
        int capacity = InventoryGrid.maxStack(item) - target.get(item);
        available = Math.min(available, Math.max(0, capacity));
        if (available <= 0) return 0;

        if (building.block.fuelConsumption > 0f && isFuel(item)) {
            building.fuelInventory.add(item, available);
        } else if (isRecipeInput(building, item)) {
            building.inputInventory.add(item, available);
        } else {
            return 0;
        }

        cursor.remove(available);
        return available;
    }

    public static int extractToPlayer(
            Inventory playerInventory,
            Inventory source,
            Item item,
            int maxAmount
    ) {
        if (playerInventory == null || source == null || item == null) return 0;

        int available = Math.min(maxAmount, source.get(item));
        if (available <= 0) return 0;

        if (source.remove(item, available)) {
            playerInventory.add(item, available);
            return available;
        }

        return 0;
    }
}
