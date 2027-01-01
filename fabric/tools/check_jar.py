#!/usr/bin/env python3
"""Checks a finished JAR: check_jar.py FILE MINECRAFT JAVA"""
import io
import json
import pathlib
import re
import struct
import sys
import zipfile

REQUIRED = [
    "LICENSE_ImmersiveRailroading", "MODEL_LICENSE", "AUTHORS",
    "assets/immersiverailroading/lang/en_us.lang",
    "assets/immersiverailroading/rolling_stock/default/base.caml",
]
# Nothing of the mod is drawn without them
SHADERS = {
    (1, 14): [],
    (1, 17): ["assets/minecraft/shaders/core/umc_core.json"],
    (1, 21, 11): [f"assets/universalmodcore/shaders/core/model.{kind}" for kind in ("vsh", "fsh")],
}
MATRIX = pathlib.Path(__file__).resolve().parents[1] / "version-matrix.json"
FOREIGN = re.compile(rb"net/minecraftforge/|net/neoforged/|cpw/mods/fml/")


def check(path, minecraft, java):
    problems = []
    with zipfile.ZipFile(path) as jar:
        names = set(jar.namelist())
        broken = jar.testzip()
        if broken:
            problems.append(f"damaged entry {broken}")
        release = tuple(map(int, minecraft.split(".")))
        shaders = max([since for since in SHADERS if since <= release], default=(1, 14))
        problems += [f"missing {name}" for name in REQUIRED + SHADERS[shaders] if name not in names]

        mod = json.loads(jar.read("fabric.mod.json"))
        # Only the releases it has been tested in
        others = json.loads(MATRIX.read_text(encoding="utf-8"))["compatible_releases"]
        tested = [minecraft] + [other for other, entry in others.items() if entry["target"] == minecraft]
        declared = mod["depends"].get("minecraft")
        if ([declared] if isinstance(declared, str) else declared) != tested:
            problems.append(f"declares Minecraft {declared!r} instead of exactly {tested!r}")
        if mod["depends"].get("java") != f">={java}":
            problems.append(f"declares Java {mod['depends'].get('java')!r} instead of '>={java}'")
        if "${" in json.dumps(mod):
            problems.append("fabric.mod.json contains unfilled placeholders")
        for config in mod["mixins"]:
            config = config if isinstance(config, str) else config["config"]
            mixins = json.loads(jar.read(config))
            package = mixins["package"].replace(".", "/")
            for kind in ("mixins", "client", "server"):
                problems += [f"{config} lists missing {mixin}" for mixin in mixins.get(kind, [])
                             if f"{package}/{mixin.replace('.', '/')}.class" not in names]
        for entries in mod["entrypoints"].values():
            problems += [f"missing entry point {entry}" for entry in entries if entry.replace(".", "/") + ".class" not in names]
        problems += [f"missing nested {entry['file']}" for entry in mod.get("jars", []) if entry["file"] not in names]

        def classes(archive, prefix=""):
            for name in archive.namelist():
                # Newer variants in multi-release JARs are ignored by older Java versions
                if name.endswith(".class") and not name.startswith("META-INF/versions/"):
                    yield prefix + name, archive.read(name)
                elif name.startswith("META-INF/jars/") and name.endswith(".jar"):
                    with zipfile.ZipFile(io.BytesIO(archive.read(name))) as nested:
                        yield from classes(nested, name + "!")

        count = 0
        for name, data in classes(jar):
            count += 1
            major = struct.unpack(">H", data[6:8])[0]
            if major > java + 44 and not name.endswith("module-info.class"):
                problems.append(f"{name} needs Java {major - 44}")
            if "!" not in name and FOREIGN.search(data):
                problems.append(f"{name} refers to Forge")
    return count, problems


if __name__ == "__main__":
    file, version, java_version = sys.argv[1], sys.argv[2], int(sys.argv[3])
    amount, found = check(file, version, java_version)
    for problem in found[:40]:
        print("error:", problem)
    print(f"{file}: {amount} classes, {len(found)} problems")
    sys.exit(1 if found else 0)
