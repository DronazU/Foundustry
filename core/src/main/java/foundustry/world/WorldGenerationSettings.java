package foundustry.world;

public class WorldGenerationSettings {
    public float oreFrequency = 1f;
    public float oreVeinSize = 1f;
    public GameMode gameMode = GameMode.NORMAL;

    public WorldGenerationSettings() {
    }

    public WorldGenerationSettings(float oreFrequency, float oreVeinSize) {
        this(oreFrequency, oreVeinSize, GameMode.NORMAL);
    }

    public WorldGenerationSettings(
            float oreFrequency,
            float oreVeinSize,
            GameMode gameMode
    ) {
        this.oreFrequency = oreFrequency;
        this.oreVeinSize = oreVeinSize;
        this.gameMode = gameMode == null ? GameMode.NORMAL : gameMode;
    }
}
