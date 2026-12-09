package foundustry.world;

public class WorldGenerationSettings {
    public float oreFrequency = 1f;
    public float oreVeinSize = 1f;

    public WorldGenerationSettings() {
    }

    public WorldGenerationSettings(float oreFrequency, float oreVeinSize) {
        this.oreFrequency = oreFrequency;
        this.oreVeinSize = oreVeinSize;
    }
}