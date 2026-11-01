
package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;

public class FloorPlanView extends View {

    private static final String TAG = "FloorPlanView";

    private static final int MAX_BITMAP_SIZE = 2048;
    private static final float GRID_SPACING = 100f;

    private Bitmap floorPlan;
    private Paint imagePaint;
    private Paint gridPaint;

    private RectF destination;

    public FloorPlanView(Context context, AttributeSet attrs) {
        super(context, attrs);

        loadFloorPlan();

        imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        imagePaint.setFilterBitmap(true);

        gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gridPaint.setColor(Color.GRAY);
        gridPaint.setStrokeWidth(1f);
        gridPaint.setAlpha(120);

        destination = new RectF();
    }

    private void loadFloorPlan() {

        BitmapFactory.Options options = new BitmapFactory.Options();

        // Read image dimensions without loading the bitmap.
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(
                getResources(),
                R.drawable.floor_plan,
                options
        );

        int originalWidth = options.outWidth;
        int originalHeight = options.outHeight;

        if (originalWidth <= 0 || originalHeight <= 0) {
            Log.e(TAG, "Unable to read floor plan dimensions.");
            return;
        }

        // Choose a sampling size to keep the bitmap manageable.
        int sampleSize = 1;

        while (originalWidth / sampleSize > MAX_BITMAP_SIZE
                || originalHeight / sampleSize > MAX_BITMAP_SIZE) {
            sampleSize *= 2;
        }

        options.inJustDecodeBounds = false;
        options.inSampleSize = sampleSize;

        // Do not scale the image according to screen density.
        options.inScaled = false;

        floorPlan = BitmapFactory.decodeResource(
                getResources(),
                R.drawable.floor_plan,
                options
        );

        if (floorPlan != null) {
            Log.d(TAG, "Original image: "
                    + originalWidth + " x " + originalHeight);

            Log.d(TAG, "Decoded image: "
                    + floorPlan.getWidth() + " x " + floorPlan.getHeight());

            Log.d(TAG, "Bitmap memory: "
                    + floorPlan.getByteCount() / (1024 * 1024) + " MB");

            Log.d(TAG, "Sampling size: " + sampleSize);
        } else {
            Log.e(TAG, "Failed to decode floor plan.");
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (floorPlan == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }

        // Preserve the original image aspect ratio.
        float scale = Math.min(
                (float) getWidth() / floorPlan.getWidth(),
                (float) getHeight() / floorPlan.getHeight()
        );

        float imageWidth = floorPlan.getWidth() * scale;
        float imageHeight = floorPlan.getHeight() * scale;

        float left = (getWidth() - imageWidth) / 2f;
        float top = (getHeight() - imageHeight) / 2f;

        destination.set(
                left,
                top,
                left + imageWidth,
                top + imageHeight
        );

        // Draw floor plan.
        canvas.drawBitmap(floorPlan, null, destination, imagePaint);

        // Draw grid using image coordinates.
        float gridSpacing = GRID_SPACING * scale;

        if (gridSpacing <= 0) {
            return;
        }

        for (float x = left; x <= left + imageWidth; x += gridSpacing) {
            canvas.drawLine(
                    x, top,
                    x, top + imageHeight,
                    gridPaint
            );
        }

        for (float y = top; y <= top + imageHeight; y += gridSpacing) {
            canvas.drawLine(
                    left, y,
                    left + imageWidth, y,
                    gridPaint
            );
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();

        if (floorPlan != null && !floorPlan.isRecycled()) {
            floorPlan.recycle();
            floorPlan = null;
        }
    }
}
