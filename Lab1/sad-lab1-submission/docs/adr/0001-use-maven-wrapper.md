# ADR-0001 — Use the Maven Wrapper for all course builds

- **Status:** Accepted
- **Date:** 2026-09-12
- **Deciders:** <Your Name> (<your-account>)
- **Module:** ICSI304 Software Architecture and Design, Week 1

## Context

The course project is built by a rotating set of student groups on machines we do
not control. Within one group we can already expect macOS 12+, Windows 11 with
WSL2, and Ubuntu 22.04, each with whatever Maven happens to be on the machine —
installed by Homebrew, apt, Chocolatey, a university image, or not at all. Maven
3.6 and 3.9 differ in how they resolve plugin versions and in their default
behaviour for `-B` output, so "it builds on my machine" is not evidence that it
builds anywhere else.

The same build must also run unattended in the GitLab CI pipeline, where the
runner image is chosen by the course staff and may change during the semester.
For grading to be meaningful, the command a student runs locally and the command
CI runs have to be the same command, producing the same dependency resolution and
the same plugin versions.

Requiring every student to install a specific Maven version is a per-machine,
per-semester support burden that produces exactly the failure the course is meant
to teach us to avoid: an environment dependency that is real but undocumented.

## Choice

We use the Maven Wrapper (`./mvnw`, Maven 3.9.x) exclusively for every build,
test, and packaging command in this repository — locally, in CI, and in the lab.

Concretely:

- `mvnw`, `mvnw.cmd`, and `.mvn/wrapper/` are committed to the repository and are
  treated as source, not as generated files.
- The wrapper version is pinned in `.mvn/wrapper/maven-wrapper.properties`.
  Changing it is a reviewed commit like any other.
- All documentation, the CI configuration, and the lab instructions say `./mvnw`
  (`mvnw.cmd` on Windows without WSL). A globally installed `mvn` is permitted
  for ad-hoc exploration but is never the documented path, and no build
  instruction may depend on it.

Alternatives considered and rejected:

- **Require a globally installed Maven 3.9.** Rejected: it moves a project
  concern onto every contributor's machine and cannot be enforced or verified in
  review.
- **Devcontainer / Docker for all builds.** Rejected for Week 1: it solves the
  problem more thoroughly but costs more setup time than the whole lab budget and
  needs virtualisation privileges some student laptops do not have. Worth
  revisiting if we later need a database or message broker locally.
- **Gradle Wrapper.** Rejected: the same reproducibility property, but the module
  syllabus and template are Maven-based, so switching buys nothing and costs
  everyone the migration.

## Consequence

**Positive**

- Builds are deterministic: every contributor and the CI runner execute the same
  Maven version against the same plugin set.
- Onboarding is one command. A new group member needs only JDK 21 and a clone;
  there is no separate Maven installation step to get wrong.
- The CI pipeline reproduces the local build exactly, so a red pipeline is
  evidence about the code rather than about the runner image.
- The build's environment assumptions are versioned and reviewable — the
  reproducibility decision lives in the repository, not in a README footnote.

**Negative**

- The wrapper version must be bumped deliberately when the JDK moves, roughly
  every six months on the current Java LTS cadence. An unmaintained wrapper
  silently pins us to an ageing Maven.
- The first build on a fresh machine downloads the wrapper distribution, so it is
  slower and requires network access — awkward on a metered or offline
  connection.
- `mvnw` must keep its executable bit. On Windows, or after a careless
  `git add`, the mode can be lost and the wrapper fails with a permission error;
  `git update-index --chmod=+x mvnw` is the fix.
- Contributors habituated to `mvn` will occasionally run the global binary and
  get results that do not match CI. This is a documentation and review issue, not
  a technical safeguard.

**Neutral**

- Supersedes nothing. If we later adopt containerised builds, this ADR should be
  superseded rather than edited.
