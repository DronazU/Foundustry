package foundustry.core.audio;

import com.badlogic.gdx.math.MathUtils;
import foundustry.core.Vars;

public class Soundtracks {

    private static final float MIN_GAME_DELAY = 5f * 60f;
    private static final float MAX_GAME_DELAY = 10f * 60f;

    public static Soundtrack
    // menu
    menuTheme1,
    // game
    gameTheme1, gameTheme2, gameTheme3, gameTheme4, gameTheme5, gameTheme6, gameTheme7, gameTheme8, gameTheme9, gameTheme10,
    gameTheme11, gameTheme12, gameTheme13, gameTheme14, gameTheme15, gameTheme16, gameTheme17, gameTheme18, gameTheme19, gameTheme20,
    gameTheme21, gameTheme22;
            ;

    private static Soundtrack current;

    private static float gameTimer;
    private static boolean gameActive;

    private Soundtracks() { }

    public static void load() {
        // menu
        menuTheme1 = new Soundtrack("audio/soundtracks/menuTheme1.ogg", true);

        // ambient
        gameTheme1 = new Soundtrack("audio/soundtracks/ambient/after-the-crash.ogg", false);
        gameTheme2 = new Soundtrack("audio/soundtracks/ambient/anomaly.ogg", false);
        gameTheme3 = new Soundtrack("audio/soundtracks/ambient/are-we-alone.ogg", false);
        gameTheme4 = new Soundtrack("audio/soundtracks/ambient/automation.ogg", false);
        gameTheme5 = new Soundtrack("audio/soundtracks/ambient/beyond-factory-outskirts.ogg", false);
        gameTheme6 = new Soundtrack("audio/soundtracks/ambient/conseqs-discrepancy.ogg", false);
        gameTheme7 = new Soundtrack("audio/soundtracks/ambient/efficiency-program.ogg", false);
        gameTheme8 = new Soundtrack("audio/soundtracks/ambient/expansion.ogg", false);
        gameTheme9 = new Soundtrack("audio/soundtracks/ambient/first-light.ogg", false);
        gameTheme10 = new Soundtrack("audio/soundtracks/ambient/gathering-horizon.ogg", false);
        gameTheme11 = new Soundtrack("audio/soundtracks/ambient/main-menu.ogg", false);
        gameTheme12 = new Soundtrack("audio/soundtracks/ambient/pollution.ogg", false);
        gameTheme13 = new Soundtrack("audio/soundtracks/ambient/research-and-minerals.ogg", false);
        gameTheme14 = new Soundtrack("audio/soundtracks/ambient/resource-deficiency.ogg", false);
        gameTheme15 = new Soundtrack("audio/soundtracks/ambient/sentient.ogg", false);
        gameTheme16 = new Soundtrack("audio/soundtracks/ambient/solar-intervention.ogg", false);
        gameTheme17 = new Soundtrack("audio/soundtracks/ambient/swell-pad.ogg", false);
        gameTheme18 = new Soundtrack("audio/soundtracks/ambient/the-oil-industry.ogg", false);
        gameTheme19 = new Soundtrack("audio/soundtracks/ambient/the-right-tools.ogg", false);
        gameTheme20 = new Soundtrack("audio/soundtracks/ambient/the-search-for-iron.ogg", false);
        gameTheme21 = new Soundtrack("audio/soundtracks/ambient/transmit.ogg", false);
        gameTheme22 = new Soundtrack("audio/soundtracks/ambient/turbine-dynamics.ogg", false);

        for (Soundtrack soundtrack : Vars.soundtracks) {
            soundtrack.load();
        }
    }

    public static void playMenu() {
        if (current == menuTheme1 && menuTheme1.isPlaying()) return;

        stopAll();

        current = menuTheme1;
        current.play();
    }

    public static void updateGame(float delta) {
        if (!gameActive) {
            stopAll();

            gameActive = true;
            gameTimer = MathUtils.random(MIN_GAME_DELAY, MAX_GAME_DELAY);
            return;
        }

        if (current != null) {
            if (current.isPlaying()) return;

            current = null;
            gameTimer = MathUtils.random(MIN_GAME_DELAY, MAX_GAME_DELAY);
            return;
        }

        gameTimer -= delta;

        if (gameTimer > 0f) return;

        int track = MathUtils.random(4);

        switch (track) {
            case 0 -> current = gameTheme1;
            case 1 -> current = gameTheme2;
            case 2 -> current = gameTheme3;
            case 3 -> current = gameTheme4;
            case 4 -> current = gameTheme5;
        }

        current.play();
    }

    public static void stopAll() {
        for (Soundtrack soundtrack : Vars.soundtracks) {
            soundtrack.stop();
        }

        current = null;
        gameActive = false;
        gameTimer = 0f;
    }

    public static void updateVolume() {
        for (Soundtrack soundtrack : Vars.soundtracks) {
            soundtrack.updateVolume();
        }
    }

    public static void dispose() {
        stopAll();

        for (Soundtrack soundtrack : Vars.soundtracks) {
            soundtrack.dispose();
        }
    }
}