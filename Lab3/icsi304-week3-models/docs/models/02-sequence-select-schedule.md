# Sequence Diagram: SiSi — Хуваарь сонгох (Select a Course Section)

Нэг хэрэглэгчийн үйлдэл: оюутан ICSI304 хичээлийн лекцийн хуваарийг сонгоно. Sync (`->>`) ба async (`-)`) урсгалтай.

```mermaid
sequenceDiagram
    autonumber
    actor Student as Оюутан (Browser)
    participant Web as SiSi Web App
    participant Reg as Registration Service
    participant Curr as Curriculum Service
    participant DB as SiSi DB
    participant Bus as Message Broker

    Student->>Web: Click "Хуваарь сонгох" (ICSI304, Лекц-02)
    Web->>Reg: POST /api/v1/enrollments {studentId, sectionId, semester}
    activate Reg

    Reg->>Curr: GET /eligibility?studentId&courseId=ICSI304
    Curr-->>Reg: 200 OK {prereqMet: true, creditsLeft: 6}

    Reg->>DB: SELECT seats FROM section WHERE id=sectionId FOR UPDATE
    DB-->>Reg: {capacity: 60, enrolled: 58}

    alt Суудал байгаа (enrolled < capacity)
        Reg->>DB: INSERT enrollment (status: SELECTED) and increment section.enrolled
        DB-->>Reg: OK (enrollmentId: "enr_7781")
        Note over Reg,Bus: Asynchronous event emitted after commit
        Reg-)Bus: Publish EnrollmentCreated {enrollmentId, studentId, credits}
        Reg-->>Web: 201 Created {enrollmentId: "enr_7781", status: "SELECTED"}
        Web-->>Student: Show "Хуваарь амжилттай сонгогдлоо"
    else Суудал дүүрсэн
        Reg-->>Web: 409 Conflict {error: "SECTION_FULL"}
        Web-->>Student: Show "Суудал дүүрсэн — өөр хуваарь сонгоно уу"
    end
    deactivate Reg
```

![Sequence Diagram: SiSi — Хуваарь сонгох (Select a Course Section)](img/02-sequence-select-schedule.png)
