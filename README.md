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

Run `.\gradlew.bat :fabric:syncGeneratedAssetsToCommon` after changing registered
content or its model definitions. It runs Fabric datagen, then copies the
generated item definitions, item/block models, and blockstates into the shared
resources used by both loaders. MineScape items use custom extruded sprite
models and display transforms; placeable blocks use dedicated geometry, with
separate age models for the farming patch and pull-state models for bows.
Validate registered-model coverage with `node .\scripts\test_minescape_models.mjs`.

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
MineScape's client UI uses its own slate, copper, and teal visual system. The
HUD shows combat/total levels, coins, Prayer, Slayer task progress, and recent
XP gains; press **H** (rebindable) to hide or restore it, and **K** to open the
MineScape Journal. The journal, fletching screen, and sprite library share the
same framed panels and progress-bar treatment. The aligned local image cache is
private-use-only; it is used by the external resource-pack builder and never
packaged in mod artifacts.

## Local sprite library

The ignored `assets/canvas_resized_aligned_item` and
`assets/canvas_resized_aligned_gui` trees supply the aligned item and UI
textures. The builder also reads category and display-name metadata from
`assets/items` and `assets/gui`. With Node.js and Java 25 available, build the
private resource pack outside the repository:

```powershell
node .\scripts\build_minescape_sprite_pack.mjs --output "$env:APPDATA\.minecraft\resourcepacks\MineScapeSprites"
```

The pack includes the aligned item texture/model/definition resources, the 87
aligned GUI icons, and a searchable catalog for the MineScape Sprite Library.
The Skills, Prayers, and Magic screens load their icons from the `gui` texture
directory. Only explicitly mapped, registered MineScape items receive
canonical item overrides; the other cached sprites are browseable library
assets, not newly registered gameplay items. The aligned cache and generated
pack remain local-only and are never copied into the mod JAR.

If that output folder already exists, choose another name or remove the old
pack yourself before rebuilding. In Minecraft, activate **MineScapeSprites**
under **Options > Resource Packs**, then press **O** in a world to open the
MineScape Sprite Library. Search covers names, categories, IDs, and tags;
the Category, Prev, and Next controls browse the full cache. The pack contains
all local aligned image assets. Existing MineScape item textures are replaced
only through explicit canonical item-ID and category mappings; generated
overrides preserve the vanilla bow pull-state definitions. The Shop and
Fletching screens retain their text UI; the Skills, Prayers, and Magic screens
use their aligned icons when available and remain usable without the pack.
These features work on Fabric and NeoForge.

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

## Image canvas resizer

The standalone image browser scans folders incrementally and presents a paged
thumbnail gallery, search filter, and multi-selection. Set the canvas width and
height, then choose **Keep pixels** (crop/pad without scaling), **Fit inside**
(preserve aspect ratio), or **Stretch**. Configure whole-image placement and
independently align the bounds of nontransparent pixels to the left/center/right
and top/middle/bottom of the output canvas. **Keep** leaves that axis at its
current offset. Choose a scaling filter (nearest-neighbor is recommended for
pixel art), background (`auto`, `transparent`, or a `#RRGGBB` color), output
format, JPEG/WebP quality, thumbnail/page sizes, and how existing names are
handled (stop, skip, overwrite, or create numbered copies; stopping on
conflicts is the default). Batch jobs run in the background with progress and
cancellation. Preferences are saved to
`~/.minescape_image_canvas_resizer.json`. Animated images and multi-page TIFFs
use their first frame; GIFs save as PNG when keeping the source format.

For Minecraft-ready files, choose an export type and texture size. The utility
writes PNGs into `assets/<namespace>/textures/{item,block,entity,gui}/` using
lowercase, resource-safe filenames. Set the output folder to a mod's resource
root (for example `common/src/main/resources`) to place files directly in the
project. Item and block exports can optionally generate simple Minecraft 26.3
item definitions and models; block exports also create a basic cube blockstate.
These templates are not suitable for special renderers, directional/stateful
blocks, or items with custom models. They do not register new game content, and
generated JSON can replace same-name definitions, so leave the option off when
you only need a texture or an existing definition. Content alignment works on
alpha-visible pixels, so use a transparent background for sprite alignment.

Install Pillow once, then launch the GUI:

```powershell
python -m pip install Pillow
python .\scripts\image_canvas_resizer.py
```

You can optionally pass the image folder to scan at startup:

```powershell
python .\scripts\image_canvas_resizer.py "C:\path\to\images"
```

Run the utility's image-operation tests with:

```powershell
python -m unittest .\scripts\test_image_canvas_resizer.py
```
