# PROJECT_RULES.md
# GPS-Free Indoor Navigation Using PDR for FSKM Building

This document defines the approved project requirements, technical constraints, implementation boundaries, and working rules for Codex and other AI coding agents.

**Primary rule:** Inspect the existing project before modifying it. Explain significant proposed changes and obtain approval before implementing them. Preserve the user's intended design and do not silently invent requirements.

---

## 1. Project Overview

### 1.1 Project identity

- **Project title:** GPS-Free Indoor Navigation Using PDR for FSKM Building
- **Institution:** Universiti Teknologi MARA (UiTM)
- **Target building:** FSKM CS1 Building
- **Target floor:** Floor 2
- **Area code:** B0103A-02
- **Floor-plan scale:** 1:400
- **Development environment:** Android Studio
- **Platform:** Native Android
- **Programming language:** Java
- **UI technology:** XML layouts
- **Database:** Local SQLite
- **Network requirement:** Offline-first operation; no external backend is currently required by the approved design
- **Primary test device:** Redmi 13
- **Android target:** Android 14 compatibility, with actual SDK configuration determined from the existing project and approved requirements

### 1.2 Project objective

Develop a native Android application that enables GPS-free indoor navigation within the specified FSKM CS1 building area.

The intended system combines:

1. Smartphone inertial sensor data.
2. Pedestrian Dead Reckoning (PDR).
3. A predefined 2D floor plan.
4. Map matching and drift correction.
5. A graph of walkable nodes and edges.
6. Dijkstra's shortest-path algorithm.
7. Local SQLite storage for map data, destinations, account-related data, and tracking information where required.
8. An Android interface for viewing the floor plan and navigating to destinations.

These are project requirements, not proof that the features have already been implemented. Verify the existing source code and actual behaviour before reporting implementation status.

---

## 2. Confirmed Technology Stack

The following choices are established and must not be changed without explicit approval.

| Component | Confirmed choice |
|---|---|
| IDE | Android Studio |
| Platform | Native Android |
| Language | Java |
| UI layouts | XML |
| Database | SQLite stored locally on the device |
| Positioning approach | Smartphone-based PDR |
| Inertial sensors | Three-axis accelerometer and gyroscope |
| Heading information | Magnetometer fused through a complementary filter |
| Map representation | Predefined 2D floor plan and graph network |
| Pathfinding | Dijkstra's algorithm |
| Primary test device | Redmi 13 |
| Target environment | Android 14 compatibility |

Use native Android APIs, including Android sensor APIs and SQLite APIs, where appropriate. Do not introduce cross-platform bridges, external service dependencies, or wrapper libraries without an approved technical reason.

The sensor acquisition target is approximately **50–100 Hz**, subject to device capability, Android scheduling behaviour, and actual testing. Do not claim a guaranteed sensor delivery rate without measurement.

Inspect the existing Gradle configuration before changing SDK levels, dependencies, build settings, or package structure.

---

## 3. Positioning and Navigation Architecture

The intended navigation pipeline is:

1. Read available accelerometer, gyroscope, and magnetometer data.
2. Estimate pedestrian movement and heading using the approved positioning implementation.
3. Maintain an estimated position in the floor-plan coordinate system.
4. Apply map constraints and map-matching rules.
5. Use the confirmed route and navigation history to validate candidate node transitions.
6. Calculate a destination route using Dijkstra's algorithm.
7. Display the floor plan, estimated position, and route through the Android UI.

The core PDR implementation is deferred. Do not implement the complete pipeline in one task or assume all stages are operational.

### 3.1 Floor plan and coordinate system

- Use the approved floor plan for FSKM CS1 Building, Floor 2, area B0103A-02.
- The documented floor-plan scale is 1:400.
- Verify the actual asset, image dimensions, orientation, scale interpretation, and coordinate transformation before using them in calculations.
- Do not assume that image pixels directly correspond to physical distances.
- Keep the relationship between floor-plan coordinates, physical measurements, and graph coordinates explicit.
- Do not invent room locations, walkable regions, wall positions, or node coordinates and describe them as verified building data.

If the floor-plan asset or necessary calibration information is missing, report the missing information rather than fabricating it.

### 3.2 Graph and pathfinding

The building's walkable layout is represented as a graph:

- **Nodes:** Locations or points representing walkable spaces.
- **Edges:** Valid connections between nodes.
- **Edge weights:** Travel costs used by Dijkstra's algorithm.
- **Destinations:** Rooms or other approved navigation targets associated with appropriate entrance nodes.

Use Dijkstra's algorithm for shortest-path calculation according to the approved graph representation.

Test pathfinding independently with small graphs and known expected results before connecting it to the complete navigation interface.

Do not assume that two visually close nodes are connected by a valid walkable path.

---

## 4. Map Matching, Drift Correction, and Route History

Map matching must account for physical obstacles and the history of the active navigation route.

### 4.1 Collision and wall constraints

- Physical walls and other confirmed non-walkable barriers must constrain valid movement.
- Candidate trajectories that pass through walls or violate the approved walkable map must be rejected or corrected according to the approved matching rules.
- Do not silently move the user to an arbitrary nearby node merely because it is geometrically close.
- Treat collision detection as a planned requirement whose implementation and effectiveness must be tested.

### 4.2 Active-route history validation

Raw proximity alone must not determine node snapping when an active route exists.

The intended process is:

1. Calculate a route to the selected destination using Dijkstra's algorithm.
2. Save the confirmed ordered sequence of nodes for that route.
3. Track movement against the expected route sequence.
4. Validate candidate node transitions using route connectivity and heading information.
5. Restrict snapping to valid candidates on the active route when the route-history rules permit it.
6. Reject candidates that are incompatible with the route sequence or validated movement history.

For example, if sensor drift makes the estimated position appear closer to an unrelated node on another corridor, the system must not automatically snap to that node merely because it is nearest. A valid next node on the confirmed route should be preferred when supported by the transition and heading checks.

The exact thresholds, heading tolerances, transition rules, route-recovery behaviour, and exceptional cases must be specified before implementation if they are not already defined in the repository or approved documentation.

Do not replace this approach with simple nearest-node snapping without explicit approval.

### 4.3 Route changes and recovery

If the destination changes or the active route is recalculated, ensure the saved route sequence and related navigation state are updated consistently.

Do not invent recovery behaviour for severe drift, route deviation, or unreachable destinations. Propose a clear strategy and request approval when the required behaviour is not already established.

---

## 5. PDR Engine: Deferred Implementation

**Do not implement the core PDR engine or sensor-processing algorithms at this stage.**

The PDR tracking logic and sensor-processing module are intended to be integrated later from an external GitHub repository.

This restriction includes, unless separately approved:

- Step-detection algorithms.
- Stride-length estimation.
- Heading-estimation implementation.
- Sensor fusion and complementary-filter implementation.
- PDR position-update calculations.
- The complete live sensor-tracking pipeline.

### 5.1 Permitted preparatory work

Codex may prepare a clean integration structure, subject to the current task's scope, such as:

- `pdr/`
- `sensors/`
- `navigation/engine/`

These are illustrative package or directory names, not mandatory existing paths. Inspect the repository's Java package structure before choosing actual locations.

Permitted preparation may include:

- Empty packages or appropriately scoped placeholder classes.
- Interface definitions for future integration.
- Documented method signatures and expected inputs and outputs.
- Integration notes describing dependencies and expected data contracts.
- Non-functional stubs clearly labelled as placeholders.

Do not implement fake positioning logic or present stubs as working functionality.

### 5.2 Placeholder preservation

- Do not delete or rename the reserved placeholder packages without explicit approval.
- Do not overwrite their interfaces or integration notes without approval.
- Do not populate placeholders with a newly invented PDR engine.
- Do not import, clone, or merge an external repository unless instructed to do so.
- When the external repository is provided, inspect its licence, structure, dependencies, API, and compatibility before proposing integration changes.

Any later implementation of the deferred engine requires explicit approval of the relevant task.

---

## 6. SQLite Database Architecture

The application uses a local SQLite database stored in the device's internal storage.

The intended offline-first database supports:

- Pedestrian records.
- Administrative records.
- Map metadata.
- Building and floor information.
- Room and destination records.
- Navigation graph nodes and edges.
- Tracking coordinates and navigation-related state.

The approved table design is documented in `DATABASE_SCHEMA.md`.

### 6.1 Database implementation rules

- Use native Android SQLite facilities and Java-compatible APIs where appropriate.
- Consult `DATABASE_SCHEMA.md` before modifying database tables or queries.
- Preserve the approved table and column names unless a schema change is explicitly approved.
- Maintain referential integrity through appropriate foreign keys.
- Create indexes for relevant foreign-key columns and frequently used queries after checking the schema and access patterns.
- Verify SQLite foreign-key enforcement is enabled and working where required.
- Use transactions for related changes that must succeed or fail together.
- Use parameterized queries rather than constructing SQL with untrusted string concatenation.
- Use prepared statements or suitable parameterized Android SQLite APIs where applicable.
- Avoid loading unnecessary data into memory.
- Use RAM caching for map metadata or graph data only where justified by access patterns and available memory.
- Ensure cached data can be refreshed when the underlying database data changes.
- Keep database access separate from UI code where practical.
- Do not introduce a remote backend or cloud database without explicit approval.

### 6.2 Credentials and privacy

Local storage does not automatically make credentials secure.

- Never store administrative passwords as plaintext.
- Use an appropriate password-hashing approach for locally verified credentials.
- Do not treat a client-side login check as a secure authorization boundary against someone who controls the device.
- Do not log passwords, PINs, or other credentials.
- Minimize device-identifying information and explain its purpose before implementing collection or storage.
- Do not add permissions or collect personal information without an established requirement.

If the existing schema contains a credential field whose security treatment is not defined, explain the issue before implementing authentication.

---

## 7. Inspection-First Development Workflow

### 7.1 Before editing

For a new feature or significant change:

1. Inspect the relevant project files and directory structure.
2. Identify existing classes, layouts, resources, dependencies, and data flows.
3. Check whether the requested functionality already exists.
4. Identify the files likely to change.
5. Identify missing requirements, assets, or technical decisions.
6. Explain the proposed approach and its impact.
7. Wait for explicit user approval before editing.

For small, clearly scoped fixes, follow the direct request after inspecting the relevant code and keep changes isolated.

### 7.2 Approval required

Obtain explicit approval before:

- Changing the application architecture.
- Changing the database schema or table relationships.
- Changing map-matching or route-history logic.
- Implementing the deferred PDR engine.
- Importing or merging an external PDR repository.
- Adding dependencies or external services.
- Changing confirmed technology choices.
- Modifying unrelated screens or application flows.
- Deleting or replacing placeholder packages.
- Performing destructive Git operations.

If a task unexpectedly requires a change outside its approved scope, pause and explain why.

### 7.3 Preserve unrelated work

- Modify only files necessary for the approved task.
- Do not rewrite the entire application to implement one feature.
- Do not replace the existing architecture for convenience.
- Do not delete, rename, or reformat unrelated files.
- Do not overwrite existing XML layouts or working logic without a task-specific reason and approval.
- Preserve reserved PDR, sensor, and navigation-engine placeholders.
- Do not discard uncommitted user changes.
- Review the final diff for unexpected modifications.

### 7.4 Explain the code

For each meaningful implementation, explain:

- What changed and why.
- Which files were created or modified.
- How the feature works.
- How it integrates with native Android components.
- How it interacts with SQLite, map data, route history, or Dijkstra routing where relevant.
- What assumptions were made.
- How to test it.
- What remains incomplete.

Use actual filenames and class or method names. Do not describe unverified functionality as complete.

---

## 8. UI and XML Rules

- Use Java and XML layouts.
- Inspect existing screens, navigation, themes, styles, and resources before adding a screen.
- Preserve established naming conventions and UI patterns where practical.
- Reuse suitable components rather than creating unnecessary duplicates.
- Do not redesign unrelated screens.
- Keep UI logic separate from navigation algorithms and database operations where practical.
- Do not invent missing design specifications or building assets.
- Ensure the floor plan preserves its intended aspect ratio unless an approved requirement specifies otherwise.
- Verify layout behaviour on relevant screen sizes where possible.

When asked to add a screen, first identify its purpose, entry point, required components, expected behaviour, and affected files. For significant work, propose the plan and wait for approval.

---

## 9. Verification and Testing

Verify claims against the actual code and available test results.

Relevant checks may include:

- Android build and resource compilation.
- App startup and screen navigation.
- SQLite schema creation and upgrades.
- Foreign-key integrity.
- Query correctness and transaction behaviour.
- Graph construction and connectivity.
- Dijkstra shortest-path test cases.
- Map matching with controlled position estimates.
- Route-history and heading-based transition validation.
- Wall and walkability constraints.
- Sensor API availability and actual event rates on the Redmi 13.
- Integration with the later external PDR engine.
- End-to-end navigation behaviour.

Do not claim to have tested the external PDR engine before its integration.

Clearly distinguish:
- **Verified:** Tested and passed.
- **Failed:** Tested and failed.
- **Not tested:** Not verified.
- **Blocked:** Unable to test, with the reason stated.

A successful build does not establish positioning accuracy or prove that a route matches the real building.

Never fabricate measurements, test results, or device verification.

---

## 10. Git and Change Safety

- Inspect Git status before potentially disruptive changes.
- Preserve existing uncommitted work.
- Do not run destructive Git commands or rewrite history without approval.
- Prefer small, reviewable changes.
- Review the diff after implementation.
- Recommend checkpoint commits after verified milestones.
- Do not create commits unless authorized by the user or the established workflow.

---

## 11. Required Task Report

Finish each implementation task with:

### Implemented
What was actually changed.

### Files changed
Every created, modified, moved, or deleted file and its purpose.

### Integration
How the changes connect to the existing application, native Android APIs, SQLite, map matching, or routing where relevant.

### Verification
Checks performed and their actual results.

### Limitations
Unverified behaviour, known issues, missing assets, and unresolved decisions.

### Next step
The smallest useful next task, without automatically beginning it.

---

## 12. Definition of Done

A task is complete only when:

- The approved requirements have been addressed.
- Changes remain within the approved scope.
- Relevant build checks and tests have been run where possible.
- Verification results have been reported honestly.
- Changed files and important implementation decisions have been explained.
- Limitations and unverified behaviour have been documented.
- No unrelated changes have been silently included.

Generated code alone is not evidence of completion.

### Code formatting and readability

- Keep Java, XML, Gradle, and other source files consistently formatted and human-readable.
- For XML, place each attribute on its own line when an element has several attributes.
- Use consistent indentation and blank lines between logical sections.
- Add concise XML comments for major layout sections where useful.
- Do not compress entire XML elements or layouts onto single lines.
- Before finishing a task, apply the appropriate formatter and inspect the diff for unnecessarily compressed code.
- Preserve existing behavior when formatting code.

---

## 13. Implementation Status Checklist

Do not infer completion from this document. Verify the current repository and update these items only when evidence supports doing so.

- [ ] Existing codebase inspected and documented.
- [ ] Current app builds and launches.
- [ ] Existing screens and navigation verified.
- [ ] SQLite schema implemented and validated.
- [ ] Foreign-key constraints and relevant indexes verified.
- [ ] Floor-plan asset and coordinate mapping validated.
- [ ] Navigation graph defined and validated.
- [ ] Dijkstra routing implemented and tested.
- [ ] Route-history validation specified and tested.
- [ ] Wall and walkability constraints implemented and tested.
- [ ] PDR integration placeholders prepared.
- [ ] External PDR repository selected and reviewed.
- [ ] PDR engine integrated after explicit approval.
- [ ] Sensor event behaviour tested on the target device.
- [ ] Full navigation flow integrated and evaluated.
- [ ] Backend decision documented as local-only or revised with approval, if applicable.

Do not mark the deferred PDR engine as implemented until the external implementation has actually been integrated and tested.
