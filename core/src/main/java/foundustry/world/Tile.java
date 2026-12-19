package foundustry.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import foundustry.core.Vars;
import foundustry.graphics.drawers.DrawBlock;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.world.contentType.block.environment.Ore;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.logistics.ConveyorItem;
import foundustry.world.contentType.block.logistics.Router;
import foundustry.world.contentType.block.production.Drill;

public class Tile {
    public static final int MAX_CONVEYOR_ITEMS = 3;
    private static final float ITEM_GAP = 0.35f;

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

    /**
     * Inserts an item as if it arrived from behind the belt.
     */
    public boolean addConveyorItem(Item item) {
        if (build == null || !(build.block instanceof Conveyor)) {
            return false;
        }

        return addConveyorItem(
                item,
                Conveyor.directionX(build.rotation),
                Conveyor.directionY(build.rotation)
        );
    }

    /**
     * Inserts an item travelling in the given direction.
     *
     * <p>Items entering from behind start at position 0, items entering from a
     * side start halfway along the belt. The output side is never a valid entry
     * side.</p>
     */
    public boolean addConveyorItem(Item item, int travelX, int travelY) {
        if (build == null || !(build.block instanceof Conveyor) || item == null) {
            return false;
        }

        if (conveyorItems.size >= MAX_CONVEYOR_ITEMS) {
            return false;
        }

        int outputX = Conveyor.directionX(build.rotation);
        int outputY = Conveyor.directionY(build.rotation);

        int entryX = -travelX;
        int entryY = -travelY;

        if (entryX == outputX && entryY == outputY) {
            return false;
        }

        float position = entryX == -outputX && entryY == -outputY ? 0f : 0.5f;

        for (ConveyorItem conveyorItem : conveyorItems) {
            if (Math.abs(conveyorItem.position - position) < ITEM_GAP) {
                return false;
            }
        }

        conveyorItems.add(new ConveyorItem(item, position));

        return true;
    }

    /**
     * First conveyor phase: advance items along their own tile without ever
     * moving them backwards or closer than the minimum gap.
     */
    public void moveConveyorItems(float delta) {
        if (!isBuildingAnchor() || !(build.block instanceof Conveyor conveyor)) {
            return;
        }

        if (conveyorItems.size == 0 || delta <= 0f) {
            return;
        }

        conveyorItems.sort((a, b) -> Float.compare(b.position, a.position));

        float move = conveyor.speed * delta;

        for (int i = 0; i < conveyorItems.size; i++) {
            ConveyorItem item = conveyorItems.get(i);

            float limit = i == 0
                    ? 1f
                    : conveyorItems.get(i - 1).position - ITEM_GAP;

            if (limit < item.position) {
                limit = item.position;
            }

            item.position = Math.min(item.position + move, limit);
        }
    }

    /**
     * Second conveyor phase: hand the leading item over only after every belt
     * has moved, which keeps handoffs independent of chunk iteration order.
     */
    public void transferConveyorItems(World world) {
        if (!isBuildingAnchor() || !(build.block instanceof Conveyor)) {
            return;
        }

        if (conveyorItems.size == 0) {
            return;
        }

        ConveyorItem front = conveyorItems.get(0);

        if (front.position < 1f) {
            return;
        }

        int tileX = MathUtils.floor(x / Vars.tileSize);
        int tileY = MathUtils.floor(y / Vars.tileSize);

        int outputX = Conveyor.directionX(build.rotation);
        int outputY = Conveyor.directionY(build.rotation);

        Tile nextTile = world.getTile(tileX + outputX, tileY + outputY);

        if (nextTile == null) {
            return;
        }

        Building target = nextTile.build;

        if (target != null
                && target.block instanceof Conveyor
                && nextTile.isBuildingAnchor()
                && acceptsFrom(target, outputX, outputY)) {
            if (nextTile.addConveyorItem(front.item, outputX, outputY)) {
                conveyorItems.removeIndex(0);
            }

            return;
        }

        if (target != null
                && !(target.block instanceof Conveyor)
                && target.acceptConveyorItem(
                        front.item,
                        outputX,
                        outputY
                )) {
            conveyorItems.removeIndex(0);
        }
    }

    private boolean acceptsFrom(Building target, int travelX, int travelY) {
        if (target == null || !(target.block instanceof Conveyor)) {
            return false;
        }

        int outputX = Conveyor.directionX(target.rotation);
        int outputY = Conveyor.directionY(target.rotation);

        // The item enters through the side opposite its travel direction.
        return -travelX != outputX || -travelY != outputY;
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

    public void drawBlock(SpriteBatch batch, World world) {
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

            return;
        }

        TextureRegion region = build.getDrawRegion();
        int rotation = build.rotation;
        boolean flipX = build.flipX;

        if (build.block instanceof Conveyor conveyor) {
            int cornerInput = conveyor.getCornerInput(build, world);

            region = conveyor.getRegion(cornerInput);
            rotation = conveyor.getVisualRotation(build, cornerInput);
            flipX = conveyor.getVisualFlipX(build, cornerInput);
        }

        DrawBlock.drawBlock(
                batch,
                region,
                x,
                y,
                rotation,
                flipX,
                1f,
                size
        );
    }

    public void drawConveyorItems(SpriteBatch batch, World world) {
        if (!isBuildingAnchor()) {
            return;
        }

        float centerX = x + Vars.tileSize / 2f;
        float centerY = y + Vars.tileSize / 2f;

        if (build.block instanceof Router router) {
            Item buffered = router.getDisplayedItem(build);

            if (buffered != null && buffered.region != null) {
                float size = Vars.tileSize * 0.55f;

                batch.draw(
                        buffered.region,
                        centerX - size / 2f,
                        centerY - size / 2f,
                        size,
                        size
                );
            }

            return;
        }

        if (!(build.block instanceof Conveyor conveyor)) {
            return;
        }

        float itemSize = Vars.tileSize * 0.75f;

        int cornerInput = conveyor.getCornerInput(build, world);
        int visualRotation = conveyor.getVisualRotation(build, cornerInput);
        boolean visualFlipX = conveyor.getVisualFlipX(build, cornerInput);

        float visualCos = MathUtils.cosDeg(visualRotation);
        float visualSin = MathUtils.sinDeg(visualRotation);

        float directionX = MathUtils.cosDeg(build.rotation);
        float directionY = MathUtils.sinDeg(build.rotation);

        for (ConveyorItem item : conveyorItems) {
            if (item.item.region == null) continue;

            float offsetX;
            float offsetY;

            if (cornerInput >= 0) {
                float t = item.position;
                float inverse = 1f - t;

                // Matches the corner sprite: north edge to east edge at
                // visual rotation 0, then mirrored and rotated like the sprite.
                float baseX = 0.5f * t * t * t;
                float baseY = 0.5f * inverse * inverse * inverse;

                if (visualFlipX) {
                    baseX = -baseX;
                }

                offsetX = baseX * visualCos - baseY * visualSin;
                offsetY = baseX * visualSin + baseY * visualCos;
            } else {
                float offset = item.position - 0.5f;

                offsetX = directionX * offset;
                offsetY = directionY * offset;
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
