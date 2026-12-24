package com.javierolivas.cronos;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.WindowManager;
import androidx.activity.result.ActivityResult;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Puente entre la app (JavaScript) y las funciones nativas de Android. */
@CapacitorPlugin(name = "CronosNative")
public class CronosPlugin extends Plugin {
    private static CronosPlugin instance;

    @Override
    public void load() {
        instance = this;
        Notifs.channels(getContext());
    }

    /** Avisa a la app de que hay acciones nuevas hechas desde las notificaciones. */
    static void emit() {
        final CronosPlugin p = instance;
        if (p == null) return;
        new Handler(Looper.getMainLooper()).post(() -> {
            try { p.notifyListeners("actions", new JSObject()); } catch (Exception ignored) {}
        });
    }

    @Override
    protected void handleOnResume() {
        emit();
    }

    @PluginMethod
    public void sync(PluginCall call) {
        try {
            JSONObject data = new JSONObject(call.getData().toString());
            java.util.List<Object[]> fire;
            synchronized (Engine.class) {
                fire = missedRings(Store.state(getContext()), data);
                Store.saveState(getContext(), data);
            }
            Engine.refresh(getContext());
            for (Object[] f : fire) AlarmService.start(getContext(), (JSONObject) f[0], (String) f[1], (String) f[2]);
            call.resolve();
        } catch (Exception e) {
            call.reject("No se pudo sincronizar", e);
        }
    }

    /**
     * Con la app abierta, JavaScript puede pasar de paso (o terminar) un poco antes de que llegue
     * la alarma del sistema. Al sincronizar, ese estado nuevo «borraría» el aviso pendiente y no
     * sonaría nada. Aquí se detecta: lo que estaba en marcha y ya había llegado a su fin, y ahora
     * viene avanzado o terminado, suena desde aquí (una sola vez).
     */
    private static java.util.List<Object[]> missedRings(JSONObject old, JSONObject data) {
        java.util.List<Object[]> out = new java.util.ArrayList<>();
        long now = System.currentTimeMillis();
        JSONArray oi = Engine.items(old), ni = data.optJSONArray("items");
        if (ni == null) ni = new JSONArray();
        for (int i = 0; i < oi.length(); i++) {
            JSONObject o = oi.optJSONObject(i);
            if (o == null || !o.optBoolean("running")) continue;
            String kind = o.optString("kind");
            if (!"t".equals(kind) && !"g".equals(kind)) continue;
            long end = o.optLong("end");
            if (end <= 0 || end > now || now - end > 15000) continue;
            JSONObject n = Engine.find(ni, o.optString("key"));
            boolean advanced = n != null && n.optBoolean("running") && n.optLong("end") > end;
            if (n != null && !advanced) continue; // pausado o reiniciado a mano
            String mode = "full", msg;
            if ("t".equals(kind)) {
                msg = advanced ? "Se repite · próximo aviso a las " + Fmt.hhmm(n.optLong("end"))
                    : "Se ha acabado el tiempo (" + Fmt.dur(Math.max(1000, o.optLong("dur"))) + ")";
            } else if (advanced) {
                int rounds = n.optInt("rounds");
                mode = "step";
                msg = "Ahora: " + Engine.stepName(n) + " (" + Fmt.dur(Engine.stepDur(n)) + ")"
                    + (n.optInt("si") == 0 ? " · ronda " + (n.optInt("ri") + 1) + (rounds > 0 ? " de " + rounds : "") : "");
            } else {
                int rounds = o.optInt("rounds");
                msg = "Secuencia completada" + (rounds > 1 ? " (" + rounds + " rondas)" : "");
            }
            out.add(new Object[] { advanced ? n : o, mode, msg });
        }
        return out;
    }

    @PluginMethod
    public void takeActions(PluginCall call) {
        JSObject r = new JSObject();
        try {
            r.put("actions", new JSArray(Store.takeActions(getContext()).toString()));
        } catch (Exception e) {
            r.put("actions", new JSArray());
        }
        call.resolve(r);
    }

    @PluginMethod
    public void getInfo(PluginCall call) {
        Context c = getContext();
        JSObject r = new JSObject();
        try {
            r.put("version", c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName);
        } catch (PackageManager.NameNotFoundException e) {
            r.put("version", "");
        }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        NotificationManager nm = Notifs.nm(c);
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        r.put("exact", Build.VERSION.SDK_INT < 31 || (am != null && am.canScheduleExactAlarms()));
        r.put("notifications", nm != null && nm.areNotificationsEnabled());
        r.put("fullScreen", Build.VERSION.SDK_INT < 34 || (nm != null && nm.canUseFullScreenIntent()));
        r.put("battery", pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName()));
        r.put("overlay", Settings.canDrawOverlays(c));
        if (Build.VERSION.SDK_INT >= 36) r.put("live", nm != null && nm.canPostPromotedNotifications());
        r.put("sdk", Build.VERSION.SDK_INT);
        r.put("is24", android.text.format.DateFormat.is24HourFormat(c));
        call.resolve(r);
    }

    @PluginMethod
    public void requestNotifications(PluginCall call) {
        Activity a = getActivity();
        if (Build.VERSION.SDK_INT >= 33 && a != null
            && a.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 4711);
        }
        call.resolve();
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        Context c = getContext();
        String what = call.getString("what", "app");
        Uri pkg = Uri.parse("package:" + c.getPackageName());
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        Intent notif = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
        Intent i;
        Intent alt = null; // segunda opción si el fabricante no incluye la primera pantalla
        if ("exact".equals(what) && Build.VERSION.SDK_INT >= 31) {
            i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg);
        } else if ("fullscreen".equals(what) && Build.VERSION.SDK_INT >= 34) {
            i = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg);
        } else if ("overlay".equals(what)) {
            i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg);
        } else if ("live".equals(what) && Build.VERSION.SDK_INT >= 36) {
            i = new Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
            alt = notif;
        } else if ("battery".equals(what)) {
            // Ya permitido: la petición no haría nada, así que se abre la lista donde se puede quitar.
            boolean on = pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
            Intent list = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            i = on ? list : new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg);
            alt = list;
        } else if ("notifications".equals(what)) {
            i = notif;
        } else {
            i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg);
        }
        Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg);
        for (Intent x : new Intent[] {i, alt, details}) {
            if (x == null) continue;
            try {
                c.startActivity(x.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                break;
            } catch (Exception ignored) {}
        }
        call.resolve();
    }

    @PluginMethod
    public void pickSound(PluginCall call) {
        Intent i;
        if ("file".equals(call.getString("kind"))) {
            i = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("audio/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        } else {
            i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Sonido de la alarma");
            String cur = call.getString("current", "");
            if (cur != null && cur.length() > 0) i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(cur));
        }
        startActivityForResult(call, i, "soundResult");
    }

    @ActivityCallback
    private void soundResult(PluginCall call, ActivityResult result) {
        if (call == null) return;
        JSObject r = new JSObject();
        Intent data = result.getData();
        if (result.getResultCode() != Activity.RESULT_OK || data == null) {
            r.put("cancelled", true);
            call.resolve(r);
            return;
        }
        Context c = getContext();
        Uri u;
        String name = "";
        if ("file".equals(call.getString("kind"))) {
            u = data.getData();
            if (u != null) {
                try {
                    c.getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {}
                name = displayName(c.getContentResolver(), u);
            }
        } else {
            u = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (u != null) {
                try {
                    Ringtone rt = RingtoneManager.getRingtone(c, u);
                    if (rt != null) name = rt.getTitle(c);
                } catch (Exception ignored) {}
            }
        }
        if (u == null) {
            r.put("cancelled", true);
        } else {
            r.put("uri", u.toString());
            r.put("name", name == null || name.length() == 0 ? "Sonido personalizado" : name);
        }
        call.resolve(r);
    }

    private static String displayName(ContentResolver cr, Uri u) {
        try (Cursor cur = cr.query(u, new String[] {OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cur != null && cur.moveToFirst()) return cur.getString(0);
        } catch (Exception ignored) {}
        return "";
    }

    @PluginMethod
    public void preview(PluginCall call) {
        Sound.preview(getContext(), call.getString("uri", ""), call.getInt("vol", 100), call.getInt("vibPct", 80), call.getBoolean("snd", true));
        call.resolve();
    }

    @PluginMethod
    public void stopPreview(PluginCall call) {
        Sound.stopPreview(getContext());
        Sound.stopVibration(getContext());
        call.resolve();
    }

    @PluginMethod
    public void stopAlarm(PluginCall call) {
        AlarmService.stop(getContext());
        call.resolve();
    }

    @PluginMethod
    public void keepAwake(PluginCall call) {
        final boolean on = Boolean.TRUE.equals(call.getBoolean("on", false));
        Activity a = getActivity();
        if (a != null) {
            a.runOnUiThread(() -> {
                if (on) a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }
        call.resolve();
    }

    /** Solo se abren las descargas del repositorio de Cronos, siempre por https. */
    static boolean allowedUrl(String url) {
        if (url == null || url.indexOf('\\') >= 0) return false;
        Uri u = Uri.parse(url);
        String path = u.getPath();
        return "https".equals(u.getScheme()) && "github.com".equals(u.getAuthority())
                && path != null && path.startsWith("/JOG-smr/cronos/releases/") && !path.contains("..");
    }

    @PluginMethod
    public void openUrl(PluginCall call) {
        String url = call.getString("url", "");
        if (!allowedUrl(url)) {
            call.reject("Enlace no permitido");
            return;
        }
        try {
            getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            call.resolve();
        } catch (Exception e) {
            call.reject("No se pudo abrir el enlace");
        }
    }

    @PluginMethod
    public void saveFile(PluginCall call) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(call.getString("mime", "application/octet-stream"))
            .putExtra(Intent.EXTRA_TITLE, call.getString("name", "cronos.txt"));
        startActivityForResult(call, i, "saveResult");
    }

    @ActivityCallback
    private void saveResult(PluginCall call, ActivityResult result) {
        if (call == null) return;
        JSObject r = new JSObject();
        Intent data = result.getData();
        if (result.getResultCode() != Activity.RESULT_OK || data == null || data.getData() == null) {
            r.put("saved", false);
            call.resolve(r);
            return;
        }
        try (OutputStream os = getContext().getContentResolver().openOutputStream(data.getData())) {
            if (os != null) os.write(call.getString("data", "").getBytes(StandardCharsets.UTF_8));
            r.put("saved", true);
        } catch (Exception e) {
            r.put("saved", false);
        }
        call.resolve(r);
    }
}
