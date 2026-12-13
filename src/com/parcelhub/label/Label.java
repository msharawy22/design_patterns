package com.parcelhub.label;

/**
 * PATTERN: Bridge (Structural) — Abstraction.
 * <p>
 * Two independent dimensions vary: WHAT label we print (outbound shipping label, return
 * authorization label...) and HOW it is printed (text, HTML/A6, ZPL thermal). Inheritance
 * would need a class per combination (ZplReturnLabel, HtmlShippingLabel...). The bridge keeps
 * label types and output formats in two hierarchies joined by the {@code renderer} reference.
 */
public abstract class Label {
    protected LabelRenderer renderer;

    protected Label(LabelRenderer renderer) {
        this.renderer = renderer;
    }

    public void setRenderer(LabelRenderer renderer) {
        this.renderer = renderer;
    }

    public LabelRenderer getRenderer() {
        return renderer;
    }

    public abstract String render();

    /** Encodes a code as a sequence of wide/narrow bars: true = black. Used by every renderer. */
    public static boolean[] barPattern(String code) {
        boolean[] bars = new boolean[code.length() * 8 + 4];
        int i = 0;
        bars[i++] = true;
        bars[i++] = false;
        for (char c : code.toCharArray()) {
            for (int b = 6; b >= 0; b--) {
                bars[i++] = ((c >> b) & 1) == 1;
            }
            bars[i++] = false;
        }
        bars[i++] = true;
        bars[i] = true;
        return bars;
    }
}
