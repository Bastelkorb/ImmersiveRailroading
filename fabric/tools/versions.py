#!/usr/bin/env python3
"""Compares the Minecraft versions of this project with the official version data.

  versions.py update   rewrites version-matrix.json and SUPPORTED_VERSIONS.md from the official data and versions.json
  versions.py verify   checks without network access that the committed files agree with each other
  versions.py new      lists stable releases that versions.json does not know yet, as a Markdown report
  versions.py prepare  adds these releases to versions.json with the status "Not started", then does an update
  versions.py depend   moves every version to the newest Fabric Loader and Fabric API made for it
  versions.py ci       prints the build matrix for GitHub Actions (--changed FILE limits it to what a change affects)

versions.json is written by hand: it says how far each port is. A version never becomes supported by being listed.
"""
import argparse
import concurrent.futures
import json
import re
import sys
import urllib.request
from pathlib import Path

FABRIC = Path(__file__).resolve().parent.parent
ROOT = FABRIC.parent
PROFILE = FABRIC / "versions.json"
MATRIX = FABRIC / "version-matrix.json"
TABLE = ROOT / "SUPPORTED_VERSIONS.md"
SETTINGS = FABRIC / "stonecutter.properties.toml"

FIRST = "1.12.2"
STATUS = ["Not started", "Analyzing", "In development", "Implemented", "Build successful", "Tests passed", "Fully supported", "Blocked"]
BUILDS = {"In development", "Implemented", "Build successful", "Tests passed", "Fully supported"}
RELEASED = {"Tests passed", "Fully supported"}

MOJANG = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
FABRIC_META = "https://meta.fabricmc.net/v2/versions"
FABRIC_MAVEN = "https://maven.fabricmc.net/net/fabricmc"
LEGACY_META = "https://meta.legacyfabric.net/v2/versions"
LEGACY_MAVEN = "https://repo.legacyfabric.net/legacyfabric"


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "fabric-version-check"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return response.read().decode("utf-8")


def fetch_json(url):
    return json.loads(fetch(url))


def maven_versions(url):
    return re.findall(r"<version>([^<]+)</version>", fetch(url + "/maven-metadata.xml"))


def write(path, text):
    path.write_text(text, encoding="utf-8", newline="\n")


def load_profile():
    return json.loads(PROFILE.read_text(encoding="utf-8"))


def number(version):
    return tuple(int(part) for part in re.findall(r"\d+", version))


def newest(candidates):
    return max(candidates, key=number, default=None)


def java_of(entry):
    # The oldest version files do not name a Java version. These games run on Java 8.
    return fetch_json(entry["url"]).get("javaVersion", {}).get("majorVersion", 8)


def official():
    """Every stable release from FIRST on, oldest first, with the toolchains that exist for it."""
    with concurrent.futures.ThreadPoolExecutor(12) as pool:
        manifest = pool.submit(fetch_json, MOJANG)
        fabric = pool.submit(fetch_json, FABRIC_META + "/game")
        legacy = pool.submit(fetch_json, LEGACY_META + "/game")
        loader = pool.submit(fetch_json, FABRIC_META + "/loader")
        api = pool.submit(maven_versions, FABRIC_MAVEN + "/fabric-api/fabric-api")
        legacy_api = pool.submit(maven_versions, LEGACY_MAVEN + "/net/legacyfabric/legacy-fabric-api/legacy-fabric-api")
        loom = pool.submit(maven_versions, FABRIC_MAVEN + "/fabric-loom")
        legacy_loom = pool.submit(maven_versions, LEGACY_MAVEN + "/legacy-looming/legacy-looming.gradle.plugin")

        releases = [v for v in manifest.result()["versions"] if v["type"] == "release"]
        releases = releases[:[v["id"] for v in releases].index(FIRST) + 1][::-1]
        java = list(pool.map(java_of, releases))
        fabric = {v["version"] for v in fabric.result() if v["stable"]}
        legacy = {v["version"] for v in legacy.result() if v["stable"]}

    def api_for(version, versions):
        """Fabric API names either the exact version or, in the past, only the main version (1.16.5 uses +1.16)."""
        exact = [v for v in versions if v.endswith("+" + version)]
        if exact:
            return newest(exact)
        main = ".".join(version.split(".")[:2])
        plain = [v for v in versions if re.fullmatch(r"\d+\.\d+\.\d+\+(build\.\d+-)?" + re.escape(main), v)]
        return newest(plain) if version.startswith("1.") and number(version) < (1, 19) else None

    stable_loom = [v for v in loom.result() if re.fullmatch(r"\d+\.\d+\.\d+", v)]
    stable_legacy_loom = [v for v in legacy_loom.result() if re.fullmatch(r"\d+\.\d+\.\d+", v)]
    tools = {
        "fabric_loader": next(v["version"] for v in loader.result() if v["stable"]),
        "fabric_loom": newest(stable_loom),
        "legacy_looming": newest(stable_legacy_loom),
    }
    result = []
    for entry, java_version in zip(releases, java):
        version = entry["id"]
        toolchain = "Fabric" if version in fabric else "Legacy Fabric" if version in legacy else None
        result.append({
            "minecraft": version,
            "released": entry["releaseTime"][:10],
            "java": java_version,
            "toolchain": toolchain,
            "api": api_for(version, api.result()) if toolchain == "Fabric"
            else newest([v for v in legacy_api.result() if v.endswith("+" + version)]) if toolchain else None,
        })
    return tools, result


def combine(tools, releases, profile):
    rows = []
    for release in releases:
        own = profile["versions"].get(release["minecraft"], {})
        blocked = release["toolchain"] is None
        rows.append({
            **release,
            "status": own.get("status", "Blocked" if blocked else "Not started"),
            "tests": own.get("tests"),
            "note": own.get("note", "Keine Fabric- oder Legacy-Fabric-Toolchain vorhanden" if blocked else None),
        })
    return {"newest_tools": tools, "versions": rows}


def table(matrix):
    rows = matrix["versions"]
    counted = {status: sum(row["status"] == status for row in rows) for status in STATUS}
    lines = [
        "# Unterstützte Minecraft-Versionen",
        "",
        "Diese Datei wird von `fabric/tools/versions.py update` erzeugt. Der Stand jeder Version steht in",
        "[`fabric/versions.json`](fabric/versions.json), die übrigen Angaben stammen aus den offiziellen Versionsdaten",
        "von Mojang, Fabric und Legacy Fabric.",
        "",
        "Nur Versionen mit **Tests passed** oder **Fully supported** werden veröffentlicht. „Build successful“ heißt:",
        "Die JAR entsteht, aber im Spiel ist sie noch nicht geprüft.",
        "",
        ", ".join(f"{status}: {count}" for status, count in counted.items() if count),
        "",
        "| Minecraft | Erschienen | Loader | Java | API | Build | Tests | Status | Hinweis |",
        "|---|---|---|---:|---|---|---|---|---|",
    ]
    for row in reversed(rows):
        built = "ja" if row["status"] in BUILDS - {"In development", "Implemented"} else "–"
        lines.append(f"| {row['minecraft']} | {row['released']} | {row['toolchain'] or 'keiner'} | {row['java']} | {row['api'] or '–'} "
                     f"| {built} | {row['tests'] or '–'} | {row['status']} | {row['note'] or ''} |")
    return "\n".join(lines) + "\n"


def update(official_data=None):
    profile = load_profile()
    matrix = combine(*(official_data or official()), profile)
    write(MATRIX, json.dumps(matrix, indent=2, ensure_ascii=False) + "\n")
    write(TABLE, table(matrix))


def verify():
    profile = load_profile()
    matrix = json.loads(MATRIX.read_text(encoding="utf-8"))
    listed = {row["minecraft"]: row for row in matrix["versions"]}
    settings = re.findall(r'^\["([^"]+)"\]', SETTINGS.read_text(encoding="utf-8"), re.M)
    problems = []
    for version, own in profile["versions"].items():
        status = own.get("status")
        if status not in STATUS:
            problems.append(f"{version}: unknown status {status!r}")
        if version not in listed:
            problems.append(f"{version}: missing in version-matrix.json, run versions.py update")
        elif listed[version]["status"] != status or listed[version]["tests"] != own.get("tests"):
            problems.append(f"{version}: version-matrix.json is out of date, run versions.py update")
        if status in RELEASED and not own.get("tests"):
            problems.append(f"{version}: {status} without a list of the tests that were run")
        if status in BUILDS and own.get("toolchain") != "legacy" and version not in settings:
            problems.append(f"{version}: no settings in stonecutter.properties.toml")
    if profile["base"] not in profile["versions"]:
        problems.append("the base version is not listed")
    if TABLE.read_text(encoding="utf-8") != table(matrix):
        problems.append("SUPPORTED_VERSIONS.md is out of date, run versions.py update")
    for problem in problems:
        print("error:", problem, file=sys.stderr)
    return 1 if problems else 0


def unknown(releases, matrix):
    known = {row["minecraft"] for row in matrix["versions"]}
    return [release for release in releases if release["minecraft"] not in known]


def report(tools, found, matrix):
    lines = []
    before = matrix["versions"][-1]
    for release in found:
        lines += [f"## Minecraft {release['minecraft']} ({release['released']})", ""]
        lines.append(f"- Loader: {release['toolchain'] or 'noch nicht verfügbar'} {tools['fabric_loader'] if release['toolchain'] else ''}".rstrip())
        lines.append(f"- Fabric API: {release['api'] or 'noch nicht verfügbar'}")
        change = "" if release["java"] == before["java"] else f" (bisher {before['java']})"
        lines.append(f"- Java: {release['java']}{change}")
        lines.append(f"- Loom: {tools['fabric_loom']}")
        lines += ["", "Zu tun:", "",
                  "- [ ] Eintrag in `fabric/stonecutter.properties.toml` anlegen",
                  "- [ ] Status in `fabric/versions.json` auf „In development“ setzen",
                  "- [ ] Code anpassen: https://fabricmc.net/blog/ und https://docs.fabricmc.net/develop/porting/",
                  "- [ ] Spieltests und Client-Durchlauf ausführen, Bilder ansehen",
                  "- [ ] Alle übrigen Versionen erneut testen", ""]
    changed = [f"- {name}: {matrix['newest_tools'].get(name)} → {version}" for name, version in tools.items()
               if matrix["newest_tools"].get(name) != version]
    if changed:
        lines += ["## Neue Werkzeugversionen", "", *changed, ""]
    return "\n".join(lines)


def prepare(found):
    profile = load_profile()
    for release in found:
        profile["versions"][release["minecraft"]] = {"status": "Not started"}
    write(PROFILE, json.dumps(profile, indent=2, ensure_ascii=False) + "\n")


def depend():
    tools, releases = official()
    newest_api = {release["minecraft"]: release["api"] for release in releases if release["toolchain"] == "Fabric"}
    version, lines, changes = None, [], []
    for line in SETTINGS.read_text(encoding="utf-8").splitlines():
        section = re.fullmatch(r'\["([^"]+)"\]', line)
        version = section.group(1) if section else version
        setting = re.fullmatch(r'(deps\.fabric_loader|deps\.fabric_api) = "([^"]+)"', line)
        if setting:
            name, old = setting.groups()
            new = tools["fabric_loader"] if name.endswith("loader") else newest_api.get(version)
            if new and number(new) > number(old):
                line = f'{name} = "{new}"'
                changes.append(f"- {version or 'Alle Versionen'}: {name.removeprefix('deps.')} {old} → {new}")
        lines.append(line)
    write(SETTINGS, "\n".join(lines) + "\n")
    update((tools, releases))
    print("\n".join(changes))


def ci(changed_file, only_released):
    """Everything is built, unless a change only touches files of the legacy project or documentation."""
    profile = load_profile()
    modern, legacy = [], []
    for version, own in profile["versions"].items():
        if own["status"] in (RELEASED if only_released else BUILDS):
            (legacy if own.get("toolchain") == "legacy" else modern).append(version)
    if changed_file:
        changed = [line.strip() for line in Path(changed_file).read_text(encoding="utf-8").splitlines() if line.strip()]
        relevant = [path for path in changed if not path.endswith(".md") and path.startswith(("fabric/", ".github/workflows/"))]
        if relevant and all(path.startswith("fabric/legacy/") for path in relevant):
            modern = []
        elif relevant and not any(path.startswith(("fabric/legacy/", "fabric/common/", ".github/", "fabric/versions.json")) for path in relevant):
            legacy = []
        if not relevant:
            modern, legacy = [], []
    java = {row["minecraft"]: row["java"] for row in json.loads(MATRIX.read_text(encoding="utf-8"))["versions"]}
    include = [{"minecraft": v, "java": java[v], "project": "modern"} for v in modern]
    include += [{"minecraft": v, "java": java[v], "project": "legacy"} for v in legacy]
    print(json.dumps({"include": include}))


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=["update", "verify", "new", "prepare", "depend", "ci"])
    parser.add_argument("--changed", help="file with the changed paths, one per line")
    parser.add_argument("--released", action="store_true", help="ci: only versions that may be released")
    arguments = parser.parse_args()
    if arguments.command == "verify":
        return verify()
    if arguments.command == "ci":
        return ci(arguments.changed, arguments.released)
    if arguments.command == "update":
        return update()
    if arguments.command == "depend":
        return depend()
    tools, releases = official()
    matrix = json.loads(MATRIX.read_text(encoding="utf-8"))
    found = unknown(releases, matrix)
    print(report(tools, found, matrix))
    if arguments.command == "prepare":
        prepare(found)
        update((tools, releases))
    return 0


if __name__ == "__main__":
    sys.exit(main())
