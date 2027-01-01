#!/usr/bin/env python3
"""
Checks models, textures, sounds and texts without building or starting anything: every file can be read, and every file
that another one names exists.

    python check_resources.py
"""
import json
import posixpath
import re
import sys
from pathlib import Path

FABRIC = Path(__file__).resolve().parent.parent
MOD = "immersiverailroading"
FOLDERS = [FABRIC / "common/src/main/resources", FABRIC / "src/main/resources", FABRIC / "legacy/src/main/resources"]
STARTS = {".png": b"\x89PNG\r\n\x1a\n", ".ogg": b"OggS", ".jpg": b"\xff\xd8\xff"}
REFERENCE = re.compile(MOD + r":([a-z0-9_./ -]+\.(?:obj|ogg|png|json|caml|lua))", re.I)
# Like in the Forge version. The texture belongs to the piece of track below the hand car, which is not part of the vehicle.
KNOWN = {f"assets/{MOD}/models/rolling_stock/locomotives/handcart_1/Texture.png"}
PLACEHOLDER = re.compile(r"%(?:\d+\$)?[sdf]")


def texts(path, problems):
    result = {}
    for count, line in enumerate(path.read_text(encoding="utf-8-sig").splitlines(), 1):
        if "=" not in line or line.startswith("#"):
            continue
        key, value = line.split("=", 1)
        if result.get(key, value) != value:
            problems.append(f"{path.name}:{count}: {key} has two different texts")
        result[key] = value
    return result


def main():
    files = {}
    for folder in FOLDERS:
        for path in folder.rglob("*"):
            if path.is_file():
                files.setdefault(path.relative_to(folder).as_posix(), path)
    problems = []

    def needs(source, target):
        if target not in files and target not in KNOWN:
            problems.append(f"{source} names {target}, which does not exist")

    for name, path in sorted(files.items()):
        suffix = path.suffix.lower()
        if suffix in STARTS:
            with path.open("rb") as file:
                if file.read(len(STARTS[suffix])) != STARTS[suffix]:
                    problems.append(f"{name} is not a {suffix[1:]} file")
            continue
        if suffix not in (".json", ".caml", ".lang", ".mtl", ".obj"):
            continue
        try:
            text = path.read_text(encoding="utf-8-sig")
        except UnicodeDecodeError as error:
            problems.append(f"{name}: {error}")
            continue
        if suffix == ".json":
            try:
                json.loads(text)
            except ValueError as error:
                problems.append(f"{name}: {error}")
        # The templates in this folder explain the format with names that are made up. Forge has its own block states.
        if suffix in (".json", ".caml") and "/rolling_stock/default/" not in name and '"forge_marker"' not in text:
            for target in REFERENCE.findall(text):
                needs(name, f"assets/{MOD}/{target}")
        here = posixpath.dirname(name)
        if suffix == ".obj":
            for target in re.findall(r"^mtllib\s+(.+?)\s*$", text, re.M):
                needs(name, posixpath.normpath(posixpath.join(here, target)))
        if suffix == ".mtl":
            used = {used for other, file in files.items() if other.endswith(".obj") and posixpath.dirname(other) == here
                    for used in re.findall(r"^usemtl\s+(.+?)\s*$", file.read_text(encoding="utf-8"), re.M)}
            for target in re.findall(r"^\s*map_Kd\s+(.+?)\s*$", "".join(part for part in re.split(r"^(?=newmtl )", text, flags=re.M)
                                     if part.split("\n", 1)[0].removeprefix("newmtl ").strip() in used), re.M):
                needs(name, posixpath.normpath(posixpath.join(here, target.replace("\\", "/"))))

    languages = {name: texts(path, problems) for name, path in sorted(files.items()) if name.endswith(".lang")}
    english = next(entries for name, entries in languages.items() if name.lower().endswith("en_us.lang"))
    for name, entries in languages.items():
        for key, value in entries.items():
            if key in english and sorted(PLACEHOLDER.findall(value)) != sorted(PLACEHOLDER.findall(english[key])):
                problems.append(f"{name}: {key} does not have the placeholders of the English text")
        missing = len(english.keys() - entries.keys())
        if missing:
            print(f"{posixpath.basename(name)}: {missing} of {len(english)} texts are only in English")

    for problem in problems:
        print("error:", problem)
    print(f"{len(files)} files, {len(problems)} problems")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main())
