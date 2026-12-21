package foundustry.world;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import foundustry.core.audio.Sound;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import foundustry.types.recipe.Recipe;
import foundustry.world.contentType.block.logistics.ItemDestroyer;
import foundustry.world.contentType.block.logistics.Router;
import foundustry.world.contentType.block.logistics.Unloader;
import foundustry.world.contentType.block.power.Lantern;
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.contentType.block.production.GenericCrafter;
import foundustry.world.player.Player;
import foundustry.world.player.inventory.Inventory;

import java.util.Map;

public class Building {
    public final Block block;

    public final int tileX;
    public final int tileY;

    public int rotation;
    public boolean flipX;
    public float animationTime;
    public float health; /* Current health of the building */

    public final Inventory inputInventory = new Inventory();
    public final Inventory fuelInventory = new Inventory();
    public final Inventory outputInventory = new Inventory();

    public Item currentFuel;
    public float fuelEnergy;

    public Recipe currentRecipe;
    public float craftProgress;
    public boolean isCrafting;

    public Object blockData;

    private Sound activeLoopSound;
    private long activeLoopSoundId = -1L;

    public Building(Block block, int tileX, int tileY, int rotation, boolean flipX) {
        this.block = block;
        this.tileX = tileX;
        this.tileY = tileY;
        this.rotation = rotation;
        this.flipX = flipX;
        this.health = block.maxHealth;
    }

    public int getSize() {
        return block.size;
    }

    // Returns the maximum health defined by the building block.
    public float getMaxHealth() {
        return block.maxHealth;
    }

    public boolean isDamaged() {
        return health < block.maxHealth;
    }

    public boolean isDestroyed() {
        return health <= 0f;
    }

    // Reduces building health; destruction is handled by the caller after this check.
    public void damage(float amount) {
        if (amount <= 0f || health <= 0f) return;
        health = Math.max(0f, health - amount);
    }

    public void addInput(Item item, int amount) {
        inputInventory.add(item, amount);
    }

    public int getInput(Item item) {
        return inputInventory.get(item);
    }

    public int getOutput(Item item) {
        return outputInventory.get(item);
    }

    public boolean selectRecipe(Recipe recipe) {
        if (!(block instanceof GenericCrafter crafter)) return false;
        if (recipe == null || !crafter.getAvailableRecipes().contains(recipe, true)) return false;

        if (isCrafting && recipe != currentRecipe) return false;
        if (recipe == currentRecipe) return true;

        currentRecipe = recipe;
        craftProgress = 0f;

        return true;
    }


    public void update(World world, float delta) {
        if (delta <= 0f) return;

        if (block instanceof Router router) {
            router.update(this, world, delta);
            return;
        }

        if (block instanceof Lantern lantern) {
            updateFuel(delta);

            if (lantern.isLit(this)) {
                animationTime += delta;
            } else {
                animationTime = 0f;
            }
            return;
        }

        if (block instanceof GenericCrafter) {
            transferOutput(world);
        }

        if (block instanceof Drill drill) {
            drill.update(this, world, delta);
            return;
        }

        if (block instanceof GenericCrafter && currentRecipe == null) {
            animationTime = 0f;
            updateLoopSound(false);
            return;
        }

        if (!(block instanceof GenericCrafter)
                || currentRecipe == null
                || currentRecipe.craftTime <= 0f) {
            updateLoopSound(false);
            return;
        }

        if (!isCrafting && !inputInventory.canRemoveAll(currentRecipe.inputs)) {
            updateLoopSound(false);
            return;
        }

        delta = updateFuel(delta);

        if (delta <= 0f) {
            updateLoopSound(false);
            return;
        }

        updateLoopSound(true);

        while (delta > 0f) {
            if (!isCrafting) {
                if (!Player.CheatMode
                        && !inputInventory.removeAll(currentRecipe.inputs)) {
                    updateLoopSound(false);
                    return;
                }

                isCrafting = true;
            }

            float remaining = currentRecipe.craftTime - craftProgress;
            float elapsed = Math.min(delta, remaining);

            craftProgress += elapsed;
            animationTime += elapsed;
            delta -= elapsed;

            if (craftProgress >= currentRecipe.craftTime) {
                for (ItemStack stack : currentRecipe.outputs.getItems()) {
                    outputInventory.add(stack.item, stack.amount);
                }

                craftProgress = 0f;
                animationTime = 0f;
                isCrafting = false;
            }
        }

        updateLoopSound(isCrafting);
    }

    public TextureRegion getDrawRegion() {
        if (block instanceof GenericCrafter crafter && isCrafting) {
            return crafter.getWorkingRegion(animationTime);
        }

        return block.getRegion();
    }

    public boolean addFuel(Item item, int amount) {
        if (item == null || amount <= 0) return false;
        if (item.flammability <= 0f || item.fuelEnergy <= 0f) return false;

        int capacity = Math.max(
                0,
                Math.max(1, item.stackSize) - fuelInventory.get(item)
        );
        if (capacity <= 0) return false;

        fuelInventory.add(item, Math.min(amount, capacity));

        return true;
    }

    public int getFuel(Item item) {
        return fuelInventory.get(item);
    }

    public boolean loadFuel(Item item) {
        if (item == null || fuelEnergy > 0f) return false;
        if (item.flammability <= 0f || item.fuelEnergy <= 0f) return false;
        if (fuelInventory.get(item) <= 0) return false;
        if (!Player.CheatMode && !fuelInventory.remove(item, 1)) return false;

        currentFuel = item;
        fuelEnergy = item.fuelEnergy;

        return true;
    }

    private boolean loadFuel() {
        if (currentFuel != null && fuelEnergy > 0f) return true;

        currentFuel = null;
        fuelEnergy = 0f;

        Item fuelItem = null;

        for (Item item : fuelInventory.getItems().keySet()) {
            if (item.flammability > 0f && item.fuelEnergy > 0f) {
                fuelItem = item;
                break;
            }
        }

        if (fuelItem == null) return false;

        return loadFuel(fuelItem);
    }

    public float updateFuel(float delta) {
        if (block.fuelConsumption <= 0f) return delta;
        if (delta <= 0f) return 0f;

        float remainingTime = delta;
        float productionTime = 0f;

        while (remainingTime > 0f) {
            if (!loadFuel()) {
                break;
            }

            float fuelTime = fuelEnergy / block.fuelConsumption;

            if (fuelTime <= 0f) {
                fuelEnergy = 0f;
                currentFuel = null;
                continue;
            }

            float elapsed = Math.min(remainingTime, fuelTime);

            fuelEnergy -= elapsed * block.fuelConsumption;
            remainingTime -= elapsed;

            productionTime += elapsed * currentFuel.flammability;

            if (fuelEnergy <= 0.0001f) {
                fuelEnergy = 0f;
                currentFuel = null;
            }
        }
        return productionTime;
    }

    public boolean acceptConveyorItem(Item item, int fromX, int fromY) {
        if (item == null) return false;

        if (block instanceof Router router) {
            return router.acceptItem(this, item, fromX, fromY);
        }

        if (block instanceof ItemDestroyer destroyer) {
            return destroyer.acceptItem(this, item, fromX, fromY);
        }

        return acceptConveyorItem(item);
    }

    public boolean acceptConveyorItem(Item item) {
        if (item == null) return false;

        if (block instanceof GenericCrafter && currentRecipe != null) {
            for (ItemStack stack : currentRecipe.inputs.getItems()) {
                if (stack.item != item) continue;
                if (inputInventory.get(item) >= Math.max(1, item.stackSize)) {
                    return false;
                }

                inputInventory.add(item, 1);
                return true;
            }
        }

        if (block.fuelConsumption > 0f
                && item.flammability > 0f
                && item.fuelEnergy > 0) {
            return addFuel(item, 1);
        }

        return false;
    }

    private void transferOutput(World world) {
        for (int side = 0; side < 4; side++) {
            int expectedRotation = side * 90;
            int directionX = side == 0 ? 1 : side == 2 ? -1 : 0;
            int directionY = side == 1 ? 1 : side == 3 ? -1 : 0;

            for (int i = 0; i < getSize(); i++) {
                Tile outputTile = getOutputTile(world, side, i);

                if (outputTile == null || outputTile.build == null) continue;
                if (!(outputTile.build.block instanceof Unloader)) continue;
                if (outputTile.build.rotation != expectedRotation) continue;

                for (Map.Entry<Item, Integer> entry
                        : outputInventory.getItems().entrySet()) {
                    if (entry.getValue() <= 0) continue;

                    if (!outputTile.addConveyorItem(entry.getKey(), directionX, directionY)) return;

                    outputInventory.remove(entry.getKey(), 1);
                    return;
                }
            }
        }
    }

    private Tile getOutputTile(World world, int side, int index) {
        int tileX = this.tileX;
        int tileY = this.tileY;

        switch (side) {
            case 0 -> {
                tileX += getSize();
                tileY += index;
            }
            case 1 -> {
                tileX += index;
                tileY += getSize();
            }
            case 2 -> {
                tileX--;
                tileY += index;
            }
            case 3 -> {
                tileX += index;
                tileY--;
            }
        }

        return world.getTile(tileX, tileY);
    }

    public void updateLoopSound(boolean active) {
        if (!active || block.loopSound == null) {
            stopLoopSound();
            return;
        }

        if (activeLoopSound != block.loopSound) {
            stopLoopSound();

            activeLoopSound = block.loopSound;
            activeLoopSoundId = activeLoopSound.loop(block.loopSoundVolume);
        } else if (activeLoopSoundId >= 0L) {
            activeLoopSound.setLoopVolume(
                    activeLoopSoundId,
                    block.loopSoundVolume
            );
        }
    }

    public void stopSounds() {
        stopLoopSound();
    }

    private void stopLoopSound() {
        if (activeLoopSound != null && activeLoopSoundId >= 0L) {
            activeLoopSound.stop(activeLoopSoundId);
        }

        activeLoopSound = null;
        activeLoopSoundId = -1L;
    }
}