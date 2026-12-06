# Sidequest map

Native Android app for mapping communication and broadcast towers in Baden-Wuerttemberg, with support for other user-defined map objects. The project uses Kotlin, Jetpack Compose, Material 3, Room and MapLibre.

## Features

- MapLibre map styles: OpenFreeMap street and dark maps, Esri satellite imagery, Esri hybrid reference overlay and OpenTopoMap terrain, selected from a visual style picker with a preview for each option.
- Map marker clustering, height-based marker colors or selectable emoji markers, map search and simultaneous filtering by multiple object types, compass, GPS camera centering and two-point distance measurement.
- OSM Overpass synchronization for mapped communication, mobile-phone, radio and television tower features inside the Baden-Wuerttemberg administrative area. Features tagged as power infrastructure are excluded. Objects with no mapped height remain height-unknown; no heights are inferred.
- Automatic mountain-peak loading is currently disabled. Previously saved peak entries are retained in storage and backups, but hidden from the map, lists (including trash), statistics and object-type selection.
- Room persistence for own towers, metadata, saved photo URIs, custom categories/colors/emoji markers/notes, favorites, visited/interesting status, soft deletion and change history.
- A bundled shared starter map is installed on first launch for signed-in and guest users; its objects are marked “Vorinstallierte Karte” and counted separately from user-created and OpenStreetMap entries. It contains active, visible map objects and their needed object types, but no account/profile information, private notes or photos.
- Object-type management from the logo menu or directly while adding/editing an object: configure which standard details appear per type, toggle height, and add, rename or remove custom fields. Long-press an object type to permanently delete it and all its objects. Custom fields are shown while editing and in object details. Height filters are shown only for height-enabled types.
- Tower details, OSM source links, navigation intents, sharing, name/location duplicate warnings, statistics and height comparison.
- User-created objects such as viewpoints, landmarks, bridges, bunkers and industrial sites, plus managed custom object types such as Lost Place; existing Room databases migrate without deleting saved entries.
- Custom Sidequest map launcher icon and in-app brand mark.
- CSV, GeoJSON, KML import/export and JSON backup export/import through Android's document picker.
- `karte.json` export/share transfers active map objects, object types, map display/filter settings and embedded copies of local object photos; it excludes account/profile data and device-specific photo URIs. Import the received file from Settings > Files > Import.
- Dark and light appearance.
- Settings screen for map-data refresh, EMF information, trash and file import/export actions previously in the overflow menu; account registration/login with email verification, gallery profile-picture cropping, username editing and password changes.

CSV, GeoJSON and KML exports contain tower metadata and photo URI strings. The full JSON backup and shared `karte.json` embed local object-photo bytes as well as tower metadata and status; they do not include the separate change-history table. Remote photo URLs remain references.

## Data and attribution

OSM tower information comes from OpenStreetMap via the public Overpass API and is stored with its OSM element URL. Completeness depends on community mapping and Overpass availability; missing fields are left blank. The app bundles a small set of user-provided map objects for new installations and does not fabricate data. Please retain OpenStreetMap attribution when redistributing data.

Basemap providers have separate terms and attribution: OpenFreeMap/OpenStreetMap, Esri World Imagery/reference tiles, and OpenTopoMap. The app needs an internet connection to fetch OSM updates and uncached map tiles.

## EMF and offline limitations

No verified, machine-readable public EMF measurement feed has been configured. The EMF action explains this and intentionally shows no measurements or calculated values. Do not treat tower locations as EMF measurements. A production EMF connector needs an identified public dataset, documented terms, timestamps, units, measurement/calculation provenance and a maintained endpoint.

Tower records and user metadata are persisted locally and remain available offline. Basemap tiles are not packaged or downloaded as offline regions; offline map coverage is limited to tiles already cached by MapLibre. A complete offline tile-pack manager and a verified EMF provider are not included.

## Local account server (in development)

The `server` Gradle module provides a LAN-only HTTPS account API with email verification, password reset, authenticated username/password changes, BCrypt password hashes, expiring sessions and per-account versioned JSON storage. The Android app has the server address and certificate pin preconfigured in `AccountConfig`; account forms do not ask for connection settings. Only account details and the email confirmation code are entered. Session tokens are encrypted with Android Keystore.

Run `server\start-server.ps1` in PowerShell to create the local TLS certificate and start the server. Configure SMTP in the generated `server.properties` first. The server prints its private-network URL and certificate fingerprint; these must match `AccountConfig` in the app. The current preset is `https://192.168.178.24:9443`. If the server is already running, the script detects the existing instance and avoids a second start. Keep the port private to the home network and do not forward it through the router. If the router changes the laptop's IP address or the TLS certificate is regenerated, update `AccountConfig` and rebuild the app.

Registration requires non-empty `smtp.host` and `smtp.from` values and a valid `smtp.port`. If SMTP is missing or mail delivery fails, the server returns a service-unavailable error; an account is not left behind when sending its verification email fails. If a request times out after creating an unverified account, retry registration with the same username and email to request a fresh code. The password on the existing account is not changed; after verifying the email, use password reset if needed.

While signed in, the app automatically uploads a snapshot after map objects, object types, profile data or app settings change, and resumes syncing when network access returns. It includes Room objects (including trash, notes, custom fields, object-type definitions and photo references), map style, dark mode, map search/filters and the profile-image URI. Local profile and object photos are downscaled and embedded as WebP image data; remote photo URLs remain references. The profile picture is included as actual image bytes in the account backup, not only as a device-local URI. The server writes `users\<internal-account-id>\account.json` and `users\<internal-account-id>\backup.json` below its data directory. Each account gets a separate folder based on its internal numeric ID. The account file contains username/email; the backup contains the JSON map backup, settings and included image data.

Passwords are never written to these files: authentication credentials remain in `sidequest-users.sqlite3` as BCrypt hashes. Local Room data is still shared on the device rather than isolated per account; automatic backup uploads the device's current map to the signed-in account. The separate change-history table is not included, and local image bytes are limited to 20 MiB per snapshot; inaccessible photo permissions or oversized backups are reported instead of silently omitted. Stored photo URI strings can still be device-specific. There is not yet a server-backup restore action.

## Updates and saved data

App version 1.9.1 keeps the same application ID and Room database filename for updates. Room schemas migrate additively through version 6, including custom object information, configurable object-type details and object-type deletion markers; existing places, notes, favorites, photo references and change history are retained. The app does not enable destructive database migration fallback. The migration test seeds a schema-1 database and checks that its saved place and history survive. JSON backups include custom object fields and configured object types. Export a backup before reinstalling, changing signing keys or moving to another device.

## Build in Android Studio

Requirements: Android Studio, JDK 17, Android SDK Platform 35, and internet access for the first dependency and map-data downloads. The Android Gradle Plugin is 8.7.3 and expects Gradle 8.9.

1. Open this folder in Android Studio and sync the Gradle project. The included wrapper downloads Gradle 8.9 automatically.
2. Run the `app` configuration on an Android 8.0+ device or emulator. Allow location access to use GPS centering.

The installable, debug-signed APK is included at `SidequestMap-debug.apk`. To rebuild it:

```powershell
.\gradlew.bat assembleDebug
```

Gradle writes the APK to `app/build/outputs/apk/debug/app-debug.apk`. With a connected device and USB debugging enabled, install with `adb install -r SidequestMap-debug.apk`.

## GitHub Actions builds

Every push and pull request runs the unit tests and builds the debug APK. The APK is available as a downloadable `SidequestMap-debug` artifact on the workflow run for 30 days. Publishing a GitHub Release also attaches `SidequestMap-debug.apk` to that release. This APK is signed with Android's debug key; it is installable but is not a production APK signed with a private release key.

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
Test