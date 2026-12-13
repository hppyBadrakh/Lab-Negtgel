# Class Diagram: Car Domain (Машин)

Java эх код: `car-domain/src/main/java/mn/edu/num/sad/car/`. Диаграмм нь кодтой 1:1 тохирно.

```mermaid
classDiagram
    direction LR

    class Drivable {
        <<interface>>
        +start() void
        +stop() void
    }

    class Vehicle {
        <<abstract>>
        -String vin
        -String brand
        -int year
        +getAge() int
    }

    class Car {
        -Engine engine
        -Map~WheelPosition,Wheel~ wheels
        -Driver driver
        -int mileageKm
        -double fuelLevelLiters
        +drive(int km) void
        +refuel(FuelStation station, double liters) long
    }

    class Engine {
        -String engineNumber
        -int horsepower
        -FuelType fuelType
        -boolean running
        +start() void
        +stop() void
    }

    class Wheel {
        -WheelPosition position
        -int sizeInch
        -double pressureBar
        +inflate(double targetBar) void
    }

    class Driver {
        -String licenseNumber
        -String name
        +drive(Car car) void
    }

    class Garage {
        -String name
        -int capacity
        -List~Car~ cars
        +park(Car car) boolean
        +release(Car car) boolean
    }

    class FuelStation {
        -String name
        -FuelType fuelType
        -long pricePerLiterMnt
        +fill(double liters) long
    }

    class FuelType {
        <<enumeration>>
        GASOLINE
        DIESEL
        HYBRID
        ELECTRIC
    }

    Vehicle <|-- Car : inheritance
    Drivable <|.. Car : realization
    Car "1" *-- "1" Engine : has
    Car "1" *-- "4" Wheel : has
    Car "0..*" --> "0..1" Driver : driven by
    Garage "1" o-- "0..*" Car : parks
    Car ..> FuelStation : refuels at
    Engine --> FuelType : uses
```

![Class Diagram: Car Domain (Машин)](img/01-class-diagram.png)
