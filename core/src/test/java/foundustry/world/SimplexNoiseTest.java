package foundustry.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimplexNoiseTest {

    @Test
    void noiseIsDeterministicForSameCoordinates() {
        assertEquals(SimplexNoise.noise(12.34f, -56.78f), SimplexNoise.noise(12.34f, -56.78f), 0f);
        assertEquals(SimplexNoise.noise(0f, 0f), SimplexNoise.noise(0f, 0f), 0f);
    }

    @Test
    void noiseStaysWithinUnitRange() {
        for (int x = -50; x <= 50; x++) {
            for (int y = -50; y <= 50; y++) {
                float value = SimplexNoise.noise(x * 0.37f, y * 0.41f);
                assertTrue(Float.isFinite(value), "value must be finite");
                assertTrue(Math.abs(value) <= 1.0001f, "value out of range: " + value);
            }
        }
    }

    @Test
    void noiseIsContinuousForSmallStep() {
        float a = SimplexNoise.noise(3.25f, -1.75f);
        float b = SimplexNoise.noise(3.2501f, -1.75f);
        assertTrue(Math.abs(a - b) < 0.01f, "expected continuous noise, got " + a + " vs " + b);
    }

    @Test
    void noiseDiffersForDistantCoordinates() {
        float a = SimplexNoise.noise(0.1f, 0.2f);
        float b = SimplexNoise.noise(25.7f, -18.3f);
        assertTrue(a != b, "expected different noise values");
    }

    @Test
    void noiseHandlesNegativeAndNegativeIntegerCoordinates() {
        assertTrue(Float.isFinite(SimplexNoise.noise(-0.001f, -0.001f)));
        assertTrue(Float.isFinite(SimplexNoise.noise(-1000.5f, 2000.25f)));
    }
}
