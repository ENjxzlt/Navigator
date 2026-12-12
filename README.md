# Navigator

Android-App (Kotlin, Jetpack Compose) nach dem Entwurf **„Bahn-App Neudesign“**.

| Bereich | Funktion |
|---|---|
| **Suche** | Stationsvorschläge, Tauschen, Ab/An, Datum + Uhrzeit, Schnellzugriffe, „Deine letzte Fahrt“ (live) |
| **Ergebnisse** | Verbindungen mit Soll/Ist-Zeiten, Status, Früher/Später, Fahrt bzw. Pendelstrecke speichern |
| **Gespeichert** | dauerhaft gespeichert, Hinweisregeln je Fahrt, Banner bei greifender Regel, Pendelstrecken → Suche |
| **Live** | Karte, Zugposition, Tempo, Halte-Timeline – alles aus den Fahrplanzeiten berechnet, Teilen |
| **Tickets** | Leerzustand (im Entwurf nicht gestaltet) |

## Datenquelle

Die App spricht nur mit `data/TimetableSource`. Aktiv ist `DemoTimetable`: echte Fernbahnhöfe mit
Koordinaten, aber **simulierte** Züge, Gleise und Verspätungen (in der App als „Demo-Fahrplan“ markiert).
Für echte Daten eine weitere Implementierung schreiben und in `App.kt` eintragen.
Die frühere öffentliche Instanz `v6.db.transport.rest` existiert nicht mehr.

Noch nicht umgesetzt: Push-Benachrichtigungen im Hintergrund (die Regeln wirken derzeit nur als Banner in der App).

## Bauen

```
./gradlew testDebugUnitTest assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions baut bei jedem Push
Debug- und Release-APK (Artefakt `navigator-apk`).

Voraussetzungen: JDK 17+, Android SDK (compileSdk 35). minSdk 26 (Android 8.0).

Schrift: Inter (SIL Open Font License 1.1, siehe `FONT-LICENSE-Inter.txt`).
