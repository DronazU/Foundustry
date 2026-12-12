package foundustry.core.audio;

import foundustry.core.Vars;

public class Soundtracks {

    public static Soundtrack
    // menu
    menuTheme1,
    // game
    gameTheme1, gameTheme2, gameTheme3, gameTheme4, gameTheme5
            ;

    private Soundtracks() { }

    public static void load() {
        menuTheme1 = new Soundtrack("");
        gameTheme1 = new Soundtrack("");
        gameTheme2 = new Soundtrack("");
        gameTheme3 = new Soundtrack("");
        gameTheme4 = new Soundtrack("");
        gameTheme5 = new Soundtrack("");

        for (Sound sound : Vars.sounds) sound.load();
    }

    public static void updateVolume() {
        for (Soundtrack soundtrack : Vars.soundtracks) soundtrack.updateVolume();
    }

    public static void dispose() {
        for (Soundtrack soundtrack : Vars.soundtracks) soundtrack.dispose();
    }
}