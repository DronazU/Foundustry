package foundustry.core.audio;

import foundustry.core.Vars;

public class Sounds {

    public static Sound
    // game
    loopDrill,
    loopFurnace,
    // ui
    buttonClick
            ;

    private Sounds() { }

    public static void load() {
        // game region
        loopDrill = new Sound("");
        loopFurnace = new Sound("");
        // game endregion

        // ui region
        buttonClick = new Sound("");
        // ui endregion

        for (Sound sound : Vars.sounds) sound.load();
    }

    public static void updateVolume() {
        for (Sound sound : Vars.sounds) sound.updateVolume();
    }

    public static void dispose() {
        for (Sound sound : Vars.sounds) sound.dispose();
    }
}