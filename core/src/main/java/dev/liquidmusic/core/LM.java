package dev.liquidmusic.core;

import java.nio.file.Path;

/** 核心入口与全局实例。所有平台共用。 */
public final class LM {
    public static Path dir;
    public static MusicController ctl;
    private static String message = "";
    private static long messageAt;

    private LM() {
    }

    public static synchronized void init(Path configDir, Audio.ResourceOpener opener) {
        if (ctl != null) return;
        dir = configDir.resolve("liquid-music");
        try {
            java.nio.file.Files.createDirectories(dir);
        } catch (Exception ignored) {
        }
        ctl = new MusicController(dir, opener);
        ctl.library.scanLocal();
    }

    public static void msg(String s) {
        message = s == null ? "" : s;
        messageAt = System.currentTimeMillis();
    }

    public static String message() {
        return message;
    }

    public static long messageAt() {
        return messageAt;
    }
}
