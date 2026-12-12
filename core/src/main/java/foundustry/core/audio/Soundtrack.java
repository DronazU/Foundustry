package foundustry.core.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import foundustry.core.Vars;

public class Soundtrack {

    private final String path;
    private final boolean looping = false;

    private Music music;

    public Soundtrack(String path) {
        this.path = path;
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
        if (music == null || !music.isPlaying()) return;

        music.stop();
    }

    public void setLooping(boolean looping) {
        if (music == null) return;

        music.setLooping(looping);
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