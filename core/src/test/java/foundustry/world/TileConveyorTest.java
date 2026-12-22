package foundustry.world;

import foundustry.testsupport.ContentTestBase;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.world.contentType.block.logistics.Conveyor;
import foundustry.world.contentType.block.logistics.ConveyorItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TileConveyorTest extends ContentTestBase {

    private Conveyor conveyor;
    private Item item;
    private Tile anchorTile;
    private Building conveyorBuilding;

    @BeforeEach
    void setUp() {
        conveyor = new Conveyor("test-conveyor");
        conveyor.speed = 1f;
        item = newItem("item");
        conveyorBuilding = new Building(conveyor, 0, 0, 0, false);
        anchorTile = new Tile(0f, 0f, null);
        anchorTile.build = conveyorBuilding;
    }

    @Test
    void isBuildingAnchorChecksTilePosition() {
        assertTrue(anchorTile.isBuildingAnchor());

        Tile nonAnchor = new Tile(32f, 0f, null);
        nonAnchor.build = conveyorBuilding;
        assertFalse(nonAnchor.isBuildingAnchor());

        Tile noBuilding = new Tile(0f, 0f, null);
        assertFalse(noBuilding.isBuildingAnchor());
    }

    @Test
    void addConveyorItemRejectsMissingBuildingOrWrongBlock() {
        Item activeItem = item;

        Tile emptyTile = new Tile(0f, 0f, null);
        assertFalse(emptyTile.addConveyorItem(activeItem));
        assertFalse(emptyTile.addConveyorItem(activeItem, 1, 0));

        Block plain = newBlock("plain");
        Tile plainTile = new Tile(0f, 0f, null);
        plainTile.build = new Building(plain, 0, 0, 0, false);
        assertFalse(plainTile.addConveyorItem(activeItem));
        assertFalse(plainTile.addConveyorItem(activeItem, 1, 0));
    }

    @Test
    void addConveyorItemRejectsNullItem() {
        assertFalse(anchorTile.addConveyorItem(null));
        assertFalse(anchorTile.addConveyorItem(null, 1, 0));
    }

    @Test
    void addConveyorItemPlacesAtStartWhenComingFromBehind() {
        // Output direction for rotation 0 is (1, 0); coming from behind is travel (1, 0).
        assertTrue(anchorTile.addConveyorItem(item, 1, 0));

        assertEquals(1, anchorTile.conveyorItems.size);
        assertEquals(0f, anchorTile.conveyorItems.first().position, 1e-6f);
        assertEquals(item, anchorTile.conveyorItems.first().item);
    }

    @Test
    void addConveyorItemPlacesInMiddleWhenComingFromSide() {
        assertTrue(anchorTile.addConveyorItem(item, 0, 1));

        assertEquals(0.5f, anchorTile.conveyorItems.first().position, 1e-6f);
    }

    @Test
    void addConveyorItemRejectsItemsEnteringFromOutputSide() {
        // Travel (-1, 0) is opposite of output, meaning item enters from the output side.
        assertFalse(anchorTile.addConveyorItem(item, -1, 0));
        assertTrue(anchorTile.conveyorItems.isEmpty());
    }

    @Test
    void addConveyorItemRejectsOverlappingPositions() {
        assertTrue(anchorTile.addConveyorItem(item, 1, 0));
        assertFalse(anchorTile.addConveyorItem(item, 1, 0));
        assertEquals(1, anchorTile.conveyorItems.size);

        assertTrue(anchorTile.addConveyorItem(item, 0, 1));
        assertFalse(anchorTile.addConveyorItem(item, 0, 1));
        assertEquals(2, anchorTile.conveyorItems.size);
    }

    @Test
    void addConveyorItemUsesDefaultDirectionOverload() {
        assertTrue(anchorTile.addConveyorItem(item));

        assertEquals(1, anchorTile.conveyorItems.size);
        assertEquals(0f, anchorTile.conveyorItems.first().position, 1e-6f);
    }

    @Test
    void addConveyorItemRespectsMaximumCapacity() {
        anchorTile.conveyorItems.add(new ConveyorItem(item, 0f));
        anchorTile.conveyorItems.add(new ConveyorItem(item, 0.4f));
        anchorTile.conveyorItems.add(new ConveyorItem(item, 0.8f));

        assertFalse(anchorTile.addConveyorItem(item, 1, 0));
        assertEquals(Tile.MAX_CONVEYOR_ITEMS, anchorTile.conveyorItems.size);
    }

    @Test
    void moveConveyorItemsMovesAtConveyorSpeed() {
        anchorTile.conveyorItems.add(new ConveyorItem(item, 0f));

        anchorTile.moveConveyorItems(0.25f);

        assertEquals(0.25f, anchorTile.conveyorItems.first().position, 1e-6f);
    }

    @Test
    void moveConveyorItemsClampsFrontAtOneAndKeepsGap() {
        anchorTile.conveyorItems.add(new ConveyorItem(item, 0.6f));
        anchorTile.conveyorItems.add(new ConveyorItem(item, 0f));

        anchorTile.moveConveyorItems(0.3f);
        // Items are sorted front-first.
        assertEquals(0.9f, anchorTile.conveyorItems.get(0).position, 1e-6f);
        assertEquals(0.3f, anchorTile.conveyorItems.get(1).position, 1e-6f);

        anchorTile.moveConveyorItems(0.5f);
        assertEquals(1f, anchorTile.conveyorItems.get(0).position, 1e-6f);
        assertEquals(0.65f, anchorTile.conveyorItems.get(1).position, 1e-6f);
    }

    @Test
    void moveConveyorItemsIgnoresInvalidDeltaOrItems() {
        anchorTile.moveConveyorItems(1f);
        assertTrue(anchorTile.conveyorItems.isEmpty());

        anchorTile.conveyorItems.add(new ConveyorItem(item, 0.2f));
        anchorTile.moveConveyorItems(0f);
        anchorTile.moveConveyorItems(-1f);

        assertEquals(0.2f, anchorTile.conveyorItems.first().position, 1e-6f);
    }

    @Test
    void moveConveyorItemsDoesNothingForNonAnchorTile() {
        Tile nonAnchor = new Tile(32f, 0f, null);
        nonAnchor.build = conveyorBuilding;
        nonAnchor.conveyorItems.add(new ConveyorItem(item, 0.1f));

        nonAnchor.moveConveyorItems(0.5f);

        assertEquals(0.1f, nonAnchor.conveyorItems.first().position, 1e-6f);
    }

    @Test
    void moveConveyorItemsDoesNothingForNonConveyorBuilding() {
        Block plain = newBlock("plain");
        Tile tile = new Tile(0f, 0f, null);
        tile.build = new Building(plain, 0, 0, 0, false);
        tile.conveyorItems.add(new ConveyorItem(item, 0.1f));

        tile.moveConveyorItems(0.5f);

        assertEquals(0.1f, tile.conveyorItems.first().position, 1e-6f);
    }

    @Test
    void transferConveyorItemsDoesNothingBeforeReachingEnd() {
        anchorTile.conveyorItems.add(new ConveyorItem(item, 0.5f));

        // World is not needed because the item has not reached the end yet.
        anchorTile.transferConveyorItems(null);

        assertEquals(1, anchorTile.conveyorItems.size);
    }
}
