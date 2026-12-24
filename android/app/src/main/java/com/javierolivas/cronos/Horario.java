package com.javierolivas.cronos;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/**
 * Cuándo suena un despertador, a partir de su hora de reloj. Sin nada de Android, para poder probarlo
 * (HorarioTest). Es la misma regla que proxima() y reprogramar() de www/datos.js: si cambia una, cambia la otra.
 */
final class Horario {
    private Horario() {}

    /** Zona con ese nombre, o null si no se conoce (TimeZone devolvería GMT sin avisar). */
    static TimeZone zone(String id) {
        if (id == null || id.length() == 0) return null;
        TimeZone z = TimeZone.getTimeZone(id);
        return z.getID().equals(id) ? z : null;
    }

    /** Próximo día de la semana marcado (0 = domingo) a las h:m, después de «after» y de «skip». 0 si no hay. */
    static long nextDay(boolean[] days, int h, int m, long skip, long after, TimeZone z) {
        Calendar c = new GregorianCalendar(z);
        c.setTimeInMillis(after);
        for (int i = 0; i < 22; i++) {
            clock(c, h, m);
            long t = c.getTimeInMillis();
            if (t > after && t > skip && days[c.get(Calendar.DAY_OF_WEEK) - 1]) return t;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return 0;
    }

    /** El mismo día y hora de reloj de «ts» en la zona «from», pero en la zona «to». */
    static long sameWall(long ts, TimeZone from, TimeZone to) {
        Calendar a = new GregorianCalendar(from);
        a.setTimeInMillis(ts);
        Calendar b = new GregorianCalendar(to);
        b.clear();
        b.set(a.get(Calendar.YEAR), a.get(Calendar.MONTH), a.get(Calendar.DAY_OF_MONTH),
            a.get(Calendar.HOUR_OF_DAY), a.get(Calendar.MINUTE), a.get(Calendar.SECOND));
        return b.getTimeInMillis();
    }

    /**
     * Hora a la que toca sonar tras cambiar la zona o el reloj. Con fecha concreta puede quedar en el pasado.
     * days = null si no se repite; date = "AAAA-MM-DD" o vacío; firedAt = última vez que sonó (para no repetirla).
     */
    static long retime(boolean[] days, String date, int h, int m, long skip, long firedAt, long now, TimeZone z) {
        if (days != null) {
            long t = nextDay(days, h, m, skip, now, z);
            if (t > 0 && Math.abs(t - firedAt) < 60000) t = nextDay(days, h, m, skip, t, z);
            return t;
        }
        Calendar c = new GregorianCalendar(z);
        if (date != null && date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            c.clear();
            c.set(Integer.parseInt(date.substring(0, 4)), Integer.parseInt(date.substring(5, 7)) - 1,
                Integer.parseInt(date.substring(8, 10)), h, m, 0);
            return c.getTimeInMillis();
        }
        c.setTimeInMillis(now);
        clock(c, h, m);
        if (c.getTimeInMillis() <= now) {
            c.add(Calendar.DAY_OF_MONTH, 1);
            clock(c, h, m);
        }
        return c.getTimeInMillis();
    }

    private static void clock(Calendar c, int h, int m) {
        c.set(Calendar.HOUR_OF_DAY, h);
        c.set(Calendar.MINUTE, m);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
    }
}
