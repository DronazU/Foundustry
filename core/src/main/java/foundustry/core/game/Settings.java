
package foundustry.core.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.math.MathUtils;

public class Settings {

    private static final String PREFERENCES_NAME = "Foundustry.settings";

    public enum Action {
        MOVE_UP(Input.Keys.W),
        MOVE_DOWN(Input.Keys.S),
        MOVE_LEFT(Input.Keys.A),
        MOVE_RIGHT(Input.Keys.D),
        ROTATE_BLOCK(Input.Keys.R),
        FLIP_BLOCK(Input.Keys.F),
        MINE_ORE(Input.Keys.C),
        SHOOT(Input.Keys.SPACE),
        TOGGLE_CURSOR(Input.Keys.F1),
        ZOOM_IN(Input.Keys.EQUALS),
        ZOOM_OUT(Input.Keys.MINUS),
        OPEN_INVENTORY(Input.Keys.E),
        SAVE_GAME(Input.Keys.F5),
        HOTBAR_1(Input.Keys.NUM_1),
        HOTBAR_2(Input.Keys.NUM_2),
        HOTBAR_3(Input.Keys.NUM_3),
        HOTBAR_4(Input.Keys.NUM_4),
        HOTBAR_5(Input.Keys.NUM_5),
        HOTBAR_6(Input.Keys.NUM_6),
        HOTBAR_7(Input.Keys.NUM_7),
        HOTBAR_8(Input.Keys.NUM_8),
        HOTBAR_9(Input.Keys.NUM_9),
        HOTBAR_10(Input.Keys.NUM_0);

        public final int defaultKey;

        Action(int defaultKey) {
            this.defaultKey = defaultKey;
        }
    }

    private final Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);

    private final int[] keys = new int[Action.values().length];

    public float masterVolume = 1f;
    public float musicVolume = 1f;
    public float effectsVolume = 1f;

    public Settings() {
        load();
    }

    public int getKey(Action action) {
        return keys[action.ordinal()];
    }

    public void setKey(Action action, int key) {
        keys[action.ordinal()] = key;
    }

    public String getKeyName(Action action) {
        return Input.Keys.toString(getKey(action));
    }

    public boolean isKeyUsed(int key, Action except) {
        for (Action action : Action.values()) {
            if (action != except && getKey(action) == key) return true;
        }
        return false;
    }

    public void load() {
        for (Action action : Action.values()) {
            keys[action.ordinal()] = preferences.getInteger(
                    "key." + action.name(),
                    action.defaultKey
            );
        }

        masterVolume = preferences.getFloat("masterVolume", 1f);
        musicVolume = preferences.getFloat("musicVolume", 1f);
        effectsVolume = preferences.getFloat("effectsVolume", 1f);

        clampVolumes();
    }

    public void save() {
        for (Action action : Action.values()) {
            preferences.putInteger(
                    "key." + action.name(),
                    getKey(action)
            );
        }

        preferences.putFloat("masterVolume", masterVolume);
        preferences.putFloat("musicVolume", musicVolume);
        preferences.putFloat("effectsVolume", effectsVolume);

        preferences.flush();
    }

    private void clampVolumes() {
        masterVolume = MathUtils.clamp(masterVolume, 0f, 1f);
        musicVolume = MathUtils.clamp(musicVolume, 0f, 1f);
        effectsVolume = MathUtils.clamp(effectsVolume, 0f, 1f);
    }

    public void resetDefaults() {
        for (Action action : Action.values()) {
            keys[action.ordinal()] = action.defaultKey;
        }

        masterVolume = 1f;
        musicVolume = 1f;
        effectsVolume = 1f;

        save();
    }
}