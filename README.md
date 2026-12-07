<div align="center">
  <h1>ClubManager</h1>
  <p>Digitale Vereinsverwaltung – Mitglieder, Kommunikation, Beiträge und Events in einer Anwendung.</p>

  <img src="https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 21">
  <img src="https://img.shields.io/badge/Spring_Boot-4.x-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/React-19-20232A?style=flat-square&logo=react&logoColor=61DAFB" alt="React 19">
  <img src="https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL">
</div>

---
## About this repository

Team project at ZHAW (module PM4), built for a real client. This is a cleaned-up copy for my portfolio: internal deployment notes, sprint retrospectives and secrets were removed, and the commit history of the original repository is not included.

### My contribution (Midas Pavia Dominguez)

- Backend features for events, groups and members: services, REST controllers and mappers (Spring Boot)
- License number for members, from database migration to API
- Unit and controller tests (JUnit, Mockito)
- Code quality work: SonarQube quality gate and Spotless formatting

---

## Inhaltsverzeichnis

- [Funktionsumfang](#funktionsumfang)
- [Architektur](#architektur)
- [Sicherheit](#sicherheit)
- [Rollen & Berechtigungen](#rollen--berechtigungen)
- [Lokale Entwicklung](#lokale-entwicklung)
- [Dokumentation](#dokumentation)

---

## Überblick

Der **ClubManager** ist eine webbasierte Anwendung zur zentralen Verwaltung von Vereinsmitgliedern, Kommunikation,
Mitgliedsbeiträgen und Veranstaltungen. Ursprünglich für die **Standschützengesellschaft Neumünster (SSGN)** entwickelt,
bietet er die nötige Flexibilität für Vereine jeglicher Art.

Die modulare Architektur ermöglicht es Vereinen, nur die Funktionen zu aktivieren, die sie tatsächlich benötigen – ein
vielseitiges Werkzeug für administrative Effizienz.

---

## Funktionsumfang

### Mitgliederverwaltung

- Manuelle Erfassung und Bearbeitung von Mitgliedern.
- **CSV-Import** für die Massenverwaltung von Mitgliedern.
- Flexible **Gruppenstruktur**: Zuweisung von Mitgliedern zu mehreren Gruppen (z. B. Vorstand, Trainer, U17-Team).

### Kommunikationsmodul

- Versand von E-Mails an Einzelpersonen oder gesamte Gruppen.
- Unterstützung von Anhängen (PDF-Rechnungen, Einladungen).
- **iCal-Integration** für Veranstaltungseinladungen.

### Eventmodul

- Erstellung und Verwaltung von Vereinsveranstaltungen.
- Direktes Zu-/Absagesystem (RSVP) für Mitglieder.
- Gezielte Kommunikation für Veranstaltungsteilnehmer.


---

## Architektur

Die Anwendung folgt einer dreischichtigen Architektur mit strikter Trennung von Frontend, Backend und Datenhaltung. Die Kommunikation zwischen den Schichten erfolgt zustandslos über REST und JSON.

| Schicht   | Technologie   | Verantwortlichkeit                              |
|-----------|---------------|-------------------------------------------------|
| Frontend  | React 19      | Single Page Application, komponentenbasierte UI |
| API       | REST / JSON   | Zustandslose HTTP-Schnittstelle                 |
| Backend   | Spring Boot 4 | Geschäftslogik, Sicherheit, REST-Controller     |
| Datenbank | PostgreSQL 16 | Persistente Datenhaltung                        |

---

## Sicherheit

- **Authentifizierung** – Zugang ausschliesslich für registrierte Benutzer.
- **Rollenbasierte Zugriffskontrolle (RBAC)** – Jede Funktion ist an eine explizite Rollenberechtigung geknüpft.

---

## Rollen & Berechtigungen

| Rolle                 | Zugriffsbereich                             |
|-----------------------|---------------------------------------------|
| Administrator         | Vollzugriff auf alle Module                 |
| Gruppenleiter/Trainer | Gruppenmitglieder, Kommunikation, Events    |
| Mitglied              | Eigenes Profil, Eventanmeldung              |

---

## Lokale Entwicklung

### Voraussetzungen

- Java 21+
- Node.js 20+
- Maven 3.9+
- Docker

### Setup

**1. Repository klonen**

```bash
   git clone https://github.com/Midaspavia/clubmanager.git
   cd clubmanager
   ```

**2. Datenbank einrichten** <br>
Docker muss gestartet sein.

```bash
   docker compose up -d
```

**3. Backend starten**

```bash
   cd backend
   ./mvnw spring-boot:run
```

**4. Frontend starten**

```bash
   cd frontend
   npm install
   npm run orval
   npm run dev
```

Die Anwendung ist anschliessend unter `http://localhost:5173` erreichbar. Die API läuft standardmässig auf Port `8080`.

---

## Dokumentation
Anleitungen zu Backend, Frontend, Datenbank und Testing liegen im Ordner [`docs/`](docs).

---

<sub>Entwickelt an der ZHAW im Rahmen von PM4 · Auftraggeber: Standschützengesellschaft Neumünster (SSGN)</sub>
