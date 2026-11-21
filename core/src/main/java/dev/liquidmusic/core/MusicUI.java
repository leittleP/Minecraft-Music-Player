package dev.liquidmusic.core;

import java.util.ArrayList;
import java.util.List;

/** 全部界面逻辑：布局、绘制与输入，平台无关。 */
public final class MusicUI {
    private static final int TAB_LIB = 0;
    private static final int TAB_PL = 1;
    private static final int TAB_QUEUE = 2;

    private final MusicController ctl;
    private int width = 320;
    private int height = 240;
    private long now;
    private double mx, my;

    private int tab = TAB_LIB;
    private double scroll;
    private double plScroll;
    private boolean searchFocus;
    private String search = "";
    private int selPlaylist = -1;
    private int modal; // 0 无, 1 添加链接, 2 新建播放列表
    private String in1 = "";
    private String in2 = "";
    private int field;
    private int drag; // 1 进度, 2 音量
    private float seekFrac = -1;
    private boolean closeRequested;

    private final List<Track> view = new ArrayList<>();
    private List<String> plNames = new ArrayList<>();

    private final Rect rClose = new Rect();
    private final Rect rSearch = new Rect();
    private final Rect rAdd = new Rect();
    private final Rect rRescan = new Rect();
    private final Rect rTabLib = new Rect();
    private final Rect rTabPl = new Rect();
    private final Rect rTabQueue = new Rect();
    private final Rect rPlNew = new Rect();
    private final Rect rPlDel = new Rect();
    private final Rect rPlPlay = new Rect();
    private final Rect rClear = new Rect();
    private final Rect rList = new Rect();
    private final Rect rPlNames = new Rect();
    private final Rect rPlTracks = new Rect();
    private final Rect rPrev = new Rect();
    private final Rect rPlay = new Rect();
    private final Rect rNext = new Rect();
    private final Rect rStop = new Rect();
    private final Rect rProg = new Rect();
    private final Rect rVol = new Rect();
    private final Rect rLoop = new Rect();
    private final Rect rShuffle = new Rect();
    private final Rect rModal = new Rect();
    private final Rect rOk = new Rect();
    private final Rect rCancel = new Rect();
    private final Rect rF1 = new Rect();
    private final Rect rF2 = new Rect();

    private static final int ROW = 17;

    public MusicUI(MusicController ctl) {
        this.ctl = ctl;
    }

    public void setSize(int w, int h) {
        this.width = Math.max(180, w);
        this.height = Math.max(140, h);
    }

    public boolean isTyping() {
        return searchFocus || modal != 0;
    }

    public boolean closeRequested() {
        return closeRequested;
    }

    // ------------------------------------------------------------ 布局

    private void layout() {
        float m = Math.max(6, Math.min(12, width * 0.018f));
        float px = m, py = m, pw = width - 2 * m, ph = height - 2 * m;
        float headerH = 24;
        float sideW = Math.max(88, Math.min(114, pw * 0.27f));
        float bottomH = 46;
        float sideX = px + 8;
        float contentY = py + headerH;
        float sideH = ph - headerH - bottomH - 4;
        float mainX = sideX + sideW + 8;
        float mainW = px + pw - 8 - mainX;
        float bottomY = py + ph - bottomH;

        rClose.set(px + pw - 20, py + 5, 15, 15);

        float tabY = contentY + 2;
        rTabLib.set(sideX, tabY, sideW, 16);
        rTabPl.set(sideX, tabY + 19, sideW, 16);
        rTabQueue.set(sideX, tabY + 38, sideW, 16);

        float sideBottom = contentY + sideH;
        if (tab == TAB_PL) {
            rPlNew.set(sideX, sideBottom - 48, sideW, 15);
            rPlDel.set(sideX, sideBottom - 31, sideW, 15);
            rPlPlay.set(sideX, sideBottom - 14, sideW, 14);
        } else if (tab == TAB_LIB) {
            rAdd.set(sideX, sideBottom - 31, sideW, 15);
            rRescan.set(sideX, sideBottom - 14, sideW, 14);
        } else {
            rClear.set(sideX, sideBottom - 31, sideW, 15);
        }

        boolean hasSearch = tab == TAB_LIB;
        rSearch.set(mainX, contentY, mainW, 18);
        if (tab == TAB_PL) {
            float top = contentY + 12;
            float namesH = Math.max(18, (bottomY - 12 - top) * 0.40f);
            rPlNames.set(mainX, top + 4, mainW, namesH);
            rPlTracks.set(mainX, top + namesH + 22, mainW, bottomY - 10 - (top + namesH + 22));
            rList.set(rPlTracks.x, rPlTracks.y, rPlTracks.w, rPlTracks.h);
        } else {
            float listY = contentY + (hasSearch ? 22 : 2);
            rList.set(mainX, listY, mainW, bottomY - 6 - listY);
        }

        float bx = px + 8, bw = pw - 16;
        float by = bottomY;
        float timeW = 42;
        rProg.set(bx + 8, by + 7, bw - 16 - timeW - 6, 6);
        float rowY = by + 21;
        float x = bx + 8;
        rPrev.set(x, rowY, 22, 17);
        x += 26;
        rPlay.set(x, rowY, 34, 17);
        x += 38;
        rNext.set(x, rowY, 22, 17);
        x += 26;
        rStop.set(x, rowY, 20, 17);
        float right = bx + bw - 8;
        rShuffle.set(right - 26, rowY, 26, 17);
        right -= 30;
        rLoop.set(right - 38, rowY, 38, 17);
        right -= 42;
        float volW = Math.max(34, Math.min(72, right - (x + 24)));
        rVol.set(right - volW, rowY + 3, volW, 11);

        float mw = Math.min(224, pw - 24);
        float mh = modal == 2 ? 66 : 104;
        rModal.set((width - mw) / 2f, (height - mh) / 2f, mw, mh);
        if (modal == 1) {
            rF1.set(rModal.x + 10, rModal.y + 26, rModal.w - 20, 17);
            rF2.set(rModal.x + 10, rModal.y + 48, rModal.w - 20, 17);
            rOk.set(rModal.x + 10, rModal.y + mh - 22, 62, 15);
            rCancel.set(rModal.x + mw - 72, rModal.y + mh - 22, 62, 15);
        } else if (modal == 2) {
            rF1.set(rModal.x + 10, rModal.y + 26, rModal.w - 20, 17);
            rF2.set(0, 0, 0, 0);
            rOk.set(rModal.x + 10, rModal.y + mh - 22, 62, 15);
            rCancel.set(rModal.x + mw - 72, rModal.y + mh - 22, 62, 15);
        }
    }

    private void rebuildView() {
        view.clear();
        if (tab == TAB_QUEUE) {
            view.addAll(ctl.queue);
        } else if (tab == TAB_PL) {
            if (selPlaylist >= 0 && selPlaylist < plNames.size()) {
                view.addAll(ctl.playlists.get(plNames.get(selPlaylist)));
            }
        } else {
            view.addAll(ctl.library.search(search));
        }
        if (tab == TAB_QUEUE) {
            double max = Math.max(0, view.size() * ROW - rList.h);
            scroll = Math.max(0, Math.min(scroll, max));
        }
    }

    // ------------------------------------------------------------ 绘制

    public void render(Painter p, int w, int h, double mouseX, double mouseY, long time) {
        setSize(w, h);
        this.now = time;
        this.mx = mouseX;
        this.my = mouseY;
        layout();
        if (tab == TAB_PL) plNames = ctl.playlists.names();
        rebuildView();

        if (p.canBlur()) p.blur();
        p.rect(0, 0, w, h, Glass.BG_TINT);

        float m = Math.max(6, Math.min(12, width * 0.018f));
        float px = m, py = m, pw = width - 2 * m, ph = height - 2 * m;
        float sideW = Math.max(88, Math.min(114, pw * 0.27f));
        float sideX = px + 8;
        float contentY = py + 24;
        float sideH = ph - 24 - 46 - 4;

        Glass.panel(p, px, py, pw, ph, 14);
        Glass.sidePanel(p, sideX, contentY, sideW, sideH, 10);

        // 标题
        p.text("液态音乐", px + 12, py + 7, Glass.TEXT, true);
        p.text("Liquid Music", px + 12 + p.textWidth("液态音乐") + 6, py + 8, Glass.FAINT, false);
        // 关闭
        boolean hovClose = rClose.contains(mx, my);
        Glass.button(p, rClose.x, rClose.y, rClose.w, rClose.h, 4, hovClose, false);
        p.text("x", rClose.x + 5.5f, rClose.y + 3.5f, hovClose ? Glass.TEXT : Glass.DIM, false);

        // 侧栏标签
        drawTab(p, rTabLib, "曲库", tab == TAB_LIB);
        drawTab(p, rTabPl, "播放列表", tab == TAB_PL);
        drawTab(p, rTabQueue, "队列", tab == TAB_QUEUE);

        // 正在播放
        drawNowPlaying(p, sideX, contentY + 62, sideW);

        // 侧栏操作
        if (tab == TAB_PL) {
            drawButton(p, rPlNew, "新建", false);
            drawButton(p, rPlDel, "删除", false);
            drawButton(p, rPlPlay, "播放全部", false);
        } else if (tab == TAB_LIB) {
            drawButton(p, rAdd, "+ 添加链接", false);
            drawButton(p, rRescan, "重新扫描", false);
        } else {
            drawButton(p, rClear, "清空队列", false);
        }

        // 列表
        if (tab == TAB_PL) {
            p.text("播放列表", rPlNames.x, rPlNames.y - 10, Glass.FAINT, false);
            drawPlaylistNames(p);
            p.text("曲目", rPlTracks.x, rPlTracks.y - 10, Glass.FAINT, false);
        } else if (tab == TAB_LIB) {
            drawSearch(p);
        }
        drawList(p);

        // 底部传输条
        drawTransport(p, px, py, pw, ph);

        // 弹窗
        if (modal != 0) drawModal(p);

        // 提示
        String msg = LM.message();
        if (!msg.isEmpty() && now - LM.messageAt() < 3200) {
            int tw = p.textWidth(msg);
            float bx = (width - tw) / 2f - 6;
            float by = py + ph - 62;
            Glass.roundRect(p, bx, by, tw + 12, 14, 7, 0xCC0A0F18);
            p.text(msg, bx + 6, by + 3, Glass.ACCENT, false);
        }
        if (closeRequested) {
            // 由 Screen 消费
        }
    }

    private void drawTab(Painter p, Rect r, String label, boolean active) {
        boolean hov = r.contains(mx, my);
        if (active) {
            Glass.roundRect(p, r.x, r.y, r.w, r.h, 6, Glass.ACCENT_GLOW);
            Glass.roundRect(p, r.x, r.y + r.h - 1.5f, r.w, 1.5f, 0.7f, Glass.ACCENT);
        } else if (hov) {
            Glass.roundRect(p, r.x, r.y, r.w, r.h, 6, Glass.HOVER);
        }
        p.text(label, r.x + 6, r.y + 4, active ? Glass.TEXT : Glass.DIM, false);
    }

    private void drawNowPlaying(Painter p, float x, float y, float w) {
        p.text("正在播放", x, y, Glass.FAINT, false);
        Track t = ctl.current();
        Audio.Engine.State st = ctl.state();
        String title = t == null ? "暂无曲目" : t.title;
        p.text(Glass.ellipsize(p, title, (int) (w - 8)), x, y + 11, t == null ? Glass.FAINT : Glass.TEXT, false);
        String state;
        int col;
        switch (st) {
            case PLAYING:
                state = "播放中";
                col = Glass.ACCENT;
                break;
            case PAUSED:
                state = "已暂停";
                col = 0xFFFFD9A0;
                break;
            case LOADING:
                state = "加载中";
                col = 0xFFFFC58F;
                break;
            default:
                state = "空闲";
                col = Glass.FAINT;
        }
        p.text(state, x, y + 21, col, false);
        if (st == Audio.Engine.State.PLAYING) {
            float bx = x + p.textWidth(state) + 6;
            for (int i = 0; i < 3; i++) {
                float hh = 3 + (float) ((Math.sin(now / 150.0 + i * 1.7) * 0.5 + 0.5) * 6);
                p.rect(bx + i * 3, y + 21 + (7 - hh), 2, hh, Glass.ACCENT);
            }
        }
        String err = ctl.engine.error();
        if (err != null && !err.isEmpty()) {
            p.text(Glass.ellipsize(p, err, (int) w), x, y + 31, Glass.DANGER, false);
        }
    }

    private void drawButton(Painter p, Rect r, String label, boolean active) {
        boolean hov = r.contains(mx, my);
        Glass.button(p, r.x, r.y, r.w, r.h, 5, hov, active);
        p.text(label, r.x + (r.w - p.textWidth(label)) / 2f, r.y + (r.h - 8) / 2f, active ? Glass.TEXT : Glass.DIM, false);
    }

    private void drawSearch(Painter p) {
        boolean hov = rSearch.contains(mx, my);
        Glass.roundRect(p, rSearch.x, rSearch.y, rSearch.w, rSearch.h, 8,
                searchFocus ? 0x44131F2E : (hov ? 0x2AFFFFFF : 0x1AFFFFFF));
        Glass.roundRect(p, rSearch.x, rSearch.y, rSearch.w, 0.8f, 0.4f, searchFocus ? Glass.ACCENT_DIM : 0x22FFFFFF);
        String text = search.isEmpty() && !searchFocus ? "搜索曲目 / 输入关键词" : search;
        int col = search.isEmpty() && !searchFocus ? Glass.FAINT : Glass.TEXT;
        p.text(Glass.ellipsize(p, text, (int) (rSearch.w - 10)), rSearch.x + 5, rSearch.y + 5, col, false);
        if (searchFocus && (now / 500) % 2 == 0) {
            int tw = p.textWidth(search);
            p.rect(rSearch.x + 5 + Math.min(tw, rSearch.w - 10), rSearch.y + 4, 1, 10, Glass.ACCENT);
        }
    }

    private void drawList(Painter p) {
        p.pushClip(rList.x, rList.y, rList.w, rList.h);
        int count = view.size();
        for (int i = 0; i < count; i++) {
            float yy = rList.y + i * ROW - (float) scroll;
            if (yy + ROW < rList.y) continue;
            if (yy > rList.y + rList.h) break;
            Rect r = new Rect(rList.x, yy, rList.w, ROW - 1);
            boolean hov = r.contains(mx, my) && my >= rList.y && my <= rList.y + rList.h;
            boolean playing = tab == TAB_QUEUE ? i == ctl.index : isCurrent(view.get(i));
            if (playing) {
                Glass.roundRect(p, r.x, r.y, r.w, r.h, 5, 0x339BD8FF);
                Glass.roundRect(p, r.x, r.y + 1, 1.6f, r.h - 2, 0.8f, Glass.ACCENT);
            } else if (hov) {
                Glass.roundRect(p, r.x, r.y, r.w, r.h, 5, Glass.HOVER);
            }
            String tag = view.get(i).type == Track.Type.BUILTIN ? "内置"
                    : view.get(i).type == Track.Type.URL ? "在线" : "本地";
            String title = view.get(i).title;
            int tagW = p.textWidth(tag) + 8;
            p.text(Glass.ellipsize(p, title, (int) (r.w - tagW - 12)), r.x + 7, r.y + 4,
                    playing ? Glass.TEXT : (hov ? Glass.TEXT : Glass.DIM), false);
            p.text(tag, r.x + r.w - tagW, r.y + 4, playing ? Glass.ACCENT : Glass.FAINT, false);
        }
        if (count == 0) {
            String empty = tab == TAB_QUEUE ? "队列为空" : (search.isEmpty() ? "暂无曲目" : "没有匹配结果");
            p.text(empty, rList.x + 6, rList.y + 8, Glass.FAINT, false);
        }
        p.popClip();
    }

    private void drawPlaylistNames(Painter p) {
        p.pushClip(rPlNames.x, rPlNames.y, rPlNames.w, rPlNames.h);
        for (int i = 0; i < plNames.size(); i++) {
            float yy = rPlNames.y + i * 16 - (float) plScroll;
            if (yy + 16 < rPlNames.y) continue;
            if (yy > rPlNames.y + rPlNames.h) break;
            Rect r = new Rect(rPlNames.x, yy, rPlNames.w, 15);
            boolean hov = r.contains(mx, my);
            if (i == selPlaylist) Glass.roundRect(p, r.x, r.y, r.w, r.h, 5, Glass.ACCENT_GLOW);
            else if (hov) Glass.roundRect(p, r.x, r.y, r.w, r.h, 5, Glass.HOVER);
            String count = String.valueOf(ctl.playlists.get(plNames.get(i)).size());
            int cw = p.textWidth(count);
            p.text(Glass.ellipsize(p, plNames.get(i), (int) (r.w - cw - 14)), r.x + 5, r.y + 4,
                    i == selPlaylist ? Glass.TEXT : Glass.DIM, false);
            p.text(count, r.x + r.w - cw - 5, r.y + 4, Glass.FAINT, false);
        }
        if (plNames.isEmpty()) p.text("暂无播放列表", rPlNames.x + 5, rPlNames.y + 4, Glass.FAINT, false);
        p.popClip();
    }

    private boolean isCurrent(Track t) {
        Track c = ctl.current();
        return c != null && c.equals(t);
    }

    private void drawTransport(Painter p, float px, float py, float pw, float ph) {
        float bx = px + 8, by = py + ph - 46, bw = pw - 16;
        Track cur = ctl.current();
        long pos = ctl.engine.positionMs();
        long dur = ctl.engine.durationMs();

        // 进度条
        Glass.pill(p, rProg.x, rProg.y, rProg.w, rProg.h, 0x33FFFFFF);
        float frac = seekFrac >= 0 ? seekFrac : (dur > 0 ? Math.max(0, Math.min(1, pos / (float) dur)) : 0);
        if (dur > 0 && frac > 0) {
            Glass.pill(p, rProg.x, rProg.y, Math.max(4, rProg.w * frac), rProg.h, Glass.ACCENT_DIM);
            p.rect(rProg.x + rProg.w * frac - 1.5f, rProg.y - 2, 3, rProg.h + 4, Glass.ACCENT);
        }
        String t1 = dur > 0 ? Glass.time(pos) : Glass.time(pos);
        String t2 = dur > 0 ? Glass.time(dur) : "--:--";
        p.text(t1 + " / " + t2, rProg.x + rProg.w + 8, rProg.y - 1, Glass.FAINT, false);

        drawButton(p, rPrev, "<<", false);
        drawButton(p, rPlay, ctl.state() == Audio.Engine.State.PLAYING ? "暂停" : "播放", false);
        drawButton(p, rNext, ">>", false);
        drawButton(p, rStop, "[]", false);

        // 音量
        p.text("音量", rVol.x - 22, rVol.y + 2, Glass.FAINT, false);
        Glass.pill(p, rVol.x, rVol.y + 3, rVol.w, 5, 0x33FFFFFF);
        float v = ctl.volume();
        Glass.pill(p, rVol.x, rVol.y + 3, Math.max(3, rVol.w * v), 5, 0x889BD8FF);
        p.rect(rVol.x + rVol.w * v - 1.5f, rVol.y, 3, 11, Glass.ACCENT);

        drawButton(p, rLoop, "循环:" + ctl.loopName(), ctl.loop != MusicController.LOOP_OFF);
        drawButton(p, rShuffle, ctl.shuffle ? "乱序" : "顺序", ctl.shuffle);

        if (cur == null) {
            p.text("使用 /music play <名称> 或点击列表开始播放", rProg.x, rProg.y - 10, Glass.FAINT, false);
        }
    }

    private void drawModal(Painter p) {
        p.rect(0, 0, width, height, 0x99000000);
        Glass.panel(p, rModal.x, rModal.y, rModal.w, rModal.h, 12);
        String title = modal == 1 ? "添加在线音乐" : "新建播放列表";
        p.text(title, rModal.x + 10, rModal.y + 8, Glass.TEXT, true);
        p.text(modal == 1 ? "标题" : "名称", rModal.x + 10, rModal.y + 18, Glass.FAINT, false);
        drawField(p, rF1, in1, field == 0);
        if (modal == 1) {
            p.text("链接 (http/https, ogg/wav/mp3)", rModal.x + 10, rModal.y + 41, Glass.FAINT, false);
            drawField(p, rF2, in2, field == 1);
        }
        drawButton(p, rOk, modal == 1 ? "播放" : "创建", false);
        drawButton(p, rCancel, "取消", false);
    }

    private void drawField(Painter p, Rect r, String text, boolean active) {
        Glass.roundRect(p, r.x, r.y, r.w, r.h, 5, active ? 0x44131F2E : 0x22000000);
        Glass.roundRect(p, r.x, r.y + r.h - 0.8f, r.w, 0.8f, 0.4f, active ? Glass.ACCENT : 0x22FFFFFF);
        String shown = text.isEmpty() ? "" : text;
        p.text(Glass.ellipsize(p, shown, (int) (r.w - 8)), r.x + 4, r.y + 4,
                shown.isEmpty() ? Glass.FAINT : Glass.TEXT, false);
        if (active && (now / 500) % 2 == 0) {
            p.rect(r.x + 4 + Math.min(p.textWidth(shown), r.w - 8), r.y + 3, 1, 10, Glass.ACCENT);
        }
    }

    // ------------------------------------------------------------ 输入

    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        layout();
        if (modal != 0) {
            if (rOk.contains(x, y)) {
                submitModal();
                return true;
            }
            if (rCancel.contains(x, y)) {
                modal = 0;
                return true;
            }
            if (rF1.contains(x, y)) {
                field = 0;
                return true;
            }
            if (modal == 1 && rF2.contains(x, y)) {
                field = 1;
                return true;
            }
            return true;
        }
        if (rClose.contains(x, y)) {
            closeRequested = true;
            return true;
        }
        if (rTabLib.contains(x, y)) {
            switchTab(TAB_LIB);
            return true;
        }
        if (rTabPl.contains(x, y)) {
            switchTab(TAB_PL);
            return true;
        }
        if (rTabQueue.contains(x, y)) {
            switchTab(TAB_QUEUE);
            return true;
        }
        if (rSearch.contains(x, y) && tab == TAB_LIB) {
            searchFocus = true;
            return true;
        }
        searchFocus = false;

        if (tab == TAB_LIB) {
            if (rAdd.contains(x, y)) {
                modal = 1;
                field = 0;
                in1 = "";
                in2 = "";
                return true;
            }
            if (rRescan.contains(x, y)) {
                int n = ctl.library.scanLocal();
                LM.msg("本地曲库已扫描: " + n + " 首");
                return true;
            }
        } else if (tab == TAB_PL) {
            if (rPlNew.contains(x, y)) {
                modal = 2;
                field = 0;
                in1 = "";
                return true;
            }
            if (rPlDel.contains(x, y)) {
                if (selPlaylist >= 0 && selPlaylist < plNames.size()) {
                    String name = plNames.get(selPlaylist);
                    ctl.playlists.delete(name);
                    LM.msg("已删除播放列表: " + name);
                    selPlaylist = -1;
                }
                return true;
            }
            if (rPlPlay.contains(x, y)) {
                if (selPlaylist >= 0 && selPlaylist < plNames.size()) {
                    List<Track> tracks = ctl.playlists.get(plNames.get(selPlaylist));
                    ctl.playContext(tracks, 0);
                }
                return true;
            }
            for (int i = 0; i < plNames.size(); i++) {
                float yy = rPlNames.y + i * 16 - (float) plScroll;
                if (x >= rPlNames.x && x <= rPlNames.x + rPlNames.w && y >= yy && y <= yy + 15) {
                    selPlaylist = i;
                    scroll = 0;
                    return true;
                }
            }
        } else {
            if (rClear.contains(x, y)) {
                ctl.engine.stop();
                ctl.queue.clear();
                ctl.index = -1;
                LM.msg("队列已清空");
                return true;
            }
        }

        if (rPrev.contains(x, y)) {
            ctl.prev();
            return true;
        }
        if (rPlay.contains(x, y)) {
            ctl.toggle();
            return true;
        }
        if (rNext.contains(x, y)) {
            ctl.next(false);
            return true;
        }
        if (rStop.contains(x, y)) {
            ctl.stop();
            return true;
        }
        if (rLoop.contains(x, y)) {
            ctl.cycleLoop();
            return true;
        }
        if (rShuffle.contains(x, y)) {
            ctl.toggleShuffle();
            return true;
        }
        if (rProg.contains(x, y)) {
            drag = 1;
            applyProgress(x);
            return true;
        }
        if (rVol.contains(x, y) || (x >= rVol.x - 24 && x <= rVol.x + rVol.w && y >= rVol.y - 2 && y <= rVol.y + 14)) {
            drag = 2;
            applyVolume(x);
            return true;
        }
        if (rList.contains(x, y)) {
            int idx = (int) ((y - rList.y + scroll) / ROW);
            if (idx >= 0 && idx < view.size()) {
                if (tab == TAB_QUEUE) {
                    ctl.playAt(idx);
                } else {
                    ctl.playContext(view, idx);
                }
                return true;
            }
        }
        return false;
    }

    public void mouseDragged(double x, double y) {
        if (drag == 1) applyProgress(x);
        else if (drag == 2) applyVolume(x);
    }

    public void mouseReleased() {
        if (drag == 1 && seekFrac >= 0) {
            long dur = ctl.engine.durationMs();
            if (dur > 0) ctl.seek((long) (dur * seekFrac));
        }
        seekFrac = -1;
        drag = 0;
    }

    private void applyProgress(double x) {
        if (ctl.engine.durationMs() <= 0) return;
        float f = (float) ((x - rProg.x) / rProg.w);
        seekFrac = Math.max(0, Math.min(1, f));
    }

    private void applyVolume(double x) {
        float f = (float) ((x - rVol.x) / rVol.w);
        f = Math.max(0, Math.min(1, f));
        ctl.setVolume(f);
    }

    public boolean mouseScrolled(double x, double y, double amount) {
        layout();
        if (rList.contains(x, y)) {
            double max = Math.max(0, view.size() * ROW - rList.h);
            scroll -= amount * ROW * 2;
            scroll = Math.max(0, Math.min(scroll, max));
            return true;
        }
        if (tab == TAB_PL && rPlNames.contains(x, y)) {
            double max = Math.max(0, plNames.size() * 16 - rPlNames.h);
            plScroll -= amount * 32;
            plScroll = Math.max(0, Math.min(plScroll, max));
            return true;
        }
        return false;
    }

    public boolean charTyped(char c) {
        if (modal != 0) {
            if (c < 32) return true;
            if (field == 0) in1 += c;
            else if (field == 1 && modal == 1) in2 += c;
            return true;
        }
        if (searchFocus) {
            if (c < 32) return true;
            if (search.length() < 60) search += c;
            scroll = 0;
            return true;
        }
        return false;
    }

    public boolean keyPressed(int key) {
        if (modal != 0) {
            if (key == 256) {
                modal = 0;
                return true;
            }
            if (key == 257) {
                submitModal();
                return true;
            }
            if (key == 259 || key == 261) {
                if (field == 0) in1 = chop(in1);
                else if (field == 1) in2 = chop(in2);
                return true;
            }
            if (key == 258) {
                if (modal == 1) field = 1 - field;
                return true;
            }
            return true;
        }
        if (searchFocus) {
            if (key == 256 || key == 257) {
                searchFocus = false;
                return true;
            }
            if (key == 259 || key == 261) {
                search = chop(search);
                return true;
            }
            return true;
        }
        return false;
    }

    private static String chop(String s) {
        return s.isEmpty() ? s : s.substring(0, s.length() - 1);
    }

    private void switchTab(int t) {
        tab = t;
        scroll = 0;
        plScroll = 0;
        searchFocus = false;
    }

    private void submitModal() {
        if (modal == 1) {
            String url = in2.trim();
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                LM.msg("请填写 http/https 链接");
                return;
            }
            String title = in1.trim().isEmpty() ? "在线音乐" : in1.trim();
            Track t = new Track(Track.Type.URL, title, "在线", url);
            ctl.playTrack(t);
            LM.msg("正在加载: " + title);
            modal = 0;
        } else if (modal == 2) {
            String name = in1.trim();
            if (name.isEmpty()) {
                LM.msg("名称不能为空");
                return;
            }
            if (ctl.playlists.create(name)) {
                plNames = ctl.playlists.names();
                selPlaylist = plNames.indexOf(name);
                LM.msg("已创建播放列表: " + name);
            } else {
                LM.msg("播放列表已存在");
            }
            modal = 0;
        }
    }

    private static final class Rect {
        float x, y, w, h;

        Rect() {
        }

        Rect(float x, float y, float w, float h) {
            set(x, y, w, h);
        }

        void set(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.w = Math.max(0, w);
            this.h = Math.max(0, h);
        }

        boolean contains(double px, double py) {
            return px >= x && px <= x + w && py >= y && py <= y + h;
        }
    }
}
