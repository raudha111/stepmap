
package com.finalyear.stepmap.animation;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;

public final class PressScaleAnimation {

    private PressScaleAnimation() {
        // Prevent instantiation.
    }

    public static void attach(View view) {

        view.setOnTouchListener((v, event) -> {

            switch (event.getAction()) {

                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.92f)
                            .scaleY(0.92f)
                            .setDuration(80)
                            .start();
                    break;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(180)
                            .setInterpolator(new OvershootInterpolator(3f))
                            .start();
                    break;
            }

            return false;
        });
    }
}
