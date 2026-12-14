import json
from pathlib import Path

root = Path(r"D:\JavaYY\InfWh Transplant")
rows = json.loads((root / "ci/versions.json").read_text(encoding="utf-8"))
enabled = [r for r in rows if r["enabled"]]
excluded = [r for r in rows if not r["enabled"]]
lines = [
    "# Infinity What 2.3.5 — 全版本移植与 CI 清单",
    "",
    "> 版本：1.6.4–26.3，按用户排除规则过滤。",
    "> 目标：每个适配器都构建 2.3.5，并通过 CI；本文件逐项画勾。",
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
        lines.append(f"- [ ] {r['minecraft']} — Java {r['java']} — `{r['path']}`")
lines += ["", "## 验收口径", "",
          "- [ ] 全部纳入版本 `gradlew build` 成功",
          "- [ ] 全部 jar 放入 `Build Outputs/Core/INFWHATBUILD/`",
          "- [ ] 2.3 内容（Servers / Loot Studio / Transport Node / Storage Controller）按版本可用 API 落地",
          "- [ ] CI 工作流本地矩阵全绿",
          "- [ ] 不 push / tag / release"]
(root / "docs/core/development/InfinityWhat-2.3.5-全版本移植清单.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
print("checklist written")
