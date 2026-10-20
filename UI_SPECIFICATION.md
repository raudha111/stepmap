# UI_SPECIFICATION.md

**Status: Revised proposal for review only.** This document separates verified current behavior from proposed UI behavior. No project files were modified.

## 1. Scope and verified current state

### Verified existing functionality

The app uses native Android, Java, and XML. `AndroidManifest.xml` declares `MainActivity` as the launcher activity. `MainActivity.showScreen()` switches among layouts within that activity, and `navigateBack()` maintains a basic in-memory screen stack.

The project currently contains:

- `activity_main.xml`: Home with search, nearby cards, profile, and buildings controls.
- `activity_buildings.xml`: Searchable list of sample buildings.
- `activity_search.xml`: Start and destination text fields over a map preview.
- `activity_navigation.xml`: Destination label, illustrative map, and stop-navigation action.
- `activity_profile.xml` and `activity_profile_details.xml`: Profile display and editing.
- `item_building.xml`: Reusable building-list row.
- `dialog_confirmation.xml`, `dialog_error.xml`, `dialog_loading.xml`, and `dialog_restricted_access.xml`.

`MainActivity` connects the screens and dialogs. It filters a building list hard-coded in the activity and stores profile details and dark-mode preference in `SharedPreferences`. `MapPreviewView.onDraw()` draws a schematic illustration and fixed sample route.

### Not implemented or not verified

The project does not currently have a first-use profile setup screen, floor-selection screen, SQLite implementation, verified FSKM floor-plan asset, map/building/floor/room database records, real room search, route calculation, live position tracking, arrival detection, or navigation completion workflow.

`DATABASE_SCHEMA.md` describes a proposed SQLite schema; it is not evidence that the app has a database implementation. The project rules identify the real navigation target as FSKM CS1 Building, Floor 2, area `B0103A-02`, with a stated scale of 1:400. The actual floor-plan asset, dimensions, orientation, and coordinate interpretation still need verification before the plan can be treated as navigation-ready.

The current restricted-access flow is prototype-only: `MainActivity` uses a hard-coded password and text-based restriction checks. This does not satisfy the schema’s secure PIN verification and inherited map → building → floor → room restrictions.

## 2. Screen inventory and purpose

| Screen or component | Purpose | Status |
|---|---|---|
| First-use profile setup | Collect one name, gender, age, and height before first access; no account registration | Proposed |
| `activity_main.xml` | Home entry point for map/building browsing, search, and profile | Exists; proposed behavior changes |
| `activity_buildings.xml` | Search maps and buildings; display buildings for the currently selected map | Exists; current list is hard-coded sample data |
| `activity_floors.xml` | Show an isometric 2D building illustration with selectable circular floor controls | New |
| `activity_search.xml` | Show the selected floor plan; manually select a valid starting node and search for a destination room | Exists; current map is illustrative |
| `activity_navigation.xml` | Show a route preview and, after PDR integration, estimated user position and progress | Exists; current route is fixed artwork |
| `activity_profile.xml` | Show profile and existing settings actions | Exists |
| `activity_profile_details.xml` | View and edit one name field, gender, age, and height | Exists; currently has separate first and last name fields |
| `item_building.xml` | Reusable building-list entry | Exists |
| Existing dialogs | Confirmation, error, loading, and restricted-access feedback | Exist; behavior needs refinement |
| Destination-not-found dialog | Explain that a room is not present on the selected floor and allow correction | Proposed |
| Arrival dialog | Present the destination and completion action after successful arrival | Proposed design only; must not be triggered until arrival detection is implemented and verified |

## 3. User flow and navigation transitions

```text
First launch
  → First-use profile setup
  → Home
  → Buildings screen
  → Search/select map
  → Building list for selected map updates in place
  → Select building
  → Floor selection
  → Select floor
  → Floor plan and destination search
  → Manually select and confirm a valid starting node
  → Search/select a room on that floor
  → Route preview / navigation screen
  → Future: PDR estimates movement and updates the displayed position
  → Future: arrival dialog after verified arrival detection
```

For later launches, show Home when required profile details have already been saved. The setup gate and persistence source need approval before implementation.

Additional transitions:

- Profile → profile details → save or cancel → profile.
- Back from a secondary screen → previous screen, retaining selections and search state where practical.
- A selected map, building, floor, or room requires a PIN → request the necessary PIN(s) → continue only after successful verification. Cancel returns to the prior state.
- Room search has no match on the selected floor → destination-not-found dialog → dismiss and correct the query without losing the selected floor or starting node.
- Navigation screen → stop action → confirmation dialog → continue or cancel navigation.
- Loading, empty, and error states remain within the relevant screen unless recovery requires returning to a parent screen.

Manual starting-node selection is required before every navigation session, including after future PDR integration. It establishes the session’s initial position; it is not itself live positioning. Subsequent estimated position updates depend on the integrated PDR engine and map-matching and route-validation logic.

## 4. Screen-by-screen requirements

### First-use profile setup — proposed

- Show before Home when no completed profile is present.
- Collect **Name**, **Gender**, **Age**, and **Height**. Do not ask for account credentials or registration.
- Identify required fields and validate them before saving. Exact age and height ranges are unresolved; `DATABASE_SCHEMA.md` calls the current limits provisional.
- Do not allow entry into the main app while required setup fields are incomplete.
- Profile persistence must use an approved approach. The schema defines `TB_PEDESTRIAN`, but the app currently uses `SharedPreferences` and has no SQLite code. Database creation and storage migration are separate tasks requiring approval.
- Do not collect a hardware/device identifier unless a documented research requirement justifies it. Any proposed identifier and its purpose require approval.

### Home — existing layout, proposed behavior

- Preserve clear entry points to profile and map/building browsing.
- Route search into the same map/building browsing flow so map selection and map context remain clear.
- Present a building, nearby status, walk time, or navigation availability as fact only when supported by verified data.
- Clearly label any additional sample maps/buildings as **Demo**. Demo content must not use fabricated navigation data or imply it supports real navigation.
- Only verified FSKM CS1 Floor 2 is eligible for real navigation.
- Current nearby cards and “4 min walk” text are static UI content and are not live location data.

### `activity_buildings.xml` — existing layout, proposed behavior

- Support searching maps and buildings on the same screen.
- Provide a visible map selection control. Selecting a different map updates the building list in place without leaving the screen.
- Selecting a building opens floor selection.
- Mark additional sample maps/buildings clearly as **Demo**. Demo selections must not expose fabricated routes or live navigation.
- Only the verified FSKM CS1 Floor 2 may be offered as eligible for real navigation.
- Retain the selected map and query when returning from floor selection where practical.
- Distinguish no matching maps from no matching buildings and provide a clear way to revise or clear the search.
- Current behavior to replace: `MainActivity.renderBuildingList()` filters a fixed Java list rather than verified map/building records.

### `activity_floors.xml` — new

- Show the selected building with an isometric 2D illustration and selectable circular floor controls.
- Clearly label floor numbers/names, selected state, and access restrictions.
- Selecting a floor opens `activity_search.xml` for that floor.
- Only verified FSKM CS1 Floor 2 is eligible for real navigation. Other floors may be shown only with approved data and a **Demo** or unavailable label; do not invent floor geometry or navigation data.
- A floor PIN cannot bypass inherited building or map restrictions.
- Provide loading, empty, and error states if floor information is unavailable.
- The illustration is orientation and selection UI; it must not be presented as verified building geometry unless based on an approved source.

### `activity_search.xml` — existing layout, proposed behavior

- Display the selected floor plan while preserving its aspect ratio.
- Let the user manually select and confirm a valid starting node on that floor before navigation begins.
- Clearly label the selection as the **starting point** or **starting node**. Do not present it as a live position.
- Search for rooms only on the selected floor. Do not accept arbitrary text as a valid destination.
- If no room matches, show the destination-not-found dialog and preserve the selected floor and starting node while allowing query correction.
- Enable route preview only when the selected start, destination, and route data are valid. Do not fabricate a route when required verified data is missing.
- Manual starting-node selection remains required after PDR integration; future live positioning begins from that confirmed initial point.

### `activity_navigation.xml` — existing layout, proposed behavior

- Show a route preview only when generated from verified navigation data for FSKM CS1 Floor 2. Do not present the fixed path in `MapPreviewView` as a real route.
- Before PDR is integrated and verified, do not show simulated movement, animated progress, or a moving user marker as live tracking.
- After future PDR integration, display the estimated position and update it only from the actual PDR output, subject to approved map-matching and route-validation logic.
- Continue to require the manually selected starting node as the initial position for each session.
- Provide a stop/cancel action and confirmation when navigation is active.
- Design an arrival dialog, but do not trigger it or show a successful-arrival state until arrival detection and its dependencies are implemented and verified.
- Save a completed tracking record only after successful arrival detection and only when the approved storage workflow is implemented.

### Profile screens — existing layouts, proposed behavior

- `activity_profile.xml` shows the saved single name and retains the existing dark-mode setting.
- `activity_profile_details.xml` uses one name field instead of separate first and last name fields.
- Preserve editing behavior where consistent with the single-name model.
- Keep gender, age, and height available for viewing and editing.
- Changing profile details must not silently act as logout or erase navigation history.

## 5. Shared design system and reusable components

The existing project defines a Material 3 day/night theme in `values/themes.xml` and `values-night/themes.xml`, with colors and styles in `values/colors.xml`, `values-night/colors.xml`, and `values/styles.xml`.

The existing teal theme is a **provisional starting point only**. Final visual direction and token values must wait for the user’s visual references.

### Proposed token categories (values provisional)

- **Color roles:** primary, secondary, background, surface, primary text, supporting text, outline, error, selection, restriction, demo label, and route.
- **Typography roles:** screen title, section heading, body, field label, helper text, and error text.
- **Spacing roles:** screen margins, card padding, field gaps, list-row padding, and dialog spacing.
- **Shape roles:** cards, text fields, buttons, floor selectors, and dialogs.
- **Touch target roles:** minimum interactive area for buttons, map selectors, and floor controls.
- **Elevation roles:** cards and dialogs, kept consistent across screens.
- **Map roles:** floor-plan surface, walkable route visualization, start-node marker, and future estimated-position marker. Do not use these symbols to depict unverified data.

The current teal color values, Material 3 styles, card shapes, and typography styles may inform a later visual proposal, but they are not final design decisions. Do not finalize new colors, typefaces, icon style, or illustration treatment before reviewing the user’s visual references.

### Reusable UI components

- Continue using `item_building.xml` where appropriate for building results.
- Use consistent selection patterns for maps and floors.
- Reuse field validation, back navigation, loading, error, confirmation, PIN, destination-not-found, and arrival-dialog patterns.
- Ensure visual route styling is reserved for verified route data.
- Make demo labels explicit and consistent wherever sample content appears.

## 6. Dialogs and trigger conditions

| Dialog | Trigger | Required behavior |
|---|---|---|
| Confirmation | User chooses to stop active navigation or confirms another consequential action | Provide explicit cancel and confirm actions; cancel preserves current state |
| Error | A real operation fails or required data cannot be loaded | Explain the issue and available next step without promising unsupported recovery |
| Loading | While actual map, building, floor, or room data is loading | Dismiss when the operation finishes or fails; the existing fixed 650 ms delay is prototype behavior |
| Restricted access / PIN | Selected resource has its own PIN or inherits a parent restriction | Request only necessary PIN(s); enforce full map → building → floor → room inheritance |
| PIN failure | Verification fails | Explain rejection, retain selection, and allow correction or cancellation |
| Destination not found | Search has no matching room on the selected floor | Explain that the room was not found on this floor; dismiss returns to editable search |
| Arrival | Future trigger only: verified navigation logic detects successful arrival | Present a completion message and actions; do not show or trigger this state before arrival detection is implemented and verified |

PINs must be stored as secure hashes, not plaintext, according to `DATABASE_SCHEMA.md`. Secure PIN implementation and any required storage or architecture work are separate tasks requiring approval. The hash format and verification approach remain unresolved. The current hard-coded password in `MainActivity` is not compliant PIN verification.

## 7. Empty, loading, error, cancellation, and success states

- **Empty profile:** Require first-use setup; do not show Home before completion.
- **No maps/buildings/floors:** Explain that no entries are available and provide a safe return path. Do not fill the screen with invented real-world content.
- **No search results:** Distinguish no matching maps/buildings from a room not found on the selected floor.
- **Loading:** Indicate what is loading. Only provide cancellation if the operation can actually be cancelled.
- **Data failure:** Preserve selections and search query where practical. Offer retry only when meaningful.
- **Access denied/cancelled:** Keep restricted content hidden and return to the prior selection state.
- **Route unavailable:** Explain when verified route data is missing or a route cannot be calculated. Do not draw a fabricated fallback route.
- **Navigation cancelled:** Confirm when a navigation session is active, then return to the selected floor or another approved screen.
- **Manual start selection:** Show a selected/confirmed start node distinct from any live user-position indicator.
- **Pre-PDR navigation display:** A route preview may be shown only if based on verified route data. Do not simulate position updates or imply actual live tracking.
- **Future live tracking:** Begin from the manually confirmed start node. Update estimated position only from the integrated and verified PDR output and approved map-matching/route-validation logic.
- **Arrival:** Design the dialog, but do not show successful arrival or save completed-session tracking data until arrival detection and its dependencies are implemented and verified.

## 8. Accessibility and responsive layout

- Provide descriptive accessible labels for map selectors, floor buttons, start-node selection, search controls, and icon-only actions.
- Do not communicate selected, restricted, error, or demo status by color alone. Include text, shape, or state descriptions.
- Maintain readable contrast in light and dark themes; support font scaling without clipping forms, dialogs, or floor labels.
- Make floor and map controls comfortable to tap, including circular floor selectors.
- Preserve the floor plan’s aspect ratio; scroll surrounding content instead of distorting the plan.
- Keep forms usable when the keyboard is visible.
- Provide a logical screen-reader focus order and meaningful descriptions of the floor plan, selected start node, and route state.
- A visual map alone is insufficient to communicate route status or starting-point selection.
- Verify layouts on the Redmi 13 and relevant screen sizes when implementation begins. This specification does not claim device testing.

## 9. Existing functionality to preserve

- Native Android Java/XML implementation and the existing single-activity screen-switching approach.
- Home access to profile and map/building browsing.
- Searchable building-list interaction, using verified data when available.
- Profile editing, dark-mode preference, and back-navigation behavior where compatible with the new profile fields.
- Stop-navigation confirmation pattern.
- Existing day/night theme support and reusable Material styling where practical, subject to later visual references.
- Clear labels for demo content.
- Manual starting-node selection as the required initial position for each navigation session.
- Project constraints: defer the PDR engine, sensor processing, and map-matching implementation; do not present simulated movement as live PDR tracking.
- Only verified FSKM CS1 Floor 2 is eligible for real navigation.
- Database creation, storage migration, secure PIN implementation, and architecture changes remain separate tasks requiring approval.

## 10. Unresolved items requiring a decision

1. **Profile persistence:** Should first-use and edited profile data eventually use the planned `TB_PEDESTRIAN` table, or should the existing `SharedPreferences` approach remain? Any database creation or migration requires a separate approved task.
2. **Profile validation:** What age and height ranges should be enforced? The schema identifies its current limits as provisional.
3. **Research identifier:** Is any hardware/device identifier required by a documented research need? By default, do not collect one.
4. **Map selection control:** What interaction should select/change maps within `activity_buildings.xml`? The map/building hierarchy is defined by the schema, but the user-facing selection control is not.
5. **Demo content:** Which additional maps/buildings, if any, should appear? They must be labeled Demo and must not have fabricated navigation data.
6. **Floor illustration:** What approved source should define the isometric building illustration? Only verified FSKM CS1 Floor 2 is eligible for real navigation.
7. **Floor-plan asset and calibration:** Where is the approved `B0103A-02` floor-plan asset? Its dimensions, orientation, scale interpretation, and coordinate calibration need verification before it is used for navigation.
8. **Starting-node source:** What verified set of valid starting nodes should be selectable on Floor 2, and how should those nodes be presented on the plan? Do not invent node coordinates.
9. **PIN policy:** Which maps, buildings, floors, and rooms require PINs? The schema specifies inheritance rules, but the actual access-control data is not present in the project.
10. **PIN verification:** What secure hash format and verification method should be approved? The schema requires secure hashes and notes local PIN checks are not equivalent to server-side authorization. Implementation requires separate approval.
11. **Future PDR integration:** Which external PDR implementation will be integrated, and what output contract will it provide to the UI? Do not implement or simulate it as part of this UI work.
12. **Arrival criteria:** What verified logic will define successful arrival and permit the arrival dialog to trigger? Until this is implemented and verified, arrival remains a designed but inactive state.
13. **Visual references:** Please provide the visual references to guide final colors, typography, spacing, iconography, cards, dialogs, and illustration style. The current teal theme remains provisional until then.

**Review boundary:** This is the complete revised UI specification for review. No source code, XML layouts, database files, dependencies, Gradle configuration, or other project files were modified.