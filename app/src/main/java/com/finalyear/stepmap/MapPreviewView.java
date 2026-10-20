package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/** Empty map canvas that labels missing floor-plan data instead of drawing a fabricated map. */
public class MapPreviewView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String message = "Floor plan unavailable";

    public MapPreviewView(Context context) { super(context); init(); }
    public MapPreviewView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); init(); }
    public MapPreviewView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) { super(context, attrs, defStyleAttr); init(); }

    private void init() {
        setContentDescription(message);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public void setMessage(String message) {
        this.message = message == null ? "Floor plan unavailable" : message;
        setContentDescription(this.message.replace('\n', ' '));
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(ContextCompat.getColor(getContext(), R.color.map_placeholder));
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        paint.setColor(ContextCompat.getColor(getContext(), R.color.map_placeholder_mark));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(getResources().getDisplayMetrics().density * 2f);
        canvas.drawRoundRect(centerX - 25, centerY - 33, centerX + 25, centerY + 28, 7, 7, paint);
        canvas.drawLine(centerX - 14, centerY - 12, centerX + 14, centerY - 12, paint);
        canvas.drawLine(centerX - 14, centerY, centerX + 8, centerY, paint);
        paint.setStyle(Paint.Style.FILL);

        String[] lines = message.split("\\n");
        paint.setColor(ContextCompat.getColor(getContext(), R.color.text_secondary));
        paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(15f * getResources().getDisplayMetrics().scaledDensity);
        float baseY = centerY + 62;
        for (int i = 0; i < lines.length; i++) canvas.drawText(lines[i], centerX, baseY + i * 22f, paint);
    }
}
