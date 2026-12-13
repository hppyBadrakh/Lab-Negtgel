# ADR-[XXXX]: [Short Title <= 5 words]

## Status
[Draft | Proposed | Accepted | Superseded by ADR-YYYY]

## Context
[Describe the concrete system symptoms, business drivers, and technical constraints.
Avoid generic textbook quotes. Why does the current approach fail? What is the specific symptom?]

## Decision
[State the exact architectural decision and how it will be implemented in code.
Which pattern, boundary, or style is adopted? Which component owns the responsibility?]

## Consequences

### Positive Consequences
- [Positive consequence 1: e.g. Sub-millisecond pure unit tests without Spring context]
- [Positive consequence 2: e.g. Eliminates thread pool exhaustion during third-party outages]
- [Positive consequence 3: e.g. Machine-readable, browsable OpenAPI 3.0 contract]

### Operational Costs Accepted (MANDATORY: AT LEAST TWO)
> ⚠️ **IMPORTANT GRADING REQUIREMENT:** Every architectural decision carries operational penalties.
> Claiming "zero disadvantages" or "no drawbacks" will immediately deduct 2 points.
1. **[Operational Cost 1]:** [e.g. Memory footprint, GC pressure, serialization overhead, or mapping code volume]
2. **[Operational Cost 2]:** [e.g. Eventual consistency risks, distributed tracing complexity, or increased call stack depth]

## Rejected Alternatives
- **[Rejected Alternative 1 - e.g. Classical 3-Tier Layered Architecture with JPA in Domain]:**
  [Explain specifically why this alternative was evaluated and why it was rejected based on system symptoms].
