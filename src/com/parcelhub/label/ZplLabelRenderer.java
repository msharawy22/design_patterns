package com.parcelhub.label;

/** PATTERN: Bridge — ConcreteImplementor: ZPL commands for Zebra thermal printers. */
public class ZplLabelRenderer implements LabelRenderer {
    private StringBuilder out;
    private int y;

    @Override
    public String getFormatName() {
        return "ZPL";
    }

    @Override
    public void begin(String title, String brandColor) {
        out = new StringBuilder("^XA\n^CI28\n^PW812\n");
        y = 30;
        out.append("^FO30,").append(y).append("^GB750,70,70^FS\n");
        out.append("^FO50,").append(y + 15).append("^A0N,45,45^FR^FH^FD").append(esc(title)).append("^FS\n");
        y += 95;
    }

    @Override
    public void section(String heading) {
        out.append("^FO30,").append(y).append("^A0N,28,28^FH^FD").append(esc(heading)).append("^FS\n");
        y += 35;
    }

    @Override
    public void field(String name, String value) {
        out.append("^FO50,").append(y).append("^A0N,24,24^FH^FD").append(esc(name)).append(": ").append(esc(value)).append("^FS\n");
        y += 30;
    }

    @Override
    public void barcode(String code) {
        y += 10;
        out.append("^FO80,").append(y).append("^BY3^BCN,120,Y,N,N^FH^FD").append(esc(code)).append("^FS\n");
        y += 170;
    }

    @Override
    public void footer(String note) {
        out.append("^FO30,").append(y).append("^GB750,2,2^FS\n");
        out.append("^FO30,").append(y + 10).append("^A0N,20,20^FB750,3,0,L^FH^FD").append(esc(note)).append("^FS\n");
        y += 70;
    }

    /** ^FH enables hex escapes; ^ (5E), ~ (7E) and _ (5F) inside field data are encoded. */
    private static String esc(String v) {
        if (v == null) return "";
        return v.replace("_", "_5F").replace("^", "_5E").replace("~", "_7E").replace("\n", " ");
    }

    @Override
    public String end() {
        out.append("^XZ\n");
        return out.toString();
    }
}
