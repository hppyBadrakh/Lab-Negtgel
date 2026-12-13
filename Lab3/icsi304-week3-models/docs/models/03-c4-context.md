# C4 Model - Level 1: System Context (SiSi)

Зураг (png/svg) нь ижил агуулгатай `src/03-c4-context.render.mmd` flowchart хувилбараас үүссэн — Mermaid-ийн native C4 layout шугамуудыг давхцуулдаг тул.

```mermaid
C4Context
    title System Context Diagram - SiSi (Сургалтын удирдлагын мэдээллийн систем)

    Person(student, "Student / Оюутан", "Selects courses and schedules, views grades, pays tuition")
    Person(teacher, "Teacher / Багш", "Publishes syllabus, enters grades, checks class lists")
    Person(registrar, "Registrar / Сургалтын алба", "Opens semesters, manages curricula, approves registration")

    System(sisi, "SiSi", "Manages the full study lifecycle: curricula, course registration, schedules, grades and tuition")

    System_Ext(sso, "NUM SSO / Identity Provider", "Authenticates students and staff (single sign-on)")
    System_Ext(bank, "Bank Payment Gateway", "Collects tuition payments (QPay / bank transfer)")
    System_Ext(notify, "Email & SMS Gateway", "Delivers notifications to students")
    System_Ext(esis, "Ministry of Education Data System", "Receives official student records and graduation data")

    Rel(student, sisi, "Registers for courses, views grades", "HTTPS")
    Rel(teacher, sisi, "Enters grades, views class lists", "HTTPS")
    Rel(registrar, sisi, "Configures semesters and curricula", "HTTPS")

    Rel(sisi, sso, "Authenticates users via", "OIDC / HTTPS")
    Rel(sisi, bank, "Creates tuition invoices and receives payment callbacks", "REST / HTTPS")
    Rel(sisi, notify, "Sends registration and grade notices", "SMTP / HTTPS")
    Rel(sisi, esis, "Reports enrolment and graduation data", "REST / HTTPS")

    UpdateLayoutConfig($c4ShapeInRow="3", $c4BoundaryInRow="1")
```

![C4 Model - Level 1: System Context (SiSi)](img/03-c4-context.png)
