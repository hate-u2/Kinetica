"""Packs the compiled classes used to build the 26.3 port into refs-26.3.zip.
Run from the project folder, after one `gradle build`:  python tools/collect_jars.py
"""
import zipfile
from pathlib import Path

caches = Path.home() / ".gradle" / "caches"
roots = [Path(".gradle"), caches / "fabric-loom" / "26.3"]
jars = [j for r in roots if r.exists() for j in r.rglob("*.jar")
        if "26.3" in str(j) and "server" not in j.name and "sources" not in j.name]

modules = caches / "modules-2" / "files-2.1"
api = modules / "net.fabricmc.fabric-api"
libs = ["org.joml", "com.mojang", "com.google.code.gson", "org.slf4j", "org.jspecify",
        "it.unimi.dsi", "net.fabricmc/sponge-mixin", "net.fabricmc/fabric-loader"]
jars += [j for j in api.rglob("*.jar") if "26.3" in str(j) and "sources" not in j.name]
for lib in libs:
    newest = {}
    for j in sorted((modules / lib).rglob("*.jar"), key=lambda p: p.stat().st_mtime):
        if "sources" not in j.name:
            newest[j.parent.parent.parent.name] = j
    jars += newest.values()

seen = set()
with zipfile.ZipFile("refs-26.3.zip", "w", zipfile.ZIP_LZMA) as out:
    for jar in jars:
        with zipfile.ZipFile(jar) as z:
            for name in z.namelist():
                if name.endswith(".class") and name not in seen:
                    seen.add(name)
                    out.writestr(name, z.read(name), zipfile.ZIP_LZMA)
size = Path("refs-26.3.zip").stat().st_size / 1e6
print(f"{len(seen)} classes from {len(jars)} jars -> refs-26.3.zip ({size:.1f} MB)")
if "net/minecraft/client/Minecraft.class" not in seen:
    print("Minecraft itself was not found. Send Claude this output.")
