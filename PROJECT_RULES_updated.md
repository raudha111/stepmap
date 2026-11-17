**# PROJECT_RULES.md**

**# GPS-Free Indoor Navigation Using PDR for FSKM Building**



This document defines the approved project requirements, technical constraints, implementation boundaries, and working rules for Codex and other AI coding agents.



**\*\*Primary rule:\*\*** Inspect the existing project before modifying it. Explain significant proposed changes and obtain approval before implementing them. Preserve the user's intended design and do not silently invent requirements.



**---**



**## 1. Project Overview**



**### 1.1 Project identity**



\- **\*\*Project title:\*\*** GPS-Free Indoor Navigation Using PDR for FSKM Building

\- **\*\*Institution:\*\*** Universiti Teknologi MARA (UiTM)

\- **\*\*Target building:\*\*** FSKM CS1 Building

\- **\*\*Target floor:\*\*** Floor 2

\- **\*\*Area code:\*\*** B0103A-02

\- **\*\*Floor-plan scale:\*\*** 1:400

\- **\*\*Development environment:\*\*** Android Studio

\- **\*\*Platform:\*\*** Native Android

\- **\*\*Programming language:\*\*** Java

\- **\*\*UI technology:\*\*** XML layouts

\- **\*\*Database:\*\*** Local SQLite

\- **\*\*Network requirement:\*\*** Offline-first operation; no external backend is currently required by the approved design

\- **\*\*Primary test device:\*\*** Redmi 13

\- **\*\*Android target:\*\*** Android 14 compatibility, with actual SDK configuration determined from the existing project and approved requirements



**### 1.2 Project objective**



Develop a native Android application that enables GPS-free indoor navigation within the specified FSKM CS1 building area.



The intended system combines:



1\. Smartphone inertial sensor data.

2\. Pedestrian Dead Reckoning (PDR).

3\. A predefined 2D floor plan.

4\. Map matching and drift correction.

5\. A graph of walkable nodes and edges.

6\. Dijkstra's shortest-path algorithm.

7\. Local SQLite storage for map data, destinations, account-related data, and tracking information where required.

8\. An Android interface for viewing the floor plan and navigating to destinations.



These are project requirements, not proof that the features have already been implemented. Verify the existing source code and actual behaviour before reporting implementation status.



**---**



**## 2. Confirmed Technology Stack**



The following choices are established and must not be changed without explicit approval.



\| Component | Confirmed choice |

\|---|---|

\| IDE | Android Studio |

\| Platform | Native Android |

\| Language | Java |

\| UI layouts | XML |

\| Database | SQLite stored locally on the device |

\| Positioning approach | Smartphone-based PDR |

\| Inertial sensors | Three-axis accelerometer and gyroscope |

\| Heading information | Magnetometer fused through a complementary filter |

\| Map representation | Predefined 2D floor plan and graph network |

\| Pathfinding | Dijkstra's algorithm |

\| Primary test device | Redmi 13 |

\| Target environment | Android 14 compatibility |



Use native Android APIs, including Android sensor APIs and SQLite APIs, where appropriate. Do not introduce cross-platform bridges, external service dependencies, or wrapper libraries without an approved technical reason.



The sensor acquisition target is approximately **\*\*50–100 Hz\*\***, subject to device capability, Android scheduling behaviour, and actual testing. Do not claim a guaranteed sensor delivery rate without measurement.



Inspect the existing Gradle configuration before changing SDK levels, dependencies, build settings, or package structure.



**---**



**## 3. Positioning and Navigation Architecture**



The intended navigation pipeline is:



1\. Read available accelerometer, gyroscope, and magnetometer data.

2\. Estimate pedestrian movement and heading using the approved positioning implementation.

3\. Maintain an estimated position in the floor-plan coordinate system.

4\. Apply map constraints and map-matching rules.

5\. Use the confirmed route and navigation history to validate candidate node transitions.

6\. Calculate a destination route using Dijkstra's algorithm.

7\. Display the floor plan, estimated position, and route through the Android UI.



The core PDR implementation is deferred. Do not implement the complete pipeline in one task or assume all stages are operational.



**### 3.1 Floor plan and coordinate system**



\- Use the approved floor plan for FSKM CS1 Building, Floor 2, area B0103A-02.

\- The documented floor-plan scale is 1:400.

\- Verify the actual asset, image dimensions, orientation, scale interpretation, and coordinate transformation before using them in calculations.

\- Do not assume that image pixels directly correspond to physical distances.

\- Keep the relationship between floor-plan coordinates, physical measurements, and graph coordinates explicit.

\- Do not invent room locations, walkable regions, wall positions, or node coordinates and describe them as verified building data.



If the floor-plan asset or necessary calibration information is missing, report the missing information rather than fabricating it.



**### 3.2 Graph and pathfinding**



The building's walkable layout is represented as a graph:



\- **\*\*Nodes:\*\*** Locations or points representing walkable spaces.

\- **\*\*Edges:\*\*** Valid connections between nodes.

\- **\*\*Edge weights:\*\*** Travel costs used by Dijkstra's algorithm.

\- **\*\*Destinations:\*\*** Rooms or other approved navigation targets associated with appropriate graph nodes.



Use Dijkstra's algorithm for shortest-path calculation according to the approved graph representation.



Test pathfinding independently with small graphs and known expected results before connecting it to the complete navigation interface.



Do not assume that two visually close nodes are connected by a valid walkable path.



**---**



**## 4. Map Matching, Drift Correction, and Route History**



Map matching must account for physical obstacles and the history of the active navigation route.



**### 4.1 Collision and wall constraints**



\- Physical walls and other confirmed non-walkable barriers must constrain valid movement.

\- Candidate trajectories that pass through walls or violate the approved walkable map must be rejected or corrected according to the approved matching rules.

\- Do not silently move the user to an arbitrary nearby node merely because it is geometrically close.

\- Treat collision detection as a planned requirement whose implementation and effectiveness must be tested.



**### 4.2 Active-route history validation**



Raw proximity alone must not determine node snapping when an active route exists.



The intended process is:



1\. Calculate a route to the selected destination using Dijkstra's algorithm.

2\. Save the confirmed ordered sequence of nodes for that route.

3\. Track movement against the expected route sequence.

4\. Validate candidate node transitions using route connectivity and heading information.

5\. Restrict snapping to valid candidates on the active route when the route-history rules permit it.

6\. Reject candidates that are incompatible with the route sequence or validated movement history.



For example, if sensor drift makes the estimated position appear closer to an unrelated node on another corridor, the system must not automatically snap to that node merely because it is nearest. A valid next node on the confirmed route should be preferred when supported by the transition and heading checks.



The exact thresholds, heading tolerances, transition rules, route-recovery behaviour, and exceptional cases must be specified before implementation if they are not already defined in the repository or approved documentation.



Do not replace this approach with simple nearest-node snapping without explicit approval.



**### 4.3 Route changes and recovery**



If the destination changes or the active route is recalculated, ensure the saved route sequence and related navigation state are updated consistently.



Do not invent recovery behaviour for severe drift, route deviation, or unreachable destinations. Propose a clear strategy and request approval when the required behaviour is not already established.



**---**



**## 5. PDR Engine: Deferred Implementation**



**\*\*Do not implement the core PDR engine or sensor-processing algorithms at this stage.\*\***



The PDR tracking logic and sensor-processing module are intended to be integrated later from an external GitHub repository.



This restriction includes, unless separately approved:



\- Step-detection algorithms.

\- Stride-length estimation.

\- Heading-estimation implementation.

\- Sensor fusion and complementary-filter implementation.

\- PDR position-update calculations.

\- The complete live sensor-tracking pipeline.



**### 5.1 Permitted preparatory work**



Codex may prepare a clean integration structure, subject to the current task's scope, such as:



\- \`pdr/\`

\- \`sensors/\`

\- \`navigation/engine/\`



These are illustrative package or directory names, not mandatory existing paths. Inspect the repository's Java package structure before choosing actual locations.



Permitted preparation may include:



\- Empty packages or appropriately scoped placeholder classes.

\- Interface definitions for future integration.

\- Documented method signatures and expected inputs and outputs.

\- Integration notes describing dependencies and expected data contracts.

\- Non-functional stubs clearly labelled as placeholders.



Do not implement fake positioning logic or present stubs as working functionality.



**### 5.2 Placeholder preservation**



\- Do not delete or rename the reserved placeholder packages without explicit approval.

\- Do not overwrite their interfaces or integration notes without approval.

\- Do not populate placeholders with a newly invented PDR engine.

\- Do not import, clone, or merge an external repository unless instructed to do so.

\- When the external repository is provided, inspect its licence, structure, dependencies, API, and compatibility before proposing integration changes.



Any later implementation of the deferred engine requires explicit approval of the relevant task.



**---**



**## 6. SQLite Database Architecture**



The application uses a local SQLite database stored in the device's internal storage.



The intended offline-first database supports:



\- Pedestrian records.

\- Administrative records.

\- Map metadata.

\- Building and floor information.

\- Room and destination records.

\- Navigation graph nodes and edges.

\- Completed navigation tracking records. Live PDR coordinates remain in application memory and are not persisted as a coordinate history.



The approved table design is documented in \`DATABASE_SCHEMA.md\`.



**### 6.1 Database implementation rules**



\- Use native Android SQLite facilities and Java-compatible APIs where appropriate.

\- Consult \`DATABASE_SCHEMA.md\` before modifying database tables or queries.

\- Preserve the approved table and column names unless a schema change is explicitly approved.

\- Maintain referential integrity through appropriate foreign keys.

\- Create indexes for relevant foreign-key columns and frequently used queries after checking the schema and access patterns.

\- Verify SQLite foreign-key enforcement is enabled and working where required.

\- Use transactions for related changes that must succeed or fail together.

\- Use parameterized queries rather than constructing SQL with untrusted string concatenation.

\- Use prepared statements or suitable parameterized Android SQLite APIs where applicable.

\- Avoid loading unnecessary data into memory.

\- Use RAM caching for map metadata or graph data only where justified by access patterns and available memory.

\- Ensure cached data can be refreshed when the underlying database data changes.

\- Keep database access separate from UI code where practical.

\- Do not introduce a remote backend or cloud database without explicit approval.



**### 6.2 Credentials and privacy**



Local storage does not automatically make credentials secure.



\- Never store administrative passwords as plaintext.

\- Use an appropriate password-hashing approach for locally verified credentials.

\- Do not treat a client-side login check as a secure authorization boundary against someone who controls the device.

\- Do not log passwords, PINs, or other credentials.

\- Minimize device-identifying information and explain its purpose before implementing collection or storage.

\- Do not add permissions or collect personal information without an established requirement.



If the existing schema contains a credential field whose security treatment is not defined, explain the issue before implementing authentication.



**---**



### 6.3 Approved database schema and relationships

The approved database contains **nine tables**. Consult `DATABASE_SCHEMA.md` for the authoritative SQL definitions and exact constraints. The following decisions explain the intended meaning and must be preserved when implementing models, repositories, queries, and UI workflows.

| Table | Purpose and approved fields/decisions |
|---|---|
| `TB_ADMIN` | `ADMIN_ID` (TEXT PK), `ADMIN_USERNAME` (TEXT NOT NULL UNIQUE), `ADMIN_PASSWORD` (TEXT NOT NULL; stores a password hash, never plaintext). |
| `TB_MAP` | `MAP_ID` (TEXT PK), `MAP_NAME`, `MAP_CREATED_DATE`, nullable hashed `MAP_PIN`, and `FK_ADMIN_ID` referencing `TB_ADMIN`. A map is a collection of buildings. |
| `TB_BUILDING` | `BUILD_ID` (TEXT PK), `BUILD_NAME`, nullable `BUILD_CAPTION`, nullable hashed `BUILD_PIN`, and `FK_MAP_ID` referencing `TB_MAP`. Do not add `BUILD_FLOORS` or `FK_ADMIN_ID`; floor count is derived from `TB_FLOOR`, and building-level admin ownership is not part of the approved design. Existing records may have a `NULL` caption; do not invent values. |
| `TB_FLOOR` | `FLOOR_ID` (TEXT PK), `FLOOR_NUMBER` (INTEGER), `FLOOR_MAP_IMAGE`, `FLOOR_PIN` (nullable hash), `FLOOR_MAP_WIDTH_PX`, `FLOOR_MAP_HEIGHT_PX`, `FLOOR_METRES_PER_PIXEL`, `FK_BUILD_ID`, and `FK_ADMIN_ID`. Both foreign keys reference their respective building and admin records. Keep `FK_ADMIN_ID`: floors are created individually and may have different administrators. |
| `TB_PEDESTRIAN` | `PED_ID` (TEXT PK), `PED_NAME`, nullable `PED_AGE`, nullable `PED_HEIGHT_CM`, and `PED_GENDER`. Do not add `PED_DEVICE_ID` or collect unnecessary device-identifying information. |
| `TB_NODE` | `NODE_ID` (TEXT PK), nullable `NODE_NAME`, `NODE_TYPE`, `NODE_X`, `NODE_Y`, and `FK_FLOOR_ID`. Coordinates use original floor-plan image pixels. |
| `TB_EDGE` | `EDGE_ID` (TEXT PK), `CONNECTION_ID`, `EDGE_WEIGHT` (metres), `FK_EDGE_START`, and `FK_EDGE_END`. Each row represents one segment between adjacent nodes. |
| `TB_ROOM` | `ROOM_ID` (TEXT PK), nullable `ROOM_PIN`, `FK_FLOOR_ID`, and `FK_NODE_ID` (NOT NULL, UNIQUE) referencing its one ROOM node. The linked node's `NODE_NAME` is the room label. |
| `TB_TRACK` | `TRACK_ID` (TEXT PK), `TRACK_START_TIMESTAMP`, `TRACK_END_TIMESTAMP`, `TRACK_TIMESTAMP`, `FK_PED_ID`, `FK_TRACK_ROOM_ID`, `FK_CURR_FLOOR_ID`, and `FK_START_NODE_ID`. It records a successfully completed navigation session. |

All IDs are stored as `TEXT`.

#### ID conventions

- General entity IDs use an application-managed, three-digit sequence: `ped001`, `adm001`, `map001`, `build001`, `floor001`, `room001`, `edge001`, and `track001`.
- Node IDs use separate prefixes: manually authored nodes use `NODE_001`, `NODE_002`, etc.; generated intermediate nodes use `AUTO_001`, `AUTO_002`, etc.
- Node IDs must not embed building or floor identifiers. Floor ownership is represented by `FK_FLOOR_ID`.
- Logical connection IDs use `CONN_001`, `CONN_002`, etc. They are globally unique and are separate from `EDGE_ID`.
- Generate IDs through application-managed counters. Do not generate node IDs by scanning only the current floor if the database primary key is global; that can create collisions across floors.
- Do not reuse the old in-memory `PATH_###` naming convention for persisted `CONNECTION_ID` values.

#### Floor-plan metadata and coordinates

- The floor image reference identifies the image asset. Store its original pixel width and height and the current metres-per-pixel scale in `TB_FLOOR`.
- Current working floor metadata: image reference `floor_plan_redraw`, width `6069`, height `4233`, and scale `0.054834` metres per pixel. The scale may be updated after physical measurement; do not silently replace it.
- Node X/Y values refer to the original image pixels, not the resized bitmap, sampled bitmap, view, or screen.
- For two nodes with original-image coordinates `(x1, y1)` and `(x2, y2)`, calculate:
  `distance_pixels = sqrt((x2 - x1)^2 + (y2 - y1)^2)`
  `distance_metres = distance_pixels * FLOOR_METRES_PER_PIXEL`
- Persist `EDGE_WEIGHT` in metres. Do not use display-space distances or assume that image resizing preserves the coordinate values used by the database.

### 6.4 Graph nodes, edges, and logical connections

#### Nodes

- `NODE_TYPE` currently includes `INTERSECTION`, `ROOM`, and `ENTRANCE` in the existing schema snapshot. Removal of `ENTRANCE` is planned housekeeping but must not be performed unless the user explicitly includes it in the task.
- Manual nodes are created by an administrator and are selectable/clickable in the authoring interface.
- Generated `AUTO_###` nodes are intermediate points inserted along a manually authored connection, approximately every 5 metres using the floor's metres-per-pixel scale. They are not selectable/clickable in the authoring UI and are rendered as small grey points.
- Generated nodes must be persisted as actual `TB_NODE` records when their connection is saved. They are not temporary display-only coordinates.
- `NODE_NAME` is the sole room label. Each room has one direct `TB_ROOM.FK_NODE_ID` reference to a `TB_NODE` row with `NODE_TYPE = 'ROOM'`; that node must have the same `FK_FLOOR_ID` as the room. Enforce one-to-one assignment with `UNIQUE(FK_NODE_ID)`.
- Resolve room nodes by the stored node ID, not by matching names. Do not add `ROOM_NAME`, `ROOM_NUMBER`, a reverse node foreign key, a junction table, or a `ROOM_ENTRANCE` field.
- A room is routable only when its ROOM node is connected to the graph. An unconnected room node is unreachable.

#### Edges and graph construction

- An edge is one segment between two adjacent nodes. A logical path authored by an administrator may contain multiple edge rows.
- All edge rows belonging to one continuous logical path share the same `CONNECTION_ID`.
- Edges are bidirectional. Store only one physical edge row for a node pair. When constructing the in-memory graph, add adjacency in both directions.
- Dijkstra operates on the in-memory graph of nodes and edges, not by querying SQLite for every traversal step.
- Different logical connections can intersect and form a combined route when they share the exact same node record. For example, connection A-B-C-D and connection B-E-F can support a route A-B-E-F because both paths share node B.
- A visual crossing or two geometrically close nodes do not create connectivity unless they share a graph node or have an explicitly stored edge.
- `CONNECTION_ID` is a grouping identifier, not a foreign key and not a substitute for graph connectivity.

#### Edge validation and database constraints

Both the application and database must reject:
1. A self-connection where the start and end node are the same.
2. A duplicate physical edge between the same two nodes, regardless of endpoint order. A-B and B-A represent the same undirected segment.

The database should enforce the self-connection rule with a check equivalent to `CHECK (FK_EDGE_START <> FK_EDGE_END)`. It should enforce unordered pair uniqueness with a unique expression index equivalent to:

```sql
CREATE UNIQUE INDEX idx_edge_unique_pair
ON TB_EDGE (
    MIN(FK_EDGE_START, FK_EDGE_END),
    MAX(FK_EDGE_START, FK_EDGE_END)
);
```

The application must perform the same validation before insertion and provide a useful error rather than relying only on a database exception. Validate that both endpoints belong to the same floor. Use transactions for inserting generated nodes and their associated edges.

#### Authoring and saving a connection

1. The administrator selects manual nodes in order.
2. Validate the selected nodes and their floor ownership.
3. Generate intermediate AUTO nodes at approximately 5-metre intervals, using the floor's stored scale and original-image coordinates.
4. Assign one globally unique `CONN_###` ID to the new continuous logical path.
5. Assign separate `edge###` IDs to each adjacent node pair.
6. Insert generated nodes before inserting edge rows that reference them.
7. Insert every adjacent pair as one edge row, with all rows in the authored path sharing the same `CONNECTION_ID`.
8. Perform the related inserts in one database transaction. Roll back the entire save if any required insert fails.
9. Do not persist UI-only placeholders, pending coordinates, or temporary identifiers.

#### Removing a segment or deleting a manual node

**Do not delete every edge that shares a `CONNECTION_ID` just because one segment or one node is being removed.** A connection ID groups a path; it is not a cascade-delete instruction.

- When an administrator removes one selected segment, remove only the edge segment(s) that represent that selected portion. Preserve all unaffected path portions.
- Remove generated AUTO nodes from the removed portion only when they are no longer referenced by any surviving edge.
- If removing a segment splits a logical path into two disconnected surviving portions, those portions must receive separate, globally unique `CONN_###` IDs.
- When a manual node is deleted, remove the edges directly connected to that node. Do not delete every edge in the logical connection.
- Clean up generated AUTO nodes that become orphaned because their adjacent edges were removed. Retain any AUTO node still referenced by a surviving edge.
- Preserve unaffected manual nodes and unaffected path segments. Never automatically delete other manual nodes.
- Example: for A → AUTO_001 → B → AUTO_002 → C → AUTO_003 → D, deleting manual node B removes the edges on A-B and B-C, removes B, and removes AUTO_001/AUTO_002 if they are no longer referenced. The C → AUTO_003 → D portion remains. The surviving A-side and C-D-side, if both have edges, are separate logical paths and must not share one `CONNECTION_ID`.
- After deletion, regroup surviving connected path components and ensure each continuous logical path has one valid connection ID. Do not reuse an ID across disconnected components.
- Perform deletion, orphan cleanup, and connection-ID regrouping in one transaction. Show a confirmation before destructive deletion.
- Preserve existing path-splitting behaviour in the in-memory authoring model when adapting it to database persistence.

The exact policy for which surviving component retains an old ID when a path splits may be chosen during implementation, but it must be deterministic and must never cause two disconnected paths to share an ID or create a duplicate ID.

### 6.5 Room and destination records

- `TB_ROOM` stores only the room ID, optional PIN, floor ID, and unique required node ID. The linked `TB_NODE.NODE_NAME` supplies the room label and search text.
- The linked ROOM node and room record must refer to the same floor. The direct node FK is the persistent association.
- Do not add a separate entrance field or relationship. The linked room node is the graph destination.
- Destination search should retrieve room records and resolve their linked node by `FK_NODE_ID`.
- A room without a corresponding connected ROOM node must be treated as unreachable; do not invent a route or silently attach it to the nearest node.

### 6.6 Pedestrian and completed navigation tracking

- `TB_PEDESTRIAN` stores only the approved pedestrian profile fields. Do not add `PED_DEVICE_ID`.
- `TB_TRACK` stores one record only after successful arrival at the selected destination.
- Do not save a tracking record for a cancelled, failed, or incomplete navigation session.
- `TRACK_START_TIMESTAMP` is the navigation start time.
- `TRACK_END_TIMESTAMP` is the arrival-detection time.
- `TRACK_TIMESTAMP` is the time the completed record is persisted.
- Store timestamps consistently in UTC.
- `FK_START_NODE_ID` is the first valid node selected by map matching when navigation begins. It is the initial snapped node, not necessarily the first node visited after movement begins.
- The starting node, destination room, and selected floor must be consistent and belong to the same floor under the current single-floor navigation scope.
- Live PDR X/Y position is held in application memory. Do not add current-coordinate columns or persist a per-step trajectory/history unless the user explicitly approves a scope change.
- Save the tracking record only after arrival has been successfully detected and validated.

### 6.7 Credential hashing and local security

- Administrative passwords and map, building, floor, and room PINs must never be stored as plaintext. Their corresponding database fields store hashes.
- The selected password-hashing scheme is PBKDF2-HMAC-SHA-256 with 600,000 iterations, a cryptographically secure random salt of at least 16 bytes, and a 256-bit derived key.
- Store the encoded value in a self-describing format such as `pbkdf2-sha256$600000$<salt_base64>$<derived_key_base64>`.
- Use a compatible implementation for the app's minimum Android API level. Do not assume every Android API 24 provider supports the required PBKDF2-HMAC-SHA-256 configuration; verify provider compatibility or use an approved compatible implementation.
- Verify credentials by deriving a key using the parameters stored with the hash and comparing derived bytes in constant time.
- Use a unique random salt per credential. Never log passwords, PINs, salts, or derived keys.
- Short PINs are vulnerable to offline brute-force attacks if an attacker obtains the database. Apply appropriate attempt limits/delays in the application and do not describe local PIN checks as a strong security boundary against someone who controls the device.
- Do not add device identifiers or personal data without an approved purpose.

### 6.8 Database integration and repository boundaries

- Database creation alone does not constitute database integration. Screens and repositories must actually read and write the relevant records.
- Keep SQLite operations out of UI event handlers where practical. Use repositories or a suitable data-access layer to mediate between UI, models, and `SQLiteDatabase`.
- Use one appropriately managed database helper/repository lifecycle rather than opening and closing the database on every screen transition.
- Load graph data for the selected floor into memory when needed, then run Dijkstra against that in-memory graph.
- Refresh or invalidate cached map/graph data after database changes so that authoring edits are reflected in subsequent routing.
- Keep in-memory models aligned with the approved schema. In particular, do not retain removed fields such as `PED_DEVICE_ID`, `ROOM_ENTRANCE`, or persisted live-track coordinates unless a separately approved schema change is made.
- Use explicit database versioning and implement migrations when a schema change must preserve user data. During development, a database reset may be used only when the user has approved it and the data is safe to discard.
- A schema change involving table constraints may require a table rebuild/migration. Do not assume changing `onCreate()` will update an already-installed database.
- Index foreign-key columns and frequently queried columns after reviewing actual query patterns. Do not add indexes blindly or change the approved schema without explaining the impact.



**## 7. Inspection-First Development Workflow**



**### 7.1 Before editing**



For a new feature or significant change:



1\. Inspect the relevant project files and directory structure.

2\. Identify existing classes, layouts, resources, dependencies, and data flows.

3\. Check whether the requested functionality already exists.

4\. Identify the files likely to change.

5\. Identify missing requirements, assets, or technical decisions.

6\. Explain the proposed approach and its impact.

7\. Wait for explicit user approval before editing.



For small, clearly scoped fixes, follow the direct request after inspecting the relevant code and keep changes isolated.



**### 7.2 Approval required**



Obtain explicit approval before:



\- Changing the application architecture.

\- Changing the database schema or table relationships.

\- Changing map-matching or route-history logic.

\- Implementing the deferred PDR engine.

\- Importing or merging an external PDR repository.

\- Adding dependencies or external services.

\- Changing confirmed technology choices.

\- Modifying unrelated screens or application flows.

\- Deleting or replacing placeholder packages.

\- Performing destructive Git operations.



If a task unexpectedly requires a change outside its approved scope, pause and explain why.



**### 7.3 Preserve unrelated work**



\- Modify only files necessary for the approved task.

\- Do not rewrite the entire application to implement one feature.

\- Do not replace the existing architecture for convenience.

\- Do not delete, rename, or reformat unrelated files.

\- Do not overwrite existing XML layouts or working logic without a task-specific reason and approval.

\- Preserve reserved PDR, sensor, and navigation-engine placeholders.

\- Do not discard uncommitted user changes.

\- Review the final diff for unexpected modifications.



**### 7.4 Explain the code**



For each meaningful implementation, explain:



\- What changed and why.

\- Which files were created or modified.

\- How the feature works.

\- How it integrates with native Android components.

\- How it interacts with SQLite, map data, route history, or Dijkstra routing where relevant.

\- What assumptions were made.

\- How to test it.

\- What remains incomplete.



Use actual filenames and class or method names. Do not describe unverified functionality as complete.



**---**



**## 8. UI and XML Rules**



\- Use Java and XML layouts.

\- Inspect existing screens, navigation, themes, styles, and resources before adding a screen.

\- Preserve established naming conventions and UI patterns where practical.

\- Reuse suitable components rather than creating unnecessary duplicates.

\- Do not redesign unrelated screens.

\- Keep UI logic separate from navigation algorithms and database operations where practical.

\- Do not invent missing design specifications or building assets.

\- Ensure the floor plan preserves its intended aspect ratio unless an approved requirement specifies otherwise.

\- Verify layout behaviour on relevant screen sizes where possible.



When asked to add a screen, first identify its purpose, entry point, required components, expected behaviour, and affected files. For significant work, propose the plan and wait for approval.



**---**



**## 9. Verification and Testing**



Verify claims against the actual code and available test results.



Relevant checks may include:



\- Android build and resource compilation.

\- App startup and screen navigation.

\- SQLite schema creation and upgrades.

\- Foreign-key integrity.

\- Query correctness and transaction behaviour.

\- Graph construction and connectivity.

\- Dijkstra shortest-path test cases.

\- Map matching with controlled position estimates.

\- Route-history and heading-based transition validation.

\- Wall and walkability constraints.

\- Sensor API availability and actual event rates on the Redmi 13.

\- Integration with the later external PDR engine.

\- End-to-end navigation behaviour.



Do not claim to have tested the external PDR engine before its integration.



Clearly distinguish:

\- **\*\*Verified:\*\*** Tested and passed.

\- **\*\*Failed:\*\*** Tested and failed.

\- **\*\*Not tested:\*\*** Not verified.

\- **\*\*Blocked:\*\*** Unable to test, with the reason stated.



A successful build does not establish positioning accuracy or prove that a route matches the real building.



Never fabricate measurements, test results, or device verification.



**---**



**## 10. Git and Change Safety**



\- Inspect Git status before potentially disruptive changes.

\- Preserve existing uncommitted work.

\- Do not run destructive Git commands or rewrite history without approval.

\- Prefer small, reviewable changes.

\- Review the diff after implementation.

\- Recommend checkpoint commits after verified milestones.

\- Do not create commits unless authorized by the user or the established workflow.



**---**



**## 11. Required Task Report**



Finish each implementation task with:



**### Implemented**

What was actually changed.



**### Files changed**

Every created, modified, moved, or deleted file and its purpose.



**### Integration**

How the changes connect to the existing application, native Android APIs, SQLite, map matching, or routing where relevant.



**### Verification**

Checks performed and their actual results.



**### Limitations**

Unverified behaviour, known issues, missing assets, and unresolved decisions.



**### Next step**

The smallest useful next task, without automatically beginning it.



**---**



**## 12. Definition of Done**



A task is complete only when:



\- The approved requirements have been addressed.

\- Changes remain within the approved scope.

\- Relevant build checks and tests have been run where possible.

\- Verification results have been reported honestly.

\- Changed files and important implementation decisions have been explained.

\- Limitations and unverified behaviour have been documented.

\- No unrelated changes have been silently included.



Generated code alone is not evidence of completion.



**### Code formatting and readability**



\- Keep Java, XML, Gradle, and other source files consistently formatted and human-readable.

\- For XML, place each attribute on its own line when an element has several attributes.

\- Use consistent indentation and blank lines between logical sections.

\- Add concise XML comments for major layout sections where useful.

\- Do not compress entire XML elements or layouts onto single lines.

\- Before finishing a task, apply the appropriate formatter and inspect the diff for unnecessarily compressed code.

\- Preserve existing behavior when formatting code.



**---**



**## 13. Implementation Status Checklist**



Do not infer completion from this document. Verify the current repository and update these items only when evidence supports doing so.



\- [ ] Existing codebase inspected and documented.

\- [ ] Current app builds and launches.

\- [ ] Existing screens and navigation verified.

\- [ ] SQLite schema implemented and validated.

\- [ ] Foreign-key constraints, edge uniqueness/self-edge constraints, and relevant indexes verified.
- [ ] Database models and repositories match the approved nine-table schema.
- [ ] Connection authoring, segment removal, node deletion, orphan-node cleanup, and path splitting are transactionally verified.

\- [ ] Floor-plan asset and coordinate mapping validated.

\- [ ] Navigation graph defined and validated.

\- [ ] Dijkstra routing implemented and tested.

\- [ ] Route-history validation specified and tested.

\- [ ] Wall and walkability constraints implemented and tested.

\- [ ] PDR integration placeholders prepared.

\- [ ] External PDR repository selected and reviewed.

\- [ ] PDR engine integrated after explicit approval.

\- [ ] Sensor event behaviour tested on the target device.

\- [ ] Full navigation flow integrated and evaluated.

\- [ ] Backend decision documented as local-only or revised with approval, if applicable.



Do not mark the deferred PDR engine as implemented until the external implementation has actually been integrated and tested.
