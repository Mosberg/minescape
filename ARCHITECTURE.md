# MineScape architecture and implementation status

This document describes the code and resources that exist in the repository,
not the full RuneScape-inspired design prompt. It is an implementation snapshot;
check the code and tests when making changes.

## Project layout

| Path | Responsibility |
| --- | --- |
| `common/src/main/java/.../content` | Shared content declarations and registration contract |
| `common/src/main/java/.../rpg` | Skill data, XP table, combat formulas, prayers, spells, economy |
| `common/src/main/resources` | Shared static assets, recipes, loot, tags, and GameTest data |
| `common/src/test` | Loader-neutral JUnit tests |
| `fabric/src/main/java/.../fabric` | Fabric entrypoint, events, attachments, networking, commands |
| `fabric/src/main/java/.../fabric/client` | Fabric skills journal, HUD, fletching screen, client packet handlers |
| `fabric/src/main/java/.../fabric/datagen` | Fabric models, blockstates, item definitions, selected loot/recipes, language |
| `fabric/src/main/generated` | Fabric datagen output |
| `neoforge/src/main/java/.../neoforge` | NeoForge registration, events, attachments, networking, commands |
| `neoforge/src/main/resources/META-INF/neoforge.mods.toml` | NeoForge metadata template, expanded during resource processing |

`common` is compiled into both loader modules and must remain free of
`net.fabricmc`, `net.neoforged`, and `net.minecraftforge` imports. Fabric and
NeoForge share registry identifiers through `ModContent`, but each has its own
event, networking, attachment, and client integration.

## Shared RPG model

`Skill` declares 24 OSRS-style skills, including Sailing, with Hitpoints starting
at level 10. This is a data model; it does not mean all 24 skills have an
activity or XP event wired up.

`XpTable` implements the OSRS level curve to level 99 and a 200,000,000 XP cap.
Its combat-level calculation uses the best of melee, ranged, or magic combat
contributions plus Defence, Hitpoints, and Prayer. `PlayerSkillsData` stores
skill XP, prayer state, coins, and a lodestone location, and serializes that
state for loader-specific player storage.

`CombatCalculator` is a set of loader-neutral melee/ranged roll and max-hit
helpers. It does not implement a full combat engine: custom attack timing,
ranged accuracy rolls, magic accuracy, NPC-specific defence data, combat
styles, and weapon special attacks are not integrated.

## Content and gameplay that are wired up

The shared registry declarations contain five ore-vein blocks, four functional
blocks, and prototype items for ores, bars, weapons, armor, food, runes, and
fletching. Content registration is shared by name; behavior and client support
are not fully equivalent across loaders.

Current server gameplay paths include:

- Mining XP and level requirements for the registered ore veins, plus XP for a
  limited set of vanilla ores.
- Woodcutting XP when tagged log blocks are broken.
- Smithing through the RuneScape Anvil, prayer from burying bones, Prayer Altar
  restoration, and prayer drain on a 40-server-tick interval.
- Spellbook actions for Wind Strike, Fire Strike, High Alchemy, and Home
  Teleport, with rune checks.
- A basic GP pouch, shop purchase actions, and simple monster drops.
- A persistent quest framework with a single starter objective: mine three
  MineScape copper ore veins for a one-time Mining XP reward. Progress and
  completion are server-authoritative and exposed through `/minescape quest`
  and `/minescape quest start <id>`.
- A Runecrafting Altar that consumes one Rune Essence to create one Air Rune
  and award 5 Runecrafting XP. The first recipe requires level 1; overflowing
  outputs are dropped into the world rather than deleted.
- Custom melee attack rolls for player-initiated attacks, with weapon Attack
  requirements, accuracy, max-hit rolls, and basic combat XP.
- Level-gated Slayer assignments with matching monster progress, task
  completion, persistence, and task XP.
- Fishing XP for actual caught fish, Cooking XP when a player takes edible
  furnace output, and Firemaking XP when Flint and Steel successfully lights a
  fire adjacent to a log.
- Vanilla bow and arrow projectile combat on both loaders. MineScape arrow
  damage uses the attacker's Ranged level and arrow tier; successful hits from
  MineScape bows award Ranged and Hitpoints XP. Vanilla projectile flight,
  collision, and accuracy are retained.

The custom combat path replaces the normal player attack against living
entities. NPC defence is currently a generic placeholder; player armour,
weapon special attacks, attack cooldowns, combat triangle rules, and complete
player-defense effects are not modeled. Protect from Melee blocks direct melee
damage from non-player attackers and applies the OSRS-style PvP multiplier only
to the custom player melee path. Thick Skin contributes to Defence in that
custom PvP path; it is not a general incoming-damage reduction.

Fishing and furnace Cooking use loader-specific server hooks; Flint-and-Steel
Firemaking uses a small server-safe mixin on both loaders. Fishing awards XP
only for fish-tagged or known vanilla fish items, cooking only for edible
outputs, and XP scales with stack count. Fletching uses a shared recipe
catalog; both loaders open a client screen and validate level/material
requirements server-side before consuming inputs, creating output, and awarding
XP. The table currently uses Minecraft's crafting-table model. Other skill XP
helpers may still be callable methods without implemented activities.

## Loader and client differences

| Area | Fabric | NeoForge |
| --- | --- | --- |
| Player data | Fabric player attachment | NeoForge string attachment |
| Server event hooks | Fabric API callbacks and focused mixins | NeoForge event bus and focused mixin |
| Skills UI and HUD | Implemented | Implemented |
| Client skills/XP packet handling | Updates client state and HUD | Updates client state/HUD and opens Fletching UI |
| Fletching table | Shared recipe catalog, screen, and server actions | Shared recipe catalog, screen, and server actions |
| Data generation | Models, blockstates, item definitions, block loot, selected recipes, English language | English language provider only |

Static shared resources in `common/src/main/resources` are available to both
loaders. Fabric datagen output is additional; NeoForge does not currently
generate matching models, blockstates, loot tables, or recipes. Do not infer
loader parity from shared registry IDs.

## Tests and verification limits

`MineScapeRpgTest` covers XP thresholds, combat formulas, ranged-arrow damage,
serialization, XP capping, coin overflow handling, and economy data.
`FletchingRecipesTest` checks shared recipe definitions and requirements. The
`minescape_altar_and_ores` GameTest checks Prayer Altar light emission, bow and
arrow registration, and an XP-table level-up; it does not exercise a real
player's fletching transaction or multiplayer combat. These tests are smoke
coverage, not a feature-complete parity suite.

## Metadata and commands

Mod and dependency versions are maintained in `gradle.properties`. Both loader
metadata files use quoted Gradle expansion placeholders. Keep NeoForge TOML
placeholders quoted; bare `${...}` values are invalid TOML and trigger editor
diagnostics.

```powershell
.\gradlew.bat build
.\gradlew.bat :common:test
.\gradlew.bat :fabric:runDatagen
.\gradlew.bat :neoforge:runData
.\gradlew.bat :fabric:runClient
.\gradlew.bat :neoforge:runClient
.\gradlew.bat :neoforge:runGameTestServer
```

Minecraft 26.3 requires Java 25. `build` compiles and packages all modules but
does not launch a client. Data generation can change generated resources and
should be reviewed before committing its outputs.
