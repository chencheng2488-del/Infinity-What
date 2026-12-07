# Infinity What — Mod Overview

## Summary

> **Warning: this is a "lazy mode" mod. It can make a modpack or a set of mods dramatically easier in an instant and will very likely change how the game feels. If that bothers you, do not install it.**

This mod adds two custom infinite sources — the **Infinite Fluid Generator** and the **Infinite Item Generator** — plus a tool for copying the I/O settings between them, the **Infinite Source Configure Replicator**. Together they produce and output unlimited amounts of any item or fluid.

On 1.7.10 and 1.12.2, Thaumcraft 4/6 integration adds three arcane machines and one shard on top of this core set.

It supports most modded fluids as well as every vanilla fluid, block and item.

## Infinite Fluid Generator

- Place the block and right-click it to open the screen; a vertical fluid tank sits on the left side.
- **Inserting fluid**: hold a filled bucket (or any other filled fluid container) on the cursor and right-click the tank. The fluid is poured into the generator. Pipes can also inject fluid into the block directly.
- As soon as any fluid enters, it becomes an infinite fluid source that never runs down, no matter how much is extracted. The screen reports the stored amount as `9,223,372,036,854,775,807 B` (that is `Long.MAX_VALUE`).
- **Extracting fluid**: hold an empty bucket on the cursor and left-click the tank to fill it. Pipes can drain from any face, and the I/O page offers active output with a configurable rate that pushes fluid straight into adjacent containers.
- A generator holds only one fluid at a time; use **Clear Fluid** before inserting a different one.

## Infinite Item Generator

- Place the block and right-click it to open the screen; a single item slot sits in the middle.
- Put the **one** item you want an infinite supply of into that slot.
- Click the **Infinite Mode** button below the slot to switch the machine into infinite mode.
- Once infinite mode is on, the item can be taken without limit:
  - Left-click the slot to pick up a single item;
  - `Shift + left-click` to take a full stack (the item's maximum stack size) straight into your inventory;
  - Pipes and storage buses can also extract from any face without depleting anything;
  - The I/O page lets you enable active output, choose the faces, and set the rate.

## Infinite Source Configure Replicator

- `Shift + right-click` an infinity source to copy its complete setup (output faces, output switch, output rate, item infinite mode).
- Right-click another machine of the same type to paste it. A type mismatch is reported explicitly instead of failing silently.

## Thaumcraft Linkage (1.7.10 / 1.12.2 only)

On 1.7.10 and 1.12.2, installing Thaumcraft 4 or 6 adds three arcane machines and one shard. They are registered only when Thaumcraft is present; without it, no new blocks or items appear. All other Minecraft versions contain only the core content described above.

### Ordo Usurpatory Matrix

- Place it near or inside an infusion altar structure; it binds to the altar automatically. The default range is 8 blocks (configurable 2–32).
- It takes over the altar's speed and stability: speed multiplier 1x–10x (config max 100x); stability modes: vanilla / forced value / always stable / always unstable.
- On 1.12.2 it controls TC6 `stability`; on 1.7.10 it controls TC4 `instability` (0–25).
- Infusion recipe and Thaumonomicon research.

### Arcane Aspect Replicator

- Insert an aspect sample and lock it; the machine then supplies that aspect indefinitely.
- On 1.7.10 it refills wands with vis and writes the aspect into crystal essence. On 1.12.2 it adds 1 vis to the chunk aura every tick and writes the aspect into crystalized essentia.
- Supports per-side output and rate controls; arcane workbench recipe and research.

### Arcane Essentia Emanator

- An infinite essentia source with zero suction — it can only be extracted from, never drained.
- Supports per-side output and tops up essentia jars within a 1–8 block radius, with an optional range preview.
- Arcane workbench recipe and research. On 1.7.10 it also registers Thaumic Energistics essentia extraction support, so essentia storage buses can pull from it directly.

### Arcane Ord-Record Shard

- Sneak-use on an arcane machine to copy its settings; use it on another machine of the same kind to paste them.
- Stores only settings — no samples, essentia or altar coordinates. It accepts the Aspect Replicator, Essentia Emanator and Ordo Usurpatory Matrix.
- Arcane workbench recipe and research.

### Version notes

- 1.7.10: Thaumcraft 4.2.3.5, Java 8; Thaumic Energistics is optional.
- 1.12.2: Thaumcraft 6.1.BETA26, Java 8; adds `/infwhat thaumcraftallcollect [player]` to unlock all TC6 research and aspects for testing.
- These features were introduced in 2.1.1b. Other Minecraft versions remain on 2.1.0 and do not include them.

## 2.2.0 (in development, 1.20.1 Forge / 26.3 NeoForge only)

- Per-side output rates with `/t`, `/s` and `/min` input units.
- Redstone control: always, high-signal, low-signal and pulse; pulse work/stop each 1–12000 ticks.
- Comparator output that follows the configured rate, capped at 15.
- Batch output N (1–64) without changing the average rate.
- Replicator modes: all, output-only, rate-only, redstone-only and batch-only.
- Action-bar feedback for full targets, rejected items/fluids and no enabled output side; low-frequency retry while targets stay unavailable.
- No new blocks, items or hard dependencies; 2.1.x saves upgrade directly.

Other versions remain on 2.1.x and do not include these features.

## Notes

1. Both machines only drop when mined with a pickaxe (wooden is enough); mining them with anything else yields nothing. Their hardness is close to stone and they are blast resistant.
2. Both machines stack to 1.
3. The item generator holds exactly one item at any time. The stored item cannot be swapped while infinite mode is active — turn infinite mode off first.
4. Breaking an item generator drops the stored template item, so it is never lost.
5. Filling or emptying the tank with a bucket only works inside the screen: hold the bucket on the cursor and click the tank. Right-clicking the block itself just opens the screen.
6. Because of engine limits, the "infinite" amount reported to pipes and storage buses is not truly unbounded (a single report is capped by the `int` range), but for practical purposes it is unlimited and extraction never decrements it.
7. The item generator can push items into adjacent containers automatically. If a neighbouring container or pipe feeds items back, the two can loop forever — avoid that layout.
8. Admins can rebalance the mod in `infwhat.toml` (legacy Forge builds use `infwhat.cfg`): under `[balance]`, the master switch `enableInfiniteSource` turns both machines into ordinary devices when disabled — the fluid generator becomes a regular 16000 mB tank and the item generator is no longer infinite.
9. The same file contains separate item and fluid filters, `[item_filter]` and `[fluid_filter]`. Each list can be switched between blacklist and whitelist mode; both default to blacklist with an empty list, which allows everything.
10. The Thaumcraft content is exclusive to 1.7.10 and 1.12.2 and is registered only when Thaumcraft is installed. The Ordo Matrix does not replace the altar, and the Emanator has no suction — pipes and storage buses must pull from it.
