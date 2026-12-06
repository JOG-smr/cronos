package com.javierolivas.cronos;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.lang.ref.WeakReference;

/** Pantalla de alarma a pantalla completa, también encima de la pantalla de bloqueo. */
public class AlarmActivity extends Activity {
    private static WeakReference<AlarmActivity> current = new WeakReference<>(null);

    static void closeIfOpen() {
        AlarmActivity a = current.get();
        if (a != null) a.runOnUiThread(a::finish);
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        current = new WeakReference<>(this);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        final String key = getIntent().getStringExtra("key");
        String kind = getIntent().getStringExtra("kind");
        String name = getIntent().getStringExtra("name");
        String msg = getIntent().getStringExtra("msg");
        int color = Fmt.color(getIntent().getStringExtra("color"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(dp(28), dp(28), dp(28), dp(28));
        root.setBackgroundColor(color);
        boolean isAlarm = "a".equals(kind);

        if (isAlarm) {
            TextView clock = new TextView(this);
            clock.setText(msg != null ? msg : "");
            clock.setTextColor(Color.WHITE);
            clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 84);
            clock.setTypeface(Typeface.DEFAULT_BOLD);
            clock.setGravity(Gravity.CENTER);
            root.addView(clock);
            msg = new java.text.SimpleDateFormat("EEEE, d 'de' MMMM", new java.util.Locale("es", "ES")).format(new java.util.Date());
        }

        TextView title = new TextView(this);
        title.setText(name != null ? name : "Cronos");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 44);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView text = new TextView(this);
        text.setText(msg != null ? msg : "");
        text.setTextColor(0xE6FFFFFF);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(10), 0, dp(40));
        root.addView(text);

        Button stop = pill(isAlarm ? "Descartar" : "Parar", Color.WHITE, 0xFF141414);
        stop.setOnClickListener(v -> {
            if (isAlarm && key != null) ActionReceiver.handle(getApplicationContext(), key, "dismiss");
            AlarmService.stop(this);
            finish();
        });
        root.addView(stop, new LinearLayout.LayoutParams(dp(240), dp(64)));

        if (isAlarm && key != null && getIntent().getBooleanExtra("snooze", false)) {
            Button snooze = pill("Posponer " + getIntent().getIntExtra("snoozeMin", 5) + " min", 0x33FFFFFF, Color.WHITE);
            snooze.setOnClickListener(v -> {
                ActionReceiver.handle(getApplicationContext(), key, "snooze");
                finish();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(240), dp(56));
            lp.topMargin = dp(14);
            root.addView(snooze, lp);
        }

        if ("t".equals(kind) && key != null) {
            Button snooze = pill("+1 min", 0x33FFFFFF, Color.WHITE);
            snooze.setOnClickListener(v -> {
                ActionReceiver.handle(getApplicationContext(), key, "snooze");
                finish();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(240), dp(56));
            lp.topMargin = dp(14);
            root.addView(snooze, lp);
        }
        setContentView(root);
    }

    private Button pill(String label, int bg, int fg) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(fg);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bg);
        g.setCornerRadius(dp(32));
        b.setBackground(g);
        return b;
    }

    @Override
    protected void onDestroy() {
        if (current.get() == this) current = new WeakReference<>(null);
        super.onDestroy();
    }
}
