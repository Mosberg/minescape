# MineScape — ARCHITECTURE

Technical architecture of the MineScape mod. This document describes the module
layout, the loader abstraction, content registration, the RPG system, gameplay
loop, networking, and data flow. It is intended for contributors and maintainers.

---

## 1. Module Layout

```
minescape/
├── build.gradle             # Root: Java toolchain, JAR manifest, license
├── gradle.properties        # Mod metadata + dependency versions
├── settings.gradle          # Includes common, fabric, neoforge
├── common/                  # Loader-neutral code (compiled into both loader jars)
│   └── src/main/java/dev/mosberg/minescape/minescape/
│       ├── CommonClass.java             # Shared init hook
│       ├── Constants.java               # MOD_ID, MOD_NAME, logger
│       ├── content/
│       │   ├── IContentRegistrar.java   # Loader-neutral registration contract
│       │   └── ModContent.java          # Full item/block registry declarations
│       ├── platform/
│       │   ├── Services.java            # ServiceLoader bridge to loader helpers
│       │   └── services/
│       │       └── IPlatformHelper.java # Loader abstraction interface
│       └── rpg/
│           ├── MineScapeEconomy.java    # High alchemy values + shop offers
│           ├── PlayerSkillsData.java    # Per-player skill XP, prayer, GP, lodestone
│           ├── PrayerType.java          # Prayer enum (level reqs, drain rates)
│           ├── Skill.java               # Skill enum (ids, colors, starting XP)
│           ├── SpellType.java           # Spell enum (rune cost, level, damage)
│           └── XpTable.java             # OSRS XP curve (1–99, 200M, combat level)
│       └── test/
│           └── rpg/MineScapeRpgTest.java # JUnit 5 tests
├── fabric/                  # Fabric-specific code
│   └── src/main/java/dev/mosberg/minescape/minescape/fabric/
│       ├── MineScapeFabric.java         # Mod initializer (ModInitializer)
│       ├── MineScapeContent.java        # Fabric IContentRegistrar impl
│       ├── MineScapeGameplay.java       # Fabric server-side gameplay
│       ├── MineScapeCommands.java       # Fabric commands
│       ├── MineScapeNetworking.java     # Fabric payload registry
│       ├── MineScapePlayerAttachment.java # Fabric player data attachment
│       ├── MineScapeFabricConfig.java   # Fabric config (if used)
│       ├── MineScapeBridge.java         # Dev-only bridge utility
│       ├── client/
│       │   ├── MineScapeClient.java     # Client entry
│       │   ├── MineScapeClientState.java # Client-cached player data
│       │   └── MineScapeSkillsScreen.java # Skills/Prayer/Magic/Shop GUI
│       ├── datagen/
│       │   ├── MineScapeDataGenerator.java
│       │   ├── MineScapeDataProvider.java
│       │   └── MineScapeLanguageProvider.java
│       └── platform/FabricPlatformHelper.java
│   └── src/main/resources/fabric.mod.json (expanded at build)
├── neoforge/                # NeoForge-specific code
│   └── src/main/java/dev/mosberg/minescape/minescape/neoforge/
│       ├── MineScapeNeoForge.java       # Mod entry (@Mod)
│       ├── MineScapeNeoForgeGameplay.java # NeoForge server-side gameplay
│       ├── MineScapeNeoForgeCommands.java # NeoForge commands
│       ├── MineScapeNetworking.java     # NeoForge payload registry
│       ├── MineScapeConfig.java         # NeoForge ModConfig spec
│       ├── MineScapeLanguageProvider.java # NeoForge lang generation
│       └── platform/NeoForgePlatformHelper.java
│   └── src/main/resources/META-INF/neoforge.mods.toml (expanded at build)
└── src/generated/resources/   # Data-gen output (lang, loot tables, recipes, assets)

---

## 2. Loader Abstraction

### `IPlatformHelper` (common)

```java
public interface IPlatformHelper {
    String getPlatformName();          // "fabric" | "neoforge"
    boolean isModLoaded(String modId);
    boolean isDevelopmentEnvironment();
    int getLampLightLevel();           // Crystal lamp light level
}
```

Implementations:
- `FabricPlatformHelper` — uses Fabric API (`FabricLoader`, mod checks, env checks)
- `NeoForgePlatformHelper` — uses NeoForge (`ModList`, `FMLEnvironment`, etc.)

Access via `Services.getPlatform()` which uses a `ServiceLoader` to resolve the
implementation on the classpath. This keeps `common/` free of loader dependencies.

### Content Registration (`IContentRegistrar`)

---

## 3. RPG System

### `Skill.java` — enum

Each skill has: id, display name, short name, color (ARGB int), starting level.
Methods: `id()`, `displayName()`, `shortName()`, `color()`, `startingLevel()`,
`startingXp()`, `byId(String)`.

Current skills (9): Attack, Strength, Defence, Hitpoints (start 10), Prayer,
Magic, Mining, Smithing, Woodcutting, Cooking.

Planned additions (Phase 1): Ranged, Runecraft, Construction, Agility, Herblore,
Thieving, Fletching, Slayer, Hunter, Farming, Fishing, Firemaking.

### `XpTable.java` — XP curve

Authentic OSRS formula:

```
points += floor(level + 300 * 2^(level/7))
xpForLevel(level+1) = floor(points / 4)
```

Constants: `MAX_LEVEL = 99`, `MAX_XP = 200_000_000`.

Methods:
- `xpForLevel(int)` — XP needed to reach a level
- `levelForXp(int)` — level from raw XP
- `xpToNextLevel(int)` — remaining XP
- `progressToNextLevel(int)` — 0.0–1.0 float for GUI bars
- `combatLevel(attack, strength, defence, hitpoints, prayer, magic)` — OSRS
  combat formula: `0.25*(def+hp+floor(pray/2)) + 0.325*(atk+str)` vs
  `0.325*floor(magic*1.5)`, take the max.

### `PlayerSkillsData.java` — per-player state

Holds: `int[] xp` (one per skill), prayer points, active prayer, coin pouch,
lodestone bind (x,y,z,dimension).

Key methods:
- `getXp(skill)`, `setXp(skill, amount)`, `getLevel(skill)`, `addXp(skill, amount)`
  → returns `LevelUpResult`

---

## 4. Gameplay (`MineScapeGameplay` / `MineScapeNeoForgeGameplay`)

Server-side mechanics, split per loader because event APIs differ.

### Tick loop
`onServerTick(server)` runs every server tick. A `tickCounter` % 40 == 0 pulse
drains active prayer for all players (`drainPerInterval` per prayer).

### Skill training hooks
- **Mining:** `canBreakBlock` checks `ORE_MINING_LEVELS`; `onBlockBroken` awards
  `ORE_MINING_XP` for mod ore veins and vanilla ore XP (coal 50, iron 35, copper
  18, gold 65, diamond 105). Woodcutting gives 25 XP from `BlockTags.LOGS`.
- **Smithing:** `useAnvil(player, hand, pos)` consumes a bar, requires Smithing
  level, produces scimitar/pickaxe, awards Smithing XP.
- **Prayer:** `buryBones(player, hand, prayerXp)` awards Prayer XP. `usePrayerAltar`
  restores prayer to max.
- **Magic:** `castSpell(player, spell)` checks Magic level, consumes runes
  (`consumeRunes`), casts effect (bolt projectile, alchemy, teleport).
- **Combat:** `onPlayerAttackEntity` enforces weapon Attack level, awards
  Attack/Strength/Hitpoints XP, applies prayer damage bonus. `modifyIncomingDamage`
  reduces damage for Protect from Melee (50%) and Thick Skin (10%).
- **Economy:** `depositCoins` moves gold_coins items into the GP pouch.

---

## 5. Networking

Payloads (common record classes, serialized per loader):

| Payload | Purpose |
|---------|---------|
| `SyncSkillsPayload` | Server → client: full skill XP/prayer/GP state |
| `XpDropPayload` | Server → client: XP gained notification |
| `ActionRequestPayload` | Client → server: prayer toggle, spell cast, shop buy |

- **Fabric:** `ClientPlayNetworking` / `ServerPlayNetworking` with registered
  channels in `MineScapeNetworking.registerServer()` / `registerClient()`.
- **NeoForge:** `RegisterPayloadHandlersEvent` in `MineScapeNeoForge`.

Client state is cached in `MineScapeClientState` (Fabric) so the GUI can render
without waiting for packets.

---

## 6. Data Generation

Both loaders generate:
- `assets/minescape/lang/en_us.json` — item/block/GUI translations
- `assets/minescape/blockstates/*.json` — block model variants
- `assets/minescape/models/item/*.json` — item models
- `data/minescape/loot_table/blocks/*.json` — ore/mob loot
- `data/minescape/recipe/*.json` — smelting/crafting recipes
- `data/minescape/test_instance/minescape_altar_and_ores.json` — game test

Fabric uses `fabric-api` datagen; NeoForge uses `GatherDataEvent.Client` with
`MineScapeLanguageProvider`.

---

## 7. Textures & Assets

PNG assets live alongside JSON in the source tree (root of `minescape/` and
copied into `build/resources` during build):
- Ores: copper, tin, mithril, adamantite, runite (+ ore vein variants)
- Bars: bronze, mithril, adamantite, runite
- Weapons: bronze/iron/steel/mithril/adamant/rune/dragon scimitars, abyssal whip
- Tools: bronze/rune/dragon pickaxes, staff of fire
- Armor: rune helmet/platebody/platelegs/boots
- Consumables: raw/cooked shrimp, lobster, shark; bones/big_bones/dragon_bones
- Runes: air, fire, mind, nature, law
- Magic: magic_spellbook
- Blocks: prayer_altar, runescape_anvil, lumbridge_lodestone
- Currency: gold_coins

---

## 8. Data Flow Example: Mining an Ore Vein

1. Player left-clicks `copper_ore_vein`.
2. Fabric: `PlayerBlockBreakEvents.BEFORE` → `MineScapeGameplay.canBreakBlock`.
   NeoForge: `BreakBlockEvent` → `MineScapeNeoForgeGameplay.canBreakBlock`.
3. Checks `ORE_MINING_LEVELS` against `PlayerSkillsData.getLevel(MINING)`.
   If too low → cancel, send chat message.
4. Block breaks → `onBlockBroken` / `BreakBlockEvent` → awards `ORE_MINING_XP`
   via `MineScapePlayerAttachment.awardXp`.
5. `PlayerSkillsData.addXp` updates XP, checks level up, returns
   `LevelUpResult`.
6. If level changed, `XpDropPayload` sent to client; skills GUI refreshed.
7. Data persisted via attachment `copy()` / `serialize()` on player login/logout
   (and periodically).

---

## 9. Configuration

- **NeoForge:** `MineScapeConfig.SPEC` (ModConfig Type.LOCAL) registered in the
  constructor. Edit via NeoForge config screen.
- **Fabric:** `MineScapeFabricConfig` placeholder; Mod Menu integration planned
  (Phase 6).

---

## 10. Build & CI

Commands (from mod root):
```
./gradlew build                 # build all loader jars
./gradlew :common:test          # run JUnit tests
./gradlew :fabric:runClient     # Fabric dev client
./gradlew :neoforge:runClient   # NeoForge dev client
./gradlew :fabric:runServer     # Fabric dev server
./gradlew :neoforge:runServer   # NeoForge dev server
```

Java 25 toolchain is auto-provisioned by the foojay resolver plugin if missing.
Minecraft version 26.3 is declared in `gradle.properties`.

---

## 11. Known Divergences (Fabric vs NeoForge)

| Area | Fabric | NeoForge |
|------|--------|----------|
| Entry point | `ModInitializer.onInitialize()` | `@Mod` constructor + event bus |
| Registration | Direct `BuiltInRegistries.register` | `DeferredRegister` + `register(eventBus)` |
| Player data | `MineScapePlayerAttachment` (custom) | `AttachmentType<PlayerSkillsData>` |
| Networking | `ServerPlayNetworking` / `ClientPlayNetworking` | `RegisterPayloadHandlersEvent` |
| Config | `MineScapeFabricConfig` (TBD) | `ModConfig` + `MineScapeConfig.SPEC` |
| Client GUI | `MineScapeSkillsScreen` (Fabric Screen) | Pending (Phase 6) |
| Game tests | `BuiltInRegistries.TEST_FUNCTION` | `DeferredRegister<TEST_FUNCTION>` |

Behaviour is intentionally identical; only the loader API calls differ.

  `buyFromShop` deducts GP and gives item.

### Combat math
Damage modifiers from prayers are applied in `modifyIncomingDamage`. Accuracy
vs defence roll (OSRS formulas from `OSRS and RS3 Comprehensive Analysis.md`) is
planned for Phase 2.

- `getTotalLevel()`, `getCombatLevel()`
- `getPrayerPoints()`, `getMaxPrayerPoints()`, `drainPrayer(amount)`,
  `restorePrayer()`, `setActivePrayer(prayer)`
- `getCoins()`, `addCoins(amount)`, `spendCoins(amount)`
- `setLodestone(x,y,z,dim)`, `hasLodestone()`
- `serialize()` / `deserialize(String)` — versioned pipe-delimited string (`v1|...`)

### `PrayerType.java` — enum

Prayers: NONE, THICK_SKIN (lvl 1, drain 1), BURST_OF_STRENGTH (lvl 4, drain 1),
CLARITY_OF_THOUGHT (lvl 7, drain 1), SUPERHUMAN_STRENGTH (lvl 13, drain 2),
PROTECT_FROM_MELEE (lvl 43, drain 4).

### `SpellType.java` — enum

Spells: WIND_STRIKE (lvl 1, 1 air + 1 mind), FIRE_STRIKE (lvl 13, 3 air + 2 fire
+ 1 mind), HIGH_ALCHEMY (lvl 55, 5 fire + 1 nature or 1 nature with staff),
HOME_TELEPORT (lvl 1, free, to lodestone/spawn).


`ModContent.register(IContentRegistrar)` is the single source of truth for what
items/blocks exist. Each loader implements the interface:

- **Fabric:** `MineScapeContent` registers directly into `BuiltInRegistries` at
  init time.
- **NeoForge:** `MineScapeNeoForge` uses `DeferredRegister` blocks/items/tabs and
  lambdas supplied through the `IContentRegistrar` methods.

Both produce identical registry names (`minescape:<name>`).

```

**Rule (per AGENTS.md):** Behaviour lives in `scripts/lib/` of the parent repo; the mod's
`common/` module holds all loader-neutral logic. Fabric and NeoForge modules only wrap
loader APIs. Nothing in `common/` may import Fabric, NeoForge, or Forge classes.
