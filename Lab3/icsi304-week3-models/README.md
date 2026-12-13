# ICSI304 — 7 хоног 3: Загварчлалын жишээ (Машин + SiSi)

Ангид тайлбарласан жишээн дээр үндэслэсэн reference deliverables.

| Диаграмм | Жишээ домэйн | Mermaid эх код | Зураг |
|---|---|---|---|
| Class | Машин (Car) | `docs/models/src/01-class-diagram.mmd` | `docs/models/img/01-class-diagram.png/.svg` |
| Sequence | SiSi — хуваарь сонгох | `docs/models/src/02-sequence-select-schedule.mmd` | `docs/models/img/02-…png/.svg` |
| C4 L1 Context | SiSi | `docs/models/src/03-c4-context.mmd` (+ `.render.mmd`) | `docs/models/img/03-…png/.svg` |
| C4 L2 Container | SiSi | `docs/models/src/04-c4-containers.mmd` (+ `.render.mmd`) | `docs/models/img/04-…png/.svg` |

`docs/models/0X-*.md` — GitLab дээр шууд харагдах deliverable файлууд (Mermaid блок + зураг).

## Java загвар (`car-domain/`)

```bash
cd car-domain
mvn test          # 8 JUnit 5 тест — харилцаа бүрийг шалгана
mvn compile exec:java   # CarDemo-г ажиллуулна
```

| UML харилцаа | Mermaid | Java код дахь илрэл |
|---|---|---|
| Inheritance | `Vehicle <\|-- Car` | `class Car extends Vehicle` |
| Realization | `Drivable <\|.. Car` | `class Car implements Drivable` |
| Composition | `Car *-- Engine`, `Car *-- Wheel` | Car конструктор дотор `new Engine(...)`, `new Wheel(...)` |
| Aggregation | `Garage o-- Car` | `Garage.park(Car)` — гаднаас ирсэн машиныг жагсаалтад хадгална |
| Association | `Car --> Driver` | `private Driver driver;` талбар |
| Dependency | `Car ..> FuelStation` | `refuel(FuelStation station, …)` — зөвхөн параметр |

## Зураг дахин үүсгэх

```bash
npm i -g @mermaid-js/mermaid-cli
./docs/models/render.sh
```

> SiSi-ийн container бүтэц (сервисүүд, технологи) нь сургалтын зорилгоор таамагласан загвар бөгөөд МУИС-ийн бодит дотоод архитектурыг илэрхийлэхгүй.
