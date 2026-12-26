# Guns in first person, third person, and as other players see them (notes as of 25 December 2026)

Lead decision these notes serve: third person is vanilla F5 views by default AND an optional built-in over-the-shoulder aim camera that a player or server can switch on.

Tags: **[R]** read-in-full (code or PDF read directly, or web page read through the fetch tool, which returns a condensed reading), **[S]** search-summary (search result only; verify before relying on a number), **[I]** inference.

## Key question 1: What must a gun system do so the same gun plays well in first person, third person, and when watched?

### Takeaway
Games that do this well treat the two views as two presentations of one server-side weapon: shared stats and events, but separate animations, a separate aim-picking step (camera ray, then muzzle check), and per-view recoil, crosshair and scope handling. Vanilla Minecraft 26.2 gives a gun mod almost none of the third-person half: no crosshair, no scope overlay, a generic held-item arm pose.

### Cited Findings

#### Vanilla Minecraft 26.2 baseline (decompiled sources)
- [R] Third-person camera distance defaults to 4.0, is read from `Attributes.CAMERA_DISTANCE`, scales with entity scale, and a passenger on a living mount gets the larger of rider and mount distance. The camera moves straight back along its forward vector from the eye; no shoulder offset. `net/minecraft/client/Camera.java`, `alignWithEntity`.
- [R] Camera collision: eight rays from points offset 0.1 around the camera start, `ClipContext.Block.VISUAL`, pull the camera to the nearest hit. `Camera.getMaxZoom`.
- [R] The front view rotates the camera 180 degrees and inverts pitch. `Camera.alignWithEntity`.
- [R] The crosshair and attack indicator are drawn only in first person; neither F5 view has one. `net/minecraft/client/gui/Hud.java`, `extractCrosshair`.
- [R] Spyglass scope overlay and equipment camera overlays are drawn only in first person. `Hud.extractCameraOverlays`.
- [R] First-person item-in-hand renders only in first person (`GameRenderer.renderItemInHand`); scoped mouse smoothing in `MouseHandler.turnPlayer` also only there.
- [R] Arm pose others see: `AvatarRenderer.getArmPose` gives a charged crossbow `CROSSBOW_HOLD` even when idle; bow, trident, spyglass, spear and crossbow-loading poses apply while the item is in use; anything else gets `ITEM`. A two-handed main pose forces the off hand to `ITEM` or `EMPTY`. `net/minecraft/client/renderer/entity/player/AvatarRenderer.java`.

#### Games that support both views with the same guns
**PUBG**
- [S] Separate FPP and TPP queues (solo, duo, squad). [senseos](https://senseos.gg/guides/pubg-battlegrounds/fpp-vs-tpp/)
- [S] First-person-only servers announced by Brendan Greene in July 2017; coverage quotes a "boots on the ground" rationale. [Kotaku](https://kotaku.com/battlegrounds-getting-first-person-only-servers-1796889475), [CogConnected](https://cogconnected.com/2017/07/battlegrounds-add-first-person-servers/)
- [R] "You have to pay for every peek" in first person; camera height and animations were also adjusted for first-person servers. [PC Gamer](https://www.pcgamer.com/pubg-first-person-servers/)

**Fortnite**
- [S] Ballistic (5v5, first person) launched 11 December 2024, removed 16 April 2026 after weak engagement. [Wikipedia](https://en.wikipedia.org/wiki/Fortnite_Ballistic)
- [S] Ballistic v37.10 removed the accuracy penalty and reticle blur for moving while aiming (all but shotguns) and added recoil instead; v34.10 fixed a recoil visual inconsistency and optic guns appearing held higher. [v37.10](https://www.fortnite.com/news/fortnite-ballistic-v37-10-adds-the-veiled-precision-smg-deployable-wall-gadget-and-more), [v34.10](https://www.fortnite.com/news/fortnite-ballistic-v34-10-early-access-development-update)
- [R] Fortnite Infinite added a first-person mode ("albeit temporarily for now") and sprint-while-firing. [KitGuru](https://www.kitguru.net/gaming/mustafa-mahmoud/fortnite-infinite-brings-first-person-mode-overhauled-mechanics-and-much-more/)
- [S] Dated 5 December 2026: a limited-time Zero Build first-person playlist, separate from third-person play; earlier coverage said first-person guns use recoil patterns instead of spread (no Epic primary source found). [GameLoop](https://gameloop.gg/articles/fortnite-infinite-chapter-8-adds-first-person-mode-barrier-bay-launches-play/)

**GTA V / GTA Online / GTA VI**
- [S] The 2014 first-person mode took about 3,000 new weapon animations (muzzle flash, casing ejection included), added first-person cover and an FPS control scheme; old consoles lacked animation memory. [HotHardware](https://hothardware.com/news/rockstar-stepping-out-with-first-person-shooter-mode-for-gta-v) (fetch refused)
- [S] Option for third-person cover while in first-person mode; title update added deadzone and acceleration settings. [gtaboom](https://www.gtaboom.com/first-person-controls-settings-guide/), [update notes](https://gta.fandom.com/wiki/Grand_Theft_Auto_V/Title_Update_Notes/Update-2014-12-18)
- [S] GTA Online separates lobbies by targeting mode (default "Assisted Aim, Partial"). [Sportskeeda](https://www.sportskeeda.com/gta/gta-online-which-best-aim-setting)
- [S] GTA VI: no full first-person mode at launch (Rob Nelson, interview account); aiming some weapons switches to first person and back. [Vice](https://www.vice.com/en/article/will-gta-6-have-first-person-mode/), [Beebom](https://beebom.com/no-first-person-mode-in-gta-6-rockstar-confirms/)

**Red Dead Redemption 2**
- [S] Full first-person mode from launch (cutscenes excepted), new animations. [GameSpot](https://www.gamespot.com/articles/like-gta-5-red-dead-redemption-2-is-playable-in-fi/1100-6461906/)

**Helldivers 2** (closest model for one gun, both views, switched per shot)
- [R] Aim button shoulders the gun in third person (walking pace); aiming down sights switches to first person through the weapon's own sights. [wiki](https://helldivers.wiki.gg/wiki/Combat)
- [R] Third-person crosshair: centre dot (camera), hollow circle (where the weapon points now), side lines (spread). The circle chases the dot at a speed set by Ergonomics (Liberator 65, Defender 90 fast; VG-70 25, One-Two 30 slow). Same page.
- [R] Recoil moves camera and reticle; sights view nearly eliminates camera climb; stance modifiers are slightly smaller in first person; large weapons can block much of the first-person view. Same page.
- [S] "Remember Aim Mode": Off, Global, Per Weapon. [Game8](https://game8.co/games/Helldivers-2/archives/447050)

**Call of Duty MWII third-person playlists**
- [R] Beta: aiming always switched to first person, leaving only hip fire in third person. Launch: "only scopes over 4x will activate first person ADS"; third-person FOV slider maximum 90 raised to 120. [CharlieIntel](https://www.charlieintel.com/modern-warfare-2-devs-bring-major-changes-to-third-person-mode-ahead-of-launch/204555/)
- [S] Separate playlist; no toggling inside it. [GameSpot](https://www.gamespot.com/articles/cod-modern-warfare-2-third-person-mode-gets-major-update-before-launch/1100-6508341/)

**Others**
- [S] Battlefront II (2017): conflicting fan claims (pre-release: less spread in first person; post-release blog: equal accuracy, first person only zooms more, third person better for awareness). No DICE statement found. [pre-release](https://infinitemirai.wordpress.com/2017/06/18/looking-ahead-to-star-wars-battlefront-ii-and-thoughts-after-the-e3/), [post-release](https://etherealgamingweb.wordpress.com/2017/10/10/star-wars-battlefront-2-first-vs-third-person-and-aiming-tips/)
- [S] Ghost Recon Breakpoint: aim defaults to first-person sights; an option makes over-the-shoulder the default; a key toggles during aim; shoulder swap applies to the third-person camera. [GameRevolution](https://www.gamerevolution.com/guides/602249-ghost-recon-breakpoint-third-person-aiming), [allthings.how](https://allthings.how/ghost-recon-breakpoint-how-to-shoulder-switch-and-rebind-the-control/)
- [S] Metal Gear Solid V: stock first-person option while aiming. [gamepressure](https://www.gamepressure.com/mgs5thephantompain/playstation-4/zc7b0c)
- [S] Cyberpunk 2077 2.0: vehicle combat in first or third person; while driving pistols, SMGs, health items; some vehicles carry mounted guns; on foot first person only. [patch notes](https://tech.yahoo.com/general/articles/full-patch-notes-cyberpunk-2077s-182203978.html)
- [S] Halo: a detached turret switches the carrier to third person with slower movement; reticle stays. [Halo fandom](https://halo.fandom.com/wiki/AIE-486H_Heavy_Machine_Gun), [Halopedia](https://www.halopedia.org/M49_Vulcan)
- [S] Resident Evil Village added third person after launch on fan demand; Capcom compared the work to a new game. [Push Square](https://www.pushsquare.com/news/2022/09/resident-evil-villages-extraordinary-third-person-mode-equivalent-to-making-a-new-game)
- [S] Starfield's first- and third-person aim origins differ, so a switch-on-aim mod cannot line the crosshair up exactly. [Nexus](https://www.nexusmods.com/starfield/mods/331)
- [S] Skyrim: third-person arrow crosshair correction is exact only at one camera position, zoom and FOV. [Nexus article](https://www.nexusmods.com/skyrim/articles/51894)
- [S] Fallout 4: players report third-person crosshair drift; a mod switches to first person on aim (anecdotal). [forum](https://forums.nexusmods.com/topic/13481648-does-anyone-else-think-the-aiming-mechanics-in-this-game-sucks), [mod](https://www.nexusmods.com/fallout4/mods/46244)
- [S] Uncharted 4, The Last of Us Part II, Max Payne 3 have shoulder-swap aim. [Giant Bomb](https://giantbomb.com/wiki/Concepts/Shoulder_Swapping_Aim)
- [S] Gears of War: no centre crosshair normally; blind fire from cover without one; aimed fire exposes the head. [Baidu](https://baike.baidu.com/en/item/Gears%20of%20War/1453128)
- [S] Deep Rock Galactic has no playable third person but has third-person reload animations for others to see. [Steam](https://steamcommunity.com/app/548430/discussions/1/2577697428283943272)

#### Over-the-shoulder aim camera (depth for the built-in option)
Sources: [Shoulder Surfing Reloaded](https://github.com/Exopandora/ShoulderSurfing) commit 38c1eb9 (Minecraft camera mod) and [Leawind's Third-Person](https://github.com/Leawind/Third-Person) commit 7c9ba2a (8 September 2026). Code read directly.

**Offsets and distance**
- [R] Shoulder Surfing defaults: offset_x -0.75, offset_y 0.0, offset_z (distance) 4.0, in blocks; limits x -3..3, y -1..1.5, z -3..5; optional offset presets on keybinds; transition speed multiplier 0.25; camera re-centres when looking straight down. `config/CameraConfig.java`.
- [R] Leawind profiles as (distance factor, screen offset x, screen offset y, FOV multiplier): normal (1.1, -0.2, -0.25, 1.0); aiming (0.448, -0.3, -0.41, 0.9). Offsets are screen-space anchors (normalised device coordinates, multiplied by tan(half FOV)), not blocks. Distance = (factor x size term + body radius) / FOV multiplier. `core/schedule/camera/CameraSettings.java`, `core/base/camera/CameraRig.java`, `CameraSubjectDimensions.java`.
- [R] Leawind eases offsets toward centre as the camera looks near vertical (`CameraOffsetSqueeze`), and smooths aim mode with its own, shorter half-lives.
- [S] Roblox's official weapons-kit shoulder camera offset is reported as (2.25, 2.25, 10.5) studs, with wall problems. [DevForum](https://devforum.roblox.com/t/cant-remove-camera-ofset-in-official-gun-kit/2389049)
- [S] Resident Evil 4 (2005) FOV estimates by players and essayists range about 50-70 degrees; not developer figures. [Steam](https://steamcommunity.com/app/254700/discussions/0/4362280244724741743/)

**Aim zoom**
- [R] Leawind: aim pulls the distance factor from 1.1 to 0.448 and FOV to 0.9x, and moves the character further from centre.
- [R] Shoulder Surfing: aiming multipliers default 1.0 and modifiers 0.0, so no move or zoom on aim unless configured. FOV override off (70 when on).
- [S] Unreal Lyra does aim as a child camera mode with a slightly smaller FOV; no degrees published in the results. [Epic forum](https://forums.unrealengine.com/t/how-to-edit-thirdperson-offset-curve-in-lyra-in-runtime/788746)

**Shoulder swap**
- [R] Shoulder Surfing: dedicated key (default U). Leawind: swap negates offset x; a centred mode also exists. `InputHandler.java`, `MinecraftKeyIntegration.java`.
- [S] A fixed right shoulder makes right-hand peeks cheaper; swap mirrors it. [Fortnite Insider](https://fortniteinsider.com/should-shoulder-swap-be-implemented-into-fortnite/)

**Camera collision**
- [R] Shoulder Surfing casts eight rays from a small box at the eye (half-width up to 0.15) to the offset camera position, `ClipContext.Block.COLLIDER`, and shortens the whole offset vector to the nearest hit; it also remembers the minimum so the camera eases back out. `client/ShoulderSurfingCamera.java`, `maxZoom`.
- [R] It zeroes the sideways offset while climbing and makes the player model transparent when it obstructs the view (not while aiming, by default).

**How the character turns to the aim point**
- [R] Shoulder Surfing: camera is decoupled from player rotation by default; the player turns when using an item (`when_using_item` = ALWAYS), when attacking only with a target.
- [R] Shoulder Surfing decides "aiming" from: the item in use (lists, components, use animation) or a held item (lists, default components). Other mods can override through `ComputePlayerAimStateEvent` in its plugin API. A gun that fires from a keybind and never "uses" the item is only detected if it matches the held lists/components or a plugin says so. `ComputePlayerAimStateEventHandlerImpl.java`.
- [R] Leawind: interacting turns the body at once to the camera's hit; aiming turns at once to a predicted target entity; otherwise the body eases toward movement or an interest point (half-life about 0.03-0.06). It has "hold to aim" and "use to aim" item pattern lists (empty by default) plus automatic "smart aiming". `PlayerRotationStrategy.java`, `AimingSettings.java`.
- [S] Common Unreal practice for the pose: upper body follows aim by aim offset; legs turn only past a yaw threshold (one demo: 90 degrees). [Epic tutorial](https://dev.epicgames.com/community/learning/tutorials/nOJx/unreal-engine-implementing-character-turn-in-place-animation), [demo](https://ericy019.github.io/blog/ue5-tps-demo/)

**Camera-to-crosshair, then muzzle-to-point**
- [R] Forrest Smith (Monday Night Combat): three traces: hand to barrel tip; camera forward to find the aim point; barrel tip to that point, which stops shots from behind cover. Penetrating guns trace from the muzzle only up to about 7 m. Tracers start at the barrel and may clip; players rarely noticed. Other games differ (Halo Reach, Gears allowing some fire through cover, TF2, Resistance curving effects). [Game Developer](https://www.gamedeveloper.com/design/opinion-adventures-with-guns-in-a-third-person-shooter)
- [R] The Last of Us Part II (Derek Mattson, GDC 2024): camera spherecast that ignores environment, a hidden camera raycast for environment, and a character-origin probe back-calculated to the camera impact that hits only enemies, so a low blocker is passed through. He warns this is very player-favouring and may not suit competitive third person ("Imagine getting shot by another player that is fully hidden behind a corner"). Also: arrow gravity is off for the first frames so it goes where the reticle says; recent reticle overlap is buffered to forgive just-missed shots; hit reactions are almost all of weapon feel. [slides](https://media.gdcvault.com/gdc2024/Slides/GDC+slide+presentations/Mattson_Derek_ASecondShot_Notes.pdf)
- [R] Shoulder Surfing's aim ray for the dynamic crosshair is 400 blocks.

**Blocked-shot indicator**
- [R] Shoulder Surfing (default on): with a static crosshair, a second marker on the obstacle between player and target; only while aiming by default; hidden within 8 scaled pixels of the crosshair; obstructions beyond 20 blocks ignored; an "obstructed" crosshair sprite while aiming. `CrosshairConfig.java`, `CrosshairRenderer.java`.
- [S] Deadlock shows a red X on the crosshair when cover blocks the shot; some players say it hides targets and mod it out. [forum](https://forums.playdeadlock.com/threads/ui-shooting-around-cover-produces-a-big-red-cross-at-your-crosshair-obscuring-targets-from-view.11454/)

#### Recoil, hit feedback, aim assist
- [R] Helldivers separates camera climb from weapon drift (above).
- [S] Splatoon's third-person reticle changes on a hittable surface and shows an X over a damageable target. [fan guide](https://splatoon-advice.tumblr.com/post/127568941887/any-advice-for-someone-who-wants-to-get-better/amp) (weak)
- [S] Third-person shooters often use aim assist to offset harder aiming; no published per-view values found. [Wikipedia](https://en.wikipedia.org/wiki/Third-person_shooter)

#### What other players see
- [S] Source/TF2: viewmodel and world model are separate; muzzle flash can wrongly play on the viewmodel in third person; tracers come from the weapon's muzzle attachment with a hand fallback. [Valve talk](https://developer.valvesoftware.com/wiki/Talk:Third-person_camera), [TF2 wiki](https://wiki.teamfortress.com/wiki/Viewmodel)
- [S] Remote aim pitch is sent compressed (one byte in Unreal samples) and must be interpolated or looks jerky. [Epic forum](https://forums.unrealengine.com/t/replicating-pitch-ue5-question/634256)
- [S] Overwatch weights each other player's sound by screen importance and makes enemy footsteps louder than allies'. [PCGamesN](https://www.pcgamesn.com/overwatch/overwatch-devs-on-creating-a-game-you-can-play-by-sound-and-announcing-dolby-atmos-support?amp), [Game Developer](https://www.gamedeveloper.com/audio/video-how-i-overwatch-i-was-designed-so-people-could-play-by-sound-)
- [S] TaCZ add-ons: a Leawind compat adds third-person recoil, crosshair and optional first person on aim; "TaCZ First to Third" reuses first-person animations in third person and works with playerAnimator. [compat](https://modrinth.com/mod/tacz-leawinds-third-person-compats), [First to Third](https://moddex.gg/mod/tacz-first-to-third)

#### Blocky and sandbox games
- [S] Unturned server `Perspective`: First, Third, Vehicle (third only in vehicles) or Both. [Nodecraft](https://nodecraft.com/support/games/unturned/configuring-your-unturned-server-commands-dat)
- [S] Roblox developers commonly raycast from the weapon to the aim point to avoid offset-camera parallax. [DevForum](https://devforum.roblox.com/t/where-to-raycast-in-a-third-person-shooter/2036628)

#### Vehicles and mounts
- [S] Battlefield 6 keeps first- and third-person vehicle views; complaints concern turret aim speed linked between them. [Steam](https://steamcommunity.com/app/2807960/discussions/0/600787351824832660/), [EA notes](https://www.ea.com/games/battlefield/redsec/news/battlefield-6-game-update-1-4-3-0)
- [S] GTA has a "First Person Driveby Camera Relative to Vehicle" setting. [Sportskeeda](https://sportskeeda.com/gta/gta-online-pvp-guide-5)
- (Cyberpunk and Halo above.)

### Inferences
- [I] Vanilla's back camera sits on the eye ray, so the screen centre in third-back is the player's look line; only eye-versus-muzzle mismatch remains. A shoulder camera adds camera-versus-eye parallax on top.
- [I] In the front view the screen centre is the player's own face, so it cannot be an aiming view.
- [I] A gun rendered as a held item is seen by others in vanilla's one-arm `ITEM` pose unless the mod poses it.
- [I] Shared by both views: fire, reload, swap and aim state from the server; a muzzle position from gun data; hit logic independent of the camera. Different per view: animations, crosshair, recoil and scope presentation, sound layer.

### Gaps
- No primary detail on per-view recoil or animation changes for PUBG, Battlefront, The Division 2, Warframe, Remnant 2, current Rust, Fallout 3/76. No source at all for a third-person DLC for the Resident Evil 4 remake.
- Refused fetches: pubg.fandom (402), GameSpot (403), HotHardware (403), Valve developer wiki (403), fortnite.com (403), community.bistudio.com (403).
- Nothing citable on how lasers, flashlights or shields are presented from outside, or on sizing flash and tracers for a distant camera.
- The over-the-shoulder values come from two Minecraft mods; no AAA studio publication with offsets or aim FOV was found.

## Key question 2: How should aiming, scopes, recoil, crosshair and hit feedback behave in each view?

### Takeaway
The recurring pattern: third person for hip and shoulder fire with a reticle that shows both intent and what the muzzle can actually hit; first person for magnified aim; less visual recoil or better precision as the reward for giving up the wide view.

### Cited Findings
- [R] Three aim states (Helldivers): hip, shoulder (third person, slow), sights (first person, least recoil). [wiki](https://helldivers.wiki.gg/wiki/Combat)
- [R] Scopes (CoD MWII): third-person aim up to 4x; above that first person. [CharlieIntel](https://www.charlieintel.com/modern-warfare-2-devs-bring-major-changes-to-third-person-mode-ahead-of-launch/204555/). No picture-in-picture third-person example found.
- [R] Weapon lag as feel: Helldivers' weapon circle trails the camera dot by ergonomics.
- [R] Blocked muzzle: either show it (Shoulder Surfing) or forgive it (TLOU2, single-player; its designer warns against that for multiplayer).
- [R] Vanilla hides the crosshair in third person (`Hud.extractCrosshair`).

### Inferences
- [I] Aimed third-person fire needs a mod-drawn crosshair; none (or only a hit marker) in front view.
- [I] Hit markers and hit sounds should not depend on the crosshair being visible, so they work in all views.
- [I] Camera kick is felt only by the shooter; others see recoil only if the model moves.

### Gaps
- No published aim-assist or recoil numbers split by view. Sprint-to-aim timing in third person not researched.

## Key question 3: Is third person an advantage in PvP, and how do games and server owners handle it?

### Takeaway
Yes, widely held and acted on: the camera sees over and around cover without exposing the body. The standard answers are a server setting or separate queues, with "third person only in vehicles" as a common middle option.

### Cited Findings
- [R] PUBG: third person gathers information at little risk; first person fights are more even. [PC Gamer](https://www.pcgamer.com/pubg-first-person-servers/). [R] Yet "as of 2026, all official competitive modes are only in third-person", and server settings can force one view. [Wikipedia](https://en.wikipedia.org/wiki/PUBG:_Battlegrounds)
- [R] Rust removed third person for normal players in February 2015 because it was "being exploited to see through walls when raiding". [Rustafied](https://www.rustafied.com/updates/2015/2/16/update-delayed-raknet-3rd-person-removed-and-bridges)
- [S] Arma 3 `thirdPersonView`: 0 off, 1 on, 2 vehicles only (since 1.99). [BisectHosting](https://help.bisecthosting.com/hc/en-us/articles/40350314753947-How-to-Configure-Third-Person-Mode-on-an-Arma-3-Server)
- [S] DayZ `disable3rdPerson` in serverDZ.cfg (0 default, 1 first person only; needs restart); servers are tagged 1PP/3PP. [HostHavoc](https://hosthavoc.com/wiki/game-servers/dayz/perspective-mode)
- [S] Arma Reforger players have asked for separate on-foot and vehicle switches because one switch is not enough. [feedback ticket](https://feedback.bistudio.com/T188270)
- [S] Unturned: First / Third / Vehicle / Both (above). Renown: a "First Person Only" server option, off by default. [Shockbyte](https://shockbyte.com/help/knowledgebase/articles/how-to-restrict-players-to-first-person-on-your-renown-server)
- [S] CoD MWII and Fortnite: separate playlists (above).

### Inferences
- [I] In Minecraft the camera is a client choice and I know of no vanilla message that tells the server which view is in use, so a "first person only" rule would be enforced by the mod's client code and could be bypassed by a modified client. Verify against the protocol before promising it.
- [I] Vanilla's 4-block centred camera already gives over-wall vision; a gun mod cannot remove that, only decide what gunfire is allowed in third person.

### Gaps
- No controlled win-rate data by view; no tournament rulebook read; Squad-style server rules not researched.

## Key question 4: What extra animation and model work does third person need?

### Takeaway
A second animation set: aim poses that follow pitch and yaw, two-handed holds, reload and swap motions readable at distance, a world model with a correct muzzle point, and world-attached flash, tracer and sound.

### Cited Findings
- [S] About 3,000 new weapon animations to add first person to GTA V; adding third person to RE Village was likened to a new game. [HotHardware](https://hothardware.com/news/rockstar-stepping-out-with-first-person-shooter-mode-for-gta-v), [Push Square](https://www.pushsquare.com/news/2022/09/resident-evil-villages-extraordinary-third-person-mode-equivalent-to-making-a-new-game)
- [R] Vanilla has `CROSSBOW_HOLD` as an idle two-handed pose chosen per item; no reload pose for a custom item beyond its `ItemUseAnimation`. `AvatarRenderer.getArmPose`.
- [R] Barrel-origin tracers can clip geometry in third person. [Game Developer](https://www.gamedeveloper.com/design/opinion-adventures-with-guns-in-a-third-person-shooter)
- [S] Aim offset plus turn-in-place, and remote-pitch interpolation (sources above).
- Not re-checked, from round one: TaCZ ships separate `_3p` sounds (`research_notes/Gun design research for F4.7/minecraft_gun_mods.md:51`); third-person guns look small behind the player, so give each family a distinct silhouette (`br_tactical_tps_looters.md:118-124` in the same folder).

### Inferences
- [I] No gun model file has any animation, so third-person work is all new: at least code-driven arm poses per hold class (pistol, long gun, shouldered launcher, hip-carried minigun) following look pitch. Project rule: agents make no new clips, so code poses versus artist clips is the lead's call.
- [I] Player animation mods drive the same arm bones; poses need one layer that can yield. Not researched here.

### Gaps
- No source measured which reload cues read at distance.
- Animation-mod APIs (playerAnimator, Emotecraft, Better Combat etc.) and popularity ranking of camera mods were outside this task.

## PROPOSALS for Project Nublar (not findings; values are proposals to playtest)

1. **One gun, one server truth.** Server computes: eye ray along the look direction, then a muzzle-to-point check from a data-defined muzzle, plus eye-to-muzzle so a barrel poked through a wall cannot fire. Camera position, camera mods and models never decide a hit. No TLOU2-style forgiving probes in PvP.
2. **Muzzle point per hold class and crouch state, in data**, so hit logic, tracer and flash agree with what others see.
3. **Built-in shoulder camera (off by default, player toggle, server can forbid).** While aim is held in third-back:
   - start offset: 0.75 blocks to the side, distance about 2.0 (from 4.0), eye height; FOV 0.9x. (0.75 is Shoulder Surfing's side offset; halving distance and 0.9x follow Leawind's direction, though Leawind pulls in further.)
   - ease in and out over about 0.15 s (my guess, no source);
   - swap-shoulder key, mirrored offset; the gun model stays where it is unless a left-hand pose exists;
   - collision: eight-ray clip from eye to target camera position with collider shapes, shorten at once, ease back out;
   - body turns to the aim point immediately while aiming or firing, then eases back to movement direction;
   - screen centre ray from the camera finds the target point; the server is sent the direction from the eye to that point and validates it (angle and range sane) before the muzzle check. Note this differs from vanilla-view aim, where camera and eye share a line.
4. **Yield to camera mods.** If Shoulder Surfing or Leawind is active, do not move the camera. Register guns as aiming items (Shoulder Surfing: plugin API `ComputePlayerAimStateEvent`; Leawind: item pattern lists) because a keybind-fired gun is not "using" the item.
5. **Third-back gets a mod crosshair** in both vanilla and shoulder camera: centre dot plus spread lines, hit marker separate. When the muzzle check is blocked, mark the obstruction point (Shoulder Surfing uses 8 px and 20 blocks) and tint the crosshair; keep it small, given the Deadlock complaint.
6. **Front view:** no crosshair, hip spread along the look direction; a server option can block firing there.
7. **Aim by optic:** irons, holo, red dot stay in third person (tighter spread, mild zoom); any scope with an overlay (ACOG, long/short scope, night vision) goes to the first-person scope view while aim is held, then returns. CoD draws the line above 4x.
8. **Reward, not nerf:** same damage and base spread in both views; first-person sights get less visual kick.
9. **Server setting** (gamerule or config) with: any / shoulder camera forbidden / first person for aimed fire / first person only, each with a "third person allowed in vehicles" variant (Arma value 2, Unturned "Vehicle"). State that it is client-enforced. Settable by command, so no match tooling is needed.
10. **Outside view of attachments:** visible laser beam and dot, flashlight glow or cone, silencer changes world flash and third-person sound, bipod visibly deploys, minigun shield stops real rays and sparks for onlookers. (Design proposals; no source on how other games draw these.)
11. **Third-person minimum set:** hold pose per class following pitch; body faces aim while aiming or shortly after firing; coarse reload pose with a visible magazine or shell motion and sound; world-model barrel spin on the minigun; near and far gun sounds.
12. **Minigun and vehicles:** hand-carried forces a heavy walk (Halo and Helldivers-style weight) without forcing a view; mounted allows gunner sight view and third person with a visible arc limit. Vanilla takes mount camera distance only from living mounts, so check what vehicle seats get; the muzzle check must ignore the shooter's own vehicle.
