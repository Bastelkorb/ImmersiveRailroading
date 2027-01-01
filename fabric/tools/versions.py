#!/usr/bin/env python3
"""Works with fabric/version-matrix.json, the only place where the Minecraft versions of this project are configured.

  versions.py docs      rewrites the tables in SUPPORTED_VERSIONS.md and PORTING_STATUS.md
  versions.py verify    checks without network access that the matrix is complete and the tables are up to date
  versions.py show V    prints everything that is configured for one version
  versions.py ci        prints the build matrix for GitHub Actions
                        --since COMMIT limits it to the versions that a change affects, --only V,V to some versions,
                        --supported to the ones that may be released
  versions.py new       lists stable Minecraft releases that nobody has looked at yet, as a Markdown report
  versions.py prepare   does the same and adds the newest one as an unfinished target, copied from the closest version
  versions.py depend    moves every target to the newest Fabric Loader and Fabric API made for it

A version is only ever marked as supported by hand, after its tests have been run.
"""
import argparse
import concurrent.futures
import copy
import json
import re
import subprocess
import sys
import urllib.request
from pathlib import Path

FABRIC = Path(__file__).resolve().parent.parent
ROOT = FABRIC.parent
MATRIX = FABRIC / "version-matrix.json"
SUPPORTED = ROOT / "SUPPORTED_VERSIONS.md"
PROGRESS = ROOT / "PORTING_STATUS.md"
MARKS = ("<!-- targets: written by fabric/tools/versions.py docs -->", "<!-- /targets -->")

STATUS = ("in-development", "supported", "blocked")
BUILD = ("not-started", "failing", "passed")
TESTS = {"game_tests": "Spieltests", "client": "Client", "finished_jar": "fertige JAR", "server": "eigener Server",
         "two_clients": "zwei Clients"}
NEEDED = ("game_tests", "client", "finished_jar")
FIELDS = ("minecraft", "loader", "loader_version", "min_loader_version", "java", "gradle", "loom", "mappings", "fabric_api",
          "min_fabric_api", "dependencies", "status", "build", "tests", "known_issues")

MOJANG = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
FABRIC_META = "https://meta.fabricmc.net/v2/versions"
FABRIC_MAVEN = "https://maven.fabricmc.net/net/fabricmc"
LEGACY_META = "https://meta.legacyfabric.net/v2/versions"
LEGACY_MAVEN = "https://repo.legacyfabric.net/legacyfabric"


def load():
    return json.loads(MATRIX.read_text(encoding="utf-8"))


def write(path, text):
    path.write_text(text, encoding="utf-8", newline="\n")


def save(matrix):
    write(MATRIX, json.dumps(matrix, indent=2, ensure_ascii=False) + "\n")


def targets(matrix):
    return [{**matrix["defaults"], **target} for target in matrix["targets"]]


def number(version):
    return tuple(int(part) for part in re.findall(r"\d+", version))


def release_line(version):
    """The part that stays the same in hotfixes: 1.21.4 belongs to 1.21, 26.4.1 to 26.4."""
    return number(version)[:2]


# ---------------------------------------------------------------- documentation

def supported_page(matrix):
    lines = [
        "# Unterstützte Minecraft-Versionen",
        "",
        "Hier stehen nur Versionen, deren JAR gebaut und im Spiel getestet ist. Den Fortschritt aller geplanten Versionen zeigt",
        "[`PORTING_STATUS.md`](PORTING_STATUS.md). Die Tabelle entsteht mit `python fabric/tools/versions.py docs` aus",
        "[`fabric/version-matrix.json`](fabric/version-matrix.json).",
        "",
    ]
    rows = [target for target in targets(matrix) if target["status"] == "supported"]
    if not rows:
        return "\n".join(lines + ["Noch ist keine Version freigegeben.", ""])
    lines += ["| Minecraft | Loader | Java | Fabric API | Build | Tests | Bekannte Probleme |", "|---|---|---:|---|---|---|---|"]
    for row in reversed(rows):
        also = compatible(matrix, row["minecraft"])
        name = row["minecraft"] + (f" (auch geprüft: {', '.join(also)})" if also else "")
        lines.append(f"| {name} | {row['loader']} ab {row['min_loader_version']} | {row['java']['game']} | ab {row['min_fabric_api']} "
                     f"| bestanden | {tests(row)} | {'; '.join(row['known_issues']) or 'keine'} |")
    return "\n".join(lines) + "\n"


def compatible(matrix, target):
    """The other releases of Minecraft the JAR of a target works in."""
    return [release for release, entry in matrix["compatible_releases"].items() if entry["target"] == target]


def tests(row):
    names = {"passed": "bestanden", "failed": "fehlgeschlagen"}
    return ", ".join(f"{TESTS[test]} {names[result]}" for test, result in row["tests"].items()) or "noch keine"


def progress_table(matrix):
    status = {"in-development": "in Arbeit", "supported": "unterstützt", "blocked": "blockiert"}
    build = {"not-started": "noch nicht begonnen", "failing": "baut noch nicht", "passed": "baut"}
    lines = ["| Minecraft | Loader | Java | Stand | Build | Tests | Bekannte Probleme |", "|---|---|---:|---|---|---|---|"]
    for row in targets(matrix):
        lines.append(f"| {row['minecraft']} | {row['loader']} | {row['java']['game']} | {status[row['status']]} "
                     f"| {build[row['build']]} | {tests(row)} | {'; '.join(row['known_issues'])} |")
    return "\n".join(lines)


def progress_page(matrix):
    text = PROGRESS.read_text(encoding="utf-8")
    before, rest = text.split(MARKS[0])
    return before + MARKS[0] + "\n" + progress_table(matrix) + "\n" + MARKS[1] + rest.split(MARKS[1])[1]


def docs(matrix):
    write(SUPPORTED, supported_page(matrix))
    write(PROGRESS, progress_page(matrix))


def needed(row):
    """The libraries of games for Java 8 are unstable on the Java version of the sources, the finished JAR plays the same there."""
    return [test for test in NEEDED if test != "client" or row["java"]["game"] != 8]


def verify(matrix):
    problems = []
    rows = targets(matrix)
    names = [row["minecraft"] for row in rows]
    if len(set(names)) != len(names) or names != sorted(names, key=number):
        problems.append("the targets have to be unique and sorted")
    if matrix["base"] not in names:
        problems.append("the base version is not a target")
    for row in rows:
        name = row["minecraft"]
        problems += [f"{name}: {field} is missing" for field in FIELDS if row.get(field) is None]
        if row["status"] not in STATUS or row["build"] not in BUILD:
            problems.append(f"{name}: unknown status {row['status']!r} or build {row['build']!r}")
        problems += [f"{name}: unknown test {test}" for test in row["tests"] if test not in TESTS]
        if row["status"] == "supported":
            if row["build"] != "passed":
                problems.append(f"{name}: supported, but the build has not passed")
            problems += [f"{name}: supported, but {test} has not passed" for test in needed(row) if row["tests"].get(test) != "passed"]
            problems += [f"{name}: supported, but {test} failed" for test, result in row["tests"].items() if result != "passed"]
        if row["status"] == "blocked" and not row["known_issues"]:
            problems.append(f"{name}: blocked without a reason in known_issues")
        java = row["java"] or {}
        if set(java) != {"game", "compile", "gradle"} or not all(isinstance(value, int) for value in java.values()):
            problems.append(f"{name}: java needs the numbers game, compile and gradle")
        elif java["compile"] < java["game"]:
            problems.append(f"{name}: Java {java['compile']} can not compile for Java {java['game']}")
        # Asks Git, as the folders may be left out of a checkout
        project = "fabric/legacy" if row["loader"] == "Legacy Fabric" else "fabric"
        needed_files = [f"{project}/build.gradle.kts", f"{project}/settings.gradle.kts", f"{project}/src/main/resources/fabric.mod.json", f"{project}/src/gametest"]
        problems += [f"{name}: {file} is missing" for file in needed_files if not git("ls-files", "--", file)]
        wrapper = FABRIC / "gradle/wrapper/gradle-wrapper.properties"
        if row["build"] != "not-started" and f"gradle-{row['gradle']}-" not in wrapper.read_text(encoding="utf-8"):
            problems.append(f"{name}: {wrapper.relative_to(ROOT).as_posix()} does not use Gradle {row['gradle']}")
    for release, entry in matrix["compatible_releases"].items():
        if entry["target"] not in names:
            problems.append(f"{release}: refers to {entry['target']}, which is not a target")
        if release in names:
            problems.append(f"{release}: is a target of its own")
        if not entry["fabric_api"].endswith("+" + release):
            problems.append(f"{release}: {entry['fabric_api']} is not a Fabric API for it")
    # Git does not tell about them, they would only exist on the computer where they were made
    ignored = subprocess.run(["git", "ls-files", "--others", "--ignored", "--exclude-standard", "--", "fabric/src", "fabric/common/src", "fabric/legacy/src"],
                             cwd=ROOT, capture_output=True, text=True).stdout.splitlines()
    problems += [f"{file} is a source, but .gitignore excludes it" for file in ignored]
    for file, text in ((SUPPORTED, supported_page(matrix)), (PROGRESS, progress_page(matrix))):
        if file.read_text(encoding="utf-8") != text:
            problems.append(f"{file.name} is out of date, run versions.py docs")
    for problem in problems:
        print("error:", problem, file=sys.stderr)
    return 1 if problems else 0


# ---------------------------------------------------------------- which versions a change affects

SHARED = ("fabric/common/",)
MODERN = ("fabric/src/", "fabric/gradle/", "fabric/licenses/")
# The project for 1.12.2 takes the classes from here that do not know Minecraft, as long as it has none of its own.
# The same expression is in fabric/legacy/build.gradle.kts.
ADAPTER = "fabric/src/main/java/"
GAME = re.compile(r"net\.minecraft|net\.fabricmc|com\.mojang|//\?|/\*\?")
CONDITION = re.compile(r"(?:/\*|//|#)\?\s*(?P<text>[^*\n]*?)\s*(?:\*/|$)", re.M)


def holds(condition, version):
    """Evaluates a Stonecutter condition. Returns None for anything that is not a plain version comparison."""
    result = False
    for part in condition.split("||"):
        every = True
        for term in part.split("&&"):
            match = re.fullmatch(r"\s*(>=|<=|>|<|=)?\s*(\d+(?:\.\d+)*)\s*", term)
            if not match:
                return None
            wanted, actual = number(match[2]), number(version)
            length = max(len(wanted), len(actual))
            wanted, actual = wanted + (0,) * (length - len(wanted)), actual + (0,) * (length - len(actual))
            every &= {">=": actual >= wanted, "<=": actual <= wanted, ">": actual > wanted, "<": actual < wanted}.get(match[1], actual == wanted)
        result |= every
    return result


def variant(text, version):
    """The parts of a source file that matter for this version. What is not understood counts for every version."""
    parts, stack, position = [], [], 0
    for match in CONDITION.finditer(text):
        condition = match["text"]
        closes, opens = condition.startswith("}"), condition.endswith("{")
        if not closes and not opens:
            continue
        if all(active for active, _ in stack):
            parts.append(text[position:match.start()])
        position = match.end()
        done = False
        if closes and stack:
            done = stack.pop()[1]
        if opens:
            test = re.sub(r"^\}?\s*(else)?\s*(if)?\s*|\s*\{$", "", condition)
            value = True if not test else holds(test, version)
            # The second value says whether an earlier branch has been taken already
            stack.append((value is None or value and done is not True, True if value else done if value is not None else None))
    if all(active for active, _ in stack):
        parts.append(text[position:])
    return parts


def git(*arguments):
    return subprocess.run(["git", *arguments], cwd=ROOT, capture_output=True, text=True, encoding="utf-8", errors="replace", check=False).stdout


def affected(matrix, commit):
    rows = targets(matrix)
    modern = {row["minecraft"] for row in rows if row["loader"] == "Fabric"}
    legacy = {row["minecraft"] for row in rows} - modern
    result = set()
    for path in git("diff", "--name-only", commit, "HEAD").splitlines():
        if path.endswith(".md"):
            continue
        if path == "fabric/version-matrix.json":
            previous = json.loads(git("show", f"{commit}:{path}") or "{}")
            before = {row["minecraft"]: row for row in targets(previous)} if "targets" in previous else {}
            notes = ("status", "tests", "known_issues")
            strip = lambda row: {key: value for key, value in row.items() if key not in notes} if row else None
            # A change of a release touches the JAR that is used for it
            old, new = previous.get("compatible_releases", {}), matrix["compatible_releases"]
            for release in old.keys() | new.keys():
                if old.get(release) != new.get(release):
                    touched = [entry["target"] if isinstance(entry, dict) else entry for entry in (old.get(release), new.get(release)) if entry]
                    result |= {name for name in touched if name in modern}
            result |= {row["minecraft"] for row in rows if strip(before.get(row["minecraft"])) != strip(row)}
            if previous.get("mod_version") != matrix["mod_version"]:
                result |= modern | legacy
        elif path.startswith("fabric/legacy/"):
            result |= legacy
        elif re.match(r"fabric/versions/[^/]+/src/", path):
            result |= {path.split("/")[2]} & modern
        elif match := re.match(r"fabric/src/before([0-9.]+)/", path):
            # Classes that only older versions use
            result |= {version for version in modern if [int(part) for part in version.split(".")] < [int(part) for part in match[1].split(".")]}
        elif path.startswith("fabric/src/"):
            old, new = git("show", f"{commit}:{path}"), git("show", f"HEAD:{path}")
            result |= {version for version in modern if variant(old, version) != variant(new, version)}
            own = "fabric/legacy/src/main/java/" + path.removeprefix(ADAPTER)
            if path.startswith(ADAPTER) and not (GAME.search(old) and GAME.search(new)) and not git("ls-tree", "HEAD", own):
                result |= legacy
        elif path.startswith(MODERN) or re.fullmatch(r"fabric/[^/]+\.(kts|properties)|fabric/gradlew(\.bat)?", path):
            result |= modern
            if path.startswith(("fabric/gradle", "fabric/licenses/")):
                result |= legacy
        elif path.startswith(SHARED + ("fabric/", ".github/workflows/fabric-build.yml", ".github/workflows/fabric-test.yml")):
            result |= modern | legacy
    return result


def ci(matrix, commit, only, supported):
    rows = [row for row in targets(matrix) if row["status"] != "blocked" and row["build"] != "not-started"]
    if supported:
        rows = [row for row in rows if row["status"] == "supported"]
    if only:
        rows = [row for row in rows if row["minecraft"] in only]
    elif commit:
        changed = affected(matrix, commit)
        rows = [row for row in rows if row["minecraft"] in changed]
    print(json.dumps({"include": [{
        "minecraft": row["minecraft"], "java": row["java"]["game"],
        "jdks": "\n".join(str(java) for java in sorted(set(row["java"].values()))),
        "project": "legacy" if row["loader"] == "Legacy Fabric" else "modern",
        "releases": " ".join(compatible(matrix, row["minecraft"])),
        # A port that is known not to build yet is shown, but does not turn the whole run red
        "unfinished": row["build"] != "passed",
    } for row in rows]}))


# ---------------------------------------------------------------- official data

def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "fabric-version-check"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return response.read().decode("utf-8")


def fetch_json(url):
    return json.loads(fetch(url))


def maven_versions(url):
    return re.findall(r"<version>([^<]+)</version>", fetch(url + "/maven-metadata.xml"))


def newest(candidates):
    return max(candidates, key=number, default=None)


def api_for(version, versions):
    """Fabric API names either the exact version or, in the past, only the main version (1.16.5 uses +1.16)."""
    exact = [v for v in versions if v.endswith("+" + version)]
    if exact:
        return newest(exact)
    main = ".".join(version.split(".")[:2])
    plain = [v for v in versions if re.fullmatch(r"\d+\.\d+\.\d+\+(build\.\d+-)?" + re.escape(main), v)]
    return newest(plain) if version.startswith("1.") and number(version) < (1, 19) else None


def official(since):
    """The newest tools, a function for the API of a version, and all stable releases after `since`, oldest first."""
    with concurrent.futures.ThreadPoolExecutor(12) as pool:
        manifest = pool.submit(fetch_json, MOJANG)
        fabric = pool.submit(fetch_json, FABRIC_META + "/game")
        loader = pool.submit(fetch_json, FABRIC_META + "/loader")
        api = pool.submit(maven_versions, FABRIC_MAVEN + "/fabric-api/fabric-api")
        legacy_api = pool.submit(maven_versions, LEGACY_MAVEN + "/net/legacyfabric/legacy-fabric-api/legacy-fabric-api")
        loom = pool.submit(maven_versions, FABRIC_MAVEN + "/fabric-loom")
        legacy_loom = pool.submit(maven_versions, LEGACY_MAVEN + "/legacy-looming/legacy-looming.gradle.plugin")
        releases = [v for v in manifest.result()["versions"] if v["type"] == "release"]
        releases = releases[:[v["id"] for v in releases].index(since)][::-1]
        details = list(pool.map(lambda entry: fetch_json(entry["url"]), releases))
        available = {v["version"] for v in fabric.result() if v["stable"]}

    def stable(versions):
        return newest([v for v in versions if re.fullmatch(r"\d+\.\d+\.\d+", v)])

    tools = {"Fabric Loader": next(v["version"] for v in loader.result() if v["stable"]),
             "Fabric Loom": stable(loom.result()), "Legacy Looming": stable(legacy_loom.result())}

    def api_of(row):
        if row["loader"] == "Fabric":
            return api_for(row["minecraft"], api.result())
        return newest([v for v in legacy_api.result() if v.endswith("+" + row["minecraft"])])

    found = [{"minecraft": entry["id"], "released": entry["releaseTime"][:10], "available": entry["id"] in available,
              "java": detail.get("javaVersion", {}).get("majorVersion", 8), "api": api_for(entry["id"], api.result())}
             for entry, detail in zip(releases, details)]
    return tools, api_of, found


def kind(version, matrix):
    lines = {release_line(row["minecraft"]) for row in matrix["targets"]} | {release_line(matrix["checked_until"])}
    if release_line(version) in lines:
        return "patch"
    return "drop" if number(version)[0] in {line[0] for line in lines} else "year"


def closest(version, matrix):
    rows = [row for row in matrix["targets"] if row["loader"] == "Fabric"]
    return max((row for row in rows if number(row["minecraft"]) < number(version)), key=lambda row: number(row["minecraft"]))


KIND = {"patch": "Patch einer schon betrachteten Version", "drop": "neue Unterversion", "year": "neue Jahresversion"}


def report(tools, found, matrix):
    lines = []
    configured = {"Fabric Loader": matrix["defaults"]["loader_version"], "Fabric Loom": matrix["defaults"]["loom"],
                  "Legacy Looming": next((row["loom"] for row in matrix["targets"] if row["loader"] == "Legacy Fabric"), None)}
    for release in found:
        version, what = release["minecraft"], kind(release["minecraft"], matrix)
        model = closest(version, matrix)
        java = model["java"]["game"]
        lines += [f"## Minecraft {version} ({release['released']})", "", f"- Art: {KIND[what]}",
                  f"- Fabric Loader: {'verfügbar' if release['available'] else 'noch nicht verfügbar'}",
                  f"- Fabric API: {release['api'] or 'noch nicht verfügbar'}",
                  f"- Java: {release['java']}" + ("" if release["java"] == java else f" (bei {model['minecraft']} noch {java})"),
                  f"- Vorlage: {model['minecraft']}", ""]
        if what == "patch":
            lines += [f"Ein eigenes Build-Ziel ist nur nötig, wenn der Stand von {model['minecraft']} hier nicht läuft.", "",
                      f"- [ ] Probelauf mit dem unveränderten Code von {model['minecraft']} ansehen (Ergebnis dieses Ablaufs)",
                      f"- [ ] Läuft er: `\"{version}\": {{\"target\": \"{model['minecraft']}\", \"fabric_api\": \"{release['api']}\"}}` unter `compatible_releases` eintragen und das vorbereitete Ziel wieder entfernen",
                      "- [ ] Läuft er nicht: entscheiden, ob die Version ein eigenes Ziel wert ist", ""]
        else:
            lines += ["- [ ] Entscheiden, ob die Version als eigener Stand sinnvoll ist",
                      "- [ ] Änderungen lesen: https://fabricmc.net/blog/ und https://docs.fabricmc.net/develop/porting/",
                      "- [ ] Code anpassen, bis JAR-Prüfung, Spieltests und Client-Durchlauf bestehen, Bilder ansehen",
                      "- [ ] Alle übrigen Ziele erneut testen",
                      "- [ ] Erst danach `status` auf `supported` setzen", ""]
    changed = [f"- {name}: {configured[name]} → {version}" for name, version in tools.items() if configured[name] != version]
    if changed:
        lines += ["## Neuere Werkzeuge", "", *changed, ""]
    return "\n".join(lines)


def prepare(found, matrix):
    """Adds the newest release as a target. It stays unfinished until somebody has tested it."""
    usable = [release for release in found if release["available"] and release["api"]]
    if not usable:
        return
    release = usable[-1]
    target = copy.deepcopy(closest(release["minecraft"], matrix))
    target.update(minecraft=release["minecraft"], fabric_api=release["api"], min_fabric_api=release["api"].split("+")[0], dependencies={},
                  status="in-development", build="failing", tests={}, known_issues=["Neu erkannt, noch nicht geprüft"])
    target["java"]["game"] = release["java"]
    target["java"]["compile"] = max(target["java"]["compile"], release["java"])
    target["java"]["gradle"] = max(target["java"]["gradle"], release["java"])
    matrix["targets"] = sorted(matrix["targets"] + [target], key=lambda row: number(row["minecraft"]))
    matrix["checked_until"] = release["minecraft"]
    save(matrix)
    docs(matrix)


def depend(matrix):
    tools, api_of, _ = official(matrix["checked_until"])
    changes = []

    def raise_to(row, field, new, title):
        if new and number(new.split("+")[0]) > number(row[field].split("+")[0]):
            changes.append(f"- {title}: {row[field]} → {new}")
            row[field] = new

    raise_to(matrix["defaults"], "loader_version", tools["Fabric Loader"], "Fabric Loader")
    for row in matrix["targets"]:
        raise_to(row, "fabric_api", api_of(row), f"API für {row['minecraft']}")
    if changes:
        save(matrix)
        docs(matrix)
    print("\n".join(changes))


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=["docs", "verify", "show", "ci", "new", "prepare", "depend"])
    parser.add_argument("version", nargs="?")
    parser.add_argument("--since", default="")
    parser.add_argument("--only", default="")
    parser.add_argument("--supported", action="store_true")
    arguments = parser.parse_args()
    matrix = load()
    if arguments.command == "docs":
        return docs(matrix)
    if arguments.command == "verify":
        return verify(matrix)
    if arguments.command == "show":
        found = [row for row in targets(matrix) if row["minecraft"] == arguments.version]
        print(json.dumps(found, indent=2, ensure_ascii=False))
        return 0 if found else 1
    if arguments.command == "ci":
        return ci(matrix, arguments.since, [v.strip() for v in arguments.only.split(",") if v.strip()], arguments.supported)
    if arguments.command == "depend":
        return depend(matrix)
    tools, _, found = official(matrix["checked_until"])
    print(report(tools, found, matrix))
    if arguments.command == "prepare":
        prepare(found, matrix)
    return 0


if __name__ == "__main__":
    sys.exit(main())
