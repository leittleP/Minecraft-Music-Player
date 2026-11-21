package dev.liquidmusic.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** 播放队列、循环/随机、音量与设置持久化。 */
public final class MusicController {
    public static final int LOOP_OFF = 0;
    public static final int LOOP_ALL = 1;
    public static final int LOOP_ONE = 2;

    public final Library library;
    public final Audio.Engine engine;
    public final PlaylistStore playlists;
    public final List<Track> queue = new ArrayList<>();
    public int index = -1;
    public boolean shuffle;
    public int loop = LOOP_ALL;
    public boolean hud = true;

    private final Path settingsFile;
    private final Random random = new Random();
    public Runnable onQueueChanged = () -> {
    };

    public MusicController(Path baseDir, Audio.ResourceOpener opener) {
        this.library = new Library(baseDir);
        this.engine = new Audio.Engine(baseDir.resolve("cache"), opener);
        this.playlists = new PlaylistStore(baseDir);
        this.settingsFile = baseDir.resolve("settings.json");
        this.engine.setOnEnd(this::onEnded);
        loadSettings();
    }

    public Track current() {
        return engine.current();
    }

    public Audio.Engine.State state() {
        return engine.state();
    }

    private void onEnded() {
        if (loop == LOOP_ONE && index >= 0 && index < queue.size()) {
            engine.play(queue.get(index), 0);
        } else {
            next(true);
        }
    }

    public void playAt(int i) {
        if (i < 0 || i >= queue.size()) return;
        index = i;
        Track t = queue.get(i);
        engine.play(t, 0);
        onQueueChanged.run();
    }

    public void playTrack(Track t) {
        if (t == null) return;
        int at = indexOf(t);
        if (at < 0) {
            queue.clear();
            queue.add(t);
            at = 0;
        }
        playAt(at);
    }

    public void playContext(List<Track> tracks, int start) {
        if (tracks == null || tracks.isEmpty()) return;
        queue.clear();
        queue.addAll(tracks);
        int i = Math.max(0, Math.min(start, queue.size() - 1));
        playAt(i);
    }

    public void enqueue(Track t) {
        if (t == null) return;
        if (!queue.contains(t)) queue.add(t);
        onQueueChanged.run();
    }

    public int indexOf(Track t) {
        for (int i = 0; i < queue.size(); i++) if (queue.get(i).equals(t)) return i;
        return -1;
    }

    public void toggle() {
        engine.toggle();
    }

    public void stop() {
        engine.stop();
        index = -1;
    }

    public void next(boolean auto) {
        if (queue.isEmpty()) return;
        int n = queue.size();
        if (auto && loop == LOOP_ONE) {
            playAt(index);
            return;
        }
        int ni;
        if (shuffle && n > 1) {
            do {
                ni = random.nextInt(n);
            } while (ni == index);
        } else {
            ni = index + 1;
        }
        if (ni >= n) {
            if (loop == LOOP_OFF) {
                if (auto) {
                    engine.stop();
                    index = n - 1;
                    return;
                }
                ni = 0;
            } else {
                ni = 0;
            }
        }
        playAt(ni);
    }

    public void prev() {
        if (queue.isEmpty()) return;
        int ni = index - 1;
        if (ni < 0) ni = queue.size() - 1;
        playAt(ni);
    }

    public void seek(long ms) {
        Track t = current();
        if (t == null) return;
        engine.play(t, Math.max(0, ms));
    }

    public float volume() {
        return engine.volume();
    }

    public void setVolume(float v) {
        engine.setVolume(v);
    }

    public String loopName() {
        switch (loop) {
            case LOOP_ONE:
                return "单曲";
            case LOOP_OFF:
                return "关";
            default:
                return "全曲";
        }
    }

    public void cycleLoop() {
        loop = (loop + 1) % 3;
        saveSettings();
    }

    public void toggleShuffle() {
        shuffle = !shuffle;
        saveSettings();
    }

    public void toggleHud() {
        hud = !hud;
        saveSettings();
    }

    public List<Track> search(String q) {
        return library.search(q);
    }

    public void loadSettings() {
        try {
            if (!Files.isRegularFile(settingsFile)) return;
            String text = new String(Files.readAllBytes(settingsFile), StandardCharsets.UTF_8);
            Map<String, Object> m = Json.obj(Json.parse(text));
            engine.setVolume((float) Json.num(m, "volume", 0.8));
            loop = (int) Json.num(m, "loop", LOOP_ALL);
            shuffle = Json.bool(m, "shuffle", false);
            hud = Json.bool(m, "hud", true);
        } catch (Throwable ignored) {
        }
    }

    public void saveSettings() {
        try {
            Files.createDirectories(settingsFile.getParent());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("volume", (double) engine.volume());
            m.put("loop", loop);
            m.put("shuffle", shuffle);
            m.put("hud", hud);
            Files.write(settingsFile, Json.write(m).getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }
}
