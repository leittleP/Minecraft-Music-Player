package dev.liquidmusic.mc;

import dev.liquidmusic.core.LM;
import dev.liquidmusic.core.MusicUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** 1.21.11 主界面（事件式输入 API）。 */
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return ui.mouseClicked(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        ui.mouseReleased();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        ui.mouseDragged(event.x(), event.y());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return ui.mouseScrolled(x, y, scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (ui.keyPressed(event.key())) return true;
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (ui.charTyped((char) event.codepoint())) return true;
        return super.charTyped(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
