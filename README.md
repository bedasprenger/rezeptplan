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
* **Bild-Loading:** Coil
* **KI-Integration:** LLM-API (Structured Outputs / JSON-Schema) & Bildgenerierungs-API

## Projekt-Setup

1. **Repository klonen:**
   ```bash
   git clone https://github.com/<dein-username>/rezeptplan.git
   ```
2. **In Android Studio öffnen:**
   Öffne den Projektordner in Android Studio (aktuelle Version mit Kotlin- & Compose-Support).
3. **API-Keys konfigurieren:**
   Füge deine benötigten API-Schlüssel in die lokale Datei `local.properties` im Hauptverzeichnis ein (diese Datei wird von Git ignoriert):
   ```properties
   RECIPE_API_KEY="dein_api_key_hier"
   IMAGE_API_KEY="dein_image_api_key_hier"
   ```
4. **Build & Run:**
   Starte die App auf einem Android-Tablet-Emulator (z. B. *Pixel Tablet*) oder einem physischen Android-Tablet.

## KI-Entwicklungs-Skill

Dieses Projekt nutzt einen dedizierten Entwicklungs-Skill (`SKILL.md` für `rezeptplan`), der Datenmodelle, Ernährungsregeln und Tablet-UI-Vorgaben definiert.
