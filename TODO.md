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
- [x] Scan all cached sprite images locally and create categorized, renamed
  copies plus a reversible ID/feature manifest under
  `.assets/MineScapeSprites/Organized`. Categories describe visual shape and
  alpha only; they do not claim semantic item identification.
- [x] Add an external, private resource-pack builder for the ignored image
  cache and a searchable, paginated in-game sprite library on Fabric and
  NeoForge. Only explicit canonical ID/category mappings override existing
  item models; cached Jagex images remain outside the mod and repository.
- [x] Connect matching skill, prayer, spell, shop, and fletching sprites to
  both loaders' existing client screens with text fallback when the pack is
  inactive.
- [x] Add shared item classification tags and vanilla block harvest-tool tags
  for the registered MineScape content.
- [ ] Keep extracted OSRS/Jagex art out of MineScape game assets unless
  Jagex explicitly permits its use in this project. The
  [Fan Content Policy](https://legal.jagex.com/docs/policies/fan-content-policy.md)
  limits modifications/plugins using Jagex Property to official programs.
- [x] Add focused loader GameTests for altar/ore and fletching behavior,
  player-state persistence, and melee cooldown state.
- [ ] Expand loader GameTests to cover networking, combat cancellation, and
  explicit cross-loader parity cases.
- [x] Add explicit Fabric and NeoForge GameTest parity assertions for the
  shared player-state, melee-cooldown, and client-action allowlist rules.
- [x] Reject unknown or malformed client action payloads with shared
  server-side allowlist and catalog checks on Fabric and NeoForge.
- [x] Add shared lamp configuration bounds/parsing, English localization
  coverage for registered content and core UI keys, and configuration tests.
- [x] Add the shared persistent quest foundation, the repeat-proof "A Copper
  Beginning" mining quest, loader hooks/commands, and v1/v2 save migration.
- [x] Add a Runecrafting Altar that consumes rune essence for Air runes with
  server-side inventory checks and Runecrafting XP on both loaders.
- [x] Add a starter Farming loop: craft a patch and Guam seeds, plant, randomly
  grow, harvest for a leaf/seed return, and award Farming XP on both loaders.
- [x] Add a starter Agility lap with rope, balance, and wall obstacles; enforce
  their order, persist lap progress, and reward obstacle/lap XP on both loaders.
- [x] Add server-side sneaking pickpocket actions for adult Villagers and
  Wandering Traders with level gates, success chances, coin loot, XP, and cooldown.
- [ ] Keep OSRS/RS3 reference claims time-stamped and distinguish primary
  sources from community guides and unverified claims.

## Not implemented

The quest framework currently contains only one starter quest. Farming currently
has one starter patch/crop loop, not the broader patch and crop system. These
remain design goals, not completed features: Grand Exchange, player-to-player
trading, player-owned houses, expanded farming patches/crops and Agility courses
(timed laps, more courses and obstacles), expanded Thieving (stalls and NPC
variety), hunter traps, bosses, raids, pets, collection logs, achievement
diaries, PvP areas, and RS3-specific systems.
