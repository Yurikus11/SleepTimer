package ua.sleeptimer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Кільце з часом, що залишився. */
final class RingView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float part = 1f;
    private String time = "";

    RingView(Context c) {
        super(c);
    }

    void set(float part, String time) {
        this.part = part;
        this.time = time;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float size = Math.min(getWidth(), getHeight());
        float stroke = size * 0.045f;
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = size / 2f - stroke;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Ui.CARD);
        canvas.drawCircle(cx, cy, r, paint);
        paint.setColor(Ui.ACCENT);
        canvas.drawArc(cx - r, cy - r, cx + r, cy + r, -90, 360 * part, false, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Ui.TEXT);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size * (time.length() > 5 ? 0.19f : 0.25f));
        paint.setFakeBoldText(true);
        canvas.drawText(time, cx, cy - (paint.ascent() + paint.descent()) / 2, paint);
        paint.setFakeBoldText(false);
    }
}
