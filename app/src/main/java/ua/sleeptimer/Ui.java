package ua.sleeptimer;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int BG = 0xFF0E1220, CARD = 0xFF1B2136, ACCENT = 0xFFFFB454,
            TEXT = 0xFFF3F4F8, MUTED = 0xFFA9B0C6, DARK = 0xFF1A1204;

    static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, String s, int sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private static GradientDrawable shape(Context c, int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(c, 16));
        d.setStroke(dp(c, 3), stroke);
        return d;
    }

    /** Кнопка з помітною білою рамкою, коли на ній фокус пульта. */
    static Button button(Context c, String s, int fill, int textColor) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(20);
        b.setTextColor(textColor);
        b.setGravity(Gravity.CENTER);
        b.setStateListAnimator(null);
        style(b, fill);
        b.setPadding(dp(c, 24), dp(c, 8), dp(c, 24), dp(c, 8));
        b.setMinHeight(dp(c, 60));
        return b;
    }

    static void style(Button b, int fill) {
        Context c = b.getContext();
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, shape(c, fill, Color.WHITE));
        states.addState(new int[]{}, shape(c, fill, Color.TRANSPARENT));
        b.setBackground(states);
    }

    static LinearLayout.LayoutParams gap(Context c, int width, int height, int right) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.rightMargin = dp(c, right);
        return p;
    }
}
