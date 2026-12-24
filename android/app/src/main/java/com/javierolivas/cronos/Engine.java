package com.javierolivas.cronos;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Lógica nativa: mantiene al día las notificaciones, las alarmas exactas y el widget
 * a partir del estado que manda la app (cronómetros, temporizadores y secuencias).
 */
final class Engine {
    static final String ACTION_ALARM = "com.javierolivas.cronos.ALARM";
    private Engine() {}

    static JSONArray items(JSONObject state) {
        JSONArray a = state.optJSONArray("items");
        if (a == null) {
            a = new JSONArray();
            try { state.put("items", a); } catch (JSONException ignored) {}
        }
        return a;
    }

    static JSONObject settings(JSONObject state) {
        JSONObject s = state.optJSONObject("settings");
        return s != null ? s : new JSONObject();
    }

    static JSONObject find(JSONArray items, String key) {
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it != null && key.equals(it.optString("key"))) return it;
        }
        return null;
    }

    /** Elementos que se muestran (no terminados). Las alarmas solo cuando están pospuestas. */
    static List<JSONObject> visible(JSONArray items) {
        List<JSONObject> out = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null || it.optBoolean("done")) continue;
            if ("a".equals(it.optString("kind")) && !it.optBoolean("snoozed")) continue;
            out.add(it);
        }
        return out;
    }

    /* ---------- Alarmas (despertador) ---------- */

    /** Próxima vez que suena una alarma que se repite, después de «after». 0 si no se repite. */
    static long nextOccurrence(JSONObject it, long after) {
        boolean[] days = days(it);
        return days == null ? 0
            : Horario.nextDay(days, it.optInt("h"), it.optInt("m"), it.optLong("skip"), after, TimeZone.getDefault());
    }

    /** Días en que se repite (0 = domingo), o null si es de una sola vez. */
    private static boolean[] days(JSONObject it) {
        JSONArray days = it.optJSONArray("days");
        if (days == null || days.length() == 0) return null;
        boolean[] on = new boolean[7];
        for (int i = 0; i < days.length(); i++) {
            int d = days.optInt(i, -1);
            if (d >= 0 && d < 7) on[d] = true;
        }
        return on;
    }

    /**
     * Un despertador va con la hora del reloj, no con un instante fijo. Si el móvil ha cambiado de zona desde que
     * se calcularon (o se ha cambiado el reloj, «clock»), se vuelve a calcular cuándo suena cada uno.
     */
    static boolean retime(JSONObject st, JSONArray items, long now, boolean clock) {
        TimeZone to = TimeZone.getDefault();
        String old = st.optString("tz");
        boolean moved = !old.equals(to.getID());
        if (!moved && !clock) return false;
        try {
            st.put("tz", to.getID());
            TimeZone from = moved ? Horario.zone(old) : null;
            boolean zone = old.length() > 0 && moved && (from == null || !from.hasSameRules(to));
            if (!zone && !clock) return true;
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null || !"a".equals(it.optString("kind"))) continue;
                long skip = it.optLong("skip");
                if (zone && from != null && skip > 0) it.put("skip", Horario.sameWall(skip, from, to));
                long end = it.optLong("end");
                if (!it.optBoolean("running") || it.optBoolean("snoozed") || end <= 0) continue;
                // La que está a punto de sonar, o llega un poco tarde, se deja sonar.
                if (end <= now && (!zone || now - end < 10 * 60000L)) continue;
                boolean[] days = days(it);
                if (!zone && days == null) continue;
                if (days == null && !it.has("date")) {
                    // Guardada por una versión anterior: no se sabe si tenía fecha, así que conserva su día.
                    if (from != null) it.put("end", Horario.sameWall(end, from, to));
                    continue;
                }
                long t = Horario.retime(days, it.optString("date"), it.optInt("h"), it.optInt("m"),
                    it.optLong("skip"), it.optLong("firedAt"), now, to);
                if (t > 0) it.put("end", t);
            }
        } catch (JSONException ignored) {}
        return true;
    }

    static boolean canSnooze(JSONObject it) {
        int max = it.optInt("snoozeMax", 3);
        return it.optBoolean("snoozeOn", true) && (max <= 0 || it.optInt("snoozeN") < max);
    }

    /** La alarma acaba de sonar: se programa la siguiente (o se apaga si era de una vez). */
    static void fireAlarm(JSONObject it, long now) throws JSONException {
        if (!it.optBoolean("snoozed")) it.put("snoozeN", 0);
        it.put("snoozed", false);
        it.put("firedAt", now);
        long next = nextOccurrence(it, now + 1000);
        if (next > 0) it.put("end", next);
        else finish(it, now);
    }

    /** Apunta una acción para que la app (JavaScript) la aplique al abrirse. */
    static void queue(Context c, String key, String act, long ts) {
        try {
            JSONObject a = new JSONObject();
            a.put("key", key);
            a.put("act", act);
            a.put("ts", ts);
            // Para que la app sepa si el móvil estaba en otra zona al pasar esto.
            a.put("off", TimeZone.getDefault().getOffset(ts) / 60000);
            Store.queue(c, a);
        } catch (JSONException ignored) {}
    }

    static void refresh(Context c) {
        refresh(c, false, false);
    }

    /** Pone al día todo. afterBoot = el móvil se acaba de encender; clock = han cambiado el reloj. */
    static synchronized void refresh(Context c, boolean afterBoot, boolean clock) {
        JSONObject st = Store.state(c);
        JSONArray items = items(st);
        long now = System.currentTimeMillis();
        boolean changed = retime(st, items, now, clock);
        if (catchUp(c, items, now, afterBoot) || changed) Store.saveState(c, st);
        Notifs.postActive(c, items);
        schedule(c, items);
        CronosWidget.update(c, items);
    }

    /** Avanza los temporizadores/secuencias cuyo final ya pasó (p. ej. con el móvil apagado). */
    static boolean catchUp(Context c, JSONArray items, long now, boolean notifyMissed) {
        boolean changed = false;
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null || !it.optBoolean("running")) continue;
            long end = it.optLong("end");
            if (end <= 0 || end > now) continue;
            String kind = it.optString("kind");
            // Una alarma que llega un poco tarde (Android a veces la retrasa) se deja sonar.
            if ("a".equals(kind) && now - end < 10 * 60000L) continue;
            changed = true;
            try {
                if ("a".equals(kind)) {
                    fireAlarm(it, now);
                    queue(c, it.optString("key"), "fired", now);
                    if (notifyMissed) Notifs.info(c, it, "La alarma de las " + Fmt.hhmm(end) + " no sonó: el móvil estaba apagado");
                } else if ("t".equals(kind)) {
                    long dur = Math.max(1000, it.optLong("dur"));
                    if (it.optBoolean("rep")) {
                        while (end <= now) end += dur;
                        it.put("end", end);
                    } else {
                        finish(it, end);
                        if (notifyMissed) Notifs.info(c, it, "Terminó a las " + Fmt.hhmm(end) + " (con el móvil apagado)");
                    }
                } else if ("g".equals(kind)) {
                    boolean fin = false;
                    while (!fin && it.optBoolean("running") && it.optLong("end") <= now) fin = advanceSeq(it);
                    if (fin && notifyMissed) Notifs.info(c, it, "Secuencia completada a las " + Fmt.hhmm(it.optLong("doneAt")));
                }
            } catch (JSONException ignored) {}
        }
        return changed;
    }

    static void finish(JSONObject it, long at) throws JSONException {
        it.put("running", false);
        it.put("done", true);
        it.put("doneAt", at);
        it.put("end", 0);
    }

    /** Pasa al siguiente paso de una secuencia. Devuelve true si la secuencia ha terminado. */
    static boolean advanceSeq(JSONObject it) throws JSONException {
        JSONArray steps = it.optJSONArray("steps");
        if (steps == null || steps.length() == 0) {
            finish(it, System.currentTimeMillis());
            return true;
        }
        long end = it.optLong("end");
        int si = it.optInt("si") + 1;
        int ri = it.optInt("ri");
        if (si >= steps.length()) {
            si = 0;
            ri++;
            int rounds = it.optInt("rounds");
            if (rounds > 0 && ri >= rounds) {
                it.put("si", 0);
                it.put("ri", 0);
                finish(it, end);
                return true;
            }
        }
        it.put("si", si);
        it.put("ri", ri);
        it.put("end", end + Math.max(1000, steps.optJSONObject(si).optLong("dur")));
        return false;
    }

    static long stepDur(JSONObject it) {
        JSONArray steps = it.optJSONArray("steps");
        if (steps == null || steps.length() == 0) return 1000;
        JSONObject s = steps.optJSONObject(Math.min(it.optInt("si"), steps.length() - 1));
        return s == null ? 1000 : Math.max(1000, s.optLong("dur"));
    }

    static String stepName(JSONObject it) {
        JSONArray steps = it.optJSONArray("steps");
        if (steps == null || steps.length() == 0) return "";
        JSONObject s = steps.optJSONObject(Math.min(it.optInt("si"), steps.length() - 1));
        return s == null ? "" : s.optString("name");
    }

    /** Aplica una acción hecha desde una notificación o la pantalla de alarma. */
    static void applyAction(JSONObject it, String act, long now) throws JSONException {
        String kind = it.optString("kind");
        boolean running = it.optBoolean("running");
        boolean done = it.optBoolean("done");
        if ("c".equals(kind)) {
            // «lap» no cambia el tiempo: solo se apunta para que la app guarde la vuelta.
            if ("plus10".equals(act) || "minus10".equals(act)) {
                long d = "plus10".equals(act) ? 10000 : -10000;
                if (running) {
                    long shown = Math.max(0, now - it.optLong("start") + d);
                    it.put("start", now - shown);
                } else {
                    it.put("elapsed", Math.max(0, it.optLong("elapsed") + d));
                }
            }
            if ("toggle".equals(act)) {
                if (running) {
                    it.put("elapsed", Math.max(0, now - it.optLong("start")));
                    it.put("running", false);
                } else {
                    it.put("start", now - it.optLong("elapsed"));
                    it.put("running", true);
                }
            }
        } else if ("t".equals(kind)) {
            long dur = Math.max(1000, it.optLong("dur"));
            if ("toggle".equals(act)) {
                if (done) {
                    it.put("end", now + dur);
                    it.put("running", true);
                    it.put("done", false);
                } else if (running) {
                    it.put("left", Math.max(1000, it.optLong("end") - now));
                    it.put("end", 0);
                    it.put("running", false);
                } else {
                    it.put("end", now + Math.max(1000, it.optLong("left", dur)));
                    it.put("running", true);
                }
            } else if ("plus1".equals(act) || "snooze".equals(act)) {
                if (done || "snooze".equals(act)) {
                    it.put("end", now + 60000);
                    it.put("running", true);
                    it.put("done", false);
                } else if (running) {
                    it.put("end", it.optLong("end") + 60000);
                } else {
                    it.put("left", it.optLong("left", dur) + 60000);
                }
            }
        } else if ("a".equals(kind)) {
            if ("snooze".equals(act)) {
                it.put("snoozeN", it.optInt("snoozeN") + 1);
                it.put("snoozed", true);
                it.put("running", true);
                it.put("done", false);
                it.put("end", now + Math.max(1, it.optInt("snoozeMin", 5)) * 60000L);
            } else if ("dismiss".equals(act)) {
                boolean wasSnoozed = it.optBoolean("snoozed");
                it.put("snoozed", false);
                it.put("snoozeN", 0);
                if (wasSnoozed) {
                    long next = nextOccurrence(it, now);
                    if (next > 0) it.put("end", next);
                    else finish(it, now);
                }
            }
        } else if ("g".equals(kind)) {
            if ("toggle".equals(act)) {
                if (done) {
                    it.put("si", 0);
                    it.put("ri", 0);
                    it.put("done", false);
                    it.put("running", true);
                    it.put("end", now + stepDur(it));
                } else if (running) {
                    it.put("left", Math.max(1000, it.optLong("end") - now));
                    it.put("end", 0);
                    it.put("running", false);
                } else {
                    it.put("end", now + Math.max(1000, it.optLong("left", stepDur(it))));
                    it.put("running", true);
                }
            } else if ("skip".equals(act) && !done) {
                it.put("end", now);
                boolean fin = advanceSeq(it);
                if (!fin && !running) {
                    it.put("left", Math.max(1000, it.optLong("end") - now));
                    it.put("end", 0);
                    it.put("running", false);
                } else if (!fin) {
                    it.put("running", true);
                }
            }
        }
    }

    static PendingIntent alarmIntent(Context c, String key) {
        Intent i = new Intent(c, AlarmReceiver.class)
            .setAction(ACTION_ALARM)
            .setData(Uri.parse("cronos://alarm/" + Uri.encode(key)))
            .putExtra("key", key);
        return PendingIntent.getBroadcast(c, key.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Programa una alarma exacta por cada temporizador o secuencia en marcha. */
    static void schedule(Context c, JSONArray items) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Set<String> before = Store.getSet(c, "alarms");
        Set<String> now = new HashSet<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null || it.optBoolean("done")) continue;
            String kind = it.optString("kind");
            if ("c".equals(kind) || !it.optBoolean("running")) continue;
            long end = it.optLong("end");
            if (end <= 0) continue;
            String key = it.optString("key");
            PendingIntent pi = alarmIntent(c, key);
            try {
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(end, Notifs.openApp(c)), pi);
            } catch (SecurityException e) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pi);
            }
            now.add(key);
        }
        for (String key : before) {
            if (!now.contains(key)) am.cancel(alarmIntent(c, key));
        }
        Store.putSet(c, "alarms", now);
    }
}
