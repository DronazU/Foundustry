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
    gameTheme1, gameTheme2, gameTheme3, gameTheme4, gameTheme5;

    private static Soundtrack current;

    private static float gameTimer;
    private static boolean gameActive;

    private Soundtracks() { }

    public static void load() {
        menuTheme1 = new Soundtrack("audio/music/menu-theme-1.ogg", true);

        gameTheme1 = new Soundtrack("audio/music/game-theme-1.ogg", false);
        gameTheme2 = new Soundtrack("audio/music/game-theme-2.ogg", false);
        gameTheme3 = new Soundtrack("audio/music/game-theme-3.ogg", false);
        gameTheme4 = new Soundtrack("audio/music/game-theme-4.ogg", false);
        gameTheme5 = new Soundtrack("audio/music/game-theme-5.ogg", false);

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