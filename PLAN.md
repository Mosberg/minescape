# MineScape development plan

## Goal

Build a RuneScape-inspired Minecraft RPG with shared skill data and reliable
Fabric/NeoForge support. The OSRS/RS3 reference and
[prompt_runescape.md](prompt_runescape.md) describe inspiration and possible
scope; they are not claims that the requested systems already exist.

## Current implementation

The project has common RPG data, 24 skill identifiers, XP and combat formula
helpers, shared content declarations, mining/woodcutting/smithing/prayer/
magic/shop mechanics, quests, runecrafting, farming, agility, thieving,
and prototype melee combat. Fabric and NeoForge both have client journals,
HUDs, and Fletching screens. Fabric provides the broader datagen provider;
NeoForge currently provides English language datagen only. Several skills
still have XP helper methods without any connected activity.

See [TODO.md](TODO.md) for verified features, gaps, and backlog. See
[ARCHITECTURE.md](ARCHITECTURE.md) for test coverage and loader-specific
behavior.

## Work sequence

1. **Keep the foundation buildable.** Run the common tests and full Gradle build
   for shared or loader changes. Keep metadata templates valid and loader-neutral
   code free of loader imports.
2. **Close loader parity gaps.** Add NeoForge client state/UI and fletching
   support, or explicitly scope those features to Fabric. Generate and compare
   both loaders' data before claiming parity.
3. **Implement skills as complete vertical slices.** For each skill, add the
   activity, validation, XP, resources/recipes/UI where needed, persistence if
   needed, and tests. Do not mark a skill complete because its enum or XP helper
   exists.
4. **Harden combat.** Add real NPC defence and equipment data, attack timing,
   ranged/projectile support, clear damage attribution, and tests for attack
   cancellation, protection prayers, XP, and loader behavior.
5. **Add larger gameplay systems incrementally.** Slayer assignments, quests,
   trading, player-owned content, bosses, and completion systems each require a
   defined gameplay loop and testable acceptance criteria before implementation.
6. **Release readiness.** Verify both loaders in game, cover dedicated-server
   startup, review recipes/assets/localization, and publish accurate install and
   compatibility notes.

## Acceptance principles

- Shared state and formulas remain loader-neutral.
- A feature is complete only when its registration, gameplay path, resources,
  user feedback, and relevant tests are present.
- Shared IDs or matching method names do not establish loader parity.
- Reference claims include their game/version and evidence quality; unknowns
  remain marked as unknown.
- Full requested OSRS/RS3 feature parity is out of current implementation
  scope unless individual features are selected and specified.
