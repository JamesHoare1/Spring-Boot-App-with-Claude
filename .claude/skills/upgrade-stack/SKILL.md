---
name: upgrade-stack
description: Use when upgrading, updating or bumping Java, the JDK, Spring Boot, PostgreSQL, Postgres or Playwright in demo-app, when asked whether the project is on the latest versions, or when a new release of any of them is out. Covers checking versions, every file that sets them, verification and committing.
---

# Upgrade the stack

CLAUDE.md requires the latest stable (GA) Java, Spring Boot, PostgreSQL and Playwright.
An upgrade is only done when **every** place that sets a version agrees, `./mvnw verify`
passes, and the docs show the new versions.

## 1. Check what is out of date

```sh
python3 .claude/skills/upgrade-stack/scripts/check-versions.py
```

It prints the current and latest stable version for every location, with `UPGRADE`,
`ok`, `NOT FOUND` or `locations disagree`. Exit code 0 means everything is current: report that and stop.
Exit 2 means a registry lookup failed: report it and don't guess a version.
`NOT FOUND` means a file or pattern moved: find the new location, update the script's
`COMPONENTS` table, and re-run.

## 2. Stop and ask before these

| Change | Why |
|---|---|
| Spring Boot **major** (e.g. 4.x → 5.x) | Breaking changes; needs its migration guide. Minor and patch go ahead. |
| A Java version above what Spring Boot's release notes support | The app may build but fail at runtime. |
| Local JDK older than the new Java target | `brew upgrade openjdk` changes the user's machine; ask first. Check with `$JAVA_HOME/bin/java -version`. |

## 3. Branch, then update every location

```sh
git switch -c upgrade-stack/$(date +%F)
```

| Component | Files to change |
|---|---|
| Java | `pom.xml` `<java.version>`, `.github/workflows/ci.yml` `java-version` |
| Spring Boot | `pom.xml` `spring-boot-starter-parent` `<version>` |
| PostgreSQL | `compose.yaml` image, `src/test/java/com/example/demo/TestcontainersConfiguration.java` image |
| Playwright | `pom.xml` `<playwright.version>` |
| All | `CLAUDE.md` "Currently" column, every version mention in `README.md` (stack line, test command) |

Let the Spring Boot parent manage other dependency versions (Flyway, Testcontainers,
the PostgreSQL driver); don't pin them to chase a release.

## 4. Verify

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk
export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
./mvnw -B clean verify
python3 .claude/skills/upgrade-stack/scripts/check-versions.py   # must now exit 0
```

Tests run against the Testcontainers image, so they cover the new PostgreSQL. Also check
the build output for support warnings from libraries that lag the new database:

```sh
./mvnw -B clean verify 2>&1 | tee build.log
grep -iE "newer than the version Flyway|not (yet )?supported|dialect" build.log
```

A warning with tests passing (e.g. Flyway's "Using PostgreSQL N which is newer than the
version Flyway has been verified with") is not a blocker: commit, and name the warning in
the commit message and your report. An error or failing test is a blocker.

If verify fails, fix the cause or revert that one component and report it. Never commit a
partial upgrade where locations disagree.

## 5. PostgreSQL major upgrade: the local database

`compose.yaml` mounts the `pgdata` volume at `/var/lib/postgresql`. From PostgreSQL 18 the
image keeps data in a per-major subfolder (`/var/lib/postgresql/<major>/docker`), so a new
major **starts with an empty local database**; the old data stays in the old folder.
Tell the user this. Don't delete the volume or its old data. If they want the data
carried over, dump it from the old version and restore it into the new one (`pg_dump` /
`psql`), with their go-ahead.

## 6. Commit

One commit listing each change as `old → new`, e.g.:

```
Upgrade PostgreSQL 18 → 19

Updates compose.yaml and the Testcontainers image; ./mvnw verify passes.
```

Don't push or merge unless the user asks.

## Common mistakes

| Mistake | Result |
|---|---|
| Bumping `compose.yaml` but not `TestcontainersConfiguration` (or the reverse) | Tests and local runs use different databases; nothing fails to warn you |
| Changing `pom.xml` Java but not `ci.yml` | CI builds with the wrong JDK or fails |
| Taking a version from a blog post or memory | Use the script's registry lookup; milestones and betas aren't GA |
| Forgetting CLAUDE.md / README | Docs claim the old version |
