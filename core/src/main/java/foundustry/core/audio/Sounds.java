package foundustry.core.audio;

import foundustry.core.Vars;

public class Sounds {

    public static Sound
            // game
            loopDrill,
            loopFurnace,
            constructionDroneMove,
            unitExplode,
    // ui
    buttonClick
            ;

    private Sounds() { }

    public static void load() {
        // game region
        loopDrill = new Sound("audio/sounds/loop-drill.ogg");
        loopFurnace = new Sound("audio/sounds/loop-furnace.ogg");
        constructionDroneMove = new Sound("audio/sounds/construction-drone-move.ogg");
        unitExplode = new Sound("audio/sounds/unit-explode1.ogg");
        // game endregion

        // ui region
        buttonClick = new Sound("audio/sounds/gui-click.ogg");
        // ui endregion

        for (Sound sound : Vars.sounds) {
            sound.load();
        }
    }

    public static void updateVolume() {
        for (Sound sound : Vars.sounds) {
            sound.updateVolume();
        }
    }

    public static void dispose() {
        for (Sound sound : Vars.sounds) {
            sound.dispose();
        }
    }
}