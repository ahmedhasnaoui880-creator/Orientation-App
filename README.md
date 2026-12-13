# Mostakbli

Tunisian Opportunity Orientation Platform.

Mini-project — Software Design and Architecture (HIDE), Dr. Rihab Bouslama and Dr. Chaima Chaieb.
Team of 7 · Waterfall · Java 25 / Spring Boot 4.2.0 · **Deadline: Tue 8 Dec 2026 (we submit Mon 7 Dec evening) · Presentation: Wed 9 Dec 14:30**

Students enter a profile and bac grades; the platform computes the national **Score FG** and recommends only the
universities, trainings and scholarships they are eligible for, ranked by fit, with the reasons shown.
Rules, coefficients and cut-offs are **data**, not code (NFR-6).

## Run

Requirements: **JDK 25 (LTS)**, Maven 3.9+.

```bash
mvn spring-boot:run
```

Open <http://localhost:8080>. Seed data loads automatically on first start (`config/SeedDataLoader`).
Database: H2 file in `./data/` (PostgreSQL possible by overriding `spring.datasource.*`).

| Role | Email | Password |
|------|-------|----------|
| Student | student@demo.tn | student123 |
| Admin | admin@demo.tn | admin123 |

Tests: `mvn test`

## Architecture
3-tier layered client-server (Thymeleaf browser tier / Spring Boot controllers → services → repositories / relational DB).
Package-per-module under `src/main/java/tn/hide/orientation/`:

| Package | Owner | Content |
|---|---|---|
| `accounts` | M2 | User, Student, Admin, AuthService, login/register |
| `profiles` | M3 | StudentProfile, ProfileSnapshot, ProfileService |
| `scoring` | M4 | Score FG calculator, BacSection, Subject, coefficients |
| `catalog` | M5 | Opportunity hierarchy, rules, admin management |
| `matching` | M6 | Strategy evaluators, factory, checker, scorer, facade |
| `engagement` | M7 | Wish list (+ UI/layout) |
| `config` | M1 | Security, seed loader |

Design patterns implemented: **Strategy** (`RuleEvaluator`), **Factory** (`EvaluatorFactory`), **Facade** (`MatchingService`).

## Team workflow
- One branch per task (`feat/<module>-<topic>`), short review by another member, **main always runs**.
- Daily 15-min meeting (done / next / blocked). Code freeze **Sun 6 Dec noon**.
- Names are decided in the diagrams first, then copied exactly into code and report.
- See `docs/` for the deliverables tracker (`docs/README.md`), schedule, interface contracts and report skeleton.

## Status
Skeleton committed by M1. Open TODOs: real seed data (M4, M5), controllers/screens per module, fit-score tuning (M6),
diagrams in `docs/diagrams/`.
