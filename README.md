# TowerMap BW

Native Android app for mapping communication and broadcast towers in Baden-Wuerttemberg, with support for other user-defined map objects. The project uses Kotlin, Jetpack Compose, Material 3, Room and MapLibre.

## Features

- MapLibre map styles: OpenFreeMap street and dark maps, Esri satellite imagery, Esri hybrid reference overlay and OpenTopoMap terrain.
- Map marker clustering, height-based marker colors or selectable emoji markers, map search, compass, GPS camera centering and two-point distance measurement.
- OSM Overpass synchronization for mapped communication, mobile-phone, radio and television tower features inside the Baden-Wuerttemberg administrative area. Features tagged as power infrastructure are excluded. Objects with no mapped height remain height-unknown; no heights are inferred.
- Room persistence for own towers, metadata, saved photo URIs, custom categories/colors/emoji markers/notes, favorites, visited/interesting status, soft deletion and change history.
- Tower details, OSM source links, navigation intents, sharing, name/location duplicate warnings, statistics and height comparison.
- User-created objects such as viewpoints, landmarks, bridges, bunkers and industrial sites, plus a free-form object type; existing Room databases migrate without deleting saved entries.
- Custom TowerMap BW launcher icon and in-app brand mark.
- CSV, GeoJSON, KML import/export and JSON backup export/import through Android's document picker.
- Dark and light appearance.

JSON backups contain tower metadata, status, soft-delete markers and stored photo URI strings. They do not embed image bytes or the separate change-history table; photo URI grants can also be device-specific.

## Data and attribution

OSM tower information comes from OpenStreetMap via the public Overpass API and is stored with its OSM element URL. Completeness depends on community mapping and Overpass availability; missing fields are left blank. The app does not seed example towers or fabricate data. Please retain OpenStreetMap attribution when redistributing data.

Basemap providers have separate terms and attribution: OpenFreeMap/OpenStreetMap, Esri World Imagery/reference tiles, and OpenTopoMap. The app needs an internet connection to fetch OSM updates and uncached map tiles.

## EMF and offline limitations

No verified, machine-readable public EMF measurement feed has been configured. The EMF action explains this and intentionally shows no measurements or calculated values. Do not treat tower locations as EMF measurements. A production EMF connector needs an identified public dataset, documented terms, timestamps, units, measurement/calculation provenance and a maintained endpoint.

Tower records and user metadata are persisted locally and remain available offline. Basemap tiles are not packaged or downloaded as offline regions; offline map coverage is limited to tiles already cached by MapLibre. A complete offline tile-pack manager and a verified EMF provider are not included.

## Updates and saved data

The app keeps the same application ID and Room database filename between releases. Version 1.2.0 increases the Android version code and migrates schemas 1 to 3, adding object type and emoji marker columns with defaults; existing places, notes, favorites, photo references and change history are retained. The app does not enable destructive database migration fallback. The migration test seeds a schema-1 database and checks that its saved place and history survive. Export a JSON backup before reinstalling, changing signing keys or moving to another device.

## Build in Android Studio

Requirements: Android Studio, JDK 17, Android SDK Platform 35, and internet access for the first dependency and map-data downloads. The Android Gradle Plugin is 8.7.3 and expects Gradle 8.9.

1. Open this folder in Android Studio and sync the Gradle project. The included wrapper downloads Gradle 8.9 automatically.
2. Run the `app` configuration on an Android 8.0+ device or emulator. Allow location access to use GPS centering.

The installable, debug-signed APK is included at `TowerMapBW-debug.apk`. To rebuild it:

```powershell
.\gradlew.bat assembleDebug
```

Gradle writes the APK to `app/build/outputs/apk/debug/app-debug.apk`. With a connected device and USB debugging enabled, install with `adb install -r TowerMapBW-debug.apk`.

## Release APK

In Android Studio, select **Build > Generate Signed Bundle / APK > APK**, create or select a signing keystore, select the `release` variant, and finish the wizard. Store the keystore and passwords securely; never commit them. Android Studio places the signed APK under `app/release/` (or reports the exact output path). For an unsigned command-line release build, run:

```powershell
.\gradlew.bat assembleRelease
```

The unsigned APK is normally `app/build/outputs/apk/release/app-release-unsigned.apk`; it is not installable until signed.

## Project layout

- `app/src/main/java/de/towermapbw/data`: Room entities, DAO, repository and OSM source client.
- `app/src/main/java/de/towermapbw/map`: MapLibre map view and map-style definitions.
- `app/src/main/java/de/towermapbw/ui`: Material 3 theme and height-color scale.
- `app/src/main/java/de/towermapbw/MainActivity.kt`: Compose navigation, screens, workflows and document import/export.