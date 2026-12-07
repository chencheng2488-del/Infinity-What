# MC 模组像素徽章 Logo 绘制指南

适用于 Infinity What 系列附属那类「圆形像素徽章」图标：Botania 附属、Mekanism 附属都是这个套路。目标是一个 256×256 就能看清、缩到 64×64 还能认出来的模组列表图标。

---

## 1. 构图骨架

固定用一套结构，跨模组才有家族感：

| 层级 | 元素 | 要求 |
|---|---|---|
| 外圈 | 深色金属圆环 | 宽度约画布 8%–12%，带铆钉或分段刻线 |
| 内圈 | 浅色/深色底板 | 填满圆环内部，可加极淡的网格或纹理 |
| 主体 | 1 个大符号 + 1 个小符号 | 大符号占内圈 50%–65%，小符号辅助 |
| 点缀 | 电路走线、指示灯 | 细线，不能抢主体 |

关键约束：

- **必须居中、左右对称**（至少视觉对称），因为图标会被裁成小方块；
- **圆外全透明**，不要白色或纯色底；
- 圆环要**闭合**，否则后面抠背景会漏进去；
- 不要在图标里写模组名或任何文字，AI 生成文字必糊。

---

## 2. 像素画规范

写提示词和后处理都要守住这几条：

- **硬边**：`crisp hard-edged pixel art`，禁止抗锯齿、模糊、柔光；
- **平涂**：`flat shading, no gradients`，每个色块只有 1 个亮度；
- **块状**：所有形状按 4px（相对 256 基准）对齐，斜边用阶梯而不是斜线；
- **描边**：主体轮廓用 1 像素近黑色描边，保证在浅色底板上也分得清；
- **色板收敛**：整张图不超过 6–8 种颜色；
- **不用照片质感**：不要金属反射、AO、辉光溢出。

---

## 3. 配色公式

固定「3 层灰 + 1 主色 + 1 亮色 + 1 强调色」：

| 用途 | 数量 | 示例（Mekanism） | 示例（Botania） |
|---|---|---|---|
| 近黑 | 1 | `#14181A` | `#2A2018` |
| 深色主体 | 1 | `#2B2F31` | `#4A3A28` |
| 中间灰 | 1 | `#4A5155` | `#8A7A60` |
| 浅色底板 | 1 | `#C8D2D6` | `#E8E2CE` |
| 主色 | 1 | 霓虹绿 `#3EE07C` | 叶绿 `#3FA845` |
| 亮色（高光/核心） | 1 | `#AFFFCB` | `#FFF3C0` |
| 强调色（少量点缀） | 1 | 琥珀 `#F2A33A` | 花粉粉 `#F4A8C0` |

规则：

- 主色只出现在**一个**视觉焦点上；
- 强调色面积不超过 5%，否则变花；
- 深色系模组（Mekanism、GregTech）用深灰环 + 霓虹主色；自然系（Botania、Ars）用暖灰环 + 饱和自然色。

---

## 4. 符号选择

### 组合公式

```
家族符号（恒等）+ 模组标志物（识别）
```

- 家族符号：Infinity What 系统一用**无限环**，保证一眼看出是同一系列；
- 模组标志物：取该模组最有辨识度的游戏内方块/物品，不要画概念图。

### 已用组合

| 附属 | 家族符号 | 标志物 | 主色 |
|---|---|---|---|
| Botania Additions | 无限环（可选） | 植物魔法风格花朵（绿瓣 + 粉瓣 + 黄花心） | 绿 / 粉 / 黄 |
| Mekanism Additions | 无限环 | 基础能量立方（深灰方块 + 黑边框 + 绿色方形能量窗 + 棱角绿块） | 深灰 / 霓虹绿 |

### 画标志物前的准备

1. 先在游戏里截一张该方块的**正面 + 等距视角**；
2. 记录：主体色、边框色、发光部分位置、每条棱上有几个小块；
3. 只保留 3 个可见面（等距），不要画正投影三视图；
4. 发光面统一用「主色描边 + 亮色填充」，不要真的加 glow。

---

## 5. 生成提示词模板

用于图像生成工具，按这个结构填：

```text
Minecraft mod logo icon, pixel art emblem, square 1:1:
Circular industrial badge. Thick <深色> ring with rivets and beveled pixel edges,
interior <浅色> plate with faint <纹理>.

Top half: a bold <主色> glowing infinity loop with a bright <亮色> core.

Bottom half: <模组标志物描述，写清几何、边框、发光位置、棱角细节>.

Thin <主色> circuit traces and a few <强调色> indicator dots around it.

Strict palette: near-black #14181A, dark #2B2F31, mid #4A5155,
<浅色> #C8D2D6, <主色> #3EE07C, <亮色> #AFFFCB, <强调色> #F2A33A.

Crisp hard-edged pixel art, flat shading, no gradients, no text, no letters,
transparent background outside the circular badge, centered symmetrical composition,
clean silhouette for a 256x256 Minecraft mod list icon.
```

要点：

- **明确写 `no text, no letters`**；
- 色值写 hex，模型更愿意贴近指定色板；
- 尺寸写 `square` 或 `1920x1920`，生成后再缩；
- 一次生成 2–3 个变体（主体大小、符号位置不同），挑小尺寸可读性最好的。

### 实际用过的提示词（Mekanism 能量立方）

```text
Minecraft mod logo icon, pixel art emblem, square 1:1: Circular industrial badge.
Thick dark charcoal gunmetal ring with rivets and beveled pixel edges,
interior dark gray brushed metal plate. Top half: a bold neon-green glowing
infinity loop with a bright white-green core. Bottom half: the signature
Mekanism energy cube — an isometric dark charcoal cube with thick near-black
beveled frame, each visible face features a recessed square window framed by
a bright neon-green glowing square outline, small neon-green corner blocks on
the edges, stepped chamfered corners, matte dark body. Thin neon-green circuit
traces around the cube. Strict palette: near-black #14181A, dark charcoal
#2B2F31, mid gray #4A5155, neon green #3EE07C, bright green #AFFFCB,
pale plate #C8D2D6. Crisp hard-edged pixel art, flat shading, no gradients,
no text, no letters, transparent background outside the circular badge,
centered symmetrical composition, clean silhouette for a 256x256 Minecraft
mod list icon.
```

---

## 6. 后处理流程

生成图通常是 JPG、白底、1920×1920，必须转成透明 PNG 并缩档。

### 步骤

1. **抠圆外背景**：从四角做洪水填充，把接近白色的像素 alpha 置 0；
   - 只处理与边缘连通的区域，避免把圆内高光也抠掉；
   - 阈值建议 `R,G,B >= 234`；
2. **缩档**：1024 / 512 / 256 三份，用双三次（HighQualityBicubic），因为源图细节多，直接最近邻缩小会出噪点；
3. **校验**：
   - 四个角 alpha 必须为 0；
   - 主体不能被裁切；
   - 256 尺寸下无限环和标志物都能分辨。

### 参考脚本（PowerShell）

```powershell
Add-Type -AssemblyName System.Drawing
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @"
using System;
using System.Drawing;
using System.Drawing.Imaging;
using System.Collections.Generic;

public static class LogoPrep
{
    public static void Run(string input, string out1024, string out512, string out256)
    {
        using (var src = new Bitmap(input))
        {
            var bmp = new Bitmap(src.Width, src.Height, PixelFormat.Format32bppArgb);
            using (var g = Graphics.FromImage(bmp)) { g.DrawImage(src, new Rectangle(0, 0, src.Width, src.Height)); }

            int w = bmp.Width, h = bmp.Height;
            var data = bmp.LockBits(new Rectangle(0, 0, w, h), ImageLockMode.ReadWrite, PixelFormat.Format32bppArgb);
            int stride = data.Stride;
            int bytes = stride * h;
            var buffer = new byte[bytes];
            System.Runtime.InteropServices.Marshal.Copy(data.Scan0, buffer, 0, bytes);

            var visited = new bool[w * h];
            var stack = new Stack<int>();
            for (int x = 0; x < w; x++) { stack.Push(x); stack.Push((h - 1) * w + x); }
            for (int y = 0; y < h; y++) { stack.Push(y * w); stack.Push(y * w + (w - 1)); }

            while (stack.Count > 0)
            {
                int idx = stack.Pop();
                if (visited[idx]) continue;
                visited[idx] = true;
                int px = idx % w, py = idx / w;
                int off = py * stride + px * 4;
                if (buffer[off] < 234 || buffer[off + 1] < 234 || buffer[off + 2] < 234) continue;
                buffer[off + 3] = 0;
                if (px > 0) stack.Push(idx - 1);
                if (px < w - 1) stack.Push(idx + 1);
                if (py > 0) stack.Push(idx - w);
                if (py < h - 1) stack.Push(idx + w);
            }

            System.Runtime.InteropServices.Marshal.Copy(buffer, 0, data.Scan0, bytes);
            bmp.UnlockBits(data);

            bmp.Save(out1024, ImageFormat.Png);
            Resize(bmp, 512, out512);
            Resize(bmp, 256, out256);
            bmp.Dispose();
        }
    }

    private static void Resize(Bitmap source, int size, string path)
    {
        using (var target = new Bitmap(size, size, PixelFormat.Format32bppArgb))
        using (var g = Graphics.FromImage(target))
        {
            g.InterpolationMode = System.Drawing.Drawing2D.InterpolationMode.HighQualityBicubic;
            g.PixelOffsetMode = System.Drawing.Drawing2D.PixelOffsetMode.HighQuality;
            g.SmoothingMode = System.Drawing.Drawing2D.SmoothingMode.HighQuality;
            g.CompositingQuality = System.Drawing.Drawing2D.CompositingQuality.HighQuality;
            g.Clear(Color.Transparent);
            g.DrawImage(source, new Rectangle(0, 0, size, size));
            target.Save(path, ImageFormat.Png);
        }
    }
}
"@
}
```

### 纯放大已有 Logo

如果只是把现有 256 图放大，**不要用双三次**，改用最近邻，保留像素边缘：

```powershell
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
$g.PixelOffsetMode  = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
$g.SmoothingMode    = [System.Drawing.Drawing2D.SmoothingMode]::None
```

---

## 7. 接入模组工程

- 文件放在 `src/main/resources/logo.png`，**256×256 PNG**；
- Forge 1.13+ / NeoForge：`mods.toml` 里加 `logoFile="logo.png"`；
- 1.7.10 / 1.12.2：`mcmod.info` 里加 `"logoFile": "logo.png"`；
- Fabric：`fabric.mod.json` 里加 `"icon": "logo.png"`；
- 改完必须重新 `gradlew build`，否则 jar 里还是旧图；
- 验证方式：解压 jar，确认 `logo.png` 尺寸与透明角。

---

## 8. 验收清单

- [ ] 圆外 alpha 全为 0，四角透明；
- [ ] 圆环闭合，没有缺口；
- [ ] 256×256 下主体可辨认，64×64 下仍有轮廓；
- [ ] 没有文字、没有渐变、没有模糊边；
- [ ] 主色只集中在 1 个焦点；
- [ ] 与同系列其他附属放在一起，构图和环样式一致；
- [ ] jar 内确实包含新图（大小与修改时间都变了）。

---

## 9. 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 图里有乱码文字 | 模型自动补文字 | 提示词加 `no text, no letters`；仍出现就重生成 |
| 颜色偏了 | 只写颜色名不可控 | 直接写 hex 色值 |
| 缩到 256 后糊 | 细节太多 | 减少刻线、铆钉，主体放大到 60% |
| 圆边有白边 | 抠图阈值太低 | 提高阈值到 234–240，或先缩小再抠 |
| 圆内被抠穿 | 高光接近纯白且与边缘连通 | 改成只从四角洪水填充，不做全图白色替换 |
| 标志物画错 | 提示词太抽象 | 先截图，把几何、边框、发光位置逐条写进提示词 |
| 顶部/底部被切 | 圆超出画布 | 提示词加 `centered with margin`，或生成后按 alpha 边界重新居中 |

---

## 10. 双案例速查

### Botania Additions

- 环：暖棕灰，内板米白；
- 主体：植物魔法风格花朵（左右对称绿瓣、粉瓣、黄花心）；
- 点缀：无电路，靠花瓣本身撑画面；
- 观感：自然、柔和、低饱和。

### Mekanism Additions

- 环：炭黑金属，内板深灰，带铆钉；
- 主体：霓虹绿无限环 + 等距能量立方（黑边框、绿色方形能量窗、棱角绿块）；
- 点缀：绿色电路走线 + 少量琥珀指示灯；
- 观感：工业、冷硬、高对比。

同一系列后续新增附属时，沿用「深色环 + 内板 + 无限环 + 该模组标志方块」这套骨架，只换主色和标志物即可保持统一。
