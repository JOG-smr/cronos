package com.javierolivas.cronos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Botones de las notificaciones (Pausar, Reanudar, +1 min, Siguiente paso). */
public class ActionReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String key = intent.getStringExtra("key");
        String act = intent.getStringExtra("act");
        if (key == null || act == null) return;
        handle(c, key, act);
    }

    static void handle(Context c, String key, String act) {
        long now = System.currentTimeMillis();
        synchronized (Engine.class) {
            JSONObject st = Store.state(c);
            JSONArray items = Engine.items(st);
            JSONObject it = Engine.find(items, key);
            if (it != null) {
                try {
                    Engine.applyAction(it, act, now);
                    Store.saveState(c, st);
                    Engine.queue(c, key, act, now);
                } catch (JSONException ignored) {}
            } else if ("snooze".equals(act)) {
                // Con la app abierta, un temporizador terminado ya no está en el estado nativo:
                // el «+1 min» se deja apuntado para que lo aplique la app.
                Engine.queue(c, key, act, now);
            }
        }
        if ("snooze".equals(act) || "dismiss".equals(act)) AlarmService.stop(c);
        Engine.refresh(c);
        CronosPlugin.emit();
    }
}
