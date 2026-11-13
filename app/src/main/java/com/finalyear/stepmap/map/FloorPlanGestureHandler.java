package com.finalyear.stepmap.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;

/** Owns map transforms and the view's pan/zoom touch gesture state. */
public class FloorPlanGestureHandler {
    private static final float MAX_ZOOM = 5f;
    private final View view;
    private final Matrix imageMatrix = new Matrix();
    private final RectF imageBounds = new RectF();
    private final int touchSlop;
    private final ScaleGestureDetector scaleDetector;
    private float fitScale = 1f;
    private float currentScale = 1f;
    private float lastTouchX, lastTouchY, downX, downY;
    private boolean gestureMoved;

    public FloorPlanGestureHandler(Context context, View view, Bitmap bitmap) {
        this.view = view;
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override public boolean onScale(ScaleGestureDetector detector) {
                        float newScale = currentScale * detector.getScaleFactor();
                        newScale = Math.max(fitScale, Math.min(newScale, fitScale * MAX_ZOOM));
                        float factor = newScale / currentScale;
                        imageMatrix.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
                        currentScale = newScale;
                        clampImagePosition(bitmap);
                        view.invalidate();
                        return true;
                    }
                });
    }

    public Matrix getImageMatrix() { return imageMatrix; }

    public void resetZoom(Bitmap bitmap, int width, int height) {
        if (bitmap == null || width == 0 || height == 0) return;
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

    private void clampImagePosition(Bitmap bitmap) {
        if (bitmap == null) return;
        imageMatrix.mapRect(imageBounds, new RectF(0, 0, bitmap.getWidth(), bitmap.getHeight()));
        float dx = 0, dy = 0;
        if (imageBounds.width() <= view.getWidth()) dx = (view.getWidth() - imageBounds.width()) / 2f - imageBounds.left;
        else if (imageBounds.left > 0) dx = -imageBounds.left;
        else if (imageBounds.right < view.getWidth()) dx = view.getWidth() - imageBounds.right;
        if (imageBounds.height() <= view.getHeight()) dy = (view.getHeight() - imageBounds.height()) / 2f - imageBounds.top;
        else if (imageBounds.top > 0) dy = -imageBounds.top;
        else if (imageBounds.bottom < view.getHeight()) dy = view.getHeight() - imageBounds.bottom;
        imageMatrix.postTranslate(dx, dy);
    }

    public boolean onTouchEvent(MotionEvent event, Bitmap bitmap, NodePlacementController placementController) {
        scaleDetector.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastTouchX = event.getX();
                downY = lastTouchY = event.getY();
                gestureMoved = false;
                requestParentDisallowIntercept(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (Math.hypot(event.getX() - downX, event.getY() - downY) > touchSlop) gestureMoved = true;
                if (!scaleDetector.isInProgress() && event.getPointerCount() == 1) {
                    imageMatrix.postTranslate(event.getX() - lastTouchX, event.getY() - lastTouchY);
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
                    int index = event.getActionIndex() == 0 ? 1 : 0;
                    lastTouchX = event.getX(index);
                    lastTouchY = event.getY(index);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!gestureMoved) placementController.handleTap(event.getX(), event.getY(), imageMatrix);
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

    private void requestParentDisallowIntercept(boolean disallow) {
        ViewParent parent = view.getParent();
        if (parent != null) parent.requestDisallowInterceptTouchEvent(disallow);
    }
}
