package foundustry.world.contentType.block.production;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import foundustry.graphics.Atlas;
import foundustry.types.Block;
import foundustry.types.Category;
import foundustry.types.item.Item;
import foundustry.world.Building;
import foundustry.world.Tile;
import foundustry.world.World;
import foundustry.world.contentType.block.environment.Ore;
import foundustry.world.contentType.block.logistics.Unloader;

import java.util.Map;

public class Drill extends Block {

    public float drillSpeed = 1f;

    public TextureRegion baseRegion;
    public TextureRegion rotatorRegion;
    public TextureRegion topRegion;

    public Drill(String name) {
        super(name);
        category = Category.PRODUCTION;
        canRotate = true;
    }

    @Override
    public void load() {
        super.load();

        baseRegion = Atlas.find(name + "-base");
        rotatorRegion = Atlas.find(name + "-rotator");
        topRegion = Atlas.find(name + "-top");
    }

    public void update(Building building, World world, float delta) {
        transferOutput(building, world);

        if (drillSpeed <= 0f) {
            building.updateLoopSound(false);
            return;
        }

        DrillState state = getState(building);

        if (!hasOre(building, world)) {
            state.drillProgress = 0f;
            building.updateLoopSound(false);
            return;
        }

        float productionDelta = building.updateFuel(delta);

        if (productionDelta <= 0f) {
            building.updateLoopSound(false);
            return;
        }

        building.updateLoopSound(true);

        float productionSpeed = productionDelta * drillSpeed;

        state.drillProgress += productionSpeed;
        state.rotatorRotation += productionSpeed * 360f;

        if (state.rotatorRotation >= 360f) {
            state.rotatorRotation %= 360f;
        }

        while (state.drillProgress >= 1f) {
            if (!mineOre(building, world)) {
                state.drillProgress = 0f;
                building.updateLoopSound(false);
                return;
            }

            state.drillProgress -= 1f;
        }
    }

    private boolean hasOre(Building building, World world) {
        for (int x = 0; x < building.getSize(); x++) {
            for (int y = 0; y < building.getSize(); y++) {
                Tile tile = world.getTile(building.tileX + x, building.tileY + y);

                if (tile == null || tile.ore == null) continue;
                if (tile.ore.isDepleted() || tile.ore.itemDrop == null) continue;

                return true;
            }
        }

        return false;
    }

    private boolean mineOre(Building building, World world) {
        Array<Ore> availableOres = new Array<>();

        for (int x = 0; x < building.getSize(); x++) {
            for (int y = 0; y < building.getSize(); y++) {
                Tile tile = world.getTile(building.tileX + x, building.tileY + y);

                if (tile == null || tile.ore == null) continue;
                if (tile.ore.isDepleted() || tile.ore.itemDrop == null) continue;

                availableOres.add(tile.ore);
            }
        }

        if (availableOres.size == 0) return false;

        Ore selectedOre = availableOres.random();

        int extracted = selectedOre.extract(1);

        if (extracted <= 0) return false;

        building.outputInventory.add(selectedOre.itemDrop, extracted);

        return true;
    }

    private void transferOutput(Building building, World world) {
        for (int side = 0; side < 4; side++) {
            int expectedRotation = side * 90;
            int directionX = side == 0 ? 1 : side == 2 ? -1 : 0;
            int directionY = side == 1 ? 1 : side == 3 ? -1 : 0;

            for (int i = 0; i < building.getSize(); i++) {
                Tile outputTile = getOutputTile(building, world, side, i);

                if (outputTile == null || outputTile.build == null) continue;
                if (!(outputTile.build.block instanceof Unloader)) continue;
                if (outputTile.build.rotation != expectedRotation) continue;

                for (Map.Entry<Item, Integer> entry
                        : building.outputInventory.getItems().entrySet()) {
                    if (entry.getValue() <= 0) continue;

                    if (!outputTile.addConveyorItem(entry.getKey(), directionX, directionY)) return;

                    building.outputInventory.remove(entry.getKey(), 1);
                    return;
                }
            }
        }
    }

    private Tile getOutputTile(Building building, World world, int side, int index) {
        int size = building.getSize();

        int tileX = building.tileX;
        int tileY = building.tileY;

        switch (side) {
            case 0 -> {
                tileX += size;
                tileY += index;
            }
            case 1 -> {
                tileX += index;
                tileY += size;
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

    private DrillState getState(Building building) {
        if (building.blockData instanceof DrillState) {
            return (DrillState) building.blockData;
        }

        DrillState state = new DrillState();
        building.blockData = state;

        return state;
    }

    public float getRotatorRotation(Building building) {
        if (!(building.blockData instanceof DrillState state)) {
            return 0f;
        }

        return state.rotatorRotation;
    }

    public static class DrillState {
        public float drillProgress;
        public float rotatorRotation;
    }
}