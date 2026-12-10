package com.javierolivas.cronos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Salta a la hora exacta en que acaba un temporizador o un paso de secuencia. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String key = intent.getStringExtra("key");
        if (key == null) return;
        // Con la app a la vista, la app avanza el paso al instante y, al sincronizar, CronosPlugin
        // lo hace sonar. Aquí solo se espera un poco por si la app no llegara a hacerlo.
        if (MainActivity.visible && !intent.getBooleanExtra("late", false) && !key.startsWith("a:")) {
            final Context app = c.getApplicationContext();
            final Intent again = new Intent(intent).putExtra("late", true);
            final PendingResult pr = goAsync();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try { onReceive(app, again); } finally { pr.finish(); }
            }, 1500);
            return;
        }
        String mode = null, msg = null;
        JSONObject fired = null;
        synchronized (Engine.class) {
            JSONObject st = Store.state(c);
            JSONArray items = Engine.items(st);
            JSONObject it = Engine.find(items, key);
            long now = System.currentTimeMillis();
            if (it != null && it.optBoolean("running") && it.optLong("end") > 0 && it.optLong("end") <= now + 250) {
                try {
                    String kind = it.optString("kind");
                    if ("a".equals(kind)) {
                        Engine.fireAlarm(it, now);
                        Engine.queue(c, key, "fired", now);
                        msg = it.optString("label");
                        mode = "full";
                    } else if ("t".equals(kind)) {
                        long dur = Math.max(1000, it.optLong("dur"));
                        if (it.optBoolean("rep")) {
                            long end = it.optLong("end");
                            while (end <= now + 500) end += dur;
                            it.put("end", end);
                            msg = "Se repite · próximo aviso a las " + Fmt.hhmm(end);
                        } else {
                            Engine.finish(it, it.optLong("end"));
                            msg = "Se ha acabado el tiempo (" + Fmt.dur(dur) + ")";
                        }
                        mode = "full";
                    } else if ("g".equals(kind)) {
                        boolean fin = Engine.advanceSeq(it);
                        while (!fin && it.optLong("end") <= now) fin = Engine.advanceSeq(it);
                        if (fin) {
                            int rounds = it.optInt("rounds");
                            msg = "Secuencia completada" + (rounds > 1 ? " (" + rounds + " rondas)" : "");
                            mode = "full";
                        } else {
                            int rounds = it.optInt("rounds");
                            msg = "Ahora: " + Engine.stepName(it) + " (" + Fmt.dur(Engine.stepDur(it)) + ")"
                                + (it.optInt("si") == 0 ? " · ronda " + (it.optInt("ri") + 1) + (rounds > 0 ? " de " + rounds : "") : "");
                            mode = "step";
                        }
                    }
                    // La app (si está abierta) se pone al día con esta acción en vez de adelantarse.
                    if (!"a".equals(kind)) Engine.queue(c, key, "fired", now);
                    Store.saveState(c, st);
                    fired = it;
                } catch (JSONException ignored) {}
            }
        }
        if (fired != null && mode != null) {
            AlarmService.start(c, fired, mode, msg);
        }
        Engine.refresh(c);
        CronosPlugin.emit();
    }
}
