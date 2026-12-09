package foundustry.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.graphics.drawers.DrawBlock;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.world.contentRegister.Blocks;
import foundustry.world.contentType.block.environment.Ore;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.logistics.ConveyorItem;
import foundustry.world.contentType.block.production.Drill;

public class Tile {
    public static final int MAX_CONVEYOR_ITEMS = 4;
    private static final float ITEM_GAP = 0.25f;

    private static final Color previousColor = new Color();

    public float x, y;

    public Block floor;
    public Building build;

    public Ore ore;

    public final Array<ConveyorItem> conveyorItems = new Array<>();

    public Tile(float x, float y, Block floor) {
        this.x = x;
        this.y = y;
        this.floor = floor;
    }

    public void drawOre(SpriteBatch batch) {
        if (ore == null || ore.region == null) return;

        float size = Vars.tileSize;
        batch.draw(ore.region, x, y, size, size);
    }

    public boolean isBuildingAnchor() {
        return build != null
                && MathUtils.floor(x / Vars.tileSize) == build.tileX
                && MathUtils.floor(y / Vars.tileSize) == build.tileY;
    }

    public boolean addConveyorItem(Item item) {
        if (build == null || !(build.block instanceof Conveyor) || item == null) {
            return false;
        }

        if (conveyorItems.size >= MAX_CONVEYOR_ITEMS) {
            return false;
        }

        for (ConveyorItem conveyorItem : conveyorItems) {
            if (conveyorItem.position < ITEM_GAP) {
                return false;
            }
        }

        conveyorItems.add(new ConveyorItem(item, 0f));
        return true;
    }

    public void updateConveyor(World world, float delta) {
        if (!isBuildingAnchor() || !(build.block instanceof Conveyor conveyor)) {
            return;
        }

        conveyorItems.sort((a, b) ->
                Float.compare(b.position, a.position));

        int directionX = getOutputDirection(build)[0];
        int directionY = getOutputDirection(build)[1];

        int tileX = MathUtils.floor(x / Vars.tileSize);
        int tileY = MathUtils.floor(y / Vars.tileSize);

        Tile nextTile = world.getTile(
                tileX + directionX,
                tileY + directionY
        );

        Building target = nextTile == null ? null : nextTile.build;

        boolean conveyorTarget = target != null
                && target.block instanceof Conveyor
                && nextTile.isBuildingAnchor()
                && acceptsFrom(target, -directionX, -directionY);

        boolean buildingTarget = target != null
                && !(target.block instanceof Conveyor);

        for (int i = 0; i < conveyorItems.size;) {
            ConveyorItem item = conveyorItems.get(i);

            float maxPosition = i == 0
                    ? 1f
                    : conveyorItems.get(i - 1).position - ITEM_GAP;

            item.position = Math.min(
                    item.position + conveyor.speed * delta * 1.5f,
                    maxPosition
            );

            if (item.position >= 1f) {
                if (conveyorTarget && nextTile.addConveyorItem(item.item)) {
                    conveyorItems.removeIndex(i);
                    continue;
                }

                if (buildingTarget && target.acceptConveyorItem(item.item)) {
                    conveyorItems.removeIndex(i);
                    continue;
                }
            }

            i++;
        }
    }

    private boolean acceptsFrom(Building target, int directionX, int directionY) {
        if (target == null || !(target.block instanceof Conveyor)) return false;

        int[] inputDirection;

        if (target.block == Blocks.cornerConveyor) {
            inputDirection = getDirection(target, 0, 1);
        } else {
            int[] outputDirection = getOutputDirection(target);

            inputDirection = new int[]{
                    -outputDirection[0],
                    -outputDirection[1]
            };
        }

        return inputDirection[0] == directionX
                && inputDirection[1] == directionY;
    }

    private int[] getOutputDirection(Building building) {
        if (building.block == Blocks.cornerConveyor) {
            return getDirection(building, 1, 0);
        }

        return getDirection(building, 1, 0);
    }

    private int[] getDirection(Building building, int localX, int localY) {
        if (building.flipX) {
            localX = -localX;
        }

        float rotation = building.rotation;

        int directionX = MathUtils.round(
                localX * MathUtils.cosDeg(rotation)
                        - localY * MathUtils.sinDeg(rotation)
        );

        int directionY = MathUtils.round(
                localX * MathUtils.sinDeg(rotation)
                        + localY * MathUtils.cosDeg(rotation)
        );

        return new int[]{directionX, directionY};
    }

    public void drawFloor(SpriteBatch batch) {
        float size = Vars.tileSize;

        if (floor != null && floor.region != null) {
            batch.draw(floor.region, x, y, size, size);
        }
    }

    public void drawShadow(SpriteBatch batch) {
        if (!isBuildingAnchor() || !build.block.hasShadow) return;
        if (Vars.Shadow.squareShadow == null) return;

        float size = Vars.tileSize * build.getSize() * 1.25f;
        float offset = (size - Vars.tileSize * build.getSize()) / 2f;

        previousColor.set(batch.getColor());
        batch.setColor(0f, 0f, 0f, 1f);

        batch.draw(
                Vars.Shadow.squareShadow,
                x - offset,
                y - offset,
                size,
                size
        );

        batch.setColor(previousColor);
    }

    public void drawBlock(SpriteBatch batch) {
        if (!isBuildingAnchor()) return;

        float size = Vars.tileSize * build.getSize();

        if (build.block instanceof Drill drill) {
            DrawBlock.drawDrill(
                    batch,
                    drill,
                    build,
                    x,
                    y,
                    size
            );
        } else {
            DrawBlock.drawBlock(
                    batch,
                    build.getDrawRegion(),
                    x,
                    y,
                    build.rotation,
                    build.flipX,
                    1f,
                    size
            );
        }
    }

    public void drawConveyorItems(SpriteBatch batch) {
        if (!isBuildingAnchor() || !(build.block instanceof Conveyor)) return;

        float centerX = x + Vars.tileSize / 2f;
        float centerY = y + Vars.tileSize / 2f;

        float itemSize = Vars.tileSize * 0.85f;

        for (ConveyorItem item : conveyorItems) {
            if (item.item.region == null) continue;

            float offsetX;
            float offsetY;

            if (build.block == Blocks.cornerConveyor) {
                float t = item.position;
                float inverse = 1f - t;

                float x = 0.5f * t * t * t;
                float y = 0.5f * inverse * inverse * inverse;

                offsetX = x;
                offsetY = y;

                if (build.flipX) {
                    offsetX = -offsetX;
                }

                float rotatedX = offsetX * MathUtils.cosDeg(build.rotation)
                        - offsetY * MathUtils.sinDeg(build.rotation);

                float rotatedY = offsetX * MathUtils.sinDeg(build.rotation)
                        + offsetY * MathUtils.cosDeg(build.rotation);

                offsetX = rotatedX;
                offsetY = rotatedY;
            } else {
                float offset = (item.position - 0.5f) * Vars.tileSize;

                offsetX = MathUtils.cosDeg(build.rotation) * offset / Vars.tileSize;
                offsetY = MathUtils.sinDeg(build.rotation) * offset / Vars.tileSize;
            }

            float itemX = centerX + offsetX * Vars.tileSize;
            float itemY = centerY + offsetY * Vars.tileSize;

            batch.draw(
                    item.item.region,
                    itemX - itemSize / 2f,
                    itemY - itemSize / 2f,
                    itemSize,
                    itemSize
            );
        }
    }

    public void updateBuilding(World world, float delta) {
        if (!isBuildingAnchor()) return;
        build.update(world, delta);
    }
}