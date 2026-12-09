package com.example.psa.backup;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

/** CSV lines as Excel reads them (CRLF, quotes doubled). */
public final class Csv {
    private Csv() {}

    /** Written first so Excel opens the file as UTF-8 (ñ, é and the like). */
    public static final char BOM = '﻿';

    public static void line(Writer out, List<String> values) throws IOException {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) out.write(',');
            String v = values.get(i) == null ? "" : values.get(i);
            if (v.indexOf(',') >= 0 || v.indexOf('"') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
                out.write('"');
                out.write(v.replace("\"", "\"\""));
                out.write('"');
            } else {
                out.write(v);
            }
        }
        out.write("\r\n");
    }
}
