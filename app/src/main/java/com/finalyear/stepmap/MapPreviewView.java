package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

/** Lightweight illustrative map background used until indoor map tiles are connected. */
public class MapPreviewView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean showRoute;

    public MapPreviewView(Context context) { super(context); init(); }
    public MapPreviewView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(); }
    public MapPreviewView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        setContentDescription("Illustrative campus map preview");
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public void setShowRoute(boolean showRoute) {
        this.showRoute = showRoute;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFEAF1EC);
        canvas.drawColor(0xFFEAF1EC);

        // Quiet green campus blocks and pale paths create a legible preview without network map tiles.
        paint.setColor(0xFFDCE9DE);
        canvas.drawRoundRect(new RectF(-w * .08f, h * .08f, w * .28f, h * .34f), 28, 28, paint);
        canvas.drawRoundRect(new RectF(w * .54f, h * .07f, w * .95f, h * .28f), 30, 30, paint);
        canvas.drawRoundRect(new RectF(w * .68f, h * .56f, w * 1.05f, h * .84f), 30, 30, paint);
        canvas.drawRoundRect(new RectF(w * .06f, h * .72f, w * .34f, h * 1.04f), 32, 32, paint);

        paint.setColor(0xFFF9FBF9);
        Path roads = new Path();
        roads.moveTo(-w * .08f, h * .48f); roads.lineTo(w * 1.1f, h * .48f);
        roads.moveTo(w * .46f, -h * .1f); roads.lineTo(w * .46f, h * 1.1f);
        roads.moveTo(w * .08f, h * .61f); roads.lineTo(w * .88f, h * .34f);
        paint.setStrokeWidth(Math.max(18, w * .055f)); paint.setStrokeCap(Paint.Cap.ROUND); paint.setStyle(Paint.Style.STROKE);
        canvas.drawPath(roads, paint);
        paint.setStyle(Paint.Style.FILL);

        // Subtle building footprints.
        paint.setColor(0xFFC9D7CD);
        canvas.drawRoundRect(new RectF(w * .12f, h * .13f, w * .24f, h * .27f), 12, 12, paint);
        canvas.drawRoundRect(new RectF(w * .63f, h * .12f, w * .84f, h * .23f), 12, 12, paint);
        canvas.drawRoundRect(new RectF(w * .14f, h * .78f, w * .29f, h * .93f), 12, 12, paint);
        canvas.drawRoundRect(new RectF(w * .74f, h * .64f, w * .94f, h * .78f), 12, 12, paint);

        if (showRoute) {
            Path route = new Path();
            route.moveTo(w * .24f, h * .78f);
            route.cubicTo(w * .29f, h * .63f, w * .34f, h * .61f, w * .46f, h * .48f);
            route.cubicTo(w * .57f, h * .38f, w * .62f, h * .40f, w * .73f, h * .24f);
            paint.setColor(0xFF2878C8); paint.setStrokeWidth(Math.max(8, w * .022f)); paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND); paint.setStyle(Paint.Style.STROKE);
            canvas.drawPath(route, paint);
            paint.setStyle(Paint.Style.FILL);
            drawMarker(canvas, w * .24f, h * .78f, 0xFF176B63, Math.max(11, w * .028f));
            drawMarker(canvas, w * .73f, h * .24f, 0xFF2878C8, Math.max(12, w * .03f));
        } else {
            drawMarker(canvas, w * .68f, h * .43f, 0xFF176B63, Math.max(12, w * .032f));
        }
    }

    private void drawMarker(Canvas canvas, float x, float y, int color, float radius) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55FFFFFF);
        canvas.drawCircle(x, y, radius * 1.8f, paint);
        paint.setColor(color);
        canvas.drawCircle(x, y, radius, paint);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(x, y, radius * .38f, paint);
    }
}
