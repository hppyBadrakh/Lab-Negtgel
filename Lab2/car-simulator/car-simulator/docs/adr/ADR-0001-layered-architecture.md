# ADR-0001: Use a layered (N-tier) monolith for the Car Simulator

- Status: Accepted
- Date: 2026-09-27

## Context
The Car Simulator is a single-user Java 21 console program built for a course assignment.
It must clearly show OOP concepts (inheritance, abstraction, encapsulation, polymorphism,
interfaces) and SOLID. It runs on one machine, has no network, no concurrent users and no
persistent database. The code must be easy to explain in a 10-minute presentation and easy
to extend (new car types, engines, driving modes).

Options considered: (1) one big class / "code-first", (2) layered monolith,
(3) hexagonal (ports & adapters), (4) microservices, (5) event-driven architecture.

## Decision
Use a **layered monolith** with four layers - Presentation -> Application -> Domain,
plus Infrastructure that implements interfaces owned by the inner layers
(`CarRepository`, `CarEventListener`). Dependencies are wired by hand in `Main`
(composition root). Inside the domain we use Strategy, Observer, Builder, Factory Method
and Template Method.

## Consequences
+ Clear separation of concerns; each layer has one reason to change (SRP at package level).
+ Domain is pure Java with no I/O - easy to unit-test (25 JUnit 5 tests).
+ Storage/UI can be swapped (e.g. JDBC repository, Spring Boot REST controller) without
  touching domain code, thanks to Dependency Inversion - a step towards hexagonal architecture.
- Slightly more classes than a single-file program.
- Microservices / event-driven were rejected: no scalability or distribution requirement
  (YAGNI) - they would add network, deployment and consistency complexity for no benefit.
