package foundustry.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldGenerationSettingsTest {

    @Test
    void defaultSettingsUseNormalModeAndUnitMultipliers() {
        WorldGenerationSettings settings = new WorldGenerationSettings();

        assertEquals(1f, settings.oreFrequency, 1e-6f);
        assertEquals(1f, settings.oreVeinSize, 1e-6f);
        assertEquals(GameMode.NORMAL, settings.gameMode);
    }

    @Test
    void twoArgumentConstructorUsesNormalMode() {
        WorldGenerationSettings settings = new WorldGenerationSettings(2.5f, 0.5f);

        assertEquals(2.5f, settings.oreFrequency, 1e-6f);
        assertEquals(0.5f, settings.oreVeinSize, 1e-6f);
        assertEquals(GameMode.NORMAL, settings.gameMode);
    }

    @Test
    void threeArgumentConstructorStoresCustomMode() {
        WorldGenerationSettings settings = new WorldGenerationSettings(0.25f, 3f, GameMode.MASTER);

        assertEquals(0.25f, settings.oreFrequency, 1e-6f);
        assertEquals(3f, settings.oreVeinSize, 1e-6f);
        assertEquals(GameMode.MASTER, settings.gameMode);
    }

    @Test
    void nullGameModeFallsBackToNormal() {
        WorldGenerationSettings settings = new WorldGenerationSettings(1f, 1f, null);

        assertEquals(GameMode.NORMAL, settings.gameMode);
    }
}
