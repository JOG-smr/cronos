package com.javierolivas.cronos;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.UserManager;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Guarda en el móvil el estado que manda la app y las acciones hechas desde las notificaciones. */
final class Store {
    private Store() {}

    private static final String NAME = "cronos_native";
    private static boolean moved;

    /** false desde que se enciende el móvil hasta que se desbloquea por primera vez. */
    static boolean unlocked(Context c) {
        UserManager um = (UserManager) c.getSystemService(Context.USER_SERVICE);
        return um == null || um.isUserUnlocked();
    }

    /**
     * El estado vive en el almacenamiento que Android ya puede leer antes del primer desbloqueo; en el normal,
     * las alarmas no se podrían reponer tras un reinicio. Lo guardado por versiones anteriores se traslada.
     */
    private static SharedPreferences prefs(Context c) {
        Context app = c.getApplicationContext();
        Context safe = app.createDeviceProtectedStorageContext();
        if (!moved && unlocked(app)) {
            if (!safe.moveSharedPreferencesFrom(app, NAME)) return app.getSharedPreferences(NAME, Context.MODE_PRIVATE);
            moved = true;
        }
        return safe.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    static synchronized JSONObject state(Context c) {
        try {
            JSONObject s = new JSONObject(prefs(c).getString("state", "{}"));
            Fmt.h12 = Engine.settings(s).optBoolean("h12", false);
            return s;
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    static synchronized void saveState(Context c, JSONObject s) {
        Fmt.h12 = Engine.settings(s).optBoolean("h12", false);
        prefs(c).edit().putString("state", s.toString()).commit();
    }

    static synchronized void queue(Context c, JSONObject action) {
        JSONArray q;
        try {
            q = new JSONArray(prefs(c).getString("actions", "[]"));
        } catch (JSONException e) {
            q = new JSONArray();
        }
        q.put(action);
        prefs(c).edit().putString("actions", q.toString()).commit();
    }

    static synchronized JSONArray takeActions(Context c) {
        JSONArray q;
        try {
            q = new JSONArray(prefs(c).getString("actions", "[]"));
        } catch (JSONException e) {
            q = new JSONArray();
        }
        prefs(c).edit().putString("actions", "[]").commit();
        return q;
    }

    static synchronized Set<String> getSet(Context c, String key) {
        return new HashSet<>(prefs(c).getStringSet(key, new HashSet<String>()));
    }

    static synchronized void putSet(Context c, String key, Set<String> value) {
        prefs(c).edit().putStringSet(key, new HashSet<>(value)).commit();
    }
}
