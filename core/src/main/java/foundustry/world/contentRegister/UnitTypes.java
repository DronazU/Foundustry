package foundustry.world.contentRegister;

import foundustry.core.Vars;
import foundustry.log.Log;
import foundustry.types.UnitType;
import foundustry.world.contentType.unit.ConstructionDrone;

public class UnitTypes {
    public static UnitType
            /** player */
            constructionDrone
            ;

    public static void load() {
        constructionDrone = new ConstructionDrone("construction-drone") {{
            speed = 3f * 60f;
            size = 1;
        }};

        for (UnitType unit : Vars.units) {
            unit.load();
        }
        Log.info("UnitTypes loaded.");
    }
}