package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.video.VideoPlayer;
import com.badlogic.gdx.video.VideoPlayerCreator;
import foundustry.core.audio.Audio;
import foundustry.log.Log;

import java.io.File;
import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class MenuSimulation {

    private static final String SIMULATIONS_DIR = "simulations";
    private static final float SOUND_LEVEL = 0.6f;

    private final Array<FileHandle> videos = new Array<>();
    private final SpriteBatch batch = new SpriteBatch();

    private VideoPlayer player;
    private int currentVideo = -1;
    private boolean active;
    private boolean finished;
    private float appliedVolume = -1f;
    private float retryTimer;

    public MenuSimulation() {
        discoverVideos();
    }

    private void discoverVideos() {
        Set<String> names = new HashSet<>();
        String prefix = SIMULATIONS_DIR + "/";

        try {
            ClassLoader classLoader = MenuSimulation.class.getClassLoader();
            Enumeration<URL> resources = classLoader.getResources(SIMULATIONS_DIR);

            while (resources.hasMoreElements()) {
                URL url = resources.nextElement();

                if ("file".equals(url.getProtocol())) {
                    collectFromDirectory(new File(url.toURI()), names);
                } else if ("jar".equals(url.getProtocol())) {
                    collectFromJar(url, prefix, names);
                }
            }
        } catch (IOException | URISyntaxException exception) {
            Log.errExc(exception);
        }

        collectFromCodeSource(prefix, names);

        List<String> sortedNames = new ArrayList<>(names);
        sortedNames.sort(String::compareTo);

        for (String name : sortedNames) {
            videos.add(Gdx.files.internal(prefix + name));
        }
    }

    private void collectFromDirectory(File directory, Set<String> names) {
        File[] files = directory.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (!file.isFile()) continue;

            String name = file.getName().toLowerCase(Locale.ROOT);
            if (name.endsWith(".webm")) {
                names.add(file.getName());
            }
        }
    }

    private void collectFromJar(
            URL url,
            String prefix,
            Set<String> names
    ) throws IOException {
        JarURLConnection connection = (JarURLConnection) url.openConnection();
        try (JarFile jar = connection.getJarFile()) {
            collectFromJarFile(jar, prefix, names);
        }
    }

    private void collectFromCodeSource(String prefix, Set<String> names) {
        try {
            URL location = MenuSimulation.class
                    .getProtectionDomain()
                    .getCodeSource()
                    .getLocation();
            if (location == null || !"file".equals(location.getProtocol())) {
                return;
            }

            File source = new File(location.toURI());
            if (!source.isFile()) return;

            String lowerName = source.getName().toLowerCase(Locale.ROOT);
            if (!lowerName.endsWith(".jar")) return;

            try (JarFile jar = new JarFile(source)) {
                collectFromJarFile(jar, prefix, names);
            }
        } catch (IOException | URISyntaxException
                 | SecurityException exception) {
            Log.errExc(exception);
        }
    }

    private void collectFromJarFile(
            JarFile jar,
            String prefix,
            Set<String> names
    ) {
        Enumeration<JarEntry> entries = jar.entries();

        while (entries.hasMoreElements()) {
            JarEntry entry = entries.nextElement();
            if (entry.isDirectory()) continue;

            String entryName = entry.getName();
            if (!entryName.startsWith(prefix)) continue;

            String name = entryName.substring(prefix.length());
            if (name.contains("/")) continue;

            if (name.toLowerCase(Locale.ROOT).endsWith(".webm")) {
                names.add(name);
            }
        }
    }

    public void setActive(boolean active) {
        if (this.active == active) return;

        this.active = active;

        if (active) {
            startNextVideo();
        } else {
            stopPlayback();
        }
    }

    private void startNextVideo() {
        if (videos.size == 0) return;

        disposePlayer();

        int next = pickRandomIndex();
        currentVideo = next;
        finished = false;

        try {
            player = VideoPlayerCreator.createVideoPlayer();
            player.setFilter(
                    Texture.TextureFilter.Linear,
                    Texture.TextureFilter.Linear
            );
            player.setOnCompletionListener(file -> finished = true);
            player.load(videos.get(next));

            player.setLooping(videos.size == 1);
            player.setVolume(targetVolume());
            appliedVolume = targetVolume();
            player.play();
        } catch (Exception exception) {
            Log.errExc(exception);
            retryTimer = 1f;
            disposePlayer();
        }
    }

    private int pickRandomIndex() {
        if (videos.size == 1) return 0;

        int index = MathUtils.random(videos.size - 2);
        if (currentVideo >= 0 && index >= currentVideo) {
            index++;
        }
        return index;
    }

    private float targetVolume() {
        return Audio.getMusicVolume() * SOUND_LEVEL;
    }

    private void updateVolume() {
        if (player == null) return;

        float volume = targetVolume();
        if (Math.abs(volume - appliedVolume) < 0.0001f) return;

        appliedVolume = volume;
        player.setVolume(volume);
    }

    public void update() {
        if (!active || videos.size == 0) return;

        if (finished) {
            startNextVideo();
        }

        if (player == null) {
            retryTimer -= Gdx.graphics.getDeltaTime();
            if (retryTimer <= 0f) {
                startNextVideo();
            }
            return;
        }

        updateVolume();

        try {
            player.update();
        } catch (Exception exception) {
            Log.errExc(exception);
            retryTimer = 1f;
            disposePlayer();
            return;
        }

        if (finished) {
            startNextVideo();
        }
    }

    public void render() {
        if (!active || player == null) return;

        Texture texture = player.getTexture();
        if (texture == null) return;

        int videoWidth = player.getVideoWidth();
        int videoHeight = player.getVideoHeight();

        if (videoWidth <= 0 || videoHeight <= 0) {
            videoWidth = texture.getWidth();
            videoHeight = texture.getHeight();
        }

        if (videoWidth <= 0 || videoHeight <= 0) return;

        float screenWidth = Gdx.graphics.getWidth();
        float screenHeight = Gdx.graphics.getHeight();

        float scale = Math.max(
                screenWidth / videoWidth,
                screenHeight / videoHeight
        );
        float drawWidth = videoWidth * scale;
        float drawHeight = videoHeight * scale;
        float x = (screenWidth - drawWidth) / 2f;
        float y = (screenHeight - drawHeight) / 2f;

        batch.getProjectionMatrix().setToOrtho2D(
                0f,
                0f,
                screenWidth,
                screenHeight
        );

        batch.begin();
        batch.draw(
                texture,
                x,
                y,
                drawWidth,
                drawHeight,
                0,
                0,
                videoWidth,
                videoHeight,
                false,
                false
        );
        batch.end();
    }

    private void disposePlayer() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception exception) {
                Log.errExc(exception);
            }
            player.dispose();
            player = null;
        }

        finished = false;
        appliedVolume = -1f;
    }

    private void stopPlayback() {
        disposePlayer();
        currentVideo = -1;
        retryTimer = 0f;
    }

    public void dispose() {
        active = false;
        stopPlayback();
        batch.dispose();
    }
}
