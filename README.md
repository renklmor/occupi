# Occupi

> **Hinweis:** Dies ist eine Kopie einer Projektarbeit, die im Team an der ZHAW entstanden ist
> (Modul PM4, Bachelor Informatik, **März–Juni 2026**). Kopie erstellt am **1. Dezember 2026**. Für die Veröffentlichung wurden
> Infrastrukturdaten (Server, Domains, Kontaktadressen) entfernt, und der Code wurde auf Bugs
> und Best Practices überarbeitet (siehe [Überarbeitung](#überarbeitung-für-die-veröffentlichung)).

**Mein Beitrag:** interaktive Campus-Karte (Leaflet), Belegungsverlauf und Prognose als
Diagramme (Recharts) samt Backend-Endpunkten für stündliche/tägliche Aggregation,
Stunden- und Wochenprognose, Teile von Auth/Admin, Code-Qualität (Sonar-Findings) und Testabdeckung.

**Stack:** Java 21 · Spring Boot 3 (Web, Security/JWT, Data JPA, Flyway) · PostgreSQL/H2 ·
React + Vite · Gradle-Multimodul · Raspberry-Pi-Sensoranbindung · JUnit/Mockito (~500 Tests)

## Inhaltsverzeichnis
1. [Einführung](#einführung)
2. [Installation](#installation)
3. [Verwendung](#verwendung)
4. [Architektur](#architektur)
5. [Backend-Pakete](#backend-pakete)
6. [Tests](#tests)

---

## Einführung

### Ausgangslage
An der ZHAW kommt es insbesondere zu Stosszeiten häufig zu einer ungleichen Auslastung der Räume. Das bestehende Raumreservationssystem erlaubt Mitarbeitenden zwar Vorab-Buchungen, liefert aber keine Informationen über die aktuelle Belegung oder Ausstattung. Studierende haben keinen Zugang zu diesem System und müssen aufwendig nach freien Arbeitsplätzen suchen, was zu ineffizienter Ressourcennutzung führt.

### Die Lösung: Occupi
**Occupi** ist eine Web-Applikation zur Anzeige und Suche von freien Räumen und Arbeitsplätzen an der ZHAW. Das System kombiniert ein React/Vite-Frontend mit einem Spring Boot-Backend und zeigt Raumdaten inklusive Ausstattung, Belegungsstatus (real und simuliert) sowie Event-Informationen.

#### Kernfunktionen
- **Suche und Filterung**: Filterung nach Standort, Gebäude, Stockwerk, Raumtyp, Kapazität und Infrastruktur mit paginierter Ergebnisanzeige
- **Belegungsanzeige**: Raumstatus (FREE, RESERVED, OCCUPIED, EVENT, FULL) aus echten Sensordaten (Raspberry Pi) und Simulation
- **Raumdetails**: Ausstattung (WLAN, Steckdosen, Beamer, Klimaanlage), aktuelle Events und Belegung
- **Event-Verwaltung**: Erstellen und Anzeigen von Lern-Events mit Tagging-System und Kontaktfeld
- **Favoriten**: Räume als Favoriten speichern und im Dashboard anzeigen
- **Belegungsvorhersage**: Historienbasierte Vorhersage der Raumbelegung nach Zeitslot
- **Belegungsverlauf**: Historische Sensordaten pro Raum abrufbar
- **Reservationsübersicht**: Anzeige gebuchter Zeitfenster pro Raum
- **Authentifizierung**: JWT-basiertes Login mit ZHAW-E-Mail-Pflicht und E-Mail-Verifikation
- **Benutzerverwaltung**: Super-Admin kann Rollen vergeben und Nutzer sperren
- **Sprachumschalter**: DE/EN
- **Wartungsmodus**: Räume können als in Wartung markiert werden
- **Feedback**: Nutzer können Feedback per E-Mail einsenden

---

## Installation

### Voraussetzungen
- Java Development Kit (JDK) 21 oder höher
- Node.js 18+ und npm
- PostgreSQL (Produktion) — für lokale Entwicklung wird H2 im Simulation-Modus verwendet
- Gradle (wird über den Gradle Wrapper bereitgestellt)

### Backend bauen

macOS/Linux:
```bash
./gradlew :backend:core-service:bootJar
```
Windows:
```bat
gradlew.bat :backend:core-service:bootJar
```

### Frontend bauen

```bash
cd frontend
npm install
npm run build
```

### Hauptabhängigkeiten (Backend)
- Spring Boot: Web-Framework, Security, JPA, Actuator
- PostgreSQL / H2: Datenbankschicht
- Flyway: Schema-Migration
- Jackson: JSON-Serialisierung (inkl. jsr310)
- JJWT: JWT-Erstellung und -Validierung
- JUnit Jupiter / Mockito: Test-Framework

---

## Verwendung

### Backend lokal starten (Simulation-Modus mit H2)
Secrets werden nur über Umgebungsvariablen gesetzt (keine Defaults im Code):
```bash
export JWT_SECRET="$(openssl rand -base64 48)"   # mind. 32 Bytes
export GUEST_PASSWORD=... USER_PASSWORD=... ADMIN_PASSWORD=...
```
macOS/Linux:
```bash
./gradlew :backend:core-service:bootRun
```
Windows:
```bat
gradlew.bat :backend:core-service:bootRun
```

### Frontend-Dev-Server starten
```bash
cd frontend
npm run dev
```
Der Dev-Server läuft standardmässig auf `http://localhost:5173`.

### Tests ausführen
macOS/Linux:
```bash
./gradlew test
```
Windows:
```bat
gradlew.bat test
```
Testreports befinden sich nach Ausführung in `build/reports/tests/test/index.html`.

---

## Architektur

### Überblick
Die Anwendung besteht aus einem React/Vite-Frontend und einem Spring Boot-Backend (Multi-Modul-Gradle-Projekt):

```
frontend/           React/Vite SPA (statisch in core-service eingebettet)
backend/
  core-service/     Haupt-Backend: REST-APIs, Auth, Geschäftslogik
  sensor-service/   Sensor-Backend: Raspberry Pi-Anbindung, Belegungsexposé
  sensor-contract/  Geteiltes API-Contract (SensorAPI, RoomOccupancy)
  db-connector/     Geteilte JPA-Entitäten und Repositories
db/                 DB-Governance, Migrationsdokumentation (serverseite SQL privat)
deploy/             Deployment-Skripte (Linux-Server, GitHub Runner)
```

### Schichten (core-service)
| Schicht | Verantwortung |
|---|---|
| **API** (`api/`) | Spring MVC REST-Controller |
| **Controller** (`controllers/`) | Orchestrierung, Daten-Refresh, Suchlogik |
| **Model** (`model/`) | Domänenobjekte (Building, Room, Event, …) |
| **Auth** (`auth/`) | JWT-Filter, Login/Register/Verify, Rollenverwaltung |
| **Database** (`database/`) | JPA-Implementierungen der Storage/Sensor/Reservation/History-APIs |
| **Simulation** (`*.simulation/`) | Dateibasierte Mock-Implementierungen (Dev/Test) |
| **Config** (`config/`) | SecurityConfig, CorsConfig, SimulationConfig, SpaController |

Detaillierte Modulabhängigkeiten: [backend/README.md](backend/README.md)
Klassendiagramm: [doc/classdiagram.md](doc/classdiagram.md)

---

## Backend-Pakete

| Paket | Inhalt |
|---|---|
| `ch.zhaw.it.pm3.occupi` | Spring Boot-Einstiegspunkt (`OccupiApplication`) |
| `…api` | REST-Controller: Room, Events, Reservations, History, Prediction, Health, Status |
| `…auth` | JWT-Auth: `JwtUtil`, `JwtAuthFilter`, `AuthController`, `UserSeeder`, Rollen, Admin-Verwaltung |
| `…config` | Security-, CORS-, Passwort-Konfiguration, `SpaController`, `SimulationConfig` |
| `…controllers` | `BuildingController` (Gebäudedaten, Suche, Daten-Refresh), `DataRefreshStatus` |
| `…database` | JPA-Implementierungen: `DatabaseBuildingStorageAPI`, `DatabaseSensorAPI`, `DatabaseReservationAPI`, `DatabaseHistoryAPI`, `JsonDataSeeder` |
| `…database.jpa` | JPA-Entitäten und Spring Data Repositories |
| `…favorite` | Favoriten: `FavoriteController`, `UserFavoriteEntity`, `UserFavoriteRepository` |
| `…feedback` | `FeedbackController`, `EmailService` (SMTP) |
| `…health` | `ReadinessService`: aggregierter Health-Check aller Abhängigkeiten |
| `…history.api` | `HistoryAPI`-Interface |
| `…history.simulation` | `FileHistoryAPI`, `RoomHistoryDTO`, `UsageEntryDTO` (JSON-Mock) |
| `…model` | Domänenobjekte: `Building`, `Room`, `RoomEquipment`, `RoomType`, `RoomState`, `RoomInfrastructure`, `Event` |
| `…persistence` | `DatabaseConnectionProbe`: DB-Verbindungsstatus |
| `…prediction` | `RoomPredictionService`, `PredictionSlot`, `UtilizationLevel`, `RoomPredictionResponse` |
| `…reservation.api` | `ReservationAPI`-Interface, `RoomReservation`, `TimeWindow` |
| `…reservation.simulation` | `FileReservationAPI` (JSON-Mock) |
| `…search` | `FilterCriteriaDTO`, `Search`, `SearchResultDTO`, `PaginatedSearchResult` |
| `…sensors.api` | `SensorAPI`-Interface, `RoomOccupancy` (in `sensor-contract`) |
| `…sensors.simulation` | `FileSensorAPI` (JSON-Mock) |
| `…sensors.raspberry` | `RaspberryPiSensorWatcher`, `SensorPayload` (sensor-service) |
| `…storage` | `BuildingStorageAPI`-Interface, `FileBuildingStorageAPI` |
| `…util` | `JsonReader<T>`, `FileValidator`, `Weekdays` |

---

## Tests

### Testing-Strategie
Unit-Tests decken zentrale Domänenklassen (Room, Building, RoomEquipment, Event) und die Suchlogik ab. Mockito steht bereit für Mocks, JUnit Jupiter für Assertions/Testlauf.

Detaillierte Informationen zum Test-Konzept finden sich in der [Testing-Dokumentation](doc/testing-concept.md). Test-Cases sind je Klasse dokumentiert (siehe [Testing-Cases](doc/testcases)).

### Coverage Reports
Nach Testausführung stehen Reports zur Verfügung:
- HTML-Report: `build/reports/tests/test/index.html`
- XML-Report: `build/test-results/test/`

---

## Bekannte Einschränkungen
- Keine Live-Anbindung an ZHAW-Reservations- oder Sensorsysteme; stattdessen JSON-Simulationen.
- Die Sensor-/Reservations-APIs sind aktuell nicht in den `BuildingController`/die UI eingehängt.
- Events, die in der UI erstellt werden, werden nur im Speicher gehalten (keine Persistenz über App-Neustart hinaus).
- Einige UI-Werte sind Platzhalter (z. B. „Ruhefaktor“).

---

## Projektstruktur

```
occupi/
├── src/
│   ├── main/
│   │   ├── java/ch/zhaw/it/pm3/occupi/
│   │   │   ├── Occupi.java                    # Haupteinstiegspunkt (JavaFX Application)
│   │   │   ├── package-info.java              # Paket-Dokumentation
│   │   │   ├── controllers/                   # MainWindowController, BuildingController
│   │   │   ├── model/                         # Building, Room, Event, Enums (RoomType, RoomState, etc.)
│   │   │   ├── search/                        # FilterCriteria, Search, SearchResult, PaginatedSearchResult
│   │   │   ├── storage/                       # BuildingStorageAPI, FileBuildingStorageAPI
│   │   │   ├── reservation/
│   │   │   │   ├── api/                       # ReservationAPI, RoomReservation, TimeWindow
│   │   │   │   └── simulation/                # FileReservationAPI (JSON-basiert)
│   │   │   ├── sensors/
│   │   │   │   ├── api/                       # SensorAPI, RoomOccupancy
│   │   │   │   └── simulation/                # FileSensorAPI (JSON-basiert)
│   │   │   ├── history/
│   │   │   │   ├── api/                       # HistoryAPI
│   │   │   │   └── simulation/                # FileHistoryAPI, RoomHistory, UsageEntry
│   │   │   ├── util/                          # JsonReader, FileValidator, RoomUsageAnalyzer, Weekdays
│   │   │   └── ui/                            # RoomResultSection, RoomDetailView, EventTab, MatrixHeatMap, EventCreationDialog
│   │   └── resources/
│   │       ├── ch/zhaw/it/pm3/occupi/         # MainWindow.fxml
│   │       ├── css/                           # styles.css
│   │       └── jsonData/
│   │           ├── buildingData/              # BuildingData.json
│   │           ├── reservationData/           # ReservationData.json
│   │           └── sensorData/                # SensorData.json
│   └── test/
│       └── java/ch/zhaw/it/pm3/occupi/        # Unit-Tests (BuildingTest, RoomTest, SearchTest, etc.)
├── doc/
│   ├── classdiagram.md                        # UML-Klassendiagramm (Mermaid)
│   ├── classdiagram.png/svg                   # Visualisierung des Klassendiagramms
│   ├── testing-concept.md                     # Test-Konzept und -Strategie
│   └── testcases/                             # Detaillierte Testfall-Dokumentation pro Klasse
├── gradle/                                    # Gradle Wrapper Dateien
├── build.gradle.kts                           # Gradle Build-Konfiguration
├── gradle.properties                          # Gradle-Eigenschaften
├── gradlew / gradlew.bat                      # Gradle Wrapper Skripte
└── README.md                                  # Diese Datei
```

---

## Datenquellen

Der Prototyp verwendet JSON-basierte Datenquellen zur Simulation:
- `BuildingData.json`: Gebäudedaten, Räume, Ausstattung
- `ReservationData.json`: Raumreservierungen und Buchungsdaten (für Simulation)
- `SensorData.json`: Simulierte Sensordaten für Raumbelegung

Diese befinden sich in `src/main/resources/jsonData/`.

---

## Team

Teamprojekt im Rahmen des Bachelorstudiengangs Informatik an der ZHAW, entstanden im Modul
**PM4** im Frühlingssemester 2026 (3. März – 22. Juni 2026). Dieses Repository ist eine bereinigte
Kopie ohne Git-History vom 1. Dezember 2026; das Original liegt im ZHAW-internen GitHub.

## Überarbeitung für die Veröffentlichung

- **Security:** Der Gast-Login braucht kein Passwort; Gäste konnten trotzdem Kommentare,
  Bewertungen, Favoriten und Events über die API schreiben und Kommentare anderer Gäste löschen.
  Schreibende API-Aufrufe sind jetzt Usern und Admins vorbehalten (`SecurityConfig`, mit Test).
- **Login:** E-Mail-Adressen werden bei der Registrierung normalisiert, beim Login nicht.
  Wer sich mit `Max@ZHAW.ch` registrierte, konnte sich nicht mehr einloggen. Behoben, mit Test.
- **Feedback-Endpoint:** Validierung für leere und zu lange Eingaben ergänzt.
- **Nebenläufigkeit:** Die Gebäudeliste wird vom Scheduler aktualisiert, während Requests sie
  lesen; jetzt thread-sicher (`CopyOnWriteArrayList`).
- **Frontend:** Kommentar löschen fragte zweimal nach Bestätigung; Gäste sehen kein
  Kommentarfeld mehr, das serverseitig ohnehin abgelehnt wird.
- **JWT:** Schlüssel mit explizitem Zeichensatz (UTF-8) statt Plattform-Default.
- **CI:** läuft auf GitHub-gehosteten Runnern; Deployment-Workflow und Sonar-Job entfernt,
  da sie an die ursprüngliche Infrastruktur gebunden waren. `deploy/` dokumentiert das
  ursprüngliche Setup (VM, systemd, Health-Monitoring) mit Platzhaltern.

---

## Lizenz

Alle Rechte vorbehalten (2026). Dieses Projekt wurde im Rahmen des Moduls PM4 an der ZHAW entwickelt und wird als Prototyp vorgestellt. Eine Freigabe des Source Codes bleibt den Team-Mitgliedern vorbehalten; der Veröffentlichung dieser Kopie haben sie zugestimmt.
