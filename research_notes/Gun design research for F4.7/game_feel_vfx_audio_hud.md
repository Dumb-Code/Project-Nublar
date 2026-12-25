# Gun game feel: VFX, audio, HUD, netcode and accessibility (for Project Nublar F4.7)

Research date: 2026-12-25. Source tags used below: [DEV] developer-stated, [ACAD] peer-reviewed or academic, [STD] platform guideline, [COMM] community, wiki, press or hobby project. Many claims were read only as search-result summaries, not full pages; those are marked (snippet). Numbers marked "PROPOSED" are my design defaults, not sourced facts.

## What are the concrete numeric rules of thumb (durations, magnitudes, counts)?

### Takeaway
Few primary sources publish millisecond values for gun feedback. The sourced anchors are a real-time response window under 100 ms, muzzle flashes of about 1-3 frames, tracers every 5th round, hit-stop of "a few frames", and no more than about 3 large flashes per second; the per-element timings in the rulebook below are proposed defaults that need playtuning.

### Cited Findings
Response and timing
- [ACAD/book, via review] Swink defines real-time control as the game responding within a correction cycle of under 100 ms (snippet) — [Review of Game Feel](https://lizengland.com/blog/review-game-feel-by-steve-swink/); Swink's term and definition are also the starting point of [Pichlmair and Johansen, game feel survey](https://arxiv.org/pdf/2011.09201)
- [COMM] A full human perceive-decide-act cycle is often quoted as about 240 ms (snippet, attribution not verified) — [PocketGamer.biz](https://www.pocketgamer.biz/best-of-british-stephen-morris-considers-the-split-second-timings-needed-for-intuitive-controls)

The "juice" technique list
- [DEV] Vlambeer's Jan Willem Nijman, "The Art of Screenshake" (2013): about 30 small tweaks to a dull side-scrolling shooter; named examples include shaking the screen opposite to the fire direction — [Game Developer](https://gamedeveloper.com/design/vlambeer-co-founder-shares-advice-on-building-better-action-games)
- [COMM reconstruction, snippet] The talk's steps: animation, lower time-to-kill, higher fire rate, bigger bullets, muzzle flash, faster bullets, less accuracy, impact effects, hit reaction, knockback, permanence, camera lerp, screenshake, player knockback, hit pause, weapon recoil, random explosions — [DK Liao recreation devlog](https://dkliao.itch.io/the-art-of-screenshake-recreation/devlog/451576/quick-breakdown-of-all-the-effects)
- [DEV] Jonasson and Purho, "Juice It or Lose It" (GDC Europe 2012): layer particles, shake, sound and animation onto a simple game (details beyond the listing are secondary) — [GDC Vault](https://gdcvault.com/play/1016487/Juice-It-or-Lose), [summary](https://gamejuice.pages.dev/articles/juice-it-or-lose-it-lessons)
- [ACAD] The survey lists as separate techniques: screen shake (best driven by a chosen easing curve in a meaningful direction rather than random), recoil (push back, or inverse kinematics), one-shot particles, ragdoll, colour flashing, hit stop ("animations pause for a brief moment on impact"), audio feedback, freeze frames ("often just a few frames"), slow motion. Hit stop is local to the objects; freeze frame halts the whole game. It also notes frame rate and physics timestep strongly affect feel — [Pichlmair and Johansen](https://arxiv.org/pdf/2011.09201)

Muzzle flash
- Real flashes last about 1-2 ms for most cartridges, up to about 7 ms for some .30-06 (snippet of a paper citing Burke and Bratlie 2011) — [arXiv 1410.6025](https://arxiv.org/pdf/1410.6025)
- [COMM] A game weapon-FX system default: flash active 0.05 s, 3-frame object life, 120-frame shell life (snippet) — [Range Node docs](https://mataii.github.io/Range-Node-Core-Docs/player/legacy-weapon-fx/)
- [COMM tool doc] Film VFX tooling treats flashes in frames, with 1-5 frame fades, and captures a real flash as a single frame (snippet) — [Sapphire](https://borisfx.com/documentation/sapphire/avx/muzzleflash/), [Maxon Bang](https://maxon.net/en/red-giant/vfx/bang)
- [COMM] A stylized project uses 2-3 frame hard-edged flashes, short tracers and a distinct burst on damageable hits — [hobby repo issue](https://github.com/Neferchipss/anomaly/issues/73)

Tracers
- Machine-gun belts usually load a tracer every 5th round ("four-to-one"); many modern tracers light up only some distance from the muzzle (snippet) — [Wikipedia](https://www.Wikipedia.org/wiki/Tracer_round)
- [COMM, pro player] Valorant tracers are not always in sync with bullets, which misled players who used them to correct spray (snippet) — [ONE Esports](https://www.oneesports.gg/valorant/tenz-turns-off-valorant-bullet-tracers/)

Sound layering
- [COMM sound-design guides, snippet] Gunshots are built from layers: mechanical, body, low end/sub, close detail, far detail, tail. The tail carries distance and space; make several tails (indoor, outdoor, range) — [Splice](https://splice.com/blog/design-weapon-sound-video-games/), [Li Ortega](https://www.liortega.com/post/first-person-shooter-gun-sound-design)
- [DEV interview] Battlefield 1 moved from modelling distance with filters to recording the same event at several distances and crossfading (snippet) — [A Sound Effect](https://www.asoundeffect.com/battlefield-1-sound/)
- [DEV] DICE describes HDR mixing (frequency-based in Battlefield 6) and threat-based mixing (snippet) — [ESA interview](https://www.theesa.com/behind-the-scenes/an-orchestra-of-the-battlefield-inside-the-audio-design-of-battlefield-6-with-mari-saastamoinen-minto/)
- [COMM] Players complain HDR ducking crushes distant rifles and cuts their tails, so aggressive ducking has a cost — [EA forum](https://forums.ea.com/discussions/battlefield-6-general-discussion-en/mid-range-gunfire-collapse--occlusion-mismatch-50%e2%80%9380m/13631537)

Weapon identity, handling, combat loop
- [DEV] Infinity Ward (MW 2019) wanted each gun to differ, with its own animation characteristics, because "all weapons felt the same" elsewhere (secondary relay of a VG247 interview, snippet) — [Alienware Arena](https://na.alienwarearena.com/ucf/show/2071046/boards/gaming-news/News/call-of-duty-modern-warfares-gunplay-will-feel-more-realistic)
- [DEV] Bungie's David Helsby, GDC 2015, "The Art of First Person Animation for Destiny": arms, weapon and camera motion are the most persistent motion in an FPS; the talk covers quality under design constraints without causing motion sickness (listing and write-up only) — [GDC Vault](https://www.gdcvault.com/play/1022297/The-Art-of-First-Person), [Game Anim](https://www.gameanim.com/2017/04/03/art-destinys-first-person-animation/)
- [DEV] Bungie's Jaime Griesemer gave a talk on changing the time between Halo 3 sniper shots from 0.5 s to 0.7 s, evidence that 200 ms of cadence is a design-level change (title only) — [GDC Vault listing](https://gdcvault.com/play/1012211/contactUs)
- [DEV] id's Doom (2016) "push forward combat" (Loudy and Campbell, GDC 2018): fast movement, unique weapons, strong enemy archetypes; enemies are walking health and ammo packs, with a bonus for glory kills — [GDC Vault](https://gdcvault.com/play/1024940/Embracing-Push-Forward-Combat-in), [speaker Q&A](https://gdconf.com/news/speaker-qa-kurt-loudy-jake-campbell-break-combat-philosophy-doom). Glory kills are kept to "hundreds of milliseconds" (snippet) — [PC Gamer](https://www.pcgamer.com/uk/doom-feels-like-bruce-lee-with-a-shotgun-on-a-skateboard-says-id/)

HUD conventions
- [COMM] Common hitmarker colour scheme: white body, gold headshot, red kill; a headshot the player cannot tell from a body hit is one they doubt (developer PRs on hobby projects, snippet) — [example PR](https://github.com/Nghaiz/LTM/pull/604), [ammo/hit feedback issue](https://github.com/VideoGameTips/pvp-game/issues/34)
- [ACAD, bachelor thesis] Hitmarkers are bound to the HUD so hits read even when the scene is busy; Apex uses four white lines around the centre (snippet) — [DiVA thesis](https://www.diva-portal.org/smash/get/diva2:1726755/FULLTEXT02)

Accessibility limits: see the last section.

### Inferences
PROPOSED rulebook for one shot. None of these numbers is sourced unless a finding above says so. t is ms from the local trigger press; all of it is client-side.

| t (ms) | Layer | Rifle default | Scale for heavy | Cheap form |
|---|---|---|---|---|
| 0 | Fire sound (mech + body + sub in one baked sample) | pitch +/-5%, 3-4 variants | more sub, longer | 1 sound event |
| 0 | Muzzle flash | 1 client frame to 50 ms (never a whole-tick loop); 3-4 shapes, random roll | 50-80 ms | 1-2 emissive quads on the viewmodel/world model |
| 0 | Viewmodel kick | back 1-2 px-units, up 2-4 deg, peak at 30-40 ms, settle 100-150 ms, small overshoot | peak 60 ms, settle 300-500 ms | transform only, free |
| 0 | Camera punch (moves aim) | 0.3-0.8 deg pitch, recovers 60-80% in 100-200 ms | 2-4 deg | free |
| 0 | Camera shake (cosmetic, slider) | none for rifles | 80-150 ms, decaying, on explosions and heavy guns only | free |
| 0 | FOV kick | 0-1% | 2-4%, back in 150 ms; obey FOV-effects setting | free |
| 0 | Tracer | every 3rd-5th round (every round for slow guns); stretched billboard 1-3 blocks long; visual speed 80-200 blocks/s so it is visible for at least 2-3 frames; warm yellow/orange, tail fade | longer, thicker | pooled quad, not an entity |
| 0-100 | Shell ejection | 1 per shot, life under 1 s, clink sound on a fraction | | pooled flat quad/cube, skip beyond ~16 blocks |
| after burst | Smoke | 1-3 puffs, only after sustained fire or heavy shot | | 1 pooled billboard |
| on hit | Impact | material-coloured chips (block texture pixels), 4-8 particles, dust, ping/thud per material family | 12-20 | pooled; 1 sound |
| on hit | Decal | small dark quad, cap 64-128, FIFO, fade 5-10 s | scorch | batched quads, no decal projection |
| server confirm | Hitmarker | 4 ticks around crosshair, 80-120 ms, plus short click | | HUD sprite |
| server confirm | Kill marker | red, 250-350 ms, distinct lower "thunk" | | HUD sprite + sound |
| server confirm | Flinch | 100-200 ms additive pose on the target, rate-limited per target; armoured dinos get spark + clank instead | stagger only on heavy | procedural bone offset, no new clip |
| on kill/heavy | Hit-stop | 30-60 ms on the viewmodel and target animation only, never the game clock (multiplayer) | up to 80 ms | free |
| 100-600 | Tail | distance-picked tail; far version replaces near beyond ~32-48 blocks | | 1 sound, voice-capped |

Other PROPOSED rules
- Put the things the player feels (sound, flash, kick) on the input frame; never wait for the server. A Minecraft tick is 50 ms, so a server round trip adds at least one tick before confirm feedback even in singleplayer. Trigger animation from client render time, not tick counters.
- 20 tps quantizes server fire cadence to 1200/n rpm (1200, 600, 400, 300, 240). Rates in between need alternating tick gaps or a client-timed fire with server-side rate validation.
- Recoil should be asymmetric: fast attack (about 1/4 of the cycle), slower eased or spring return. Settle time should be at most the shot interval for automatics, or kick accumulates (which is then the recoil pattern on purpose).
- Weapon identity comes first from sound, cadence and recoil curve, then silhouette of flash and tracer colour. All three are near-zero render cost.
- Ammo: a small HUD number (mag / reserve) as default, plus a diegetic counter only on guns whose art has a screen (Halo AR / Dead Space style). Low ammo at 25% of magazine: number turns amber, last rounds get a higher mechanical click; empty gives a dry click and a "reload" key prompt. Colour must not be the only cue.
- Crosshair: static shape per weapon class (dot for precision, ring for shotgun, four ticks for automatics). Let ticks spread for bloom only if bloom is real; never fake spread.
- Damage numbers: off by default in PvP, optional in PvE/minigames; one accumulating number per target beats one per bullet (less clutter and cost).
- Tracer honesty: draw the tracer along the same ray the server uses, or players will be misled (see Valorant finding).

### Gaps
- No primary developer source was found with numeric values for muzzle flash duration in games, recoil curves, camera punch vs shake magnitudes, FOV kick, hitmarker duration, hit-stop in shooters, decal or particle counts, or shell ejection.
- Swink's book, the Bungie, id, Respawn, Infinity Ward, Naughty Dog and Insomniac talks were not watched; only listings or secondary summaries were available. No Respawn/Titanfall or Naughty Dog gun-feel source was found at all.
- Halo's "30 seconds of fun" quote could not be verified in this research.
- No official Riot source on tracer or hit clarity, or Valve CS recoil/hit registration, was retrieved.

## Which feedback elements give the most feel per unit of render cost?

### Takeaway
No study ranks feel against render cost. Engineering judgment: audio, transforms (kick, punch, flinch) and HUD sprites are effectively free and carry most of the feel; transparent particles, dynamic lights, decals and per-bullet entities are what must be budgeted, especially when many guns fire.

### Cited Findings
- [ACAD] One-shot particle systems are a staple of juice, and some simple particle systems can be faked with textures — [Pichlmair and Johansen](https://arxiv.org/pdf/2011.09201)
- [ACAD] In a 38-person within-subjects study (Breakout, not a shooter), haptic juice improved enjoyment, appeal, immersion and meaning (snippet) — [Waterloo, CHI 2021](https://uwaterloo.ca/haptic-experience-lab/projects/juicy-haptic-design-vibrotactile-embellishments-can-improve)
- [ACAD] Text onomatopoeia combined with particles improved experience without hurting performance; text alone may not (snippet) — [arXiv 2512.13695](https://arxiv.org/html/2512.13695)
- [COMM] A one-mesh, one-additive-shader muzzle flash plus ring is one draw call, lasts about 3 frames, and shrinks/dims when aiming or suppressed (snippet) — [hobby repo PR](https://github.com/Neferchipss/anomaly/pull/132)
- [COMM, mod developers' own claims] Addons for the Minecraft gun mod TaCZ target repeated rendering, animation, attachment, bullet and resource work; one throttles particles under load and budgets muzzle flashes, another hides other players' guns, attachments and tracers in big fights — [TaCZ Performance and Polish](https://www.curseforge.com/minecraft/mc-mods/tacz-performance-polish), [TaCZ:Accel](https://www.modpackindex.com/mod/168969/taczaccel-timeless-and-classics-zero-guns-accelerated)
- [COMM] A Deep Rock Galactic mod removes muzzle flash, smoke and tracers for some weapons, showing players treat them as optional clutter/cost — [mod.io](https://drg.old.mod.io/weapon-flash-remover)

### Inferences
Suggested priority (feel per cost, PROPOSED):
1. Free: fire/impact/kill sounds; viewmodel kick and reload motion transforms; camera punch; hitmarker, kill marker and click; hit-flash tint on the target; enemy knockback/flinch offset.
2. Cheap: one emissive muzzle quad; pooled stretched-quad tracers; 4-8 pooled block-pixel impact chips.
3. Budgeted: smoke (overdraw), shells, decals.
4. Avoid or gate: real dynamic light per flash (Minecraft has none in vanilla; fake it with full-bright quads and an optional one-frame tint on the shooter), per-bullet server entities for fast bullets, translucent full-screen effects, physics shells.

PROPOSED budgets for the 100 FPS floor (10 ms per frame total): a global pool of about 300-500 live gun particles; per shooter cap on tracers/shells; LOD by distance (under 16 blocks full; 16-48 flash + tracer + impact; beyond 48 tracer + far sound only); under load drop shells, smoke, decals first, keep sound and hit feedback; cap simultaneous gun voices (about 16-24) and merge automatic fire into a loop + tail for distant shooters. Use hitscan or a client-simulated visual with server raycast for fast rounds; real entities only for slow visible projectiles (grenades, darts if they should arc and be seen). These budgets must be measured in the mod with dinosaurs on screen.

The mod's existing animation rule (agents do not author new clips) means the flinch/kick layers above are best as procedural offsets; new hand-made clips (reload, equip) are artist work.

### Gaps
- No developer breakdown found for Ultrakill, Deep Rock Galactic, Phantom Forces, Arsenal, Krunker, BattleBit, Unturned or Teardown gun VFX.
- No controlled comparison of hitscan vs entity projectiles in Minecraft mods; no independent benchmark of gun particle cost.
- No study isolating screen shake's effect on player experience was found.

## What do studies say about latency thresholds and aim assist?

### Takeaway
Latency degrades shooting even below 100 ms, mostly for precision weapons, and local (input-to-screen) latency hurts about twice as much as network latency. Bullet magnetism and area cursor are the aim assists that held up best in 3D FPS testing.

### Cited Findings
Latency
- [ACAD, WPI tech report, CS:GO, 42 players] Performance drops up to 15% from 0 to 100 ms network latency; QoE drops about 0.7 of 5 per 100 ms; assault rifle accuracy drops 15% and 2 points/min per 100 ms, shotgun about one third as affected; movement also decreases. Effects may appear from about 10 ms — [Xu, Liu, Claypool 21-08](https://ftp.cs.wpi.edu/pub/techreports/pdf/21-08.pdf)
- [ACAD, 68 players] Local latency has about 2x the impact of network latency. Cutting 100 ms local latency (from a 125 ms baseline) gave +6% accuracy, +3 points/min; cutting 100 ms network latency gave +2% accuracy, +2 points/min — [Liu and Claypool 2021](https://web.cs.wpi.edu/~claypool/papers/csgo-net-local-21/paper.pdf)
- [ACAD, 8 skilled players] 30 ms of latency significantly affects FPS targeting tasks; refresh rate above 60 Hz mattered little once latency was isolated — [Spjut et al. 2019](https://research.nvidia.com/sites/default/files/pubs/2019-11_Latency-of-30/FPS_Tasks_sa2019_AuthorVersion.pdf)
- [ACAD] Fast targets are affected from 50 ms, slower targets tolerate up to 150 ms; players have reported 120-150 ms as the tolerable maximum (related-work summary) — [Tokey et al. 2024](https://web.cs.wpi.edu/~claypool/papers/peeker-fdg-24/paper.pdf)
- [ACAD] Peeker's advantage depends more on the defender's latency than the peeker's, and is smallest when the peeker is near the corner — [Tokey et al. 2024](https://web.cs.wpi.edu/~claypool/papers/peeker-fdg-24/paper.pdf)
- [ACAD] Latency models exist for 3D target selection over 25-100 ms local latency (Fitts-style work) — [Liu and Claypool 2023](https://web.cs.wpi.edu/~claypool/papers/3d-selection-23/paper.pdf)
- [DEV] Valorant: 128-tick servers (7.8125 ms frame), 7.8125 ms interpolation buffer, average peeker's advantage 40-70 ms, target one-way ping under 17.5 ms for 70% of players — [Riot, On Peeker's Advantage](https://playvalorant.com/en-us/news/game-updates/04-on-peeker-s-advantage-ranked); more in [Peeking into VALORANT's Netcode](https://technology.riotgames.com/node/111) and [128-Tick Servers](https://technology.riotgames.com/node/112) (not fetched)

Aim assist
- [ACAD, CHI 2014] Vicencio-Moreira, Mandryk, Gutwin, Bateman, "The Effectiveness (or Lack Thereof) of Aim-Assist Techniques in First-Person Shooter Games": assists that work in a target range lose effect once game elements are added; bullet magnetism and area cursor worked across many situations; sticky targets and gravity did poorly (secondary summaries and thesis contents, numbers not retrieved) — [DOI record](https://www.springermedizin.de/doi/10.1145/2556288.2557308), [thesis](https://core.ac.uk/download/226141414.pdf), [review](https://bisec.metropolitan.ac.rs/wp-content/uploads/2026/04/Rad-19-Aim-Assistance-in-Video-Games.pdf)
- [DEV] Insomniac's Nick Weihs, GDC 2013, "Techniques for Building Aim Assist in Console Shooters": deadzones, camera acceleration, friction, magnetism, centering (listing only) — [GDC Vault](https://gdcvault.com/play/1017942/Techniques-for-Building-Aim-Assist)
- [COMM wiki] Destiny splits assist into bullet magnetism (bends shots) and controller-only reticle friction and reticle magnetism — [Destiny 2 wiki](https://d2.destinygamewiki.com/wiki/Aim_Assistance); Halo similarly, with auto-aim/magnetism — [Halopedia](https://www.halopedia.org/Aim_assist)
- [COMM press] Arc Raiders aim assist grew stronger at higher frame rates, a warning to make assist frame-rate independent — [PC Gamer](https://www.pcgamer.com/games/third-person-shooter/arc-raiders-overpowered-aim-assist-gets-stronger-at-high-frame-rates-and-i-feel-like-im-cheating-when-i-use-it)

### Inferences
- For 20-tps Minecraft: the server only samples positions every 50 ms and clients interpolate other entities over several ticks, so what a player sees lags the server by far more than in Valorant. Server-side rewind (lag compensation) or client-reported hit with server validation is needed for guns to feel fair in PvP. Verify vanilla 26.2 interpolation in code before designing; I did not check it.
- A small server-side "bullet thickness" (ray inflated by a few tenths of a block, larger for PvE dinosaurs than PvP) is the cheapest magnetism equivalent for mouse players and helps hide latency. Controller friction is only relevant with controller mods; skip.
- Forgiving guns (spread/area weapons, slower projectiles with big radius) are more latency-tolerant than precise hitscan, supporting their use for casual minigames.

### Gaps
- No study found that tests time-to-kill against perceived fairness.
- No tick-rate-specific accuracy study, especially near 20 Hz.
- No quantitative crosshair-type or hitmarker readability study.
- The original Claypool "Latency and Player Actions" (2006) per-genre threshold was not retrieved — [report link](https://ftp.cs.wpi.edu/pub/techreports/pdf/06-13.pdf)

## What accessibility limits apply (shake, flash)?

### Takeaway
Keep bright or saturated-red changes to about 3 per second or under roughly 20% of the screen, and make shake, bob, sway, blur and FOV effects adjustable or off. Automatic-fire muzzle flashes exceed 3 Hz, so their screen area and brightness must stay small.

### Cited Findings
- [STD] XAG 118: a flash is a luminance change of 10% or more with the darker state below 0.8; failure when flashes exceed about 3 per second and cover about 20% or more of the screen; long-running lower-intensity flashing can also fail — [XAG 118](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118) (archived page; current copy on [docs.xbox.com](https://docs.xbox.com/build/game-principles/accessibility/xag-deep-dives/xag-118-photosensitivity))
- [STD] Red flashes (saturated red R/(R+G+B) >= 0.8) fail on a lower change, same 3 Hz and 20% area — same source
- [STD] High-contrast band patterns over about 20% of the screen also fail — same source
- [STD] XAG 117: avoid camera shake, bob, motion blur or let players turn them off; avoid weapon sway/bob unless core; provide FOV adjustment. Halo Infinite gives 0-100% sliders for screen shake, radial blur, full-screen effects and speed lines; Cyberpunk 2077 has an additive camera motion setting — [XAG 117](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/117)

### Inferences
- Client settings (PROPOSED): shake 0-100%, camera recoil visual 0-100% (aim recoil is gameplay and stays server-consistent), FOV kick follows vanilla FOV effects, flash intensity 0-100%, hit-stop off, damage numbers on/off, hitmarker colours configurable, kill confirmation always has both shape and sound.
- Damage vignette and explosion flashes are the riskiest elements (large area, red): use an edge vignette under 20% area, fade rather than strobe, and rate-limit to under 3 per second.
- Server owners running tournaments will want cosmetic settings to stay client-side so they cannot affect balance.

### Gaps
- No numeric safe limit for screen-shake amplitude or frequency was found in any guideline or study.
- The guidelines give no muzzle-flash-specific exemption or threshold; a tool check (e.g. Harding FPA) would be needed to prove compliance.
