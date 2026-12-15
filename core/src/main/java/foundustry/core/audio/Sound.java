package foundustry.core.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.FloatArray;
import com.badlogic.gdx.utils.LongArray;
import foundustry.core.Vars;

public class Sound {

    private final String path;

    private com.badlogic.gdx.audio.Sound sound;

    private final LongArray loopIds = new LongArray();
    private final FloatArray loopVolumes = new FloatArray();

    public Sound(String path) {
        this.path = path;
        Vars.sounds.add(this);
    }

    public void load() {
        if (sound != null || path == null || path.isBlank()) return;
        if (!Gdx.files.internal(path).exists()) return;

        sound = Gdx.audio.newSound(Gdx.files.internal(path));
    }

    public long play() {
        return play(1f);
    }

    public long play(float volume) {
        if (sound == null) return -1L;

        return sound.play(getVolume(volume));
    }

    public long loop() {
        return loop(1f);
    }

    public long loop(float volume) {
        if (sound == null) return -1L;

        float localVolume = MathUtils.clamp(volume, 0f, 1f);
        long id = sound.loop(getVolume(localVolume));

        if (id >= 0L) {
            loopIds.add(id);
            loopVolumes.add(localVolume);
        }

        return id;
    }

    public void setLoopVolume(long id, float volume) {
        if (sound == null || id < 0L) return;

        for (int i = 0; i < loopIds.size; i++) {
            if (loopIds.get(i) != id) continue;

            float localVolume = MathUtils.clamp(volume, 0f, 1f);

            loopVolumes.set(i, localVolume);
            sound.setVolume(id, getVolume(localVolume));

            return;
        }
    }

    public void stop(long id) {
        if (id < 0L) return;

        if (sound != null) {
            sound.stop(id);
        }

        for (int i = 0; i < loopIds.size; i++) {
            if (loopIds.get(i) != id) continue;

            loopIds.removeIndex(i);
            loopVolumes.removeIndex(i);

            return;
        }
    }

    public void stop() {
        if (sound != null) {
            sound.stop();
        }

        loopIds.clear();
        loopVolumes.clear();
    }

    public void updateVolume() {
        if (sound == null) return;

        for (int i = 0; i < loopIds.size; i++) {
            sound.setVolume(
                    loopIds.get(i),
                    getVolume(loopVolumes.get(i))
            );
        }
    }

    private float getVolume(float volume) {
        return MathUtils.clamp(
                Audio.getSoundVolume() * volume,
                0f,
                1f
        );
    }

    public void dispose() {
        if (sound == null) return;

        stop();
        sound.dispose();

        sound = null;
    }
}