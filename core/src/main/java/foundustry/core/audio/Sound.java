package foundustry.core.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.LongArray;
import foundustry.core.Vars;

public class Sound {

    private final String path;

    private com.badlogic.gdx.audio.Sound sound;

    private final LongArray loopIds = new LongArray();

    public Sound(String path) {
        this.path = path;
        Vars.sounds.add(this);
    }

    public void load() {
        if (sound != null) return;
        if (!Gdx.files.internal(path).exists()) return;

        sound = Gdx.audio.newSound(Gdx.files.internal(path));
    }

    public long play() {
        if (sound == null) return -1L;

        return sound.play(Audio.getSoundVolume());
    }

    public long loop() {
        if (sound == null) return -1L;

        long id = sound.loop(Audio.getSoundVolume());

        loopIds.add(id);

        return id;
    }

    public void stop(long id) {
        if (sound == null || id < 0L) return;

        sound.stop(id);
        loopIds.removeValue(id);
    }

    public void stop() {
        if (sound == null) return;

        sound.stop();
        loopIds.clear();
    }

    public void updateVolume() {
        if (sound == null) return;

        float volume = Audio.getSoundVolume();

        for (int i = 0; i < loopIds.size; i++) {
            sound.setVolume(loopIds.get(i), volume);
        }
    }

    public void dispose() {
        if (sound == null) return;

        sound.stop();
        sound.dispose();

        sound = null;
        loopIds.clear();
    }
}