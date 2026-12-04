# MineScape

MineScape is a RuneScape-inspired Minecraft mod with shared RPG data and separate
Fabric and NeoForge integrations. The current implementation is a prototype,
not a complete OSRS/RS3 recreation; see [TODO.md](TODO.md) and
[ARCHITECTURE.md](ARCHITECTURE.md) for verified feature status and loader gaps.

## Modules

| Module | Purpose |
| --- | --- |
| `common` | Loader-neutral skill, XP, combat-formula, prayer, and economy logic |
| `fabric` | Fabric registration, server gameplay, client UI, networking, and datagen |
| `neoforge` | NeoForge registration, server gameplay, networking, config, and language datagen |

Shared static assets and data live in `common/src/main/resources`. Fabric's
datagen provider writes additional generated resource JSON to
`fabric/src/main/generated`. NeoForge datagen currently generates English
translations only; it does not generate matching recipes, models, loot tables,
or blockstates.

## Build and test

Minecraft 26.3 requires Java 25. The Gradle wrapper provisions the configured
Java toolchain when needed.

```powershell
.\gradlew.bat build
.\gradlew.bat :common:test
.\gradlew.bat :fabric:runDatagen
.\gradlew.bat :neoforge:runData
.\gradlew.bat :fabric:runClient
.\gradlew.bat :neoforge:runClient
.\gradlew.bat :neoforge:runGameTestServer
.\gradlew.bat :fabric:runGametest
```

`build` compiles and packages all modules; it does not launch a game. GameTest
coverage exercises altar/ore registration, Fletching validation and crafting,
and player-state persistence/cooldowns on both loaders. Networking,
combat-cancellation, and broader cross-loader parity tests remain open in
[TODO.md](TODO.md); the suite is not complete gameplay coverage.
Both loaders provide a skills journal/HUD and a Fletching table screen backed
by the shared recipe catalog. Server-side fletching checks levels and
materials, consumes inputs, creates the output, and awards XP. Bows and tagged
MineScape arrows use vanilla projectile flight and collision on both loaders;
arrow damage scales with Ranged level and arrow tier, and successful
MineScape-bow hits award Ranged and Hitpoints XP.
Fishing XP is awarded for fish catches, Cooking XP for edible furnace output,
and Firemaking XP when Flint and Steel lights a fire beside a log on both
loaders. Other skills still have implementation gaps listed in [TODO.md](TODO.md).
Melee combat shares its cooldown, weapon profiles, and hit/miss XP policy
across loaders; spell damage retains player attribution. NPC defence currently
uses a health-derived approximation plus Minecraft armor, not verified
RuneScape stats. Slayer tasks are available with `/minescape slayer tasks`
and `/minescape slayer assign <task>`; only matching kills advance the active
task and award its Slayer XP.
The loader HUDs and journals use the OSRS style guide's text palette and shadow
conventions. The local `.assets/MineScapeSprites` cache images are not packaged:
their redistribution rights and sprite-ID mapping are not documented.

## Local sprite library

The ignored `assets/` cache can be used as a private resource pack without
copying Jagex images into MineScape or its release artifacts. With Node.js and
Java 25 available, build it outside the repository:

```powershell
node .\scripts\build_minescape_sprite_pack.mjs --output "$env:APPDATA\.minecraft\resourcepacks\MineScapeSprites"
```

If that output folder already exists, choose another name or remove the old
pack yourself before rebuilding. In Minecraft, activate **MineScapeSprites**
under **Options > Resource Packs**, then press **O** in a world to open the
MineScape Sprite Library. Search covers names, categories, IDs, and tags;
the Category, Prev, and Next controls browse the full cache. The pack contains
all manifest-listed images and converts GIFs to their first frame. Existing
MineScape item textures are replaced only through explicit canonical item-ID
and category mappings; the builder also supplies external item models where
needed, while preserving the vanilla bow pull-state definitions. The Skills,
Prayers, Magic, Shop, and Fletching screens draw their matching sprites when
the pack is active and retain their text UI when it is not. These features work
on Fabric and NeoForge.

Shared item tags classify the registered ores, bars, weapons, armor, food,
runes, farming items, and fletching materials. MineScape blocks are also added
to the matching vanilla pickaxe, axe, and shovel mining tags.

The cache contains static 2D sprites, not entity geometry, animation data, or
gameplay definitions. It is therefore used for item/UI artwork and browsing;
blockstates, block textures, recipes, loot, test structures, and entity models
remain tied to the mod's existing definitions rather than being inferred from
unrelated icons.

This is a local-use workflow only. Do not commit the generated pack or
redistribute the cached images. The pack format is pinned to this project's
Minecraft 26.3 target.
