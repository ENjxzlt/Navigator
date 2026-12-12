# Navigator

Android-App (Kotlin, Jetpack Compose) nach dem Entwurf **„Bahn-App Neudesign“**.

Umgesetzte Screens (jeweils hell und dunkel, folgt dem System-Theme):

| Tab | Inhalt |
|---|---|
| **Suche** | Von/Nach-Eingabe mit Tauschen, Ab/An, Uhrzeit, Schnellzugriffe, Karte „Deine letzte Fahrt“ |
| **Gespeichert** | Hinweis-Banner, Fahrten/Pendelstrecken, Glocken-Schalter, Benachrichtigungsregeln |
| **Live** | Streckenkarte mit animierter Zugposition, Kennzahlen, Halte-Timeline, Teilen |
| **Tickets** | Leerzustand (im Entwurf nicht gestaltet) |

Alle Daten sind – wie im Entwurf – Beispieldaten. Es ist noch keine Fahrplan-API angebunden.

## Bauen

```
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions baut bei jedem Push
Debug- und Release-APK (Artefakt `navigator-apk`).

Voraussetzungen: JDK 17+, Android SDK (compileSdk 35). minSdk 26 (Android 8.0).

Schrift: Inter (SIL Open Font License 1.1, siehe `FONT-LICENSE-Inter.txt`).
