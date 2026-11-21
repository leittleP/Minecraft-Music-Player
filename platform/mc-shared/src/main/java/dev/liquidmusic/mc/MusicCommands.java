package dev.liquidmusic.mc;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import dev.liquidmusic.core.LM;
import dev.liquidmusic.core.MusicController;
import dev.liquidmusic.core.PlaylistStore;
import dev.liquidmusic.core.Track;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.List;


/** 全部功能均由客户端指令驱动，不注册任何按键。 */
public final class MusicCommands {
    private MusicCommands() {
    }

    private static MusicController ctl() {
        return LM.ctl;
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> lit(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    private static <T> RequiredArgumentBuilder<FabricClientCommandSource, T> arg(String name, ArgumentType<T> type) {
        return RequiredArgumentBuilder.argument(name, type);
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        LiteralArgumentBuilder<FabricClientCommandSource> root = lit("music");
        root.executes(c -> openGui())
                .then(lit("gui").executes(c -> openGui()))
                .then(lit("play")
                        .then(arg("query", StringArgumentType.greedyString()).executes(c -> {
                            String q = StringArgumentType.getString(c, "query");
                            return playQuery(q);
                        })))
                .then(lit("url")
                        .then(arg("url", StringArgumentType.greedyString()).executes(c -> {
                            String url = StringArgumentType.getString(c, "url").trim();
                            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                                GuiBridge.chat("§c请填写 http/https 链接");
                                return 0;
                            }
                            String title = url;
                            int q = url.indexOf('?');
                            if (q > 0) title = url.substring(0, q);
                            int slash = title.lastIndexOf('/');
                            if (slash >= 0) title = title.substring(slash + 1);
                            if (title.isEmpty()) title = "在线音乐";
                            ctl().playTrack(new Track(Track.Type.URL, title, "在线", url));
                            GuiBridge.chat("§b正在加载: §f" + title);
                            return 1;
                        })))
                .then(lit("pause").executes(c -> {
                    ctl().engine.pause();
                    GuiBridge.chat("§b已暂停");
                    return 1;
                }))
                .then(lit("resume").executes(c -> {
                    ctl().engine.resume();
                    GuiBridge.chat("§b继续播放");
                    return 1;
                }))
                .then(lit("toggle").executes(c -> {
                    ctl().toggle();
                    return 1;
                }))
                .then(lit("stop").executes(c -> {
                    ctl().stop();
                    GuiBridge.chat("§b已停止");
                    return 1;
                }))
                .then(lit("next").executes(c -> {
                    ctl().next(false);
                    GuiBridge.chat("§b下一首");
                    return 1;
                }))
                .then(lit("prev").executes(c -> {
                    ctl().prev();
                    GuiBridge.chat("§b上一首");
                    return 1;
                }))
                .then(lit("seek")
                        .then(arg("seconds", DoubleArgumentType.doubleArg(0)).executes(c -> {
                            double s = DoubleArgumentType.getDouble(c, "seconds");
                            ctl().seek((long) (s * 1000));
                            GuiBridge.chat("§b跳转到 §f" + (int) s + "s");
                            return 1;
                        })))
                .then(lit("volume")
                        .then(arg("percent", IntegerArgumentType.integer(0, 100)).executes(c -> {
                            int p = IntegerArgumentType.getInteger(c, "percent");
                            ctl().setVolume(p / 100f);
                            ctl().saveSettings();
                            GuiBridge.chat("§b音量: §f" + p + "%");
                            return 1;
                        })))
                .then(lit("loop")
                        .executes(c -> {
                            ctl().cycleLoop();
                            GuiBridge.chat("§b循环: §f" + ctl().loopName());
                            return 1;
                        })
                        .then(lit("off").executes(c -> setLoop(MusicController.LOOP_OFF)))
                        .then(lit("all").executes(c -> setLoop(MusicController.LOOP_ALL)))
                        .then(lit("one").executes(c -> setLoop(MusicController.LOOP_ONE))))
                .then(lit("shuffle")
                        .executes(c -> {
                            ctl().toggleShuffle();
                            GuiBridge.chat(ctl().shuffle ? "§b随机播放: §a开" : "§b随机播放: §c关");
                            return 1;
                        })
                        .then(lit("on").executes(c -> setShuffle(true)))
                        .then(lit("off").executes(c -> setShuffle(false))))
                .then(lit("queue")
                        .executes(c -> queueList())
                        .then(lit("list").executes(c -> queueList()))
                        .then(lit("clear").executes(c -> {
                            ctl().engine.stop();
                            ctl().queue.clear();
                            ctl().index = -1;
                            GuiBridge.chat("§b队列已清空");
                            return 1;
                        }))
                        .then(lit("jump")
                                .then(arg("index", IntegerArgumentType.integer(0)).executes(c -> {
                                    int i = IntegerArgumentType.getInteger(c, "index");
                                    if (i >= ctl().queue.size()) {
                                        GuiBridge.chat("§c索引超出队列范围");
                                        return 0;
                                    }
                                    ctl().playAt(i);
                                    return 1;
                                })))
                        .then(lit("remove")
                                .then(arg("index", IntegerArgumentType.integer(0)).executes(c -> {
                                    int i = IntegerArgumentType.getInteger(c, "index");
                                    if (i < 0 || i >= ctl().queue.size()) {
                                        GuiBridge.chat("§c索引超出队列范围");
                                        return 0;
                                    }
                                    ctl().queue.remove(i);
                                    if (i < ctl().index) ctl().index--;
                                    GuiBridge.chat("§b已从队列移除");
                                    return 1;
                                })))
                        .then(lit("add")
                                .then(arg("query", StringArgumentType.greedyString()).executes(c -> {
                                    Track t = resolve(StringArgumentType.getString(c, "query"));
                                    if (t == null) {
                                        GuiBridge.chat("§c没有找到曲目");
                                        return 0;
                                    }
                                    ctl().enqueue(t);
                                    GuiBridge.chat("§b已加入队列: §f" + t.title);
                                    return 1;
                                }))))
                .then(lit("list")
                        .executes(c -> listPage(0))
                        .then(arg("page", IntegerArgumentType.integer(0)).executes(c ->
                                listPage(IntegerArgumentType.getInteger(c, "page")))))
                .then(lit("search")
                        .then(arg("text", StringArgumentType.greedyString()).executes(c -> {
                            String q = StringArgumentType.getString(c, "text");
                            List<Track> r = ctl().search(q);
                            GuiBridge.chat("§b搜索 §f" + q + " §7→ " + r.size() + " 首");
                            for (int i = 0; i < Math.min(12, r.size()); i++) {
                                GuiBridge.chat("§7" + i + ". §f" + r.get(i).title + " §8- " + r.get(i).artist);
                            }
                            if (r.size() > 12) GuiBridge.chat("§8... 使用 /music play " + q + " 播放前 12 首");
                            return 1;
                        })))
                .then(lit("playlist")
                        .executes(c -> playlistList())
                        .then(lit("list").executes(c -> playlistList()))
                        .then(lit("create")
                                .then(arg("name", StringArgumentType.string()).executes(c -> {
                                    String name = StringArgumentType.getString(c, "name");
                                    if (ctl().playlists.create(name)) {
                                        GuiBridge.chat("§b已创建播放列表: §f" + name);
                                        return 1;
                                    }
                                    GuiBridge.chat("§c播放列表已存在");
                                    return 0;
                                })))
                        .then(lit("delete")
                                .then(arg("name", StringArgumentType.string()).executes(c -> {
                                    String name = StringArgumentType.getString(c, "name");
                                    if (ctl().playlists.delete(name)) {
                                        GuiBridge.chat("§b已删除: §f" + name);
                                        return 1;
                                    }
                                    GuiBridge.chat("§c没有这个播放列表");
                                    return 0;
                                })))
                        .then(lit("add")
                                .then(arg("name", StringArgumentType.string())
                                        .then(arg("query", StringArgumentType.greedyString()).executes(c -> {
                                            String name = StringArgumentType.getString(c, "name");
                                            PlaylistStore ps = ctl().playlists;
                                            if (!ps.exists(name)) {
                                                GuiBridge.chat("§c没有这个播放列表，请先创建");
                                                return 0;
                                            }
                                            Track t = resolve(StringArgumentType.getString(c, "query"));
                                            if (t == null) {
                                                GuiBridge.chat("§c没有找到曲目");
                                                return 0;
                                            }
                                            ps.add(name, t);
                                            GuiBridge.chat("§b已添加到 §f" + name + "§b: §f" + t.title);
                                            return 1;
                                        }))))
                        .then(lit("remove")
                                .then(arg("name", StringArgumentType.string())
                                        .then(arg("index", IntegerArgumentType.integer(0)).executes(c -> {
                                            String name = StringArgumentType.getString(c, "name");
                                            int i = IntegerArgumentType.getInteger(c, "index");
                                            if (ctl().playlists.remove(name, i)) {
                                                GuiBridge.chat("§b已移除");
                                                return 1;
                                            }
                                            GuiBridge.chat("§c索引无效");
                                            return 0;
                                        }))))
                        .then(lit("play")
                                .then(arg("name", StringArgumentType.string()).executes(c -> {
                                    String name = StringArgumentType.getString(c, "name");
                                    List<Track> tracks = ctl().playlists.get(name);
                                    if (tracks.isEmpty()) {
                                        GuiBridge.chat("§c播放列表为空或不存在");
                                        return 0;
                                    }
                                    ctl().playContext(tracks, 0);
                                    GuiBridge.chat("§b播放列表: §f" + name + " §7(" + tracks.size() + ")");
                                    return 1;
                                })))
                        .then(lit("show")
                                .then(arg("name", StringArgumentType.string()).executes(c -> {
                                    String name = StringArgumentType.getString(c, "name");
                                    List<Track> tracks = ctl().playlists.get(name);
                                    GuiBridge.chat("§b" + name + " §7(" + tracks.size() + ")");
                                    for (int i = 0; i < tracks.size(); i++) {
                                        GuiBridge.chat("§7" + i + ". §f" + tracks.get(i).title);
                                    }
                                    return 1;
                                }))))
                .then(lit("hud")
                        .executes(c -> {
                            ctl().toggleHud();
                            GuiBridge.chat(ctl().hud ? "§bHUD: §a开" : "§bHUD: §c关");
                            return 1;
                        })
                        .then(lit("on").executes(c -> setHud(true)))
                        .then(lit("off").executes(c -> setHud(false))))
                .then(lit("import").executes(c -> rescan()))
                .then(lit("reload").executes(c -> {
                    ctl().library.refreshBuiltin();
                    int n = ctl().library.scanLocal();
                    GuiBridge.chat("§b已重载: 内置 " + ctl().library.builtin().size() + " 首 §7+ §f本地 " + n + " 首");
                    return 1;
                }))
                .then(lit("info").executes(c -> {
                    Track cur = ctl().current();
                    GuiBridge.chat("§b液态音乐 §71.0 §8| 零按键 · 全指令 · 液态玻璃");
                    GuiBridge.chat("§7曲库: §f" + ctl().library.all().size() + " §7| 队列: §f"
                            + ctl().queue.size() + " §7| 列表: §f" + ctl().playlists.names().size());
                    GuiBridge.chat("§7状态: §f" + ctl().state() + " §7| 音量: §f"
                            + (int) (ctl().volume() * 100) + "% §7| 循环: §f" + ctl().loopName()
                            + " §7| 随机: §f" + (ctl().shuffle ? "开" : "关"));
                    GuiBridge.chat("§7当前: §f" + (cur == null ? "无" : cur.display()));
                    GuiBridge.chat("§7模糊玻璃: §f" + (GlassSupport.blurAvailable() ? "支持" : "半透明降级"));
                    return 1;
                }));
        d.register(root);
    }

    private static int openGui() {
        MusicScreen.open();
        return 1;
    }

    private static int setLoop(int mode) {
        ctl().loop = mode;
        ctl().saveSettings();
        GuiBridge.chat("§b循环: §f" + ctl().loopName());
        return 1;
    }

    private static int setShuffle(boolean on) {
        ctl().shuffle = on;
        ctl().saveSettings();
        GuiBridge.chat(on ? "§b随机播放: §a开" : "§b随机播放: §c关");
        return 1;
    }

    private static int setHud(boolean on) {
        if (!GuiBridge.hudSupported) {
            GuiBridge.chat("§c当前版本（26.x）暂不支持 HUD 叠加层");
            return 0;
        }
        ctl().hud = on;
        ctl().saveSettings();
        GuiBridge.chat(on ? "§bHUD: §a开" : "§bHUD: §c关");
        return 1;
    }

    private static int rescan() {
        int n = ctl().library.scanLocal();
        GuiBridge.chat("§b已扫描本地曲库: §f" + n + " §b首 §7(" + ctl().library.musicDir() + ")");
        return 1;
    }

    private static int playQuery(String query) {
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            GuiBridge.chat("§c请输入曲名、序号或链接");
            return 0;
        }
        if (q.startsWith("http://") || q.startsWith("https://")) {
            Track t = new Track(Track.Type.URL, "在线音乐", "在线", q);
            ctl().playTrack(t);
            GuiBridge.chat("§b正在加载在线音乐");
            return 1;
        }
        try {
            Track t = ctl().library.byIndex(Integer.parseInt(q));
            if (t != null) {
                ctl().playContext(ctl().library.all(), ctl().library.all().indexOf(t));
                GuiBridge.chat("§b播放: §f" + t.title);
                return 1;
            }
        } catch (NumberFormatException ignored) {
        }
        List<Track> r = ctl().library.search(q);
        if (r.isEmpty()) {
            GuiBridge.chat("§c没有找到: " + q);
            return 0;
        }
        ctl().playContext(r, 0);
        GuiBridge.chat("§b播放: §f" + r.get(0).title + (r.size() > 1 ? " §7(共 " + r.size() + " 首)" : ""));
        return 1;
    }

    private static Track resolve(String q) {
        if (q == null) return null;
        String s = q.trim();
        if (s.isEmpty()) return null;
        if (s.startsWith("http://") || s.startsWith("https://")) {
            return new Track(Track.Type.URL, "在线音乐", "在线", s);
        }
        try {
            Track t = ctl().library.byIndex(Integer.parseInt(s));
            if (t != null) return t;
        } catch (NumberFormatException ignored) {
        }
        List<Track> r = ctl().library.search(s);
        return r.isEmpty() ? null : r.get(0);
    }

    private static int listPage(int page) {
        List<Track> all = ctl().library.all();
        int per = 10;
        int pages = Math.max(1, (all.size() + per - 1) / per);
        int p = Math.max(0, Math.min(page, pages - 1));
        GuiBridge.chat("§b曲库 §7(" + all.size() + " 首) 第 §f" + (p + 1) + "§7/§f" + pages + "§7 页");
        for (int i = p * per; i < Math.min(all.size(), (p + 1) * per); i++) {
            Track t = all.get(i);
            GuiBridge.chat("§7[" + i + "] §f" + t.title + " §8- " + t.artist + " §8("
                    + (t.type == Track.Type.BUILTIN ? "内置" : t.type == Track.Type.URL ? "在线" : "本地") + ")");
        }
        if (pages > 1) GuiBridge.chat("§8/music list " + (p + 1) + " 查看下一页");
        return 1;
    }

    private static int queueList() {
        List<Track> q = ctl().queue;
        GuiBridge.chat("§b队列 §7(" + q.size() + ")");
        for (int i = 0; i < Math.min(14, q.size()); i++) {
            String mark = i == ctl().index ? "§a▶ " : "§7  ";
            GuiBridge.chat(mark + "§7[" + i + "] §f" + q.get(i).title);
        }
        if (q.size() > 14) GuiBridge.chat("§8...");
        return 1;
    }

    private static int playlistList() {
        List<String> names = ctl().playlists.names();
        if (names.isEmpty()) {
            GuiBridge.chat("§7还没有播放列表，使用 /music playlist create <名称>");
            return 1;
        }
        GuiBridge.chat("§b播放列表 §7(" + names.size() + ")");
        for (String n : names) {
            GuiBridge.chat("§7- §f" + n + " §8(" + ctl().playlists.get(n).size() + ")");
        }
        return 1;
    }
}
