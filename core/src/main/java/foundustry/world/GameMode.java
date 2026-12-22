package foundustry.world;

import com.badlogic.gdx.graphics.Color;

public enum GameMode {
    NORMAL(
            "Нормальный",
            1f,
            true,
            1f,
            new Color(0.86f, 0.93f, 0.98f, 1f)
    ),
    EASY(
            "Легкий",
            0.75f,
            true,
            1f,
            new Color(0.52f, 0.92f, 0.56f, 1f)
    ),
    EXPERT(
            "Эксперт",
            1.5f,
            false,
            1f,
            new Color(1f, 0.68f, 0.24f, 1f)
    ),
    MASTER(
            "Мастер",
            3f,
            false,
            1.25f,
            new Color(0.96f, 0.30f, 0.34f, 1f)
    );

    public final String displayName;
    public final float enemyHealthMultiplier;
    public final boolean oreSettingsEditable;
    public final float enemySpeedMultiplier;
    public final Color color;

    GameMode(
            String displayName,
            float enemyHealthMultiplier,
            boolean oreSettingsEditable,
            float enemySpeedMultiplier,
            Color color
    ) {
        this.displayName = displayName;
        this.enemyHealthMultiplier = enemyHealthMultiplier;
        this.oreSettingsEditable = oreSettingsEditable;
        this.enemySpeedMultiplier = enemySpeedMultiplier;
        this.color = color;
    }

    public static GameMode fromName(String name) {
        if (name == null) return NORMAL;

        try {
            return GameMode.valueOf(name);
        } catch (IllegalArgumentException e) {
            return NORMAL;
        }
    }
}
