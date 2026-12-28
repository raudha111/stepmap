package com.finalyear.stepmap;

import android.content.Intent;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Looper;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.widget.FrameLayout;
import android.widget.ImageView;
import android.view.animation.DecelerateInterpolator;

import com.finalyear.stepmap.animation.PressScaleAnimation;
import com.finalyear.stepmap.data.AdminRepository;
import com.finalyear.stepmap.data.BuildingRepository;
import com.finalyear.stepmap.data.FloorRepository;
import com.finalyear.stepmap.data.GlobalSearchRepository;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.navigation.ScreenNavigator;
import com.finalyear.stepmap.screens.BuildingScreen;
import com.finalyear.stepmap.screens.FloorScreen;
import com.finalyear.stepmap.screens.HomeScreen;
import com.finalyear.stepmap.screens.NavigationScreen;
import com.finalyear.stepmap.screens.ProfileDetailsScreen;
import com.finalyear.stepmap.screens.ProfileScreen;
import com.finalyear.stepmap.screens.ProfileSetupScreen;
import com.finalyear.stepmap.screens.ScreenHost;
import com.finalyear.stepmap.screens.SearchScreen;
import com.finalyear.stepmap.screens.WalkPathAuthoringScreen;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.screens.NodeAuthoringScreen;
import com.finalyear.stepmap.model.Pedestrian;
import android.graphics.PointF;
import com.finalyear.stepmap.sensors.RawSensorReader;
import com.finalyear.stepmap.sensors.NativeStepDetector;
import com.finalyear.stepmap.sensors.HeadingEstimator;
import java.util.Locale;

/** Owns the Activity lifecycle and dispatches layouts to their screen controllers. */
public class MainActivity extends AppCompatActivity implements ScreenHost {
    private final AppState appState = new AppState();
    private final ScreenNavigator screenNavigator = new ScreenNavigator();

    private MapRepository mapRepository;
    private NodeRepository nodeRepository;
    private WalkPathRepository walkPathRepository;
    private RoomRepository roomRepository;
    private GlobalSearchRepository globalSearchRepository;
    private BuildingRepository buildingRepository;
    private ProfileRepository profileRepository;
    private AdminRepository adminRepository;
    private DatabaseHelper databaseHelper;
    private FloorRepository floorRepository;
    private DialogManager dialogManager;
    private RawSensorReader rawSensorReader;
    private NativeStepDetector nativeStepDetector;
    private HeadingEstimator headingEstimator;
    private TextView sensorDebugText;
    private TextView rawPdrDebugText; // EVALUATION METRIC
    private boolean permissionRequestInFlight;
    private int lastProcessedStepCount;

    private HomeScreen homeScreen;
    private BuildingScreen buildingScreen;
    private FloorScreen floorScreen;
    private SearchScreen searchScreen;
    private NavigationScreen navigationScreen;
    private ProfileScreen profileScreen;
    private ProfileDetailsScreen profileDetailsScreen;
    private ProfileSetupScreen profileSetupScreen;
    private NodeAuthoringScreen nodeAuthoringScreen;
    private WalkPathAuthoringScreen walkPathAuthoringScreen;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        profileRepository = new ProfileRepository(this);
        AppCompatDelegate.setDefaultNightMode(profileRepository.isDarkModeEnabled()
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);

        appState.initialize(this);
        rawSensorReader = new RawSensorReader(this);
        nativeStepDetector = new NativeStepDetector(this);
        headingEstimator = new HeadingEstimator(this);
        lastProcessedStepCount = nativeStepDetector.getStepCount();
        nativeStepDetector.setOnStepCountChangedListener(count -> {
            handleStepCountChanged(count);
            updateSensorDebugDisplay();
        });
        headingEstimator.setOnHeadingChangedListener(
                (degrees, direction) -> {
                    updateNavigationMarkerHeading(degrees);
                    updateSensorDebugDisplay();
                });

        databaseHelper = new DatabaseHelper(this);
        floorRepository = new FloorRepository(databaseHelper);
        adminRepository = new AdminRepository(databaseHelper);
        mapRepository = new MapRepository(databaseHelper);
        buildingRepository = new BuildingRepository(databaseHelper, floorRepository);
        nodeRepository = new NodeRepository(databaseHelper);
        walkPathRepository = new WalkPathRepository(databaseHelper, nodeRepository);
        roomRepository = new RoomRepository(databaseHelper, nodeRepository, walkPathRepository);
        globalSearchRepository = new GlobalSearchRepository(
                databaseHelper,
                mapRepository,
                buildingRepository,
                floorRepository,
                roomRepository,
                nodeRepository
        );
        dialogManager = new DialogManager(
                this,
                adminRepository,
                (adminId, username, pedestrianId) -> {
                    appState.startAdminSession(
                            adminId,
                            username,
                            pedestrianId
                    );
                    profileScreen.refreshAdminModeSwitch();
                }
        );
        profileRepository.setDatabaseHelper(databaseHelper);

        if (savedInstanceState != null && savedInstanceState.containsKey("screen")) {
            screenNavigator.restoreState(savedInstanceState);
            appState.restoreInstanceState(savedInstanceState, buildingRepository, floorRepository);
        }
        boolean profileExists = profileRepository.hasProfile();
        if (!profileExists) {
            screenNavigator.display(Screen.PROFILE_SETUP, false);
        }

        // Restore and validate the previous admin session.
        appState.restoreAdminSession();

        if (appState.isAdminSessionActive()) {

            Pedestrian localProfile = profileExists
                    ? profileRepository.getLocalProfile()
                    : null;

            boolean validSession =
                    localProfile != null
                            && localProfile.getPedId().equals(
                            appState.getActiveAdminPedestrianId()
                    )
                            && adminRepository.isSessionValid(
                            appState.getActiveAdminId(),
                            appState.getActiveAdminUsername(),
                            appState.getActiveAdminPedestrianId()
                    );

            if (!validSession) {
                appState.endAdminSession();
            }
        }

        initializeScreens();
        if (!profileExists) {
            showScreen(Screen.PROFILE_SETUP, false);
        } else if (savedInstanceState != null && savedInstanceState.containsKey("screen")) {
            showScreen(screenNavigator.getCurrentScreen(), false);
        } else {
            showScreen(Screen.HOME, false);
        }

        if (savedInstanceState == null) {
            showSplashOverlay();
        }
    }

    private void initializeScreens() {
        buildingScreen = new BuildingScreen(this, appState, mapRepository,
                buildingRepository, floorRepository, dialogManager, this);
        homeScreen = new HomeScreen(
                this,
                appState,
                buildingScreen,
                globalSearchRepository,
                dialogManager,
                this
        );
        floorScreen = new FloorScreen(this, appState, floorRepository, dialogManager, this);
        searchScreen = new SearchScreen(this, appState, nodeRepository, walkPathRepository,
                roomRepository, profileRepository, dialogManager, this);
        navigationScreen = new NavigationScreen(this, appState, nodeRepository, walkPathRepository,
                roomRepository, dialogManager, this);
        navigationScreen.setProfileRepository(profileRepository);
        profileScreen = new ProfileScreen(this, profileRepository, appState,
                screenNavigator, dialogManager, this);
        profileDetailsScreen = new ProfileDetailsScreen(this, profileRepository, dialogManager, this);
        profileSetupScreen = new ProfileSetupScreen(this, appState, profileRepository,
                screenNavigator, dialogManager, this);
        nodeAuthoringScreen = new NodeAuthoringScreen(this, appState, nodeRepository, walkPathRepository,
                roomRepository, profileRepository, dialogManager, this
        );
        walkPathAuthoringScreen = new WalkPathAuthoringScreen(this, appState, nodeRepository, walkPathRepository,
                profileRepository, dialogManager, this
        );
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (screenNavigator.getCurrentScreen() == Screen.PROFILE_SETUP) {
            profileSetupScreen.captureFields();
        }
        screenNavigator.saveState(outState);
        appState.saveInstanceState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void showScreen(Screen screen, boolean addToBackStack) {
        screenNavigator.display(screen, addToBackStack);
        switch (screen) {
            case HOME:
                setContentView(R.layout.activity_main);
                homeScreen.bind();
                break;
            case BUILDINGS:
                setContentView(R.layout.activity_buildings);
                buildingScreen.bind();
                break;
            case FLOORS:
                setContentView(R.layout.activity_floors);
                floorScreen.bind();
                break;
            case SEARCH:
                setContentView(R.layout.activity_search);
                applySelectedFloorMetadata(R.id.floorPlanView);
                searchScreen.bind();
                break;
            case NODE_AUTHORING:
                setContentView(R.layout.activity_node_authoring);
                applySelectedFloorMetadata(R.id.authoring_floor_plan);
                nodeAuthoringScreen.bind();
                break;
            case WALK_AUTHORING:
                setContentView(R.layout.activity_walkpath_authoring);
                applySelectedFloorMetadata(R.id.walkpath_floor_plan);
                walkPathAuthoringScreen.bind();
                break;
            case NAVIGATION:
                lastProcessedStepCount = 0;
                if (nativeStepDetector != null) {
                    nativeStepDetector.resetStepCount();
                }

                setContentView(R.layout.activity_navigation);
                installSensorDebugStrip();
                applySelectedFloorMetadata(R.id.navigation_map);
                navigationScreen.bind();
                updateNavigationMarkerHeading(headingEstimator == null
                        ? Float.NaN : headingEstimator.getLatestHeadingDegrees());
                break;
            case PROFILE:
                setContentView(R.layout.activity_profile);
                profileScreen.bind();
                break;
            case PROFILE_DETAILS:
                setContentView(R.layout.activity_profile_details);
                profileDetailsScreen.bindProfileDetails();
                break;
            case HELP:
                setContentView(R.layout.activity_help);

                findViewById(R.id.back_button)
                        .setOnClickListener(v -> navigateBack());

                findViewById(R.id.open_settings_button)
                        .setOnClickListener(v -> startActivity(
                                new Intent(
                                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.fromParts(
                                                "package",
                                                getPackageName(),
                                                null
                                        )
                                )
                        ));
                break;
            case PRIVACY_POLICY:
                setContentView(R.layout.activity_privacy_policy);

                findViewById(R.id.back_button)
                        .setOnClickListener(v -> navigateBack());
                break;
            case PROFILE_SETUP:
                setContentView(R.layout.activity_profile_setup);
                profileSetupScreen.bindProfileSetup();
                break;
        }
        applySystemInsets();
        applyBackButtonAnimation();
    }

    /** Reserves a fixed footer below the current screen content on every screen. */
    private void installSensorDebugStrip() {
        ViewGroup content = findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) return;

        View screenContent = content.getChildAt(0);
        content.removeAllViews();

        LinearLayout screenWithDebug = new LinearLayout(this);
        screenWithDebug.setOrientation(LinearLayout.VERTICAL);
        content.addView(screenWithDebug, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        screenWithDebug.addView(screenContent, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView debugText = new TextView(this);
        debugText.setGravity(Gravity.CENTER_VERTICAL);
        debugText.setSingleLine(true);
        debugText.setTextColor(Color.WHITE);
        debugText.setTextSize(13);
        debugText.setTypeface(Typeface.MONOSPACE);
        int horizontalPadding = dp(12);
        debugText.setPadding(horizontalPadding, 0, horizontalPadding, 0);
        debugText.setBackgroundColor(Color.rgb(38, 43, 49));
        screenWithDebug.addView(debugText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40)));
        sensorDebugText = debugText;
        updateSensorDebugDisplay();

        // =====================================
        // RAW PDR DEBUG STRIP
        // =====================================

        // TextView rawPdrText = new TextView(this);
        // rawPdrText.setGravity(Gravity.CENTER_VERTICAL);
        // rawPdrText.setSingleLine(false);
        // rawPdrText.setMaxLines(2);
        // rawPdrText.setTextColor(Color.WHITE);
        // rawPdrText.setTextSize(13);
        // rawPdrText.setTypeface(Typeface.MONOSPACE);
        // rawPdrText.setPadding(horizontalPadding, 0, horizontalPadding, 0);
        // rawPdrText.setBackgroundColor(Color.rgb(38, 43, 49));

        //screenWithDebug.addView(rawPdrText, new LinearLayout.LayoutParams(
        //         ViewGroup.LayoutParams.MATCH_PARENT, dp(60)));

        // rawPdrDebugText = rawPdrText;
    }

    private void updateSensorDebugDisplay() {
        TextView target = sensorDebugText;
        if (target == null) return;
        if (Looper.myLooper() != Looper.getMainLooper()) {
            runOnUiThread(this::updateSensorDebugDisplay);
            return;
        }

        String steps = nativeStepDetector != null && nativeStepDetector.isAvailable()
                && nativeStepDetector.isRegistered()
                ? String.valueOf(nativeStepDetector.getStepCount()) : "--";
        float headingDegrees = headingEstimator == null
                ? Float.NaN : headingEstimator.getLatestHeadingDegrees();
        String heading = Float.isNaN(headingDegrees) || headingEstimator == null
                || "UNKNOWN".equals(headingEstimator.getLatestCardinalDirection())
                ? "--"
                : String.format(Locale.US, "%s (%.1f°)",
                        headingEstimator.getLatestCardinalDirection(), headingDegrees);

        // =====================================
        // SENSOR DEBUG DISPLAY
        // =====================================

        String value = "STEP: " + steps + " | HEADING: " + heading;

        if (!value.contentEquals(target.getText())) {
            target.setText(value);
        }

        // =====================================
        // RAW PDR COORDINATE DISPLAY
        // =====================================

        // if (rawPdrDebugText != null) {
        //     MapCoordinate rawPosition = navigationScreen == null
        //             ? null
        //             : navigationScreen.getRawPdrPosition();

        //     MapCoordinate correctedPosition = navigationScreen == null
        //             ? null : navigationScreen.getCorrectedPdrPosition();

        //     String rawValue = rawPosition == null
        //             ? "RAW PDR: X -- | Y --"
        //             : String.format(
        //             Locale.US,
        //             "RAW PDR: X %.2f | Y %.2f",
        //             rawPosition.getXCoord(),
        //             rawPosition.getYCoord()
        //     );

        //     if (rawPosition != null && correctedPosition != null) {
        //         rawPdrDebugText.setText(String.format(
        //                 Locale.US,
        //                 "RAW PDR: X %.2f | Y %.2f\nCORRECTED PDR: X %.2f | Y %.2f",
        //                 rawPosition.getXCoord(),
        //                 rawPosition.getYCoord(),
        //                 correctedPosition.getXCoord(),
        //                 correctedPosition.getYCoord()
        //         ));
        //     } else {
        //         rawPdrDebugText.setText(
        //                 "RAW PDR: X -- | Y --\nCORRECTED PDR: X -- | Y --"
        //         );
        //     }
        // }

    }

    private void updateNavigationMarkerHeading(float headingDegrees) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            runOnUiThread(() -> updateNavigationMarkerHeading(headingDegrees));
            return;
        }
        FloorPlanView navigationMap = findViewById(R.id.navigation_map);
        if (navigationMap != null) {
            navigationMap.setUserPositionHeadingDegrees(headingDegrees);
        }
    }

    // Forwards each new step count once while Navigation is the active screen.
    private void handleStepCountChanged(int stepCount) {
        if (stepCount <= lastProcessedStepCount) {
            if (stepCount < lastProcessedStepCount) {
                android.util.Log.w("PDRMovement", "Step count decreased; synchronizing its baseline");
                lastProcessedStepCount = stepCount;
            }
            return;
        }

        int newlyDetectedSteps = stepCount - lastProcessedStepCount;
        lastProcessedStepCount = stepCount;
        if (screenNavigator.getCurrentScreen() != Screen.NAVIGATION
                || navigationScreen == null) {
            return;
        }

        float headingDegrees = headingEstimator == null
                ? Float.NaN : headingEstimator.getLatestHeadingDegrees();
        for (int i = 0; i < newlyDetectedSteps; i++) {
            navigationScreen.onDetectedStep(headingDegrees);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void applySelectedFloorMetadata(int viewId) {
        FloorPlanView mapView = findViewById(viewId);
        if (mapView != null && appState.getSelectedFloorMetadata() != null) {
            mapView.setMapMetadata(appState.getSelectedFloorMetadata());
        }
    }

    @Override
    protected void onDestroy() {
        stopLivePdrTracking();

        if (databaseHelper != null) databaseHelper.close();

        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (headingEstimator != null) headingEstimator.start();

        if (profileRepository.isLivePdrTrackingEnabled()) {
            if (hasActivityRecognitionPermission()) {
                startLivePdrTracking();
            } else {
                requestActivityRecognitionPermission();
            }
        }

        updateSensorDebugDisplay();
    }


    @Override
    protected void onPause() {
        if (rawSensorReader != null) rawSensorReader.stop();
        if (nativeStepDetector != null) nativeStepDetector.stop();
        if (headingEstimator != null) headingEstimator.stop();

        super.onPause();
    }

    // Stops all live PDR sensor collection.
    private void stopLivePdrTracking() {
        if (rawSensorReader != null) rawSensorReader.stop();
        if (nativeStepDetector != null) nativeStepDetector.stop();

        updateSensorDebugDisplay();
    }

    // Starts all sensors used by live PDR tracking.
    private void startLivePdrTracking() {
        if (!hasActivityRecognitionPermission()) return;

        if (rawSensorReader != null) rawSensorReader.start();
        if (nativeStepDetector != null) nativeStepDetector.start();

        updateSensorDebugDisplay();
    }

    private boolean hasActivityRecognitionPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestActivityRecognitionPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                || hasActivityRecognitionPermission()
                || permissionRequestInFlight) {
            return;
        }

        permissionRequestInFlight = true;

        requestPermissions(
                new String[]{Manifest.permission.ACTIVITY_RECOGNITION},
                REQUEST_ACTIVITY_RECOGNITION
        );
    }

    private static final int REQUEST_ACTIVITY_RECOGNITION = 8102;

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != REQUEST_ACTIVITY_RECOGNITION) return;

        permissionRequestInFlight = false;

        boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;

        profileRepository.setLivePdrTrackingEnabled(granted);

        if (granted) {
            startLivePdrTracking();
        } else {
            stopLivePdrTracking();

            android.util.Log.w(
                    "StepMapSensors",
                    "Activity recognition permission denied; tracking disabled"
            );
        }

        if (screenNavigator.getCurrentScreen() == Screen.PROFILE
                && profileScreen != null) {
            profileScreen.bind();
        }

        updateSensorDebugDisplay();
    }

    // Called by the Profile screen when its tracking switch changes.
    @Override
    public void setLivePdrTrackingEnabled(boolean enabled) {
        if (!enabled) {
            profileRepository.setLivePdrTrackingEnabled(false);
            stopLivePdrTracking();
            return;
        }

        if (hasActivityRecognitionPermission()) {
            profileRepository.setLivePdrTrackingEnabled(true);
            startLivePdrTracking();
        } else {
            requestActivityRecognitionPermission();
        }
    }

    private void applySystemInsets() {
        View content = findViewById(android.R.id.content);
        if (content == null) return;
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(insets.left, insets.top, insets.right,
                    Math.max(insets.bottom, imeInsets.bottom));
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(content);
    }

    @Override
    public void navigateBack() {
        if (screenNavigator.getCurrentScreen() == Screen.PROFILE_SETUP) {
            if (!profileSetupScreen.handleBack()) return;
        } else if (!screenNavigator.hasBackStack()) {
            if (screenNavigator.getCurrentScreen() != Screen.HOME) showScreen(Screen.HOME, false);
            else finish();
        } else {
            showScreen(screenNavigator.pop(), false);
        }
    }

    private void showSplashOverlay() {
        FrameLayout content = findViewById(android.R.id.content);

        FrameLayout splash = new FrameLayout(this);
        splash.setBackgroundResource(R.drawable.splash_background);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.stepmap_logo);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);

        FrameLayout.LayoutParams logoParams = new FrameLayout.LayoutParams(
                dpToPx(150),
                dpToPx(150),
                Gravity.CENTER
        );

        splash.addView(logo, logoParams);

        content.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        logo.setScaleX(0.5f);
        logo.setScaleY(0.5f);

        logo.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(1500)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> splash.animate()
                        .alpha(0f)
                        .setDuration(300)
                        .withEndAction(() -> content.removeView(splash))
                        .start())
                .start();
    }

    private int dpToPx(float dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void applyBackButtonAnimation() {
        View backButton = findViewById(R.id.back_button);

        if (backButton != null) {
            PressScaleAnimation.attach(backButton);
        }
    }


    @Override
    public void onBackPressed() {
        navigateBack();
    }
}
