import json
import shutil
from pathlib import Path

root = Path(r"D:\JavaYY\InfWh Transplant")
out = root / "Build Outputs" / "Core" / "INFWHATBUILD"
rows = json.loads((root / "ci/versions.json").read_text(encoding="utf-8"))
copied = []
for r in rows:
    if not r.get("enabled"):
        continue
    libs = root / r["path"] / "build" / "libs"
    if not libs.exists():
        continue
    for jar in libs.glob("*-2.3.5.jar"):
        if jar.name.endswith("-sources.jar") or "-dev" in jar.name or "preview" in jar.name:
            continue
        out.mkdir(parents=True, exist_ok=True)
        dst = out / jar.name
        shutil.copy2(jar, dst)
        copied.append(jar.name)
print("copied", len(copied))
for name in sorted(copied):
    print(name)
