package foundustry.core.audio;

import com.badlogic.gdx.math.MathUtils;
import foundustry.core.Vars;

public class Sounds {

    public static Sound
            loopDrill,
            loopFurnace,
            constructionDroneMove,
            unitExplode,
            build,
            buildBreak,
            craftingFinished,
            gunshot1, gunshot2, gunshot3, /* Player gunshot sounds */
            biterWalk1, biterWalk2, /* Biter movement sounds */
            biterAttack1, biterAttack2, biterAttack3, /* Biter attack sounds */
            buttonClick /* UI click sound */
            ;

    private Sounds() { }

    public static void load() {
        // game region
        loopDrill = new Sound("audio/sounds/loop-drill.ogg");
        loopFurnace = new Sound("audio/sounds/loop-furnace.ogg");
        constructionDroneMove = new Sound("audio/sounds/construction-drone-move.ogg");
        unitExplode = new Sound("audio/sounds/unit-explode1.ogg");
        build = new Sound("audio/sounds/build.ogg");
        buildBreak = new Sound("audio/sounds/build-break.ogg");
        craftingFinished = new Sound("audio/sounds/crafting-finished.ogg");
        gunshot1 = new Sound("audio/sounds/gunshot-1.ogg");
        gunshot2 = new Sound("audio/sounds/gunshot-2.ogg");
        gunshot3 = new Sound("audio/sounds/gunshot-3.ogg");
        biterWalk1 = new Sound("audio/sounds/biter-walk1.ogg");
        biterWalk2 = new Sound("audio/sounds/biter-walk2.ogg");
        biterAttack1 = new Sound("audio/sounds/biter-attack1.ogg");
        biterAttack2 = new Sound("audio/sounds/biter-attack2.ogg");
        biterAttack3 = new Sound("audio/sounds/biter-attack-3.ogg");
        // game endregion

        // ui region
        buttonClick = new Sound("audio/sounds/gui-click.ogg");
        // ui endregion

        for (Sound sound : Vars.sounds) {
            sound.load();
        }
    }

    // Plays a random gunshot sound for player shots.
    public static void playGunshot() {
        switch (MathUtils.random(2)) {
            case 0:
                gunshot1.play(0.7f);
                break;
            case 1:
                gunshot2.play(0.7f);
                break;
            default:
                gunshot3.play(0.7f);
                break;
        }
    }

    // Plays a random biter footstep sound.
    public static void playBiterWalk() {
        if (MathUtils.randomBoolean()) {
            biterWalk1.play(0.45f);
        } else {
            biterWalk2.play(0.45f);
        }
    }

    // Plays a random biter attack sound.
    public static void playBiterAttack() {
        switch (MathUtils.random(2)) {
            case 0:
                biterAttack1.play(0.65f);
                break;
            case 1:
                biterAttack2.play(0.65f);
                break;
            default:
                biterAttack3.play(0.65f);
                break;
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