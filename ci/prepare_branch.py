"""Prepare a standalone version branch for the branch-matrix CI job.

The version branches contain the adapter at their repository root.  This
script removes developer-local Gradle pins/proxies and, for 1.7.10, seeds the
Mojang client/server jars and version JSON expected by ForgeGradle 1.2.
"""

import argparse
import hashlib
import json
import os
import urllib.request
from pathlib import Path


THAUMCRAFT = {
    "1.6.4": {
        "file": "Thaumcraft4.1.0g.jar",
        "sha256": "e9dc2ee437230982f3175981502b602712fd713615f371aa049e1947e2726d3e",
        # The only complete mirror found; it is byte-identical to the
        # Thaumcraft4.1.0g.jar (SHA-256 checked below).  Override with
        # THAUMCRAFT_164_URL when a licensed mirror is available.
        "url": "https://archive.org/download/Thaumcraft4.1.0g/Thaumcraft4.1.0g.zip",
        "url_env": "THAUMCRAFT_164_URL",
    },
    "1.7.10": {
        "file": "Thaumcraft-1.7.10-4.2.3.5.jar",
        "sha256": "3dba9786966974701578a658d1bb369bf35bdf5f363079f5ac9c4910a39113be",
        "url": "https://mediafilez.forgecdn.net/files/2227/552/Thaumcraft-1.7.10-4.2.3.5.jar",
        "url_env": "",
    },
    "1.12": {
        "file": "Thaumcraft-1.12.2-6.1.BETA26.jar",
        "sha256": "0451821e4c1027828c31f62eec2324d6688357156402313778cfe60aca6ee5ef",
        "url": "https://mediafilez.forgecdn.net/files/2628/773/Thaumcraft-1.12.2-6.1.BETA26.jar",
        "url_env": "",
    },
    "1.12.1": {
        "file": "Thaumcraft-1.12.2-6.1.BETA26.jar",
        "sha256": "0451821e4c1027828c31f62eec2324d6688357156402313778cfe60aca6ee5ef",
        "url": "https://mediafilez.forgecdn.net/files/2628/773/Thaumcraft-1.12.2-6.1.BETA26.jar",
        "url_env": "",
    },
    "1.12.2": {
        "file": "Thaumcraft-1.12.2-6.1.BETA26.jar",
        "sha256": "0451821e4c1027828c31f62eec2324d6688357156402313778cfe60aca6ee5ef",
        "url": "https://mediafilez.forgecdn.net/files/2628/773/Thaumcraft-1.12.2-6.1.BETA26.jar",
        "url_env": "",
    },
}


def clean_properties(root: Path) -> None:
    path = root / "gradle.properties"
    if not path.exists():
        return
    lines = path.read_text(encoding="utf-8").splitlines()
    kept = []
    removed = 0
    for line in lines:
        stripped = line.strip()
        if (
            stripped.startswith("org.gradle.java.home=")
            or stripped.startswith("systemProp.http.proxy")
            or stripped.startswith("systemProp.https.proxy")
        ):
            removed += 1
            continue
        kept.append(line)
    if removed:
        path.write_text("\n".join(kept) + "\n", encoding="utf-8")
    print("removed local-only gradle properties:", removed)


def prepare_1710(root: Path) -> None:
    build = root / "build.gradle"
    if not build.exists():
        return
    if "1.7.10" not in build.read_text(encoding="utf-8", errors="ignore"):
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


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def prepare_thaumcraft(root: Path, mc: str) -> None:
    """Fetch the compile-only Thaumcraft dependency for the three old Forge
    branches.  The jar is deliberately not committed (Thaumcraft's licence
    does not permit third-party redistribution)."""
    spec = THAUMCRAFT.get(mc)
    if spec is None:
        return
    target = root / "libs" / spec["file"]
    if target.exists() and sha256(target) == spec["sha256"]:
        print("Thaumcraft already present:", target)
        return
    url = os.environ.get(spec["url_env"], "") if spec["url_env"] else ""
    url = url or spec["url"]
    if not url:
        raise RuntimeError(
            f"No download URL for Thaumcraft {mc}. "
            f"Set {spec['url_env']} to a legitimate download URL."
        )
    target.parent.mkdir(parents=True, exist_ok=True)
    tmp = target.with_suffix(target.suffix + ".part")
    print("downloading Thaumcraft", mc, "from", url)
    urllib.request.urlretrieve(url, tmp)
    actual = sha256(tmp)
    if actual != spec["sha256"]:
        tmp.unlink(missing_ok=True)
        raise RuntimeError(
            f"Thaumcraft {mc} checksum mismatch: expected {spec['sha256']}, got {actual}"
        )
    tmp.replace(target)
    print("Thaumcraft ready:", target)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", default=".")
    parser.add_argument("--legacy", action="store_true")
    parser.add_argument("--mc", default="")
    parser.add_argument("--thaumcraft", action="store_true")
    args = parser.parse_args()
    root = Path(args.root).resolve()
    clean_properties(root)
    if args.legacy:
        prepare_1710(root)
    if args.thaumcraft:
        prepare_thaumcraft(root, args.mc)
    print("branch CI preparation complete for", root)


if __name__ == "__main__":
    main()
