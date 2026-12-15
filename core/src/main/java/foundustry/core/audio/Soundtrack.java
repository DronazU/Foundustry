package foundustry.core.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import foundustry.core.Vars;

public class Soundtrack {

    private final String path;
    private final boolean looping;

    private Music music;

    public Soundtrack(String path, boolean looping) {
        this.path = path;
        this.looping = looping;

        Vars.soundtracks.add(this);
    }

    public void load() {
        if (music != null) return;
        if (!Gdx.files.internal(path).exists()) return;

        music = Gdx.audio.newMusic(Gdx.files.internal(path));
        music.setLooping(looping);
        music.setVolume(Audio.getMusicVolume());
    }

    public void play() {
        if (music == null || music.isPlaying()) return;

        music.setVolume(Audio.getMusicVolume());
        music.play();
    }

    public void stop() {
        if (music == null) return;

        music.stop();
    }

    public boolean isPlaying() {
        return music != null && music.isPlaying();
    }

    public void updateVolume() {
        if (music == null) return;

        music.setVolume(Audio.getMusicVolume());
    }

    public void dispose() {
        if (music == null) return;

        music.stop();
        music.dispose();

        music = null;
    }
}