package dev.liquidmusic.mc;

/** 探测当前版本是否支持真正的菜单背景模糊。 */
public final class GlassSupport {
    private static Boolean available;

    private GlassSupport() {
    }

    public static boolean blurAvailable() {
        if (available == null) {
            try {
                Class.forName("net.minecraft.client.gui.GuiGraphics")
                        .getMethod("blurBeforeThisStratum");
                available = true;
            } catch (Throwable t) {
                available = false;
            }
        }
        return available;
    }

    public static void override(boolean value) {
        available = value;
    }
}
