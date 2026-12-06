# Rings of Doom: Design

> **Source of truth** for what the mod does. When a decision changes, update this file in the same commit.
> `[A]` marks an **assumption** (a default chosen without explicit confirmation). Revisit these freely.
> `[verify]` marks a NeoForge or Apotheosis API that must be checked against 26.1.2 sources before use.

Minecraft 26.1.2 · NeoForge 26.1.2.130 · Java 25 · depends on Apotheosis 9.1.0, Apothic Attributes 3.1.0, Placebo 10.0.2.

## 1. Overview

Rings of Doom turns exploration into the difficulty curve:

- The world is divided into **rings** by distance from (0,0). Each ring further out raises the base difficulty, following roughly `n·log n`.
- The world is also divided into **regions**: seeded cells combined with biome groups. Each region has its own per-world weights for mob level, archetypes, elements and spawns.
- Mobs get an explicit **level**, an **archetype** and **affixes** (stat boosts, elements, traits), built on Apothic Attributes.
- Apotheosis **World Tiers** add levels on top and are gated behind ring progress.
- Hard mobs, bosses and materials only exist in hard rings. Endgame gear is required to survive Rings 7+.

**Ring numbering starts at 0.** Ring 0 is the centre and Ring 20 is the last overworld ring.

Several numbers the user gave as ordinals ("7th ring", "8th ring") are recorded below as 0-based labels: Ring 7 is the first ring outside the 10k base distance. `[A]` for each such label.

## 2. Rings

### 2.1 Shape and centre
Circle: `d = sqrt(x² + z²)` from (0,0) in block coordinates of the current dimension.

### 2.2 Overworld ring formula
Parameters (server config, snapshotted into world SavedData `data/ringsofdoom/ring_params.dat` when the world first starts, so later config edits don't reshuffle an existing world `[A]`). The snapshot holds the layout only (B, E, baseRings, totalRings, `netherScale`, End params). `netherDifficulty` is a balance knob and stays live config. To re-layout an existing world, delete that file.

| Param | Default | Meaning |
|---|---|---|
| `baseDistance` B | 10,000 | radius containing the base rings (typical server border) |
| `baseRings` | 7 | rings inside B (Rings 0–6) |
| `edgeDistance` E | 29,999,984 | vanilla world edge |
| `totalRings` | 21 | Rings 0–20 |

The continuous ring progress `f(d)` gives `ring = clamp(floor(f(d)), 0, totalRings - 1)`:

```
d <= B:          f = baseRings * (1 - (1 - d/B)^2)                  // easeOutQuad over the base area
B < d < 2E/3:    f = baseRings + ln(d/B) / ln(r)                     // geometric: each ring ~1.79x wider
                 r = (2E / (3B)) ^ (1 / (totalRings - 1 - baseRings)) // = 2000^(1/13) ≈ 1.7944
d >= 2E/3:       f = (totalRings - 1) + (d - 2E/3) / (E/3)           // last ring: 2/3 of edge -> edge (linear)
```

`f` is clamped to `[0, totalRings]`. `f - ring` is the progress through the current ring that `/ringsofdoom info` shows. In the last ring it grows linearly from 2E/3 to E, and the ring number is still clamped to `totalRings - 1`.

Every ring is wider than the one before it:

| Ring | From | To | Width | D(n) | Nether D (×1.2) |
|---|---|---|---|---|---|
| 0 | 0 | 742 | 742 | 0.69 | 0.83 |
| 1 | 742 | 1,548 | 807 | 2.20 | 2.64 |
| 2 | 1,548 | 2,441 | 892 | 4.16 | 4.99 |
| 3 | 2,441 | 3,453 | 1,013 | 6.44 | 7.73 |
| 4 | 3,453 | 4,655 | 1,201 | 8.96 | 10.75 |
| 5 | 4,655 | 6,220 | 1,566 | 11.68 | 14.01 |
| 6 | 6,220 | 10,000 | 3,780 | 14.56 | 17.47 |
| 7 | 10,000 | 17,944 | 7,944 | 17.58 | 21.09 |
| 8 | 17,944 | 32,200 | 14,255 | 20.72 | 24.87 |
| 9 | 32,200 | 57,780 | 25,580 | 23.98 | 28.77 |
| 10 | 57,780 | 103,682 | 45,902 | 27.33 | 32.80 |
| 11 | 103,682 | 186,049 | 82,367 | 30.78 | 36.94 |
| 12 | 186,049 | 333,851 | 147,802 | 34.31 | 41.17 |
| 13 | 333,851 | 599,070 | 265,219 | 37.91 | 45.50 |
| 14 | 599,070 | 1,074,986 | 475,916 | 41.59 | 49.91 |
| 15 | 1,074,986 | 1,928,983 | 853,996 | 45.33 | 54.40 |
| 16 | 1,928,983 | 3,461,415 | 1,532,432 | 49.14 | 58.96 |
| 17 | 3,461,415 | 6,211,250 | 2,749,835 | 53.00 | 63.60 |
| 18 | 6,211,250 | 11,145,624 | 4,934,374 | 56.92 | 68.30 |
| 19 | 11,145,624 | 19,999,989 | 8,854,365 | 60.89 | 73.07 |
| 20 | 19,999,989 | 29,999,984 | 9,999,995 | 64.91 | 77.89 |

### 2.3 Ring difficulty
`D(n) = (n + 1) · ln(n + 2)`, growing as `n·log n`. It is the input to the level formula in §4. It is computed in code (`RingMath.difficulty`). Packs tune levels through `k`, `m_dim` and the tier bonus in server config (§4.1). A datapack `ring_levels.json` that replaces the curve itself is deferred until a pack needs it `[A]`.

### 2.4 Dimensions

- **Nether:** same formula with `B/8` and `E/8` (equivalent to `f(8·d)`, config `netherScale = 8`), and difficulty multiplier `netherDifficulty = 1.2`.
- **End:** fixed widths, starting from a "hard" ring:
  ```
  d < 1000:   ring 7                          // main island = one step past the base area
  d >= 1000:  ring 8 + floor((d - 1000) / 5000)
  capped at ring 20
  ```
  So 1,000–6,000 is Ring 8, 6,000–11,000 is Ring 9, and so on. Ring 20 is reached around 61,000 blocks.
  Config: `endIslandRing = 7`, `endIslandRadius = 1000`, `endRingWidth = 5000`.
- **Other / modded dimensions:** treated like the Overworld with multiplier 1.0 `[A]`. A per-dimension data override comes later.

## 3. Regions

### 3.1 What a region is
- The world is split into **jittered Voronoi cells** (default cell size 768 blocks `[A]`). Each grid square of `cellSize` blocks holds one seed point at `hash(worldSeed, dimension, cellX, cellZ)`, kept 10–90% inside the square. The cell is the nearest seed point, found by checking the 5×5 squares around the position (always exact for that jitter range).
  - `cellSize` is server config `[regions] cellSize`, snapshotted into `data/ringsofdoom/region_params.dat` when the world first starts, like the ring layout. Delete that file to re-layout regions.
  - Hashing is our own SplitMix64 (`RegionHash`), so regions never change between Java versions. Changing it reshuffles every world.
- **Biome group:** the biome at the position (3D, so caves count) is mapped through `biome_groups` data, by biome tags or ids. The matching group with the highest `priority` wins; ties go to the lower id. No match → `ringsofdoom:other`.
  - Groups `[A]`: cave (100), snowy (60), mountain (50), badlands (45), desert, jungle, swamp (40), ocean incl. beaches and rivers (35), taiga (30), forest (20), plains incl. savanna (10), other (0); Nether: nether_wastes, nether_crimson, nether_warped, nether_soul_valley, nether_basalt (50), nether for modded Nether biomes (5); End: end.
- **Region key** = `(dimension, cellX, cellZ, biomeGroup)`. **Region seed** = `hash(worldSeed, key)`.
- Two forests in different cells are two different regions with different weights. Lookup is O(1) and needs no scanning.
- Profiles are cached per region key (LRU, 4096). Caches are cleared on `/reload` and when the server stops.

### 3.2 Per-world region profile (data base + seeded variance)
Each biome group has base weights in datapack JSON. A region rolls its profile from its seed, lazily, and caches it:

- `levelMult`: base × (1 ± variance), e.g. 0.9–1.1.
- `levelOffset` range: the region rolls its lowest offset from `min` and its highest from `max` (e.g. −1..+3). Each spawn picks a value in that range, which gives the per-region level spread.
- Element and archetype weights: each base × (1 ± `weight_variance`). One **dominant element** is picked by those weights and multiplied by `element_boost`. Affix weights and spawn weight multipliers join the profile in M4 and M6.
- `name`: adjective + group name, e.g. "Ashen Forest". **The adjective comes from the dominant element** (`elements/<id>.json` → `name_adjectives`), so the name hints at what the region's mobs do: an "Ashen" region favours fire. Falls back to the group's own `name_adjectives`, then to the bare group name. Traits get name themes the same way in M9 `[A]`.
- The roll order is part of the world format (`RegionRoller`): new rolls go at the end.

```json
// data/ringsofdoom/ringsofdoom/biome_groups/forest.json
{
  "biomes": ["#minecraft:is_forest", "minecraft:dark_forest", "minecraft:pale_garden"],
  "priority": 20,
  "name": "Forest",                         // optional; default lang key biome_group.<ns>.<id>
  "level_mult": { "base": 1.0, "variance": 0.1 },
  "level_offset": { "min": [-1, 0], "max": [1, 3] },
  "elements": { "poison": 30, "fire": 10, "cold": 5 },   // ids without namespace mean ringsofdoom:
  "archetypes": { "all_rounder": 40, "offensive": 30, "defensive": 30 },
  "weight_variance": 0.5,                   // optional, default 0.5
  "element_boost": 2.0,                     // optional, default 2.0
  "name_adjectives": ["Whispering"]         // optional fallback
}
```

```json
// data/ringsofdoom/ringsofdoom/elements/fire.json (M3 uses only these two fields; M5 adds damage, resistance, opposes)
{ "color": "#E8622C", "name_adjectives": ["Ashen", "Scorched", "Smouldering", "Cinder", "Burning"] }
```

### 3.3 Visibility
- A short **region title at the top centre of the screen** when entering a new ring or region:
  ```
        Ashen Forest
  ──────────────────────
     Ring 3  ·  Lv ~11
  ```
  - **Server sends data only** (`ringsofdoom:region_title` payload): ring, average level and region name (a Component, translated on the client). The client owns every visual choice: layout, colours, fade, duration.
  - Average level = level formula with the middle of the region's offset range, for **the receiving player's own** World Tier.
  - The server checks each player every 20 ticks. A title is sent when the (region, ring) pair changes, unless that pair was shown to the player within `[regions] titleCooldownSeconds` (60 `[A]`), which stops spam along biome or ring borders. Login, dimension change and respawn always show it.
  - Client (`ringsofdoom-client.toml` `[regionTitle]`): `enabled`, `seconds` (3 `[A]`, plus 0.3 s fade in and 0.8 s fade out). The title moves below boss bars when any are shown.
  - Shown in every dimension `[A]`.
- `/ringsofdoom info` shows ring, progress, D, region name, region profile and the computed level at the player's position. When the player looks at a mob, it shows that mob's level, archetype and affixes.

## 4. Mob levels and stats

### 4.1 Level formula
```
L = max(1, round(k · m_dim · D(ring) · regionMult) + regionOffset + tierBonus)
k = 1.5 [A]   m_dim = 1.0 overworld / 1.2 nether / 1.0 end
tierBonus (server config levels.tierBonus [A]): haven +0, frontier +3, ascent +6, summit +10, pinnacle +15
```
- `k`, the tier bonuses and the §4.2 per-level percentages are live server config (`[levels]`), read at each spawn. Changing them affects new spawns only.
- `regionMult` and the offset range come from the region profile at the spawn position (§3.2). Each spawn picks `regionOffset` uniformly from the range with the mob's random.
- During chunk generation the biome is read from the generating region, never from the `ServerLevel`, so a spawn can't wait on its own chunk.
- Tier comes from the **nearest player**, the same rule as Apotheosis (`level.getNearestPlayer(x,y,z,-1,false)`). With no player, the tier is Haven.
- Rough values: Ring 0 ≈ Lv 1, Ring 3 ≈ 10, Ring 6 ≈ 22, Ring 10 ≈ 41, Ring 20 ≈ 97.
- The level is computed **once at spawn** and stored in an entity attachment (`ringsofdoom:mob_data`: level, ring, tier), which is saved with the entity and synced to clients.
  - Main hook: `FinalizeSpawnEvent` at HIGH, before Apotheosis (LOW).
  - Fallback: `EntityJoinLevelEvent` at HIGH for monsters that arrive without `mob_data`. That covers Apotheosis invaders (`createBoss` + `addFreshEntity`, which may skip `finalizeSpawn`) and monsters saved before the mod was added, which get scaled on their next load by their current position `[A]`.
- Shown as "Lv N" above the mob under the crosshair, and in the Jade tooltip. It never changes the mob's real name, so it's safe with Apotheosis Elites and Invaders.

### 4.2 v0.1 scaling (temporary, replaced by §4.3)
`max_health × (1 + 0.08·(L−1))`, `attack_damage × (1 + 0.05·(L−1))` `[A]`. Applied as attribute modifiers with ids `ringsofdoom:level/*`. Health % is preserved.

### 4.3 Stat budget, archetypes and affixes (full system)
- **Budget:** `P(L) = L × pointsPerLevel` (data).
- **Archetypes** (data, weights per region) split the budget across stat categories:
  - *Offensive*: offence ×1.4, defence ×0.6.
  - *Defensive*: the reverse.
  - *All-rounder*: balanced, total ×0.8.
  - *Godlike*: Ring 8+ only `[A]`. Total ×2, plus 1–2 **signature** stats rolled to their cap (e.g. crit chance maxed).
- **Affixes** (data, world-rolled weights) spend budget points:
  - Vanilla stats: health, damage, armor, toughness, knockback resistance, follow range, **scale (size)**.
  - Apothic stats: crit chance/damage, armor & protection pierce/shred, dodge, life steal, etc.
  - Element damage and resistances (§5) and traits (§5.4).
- **Movement speed rules:**
  - Hard cap `speedCap = 0.414` (1.2 × baby zombie: 0.23 × 1.5 × 1.2).
  - The speed affix **costs 5× budget**. It's very rare before Ring 7 and common for Godlike mobs from Ring 7 on.
  - "Special Godlike" mobs may exceed the cap, up to `0.69` (2 × baby zombie).
  - Affixes never lower a mob below its own base speed. Mobs whose base is already above the cap get no speed affix `[A]`.
- Affix weights are **rolled per world** at world creation, from the seed, and biased per region.
- **Level scales affix values by percentage, not by flat additions.** The affix's rolled value is multiplied by a level factor:
  ```
  affixValue = baseValue × (1 + affixLevelScaling × (L − 1))      affixLevelScaling = 0.01 [A]
  ```
  Example: a 10% cold resistance affix at Lv 11 becomes 10% × 1.10 = **11%**, not 10% + 10% = 20%.
  - This applies to every affixed stat, including element resistances, crit chance and pierce.
  - Caps (speed cap, attribute max values) apply after scaling.

```json
// data/ringsofdoom/ringsofdoom/affixes/swift.json
{
  "stat": "minecraft:movement_speed",
  "operation": "add_multiplied_base",
  "value_per_point": 0.01,
  "cost_multiplier": 5.0,
  "weight": { "base": 2, "variance": 0.5 },
  "min_ring": 0,
  "common_from_ring": 7,
  "cap": 0.414,
  "godlike_cap": 0.69
}
```

## 5. Elements and traits

### 5.1 Elements

| Element | Damage source | Effect on hit | Notes |
|---|---|---|---|
| Fire | `apothic_attributes:fire_damage` | burn | reuse Apothic |
| Cold | `apothic_attributes:cold_damage` | slowness | reuse Apothic |
| Lightning | `ringsofdoom:lightning` | short stun / chain to nearby | ours |
| Poison / Nature | `ringsofdoom:poison` | damage over time + less healing (maybe Apothic `grievous`) | ours |
| Stone | `ringsofdoom:stone` | slowness; stone mobs are tanky and slow | ours |
| Acid | `ringsofdoom:acid` | reduces armor (Apothic `sundering`-like) | ours |
| Void | `ringsofdoom:void` | strips status effects | ours |
| Arcane | `ringsofdoom:arcane` | magic damage (like magic mods' base magic damage) | ours |
| Sculk | `ringsofdoom:sculk` | drains player XP | ours |

- Each of our elements has a damage attribute `ringsofdoom:<element>_damage`. It's dealt as an extra damage instance on physical hits, the same pattern Apothic uses for fire and cold.
- Damage types live in `data/ringsofdoom/damage_type/`.
- Visual indication: element-coloured nameplate level and ambient particles `[A]`.

### 5.2 Resistance (combines all three models)
1. **Rating attributes** `ringsofdoom:<element>_resistance` on every living entity, players included.
   - Reduction uses diminishing returns: `reduction = R / (R + 100)` `[A: K = 100]`. So 100 → 50%, 500 → 83%, 600 → 86%.
   - Applies to that element's damage type.
2. **Immunity tags:** entity tags `ringsofdoom:immune/<element>` (e.g. blaze → fire).
3. **Opposing pairs, for common elements only:** a hit from the opposing element deals bonus damage. Not every element needs a pair.
   - Confirmed: **fire ↔ cold**.
   - Further pairs among common elements are decided per element in data (`elements/<id>.json` → optional `"opposes": "<element>"`).
   - Rare and late elements (Void, Arcane, Sculk, Acid, Stone) have no pair by default `[A]`.

### 5.3 Counters
Every element and trait has a counter: our enchantments, or mod items (Curios, armors). Endgame **Godlike gear** (materials from Ring 7+) gives base protection against all damage types, upgradable towards 100% elemental protection along the same diminishing curve. Later milestones.

### 5.4 Traits (affix-like, data-driven, extensible)
- **Rusty:** hits drain armor and weapon durability.
- **Lord:** spawns or commands minions.
- **Exploding:** explodes on death (or at low HP `[A]`).
- More later. Implemented as a codec-typed registry so new trait types plug in.

## 6. Spawning

- **Modify + add**, never replace. Vanilla and modded biome spawn lists are kept, and entries are added, removed or reweighted per position (ring + region). Hook: NeoForge potential-spawns event `[verify]`.
- **Mob ring ranges:** every hostile type gets `min_ring`/`max_ring` in data. Easy mobs only appear in easy rings and hard mobs only in hard rings. Modded mobs without an entry spawn in all rings `[A]`.
- **Spawn rules** (datapack) add ring- and region-exclusive spawns:
  ```json
  // data/ringsofdoom/ringsofdoom/spawn_rules/wither_skeleton_badlands.json
  {
    "entity": "minecraft:wither_skeleton",
    "weight": 20, "min_group": 1, "max_group": 2,
    "rings": { "min": 5 },
    "biome_groups": ["badlands", "desert"],
    "placement": "surface",
    "mode": "add"
  }
  ```
- **Density:** monster spawn cap **+5% per ring, uncapped** (+100% at Ring 20). The mechanism (extra spawn attempts or local mob cap) is to be researched `[verify]`.
- **Scaling scope:** all MONSTER-category mobs from natural, chunk-gen, structure, spawner and Apotheosis spawns. Entity tag `ringsofdoom:no_scaling` excludes exceptions.
- **Spawner mobs** (vanilla spawners and Apothic Spawners, spawn reason `SPAWNER`) are scaled, but can **never drop**:
  - **ring-unlocking items**, meaning anything in a `ringsofdoom:ring_materials/ring_N_plus` tag used for World Tier gating (§8);
  - **any Ring 7+ tier item**.

  Implemented by marking spawner mobs in `mob_data` (`from_spawner = true`). The loot modifier strips items in the tag `ringsofdoom:spawner_blocked`, which includes all ring-unlocking tags and all Ring 7+ items. Gateways (§9) are the intended farm for top materials.
- **Rituals** (later): items that raise mob level in easy rings or raise a region's level temporarily, for better basic material drops (amount and quality).

## 7. Bosses

- **Apotheosis Invaders, controlled by us:**
  - Override `data/apotheosis/data_maps/dimension_type/invader_spawn_rules.json` to 0% for every tier, so Apotheosis never rolls them.
  - Our own roll picks from `InvaderRegistry` filtered by our `invader_rules` and calls `Invader.createBoss(...)`, then `ApothMobEvents.sendInvaderSpawnNotification(...)`. Both are public API.
  - Every invader gets a **minimum ring**.
  ```json
  // data/ringsofdoom/ringsofdoom/invader_rules/zombie_knight.json
  {
    "invader": "apotheosis:overworld/zombie_knight",
    "rings": { "min": 3 },
    "chance": { "base": 0.01, "per_ring": 0.002 },
    "biome_groups": ["plains", "forest"]
  }
  ```
- **Our own late-ring invaders:** written as extra invader JSON in our namespace (`data/ringsofdoom/apotheosis/apothic_invaders/`).
  - Examples: Giant Zombie (open: vanilla `minecraft:giant` has no AI) and Brood Mother spider (large scale + Lord trait).
- **Vanilla bosses:**
  - **Warden** and **Elder Guardian** need a minimum ring to spawn (data). Below it, the spawn is cancelled.
  - **Wither** and **Ender Dragon** are always allowed and scaled by the ring they're in `[A]`.
- **Triggers:**
  - Natural (chance by ring and region).
  - Summoned (items or rituals from ring materials).
  - Structures/arenas with higher difficulty (later, needs worldgen).

## 8. World Tiers integration

| Tier | Ring requirement | Apotheosis criteria |
|---|---|---|
| Haven | – | kept |
| Frontier | material from Ring 2+ | kept |
| Ascent | material from Ring 4+ | kept (incl. invader kill) |
| Summit | material from Ring 6+ | kept (incl. Wither) |
| Pinnacle | material from Ring 7+ (outside 10k or End) | kept (incl. Dragon) |

- **Proof = obtaining a ring material.** We override `data/apotheosis/advancement/progression/{frontier,ascent,summit,pinnacle}.json`, keep all their criteria and add:
  ```json
  "ring_material": {
    "trigger": "minecraft:inventory_changed",
    "conditions": { "items": [ { "items": "#ringsofdoom:ring_materials/ring_2_plus" } ] }
  }
  ```
  `ring_N_plus` tags contain every material from Ring N or further out. The criterion is added to `requirements`.
- **Monster Tier Augments disabled:** override all 15 `target: monsters` files (frontier 1, ascent 2, summit 6, pinnacle 6) under `data/apotheosis/apotheosis/tier_augments/` with `{"neoforge:conditions":[{"type":"neoforge:never"}]}`. Our `tierBonus` replaces them. Player augments stay.
- **Multiplayer:** tier comes from the nearest player (Apotheosis' rule). Players can still pick a lower unlocked tier, which is accepted.

## 9. Rewards and loot

- **Ring materials:** ring-exclusive drops from mobs at or above a ring and level. They're the core progression items, and later the crafting base for endgame gear.
- **Affix rarity bonus:** higher level adds luck to the kill's loot context, so Apotheosis rolls better rarities (mechanism `[verify]`).
- **XP:** `× (1 + 0.04·(L−1))` `[A]`.
- **Extra drops:** +1 roll of the mob's own loot table every 15 levels `[A]`.
- **Gateways to Eternity** (`dev.shadowsoffire:GatewaysToEternity:26.1.2-6.0.2`, optional): custom gates as the farmable way to get the best materials. Later milestone.

## 10. Configuration

| Where | What |
|---|---|
| `<world>/serverconfig/ringsofdoom-server.toml` (NeoForge `SERVER` config, one per save; new worlds copy `defaultconfigs/ringsofdoom-server.toml` if it exists) | ring params (B, E, baseRings, totalRings), nether scale & multiplier, End rules, `[levels]` (scaleMobs toggle, `k`, health/damage per level, tier bonus), `[regions]` (cellSize, titleCooldownSeconds), density per ring, speed caps, debug logging |
| datapack `data/ringsofdoom/ringsofdoom/` | `biome_groups/`, `archetypes/`, `affixes/`, `elements/`, `traits/`, `mob_rings/`, `spawn_rules/`, `invader_rules/` (M3 has `biome_groups/` and `elements/`; both reload with `/reload`) |
| datapack overrides of Apotheosis | `data/apotheosis/advancement/progression/*.json`, `data/apotheosis/apotheosis/tier_augments/**`, `data/apotheosis/data_maps/dimension_type/invader_spawn_rules.json` |
| `config/ringsofdoom-client.toml` | `[regionTitle]` enabled, seconds; later: nameplate level on/off, HUD options |

Modpack makers can redefine rings (via config), regions, levels and all content (via datapacks).

## 11. Multiplayer and performance

- Dedicated servers are fully supported. All logic is server-side, and the client only renders synced data (level, archetype, element colour, region title).
- Ring lookup is pure math. Region lookup is a seeded hash plus a biome lookup, with profiles cached per region key (LRU) `[A]`.
- Mob data is computed once at spawn and stored in an attachment. There is no per-tick work on mobs.
- Region-change detection runs per player every 20 ticks `[A]`.

## 12. v0.1 scope

Rings (all 3 dimensions) + levels (ring + region + tier) + health/damage scaling + regions (cells, biome groups, profiles, enter title) + `/ringsofdoom info` + Jade "Lv N" + monster Tier Augments disabled.

**Not in v0.1:** archetypes and affixes, elements, spawning changes, bosses, loot and materials, tier gating.

## 13. Open questions

1. Which common elements besides fire↔cold get opposing pairs (§5.2), and the exact effects of Void, Arcane and Sculk.
2. Density mechanism: extra spawn attempts or a local mob cap mixin?
3. Giant Zombie: custom AI goal for `minecraft:giant`, or a scaled zombie?
4. Exact item list of ring-unlocking and Ring 7+ items (the `ringsofdoom:spawner_blocked` tag).
5. Exact budget numbers (`pointsPerLevel`, archetype multipliers) once v0.1 is playtested.
6. ~~Should region titles show in the Nether and End?~~ Yes for now `[A]` (§3.3); revisit after playtesting.
7. Endgame gear and enchant list (counters per element and trait).
8. Answers to the Discord questions below may simplify invader ring-locking and tier gating.

## Apotheosis findings (verified 2026-12-05)

Verified against the sources jars of **Apotheosis 26.1.2-9.1.0**, **Apothic Attributes 26.1.2-3.1.0** and **Placebo 26.1.2-10.0.2** from `https://maven.shadowsoffire.dev/releases`. Re-verify after upgrading any of them.

Paths below: `data/<ns>/...` are datapack resource paths. Java classes are under `dev.shadowsoffire.apotheosis` (abbreviated `apoth.`) and `dev.shadowsoffire.apothic_attributes` (abbreviated `aa.`).

### 1. World Tier unlocking

- `apoth.tiers.WorldTier` is an **enum** with 5 values: `HAVEN`, `FRONTIER`, `ASCENT`, `SUMMIT`, `PINNACLE` (serialized lower-case).
- Unlocking is still advancement-based:
  - `public static boolean isUnlocked(Player player, WorldTier tier)` → `ApothMiscUtil.hasAdvancement(player, tier.getUnlockAdvancement())`.
  - **Differs from 1.21 notes:** it is a static method that takes the tier as a parameter.
- Advancement ids are in `Apoth.Advancements.WORLD_TIER_*`: `apotheosis:progression/{haven,frontier,ascent,summit,pinnacle}`.
- Files: `data/apotheosis/advancement/progression/{root,haven,frontier,ascent,summit,pinnacle}.json`. Criteria, all required (AND):

  | Tier | Criteria |
  |---|---|
  | haven | any affixed item in inventory (`minecraft:inventory_changed` + `apotheosis:affixed_item`) |
  | frontier | Common+ rarity item equipped in head, chest, legs, feet and hand (`apotheosis:equipped_item`) |
  | ascent | Uncommon+ in all 5 slots **and** kill an invader (`minecraft:player_killed_entity`, `type_specific: apotheosis:is_invader`) |
  | summit | Rare+ in all 5 slots **and** kill the Wither |
  | pinnacle | Epic+ in all 5 slots **and** kill the Ender Dragon |

- These are plain datapack JSON files. **We can override them** by shipping the same path in our mod, which loads `AFTER` Apotheosis. For example, we can add a custom criterion trigger such as `ringsofdoom:killed_in_ring`.
- Switching tier: client `WorldTierSelectScreen` → `net.WorldTierPayload.handleServer`, which checks `AdventureConfig.enableManualWorldTierChanges` and `WorldTier.isUnlocked`, then calls `WorldTier.setTier(player, tier)`.
  - Players can freely pick **any unlocked tier, including a lower one**.
  - There is also `commands/WorldTierCommand`.

### 2. Reading a player's tier and "nearest player"

- `public static WorldTier getTier(Player player)` reads the attachment `Apoth.Attachments.WORLD_TIER` (`apotheosis:world_tier`, default `HAVEN`, `copyOnDeath`). For fake players it resolves the real player with the same UUID.
- `public static void setTier(Player, WorldTier)` swaps PLAYER-target augments and sends `WorldTierPayload`.
- Content generation uses `apoth.tiers.GenContext(RandomSource rand, WorldTier tier, float luck, ResourceKey<Level> dimension, Holder<Biome> biome, Set<String> stages)`.
  - Factories: `forPlayerAtPos(rand, player, pos)`, `forPlayer(player)`, `forLoot(LootContext)` (THIS_ENTITY / ATTACKING / DIRECT_ATTACKING / LAST_DAMAGE_PLAYER), `standalone(...)`.
  - **Biome is taken from the spawn position**, while tier and luck come from the player.
- "Nearest player" for mob spawns: `level.getNearestPlayer(x, y, z, -1, false)`. The distance is **unbounded** (-1), so the closest player anywhere in the dimension counts.
  - Used in `mobs.ApothMobEvents.finalizeMobSpawns` and in `AdventureEvents.applyMissedTierAugments`.
- Game stages: `compat.GameStagesCompat.getStages` is **stubbed and always returns `Set.of()` on 26.1** (`// TODO`). Stage constraints therefore never match anything.

### 3. Tier Augments

- `apoth.tiers.augments.TierAugmentRegistry` is a Placebo `DynamicRegistry`.
  - Data path: **`data/<ns>/apotheosis/tier_augments/**/*.json`**. Built-ins are in `data/apotheosis/apotheosis/tier_augments/<tier>/<name>.json`.
- Built-in types: `apotheosis:attribute` (`AttributeAugment`) and `apotheosis:damage_reduction` (`DamageReductionAugment`).
  - `public static final SubtypedSerializer<TierAugment> SERIALIZER` is public "so external mods can register additional TierAugment subtypes", so we could add a ring-aware type.
- Interface `TierAugment`: `tier()`, `target()` (`PLAYERS` | `MONSTERS`), `sortIndex()`, `apply(ServerLevelAccessor, LivingEntity)`, `remove(...)` (only unwound for players), and `getDescription(...)`, which is shown in the tier select screen.
- Built-in **MONSTER** augments (flat, applied to every mob based on the nearest player's tier):

  | Tier | armor | armor_toughness | apothic armor_pierce | apothic prot_pierce | physical / magic reduction |
  |---|---|---|---|---|---|
  | haven | – | – | – | – | – |
  | frontier | +4 | – | – | – | – |
  | ascent | +8 | – | +5 | – | – |
  | summit | +12 | +10 | +15 | +10 | 10% / 10% |
  | pinnacle | +16 | +20 | +25 | +20 | 15% / 15% |

  There is **no max health or damage scaling** in the built-in monster augments.
- Built-in PLAYER augments: `experience_gained` and `luck` multipliers from frontier upward, plus `apothic_enchanting:max_eterna` penalties.
- When they're applied:
  - In `ApothMobEvents.finalizeMobSpawns` (`FinalizeSpawnEvent`, priority **LOW**). The mob's health % is preserved.
  - In `AdventureEvents.applyMissedTierAugments` (`EntityJoinLevelEvent`) for entities without the `TIER_AUGMENTS_APPLIED` attachment.
- **Disabling or overriding:** ship a file at the same path.
  - To disable one, use `{"neoforge:conditions":[{"type":"neoforge:never"}]}`. Placebo logs an error for empty `{}` files, so don't use those.
  - Values can be replaced the same way. Our mod must load `AFTER` Apotheosis, which is already declared.

### 4. Apothic Attributes API

- Package: `dev.shadowsoffire.apothic_attributes.api`. It contains `ALObjects`, `ALCombatRules`, `AttributeHelper`, `AbilityCooldowns` and `CooldownTracker`.
- `ALObjects.Attributes` (all `Holder<Attribute>`, namespace `apothic_attributes`):
  - `armor_pierce` (0–1000, flat)
  - `armor_shred` (% , max 2.0)
  - `prot_pierce` (0–34)
  - `prot_shred` (max 0.9)
  - `fire_damage`, `cold_damage` (flat bonus damage, 0–1000)
  - `crit_chance` (base 0.05), `crit_damage` (base 1.5)
  - `current_hp_damage`, `life_steal`, `overheal`, `ghost_health`, `dodge_chance`
  - `arrow_damage`, `arrow_velocity`, `projectile_damage`, `draw_speed`
  - `experience_gained`, `healing_received`, `elytra_flight`, `cooldown_reduction`
- **All of these are added to every living entity type** (`ApothicAttributes.applyAttribs`, `EntityAttributeModificationEvent`), so mobs can receive modifiers directly with vanilla `AttributeInstance.addPermanentModifier`.
- **Elements:**
  - Only `fire_damage` and `cold_damage` exist, with damage types `apothic_attributes:fire_damage` / `cold_damage`.
  - They're dealt as extra damage instances on *physical* hits from a direct living attacker (`impl.AttributeEvents.meleeDamageAttributes`, `LivingIncomingDamageEvent` LOWEST). This works for mobs as attackers too.
  - On-hit effects: fire sets the target on fire for `10 × dmg` ticks. Cold applies Slowness (duration `min(150, 15 × dmg)`, amplifier `log2(dmg / 5)`).
  - **There are no elemental resistance attributes.** We need our own attributes, or damage-type based reduction, for resistances and for any extra elements.
- Damage type tags: `apothic_attributes:is_non_physical`, `apothic_attributes:cannot_critically_strike`. Apothic also adds to `neoforge:is_magic`, `neoforge:is_physical` and `minecraft:bypasses_armor`.

### 5. Bosses: Invaders, Elites and Augmentations (renamed since 1.21)

All of these are Placebo dynamic registries under `data/<ns>/apotheosis/<name>/`:

- **Invaders** (formerly "bosses"): `apothic_invaders/` (12 overworld, 6 nether, 5 end). Each file has `basic_data` (`name`, `weights`, `constraints`, `valid_gear_sets`, `bonus_loot`), `entity`, `size`, and `stats` per rarity (attribute modifiers, effects, enchant levels).
  - Spawning (`ApothMobEvents.trySpawnInvader`): only on `NATURAL` / `CHUNK_GENERATION` spawns of a `Monster`. The spawn rolls `InvaderSpawnRules.spawnChances[tier]`, which comes from the **data map** `data/apotheosis/data_maps/dimension_type/invader_spawn_rules.json` (overworld: haven 0, frontier 0.018 … pinnacle 0.03).
  - It then picks with `InvaderRegistry.INSTANCE.getRandomItem(ctx)`, which uses tier weights and `Constraints`.
  - The original spawn is cancelled. There's a per-player cooldown (attachment `INVADER_COOLDOWN`, default 3600 ticks), and the cooldown is shared by nearby players on the same tier.
- **Elites** (formerly "minibosses"): `apothic_elites/`. They are rolled in `finalizeMobSpawns` and transformed later in `EntityJoinLevelEvent` (LOWEST). They're marked with persistent data `apoth.miniboss`.
- **Augmentations**: `apothic_augments/` (e.g. `random_affix_items`). Applied with a per-entry chance in `finalizeMobSpawns`.
- **Rogue spawners**: worldgen feature `apotheosis:rogue_spawner`, data in `rogue_spawners/{brutal,swarm}`.
- `apoth.tiers.Constraints(tiers, dimensions, biomes, stages)` has **no position, distance or custom predicate**.
  - **Rings cannot be expressed in Apotheosis data.** Biomes can, so regions partly can.
  - To ring-lock invaders we need our own code: for example, cancel or replace in `FinalizeSpawnEvent` at a higher priority than LOW, or discard in `EntityJoinLevelEvent`. A spawned invader is only marked with `apoth.boss = true` and `apoth.boss.rarity`; **its registry id is not stored on the entity**.
- No Apotheosis event is fired when an invader or elite is selected.

### 6. Possible conflicts with our mod

- **Double scaling:** Apotheosis applies Tier Augments (armor, pierce, reduction), Augmentations, Elites and Invaders to the same `FinalizeSpawnEvent` (LOW). Our ring/region scaling should run at NORMAL/HIGH, before Apotheosis, and add *base* stats. Apotheosis keeps the health ratio, so max-health changes made earlier carry through.
- **Invaders are created as new entities** (`Invader.createBoss`) and added with `addFreshEntityWithPassengers`. To scale them by ring we must also hook `EntityJoinLevelEvent` and mark entities as already scaled, for example with our own attachment.
- **"Nearest player" is dimension-wide.** In multiplayer, Apotheosis' tier source and our ring source can come from different players. Our ring is based on the spawn position, which avoids this.
- Spawns without a player context are skipped by Apotheosis (no player = no tier). Ours do not need a player.
- `AdventureConfig.enableManualWorldTierChanges` (default true): players can downgrade their tier.
- Apothic Spawners: mobs from spawners arrive with `EntitySpawnReason.SPAWNER`. Decide whether rings scale them.

### Questions for the Apotheosis author (Discord)

1. Could `Constraints` / `GenContext` get a position (`BlockPos`), or could an event or extension point be added, so other mods can filter invaders, elites and augments by location (rings)?
2. `GameStagesCompat` is stubbed on 26.1. Are there plans for a generic "context tags" provider that other mods could fill (e.g. `ringsofdoom:ring_3`)?
3. Is overriding `data/apotheosis/advancement/progression/*.json` the supported way to change World Tier unlock requirements, or will tiers move to a dedicated data format?
4. Is `TierAugmentRegistry.SERIALIZER` considered stable API for registering custom `TierAugment` types?
5. Are elemental resistance attributes (fire/cold resist) planned for Apothic Attributes?
6. Could invaders store their registry id on the entity (like elites do), so other mods can identify which invader spawned?
7. Is the Apothic Enchanting renumbering (4.0.0-beta → 2.x releases) intentional, and is 2.x the line to depend on?

## Roadmap

Each milestone is 1–2 sessions and ends with something testable in-game. v0.1 = M1–M3.

| # | Milestone | Delivers | Test in-game / automated |
|---|---|---|---|
| M1 | **Ring core** | `ring/RingMath` (pure Java: overworld, nether, end), ring params in server config + world SavedData snapshot, JUnit setup, `/ringsofdoom info` (ring, progress, D) | JUnit tests for the ring table in §2.2; `/tp 5000 100 0` then `/ringsofdoom info` → Ring 5 |
| M2 | **Mob levels** | `ringsofdoom:mob_data` attachment, level formula (ring + tier via `WorldTier.getTier`), v0.1 health/damage scaling in `FinalizeSpawnEvent` (priority above Apotheosis' LOW), monster Tier Augments disabled (data), Jade "Lv N" | spawn zombies in Ring 0 vs Ring 6; Jade shows Lv; `/ringsofdoom info` on looked-at mob shows level and modifiers |
| M3 | **Regions** (v0.1 release) | biome groups data, Voronoi cells, seeded region profiles, region level mult/offset in formula, region-enter title (network payload), region in `/ringsofdoom info` | walk across biomes and cells → titles appear; same seed gives same regions after restart |
| M4 | **Archetypes & affixes** | budget system, archetype + affix registries (datapack), world-rolled weights, %-based level scaling of affix values, speed cap rules, size affix, crosshair nameplate "Lv N" | `/ringsofdoom spawn <entity> <ring>` debug command; inspect affixes |
| M5 | **Elements I** | resistance rating attributes (R/(R+100)), our damage types, fire/cold integration + fire↔cold opposing pair, Lightning, Stone, Acid, immunity tags, element visuals | elemental mobs hit you; resistance values in Apothic attributes GUI |
| M6 | **Spawning** | mob ring ranges, spawn rules JSON, density +5%/ring, spawner tagging + `no_scaling` tag | ring-exclusive mobs appear only in their rings; spawn counts per ring |
| M7 | **Ring materials & tier gating** | material items per ring band, loot modifiers (materials, luck bonus, XP, extra drops), spawner block (no ring-unlocking or Ring 7+ items from spawner mobs), Apotheosis advancement overrides | pick up a Ring 2 material → Frontier unlockable; spawner zombie in Ring 7 never drops blocked items |
| M8 | **Invaders & vanilla bosses** | take over invader spawning (data map override + `invader_rules`), our own invader JSON, Warden/Elder Guardian min ring, Wither/Dragon scaling | invaders only appear at/after their min ring |
| M9 | **Elements II, traits, Godlike** | Poison, Void, Arcane, Sculk; Rusty, Lord, Exploding; Godlike archetype + signature stats | Ring 8+ shows Godlike mobs with maxed signature stats |
| M10+ | **Endgame** | Ring 7+ materials → Godlike gear with upgradable elemental protection, counter enchants/Curios, rituals, Gateways integration, structures/arenas, Giant Zombie & Brood Mother | separate planning session per feature |
