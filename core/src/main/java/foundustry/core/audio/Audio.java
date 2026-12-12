package foundustry.core.audio;

import foundustry.core.game.Settings;

public class Audio {

    private static Settings settings;

    private Audio() {
    }

    public static void init(Settings settings) {
        Audio.settings = settings;

        Sounds.load();
        Soundtracks.load();

        updateVolumes();
    }

    public static float getSoundVolume() {
        if (settings == null) return 1f;

        return settings.masterVolume * settings.effectsVolume;
    }

    public static float getMusicVolume() {
        if (settings == null) return 1f;

        return settings.masterVolume * settings.musicVolume;
    }

    public static void updateVolumes() {
        Sounds.updateVolume();
        Soundtracks.updateVolume();
    }

    public static void dispose() {
        Sounds.dispose();
        Soundtracks.dispose();

        settings = null;
    }
}