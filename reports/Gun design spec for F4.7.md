# Fifteen guns that work in every view

**F4.7 full design spec. Project Nublar, Minecraft 26.2, NeoForge and Fabric. 2026-12-25, corrected 2026-12-26.**

**Status: a starting point, not a final design (lead, 2026-12-25).** Sound, VFX, look and feel, HUD and UI, balancing, DPS, handling and the rest are not finalized, here or in the mockup (`docs/mockups/f4.7/guns`). When F4.7 starts, first finalize the design and mock things up in better detail with the lead. Do not build from this spec as it stands.

**Build one gun system with one data file per gun, and let the server decide every hit from the player's eyes, so that the same gun works in first person, in both F5 views, over the shoulder and from a car seat.** Automatics kill in about 0.45 to 0.8 s from no armour to full netherite, and in 1.2 s through Protection IV. The strongest damage enchantment on a gun shortens that to 0.35 to 0.65 s, and 0.85 to 1.0 s through Protection IV; it is capped at +20 % so that it creates no new one-hit kills from full health. A server preset for matches turns gun enchantments and wear off. Every modelled part does something: the minigun shield stops bullets on foot and on the mount, the M16A2 launcher fires three kinds of 40 mm grenade, and the canisters turn the Big Boar into a heavy dart rifle. The one exception is the SG 552's pulse emitter, which waits for an Indoraptor. Two things limit the work. The game has almost no frame time to spare at night, and the artist must export 15 models and make every clip. Nothing in this spec was run in the game: kill times are worked out from the 26.2 code, and proposed values need playtests.

This spec replaces `Gun attachments and rerun for F4.7.md`. The lead's answers of 2026-12-25 are built in (part 15). **How players obtain guns, ammo and parts is not in F4.7:** it goes to its own later package (part 10).

### How to read it

| Mark | Meaning |
| --- | --- |
| **PROPOSED** (table, column or line) | Our start value. No source backs it unless a source stands beside it |
| Plain link | A page, code file or data file that the researchers read |
| Link with **~** | Seen only in a search summary. Check it before you quote it |
| **[F]** | Wiki-API data from fandom.com. The lead cleared its use |
| **(calc)** | Worked out by us from the code or data named there |
| `path` or **D-number** | Our own repo or a decision in `docs/plan/engineering-backlog.md` |

1 block = 1 m. 1 tick = 0.05 s. A player has 20 health. "Prot IV" = Protection IV on all four pieces. "Aimed" = the player holds the aim key.

## Contents

1. [Summary, and what changed](#1-summary-and-what-changed)
2. [Core systems](#2-core-systems)
3. [First person and third person](#3-first-person-and-third-person)
4. [Attachments](#4-attachments)
5. [The 15 guns](#5-the-15-guns)
6. [Dinosaurs and the park](#6-dinosaurs-and-the-park)
7. [PvP and player-run play](#7-pvp-and-player-run-play)
8. [Vehicles](#8-vehicles)
9. [NPCs with guns](#9-npcs-with-guns)
10. [Items, and what the supply package must decide](#10-items-and-what-the-supply-package-must-decide)
11. [HUD](#11-hud)
12. [Effects, animation and sound](#12-effects-animation-and-sound)
13. [Compatibility](#13-compatibility)
14. [Performance and tests](#14-performance-and-tests)
15. [Decisions](#15-decisions)
16. [Plan changes for the session that owns the plan](#16-plan-changes-for-the-session-that-owns-the-plan)
17. [What we could not verify, and sources](#17-what-we-could-not-verify-and-sources)

---

## 1. Summary, and what changed

### The design in 15 lines

1. **Kinds:** sleep (DAN-Inject, Lindstradt), stun and capture (net gun, taser rifle, electric rod), flare gun, and nine lethal guns. A server can switch the lethal ones off.
2. **Shots:** bullets are instant server rays. Darts, taser rounds, nets, flares, rockets and 40 mm grenades are things that fly.
3. **Armour:** bullets ignore half of the armour and half of the Protection enchantments. Shotgun pellets ignore no armour, so netherite stops them best.
4. **Kill times:** 0.45 to 0.8 s for automatics up to netherite, 1.2 s with Prot IV. The strongest damage enchantment shortens that by 10 to 40 %. Five other presets change this.
5. **Dinosaurs:** rifles kill raptors in about 1 s. A T. rex takes three rifle magazines, or 4 Big Boar shots, or 2 rockets, or 3 darts.
6. **Views:** first person and vanilla F5 work from the start. An over-the-shoulder aim camera is built in and off until a player or server turns it on.
7. **Poses:** long guns use the vanilla crossbow hold, because animation mods already understand it.
8. **Parts:** a new gun is bare. 21 part items, shared between guns, each with a gain and a cost. Players fit them at the smithing table, or on a swap screen with one key.
9. **M134:** carried it is slow and loud. With the mounting rod it goes on its post or on a Jeep, and is steady. The shield works in both.
10. **Fences:** gunfire cuts an electric wire, which goes to its normal broken state. Claims are asked first.
11. **Sleep:** a meter by body mass that drains. One spare dart is always safe. The next one harms the animal.
12. **Reactions:** herds flee, face or charge by temperament. This needs the planned hearing package F2.21.
13. **Vehicles:** riders shoot from their seats, with more spread at speed.
14. **Wear and enchantments:** guns wear. At zero they fire badly, with jams and a wide spread, until repaired. They are never destroyed. Nine gun enchantments from the enchanting table and books, plus Unbreaking and Mending.
15. **Speed:** gun effects get at most 0.5 ms of a frame, and drop smoke first when a frame runs late.

### What changed since the last report

| Topic | Last report | Now | Why |
| --- | --- | --- | --- |
| **Taser rifle** | An instant ray with an arc | Fires a taser round that flies, sticks and shocks | Lead correction 2026-12-26 |
| **SG 552, flare gun, net gun** | No model file | Files read; the SG 552 takes 8 parts | The artist's files arrived 2026-12-26 |
| **M134 shield** | Only on the mount | Full effect carried and mounted | The lead rejected parts that do nothing |
| **M16A2 launcher** | Fired the shared flare | 40 mm: explosive, buckshot, stun | Same |
| **Big Boar canisters** | Looks only | Gas pressure for heavy darts | Same; [film finding][imfdb-tlw]~ |
| **Prot IV** | 2.3 s, "no number can fix it" | 1.2 s, or 0.7 s by preset | The rule may also ignore part of the enchantment, not only armour |
| **Projectile Protection** | Did not count | Counts, and is the best enchantment against bullets | Halving it removes the old 80 % problem |
| **Third person** | Hardly covered | Own part of the spec | Lead decision 2026-12-25 |
| **Attachments** | Free with the gun | Items, fitted at the smithing table or on a swap screen. A new gun has none | Lead decisions 2026-12-25 |
| **Wear and enchantments** | None | Both, damage enchantments too. A worn-out gun fires badly (2.12, 2.13) | Lead decisions 2026-12-25 |
| **Recipes, costs, trades, loot** | Ammo recipes | None in F4.7 | Lead decision 2026-12-25: own package |
| **Small guns against giants** | T. rex in 50 rifle hits | 85 hits | Film guards' rifles barely matter to a T. rex |
| **M16A2 and AT4 in the films** | "We claim none" | Search summaries suggest both; not confirmed | [M16A2][imfdb-tlw]~, [AT4][imfdb-jw]~ |

**Values that shipped game data contradicted**

| Value | We had | Shipped data | Now PROPOSED |
| --- | --- | --- | --- |
| Shell casing life | Under 1 s | [2.5 to 3.1 s in Quake III][q3-local], [1.0 to 1.5 s in TACZ][tacz-shell] | 1.5 s |
| Hit mark | 0.2 s | [0.3 s in TACZ][tacz-cross], [0.25 s in Superb Warfare][sbw-cross] | 0.25 s, kill 0.4 s |
| Camera kick | 0.3 to 0.8°, back in 0.1 to 0.2 s | [0.4 to 1.4° for automatics, 5.5° for a shotgun, back in 0.6 to 0.7 s][tacz-data] | Part 2.8 |
| Explosion shake | 0.08 to 0.15 s | [1.0 s in Half-Life 2, strongest at the start][sdk-shake] | 0.8 s |
| Tracers | Every 4th round | [Every 3rd in Counter-Strike 2 rifles, every round for heavy guns][cs2-vdata] | Every 3rd; every round for the Big Boar |
| Reload | One time | [Two times: ammo counts, gun is ready][tacz-data] | Two times per gun |
| Ammo holder | 20 % faster | [30 % faster in PUBG][pubg-loops] | 30 % |
| Aim time, heavy rifle | 0.6 s | [0.33 to 0.4 s][tacz-data] | 0.40 s |
| Sound pitch limits | Not known | [0.5 to 2.0 in 26.2][v-code] | Stay inside |

- Two pages of the same Apex wiki disagree on the R-301: 15 damage on [its own page][apex-r301], 13 in [the weapon table][apex-weapon]. Nothing here depends on it.
- The Iris bug "breaks TACZ scopes" is [closed][iris-2467], not open.

---

## 2. Core systems

Each part gives: **Found** (sourced), **PROPOSED** (rule and start values), and what a player sees.

### 2.1 Damage and armour

**Found**

- Vanilla armour is hard on small hits. Damage lowers armour before armour lowers damage, so ten hits of 4 lose far more than one hit of 40 (`CombatRules`, [26.2 code][v-code]).
- Vanilla can already weaken armour, but only through an enchantment on the weapon (`armor_effectiveness`, used by Breach). A damage type cannot do it, so we need our own small hook ([26.2 code][v-code]).
- Normal damage per trigger pull in PvP games, as a share of full health (calc, from [Apex][apex-weapon], [Fortnite][fn-striker], [The Finals][finals-m134]): automatic bullet 6 to 12 %, burst bullet 8 to 15 %, pump shotgun 40 to 60 %, heavy single shot 60 to 100 %, minigun bullet 4 to 10 %.
- Kill times: Battlefield 6 aims at [0.2 to 0.3 s][bf6-gunplay], Apex at [about 0.5 s without shields and 1.1 s with][apex-weapon], The Finals' minigun at [0.6 to 1.2 s][finals-m134].
- A pack maker calls Prot 4 netherite [a "massive issue"][pb-75] for a gun mod: guns do almost nothing to it.
- No gun mod that we read keeps vanilla netherite, enchantments and guns in one fair range. Most add their own vests on top ([JEG][jeg-ball], [Superb Warfare][sbw-plate]), which makes netherite players even harder to kill.

**PROPOSED rule: two shares per kind of hit**

| Hit | Armour ignored | Protection ignored | Shield |
| --- | --- | --- | --- |
| Bullets, taser rounds | 50 % | 50 % | Blocks from the front |
| Big Boar bullet | 75 % | 50 % | Blocks, and the shield drops for 5 s |
| Shotgun pellets, 40 mm buckshot | 0 % | 50 % | Blocks, and the shield drops for 5 s |
| AT4 and 40 mm explosion | 50 % on a direct hit, 0 % in the blast | 0 % (Blast Protection works fully) | Blocks from the front |
| Dart, net | No damage | - | Blocks |

- "Ignored 50 %" means: if armour would stop 60 % of the hit, it stops 30 %.
- Enchantments: cap at vanilla's 20 points first, then halve. So Prot IV stops 32 % and Projectile Protection IV 40 % of a bullet.
- Headshots ×1.5, not for pellets or explosions. TACZ uses [1.35 to 1.5 for rifles][tacz-data].
- Damage does not change with the difficulty setting (`scaling: never`, as our `vehicle_hit`).
- Every accepted hit still wears each worn piece by at least 1 point (vanilla). So a full SG 552 magazine costs 30 points of armour.

**Players: hits / seconds to kill** (calc: body hits in close range, 20 health, no healing, first shot at 0 s, 26.2 code; copper is vanilla copper armour)

| Weapon (damage) | None | Leather | Copper | Gold | Chain | Iron | Diamond | Netherite | Netherite, Prot IV | Netherite, Projectile Prot IV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **SG 552** (3.9) | 6/0.5 | 6/0.5 | 7/0.6 | 7/0.6 | 7/0.6 | 7/0.6 | 9/0.8 | 9/0.8 | 13/1.2 | 14/1.3 |
| **M16A2** (4.5) | 5/0.45 | 5/0.45 | 6/0.5 | 6/0.5 | 6/0.5 | 6/0.5 | 8/0.8 | 8/0.8 | 11/1.15 | 12/1.2 |
| **M134** (2 each tick, spun up) | 0.45 s | 0.55 s | 0.6 s | 0.6 s | 0.6 s | 0.65 s | 0.8 s | 0.8 s | 1.2 s | 1.35 s |
| **Paratus** (7) | 3/0.6 | 4/0.9 | 4/0.9 | 4/0.9 | 4/0.9 | 4/0.9 | 5/1.2 | 5/1.2 | 7/1.8 | 8/2.1 |
| **Marlin** (9) | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 4/1.8 | 4/1.8 | 6/3.0 | 6/3.0 |
| **Big Boar** (22) | 1 | 1 | 1 | 1 | 1 | 1 | 2/4 | 2/4 | 2/4 | 2/4 |
| **SPAS-12** pump (16, all pellets) | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 4/2.1 | 4/2.1 | 6/3.5 | 7/4.2 |
| **SPAS-12** semi (16) | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 4/1.5 | 4/1.5 | 6/2.5 | 7/3.0 |
| **UTS-15** (16) | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 4/2.4 | 4/2.4 | 6/4.0 | 7/4.8 |
| **40 mm explosive**, direct (14) | 2/3 | 2/3 | 2/3 | 2/3 | 2/3 | 2/3 | 3/6 | 3/6 | 7/18 | 3/6 |
| **40 mm buckshot** (12) | 2/3 | 2/3 | 2/3 | 3/6 | 3/6 | 3/6 | 6/15 | 6/15 | 9/24 | 10/27 |
| **AT4**, direct (60) | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | Lives with 2 health | 1 |
| *Netherite sword, Sharpness V* (11) | 2/0.6 | 2/0.6 | 3/1.3 | 3/1.3 | 3/1.3 | 3/1.3 | 6/3.1 | 7/3.8 | 18/10.6 | 7/3.8 |
| *Bow, Power V* (15) | 2/1 | 2/1 | 2/1 | 2/1 | 2/1 | 2/1 | 4/3 | 5/4 | 12/11 | 21/20 |
| *Mace, Density V, 8-block fall* (62) | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 1 | 2 | 1 |

- Diamond with Prot IV gives the same numbers as netherite with Prot IV, give or take one hit.
- This table is for guns without enchantments. Part 2.13 has it with the damage enchantment.
- All kill times assume a gun with more than 10 % of its durability. Below that it spreads more, and at zero it jams (2.12).
- **Headshots only:** SG 552 0.3 to 0.5 s up to netherite, 0.8 s at Prot IV. The Big Boar kills full netherite with one headshot; Prot IV survives it.
- **Without armour the M16A2 and the M134 are slightly under 0.5 s** (0.45 s). A higher value for bare players would push netherite past 0.8 s.

**Where 0.5 to 0.8 s cannot hold**

- With vanilla rules alone it cannot hold past iron: full netherite takes 2.2 s and Prot IV 6 s (first preset below).
- With the default it holds from no armour to netherite. Prot IV takes 1.2 s. That is on purpose: the best armour in the game should still buy half a second.
- The preset **Level** holds it for everybody. Then Prot IV is worth only about 0.2 s against guns.
- It holds only for body hits that all land. Real fights are slower.

**Server presets (PROPOSED).** Seconds to kill, for SG 552 / M16A2 / M134 (calc):

| Preset | Armour and Protection ignored | None | Iron | Netherite | Netherite, Prot IV |
| --- | --- | --- | --- | --- | --- |
| Vanilla armour | 0 %, 0 % | 0.5 / 0.45 / 0.45 | 1.0 / 1.05 / 1.1 | 2.2 / 2.1 / 2.3 | 6.1 / 6.05 / 6.4 |
| **Standard (default)** | **50 %, 50 %** | **0.5 / 0.45 / 0.45** | **0.6 / 0.5 / 0.65** | **0.8 / 0.8 / 0.8** | **1.2 / 1.15 / 1.2** |
| Level | 75 %, 75 % | 0.5 / 0.45 / 0.45 | 0.5 / 0.5 / 0.55 | 0.6 / 0.5 / 0.6 | 0.7 / 0.7 / 0.7 |
| **Match** | As Level, and gun enchantments and wear are off | as Level | as Level | as Level | as Level |
| Flat (minigames) | 100 %, 100 % | 0.5 / 0.45 / 0.45 | the same | the same | the same |
| Fast | Standard, damage ×1.6 | 0.3 / 0.15 / 0.3 | 0.4 / 0.35 / 0.4 | 0.5 / 0.45 / 0.5 | 0.7 / 0.7 / 0.7 |

- Fast also makes one shotgun shell kill a player without armour (25.6 damage).

**Dinosaurs: hits / seconds to kill a healthy adult** (calc: body hits, no reload time, genes at 1). Their "defense" is vanilla armour with no toughness (`GenomeEffects.java:203-226`).

| Weapon | Factor, small / giant | Velociraptor (35 health, 4 armour) | Dilophosaurus (40, 3) | Gallimimus (40, 2) | Triceratops (140, 14) | T. rex (155, 12) | Brachiosaurus (300, 10) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **SG 552** | ×1 / ×0.6 | 10/0.9 | 11/1.0 | 11/1.0 | 81/8.0 | 85/8.4 | 156/15.5 |
| **M16A2** | ×1 / ×0.6 | 9/0.85 | 10/1.05 | 9/0.85 | 70/8.1 | 73/8.4 | 135/15.6 |
| **M134** | ×1 / ×0.5 | 0.9 s | 1.0 s | 1.0 s | 9.6 s | 10.1 s | 18.5 s |
| **Paratus** | ×1 / ×1 | 6/1.5 | 6/1.5 | 6/1.5 | 26/7.5 | 27/7.8 | 50/14.7 |
| **Marlin** | ×1.5 / ×1.5 | 3/1.2 | 3/1.2 | 3/1.2 | 13/7.2 | 13/7.2 | 24/13.8 |
| **Big Boar** | ×2 / ×2 | 1 | 1 | 1 | 4/12 | 4/12 | 7/24 |
| **SPAS-12** pump | ×1 / ×0.7 | 3/1.4 | 3/1.4 | 3/1.4 | 19/12.6 | 19/12.6 | 33/22.4 |
| **SPAS-12** semi | ×1 / ×0.7 | 3/1.0 | 3/1.0 | 3/1.0 | 19/9.0 | 19/9.0 | 33/16.0 |
| **UTS-15** | ×1 / ×0.7 | 3/1.6 | 3/1.6 | 3/1.6 | 19/14.4 | 19/14.4 | 33/25.6 |
| **40 mm explosive** | ×1.5 / ×1.5 | 2/3 | 2/3 | 2/3 | 8/21 | 8/21 | 15/42 |
| **40 mm buckshot** | ×1 / ×0.7 | 4/9 | 4/9 | 4/9 | 28/81 | 27/78 | 47/138 |
| **AT4** | ×1.5 / ×1.5 | 1 | 1 | 1 | 2 | 2 | 4 |
| *Netherite sword, Sharpness V* | - | 4/1.9 | 4/1.9 | 4/1.9 | 20/11.9 | 20/11.9 | 34/20.6 |
| *Bow, Power V* | - | 3/2 | 3/2 | 3/2 | 13/12 | 13/12 | 23/22 |

- "Giant" = `weight_class` heavy or titanic in the species files. "Small" = light or medium. No new data is needed.
- One rifleman needs three magazines and two reloads for a T. rex, about 14 s. Three riflemen do it in one magazine each.
- Head hits ×1.5. Only the T. rex has a separate head box in code today, and nothing creates it yet (`TyrannosaurusRexEntity.java:116`, `Dinosaur.java:771`). Head, neck and tail for all species come with F2.6.
- Dinosaurs have too little health for minutes-long boss fights. A server can raise a per-species "gun damage taken" value instead of the armour.

**How it is built:** one damage type per row (list in 7.1). Bullets and pellets are in the vanilla tags `is_projectile` and `bypasses_cooldown`; automatics also in `no_knockback`. Two small shared mixins read our own tag for the shares: one on `CombatRules.getDamageAfterAbsorb`, one on the enchantment step in `LivingEntity.getDamageAfterMagicAbsorb`. For our damage types the first one also ignores vanilla's armour enchantments on the weapon, so a forced Breach does nothing (2.13).

- **In normal Minecraft:** guns win at range, the mace wins on top of you, and netherite still buys time.
- **In the park:** a guard's rifle stops a raptor. Against a T. rex it makes noise.

### 2.2 Hits that all count

- **Found:** after a hit, vanilla ignores equal hits for 10 ticks. Without the `bypasses_cooldown` tag, any gun lands at most 2 hits a second ([26.2 code][v-code]).
- **PROPOSED:** bullets carry the tag. All pellets of one shot that meet one target make one hit. All M134 rounds of one tick that meet one target make one hit. A victim's hurt sound plays at most every 5 ticks.
- **In normal Minecraft:** a zombie takes every round. **In the park:** two keepers who shoot the same raptor do not cancel each other.

### 2.3 How each shot travels

**Found**

- MrCrayfish's Gun Mod does not send bullets to players as entities, ["to drastically improve the performance"][cgm-ent].
- A plain long ray loads chunks on the server ([26.2 code][v-code]).
- Shipped data starts to lower damage at 15 to 35 blocks. The TACZ AK keeps [67 % beyond 60 blocks][tacz-data].

**PROPOSED**

| Travels as | Guns | Range (blocks) | Damage over range |
| --- | --- | --- | --- |
| Server ray | SPAS-12, UTS-15 | 24 | Full to 8, then down to 40 % |
| | SG 552, M134 | 64 | Full to half range, then down to 60 % at the end |
| | M16A2, Marlin | 96 | Same |
| | Paratus | 112 | Same |
| | Big Boar | 128 | No loss |
| Flying thing | See 2.4 | 12 to 100 | - |
| Touch | Electric rod | 3 | - |

- No bullet drop. The eye ray goes in 16-block steps, stops at the first solid block, and stops at an unloaded chunk.
- A second short ray runs from the eye to the muzzle point. A barrel that pokes through a wall cannot fire.
- Bullets pass vehicles, as arrows do today (`VehicleEntity.java:881`). The shooter's own vehicle and its riders are skipped.
- The Big Boar passes through the first small target and hits what is behind it for half.
- **In normal Minecraft:** the bullet lands where you point. **In the park:** you can shoot over a Jeep at the raptor behind it.

### 2.4 Things that fly

**Found**

- Vanilla arrow: 3 blocks a tick, gravity 0.05. Snowball: gravity 0.03 ([26.2 code][v-code]).
- Real 40 mm grenades leave at [76 m/s][wiki-m203], 3.8 blocks a tick. TACZ fires them at [60 m/s and rockets at 80][tacz-data].
- Grenades arm after [7 m in Helldivers 2][hd2-gl21], [10 m in Squad][squad-m320]~, [14 to 38 m in reality][wiki-m203]. The real AT4 arms after [10 m][at4-fm].

**PROPOSED**

| Thing | Speed (blocks/tick) | Gravity | Range | Arms after | On a hit |
| --- | --- | --- | --- | --- | --- |
| Dart, DAN-Inject | 2.0 short, 2.5 double, 3.0 long barrel | 0.03 | 20 / 40 / 60 | - | Dose |
| Dart, Lindstradt | 4.0 | 0.02 | 60 | - | Dose, works faster |
| Heavy dart, Big Boar | 4.0 at full gas | 0.02 | 80 | - | Double dose |
| **Taser round** | 2.7: 16 blocks in 0.3 s (calc) | 0.03: drops about half a block at 16 | 16 | - | Sticks and shocks for the stun time |
| Net | 1.5 | 0.05 | 12 | 2 blocks | Holds |
| Flare | 1.5 | 0.02 | 60 | - | Burns 10 s where it lands |
| 40 mm explosive | 3.0 | 0.05 | 80 | 8 blocks; before that it only thumps for 2 | Blast |
| 40 mm stun | 3.0 | 0.05 | 80 | 4 blocks | Stun in 3 blocks |
| AT4 rocket | 2.5 | 0.01 | 100 | 10 blocks | Blast |

- All extend vanilla's throwable or fireball class, because [ServerCore never pauses those][servercore].
- **Taser round:** the cartridge with its two needles flies as one piece, with no wire. In an animal or player it stays stuck for as long as the stun lasts, then falls off. A miss sticks in the block, sparks for 3 s and is gone. After 16 blocks the charge is spent: the round drops and only sparks. It cannot be picked up.
- Its speed is near an older real taser dart, about 55 metres a second. We have that figure only second-hand.
- At most 4 per player and 64 per world, taser rounds included. The oldest goes first. A round or dart stuck in a body does not count: it is drawn with the animal and is no longer an entity.
- **In normal Minecraft:** darts arc like arrows, only flatter. **In the park:** you see the dart or taser round fly, and it stays in the animal.

### 2.5 Fair hits with lag

- **Found:** 100 ms of delay cut rifle accuracy by [15 % in a 42-player study][wpi-lag]. TACZ rewinds players by the shooter's ping, [but not mobs][tacz-hitbox]. A client sees other entities about 3 ticks late ([26.2 code][v-code]).
- **PROPOSED:** the server keeps the last 8 positions of players and dinosaurs near an armed player. It checks each ray against where they stood one ping plus 3 ticks ago, never more than 6 ticks (0.3 s). Walls count as they are now. Flying things are not rewound.
- The client sends "trigger down", "trigger up" and where it looks. It never says "I hit".
- A vehicle rider's shot carries its place inside the vehicle, because a Jeep at full speed moves 1.4 blocks each tick (calc).
- **In normal Minecraft:** a running player is hit where you saw him. **In the park:** so is a running Gallimimus.

### 2.6 Blocks, fences and claims

**Found**

- Most gun mods break only glass with bullets ([TACZ][tacz-ammo], [Musket Mod][musket]). WeaponMechanics ships examples that [give blocks back after 15 s][wm-semtex].
- Our electric wire already has a saved broken state, and animals that walk round a fence notice the gap (`Connection.java:168`, `PathReplan.java:98-153`).
- Our fence blocks have no blast resistance, so a vanilla explosion deletes them (`BlockInit.java:86-95`).
- Claim mods listen to the loader's block-break event. The mod already fires it for cars that crush leaves (`VehicleFoliage.java:84-108`). A 26.2 gun mod that [breaks blocks without asking][jeg-repo] goes straight through claims.

**PROPOSED**

| Block | Damage to break | SG 552 rounds (calc) | Big Boar |
| --- | --- | --- | --- |
| Glass, leaves, pots, flowers | Any hit | 1 | 1 |
| Wood, wooden fences and doors, wool, sand, dirt | 30 | 8 | 2 |
| **Electric fence wire** | 40 | 11 | 2 |
| Stone, brick, iron bars | 200 | 52 | 10 |
| Obsidian, bedrock, machines, chests, vehicles, cages | Never | - | - |

- Each break asks, in this order: server switch, spawn protection, adventure mode, claim mods. Refused means no crack either.
- Mining must be stopped at the attack key, not by an item flag "cannot break blocks": on NeoForge that flag would make every claim question answer no (`NeoForgePlatformHelper.java:180`).
- A cut wire keeps its block. A spool repairs it. Posts never break.
- Cracks show and heal 20 s after the last hit, which is also how long vanilla keeps a crack on the screen.
- No drops. At most 8 blocks a tick for the whole server.
- Server switch: all blocks (default), fragile only, off. A second switch covers fences alone.
- **In normal Minecraft:** glass and planks give way fast. Stone holds for almost two magazines.
- **In the park:** stray fire cuts a wire, and animals come out through that gap.

### 2.7 Explosions

- **Found:** The Finals' rocket does full damage to 1.5 m and [fades to nothing at 5.5 m][finals-rpg]. Helldivers 2's single-use launcher has [a back blast of 1 to 6 m][hd2-eat]. Vanilla explosions test thousands of rays against a large animal and measure from its feet (calc from [26.2 code][v-code]).
- **PROPOSED:** our own blast code, with one hit per target and at most 8 sight tests per target. Every broken block goes through the same questions as in 2.6.

| | Direct hit | Blast | Blocks | Also |
| --- | --- | --- | --- | --- |
| AT4 | 60 | 16 at the centre, 0 at 5 blocks | Up to stone within 2 blocks, wires within 3 | Back blast: 6 damage in a cone 3 blocks behind the shooter |
| 40 mm explosive | 14 | 12 at the centre, 0 at 4 blocks | Up to wood within 1.5 blocks, wires within 2 | - |
| 40 mm stun | 0 | Stun within 3 blocks | None | Same stun as the taser rifle |

- The shooter takes the blast too.
- **In normal Minecraft:** a rocket opens a stone wall, not a base. **In the park:** it knocks out a fence section but leaves the posts.

### 2.8 Recoil, spread, sway and handling

**Found** (all in degrees, from shipped data)

| Value | Range | Source |
| --- | --- | --- |
| Kick per shot | Automatics 0.4 to 1.4, shotguns and heavy rifles 3.5 to 5.5, rocket 2.5 | [TACZ][tacz-data] |
| Time to settle | 0.6 to 0.9 s; half back after about 0.2 s | [TACZ][tacz-data], [Source][sdk-move] |
| Spread, standing | 0.3 to 0.5 for aimed-style rifles, 3 to 6.5 from the hip | [CS2][cs2-vdata], [Apex][apex-r301]~, [Half-Life][hl1] |
| Moving | ×1.1 in TACZ up to ×27 in CS2 | [TACZ][tacz-data], [CS2][cs2-vdata] |
| Aim time | 0.16 to 0.2 s short guns, 0.2 to 0.27 rifles, 0.3 to 0.4 heavy | [TACZ][tacz-data], [Titanfall 2][tf2-scripts] |
| Draw time | 0.25 to 0.7 s, heavy guns 0.9 to 1.4 | Same |
| Recoil shrinks with zoom | Divide by the square root of the zoom, at most 1.5 | [TACZ][tacz-camera] |

**PROPOSED.** Spread is the angle from the centre line. "Walk" is the speed while aimed.

| Gun | Kick up / side (°) | Settles (s) | Hip spread | Aimed, still / moving | Aim (s) | Draw (s) | Walk |
| --- | --- | --- | --- | --- | --- | --- | --- |
| DAN-Inject | 0.8 / 0.2 | 0.5 | 2.5 | 0.2 / 0.8 | 0.28 | 0.45 | 70 % |
| Lindstradt | 1.0 / 0.2 | 0.5 | 2.5 | 0.1 / 0.7 | 0.28 | 0.5 | 70 % |
| CODA net gun | 2.0 / 0.4 | 0.6 | 2.0 | 1.0 / 1.5 | 0.25 | 0.5 | 70 % |
| Taser rifle | 0.5 / 0.2 | 0.4 | 1.5 | 0.3 / 0.8 | 0.22 | 0.45 | 70 % |
| Electric rod | - | - | - | - | - | 0.3 | - |
| Flare gun | 2.5 / 0.5 | 0.6 | 2.0 | 1.0 / 1.0 | 0.18 | 0.3 | 80 % |
| SPAS-12 pump / semi | 4.5 / 1.2, 3.5 / 1.2 | 0.65 | Pellets 3.5 / 5.0 | Pellets ×0.8 | 0.20 | 0.4 | 60 % |
| UTS-15 | 4.0 / 1.0 | 0.65 | Pellets 4.0 | Pellets ×0.8 | 0.22 | 0.5 | 60 % |
| M16A2 | 0.6 / 0.25 a round | 0.6 | 3.5 | 0.15 / 0.8 | 0.25 | 0.55 | 50 % |
| SG 552 | 0.9 / 0.3 | 0.6 | 3.0 | 0.3 / 0.9 | 0.22 | 0.5 | 60 % |
| Marlin | 3.5 / 0.6 | 0.7 | 3.0 | 0.2 / 0.7 | 0.22 | 0.5 | 60 % |
| Big Boar | 5.5 / 1.0 | 0.9 | 6.0 | 0 / 1.5 | 0.40 | 1.0 | 30 % |
| Paratus | 2.0 / 0.3 | 0.65 | 4.5 | 0.05 / 1.2 | 0.32 | 0.65 | 50 % |
| M134 carried / mounted | 0.3 / 0.25, half on the mount | 0.6 | 4.0 to 2.5 in 1 s / 1.5 | - | Spin-up 0.75 / 0.5 | 1.4 | 50 % |
| AT4 | 2.5 / 0.4 | 1.0 | 3.0 | 0.3 / 1.5 | 0.45 | 1.4 | 30 % |

- Hip spread: moving ×1.3, crouched ×0.75, in the air ×2.
- Recoil follows one drawn shape per gun, with 15 % chance around it, so players can learn it. Siege and Battlefield 6 [cut random recoil][siege-recoil] for the same reason.
- Sway only with a scope of ×3 or more: 0.4° at ×4, half when crouched. Sneaking and standing still for 1 s removes it. No breath key.
- **Bare guns without a sight** (DAN-Inject, taser rifle, SPAS-12, UTS-15, Marlin, Big Boar): the aim key lifts the gun, zooms ×1.1 and gives the aimed spread. The crosshair stays, because there is nothing to look through.
- Sprinting: 0.2 s before the gun can fire.
- Gun hits tilt the victim's screen at 30 % of vanilla's damage tilt. TACZ uses [10 %][tacz-render].
- Only shotguns, the Big Boar and explosions push players and small dinosaurs.
- **In normal Minecraft:** stop, then shoot. **In the park:** a keeper steadies a dart by sneaking.

### 2.9 Reload

**Found**

- Data files keep two times: when the ammo counts and when the gun is ready. The gap is [0.25 to 1.3 s][tacz-data].
- Tube guns have a start, a loop for each round and an end.
- Gears of War, first game: normal 3.0 s, good press 2.25 s, perfect 1.8 s, miss 4.1 s [[F]][gears-reload]. No source gives the size of the press zone.

**PROPOSED** (seconds; "counts" = from then on the ammo is in the gun)

| Gun | Magazine left: counts / ready | Empty: counts / ready | Close real-data match |
| --- | --- | --- | --- |
| SG 552 | 1.5 / 2.1 | 2.1 / 2.6 | AK 1.55 / 2.0, 2.25 / 2.6 |
| M16A2 | 1.35 / 1.9 | 2.2 / 2.65 | M16A4 1.33 / 1.85, 2.17 / 2.65 |
| Paratus | 1.75 / 2.4 | 2.25 / 2.9 | SVD 1.75, clip 2.9 |
| M134 | 4.7 / 6.0 | The same | M249 4.7 / 5.9 |
| DAN-Inject, one dart | - | 2.9 / 4.0 | Half-Life crossbow 4.5 |
| DAN-Inject, double | One 2.9 / 4.0 | Two 3.9 / 5.0 | - |
| Lindstradt | - | 2.1 / 3.0 | Springfield 2.1 / 2.95 |
| Big Boar | - | 2.9 / 4.0 | Hunt's Sparks 4.0 |
| Net gun | - | 2.8 / 4.0 | - |
| Taser rifle | 1.8 / 2.6 | The same | Superb Warfare taser 2.58 |
| Flare gun | - | 1.8 / 2.5 | - |
| 40 mm launcher | - | 1.8 / 3.0 | M320 1.78 / 3.04 |

| Tube guns | Start | Each round (counts at) | End |
| --- | --- | --- | --- |
| SPAS-12 | 0.7 | 0.65 (0.45) | 0.6 |
| UTS-15 | 0.6 | 0.65 (0.45) | 0.6 |
| Marlin | 0.6 | 0.70 (0.30) | 0.55 |

- The server runs the timer. Changing slot, dropping the gun or dying before "counts" cancels it. Nothing is lost or copied. After "counts", only the rest of the wait is lost.
- The timer remembers which gun it belongs to. WeaponMechanics had an [overfill bug from swapping two equal guns][wm-351] during a reload.
- A shot stops a tube reload after the current round. Rounds left in a magazine are kept. A gun jams only at zero durability (2.12).
- **Timed press** (server switch, off by default): one more press of the reload key while a bar runs. In the zone: 25 % faster. Miss: 20 % slower. No press: normal. The zone starts at 55 % of the bar and is 0.25 s wide. No damage bonus.
- **In normal Minecraft:** you take cover to reload. **In the park:** one dart, then 4 s while the animal decides about you.

### 2.10 Ammo: eight items

| Item | Guns | One item is | Stack (PROPOSED) | Sprite |
| --- | --- | --- | --- | --- |
| **Dart** | DAN-Inject, Lindstradt, Big Boar with canisters (2 a shot) | 1 dart | 16 | Exists |
| **Taser cartridge** | Taser rifle | 1 shot | 16 | Exists |
| **Shotgun shell** | SPAS-12, UTS-15 | 1 shell | 64 | Exists |
| **Rifle round** | SG 552, M16A2, Paratus, M134 | 1 round | 99 | Missing |
| **Heavy round** | Marlin, Big Boar | 1 round | 64 | Missing |
| **Flare** | Flare gun | 1 flare | 16 | Missing |
| **Net** | Net gun | 1 net | 16 | Missing |
| **40 mm grenade** (new) | M16A2 launcher | 1 grenade with one load: explosive, buckshot or stun | 16 | Missing |

- One 40 mm item holds its load as data, as a vanilla firework does. So three grenades need one item id.
- The AT4 is its own ammo. The electric rod uses none.
- A full M134 box is 500 rounds: 6 stacks, 12.5 s of fire (calc).
- Loaded rounds sit on the gun, in a component marked so that a shot does not replay the "raise item" motion. Only the server changes them.
- How players obtain ammo is not in F4.7 (part 10).
- **In normal Minecraft:** a stack of rounds replaces your arrows. **In the park:** one dart item serves every sleep gun.

### 2.11 Fire rates at 20 ticks

- **Found:** good engines keep the leftover time and never round each gap up to a tick ([Source][sdk-weapon], [Quake III][q3-pmove]). Halo rounds, and its pistol [loses rate][halo-pistol]~. Shots that follow ping or frame rate are one of the most-reported gun-mod bugs ([TACZ 203][tacz-203]).
- Vanilla repeats a held use key only 5 times a second, so automatic fire needs its own message.
- **PROPOSED:** the server adds up time while the trigger is down and fires every shot that is due, up to 2 in one tick.

| Gun | Real rate | In game | Gap |
| --- | --- | --- | --- |
| SG 552 | [About 700][ws-552] | 600 a minute | 2 ticks |
| M16A2 | [700 to 900][wiki-m16] | 3 rounds at 800 a minute, a new burst each 0.35 s | 1.5 ticks, kept as leftover |
| M134 | [2,000 to 6,000][wiki-m134] | 2,400 | 2 rounds a tick |
| Paratus | Semi-automatic | 200 | 6 ticks |
| SPAS-12 pump / semi | [200 to 350 semi][wiki-spas] | 86 / 120 | 14 / 10 ticks |
| UTS-15 | Pump | 75 | 16 ticks |
| Marlin | Lever | 100 | 12 ticks |
| Taser rifle / electric rod | Film prop | 60 / 30 | 20 / 40 ticks |

- **In normal Minecraft:** the rate stays the same at 20 fps or 300 fps, and at 20 or 200 ping. **In the park:** the same.

### 2.12 Wear and repair

**Found** (all [26.2 code][v-code])

- Vanilla already has "worn out, but not destroyed". A trident with 1 point left cannot be thrown, and `ItemStack.hurtWithoutBreaking` stops at that last point (`TridentItem`, `nextDamageWillBreak`).
- Item files can show it: vanilla has the model condition `broken`.
- The `damage` component does not replay the "raise item" motion, so wear is safe on an automatic.
- Repair is data: a `repairable` component names the item. Each one gives back a quarter on the anvil, for 1 level each plus the usual surcharge.
- Unbreaking and Mending apply to every item in the tag `enchantable/durability`. Unbreaking III skips 3 of 4 points. Mending gives 2 points for each experience point.
- For scale: bow 384 points, crossbow 465, trident 250, diamond sword 1,561.
- **A trap:** two damaged items of the same kind can be merged on the anvil, on the grindstone and in the crafting grid. The second gun would vanish with its parts and rounds. In the crafting grid both would.
- In other gun mods: TACZ guns [do not wear][tacz-tree], but players [asked for jams][tacz-741] and an add-on, [TACZ Durability][tacz-dur], has 161,000 downloads. Scorched Guns 2 wears guns by default and plays [jam sounds past two thirds of the wear][scguns-gun].

**Found: jams**

| Where | What happens |
| --- | --- |
| **Jurassic Park, 1993** | Grant's SPAS-12 jams in front of a raptor. He throws it down [(IMFDB)][imfdb-jp]~ |
| **Tarkov** | No mechanical fault above 93 % durability. Misfire, failure to eject or feed, jammed bolt. Hard jams only at about 5 % and below [[F]][tarkov-jam] |
| **Red Dead Redemption 2** | Dirt lowers the gun's values until it is cleaned. Red bars [warn the player][rdr2-dirt]~ |
| **Metro Exodus** | Dirty guns [jam][metro-dirt]~ |
| **STALKER 2** | Low durability brings [jams and worse values][st2-wear]~. Mods that [take this out][st2-mods]~ came quickly |

- Far Cry 2 is known for its jams, but our notes hold no source on them. So nothing here rests on it.
- What we take from this: jams belong near the end of a gun's life, the player must see them coming, and a server must be able to switch them off.

**PROPOSED: wear**

| Gun | Durability | One point goes for each | Shots until zero | With Unbreaking III (average) |
| --- | --- | --- | --- | --- |
| DAN-Inject, Lindstradt | 250 | Shot | 250 | 1,000 |
| Net gun, flare gun | 120 | Shot | 120 | 480 |
| Taser rifle | 300 | Shot | 300 | 1,200 |
| Electric rod | 400 | Jab that hits | 400 | 1,600 |
| SPAS-12, UTS-15 | 500 | Shell | 500 | 2,000 |
| Marlin | 500 | Shot | 500 | 2,000 |
| Big Boar | 200 | Bullet or heavy dart | 200 | 800 |
| Paratus | 800 | Shot | 800 (40 magazines) | 3,200 |
| M16A2 | 1,000 | 3 rounds; 5 points for a 40 mm grenade | 3,000 (100 magazines) | 12,000 |
| SG 552 | 600 | 5 rounds | 3,000 (100 magazines) | 12,000 |
| M134 | 1,000 | 10 rounds | 10,000 (20 boxes) | 40,000 |
| AT4 | None | Used up by its one shot | 1 | - |

- "Each 5 rounds" is counted from the rounds left in the magazine, so it needs no new stored value.
- Why not one point a round everywhere: then Mending and the anvil would be worth 10 times less on an automatic than on a Marlin.
- Parts do not wear. NPC shooters and creative players cause no wear.

**A gun at zero fires badly** (lead decision 2026-12-25; every value PROPOSED)

- "Zero" is the last point of durability. It stays, so the gun never breaks. Parts, rounds and enchantments are safe, and no more points are lost.
- **No damage or dose is lost.** You lose time and aim. That is easier to read in a fight than weaker bullets.

| At zero | Value |
| --- | --- |
| **Spread** | ×2, hip and aimed, and at least 1° when aimed, so the Big Boar is hit too. It multiplies with the driver's ×2, up to 12° in all |
| **Recoil** | +25 % |
| **Reload** | +25 % |
| **Jam** | The shot does not leave. The round stays in the gun. Then you must clear it |
| **Clearing** | Tap the reload key once. The bar under the crosshair fills. A second tap reloads as usual. The timed press (2.9) does not apply |

| Gun | One jam in about | Clearing (s) | Other effects at zero |
| --- | --- | --- | --- |
| SG 552 | 15 rounds: 2 a magazine | 1.0 | - |
| M16A2 | 5 bursts: 2 a magazine | 1.0 | The 40 mm launcher never jams |
| Paratus | 10 shots: 2 a magazine | 1.0 | - |
| SPAS-12, UTS-15, Marlin | 6 shots: 1 a tube | 1.2 | - |
| Big Boar | 6 shots | 1.5 | Heavy darts too |
| **M134** | 100 rounds, or 2.5 s of fire: 5 a box | 2.5, then the spin-up again | The barrels grind to a stop, so the carried shield drops too. The same on the mount |
| DAN-Inject, Lindstradt | 6 darts | 1.5 | Weak air: 25 % less range. The dose stays full |
| Net gun | 6 nets | 1.5 | The net opens badly and holds half as long |
| Flare gun | 6 flares | 1.5 | Burns 5 s, not 10 |
| Taser rifle | 6 shots | 1.0 | Stuns half as long |
| Electric rod | 6 jabs | None: jab again | A fizzle uses no shock. Stuns half as long |
| **AT4** | Never | - | It has no durability. It is used up by its one shot |

- **How the jam is drawn:** at zero the server draws how many shots are left until the next jam, from 2 to twice the average less 2. It sends the number with the gun. So your own game knows in time, ping does not matter, and the shot after a cleared jam always fires.
- No jam uses ammo, hurts the shooter or blocks a reload for good.

**What you see and hear**

| | Worn, under 10 % | At zero | Jammed |
| --- | --- | --- | --- |
| **HUD** | Wrench in the gun panel | Wrench, red and crossed. The crosshair shows the wider spread | "Jammed", with your own reload key, under the crosshair. The ammo count is crossed out |
| **On the gun** | Vanilla's durability bar on the item | The same, empty | The gun jerks, tips 10° to the side and stays so. The digits flicker. Code moves it, no clip is needed |
| **Sound** | Rough metal at each reload | The same | One hard clunk (air guns: a hiss that dies). A clack when it is clear |
| **Others** | Nothing | A gun that sprays | They hear the clunk within 16 blocks, and see the gun jerk |

- When the artist's bolt, pump and lever clips exist, clearing can play those. It needs no clip of its own.

**When does wear start to matter? Options**

| Option | What happens | For and against |
| --- | --- | --- |
| A. Only at zero | Perfect until the last point, then bad | Simple, but it hits the player in the middle of a fight |
| **B. A worn band (default)** | Under 10 %: spread ×1.25, wrench and rough sound. No jams until zero | A clear warning at a small price. Near Tarkov's hard jams at 5 % |
| C. Slowly worse from the start | As Red Dead Redemption 2 | Every gun always feels a bit off, and no fight is even |
| D. Rare jams from 90 % down | As Tarkov | Random deaths, long before the gun looks worn |

**Rules around it**

- **Match play:** `gun_wear` off, or the Match preset. Then guns lose no points, and a worn gun shoots like a new one: no jams, normal spread, no wrench. An open jam is cleared. The stored wear stays for later.
- **A softer survival server:** `gun_jams` off. Then a gun at zero only has the wider spread, more recoil and the slower reload.
- NPC guns and guns in creative hands do not wear and never jam.
- **Repair:** anvil with iron ingots, for every gun: one ingot is a quarter, and one is enough to end the bad state. The item is a data value. Mending works, in the main or off hand.
- **Merging two guns is refused** on the anvil, the grindstone and in the crafting grid. This needs a small check in three vanilla classes. Books on the anvil and the grindstone with one gun work as usual, and keep parts and rounds.
- Server switches: `gun_wear` and `gun_jams`, both on by default (7.2).
- **In normal Minecraft:** a rifle lasts about 100 magazines, then costs up to 4 ingots. Go on without repair, and it still fires, but you will not win a fair fight. **In the park:** a dart gun does 250 darts, so it never fails in its first breakout. A neglected one may clunk while the raptor looks at you.

### 2.13 Enchantments

**Found** ([26.2 code][v-code], read)

- An enchantment is one data file: which items, levels, cost, weight, what it excludes, and effects.
- The effect `minecraft:damage` can multiply, and can test the damage type and the victim. Our hit code must call `EnchantmentHelper.modifyDamage` once for each hit, as the arrow does.
- `crossbow_charge_time` shows how to let an enchantment change a time. Effect types are a registry, so ours can be added.
- `armor_effectiveness` (Breach) is different: vanilla reads it by itself on every hit, from the weapon in the shooter's hand.
- Enchantments are sent to clients in full, so reload, recoil and magazine size match on both sides.
- An item needs three things for the enchanting table: an `enchantable` value, a place in the enchantment's item list, and the enchantment in the tag `in_enchanting_table`.
- **Side effect:** a blank book on the enchanting table can receive any enchantment in that tag. So our nine also appear on books there, and vanilla ones get a little rarer.

**Where they come from** (lead decision 2026-12-25)

| Place | How it works |
| --- | --- |
| **Enchanting table, on a gun** | Like a bow: gun, lapis, levels. Bare or fitted, loaded or empty |
| **Enchanting table, on a book** | A blank book can receive any of the nine |
| **Anvil** | A book goes on a gun. Two books or a book and a gun of the same level make the next level, up to the maximum |
| **Loot, fishing, villagers** | Not in F4.7. The supply package decides (part 10) |

- **PROPOSED:** enchanting value 14, as iron. Level costs as Power, so III is within reach of a full table. Weight 5 (Power has 10); Deep Magazine and Soft Shot 2, as Punch.
- Unbreaking also comes from the table. Mending does not, as in vanilla: only from books that players find or trade.

**PROPOSED: nine gun enchantments**

| Enchantment | Levels | Effect per level | Guns | Built with |
| --- | --- | --- | --- | --- |
| **Stopping Power** | I to III | Damage +7 / +13 / +20 %, against everything | SG 552, M16A2, M134, Paratus, Marlin, SPAS-12, UTS-15 | Data: `minecraft:damage`, multiply |
| **Big Game** | I to III | Damage +15 / +30 / +45 %, dinosaurs only | The same, and the Big Boar's bullet | Data: the same, with a test for our dinosaur tag |
| **Fast Hands** | I to III | Reload −10 / −18 / −25 % | All that reload | Our effect type |
| **Steady** | I to III | Recoil −10 / −20 / −30 % | All lethal except AT4 | Our effect type |
| **Deep Magazine** | I, II | +10 / +20 % rounds, at least 1 a level | SG 552, M16A2, Paratus, M134, SPAS-12, UTS-15, Marlin, taser | Our effect type |
| **Soft Shot** | I, II | Heard 15 / 30 % less far | All lethal except M134 and AT4; flare gun | Our effect type |
| **Deep Sleep** | I to III | Dose +15 / +30 / +40 % | DAN-Inject, Lindstradt | Our effect type |
| **Long Hold** | I to III | Stun or net time on animals +15 / +30 / +45 % | Taser rifle, electric rod, net gun | Our effect type |
| **Sure Shot** | I to III | Dart, taser round, net or flare flies +10 / +20 / +30 % faster and as much farther | DAN-Inject, Lindstradt, taser rifle, net gun, flare gun | Our effect type |

- **Vanilla ones that fit:** Unbreaking, Mending, Curse of Vanishing. Only the item tag is needed.
- Stopping Power and Big Game exclude each other, like Sharpness and Smite.
- Magazine sizes with Deep Magazine I / II: 30 → 33 / 36, 40 → 44 / 48, 20 → 22 / 24, 500 → 550 / 600, 8 → 9 / 10, 7 → 8 / 9, 6 → 7 / 8, 4 → 5 / 6. The M16A2 keeps full bursts.
- **With parts:** gains multiply. Floors: reload never under 50 %, recoil never under 30 % of the plain gun, hearing never under 24 blocks for a lethal gun.
- 40 mm grenades, the AT4 and heavy darts get nothing. They hit hard enough.
- Deep Sleep changes how many darts are safe (6.1).
- The glint is off on guns by default (`enchantment_glint_override`), so sights stay clear and nothing is drawn twice. Client setting.

**Vanilla enchantments that must not apply**

| Enchantment | Why |
| --- | --- |
| Sharpness, Smite, Bane of Arthropods | Melee only. They add a fixed amount per hit, which is huge on small, fast hits |
| **Power** | Tests for a flying arrow, so it does nothing on a ray. Allowed by force, it adds 3 at level V: SG 552 kills in 0.2 s, M134 in 0.15 s (calc). So we do not map it to guns |
| Breach | Takes 15 points of armour a level, on top of our half. Vanilla would read it without asking us |
| Infinity, Multishot, Piercing, Quick Charge | Tied to arrows and crossbow loading |
| Punch, Flame, Fire Aspect, Knockback, Looting, Density, Wind Burst | Arrows, melee or mace |

- Our guns are simply not in those item lists. If a command forces one on anyway, our code calls only our own effects and Breach is ignored (2.1).

**Players: hits / seconds to kill with Stopping Power** (calc, same rules as 2.1; the plain gun is in the table there)

| Weapon | Level | None | Leather | Copper | Gold | Chain | Iron | Diamond | Netherite | Netherite, Prot IV | Netherite, Projectile Prot IV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **SG 552** | I | 5/0.4 | 6/0.5 | 6/0.5 | 6/0.5 | 6/0.5 | 7/0.6 | 8/0.7 | 8/0.7 | 12/1.1 | 13/1.2 |
|  | II | 5/0.4 | 6/0.5 | 6/0.5 | 6/0.5 | 6/0.5 | 7/0.6 | 8/0.7 | 8/0.7 | 11/1 | 13/1.2 |
|  | III | 5/0.4 | 5/0.4 | 6/0.5 | 6/0.5 | 6/0.5 | 6/0.5 | 7/0.6 | 7/0.6 | 11/1 | 12/1.1 |
| **M16A2** | I | 5/0.45 | 5/0.45 | 5/0.45 | 6/0.5 | 6/0.5 | 6/0.5 | 7/0.7 | 7/0.7 | 10/1.05 | 12/1.2 |
|  | II | 4/0.35 | 5/0.45 | 5/0.45 | 5/0.45 | 5/0.45 | 6/0.5 | 7/0.7 | 7/0.7 | 10/1.05 | 11/1.15 |
|  | III | 4/0.35 | 5/0.45 | 5/0.45 | 5/0.45 | 5/0.45 | 5/0.45 | 6/0.5 | 6/0.5 | 9/0.85 | 10/1.05 |
| **M134** | I | 0.45 s | 0.5 s | 0.55 s | 0.55 s | 0.55 s | 0.6 s | 0.75 s | 0.75 s | 1.1 s | 1.25 s |
|  | II | 0.4 s | 0.5 s | 0.5 s | 0.55 s | 0.55 s | 0.6 s | 0.7 s | 0.7 s | 1.05 s | 1.2 s |
|  | III | 0.4 s | 0.45 s | 0.5 s | 0.5 s | 0.5 s | 0.55 s | 0.65 s | 0.65 s | 1 s | 1.1 s |
| **Paratus** | I | 3/0.6 | 3/0.6 | 4/0.9 | 4/0.9 | 4/0.9 | 4/0.9 | 5/1.2 | 5/1.2 | 7/1.8 | 8/2.1 |
|  | II | 3/0.6 | 3/0.6 | 3/0.6 | 3/0.6 | 4/0.9 | 4/0.9 | 4/0.9 | 5/1.2 | 6/1.5 | 7/1.8 |
|  | III | 3/0.6 | 3/0.6 | 3/0.6 | 3/0.6 | 3/0.6 | 4/0.9 | 4/0.9 | 4/0.9 | 6/1.5 | 7/1.8 |
| **Marlin** | I | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 4/1.8 | 4/1.8 | 5/2.4 | 6/3 |
|  | II | 2/0.6 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 4/1.8 | 4/1.8 | 5/2.4 | 6/3 |
|  | III | 2/0.6 | 2/0.6 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 3/1.2 | 5/2.4 | 5/2.4 |
| **SPAS-12 pump** | I | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 4/2.1 | 4/2.1 | 6/3.5 | 6/3.5 |
|  | II | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 3/1.4 | 4/2.1 | 5/2.8 | 6/3.5 |
|  | III | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 2/0.7 | 3/1.4 | 3/1.4 | 5/2.8 | 5/2.8 |
| **SPAS-12 semi** | I | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 4/1.5 | 4/1.5 | 6/2.5 | 6/2.5 |
|  | II | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 3/1 | 4/1.5 | 5/2 | 6/2.5 |
|  | III | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 2/0.5 | 3/1 | 3/1 | 5/2 | 5/2 |
| **UTS-15** | I | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 4/2.4 | 4/2.4 | 6/4 | 6/4 |
|  | II | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 3/1.6 | 4/2.4 | 5/3.2 | 6/4 |
|  | III | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 2/0.8 | 3/1.6 | 3/1.6 | 5/3.2 | 5/3.2 |
| **Big Boar** | - | Not allowed: at level I it would kill full diamond in one hit, at level II full netherite | | | | | | | | | |

**What this does to the 0.5 to 0.8 s goal**

| Automatics | None | Iron | Netherite | Netherite, Prot IV |
| --- | --- | --- | --- | --- |
| No enchantment | 0.45 to 0.5 | 0.5 to 0.65 | 0.8 | 1.15 to 1.2 |
| Stopping Power III | **0.35 to 0.4** | 0.45 to 0.55 | **0.5 to 0.65** | 0.85 to 1.0 |
| Stopping Power III, preset Level | 0.35 to 0.4 | 0.4 to 0.45 | 0.45 to 0.5 | 0.5 to 0.6 |

- **The goal holds only for guns without a damage enchantment.** With Stopping Power III, players without armour die in 0.35 to 0.4 s, faster than the lead's band. Players in netherite stay inside it.
- Headshots only, level III: 0.15 to 0.45 s up to netherite.
- **The default cap:** `enchantment_damage_cap` = +20 % against players, +45 % against dinosaurs. The server cuts every result to it, also for datapacks. Why 20: a full SPAS-12 hit is then 19.2, so a player with full health always lives through it. From 25 % on he does not.
- For scale: Sharpness V adds 38 % to a netherite sword. Guns get less, because they hit from 100 blocks away.
- **For matches:** `gun_enchantments` = all (default), no_damage (keeps reload, recoil and so on), off. The preset **Match** sets it to off, turns wear off and uses the Level armour rule.

**Dinosaurs: hits to kill with Stopping Power, none / I / II / III** (calc; M134 in seconds)

| Weapon | Velociraptor | Dilophosaurus | Gallimimus | Triceratops | T. rex | Brachiosaurus |
| --- | --- | --- | --- | --- | --- | --- |
| **SG 552** | 10 / 9 / 9 / 8 | 11 / 10 / 10 / 9 | 11 / 10 / 10 / 9 | 81 / 76 / 71 / 67 | 85 / 79 / 75 / 71 | 156 / 146 / 138 / 130 |
| **M16A2** | 9 / 8 / 8 / 7 | 10 / 9 / 8 / 8 | 9 / 9 / 8 / 8 | 70 / 65 / 62 / 58 | 73 / 69 / 65 / 61 | 135 / 126 / 119 / 112 |
| **M134** | 0.9 / 0.8 / 0.8 / 0.8 s | 1.0 / 0.9 / 0.9 / 0.8 s | 1.0 / 0.9 / 0.9 / 0.8 s | 9.6 / 8.9 / 8.4 / 8.0 s | 10.1 / 9.3 / 8.8 / 8.3 s | 18.5 / 17.2 / 16.4 / 15.3 s |
| **Paratus** | 6 / 5 / 5 / 5 | 6 / 6 / 6 / 5 | 6 / 6 / 6 / 5 | 26 / 24 / 23 / 21 | 27 / 25 / 24 / 22 | 50 / 46 / 44 / 41 |
| **Marlin** | 3 / 3 / 3 / 3 | 3 / 3 / 3 / 3 | 3 / 3 / 3 / 3 | 13 / 12 / 11 / 10 | 13 / 12 / 12 / 11 | 24 / 22 / 21 / 20 |
| **SPAS-12 pump** | 3 / 3 / 2 / 2 | 3 / 3 / 3 / 3 | 3 / 3 / 3 / 3 | 19 / 18 / 16 / 15 | 19 / 18 / 16 / 15 | 33 / 30 / 28 / 26 |
| **SPAS-12 semi** | 3 / 3 / 2 / 2 | 3 / 3 / 3 / 3 | 3 / 3 / 3 / 3 | 19 / 18 / 16 / 15 | 19 / 18 / 16 / 15 | 33 / 30 / 28 / 26 |
| **UTS-15** | 3 / 3 / 2 / 2 | 3 / 3 / 3 / 3 | 3 / 3 / 3 / 3 | 19 / 18 / 16 / 15 | 19 / 18 / 16 / 15 | 33 / 30 / 28 / 26 |

**Dinosaurs: hits to kill with Big Game, none / I / II / III** (calc; M134 in seconds)

| Weapon | Velociraptor | Dilophosaurus | Gallimimus | Triceratops | T. rex | Brachiosaurus |
| --- | --- | --- | --- | --- | --- | --- |
| **SG 552** | 10 / 9 / 8 / 7 | 11 / 10 / 8 / 8 | 11 / 9 / 8 / 8 | 81 / 70 / 62 / 55 | 85 / 74 / 65 / 58 | 156 / 135 / 119 / 107 |
| **M16A2** | 9 / 7 / 7 / 6 | 10 / 8 / 7 / 7 | 9 / 8 / 7 / 7 | 70 / 61 / 53 / 48 | 73 / 64 / 56 / 50 | 135 / 117 / 103 / 92 |
| **M134** | 0.9 / 0.8 / 0.7 / 0.6 s | 1.0 / 0.9 / 0.8 / 0.7 s | 1.0 / 0.8 / 0.8 / 0.7 s | 9.6 / 8.3 / 7.3 / 6.5 s | 10.1 / 8.7 / 7.7 / 6.9 s | 18.5 / 16.1 / 14.2 / 12.7 s |
| **Paratus** | 6 / 5 / 4 / 4 | 6 / 6 / 5 / 4 | 6 / 6 / 5 / 4 | 26 / 22 / 19 / 17 | 27 / 23 / 21 / 18 | 50 / 43 / 38 / 33 |
| **Marlin** | 3 / 3 / 3 / 2 | 3 / 3 / 3 / 3 | 3 / 3 / 3 / 3 | 13 / 11 / 9 / 8 | 13 / 11 / 10 / 9 | 24 / 21 / 18 / 16 |
| **Big Boar** | 1 / 1 / 1 / 1 | 1 / 1 / 1 / 1 | 1 / 1 / 1 / 1 | 4 / 3 / 3 / 3 | 4 / 4 / 3 / 3 | 7 / 7 / 6 / 5 |
| **SPAS-12 pump** | 3 / 2 / 2 / 2 | 3 / 3 / 2 / 2 | 3 / 3 / 2 / 2 | 19 / 16 / 14 / 12 | 19 / 16 / 14 / 12 | 33 / 28 / 24 / 21 |
| **SPAS-12 semi** | 3 / 2 / 2 / 2 | 3 / 3 / 2 / 2 | 3 / 3 / 2 / 2 | 19 / 16 / 14 / 12 | 19 / 16 / 14 / 12 | 33 / 28 / 24 / 21 |
| **UTS-15** | 3 / 2 / 2 / 2 | 3 / 3 / 2 / 2 | 3 / 3 / 2 / 2 | 19 / 16 / 14 / 12 | 19 / 16 / 14 / 12 | 33 / 28 / 24 / 21 |

- With Big Game III one rifleman needs two magazines for a T. rex, not three. He still cannot stop its charge.

**Not checked yet**

- Adding effect types and item tags on both loaders at start-up is read in the code, not tried.
- How often each enchantment shows up at the table. Costs and weights need a test; start with those of Quick Charge for our effects and of Sharpness and Smite for the two damage ones.
- A flying dart, taser round or grenade must carry a copy of its gun, as arrows do, or it loses its enchantments. Written for arrows; ours must do the same.

- **In normal Minecraft:** an enchanted rifle is worth the levels, and armour still matters. **In the park:** Big Game for the guard, Deep Sleep for the keeper.

---

## 3. First person and third person

### 3.1 What other games teach

- Helldivers 2 has three levels: hip, shoulder aim in third person, and sights in first person [with the least recoil][hd2-combat].
- Call of Duty first forced first person on every aim. Players disliked it, so it now does so [only for scopes above ×4][cod-tpp].
- Good third-person shooters trace twice: from the camera to find the target, then [from the gun to see if something is in the way][gd-tps].
- Third person sees over walls without risk. [PUBG][pcg-pubg] has first-person servers, [Rust removed third person][rust-3p], and [Arma 3][arma-3p]~ can allow it in vehicles only.
- Vanilla draws no crosshair and no scope picture in either F5 view, and shows a held gun in one stiff arm ([26.2 code][v-code]).

### 3.2 One gun, five ways to see it (PROPOSED)

| | First person | F5 from behind | F5 from the front | Shoulder camera | What others see |
| --- | --- | --- | --- | --- | --- |
| **Crosshair** | Ours, by class | Ours, at the screen centre | None | Ours, plus a second mark if cover blocks the shot | - |
| **Where the shot goes** | From the eye | From the eye. The camera sits exactly on that line, so the centre is true | Where the head looks | From the eye to the point under the crosshair | Tracer from the muzzle |
| **Aim key** | Gun to the eye | Tighter spread, zoom ×1.1, gun raised | Tighter spread | Camera moves in | Gun raised, slower walk |
| **Irons, holo** (up to ×1.25) | On the gun | Stays in third person | Same | Stays | Raised gun |
| **Scopes** (×2 and up) | Full-screen scope picture | Switches to first person while the key is held, then back | Same | Same | Glint from ×4 up |
| **Recoil** | View kicks | View kicks, gun moves | Gun moves | View kicks at 70 % | Gun jumps |
| **On-gun counter** | Yes | No, the HUD has it | No | No | No |
| **Damage, base spread** | The same in all views | | | | |

- Reward for first-person sights: 20 % less view kick. No damage or spread penalty for third person.
- Hit marks and sounds work in every view.

### 3.3 Each class in each view (PROPOSED)

| Class | First person | Third person | Pose |
| --- | --- | --- | --- |
| **Long guns** (rifles, shotguns, Marlin, Big Boar, taser, dart, net) | Both hands on the gun | Both arms on the gun, follows the look up and down | Vanilla **crossbow hold** |
| **Any of them while reloading** | Artist's reload clip | Hands work at the gun | Vanilla **crossbow loading** |
| **Flare gun** | One hand | Held low; raised with both hands to aim | Vanilla item, then **bow aim** |
| **M134 carried** | Gun at the hip, no aim zoom | Gun at the hip, barrels turn, body turned a little | Ours |
| **AT4** | Tube on the shoulder | The same, back end visible | Ours |
| **Electric rod** | Like a tool, jabs | Arm stretched, tip sparks | Ours; vanilla item hold as fallback |
| **M134 mounted** | Hands on the grips, view through the gap over the shield | Player stands behind the gun | Ours |

- The off-hand item is hidden while a two-handed gun is held.
- Swimming, gliding, crawling, sleeping and climbing keep the vanilla pose, and guns cannot fire there. Sneaking keeps the gun pose.
- Left-handed players: everything mirrors, as vanilla does.

**Why the crossbow hold:** [Not Enough Animations][nea] knows it as two-handed. [Customizable Player Models][cpm] copies poses by their vanilla name and shows empty hands for a new name. The [26.2 port of Just Enough Guns][jeg-client] uses it for every gun.

### 3.4 How the poses are built

- **NeoForge:** the item says its pose (`IClientItemExtensions.getArmPose`). Our three own poses are added to the pose list.
- **Fabric:** a small mixin at the start of `AvatarRenderer.getArmPose`, and one at the end of `HumanoidModel.setupAnim`. The mod already hooks these classes on both loaders.
- **Turn arms only, never move them.** Do nothing while an emote or animation mod drives the player.
- The pose comes from data the server sends, so other players, replays and NPCs see it too.
- The gun is drawn as a normal held item. Then it follows any mod that moves the arm.
- No animation library is required.
- Artist: check each gun's third-person hold by eye. No clip is needed for third person.

### 3.5 The over-the-shoulder camera (PROPOSED)

**Found:** [Shoulder Surfing Reloaded][ssr-cam] sits 0.75 blocks to the side and 4 back. [Leawind's camera][leawind] moves in to about 0.45 of its distance when you aim and narrows the view to 0.9.

| Topic | Rule |
| --- | --- |
| **On or off** | Off by default. Player setting. Server can forbid it |
| **When** | F5 from behind, gun in hand, aim key held or within 2 s of a shot |
| **Place** | 0.75 to the side, 0.15 up, 2.5 back; view ×0.9; moves in 0.15 s |
| **Swap shoulder** | One key. The camera glides across; the gun stays in the same hand |
| **Walls** | 8 short rays from the head to the camera point. Snap in at once, ease back out. Same idea as vanilla's own camera check |
| **Finding the target** | A ray along the camera view, starting level with the player's head, so nothing behind him is hit |
| **Turning the player** | Yaw and pitch are set so that the eyes look at that point. The server needs no special rule, and other players see the gun point at the target |
| **Turn size** | 4° at 10 blocks, 21° at 2 blocks (calc). Targets nearer than 3 blocks count as 3 |
| **Cover** | If the line from the eye is blocked, a small hollow mark shows where the bullet will really hit |
| **In a vehicle** | The same rule, from the vehicle's chase camera |

**It steps aside** when `shouldersurfing`, `leawind_third_person` or another listed camera mod is loaded, or when the camera is not on the player (Freecam, spectating, replays). The list is a client setting.

### 3.6 Server view rule (PROPOSED)

| `view_rule` | Effect |
| --- | --- |
| `any` (default) | Everything allowed |
| `no_shoulder` | F5 yes, shoulder camera no |
| `first_person_aim` | Aiming always goes to first person |
| `first_person_only` | Gun in hand means first person |

- A second switch, `third_person_in_vehicles`, keeps F5 for riders.
- **Honest limit:** the view is chosen by the player's own game. Our mod enforces the rule there, and a changed client can break it. The server cannot see which view is used ([26.2 code][v-code], our reading).

- **In normal Minecraft:** a player who always plays in F5 can use every gun. **In the park:** the driver keeps the chase view and still sees where the passenger aims.

---

## 4. Attachments

Lead decision 2026-12-25: **a new gun is bare.** Every part is its own item, which the player obtains and fits. All values are **PROPOSED**. Precedents are in 4.2.

**What a bare gun still has**

A gun needs something in a place where it cannot work without. That option is **built in**: it is on every gun, it is never an item, and it comes back by itself when you take the other part off.

| Gun | Place | Built in | Parts that take its place |
| --- | --- | --- | --- |
| **SPAS-12** | Stock | Foldable stock: [the film gun has it][imfdb-spas]~ | Fixed stock |
| **DAN-Inject** | Barrel | Short barrel, 20 blocks | Long barrel, double barrel |
| **M134** | Hold | Hand grip, so a bare gun can be carried and fired | None. The mounting rod is added to it: the rod shows while the gun is set down, the grip while it is carried |
| **M16A2, SG 552, Paratus, AT4** | Sight | Iron sights | ACOG; holo or ACOG; holo or long scope; night-vision scope |
| **SG 552, SPAS-12** | Magazine | The normal magazine: 30 rounds, 6 shells | Extended magazine |
| **Lindstradt** | Sight | Holo. It is one piece with the gun in the model, so it cannot come off | None |
| **All other places** | Sight, muzzle, under the barrel, side, tanks | Empty | See 4.1 |

- **The 21 part items:** holo sight, ACOG, short dart scope, long scope, night-vision scope, laser, flashlight, vertical grip, bipod, silencer, extended magazine, extended barrel, fixed stock, long dart barrel, double dart barrel, 40 mm launcher, gas canisters, ammo holder, gun shield, mounting rod, pulse emitter.
- They make 46 pairs of gun and part. One item serves every gun that takes it: a holo from the SPAS-12 fits the Marlin, and the extended magazine fits the SPAS-12 and the SG 552. Each gun shows its own model of it.
- **The net gun, the flare gun and the electric rod take no parts:** their files hold none.
- **The artist's files are not the rule.** They show many parts switched on. The column "In the file" below is only a fact about the models. A new gun has none of these parts.

### 4.1 Every part on every gun

| Gun | Part | Built in or item | In the file | What it does | What it costs | What others notice |
| --- | --- | --- | --- | --- | --- | --- |
| **DAN-Inject** | Short barrel | **Built in** | Off | 20 blocks, aim 0.04 s faster | Range | Short gun |
|  | Long barrel | Item | Off | 60 blocks, faster dart | Aim +0.05 s, draw +0.1 s | Long gun |
|  | Double barrel | Item | **On** | Two darts loaded: one by one, or both at once (mode key) | 40 blocks; two darts take 5 s to load | Two tubes; two darts in the animal |
|  | Short scope | Item | Off | ×2, aim +0.03 s | Narrower view | Small scope |
|  | Long scope | Item | **On** | ×4 | Aim +0.15 s, sway | Glint |
| **Lindstradt** | Holo | **Built in** | **On**, one piece with the gun | ×1.25, clear dot | None | Lit glass |
| **Taser rifle** | Holo | Item | **On** | ×1.25, tighter while moving | Aim +0.02 s | Lit glass |
|  | Vertical grip | Item | **On** | 30 % less spread while you follow a running animal | Aim +0.02 s | Grip |
|  | Laser | Item | **On** | Dot turns solid when the target is within the 16 blocks that the round reaches | Others see the beam | Beam |
| **SPAS-12** | Foldable stock | **Built in** | **On**, in the body group | Aim −0.04 s, draw −0.1 s | Recoil +20 % | Folded stock |
|  | Fixed stock | Item | **On**, in the body group | Recoil −15 %, aimed pellets 10 % tighter | Aim +0.04 s | Long stock |
|  | Holo | Item | **On** | ×1.25 | Aim +0.02 s | Lit glass |
|  | Vertical grip | Item | **On** | Recoil −20 % | Aim +0.02 s | Grip |
|  | Laser | Item | **On** | Pellets from the hip 20 % tighter | Seen by others | Beam |
|  | Extended magazine | Item | **On** | 8 shells, not 6 | Aim +0.03 s, draw +0.05 s, longer full reload | Longer tube |
| **UTS-15** | Holo | Item | **On** | ×1.25 | Aim +0.02 s | Lit glass |
|  | ACOG | Item | Off | ×3; aimed pellets 15 % tighter, so it reaches targets that the holo cannot | Aim +0.05 s | Scope |
|  | Side laser | Item | **On** | Hip pellets 20 % tighter | Seen by others | Beam |
|  | Flashlight | Item | **On** | See 4.2 | Gives you away | Bright lens and glow |
|  | Extended barrel | Item | **On** | Range +20 % (29 blocks), pellets 15 % tighter | Aim +0.04 s | Longer gun |
| **M16A2** | Iron sight | **Built in** | **On**, in the body group | ×1.1, fastest aim (−0.02 s) | Little zoom | - |
|  | ACOG | Item | **On** | ×3 | Aim +0.05 s | Scope |
|  | Silencer | Item | **On** | Heard at 32 blocks, not 96; no flash; no tracer for others | Range −15 %, aim +0.02 s | Hardly anything |
|  | Side laser | Item | **On** | Hip spread −30 % | Seen by others | Beam |
|  | 40 mm launcher | Item | **On** | One grenade: explosive, buckshot or stun | Aim +0.05 s, walk 5 % slower, 3.0 s reload | Tube, deep "thoomp" |
| **SG 552** | Iron sights | **Built in** | **On**, front post on the barrel, rear sight on the body | ×1.1, aim −0.02 s | Little zoom | - |
|  | Holo | Item | Off | ×1.25 | Aim +0.02 s | Lit glass |
|  | ACOG | Item | **On** | ×3 | Aim +0.05 s | Scope |
|  | Vertical grip | Item | **On** | Recoil −20 % | Aim +0.02 s | Grip |
|  | Silencer | Item | **On** | Heard at 32 blocks, not 96; no flash; no tracer for others | Range −15 %, aim +0.02 s | Hardly anything |
|  | Extended magazine | Item | **On**. The normal `mag` is off | 40 rounds, not 30 | Aim +0.03 s, draw +0.05 s, reload +0.2 s | Longer magazine |
|  | Side laser | Item | **On** | Hip spread −30 %. Paints the target for the pulse emitter | Seen by others | Beam |
|  | Flashlight | Item | **On** | See 4.2 | Gives you away | Bright lens and glow |
|  | Pulse emitter | Item, works only with the side laser | **On** | Sends an Indoraptor at the painted target (4.7). **No animal answers it yet** | Aim +0.02 s; others hear the pulse | Three rising clicks, brackets on the target |
| **Paratus** | Iron sights | **Built in** | Off | ×1.1, aim −0.02 s | Little zoom | - |
|  | Holo | Item | Off | ×1.25 | Aim +0.02 s | Lit glass |
|  | Long scope | Item | **On** | ×6 | Aim +0.15 s, sway | Glint |
|  | Vertical grip | Item, instead of the bipod | Off | Recoil −20 % | Aim +0.02 s | Grip |
|  | Bipod | Item, instead of the grip | **On** | Set down: recoil −60 %, no sway | 0.4 s to set down; you cannot walk | Legs open, two clacks |
|  | Silencer | Item | **On** | Heard at 32, not 128; no flash | Range −15 %, aim +0.02 s | Hardly anything |
|  | Laser | Item | **On** | Hip spread −30 % | Seen by others | Beam |
|  | Black or tan paint | Dye | Two textures | **Looks only** | - | Colour |
| **Marlin** | Holo | Item | **On** | ×1.25 | Aim +0.02 s | Lit glass |
|  | Long scope | Item | Off | ×4 | Aim +0.15 s, sway | Glint |
|  | Ammo holder | Item | **On** | Each round loads 30 % faster; the rounds you see are the next ones loaded | Draw +0.1 s | Rounds on the stock vanish |
| **Big Boar** | Long scope | Item | **On** | ×8 | Aim +0.15 s, sway | Glint |
|  | Canisters | Item | **On** | Gas gun: also fires heavy darts (part 5.12) | Aim +0.1 s, walk 5 % slower | Twin tanks, hiss, no bang |
| **M134** | Hand grip | **Built in** | Off | You can carry and fire it | Half speed | - |
|  | Mounting rod | Item | **On** | You can also set it down on a post or put it on a car | You cannot walk while it stands | Gun on a post |
|  | Shield | Item | **On** | Stops shots from the front (4.3) | Walk 40 %, not 50 %; blocks part of your view | Plate, sparks, clang |
|  | Holo **or** laser (one rail) | Item | Off | Holo: spread −15 % on the mount. Laser: shows where the barrels point while they spin up, spread −15 % carried | Laser is seen by others | Lit glass or beam |
| **AT4** | Iron sights | **Built in** | Off | ×1.1, one mark for each 25 blocks | You must guess the range | - |
|  | Night-vision scope | Item | **On** | ×3, green, clear at night to 48 blocks | Aim +0.1 s; no gain by day | Faint green glow |
|  | Laser | Item | **On** | Shows the range in blocks and where the rocket will drop | The target sees the dot | Beam |
| **Net gun, flare gun** | - | No parts modelled | - | - | - | - |
| **Electric rod** | - | No parts modelled | - | - | - | - |

- The taser's cartridge and needles are the round that flies. They and the AT4's rocket are ammunition, not parts.
- On the SG 552 the laser sits on top, the flashlight at the side, the pulse emitter below the front, and the grip behind it. So all of them fit at once.
- "On" and "Off" = visible or hidden in the artist's Blockbench file.
- "One of these" groups (sight, muzzle, barrel, under-barrel, stock) are our reading of where the parts sit in the models. The artist should confirm them.
- An AT4 is used up in one shot. Its scope and laser drop back into the inventory when the tube is thrown away.

### 4.2 Precedents and values by part type

| Part | In other games | PROPOSED | Hard limit |
| --- | --- | --- | --- |
| **Holo** | Aim 0.02 to 0.03 s slower in [TACZ][tacz-att] | ×1.25; aimed spread while moving −25 %; +0.02 s | No picture on the screen |
| **ACOG** | +0.015 s in [TACZ][tacz-att] | ×3; +0.05 s | First person only |
| **Long scope** | ×8: +0.09 s in [TACZ][tacz-att] | ×4 dart and Marlin, ×6 Paratus, ×8 Big Boar; +0.15 s | Hip fire never better than without it |
| **Night vision** | Battlefield 3 first made it [useless past 20 m, then eased it][bf3-irnv]~ | Clear to 48 blocks, then green fog | One player at a time sees it |
| **Laser** | [Apex 10 to 30 %][apex-laser] tighter hip fire | −30 %; pellets −20 % | At most 16 beams drawn |
| **Flashlight** | [GTA][gta-att]~: lights the dark, gives you away. Tarkov: [dazzles, more on night vision][tarkov-light]~ | You see a bright circle 24 blocks deep. A player who looks into it within 8 blocks at night has a white glare for up to 1 s, 2 s through night vision. A raptor warns at once, a Gallimimus freezes 1 s and then flees, a T. rex comes to look | No glare by day, no glare for allies |
| **Vertical grip** | Recoil −20 % in [TACZ][tacz-att] | −20 %; +0.02 s | - |
| **Bipod** | Recoil −70 % in [Insurgency][ins-bipod]~ | −60 %; only while you sneak and stand still, or lean on a block edge | Lost when you move |
| **Silencer** | Heard 20 to 24 blocks less far, no flash in [TACZ][tacz-att]; damage −25 % in [MrCrayfish][cgm-mod] | Heard at 32 blocks; range −15 % | M134, AT4, shotguns take none |
| **Extended magazine** | About 80 % of Battlefield 6 players took it [until it got a cost][bf6-2120] | +2 shells on the SPAS-12, +10 rounds on the SG 552, each with a cost | - |
| **Extended barrel** | 15 to 20 % less damage lost over distance in [Siege][siege-barrel] | Range +20 % | - |
| **Stock** | Folded aims 0.1 s faster, 10 % wider in [TACZ][tacz-att] | See SPAS-12 | - |
| **Ammo holder** | Reload −30 % on lever and bolt guns in [PUBG][pubg-loops] | −30 % a round | - |
| **Dart barrels** | Real reach [20 short, 60 to 75 long, 40 to 60 double][dan-rifles] | 20 / 60 / 40 | - |
| **40 mm launcher** | Call of Duty carries [2 grenades, no refill][cod-gl]~. Buckshot exists for [use inside the arming distance][tarkov-data] | 1 loaded, 3.0 s reload | One at a time |
| **Gas canisters** | Metro's air gun [gets weaker as pressure falls][metro-tikhar]~ | Part 5.12 | - |
| **Pulse emitter** | None found. From the film Fallen Kingdom (general knowledge of the film, not a source we read) | Part 4.7 | Needs an Indoraptor |

### 4.3 The M134 shield

**Found**

| Game | Rule |
| --- | --- |
| [Superb Warfare][sbw-shield] (Minecraft) | 50 points, 60° each side, comes back at 10 a second after 3 s |
| [Titanfall 2][tf2-shield] | 2,500 points around the gun; the feet stay open |
| [Helldivers 2][hd2-shield] | Started at 400 points, had to go up to 1,000 before it was worth carrying |
| [Rainbow Six Siege][siege-shield] | People behind a shield take 66 % less from explosions |
| [Halo][halo-turret] | Two plates at the front of the turret |
| Vanilla shield | Blocks everything from the front half ([26.2 code][v-code]) |

**PROPOSED**

| | Carried | On the post or a car |
| --- | --- | --- |
| **Size** | The modelled plate: 0.875 wide, 1.06 high | Same |
| **Up when** | The barrels turn (firing or spin-up held) | Always, while someone mans the gun |
| **Stops** | Bullets, pellets, arrows, darts, nets, taser rounds that would cross the plate | Same |
| **Holds** | 40 damage, about 1 s of rifle fire | 100 damage, about 2.5 s |
| **Comes back** | 8 a second, 3 s after the last hit | Same |
| **Breaks** | Drops for 5 s, with a loud clang | Same |
| **Big Boar** | Goes through at half damage and takes 3 times its damage from the plate | Same |
| **Explosions from the front** | 34 % less | 66 % less |
| **Bite, charge or tail from the front** | 50 % less, and no push | 50 % less |
| **Rocket on the plate** | Breaks it | Breaks it |
| **Does not cover** | Legs, sides, back, and the head when you look over it | Same |

- **How it is checked:** the bullet ray is tested against one flat rectangle that turns with the gun. Melee and dinosaurs use vanilla's simple front test. Neither costs anything until something hits.
- **Others see:** sparks where each shot stops, and the plate tip down when it breaks. **You see:** a small shield bar over the heat bar.
- **Playing against it:** go round it, shoot the legs, use a grenade, or bring the Big Boar.
- **In normal Minecraft:** two players with one shielded M134 can hold a gate. **In the park:** the gunner on the Jeep survives one charge.

### 4.4 How players fit parts: table and swap screen

Lead decision 2026-12-25: parts are items. They go on at the smithing table **and** on a screen that opens with a key.

**Found**

- Vanilla smithing swallows all inputs and gives nothing back (`SmithingMenu.onTake`, [26.2 code][v-code]). A plain smithing recipe would silently eat the old part.
- TACZ opens its screen [with a key][tacz-refit], anywhere, and [checks each change on the server][tacz-refit-msg]. PUBGMC [skipped the checks][pubgmc] and looks open to copied parts.

| | Smithing table | Swap screen (PROPOSED) |
| --- | --- | --- |
| **Open** | As in vanilla | Key **N** with the gun in hand |
| **What you see** | Gun and part in, fitted gun out | The gun, large and side-on. A button at each place where a part can go. Click one: the fitting parts from your inventory appear |
| **Put a part on** | Only on a free place. A built-in option counts as free. If a part is there, the table refuses | Click it. An old part goes back to your inventory |
| **Take a part off** | No | Click the fitted part. It goes back to your inventory, and the built-in option returns. Paint: click a black or brown dye |
| **Built-in options** | Not shown | Shown in grey with "built in". They cannot be taken off or carried away |
| **What it shows** | The result | The change of each value, green or red with an arrow: aim time, recoil, range, magazine, loudness |
| **Not possible while** | - | Firing, reloading, manning a gun, or with no free inventory place. Then the button is grey and says why |
| **Time** | None | The gun needs its draw time after the screen closes |
| **Costs us** | 1 small custom smithing recipe type | 1 screen, 1 message with gun, place and part |

- **The server checks everything:** same gun still in hand, part fits, part not banned, part really in that inventory slot, at most one change each 4 ticks. The client only asks.
- When a larger magazine comes off, the extra rounds go back to the inventory or drop at your feet. [Superb Warfare][sbw-attach] returns them too.
- **Server switch `part_swap`:** anywhere (default), smithing table only, off (fixed kits for matches).
- The screen uses the vanilla font, vanilla button sprites and narration for each button, and fits a small window (`.claude/rules/gui.md`). No new art is needed to start.
- The table's recipe type only says "this part goes on this gun". It is not a way to obtain anything, so it stays in F4.7.

### 4.5 Stored and shown

| Topic | Rule |
| --- | --- |
| **Stored** | One small component for each slot on the gun, one item id for each gun. An empty slot means bare or built in. `/give` can make a fully fitted gun |
| **Checked** | Server only: does this part belong to this gun, is the slot free, is the part banned |
| **Shown to others, in F5, on the ground, in the inventory** | Vanilla item files draw the bare gun plus the model of each fitted part. No code runs each frame |
| **Shown in your own hands** | GeckoLib, because clips must play. GeckoLib 5.5.8 has no global "hide bone". The gun renderer sets `skipRender` for each part that is not on this stack ([5.5.8 source][gecko-src], checked) |
| **Part icon** | The part's own model, drawn as the item. All 21 are in the artist's files as groups, so none needs a new sprite if it reads well at 16 pixels. Check the thin ones first: laser, pulse emitter, long dart barrel, extended barrel, mounting rod, ammo holder. The extended magazine uses the SG 552's shape, because the shell tube does not read alone. One that does not read gets a turned or larger view before anybody draws a sprite |

### 4.6 Scopes, night vision, lasers, lights and silencers

26.2 can run on Vulkan, and mods that call OpenGL directly [must change][fabric-262]. Iris shader packs [do not run on Vulkan][iris-rel].

| Part | Cheapest safe way | Never |
| --- | --- | --- |
| **Holo, irons** | Bright reticle on the model | - |
| **Scopes** | Zoom through the mod's existing field-of-view hook, plus a full-screen picture like the spyglass | A live picture inside the lens. It draws the world twice. TACZ's lens cost one player [60 → 35 fps][tacz-801]~ |
| **Night vision** | The scope picture, a green tint, and vanilla night-vision brightness for that player | A new shader |
| **Laser** | One thin quad for each beam, as [TACZ][tacz-beam] does. Drawn 8 blocks long for others | A ray per frame for every laser |
| **Flashlight** | Brighter light map for the holder, with a dark rim; a bright lens and a short cone for others | [Hidden light blocks][scguns-light], or moving light, which [rebuilds chunks][lamb-how] |
| **Silencer** | Another sound, less range, no flash | - |

- **Honest limit:** the flashlight does not light the cave for your friends. With LambDynamicLights it can, through one small data file (BH.2).

### 4.7 The SG 552 pulse emitter

**No animal answers it today.** The lead says the part is "for the indoraptor from Fallen Kingdom". The plan has no Indoraptor: none in `docs/plan`, none in the species data. Until that species exists, the part marks and sounds, and nothing attacks.

- **Film:** the Indoraptor attacks what the rifle's laser marks, once the rifle gives an acoustic signal (general knowledge of the film, not a source we read).
- **It needs both parts:** the side laser paints, the pulse emitter sends. Without the laser the key only clicks, and a message names the missing part.

**PROPOSED. Every value here is a guess**

| Step | What happens | Value |
| --- | --- | --- |
| **1. Paint** | Laser on, dot held on one creature. Brackets close around it | 1.0 s, up to 64 blocks |
| **2. Mark** | The brackets stay after the dot leaves. One mark for each gun | 8 s. Lost after 3 s without a clear line |
| **3. Pulse** | Press **I**. Three quick rising clicks, 0.4 s in all | Players and responding animals hear it within 48 blocks. Once each 5 s |
| **4. Attack** | A responding animal in reach of the sound attacks the painted target and leaves others alone | 10 s, or until the target is dead or gone |

- **Who can be painted:** animals, mobs and players. Never the shooter or a rider of the same car. With `pvp_guns` off, no players.
- **After the attack** the animal is its normal self. You may be next.
- **You see:** brackets, and a small ring that fills until the next pulse. **The target sees:** the beam and the brackets. So a player can run for cover.
- **Other animals** hear it only within 16 blocks, as a quiet noise (6.4), and do not follow it.
- **What F4.7 builds:** the part, the paint, the key and the sound. **What waits:** the answer. The species package adds a switch "answers the pulse" to the species data, and the attack.

---

## 5. The 15 guns

**Everything here is PROPOSED** unless it has a link. Reading help:

- Damage, kill times: 2.1. Range and flight: 2.3, 2.4. Recoil, spread, aim times: 2.8. Reload: 2.9. Parts: 4.1.
- "Heard at" is for an awake animal with normal hearing (6.4).
- **A new gun is bare.** Each block describes the gun with the parts it can take. What it has without them: part 4.
- Every gun can be used from a vehicle seat, unless its block says no. The driver too, with double spread (part 8).
- Wear and jams: 2.12. Enchantments that fit: 2.13.
- Film facts marked ~ come from search summaries only.

| # | Gun | Role | Magazine | Damage to players / small / giant dinosaurs | Heard at |
| --- | --- | --- | --- | --- | --- |
| 1 | DAN-Inject JM (F4.5) | Sleep | 1; 2 with the double barrel | Dose 1 dart | 16 |
| 2 | Lindstradt | Sleep, fast | 1 | Dose 1 dart | 16 |
| 3 | CODA net gun | Hold | 1 | None | 32 |
| 4 | InGen ACU taser rifle | Stun at range, with a round that flies | 4 | 1, once per stun | 16 |
| 5 | Park staff electric rod | Stun at arm's length | 20 shocks | 1, once per stun | 16 |
| 6 | 25 mm flare gun | Light, signal, lure | 1 | 2 + burns 3 s | 64 |
| 7 | SPAS-12 | Close stopper | 6; 8 with the extended magazine | 16 / 16 / 11.2 | 96 |
| 8 | UTS-15 | Shotgun that lasts | 7 + 7 | 16 / 16 / 11.2 | 96 |
| 9 | M16A2 | Precise bursts | 30 | 4.5 / 4.5 / 2.7 | 96 |
| 10 | SG 552 | Compact automatic, most parts | 30; 40 with the extended magazine | 3.9 / 3.9 / 2.3 | 96 |
| 11 | Marlin 1895SBL | Heavy lever rifle | 6 | 9 / 13.5 / 13.5 | 96 |
| 12 | LAR Grizzly Big Boar | Giant stopper, or heavy darts | 1 | 22 / 44 / 44 | 128 (dart 16) |
| 13 | DRD Paratus | Marksman | 20 | 7 / 7 / 7 | 128 |
| 14 | GE M134 | Fire hose | 500 | 40 a second / 40 / 20 | 128 |
| 15 | Saab Bofors AT4 | One huge blast | 1, then gone | 60 / 90 / 90 | 128 |

### 5.1 DAN-Inject JM (F4.5 builds the gun, F4.7 adds the parts)

- **Sets it apart:** the only gun that changes its range and dart count by its barrel. The basic way to stop anything without harm.
- **Kind and bullet:** sleep; a dart that flies and drops slightly.
- **Bare:** short barrel, 20 blocks, one dart, no scope. Items: double barrel (40 blocks), long barrel (60), short and long scope. In F4.5 only the bare gun exists.
- **Players:** a hit player is slowed and sees blurred edges for 4 s. No damage. A server can switch this off.
- **Dinosaurs:** one dart of sleep (6.1). The dart stays visible in the skin.
- **First person:** load clip shows the dart go in. **Third person:** crossbow hold, crossbow loading while you load.
- **Vehicle:** the best gun from a Jeep. 20 % less sway in the front passenger seat, for the "chair" of the [Lost World script][tlw-script].
- **What dinosaurs do:** the hit animal flinches. If it sees you, it reacts to you; the herd does not panic.
- **Effects and sound:** air "pft", no flash, dart hit "thup". 
- **Artist:** bolt or breech and dart as own groups; load clip; muzzle point for each barrel.

### 5.2 Lindstradt air rifle

- **Film:** Eddie calls it a heavy silver rifle whose darts work before the animal feels them. In the [1996 draft][tlw-draft] the load is deadly, not a sleep drug.
- **Our reading:** a sleep rifle, so that it stays useful with lethal guns off. The fast effect is kept: the animal is slow after 0.5 s and falls in 1 s, not 1 to 3 s.
- **Sets it apart:** fastest, flattest dart (4 blocks a tick) and 3 s to reload. No choice of parts.
- **Vehicle:** yes. **Dinosaurs:** as the DAN-Inject.
- **First person:** the built-in holo shows. It is part of the gun, not an item. **Third person:** crossbow hold; the silver gun is easy to recognise.
- **Effects and sound:** sharper air shot, gas puff.
- **Artist:** the file has a single group. Split off bolt and dart. Load clip.

### 5.3 CODA net gun

- **Film:** an ACU commander fires one in [Jurassic World][imfdb-jw]~. Real nets of this kind reach [3 to 9 m][nixalite]. Ours: 12 blocks, one shot, 4 s reload.
- **Small dinosaurs and players:** held. Players 3 s; they can cut free with 3 sword or axe hits. Dinosaurs 12 s.
- **Giants:** slowed and unable to charge, for 3 to 5 s.
- **Sets it apart:** no drug, no overdose, works at once. But you must be close.
- **Third person:** crossbow hold; the net opens in the air and lies on the animal.
- **What dinosaurs do:** struggle, then flee or attack when free.
- **Vehicle:** yes. **Sound:** whump, net flutter.
- **Model file:** body and grips are loose boxes. At the muzzle stand four weights on rods, two in the group `bone5` and two in `bone6`, with four flat net sheets between them. Two sheets are in those groups, two are loose. No parts, no clips.
- **First person:** the shot takes the weights and sheets off the gun, so an empty gun looks empty.
- **Artist:** put the four weights and four sheets in one "net" group that can vanish and be loaded; name the trigger; load clip; the open net, a flat texture with the four weights at its corners.

### 5.4 InGen ACU taser rifle

- **Film:** [fired from a rifle-like stun gun][imfdb-jw]~ by the ACU team.
- **Stun:** 4 s raptor, Dilophosaurus and Gallimimus; 2 s T. rex and Triceratops; 1.5 s Brachiosaurus; players 1.5 s (cannot sprint, jump or shoot; can look and walk at 30 %).
- **Shots:** 4 rounds, 1 a second. Each one is a **taser round that flies**: 16 blocks in 0.3 s, with a small drop (2.4). Lead a running animal a little.
- **Hit:** the round sticks in the skin and shocks for the whole stun. **Miss:** it sticks in the block and sparks for 3 s.
- **Sets it apart:** the only tool that stops a raptor in mid-run. It gives you seconds, not a sleeping animal.
- **Bare:** no sight. Items: holo, vertical grip, laser.
- **First person:** the cartridge with its two needles leaves the muzzle, and you see it fly. **Third person:** crossbow hold; others see the round in the air, stuck in the animal, and small sparks running over the skin around it.
- **Film:** its [shock charges have no wire][imfdb-jw]~. That they stick in the animal is the lead's description.
- **Blocked by:** a vanilla shield and the M134 plate. The round sparks there and falls.
- **What dinosaurs do:** drop still, then flee or charge. The third stun in a minute is less than half as long (6.3).
- **Vehicle:** yes. **Sound:** charge whine, launch pop, faint buzz in flight, thud, crackle loop on the target; fizz on a miss; cartridge click.
- **Artist:** swap clip. `Cartridge` and the two `Needle` groups exist. They also become the model of the flying round, so export them once on their own, with the needles in front and the turning point at the centre.

### 5.5 Park staff electric rod

- **Touch:** 3 blocks, one jab each 2 s. 20 shocks, then it refills: one shock each 3 s when not used.
- **Stun:** the same as the taser rifle. On an awake animal it also counts as a warning: a small predator steps back.
- **Sets it apart:** no ammo. The simplest tool.
- **Not a melee weapon:** no attack damage. So Better Combat does not turn it into a staff (13.4).
- **Views:** arm stretched in both; sparks at the tip. **Vehicle:** passengers and drivers, only against what touches the car.
- **Sound:** hum while held up, zap, dry click when empty.
- **Artist:** the file is 20 loose boxes. Group them, name the tip, add a jab clip.

### 5.6 25 mm flare gun

- **Flare:** flies 60 blocks and burns 10 s. A similar real flare burns [7 s][flare-real]. It glows, smokes and hisses. It lights the sky as a signal; it does not light blocks (no moving light).
- **Hit:** 2 damage and 3 s of fire on a player or small animal. It never sets blocks on fire unless the server allows fire (D322).
- **Dinosaurs:** a T. rex goes to look at the flare, as in the [1993 film][jp-flare]~. Raptors and herds stay away from it.
- Grant fires a gun of this kind in [Jurassic Park III][imfdb-jp3]~.
- **Sets it apart:** the only tool that moves an animal without touching it.
- **Third person:** held low, raised to fire. **Vehicle:** everybody, the driver too.
- **Sound:** pop, hiss loop, fizzle.
- **Model file:** 27 loose boxes, no groups, no parts, no clips. Barrel, hammer, trigger and lanyard ring are separate boxes, so they can move once they are grouped. The barrel is one solid box, and the file has no flare shell.
- **Artist:** groups for the barrel (it tips down at its lower rear edge), hammer and trigger; an open bore, which shows when the barrel tips; a flare shell and the burning flare, both new; break-open clip.

### 5.7 Franchi SPAS-12

- **Film:** the warden's shotgun in 1993, [with a folding stock][imfdb-spas]~. Grant's jams in front of a raptor, and [he throws it down][imfdb-jp]~. Ours does that too, at zero durability (2.12).
- **Bare:** foldable stock, 6 shells, no sight. Items: fixed stock, holo, vertical grip, laser, extended magazine.
- **Shot:** 8 pellets, one hit of 16 together. 24 blocks. Pushes players 0.4 and small dinosaurs 0.6 blocks.
- **Two modes** (mode key): pump, 86 a minute, tight; semi, 120 a minute, 40 % wider.
- **Dinosaurs:** 3 hits for a raptor. Useless against a giant.
- **Sets it apart:** highest close damage without heavy weight, and you can load single shells between shots.
- **Aiming:** pellets 20 % tighter; walk 60 %.
- **First person:** pump clip after each shot. **Third person:** crossbow hold; the pump is not shown, the sound is.
- **What dinosaurs do:** loud shot; small animals back off.
- **Vehicle:** passengers and the driver (driver: double spread). **Sound:** shot, pump back, pump forward, 3 shell clicks.
- **Artist:** pump, shell and both stocks as groups (today the stocks are in the body group); clips pump, load start, load one, load end.

### 5.8 UTAS UTS-15

- **Two tubes of 7** ([real][wiki-uts]). The mode key picks the tube, so you can keep two loads apart if more shells come later.
- **Same shot as the SPAS-12**, slower (75 a minute), no semi mode.
- **Bare:** no sight, no light. Items: holo, ACOG, side laser, flashlight, extended barrel.
- **Sets it apart:** 14 shells before a reload, and the only shotgun that takes a flashlight. The cave and night gun.
- **Film:** search summaries place it in [Jurassic World][imfdb-jw]~.
- **Views, dinosaurs, vehicle:** as the SPAS-12. The flashlight adds its own reactions (4.2).
- **Artist:** pump, shell, tube switch as groups; clips pump, load start, load one, load end, switch. A muzzle point for each barrel.

### 5.9 M16A2

- **Film:** search summaries suggest [Jurassic Park and The Lost World][imfdb-tlw]~. Not confirmed.
- **Bursts of 3**, at most one burst each 0.35 s. No full automatic, as on the real A2. The mode key goes burst → single → 40 mm launcher, if fitted.
- **96 blocks**, the tightest spread of the automatics.
- **Sets it apart:** first burst wins at mid range, and it is the only rifle that takes a grenade launcher.
- **Bare:** iron sight. Items: ACOG, silencer, side laser, 40 mm launcher.
- **Recoil:** three small steps up, then a clear pause to settle.
- **Dinosaurs:** 3 bursts for a raptor; 73 rounds for a T. rex.
- **Third person:** crossbow hold, whole burst shows as one flash and one tracer. **Vehicle:** passengers and the driver (driver: double spread).
- **40 mm:** explosive opens wood and wires; buckshot is for targets nearer than the 8 blocks the explosive needs; stun is for a pack of raptors.
- **Sound:** burst sample, magazine out and in, handle; launcher thoomp.
- **Artist:** magazine, handle and launcher tube as groups; clips reload, empty reload, launcher load.

### 5.10 SIG SG 552

- **Real rate** [about 700][ws-552]; ours 600 a minute, 30 rounds, 64 blocks.
- **Sets it apart:** the only true automatic you can run with: fast aim (0.22 s), 60 % walk, short barrel for lab corridors. It takes the most parts, 8, and is the only gun for the pulse emitter.
- **Bare:** iron sights, 30 rounds. Items: holo or ACOG, vertical grip, silencer, extended magazine (40 rounds), side laser, flashlight, pulse emitter.
- **Silencer:** range 54 blocks, not 64 (calc).
- **Pulse emitter:** with the side laser it marks a target for an Indoraptor. No such animal exists in the mod yet (4.7).
- **Dinosaurs:** 10 hits for a raptor. A third of a magazine each, so a pack of three empties it.
- **Views:** crossbow hold; every third round shows a tracer. **Vehicle:** passengers and the driver (driver: double spread).
- **Sound:** a fire loop with an end tail, so 600 a minute never stacks sounds.
- **Model file:** `mag` and `bolt` are already groups, and so are all 8 parts. The iron sights are a front post in the `barrel` group and a rear sight in the `base` group. That is our reading of the shapes.
- **Artist:** switch `mag` on and the parts off for the bare gun; split the trigger from `base`; reload and empty reload clips. Check the side laser: its housing stands right behind the front sight and covers all but the top of it (measured), so aiming over the irons may not work with the laser on.

### 5.11 Marlin 1895SBL

- **Film:** Owen's rifle, [with a small ×2.5 scope][imfdb-jw]~. Our model has a ×4 long scope and a holo instead.
- **Bare:** no sight. Items: holo, long scope, ammo holder.
- **Lever:** 100 a minute, 6 rounds ([real 6 + 1][marlin]). Load one round at a time, and fire at any moment.
- **Sets it apart:** hits dinosaurs for half more. The best light gun against a T. rex (13 hits).
- **First person:** lever clip after each shot. **Third person:** crossbow hold; the lever sound tells others when you can shoot again.
- **What dinosaurs do:** each hit is "solid" for small ones: herds flee, a T. rex turns on you.
- **Vehicle:** passengers and the driver (driver: double spread). **Sound:** shot, lever down, lever up, round in.
- **Artist:** lever, hammer and round as groups; clips lever, load start, load one, load end.

### 5.12 LAR Grizzly Big Boar

- **Real:** a [13.8 kg single-shot rifle][wiki-bigboar]. Ours: one shot, 4 s to reload, 128 blocks, no loss over distance.
- **Bare:** no scope, bullets only. Items: long scope, gas canisters.
- **Bullet:** 22. Kills a player without diamond in one hit. ×2 against dinosaurs: 4 shots for a T. rex, 1 for a raptor.
- **Costs:** 0.40 s aim, 1.0 s draw, 30 % walk while aimed, 6° hip spread. Everybody within 128 blocks hears it, and the tracer shows where you are.
- **Canisters (the film gun):** in The Lost World the hunters' Big Boars were [dressed as Lindstradts with twin CO2 tanks][imfdb-tlw]~. With canisters, the mode key goes bullet → **heavy dart**:
  - 2 darts of sleep in one hit, 80 blocks, heard at 16. Uses 2 darts.
  - Gas: a shot uses 25 %. It fills by 5 % a second. Under 50 % the dart flies 40 % less far.
  - Still works when the server switches lethal guns off. Then the gun fires darts only.
  - Against a T. rex: 2 shots, not 3. A second heavy dart is too much for a raptor.
- **Third person:** crossbow hold; smoke at the muzzle for 1 s after a bullet, none after a dart. **Vehicle:** passengers and the driver, only when the car stands still.
- **Sound:** very deep shot, bolt, heavy casing; dart: hiss and thump.
- **Artist:** bolt and round as groups; bolt-and-load clip. A small gauge on a tank would be nice; the HUD has it anyway.

### 5.13 DRD Tactical Paratus

- **Real:** a [semi-automatic take-down rifle][paratus]. Ours: 20 rounds, 200 a minute, 112 blocks.
- **Bare:** iron sights, tan. Items: holo, long scope, vertical grip or bipod, silencer, laser.
- **Sets it apart:** the only bipod, a ×6 scope, 6 parts and 2 colours. One gun for a guard tower or for a night hunt.
- **Players:** 3 body hits without armour, 5 against netherite. **Giants:** no damage lost, so 27 hits for a T. rex.
- **Bipod:** sneak and stand still, or stand at a block edge. The legs open.
- **Views:** crossbow hold; scope goes to first person. **Vehicle:** passengers and the driver (driver: double spread); the bipod works on a parked car.
- **Sound:** magazine out and in, bolt release, bipod clacks; silenced pair.
- **Artist:** magazine, bolt and both legs as groups; reload and empty reload clips; muzzle point for barrel and silencer.

### 5.14 GE M134

- **Film:** fired from a helicopter mount in [Jurassic World][imfdb-jw]~. So the mounted version is the film one.
- **Bare:** carried by the hand grip, no plate, no mount. Items: mounting rod, shield, and holo or laser.
- **Sets it apart:** the only gun that can hold a place: a wall of fire and a plate in front of you.

| | Carried | Mounted (needs the mounting rod) |
| --- | --- | --- |
| **Spin-up** | 0.75 s. Others use [0.7][drg-mini] and [0.75][tf2-mini] | 0.5 s |
| **Spin-down** | 1.2 s | 1.2 s |
| **Rate** | 2,400 a minute, 2 rounds a tick | Same |
| **Spread** | 4.0°, shrinks to 2.5° in the first second | 1.5° |
| **Recoil** | 0.3° a round, a steady push up | Half |
| **Speed** | 50 % while held up, 40 % with shield. No sprint, no jump. [Team Fortress 2: 47 %][tf2-mini] | Stands still |
| **Heat** | Full after 8 s of fire ([9.5 in Deep Rock][drg-mini]). Cools 20 % a second after 0.5 s. Full heat locks the gun for 5 s | Same |
| **Box** | 500 rounds = 12.5 s of fire. New box: 6 s | Same |
| **Turning** | At most 180° a second | At most 120° a second. [Halo's Jeep gun: 100][halo-m41] |
| **Range of turn** | Free | Post: 60° to each side, 20° down to 45° up. Vehicle: all round |
| **Shield** (if fitted) | 40 points | 100 points |

- **Setting it down:** fit the mounting rod, then use the gun on the top of a solid block. Without the rod, a message says what is missing. Takes 1 s. It becomes its own thing in the world with the post, not a block. Use it to take the grips, sneak to let go. Break it by hand to pick it up.
- **Kept when moved:** rounds, heat and parts, in both directions.
- **Destroying it:** a placed M134 has 60 health. Fire, rockets and dinosaurs hurt it. At 0 it drops as an item, never lost.
- **Not possible:** two guns in one hand slot, shooting from a car seat with the carried version, silencer.
- **Dinosaurs:** 0.5 damage factor on giants. A T. rex takes 10 s of fire, more than the heat allows: about 12 s with a short pause, 15 s if the gun locks. The noise sends every herd within 128 blocks running.
- **First person:** barrels blur, glow red from 75 % heat; the counter has 3 digits. **Third person:** hip pose; barrels turn, casings fall, plate sparks. Tracer every 3rd round.
- **Real guns** fire [2,000 to 6,000 a minute][wiki-m134].
- **Sound:** spin-up, spin loop, fire loop, tail, spin-down, overheat hiss, box swap, post clunk.
- **Artist:** barrels are ready. Needed: belt, box, a heat texture, the post and clamp check, box-swap clip. Spin-up and aiming are code.

### 5.15 Saab Bofors AT4

- **Real:** one shot, then you [throw the tube away][wiki-at4]; the rocket flies at 290 m/s. Ours: 50 blocks a second, so players can see it and step aside.
- **Damage:** 60 on a direct hit; Prot IV netherite survives at full health, everything else dies. Blast 16 → 0 over 5 blocks. Fences: 2.7.
- **Arms after 10 blocks**, as the [real one][at4-fm]. Before that it only hits for 6.
- **Costs:** 0.45 s aim, 1.4 s draw, 30 % walk, back blast 3 blocks behind you.
- **Bare:** iron sights. Items: night-vision scope, laser. Both come back when the tube is thrown away.
- **Sets it apart:** the only thing that opens stone and stops a T. rex in 2 shots.
- **Film:** search summaries place it in [Jurassic World][imfdb-jw]~. Not confirmed.
- **Views:** tube on the shoulder in both; rocket with smoke trail; the empty tube falls to the ground for 5 s.
- **Vehicle:** never from a seat. Only while you stand on the truck's deck or in an open Jeep's rear.
- **Sound:** pin, lever, blast, rocket loop, explosion near and far.
- **Artist:** pins, sight covers and rocket as groups; clips shoulder, fire, throw away.

---

## 6. Dinosaurs and the park

### 6.1 Sleep and overdose

**Found**

- ARK's sleep meter [fills with each dart and drains][ark-torp]. In Jurassic World Evolution small dinosaurs need [1 to 2 darts, large ones 3 to 4][jwe-tranq].
- Real darted animals droop, sway, and [may run far before they fall][cornell].
- We found no game with a clear overdose. The Lost World draft has one: ["sedated two hadrosaurs right into a coma"][tlw-draft]. So the warning must be strong.

**PROPOSED.** One dart = 100 points. Need = 4.5 × the square root of the adult mass in kg (calc from the species files).

| | Velociraptor | Dilophosaurus | Gallimimus | T. rex | Triceratops | Brachiosaurus |
| --- | --- | --- | --- | --- | --- | --- |
| **Need (points)** | 93 | 90 | 110 | 278 | 375 | 1,069 |
| **Darts to sleep** | 1 | 1 | 2 | 3 | 4 | 11 |
| **Danger line (points)** | 200 | 200 | 300 | 400 | 500 | 1,389 |
| **Safe darts at once** | 2 | 2 | 3 | 4 | 5 | 13 |
| **The next one costs** | About half its health | About half | About 45 % | About 18 % | About 13 % | Almost nothing |
| **Asleep in the open** | 3 min | 3 min | 3 min | 5 min | 5 min | 5 min |

| Stage | Meter | What you see |
| --- | --- | --- |
| **Hit** | Any | Flinch, dart in the skin |
| **Drowsy** | From half | Walks at 60 %, sways, head low, stops hunting |
| **Falls** | Full | Down after 1 to 3 s (Lindstradt: 1 s), then the sleep pose |
| **Asleep** | Counts down | Bar shows the time to wake. A last-10-seconds sound |
| **Danger zone** | Above the line: the darts it needs plus one spare, or need × 1.3 if that is more | Red hatched end of the bar, slow rattling breath, loses 1 % health a second until the bar is back under the line |

- **Awake:** the bar drains 2 % of the need a second, starting 6 s after the last dart. Above the danger line it always drains at this rate.
- **Asleep:** the bar runs from full to empty over the sleep time. A new dart while asleep adds time and is safe once the bar has dropped enough. The bar shows this before you shoot (11.4).
- Young animals use their own mass, so one dart can be too much for a baby.
- **Deep Sleep** raises the dose of each dart, not the line. So it can cost the spare dart:

| Darts to sleep / safe darts | Velociraptor, Dilophosaurus | Gallimimus | T. rex | Triceratops | Brachiosaurus |
| --- | --- | --- | --- | --- | --- |
| Plain (100 points) | 1 / 2 | 2 / 3 | 3 / 4 | 4 / 5 | 11 / 13 |
| Deep Sleep I (115) | 1 / 1 | 1 / 2 | 3 / 3 | 4 / 4 | 10 / 12 |
| Deep Sleep II (130) | 1 / 1 | 1 / 2 | 3 / 3 | 3 / 3 | 9 / 10 |
| Deep Sleep III (140) | 1 / 1 | 1 / 2 | 2 / 2 | 3 / 3 | 8 / 9 |
| Heavy dart, Big Boar (200) | 1 / 1 | 1 / 1 | 2 / 2 | 2 / 2 | 6 / 6 |

- Half doses do not exist. Two keepers must talk to each other.
- The dart never damages. The overdose has its own damage type, `projectnublar:overdose`, credited to the last shooter.
- In a cage: F4.5's rule stays: it sleeps until released.

### 6.2 Stuns and nets

**Found:** Monster Hunter traps hold for less time at each use, [down to a floor][mhw-trap]~. ARK nets hold small animals for a minute [but not a Rex][ark-net]. Deep Rock's stuns last [×0.8 on big enemies and not at all on bosses][drg-praet].

| PROPOSED | Raptor, Dilophosaurus, Gallimimus | T. rex, Triceratops | Brachiosaurus | Player |
| --- | --- | --- | --- | --- |
| **Net** | 12 s, held | 5 s, slowed 50 %, no charge | 3 s, slowed 30 % | 3 s |
| **Taser, rod, 40 mm stun** | 4 s | 2 s | 1.5 s | 1.5 s |

### 6.3 Repeats

- The same animal again within 60 s: 100 %, 70 %, 45 %, 25 % of the time. Never under 1 s. Nets and stuns share the count.
- Players: after a stun or net, 5 s without another one.

### 6.4 What dinosaurs hear

The plan has hearing ranges for steps, voices and roars (D716), multiplied by each species' hearing factor. Nothing of it is built yet. Guns add five new sound types.

| PROPOSED type | Guns | Awake | While it runs | Asleep |
| --- | --- | --- | --- | --- |
| Quiet | DAN-Inject, Lindstradt, Big Boar dart, taser, rod, pulse emitter | 16 | 6 | 5 |
| Silenced | M16A2, SG 552 or Paratus with silencer, net gun | 32 | 13 | 11 |
| Light | Flare gun, 40 mm launch | 64 (as a roar) | 26 | 21 |
| Loud | SPAS-12, UTS-15, M16A2, SG 552, Marlin | 96 | 38 | 32 |
| Heavy | Paratus, Big Boar bullet, M134, AT4, explosions | 128 (the plan's maximum) | 51 | 42 |

- For scale: [TACZ uses 64, and 16 with a silencer][tacz-guncfg].
- One noise for each shooter each second, however fast he fires.
- Also a small noise where the bullet lands (18 blocks), so a silent miss still warns.

### 6.5 What each kind does (PROPOSED)

Groups come from the species files (`flee_or_stand`, mass).

| Event | Raptor, Dilophosaurus | T. rex | Gallimimus | Triceratops | Brachiosaurus |
| --- | --- | --- | --- | --- | --- |
| **Shot far away** | Pack looks | Looks, sniffs | Herd stops, looks | Looks | Lifts its head for heavy shots |
| **Shot nearby** | Steps back | Faces you, warns | Whole herd runs one way | Bunch up, face you | Looks |
| **Shooting goes on** | Pack leaves, unless it hunts or has young | Comes to look, then warns | Keeps running | Warns, charges if close | Walks away |
| **Quiet or silenced shot** | Looks | Looks | Looks; runs if within 16 | Looks | Nothing |
| **Bullet passes within 2 blocks** | As a near shot | As a near shot | Runs | Bunch up | Looks |
| **Hit** | Attacks or retreats, by health | Turns on the shooter | Runs, herd too | Charges if you are near | Turns, stomps if you are in reach |
| **Hard hit, or under 30 % health** | Retreats | Limps away | Runs | Retreats, unless it guards young | Walks off |
| **Hit by an unseen shooter** | Runs away from the shot | Searches that way, 16 blocks | Runs | Faces that way | Bunch up |
| **Dart** | Flinches; reacts only if it sees you | Same | This one runs a little | Same | Same |
| **After a stun or net** | Flees | Warns, then attacks | Flees | Charges | Moves off |
| **Flare** | Stays 12 blocks away | **Goes to it for 10 s, even if you hold it** | Stays 16 blocks away | Faces it | Ignores it |
| **Flashlight in the eyes at night** | Warns at once | Comes to look | Freezes 1 s, then flees | Warns | Looks away |
| **Laser dot, painted mark, pulse** | Nothing special | Nothing special | Nothing special | Nothing special | Nothing special |
| **Explosion within 32** | Retreats | Faces it, retreats if within 16 | Runs | Faces it, retreats if within 16 | Walks off |

- We found no study of very large animals that hear gunfire. The flare lure is the film's idea, not biology.
- An animal that was never hurt gets used to far shots after 3 fights in a day.
- Young, eggs, cornered animals and burning animals keep their own rules, which win.

**What exists today:** dinosaurs have no hearing, no revenge on a shooter and no herd alarm.

| Part of this table | Needs |
| --- | --- |
| Run when hit, look when shot at | Nothing. F4.7 can add it as a simple stand-in |
| Hearing, going to look | F2.21 |
| Herd runs, bunching | F2.18 |
| Sleep, cage | F4.5 |
| Head, neck and tail hits | F2.6 |
| Fear of a place where it was shot | F2.12 |
| Answer to the pulse emitter (4.7) | An Indoraptor species. No package plans one today |

### 6.6 The park loop with guns

| Situation | Tools | What happens |
| --- | --- | --- |
| **Moving an animal** | Dart gun, cage, truck | One dart for a raptor, cage over it, truck flatbed, drive (F4.3, F4.5) |
| **Darting from a Jeep** | Front passenger with the DAN-Inject and its double or long barrel | Driver keeps 20 blocks beside the animal. The passenger leads a little: the dart needs 8 ticks for 20 blocks with the double barrel (calc). The bare gun reaches only 20 blocks, so it wants 10 to 15 |
| **Breakout, small** | Rod or taser, then net or dart | 4 s of stun is time for one dart. The taser round flies, so lead a running raptor a little |
| **Breakout, T. rex** | Flare, then 3 darts | The flare gives 10 s. One keeper needs 8 s for three darts, plus the fall |
| **Breakout, last resort** | Marlin, Big Boar, AT4 | The animal and its genes are lost |
| **Stray fire** | - | A cut wire is a new breakout |

- **Cost of a mistake:** a dead T. rex costs a new egg. An overdose is the same loss, only slower.

---

## 7. PvP and player-run play

F4.7 ships no match tools (lead decision): no teams screen, no buy menu, no rounds. Vanilla commands and other mods do that. Our job is to make every gun state reachable by a command.

**Found:** what owners of gun servers ask for most: guns that also work [after relogging and on proxies][tacz-228], less damage by pack or by server, [control over how guns are obtained][cgm-issues], control of block damage, no copied ammo, and [no effect of ping on the fire rate][tacz-203].

### 7.1 What a server or map maker gets (PROPOSED)

| Need | How |
| --- | --- |
| **Give a ready kit** | One item id per gun. Parts, rounds, fire mode, heat, grenade load, wear and enchantments are item components. `/give`, `/item replace` and loot tables can set all of them. **A plain `/give` hands out a bare, empty gun.** A kit names its parts, for example `/give @p projectnublar:paratus[projectnublar:sight="projectnublar:long_scope",projectnublar:muzzle="projectnublar:silencer"]` (names PROPOSED) |
| **Lock a kit** | `part_swap` off: players keep the parts that the kit came with |
| **Ban a gun, part or ammo** | Tags `projectnublar:disabled/guns`, `disabled/parts`, `disabled/ammo`. A banned gun stays in the inventory but does not fire, and says why |
| **Change numbers** | One datapack file per gun: damage, armour shares, rate, range, spread, recoil, reload, dinosaur factors. `/reload` is enough |
| **Presets** | `standard`, `level`, `match`, `flat`, `fast`, `vanilla_armour` (2.1). One setting. **Match** = Level armour rule, no gun enchantments, no wear |
| **Class limits** | Item tags: `guns/sleep`, `guns/capture`, `guns/lethal`, `guns/shotguns`, `guns/heavy` |
| **Who killed whom** | Every bullet, blast and overdose names the shooter. Death messages name the gun |
| **Scores** | Vanilla kill counts and teams work. Own statistics: shots, hits, headshots, darts, animals put to sleep |
| **Datapack events** | Advancement triggers `gun_fired`, `gun_hit`, `gun_kill`, `animal_sedated`, `animal_overdosed`, with the gun, part, distance and headshot as conditions |
| **Damage types** | `bullet`, `pellets`, `heavy_bullet`, `rocket`, `grenade`, `taser`, `overdose`, `flare` |
| **Friendly fire** | Vanilla team rule. Extra switch: bullets pass through team mates |

### 7.2 Server switches (PROPOSED)

| Switch | Values (default first) |
| --- | --- |
| `lethal_guns` | on, off. Off: lethal guns do not fire. The items stay |
| `pvp_guns` | on, off (then guns ignore players) |
| `damage_preset` | standard, level, match, flat, fast, vanilla_armour |
| `gun_enchantments` | all, no_damage, off |
| `enchantment_damage_cap` | 20 % players, 45 % dinosaurs |
| `gun_wear` | on, off (then worn guns shoot like new) |
| `gun_jams` | on, off (then a gun at zero does not jam, but still spreads) |
| `part_swap` | anywhere, smithing table only, off |
| `break_blocks` | all, fragile, off |
| `break_fences` | on, off |
| `explosions_break_blocks` | on, off |
| `view_rule` | any, no_shoulder, first_person_aim, first_person_only |
| `third_person_in_vehicles` | on, off |
| `driver_guns` | all, one_handed, none |
| `mounted_guns_on_vehicles` | on, off |
| `timed_reload` | off, on |
| `overdose` | on, off (then the danger zone does nothing) |
| `dinosaur_gun_reactions` | on, off (for arenas) |
| `sleep_darts_affect_players` | on, off |
| `pulse_marks_players` | on, off (matters once an animal answers the pulse) |
| `infinite_ammo` | off, on |
| `hud_feedback` | hit marks, kill marks and animal bars, each on or off |

### 7.3 Modes this makes possible without match tools

| Mode | With |
| --- | --- |
| **Team fight, free for all** | `/give` kits, teams, scoreboard, `match`, `fast` or `flat` |
| **Gun game** | Advancement trigger `gun_kill` gives the next gun |
| **Snipers only** | Ban tags |
| **Rangers against dinosaurs** | Sleep tools only, `animal_sedated` counts |
| **Capture the raptor** | Net, dart, cage, truck |
| **Survivors on a closed island** | Lethal off, flare and rod |

**Fair play rules in the code**

- The server owns ammo, timers, damage and parts. The client only sends keys and look direction.
- At most one shot message per tick and player. Others are dropped.
- Test for copied items: swap by number key, drop, death, full inventory, sorting mod during a reload.
- **In normal Minecraft:** a map maker builds an arena in one evening. **In the park:** the owner decides if visitors may bring guns.

---

## 8. Vehicles

### 8.1 What works today, and what guns need

| Topic | Today | Needed |
| --- | --- | --- |
| **Using items from a seat** | Riders, driver included, may use bows, food and other items (D1157) | Guns fire on the attack key, which vehicles must let through |
| **Hands** | `RiderPose.handsAreFree` lifts the hands off the wheel for some items | Add guns |
| **Chase camera** | `VehicleView` | Crosshair from its line; shoulder camera while aiming |
| **Own car in the way** | A vehicle has up to 14 hit boxes | Shots skip the shooter's own vehicle, by one identity check |
| **Bullets and other cars** | Arrows pass through | Bullets do the same. Damage to vehicles is postponed (D206) |
| **Keys** | R is the winch | With a gun in hand, R reloads. Empty-handed it is the winch |

### 8.2 Who may shoot what

**Found**

- GTA: drivers use [pistols; passengers on a truck bed use rifles][gta-driveby].
- PUBG: drivers have [sidearms only][pubg-92]~, and shooting from a car has [10 % more recoil][pubg-112]~.
- Battlefield 6: passengers use [their own weapons][bf6-vehicles].

**PROPOSED**

| Seat | Default | Extra spread |
| --- | --- | --- |
| **Driver** | All guns that work from a seat (not the carried M134 and AT4, which no seat allows) | ×2 while driving |
| **Jeep front passenger** | Same. Best seat for darts | ×1 parked, up to ×1.5 at full speed |
| **Jeep rear** | Same | Same |
| **Truck cab** | Same, only out of the own side window: 20° to 160° | Same |
| **Standing on the truck's deck or in an open rear** | Everything, also the M134 and AT4 | As walking |

- Lead decision 2026-12-25: the driver may fire any gun he can hold, less accurately. D1157 stays as it is. A server can narrow it: `driver_guns` = all (default), one_handed (flare gun and rod), none.
- Recoil from a seat +10 %. A bump, jump or crash adds spread for half a second.
- Darts, taser rounds and nets do not take over the speed of the car, so the crosshair stays true. With it, a dart fired sideways at full speed would miss by 25° (calc).
- A barrel inside a neighbour does not fire: the first 1 block of the ray ignores riders of the same car, and the gun is held out of the window.
- Changing seats or climbing out: 0.5 s before the gun is ready.

### 8.3 The mounted M134

| Vehicle | Where | Art |
| --- | --- | --- |
| **Jeep with roll bar** | Rear crossbar, about 2.65 blocks high | None, if the existing `mountedRod` fits. Artist checks it |
| **Open Jeep** | A post behind the front seats | Post |
| **Jeep with soft top** | Not possible | - |
| **FMTV truck** | Post on the deck behind the cab | Post |
| **Explorer** | Not possible. It is the tour car | - |

- **Fit it:** the gun needs the mounting rod. Use the M134 on the mount point of a parked car. The wrench takes it off again, with its parts, rounds and heat.
- **Man it:** a rider in the rear presses the seat key (Z) again to stand up to the gun. Both rear seats then count as taken.
- **Turn:** all round, 20° down to 45° up, 120° a second. It holds fire while the line crosses someone in the same car, and the crosshair shows a cross.
- **Shield:** if fitted, as in 4.3, with 100 points. The gunner's legs, sides and back are open. That matters, because our vehicles cannot be destroyed.
- **Ammo:** its own box of 500. In the truck it also takes rounds from the goods slots.
- **Camera:** first person looks along the barrels, through the gap over the shield. In F5 the chase camera moves up by 0.8 blocks.
- **A gun that nobody mans costs nothing.** It is a saved item and a still model.

### 8.4 PvP fairness on wheels

- The mounted gun can be switched off by the server.
- No shots while the car goes through a portal.
- Gun kills go to the gunner, ram kills to the driver.
- **In normal Minecraft:** a Jeep with a gunner is strong in the open and blind in a forest. **In the park:** the driver keeps beside the herd, the passenger darts, the gunner stays the last resort.

---

## 9. NPCs with guns

The plan has no armed staff or hunters. It has Paleo-Illagers at dig sites (F4.2). Mods like [Recruits use Boomsticks][recruits] show that players want armed NPCs.

| Step | What | Needs | When |
| --- | --- | --- | --- |
| **0** | The gun code accepts any living shooter, not only players. A tag `projectnublar:gun_users` lists who may use guns | Nothing | **In F4.7** |
| **1** | **Paleo-Illager marksman:** some of the dig-site pillagers carry an SG 552 or Marlin | F4.2; step 0 | With F4.2 or after |
| **2** | Park staff who dart loose animals | Alarm, orders, owner, claims. None is planned | A new package, if wanted |
| **3** | Hunters and poachers | Spawn rules, sides, loot | Same |

**Step 1 values (PROPOSED)**

| Rule | Value |
| --- | --- |
| Sees you before the first shot | 1 s |
| Warning: gun up, click, glint | 0.75 s |
| First burst | Aimed beside you |
| Then | 3 rounds, pause 1.5 to 2.5 s, reload every third burst |
| Damage | Half |
| Range | 32 blocks |
| Friends in front | Does not shoot. [Guard Villagers][guardv] does the same |
| Pose | Vanilla crossbow hold, so no clip |

- Its gun is bare, unless a datapack gives it parts. It does not wear or jam.
- A dinosaur that an NPC shoots reacts to the NPC. This needs D706 to count armed NPCs as attackers.
- Never more than 4 armed NPCs with a sight test in one tick.

---

## 10. Items, and what the supply package must decide

Lead decision 2026-12-25: F4.7 has **no** crafting recipes, costs, trades, loot or unlock rules for guns, ammo or parts.

**In F4.7**

- 15 guns, 8 ammo items (the 40 mm with 3 loads), 21 parts exist as items. Paint uses vanilla dyes.
- Operators and map makers give them by command, bare, fitted, loaded, worn or enchanted. The creative tab has each gun bare, each gun fitted as in the artist's file, each part, each ammo and load.
- Fitting parts (4.4), repair and enchanting (2.12, 2.13) work, because they act on a gun that a player already has.
- **The DAN-Inject and its dart too** (lead decision 2026-12-25): F4.5 ships both with no recipe, like the other guns. The seven cages keep their recipe rows in F4.5.
- **Consequence:** until the supply package is built, survival players cannot get a gun. They also cannot play the loop of dart, cage and flatbed (F4.5, F4.6), unless somebody gives them the dart gun and darts by command. A dinosaur on a lead, or one that follows food, still walks into a cage awake (D788, D730).
- **Lethal guns off:** lethal guns do not fire and say why. Nothing is deleted, so a server can switch back.

**Proposed new package: "Gun supply"** (number to be given by the lead)

| It must decide | What our research found |
| --- | --- |
| **The way:** craft, buy, find, or a mix | A park-paced craft route fits the plan best: tools with the first fence, field guns with the first hatch, security guns with the first adult. A villager and dig-site chests work as extras |
| **Price level** | MrCrayfish asks [14 to 44 iron][cgm-recipes] a gun, TACZ [36 to 320][tacz-recipes]. Our first laboratory is worth about 66 iron (calc). MrCrayfish is the closer scale |
| **Ammo price** | TACZ spends 0.07 gunpowder a rifle round, MrCrayfish 0.016 ([same][tacz-recipes] [files][cgm-recipes]) |
| **Plan rules** | "Vanilla ingredients only", "no ingredient only from loot or trades", netherite only in the tank (`engineering-backlog.md:11789-11826`) |
| **Dart gun and dart** | Moved here from F4.5. The plan has no grid for them yet. They need nothing from F4.7, so this package could ship them first and open the cage loop early |
| **Parts** | 21 items. A bought gun is bare, so parts are a second goal for the player. Price by strength. The pulse emitter should not be sold before an animal answers it |
| **Price of the first sight** | Seven guns that take a sight have none when bare. Five of them take the holo, so a cheap holo keeps a first gun pleasant |
| **AT4 and 40 mm** | One-shot items: price per shot, not per gun |
| **Enchanted books** | The enchanting table gives them already. Open is which ones villagers, chests and fishing may also give. Three vanilla tags decide it: `tradeable`, `on_random_loot`, `on_traded_equipment` |
| **NPC drops** | What an armed Paleo-Illager leaves behind |
| **Lethal switch** | Whether it also hides the ways to obtain lethal guns |
| **Order** | It should follow F4.7 closely, or guns stay a command feature |

- The full findings are in `research_notes/Gun research round three for F4.7/getting_guns_ammo_attachments.md`.

---

## 11. HUD

### 11.1 Layout (PROPOSED, in GUI pixels; H = screen height)

| Element | Place and size | Shown |
| --- | --- | --- |
| **Gun panel** | Lower right, at most 90 × 24, 9 from the edge, bottom at H − 26. Icon, `24 / 120`, mode, part in use | Gun in hand |
| **The same in a vehicle** | Moves up to H − 126, above the key list and the speed disc | Riding |
| **Heat and spin bar** | 60 × 4, above the panel | M134 |
| **Shield bar** | 60 × 2, above the heat bar | M134 with the shield item fitted |
| **Gas gauge** | 4 small blocks beside the count | Big Boar with canisters |
| **Reload bar** | 60 × 4, 14 under the crosshair | Reloading |
| **Wrench** | 9 × 9, in the panel | Gun under 10 % durability; red and crossed at zero. The vanilla bar on the item shows the rest |
| **Jam line** | One line of text under the crosshair, in place of the reload bar: "Jammed" and the player's own reload key. Then the bar fills while the jam is cleared | Gun jammed |
| **Pulse mark** | Four corner brackets around the painted target; a 9 × 9 ring beside the crosshair until the next pulse | SG 552 with side laser and pulse emitter |
| **Animal bar** | 60 × 4, over the animal | Dart gun, net or taser in hand, animal within 48 blocks |

- Only 93 pixels are free beside the hotbar at GUI width 426 (calc), and vanilla subtitles use that corner. So the panel moves up when subtitles are on, and can be moved or scaled up to 200 %.
- Built like our vehicle HUD: one layer on both loaders, hidden with F1. That also keeps HUD mods working.

### 11.2 Counter on the gun

- Two bright digits on the model (three for the M134), first person only. They blink under 25 %. `--` when empty. They flicker while the gun is jammed.
- Precedent: Halo's [MA5B rifle][halo-ma5b]. A study found that players [like ammo shown on the gun][peacocke].
- Scopes: the count stands inside the scope picture. F5, shoulder camera, vehicles: the HUD has it.
- Needs a flat spot on each model. The artist picks it. Without one, that gun uses only the HUD.

### 11.3 Crosshairs

| Class | Shape | What moves |
| --- | --- | --- |
| Rifles, M134 | Dot and 4 lines | Lines show the real spread |
| Shotguns | Circle | Circle = where the pellets go |
| Dart, Lindstradt, Big Boar dart | Dot and 3 small marks below | One mark for each third of the range |
| Net | Wide brackets | Turn solid in range |
| Taser | Dot with two prongs and one small mark below | Prongs turn solid in range; the mark shows the drop at 16 blocks |
| Rod | Dot with two prongs | Turn solid in range |
| Flare, 40 mm, AT4 | Dot and a drop ladder | 25-block steps |
| Big Boar from the hip | Four far corners | - |

- **First person, aimed:** the sight replaces it. **F5 from behind:** always drawn, at the centre. **Front view:** none.
- **Shoulder camera:** centre, and a hollow mark where cover stops the shot. Hidden within 8 pixels of the crosshair, as [Shoulder Surfing][ssr-cross] does.
- Vanilla's crosshair is hidden while a gun is up.

### 11.4 Hit marks and the animal bar

| Event | Mark (12 × 12) | Time | Sound |
| --- | --- | --- | --- |
| Hit | White X | 0.25 s | Tick |
| Headshot | Gold X with a dot | 0.25 s | Higher tick |
| Kill | Red X, larger | 0.4 s | Low thud |
| Shield stopped it | Grey shield | 0.25 s | Clank |
| No effect | Open circle | 0.25 s | None |
| Dart in | Blue ring | 0.4 s | Soft pop |
| Taser round in | Blue ring with two prongs | 0.4 s | Short crackle |

- Times: [TACZ 0.3 s][tacz-cross]; [Superb Warfare 0.25 s, kill 0.4 s][sbw-cross].
- **Animal bar:** dark plate behind it, because light colours vanish against the sky.
  - Blue fill = sleep. A notch = asleep. A **hatched red end with the word OVERDOSE** = danger.
  - A pale block shows where your next dart would put it. So you see the danger before you shoot.
  - Asleep: the same bar counts down in minutes and seconds.
- No player health bars and no damage numbers. No kill list: vanilla's chat message names the gun.

### 11.5 Reload bar with timed press

- Grey bar fills left to right. The zone is a white block with a frame; it starts at 55 % and lasts 0.25 s. Good press: the bar turns green with a click. Miss: it shakes and turns grey-red with a clunk.
- Without the server switch there is no zone.

### 11.6 Accessibility

| Setting | Values |
| --- | --- |
| Aim, sneak-bipod | Hold or toggle |
| Fire | Hold or toggle for automatics |
| Panel | Place, scale 100 to 200 %, dark background strength |
| Crosshair | Colour, size, outline, dot only |
| Marks | On or off, sound volume |
| Shake, muzzle flash, glare | 0 to 100 %. Also follow vanilla's screen-effect, damage-tilt and flash settings |
| Reduced motion | No blinking, no shake, still marks |

- Every state has a shape or a word, never only a colour. Text at least [18 pixels at 1080p][xag-101]. Contrast at least [4.5 to 1][xag-102].
- All guns together flash at most [3 times a second over a fifth of the screen][xag-118]. Automatics therefore use a small flash with steady brightness.
- Every gun sound has a subtitle.

---

## 12. Effects, animation and sound

### 12.1 Effects: cheapest way, with times

| Effect | Found | PROPOSED | Cheapest way |
| --- | --- | --- | --- |
| **Muzzle flash** | [0.02 s Quake III][q3-local], [0.1 s Valve][sdk-fx], [1 to 2 frames][rtvfx] | 0.04 s, at least one frame; 4 shapes, random turn | One flat bright quad at the muzzle point |
| **Tracer** | [Every 3rd round in CS2][cs2-vdata] | Every 3rd; heavy guns every one; faint for the shooter | One stretched quad, at most 64 on screen |
| **Casing** | [2.5 s][q3-local], [1 to 1.5 s][tacz-shell] | 1.5 s; own gun only, within 16 blocks for others | One particle |
| **Bullet hole** | TACZ keeps them [20 to 30 s][tacz-tree] | 10 s, at most 64 | One quad; none on glass |
| **Block dust** | Vanilla block particles | 3 per hit | Vanilla |
| **Smoke at the muzzle** | [0.5 to 1.0 s][sdk-fx] | 0.6 s, only after 5 fast rounds or a heavy shot | 1 to 3 particles |
| **Taser round** | - | The modelled cartridge with its needles, and a faint blue spark each tick | The model and 1 particle |
| **Taser shock** | Superb Warfare draws [a jagged line][sbw-arc] | As long as the stun: short jagged sparks on the skin beside the stuck round, new shape every 2 ticks. A miss: 3 s of sparks at the block | 3 quads, within 32 blocks |
| **Pulse mark** | - | Four brackets around the target | 4 quads |
| **Net** | - | Opens in 0.2 s, lies on the animal | One textured cross, stretched over the hit box |
| **Flare** | - | 10 s | A bright quad, 1 smoke particle every 4 ticks |
| **Laser** | [One quad][tacz-beam] | 16 beams | One quad |
| **Rocket** | - | Bright tail, smoke puff each tick, 1 s | Particles |
| **Explosion** | - | Flash 0.1 s, one ball 0.4 s, 12 smoke, 12 block bits | Vanilla explosion particles |
| **Barrel heat** | - | From 75 % red | One bright texture over the barrels |
| **Shield spark** | - | 3 sparks | Vanilla particles |
| **Blood** | The plan's wound marks (D794) | Dinosaurs: small puncture. Players: none | Exists in the plan |

- Particles follow vanilla's Particles setting. Nothing that you need to see (tracer, laser, flare, animal bar) is a particle only.
- **When a frame runs late, drop in this order:** muzzle smoke, casings, block dust, bullet holes, tracers of far shooters. Never: flash, own tracer, laser, flare, rocket, taser round.
- No light blocks, no moving light, no shader.

### 12.2 Feel, done in code

| Motion | PROPOSED |
| --- | --- |
| Kick | Part 2.8. Up fast, half back after 0.2 s |
| Gun pushes back | 2 to 6 cm, 0.1 s |
| Shake | Only shotguns, Big Boar, M134, AT4, explosions. Turns the view, never moves it, and fades with the [square of its strength][eiserloh] |
| Explosion shake | 0.8 s, strongest at the start, up to 16 blocks away |
| Sway, bob, landing dip | Code. Follow vanilla's View Bobbing |
| Aim, sprint, wall in front | Code: the gun moves between points that the artist sets |
| Jam | Code: a short jerk, then 10° to the side until it is cleared |

- Hit-stop (a short freeze on impact) is left out: in a shared world it cannot be fair.

### 12.3 Sound

- Each shot is **one** mixed sound, not four layers. Automatics: one loop and one tail. At most 12 gun voices at a time; the nearest win.
- Two versions of each shot: close for the shooter, mono for others. Beyond half the range, a duller far sound.
- Pitch 0.95 to 1.05 (26.2 cuts at 0.5 and 2.0). Sound travels at once; no delay by distance.
- Reload sounds are for others too. They tell an enemy when to come.

### 12.4 What the artist delivers

**All guns**

| Item | Detail |
| --- | --- |
| Export 1 | Vanilla item model of the **bare** gun with its built-in options, and one of each part, in the same place |
| Export 2 | GeckoLib model with every moving piece and every part as its own named group |
| Points | Left hand, right hand, muzzle, casing port, eye point for each sight, digits, third-person hold |
| Clips | Draw, put away, fire. Inspect: nice to have, last |
| Sounds | 3 close shots, 2 for others, draw, put away. Shared: rough metal for a worn gun, jam clunk, dying hiss for air guns, clack when a jam is cleared |
| Sprites | Wrench icon (9 × 9). Ammo: rifle round, heavy round, flare, net, 40 mm (3 loads). Dart, cartridge and shell exist |

**Per gun** (times are targets that fit 2.9; no clip exists today)

| Gun | Split off | Clips (seconds) | Own sounds |
| --- | --- | --- | --- |
| DAN-Inject | Breech, dart, 3 muzzles | Load 4.0, load two 5.0 | Air shot, breech, dart in, dart hit |
| Lindstradt | Bolt, dart (file has one group) | Load 3.0 | Sharp air shot, bolt |
| Net gun | One "net" group: 4 weights and 4 net sheets, 2 of the sheets loose today; trigger | Load 4.0 | Whump, net |
| Taser rifle | Done. Cartridge and needles also as the model of the flying round | Swap 2.6 | Whine, pop, buzz in flight, hit thud, crackle loop, fizz |
| Electric rod | Group 20 boxes: handle, shaft, tip | Jab 0.6 | Hum loop, zap |
| Flare gun | 27 loose boxes: barrel, hammer, trigger, frame. Missing in the file: open bore, flare shell, burning flare | Break open and load 2.5 | Pop, hiss loop |
| SPAS-12 | Pump, shell, both stocks | Pump 0.6; start 0.7, one 0.65, end 0.6 | Pump back, forward, shell ×3 |
| UTS-15 | Pump, shell, switch | Pump 0.6; 0.6, 0.65, 0.6; switch 0.4 | Pump, shell, switch |
| M16A2 | Magazine, handle, launcher tube | Reload 1.9, empty 2.65; launcher 3.0 | Burst, mag out, mag in, handle, thoomp |
| SG 552 | Magazine and bolt done; trigger | Reload 2.1, empty 2.6 | Fire loop, tail, mag out, in, pulse clicks |
| Marlin | Lever, hammer, round | Lever 0.55; 0.6, 0.7, 0.55 | Lever down, up, round in |
| Big Boar | Bolt, round | Load 4.0; dart load 4.0 | Deep shot, bolt, casing, hiss |
| Paratus | Magazine, bolt, 2 legs | Reload 2.4, empty 2.9; bipod 0.4 | Mag, bolt, bipod |
| M134 | Barrels done; belt, box | Box 6.0 | Spin-up, loop, fire loop, tail, spin-down, hiss, box |
| AT4 | Pins, sight covers; rocket done | Shoulder 1.4, fire 0.8, throw 0.7 | Pin, blast, rocket loop, explosion near, far |

**Parts and vehicles**

| Item | Needed |
| --- | --- |
| Every part | Own group, checked against the gun's other parts. The two SPAS-12 stocks and the M16A2 iron sight must come out of the body group |
| Built-in options | Must look right alone: foldable stock, short dart barrel, M134 hand grip, iron sights. Five of them are switched off in the files today: short barrel, hand grip, the iron sights of the Paratus and the AT4, and the SG 552's normal magazine |
| 21 part icons | Drawn by the game from the part's own model. Artist checks each at 16 pixels and sets the view. A sprite only where that fails |
| Sights | Eye point, bright reticle. Scope pictures: agents can draw them from the 7 shared textures |
| Silencer, long barrels, launcher | Own muzzle point |
| Shield | Nothing more. Clang sound |
| Ammo holder | Each round a group, so they can vanish |
| M134 post for the ground, the open Jeep and the truck | One small model |
| M134 on the roll bar | Check that `mountedRod`, the mounting rod item, fits |
| Tranquilised pose for five species | On the art list already |

- The TACZ gun pack is [CC BY-NC-ND][tacz-tree]: we look at it, we take nothing from it.

---

## 13. Compatibility

**Who does what:** D589 says feature packages start no compatibility work, and the test runs belong to BH.2. So F4.7 follows the rules in 13.1 in its own code. Hooks and runs for other mods are listed as BH.2 (13.5).

### 13.1 Rules that the gun code follows

1. **Vanilla drawing only:** vanilla render types, no OpenGL calls, no own shader, no stencil. Works with Sodium, Iris and Vulkan.
2. **The gun is a normal held item.** No own player model, no cancelled hand drawing, no separate layer.
3. **Turn arms, never move them,** and stop while another mod animates the player.
4. **Vanilla poses first.** Unknown pose names look like empty hands to some mods.
5. **All state in item components.** Graves, backpacks, sorters and `/give` keep the gun complete. The durability bar shows wear, never rounds.
6. **No attack damage on guns.** Better Combat gives melee moves to items that have it and whose name contains words like ["rod" or "staff"][bettercombat].
7. **Flying things extend vanilla throwables.** ServerCore [skips far entities, but not those][servercore].
8. **Damage goes through vanilla,** with damage types and tags, so armour and protection mods see it.
9. **Block breaking fires the loader's break event,** so claim mods can say no.
10. **Plain key bindings.** Then controller mods find them, and players can change all of them.
11. **HUD through the loader's layer list,** hidden with F1.
12. **Field of view is multiplied,** never replaced, so zoom mods still work.
13. **Every shot, reload and flash starts from a server message,** never only from the local key. So replay mods record it.
14. **Particles never change the world** and share no lists, for mods that run them on other threads.

### 13.2 Player animation, camera and player-model mods

Downloads: Modrinth, read 2026-12-25. "Built in" = done by the rules above. Nothing was run in the game.

| Mod | Downloads | On 26.2 | What happens | What we do |
| --- | --- | --- | --- | --- |
| [Not Enough Animations][nea] | 99.3M | Yes | Changes how held items look in F5 | Crossbow hold: it knows it as two-handed. Built in |
| 3D Skin Layers | 89.4M | Yes | Thicker sleeves | Vanilla arm drawing. Built in |
| Zoomify | 77.0M | Yes | Extra zoom | FOV is multiplied. Built in |
| Capes, Wavey Capes | 25.7M, 20.2M | Yes (Capes: Fabric) | Follow the body | Nothing needed |
| Freecam | 24.6M | Yes | Camera leaves the player | Shoulder camera and crosshair step aside. Built in |
| Better Third Person | 23.4M | **No** | - | On the step-aside list, for later |
| ReplayMod | 20.0M | Yes, Fabric | Plays messages back | Rule 13. Test in BH.2 |
| [Better Combat][bettercombat] | 18.2M | Yes | Melee moves by item name | Rule 6. Electric rod gets an explicit data file (BH.2) |
| Yes Steve Model | 17.3M | **No** (26.1.2) | Replaces the player | Cannot promise |
| [First-person Model][fpm] | 15.5M | Yes | Shows your body in first person, so the gun would appear twice | Its own switch: while a gun is held, show normal hands. Small optional hook, BH.2 |
| [Shoulder Surfing][ssr] | 13.6M here, [65.6M on CurseForge][ssr-cf]~ | Yes | Own shoulder camera and crosshair | Ours is off. A small plugin tells it that guns are aiming items. BH.2 |
| Just Zoom, Ok Zoomer | 11.2M, 5.4M | Yes | Zoom | As Zoomify |
| Emotecraft | 8.4M | Yes, beta | Emotes move the arms | Emote wins; no shooting during one |
| Punchy | 8.3M | Yes | First-person hand motion | Source not read. Test |
| Crawl, Combat Roll | 8.2M, 7.2M | Yes | New body poses; Combat Roll uses the R key | Vanilla pose while crawling. Key clash shows in the controls screen |
| Camera Overhaul | 7.1M | Yes | Tilts the camera | Ours adds to it and keeps its tilt |
| Hold My Items | 6.4M | Yes | New first-person item motion | Source not read. Test |
| Female Gender | 4.2M | Yes | Extra body shape | Nothing needed |
| Epic Fight | 4.1M | **No** (1.21.1) | Replaces fighting | Cannot promise |
| [Player Animation Library][pal] | 3.9M | Yes, beta | Base for many animation mods; writes the arms after us | It wins while it plays. Built in |
| ParCool | 3.6M | **No** | - | Cannot promise |
| [Customizable Player Models][cpm] | 3.4M | Yes | Copies poses by vanilla name | Crossbow hold works. Our 3 own poses show plain arms |
| Better Animations Collection | 3.3M | Yes | Smoother walking | Test |
| [Leawind's Third Person][leawind] | 3.2M | Yes, beta | Own aim camera | Ours is off. Its settings list which items aim: we document ours |
| Figura | 1.9M | **No** | - | Cannot promise |
| Real Camera | 0.67M | Yes, beta | Camera on the model's head | Test. TACZ guns [vanish with it][tacz-230] until a setting is changed |
| Essential | 51.7M | Yes | Cosmetics, friends' worlds | Closed source. Test |
| Fresh Animations with EMF | 112.2M (EMF) | Yes | New animal and player models from packs | Player packs may move the arms away from the gun |

**Known failures of other gun mods, and our answer**

| Failure | Answer |
| --- | --- |
| Gun floats beside an animated arm | Rule 2 |
| Two guns with First-person Model ([TACZ 386][tacz-386]) | Its switch |
| Crosshair and impact differ in third person ([TACZ 114][tacz-114]) | Player is turned to the target; one ray |
| Crash after a camera mod's update ([TACZ 708][tacz-708]) | No hard link to any mod. Hooks fail quietly |
| Arms twist in swimming | Vanilla pose there |

### 13.3 Other popular mods

| Tier | Mods | Promise |
| --- | --- | --- |
| **1. Must work** | Sodium (269.8M), Iris on OpenGL (205.8M), Entity Culling (203.6M), FerriteCore (178.4M), Lithium (155.0M), ImmediatelyFast (147.9M), JEI (90.5M), Mouse Tweaks (68.7M), Controlling (45.4M), Inventory Profiles Next (43.9M), Open Parties and Claims (25.0M) | Tested in BH.2, faults fixed |
| **2. Best effort** | Xaero's Minimap, Entity Texture and Model Features, Sodium Extra, Simple Voice Chat, MoreCulling, Jade, LambDynamicLights, Sound Physics Remastered, BadOptimizations, C2ME, Distant Horizons, Curios, Trinkets Updated, Carry On, REI, Controlify, Traveler's and Sophisticated Backpacks, ServerCore, Particle Core, AsyncParticles, VMP, graves mods, Flan, LuckPerms, Flashback, armour mods | One test each. Faults on our side are fixed |
| **3. Not promised** | No 26.2 build: Create, Tinkers' Construct, Tetra, Apotheosis, Epic Fight, KubeJS, CraftTweaker, EMI, Pehkui, ModernFix, FTB Chunks. By design: Bedrock players through Geyser. Also: hybrid servers, third-party anticheat, VulkanMod | - |

| Mod | Special point |
| --- | --- |
| **Entity Culling** | It stops drawing and ticking hidden things. A flare behind a wall must still burn when you see it again: its time runs on game time |
| **Lithium** | Changes entity searches. Gun rays use our own body boxes, so a neck counts once |
| **Iris** | Six popular shader packs draw vanilla's "eyes" glow; only three draw see-through hands. So glowing parts use the first, and guns have no glass in first person |
| **Sound Physics** | Works on each sound. Our cap of 12 voices matters here |
| **Combat armour mods** | More armour than vanilla means longer kill times. Server raises the ignored share |
| **Backpack and back-slot mods** | They store the gun. They do not draw it on the back |
| **Controller mods** | Fire and aim use vanilla's attack and use keys, so triggers work. No aim assist |

### 13.4 Keys (PROPOSED)

| Key | Action | Clash |
| --- | --- | --- |
| Attack | Fire | None. Guns never swing or mine |
| Use | Aim; put up shield, post | - |
| R | Reload, clear a jam, and timed press | Combat Roll; our winch, only when no gun is held |
| V | Fire mode, grenade load | Voice chat's menu key: players can change it |
| B | Light or laser on and off | - |
| I | Send the pulse (SG 552 with both parts) | None that we know: players can change it |
| N | Swap screen for parts | Maps and other mods: players can change it |
| U | Swap shoulder | Same key as in Shoulder Surfing; ours is off when that mod is there |

- Free in vanilla 26.2 and in our vehicle keys (checked in the code). O and X are not: 26.2 uses them for friends and saved hotbars.

### 13.5 What belongs to BH.2

| Hook or run | Size | Kind |
| --- | --- | --- |
| Shoulder Surfing plugin: guns aim | S | Code, loaded only with that mod |
| First-person Model switch | S | Same |
| JEI: parts and loads as own entries, which part fits which gun | S | Same |
| Enchantment Descriptions: one text line for each of our nine | XS | Data |
| LambDynamicLights: flashlight, flare | XS | Data |
| Curios and Trinkets back slot | XS | Data |
| Carry On: do not lift a mounted M134 | XS | Data |
| Better Combat: electric rod | XS | Data |
| Jade: placed M134, sleeping animal | S | Optional |
| Controlify: named actions, slower turning in scopes | M | After release |
| Runs of all tier 1 mods and of the animation mods with a 26.2 build | - | Tests, below |

**Test order:** vanilla with two players → Iris and Sodium → Shoulder Surfing at 2, 10 and 100 blocks → First-person Model, Real Camera → Emotecraft, Better Combat → Not Enough Animations, Punchy, Hold My Items → Customizable Player Models, skin layers → zoom mods → Leawind, Camera Overhaul, Freecam → replay mods → Crawl, Combat Roll, Carry On → inventory sorters during a reload.

### 13.6 What cannot be promised

- Any mod without a 26.2 build.
- Shader packs on Vulkan: Iris has none there. The same look under every pack.
- Player-model mods that replace or hide the arms. The gun may stand beside the hand.
- 100 fps with any set of other mods. Our own gate has no shaders and no optimization mods (D589).
- That a changed client keeps the view rule.

---

## 14. Performance and tests

### 14.1 What is free today

Our own measurement (`docs/performance-baseline.md`): RTX 3070 Ti, Ryzen 5600X, 1440p, every setting at its most, one run each.

| View | fps | With 0.5 ms more (calc) | With 1 ms more (calc) |
| --- | --- | --- | --- |
| Empty road | 163 | 151 | 140 |
| 8 vehicles past 30 walking dinosaurs, day | 118 | 111 | 105 |
| **The same at night** | **101** | **96: under the floor** | **92** |
| 100 Gallimimus walking | 68 | Fails already | - |

- At night about 0.1 ms is free. So either dinosaurs and vehicles get cheaper first, or gun effects shrink when a frame runs late. The spec plans the second and needs the first.
- We found no measured cost for any gun mod.

### 14.2 Budgets (PROPOSED, to measure in the game)

| Part | Budget | Cheapest model |
| --- | --- | --- |
| All gun effects together | 0.5 ms a frame, never over 1 ms | One shared pool with fixed sizes (12.1) |
| Your own gun | 0.1 ms | GeckoLib, one gun, 20 to 141 boxes |
| Guns of others | 0.01 ms each | Still vanilla item model. Beyond 32 blocks: no parts |
| Rays, server | 2 ms a tick for 20 shooters | 16-block steps; an animal's outer box first, its body boxes after |
| Position history | 8 places for each player and near dinosaur | Only while an armed player is within 128 blocks |
| M134 | 1 message and 1 summed hit a tick | - |
| Messages | 1 shot message a tick and shooter to players within hearing | Direction, seed, count |
| Voices | 12 | Nearest win. Vanilla has a fixed number of voices for the whole game |
| Flying things | 4 a player, 64 a world | Oldest goes |
| Blocks broken | 8 a tick | Queue |
| Reactions | 1 event a second and shooter | Leader decides for the herd |
| Guns lying in chests, unmanned mounts | 0 | No ticking |

### 14.3 Tests

| Kind | What |
| --- | --- |
| **Unit** | The kill tables in 2.1 as test data; the jam draw stays between 2 and twice the average less 2; leftover time at each rate; heat, gas, sleep meter, repeats; wear per gun; the enchantment cap, also with a datapack above it |
| **Server game tests** | A gun at zero still fires, jams on the drawn shot, keeps the round, fires again after clearing, and never breaks; its last point stays; one ingot ends the bad state; `gun_wear` off makes a worn gun shoot as new; a taser round flies, sticks, stuns once, ends with the stun, and sparks out on a miss; it stops at a shield and at the M134 plate; the pulse key does nothing without the side laser, and a mark ends on time; a new gun is bare; a removed part returns to the inventory and the built-in option comes back; the M134 without a rod cannot be set down; books from the table and the anvil work on a gun; two guns do not merge on anvil, grindstone or crafting grid; Match preset ignores enchantments; forced Breach does nothing; swap message with a wrong slot, a banned part, a full inventory; tag beats the 10-tick rule; vanilla shield blocks; claim says no; wire breaks and repairs; swap, drop and die during a reload; net and stun times; own car skipped; two cars; unloaded chunk |
| **Client game tests** | Each gun with each part in each view; pose of a second player; scope and back; parts hidden on the right stack only; swap screen in a small window; HUD at GUI scales 1 to 4 |
| **Lag** | 0, 100, 250 ms; 20 fps client; 10 ticks-a-second server |
| **Load** | 10 players fire automatics for 60 s in the night view, with machines running. With and without guns, on OpenGL and Vulkan |
| **By eye** | The lead plays: first shot, reload, minigun on foot and on the Jeep, T. rex breakout, shoulder camera |

- Clip tests come only after a clip exists.

---

## 15. Decisions

### 15.1 Settled by the lead

| Topic | Decision | Where |
| --- | --- | --- |
| Parts | Items. Fitted at the smithing table and on a swap screen with a key | 4.4 |
| New gun | Bare. Every part is a separate item | 4 |
| Taser rifle | Fires taser rounds that fly, stick and shock. No instant ray | 2.4, 5.4 |
| Pulse emitter | For the Indoraptor of Fallen Kingdom | 4.7 |
| Driver | May fire any gun, with double spread. D1157 unchanged | 8.2 |
| Recipes, costs, trades, loot, unlocks | Not in F4.7. Own package | 10 |
| Dart gun and dart recipes | Move from F4.5 to that package | 10, 16 |
| Wear and enchantments | Guns wear and take enchantments, damage ones too | 2.12, 2.13 |
| Gun at zero durability | Fires badly, with jams and a wide spread, until repaired. It does not stop or break | 2.12 |
| Source of gun enchantments | Enchanting table and books; they combine on the anvil | 2.13 |
| Overdose | Exists. The dart does no damage, the overdose does. Server switch | 6.1 |
| Gunfire | A danger class for dinosaurs, built with F2.21. Until then hit animals run | 6.4, 6.5 |
| 40 mm grenades | The eighth ammo item, with three loads | 2.10 |
| Shoulder camera | The last task of F4.7 | 3.5 |

### 15.2 Open questions: none

**No question to the lead is open.** What is left is work, not a choice:

- Every PROPOSED value needs a play test.
- The supply package needs a number and a place in the plan (part 16).
- The pulse emitter waits for an Indoraptor species. Nobody has planned one.
- The artist splits the flare gun, the net gun and the other files into moving groups, and makes the clips.

- **Defaults worth knowing. The build uses them if you say nothing:** guns get worse only under 10 % durability, and jam only at zero. The SG 552 has its iron sights built in, and its extended magazine is the same item as the SPAS-12's. The bare M134 is carried by its hand grip, and the mounting rod is an item. The Lindstradt's holo is built in, because the model has one piece. Prot IV takes 1.2 s, not 0.8 (preset Level changes it). Stopping Power III brings bare players to 0.35 to 0.4 s, under the band. The Big Boar takes no Stopping Power. The Lindstradt is a sleep rifle, though its film load is deadly. No kill list on the HUD. Armed Paleo-Illagers wait for F4.2.

---

## 16. Plan changes for the session that owns the plan

This session changed no plan file.

| File | Change |
| --- | --- |
| `docs/plan/engineering-backlog.md` | **D08:** answered: three kinds plus flare, all 14 models. Row :12059 and the notes at :21, :276, :304 |
| | **F4.7** (:10789-10810): no longer parked. Scope = this spec. Depends on F4.5 (dart, sleep state), F4.3 (vehicles). Later parts wait for F2.18, F2.21, F2.6, F2.12, F4.2. The pulse emitter's answer waits for an Indoraptor species, which the plan does not have: note it, start nothing |
| | **F4.5:** sleep numbers from 6.1; the gun data file; barrels and scopes move to F4.7. **The dart gun and dart leave "Recipe rows"** (about :10704-10706) and go to the supply package. The cages stay there. F4.5 ships the bare DAN-Inject and its dart with no recipe (lead 2026-12-25). Note in F4.5 and F4.6: the loop of dart, cage and flatbed cannot be played in survival until the supply package lands, unless items are given by command |
| | **New package "Gun supply"**, depends on F4.5 and F4.7: recipes, costs, trades, loot, unlocks for 15 guns, 8 ammo items and 21 parts, with the dart gun and dart from F4.5; enchanted books outside the enchanting table (part 10) |
| | **D716:** five gun sound types. **D713, D990:** gunfire is a danger class (lead 2026-12-25) |
| | **D794:** note that the overdose is its own damage type and may kill (lead 2026-12-25) |
| | **D706:** armed NPCs count as attackers |
| | **D1157:** unchanged. Add a link to the driver's double spread |
| | **Recipe rules** (:11789-11826): no change from F4.7. The supply package follows them |
| | **BH.2** (about :11010-11060): add the hooks and runs of 13.5 |
| | New decisions: armour rule and presets, view rule, block breaking by guns, parts at the smithing table and on the swap screen, a new gun is bare, a worn-out gun fires badly and is never destroyed, nine gun enchantments from the enchanting table and books with the 20 % cap, the Match preset |
| `docs/plan/feature-specs.md` | :4436-4470: replace "parked" with the park-level summary; :4134; :4543 (taming waits on the guns) |
| `docs/plan/art-list.md` | :2960-3018: no longer blocked. The CODA net gun, flare gun and SG 552 now have files in the asset repo: `assets/weapons/codanet1.bbmodel`, `flaregun.bbmodel`, `sg552.bbmodel`. Add: 15 exports of the bare gun with split groups, the flying taser round, a flare shell and burning flare, the open net, clips, points, sounds with a jam set, 5 ammo sprites and 3 grenade loads, a wrench icon, 21 part icons checked from the part models, M134 post, roll-bar check |
| `docs/project-plan.md` | :81 and :100: F4.7 status, D08 |
| `tools/plan-tracker/status.json` | F4.7: from Blocked to Planned |
| claude.ai pages | Development Plan board, Plan Tasks, Art List, Codebase Analysis |

---

## 17. What we could not verify, and sources

### 17.1 Not verified

- **Nothing was run in the game.** Kill times come from the decompiled 26.2 code and our values. Feel, balance and frame cost need play tests.
- **Films:** facts from IMFDB and the Jurassic wikis come from search summaries. Reading them, also through the Internet Archive, failed at the network level. So the M16A2 in Jurassic Park and The Lost World, the AT4 in Jurassic World, and the CO2 tanks on the Big Boars are unconfirmed. The Lost World draft is a script, not the film.
- **No source found for:** the size of a timed-press zone, an overdose meter, a mounted shield's best size, back-drawn guns, sound-voice limits per gun, a good over-the-shoulder distance from a big studio.
- **Timed press:** the Gears values are for the first game, from fan-wiki data [F].
- **Enchantments, wear and jams** are read in the 26.2 code, not tried. Weights and costs at the enchanting table, and every jam value, are start values (2.12, 2.13).
- **Jams in other games:** only Tarkov is read, from fan-wiki data [F]. Red Dead Redemption 2, Metro Exodus, STALKER 2 and the jam in the 1993 film come from search summaries.
- **Animation mods:** we read source code of about ten. Punchy, Hold My Items, Essential and Yes Steve Model were not read. No pair was tested.
- **GeckoLib part hiding** is read in the 5.5.8 source, not tried. Test it first: it decides how guns are drawn in your hands.
- **Fallen Kingdom:** what the laser, the acoustic signal and the Indoraptor do is general knowledge of the film and the lead's word. We read no source for it. All values in 4.7 are guesses.
- **The taser round:** that it sticks in the animal is the lead's description. The real dart speed behind our 2.7 blocks a tick is second-hand.
- **SG 552, flare gun, net gun:** what each box is comes from its shape and place in the file. The boxes have no names.
- **"One of these" part groups** are measured from positions in the files, not stated by the artist.
- **Frame figures** are one run each on one computer.
- **`TyrannosaurusRexEntity` head box:** we found no caller that creates it. The headshot rule waits for F2.6.

### 17.2 Sources

Each source is one click away in the text. The same list, by kind:

**Minecraft and loaders**

- [Minecraft 26.2 client jar, decompiled and read (classes named in the text)][v-code]
- [Fabric notes for 26.2][fabric-262]
- [GeckoLib 5.5.8 sources][gecko-src]

**Gun mods**

- [TACZ gun data][tacz-data]
- [TACZ attachment data][tacz-att]
- [TACZ recipes][tacz-recipes]
- [TACZ code][tacz-tree]
- [TACZ casings][tacz-shell]
- [TACZ crosshair and hit mark][tacz-cross]
- [TACZ recoil and zoom][tacz-camera]
- [TACZ render settings][tacz-render]
- [TACZ hit rewind][tacz-hitbox]
- [TACZ ammo settings][tacz-ammo]
- [TACZ gun settings (hearing)][tacz-guncfg]
- [TACZ laser beam][tacz-beam]
- [TACZ issue 114: third-person crosshair][tacz-114]
- [TACZ issue 203: extra bullets with ping][tacz-203]
- [TACZ issue 228: guns fail on servers][tacz-228]
- [TACZ issue 230: Real Camera][tacz-230]
- [TACZ issue 386: First-person Model][tacz-386]
- [TACZ issue 708: crash with Shoulder Surfing 5][tacz-708]
- [TACZ issue 801: scope frame rate (search summary)][tacz-801]
- [Superb Warfare code (hit and kill marks)][sbw-cross]
- [Superb Warfare armour plate][sbw-plate]
- [Superb Warfare gun shield][sbw-shield]
- [TACZ swap screen key][tacz-refit]
- [TACZ swap message][tacz-refit-msg]
- [Superb Warfare, attachment message][sbw-attach]
- [Superb Warfare lightning arc][sbw-arc]
- [MrCrayfish's Gun Mod, entities][cgm-ent]
- [MrCrayfish's Gun Mod, part values][cgm-mod]
- [MrCrayfish's Gun Mod, recipes][cgm-recipes]
- [MrCrayfish's Gun Mod, most-discussed issues][cgm-issues]
- [Just Enough Guns 26.2 port, armour][jeg-ball]
- [Just Enough Guns 26.2 port, client][jeg-client]
- [Just Enough Guns 26.2 port (`BulletEntity.java`, line 870)][jeg-repo]
- [Point Blank issue 75: Prot IV netherite][pb-75]
- [Musket Mod, bullet][musket]
- [WeaponMechanics, Semtex example][wm-semtex]
- [WeaponMechanics issue 351: overfill][wm-351]
- [PUBGMC, attachment message][pubgmc]
- [Scorched Guns 2, light blocks][scguns-light]
- [Scorched Guns 2, wear and jam sounds][scguns-gun]
- [TACZ issue 741: jams requested][tacz-741]
- [TACZ Durability add-on][tacz-dur]
- [Recruits use Boomsticks][recruits]
- [Guard Villagers][guardv]

**Animation, camera and other mods**

- [Not Enough Animations][nea]
- [Customizable Player Models, poses][cpm]
- [First-person Model, API][fpm]
- [Player Animation Library][pal]
- [Better Combat, weapon guess by name][bettercombat]
- [Shoulder Surfing Reloaded][ssr]
- [Shoulder Surfing, camera values][ssr-cam]
- [Shoulder Surfing, crosshair][ssr-cross]
- [Shoulder Surfing on CurseForge (search summary)][ssr-cf]
- [Leawind's Third Person][leawind]
- [ServerCore, activation range][servercore]
- [Iris issue 2467 (closed)][iris-2467]
- [Iris releases for 26.2][iris-rel]
- [LambDynamicLights, how it works][lamb-how]

**Games**

- [Valve Source SDK 2013, fire rate][sdk-weapon]
- [Source SDK, recoil decay][sdk-move]
- [Source SDK, shake][sdk-shake]
- [Source SDK, flash and smoke][sdk-fx]
- [Quake III, flash and casing times][q3-local]
- [Quake III, fire timer][q3-pmove]
- [Half-Life code][hl1]
- [Counter-Strike 2 weapon data][cs2-vdata]
- [Titanfall 2 weapon scripts][tf2-scripts]
- [Titanfall wiki, gun shield][tf2-shield]
- [Team Fortress 2 wiki, minigun][tf2-mini]
- [Deep Rock Galactic wiki, minigun][drg-mini]
- [Deep Rock Galactic wiki, Praetorian][drg-praet]
- [Apex wiki, R-301][apex-r301]
- [Apex wiki, weapon table][apex-weapon]
- [Apex wiki, laser][apex-laser]
- [Fortnite wiki, Striker AR][fn-striker]
- [The Finals wiki, M134][finals-m134]
- [The Finals wiki, RPG-7][finals-rpg]
- [EA, Battlefield 6 gunplay][bf6-gunplay]
- [EA, Battlefield 6 update 2.1.2.0][bf6-2120]
- [EA, Battlefield 6 vehicles][bf6-vehicles]
- [MP1st, Battlefield 3 night scope (search summary)][bf3-irnv]
- [Ubisoft, Siege recoil][siege-recoil]
- [Ubisoft, Siege shields][siege-shield]
- [Rainbow Six wiki, extended barrel [F]][siege-barrel]
- [Helldivers 2 wiki, combat][hd2-combat]
- [Helldivers 2 wiki, GL-21][hd2-gl21]
- [Helldivers 2 wiki, EAT-17][hd2-eat]
- [Helldivers 2 wiki, ballistic shield][hd2-shield]
- [Halopedia, CE pistol (search summary)][halo-pistol]
- [Halopedia, AIE-486H turret][halo-turret]
- [Halopedia, M41 Vulcan][halo-m41]
- [Halopedia, MA5B][halo-ma5b]
- [Gears of War wiki, active reload [F]][gears-reload]
- [PUBG wiki, bullet loops][pubg-loops]
- [PUBG update 11.2 (search summary)][pubg-112]
- [Shacknews, PUBG update 9.2 (search summary)][pubg-92]
- [PC Gamer, PUBG first-person servers][pcg-pubg]
- [Rustafied, third person removed][rust-3p]
- [BisectHosting, Arma 3 third person (search summary)][arma-3p]
- [CharlieIntel, Modern Warfare II third person][cod-tpp]
- [Call of Duty wiki, grenade launcher (search summary)][cod-gl]
- [GTA wiki, attachments (search summary)][gta-att]
- [GTA wiki, drive-by][gta-driveby]
- [Insurgency wiki, bipod (search summary)][ins-bipod]
- [Squad wiki, M320 (search summary)][squad-m320]
- [Tarkov item data][tarkov-data]
- [Tarkov wiki, malfunctions][tarkov-jam]
- [GTABase, Red Dead Redemption 2 guns (search summary)][rdr2-dirt]
- [Thumbsticks, Metro Exodus (search summary)][metro-dirt]
- [PC Gamer, STALKER 2 repair (search summary)][st2-wear]
- [VideoGamer, STALKER 2 mods (search summary)][st2-mods]
- [Tarkov Ballistics, night guide (search summary)][tarkov-light]
- [Metro wiki, Tikhar (search summary)][metro-tikhar]
- [Monster Hunter wiki, Zinogre traps (search summary)][mhw-trap]
- [ARK wiki, torpidity][ark-torp]
- [ARK wiki, net][ark-net]
- [Jurassic World Evolution, tranquilizer guide][jwe-tranq]

**Craft, studies, accessibility**

- [Game Developer, guns in a third-person shooter][gd-tps]
- [Eiserloh, GDC 2016, cameras][eiserloh]
- [RealTimeVFX, muzzle flashes][rtvfx]
- [Peacocke and others 2015, ammo displays][peacocke]
- [Xu, Liu, Claypool, latency in CS:GO][wpi-lag]
- [Xbox accessibility 101, text][xag-101]
- [Xbox accessibility 102, contrast][xag-102]
- [Xbox accessibility 118, flashes][xag-118]

**Real guns, animals and films**

- [weaponsystems.net, SG 552][ws-552]
- [Wikipedia, M16][wiki-m16]
- [Wikipedia, M134][wiki-m134]
- [Wikipedia, SPAS-12][wiki-spas]
- [Wikipedia, UTS-15][wiki-uts]
- [Wikipedia, AT4][wiki-at4]
- [Wikipedia, M203][wiki-m203]
- [Wikipedia, Grizzly Big Boar][wiki-bigboar]
- [US Army FM 23-25, AT4 arming][at4-fm]
- [Marlin, 1895 SBL][marlin]
- [Shooting Illustrated, Paratus][paratus]
- [DAN-Inject, rifles][dan-rifles]
- [Nixalite, net gun][nixalite]
- [Fisheries Supply, 25 mm flare][flare-real]
- [Cornell and NYSDEC, wildlife immobilisation guide 2025][cornell]
- [The Lost World production draft][tlw-draft]
- [The Lost World script, 1996-06-21][tlw-script]
- [IMFDB, The Lost World (search summary)][imfdb-tlw]
- [IMFDB, Jurassic World (search summary)][imfdb-jw]
- [IMFDB, Jurassic Park III (search summary)][imfdb-jp3]
- [IMFDB, Jurassic Park (search summary)][imfdb-jp]
- [IMFDB, SPAS-12 (search summary)][imfdb-spas]
- [Jurassic Park wiki, flares (search summary)][jp-flare]

**Our own files**

- Repo paths and D-numbers stand beside each claim. The baseline is `docs/performance-baseline.md`.
- Model files read 2026-12-26: `netgun.bbmodel`, `flaregun.bbmodel`, `sg552.bbmodel`, `acutaserrifle.bbmodel` in `docs/mockups/f4.7/guns/src/models/`.
- Research notes: `research_notes/Gun research round three for F4.7/`, `research_notes/Gun attachments and rerun for F4.7/`, `research_notes/Gun design research for F4.7/`.

[v-code]: https://piston-meta.mojang.com/mc/game/version_manifest_v2.json
[fabric-262]: https://fabricmc.net/2026/06/15/262.html
[gecko-src]: https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/com/geckolib/geckolib-neoforge-26.2/5.5.8/geckolib-neoforge-26.2-5.5.8-sources.jar
[tacz-data]: https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns
[tacz-att]: https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments
[tacz-recipes]: https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/recipes
[tacz-tree]: https://github.com/MCModderAnchor/TACZ/tree/b971bad
[tacz-shell]: https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/model/functional/ShellRender.java
[tacz-cross]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/event/RenderCrosshairEvent.java#L38-L175
[tacz-camera]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/event/CameraSetupEvent.java#L182-L250
[tacz-render]: https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/config/client/RenderConfig.java
[tacz-hitbox]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java
[tacz-ammo]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java
[tacz-guncfg]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/GunConfig.java
[tacz-beam]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/model/functional/BeamRenderer.java
[tacz-114]: https://github.com/MCModderAnchor/TACZ/issues/114
[tacz-203]: https://github.com/MCModderAnchor/TACZ/issues/203
[tacz-228]: https://github.com/MCModderAnchor/TACZ/issues/228
[tacz-230]: https://github.com/MCModderAnchor/TACZ/issues/230
[tacz-386]: https://github.com/MCModderAnchor/TACZ/issues/386
[tacz-708]: https://github.com/MCModderAnchor/TACZ/issues/708
[tacz-801]: https://github.com/MCModderAnchor/TACZ/issues/801
[sbw-cross]: https://github.com/Mercurows/SuperbWarfare/tree/1d830be
[sbw-plate]: https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/item/misc/ArmorPlateItem.kt
[sbw-shield]: https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/resources/data/superbwarfare/sbw/attachments/standard_gun_shield.json
[tacz-refit]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/input/RefitKey.java
[tacz-refit-msg]: https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageRefitGun.java
[sbw-attach]: https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/network/message/send/AttachmentInstallMessage.kt
[sbw-arc]: https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/special/LightningArcRenderer.kt
[cgm-ent]: https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEntities.java
[cgm-mod]: https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/GunModifiers.java
[cgm-recipes]: https://github.com/MrCrayfish/MrCrayfishGunMod/tree/2ddb4d4/src/generated/resources/data/cgm/recipes
[cgm-issues]: https://github.com/MrCrayfish/MrCrayfishGunMod/issues?q=is%3Aissue+sort%3Acomments-desc
[jeg-ball]: https://github.com/maoruiQa/just-enough-guns-neoforge/blob/73bc153/src/main/java/ttv/migami/jeg/gun/BallisticProtection.java
[jeg-client]: https://github.com/maoruiQa/just-enough-guns-neoforge/tree/73bc153/src/client/java/ttv/migami/jeg
[jeg-repo]: https://github.com/maoruiQa/just-enough-guns-neoforge
[pb-75]: https://github.com/vicmods/pointblank-issues/issues/75
[musket]: https://github.com/ewewukek/mc-musketmod/blob/3b2c268/src/main/java/ewewukek/musketmod/BulletEntity.java
[wm-semtex]: https://github.com/WeaponMechanics/MechanicsMain/blob/f9d2c42/weaponmechanics-core/src/main/resources/WeaponMechanics/weapons/explosives/Semtex.yml
[wm-351]: https://github.com/WeaponMechanics/MechanicsMain/issues/351
[pubgmc]: https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/network/c2s/C2S_PacketAttachmentRequest.java
[scguns-light]: https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/event/TemporaryLightManager.java
[recruits]: https://modrinth.com/mod/recruits-use-boomsticks
[guardv]: https://github.com/seymourimadeit/guardvillagers
[nea]: https://github.com/tr7zw/NotEnoughAnimations/tree/1215783/src/main/java/dev/tr7zw/notenoughanimations
[cpm]: https://github.com/tom5454/CustomPlayerModels/blob/8cdeda4/CustomPlayerModels/src/shared/java/com/tom/cpm/shared/model/render/PlayerModelSetup.java
[fpm]: https://github.com/tr7zw/FirstPersonModel/tree/5b736bf/src/main/java/dev/tr7zw/firstperson/api
[pal]: https://github.com/ZigyTheBird/PlayerAnimationLibrary/blob/4fdad2d/minecraft/src/main/java/com/zigythebird/playeranim/mixin/PlayerModelMixin.java
[bettercombat]: https://github.com/ZsoltMolnarrr/BetterCombat/blob/d7ad3c2/common/src/main/java/net/bettercombat/logic/WeaponAttributesFallback.java
[ssr]: https://github.com/Exopandora/ShoulderSurfing/tree/38c1eb9
[ssr-cam]: https://github.com/Exopandora/ShoulderSurfing/blob/38c1eb9/common/src/main/java/com/github/exopandora/shouldersurfing/config/CameraConfig.java
[ssr-cross]: https://github.com/Exopandora/ShoulderSurfing/blob/38c1eb9/common/src/main/java/com/github/exopandora/shouldersurfing/client/renderer/CrosshairRenderer.java
[ssr-cf]: https://www.curseforge.com/minecraft/mc-mods/shoulder-surfing-reloaded
[leawind]: https://github.com/Leawind/Third-Person
[servercore]: https://github.com/Wesley1808/ServerCore/blob/main/common/src/main/java/me/wesley1808/servercore/common/activation_range/ActivationRange.java
[iris-2467]: https://github.com/IrisShaders/Iris/issues/2467
[iris-rel]: https://api.modrinth.com/v2/project/iris/version?game_versions=%5B%2226.2%22%5D
[lamb-how]: https://github.com/LambdAurora/LambDynamicLights/blob/c09843c/HOW_DOES_IT_WORK.md
[sdk-weapon]: https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/shared/basecombatweapon_shared.cpp#L2320-L2327
[sdk-move]: https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/shared/gamemovement.cpp#L1204-L1240
[sdk-shake]: https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/client/view_effects.cpp#L215-L330
[sdk-fx]: https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/client/fx.cpp#L188-L352
[q3-local]: https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_local.h#L43-L55
[q3-pmove]: https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/game/bg_pmove.c#L1576-L1615
[hl1]: https://github.com/ValveSoftware/halflife/blob/b1b5cf5/dlls/weapons.h
[cs2-vdata]: https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata
[tf2-scripts]: https://github.com/Syampuuh/Titanfall2/tree/9bfcea4/scripts/weapons
[tf2-shield]: https://titanfall.wiki.gg/wiki/Gun_Shield
[tf2-mini]: https://wiki.teamfortress.com/wiki/Minigun
[drg-mini]: https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun
[drg-praet]: https://deeprockgalactic.wiki.gg/wiki/Glyphid_Praetorian
[apex-r301]: https://apexlegends.wiki.gg/wiki/R-301_Carbine
[apex-weapon]: https://apexlegends.wiki.gg/wiki/Weapon
[apex-laser]: https://apexlegends.wiki.gg/wiki/Laser_Sight
[fn-striker]: https://fortnite.weirdgloop.org/w/Striker_AR/Infinite
[finals-m134]: https://www.thefinals.wiki/wiki/M134_Minigun
[finals-rpg]: https://www.thefinals.wiki/wiki/RPG-7
[bf6-gunplay]: https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay
[bf6-2120]: https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0
[bf6-vehicles]: https://www.ea.com/games/battlefield/battlefield-6/news/vehicles
[bf3-irnv]: https://mp1st.com/2011/12/05/bf3-irnv-to-be-tweaked-further-more-on-ps3-input-lag-aa-buff-to-be-removed/
[siege-recoil]: https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/1k3EGuOGxKxe6mhOlFBhbj/weapon-recoil-overhaul
[siege-shield]: https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/6VV3TGmosIJOUzjegN7eDh/y5s33-designers-notes
[siege-barrel]: https://rainbowsix.fandom.com/wiki/Extended_Barrel
[hd2-combat]: https://helldivers.wiki.gg/wiki/Combat
[hd2-gl21]: https://helldivers.wiki.gg/wiki/GL-21_Grenade_Launcher
[hd2-eat]: https://helldivers.wiki.gg/wiki/EAT-17_Expendable_Anti-Tank
[hd2-shield]: https://helldivers.wiki.gg/wiki/SH-20_Ballistic_Shield_Backpack
[halo-pistol]: https://www.halopedia.org/CE:Pistol
[halo-turret]: https://www.halopedia.org/AIE-486H_machine_gun
[halo-m41]: https://www.halopedia.org/M41_Vulcan
[halo-ma5b]: https://www.halopedia.org/MA5B_assault_rifle
[gears-reload]: https://gearsofwar.fandom.com/wiki/Active_Reload
[pubg-loops]: https://pubg.wiki.gg/wiki/Bullet_Loops_%28SG,_Win94,_Kar98k%29
[pubg-112]: https://pubg.com/en/news/1710
[pubg-92]: https://shacknews.com/article/121456/pubg-update-92-patch-notes-bring-dirt-bikes-driver-seat-shooting
[pcg-pubg]: https://www.pcgamer.com/pubg-first-person-servers/
[rust-3p]: https://www.rustafied.com/updates/2015/2/16/update-delayed-raknet-3rd-person-removed-and-bridges
[arma-3p]: https://help.bisecthosting.com/hc/en-us/articles/40350314753947-How-to-Configure-Third-Person-Mode-on-an-Arma-3-Server
[cod-tpp]: https://www.charlieintel.com/modern-warfare-2-devs-bring-major-changes-to-third-person-mode-ahead-of-launch/204555/
[cod-gl]: https://callofduty.fandom.com/wiki/Grenade_Launcher
[gta-att]: https://gta.fandom.com/wiki/Attachments
[gta-driveby]: https://gta.wiki/w/Drive-By_Shooting
[ins-bipod]: https://insurgency.fandom.com/wiki/Bipod
[squad-m320]: https://squad.fandom.com/wiki/M320_GLM
[tarkov-data]: https://json.tarkov.dev/regular/items
[tarkov-light]: http://tarkovballistics.blogspot.com/2019/01/complete-night-operations-guide.html?m=1
[metro-tikhar]: https://metrovideogame.fandom.com/wiki/File:Dmytro-butenko-tikhar-metro-exodus-001.jpg
[mhw-trap]: https://monsterhunterwiki.org/wiki/Zinogre_%28MHWI%29
[ark-torp]: https://ark.wiki.gg/wiki/Torpidity
[ark-net]: https://ark.wiki.gg/wiki/Net_Projectile
[jwe-tranq]: https://videogameguidesdotcom.wordpress.com/2020/09/18/jurassic-world-evolution-how-tranquilizers-work/
[gd-tps]: https://www.gamedeveloper.com/design/opinion-adventures-with-guns-in-a-third-person-shooter
[eiserloh]: https://media.gdcvault.com/gdc2016/Presentations/Eiserloh_Squirrel_JuicingYourCameras.pdf
[rtvfx]: https://realtimevfx.com/t/wondering-how-good-muzzle-flashes-are-made/13540
[peacocke]: https://www.csit.carleton.ca/~rteather/pdfs/GEM2015_HUDs.pdf
[wpi-lag]: https://ftp.cs.wpi.edu/pub/techreports/pdf/21-08.pdf
[xag-101]: https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/101
[xag-102]: https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/102
[xag-118]: https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118
[ws-552]: https://weaponsystems.net/system/1295-SIG%20SG-552%20Commando
[wiki-m16]: https://en.wikipedia.org/wiki/M16_rifle
[wiki-m134]: https://en.wikipedia.org/wiki/M134_Minigun
[wiki-spas]: https://en.wikipedia.org/wiki/Franchi_SPAS-12
[wiki-uts]: https://en.wikipedia.org/wiki/UTAS_UTS-15
[wiki-at4]: https://en.wikipedia.org/wiki/AT4
[wiki-m203]: https://en.wikipedia.org/wiki/M203_grenade_launcher
[wiki-bigboar]: https://en.wikipedia.org/wiki/Grizzly_Big_Boar
[at4-fm]: https://www.globalsecurity.org/military/library/policy/army/fm/23-25/FM232_4.htm
[marlin]: https://marlinfirearms.com/s/model_70478/
[paratus]: https://www.shootingillustrated.com/articles/2012/8/14/drd-tactical-announces-paratus-rifle-line
[dan-rifles]: https://dan-inject.com/products/tranquilizing-rifles
[nixalite]: https://www.nixalite.com/SiteContent/Documents/PDFs/NetZooka%20UltraNet%2003-25-19.pdf
[flare-real]: https://www.fisheriessupply.com/orion-safety-25-mm-red-aerial-signal-flares-refill/587
[cornell]: https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf
[tlw-draft]: https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf
[tlw-script]: https://www.trescom.org/hosted/scallenger/jurassictime/jtfiles/research/scripts/THE%20LOST%20WORLD%2006-21-1996.pdf
[imfdb-tlw]: https://www.imfdb.org/wiki/The_Lost_World:_Jurassic_Park
[imfdb-jw]: https://www.imfdb.org/wiki/Jurassic_World
[imfdb-jp3]: https://imfdb.org/wiki/Jurassic_Park_III
[imfdb-spas]: https://www.imfdb.org/wiki/Franchi_SPAS-12
[imfdb-jp]: https://www.imfdb.org/wiki/Jurassic_Park_(1993)
[tarkov-jam]: https://escapefromtarkov.fandom.com/wiki/Weapon_malfunctions
[rdr2-dirt]: https://www.gtabase.com/red-dead-redemption-2/guides/red-dead-redemption-2-guide-combat-system-weapons-dead-eye-and-more
[metro-dirt]: https://www.thumbsticks.com/how-to-pump-the-tikhar-air-rifle-in-metro-exodus/
[st2-wear]: https://www.pcgamer.com/games/fps/stalker-2-repair-weapons
[st2-mods]: https://www.videogamer.com/news/stalker-2-modders-remove-best-annoying-mechanic-easy
[scguns-gun]: https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/item/GunItem.java
[tacz-741]: https://github.com/MCModderAnchor/TACZ/issues/741
[tacz-dur]: https://modrinth.com/mod/tacz-durability
[jp-flare]: https://jurassicpark.fandom.com/wiki/Flares
