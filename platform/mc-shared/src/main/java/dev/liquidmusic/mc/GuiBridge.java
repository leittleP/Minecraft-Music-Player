package dev.liquidmusic.mc;

import dev.liquidmusic.core.Json;
import dev.liquidmusic.core.LM;
import dev.liquidmusic.core.Track;
import net.minecraft.client.Minecraft;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/** 各版本共用的桥接层：聊天输出、资源读取、原版曲库识别。 */
public final class GuiBridge {
    public static Consumer<String> chatSink = s -> {
    };
    public static boolean hudSupported = true;

    private GuiBridge() {
    }

    public static void chat(String message) {
        LM.msg(message);
        try {
            chatSink.accept(message);
        } catch (Throwable ignored) {
        }
    }

    /**
     * 读取游戏资源。内置音乐位于资源包（而非模组 classpath），
     * 因此优先走 Minecraft 的资源管理器，失败时再退回 classpath。
     */
    public static InputStream openResource(String path) {
        InputStream in = openFromPacks(path);
        if (in != null) return in;
        ClassLoader cl = GuiBridge.class.getClassLoader();
        return cl == null ? null : cl.getResourceAsStream(path);
    }

    private static InputStream openFromPacks(String path) {
        try {
            String id = path;
            if (id.startsWith("assets/")) {
                int nsEnd = id.indexOf('/', 7);
                String ns = nsEnd > 7 ? id.substring(7, nsEnd) : "minecraft";
                id = ns + ":" + id.substring(nsEnd + 1);
            }
            Minecraft mc = Minecraft.getInstance();
            Object rm = mc.getClass().getMethod("getResourceManager").invoke(mc);
            if (rm == null) return null;
            Object rl = resourceLocation(id);
            if (rl == null) return null;
            // 26.x：getResourceStack 返回列表（末尾为最高优先级）
            try {
                Object stack = rm.getClass().getMethod("getResourceStack", rl.getClass()).invoke(rm, rl);
                if (stack instanceof List<?> list) {
                    for (int i = list.size() - 1; i >= 0; i--) {
                        InputStream in = openResource(list.get(i));
                        if (in != null) return in;
                    }
                }
            } catch (NoSuchMethodException ignored) {
            }
            // 1.20.x ~ 1.21.x：getResource 返回 Optional<Resource>
            Object opt = rm.getClass().getMethod("getResource", rl.getClass()).invoke(rm, rl);
            if (opt instanceof Optional<?> o && o.isPresent()) {
                return openResource(o.get());
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static InputStream openResource(Object resource) {
        if (resource == null) return null;
        try {
            Object stream = resource.getClass().getMethod("open").invoke(resource);
            return stream instanceof InputStream is ? is : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 兼容 1.20.x 的 ResourceLocation 与 26.x 的 Identifier。 */
    private static Object resourceLocation(String id) {
        String[] classes = {"net.minecraft.resources.Identifier", "net.minecraft.resources.ResourceLocation"};
        for (String cn : classes) {
            try {
                Class<?> cls = Class.forName(cn);
                try {
                    return cls.getMethod("parse", String.class).invoke(null, id);
                } catch (NoSuchMethodException ignored) {
                }
                int colon = id.indexOf(':');
                String ns = colon > 0 ? id.substring(0, colon) : "minecraft";
                String p = colon > 0 ? id.substring(colon + 1) : id;
                try {
                    return cls.getMethod("fromNamespaceAndPath", String.class, String.class).invoke(null, ns, p);
                } catch (NoSuchMethodException ignored) {
                }
                return cls.getConstructor(String.class, String.class).newInstance(ns, p);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    /** 从 assets/minecraft/sounds.json 中提取所有 music.* 曲目。 */
    public static List<Track> builtinTracks() {
        List<Track> out = new ArrayList<>();
        try (InputStream in = openResource("assets/minecraft/sounds.json")) {
            if (in == null) return out;
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            Map<String, Object> root = Json.obj(Json.parse(new String(bos.toByteArray(), StandardCharsets.UTF_8)));
            Set<String> seen = new HashSet<>();
            for (Map.Entry<String, Object> e : root.entrySet()) {
                String key = e.getKey();
                if (!key.startsWith("music.")) continue;
                Map<String, Object> event = Json.obj(e.getValue());
                for (Object o : Json.list(event.get("sounds"))) {
                    String name;
                    if (o instanceof String) {
                        name = (String) o;
                    } else {
                        name = Json.str(Json.obj(o), "name", "");
                    }
                    if (name.isEmpty()) continue;
                    String path = "assets/minecraft/sounds/" + name + ".ogg";
                    if (!seen.add(path)) continue;
                    String file = name.substring(name.lastIndexOf('/') + 1);
                    String folder = "";
                    int slash = name.indexOf('/');
                    if (slash > 0) {
                        String pre = name.substring(0, slash);
                        int last = pre.lastIndexOf('/');
                        folder = last >= 0 ? pre.substring(last + 1) : pre;
                    }
                    String artist = folder.isEmpty() ? "Minecraft" : "Minecraft · " + folder;
                    out.add(new Track(Track.Type.BUILTIN, prettify(file), artist, path));
                }
            }
        } catch (Throwable ignored) {
        }
        out.sort(Comparator.comparing(t -> (t.artist + " " + t.title).toLowerCase()));
        return out;
    }

    private static String prettify(String file) {
        String s = file.replace('_', ' ').trim();
        if (s.isEmpty()) return "Minecraft";
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            sb.append(c);
            if (Character.isDigit(c)) {
                int j = i;
                while (j < s.length() && Character.isDigit(s.charAt(j))) j++;
                sb.append(' ');
                i = j;
                continue;
            }
            i++;
        }
        String r = sb.toString().trim();
        if (r.length() > 1 && Character.isLetter(r.charAt(0))) {
            r = r.substring(0, 1).toUpperCase() + r.substring(1);
        }
        return r;
    }
}
