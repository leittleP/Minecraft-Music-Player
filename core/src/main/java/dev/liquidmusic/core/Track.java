package dev.liquidmusic.core;

import java.util.LinkedHashMap;
import java.util.Map;

/** 一首可播放的曲目。 */
public final class Track {
    public enum Type {BUILTIN, LOCAL, URL}

    public final Type type;
    public final String title;
    public final String artist;
    /** BUILTIN: classpath 资源路径; LOCAL: 绝对路径; URL: 网络地址。 */
    public final String source;

    public Track(Type type, String title, String artist, String source) {
        this.type = type;
        this.title = title == null || title.isEmpty() ? "未命名" : title;
        this.artist = artist == null ? "" : artist;
        this.source = source;
    }

    public String id() {
        return type.name() + ":" + source;
    }

    public String display() {
        return artist.isEmpty() ? title : title + " - " + artist;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type.name());
        m.put("title", title);
        m.put("artist", artist);
        m.put("source", source);
        return m;
    }

    public static Track fromMap(Map<String, Object> m) {
        String ts = Json.str(m, "type", "LOCAL");
        Type t;
        try {
            t = Type.valueOf(ts);
        } catch (IllegalArgumentException e) {
            t = Type.LOCAL;
        }
        return new Track(t, Json.str(m, "title", "未命名"), Json.str(m, "artist", ""), Json.str(m, "source", ""));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Track && ((Track) o).id().equals(id());
    }

    @Override
    public int hashCode() {
        return id().hashCode();
    }
}
