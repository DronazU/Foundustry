package foundustry.graphics.drawers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import foundustry.core.Vars;
import foundustry.types.Block;
import foundustry.world.Building;
import foundustry.world.TileAction;
import foundustry.world.World;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.production.Drill;

public class DrawBlock extends Drawer {

    private static final Color previousColor = new Color();

    private final TileAction drawFloors = tile -> tile.drawFloor(batch);
    private final TileAction drawOres = tile -> tile.drawOre(batch);
    private final TileAction drawShadows = tile -> tile.drawShadow(batch);

    public void render(World world) {
        if (world == null) return;

        begin();

        try {
            world.forEachTile(drawFloors);
            world.forEachTile(drawOres);
            world.forEachTile(drawShadows);
            world.forEachTile(tile -> tile.drawBlock(batch, world));
            world.forEachTile(tile -> tile.drawConveyorItems(batch, world));
        } finally {
            end();
        }
    }

    public void renderPreview(
            World world,
            Block block,
            int tileX,
            int tileY,
            int rotation,
            boolean flipX,
            boolean withinBuildRange
    ) {
        if (world == null || block == null) return;

        boolean canPlace = withinBuildRange
                && world.canPlaceBlock(block, tileX, tileY);

        TextureRegion region = block.region;
        int visualRotation = rotation;
        boolean visualFlipX = flipX;

        if (block instanceof Conveyor conveyor) {
            Building preview = new Building(block, tileX, tileY, rotation, flipX);

            int cornerInput = conveyor.getCornerInput(preview, world);

            region = conveyor.getRegion(cornerInput);
            visualRotation = conveyor.getVisualRotation(preview, cornerInput);
            visualFlipX = conveyor.getVisualFlipX(preview, cornerInput);
        }

        begin();

        try {
            drawPreview(
                    batch,
                    region,
                    tileX,
                    tileY,
                    visualRotation,
                    visualFlipX,
                    canPlace,
                    block.size
            );
        } finally {
            end();
        }
    }

    public static void drawBlock(
            SpriteBatch batch,
            Block block,
            float x,
            float y,
            int rotation,
            boolean flipX,
            float alpha,
            float size
    ) {
        if (block == null) return;

        drawBlock(
                batch,
                block.getRegion(),
                x,
                y,
                rotation,
                flipX,
                alpha,
                size
        );
    }

    public static void drawBlock(
            SpriteBatch batch,
            TextureRegion region,
            float x,
            float y,
            int rotation,
            boolean flipX,
            float alpha,
            float size
    ) {
        drawBlock(
                batch,
                region,
                x,
                y,
                (float) rotation,
                flipX,
                alpha,
                size
        );
    }

    public static void drawBlock(
            SpriteBatch batch,
            TextureRegion region,
            float x,
            float y,
            float rotation,
            boolean flipX,
            float alpha,
            float size
    ) {
        if (region == null) return;

        previousColor.set(batch.getColor());

        try {
            batch.setColor(
                    previousColor.r,
                    previousColor.g,
                    previousColor.b,
                    previousColor.a * alpha
            );

            batch.draw(
                    region,
                    x,
                    y,
                    size / 2f,
                    size / 2f,
                    size,
                    size,
                    flipX ? -1f : 1f,
                    1f,
                    rotation
            );
        } finally {
            batch.setColor(previousColor);
        }
    }

    private void drawPreview(
            SpriteBatch batch,
            TextureRegion region,
            int x,
            int y,
            int rotation,
            boolean flipX,
            boolean canPlace,
            int blockSize
    ) {
        if (region == null) return;

        previousColor.set(batch.getColor());

        try {
            if (canPlace) {
                batch.setColor(1f, 1f, 1f, 0.5f);
            } else {
                batch.setColor(1f, 0f, 0f, 0.65f);
            }

            float size = Vars.tileSize * blockSize;

            batch.draw(
                    region,
                    x * Vars.tileSize,
                    y * Vars.tileSize,
                    size / 2f,
                    size / 2f,
                    size,
                    size,
                    flipX ? -1f : 1f,
                    1f,
                    rotation
            );
        } finally {
            batch.setColor(previousColor);
        }
    }

    public static void drawDrill(
            SpriteBatch batch,
            Drill drill,
            Building building,
            float x,
            float y,
            float size
    ) {
        drawBlock(
                batch,
                drill.baseRegion,
                x,
                y,
                building.rotation,
                building.flipX,
                1f,
                size
        );

        drawBlock(
                batch,
                drill.rotatorRegion,
                x,
                y,
                building.rotation + drill.getRotatorRotation(building),
                building.flipX,
                1f,
                size
        );

        drawBlock(
                batch,
                drill.topRegion,
                x,
                y,
                building.rotation,
                building.flipX,
                1f,
                size
        );
    }
}