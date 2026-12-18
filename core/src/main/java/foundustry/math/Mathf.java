package foundustry.math;

public final class Mathf {
    private Mathf() {
    }

    public static float sin(float radians) {
        return (float)Math.sin(radians);
    }

    public static float cos(float radians) {
        return (float)Math.cos(radians);
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
