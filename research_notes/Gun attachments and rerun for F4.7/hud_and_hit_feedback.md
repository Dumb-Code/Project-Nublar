# Shooter HUD and hit-feedback UI (F4.7 research, second round)

Date: 2026-12-25. Tags: **[F]** page or source code fetched and read (web pages were condensed by the fetch tool; long source files were read in part); **[S]** search-result summary only, link is the best-matching result, check before relying on exact numbers; **[I]** inference, or recollection from model training that was NOT checked today. No screenshots or game footage were viewed, so visual descriptions come from text sources or are tagged [I]. This file does not repeat `Gun design research for F4.7/game_feel_vfx_audio_hud.md`.

## Q1. What is the standard minimum HUD set, and what does each element cost and buy?

### Takeaway
The minimum is: crosshair (or sight), ammo (magazine/reserve), health, a hit/kill confirm, damage direction, and in matches a kill feed and score. In Minecraft only the gun-specific parts are new, and all are a few sprite or text draws per frame; the expensive item in this area is a picture-in-picture scope, not the HUD.

### Cited Findings

**Crosshair catalogue**
- Vanilla 26.2 draws the crosshair as one 15x15 sprite centred on screen, first person only; the optional attack indicator is a 16x4 bar below it (or on the hotbar) — [F] `Hud.extractCrosshair`, decompiled Minecraft 26.2 `net/minecraft/client/gui/Hud.java` (local cache)
- Halo: reticles are usually a "+", also dots, posts, circles, scales, chevrons; area weapons (rocket launcher) have large ones, tight weapons small — [F] [Halopedia: Reticle](https://www.halopedia.org/Reticle)
- Halo colour states: blue normal, red on enemy, green on ally (since Halo 2); stays blue on an enemy beyond the weapon's range, so it doubles as a range cue; zoom can turn it red on a farther enemy and (Halo 4+) reduces bloom — [F] [Halopedia](https://www.halopedia.org/Reticle)
- Halo charge weapons: the Plasma Pistol reticle shrinks as it charges; Reach adds a smaller inner reticle. Rocket launcher reticle changes on a lockable vehicle — [F] [Halopedia](https://www.halopedia.org/Reticle)
- Halo Infinite disabled red reticles on PC at launch as an anti-cheat measure — [S] [Yahoo](https://www.yahoo.com/lifestyle/halo-infinite-dev-teases-solution-004136126.html)
- Valorant custom crosshair: centre dot (opacity 0-1, thickness 1-6), separate outline toggle, inner/outer lines with optional "firing error" spread, optional fade with firing error — [S] [third-party guide](https://sportskeeda.com/esports/valorant-a-complete-guide-mastering-crosshair-settings)
- Battlefield 6: crosshair and reticle colour, opacity, intensity, thickness with preview; HUD elements toggle, fade or resize — [S] [EA accessibility](https://www.ea.com/games/battlefield/battlefield-6/accessibility)
- Apex: crosshair colour presets plus slider (added after launch) — [S] [Upcomer](https://upcomer.com/apex-legends-improves-colorblind-support-promises-crosshair-customization)
- TACZ (most-used Minecraft gun mod) cancels the vanilla crosshair layer whenever a gun is held and draws its own 16x16 texture (configurable type, default a dot, 90% opacity). It draws none while reloading, in the refit screen, when aim progress > 0.9 (unless the gun pack or Shoulder Surfing forces it), or when the animation state says hide — [F] [TACZ RenderCrosshairEvent](https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/client/event/RenderCrosshairEvent.java)

**Sights, scopes, laser**
- Vanilla already has a 2D scope overlay path: the spyglass overlay (texture plus black surround) drawn when `player.isScoping()` in first person — [F] decompiled 26.2 `Hud.extractCameraOverlays` / `extractSpyglassOverlay`
- Picture-in-picture (3D) scopes render the world a second time; players report large drops (about 25 fps in Squad). Cheaper: lower-resolution scope target, or zoom the already-rendered frame / 2D overlay — [S] [Roblox devforum](https://devforum.roblox.com/t/dual-render-scope-system/226389), [Squad forum](https://steamcommunity.com/app/393380/discussions/6/6824700612953325902), [RSI forum](https://robertsspaceindustries.com/spectrum/community/SC/forum/50259/thread/for-zac-fps-team-now-that-we-seem-to-have-render-t) (anecdotal)
- Real reticle vocabulary: ring-dot (holo, close range), plain dot, ACOG chevron with drop-compensator marks below, BDC hash holdovers, mil-dot (1 mrad per dot, for range estimation) — [S] [OpticsPlanet](https://www.opticsplanet.com/howto/how-to-advanced-reticle-guide.html), [Field & Stream](https://www.fieldandstream.com/outdoor-gear/hunting/optics/scopes-sights/scope-reticles-explained)
- Dead Space tools project laser sights in place of a screen reticle — [S] [Gfinity](https://www.gfinityesports.com/article/the-unsung-hero-of-dead-space-why-diegetic-hud-design-is-crucial-for-ultimate-immersion)
- TACZ exposes laser fade-out (can hurt performance with shaders), a scope lens option marked experimental, and a thermal scope toggle — [F] [TACZ RenderConfig](https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/config/client/RenderConfig.java)

**Ammo and reload HUD**
- TACZ corner HUD, bottom right: gun silhouette icon (39x13), thin vertical divider, magazine count as 3 digits at 1.5x, reserve as 4 digits at 0.8x grey (infinity sign if infinite), 10x10 fire-mode icon, heat bar textures. Magazine number turns red when below 25% of capacity and below 10, or overheat-locked; icon tints red or swaps to an "empty" texture at 0. Inventory ammo is re-counted only every 50 ms — [F] [TACZ GunHudOverlay](https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/client/gui/overlay/GunHudOverlay.java)
- Addons replace that widget: TACZ: Modern Hud (mag/reserve, fire-mode row, all colours/thresholds configurable), TaCZ: Presence (custom ammo counter and alerts) — [S] [Modern Hud](https://www.curseforge.com/minecraft/mc-mods/tacz-modern-hud), [Presence](https://www.curseforge.com/minecraft/mc-mods/tacz-presence)
- Halo Infinite adds an audio ammo cue: firing sound changes progressively as the magazine empties — [S] [support.halowaypoint / related results](https://support.halowaypoint.com/hc/en-us/articles/21338673366548) (weak attribution)

**Weapon selection**
- Peacocke 2018 weapon-display experiment: icon on HUD had fewest wrong-weapon shots (2.12%) and fastest switch (1.01 s); name printed on the gun did worst; no statistically significant main effect — [F] [Peacocke et al.](https://www.yorku.ca/mack/ec2018.html)

**Damage direction, grenades, spectator**
- Common pattern: short red arc(s) around the crosshair pointing to the source; direction alone is vague, so it is paired with other damage cues — [S] [UX analysis](https://medium.com/@jasper.stephenson/a-ux-analysis-of-first-person-shooter-damage-indicators-59ac9d41caf8), [Minecraft damage indicator mod](https://www.modpackindex.com/mod/97788/damage-indicator-fps-style-directional-indicators)
- Grenade indicator failure mode: Apex players report no warning for a grenade right at their feet — [S] [EA forum](https://forums.ea.com/discussions/apex-legends-feedback-en/no-indicator-for-frag-grenades/8613663)
- CS2 kill feed draws per-weapon vector icons plus modifiers (headshot, wallbang, no-scope, through smoke, blind attacker); skins do not change the icon; observers have a command to force or hide the feed — [S] [kill feed generator](https://www.steamanalyst.com/tools/killfeed-generator), [csdb commands](https://csdb.gg/command-category/cs2-hud-commands/page/2)

**Minecraft specifics**
- This mod already registers HUD layers on both loaders (Fabric `HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR / HOTBAR, ...)`, NeoForge `RegisterGuiLayersEvent.registerAbove`) — [F] `fabric/.../ProjectNublarClientFabric.java:168-171`, `neoforge/.../client/NeoForgeClientEvents.java:241-244`
- Vanilla action-bar messages last 60 ticks and there is one slot, so a gun HUD that uses it will fight other mods and servers — [F for the 60-tick timer, `Hud.setOverlayMessage`; I for the conflict]
- Other mods: Superb Warfare has scope crosshairs (release notes mention optimising their rendering) and config via Cloth Config; no usable documentation of its or Point Blank's HUD was found — [S] [Superb Warfare](https://modrinth.com/mod/superb-warfare). TACZ Modern Hud hides itself on Superb Warfare vehicles (HUD mods need explicit interop) — [S] [Modern Hud](https://www.modpackindex.com/mod/202458/tacz-modern-hud)
- A client mod for Hypixel Cops and Crims adds a bottom-left ammo counter, hitmarkers and map/mode text — [S] [Modrinth](https://modrinth.com/project/TQAEVNDk). No source for the server's own HUD layout was found.

### Inferences
| Element | Buys | Render cost (judgment, not measured) |
|---|---|---|
| Crosshair sprite/lines | aim point, spread, range cue | about free (1-5 quads); red-on-target needs one client raycast per tick |
| Mag/reserve text + icon | reload decisions | about free if inventory is counted per tick, not per frame |
| On-gun digits | immersion, central glance | a few emissive quads per visible gun; needs distance LOD for others' guns |
| Hit/kill marker + sound | proof of hit at range | about free |
| Damage arc, grenade marker | survivability | about free |
| Kill feed, score, banners | match readability | cheap text; network events only |
| Floating damage numbers | PvE build feedback | text per hit; grows with miniguns and shotguns, must merge |
| Enemy/target bars over heads | PvE state | cheap per bar, adds up with dozens of dinosaurs; show only for recently affected targets |
| PiP scope | real optic feel | very high; not compatible with a 100 fps floor without heavy limits |
- [I, memory] Per-hero/per-weapon reticles (unchecked today): Overwatch has per-hero reticles (circle for shotguns, dot, bars); Destiny varies by weapon archetype, with arcs for grenade launchers and a ring for shotguns; launchers often show a range ladder. Halo's "distinct reticle per gun" is supported by the Halopedia finding above.

### Gaps
- No source for hold-breath meters or sniper-sway UI, night-vision scope look, rangefinder/zeroing readouts, or Resident Evil 4's laser-only aiming. [I, memory] Usual forms: a short draining lung bar near the reticle with sway pausing while held; night vision as monochrome green, grain and a circular mask.
- No source on weapon wheels (GTA, RDR2, Doom slow-motion wheel), attachment screens, or inspect views; TACZ has a refit screen (seen in code).
- No source on HUD behaviour under Minecraft GUI scale or with named HUD mods.
- Hypixel Blitz/Quakecraft, Mineplex, CubeCraft HUDs: not researched successfully. [I, memory] server minigames without client mods typically put ammo in the held item's stack count or XP level, reload in the XP or durability bar, and hit confirm as a ding sound.

## Q2. How do games make an on-gun ammo counter work, and when does it fail?

### Takeaway
Lab evidence favours a number on the gun over corner HUD options for ammo awareness, but not for health, and it was measured on a flat screen with the gun always in view. It fails when the gun leaves the view (scopes, overlays, third person), when digits are too small, and when others' guns cost draws.

### Cited Findings
- Peacocke, Teather et al. compared bar/number/icons on HUD with number or icons on the gun. Number-on-gun gave about 35% fewer shots after running dry than the worst (icons on HUD; 0.68 shots before reload), 26% faster reload than the same, and was preferred by 70% — [F] [GEM 2015 paper](https://www.csit.carleton.ca/~rteather/pdfs/GEM2015_HUDs.pdf)
- The journal follow-up: number-on-gun best for ammo (rated most helpful by 80%), likely because it is central and needs less glancing — [F] [Entertainment Computing 2018 summary](https://www.yorku.ca/mack/ec2018.html)
- Same study, health: HUD won; a precise number beat bars and icons; players preferred the bar although it performed worse. For weapons, best results came from a redundant HUD icon plus in-world display — [F/S] [ec2018](https://www.yorku.ca/mack/ec2018.html)
- Fagerholt & Lorentzon classify UI by two axes (in the fiction or not, in 3D space or not): diegetic, non-diegetic, spatial, meta. Meta = fiction-justified effects at screen edges — [S] [Chalmers record](https://odr.chalmers.se/items/d5fe6889-4cc6-49c2-ba56-0d759e2f37eb/full)
- Their guideline "Know Your Game": skill-based, competitive games should first support decisions, using non-diegetic and geometric (spatial) elements for unambiguous information; narrative games can lean on diegetic ones, where some ambiguity is acceptable. They also say a fully diegetic UI is not automatically more immersive. Their interviews include players wanting more HUD in multiplayer and as little as possible otherwise, while still needing ammo — [F] [thesis PDF, sections 10.1-10.2 and appendix](https://publications.lib.chalmers.se/records/fulltext/111921.pdf)
- Games with a counter on the weapon are a long list; Halo's assault and battle rifles are the usual example. Pre-release reports said Halo Infinite replaced the pictorial counter with a numeric one — [S] [Giant Bomb concept](https://giantbomb.com/wiki/Concepts/Ammo_Counter_on_Weapon), [ComicBook](https://comicbook.com/gaming/news/halo-infinite-xbox-one-series-x-pc-gun-ammo-reddit)
- A counter that shows nothing useful draws complaints: Halo: Campaign Evolved's Needler has a "pointless ammo counter" (the ammo is already visible as needles) — [S] [OpenCritic news](https://opencritic.com/news/22682/halo-campaign-evolveds-needler-has-a-pointless-ammo-counter-and-fans-really-arent-happy)
- Dead Space puts health on the character's back and ammo in weapon holograms; Metro 2033 shows remaining rounds in the gun model — [S] [Gfinity](https://www.gfinityesports.com/article/the-unsung-hero-of-dead-space-why-diegetic-hud-design-is-crucial-for-ultimate-immersion)

### Inferences
- What makes it work: large 2-digit emissive (full-bright) digits on a face angled to the hip-fire camera; few, high-contrast pixels (Minecraft-style 3x5 or 5x7 digit font); state shown by more than colour (blink at low ammo, "--" when empty); a mechanical readout where it is natural (belt on the minigun, visible dart in the breech, shells in a tube).
- Failure cases: scope overlay or ADS hides the counter face; night vision washes out colour; bright daylight if not full-bright; third person and spectators cannot read it; left-hand main arm mirrors the face; very small GUI-independent pixel size at high FOV. Hence the lead's HUD-plus-gun decision is the redundant design the study's weapon result favours.
- For enmasse performance, only the local player's counter needs live digits; other players' guns can show a static or coarse state.

### Gaps
- No developer talk or post-mortem on on-gun counter readability (Halo, Titanfall, Doom, Half-Life: Alyx) was found. Nothing on Hunt: Showdown chamber checks.
- Only parts of the thesis (guidelines 10.1-10.2, appendix quotes) were read.

## Q3. What are the exact rules of the best-known hit-feedback and active-reload UIs?

### Takeaway
Gears: one press stops a moving marker; wide zone = faster reload, narrow zone = fastest plus about 8% damage on the loaded rounds, miss = jam that is slower than doing nothing. Hit feedback: a short X-shaped marker, colour by what was hit, a different kill cue, and colour-coded numbers by layer (health/shield/crit).

### Cited Findings

**Gears of War active reload**
- E-Day layout: meter near screen centre slightly below the middle, shown during the reload; dark horizontal track; white thin vertical marker with a small triangle under it moving left to right; light grey zone with a thin yellow band at one end. Press reload again in grey, release over yellow = Perfect; stopping in grey only = lesser Active. Yellow position differs by weapon (Lancer Mk1 right end, Gnasher left end). A grey circular icon by the magazine meter and the newly loaded rounds turn yellow on a Perfect and revert when those rounds are fired — [F] [AllThings.How](https://allthings.how/gears-of-war-e-day-how-active-reload-and-perfect-reload-mods-work/)
- Series rules: miss = jam. Wiki timings for the Lancer (seconds): perfect 1.8, active 2.25, normal 3, failed 4.1. The player can still roll and Roadie Run while jammed. Perfect reload damage about +8% on the returned rounds, shown as flashing ammo with a time limit. Consecutive perfects shrink the white zone; a miss, the timer expiring or a weapon switch resets it — [S] [Gears wiki: Active Reload](https://gearsofwar.fandom.com/wiki/Active_Reload)
- A competitive patch halved the Lancer's active-reload fire-rate bonus (20% to 10%) in core modes only, leaving Arcade — [S] [Windows Central](https://windowscentral.com/gears-5-versus-update-addresses-weapon-balance-issues)
- Skipping the press is always safe and only costs the normal time — [S] [Tom's Guide](https://www.tomsguide.com/uk/how-to/gears-5-multiplayer-tips)
- Per-weapon sounds let practised players time it without looking — [S] [NoobFeed](https://www.noobfeed.com/articles/gears-of-war-e-day-use-active-reload)

**Other timed reload, heat and charge UIs**
- Returnal: small white bar below the reticle drains as you fire; at empty the gun overloads briefly; pressing R2 as the marker crosses a coloured zone mid-bar reloads instantly; zone and cooldown differ per weapon — [S] [Twinfinite](https://twinfinite.net/2021/05/returnal-overload-mechanic-explained-what-it-does-how-it-works/)
- Battlefront II: heat fills a bar while firing; stopping the vent in the yellow zone gives a temporary no-overheat bonus, red makes you wait longer; zone width and place differ per blaster — [S] [Twinfinite](https://twinfinite.net/guides/star-wars-battlefront-2-active-reload-how/)
- Deep Rock Galactic minigun: circular gauge on top of the gun itself, green to red; 8 s continuous fire to overheat, 10 s disabled; cools on trigger release (wiki dated Season 05) — [S] [DRG wiki](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun)
- TF2 minigun: 0.87 s spin-up, no jumping or switching and slowed while spun — [S] [TF2 wiki results](https://wiki.tf2.com/wiki/Sasha). [I, memory] stock TF2 shows no heat meter; spin-up is conveyed by sound and barrel motion.

**Hit markers, sounds, numbers**
- Halo 4: four small X lines outside the reticle on damage. Halo 5: they animate outward, green on friendly hits, red arrows on weak spots, red X at centre on kill; a centre dot appears on headshot-capable aim (Halo 4 era, not Halo 5) — [F] [Halopedia](https://www.halopedia.org/Reticle)
- TACZ: four 8x8 corner pieces, 4 px out from centre (configurable), fading over 300 ms; white normally, red on headshot; on a kill they slide a further 4 px outward over the 300 ms. Separate kill-amount and damage counter settings (counter resets after 2000 ms, kill text 3 s) — [F] [RenderCrosshairEvent](https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/client/event/RenderCrosshairEvent.java), [RenderConfig](https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/config/client/RenderConfig.java)
- Fortnite numbers: white = health, blue = shield, yellow = critical/headshot; a shot crossing shield into health shows blue. v9.10 added a combined headshot + shield break sound. One wiki says yellow applies only with no shield, others say otherwise — [S] [GameWith](https://gamewith.net/fortnite/article/show/182), [v9.10 notes](https://www.fortnite.com/patch-notes/v9-10)
- Apex numbers: modes Off / Stacking / Floating / Both (Floating default, hardest to read; stacking = one running total). Gold headshot, shield hits in the shield tier colour (white, blue, purple), red health. Hit marker options Off / X / X with shield icon. Colour-blind presets cover unshielded numbers — [S] [Shacknews](https://shacknews.com/article/110042/how-to-change-damage-numbers-in-apex-legends), [EA accessibility](https://ea.com/able/resources/apex-legends/pc/features)
- Overwatch: GDC 2016 "Play by Sound"; a universal hit "pip" that cuts through the mix and belongs to no hero (reportedly a reversed, processed beer bottle opening, secondhand); optional elimination sounds — [S] [GDC Vault](https://gdcvault.com/play/1023010/Overwatch-The-Elusive-Goal-Play), [PC Gamer](https://www.pcgamer.com/au/overwatchs-hit-sound-effect-is-apparently-powered-by-beer)
- Server owners/players want to disable these: TaCZ Tweaks can turn off head, body and kill sounds and hide hit markers — [S] [TaCZ Tweaks](https://modrinth.com/project/tacz-tweaks)

**Enemy bars in PvE**
- Monster Hunter Wilds shows no monster health or status build-up by default; mods add both, and in one overlay only the quest host can see status build-up (it is host-side data, a networking lesson) — [S] [PC Gamer](https://www.pcgamer.com/au/games/action/i-just-started-playing-monster-hunter-wilds-and-this-monster-health-bar-mod-might-be-the-first-one-i-install/), [Nexus mod 81](https://nexusmods.com/monsterhunterwilds/mods/81)

### Inferences
- Common timing rule: hit marker 100-300 ms, kill cue longer and shaped differently (TACZ 300 ms is a real reference point).
- Active-reload risk/reward only works if the failed time is longer than the normal time and skipping is free (Gears: 4.1 vs 3.0 s, about +37%; perfect about -40%).

### Gaps
- No source for Gears zone widths or press windows in ms, or for E-Day jam behaviour specifically.
- Call of Duty hitmarker/armour-break rules, Destiny and Borderlands number colours, stagger bars (Destiny, Horizon), elemental build-up (Elden Ring, Remnant) and Mass Effect heat: nothing usable found. [I, memory] CoD uses a distinct armour-plate break sound and a red/skull kill marker; Destiny numbers are white, yellow on precision, element-tinted; Elden Ring shows a small fill-bar per status under the screen centre (on the player, not the target).

## Q4. How should a non-lethal sleep/stun meter on a target be shown?

### Takeaway
No shooter precedent with a documented drowsiness gauge was found; the nearest are ARK's torpor bar (ARK shows torpor and, once unconscious, a separate "unconscious" bar) and boss stamina bars fed by tranquilizers. Show a second bar distinct from health, visible only on affected targets, plus animation and sound tells.

### Cited Findings
- ARK: torpidity 50 (on humans; creature thresholds differ) means unconscious; it wakes at 0; decay pauses while more is being applied; dart and arrow effects stack. Once down, an "unconscious" bar falls with torpor and narcotics refill it, alongside a taming bar — [S] [ARK Torpidity](https://ark.wiki.gg/wiki/Torpidity), [Taming](https://ark.wiki.gg/wiki/Taming). The threshold "50" wording is from the summary; treat as unverified.
- ARK screen effects: slight purple overlay while the player's torpidity rises; a later patch added an option to disable the purple flash (a flash-accessibility lesson) — [F] [ARK wiki](https://ark.wiki.gg/wiki/Torpidity)
- A third-party ARK mod (Dino HUD Plus) floats auto-updating health and torpor bars over nearby dinosaurs, with food as third bar when unconscious, which implies demand for over-head bars — [S] [CurseForge](https://www.curseforge.com/ark-survival-ascended/mods/dino-hud-plus)
- Stamina-bar precedent: tranquilizers and stun grenades drain a separate boss stamina bar while bullets drain health — [S] [Giant Bomb](https://giantbomb.com/wiki/Concepts/Stamina_Bar) (game not identified in the summary)
- Monster Hunter Wilds sleep: builds from repeated hits; each later sleep needs more build-up — [S] [Icy Veins](https://www.icy-veins.com/monster-hunter-wilds/sleep)
- Real wildlife immobilisation signs, in order: half-closed eyes and drooping ears, lip licking and slight head sway, then whole-body sway; animals may run a long way before going down — [F] [NYSDEC Chemical Immobilization Quick Guide 2025](https://cwhl.vet.cornell.edu/sites/default/files/2025-06/chem-imm-quickguide_2025.pdf)

### Inferences
- Three layers, cheapest first: (1) behaviour tells (slower walk, head droop, stumble, breathing sound; any new clip is artist work), (2) a small world-space bar over the target only while meter > 0 and only for the shooter/team or anyone holding a dart rifle, (3) a numeric readout on the dart rifle or scope. After sleep, the same bar becomes a wake countdown in another colour and icon.
- Segment the bar by dart thresholds and show "draining" (pulsing) vs "rising"; bigger sizes after resistance should be visible (longer bar or notch).
- The server must sync the meter value; send it only on change to tracking clients.

### Gaps
- Jurassic World Evolution 2 tranquilizer UI: nothing found. [I, memory] it is a management UI with animal status panel; rangers dart from a jeep/helicopter and the animal staggers then falls.
- No source on MH World/Wilds paralysis/stun icons, or Elden Ring/Remnant build-up visuals.

## Q5. What must be switchable for accessibility and for tournament/spectator use?

### Takeaway
Switchable: crosshair shape/colour/outline/dot/size, HUD scale and per-element visibility, hit markers/sounds/damage numbers, flashes and screen overlays. Tournament use needs server-side rules for anything that leaks information (bars, numbers, red crosshair, grenade markers) and a feed of ammo/health/kills for spectators.

### Cited Findings
- Offer a choice of crosshair colours and designs, so players can enlarge it or raise contrast; guideline level Intermediate, Vision — [F] [Game Accessibility Guidelines](https://gameaccessibilityguidelines.com/provide-a-choice-of-cursor-crosshair-colours-designs/)
- Free colour choice (team colours, crosshair) is what colour-blind players most often ask for; offer presets plus custom — [S] [Game Accessibility Guidelines](https://gameaccessibilityguidelines.com/?p=3273)
- XAG 101: let players scale HUD text and icons, icons scaling with text up to 200% of the minimum default — [S] [XAG 101](https://learn.microsoft.com/da-dk/gaming/accessibility/xbox-accessibility-guidelines/101)
- XAG 103: no cue through one sense only; pair symbols with sound or text — [S] [XAG 103](https://learn.microsoft.com/en-gb/gaming/accessibility/xbox-accessibility-guidelines/103)
- XAG 102 lists directional damage indicators among non-text elements that need enough contrast — [S] [XAG 102](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/102)
- TACZ's client config already switches: gun HUD, crosshair type, hit marker start position, kill count and its duration, muzzle smoke, hit particles and their distance, bullet-hole life, first-person tracer, hurt-tilt multiplier, movement FOV effect, interact text, laser fade, gun LOD distance — [F] [RenderConfig](https://raw.githubusercontent.com/MCModderAnchor/TACZ/1.20.1/src/main/java/com/tacz/guns/config/client/RenderConfig.java)
- Apex per-player switches: damage numbers mode, hit marker style, crosshair colour, colour-blind presets — [S] see Q3
- CS2 observers can force or hide the kill feed separately from the HUD — [S] [csdb](https://csdb.gg/command-category/cs2-hud-commands/page/2)
- Flash/shake limits: see the first-round file (XAG 117/118).

### Inferences
- Client only (cosmetic): colours, shape, size, outline, dot, HUD position/scale/opacity, hit and kill sounds, number style, marker style, night-vision tint (green/white/amber), reload bar position.
- Server rules (fairness): damage numbers allowed, target bars allowed, red-on-enemy crosshair, grenade and damage-direction markers, crosshair while aiming for scoped guns, laser visibility to others, active-reload bonus on/off, ADS crosshair forced off.
- Spectator feed: spectated player's gun icon, mag/reserve, heat/reload state, health; kill feed entries with gun icon plus headshot/explosive/dart-sleep modifier; match score and timer (vanilla boss bar and scoreboard sidebar can carry these with no new renderer).

### Gaps
- No tournament HUD rulebook or academic study ranking player preference for HUD minimalism was found beyond Peacocke.

## Proposals for Project Nublar (design suggestions, not sourced facts)

1. **One HUD layer** above the hotbar (existing `HudElementRegistry` / `RegisterGuiLayersEvent` path, like `VehicleHud`): gun icon, `24 / 120`, ammo-type icon, fire mode; heat or dart state only when relevant. Do not use the action bar or XP bar. Offset above health/food so it works at all GUI scales.
2. **Crosshair**: replace the vanilla sprite only while a gun is held (and hide the attack indicator with it). Per class: dot (dart, rifles with sights), 4 ticks spread from real server spread (automatic rifles, minigun), ring sized to pellet cone (shotguns), bracket with drop ladder (grenade launcher, flare, net), AT4 post sight. Hide when aiming through a sight. Presets plus custom colour, outline, dot, size.
3. **On-gun counter**: full-bright 2-digit face on guns whose model has a screen; physical readout elsewhere (no screen invented without the artist). Local player only for live digits. HUD stays as the backup when ADS/scoped/third person.
4. **Scopes**: no picture-in-picture. Holo/dot = textured quad on the sight; ACOG/long/night-vision = 2D overlay like the vanilla spyglass with FOV zoom. Night vision = tint plus vignette, no second render. Optional hold-breath bar under the reticle.
5. **Reload bar**: horizontal, just below the crosshair (Gears position), about 80 GUI px. Marker sweeps once. Grey zone = faster, yellow sliver = fastest plus a small bonus (server toggle, about +8% as Gears), miss = jam about 1.35x normal, no press = normal. Show loaded bonus rounds by colouring the number. Server validates the press time with ping tolerance. Distinct sound per outcome.
6. **Minigun**: heat arc beside the crosshair plus a glow/gauge on the model; spin-up conveyed by barrel and sound; overheat locks with a countdown.
7. **Hit feedback**: 4-tick X, white body, gold headshot, red kill (bigger, moves outward, separate sound), armour = clank and grey shard icon, sleep hit = blue with a "z" shape. Never colour alone. 200-300 ms.
8. **Damage numbers**: off by default; optional PvE/minigame "stacking" one number per target. Merge shotgun pellets and minigun hits into one.
9. **Sleep/stun meter**: thin second bar over the affected dinosaur only, blue with a moon icon (sleep) or yellow bolt (stun), threshold notches, turns into wake countdown; range cap about 48 blocks and a cap on simultaneous bars; also on the dart rifle scope. Droop/sway tells need artist clips before they are planned.
10. **Match HUD**: reuse boss bar (timer/score), scoreboard sidebar, and a small top-right kill feed (max 4 lines, 5 s) with gun icons.
11. **Cost rule**: rebuild HUD strings and ammo counts once per tick, batch sprites, no per-frame inventory scans; measure with many gun holders and dinosaurs before claiming the 100 fps floor.
