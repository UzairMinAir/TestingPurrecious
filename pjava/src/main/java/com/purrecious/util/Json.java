package com.purrecious.util;

import java.util.List;
import java.util.Map;

/** Minimal JSON writer so JSPs can hand data to JavaScript. */
public final class Json {
    private Json() {}

    public static String of(List<Map<String, Object>> rows) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append('{');
            int n = 0;
            for (Map.Entry<String, Object> e : rows.get(i).entrySet()) {
                if (n++ > 0) sb.append(',');
                str(sb, e.getKey()); sb.append(':'); val(sb, e.getValue());
            }
            sb.append('}');
        }
        return sb.append(']').toString();
    }

    private static void val(StringBuilder sb, Object v) {
        if (v == null) sb.append("null");
        else if (v instanceof Number || v instanceof Boolean) sb.append(v);
        else if (v instanceof java.sql.Date) str(sb, v.toString());      // yyyy-MM-dd
        else if (v instanceof java.sql.Time) str(sb, v.toString());      // HH:mm:ss
        else str(sb, v.toString());
    }

    private static void str(StringBuilder sb, String s) {
        sb.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': break;
                case '<': sb.append("\\u003c"); break;   // keeps </script> safe
                case '>': sb.append("\\u003e"); break;
                case '&': sb.append("\\u0026"); break;
                default: sb.append(c);
            }
        }
        sb.append('"');
    }
}
