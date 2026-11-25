
package com.finalyear.stepmap.state;

// Default state of the app.

import static com.finalyear.stepmap.data.MapRepository.MAP_FSKM;

import android.os.Bundle;
import com.finalyear.stepmap.data.BuildingRepository;
import com.finalyear.stepmap.data.FloorRepository;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.MapMetadata;
import com.finalyear.stepmap.model.Node;
import android.content.Context;
import android.content.SharedPreferences;

public class AppState {
    private static final String KEY_SELECTED_MAP = "selected_map";
    private static final String KEY_SELECTED_BUILDING = "selected_building";
    private static final String KEY_SELECTED_FLOOR = "selected_floor";
    private static final String KEY_DESTINATION = "destination";
    private static final String KEY_MAP_QUERY = "map_query";
    private static final String KEY_GLOBAL_SEARCH_QUERY = "global_search_query";
    private static final String KEY_DESTINATION_QUERY = "destination_query";
    private static final String KEY_SETUP_STEP = "setup_step";
    private static final String KEY_SETUP_NAME = "setup_name";
    private static final String KEY_SETUP_GENDER = "setup_gender";
    private static final String KEY_SETUP_AGE = "setup_age";
    private static final String KEY_SETUP_HEIGHT = "setup_height";

    // Persistent admin session
    private static final String ADMIN_PREFS = "admin_session";
    private static final String KEY_ADMIN_ID = "admin_id";
    private static final String KEY_ADMIN_USERNAME = "admin_username";
    private static final String KEY_ADMIN_PED_ID = "admin_pedestrian_id";

    private Context appContext;

    private String selectedMapId = MAP_FSKM;

    // Building
    private Building selectedBuilding;
    private String selectedFloor = "2";
    private String selectedFloorId;
    private Floor selectedFloorRecord;
    private String selectedDestination = "";
    private Node userPosition;
    private Node selectedDestinationNode;

    // Search
    private String mapQuery = "";
    private String globalSearchQuery = "";
    private String destinationQuery = "";

    // Profile
    private int setupStep;
    private String setupName = "";
    private String setupGender = "";
    private String setupAge = "";
    private String setupHeight = "";

    // Admin
    private String activeAdminId;
    private String activeAdminUsername;
    private String activeAdminPedestrianId;

    public void initialize(Context context) {
        appContext = context.getApplicationContext();
    }

    public void saveInstanceState(Bundle outState) {
        outState.putString(KEY_SELECTED_MAP, selectedMapId);
        outState.putString(KEY_SELECTED_BUILDING, selectedBuilding == null ? "" : selectedBuilding.buildId);
        outState.putString(KEY_SELECTED_FLOOR, selectedFloor);
        outState.putString("selected_floor_id", selectedFloorId);
        outState.putString(KEY_DESTINATION, selectedDestination);
        outState.putString(KEY_MAP_QUERY, mapQuery);
        outState.putString(KEY_GLOBAL_SEARCH_QUERY, globalSearchQuery);
        outState.putString(KEY_DESTINATION_QUERY, destinationQuery);
        outState.putInt(KEY_SETUP_STEP, setupStep);
        outState.putString(KEY_SETUP_NAME, setupName);
        outState.putString(KEY_SETUP_GENDER, setupGender);
        outState.putString(KEY_SETUP_AGE, setupAge);
        outState.putString(KEY_SETUP_HEIGHT, setupHeight);
    }

    public void restoreInstanceState(Bundle state, BuildingRepository buildingRepository,
                                     FloorRepository floorRepository) {
        selectedMapId = state.getString(KEY_SELECTED_MAP, MAP_FSKM);
        if ("fskm".equals(selectedMapId)) selectedMapId = MAP_FSKM;
        String buildingId = state.getString(KEY_SELECTED_BUILDING, "");
        if ("fskm-cs1".equals(buildingId)) buildingId = "build001";
        selectedBuilding = buildingRepository.findBuilding(buildingId);
        selectedFloor = state.getString(KEY_SELECTED_FLOOR, "2");
        selectedFloorId = state.getString("selected_floor_id");
        selectedFloorRecord = floorRepository.findFloor(selectedFloorId);
        if (selectedFloorRecord == null && selectedBuilding != null) {
            for (Floor floor : floorRepository.getFloorsForBuilding(selectedBuilding.buildId)) {
                if (String.valueOf(floor.getFloorNumber()).equals(selectedFloor)) {
                    setSelectedFloorRecord(floor);
                    break;
                }
            }
        }
        selectedDestination = state.getString(KEY_DESTINATION, "");
        mapQuery = state.getString(KEY_MAP_QUERY, "");
        globalSearchQuery = state.getString(KEY_GLOBAL_SEARCH_QUERY, "");
        destinationQuery = state.getString(KEY_DESTINATION_QUERY, "");
        setupStep = state.getInt(KEY_SETUP_STEP, 0);
        setupName = state.getString(KEY_SETUP_NAME, "");
        setupGender = state.getString(KEY_SETUP_GENDER, "");
        setupAge = state.getString(KEY_SETUP_AGE, "");
        setupHeight = state.getString(KEY_SETUP_HEIGHT, "");
    }

    public Node getUserPosition() {
        return userPosition;
    }

    public void setUserPosition(Node userPosition) {
        this.userPosition = userPosition;
    }

    public void clearUserPosition() {
        this.userPosition = null;
    }

    public Node getSelectedDestinationNode() {
        return selectedDestinationNode;
    }

    public void setSelectedDestinationNode(Node selectedDestinationNode) {
        this.selectedDestinationNode = selectedDestinationNode;
    }

    public void clearSelectedDestinationNode() {
        this.selectedDestinationNode = null;
    }

    // Selected Map ID
    public String getSelectedMapId() {
        return selectedMapId;
    }

    public void setSelectedMapId(String selectedMapId) {
        this.selectedMapId = selectedMapId;
    }


    // Building
    public Building getSelectedBuilding() {
        return selectedBuilding;
    }

    public void setSelectedBuilding(Building selectedBuilding) {
        this.selectedBuilding = selectedBuilding;
    }

    public String getSelectedFloor() {
        return selectedFloor;
    }

    public void setSelectedFloor(String selectedFloor) {
        this.selectedFloor = selectedFloor;
    }

    public String getSelectedFloorId() { return selectedFloorId; }

    public Floor getSelectedFloorRecord() { return selectedFloorRecord; }

    public MapMetadata getSelectedFloorMetadata() {
        return selectedFloorRecord == null ? null : selectedFloorRecord.getMapMetadata();
    }

    public void setSelectedFloorRecord(Floor floor) {
        selectedFloorRecord = floor;
        selectedFloorId = floor == null ? null : floor.getFloorId();
        if (floor != null) selectedFloor = String.valueOf(floor.getFloorNumber());
    }

    public String getSelectedDestination() {
        return selectedDestination;
    }

    public void setSelectedDestination(String selectedDestination) {
        this.selectedDestination = selectedDestination;
    }


    // Search
    public String getMapQuery() {
        return mapQuery;
    }

    public void setMapQuery(String mapQuery) {
        this.mapQuery = mapQuery;
    }

    public String getGlobalSearchQuery() {
        return globalSearchQuery;
    }

    public void setGlobalSearchQuery(String globalSearchQuery) {
        this.globalSearchQuery = globalSearchQuery;
    }

    public String getDestinationQuery() {
        return destinationQuery;
    }

    public void setDestinationQuery(String destinationQuery) {
        this.destinationQuery = destinationQuery;
    }


    // Profile
    public int getSetupStep() {
        return setupStep;
    }

    public void setSetupStep(int setupStep) {
        this.setupStep = setupStep;
    }

    public String getSetupName() {
        return setupName;
    }

    public void setSetupName(String setupName) {
        this.setupName = setupName;
    }

    public String getSetupGender() {
        return setupGender;
    }

    public void setSetupGender(String setupGender) {
        this.setupGender = setupGender;
    }

    public String getSetupAge() {
        return setupAge;
    }

    public void setSetupAge(String setupAge) {
        this.setupAge = setupAge;
    }

    public String getSetupHeight() {
        return setupHeight;
    }

    public void setSetupHeight(String setupHeight) {
        this.setupHeight = setupHeight;
    }

    public void clearSetupDraft() {
        setupStep = 0;
        setupName = "";
        setupGender = "";
        setupAge = "";
        setupHeight = "";
    }

    // Admin
    // Admin
    public void startAdminSession(
            String adminId,
            String username,
            String pedestrianId
    ) {
        activeAdminId = adminId;
        activeAdminUsername = username == null ? null : username.trim();
        activeAdminPedestrianId = pedestrianId;

        if (appContext == null) return;

        SharedPreferences preferences =
                appContext.getSharedPreferences(
                        ADMIN_PREFS,
                        Context.MODE_PRIVATE
                );

        preferences.edit()
                .putString(KEY_ADMIN_ID, activeAdminId)
                .putString(KEY_ADMIN_USERNAME, activeAdminUsername)
                .putString(KEY_ADMIN_PED_ID, activeAdminPedestrianId)
                .apply();
    }

    public void restoreAdminSession() {
        if (appContext == null) return;

        SharedPreferences preferences =
                appContext.getSharedPreferences(
                        ADMIN_PREFS,
                        Context.MODE_PRIVATE
                );

        activeAdminId = preferences.getString(KEY_ADMIN_ID, null);
        activeAdminUsername = preferences.getString(KEY_ADMIN_USERNAME, null);
        activeAdminPedestrianId = preferences.getString(KEY_ADMIN_PED_ID, null);

        if (!isAdminSessionActive()) {
            endAdminSession();
        }
    }

    public void endAdminSession() {
        activeAdminId = null;
        activeAdminUsername = null;
        activeAdminPedestrianId = null;

        if (appContext == null) return;

        SharedPreferences preferences =
                appContext.getSharedPreferences(
                        ADMIN_PREFS,
                        Context.MODE_PRIVATE
                );

        preferences.edit().clear().apply();
    }

    public boolean isAdminSessionActive() {
        return activeAdminId != null
                && activeAdminUsername != null
                && activeAdminPedestrianId != null;
    }

    public String getActiveAdminId() {
        return activeAdminId;
    }

    public String getActiveAdminUsername() {
        return activeAdminUsername;
    }

    public String getActiveAdminPedestrianId() {
        return activeAdminPedestrianId;
    }

    public boolean hasSameAdminSession(
            String adminId,
            String pedestrianId
    ) {
        return isAdminSessionActive()
                && activeAdminId.equals(adminId)
                && activeAdminPedestrianId.equals(pedestrianId);
    }
}
