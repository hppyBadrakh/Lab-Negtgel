# [Assigned Enterprise Domain Title] — Architectural Capstone

> **Student Name:** [Your Full Name]  
> **Student ID:** [Your Student ID]  
> **Assigned Domain ID & Name:** [e.g. 02 - Ride-Hailing & Fleet Dispatch]  
> **Branch:** `spike/[your-topic-slug]`

---

## 1. Problem Statement & "Before" Anti-Pattern
[Describe the realistic enterprise failure mode or design smell that necessitates your architecture.
Explain specifically how naive, non-architected code fails under load or maintenance.]

## 2. The "After" Architectural Solution
[Explain how the six architectural pillars (DDD, Hexagonal, GoF Patterns, Spring Boot 3 REST with OpenAPI 3.0,
Resilience4j, and ISO 25010 Quality Tactics) solve the problem.]

## 3. How to Run & Verify
```bash
# 1. Compile and run automated test suite (Unit, MockMvc, and ArchUnit fitness tests)
mvn clean verify

# 2. Run the application locally
mvn spring-boot:run

# 3. Explore interactive OpenAPI 3.0 / Swagger UI documentation
# Open your browser at: http://localhost:8080/swagger-ui.html

# 4. Build Docker container image
docker build -t architectural-capstone:1.0.0 .
```

## 4. Architectural Artifacts Index
- **Strategic Bounded Contexts:** [`docs/contexts.md`](docs/contexts.md)
- **arc42 Architecture Documentation:** [`docs/arc42/architecture-documentation.md`](docs/arc42/architecture-documentation.md)
- **C4 Architecture Diagrams:** [`docs/c4/component-diagram.mmd`](docs/c4/component-diagram.mmd)
- **Architecture Decision Records:**
  - [`docs/adr/0001-architectural-style.md`](docs/adr/0001-architectural-style.md)
  - [`docs/adr/0002-data-isolation.md`](docs/adr/0002-data-isolation.md)
  - [`docs/adr/0003-resilience-strategy.md`](docs/adr/0003-resilience-strategy.md)
- **ISO 25010 Quality Scenario:** [`docs/quality-scenario.md`](docs/quality-scenario.md)
