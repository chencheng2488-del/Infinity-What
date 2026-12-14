import json
from pathlib import Path

root = Path(r"D:\JavaYY\InfWh Transplant")
rows = json.loads((root / "ci/versions.json").read_text(encoding="utf-8"))
enabled = [r for r in rows if r["enabled"]]
excluded = [r for r in rows if not r["enabled"]]
jar_dir = root / "Build Outputs" / "Core" / "INFWHATBUILD"
jars = {p.name for p in jar_dir.glob("*.jar") if p.name.endswith("-2.3.5.jar")}

lines = [
    "# Infinity What 2.3.5 — 全版本移植与 CI 清单",
    "",
    "> 版本：1.6.4–26.3，按用户排除规则过滤。",
    "> 本文件记录构建与 2.3 特性移植状态；未完成项不勾。",
    "",
    f"- 纳入：{len(enabled)}",
    f"- 排除：{len(excluded)}",
    "",
    "## 排除项",
    "",
]
for r in excluded:
    lines.append(f"- {r['platform']} {r['minecraft']}：{r['excludedReason']}")
for platform, title in (("forge", "Forge"), ("fabric", "Fabric"), ("neoforge", "NeoForge")):
    items = [r for r in enabled if r["platform"] == platform]
    lines += ["", f"## {title}（{len(items)}）", ""]
    for r in items:
        src = root / r["path"] / "src" / "main" / "java"
        names = " ".join(p.name for p in src.rglob("*.java")) if src.exists() else ""
        full = all(k in names for k in ("ServerGovernance", "LootStudioService", "StorageController", "TransportNode"))
        st = "StorageController" in names and "TransportNode" in names
        jar = any(j.startswith(f"infwhat-{r['minecraft']}-{r['platform']}-2.3.5") for j in jars)
        mark = "x" if jar else " "
        feature = "完整 2.3" if full else ("Storage+Transport" if st else "未移植 2.3")
        lines.append(f"- [{mark}] {r['minecraft']} — 构建 {'成功' if jar else '未完成'}；特性：{feature}；Java {r['java']}")
lines += ["", "## 验收口径", "",
          "- [ ] 全部纳入版本 `gradlew build` 成功",
          "- [ ] 全部 jar 放入 `Build Outputs/Core/INFWHATBUILD/`",
          "- [ ] 2.3 内容（Servers / Loot Studio / Transport Node / Storage Controller）按版本可用 API 落地",
          "- [ ] CI 工作流本地矩阵全绿",
          "- [ ] 不 push / tag / release"]
(root / "docs/core/development/InfinityWhat-2.3.5-全版本移植清单.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
print("updated", len(enabled), "enabled;", len(jars), "jars")
