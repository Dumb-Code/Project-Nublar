# Gun sound design: how games build it, and a recipe for the 15 guns

Date: 2026-12-26. Nothing was listened to. Nothing was run in game.

How to read the tags:

- A plain link: I opened the page.
- **[S]**: I saw it only in the search tool's summary. I did not open the page.
- **[CODE]**: I read the vanilla 26.2 source (decompiled), or an earlier repo note read the code.
- **Proposal**: my design judgement. It is not a sourced fact.
- **From memory, unverified**: I know it but found no page for it.

## 0. The short answer

A good game gunshot is not one recording. It is a few separate parts, stacked on one start point. The parts are a sharp attack, a body, low end, the gun's mechanism and the tail of the space ([Kilborn template](https://blog.prosoundeffects.com/how-to-sound-design-first-person-shooter-gunshot-sound-effects-with-mark-kilborn), [A Sound Effect, MW 2019](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)). Guns sound different mostly because each one gets different source recordings, a different mechanism and a different tail weight.

### Why the current mockup sounds samey (from the repo, not the web)

`docs/mockups/f4.7/guns/src/sounds/SOURCES.md` lists these stand-ins:

- The M134 round is one AK-47 shot, cut to 0.55 s.
- The flare gun is a revolver shot, slowed.
- The AT4 is a .30-06 rifle, slowed to 0.6.
- The Big Boar is a Mosin rifle, slowed.
- The dart guns, net gun, taser launch, magazine, bolt and lever sounds are made in code (`sound.js`).

So several "special" guns are ordinary rifle or pistol shots at another speed. Speed change does not add a new mechanism, a new body or a new tail. **Proposal**: replace the sources before tuning the mix.

## 1. Anatomy of one shot

| Layer | What it gives | Length | Main range |
|---|---|---|---|
| Transient / crack | Attack, "hit", loudness feel | 5–20 ms | 2–6 kHz |
| Body | Calibre, character | 80–250 ms | 60–200 Hz |
| Mid "blast" | The gun's voice | inside the body | 300 Hz–1.5 kHz |
| Sub / LFE thump | Weight, chest | short | below the body |
| Mechanical | Which machine this is | offset 30–80 ms | high and mid |
| Tail | Size of gun and space | 0.5–4 s | filtered, darker |
| Sweeteners | Signature (ring, hiss, zap) | varies | varies |

The numbers for transient, body, mid, mechanical offset and tail come from one practitioner guide ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)). Treat them as starting points, not as an industry standard.

Facts from better sources:

- MW 2019 shots combine "main transient attack, mechanical sounds, tails, and LFE" ([A Sound Effect](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)).
- Charles Maynes lists a base recording, a mechanism layer, low and high sweeteners and natural ambience ([Game Developer](https://www.gamedeveloper.com/audio/weapons-sound-effects-recording-and-design-for-the-next-generation)).
- Halo Infinite's Skewer has an impact layer (first transient and low thud), a mechanical layer and a synthetic layer, plus environment tails ([Halo Waypoint](https://www.halowaypoint.com/news/inside-infinite-march-2021)).
- Player guns get extra low end for punch. Non-player guns usually get none ([Splice](https://splice.com/blog/design-weapon-sound-video-games/)).
- A strong body with no transient sounds muffled. A sharp transient with no body sounds thin [S] ([Violet Recording](https://violetrecording.com/how-to-design-weapon-sounds/), [cotorano and others](https://bgm.cotorano.com/blog/shooter-weapon-sounds-budget-layer-three/)).

### How many variations

| Source | Number |
|---|---|
| MW 2019 | about 25 sets of elements per weapon, before attachments ([A Sound Effect](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)) |
| MW 2019 recording | about 90 microphones per shot ([Activision](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)) |
| General advice | "dozens of variations" ([Kilborn](https://blog.prosoundeffects.com/how-to-sound-design-first-person-shooter-gunshot-sound-effects-with-mark-kilborn)) |
| Small project advice | 3 transients, 2 bodies, varied tail ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)) |
| Library recording practice | 8–12 single shots per semi-auto gun [S] ([A Sound Effect gun library](https://www.asoundeffect.com/sound-library/guns/)) |

I found no shipped game that publishes a round-robin count per layer.

## 2. What makes guns sound different

- The action is part of the voice. Gas piston, direct impingement and bolt action each got their own sound in MW 2019 ([Activision](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)).
- Dry recordings of the same calibre can sound alike. The team needed a wide set of material to give each gun a signature ([A Sound Effect](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)).
- Stronger guns get stronger reflections ([same](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)).
- Medal of Honor made big guns carry further by boosting tail and early slap, not only volume ([Designing Sound](https://designingsound.org/2011/03/23/exclusive-interview-with-the-audio-team-of-medal-of-honor/)).
- Helldivers 2 got uniqueness mostly from source choice. Fire rate and damage set the weight ([A Sound Effect](https://www.asoundeffect.com/helldivers-2-game-sound-design/)).
- Halo lets slow, heavy weapons be much bigger, because they fire rarely ([Halo Waypoint](https://www.halowaypoint.com/news/inside-infinite-march-2021)).
- A real rifle blast is longer and stronger than a handgun blast [S] ([Routh and Maher](https://fdn.montana.edu/rmaher/publications/routh_maher_aes_0916.pdf)).

**Proposal** for what to change per class:

| Class | Lead layer | Change this | Keep small |
|---|---|---|---|
| Pistol | transient | fast decay, slide click | sub |
| SMG | transient + mech | very short body | tail, sub |
| Rifle 5.56 | crack | bright, mid body, medium tail | sub |
| Battle rifle / DMR 7.62 | body | longer body, longer tail | rattle |
| Shotgun | body + grit | wide noisy blast, pump | crack |
| .50 | sub + tail | longest tail, slap, heavy bolt | nothing |
| Minigun | motor + loop | whine, chain, roar | per-round detail |
| Launcher | whoosh + backblast | hiss, tube ring | mech rattle |

### What makes a shot sound weak

- No low end, often from bad mic placement ([Game Developer](https://www.gamedeveloper.com/audio/weapons-sound-effects-recording-and-design-for-the-next-generation)).
- No space. Without reflections the shot has no signature ([same](https://www.gamedeveloper.com/audio/weapons-sound-effects-recording-and-design-for-the-next-generation)).
- A raw recording at peak level only. It feels short and unsatisfying. Use compression and distortion with care ([same](https://www.gamedeveloper.com/audio/weapons-sound-effects-recording-and-design-for-the-next-generation)).
- Heavy compression on the master. It flattens punch and pumps in rapid fire [S] ([Violet Recording](https://violetrecording.com/how-to-design-weapon-sounds/)).
- A long soft attack, or a compressor with a fast attack that eats the transient ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)).
- Too many layers fighting. Stacked layers turn into mud [S] ([Audiokinetic loudness article](https://www.audiokinetic.com/en/loudness-processing-best-practices-chapter-2-loudness-dynamics-and-how-to-process-them/); the page refused the fetch).

## 3. First person, third person, distance

| Game | What it does |
|---|---|
| MW 2019 | 20 mics just for the player view; separate hip and aim captures ([Activision](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)) |
| Apex | at least four distance layers per gun, plus EQ by distance and by aim direction ([A Sound Effect](https://www.asoundeffect.com/apex-legends-sound/)) |
| Medal of Honor | Near, Mid, Distant, blended at run time; filters move with distance ([Designing Sound](https://designingsound.org/2011/03/23/exclusive-interview-with-the-audio-team-of-medal-of-honor/)) |
| Halo Infinite | third person is made from first person, with less punch and a bit snappier; close, mid, far ([Halo Waypoint](https://www.halowaypoint.com/news/inside-infinite-march-2021)) |
| PUBG | sound travels at 340 m/s, so you see a far shot before you hear it ([PC Gamer](https://www.pcgamer.com/how-gunshot-sounds-work-in-playerunknowns-battlegrounds/)) |
| Hunt: Showdown | shots carry across the map and tell players where others are ([PlayStation Blog](https://blog.playstation.com/2020/02/17/listen-closely-insight-into-the-sound-design-of-hunt-showdown/)) |

- A distant shot is not a quiet close shot. It has less transient, fewer highs and more tail [S] ([Violet Recording](https://violetrecording.com/how-to-design-weapon-sounds/)).

### Tails and environment

- Halo authors separate tails for open field and for narrow, medium and large interiors ([Halo Waypoint](https://www.halowaypoint.com/news/inside-infinite-march-2021)).
- Apex modelled over 16 environments, six of them indoor ([A Sound Effect](https://www.asoundeffect.com/apex-legends-sound/)).
- MW 2019 casts rays and plays reflections at the real hit points ([A Sound Effect](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)). Open land gives a big echo. Tight places sound muffled with less echo ([Activision](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)).
- Medal of Honor shared interior and exterior tail sets across all guns, with pitch changed per gun ([Designing Sound](https://designingsound.org/2011/03/23/exclusive-interview-with-the-audio-team-of-medal-of-honor/)). This is cheap and keeps the world consistent.
- One guide: outdoors, one delayed slap plus sparse filtered repeats; indoors, a dense room of 0.4–0.8 s ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)).

### Crack and thump

- A supersonic bullet makes its own shockwave. The barrel makes the muzzle blast. A listener downrange hears the shockwave first, then the blast [S] ([Maher](https://fdn.montana.edu/rmaher/publications/maher_jaes_1125_782-790.pdf)).
- PUBG plays the crack in a small radius and the whiz in a larger one. Both together mean a very close miss. Subsonic bullets get only the whiz ([PC Gamer](https://www.pcgamer.com/how-gunshot-sounds-work-in-playerunknowns-battlegrounds/); the subsonic point is [S] from the same page).
- Battlefield 6 plays cracks and whiz-bys only for enemy fire ([A Sound Effect](https://www.asoundeffect.com/battlefield-6-game-audio/), via an earlier repo note).

### Suppressed

- A suppressor lowers the muzzle blast. It does not remove the supersonic crack or the action noise ([Wikipedia: Gunshot](https://en.wikipedia.org/wiki/Gunshot)).
- In measurements, the biggest reduction was below about 2000 Hz. Total reduction ranged from 2 to 23 dB ([PMC8588962](https://pmc.ncbi.nlm.nih.gov/articles/PMC8588962)).
- MW 2019 recorded its guns again with suppressors where possible ([A Sound Effect](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)).
- **Proposal**: a suppressed file is its own asset. Less body, short tail, clear action clack. Do not just turn the normal shot down.

## 4. Automatic fire

- Repeating one recording at ten shots a second sounds like a stutter. Use 3–5 attack variants and small pitch changes [S] ([media.io and others](https://www.media.io/audio-effects/rifle-sound-effects.html)).
- A common FMOD pattern is a loop region that picks one of four shots, with random pitch and volume. A mechanism sound plays at start and stop [S] ([ArtStation, H. Maqsood](https://www.artstation.com/artwork/aoDVW2)).
- Cut the body and tail short so each shot ends before the next one. One guide drops the body to about 60% in rapid fire ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)). Play the long tail once, on release. That "last shot tail" step is common practice (from memory, unverified).
- Helldivers 2 made guns less bright the longer they fired, to fight fatigue ([A Sound Effect](https://www.asoundeffect.com/helldivers-2-game-sound-design/)).

### Random ranges actually seen

| Source | Pitch | Volume |
|---|---|---|
| TACZ shots [CODE] | 0.9 plus random 0 to 0.125 | 0.8 (0.6 suppressed) ([SoundPlayManager](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/client/sound/SoundPlayManager.java)) |
| Forum tip | 0.95–1.05 [S] ([itch.io](https://itch.io/t/30552/dynamic-sound-effects)) | not given |

Pitch alone is not enough variety. Vary the files too (from memory, unverified).

### Minigun

- Games split it into spin-up, fire loop and spin-down [S] ([Freesound pack](https://freesound.org/people/TommasoMotteran/packs/46803/)).
- TACZ's minigun files are: wind-up 1.58 s, wind-down 2.25 s, a low-speed whine loop of 1.08 s, and a 0.17 s whine per shot (earlier repo note, `vfx_animation_audio_gap_fill.md`, measured from the jar).
- Superb Warfare adds a `_rotate` sound ([sounds.json](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/generated/resources/assets/superbwarfare/sounds.json), via the same note).
- **Proposal**: motor whine (pitch rises with spin) + roar loop with the rounds baked in + chain and feed rattle + wind-down + one echo tail on stop. Do not play one rifle shot per round.

## 5. Mechanics and handling

- Play reload as steps, each on its animation frame, for example magazine out, magazine in, bolt [S] ([reload-bench](https://github.com/Joonas98/reload-bench)).
- Cancel the pending reload sounds when the player swaps guns [S] ([project PR](https://github.com/JCamberos27/TartarusEngine/pull/1363)).
- TACZ drives most reload audio from animation keyframes [CODE] ([SoundManager.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/sound/SoundManager.java)).
- MW 2019 casings are placed in 3D and sound until they hit the ground ([Activision](https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare)). It also played hammer and striker sounds as their own layer ([A Sound Effect](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)).
- Superb Warfare has three casing sounds: normal, shotgun and .50 (repo note, [sounds.json](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/generated/resources/assets/superbwarfare/sounds.json)).
- Low ammo: some Overwatch guns get a more "clicky" sound on the last shots [S] ([Blizzard forum](https://us.forums.blizzard.com/en/overwatch/t/ashes-low-ammo-audio-cue/642251), player report). Splice also names changes when ammo runs low ([Splice](https://splice.com/blog/design-weapon-sound-video-games/)).
- Mechanical sounds are best recorded with mics on the weapon ([Splice](https://splice.com/blog/design-weapon-sound-video-games/)).

**Proposal**, one list of parts:

| Part | Sounds |
|---|---|
| All guns | draw, stow, aim in, aim out, sprint rattle, dry fire |
| Box magazine | release, mag out, mag in, seat slap, bolt release |
| Pump | pump back, pump forward (two files), one shell insert |
| Lever | lever out, lever in, round through loading gate |
| Single-shot bolt | bolt up, back, one round, forward, down |
| Casings | stone, wood, metal, dirt and grass, water; rifle, shotgun, .50 |

Dry fire is one thin click with no low end. Low-ammo: mix a rising metal "tick" into the last 3–5 shots. Aim sounds are quiet cloth and sling rustle.

## 6. The non-firearms

| Item | What the real thing does | Build it from (proposal) |
|---|---|---|
| Air rifle (Lindstradt) | A spring-piston gun is loud from the spring and piston. A pre-charged (PCP) gun is quiet inside; the noise is at the muzzle and grows with bore. A striker "ping" rings in the air tube [S] ([Pyramyd Air](https://www.pyramydair.com/blog/2006/02/airguns-and-noise), [airgunplanet](https://airgunplanet.com/how-loud-are-airguns)) | hard air "thwack", striker clack, short tube ping, almost no tail |
| CO2 dart rifle (DAN-Inject) | CO2 or blank powered; pressure is adjustable, with a "silent" setting [S] ([reseller](https://www.global.bioweb.co/products/daninject-co2-air-injection-gun-projectors), [Pneu-Dart](https://www.pneudart.com/?p=904)). No neutral loudness figure found | valve click, short soft gas puff, dart whistle for others, dart "thock" on hit |
| Net gun | Some use a CO2 cartridge ([Nixalite, S](https://www.nixalite.com/product/net-zooka-launcher)); some use a blank charge [S] ([Farm Show](https://m.farmshow.com/a_article.php?aid=33870)) | deep hollow "thoomp", net and weights rushing out, cord snap, wrap on target |
| Taser rifle | Probes are launched by compressed nitrogen on wires. Pulses run at 19 a second; a wildlife model has a 29 setting ([Wikipedia](https://en.wikipedia.org/wiki/Taser)) | pop + gas, wire zip, then an arc crackle gated at 19 Hz with random strength, low buzz under it |
| Electric prod | No source found | idle hum, contact snap, short arc, body thud (from memory, unverified) |
| Flare pistol | Single shot, break-loaded, low-pressure cartridge ([Wikipedia](https://en.wikipedia.org/wiki/Flare_gun)) | hammer click, dull hollow "poonk" (not a bullet crack), fizzing burn that follows the flare, distant pop |
| AT4 | Recoilless. Large blast goes out the back. Safety pin, pop-up sight covers, cocking lever, two controls pressed together, tube thrown away ([Wikipedia](https://en.wikipedia.org/wiki/AT4)) | huge crack + rear blast "whump" + rocket whoosh and hiss moving away + long tail; handling foley for each step; hollow tube drop |

Rocket launches are often built as thump, whoosh and long hiss [S] ([Sonniss tag page](https://sonniss.com/sound-effects-tag/rocket-launcher/)).

## 7. The mix

- DICE's HDR audio measures loudness at the listener and scales or culls sounds, so loud events push quiet ones down. It works on loudness values, not on the waveform [S] ([Frostbite slides](https://www.slideshare.net/slideshow/adaptive-mixing-in-frostbite/3128152), [EA article](https://ea.com/frostbite/news/how-hdr-audio-makes-battlefield-bad-company-go-boom); the EA page returned 404).
- Call of Duty players dislike guns that feel weak. Full realism was also refused, because real blast pressure is unpleasant ([A Sound Effect](https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/)).
- Medal of Honor ducked groups of sounds when the player fired, "much like ducking for dialogue". It kept guns punchy by keeping the whole game fairly quiet ([Designing Sound](https://designingsound.org/2011/03/23/exclusive-interview-with-the-audio-team-of-medal-of-honor/)).
- Halo ranks all guns each frame by threat. A gun aimed at you is louder. Sounds are short with sharp attack and fast decay to leave room ([Halo Waypoint](https://www.halowaypoint.com/news/inside-infinite-march-2021)).
- Titanfall 2 also raises guns aimed at the player, by level, EQ and distance ([A Sound Effect](https://www.asoundeffect.com/titanfall-2-sound/)).
- Helldivers 2 lowered overall weapon levels as the mix grew, used Wwise HDR, and even ducks your own gun under your damage sound ([A Sound Effect](https://www.asoundeffect.com/helldivers-2-game-sound-design/)).
- A suggested loudness target for console games is -24 LUFS at home, -18 portable, peaks at -1 dBTP [S] ([Flux docs](https://doc.flux.audio/mira/Metering_Loudness.html), via repo note).

**Proposal** for hit and impact sounds:

- Hit marker: very short (under 100 ms), narrow, about 1.5–4 kHz. It must not sound like part of the gun.
- Head hit and kill: different pitch shapes, not just louder.
- Impacts: by surface, positional, 3–5 variants, quieter than the shot.
- Fly-bys: only for others' shots that pass close.
- Fatigue: limit peaks near 2–5 kHz, keep sub short, darken long automatic fire.
- Own gun on top: keep it at full volume; lower others' guns a little while you fire.

## 8. Minecraft limits

### Vanilla 26.2 [CODE]

From `SoundEngine.play`, `calculatePitch`, `calculateVolume` and `com.mojang.blaze3d.audio.Library`:

| Point | Fact |
|---|---|
| Pitch | clamped to 0.5–2.0 |
| Volume | gain clamped to 0–1, then multiplied by the category slider |
| Volume above 1 | only widens range: `max(volume,1) x attenuation_distance` |
| Falloff | linear, or none; position can be world or listener-relative |
| Pools | total = device mono sources (30 if the query gives none); streaming = sqrt(total), 2–8; static = the rest, 8–255 |
| Full pool | the new sound is dropped; no older sound is stolen |
| Looping | available; ticking sound instances can be updated each tick |
| Filters | the play path sets no low-pass and no reverb |

- The wiki says 255 sounds, 247 for general use ([Minecraft wiki: Sound](https://minecraft.wiki/w/Sound)). This matches a device with 255 sources in the code above.
- A vanilla jar has no filter for distance, so distance dullness must be a **separate file** (inference from the code).
- Some mods add reverb per sound, for example Sound Physics Remastered ([config](https://github.com/henkelmax/sound-physics-remastered/blob/HEAD/common/src/main/java/com/sonicether/soundphysics/config/SoundPhysicsConfig.java), via repo note). Baked long tails may then double with its reverb (inference).

### Files and sounds.json

- Only `.ogg`. Mono files attenuate. Stereo files do not; they always play at the player ([NeoForge docs](https://docs.neoforged.net/docs/resources/client/sounds/)).
- Fields: `name`, `type`, `volume` (1.0), `pitch` (1.0), `weight` (1), `stream` (false), `attenuation_distance` (16), `preload` (false) ([NeoForge docs](https://docs.neoforged.net/docs/resources/client/sounds/), [wiki](https://minecraft.wiki/w/Sounds.json)).
- `volume` and `pitch` are single numbers, not ranges. Variety comes from several weighted entries or from code [CODE] (`SoundEventRegistrationSerializer`, repo note).
- Stream long files. The wiki says only 4 streamed sounds of a type can play at once ([wiki](https://minecraft.wiki/w/Sounds.json)); the code pool allows at most 8 streams in total. **Do not stream gunshots.**
- Conflict: the NeoForge page says ranges above 16 are capped. The 26.2 code above does not cap them. I follow the code.
- `Level.playLocalSound` has a `distanceDelay` option for speed of sound ([NeoForge docs](https://docs.neoforged.net/docs/resources/client/sounds/)).

### What other gun mods do

| Mod | Practice |
|---|---|
| TACZ | **Confirmed**: `shoot`, `shoot_3p`, `silence`, `silence_3p`, `dry_fire`, `draw`, `put_away`, `reload_tactical`, `reload_empty`, `bolt`, `fire_select`, `head_hit`, `flesh_hit`, `kill` and more ([SoundManager.java](https://github.com/MCModderAnchor/TACZ/blob/main/src/main/java/com/tacz/guns/sound/SoundManager.java), via repo note) |
| TACZ reload | **Correction**: not only per-step files. There are whole-reload keys, and most guns cue sounds from animation keyframes (same file) |
| TACZ files | tails baked in: M4A1 3.26 s, M870 4.22 s, minigun 3.82 s, M95 6.0 s; first person stereo, `_3p` mono (repo note, measured from the jar) |
| TACZ range | server sends `_3p` within 64 blocks; loudness is (1 - distance/range) squared with engine falloff off ([repo at b971bad](https://github.com/MCModderAnchor/TACZ/tree/b971bad), `sound/SoundManager` and `client/sound/GunSoundInstance`, via `tacz_design_study.md`) |
| TACZ lesson | several `_3p` files still had casing drops, so others heard them from far away ([issue #835](https://github.com/MCModderAnchor/TACZ/issues/835)) |
| Superb Warfare | `_fire_1p`, `_fire_1p_s`, `_fire_3p`, `_fire_3p_s`, `_far`, `_veryfar`, delayed by distance ([SoundTool.kt](https://github.com/Mercurows/SuperbWarfare/blob/HEAD/src/main/kotlin/com/atsuishio/superbwarfare/tools/SoundTool.kt), via repo note) |

TACZ pack art and sound are CC BY-NC-ND 4.0 per `tacz_design_study.md`. Do not take its files.

## 9. Recipe: one convincing shot

Numbers here are **proposals** unless a link is given.

1. Pick sources. One main recording per gun, a different one for every gun. Prefer a close and a mid perspective of the same shot.
2. Pick an attack: crack from a recording, or a 5–15 ms click under it [S] ([Violet Recording](https://violetrecording.com/how-to-design-weapon-sounds/)).
3. Pick a body from a bigger or slower source. A quick sine drop from 120 to 45 Hz over 150 ms can be the thump ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)).
4. Pick the gun's own mechanism sound.
5. Pick a tail recorded outdoors. Make one indoor tail too.
6. Align at sample level on the first peak. A 1–2 ms move can change the hit ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)). Check for phase cancelling in the low end.
7. Offset the mechanism 20–60 ms after the blast so it can be heard.
8. EQ by role. High-pass the attack near 200 Hz. Low-pass the body. Cut boxiness near 300–500 Hz. High-pass the tail near 150–250 Hz and soften above 8–10 kHz (tail values [S], [Violet](https://violetrecording.com/how-to-design-weapon-sounds/) and others).
9. Saturate or soft-clip the body and mid. Distortion suits gunshots ([Game Developer](https://www.gamedeveloper.com/audio/weapons-sound-effects-recording-and-design-for-the-next-generation)). Harmonics let small speakers hear the low end (from memory, unverified).
10. Glue gently: about 2:1, 10–20 ms attack. Then a limiter that only shaves peaks ([cemtuncer](https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari)).
11. Trim to zero silence at the start. Fade the end.
12. Make 4 variants by swapping the attack and body takes. Add small code pitch (0.96–1.04).
13. Export files:
    - `fire_1p`: full mix, short tail, played at the player.
    - `fire_3p`: mono, less sub, snappier, **no casing**.
    - `fire_far`: mono, dull, mostly tail, delayed by distance.
    - `tail_out`, `tail_in`: shared by gun size.
    - `fire_quiet` where a silencer exists.
    - Mechanism and casing files.
14. Level match by ear against each other at one loudness. Order: AT4 > Boar > shotguns and Marlin > DMR > rifles > flare and net > air and dart.

**Proposal** for Minecraft: bake attack, body, thump and mechanism into one file. Separate plays are not promised to start on the same sample (inference), and each uses a voice. Keep only tail, casing and distance as separate files. Test whether own-shot stereo (not positional) feels wider.

### Starting templates for the 15 guns (all proposals)

| Gun | Attack | Body and low end | Mechanism | Tail (s) | Signature |
|---|---|---|---|---|---|
| DAN-Inject CO2 dart | soft valve tick | small air puff, no sub | small latch | 0.2 | hiss; dart thock |
| Lindstradt air rifle | hard "thwack" | tight mid knock | heavy striker | 0.3 | tube ping, two-tank hiss after |
| CODA net gun | muffled pop | deep hollow thoomp 80–150 Hz | big latch | 0.5 | net flutter, weights, wrap |
| ACU taser rifle | electric snap | gas pop | cartridge clack | 0.3 | wire zip, 19 Hz crackle |
| Electric prod | arc snap | contact thud | trigger | 0.1 | idle hum |
| 25 mm flare pistol | dull hammer | hollow poonk | hinge break, shell | 0.8 | fizz that follows the flare |
| SPAS-12 | wide noisy blast | thick 90–180 Hz | two-part pump; semi: fast clack | 1.5 | heavy steel |
| UTS-15 | blast, brighter edge | thick, shorter | plastic-bodied pump, tube switch click | 1.3 | left/right tube tick |
| M16A2 (burst) | sharp 5.56 crack | lean mid body | buffer spring "sproing" | 1.0 | 3 rounds baked as one file |
| SG 552 | dry hard crack | short, punchy | piston clank | 0.8 | loop-friendly, tail on release |
| Marlin .45-70 | round boom-crack | big 100–200 Hz | lever in two parts | 2.0 | rolling echo |
| Big Boar .50 | hardest crack | longest body, sub drop | huge bolt | 3.5 | far slap echo, distant roll |
| Paratus 7.62 DMR | crisp crack | firm, medium-long | semi bolt, casing | 2.0 | clean outdoor echo |
| M134 | none per round | roar loop, strong 100–300 Hz | motor, chain | 1.5 on stop | spin-up and spin-down whine |
| AT4 | crack-bang | backblast, deep sub | safety, covers, lever | 3.5 | whoosh leaving, hiss, tube drop |

Notes for the list above. The mockup's M16 burst spaces rounds 1.5 ticks apart (`data.js`), and the game plays sounds on ticks or frames, so one baked burst file is the safer way (inference). The calibres are from the lead's list and repo data; the Marlin 1895 as .45-70 is from memory, unverified.

### Order of work (proposal)

1. Choose one real source per gun. No shared sources.
2. Do four test guns first: SPAS-12, M16A2, Big Boar, DAN-Inject. They must be easy to tell apart with eyes shut.
3. Add mechanisms. Then tails. Then distance files.
4. Test in game in a field, a room and at 80 blocks.

Licence note: Sonniss GDC bundle sounds allow commercial game use but not redistribution of the sounds as sounds. A public repo with raw files may count ([licence](https://sonniss.com/gdc-bundle-license/), via repo note). CC0 sources avoid this.

## Not verified

- No sound was heard. No file was tested in Minecraft.
- No GDC talk was read in full. No slides or transcripts for MW 2019, DOOM, Halo, Destiny or Overwatch.
- Nothing usable found for Destiny, DOOM, Escape from Tarkov. Insurgency: Sandstorm's Unreal page returned 403.
- Pages that refused the fetch: Audiokinetic "Valor Mortis" firearms post (403), Audiokinetic loudness article (403), Audiokinetic HDR guide (403), Pyramyd Air (403), TACZ DeepWiki (429), EA HDR article (404). The Ben Minto interview page came back empty. None was retried by another route.
- Round-robin counts per layer and tail-on-release handling in shipped games.
- Frequency ranges and lengths in section 1 rest mainly on one blog.
- Electric prod sound. Real loudness of dart, net and flare guns.
- TACZ wiki was not reached. TACZ facts come from code and jar reads in earlier repo notes.
- The 30 fallback and actual device source count were not measured on a real client.
- Everything marked "Proposal", "inference" or "from memory, unverified".

## Sources

Opened:

- https://blog.activision.com/call-of-duty/2019-07/Modern-Warfare-Initial-Intel-Creating-an-Orchestra-of-Incredible-Audio-Effects-Weapon-Sounds-in-Call-of-Duty-Modern-Warfare
- https://www.asoundeffect.com/call-of-duty-modern-warfare-sound/
- https://www.asoundeffect.com/apex-legends-sound/
- https://www.asoundeffect.com/titanfall-2-sound/
- https://www.asoundeffect.com/helldivers-2-game-sound-design/
- https://blog.prosoundeffects.com/how-to-sound-design-first-person-shooter-gunshot-sound-effects-with-mark-kilborn
- https://www.gamedeveloper.com/audio/weapons-sound-effects-recording-and-design-for-the-next-generation
- https://designingsound.org/2011/03/23/exclusive-interview-with-the-audio-team-of-medal-of-honor/
- https://www.halowaypoint.com/news/inside-infinite-march-2021
- https://blog.playstation.com/2020/02/17/listen-closely-insight-into-the-sound-design-of-hunt-showdown/
- https://www.pcgamer.com/how-gunshot-sounds-work-in-playerunknowns-battlegrounds/
- https://splice.com/blog/design-weapon-sound-video-games/
- https://cemtuncer.co.uk/rehber/silah-sesi-tasarimi-transient-govde-kuyruk-katmanlari
- https://violetrecording.com/how-to-design-weapon-sounds/
- https://pmc.ncbi.nlm.nih.gov/articles/PMC8588962
- https://en.wikipedia.org/wiki/Gunshot
- https://en.wikipedia.org/wiki/Taser
- https://en.wikipedia.org/wiki/Flare_gun
- https://en.wikipedia.org/wiki/AT4
- https://minecraft.wiki/w/Sounds.json
- https://minecraft.wiki/w/Sound
- https://docs.neoforged.net/docs/resources/client/sounds/
- https://github.com/MCModderAnchor/TACZ/issues/835

Seen only in search summaries or earlier repo notes: the links tagged [S] or "via repo note" above.

Repo files used: `vfx_animation_audio_gap_fill.md`, `tacz_design_study.md`, `repo_and_vanilla_code_checks.md` (this folder); `docs/mockups/f4.7/guns/src/sounds/SOURCES.md`, `sound.js`, `data.js`.
