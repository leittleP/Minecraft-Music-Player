package dev.liquidmusic.mc;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;

/** 1.21.x HUD 注册。 */
public final class HudHook {
    private HudHook() {
    }

    public static void register() {
        HudRenderCallback.EVENT.register((gg, tickCounter) ->
                HudDraw.render(gg, Minecraft.getInstance().font));
    }
}
