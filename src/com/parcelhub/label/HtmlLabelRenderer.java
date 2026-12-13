package com.parcelhub.label;

/** PATTERN: Bridge — ConcreteImplementor: printable A6 HTML label (renders in the GUI preview). */
public class HtmlLabelRenderer implements LabelRenderer {
    private StringBuilder out;

    @Override
    public String getFormatName() {
        return "HTML";
    }

    @Override
    public void begin(String title, String brandColor) {
        out = new StringBuilder();
        out.append("<html><body style='font-family:SansSerif; margin:6px'>")
                .append("<table width='420' cellspacing='0' cellpadding='6' border='1' bordercolor='#222222'>")
                .append("<tr><td bgcolor='").append(brandColor).append("'><font color='white' size='5'><b>")
                .append(escape(title)).append("</b></font></td></tr><tr><td>");
    }

    @Override
    public void section(String heading) {
        out.append("<p style='margin-top:6px'><font size='2' color='#555555'><b>").append(escape(heading)).append("</b></font><br>");
    }

    @Override
    public void field(String name, String value) {
        out.append("<font size='3'><b>").append(escape(name)).append(":</b> ").append(escape(value)).append("</font><br>");
    }

    @Override
    public void barcode(String code) {
        out.append("<br><table cellspacing='0' cellpadding='0' border='0'><tr>");
        for (boolean b : Label.barPattern(code)) {
            out.append("<td width='3' height='48' bgcolor='").append(b ? "#000000" : "#FFFFFF").append("'></td>");
        }
        out.append("</tr></table><font face='Monospaced' size='4'><b>").append(escape(code)).append("</b></font><br>");
    }

    @Override
    public void footer(String note) {
        out.append("</td></tr><tr><td bgcolor='#F2F2F2'><font size='2'>").append(escape(note)).append("</font>");
    }

    @Override
    public String end() {
        out.append("</td></tr></table></body></html>");
        return out.toString();
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
