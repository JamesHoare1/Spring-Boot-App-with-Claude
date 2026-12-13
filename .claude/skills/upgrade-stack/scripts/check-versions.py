#!/usr/bin/env python3
"""Report current vs latest stable versions of Java, Micronaut, PostgreSQL and Playwright.

Reads every place each version is set in the repo, flags places that disagree,
and looks up the latest stable release from the registry the project uses:
  Java        -> Adoptium (Temurin, the JDK CI installs)
  Micronaut   -> Maven Central, io.micronaut.platform:micronaut-parent
  Playwright  -> Maven Central, com.microsoft.playwright:playwright
  PostgreSQL  -> Docker Hub, library/postgres major tags

Usage: python3 check-versions.py [repo-root]   (default: current directory)
Exit code: 0 all current, 1 something is out of date or inconsistent, 2 lookup failed.
"""
import json
import re
import sys
import urllib.request
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else ".").resolve()
STABLE = re.compile(r"^\d+\.\d+\.\d+$")  # excludes -M1, -RC1, -SNAPSHOT, beta


def read(rel):
    return (ROOT / rel).read_text()


def find(rel, pattern):
    m = re.search(pattern, read(rel), re.S)
    return m.group(1) if m else None


def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "upgrade-stack-skill"})
    with urllib.request.urlopen(req, timeout=20) as r:
        return r.read().decode()


def vkey(v):
    return tuple(int(p) for p in v.split("."))


def maven_latest(group, artifact):
    xml = fetch(f"https://repo1.maven.org/maven2/{group.replace('.', '/')}/{artifact}/maven-metadata.xml")
    versions = [v for v in re.findall(r"<version>([^<]+)</version>", xml) if STABLE.match(v)]
    return max(versions, key=vkey)


def java_latest():
    data = json.loads(fetch("https://api.adoptium.net/v3/info/available_releases"))
    return str(data["most_recent_feature_release"])  # GA only, not early access


def postgres_latest():
    majors = set()
    url = "https://hub.docker.com/v2/repositories/library/postgres/tags?page_size=100&ordering=last_updated"
    for _ in range(3):  # major tags are re-pushed often, so they sit in the first pages
        data = json.loads(fetch(url))
        majors.update(int(t["name"]) for t in data["results"] if re.fullmatch(r"\d+", t["name"]))
        url = data.get("next")
        if not url:
            break
    # Only count a major as released once a GA point tag (e.g. 19.0) exists, not just betas/RCs
    for major in sorted(majors, reverse=True):
        tags = json.loads(fetch(f"https://hub.docker.com/v2/repositories/library/postgres/tags?page_size=100&name={major}."))
        if any(re.fullmatch(rf"{major}\.\d+", t["name"]) for t in tags["results"]):
            return str(major)
    raise RuntimeError("no GA postgres major tag found")


COMPONENTS = {
    "Java": (java_latest, {
        "pom.xml <jdk.version>": ("pom.xml", r"<jdk\.version>([^<]+)</jdk\.version>"),
        "pom.xml <release.version>": ("pom.xml", r"<release\.version>([^<]+)</release\.version>"),
        "ci.yml java-version": (".github/workflows/ci.yml", r"java-version:\s*'?(\d+)'?"),
    }),
    "Micronaut": (lambda: maven_latest("io.micronaut.platform", "micronaut-parent"), {
        "pom.xml parent": ("pom.xml", r"<artifactId>micronaut-parent</artifactId>\s*<version>([^<]+)</version>"),
    }),
    "PostgreSQL": (postgres_latest, {
        "compose.yaml image": ("compose.yaml", r"postgres:(\d+)"),
        "TestcontainersConfiguration": ("src/test/java/com/example/demo/TestcontainersConfiguration.java", r"postgres:(\d+)"),
    }),
    "Playwright": (lambda: maven_latest("com.microsoft.playwright", "playwright"), {
        "pom.xml <playwright.version>": ("pom.xml", r"<playwright\.version>([^<]+)</playwright\.version>"),
    }),
}

status = 0
print(f"{'Component':<12} {'Latest':<8} {'Location':<30} {'Current':<8} Status")
for name, (latest_fn, locations) in COMPONENTS.items():
    try:
        latest = latest_fn()
    except Exception as e:  # network or registry format problem: report, don't guess
        print(f"{name:<12} {'?':<8} lookup failed: {e}")
        status = max(status, 2)
        latest = None
    for label, (rel, pattern) in locations.items():
        current = find(rel, pattern) if (ROOT / rel).exists() else None
        if current is None:
            state, status = "NOT FOUND (pattern or file changed)", max(status, 1)
        elif latest is None:
            state = "?"
        elif vkey(current) < vkey(latest):
            state, status = "UPGRADE", max(status, 1)
        elif vkey(current) > vkey(latest):
            state = "newer than registry?"
        else:
            state = "ok"
        print(f"{name:<12} {latest or '?':<8} {label:<30} {current or '-':<8} {state}")
    currents = {find(rel, p) for rel, p in locations.values() if (ROOT / rel).exists()}
    if len(currents) > 1:
        print(f"{'':<12} {'':<8} ^ locations disagree: {sorted(c or '-' for c in currents)}")
        status = max(status, 1)
sys.exit(status)
