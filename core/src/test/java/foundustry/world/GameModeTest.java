package foundustry.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameModeTest {

    @Test
    void fromNameParsesKnownNames() {
        assertEquals(GameMode.NORMAL, GameMode.fromName("NORMAL"));
        assertEquals(GameMode.EASY, GameMode.fromName("EASY"));
        assertEquals(GameMode.EXPERT, GameMode.fromName("EXPERT"));
        assertEquals(GameMode.MASTER, GameMode.fromName("MASTER"));
    }

    @Test
    void fromNameFallsBackToNormalForNullOrUnknownValues() {
        assertEquals(GameMode.NORMAL, GameMode.fromName(null));
        assertEquals(GameMode.NORMAL, GameMode.fromName(""));
        assertEquals(GameMode.NORMAL, GameMode.fromName("unknown"));
        assertEquals(GameMode.NORMAL, GameMode.fromName("easy"));
    }

    @Test
    void normalModeValues() {
        assertEquals(1f, GameMode.NORMAL.enemyHealthMultiplier, 1e-6f);
        assertEquals(1f, GameMode.NORMAL.enemySpeedMultiplier, 1e-6f);
        assertTrue(GameMode.NORMAL.oreSettingsEditable);
        assertNotNull(GameMode.NORMAL.displayName);
        assertNotNull(GameMode.NORMAL.color);
    }

    @Test
    void easyModeValues() {
        assertEquals(0.75f, GameMode.EASY.enemyHealthMultiplier, 1e-6f);
        assertEquals(1f, GameMode.EASY.enemySpeedMultiplier, 1e-6f);
        assertTrue(GameMode.EASY.oreSettingsEditable);
    }

    @Test
    void expertModeValues() {
        assertEquals(1.5f, GameMode.EXPERT.enemyHealthMultiplier, 1e-6f);
        assertEquals(1f, GameMode.EXPERT.enemySpeedMultiplier, 1e-6f);
        assertFalse(GameMode.EXPERT.oreSettingsEditable);
    }

    @Test
    void masterModeValues() {
        assertEquals(3f, GameMode.MASTER.enemyHealthMultiplier, 1e-6f);
        assertEquals(1.25f, GameMode.MASTER.enemySpeedMultiplier, 1e-6f);
        assertFalse(GameMode.MASTER.oreSettingsEditable);
    }

    @Test
    void allModesHaveDistinctDisplayNames() {
        long distinct = java.util.Arrays.stream(GameMode.values())
                .map(mode -> mode.displayName)
                .distinct()
                .count();
        assertEquals(GameMode.values().length, distinct);
    }
}
