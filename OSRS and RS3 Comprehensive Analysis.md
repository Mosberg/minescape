# **Old School RuneScape and RuneScape 3 Reference and Design Notes**

This is a broad, time-sensitive reference draft, not an exhaustive or fully
verified encyclopedia. It includes a mixture of official Jagex sources,
community-maintained mechanics references, third-party guides, forum posts,
and individual player data. A citation's presence does not mean that claim was
independently verified. Treat prices, release dates, game rules, and live
statistics as snapshots that need rechecking before reuse.

The original scope requested full inventories of both games. This document does
not meet that scope: full training tables, legacy quest and item catalogs,
complete world/minigame coverage, detailed client settings, and proprietary
server internals remain evidence gaps. Unknowns should remain unknown rather
than being inferred.

## **Coverage and Evidence Limits**

The table below summarizes what the draft discusses; it does not certify every
listed claim. Many 2026 claims rely on secondary sources and have not been
confirmed against official records.

| System Domain | Topics Discussed | Known Evidence Gaps |
| :---- | :---- | :---- |
| Account, Membership & Social | Account modes, a March 2026 membership-price article, and selected social systems | Many account and bond claims are from community sources; current terms and restrictions need official verification |
| Skills & Experience | XP milestones, Sailing, selected RS3 110/120 claims | Full training, unlock, pet, outfit, and location catalogs are absent; several RS3 claims need primary-source checks |
| Combat & PvP | OSRS combat formulas and selected RS3 combat changes | Most RS3 ability data and PvP rules are not inventoried; exact feature dates and current behavior require source checks |
| Equipment & Consumables | Selected newer items and equipment examples | No complete item database or full repair/degradation/effect coverage |
| Quests, World & Activities | Selected recent expansions, quests, and roadmap items | No complete quest, geography, minigame, or player-owned-content catalog |
| Economy & PvM | Selected GE tax, raid, and enforcement claims | Several values come from secondary sources; no complete drop tables or RS3 economy comparison |
| Interfaces, Settings & Technical | Selected UI topics and public-facing tick/combat descriptions | Proprietary engine, networking, pathfinding, and NPC-spawn internals are not documented |

### Verification snapshot

Pages fetched for this audit include the OSRS Wiki's raw melee DPS article
(community-maintained mechanics reference), Jagex's March 10, 2026 membership
price article, Jagex's November 19, 2025 Sailing release article, Jagex's
November 3, 2026 Quest Month article, and Jagex's July 23, 2025 Varlamore
press release. These provide primary evidence for the specific claims they
state, not for every neighboring claim in this draft.

The official membership article confirms the published 1-month, 12-month, and
single-Bond price table for the listed regions. It does not substantiate the
multi-Bond bundle prices or redemption estimates in the previous version of
this table; those values are omitted here pending a current official source.
The cited official Quest Month page confirms that The Fractured Archive was
live by November 3, 2026, but the draft's precise October 20 release date was
not verified from an official release page during this check. RS3 2024–2026
feature claims were not comprehensively rechecked.

For ongoing research, prefer official Jagex updates/support pages for release
dates, prices, and account rules; use the OSRS Wiki for transparent,
community-maintained mechanics documentation; label third-party guides,
Reddit, and player profiles as secondary evidence.

## **Comprehensive Game Design Documentation**

### **Account Infrastructure, Membership Tiers, and Social Systems**

Both OSRS and RS3 authenticate through unified Jagex Accounts, which consolidate up to 50 individual characters under one login managed via the Jagex Launcher or mobile clients2. Subscriptions remain billed per character rather than per Jagex Account, though active membership on any character unlocks members-only content in both OSRS and RS3 simultaneously6. According to a community membership guide, OSRS membership unlocks 9 extra skills, over 170 quests, every raid, and a world map four times larger than free-to-play45; official RS3 marketing states that RS3 membership unlocks over 230 extra quests and 12 additional skills46.  
On March 10, 2026 (effective April 9, 2026 for existing renewals), Jagex discontinued its 6-month subscription tier and raised 1-month, 12-month (formerly Premier), and Bond prices globally17. Monthly subscriptions established prior to September 27, 2024 retain grandfathered pricing while unbroken (including a 14-day billing-issue grace period), though grandfathered terms were removed from Terms & Conditions, Bonds, and annual plans18. Legacy Premier Monthly Drops and Tokens were retired on March 30, 2026, while 12-month subscribers logging in from November 3, 2025 onward received a permanent one-time unlock of 100 bank spaces, followed by an expanded Cosmetic+ Package in November 202648.

| Offering / Tier | USD | GBP | EUR | AUD | CAD | Evidence |
| :---- | :---- | :---- | :---- | :---- | :---- | :---- |
| 1-Month Membership | $14.99 | £10.99 | €13.49 | A$20.99 | C$18.99 | Official Jagex price article, March 10, 2026 [17] |
| 12-Month Membership | $131.88 ($10.99/mo) | £95.88 (£7.99/mo) | €119.88 (€9.99/mo) | A$185.88 (A$15.49/mo) | C$167.88 (C$13.99/mo) | Official Jagex price article, March 10, 2026 [17] |
| 1 Bond (direct cash) | $9.99 | £7.49 | €8.99 | A$13.99 | C$12.49 | Official Jagex price article, March 10, 2026 [17] |

The official article says the 6-month package was removed from sale on March 10,
2026, while existing subscribers were unaffected. Bond redemption durations,
multi-Bond discounts, pouch limits, conversion fees, and live Grand Exchange
prices are separate, time-sensitive claims cited to community sources in this
draft; they have not been independently checked in this audit and should not be
treated as current official terms.

The draft also describes cross-world social systems, Bond transfers, raid
grouping-board filters, and spectator limits. Those specific mechanics were not
validated against current official sources in this audit and should not be
treated as verified requirements.

### **Account Modes and Rulesets**

Account restrictions are locked at character creation—via Tutorial Island in OSRS or equivalent onboarding in RS3—to enforce distinct economic and survival rulesets4.

> 1. **Normal (Main) Accounts**: Unrestricted player-to-player trading, Grand Exchange access, multiplayer PvM loot sharing, and standard gravestone death recovery50.  
> 2. **Ironman (OSRS and RS3)**: Solo self-sufficient accounts barred from trading, the Grand Exchange, and external item transfers; since April 9, 2025, OSRS Ironmen can gift Bonds to other players, and certain OSRS Slayer monsters discredit loot and XP if another player hits a 0 to curb alt-account tanking16.  
> 3. **Hardcore Ironman (OSRS and RS3)**: Single-life Ironman variant where unsafe PvM deaths revoke Hardcore status4. In OSRS, permanent Ironman locking was replaced on October 23, 2024 with a 90-day downgrading cooldown for Jagex Account characters16.  
> 4. **Ultimate Ironman (OSRS only)**: Bank-disabled Ironman mode relying on inventory, deathbanks, and S.T.A.S.H. units (expanded June 21, 2023 to hold Abyssal tentacles, Guardian boots, and Primordial boots)16. Updates in July and November 2024 added toggles for PvM ornamented-item protection and Death animation overrides16.  
> 5. **Group Ironman (OSRS and RS3)**: Cooperative Ironman squads of 2 to 5 players sharing storage and competing on group leaderboards11. OSRS launched GIM (and Hardcore GIM) on October 6, 20214; RS3 launched GIM on October 28, 2024 with tiered Group Journeys (for example, Journey Tier 1 requires 50 multiplied by group size in total level and 5 multiplied by group size in quest points)11.  
> 6. **Hardcore Worlds (OSRS only, launched November 4, 2026\)**: A permanent, members-only server cluster (listed as 30 worlds in the launch newspost, but 32 live worlds numbered 634–674 according to community verification) featuring normal XP and drop rates alongside an open player-to-player economy and separate Grand Exchange4. Fresh characters opt in via Death's Delegate on Tutorial Island and spawn in Death's Office4. Applying the Hardcore Group Ironman ruleset, roughly 99% of deaths are unsafe—including Fight Caves, the Inferno, Nightmare Zone, Chambers of Xeric, The Fractured Archive, and Player-Owned Houses4. Gravestone items are permanently deleted on death (Wilderness PK follows standard drop rules), forcing the player to either reset the character or transfer off Hardcore Worlds4. Every character begins with an Escape Crystal; alongside launch, Jagex cut its price from 75,000 to 10,000 GP (sold by Death), enabled status-effect cleansing (poison/burn), and preserved teleportation up to level 30 Wilderness4. A community tracker counted 3,114 early launch deaths (2,253 to non-Wilderness NPCs, 343 to Wilderness NPCs, 277 to players, and 241 unnamed), beginning with a Jagex-verified death 9 seconds post-Tutorial Island4. Death broadcasts enforce tiered thresholds: the first two deaths always broadcast, the third+ requires 100 total level, the fifth+ requires 200 total level, and deaths past the 20th are capped at once daily4.

### **Experience Systems and Skill Ceilings**

Both titles share an exponential experience curve through level 99, where level 92 (6,517,253 XP) is roughly halfway to level 99 (13,034,431 XP), and individual skills cap at 200,000,000 XP10. In OSRS, all 24 skills—Attack, Strength, Defence, Ranged, Prayer, Magic, Hitpoints, Runecraft, Construction, Agility, Herblore, Thieving, Crafting, Fletching, Slayer, Hunter, Mining, Smithing, Fishing, Cooking, Firemaking, Woodcutting, Farming, and Sailing—cap functionally at level 99, producing a maximum total level of 2,37610.  
In RS3, functional skill caps split across levels 99, 110, and 120, requiring approximately 104.3M XP for standard level 120 skills and 80.6M XP for Invention level 120 (which scales further to level 150\)23. Verified 120 skills include Dungeoneering, Invention, Slayer, Archaeology, and Necromancy12. Between 2024 and 2026, Jagex systematically expanded legacy 99 skills to true level 110, using the 100–110 bracket to test modernized gathering and processing mechanics without delaying releases for full 1–99 reworks35. Note a minor discrepancy in available 2026 records: a Reddit community summary states that Fishing, Cooking, Hunter, Summoning, and non-Necromancy combat skills remained below 110/12012, whereas a RuneScore profile tracker updated November 23, 2026 lists "Level 110 Ranged" alongside Mining, Firemaking, Woodcutting, and Thieving as earnable RuneScore achievements56.

| RS3 110 Extension | Release Window | Documented 100–110 Content and Mechanics |
| :---- | :---- | :---- |
| Mining & Smithing | Mid-202421 | Primal ores and bars, Primal Pickaxes (base to \+5), Primal Ore Box, Primal 2-handed swords (+5), tier-90/100 tank melee gear21 |
| Woodcutting, Fletching & Firemaking | December 9, 202431 | Eternal Magic trees/logs (per-player/group timers, Tree Time Sprites, Lumberjack's Courage, enchanted nests), Primal Hatchet, Primal Arrows, Eternal Magic & Primal Crossbows, workbench, "burial"-style fletching, Masterwork ranged weapon30 |
| Runecrafting | Early 202530 | Endgame Magic weapon crafting (Eternal Magic wands and orbs), Time runes, and Aether/combination runes21 |
| Crafting | June 16, 202561 | High-tier Ranged and Magic armor crafting, completing craftable gear parity with Smithing30 |
| Thieving | 2025–202612 | Extended true level cap to 110 (granular training tables not itemized in corpus)12 |

### **Combat Architectures and Mathematical Models**

#### **Old School RuneScape Combat System**

The OSRS Wiki's melee DPS article provides the following community-maintained
summary formulas [86]. They describe selected melee calculations, not the
entire combat engine:

- Effective attack level: `floor((Attack level + boost) * prayer multiplier) + stance bonus + 8`.
- Maximum attack roll: `effective attack level * (style attack bonus + 64)`.
- Player defence roll: `effective Defence level * (matching defence bonus + 64)`.
- NPC defence roll: `(NPC Defence level + 9) * (matching defence bonus + 64)`.
- Hit chance when attack roll `A > D`: `1 - (D + 2) / (2 * (A + 1))`.
- Hit chance when `A <= D`: `A / (2 * (D + 1))`.
- Base melee max hit: `floor(0.5 + effective Strength * (Strength bonus + 64) / 640)`.

The effective level includes the appropriate stance and prayer modifiers; the
full game also has boosts, target-specific multipliers, special attacks, and
other effects. A successful damage roll ranges from 0 to max hit, but the
game converts a successful 0 roll to 1 damage. A missed accuracy roll remains
0 damage. Therefore, for a uniform damage roll with positive max hit, average
damage conditional on a successful accuracy roll is
`maxHit / 2 + 1 / (maxHit + 1)` [86]. The earlier version of this document
incorrectly described the 0-to-1 conversion as merely a minor approximation;
the cited mechanics reference explicitly includes it.

The formulas above do not imply that MineScape implements equivalent combat.
MineScape currently applies only a prototype melee path; see
[ARCHITECTURE.md](ARCHITECTURE.md) for its limits.

#### **RuneScape 3 Combat System**

RS3 operates an ability-bar system (Evolution of Combat) spanning Melee, Magic, Ranged, and Necromancy, alongside Legacy and Revolution automation modes1. In March 2024, Jagex deployed a combat overhaul aligning Melee, Ranged, and Magic with Necromancy's damage calculation, hit-chance scaling, and critical-strike mechanics14. Under this model, hit chance below 100% scales damage output down proportionally rather than relying solely on binary misses23. Player theorycrafting on Reddit notes that critical-strike builds combine a 10% base critical chance with gear and Invention perks (such as \+8.8% from Biting 4 and \+4% from Stalker's Ring for 22.8% total crit chance in Ranged, outperforming Equilibrium's \+14% damage cap that disables base crits)32. Following an extended combat beta, a follow-up Combat Modernisation update was scheduled for early 2026 to prune redundant abilities, add new abilities, and streamline combat across all styles15.

### **Economy, Taxation, Travel, and Enforcement Telemetry**

According to community Grand Exchange guides, OSRS imposes a 2% seller tax
deducted upon sale completion, rounded down per individual item and capped at
5,000,000 GP per unit (reached at a 250,000,000 GP unit price) [39]. These
specific tax exemptions, buy limits, and rounding details have not been
independently verified against an official source in this audit. Treat them as
secondary-source claims and recheck before use.
World travel blends traditional teleports (Games necklace, Fairy Rings such as AIQ, Guthixian temple teleport scrolls, Archivist's folio, RS3 Lodestones, and OSRS Home Teleport—which redirects to Death's Office on Hardcore Worlds) with ocean navigation via Sailing vessels and Wilderness Escape Crystals (effective up to level 30 Wilderness)4. Official Jagex enforcement telemetry for October 2026 reported 138,702 OSRS macro bans (7.71M year-to-date: 7.26M F2P and 446k P2P), 19,276 RWT bans (178,557 year-to-date), and 3.96 trillion GP in wealth removed during October alone (39.2 trillion GP year-to-date)20. Equivalent RS3 Grand Exchange tax parameters and enforcement figures are not detailed in the corpus.

### **Endgame PvM, Quests, Geography, and Integrity Reforms**

#### **OSRS The Fractured Archive (Raids 4\) and 2025–2027 Roadmap**

Third-party guide [5] reports that The Fractured Archive launched on October 20,
2026. A Jagex article published November 3, 2026 confirms that the raid was live
by that date, but the precise October 20 release date was not confirmed from an
official launch article during this audit. The following encounter details and
drop figures are secondary-source claims and have not been independently
verified.

The raid is described as requiring *While Guthix Sleeps* (180 Quest Points, 72
Thieving, 67 Magic, and 66 Agility unboostable) and a *The Fractured Archive*
miniquest. Teams of 1 to 8 players clear 5 of 8 bosses per run: Archive Guardian
first, one choice from each of three paired doors, and Ocellus last [5]. Other
claimed details include equal loot points across paths, a 700-point run, and
contribution changes for deaths and defence-draining attacks [5].
The Collection Log contains 17 slots, including the Orion pet (1/750 from standard chest), untradeable Archivist's folio and Elemental fragments (+2 base max hit for matching elements), and five tradeable uniques weighted out of 15: Rondache (5/15; 2 flat armour, stores mitigated damage for Shield Bash), Zorya's tome (4/15; 3-tick magic spec weapon), Horn of Bran (3/15; unlocks Zeal prayer, Piety \+5% Attack and Strength), Ascension crossbows (2/15; dual-wield firing Ascension bolts crafted at 86 Fletching from shards and enchanted at 57 Magic), and the Obligator megarare (1/15; 5-tick Lunge AoE / 3-tick Smash crush weapon, recorded between 2.31B and 2.95B GP on early third-party drop trackers)5. On November 18, 2026, Jagex added Practice Mode (phase skipping, unlimited Guthixian root healing 20 HP, no loot/records), reverted a 10% duo HP buff, and adjusted team unique odds from 1/16 to 1/17 for 1–2 players5. An OSRS Wiki estimate cited on November 30, 2026 placed experienced duo runs at 18,921,000 GP/hr and trios at 17,197,000 GP/hr5.  
Surrounding 2025–2027 OSRS milestones include *Varlamore: The Final Dawn* (July 23, 2025, featuring the Doom of Mokhaiotl)8, Yama (creating endgame utility for the Purging Staff)69, Quest Month (November 2026, introducing *The Graveyard* Master quest \[65 Sailing, 65 Agility, 56 Woodcutting, 54 Fletching, Olaf's Quest sequel, dual-intensity Agility course\], *Rag and Bone Man III*, *A New Leaf*, *The Writing's on the Wall*, *A Shell of a Friend*, *The Birds and the Wasps*, *Mudfoot's Big Adventure*, *A Ruff Situation*, *Ides of Milk*, and a 28-slot wearable bone sack)20, and RuneFest 2026 Summit-polled expansions for 2027: *Menaphos* (Spring 2027, Desert continuation and OSRS's first Skilling Dungeon), *Dungeons of Gielinor* (5+ bosses), *Fairytale III*, *The Chosen Commander*, *Tower of Xophoros* (Autumn 2027), and an exploratory Mining & Smithing rework36.

#### **RS3 Treasure Hunter Removal, Integrity Roadmap, and Expansions**

Following a 124,985-vote poll in November 2025, Jagex ended Treasure Hunter key sales and Offerwall integrations on January 12, 2026, and permanently removed Treasure Hunter alongside 225 Direct XP and skilling items from sale on January 19, 20261. Remaining direct purchases were limited to capped storable Bonus XP per skill and grounded cosmetics, paired with a 2026 Integrity Roadmap covering UI overhaul, visual cohesion, aura reworks, dailyscape reduction, optional cosmetic visibility toggles, and full in-game deletion of legacy MTX items targeted for January 1, 202743. Simultaneously, RS3 restored classic Lumbridge geography—rebuilding Lumbridge Castle walls, removing the Lumbridge Crater and Nexus, relocating Shattered Worlds' temple, and restoring the Swamp Caves and Water Altar13.  
Recent RS3 world and PvM expansions include the 2024 Daemonheim, Kandarin, and Rellekka graphical reworks and Daemonheim Archaeology site35, the endgame showdown with Amascut, the Devourer (and Nakatra, Devourer Eternal) in the Desert storyline30, and the Havenhythe expansion (Part 2 launching September 28, 2026, featuring *Visions of Havenhythe* and the sanguine blight at Amberfell)38. Outside the two core MMOs, Jagex launched the survival crafting spin-off *RuneScape: Dragonwilds* in Steam Early Access on April 15, 2025, scheduled for full multi-platform release on September 15, 20261.

### **Interface, Settings, and Technical Implementation Notes**

On the client side, OSRS received a World Switcher engine update in late November 2026 adding login-screen and in-game filters for game modes (including Hardcore Worlds), geographic regions, membership status, inline activity labels, and a compact desktop mode4. Community usage relies heavily on RuneLite plugins providing Quest Helpers, skill XP progress bars, Barracuda Trials pathfinders, Chambers of Xeric room timers, and Wilderness multicombat/dragon-spear boundary overlays29. RS3's 2026 Integrity Roadmap commits to modernizing its customizable UI and adding cosmetic visibility toggles43, while granular native settings (GPU rendering, draw distance, audio sliders, camera presets) and low-level server networking, NPC spawn logic, and tile pathfinding internals remain outside the verified source corpus.

## **Comparative Analysis and Feature Matrix**

Although OSRS and RS3 share a tick-based simulation heritage and unified Jagex Account login layer, their design philosophies prioritize contrasting player incentives2. OSRS emphasizes deterministic 600 ms rhythm execution, gear-switching precision, community-polled gating, and strict XP integrity (rejecting buyable XP while allowing Bonds)7. RS3 prioritizes active ability rotations, layered critical-strike and perk optimization, and 110–120 progression ceilings, though its January 2026 elimination of Treasure Hunter signals a strategic pivot back toward progression integrity and visual cohesion1.

| Dimension | Old School RuneScape (OSRS) | RuneScape 3 (RS3) |
| :---- | :---- | :---- |
| Simulation & Combat | 600 ms tick loop in RuneScript; 3 styles (Melee, Ranged, Magic); accuracy vs defence roll \+ uniform hit distribution3 | Ability-bar EoC (plus Legacy/Revolution); 4 styles (Melee, Magic, Ranged, Necromancy); 2024 damage/crit rework \+ 2026 Combat Modernisation1 |
| Skills & Ceilings | 24 skills (all 1–99; max total 2,376; 200M XP cap); includes exclusive Sailing (Nov 2025\)9 | Skills cap at 99, 110, or 120 (Invention to 150); confirmed 110s: Mining, Smithing, WC, Fletching, Firemaking, RC, Crafting, Thieving12 |
| Account Modes | Normal, Ironman, HCIM, UIM, GIM/HCGIM (Oct 2021), Hardcore Worlds (Nov 2026\)4 | Normal, Ironman, HCIM, Group Ironman (launched Oct 28, 2024\)11 |
| Monetization & Integrity | Subscription \+ Bonds only; no direct XP MTX45 | Subscription \+ Bonds; Treasure Hunter & 225 direct-XP items removed Jan 19, 2026; capped Bonus XP & grounded cosmetics remain1 |
| Quests & Completionism | 170+ P2P quests (community estimate); Quest Points; Collection Log (e.g., 17 slots in TFA)33 | 230+ P2P quests (official); RuneScore achievement system; 120/Comp progression; 363+ QP in 2026 profiles46 |
| 2025–2026 Flagship Updates | Sailing (Nov 2025), Varlamore: Final Dawn (Jul 2025), The Fractured Archive (Oct 2026), Hardcore Worlds & Quest Month (Nov 2026\)4 | 110 RC/Crafting/Thieving (2025–2026), Amascut boss, Lumbridge restoration (Jan 2026), Havenhythe Part 2 (Sep 2026\)12 |
| Economy & Tax | GE 2% seller tax (5M GP cap/item; Bonds & \<50 GP exempt); 4h buy limits; HC Worlds isolated economy4 | GE active (tax parameters not in corpus); Bonds transferable via Jagex Account6 |

## **Wiki-Style Reference Manual for Verified 2024–2026 Content**

### **OSRS Sailing Skill Reference (Levels 1–99)**

Sailing is a members-only OSRS skill unlocked via the Novice *Pandemonium* quest (started with Will and Anne on Port Sarim docks; awards a Raft, Captain's Log, 1 Quest Point, and 300+100 Sailing XP)9. Constructing ship upgrades awards Construction XP, while navigation, trimming sails (within 12 seconds of wind gusts for speed and 10.5 XP on a Raft), charting, salvaging, trawling, and naval combat grant Sailing XP9. Hired crew carry three attributes: Helmsmanship (ship control), Privateering (cannons/combat), and Deckhandiness (salvaging, trawling, and repairs)82. Note that community leveling guides vary slightly on Oak Mast materials (citing 10 oak logs29 versus 15 oak planks9). XP-per-hour figures below reflect estimates from community guides and calculators29.

| Vessel / Facility / Activity | Sailing Req | Cross-Skill / Material Requirements and Mechanics | Estimated XP Rate / Yield |
| :---- | :---- | :---- | :---- |
| The Raft | 1 | Awarded via *Pandemonium*; required permanently for narrow sea-charting9 | \~7k–10k XP/hr early Courier tasks77 |
| The Skiff | 15 | Costs 15,000 coins; mandatory for Barracuda Trials68 | Core mid-to-endgame trial vessel77 |
| The Sloop | 50 | Large hull/keel parts; supports dual hooks/cannons and 2 crew28 | Up to 90k–95k XP/hr salvaging77 |
| Oak Mast & Linen Sails | 24 | 11 Con, 12 Crafting; 10 oak logs (or 15 planks), 40 iron nails, 5 linen cloth9 | Speed boost; required for Tempor Tantrum82 |
| Iron Helm / Oak Hull / Iron Keel | 17 / 20 / 22 | 14 Con (3 oak planks, 6 iron bars) / 8 Con (10 oak hull, 300 iron nails, 20 swamp paste) / 17 Con (10 iron keel)29 | Gentle rapids navigation & hull/armour scaling29 |
| Mithril Helm / Adamant Keel / Camphor Mast | 55 / 66 / 68 | 8 mithril bars / 50 adamantite bars / 60 Con, 74 Smithing (or 73 Sailing+helm), 39 Crafting & Farming9 | Unlocks Jubbly Jive & Gwenith Glide trials82 |
| Courier (Port) Tasks | 1–99 | Deliver crates via Ledger Table; retrieval tasks award 2x XP29 | \~30k (lvl 46), \~55–72k (lvl 62), up to 145–150k XP/hr (lvl 76+)29 |
| Sea Charting | 1–38+ | One-off surveys: Spyglass (1), Crowbar (12), Current Duck (22), Diving gear (38)9 | High one-time efficiency per region77 |
| Shipwreck Salvaging | 15–87+ | Small (15) to Merchant (87); sort at port or at sea (42+); Bronze–Dragon hooks9 | 12k (lvl 42\) to 90–95k XP/hr (lvl 87, 2 crew, Rune/Dragon)77 |
| Bounty Tasks (Naval Combat) | 28/30–80+ | Bronze–Dragon cannons; scales with Ranged, Rigour, Elite Void, Twisted Buckler28 | 3,465 XP (lvl 30\) to 47,080 XP (lvl 80 Orca/Kraken); up to \~200k XP/hr82 |
| Barracuda Trials | 30 / 55 / 72 | Timed Skiff laps (Red/Swordfish, Blue/Shark, Yellow/Marlin): Tempor Tantrum (30), Jubbly Jive (55), Gwenith Glide (72)29 | Fastest method: 30k–200k XP/hr (\~74 hrs 30–99); Marlin up to 19,410 XP/run77 |
| Deep Sea Trawling | 56–84+ | Trawling nets (Rope 56, Linen 65, Hemp 76, Cotton 84); stores fish crates in cargo81 | Dual Sailing \+ Fishing XP (700–1,500 XP/100 rolls)81 |

Island mooring points expand skill integration at sea: The Great Conch (level 45: gryphons, coral farming, camphor trees, blue crabs), The Onyx Crest (level 47: lantern harpooning), Charred Island (level 60: lava strykewyrms, rubium mining at 48 Mining, four runite rocks at 85 Mining), Wyrmscraig (level 62: Mad Angel, Mortimer, goat hunting, golem crafting), and The Crown Jewel (level 64: rainbow crabs, 77 Hunter/Cooking)9.

### **OSRS The Fractured Archive (Raids 4\) Boss Reference**

Teams reach the Chasm of Tears lobby via Guthixian temple teleport scrolls (1/12 drop in stacks of 2 from Tormented Demons), Games necklace to Tears of Guthix with a lit sapphire lantern, or Archivist's folio (5 teleports per Ascension shard)33. Up to 100 spectators may observe a run to unlock music tracks33.

| Room | Boss(es) | Combat / Listed HP | Weaknesses and Defence Notes (Post-Oct 21 Patch) |
| :---- | :---- | :---- | :---- |
| 1 (Fixed) | Archive Guardian | 984 / 550 (shield bar) | Fire 80%, Crush \+20; immune to poison, freezes, Ancient Magicks5 |
| 2 (Choice) | Ezekiel OR Bork & the Smorks | Ezekiel 984 (3,000 HP); Bork 871 (1,500 HP) \+ Smorks 640 (600 HP) | Ezekiel: Earth 25%, Ranged \+445/+370/+320; Bork: Earth 40%, Crush \+10 (10 flat armour, 0 stunned); Smorks: Earth 85%, Magic \+400, 2 flat armour5 |
| 3 (Choice) | Moia OR Dreadnoth the Jellied | Moia 1,064 (785 HP); Dreadnoth 888 (2,100 HP) | Moia: Air 80%, Stab \+20, Crush \+15; Dreadnoth: Fire 85%, 40% freeze resist, Demon (spawns prayer-draining jellies at 85%/65%/45%)5 |
| 4 (Choice) | The Dagon'hai OR Xarth | Xarth 912 (2,600 HP) | Xarth: Water 85%, Crush \+20, Demonbane; defence floor 170 → 102 (Venator bow bounces consume 1 buff/shot)20 |
| 5 (Fixed) | Ocellus (4 stages) | Multi-phase (incl. The Blade) | P1: Light/Heavy Ranged \+50 (def floor 215 → 129); P2 The Blade: def floor 250 → 0; P3: Crush \+30 (def floor 250 → 150); stand on tendrils or take 80+ hits5 |

Team unique drop rates scale statically by party size following the November 18, 2026 adjustment: 1–2 players \= 1/17 (5.88%), 3 \= 1/12.5, 4 \= 1/10.5, 5 \= 1/9.5, 6 \= 1/8.5, 7 \= 1/8, and 8 \= 1/7.5 (13.33%)5. Standard personal chests grant 3 rolls on the /330 table (each roll has a 1/51 chance to quintuple quantity), and Living Record cosmetic capes unlock at 100, 500, 1,000, 1,500, and 2,000 completions5.

## **Progression Trees, Dependency Graphs, and System Interaction Flows**

### **OSRS and RS3 Progression Trees**

| Stage | OSRS Progression Milestones | RS3 Progression Milestones |
| :---- | :---- | :---- |
| Onboarding & Mode Lock | Tutorial Island → select Normal, Ironman, HCIM, UIM, GIM, or Death's Delegate for Hardcore Worlds4 | Tutorial onboarding → select Normal, Ironman, HCIM, or Group Ironman (2–5 team Journey Tiers)11 |
| Early Game | *Pandemonium* (1 Sailing), *Prying Times* (12 Sailing), *Current Affairs* (22 Sailing); Stronghold GP for 10k Escape Crystal on HC Worlds9 | Legacy/Revolution bars; Group Journey Tier 1 (50×group total level, 5×group QP); organic progression post-Jan 2026 TH removal1 |
| Mid Game | Sailing 30–72 Barracuda Trials & Sloop (50); 180 QP \+ 72 Thieving/67 Magic/66 Agility for *While Guthix Sleeps*; 65 Sailing/Agility for *The Graveyard*28 | 1–99 skills; Invention perks (e.g., Biting 4); Daemonheim & mid-tier PvM25 |
| Endgame & Completion | *The Fractured Archive* (110+ Combat, 90+ melee/ranged, 96 Magic rec.); 2,376 Max Total; Collection Log & 200M XP10 | 110–120 skills (Necromancy, Slayer, Archaeology, Invention 150, Mining–Thieving 110s); Amascut & Zamorak; RuneScore & Comp Capes12 |

### **Content Dependency Graph**

| Target Content | Direct Prerequisites | Downstream Unlocks |
| :---- | :---- | :---- |
| *Pandemonium* (OSRS) | Active membership81 | Sailing skill access, Raft, Captain's Log, 1 QP, Courier & Salvaging loops9 |
| *Prying Times* (OSRS) | 12 Sailing, 30 Smithing, *The Knight's Sword*, 1 free task slot9 | Crowbar tool, advanced Sea Charting9 |
| *Current Affairs* (OSRS) | 22 Sailing, 10 Fishing9 | Current Duck tool, Catherby/Obelisk water charting9 |
| *The Graveyard* (OSRS) | 65 Sailing, 65 Agility, 56 Woodcutting, 54 Fletching, *Olaf's Quest*36 | Dual-intensity Agility course (Nov 2026\)36 |
| *The Fractured Archive* (OSRS) | *While Guthix Sleeps* (180 QP, 72 Thieving, 67 Magic, 66 Agility unboostable)33 | TFA Miniquest, 5-boss raid, Zeal prayer, Obligator, Ascension crossbows, Orion pet, Living Record capes5 |
| Amascut / Havenhythe (RS3) | Desert storyline (*Soul Searching*, Nakatra) / *Visions of Havenhythe*30 | Endgame Amascut encounter; Amberfell sanguine blight progression30 |

### **Skill Dependency Coupling**

OSRS Sailing couples directly into six existing skills: Construction (levels 8–60+) builds ship facilities and hulls; Smithing supplies lead (level 25), cupronickel (level 74), and adamantite nails; Woodcutting supplies camphor and rosewood (level 94); Crafting and Farming supply linen and hemp canvas sails; Ranged and Prayer scale naval cannon Bounty damage; and Deep Sea Trawling co-trains Fishing9. In parallel, The Fractured Archive couples 80 Ranged (Ascension crossbows) with 86 Fletching (chisel ascension shards into bolts) and 57 Magic (diamond/onyx bolt enchantment)33.  
In RS3, the 2024–2026 level 110 extensions establish a unified crafting triad across all three original combat styles: Mining (110) feeds Smithing (110) for Melee weapons and armor; Woodcutting (110) feeds Fletching (110) for Ranged weapons and Runecrafting (110) for Eternal Magic wands and orbs; Crafting (110) produces high-tier Ranged and Magic armor; and Invention augments upgraded skilling tools (such as Primal hatchets/pickaxes) and PvM gear with critical-strike perks21.

### **Core System Interaction Loops**

> 1. **OSRS Combat Tick Loop**: Player selects stance, gear, and prayers; the server resolves attack and defence rolls, hit chance, a damage roll (converting a successful 0 roll to 1), modifiers, hitsplat, and XP [86]. This is a high-level description, not a complete server implementation.
> 2. **Bond terms**: The source set verified the regional single-Bond direct-cash price in Jagex's March 2026 article [17]. Redemption durations, Bond pouch limits, GE prices/tax, cross-character transfers, and conversion fees were not independently checked here; do not treat the draft's prior values as current terms.
> 3. **Hardcore Worlds**: Death's Office behavior, Escape Crystal effects, unsafe-death percentages, item loss, broadcast rules, and character-reset/transfer rules are outside this audit's verified evidence. Do not treat the draft's prior description as a verified gameplay specification.

## **Structured JSON Knowledge Base and Relational Database Schema**

This JSON is a small, machine-readable subset of claims checked during this
audit. It intentionally omits volatile claims that were not independently
verified, including multi-Bond terms, detailed raid drops, and RS3 2024-2026
changes.

```json
{
  "schemaVersion": 1,
  "evidencePolicy": "A source supports only the claims it explicitly states.",
  "membershipPriceUpdate": {
    "published": "2026-03-10",
    "currency": "USD",
    "oneMonth": 14.99,
    "twelveMonth": 131.88,
    "oneBond": 9.99,
    "source": "https://secure.runescape.com/m=news/membership--bonds-price-change?oldschool=1"
  },
  "osrs": {
    "sailing": {
      "releaseDate": "2025-11-19",
      "source": "https://secure.runescape.com/m=news/sailing-is-out-today?oldschool=1"
    },
    "fracturedArchive": {
      "confirmedLiveBy": "2026-11-03",
      "exactReleaseDateVerifiedFromOfficialSource": false,
      "source": "https://secure.runescape.com/m=news/quest-month-kick-off-tfa-tweaks--more?oldschool=1"
    },
    "meleeFormula": {
      "baseMaxHit": "floor(0.5 + effectiveStrength * (strengthBonus + 64) / 640)",
      "successfulZeroDamageRoll": "convertedTo1",
      "source": "https://oldschool.runescape.wiki/w/Damage_per_second/Melee?action=raw",
      "sourceType": "community-maintained mechanics reference"
    }
  },
  "rs3": {
    "2024To2026Claims": "not comprehensively rechecked in this audit"
  }
}
```

The following conceptual SQL schema illustrates normalized storage for game
claims and their sources. It is a design example, not a deployed database.

```sql
CREATE TABLE sources (
    source_id TEXT PRIMARY KEY,
    url TEXT NOT NULL,
    source_type TEXT NOT NULL,
    published_at DATE
);

CREATE TABLE claims (
    claim_id TEXT PRIMARY KEY,
    game_code TEXT NOT NULL CHECK (game_code IN ('OSRS', 'RS3', 'BOTH')),
    claim_text TEXT NOT NULL,
    valid_as_of DATE,
    evidence_level TEXT NOT NULL
        CHECK (evidence_level IN ('primary', 'community_reference', 'secondary', 'unverified')),
    source_id TEXT REFERENCES sources(source_id)
);

CREATE TABLE skills (
    game_code TEXT NOT NULL CHECK (game_code IN ('OSRS', 'RS3')),
    skill_name TEXT NOT NULL,
    functional_level_cap SMALLINT NOT NULL,
    xp_cap BIGINT,
    source_id TEXT REFERENCES sources(source_id),
    PRIMARY KEY (game_code, skill_name)
);

CREATE TABLE characters (
    character_id TEXT PRIMARY KEY,
    game_code TEXT NOT NULL CHECK (game_code IN ('OSRS', 'RS3')),
    account_mode TEXT NOT NULL,
    world_ruleset TEXT NOT NULL DEFAULT 'STANDARD'
);

CREATE TABLE character_skills (
    character_id TEXT NOT NULL REFERENCES characters(character_id),
    game_code TEXT NOT NULL,
    skill_name TEXT NOT NULL,
    experience BIGINT NOT NULL DEFAULT 0,
    current_level SMALLINT NOT NULL DEFAULT 1,
    PRIMARY KEY (character_id, game_code, skill_name),
    FOREIGN KEY (game_code, skill_name) REFERENCES skills(game_code, skill_name)
);

CREATE TABLE quests (
    quest_id TEXT PRIMARY KEY,
    game_code TEXT NOT NULL CHECK (game_code IN ('OSRS', 'RS3')),
    quest_name TEXT NOT NULL,
    source_id TEXT REFERENCES sources(source_id)
);

CREATE TABLE quest_skill_requirements (
    quest_id TEXT NOT NULL REFERENCES quests(quest_id),
    game_code TEXT NOT NULL,
    skill_name TEXT NOT NULL,
    required_level SMALLINT NOT NULL,
    is_boostable BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (quest_id, game_code, skill_name),
    FOREIGN KEY (game_code, skill_name) REFERENCES skills(game_code, skill_name)
);
```

#### **Sources**

> 1. RuneScape \- Wikipedia, [https\://en.wikipedia.org/wiki/RuneScape](https://en.wikipedia.org/wiki/RuneScape)  
> 2. Jagex Accounts FAQ \- RuneScape Support, [https\://support.runescape.com/hc/en-gb/articles/34153372787857-Jagex-Accounts-FAQ](https://support.runescape.com/hc/en-gb/articles/34153372787857-Jagex-Accounts-FAQ)  
> 3. Archive: Combat Formulas \| Rune-Server, [https\://rune-server.org/threads/archive-combat-formulas.688072/](https://rune-server.org/threads/archive-combat-formulas.688072/)  
> 4. OSRS Hardcore Worlds Guide 2026: Rules, Deaths, Worlds, [https\://ironman.guide/hardcore-worlds](https://ironman.guide/hardcore-worlds)  
> 5. The Fractured Archive (TFA) OSRS Guide: Raid 4, [https\://oldschoolrunescape.org/bosses/the-fractured-archive/](https://oldschoolrunescape.org/bosses/the-fractured-archive/)  
> 6. OUT NOW RuneScape: Leagues: CATALYST (RS3), [https\://secure.runescape.com/m=news/out-now-runescape-leagues-catalyst-rs3?oldschool=1](https://secure.runescape.com/m=news/out-now-runescape-leagues-catalyst-rs3?oldschool=1)  
> 7. Server latency / tick rate? : r/runescape \- Reddit, [https\://www\.reddit.com/r/runescape/comments/jc9vke/server\_latency\_tick\_rate/](https://www.reddit.com/r/runescape/comments/jc9vke/server_latency_tick_rate/)  
> 8. Witness the Epic Conclusion to Old School RuneScape's Fan, [https\://www\.jagex.com/news/witness-the-epic-conclusion-to-old-school-runescape-s-fan-favourite-varlamore-content-with-varlamore-the-final-dawn-available-today](https://www.jagex.com/news/witness-the-epic-conclusion-to-old-school-runescape-s-fan-favourite-varlamore-content-with-varlamore-the-final-dawn-available-today)  
> 9. OSRS Sailing Guide for Ironmen (1-99), [https\://ironman.guide/articles/osrs-sailing-guide](https://ironman.guide/articles/osrs-sailing-guide)  
> 10. Sailing Skill Calculator OSRS, [https\://www\.skillcalculatorosrs.com/sailing/](https://www.skillcalculatorosrs.com/sailing/)  
> 11. Group Ironman Launches 28 Oct : r/runescape \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1gbxpz0/group\_ironman\_launches\_28\_oct/](https://www.reddit.com/r/runescape/comments/1gbxpz0/group_ironman_launches_28_oct/)  
> 12. Summary of big recent events for returning player? : r/runescape, [https\://www\.reddit.com/r/runescape/comments/1psiafn/summary\_of\_big\_recent\_events\_for\_returning\_player/](https://www.reddit.com/r/runescape/comments/1psiafn/summary_of_big_recent_events_for_returning_player/)  
> 13. A New Era for RuneScape Begins January 19 2026 \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1ovao34/a\_new\_era\_for\_runescape\_begins\_january\_19\_2026/](https://www.reddit.com/r/runescape/comments/1ovao34/a_new_era_for_runescape_begins_january_19_2026/)  
> 14. Combat is Finally Balanced in RuneScape 3 \| 2024 \- YouTube, [https\://www\.youtube.com/watch?v=NUqtMxKtQB4](https://www.youtube.com/watch?v=NUqtMxKtQB4)  
> 15. MAJOR Combat Changes are Coming to RuneScape \- YouTube, [https\://www\.youtube.com/watch?v=QfMboPdangw](https://www.youtube.com/watch?v=QfMboPdangw)  
> 16. Ironman mode — OSRS reference \| Gleason's Gielinor Guide, [https\://danielpgleason.com/osrs/reference/ironman-mode-6d1783a8/](https://danielpgleason.com/osrs/reference/ironman-mode-6d1783a8/)  
> 17. Membership & Bonds Price Change \- RuneScape, [https\://secure.runescape.com/m=news/membership--bonds-price-change?oldschool=1](https://secure.runescape.com/m=news/membership--bonds-price-change?oldschool=1)  
> 18. OSRS Bond Calculator \- OSRSPlan, [https\://osrsplan.com/calculators/grand-exchange/bond](https://osrsplan.com/calculators/grand-exchange/bond)  
> 19. Quest Month Kick Off, TFA Tweaks & More \- RuneScape, [https\://secure.runescape.com/m=news/quest-month-kick-off-tfa-tweaks--more?oldschool=1](https://secure.runescape.com/m=news/quest-month-kick-off-tfa-tweaks--more?oldschool=1)  
> 20. Quest Month Week 3 & TFA Practice Mode \- RuneScape, [https\://secure.runescape.com/m=news/quest-month-week-3--tfa-practice-mode?oldschool=1](https://secure.runescape.com/m=news/quest-month-week-3--tfa-practice-mode?oldschool=1)  
> 21. 110 Mining & Smithing Post-Launch \- This Week In RuneScape, [https\://runenation.org/news-and-updates/runescape-news/11127-110-mining-smithing-post-launch-this-week-in-runescape](https://runenation.org/news-and-updates/runescape-news/11127-110-mining-smithing-post-launch-this-week-in-runescape)  
> 22. Failed's Achievement Spreadsheet V2 (20 March 2019\) \- Scribd, [https\://www\.scribd.com/document/402664256/Failed-s-Achievement-Spreadsheet-V2-20-March-2019](https://www.scribd.com/document/402664256/Failed-s-Achievement-Spreadsheet-V2-20-March-2019)  
> 23. RuneScape \- NamuWiki, [https\://en.namu.wiki/w/RuneScape](https://en.namu.wiki/w/RuneScape)  
> 24. Old School RuneScape/Skills/Experience Table \- Wikibooks, [https\://en.wikibooks.org/wiki/Old\_School\_RuneScape/Skills/Experience\_Table](https://en.wikibooks.org/wiki/Old_School_RuneScape/Skills/Experience_Table)  
> 25. RS3 XP Table: Experience for Every Level 1-120 \| The Codex, [https\://www\.thecodexrs.com/xp-table](https://www.thecodexrs.com/xp-table)  
> 26. OSRS DPS Calculator – Melee Damage Per Second \- CalculatorLib, [https\://calculatorlib.com/osrs-dps-calculator](https://calculatorlib.com/osrs-dps-calculator)  
> 27. RS3 EOC 2 New Combat Update: Everything You Need To Know, [https\://www\.rpgstash.com/blog/rs3-eoc-2-new-combat-update-everything-you-need-to-know](https://www.rpgstash.com/blog/rs3-eoc-2-new-combat-update-everything-you-need-to-know)  
> 28. Sailing \- Everything You Need To Know \- OSRS Guide, [https\://www\.osrsguide.com/osrs-sailing-skill/](https://www.osrsguide.com/osrs-sailing-skill/)  
> 29. OSRS Sailing Guide 2026: Fastest Way to 99, [https\://tonsofxp.com/blog/osrs-sailing-guide](https://tonsofxp.com/blog/osrs-sailing-guide)  
> 30. New Area Expansion, Amascut Boss & More \- The RS Ahead Reveals\!, [https\://secure.runescape.com/m=news/new-area-expansion-amascut-boss--more---the-rs-ahead-reveals](https://secure.runescape.com/m=news/new-area-expansion-amascut-boss--more---the-rs-ahead-reveals)  
> 31. UPDATE 110 Woodcutting, Fletching & Firemaking \- Runescape 3, [https\://www\.youtube.com/watch?v=nkv7vt43K24](https://www.youtube.com/watch?v=nkv7vt43K24)  
> 32. RS3 PvM Upgrades Every Combat Style Needs (2026) \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1xq66lm/rs3\_pvm\_upgrades\_every\_combat\_style\_needs\_2026/](https://www.reddit.com/r/runescape/comments/1xq66lm/rs3_pvm_upgrades_every_combat_style_needs_2026/)  
> 33. The Fractured Archive Ironman Guide (Raids 4), [https\://ironman.guide/articles/fractured-archive-ironman-guide](https://ironman.guide/articles/fractured-archive-ironman-guide)  
> 34. The Fractured Archive OSRS — Raids 4 Bosses, Chest & Rewards, [https\://www\.osrstools.net/guides/fractured-archive](https://www.osrstools.net/guides/fractured-archive)  
> 35. 2025 Roadmap Hype vs Reality: A Short Comparison with the first, [https\://www\.reddit.com/r/runescape/comments/1euufve/2025\_roadmap\_hype\_vs\_reality\_a\_short\_comparison/](https://www.reddit.com/r/runescape/comments/1euufve/2025_roadmap_hype_vs_reality_a_short_comparison/)  
> 36. OSRS Roadmap: Every Date From November 2026 to Autumn 2027, [https\://mypvm.com/blog/osrs-roadmap-november-2026-to-autumn-2027](https://mypvm.com/blog/osrs-roadmap-november-2026-to-autumn-2027)  
> 37. shadoweddy \| Pink LSZ, [https\://pinkosrs.com/members/shadoweddy](https://pinkosrs.com/members/shadoweddy)  
> 38. Lodestone \- aggrgtr, [https\://www\.aggrgtr.com/lodestone](https://www.aggrgtr.com/lodestone)  
> 39. OSRS Grand Exchange Tax Details 2026 \- OSRS Flipping Pro, [https\://osrsflippingpro.com/osrs-grand-exchange-tax-details-2026/](https://osrsflippingpro.com/osrs-grand-exchange-tax-details-2026/)  
> 40. Biggest OSRS Grand Exchange Price Changes This Week, [https\://outof.games/realms/old-school-runescape/guides/867-osrs-grand-exchange-price-changes-this-week/](https://outof.games/realms/old-school-runescape/guides/867-osrs-grand-exchange-price-changes-this-week/)  
> 41. Myopia8 \- Reclusion Member \| RSClanTrack, [https\://rsclantrack.com/players/180065/profile](https://rsclantrack.com/players/180065/profile)  
> 42. RuneLite Plugin Stats, [https\://runelite.phyce.dev/](https://runelite.phyce.dev/)  
> 43. Vote Now On The Future of Treasure Hunter, MTX & RuneScape, [https\://www\.reddit.com/r/runescape/comments/1oja9pl/vote\_now\_on\_the\_future\_of\_treasure\_hunter\_mtx/](https://www.reddit.com/r/runescape/comments/1oja9pl/vote_now_on_the_future_of_treasure_hunter_mtx/)  
> 44. Jagex Just Hit the \$130 for One Character Wall : r/2007scape \- Reddit, [https\://www\.reddit.com/r/2007scape/comments/1rpy6d8/jagex\_just\_hit\_the\_130\_for\_one\_character\_wall/](https://www.reddit.com/r/2007scape/comments/1rpy6d8/jagex_just_hit_the_130_for_one_character_wall/)  
> 45. Is OSRS Membership Worth It in 2026? Cost, Bonds & How to Play, [https\://timesaver.gg/blog/osrs-membership-worth-it-2026](https://timesaver.gg/blog/osrs-membership-worth-it-2026)  
> 46. Membership Benefits & Plans \- RuneScape, [https\://rs.runescape.com/membership](https://rs.runescape.com/membership)  
> 47. Membership & Bonds Price Change \- March 10th 2026, [https\://steamcommunity.com/app/1343370/discussions/0/805719227954851244/?l=vietnamese](https://steamcommunity.com/app/1343370/discussions/0/805719227954851244/?l=vietnamese)  
> 48. 12-Month Membership Package \- RuneScape Support, [https\://support.runescape.com/hc/en-gb/articles/5674551467793-12-Month-Membership-Package](https://support.runescape.com/hc/en-gb/articles/5674551467793-12-Month-Membership-Package)  
> 49. Bonds will be tied to Jagex account and can be redeemed by any, [https\://www\.reddit.com/r/2007scape/comments/1xm4oi8/bonds\_will\_be\_tied\_to\_jagex\_account\_and\_can\_be/](https://www.reddit.com/r/2007scape/comments/1xm4oi8/bonds_will_be_tied_to_jagex_account_and_can_be/)  
> 50. OSRS Hardcore Worlds: Full Rules, Death & Release Date, [https\://osrstoolkit.com/osrs-hardcore-worlds-guide/](https://osrstoolkit.com/osrs-hardcore-worlds-guide/)  
> 51. OSRS Hardcore Worlds November 4 Guide: Death Rules, Unsafe, [https\://accountshark.net/blog/osrs-hardcore-worlds-november-4-guide-death-rules-unsafe-activities-reset-transfer-economy](https://accountshark.net/blog/osrs-hardcore-worlds-november-4-guide-death-rules-unsafe-activities-reset-transfer-economy)  
> 52. OSRS Raid 4 Fractured Archive Guide: Entry, Bosses, Paths, Loot, [https\://www\.bilsservices.com/blog/osrs-fractured-archive-raid-guide-systems-grouping-prep](https://www.bilsservices.com/blog/osrs-fractured-archive-raid-guide-systems-grouping-prep)  
> 53. OSRS GIM Shop: Group Ironman Items, Prices and Delivery, [https\://www\.bilsservices.com/blog/bils-gim-shop-guide](https://www.bilsservices.com/blog/bils-gim-shop-guide)  
> 54. Old School RuneScape \- Wikipedia, [https\://en.wikipedia.org/wiki/Old\_School\_RuneScape](https://en.wikipedia.org/wiki/Old_School_RuneScape)  
> 55. Group Ironman Launches 28 Oct \- RuneNation \- RuneNation, [https\://www\.runenation.org/news-and-updates/runescape-news/11183-group-ironman-launches-28-oct](https://www.runenation.org/news-and-updates/runescape-news/11183-group-ironman-launches-28-oct)  
> 56. a momon RS3 Stats: 3083 Total, 1.32B XP and What's Next, [https\://runesquire.com/player/a\_momon](https://runesquire.com/player/a_momon)  
> 57. Skills \| RuneScape Wiki \- Fandom, [https\://runescape.fandom.com/wiki/Skills](https://runescape.fandom.com/wiki/Skills)  
> 58. RuneScape Max Accounts for Sale \- Instant Delivery \- PlayerAuctions, [https\://www\.playerauctions.com/runescape-account/max/](https://www.playerauctions.com/runescape-account/max/)  
> 59. The 110 Runecrafting and Fletching updates : r/runescape \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1if7pp5/the\_110\_runecrafting\_and\_fletching\_updates/](https://www.reddit.com/r/runescape/comments/1if7pp5/the_110_runecrafting_and_fletching_updates/)  
> 60. 110 Woodcutting & Fletching (& Firemaking) \- New Skilling Update, [https\://www\.reddit.com/r/runescape/comments/1h7ci9y/110\_woodcutting\_fletching\_firemaking\_new\_skilling/](https://www.reddit.com/r/runescape/comments/1h7ci9y/110_woodcutting_fletching_firemaking_new_skilling/)  
> 61. Jagex unveils fourth MMO in the RuneScape Franchise, Plus, [https\://www\.gamesunit.de/artikel/jagex-unveils-fourth-mmo-in-the-runescape-franchise-plus-runescape-reignited-old-school-menaphos-and-235716.html](https://www.gamesunit.de/artikel/jagex-unveils-fourth-mmo-in-the-runescape-franchise-plus-runescape-reignited-old-school-menaphos-and-235716.html)  
> 62. OSRS Combat System Explained: Accuracy, Damage, Ticks, [https\://www\.combatcalculatorosrs.com/blog/osrs-combat-system-explained/](https://www.combatcalculatorosrs.com/blog/osrs-combat-system-explained/)  
> 63. OSRS DPS Calculator \- Melee Max Hit & Accuracy \- JSCalc Blog, [https\://jscalc-blog.com/osrs-melee-dps-calculator/](https://jscalc-blog.com/osrs-melee-dps-calculator/)  
> 64. prompt\_runescape.md  
> 65. RuneScape Combat Just Changed Forever (Combat Modernisation, [https\://www\.youtube.com/watch?v=dwPbSp7qIBY](https://www.youtube.com/watch?v=dwPbSp7qIBY)  
> 66. The Month Ahead & Shaping our Community : r/runescape \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1qtuet1/the\_month\_ahead\_shaping\_our\_community/](https://www.reddit.com/r/runescape/comments/1qtuet1/the_month_ahead_shaping_our_community/)  
> 67. Aage ka mahina aur hamari community ko milkar banana \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1qtuet1/the\_month\_ahead\_shaping\_our\_community/?tl=hi-latn](https://www.reddit.com/r/runescape/comments/1qtuet1/the_month_ahead_shaping_our_community/?tl=hi-latn)  
> 68. OSRS Sailing Leveling Guide (1-99) \- PlayerAuctions, [https\://www\.playerauctions.com/osrs-guide/skilling-leveling-guide/sailing-leveling-guide-1-99/](https://www.playerauctions.com/osrs-guide/skilling-leveling-guide/sailing-leveling-guide-1-99/)  
> 69. Varlamore The Final Dawn FAQ\! : r/2007scape \- Reddit, [https\://www\.reddit.com/r/2007scape/comments/1m1exva/varlamore\_the\_final\_dawn\_faq/](https://www.reddit.com/r/2007scape/comments/1m1exva/varlamore_the_final_dawn_faq/)  
> 70. Quest Points OSRS (Nov 2026\) \| Spruce Hacks, [https\://sprucehacks.com/quests/quest-points/](https://sprucehacks.com/quests/quest-points/)  
> 71. One-life Hardcore Worlds planned for November 4, 2026, in Old, [https\://digg.com/gaming/gxemhhzh](https://digg.com/gaming/gxemhhzh)  
> 72. Upcoming Treasure Hunter Changes \- January 12th : r/runescape, [https\://www\.reddit.com/r/runescape/comments/1q7a2ed/upcoming\_treasure\_hunter\_changes\_january\_12th/](https://www.reddit.com/r/runescape/comments/1q7a2ed/upcoming_treasure_hunter_changes_january_12th/)  
> 73. Initial FAQ: Treasure Hunter, MTX Reductions & Integrity Roadmap, [https\://www\.reddit.com/r/runescape/comments/1ong9jn/initial\_faq\_treasure\_hunter\_mtx\_reductions/](https://www.reddit.com/r/runescape/comments/1ong9jn/initial_faq_treasure_hunter_mtx_reductions/)  
> 74. Im neppu \- Iron Age Member \| RSClanTrack, [https\://rsclantrack.com/players/155408/profile](https://rsclantrack.com/players/155408/profile)  
> 75. Chimpp \- Zyro Member \| RSClanTrack, [https\://rsclantrack.com/players/13792/profile](https://rsclantrack.com/players/13792/profile)  
> 76. Hegeliuz \- RS3 Player Profile \| RSClanTrack, [https\://rsclantrack.com/players/78465/profile](https://rsclantrack.com/players/78465/profile)  
> 77. OSRS Sailing Guide 1–99: Fastest Training & Boat Upgrades, [https\://blazingboost.com/osrs/osrs-sailing-guide](https://blazingboost.com/osrs/osrs-sailing-guide)  
> 78. Say Goodbye to Treasure Hunter : r/2007scape \- Reddit, [https\://www\.reddit.com/r/2007scape/comments/1ovdp9z/say\_goodbye\_to\_treasure\_hunter/](https://www.reddit.com/r/2007scape/comments/1ovdp9z/say_goodbye_to_treasure_hunter/)  
> 79. Upcoming combat update? : r/runescape \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1mp4od7/upcoming\_combat\_update/](https://www.reddit.com/r/runescape/comments/1mp4od7/upcoming_combat_update/)  
> 80. Group Ironman, coming October 28th\! : r/runescape \- Reddit, [https\://www\.reddit.com/r/runescape/comments/1fvb8n4/group\_ironman\_coming\_october\_28th/](https://www.reddit.com/r/runescape/comments/1fvb8n4/group_ironman_coming_october_28th/)  
> 81. OSRS Sailing Skill Guide: New Boats, Training, and Quests, [https\://www\.flashservice07.com/blogs/osrs-sailing-skill-update-guide](https://www.flashservice07.com/blogs/osrs-sailing-skill-update-guide)  
> 82. Theoatrix's 1-99 Sailing Guide (OSRS 2026), [https\://www\.theoatrix.net/post/osrs-1-99-sailing-guide](https://www.theoatrix.net/post/osrs-1-99-sailing-guide)  
> 83. OSRS 1-99 Sailing Guide \- Efficient Start, Trial Routes, & AFK Training, [https\://www\.osrsguide.com/osrs-sailing-guide/](https://www.osrsguide.com/osrs-sailing-guide/)  
> 84. Sailing Skill Calculator Old School RuneScape \- OldSchool.tools, [https\://oldschool.tools/calculators/skill/sailing](https://oldschool.tools/calculators/skill/sailing)  
> 85. How many collection log slots until ur out of early game? \- Reddit, [https\://www\.reddit.com/r/2007scape/comments/1xmblyb/how\_many\_collection\_log\_slots\_until\_ur\_out\_of/](https://www.reddit.com/r/2007scape/comments/1xmblyb/how_many_collection_log_slots_until_ur_out_of/)
> 86. Damage per second/Melee \- Old School RuneScape Wiki (raw source; community-maintained), [https://oldschool.runescape.wiki/w/Damage_per_second/Melee?action=raw](https://oldschool.runescape.wiki/w/Damage_per_second/Melee?action=raw)
> 87. Sailing is OUT TODAY! \- Old School RuneScape, [https://secure.runescape.com/m=news/sailing-is-out-today?oldschool=1](https://secure.runescape.com/m=news/sailing-is-out-today?oldschool=1)
> 88. Quest Month Kick Off, TFA Tweaks & More \- Old School RuneScape, [https://secure.runescape.com/m=news/quest-month-kick-off-tfa-tweaks--more?oldschool=1](https://secure.runescape.com/m=news/quest-month-kick-off-tfa-tweaks--more?oldschool=1)
> 89. Varlamore: The Final Dawn \- Jagex, [https://www.jagex.com/news/witness-the-epic-conclusion-to-old-school-runescape-s-fan-favourite-varlamore-content-with-varlamore-the-final-dawn-available-today](https://www.jagex.com/news/witness-the-epic-conclusion-to-old-school-runescape-s-fan-favourite-varlamore-content-with-varlamore-the-final-dawn-available-today)
