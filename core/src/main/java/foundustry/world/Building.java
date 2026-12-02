package foundustry.world;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.types.item.ItemStack;
import foundustry.types.recipe.Recipe;
import foundustry.world.contentType.block.environment.Ore;
import foundustry.world.contentType.block.production.Drill;
import foundustry.world.contentType.block.production.GenericCrafter;
import foundustry.world.player.inventory.Inventory;

import java.util.LinkedHashMap;
import java.util.Map;

public class Building {
    public final Block block;

    public final int tileX;
    public final int tileY;

    public final int rotation;
    public final boolean flipX;
    public float animationTime;

    public final Inventory inputInventory = new Inventory();
    public final Inventory fuelInventory = new Inventory();
    public final Inventory outputInventory = new Inventory();

    public Item currentFuel;
    public float fuelEnergy;

    public Recipe currentRecipe;
    public float craftProgress;
    public boolean isCrafting;

    public float drillProgress;

    public Building(Block block, int tileX, int tileY, int rotation, boolean flipX) {
        this.block = block;
        this.tileX = tileX;
        this.tileY = tileY;
        this.rotation = rotation;
        this.flipX = flipX;
    }

    public int getSize() {
        return block.size;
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

        if (block instanceof Drill drill) {
            updateDrill(world, drill, delta);
            return;
        }

        if (block instanceof GenericCrafter && currentRecipe == null) {
            animationTime += delta;
            return;
        }

        if (!(block instanceof GenericCrafter)
                || currentRecipe == null
                || currentRecipe.craftTime <= 0f) {
            return;
        }

        delta = updateFuel(delta);

        if (delta <= 0f) return;

        while (delta > 0f) {
            if (!isCrafting) {
                if (!inputInventory.removeAll(currentRecipe.inputs)) {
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
    }

    public TextureRegion getDrawRegion() {
        if (block instanceof GenericCrafter crafter) {
            return crafter.getWorkingRegion(animationTime);
        }
        return block.getRegion();
    }

    public boolean addFuel(Item item, int amount) {
        if (item == null || amount <= 0) return false;
        if (item.flammability <= 0f || item.fuelEnergy <= 0f) return false;

        fuelInventory.add(item, amount);

        return true;
    }

    public int getFuel(Item item) {
        return fuelInventory.get(item);
    }

    public boolean loadFuel(Item item) {
        if (item == null || fuelEnergy > 0f) return false;
        if (item.flammability <= 0f || item.fuelEnergy <= 0f) return false;
        if (!fuelInventory.remove(item, 1)) return false;

        currentFuel = item;
        fuelEnergy = item.fuelEnergy;

        return true;
    }

    private boolean loadFuel() {
        if (currentFuel != null && fuelEnergy > 0f) return true;

        currentFuel = null;
        fuelEnergy = 0f;

        for (Map.Entry<Item, Integer> entry : fuelInventory.getItems().entrySet()) {
            if (loadFuel(entry.getKey())) {
                return true;
            }
        }

        return false;
    }

    private float updateFuel(float delta) {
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

    private void updateDrill(World world, Drill drill, float delta) {
        if (drill.drillSpeed <= 0f) return;

        if (!hasOre(world)) {
            drillProgress = 0f;
            return;
        }

        float productionDelta = updateFuel(delta);

        if (productionDelta <= 0f) return;

        drillProgress += productionDelta * drill.drillSpeed;
        animationTime += productionDelta;

        while (drillProgress >= 1f) {
            if (!mineOre(world)) {
                drillProgress = 0f;
                return;
            }

            drillProgress -= 1f;
        }
    }

    private boolean mineOre(World world) {
        Array<Ore> availableOres = new Array<>();

        for (int x = 0; x < getSize(); x++) {
            for (int y = 0; y < getSize(); y++) {
                Tile tile = world.getTile(tileX + x, tileY + y);

                if (tile == null || tile.ore == null) continue;
                if (tile.ore.isDepleted() || tile.ore.itemDrop == null) continue;

                availableOres.add(tile.ore);
            }
        }

        if (availableOres.size == 0) return false;

        Ore selectedOre = availableOres.random();

        int extracted = selectedOre.extract(1);

        if (extracted <= 0) return false;

        outputInventory.add(selectedOre.itemDrop, extracted);

        return true;
    }

    private boolean hasOre(World world) {
        for (int x = 0; x < getSize(); x++) {
            for (int y = 0; y < getSize(); y++) {
                Tile tile = world.getTile(tileX + x, tileY + y);

                if (tile == null || tile.ore == null) continue;
                if (tile.ore.isDepleted() || tile.ore.itemDrop == null) continue;

                return true;
            }
        }

        return false;
    }
}