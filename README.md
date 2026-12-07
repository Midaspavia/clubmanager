<div align="center">
  <h1>ClubManager</h1>
  <p>Digital club administration: members, communication, fees and events in one application.</p>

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

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Security](#security)
- [Roles and permissions](#roles-and-permissions)
- [Local development](#local-development)
- [Documentation](#documentation)

---

## Overview

**ClubManager** is a web application for managing club members, communication, membership fees and events in one place. Originally developed for the **Standschützengesellschaft Neumünster (SSGN)**, a shooting club, it is flexible enough for clubs of any kind.

The modular architecture lets clubs enable only the features they actually need.

---

## Features

### Member management

- Create and edit members manually
- **CSV import** for managing members in bulk
- Flexible **groups**: assign members to several groups (e.g. board, trainers, U17 team)

### Communication

- Send e-mails to individuals or whole groups
- Attachments (PDF invoices, invitations)
- **iCal integration** for event invitations

### Events

- Create and manage club events
- Direct RSVP for members
- Targeted messages to event participants

---

## Architecture

The application has three layers with a strict separation of frontend, backend and data storage. The layers communicate statelessly over REST and JSON.

| Layer    | Technology    | Responsibility                               |
|----------|---------------|----------------------------------------------|
| Frontend | React 19      | Single page application, component-based UI  |
| API      | REST / JSON   | Stateless HTTP interface                     |
| Backend  | Spring Boot 4 | Business logic, security, REST controllers   |
| Database | PostgreSQL    | Persistent storage                           |

---

## Security

- **Authentication**: access for registered users only
- **Role-based access control (RBAC)**: every function requires an explicit role permission

---

## Roles and permissions

| Role                   | Access                                   |
|------------------------|------------------------------------------|
| Administrator          | Full access to all modules               |
| Group leader / trainer | Group members, communication, events     |
| Member                 | Own profile, event registration          |

---

## Local development

### Requirements

- Java 21+
- Node.js 20+
- Maven 3.9+
- Docker

### Setup

**1. Clone the repository**

```bash
git clone https://github.com/Midaspavia/clubmanager.git
cd clubmanager
```

**2. Start the database** (Docker must be running)

```bash
docker compose up -d
```

**3. Start the backend**

```bash
cd backend
./mvnw spring-boot:run
```

**4. Start the frontend**

```bash
cd frontend
npm install
npm run orval
npm run dev
```

The application then runs at `http://localhost:5173`. The API uses port `8080` by default.

---

## Documentation

Guides for backend, frontend, database and testing are in the [`docs/`](docs) folder (partly in German).

---

<sub>Developed at ZHAW in module PM4 · Client: Standschützengesellschaft Neumünster (SSGN)</sub>
