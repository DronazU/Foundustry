package foundustry.world.contentType.block.production;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import foundustry.graphics.Atlas;
import foundustry.types.Block;
import foundustry.types.Category;
import foundustry.world.Building;
import foundustry.world.Tile;
import foundustry.world.World;
import foundustry.world.contentType.block.environment.Ore;

public class Drill extends Block {

    public float drillSpeed = 1f;

    public TextureRegion baseRegion;
    public TextureRegion rotatorRegion;
    public TextureRegion topRegion;

    public Drill(String name) {
        super(name);
        category = Category.PRODUCTION;
    }

    @Override
    public void load() {
        super.load();

        region = Atlas.find(name + "-icon");
        baseRegion = Atlas.find(name + "-base");
        rotatorRegion = Atlas.find(name + "-rotator");
        topRegion = Atlas.find(name + "-top");
    }

    public void update(Building building, World world, float delta) {
        if (drillSpeed <= 0f) return;

        DrillState state = getState(building);

        if (!hasOre(building, world)) {
            state.drillProgress = 0f;
            return;
        }

        float productionDelta = building.updateFuel(delta);

        if (productionDelta <= 0f) return;

        float productionSpeed = productionDelta * drillSpeed;

        state.drillProgress += productionSpeed;
        state.rotatorRotation += productionSpeed * 360f;

        if (state.rotatorRotation >= 360f) {
            state.rotatorRotation %= 360f;
        }

        while (state.drillProgress >= 1f) {
            if (!mineOre(building, world)) {
                state.drillProgress = 0f;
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