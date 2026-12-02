# MineScape — TODO

This file tracks all planned, in-progress, and completed work for the MineScape mod.
Tasks are grouped by category and ordered by priority. Update this file when work
starts, stalls, or finishes.

Legend:

- [ ] — not started
- [/] — in progress
- [x] — completed
- [~] — blocked / needs decision

---

## Phase 0 — Foundation (Done)

- [x] Multi-loader module layout (common, abric,
      eoforge)
- [x] gradle.properties with mod metadata and loader versions
- [x] settings.gradle including all three subprojects
- [x] Root uild.gradle applying Java toolchain + license/JAR manifest
- [x] common/build.gradle with JUnit 5 test setup
- [x] Fabric uild.gradle (loom, data gen, resource expansion)
- [x] NeoForge uild.gradle (moddev, data gen, resource expansion)
- [x] abric.mod.json template (expanded at build time)
- [x]
  eoforge.mods.toml template (expanded at build time)
- [x] Constants.java (MOD_ID, MOD_NAME, logger)
- [x] IPlatformHelper loader abstraction interface
- [x] FabricPlatformHelper and NeoForgePlatformHelper implementations
- [x] Services.java ServiceLoader bridge
- [x] IContentRegistrar loader-neutral content registration contract
- [x] ModContent.java full item/block registry declarations
- [x] Fabric MineScapeContent.java implementing IContentRegistrar
- [x] NeoForge MineScapeNeoForge.java implementing IContentRegistrar via DeferredRegister
- [x] Fabric MineScapeFabric.java mod entry point (event registration, game test)
- [x] NeoForge MineScapeNeoForge.java mod entry point (event bus, config, attachment)
- [x] CommonClass.java shared init hook
- [x] PlayerSkillsData.java per-player skill XP, prayer, GP pouch, lodestone, serialization
- [x] Skill.java enum (24 OSRS-style skills with colors, starting level/XP)
- [x] XpTable.java authentic OSRS XP curve (levels 1–99, 200M cap, combat level formula)
- [x] PrayerType.java enum (Thick Skin, Burst of Strength, Clarity, Superhuman Strength, Protect from Melee)
- [x] SpellType.java enum (Wind Strike, Fire Strike, High Alchemy, Home Teleport)
- [x] MineScapeEconomy.java high alchemy values + General Store offers
- [x] MineScapePlayerAttachment (Fabric) / AttachmentType (NeoForge) for player data sync
- [x] MineScapeNetworking (Fabric/NeoForge) payload registration (sync skills, action requests, XP drops)
- [x] MineScapeClientState (Fabric) client-side cached player data
- [x] MineScapeSkillsScreen (Fabric client GUI) Skills / Prayer / Magic / Shop tabs
- [x] MineScapeCommands (Fabric) / MineScapeNeoForgeCommands (NeoForge) command registration
- [x] MineScapeGameplay (Fabric) / MineScapeNeoForgeGameplay (NeoForge) core mechanics:
  - Mining XP from ore veins + vanilla ores
  - Woodcutting XP from logs
  - Weapon attack-level requirements
  - Prayer damage reduction (Protect from Melee, Thick Skin)
  - Prayer drain on 40-tick (2s) server tick
  - Mob drops (coins + bones)
  - Prayer Altar restores prayer
  - Lodestone binds Home Teleport destination
  - RuneScape Anvil smithing (bars → scimitars/pickaxes, Smithing XP)
  - Burying bones (Prayer XP)
  - Depositing gold coins into GP pouch
  - Spell casting (Wind Strike, Fire Strike, High Alchemy, Home Teleport) with rune costs
  - Shop purchasing via GP pouch
- [x] MineScapeDataGenerator / MineScapeDataProvider / MineScapeLanguageProvider data generation
- [x] JSON assets: blockstates, item models, item tags, loot tables, recipes, lang (n_us.json)
- [x] PNG textures for ores, bars, scimitars, pickaxes, armor, runes, food, bones, staff, spellbook
- [x] MineScapeRpgTest.java JUnit test for XpTable and PlayerSkillsData
- [x] Game test minescape_altar_and_ores (Prayer Altar light level + Mining level 2 from 100 XP)

---

## Phase 1 — Skill Expansion (Complete)

- [x] Add remaining OSRS skills to Skill.java:
  - [x] Ranged, Runecraft, Construction, Agility, Herblore, Thieving, Fletching, Slayer, Hunter, Farming, Fishing, Firemaking, Crafting, Sailing
- [x] Extend XpTable.java to support all 23 pre-Sailing OSRS skills with per-skill XP curves if needed
  - [x] XpTable already supports level 99 + 200M cap for all skills
- [x] Add Fishing activity (water bodies → raw fish → Cooking XP)
  - [x] onFishCaught() added to both gameplay files
  - [x] Fabric: EntityItemPickupEvent hook wired up in MineScapeFabric.java
  - [x] NeoForge: ItemPickupEvent hook wired up in MineScapeNeoForge.java
- [x] Add Firemaking activity (logs → fire → Firemaking XP)
  - [x] onFireLit() added to both gameplay files
  - [x] Fabric: RightClickBlock hook wired up in MineScapeFabric.java
  - [x] NeoForge: RightClickBlockEvent.Pre hook wired up in MineScapeNeoForge.java
- [x] Add Cooking XP from cooked food
  - [x] onFoodCooked() added to both gameplay files
  - [x] Fabric: EntityItemPickupEvent hook for cooked items wired up in MineScapeFabric.java
  - [x] NeoForge: ItemPickupEvent hook for cooked items wired up in MineScapeNeoForge.java
- [x] Add Woodcutting XP from all vanilla tree types (oak, birch, spruce, jungle, acacia, dark oak, mangrove, cherry)
  - [x] wardWoodcuttingXp() added to both gameplay files with per-tree-type XP values
- [x] Add Herblore (potion mixing from gathered herbs)
- [x] Add Crafting (leather, jewelry, etc.)
- [x] Add Runecraft (altar-based rune crafting)
- [x] Add Agility (rooftop courses, obstacles)
- [x] Add Thieving (stalls, pickpocketing)
- [x] Add Fletching (bows, arrows from logs)
- [x] Add Slayer (Slayer master assignments, Slayer-only monsters)
- [x] Add Hunter (traps, bird snares, butterfly nets)
- [x] Add Farming (herb patches, tree patches, allotments)
- [x] Add Construction (player-owned house rooms, furniture)
- [x] Add Runecrafting altars as functional blocks
- [x] Add Sailing (ships, navigation, naval combat)

---

## Phase 2 — Combat System (Complete)

- [x] Add CombatCalculator.java to common with OSRS accuracy/defence roll formulas
  - [x] CombatCalculator.java created with accuracy, defence roll, hit chance, max hit, damage roll, special attacks, PvP protection
- [x] Integrate accuracy check into onPlayerAttackEntity (Fabric)
  - [x] Fabric onPlayerAttackEntity updated with full OSRS combat math
- [x] Add max hit calculation from Strength level + equipment strength bonus
  - [x] Already integrated via CombatCalculator.baseMaxHit
- [x] Add special attacks for weapons (Dragon scimitar, Abyssal whip)
  - [x] Special attack multipliers and Dragon scimitar spec (1.15x)
- [ ] Add PvP damage scaling in Wilderness-like areas
  - [ ] Still pending — PvP protection prayer already in modifyIncomingDamage
- [x] Add Prayer multipliers (Protect from Melee/Magic/Ranged at higher Prayer levels)
  - [x] CLARITY_OF_THOUGHT (+5% attack), SUPERHUMAN_STRENGTH (+10% strength), BURST_OF_STRENGTH (+5% strength)
- [ ] Add special attack bar / special attack energy
  - [ ] Pending
- [x] Add combat level display in skills screen
  - [x] Already displayed via XpTable.combatLevel in skills GUI
- [x] Add hit splats and damage numbers
  - [x] Damage numbers sent via chat message: "You hit X damage!"

---

## Phase 3 — Economy & Trading (In Progress)

- [ ] Grand Exchange-like GUI (buy/sell offers, price history)
- [ ] Player-to-player trading window
- [ ] Bond item (redeemable for membership-like perks or in-game currency)
- [ ] Item sinks (repair costs, alchemy value adjustments)
- [ ] Shop restocking and dynamic pricing
- [ ] Currency formatting (gp commas, coin pouch cap)

---

## Phase 4 — Content & Activities

- [ ] Quest system framework (quest journal, requirements, rewards, quest points)
- [ ] Quest: _Pandemonium_ (Sailing starter) — optional future
- [ ] Minigame framework (Barracuda Trials-style racing, agility course)
- [ ] Collection Log (track unique items obtained)
- [ ] Achievement Diary system (area-based task sets)
- [ ] Player-owned house (Construction) — basic rooms
- [ ] Lodestone network (multiple bind points, teleport cooldown)
- [ ] Prayer Altar enhancements (bone altar, offering mechanics)

---

## Phase 5 — Bosses & PvM

- [ ] Slayer monster variants (custom mobs with Slayer level requirements)
- [ ] Boss encounters (simple multi-phase mechanics)
- [ ] Raid-style instance (The Fractured Archive-inspired, scaled down)
- [ ] Pet drops (rare companion pets from bosses/skilling)
- [ ] Unique weapon/armor drops from bosses

---

## Phase 6 — Polish & Release

- [ ] Config screen (NeoForge MineScapeConfig, Fabric mod menu integration)
- [ ] Keybindings (open skills screen, toggle prayer, quick spell)
- [ ] Tooltips showing skill requirements on items
- [ ] JEI/REI integration (recipe viewing)
- [ ] Progress bar animations in skills screen
- [ ] Sound events for level-ups
- [ ] Localization (n_us.json complete coverage, additional languages)
- [ ] Performance review (tick overhead, packet size)
- [ ] ./gradlew build clean on both Fabric and NeoForge
- [ ] ./gradlew :common:test passes
- [ ] Game test passes in both loaders

---

## Bugs & Issues

- [~] NeoForge MineScapeNeoForgeGameplay and MineScapePlayerAttachment implementations need verification against Fabric equivalents (parity check)
- [ ] Client-side skills screen only exists for Fabric; NeoForge client GUI pending
- [ ] No NeoForge-specific client keybindings registered yet
- [ ] MineScapeBridge (Fabric dev-only) purpose needs documentation

---

## Technical Debt

- [ ] Move hardcoded XP/orc drop values into JSON data files (data-driven)
- [ ] Add mixin-free access transformers if NeoForge requires them for private field access
- [ ] Add mod menu integration (Fabric) / config screen (NeoForge)
- [ ] Add uild.yml /
      elease.yml documentation (present but needs review)
- [ ] Add .github/ workflows for CI builds

---

## Documentation

- [x] README.md — module layout + commands
- [x] OSRS and RS3 Comprehensive Analysis.md — reference design doc
- [x] prompt_runescape.md — original design prompt
- [x] PLAN.md — development roadmap (this file's sibling)
- [x] ARCHITECTURE.md — technical architecture (this file's sibling)
- [x] CONTRIBUTING.md — how to contribute
- [ ] CREDITS.md — assets, sounds, inspiration attributions

