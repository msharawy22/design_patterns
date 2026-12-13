package com.parcelhub.label;

/**
 * PATTERN: Bridge (Structural) — Implementor.
 * Low-level drawing primitives for one output format (plain text, HTML, ZPL thermal printer).
 */
public interface LabelRenderer {
    String getFormatName();

    void begin(String title, String brandColor);

    void section(String heading);

    void field(String name, String value);

    void barcode(String code);

    void footer(String note);

    String end();
}
