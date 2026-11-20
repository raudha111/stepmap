package com.finalyear.stepmap.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.PointF;

import androidx.test.platform.app.InstrumentationRegistry;

import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.MapMetadata;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.map.NodePlacementController;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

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

    @Test
    public void routeLineUsesAutoNodeGeometryWithoutDrawingGraphNodeMarkersOrOtherEdges() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        FloorPlanRenderer renderer = new FloorPlanRenderer(context);
        renderer.setMapMetadata(new MapMetadata("floor_plan_redraw", 6069, 4233, 0.054834, true));
        assertTrue(renderer.getFloorPlan() != null);
        int width = 900;
        int height = 700;
        Bitmap rendered = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Matrix imageMatrix = new Matrix();
        imageMatrix.setScale(0.1f, 0.1f);
        imageMatrix.postTranslate(100, 80);

        Node a = node("A", 600, 600);
        Node auto = node("AUTO_001", 1200, 1300);
        Node destination = node("DEST", 1800, 600);
        Node user = new Node("USER_POSITION", "Position", new MapCoordinate(600, 1600),
                "USER_POSITION", "floor001");
        renderer.draw(new Canvas(rendered), width, height, imageMatrix,
                Collections.singletonList(destination), Collections.emptyList(),
                Collections.emptyList(), Arrays.asList(a, auto, destination),
                user, new LinkedHashSet<>(), null);

        PointF aScreen = screenPosition(renderer, imageMatrix, a);
        PointF autoScreen = screenPosition(renderer, imageMatrix, auto);
        PointF destinationScreen = screenPosition(renderer, imageMatrix, destination);
        PointF userScreen = screenPosition(renderer, imageMatrix, user);
        assertTrue("Route must include the segment to the AUTO node",
                countNear(rendered, Color.rgb(74, 144, 226), midpoint(aScreen, autoScreen), 8) > 0);
        assertTrue("Route must include the segment from the AUTO node",
                countNear(rendered, Color.rgb(74, 144, 226), midpoint(autoScreen, destinationScreen), 8) > 0);
        assertTrue("Destination marker should be visible",
                countNear(rendered, Color.rgb(112, 67, 225), destinationScreen, 12) > 20);
        assertTrue("User-position marker should be visible",
                countNear(rendered, Color.rgb(46, 180, 100), userScreen, 12) > 20);
        assertEquals("AUTO node must not be drawn as an individual gray marker", 0,
                countNear(rendered, Color.GRAY, autoScreen, 5));
        assertEquals("Ordinary start/intersection must not be drawn as an individual marker", 0,
                countNear(rendered, Color.rgb(112, 67, 225), aScreen, 5));
        PointF unrelatedEdgeMidpoint = new PointF(292.5f, 230f);
        assertEquals("Unselected persisted edges must not be rendered", 0,
                countNear(rendered, Color.rgb(74, 144, 226), unrelatedEdgeMidpoint, 8));

        rendered.recycle();
        renderer.release();
    }

    @Test
    public void existingAuthoringHitTestStillExcludesAutoNodesAndHonoursManualSelection() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        FloorPlanRenderer renderer = new FloorPlanRenderer(context);
        renderer.setMapMetadata(new MapMetadata("floor_plan_redraw", 6069, 4233, 0.054834, true));
        NodePlacementController controller = new NodePlacementController(renderer, context.getResources());
        Matrix matrix = new Matrix();
        matrix.setScale(0.1f, 0.1f);
        matrix.postTranslate(100, 80);
        Node auto = node("AUTO_001", 1200, 1300);
        Node manual = node("NODE_001", 1600, 1300);
        float[] autoScreen = mappedPosition(renderer, matrix, auto);
        float[] manualScreen = mappedPosition(renderer, matrix, manual);

        controller.setNodes(Collections.singletonList(auto));
        assertEquals(null, controller.findNodeNearScreen(autoScreen[0], autoScreen[1], matrix, null, 30));
        controller.setNodes(Collections.singletonList(manual));
        assertEquals(manual, controller.findNodeNearScreen(
                manualScreen[0], manualScreen[1], matrix, null, 30));
        assertEquals(null, controller.findNodeNearScreen(
                manualScreen[0], manualScreen[1], matrix, manual, 30));
        renderer.release();
    }

    private Node node(String id, double x, double y) {
        return new Node(id, id, new MapCoordinate(x, y), "INTERSECTION", "floor001",
                id.startsWith("AUTO_"));
    }

    private PointF screenPosition(FloorPlanRenderer renderer, Matrix matrix, Node node) {
        PointF bitmap = renderer.getBitmapPosition(node.getCoordinate());
        float[] point = {bitmap.x, bitmap.y};
        matrix.mapPoints(point);
        return new PointF(point[0], point[1]);
    }

    private float[] mappedPosition(FloorPlanRenderer renderer, Matrix matrix, Node node) {
        PointF bitmap = renderer.getBitmapPosition(node.getCoordinate());
        float[] point = {bitmap.x, bitmap.y};
        matrix.mapPoints(point);
        return point;
    }

    private PointF midpoint(PointF a, PointF b) {
        return new PointF((a.x + b.x) / 2f, (a.y + b.y) / 2f);
    }

    private int countNear(Bitmap bitmap, int color, PointF center, int radius) {
        int count = 0;
        for (int y = Math.max(0, (int) center.y - radius);
             y <= Math.min(bitmap.getHeight() - 1, (int) center.y + radius); y++) {
            for (int x = Math.max(0, (int) center.x - radius);
                 x <= Math.min(bitmap.getWidth() - 1, (int) center.x + radius); x++) {
                if (bitmap.getPixel(x, y) == color) count++;
            }
        }
        return count;
    }
}
