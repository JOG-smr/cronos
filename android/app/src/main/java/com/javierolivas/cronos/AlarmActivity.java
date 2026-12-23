package com.javierolivas.cronos;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.FrameLayout;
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

        build();
    }

    /** Suena otra alarma con esta pantalla ya abierta: se enseñan los datos de la nueva. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        build();
    }

    private void build() {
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

        // Se descarta deslizando (como los relojes de los móviles), para no pararla sin querer.
        View stop = slider(isAlarm ? "Desliza para descartar" : "Desliza para parar", () -> {
            if (isAlarm && key != null) ActionReceiver.handle(getApplicationContext(), key, "dismiss");
            AlarmService.stop(this);
            finish();
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(76));
        slp.topMargin = dp(8);
        root.addView(stop, slp);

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

    /** Pista con un botón redondo que hay que arrastrar hasta el final. Con TalkBack basta con tocarlo. */
    private View slider(String label, Runnable done) {
        final FrameLayout track = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x38FFFFFF);
        bg.setCornerRadius(dp(38));
        track.setBackground(bg);

        final TextView hint = new TextView(this);
        hint.setText(label + "  ›››");
        hint.setTextColor(0xE6FFFFFF);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        hint.setTypeface(Typeface.DEFAULT_BOLD);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(72), 0, dp(16), 0);
        track.addView(hint, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final TextView knob = new TextView(this);
        knob.setText("✕");
        knob.setTextColor(0xFF141414);
        knob.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        knob.setTypeface(Typeface.DEFAULT_BOLD);
        knob.setGravity(Gravity.CENTER);
        knob.setContentDescription(label);
        GradientDrawable kb = new GradientDrawable();
        kb.setShape(GradientDrawable.OVAL);
        kb.setColor(Color.WHITE);
        knob.setBackground(kb);
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(dp(64), dp(64), Gravity.START | Gravity.CENTER_VERTICAL);
        kp.leftMargin = dp(6);
        track.addView(knob, kp);

        final boolean[] fired = {false};
        final Runnable once = () -> {
            if (fired[0]) return;
            fired[0] = true;
            done.run();
        };
        knob.setOnClickListener(v -> {
            AccessibilityManager am = (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
            if (am != null && am.isTouchExplorationEnabled()) once.run();
        });
        final float[] grab = {0};
        knob.setOnTouchListener((v, e) -> {
            float max = Math.max(1, track.getWidth() - v.getWidth() - dp(12));
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().cancel();
                    grab[0] = e.getRawX() - v.getTranslationX();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float x = Math.max(0, Math.min(max, e.getRawX() - grab[0]));
                    v.setTranslationX(x);
                    hint.setAlpha(1f - 0.9f * x / max);
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (v.getTranslationX() >= max * 0.7f) {
                        v.animate().translationX(max).setDuration(120).withEndAction(once).start();
                    } else {
                        if (e.getActionMasked() == MotionEvent.ACTION_UP && v.getTranslationX() < dp(8)) v.performClick();
                        v.animate().translationX(0).setDuration(220).start();
                        hint.animate().alpha(1f).setDuration(220).start();
                    }
                    return true;
                default:
                    return false;
            }
        });
        return track;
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
