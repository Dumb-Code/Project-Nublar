# Gun animation, effects and sound: gap fill (round three)

Date 2026-12-25. Tags: **[CODE]** read in source or data files; **[READ]** web page or PDF fetched; **[SNIP]** search-result summary only; **[COMP]** computed by script or arithmetic; **[INF]** inference.

Sources read as code or data (cloned, shallow):
- TACZ, commit b971bad (2026-12-06), Forge 1.20.1: https://github.com/MCModderAnchor/TACZ . Code is GPL-3.0 (LICENSE). The default gun pack says `"license": "CC BY-NC-ND 4.0"` (`.../tacz_default_gun/assets/tacz/gunpack_info.json`): **its models, clips and sounds must not be copied or adapted into Nublar**; timings are used here only as reference facts.
- Superb Warfare (commit dated 2026-12-25): https://github.com/Mercurows/SuperbWarfare . Code GPL-3.0, assets All Rights Reserved.
- MrCrayfish Gun Mod (2023): https://github.com/MrCrayfish/MrCrayfishGunMod
- Valve Source SDK 2013: https://github.com/ValveSoftware/source-sdk-2013
- Titanfall 2 script dump (unofficial, 2018): https://github.com/Syampuuh/Titanfall2
- Minecraft 26.2 decompiled client (local cache, `/root/.cache/minecraft-modding-mcp/decompiled/cbba7584.../`).

Path shorthand: `TP` = https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun ; `TJ` = https://github.com/MCModderAnchor/TACZ/tree/main/src/main/java/com/tacz/guns ; `SW` = https://github.com/Mercurows/SuperbWarfare .

## Q1. What clip list, bone split and sound list should the artist deliver?

### Takeaway
Real clip lengths now exist for every gun class (TACZ and Superb Warfare data). The pattern is: a clip is longer than the gameplay lock, and the "ammo counts" moment is a separate data value set just after the magazine-in sound. Arms are the vanilla player arm hung on a locator bone, with no IK. The delivery tables are in the PROPOSED section.

### Cited Findings

#### TACZ timing model
- [CODE] Each gun has `draw_time`, `put_away_time`, `aim_time`, `sprint_time`, `bolt_action_time`, and `reload.feed` (when ammo counts as loaded) and `reload.cooldown` (when the gun can be used again), each `tactical` and `empty`. Scripted guns override these in `script_param` (`reload_feed`, `intro`, `loop`, `loop_feed`, `ending`, `intro_empty_feed`, per extended-magazine level). [TP data/tacz/data/guns](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns)
- [CODE] "Magazine out / in" are not engine events. They are `sound_effects` keyframes inside the clip; only `feed` changes ammo. [TP animations](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/animations)

Keyframe examples (seconds) [CODE]:

| Gun, clip (length) | Sound keyframes | feed / cooldown |
|---|---|---|
| M4A1 reload_tactical (2.37) | start 0.00, mag out 0.87, mag in 1.27, end 1.77 | 1.40 / 1.87 |
| M4A1 reload_empty (2.67) | raise 0.00, mag out 0.50, mag hit 0.90, mag in 1.23, charge 1.83, end 2.07 | 1.87 / 2.20 |
| M700 reload_tactical (2.60) | raise 0.00, mag out 0.45, mag in 1.45, end 1.65 | 1.75 / 2.25 |
| M249 reload_tactical (5.93) | cover open 0.40, mag out 1.10, mag up 2.17, mag in and belt 3.53, cover close 4.50, end 5.20 | 4.70 / 5.90 |
| M870 reload_intro_empty (2.17) | open 0.17, shell drop 0.83, side load 1.00, close 1.37, twist 1.83 | 1.35 (intro_empty_feed) |
| M870 reload_loop (0.70) | shell in 0.20 | loop_feed 0.25 |
| M870 bolt (0.77) | pump back 0.10, pump forward 0.33, shell drop 0.60 | bolt_time 0.55 |
| M700 bolt (0.85) | bolt out 0.05, bolt in 0.30, shell drop 0.60 | 0.75 |
| Double barrel reload_tactical (1.80) | break open 0.00, shell in 0.93, close 1.33 | 1.23 / 1.60 |
| M1866 lever bolt (0.60) | lever out 0.08, round out 0.12, lever in 0.28 | bolt_time 0.45 |

#### Clip lengths by class, TACZ default pack
All [CODE]/[COMP], seconds. "data" = gameplay value, "clip" = animation length.

| Class (gun) | draw data / clip | put away | fire clip | cycle clip | tactical clip (feed) | empty clip (feed) | shell loop: in / each / out | inspect |
|---|---|---|---|---|---|---|---|---|
| AR (M16A4) | 0.43 / 0.78 | 0.53 | 0.63 | - | 2.33 (1.33) | 3.10 (2.17) | - | 6.17 |
| AR (M4A1) | 0.30 / 0.80 | 0.43 | 0.63 | selector 0.67 | 2.37 (1.40) | 2.67 (1.87) | - | 8.87 |
| AR (HK416 / G36K) | 0.47, 0.60 / 0.78 | 0.53, 0.60 | 0.63, 0.57 | selector 0.4-0.6 | 2.30, 2.63 (1.30, 1.80) | 2.60, 3.23 (1.86, 2.40) | - | 7.87, 5.93 |
| DMR (SVD) | 0.63 / 0.88 | 0.87 | 0.52 | - | 2.88 (1.75) | 3.18 (2.23) | - | 6.70 |
| Pistol (Glock 17) | 0.32 / 0.71 | 0.40 | 0.52 | - | 1.93 (1.05) | 2.28 (1.63) | - | 11.25 |
| Bolt (M700 / AWP) | 0.35 / 0.85, 1.00 | 0.43, 0.75 | 0.77, 0.85 | bolt 0.85, 1.27 | 2.60, 3.00 (1.75, 2.05) | 3.70, 3.72 (2.85) | - | 5.65, 12.78 |
| Anti-materiel (M95) | 1.03 / 1.30 | 0.87 | 1.23 | bolt 1.70 | 4.50 (2.80) | 5.60 (4.93) | - | 7.20 |
| Lever (M1866) | 0.60 / 0.73 | 0.57 | 0.38 | 0.60 (fast 0.30) | - | - | 0.60 / 0.53 / 0.55 (empty end 1.28) | 6.32 |
| Pump (M870) | 0.25 / none | 0.47 | 1.03 | 0.77 | - | - | 0.47 (empty 2.17) / 0.70 / 0.73 | 11.5 |
| Pump-semi (SPAS-12) | 0.25 / 0.96 | 0.60 | 0.80 | 0.60; mode switch 0.88-1.58 | - | - | 0.70 (empty 2.43) / 0.67 / 0.87 | 9.47 |
| Semi shotgun (M1014) | 0.40 / 0.73 | 0.77 | 0.67 | - | - | - | 0.50 (empty 1.80) / 0.67-0.70 / 0.72 | 10.27 |
| Break-open (double) | 0.27 / 0.57 | 0.23 | 1.20 | - | 1.80 (1.23) | 2.47 (1.83) | - | 7.93 |
| Single shot (Springfield 1873) | 0.45 / 0.80 | 0.40 | 0.62 | - | - | 2.95 (2.10) | - | 11.33 |
| Belt LMG (M249 / PKM) | 1.00, 1.23 / 1.43, 1.57 | 0.67, 0.83 | 0.77 | - | 5.93, 9.40 (4.70, 7.77) | 7.60, 10.90 (6.40, 9.40) | - | 9.05, 8.07 |
| Minigun | 1.40 / 2.05 | 1.25 | 0.17 | spin loop 1.00; over_heat 2.60 | - (inventory feed 1.55) | - (2.25) | - | 13.85 |
| Rocket (RPG-7) | 0.75 / 1.40 | 0.73 | 0.77 | - | - | 3.53 (2.63) | - | 5.87 |
| Grenade launcher (M320) | 1.18 / 1.18 | 1.17 | 0.58 | - | - | 3.04 (1.78) | - | 5.88 |

Source: [TP](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun)

#### Superb Warfare lengths (seconds)
[CODE] [SW animations/bedrock/gun](https://github.com/Mercurows/SuperbWarfare/tree/main/src/main/resources/assets/superbwarfare/animations/bedrock/gun):
- AK-47: fire 0.38, reload_normal 2.47, reload_empty 3.17, drum 2.97 / 3.57, change_fire_mode 0.4, underbarrel fire 1.2.
- M4: 2.67 / 2.92. Mk14: 2.7 / 3.35. Glock: 2.08 / 2.25. AA-12: 2.7 / 3.5. M2HB: 5.1 / 6.25. Devotion LMG: 3.55 / 4.3.
- M870: fire 0.85, prepare 0.4, prepare_load 1.62, iterative_load 0.73, finish 0.5, bolt 0.53.
- Marlin (lever): fire 0.85, bolt 0.7, prepare 0.3, iterative_load 0.85, finish 0.75.
- Kar98k: bolt 1.0, prepare 1.55, iterative_load 0.7, finish 0.93, clip reload 2.9.
- RPG: reload 5.0. Javelin: 4.0. M79: fire 1.2, reload 1.94. Taser: reload 2.58. Hunting rifle: 3.0.

#### Published game data for comparison
- [CODE] Titanfall 2 (`reload_time` / `reloadempty_time` / `deploy_time` / `holster_time`; the `_late1` value in brackets): R-201 2.2 (1.65) / 2.92 (2.38) / 0.7 / 0.5; R-97 1.8 (0.76) / 2.35 (1.35) / 0.66 / 0.5; Spitfire LMG 2.8 / 3.33 / 0.9 / 0.6; Kraber 2.5 / 3.61 / 0.8 / 0.5, rechamber 1.6; EVA-8 2.75 / 3.0 / 0.8 / 0.5; Archer 3.0 / 3.0 / 0.8 / 0.5. ADS in 0.2-0.4. [scripts/weapons](https://github.com/Syampuuh/Titanfall2/tree/master/scripts/weapons)
- [SNIP] Apex R-301: tactical 2.4, full 3.2, draw 0.6. [EA forum](https://forums.ea.com/discussions/apex-legends-feedback-en/apex-legends-r-301-carbine-stats-season-9-damage-handling-and-more/8498396), [wiki](https://apexlegends.wiki.gg/wiki/AR)
- [SNIP, weak] CS2 AWP reload 3.67; a patch lengthened its deploy to 1.25. [tradeit](https://tradeit.gg/blog/cs2-weapon-stats/)

#### Required clip names and state machine
- [CODE] TACZ per-gun names: `static_idle`, `static_bolt_caught`, `draw`, `put_away`, `shoot`, `reload_tactical`, `reload_empty`, `reload_intro`, `reload_intro_empty`, `reload_loop`, `reload_end`, `bolt`, `inspect`, `inspect_empty`, `_xmag_N` variants. Shared "rifle default" set, filled in when a gun lacks it: `idle` 7.27, `run_start` 0.3, `run` 0.8, `run_hold`, `run_end` 0.65, `walk_forward/backward/sideway/aiming` 1.0, `draw` 0.7, `put_away` 0.47, `ADS_up` 0.63, `ADS_down` 0.6, `slide*`, `melee_push` 0.71, `melee_stock` 0.71, `melee_bayonet_1..3`. [TJ resources](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/animations)
- [CODE] The state machine is Lua with layered tracks: a static line (5 low parallel tracks, base, bolt-caught, safety, ADS, main, sprint, 5 high), a gun-kick line, and a blending line (movement, slide, over-heat, loop). [default_state_machine.lua](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/scripts/default_state_machine.lua)

#### Bone split (TACZ geo files)
[CODE] [TP geo_models/gun](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/geo_models/gun)

Common to almost every gun: `root`; `lefthand` > `lefthand_pos`; `righthand` > `righthand_pos`; `camera`; `views` > `idle_view`, `iron_view`, `refit_*_view`; `positioning` > `thirdperson_hand`, `ground`, `fixed`; `muzzle_flash`, `muzzle_pos`, `shell`, `scope_pos`, `stock_pos`, `grip_pos`, `laser_pos`; `constraint`. Swappable parts are sibling groups (`stock_default`, `muzzle_default`, `mag_standard`, `mag_extended_1..3`, `sight_folded`). A `_illuminated` name suffix renders the bone full-bright (`TJ client/model/bedrock/BedrockModel.java:61`).

| Action | Moving bones (gun) |
|---|---|
| Box magazine | `mag_and_lefthand` > `lefthand`, `mag_and_bullet` > `magazine`, `bullet_in_mag`; `mag_release`, `bolt`, `pull` (charging handle) (M16A4, M4A1) |
| Bolt action | `bolt_group` > `bolt_rotate`, `bullet_in_bolt`; `bullet_in_barrel`; `striker` (AWP) |
| Pump | `pump` > `fore_grip`; `bolt2` > `bolt`; `bullet`, `bullet_in_barrel` (SPAS-12) |
| Lever | `lever`, `hammer`, `bolt`, `bullet_in_bolt`, `carrier`, `elevator`, `bullet_in_mag` (M1866) |
| Break-open | `rear_part` (with `lever`, `trigger`) and `front_part` (with `barrels`, `ejector`, `bullet_1`, `bullet_2`) (double barrel) |
| Belt fed | `cap` (feed cover), `pull_handle`, `magazine` > `chain_anim` > numbered link bones, `box` (M249) |
| Rotary | `barrel_rotate` > `rings`, `barrels`, `muzzle_default`, `barrel_illuminated` (minigun) |
| Rocket | `mag_hand` > `rocket`, `lefthand` (RPG-7) |
| Single-shot launcher | `chamber` > `barrel`, `round` > `head`, `case` (M320) |
| Bipod | `bipod` > `bipod_l`, `bipod_r` (M95); extra clips `crawl_bipod`, `crawl_bipod_end` 0.6 each |

- [SNIP] GeckoLib animates groups only; the group pivot is the joint. [wiki](https://github.com/bernie-g/geckolib/wiki/Making-Your-Models-(Blockbench))
- [SNIP] Point Blank content needs GeckoLib and Blockbench; a community doc shows reload keys `load`/`unload`; Vic's Point Blank is succeeded by PointBlank: Jelly. [CurseForge](https://www.curseforge.com/projects/961053), [doc](https://docs.google.com/document/d/1z-Cmo5G1Eh8tHSid2nMXDQaBgLqsQktg-heSHn2EPBY/export?format=pdf)

#### First- and third-person presentation
- [CODE] TACZ draws the vanilla skinned player arm at the `lefthand_pos` / `righthand_pos` bones (`RenderHelper.renderFirstPersonArm`). No IK: the clip moves the arm locator. [LeftHandRender.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/model/functional/LeftHandRender.java)
- [CODE] ADS: the gun matrix is interpolated from the inverse of the `idle_view` node to the inverse of the `iron_view` or scope view node, by an aim progress smoothed with second-order dynamics (f 1.2, damping 1.2, r 0.5). Switching sight views: (0.35, 1.2, 0.3). FOV: (0.5, 1.2, 0.5). [FirstPersonRenderGunEvent.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/event/FirstPersonRenderGunEvent.java)
- [CODE] TACZ cancels vanilla hand bob for guns and uses its walk/run clips. Procedural fire kick on the root: 0.3 s ease-out-cubic, Perlin x ±0.2 px, yaw ±0.0136 rad, y 0.1 px, faded out by ADS. Jump/land sway: up to -2 px, 0.3 s jump, 0.15 s landing, dynamics (0.28, 1.0, 0.65). Same file.
- [CODE] MrCrayfish sway: angle = (view rotation - vanilla `xBob`/`yBob`) x sensitivity, halved at full ADS. It undoes vanilla bob and re-applies a scaled one (`sin(walk*pi)*bob*3` roll, `|cos(walk*pi-0.2)*bob|*5` pitch; bob x4, x8 sprinting, x config). [GunRenderingHandler.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/HEAD/src/main/java/com/mrcrayfish/guns/client/handler/GunRenderingHandler.java)
- [CODE] Superb Warfare idle sway: `swayX = A * -0.008 * sin(t) * (1 - 0.95*zoom)`, `swayY = A * 0.125 * sin(t - 1.585) * (1 - 0.95*zoom)`, t advancing by `A*0.05` per frame-time unit, A = pose x gun SWAY. [ClientEventHandler.kt](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/event/ClientEventHandler.kt)
- [CODE] TACZ recoil is a keyframed curve (time in s, random range per key), spline-interpolated, applied by adding the per-frame difference to the player's pitch and yaw. M870 pitch keys: 0:5.5, 0.1:4.5, 0.13:5.0, 0.4:-0.5, 0.53:0.25, 0.65:0; yaw 0:-1.75, 0.1:-1.5, 0.5:0.15, 0.65:0. Scaled by attachments and by `1 - aim + aim/min(sqrt(zoom),1.5)`. [CameraSetupEvent.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/event/CameraSetupEvent.java)
- [CODE] MrCrayfish camera recoil: per tick consumes `recoil * deltaFrameTime * 0.15`; the first 20% of progress pitches up by the whole angle, the last 80% returns it (net zero). [RecoilHandler.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/HEAD/src/main/java/com/mrcrayfish/guns/client/handler/RecoilHandler.java)
- [CODE] Third person, TACZ default vanilla-model pose (radians, plus head yaw/pitch): hold rightArm yRot -0.3, leftArm yRot 0.8, both xRot -1.4; aim yRot -0.35 right, xRot -1.6. Minigun: body yaw +0.8, right arm (yRot -1.0, xRot -0.1), left (yRot -0.1, xRot -1.0). [ThirdPersonManager.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/api/client/other/ThirdPersonManager.java)
- [CODE] With PlayerAnimator installed, TACZ uses player animations instead: `hold_upper`, `aim_upper`, `normal_fire_upper`, `aim_fire_upper`, `reload_upper`, `walk_*`, `run_*`, `crouch_*`, `lie*`, `melee*_upper`, `ride_lower`. [player_animator](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/player_animator)
- [CODE] TACZ compat packages: ar, carryon, cloth, controllable, jei, kubejs, oculus, optifine, playeranimator, shouldersurfing. None for Epic Fight, Better Combat or first-person-model mods. [compat](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/java/com/tacz/guns/compat)
- [SNIP] Epic Fight's combat renderer takes the arms before TACZ's hand renderer, so draw, reload and inspect vanish; a third-party patch restores them. Another patch tells First-person Model not to draw its body while a TACZ gun is held. [Epic Fight compat](https://www.curseforge.com/minecraft/mc-mods/epic-fight-tacz-first-person-compat), [FP Model compat](https://www.curseforge.com/minecraft/mc-mods/tacz-first-person-compat)

#### Sound layout
- [CODE] TACZ sound keys: `shoot` (self), `shoot_3p` (others), `silence`, `silence_3p`, `dry_fire`, `draw`, `put_away`, `reload_tactical`, `reload_empty`, `inspect`, `inspect_empty`, `bolt`, `fire_select`, `unload`, `install`, `uninstall`, `melee_*`, `head_hit`, `flesh_hit`, `kill`. Most guns drive reload audio from clip keyframes instead. [SoundManager.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/sound/SoundManager.java)
- [CODE] Defaults: fire audible 64 blocks, suppressed 16, other gun sounds 16. Shot volume 0.8, suppressed 0.6, pitch 0.9 + random x 0.125. Concurrency per (entity, sound id): normal 2, shots and keyframe sounds 4, hit sounds 1. [SoundPlayManager.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/sound/SoundPlayManager.java), [SoundConfig.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/config/client/SoundConfig.java)
- [COMP] TACZ shot files have the tail baked in: M4A1 3.26 s, M870 4.22 s, minigun 3.82 s, M95 6.0 s. First-person files are stereo, `_3p` files mono (several 22.05 kHz). Minigun has `windup` 1.58 s, `winddown` 2.25 s, `barrel_whine_low_speed` 1.08 s loop, `barrel_whine1` 0.17 s per shot.
- [CODE] Superb Warfare names per gun: `_fire_1p`, `_fire_1p_s`, `_fire_3p`, `_fire_3p_s`, `_far`, `_veryfar`, plus `_mag_out`, `_mag_in`, `_bolt`; minigun adds `_rotate`; three casing sounds (normal, shotgun, 50cal). `SoundRadius`: AK-47 14, M870 16, taser 4. Its distant-sound helper reaches radius x 16 blocks and delays by distance (about 17 blocks per tick). [sounds.json](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/generated/resources/assets/superbwarfare/sounds.json), [SoundTool.kt](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/tools/SoundTool.kt)
- [CODE] Vanilla 26.2 `sounds.json` entry: `volume`, `pitch` (single numbers, **no ranges**), `weight`, `preload`, `stream`, `attenuation_distance` (16), `type`. Randomness comes from several weighted entries or from code. `SoundEngine/SoundEventRegistrationSerializer.java`.
- [CODE] **Correction to round two:** 26.2 clamps playback pitch to **0.5-2.0** and volume to 0-1; volume above 1 only widens range (`max(volume,1) x attenuation_distance`). `net/minecraft/client/sounds/SoundEngine.java`.
- [CODE] Channel pools: total = device mono sources (30 default); streaming = clamp(sqrt(total),2,8); static = clamp(total - streaming, 8, 255). `com/mojang/blaze3d/audio/Library.java`.

#### Designer-named layers, libraries, loudness
- [READ] Charles Maynes (film and game sound editor, 2007): base recording, mechanism layer, low and high sweeteners, natural ambience. Recording positions: at the muzzle 8-12 ft, behind 10-12 ft, about 30 ft behind, shooter shoulder plus lavalier. [Game Developer](https://www.gamedeveloper.com/audio/weapons-sound-effects-recording-and-design-for-the-next-generation)
- [SNIP] Insurgency: Sandstorm alters individual layers at run time by distance, occlusion, location and direction. [Unreal spotlight](https://www.unrealengine.com/spotlights/how-insurgency-sandstorm-raises-the-bar-for-realistic-first-person-shooters) (page itself returned 403)
- [READ] Battlefield 6 (DICE audio team interview): bullet cracks and whiz-bys trigger only for enemy fire; enemy weapons aimed at you are attenuated less over distance. No layer breakdown. [A Sound Effect](https://www.asoundeffect.com/battlefield-6-game-audio/)
- [READ] Sonniss GDC bundle licence v2.0 (27 Aug 2026): commercial game use, no attribution; no redistribution of the sounds as sounds (modified or not); AI training forbidden. [licence](https://sonniss.com/gdc-bundle-license/). Note: a public mod repository that commits the raw files may count as redistribution; check before committing.
- [SNIP] Sony ASWG-R001 loudness: -24 ±2 LUFS home, -18 ±2 portable, true peak -1 dBTP. [Flux docs](https://doc.flux.audio/mira/Metering_Loudness.html), [ITU-R BS.2434](https://www.itu.int/dms_pub/itu-r/opb/rep/R-REP-BS.2434-2018-PDF-E.pdf)

### Inferences
- [INF] Author clips about 0.4-0.6 s longer than the gameplay lock, and put "ammo counts" 0.1-0.6 s after the magazine-in frame, as TACZ does.
- [INF] The mod's models are Blockbench `java_block` files, which hold no bone animation. Moving parts need a bone-capable project (GeckoLib or Bedrock) or code-driven part transforms. I did not check what the mod already uses for animation; check before planning.
- [INF] With about 25 static voices shared with dinosaurs, a 3-6 s baked tail per shot at automatic fire rates will fill the pool. Cap own-shot voices per shooter at 2-3 and others at 1-2, or ship a short shot plus one tail played when the trigger is released.
- [INF] Stereo sounds do not attenuate by position in Minecraft, so every third-person, far and impact file must be mono.

### Gaps
- No Halo tag data. No reliable CS2 `weapons.vdata` values.
- Point Blank clip files not read. Superb Warfare keyframe events not read.
- No layer-level source from Destiny, Tarkov or Hunt audio designers (searches returned only general features).
- No Better Combat compatibility source found.
- No published loudness target specific to gunshots.

## Q2. Which still-unsourced effect values can now be replaced by values read from code or data?

### Takeaway
Flash, smoke, shell, tracer, bullet-hole, impact, arc, laser, recoil and shake values now have code sources, and Eiserloh's formulas come from his own slides. Hitmarker, hit-stop, flinch timings and any blocky-art sizing rule remain unsourced.

### Cited Findings

#### Muzzle flash and smoke
- [CODE] TACZ legacy flash: **50 ms**, grows from zero in the first 25 ms, size 0.5 x gun scale, random roll 0-360, drawn twice (translucent, then glow at half size). Not drawn with a suppressor. [MuzzleFlashRender.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/model/functional/MuzzleFlashRender.java)
- [CODE] TACZ current flash particle: 1 billboard, lifetime **0.02 s**, size 0.45 x scale, roll ±60, one of **14 frames** of 64x64, `energy_swirl` material. Smoke: 15 (per gun 18-50) x random(0.25,1) puffs, life **0.12-0.25 s**, size 0.1 growing to 0.32, drag 1.5, speed 6 x gun factor, grey, alpha about 0.5 fading to 0, 6-frame flipbook. [particle_definitions](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/particle_definitions)
- [CODE] Per-gun flash scale: pistol 0.4, lever 0.35, M4 0.65, M16/double 0.75, bolt rifle 1.0, shotgun 1.2, minigun 1.5, M95 2.0; none for RPG and M320. Smoke scale 1-2.5. Display files, [TP display/guns](https://github.com/MCModderAnchor/TACZ/tree/main/src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/display/guns)
- [CODE] Flash light: the gun's own light level is raised by at most 10 levels, capped at 12, unless already 12 or more. A silencer without flash hider sets flash scale 0 and keeps smoke. [MuzzleParticleManager.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/particle/MuzzleParticleManager.java)
- [CODE] MrCrayfish: one full-bright quad with a two-half texture (second half for enchanted guns), scale from gun data, ramped by partial tick. [GunRenderingHandler.java](https://github.com/MrCrayfish/MrCrayfishGunMod/blob/HEAD/src/main/java/com/mrcrayfish/guns/client/handler/GunRenderingHandler.java)
- [CODE] Source SDK: 4 flash materials, life 0.1 s, size random 6-9 units tapering along several quads, scale ±0.25, roll 0-360; smoke 0.5-1.0 s. [fx.cpp](https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp)

#### Tracers
- [CODE] TACZ: stretched model, length = min(0.85 x distance per tick, 0.8 x distance to the eye); width 0.005 x max(1, distance/3.5) so far tracers do not vanish; full-bright scrolling texture; hidden for the first 5 ticks within 2 blocks of the shooter; first person starts at the muzzle and converges to the real path by 50 blocks. Default data `tracer_count_interval` 0 = **every bullet** (interval N = every N+1th). Data speeds 60 (grenade), 80 (RPG), 150 (shotgun, pistol), 270-360 (rifles), 575 (AWP). [EntityBulletRenderer.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/renderer/entity/EntityBulletRenderer.java)

#### Shell ejection
- [CODE] TACZ: analytic motion (no collision), only for the local player, queue cap **128**, life **1.0 s** (1.5 minigun, lever), gravity -10 to -20, velocity rifle [5,2,1] ± [1,1,0.25], shotgun [5,0.5,1], bolt [8,2,-3.5]; spin about [360,-1200,90] deg/s. [ShellRender.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/model/functional/ShellRender.java)

#### Bullet holes and impacts
- [CODE] TACZ bullet hole is a particle: life **400 ticks + random 0-199** (config), half-size 0.05 block, texture = a random 1/16 tile of the hit block's particle texture, tinted by tracer colour and fading to black over 30 ticks, alpha 0.9, fades in the last 2% of life, removed if the block goes. No separate cap. [BulletHoleParticle.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/particle/BulletHoleParticle.java)
- [CODE] TACZ impact: default **3** `minecraft:block` particles of the hit state (max 32; 64 extra data-driven), normal speed 0.14, random 0.015, 30 degree cone, 0.03 off the surface; lava particles if incendiary; plays the block's **step sound** at 0.6 x volume, pitch ±10%, at most 1 per sound per tick, within 64 blocks. So the block state chooses particle and sound with no per-material table. [HitSurfaceParticleSpawner.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/particle/HitSurfaceParticleSpawner.java), [HitBlockEffectHandler.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/particle/HitBlockEffectHandler.java)

#### Arcs, lasers, barrel spin, heat
- [CODE] Superb Warfare electric arc: segments = length x 8, clamped 3-32; jitter = length x 0.06, clamped 0.08-0.35 block; each segment is a wide faint blue prism (width 0.035, alpha 0.2) plus a thin bright core (0.009, alpha 1); life **4 ticks** fading; fixed seed per arc; cap 256. [LightningArcRenderer.kt](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/special/LightningArcRenderer.kt)
- [CODE] TACZ laser: first person length 25, width 0.008; third person length 2; colour #FF0000, player-editable, optional fade-out. [LaserConfig / BeamRenderer](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/model/functional/BeamRenderer.java)
- [CODE] Superb Warfare beam: three nested 8-sided tubes, radius x2.5 (alpha 0.1), x1 (0.65), x0.3 white-ish core (1.0). [LaserBeamRenderer.kt](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/client/renderer/projectile/LaserBeamRenderer.kt)
- [CODE] TACZ minigun: `spin` clip turns `barrel_rotate` 360 degrees per second (loop); each `shoot` clip turns 60 degrees in 0.167 s (one barrel of six). Heat: max 500, +2 per shot, 2.5 s overheat lock, inaccuracy x1-1.2, rpm x1-1.2; model has `barrel_illuminated` and `muzzle_illuminated` bones. [minigun_data.json](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/minigun_data.json)

#### Camera shake
- [READ] Eiserloh, GDC 2016, own slides: trauma in [0,1]; damage adds +0.2 or +0.5; trauma falls linearly; `shake = trauma^2` or `^3` (0.3/0.6/0.9 -> 3%/22%/73%); `angle = maxAngle*shake*rand(-1,1)`, `offset = maxOffset*shake*rand(-1,1)`; 3D: yaw, pitch, roll (and offsets) each `max*shake*Perlin(seed+i, time)`; **3D: rotational only** ("translational: very bad"), 2D: both; use Perlin, not random; tread carefully in VR. No values for maxAngle or decay rate are given. Also asymptotic smoothing `x += (target-x)*w`, w 0.01 slow, 0.1 fast, 0.5 very fast at 60 FPS, scale by time step. [slides](https://media.gdcvault.com/gdc2016/Presentations/Eiserloh_Squirrel_JuicingYourCameras.pdf)
- [READ] Godot recipe example constants: decay 0.8/s, power 2, max roll 0.1 rad, max offset 100x75 px. [KidsCanCode](https://kidscancode.org/godot_recipes/3.x/2d/screen_shake/index.html)
- [SNIP] Art of Screenshake: about 30 tweaks; shake slightly opposite the shot. Nuclear Throne pistol (Nijman, quoted): camera jumps 6 px from the aim point and adds 4 to shake. [Game Developer](https://gamedeveloper.com/design/vlambeer-co-founder-shares-advice-on-building-better-action-games), search summary of an infovore.org quote that the fetched page did not contain, so treat as unverified.
- [CODE] Vanilla hurt tilt: `roll = -sin(t^4 * pi) * 14 deg * damageTiltStrength`, t = hurtTime/hurtDuration, about the hit direction; death roll up to 40 - 8000/(t+200). View bob: translate (sin*bob*0.5, -|cos*bob|), roll sin*bob*3 deg, pitch |cos(.. - 0.2)*bob|*5 deg. `net/minecraft/client/renderer/GameRenderer.java:302-336`.
- [CODE] Vanilla settings: View Bobbing (`bobView`, default on), Screen Effects scale (`screenEffectScale`, squared for nausea/portal), FOV Effects (`fovEffectScale`), Damage Tilt (`damageTiltStrength`), Hide Lightning Flashes (`hideLightningFlash`). `net/minecraft/client/Options.java`.
- [CODE] TACZ: scales vanilla hurt tilt to **0.1** while holding a gun (config); skips its clip-driven camera motion when View Bobbing is off; disables the movement-speed FOV change while holding a gun. [RenderConfig / CameraSetupEvent](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/config/client/RenderConfig.java)
- [CODE] Superb Warfare explosion shake: message carries time, radius, amplitude; starts after distance/17 ticks; offset = `t*sin(0.5*pi*t)*amp*(1 - dist/radius)` on yaw, pitch, roll with a random sign; t decays by lerp 0.05 per frame-time; strength slider 0-100%. Separate sliders for explosion, shock and weapon shake. Shock status jitters ±3 deg. [ShakeClientMessage.kt, ClientEventHandler.kt:2771-2805](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/network/message/receive/ShakeClientMessage.kt)

#### Readability rules
- [READ] Valorant: enemies get a red fresnel edge, allies blue; far characters are brightened; effects meet the same bar on all quality levels; vision blockers have a hard edge that looks the same on every setting. No tracer rules in the article. [Riot](https://www.riotgames.com/en/news/valorant-shaders-and-gameplay-clarity)
- [READ] League of Legends: brightness and saturation follow gameplay importance; effects match hitboxes; projectiles show direction; keep noise low; cosmetic variants must be at least as clear as the base. [Riot](https://www.leagueoflegends.com/en-gb/news/dev/clarity-in-league/)
- [SNIP] Valorant players can switch bullet tracers off. [One Esports](https://www.oneesports.gg/valorant/tenz-turns-off-valorant-bullet-tracers/)

#### Blocky art direction
- [SNIP] A pixel-art flash pack ranges from 16x16 to 128x128 and advises one-frame sprites picked at random within a size group, then particles. [OpenGameArt](https://opengameart.org/content/gun-muzzle-flash-effects-fire-and-ion-and-melee)
- [SNIP, anecdotal] A voxel FPS devlog found heavy block-particle hit bursts unreadable and unstable. Search summary only, page not identified with certainty; weak.

### Inferences
- [INF] Replacement table for round two's "no source" rows:

| Round-two row | Now |
|---|---|
| Flash 1 frame to 50 ms | Sourced: 20 ms (TACZ particle), 50 ms (TACZ quad), 100 ms (Source) |
| 1-3 smoke puffs | Sourced but far higher: about 4-50 tiny puffs, 0.12-0.25 s |
| 1 shell per shot, < 1 s | Sourced: life 1.0-1.5 s, cap 128, no collision |
| Impacts 4-8 | Sourced: 3 by default, max 32 |
| Decal cap / fade 5-10 s | TACZ: 20-30 s life, no cap. A cap stays a Nublar choice |
| Tracer every 3rd-5th | TACZ default is every round; belt practice is every 5th |
| Tracer 1-3 blocks, 80-200 blocks/s | TACZ: 0.85 x per-tick travel, clamped by eye distance |
| Camera punch | TACZ M870: 5.5 deg peak, back to 0 by 0.65 s |
| Shake | Formulas from Eiserloh; maxAngle still a tuning value |
| Hitmarker, kill marker, flinch, hit-stop ms, low-ammo % | Still unsourced |

- [INF] Block-pixel readability: 1 texel = 0.0625 block. A tracer or arc core thinner than that is sub-texel up close, so widen with distance as TACZ does, and keep flash sprites as hard-edged 16x16 or 32x32 frames. No source states a rule.
- [INF] TACZ data speeds look like blocks per second, but I did not verify the unit.

### Gaps
- No Overwatch VFX source with rules. Riot's technology.riotgames.com copy returned 504; the riotgames.com copy was read and has no tracer section.
- No developer source for net, flare burn or Jurassic-film shock visuals.
- Rocket trail values from TACZ or Superb Warfare were not read.

## Q3. What are the cheapest implementations of arcs, nets, flares, lasers and heat glow that vanilla 26.2 already contains?

### Takeaway
Vanilla already has an untextured glow quad type (lightning), a 24-segment ribbon (leash), a line-segment string (fishing), an 8-sided textured beam (end crystal), full-bright "eyes" textures, and firework and campfire particles. No new shader is needed for any of the five.

### Cited Findings
All [CODE], `net/minecraft/client/`:
- Render types in `renderer/rendertype/RenderTypes.java`: `lightning()` (position and colour, sorted, weather target), `eyes(texture)`, `energySwirl(texture,u,v)`, `entityTranslucentEmissive(texture)`, `beaconBeam(texture, translucent)`, `leash()`, `lines()`, `linesTranslucent()`, `dragonRays()`.
- `LightningBoltRenderer`: submits coloured quads with `submitCustomGeometry`, 4 nested shells x 3 branches, colour (0.45,0.45,0.5,0.3), random offsets from `state.seed`, 16-block segments. Its geometry is sky-bolt sized; only the render type and pattern are reusable.
- `GuardianRenderer`: textured beam (`entityCutout`), scrolling V (`attackTime*0.5 % 1`), slowly rotating cross-section (radii 0.2 and 0.282), colour shifts with charge.
- `EnderDragonRenderer.submitCrystalBeams` (public static): 8-sided textured tube, 32 vertices, narrow start (x0.2) to 0.75 end, scrolling V, black-to-white vertex gradient.
- `renderer/feature/LeashFeatureRenderer`: 24-step ribbon, width 0.05, alternating shade 0.7/1.0, light interpolated end to end; two passes form a cross.
- `FishingHookRenderer`: `lines()`, 16 segments with sag, per-vertex line width.
- Particles: firework spark life 48-59 ticks with optional twinkle and a trail every other tick in its first half (`FireworkParticles`); `FireworkRocketEntity` emits one `FIREWORK` particle per client tick; flash particle 4 ticks, size `7.1*sin`; campfire smoke 80-129 ticks, signal smoke **280-329** ticks, scale 3, fades in the last 60; a campfire emits 2-3 puffs with probability 0.11 per tick; `HugeExplosionParticle` 6-9 ticks, size 2.0; `EndRodParticle` 60-71 ticks; `ELECTRIC_SPARK` and `GLOW` exist.
- Particle limits (round two): 32-block spawn cut unless the override flag is set; `alwaysShow` changes only the MINIMAL setting odds. `multiplayer/ClientLevel.java:949-977`.

### Inferences
| Effect | Cheapest route | Cost notes |
|---|---|---|
| Electric arc | `submitCustomGeometry` with `RenderTypes.lightning()`, Superb Warfare's segment and jitter numbers, re-seeded every 1-2 ticks | No texture; at most 64 quads for a 32-segment single prism |
| Taser wires, tow-like strings | `lines()` polyline as the fishing hook does | Cheapest string |
| Net in flight and on target | Grid of leash-style ribbons (or `lines()`), for example 6+6 strands of 8 segments, sag in code | About 96 quads; a textured cut-out quad grid is cheaper still if the artist supplies a net texture |
| Flare | `FIREWORK` or `FLAME` particle every tick plus `CAMPFIRE_SIGNAL_SMOKE` every few ticks, red-tinted `eyes` billboard for the core | Signal smoke lives 14-16 s, so emit sparingly (one per 4-5 ticks = about 70 alive per flare [COMP]) |
| Laser beam | One or two crossed quads with `lightning()` or `eyes`, client-side ray length | 2 quads; TACZ width 0.008 |
| Laser dot | 1 full-bright `eyes` quad on the hit face | 1 quad |
| Heat glow | A second overlay texture on the barrel bones drawn with `eyes()`, colour alpha = heat | No shader, one extra draw of the barrel boxes |
| Rocket trail | `CAMPFIRE_COSY_SMOKE` or large smoke each tick plus `FLAME` | Long-lived; cap per rocket |

- [INF] Not verified in code: that `eyes()` honours per-vertex alpha the way a heat fade needs, and that `lightning()` output composes well indoors. Test both in game.
- [INF] Vanilla dynamic light does not exist; "flare lights the area" needs a server light block or is visual only.

### Gaps
- Fabulous-graphics and shader-pack behaviour of these render types was not checked.
- No frame-time measurement for any route.

## PROPOSED for Project Nublar

Everything here is a proposal. Lengths are targets borrowed from the named analogue, not measurements of Nublar guns. Gun mechanics (feed types) are from background knowledge; check them against the models. This is a request list for the artist: no code, tests or plan rules should name a clip until it exists.

Shared by every gun.
- Clips: `draw`, `put_away`, `fire`, `inspect` (optional, last priority). Walk, run, sway, ADS, kick and landing dip are code.
- Locators: left hand, right hand, muzzle, shell port, aim view (one per sight), third-person grip, camera (optional).
- Sounds: draw, dry fire, shot own (3 variants), shot others (mono, 2), shot far (mono; may be shared by class). Impacts, cracks, casings, hit and kill clicks are shared by all guns.

| Gun | Clips (target s; "ammo in" frame) | Extra bones | Extra sounds |
|---|---|---|---|
| SG 552 | reload_tactical 2.3 (1.3); reload_empty 2.7 (1.9); selector 0.5 | magazine, bolt/charging handle | mag out, mag in, charge, suppressed own/others if a silencer exists |
| M16A2 | reload_tactical 2.3 (1.33); reload_empty 3.1 (2.17); selector 0.5 | magazine, charging handle, bolt, ejection cover | as above, plus 3-round burst sample |
| SPAS-12 | pump 0.6; load_start 0.7 (empty 2.4); load_one 0.67 (0.45); load_end 0.87; mode switch 0.9 | pump, bolt, shell, stock (static variants) | pump back, pump forward, shell insert x3 |
| UTS-15 | pump 0.6; load_start 0.6; load_one 0.65; load_end 0.6; tube switch 0.5 | pump, shell, tube selector | pump back/forward, insert, selector |
| M134 | spin loop 1.0 (turns in code instead); spin-up 0.6-1.0; spin-down 1.5-2.0; draw 1.4-2.0; box reload 4-6 (3-4) | `barrels` (exists), belt links, box, heat overlay | spin-up, spin loop, fire loop, fire stop/tail, spin-down, overheat hiss, box swap |
| DRD Paratus | reload_tactical 2.9 (1.75); reload_empty 3.2 (2.2) | magazine, bolt, charging handle, bipod legs L/R | mag out/in, bolt release, bipod |
| Marlin 1895SBL | lever 0.6; load_start 0.6; load_one 0.55-0.85 (0.2-0.4); load_end 0.55 (empty 1.3) | lever, hammer, bolt, loading gate, shell | lever down, lever up, gate insert |
| Grizzly Big Boar | bolt 1.3-1.7; reload 2.95-4.5 (2.1-2.8) | bolt handle (lift and pull), round, magazine if it has one | bolt open, bolt close, round in, heavy casing |
| DAN-Inject JM | load_dart 2.5-2.9 (2.1) | breech/bolt, dart | air "pft" (no crack), breech open/close, dart seat, dart hit, CO2 charge |
| Lindstradt air rifle | reload 2.5-3.0 (2.1) | split the single group: bolt/breech, dart or clip | distinct air shot, breech, dart seat |
| CODA net gun | reload 3.0 (1.8) | barrel/canister cap, canister | whump, net unfurl (travel), net wrap, canister seat |
| 25 mm flare gun | reload (break open, eject, insert, close) 2.5 (1.8) | barrel hinge, extractor, shell, hammer | open, eject, insert, close, pop, flare hiss loop, burn-out |
| InGen ACU taser | swap_cartridge 2.6 (1.8); ready 0.5 | `Cartridge` (exists), `Needle` x2 (exist) | launch pop, discharge crackle loop, charge whine, ready beep, cartridge click |
| Park staff rod | jab/swing 0.7; arm on/off 0.4; no reload | group the 20 boxes: handle, shaft, tip, switch | on, off, hum loop, zap, whiff |
| AT4 | draw/shoulder 1.4; arm safeties 1.0-1.5; fire 0.8; discard 0.7 | tube, `rocket` (exists), pins/levers, sight flips | pin, lever click, launch, backblast, rocket loop, explosion near/far |

| Attachment (gun) | Art and bones | Clips | Sounds and effect asset |
|---|---|---|---|
| Shield (M134) | separate static group | none | metal clank variants on a blocked shot, spark particles at the hit point |
| handGrip (M134) | static group, left-hand locator variant | none | none |
| mountedRod (M134) | pintle pivot bone (yaw and pitch in code) | mount 1.0, dismount 0.8 | mount clunk, dismount, pivot creak |
| Holo sight (several) | sight group, aim-view locator, `_illuminated` reticle | none | none |
| Long/short scope, ACOG | sight group, aim-view locator, lens/reticle texture | none | zoom click if zoom changes |
| Night-vision scope (AT4) | sight group, aim-view locator, overlay texture | none | power on/off |
| Iron sights | fold-up variant groups | none (swap) | none |
| Laser sight (all) | emitter locator | none | toggle click; beam and dot drawn in code |
| Flashlight (UTS-15) | emitter locator, lens `_illuminated` | none | toggle click |
| Silencer (M16A2, Paratus) | muzzle group with its own muzzle locator | none | suppressed own/others; no flash, keep smoke |
| Extended barrel (UTS-15) | muzzle group with own muzzle locator | none | optionally a lower-pitched shot variant |
| DAN barrels (3) | barrel groups, each with a muzzle locator | none | shot pitch per barrel length |
| Extended magazine (SPAS-12) | tube group | none (more load loops) | none |
| Vertical grip | static group, left-hand locator variant | none | none |
| Bipod (Paratus) | legs L/R with pivots | deploy 0.4, stow 0.4 | deploy and stow clacks |
| Grenade launcher (M16A2) | sliding barrel bone, grenade, own muzzle locator | open-load-close 3.0 (1.8); fire 0.6 | thoomp, open, insert, close, grenade bounce, explosion |
| Side laser rail, forHoloOrLaser | static | none | none |
| canisters (Grizzly, film dart rifle) | static group | none, or a swap clip only if gas is a mechanic | gas hiss |
| ammoholder (Marlin) | group with 4-6 visible shells (count shown in code) | none | shell pull on load |
| Stock Foldable/NonFoldable | static variants | none, unless folding is a player action (0.6) | fold clack if so |

Audio delivery rules (proposal): all positional files mono; own-shot files may be stereo only if played non-positionally; one short shot plus one tail per automatic; 3 shot variants; mix to about -24 LUFS programme with -1 dBTP peaks; per-shooter voice cap.

Minimum shippable sound set if time is short: per gun own shot, others shot, reload pair (out, in or load-one), action cycle; shared dry fire, draw, suppressed pair, far shot per class (4), casings (3), impacts from vanilla block step sounds, hit and kill click.
