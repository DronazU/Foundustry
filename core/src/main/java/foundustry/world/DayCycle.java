package foundustry.world;

import com.badlogic.gdx.math.MathUtils;

public class DayCycle {

    public static final float CYCLE_DURATION = 600f;

    private static final float MAX_DARKNESS = 0.75f;

    private static final float DAWN_START = 0.10f;
    private static final float DAY_START = 0.25f;
    private static final float DUSK_START = 0.75f;
    private static final float NIGHT_START = 0.90f;

    private float time = 0.5f;

    public void update(float delta) {
        time += delta / CYCLE_DURATION;

        if (time >= 1f) {
            time %= 1f;
        }
    }

    public float getDarkness() {
        if (time < DAWN_START || time >= NIGHT_START) {
            return MAX_DARKNESS;
        }

        if (time < DAY_START) {
            float progress = (time - DAWN_START)
                    / (DAY_START - DAWN_START);

            return MAX_DARKNESS * (1f - smoothStep(progress));
        }

        if (time < DUSK_START) {
            return 0f;
        }

        float progress = (time - DUSK_START)
                / (NIGHT_START - DUSK_START);

        return MAX_DARKNESS * smoothStep(progress);
    }

    private float smoothStep(float value) {
        value = MathUtils.clamp(value, 0f, 1f);

        return value * value * (3f - 2f * value);
    }
}