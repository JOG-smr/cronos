package com.javierolivas.cronos;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;

/** Sonido y vibración de las alarmas (también para las pruebas desde Ajustes). */
final class Sound {
    private Sound() {}

    static AudioAttributes alarmAttrs() {
        return new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();
    }

    static Uri defaultUri(Context c) {
        Uri u = RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_ALARM);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        if (u == null) u = Settings.System.DEFAULT_RINGTONE_URI;
        return u;
    }

    /** Reproduce el sonido (personalizado o el del sistema). Devuelve null si no se puede. */
    static MediaPlayer play(Context c, String uri, boolean loop) {
        MediaPlayer mp = tryPlay(c, uri != null && uri.length() > 0 ? Uri.parse(uri) : null, loop);
        if (mp == null) mp = tryPlay(c, defaultUri(c), loop);
        // Recién encendido y sin desbloquear, el tono elegido puede no estar disponible: se prueba la copia
        // que guarda Android del tono de alarma y, si tampoco, un sonido que va dentro de la app.
        if (mp == null) mp = tryPlay(c, Settings.System.DEFAULT_ALARM_ALERT_URI, loop);
        if (mp == null) mp = tryPlay(c, Uri.parse("android.resource://" + c.getPackageName() + "/" + R.raw.alarma_reserva), loop);
        return mp;
    }

    private static MediaPlayer tryPlay(Context c, Uri u, boolean loop) {
        if (u == null) return null;
        MediaPlayer mp = new MediaPlayer();
        try {
            mp.setAudioAttributes(alarmAttrs());
            mp.setDataSource(c, u);
            mp.setLooping(loop);
            mp.prepare();
            mp.start();
            return mp;
        } catch (Exception e) {
            try { mp.release(); } catch (Exception ignored) {}
            return null;
        }
    }

    static void release(MediaPlayer mp) {
        if (mp == null) return;
        try { mp.stop(); } catch (Exception ignored) {}
        try { mp.release(); } catch (Exception ignored) {}
    }

    static Vibrator vibrator(Context c) {
        if (Build.VERSION.SDK_INT >= 31) {
            VibratorManager vm = (VibratorManager) c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            return vm != null ? vm.getDefaultVibrator() : null;
        }
        return (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
    }

    /**
     * Vibra con la intensidad elegida (1-100 %). En móviles que permiten regular la fuerza
     * se cambia la potencia; en los demás se acorta el pulso para que se note más suave.
     */
    @SuppressWarnings("deprecation")
    static void vibrate(Context c, int pct, boolean loop) {
        Vibrator v = vibrator(c);
        if (v == null || !v.hasVibrator() || pct <= 0) return;
        int amp = Math.max(1, Math.min(255, Math.round(pct * 2.55f)));
        long on = loop ? 200 + pct * 6L : 120 + pct * 3L;
        long[] timings = loop ? new long[] {0, on, 450} : new long[] {0, on};
        VibrationEffect e;
        if (v.hasAmplitudeControl()) {
            e = VibrationEffect.createWaveform(timings, loop ? new int[] {0, amp, 0} : new int[] {0, amp}, loop ? 0 : -1);
        } else {
            e = VibrationEffect.createWaveform(timings, loop ? 0 : -1);
        }
        v.vibrate(e, alarmAttrs());
    }

    static void stopVibration(Context c) {
        Vibrator v = vibrator(c);
        if (v != null) v.cancel();
    }

    /** Dos pitidos cortos (cambio de paso). */
    static void beep(int vol) {
        try {
            final ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_ALARM, Math.max(10, Math.min(100, vol)));
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 500);
            new Handler(Looper.getMainLooper()).postDelayed(tg::release, 1200);
        } catch (Exception ignored) {}
    }

    // ---- Prueba desde Ajustes ----
    private static MediaPlayer preview;

    static void preview(Context c, String uri, int vol, int vibPct, boolean snd) {
        stopPreview(c);
        if (snd) {
            preview = play(c, uri, false);
            if (preview != null) {
                float f = Math.max(0.05f, Math.min(1f, vol / 100f));
                preview.setVolume(f, f);
            }
        }
        vibrate(c, vibPct, false);
        new Handler(Looper.getMainLooper()).postDelayed(() -> stopPreview(c), 5000);
    }

    static void stopPreview(Context c) {
        release(preview);
        preview = null;
    }
}
