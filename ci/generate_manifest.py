import json
from pathlib import Path

root = Path(r"D:\JavaYY\InfWh Transplant")
excluded_forge = {"1.13.2", "1.14.2", "1.14.3"}
excluded_fabric = {"1.14", "1.14.1", "1.14.2", "1.14.3", "1.14.4",
                   "1.15", "1.15.1", "1.15.2", "1.17"}


def version_key(v):
    parts = []
    for p in v.split("."):
        parts.append(int(p))
    while len(parts) < 3:
        parts.append(0)
    return tuple(parts)


def java_for(platform, mc):
    v = version_key(mc)
    if platform == "forge":
        if v <= (1, 16, 5):
            return "8"
        if v <= (1, 20, 4):
            return "17"
        if v < (26, 0, 0):
            return "21"
        return "25"
    if platform == "fabric":
        if v <= (1, 20, 4):
            return "17"
        if v < (26, 0, 0):
            return "21"
        return "25"
    if v <= (1, 20, 4):
        return "17"
    if v < (26, 0, 0):
        return "21"
    return "25"


rows = []
for folder, platform in (("Forge Ver", "forge"), ("Fabric Ver", "fabric"), ("NeoForge Ver", "neoforge")):
    for d in sorted((root / "core" / folder).iterdir(), key=lambda p: version_key(p.name)):
        if not d.is_dir():
            continue
        mc = d.name
        reason = None
        if platform == "forge" and mc in excluded_forge:
            reason = "user excluded Forge version"
        if platform == "fabric" and mc in excluded_fabric:
            reason = "user excluded Fabric version"
        rows.append({
            "platform": platform,
            "minecraft": mc,
            "path": f"core/{folder}/{mc}",
            "java": java_for(platform, mc),
            "gradle": "",
            "enabled": reason is None,
            "excludedReason": reason,
            "runner": "windows-latest" if (platform == "forge" and mc == "1.6.4") else "ubuntu-latest",
        })

out = root / "ci" / "versions.json"
out.parent.mkdir(exist_ok=True)
out.write_text(json.dumps(rows, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
print("total", len(rows), "enabled", sum(1 for r in rows if r["enabled"]))
print("enabled by platform", {p: sum(1 for r in rows if r["enabled"] and r["platform"] == p) for p in ("forge", "fabric", "neoforge")})
