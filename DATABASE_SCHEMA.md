# StepMap Database Schema

## 1. Overview

StepMap is an Android-based indoor navigation application that uses Pedestrian Dead Reckoning (PDR) and a predefined floor plan to provide GPS-free indoor navigation.

The application uses a local SQLite database to store building information, floor plans, pedestrian information, navigation nodes, walkable path segments, rooms, and completed navigation records.

### 1.1 Database objectives

The database must support:

- Building, floor, and map management.
- Storage of floor-plan image references and coordinate metadata.
- Storage of manually created and automatically generated navigation nodes.
- Storage of walkable path segments between nodes.
- Room and entrance-node mapping.
- Retrieval of navigation data for a selected floor.
- Storage of completed navigation records.
- Offline access without requiring a remote database.

### 1.2 Database environment

| Item | Description |
|---|---|
| Database | SQLite |
| Platform | Android |
| Programming language | Java |
| Minimum Android SDK | API 24 |
| Application architecture | Offline-first |
| Navigation algorithm | Dijkstra's algorithm |
| Coordinate system | Original floor-plan image pixels |

---

## 2. ID Conventions

All IDs are stored as `TEXT` values.

### 2.1 General ID format

Most table IDs use a three-digit numerical sequence.

| Entity | Example ID |
|---|---|
| Pedestrian | `ped001` |
| Administrator | `adm001` |
| Map | `map001` |
| Building | `build001` |
| Floor | `floor001` |
| Room | `room001` |
| Edge | `edge001` |
| Track | `track001` |

IDs are generated using application-managed counters.

The application must check that a generated ID does not already exist before inserting a record. Primary key constraints provide an additional safeguard against duplicate IDs.

### 2.2 Node ID format

Node IDs use separate prefixes to distinguish manually created nodes from automatically generated nodes.

| Node category | Format | Examples |
|---|---|---|
| Manual node | `NODE_###` | `NODE_001`, `NODE_002` |
| Generated node | `AUTO_###` | `AUTO_001`, `AUTO_002` |

**Important conventions:**

- Node IDs do not contain building or floor identifiers.
- `FK_FLOOR_ID` identifies the floor associated with a node.
- Manual and generated nodes use separate application-managed sequences.
- `IS_AUTO_GENERATED` independently identifies whether a node was generated automatically.

---

## 3. Table Definitions

The database consists of nine tables:

1. `TB_ADMIN`
2. `TB_MAP`
3. `TB_BUILDING`
4. `TB_FLOOR`
5. `TB_PEDESTRIAN`
6. `TB_NODE`
7. `TB_EDGE`
8. `TB_ROOM`
9. `TB_TRACK`

### 3.1 TB_ADMIN

Stores administrator account information.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| ADMIN_ID | TEXT | PK | Administrator identifier |
| ADMIN_USERNAME | TEXT | NOT NULL, UNIQUE | Administrator username |
| ADMIN_PASSWORD | TEXT | NOT NULL | Hashed administrator password |

**Notes:**

- Administrator passwords must never be stored as plaintext.
- Passwords are hashed using PBKDF2-HMAC-SHA-256.
- Each password must have its own randomly generated salt.
- Hash configuration and salt information must be stored alongside the derived hash.

### 3.2 TB_MAP

Stores map information and map-level access information.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| MAP_ID | TEXT | PK | Map identifier |
| MAP_NAME | TEXT | NOT NULL | Map name |
| MAP_CREATED_DATE | TEXT | NOT NULL | Map creation timestamp |
| MAP_PIN | TEXT | NULL | Hashed map PIN |
| FK_ADMIN_ID | TEXT | FK → TB_ADMIN.ADMIN_ID | Administrator responsible for the map |

**Notes:**

- `MAP_PIN` must store a hash, not the original PIN.
- `FK_ADMIN_ID` identifies the administrator responsible for the map.

### 3.3 TB_BUILDING

Stores building information.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| BUILD_ID | TEXT | PK | Building identifier |
| BUILD_NAME | TEXT | NOT NULL | Building name |
| BUILD_PIN | TEXT | NULL | Building access PIN hash |
| FK_MAP_ID | TEXT | FK → TB_MAP.MAP_ID | Associated map |

**Notes:**

- `BUILD_FLOORS` is intentionally excluded. The number of floors is derived by counting the associated `TB_FLOOR` records.
- `FK_ADMIN_ID` is intentionally excluded because administrator responsibility is represented at the map level and individually at the floor level.

### 3.4 TB_FLOOR

Stores floor information, floor-plan references, and coordinate-scale metadata.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| FLOOR_ID | TEXT | PK | Floor identifier |
| FLOOR_NUMBER | INTEGER | NOT NULL | Floor number |
| FLOOR_MAP_IMAGE | TEXT | NOT NULL | Floor-plan image asset reference |
| FLOOR_PIN | TEXT | NULL | Floor access PIN hash |
| FLOOR_MAP_WIDTH_PX | INTEGER | NOT NULL, CHECK > 0 | Original floor-plan image width |
| FLOOR_MAP_HEIGHT_PX | INTEGER | NOT NULL, CHECK > 0 | Original floor-plan image height |
| FLOOR_METRES_PER_PIXEL | REAL | NOT NULL, CHECK > 0 | Conversion scale from pixels to metres |
| FK_BUILD_ID | TEXT | FK → TB_BUILDING.BUILD_ID | Associated building |
| FK_ADMIN_ID | TEXT | FK → TB_ADMIN.ADMIN_ID | Administrator responsible for the floor |

**Notes:**

- Floor-plan dimensions refer to the original image dimensions, not resized display dimensions.
- `FLOOR_METRES_PER_PIXEL` converts pixel distances into physical distances.
- Scale metadata is stored in `TB_FLOOR`, avoiding a separate metadata table.
- The number of floors belonging to a building is derived from its floor records.
- `FK_ADMIN_ID` is retained because each floor can have its own administrator, independently of other floors in the same building.
- Different floors within the same building may be created or managed by different administrators.

**Current scale:**

The current implementation uses:

`0.054834 metres per original image pixel`

This value is accepted for the current development stage and may be updated after further floor-plan verification.

### 3.5 TB_PEDESTRIAN

Stores pedestrian profile information used by the application.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| PED_ID | TEXT | PK | Pedestrian identifier |
| PED_NAME | TEXT | NOT NULL | Pedestrian name |
| PED_AGE | INTEGER | NULL | Pedestrian age |
| PED_HEIGHT_CM | REAL | NULL | Pedestrian height in centimetres |
| PED_GENDER | TEXT | NOT NULL | Pedestrian gender |

**Notes:**

- `PED_AGE` and `PED_HEIGHT_CM` allow NULL values.
- If provided, age and height must satisfy reasonable validation ranges.
- The current onboarding interface may still require age and height from the user. Database nullability allows missing values to be represented when necessary.
- `PED_DEVICE_ID` is excluded because persistent device identification is not required by the current application scope.

### 3.6 TB_NODE

Stores navigation nodes representing positions on the floor plan.

Both manually created nodes and automatically generated intermediate nodes are stored in this table.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| NODE_ID | TEXT | PK | Node identifier |
| NODE_NAME | TEXT | NULL | Node name |
| NODE_TYPE | TEXT | NOT NULL | Node classification |
| NODE_X | REAL | NOT NULL | X-coordinate in original image pixels |
| NODE_Y | REAL | NOT NULL | Y-coordinate in original image pixels |
| IS_AUTO_GENERATED | INTEGER | NOT NULL, DEFAULT 0, CHECK IN (0,1) | Identifies generated nodes |
| FK_FLOOR_ID | TEXT | NOT NULL, FK → TB_FLOOR.FLOOR_ID | Associated floor |

**Node types currently used in the Java implementation:**

- `INTERSECTION`
- `ROOM`
- `ENTRANCE`

**Notes:**

1. Manual nodes are created and positioned by the administrator.
2. Automatically generated nodes are inserted between manually selected endpoint nodes.
3. Generated nodes are used by the routing algorithm and map-matching process.
4. Generated nodes are displayed as small grey dots and are not directly clickable by the user.
5. `IS_AUTO_GENERATED` distinguishes generated nodes from manually created nodes independently of `NODE_TYPE`.
6. Coordinates are stored relative to the original floor-plan image.
7. `NODE_NAME` is retained to match the Java `Node` model and support node identification.
8. `NODE_ID` uses `NODE_###` for manual nodes and `AUTO_###` for generated nodes.

**Generated node placement:**

Intermediate nodes are generated at approximately five-metre intervals along an authored connection.

The generation process uses the floor's metres-per-pixel scale to determine the corresponding pixel interval.

### 3.7 TB_EDGE

Stores individual walkable path segments connecting two adjacent nodes.

An edge represents one physical segment, not an entire manually authored connection.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| EDGE_ID | TEXT | PK | Edge identifier |
| CONNECTION_ID | TEXT | NOT NULL | Groups segments from one authored connection |
| EDGE_WEIGHT | REAL | NOT NULL, CHECK > 0 | Physical distance between connected nodes in metres |
| FK_EDGE_START | TEXT | NOT NULL, FK → TB_NODE.NODE_ID | Starting node |
| FK_EDGE_END | TEXT | NOT NULL, FK → TB_NODE.NODE_ID | Ending node |

**Notes:**

1. Each edge connects two adjacent nodes.
2. A manually authored connection may consist of multiple edge records.
3. All edge records belonging to the same manually authored connection share one `CONNECTION_ID`.
4. `CONNECTION_ID` is a grouping field, not a foreign key.
5. A separate connection table is not required under the current design.
6. Edges are bidirectional. Only one physical edge record is stored for each pair of connected nodes.
7. The application constructs both directions when building the in-memory navigation graph.

#### 3.7.1 Edge weight calculation

Edge weight represents the Euclidean distance between two adjacent nodes, converted into metres.

First, calculate the distance in original image pixels:

\[
d_{px}=\sqrt{(x_2-x_1)^2+(y_2-y_1)^2}
\]

Then convert the distance into metres:

\[
d_m=d_{px}\times S
\]

Where:

- \(d_{px}\) = distance in pixels
- \(d_m\) = distance in metres
- \(S\) = metres-per-pixel scale stored in `TB_FLOOR`

The resulting distance is stored in `EDGE_WEIGHT`.

**Example:**

If the distance between two nodes is 100 pixels and the scale is 0.054834 metres per pixel:

\[
100\times0.054834=5.4834\text{ metres}
\]

The edge weight is therefore 5.4834 metres.

The calculation must use original image coordinates, not resized screen coordinates.

#### 3.7.2 Edge integrity rules

The following rules must be enforced by both the application and database:

- An edge cannot connect a node to itself.
- Two nodes cannot have duplicate physical connections.
- A connection between A and B is identical to a connection between B and A.
- Both endpoint nodes must belong to the same floor.

The database must reject:

| Existing connection | Attempted insertion | Result |
|---|---|---|
| A → B | A → B | Reject |
| A → B | B → A | Reject |
| A → A | A → A | Reject |
| A → B | B → C | Allow |

A normal `UNIQUE(FK_EDGE_START, FK_EDGE_END)` constraint is insufficient because it does not prevent the reversed pair.

**Database implementation requirements:**

1. Use a SQLite `CHECK` constraint to reject self-connections:

   `CHECK (FK_EDGE_START <> FK_EDGE_END)`

2. Use a unique expression index based on the lower and higher endpoint IDs to prevent duplicate unordered pairs:

   ```sql
   CREATE UNIQUE INDEX idx_edge_unique_pair
   ON TB_EDGE (
       MIN(FK_EDGE_START, FK_EDGE_END),
       MAX(FK_EDGE_START, FK_EDGE_END)
   );
   ```

3. Application-level validation must also check both endpoint orders before insertion.
4. The application must validate that both endpoint nodes belong to the same floor. Database triggers may provide an additional safeguard.

### 3.8 TB_ROOM

Stores room information and its associated entrance node.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| ROOM_ID | TEXT | PK | Room identifier |
| ROOM_NAME | TEXT | NOT NULL | Room name |
| ROOM_NUMBER | TEXT | NOT NULL | Room number |
| ROOM_PIN | TEXT | NULL | Room access PIN hash |
| FK_FLOOR_ID | TEXT | NOT NULL, FK → TB_FLOOR.FLOOR_ID | Associated floor |

**Notes:**

Room locations are represented through navigation nodes.
A room does not directly reference an entrance node.
The administrator is responsible for creating the appropriate node and connecting it to the walkable navigation graph.
Rooms without a connected navigation path are not reachable through the navigation system.

### 3.9 TB_TRACK

Stores completed navigation records.

A tracking record is created only after the user successfully reaches the selected destination.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| TRACK_ID | TEXT | PK | Tracking record identifier |
| TRACK_START_TIMESTAMP | TEXT | NOT NULL | Navigation start timestamp |
| TRACK_END_TIMESTAMP | TEXT | NOT NULL | Arrival detection timestamp |
| TRACK_TIMESTAMP | TEXT | NOT NULL | Record persistence timestamp |
| FK_PED_ID | TEXT | NOT NULL, FK → TB_PEDESTRIAN.PED_ID | Pedestrian |
| FK_TRACK_ROOM_ID | TEXT | NOT NULL, FK → TB_ROOM.ROOM_ID | Destination room |
| FK_CURR_FLOOR_ID | TEXT | NOT NULL, FK → TB_FLOOR.FLOOR_ID | Navigation floor |
| FK_START_NODE_ID | TEXT | NOT NULL, FK → TB_NODE.NODE_ID | Initial valid snapped node |

**Notes:**

1. `FK_START_NODE_ID` identifies the first valid node selected by map matching when navigation begins.
2. It represents the initial snapped navigation node, not necessarily the first node visited after movement begins.
3. The starting node must belong to the selected navigation floor.
4. The destination room must belong to the same floor under the current single-floor navigation scope.
5. `TRACK_START_TIMESTAMP` records when navigation begins.
6. `TRACK_END_TIMESTAMP` records when the application detects successful arrival.
7. `TRACK_TIMESTAMP` records when the completed navigation record is saved.
8. Timestamps must use a consistent UTC representation.
9. Only successfully completed navigation sessions are stored.

**Live position handling:**

The user's current X and Y coordinates are maintained in application memory during navigation.

`CURR_X` and `CURR_Y` are intentionally excluded from `TB_TRACK`.

The application does not persist every PDR movement or intermediate position update.

**Tracking scope:**

- One record per successfully completed navigation session.
- No continuous trajectory or per-step coordinate history.
- Failed, cancelled, or incomplete navigation sessions are not saved as completed records.

---

## 4. Relationships and Cardinality

| Relationship | Cardinality | Description |
|---|---|---|
| TB_ADMIN → TB_MAP | 1:M | One administrator may manage multiple maps |
| TB_ADMIN → TB_FLOOR | 1:M | One administrator may manage multiple floors |
| TB_MAP → TB_BUILDING | 1:M | One map may contain multiple buildings |
| TB_BUILDING → TB_FLOOR | 1:M | One building may contain multiple floors |
| TB_FLOOR → TB_NODE | 1:M | One floor contains multiple nodes |
| TB_FLOOR → TB_ROOM | 1:M | One floor contains multiple rooms |
| TB_NODE → TB_EDGE | 1:M | A node may participate in multiple edges |
| TB_ROOM → TB_TRACK | 1:M | A room may be the destination of multiple navigation records |
| TB_PEDESTRIAN → TB_TRACK | 1:M | One pedestrian may have multiple completed navigation records |
| TB_NODE → TB_ROOM | 1:M | A node may serve as the entrance for multiple rooms |
| TB_NODE → TB_TRACK | 1:M | A node may be the starting node for multiple tracking records |

### 4.1 Important relationship constraints

Some relationships require validation beyond ordinary foreign keys:

- Both nodes in an edge must belong to the same floor.
- A room's entrance node must belong to the same floor as the room.
- A tracking record's starting node, destination room, and selected floor must be consistent.
- A node's floor identifier must agree with its associated floor record.

These conditions must be validated by the application or enforced through additional database constraints where appropriate.

---

## 5. Navigation Data and Routing

### 5.1 Retrieving navigation data

When the user selects a floor, the application retrieves:

- All nodes belonging to the selected floor.
- All edges connecting nodes on that floor.
- All rooms belonging to that floor.

Only data associated with the selected floor should be loaded into the active navigation context.

### 5.2 Building the in-memory graph

The application constructs an in-memory graph using the retrieved nodes and edges.

Each stored edge represents a bidirectional connection.

For every edge record:

- Add an adjacency entry from the start node to the end node.
- Add an adjacency entry from the end node to the start node.

This allows Dijkstra's algorithm to navigate in either direction without storing duplicate edge records.

### 5.3 Dijkstra's algorithm

Dijkstra's algorithm operates on the in-memory graph.

The database is not queried repeatedly to trace individual navigation steps.

The algorithm uses:

- Nodes as graph vertices.
- Edges as graph connections.
- `EDGE_WEIGHT` as the distance cost.

The shortest path is calculated between the initial snapped node and the destination room's entrance node.

---

## 6. Connection Authoring and Deletion

### 6.1 Creating a connection

The administrator creates a walkable connection by selecting two manual endpoint nodes.

The application then:

1. Validates the selected endpoint nodes.
2. Rejects selecting the same node as both endpoints.
3. Calculates the distance between the endpoints.
4. Generates intermediate nodes at the specified intervals.
5. Creates an ordered node sequence containing the start node, generated nodes, and end node.
6. Creates one edge record for every pair of adjacent nodes.
7. Assigns the same `CONNECTION_ID` to all edge records created by this authoring operation.

### 6.2 Saving a connection

Nodes must be inserted before edge records because edge records reference node IDs.

For one authored connection, generated node insertion and edge insertion must occur inside one database transaction.

**Transaction sequence:**

1. Begin transaction.
2. Insert generated intermediate nodes.
3. Insert all edge segments belonging to the connection.
4. Commit transaction if every insertion succeeds.
5. Roll back the transaction if any insertion fails.

The manually created endpoint nodes already exist before this operation.

### 6.3 Deleting a connection

Deleting a manually authored connection must remove the entire logical connection, not just one edge segment.

Deletion procedure:

1. Identify the selected `CONNECTION_ID`.
2. Delete every row in `TB_EDGE` with that `CONNECTION_ID`.
3. Identify generated nodes that are no longer referenced by any remaining edge.
4. Delete only those unreferenced generated nodes.
5. Retain generated nodes still referenced by other connections.

Deletion should be performed transactionally to prevent partial cleanup.

**Important:** Manual nodes must not be deleted as part of generated-node cleanup.

---

## 7. Database Integrity and Implementation Rules

### 7.1 Foreign key enforcement

SQLite foreign-key enforcement must be enabled when opening the database connection.

All foreign-key references must point to valid records.

### 7.2 Node integrity

- Node IDs must be unique.
- Manual nodes use the `NODE_###` format.
- Generated nodes use the `AUTO_###` format.
- Node coordinates must use the original image coordinate system.
- `IS_AUTO_GENERATED` must only contain 0 or 1.
- Node type values must follow the supported classifications.
- Nodes must reference an existing floor.

### 7.3 Edge integrity

- Edge IDs must be unique.
- Every edge must reference two existing nodes.
- An edge cannot connect a node to itself.
- An unordered pair of nodes can only have one edge record.
- Both endpoint nodes must belong to the same floor.
- Edge weight must be positive.
- All segments of one authored connection share a `CONNECTION_ID`.

### 7.4 Room integrity

- Every room must reference an existing entrance node.
- The entrance node must belong to the same floor as the room.
- The application must validate the entrance assignment before saving a room.

### 7.5 Indexing

Indexes should be considered for frequently queried foreign-key fields.

Recommended indexes include:

- `TB_FLOOR.FK_BUILD_ID`
- `TB_FLOOR.FK_ADMIN_ID`
- `TB_NODE.FK_FLOOR_ID`
- `TB_EDGE.FK_EDGE_START`
- `TB_EDGE.FK_EDGE_END`
- `TB_EDGE.CONNECTION_ID`
- `TB_ROOM.FK_FLOOR_ID`
- `TB_ROOM.ROOM_ENTRANCE`
- `TB_TRACK.FK_PED_ID`
- `TB_TRACK.FK_CURR_FLOOR_ID`

The unique unordered-pair index on `TB_EDGE` also provides duplicate-connection protection.

### 7.6 Suggested insertion order

When creating database records, follow the dependency order:

1. `TB_ADMIN`
2. `TB_MAP`
3. `TB_BUILDING`
4. `TB_FLOOR`
5. `TB_PEDESTRIAN`
6. `TB_NODE`
7. `TB_ROOM`
8. `TB_EDGE`
9. `TB_TRACK`

This order ensures referenced records exist before dependent records are inserted.

---

## 8. Security and Data Handling

### 8.1 Password and PIN hashing

All administrator passwords and access PINs must be hashed before storage.

The selected algorithm is:

**PBKDF2-HMAC-SHA-256**

The same hashing policy applies to:

- `ADMIN_PASSWORD`
- `MAP_PIN`
- `BUILD_PIN`
- `FLOOR_PIN`
- `ROOM_PIN`

**Hashing configuration:**

| Parameter | Configuration |
|---|---|
| Algorithm | PBKDF2-HMAC-SHA-256 |
| Iterations | 600,000 |
| Salt length | 16 bytes (minimum) |
| Derived key length | 256 bits |
| Salt generation | Cryptographically secure random generator |
| Salt usage | Unique salt for every credential |

**Storage format:**

The existing credential columns use `TEXT` and store an encoded representation containing the algorithm identifier, iteration count, salt, and derived hash.

Example structure:

```text
pbkdf2-sha256$600000$<salt_base64>$<derived_key_base64>
```

The placeholders above represent encoded binary values, not literal stored values.

**Implementation requirements:**

1. Generate a new random salt for every credential.
2. Derive the hash using the selected algorithm and configuration.
3. Store the algorithm identifier, iteration count, salt, and derived hash.
4. Never store the original password or PIN.
5. When verifying a credential, derive a new hash using the stored salt and configuration.
6. Compare derived hashes using a constant-time comparison method.
7. Apply attempt limits or delays to PIN verification.

**Android compatibility:**

The application has a minimum SDK of API 24. The implementation must use a cryptographic provider or library that supports PBKDF2-HMAC-SHA-256 on API 24.

The implementation must not assume that the Android platform's default provider supports the required algorithm on every supported Android version.

A compatible Bouncy Castle implementation can be used for this purpose.

### 8.2 Other data-handling rules

- Pedestrian data should be limited to information required by the application.
- Persistent device identifiers are excluded from the current schema.
- Database operations involving multiple related insertions or deletions should use transactions.
- Foreign-key enforcement must be enabled.
- User profile information and navigation records should remain within the application's local database unless a future requirement explicitly introduces remote storage.

---

## 9. Confirmed Design Decisions

The following decisions are considered agreed and should not be changed without a reason:

### Database structure

- SQLite is the local database.
- The database contains nine tables.
- `TB_FLOOR` stores floor-plan dimensions and scale metadata.
- Floor count is derived from `TB_FLOOR` records.
- `TB_BUILDING` does not contain `FK_ADMIN_ID`.
- `TB_FLOOR` retains `FK_ADMIN_ID` because individual floors may have different administrators.
- `TB_PEDESTRIAN` does not contain `PED_DEVICE_ID`.
- `PED_AGE` and `PED_HEIGHT_CM` allow NULL values.

### ID conventions

- General IDs use three-digit sequences.
- General IDs are generated using application-managed counters.
- Manual node IDs use `NODE_###`.
- Generated node IDs use `AUTO_###`.
- Node IDs do not contain building or floor identifiers.
- `FK_FLOOR_ID` identifies the floor associated with a node.

### Floor-plan and node data

- `TB_NODE` contains `NODE_NAME`.
- Manual and generated nodes are distinguished using `IS_AUTO_GENERATED`.
- Generated intermediate nodes are actual database records.
- Node coordinates use original floor-plan image pixels.
- The current scale is 0.054834 metres per original image pixel, subject to future updates.

### Edge and connection handling

- `TB_EDGE` stores one record per adjacent node pair.
- `EDGE_WEIGHT` uses Euclidean distance converted from original image pixels to metres.
- `CONNECTION_ID` groups edge segments belonging to one manually authored connection. It is not a foreign key.
- Deleting a connection deletes all its edge segments.
- Unreferenced generated nodes are removed after connection deletion.
- Generated nodes still referenced by other connections must be retained.
- Manual nodes must not be deleted during generated-node cleanup.
- Edges are bidirectional, but only one physical edge record is stored.
- Duplicate physical connections are rejected regardless of endpoint order.
- Self-connections are rejected.
- Both application validation and database constraints protect edge integrity.
- Nodes are inserted before their dependent edge records.
- Generated nodes and edge segments for one authored connection are saved in one transaction.

### Room handling

- Every room must have an assigned entrance node.
- `ROOM_ENTRANCE` is NOT NULL.
- A room's entrance node must belong to the same floor as the room.

### Navigation and tracking

- Routing data is retrieved for the selected floor and processed in an in-memory graph.
- Dijkstra's algorithm uses `EDGE_WEIGHT` as its distance cost.
- Live PDR coordinates remain in application memory.
- `TB_TRACK` stores only successfully completed navigation records.
- `FK_START_NODE_ID` references the initial valid node selected by map matching.
- No continuous PDR trajectory is stored.
- Tracking records use consistent UTC timestamps.

### Security

- Administrator passwords are stored as secure hashes.
- Map, building, floor, and room PINs are retained.
- All four PIN fields store hashes, never plaintext.
- PBKDF2-HMAC-SHA-256 is the selected password and PIN hashing algorithm.
- The hashing implementation must support Android API 24.
- Each credential uses its own randomly generated salt.

---

**End of DATABASE_SCHEMA.md**