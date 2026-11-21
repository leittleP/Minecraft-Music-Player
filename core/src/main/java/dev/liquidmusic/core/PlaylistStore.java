package dev.liquidmusic.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 命名播放列表，持久化到 config/liquid-music/playlists.json。 */
public final class PlaylistStore {
    private final Path file;
    private final Map<String, List<Track>> playlists = new LinkedHashMap<>();

    public PlaylistStore(Path baseDir) {
        this.file = baseDir.resolve("playlists.json");
        load();
    }

    public List<String> names() {
        return new ArrayList<>(playlists.keySet());
    }

    public boolean exists(String name) {
        return playlists.containsKey(name);
    }

    public List<Track> get(String name) {
        List<Track> l = playlists.get(name);
        return l == null ? new ArrayList<>() : new ArrayList<>(l);
    }

    public boolean create(String name) {
        if (name == null || name.isEmpty() || playlists.containsKey(name)) return false;
        playlists.put(name, new ArrayList<>());
        save();
        return true;
    }

    public boolean delete(String name) {
        if (playlists.remove(name) != null) {
            save();
            return true;
        }
        return false;
    }

    public boolean add(String name, Track t) {
        List<Track> l = playlists.get(name);
        if (l == null || t == null) return false;
        if (!l.contains(t)) {
            l.add(t);
            save();
        }
        return true;
    }

    public boolean remove(String name, int index) {
        List<Track> l = playlists.get(name);
        if (l == null || index < 0 || index >= l.size()) return false;
        l.remove(index);
        save();
        return true;
    }

    private void load() {
        try {
            if (!Files.isRegularFile(file)) return;
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Map<String, Object> root = Json.obj(Json.parse(text));
            Map<String, Object> list = Json.obj(root.get("playlists"));
            for (Map.Entry<String, Object> e : list.entrySet()) {
                List<Track> tracks = new ArrayList<>();
                for (Object o : Json.list(e.getValue())) {
                    tracks.add(Track.fromMap(Json.obj(o)));
                }
                playlists.put(e.getKey(), tracks);
            }
        } catch (Throwable ignored) {
        }
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Map<String, Object> root = new LinkedHashMap<>();
            Map<String, Object> list = new LinkedHashMap<>();
            for (Map.Entry<String, List<Track>> e : playlists.entrySet()) {
                List<Object> arr = new ArrayList<>();
                for (Track t : e.getValue()) arr.add(t.toMap());
                list.put(e.getKey(), arr);
            }
            root.put("playlists", list);
            Files.write(file, Json.write(root).getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
        }
    }
}
