# HUD and hit feedback: gap fill (F4.7, round three)

Date: 2026-12-25. This file fills the "nothing usable was found" items of `Gun attachments and rerun for F4.7/hud_and_hit_feedback.md` and does not repeat its sourced facts.

Tags: **[read]** = the cited page or code section was read directly (web pages were condensed by the fetch tool; code files were read in part). **[summary]** = search-result summary only, often a guide or forum; verify before relying on a number. **[computed]** = calculated here from a read source. **[inference]** = my reasoning or model knowledge not checked today. No screenshots or footage were viewed. Proposals are only in the last section.

Code sources read (shallow clones, 2026-12-25):
- TACZ, branch `1.20.1`, commit b971bad (2026-12-06): https://github.com/MCModderAnchor/TACZ . Short name "TACZ:<path under src/main/java/com/tacz/guns/>".
- Superb Warfare, branch `superbwarfare`, commit 1d830be (2026-12-25, Kotlin): https://github.com/Mercurows/SuperbWarfare . Short name "SBW:<path under src/main/kotlin/com/atsuishio/superbwarfare/>".
- MrCrayfish Gun Mod default branch: https://github.com/MrCrayfish/MrCrayfishGunMod
- Vanilla 26.2 decompiled: `/root/.cache/minecraft-modding-mcp/decompiled/cbba758487b3c940f2e36606893f2611be067f814ddf0266b5e6748ffd08c221/` ("V:").
- graphify: `graphify-out/graph.json` does not exist in this checkout, so vanilla files were read directly.

## Q1. What is the best documented design for each HUD element, and what are its measurements?

### Takeaway
The best measured sources are code, not commercial games: vanilla 26.2 (layout), TACZ (on-gun text, thermal/night vision, heat bar, refit, hit data) and Superb Warfare (hit/kill markers, heat bar, kill feed). No numeric Gears active-reload zone or window data was found anywhere reached.

### Cited Findings

#### 1. Scope UI
- PUBG: holding breath (Shift) reduces sway on large scopes; a lungs icon turns red when breath runs out; zeroing is changed with Page Up/Down; 8x holdover lines are read by guides as about 100 m of drop each. Which scopes zero differs between guides. [summary] [PUBG support](https://support.pubg.com/hc/en-us/articles/115004170793-How-do-I-hold-my-breath-when-I-aim), [zeroing guide](https://gamertagmythras.com/blog/pubg-battlegrounds/pubg-scope-zeroing-guide)
- Sniper Elite 5: "Empty Lung" steadies the shot and often shows the predicted impact point; heart rate climbs while used; about 180 bpm is the red zone that locks it out until it recovers. [summary] [Attack of the Fanboy](https://attackofthefanboy.com/guides/sniper-elite-5-what-is-empty-lung/)
- theHunter: Call of the Wild: zeroing icon bottom right of the HUD with the distance under it; holding breath too long raises pulse and adds wobble. [summary, player posts] [Steam](https://steamcommunity.com/app/518790/discussions/0/4033599096401631119)
- Scope glint (CoD): in MWII/Warzone 2 any optic except reflex sights glints, size varying by optic; MW2019 glinted at 4x and above; Black Ops Cold War was inconsistent. Guides from different seasons. [summary] [GINX](https://www.ginx.tv/en/scope-glint-in-warzone-how-does-it-work), [Charlie Intel](https://charlieintel.com/jgod-reveals-broken-black-ops-cold-war-scopes-have-no-glint-in-warzone/75259)
- 2D overlay cost, vanilla spyglass: a square of side min(W,H) x 1.125 (the scale eases from 0.5 to 1.125), centred, everything outside filled solid black. [read] V:`net/minecraft/client/gui/Hud.java` `extractCameraOverlays` / `extractSpyglassOverlay` (lines 269-280, 1032-1046)
- Measured with the vanilla 256x256 `spyglass_scope.png` at full scale: solid black covers 47% of a 16:9 screen (50% see-through), 42% at 16:10, 61% at 21:9 (38% see-through). The rest is partial alpha. [computed] V:`assets/minecraft/textures/misc/spyglass_scope.png`
- TACZ scope lens (per-attachment JSON, with defaults and clamps): distortion 0.05 (0-0.2), aberration 0.007 (0-0.03), edge width 0.35, vignette strength 1.0 and width 0.35, tint #70AEE8 at 0.2, vision gain 3.0 (1-12), noise 0.025 (0-0.2). Modes: NORMAL, NIGHT_VISION_GREEN, NIGHT_VISION_WHITE, THERMAL_WHITE_HOT, THERMAL_BLACK_HOT, THERMAL_IRONBOW. [read] TACZ:`client/resource/pojo/display/attachment/ScopeLensConfig.java`, `client/renderer/scope/ScopeVisionMode.java`
- TACZ night-vision shader: signal = 1 - exp(-luma^0.65 x gain) plus grain that changes 30 times a second; green phosphor RGB (0.18, 1.0, 0.28) = about #2EFF47; white phosphor (0.82, 0.94, 1.0) = about #D1F0FF. [read; hex computed] TACZ `src/main/resources/.../scope_lens.fsh` (lines 35-103)
- TACZ thermal: an entity mask drawn into its own target; heat = background 0.06-0.30 from scene luma, masked entities 0.78-0.98; white-hot, inverted black-hot, or ironbow (near-black blue, purple 0.30/0.025/0.48, red 0.90/0.10/0.035, yellow 1.0/0.82/0.12, white). Thermal has its own client off switch because of the capture cost. [read] same shader (lines 41-50, 104-110), TACZ:`client/renderer/scope/ScopeThermalRenderer.java`, `config/client/RenderConfig.java`
- TACZ scopes are not a second world render: config says the lens "uses the existing scope window and keeps the normal aiming magnification". [read] TACZ:`config/client/RenderConfig.java`. SBW instead splits zoom between world FOV and lens (`lens_zoom_ratio` 0.5) with a "hard edge" pixelation option (default 1.0). [read] SBW:`config/client/DisplayConfig.kt`
- Splinter Cell: classic green night vision; later entries move to a clearer black-and-white. [summary] [Splinter Cell wiki](https://splintercell.fandom.com/wiki/Night_vision)
- Tarkov REAP-IR thermal: white-hot/black-hot switch, fixed 2.5x, deliberately low refresh so movement looks choppy. [summary] [Japanese EFT wiki](https://wikiwiki.jp/eft/Trijicon%20REAP-IR%20thermal%20scope)
- Range readouts: TACZ gun and scope displays can carry a rangefinder (max 512 blocks, refresh every 2 ticks by default) printed as full-bright text on the model, used by the XL50, Mk5HD and XM157 scope files. [read] TACZ:`client/resource/pojo/display/gun/Rangefinder.java`, `client/model/functional/RangefinderImpactPredictionRender.java`
- Variable zoom: TACZ binds scope zoom cycling to V [read] TACZ:`client/input/ZoomKey.java`; SBW has a `SWITCH_ZOOM` key that is unbound by default [read] SBW:`init/ModKeyMappings.kt:120`.

#### 2. Reticles
- ACOG .223 chevron: base 5.53 MOA (about 19 in at 300 m), tip zeroed at 100 m, BDC marks to 800 m. [summary, retailer text] [B&H](https://www.bhphotovideo.com/c/product/1036047-REG/trijicon_ta31_d_100309_acog_4x32_dual_illuminated.html)
- EOTech: 1 MOA dot inside a 65 MOA ring on "A65" models; other listings say 68 MOA. [summary, retailers] [Adorama](https://www.adorama.com/eotech-552-holographic-weapon-sight-65-moa-ring-1-moa-dot-red/p/eot552a65)
- How games let players pick: Valorant imports a crosshair by pasted profile code [summary] [thespike](https://www.thespike.gg/valorant/crosshairs/codes); Overwatch 2 sets reticles per hero with type, dot size/opacity, resolution scaling, and added dot shapes in Season 9 [summary] [PC Gamer](https://www.pcgamer.com/overwatch-2-how-to-change-crosshair/); Doom/Doom II offers size 50-400%, alpha, border, centre dot, hue [summary] [Slayers Club](https://slayersclub.bethesda.net/en-NZ/article/doom-doomii-accessibility-guide); TACZ offers an enum of types (EMPTY, DOT_1, CIRCLE_1-3, CROSS_1-3, ...) [read] TACZ:`client/renderer/crosshair/CrosshairType.java`; MrCrayfish picks it in Options > Controls > Mouse [read] MrCrayfish `Config.java`.
- SBW crosshair geometry: four 16x16 sprites around a centre point, each moved 2.8 GUI px per unit of spread (inner offsets 2.5 and 13.5 px); a ring sprite for multi-pellet guns, size about 1.2% of the short screen side times a scale of 1 + 1.5 x spread; hidden while sprinting (dot stays) and, for flagged guns, above 0.8 aim progress. [read] SBW:`client/overlay/CrossHairOverlay.kt`

#### 3. Selection and attachment screens
- GTA V wheel: 8 class slots, cycle within a slot, game slows (not pauses). [summary] [GTA Wiki](https://gta.wiki/w/Weapon_Wheel)
- RDR2 carries two long guns, two sidearms (guides differ on the exact slot make-up). [summary] [Screen Rant](https://screenrant.com/red-dead-redemption-rdr2-guns-weapons-equipping-bad/)
- Battlefield 2042 Plus System: hold T (LB/L1), pick per slot branch (sight, barrel, ...), release to equip; the set offered is chosen before deployment; a slot cannot be emptied. [summary] [EA](https://www.ea.com/games/battlefield/battlefield-2042/tips-and-tricks/how-plus-system-works), [EA forum](https://forums.ea.com/discussions/battlefield-2042-technical-issues-en/remove-attachments-from-quickslots/6904973/replies/6904977)
- Crysis: C (or hold mouse 3) opens weapon customisation; slots barrel, forend, underside, ammunition, sight, one each. [summary] [manual](https://ftp.zx.net.nz/pub/Game-Files/Crytek/Crysis/docs/Manual.pdf), [Crysis wiki](https://crysiswiki.fandom.com/wiki/Attachments?oldid=3850)
- Metro Exodus: backpack (hold I) swaps attachments and crafts in the field; guides disagree on whether newly found parts must be fitted at a workbench. [summary] [PC Gamer](https://www.pcgamer.com/metro-exodus-crafting-guide), [Twinfinite](https://twinfinite.net/guides/metro-exodus-install-weapon-parts-how/)
- MW2019 Gunsmith: 5 attachments maximum; picking a sixth prompts which to replace; 3D weapon preview. [summary] [GamesRadar](https://www.gamesradar.com/call-of-duty-modern-warfare-gunsmith-system)
- Tarkov: modding menu shows only examined parts and allows building with parts not owned; stat changes preview live. [summary] [GINX](https://www.ginx.tv/en/tarkov/weapon-modding-tutorial)
- TACZ refit: key Z opens it, slot-type buttons run along the top right, clicking one lists matching attachments from the inventory down the right edge (paged), plus unload, variant and colour (HSV) controls and a stat diagram panel. In-field swap = 1 key + slot click + attachment click + close. [read for code; click count computed] TACZ:`client/gui/GunRefitScreen.java` (lines 65-300), `client/input/RefitKey.java`
- TACZ inspect is key H [read] TACZ:`client/input/InspectKey.java`; SBW opens its weapon edit screen with H [read] SBW:`init/ModKeyMappings.kt:90`.

#### 4. Hit feedback
- SBW: 16x16 centre sprites for hit, vehicle hit, headshot; kill marker is four separate 16x16 corner pieces that move. Durations are counters decremented once per client tick: hit 5 (0.25 s), headshot 5, vehicle 5, kill 8 (0.4 s). Separate sounds `indication`, `headshot`, `targetdown`; markers can follow the scope reticle instead of screen centre; a server option limits markers to mod damage. [read; seconds computed] SBW:`client/overlay/CrossHairOverlay.kt` (lines 396-452), `event/LivingEventHandler.kt:375-397`, `event/ClientEventHandler.kt:1034`, `init/ModSounds.kt:29-31`
- MrCrayfish: the only hit feedback options are sounds (headshot and critical, each switchable and replaceable; defaults are vanilla knockback and crit sounds) plus a cooldown indicator. [read] MrCrayfish `Config.java`
- CoD hit marker sound: MW2022/MW3 offer Classic, modern or Off under Audio, with a separate hit marker volume slider in MW2022. [summary] [Dexerto](https://dexerto.com/call-of-duty/how-to-get-classic-mw2-hit-marker-sound-in-modern-warfare-2-2025593), [Game8](https://game8.co/games/MW2/archives/397862)
- Apex shield tiers: white 50, blue 75, purple 100, red 125; damage numbers take the tier colour, red for unshielded flesh, yellow headshot; audible crack on break. [summary, partly pre-Season 20] [Gamepressure](https://gamepressure.com/apex-legends/what-are-the-types-of-armor/zebea6)
- Destiny 2: white normal, yellow precision (also yellow on body shots under some debuffs; explosive splash of a precision hit stays white). [summary] [mein-mmo](https://mein-mmo.de/en/what-are-precision-skills-in-destiny-2-and-why-are-they-so-important,650048)
- Helldivers 2: red marker = full damage (penetration above armour), white = equal (about half), ricochet icon plus blue flash = no damage. [summary] [u.gg](https://u.gg/hd2/guides/armor-pen-helldivers2)
- Fortnite v9.10 changed the shield damage number colour for contrast because the old red made players think they did more damage; added a combined headshot + shield break sound; v5.30 merged mixed health+shield damage into one shield-coloured number. [summary] [v9.10](https://www.fortnite.com/patch-notes/v9-10), [v5.30](https://www.fortnite.com/patch-notes/v5-30)
- Valorant removed its on-screen headshot banner (March 2023) because the "dink" sound and kill feed already said it. [summary] [Dot Esports](https://dotesports.com/valorant/news/why-was-the-valorant-headshot-banner-removed)
- The Finals: a damage numbers toggle exists; shotgun pellet markers can be turned off since 12.1.0 and fade in 0.5 s instead of 1 s (single guide). [summary] [Gamesradar](https://www.gamesradar.com/the-finals-best-settings)

#### 5. Meters on enemies
- Monster Hunter Wilds capture cue: small skull beside the monster's minimap icon, plus limping. [summary] [Shacknews](https://shacknews.com/article/143259/trap-monsters-monster-hunter-wilds), [PowerPyx](https://www.powerpyx.com/monster-hunter-wilds-how-to-capture-monsters)
- Palworld: a coloured ring with the capture percentage (0-100%) when aiming/throwing a sphere. [summary] [GameSpot](https://gamespot.com/articles/palworld-how-to-catch-pals-guide/1100-6520444/)
- Elden Ring shows build-up bars for the player; enemy build-up is hidden. [summary] [eldenring.wiki.gg](https://eldenring.wiki.gg/wiki/Status_Effects)
- Sekiro posture bar is yellow and shifts toward red near break. [summary] [Fextralife](https://sekiroshadowsdietwice.wiki.fextralife.com/Posture)
- FF7 Remake: stagger bar under the enemy HP bar on lock-on; "Pressured" text appears under it. [summary] [Twinfinite](https://twinfinite.net/guides/final-fantasy-vii-remake-pressure-stagger-explained/)
- ARK: torpidity is an icon in the right-hand HUD status area that appears only above 0%; knock-out at 50 for players. [read, first 100k of page] [ARK HUD](https://ark.wiki.gg/wiki/HUD). Wakes at 0; decay pauses while torpor is being applied; purple screen flash can be disabled. [read] [ARK Torpidity](https://ark.wiki.gg/wiki/Torpidity)
- MGS Peace Walker: up to 5 stars over a knocked-out guard; fewer stars = sooner awake (not confirmed for MGSV). MGSV marks non-lethal weapons with a blue icon in selection. [summary] [MG wiki](https://metalgear.fandom.com/wiki/Knock_out)
- Jurassic World Evolution 2: sedation runs on a timer through fall-asleep and wake states; Update 4 added a Stimulant Dart to wake animals. No sedation gauge was found. [summary] [Frontier](https://forums.frontier.co.uk/threads/dinosaurs-waking-up-after-being-sedated-concept.548486), [patch notes](https://cms.zaonce.net/en-GB/node/3497)

#### 6. Heat, spin-up, reload
- DRG minigun: circular heat gauge on top of the gun, green to red, nonlinear; smoke and rattle warn first; spin-up 0.7 s (no fire until full speed), spin-down 2 s, 9.5 heat (about 9.5 s) to overheat, 10 s lockout, 0.3 s cooling delay. Page marked possibly outdated. This differs from the "8 s" in the round-two note. [read] [DRG wiki](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun)
- TACZ heat HUD: 60x4 GUI px bar starting 30 px left of and 30 px below screen centre; white below 40%, to yellow by 65%, to red at 100% (alpha about 62%); percentage text 38 px below centre; on lockout bar and "!OVERHEAT!" blink red/yellow every 10 ticks; a 128x128 frame scales from 0.75 to 0.875 with heat. [read] TACZ:`client/gui/overlay/HeatBarOverlay.java`
- SBW heat HUD: vertical bar (about 9x58 px frame, 56 px fill) 64 px right of the centred anchor; white until 79.5%, then fades to red; fades out over 200 ms when heat is 0; user X/Y offsets and off switch. [read] SBW:`client/overlay/HeatBarOverlay.kt`
- TF2 minigun: 0.87 s spin-up, about 47% speed while spun. [summary] [TF2 wiki](https://wiki.tf2.com/wiki/Sasha)
- Gears: total Lancer reload 1.8 s perfect / 2.25 active / 3.0 normal / 4.1 jammed; Gnasher about 2.0 / 2.2 / 3.2 (third column as summarised). These are reload durations, not zone or window sizes; the wiki refused a direct fetch (HTTP 402). Zone width, window position and needle speed differ per weapon. [summary] [Gears wiki](https://gearsofwar.fandom.com/wiki/Active_Reload), [Prima GoW4](https://primagames.com/eguides/gears-of-war-4-eguide/basic-training/combat-the-finer-points). E-Day moves the bar to mid-screen by default and gives some weapons unique active-reload effects. [summary] [GamesRadar](https://www.gamesradar.com/games/gears-of-war/active-reload-may-be-an-iconic-gears-of-war-feature-but-that-isnt-going-to-stop-the-coalition-from-making-changes-to-it-for-e-day/)

#### 7. On-weapon ammo displays
- TACZ is the best documented Minecraft implementation: the gun pack names a model bone and gives scale, align, shadow, hex colour, light level 1-15 (default examples 15 = full bright) and a format with `%ammo_count%` / `%player_name%`; it draws vanilla-font text in the model; **it returns early unless the render is first person**, so third person, other players and GUI icons show nothing. Minigun, RPK, AK-47, Type 81 use it. [read] TACZ:`client/model/functional/TextShowRender.java` (lines 38-90), `src/main/resources/assets/tacz/custom/tacz_default_gun/assets/tacz/display/guns/minigun_display.json`
- The count shown includes the chambered round for closed-bolt guns; styles are `normal` or `percent`. [read] TACZ:`client/model/papi/AmmoCountPapi.java`, `client/resource/pojo/display/gun/AmmoCountStyle.java`
- SBW drops animations and dynamic readouts on its batched path for placed/ground guns. [read] SBW:`config/client/DisplayConfig.kt` (`enable_static_gun_renderer`)
- Aliens M41A (film): numeric LCD, 99-round magazine; prop builds use two 7-segment modules; the later F44AA uses an LED bar. [summary] [Hook & Barrel](https://www.hookandbarrel.com/shooting/m41a-pulse-rifle-alien-romulus), [build guide](https://arniesairsoft.co.uk/news2/projects/aliens/m41); AvP Central says a dimmer was added after marines taped over bright counters at night [summary] [AvP Central](https://avpcentral.com/m41a-pulse-rifle-history-and-variants)
- Half-Life: Alyx: LED round display on the pistol grip; health and resin on a glove. [summary] [GameSpot](https://www.gamespot.com/articles/half-life-alyx-weapon-upgrade-and-items-guide/1100-6475048/)
- Halo-style digits are commonly built as digit quads whose texture offset selects the number. [summary] [Unity forum](https://discussions.unity.com/t/gun-gui/421232.md)

#### 8. Minecraft HUD practice
Vanilla 26.2, GUI pixels, W x H = scaled screen. All [read] from V:`net/minecraft/client/gui/Hud.java`, `components/BossHealthOverlay.java`, `components/SubtitleOverlay.java`:

| Element | Position |
|---|---|
| Crosshair | 15x15 centred, first person only |
| Attack indicator (crosshair) | 16x4 (full icon 16x16) at (W/2-8, H/2+9) |
| Hotbar | 182x22 at (W/2-91, H-22) |
| Offhand slot | 29x24 at W/2-120 (right-handed) or W/2+91 |
| Attack indicator (hotbar) | 18x18 at (W/2+97 or W/2-113, H-20) |
| Hearts / food row | y = H-39, spanning W/2 +-91; armour and air rows above |
| Held item name | centred, y = H-59 |
| Action bar | centred, anchor y = H-68 |
| Boss bars | 182 wide from y = 12, step 19, stop at H/3 |
| Subtitles | right edge, anchor H-35, stacking upward, 3000 ms x the display-time setting |
| Scoreboard sidebar | right edge, around mid-height |

- Auto GUI scale raises while the scaled size stays at least 320x240: 1280x720 -> 3 (426x240); 1366x768 -> 3 (455x256); 1920x1080 -> 4 (480x270); 2560x1440 -> 6 (426x240); 3840x2160 -> 9 (426x240). [computed] V:`com/mojang/blaze3d/platform/Window.java:445-462`
- On a 426-wide screen, the space right of the offhand slot is only 93 px; on 320 wide it is 40 px. [computed]
- TACZ corner HUD: gun icon 39x13 at (W-117, H-44), 10x10 fire-mode icon, counts at about (W-70, H-43). [read] TACZ:`client/gui/overlay/GunHudOverlay.java`. This sits in the zone where vanilla subtitles stack. [computed]
- SBW ammo HUD anchor is (W-160, H-61) plus user offsets -1000..1000, clamped to the viewport; flex layout measured from real text width; reserve shown capped with "+" (default 99999); "reduced motion" swaps reload blinking for a dimmed icon; all combat HUD can be hidden. [read] SBW:`client/overlay/ammo/AmmoBarHud.kt` (lines 70-99), `config/client/DisplayConfig.kt`, `client/overlay/CrossHairOverlay.kt`
- Resource-pack server tricks: font provider glyphs as HUD art sent by title, action bar or boss bar; negative-space fonts for positioning (layouts can break between machines); core shaders that move Display Entities into screen space. [summary] [NegativeSpaceFont](https://github.com/AmberWat/NegativeSpaceFont), [PaperMC forum](https://forums.papermc.io/threads/relative-positioning-of-custom-unicodes-in-a-bossbar-with-paper.902/), [DisplayHud](https://modrinth.com/mod/displayhud)
- Hypixel Cops and Crims: only a third-party mod (bottom-left ammo counter, hitmarkers) was found; another server plugin shows reload time on the item durability bar. [summary] [Better CVC Mod](https://skinmc.net/project/better-cvc-mod), [plugin changelog](https://speedgot.ajg0702.us/resources/16641/updates/641880)

#### 9. Third person and spectator
- SBW draws the gun crosshair in third-person back view only while aiming; its floating offsets are disabled outside first person. [read] SBW:`client/overlay/CrossHairOverlay.kt`
- SBW kill feed: default top right, 10 entries max (1-100), 80 ticks (4 s) then slides out over 20 ticks, enters over 3 ticks; order: killer name (team colour), 32x8 weapon icon, 12x12 damage-type icon (headshot, knife, explosion, burn, shock, beast, vehicle, generic...), victim name; position, margins and off switch are client options. [read] SBW:`client/overlay/KillMessageOverlay.kt`, `config/client/KillMessageConfig.kt`
- Vanilla draws no crosshair in third person and, for spectators, only when looking at a menu entity or block. [read] V:`Hud.java:439-485`
- CS observer view shows the watched player's view, ammo and HP. [summary] [Counter-Strike wiki](https://counterstrike.fandom.com/wiki/Spectator)
- Third-person aim hazard: the camera ray and the muzzle path differ, so cover can block a shot the crosshair shows clear; engines often move the reticle to the real hit point. [summary] [Unity Cinemachine](https://docs.unity3d.com/Packages/com.unity.cinemachine@2.6/manual/Cinemachine3rdPersonAim.html)

#### 10. Readability values: see Q4.

### Inferences
- No source found gives hit marker pixel sizes for commercial games; SBW's 16x16 and TACZ's 8x8 corner pieces are the usable Minecraft references.
- The meaning colours that recur are: white = normal, yellow/gold = precision, red = kill or full penetration, blue = armour/shield, a distinct icon = no damage.
- Field swap menus converge on "hold one key, pick, release" (BF2042) or "one key, slot, part" (TACZ); the first needs fewer inputs but the set must be prepared beforehand.
- TACZ's choice to skip on-gun text outside first person suggests (not documented as the reason) that other guns' digits are not worth a draw each.

### Gaps
- Gears zone widths as fractions, press windows, bar pixel length, frame counts: not found (wiki blocked with 402, no datamine surfaced).
- Scope use: Call of Duty and Battlefield sway/hold-breath meters, Hunt: Showdown sway and glint, mil-dot layouts in a named game, Battlefield IRNV and CoD thermal appearance: nothing citable.
- Weapon wheels: Doom Eternal, Fallout, GTA VI; Valheim/Fortnite hotbar specifics; Ghost Recon exploded view; Point Blank attachment screen and HUD (no source code found): not sourced.
- Halo Infinite, Overwatch 2, Borderlands, Titanfall 2 sounds/number colours and exact durations: not found beyond what is above. Destiny fusion charge UI: not found.
- On-gun displays in Dead Space details, Metro, Doom 3, Perfect Dark, Killzone, Crysis, Borderlands screens, The Division, Cyberpunk: no readable source on digit style or criticism. Blocky examples in Unturned and Krunker: none found.
- Monster Hunter paralysis/stun icons and wound marks, Remnant 2, Horizon status rings, Far Cry and Hitman wake indicators: nothing citable.
- Hypixel Blitz/Quakecraft, Mineplex, CubeCraft HUD layouts; JEG; Point Blank HUD placement: not found.

## Q2. How should a sleep meter with an overdose danger zone be shown on a targeted animal?

### Takeaway
No game with a documented dose/overdose gauge on a target was found, so this has to be designed from the nearest patterns: heat gauges with a coloured end zone and lockout (DRG, TACZ, SBW), ARK's "appears only above zero" torpor display, and wildlife-handling signs. Colour alone will not work: light colours fall far below 3:1 against Minecraft's sky without a dark backing.

### Cited Findings
- Danger-zone patterns in code: TACZ white -> yellow (40-65%) -> red, then 10-tick blinking with a word label [read] TACZ:`HeatBarOverlay.java`; SBW stays neutral until 79.5% and only then reddens [read] SBW:`HeatBarOverlay.kt`; DRG green to red with smoke and rattle as earlier non-HUD warnings [read] [DRG wiki](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun).
- ARK shows torpor state only when above zero. [read] [ARK HUD](https://ark.wiki.gg/wiki/HUD)
- WCAG 1.4.11: meaningful graphics need 3:1 against adjacent colours; hue-only state changes (its example: yellow vs white, 1.2:1) are likely failures. [summary] [W3C](https://w3.org/WAI/WCAG22/Understanding/non-text-contrast)
- Contrast ratios (WCAG formula) [computed]:

| Colour | on near-black #101010 | on sky #78A7FF | on white |
|---|---|---|---|
| white #FFFFFF | 19.0 | 2.4 | 1.0 |
| blue #5FB4FF | 8.6 | 1.1 | 2.2 |
| amber #FFC233 | 11.8 | 1.5 | 1.6 |
| red #FF5555 | 6.1 | 1.3 | 3.1 |

- Real animals show graded signs before going down (round two, NYSDEC guide), and MGS PW shows remaining unconsciousness as a count of stars. [see round two; summary] [MG wiki](https://metalgear.fandom.com/wiki/Knock_out)

### Inferences
- The meter needs a dark backing plate or 1 px black outline; otherwise it vanishes against sky, snow or sand.
- The overdose zone must be marked by shape (hatched or notched end segment plus an icon and a word), not only red.
- A player needs the information before firing the next dart, so the useful display is "where the bar is now" plus "where this dart would put it" (a ghost segment). This is a design idea; no game precedent was found for it.

### Gaps
- No academic or developer source on dose/overdose UI. No capture-ready or wake-warning timing from a shooter. Whether JWE, Far Cry or ARK show a countdown on creatures was not confirmed.

## Q3. How should the on-gun counter behave when aiming, scoped, in third person and at low GUI scales?

### Takeaway
The counter is model geometry, so GUI scale does not change it; the HUD must cover every case where the face is off screen. The strongest Minecraft precedent (TACZ) draws it only in first person, full bright.

### Cited Findings
- TACZ on-gun text is first person only, full-bright configurable, vanilla font. [read] TACZ:`client/model/functional/TextShowRender.java`
- TACZ hides its crosshair above 0.9 aim progress (round two) and keeps its corner HUD as a separate layer. [read] TACZ:`client/gui/overlay/GunHudOverlay.java`
- A vanilla-style 2D scope overlay draws over the gun view and blacks out 42-61% of the screen, so no on-gun face can be relied on behind it. [computed, see Q1.1]
- XAG 101 minimum text body height at launch: PC 18 px at 1080p (36 at 4K); console 26 px at 1080p (52 at 4K); scalable to 200%. [read] [XAG 101](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/101)
- Minecraft's default font is about 8 GUI px body height, so at 1080p: scale 2 = 16 px (below 18), scale 3 = 24 px, scale 4 = 32 px. [computed; the 8 px figure is from model knowledge]

### Inferences
- "Low GUI scale" is the problem case for HUD text (small), "high GUI scale on a small window" is the problem case for space (only 320-426 px wide). Test both ends.
- On-screen size of on-gun digits depends on model scale, FOV and resolution; it must be measured in game on each model before claiming it meets 18 px.

### Gaps
- No developer talk or measured guidance on the on-screen size of diegetic digits, or on behaviour under ADS/third person in commercial games.

## Q4. What options must exist for accessibility and for tournament or spectator use?

### Takeaway
Xbox guidelines give hard numbers (18 px PC text, 200% scaling, 4.5:1 and 3:1 contrast, 7:1 high-contrast mode); shipped games add colour pickers for friend/enemy, HUD colour/scale/background, reduced motion and per-element off switches.

### Cited Findings
- XAG 102: 4.5:1 for standard text and important visual elements; 3:1 for large ones (PC: 36 px at 1080p); a high-contrast mode at 7:1; player-settable text colours and background; never colour alone. Names directional damage and targeting icons as things to check. [read] [XAG 102](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/102)
- XAG 101 also asks for a sans-serif option, and icons that scale with text to 200%. [read] [XAG 101](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/101)
- Game Accessibility Guidelines: resizable and rearrangeable interfaces (intermediate); option to hide non-interactive elements (advanced); no information by fixed colour alone (basic); high contrast text (basic); avoid flicker (basic). [read] [full list](https://gameaccessibilityguidelines.com/full-list/)
- The Last of Us Part II: HUD scale Default/Large; HUD background Default/Light/Darkened; HUD colour White/Yellow/Blue/Red/Green; colourblind presets ×3; high-contrast display Off/1-3; damage indicators on/off; persistent centre dot; HUD flashing on/off. [read] [PlayStation](https://www.playstation.com/en-us/games/the-last-of-us-part-ii/accessibility/)
- Halo Infinite: separate enemy, friendly and fireteam colours (16 presets each at launch); reticle outline opacity 0-1 (default 0.6) and thickness 0-2 (default 1.0); HUD opacity 0-1 (default 0.5); crosshair colour per neutral/enemy/ally. Direct fetch refused (403). [summary] [Halo Support](https://support.halowaypoint.com/hc/en-us/articles/4408122295444-Accessibility-features-in-Halo-Infinite)
- Battlefield 2042: colourblind presets plus custom colour pickers with a preview in dark, mid and bright scenes. [read, as XAG 102 example] [XAG 102](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/102)
- SBW switches: ammo HUD, heat bar (+X/Y offsets), kill indication, kill feed (+position, count, margins), perk HUD, reduced ammo HUD motion, hide all combat HUD; server side: global hit indication. [read] SBW:`config/client/DisplayConfig.kt`, `KillMessageConfig.kt`, `config/common/GameplayConfig.kt`

### Inferences
- Client only: colours, shape, sizes, positions, per-element visibility, sounds and their volume, reduced motion, night-vision phosphor colour.
- Server (fairness): whether hit/kill markers, damage numbers, target meters and kill feed are sent at all. Data the server does not send cannot be restored by a client mod, so enforce by not sending.

### Gaps
- No tournament HUD rulebook or observer-mode design document was found. No Apex, Valorant or Fortnite UI-team post on readability values was retrieved (EA accessibility page refused with 403).

## Proposals for Project Nublar (design suggestions, not sourced facts; all numbers here are first guesses to test)

1. **HUD anchor**: do not rely on the bottom-right corner alone (93 px free at 426 wide, and subtitles use it). Keep the gun widget at most about 90 x 24 GUI px, above y = H-26, with X/Y offset and scale options; move up when subtitles are on.
2. **On-gun counter**: live full-bright digits only for the local player in first person; 2 digits (3 for the M134); "--" when empty, blink plus colour under 25% (no blink with reduced motion). ADS through holo: stays if the face is visible. 2D scope: HUD shows the count inside the lens area. Third person and other players: no digits drawn. Spectating: HUD carries the watched player's count if the server sends it. Only on models with a face for it; do not invent a screen without the artist.
3. **Scopes**: overlay covering less than the spyglass does, or a larger clear circle; night vision/thermal as a shader mode on the overlay path with green/white phosphor and white-hot/black-hot choices. Entity-mask thermal costs a second entity pass and needs a measured budget with dozens of dinosaurs.
4. **Sleep meter** (dart gun or observer role only, targeted animal only): 60 x 4 GUI px like TACZ's heat bar, dark backing with outline, moon icon. Zones: rising (white-blue) -> "asleep" threshold notch -> safe asleep band -> hatched overdose end zone with a skull or "!" icon and the word OVERDOSE, blinking about 10 ticks on/off (static with reduced motion) plus a sound. Before firing, show a ghost segment for the held dart. Asleep: the same bar counts down to wake with seconds; a warning sound in the last 10 s. Appear only above zero. Send the value on change only. Behaviour tells that need new clips are the artist's work.
5. **Heat / spin-up (M134)**: HUD bar neutral until about 75%, then red, with "OVERHEAT" and the lockout remaining; optional on-model gauge only if the model has or gets one; spin-up by barrel motion and sound.
6. **Hit feedback**: 16x16 marker: hit 5 ticks, headshot 5, kill 8 and larger; white hit, gold headshot, red kill, blue-grey armour with a shield shape, ricochet shape for no damage, blue with "z" for a sleep dart. Each also differs by shape and sound.
7. **Active reload**: with no published Gears window data, make sweep length, zone start and zone width datapack values per gun and tune by test; show the bar near mid-screen below the crosshair.
8. **Third person**: show the crosshair only while aiming, and mark when the server path from the muzzle would hit something closer than the aim point.
9. **Kill feed**: top right, max 4-5 rows, 4 s; killer, weapon icon, modifier icon, victim, team colours plus names.
10. **Options minimum**: HUD scale up to 200%, position, per-element on/off, friend/enemy/neutral colours, HUD background opacity, reduced motion, marker and kill sound volume, night-vision colour. Server toggles: markers, damage numbers, target meters, kill feed, spectator ammo.
