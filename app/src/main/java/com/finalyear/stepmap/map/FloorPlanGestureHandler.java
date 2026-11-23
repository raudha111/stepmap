
package com.finalyear.stepmap.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.Log;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;

import java.util.ArrayList;
import java.util.List;

/**
 * Owns map transforms and the view's pan/zoom touch gesture state.
 */
public class FloorPlanGestureHandler {
    private static final String TAG = "FloorGestureHandler";
    private static final float MAX_ZOOM = 5f;

    private final View view;
    private Bitmap bitmap;
    private final Matrix imageMatrix = new Matrix();
    private final RectF imageBounds = new RectF();

    private final int touchSlop;
    private final ScaleGestureDetector scaleDetector;

    private float fitScale = 1f;
    private float currentScale = 1f;

    private float lastTouchX;
    private float lastTouchY;

    private float downX;
    private float downY;

    private boolean gestureMoved;

    public FloorPlanGestureHandler(
            Context context,
            View view,
            Bitmap bitmap
    ) {
        this.view = view;
        this.bitmap = bitmap;

        touchSlop = ViewConfiguration
                .get(context)
                .getScaledTouchSlop();

        scaleDetector = new ScaleGestureDetector(
                context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {

                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {

                        float newScale = currentScale
                                * detector.getScaleFactor();

                        newScale = Math.max(
                                fitScale,
                                Math.min(newScale, fitScale * MAX_ZOOM)
                        );

                        float factor = newScale / currentScale;

                        imageMatrix.postScale(
                                factor,
                                factor,
                                detector.getFocusX(),
                                detector.getFocusY()
                        );

                        currentScale = newScale;

                        clampImagePosition(FloorPlanGestureHandler.this.bitmap);
                        view.invalidate();

                        return true;
                    }
                }
        );
    }

    // ---------------------------------------------------------
    // Map transformation
    // ---------------------------------------------------------

    public Matrix getImageMatrix() {
        return imageMatrix;
    }

    public void setBitmap(Bitmap bitmap) {
        this.bitmap = bitmap;
        resetZoom(bitmap, view.getWidth(), view.getHeight());
    }

    public void resetZoom(
            Bitmap bitmap,
            int width,
            int height
    ) {
        if (bitmap == null || width == 0 || height == 0) {
            return;
        }

        float scaleX = (float) width / bitmap.getWidth();
        float scaleY = (float) height / bitmap.getHeight();

        fitScale = Math.min(scaleX, scaleY);
        currentScale = fitScale;

        float left = (width - bitmap.getWidth() * fitScale) / 2f;
        float top = (height - bitmap.getHeight() * fitScale) / 2f;

        imageMatrix.reset();
        imageMatrix.setScale(fitScale, fitScale);
        imageMatrix.postTranslate(left, top);
    }

    public void centerOnBitmapPosition(
            Bitmap bitmap,
            PointF bitmapPosition,
            int width,
            int height
    ) {
        if (bitmap == null
                || bitmapPosition == null
                || width == 0
                || height == 0) {
            return;
        }

        float[] screenPosition = {
                bitmapPosition.x,
                bitmapPosition.y
        };

        imageMatrix.mapPoints(screenPosition);

        imageMatrix.postTranslate(
                width / 2f - screenPosition[0],
                height / 2f - screenPosition[1]
        );

        clampImagePosition(bitmap);
        view.invalidate();
    }

    private void clampImagePosition(Bitmap bitmap) {

        if (bitmap == null) {
            return;
        }

        imageMatrix.mapRect(
                imageBounds,
                new RectF(
                        0,
                        0,
                        bitmap.getWidth(),
                        bitmap.getHeight()
                )
        );

        float dx = 0;
        float dy = 0;

        if (imageBounds.width() <= view.getWidth()) {
            dx = (view.getWidth() - imageBounds.width()) / 2f
                    - imageBounds.left;

        } else if (imageBounds.left > 0) {
            dx = -imageBounds.left;

        } else if (imageBounds.right < view.getWidth()) {
            dx = view.getWidth() - imageBounds.right;
        }

        if (imageBounds.height() <= view.getHeight()) {
            dy = (view.getHeight() - imageBounds.height()) / 2f
                    - imageBounds.top;

        } else if (imageBounds.top > 0) {
            dy = -imageBounds.top;

        } else if (imageBounds.bottom < view.getHeight()) {
            dy = view.getHeight() - imageBounds.bottom;
        }

        imageMatrix.postTranslate(dx, dy);
    }

    // ---------------------------------------------------------
    // Touch handling
    // ---------------------------------------------------------

    public boolean onTouchEvent(
            MotionEvent event,
            Bitmap bitmap,
            NodePlacementController placementController
    ) {
        scaleDetector.onTouchEvent(event);

        switch (event.getActionMasked()) {

            case MotionEvent.ACTION_DOWN:

                downX = event.getX();
                downY = event.getY();

                lastTouchX = downX;
                lastTouchY = downY;

                gestureMoved = false;

                requestParentDisallowIntercept(true);

                return true;

            case MotionEvent.ACTION_MOVE:

                if (Math.hypot(
                        event.getX() - downX,
                        event.getY() - downY
                ) > touchSlop) {
                    gestureMoved = true;
                }

                if (!scaleDetector.isInProgress()
                        && event.getPointerCount() == 1) {

                    float deltaX = event.getX() - lastTouchX;
                    float deltaY = event.getY() - lastTouchY;

                    imageMatrix.postTranslate(deltaX, deltaY);

                    clampImagePosition(bitmap);

                    lastTouchX = event.getX();
                    lastTouchY = event.getY();

                    view.invalidate();
                }

                return true;

            case MotionEvent.ACTION_POINTER_DOWN:

                gestureMoved = true;
                requestParentDisallowIntercept(true);

                return true;

            case MotionEvent.ACTION_POINTER_UP:

                gestureMoved = true;

                if (event.getPointerCount() > 2) {

                    int index = event.getActionIndex() == 0
                            ? 1
                            : 0;

                    lastTouchX = event.getX(index);
                    lastTouchY = event.getY(index);
                }

                return true;

            case MotionEvent.ACTION_UP:

                if (!gestureMoved) {

                    Log.d(TAG, "Tap detected: x=" + event.getX()
                            + ", y=" + event.getY()
                            + ", gestureMoved=" + gestureMoved
                            + ", bitmap=" + (bitmap != null));

                    placementController.handleTap(
                            event.getX(),
                            event.getY(),
                            imageMatrix
                    );
                }

                requestParentDisallowIntercept(false);

                view.performClick();

                return true;

            case MotionEvent.ACTION_CANCEL:

                gestureMoved = true;

                requestParentDisallowIntercept(false);

                return true;

            default:
                return true;
        }
    }

    // ---------------------------------------------------------
    // Parent touch interception
    // ---------------------------------------------------------

    private void requestParentDisallowIntercept(boolean disallow) {

        ViewParent parent = view.getParent();

        if (parent != null) {
            parent.requestDisallowInterceptTouchEvent(disallow);
        }
    }
}
