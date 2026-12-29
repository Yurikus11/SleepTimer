package ua.sleeptimer;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int[] PRESETS = {15, 30, 45, 60, 90};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Button[] tiles = new Button[PRESETS.length];
    private int selected = 30;

    private LinearLayout picker, running;
    private Button startButton, addButton;
    private TextView endText, status;
    private RingView ring;
    private boolean wasRunning;

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            update();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        selected = getPreferences(MODE_PRIVATE).getInt("minutes", 30);

        LinearLayout root = column();
        // Відступи від країв, щоб телевізор нічого не обрізав
        root.setPadding(Ui.dp(this, 54), Ui.dp(this, 36), Ui.dp(this, 54), Ui.dp(this, 36));
        root.setGravity(Gravity.CENTER);
        picker = buildPicker();
        running = buildRunning();
        root.addView(picker, new LinearLayout.LayoutParams(-1, -2));
        root.addView(running, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        scroll.setFillViewport(true);
        scroll.addView(root);
        setContentView(scroll);

        select(selected);
        startButton.requestFocus();

        new Thread(() -> {
            boolean ok = Root.run("id");
            handler.post(() -> status.setText(ok
                    ? "Root-доступ є"
                    : "Немає root-доступу: дозвольте його для цього застосунку"));
        }).start();
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        return new LinearLayout(this);
    }

    private LinearLayout buildPicker() {
        LinearLayout box = column();
        box.addView(Ui.text(this, "Таймер сну", 36, Ui.TEXT));
        box.addView(Ui.text(this, "Через скільки вимкнути приставку?", 20, Ui.MUTED));

        LinearLayout grid = row();
        grid.setPadding(0, Ui.dp(this, 28), 0, Ui.dp(this, 28));
        for (int i = 0; i < PRESETS.length; i++) {
            final int minutes = PRESETS[i];
            tiles[i] = Ui.button(this, minutes + "\nхвилин", Ui.CARD, Ui.TEXT);
            tiles[i].setTextSize(28);
            tiles[i].setOnClickListener(v -> select(minutes));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 140), 1);
            p.rightMargin = i < PRESETS.length - 1 ? Ui.dp(this, 16) : 0;
            grid.addView(tiles[i], p);
        }
        box.addView(grid);

        LinearLayout actions = row();
        startButton = Ui.button(this, "", Ui.ACCENT, Ui.DARK);
        startButton.setOnClickListener(v -> {
            getPreferences(MODE_PRIVATE).edit().putInt("minutes", selected).apply();
            startForegroundService(service(TimerService.START).putExtra("minutes", selected));
            handler.postDelayed(this::update, 100);
        });
        actions.addView(startButton, Ui.gap(this, -2, -2, 16));

        Button minus = Ui.button(this, "−5 хв", Ui.CARD, Ui.TEXT);
        minus.setOnClickListener(v -> select(Math.max(5, selected - 5)));
        actions.addView(minus, Ui.gap(this, -2, -2, 16));

        Button plus = Ui.button(this, "+5 хв", Ui.CARD, Ui.TEXT);
        plus.setOnClickListener(v -> select(Math.min(240, selected + 5)));
        actions.addView(plus, Ui.gap(this, -2, -2, 16));

        Button test = Ui.button(this, "Перевірити сон", Ui.CARD, Ui.TEXT);
        test.setOnClickListener(v -> new Thread(() -> {
            if (!Root.sleep()) {
                handler.post(() -> status.setText("Команда сну не спрацювала"));
            }
        }).start());
        actions.addView(test);
        box.addView(actions);

        status = Ui.text(this, "Перевіряю root-доступ…", 16, Ui.MUTED);
        status.setPadding(0, Ui.dp(this, 24), 0, 0);
        box.addView(status);
        return box;
    }

    private LinearLayout buildRunning() {
        LinearLayout box = column();
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        endText = Ui.text(this, "", 22, Ui.MUTED);
        box.addView(endText);

        ring = new RingView(this);
        box.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 300), Ui.dp(this, 300)));

        LinearLayout actions = row();
        addButton = Ui.button(this, "+10 хвилин", Ui.ACCENT, Ui.DARK);
        addButton.setOnClickListener(v -> startService(service(TimerService.ADD)));
        actions.addView(addButton, Ui.gap(this, -2, -2, 16));

        Button hide = Ui.button(this, "Згорнути", Ui.CARD, Ui.TEXT);
        hide.setOnClickListener(v -> moveTaskToBack(true));
        actions.addView(hide, Ui.gap(this, -2, -2, 16));

        Button cancel = Ui.button(this, "Скасувати таймер", Ui.CARD, Ui.TEXT);
        cancel.setOnClickListener(v -> {
            startService(service(TimerService.CANCEL));
            handler.postDelayed(this::update, 100);
        });
        actions.addView(cancel);
        box.addView(actions, new LinearLayout.LayoutParams(-2, -2));
        return box;
    }

    private Intent service(String action) {
        return new Intent(this, TimerService.class).setAction(action);
    }

    private void select(int minutes) {
        selected = minutes;
        for (int i = 0; i < PRESETS.length; i++) {
            boolean on = PRESETS[i] == minutes;
            Ui.style(tiles[i], on ? Ui.ACCENT : Ui.CARD);
            tiles[i].setTextColor(on ? Ui.DARK : Ui.TEXT);
        }
        startButton.setText("Запустити на " + minutes + " хв");
    }

    private void update() {
        boolean isRunning = TimerService.endAt != 0;
        picker.setVisibility(isRunning ? View.GONE : View.VISIBLE);
        running.setVisibility(isRunning ? View.VISIBLE : View.GONE);
        if (isRunning != wasRunning) {
            wasRunning = isRunning;
            (isRunning ? addButton : startButton).requestFocus();
        }
        if (isRunning) {
            long left = Math.max(0, TimerService.endAt - SystemClock.elapsedRealtime());
            String at = new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(System.currentTimeMillis() + left));
            endText.setText("Приставка вимкнеться о " + at);
            ring.set((float) left / TimerService.total, TimerService.format(left));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(refresh);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }
}
