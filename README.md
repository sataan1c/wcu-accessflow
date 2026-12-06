# AccessFlow

**Team 01 · Western Caspian University · Fall 2026**
Instructor: Elvin Qurbanov

## About

At most universities, people get access to internal systems through a chat
message to an administrator, and a year later nobody remembers who has what.
AccessFlow gives this a clear process. You request access to a specific system
and level, the reviewer of that system approves or rejects it, the access ends
on the date you asked for, and the app records every step.

Moodle, Library portal and Lab servers in the catalog are sample systems.
AccessFlow does not connect to them: it keeps each access right as a record in
its own database.

### Roles

- **Applicant**: requests access in their own name and sees their own requests and access.
- **Reviewer**: decides on requests for the systems assigned to them. A reviewer can
  submit requests too, but cannot decide on their own.
- **Administrator**: manages the system catalog, sees all requests and access, and can
  suspend access.

Anyone who signs up through the registration page becomes an applicant.

### Features

1. **System catalog.** The administrator manages systems, their access levels and
   reviewers. A system with requests can be archived but not deleted, and an archived
   system accepts no new requests.
2. **Request form.** You choose a system, a level, a justification and an end date
   1–30 days from today. You can edit or delete a draft; once you submit it, its
   content stays fixed.
3. **Submit and cancel.** The app rejects a new request if you already have a pending
   request or active access for that system. You can cancel your request until someone
   decides on it.
4. **Decisions.** Only a reviewer of the system can approve a request or reject it with
   a reason. The app refuses to approve a decided request, an expired one or one for an
   archived system.
5. **Access records.** Approval creates one grant per request, and a second click
   cannot add another. Access ends after the end date, and the administrator can
   suspend it with a reason.
6. **Personal pages and history.** The app stores every submission, decision,
   cancellation and suspension with its author, time and reason.
7. **Search and filters.** Search by request number or user, filter by system, status
   and date. The list and direct links follow the same access rules.
8. **Report and CSV.** The report counts pending requests and active access within
   what you may see, and exports the filtered requests to CSV.

### Pages

| Page | Address | Who |
|---|---|---|
| Sign in / sign up | `/login`, `/register` | everyone |
| System catalog | `/systems` | signed-in users |
| New request | `/requests/new?systemId=…` | signed-in users |
| My requests and access | `/requests/my` | signed-in users |
| Request details and history | `/requests/{id}` | author, reviewer of the system, admin |
| All requests with search and filters | `/requests` | reviewer, admin |
| Report and CSV export | `/report`, `/report/csv` | signed-in users (own scope) |
| Review panel | `/review` | reviewer |
| Catalog management | `/admin/systems` | admin |
| Access grants and suspension | `/admin/grants` | admin |

## Technologies

- Java 25
- Spring Boot 4.1.2: Spring MVC, Spring Security, Spring Data JPA (Hibernate), Validation
- Thymeleaf with Spring Security extras for server-rendered pages
- H2 database in file mode
- Maven through the included Maven Wrapper

`pom.xml` lists the exact library versions. The interface is in English.

## Getting started

Install **JDK 25**. You don't need Maven: the project includes the Maven Wrapper,
which downloads the dependencies on the first run.

Start the app from the project folder:

```bash
./mvnw spring-boot:run        # macOS / Linux
mvnw.cmd spring-boot:run      # Windows
```

Open http://localhost:8080. Press `Ctrl + C` to stop the app.

Run the automated tests with `./mvnw test` (Windows: `mvnw.cmd test`).

## Database

- **Creation.** On startup Hibernate builds the tables from the JPA entities
  (`spring.jpa.hibernate.ddl-auto=update`). [`docs/schema.sql`](docs/schema.sql)
  holds the same structure as an SQL script: 7 tables with primary keys, foreign keys
  and unique constraints.
- **Demo data.** On the first run `config/DataLoader` adds 6 users, 3 systems with
  6 access levels, 10 requests in different statuses and 3 grants, one of them expired.
- **Storage.** H2 keeps the database in the `data` folder, so your data survives restarts.
- **Fresh start.** Stop the app, delete the `data` folder and start it again. The app
  creates the database and the demo data from scratch.

The [ER diagram](docs/er-diagram.png) shows the tables and their relations.

## Demo accounts

Every demo account uses the password **`demo123`**.

| Username | Role | Notes |
|---|---|---|
| `admin` | Administrator | Manages the catalog, sees all requests, suspends access |
| `reviewer1` | Reviewer | Reviewer of Moodle and Library portal |
| `reviewer2` | Reviewer | Reviewer of Lab servers |
| `user1` | Applicant | Has approved, pending, rejected and draft requests |
| `user2` | Applicant | Has approved, pending and cancelled requests |
| `user3` | Applicant | Has pending requests and one expired access |

## Security notes

- Spring Security hashes passwords with BCrypt, and the database stores only the hash.
- The app reaches the database through JPA repositories and parameterized queries
  (`@Param`). No query is built by joining strings.
- Spring Security puts a CSRF token in every form.
- Thymeleaf escapes user input on output.
- The server checks permissions for lists, direct links, the report and the CSV export.
  Hiding a button is never the only protection.
- The sign-up form cannot create administrators or reviewers.
- The CSV export leaves out justifications and rejection reasons. It adds `'` before
  any value that starts with `=`, `+`, `-` or `@`, which stops CSV injection.

## Testing

[`docs/test-cases.md`](docs/test-cases.md) lists 11 test scenarios with
preconditions, steps, expected and actual results. They cover the four acceptance
scenarios from the assignment, the report, the CSV export and the access rules. All
11 pass; T1 found a bug in the request form, which we fixed in `52e573c`.

## Team and contributions

### Rasul Huseynzade: backend, business rules, integration

- Set up the project, sign-in and registration, roles and the Spring Security configuration.
- Built the domain model and repositories: systems, access levels, reviewers, requests,
  grants and history.
- Wrote the business rules in the service layer: drafts, submission, cancellation,
  approval and rejection, one grant per request, expiry, suspension and history records.
- Built the access suspension page for the administrator.
- Added the request list with search, filters and role-based visibility
  (`RequestService.search`), which the report and the CSV export reuse.
- Prepared the demo data and the README, ran the acceptance scenarios T1–T4 and fixed
  the form error they found.

Main commits: `2ac3c76`, `58dbf01`, `5885163`, `6c8ff62`, `9e70515`, `f5cd21a`,
`cf59059`, `6148a05`, `af57886`, `0c3fb37`, `6ba993b`, `cf531da`, `52e573c`.

### Əbdül Zeynalov: database, report, access checks

- Designed the database, drew the ER diagram and generated `docs/schema.sql`.
- Wrote the permission-aware count of active access (`AccessGrantRepository.countActiveVisibleTo`).
- Built `ReportService`, the `/report` page, the "Report" menu link and the CSV export
  with CSV-injection protection.
- Tested the report numbers for each role, the expired-access rule, filter and CSV
  consistency, private data in the export and the CSV-injection protection (T5–T11).

Commits: `854dc05`, `21adfee`, `89eeeed`, `ef28008`, `e91b792`, `d82c6f7`, `3d66e21`.
Committed under Rasul's name: `4d312fa` (final ER diagram).

### Mehriban Orucova: frontend and integration

- Drew the screen sketches for the main pages.
- Built the pages and their controllers: systems catalog, request form, my requests,
  request details, the reviewer decision panel and the administrator's catalog
  management.
- Made the site stylesheet in a dark theme that follows the sketches.
- Built the search and filter form as a reusable fragment (`filters.html`) for the
  request list and the report page, and styled the filter form, the report cards and
  the phone layout.
- Tested the filters as administrator and reviewer, and the phone view.

Commits: `e9bf1a9`, `bed4572`.
Committed under Rasul's name: `ead6a52` (catalog and request pages), `ddaddd4`
(decision panel), `becefe0` (catalog management), `b76ac39` and `02a0857` (stylesheet).

The whole team did the integration and the final check.

**A note on the commit history.** Mehriban and Əbdül did part of their work on Rasul's
laptop, so a few of their commits carry Rasul's name. The lists above name the real
author of each commit. GitHub shows the author's own name on every commit they made
under it.

## Progress

**Week 1 (9–15 November).** Project setup, registration and sign-in with roles and
hashed passwords, database design and ER diagram, screen sketches.

**Weeks 2–3 (16–29 November).** Domain entities and repositories, catalog, request
and review services with the business rules, systems catalog, request form, my
requests, request details, review panel, administration pages, access suspension,
stylesheet and demo requests. We committed most of this work on 28–29 November.

**Week 4 (30 November – 6 December).** Request list with search, filters and
role-based visibility, filter form, report page with counts and CSV export, database
schema script, test scenarios, README and final report.

## Known limitations

- The app runs on your own computer. It has no hosting and sends no email notifications.
- The CSV export uses commas. If your Excel uses a semicolon list separator (for
  example, with Azerbaijani or Russian regional settings), a double-click opens the
  file in one column. Open it through **Data → From Text/CSV** instead.
- The app checks expiry when you open a page. No background job updates records at midnight.

## Documentation

- [ER diagram](docs/er-diagram.png): database tables and their relations.
- [Database schema](docs/schema.sql): SQL script with all tables and constraints.
- [Test cases](docs/test-cases.md): test scenarios and results.
- Screen sketches we drew before building the pages:
  [sign in](docs/screen-1-sign-in.png),
  [systems](docs/screen-2-systems.png),
  [new request](docs/screen-3-request-form.png),
  [my requests](docs/screen-4-my-requests.png),
  [request details](docs/screen-5-request-details.png),
  [review panel](docs/screen-6-review-panel.png),
  [report](docs/screen-7-report.png).

## Code layout

The code follows the usual Spring layers, one package each under
`src/main/java/az/wcu/accessflow`:

- `web`: controllers and form classes. They receive requests and choose a page.
- `service`: business rules, such as who may approve which request.
- `repository`: database access through Spring Data JPA.
- `domain`: entities that map to database tables, and the user roles.
- `config`: security rules and demo data.

Templates live in `src/main/resources/templates`, styles in
`src/main/resources/static/css` and documentation in `docs`.
