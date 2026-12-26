# Commercial shooter numbers that rounds one and two left open (round three, gathered 2026-12-25)

Tags on every fact: **[read]** = page text read (wiki API or WebFetch), sometimes only the parts holding numbers; **[search]** = search-result summary only; **[computed]** = my arithmetic; **[inference]**; **[prior]** = from an earlier round's notes, not rechecked.

**Access notice (read first).** Facts tagged **[F]** come from fandom.com wikis, fetched through fandom's public MediaWiki API (`api.php`), which answered HTTP 200. Midway through, WebFetch on squad.fandom.com returned HTTP 402, and a check of round two's notes showed earlier researchers had recorded the same refusal from fandom and did not work around it. The shared rule says not to get around a refusal. I stopped all fandom requests at that point, but the [F] material was already collected. Decide whether to keep it; every such fact is tagged so it can be struck. Other refusals, left alone: insurgencytracker.com (403), squad.fandom.com (402). callofduty.com patch pages did not respond (two tries).

Game versions: wiki values are "current as of 2026-12-25" unless stated. Fortnite = Chapter 8 "Infinite: Season 1" (Update v44.00, 2026-12-05) where marked C8, else Chapter 7 (ended 2026-10-31). Helldivers 2 = wiki "Current Version 01.008.001".

## Q1. For each class in our roster, what is the normal range of values across games, and where does each game sit?

### Takeaway
Against an unarmoured target at full health, pump shotguns sit near 40-60% per trigger pull in arena and battle-royale games (over 100% in Hunt, PUBG and Helldivers 2), automatic carbines near 7-12% per bullet (40-70% in low-health or PvE-scaled games), and heavy single-shot rifles near 60-100%. Heavy miniguns are balanced by spin-up, a heat or cooldown limit, and a movement cut, rarely by damage per bullet.

### Cited Findings

**Health used for the % columns**
- Apex: the wiki's time-to-kill table uses 100 HP and 150/175/200/225 with shields [read] [Apex Weapon](https://apexlegends.wiki.gg/wiki/Weapon)
- PUBG: 100% health, cannot be raised [read] [PUBG Health](https://pubg.wiki.gg/wiki/Health)
- Helldivers 2: diver main health 125 [read] [Helldiver](https://helldivers.wiki.gg/wiki/Helldiver)
- The Finals: Light 150 (one official patch note says 175), Medium 250, Heavy 350 [search] [wiki Light](https://thefinals.wiki/wiki/Light), [patch 10.3.0](https://www.reachthefinals.com/patchnotes/10-30). The M134 page's kill table uses 175/250/325 (tested on 12.0.0) [read] [M134](https://www.thefinals.wiki/wiki/M134_Minigun)
- Hunt: 150 HP is a forum figure, unconfirmed (another post says 200) [search] [Steam thread](https://steamcommunity.com/app/594650/discussions/8/1746770398177011831)
- Fortnite: 100 HP + 100 shield = 200 is used below; NOT sourced this round.

**Shotguns** (damage = all pellets or one slug, body)

| Game / gun | Damage (% health) | Seconds between shots [computed from RPM or rate] | Mag | Reload s | Falloff / range |
|---|---|---|---|---|---|
| Fortnite C8 Sentinel Pump | 92-114 (46-57%) | 1.18 | 4 | 5.39-4.41 | 6.5 m |
| Fortnite C8 Thunder | 92-118 (46-59%) | 1.32 | 8 | 5.8-5.3 | 11 m |
| Fortnite C8 Lever Action Shotgun | 95-117 (48-59%) | 1.04 | 6 | 5.5-4.5 | 8 m |
| Fortnite C8 Frenzy Auto | 62-76 (31-38%) | 0.43 | 12 | 5.26-4.3 | 7 m |
| Apex Peacekeeper | 99 (50% of 200) | 1.18 | 5 | 2.5 / 3.5 empty | - |
| Apex Mastiff | 90 (45%) | 0.76 | 5 | per shell: 1.45 first, +0.51 each (L0) | - |
| Apex EVA-8 (auto) | 56 (28%) | 0.31 | 8 | 2.75 / 3.0 | - |
| PUBG S1897 (pump) | 23.1x9 = 208% | 0.75 | 5 | 4.0 | muzzle 360 m/s |
| PUBG S686 (double) | 20.4x9 = 184% | 0.2 | 2 | 2.4 | 370 m/s |
| PUBG S12K (semi) | 16.9x9 = 152% | 0.25 | 5 | 3.0 / 2.4 | 350 m/s |
| HD2 SG-8 Punisher (pump) | 9x54 = 486 (389% of 125) | 0.75 | 16 | 6.45 full; 0.33 per shell | 385 m/s |
| HD2 SG-225 Breaker (semi) | 11x36 = 396 (317%) | 0.2 | 16 | 2.5 | 360 m/s |
| Finals KS-23 (pump slug) | 100 (40% of 250) | 0.77 | 6 | 4.36 | 12-22 m, x0.58 |
| Finals Model 1887 (lever) | 117 max (47%) | 0.83 | 7 | 4.4 | 20-30 m, x0.65 |
| Finals SA1216 (semi) | 72 max (29%) | 0.32 | 4x4 | 3.25 / 2.35 | 12.5-20 m |
| Hunt Romero 77 (single) | 220 (147% of 150) | cycle 4.0 | 1 | 3.4 | drop range 30 |
| Hunt Specter 1882 (pump) | 213 (142%) | cycle 1.0 | 4+1 | 14.8 | 30 |
| DRG Boomstick (double, sidearm) | 8x12 = 96 | 0.67 | 2 | 2.0 | - |

Sources [read]: [Sentinel](https://fortnite.weirdgloop.org/w/Sentinel_Pump_Shotgun), [Thunder](https://fortnite.weirdgloop.org/w/Thunder_Shotgun), [Lever Action Shotgun](https://fortnite.weirdgloop.org/w/Lever_Action_Shotgun), [Frenzy](https://fortnite.weirdgloop.org/w/Frenzy_Auto_Shotgun); [Apex Weapon](https://apexlegends.wiki.gg/wiki/Weapon); [PUBG S1897](https://pubg.wiki.gg/wiki/S1897), [S686](https://pubg.wiki.gg/wiki/S686), [S12K](https://pubg.wiki.gg/wiki/S12K) (PUBG weapon boxes are old, last edited 2023, drawn from battlegrounds.party); [Punisher](https://helldivers.wiki.gg/wiki/SG-8_Punisher), [Breaker](https://helldivers.wiki.gg/wiki/SG-225_Breaker); [KS-23](https://www.thefinals.wiki/wiki/KS-23), [Model 1887](https://www.thefinals.wiki/wiki/Model_1887), [SA1216](https://www.thefinals.wiki/wiki/SA1216); [Romero](https://huntshowdown.wiki.gg/wiki/Weapons/Romero_77), [Specter](https://huntshowdown.wiki.gg/wiki/Weapons/Specter_1882); [Boomstick](https://deeprockgalactic.wiki.gg/wiki/Jury-Rigged_Boomstick)
- Gears: Gnasher magazine 8 (Gears 1-4), 6 (Gears 5, E-Day); reload 3.2 normal, 2.20 active, 2.0 perfect, 4.5 jammed (stopwatch-timed, original game) [read][F] [Gnasher](https://gearsofwar.fandom.com/wiki/Gnasher_Shotgun), [Active Reload](https://gearsofwar.fandom.com/wiki/Active_Reload)

**Burst rifles**

| Game / gun | Damage per bullet (%) | Rate | Mag | Reload s |
|---|---|---|---|---|
| Fortnite (C7) Surgical Burst | 24-30 (12-15%) | 5.79 /s | 30 | 3.08-2.52 |
| Apex Hemlok | 19 (9.5%) | 365 rpm burst, 384 single | 18-30 | 2.4 / 2.85 |
| Apex Nemesis | 16 (8%) | 582 rpm, 4-round | 20-32 | 2.7 |
| BF4 M16A4 [F] | 24 to 18 (of 100) | 800 rpm | 30+1 | 1.8 / 2.37 |
| PUBG M16A4 | 43 (43%) | 0.075 s | 30/40 | 3.4 / 2.4 |
| HD2 BR-14 Adjudicator | 95 (76%) | 550 rpm | 30 | 3.0 / 1.85 |
| DRG BRT7 | 21 | 3 bursts/s, 3-round, 0.08 s | 24 | 2.2 |

Sources: [Surgical Burst](https://fortnite.fandom.com/wiki/Surgical_Burst_Rifle) [F]; [Apex Weapon](https://apexlegends.wiki.gg/wiki/Weapon); [BF4 M16A4](https://battlefield.fandom.com/wiki/M16/Battlefield_4) [F]; [PUBG M16A4](https://pubg.wiki.gg/wiki/M16A4); [BR-14](https://helldivers.wiki.gg/wiki/BR-14_Adjudicator); [BRT7](https://deeprockgalactic.wiki.gg/wiki/BRT7_Burst_Fire_Gun). All [read].
- BF4 M16A4 also: muzzle velocity 650 m/s (380 suppressed), first-shot recoil x2.3, ADS spread 0.2 still / 1.0 moving, hip 3 standing [read][F] [BF4 M16A4](https://battlefield.fandom.com/wiki/M16/Battlefield_4)

**Automatic carbines / rifles**

| Game / gun | Damage (%) | Interval s | Mag | Reload s | Range / speed |
|---|---|---|---|---|---|
| Fortnite C8 Striker AR | 19-23 (9.5-11.5%) | 0.127 | 25 | 3.19-2.61 | hitscan |
| Fortnite C8 Flapjack | 25-31 (12.5-15.5%) | 0.159 | 45 | 3.58-2.93 | hitscan |
| Apex R-301 | 13 (6.5%) | 0.074 | 21-31 | 2.4 / 3.2 | 29,000 u/s |
| Apex Flatline | 18 (9%) | 0.10 | 19-29 | 2.4 / 3.1 | 24,000 u/s |
| PUBG M416 | 40 (40%) | 0.086 | 30/40 | 3.1 / 2.4 | 880 m/s |
| PUBG SCAR-L | 42 | 0.096 | 30/40 | 3.1 / 2.4 | 870 m/s |
| Finals FCAR | 25 (10% of 250) | 0.12 | 20 | 2.1 | 35-40 m, x0.55 |
| HD2 AR-23 Liberator | 90 (72%) | 0.094 | 45 | 3.0 | 900 m/s |
| DRG GK2 | 16 | 0.125 | 30 | 1.8 | - |
| BF6 M16A4 [F] | not on page | 0.067 (900 rpm) | 30+1 | 2.2 empty | - |

Sources [read]: [Striker AR](https://fortnite.weirdgloop.org/w/Striker_AR/Infinite), [Flapjack](https://fortnite.weirdgloop.org/w/Flapjack_Rifle); [Apex](https://apexlegends.wiki.gg/wiki/Weapon); [M416](https://pubg.wiki.gg/wiki/M416), [SCAR-L](https://pubg.wiki.gg/wiki/SCAR-L); [FCAR](https://www.thefinals.wiki/wiki/FCAR); [Liberator](https://helldivers.wiki.gg/wiki/AR-23_Liberator); [GK2](https://deeprockgalactic.wiki.gg/wiki/Deepcore_GK2); [BF6 M16A4](https://battlefield.fandom.com/wiki/M16/Battlefield_6)
- Gears Lancer magazine: 60 (GoW1, 3, Judgment), 50 (GoW2, 4), 40 (Gears 5) [read][F] [Lancer](https://gearsofwar.fandom.com/wiki/Mark_2_Lancer_Assault_Rifle); reload 3.0 / 2.25 active / 1.8 perfect / 4.1 jammed (GoW1) [read][F] [Active Reload](https://gearsofwar.fandom.com/wiki/Active_Reload)

**Lever action**

| Game / gun | Damage (%) | Interval s | Mag | Reload s |
|---|---|---|---|---|
| Fortnite Lever Action Rifle (vaulted) [F] | 52-77 (26-39%), head 2.5x | 0.8 | 9 | 6.6-5.4 |
| Apex 30-30 Repeater (charges) | 39 uncharged, 53 charged (20-27%) | about 0.43 uncharged | 6-10 | per shell, no figure |
| Hunt Ranger 73 | 110 (73%) | cycle 1.2 | 15+1 | 16.4 |
| Hunt Centennial | 123 (82%) | cycle 1.6 | 9+1 | 15.5 |
| PUBG Win94 | 66 (66%) | 0.6 | 8 | per round, no figure |

Sources [read]: [FN Lever Action Rifle](https://fortnite.fandom.com/wiki/Lever_Action_Rifle) [F]; [Apex](https://apexlegends.wiki.gg/wiki/Weapon); [Ranger 73](https://huntshowdown.wiki.gg/wiki/Weapons/Ranger_73), [Centennial](https://huntshowdown.wiki.gg/wiki/Weapons/Centennial); [Win94](https://pubg.wiki.gg/wiki/Winchester_Model_1894). Hunt muzzle velocities 400 / 600 m/s, drop range 140.
- RDR2 Carbine Repeater: capacity 7; fire rate "Moderate", reload "High" (no numbers on the page) [read][F] [Carbine Repeater](https://reddead.fandom.com/wiki/Carbine_Repeater)

**Single-shot / heavy rifle**

| Game / gun | Damage (%) | Interval s | Mag | Reload s | Ballistics |
|---|---|---|---|---|---|
| Hunt Sparks | 149 (99%) | cycle 4.9 | 1 | 4.0 | 533 m/s |
| Hunt Martini-Henry | 143 (95%) | cycle 3.5 | 1 | 2.7 | 400 m/s |
| Hunt Nitro Express | 364 (243%) | cycle 0.7 | 2 | 4.8 | 550 m/s |
| Apex Kraber | 140 (70% of 200), head 280 | 2.4 | 4 | 3.2 / 4.3 | 29,500 u/s |
| Fortnite (C7) Heavy Impact [F] | 125-138 (63-69%), head 3x | 1.56 | 1 | 3.0-2.7 | 550 m/s, gravity 3.25, no falloff |
| Fortnite (C7) Hunting Rifle [F] | 86-105, head 2.75x | 1.25 | 1-2 | 2.1-1.8 | hitscan to 10 m, then projectile |
| PUBG Kar98k | 79 (79%) | 1.9 | 5 | 4.0 | 760 m/s |
| PUBG AWM | 105 (105%) | 1.85 | 5 | 4.6 / 2.75 | 945 m/s |

Sources [read]: [Sparks](https://huntshowdown.wiki.gg/wiki/Weapons/Sparks), [Martini](https://huntshowdown.wiki.gg/wiki/Weapons/Martini-Henry), [Nitro](https://huntshowdown.wiki.gg/wiki/Weapons/Nitro_Express); [Apex](https://apexlegends.wiki.gg/wiki/Weapon); [Heavy Impact](https://fortnite.fandom.com/wiki/Heavy_Impact_Sniper_Rifle), [Hunting Rifle](https://fortnite.fandom.com/wiki/Hunting_Rifle/High_Tier); [Kar98k](https://pubg.wiki.gg/wiki/Karabiner_98_Kurz), [AWM](https://pubg.wiki.gg/wiki/AWM)
- Gears Longshot: 1 round; reload 4.5 / 3.6 / 3.2 / 4.75 (normal/active/perfect/jam, GoW1) [read][F] [Active Reload](https://gearsofwar.fandom.com/wiki/Active_Reload)

**Marksman rifles**

| Game / gun | Damage (%) | Interval s | Mag | Reload s |
|---|---|---|---|---|
| Fortnite C8 Infinite Wall Warden DMR (top tier) | 64 (32%), head 1.85x, falloff from 50 m, projectile | 0.56 | 10 | 2.63 |
| Apex G7 Scout | 33 (17%) | 0.24 | 10-20 | 2.16 / 2.7 |
| Apex Longbow | 55 (28%) | 0.77 | 6-12 | 2.66 / 3.66 |
| PUBG SKS / Mini14 / SLR | 53 / 48 / 56 | 0.09-0.10 | 10-30 | 2.9-3.6 |
| Finals LH1 | 42 (17% of 250), falloff 35-45 m | 0.22 | 15 | 2.85 / 1.95 |
| HD2 R-63 Diligence | 165 (132%), 850 m/s | 0.17 | 25 | 2.83 / 2.35 |
| DRG M1000 | 55; charged shot +100%, costs 2 rounds | 0.25 | 8 | 2.55 |

Sources [read]: [Wall Warden](https://fortnite.weirdgloop.org/w/Infinite_Wall_Warden_DMR); [Apex](https://apexlegends.wiki.gg/wiki/Weapon); [SKS](https://pubg.wiki.gg/wiki/SKS), [Mini 14](https://pubg.wiki.gg/wiki/Mini_14), [SLR](https://pubg.wiki.gg/wiki/SLR); [LH1](https://www.thefinals.wiki/wiki/LH1); [Diligence](https://helldivers.wiki.gg/wiki/R-63_Diligence); [M1000](https://deeprockgalactic.wiki.gg/wiki/M1000_Classic)

**Miniguns, carried**

| Game | Damage | Rate | Ammo / heat | Spin-up | Movement |
|---|---|---|---|---|---|
| The Finals M134 | 11 (4.4% of 250), head 14.63; falloff 30-50 m to x0.40 | 1500 rpm | 300 mag, reload 5.0-5.25 s | required, no figure | aim and crouch 1.38 m/s (patch 12.7.0, up from 1.15 / 1.25) |
| Helldivers 2 M-1000 Maxigun | 80 (64% of 125), medium AP, 920 m/s | 1500 rpm | 1,000-round backpack, no reload | 0.5 s up, 0.5 s down | cannot move while firing; can turn and elevate |
| DRG Lead Storm | 10 per bullet | 15 bullets/s effective (stat shows 30 ammo/s) | 2,400 ammo; 9.5 s of fire to overheat, locked 10 s; cooling 1.5/s after 0.3 s | 0.7 s up, 2 s down | 50% speed while using |
| Fortnite Minigun | 19-21 (about 10%), head 1.5x, structure 30-33 | 12 /s | no magazine; overheats (cooldown 2.5 s) | - | hitscan, no first-shot accuracy |
| Gears Mulcher | - | 1200 rpm | 500 (250 in GoW4); about 100 rounds to overheat; manual coolant flush | hand crank | deployable for 180 degree arc |

Sources [read]: [Finals M134](https://www.thefinals.wiki/wiki/M134_Minigun), [Maxigun](https://helldivers.wiki.gg/wiki/M-1000_Maxigun), [Lead Storm](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun), [FN Minigun](https://fortnite.weirdgloop.org/w/Minigun), [Mulcher](https://gearsofwar.fandom.com/wiki/Mulcher) [F]
- The Finals developers: shortening spin-up risks making the minigun play like another LMG (patch 6.4.0 era) [search] [VideoGamer](https://www.videogamer.com/news/the-finals-update-6-4-0-patch-notes)

**Miniguns and machine guns, mounted**
- HD2 E/MG-101 HMG emplacement: 200 damage (40 vs durable), heavy penetration, 880 m/s; twin guns, 300 rounds each, 11 rounds/s combined, about 30 s of fire, no reload or repair; turns 360 degrees very slowly, about a 120 degree front cone without the slow base rotation [read] [HMG emplacement](https://helldivers.wiki.gg/wiki/E/MG-101_HMG_Emplacement)
- BF vehicle M134 (BF4): 2000 rpm, damage 20 falling to 10 at 200-300 m [read][F] [BF4 M134](https://battlefield.fandom.com/wiki/M134_Minigun/Battlefield_4). BF3: no spin-up, overheats [read][F] [BF3](https://battlefield.fandom.com/wiki/M134_Minigun/Battlefield_3)
- BF2 heat model: heat 0 to 1; heavy MGs +0.02 per shot, cool 0.4/s, 3 s penalty; the M134 +0.01 per shot (100 rounds to overheat [computed]); mounted LMGs +0.01 [read][F] [Cooldown](https://battlefield.fandom.com/wiki/Cooldown). The BF2 M2 box says "overheat every 3 seconds", 450 rpm, which does not match 50 shots (6.7 s) [read][F] [M2](https://battlefield.fandom.com/wiki/M2_Browning); conflict unresolved.
- BF1 Maxim: unlimited ammo, overheats, carriage version has a bulletproof gunshield and limited traverse; pintle version has no shield [read][F] [Maxim](https://battlefield.fandom.com/wiki/Maxim_MG)
- Star Wars BF2 (2017) DC-15LE (heavy): 16 to 10 damage, 700 rpm, falloff 20-40 m [read][F] [DC-15LE](https://battlefront.fandom.com/wiki/DC-15LE); 0.018 heat per shot, 0.1/s passive cooling, 5 s delay, 2.5 s vent [search][F] [Weapon Statistics](https://battlefront.fandom.com/wiki/Weapon_Statistics/DICE). DLT-19: 17 to 13 damage, 700 rpm in one box, 16-10 / 600 rpm in another; T-21: 65 damage, 180 rpm, no falloff (BF2 box) [read][F] [T-21](https://battlefront.fandom.com/wiki/T-21)

**Single-use rocket and reloadable launchers**

| Game / launcher | Damage | Splash radius | Shots / reload | Speed | Extra |
|---|---|---|---|---|---|
| HD2 EAT-17 (single use) | 2000 direct + 150 explosion | 1.5 m full, 3 m edge | 1, discarded; 2 tubes per call, 70 s cooldown | 200 m/s | backblast 15 damage, 1-6 m |
| HD2 GR-8 recoilless | 3200 HEAT + 150; HE mode 750 + 800 | 1.5 / 3 m (HEAT) | 1 + 5 spares; 6.1 s (5.5 upgraded, 1.7 with a helper) | 250 m/s | backblast 2-6 m knocks down, no damage |
| Finals RPG-7 | 110 (44% of 250) | 1.5 m full, 5.5 m edge, linear to 0; 3 m vs environment | 1; reload 2.15 s, 45 s cooldown | - | self damage 1.8x what an enemy would take; no arming figure |
| Fortnite C8 Rocket Launcher | 74-137 (37-69%), no headshot | - | 1; 4.55-2.45 s; 0.75 /s | slow projectile | structure 270-330 |
| PUBG Panzerfaust (single use) | changed 34 to 32 in Update 38.1 (which damage figure is unclear) | 6 m (launch value) | 1, tube discarded | "pretty quickly" | backblast 3 m; explodes if shot mid-air; zero 60/100/150 m |

Sources: [EAT-17](https://helldivers.wiki.gg/wiki/EAT-17_Expendable_Anti-Tank), [GR-8](https://helldivers.wiki.gg/wiki/GR-8_Recoilless_Rifle) [read]; [RPG-7](https://www.thefinals.wiki/wiki/RPG-7) [read]; [FN Rocket Launcher](https://fortnite.weirdgloop.org/w/Rocket_Launcher) [read]; [Panzerfaust](https://pubg.wiki.gg/wiki/Panzerfaust) [read], [PUBG news](https://pubg.com/news/9273) [search]
- HD2 AT-12 anti-tank emplacement: 1300 damage, 625 m/s, blast 3/6 m, 300 health [read] [AT-12](https://helldivers.wiki.gg/wiki/E/AT-12_Anti-Tank_Emplacement)
- BF4 RPG-7: 4+1 rockets (6+1 with the specialization), 24-34% vs heavy vehicles, up to 59% rear, iron sights zeroed at 50 m [read][F] [BF4 RPG-7](https://battlefield.fandom.com/wiki/RPG-7/Battlefield_4)

**Grenade launchers**

| Game / gun | Damage | Radius | Mag / reload | Speed / arming |
|---|---|---|---|---|
| HD2 GL-21 | 400 (320% of 125) | 3.5 m full, 7.5 m edge | 10; 3.55 s empty, 3.0 tactical; 160 rpm | 100 m/s; arms at 7 m |
| Finals MGL32 | 83 direct | inner 2 m | 6; 3.1 / 2.85 s; 90 rpm | - |
| Fortnite (vaulted) [F] | 67-77, structure 190-220 | - | 6; 3.15-2.7 s; 1 /s | - |
| DRG PGL | 110 | 2 m full, 3 m edge (min 50%) | 1; 2 s; 9 ammo | 30 m/s; friendly fire 50% |
| Gears Boomshot | cluster, 3-5 bomblets | - | 1; 2.5 normal, 1.5 perfect; 6 ammo (12 in GoW1-2) | - |
| Tarkov 40x46 HE | "199" per the table's damage column | 1-7 m (1-5 HEDP, 1-8 M441) | - | 76 m/s; fuze column 0.04 or 0.26 s |

Sources [read]: [GL-21](https://helldivers.wiki.gg/wiki/GL-21_Grenade_Launcher), [MGL32](https://www.thefinals.wiki/wiki/MGL32), [FN Grenade Launcher](https://fortnite.fandom.com/wiki/Grenade_Launcher) [F], [PGL](https://deeprockgalactic.wiki.gg/wiki/Deepcore_40mm_PGL), [Boomshot](https://gearsofwar.fandom.com/wiki/Boomshot_Grenade_Launcher) [F], [Tarkov 40x46mm](https://escapefromtarkov.fandom.com/wiki/40x46mm) [F]
- Other HD2 arming distances: GL-52 4 m, RL-77 Airburst 1 m, PLAS-45 1 m [read] [GL-52](https://helldivers.wiki.gg/wiki/GL-52_De-Escalator), [RL-77](https://helldivers.wiki.gg/wiki/RL-77_Airburst_Rocket_Launcher), [PLAS-45](https://helldivers.wiki.gg/wiki/PLAS-45_Epoch)

**Stun, flare, sedative**
- PUBG Stun Gun: 1 shot per load, 3 uses; immobilises players and vehicles; a stunned player can still fire but cannot turn; wiki says range "up to 100 meters" (looks odd, treat with care); a pan blocks it [read] [Stun Gun](https://pubg.wiki.gg/wiki/Stun_Gun). No stun duration.
- PUBG Flare Gun: 1 shot, 3.5 s; calls an air drop when fired up to 200 m; does no damage to players [read] [Flare Gun](https://pubg.wiki.gg/wiki/Flare_Gun)
- Fortnite Flare Gun: 60 impact + 10 fire, 1 shot, 1.6 s reload, reveals targets 15 s [read][F] [FN Flare Gun](https://fortnite.fandom.com/wiki/Flare_Gun)
- RDR2: sedative varmint cartridges work only in the Varmint Rifle (14 capacity), online, to sedate animals for a quest giver [read][F] [Ammo](https://reddead.fandom.com/wiki/Ammo_in_Redemption_2), [Varmint Rifle](https://reddead.fandom.com/wiki/Varmint_Rifle)

**Cross-game systems asked about**
- Fortnite first-shot accuracy is per gun: on for Striker AR, Flapjack, Crown Holder, Hammer AR, Wall Warden; off for SMGs and the Minigun. Damage and structure damage rise with rarity, reload falls [read] [weirdgloop pages above]
- Apex time to kill (body): 100 HP vs 200 HP: Havoc 0.45 / 0.98 s, Flatline 0.50 / 1.10, R-301 0.52 / 1.11 [read] [Apex Weapon](https://apexlegends.wiki.gg/wiki/Weapon)
- Finals M134 time to kill: 0.60 s Light, 0.88 Medium, 1.16 Heavy, body, fully spun [read] [M134](https://www.thefinals.wiki/wiki/M134_Minigun)
- Battlefield 6 official: close-range TTK for automatics 200-300 ms; velocity and drop fall off noticeably past 150 m [read] [EA gunplay](https://www.ea.com/en/games/battlefield/battlefield-6/news/bf-combat-gunplay)
- Borderlands 2 / Pre-Sequel element multipliers (flesh / shield / armor), normal mode: none 100/100/80; explosive 100/80/100; fire 150/75/75; shock 100/200/100; corrosive 90/75/150. Harder mode: fire 175/40/40; shock 100/250/100; corrosive 60/40/175. Borderlands 3 normal: fire 150/70/70; shock 80/200/80; corrosive 80/70/150; radiation 100/120/70; cryo 100/70/120 [read][F] [Elemental damage](https://borderlands.fandom.com/wiki/Elemental_damage)
- Borderlands makers: Jakobs never elemental, high damage, slow; Tediore throws the gun to reload, discarding remaining ammo, thrown damage grows with it; Maliwan only elemental [read][F] [Manufacturer](https://borderlands.fandom.com/wiki/Manufacturer)
- Cyberpunk 2077: headshot default +100%; fully charged tech weapon default +25%; each shot drains stamina and reduces handling [read][F] [Stats](https://cyberpunk.fandom.com/wiki/Cyberpunk_2077_Stats). Power weapons ricochet 5% by default, up to 100% with cyberware (66% shotguns); smart rounds home inside a tracking box and fly slower; tech weapons charge to penetrate cover and take no suppressor [read][F] [Weapons](https://cyberpunk.fandom.com/wiki/Cyberpunk_2077_Weapons)
- Destiny machine-gun frames: Rapid-Fire 900 rpm, Adaptive 450, High-Impact 360 [read] [Machine Gun](https://www.destinypedia.com/Machine_Gun). Rocket frames: Adaptive/Aggressive about 10% more damage than High-Impact and 20% more than Precision [search] [GamersDecide](https://gamersdecide.com/articles/destiny-2-best-rocket-launchers-2). Reload-stat perks give duration multipliers 0.985 to 0.925 by stack [search] [Rapid Hit](https://d2.destinygamewiki.com/wiki/Rapid_Hit)
- Tarkov: penetration chance comes from armour class, remaining durability % and ammo penetration; impact angle does not matter (helmets can ricochet); a penetrating hit loses 0-40% damage (about 20% typical); a stopped hit passes a small "blunt" share; minimum 1 durability lost per hit; destructibility aramid 0.1875, UHMWPE 0.3375, combined 0.375, titan 0.4125, aluminium 0.45, steel 0.525, ceramic 0.6, glass 0.6 [read][F] [Ballistics](https://escapefromtarkov.fandom.com/wiki/Ballistics)
- Tarkov ergonomics sets ADS speed, ADS noise and ADS stamina drain; weight sets stamina drain and ADS speed [read][F] [Performance modifiers](https://escapefromtarkov.fandom.com/wiki/Performance_modifiers)
- Tarkov malfunctions: none mechanical above 93% durability; misfire, failure to eject, failure to feed, jammed bolt; overheating in four visible stages ending in a jam [read][F] [Malfunctions](https://escapefromtarkov.fandom.com/wiki/Weapon_malfunctions)
- Rainbow Six Siege: shield carriers move 10% slower (Blitz 20%) with action-time penalties, legs exposed standing, shield on the back still protects the back, secondary weapon only, no hip fire [read][F] [Ballistic Shield](https://rainbowsix.fandom.com/wiki/Ballistic_Shield). Limb damage modifiers 50-70% by class (Y10S2, reverted in Y10S4.1) [read/search] [Ubisoft](https://www.ubisoft.com/en-gb/game/rainbow-six/siege/news-updates/8dJbwMqIt5Y8lZgwJRjWZ/y10s2-designers-notes)
- Call of Duty: BO7 preseason sprint-to-fire, one AR 190 to 210 ms (tactical sprint 300 to 320), another 230 to 250, one SMG 210 to 220; launch notes raised jump ADS penalty 30% to 40% and jump sprint-to-fire 35% to 45% on ARs [search] [BO7 patch notes](https://www.callofduty.com/patchnotes/2025/11/call-of-duty-black-ops-7-preseason-patch-notes). MW4 Season 1 Hardcore health 30 to 22 [search] [MW4 S1](https://callofduty.com/patchnotes/2026/11/call-of-duty-modern-warfare-4-season-1-patch-notes). MW4 riot shield is a field upgrade that can break and can be planted as cover [read][F] [Riot Shield](https://callofduty.fandom.com/wiki/Riot_Shield)
- PUBG muzzle velocities (m/s): AKM 715, M416 880, M16A4 900, M249 915, DP-28 840, MG3 820, Mini14 990, VSS 330, Tommy 280 [read] [Weapon stats](https://pubg.wiki.gg/wiki/Weapon_Stats_for_PLAYERUNKNOWN%27s_BATTLEGROUNDS) (per-weapon pages)

### Inferences
- [inference] Suggested "normal band" per trigger pull, unarmoured, from the PvP-style rows (Apex, Fortnite, Finals): pump shotgun 40-60% every 0.75-1.3 s; semi/auto shotgun 28-47% every 0.3-0.45 s; burst bullet 8-15%; auto bullet 6-12% every 0.07-0.16 s; lever action 20-40% every 0.4-0.8 s; marksman 17-32% every 0.2-0.8 s; heavy single shot 60-100% every 1.5-2.5 s; minigun bullet 4-10% at 12-25 per second; rocket 40-70% direct. PUBG, Hunt and HD2 sit far above these because time to kill there is very short or the guns are tuned against monsters.
- [computed] Tarkov grenade fuze 0.26 s at 76 m/s would be about 20 m of flight; reading that column as an arming delay is my interpretation.
- [inference] For our roster the movement penalty that games actually apply to heavy guns is large: 50% (DRG), no movement at all (HD2 Maxigun), about 1.4 m/s (Finals).

### Gaps
- Net gun and dart-rifle numbers: nothing new found; rely on round two and other researchers.
- Sprint/ADS movement penalty for most guns outside those listed; effective range for most classes (only falloff starts).
- GTA V minigun and RDR2 numeric stat bars did not extract; GTA weapons.meta belongs to the other researcher.
- Squad, Insurgency: Sandstorm, Ready or Not: no weapon, emplacement or armour tables obtained (refusals noted above; search found nothing usable).

## Q2. Which earlier-round numbers are confirmed, corrected, or still unfound?

### Takeaway
The round-one Apex table matches the current wiki on every row checked except the Charge Rifle. Arming distance, mounted-gun heat, minigun movement penalty, current Fortnite stats and launcher reloads are now sourced; Fortnite bloom, Battlefield suppression values, Battlefront window widths and bolt speeds, and most Call of Duty milliseconds are still unfound.

### Cited Findings
- **Confirmed [read]:** R-301 13/23, 810 rpm, mag 21, 2.4/3.2; Flatline 18/32, 600, 19, 2.4/3.1; Hemlok 19/33, 384 single, 18; R-99 14/18 max (11/14 min), 1080, 30, 1.62/2.21; Volt 15/19, 720, 19; Spitfire 18/27, 540, 35; Devotion 16/24, 900, 48; G7 33/58, 252, 10; Triple Take 63/111, 81, 6; Longbow 55/124, 78, 6; Kraber 140/280, 25, 4; Peacekeeper 99/126, 51, 5; Mastiff 90/114, 79, 5; Wingman 45/97, 156, 6; RE-45 12/18, 780, 18 [Apex Weapon](https://apexlegends.wiki.gg/wiki/Weapon)
- **Corrected:** Apex Charge Rifle is now body 75-110, head 150-220, mag 4-8, reload 3.5/4.6 (earlier row read "75-150 / 150") [read] [Apex Weapon](https://apexlegends.wiki.gg/wiki/Weapon)
- **Corrected:** Fortnite "current" values from Chapter 7 (Deadeye, Enforcer) are a previous chapter; Chapter 8 loot differs [read] [Infinite: Season 1](https://fortnite.weirdgloop.org/w/Infinite:_Season_1)
- **Corrected / qualified:** Gears perfect-reload damage bonus varies by game: about 8% (wiki, original game) [F], 30% (Gears 3 and 4, Prima) [search], 10% on E-Day after 2026-12-10 [prior] [Active Reload](https://gearsofwar.fandom.com/wiki/Active_Reload), [Prima](https://primagames.com/eguides/gears-of-war-4-eguide/campaign-arsenal/primary-weapons)
- **Now found:** Gears reload times in seconds (Q1) [F]; Fortnite sniper projectile 550 m/s, gravity 3.25 [F]; mounted and carried minigun heat/spin (Q1); arming distances (HD2 1-7 m); Borderlands element table [F]; Cyberpunk headshot and charge multipliers [F]; BF4 M16A4 velocity and spread [F]; BF6 M16A4 magazine 30+1 [F]
- **Unchanged:** E-Day has four mod slots per gun and every reloadable weapon gets a damage bonus on a good active reload [read][F] [E-Day](https://gearsofwar.fandom.com/wiki/Gears_of_War:_E-Day)

### Inferences
- [inference] Round two's "no numbers for gun shields" is only partly closed; see Q3. Nothing found gives a minigun-mounted shield's damage reduction.

### Gaps
- Fortnite bloom/spread numbers and weapon-mod percentages: both wikis describe them in words only.
- Battlefield: suppression magnitudes (qualitative only), falloff and velocity tables for BF1/V/2042/6, BF6 reload tables; stationary-gun arc degrees.
- Battlefront II: active-cooling window widths, bolt speeds, sentry heat and shield health.
- Call of Duty: full ADS / sprint-to-fire tables, launcher and underbarrel stats, riot shield hit points, health for standard modes.
- Borderlands part bonus percentages (parts pages list parts with empty effect cells) and rarity scaling; Borderlands 4 gimmick numbers.
- Cyberpunk stamina cost per shot and tech penetration values.
- Destiny stat-to-seconds curves, heavy grenade launcher and rocket damage, PvE/PvP scalars.
- Siege post-rework attachment percentages, destruction tiers, launcher gadgets.
- Tarkov flashlight/laser behaviour, recoil formula.
- Hunt health and damage multipliers from a primary source.
- Apex per-weapon bullet gravity; PUBG drag curves; PUBG M79 damage and radius.
- Gears E-Day full weapon table; Torque Bow charge time; Mulcher damage.

## Q3. What attachment values (percentages) are typical for each attachment type?

### Takeaway
Typical sizes are: recoil parts 10-25%, hip-fire/laser parts 10-35%, reload parts 3-10% (small) or 30% (dedicated), sight/ADS changes plus or minus 10-22%, extended magazines +33 to +50%, shotgun choke 20-25% less spread. Gun shields are rare as attachments; the one clear gun-mounted example absorbs 40 damage and recharges in 10 s.

### Cited Findings

**Apex (tiers 1/2/3)**
- Barrel stabilizer: vertical and horizontal kick -5/-10/-15%, random vertical -20/-25/-30%; a second weapon group -10/-15/-20% on random yaw [read] [Barrel Stabilizer](https://apexlegends.wiki.gg/wiki/Barrel_Stabilizer)
- Laser sight: hip spread and per-shot bloom -10/-20/-30%, moving-spread gain -10/-15/-20%, spread recovery +10/+20/+30% (was -20/-40/-60 before Season 20) [read] [Laser Sight](https://apexlegends.wiki.gg/wiki/Laser_Sight)
- Stock: reload -3.3/-6.7/-10%, holster -15/-20/-25%, ADS time -15/-20/-25%, sway -15/-25/-45%. Sniper stock: ADS -10/-15/-20%, sway -30/-50/-80% [read] [Standard Stock](https://apexlegends.wiki.gg/wiki/Standard_Stock), [Sniper Stock](https://apexlegends.wiki.gg/wiki/Sniper_Stock)
- Shotgun bolt: fire rate x1.15/1.25/1.35 (EVA-8 +10/15/20%) [read] [Shotgun Bolt](https://apexlegends.wiki.gg/wiki/Shotgun_Bolt)
- Extended mag (R-301): 21 base, then 23/28/31 (+10/33/48% [computed]) [read] [Apex Weapon](https://apexlegends.wiki.gg/wiki/Weapon)
- Gun Shield Generator (hop-up): a shield appears in front while aiming down sights; absorbs 40 damage; restores fully after 10 s; one shared pool across weapons; small gap lets precise shots past it. Removed from several guns in Season 28 (Feb 2026); the page lists M600 and Rampage among compatible guns [read] [Gun Shield Generator](https://apexlegends.wiki.gg/wiki/Gun_Shield_Generator)

**PUBG** (all [read], one wiki infobox each under [Attachments](https://pubg.wiki.gg/wiki/Attachments); several pages date from 2019-2023)

| Part | Effect |
|---|---|
| Compensator AR | recoil pattern -25%, horizontal -10%, vertical -15%, base spread -10% |
| Compensator sniper | pattern -25%, horizontal and vertical -20% |
| Compensator SMG | pattern -25%, horizontal -20%, vertical -25% |
| Flash hider | pattern, horizontal, vertical -10% |
| Suppressor | deviation -5% |
| Vertical grip | pattern -20%, vertical -15% |
| Angled grip | pattern -20%, horizontal -15%, "ADS speed +10%", sway +20%, kick +5% |
| Half grip | pattern -20%, vert/horiz -8%, recovery +10%, sway +20%, kick +15% |
| Light grip | pattern, kick, sway -20% |
| Thumb grip | vertical -5%, pattern -20%, sway -20%, ADS speed +30% |
| Tactical stock | pattern -20%, ADS speed +10%, recovery +5%, kick and sway -10%, deviation -5% |
| Cheek pad | vertical and kick -20%, sway -15% |
| Laser sight | deviation -30% (handguns -70%) |
| Bullet loops (shotgun, Win94, Kar98k) | reload time -30% |
| Quickdraw mags | reload -30% (the AR one says -60%, probably a wiki error) |
| Choke / duckbill | spread -25% / -20% (duckbill: less vertical, more horizontal) |
| Holo / canted / 2x / 3x sight | ADS speed +20 / +20 / +10 / +10% |
| 6x / 8x / 15x scope | ADS speed -20 / -20 / -22% |

- PUBG extended mags: AR 30 to 40, SMG 25 to 35, Vector 19 to 33, DMR 10 to 20, AWM 5 to 7, M249 75 to 150 [read] [weapon pages](https://pubg.wiki.gg/wiki/Weapons)

**Battlefield 4 [F]** (all [read])
- Vertical grip: moving minimum spread -50%, spread recovery -33% [Vertical Grip](https://battlefield.fandom.com/wiki/Vertical_Grip)
- Angled grip: first-shot recoil -33%, spread recovery -33% [Angled Grip](https://battlefield.fandom.com/wiki/Angled_Grip)
- Muzzle brake: vertical recoil -10%, per-shot spread +12.5% [Muzzle Brake](https://battlefield.fandom.com/wiki/Muzzle_Brake)
- Heavy barrel: max ADS spread -50%, recoil +33% [Heavy Barrel](https://battlefield.fandom.com/wiki/Heavy_Barrel)
- Laser: hip accuracy +33% (green variant: 25% less hip penalty); can blind [Laser Sight](https://battlefield.fandom.com/wiki/Laser_Sight)
- Suppressor: velocity cut (about 30-50% in BF3, under 360 m/s), more drop, hidden on minimap [Suppressor](https://battlefield.fandom.com/wiki/Suppressor)
- Flash hider: aimed spread recovery 17% slower [Flash Suppressor](https://battlefield.fandom.com/wiki/Flash_Suppressor)
- Bipod: deploys when prone or against cover; more accuracy, less recoil, mostly on heavy guns; lasts while stationary and limits aim arc; BF1 removed the turn limit and made recoil near zero on most LMGs [Bipod](https://battlefield.fandom.com/wiki/Bipod)

**Other**
- BF6 hollow point / synthetic tip: automatic headshot multiplier from 1.50-1.75 to 1.57-1.8 [read] [EA](https://www.ea.com/en/games/battlefield/battlefield-6/news/bf-combat-gunplay)
- Cyberpunk 2077: muzzle brakes about +12.5-15% recoil reduction with -3% crit; suppressors -10 to -20% damage with +100-150% stealth damage; barrel/muzzle range +5 to +60%; sights ADS time -5 to -15%; sway parts -10 to -35% [read][F] [Attachments](https://cyberpunk.fandom.com/wiki/Cyberpunk_2077_Attachments_and_Modifications) (the extract lost which line belongs to which part; only the listed pairings are safe)
- Fortnite mods (words only): drum mag bigger but slower reload, speed mag faster reload, angled grip faster ADS, laser better hip fire, speed grip faster aim-walk, suppressor hides flash with slightly more falloff [read] [Weapon Mods](https://fortnite.fandom.com/wiki/Weapon_Mods) [F]
- DRG minigun mods show the heat trade-offs: -0.4 s spin-up; +1.5 cooling and -0.15 s cooling delay; -5 s overheat duration; hot bullets burn above 50% heat; kill removes 0.6 heat [read] [Lead Storm](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun)
- Shields elsewhere: Finals Riot Shield (handheld, not a gun part) blocks bullets and explosions from the front while raised and stops sprint and crouch [read] [Riot Shield](https://www.thefinals.wiki/wiki/Riot_Shield); BF1 Maxim carriage shield and Siege -10% speed are in Q1.

### Inferences
- [computed] Median effect by type over the sourced values: muzzle recoil parts about 10-20%; grips 15-33% on one axis, often paid for on another; lasers 20-33% on hip fire; stocks 10-25% on handling; reload aids 10-30%; chokes 20-25%.
- [inference] A minigun shield with a real effect has a sourced template: a damage-absorbing front pool (Apex 40 of 200, i.e. 20% of health, 10 s recharge) or a solid plate that blocks frontal hits (Maxim, riot shields) paid for with speed or traverse. Both are directional.

### Gaps
- No source for side-saddle / stock ammo holder beyond PUBG bullet loops, gas canisters, night-vision scope effects, flashlight effects, mounted rod, or underbarrel launcher handling penalty.
- No sourced percentage for any weapon-mounted minigun shield's coverage.
