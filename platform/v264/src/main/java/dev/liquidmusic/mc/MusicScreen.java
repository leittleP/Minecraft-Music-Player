package dev.liquidmusic.mc;

import dev.liquidmusic.core.LM;
import dev.liquidmusic.core.MusicUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** 26.4 快照版主界面：extractRenderState 不再传入鼠标坐标，改为自行记录。 */
public final class MusicScreen extends Screen {
    private final MusicUI ui = new MusicUI(LM.ctl);
    private final ExtractorPainter painter = new ExtractorPainter();
    private double mouseX;
    private double mouseY;

    public MusicScreen() {
        super(Component.literal("液态音乐"));
    }

    public static void open() {
        Minecraft.getInstance().setScreenAndShow(new MusicScreen());
    }

    @Override
    protected void init() {
        ui.setSize(width, height);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gg) {
        painter.begin(gg, font);
        ui.render(painter, width, height, mouseX, mouseY, System.currentTimeMillis());
        if (ui.closeRequested()) onClose();
    }

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = x;
        mouseY = y;
        super.mouseMoved(x, y);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        mouseX = event.x();
        mouseY = event.y();
        return ui.mouseClicked(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        mouseX = event.x();
        mouseY = event.y();
        ui.mouseReleased();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        mouseX = event.x();
        mouseY = event.y();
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
