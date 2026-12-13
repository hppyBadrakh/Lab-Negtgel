# ISO 25010 Quality Attribute Scenario: [Primary Quality Characteristic]

| Dimension | Specification & Metric |
|---|---|
| **Source** | [Where stimulus originates - e.g. External third-party payment gateway, external IoT sensor stream] |
| **Stimulus** | [Event reaching system - e.g. Gateway latency spikes to 10s, 500 concurrent checkout requests/sec] |
| **Environment** | [System operational conditions - e.g. Peak morning rush hour, degraded mode] |
| **Artifact** | [Subsystem under test - e.g. OrderProcessingSubsystem, PaymentPort, Resilience4j Circuit Breaker] |
| **Response** | [Required architectural response - e.g. Trip circuit to OPEN, short-circuit remote calls, execute fallback] |
| **Response Measure** | [Quantifiable threshold - e.g. 100% of fallback calls return in < 5ms, zero worker threads blocked] |
