package foundustry.world.contentType.block.logistics;

import com.badlogic.gdx.utils.Array;
import foundustry.types.item.Item;
import foundustry.world.Building;
import foundustry.world.Tile;
import foundustry.world.World;

/**
 * Logistics router. Accepts items from any side and distributes them
 * round-robin to adjacent conveyors, routers or machines that can accept
 * the item.
 */
public class Router extends LogisticBlock {

    private static final int[] DIRECTION_X = {1, 0, -1, 0};
    private static final int[] DIRECTION_Y = {0, 1, 0, -1};

    public int itemCapacity = 4;

    public Router(String name) {
        super(name);
    }

    public boolean acceptItem(Building building, Item item, int fromX, int fromY) {
        if (item == null) return false;

        RouterState state = getState(building);

        if (state.items.size >= itemCapacity) {
            return false;
        }

        int sourceSide = sideForDirection(-fromX, -fromY);
        state.items.add(new BufferedItem(item, sourceSide));

        return true;
    }

    public void update(Building building, World world, float delta) {
        if (world == null) return;

        RouterState state = getState(building);

        if (state.items.size == 0) {
            return;
        }

        int attempts = state.items.size;

        while (attempts-- > 0 && state.items.size > 0) {
            BufferedItem buffered = state.items.first();
            int outputSide = tryOutput(building, world, state, buffered);

            if (outputSide < 0) {
                return;
            }

            state.items.removeIndex(0);
            state.nextSide = (outputSide + 1) % 4;
        }
    }

    private int tryOutput(
            Building building,
            World world,
            RouterState state,
            BufferedItem buffered
    ) {
        for (int offset = 0; offset < 4; offset++) {
            int side = (state.nextSide + offset) % 4;

            if (side == buffered.sourceSide) {
                continue;
            }

            int directionX = DIRECTION_X[side];
            int directionY = DIRECTION_Y[side];

            Tile targetTile = world.getTile(
                    building.tileX + directionX,
                    building.tileY + directionY
            );

            if (targetTile == null) continue;

            Building target = targetTile.build;
            if (target == null || target == building) continue;

            if (target.block instanceof Conveyor) {
                if (targetTile.isBuildingAnchor()
                        && targetTile.addConveyorItem(
                                buffered.item,
                                directionX,
                                directionY
                        )) {
                    return side;
                }
                continue;
            }

            if (target.acceptConveyorItem(
                    buffered.item,
                    directionX,
                    directionY
            )) {
                return side;
            }
        }

        return -1;
    }

    public Item getDisplayedItem(Building building) {
        if (!(building.blockData instanceof RouterState state)) {
            return null;
        }

        if (state.items.size == 0) {
            return null;
        }

        return state.items.first().item;
    }

    private RouterState getState(Building building) {
        if (building.blockData instanceof RouterState state) {
            return state;
        }

        RouterState state = new RouterState();
        building.blockData = state;

        return state;
    }

    private static int sideForDirection(int directionX, int directionY) {
        if (directionX > 0) return 0;
        if (directionY > 0) return 1;
        if (directionX < 0) return 2;
        return 3;
    }

    private static final class BufferedItem {
        final Item item;
        final int sourceSide;

        BufferedItem(Item item, int sourceSide) {
            this.item = item;
            this.sourceSide = sourceSide;
        }
    }

    private static final class RouterState {
        final Array<BufferedItem> items = new Array<>();
        int nextSide = 0;
    }
}
