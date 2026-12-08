# Sidequest map: Entwickler- und KI-Übergabe

Dieses Dokument beschreibt den aktuellen Projektstand und die Regeln für sichere Weiterarbeit. Vor Änderungen zuerst die betroffenen Dateien und `README.md` lesen; diese Übersicht ist eine Orientierung, kein Ersatz für den Quellcode.

## Projektüberblick

Sidequest map ist eine native Android-App in Kotlin mit Jetpack Compose, Material 3, Room und MapLibre. Die App zeigt Kommunikations-/Rundfunktürme aus OpenStreetMap und erlaubt eigene Kartenobjekte, etwa Aussichtspunkte, Brücken, Denkmäler, Bunker oder frei benannte Typen. Es gibt keine Beispieldaten.

Zentrale Datenflusskette:

```text
MainActivity / Compose UI
  -> TowerRepository
     -> TowerDao / TowerDatabase (Room, lokal dauerhaft)
     -> OsmTowerSource (Overpass, nur bei Netzverbindung)
  -> TowerMapView (MapLibre-Ansicht und GeoJSON-Layer)
```

## Dateien und Ordner

### Projektwurzel

- `settings.gradle.kts`: Modulregistrierung (`:app`) und Plugin-/Dependency-Repositories.
- `build.gradle.kts`: Versionen der Root-Plugins: Android Gradle Plugin, Kotlin, Compose Compiler Plugin und KSP.
- `gradle.properties`: Gradle-JVM-Speicher, AndroidX und Kotlin-Formatkonvention.
- `gradlew`, `gradlew.bat`: projektlokale Gradle-Wrapper-Startdateien. Bevorzugt diese statt eines global installierten Gradle verwenden.
- `gradle/wrapper/gradle-wrapper.jar`: Wrapper-Laufzeit.
- `gradle/wrapper/gradle-wrapper.properties`: pinnt Gradle 8.9; nicht unabhängig vom Android-Gradle-Plugin aktualisieren.
- `server/`: Kotlin/JVM-Account-Backend. Die Android-App verwendet den gehosteten Dienst unter `https://server-1-d1ab.onrender.com`; das separate Deployment-Repository und dessen Laufzeitgeheimnisse liegen außerhalb dieses Repositories im Desktop-Ordner `server von sidequest map`.
- `local.properties`: lokaler Android-SDK-Pfad. Maschinenabhängig und von Git ignoriert; niemals einen fremden absoluten SDK-Pfad in gemeinsame Doku oder Quellcode übernehmen.
- `.gitignore`: schließt lokale SDK-Angaben, IDE-Dateien, Keystores und Build-Outputs aus.
- `.vscode/tasks.json`: portable VS-Code-Aufgabe für Android-Testkompilierung, Unit-Tests und Debug-APK-Build. Vor Bearbeitung den aktuellen Inhalt lesen.
- `README.md`: Nutzer-/Android-Studio-Anleitung, Datenquellen, Attribution, Einschränkungen und Release-Build.
- `AGENTS.md`: diese KI-/Entwicklerübergabe.
- `SidequestMap-debug.apk`: installierbares, debug-signiertes Lieferartefakt. Nach einem neuen Build manuell aus `app/build/outputs/apk/debug/app-debug.apk` aktualisieren.
- `.gradle/`, `.kotlin/`: lokale Build-/Compiler-Caches, generiert und nicht manuell bearbeiten.

### Android-App

- `app/build.gradle.kts`: Android-Konfiguration, `applicationId = de.towermapbw`, `versionCode`/`versionName`, SDK-Versionen, Abhängigkeiten, Room-KSP-Konfiguration und Test-Runner. Für jedes veröffentlichte Android-Update `versionCode` erhöhen. Der Datenbankname und die App-ID müssen für Updates stabil bleiben.
- `app/src/main/AndroidManifest.xml`: Start-Activity, Internet- und Standortberechtigungen, App-Name und Launcher-Icon.
- `app/src/main/java/de/towermapbw/MainActivity.kt`: App-Einstieg und derzeitige Compose-Hauptoberfläche. Enthält Navigation/Drawer, Einstellungen, Konto-/Profilnavigation, Screen-State, Suche/Filter, Import-/Export-Launcher, Dialoge, Standort-/Distanz-Aktionen, Statistiken und `TowerFileTransfer` für CSV/GeoJSON/KML/JSON. Änderungen an Importfeldern müssen in Parser **und** Serializer erfolgen.
- `app/src/main/java/de/towermapbw/AccountClient.kt` und `AccountScreens.kt`: Anmeldung/Registrierung über den gehosteten HTTPS-Dienst mit System-Zertifikatsprüfung, lokal verschlüsseltes Sitzungstoken und lokal ausgewähltes Profilbild. `AdminDashboardScreen.kt` zeigt im nativen Admin-Menü Serverstatus, Benutzerzahlen und gemeldete App-Fehler. Die Sitzung enthält die serverseitig gelieferte Admin-Rolle; Heartbeats und Fehlerberichte werden authentifiziert gesendet. Die gemeinsame Karte wird öffentlich gelesen und Admin-Änderungen werden versionsgeschützt veröffentlicht. Benutzeränderungen werden als persönliche lokale/offline Kopie gespeichert.
- `app/src/main/java/de/towermapbw/OfflineMapDownloadDialog.kt`: MapLibre-Auswahl mit festem Rechteck, verschiebbarer/zoombarer Karte, Tile-Download und lokal gespeicherten abgeschlossenen Bereichen. Der Bearbeitungszugriff regulärer Nutzer hängt von diesen Bereichen ab.
- `app/src/main/java/de/towermapbw/data/Tower.kt`: Room-Entity `Tower`, `ObjectTypeDefinition`, Änderungsverlauf-Entity `TowerChange`, auswählbare `MARKER_EMOJIS` und stabile Emoji-Image-ID-Funktion. Neue persistierte Felder brauchen eine Room-Migration und müssen in passenden Dateiübertragungen berücksichtigt werden.
- `app/src/main/java/de/towermapbw/data/TowerDatabase.kt`: DAO-Abfragen, Tabellen und Migrationen. Aktuelle DB-Version ist 8. `MIGRATION_1_2` fügt `objectType` hinzu; `MIGRATION_2_3` fügt `markerEmoji` hinzu; `MIGRATION_3_4` ergänzt `customInfo` und die Tabelle für Objektart-Definitionen; `MIGRATION_4_5` ergänzt konfigurierbare Detailfelder; `MIGRATION_5_6` ergänzt den Löschstatus für Objektarten; `MIGRATION_6_7` ergänzt den Karten-Scope; `MIGRATION_7_8` vergibt stabile Kartenobjekt-IDs. **Keine destructive migration und kein `fallbackToDestructiveMigration` hinzufügen:** das würde gespeicherte Orte löschen.
- `app/src/main/java/de/towermapbw/data/TowerRepository.kt`: zentrale Persistenz- und Änderungsverlaufslogik, Soft-Delete/Wiederherstellung, Duplikatnähe sowie OSM-Synchronisierung. OSM-Refresh soll lokale Favoriten, Besuchsstatus, Notizen, Emoji/Farbe und Soft-Delete erhalten; bestehende Datensätze anhand der OSM-ID aktualisieren statt duplizieren.
- `app/src/main/java/de/towermapbw/data/OsmTowerSource.kt`: Overpass-Abfrage für Kommunikationstürme im administrativen Gebiet Baden-Württemberg, Parsing von Tags/Koordinaten/Höhe und OSM-Quelllink. Strominfrastruktur wird ausgeschlossen; fehlende Werte bleiben unbekannt. Gipfelabfragen sind vorübergehend entfernt. Keine Daten erfinden.
- `app/src/main/java/de/towermapbw/map/MapStyle.kt`: Straßen-/Dunkelstile über OpenFreeMap sowie Satellit, Hybrid und Gelände als Raster-Styles. Quellen/Attribution und URL-Templates hier pflegen.
- `app/src/main/java/de/towermapbw/map/TowerMapView.kt`: MapLibre `MapView` in Compose, Lifecycle-Weitergabe, GeoJSON-Quelle, Clustering, Kreis-/Emoji-Layer, Klickabfrage und Emoji-Bitmap-Erzeugung. MapLibre-eigener Kompass bleibt ausgeschaltet, weil der App-eigene Nord-Button das übernimmt.
- `app/src/main/java/de/towermapbw/ui/TowerTheme.kt`: Dark-/Light-Color-Schemes, Typografie und Höhenfarbskala. Markerfarben bleiben der Fallback, wenn kein Emoji ausgewählt ist.
- `app/src/main/res/drawable/ic_towermap_logo.xml`: Vektorlogo für Kopfzeile und Launcher.
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`: Adaptive-Launcher-Icon-Ressource.
- `app/src/main/res/values/colors.xml`: Launcher-Hintergrundfarbe.
- `app/schemas/de.towermapbw.data.TowerDatabase/1.json` bis `6.json`: von Room generierte Schema-Snapshots. Nicht von Hand bearbeiten; durch KSP bei Schemaänderungen aktualisieren lassen.

### Tests

- `app/src/test/java/de/towermapbw/ui/TowerThemeTest.kt`: JVM-Unit-Test für die geforderten Höhenfarbgrenzen.
- `app/src/androidTest/java/de/towermapbw/data/TowerDatabaseMigrationTest.kt`: Instrumentierungstest, der Migrationen bis Schema 8 und den Erhalt gespeicherter Objektart-Definitionen prüft. Er braucht einen Emulator oder ein verbundenes Android-Gerät zum Ausführen.

### Generierte App-Dateien

- `app/build/`: Gradle-/KSP-/Manifest-/Test-Ausgaben. Nicht manuell bearbeiten.
- `app/build/outputs/apk/debug/app-debug.apk`: frisch gebautes Debug-APK.
- `app/build/test-results/testDebugUnitTest/`: Unit-Testberichte.
- `app/build/outputs/`: weitere generierte APK- und Build-Metadaten.
- `server/src/main/kotlin/de/towermapbw/server/Server.kt`: Kotlin/JVM-HTTPS-Account-API. Der Android-Client verwendet das separate Render-Deployment; lokale Serverdaten werden nicht automatisch in die gehostete Supabase-Datenbank migriert.

## Wichtige Verhaltensregeln

- Datenbankdatei ist `tower-map-bw.db`; `applicationId` ist `de.towermapbw`. Eine Umbenennung wäre ein Datenumzug und kein kosmetischer Rename.
- Schemaänderungen immer additiv migrieren, Schema-Version erhöhen, Migrationstest anpassen und `TowerDatabase.MIGRATION_*` beim Builder registrieren. Die aktuelle DB-Version ist 8; `Tower.syncId` identifiziert gemeinsame Datensätze stabil über Geräte hinweg.
- Objektart-Definitionen steuern Höhenfeld/-filter, sichtbare Standard-Detailfelder und benutzerdefinierte Textfelder. Werte liegen pro Objekt in `Tower.customInfo`; Änderungen an diesen Feldern sind in CSV, GeoJSON, KML und JSON-Backup konsistent zu halten.
- Gelöschte Objektarten bleiben als Tombstones in `object_type_definitions`, damit eingebaute Kategorien nicht wieder in der Auswahl oder beim OSM-Sync erscheinen. JSON-Backups müssen diesen Löschstatus erhalten.
- Marker-Emoji muss in `MARKER_EMOJIS` stehen, damit `TowerMapView` das Bild registriert. `markerEmojiImageId()` erzeugt die Layer-ID; unzulässige/leere Werte bleiben Farbmarker.
- Wenn ein `Tower`-Feld ergänzt wird, mindestens prüfen: OSM-Refresh-Merge, CSV-Export/-Import, GeoJSON/Backup-Properties, KML-ExtendedData, Migrationstest und Detail-/Editor-UI.
- OSM braucht Internet. MapLibre-Kartenkacheln können in Settings für Straßen-/Dunkel-Stile bereichsweise heruntergeladen werden; persönliche Offline-Bearbeitungen werden nicht in die gemeinsame Karte veröffentlicht.
- Keine verifizierte EMF-Datenquelle ist angebunden. EMF-Werte deshalb weder als Messung noch als Berechnung darstellen oder erfinden.
- JSON-Backup enthält Metadaten und Foto-URI-Strings, keine Bildbytes und keine separate Change-History-Tabelle. SAF-Foto-URIs können gerätegebunden sein.
- Den Drawer nur über das Logo öffnen; `gesturesEnabled = drawerState.isOpen` erlaubt Wischen nur zum Schließen. BackHandler schließt ihn über Android-Zurück.
- Karten-Map-Ansicht ist Edge-to-Edge und ignoriert das obere Scaffold-Padding, damit MapLibre hinter dem runden Header bis zum Displayrand sichtbar bleibt. Andere Screens verwenden weiterhin die Scaffold-Insets.

## Build und Tests

Voraussetzungen: JDK 17, Android SDK Platform 35, Gradle-Wrapper 8.9 (wird vom Wrapper geladen). Im Projektordner:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

Android-Instrumentierungstest kompilieren:

```powershell
.\gradlew.bat compileDebugAndroidTestKotlin
```

Mit Emulator/Gerät ausführen:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

Release-APK über Android Studio **Build > Generate Signed Bundle / APK > APK** erstellen. Signing-Key/Passwort nie committen. Für Updates muss derselbe Signierschlüssel verwendet und `versionCode` erhöht werden.
