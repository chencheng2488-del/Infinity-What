import re
from pathlib import Path

root = Path(r"D:\JavaYY\InfWh Transplant")
changed = 0
for p in (root / "core").rglob("gradle.properties"):
    if "\\build\\" in str(p) or "\\.gradle\\" in str(p):
        continue
    text = p.read_text(encoding="utf-8")
    new = re.sub(r"(?m)^mod_version\s*=.*$", "mod_version=2.3.5", text)
    if new != text:
        p.write_text(new, encoding="utf-8")
        changed += 1
for p in (root / "core").rglob("build.gradle"):
    if "\\build\\" in str(p) or "\\.gradle\\" in str(p):
        continue
    text = p.read_text(encoding="utf-8")
    new = re.sub(r"(?m)^(\s*version\s*=\s*['\"])2\.[0-9.]+(['\"]\s*)$", r"\g<1>2.3.5\g<2>", text)
    if new != text:
        p.write_text(new, encoding="utf-8")
        changed += 1
print("version files changed:", changed)
