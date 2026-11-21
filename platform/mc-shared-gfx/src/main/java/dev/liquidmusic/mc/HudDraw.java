package dev.liquidmusic.mc;

import dev.liquidmusic.core.Audio;
import dev.liquidmusic.core.Glass;
import dev.liquidmusic.core.LM;
import dev.liquidmusic.core.Painter;
import dev.liquidmusic.core.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** HUD 迷你播放条（可在 /music hud off 关闭）。 */
public final class HudDraw {
    private static final GgPainter P = new GgPainter();

    private HudDraw() {
    }

    public static void render(GuiGraphics gg, Font font) {
        if (LM.ctl == null || !LM.ctl.hud) return;
        Track cur = LM.ctl.current();
        if (cur == null) return;
        Audio.Engine.State st = LM.ctl.state();
        if (st == Audio.Engine.State.IDLE) return;
        P.begin(gg, font);
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        String title = Glass.ellipsize(P, cur.title, 150);
        int w = Math.max(96, P.textWidth(title) + 26);
        float x = sw / 2f - w / 2f;
        float y = 5;
        Glass.roundRect(P, x - 1, y - 1, w + 2, 25, 9, 0x33000000);
        Glass.roundRect(P, x, y, w, 23, 8, 0xB00A0F18);
        Glass.roundGradient(P, x + 1, y + 1, w - 2, 11, 7, 0x1FFFFFFF, 0);
        Glass.roundRect(P, x, y + 1, 1.5f, 21, 0.7f, Glass.ACCENT);
        P.text(title, x + 8, y + 3, Glass.TEXT, true);
        String right = st == Audio.Engine.State.PLAYING ? ">" : "||";
        P.text(right, x + w - 12, y + 3, Glass.ACCENT, false);
        long dur = LM.ctl.engine.durationMs();
        long pos = LM.ctl.engine.positionMs();
        Glass.pill(P, x + 8, y + 16, w - 16, 3, 0x33FFFFFF);
        if (dur > 0) {
            float f = Math.max(0, Math.min(1, pos / (float) dur));
            Glass.pill(P, x + 8, y + 16, Math.max(2, (w - 16) * f), 3, Glass.ACCENT);
        }
    }

    public static Painter painter() {
        return P;
    }
}
