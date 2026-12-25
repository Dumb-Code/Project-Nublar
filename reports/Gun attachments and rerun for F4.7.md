# One system runs fifteen guns and parts

**Build one gun system with one data file per gun, and make every sight, grip and barrel in the models a visible choice on that gun.** The server works out each bullet as an instant ray; only darts, nets, flares and rockets fly. Bullets ignore half of the armour, so an automatic kills in about 0.5 to 0.8 s from no armour to full netherite, and in about 2.3 s with Protection IV on every piece. Each gun comes with the parts in its model, swapped in one small screen. Two things set the pace: almost no frame time is free, and the artist must export 14 models and make every clip.

- **[1]** = a source that we read. **[1~]** = seen only in a search summary. **[R1]** = our own files.
- **PROPOSED** = our start value, to tune in playtests. No source backs it.
- 1 block = 1 m. 1 tick = 0.05 s. A player has 20 health. "Prot IV" = Protection IV on all four pieces.

## What changed since the first report

| Topic | First report | Now |
| --- | --- | --- |
| Netherite | Left out | Full table, with vanilla weapons |
| Armour ignored by bullets | 25 % | **50 %** |
| Attachments | None at first | In |
| Rifle hits for a T. rex | 288 to 362 | 43 to 50 |
| Far bullets | A second system | One ray for every bullet |
| Blocks and fences | Safe | Guns break both |
| Nets and stuns on giants | No effect | Work, for a shorter time |
| Tracers | Seen at any range | Vanilla particles stop at 32 blocks, so we draw shapes |
| Gun sounds | 16 to 24 at once | 12. A full sound pool drops new sounds silently |
| Lindstradt | The film's sleep rifle | The film draft gives it a lethal toxin [[1](https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf)] |
| Other games | Apex R-301: 13 damage. Modern Warfare 4 kill times | 15 damage [[2](https://apexlegends.wiki.gg/wiki/R-301_Carbine)]. MW4 changed since, so its times are gone |

**No source found** for kick, flinch and hit-freeze times, or for shell and bullet-hole limits. The first report's numbers were our guesses.

---

## 1. Visual effects

**Found**

- Effects artists keep a flash for 1 to 2 frames [[3](https://realtimevfx.com/t/wondering-how-good-muzzle-flashes-are-made/13540)]. Valve's code uses 0.1 s [[4](https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp)].
- Real belts hold a tracer every 4th or 5th round [[5](https://en.wikipedia.org/wiki/Tracer_ammunition)].
- More than about 3 flashes a second over 20 % of the screen fails the Xbox photosensitivity check [[6](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118)].

**PROPOSED:** one bright flash picture for 0.03 to 0.05 s. No real light. A tracer every 4th round. A slider takes flash and shake down to 0.

- **In normal Minecraft:** a short orange blink, a thin streak, stone chips.
- **In the park:** a dart has no flash. A flare glows red. A stunned raptor crackles blue.

## 2. Balancing

**Found**

- Vanilla armour is hard on small bullets. Ten hits of 4 on netherite do 9.3; one hit of 40 does 20.8 [[7](https://minecraft.wiki/w/Armor)].
- Prot IV then cuts 64 % of the rest [[8](https://minecraft.wiki/w/Protection)].
- A pack maker says that Prot 4 netherite makes guns "almost useless", but stronger guns kill bare players at once [[9](https://github.com/vicmods/pointblank-issues/issues/75)].
- TACZ, a leading gun mod, lets 25 % of its AK damage ignore armour [[10](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)].

**PROPOSED: 50 % of armour ignored** (Big Boar 75 %, shotguns 0 %). Cells show **hits/seconds to kill**: body hits, no healing, worked out with the 26.2 armour code [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)]. One number means hits only.

| Weapon (damage) | None | Iron | Diamond | Netherite | Netherite, Prot IV |
| --- | --- | --- | --- | --- | --- |
| **SG 552** (3.9) | 6/0.5 | 7/0.6 | 9/0.8 | 9/0.8 | 24/2.3 |
| **M16A2** (4.5) | 5/0.45 | 6/0.55 | 8/0.8 | 8/0.8 | 20/2.2 |
| **M134** (2 a tick, after spin-up) | -/0.45 | -/0.65 | -/0.8 | -/0.8 | -/2.3 |
| **Paratus** (7) | 3/0.6 | 4/0.9 | 5/1.2 | 5/1.2 | 13/3.6 |
| **Marlin** (9) | 3/1.2 | 3/1.2 | 4/1.8 | 4/1.8 | 10/5.4 |
| **Big Boar** (22) | 1 | 1 | 2/4 | 2/4 | 3/8 |
| **SPAS-12** pump (16, all pellets) | 2/0.7 | 2/0.7 | 4/2.1 | 4/2.1 | 11/7 |
| *Netherite sword, Sharpness V* (11) [[12](https://minecraft.wiki/w/Netherite_Sword)] | 2/0.6 | 3/1.3 | 6/3.1 | 7/3.8 | 18/10.6 |
| *Bow, Power V* (15) [[13](https://minecraft.wiki/w/Bow)] | 2/1 | 2/1 | 4/3 | 5/4 | 12/11 |
| *Mace, Density V, 8-block fall* (62) [[14](https://minecraft.wiki/w/Mace)] | 1 | 1 | 1 | 1 | 2 |

- **The limit:** with vanilla armour, no single damage number puts both a bare player and Prot IV in 0.5 to 0.8 s.
- **Shields** stop bullets from the front, as with arrows. PROPOSED: shotguns, the Marlin and the Big Boar knock a shield down for 5 s, as an axe does.
- **Projectile Protection** does not count: four pieces would cut 80 %.
- **How:** first check the "armour effectiveness" effect that 26.2 already has for the mace's Breach [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)].

- **In normal Minecraft:** guns win at range, the mace wins up close, and netherite still buys time.
- **In the park:** the same rules.

## 3. Handling

**Found**

- Apex R-301: 0.27 s to aim [[2](https://apexlegends.wiki.gg/wiki/R-301_Carbine)]. TACZ AK: 0.22 s [[10](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json)].
- In Counter-Strike 2 a moving AK is 27 times less accurate than a still one [[15](https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata)].
- Siege and Battlefield 6 cut random recoil, so that it can be learned [[16](https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/1k3EGuOGxKxe6mhOlFBhbj/weapon-recoil-overhaul)] [[17](https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay)].

**PROPOSED**

| Guns | Aim (s) | Draw (s) | Walking speed while aiming |
| --- | --- | --- | --- |
| Dart, net, taser, flare | 0.25 | 0.4 | 70 % |
| SG 552, SPAS-12, UTS-15, Marlin | 0.20-0.25 | 0.4 | 60 % |
| M16A2, Paratus | 0.30-0.35 | 0.5 | 50 % |
| Big Boar, AT4 | 0.6 | 1.0 | 30 % |
| M134 in hand | 0.75 spin-up | 1.2 | 50 %, no jump |

- Spread differs still, moving and in the air. Recoil is a mostly fixed shape.

- **In normal Minecraft:** stop, then shoot.
- **In the park:** riders may shoot from their seat [R1].

## 4. Look and feel

**Found**

- Bungie: testers called one gun useless, then overpowered, after only its shot effect changed [[18](https://mein-mmo.de/en/destiny-overpowered-waffe-198,48479/)].
- The shooter hears many sound layers; others need only a near and a far version [[19](https://splice.com/blog/design-weapon-sound-video-games/)].
- Halo's designer: push a gun's role, and limit it outside that role [[20](https://rewardingplay.com/2011/02/)].

**PROPOSED:** sound, flash and kick start on the click; the hit mark waits for the server. Each gun has its own sound: dart "pft", SPAS pump, M16 three cracks, M134 whine.

- **In normal Minecraft:** you hear which gun fires in the next valley.
- **In the park:** a dart is quiet work. A rifle shot is an alarm.

## 5. Bullet projectiles

**Found**

- MrCrayfish's Gun Mod never sends bullets to clients as entities, "to drastically improve the performance" [[21](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEntities.java)].
- Fortnite's Vector 7 rifle hits instantly up to 100 m [[22](https://fortnite.weirdgloop.org/w/Vector_7_DMR)]. Modern Warfare 4 does so up to about 35 m [[23](https://timesaver.gg/blog/mw4-hitscan-update-35m-ballistic-changes-explained)].
- Vanilla repeats a held use key only 5 times a second [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)], so automatic fire needs its own message.

**PROPOSED**

| Travels as | Guns | Range |
| --- | --- | --- |
| Instant server ray | SPAS-12, UTS-15 | 24 blocks |
| | M134; SG 552; M16A2 and Marlin | 64; 64; 96 |
| | Paratus; Big Boar | 112; 128 |
| | Taser (with a drawn arc) | 16 |
| Flying entity | Dart; net; flare; rocket | 20 to 60; 12; 60; 100 |
| Touch | Electric rod | 3 |

- From half range, damage falls to 60 %. No bullet drop.
- A plain long ray loads chunks [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)]. So rays go in 16-block pieces and stop at the first unloaded chunk.
- All pellets of a shot make one hit.

- **In normal Minecraft:** bullets land where you point. Darts arc like arrows.
- **In the park:** you see the dart fly, and its tail stays on the animal.

## 6. Physics

**Found**

- TACZ bullets break only glass by default [[24](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java)].
- Our fence blocks have no blast resistance, so any vanilla explosion deletes them [R2]. But a wire already has a broken state [R3], repaired with a spool [R4].
- The Finals' rocket fades to no damage at 5.5 m [[25](https://www.thefinals.wiki/wiki/RPG-7)].
- Helldivers 2's mounted gun has a shield and about 120° of free aim [[26](https://helldivers.wiki.gg/wiki/HMG_Emplacement)].

**PROPOSED damage to blocks** (server switch: all, fragile only, off)

| Blocks | To break |
| --- | --- |
| Glass, leaves, pots | 1 hit |
| Wood, wooden fences, doors | 30 damage |
| **Electric fence wire** | 40 damage (about 10 rifle rounds, 2 from the Big Boar), then it goes to its **broken state**. The block stays |
| Stone, brick, iron bars | 200 damage, or one rocket |
| Obsidian, bedrock, machines, containers | Never |

- Cracks show, and heal after 60 s. No drops. At most 8 blocks a tick.
- **AT4:** 60 on a direct hit (only Prot IV survives); blast from 16 down to 0 at 5 blocks, for the shooter too. It arms after 10 blocks, like the real one [[27](https://www.globalsecurity.org/military/library/policy/army/fm/23-25/FM232_4.htm)], and burns 3 blocks behind. It cuts wires but never deletes fence blocks. Use our own blast code: vanilla's is slow on large dinosaurs.
- **Mounted M134:** place it on the ground, and the grip changes to the rod and shield. It turns 120°, shoots tighter, and stops bullets from the front. It overheats after 8 s of fire. Picked up, it keeps ammo and heat.
- Only shotguns, the Big Boar and rockets shove players and small dinosaurs.

- **In normal Minecraft:** glass and planks give way fast. Stone holds for about 50 rifle rounds.
- **In the park:** stray fire cuts a wire, and animals get out.

## 7. DPS

**Found**

- Kill times: Battlefield 6 aims at 0.2 to 0.3 s up close [[17](https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay)]. Halo Infinite's battle rifle needs 1.55 s with a headshot [[28](https://www.halopedia.org/BR75_battle_rifle)].
- After a hit, vanilla ignores equal hits for 10 ticks. Bullets need the `bypasses_cooldown` tag [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)].

**PROPOSED**

| Gun | Damage a second | | Gun | Damage a second |
| --- | --- | --- | --- | --- |
| M134 | 40 | | SPAS-12 pump / semi | 23 / 32 |
| SG 552 | 39 | | UTS-15 | 20 |
| M16A2 | 39 | | Marlin | 15 |
| Paratus | 23 | | Big Boar | 5.5 (22 in one shot) |

- Headshots ×1.5, as already planned for dinosaurs [R5]. Not for pellets.

- **In normal Minecraft:** a zombie falls about as fast as a bare player.
- **In the park:** see the dinosaur table in part 9.

## 8. PvP

**Found**

- 100 ms of delay cut rifle accuracy by 15 % in a 42-player study [[29](https://ftp.cs.wpi.edu/pub/techreports/pdf/21-08.pdf)].
- TACZ rewinds players by the shooter's ping, but not mobs [[30](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java)]. No mod we read rewinds mobs.

**PROPOSED**

- **Presets:** *Standard* (above); *Fast* (double damage); *Even* (bullets ignore armour and enchantments, so an SG 552 kills anyone in 0.5 s).
- **Light rewind:** the server checks a shot against where players and dinosaurs stood one ping plus 3 ticks ago, at most 0.3 s.
- **Non-lethal hits on players:** a dart slows for 5 s, a net holds for 3 s, a taser stuns for 1 s.
- The client sends its trigger and aim, never "I hit".
- **Works with vanilla commands:** `/give` and loot tables hand out a ready gun, with ammo, parts, "endless ammo" or "parts locked". Guns obey teams and the `pvp` rule. Scoreboards count kills [[31](https://minecraft.wiki/w/Scoreboard)], and shots, hits and headshots.

- **In normal Minecraft:** an owner hands out guns by command and scores kills on the sidebar.
- **In the park:** a quiet server switches lethal guns or gun PvP off.

## 9. PvE

**Found**

- ARK's sleep meter fills and drains [[32](https://ark.wiki.gg/wiki/Torpidity)]. In Jurassic World Evolution small dinosaurs need 1 to 2 darts, large ones 3 to 4 [[33](https://videogameguidesdotcom.wordpress.com/2020/09/18/jurassic-world-evolution-how-tranquilizers-work/)].
- **We found no game with a clear overdose**, so players need a warning first. The Lost World draft has one: "sedated two hadrosaurs right into a coma" [[1](https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf)].
- ARK nets hold for about 60 s, but not a Rex [[34](https://ark.wiki.gg/wiki/Net_Projectile)]. Monster Hunter pitfalls hold 10 s, then 2 s less each time [[35~](https://monsterhunterwiki.org/wiki/Template:ItemEffectivenessTable)].
- Real darted animals droop, sway, and may run far before they fall [[36](https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf)].

**PROPOSED: sleep, nets and stuns.** The need grows with the square root of adult mass [R6].

| | Raptor, Dilophosaurus | Gallimimus | T. rex | Triceratops | Brachiosaurus |
| --- | --- | --- | --- | --- | --- |
| Darts to sleep | 1 | 2 | 3 | 5 | 12 |
| Net holds (s) | 12 | 12 | 5 | 5 | 3 |
| Taser or rod stuns (s) | 4 | 4 | 2 | 2 | 1.5 |

- **Awake:** the meter drains 2 % a second, from 6 s after the last dart. Half full: slow and swaying. Full: down in 1 to 3 s.
- **Asleep** in the open: about 3 minutes for small animals, 5 for giants.
- **Overdose line:** one dart above the need, or 30 % if that is more, so one spare dart is always safe. Past it, the bar turns red, the breathing sounds wrong, and the animal loses 1 % of its health a second until the meter drains back at 2 % a second. A third dart costs a raptor about half its health.
- **Repeats** within 60 s last 100, 70, 45, then 25 %, never under 1 s. A netted giant is only slowed and cannot charge.
- **Heard at:** darts, nets and silenced guns 20 blocks; other guns 64; AT4 96. TACZ uses 64, and 16 silenced [[37](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/GunConfig.java)]. One noise for each burst.

**PROPOSED: body hits to kill a healthy adult.** "Defense" in the mod is vanilla armour [R7].

| | Raptor (35 health) | Triceratops (140) | T. rex (155) | Brachiosaurus (300) |
| --- | --- | --- | --- | --- |
| SG 552 | 10 | 48 | 50 | 92 |
| M16A2 | 9 | 41 | 43 | 79 |
| Paratus | 6 | 26 | 27 | 50 |
| Marlin (×1.5 on dinosaurs) | 3 | 13 | 13 | 24 |
| Big Boar (×2) | 1 | 4 | 4 | 7 |
| Shotguns, close | 3 | 12 | 12 | 21 |
| M134 (×0.5), in seconds | 2 | 10 | 10 | 19 |
| AT4 (×1.5) | 1 | 2 | 2 | 4 |

- **In normal Minecraft:** a T. rex takes two SG 552 magazines.
- **In the park:** dart, cage, tow. A flare pulls the T. rex off the visitors, as in the 1993 film [[38~](https://jurassicpark.fandom.com/wiki/Flares)], while keepers land three darts.

## 10. Particle FX

**Found:** vanilla makes no particles past 32 blocks, about a third fewer on Decreased, and none on Minimal [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)]. Our plan keeps to this [R8].

**PROPOSED, for one player's screen, all shooters together**

| Effect | At most | When a frame runs late |
| --- | --- | --- |
| Smoke | 60 | Goes first |
| Shells, within 16 blocks | 48 | Second |
| Bullet holes, 8 s | 64 | Oldest goes |
| Chips and dust, 4 to 8 a hit | 300 | Fewer a hit |
| Tracers (drawn shapes) | 128 | Your own stay |

- **In normal Minecraft:** wood gives splinters, sand gives dust.
- **In the park:** dinosaurs show the planned wound marks [R9].

## 11. Reload

**Found**

- An empty reload is longer: R-301 2.4 s, or 3.2 s when empty [[2](https://apexlegends.wiki.gg/wiki/R-301_Carbine)].
- Gears of War: a perfect press halves the reload and adds 8 % damage; a miss jams the gun [[39](https://gamerant.com/gears-of-war-reloaded-perfect-active-reload-guide/)].

**PROPOSED**

- The server runs the timer and gives the ammo at about 80 %. Before that, a slot change cancels it and nothing is lost or copied. Empty reloads take 25 % longer.
- SPAS-12, UTS-15 and Marlin load round by round; a shot stops the reload.
- **Timed press** (server switch): good press 25 % faster, miss 20 % slower, no press normal. No damage bonus.
- No jams or wear. Rounds left in a magazine are kept.

- **In normal Minecraft:** you take cover to reload.
- **In the park:** one dart, then 4 s while the animal decides about you.

## 12. Ammo count

**Found:** gun mods keep the loaded rounds on the gun item. 26.2 can mark such a value, so that a shot does not replay the "raise item" motion [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)].

**PROPOSED**

- **Seven shared items:** dart (DAN-Inject, Lindstradt), taser cartridge, shotgun shell (SPAS-12, UTS-15), rifle round (M16A2, SG 552, Paratus, M134), heavy round (Marlin, Big Boar), flare, net. The AT4 is its own ammo.
- Loaded rounds are on the gun, spare rounds in the inventory. Only the server changes them.

- **In normal Minecraft:** a stack of rounds replaces your arrows.
- **In the park:** a T. rex needs three darts, so count them.

## 13. HUDs

**Found**

- In a lab test, a number on the gun gave about 35 % fewer dry shots than the worst display [[40](https://www.csit.carleton.ca/~rteather/pdfs/GEM2015_HUDs.pdf)]. A scope hides it, so the small HUD stays.
- TACZ shows a hit mark for 0.3 s, red for a headshot [[41](https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/client/event/RenderCrosshairEvent.java)]: the only sourced time we found.
- Never signal with colour alone [[42](https://learn.microsoft.com/en-gb/gaming/accessibility/xbox-accessibility-guidelines/103)].

**PROPOSED**

- **Small HUD** above the hotbar, built like the vehicle HUD [R10]: gun icon, `24 / 120`, fire mode.
- **On the gun:** two or three bright digits, live on your own gun only.
- **Crosshair:** dot, four ticks (automatics) or ring (shotguns).
- **Hit mark** for 0.2 s: white body, larger gold head, red spreading kill, blue "z" sleep. Damage numbers off.
- **Animal bar:** only over a drugged or stunned animal, within 48 blocks: meter, overdose zone, time to wake.

- **In normal Minecraft:** no gun in hand, no new HUD.
- **In the park:** the keeper reads "2 of 3 darts", then "wakes in 40 s".

---

## 14. Attachments

### What the models hold

We measured where each part sits. Parts in the same place are listed as "one of": **that is our inference.**

| Gun | One of | Can be added |
| --- | --- | --- |
| **M134** | Hand grip / mounted rod with shield | Holo, laser (they share a rail named `forHoloOrLaser`, so perhaps one at a time) |
| **DAN-Inject** | Short / long / double barrel; short / long scope | |
| **SPAS-12** | Foldable / fixed stock | Holo, vertical grip, laser, extended magazine |
| **M16A2** | Iron sight / ACOG | Silencer, side laser, grenade launcher |
| **Paratus** | Iron / holo / long scope; vertical grip / bipod; tan / black | Laser, silencer |
| **UTS-15** | Holo / ACOG | Side laser **and** flashlight (one behind the other), extended barrel |
| **Taser rifle** | | Holo, vertical grip, laser |
| **AT4** | Iron sights / night-vision scope | Laser (it overlaps both sights: check by eye) |
| **Marlin** | Holo / long scope | Ammo holder on the stock |
| **Big Boar** | | Long scope, canisters |
| **Lindstradt** | | Holo |

The taser's cartridge and needles and the AT4's rocket are ammunition. The electric rod has no parts. The net gun, SG 552 and flare gun have no file yet.

### What each part does

| Part | In other games and mods | PROPOSED here |
| --- | --- | --- |
| **Holo sight** | TACZ: aim 0.02 to 0.03 s slower [[43](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)] | Zoom ×1.25, clear dot, no cost |
| **ACOG** | TACZ: 0.015 s slower [[43](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)] | ×3; aim 0.05 s slower |
| **Long scope** | TACZ ×8: 0.09 s slower [[43](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)] | ×6; aim 0.15 s slower; sway |
| **Short dart scope** | None found | ×2, no cost |
| **Night-vision scope** (AT4) | TACZ thermal: aim 10 % slower [[43](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)] | ×3; bright green view at night; aim 0.1 s slower |
| **Laser** | Hip fire tighter by 10 to 30 % in Apex [[44](https://apexlegends.wiki.gg/wiki/Laser_Sight)] | Hip fire 30 % tighter; others see a short beam |
| **Flashlight** (UTS-15) | GTA: lights the dark, gives you away [[45](https://gta.fandom.com/wiki/Attachments)] | Brighter view for you; others see a glow |
| **Vertical grip** | TACZ: 20 % less recoil [[43](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)]. A real test found no benefit [[46~](https://gundigest.com/?p=289306)] | 20 % less recoil; aim 0.02 s slower |
| **Bipod** (Paratus) | Insurgency: 70 % less recoil when set down [[47](https://insurgency.fandom.com/wiki/Bipod)] | 60 % less recoil while you sneak and stand still |
| **Silencer** | TACZ: heard 20 to 24 blocks less far, no flash [[43](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)]. MrCrayfish: damage −25 % [[48](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/GunModifiers.java)] | Heard at 20 blocks, not 64; no flash; range −15 % |
| **Extended magazine** (SPAS-12) | Apex: 20 rounds become 24 to 29 [[49](https://apexlegends.wiki.gg/wiki/Extended_Light_Mag)] | 8 shells, not 6; the real tube holds 5 to 8 [[50](https://en.wikipedia.org/wiki/Franchi_SPAS-12)] |
| **Extended barrel** (UTS-15) | Siege: 15 to 20 % less damage lost with distance [[51](https://rainbowsix.fandom.com/wiki/Extended_Barrel)] | Range +20 %; aim 0.04 s slower |
| **Stock** (SPAS-12) | TACZ: folded aims 0.1 s faster, 10 % wider [[43](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments)] | Foldable: aim 0.05 s faster, 20 % more recoil |
| **Dart barrels** | Real reach: 20 m short, 60 to 75 m long, 40 to 60 m double [[52](https://dan-inject.com/products/tranquilizing-rifles)] | 20 blocks, fast / 60, slow / 40, two darts loaded |
| **Ammo holder** (Marlin) | No number found | Loads each round 20 % faster |

- M134 grip, rod and shield: part 6. Paratus paint: looks only. Grenade launcher and canisters: part 18.
- **Each strong part has a cost.** About 80 % of Battlefield 6 players picked extended magazines, until EA added penalties [[53](https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0)].

### How players fit parts

| Way | Who does it | Cost for us |
| --- | --- | --- |
| **A. Parts come with the gun; one screen swaps them** | TACZ has built-in parts that are never items [[54](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageInstallVirtualAttachment.java)] | **Cheapest.** No items, recipes or icons; nothing to copy or lose |
| B. Parts are items, fitted on a screen | TACZ [[55](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageRefitGun.java)] | 12 or more items, icons, recipes |
| C. At a workbench | Flan's Mod Reloaded [[56](https://github.com/FlansMods/FlansModReloaded/tree/ecabe08/src/main/java/com/flansmod/common/crafting/menus)] | B, plus a block and its model |
| D. Click a part onto the gun | Vanilla bundles [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)] | Hard to discover |

**PROPOSED: A**, because each part fits only its own gun. Hold a key: the gun turns side-on, with a button for each slot. A server can lock parts. B can follow later.

### Stored, checked and shown in 26.2

- **Stored:** one small item component for each slot, because vanilla item files compare whole components [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)].
- **Checked:** the client sends only a slot and a choice. The server checks the held gun, its part list and the lock. PUBGMC skips such checks and looks open to copied parts [[57](https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/network/c2s/C2S_PacketAttachmentRequest.java)]. Extra rounds return to the player when a larger magazine comes off [[58](https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/network/message/send/AttachmentInstallMessage.kt)].
- **Shown:** a vanilla item file draws the base gun plus the chosen part of each slot, with no custom drawing [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)]. Each part is its own model. All twelve files fit vanilla's size limit.
- **Limit:** item files cannot play clips. So the gun in your own hands uses GeckoLib, as our machine items do [R11]; all others use the item file. *First check that GeckoLib can hide single parts.*

### Scopes, lasers, lights and silencers

26.2 can run on Vulkan, and mods with raw OpenGL calls must change [[59](https://fabricmc.net/2026/06/15/262.html)]. TACZ's scope lens uses such calls [[60](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/renderer/scope/ScopeLensRenderer.java)]. Iris shader packs do not run on Vulkan [[61](https://api.modrinth.com/v2/project/iris/version?game_versions=%5B%2226.2%22%5D)].

| Part | Cheapest safe way | Avoid |
| --- | --- | --- |
| **Holo, iron sights** | A bright reticle on the model | - |
| **ACOG, scopes** | Zoom plus a full-screen picture, like the spyglass. The mod already hooks the field of view [R12] | A live picture in the scope, as Point Blank has [[62](https://pointblank-docs.pages.dev/attachments/scopes/)]: it draws the world twice. TACZ's lens cost one player 60 → 35 fps [[63~](https://github.com/MCModderAnchor/TACZ/issues/801)] |
| **Night vision** | The scope picture, a green tint, and vanilla's night-vision brightness for that player only | A new shader |
| **Laser** | One thin quad, as TACZ does [[64](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/model/functional/BeamRenderer.java)]. A dot for your own gun; short beams for others, at most 16 | A ray for every laser |
| **Flashlight** | A glowing lens, and a brighter circle on your own screen. It does not light the cave for friends | Hidden light blocks [[65](https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/event/TemporaryLightManager.java)]. Moving light, because it rebuilds chunks [[66](https://github.com/LambdAurora/LambDynamicLights/blob/c09843c/HOW_DOES_IT_WORK.md)] |
| **Silencer** | Another sound, less distance, no flash | - |

---

## 15. The guns

**PROPOSED**, except the real rates before an arrow. We found no real reload times. Bullets: part 5. Attachments: part 14.

| Gun | Role, and what sets it apart | Magazine | Shots a minute: real → game | Reload |
| --- | --- | --- | --- | --- |
| **DAN-Inject JM** (F4.5) | Keeper's sleep tool: three barrels, three ranges | 1 or 2 | Single shot | 4 s |
| **Lindstradt** (fictional) | Field dart rifle: 60 blocks, faster to load | 1 | Single shot | 3 s |
| **CODA net gun** | Holds an animal with no drug; similar real nets reach 3 to 10 m [[67](https://www.nixalite.com/SiteContent/Documents/PDFs/NetZooka%20UltraNet%2003-25-19.pdf)] | 1 | Single shot | 5 s |
| **Taser rifle** (fictional) | Stops a raptor mid-run | 4; film gun 3 or 4 [[68~](https://www.imfdb.org/wiki/Jurassic_World)] | → 60 | 3 s |
| **Electric rod** | Last-metre defence, no ammo | 20 shocks | → 30 | Recharges |
| **25mm flare gun** | Light, signal, lure; burns 10 s, a similar real flare 7 s [[69](https://www.fisheriessupply.com/orion-safety-25-mm-red-aerial-signal-flares-refill/587)] | 1 | Single shot | 3 s |
| **SPAS-12** | Close stopper: pump, or faster and wider semi | 6 or 8 | 200 to 350 semi [[50](https://en.wikipedia.org/wiki/Franchi_SPAS-12)] → 86 pump, 120 semi | 0.6 s a shell |
| **UTS-15** | Shotgun that lasts, with a flashlight | 7 + 7 | Pump, two tubes [[70](https://en.wikipedia.org/wiki/UTAS_UTS-15)] → 75 | 0.6 s a shell |
| **M16A2** | Accurate 3-round burst | 30 | 700 to 900 [[71](https://en.wikipedia.org/wiki/M16_rifle)] → a burst each 0.35 s | 2.5 s |
| **SG 552** | Compact automatic for caves | 30 | About 700 [[72](https://weaponsystems.net/system/1295-SIG%20SG-552%20Commando)] → 600 | 2.3 s |
| **Marlin 1895SBL** | Heavy lever rifle: top up in a fight | 6 | Lever, 6 + 1 [[73](https://marlinfirearms.com/s/model_70478/)] → 100 | 0.7 s a round |
| **Big Boar** | Anti-giant rifle | 1 | Single shot, 13.8 kg [[74](https://en.wikipedia.org/wiki/Grizzly_Big_Boar)] | 4 s |
| **DRD Paratus** | Marksman rifle with the most choices | 20 | Semi-automatic [[75](https://www.shootingillustrated.com/articles/2012/8/14/drd-tactical-announces-paratus-rifle-line)] → 200 | 3 s |
| **M134** | Fire hose, carried or mounted; overheats | 500 | 2,000 to 6,000 [[76](https://en.wikipedia.org/wiki/M134_Minigun)] → 2,400 | 10 s |
| **AT4** | One huge blast; rocket at 50 blocks a second, really 290 [[77](https://en.wikipedia.org/wiki/AT4)] | 1, then gone | Single shot | None |

The M134's 0.75 s spin-up and half speed copy Team Fortress 2 [[78](https://wiki.teamfortress.com/wiki/Minigun)] and Deep Rock Galactic [[79](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun)].

**What the films show** (search summaries, except the draft)

- **Lindstradt:** a "heavy silver rifle" with a canister [[1](https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf)]. Some hunters carry LAR Grizzlies dressed up as Lindstradts, with twin CO2 tanks [[80~](https://www.imfdb.org/wiki/The_Lost_World:_Jurassic_Park)]. **That probably explains our Big Boar's canisters.**
- **Owen's Marlin** has a low-power ×2.5 scout scope [[68~](https://www.imfdb.org/wiki/Jurassic_World)]. Our model lacks that one.
- **AT4 and M16A2:** we found no Jurassic appearance and claim none.

## 16. What the artist must deliver

Agents make no clips or models. No file has a clip, and only the M134's barrels are a separate moving group.

**Every gun needs**

- Two exports: vanilla item models (base and each part), and a GeckoLib model.
- Clips: idle, draw, put away, fire, inspect [[81](https://tacwiki.mcma.club/zh/gunpack/gun/display/02_animation)]. Code does aiming, sway and kick.
- A flat spot for the ammo digits. No model has a display.
- Mono sounds: 3 close shots, far shot, tail, empty click, draw. All are missing [R13].

| Gun | Split off to move | Extra clips | Extra sounds |
| --- | --- | --- | --- |
| DAN-Inject, Lindstradt | Bolt or breech, dart | Load a dart | Air "pft", dart hit |
| Net gun | **No model file** | Load | Whump, net spread |
| Taser rifle | Cartridge (done) | Swap cartridge | Whine, zap, crackle loop |
| Electric rod | Name the group | Jab | Hum loop, zap |
| Flare gun | **No model file** | Break open, load | Pop, hiss loop |
| SPAS-12, UTS-15 | Pump, shell; the SPAS's folded pose | Pump; load start, one shell, end | Pump, shell in |
| M16A2, SG 552, Paratus | Magazine, bolt or handle; launcher breech; bipod legs. **SG 552: no model file** | Reload, empty reload | Magazine, bolt; SG 552 fire loop |
| Marlin | Lever, round | Lever; load start, one round, end | Lever, round in |
| Big Boar | Bolt, round | Bolt and load | Very deep shot, bolt |
| M134 | Barrels (done), belt | Spin up, loop, spin down, belt, mount | The same as loops |
| AT4 | Safety, sight covers | Shoulder, fire, throw away | Blast, rocket, explosion |

- **Shared sounds:** silenced shot, hits by surface, casings, hit clicks, reload press.
- Agents may make the scope pictures from our reticle textures.

## 17. Performance

Our own test: RTX 3070 Ti, 1440p, every setting at its most [R14].

| View | fps | If guns add 1 ms |
| --- | --- | --- |
| 8 vehicles past 30 walking dinosaurs, day | 118 | about 105 |
| The same at night | **101** | **about 92: fails** |
| 100 Gallimimus walking | 68 | already fails |

At night, about 0.1 ms a frame is free. So dinosaurs and vehicles must get cheaper, or gun effects must shrink when a frame runs late. We found no measured cost for any gun mod, so **every budget is PROPOSED, to measure in game**.

| Part | Budget | Cheapest model |
| --- | --- | --- |
| All gun effects | 0.5 ms a frame, never over 1 ms | One shared pool, cut in the order of part 10 |
| Guns in other hands | Still model, no clips | 20 to 141 boxes a gun |
| Rays | Under 2 ms a server tick | 16-block pieces; an animal counts once, not once for each body slice [R15] |
| M134 | 2 rounds, 1 message a tick | One summed hit for each target |
| Sounds | 12 gun voices | One mixed sound a shot; a loop for automatics. Some devices give the whole game 25 voices [[11](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)] |
| Darts, nets, flares, rockets | 4 a player, 64 a world | Oldest goes first |

**Test:** 10 players fire automatics for 60 s in the night view, with machines running. Compare without guns, with a shader pack, and on Vulkan.

**Reuse:** the body slices [R15], the mod's messages, sounds, particles and settings [R16], hearing ranges [R17], and F4.5's sleep state [R18]. Real head, neck and tail parts are not built yet, so dinosaur headshots wait. Overdose changes F4.5's rule that a dart does no damage (D794).

## 18. Open points

Nothing here blocks the build: without an answer, we build the default.

| Point | Default |
| --- | --- |
| **Must parts be earned?** | No. Every gun comes with all its parts, and swaps are free |
| **What does the M16A2's grenade launcher fire?** The seven ammo items include no grenade | The shared flare: a lure and light up to 60 blocks. No explosives |
| **What do the Big Boar's canisters do?** | Looks only, for the film's dart rifle |
| **Where are the files of the net gun, SG 552 and flare gun?** | The other twelve come first. These three stay hidden until the files arrive |

If the Guns List or the design document says otherwise about a part, that text wins.

## 19. What we could not verify

- **Guns List and design document:** not found in either repo or in Drive.
- **Feel numbers:** almost none from shipped games. We did not watch the developer talks.
- **Attachment numbers:** none for ammo holders, gun shields or grenade launchers.
- **Kill tables** are worked out, not played. **Part positions** ignore box rotation.
- **Land claims:** unchecked whether claim mods stop a bullet that breaks a block.
- **Thin data:** Borderlands, Battlefront, Cyberpunk, Titanfall 2, GTA VI recoil, Point Blank's code. IMFDB, Jurassic-Pedia and Reddit could not be read.

## Sources

1. The Lost World production draft: <https://controlroom.jurassicoutpost.com/app/uploads/2020/09/TheLostWorld-ProductionDraft.pdf>
2. Apex Wiki: R-301: <https://apexlegends.wiki.gg/wiki/R-301_Carbine>
3. RealTimeVFX: muzzle flash practice: <https://realtimevfx.com/t/wondering-how-good-muzzle-flashes-are-made/13540>
4. Valve Source SDK 2013, fx.cpp: <https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp>
5. Wikipedia: tracer ammunition: <https://en.wikipedia.org/wiki/Tracer_ammunition>
6. Xbox accessibility guideline 118: <https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118>
7. Minecraft Wiki: armor: <https://minecraft.wiki/w/Armor>
8. Minecraft Wiki: protection: <https://minecraft.wiki/w/Protection>
9. Point Blank issue 75: Protection IV netherite: <https://github.com/vicmods/pointblank-issues/issues/75>
10. TACZ AK-47 data: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/ak47_data.json>
11. Minecraft 26.2 client jar, decompiled and read: `CombatRules`, `LivingEntity`, `Minecraft`, `Level`, `ClientLevel`, `Library`, `ItemModels`, `CompositeModel`, `ComponentContents`, `DataComponentType`, `LightmapRenderStateExtractor`, `BundleItem`; damage type and enchantment data: <https://piston-meta.mojang.com/mc/game/version_manifest_v2.json>
12. Minecraft Wiki: netherite sword: <https://minecraft.wiki/w/Netherite_Sword>
13. Minecraft Wiki: bow: <https://minecraft.wiki/w/Bow>
14. Minecraft Wiki: mace: <https://minecraft.wiki/w/Mace>
15. Counter-Strike 2 weapon data (GameTracking-CS2): <https://raw.githubusercontent.com/SteamDatabase/GameTracking-CS2/master/game/csgo/pak01_dir/scripts/weapons.vdata>
16. Ubisoft: Siege recoil overhaul: <https://www.ubisoft.com/en-us/game/rainbow-six/siege/news-updates/1k3EGuOGxKxe6mhOlFBhbj/weapon-recoil-overhaul>
17. EA: Battlefield 6 gunplay: <https://www.ea.com/games/battlefield/battlefield-6/news/bf-combat-gunplay>
18. Mein-MMO: Bungie on sound and power: <https://mein-mmo.de/en/destiny-overpowered-waffe-198,48479/>
19. Splice: weapon sound design: <https://splice.com/blog/design-weapon-sound-video-games/>
20. Rewarding Play: notes on the Halo sniper talk: <https://rewardingplay.com/2011/02/>
21. MrCrayfish's Gun Mod: entity registration: <https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/init/ModEntities.java>
22. Fortnite Wiki: Vector 7 DMR: <https://fortnite.weirdgloop.org/w/Vector_7_DMR>
23. TimeSaver: MW4 hitscan change: <https://timesaver.gg/blog/mw4-hitscan-update-35m-ballistic-changes-explained>
24. TACZ ammo config: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/AmmoConfig.java>
25. The Finals Wiki: RPG-7: <https://www.thefinals.wiki/wiki/RPG-7>
26. Helldivers 2 Wiki: HMG emplacement: <https://helldivers.wiki.gg/wiki/HMG_Emplacement>
27. US Army FM 23-25 excerpt: AT4 arming: <https://www.globalsecurity.org/military/library/policy/army/fm/23-25/FM232_4.htm>
28. Halopedia: BR75: <https://www.halopedia.org/BR75_battle_rifle>
29. Xu, Liu and Claypool: latency in CS:GO: <https://ftp.cs.wpi.edu/pub/techreports/pdf/21-08.pdf>
30. TACZ hitbox rewind: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/util/HitboxHelper.java>
31. Minecraft Wiki: scoreboard: <https://minecraft.wiki/w/Scoreboard>
32. ARK Wiki: torpidity: <https://ark.wiki.gg/wiki/Torpidity>
33. Jurassic World Evolution tranquilizer guide: <https://videogameguidesdotcom.wordpress.com/2020/09/18/jurassic-world-evolution-how-tranquilizers-work/>
34. ARK Wiki: net projectile: <https://ark.wiki.gg/wiki/Net_Projectile>
35. Monster Hunter Wiki: item table (search summary only): <https://monsterhunterwiki.org/wiki/Template:ItemEffectivenessTable>
36. Cornell/NYSDEC wildlife immobilisation guide 2025: <https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf>
37. TACZ gun config: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/config/common/GunConfig.java>
38. Jurassic Park Wiki: flares (search summary only): <https://jurassicpark.fandom.com/wiki/Flares>
39. GameRant: Gears of War Reloaded, perfect reload: <https://gamerant.com/gears-of-war-reloaded-perfect-active-reload-guide/>
40. Peacocke, Teather and others 2015: ammo displays: <https://www.csit.carleton.ca/~rteather/pdfs/GEM2015_HUDs.pdf>
41. TACZ crosshair and hit marker: <https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/client/event/RenderCrosshairEvent.java>
42. Xbox accessibility guideline 103: <https://learn.microsoft.com/en-gb/gaming/accessibility/xbox-accessibility-guidelines/103>
43. TACZ attachment data: <https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/attachments>
44. Apex Wiki: laser sight: <https://apexlegends.wiki.gg/wiki/Laser_Sight>
45. GTA Wiki: attachments: <https://gta.fandom.com/wiki/Attachments>
46. Gun Digest: foregrip study, second-hand (search summary only): <https://gundigest.com/?p=289306>
47. Insurgency Wiki: bipod: <https://insurgency.fandom.com/wiki/Bipod>
48. MrCrayfish's Gun Mod: gun modifiers: <https://github.com/MrCrayfish/MrCrayfishGunMod/blob/2ddb4d4/src/main/java/com/mrcrayfish/guns/common/GunModifiers.java>
49. Apex Wiki: extended magazine: <https://apexlegends.wiki.gg/wiki/Extended_Light_Mag>
50. Wikipedia: SPAS-12: <https://en.wikipedia.org/wiki/Franchi_SPAS-12>
51. Rainbow Six Wiki: extended barrel: <https://rainbowsix.fandom.com/wiki/Extended_Barrel>
52. DAN-Inject: rifles: <https://dan-inject.com/products/tranquilizing-rifles>
53. EA: Battlefield 6 update 2.1.2.0: <https://www.ea.com/games/battlefield/battlefield-6/news/battlefield-6-game-update-2-1-2-0>
54. TACZ built-in (virtual) attachments: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageInstallVirtualAttachment.java>
55. TACZ refit packet: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/network/message/ClientMessageRefitGun.java>
56. Flan's Mod Reloaded: workbench menus: <https://github.com/FlansMods/FlansModReloaded/tree/ecabe08/src/main/java/com/flansmod/common/crafting/menus>
57. PUBGMC attachment packet: <https://github.com/Toma1O6/PUBGMC/blob/f8c341e/src/main/java/dev/toma/pubgmc/network/c2s/C2S_PacketAttachmentRequest.java>
58. Superb Warfare attachment packet: <https://github.com/Mercurows/SuperbWarfare/blob/1d830be/src/main/kotlin/com/atsuishio/superbwarfare/network/message/send/AttachmentInstallMessage.kt>
59. Fabric notes for 26.2: <https://fabricmc.net/2026/06/15/262.html>
60. TACZ scope lens: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/renderer/scope/ScopeLensRenderer.java>
61. Iris 26.2 release notes: <https://api.modrinth.com/v2/project/iris/version?game_versions=%5B%2226.2%22%5D>
62. Point Blank scope docs: <https://pointblank-docs.pages.dev/attachments/scopes/>
63. TACZ issue 801: scope frame rate (search summary only): <https://github.com/MCModderAnchor/TACZ/issues/801>
64. TACZ laser beam: <https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/model/functional/BeamRenderer.java>
65. Scorched Guns 2: temporary light blocks: <https://github.com/ribs498/Scorched-Guns-1.20.1/blob/d0daef8/src/main/java/top/ribs/scguns/event/TemporaryLightManager.java>
66. LambDynamicLights: how it works: <https://github.com/LambdAurora/LambDynamicLights/blob/c09843c/HOW_DOES_IT_WORK.md>
67. Nixalite: net gun data: <https://www.nixalite.com/SiteContent/Documents/PDFs/NetZooka%20UltraNet%2003-25-19.pdf>
68. IMFDB: Jurassic World (search summary only): <https://www.imfdb.org/wiki/Jurassic_World>
69. Fisheries Supply: 25 mm red flare: <https://www.fisheriessupply.com/orion-safety-25-mm-red-aerial-signal-flares-refill/587>
70. Wikipedia: UTS-15: <https://en.wikipedia.org/wiki/UTAS_UTS-15>
71. Wikipedia: M16: <https://en.wikipedia.org/wiki/M16_rifle>
72. weaponsystems.net: SG 552: <https://weaponsystems.net/system/1295-SIG%20SG-552%20Commando>
73. Marlin: 1895 SBL: <https://marlinfirearms.com/s/model_70478/>
74. Wikipedia: Grizzly Big Boar: <https://en.wikipedia.org/wiki/Grizzly_Big_Boar>
75. Shooting Illustrated: DRD Paratus: <https://www.shootingillustrated.com/articles/2012/8/14/drd-tactical-announces-paratus-rifle-line>
76. Wikipedia: M134: <https://en.wikipedia.org/wiki/M134_Minigun>
77. Wikipedia: AT4: <https://en.wikipedia.org/wiki/AT4>
78. TF2 Wiki: Minigun: <https://wiki.teamfortress.com/wiki/Minigun>
79. Deep Rock Galactic Wiki: minigun: <https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun>
80. IMFDB: The Lost World (search summary only): <https://www.imfdb.org/wiki/The_Lost_World:_Jurassic_Park>
81. TACZ wiki: animation names: <https://tacwiki.mcma.club/zh/gunpack/gun/display/02_animation>

**Our own files**

- R1: `docs/plan/engineering-backlog.md:13497` (D1157)
- R2: `common/src/main/java/net/dumbcode/projectnublar/registry/BlockInit.java:86-95, 185-193`
- R3: `common/src/main/java/net/dumbcode/projectnublar/block/api/fence/Connection.java:168`, `BlockConnectableBase.java:144`
- R4: `docs/plan/feature-specs.md:3512`
- R5: `docs/plan/engineering-backlog.md:5382` (planned head ×1.5, neck ×1.25, tail ×0.5)
- R6: `common/src/main/resources/data/projectnublar/species/` (health, defense, mass)
- R7: `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/Dinosaur.java:1779` (defense is the vanilla armour attribute)
- R8: `docs/plan/engineering-backlog.md:6982` (Particles setting, 32-block limit)
- R9: `docs/plan/engineering-backlog.md:7190-7228` (wound marks)
- R10: `common/src/main/java/net/dumbcode/projectnublar/client/vehicle/VehicleHud.java`
- R11: `common/src/main/java/net/dumbcode/projectnublar/item/GeoMultiBlockItem.java`, `client/renderer/SimpleGeoItemRenderer.java`
- R12: `AbstractClientPlayerMixin` in both loaders' mixin lists (field of view)
- R13: `docs/plan/art-list.md:2960-3018` (gun art and sounds)
- R14: `docs/performance-baseline.md:160-189, 253-268`
- R15: `common/src/main/java/net/dumbcode/projectnublar/entity/dinosaur/BodyHits.java`, `DinosaurPart.java`, `PartEntity.java`
- R16: `common/src/main/java/net/dumbcode/projectnublar/network/NublarPayloads.java`, `registry/SoundInit.java`, `registry/ParticleInit.java`, `config/NublarConfig.java`
- R17: `docs/plan/engineering-backlog.md:8005-8017` (hearing ranges, D716)
- R18: `docs/plan/engineering-backlog.md:10621-10725` (F4.5, the DAN-Inject and the sleep state), D794 at line 13052
- Gun models: `Dumb-Code/ProjectNublar-Assets`, `assets/weapons`, twelve files, read and measured on 2026-12-25.
- Research notes: `research_notes/Gun attachments and rerun for F4.7/` and `research_notes/Gun design research for F4.7/`.
