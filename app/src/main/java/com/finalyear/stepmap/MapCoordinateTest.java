package com.finalyear.stepmap;

import android.graphics.PointF;

import com.finalyear.stepmap.model.MapMetadata;
import com.finalyear.stepmap.utils.MapCoordinateTransformer;

public class MapCoordinateTest {

    public static void runTest() {

        //Metre Per Pixel
        MapMetadata metadata = new MapMetadata(
                6069,
                4233,
                0.054834,
                false
        );

        MapCoordinateTransformer transformer =
                new MapCoordinateTransformer(metadata);

        int bitmapWidth = 3035;
        int bitmapHeight = 2117;

        PointF bitmapPoint = transformer.originalToBitmap(
                0,
                4233,
                bitmapWidth,
                bitmapHeight
        );

        PointF originalPoint = transformer.bitmapToOriginal(
                bitmapPoint.x,
                bitmapPoint.y,
                bitmapWidth,
                bitmapHeight
        );

        System.out.println(
                "Bitmap coordinates: "
                        + bitmapPoint.x + ", " + bitmapPoint.y
        );

        System.out.println(
                "Original coordinates: "
                        + originalPoint.x + ", " + originalPoint.y
        );
    }
}