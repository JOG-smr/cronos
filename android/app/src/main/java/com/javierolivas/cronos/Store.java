package com.javierolivas.cronos;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Guarda en el móvil el estado que manda la app y las acciones hechas desde las notificaciones. */
final class Store {
    private Store() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("cronos_native", Context.MODE_PRIVATE);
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
