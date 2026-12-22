package foundustry.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DayCycleTest {

    private static final float EPSILON = 1e-5f;
    private static final float MAX_DARKNESS = 0.75f;

    @Test
    void startsAtMiddayWithoutDarkness() {
        DayCycle dayCycle = new DayCycle();

        assertEquals(0f, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void darknessIsMaxAtNight() {
        DayCycle dayCycle = new DayCycle();
        // From time 0.5 to 0.95: 0.45 of a full cycle.
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.45f);

        assertEquals(MAX_DARKNESS, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void darknessIsMaxAtStartOfCycle() {
        DayCycle dayCycle = new DayCycle();
        // From time 0.5 to 1.0 -> wraps to 0.0.
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.5f);

        assertEquals(MAX_DARKNESS, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void darknessDecreasesLinearlyInSmoothStepDuringDawn() {
        DayCycle dayCycle = new DayCycle();
        // 0.5 -> 0.1, then +0.075 -> 0.175 (midpoint of dawn transition).
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.6f);
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.075f);

        assertEquals(MAX_DARKNESS * 0.5f, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void dawnFullyBrightAtDayStart() {
        DayCycle dayCycle = new DayCycle();
        // 0.5 -> 0.25 wraps around: total 0.75 cycle.
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.75f);

        assertEquals(0f, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void daysAreBrightBetweenDayAndDusk() {
        DayCycle dayCycle = new DayCycle();
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.1f); // time = 0.6

        assertEquals(0f, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void duskDarkensSmoothly() {
        DayCycle dayCycle = new DayCycle();
        // 0.5 -> 0.825 (midpoint of dusk transition).
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.325f);

        assertEquals(MAX_DARKNESS * 0.5f, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void darknessAtDuskStartIsZero() {
        DayCycle dayCycle = new DayCycle();
        // time = 0.75
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.25f);

        assertEquals(0f, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void updateWrapsAcrossMultipleCycles() {
        DayCycle dayCycle = new DayCycle();
        dayCycle.update(DayCycle.CYCLE_DURATION * 5f + DayCycle.CYCLE_DURATION * 0.1f);

        assertEquals(0f, dayCycle.getDarkness(), EPSILON);
    }

    @Test
    void darknessStaysWithinValidBounds() {
        DayCycle dayCycle = new DayCycle();
        for (int i = 0; i < 600; i++) {
            dayCycle.update(1f);
            float darkness = dayCycle.getDarkness();
            assertTrue(darkness >= 0f && darkness <= MAX_DARKNESS + EPSILON,
                    "unexpected darkness: " + darkness);
        }
    }

    @Test
    void dawnAndDuskTransitionsAreMonotonic() {
        DayCycle dayCycle = new DayCycle();
        // Move to start of dawn (time = 0.1): total delta = 0.6 cycle.
        dayCycle.update(DayCycle.CYCLE_DURATION * 0.6f);

        float previous = dayCycle.getDarkness();
        for (int i = 0; i < 15; i++) {
            dayCycle.update(DayCycle.CYCLE_DURATION * 0.01f);
            float current = dayCycle.getDarkness();
            assertTrue(current <= previous + EPSILON,
                    "dawn should not get darker: " + previous + " -> " + current);
            previous = current;
        }
    }
}
