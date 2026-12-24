package com.javierolivas.cronos;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/** Widget de la pantalla de inicio: hasta 4 cronómetros/temporizadores contando en directo. */
public class CronosWidget extends AppWidgetProvider {
    private static final int[] ROWS = {R.id.row1, R.id.row2, R.id.row3, R.id.row4};
    private static final int[] DOTS = {R.id.dot1, R.id.dot2, R.id.dot3, R.id.dot4};
    private static final int[] NAMES = {R.id.name1, R.id.name2, R.id.name3, R.id.name4};
    private static final int[] CHRS = {R.id.chr1, R.id.chr2, R.id.chr3, R.id.chr4};

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        update(c, Engine.items(Store.state(c)));
    }

    static void update(Context c, JSONArray items) {
        // Sin desbloquear aún no hay widgets (Android daría un error); se ponen al desbloquear.
        if (!Store.unlocked(c)) return;
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        int[] ids = m.getAppWidgetIds(new ComponentName(c, CronosWidget.class));
        if (ids == null || ids.length == 0) return;
        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_cronos);
        List<JSONObject> list = Engine.visible(items);
        long er = SystemClock.elapsedRealtime();
        long now = System.currentTimeMillis();
        for (int i = 0; i < ROWS.length; i++) {
            if (i >= list.size()) {
                rv.setViewVisibility(ROWS[i], View.GONE);
                continue;
            }
            JSONObject it = list.get(i);
            rv.setViewVisibility(ROWS[i], View.VISIBLE);
            rv.setTextViewText(NAMES[i], it.optString("name"));
            rv.setInt(DOTS[i], "setColorFilter", Fmt.color(it.optString("color")));
            boolean running = it.optBoolean("running");
            if ("c".equals(it.optString("kind"))) {
                rv.setChronometerCountDown(CHRS[i], false);
                long elapsed = running ? now - it.optLong("start") : it.optLong("elapsed");
                rv.setChronometer(CHRS[i], er - elapsed, null, running);
            } else {
                rv.setChronometerCountDown(CHRS[i], true);
                long left = running ? it.optLong("end") - now : it.optLong("left");
                rv.setChronometer(CHRS[i], er + left, null, running);
            }
        }
        rv.setViewVisibility(R.id.empty, list.isEmpty() ? View.VISIBLE : View.GONE);
        if (list.size() > ROWS.length) {
            rv.setViewVisibility(R.id.more, View.VISIBLE);
            rv.setTextViewText(R.id.more, "+" + (list.size() - ROWS.length) + " más");
        } else {
            rv.setViewVisibility(R.id.more, View.GONE);
        }
        rv.setOnClickPendingIntent(R.id.root, Notifs.openApp(c));
        m.updateAppWidget(ids, rv);
    }
}
