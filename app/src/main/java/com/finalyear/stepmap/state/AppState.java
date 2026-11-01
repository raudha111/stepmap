
package com.finalyear.stepmap.state;

// Default state of the app.

import static com.finalyear.stepmap.data.MapRepository.MAP_FSKM;

import com.finalyear.stepmap.model.Building;

public class AppState {

    private String selectedMapId = MAP_FSKM;

    // Building
    private Building selectedBuilding;
    private String selectedFloor = "2";
    private String selectedDestination = "";

    // Search
    private String buildingQuery = "";
    private String mapQuery = "";
    private String destinationQuery = "";

    // Profile
    private int setupStep;
    private String setupName = "";
    private String setupGender = "";
    private String setupAge = "";
    private String setupHeight = "";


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

    public String getSelectedDestination() {
        return selectedDestination;
    }

    public void setSelectedDestination(String selectedDestination) {
        this.selectedDestination = selectedDestination;
    }


    // Search
    public String getBuildingQuery() {
        return buildingQuery;
    }

    public void setBuildingQuery(String buildingQuery) {
        this.buildingQuery = buildingQuery;
    }

    public String getMapQuery() {
        return mapQuery;
    }

    public void setMapQuery(String mapQuery) {
        this.mapQuery = mapQuery;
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
}
