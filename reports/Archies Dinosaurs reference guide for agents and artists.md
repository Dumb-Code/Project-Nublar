# Archie's Dinosaurs reference guide for agents and artists

## 1. How to use this guide
- This guide shows how Archie's Dinosaurs 1.0.8 and Astemir Re-Lib 1.2.988 make their effects, motion, sounds, screens and behaviour. Compare your own work with it.
- It is reference only. Where Project Nublar's plan gives a value, the plan's value wins. Nothing here is copied into the mod.
- Scope: effect sprites, animation timing, behaviour, sound files and code, camera shake, interface, item and block art. Creature body models and body textures are out of scope.
- Each line names its source file and line from the research notes. "(seen)" marks a vision-model impression. `Pn` means line n of `14a_all_particles.csv`.
- Detail is in `research_notes/Archies Dinosaurs and Astemir Re-Lib/`: notes 14 (effects), 15 (animation), 16 (AI), 17 (sound, interface, world), 11 to 13 (vision), 09 (gait, camera shake).
- Measurement files in that folder: `sprite_measurements.csv` is `14b_sprite_measurements.csv`, the effect `measure.py` is `14d_measure_vfx.py`, `work/feel/measured.txt` is `17a_measured.txt`, and `work/feel/measure.py` is `17b_measure_feel.py`.
- Checked: the source reads were compared with the mod's files on a sample (smoke, ring, leaves, tail slash and stars sprites, five particle files, the sound format, six cited code lines). All matched.

## 2. Visual effects
### 2a. Effects the player sees
Counts are births per event for an emitter that runs to the end. Size is the full billboard width at scale 1. Speed is blocks per second. `measure.py:35-60`, `ParticleMesh.java:17`

| Effect | When it fires | Particles | Life | Size (blocks) | How they move | Colour, fade, sprite | Source |
|---|---|---|---|---|---|---|---|
| Footstep dust | Each walk contact. Sculksaur at 0 and 1 s | 2 to 6 per contact | 0.5 to 1 s | 0.8 to 1 | Outward 2.5 to 5 from a rim, rise 1, drag 1.5 to 6 | Grey to white, alpha 77 or 120 to 0, `smoke` 9 frames, blend | `SculksaurEffects.java:45-47`, `ChorusoatlEffects.java:46-56`, P6,61,96 |
| Run dust | Each run contact. Sculksaur at 0 and 0.44 s | 25 to 26 per footfall. Adult Lushsaur 50 to 51 | 0.5 to 1 s | 1 | Outward 5, rise 1, drag 1.5 | Grey to white, alpha 120 to 0, `smoke` 9, blend | `SculksaurEffects.java:48-50,122-135`, `LushsaurEffects.java:76-91`, P40-42,61-62,90-91 |
| Impact puff | Chorusoatl bite at 1.2 s, adult landing at 0.2 s | 10 to 20 | 0.5 to 1 s | 0.8 to 1 | Outward 10 to 20 from a 0.5 to 1 rim, drag 4 to 6 | Grey to white, alpha 77 to 0, `smoke` 9, blend | `ChorusoatlEffects.java:33-36`, `TherimossEffects.java:43-54`, P4-5,99-100 |
| Ground chips | Run contact, takeoff, beak strike | 15 per Sculksaur run contact. 6 per foot at takeoff. 30 on a beak strike | 2 to 3 s | 0.075 to 0.15 | Thrown at 4 to 24, fall 24, drag 3, bounce 0.2 | Floor block's own sprite, quarter crop, full alpha, world light, cutout | `SculksaurEffects.java:122-135`, `ChorusoatlEffects.java:25-31`, `TherimossEffects.java:49-54`, P6-7,90,100 |
| Heavy impact | Adult Lushsaur tail stomp at 0.88 s | 100 at once | 1 to 2 s | 0.075 to 0.15 | Ring round the impact at 12 to 15, fall 15, drag 1 | Ground crop, full alpha, cutout | `LushsaurClient.java:125-129`, `LushsaurEffects.java:29-45`, P43-44 |
| Surface splash | Coralosaur swim at 0.0417 s, only at open water above | 831 on the adult, then 180 drops at 0.0833 s | 0.5 to 3 s | Mist 0.84 to 1. Drops 0.168 to 0.2, shrink to 0 | Mist drifts 5. Drops thrown 15, fall 20, drag 3 | Pale blue and white. Mist alpha 110 to 0. `smoke_2` 9 and atlas crops | `CoralosaurEffects.java:55-66,75-87`, P29-32 |
| Bubbles | Coralosaur sleep at 0 s | 72 adult, 18 baby | 2 to 15 s | 0, peak up to 0.354, then 0 | Rise 2 to 5, side wobble, drag 3, end in air | Pale blue to white, alpha 130 to 250, `bubble` single image, additive | `CoralosaurEffects.java:15-19,38-43,55-69`, P22-28 |
| Drips | Obsidiceratops drink at 2.6667 s and 6.5417 s | 4 per key | 0.5 to 1.5 s | 0.08 | Start at rest, fall 24, drag 4, bounce 0.2 | Red to orange, alpha 209 to 255, `glow_pixel` crop, additive | `ObsidiceratopsEffects.java:34-37,46-49`, P56-59 |
| Nose steam | Obsidiceratops horn hit at 0.875 s, run and charge at 0.125 s | 8 to 10 over both nostrils | 0.5 to 1 s | 0.4 | Forward 2, scatter 0.5, drag 1 | Light grey to darker grey, alpha 120 to 0, `smoke` 9, blend | `ObsidiceratopsEffects.java:27-33,82-93`, P55 |
| Plant bits | Lushsaur eat at 0.28 s. Therimoss eat at 1.8333 and 2.4167 s | 6 per jaw key | 1.5 to 2 s | 0.222 to 0.3 | Out 0 to 0.2, fall 7, spin up to 60°/s | Yellow-green or dark green, one of 4 `leaves` cells, cutout | `LushsaurEffects.java:69-70,80-91`, `TherimossEffects.java:40-42`, P42,45,101 |
| Roar spray | Lushsaur roar at 0.58 s, from the jaw | 23 | 0.5 to 1 s | 0.59 by 0.24, to 0.24 square | Thrown 3 to 18, fall 35, drag 3, faces travel, ends on contact | Icy cyan to blue, alpha 110 to 36 to 0, `pixel`, blend | `LushsaurEffects.java:66-68`, P47 |
| Roar rings | Lushsaur roar at 0.625 s, from the head | 12 | 0.5 s | 0.4 grows to 3.91 | Forward 6, no drag, faces its travel axis | White, alpha 71 to 13 to 0 by 81% of life, `sculk_raptor` 7, additive | `LushsaurEffects.java:66-68`, P48 |
| Scream rings | Adult Chorusoatl scream at 1.16 s | 36 rings and 152 per spray file, 340 in all | 0.5 s | 2.4 grows to 13.98 | Forward 15, no drag | Lilac to magenta, alpha 255 to 0 by 82% of life, `ring` 7, additive | `ChorusoatlEffects.java:37-45`, P8-11 |
| Claw slash | Therimoss claws at 0.5, 0.875 and 1.1667 s | 1 per stroke | 0.2 s | 3 by 3 | None. The image itself grows and breaks up | White, full alpha, `claw` 8 per row, blend | `TherimossEffects.java:45-48`, P97-98 |
| Tail arc | Sculksaur tail attack at 0.33 s | 1 | 0.5 s | Width 14.08 to 10.32 to 8, height 8 | Rides on the tail, flat | Fixed teal, alpha 0.66, `tail_slash` 10, additive | `SculksaurEffects.java:51-52`, P76 |
| Projectile trail | Chorusoatl spit, each even tick | Up to 9 per new trail emitter | 0.3 to 0.5 s | 1 to 0.56 | Stays in place | White to violet to magenta, alpha 255 to 201 to 0, `end_dust` 12, additive | `ChorusoatlSpitEntity.java:39-55`, P12-15 |
| Projectile impact | Sculkraptor spit removed. Therimoss block hits | 1 flash and 8 flecks. Therimoss 30 chips | Flash 0.4 s. Flecks 0.7 to 0.8 s. Chips 0.5 to 1.5 s | Flash 1. Flecks 0.3. Chips 0.075 to 0.15 | Flecks 2 to 5, fall 12. Chips 12, fall 30 | White flash `projectile_impact` 5 additive. Flecks `sculk_charge` 7 cutout | `SculkraptorSpitEntity.java:76-85`, `TherimossProjectileEntity.java:90-105`, P66-67,104 |
| Sleep Zs | Lushsaur rest at 0 s, at the head | 4 | 1 to 2 s | 0.48 to 0.792 to 0.24 | Drift 1 up and to one side, rise 1 | Grey to white, alpha 255 to 0, `z`, blend | `LushsaurEffects.java:34-36`, P46 |
| Death | Sculksaur death from 1.92 to 4.32 s | 20 puffs, 610 flecks, 183, then 100 chips | Puffs 0.5 to 1 s. Flecks 0.3 to 2 s | Puffs 1. Flecks 0.3 | Puffs outward 5 to 20. Flecks fall 10 | Grey alpha 120 to 0 `smoke` 9. Flecks `sculk_charge` 4 cutout | `SculksaurEffects.java:80-94`, P26,77-81 |
| Ambient flies | Therimoss idle at 0 s, at the head | 9 per firing | 2 to 4 s | 0.2 | Random 1, sine and cosine wobble, drag 4, follow the head | Dark grey `#333333` to `#4A4A4A`, `flies` 3 frames at 12 fps | `TherimossEffects.java:25-26`, P102 |
| Ambient ore glow | Amber ore display tick | 5 | 0.5 to 2 s | 0.0345 to 0 | Inward 0 to 1, curling, drag 6 | Red to orange to grey to clear, `glow_pixel`, additive | `AmberOre.java:20-24`, P2 |

### 2b. How one event is layered
- A running foot leaves a soft cloud above a sharp spray. Smoke sits on `foot_left` at `[-14,6,11]`, chips on `foot_left2` at `[-14,2,11]`. `sculksaur.astemirmodel:locators[foot_left,foot_left2,foot_right,foot_right2]`
- The same footfall also plays the step sound and a ground-only pitch shake. `SculksaurEffects.java:48-50,122-135`, `ShakeUtil.java:10-30`
- A walk has fewer layers than a run. Sculksaur adds the chip layer only when it changes gait. `SculksaurEffects.java:45-50`
- Chips take the floor block's own sprite. Smoke keeps its own grey. `AnimationEvent.java:268-293`, `ClientParticleEmitter.java:454-469,569-576`, P90-91
- A roar reaches the mouth first, then the air. Lushsaur spray starts at 0.58 s and rings at 0.625 s. `LushsaurEffects.java:66-68`
- The spray falls and dies on contact. The rings keep moving and widen. `LushsaurEffects.java:66-68`, P47-48
- Chorusoatl uses a longer lead. It draws dust inward at 0 s, shakes at 0.9 s, then fires three layers at 1.16 s. `ChorusoatlEffects.java:37-45`
- Age changes the layers. Baby Lushsaur stomp gets shake radius 8 only. The adult gets radius 15 and 100 chips. `LushsaurEffects.java:37-45,80-91`
- A big attack has a particle fallback. With post-processing off, the Sculksaur blast draws a jaw ring instead of distortion. `SculksaurEffects.java:151-168`, P73
- One sprite serves two sizes. The Therimoss claw item fires the creature's slash files at scale 0.5. `TherimossClawsItem.java:100-108`
- A steady effect needs a rate and a live cap. The Sculksaur walk asks for 100 per second but holds only 5 live puffs. P96, `EmitterSpawnRateSteadyComponent.java:24-36`
- World emitters stop drawing beyond 96 blocks from the camera. The server sends effects within 90 blocks. `ClientParticleEmitter.java:220-257,297-306`, `FabricServerNetworkPlatformHelper.java:30-35`

### 2c. Effect sprites
| Family | Files | Measured traits | Source |
|---|---|---|---|
| Small pixel strips | `smoke`, `smoke_2`, `sculk_charge`, `sculk_charge_pop`, `projectile_impact`, `sonic_explosion`, `pixel`, `flies`, `leaves` | Cells 8 to 50 px. Hard alpha (only 0 and 255). 1 to 8 colours | `sprite_measurements.csv:6,9,12-13,17-18,22-24` |
| Large soft canvases | `box`, `glow_pixel`, `light_2`, `bubble` | Canvas 104 to 256 px. 25 to 203 alpha levels | `sprite_measurements.csv:2-3,7,10` |

| Sprite | Cells on the sheet | Frames played | Source |
|---|---|---|---|
| `smoke` | 10, each 16×16 | 9 | `sprite_measurements.csv:22`, P6 |
| `ring` | 9, each 66×66 | 7, starting at the third cell | `sprite_measurements.csv:14`, P8 |
| `sonic_explosion` | 16, each 32×32 | First 8. The big mark in cell 9 never plays | `sprite_measurements.csv:24`, P72 |
| `stars`, `sculk_raptor` | 6 | 7 requested | `sprite_measurements.csv:19,25`, P48,106 |
| `claw` | 8 by 2 rows, 32×32 | 8 per row, one row per stroke | `sprite_measurements.csv:4`, P97-98 |
| `tail_slash` | 10, each 128×128 | 10 | `sprite_measurements.csv:26`, P76 |
| `sculk_tentacles_1` | 22, each 160×160 | 22 | `sprite_measurements.csv:20` |

Worked example, `smoke.png`. The visible pixels per 16×16 cell run 56, 104, 151, 94, 60, 29, 14, 2, 0, 0. `sprite_measurements.csv:22`

- The puff grows for three frames, peaks at frame 3, then breaks apart. Let your smoke gain area first, then thin out. `sprite_measurements.csv:22-23`
- The last two cells are empty. A flipbook should end on nothing, not on a hard cut. `sprite_measurements.csv:22`
- Playback uses `floor((age / lifetime) × (frames − 1))`. The last declared cell gets no visible tick. `ParticleAppearanceBillboardComponent.java:53-70,116-137`
- Paint coverage and billboard size are separate. Only 292 pixels of the 128×128 glow image carry alpha. `sprite_measurements.csv:7`
- Choose the flipbook by UV start, step and frame count. The PNG size alone gives the wrong smoke, scream and sonic sequences. P6,8,72
- Build a cloud from overlapping, uneven, pixel-stepped lobes. End the burst as single square specks (seen). sprite `smoke.png`, `smoke_2.png`
- Make a ring pulse read by thinning its outline frame by frame (seen). sprite `ring_4.png`
- Surround a small white square with a broad soft halo for a glow (seen). sprite `glow_pixel.png`
- Use dark teal for the body of a charge and brighter cyan for a small highlight (seen). sprite `sculk_charge.png`
- Open a solid orb into a ring, then remove pieces of the ring (seen). sprite `sculk_charge_pop.png`
- Use a random-input tint for variety between drops. Use an age-input tint when one drop must fade. P47,53,56, `ParticleTintComponent.java:139-168`

### 2d. Other visual feedback
| What the player sees | Values | Source |
|---|---|---|
| Hit tint | Red overlay while `hurtTime > 0`. No white flash. The OptiFine bridge sets red RGBA (1, 0, 0, 0.6) | `OverlayComponent.java:9-11`, `OptifineOverlayBridge.java:21-31` |
| Sculksaur idle glow | Alpha `0.45 + 0.35 cos(t × 0.06)`, range 0.10 to 0.80, t in entity ticks | `SculksaurClient.java:170-196` |
| Sculksaur roar glow | From 0.7 to 4.7 s. Rise cubic-out over the first 15%, hold, fall sine-in over the last 20%. Ripple `0.85 + 0.15 sin(t × 1.2)` | `SculksaurClient.java:170-196` |
| Lava state crossfade | Old layer fades by `1 − progress`, progress +0.05 per tick. 20-tick linear crossfade. Layer light 12 | `ObsidiceratopsEntity.java:192-200,276-279,579-582`, `TweenFloat.java:14-34,49-65` |
| Boss blast | Point light RGB (0, 0.5, 0.5), intensity 20, radius 20, 40 ticks. Shockwave radius 20, thickness 3.5, force 0.8, 40 ticks | `SculksaurEffects.java:68-69,151-168`, `Shockwave.java:36-41` |
| Glowing egg | Shell layers at light 10, emissive layer at 15 with bloom. 1 in 4 chance of a particle every 20 ticks | `DinoEggClient.java:39-54`, `BlockEntityObsidiceratopsEgg.java:21-33` |
| Taming | 7 vanilla particles, Gaussian velocity × 0.02 | `PetComponent.java:162-173` |

### 2e. How effects read in the scene (seen)
- A big shockwave starts as a compact bright flash, then its rim expands fast (seen). video frames 2 to 5
- A dark centre keeps the attacker visible through a huge ring (seen). video frames 3 to 5
- Several spaced rings make a screech read as a repeating wave (seen). video frames 6 to 7
- Violet rings blend into dark purple scenery (seen). video frame 6
- Brown debris squares stand out against green and cyan, but vanish on grass (seen). video frames 9 to 10
- A bright burst centre with a few detached motes shows direction (seen). video frames 11 to 12
- Oversized teal rings hide the small attacker at the moment it attacks (seen). video frame 14
- Hollow blue bubble rims read, but contrast drops against blue water (seen). video frames 15 to 16
- Cyan glow patches locate a dark creature at night but hide its outline (seen). video frame 18
- A state change on broad body areas reads at a glance (seen). video frames 19 to 20
- No footstep dust was visible in three walking frames on grass and dark ground (seen). video frames 17, 21, 22
- A hit tint could not be told apart from scene colour and shader bloom (seen). video frames 23 to 24

### 2f. How films and other games show three liquids (seen in footage)
Frames from public clips, described by a vision model. Each line names the clip by its YouTube id and time. Detail: notes 18a to 18c (footage notes) and 19 (frame descriptions). What Project Nublar decided from them is in the plan (D500 to D505).

| Liquid | Source | What it looks like (seen) |
|---|---|---|
| Venom spit | Jurassic Park (1993), `Lp1hoY3hdk0` 01:26 to 01:37 | Black, thick, glossy. The jacket hit crosses the close-up in about 0.13 s as a fanning spray. The victim then lifts it off as long sticky strands. The face hit is an uneven black patch within one film frame |
| Venom spit | ARK: Survival Ascended, `1TibCugiX_w` 00:42.8 to 00:43.5 | One green burst that splits into ragged stretched streaks and flecks. Mostly gone after about 0.6 s |
| Venom spit | ARK: Survival Evolved, `uCtsCf9OlSw` 00:09 to 00:19 | The victim's view blurs and turns dark green from the edges inward for about 10 s |
| Venom spit | Spitting cobra, slow motion, `_2EWKJQoNy8` 00:48.9 to 00:49.4 | Two hair-thin, nearly straight streams from the front of the upper jaw. Gone while the mouth is still open |
| Venom spit | Minecraft llama, `Pq3_KcNjkM0` 00:07.8 to 00:08.9 | Opaque white squares. Large pieces fly past, small ones stay near the head |
| Water after a drink | Prehistoric Planet, Tarbosaurus, `15fSl7S4JZI` 01:28.7 to 01:31.3 | As the head lifts, a fringe of 3 to 5 thin strands hangs from the front of the lower jaw, strongest at the tip. It becomes separate threads, then faint traces. About 2 s in all. Small ripples where it lands |
| Water after a drink | Jurassic World Evolution 3, T. rex, `BkFKNhFmFh8` 02:12 | Thin vertical streaks fall from several points along the underside of the muzzle into the water. The trail clears over about 2.5 s |
| Water after a drink | Jurassic World Evolution 2, Triceratops, `OCA44Z5AuGo` 00:01 to 00:02 | A few faint pale specks fall below the beak for about 1 s. Too faint to be sure |
| Water after a drink | A real chick, slow motion | One thin thread from the beak tip that detaches as a single drop in about 0.13 s |
| Roar | Walking with Dinosaurs (1999), `RkdtmFdKlNE` 00:10.9 | The T. rex roars at the camera and pale streaks run down the picture, as spit on the lens. Low picture quality |
| Breath | Bull elk calling in cold air, `7rE1BCpbcno` 00:18.4 | A thin wisp that grows to about one head length. See-through at its edges. Fades over several seconds. A new puff about every 2 s |
| Roar | Minecraft Warden, `3Vl7OT6qa68` 00:56.2 | Cyan rings that break into crescents. The pulse lasts about 0.47 s |

- Most sources agree that a spit is a short burst that breaks into streaks and flecks. What lasts is the residue on the target (seen). clips `Lp1hoY3hdk0`, `1TibCugiX_w`
- No source shows venom as one clean round ball in the air (seen). same clips
- Water leaves the mouth as several thin strands at once, of uneven length, that stop within about 2 to 2.5 s. No source shows a long tail of single slow drips (seen). clips `15fSl7S4JZI`, `BkFKNhFmFh8`
- No sampled clip shows saliva flying in a roar: not the Jurassic films, Jurassic World Evolution 2 or 3, Monster Hunter World or King Kong (2005). Roar saliva has no footage reference. note 18b
- No spit projectile could be confirmed in any Jurassic World Evolution game. note 18a

### 2g. Check in your own work
- A mouth effect that starts at a bone pivot or a jaw tip looks wrong. Start it inside the mouth, between the jaws. Project Nublar's first mock-up made this mistake (plan D500).
- A terrain emitter with no block state draws nothing. Obsidiceratops scrape, Coralosaur wake, Sculksaur roar opening and the 7.76 s spawn key lose their chips. `ClientParticleEmitter.java:125-128,220-227,569-576`
- The Coralosaur ripple child never spawns. The library skips the expiry event, and collision calls a different event. P31-33, `ComponentType.java:25-46`
- A missing locator drops the whole emitter. Baby Coralosaur sleep goes from four emitters to one. `AnimationEvent.java:255-265`, `CoralosaurEffects.java:38-43`
- Lushsaur asks for `moss` on both ages, but the baby locator is `baby_moss`. `LushsaurEffects.java:80-91`, `lushsaur_baby.astemirmodel:locators`
- The Coralosaur camouflage bubble key sits on a `down` clip that does not exist. `CoralosaurClient.java:138-143`, `CoralosaurEffects.java:70-71`
- Some UV windows cross the PNG edge. The tail arc's first UV starts one cell before the image. P76, `sprite_measurements.csv:5,19-20,25-26`
- A strip that asks for more frames than it has cells shows wrong pixels. `stars` and `sculk_raptor` ask 7 of 6. P48,106

## 3. Animation
### 3a. Attack timing
"Before" is the share of the clip before the hit. "After" is the share after the last hit. Ticks are 1/20 s. Source for all rows: `15_guide_source_animation.md` section F, with the files below.

| Creature · attack | Hit tick | Clip (s) | Before / after | Source |
|---|---:|---:|---|---|
| Lushsaur · headbutt | 10 | 0.75 | 66.7% / 33.3% | `LushsaurEntity.java:149-157` |
| Lushsaur · bite | 8 | 0.7917 | 50.5% / 49.5% | `LushsaurEntity.java:158-165` |
| Lushsaur · tail stomp | 18 | 1.25 | 72.0% / 28.0% | `LushsaurEntity.java:175-201` |
| Lushsaur · tail swing | 20 | 1.9583 | 51.1% / 48.9% | `LushsaurEntity.java:166-174` |
| Therimoss · triple claw | 11, 20, 27 | 2 | 27.5% / 32.5% | `TherimossActions.java:96-100` |
| Therimoss · beak | 35 | 3.5 | 50.0% / 50.0% | `TherimossActions.java:103-108` |
| Therimoss · throw release | 34 | 2.75 | 61.8% / 38.2% | `TherimossActions.java:128-147` |
| Coralosaur · grab | 13 | 2.25 | 28.9% / 71.1% | `CoralosaurEntity.java:457-470` |
| Coralosaur · bite | 20 | 3 | 33.3% / 66.7% | `CoralosaurEntity.java:534-541` |
| Obsidiceratops · horn | 10 | 2.625 | 19.0% / 81.0% | `ObsidiceratopsEntity.java:243-250` |
| Obsidiceratops · tail | 20 | 3.2917 | 30.4% / 69.6% | `ObsidiceratopsEntity.java:251-258` |
| Chorusoatl · bite | 14 | 1.52 | 46.1% / 53.9% | `ChorusoatlEntity.java:133-141` |
| Chorusoatl · hit | 22 | 2.8 | 39.3% / 60.7% | `ChorusoatlEntity.java:142-146` |
| Chorusoatl · spit release | 16 | 1.68 | 47.6% / 52.4% | `ChorusoatlEntity.java:147-179` |
| Chorusoatl · flying bite | 16 | 1.56 | 51.3% / 48.7% | `ChorusoatlEntity.java:180-188` |
| Chorusoatl · scream push | 23 to 90 | 5.56 | 20.7% / 19.1% | `ChorusoatlEntity.java:111-132` |
| Sculkraptor · bite | 15 | 1.25 | 60.0% / 40.0% | `SculkraptorEntity.java:169-177` |
| Sculkraptor · spit release | 30 | 2.1667 | 69.2% / 30.8% | `SculkraptorEntity.java:160-168` |
| Sculksaur · running bite | 8 | 1.2 (action 0.5) | 33.3% / 66.7% | `SculksaurEntity.java:265-272` |
| Sculksaur · standing bite | 8 | 1.375 | 29.1% / 70.9% | `SculksaurEntity.java:282-290` |
| Sculksaur · tail | 18 | 2.28 | 39.5% / 60.5% | `SculksaurEntity.java:273-281` |
| Sculksaur · sonic wave | 100 to 115 | 7.76 | 64.4% / 25.9% | `SculksaurEntity.java:224-264` |
| Archie · attack | 17 | 2 | 42.5% / 57.5% | `ArchieEntity.java:261-266` |

- The sound starts with the action, before the hit. Chorusoatl spit sounds at tick 5 and releases at tick 16. `ChorusoatlEntity.java:147-156`
- These numbers are authored timing. They are not time to contact with a moving target. `ActionState.java:44-52,122-135,377-380`

### 3b. Blend times and fades
| What changes | Time | Source |
|---|---|---|
| Walk to run, land creatures | 0.2 s. Archie 0.3 s | `LushsaurClient.java:170-179`, `ArchieClient.java:84-93` |
| Flap to glide, Chorusoatl | 1 s | `ChorusoatlClient.java:157-167` |
| Action fade in, median of 64 actions | 0.2 s. Most common 0.2 s (35 actions) | `ActionState.java:129-145` and species entity files |
| Action fade out, median | 0.5 s. Most common 0.6 s (15 actions) | Same |
| Back to no action ("empty" state) | Mostly 0.5 s. Sculkraptor 0.2 s | `LushsaurClient.java:150-165`, `SculkraptorClient.java:76-84` |
| Death states, Chorusoatl | 0.1 s | `ChorusoatlClient.java:104-109` |
| Action weight easing | Sine-in on entry, sine-out on exit: Lushsaur, Obsidiceratops, Sculkraptor, Sculksaur. Therimoss reverses them. Chorusoatl uses sine-in-out. Coralosaur and Archie are linear | `LushsaurClient.java:106-181`, `TherimossClient.java:133-217`, `ChorusoatlClient.java:82-121`, `AnimatorModule.java:23-27` |

- All state changes use linear easing. The sine curves shape only the action weights. `StateMachineNode.java:55-71,98-127`
- An interrupted fade copies the last visible pose and fades from that snapshot. `TransitionNode.java:35-69`

### 3c. The shared layer stack
Every layer overrides the one below on the bones it keys. No creature uses an additive clip layer. `LayerNode.java:46-60,76-88,119-125`

1. Idle at the base. `LushsaurClient.java:168-181`
2. Gait above idle, weighted by walk weight: walk, run or charge. `LushsaurClient.java:168-181`
3. Quick actions (bite, roar, eat). Weight is the sum of those actions. `LushsaurClient.java:150-165`
4. Body states and big actions (death, rest, bury, tail attacks). `LushsaurClient.java:119-147`
5. Procedural modifiers on top: head look, turn roll, tail chain, visibility. `LushsaurClient.java:82-93,184-214`

Worked example, Lushsaur: `idle → walk/run/charge → head actions → rest/burial/tail/death → head and visibility modifiers`. `LushsaurClient.java:106-181`

- A hit can play while the legs keep walking. Obsidiceratops blends a standing hit and a moving hit from one action clock. `ObsidiceratopsClient.java:154-178`
- The moving hit keys only upper bones and leaves the legs to the gait. `obsidiceratops.astemirmodel → animations[attack1_move].bones`
- A blink can live under everything. Chorusoatl's blink shows wherever the upper pose leaves the eyes alone. `ChorusoatlClient.java:110-122`

### 3d. Matching feet to ground speed
- The gait clock advances by the distance the animal really moved, not by its speed setting. `EntityLocomotion.java:52-77,80-121`
- Walk phase adds at most 0.02 per tick. Run phase adds speed × 0.02 / max speed. The clip multiplier scales both. `EntityLocomotion.java:106-118,223-230`
- Turning on the spot also moves the feet. Backward travel runs the cycle backward. `EntityLocomotion.java:63-76,97-111`
- Run is chosen at smoothed speed 0.20 or more. Sculksaur uses 0.30. `EntityLocomotion.java:266-288`, `SculksaurEntity.java:503-504`

Walk at 0.10 blocks per tick. Run at the species phase cap. From note 09 section 6.

| Creature | Walk cycle s / stride blocks | Run cycle s / stride blocks | Source |
|---|---|---|---|
| Archie | 0.714 / 1.429 | 0.417 / 2.000 | `ArchieEntity.java:103,271-272` |
| Lushsaur | 1.429 / 2.857 | 0.476 / 2.286 | `LushsaurEntity.java:108,247-248` |
| Therimoss adult | 1.250 / 2.500 | 0.750 / 3.600 | `TherimossEntity.java:102,204-205` |
| Therimoss baby | 1.354 / 2.708 | 0.750 / 3.600 | `therimoss_baby.astemirmodel:50` |
| Obsidiceratops adult | 1.518 / 3.036 | 0.521 / 2.500 | `ObsidiceratopsEntity.java:89,167-168` |
| Obsidiceratops baby | 1.518 / 3.036 | 0.417 / 2.000 | `obsidiceratops_baby.astemirmodel:48` |
| Sculkraptor | 0.595 / 1.190 | 0.417 / 2.000 | `SculkraptorEntity.java:97,277-278` |
| Sculksaur | 1.371 / 2.743 | 0.667 / 5.333 | `SculksaurEntity.java:130,503-504` |
| Chorusoatl (ground) | 1.371 / 2.743 | No run clip | `ChorusoatlEntity.java:79,488-489` |
| Coralosaur swim, adult / baby | 2.143 / 4.286 and 1.429 / 2.857 | No run clip | `CoralosaurEntity.java:136,724-725` |

### 3e. Procedural motion
| Motion | Values | Source |
|---|---|---|
| Head look, standard | 10° per tick, damping 0.1, yaw ±45°, pitch ±65° | `Modifier.java:192-220` |
| Body yaw follow | 0.3 for all dinosaurs | `LushsaurClient.java:184-214` |
| Turn roll (limit°, intensity, chase) | Lushsaur and Sculksaur (15, 0.8, 0.2). Obsidiceratops (20, 1.3, 0.3). Sculkraptor (15, 1.2, 0.3) | `LushsaurClient.java:184-214`, `ObsidiceratopsClient.java:87-98`, `SculkraptorClient.java:50-74` |
| Tail chain, standard | Stiffness 0.15, damping 0.8, gravity −0.03, turn inertia 0.4 | `PhysicsModule.java:66-83,112-146` |
| Hanging prop chain (Lushsaur mace) | Stiffness 0.03, damping 0.97, gravity −0.08 | `LushsaurClient.java:184-214` |
| Body control before render | Head yaw 35°, 15 stable ticks, 10° change, follow 0.07. Sculkraptor 45°, 15, 20°, 0.13 | `SmoothBodyControl.java:19-27,34-74` |
| Flight lean, Chorusoatl | Roll `clamp(−2.5 × yaw change, ±60°)`, pitch from climb angle, chase 0.05 | `ChorusoatlEntity.java:274-303` |
| Foot planting, Sculksaur only | 5 rays per leg, 2.5 blocks down from +1.25. Offset clamped to ±1 block, chase 0.25 per tick. No body pitch | `LegSolverModule.java:16-40,59-89,138-180` |
| Breathing | Body scale ±1% over 2 s (Therimoss). Obsidiceratops X/Z +0.25%, Y −0.5% | `TherimossClient.java:220-229`, `obsidiceratops.astemirmodel → animations[idle].bones.body.scale` |

### 3f. Idle variety
- Lushsaur offsets its eyebrow keys against its breathing inside one idle clip. `lushsaur.astemirmodel → animations[idle].bones.{body,Eyebrows}`
- Therimoss closes its eyelids once inside the 4 s idle, at 2.1667 s. `therimoss.astemirmodel → animations[idle].bones.eyelids`
- Chorusoatl runs a 2.48 s blink loop under a 1.92 s idle, so they drift apart. `ChorusoatlClient.java:110-121`
- Behaviour adds rare idle actions. Chorusoatl shakes at chance 0.25, cooldown 300 ticks. Lushsaur buries at 0.33, cooldown 800. `ChorusoatlAI.java:85,113-115`, `LushsaurAI.java:43-44,83,114-121`
- A failed roll still restarts the timer. `GoalRandomAction.java:19-57`
- Chorusoatl glides when `age % 240 > 140`, without a random clip. `ChorusoatlEntity.java:274-303`

### 3g. Rules
- Keep the gameplay clock and the clip length as two numbers. Record both. `SculksaurEntity.java:265-272`
- Write down hit, release, sound and particle times one by one. `ChorusoatlEntity.java:147-156`
- For multi-hit attacks, measure wind-up to the first hit and recovery from the last. `TherimossActions.java:96-100`
- Put locomotion under any action the animal can do while moving. `ObsidiceratopsClient.java:168-178`
- Set move lock and turn lock apart. Lushsaur can turn during its roar. `LushsaurEntity.java:456-478`
- Make state priority explicit. Archie's attack wins over hurt. Sculksaur's spawn wins over death. `ArchieClient.java:68-72`, `SculksaurClient.java:91-105`
- Put foot sounds on phase markers and check the gate on each marker. `AnimationEventTrack.java:75-111`
- Give secondary motion its own weight or clock. Sculksaur can restart its tendrils over another action. `SculksaurEntity.java:304-306`
- Send the current action tick to late joiners so they start mid-clip. `SyncedActionHolder.java:25-35`, `AstemirLibClient.java:186-205`

### 3h. Check in your own work
- Sculksaur's running bite hits at 80% of its 0.5 s action but 33% of its 1.2 s clip. `SculksaurEntity.java:265-272`
- Coralosaur camouflage asks for clip `down`. Both models only have `camo`, so nothing plays. `CoralosaurClient.java:137-143`
- Baby Obsidiceratops has no tail clip, but its AI can still pick the tail attack. `ObsidiceratopsClient.java:131-133`, `ObsidiceratopsAI.java:30-33,43`
- Therimoss asks for tail bone `tail1`. Neither model has it, so the chain skips it. `TherimossClient.java:223-229`
- Baby Coralosaur names its head `_head`, so the head-look rule misses it. `CoralosaurClient.java:127-131`
- A Java event track replaces every embedded marker on that clip, sounds included. `ClipNode.java:34-46`
- Sculkraptor walk step sounds only when run weight is above 0.5, so a plain walk is silent. `SculkraptorEffects.java:21-22,36-44`
- The Sculksaur blast's last visual burst is at 4.68 s. Damage starts at 5 s. `SculksaurEffects.java:68-70,151-169`, `SculksaurEntity.java:236-252`

## 4. Behaviour (AI)
### 4a. Design patterns
- Give warning, approach and contact separate times. The player reads an Obsidiceratops charge before the horn can hit. `GoalChargeMeleeAttack.java:107-138,147-176`
- Set pick distance and damage reach apart. Say if each uses centres, horizontal box gaps or 3D box gaps. `GoalActionMeleeAttack.java:106-111`, `EntityUtils.java:32-38,73-80,121-131`
- Put the hit frame in the action callback. The approach can stop without moving the impact. `LushsaurEntity.java:149-171`
- Write down which clock each cooldown uses: world ticks, selector ticks or entry checks. `GoalActionSelector.java:73-78`
- Pair a pack alarm with a cue. Chorusoatl pushes during its scream and recruits on one beat. `ChorusoatlEntity.java:111-127,567-578`
- Give flight an exit after contact. Retreat lasts 40 to 80 ticks, 10 to 25 blocks away, 5 to 15 up. `GoalFlyMeleeAttack.java:107-152`
- Use separate start and stop distances for following. Raptor owner-follow starts at 5 and stops at 2. `SculkraptorFollowOwner.java:57-81`
- A player order wins over wandering. Walking, investigating and sniffing all check the order slot. `CustomMoveSink.java:44-59`
- Let posture change the response. Lushsaur flees an upright player, ignores a sneaking one and buries for a raider. `LushsaurAI.java:45-55,96-97`
- Start a resource task at a higher bar than you stop it. Therimoss starts eating at 20 blocks and stops below 15. `GoalTherimossEatPile.java:71-78,168-179`
- Check wall contact at the centre and both shoulders before a climb. `ClimbController.java:126-141,275-315`
- Record who an expanding shockwave already hit. `SculksaurEntity.java:224-252`

### 4b. How a move is picked and lands
- The draw is weighted. A weight of 0.8 is not an 80% chance. `GoalActionSelector.java:24-68`
- Range filters use both ends and allow baby bands. `WrappedAction.java:15-20,47-58`
- Ground melee tests entry at most once every 20 world ticks. `GoalActionMeleeAttack.java:45-98`
- Base melee reach is 2 blocks. Chorusoatl, Obsidiceratops, Sculksaur and Archie use 3. `AbstractComplexMob.java:272-278`, `SculksaurEntity.java:640-641`
- A sweep cone with cosine −0.75 covers about 138.6° each side. Cosine 0.5 covers 60° each side. `EntityUtils.java:141-160,203-212`
- Baby damage is one third. Knockback is not reduced. `EntityUtils.java:99-118`

| Move | Weight | Pick range adult / baby | Reach or area | Cooldown | Hit tick | Source |
|---|---|---|---|---|---:|---|
| Lushsaur headbutt | 0.4 | 0 to 5 / 2 | Direct, breaks blocks radius 3 | 60 / 0, also charge finisher | 10 | `LushsaurAI.java:37-39,57-69`, `LushsaurEntity.java:149-155` |
| Lushsaur bite | 0.4 | 0 to 5 / 2 | Direct | 60 / 0 | 8 | `LushsaurEntity.java:158-164` |
| Lushsaur tail swing | 0.8 | 0 to 7 / 4 | Sweep 4 / 2, cosine −0.75 | 60 / 0 | 20 | `LushsaurEntity.java:166-174` |
| Lushsaur tail stomp | 0.6 | 0 to 7 / 3 | All-round sweep 6 / 3, Dazed 60 | 60 / 0 | 18 | `LushsaurEntity.java:175-201` |
| Lushsaur charge | Triggered | Centre distance 6 or more | Warn 46 ticks, run up to 140, speed 2.5 | 100 ticks since last stop | Finisher | `GoalChargeMeleeAttack.java:32-90`, `LushsaurAI.java:57-68` |
| Sculksaur standing bite | Roll 0.5 or less | Visible, reach 3 | Direct | Attack memory 36 | 8 | `SculksaurCombatAttack.java:26-40` |
| Sculksaur tail | Roll above 0.5 | Visible, reach 3 | Sweep 4, cosine +0.5, points forward | 36 | 18 | `SculksaurEntity.java:273-280` |
| Sculksaur running bite | Always, while enraged | Visible, reach 3 | Direct, keeps moving | 36 | 8 | `SculksaurEnragedAttack.java:18-35` |
| Sculksaur sonic blast | Always in band | Outside 10 h / 5 v, inside 25 / 30 | Radius 4.1875 grows to 22, one hit per target, Darkness 640 | 1000 on stop, melee locked 156 | 100 to 115 | `SculksaurSonicBoom.java:15-48`, `SculksaurEntity.java:224-257` |

### 4c. Movement and pathing
| What moves | Values | Source |
|---|---|---|
| Ground turn | Cap 45° per tick, minimum step 2.5°. Speed falls above 60° of error, down to 0.3 | `SmoothMoveControl.java:28-55,195-202,260-290` |
| Speed ramp | 0.06 per tick toward target. 0.25 per tick toward stop | `SmoothMoveControl.java:260-290` |
| Turn factor | Chorusoatl and Sculksaur 0.15. Lushsaur and Obsidiceratops 0.25. Coralosaur and Therimoss 0.35. Sculkraptor 0.45 | `ChorusoatlEntity.java:104-105`, `SculkraptorEntity.java:116-117` |
| Look cap | 15° and 0.3 per tick. Sculkraptor 45° and 0.6 | `SmoothLookControl.java:19-51` |
| Flight braking | Slows inside `max(3, 3 × width)` of its box edge | `SmoothMoveControl.java:87-93,103-129` |
| Path shortcut | At most 4 tests, 3 nodes skipped. Samples every 0.5 blocks | `SmoothPathNavigation.java:201-224` |
| Search size | Node budget `min(2048, followRange × 16)`. Follow range 48 gives 768 | `SmoothPathNavigation.java:49-54,256-279` |
| Melee repath | Every 4 to 10 ticks. +5 beyond 16 blocks, +10 beyond 32, +15 after a failed path | `GoalActionMeleeAttack.java:110-136` |
| Brain walk | Ordinary walks 150 to 200 ticks, orders 150 to 1000. Stuck restart 0 to 39 checks | `CustomMoveSink.java:34-82,119-178` |
| Wall climb | Snap to nearest 90°, needs 35° or less. Mantle 40 ticks with arc `0.11 × height × sin(π × progress)` | `ClimbController.java:56-148,176-218` |
| Leap | Power 2.2 from ground, 1.2 off a wall. Landing sound after 8 air ticks | `TherimossActions.java:152-159`, `TherimossEntity.java:244-278` |

### 4d. Senses, packs and reactions to the player
- Sneak past a Lushsaur and it ignores you. It flees upright players within 15 blocks that it can see in front. `GoalAvoidEntity.java:57-104`, `LushsaurAI.java:45-55`
- A hidden Lushsaur waits 60 safe goal ticks before it comes up. `LushsaurGoalHideFromEntities.java:24-53,60-76`
- A grounded wild Chorusoatl screams at the nearest animal or player within 15 blocks. Holding chorus fruit stops the scream. `ChorusoatlTargetGoalWarn.java:16-37`
- On scream tick 27 it calls every untamed Chorusoatl without a target within 32 blocks. `ChorusoatlEntity.java:120-127`
- A flock follows the nearest ally 8 to 48 blocks away, aiming at random ±5 offsets. `ChorusoatlGoalFollowPack.java:34-75`
- An Obsidiceratops low on lava warns after 200 checks of a nearby intruder. With empty lava it attacks at once within 16. `ObsidiceratopsTargetGoal.java:18-60,64-97`
- Break logs or bamboo within 16 blocks of a Therimoss. It has a 25% chance to target you. `BlockMixin.java:20-35`
- Sculk listeners hear vibrations within 16 blocks. Their sensors scan 24 blocks. `SculkraptorEntity.java:551-580`, `SculkraptorEntitySensor.java:19-49`
- A wild raptor that hears a player with 0, 1 or 2 other raptors nearby flees for 80, 60 or 40 ticks. With 3 or more it fights. `SculkraptorEntity.java:595-651`
- A raptor pack screams only when every raptor in 32 blocks is ready. `SculkraptorSonicBoom.java:51-70`
- A nest trips when a player comes within 4 blocks. The same player trips it again only after 12,000 ticks. `SculkraptorNestEntity.java:155-168,194-195`

| Anger event | Sculkraptor | Sculksaur | Source |
|---|---|---|---|
| Heard vibration or sniff | +35 | +80 | `SculkraptorEntity.java:298-320`, `SculksaurEntity.java:519-537` |
| Touch | +35 | +150 | `SculkraptorEntity.java:410-418`, `SculksaurEntity.java:481-489` |
| Damage taken | +200 | +150 | `SculkraptorEntity.java:496-509`, `SculksaurEntity.java:692-709` |

### 4e. What gets expensive in a crowd
These are counted loop workloads, not frame times. `GoalTherimossEatPile.java:50-78`

| Work | Count | Source |
|---|---|---|
| Therimoss first food search | Up to 28,577 block positions per check. 100 animals missing together: 2,857,700 | `GoalTherimossEatPile.java:50-78,99-106,168-217` |
| Therimoss pile check | 343 more reads per edible candidate | `GoalTherimossEatPile.java:168-217` |
| Lushsaur food search | Up to 2,601 positions. 100 animals: 260,100 | `GoalActionBlockInteract.java:47-68,143-165` |
| Obsidiceratops lava search | 9,801 positions, then path tests with no limit. 100 animals: 980,100 | `ObsidiceratopsGoalDrinkLava.java:37-49,132-157` |
| Raptor pack event | Up to 50 × 49 = 2,450 neighbour visits. 100 raptors: 9,900 | `SculkraptorEntity.java:595-635` |
| Chorusoatl scream | 68 area queries per scream | `ChorusoatlEntity.java:116-127,567-578` |
| Sculksaur blast | 16 growing area queries | `SculksaurEntity.java:224-249` |
| Coralosaur | Checks for a player within 128 on every server pass | `CoralosaurEntity.java:296-322` |
| Every animal | Ticks its whole action map each tick, idle actions included | `ActionState.java:109-126` |

### 4f. Check in your own work
- Lushsaur eats food farther away than set. A double square root turns range 4 into 16. `GoalActionBlockInteract.java:62-68,112-115`
- A missing mace still spends the attack slot and cooldown. `LushsaurEntity.java:166-174`, `GoalActionMeleeAttack.java:142-148`
- After the first claw hits, later claws sweep all round and can hit bystanders. `ActionTargetEntity.java:11-20`, `TherimossActions.java:96-100`
- A charge can reach the target and end without a hit. Pick and reach use different distances. `GoalChargeMeleeAttack.java:62-69,123-128,171-179`
- A baby looks for a parent only within 8 blocks but starts following at 10. `GoalFollowParent.java:34-59`
- The path shortcut never checks for floor below. Animals can cut across a gap. `NavigationType.java:142-148,152-180`
- Therimoss counts food as eaten before the block is gone. Taming uses the early count. `GoalTherimossEatPile.java:129-139`
- One slow raptor can block the pack scream. The code also cuts others' cooldown to 1. `SculkraptorSonicBoom.java:58-70`
- Raptor ranged behaviour ends as soon as its own animation starts. `SculkraptorRangedAttack.java:30-43,56-57`
- Owner checks compare UUID objects with `==`. Equal owners can fail after a reload. `AbstractComplexMob.java:281-287`, `RaptorTalonItem.java:32-38`
- The nest range reads 16 but compares squared distance, so it trips at 4 blocks. `SculkraptorNestEntity.java:43-45,155-167`
- Retaliation re-tests the defender instead of the attacker after entry. `GoalHurtByTarget.java:25-31,39-53`
- A 20-tick Tracked effect expires before its first 80-tick pulse. `SculkraptorSpitEntity.java:64-68`, `MobEffectTracker.java:22-24,40-44`
- Every raptor bite attempt prints damage to standard output. `SculkraptorEntity.java:192-197`
- Recruited sea animals lose their goal lists for good. `CoralosaurEntity.java:897-921`

## 5. Sound
The audio itself was not listened to. This section covers the sound files and the code that plays them.

### 5a. Format
- All 173 OGG files are mono Vorbis at 32,000 Hz. 171 of them are in `sounds.json`. `work/feel/measure.py:7-30`, `work/feel/measured.txt:142-145`
- Lengths come from the last Ogg granule divided by the sample rate. `work/feel/measure.py:7-30`
- No sound sets `attenuation_distance`. Sound range and camera-shake range are separate. `ADSoundEvents.java:155-164`
- Eggs, shearing and lava handling borrow vanilla sounds. `sounds.json → mob.dino.egg.*`, `LushsaurEntity.java:758`

### 5b. Per creature
Counted from the tables in note 17 section A. "Own" events have mod recordings. "Borrowed" events point at vanilla sounds.

| Creature | Own + borrowed events | Variants: idle / hurt / step | Typical lengths (s) | Source |
|---|---|---|---|---|
| Lushsaur | 15 + 2 | 5 / 3 / 4 | Idle 0.94 to 3.82. Attacks 0.53 to 1.32. Step 0.48 to 0.65. Ear ringing 6.05 | `sounds.json → mob.lushsaur.*` |
| Therimoss | 13 + 2 | 4 / 2 / 4 | Idle 1.27 to 4.00. Attacks 2.56 to 3.42. Step 0.30 to 0.36. Eat 5.36 | `sounds.json → mob.therimoss.*` |
| Coralosaur | 7 + 0 | 3 / 3 / none | Idle 3.63 to 4.57. Hurt 1.07 to 1.32. Wake 10.42 | `sounds.json → mob.coralosaur.*` |
| Obsidiceratops | 12 + 3 | 4 / 3 / 4 | Idle 2.69 to 3.05. Hurt 0.60 to 0.65. Step 0.43 to 0.60. Drink 2.88 and 7.06 | `sounds.json → mob.obsidiceratops.*` |
| Chorusoatl | 18 + 0 | 3 / 3 / 2 light, 2 heavy | Idle 1.01 to 2.50. Hurt 0.34 to 0.49. Flaps 0.60. Glide 4.44 to 4.54. Scream 5.06 | `sounds.json → mob.chorusoatl.*` |
| Sculkraptor | 10 + 2 | 3 / 3 / 3 | Idle 0.88 to 1.85. Hurt 0.37 to 0.48. Step 0.29 to 0.34 | `sounds.json → mob.sculkraptor.*` |
| Sculksaur | 11 + 2 | 3 / 2 / 4 | Idle 1.04 to 3.53. Step 0.53 to 0.79. Roar 5.57. Blast 7.63. Death 6.55 | `sounds.json → mob.sculksaur.*` |
| Archie | 24 + 0, one recording each | none | Lines 1.63 to 6.94 | `sounds.json → mob.archie.*` |

### 5c. When sounds play
- The attack sound starts with the action. The hit comes later: Lushsaur ticks 10, 8, 18, 20. `LushsaurEntity.java:149-196`
- Chorusoatl bite sounds at tick 5 and hits at tick 14. `ChorusoatlEntity.java:133-141`
- Footsteps sit on clip contact times and need ground contact. `LushsaurEffects.java:56-64,71-79,95-103`
- Step pitch is 0.8 to under 1.2 for adults and 1.1 to under 1.5 for babies, at volume 1. `LushsaurEffects.java:95-103`, `TherimossEffects.java:57-67`
- Voice volume differs by species: Lushsaur and Coralosaur 1.5, Chorusoatl 2, Sculksaur 4. `LushsaurEntity.java:585-598`, `CoralosaurEntity.java:1067-1080`, `ChorusoatlEntity.java:649-665`, `SculksaurEntity.java:728-741`
- The boss raises volume for big moments. Sculksaur roar plays at 5, its entrance at 15. `SculksaurEntity.java:291-302`
- Idle calls come from the vanilla ambient timer. Coralosaur uses interval 900 ticks, Sculksaur 300. `CoralosaurEntity.java:182-184`, `SculksaurEntity.java:728-734`
- One list in `sounds.json` gives alternatives. Two sounds at once need two calls, like glide plus upstroke. `ChorusoatlEffects.java:57-62`
- The tail-stomp impact adds a deeper explosion at volume 1.25, pitch 0.6 to under 1.1. `LushsaurEntity.java:179-196`
- A thrown block owns its own sounds. The creature owns its throw voice. `TherimossProjectileEntity.java:52,95-104`
- Silence is a choice. A buried Lushsaur makes no voice sound. A buried Coralosaur plays its sleep sound. `LushsaurEntity.java:566-568`, `CoralosaurEntity.java:1048-1076`
- Archie comments on a nearby wild dinosaur at 1 in 4 per 20-tick check, then waits 6,000 ticks. `ArchieEntity.java:326-337,345-377`

### 5d. Check in your own work
- Chorusoatl always plays `death_ground`, even after an air death. `ChorusoatlEntity.java:649-665`
- Therimoss climbing down plays the climb-up sound and subtitle. `TherimossEffects.java:36-39`
- Seven Chorusoatl recordings have no traced playback call. `ADSoundEvents.java:48-65`
- Sculkraptor `run.ogg` and `walk.ogg` have no `sounds.json` entry. `work/feel/measured.txt:144-145`
- Embedded markers use bare IDs such as `rest` and `land`. The loader does not add the species name. `AnimationEvent.java:43-47,445-464`
- The Sculksaur entrance sound (5.22 s) ends long before its 11.04 s animation. `SculksaurEntity.java:296-302`, `work/feel/measured.txt:122`
- The Coralosaur special has no sound call at all. `CoralosaurEntity.java:543-558`
- Archie's sound entries have no subtitle. `sounds.json → mob.archie.*`

## 6. Camera shake
Shake = distance falloff × (spring + noise × trauma^exponent × fade-in). Trauma falls linearly from `min(1, intensity)` to 0 over the duration. `ShakeInstance.java:36-59,80-146`

| Event | Reach (blocks) | Shape | Length | Source |
|---|---:|---|---|---|
| Lushsaur step, adult | 9.472 | Pitch spring only, ground only, trauma 0.701 | 0.3 s | `LushsaurEffects.java:71-80,95-102` |
| Lushsaur tail swing | 11.325 | Step spring, trauma 0.877 | 0.3 s | `LushsaurEffects.java:56-63` |
| Lushsaur tail stomp, baby / adult | 8 / 15 | Slam: noise plus side-kick spring, trauma 1 | 0.7 to under 1.2 s | `LushsaurEffects.java:37-46` |
| Lushsaur death | 8 | Slam, trauma 1 | 0.7 to under 1.2 s | `LushsaurEffects.java:49-54` |
| Therimoss step | 10.657 | Step spring, trauma 0.815 | 0.3 s | `TherimossEffects.java:27-28,57-67` |
| Therimoss death | 8 | Slam, trauma 1 | 0.7 to under 1.2 s | `TherimossEffects.java:29-34` |
| Therimoss beak strike | 10 | Explosion, three layers, trauma 0.85 | 1.2 / 1.6 / 2.8 s | `TherimossEffects.java:43-55` |
| Obsidiceratops step, run, charge, tail | 9.899 | Step spring, trauma 0.742 | 0.3 s | `ObsidiceratopsEffects.java:50-56,64-90,100-110` |
| Obsidiceratops death | 6 | Slam, trauma 1 | 0.7 to under 1.2 s | `ObsidiceratopsEffects.java:57-62` |
| Chorusoatl scream | 20 | Ultrasonic: high-frequency noise and spring, no ground check | 4.5 s | `ChorusoatlEffects.java:33-44` |
| Sculksaur step | 13.944 | Step spring, trauma 1 | 0.3 s | `SculksaurEffects.java:45-50,122-130` |
| Sculksaur blast build-up, 5 foot hits | 11.325 | Step spring, trauma 0.877 | 0.3 s each | `SculksaurEffects.java:53-58` |
| Sculksaur spawn | 15 | Roar: spring plus three noise layers | 0.7 / 15 / 15 / 15 s | `SculksaurEffects.java:71-73` |
| Sculksaur roar | 20 | Roar, trauma 1 | 0.7 / 5 / 5 / 5 s | `SculksaurEffects.java:95-100,189-201` |
| Sculksaur blast | 20 | Explosion, trauma 1 | 1.2 / 1.6 / 2.8 s | `SculksaurEffects.java:64-69,151-168` |
| Sculksaur death | 12 | Slam, trauma 1 | 0.7 to under 1.2 s | `SculksaurEffects.java:80-87` |

- Step reach is `min(18, 5 + 2√mass)` blocks. `ShakeUtil.java:10-29`
- All shakes sum, then clamp to ±8° pitch, ±8° yaw and ±12° roll. `ScreenShake.java:77-101,111-138`
- Each frame step is capped at 0.1 s. Pausing resets the clock. `MixinGameRenderer.java:44-56`
- Players can turn shake off. It defaults on. `AstemirLibClient.java:111-123`, `ScreenShake.java:89-101`
- No shake call was found for Archie, Coralosaur or Sculkraptor. Lushsaur's roar does not call a shake either. `CoralosaurEffects.java:39-66`, `LushsaurEffects.java:66-68`

## 7. Interface, items and blocks
### 7a. Screens and their motion
| Screen or motion | Values | Source |
|---|---|---|
| Mount inventory | 176×188. Live preview at scale 6 turns with the pointer. 3×9 player grid, 18 px spacing | `DinoScreen.java:35-72`, `DinoMenu.java:33-46` |
| Archie dialogue | 256×256. Live portrait at scale 45. Speech wraps at 160, line step 9, colour `#101010`, no shadow | `ArchieDialogScreen.java:39-48,108-144` |
| Pet list | 256×172. Rows 28 high. Selected card `#243447` with border `#4F80B0` | `ScorchingHornScreen.java:32-100,175-215` |
| Book opens | Rises from 1.5 book heights below over 7 ticks. Scales 0 to 1 over 9 ticks. Back Out, overshoot 1.2 | `RootContainer.java:50-70` |
| Popup | 7 and 9 ticks, Back Out to open, Back In to close. Page dims to black alpha 117/255 | `PopupManager.java:23-55,61-98` |
| Arrows and bookmarks | Slide in over 4 ticks, Sine Out | `AppearAnimation.java:45-51,64-72` |
| Side tabs on hover | Slide 12.8 or 8 px over 4 ticks, Sine Out | `CategoryTabs.java:85-91,104-112` |
| Picture on hover | Grows to 1.05× over 10 ticks, Smooth Step | `HoverAnimation.java:77-99` |
| Bookmark click | Damped swing, 10° max, 3 cycles, 10 ticks | `ClickAnimation.java:37-39,52-73` |
| Page turn | 12 ticks, Quad In-Out. Long jumps go 5, 2, 7 ticks and skip 2 spreads at a time | `AnimatedBookFlipper.java:47-64,75-116` |
| Page sound | Volume 0.85, pitch rises with turn speed, 2-tick cooldown | `AnimatedBookFlipper.java:108-124` |

- Tween steps are progress per tick, not seconds. Rendering interpolates between ticks. `TweenFloat.java:24-45,49-59`
- Grey containers have a light top and left edge and a dark bottom and right edge, about 1 to 2 px (seen). sprite `dino.png`
- Slots reverse that bevel (seen). sprite `coralo.png`

### 7b. Guidebook
- The English book has 23 spreads: 2 intro, 3 per tameable species, 2 for Sculksaur, 1 credits. `guidebook/en_us.xml:1-55`
- Pages are 576×320, drawn at 0.75 (432×240), then fitted to the window. `GuidebookScreen.java:17-24`, `Viewport2D.java:24-49`
- Text uses the Minecraft font. Default colour `#3F3F3F`, body text `#573D19` and `#947546`. `TextLabel.java:94-101`, `guidebook/en_us.xml:54-76`
- Hovered links blend 45% toward `#00E7FF`. `TextLabel.java:245-249`
- Help text shows the player's current key binding, so remapped keys stay right. `XmlReader.java:164-165,195`
- Stamps track advancements: spot, kill, tame, master. Each stamp is 36×35 on 38 px spacing. `BadgesPage.java:30-51,62-83`
- Parchment pages have stepped worn edges and a stitched centre seam (seen). sprite guidebook `background.png`
- Themed plants, coral or crystals cross the page edge per chapter (seen). sprite guidebook `background.png`
- Each chapter keeps the same three white tab icons and changes the tab colour (seen). sprite chapter `on.png` and `off.png`
- A thin white outline marks the active tab (seen). sprite Chorus tab `on.png`

### 7c. Item sprites
- Loose item sprites are 16×16. They use 5 to 33 colours. `work/feel/measured.txt:247-312`
- Armour sets use 7 to 25 colours per piece. Eggs and spawn eggs use 12 to 25. `work/feel/measured.txt:252-312`
- A dark rim about 1 px wide keeps bright items distinct (seen). sprite `amber.png`
- Highlights sit on upper or upper-left surfaces (seen). sprite `obsidiceratops_chestplate.png`
- Armour repeats its creature's colours across all four pieces (seen). sprite `sculksaur_helmet.png`
- Tier variants keep the shape and change only the metal colour (seen). sprite `theri_claw_*.png`
- Spawn eggs use creature-specific markings, not a plain two-colour egg (seen). sprite `coralosaur_spawn_egg.png`
- Status icons are 18×18 with hard pixel edges. `tracked.png` reads weakly without context (seen). sprite `tracked.png`, `textures/mob_effect/tracked.png`

### 7d. Blocks and eggs
- Eggs show 5 shell stages, `hatch` 0 to 4. Each growth step cracks audibly. Stage 4 hatches next. `DinoEggBlock.java:65-91,119-147,175-189`
- Wax holds the current stage. An axe clears the wax. `DinoEggBlock.java:65-91`
- Egg crack, break and hatch play at volume 0.7, laying at 0.3, pitch 0.9 to under 1.1. `DinoEggBlock.java:109,161-168,175-184`
- Emitted world light and a glowing render layer are different things. A totem emits light 0 to 5. The Obsidiceratops egg only renders bright. `TotemBlock.java:132-137`, `DinoEggClient.java:39-54`
- The amber lantern has 8 frames, 3 ticks each, interpolated. It emits light 15. `textures/block/amber_lantern.png.mcmeta → animation`, `AmberLampBlock.java:13-23`
- Amber ore emits light 10. `ADBlocks.java:83-120`
- A harvested raptor nest hides its eggs. Its collision height falls to 0.5. `SculkraptorNestClient.java:24-40`
- Bricks use dark mortar and uneven inner colour. Cracks follow the brick grid (seen). sprite `amber_bricks.png`, `cracked_amber_bricks.png`

## 8. World presentation
| Creature | How the player finds it | Warning before the attack | Death | Source |
|---|---|---|---|---|
| Lushsaur | Buried in Lush Caves | Stops and warns 46 ticks, then charges | Holds last frame, ground shake at 1 s, removed at 60 ticks | `LushsaurEntity.java:213-220,443-451`, `LushsaurAI.java:60` |
| Therimoss | Jungle surface, flies at its head | Beak waits 35 ticks. Thrown block held from tick 12 to 34 | Adult ground shake at 1.85 s, removed at 80 ticks | `TherimossEffects.java:25-34`, `TherimossActions.java:96-147` |
| Coralosaur | Bubbles rise from sand in warm ocean. It plays a sleep sound | Bite gives 20 ticks from sound to hit | Water effect at 0, removed at 60 ticks | `CoralosaurEffects.java:38-54,72-73`, `CoralosaurEntity.java:534-541` |
| Obsidiceratops | Nether template, Crimson Forest and Soul Sand Valley | Warns 81 ticks, with jaw sparks, pawing and nose steam | Ground shake at 1 s, removed at 60 ticks | `ObsidiceratopsAI.java:41`, `ObsidiceratopsEffects.java:38-45` |
| Chorusoatl | Outer End islands, groups of 3 to 5 | Scream effect at 0, shake 0.9 s, rings 1.16 s, first push tick 23 | Air death falls, then plays a landing death | `ChorusoatlEntity.java:111-129,435-467`, `ADEntityTypes.java:68-77` |
| Sculkraptor | Deep Dark. A nest forms once 4 raptors meet | Bite 15 ticks, shot 30 ticks. Nest clicks at 4 blocks | Removed at 38 ticks | `SculkraptorEntity.java:157-179,333-345` |
| Sculksaur | Rises near a Warden, 30 to 90 s after the Warden appears (`SculksaurHandler.java:38-57,83-107`) | Blast is audible from the start, damage at tick 100 | Effects at 1.92 to 4.32 s, removed at 132 ticks | `SculksaurEntity.java:224-257,631-637`, `SculksaurEffects.java:53-94` |

- Give a sign before the reveal. Coralosaur shows bubbles and plays sleep audio while hidden. `CoralosaurEffects.java:38-43`, `CoralosaurEntity.java:1067-1069`
- Give a charge its own stopped warning phase, then sound the run. `GoalChargeMeleeAttack.java:117-121,153-168`
- Show age through pitch, impact and reach. Babies share recordings but make smaller events. `LushsaurEffects.java:37-45,95-103`, `ChorusoatlEntity.java:115-117`
- Babies use higher footsteps and skip the adult step shake. `ObsidiceratopsEffects.java:100-111`
- Babies get a smaller reach. A baby Chorusoatl scream reaches 6 blocks instead of 15. `ChorusoatlEntity.java:111-117`
- Give a death a contact beat, a settling beat and a removal time. `SculksaurEffects.java:80-94`, `SculksaurEntity.java:631-637`
- The Sculksaur shows a boss bar to nearby players. `SculksaurEntity.java:153-154,419-425`
- A popped Sculksaur wart vanishes, pops wetly and drops 1 to 2 toxin items. `PopZitMessage.java:74-103`
- Danger messages use the action bar. Coralosaur dragging the player down sends a bold warning. `CoralosaurEntity.java:491-503`
- Check the guide text, biome tag and spawn template together. Lushsaur's book names Dripstone Caves, but its tag holds only Lush Caves. `guidebook/en_us.xml:60-70`, `spawns_lushsaurs.json → values`
- Archie speaks as a scout beside the player. He asks them to look or listen, then says what a sign means. `lang/en_us.json → gui.ec_ad.archie.intro`

## 9. What was not covered
- Audio was not listened to. Loudness, tone and mix are unknown. Only files and code were checked. `work/feel/measure.py:7-24`
- Frame and server cost were not measured. Crowd numbers are loop counts only. `GoalTherimossEatPile.java:168-217`, `SmartPathFinder.java:65-99`
- The vanilla red hurt-overlay colour, opacity and start time are unknown outside the OptiFine bridge. `OverlayComponent.java:9-11`, `model_unlit.glsl:22,44-46`
- When a player actually hears, sees or takes a hit under network and render delay is unknown. `AnimatorModule.java:73-87`
- Final pixels for UV windows that cross a sprite edge, or under a resource pack, are unknown. `ParticleConfigLoader.java:103-108,140-146`
- Exact audible distance and the baby voice-pitch formula come from vanilla code that was not read. `ADSoundEvents.java:155-160`, `AbstractComplexMob.java:367-374`
- Anger decay per step and vanilla anger thresholds were not read. `SculkraptorEntity.java:286-326`
- Vision lines may include shader bloom, distortion and colour grading. The frames cannot separate them. video frames 1 to 24
