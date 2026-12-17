# rezeptplan

Eine für Android-Tablets optimierte App zur KI-gestützten Wochenplanung von ausgewogenen 3-Gänge-Abendmenüs für 2 Personen – inklusive Rezeptbildern und automatisch konsolidierter Einkaufsliste.

## Kernfunktionen

* **Wochenplaner für 2 Personen:** Generiert für Montag bis Sonntag jeweils ein Abendessen (18:00 Uhr), unterteilt in kleine Vorspeise, Hauptgang und Dessert.
* **Ernährungsphysiologisch & alltagstauglich:** Fokus auf hohe Nährstoffdichte, abwechslungsreiche Zutaten ohne direkte Wiederholungen, intelligente Resteverwertung und maximal 40–45 Minuten Gesamtaufwand pro Abend.
* **Tablet-First UI:** Master-Detail-Ansicht (`ListDetailPaneScaffold` mit Jetpack Compose & Material 3 Adaptive) sowie ein spezieller 18:00-Uhr-Kochmodus mit grosser Schrift und aktivem Bildschirm (`FLAG_KEEP_SCREEN_ON`).
* **Text & Bild:** Automatisch generierte Rezeptbilder mit lokalem Offline-Caching.
* **Konsolidierte Einkaufsliste:** Fasst alle Zutaten der 21 Einzelrezepte einer Woche mathematisch zusammen und sortiert sie nach Supermarkt-Kategorien.

## Tech-Stack

* **Sprache:** Kotlin
* **UI:** Jetpack Compose, Material 3 Adaptive (`WindowSizeClass`, `ListDetailPaneScaffold`)
* **Architektur:** MVVM / Clean Architecture (`StateFlow`, Coroutines)
* **Lokale Datenbank:** Room (Offline-Speicherung von Wochenplänen, Bildern & Einkaufslisten)
* **Bild-Loading:** Coil 3
* **KI-Integration:** Gemini-REST-API über OkHttp (`gemini-3.8-flash` mit JSON-Schema, Nano Banana 2.1 für Bilder)
* **Build:** AGP 9.5, Gradle 9.6 (Wrapper), Kotlin 2.5, compileSdk 37.2, minSdk 26

## Projekt-Setup

1. **Repository klonen:**
   ```bash
   git clone https://github.com/<dein-username>/rezeptplan.git
   ```
2. **In Android Studio öffnen:**
   Öffne den Projektordner in Android Studio (aktuelle Version mit Kotlin- & Compose-Support).
3. **API-Keys konfigurieren:**
   Rezepte und Bilder nutzen denselben Google-Gemini-Schlüssel. Lokal gehört er in `local.properties` im Hauptverzeichnis (wird von Git ignoriert):
   ```properties
   GEMINI_API_KEY=dein_api_key_hier
   ```
   In GitHub Actions wird er aus dem Repository-Secret `GEMINI_API_KEY` gelesen. Im Code ist er als `BuildConfig.GEMINI_API_KEY` verfügbar.
4. **Build & Run:**
   Starte die App auf einem Android-Tablet-Emulator (z. B. *Pixel Tablet*) oder einem physischen Android-Tablet.

## KI-Entwicklungs-Skill

Dieses Projekt nutzt einen dedizierten Entwicklungs-Skill (`SKILL.md` für `rezeptplan`), der Datenmodelle, Ernährungsregeln und Tablet-UI-Vorgaben definiert.
