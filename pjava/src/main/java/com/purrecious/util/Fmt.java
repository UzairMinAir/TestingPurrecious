package com.purrecious.util;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Locale;

/** EL functions used in the JSPs, e.g. ${f:money(b.totalAmount)}  (declared in WEB-INF/tlds/f.tld). */
public final class Fmt {
    private Fmt() {}
    private static final Locale L = Locale.ENGLISH;

    public static String h(Object o) {
        if (o == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char ch : o.toString().toCharArray()) {
            switch (ch) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(ch);
            }
        }
        return sb.toString();
    }

    public static String money(Object o) { return "RM " + new DecimalFormat("#,##0.00").format(o == null ? 0 : ((Number) o).doubleValue()); }
    public static String date(Object o)     { return fmt(o, "dd MMM yyyy"); }
    public static String dateLong(Object o) { return fmt(o, "dd MMMM yyyy"); }
    public static String dateIso(Object o)  { return fmt(o, "yyyy-MM-dd"); }
    public static String time(Object o)     { return fmt(o, "h:mm a"); }
    public static String timeInput(Object o){ return o == null ? "" : fmt(o, "HH:mm"); }
    public static String datetime(Object o) { return fmt(o, "dd MMM yyyy, h:mm a"); }

    private static String fmt(Object o, String p) {
        if (o == null) return "—";
        if (o instanceof java.util.Date) return new SimpleDateFormat(p, L).format((java.util.Date) o);
        return o.toString();
    }

    /** id("BK", 101) -> BK101, id("SCH", 3) -> SCH003 */
    public static String id(String prefix, Object n) {
        String s = String.valueOf(n == null ? 0 : ((Number) n).longValue());
        while (s.length() < 3) s = "0" + s;
        return prefix + s;
    }

    public static String badge(Object status) {
        String s = status == null ? "" : status.toString(), cls;
        switch (s) {
            case "Confirmed": case "Paid": case "Up to date": cls = "green"; break;
            case "Completed": cls = "blue"; break;
            case "Pending": case "Overdue": case "Refund Pending": cls = "yellow"; break;
            case "Cancelled": cls = "red"; break;
            default: cls = "grey";
        }
        return "<span class=\"badge " + cls + "\">" + h(s) + "</span>";
    }

    public static String firstWord(Object o) { return o == null ? "" : o.toString().trim().split("\\s+")[0]; }
    public static String initial(Object o)   { return o == null || o.toString().isEmpty() ? "?" : o.toString().substring(0, 1).toUpperCase(); }
}
