package com.javierolivas.cronos;

import android.app.Notification;
import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import org.json.JSONObject;

/** Hace sonar y vibrar la alarma aunque la app esté cerrada y el móvil bloqueado. */
public class AlarmService extends Service {
    static final String START = "com.javierolivas.cronos.ALARM_START";
    static final String STOP = "com.javierolivas.cronos.ALARM_STOP";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private boolean ringing;
    private Runnable crescendo;
    private String curKey, curKind;
    private boolean curSnooze;

    static void start(Context c, JSONObject it, String mode, String msg) {
        Intent i = new Intent(c, AlarmService.class).setAction(START)
            .putExtra("key", it.optString("key"))
            .putExtra("kind", it.optString("kind"))
            .putExtra("name", it.optString("name"))
            .putExtra("color", it.optString("color"))
            .putExtra("sound", it.optString("sound"))
            .putExtra("mode", mode)
            .putExtra("msg", msg)
            .putExtra("vib", it.optBoolean("vib", true))
            .putExtra("label", it.optString("label"))
            .putExtra("snooze", "a".equals(it.optString("kind")) && Engine.canSnooze(it))
            .putExtra("snoozeMin", it.optInt("snoozeMin", 5));
        if (it.has("vol")) i.putExtra("vol", it.optInt("vol", 100));
        if (it.has("cresc")) i.putExtra("cresc", it.optBoolean("cresc"));
        try {
            c.startForegroundService(i);
        } catch (Exception e) {
            // Si Android no deja arrancar el servicio, al menos se ve el aviso.
            Notifs.info(c, it, msg);
        }
    }

    static void stop(Context c) {
        try {
            c.startService(new Intent(c, AlarmService.class).setAction(STOP));
        } catch (Exception ignored) {}
    }

    static PendingIntent stopIntent(Context c) {
        Intent i = new Intent(c, AlarmService.class).setAction(STOP);
        return PendingIntent.getService(c, 12, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || STOP.equals(intent.getAction())) {
            finishAlarm();
            return START_NOT_STICKY;
        }
        JSONObject set = Engine.settings(Store.state(this));
        boolean snd = set.optBoolean("snd", true);
        boolean vib = set.optBoolean("vib", true);
        int vol = set.optInt("vol", 100);
        int vibPct = set.optInt("vibPct", 80);
        boolean cresc = set.optBoolean("cresc", false);
        int ringMin = Math.max(1, set.optInt("ringMin", 1));
        String sound = intent.getStringExtra("sound");
        if (sound == null || sound.length() == 0) sound = set.optString("sound", "");

        String key = intent.getStringExtra("key");
        String kind = intent.getStringExtra("kind");
        String name = intent.getStringExtra("name");
        String color = intent.getStringExtra("color");
        String msg = intent.getStringExtra("msg");
        boolean full = "full".equals(intent.getStringExtra("mode"));
        boolean isAlarm = "a".equals(kind);
        boolean snooze = intent.getBooleanExtra("snooze", false);
        int snoozeMin = intent.getIntExtra("snoozeMin", 5);
        if (isAlarm) {
            // El despertador siempre suena; la vibración la decide cada alarma.
            snd = true;
            vib = intent.getBooleanExtra("vib", true);
            if (intent.hasExtra("vol")) vol = intent.getIntExtra("vol", vol);
            if (intent.hasExtra("cresc")) cresc = intent.getBooleanExtra("cresc", cresc);
        }

        if (full) {
            Notification n = Notifs.alarm(this, key, kind, name, color, msg, snooze, snoozeMin);
            foreground(Notifs.ALARM_ID, n);
            curKey = key;
            curKind = kind;
            curSnooze = snooze;
            stopSound();
            ringing = true;
            if (snd) startSound(sound, vol, cresc);
            if (vib) Sound.vibrate(this, vibPct, true);
            handler.removeCallbacksAndMessages(null);
            if (cresc && player != null) handler.post(crescendo);
            handler.postDelayed(this::timeUp, ringMin * 60000L);
            popUp(Notifs.alarmIntent(this, key, kind, name, color, msg, snooze, snoozeMin));
        } else {
            Notification n = Notifs.step(this, name, color, msg);
            if (!ringing) foreground(Notifs.STEP_ID, n);
            else Notifs.nm(this).notify(Notifs.STEP_ID, n);
            if (snd) Sound.beep(vol);
            if (vib) Sound.vibrate(this, vibPct, false);
            if (!ringing) {
                handler.postDelayed(() -> {
                    if (!ringing) {
                        stopForeground(Service.STOP_FOREGROUND_DETACH);
                        stopSelf();
                    }
                }, 2500);
            }
        }
        return START_NOT_STICKY;
    }

    /**
     * Con el móvil desbloqueado y en uso, Android enseña la alarma solo como aviso arriba.
     * Si el usuario permite «Mostrar sobre otras apps», se abre a pantalla completa encima de
     * lo que esté viendo (Android 15+ exige tener una ventana propia visible para hacerlo:
     * se pone una mínima un momento). Bloqueado o con la pantalla apagada ya lo hace la notificación.
     */
    private void popUp(Intent full) {
        if (MainActivity.visible) {
            // Con Cronos abierto no hace falta ningún permiso: se abre la misma pantalla de alarma.
            try { startActivity(full); } catch (Exception ignored) {}
            return;
        }
        if (!Settings.canDrawOverlays(this)) return;
        KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if ((km != null && km.isKeyguardLocked()) || (pm != null && !pm.isInteractive())) return;
        final WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        View dot = new View(this);
        try {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(1, 1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
            wm.addView(dot, lp);
        } catch (Exception e) {
            dot = null;
        }
        try {
            startActivity(full);
        } catch (Exception ignored) {}
        final View added = dot;
        if (added != null) {
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try { wm.removeView(added); } catch (Exception ignored) {}
            }, 2000);
        }
    }

    private void foreground(int id, Notification n) {
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(id, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(id, n);
        }
    }

    private void startSound(String uri, int vol, boolean cresc) {
        player = Sound.play(this, uri, true);
        if (player == null) return;
        final float target = Math.max(0.05f, Math.min(1f, vol / 100f));
        if (!cresc) {
            player.setVolume(target, target);
            return;
        }
        final long t0 = System.currentTimeMillis();
        player.setVolume(0.05f, 0.05f);
        crescendo = new Runnable() {
            @Override
            public void run() {
                if (player == null) return;
                float k = Math.min(1f, (System.currentTimeMillis() - t0) / 20000f);
                float v = 0.05f + (target - 0.05f) * k;
                try { player.setVolume(v, v); } catch (Exception ignored) {}
                if (k < 1f) handler.postDelayed(this, 500);
            }
        };
    }

    private void stopSound() {
        Sound.release(player);
        player = null;
        Sound.stopVibration(this);
    }

    /** Nadie la ha parado: un despertador se pospone solo (si se puede); lo demás se calla. */
    private void timeUp() {
        if ("a".equals(curKind) && curSnooze && curKey != null) {
            ActionReceiver.handle(getApplicationContext(), curKey, "snooze");
        }
        finishAlarm();
    }

    private void finishAlarm() {
        ringing = false;
        handler.removeCallbacksAndMessages(null);
        stopSound();
        AlarmActivity.closeIfOpen();
        stopForeground(Service.STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopSound();
        super.onDestroy();
    }
}
