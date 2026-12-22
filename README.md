<div align="center">

# BloodLink

**Connects hospital blood banks in Sri Lanka with voluntary donors who are compatible, nearby and eligible to give.**

[![CI](https://github.com/dhananjaya-kularatne/bloodlink/actions/workflows/ci.yml/badge.svg)](https://github.com/dhananjaya-kularatne/bloodlink/actions/workflows/ci.yml)
[![Deploy](https://github.com/dhananjaya-kularatne/bloodlink/actions/workflows/deploy.yml/badge.svg)](https://github.com/dhananjaya-kularatne/bloodlink/actions/workflows/deploy.yml)

[**Live site**](https://white-hill-0c831d100.6.azurestaticapps.net) · [**Demo video**](https://youtu.be/3wWjO_CGmjg)

<img src=".github/screenshots/landing-page.png" alt="BloodLink landing page" width="100%">

</div>

> **Disclaimer:** BloodLink only helps hospitals reach willing donors faster. It does not decide medical eligibility; final eligibility is always decided by medical staff at the time of donation.

## Contents

- [How it works](#how-it-works)
- [Screenshots](#screenshots)
- [Roles and permissions](#roles-and-permissions)
- [Architecture](#architecture)
- [Sign-in and authorisation](#sign-in-and-authorisation)
- [Tech stack](#tech-stack)
- [Project structure](#project-structure)
- [Running locally](#running-locally)
- [Testing](#testing)
- [Deployment](#deployment)

## How it works

1. **A hospital posts a request.** Staff enter the blood group, the number of units, how urgent it is and the date it is needed by.
2. **BloodLink finds matching donors.** A donor is matched only when all five rules pass:
   - their blood group can give to the patient's group;
   - their district is the hospital's district;
   - they have switched availability on;
   - their last donation was at least 4 months ago;
   - they are between 18 and 60 years old.
3. **Donors answer in the app.** Each matched donor sees the hospital, district, blood group, urgency and date, then accepts or declines.
4. **Contact details are shared only on acceptance.** The hospital sees a donor's name and phone number only after that donor accepts. Before that, donors are listed as "Donor 1", "Donor 2".
5. **The hospital records the outcome.** Staff mark an accepted donor as donated, which pauses that donor's matching for 4 months, and mark the request fulfilled.

Matching runs again whenever a donor updates their profile or availability, so new donors reach open requests too. Requests past their needed-by date expire automatically.

## Screenshots

<table>
  <tr>
    <td width="50%"><img src=".github/screenshots/hospitals.png" alt="Hospitals page for the platform administrator"></td>
    <td width="50%"><img src=".github/screenshots/my-hospital.png" alt="My hospital page for a hospital administrator"></td>
  </tr>
  <tr>
    <td align="center"><b>Platform administrator</b> registers hospitals and their administrators</td>
    <td align="center"><b>Hospital administrator</b> manages the hospital and its staff</td>
  </tr>
  <tr>
    <td width="50%"><img src=".github/screenshots/new-request.png" alt="New blood request form"></td>
    <td width="50%"><img src=".github/screenshots/request-before-accepting.png" alt="Request with matched donors who have not answered"></td>
  </tr>
  <tr>
    <td align="center"><b>Hospital staff</b> post a blood request</td>
    <td align="center">Matched donors stay anonymous until they answer</td>
  </tr>
  <tr>
    <td width="50%"><img src=".github/screenshots/donor-requests.png" alt="Requests for a donor"></td>
    <td width="50%"><img src=".github/screenshots/request-after-accepting.png" alt="Request showing an accepted donor's name and phone number"></td>
  </tr>
  <tr>
    <td align="center"><b>Donors</b> accept or decline requests that match them</td>
    <td align="center">The hospital sees the name and phone only after acceptance</td>
  </tr>
  <tr>
    <td width="50%"><img src=".github/screenshots/my-donations.png" alt="Donation history for a donor"></td>
    <td width="50%"><img src=".github/screenshots/blood-compatibility.png" alt="Blood compatibility chart on the landing page"></td>
  </tr>
  <tr>
    <td align="center">Donors see their donations and when they can give next</td>
    <td align="center">The compatibility rules used for matching</td>
  </tr>
</table>

## Roles and permissions

Everyone signs up the same way and starts as a donor. The platform administrator gives a hospital its first administrator, and hospital administrators add the rest of their staff from inside BloodLink.

| Action | Platform admin | Hospital admin | Hospital staff | Donor |
|---|:---:|:---:|:---:|:---:|
| Add hospitals, activate or deactivate them | ✅ | ❌ | ❌ | ❌ |
| Add or remove any hospital's administrators and staff | ✅ | ❌ | ❌ | ❌ |
| Edit their own hospital's details | ❌ | ✅ | ❌ | ❌ |
| Add or remove their own hospital's administrators and staff | ❌ | ✅ | ❌ | ❌ |
| Post blood requests for their hospital | ❌ | ✅ | ✅ | ❌ |
| See matched donors' answers for their hospital's requests | ❌ | ✅ | ✅ | ❌ |
| See a donor's name and phone after that donor accepts | ❌ | ✅ | ✅ | ❌ |
| Mark a donor as donated, mark a request fulfilled | ❌ | ✅ | ✅ | ❌ |
| Cancel a request | ❌ | ✅ | ❌ | ❌ |
| Keep a donor profile and switch availability on or off | ❌ | ❌ | ❌ | ✅ |
| See matched requests, accept or decline them | ❌ | ❌ | ❌ | ✅ |
| See their own donation history | ❌ | ❌ | ❌ | ✅ |

Hospital users only ever see their own hospital's requests. Donors never see other donors. The platform administrator never sees donor phone numbers or requests.

## Architecture

```mermaid
flowchart TB
    user(["Browser"])

    subgraph azure["Azure"]
        swa["Static Web Apps<br/>React frontend"]
        api["Container Apps<br/>Spring Boot API"]
        db[("PostgreSQL<br/>Flexible Server")]
    end

    iam["Choreo IAM<br/>accounts, sign-in and roles"]

    user -- "loads the app" --> swa
    user -- "signs in" --> iam
    user -- "API calls with access token" --> api
    api -- "reads and writes" --> db
    api -- "signing keys, role changes" --> iam
```

- **Frontend:** a React single-page app served by Azure Static Web Apps. It talks to Choreo IAM for sign-in and to the API for data.
- **API:** a Spring Boot service in Azure Container Apps. It scales to zero when idle, so the first request after a quiet period can take up to a minute; the app shows a "starting up" message while it waits.
- **Database:** Azure Database for PostgreSQL. Flyway migrations create and update the schema when the API starts.
- **Identity:** Choreo IAM stores accounts and passwords, and puts each user's roles in their access token. BloodLink keeps only a copy of the profile it needs.

## Sign-in and authorisation

```mermaid
sequenceDiagram
    autonumber
    actor U as User
    participant F as React app
    participant I as Choreo IAM
    participant A as BloodLink API
    participant D as PostgreSQL

    U->>F: Click "Sign in"
    F->>I: Redirect with authorisation request and PKCE challenge
    U->>I: Enter username and password
    I->>F: Redirect back with an authorisation code
    F->>I: Exchange the code and PKCE verifier for tokens
    I-->>F: ID token and access token with roles
    F->>A: API request with "Authorization: Bearer" access token
    A->>I: Fetch signing keys (cached)
    A->>A: Check signature, issuer, audience and expiry,<br/>map roles to permissions
    A->>D: Create or update the user's record
    A-->>F: Data allowed for that role
```

- **PKCE** (Proof Key for Code Exchange) lets a browser app sign in safely without a client secret.
- The API is an OAuth2 resource server: every request needs a valid access token, and each endpoint checks the caller's role.
- **Giving a hospital role:** when an administrator adds someone by email, the API asks Choreo IAM to assign the role, using its own machine-to-machine credentials. The person gets the new access the next time they sign in. Taking a role away works at once: admin-only actions also check the role saved in BloodLink, so an older token can't keep admin rights. Only accounts whose email Choreo IAM has verified can be given a hospital role, so nobody can claim a role by signing up with someone else's email.

## Tech stack

| Layer | Choice |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Web, Spring Security (OAuth2 resource server), Spring Data JPA, Bean Validation, Flyway, Maven |
| Database | PostgreSQL 17 |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS, React Router, ThunderID React SDK |
| Identity | Choreo IAM: OpenID Connect sign-in with PKCE, roles in the access token |
| Testing | JUnit 5, Spring Boot Test, MockMvc, Testcontainers |
| Hosting | Azure Static Web Apps, Azure Container Apps, Azure Database for PostgreSQL |
| CI/CD | GitHub Actions, GitHub Container Registry, CodeQL |

## Project structure

```
bloodlink/
├── backend/                        Spring Boot API
│   ├── src/main/java/com/bloodlink/
│   │   ├── auth/                   Token checks, roles, Choreo IAM role changes
│   │   ├── donor/                  Donor profiles and availability
│   │   ├── hospital/               Hospitals and their members
│   │   ├── matching/               Blood compatibility and donor matching
│   │   ├── request/                Blood requests, donor answers, donations
│   │   └── user/                   Signed-in users
│   ├── src/main/resources/db/migration/   Flyway migrations
│   └── Dockerfile
├── frontend/                       React app
│   ├── src/pages/                  One file per page
│   ├── src/components/             Shared building blocks
│   └── public/staticwebapp.config.json    Routing and security headers
├── .github/
│   ├── screenshots/                Images used in this README
│   └── workflows/                  CI and deployment
├── docker-compose.yml              Local PostgreSQL
└── .env.example                    Configuration template
```

## Running locally

**Prerequisites:** Java 21, Node 22, Docker, and a Choreo IAM organisation with a single-page application registered.

1. Copy the configuration template and fill in your own values:

   ```sh
   cp .env.example .env
   ```

   To add hospital staff from BloodLink, also create a machine-to-machine application in Choreo IAM that can manage roles, and put its client ID and secret in `IAM_ADMIN_CLIENT_ID` and `IAM_ADMIN_CLIENT_SECRET`. Turn on email verification in the sign-up flow and include the `email_verified` attribute in the access token, or no one can be given a hospital role.

2. Start PostgreSQL:

   ```sh
   docker compose up -d
   ```

3. Start the backend on http://localhost:8080:

   ```sh
   cd backend
   ./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
   ```

4. Start the frontend on http://localhost:5173:

   ```sh
   cd frontend
   npm install
   npm run dev
   ```

### Configuration

| Variable | Used by | Purpose |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Backend, Docker | PostgreSQL connection |
| `IAM_BASE_URL`, `IAM_CLIENT_ID` | Backend | Choreo IAM organisation and the app's client ID, used to check tokens |
| `IAM_ADMIN_CLIENT_ID`, `IAM_ADMIN_CLIENT_SECRET` | Backend | Machine-to-machine app that gives and takes hospital roles |
| `FRONTEND_ORIGIN` | Backend | The only origin allowed to call the API from a browser (CORS) |
| `VITE_IAM_BASE_URL`, `VITE_IAM_CLIENT_ID`, `VITE_IAM_APPLICATION_ID` | Frontend | Sign-in settings |
| `VITE_API_BASE_URL` | Frontend | Address of the API |
| `VITE_CONTACT_EMAIL`, `VITE_CONTACT_PHONE` | Frontend | Contact details for hospitals that want to join; leave one empty to hide it |

## Testing

The backend tests run against a real PostgreSQL database that Testcontainers starts in Docker, so Docker must be running:

```sh
cd backend
./mvnw verify
```

They cover the matching rules, every role's permissions, contact details staying hidden until a donor accepts, the request lifecycle and validation errors.

The frontend is checked with a linter and a type-checked production build:

```sh
cd frontend
npm run lint
npm run build
```

Every pull request runs these checks in GitHub Actions, along with a Docker image build, a dependency review and CodeQL code scanning.

## Deployment

Every push to `main` deploys automatically through [`.github/workflows/deploy.yml`](.github/workflows/deploy.yml):

```mermaid
flowchart LR
    push(["Push to main"]) --> actions["GitHub Actions"]
    actions -- "Docker image" --> ghcr["GitHub Container Registry"]
    ghcr -- "new revision" --> api["Azure Container Apps"]
    actions -- "React build" --> swa["Azure Static Web Apps"]
```

1. **Backend:** builds the Docker image, pushes it to GitHub Container Registry tagged with the commit, and points the Azure Container App at the new image.
2. **Frontend:** builds the React app with the production settings and uploads it to Azure Static Web Apps.

GitHub Actions signs in to Azure with OpenID Connect federation, so no Azure password or key is stored in GitHub. The deployment identity can only update the one container app.

| Azure resource | Purpose |
|---|---|
| Static Web Apps (Free) | Hosts the React app, with routing for deep links and security headers |
| Container Apps | Runs the API; scales from 0 to 1 replica |
| Database for PostgreSQL Flexible Server (Burstable B1ms) | Stores the data, with 7-day backups |
| Log Analytics | Collects the API's logs |

Secrets such as the database password and the machine-to-machine client secret live only in Container Apps secrets.
