package com.finalyear.stepmap.model;

/** Stores the local pedestrian profile fields. */
public class Pedestrian {

    // =====================================
    // Fields
    // =====================================

    public String pedId;
    public String pedName;
    public int pedAge;
    public double pedHeightCm;
    public String pedGender;
    public String pedDeviceId;

    // =====================================
    // Constructors
    // =====================================

    public Pedestrian(
            String pedId,
            String pedName,
            int pedAge,
            double pedHeightCm,
            String pedGender,
            String pedDeviceId
    ) {
        this.pedId = pedId;
        this.pedName = pedName;
        this.pedAge = pedAge;
        this.pedHeightCm = pedHeightCm;
        this.pedGender = pedGender;
        this.pedDeviceId = pedDeviceId;
    }

    // =====================================
    // Getters
    // =====================================

    public String getPedId() {
        return pedId;
    }

    public String getPedName() {
        return pedName;
    }

    public int getPedAge() {
        return pedAge;
    }

    public double getPedHeightCm() {
        return pedHeightCm;
    }

    public String getPedGender() {
        return pedGender;
    }

    public String getPedDeviceId() {
        return pedDeviceId;
    }
}
