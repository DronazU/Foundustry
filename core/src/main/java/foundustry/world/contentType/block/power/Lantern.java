package foundustry.world.contentType.block.power;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import foundustry.core.Vars;
import foundustry.graphics.Atlas;
import foundustry.types.Block;
import foundustry.types.Category;
import foundustry.world.Building;

/**
 * Always-on glass lantern. It is always lit and illuminates the area around
 * itself, without requiring fuel.
 */
public class Lantern extends Block {

    public float lightRadius = 14f * Vars.tileSize;
    public float lightIntensity = 0.35f;

    public TextureRegion topRegion;

    public Lantern(String name) {
        super(name);
        category = Category.POWER;
        solid = false;
    }

    @Override
    public void load() {
        super.load();
        topRegion = Atlas.find(name + "-top");
    }

    public boolean isLit(Building building) {
        return building != null
                && building.currentFuel != null
                && building.fuelEnergy > 0f;
    }

    public float getLightProgress(Building building) {
        if (!isLit(building) || building.currentFuel.fuelEnergy <= 0f) {
            return 0f;
        }

        return MathUtils.clamp(
                building.fuelEnergy / building.currentFuel.fuelEnergy,
                0f,
                1f
        );
    }
}
