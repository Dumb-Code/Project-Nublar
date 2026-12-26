# Gameplay effects of the less common weapon parts (F4.7 round three)

Tags: **[code]** read from Minecraft 26.2 decompiled source; **[page]** web page fetched (through a summarising fetch tool, so check exact wording before quoting); **[search]** search-result summary only, weaker, verify before relying on it; **[data]** public game data file; **[computed]** / **[inference]** ours. Retrieved 2026-12-25 (UTC). Refused fetches (fandom wikis 402; insurgency/squad/callofduty/tarkov wiki.gg 401; liquipedia and BI wiki 403) were not worked around.

## What effects do games give each part, and with what values?

### Takeaway
Every part on the list has at least one game precedent with a real effect. Hard numbers are good for shields/barriers, carried miniguns, vanilla blocking and PUBG loaders/stocks, and weak or missing for Call of Duty underbarrel launchers, AI suppressor radii, IR/strobe, pressure dials and camo.

### Cited Findings

#### 1. Gun shields, ballistic shields, barriers

Vanilla Minecraft 26.2 (the rule players already know)
- [code] Shield = `BlocksAttacks(block_delay 0.25 s, disable_cooldown_scale 1.0, one DamageReduction(angle 90, base 0, factor 1.0), ItemDamageFunction(threshold 3, base 1, factor 1), bypassed_by #bypasses_shield)`, durability 336 — `net/minecraft/world/item/Items.java:1637-1658`.
- [code] The angle test is `angle > horizontal_blocking_angle` in degrees, measured between head yaw and the horizontal vector to `source.getSourcePosition()`. So 90 means 90 degrees each side, a 180-degree frontal arc [computed]. No source position = angle pi = not blocked. Arrows with pierce level > 0 are not blocked. Elevation is ignored — `LivingEntity.applyItemBlocking` (about line 1301), `BlocksAttacks.DamageReduction.resolve`.
- [code] Durability lost per blocked hit of 3 or more = floor(1 + blocked damage). `damage_reductions` can be listed per damage type with their own angle and factor (partial block is data only) — `BlocksAttacks.java`.
- [code] Using an item defaults to speed x0.2 and no sprint (`UseEffects.DEFAULT(false, true, 0.2)`); a `use_effects` component changes this — `UseEffects.java`.

Helldivers 2
- [page] SH-20 Ballistic Shield (backpack/handheld): 1,000 HP, armour AV4 (Heavy), 70% durable, 0% explosion resistance, 240 s cooldown. Blocks projectiles even when stowed on the back; blocks melee until broken; stomps break it in 2 hits or fewer; fire on the ground and arc pass. Usable only with one-handed weapons/SMGs/secondaries; sights unusable while raised (laser or eye). Patch history: 400 HP / Heavy at first, then 600 HP / Medium / 70% durable (1.002.101), 1,000 HP (1.006.202), Heavy (1.006.300). Page current to 1.006.300 — [wiki](https://helldivers.wiki.gg/wiki/SH-20_Ballistic_Shield_Backpack)
- [page] SH-51 Directional Shield: 1,000 energy capacity, regen 300/s after 3 s (6 s after break), only projects while the weapon is aimed, one-handed only, projectiles only (no melee) — [wiki](https://helldivers.wiki.gg/wiki/SH-51_Directional_Shield)
- [page] E/MG-101 HMG emplacement: body 1,000 HP, AV2; 2 x 300 rounds; 11 rounds/s combined; 360 degrees but very slow, free aim within about a 120-degree front cone; 7.75 s call-in; 180 s cooldown. Shield plate stats not on the page — [wiki](https://helldivers.wiki.gg/wiki/E/MG-101_HMG_Emplacement)

Rainbow Six Siege
- [page] Y5S3.3 (old season): explosion protection for people behind a shield bearer cut from 80% to 66%, applies to friend and foe; guard break needs 50+ explosion damage, scales to 100; melee, concussion and Sonic Burst give the strongest guard break, electricity the weakest; turn speed reduced during guard break — [Ubisoft designer notes](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/6VV3TGmosIJOUzjegN7eDh/y5s33-designers-notes)
- [search] Protection also applies with the shield on the back. Y4S2.3: shield-carrier melee downs rather than kills. Y11S1: shield operators can no longer push through full-HP barricades — [Ubisoft patch pages](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/4zw9z2LVwYzjqbu6Dxs2mx/y5s33-patch-notes)
- [search] Y10S2: Clash's shield can be planted; planted it is destructible by explosives; her separate Deployable Shield gadget was removed; planting is slow enough to be flanked — [bo3.gg](https://bo3.gg/r6siege/news/clash-loses-old-tricks-and-gets-a-shield-with-new-mechanics-in-y10s2), [Gamepressure](https://www.gamepressure.com/newsroom/i-have-played-reworked-clash-this-r6-siege-x-operator-has-become/z47f2e)

Halo
- [search] Halo 3 detached turret: infinite ammo mounted, 200 rounds once torn off, third person, much slower — [Halopedia](https://www.halopedia.org/AIE-486H_machine_gun)
- [page] Halo 3/ODST turret has two forward ballistic shields; no HP given; spin-up before full rate; ODST moves slightly faster while carrying — [Halopedia](https://www.halopedia.org/AIE-486H_machine_gun)
- [page] M247H (Reach and later): a metal shield near the rear of the barrel protects the user; overheats; carrying greatly reduces speed; some mounts lack the shield; no numbers — [Halopedia](https://www.halopedia.org/M247H_machine_gun)

Others
- [page] Titanfall 2 Legion Gun Shield (deployable plate round the Predator Cannon): 2,500 HP; covers the gun area, feet stay exposed; no duration or cooldown on the page — [Titanfall wiki](https://titanfall.wiki.gg/wiki/Gun_Shield)
- [search] Overwatch Reinhardt barrier: 1500 -> 1800 (Nov 2025) -> 1100 (30 Jun 2026 notes); undated wiki stat block gives -30% move speed and 150 HP/s regen after 2 s — [patch notes](https://overwatch.blizzard.com/news/patch-notes/live/2026/06)
- [search] Destiny 2 barricades: max HP cut 600 -> 500 and Towering Barricade cooldown 48 -> 70 s (undated PvP update) — [search result, Bungie/aggregators](https://www.bungie.net/7/en/News/Article/twid-01-23-25)
- [search] Gears Boom Shield: pistol-class weapons only while holding it; raising it slows heavily; can be planted as cover that anyone uses; an active-reloaded One-Shot fires through it — [Prima](https://primagames.com/eguides/gears-war-2-eguide/cog-armory/heavy-weapons), [Gears wiki](https://gearsofwar.fandom.com/wiki/Boom_Shield)
- [search] Call of Duty: BO2 Assault Shield deploys as cover, 90% move speed, replanting restores full health; BO3 Assault Shield health 650 -> 800; MW3 (2023) S1 added a move penalty that applies even stowed on the back, offset by a melee buff; MWII S1 Reloaded cut speed and melee (3-hit kill) — [TechRadar](https://www.techradar.com/gaming/consoles-pc/modern-warfare-3-season-1-nerfs-the-movement-speed-of-riot-shields), [CoD wiki](https://breezewiki.discard.no/callofduty/wiki/Riot_Shield)

#### 2. Carried versus mounted heavy weapons
- [page] TF2 Minigun: 0.75 s spin-up, 1.15 s spin-down (1.4 s after alt-fire), about 47% speed while revved, no jump or weapon switch, cannot move crouched; spread tightens over the first 1 s; damage starts at -50% and ramps to 100% over 1 s — [TF2 wiki](https://wiki.teamfortress.com/wiki/Minigun)
- [page] Deep Rock Lead Storm (Season 5 values): 0.7 s spin-up; +1 heat/s when spun up, overheat at 9.5 heat = 10 s lockout; cooling 1.5 after 0.3 s delay; 50% move speed while firing (overclock Lead Storm: 0%); stability builds 0.2 per shot and shrinks bloom to zero at 3 — [wiki](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun)
- [search] Gears Mulcher: wind-up, overheats, cooled by holding reload (roughly 100 rounds of full auto per a wiki), greatly slowed while carrying — [Giant Bomb](https://www.giantbomb.com/mulcher/3055-2907/), [Gears wiki](https://gearsofwar.fandom.com/wiki/Mulcher)
- [search] Warframe Archgun on foot: cannot switch weapons, aim glide cut to 1 s, limited ammo, removed when empty and 5 min cooldown — [Warframe wiki](https://wiki.warframe.com/w/Heavy_Weapon)
- [search] Insurgency bipod: recoil -70% when deployed (varies by gun) — [Insurgency wiki](https://insurgency.fandom.com/wiki/Bipod) (already in round two)

#### 3. Underbarrel grenade launchers
- [data] Tarkov current data file: 40x46 HE rounds (M406, M441, M381, M386, M433) damage 199, muzzle speed 76 m/s; M576 buckshot 15 pellets x 160, 269 m/s; VOG-25 damage 199, 76 m/s; 26x75 hand flare cartridges damage 37 (blue/new-year 40), 80 m/s — [json.tarkov.dev/regular/items](https://json.tarkov.dev/regular/items) (arming distance not in the fields read)
- [search] Tarkov VOG-25 arming distance 10 to 30 m (one 2026 guide only; unverified) — [timesaver.gg](https://timesaver.gg/blog/tarkov-our-own-land-ironclad-proof-gp25-guide)
- [search] Insurgency: Sandstorm: HE needs about 30 m to arm, smoke about 3 m — [Insurgency wiki](https://insurgency.fandom.com/wiki/Smoke_Launcher)
- [search] Squad GP-25 arming 10 m — [Squad wiki](https://squad.fandom.com/wiki/GP-25)
- [search] Call of Duty: underbarrel launchers commonly carry 2 grenades that Scavenger does not refill; in Black Ops they cannot be fired in the first 5 s of a round (stops spawn-to-spawn shots); MW3 (2011) blast radius cut significantly; GP-25 variant switches faster but reloads slower — [CoD wiki](https://callofduty.fandom.com/wiki/Grenade_Launcher)
- [search] Battlefield: M320 has had HE, smoke and buckshot/shotgun variants (BF3) — [IMFDB](https://www.imfdb.org/wiki/Battlefield_3); no in-game numbers found.

#### 4. Shell holders, ammo carriers, speed loaders
- [page] PUBG Bullet Loops: -30% reload duration on S1897, S686, Kar98k, Win94 (page last edited 2019) — [PUBG wiki](https://pubg.wiki.gg/wiki/Bullet_Loops_(SG,_Win94,_Kar98k))
- [search] An older guide adds -50% base spread for the sniper loops (single source, doubtful) — [Shacknews](https://shacknews.com/article/103058/pubg-weapon-attachment-guide-magazines-and-stocks)
- [page] Hunt: Showdown Bulletgrubber: a partial reload keeps the unfired round (no speed change), 4 points; applies to clip-fed guns — [wiki](https://huntshowdown.wiki.gg/wiki/Traits/Bulletgrubber). Levering: faster hip fire with lever actions, no number published — [wiki](https://huntshowdown.wiki.gg/wiki/Traits/Levering)
- [search] RDR2 bandolier upgrade raises reserve ammo for repeaters/rifles/shotguns (carry, not speed) — [SegmentNext](https://segmentnext.com/red-dead-redemption-2-equipment-guide)

#### 5. Lights and lasers
- [search] Tarkov: a flashlight aimed at a night-vision user blinds briefly, stronger than on a bare eye, fading with distance — [Tarkov Ballistics guide](http://tarkovballistics.blogspot.com/2019/01/complete-night-operations-guide.html?m=1) (2019)
- [search] Ready or Not: flashlight beams (even on a wall) feed AI alerting; no confirmed dazzle number — [Steam/Nexus results](https://www.nexusmods.com/readyornot/mods/1458)
- [search] Alan Wake: normal beam is free; boost burns darkness faster and drains battery (AW2: one charge per boost) — [Epic guide](https://store.epicgames.com/news/alan-wake-2-guide-to-surviving-the-horrors-within)
- [search] MW2019: the laser is visible to others while it gives its bonus (hip, not sprinting or aiming); tac laser visibility when aiming is the trade-off — [CoD wiki](https://callofduty.fandom.com/wiki/Laser_Sight), [mein-mmo](https://mein-mmo.de/en/cod-modern-warfare-tac-laser-kamera-bug,453645)

#### 6. Night vision and thermal
- [search] BF3 IRNV: Dec 2011 patch limited it to close range with fog (useless past about 20 m); patch 1.06 (Sep 2012) reduced fog to make midrange viable; designer Alan Kertz said it had been over-nerfed — [mp1st](https://mp1st.com/2011/12/05/bf3-irnv-to-be-tweaked-further-more-on-ps3-input-lag-aa-buff-to-be-removed/), [BF wiki](https://battlefield.fandom.com/wiki/IRNV_scope)
- [search] Warzone thermals were nerfed from crisp silhouettes to washed-out white; the Cold-Blooded perk hides from thermal; some thermal optics lacked scope glint — [ginx.tv](https://ginx.tv/en/call-of-duty/warzone-s-thermal-scope-received-a-massive-nerf), [Dexerto](https://dexerto.com/call-of-duty/modern-warfare-devs-make-big-change-how-smokes-thermal-scopes-work-1182644)

#### 7. Pneumatic and canister weapons
- [search] Metro Tikhar: must be pumped; damage falls as pressure drops during long fights; over-pumping gives extra power/range that leaks back to normal; an airtight upgrade stops leaking; on-gun meter — [Metro wiki](https://metrovideogame.fandom.com/wiki/File:Dmytro-butenko-tikhar-metro-exodus-001.jpg), [guide](https://attackofthefanboy.com/?p=718400), [VGR](https://www.vgr.com/?p=38260)
- [search] Metro Helsing pneumatic upgrade: semi-auto for slightly less damage, needs pumping — [Metro wiki](https://metrovideogame.fandom.com/wiki/File:Ilya-tolmachev-helsing-1.jpg)
- [search] Fallout 4 Syringer (air pressure): bleed 30 damage (3/s), venom 40 (4/s), -25% damage resistance for 2 min, chance of 10 s paralysis; long barrel = range and sighted accuracy, stub = hip accuracy — [Fallout wiki](https://fallout.fandom.com/wiki/Syringer_ammo_(Fallout_4))

#### 8. Barrels and stocks
- [search] PUBG cheek pad: about -20% vertical recoil, -20% recoil animation, -15% sway. Tactical stock: recoil pattern -20%, ADS speed +10%, recovery +5%, animation kick -10%, sway -10%, deviation -5% (community-measured) — [PUBG wiki](https://pubg.wiki.gg/wiki/Cheek_Pad_(DMR,_SR)), [PUBG fandom](https://pubg.fandom.com/wiki/Tactical_Stock_for_M416,_Vector)
- [search] BF4 heavy barrel: better long-range accuracy, more recoil, no velocity change; suppressors lower velocity — [BF wiki](https://battlefield.fandom.com/wiki/Heavy_Barrel)
- [search] Double barrels: alt fire unloads both (more pellets, then full reload); RAGE and Doom 3 always fire both — [Doom wiki](https://www.doomwiki.org/wiki/Double_barrel_shotgun_(Doom_3)), [Combat Arms wiki](https://combatarms.fandom.com/wiki/Double_Barrel)

#### 9. Suppressors against AI
- [search] MGSV suppressors wear out; lower grades break, top grade on a few weapons never does; tranquilizer guns wear theirs too in TPP — [Nexus](https://www.nexusmods.com/metalgearsolidvtpp/mods/91), [Steam](https://steamcommunity.com/app/287700/discussions/0/4040354495828493629) (exact shot counts not found)
- [search] Sniper Ghost Warrior Contracts 2 (user file extraction, unverified): suppressor x0.36 on 95 m base noise; alarm radius 18 m vs 50 m — [Steam thread](https://steamcommunity.com/app/1338770/discussions/0/3051734893991056430)
- [search] Sniper Elite 5: suppressors shrink hearing radius, sound can carry through walls, loud areas mask shots; no metre values — [Gamepressure](https://www.gamepressure.com/sniper-elite-5/stealth/z5fe6d)
- [search] Ghost Recon Breakpoint: suppressor costs 20% damage (secondary source) — [SilencerCo](https://silencerco.com/blog/gaming-silencerco-osprey)

#### 10. Camouflage
- [search] theHunter: clothing is rated by class (Some/Good/Excellent/Legendary) for visual, scent and sound reduction per biome and species; no percentages published — [theHunter wiki](https://thehunter.fandom.com/wiki/Clothes) (clothing, not gun paint)

### Inferences
- The minigun shield already fits vanilla's model: a `blocks_attacks`-style check (arc + damage types + durability) costs nothing new and behaves as players expect. Because it is a physical plate in a server-ray game, it can also be tested as a box the ray hits, which gives honest flanking and head-over-the-top hits.
- Server-ray bullet damage must set a source position (or shooter entity) or vanilla-style blocking treats it as unblockable.
- No source found for gun paint having gameplay effect; the lead allows paint to stay cosmetic.

### Gaps
- No numbers: Halo turret shield HP/speed; Battlefield vehicle/stationary gunner shields and BF6 ballistic shield; War Thunder mantlet values for MG shields; Squad/Arma/Hell Let Loose emplacement deploy times; Gears movement and overheat seconds; CoD riot shield HP.
- Deployable cover in Call of Duty, Siege deployable shield HP, Helldivers Shield Generator Pack (SH-32), Destiny Sentinel shield: not researched to a number.
- Underbarrel: no sourced switch or reload times, blast radius, flare/illumination burn time, stun/gas/net round values; MGS, GTA, Far Cry, Ghost Recon, Destiny, Halo launchers not covered.
- Loaders: no side-saddle, speedloader or shell-carrier speed number beyond PUBG's 30%; Hunt, Tarkov, Fortnite, Borderlands values not obtained. The Marlin's "20% faster" in the current report still has no exact precedent; PUBG's 30% on the Win94 (a lever gun with loops) is the nearest one.
- IR laser and strobe mechanics: no usable source. Siege laser-visibility change not found.
- Night vision battery drain (Tarkov, Arma, Splinter Cell, MGS): not found.
- Hitman, Far Cry, theHunter suppressor radii; pressure dials trading range for noise; folding stock numbers for PUBG's folding stock: not found.
- Which effects are "most loved": no survey or developer pick-rate data found in this round (only the BF6 extended magazine rate already in the report).

## What stops a gun shield from being useless or oppressive?

### Takeaway
Games keep shields honest with a small arc or a real plate (flanks and feet exposed), a cost while it is up (speed, weapon class, sights, turn rate), and a breaking tool (explosives, heavy rounds, melee stagger, durability).

### Cited Findings
- [page] Siege added guard break from explosions and melee "to address common complaints about shields" and made protection partial (66%) — [Ubisoft](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/6VV3TGmosIJOUzjegN7eDh/y5s33-designers-notes)
- [page] Helldivers 2 buffed its weak ballistic shield step by step (400 -> 600 -> 1,000 HP, melee blocking added), which shows the original was too fragile; it keeps the one-handed restriction and loss of sights — [wiki](https://helldivers.wiki.gg/wiki/SH-20_Ballistic_Shield_Backpack)
- [page] Legion's shield covers the gun, not the feet — [wiki](https://titanfall.wiki.gg/wiki/Gun_Shield)
- [search] MW3 2023 had to penalise the shield even while stowed, because back-carried shields were too strong — [TechRadar](https://www.techradar.com/gaming/consoles-pc/modern-warfare-3-season-1-nerfs-the-movement-speed-of-riot-shields)

### Inferences
- A fixed gun shield is less oppressive than a handheld one: it points only where the gun points, so turn-rate limits and flanking are natural counters.
- "Useless" risk is highest if it breaks fast, covers nothing at ray level, or blocks only damage types players rarely use.

### Gaps
- No source gives a playtested coverage fraction for a mounted MG shield.

## What makes an underbarrel launcher fun but fair in PvP and useful in PvE?

### Takeaway
The recurring limits are very low ammo with no easy resupply, an arming distance, and a round-start or switch delay; utility rounds (smoke, buckshot, flare) give it a use beyond kills.

### Cited Findings
- [search] 2 grenades, no Scavenger refill; 5 s round-start lock (CoD) — [CoD wiki](https://callofduty.fandom.com/wiki/Grenade_Launcher)
- [search] Arming: HE about 30 m, smoke about 3 m (Sandstorm); 10 m (Squad GP-25) — [Insurgency wiki](https://insurgency.fandom.com/wiki/Smoke_Launcher), [Squad wiki](https://squad.fandom.com/wiki/GP-25)
- [data] A buckshot round (15 x 160 at 269 m/s) covers the range inside the arming distance — [tarkov data](https://json.tarkov.dev/regular/items)

### Inferences
- Short arming for non-lethal rounds and long arming for HE is a cheap, readable rule. Minecraft fights are short, so a 30 m HE arm would be too long; a value near 8 to 12 blocks is a design choice, not a sourced one.

### Gaps
- No developer statement or usage data on what makes launchers feel fair.

## Which of these effects are cheap to run?

### Takeaway
Anything checked only when a hit, shot or reload happens is free per frame; effects that change the view or light the world cost more.

### Cited Findings
- [code] Vanilla blocking is evaluated per incoming hit only (`applyItemBlocking`), with no tick work — `LivingEntity.java`.

### Inferences
- Event-only, no per-frame cost: shield arc/plate check, durability, movement multiplier, spin-up and heat counters (one number per held gun per tick), grenade and ammo-type rules, loader reload multiplier, stock/barrel/bipod stat changes, suppressor hearing radius and wear, pressure level (computed from time since last pump).
- Small: heat/pressure gauge on the gun model; laser beam quad; travelling grenade/flare entity; flare as particles only.
- Costly, avoid: moving light sources, scope picture-in-picture, thermal post shader, per-tick dazzle ray tests against many mobs (a cone and distance test a few times a second is enough).

### Gaps
- Nothing measured in this mod.

## Proposals for Project Nublar (ours, not findings; all numbers are guesses unless a source above is named)

| Part | Proposed effect |
| --- | --- |
| M134 shield | Real plate in the ray test (the modelled 14 x 17 px size); stops bullets and arrows from the front, not rockets' blast (66% like Siege), heavy rounds (AT4, Big Boar) pass or damage it; hurt by dino melee; breaks and regrows on repair. Cost: slower turn and walk |
| M134 hand grip vs rod | Carried: spin-up about 0.7 s (DRG/TF2), speed about 50% (DRG/TF2 47%), heat lockout; mounted: full speed spin, steadier spread, arc limit |
| M16 launcher | 2 grenades (CoD); HE with an arming distance, buckshot (Tarkov M576 pattern), smoke arming almost at once |
| Ammo holder (Marlin) | -30% time per round (PUBG Bullet Loops) instead of the unsourced 20% |
| Flashlight | Brief dazzle of players looking into it at close range at night, stronger on night-vision users (Tarkov); alerts or draws animals; visible to all |
| Laser | Hip bonus, visible to others while giving it (MW2019) |
| Night-vision scope | Range-limited view (BF3 IRNV lesson: fog past a set distance) |
| Big Boar canisters / dart rifles | Gas gauge: full pressure = full range and speed, falls with each shot, recharge action; a high setting trades noise for range (Tikhar) |
| Double dart barrel | Fire one, or both at once for a double dose, then full reload |
| Foldable stock | Folded: faster aim, more sway; unfolded: PUBG stock style recoil and sway cuts |
| Silencer | Smaller animal and player hearing radius; optional wear (MGSV) |
