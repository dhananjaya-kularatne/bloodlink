# BloodLink

BloodLink connects hospital blood banks with registered voluntary blood donors. When a hospital urgently needs blood, staff post a request. BloodLink finds donors who are compatible, nearby and eligible, and notifies them in the app. Donors accept or decline. A donor's name and phone number are shared with the hospital only after the donor accepts.

> **Disclaimer:** BloodLink only helps hospitals reach willing donors faster. It does not decide medical eligibility; final eligibility is always decided by medical staff at the time of donation. The project uses demo hospitals and fake donor data only.

## Tech stack

| Layer    | Choice                                                                                   |
| -------- | ---------------------------------------------------------------------------------------- |
| Backend  | Java 21, Spring Boot 4, Maven, Spring Web, Spring Data JPA, Bean Validation, Flyway     |
| Database | PostgreSQL 17 (Docker locally)                                                           |
| Frontend | React 19, Vite, TypeScript, Tailwind CSS, React Router, ThunderID React SDK              |
| Identity | Choreo IAM (OIDC login with PKCE, roles in the token)                                    |
| Testing  | JUnit 5, Spring Boot Test, Testcontainers                                                |

## Project structure

```
bloodlink/
├── backend/             Spring Boot API
├── frontend/            React app
├── docker-compose.yml   Local PostgreSQL
└── .env.example         Configuration template
```

## Running locally

Prerequisites: Java 21, Node 22, Docker.

1. Copy the configuration template and set your own database password:

   ```sh
   cp .env.example .env
   ```

   To add hospital staff from BloodLink, also create a machine-to-machine app in Choreo IAM that can manage roles. Put its client ID and secret in `IAM_ADMIN_CLIENT_ID` and `IAM_ADMIN_CLIENT_SECRET`.

2. Start PostgreSQL:

   ```sh
   docker compose up -d
   ```

3. Start the backend (http://localhost:8080):

   ```sh
   cd backend
   ./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
   ```

4. Start the frontend (http://localhost:5173):

   ```sh
   cd frontend
   npm install
   npm run dev
   ```

Backend tests start their own PostgreSQL container, so Docker must be running:

```sh
cd backend
./mvnw verify
```

## Features

- **Sign-in** with Choreo IAM. Everyone signs up the same way; roles live in Choreo IAM.
- **Platform admin:** registers hospitals, switches them on or off, and adds each hospital's first admin.
- **Hospital admin and staff:**
  - post blood requests;
  - see the donors matched to them, with name and phone only after a donor accepts;
  - mark donations and fulfilled requests. Only the hospital admin can cancel a request.
- **Hospital admins** also add and remove their hospital's staff and other admins by email. BloodLink gives or takes the role in Choreo IAM through its API, so nobody has to open the Choreo console.
- **Donors:** keep a profile with an availability switch, accept or decline matched requests, and see their donation history.
- **Matching** checks five things: a compatible blood group, the hospital's district, availability, at least 4 months since the last donation, and an age of 18 to 60.
  - It runs when a request is posted, and again when a donor changes their profile or availability.
  - Requests expire after their needed-by date.

## Status

All features above work when run locally. BloodLink isn't deployed online yet.
