import os
import sys
import urllib.request
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parent.parent
CORE = ROOT / "core"


def clean_properties():
    removed = 0
    for path in CORE.rglob("gradle.properties"):
        lines = path.read_text(encoding="utf-8").splitlines()
        kept = []
        for line in lines:
            stripped = line.strip()
            if (stripped.startswith("org.gradle.java.home=")
                    or stripped.startswith("systemProp.http.proxy")
                    or stripped.startswith("systemProp.https.proxy")):
                removed += 1
                continue
            kept.append(line)
        if len(kept) != len(lines):
            path.write_text("\n".join(kept) + "\n", encoding="utf-8")
    print("removed local-only gradle properties:", removed)


def prepare_1710():
    target = ROOT / "core" / "Forge Ver" / "1.7.10"
    if not target.exists():
        return
    gradle_home = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
    base = gradle_home / "caches" / "minecraft" / "net" / "minecraft"
    client = base / "minecraft" / "1.7.10" / "minecraft-1.7.10.jar"
    server = base / "minecraft_server" / "1.7.10" / "minecraft_server-1.7.10.jar"
    version_json = gradle_home / "caches" / "minecraft" / "versionJsons" / "1.7.10.json"
    manifest_url = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    manifest = json.loads(urllib.request.urlopen(manifest_url).read())
    entry = next((v for v in manifest["versions"] if v["id"] == "1.7.10"), None)
    if entry is None:
        raise RuntimeError("1.7.10 missing from Mojang manifest")
    meta_raw = urllib.request.urlopen(entry["url"]).read()
    if not version_json.exists() or version_json.stat().st_size == 0:
        version_json.parent.mkdir(parents=True, exist_ok=True)
        version_json.write_bytes(meta_raw)
    meta = json.loads(meta_raw)
    for path, kind in ((client, "client"), (server, "server")):
        if path.exists() and path.stat().st_size > 0:
            continue
        path.parent.mkdir(parents=True, exist_ok=True)
        url = meta["downloads"][kind]["url"]
        print("downloading 1.7.10", kind, "from", url)
        urllib.request.urlretrieve(url, path)


if __name__ == "__main__":
    clean_properties()
    if "--legacy" in sys.argv:
        prepare_1710()
    print("CI preparation complete")
