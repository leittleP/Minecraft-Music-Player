package dev.liquidmusic.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** 曲库：游戏内置音乐 + 本地音乐文件夹。 */
public final class Library {
    private final Path musicDir;
    private final List<Track> builtin = new ArrayList<>();
    private final List<Track> local = new ArrayList<>();
    private Supplier<List<Track>> builtinSupplier;
    private boolean builtinLoaded;
    private long lastBuiltinAttempt;

    public Library(Path baseDir) {
        this.musicDir = baseDir.resolve("music");
        try {
            Files.createDirectories(musicDir);
        } catch (IOException ignored) {
        }
    }

    public Path musicDir() {
        return musicDir;
    }

    /**
     * 延迟加载内置曲库：客户端初始化时资源包尚未就绪，因此等到真正访问曲库时再读取。
     */
    public void setBuiltinSupplier(Supplier<List<Track>> supplier) {
        this.builtinSupplier = supplier;
        this.builtinLoaded = false;
        this.lastBuiltinAttempt = 0L;
    }

    /** 强制重新读取内置曲库（用于 /music reload）。 */
    public void refreshBuiltin() {
        this.builtinLoaded = false;
        this.lastBuiltinAttempt = 0L;
        ensureBuiltin();
    }

    private void ensureBuiltin() {
        Supplier<List<Track>> s = builtinSupplier;
        if (s == null || builtinLoaded) return;
        synchronized (builtin) {
            if (builtinLoaded) return;
            long now = System.currentTimeMillis();
            if (now - lastBuiltinAttempt < 2000L) return;
            lastBuiltinAttempt = now;
            try {
                List<Track> tracks = s.get();
                if (tracks != null && !tracks.isEmpty()) {
                    builtin.clear();
                    builtin.addAll(tracks);
                    builtinLoaded = true;
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public List<Track> builtin() {
        ensureBuiltin();
        synchronized (builtin) {
            return new ArrayList<>(builtin);
        }
    }

    public int scanLocal() {
        List<Track> found = new ArrayList<>();
        try (Stream<Path> s = Files.walk(musicDir, 6)) {
            s.filter(Files::isRegularFile).forEach(p -> {
                String name = p.getFileName().toString();
                String lower = name.toLowerCase(Locale.ROOT);
                if (!(lower.endsWith(".ogg") || lower.endsWith(".wav") || lower.endsWith(".mp3"))) return;
                String title = name.substring(0, name.lastIndexOf('.'));
                Path parent = p.getParent();
                String artist = parent != null && !parent.equals(musicDir) ? parent.getFileName().toString() : "";
                found.add(new Track(Track.Type.LOCAL, title, artist, p.toAbsolutePath().toString()));
            });
        } catch (IOException ignored) {
        }
        found.sort(Comparator.comparing((Track t) -> t.title.toLowerCase(Locale.ROOT)));
        synchronized (local) {
            local.clear();
            local.addAll(found);
        }
        return found.size();
    }

    public List<Track> all() {
        List<Track> out = new ArrayList<>();
        out.addAll(builtin());
        synchronized (local) {
            out.addAll(local);
        }
        return out;
    }

    public List<Track> search(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Track> all = all();
        if (q.isEmpty()) return all;
        List<Track> out = new ArrayList<>();
        for (Track t : all) {
            if (t.title.toLowerCase(Locale.ROOT).contains(q)
                    || t.artist.toLowerCase(Locale.ROOT).contains(q)
                    || t.source.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(t);
            }
        }
        return out;
    }

    public Track byIndex(int i) {
        List<Track> all = all();
        return i >= 0 && i < all.size() ? all.get(i) : null;
    }
}
