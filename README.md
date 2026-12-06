# Rings of Doom

A NeoForge mod for Minecraft **26.1.2** that turns exploration into the difficulty curve.
The further you travel from (0,0), the harder the mobs get.

> **Status: early development.** Milestone M1 (ring core) is done. Mobs are not scaled yet.
> Not ready for playing or modpacks.

## Planned features

- **Rings:** the world is split into Rings 0–20 by distance from (0,0). Every ring further out
  raises the base difficulty (roughly `n·log n`). The Nether and the End have their own ring layouts.
- **Regions:** seeded Voronoi cells combined with biome groups. Each region rolls its own weights
  per world for mob level, archetypes, elements and spawns.
- **Mob levels:** each mob gets a level, an archetype, affixes, elements and traits, built on
  Apothic Attributes.
- **World Tiers:** Apotheosis World Tiers add levels on top and are gated behind ring materials.
- **Endgame:** hard mobs, bosses and materials only exist in far rings. Rings 7+ need endgame gear.

The full design, every formula and the roadmap are in [docs/DESIGN.md](docs/DESIGN.md).

## Current state

| Milestone | Status |
|---|---|
| M1 Ring core: ring math for Overworld, Nether and End, ring params in server config, per-world snapshot, `/ringsofdoom info` | done |
| M2 Mob levels | next |
| M3 Regions (v0.1 release) | planned |
| M4+ Archetypes, elements, spawning, materials, bosses, endgame | planned |

### What works now

- `/ringsofdoom info` shows your position and dimension, your ring and progress through it, the
  distance to the next ring, and the ring difficulty (with the Nether multiplier applied).
- Ring layout settings live in the server config (`ringsofdoom-server.toml` in the world's
  `serverconfig` folder). On first start they are copied into the world
  (`data/ringsofdoom/ring_params.dat`), so later config edits don't reshuffle an existing world.
  Delete that file to re-layout a world.

Default Overworld layout: Rings 0–6 fit inside 10,000 blocks, then each ring is about 1.8× wider,
up to Ring 20 at the world edge. See the ring table in [DESIGN §2.2](docs/DESIGN.md#22-overworld-ring-formula).

## Requirements

| | Version |
|---|---|
| Minecraft | 26.1.2 |
| NeoForge | 26.1.2.130+ |
| Java | 25 |
| [Placebo](https://github.com/Shadows-of-Fire/Placebo) | 10.0.2+ (required) |
| [Apothic Attributes](https://github.com/Shadows-of-Fire/ApothicAttributes) | 3.1.0+ (required) |
| [Apotheosis](https://github.com/Shadows-of-Fire/Apotheosis) | 9.1.0+ (required) |

## Building from source

```powershell
.\gradlew.bat build       # compile, run unit tests, build the jar into build/libs
.\gradlew.bat test        # JUnit 5 tests only
.\gradlew.bat runClient   # start a dev client with the dependencies and JEI/Jade
.\gradlew.bat runServer   # start a dev dedicated server
```

On Linux/macOS use `./gradlew`. Gradle downloads the dependencies from the Shadows of Fire,
BlameJared and Modrinth Mavens. Dependency versions are in [gradle.properties](gradle.properties).

## License

Rings of Doom is licensed under the [MIT License](LICENSE).

The Gradle build files come from the [NeoForge MDK](https://github.com/NeoForged/MDK) and keep
their original MIT notice in [TEMPLATE_LICENSE.txt](TEMPLATE_LICENSE.txt).

This mod **depends on** Apotheosis, Apothic Attributes and Placebo by Shadows of Fire. It does not
include their code or assets. Their code is MIT, but their assets and published jars are
All Rights Reserved: download them from their official pages.

Minecraft is a trademark of Mojang. This project is not affiliated with Mojang or Microsoft.
