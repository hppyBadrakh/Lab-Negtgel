# Car Simulator - ICSI304 Software Architecture & Design assignment

A Java 21 console program that simulates cars (Sedan, SportsCar, SUV, ElectricCar,
PickupTruck) with engines, fuel tanks / batteries, driving modes and a live dashboard.
Built to demonstrate OOP (inheritance, abstraction, encapsulation, polymorphism,
interfaces), SOLID and GoF design patterns.

## Run

```bash
./mvnw clean verify      # or: mvn clean verify   -> compiles + runs 25 JUnit 5 tests
java -jar target/car-simulator-1.0.0.jar --demo   # scripted demo for the presentation
java -jar target/car-simulator-1.0.0.jar          # interactive menu
```

Requires JDK 21. Sample demo output: `docs/demo-output.txt`.

## Architecture - layered monolith (see `docs/adr/ADR-0001-layered-architecture.md`)

| Layer | Package | Responsibility |
|---|---|---|
| Presentation | `presentation` | `Main` (composition root), `ConsoleMenu`, `DemoScenario` |
| Application | `application` | `GarageService`, `TripSimulator`, `TripReport`, `CarRepository` (interface) |
| Domain | `domain.*` | `Car` hierarchy, `Engine`, `EnergyStorage`, `DrivingMode`, events, exceptions |
| Infrastructure | `infrastructure` | `InMemoryCarRepository`, `ConsoleDashboard`, `EventLog` |

## Where each concept lives

| Concept | Example in code |
|---|---|
| Inheritance | `Car` -> `Sedan`, `SportsCar`, `Suv`, `ElectricCar`, `PickupTruck`; `AbstractEngine` -> 3 engines; `EnergyStorage` -> `FuelTank`, `Battery` |
| Abstraction | abstract `Car`, `AbstractEngine`, `EnergyStorage`; interfaces `Engine`, `DrivingMode` |
| Encapsulation | private fields, no setters for speed/level; `accelerate()` clamps to `maxSpeed()`; package-private constructors -> cars only via `CarBuilder` |
| Polymorphism | `describe()`, `startSound()`, `refillVerb()`, `extraConsumptionFactor()` overridden; `List<Car>` loops |
| Interfaces / ISP | `Drivable`, `Convertible` (only SportsCar), `CargoCarrier` (only PickupTruck) |
| Composition | `Car` has-an `Engine`; `Engine` owns an `EnergyStorage` |
| Strategy | `DrivingMode` - `EcoMode`, `NormalMode`, `SportMode` |
| Observer | `CarEventListener` - `ConsoleDashboard`, `EventLog` |
| Builder | `CarBuilder` |
| Factory Method | `CarType` enum creates the right subclass + default engine |
| Template Method | `Car.accelerate()` / `drive()` (final) call subclass hooks |
| Repository + DIP | `CarRepository` interface, `InMemoryCarRepository` implementation |

## Diagrams
Mermaid sources + PNGs in `docs/diagrams/`: class diagram, layered architecture,
trip sequence diagram, C4 L1 context, C4 L2 container.

```mermaid
classDiagram
    Drivable <|.. Car
    Car <|-- Sedan
    Car <|-- SportsCar
    Car <|-- Suv
    Car <|-- ElectricCar
    Car <|-- PickupTruck
    Convertible <|.. SportsCar
    CargoCarrier <|.. PickupTruck
    Car *-- Engine
    Car o-- DrivingMode
    Car o-- CarEventListener
    Engine <|.. AbstractEngine
    AbstractEngine *-- EnergyStorage
    EnergyStorage <|-- FuelTank
    EnergyStorage <|-- Battery
```
