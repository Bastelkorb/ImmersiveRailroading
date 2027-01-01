#!/usr/bin/env python3
"""Compares fabric/upstream-sync.json, the state of the Forge version that has been reviewed, with the Forge repository.

  upstream.py check     prints what is new as a Markdown report: commits, branches, tags, releases, affected files
                        Exit code 0: nothing new, 3: something is new, anything else: the check itself failed
  upstream.py accept    marks the current state as reviewed, or with BRANCH=COMMIT only that branch up to that commit
  upstream.py verify    checks without network access that the file is complete

  --state FILE          uses another file than fabric/upstream-sync.json
  --clone FOLDER        keeps the copy of the Forge repository there instead of in a temporary folder

Nothing is ever merged. Everything that comes from the other repository is untrusted text, see quote().
"""
import argparse
import contextlib
import hashlib
import json
import os
import re
import stat
import subprocess
import shutil
import sys
import tempfile
import unicodedata
import urllib.parse
import urllib.request
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
STATE = ROOT / "fabric/upstream-sync.json"
NEW = 3
COMMIT = re.compile(r"[0-9a-f]{40}")

# An issue may have 65536 characters
MAX_REPORT = 60000
MAX_COMMITS = 80
MAX_FILES = 30
MAX_NAMES = 30

# The first match counts
AREAS = [(title, re.compile(expression, re.I)) for title, expression in (
    ("Boden und Bewegung", r"/floor/|navmesh|EntityRidable|/part/(Seat|Door)\.|ClientPartDragging"),
    ("Skripte", r"/lua/|/script/|^lua-api/|Lua\w*\.java$|\.lua$|/textfield/"),
    ("Integrationen", r"/thirdparty/|trackapi|^umc\.json$|CommonAPI|ComputerCraft|opencomputers"),
    ("Gleise", r"/track/|/tile/TileRail|/blocks/|/rail/|RailInfo|Track\w*\.java$|Switch\w*\.java$|/tracks?/|Augment"),
    ("Menüs und Anzeigen", r"/gui/|/font/|/lang/|GuiT\w+\.java$"),
    ("Rendering", r"/render/|/model/|/shaders/|Particle"),
    ("Physik", r"/physics/|EntityMoveable|EntityCoupleable|/entity/Locomotive|Consist|Simulation"),
    ("Fahrzeuge und Ressourcen", r"/resources/|/registry/|/entity/|/sound/|^sound/"),
)]
OTHER = "Sonstiges"

# Where the port keeps the files of the Forge version
PORT = (("src/main/", "fabric/common/src/main/"), ("lua-api/", "fabric/lua-api/"))
RESOURCES = ("src/main/resources/", "sound/")


# ---------------------------------------------------------------- state

def load(path):
    return json.loads(path.read_text(encoding="utf-8"))


def save(path, state):
    path.write_text(json.dumps(state, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def verify(state):
    problems = []
    if not re.fullmatch(r"https://github\.com/[\w.-]+/[\w.-]+", state.get("repository", "")):
        problems.append("repository has to be the address of a GitHub repository")
    for name, commit in {"base": state.get("base", {}).get("commit", ""), **state.get("branches", {})}.items():
        if not COMMIT.fullmatch(commit):
            problems.append(f"{name}: a full commit is missing")
    if not state.get("branches"):
        problems.append("no branch has been reviewed")
    for field in ("reviewed", "last_tag", "tags", "last_release"):
        if not state.get(field):
            problems.append(f"{field} is missing")
    if state.get("last_tag") not in state.get("tags", []):
        problems.append("last_tag is not one of the tags")
    return problems


# ---------------------------------------------------------------- the other repository

def git(folder, *arguments, check=True):
    """Never asks for a password and does not run anything that the other repository contains."""
    result = subprocess.run(["git", "-c", "core.hooksPath=" + os.devnull, "-C", str(folder), *arguments], capture_output=True,
                            env={**os.environ, "GIT_TERMINAL_PROMPT": "0"})
    if check and result.returncode:
        raise RuntimeError(f"git {arguments[0]} failed: {result.stderr.decode('utf-8', 'replace').strip()[:500]}")
    return result.stdout.decode("utf-8", "replace") if result.returncode == 0 else ""


def writable(function, path, _):
    # Git protects its objects, which Windows takes seriously
    os.chmod(path, stat.S_IWRITE)
    function(path)


@contextlib.contextmanager
def clone(repository, folder):
    """A copy without the contents of the files. Names and history are enough."""
    temporary = None if folder else tempfile.mkdtemp(prefix="upstream-")
    target = Path(folder or temporary)
    try:
        if not (target / "HEAD").exists():
            target.mkdir(parents=True, exist_ok=True)
            git(target, "init", "--quiet", "--bare")
            git(target, "remote", "add", "origin", repository + ".git")
        git(target, "fetch", "--quiet", "--prune", "--force", "--no-tags", "--filter=blob:none", "origin",
            "+refs/heads/*:refs/heads/*", "+refs/tags/*:refs/tags/*")
        yield target
    finally:
        if temporary:
            shutil.rmtree(temporary, onerror=writable)


def refs(folder, kind):
    lines = git(folder, "for-each-ref", "--sort=creatordate", "--format=%(refname)%09%(objectname)", f"refs/{kind}").splitlines()
    return {name.removeprefix(f"refs/{kind}/"): commit for name, commit in (line.split("\t") for line in lines)}


def releases(repository):
    """Newest first, or None when GitHub does not answer."""
    headers = {"User-Agent": "fabric-upstream-check", "Accept": "application/vnd.github+json"}
    if os.environ.get("GH_TOKEN"):
        headers["Authorization"] = "Bearer " + os.environ["GH_TOKEN"]
    url = repository.replace("https://github.com/", "https://api.github.com/repos/") + "/releases?per_page=50"
    try:
        with urllib.request.urlopen(urllib.request.Request(url, headers=headers), timeout=30) as response:
            found = [entry for entry in json.load(response) if entry.get("published_at")]
    except (OSError, ValueError) as error:
        print("warning: releases could not be read:", error, file=sys.stderr)
        return None
    return sorted(({"tag": str(entry["tag_name"]), "published": str(entry["published_at"])} for entry in found),
                  key=lambda entry: entry["published"], reverse=True)


def known(folder, commit):
    """A branch that has been rewritten no longer contains the reviewed commit, GitHub usually still hands it out."""
    exists = lambda: git(folder, "cat-file", "-t", commit, check=False).strip() == "commit"
    if not exists():
        git(folder, "fetch", "--quiet", "--no-tags", "--filter=blob:none", "origin", commit, check=False)
    return exists()


def compare(state, folder):
    branches, tags = refs(folder, "heads"), refs(folder, "tags")
    reviewed = state["branches"]
    available = {commit for commit in {state["base"]["commit"], *reviewed.values()} if known(folder, commit)}
    result = {
        "tips": branches,
        "added": [name for name in branches if name not in reviewed],
        "gone": [name for name in reviewed if name not in branches],
        "moved": [name for name in branches if name in reviewed and branches[name] != reviewed[name]],
        "rewritten": [name for name in branches if name in reviewed and branches[name] != reviewed[name] and (
            reviewed[name] not in available or git(folder, "merge-base", reviewed[name], branches[name], check=False).strip() != reviewed[name])],
        "tags": [name for name in tags if name not in state["tags"]],
        "commits": {}, "files": {},
    }
    known_commits = [f"^{commit}" for commit in sorted(available)]
    # Rebasing changes the commit, but neither the title nor the time it was written
    titles = set(git(folder, "log", "--no-merges", "--format=%at %s", *sorted(available)).splitlines()) if available else set()
    for name in result["added"] + result["moved"]:
        output = git(folder, "log", "--no-merges", "--no-renames", "--name-status", "--format=%x1e%H%x1f%cs%x1f%at %s%x1f", "-z",
                     branches[name], *known_commits)
        for entry in output.split("\x1e")[1:]:
            commit, day, title, changes = entry.split("\x1f", 3)
            if commit in result["commits"]:
                result["commits"][commit]["branches"].append(name)
                continue
            parts = [part for part in changes.strip("\0\n").split("\0") if part]
            files = {path: kind.strip()[:1] for kind, path in zip(parts[::2], parts[1::2])}
            result["commits"][commit] = {"day": day, "subject": title.partition(" ")[2], "repeated": title in titles,
                                         "branches": [name], "areas": sorted({area(path) for path in files})}
            for path, change in files.items():
                result["files"].setdefault(path, set()).add(change)
    found = releases(state["repository"])
    result["releases"] = None if found is None else [entry for entry in found if entry["published"] > state["last_release"]["published"]]
    result["latest_release"] = found[0] if found else None
    result["all_tags"] = list(tags)
    return result


def area(path):
    return next((title for title, expression in AREAS if expression.search(path)), OTHER)


# ---------------------------------------------------------------- report

def quote(text, length=100):
    """Untrusted text as inline code. Inside, GitHub neither notifies anybody nor links to issues of other repositories.
    The invisible characters keep it that way when somebody copies the text out of the code."""
    text = "".join(" " if unicodedata.category(char)[0] in "CZ" else char for char in text)
    text = re.sub(r" +", " ", text).strip().replace("`", "'")
    if len(text) > length:
        text = text[:length - 1] + "…"
    text = re.sub(r"@(?=\w)", "@\u200b", text)
    text = re.sub(r"#(?=\d)", "#\u200b", text)
    text = re.sub(r"\b(GH-)(?=\d)", "\\1\u200b", text, flags=re.I)
    text = re.sub(r"://", ":\u200b//", text)
    return f"`{text or '?'}`"


def listed(names, limit=MAX_NAMES):
    more = f" und {len(names) - limit} weitere" if len(names) > limit else ""
    return ", ".join(quote(name) for name in names[:limit]) + more


def port_path(path):
    return next((new + path.removeprefix(old) for old, new in PORT if path.startswith(old)), None)


def port_note(path, ported):
    target = port_path(path)
    if not target:
        return "kein Gegenstück im Port"
    return f"→ {quote(target, 200)}" + ("" if target in ported else " (gibt es im Port nicht)")


def has_news(result):
    return any(result[field] for field in ("added", "gone", "moved", "tags", "releases"))


def report(state, result):
    if not has_news(result):
        return "Keine neuen Änderungen in der Forge-Version.\n"
    commits, files = result["commits"], result["files"]
    repeated = sum(entry["repeated"] for entry in commits.values())
    ported = set(git(ROOT, "-c", "core.quotePath=false", "ls-tree", "-r", "--name-only", "HEAD", "--", ":/fabric", check=False).splitlines())
    lines = [f"Verglichen mit dem zuletzt geprüften Stand vom {state['reviewed']} (`fabric/upstream-sync.json`).", "",
             f"- Neue Commits ohne Merges: {len(commits)}"
             + (f", davon {repeated} nur neu aufgesetzt (Titel und Zeitpunkt schon geprüft)" if repeated else ""), f"- Betroffene Dateien: {len(files)}"]
    for title, field in (("Neue Zweige", "added"), ("Gelöschte Zweige", "gone"), ("Zweige mit umgeschriebenem Verlauf", "rewritten"), ("Neue Tags", "tags")):
        if result[field]:
            lines.append(f"- {title}: {listed(result[field])}")
    if result["releases"] is None:
        lines.append("- Releases: nicht abrufbar, bitte von Hand nachsehen")
    elif result["releases"]:
        lines.append("- Neue Releases: " + ", ".join(f"{quote(entry['tag'])} ({quote(entry['published'][:10])})" for entry in result["releases"][:MAX_NAMES]))

    changed = result["added"] + result["moved"]
    if changed:
        lines += ["", "## Zweige", ""]
        for name in changed[:MAX_NAMES]:
            old, new = state["branches"].get(name), result["tips"][name]
            own = sum(name in commit["branches"] for commit in commits.values())
            # A link to a comparison does not leave a trace in the other repository, unlike one to an issue
            link = f", [Vergleich]({state['repository']}/compare/{old}...{new})" if old else f", [Commits]({state['repository']}/commits/{new})"
            lines.append(f"- {quote(name)}: `{old[:8] if old else 'neu'}` → `{new[:8]}`, {own} neue Commits{link}")
        if len(changed) > MAX_NAMES:
            lines.append(f"- … und {len(changed) - MAX_NAMES} weitere Zweige")

    if commits:
        lines += ["", "## Neue Commits", ""]
        for commit, entry in sorted(commits.items(), key=lambda item: item[1]["repeated"])[:MAX_COMMITS]:
            lines.append(f"- [ ] `{commit[:8]}` {quote(entry['day'])} {quote(entry['subject'])} – {', '.join(entry['areas']) or 'keine Dateien'} "
                         f"({listed(entry['branches'], 3)})" + (", neu aufgesetzt" if entry["repeated"] else ""))
        if len(commits) > MAX_COMMITS:
            lines.append(f"- … und {len(commits) - MAX_COMMITS} weitere Commits, siehe Vergleich")

    if files:
        lines += ["", "## Betroffene Dateien", ""]
        for title in [title for title, _ in AREAS] + [OTHER]:
            paths = sorted(path for path in files if area(path) == title)
            if not paths:
                continue
            lines += [f"<details><summary>{title} ({len(paths)})</summary>", ""]
            lines += [f"- {quote(path, 200)} {port_note(path, ported)}" for path in paths[:MAX_FILES]]
            if len(paths) > MAX_FILES:
                lines.append(f"- … und {len(paths) - MAX_FILES} weitere Dateien")
            lines += ["", "</details>", ""]
        added = sorted(path for path, changes in files.items() if "A" in changes and path.startswith(RESOURCES))
        if added:
            lines += ["## Neue Ressourcen", "", "Vor der Übernahme Herkunft und Lizenz prüfen (`LICENSE`, `MODEL_LICENSE`):", ""]
            lines += [f"- [ ] {quote(path, 200)}" for path in added[:MAX_FILES]]
            if len(added) > MAX_FILES:
                lines.append(f"- … und {len(added) - MAX_FILES} weitere")
            lines.append("")

    tail = ["", "## Was zu tun ist", "",
            "- [ ] Jeden Commit ansehen und einordnen: direkt portierbar, braucht Fabric-Adapter, andere technische Umsetzung, für Fabric nicht relevant oder blockiert",
            "- [ ] Aufgaben in `TASKS.md` anlegen, Funktionen in `FEATURE_PARITY_MATRIX.md` eintragen",
            "- [ ] `UPSTREAM_SYNC.md` ergänzen und den geprüften Stand mit `python fabric/tools/upstream.py accept` festhalten",
            "", "Nichts davon wurde übernommen. Dieser Bericht wird bei neuen Änderungen überschrieben, Notizen bitte als Kommentar schreiben.", ""]
    text, end = "\n".join(lines), "\n".join(tail)
    limit = MAX_REPORT - len(end) - 200
    if len(text) > limit:
        # Only whole lines, and no open <details> that would swallow the rest
        text = text[:limit].rsplit("\n", 1)[0]
        text += "\n" + ("\n</details>\n" if text.count("<details>") > text.count("</details>") else "") + "\n… gekürzt, der Bericht war zu lang."
    return f"<!-- upstream-state: {fingerprint(result)} -->\n{text}{end}"


def fingerprint(result):
    """Tells whether an existing issue already shows this state."""
    relevant = [sorted(result["tips"].items()), sorted(result["all_tags"]), (result["latest_release"] or {}).get("published")]
    return hashlib.sha256(json.dumps(relevant).encode()).hexdigest()[:16]


# ---------------------------------------------------------------- after a review

def accept(path, state, folder, only):
    if only:
        for entry in only:
            name, _, commit = entry.rpartition("=")
            full = git(folder, "rev-parse", "--verify", "--quiet", "--end-of-options", f"{commit}^{{commit}}", check=False).strip()
            if not name or not COMMIT.fullmatch(full):
                raise SystemExit(f"error: {entry} is not BRANCH=COMMIT of the Forge repository")
            state["branches"][name] = full
    else:
        state["branches"] = dict(sorted(refs(folder, "heads").items()))
        state["tags"] = list(refs(folder, "tags"))
        found = releases(state["repository"])
        if found:
            state["last_release"] = found[0]
        state["last_tag"] = state["tags"][-1]
    state["reviewed"] = date.today().isoformat()
    save(path, state)


def main():
    sys.stdout.reconfigure(encoding="utf-8", newline="\n")
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=["check", "accept", "verify"])
    parser.add_argument("only", nargs="*", metavar="BRANCH=COMMIT")
    parser.add_argument("--state", type=Path, default=STATE)
    parser.add_argument("--clone", type=Path)
    arguments = parser.parse_args()
    state = load(arguments.state)
    problems = verify(state)
    for problem in problems:
        print("error:", problem, file=sys.stderr)
    if problems or arguments.command == "verify":
        return 1 if problems else 0
    with clone(state["repository"], arguments.clone) as folder:
        if arguments.command == "accept":
            accept(arguments.state, state, folder, arguments.only)
            return 0
        result = compare(state, folder)
        print(report(state, result), end="")
        return NEW if has_news(result) else 0


if __name__ == "__main__":
    sys.exit(main())
