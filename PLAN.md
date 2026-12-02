# MineScape — PLAN

Development roadmap for MineScape, a RuneScape-inspired RPG mod for Minecraft
26.x (Fabric + NeoForge multi-loader). This plan breaks work into phases with
concrete exit criteria. Cross-reference `TODO.md` for the itemised task list.

## Vision

Bring core Old School RuneScape (OSRS) progression — skills, XP curve, combat,
prayer, magic, smithing, and iconic gear — into Minecraft as a loader-neutral
mod, running identically on Fabric and NeoForge.

Target audience: players who want RS-style skilling and combat inside vanilla
Minecraft, without a full RS3/EoC ability-bar system. The mod is inspired by
OSRS mechanics as documented in `OSRS and RS3 Comprehensive Analysis.md`.

---

## Phase 0 — Foundation (Complete)

**Goal:** Working multi-loader scaffold with 9 skills, mining/woodcutting XP,
prayer, magic spells, smithing, economy, skills GUI, commands, and networking.

**Exit criteria:**
- [x] `./gradlew build` succeeds for `common`, `fabric`, and `neoforge`
- [x] `./gradlew :common:test` passes (`XpTable`, `PlayerSkillsData`)
- [x] Game test `minescape_altar_and_ores` passes on both loaders
- [x] Fabric dev client runs (`./gradlew :fabric:runClient`)
- [x] NeoForge dev client runs (`./gradlew :neoforge:runClient`)
- [x] Skills screen opens and shows XP/level/combat level/GP
- [x] Mining ore veins requires correct Mining level and awards XP
- [x] Smithing bars at RuneScape Anvil requires Smithing level and awards XP
- [x] Burying bones awards Prayer XP; Prayer Altar restores prayer
- [x] Wind Strike / Fire Strike consume runes and deal magic damage
- [x] High Alchemy converts offhand item to GP
- [x] Home Teleport teleports to lodestone or spawn
- [x] Shop buying deducts GP from pouch
- [x] Prayers drain on a 40-tick (2s) pulse and reduce damage

---

## Phase 1 — Skill Expansion (Complete)

**Goal:** Expand from 9 skills to a full OSRS-comparable skilling suite with
meaningful training methods for each.

**Scope:**
| Skill | Training Method | XP Source |
|-------|----------------|-----------|
| Mining | Ore veins (mod) + vanilla ores | `MineScapeGameplay.onBlockBroken` |
| Smithing | RuneScape Anvil (bars → gear) | `useAnvil` |
| Woodcutting | Logs (vanilla trees) | `onBlockBroken` LOGS tag |
| Firemaking | Logs → fire (future block/use) | New interaction |
| Cooking | Raw food → cooked food | Furnace/smoker + XP hook |
| Fishing | Water → raw fish | New interaction/item |
| Prayer | Bury bones, Prayer Altar | `buryBones`, `usePrayerAltar` |
| Magic | Spellbook spells | `castSpell` |
| Attack/Strength/Hitpoints | Combat hits | `onPlayerAttackEntity` |
| Defence | Passive via combat / gear | Future: damage taken |
| Ranged | Bows / thrown weapons | Future |
| Runecraft | Altars → runes | Future block |
| Crafting | Leather/jewelry/etc. | Future |
| Agility | Courses / obstacles | Future |
| Herblore | Potion mixing | Future |
| Thieving | Stalls / NPC pickpocket | Future |
| Fletching | Bows / arrows from logs | Future |
| Slayer | Assigned monster kills | Future |
| Hunter | Traps / snares | Future |
| Farming | Patches / herbs / trees | Future |
| Construction | POH rooms / furniture | Future |

---

## Phase 2 — Combat System (Complete)

**Goal:** OSRS-style combat with accuracy vs defence, hit chances, max hit,
prayer protection, and special attacks.

**Scope:**
- 600 ms server-tick combat loop (emulated via 40-tick pulse or faster)
- Attack roll = f(attack level, stance, prayer, gear bonus)
- Defence roll = f(defence level, magic level for magic, gear bonus)
- Hit chance piecewise formula (from `OSRS and RS3 Comprehensive Analysis.md`)
- Max hit = f(strength level, strength bonus, special attack, prayer)
- Combat triangle bonuses (melee vs ranged vs magic)
- Special attacks (Dragon scimitar spec, Abyssal whip spec, etc.)
- PvP damage scaling in designated areas
- Hit splats / damage numbers
- Combat level shown in skills screen (already implemented via `XpTable.combatLevel`)

**Exit criteria:**
- [ ] Player can fight mobs and receive damage modified by prayer/gear
- [ ] Accuracy/miss system implemented (not every hit lands)
- [ ] Max hit respects Strength level + equipment bonus
- [ ] At least two special attacks implemented
- [ ] Combat level updates in skills GUI after training

---

## Phase 3 — Economy & Trading

**Goal:** GP-driven economy with shops, alchemy, and player trading.

**Scope:**
- General Store GUI (already partially in skills screen Shop tab)
- High Alchemy values for all items (`MineScapeEconomy.ALCHEMY_VALUES`)

---

## Phase 4 — Content & Activities

**Goal:** Quests, minigames, collection log, achievement diary, POH.

**Scope:**
- Quest framework (Quest class, requirements, rewards, quest points)
- Quest journal GUI
- Starter quest *Pandemonium* (Sailing unlock — optional, OSRS-inspired)
- Collection Log (track unique drops/items)
- Achievement Diary (area-based tasks: e.g., "Mine 1000 copper ore")
- Player-owned house (basic Construction rooms)
- Lodestone network (multiple bind points, teleport cooldowns)
- Minigame framework (race course, agility obstacles)

**Exit criteria:**
- [ ] At least one quest is completable and rewards QP + items
- [ ] Collection Log tracks at least 10 unique items
- [ ] Achievement Diary has at least one area with 5 tasks
- [ ] POH has at least 2 rooms with interactable furniture

---

## Phase 5 — Bosses & PvM

**Goal:** Combat encounters inspired by OSRS bosses/raids, scaled for Minecraft.

**Scope:**
- Slayer monsters (custom mobs requiring Slayer level to damage)
- Boss encounters (multi-phase, mechanics, enrage timers)
- Pet drops (rare companions from skilling/bosses)
- Unique weapon/armor drops
- Instance/raid-lite (small group encounter, e.g., "Archive Guardian-lite")

**Exit criteria:**
- [ ] At least one Slayer monster with level requirement
- [ ] At least one boss with unique mechanics and drops
- [ ] At least one pet drop implemented
- [ ] Boss loot table with weighted uniques

---

## Phase 6 — Polish & Release

**Goal:** Public-ready mod with config, keybindings, localization, and CI.

**Scope:**
- Config screen (NeoForge `MineScapeConfig`, Fabric Mod Menu)
- Keybindings (open skills GUI, toggle prayer, quick spell)
- Item tooltips with skill requirements
- JEI/REI integration (recipe viewing)
- Progress bar animations in skills GUI
- Level-up sound + chat message
- Full `en_us.json` coverage + optional additional languages
- Performance review (tick overhead, packet sizes)
- CI workflows (`.github/`) building both loaders on push
- `./gradlew build` clean on both loaders
- Release jars in `*/build/libs`

**Exit criteria:**
- [ ] Mod loads without errors on Fabric and NeoForge MC 26.3
- [ ] All phases 0–5 exit criteria met
- [ ] CI passes on `main`
- [ ] Version `0.2.0` tagged in `CHANGELOG.md`

---

## Versioning

Follow the `mod_version` in `gradle.properties`. Breaking content changes bump
minor version; bug fixes bump patch. Keep `package.json`, `.claude-plugin/plugin.json`
and `.claude-plugin/marketplace.json` versions in sync (per repo AGENTS.md) when
publishing to the broader Universal Minecraft Modder ecosystem.

---

## Decision Log

| Date | Decision | Rationale |
|------|----------|-----------|
| 2026-12-02 | OSRS XP curve (1–99, 200M cap) | Matches `XpTable.java` and OSRS design source |
| 2026-12-02 | 9 starting skills only | Keeps Phase 0 scope manageable |
| 2026-12-02 | 40-tick (2s) prayer drain pulse | Simple server-tick alignment; easy to tune |
| 2026-12-02 | Multi-loader via `IPlatformHelper` | Keeps `common/` loader-neutral per AGENTS.md |
| 2026-12-02 | Rune cost consumed from inventory | Classic RS feel; no essence/currency abstraction yet |
| 2026-12-02 | Fishing XP via item pickup of raw fish | Simpler than hooking fishing rod mechanics; covers shrimp/lobster/shark |
| 2026-12-02 | Firemaking XP via flint & steel on logs | Simple right-click block interaction; aligns with OSRS log-burning |
| 2026-12-02 | Cooking XP deferred to furnace hook | Requires block entity or recipe event hooks; marked for follow-up |

- Coin pouch with formatting and cap
- Player-to-player trade window (future: screen + networking)
- Grand Exchange-lite GUI (buy/sell offers, simple price tracking)
- Item sinks (repair, alchemy removal, shop fees)

**Exit criteria:**
- [ ] All registered items have high alchemy values
- [ ] Shop offers display correctly in skills screen
- [ ] GP pouch persists across sessions (PlayerSkillsData serialization)
- [ ] Trade window opens and transfers items between players


**Exit criteria:**
- [ ] `Skill.java` lists all 23 OSRS skills (plus Hitpoints at 10)
- [ ] Each skill has at least one repeatable XP source
- [ ] Level-gated tools/weapons enforce required levels
- [ ] XP table supports level 99 + 200M cap for all skills
- [ ] Skills screen scrolls/paginates if > 9 skills
- [ ] Unit tests added for new skill logic


**Artifacts:**
- `common/` — loader-neutral RPG data models, content declarations
- `fabric/` — Fabric entry, GUI, networking, commands
- `neoforge/` — NeoForge entry, config, attachments, networking, commands
- `gradle.properties` — `mod_id=minescape`, `mod_version=0.1.0`, MC 26.3, Java 25

