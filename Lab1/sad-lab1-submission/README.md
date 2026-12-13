# BAGSH — Peer Tutoring Exchange for NUM

**Vision:** BAGSH lets a National University of Mongolia student who is stuck on a
specific topic book a 45-minute session with a classmate who has already passed
that course, paid for in earned credits rather than cash.

---

## Core Personas

**Bat — the stuck student (2nd semester, Software Engineering).**
Bat is three weeks into Discrete Mathematics and has failed the first quiz. He
does not want a full semester of paid tutoring; he wants ninety minutes on
induction proofs before Thursday. He has asked in the group chat twice and got no
useful reply, because the people who know the answer do not see his message. His
constraint is money — he will not pay 40,000₮/hour for a commercial tutor — and
his second constraint is embarrassment: he would rather ask a stranger one year
ahead of him than his own classmates.

**Saraa — the tutor (4th semester, Applied Mathematics).**
Saraa scored 92 in the same Discrete Mathematics course and would happily explain
induction for an hour, but she will not run a business to do it. She needs the
platform to handle discovery, scheduling around her own lecture timetable, and
proof that the session happened. She is motivated by credits she can spend on her
own weak subject (English writing) and by a visible record she can put on a
scholarship application. If the tool takes more than two minutes a week to
maintain, she stops using it.

**Dr. Otgonbayar — the department coordinator (Institute of Computer Science).**
Otgonbayar is accountable for first-year pass rates and currently has no data on
where students actually struggle. She needs an aggregate view — which courses and
which topics generate the most tutoring demand — to argue for extra seminar hours
in the next curriculum review. She also needs the platform to be defensible: no
unvetted outsiders, no cash changing hands, and a way to suspend an account after
a complaint.

---

## Planned User Journeys

**J1 — Request and match (Bat).**
Bat signs in with his university account, searches the course catalogue for
`Discrete Mathematics`, and selects the topic tag `Induction`. He sees three
available tutors with their grade in that course, their rating, and their open
slots this week. He books Saraa's Thursday 17:00 slot; 1 credit is reserved from
his balance. Both receive a confirmation with a meeting link. After the session
Bat confirms attendance, the credit transfers to Saraa, and he leaves a rating.

**J2 — Earn and spend credits (Saraa).**
Saraa registers as a tutor for Discrete Mathematics; the system verifies her
grade against the registrar record rather than trusting her claim. She publishes
three recurring weekly slots. Each completed session credits her balance. When
she wants help with English writing, she spends those credits as a student
herself — the same account, the opposite role.

---

## First Architecture Sketch

```
          Browser (student / tutor)        Coordinator dashboard
                    |                               |
                    +---------------+---------------+
                                    | HTTPS / REST
                         +----------v-----------+
                         |    API Gateway       |
                         |  (auth, rate limit)  |
                         +----------+-----------+
                                    |
        +-------------------+-------+-------+-------------------+
        |                   |               |                   |
 +------v------+    +-------v------+  +-----v-------+   +-------v------+
 |  Identity   |    |  Matching    |  |  Booking    |   |   Credits    |
 |  & Profile  |    |  & Catalogue |  |  & Calendar |   |   Ledger     |
 +------+------+    +-------+------+  +-----+-------+   +-------+------+
        |                   |               |                   |
        +-------------------+-------+-------+-------------------+
                                    |
                         +----------v-----------+
                         |   PostgreSQL         |
                         +----------------------+
                                    |
                         +----------v-----------+
                         |  Notification Worker |  --> email / SMS
                         |  (async queue)       |
                         +----------------------+

 External: University SSO  ->  Identity      (who is a real student)
           Registrar API   ->  Matching      (verified course grades)
```

**Why this shape.** The Credits Ledger is separated from Booking because a credit
transfer must be append-only and auditable while a booking is freely editable —
two different consistency requirements in one module would force the weaker one
on both. Notifications are pushed onto a queue so that a failing SMS gateway can
never fail a booking. The registrar integration is isolated behind Matching so
that the rest of the system never depends on the university's API shape.

**Open questions for M1.** Whether credits need to expire (otherwise early
adopters hoard them and later students cannot buy help); whether a single
monolith with these four modules as packages is the right Week 1–8 deployment,
with extraction deferred until we have evidence of independent scaling needs.
