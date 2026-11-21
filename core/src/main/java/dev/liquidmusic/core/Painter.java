package dev.liquidmusic.core;

/** 平台无关的 2D 绘制接口（坐标系为 GUI 逻辑像素）。 */
public interface Painter {
    void rect(float x, float y, float w, float h, int argb);

    /** 垂直线性渐变填充。 */
    void gradientV(float x, float y, float w, float h, int topArgb, int bottomArgb);

    void text(String s, float x, float y, int argb, boolean shadow);

    int textWidth(String s);

    int textHeight();

    void pushClip(float x, float y, float w, float h);

    void popClip();

    /** 当前版本是否支持真正的背景模糊（液态玻璃）。 */
    boolean canBlur();

    /** 对当前层之前的画面做模糊。 */
    void blur();
}
