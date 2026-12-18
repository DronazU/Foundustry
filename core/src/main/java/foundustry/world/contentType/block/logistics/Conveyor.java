package foundustry.world.contentType.block.logistics;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import foundustry.graphics.Atlas;
import foundustry.world.Building;
import foundustry.world.Tile;
import foundustry.world.World;

public class Conveyor extends LogisticBlock {

    private static final int[] DIRECTION_X = {1, 0, -1, 0};
    private static final int[] DIRECTION_Y = {0, 1, 0, -1};

    private Animation<TextureRegion> animation;
    private Animation<TextureRegion> cornerAnimation;
    private float animationTime;

    /** Belt surface speed in tiles per second. */
    public float speed;

    /**
     * Legacy corner conveyors fall back to a corner sprite when no neighbour
     * feeds them, so old saves keep their original appearance.
     */
    public boolean defaultCorner = false;

    public Conveyor(String name) {
        super(name);
        canRotate = true;
    }

    @Override
    public void load() {
        super.load();

        if (speed <= 0f) {
            throw new IllegalStateException("Conveyor speed must be greater than zero: " + name);
        }

        animation = loadAnimation(defaultCorner ? "conveyor" : name);

        if (usesCornerSprites()) {
            cornerAnimation = loadAnimation("conveyor_corner");
        }

        if (region == null && animation != null) {
            region = animation.getKeyFrame(0f);
        }
    }

    protected boolean usesCornerSprites() {
        return true;
    }

    private Animation<TextureRegion> loadAnimation(String regionName) {
        Array<TextureAtlas.AtlasRegion> frames = Atlas.findRegions(regionName);

        frames.sort((a, b) -> Integer.compare(a.index, b.index));

        if (frames.size == 0) {
            return null;
        }

        // One animation cycle scrolls the belt by exactly one tile. Items
        // travel one tile per (1 / speed) seconds, so cycle time is locked to
        // the same speed and the belt can never slip against the items.
        return new Animation<>(
                1f / (speed * frames.size),
                frames,
                Animation.PlayMode.LOOP
        );
    }

    @Override
    public void update(float delta) {
        animationTime += delta;
    }

    @Override
    public TextureRegion getRegion() {
        return region;
    }

    public TextureRegion getRegion(int cornerInput) {
        Animation<TextureRegion> active = cornerInput >= 0 && cornerAnimation != null
                ? cornerAnimation
                : animation;

        if (active == null) {
            return region;
        }

        return active.getKeyFrame(animationTime);
    }

    /**
     * Returns the side items enter from, or -1 when the belt is drawn straight.
     * Only one perpendicular input produces a corner; opposite input or several
     * side inputs use the straight sprite (T/cross fallback).
     */
    public int getCornerInput(Building building, World world) {
        if (!usesCornerSprites()) {
            return -1;
        }

        int output = normalizeAngle(building.rotation);
        int opposite = normalizeAngle(output + 180);

        int sideInput = -1;
        int sideInputCount = 0;
        boolean anyInput = false;

        for (int i = 0; i < 4; i++) {
            int side = i * 90;

            if (side == output || !feedsInto(building, world, side)) {
                continue;
            }

            anyInput = true;

            if (side == opposite) {
                return -1;
            }

            sideInputCount++;

            if (sideInput < 0) {
                sideInput = side;
            }
        }

        if (sideInputCount == 1) {
            return sideInput;
        }

        if (sideInputCount == 0 && defaultCorner && !anyInput) {
            return normalizeAngle(output + 90);
        }

        return -1;
    }

    public int getVisualRotation(Building building, int cornerInput) {
        int output = normalizeAngle(building.rotation);

        if (cornerInput < 0) {
            return output;
        }

        if (cornerInput == normalizeAngle(output + 90)) {
            return output;
        }

        return normalizeAngle(output + 180);
    }

    public boolean getVisualFlipX(Building building, int cornerInput) {
        if (cornerInput < 0) {
            return false;
        }

        int output = normalizeAngle(building.rotation);

        return cornerInput != normalizeAngle(output + 90);
    }

    private boolean feedsInto(Building building, World world, int side) {
        Tile neighbor = world.getTile(
                building.tileX + directionX(side),
                building.tileY + directionY(side)
        );

        if (neighbor == null || neighbor.build == null || !neighbor.isBuildingAnchor()) {
            return false;
        }

        if (!(neighbor.build.block instanceof Conveyor)) {
            return false;
        }

        int towardUs = normalizeAngle(side + 180);

        return normalizeAngle(neighbor.build.rotation) == towardUs;
    }

    public static int normalizeAngle(int angle) {
        int normalized = angle % 360;

        return normalized < 0 ? normalized + 360 : normalized;
    }

    public static int directionX(int angle) {
        return DIRECTION_X[normalizeAngle(angle) / 90];
    }

    public static int directionY(int angle) {
        return DIRECTION_Y[normalizeAngle(angle) / 90];
    }

    public float getSpeed() {
        return speed;
    }
}
