package com.finalyear.stepmap;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.Nullable;

import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.MapMetadata;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.screens.NavigationScreen;
import com.finalyear.stepmap.screens.ScreenHost;
import com.finalyear.stepmap.screens.SearchScreen;
import com.finalyear.stepmap.state.AppState;

/** Debug-only host for exercising the real SearchScreen → NavigationScreen handoff. */
public final class NavigationFlowTestActivity extends Activity implements ScreenHost {
    static Context targetContext;
    static String databaseName;
    static AppState configuredState;
    static Screen lastShownScreen;
    static NavigationScreen activeNavigationScreen;

    private DatabaseHelper databaseHelper;
    private AppState state;
    private NodeRepository nodeRepository;
    private WalkPathRepository walkPathRepository;
    private RoomRepository roomRepository;

    static void configure(Context context, String dbName, AppState appState) {
        targetContext = context;
        databaseName = dbName;
        configuredState = appState;
        lastShownScreen = null;
        activeNavigationScreen = null;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        state = configuredState;
        databaseHelper = new DatabaseHelper(targetContext, databaseName);

        nodeRepository = new NodeRepository(databaseHelper);
        walkPathRepository = new WalkPathRepository(databaseHelper, nodeRepository);
        roomRepository = new RoomRepository(databaseHelper, nodeRepository, walkPathRepository);

        setContentView(R.layout.activity_search);
        applyFloorMetadata(R.id.floorPlanView);
        new SearchScreen(this, state, nodeRepository, walkPathRepository, roomRepository,
                new DialogManager(this), this).bind();
    }

    @Override
    public void showScreen(Screen screen, boolean addToBackStack) {
        lastShownScreen = screen;
        if (screen == Screen.NAVIGATION) {
            setContentView(R.layout.activity_navigation);
            applyFloorMetadata(R.id.navigation_map);
            activeNavigationScreen = new NavigationScreen(this, state, nodeRepository, walkPathRepository,
                    roomRepository, new DialogManager(this), this);
            activeNavigationScreen.bind();
        }
    }

    private void applyFloorMetadata(int viewId) {
        FloorPlanView floorPlanView = findViewById(viewId);
        MapMetadata metadata = state.getSelectedFloorMetadata();
        if (floorPlanView != null && metadata != null) floorPlanView.setMapMetadata(metadata);
    }

    @Override
    public void navigateBack() {
        lastShownScreen = Screen.SEARCH;
    }

    @Override
    protected void onDestroy() {
        if (databaseHelper != null) databaseHelper.close();
        super.onDestroy();
    }
}
