package foundustry.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MathfTest {

    private static final float EPSILON = 1e-6f;

    @Test
    void clampReturnsValueInsideRange() {
        assertEquals(5f, Mathf.clamp(5f, 0f, 10f), EPSILON);
    }

    @Test
    void clampReturnsMinForValuesBelowRange() {
        assertEquals(0f, Mathf.clamp(-5f, 0f, 10f), EPSILON);
    }

    @Test
    void clampReturnsMaxForValuesAboveRange() {
        assertEquals(10f, Mathf.clamp(50f, 0f, 10f), EPSILON);
    }

    @Test
    void clampHandlesBoundaryValues() {
        assertEquals(0f, Mathf.clamp(0f, 0f, 10f), EPSILON);
        assertEquals(10f, Mathf.clamp(10f, 0f, 10f), EPSILON);
    }

    @Test
    void sinMatchesJavaMath() {
        assertEquals(0f, Mathf.sin(0f), EPSILON);
        assertEquals(1f, Mathf.sin((float) (Math.PI / 2)), EPSILON);
        assertEquals(0f, Mathf.sin((float) Math.PI), 1e-5f);
        assertEquals(-1f, Mathf.sin((float) (3 * Math.PI / 2)), EPSILON);
    }

    @Test
    void cosMatchesJavaMath() {
        assertEquals(1f, Mathf.cos(0f), EPSILON);
        assertEquals(0f, Mathf.cos((float) (Math.PI / 2)), EPSILON);
        assertEquals(-1f, Mathf.cos((float) Math.PI), EPSILON);
    }
}
