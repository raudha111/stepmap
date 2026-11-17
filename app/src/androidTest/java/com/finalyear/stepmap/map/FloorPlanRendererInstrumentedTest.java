package com.finalyear.stepmap.map;

import android.graphics.Matrix;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class FloorPlanRendererInstrumentedTest {

    @Test
    public void autoMarkerScaleUsesFullMapTransformAndCapsAtCurrentSize() {
        Matrix zoomedOut = new Matrix();
        zoomedOut.setValues(new float[]{0.5f, 0f, 100f, 0f, 0.5f, 200f, 0f, 0f, 1f});
        assertEquals(0.5f, FloorPlanRenderer.autoMarkerScale(zoomedOut), 0.0001f);

        Matrix normalZoom = new Matrix();
        assertEquals(1f, FloorPlanRenderer.autoMarkerScale(normalZoom), 0.0001f);

        Matrix zoomedIn = new Matrix();
        zoomedIn.setValues(new float[]{2f, 0f, 0f, 0f, 2f, 0f, 0f, 0f, 1f});
        assertEquals(1f, FloorPlanRenderer.autoMarkerScale(zoomedIn), 0.0001f);

        // Unequal axis scales prove the calculation is not based on MSCALE_X alone.
        Matrix nonUniform = new Matrix();
        nonUniform.setValues(new float[]{1f, 0f, 0f, 0f, 0.25f, 0f, 0f, 0f, 1f});
        assertEquals(0.5f, FloorPlanRenderer.autoMarkerScale(nonUniform), 0.0001f);
    }
}
