package com.finalyear.stepmap.utils;

import android.widget.RadioGroup;

import com.finalyear.stepmap.R;

/** Profile form helpers shared by setup and profile editing screens. */
public final class ProfileInputUtils {

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Prevents instances of this utility class.
    private ProfileInputUtils() {
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Selects the radio button matching the supplied gender value.
    public static void setGenderSelection(RadioGroup group, String gender) {
        if (group == null) {
            return;
        }

        boolean setup = group.getId() == R.id.setup_gender_group;
        int id;

        if ("Male".equals(gender)) {
            id = setup ? R.id.setup_gender_male : R.id.gender_male;
        } else if ("Female".equals(gender)) {
            id = setup ? R.id.setup_gender_female : R.id.gender_female;
        } else if ("Other".equals(gender)) {
            id = setup ? R.id.setup_gender_other : R.id.gender_other;
        } else {
            id = -1;
        }

        group.check(id);
    }

    // Returns the gender represented by the selected radio button.
    public static String getSelectedGender(RadioGroup group) {
        int id = group.getCheckedRadioButtonId();

        if (id == R.id.gender_male || id == R.id.setup_gender_male) {
            return "Male";
        }
        if (id == R.id.gender_female || id == R.id.setup_gender_female) {
            return "Female";
        }
        if (id == R.id.gender_other || id == R.id.setup_gender_other) {
            return "Other";
        }

        return "";
    }
}
