# C4 Model - Level 2: Containers (SiSi)

Зураг (png/svg) нь ижил агуулгатай `src/04-c4-containers.render.mmd` flowchart хувилбараас үүссэн.

```mermaid
C4Container
    title Container Diagram - SiSi

    Person(student, "Student / Оюутан", "Registers for courses")
    Person(staff, "Teacher & Registrar", "Grades, curricula, semesters")

    System_Ext(sso, "NUM SSO", "Identity provider")
    System_Ext(bank, "Bank Payment Gateway", "QPay / bank")
    System_Ext(notify, "Email & SMS Gateway", "Notifications")

    System_Boundary(sisiBoundary, "SiSi") {
        Container(web, "SiSi Web App", "React / TypeScript", "Student & staff portal: registration, schedule, grades UI")
        Container(gateway, "API Gateway", "Spring Cloud Gateway", "Routing, JWT validation, rate limiting during registration peaks")
        Container(reg, "Registration Service", "Spring Boot / Java 21", "Schedule selection, seat locking, enrolment rules")
        Container(curr, "Curriculum Service", "Spring Boot / Java 21", "Programmes, prerequisites, credit limits")
        Container(grade, "Grade & Billing Service", "Spring Boot / Java 21", "Grades, GPA, tuition invoices")
        ContainerDb(db, "SiSi Database", "PostgreSQL 16", "Students, sections, enrolments, grades, invoices")
        ContainerDb(cache, "Session & Seat Cache", "Redis 7", "Sessions and hot seat counters")
        ContainerQueue(broker, "Message Broker", "RabbitMQ", "EnrollmentCreated, GradePublished events")
        Container(worker, "Notification Worker", "Node.js", "Consumes events and sends email/SMS")
    }

    Rel(student, web, "Uses", "HTTPS")
    Rel(staff, web, "Uses", "HTTPS")
    Rel(web, gateway, "Calls API", "JSON/HTTPS")
    Rel(gateway, sso, "Validates tokens with", "OIDC")
    Rel(gateway, reg, "Routes /enrollments", "REST")
    Rel(gateway, curr, "Routes /curricula", "REST")
    Rel(gateway, grade, "Routes /grades, /invoices", "REST")
    Rel(reg, curr, "Checks eligibility via", "REST")
    Rel(reg, cache, "Reads seat counters", "RESP")
    Rel(reg, db, "Reads/writes enrolments", "JDBC")
    Rel(curr, db, "Reads curricula", "JDBC")
    Rel(grade, db, "Reads/writes grades & invoices", "JDBC")
    Rel(reg, broker, "Publishes EnrollmentCreated", "AMQP")
    Rel(grade, broker, "Consumes EnrollmentCreated", "AMQP")
    Rel(grade, bank, "Creates invoices", "REST/HTTPS")
    Rel(worker, broker, "Consumes events", "AMQP")
    Rel(worker, notify, "Sends email/SMS", "SMTP/HTTPS")

    UpdateLayoutConfig($c4ShapeInRow="4", $c4BoundaryInRow="1")
```

![C4 Model - Level 2: Containers (SiSi)](img/04-c4-containers.png)
