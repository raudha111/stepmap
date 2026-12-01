# StepMap

### GPS-Free Indoor Navigation Using Pedestrian Dead Reckoning (PDR)

An offline Android indoor navigation application that uses smartphone sensors and predefined floor plans to estimate pedestrian movement and generate indoor navigation routes without GPS or dedicated positioning infrastructure.

**Project:** Final Year Project (FYP)  
**Institution:** Universiti Teknologi MARA (UiTM), Shah Alam

**Project Title:** GPS-Free Indoor Navigation Using PDR for FSKM Building

**Subtitle:** Development and Evaluation of an Indoor Navigation Application for Android Device Using Pedestrian Dead Reckoning (PDR) and Pre-Defined Floor Plan

---

## Screenshots

Application screenshots will be added here.

| Home Screen | Building Selection |
|---|---|
| ![Home Screen](screenshots/home.jpeg) | ![Building Selection](screenshots/building_selection.jpeg) |

| Floor Plan | Destination Search |
|---|---|
| ![Floor Plan](screenshots/floor_plan.jpeg) | ![Destination Search](screenshots/destination_search.jpeg) |

| Navigation Route | Live PDR Tracking |
|---|---|
| ![Navigation](screenshots/navigation.jpeg) | ![PDR Tracking](screenshots/pdr_tracking.jpeg) |

| Profile and Settings | Node and Path Authoring |
|---|---|
| ![Profile](screenshots/profile.jpeg) | ![Node Authoring](screenshots/node_authoring.jpeg) |
| ![Path Authoring](screenshots/path_authoring.jpeg) |

---

## Overview

StepMap is an Android application developed to explore GPS-free indoor navigation using Pedestrian Dead Reckoning (PDR) and predefined indoor floor plans.

GPS signals are often unreliable or unavailable inside buildings. StepMap addresses this limitation by using smartphone sensors to estimate pedestrian movement and orientation, allowing users to navigate indoor environments without relying on GPS or dedicated positioning infrastructure.

The application combines sensor-based positioning, graph-based pathfinding and locally stored navigation data to provide an indoor navigation experience.

The current navigation implementation focuses on **FSKM CS1 Building, Floor 2, at UiTM Shah Alam**.

## Features

### Navigation
- Building and floor selection.
- Indoor floor plan visualisation.
- Room and destination search.
- Shortest-path route generation.
- Navigation route visualisation.
- Live pedestrian tracking using PDR.
- Manual user-position selection.

### User Profile
- User profile creation and configuration.
- Personalised step-length configuration.
- Dark mode.
- Help and privacy policy information.

### Map Authoring
- Navigation node creation and management.
- Room node placement.
- Walking path definition and management.
- Administrative access for map authoring operations.

## Technical Implementation

### Technology Stack

| Category | Technology |
|---|---|
| Programming Language | Java |
| User Interface | XML |
| Database | SQLite |
| Development Environment | Android Studio |
| Version Control | Git and GitHub |
| Platform | Android |
| Minimum SDK | 24 |
| Target SDK | 36 |

### Pedestrian Dead Reckoning (PDR)

StepMap implements sensor-based positioning using smartphone motion and orientation sensors.

The implementation includes:

- **Accelerometer:** Used for movement and step detection.
- **Gyroscope:** Provides rotational sensor measurements.
- **Magnetometer:** Provides magnetic field measurements for orientation estimation.
- **Heading Estimation:** Uses sensor information, including rotation vector data, to estimate device heading.
- **Step-Length Estimation:** Estimates pedestrian movement using a configurable step-length model based on user height.
- **Position Estimation:** Updates the estimated user position using detected steps and heading information.

### Pathfinding and Navigation

StepMap uses **Dijkstra's shortest-path algorithm** to generate routes between predefined indoor navigation nodes.

The navigation system includes:

- Graph-based representation of indoor navigation paths.
- Node and edge connections.
- Shortest-path calculation.
- Map matching to associate estimated positions with predefined navigation nodes.
- Route visualisation on the indoor floor plan.

### Database Management

StepMap uses SQLite for local storage and management of indoor navigation data.

The database manages:

- Buildings and floors.
- Navigation nodes.
- Rooms and destinations.
- Navigation edges and connections.
- Walking paths.
- User-related profile information.

A repository-based data access structure is used to organise database operations within the application.

## System Architecture Overview

The overall system architecture of the application is illustrated below.

![StepMap System Architecture](screenshots/software_architecture.png)

The application consists of five main functional components:

1. **User Interface:** Handles building selection, floor plan display, destination search, navigation and profile settings.
2. **Sensor Processing:** Processes sensor information for step detection and heading estimation.
3. **PDR Positioning:** Estimates pedestrian movement and updates the user's position.
4. **Navigation Engine:** Handles map matching and shortest-path calculation using Dijkstra's algorithm.
5. **Database Management:** Stores and retrieves indoor map data, navigation information and user profile data.
## Installation and Setup

### Requirements

- Android Studio.
- Android SDK 24 or higher.
- Android device or emulator.
- Java and Android Gradle build environment configured through Android Studio.

### Clone the Repository

```bash
git clone https://github.com/raudha111/stepmap.git
```

### Run the Application

1. Open Android Studio.
2. Select **Open** and choose the cloned StepMap project directory.
3. Allow Gradle synchronisation to complete.
4. Connect an Android device or start an emulator.
5. Run the application.

For PDR testing, a physical Android device with the required sensors is recommended.

### Permissions

StepMap requires the following Android permission:

- **Physical Activity Recognition:** Required for activity-related functionality and step detection.

The application does not request location, internet or storage/media permissions.

## Demo APK

A demonstration APK will be made available through GitHub Releases.

[Download StepMap APK](https://github.com/raudha111/stepmap/releases/latest)

The demonstration build comes with preconfigured navigation data to allow users to explore the application's navigation functionality immediately after installation.

The APK includes:

- FSKM CS1 Building and Floor 2 map.
- Predefined rooms and destinations.
- Pre-populated navigation nodes.
- Predefined walking paths.

Users are required to create their own profile during initial setup. No sample user profile is provided.

## Testing

The application has undergone functional testing, including:

- Manual application testing on a Redmi 13.
- Step detection and heading behaviour testing.
- Destination search testing.
- Route generation testing.
- Android emulator testing.

## Scope and Limitations

The current implementation has the following scope and limitations:

- Navigation coverage is focused on FSKM CS1 Building, Floor 2.
- Other buildings are available in the database but are not fully configured for navigation.
- Multi-floor routing is not currently supported.
- Staircase and elevator navigation are not supported.
- PDR positioning may accumulate errors over time.
- Navigation depends on predefined indoor navigation nodes and walking paths.

The demonstration APK uses pre-populated navigation data, while the project also includes map-authoring functionality for managing navigation nodes and walking paths.

## Future Improvements

Potential areas for further development include:

- Expanding navigation coverage to additional buildings and floors.
- Improving positioning accuracy and reducing accumulated PDR errors.
- Conducting more comprehensive navigation and positioning evaluations.
- Extending indoor navigation capabilities.

## Author

Developed as a Final Year Project at Universiti Teknologi MARA (UiTM), Shah Alam.

**GitHub:** [raudha111](https://github.com/raudha111)\
**Name:** Raudha Tokumei
