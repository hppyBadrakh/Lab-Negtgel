# Lab 1 — Submission Guide

Everything in this folder is ready to drop into your fork. Replace
`<your-account>` and `<Your Name>` before committing.

---

## 0. What is already done vs. what only you can do

| Deliverable | Status |
|---|---|
| L1 `./mvnw verify` green | **Verified** — built with JDK 21 + Maven, test passed (1 run, 0 failures) |
| L2 Fork + branch | **You** — needs your GitLab account |
| L3 Merge Request + 1 approval | **You** — text below, approval needs a classmate |
| L4 ADR-0001 | **Done** — `docs/adr/0001-use-maven-wrapper.md` |
| L5 Three reflection sentences | **Done** — paste into MR description |
| L6 Language delta notebook (bonus) | **Done** — `docs/notes/java-vs-cpp.md`, 6 bullets |
| L7 CI pipeline (bonus) | **Done** — `.gitlab-ci.yml` |
| §6 README project idea (25%) | **Done** — `README.md` |

`pom.xml` and `src/main/java/num/ic/sad/SadApplication.java` are included because
the build needs them. **The template fork almost certainly already has both** —
if so, keep the template's versions and only copy the two `hello` classes, the
`docs/` folder, `README.md`, and `.gitlab-ci.yml`.

---

## 1. Block A — verify the toolchain (25 min)

```bash
cd ~/Desktop/sad-template
./mvnw -version
# Expect: Apache Maven 3.9.x, Java version: 21.x.x
java -version
```

Screenshot both for the Block A deliverable. In Eclipse:
**Window → Preferences → Java → Compiler → Compiler compliance level = 21**, and
**Installed JREs** pointing at a JDK 21. Screenshot the workspace too.

## 2. Block B — fork + clone (15 min)

```bash
# Fork course-2026/sad-template in GitLab into students-2026/<your-account> first
git clone git@<gitlab-host>:students-2026/<your-account>/sad-template.git
cd sad-template
git status          # must show: On branch main
```

Import into Eclipse: **File → Import → Maven → Existing Maven Projects**.

## 3. Block C — branch + endpoint (40 min)

```bash
git checkout -b feature/hello-sad
```

Copy in:

- `src/main/java/num/ic/sad/hello/HelloSadController.java`
- `src/test/java/num/ic/sad/hello/HelloSadControllerTest.java`

Then:

```bash
./mvnw test                 # 1 test, 0 failures
./mvnw spring-boot:run &
curl http://localhost:8080/hello-sad    # -> Hello, SAD!
```

Screenshot the `curl` output — it is the Block C deliverable.

> **Note on the PDF's test snippet:** it omits the imports and the
> `assertThat` static import, so it will not compile as printed. The version in
> this folder is the complete one and it passes.

## 4. Block D — ADR (25 min)

Copy `docs/adr/0001-use-maven-wrapper.md` into the repo. It is longer than the
PDF skeleton on purpose: the rubric gives 20% for "ADR-0001 in Nygard Format",
and the Nygard form is judged on whether Context genuinely constrains the Choice
and whether Consequence lists costs, not only benefits. Both are covered.

If you disagree with any reasoning in it, change it — you have to defend this in
the lab, and it should be your position.

## 5. Block E — commit, push, MR (30 min)

```bash
git add docs/adr/0001-use-maven-wrapper.md \
        docs/notes/java-vs-cpp.md \
        .gitlab-ci.yml \
        README.md \
        src/main/java/num/ic/sad/hello/HelloSadController.java \
        src/test/java/num/ic/sad/hello/HelloSadControllerTest.java

git commit -m "feat(hello-sad): add /hello-sad endpoint, test, ADR-0001"
git push origin feature/hello-sad
```

Then open the Merge Request in GitLab.

**Target:** `main` — the template default is wrong, change it manually.
**Title:** `Hello-SAD Bootstrap — <your-account>`

### MR description (paste as-is)

> Week 1 bootstrap for ICSI304.
>
> **Changes**
> - `GET /hello-sad` endpoint returning `Hello, SAD!` (`HelloSadController`)
> - `@SpringBootTest` integration test asserting the response body
> - ADR-0001 documenting the Maven Wrapper decision (Nygard format)
> - `README.md` — M1 project idea: BAGSH, a peer tutoring exchange for NUM
> - Bonus: `.gitlab-ci.yml` pipeline, `docs/notes/java-vs-cpp.md`
>
> **Verification**
> `./mvnw verify` is green: 1 test run, 0 failures. `curl localhost:8080/hello-sad`
> returns `Hello, SAD!`.
>
> **Reflection**
> 1. Block B was the riskiest, because it is the only block whose failures are
>    external to my code — an SSH key the server has not accepted or a fork made
>    into the wrong namespace cannot be fixed by reading a stack trace, and both
>    block every later block.
> 2. Next time I would open the Merge Request against `main` immediately after
>    the first commit and let it accumulate changes, instead of leaving it to the
>    last block, because the required peer approval depends on someone else's
>    availability and is the one deliverable I cannot finish alone.
> 3. For the Week 2 refactoring lab my strategy is to keep `HelloSadController`
>    as a thin HTTP adapter and move any behaviour behind a service interface
>    before it grows, so that the refactoring is a matter of introducing a
>    boundary rather than untangling logic that has already leaked into the
>    controller.

Request review from a classmate **early** — L3 needs their approval, and 15% of
the grade sits behind someone else's clock.

---

## 6. Pre-submit checklist

- [ ] MR target branch is `main`, not the template default
- [ ] At least one peer approval on the MR
- [ ] `./mvnw verify` green on your machine
- [ ] `mvnw` still executable after commit (`git update-index --chmod=+x mvnw` if not)
- [ ] `README.md` names replaced, `<your-account>` / `<Your Name>` gone everywhere
- [ ] ADR reasoning is one you can defend out loud
