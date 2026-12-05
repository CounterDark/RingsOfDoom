---
description: Kick off the ring/region difficulty mod - add Apotheosis dependencies, run a design interview, and write CLAUDE.md + docs/DESIGN.md
---

# Project kickoff: ring & region difficulty overhaul (NeoForge 26.1.2)

You are setting up a brand-new NeoForge mod with me. Work through the phases below **in order**. Do not write gameplay code during this kickoff — the goal is a working build with dependencies, a complete design document, and a CLAUDE.md that will guide every future session.

## About me

- First Minecraft mod, first Java project.
- Experienced in C#, JavaScript, Go, some Python. Explain Java and NeoForge concepts by comparing them to C# where it helps (packages ≈ namespaces, interfaces, generics, records, lambdas, annotations ≈ attributes, Gradle ≈ MSBuild/NuGet).
- On Windows, using VS Code. Use `.\gradlew.bat` (PowerShell) for Gradle commands.

## My project idea (my own words, summarized)

A mod that makes exploration and mobs stronger: a full overhaul of mob spawning and mob stats.

- Mobs get **base stats**, and the world is built around **rings** and **regions**.
- **Rings**: based on distance from world center (x:0, z:0). Each ring further out increases the **BASE difficulty**.
- **Regions**: each biome "area" is a region with its own weights for spawning: mob level range, elemental attributes, and so on.
- At the **start of each world**, generate the weights for regions and mob difficulties (per-world, seeded).
- Difficulty progresses based on how far the player has explored.
- Some **bosses only spawn in a designated ring**; some **mobs spawn only in selected regions**.
- Built on top of **Apothic Attributes** (extend its attributes for mob scaling) and other Apotheosis mods.
- **World Tiers** (Apotheosis): add tier-based difficulty on top of ring BASE difficulty, and gate tier unlocks behind rings — a player must reach and kill mobs / get loot from at least ring N to unlock the next World Tier.

## Fixed technical facts

- Minecraft **26.1.2**, NeoForge 26.1.2.x, **Java 25**, **ModDevGradle** MDK. Only this version for now.
- Apotheosis family Maven: `https://maven.shadowsoffire.dev/releases`, group `dev.shadowsoffire`, artifacts `Placebo`, `ApothicAttributes`, `ApothicSpawners`, `ApothicEnchanting`, `Apotheosis`, version format `${mcVersion}-${version}` (e.g. `26.1.2-3.0.1`).
- Apotheosis also requires **Patchouli** (Vazkii). JEI and Jade are recommended (optional, runtime only).
- Licensing: Apotheosis / Apothic Attributes **code is MIT**, **assets are All Rights Reserved**, and the published jars are listed ARR. We **depend on** these mods; we never copy their code, textures, models, sounds or other assets, and never bundle their jars.
- Research from the 1.21 branch (must be re-verified on 26.1): `WorldTier.isUnlocked(player)` returns `ApothMiscUtil.hasAdvancement(player, tier.getUnlockAdvancement())` — each tier is unlocked by an advancement (`Apoth.Advancements.WORLD_TIER_*`). A player's tier is stored in a player data attachment and read with `WorldTier.getTier(player)`. Most content uses the tier of the nearest player. Apotheosis already scales enemies per tier through data-driven **Tier Augments**.

---

## Phase 0 — Inspect the project

1. Read `gradle.properties`, `build.gradle`, `settings.gradle`, `src/main/templates/META-INF/neoforge.mods.toml` (or wherever the MDK keeps it), and the example main class.
2. Report back briefly: mod id, group/package, NeoForge version, Java toolchain version, anything still left at MDK defaults (e.g. `examplemod`).
3. Run `java -version` and `.\gradlew.bat --version` to confirm Java 25 is used.
4. If mod id / name / package are still defaults, ask me for them (suggest options based on the project idea) and rename everything consistently, including the Java package and main class.

## Phase 1 — Dependencies

1. Look up the **latest released versions for Minecraft 26.1.2** of: Placebo, ApothicAttributes, ApothicSpawners, ApothicEnchanting, Apotheosis (read `maven-metadata.xml` from the Shadows Maven), and Patchouli (find its official Maven and coordinates). Do not guess versions — if you cannot reach a source, tell me and ask me to look it up.
2. Put versions in `gradle.properties` (e.g. `apotheosis_version=...`) and reference them from `build.gradle`.
3. Add the repositories and dependencies in `build.gradle`. Use compile-time dependencies for the Apothic/Apotheosis APIs we will code against; JEI and Jade only as runtime dependencies for testing (ask me if I want them).
4. Declare required dependencies in `neoforge.mods.toml` with `ordering = "AFTER"` for Apotheosis and Apothic Attributes (so our data overrides load after theirs), with correct version ranges.
5. Run `.\gradlew.bat build`. Fix any errors. Then ask me to run `.\gradlew.bat runClient` and confirm the game starts with all mods listed. Wait for my confirmation.
6. Explain in a few sentences what each change did (I'm learning Gradle).

## Phase 2 — Verify Apotheosis internals on 26.1.2

Using the dependency sources/jars Gradle downloaded (or the GitHub source for the matching branch/tag), check and write down — with exact class names, method signatures and resource paths:

1. How World Tiers are unlocked on 26.1 (still advancements? exact advancement ids and file paths under `data/apotheosis/advancement/`).
2. How to read a player's tier, and how "nearest player tier" is resolved.
3. Where Tier Augments are defined (data path) and whether they can be disabled or overridden by datapack.
4. The Apothic Attributes **API package**: which attributes exist (especially elemental damage / resistance, armor pierce/shred, etc.) and how to apply them to mobs.
5. How Apotheosis bosses / invaders spawn and whether their spawning is data-driven (could we restrict them to rings?).
6. Anything relevant to mob spawning or stat scaling that could conflict with our mod.

Summarize findings to me, flag anything that differs from the "Fixed technical facts" above, and list questions worth asking the Apotheosis author on Discord.

## Phase 3 — Design interview

Now interview me to turn the idea into a concrete design. Rules:

- Use the AskUserQuestion tool (or plain questions if unavailable), **at most 3–4 questions per round**, grouped by topic.
- For every question, propose a **recommended default** with a one-line reason, so I can just accept it.
- Don't ask what my description already answers. Use Phase 2 findings to make options concrete.
- After each topic, summarize the decisions in 2–4 bullets before moving on.
- If I say "you decide", pick the default and mark it as an assumption.

Topics to cover (adapt order and depth as needed):

1. **Rings** — shape (circle vs square/Chebyshev distance), ring width (fixed vs growing outward), number of rings or infinite with a cap, difficulty curve per ring (linear/exponential/stepped), which dimensions use rings (Nether coordinate scaling? End?), world spawn vs (0,0) as center.
2. **Regions** — what a "region" is technically: one biome, a biome tag/group, or a contiguous area found by flood-fill/sampling; how regions get IDs; how per-world weights are generated from the world seed; whether players can see their region (HUD, F3, command).
3. **Mob levels & base stats** — is there an explicit mob level number? Which stats scale (health, damage, armor, speed, knockback resistance, follow range, Apothic attributes)? Formula combining ring base + region modifier + World Tier bonus; level variance range; caps. Show level on nameplate?
4. **Elements** — which elements, what they do (damage type, resistances, on-hit effects), how they map to Apothic Attributes or custom attributes/damage types, how regions weight them, visual indication.
5. **Spawning overhaul** — modify vanilla spawns vs replace spawn tables; region-exclusive mobs; ring-exclusive mobs; how other mods' mobs are handled (tags/config); spawn caps and rates per ring; caves vs surface; spawners and structures.
6. **Bosses** — Apotheosis bosses/invaders, vanilla bosses, or our own; ring-locked spawning rules; how they're triggered (natural, summoned, structure).
7. **World Tiers integration** — ring → tier unlock mapping; "kill in ring N" vs "loot from ring N" (or both); keep, reduce or disable Apotheosis Tier Augments to avoid double scaling; what to do with the Wither requirement for Summit; multiplayer behaviour (per-player tiers, nearest-player rules).
8. **Rewards & loot** — does loot quality / affix rarity scale with ring and region? XP scaling?
9. **Configuration** — what lives in config files vs datapack JSON vs hardcoded; server-side vs client-side; can modpack makers redefine rings/regions?
10. **Multiplayer & performance** — dedicated server support, how often region lookups run, caching.
11. **Scope for v0.1** — the smallest playable slice to build first.

## Phase 4 — Write the documents

1. **`docs/DESIGN.md`** — the full design: overview, every decision from Phase 3 (with assumptions marked), formulas, data formats (example JSON), open questions, and the Phase 2 Apotheosis findings with class/resource references.
2. **`CLAUDE.md`** at the project root — concise (aim for under ~150 lines), written as instructions for future Claude Code sessions. Include:
   - One-paragraph project summary and a link to `docs/DESIGN.md` as the source of truth.
   - Tech stack and versions (MC 26.1.2, NeoForge, Java 25, ModDevGradle, dependency list).
   - Commands: `.\gradlew.bat build`, `runClient`, `runServer`, `runData` (if used), how to run tests.
   - Package / folder layout we will use (propose one: e.g. `ring/`, `region/`, `difficulty/`, `spawning/`, `element/`, `boss/`, `tier/`, `data/`, `config/`, `command/`, `network/`).
   - Coding conventions: NeoForge event bus usage, DeferredRegister for registries, data-driven where reasonable, server-side logic separated from client code, no client classes referenced from common code.
   - Working rules: build after every change and fix errors; keep changes small; one feature per session; update `docs/DESIGN.md` when a decision changes; commit after each working step with a clear message.
   - Licensing rules: depend on Apotheosis/Apothic mods, never copy their code or assets, never bundle their jars.
   - Teaching rules: I'm new to Java/NeoForge — explain new concepts briefly with C# comparisons, and link the relevant page on docs.neoforged.net.
   - Useful links: NeoForge docs (26.1), Apotheosis GitHub, Apothic Attributes GitHub, Shadows Maven.
3. Show me both files' key sections, ask for corrections, and apply them.

## Phase 5 — Plan and stop

1. Propose a **milestone plan** (5–10 milestones) from v0.1 to the full vision, each small enough for one or two sessions, each ending in something testable in-game (e.g. a `/ring` debug command showing ring, region and computed difficulty).
2. Add the plan to `docs/DESIGN.md` under "Roadmap".
3. Commit everything (`git add` + commit "Kickoff: dependencies, design doc, CLAUDE.md").
4. **Stop** and tell me what to ask for in the next session to start milestone 1.
