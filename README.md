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

## Screenshots

| Dashboard mit Campus-Karte | Raumdetail |
|---|---|
| ![Dashboard: Campus-Karte mit Gebäudemarkern und Belegungszahlen](doc/screenshots/dashboard.png) | ![Raumdetail: Belegungsstatus, Ausstattung, Events-Kalender](doc/screenshots/room-detail.png) |

*Lokale Demo mit simulierten Belegungsdaten (siehe [Lokal starten](#lokal-starten-demo)).*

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
- PostgreSQL (Produktion); für die lokale Demo wird eine H2-In-Memory-Datenbank verwendet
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

### Lokal starten (Demo)
Das Profil `demo` nutzt die produktive Konfiguration mit einer H2-In-Memory-Datenbank: Beim Start
werden Gebäude, Räume, Reservationen und Sensordaten aus `src/main/resources/jsonData/` importiert.
Secrets kommen nur aus Umgebungsvariablen:

```bash
export JWT_SECRET="$(openssl rand -base64 48)"   # mind. 32 Bytes
export GUEST_PASSWORD=guest USER_PASSWORD=user-demo ADMIN_PASSWORD=admin-demo

./gradlew :backend:core-service:bootRun --args='--spring.profiles.active=prod,demo'   # Backend auf :8080

cd frontend && npm install && npm run dev                                              # Frontend auf :5173
```

Dann `http://localhost:5173` öffnen und mit `user` / `$USER_PASSWORD` einloggen (oder als Gast).
Der Schalter unten links wechselt zwischen echten Sensordaten und simulierter Belegung; lokal gibt
es keine Sensoren, also «Simulated data» wählen.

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
Klassendiagramme pro Paket: [doc/packages](doc/packages)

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

```bash
./gradlew build                         # kompiliert alle Module und führt alle Tests aus (~500)
./gradlew :backend:core-service:test    # nur core-service
cd frontend && npm run build            # Frontend-Build (Vite)
```

Reports: `backend/core-service/build/reports/tests/test/index.html`. Die CI
(`.github/workflows/build_CI.yml`) führt Frontend-Build, Backend-Tests und das Packaging der JARs
bei jedem Push und Pull Request aus.

**Was getestet wird:** Domänenmodell (`Room`, `Building`, `Event`, …), Such- und Filterlogik,
REST-Controller (Räume, Events, Verlauf, Prognose, Reservationen, Systemstatus), Auth (Login,
Registrierung, JWT-Filter, Rollen- und Berechtigungsregeln), die Security-Regeln der API
(`SecurityConfigTest`, mit MockMvc), Datenbank-Adapter (gegen H2) und die Prognose-Logik.
Die Testfälle sind pro Klasse in [doc/testcases](doc/testcases) dokumentiert.

---

## Bekannte Einschränkungen
- Keine Live-Anbindung an das ZHAW-Reservationssystem; Reservationen kommen aus JSON-Daten.
- Echte Belegungsdaten gibt es nur für Räume mit Raspberry-Pi-Sensor; alle anderen Räume werden simuliert.
- Das Standardprofil `simulation` (reines `bootRun` ohne Profil) startet seit der Einführung von
  Login und Benutzerverwaltung nicht mehr, weil es keine Datenbank bereitstellt. Lokal das Profil
  `prod,demo` verwenden (siehe oben).

---

## Projektstruktur

```
occupi/
├── backend/
│   ├── core-service/              # Spring Boot: REST-API, Auth (JWT), Geschäftslogik
│   │   └── src/main/java/ch/zhaw/it/pm3/occupi/
│   │       ├── api/               # REST-Controller: Räume, Events, Verlauf, Prognose, Systemstatus
│   │       ├── auth/              # Login/Registrierung, JWT-Filter, Rollen & Berechtigungen
│   │       ├── controllers/       # BuildingController: In-Memory-Modell, periodischer Refresh, Suche
│   │       ├── prediction/        # Belegungsprognose (stündlich / täglich) aus dem Verlauf
│   │       ├── database/          # JPA-Adapter für Gebäude, Reservationen, Sensoren, Verlauf + JSON-Seeder
│   │       ├── rating/ comment/ favorite/ feedback/   # Nutzerfunktionen
│   │       ├── config/            # Security, CORS, SPA-Routing
│   │       └── model/ search/ history/ sensors/ reservation/ storage/ util/
│   │   └── src/main/resources/
│   │       ├── db/migration/      # Flyway-Migrationen (PostgreSQL)
│   │       └── jsonData/          # Seed-Daten: Gebäude, Räume, Reservationen, Sensorwerte
│   ├── sensor-service/            # Spring Boot: nimmt Messwerte der Raspberry Pis entgegen (Token-Auth)
│   ├── sensor-contract/           # gemeinsame Schnittstelle (SensorAPI, RoomOccupancy)
│   └── db-connector/              # gemeinsame JPA-Entitäten und Repositories
├── frontend/                      # React + Vite
│   └── src/
│       ├── pages/                 # Dashboard, Suche, Gebäude, Raumdetail, Admin (User, Wartung)
│       ├── components/            # Campus-Karte (Leaflet), Diagramme (Recharts), Events, Bewertungen, …
│       └── services/api.js        # API-Client inkl. Simulationsmodus für Gäste
├── db/                            # DB-Governance: Rollen, Zugriffsrechte, Schema-Verträge
├── deploy/                        # ursprüngliches Deployment: systemd, Health-Monitoring (Platzhalter statt Server-IP)
├── doc/                           # Klassendiagramme pro Paket, Testfälle, Raspberry-Pi-Anleitung, Screenshots
└── .github/workflows/build_CI.yml # CI: Frontend-Build, Backend-Tests, JARs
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
