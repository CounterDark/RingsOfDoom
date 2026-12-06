# CLAUDE.md

## Project
**Rings of Doom** (`ringsofdoom`, package `dev.counterdark.ringsofdoom`) is a NeoForge mod that overhauls mob difficulty around exploration:
- **Rings** are distance bands from (0,0), Ring 0–20, and set base difficulty.
- **Regions** are seeded Voronoi cells × biome groups, with per-world weights.
- Mobs get a level, an archetype, affixes, elements and traits, built on **Apothic Attributes**.
- Apotheosis **World Tiers** add levels and are gated behind ring materials.

**`docs/DESIGN.md` is the source of truth** for every rule, formula and data format, and holds the roadmap. Read the relevant section before implementing. If a decision changes, update DESIGN.md in the same commit.

## Tech stack
- Minecraft **26.1.2**, NeoForge **26.1.2.130**, **Java 25**, ModDevGradle 2.0.149, Gradle 9.2.1. Only this MC version.
- Versions live in `gradle.properties`. Repos and deps are in `build.gradle`, one `exclusiveContent` block per Maven.
- Required (`implementation`): Placebo 10.0.2, Apothic Attributes 3.1.0, Apotheosis 9.1.0 (`dev.shadowsoffire`, version `${minecraft_version}-${x}`).
- Dev-only (`localRuntime`, never a dependency of our mod): Apothic Spawners, Apothic Enchanting, Patchouli, JEI, Jade. Curios comes in transitively.
- Optional integrations are also `compileOnly` (Jade), with their code only under `compat/`. Our mod must still load without them.
- `neoforge.mods.toml` is a template in `src/main/templates`, expanded by `generateModMetadata`. Apotheosis deps use `ordering="AFTER"` so our data overrides win.

## Commands (PowerShell, project root)
```powershell
.\gradlew.bat build        # compile + test + jar. Run after EVERY change; fix all errors before moving on
.\gradlew.bat test         # JUnit 5 tests for pure logic (ring math, formulas); added in M1
.\gradlew.bat runClient    # dev client; the user tests in-game and reports back
.\gradlew.bat runServer    # dedicated server (--nogui); use to check nothing client-only leaks into common code
.\gradlew.bat runGameTestServer  # in-world GameTests (namespace ringsofdoom), when we have them
.\gradlew.bat runData      # datagen into src/generated/resources (only if we add providers)
```
Logs: `run/logs/latest.log` (and `debug.log`). Check them after `runClient`.

## Package layout (`src/main/java/dev/counterdark/ringsofdoom/`)
```
RingsOfDoom.java / RingsOfDoomClient.java / Config.java   entry points + config specs
ring/        ring math (pure, unit-tested), ring params SavedData
region/      Voronoi cells, biome groups, region profiles + cache
difficulty/  level formula, mob_data attachment, stat budget, archetypes, affixes
element/     element damage/resistance attributes, damage types, immunities
trait/       mob traits (Rusty, Lord, Exploding, ...)
spawning/    spawn list changes, spawn rules, density, mob ring ranges
boss/        invader takeover, vanilla boss rules
tier/        Apotheosis World Tier integration (tier bonus, gating)
loot/        loot modifiers, ring materials, XP
data/        datapack registries, codecs, reload listeners
registry/    DeferredRegister holders (items, attributes, attachments, ...)
command/     /ringsofdoom commands
network/     payloads (server <-> client)
client/      client-only: rendering, titles, screens (never referenced from common code)
compat/      jade/, apotheosis/, gateways/ (optional integrations isolated here)
```
Data: `src/main/resources/data/ringsofdoom/ringsofdoom/<registry>/` for our content. `data/apotheosis/...` is only for deliberate Apotheosis overrides (see DESIGN §8).

## Coding conventions
- Register everything with `DeferredRegister` (or `DeferredRegister.Items/Blocks`) in `registry/`, and hook it up in the `RingsOfDoom` constructor.
- Events: mod-lifecycle events go on the mod bus (constructor `IEventBus`). Game events go on `NeoForge.EVENT_BUS` or `@EventBusSubscriber`. Set `priority` deliberately: our spawn scaling must run **before** Apotheosis (`FinalizeSpawnEvent` at LOW).
- Prefer data-driven content (Codecs + datapack JSON) over hardcoding. Numbers go in config or data.
- Server logic lives in common code. Client code only in `client/` or classes loaded via `@Mod(dist = Dist.CLIENT)` / `@EventBusSubscriber(value = Dist.CLIENT)`. Never import `net.minecraft.client.*` from common classes. Verify with `runServer`.
- Pure logic (math, formulas, selection) goes in plain classes without Minecraft state, so JUnit can test it.
- Use Apotheosis and Apothic Attributes only through their public classes. Re-verify any API listed in DESIGN "Apotheosis findings" after a dependency upgrade.
- Our mods.toml must use `iconFile`/`bannerFile`, never `logoFile`.
- To read dependency source: the sources jars are at `https://maven.shadowsoffire.dev/releases/dev/shadowsoffire/<Artifact>/<ver>/<Artifact>-<ver>-sources.jar`. Download them into the session scratchpad, never into the repo.

## Working rules
- One milestone (or a clearly smaller piece of it) per session. Keep changes small and reviewable.
- Build after every change and fix errors. Ask the user to run `runClient` for in-game checks, and wait for their result.
- Commit after each working step with a clear message, e.g. `[ring] add RingMath with JUnit tests`. Never commit `run/`, `build/` or secrets.
- When a design decision changes or an `[A]` assumption is confirmed or replaced, update `docs/DESIGN.md`.
- Never guess dependency versions or APIs. Check the Maven metadata or the source.

## Licensing
- Our code is MIT. Apotheosis and Apothic code is MIT, their **assets are All Rights Reserved**, and their jars are published ARR.
- We **depend** on Apotheosis, Apothic Attributes and Placebo. We never copy their code, textures, models, sounds or lang text, and never bundle or jar-in-jar their jars.
- Overriding their data files (advancements, tier augments, data maps) with our own JSON is fine. Write the JSON ourselves.

## Teaching (the user is new to Java/NeoForge, experienced in C#/JS/Go)
- Explain each new Java or NeoForge concept briefly with a C# comparison: package ≈ namespace, interface/generics ≈ the same, `record` ≈ `record`, lambdas ≈ lambdas, annotations ≈ attributes, Gradle ≈ MSBuild + NuGet, `Holder<T>` ≈ a lazy reference/handle, Codec ≈ a JSON (de)serializer contract.
- Link the relevant page on https://docs.neoforged.net/docs/ when introducing a NeoForge system (events, registries, attachments, networking, datapacks, data maps).
- Keep explanations short; the code is the main deliverable.

## Useful links
- NeoForge docs: https://docs.neoforged.net/docs/ (pick the 26.1 version)
- Apotheosis: https://github.com/Shadows-of-Fire/Apotheosis
- Apothic Attributes: https://github.com/Shadows-of-Fire/ApothicAttributes
- Placebo: https://github.com/Shadows-of-Fire/Placebo
- Shadows Maven: https://maven.shadowsoffire.dev/releases (dev/shadowsoffire/...)
- Patchouli / JEI Maven: https://maven.blamejared.com · Jade: Modrinth maven `maven.modrinth:jade`

## Known warnings (harmless, do not try to fix)
These appear in `run/logs/latest.log` during `runClient` and are not caused by our code. Don't spend a session on them; only revisit them when updating NeoForge or a dependency.

| Warning | Source | Why we leave it |
|---|---|---|
| `[DeprecatedTranslationsInfo]: Missing translation key for rename: debug.profiling.start.rebindable` and `... gamerule.lavaSourceConversion` | Vanilla `net.minecraft.locale.DeprecatedTranslationsInfo` (rename list in `assets/minecraft/lang/deprecated.json`), NeoForge 26.1.2.130 | Appears with only minecraft + neoforge + ringsofdoom loaded (verified 2026-12-05), so it is not Jade or any other mod. The only "fix" would be copying vanilla keys into our lang file, which would override vanilla text. |
| `Mod <jade/curios/patchouli/apotheosis> uses the deprecated logoFile property` | Those mods' own `neoforge.mods.toml` | Their jars, not ours; we never patch or bundle them. |
| `Missing subtitle translation{key='apothic_attributes.subtitle.dodge'}` | Apothic Attributes lang file | Upstream bug in Apothic Attributes. |
| `mixin: Error loading class: org/violetmoon/quark/...` / `com/hollingsworth/arsnouveau/...` (`ClassNotFoundException`) | Optional compat mixins in Apotheosis family | Target mods (Quark, Ars Nouveau) are not installed; the mixins skip themselves. |
| `shader program does not use sampler Sampler2` | NeoForge render pipelines | Vanilla/NeoForge noise. |
| `Couldn't parse data file 'neoforge:global_loot_modifiers' ... No key type ... apothic_enchanting:warden_tendril` | Apothic Enchanting's `global_loot_modifiers.json` (dev-only runtime mod) | Their data file, old format on 26.1. Not shipped with our mod. |

If a **new** warning or error mentions `ringsofdoom` or one of our classes, it is ours: fix it.
