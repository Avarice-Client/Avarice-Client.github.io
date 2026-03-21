package com.avarice.helpers;

public class AvariceButton {

    public final String   label;
    public final int      colorA;
    public final int      colorB;
    public final Runnable action;

    public int     x, y, w, h;
    public boolean hovered = false;

    public AvariceButton(String label, int colorA, int colorB, Runnable action) {
        this.label   = label;
        this.colorA  = colorA;
        this.colorB  = colorB;
        this.action  = action;
    }

    public boolean isMouseOver(double mx, double my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}