# Real gun-feel numbers from shipped code and data files (round three)

Tags: **[R]** read in the file, **[C]** computed by me from read values, **[S]** search or fetch summary (not checked against raw data), **[I]** inference.

Source files were read from shallow clones on 2026-12-25. Link keys used below (all **[R]** unless marked):

| Key | Game, version | File |
|---|---|---|
| CS2 | Counter-Strike 2, GameTracking commit 980913a (2026-12-17) | [weapons.vdata](https://github.com/SteamDatabase/GameTracking-CS2/blob/980913a/game/csgo/pak01_dir/scripts/weapons.vdata) |
| SDK | Valve Source SDK 2013 (HL2 / HL2DM), 20709ee | [repo](https://github.com/ValveSoftware/source-sdk-2013/tree/20709ee/src/game) |
| HL1 | Half-Life SDK, b1b5cf5 | [repo](https://github.com/ValveSoftware/halflife/tree/b1b5cf5) |
| Q3 | Quake III Arena GPL, dbe4ddb | [repo](https://github.com/id-Software/Quake-III-Arena/tree/dbe4ddb/code) |
| DOOM | linuxdoom 1.10, a77dfb9 | [repo](https://github.com/id-Software/DOOM/tree/a77dfb9/linuxdoom-1.10) |
| ET | Wolfenstein: Enemy Territory GPL, 40342a9 | [repo](https://github.com/id-Software/Enemy-Territory/tree/40342a9/src/game) |
| XON | Xonotic, 7103990 (2026-12-23) | [bal-wep-xonotic.cfg](https://github.com/xonotic/xonotic-data.pk3dir/blob/7103990/bal-wep-xonotic.cfg), [xonotic-client.cfg](https://github.com/xonotic/xonotic-data.pk3dir/blob/7103990/xonotic-client.cfg), [balance-xonotic.cfg](https://github.com/xonotic/xonotic-data.pk3dir/blob/7103990/balance-xonotic.cfg) |
| RE | Red Eclipse 2, a1b7793 | [weapons.h](https://github.com/red-eclipse/base/blob/a1b7793/src/game/weapons.h) |
| AC | AssaultCube, 13f0d8e | [server.h guns[]](https://github.com/assaultcube/AC/blob/13f0d8e/source/src/server.h#L523-L540) |
| UNV | Unvanquished, 4581983 | [configs](https://github.com/Unvanquished/Unvanquished/tree/4581983/pkg/unvanquished_src.dpkdir/configs) |
| OS | OpenSpades, ff9b3e7 | [Weapon.cpp](https://github.com/yvt/openspades/blob/ff9b3e7/Sources/Client/Weapon.cpp), [Player.cpp](https://github.com/yvt/openspades/blob/ff9b3e7/Sources/Client/Player.cpp) |
| WF | qfusion (Warsow engine), 132628e | [gs_weapondefs.c](https://github.com/Qfusion/qfusion/blob/132628e/source/gameshared/gs_weapondefs.c) |
| TF2 | Titanfall 2 script dump v2.0.11.0 (unofficial mirror), 9bfcea4 | [scripts/weapons](https://github.com/Syampuuh/Titanfall2/tree/9bfcea4/scripts/weapons) |
| GTA | GTA V metas as redistributed by a FiveM resource, b70640d (unofficial; may not be stock) | [weapons.meta](https://github.com/CyCoSnag/snag_weapon_metas/blob/b70640d/metas/weapons/weapons.meta) |
| TACZ | Timeless and Classics Zero (Minecraft), b971bad (2026-12-06) | [default gun data](https://github.com/MCModderAnchor/TACZ/tree/b971bad/src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns) |

## What are typical real ranges for each feel parameter across these games, per weapon class?

### Takeaway
Shipped data gives real numbers for almost every parameter. Fire interval, magazine, reload, ADS/draw times and falloff cluster tightly across games; recoil and spread use engine-specific units, so only the sources in degrees (Source, HL1, TACZ, TF2 kick, Q3) compare directly.

### Cited Findings

#### A. Fire interval (s) and magazine (rounds)

| Class | CS2 cycle / mag | TF2 rate (rounds/s) / mag | TACZ rpm / mag | Others |
|---|---|---|---|---|
| Pistol | Glock 0.15 / 20; Deagle 0.225 / 7 | P2011 8 / 12 | Glock 400 / 17; Deagle 300 / 7 | HL2 pistol max 0.1 / 18; HL1 glock 0.3 (alt 0.2) / 17; AC 0.16 / 10 |
| SMG | MP9 0.07 / 30; MP5-SD 0.08 / 30 | R-97 18 / 40 | MP5 820 / 30 | HL2 SMG1 0.075 / 45; HL1 MP5 0.1 / 50; ET MP40 0.15 / 30; AC 0.08 / 30 |
| Rifle | AK 0.1 / 30; M4A4 0.09 / 30 | R-201 13.5 / 24 | AK 600, M4 800, M16A4 400 / 30 | HL2 AR2 30; UNV rifle 0.08 / 30; AC 0.12 / 20 |
| Shotgun | Nova 0.88 / 8; XM1014 0.35 / 7 | EVA-8 2.75 / 6 | M870 180, SPAS-12 200 / 5; DB 150 / 2 | HL2 0.7 / 6; HL1 0.75 (double 1.5) / 8; Q3 1.0; DOOM; GTA pump 0.8 / 8 |
| Sniper | AWP 1.455 / 5; SSG08 1.25 / 10 | Kraber 1.85 / 4 | AWP 171, M95 151 / 5 (bolt 0.9 s, 1.43 s) | Q3 rail 1.5; ET K43 0.4 / 10; GTA sniper 1.567 / 10 |
| MG / minigun | M249 0.08 / 100; Negev 0.075 / 150 | Spitfire 9 / 80 | M249 750 / 75; minigun 1200, heat-limited | ET MG42 0.066 / 150; Q3 chaingun 0.03; UNV chaingun 0.088 / 300; GTA minigun 0.02 |
| Rocket | - | rocket launcher 1 / 1 | RPG-7 150 / 1 | Q3 0.8; XON devastator 1.1; WF 0.95; HL1 RPG 1.5 / 1 |
| Grenade launcher | - | - | M320 150 / 1 | Q3 0.8; XON mortar 0.8; GTA 1.22 / 10 |

Sources: CS2, TF2, TACZ, SDK ([hl2 weapons](https://github.com/ValveSoftware/source-sdk-2013/tree/20709ee/src/game/server/hl2), [hl2mp scripts](https://github.com/ValveSoftware/source-sdk-2013/tree/20709ee/game/mod_hl2mp/scripts)), HL1 ([weapons.h](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/dlls/weapons.h)), Q3 ([bg_pmove.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/game/bg_pmove.c#L1646-L1706)), ET ([bg_misc.c ammo table](https://github.com/id-Software/Enemy-Territory/blob/40342a9/src/game/bg_misc.c#L170-L215); columns in bg_public.h `ammotable_t`), XON, WF, AC, UNV, GTA. Times in ms in Q3/ET/AC/UNV/WF were divided by 1000.

#### B. Damage, falloff, headshot

| Source | Head multiplier | Falloff |
|---|---|---|
| CS2 | 4.0 (all listed guns) | damage x RangeModifier per distance step: rifles 0.97-0.98, SMG 0.87, shotgun 0.7, pistol 0.85, AWP 0.99; max range 3000-8192 u |
| TF2 (near/far value at near/far hammer units) | 1.25 shotgun, 1.5 rifle/SMG/LMG/sniper, 2.0 P2011 | R-201 25/17 at 1500/2000; R-97 20/12 at 1000/1500; LMG 35/25 at 1800/2000; shotgun 200/10 at 100/750; P2011 30/20 at 750/1000 |
| TACZ (blocks) | pistol 1.5-1.75, SMG 1.25, rifle 1.35-1.5, shotgun 1.25-1.33, sniper 2-2.5, MG 1.5 | Glock 7/5/4 at 18/45; MP5 7/5/4.5/3.5 at 18/40/65; AK 9/7.5/6 at 30/60; M870 36/27/18 at 18/32; DB 32/24/16 at 5/9; AWP 50/45/40 at 80/160; minigun 8/7/6 at 50/95 |
| GTA (metres) | network modifier 1.7 rifle/MG, 2.0 pistol, 2.5 SMG | min/max range: pistol and SMG 40/120, rifle 47.5/120, shotgun 10/40, far multiplier 0.3 |
| OS | rifle head 100 vs torso 49 | - |

Other damage: CS2 AK 36, M4A4 33, AWP 115, M249 32, Nova 26x9, XM1014 20x6. HL2DM: pistol 8, SMG 5, AR2 11, shotgun 9 per pellet, .357 75, RPG 150, frag 150. Q3: MG 7 (team 5), shotgun 10x11, rail 100. XON: machinegun first 14 then 6, shotgun 4x12, vortex 80, rifle 80/20.

#### C. Recoil / view kick (degrees unless noted)

| Source | Value | Unit |
|---|---|---|
| HL2 pistol | pitch +0.25 to +0.5, yaw +/-0.6 per shot | punch input |
| HL2 SMG1 / AR2 (auto) | kick = 0.2 + max x (fire time / limit); SMG max 1 deg over 2 s, AR2 max 8 deg over 5 s; yaw 1/3, roll 1/8 of it; total clipped to 24/3/1 deg; applied x0.5 | [basehlcombatweapon.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/server/hl2/basehlcombatweapon.cpp#L158-L201) |
| HL2 shotgun | single pitch -1 to -2, yaw +/-2; double pitch +/-5 | punch input |
| HL2 .357 / AR2 alt / crossbow | -8 / -8 to -12 (yaw 1-2) / -2 | punch input |
| HL1 glock | punchangle pitch -2 | deg |
| TACZ per shot peak pitch / yaw, total curve time | Glock 1.0/0.5, 0.35 s; Deagle 0.95/0.3, 1.2 s; MP5 0.45/0.28, 0.65 s; AK 1.4/0.23, 0.6 s; M4 0.55/0.35, 0.65 s; M249 0.4/0.3, 0.65 s; minigun 0.6/0.3, 0.6 s; M870 5.5/1.75, 0.7 s; AWP 3.5/0.75, 0.88 s; M95 5.5/1.25, 0.88 s; RPG 2.5/0.4, 1.4 s | deg (added to player rotation in [CameraSetupEvent.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/event/CameraSetupEvent.java#L182-L250)); ADS scales it by 1/min(sqrt(zoom),1.5) |
| TF2 viewkick pitch base +/- random; yaw base +/- random | R-201 -0.25+/-0.5, 0+/-0.5; R-97 -0.2+/-0.35, -0.1+/-0.6; LMG -1+/-0.65, 0+/-0.92; shotgun -1.75+/-0.75, -0.65+/-0.38; P2011 -0.85+/-0.5, 0.1+/-0.8; sniper -0.56+/-0.02; launcher -4+/-3, 0+/-3 | treated by the game as view angles (degrees is [I]); each gun also names a `viewkick_spring` |
| CS2 RecoilMagnitude (angle variance) | Glock 18; Deagle 48.2; MP9 21 (70); MP5 16 (70); AK 30 (70); M4A4 23 (70); Nova 143 (20); XM 80 (20); AWP 78/25 scoped (20); M249 25 (50); Negev 20 (0) | **not degrees**; internal units for magnitude; variance is the cone of the kick direction |
| AC `recoil` column | pistol 10, carbine 60, shotgun 35, SMG 15, AR 30, sniper 50 | unitless |
| OS (x, y) | rifle 0.0001, 0.05; SMG 0.00005, 0.0125; shotgun 0.0002, 0.1 | change added to unit view vector; y 0.05 is about 2.9 deg [C]; x is multiplied by a +/-255 triangle wave; doubled moving or airborne, halved crouching |
| RE, XON machinegun | no view recoil values found in the files read | |

Recovery:
- **Source spring [R]** ([gamemovement.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/shared/gamemovement.cpp#L1204-L1240), [ViewPunch](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/shared/baseplayer_shared.cpp#L1405-L1416)): ViewPunch adds input x 20 to angular velocity; damping 9, spring 65 per second. **[C]** at a 0.015 s tick a 1 deg input peaks at 1.31 deg after 0.135 s and stays below 10% of peak after 0.65 s.
- **HL1 [R]** ([view.cpp](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/cl_dll/view.cpp#L1682-L1690)): punch length shrinks by (10 + 0.5 x length) deg/s. **[C]** a 2 deg kick is gone in about 0.19 s.
- **CS2 [R]**: RecoveryTimeStand/Crouch (s): Glock 0.2/0.2; Deagle 0.81; MP9 0.26/0.18; MP5 0.44/0.31; AK 0.37/0.31 (after sustained fire 0.51/0.42, transition shots 2-5); M4A4 0.34/0.24; Nova 0.46/0.33; AWP 0.35/0.25; M249 0.83/0.59; Negev 0.3/0.25.

#### D. Damage view punch (aim punch) and flinch
- Q3 [R]: kick = damage x (40/health, 1 if health < 40), clamped 5-10 deg; 0.1 s to peak, 0.4 s return ([cg_playerstate.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_playerstate.c#L89-L160), [cg_view.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_view.c#L341-L355), [cg_local.h](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_local.h#L43-L47)). Landing: 0.15 s down, 0.3 s back.
- HL1 [R]: one code path sets punch pitch -2 deg ([player.cpp L636](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/dlls/player.cpp#L636)); I did not check which damage event it is.
- XON [R]: `v_kicktime 0`, damage view kick is off by default.
- CS2 [R]: `FlinchVelocityModifierLarge/Small` (AK 0.4/0.55) slows the victim's movement; it is not a view angle.
- TACZ [R]: `hurt_bob_tweak_multiplier` 0.05 (5% of vanilla hurt bob) on AK and minigun.

#### E. Spread, bloom, movement multipliers
- **CS2 [R]** raw cone values; angle = atan(value), treating value as tangent offset **[I]**. Columns: spread / stand / crouch / move / jump / per-shot fire (deg after conversion **[C]**).

| Gun | spread | stand | crouch | move | jump | per shot |
|---|---|---|---|---|---|---|
| Glock | 0.11 | 0.32 | 0.24 | 0.57 | 5.0 | 3.2 |
| Deagle | 0.11 | 0.24 | - | 2.75 | - | 4.1 |
| MP9 | 0.03 | 0.52 | 0.46 | 1.66 | 2.86 | 0.21 |
| AK | 0.03 | 0.37 | 0.28 | 9.9 | 8.0 | 0.45 |
| M4A4 | 0.03 | 0.28 | 0.23 | 7.9 | 5.6 | 0.40 |
| Nova (spread = pellet cone) | 2.29 | 0.40 | 0.30 | 2.1 | 7.2 | 0.56 |
| AWP unscoped/scoped stand | 0.01 | 4.6 / 0.11 | 3.5 / 0.09 | 10.0 | 7.6 | 3.1 |
| M249 | 0.11 | 0.44 | 0.31 | 8.9 | 15.6 | 0.20 |
| Negev | 0.11 | 0.58 | 0.44 | 9.0 | 16.3 | 1.72 first, 0.19 sustained |

- **SDK cones [R]** (the named "N degrees" cone is the full angle, so half-angle N/2): HL2 pistol 1 to 6 deg lerped by accuracy penalty (each shot adds 0.2 s, max 1.5 s); SMG1 5; shotgun 10; NPC pistol 5. HL1: MP5 6 (single-player) or 3 (multiplayer); .357 1; shotgun 10x5 deg DM, double 20x5.
- **Q3 [R/C]**: machinegun +/-1.40 deg per axis (200/8192), chaingun +/-4.19 (600), shotgun +/-4.88 (700), 11 pellets ([g_weapon.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/game/g_weapon.c#L150-L180), [bg_public.h](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/game/bg_public.h#L38-L39)). No movement or bloom term.
- **DOOM [R/C]**: pistol/chaingun bullets +/-5.6 deg horizontal after the first shot (first shot accurate via `!player->refire`); super shotgun 20 pellets +/-11.2 deg plus vertical scatter; shotgun 7 pellets ([p_pspr.c](https://github.com/id-Software/DOOM/blob/a77dfb9/linuxdoom-1.10/p_pspr.c#L595-L730)).
- **ET [R/C]**: base spread units at 8192: MP40/Thompson 400 (2.8 deg), Colt/Luger 600 (4.2), Sten 200, FG42 500, rifles 250, scoped Garand/K43 700, mobile MG42 2500 (17 deg) before the bloom scale ([g_weapon.c](https://github.com/id-Software/Enemy-Territory/blob/40342a9/src/game/g_weapon.c#L3005-L3060)). Bloom is a 0-255 meter: raised by view turn rate and movement above 30 deg(units)/s over a 120 range at 800/s, decays 200/s, per-shot add x3, starts at 255 on weapon switch ([bg_pmove.c](https://github.com/id-Software/Enemy-Territory/blob/40342a9/src/game/bg_pmove.c#L3089-L3210)).
- **XON machinegun [R]**: min 0.005, add 0.0075 per shot, max 0.05, decay 0.0768 per s, crouch x0.5; first shot damage 14 vs sustained 6; spread values are tangent offsets **[I]** (0.05 is about 2.9 deg). Shotgun 0.12 (about 6.8 deg).
- **TF2 [R]** (units as in file; degrees **[I]**): hip stand/air/crouch: R-201 2/2/2, R-97 0/1.5/0, LMG 1.5/5/1.5, shotgun 8/8/8, sniper 10/12/8, P2011 2.5/6.5/2; ADS 0 for rifles and snipers (shotgun 8). Per-shot kick R-201 0.5 (max 8, decay 5/s after 0.05 s); R-97 0.5 (max 2, 30/s after 0.3 s); LMG 1.5 (max 7, 15/s after 0.2 s); P2011 0.4 (max 3.5, 12/s after 0.17 s).
- **Apex R-301 [S]** ([wiki](https://apexlegends.wiki.gg/wiki/R-301_Carbine)): hip stand 6.5, walk 8.5, sprint 9.5, crouch 5, air 9.5; ADS 0, ADS air 6.
- **TACZ [R]** `inaccuracy` stand/move/sneak/lie/aim (engine units, degree equivalence not checked): Glock 2/2.5/1.5/0.75/0.2; AK 4.5/5/2.5/1.5/0.15; M4 5/5.5/2.75/1.5/0.1; SPAS 2.85/2.9/2.75/2.6/2.6; AWP 5/5.5/3/2.5/0.05; M249 5.25/5.5/3/2/0.175; minigun 2.25/3/2.25/2.25/0.8. Heat raises inaccuracy by x1.0 to x1.2.
- **GTA [R]** AccuracySpread: pistol 1.5, shotgun 2.5 (8 pellets, BatchSpread 0.04), carbine 3, SMG/AR 3.5, minigun 4.5, sniper 5, MG 5.5; aimed x0.5, run-and-gun x2.
- **RE [R]**: rays 30 shotgun, 2 minigun.

Movement multipliers against standing (computed **[C]**): crouch x0.75 CS2 rifles, x0.56 to 0.55 TACZ AK/M4, x0.5 XON/OS; moving x1.1 TACZ, x1.8 to x27 CS2 (rifles worst); air x2 OS, x22 CS2 AK.

#### F. Sway and weapon bob
- HL1 [R]: cl_bobcycle 0.8 s, cl_bob 0.01, cl_bobup 0.5; view bob = horizontal speed x cl_bob through a two-part sine ([view.cpp](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/cl_dll/view.cpp#L164-L210)).
- HL2 [R]: bobcycle 0.8 s, bob 0.002, bobup 0.5 (constants HL2_BOB_CYCLE_MAX 0.45 s, HL2_BOB 0.002) ([basehlcombatweapon_shared.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/shared/hl2/basehlcombatweapon_shared.cpp#L234-L242)).
- Q3 [R]: gun angles get roll speed x 0.005, yaw x 0.01, pitch x 0.005 times the bob sine; idle drift (speed + 40) x 0.01 times a sine; view cg_bobup 0.005, bobpitch 0.002, runpitch 0.002 ([cg_weapons.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_weapons.c#L920-L960), [cg_main.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_main.c#L242-L246)).
- XON [R]: view bob off by default (cl_bob 0); gun bob side 0.2, up 0.1, speed 10.
- DOOM [R]: MAXBOB 16 pixels ([p_user.c](https://github.com/id-Software/DOOM/blob/a77dfb9/linuxdoom-1.10/p_user.c#L48-L140)).

#### G. Camera / screen shake
- SDK explosions [R]: `UTIL_ScreenShake(amplitude 25, frequency 150, duration 1.0 s, radius 750 u)` for AR2 grenade, molotov, chopper and APC blasts ([grenade_ar2.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/server/hl2/grenade_ar2.cpp#L237)); vehicle cannon 50/150/1.0/750; mounted gun 10/60/1.0/550.
- SDK envelope [R] ([view_effects.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/client/view_effects.cpp#L215-L330)): random offset +/-amplitude, roll +/-0.25 x amplitude, multiplied by (remaining fraction)^2 x sin(time x frequency/fraction), and amplitude also drains over time. **[C]** amplitude 25 allows up to 6.25 deg of roll at the first instant.
- HL1 [R]: Gargantua stomp 12/100/2 s/1000; mortar 25/150/1/750; egon impact 5/150/0.75/250.
- GTA [R] RecoilShakeAmplitude: SMG/rifle 0.333, sniper 0.28, grenade launcher 0.5, minigun 0.666, pistol/MG/RPG 1.0, pump shotgun 2.0 (unitless multiplier).
- No CS2 or Q3 fire-shake value found.

#### H. ADS, zoom FOV, draw and holster (s)

| Source | ADS in (s) | Zoom FOV (deg) | Draw / holster (s) |
|---|---|---|---|
| TACZ | pistol 0.16-0.2; SMG 0.18; rifle 0.2-0.22; shotgun 0.18-0.21; AWP 0.33; M95 0.37; MG 0.3; minigun 0.25; RPG 0.2; sprint-out 0.05-0.44 | set by scope attachments (not read) | 0.25-0.35 / 0.35-0.57 pistols, rifles; M249 1.0/0.67; M95 1.03/0.87; minigun 1.4/0.85 |
| TF2 in/out | P2011 0.2/0.15; R-97 0.2/0.15; R-201 0.25/0.2; shotgun 0.25/0.2; LMG 0.3/0.3; launcher 0.35/0.35; sniper 0.4/0.3 | R-97 45, P2011 70, R-201 35, LMG 30, shotgun 50, sniper 26.26, launcher 45 | deploy/holster: pistol 0.4/0.3; rifle 0.7/0.5; shotgun/sniper/launcher 0.8/0.5; LMG 0.9/0.6; raise 0.2-0.3, lower 0.2-0.25; ADS move speed 0.75 pistol/SMG, 0.5 rifle, 0.35 LMG |
| Apex R-301 [S] | 0.27 (out 0.23) | - | 0.6 / 0.55 (first 1.1); ADS move 0.5 |
| CS2 | ZoomTime 0.05 | AWP 40 and 10, SSG 40 and 15, base 90 (**[C]** 2.75x/11.4x, 2.75x/7.6x) | DeployDuration 1.0 (MP9 1.2, M4 1.13, AWP 1.27, LMG 1.1) |
| SDK | crossbow 0.1 in, 0.2 out | HL2 crossbow 20 | - |
| HL1 | instant | .357 40, crossbow 20 | - |
| Q3 | 0.15 | zoom 22.5 vs base 90 | - |
| UNV | - | mass driver 20 | - |
| XON | zoomspeed 8 | zoomfactor 5x | switch raise/drop 0.1-0.2 |
| GTA | - | rifle scope 20, pistol 30 (FirstPersonScopeFov) | - |
| WF / RE / ET | - | - | RE switch 0.1-0.65 |

#### I. Projectile speed, gravity, splash, self-damage, knockback
- Q3 [R] (units/s): plasma 2000 (20 dmg, 15 splash, radius 20); rocket 900 (100/100/120); grenade 700 (100/100/150, fuse 2.5 s); BFG 2000 (100/100/120). Splash = damage x (1 - dist/radius); knockback = damage (cap 200) x g_knockback 1000 / mass 200 = up to 1000 u/s; self damage x0.5 applied after knockback ([g_missile.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/game/g_missile.c#L562-L675), [g_combat.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/game/g_combat.c#L895-L995)).
- XON [R]: devastator 80 (edge 40), radius 110, force 400, speed 1300; mortar 55 (edge 25), radius 120, speed 1900 + 225 up; self-damage 0.65.
- WF [R]: rocket 80 dmg, self ratio 1.0, knockback 60, splash radius 125, min splash 15, speed 1150.
- HL2 [R]: rocket speed 1500, explosion radius 200, damage 150 (hl2mp script); crossbow bolt 2500 (water 1500); frag fuse 3.0 s. HL1 [R]: explosion radius = damage x 2.5 ([combat.cpp](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/dlls/combat.cpp#L1038-L1121)); RPG launches at 250 u/s and accelerates toward 2000.
- DOOM [R]: rocket 20 units/tic (**[C]** 700 units/s at 35 tics), plasma 25/tic, blast radius 128.
- UNV [R]: grenade speed 400, splash 310, radius 192; lucifer cannon speed 700 radius 150.
- TF2 [R]: launcher explosion 100, radius 180, inner 96.
- TACZ [R] (m/s in file; a comment says in-game is doubled): pistol 150-170, SMG 180, AK 250, M4 270, shotgun 130-150, AWP 575, M95 400, minigun 340, RPG 80 (gravity 0.015), M320 40mm 60; bullet gravity 0.15; RPG 120 dmg radius 3 (breaks blocks); M320 50 dmg radius 6.
- Apex [S]: R-301 29000 u/s. GTA [R]: bullet Speed 2000, sniper 5000.

#### J. Shotgun pellets and patterns
Pellets: CS2 Nova 9, XM1014 6; HL2 7; HL1 4 single / 8 double (multiplayer), 6 / 12 (single-player); Q3 11; XON 12; WF 20 (strong), 25 (weak); GTA 8; OS 8; TACZ M870 9, SPAS 8, DB 16; DOOM 7 and 20; RE 30. All read files use random spread from a shared seed or RNG (Q3 sends a seed so the client draws the same pattern; CS2 has `m_nSpreadSeed`); WF's spread has separate horizontal 160 and vertical 90 values. No fixed hand-authored pellet pattern found. Links: files in the key table.

#### K. Minigun spin-up and heat
- GTA [R]: SpinUpTime 0.5 s, SpinTime 0.5 s, 0.02 s between shots.
- Q3 [R]: barrel visual SPIN_SPEED 0.9 deg/ms, COAST_TIME 1.0 s ([cg_weapons.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_weapons.c#L1154-L1180)).
- TACZ minigun [R]: no spin-up field; heat max 500, +2 per shot, cooling delay 5 ms, overheat lock 2.5 s, inaccuracy and rpm x1.0 to x1.2; movement -50% aiming.
- ET MG42 [R]: maxHeat 1500, cool rate 300/s, 0.066 s per shot.

#### L. Hit feedback timings
- TACZ [R]: hit, kill and headshot markers live 300 ms with linear fade; the kill marker also expands ([RenderCrosshairEvent.java](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/event/RenderCrosshairEvent.java#L38-L175)).
- XON [R]: hit sound not repeated within 0.05 s (`cl_hitsound_antispam_time`).

#### M. Muzzle flash, tracers, shells, decals
- Flash: Q3 0.02 s (dynamic light radius 300-331) [cg_local.h](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_local.h#L55); SDK particle flash die time 0.1 s, or 1/24 s for one-frame, roll random, scale +/-0.25, smoke 0.5-1.0 s ([fx.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/client/fx.cpp#L188-L352)); AC flash time = max(attack delay,120 ms)/4, so at least 0.03 s.
- Tracer frequency (1 in N): CS2 rifles and MP9 3; M249, Negev, AWP, SSG, Deagle 1; MP5-SD (silenced) 0; SDK default `m_iTracerFreq` 4, HL2 AR2 and pistol 2; HL1 MP5 2; Q3 `cg_tracerchance` 0.4; TACZ `tracer_count_interval` 0 = every shot.
- Tracer speed/size: SDK default 5000 u/s ([fx_tracer.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/client/fx_tracer.cpp#L19)); special HL2 tracers 8000-10000 u/s, width 2-5 ([fx_hl2_tracers.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/client/hl2/fx_hl2_tracers.cpp#L90-L185)); Q3 length 100, width 1.
- Shell casings life: Q3 2.5-3.125 s bullets, 7.5-10 s shotgun; HL1 2.5 s ([ev_common.cpp](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/cl_dll/ev_common.cpp#L142)).
- Decals: Q3 10 s life, 256 polys max ([cg_marks.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/cgame/cg_marks.c#L230)); SDK `r_decals` 2048 count cap ([EffectsClient.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/client/EffectsClient.cpp#L77)); XON cl_decals_time 1 s + fade 5 s.

#### N. Sound attenuation
- SDK uses decibel "sound levels" per sound (SNDLVL 20-70 dB shown for ambient classes) rather than distances ([soundflags.h](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/public/soundflags.h#L55-L72)). No gunfire distance in metres was extracted from any source.
- TACZ [R]: per-gun `fire_multiplier` and `silence_multiplier` 1.0; the base distance is in config, not read.

#### O. Halo CE (secondary wiki, not raw tags)
- Assault rifle [S] ([Halopedia](https://www.halopedia.org/CE:Assault_Rifle)): 15 rounds/s, error 2-6.5 deg, 60 rounds, autoaim 6 deg to 25 wu, magnetism 12 deg to 25 wu, projectile 324 wu/s.
- Pistol [S] ([Halopedia](https://www.halopedia.org/CE:Pistol)): 3.5 rounds/s (runs at 3.33 from tick rounding), error 0.2-0.4 deg SP / 0.2-2 deg MP, 12 rounds, zoom 2x, autoaim 3 deg to 30 wu, magnetism 6 deg to 30 wu, 300 wu/s.

### Inferences
- **[I]** Consensus bands across games: ADS 0.16-0.2 s pistol/SMG, 0.2-0.27 rifle, 0.3-0.4 LMG/sniper; draw 0.25-1.0 s (TACZ/TF2 fast, CS2 about 1 s including the lockout); tactical reload 1.0-2.5 s for pistols/rifles, 4.7-6 s for LMG; falloff starts 15-35 blocks for rifles and SMGs.
- **[I]** Unit scale: Source/Quake players are about 56-72 units tall against Minecraft's 1.8 blocks, so roughly 30-40 units per block for distances and speeds. This is my conversion, not a source value.

### Gaps
- **Lyra / ShooterGame**: values live in binary Unreal assets; search found no public text listing of them ([only a plugin guide](https://alemdarlabs.gitbook.io/adaptiverecoilandspread/advanced)). Nothing used.
- **Insurgency / Day of Infamy**: the repository name tried would not clone; no scripts read.
- **UT99/2004/UT4, Sauerbraten**: not read (no public value source reached; Sauerbraten clone failed). **Doom 3**: GPL code has no weapon .def values. **OpenArena** and **Luanti gun mods**: not read.
- **Halo 2/3 and raw Halo CE tags**: c20's page lists fields but no values, and the per-weapon page tried returned 404.
- **CS2 recoil pattern in degrees**: needs the engine's pattern generator, which is not in the data file. CS2 has no ADS time or reload-end time in weapons.vdata.
- **TACZ animation lengths** (bolt, draw clips) were not measured from the animation JSON files.
- **Sound attenuation distances and hit-stop timings**: not found.
- **Damage aim punch** for CS2 and HL2: no value found (the SDK's player.cpp damage path showed no active ViewPunch in the lines searched).

## Which round-one and round-two PROPOSED values can now be replaced by sourced ranges, and with what?

### Takeaway
Most rows that round two marked "Unsourced" now have shipped-game numbers. Flinch duration has one source (Q3), and LOD, voice cap, hit-stop, impact particle counts, far-sound distance and FOV kick stay unsourced.

### Cited Findings
| First-round value | New verdict | Sourced replacement (files as in the key table) |
|---|---|---|
| Flash 1 frame to 50 ms (heavy 80) | Supported | Q3 0.02 s; AC at least 0.03 s; SDK 0.042-0.1 s |
| Camera punch 0.3-0.8 deg, 60-80% back in 100-200 ms; heavy 2-4 | Now sourced, adjust | TACZ 0.4-1.4 deg auto and pistol, 3.5-5.5 shotgun/sniper, curve 0.35-0.9 s; TF2 0.2-1 deg auto, 1.75 shotgun, 4 launcher; HL2 spring peaks at 0.135 s and settles by 0.65 s |
| Kick peak 30-40 ms, settle 100-150 ms (model) | Partly | These are view numbers, not viewmodel ones: TACZ AK peaks at 0.1 s and settles at 0.6 s |
| Shake none for rifles; 80-150 ms explosions | Contradicted on duration | SDK explosions 1.0 s (fraction^2 decay, so most motion is early); GTA gives rifles a small shake (0.333 of pistol) |
| Tracer every 3rd-5th | Sourced | CS2 3 for rifles/SMG, 1 for LMG/sniper; SDK 4 |
| Visual speed 80-200 blocks/s | Source values are faster or equal | SDK 5000 u/s, about 125-170 blocks/s at 30-40 u/block [I] |
| 1 shell per shot, life < 1 s | Contradicted on life | Q3 2.5-3.1 s (shotgun 7.5-10 s); HL1 2.5 s |
| Decal cap 64-128, fade 5-10 s | Fade supported | Q3 10 s / 256; XON 1 s + 5 s fade; SDK cap 2048 |
| Hitmarker 80-120 ms; kill 250-350 ms | Hit value contradicted | TACZ 300 ms for hit, headshot and kill, linear fade |
| Flinch 100-200 ms | Partly sourced | Q3 view flinch 0.1 s in + 0.4 s out, 5-10 deg |
| FOV kick 0-4% | Still unsourced | - |
| 1-3 smoke puffs | Partly | SDK smoke lives 0.5-1.0 s; count not extracted |
| Impacts 4-8 particles, hit-stop, far-sound 32-48 blocks, voice cap, LOD | Still unsourced | - |
| Pitch +/-5% | Still unsourced | sound scripts not read |

### Inferences
- **[I]** Any round-one reload, ADS or draw guess can be checked against table H and the reload table below.

### Gaps
- I compared against round two's verdict table only, not every PROPOSED value in the other round-two notes.

## How do tick-based games handle fire rates that do not divide evenly into ticks?

### Takeaway
They do not round each interval up to a tick. They carry the remainder (Source, Quake, HL1), time shots in milliseconds apart from the tick (TACZ), or choose intervals that are tick multiples (Xonotic); Halo CE rounds and loses rate.

### Cited Findings
- Source [R]: `while (m_flNextPrimaryAttack <= curtime) { ... m_flNextPrimaryAttack += fireRate; }` adds the interval to the previous due time and can fire more than one shot in a tick ([basecombatweapon_shared.cpp L2320-2327](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/shared/basecombatweapon_shared.cpp#L2320-L2327)).
- Quake III [R]: `weaponTime -= pml.msec` goes negative and the next shot does `weaponTime += addTime`, so the overshoot is kept while the trigger is held; releasing sets it to 0 ([bg_pmove.c L1576-1615, L1705](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/game/bg_pmove.c#L1576-L1615)). `sv_fps` defaults to 20 ([sv_init.c](https://github.com/id-Software/Quake-III-Arena/blob/dbe4ddb/code/server/sv_init.c#L596)); weapon timing runs in the client command's milliseconds.
- HL1 [R]: `GetNextAttackDelay` records the last fire time and intended delay to correct drift ([weapons.cpp L1213](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/dlls/weapons.cpp#L1213)).
- TACZ [R]: cooldown = shoot interval - (now ms - last shot ms) on the client, and the server rechecks by timestamp ([LocalPlayerShoot.java L366](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/client/gameplay/LocalPlayerShoot.java#L366), [LivingEntityShoot.java L249-259](https://github.com/MCModderAnchor/TACZ/blob/b971bad/src/main/java/com/tacz/guns/entity/shooter/LivingEntityShoot.java#L249-L259)). Its data comment caps rpm at 1200.
- Xonotic [R]: sustained refire 0.0625 s with the comment "multiple of server frametime so it sounds consistent"; burst 0.046875 = 3/64 ([bal-wep-xonotic.cfg](https://github.com/xonotic/xonotic-data.pk3dir/blob/7103990/bal-wep-xonotic.cfg#L120)).
- Halo CE [S]: 3.5 rounds/s runs as about 3.33 ([Halopedia](https://www.halopedia.org/CE:Pistol)); c20 lists the achievable rates at 30 ticks as 30, 15, 10, 7.5, 6 and so on [S] ([c20](https://c20.reclaimers.net/h1/tags/object/item/weapon/)).

### Inferences
- **[I]** At 20 Minecraft ticks, an accumulator (next due += interval, fire all due shots) or client millisecond timestamps with a server check keeps any rpm exact on average; 1200 rpm is one shot per tick.

### Gaps
- I did not test TACZ's behaviour under lag.

## What reload stage timings (magazine out, in, chamber; shell-by-shell start/loop/end) appear in data?

### Takeaway
Data files mostly store two times, "ammo is credited" and "gun is usable again", split into tactical and empty. Shell-by-shell guns store start, loop and end.

### Cited Findings
| TACZ gun | tactical: ammo in / usable | empty: ammo in / usable |
|---|---|---|
| Glock | 1.05 / 1.5 | 1.63 / 1.88 |
| Deagle | 1.2 / 1.64 | 1.67 / 2.0 |
| MP5 | 1.33 / 1.87 | 2.7 / 3.03 |
| AK | 1.55 / 2.0 | 2.25 / 2.6 |
| M4A1 | 1.4 / 1.87 | 1.87 / 2.2 |
| M16A4 | 1.33 / 1.85 | 2.17 / 2.65 |
| AWP | 2.05 / 2.25 | 2.85 / 3.25 |
| M95 | 2.8 / 4.07 | 4.93 / 5.23 |
| M249 | 4.7 / 5.9 | 6.4 / 7.57 |
| RPG-7 | 2.63 / 3.2 | 2.63 / 3.2 |

- Extended magazines add time (AK empty 2.6 to 2.85; M4 tactical 1.87 to 2.29) [R] (TACZ).
- Shell-by-shell (TACZ script_param) [R]: SPAS-12 intro 0.6, loop 0.65 (shell credited at 0.45), ending 0.6, empty intro 2.43 (credit 1.63), pump 0.53 (feed 0.3). M870 intro 0.37, loop 0.67 (credit 0.25), ending 0.17, empty intro 2.13, pump 0.55.
- HL1 shotgun [R]: start 0.6 s (cannot fire for 1.0), each shell 0.5 s ([shotgun.cpp L275-307](https://github.com/ValveSoftware/halflife/blob/b1b5cf5/dlls/shotgun.cpp#L275-L307)). HL1 full reload: glock 1.5, MP5 1.5, .357 2.0, RPG 2.0, crossbow 4.5.
- HL2 shotgun [R]: StartReload, Reload, FinishReload stages, each as long as its animation (`SequenceDuration`), so no number in code ([weapon_shotgun.cpp](https://github.com/ValveSoftware/source-sdk-2013/blob/20709ee/src/game/shared/hl2mp/weapon_shotgun.cpp#L125-L230)).
- TF2 [R] reload / "late" (partial, ammo already in) / empty: P2011 1.25/1.0/1.25; R-97 1.8/0.76/2.35; R-201 2.2/1.65/2.92; LMG 2.8/1.8/3.33; shotgun 2.75/1.45/3.0; sniper 2.5/1.52/3.61; launcher 3.0/x0.7/3.0.
- Apex R-301 [S]: tactical 2.4, full 3.2, falling to 2.16/2.88 with stocks.
- CS2 [R] `DisallowAttackAfterReloadStartDuration`: Glock 2.27, MP9 2.13, AK 2.47, M4A4 3.07, MP5 2.97, AWP 3.67, LMG 5.7; Nova 0.47 and XM1014 0.6 (first-shell lockout).
- Other whole reload times [R]: AC 1.4-2.4 s; ET pistols/SMG 1.5-2.4, MG42 3.0, K43 2.5; UNV 2.0; XON 2.0; OS rifle/SMG 2.5, shotgun 0.5 per shell; RE delayreload 1.0-2.5.

### Inferences
- **[I]** "Magazine out" and "chamber" moments are animation or sound keyframes, not gameplay data. Across TACZ the usable time is 0.25-1.3 s after the credit time.
- **[I]** TF2's `reload_time_late1` is the point after which an interrupted reload keeps the ammo; I did not verify the engine code.

### Gaps
- No file read gives a separate magazine-out timestamp. TACZ sound keyframes in the animation files could supply it and were not parsed.

### Proposals for Project Nublar (marked final section; my suggestions, not findings)
- Use degrees sources for recoil: start autos at 0.4-1.4 deg per shot with a 0.6 s return curve, shotguns and heavy rifles at 3.5-5.5 deg, launcher about 4 deg, ADS scaled by 1/min(sqrt(zoom),1.5).
- Store reload as two numbers (credit, usable) for tactical and empty, plus intro/loop/end for tube guns.
- Carry the fire-interval remainder; never round intervals to 50 ms.
- Hitmarker 0.3 s fade, tracer 1 in 3 for rifles and 1 in 1 for LMG and heavy rifle, casing life 2.5 s, decal life 10 s.
- Minigun: 0.5 s spin-up and about 1.0 s coast, with heat lockout 2.5 s if heat is used.
