package com.finalyear.stepmap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.finalyear.stepmap.data.BuildingRepository;
import com.finalyear.stepmap.data.DemoContentRepository;
import com.finalyear.stepmap.data.FloorRepository;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Room;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class NavigationFlowInstrumentedTest {
    private static final String DATABASE = "stepmap_navigation_stage6_test.db";

    private Context context;
    private DatabaseHelper helper;
    private AppState state;
    private ActivityScenario<NavigationFlowTestActivity> scenario;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(DATABASE);
        helper = new DatabaseHelper(context, DATABASE);

        FloorRepository floors = new FloorRepository(helper);
        BuildingRepository buildings = new BuildingRepository(helper, floors, new DemoContentRepository());
        NodeRepository nodes = new NodeRepository(helper);
        WalkPathRepository paths = new WalkPathRepository(helper, nodes);
        RoomRepository rooms = new RoomRepository(helper, nodes, paths);

        Floor floor = floors.findFloor("floor001");
        Building building = buildings.findBuilding("build001");
        assertNotNull(floor);
        assertNotNull(building);

        state = new AppState();
        state.setSelectedBuilding(building);
        state.setSelectedFloorRecord(floor);
        state.setUserPosition(new Node("USER_POSITION", "Your Position",
                new MapCoordinate(800, 800), "USER_POSITION", floor.getFloorId()));
        Room room = rooms.createRoom(floor.getFloorId(), "Room 201", null,
                new MapCoordinate(1600, 1200));
        assertEquals(1, rooms.searchRooms(floor.getFloorId(), "Room 201").size());
        state.setSelectedDestinationNode(nodes.findNode(room.getNodeId()));
        state.setSelectedDestination("Room 201");
        helper.close();
        helper = null;

        NavigationFlowTestActivity.configure(context, DATABASE, state);
        scenario = ActivityScenario.launch(NavigationFlowTestActivity.class);
    }

    @After
    public void tearDown() {
        if (scenario != null) scenario.close();
        if (helper != null) helper.close();
        context.deleteDatabase(DATABASE);
    }

    @Test
    public void persistedDestinationHandoffLoadsFloorAndDrawsOnlyPlaceholderAndDestination() {
        scenario.onActivity(activity -> {
            android.widget.Button start = activity.findViewById(R.id.navigation_preview_button);
            assertEquals("Start Navigation", start.getText().toString());
            start.performClick();
            assertEquals(Screen.NAVIGATION, NavigationFlowTestActivity.lastShownScreen);
            assertEquals("NODE_001", state.getSelectedDestinationNode().getNodeId());
            assertEquals("floor001", state.getSelectedDestinationNode().getFloorId());
            assertEquals("floor001", state.getSelectedFloorId());
        });

        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        scenario.onActivity(activity -> {
            android.widget.TextView destination = activity.findViewById(R.id.navigation_destination);
            android.widget.TextView floorContext = activity.findViewById(R.id.navigation_floor_context);
            android.widget.TextView status = activity.findViewById(R.id.navigation_status);
            assertEquals("Room 201", destination.getText().toString());
            assertEquals("FSKM CS1 Building · Floor 2", floorContext.getText().toString());
            assertTrue(status.getText().toString().contains("no persisted connection"));

            FloorPlanView map = activity.findViewById(R.id.navigation_map);
            assertNotNull(map.getMapMetadata());
            assertEquals("floor_plan_redraw", map.getMapMetadata().getImageReference());
            assertNotNull(map.getBitmapPosition(state.getSelectedDestinationNode().getCoordinate()));
            assertNotNull(map.getBitmapPosition(state.getUserPosition().getCoordinate()));
            assertEquals(0, count("TB_EDGE"));

            int width = map.getWidth();
            int height = map.getHeight();
            assertTrue(width > 0 && height > 0);
            Bitmap rendered = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            map.draw(new Canvas(rendered));
            assertTrue("Existing AppState user-position marker should be visible", countColor(rendered,
                    Color.rgb(46, 180, 100)) > 20);
            assertTrue("Destination marker should be visible", countColor(rendered,
                    Color.rgb(112, 67, 225)) > 20);
            rendered.recycle();
        });
    }

    @Test
    public void startNavigationRequiresSameFloorVisualPlaceholder() {
        state.setUserPosition(new Node("USER_POSITION", "Your Position",
                new MapCoordinate(800, 800), "USER_POSITION", "another-floor"));
        scenario.onActivity(activity -> {
            activity.findViewById(R.id.navigation_preview_button).performClick();
            assertEquals(null, NavigationFlowTestActivity.lastShownScreen);
        });
    }

    @Test
    public void startNavigationRequiresSelectedDestination() {
        state.clearSelectedDestinationNode();
        state.setSelectedDestination("");
        scenario.onActivity(activity -> {
            activity.findViewById(R.id.navigation_preview_button).performClick();
            assertEquals(null, NavigationFlowTestActivity.lastShownScreen);
        });
    }

    @Test
    public void navigationWithoutUserPositionClearsRoute() {
        state.clearUserPosition();
        scenario.onActivity(activity -> activity.showScreen(Screen.NAVIGATION, false));
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        scenario.onActivity(activity -> {
            TextView status = activity.findViewById(R.id.navigation_status);
            assertTrue(status.getText().toString().contains("No valid user position is available"));
            assertTrue(calculatedRouteIds(NavigationFlowTestActivity.activeNavigationScreen).isEmpty());
            FloorPlanView map = activity.findViewById(R.id.navigation_map);
            assertEquals(null, displayedPosition(map));
        });
    }

    @Test
    public void invalidDestinationDoesNotDisplayRoute() {
        state.clearSelectedDestinationNode();
        scenario.onActivity(activity -> activity.showScreen(Screen.NAVIGATION, false));
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        scenario.onActivity(activity -> {
            assertTrue(activity.<TextView>findViewById(R.id.navigation_status).getText().toString()
                    .contains("not a persisted room node"));
            assertTrue(calculatedRouteIds(NavigationFlowTestActivity.activeNavigationScreen).isEmpty());
        });
    }

    @Test
    public void unconnectedRoomIsUnreachableEvenWhenPositionMatchesItsNode() {
        state.setUserPosition(new Node("USER_POSITION", "Your Position",
                new MapCoordinate(1600, 1200), "USER_POSITION", "floor001"));
        scenario.onActivity(activity -> activity.showScreen(Screen.NAVIGATION, false));
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        scenario.onActivity(activity -> {
            assertTrue(activity.<TextView>findViewById(R.id.navigation_status).getText().toString()
                    .contains("no persisted connection"));
            assertTrue(calculatedRouteIds(NavigationFlowTestActivity.activeNavigationScreen).isEmpty());
        });
    }

    @Test
    public void calculatedRouteIsRenderedAsRouteOnlyLineAndDoesNotExposePersistedGraphMarkers() {
        helper = new DatabaseHelper(context, DATABASE);
        NodeRepository nodes = new NodeRepository(helper);
        WalkPathRepository paths = new WalkPathRepository(helper, nodes);
        Node destination = nodes.findNode(state.getSelectedDestinationNode().getNodeId());
        Node start = nodes.createNode("floor001", "Route start", new MapCoordinate(500, 600),
                "INTERSECTION", false);
        paths.saveConnection("floor001", java.util.Arrays.asList(start,
                new Node("__AUTO_PREVIEW_ROUTE__", "preview", new MapCoordinate(1000, 1000),
                        "INTERSECTION", "floor001", true), destination));

        Node unrelatedA = nodes.createNode("floor001", "Unrelated A", new MapCoordinate(3500, 3000),
                "INTERSECTION", false);
        Node unrelatedB = nodes.createNode("floor001", "Unrelated B", new MapCoordinate(4200, 3000),
                "INTERSECTION", false);
        paths.saveConnection("floor001", java.util.Arrays.asList(unrelatedA, unrelatedB));

        state.setUserPosition(new Node("USER_POSITION", "Your Position",
                new MapCoordinate(500, 600), "USER_POSITION", "floor001"));
        helper.close();
        helper = null;

        scenario.onActivity(activity -> {
            activity.findViewById(R.id.navigation_preview_button).performClick();
            assertEquals(Screen.NAVIGATION, NavigationFlowTestActivity.lastShownScreen);
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        scenario.onActivity(activity -> {
            FloorPlanView map = activity.findViewById(R.id.navigation_map);
            Bitmap rendered = Bitmap.createBitmap(map.getWidth(), map.getHeight(), Bitmap.Config.ARGB_8888);
            map.draw(new Canvas(rendered));
            assertEquals(java.util.Arrays.asList(start.getNodeId(), "AUTO_001", destination.getNodeId()),
                    calculatedRouteIds(NavigationFlowTestActivity.activeNavigationScreen));
            assertTrue("The calculated route should be drawn", countColor(rendered,
                    Color.rgb(74, 144, 226)) > 20);
            assertTrue("The map must render the exact AppState user-position node",
                    displayedPosition(map) == state.getUserPosition());
            assertEquals(500, state.getUserPosition().getCoordinate().getXCoord(), 0.001);
            assertEquals(600, state.getUserPosition().getCoordinate().getYCoord(), 0.001);
            TextView status = activity.findViewById(R.id.navigation_status);
            assertTrue(status.getText().toString().contains("Calculated route displayed"));
            rendered.recycle();

            state.clearUserPosition();
            NavigationFlowTestActivity.activeNavigationScreen.bind();
            assertTrue("A failed recalculation must clear the previous route",
                    calculatedRouteIds(NavigationFlowTestActivity.activeNavigationScreen).isEmpty());
            assertTrue(activity.<TextView>findViewById(R.id.navigation_status).getText().toString()
                    .contains("No valid user position is available"));
        });
    }

    private int count(String table) {
        DatabaseHelper dbHelper = new DatabaseHelper(context, DATABASE);
        try (android.database.Cursor cursor = dbHelper.getReadableDatabase()
                .rawQuery("SELECT COUNT(*) FROM " + table, null)) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        } finally {
            dbHelper.close();
        }
    }

    private int countColor(Bitmap bitmap, int color) {
        int count = 0;
        for (int y = 0; y < bitmap.getHeight(); y++) {
            for (int x = 0; x < bitmap.getWidth(); x++) {
                if (bitmap.getPixel(x, y) == color) count++;
            }
        }
        return count;
    }

    private java.util.List<String> nodeIds(java.util.List<Node> route) {
        java.util.ArrayList<String> ids = new java.util.ArrayList<>();
        for (Node node : route) ids.add(node.getNodeId());
        return ids;
    }

    @SuppressWarnings("unchecked")
    private java.util.List<String> calculatedRouteIds(com.finalyear.stepmap.screens.NavigationScreen screen) {
        try {
            java.lang.reflect.Field field = screen.getClass().getDeclaredField("calculatedRouteNodes");
            field.setAccessible(true);
            return nodeIds((java.util.List<Node>) field.get(screen));
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private Node displayedPosition(FloorPlanView map) {
        try {
            java.lang.reflect.Field field = FloorPlanView.class.getDeclaredField("userPosition");
            field.setAccessible(true);
            return (Node) field.get(map);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }
}
