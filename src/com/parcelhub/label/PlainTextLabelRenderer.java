package com.parcelhub.label;

/** PATTERN: Bridge — ConcreteImplementor: monospace text slip. */
public class PlainTextLabelRenderer implements LabelRenderer {
    private static final int WIDTH = 56;
    private StringBuilder out;

    @Override
    public String getFormatName() {
        return "Text";
    }

    @Override
    public void begin(String title, String brandColor) {
        out = new StringBuilder();
        line('=');
        out.append(center(title)).append('\n');
        line('=');
    }

    @Override
    public void section(String heading) {
        out.append('\n').append("[ ").append(heading).append(" ]").append('\n');
    }

    @Override
    public void field(String name, String value) {
        out.append(String.format("  %-10s %s%n", name + ":", value));
    }

    @Override
    public void barcode(String code) {
        out.append('\n');
        StringBuilder bars = new StringBuilder();
        for (boolean b : Label.barPattern(code)) bars.append(b ? '|' : ' ');
        String s = bars.length() > WIDTH ? bars.substring(0, WIDTH) : bars.toString();
        out.append(center(s)).append('\n').append(center(s)).append('\n').append(center(code)).append('\n');
    }

    @Override
    public void footer(String note) {
        out.append('\n');
        line('-');
        out.append(note).append('\n');
    }

    @Override
    public String end() {
        line('=');
        return out.toString();
    }

    private void line(char c) {
        for (int i = 0; i < WIDTH; i++) out.append(c);
        out.append('\n');
    }

    private String center(String s) {
        int pad = Math.max(0, (WIDTH - s.length()) / 2);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < pad; i++) b.append(' ');
        return b.append(s).toString();
    }
}
