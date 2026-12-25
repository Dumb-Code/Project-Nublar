# Gun design in shooters that round one did not cover (checked 2026-12-25)

Tags: **[read]** = page or file fetched this session (WebFetch returns a condensed answer; long pages were cut at 100,000 characters). **[summary]** = search-result summary only, check before quoting. **[inference]** = my own reasoning. Many [summary] sources are guide sites or forums and are marked as such.

Version anchors: CS2 `weapons.vdata` from SteamDatabase/GameTracking-CS2 `master`, downloaded 2026-12-25; CS2 reload change 19 March 2026; The Finals patch 12.7.0 (10 Dec 2026); Helldivers 2 wiki pages state 01.008.001 (MG-43) and a stale 1.003.101 (recoilless); DRG wiki page stale (Season 05); TF2 wiki values are community-tested; Hunt: Showdown 2.9 (Sept 2026), numbers not verified.

## Key question 1: What does each game add? (distinct rules and numbers)

### Takeaway
The new transferable ideas are: stop-to-shoot accuracy with seeded recoil (CS2), discard-on-reload as a high-stakes option (CS2 March 2026, Helldivers 2), penetration tiers with coloured hit markers (Helldivers 2), heat as a minigun's only ammo limit (Deep Rock), and power weapons as timed map pickups (Splitgate, UT).

### Cited Findings

#### Counter-Strike 2
All from [weapons.vdata](https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata) **[read]** (raw game data):

| Weapon (internal id) | Dmg | Cycle s (RPM) | Mag / reserve value | Price / kill award | Move speed (u/s) | Inaccuracy stand / move / jump | "No attack after reload start" s |
|---|---|---|---|---|---|---|---|
| AK-47 | 36 | 0.10 (600) | 30 / 3 | 2700 / 300 | 215 | 0.0064 / 0.175 / 0.141 | 2.47 |
| M4A4 (`m4a1`) | 33 | 0.09 (667) | 30 / 4 | 2900 / 300 | 225 | 0.0049 / 0.138 / 0.097 | 3.07 |
| AWP | 115 | 1.455 (41) | 5 / 2 | 4750 / 100 | 200, 100 scoped | unscoped 0.081, scoped 0.002 / 0.176 / 0.134 | 3.67 |
| SSG 08 | 88 | 1.25 (48) | 10 / 2 | 1700 / 300 | 230 | scoped 0.003 / 0.123 / 0.006 | 3.7 |
| Desert Eagle | 53 | 0.225 (267) | 7 / 3 | 700 / 300 | 230 | 0.0042 / 0.048 / - | 2.2 |
| Nova (pump) | 26 x 9 | 0.88 (68) | 8 / 32 | 1050 / 900 | 220 | pellet spread 0.04 | 0.47, single shells |
| XM1014 | 20 x 6 | 0.35 (171) | 7 / 32 | 2000 / 600 | 215 | spread 0.038 | 0.6, single shells |
| Negev | 35 | 0.075 (800) | 150 / 2 | 1700 / 300 | 150 | 0.010 / 0.159 / 0.292 | 5.7 |
| M249 | 32 | 0.08 (750) | 100 / 2 | 5200 / 300 | 195 | 0.0077 / 0.156 / 0.279 | 5.7 |
| Zeus taser | 500 | - | 1 / 0 | 200 / 100 | 230 | range 120 u | - |
| HE grenade | 99 | - | - | 300 / 300 | 245 | throw 750 u/s | - |

- Headshot multiplier 4.0 (Deagle 3.9). AK: armour ratio 1.55, penetration 2.0, range modifier 0.98. Each gun has a fixed `m_nRecoilSeed` (AK 223), recoil magnitude 30 and angle variance 70; standing recovery 0.368 s. Shotguns also carry a non-zero `m_nSpreadSeed`; rifles have 0. Hit slowdown ("tagging") fields are per gun: AK large 0.4 / small 0.55, AWP 0.35 / 0.4, Nova 0.4 / 0.45. Same file.
- Since 19 March 2026 a reload throws away the rounds left in the magazine; reported reserve cuts include AWP 30 to 10 rounds; reception largely negative. [PC Gamer](https://www.pcgamer.com/games/fps/counter-strike-2-introduces-the-games-biggest-shake-up-in-years-now-when-reloading-you-lose-all-the-mags-remaining-ammo) **[read headline/date only]**, [GamesRadar](https://www.gamesradar.com/games/fps/valve-thinks-reloading-in-counter-strike-2-needed-higher-stakes-after-27-years-so-early-reloads-now-delete-all-leftover-ammo-in-a-clip/), [TechPowerUp](https://www.techpowerup.com/347532/counter-strike-2-changes-decades-old-magazine-reloading-rule) **[summary]**
- Sub-tick timestamps inputs between ticks; players still have to stop before shooting (counter-strafe). [turbosmurfs guide](https://turbosmurfs.gg/article/how-to-counter-strafe-in-cs2) **[summary, guide site]**
- Spray pattern is fixed per weapon; AK climbs about 9-10 bullets, then swings left and back. [op.gg viewer](https://op.gg/cs2/spray-patterns/ak47) **[summary]**

#### Valorant
- Vandal 160 head / 40 body / 34 legs, no falloff, 25 mag; Phantom 156 / 39 / 33 with falloff, 30 mag; both 2900 credits, medium wall penetration, 2.5 s reload. Phantom about 11 rounds/s, Vandal 9.75 (other sites say 9.25). [Dotesports](https://dotesports.com/?p=245063), [Diamondlobby](https://diamondlobby.com/valorant/phantom-vs-vandal/) **[summary]**
- Riot's own data: nearly half of Phantom kills are within 15 m; the Vandal's one-shot headshot at any range keeps it the most-picked rifle. Two near-identical guns stay distinct by one rule (falloff vs none). [Riot data drop](https://playvalorant.com/en-us/news/dev/valorant-data-drop-phantom-vs-vandal/) **[read]**
- Riot separates hit "correctness" from "clarity" (can the player read the shot) [Riot](https://playvalorant.com/en-gb/news/dev/the-state-of-hit-registration/) **[summary]**; blood/spark effects placed on the body part actually hit and following the target [Dotesports](https://dotesports.com/?p=287195) **[summary]**
- Riot has repeatedly raised moving-shot penalties to force deliberate movement. [vlr.gg](https://www.vlr.gg/423366/patch-9-10-brings-new-changes-to-valorant) **[summary]**

#### Overwatch / Overwatch 2
- Netcode "basically always favours the shooter" (Blizzard's Ford and Orwig as quoted). [PCGamesN](https://www.pcgamesn.com/overwatch/cute-stickers-and-little-cups-help-explain-the-overwatch-netcode) **[summary]**; talk listing: [GDC 2017, Timothy Ford](https://gdcvault.com/play/1024001) **[summary, talk not watched]**
- Players report large projectile widths (smallest about 0.1 m-scale) and that projectiles mostly have no falloff while hitscan does. [Blizzard forum table](https://us.forums.blizzard.com/en/overwatch/t/projectil-hitbox-sizes-width-table/454600) **[summary, forum]**

#### Team Fortress 2
- Rocket launcher: projectile about 1100 HU/s (about 21 m/s), no gravity; 90 base, 112 point-blank; 50% damage at the splash edge (about 2.8 m); self-damage 27-89 (27-46 rocket jump); clip 4, shell-by-shell reload 0.92 s then 0.8 s; fire interval 0.8 s. [wiki](https://wiki.teamfortress.com/wiki/Rocket_Launcher) **[read]**
- Grenade launcher: about 1216 HU/s, 2.3 s fuse, splash 146 HU, direct 100, self 38-73, clip 4, reload 1.24 s then 0.6 s. A grenade that has bounced no longer bursts on contact, only on the fuse (so direct hits are rewarded, bank shots are dodgeable). [wiki](https://wiki.teamfortress.com/wiki/Grenade_Launcher) **[read]**
- Minigun: spin-up 0.75 s, spin-down 1.15 s (1.4 s after alt-fire spin); about 47% speed while spun, no movement while crouched; 0.105 s interval x 4 bullets of 9; 200 ammo, no reload; damage and spread penalty 50% on first spin, gone after 1 s. [wiki](https://wiki.teamfortress.com/wiki/Minigun) **[read]**
- Sniper rifle: body 50 to 150 by charge (0.3 s delay, charge starts at 1.0 s, full at 3.0 s), head 150 to 450, no headshot for 0.2 s after zoom, 27% speed scoped, 1.5 s between shots. [wiki](https://wiki.teamfortress.com/wiki/Sniper_Rifle) **[read]**
- Some rule sets switch random pellet spread off for a fixed grid. [forum](https://us.forums.blizzard.com/en/overwatch/t/so-does-shotguns-have-patterns-now-similar-to-shotguns-in-apex-legends/546454) **[summary, secondhand]**

#### Quake III / Unreal Tournament / Splitgate
- Quake III (ioquake3 source): machinegun 7 (5 in team modes), shotgun 10 per pellet, railgun 100 hitscan that pierces up to 4 entities, lightning 8 per hit. [g_weapon.c](https://sources.debian.org/src/ioquake3/1.36%2Bsvn2287-1/code/game/g_weapon.c) **[read]**
- UT99: 13 weapons, each with an alternate fire; the Shock Rifle's primary beam detonates its own slow orb. [Wikipedia](https://Www.Wikipedia.org/wiki/Unreal_Tournament) **[summary]**
- UT pickups respawn on timers, stronger items longer [Liandri Archives](https://liandri.beyondunreal.com/Respawning); one guide gives 27 s for weapons in online deathmatch [ludo.guide](https://www.ludo.guide/guide/unreal-tournament/unreal-tournament-part-10) **[summary]**
- Splitgate (2 / Arena Reloaded): six limited-ammo power weapons that cannot be put in loadouts, spawning at fixed spots on a timer. [wiki](https://splitgatearenareloaded.wiki.gg/wiki/Weapons) **[summary]**

#### Half-Life: Alyx
- Correct chambering creates mastery (reload with one round left to skip cocking); the shotgun loads two shells per reach, which halved reload time. [Road to VR](https://roadtovr.com/these-details-make-half-life-alyx-unlike-any-other-vr-game-inside-xr-design/2/) **[summary]**

#### Escape from Tarkov (Arena Breakout: nothing found)
- Each round has its own penetration value, checked against armour class and remaining armour durability; penetration and damage fall as the bullet flies. [guide](https://ggrecon.com/guides/escape-from-tarkov-penetration) **[summary]**
- Mechanical malfunctions do not occur above 93% durability; hard jams only at about 5% and below; misfire, failure to eject/feed, jammed bolt, plus overheat stages (accuracy loss, then guaranteed malfunction). [wiki](https://escapefromtarkov.fandom.com/wiki/Weapon_malfunctions) **[summary]**
- Ergonomics drives aim-down-sights speed, aiming noise and aim stamina drain. [wiki](https://escapefromtarkov.fandom.com/wiki/Weapon_mods) **[summary]**

#### Hunt: Showdown
- Audio is built for information: gunshots carry across the whole map, attenuate realistically, are never faked, so a shot always means a player; guns are meant to sound "beefy" (power for the shooter, fear for the target). [PlayStation Blog](https://blog.playstation.com/?p=221483) **[read]**
- 17 custom ammo types at update 1.5, designed as side-grades; single-shot guns can carry two types. [TheSixthAxis](https://www.thesixthaxis.com/2021/03/10/hunt-showdown-update-1-5-custom-ammo/) **[summary]**
- Sparks single-shot rifle: 149 damage (hunters have 150, so one body hit leaves 1 HP), 4 s reload, 533 m/s, FMJ ammo 370 m/s. [fandom](https://huntshowdown.fandom.com/wiki/Sparks_LRR) **[summary, version unknown]**

#### Helldivers 2
- Penetration above armour value = 100% damage (red marker), equal = 65% (white), below = 0 (ricochet); four penetration values by impact angle; explosions lose 1 tier in the outer radius and fall off linearly to 0; prone cuts outer blast damage 90%. [wiki Damage](https://helldivers.wiki.gg/wiki/Damage) **[read]**
- Reload throws away the magazine; keeping a round chambered gives a faster tactical reload and +1. [wiki/forum](https://helldivers.wiki.gg/wiki/MG-43_Machine_Gun) **[summary]**
- MG-43: 90 damage, 630/760/900 RPM selectable, reload 4.55 s (tactical 3.83 s), reload is stationary but staged (can be interrupted and resumed). [wiki](https://helldivers.wiki.gg/wiki/MG-43_Machine_Gun) **[read]**
- GR-8 recoilless: 1 shell loaded, 5 on a backpack; reload 6.1 s alone (kneeling), 1.7 s when a teammate assists; HEAT 3200+150, HE 750+800; backblast knocks down allies behind (2-6 m). [wiki](https://helldivers.wiki.gg/wiki/GR-8_Recoilless_Rifle) **[read, page flagged outdated]**

#### Deep Rock Galactic
- "Lead Storm" minigun: 10 damage, spin-up 0.7 s, spin-down 2 s (partial spin kept on short taps), heat overheats after 9.5 s of fire, 0.3 s cooling delay, cooling 1.5, 10 s overheat lockout, 50% move speed, large single ammo pool with no reload. [wiki](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun) **[read, page stale]**

#### Squad / Hell Let Loose / Rising Storm 2 / Insurgency: Sandstorm
- Squad's Infantry Combat Overhaul (2023): tiered suppression with stronger screen effects, explosions also suppress; goal was to slow players and push teamwork; later patch reportedly cut MG bipod sway settle time 33%. [Squad dev blog](https://www.joinsquad.com/archive/revisiting-the-infantry-combat-overhaul-c0926) **[summary]**
- Hell Let Loose: players report a deployed MG has almost no muzzle climb but that deploying is finicky. [Steam](https://steamcommunity.com/app/686810/discussions/0/3780246026244876300) **[summary, forum]**
- Rising Storm 2: MG barrels heat with sustained fire. [Steam](https://steamcommunity.com/app/418460/discussions/0/1499000547478404550) **[summary, forum]**
- Sandstorm: suppression adds sway and obscures vision; 1-2 shots usually kill. [Xbox Wire](https://news.xbox.com/en-us/2021/09/13/creating-immersion-and-intensity-in-insurgency-sandstorm/) **[summary]**

#### The Finals
- RPG-7: 110 damage, full within 1.5 m, linear to 0 at 5.5 m; self-damage 1.8x; 1 charge, 2.15 s reload, 45 s cooldown; environment damage radius 3 m (raised from 2 m in 12.7.0); history 165 to 150 to 140 to 100 to 110. [wiki](https://www.thefinals.wiki/wiki/RPG-7) **[read]**

#### Left 4 Dead 2 / Killing Floor 2 (Back 4 Blood: nothing found)
- L4D2 removes flesh and limbs where shot; adds a laser sight as a found upgrade. [Wikipedia](https://wikipedia.com/wiki/Left_4_Dead_2), [fandom](https://left4dead.fandom.com/wiki/Tier_2) **[summary]**
- KF2: motion-captured reloads modelled on real speed reloads, high-frame-rate animation so every shot reads (it has a slow-motion mode, per **[inference]**). [PC Gamer](https://www.pcgamer.com/why-killing-floor-2s-animations-rule-in-12-gunslinging-gifs) **[summary]**

#### Ultrakill
- The rocket launcher has the fastest swap of any weapon, i.e. swapping is part of the combo. [80.lv](https://80.lv/articles/ultrakill-s-dev-explains-the-new-gasoline-equipped-firestarter-weapon) **[summary]**

#### Metro Exodus / STALKER 2
- Tikhar pneumatic rifle: player pumps to a target zone; over-pumping makes shots scatter; steel-ball ammo is craftable in the field; dirty guns jam. [Thumbsticks](https://www.thumbsticks.com/how-to-pump-the-tikhar-air-rifle-in-metro-exodus/), [GameSpot](https://www.gamespot.com/gallery/metro-exodus-guide-tips-to-know-before-starting/2900-2577/) **[summary]**
- STALKER 2: each shot wears the gun; low durability means jams and worse stats; repair costs money at a technician; mods removing it appeared quickly. [PC Gamer](https://www.pcgamer.com/games/fps/stalker-2-repair-weapons), [VideoGamer](https://www.videogamer.com/news/stalker-2-modders-remove-best-annoying-mechanic-easy) **[summary]**

#### Dead Space remake / RE4 remake / The Last of Us Part II
- Dead Space peels flesh, muscle, bone in layers where shot, so damage state is readable without a health bar. [PC Gamer](https://pcgamer.com/dead-space-reboot-shows-off-its-super-precise-alien-carving-technology) **[summary]**
- RE4 remake: a reviewer says the pistol crosshair blooms unless a laser dot is fitted, which then removes the stand-still-to-focus tension. [backloggd](https://www.backloggd.com/u/Durandal/review/812239) **[summary, one reviewer]**
- TLOU2 weapons owner Derek Mattson treats "weapon feel" as sound, VFX, fire rate, camera shake/kick, fire patterns and rumble together. [GDC 2024 notes](https://media.gdcvault.com/gdc2024/Slides/GDC+slide+presentations/Mattson_Derek_ASecondShot_Notes.pdf) **[summary]**

#### Sniper Elite 5 / BattleBit / Rust / Splatoon / GoldenEye / Roblox
- Sniper Elite 5: kill-cam frequency is a player option; gravity/wind aids are difficulty settings. [Cultured Vultures](https://culturedvultures.com/?p=179876) **[summary]**
- BattleBit: headshot multiplier by class: pistols/SMGs 1.2x, others 1.5x, snipers 1.9x. [wiki](https://battlebit.wiki.gg/wiki/Stats) **[summary]**
- Rust (2022): replaced learnable recoil patterns because new players could not learn them. [PC Gamer](https://www.pcgamer.com/rust-gets-biggest-update-to-gunplay-since-launch/) **[summary]**
- Splatoon 3: Nintendo designs weapons to look like toys/tools, not firearms (Stringer from a fishing rod), and spends months giving each pros and cons. [Ask the Developer](https://www.nintendo.com/us/whatsnew/ask-the-developer-vol-7-splatoon-3-part-2/) **[summary]**
- GoldenEye: Golden Gun = one-hit kill, one round per reload; a mode spawns a single one on the map. [MI6](https://www.mi6-hq.com/sections/gragame/guide_weapons) **[summary]**
- Roblox Rivals has a non-military "Paintball Gun" beside rifles. [tier list](https://dungeonpath.com/posts/rivals/weapon-tier-list/) **[summary, numbers conflict between sites]**

### Inferences
- CS2: AK moving inaccuracy is 27x standing (0.175/0.0064), Negev 16x. AK kills a bare 100 HP target in 3 body shots = 0.2 s, faster than Nublar's 0.5-0.8 s, so copy the accuracy rules, not the damage.
- CS2 reserve values of 2-4 for magazine guns versus 32 for shell guns suggest they now count magazines.
- Kill award scales against weapon power (AWP 100, rifles 300, XM1014 600, Nova 900): a ready-made lever for minigame scoring.
- TF2 and CS2 both make single-shell reloads interruptible-by-design weapons; TF2 makes even rockets shell-by-shell.

### Gaps
- Nothing usable found or searched for: Arena Breakout, Back 4 Blood, Far Cry, Crysis, Uncharted 4, Max Payne 3 (bullet cam, animation blending), Warframe, The Division 2 (RPG TTK), Remnant 2 numbers, Perfect Dark, TimeSplitters, Arsenal, Krunker, Unturned, 7 Days to Die, DayZ specifics, Satisfactory, Subnautica, Dauntless, Wild Hearts, Ready or Not and Arma 3 numbers, Sniper Ghost Warrior. I did not fill these from memory.
- Exact CS2 and Valorant spray shapes, CS2 tagging formula, Overwatch rewind limit, Quake III rocket/grenade values, and any free-aim design source were not obtained.

## Key question 2: Which games make slow guns fun in PvP next to automatics?

### Takeaway
They give slow guns a promise automatics cannot match (one hit kills, or nearly), then charge for it with speed, noise, price or ammo.

### Cited Findings
- CS2 AWP: 115 damage (kills a 100 HP player on the body), paid with 4750 price, 100 kill award, 1.455 s cycle, half speed scoped, 5 rounds, hopeless unscoped (inaccuracy 0.081 vs 0.002). SSG 08: 88 damage, cheap, almost no jump inaccuracy (0.0057), so it has its own "jump-shot" niche. [vdata](https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata) **[read]**
- CS2 Nova: 9 x 26 pellets, 0.88 s pump, single-shell reload that can fire again after 0.47 s, range modifier 0.7 (steep falloff). Same file **[read]**
- Valorant: a headshot that always kills at any range is the reason to take the slower, smaller-magazine rifle. [Riot](https://playvalorant.com/en-us/news/dev/valorant-data-drop-phantom-vs-vandal/) **[read]**
- TF2 sniper: charge-up trades time and mobility (27% speed) for up to 3x damage. [wiki](https://wiki.teamfortress.com/wiki/Sniper_Rifle) **[read]**
- Hunt: single-shot rifle leaves a 150 HP hunter at 1 HP; loud shots reveal you across the map; two ammo types on a single-shot give a choice per shot (links in Q1) **[summary / read for sound]**
- Quake III rail: 100 damage, pierces 4. [source](https://sources.debian.org/src/ioquake3/1.36%2Bsvn2287-1/code/game/g_weapon.c) **[read]**
- Alyx: chambering and two-shells-per-reach make the slow action itself the skill. [Road to VR](https://roadtovr.com/these-details-make-half-life-alyx-unlike-any-other-vr-game-inside-xr-design/2/) **[summary]**

### Inferences
- For lever and pump guns, a shell-by-shell reload that can be cancelled by firing is the most common proven fairness tool.

### Gaps
- No developer source found specifically on lever-action or bolt-action feel.

## Key question 3: Minigun and heavy weapons (hand and mounted)

### Takeaway
Spin-up of about 0.7-0.75 s and about half movement speed is the shared recipe (TF2, DRG); heat with a lockout or a stationary reload then limits sustained fire.

### Cited Findings
| Game | Spin-up / down | Speed | Sustain limit | Source |
|---|---|---|---|---|
| TF2 Minigun | 0.75 / 1.15 s | ~47% | 200 rounds, no reload; 1 s accuracy/damage ramp | [wiki](https://wiki.teamfortress.com/wiki/Minigun) [read] |
| DRG Lead Storm | 0.7 / 2 s | 50% | overheat at 9.5 s of fire, 10 s lockout | [wiki](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun) [read] |
| HD2 MG-43 | none | not stated | stationary staged 4.55 s reload | [wiki](https://helldivers.wiki.gg/wiki/MG-43_Machine_Gun) [read] |
| CS2 Negev | none | 150 u/s vs 215 AK (70%) | 150 rounds, 5.7 s reload | [vdata](https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata) [read] |

- Deployed/bipod MGs trade mobility for near-zero climb (Hell Let Loose, Insurgency players). [Steam](https://steamcommunity.com/app/686810/discussions/0/3780246026244876300), [fandom](https://insurgency.fandom.com/wiki/Bipod) **[summary]**

### Inferences
- The hand-carried version should carry the movement penalty and spread ramp; the mounted version can keep spin-up but remove spread and use heat instead of a reload.

### Gaps
- No numbers found for a mounted minigun or emplacement (arc limits, exposure, heat) in any of these games. Round one's Halo/Battlefield material may cover part.

## Key question 4: Rocket and grenade launchers in PvP without ruining it

### Takeaway
The levers seen are low ammo or long cooldown, strong self-damage, linear splash falloff to zero, slow visible projectiles, and allied backblast.

### Cited Findings
- The Finals: 1.8x self-damage, one charge per 45 s, falloff to 0 at 5.5 m; players complain the self-damage is harsh. [wiki](https://www.thefinals.wiki/wiki/RPG-7) **[read]**, [VideoGamer](https://www.videogamer.com/?p=461252) **[summary]**
- TF2: rockets about 21 m/s (dodgeable), 4 loaded with single-shell reload, self-damage kept moderate so rocket jumping is a skill; bounced grenades burst only on a 2.3 s fuse. [Rocket](https://wiki.teamfortress.com/wiki/Rocket_Launcher), [Grenade](https://wiki.teamfortress.com/wiki/Grenade_Launcher) **[read]**
- HD2: 6.1 s kneeling reload, backpack of 5, backblast knocks down allies 2-6 m behind; team reload 1.7 s. [wiki](https://helldivers.wiki.gg/wiki/GR-8_Recoilless_Rifle) **[read]**
- CS2 HE grenade: 99 damage, 300 price (a grenade cannot alone kill a full-health 100 HP player). [vdata](https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata) **[read]**

### Inferences
- A splash cap just under full player health, with a direct hit that kills, keeps launchers strong without multi-kill frustration.

### Gaps
- No arming-distance value found for any game in this set (round one has the real AT4's ~10 m). HD2 friendly-fire rules not found in a source.

## Key question 5: Weapon sets for community-run matches

### Takeaway
Three patterns are well documented or easy to build: kill-ladder (gun game), single special weapon on the map, and timed power-weapon pickups over plain spawn guns.

### Cited Findings
- CS2 Arms Race (gun game): 2 kills per weapon, 16 levels ending on a golden knife; knife kill steals a level; weapon order randomised per map. [bo3.gg](https://bo3.gg/wiki/arms-race), [Valve wiki](https://developer.valvesoftware.com/wiki/Counter-Strike:_Global_Offensive/Game_Modes/Arms_Race) **[summary]**
- GoldenEye: single one-hit Golden Gun on the map. [MI6](https://www.mi6-hq.com/sections/gragame/guide_weapons) **[summary]**
- UT/Splitgate: everyone starts with a basic gun; stronger guns are map pickups with longer timers or limited ammo, not loadout choices. [Liandri](https://liandri.beyondunreal.com/Respawning), [Splitgate wiki](https://splitgatearenareloaded.wiki.gg/wiki/Weapons) **[summary]**
- CS2 economy: price and kill award per gun (Q1 table) make a buy-round mode pure data. [vdata](https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata) **[read]**

### Inferences
- One-in-the-chamber = single-shot rifle, 1 round, +1 on kill, plus melee (electric rod). Infection = survivors with shotguns vs melee-only. These are common formats from general knowledge; I did not source their rules.

### Gaps
- No sourced rules for one-in-the-chamber or infection; TimeSplitters and Perfect Dark set lists not found.

## PROPOSALS FOR PROJECT NUBLAR (my suggestions, not sourced facts)

Lead decisions stay as given (TTK 0.5-0.8 s autos, server rays, timer reload with timed-press bonus). All numbers below are start values for playtest.

1. **One accuracy rule, three states:** still, moving, airborne. Moving spread large for M16A2 and SG 552, small for shotguns. This is three numbers per gun and costs no frame time.
2. **Seeded recoil and pellet patterns** (a seed per gun, as CS2 stores): learnable, identical on client and server, and nothing extra to send. A server option switches to random.
3. **Discard-on-reload as a match preset, not the default.** Park play keeps rounds; a "hardcore" preset discards. The timed-press bonus can instead shorten the reload.
4. **Penetration marker in two colours** on the small HUD: white = reduced by hide, red = full. Teaches dinosaur armour with no text.
5. **M134:** spin-up 0.75 s (15 ticks); hand-carried 50% speed, spread tightening over the first 1 s, heat lockout; mounted: same spin-up, narrow spread, longer heat budget, fixed arc. Show heat on the model.
6. **AT4:** one shot per item or long cooldown; direct hit kills, splash peaks below 20 health and falls linearly to 0; self-damage above 1x; backblast knocks back teammates behind.
7. **M203:** bounced grenade bursts only on fuse; impact burst only on a direct first hit.
8. **Slow guns:** Marlin and SPAS/UTS load shell by shell and fire interrupts the reload. .50 single-shot: one body hit kills unarmoured, long reload, loudest report, clear map-wide sound. Sound distance range is a cheap, strong balance lever.
9. **Non-lethal guns** (air rifle, dart, net, taser) as the party set: tag modes and capture races need no damage at all; a bright toy-like tracer reads better than gore.
10. **Jams and durability:** leave out of the default. If wanted, only as a preset for a survival-style match.
11. **Match kits as data:** gun list, order, ammo, price, kill award, pickup timer. That covers gun game, golden gun, power-weapon arena and buy rounds without new code per mode (the lead chose no match tooling in F4.7, so this only asks that stats and loadouts stay data-driven).
12. **Performance:** none of the adopted rules adds entities or particles. Kill cams, bullet cams, layered flesh damage (Dead Space) and tiered suppression screen effects cost the most for the frame floor and should be left out.
