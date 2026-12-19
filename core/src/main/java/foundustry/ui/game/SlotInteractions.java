package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import foundustry.types.item.Item;
import foundustry.world.player.inventory.Inventory;

/**
 * Shared Factorio-style click handling for aggregate storage slots.
 */
public final class SlotInteractions {

    public interface TransferTarget {
        int insertFromPlayer(Inventory playerInventory, Item item, int availableAmount);
    }

    private SlotInteractions() {
    }

    public static boolean isShiftDown() {
        return Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
    }

    public static boolean isCtrlDown() {
        return Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT);
    }

    public static int storageHoverActions(
            CursorStack cursor,
            Item slotItem,
            int slotAmount,
            boolean hasTransferTarget
    ) {
        int actions = 0;

        if (slotItem == null || slotAmount <= 0) {
            if (cursor.hasItems()) {
                actions |= CursorStack.ACTION_LMB
                        | CursorStack.ACTION_RMB
                        | CursorStack.ACTION_Q;
            }
            return actions;
        }

        if (hasTransferTarget) {
            actions |= CursorStack.ACTION_SHIFT_LMB
                    | CursorStack.ACTION_CTRL_LMB
                    | CursorStack.ACTION_CTRL_RMB;
        }

        if (cursor.isEmpty()) {
            actions |= CursorStack.ACTION_LMB | CursorStack.ACTION_RMB;
        } else if (cursor.getItem() == slotItem) {
            actions |= CursorStack.ACTION_LMB | CursorStack.ACTION_RMB;
        } else {
            actions |= CursorStack.ACTION_LMB;
        }

        actions |= CursorStack.ACTION_Q;
        return actions;
    }

    /**
     * Handles Q for a hovered UI slot. Q with a non-empty cursor returns the
     * stack to the player; Q with an empty cursor pipettes the hovered item.
     */
    public static boolean handleQ(
            CursorStack cursor,
            Item hoveredItem,
            Inventory inventory,
            InventoryGrid grid
    ) {
        if (!Gdx.input.isKeyJustPressed(Input.Keys.Q)) return false;
        if (cursor.wasQHandled()) return false;

        if (cursor.hasItems()) {
            cursor.returnAllToInventory();
            cursor.markQHandled();
            if (inventory != null && grid != null) {
                grid.sync(inventory);
            }
            return true;
        }

        if (hoveredItem != null && cursor.pipette(hoveredItem)) {
            cursor.markQHandled();
            if (inventory != null && grid != null) {
                grid.sync(inventory);
            }
            return true;
        }

        return false;
    }

    public static void handleStorageSlot(
            Inventory inventory,
            InventoryGrid grid,
            int slotIndex,
            CursorStack cursor,
            int button,
            boolean shift,
            boolean ctrl,
            TransferTarget target
    ) {
        boolean left = button == Input.Buttons.LEFT;
        boolean right = button == Input.Buttons.RIGHT;

        if (!left && !right) return;

        Item slotItem = grid.get(slotIndex);
        int slotAmount = slotItem == null ? 0 : inventory.get(slotItem);

        if (slotItem == null || slotAmount <= 0) {
            grid.clearSlot(slotIndex);

            if (cursor.isEmpty() || shift || ctrl) {
                return;
            }

            if (left) {
                placeFromCursor(inventory, grid, slotIndex, cursor,
                        cursor.getTransferAmount());
            } else {
                placeFromCursor(inventory, grid, slotIndex, cursor,
                        Math.max(1, (cursor.getAmount() + 1) / 2));
            }
            return;
        }

        if (shift && left) {
            if (target != null) {
                target.insertFromPlayer(inventory, slotItem, slotAmount);
                grid.sync(inventory);
            }
            return;
        }

        if (ctrl && left) {
            if (target != null) {
                target.insertFromPlayer(inventory, slotItem, slotAmount);
                grid.sync(inventory);
            }
            return;
        }

        if (ctrl && right) {
            if (target != null) {
                target.insertFromPlayer(
                        inventory,
                        slotItem,
                        Math.max(1, (slotAmount + 1) / 2)
                );
                grid.sync(inventory);
            }
            return;
        }

        if (cursor.isEmpty()) {
            int pickAmount = left
                    ? slotAmount
                    : Math.max(1, (slotAmount + 1) / 2);
            pickAmount = Math.min(pickAmount, slotAmount);

            if (pickAmount > 0 && inventory.remove(slotItem, pickAmount)) {
                if (inventory.get(slotItem) <= 0) {
                    grid.clearSlot(slotIndex);
                }
                cursor.set(slotItem, pickAmount);
            }
            return;
        }

        if (cursor.getItem() == slotItem) {
            int moveAmount = left
                    ? cursor.getTransferAmount()
                    : Math.max(1, (cursor.getAmount() + 1) / 2);
            moveAmount = Math.min(moveAmount, cursor.getAmount());

            if (moveAmount > 0) {
                inventory.add(slotItem, moveAmount);
                cursor.remove(moveAmount);
            }
            return;
        }

        // Different item type: LMB swaps the cursor stack with the slot stack.
        if (left) {
            Item heldItem = cursor.getItem();
            int heldAmount = cursor.getAmount();

            if (inventory.remove(slotItem, slotAmount)) {
                inventory.add(heldItem, heldAmount);
                grid.assign(slotIndex, heldItem);
                cursor.set(slotItem, slotAmount);
            }
        }
    }

    private static void placeFromCursor(
            Inventory inventory,
            InventoryGrid grid,
            int slotIndex,
            CursorStack cursor,
            int requestedAmount
    ) {
        if (cursor.isEmpty() || requestedAmount <= 0) return;

        Item heldItem = cursor.getItem();
        int moveAmount = Math.min(requestedAmount, cursor.getAmount());

        if (moveAmount <= 0) return;

        inventory.add(heldItem, moveAmount);
        grid.assign(slotIndex, heldItem);
        cursor.remove(moveAmount);
    }
}
