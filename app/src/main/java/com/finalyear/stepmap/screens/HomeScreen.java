package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.GlobalSearchRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.utils.InputUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

/** Binds Home actions and presents global map, building, and room search results. */
public final class HomeScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final AppState state;
    private final BuildingScreen buildingScreen;
    private final GlobalSearchRepository globalSearchRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Creates the Home controller with its state, search, navigation, and dialog collaborators.
    public HomeScreen(
            Activity activity,
            AppState state,
            BuildingScreen buildingScreen,
            GlobalSearchRepository globalSearchRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.state = state;
        this.buildingScreen = buildingScreen;
        this.globalSearchRepository = globalSearchRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Binds Home navigation actions and the global search query and submission controls.
    public void bind() {
        activity.findViewById(R.id.profile_button)
                .setOnClickListener(v -> host.showScreen(Screen.PROFILE, true));
        activity.findViewById(R.id.buildings_button)
                .setOnClickListener(v -> buildingScreen.openBuildings());
        activity.findViewById(R.id.browse_maps)
                .setOnClickListener(v -> buildingScreen.openBuildings());
        activity.findViewById(R.id.home_help_go)
                .setOnClickListener(v -> host.showScreen(Screen.BUILDINGS, true));

        TextInputEditText input = activity.findViewById(R.id.home_search);
        TextInputLayout searchLayout = activity.findViewById(R.id.home_search_layout);
        input.setText(state.getGlobalSearchQuery());
        input.addTextChangedListener(InputUtils.simpleWatcher(
                text -> state.setGlobalSearchQuery(text.toString())
        ));
        searchLayout.setEndIconOnClickListener(v -> runGlobalSearch(input));
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE) {
                runGlobalSearch(input);
                return true;
            }
            return false;
        });
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Searches all supported entity types and shows matching results in a selectable dialog.
    private void runGlobalSearch(TextInputEditText input) {
        InputUtils.hideKeyboard(activity, input);
        String query = InputUtils.value(input).trim();
        state.setGlobalSearchQuery(query);
        List<GlobalSearchRepository.Result> results = globalSearchRepository.search(query);
        if (results.isEmpty()) {
            String message = query.isEmpty()
                    ? "Enter a map, building, or room name to search."
                    : "No maps, buildings, or rooms match \"" + query + "\".";

            View content = LayoutInflater.from(activity)
                    .inflate(R.layout.dialog_search_empty, null, false);

            TextView messageView = content.findViewById(R.id.search_empty_message);
            messageView.setText(message);

            new MaterialAlertDialogBuilder(activity)
                    .setView(content)
                    .setPositiveButton("Got it", (dialog, which) -> dialog.dismiss())
                    .show();

            return;
        }

        ArrayAdapter<GlobalSearchRepository.Result> adapter = createResultAdapter(results);
        androidx.appcompat.app.AlertDialog dialog =
                new MaterialAlertDialogBuilder(activity)
                        .setTitle("Results")
                        .setAdapter(adapter, (d, which) ->
                                openResult(adapter.getItem(which)))
                        .setNegativeButton("Cancel", null)
                        .create();

        dialog.setOnShowListener(d -> {
            dialog.getWindow().setBackgroundDrawableResource(R.drawable.bg_white_rounded);
            TextView title = dialog.findViewById(
                    com.google.android.material.R.id.alertTitle
            );
            if (title != null) {
                title.setTypeface(
                        androidx.core.content.res.ResourcesCompat.getFont(
                                activity, R.font.fredoka
                        ),
                        android.graphics.Typeface.BOLD
                );
                title.setTextColor(
                        androidx.core.content.ContextCompat.getColor(
                                activity, R.color.text_primary
                        )
                );
            }
            dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE
            ).setTextColor(
                    androidx.core.content.ContextCompat.getColor(
                            activity, R.color.primary
                    )
            );
        });
        dialog.show();
    }

    // Creates result rows with distinct entity labels, names, and location context.
    private ArrayAdapter<GlobalSearchRepository.Result> createResultAdapter(
            List<GlobalSearchRepository.Result> results
    ) {
        return new ArrayAdapter<GlobalSearchRepository.Result>(activity, 0, results) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = convertView == null
                        ? LayoutInflater.from(activity).inflate(
                                R.layout.item_global_search_result,
                                parent,
                                false
                        )
                        : convertView;
                GlobalSearchRepository.Result result = getItem(position);
                TextView type = row.findViewById(R.id.search_result_type);
                TextView name = row.findViewById(R.id.search_result_name);
                TextView context = row.findViewById(R.id.search_result_context);
                type.setText(result.type.name());
                name.setText(result.name);
                context.setText(result.context);
                context.setVisibility(result.context.isEmpty() ? View.GONE : View.VISIBLE);
                return row;
            }
        };
    }

    // Applies the selected result's context and opens its appropriate existing screen.
    private void openResult(GlobalSearchRepository.Result result) {
        GlobalSearchRepository.Selection selection = globalSearchRepository.resolve(result);
        if (selection == null) {
            dialogs.showError(
                    "Result unavailable",
                    "This map, building, or room is no longer available. Search again."
            );
            return;
        }

        if (result.type == GlobalSearchRepository.Type.MAP) {
            buildingScreen.openMap(selection.map);
            return;
        }
        if (result.type == GlobalSearchRepository.Type.BUILDING) {
            buildingScreen.openBuildingFromGlobalSearch(selection.building);
            return;
        }

        state.setSelectedMapId(selection.map.mapId);
        state.setSelectedBuilding(selection.building);
        state.setSelectedFloorRecord(selection.floor);
        state.setDestinationQuery(selection.node.getName());
        state.setSelectedDestination(selection.node.getName());
        state.setSelectedDestinationNode(selection.node);
        host.showScreen(Screen.SEARCH, true);
    }
}
