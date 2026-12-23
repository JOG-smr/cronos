package com.javierolivas.cronos;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.json.JSONObject;

/** Notificaciones: las fijas con el tiempo en directo, la de alarma y los avisos. */
final class Notifs {
    static final String CH_ACTIVE = "activos";
    static final String CH_ALARM = "alarma";
    static final String CH_STEP = "pasos";
    static final String CH_INFO = "avisos";
    static final String GROUP = "com.javierolivas.cronos.ACTIVOS";
    static final String ACTION = "com.javierolivas.cronos.ACCION";
    static final int SUMMARY_ID = 1;
    static final int ALARM_ID = 2;
    static final int STEP_ID = 3;
    static final int RED = 0xFFE8402A;

    private Notifs() {}

    static NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    static void channels(Context c) {
        NotificationManager nm = nm(c);
        if (nm == null) return;
        NotificationChannel active = new NotificationChannel(CH_ACTIVE, "Cronómetros y temporizadores en marcha", NotificationManager.IMPORTANCE_LOW);
        active.setShowBadge(false);
        active.setSound(null, null);
        active.enableVibration(false);
        active.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

        NotificationChannel alarm = new NotificationChannel(CH_ALARM, "Alarmas de los temporizadores", NotificationManager.IMPORTANCE_HIGH);
        alarm.setSound(null, null);
        alarm.enableVibration(false);
        alarm.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

        NotificationChannel step = new NotificationChannel(CH_STEP, "Cambios de paso en las secuencias", NotificationManager.IMPORTANCE_HIGH);
        step.setSound(null, null);
        step.enableVibration(false);
        step.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

        NotificationChannel info = new NotificationChannel(CH_INFO, "Avisos", NotificationManager.IMPORTANCE_DEFAULT);
        info.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

        nm.createNotificationChannels(Arrays.asList(active, alarm, step, info));
    }

    static int idFor(String key) {
        return 1000 + (key.hashCode() & 0x0FFFFFFF);
    }

    static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent action(Context c, String key, String act) {
        Intent i = new Intent(c, ActionReceiver.class)
            .setAction(ACTION)
            .setData(Uri.parse("cronos://accion/" + act + "/" + Uri.encode(key)))
            .putExtra("key", key)
            .putExtra("act", act);
        return PendingIntent.getBroadcast(c, (act + key).hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * Android 16+: «notificación en directo» (Live Update). Sale como chip en la barra de estado y
     * en la pantalla de bloqueo (en los móviles que lo admiten). Para que Android la acepte no puede
     * llevar vista propia ni ser de color entero.
     */
    static void live(Notification.Builder b) {
        if (Build.VERSION.SDK_INT < 36) return;
        android.os.Bundle x = new android.os.Bundle();
        x.putBoolean("android.requestPromotedOngoing", true); // Notification.EXTRA_REQUEST_PROMOTED_ONGOING
        b.addExtras(x);
    }

    /** Icono de cada tipo: cronómetro, reloj de arena (temporizador), lista (secuencia) y campana (alarma). */
    private static int iconFor(String kind) {
        if ("a".equals(kind)) return R.drawable.ic_stat_alarma;
        if ("t".equals(kind)) return R.drawable.ic_stat_temporizador;
        if ("g".equals(kind)) return R.drawable.ic_stat_secuencia;
        return R.drawable.ic_stat_cronos;
    }

    private static String kindName(String kind) {
        if ("a".equals(kind)) return "Alarma";
        if ("t".equals(kind)) return "Temporizador";
        if ("g".equals(kind)) return "Secuencia";
        return "Cronómetro";
    }

    /**
     * Pone el icono del tipo. Algunos móviles (Samsung) enseñan el icono de la app en vez del pequeño,
     * así que va también en grande, en un círculo con el color del elemento, y con el tipo en la cabecera.
     */
    private static Notification.Builder typed(Context c, Notification.Builder b, String kind, int color) {
        b.setSmallIcon(iconFor(kind)).setSubText(kindName(kind));
        Drawable d = c.getDrawable(iconFor(kind));
        if (d != null) {
            int size = Math.round(48 * c.getResources().getDisplayMetrics().density), in = size / 5;
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bmp);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(color);
            cv.drawCircle(size / 2f, size / 2f, size / 2f, p);
            d.setBounds(in, in, size - in, size - in);
            d.draw(cv);
            b.setLargeIcon(bmp);
        }
        return b;
    }

    private static Notification.Action button(Context c, String label, PendingIntent pi) {
        return new Notification.Action.Builder(Icon.createWithResource(c, R.drawable.ic_stat_cronos), label, pi).build();
    }

    /** Una notificación fija por cada elemento en marcha, agrupadas bajo un resumen. */
    static void postActive(Context c, org.json.JSONArray items) {
        NotificationManager nm = nm(c);
        if (nm == null) return;
        channels(c);
        List<JSONObject> list = Engine.visible(items);
        Set<String> before = Store.getSet(c, "notifs");
        Set<String> now = new HashSet<>();
        long t = System.currentTimeMillis();
        int index = 0;
        Notification.InboxStyle inbox = new Notification.InboxStyle();
        for (JSONObject it : list) {
            String key = it.optString("key");
            nm.notify(idFor(key), build(c, it, index++, t));
            now.add(key);
            inbox.addLine(it.optString("name") + " · " + summaryLine(it, t));
        }
        if (!list.isEmpty()) {
            int n = list.size();
            Notification summary = new Notification.Builder(c, CH_ACTIVE)
                .setSmallIcon(R.drawable.ic_stat_cronos)
                .setColor(RED)
                .setContentTitle(n == 1 ? "1 en marcha" : n + " en marcha")
                .setContentText(list.get(0).optString("name") + (n > 1 ? " y " + (n - 1) + " más" : ""))
                .setStyle(inbox)
                .setGroup(GROUP)
                .setGroupSummary(true)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(c))
                .build();
            nm.notify(SUMMARY_ID, summary);
        } else {
            nm.cancel(SUMMARY_ID);
        }
        for (String key : before) {
            if (!now.contains(key)) nm.cancel(idFor(key));
        }
        Store.putSet(c, "notifs", now);
    }

    private static String summaryLine(JSONObject it, long now) {
        String kind = it.optString("kind");
        boolean running = it.optBoolean("running");
        if ("a".equals(kind)) return "pospuesta hasta las " + Fmt.hhmm(it.optLong("end"));
        if ("c".equals(kind)) return running ? "en marcha" : "en pausa " + Fmt.clock(it.optLong("elapsed"));
        long left = running ? it.optLong("end") - now : it.optLong("left");
        String base = "g".equals(kind) ? Engine.stepName(it) + " " : "";
        return base + (running ? "termina a las " + Fmt.hhmm(it.optLong("end")) : "en pausa " + Fmt.countdown(left));
    }

    private static Notification build(Context c, JSONObject it, int index, long now) {
        String key = it.optString("key");
        String kind = it.optString("kind");
        boolean running = it.optBoolean("running");
        Notification.Builder b = typed(c, new Notification.Builder(c, CH_ACTIVE), kind, Fmt.color(it.optString("color")))
            .setColor(Fmt.color(it.optString("color")))
            .setContentTitle(it.optString("name"))
            .setGroup(GROUP)
            .setSortKey(String.format(Locale.ROOT, "%03d", index))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory("stopwatch")
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(c));
        if ("a".equals(kind)) {
            b.setCategory(Notification.CATEGORY_ALARM)
                .setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true).setWhen(it.optLong("end"))
                .setContentText("Alarma de las " + it.optString("label") + " pospuesta · suena a las " + Fmt.hhmm(it.optLong("end")));
            b.addAction(button(c, "Descartar", action(c, key, "dismiss")));
            live(b);
        } else if ("c".equals(kind)) {
            if (running) {
                b.setUsesChronometer(true).setShowWhen(true).setWhen(it.optLong("start")).setContentText("En marcha");
            } else {
                b.setShowWhen(false).setContentText("En pausa · " + Fmt.clock(it.optLong("elapsed")));
            }
            if (Build.VERSION.SDK_INT >= 36) {
                // En directo (pantalla de bloqueo) no admite vista propia y solo caben 3 botones:
                // en marcha, Pausar · Vuelta · +10 s; en pausa, Reanudar · −10 s · +10 s.
                b.addAction(button(c, running ? "Pausar" : "Reanudar", action(c, key, "toggle")));
                if (running) b.addAction(button(c, "Vuelta", action(c, key, "lap")));
                else b.addAction(button(c, "−10 s", action(c, key, "minus10")));
                b.addAction(button(c, "+10 s", action(c, key, "plus10")));
                live(b);
                return b.build();
            }
            // Android 15 o anterior: desplegada con tiempo grande + Pausar, Vuelta, −10 s y +10 s.
            RemoteViews big = new RemoteViews(c.getPackageName(), R.layout.notif_chrono);
            big.setTextViewText(R.id.n_title, it.optString("name"));
            long shown = running ? now - it.optLong("start") : it.optLong("elapsed");
            big.setChronometer(R.id.n_chr, SystemClock.elapsedRealtime() - Math.max(0, shown), null, running);
            big.setTextViewText(R.id.n_toggle, running ? "Pausar" : "Reanudar");
            big.setOnClickPendingIntent(R.id.n_toggle, action(c, key, "toggle"));
            big.setViewVisibility(R.id.n_lap, running ? View.VISIBLE : View.GONE);
            big.setOnClickPendingIntent(R.id.n_lap, action(c, key, "lap"));
            big.setOnClickPendingIntent(R.id.n_minus, action(c, key, "minus10"));
            big.setOnClickPendingIntent(R.id.n_plus, action(c, key, "plus10"));
            b.setStyle(new Notification.DecoratedCustomViewStyle()).setCustomBigContentView(big);
        } else {
            String text;
            if ("t".equals(kind)) {
                text = Fmt.dur(it.optLong("dur")) + (it.optBoolean("rep") ? " · se repite" : "");
            } else {
                int rounds = it.optInt("rounds");
                text = Engine.stepName(it) + " · ronda " + (it.optInt("ri") + 1) + (rounds > 0 ? " de " + rounds : "");
            }
            if (running) {
                b.setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true).setWhen(it.optLong("end")).setContentText(text);
            } else {
                b.setShowWhen(false).setContentText("En pausa · " + Fmt.countdown(it.optLong("left")) + " · " + text);
            }
            b.addAction(button(c, running ? "Pausar" : "Reanudar", action(c, key, "toggle")));
            if ("t".equals(kind)) b.addAction(button(c, "+1 min", action(c, key, "plus1")));
            else b.addAction(button(c, "Siguiente paso", action(c, key, "skip")));
            live(b);
        }
        return b.build();
    }

    /** Pantalla de alarma (AlarmActivity) con los datos del aviso. */
    static Intent alarmIntent(Context c, String key, String kind, String name, String color, String msg, boolean snooze, int snoozeMin) {
        return new Intent(c, AlarmActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            .putExtra("key", key).putExtra("kind", kind).putExtra("name", name)
            .putExtra("color", color).putExtra("msg", msg)
            .putExtra("snooze", snooze).putExtra("snoozeMin", snoozeMin);
    }

    /** Notificación de la alarma sonando (con pantalla completa sobre el bloqueo). */
    static Notification alarm(Context c, String key, String kind, String name, String color, String msg, boolean snooze, int snoozeMin) {
        Intent full = alarmIntent(c, key, kind, name, color, msg, snooze, snoozeMin);
        PendingIntent fullPi = PendingIntent.getActivity(c, 11, full, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = typed(c, new Notification.Builder(c, CH_ALARM), kind, Fmt.color(color))
            .setColor(Fmt.color(color))
            .setContentTitle(name)
            .setContentText(msg)
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullPi, true)
            .setContentIntent(fullPi);
        if ("a".equals(kind)) {
            b.addAction(button(c, "Descartar", action(c, key, "dismiss")));
            if (snooze) b.addAction(button(c, "Posponer " + snoozeMin + " min", action(c, key, "snooze")));
        } else {
            b.addAction(button(c, "Parar", AlarmService.stopIntent(c)));
            if ("t".equals(kind)) b.addAction(button(c, "+1 min", action(c, key, "snooze")));
        }
        live(b);
        return b.build();
    }

    /** Aviso corto al cambiar de paso en una secuencia. */
    static Notification step(Context c, String name, String color, String msg) {
        return typed(c, new Notification.Builder(c, CH_STEP), "g", Fmt.color(color))
            .setColor(Fmt.color(color))
            .setContentTitle(name)
            .setContentText(msg)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setTimeoutAfter(6000)
            .setContentIntent(openApp(c))
            .build();
    }

    static void info(Context c, JSONObject it, String msg) {
        NotificationManager nm = nm(c);
        if (nm == null) return;
        channels(c);
        Notification n = typed(c, new Notification.Builder(c, CH_INFO), it.optString("kind"), Fmt.color(it.optString("color")))
            .setColor(Fmt.color(it.optString("color")))
            .setContentTitle(it.optString("name"))
            .setContentText(msg)
            .setAutoCancel(true)
            .setContentIntent(openApp(c))
            .build();
        nm.notify(idFor("info:" + it.optString("key")), n);
    }
}
