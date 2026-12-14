# Lab Negtgel — ICSI304 Software Architecture & Design

**Student:** Khurel-Ochir Badrakh (24b1num2302) · National University of Mongolia · Winter 2026/2027

All laboratory work and the end-of-term self-study capstone for ICSI304, collected in one repository.

| Folder | Topic | Main contents |
|---|---|---|
| [`Lab1`](Lab1) | Vision & requirements | `sad-lab1-submission`: BAGSH peer-tutoring exchange (vision, requirements, Maven skeleton) |
| [`Lab2`](Lab2) | OOP modelling: car simulator | `car-simulator` (inheritance, abstraction), report `.docx` / `.pptx` |
| [`Lab3`](Lab3) | UML modelling (Week 3) | `icsi304-week3-models`: class / sequence diagrams in Mermaid, `car-domain` code |
| [`Lab4`](Lab4) | GoF creational patterns | `ecommerce-patterns` (branch `m3-creational`) |
| [`Lab 5-12`](Lab%205-12) | Structural patterns → DDD hexagon → distributed slice → quality, resilience, arc42/ADRs/ATAM | `ecommerce-structures-starter` (branch `m8-architecture-doc`), Lab 12 report and `lab12_evidence` screenshots |
| [`starter-template`](starter-template) | **Self-study capstone: Smart Logistics & Parcel Freight** | [`starter-template/starter-template`](starter-template/starter-template), a Spring Boot 3 hexagonal service with DDD, C4, arc42, 3 ADRs, Resilience4j, STRIDE, Docker and CI. See its [README](starter-template/starter-template/README.md) |

## Building the Java projects
Each project is self-contained. From its folder:

```bash
./mvnw clean verify      # where a Maven wrapper exists (Lab 5-12, capstone)
mvn clean verify         # otherwise
```

Build outputs (`target/`) are not committed.

The capstone is built and tested on every push by GitHub Actions: [`.github/workflows/capstone-ci.yml`](.github/workflows/capstone-ci.yml)
(tests, ArchUnit, OpenAPI contract drift check, Docker image build and smoke test).

## History
The Git history of the Lab4 (`m3-creational`), Lab 5-12 (`m8-architecture-doc`) and capstone
(`spike/smart-logistics-parcel-freight`) projects was imported with `git subtree`, so their original commits are kept
under their folders. Other branches of Lab4 and Lab5 are in the separate `Lab4` / `Lab5` repositories.
