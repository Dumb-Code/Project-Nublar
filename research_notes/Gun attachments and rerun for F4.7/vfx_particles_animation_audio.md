# Gun VFX, particles, animation and audio: sourced fact sheet for F4.7 (rerun)

Research date 2026-12-25. Tags: **[READ]** page or file fetched and extracted (web pages go through an extraction model, so quotes are near-verbatim); **[CODE]** read in the decompiled Minecraft 26.2 client; **[SNIP]** search-result summary only, page not opened; **[INF]** my inference or design suggestion, not a finding. Every number without a source is marked as such.

## Which numeric rules of thumb are actually published, by whom, and what are they?

### Takeaway
Very little is published: flash duration (1-2 frames; Valve's code uses 0.1 s), real-belt tracer spacing (every 5th), flash-safety limits, and a few example constants for trauma shake. No shipped-game numbers were found for recoil angles, FOV kick, hit-stop ms, hitmarker time, effect counts or clip lengths. The hardest numbers found are vanilla Minecraft's own limits.

### Cited Findings

Muzzle flash
- [READ] RealTimeVFX practitioners: in a realistic setting a flash is on screen "1-2 frames max"; their games used billboard particles, never meshes; separate first-person and third-person emitters; one cycles sets of 4 or 8 sequenced textures at random; many games exaggerate flash size; light can be a real light or faked. — [RealTimeVFX thread](https://realtimevfx.com/t/wondering-how-good-muzzle-flashes-are-made/13540)
- [READ] Valve Source SDK 2013: muzzle particle life 0.1 s (0.0001 s in one-frame mode when attached; gunship 0.15 s), random roll 0-360, scale random +/-0.25 around base. — [fx.cpp](https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp)
- [SNIP, hobby engine PR, weak] A 0.015 s flash was freed before its first render at 60 fps or less; raised to 0.045 s. — [PrimeXT PR 71](https://github.com/redplane/PrimeXT/pull/71)
- [SNIP] Suppressed weapons get no dramatic flash (barely visible glow, smoke or a few sparks); some VFX kits give suppressed variants no light. — [film VFX guide](https://mycreativefx.com/blog/muzzle-flash-vfx-realistic-gunfire-effects-for-action-films-production-guide), [UE kit](https://www.fab.com/listings/fb9dafb0-8bf5-4f37-b1bc-b3cc79c7a6b8)
- [READ, earlier round] XAG 118: fail above about 3 flashes/s covering about 20% or more of the screen; saturated red fails at a lower luminance change. — [XAG 118](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118)

Tracers
- [READ] Machine-gun belts usually load a tracer every 5th round; NATO trace is red, Russian and Chinese green; many tracers light only some distance from the muzzle. — [Wikipedia](https://en.wikipedia.org/wiki/Tracer_ammunition)
- [READ] Source SDK tracer quads (NPC and energy weapons, in Hammer units): length 64-128 (width 2.5), 128 (width 2), 128-256 (width 5), 250-500 (width 5-8); life = (distance + length) / speed. — [fx.cpp](https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp)
- [SNIP] Source wiki examples pass tracer speeds of 5000 and 6500 units/s. — [UTIL_Tracer](https://developer.valvesoftware.com/wiki/UTIL_Tracer)
- [SNIP, fan wiki] Battlefield 2 showed tracers only on light machine guns, every 3rd shot. — [TV Tropes](https://tvtropes.org/pmwiki/pmwiki.php/Main/EveryBulletIsATracer)
- [SNIP, mod] A popular tracer mod exposes every-Nth with default 5 and a length slider. — [Workshop](https://steamcommunity.com/sharedfiles/filedetails/?id=3822953581)

Shake, recoil, hit-stop
- [READ] Bevy's implementation of Eiserloh's trauma model: shake = trauma^2; trauma 0-1; decays 0.5/s; +0.4 per hit; max 10 degrees roll and 20 px offset; smooth noise, speed 20. These are example constants of a 2D demo, not Eiserloh's own. — [Bevy source](https://docs.rs/bevy/0.17.3/src/2d_screen_shake/2d_screen_shake.rs.html); talk: [GDC Vault](https://gdcvault.com/play/1023146/Math-for-Game-Programmers-Juicing)
- [SNIP] Nijman, "Art of Screenshake": about 30 tweaks (muzzle flash, first bullet frame drawn as a circle, bigger and faster bullets, knockback, camera kick, hit pause, permanence of shells and bodies). Notes disagree on whether the camera kicks with or against the shot. No numbers in any source opened. — [notes](http://artificials.ch/juice-up-your-game/), [recreation](https://dkliao.itch.io/the-art-of-screenshake-recreation/devlog/451576/quick-breakdown-of-all-the-effects); [READ, no values] [summary](https://crypticcreation.wordpress.com/2017/03/10/the-art-of-screenshake/)
- [SNIP, tool doc, not a shipped game] Example recoil config: 0.6 degree camera kick, spring frequency 10, damping 0.5; heavy weapons recover in 0.4-0.8 s. — [fullscreen.no](https://fullscreen.no/docs/full-body-awareness-controller/held-item-modifiers/)
- [SNIP] Fighting games scale hit-stop with attack strength; Sakurai notes it suits 2D better than 3D. No ms values. — [SSBWiki](https://www.ssbwiki.com/Hitlag), [Source Gaming](https://sourcegaming.info/2015/11/11/thoughts-on-hitstop-sakurais-famitsu-column-vol-490-1/)

Explosions (AT4, grenade launcher)
- [SNIP, low-grade sources, their own tuning defaults] Flash about 0.1 s; fireball flipbook 0.3-0.6 s; 5-10 debris sprites living 0.6-1.0 s; layer starts staggered 0-0.12 s. — [GitHub issue](https://github.com/ramate-io/maybraid/issues/945), [skill doc](https://www.skillsdirectory.com/skills/huytran1120-vfx)
- [SNIP] RealTimeVFX critique: smoke should not outpace the shockwave; smoke should linger 5 s or more where fill rate allows. — [thread](https://realtimevfx.com/t/explosion-effect-help-needed/16021)
- [SNIP] Rocket launchers show a rear backblast (smoke, embers) more than a front flash; flying rocket has motor flame and lingering smoke trail; alpha blend (occluding), not additive, for the rocket. — [forum](https://steamcommunity.com/app/1840/discussions/0/558746745778467055/), [effects doc](https://github.com/vaibhavpandeyvpz/kylr/blob/main/docs/WEAPON_EFFECTS.md), [sprite pack](https://seamproof.itch.io/projectile-arsenal)

Electricity, impacts, blood, minigun
- [SNIP] Standard arc: points along a line, random perpendicular offsets, drawn as segments and regenerated; distant arcs get fewer strands and a lower update rate. No published rate. — [tutorial](https://code.tutsplus.com/how-to-generate-shockingly-good-2d-lightning-effects-in-unity-javascript--cms-22174t), [15 fps preview](https://yal.cc/?p=52), [Roblox module](https://devforum.roblox.com/t/electric-arcs-effect/228413)
- [SNIP] Engines pick impact particle, decal and sound from the surface's physical material, with pooling. — [Impact Designer](https://forums.unrealengine.com/t/plugin-impact-designer-projectile-physics-and-visual-impact-effects/1925744)
- [SNIP] Source: `r_decals` default 2048; per-model decals `r_maxmodeldecal` 50; low-priority decals are evicted first. — [Decal](https://developer.valvesoftware.com/wiki/Decals), [forum, anecdotal](https://steamcommunity.com/app/4000/discussions/1/864973980958187167/)
- [SNIP] Blood: decal appears on landing and darkens with age; directional smear by weapon; some packs use particles instead of decals to save cost; a goreless swap is easiest built alongside the gore version. — [Epic tech blog](https://www.unrealengine.com/en-US/tech-blog/optimizing-blood-and-vfx-systems-in-ue5-for-let-them-come-onslaught), [KYN FX](https://www.moddb.com/games/kyn/news/kyn-news-and-combat-fx-overview)
- [SNIP] Minigun effect set in one commercial pack: spin-up, casing and link stream, tracer, barrel glow, cooldown, per-surface impacts. Deep Rock's minigun fires only at full spin and can spin up or down partially. — [pack](https://forums.unrealengine.com/t/mythforge-games-heavy-weapons-vfx/2861374), [DRG wiki](https://deeprockgalactic.wiki.gg/wiki/%22Lead_Storm%22_Powered_Minigun)

Readability
- [SNIP] Riot: graphics settings should not change what players can read in a fight; hit VFX must match server hits (their case study: head VFX while server recorded body). Headshot VFX was later shrunk so players could track through it. — [Epic/Riot blog](https://www.unrealengine.com/tech-blog/valorant-s-foundation-is-unreal-engine), [hit registration](https://playvalorant.com/en-us/news/dev/the-state-of-hit-registration/), [PC Gamer](https://www.pcgamer.com/heres-how-to-read-valorants-hit-effects-following-the-latest-patch)

Audio
- [READ] MW2019 (audio director Stephen Miller, Activision blog): about 90 microphones, 20 for the player perspective; separate hip and ADS captures; layers include the operating-system mechanics, 3D-audible casings, reverb and slap delay, an ambience layer on every shot, and reflections placed where sound hits surfaces; open spaces boom, tight spaces sound muffled. No suppressor or distance numbers. — [Activision](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)
- [READ] Splice: layers are mechanics, low end, close, far, tail; the shooter gets body + mechanics + tail + sub, others only need close and distant; tail kept separate so it can swap by environment; example export 4 close, 3 mechanics, 4 tail, 2 detail variations plus random pitch and volume; stagger layers by a few ms. — [Splice](https://splice.com/blog/design-weapon-sound-video-games/)
- [SNIP] PUBG: supersonic crack and whiz are separate, the whiz with a larger radius than the crack; suppressors change max distance. — [PC Gamer](https://www.pcgamer.com/how-gunshot-sounds-work-in-playerunknowns-battlegrounds/)
- [SNIP] Hunt: Showdown: all match sounds come from real sources with realistic falloff; louder sounds were made to carry farther; indoor and outdoor shots differ; a later patch reverted a close-range "cinematic" mix because it hurt distance judgment. — [PlayStation Blog](https://blog.playstation.com/?p=221483), [CRYENGINE](https://www.cryengine.com/news/view/cryengine-forge-making-hunt-showdown), [dev notes](https://devtrackers.gg/hunt-showdown/p/58a1f340-dev-insight-audio-design-recap-what-s-new-in-update-2-4)
- [SNIP] DICE HDR audio: loudness judged at the listener, all sources scaled to a moving range; waveform untouched. — [Frostbite slides](https://www.slideshare.net/slideshow/adaptive-mixing-in-frostbite/3128152), [EA](https://ea.com/frostbite/news/how-hdr-audio-makes-battlefield-bad-company-go-boom)
- [SNIP] Minigun audio is split into wind-up, firing loop, wind-down (one mod: 1 s up, 1 s down), plus a barrel spin loop and a one-shot stop. — [mod](https://www.nexusmods.com/newvegas/mods/77723?tab=posts), [EarShot assets](https://github.com/theartemmaps1/EarShotOpenAL/blob/main/README.md)
- [SNIP] Minecraft `sounds.json`: pitch 0.0-2.0 (default 1), weight default 1, `attenuation_distance` default 16, `stream` for long files, positional attenuation needs mono. — [NeoForge docs](https://docs.neoforged.net/docs/resources/client/sounds)

Minecraft 26.2 limits (primary, from code)
- [CODE] `ParticleGroup` caps 16384 particles per group; above 12288 new ones are randomly rejected with rising probability. — `net/minecraft/client/particle/ParticleGroup.java`
- [CODE] `ClientLevel.doAddParticle`: without the limiter override, particles farther than 32 blocks from the camera (distance^2 > 1024) are not created; MINIMAL creates none; DECREASED drops about 1 in 3. `alwaysShow` gives MINIMAL a 1 in 10 chance of DECREASED. — `net/minecraft/client/multiplayer/ClientLevel.java`
- [CODE] Sound channels: total = the device's OpenAL mono sources (30 if not reported); streaming pool = clamp(sqrt(total), 2, 8); static pool = clamp(total - streaming, 8, 255). A full pool returns null and the new sound is **not played** (no voice stealing at that point). — `com/mojang/blaze3d/audio/Library.java`, `net/minecraft/client/sounds/SoundEngine.java`
- [CODE] Audible range = max(volume, 1) x the sound's attenuation distance, linear falloff. — `SoundEngine.play`

Animation
- [READ] TACZ (main Minecraft gun mod) animation files usually define `draw`, `put_away`, `shoot`, `reload_tactical`, `reload_empty`, `inspect`; missing ones are copied from a default set. — [TACZ wiki](https://tacwiki.mcma.club/zh/gunpack/gun/display/02_animation); [SNIP] Lua state machines run tracks for main and state animations. — [state machine](https://tacwiki.mcma.club/zh/gunpack/gun/animation/state_machine_script.html)
- [READ] MW2019 (Mark Grigsby): empty reload adds the rack, tactical reload does not; reloads differ by weapon weight class and are one continuous motion; reload can stay on target in ADS; idle uses small muscle motions, not a ship-deck sway; on look-around the head leads and the gun follows. — [Activision](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Detailing-Advancements-in-Animation-and-Authenticity)
- [SNIP] Destiny (Helsby): characters lower the gun out of view before a grenade throw, which avoided 24 extra clips. — [bungie.org](https://destiny.bungie.org/n/497); talk (not watched): [GDC Vault](https://www.gdcvault.com/play/1022297/The-Art-of-First-Person)
- [SNIP, engine-specific] TF2 modding tutorial: draw is usually about 30 frames at 30 fps; pad the first frames of reload and inspect for online play. — [GameBanana](https://gamebanana.com/tuts/11356)
- [SNIP] Roblox-style procedural recoil uses damped springs on the viewmodel; frame-rate dependence is a common bug, fixed with substeps or an exact spring solution. — [DevForum](https://devforum.roblox.com/t/how-to-incorporate-springs-into-fps-viewmodel/2276084)

Jurassic film references
- [SNIP] Jurassic World InGen "taser rifle": semi-automatic; the muzzle is a compartment holding about 3-4 shock charges, not wired back to the gun; underbarrel laser. — [IMFDB](https://imfdb.org/wiki/Jurassic_World)
- [SNIP] 1993 stun guns were non-functioning props built from Mares spear guns. — [Jurassic Park Wiki](https://jurassicpark.fandom.com/wiki/Stun_Gun)
- [SNIP] 1993 T. rex attack uses pull-tab road flares (Malcolm, Grant). JP3: Grant fires an Orion flare gun (single-shot 12-gauge) that ignites fuel on water; prop has orange grip and black gun. — [Flares](https://jurassicpark.fandom.com/wiki/Flares), [Orion](https://jurassicpark.fandom.com/wiki/Orion_Flare_Gun), [IMFDB JP3](https://imfdb.org/wiki/Jurassic_Park_III)
- [SNIP] JP SPAS-12s (Muldoon, Grant); Grant's jams (stovepipe-like). — [IMFDB](https://www.imfdb.org/wiki/Jurassic_Park_%281993%29)

### Inferences
- [INF] A Hammer unit is about 1.9 cm (my background knowledge, not checked), so the SDK tracers are about 1.2-9.5 m long and 4-15 cm wide, and 5000-6500 units/s is about 95-124 blocks/s.
- [INF] At the 100 fps floor one frame is 10 ms, so "1-2 frames" at 100 fps is 10-20 ms, far shorter than Valve's 0.1 s (written for lower frame rates). Time the flash in milliseconds and guarantee at least one rendered frame.
- [INF] With a 30-source fallback device only 25 static voices exist, and vanilla shares them with dinosaurs and the world. Gun audio needs its own cap: one baked sample per shot (not 3-4 separate layer events), and one loop per automatic or minigun.

### Gaps
- Nijman transcript not obtained (only notes). Eiserloh slides returned HTTP 503 and the archive is blocked.
- No frame-level breakdown of CoD, Battlefield, Destiny, Apex, Overwatch, Halo or CS2 flashes or tracers; no Apex, Halo or CS2 VFX source found at all. No tracer team-colour rule from any developer.
- Riot's "Shaders and Gameplay Clarity" returned HTTP 504; its tracer rules were not read.
- No Escape from Tarkov audio source; no Bungie weapon-audio talk; no Infinity Ward GDC talk found (the blog is the source used).
- No developer numbers for casing lifetime or caps, impact particle counts, blood decal life, arc refresh rate, barrel glow curve.
- No source for net deployment effects, flare burn and smoke values, or the look of Jurassic World's shock hit or prod arc. IMFDB and jurassic-pedia refused fetches (403), so film looks need the artist or user to view footage. SPAS-12 muzzle blast: nothing found.
- No measured ms or count budgets from Teardown, BattleBit, Deep Rock, Vintage Story or any gun mod.

## For each first-round PROPOSED value: sourced, contradicted, or still unsourced?

### Takeaway
Almost all first-round numbers remain unsourced. A few have partial support; three need changing: flash upper bound, the LOD distances versus vanilla's 32-block particle cut, and the voice cap versus vanilla's drop-on-full sound pool.

### Cited Findings
| First-round value | Verdict | Evidence |
|---|---|---|
| Flash 1 client frame to 50 ms (heavy 50-80 ms) | Partly supported; upper bound contested | 1-2 frames [RTVFX](https://realtimevfx.com/t/wondering-how-good-muzzle-flashes-are-made/13540); 0.1 s [Source SDK](https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp). No heavy-weapon number |
| 3-4 flash shapes, random roll | Sourced | 4 or 8 textures [RTVFX](https://realtimevfx.com/t/wondering-how-good-muzzle-flashes-are-made/13540); roll 0-360, scale +/-0.25 [SDK](https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp) |
| 3-4 fire-sound variants | Sourced | 4/3/4/2 per layer [Splice](https://splice.com/blog/design-weapon-sound-video-games/) |
| Pitch +/-5% | Unsourced (randomising is sourced, the amount is not) | [Splice](https://splice.com/blog/design-weapon-sound-video-games/) |
| Kick 1-2 units, 2-4 deg, peak 30-40 ms, settle 100-150 ms; heavy 300-500 ms | Unsourced; heavy settle overlaps one tool doc (0.4-0.8 s) | [fullscreen.no](https://fullscreen.no/docs/full-body-awareness-controller/held-item-modifiers/) |
| Camera punch 0.3-0.8 deg, 60-80% back in 100-200 ms; heavy 2-4 deg | Unsourced (0.6 deg in one tool doc) | same |
| Shake none for rifles; 80-150 ms for explosions | Durations unsourced. Method sourced (trauma^2) | [Bevy](https://docs.rs/bevy/0.17.3/src/2d_screen_shake/2d_screen_shake.rs.html) |
| FOV kick 0-4%, 150 ms | No source exists in what was searched | |
| Tracer every 3rd-5th | Supported | [Wikipedia](https://en.wikipedia.org/wiki/Tracer_ammunition) |
| Tracer 1-3 blocks long | Unsourced; SDK sci-fi tracers span a wider range | [SDK](https://raw.githubusercontent.com/ValveSoftware/source-sdk-2013/master/src/game/client/fx.cpp) |
| Visual speed 80-200 blocks/s | Weakly consistent with Source examples (unit conversion is mine) | [UTIL_Tracer](https://developer.valvesoftware.com/wiki/UTIL_Tracer) |
| 1 shell per shot, life < 1 s, skip past 16 blocks | No source. Screenshake "permanence" argues for longer life | [notes](https://crypticcreation.wordpress.com/2017/03/10/the-art-of-screenshake/) |
| 1-3 smoke puffs | No source | |
| Impacts 4-8 particles (heavy 12-20) | No source | |
| Decal cap 64-128, fade 5-10 s | No source; Source PC default is 2048, so the cap is a performance choice, not a convention | [Decals](https://developer.valvesoftware.com/wiki/Decals) |
| Hitmarker 80-120 ms; kill marker 250-350 ms | No source exists in what was searched | |
| Flinch 100-200 ms | No source | |
| Hit-stop 30-60 ms (80 heavy) | No ms source; only "brief", "a few frames", scales with power | [SSBWiki](https://www.ssbwiki.com/Hitlag) |
| Far sound replaces near past 32-48 blocks | No distance source; separate near and far samples are sourced | [Splice](https://splice.com/blog/design-weapon-sound-video-games/) |
| 300-500 live gun particles | No source. Vanilla allows 16384 per group | [CODE] `ParticleGroup` |
| LOD under 16 / 16-48 / beyond 48 | Contradicts vanilla if drawn as normal particles: nothing beyond 32 blocks | [CODE] `ClientLevel.doAddParticle` |
| 16-24 simultaneous gun voices | No source; risky on a 25-static-voice device | [CODE] `Library` |
| Low ammo at 25% | No source | |
| Rates quantise to 1200/n rpm at 20 tps | Arithmetic, not a finding | |
| Flash limit of 3/s and 20% area | Sourced | [XAG 118](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118) |

### Inferences
- [INF] Tracers beyond 32 blocks need either the limiter override or a custom renderer; the project's "dropped beyond 32 blocks" rule would hide long-range tracers for sniper and minigun fights. That is a design decision to raise with the user.

### Gaps
- All "No source" rows need in-game playtuning; present them as starting guesses.

## What full list of animation clips and sound layers does each of the 15 guns need from the artist?

### Takeaway
The clip vocabulary is sourced (TACZ keys, MW2019 empty vs tactical); the per-gun lists below are my design. No source gives usable clip lengths apart from "draw about 30 frames at 30 fps" in one engine.

### Cited Findings
- [READ] Roster in the art list: CODA Net Gun, SIG SG 552, 25mm Olin Flare Gun, M16A2, InGen ACU Taser Rifle, Franchi SPAS-12, GE M134, DRD Tactical Paratus, Saab Bofors AT4, Park Staff Electric Rod, LAR Grizzly Big Boar, Marlin 1895SBL, UTAS UTS-15, Lindstradt Air Rifle (14, F4.7) plus the DAN-Inject JM dart gun (F4.5). Sounds listed missing; dart shot and hit missing. — `/home/user/Project-Nublar/docs/plan/art-list.md`
- [READ] Base clip names: draw, put_away, shoot, reload_tactical, reload_empty, inspect. — [TACZ wiki](https://tacwiki.mcma.club/zh/gunpack/gun/display/02_animation)

### Inferences
All of this subsection is [INF]. Gun mechanics (feed types) are from my background knowledge; check against the models.

Base clips, **B** = idle, draw, put_away, fire, inspect. ADS in/out, sway, bob, sprint pose, kick and landing dip can be code transforms, so no clip is asked for. Melee and jam clips only if those mechanics ship.

Base sounds, **S** = draw, holster, dry-fire click, shot (close) with 3-4 variants, distant shot, tail (indoor and outdoor), impact.

| Gun | Clips beyond B | Sound layers beyond S |
|---|---|---|
| DAN-Inject dart gun | load single dart, cock or charge | air "pft", valve mechanics, dart whistle, dart thunk on hide, gas charge. No crack, no big tail |
| Lindstradt air rifle | reload (dart/clip), cock | air shot distinct from DAN-Inject, bolt, dart hit |
| CODA Net Gun | reload canister | launcher "whump", net whoosh/unfurl, weight clunks, net wrap on target |
| ACU Taser Rifle | swap charge cartridge, charge-ready | capacitor whine, discharge snap, crackle loop on target, recharge beep, zap tail |
| Electric Rod | swing or jab, idle arm on/off (no reload unless it has a battery) | power on/off, idle hum loop, contact zap, crackle, whiff |
| Olin Flare Gun | break open, eject, insert, close | hammer, hollow pop, flare hiss loop, burn-out fizz, break-open clicks |
| SPAS-12 | pump, semi fire, shell-insert loop (start, insert, end) | pump back and forward, semi action, shell insert, shell drop, heavy sub |
| UTS-15 | pump, tube switch, shell-insert loop | pump, selector click, insert, shell drop |
| M16A2 | burst fire, reload_tactical, reload_empty (charging handle), selector | 3-round burst (one sample or per-shot), mag out/in, charging handle, casings |
| SG 552 | auto fire, reload_tactical, reload_empty | auto loop + loop-end tail (or per-shot), single shot, mag out/in, bolt, casings |
| DRD Paratus | reload_tactical, reload_empty, unfold/assemble draw | heavier semi shot, mag, bolt release, fold clacks |
| Marlin 1895SBL | lever cycle, loading-gate insert loop (start, insert, end) | lever down/up, gate insert, big boom, brass ping |
| Grizzly Big Boar (.50) | bolt cycle / single-load reload | very large shot with sub and long tail, bolt open/close, heavy casing |
| M134 (hand and tripod) | spin-up, firing barrel loop, spin-down, belt/box reload, mount and dismount; hand and tripod may need separate sets | spin-up, spin loop, fire loop, spin-down, stop, brass rain, barrel-cool ticks |
| AT4 | shoulder, arm (safety), fire, discard tube (single use: no reload) | pins and safety clicks, launch blast, backblast roar, rocket motor loop, explosion near and far, debris |
| Underbarrel grenade launcher (attachment) | open, insert, close, fire | "thoomp", breech clicks, grenade bounce, explosion near and far |

Shared, not per gun: suppressed shot (close + distant) for guns that take a silencer; bullet crack and whiz; impacts by surface family (stone, wood, metal, dirt, glass, water, flesh, armoured hide); casing drops (brass, shell); hit, kill and headshot clicks; laser and flashlight toggles; timed-reload success and fail.

- Timed reload: clips should be authored so code can stretch them to the gun's reload time, with a clear "magazine seats" frame.
- Loading-loop guns (SPAS-12, UTS-15, Marlin) need start / insert-one / end so a reload can be interrupted.
- Every sound must be mono for positional playback.

### Gaps
- No sourced frame lengths for reload, fire, ADS, inspect, melee, sprint or jam in any shipped game.
- Point Blank, Unturned, Ultrakill, Krunker and Phantom Forces animation formats or values were not found. TACZ's GitHub tree was not accessible from this session.
- Which guns accept a silencer, and whether the grenade launcher mounts on the M16A2, are project decisions not checked here.

## What effects are cheapest per unit of feel in a blocky game?

### Takeaway
No study or developer measurement ranks this. Judgment: sound, viewmodel and camera transforms, and HUD marks are near free; one-frame billboard flashes and pooled stretched-quad tracers are cheap; smoke, long-lived decals, casings and anything per-pellet are what to cap.

### Cited Findings
- [READ] Shipped-game VFX practitioners used plain billboards for flashes, and light can be faked. — [RealTimeVFX](https://realtimevfx.com/t/wondering-how-good-muzzle-flashes-are-made/13540)
- [SNIP] Distant electric arcs get fewer strands and slower updates. — [module](https://devforum.roblox.com/t/electric-arcs-effect/228413)
- [SNIP] Stains as particles avoid decal-renderer cost. — [KYN / UE pack notes](https://www.moddb.com/games/kyn/news/kyn-news-and-combat-fx-overview), [Epic blog](https://www.unrealengine.com/en-US/tech-blog/optimizing-blood-and-vfx-systems-in-ue5-for-let-them-come-onslaught)
- [CODE] Vanilla already provides the Particles setting, a 32-block cut and a hard per-group cap. — `ClientLevel`, `ParticleGroup`

### Inferences
All [INF], in priority order:
1. Free: baked shot sample with variants; viewmodel kick and camera punch by spring; hit and kill click; hitmarker; target hit tint.
2. Cheap: one billboard flash (random of 4 sprites, random roll, none or tiny when suppressed); tracer every Nth round; 4-8 block-colour impact chips; jagged-line arc regenerated about 15 times a second (rate borrowed from a preview demo, a guess).
3. Cap per shooter and globally: smoke (overdraw), casings (fake: no collision), decals (ring buffer), explosion debris.
4. Minigun and shotguns: one flash and one sound loop per gun whatever the fire rate; draw at most a few pellet impacts per shot.
5. Drop order under load: casings, smoke, decals, far tracers; keep fire sound and hit confirmation.
- Flash safety: keep the world flash small on screen; offer a flash-intensity slider, since automatic fire exceeds 3 per second.

### Gaps
- No measured cost for any of these in Minecraft 26.2. Needs a profiling run with many shooters and dinosaurs before any budget is fixed.
