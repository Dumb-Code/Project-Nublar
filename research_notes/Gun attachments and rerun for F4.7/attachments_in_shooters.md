# Attachment systems in shooters

Compiled 2026-12-25. Tags: **[read]** = the researcher opened the page or file and read the relevant section (raw wiki text, repo JSON, or the page-fetch tool, which returns a digest); **[search]** = known only from a search-result summary, so check before quoting; **[inf]** = researcher inference. Proposals are only in the last section.

## 1. What stat effects does each attachment type get?

### Takeaway
Games move a small set of levers: aim time, recoil (vertical, horizontal, first shot), hip spread, sway, handling ("ergonomics"), range or bullet speed, capacity and reload, noise/flash/minimap, and zoom. Numbers exist for sights, grips, muzzles, lasers, stocks, magazines and bipods; almost none were found for gun shield, side saddle, underbarrel launcher or flashlight.

### Cited Findings

**Holo / reflex / red dot**
- [read] TaCZ (Minecraft gun mod, commit b971bad): EXP3 holo +0.02 ADS (additive, evidently seconds), aimed spread x0.90; T2 red dot +0.01, aimed spread x0.80. — [TaCZ attachment data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [search] Fortnite mods (Ch.5): Red Eye 1.15x, Holo-13 1.3x, P2X 2x, Sniper 4x (enables sniper glare), Thermal 2.1x. — [Fortnite wiki Weapon Mods](https://fortnite.fandom.com/wiki/Weapon_Mods) (x4 and x2.1 [read])
- [read] Ready or Not: all red dots/holos give "+ ADS speed", no values shown in game. — [RoN wiki](https://readyornot.fandom.com/wiki/Attachments)

**ACOG / mid scope (~4x)**
- [read] TaCZ ACOG TA31: +0.015 ADS. — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [read] Siege: the "ACOG" is 2.5x (was wrongly 3.0x before Shadow Legacy; the old 1.5x became 2.5x with a bigger dot in Y9S1). — [R6 wiki ACOG](https://rainbowsix.fandom.com/wiki/ACOG)
- [read] Apex optics ladder: 1x HCOG, 1-2x Holo, 2x, 3x, 2-4x AOG, 6x, 4-8x, 4-10x digital threat; gold optics give threat vision. — [Apex wiki Attachment](https://apexlegends.wiki.gg/wiki/Attachment) (page partly out of date)

**Long scope**
- [read] TaCZ standard 8x: +0.09 ADS (six times the ACOG's penalty). — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [read] PUBG: 3x is fixed; the "6x" is variable 3-6x. Scopes 8x and up are barred from assault rifles. — [PUBG wiki.gg](https://pubg.wiki.gg/wiki/Attachments), [PUBG fandom](https://pubg.fandom.com/wiki/Attachments)
- [read] BF6 2.1.2.0 (10 Nov 2026) adds LPVO and 6.00x optics; sniper iron sights cost 15 -> 10 points. — [EA patch 2.1.2.0](https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0)

**Short scope**
- [search] Black Ops 6: stronger scopes may reduce ADS speed; most other attachments have few cons. — [TheGamer BO6 gunsmith](https://www.thegamer.com/call-of-duty-black-ops-6-a-complete-guide-to-the-gunsmith/)

**Night-vision / thermal scope**
- [read] Tarkov NSPU-M 3.5x NV: ergonomics -20, recoil -5 (%), 1.9 kg. — [Tarkov wiki](https://escapefromtarkov.fandom.com/wiki/NSPU-M_3.5x_dovetail_night_vision_scope)
- [read] TaCZ REAP-IR: ADS time x1.10. — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [read] BF6 2.1.2.0: the thermal hybrid applies an ADS movement-speed penalty. — [EA](https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0)

**Iron sights**
- [read] In BF6 even iron sights cost points (L115 15). — [TimeSaver BF6 costs](https://timesaver.gg/blog/battlefield-6-best-attachments-points-cost) (third party quoting EA)

**Laser sight**
- [read] Apex hipfire spread -10/-20/-30 % by tier; spread added per shot the same; spread recovery +10/+20/+30 %; L4 tightens hipfire while firing. — [Apex wiki Laser Sight](https://apexlegends.wiki.gg/wiki/Laser_Sight)
- [read] PUBG: -30 % deviation (-70 % pistols); takes the grip rail; dot visible only to the user (old wiki page). — [PUBG wiki Laser Sight](https://pubg.fandom.com/wiki/Laser_Sight)
- [search] Siege Y9S1 (2024): under-barrel laser lost its hipfire bonus, gained +10 % ADS speed. — [GGRecon Y9S1](https://www.ggrecon.com/guides/rainbow-six-siege-y9s1-patch-notes/)
- [read] TaCZ PEQ-15: ADS -0.03, aimed spread x0.88, sneaking spread x0.5; compact laser: aimed x0.6, hip x0.7. — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [read] Insurgency (2014): laser costs 3-4 supply; reveals your position. — [Insurgency wiki](https://insurgency.fandom.com/wiki/Laser_sight)
- [read] Tarkov PEQ-15: ergonomics -1. — [Tarkov wiki](https://escapefromtarkov.fandom.com/wiki/L3Harris_AN/PEQ-15_tactical_device)

**Flashlight**
- [read] GTA V: works only while aiming; lights dark areas, helps others spot you, dazzles a player looking into it. — [GTA wiki Attachments](https://gta.fandom.com/wiki/Attachments)
- [read] Insurgency (2014): 1 supply; blinds enemies (strongly if they wear night vision), blinds you with your own NVGs, gives you away. — [Insurgency wiki](https://insurgency.fandom.com/wiki/Flashlight)
- [read] Tarkov WMX200: ergonomics -2. — [Tarkov wiki](https://escapefromtarkov.fandom.com/wiki/Insight_WMX200_tactical_flashlight)

**Vertical grip**
- [search] Siege Y9S1: +20 % vertical recoil control (was +25 %). — [GGRecon](https://www.ggrecon.com/guides/rainbow-six-siege-y9s1-patch-notes/)
- [search] Siege Angled grip since Y9S1: ADS bonus removed, +20 % reload speed; "Horizontal grip" = +5 % move speed. Conflict: the fandom Angled Grip page still says -32 % ADS time (pre-2024). — [GGRecon](https://www.ggrecon.com/guides/rainbow-six-siege-y9s1-patch-notes/), [R6 wiki](https://rainbowsix.fandom.com/wiki/Angled_Grip)
- [read] PUBG 20.1 (5 Oct 2022): vertical grip vertical recoil +15 %, firing sway bonus removed; angled horizontal +20 %, ADS +10 %; half grip +8/+8; thumb grip vertical +8 %, ADS +40 %; lightweight first-shot +40 %. — [PUBG patch 20.1](https://pubg.com/en/news/1730)
- [search] PUBG 41.1 (Apr 2026, third-party only): tilted grip +12 % V / +6 % H; half grip horizontal +8 -> +16 %. — [kakao.gg](https://www.kakao.gg/en/games/pubg/pubg-beryl-m762-how-much-recoil-do-the-compensator-and-tilted-grip-control)
- [read] Helldivers 2 (wiki 1.005.001): vertical foregrip vertical recoil -20 %, ergonomics -5; angled: sway -25 %, ergonomics +5 (its "vertical recoil +20 %" field has an unclear sign). — [Helldivers wiki](https://helldivers.wiki.gg/wiki/Vertical_Foregrip), [Angled](https://helldivers.wiki.gg/wiki/Angled_Foregrip)
- [read] TaCZ military vertical grip: recoil x0.8 both axes, aimed spread x0.85, ADS x1.02. — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [search] Tarkov foregrips are mostly an ergonomics part: best recoil cut about -3.5 %, median +4 ergonomics. — [SenseOS](https://senseos.gg/guides/escape-from-tarkov/ergonomics-and-recoil/); [read] Magpul AFG +8 ergonomics, 0 recoil — [Tarkov wiki](https://escapefromtarkov.fandom.com/wiki/Magpul_AFG_tactical_foregrip_(Black))

**Bipod**
- [read] Insurgency (2014): when deployed recoil -70 %, sway -75 %; 0-2 supply by class. — [Insurgency wiki Bipod](https://insurgency.fandom.com/wiki/Bipod)
- [read] Tarkov Harris: recoil -75 when mounted, ergonomics -5. — [Tarkov wiki](https://escapefromtarkov.fandom.com/wiki/Harris_S-BRM_6-9%22_Bipod)
- [read] BF6 1.1.3.5: the bipod's hipfire bonus applies only while deployed. — [TimeSaver](https://timesaver.gg/blog/battlefield-6-best-attachments-points-cost)
- [search] Players report BF6 deploy inconsistency and some guns getting no bonus. — [EA forums](https://forums.ea.com/discussions/battlefield-6-general-discussion-en/the-state-of-bipods-in-bf6/12774848)

**Silencer / suppressor**
- [read] TaCZ (8 types): ADS +0.02 to +0.10; heard range -20 to -24 blocks (file comment example: default 50); muzzle flash hidden; suppressed sound; each differs (e.g. effective range x0.8 to x1.5, recoil x0.8, fire rate x0.9, spread x0.75 to x1.1). — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [read] Siege: the suppressor once cut damage 15 %; the penalty was removed (Operation Brutal Swarm). — [R6 wiki Suppressor](https://rainbowsix.fandom.com/wiki/Suppressor)
- [read] Tarkov: PBS-1 ergonomics -13, recoil -5, accuracy -3, velocity +0.4; QDSS -12 / -0.5 / velocity +0.7. — [PBS-1](https://escapefromtarkov.fandom.com/wiki/AKM_PBS-1_7.62x39_sound_suppressor), [QDSS](https://escapefromtarkov.fandom.com/wiki/KAC_QDSS_NT4_5.56x45_sound_suppressor)
- [read] GTA V: quieter, less flash, no minimap blip in deathmatch; slightly less damage and range. — [GTA wiki](https://gta.fandom.com/wiki/Suppressor)
- [read] BF6 distinguishes flash hider (hides minimap spot only) from suppressor (hides minimap and 3D spot). — [EA 2.1.2.0](https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0)
- [search] CS2 M4A1-S: toggle with secondary fire; removing it raises recoil and lowers accuracy; community says removal is rarely worth it. — [CS wiki M4A1-S](https://counterstrike.fandom.com/wiki/M4A1-S)

**Other muzzles (context for silencer balance)**
- [read] Siege: compensator -35 % horizontal recoil; muzzle brake -45 % first-shot kick and -45 % recentre time; flash hider about -13 % first shot, -15 % overall vertical. (Season of values not stated.) — [Compensator](https://rainbowsix.fandom.com/wiki/Compensator), [Muzzle Brake](https://rainbowsix.fandom.com/wiki/Muzzle_Brake), [Flash Hider](https://rainbowsix.fandom.com/wiki/Flash_Hider)
- [read] Helldivers 2: compensator vertical -30 %, sway +25 %, ergo -5; muzzle brake horizontal -40 %, sway +20 % (some +50 %), ergo -5; flash hider H -20 %, V -10 %, sway +10 %, ergo -3. — [Compensator](https://helldivers.wiki.gg/wiki/Compensator), [Muzzle Brake](https://helldivers.wiki.gg/wiki/Muzzle_Brake), [Flash Hider](https://helldivers.wiki.gg/wiki/Flash_Hider)
- [read] Apex barrel stabilizer by tier: pitch and yaw kick -5/-10/-15 %; random pitch -20/-25/-30 %; random yaw -10/-15/-20 %. — [Apex wiki](https://apexlegends.wiki.gg/wiki/Barrel_Stabilizer)

**Extended magazine**
- [read] Apex, by tier: Alternator 20 -> 24/27/29; G7 10 -> 15/18/20; gold auto-reloads when holstered. — [Apex wiki Extended Mags](https://apexlegends.wiki.gg/wiki/Extended_Light_Mag) (gold removed in Season 30, Aug 2026, [search] [Sportskeeda](https://www.sportskeeda.com/esports/apex-legends-season-30-patch-notes-bloodhound-rework-corrupted-attachments-looting-overhaul))
- [read] TaCZ: level 1 +0.01 ADS, level 3 +0.045. — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [read] Helldivers 2 Liberator: extended 45 rounds, reload 3.0 s (2.0 partial); drum 60, 3.5 s (2.3), ergonomics -15; extended variants -5 to -15. — [Extended](https://helldivers.wiki.gg/wiki/Extended_Magazine), [Drum](https://helldivers.wiki.gg/wiki/Drum_Magazine)
- [search] Fortnite drum mag: +35 % size, -15 % reload speed. — [Fortnite wiki](https://fortnite.fandom.com/wiki/Weapon_Mods)
- [read] GTA V extended clip: +33 % to +300 % by gun. — [GTA wiki](https://gta.fandom.com/wiki/Attachments)
- [read] BF6 2.1.2.0: extended mags got draw-speed and ADS penalties after about 80 % pick rates. — [EA](https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0)

**Extended barrel**
- [read] Siege: damage drop-off reduced 15-20 % (the in-game text claims more range; it does not move the start point); no recoil effect; longer visible model; widely thought weak. — [R6 wiki](https://rainbowsix.fandom.com/wiki/Extended_Barrel)
- [read] BF6: +projectile velocity, -mobility and ADS speed; cost cut 15 -> 5 points (1.3.2.0). — [TimeSaver](https://timesaver.gg/blog/battlefield-6-best-attachments-points-cost)
- [search] Siege Y11S2: extended barrel raises the XK23's damage 49 -> 54. — [Ubisoft Y11S2 designer's notes](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/2MNhboDBmsQKkWb5p8zqsg/y11s2-designers-notes)

**Stock (incl. folding)**
- [read] TaCZ folding stock: removed/folded state ADS -0.10 (faster), aimed spread x1.10; unfolded ADS +0.01, aimed x0.60; SPAS-12 heavy stock recoil x0.72, aimed x0.70, ADS +0.02; tactical SPAS stock recoil x0.8, hip x0.7. — [TaCZ data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)
- [read] Apex standard stock by tier: reload -3.3/-6.7/-10 %; draw -15/-20/-25 %; ADS -15/-20/-25 %; aim drift -15/-25/-45 %. Sniper stock drift -30/-50/-80 %; gold removes movement penalty. — [Standard](https://apexlegends.wiki.gg/wiki/Standard_Stock), [Sniper](https://apexlegends.wiki.gg/wiki/Sniper_Stock)
- [read] PUBG tactical stock (infobox dated 2018): recoil pattern -20 %, ADS +10 %, recovery +5 %, sway -10 %. — [PUBG wiki](https://pubg.fandom.com/wiki/Tactical_Stock)

**Underbarrel grenade launcher, gun shield, ammo holder / side saddle, canisters, mounted rod**
- No trustworthy stat values found (see Gaps).
- [read] Nearest analogue for an ammo holder: PUBG merged shotgun/rifle "bullet loops" into one "Ammo Loops" item (Update 27). — [PUBG wiki](https://pubg.fandom.com/wiki/Attachments)

### Inferences
- [inf] "Fire-mode or ammo" parts (grenade launcher) behave as a second weapon, not a stat modifier, in the games surveyed.
- [inf] Real-time cost matters more for Nublar than for most sources: any scope that renders the world twice (PiP) is a second render pass. [search] Players report large frame drops with PiP scopes in Tarkov and a smaller cost in Squad ([Squad discussion](https://steamcommunity.com/app/393380/discussions/6/6824700612953325902)); this is anecdote. A flashlight that lights blocks dynamically is also costly in Minecraft.
- [inf] TaCZ is the most directly copyable data model: each attachment is a small JSON of addends and multipliers.

### Gaps
- No game numbers for gun shield, side saddle/ammo holder, underbarrel launcher, canisters, or mounted rod; no launcher ammo/reload values were verified.
- CoD millisecond values: not obtained from a primary stat site (TrueGameData, sym.gg); [search] secondary sources even disagree on the sign of the MW2019 Monolithic suppressor's ADS effect.
- Tarkov units assumed to be percent; suppressor sound radius values not found.
- Halo, Borderlands, Destiny, Cyberpunk: only qualitative. Far Cry, Arma: not researched successfully.

## 2. Pure upgrades or trade-offs, and what do designers say?

### Takeaway
The industry is split. Infinity Ward and Tarkov use trade-offs; Treyarch (BO6/BO7), Apex and most loot games use mostly upside and gate power by slots, rarity or price. Developers who saw one dominant part either added penalties or buffed the alternatives.

### Cited Findings
- [search] Treyarch's Matt Scronce on BO6: "we're going to have very, very few cons." — [Game Rant](https://gamerant.com/call-of-duty-black-ops-6-attachment-system-changes/)
- [read] Infinity Ward's Joe Cecot on MW4: "cons are good"; long barrel plus big suppressor plus big optic should carry "healthy penalties"; "You can't build a gun to just play any role." Jacky Reynolds: "we don't want players to be able to do everything." — [Hardcore Gamer interview](https://hardcoregamer.com/infinity-ward-call-of-duty-modern-warfare-4-interview/)
- [search] MW2 (2022) game director Jack O'Hara: "you can't just crank it on one side or you'll end up with too many negatives on the other side." — [Dot Esports](https://dotesports.com/call-of-duty/news/call-of-duty-modern-warfare-ii-enhanced-gunsmith-improved-water-better-ai)
- [read] BF6 dev: extended mags "saw roughly 80% pick rates, heavily skewing weapon viability" and one ammo type "was a no-brainer"; fix was added penalties. — [EA 2.1.2.0](https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0)
- [read] PUBG dev: vertical grip was loved, but "we didn't want to sustain a meta where everyone uses the same attachment", so others were buffed. — [PUBG 20.1](https://pubg.com/en/news/1730)
- [search] Apex removed a barrel stabilizer slot need from the Longbow because an entry-level gun and "requiring lots of attachments to come online are at odds". — [EA Upheaval notes](https://www.ea.com/en/games/apex-legends/apex-legends/news/upheaval-patch-notes)
- [read] Deep Rock Galactic sorts overclocks into Clean (bonus, no penalty), Balanced (bigger bonus plus penalty) and Unstable (largest of both, transformative); one per weapon, unlocked after promotion. — [DRG wiki Overclocks](https://deeprockgalactic.wiki.gg/wiki/Overclocks)
- [search] Riot (Valorant): players always used the same mods on favourite guns, so Riot built them in. A scope attachment did appear on one 2026 rifle (Warden, patch 13.06). — [The Spike](https://www.thespike.gg/valorant/news/how-valorant-s-weapons-were-made/91), [SenseOS](https://senseos.gg/wiki/valorant/weapons/)
- [search] Player view on MW2 (2022): too many parts carried ADS/stability/recoil cons to be worth taking; MW2019 "more accurate = slower" was preferred. — [ResetEra thread](https://www.resetera.com/threads/call-of-duty-modern-warfare-ii-ot-adequate-levels.645372/page-94)

### Inferences
- [inf] Near-pure upgrades almost everywhere: red dot/holo (ADS cost 10-20 ms in TaCZ), flashlight and laser (cost is being seen), stock. Clear trade-offs: long/NV scope, bipod (only when deployed), extended/drum mag, long barrel, suppressor (only when it actually costs ADS, range or damage), folding stock (two states).
- [inf] A part whose only penalty is a hidden stat gets ignored or becomes mandatory; visible penalties (visible laser, flashlight glare, longer model) are readable in play.

### Gaps
- No Riot, Valve, Crytek, 343, Bungie or Embark primary statement was obtained; no GDC talk on Gunsmith was located.

## 3. How do players fit attachments, at what UI cost, and how is PvP protected?

### Takeaway
Six fitting methods: pre-match menu loadout, workbench/shop for currency, inventory drag on loot, live in-field radial, toggle on a key, and fixed variants. PvP is protected by slot caps or point budgets, per-gun allow lists, ranked ban lists, and standardised or attachment-free loadouts.

### Cited Findings

**Menu loadout**
- [read] CoD slot caps: MW2019 5; Cold War 5 (8 with Gunfighter); Vanguard 10; MW2 2022 5 plus per-attachment tuning; BO6/BO7 5 (8 with Gunfighter); MW4 adds "Gunny" one-click builds and share codes. — [CoD wiki Gunsmith](https://callofduty.fandom.com/wiki/Gunsmith), [interview](https://hardcoregamer.com/infinity-ward-call-of-duty-modern-warfare-4-interview/)
- [read] BF6 uses a point budget (100 per weapon per community [search] [Deltia](https://deltiasgaming.com/battlefield-6-open-beta-attachment-system-explained/)); each part has a price, patched often. — [EA](https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0)
- [read] Insurgency charges supply points per part (1-4 in the 2014 game). — [Insurgency wiki](https://insurgency.fandom.com/wiki/Bipod)
- [search] Delta Force: gunsmith with a Calibrate tab, per-attachment tuning, shareable build codes, firing-range trial. — [TimeSaver](https://timesaver.gg/blog/delta-force-gunsmith-guide-missions-share-codes)
- [search] XDefiant: 5 primary, 3 secondary slots; game shut down June 2025. — [XDefiant wiki](https://xdefiant.fandom.com/wiki/XDefiant), [Ubisoft](https://news.ubisoft.com/en-us/article/1EywTnGrZdDqCoxKs2zNhZ/ubisoft-discontinues-development-on-xdefiant)
- [read] Ghost Recon Future Soldier's Gunsmith splits a gun into 10 modification points. — [GR wiki](https://ghostrecon.fandom.com/wiki/Gunsmith)
- [search] Helldivers 2 (May 2025): primaries only, per-weapon level 1-25, parts bought with in-mission currency; level 10 player gate. — [Deltia](https://deltiasgaming.com/helldivers-2-weapon-customization-explained/), [read] [wiki](https://helldivers.wiki.gg/wiki/Attachments)

**Workbench / shop**
- [read] Fortnite Mod Bench: 75 bars to add or switch, free removal (Ch.5 S4). — [Fortnite wiki](https://fortnite.fandom.com/wiki/Weapon_Mods)
- [read] GTA V: bought at Ammu-Nation. — [GTA wiki](https://gta.fandom.com/wiki/Attachments). [search] GTA VI: several outlets say Ammu-Nation fits optics, muzzles, grips, mags, flashlights; no official list found. — [ComicBook](https://comicbook.com/gaming/feature/gta-6s-loadout-system-fixes-one-of-my-biggest-problems-with-gta-5-and-its-a-massive-upgrade/)
- [read] TaCZ: a refit screen (default key Z); attachments are items taken from the player inventory; the server checks an allow list per gun and an optional "attachment lock" before fitting. — [RefitKey](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/input/RefitKey.java), [ClientMessageRefitGun](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageRefitGun.java), [allow lists](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/tacz_tags/attachments/allow_attachments)

**Loot, rarity, auto-equip**
- [read] PUBG auto-attaches picked-up parts and moves them to a new gun (Update 5.2). — [PUBG wiki](https://pubg.fandom.com/wiki/Attachments)
- [read] Apex parts are rarity tiers 1-4 with tiered values. — [Apex wiki](https://apexlegends.wiki.gg/wiki/Attachment)
- [read] The Division: mods have level, rarity, type and small/large size fit. — [Division wiki](https://thedivision.fandom.com/wiki/Weapon_Mods)

**Live in-field swap**
- [search] BF2042 Plus System: hold a key, pick from four slots preset on the deploy screen; director Daniel Berlin said it "landed really well"; it is absent from Portal playlists. — [GamesRadar](https://www.gamesradar.com/battlefield-2042-leaked-gameplay-shows-weapon-customization-on-the-fly/), [Windows Central](https://www.windowscentral.com/how-use-battlefield-2042-plus-system)
- [read] Metro Exodus: swap stock, barrel, magazine, sights on the backpack anywhere; only one spare of each, duplicates scrapped, and players lose parts by accident. — [Metro wiki](https://metrovideogame.fandom.com/wiki/Backpack)
- [read] Crysis: attachments changed in real time in the world. — [Wikipedia](https://en.wikipedia.org/wiki/Crysis)

**Permanent mods, fixed variants, none**
- [search] Cyberpunk 2.0: scopes and muzzles stay swappable, weapon mods cannot be removed once slotted; revolver silencer and LMG scope slots removed. — [PC Gamer 2.0 notes](https://pcgamer.com/cyberpunk-2077-2-0-patch-breakdown)
- [search] Destiny 2: barrel and magazine perks shift range, stability, handling, recoil direction; rolled on the drop. — [D2 wiki Barrels](https://d2.destinygamewiki.com/wiki/Barrels)
- [search] Hunt: Showdown ships silenced or scoped versions as separate weapons (e.g. update 2.1 silenced Winfield); no rationale found. — [WCCFtech](https://wccftech.com/hunt-showdown-content-update-2-1/)
- [search] Halo: variants replace attachments, mostly in custom/Forge/Fiesta. — [Halo Support](https://support.halowaypoint.com/hc/en-us/articles/6882880281364)
- [search] The Finals has none; players both praise the balance and ask for parts. — [Steam](https://steamcommunity.com/app/2073850/discussions/0/4041481833161210339/)

**PvP controls**
- [read] BO7 Ranked: many attachments restricted (CDL rules plus pro "gentlemen's agreements"); you may keep the build, the part is stripped in match. — [Activision](https://support.activision.com/black-ops-7/articles/black-ops-7-ranked-play)
- [search] MW4 CDL ruleset restricts all APEX attachments and lasers. — [NeuralBoost](https://neuralboost.gg/blog/modern-warfare-4-cdl-rules-maps-modes-and-banned-items)
- [read] Siege limits parts per gun (fixed incompatibility lists). — [R6 wiki Vertical Grip](https://rainbowsix.fandom.com/wiki/Vertical_Grip)

### Inferences
- [inf] UI cost, low to high: fixed variants; key toggle; held-item radial or one-screen refit using inventory items (TaCZ); workbench with currency; points budget plus presets plus codes; tuning sliders.
- [inf] A Minecraft mod can reach the loadout-protection results without matchmaking: a server datapack allow list plus the attachment lock covers events and tournaments.

### Gaps
- Warzone-specific rules, Squad's supply/kit fitting, Far Cry and Arma fitting UIs not verified.

## 4. Which systems are loved or hated, and why?

### Takeaway
Liked: visible change, quick swaps, presets and readable trade-offs. Disliked: per-gun grinding, huge part lists that need outside guides, parts that do nothing or are mandatory, and clumsy stowage.

### Cited Findings
- [search] MW2 (2022) unlock web called "mind boggling" by players; others liked less re-grinding. — [Dexerto](https://www.dexerto.com/call-of-duty/modern-warfare-2-players-blast-mind-boggling-attachment-unlock-system-1971528/)
- [read] MW4's Gunny exists because players felt they needed outside guides (developer statement). — [Hardcore Gamer](https://hardcoregamer.com/infinity-ward-call-of-duty-modern-warfare-4-interview/)
- [search] BO6 makes players grind unlocks per weapon (optics carry within class). — [Game Rant](https://gamerant.com/call-of-duty-black-ops-6-attachment-system-changes/)
- [search] BF2042's Plus system was a launch selling point, framed by DICE as quality of life. — [GamesRadar](https://www.gamesradar.com/battlefield-2042-leaked-gameplay-shows-weapon-customization-on-the-fly/)
- [read] Metro's backpack gives anywhere-swaps but no way to see spare parts. — [Metro wiki](https://metrovideogame.fandom.com/wiki/Backpack)
- [read] PUBG players loved the vertical grip enough that it crowded out the rest. — [PUBG 20.1](https://pubg.com/en/news/1730)

### Inferences
- [inf] For a park mod where guns are a side system, grind-gating and more than about 3 slots per gun would add UI without adding play.

### Gaps
- No survey or analytics data on player sentiment; the "loved" evidence is thin and mostly anecdotal.

## PROPOSALS FOR PROJECT NUBLAR (not findings; all values are guesses to playtest)

1. **Data model.** One datapack JSON per attachment: additive aim-time change plus multipliers (recoil V/H, hip spread, aimed spread, velocity, range, capacity, reload, noise radius), like TaCZ. Per-gun allow list equals the parts its model really has. No rarity tiers, no unlock grind, no tuning sliders.
2. **Slots.** At most one each of: sight, muzzle/barrel, underbarrel, side rail, magazine/holder, stock. Only the slots the model has.
3. **Fitting.** Attachments are craftable items fitted in a small refit screen (key, gun shown, parts from inventory); free and reversible. Folding stock, laser, flashlight are key toggles in hand. Server setting to lock refit during matches, plus a per-server ban list; "tournament kit" = fixed builds.
4. **Start values.**

| Part | Effect (guess) |
| --- | --- |
| Holo | 1x clear dot, aimed spread -10 %, no cost |
| ACOG / short scope | 4x / 3x, aim +50 ms |
| Long scope | 8x, aim +150 ms, sway up |
| NV scope | 4x, aim +100 ms, client-side tint; no extra world light |
| Iron | default |
| Laser | hip spread -30 %, dot visible to all |
| Flashlight | visible cone quad and glare on the client; no real block light |
| Vertical grip | vertical recoil -20 %, aim +20 ms |
| Bipod / tripod | recoil -60 % when crouched against a block, nothing otherwise |
| Silencer | heard range -60 %, no flash or tracer, velocity -10 % |
| Extended mag | +50 % rounds, reload +15 % |
| Extended barrel | range and velocity +15 %, aim +40 ms |
| Folded stock | aim -80 ms, recoil +25 % |
| Side saddle / ammo holder | per-shell reload 20 % faster |
| Underbarrel launcher | second fire mode, 1 loaded, server entity |
| M134 shield | blocks frontal shots while firing, move speed down |

5. **DAN-Inject barrels/scopes** as trade-offs: short = faster aim, short range; long = range and dart speed; double = two darts before reload, slower aim.
6. **FPS.** Scopes as screen overlays or FOV zoom, never picture-in-picture by default; laser as one quad and a dot; attachment parts as model visibility toggles, not extra entities.
