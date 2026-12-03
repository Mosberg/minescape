# MineScape TODO

This list distinguishes implemented code paths from registered data and
unimplemented design goals. A skill appearing in `Skill.java` does not mean it
has a usable training method. See [ARCHITECTURE.md](ARCHITECTURE.md) for details.

## Implemented foundation

- [x] Common, Fabric, and NeoForge Gradle modules target Minecraft 26.3 / Java 25.
- [x] Shared content declarations are registered by both loaders.
- [x] Player skill data, OSRS XP curve, level 99 / 200M cap, serialization,
  prayer state, coin pouch, and lodestone state.
- [x] 24 skill identifiers, including Sailing.
- [x] Fabric skills journal, HUD, prayer/magic/shop actions, and fletching UI.
- [x] Mining and woodcutting XP hooks, ore-vein Mining level checks, anvil
  smithing, bone burial, Prayer Altar, spells, alchemy, Home Teleport, and shop.
- [x] Custom melee hit chance / max-hit path, shared weapon profiles, cooldowns,
  armor-aware defence rolls, and attributed combat damage on both loaders.
- [x] Basic monster coins/bones drops and task-gated Slayer progress/XP.
- [x] Shared static resources and a Fabric data generator; NeoForge language
  generation.
- [x] JUnit coverage for core RPG data and a small shared GameTest smoke test.

## Confirmed gaps and next work

- [x] Wire Fishing catches, furnace-cooked food, and Flint-and-Steel fires on
  logs to Fishing, Cooking, and Firemaking XP on both loaders.
- [x] Implement vanilla bow/arrow projectile combat on both loaders, including
  Ranged-scaled arrow damage, Fletching-level bow requirements, and hit XP.
- [x] Implement the shared Fletching recipe catalog and table actions/screens
  on both loaders, including level/material checks, item consumption, output,
  and XP.
- [x] Implement the NeoForge client skills UI/HUD and client-side packet
  handling.
- [x] Make the skills journal and Fletching screen adapt to narrow GUI-scaled
  dimensions, with compact layouts, responsive columns, mouse-wheel scrolling,
  and a width-aware HUD.
- [x] Align melee hit/miss XP across loaders with shared rules: reduced Attack
  XP on a miss, and Attack, Strength, and Hitpoints XP on a hit.
- [x] Centralize current melee weapon requirements, attack/strength bonuses,
  and combat styles in shared namespaced profiles for both loaders.
- [x] Expand combat with cooldowns, NPC defence and armor contributions,
  attributed damage, and shared hit/miss XP behavior.
- [x] Replace the fixed Slayer kill reward with level-checked tasks, matching
  monster progress, task completion, persistence, and task XP.
- [x] Audit and align recipes, models, loot, blockstates, and language assets
  across Fabric and NeoForge. Shared resources now match Fabric datagen;
  common-only test-instance files and the Minecraft arrow tag are intentional.
- [ ] Verify rights and sprite-ID mapping for the ignored `.assets/MineScapeSprites`
  cache images before packaging any; until then, use only general style-guide
  guidance and original artwork.
- [x] Add focused loader GameTests for altar/ore and fletching behavior,
  player-state persistence, and melee cooldown state.
- [ ] Expand loader GameTests to cover networking, combat cancellation, and
  explicit cross-loader parity cases.
- [ ] Add configuration and localization coverage, then review client/server
  behavior and performance.
- [ ] Keep OSRS/RS3 reference claims time-stamped and distinguish primary
  sources from community guides and unverified claims.

## Not implemented

These are design goals, not completed features: quests, Grand Exchange,
player-to-player trading, player-owned houses, farming patches, agility courses,
runecrafting altars, thieving, hunter traps, bosses, raids, pets, collection
logs, achievement diaries, PvP areas, and RS3-specific systems.
