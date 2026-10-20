package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

/** Drawable-style stacked isometric floor sections; section count comes from supplied floor metadata. */
public class IsometricBuildingView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int floorCount;

    public IsometricBuildingView(Context context) { super(context); }
    public IsometricBuildingView(Context context, @Nullable AttributeSet attrs) { super(context, attrs); }

    public void setFloorCount(int floorCount) {
        this.floorCount = Math.max(0, floorCount);
        setContentDescription("Isometric building illustration with " + this.floorCount + " floor section" + (this.floorCount == 1 ? "" : "s") + " represented by available floor data");
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (floorCount == 0 || getWidth() <= 0 || getHeight() <= 0) return;

        float density = getResources().getDisplayMetrics().density;
        float centerX = getWidth() * .50f;
        float width = Math.min(getWidth() * .64f, 128f * density);
        float depth = Math.min(width * .30f, 38f * density);
        float sectionHeight = 17f * density;
        float rise = Math.min(47f * density, Math.max(32f * density, (getHeight() - depth) / Math.max(1, floorCount)));
        float total = depth + (floorCount - 1) * rise + sectionHeight;
        float bottom = (getHeight() + total) / 2f;
        float left = centerX - width / 2f;

        for (int index = 0; index < floorCount; index++) {
            float y = bottom - sectionHeight - depth - index * rise;
            drawSection(canvas, left, y, width, depth, sectionHeight, index);
        }
    }

    private void drawSection(Canvas canvas, float left, float top, float width, float depth, float height, int index) {
        float x1 = left;
        float x2 = left + width * .72f;
        float x3 = left + width;
        float midX = left + width * .36f;
        float midY = top + depth * .5f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ContextCompat.getColor(getContext(), index % 2 == 0 ? R.color.building_front : R.color.building_front_alt));
        Path front = new Path();
        front.moveTo(x1, midY); front.lineTo(midX, top + depth); front.lineTo(midX, top + depth + height); front.lineTo(x1, midY + height); front.close();
        canvas.drawPath(front, paint);

        paint.setColor(ContextCompat.getColor(getContext(), R.color.building_side));
        Path side = new Path();
        side.moveTo(midX, top + depth); side.lineTo(x3, midY); side.lineTo(x3, midY + height); side.lineTo(midX, top + depth + height); side.close();
        canvas.drawPath(side, paint);

        paint.setColor(ContextCompat.getColor(getContext(), R.color.building_top));
        Path roof = new Path();
        roof.moveTo(x1, midY); roof.lineTo(left + width * .28f, top); roof.lineTo(x3, midY); roof.lineTo(left + width * .72f, top + depth); roof.close();
        canvas.drawPath(roof, paint);

        paint.setColor(ContextCompat.getColor(getContext(), R.color.building_outline));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(getResources().getDisplayMetrics().density);
        canvas.drawPath(front, paint);
        canvas.drawPath(side, paint);
        canvas.drawPath(roof, paint);
        paint.setStyle(Paint.Style.FILL);
    }
}
