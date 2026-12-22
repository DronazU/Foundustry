package foundustry.world.contentType.block.logistics;

import foundustry.testsupport.ContentTestBase;
import foundustry.world.Building;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConveyorTest extends ContentTestBase {

    @Test
    void normalizeAngleWrapsToZeroToThreeSixty() {
        assertEquals(0, Conveyor.normalizeAngle(0));
        assertEquals(90, Conveyor.normalizeAngle(90));
        assertEquals(0, Conveyor.normalizeAngle(360));
        assertEquals(90, Conveyor.normalizeAngle(450));
        assertEquals(270, Conveyor.normalizeAngle(-90));
        assertEquals(180, Conveyor.normalizeAngle(-180));
        assertEquals(0, Conveyor.normalizeAngle(-360));
    }

    @Test
    void directionMatchesRotation() {
        assertEquals(1, Conveyor.directionX(0));
        assertEquals(0, Conveyor.directionY(0));

        assertEquals(0, Conveyor.directionX(90));
        assertEquals(1, Conveyor.directionY(90));

        assertEquals(-1, Conveyor.directionX(180));
        assertEquals(0, Conveyor.directionY(180));

        assertEquals(0, Conveyor.directionX(270));
        assertEquals(-1, Conveyor.directionY(270));

        assertEquals(1, Conveyor.directionX(720));
        assertEquals(-1, Conveyor.directionX(-180));
    }

    @Test
    void constructorEnablesRotationAndDefaultCornerIsFalse() {
        Conveyor conveyor = new Conveyor("test-conveyor");

        assertTrue(conveyor.canRotate);
        assertFalse(conveyor.defaultCorner);
        assertEquals(0f, conveyor.speed, 0f);
    }

    @Test
    void visualRotationAndFlipWithoutCornerMatchOutputRotation() {
        Conveyor conveyor = new Conveyor("test-conveyor");
        Building building = new Building(conveyor, 0, 0, 90, false);

        assertEquals(90, conveyor.getVisualRotation(building, -1));
        assertFalse(conveyor.getVisualFlipX(building, -1));
    }

    @Test
    void visualRotationAndFlipForRightTurnCorner() {
        Conveyor conveyor = new Conveyor("test-conveyor");
        Building building = new Building(conveyor, 0, 0, 0, false);
        // Corner input = output + 90 -> straight sprite, no flip.
        int rightTurn = Conveyor.normalizeAngle(90);

        assertEquals(0, conveyor.getVisualRotation(building, rightTurn));
        assertFalse(conveyor.getVisualFlipX(building, rightTurn));
    }

    @Test
    void visualRotationAndFlipForLeftTurnCorner() {
        Conveyor conveyor = new Conveyor("test-conveyor");
        Building building = new Building(conveyor, 0, 0, 0, false);
        // Corner input = output - 90 -> reversed sprite with flip.
        int leftTurn = Conveyor.normalizeAngle(270);

        assertEquals(180, conveyor.getVisualRotation(building, leftTurn));
        assertTrue(conveyor.getVisualFlipX(building, leftTurn));
    }

    @Test
    void visualRotationNormalizesLargeBuildingRotation() {
        Conveyor conveyor = new Conveyor("test-conveyor");
        Building building = new Building(conveyor, 0, 0, 450, false);

        assertEquals(90, conveyor.getVisualRotation(building, -1));
        assertEquals(270, conveyor.getVisualRotation(building, Conveyor.normalizeAngle(90 + 180)));
        assertTrue(conveyor.getVisualFlipX(building, 0));
    }

    @Test
    void getSpeedReturnsConfiguredSpeed() {
        Conveyor conveyor = new Conveyor("test-conveyor");
        conveyor.speed = 2.5f;

        assertEquals(2.5f, conveyor.getSpeed(), 1e-6f);
    }
}
