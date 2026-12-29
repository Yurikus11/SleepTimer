package ua.sleeptimer;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class TimerService extends Service {
    static final String START = "start", ADD = "add", CANCEL = "cancel";

    /** Стан таймера для головного екрана. endAt == 0 означає, що таймер не працює. */
    static long endAt, total;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout overlay;
    private TextView overlayTitle;
    private boolean overlayDismissed;

    static String format(long ms) {
        long s = (ms + 999) / 1000;
        if (s >= 3600) {
            return String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
        }
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long left = endAt - SystemClock.elapsedRealtime();
            if (left <= 0) {
                sleepNow();
                return;
            }
            if (left <= 60_000 && !overlayDismissed) {
                showOverlay();
                if (overlayTitle != null) {
                    overlayTitle.setText("Вимкнення через " + format(left));
                }
            }
            handler.postDelayed(this, 500);
        }
    };

    /** Якщо приставку вимкнули пультом раніше, таймер більше не потрібен. */
    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            stopTimer();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "timer", "Таймер сну", NotificationManager.IMPORTANCE_LOW));
        registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (START.equals(action)) {
            total = intent.getIntExtra("minutes", 30) * 60_000L;
            endAt = SystemClock.elapsedRealtime() + total;
            overlayDismissed = false;
            hideOverlay();
            PendingIntent open = PendingIntent.getActivity(this, 0,
                    new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            startForeground(1, new Notification.Builder(this, "timer")
                    .setSmallIcon(R.drawable.icon)
                    .setContentTitle("Таймер сну працює")
                    .setContentIntent(open)
                    .build());
            // Дозвіл показувати попередження поверх фільму видаємо собі через root
            new Thread(() -> Root.run("appops set " + getPackageName()
                    + " SYSTEM_ALERT_WINDOW allow")).start();
            handler.removeCallbacks(tick);
            handler.post(tick);
        } else if (ADD.equals(action) && endAt != 0) {
            addTenMinutes();
        } else if (CANCEL.equals(action)) {
            stopTimer();
        }
        return START_NOT_STICKY;
    }

    private void addTenMinutes() {
        endAt += 600_000;
        total += 600_000;
        overlayDismissed = false;
        hideOverlay();
    }

    private void sleepNow() {
        stopTimer();
        new Thread(() -> {
            if (!Root.sleep()) {
                handler.post(() -> Toast.makeText(getApplicationContext(),
                        "Не вдалося вимкнути: перевірте root-доступ", Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void stopTimer() {
        endAt = 0;
        handler.removeCallbacks(tick);
        hideOverlay();
        stopForeground(true);
        stopSelf();
    }

    private void showOverlay() {
        if (overlay != null || !Settings.canDrawOverlays(this)) {
            return;
        }
        LinearLayout panel = new LinearLayout(this) {
            @Override
            public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                    if (e.getAction() == KeyEvent.ACTION_UP) {
                        overlayDismissed = true;
                        hideOverlay();
                    }
                    return true;
                }
                return super.dispatchKeyEvent(e);
            }
        };
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setBackgroundColor(Ui.BG);
        int pad = Ui.dp(this, 24);
        panel.setPadding(pad, pad, pad, pad);

        overlayTitle = Ui.text(this, "", 24, Ui.TEXT);
        panel.addView(overlayTitle, new LinearLayout.LayoutParams(0, -2, 1));

        Button more = Ui.button(this, "Ще 10 хвилин", Ui.ACCENT, Ui.DARK);
        more.setOnClickListener(v -> addTenMinutes());
        panel.addView(more, Ui.gap(this, -2, -2, 12));

        Button now = Ui.button(this, "Вимкнути зараз", Ui.CARD, Ui.TEXT);
        now.setOnClickListener(v -> sleepNow());
        panel.addView(now);

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                getResources().getDisplayMetrics().widthPixels * 9 / 10, -2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                0, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.y = Ui.dp(this, 32);
        getSystemService(WindowManager.class).addView(panel, p);
        overlay = panel;
        more.requestFocus();
    }

    private void hideOverlay() {
        if (overlay != null) {
            getSystemService(WindowManager.class).removeView(overlay);
            overlay = null;
            overlayTitle = null;
        }
    }

    @Override
    public void onDestroy() {
        endAt = 0;
        handler.removeCallbacks(tick);
        hideOverlay();
        unregisterReceiver(screenOff);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
