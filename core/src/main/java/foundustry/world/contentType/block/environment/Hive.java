package foundustry.world.contentType.block.environment;

import foundustry.core.Vars;
import foundustry.types.Block;
import foundustry.world.Building;

public class Hive extends Block {
    public static final int MAX_UNITS = 5; /* Maximum live biters per hive */
    public static final float SPAWN_RADIUS = 5f * Vars.tileSize; /* Biter spawn radius in pixels */
    public static final float MIN_SPAWN_INTERVAL = 5f; /* Minimum spawn delay in seconds */
    public static final float MAX_SPAWN_INTERVAL = 9f; /* Maximum spawn delay in seconds */
    public static final float FIRST_SPAWN_DELAY = 1.5f; /* First spawn delay in seconds */

    public static class HiveState {
        public float spawnTimer = FIRST_SPAWN_DELAY; /* Time until next spawn */
    }

    public Hive(String name) {
        super(name);
        solid = true;
    }

    // Returns or creates the per-building spawn timer state.
    public HiveState getState(Building building) {
        if (building.blockData instanceof HiveState) {
            return (HiveState) building.blockData;
        }

        HiveState state = new HiveState();
        building.blockData = state;
        return state;
    }
}
