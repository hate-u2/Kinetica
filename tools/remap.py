"""Converts intermediary names (class_123, method_456...) in src/ to Mojang names.
Run once from the project folder:  python tools/remap.py
"""
import json, re, sys, urllib.request
from pathlib import Path

VERSION = "1.21.11"
MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
TOOLS = Path(__file__).resolve().parent
ROOT = TOOLS.parent
# Minecraft classes used by the files that had "import net.minecraft.*;"
WILDCARD_CLASSES = """class_1043 class_11719 class_11721 class_11900 class_12249 class_1297 class_1309 class_1657 class_1665 class_1701 class_238 class_243 class_2561 class_2583 class_2663 class_2664 class_2767 class_279 class_2960 class_304 class_307 class_310 class_327 class_332 class_3414 class_3419 class_355 class_3675 class_370 class_4184 class_4185 class_437 class_442 class_4587 class_4588 class_4665 class_634 class_638 class_640 class_6415 class_6880 class_742 class_7428 class_7443 class_757 class_7853 class_8143 class_897 class_9037 class_9779 class_9920 class_9922""".split()
PRIMITIVES = dict(void="V", boolean="Z", byte="B", char="C", short="S",
                  int="I", long="J", float="F", double="D")


def mojang_mappings():
    if len(sys.argv) > 1:
        return Path(sys.argv[1]).read_text(encoding="utf-8")
    cache = TOOLS / ".cache" / f"client-{VERSION}.txt"
    if not cache.exists():
        def get(url):
            with urllib.request.urlopen(url, timeout=60) as r:
                return r.read()
        versions = json.loads(get(MANIFEST))["versions"]
        info = json.loads(get(next(v["url"] for v in versions if v["id"] == VERSION)))
        cache.parent.mkdir(exist_ok=True)
        cache.write_bytes(get(info["downloads"]["client_mappings"]["url"]))
    return cache.read_text(encoding="utf-8")


def build_table(mojang_text):
    obf_class, classes, members = {}, {}, []
    owner = None
    for line in mojang_text.splitlines():
        if line.startswith("#") or not line.strip():
            continue
        named, obf = line.strip().rsplit(" -> ", 1)
        if not line.startswith(" "):
            owner = obf.rstrip(":").replace(".", "/")
            obf_class[named.replace(".", "/")] = owner
            classes[owner] = named.replace(".", "/")
        else:
            left = re.sub(r"^\d+:\d+:", "", named)
            kind, name = left.split(" ", 1)
            members.append((owner, kind, name.split(":")[0], obf))

    def desc(type_name):
        dims = type_name.count("[]")
        t = type_name.replace("[]", "")
        if t in PRIMITIVES:
            return "[" * dims + PRIMITIVES[t]
        t = t.replace(".", "/")
        return "[" * dims + "L" + obf_class.get(t, t) + ";"

    lookup = {}
    for owner, kind, name, obf in members:
        if "(" in name:
            name, args = name[:-1].split("(", 1)
            sig = "(" + "".join(desc(a) for a in args.split(",") if a) + ")" + desc(kind)
        else:
            sig = desc(kind)
        lookup[(owner, obf, sig)] = name

    class_names, member_names = {}, {}
    tiny = TOOLS / f"intermediary-{VERSION}.tiny"
    for line in tiny.read_text(encoding="utf-8").splitlines()[1:]:
        p = line.split("\t")
        if p[0] == "CLASS":
            if p[1] in classes:
                class_names[p[2]] = classes[p[1]]
        elif p[0] in ("FIELD", "METHOD"):
            name = lookup.get((p[1], p[3], p[2]))
            if name:
                member_names[p[4]] = name
    return class_names, member_names


def convert(text, class_names, member_names):
    short = {}
    for inter, named in class_names.items():
        short[inter.split("/")[-1].split("$")[-1]] = named.split("/")[-1].split("$")[-1]

    def full(m):
        sep = "/" if "/" in m.group(0) else "."
        named = class_names.get(m.group(0).replace(".", "/"))
        if not named:
            return m.group(0)
        return named.replace("/", sep) if sep == "/" else named.replace("/", ".").replace("$", ".")

    text = re.sub(r"net[./]minecraft[./]class_\d+(?:\$class_\d+)*", full, text)
    return re.sub(r"(?<![A-Za-z0-9])(?:class|method|field|comp)_\d+(?!\d)",
                  lambda m: short.get(m.group(0)) or member_names.get(m.group(0)) or m.group(0), text)


def fix_imports(text, class_names):
    """Replaces "import net.minecraft.*;" with one import per class the file uses."""
    wildcard = re.search(r"^import net\.minecraft\.\*;[ \t]*$", text, re.M)
    if not wildcard:
        return text
    code = re.sub(r"(?m)^import .*$", "", text)
    lines = []
    for cid in WILDCARD_CLASSES:
        named = class_names.get("net/minecraft/" + cid)
        if not named:
            continue  # a nested class: reached through its outer class
        name = named.split("/")[-1]
        line = "import " + named.replace("/", ".") + ";"
        already = re.search(r"(?m)^import [\w.]+\." + name + ";", text)
        if not already and re.search(r"(?<![\w.])" + name + r"\b", code):
            lines.append(line)
    return text[:wildcard.start()] + "\n".join(sorted(lines)) + text[wildcard.end():]


def main():
    class_names, member_names = build_table(mojang_mappings())
    changed, left = 0, set()
    for f in (ROOT / "src").rglob("*.java"):
        old = f.read_text(encoding="utf-8")
        new = fix_imports(convert(old, class_names, member_names), class_names)
        if new != old:
            f.write_text(new, encoding="utf-8")
            changed += 1
        left.update(re.findall(r"\b(?:class|method|field|comp)_\d+", new))
    print(f"Converted {changed} files.")
    if left:
        print("Not converted (send this list to Claude):", ", ".join(sorted(left)))


if __name__ == "__main__":
    main()