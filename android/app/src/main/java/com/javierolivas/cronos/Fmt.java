package com.javierolivas.cronos;

import android.graphics.Color;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Fmt {
    private Fmt() {}

    /** 1:02:03 */
    static String clock(long ms) {
        long s = Math.max(0, ms) / 1000;
        return String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    /** Cuenta atrás: 4:59 o 1:04:59 */
    static String countdown(long ms) {
        long s = (Math.max(0, ms) + 999) / 1000;
        long h = s / 3600, m = (s % 3600) / 60, ss = s % 60;
        return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, ss) : String.format(Locale.ROOT, "%d:%02d", m, ss);
    }

    /** 30 s, 5 min, 1 h 30 min */
    static String dur(long ms) {
        long s = Math.round(ms / 1000.0);
        if (s < 60) return s + " s";
        long m = s / 60, h = m / 60;
        if (s % 60 != 0 && h == 0) return m + ":" + String.format(Locale.ROOT, "%02d", s % 60) + " min";
        if (h > 0) return h + " h" + (m % 60 > 0 ? " " + (m % 60) + " min" : "");
        return m + " min";
    }

    /** Formato de hora elegido en Ajustes (lo rellena Store.state). */
    static volatile boolean h12;

    static String hhmm(long ts) {
        return new SimpleDateFormat(h12 ? "h:mm a" : "HH:mm", new Locale("es", "ES")).format(new Date(ts));
    }

    static int color(String hex) {
        try {
            return Color.parseColor(hex);
        } catch (Exception e) {
            return 0xFFE8402A;
        }
    }
}
