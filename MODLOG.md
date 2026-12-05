# Crash 1: World creation hangs on Minecraft 26.3

- **Symptom:** Fabric and NeoForge clients remain on “Preparing for world creation” and fail when opening world creation.
- **Evidence:** Both client logs report a `minecraft:test_instance` registry error for `minescape:minescape_altar_and_ores`; `TestData.CODEC` reports the missing `environment` key. The attached Fabric crash report is a shutdown watchdog report, not the original cause.
- **Cause:** The shared test-instance JSON omitted the required test environment registry reference.
- **Fix:** Set `environment` to the vanilla `minecraft:default` environment in the common test-instance resource.
- **Versions:** Minecraft 26.3; Fabric Loader 0.20.1; NeoForge 26.3.0.119.
- **Verification:** Full Gradle build succeeded; NeoForge GameTests passed (2/2); both Fabric and NeoForge rebuilt resources contain the corrected environment reference, and fresh client logs contain no registry-load failure.

## Implementation and reference audit

- **Scope:** Compared the requested RuneScape-inspired scope with shared Java,
  both loader modules, static resources, datagen providers, tests, and the
  project documents. This pass corrects confirmed mismatches; it does not
  implement the full feature backlog.
- **Code findings at audit start:** `Skill` lists 24 skills, but many do not have registered
  activities. Fishing, Cooking, and Firemaking XP helpers have no gameplay
  event hooks. Slayer currently awards a fixed reward for any monster kill.
  Fabric has a skills HUD/journal and fletching UI; NeoForge had neither at
  that point, and its fletching table explicitly reported that the feature was unsupported.
  Bows/arrows remain prototype items, not ranged weapons.
- **Data findings:** Shared static assets/data live in `common` resources.
  Fabric datagen writes models, blockstates, item definitions, block loot,
  selected recipes, and English language entries. NeoForge datagen currently
  writes English translations only. NeoForge clientbound skills/XP handlers
  were no-ops at audit start. Shared registry names therefore do not imply
  behavior or data parity.
- **Test findings:** Common JUnit tests cover the XP curve, player data,
  economy, and formula helpers. The shared GameTest checks altar light output
  and XP-level arithmetic; it does not exercise mining events, combat,
  persistence across a real player lifecycle, or loader parity.
- **Fixes in this audit:** Corrected combat roll/max-hit and ranged combat-level
  calculations; included Ranged in combat-level calculation; corrected XP-cap
  reporting and coin overflow handling; logged malformed save data; prevented
  duplicate vanilla/custom player attacks; aligned PvP protection with the
  max-hit formula; corrected the successful zero-damage roll to 1; removed
  misleading global PvP scaling and an unused fixed-port bridge; added
  NeoForge Slayer XP and visible feedback for its unsupported fletching table.
- **Documentation:** Replaced corrupted/stale TODO and PLAN status, documented
  actual loader and datagen differences, corrected metadata-template guidance,
  and identified the original design prompt as aspirational. Removed broken
  embedded base64 equation references; added readable combat formulas and
  valid fenced JSON/SQL examples.

### RuneScape source check

Pages fetched directly (rather than inferred from search snippets):

- OSRS Wiki, [Melee DPS formulas](https://oldschool.runescape.wiki/w/Damage_per_second/Melee?action=raw) — community-maintained mechanics reference. Confirms the roll/hit-chance formulas and that a successful zero damage roll becomes 1.
- Jagex, [Membership & Bonds Price Change](https://secure.runescape.com/m=news/membership--bonds-price-change?oldschool=1), published March 10, 2026 — primary evidence for the published regional monthly, annual, and single-Bond prices; not evidence for the draft's multi-Bond bundle or redemption estimates.
- Jagex, [Sailing is OUT TODAY!](https://secure.runescape.com/m=news/sailing-is-out-today?oldschool=1), November 19, 2025 — primary evidence for the Sailing release date.
- Jagex, [Quest Month Kick Off, TFA Tweaks & More](https://secure.runescape.com/m=news/quest-month-kick-off-tfa-tweaks--more?oldschool=1), November 3, 2026 — primary evidence that The Fractured Archive was live by then; the exact October 20 launch date was not verified from an official launch page.
- Jagex, [Varlamore: The Final Dawn](https://www.jagex.com/news/witness-the-epic-conclusion-to-old-school-runescape-s-fan-favourite-varlamore-content-with-varlamore-the-final-dawn-available-today), July 23, 2025 — primary evidence for that press release's date and content.
- Jagex, [Membership & Bonds Price Change](https://secure.runescape.com/m=news/membership--bonds-price-change?oldschool=1), March 10, 2026 — primary evidence for the published regional prices only.

Queries/pages reviewed: exact official page titles for the membership price
change, Sailing release, Quest Month/TFA update, and Varlamore release; OSRS
Wiki melee DPS article and its raw source. The direct guessed TFA launch URL
`https://secure.runescape.com/m=news/the-fractured-archive-out-today?oldschool=1`
returned 404 during this check. RS3 2024-2026 claims and most older OSRS gameplay
claims were not comprehensively rechecked and remain time-sensitive secondary
material. No screenshots were captured; this audit concerned source code,
resource files, and text evidence rather than visual claims.

### Final verification

`.\gradlew.bat :common:test build :neoforge:runGameTestServer` completed
successfully. Common tests passed, all 2 NeoForge GameTests passed, and the
expanded NeoForge metadata contains both required dependency entries. The
embedded JSON example and source TOML parsed successfully; `git diff --check`
reported no whitespace errors.

## Fishing, Cooking, and Firemaking hooks

- Added shared XP-value helpers with tests for fish-only Fishing awards,
  edible-only Cooking awards, and stack-size scaling.
- Fabric uses focused mixins for caught fishing items, furnace result pickup,
  and successful Flint-and-Steel use on logs. NeoForge uses its fishing and
  smelting events plus the same Firemaking mixin behavior.
- XP is awarded server-side; non-fish loot and non-food furnace output grant no
  XP. The current item-specific XP values retain the existing prototype rates.
- **Verification:** `.\gradlew.bat :common:test build
  :neoforge:runGameTestServer` succeeded; both loader modules compiled and all
  2 NeoForge GameTests passed. The Fabric mixin targets match the Minecraft
  26.3 method signatures, but a Fabric client session was not launched.

## Ranged combat vertical slice

- Replaced registered bow placeholders with vanilla `BowItem`s and arrow
  placeholders with `ArrowItem`s on Fabric and NeoForge. MineScape arrows are
  included in the vanilla arrow item tag so bows accept them as ammunition.
- MineScape arrow base damage now uses the attacker's Ranged level and the
  arrow tier's ranged-strength bonus. Vanilla projectile flight, collision,
  and accuracy remain unchanged. Bows enforce their declared Fletching level.
- Server-side post-damage hooks award Ranged and Hitpoints XP only for
  successful hits from MineScape bows; Fabric also handles lethal hits through
  its death callback.
- Added common tests for arrow tier/level scaling and bow attribution, and
  updated the TODO and implementation-status documentation. NeoForge Fletching
  was still a separate loader-parity gap at that point; see the follow-up below.
- **Verification:** `.\gradlew.bat :common:test build
  :neoforge:runGameTestServer` succeeded; both loader builds compiled, common
  tests passed, and both NeoForge GameTests passed. The added GameTest confirms
  bow durability, arrow item type, and vanilla arrow-tag membership.
  `umm.mjs validate --json` reported zero errors or warnings, both loader jars
  contain the shared arrow tag, and `git diff --check` is clean. The Fabric
  `runClient` task launched and reached resource loading but later exited after
  the player disconnected. The startup log reported an unsupported
  `classTweaker` metadata entry and a missing Fletching-table model. No in-game
  ranged shot was manually tested.

## NeoForge Fletching and client UI

- Added the shared Fletching recipe catalog for bows and arrow batches, then
  used it for both loader screens and server-side validation, input
  consumption, output delivery, and Fletching XP.
- Added NeoForge skills/HUD state, client payload handlers, the skills journal,
  key mapping, and Fletching screen. Fixed NeoForge event registration and
  client packet sending to match the Minecraft 26.3 / NeoForge 26.3 APIs.
- The first NeoForge client launch reported a missing Fletching-table model.
  Added a shared blockstate/model and item definition using Minecraft's
  crafting-table model, plus English names; no `.assets` cache artwork was
  copied or packaged.
- Adapted the skills journal and Fletching screen to the available GUI-scaled
  window size. Tabs and skill cards use fewer columns on narrow screens, and
  prayer, spell, shop, skill, and recipe lists can be reached with the mouse
  wheel. Very short screens use compact vertical layouts; the HUD truncates
  long text to the available width and limits visible XP drops to screen height.
  Compact Fletching labels preserve the usable button width.
- Separated the Fletching inventory/level transaction from player feedback and
  packet delivery so GameTests can exercise the same mutation logic without a
  negotiated client connection.
- **Verification:** `.\gradlew.bat :fabric:compileJava :neoforge:compileJava`
  succeeded. `.\gradlew.bat :common:test build :neoforge:runGameTestServer`
  succeeded, including all 3 NeoForge GameTests. The Fletching GameTest covers
  insufficient level, wrong recipe category, missing materials, successful
  bow/arrow output, input consumption, and XP. GUI behavior was compile-checked
  but not visually checked at multiple GUI scales in a live client.

## OSRS UI style reference

- Reviewed the linked [OSRS Style Guide](https://skelspanels.com/osrs/styleguide/)
  and applied its label/value/success palette and one-pixel text-shadow
  convention to the Fabric HUD, skills journal, and Fletching screen.
- `.assets/MineScapeSprites` contains 12,028 numbered PNGs in each of `1x` and
  `8x`; the directory has no license or sprite-ID mapping file. The guide says
  its sprite set is extracted from the OSRS cache. To avoid packaging assets
  without clear redistribution rights, none of those sprites were copied into
  the mod. This remains tracked in TODO pending rights and mapping.
- **Verification:** `.\gradlew.bat :fabric:build` succeeded,
  `umm.mjs validate --json` reported zero issues, and `git diff --check` is
  clean. No graphical screenshot was captured.

## Shared resource and datagen parity

- Removed the unused, comments-only Fabric class-tweaker file and descriptor
  entry that caused a metadata warning during datagen.
- Added shared item definitions and Fabric datagen fallbacks for all Fletching
  logs, bows, shafts, feathers, arrows, and string. These currently use vanilla
  models so neither loader references missing textures; `.assets` sprites
  remain excluded until redistribution rights and sprite IDs are verified.
- Matched the shared Fletching-table item definition to the generated model,
  added its generated loot table to common resources, and synchronized English
  translations.
- **Verification:** `.\gradlew.bat :fabric:runDatagen` succeeded without the
  metadata warning. All 137 shared/generated asset JSON files match, all
  generated language keys match (88), JSON parsing found no errors, and every
  vanilla model reference was confirmed in the Minecraft 26.3 client assets.
  Common/generated data files match except the two intentionally common-only
  GameTest instances; the shared Minecraft arrow tag is also intentionally
  outside the MineScape datagen namespace.
  `.\gradlew.bat :common:test :fabric:build :neoforge:build
  :neoforge:runGameTestServer` succeeded; all 3 NeoForge GameTests passed.
  `umm.mjs validate --json` reported zero errors or warnings. A fresh
  NeoForge client run reached resource loading with no missing-model warnings
  or errors and remains available for manual testing. GUI scale behavior has
  not been visually checked at multiple settings.

## Melee hit XP parity

- Extracted the shared melee hit/miss XP award policy so both loader handlers
  use the same values. A miss awards 2 Attack XP; a hit awards 4 each to Attack
  and Strength and 2 to Hitpoints.
- Fixed Fabric's successful melee path, which previously awarded no melee XP
  while NeoForge already awarded hit XP.
- **Verification:** `.\gradlew.bat :common:test :fabric:compileJava
  :neoforge:compileJava :neoforge:runGameTestServer` succeeded, including all
  3 NeoForge GameTests. `umm.mjs validate --json` reported zero errors or
  warnings; `git diff --check` reported no whitespace errors.

## Shared melee weapon profiles

- Replaced the duplicated Fabric/NeoForge melee requirement and bonus maps
  with common profiles keyed by the full namespaced item ID. Each profile
  carries its Attack requirement, attack and Strength bonuses, and combat
  style; current weapons retain their existing slash style and values.
- This keeps unrelated items with the same path from accidentally receiving
  MineScape weapon bonuses. Player-selectable styles and cooldowns remain open
  combat work.
- **Verification:** `.\gradlew.bat :common:test :fabric:compileJava
  :neoforge:compileJava :neoforge:runGameTestServer` succeeded, including all
  3 NeoForge GameTests. Shared tests cover representative bronze/whip profiles
  and reject the wrong namespace. `.\gradlew.bat :fabric:build
  :neoforge:build`, static validation, and whitespace checks passed. The
  fresh NeoForge client was started after the final melee source changes and
  is available for manual testing.

## Combat correctness and Slayer tasks

- Removed duplicate melee and ranged XP awards across the Fabric attack/death
  paths. Melee XP is awarded only when the damage call succeeds, and spell
  damage now carries its player as the source for kill credit and Slayer
  progress.
- Added a transient one-combat-tick melee cooldown on both loaders. NPC
  defence now uses a bounded max-health-derived level and includes equipped
  armor in the defence roll; this is a gameplay approximation, not verified
  RuneScape monster-stat data.
- Added a shared five-task Slayer catalog with level requirements, matching
  entity checks, task progress/completion messages, per-task XP, and player
  data persistence. Save format v2 reads existing v1 profiles with no active
  task.
- Added loader GameTests for task persistence and cooldown state, plus
  Fletching cases for invalid level/category/materials and successful bow and
  arrow crafting. Registered Fabric's `minescape_fletching` test function so
  its shared test instance resolves correctly.
- **Verification:** `.\gradlew.bat :common:test build
  :neoforge:runGameTestServer :fabric:runGametest` succeeded. The common test
  task passed, all modules built, all 3 NeoForge GameTests passed, and all 4
  Fabric GameTests passed. `umm.mjs validate --json` reported zero errors or
  warnings, and `git diff --check` found no whitespace errors.

## Shared configuration and localization coverage

- Centralized the lamp-light default, bounds, and parsing in shared code so
  Fabric and NeoForge use the same values.
- Added JUnit coverage for lamp-config fallback/bounds and English localization
  completeness across every registered block, item, the creative tab, and the
  skills key binding.
- **Verification:** `.\gradlew.bat :common:test --rerun-tasks`
  passed with the new config and localization cases.
  `.\gradlew.bat :common:test :fabric:compileJava :neoforge:compileJava`
  passed, static validation reports zero issues, and `git diff --check`
  is clean.

## Quest foundation: A Copper Beginning

- Added a shared quest catalog and persistent per-player active/completed quest
  state. The starter quest requires mining three MineScape copper ore veins
  and grants Mining XP once; unrelated blocks and repeated attempts after
  completion do not advance or reward it.
- Integrated server-side block-break progress, status/start commands, and
  player-state synchronization on Fabric and NeoForge. Existing v1/v2 profiles
  migrate to save format v3 without losing skills or Slayer state.
- **Verification:** `.\gradlew.bat :common:test --rerun-tasks build
  :neoforge:runGameTestServer :fabric:runGametest` succeeded. Common tests
  cover start rejection, objective filtering, completion, replay prevention,
  active/completed persistence, and v1/v2 migration. All 3 NeoForge and all 4
  Fabric GameTests passed; static validation and whitespace checks are clean.

## Runecrafting Altar vertical slice

- Added the shared Runecrafting recipe catalog, rune essence item, and
  Runecrafting Altar. Using the altar consumes one essence, creates one Air
  Rune, and awards 5 Runecrafting XP. Inventory and level checks run on the
  server; any output that does not fit is dropped instead of discarded.
- Registered the altar and item on both loaders, added the recipe/model/loot
  resources, and expanded Fabric datagen. The essence recipe uses a vanilla
  amethyst shard plus MineScape copper ore.
- **Verification:** `.\gradlew.bat :common:test --rerun-tasks build
  :neoforge:runGameTestServer :fabric:runGametest` succeeded. Both loader
  builds passed, all 3 NeoForge and 4 Fabric GameTests passed, and the 8 new
  common/generated JSON resource pairs match.

## Farming patch vertical slice

- Added one server-authoritative Guam crop loop: craft a patch and seeds, plant
  into the empty patch, grow through random ticks, then harvest a leaf and
  replacement seed for 25 Farming XP. The seed is consumed only outside
  Creative mode.
- Registered the patch and items on Fabric and NeoForge, added shared assets,
  loot, crafting recipes, translations, and Fabric datagen, plus common tests
  for planting, growth bounds, maturity, and harvest XP.
- This is a starter crop prototype, not a full RuneScape patch system; growth
  stages currently share a placeholder crop model.
- **Verification:** `.\gradlew.bat :common:test :fabric:compileJava
  :neoforge:compileJava`, `:fabric:runDatagen`, and
  `:common:test build :neoforge:runGameTestServer :fabric:runGametest`
  succeeded. All 3 NeoForge and 4 Fabric GameTests passed; 8 shared/generated
  Farming JSON resources and all 4 Farming translation keys match. Static
  validation reported zero issues and `git diff --check` passed.

## Agility course vertical slice

- Added a three-obstacle lap (rope, balance, wall) using placeable obstacles.
  Players must cross them in order; an out-of-order obstacle grants no XP, and
  completing the wall awards a lap bonus. Server-side handling uses the
  existing XP/network paths on both loaders.
- Persisted the current course step in player data format v4, retaining v1-v3
  migration; added course rules tests, loader registration checks, recipes,
  loot, models, and translations.
- This is a starter lap only; timed courses, additional routes, and obstacle
  variety remain open work.
- **Verification:** `.\gradlew.bat :common:test build
  :neoforge:runGameTestServer :fabric:runGametest` succeeded; all 3 NeoForge
  and 4 Fabric GameTests passed. The 15 shared/generated Agility JSON files and
  6 translation keys match, static validation has zero issues, and
  `git diff --check` is clean.

## Thieving pickpocket vertical slice

- Added sneaking main-hand pickpocketing for adult Villagers and Wandering
  Traders on Fabric and NeoForge without replacing ordinary interactions.
- Shared rules enforce minimum Thieving levels, bounded success chance and
  difficulty-based coin/XP rewards. Successful attempts award MineScape coins;
  all attempts are limited by a server-side cooldown.
- Added deterministic unit tests for success, failure, level gates and loot
  bounds. Stalls and additional NPC types remain future work.
- **Verification:** `.\gradlew.bat :common:test :fabric:compileJava
  :neoforge:compileJava` and `.\gradlew.bat :common:test build
  :neoforge:runGameTestServer :fabric:runGametest` succeeded. The 3 NeoForge
  and 4 Fabric GameTests passed; static validation reported zero issues and
  `git diff --check` is clean.

## Shared client-action validation

- Added a loader-neutral allowlist for prayer, spell, shop, bow-Fletching, and
  arrow-Fletching network actions. Invalid, unknown, wrong-category, and
  blank payload arguments are rejected before loader gameplay code runs.
- Added JUnit coverage for accepted and rejected action/argument combinations
  and wired the check into both Fabric and NeoForge server action handlers.
- **Verification:** `.\gradlew.bat :common:test --rerun-tasks` passed with the
  new common tests. Static validation remains zero issues and the patch passes
  `git diff --check`.

## Cross-loader action parity coverage

- Extended the shared action validator with explicit action/argument length
  limits and unit coverage for oversized payload fields.
- Added matching Fabric and NeoForge GameTest assertions for the shared
  allowlist alongside existing player-state and melee-cooldown checks.
- Remaining networking, combat-cancellation, and broader visual verification
  require live loader test sessions and are not represented as passing just
  because these source-level checks succeed.
