# Strategic Domain-Driven Design: Bounded Contexts & Glossary

## 1. Identified Bounded Contexts

1. **[Core Bounded Context - e.g. Ride Management / Order Core]:**
   - *Role:* Primary revenue-generating core domain logic.
   - *Data Ownership:* Dedicated database schema (`[domain]_core_db`).
2. **[Supporting Bounded Context - e.g. Driver Dispatch / Catalog]:**
   - *Role:* Supporting business capabilities.
3. **[Generic Bounded Context - e.g. Payment Gateway / Billing]:**
   - *Role:* Commodity integration with third-party partners.

## 2. Context Map Diagram

```mermaid
graph LR
    Core["Core Bounded Context"] -->|"Upstream / Downstream (Customer-Supplier)"| Supporting["Supporting Context"]
    Core -->|"Downstream (ACL - Anti-Corruption Layer)"| Generic["Generic Payment Context"]
```

## 3. Ubiquitous Language Glossary

- **[Aggregate Root Name]:** [Rigorous business definition and lifecycle invariants].
- **[Value Object Name]:** [Immutable value object definition and validation rules].
- **[Domain Event Name]:** [State change event published to decoupled listeners].
