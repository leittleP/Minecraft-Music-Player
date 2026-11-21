package dev.liquidmusic.mc;

import dev.liquidmusic.core.LM;
import dev.liquidmusic.core.MusicUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 1.20.1 主界面（旧版滚轮事件签名）。 */
public final class MusicScreen extends Screen {
    private final MusicUI ui = new MusicUI(LM.ctl);
    private final GgPainter painter = new GgPainter();

    public MusicScreen() {
        super(Component.literal("液态音乐"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new MusicScreen());
    }

    @Override
    protected void init() {
        ui.setSize(width, height);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        painter.begin(gg, font);
        ui.render(painter, width, height, mouseX, mouseY, System.currentTimeMillis());
        if (ui.closeRequested()) onClose();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return ui.mouseClicked(x, y, button) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        ui.mouseReleased();
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dragX, double dragY) {
        ui.mouseDragged(x, y);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        return ui.mouseScrolled(x, y, amount) || super.mouseScrolled(x, y, amount);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (ui.keyPressed(key)) return true;
        return super.keyPressed(key, scancode, modifiers);
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        if (ui.charTyped(c)) return true;
        return super.charTyped(c, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
