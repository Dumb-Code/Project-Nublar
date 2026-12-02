# Bedrock add-ons and Mojang/Microsoft samples as a source of measured art, animation and particle practice

Research date 2026-12-01. All numbers are BEDROCK values from Mojang's published `bedrock-samples` resource pack unless a line says otherwise. Java Edition parity is UNVERIFIED everywhere (no Java source was read in this pass). Confidence: HIGH = measured by script from the primary file, sample size given; MEDIUM = one primary doc or small sample; LOW = inference or secondary source; UNVERIFIED = not fetched.

Method and sources (all public):
- Mojang/bedrock-samples, commit `15701fa9c13923f12662984c32c124327e40e3d3` (committed 2026-10-28, repo pushed 2026-11-20): [repo](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3). I read `resource_pack/models/entity` (193 files, 225 geometries), `resource_pack/animations` (143 files, 536 clips; 1 file `bee.animation.json` failed to parse and is excluded), `resource_pack/animation_controllers` (73 files, 180 controllers), `resource_pack/particles` (192 files, 192 particle effects), `resource_pack/entity` and `render_controllers` (353 files), and the PNG headers (width and height only, via a 33-byte range request) of 745 entity and particle textures. No art was copied. Licence (fact): LICENSE.md says "(c) Mojang AB. All rights reserved", files subject to the Minecraft EULA; this note records measurements only.
- microsoft/minecraft-samples, commit `5e04b6f719c316b0611f569af0cab7d6e9a2fb26` (2026-08-24, MIT): [repo](https://github.com/microsoft/minecraft-samples/tree/5e04b6f719c316b0611f569af0cab7d6e9a2fb26). 43 entity geometries and 36 animation files read (the `complete`, `1_*`, `2_*` tutorial duplicates were skipped).
- microsoft/minecraft-scripting-samples, commit `73a171fc83` (2026-09-08, MIT): 303 files, 1 geometry, 0 animations, 0 particles. It holds script code only, so it gives nothing for art.
- Scripts and raw downloads are in the session scratchpad (`...\scratchpad\scripts`, `d_geo`, `d_anim`, `d_ac`, `d_part`); `geo.py`, `anim.py`, `walk.py`, `grid.py`, `ctl.py`, `part.py` are the scripts that produced every count below.
- Earlier notes in this folder said no vanilla per-mob numbers were reachable and no Mojang animator statement exists. The first is CONTRADICTED here (Mojang publishes the Bedrock resource pack). The second still holds.

---

## 1. Mojang's official samples: measured geometry, animation, controllers, particles

### Takeaway
Vanilla Bedrock mobs, even large ones, are tiny in cube terms: median 11 cubes and 9 bones across 41 adult mobs (sniffer 15 cubes, warden 10, ravager 12, camel 23, dragon 33), all box-UV, almost never fractional in size, with 1 texel per model unit (sniffer: 15 cubes on a 192x192 sheet). Modern mobs are keyed with 3 to 7 keys per channel per cycle, median clip length 2.0 s, loop closed, authored on a 24 fps (or 20 fps tick) grid, with Catmull-Rom on roughly a third of keys. Older mobs are procedural cosines tied to distance moved. Particles are mostly white sprites tinted by colour, instant bursts of 1 particle, median lifetime 2 s, 8x8 atlas cells (128x128 atlas) with 16x16 and 32x32 sheets for newer bespoke effects.

### Cited Findings

Geometry (script `geo.py`, bedrock-samples 15701fa):
- Sample 41 adult mobs (allay, armadillo, axolotl, bee, breeze, camel, cat, copper_golem, creaking, dolphin, dragon, fox, frog, goat, guardian, hoglin, horse v3, iron golem, llama, nautilus, panda, parched, phantom, piglin, polar bear, ravager, sniffer, strider, turtle, warden, wolf, cow v2, pig v3, villager v2, zombie, creeper, spider, squid, parrot, rabbit v2, tadpole). Cubes: min 2, p25 8, median 11, p75 12, max 33. Bones: min 3, p25 8, median 9, p75 11, max 22. Hierarchy depth (bones from leaf to root): min 1, p25 2, median 3, p75 4, max 5. HIGH (full read, n=41). [models/entity](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/models/entity)
- Per mob (cubes / bones / depth / texture): sniffer 15 / 13 / 4 / 192x192 (baby 128x128); warden 10 / 11 / 4 / 128x128; ravager 12 / 9 / 3 / 128x128; camel 23 / 14 / 4 / 128x128; camel baby 11 / 10 / 4 / 64x64; iron golem 8 / 6 / 2 / 128x128; horse v3 23 / 22 / 5 / 64x64 (legacy horse 39 / 39 / 1 / 128x128); happy ghast 11 / 10 / 2 / 64x64 (per-face UV); ender dragon 33 / 21 / 2 / 256x256; frog 16 / 12 / 5 / 48x48; creaking 16 / 8 / 3 / 64x64; armadillo 11 / 10 / 3 / 64x64; allay 7 / 9 / 3 / 32x32; breeze 5 / 8 / 4 / 32x32 (wind shells 128x128); axolotl 11 / 11 / 4 / 64x64; goat 12 / 8 / 2 / 64x64; copper golem 9 / 8 / 4 / 64x64; nautilus 8 / 6 / 3 / 128x128. HIGH (single file each). Texture sizes confirmed by PNG headers: sniffer.png 192x192, snifflet 128x128, warden 128x128, ravager 128x128, camel 128x128, iron golem 128x128, frog 48x48, allay 32x32, breeze 32x32. [textures/entity](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/textures/entity)
- UV mode: 0 of 41 adult mobs use per-face UV. Only ghast, happy ghast, arrows, fishing hook, harness, experience orb, fireball use per-face UV (huge or flat parts). So box UV is 100 percent of mob cubes. HIGH (n=41, n=225 geometries checked).
- Cube sizes are whole numbers: only 2 of 41 mobs have any fractional size (camel: 1 cube; ghast family on per-face UV). Fractional ORIGINS are common: about 40 percent of cubes in the 41 mobs have at least one non-integer origin coordinate, and across all 225 geometries the non-integer origin coordinates are mostly exactly .5 (606 coordinates at .5 against 4188 whole; all other fractions are under 70 each). HIGH.
- Zero-thickness cubes (flat planes for ears, fins, sails) appear in sniffer, warden, camel, armadillo, frog, allay, creaking (minimum cube dimension 0). HIGH.
- Inflate: used on 7 percent of cubes in 15 of 41 mobs; values 0.5 (53 uses), 0.25 (35), 0.2 and 0.1 (14 each), -0.5 (13), 0.3 (11), and tiny z-fight offsets -0.01 (7) and -0.002 (6) across all 225 geometries. HIGH.
- Cube rotation: 9 of 41 mobs, 4.9 percent of cubes. Angles across all geometries: 90 (28), 45 (23), 180 (9), 22.5 (8), 60 (8), 30 (4), 50 (4); 114 rotated cubes in total. Rotation is concentrated in tails, horns, ears and shells. HIGH.
- Bone naming: 1181 bones snake_case, 435 camelCase or PascalCase (older and imported rigs, for example creaking `upperBody`, `leftArm`), 26 other. Newest mobs (sniffer, camel, armadillo, frog, copper golem, nautilus) use snake_case such as `right_front_leg`, `left_ear`. HIGH (n=1642 bones).
- Microsoft's creator samples (not vanilla): 43 entity geometries, 2 to 36 cubes, typically 6 to 14; one root-style hierarchy of depth 2 to 4; tutorial mobs such as `frost_moose`, `eliza` use 64x32 or 64x64. MEDIUM. [minecraft-samples](https://github.com/microsoft/minecraft-samples/tree/5e04b6f719c316b0611f569af0cab7d6e9a2fb26)

Animations (script `anim.py`, `walk.py`, `grid.py`):
- 536 clips in 132 files: 136 contain keyframed channels, 332 are Molang-only, 63 are static poses, 5 have no bone channels (sound or particle only). 61 of 132 files contain keyed clips; 71 files are Molang only, including cow, pig, wolf, horse, ghast, guardian, iron golem, ravager, goat, hoglin, panda, llama, phantom, turtle, villager, polar bear. HIGH (n=536).
- Modern keyed set (allay, armadillo, axolotl, breeze, camel, copper golem, creaking, frog, nautilus, sniffer, warden, tadpole, sulfur cube; n=74 keyed clips): clip length min 0.2 s, p25 1.12, median 2.0, p75 3.0, max 8.0 s (n=74 clips with an explicit `animation_length`). Looping clips: median 2.0 s, p25 1.25, p75 3.0. Bones keyed per clip: median 6, p25 4, p75 9, max 11. Keys per channel per second: median 2.85, p25 1.62, p75 5.25, max 12. Keys per keyed channel: median 4.9, p25 3.7, p75 6.9. HIGH.
- Interpolation: of 4453 keyframes in modern clips, 1519 (34 percent) carry `lerp_mode: catmullrom`; 0 carry an explicit `linear` (linear is the default); 286 (6 percent) use separate `pre` and `post` values for a discontinuity. 48 of 74 modern clips use Catmull-Rom somewhere. Warden's clips are fully Catmull-Rom (emerge: 200 of 200 keys; roar 67 of 67; attack 32 of 32); sniffer walk uses it for body, head and ears but not legs. HIGH.
- Loop flags among the 136 keyed clips: `true` 66, `false` 34, `"hold_on_last_frame"` 22, absent 14. Modern clips: true 41, hold_on_last_frame 18, absent (one-shot) 13, false 2. HIGH.
- Loop closure: among 328 channels in looping, non-baby clips with more than one key, 270 (82 percent) have first key equal to last key and a last key placed exactly at `animation_length`. The open ones are mostly long idles and a few swims whose last key sits 0.04 s before the end. HIGH.
- Key time grid: key times are multiples of 1/24 s for allay, creaking, copper golem, frog, sniffer, fox, rabbit, bat (100 percent each) and breeze, nautilus (97 percent); multiples of the 0.05 s tick for armadillo (95 percent) and camel (91 percent); multiples of 0.04 s for axolotl (100 percent) and partly warden (66 percent). Player and dressing-room clips use 1/30 s. So there is no single fps, but each mob sits on one regular grid. HIGH (counts of times per mob file, 16 mobs with at least 15 keys).
- Walk cycle examples, all keyed, all looping: sniffer 2.0 s, camel 1.5 s, armadillo 1.4583 s, frog 1.25 s, creaking 1.125 s, copper golem 0.8333 s. Leg swing amplitude: sniffer +/-35 degrees (6 legs), camel +/-22.5, armadillo +/-50, frog +/-45, copper golem legs +/-60 and arms 70/-80, creaking 30 to 56 (irregular on purpose). Foot lift (position Y): sniffer 4 units, camel 4, frog 2, armadillo 1. Body bob: sniffer -1 unit twice per cycle, armadillo -0.2. Body roll: sniffer +/-2.5 degrees, camel root +/-1.75, armadillo 2.1. Head: camel +/-2.5 degrees pitch twice per cycle; sniffer pitch -1 to 9. Ears: sniffer 2.5 to 7.5 degrees, camel 22.5. Tail: armadillo 5 and -2.5, camel yaw +/-8.4 and roll +/-20.9. HIGH (files read key by key). [sniffer.animation.json](https://github.com/Mojang/bedrock-samples/blob/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/sniffer.animation.json), [camel.animation.json](https://github.com/Mojang/bedrock-samples/blob/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/camel.animation.json), [armadillo.animation.json](https://github.com/Mojang/bedrock-samples/blob/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/armadillo.animation.json), [frog.animation.json](https://github.com/Mojang/bedrock-samples/blob/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/frog.animation.json)
- Per-leg phase is baked in, not mirrored: in the sniffer walk each of six legs has its own rotation and position keys with different times (0.1667, 0.3333, 0.5833, 0.75, 1.0, 1.1667 ...), and swing and lift keys are not simultaneous (lift peak at a different time than the swing extreme). HIGH.
- Older mobs, Molang: `animation.quadruped.walk` and `animation.ravager.walk` use `anim_time_update: query.modified_distance_moved` and `math.cos(query.anim_time * 38.17) * +/-A` with A = 80 degrees for the generic quadruped template and 22.92 degrees (0.4 rad) for the ravager. 38.17 degrees per unit is 0.6662 rad, so one full cycle is 9.43 units of distance moved. Goat legs use `variable.tcos_right_side * 0.5`, iron golem arms use `modified_tcos0 * 2.0`, warden `move` and `bob` are variable-driven (bob 1.43 and 3.43 degrees). Happy ghast tentacles: `sin(query.life_time*360 + phase) * 11.5 + 23`, phase step about 57 degrees per tentacle. HIGH.
- Newer keyed walks tie playback speed to speed, not distance: camel `anim_time_update = query.anim_time + math.max(1.215, math.pow(10, query.modified_move_speed)/2.9) * query.delta_time` (floor 1.215 times real time); creaking `anim_time + (1.6 - 1.6^(1 - 10*speed)) * delta_time`; nautilus `3^speed / 2`; axolotl `0.5 * modified_distance_moved`; armadillo `variable.walk_anim_time_update`. Sniffer sets a gate `variable.moving = min(1.0, modified_move_speed * 10)` and blends in over 0.2 s. HIGH. [sniffer.entity.json](https://github.com/Mojang/bedrock-samples/blob/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/entity/sniffer.entity.json)
- Big one-shots are long and dense: warden emerge 6.64 s, 200 keys on 12 channels (16.7 keys per channel, about 2.5 per second), rotation up to 190 degrees and position 63 units; warden dig 5 s hold; roar 4.2 s; sonic boom 3 s; attack 0.333 s with 4 keys per channel and 120 degree swing. Sniffer dig 8 s hold, stand_up 3 s, sniffsniff 8 s loop with 9 keys on one bone. Spins: copper golem spin 360 degrees over 3.5 s, allay dance 720, breeze idle bone 1080 (spinning wind shell). HIGH.
- Shared bone budget: no clip animates more than 11 bones, even on a 22-bone rig; 25 percent of clips animate 4 or fewer bones. HIGH (n=136).

Animation controllers (script `ctl.py`, n=180 controllers):
- States per controller: min 1, p25 1, median 2, p75 2, max 13 (camel `general` has 7 states, 15 transitions; copper golem `chest_interaction` 5 states). Transitions per state median 1; animations per state median 1. HIGH.
- Pattern: one controller per action (sniffer has 9 controllers: walk, sniffsniff, long_sniff, search, dig, stand_up, feeling_happy...), each a two-state `default` and clip state with a Molang gate, so layers run in parallel. HIGH.
- Numeric `blend_transition` values (n=82): 0.2 s x46, 0.1 s x19, 0.5 s x10, 0.05 x2, 0 x2, 0.4, 1.0, 2.0 once each. So 0.2 s is the norm (56 percent), 0.1 to 0.5 s covers 91 percent. 98 of the 180 controllers set none (frog, warden, goat controllers: none). HIGH.

Particles (script `part.py`, n=192 particle files):
- Material: particles_alpha 165, particles_blend 26, particles_opaque 1 (warden dig chips). Billboard facing `lookat_xyz` 174 of 192. Tinted with `particle_appearance_tinting` colour 135 of 192 (70 percent). HIGH.
- Emitter rate: instant bursts 129, manual (spawned by game code or script, legacy) 42, steady 21. Instant bursts that give a plain number: 87 of 110 are exactly 1 particle; others 2, 5, 6, 7, 20 (6 files), 100, 500 (ground smash, terrain chips). Manual `max_particles`: median 100, range 9 to 2000 (2000 for leaves and similar ambient). Steady: crit 520 per s over 0.15 s active time, capped at 48 live; totem 320 per s over 0.15 s, cap 48; large explosions 120 per s over 0.4 s, cap 50; wind 30 per s cap 10; stunned stars 4 per s cap 20; geyser plume `7*height` per s; warden dig 550 to 650 per s over 4.5 s, cap 2000. HIGH.
- Emitter lifetime: once 125, expression (script controlled) 60, looping 7. HIGH.
- Particle lifetime where the value is a plain number or `random(a,b)` (n=110): upper bound min 0.21 s, p25 1.0, median 2.0, p75 3.0, max 40 s. Examples: dust plume 7 particles, 0.35 to 0.7 s; crit 0.21 to 0.5 s (gravity -12, drag 10, size 0.10 to 0.15); block break chips 0.22 to 2 s (gravity -9.8, drag 0.5); water splash 0.4 to 2 s; rain splash 0.19 to 0.21 s; basic smoke 0.4 to 1.4 s with gravity 0 and +0.4 up; white smoke 0.75 to 1.25 s; campfire smoke 5 s (tall version 9 s), up 0.4, max 200 live; sculk soul 2 per burst, 0.6 to 2.2 s, size grows 0.2 per second; large explosion sprite 0.3 to 0.5 s, 1 particle, size 1. HIGH. [particles](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/particles)
- Size: the size value is a radius in blocks ([Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects): "each value is the radius. This means that setting the size to 1 by 1 would make it 2 by 2 blocks"). Constant sizes (n=63): min 0.0375 (chips, 1.2 px at 16 px per block), median 0.125 (a 0.25 block quad), max 1.5. Only 19 of 192 particles change size over age; colour or frame change over life is the more common change. HIGH.
- Atlas and cells: `textures/particle/particles.png` is 128x128; 67 particle files address it with 8x8 cells directly, 68 more drive 8x8 flipbook frames from a 1x1 base. The Learn tutorial says the same ("whole texture map ... 128 x 128 pixels, where most individual pieces ... 8 x 8 pixels") and that the base smoke texture "is white, which is a great starting point for tinting". Newer effects use own sheets: `campfire_smoke.png` 16x192 (12 variants of 16x16 chosen at random, not animated), `sculk_soul.png` and `soul.png` 16x176 (11 frames of 16x16 at 11 fps), geyser 16x128 (8 frames of 16x16 at 12 fps), `gust.png` 384x32 (12 frames of 32x32 at 12 fps), `sonic_explosion.png` 32x512 (16 frames of 32x32 at 8 fps), `cherry_petal_atlas.png` 12x9 (3x3 petals, 12 variants), `pale_oak_leaves_atlas.png` 28x21 (7x7 cells), `trial_omen.png` 5x5, and a 1-pixel "pixel" texture for firefly and creaking heart trail. HIGH (PNG headers plus JSON).
- Flipbooks (n=85): frame counts 8 (60), 16 (8), 12 (2), 11 (2), 3 (3), others 4 to 9; frames per second 8 (54), 10 (9), 12 (7), others 3 to 32; cell 8x8 (68), 16x16 (8), 32x32 (3); `stretch_to_lifetime` true in 82 of 85, so the frames spread across the lifetime whatever the fps. Smoke walks 8 frames from the largest cell to the smallest. HIGH.
- Sizes of effect counts in Microsoft's own tutorial: rate 30 per s, max 100, active 2 s, life random 1 to 3 s, size 0.25, drag 2 to 3, up acceleration 3; "Creating particle effects is all about trial and error". HIGH (read). [Learn: Particle Effects](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects)

### Inferences
- A cube budget from vanilla is 5 to 16 cubes for ordinary mobs, 23 to 33 for the largest set pieces. The vanilla sniffer, warden, ravager and camel (the large mobs) are 10 to 23 cubes, not 50 to 100. A big animal needs more texture area, not more cubes (texture side grows to 128 to 192).
- Modern vanilla clips are sparse: about 3 keys per channel per second, interpolated by Catmull-Rom where the motion is organic. Dense keying (above 8 keys per channel per second) appears only in cinematic one-shots (warden emerge, copper golem chest work).
- Distance-locked cosine walks were Mojang's old method; the newer mobs use keyed loops whose playback speed follows movement speed with a floor. For a mod, a keyed loop with speed scaling is the current Mojang practice, not procedural cosines.
- Per-leg offsets that are not exact mirrors, small body bob and roll, ear and tail secondary motion are what the sniffer and camel add over the 80 degree cosine template. This is the stiff look the lead calls AI slop (see section 5 on Microsoft's tutorial mobs).

### Gaps
- `bee.animation.json` has comments or syntax my parser rejects; excluded (n=535 clips used for per-clip stats).
- Bedrock vanilla geometry for horses and dragon uses legacy parent chains; depth values for 'geometry.horse' (1) reflect flat legacy rigs.
- Java Edition parity: UNVERIFIED for every number. In particular Java 26.x particle sprite sizes were not read; the Bedrock cell sizes (8x8 base atlas, 16x16 and 32x32 bespoke sheets) say nothing about Java files.
- Render controllers (173 files) and `entity/*.entity.json` were only used for the sniffer and speed-gate lookup; texture variant counts, material choices (alpha test vs blend for entities) not summarised.
- Cube-level texel-density check not computed: box UV at 1 texel per unit is the Blockbench and Learn norm, but I did not recompute per-face density for each mob. The sniffer evidence (15 cubes on 192x192) fits 1 texel per unit with space left for detail/variants; not proven.

---

## 2. Official Bedrock creator documentation on quality

### Takeaway
Microsoft's public docs give working numbers for particles (units, radius size, atlas cell size, tutorial rates) and a clear performance article for scripting, but they publish no numeric art-quality gate for models or animations. Marketplace review is described only as "quality and suitability", and the public technical requirements were not reachable.

### Cited Findings
- Particle units: "All values in particle effects use meters (blocks) and seconds as units. Velocity ... m/s ... acceleration ... m/s^2. Rotations use degrees." Size is a radius. Atlas 128x128, cells 8x8, white base for tinting. HIGH. [Learn: Particle Effects (updated 2025-07-22)](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects)
- Particle tutorial parameters (30 per s, max 100, 2 s active, 1 to 3 s life, size 0.25, drag 2 to 3) are the only Microsoft-stated example numbers; no maximum particle count or budget is stated. HIGH for the example, absence of budget MEDIUM.
- Particle tutorial in Snowstorm shows "the current number of particles in the scene" in the preview, which is how a creator reads a count while authoring. HIGH.
- Script performance (page updated 2026-10-15): "Performance in Minecraft scripting is about using the available time in each game tick efficiently." Listed pitfalls: too many native calls, processing too much data at once, processing too frequently or not using events, spawning too many mobs or entities, too many ticking areas. Advice: cache native values outside loops; filter `getEntities` at the call; filter events at `subscribe`; spread large jobs across ticks (example 20 blocks per tick; `system.runJob` generator yields; "The value used within MaxBlockOp is not an exact science"). No millisecond budget or entity count number is given. HIGH. [Learn: Performance in Scripting](https://learn.microsoft.com/en-us/minecraft/creator/documents/scripting/script-performance)
- Entity modelling page (read in the earlier pass): whole-number cube sizes, snake_case unique bone names, one root bone, "Minecraft doesn't like high-resolution images", 16x default. HIGH (earlier note, same facts) [Learn: Entity Modeling and Animation](https://learn.microsoft.com/en-us/minecraft/creator/documents/entitymodelingandanimation).
- Animation controllers (Bedrock Wiki): transitions are checked top to bottom, first valid wins, at most one state change per tick; a default state must handle restarts. No blend values given. HIGH (read). [Bedrock Wiki: controllers](https://wiki.bedrock.dev/animation-controllers/animation-controllers-intro)
- Marketplace: the Partner Program page says submissions are reviewed for quality and suitability; no model, animation or particle limits published. MEDIUM (search summaries, partner portal is login-gated). [minecraft.net/partner](https://www.minecraft.net/en-us/partner)
- Marketplace AI policy: none found in two searches. UNVERIFIED. A search surfaced only a headline (IGN via Yahoo) that Mojang has no plan to use generative AI in its own development, which is not a rule about partner content and was not read. LOW.

### Inferences
- The only Microsoft-published numeric particle values are example-grade. Particle quality must come from the vanilla file measurements in section 1, not from Learn.
- Microsoft's performance article transfers as principles (see section 6), not numbers.

### Gaps
- Microsoft Learn animation overview and Bedrock `Animations.html` in the sample repo (read as text, 25k characters) define interpolation and channels but state no style numbers; not re-quoted.
- Public Marketplace technical requirements: not found. UNVERIFIED.
- Add-on entity-count or texture-memory budget numbers: not found in the pages fetched. UNVERIFIED.

---

## 3. Community Bedrock references (wiki.bedrock.dev, Blockbench, Snowstorm)

### Takeaway
I could only fetch the Bedrock Wiki's animation-controller intro and could not reach its particle and animation tips pages (two guessed URLs returned 404). The modelling rules the earlier pass recorded (minimum 1 unit, inflate 0.01 for z-fight, whole sizes) are now confirmed by vanilla data; Snowstorm's practice matches the vanilla particle structure.

### Cited Findings
- Controllers: first matching transition wins; one transition per tick; always write default-state logic that can restart critical animations; page has no common-mistakes list and no blend numbers. HIGH. [Bedrock Wiki](https://wiki.bedrock.dev/animation-controllers/animation-controllers-intro)
- Earlier pass (already in `bedrock_models_marketplace.md`): whole-number sizes, 1 unit minimum, z-fight fixed by inflate +/-0.01. Vanilla confirms: only 2 of 41 mobs have fractional size, tiny inflates -0.01 (7 uses) and -0.002 (6 uses) exist in vanilla. HIGH.
- Microsoft's Snowstorm note: the web app shows live FPS and particle count; the VS Code extension edits `<name>.particle.json`. HIGH. [Learn](https://learn.microsoft.com/en-us/minecraft/creator/documents/particleeffects)

### Inferences
- Common Bedrock mistakes that the vanilla data corroborate as faults: zero-size or fractional cubes (0.5 to 1 sized cubes appear nowhere in vanilla except planes), mismatched pivots (every vanilla bone has an authored pivot), and missing loop closure (82 percent of vanilla channels are closed).

### Gaps
- wiki.bedrock.dev particle and animation pages, Blockbench Bedrock-entity wiki pages, Snowstorm preset effects: not fetched (404s on guessed URLs and no budget left to search each). UNVERIFIED.

---

## 4. Respected add-ons and creators

### Takeaway
No public art or animation guidelines and no source-visible well-known dinosaur add-on were reachable. The only source-visible third-party practice in scope is Microsoft's own creator samples, which show the stiff 80 degree cosine walk used by most tutorial mobs.

### Cited Findings
- microsoft/minecraft-samples (MIT): 36 animation files (non-duplicate) read. Of 9 walk clips, 7 (biceson, black bear, booshroom, flying cow, frost moose, raccoon, sheepomelon) are Molang cosines with 80 degree amplitude, the same as `animation.quadruped.walk`; eyeder 76.3 degrees; eliza 57.3 degrees (1 rad). None is keyed. HIGH (n=9). [minecraft-samples](https://github.com/microsoft/minecraft-samples/tree/5e04b6f719c316b0611f569af0cab7d6e9a2fb26)
- Microsoft creator-sample mobs have 2 to 36 cubes (median about 11) and box UV, matching vanilla scale. HIGH for sample (n=43).
- Public Bedrock dinosaur add-ons (Mesozoic Biology, Jurassic World, Prehistoric Vanilla, Utahraptor Titans on CurseForge/MCPEDL) are listed in search results; none exposes source or devlog. LOW (search listing only). [CurseForge: Mesozoic Biology](https://www.curseforge.com/minecraft-bedrock/addons/mesozoic-biology)

### Inferences
- If an add-on copies Microsoft's tutorial or the legacy template without changing 80 degrees, it will look stiff next to vanilla's 22 to 50 degree keyed walks. This is an inference from numbers (MEDIUM), not a player statement.

### Gaps
- Creature-add-on devlogs, open-source Bedrock dino repos, MCPEDL star-rated add-ons' structures: not found. UNVERIFIED.

---

## 5. Player and platform perception (Bedrock side)

### Takeaway
I found no Bedrock-specific complaint thread about AI-generated Marketplace art with named faults, and no Mojang or Microsoft policy on AI in Marketplace content. What exists is general: misleading listings, copied content, thin-effort add-ons. The perception data needed for "AI slop" faults is MISSING; the project should not cite it.

### Cited Findings
- Marketplace complaints in search results: players say Marketplace ads can be misleading with no recourse; a Sportskeeda article reports copied content sold on the Marketplace (a mod with resemblance to the Aether; "Biomes + Realism" removed over alleged copied code). MEDIUM (search snippets, pages not opened; one fetch returned 405). [Sportskeeda: ripoffs](https://sportskeeda.com/minecraft/minecraft-players-raise-concern-mod-ripoffs-marketplace), [Sportskeeda: Biomes + Realism](https://www.sportskeeda.com/minecraft/what-happened-minecraft-biomes-realism-addon-popular-add-on-taken-bedrock-marketplace)
- A GamesRadar headline calls the Chaos Cubed reveal "underwhelming" and some players call it "low effort" Marketplace add-on; article body unreadable (truncated). LOW. [GamesRadar](https://www.gamesradar.com/games/survival/mojang-can-never-win-minecraft-fans-split-after-update-26-1-and-underwhelming-chaos-cubed-reveal-with-some-dubbing-it-a-low-effort-marketplace-add-on/)
- Mojang feedback site posts "I no longer trust add ons from the marketplace" and "Bedrock Add On Reviews" exist but returned 403, so the named faults are UNVERIFIED. [feedback.minecraft.net](https://feedback.minecraft.net/hc/en-us/community/posts/42532421474445-I-no-longer-trust-add-ons-from-the-marketplace)
- AI thumbnail complaint exists for CurseForge (idea CF-I-7917, "Reduce AI Slop") and for other marketplaces (Flight Simulator, Unreal Fab); not Bedrock. LOW. [CurseForge idea](https://curseforge-ideas.overwolf.com/ideas/CF-I-7917)
- Count of recurring named faults (stiff animation, texel density, particle spam) from Bedrock sources: 0 found.

### Inferences
- The lead's "AI slop" premise has Java-side and cross-platform support (earlier notes: Modrinth AI policy) but no Bedrock Marketplace evidence in this pass. Do not claim players name specific model or animation faults for Bedrock; no data.

### Gaps
- Reddit r/Minecraft, r/BedrockAddons, r/MCPE, YouTube: not reachable through search in this pass. UNVERIFIED.
- Mojang/Microsoft policy on AI-generated Marketplace content: not found. UNVERIFIED.

---

## 6. Scripting API practice

### Takeaway
Microsoft's published script guidance is event-driven design, cached native calls, filtered queries and batching work across ticks. The principles transfer to Java tick code; the specifics (native/JS boundary cost, `system.runJob`) do not.

### Cited Findings
- Use events with filters instead of per-tick polling ("Avoid checking every frame whether a plant has grown ... when an appropriate event can notify"); filter queries at the call; cache values outside loops; batch large work (example 20 blocks per tick); clean up temporary entities and keep ticking areas small. HIGH. [Learn: Performance in Scripting](https://learn.microsoft.com/en-us/minecraft/creator/documents/scripting/script-performance)
- Bedrock script scheduling is in ticks, and a single-tick spike triggers "watchdog" warnings. HIGH (same page).

### Inferences
- Transferable: event-driven particle and animation triggers (play on event, not each tick), bounded work per tick, caching, caps on spawned particles and entities per effect.
- Does not transfer: native-call overhead rule (Java mod code calls the game directly), `runJob` generators, ticking areas, and any JavaScript allocation advice.

### Gaps
- No numeric budget (ms per tick, particles per tick) is published. UNVERIFIED.

---

## 7. Synthesis for Project Nublar

### Takeaway
Mojang's published pack provides, for the first time in this research, measured vanilla ranges (Bedrock values) for cubes, bones, clip length, key density, walk amplitude, controller blends and particle parameters. Several project assumptions are confirmed; two refinements and four missing checks follow.

### (a) Measured ranges (Bedrock; Java UNVERIFIED)

| Item | Vanilla Bedrock range | n | Confidence |
|---|---|---|---|
| Cubes per ordinary mob | 2 to 33; median 11; p25 8, p75 12 | 41 | HIGH |
| Cubes, large mobs | sniffer 15, warden 10, ravager 12, camel 23, iron golem 8 | 5 | HIGH |
| Bones per mob | 3 to 22; median 9; p25 8, p75 11 | 41 | HIGH |
| Bone depth | 1 to 5; median 3 | 41 | HIGH |
| Texture size | 32x32 to 256x256; ordinary 64x64 or 128x128; sniffer 192x192; breeze 32x32 | 41 | HIGH |
| UV mode | box UV on 100 percent of mob cubes | 41 | HIGH |
| Fractional cube size | 2 of 41 mobs | 41 | HIGH |
| Half-unit origins | about 40 percent of cubes have one; .5 is 13 percent of coordinates | 41 / 225 | HIGH |
| Flat planes (size 0 on one axis) | present in 7 of 15 newest mobs | 15 | MEDIUM |
| Cube rotation | 9 of 41 mobs, 4.9 percent of cubes; 22.5, 45, 90 degrees dominate | 41 | HIGH |
| Inflate | 15 of 41 mobs, 7 percent of cubes; 0.25 and 0.5 common; -0.01 and -0.002 for z-fight | 41 | HIGH |
| Keyed clip length | median 2.0 s; p25 1.12; p75 3.0; max 8 (one-shots longer) | 74 | HIGH |
| Walk cycle length | 0.83 to 2.0 s; median about 1.3 s | 6 | MEDIUM |
| Looping clip length | median 2.0 s; 1.25 to 3.0 | 41 | HIGH |
| Bones animated per clip | median 6; max 11; 25 percent animate 4 or fewer | 136 | HIGH |
| Keys per channel per second | median 2.85; p25 1.62; p75 5.25; cinematic one-shots up to 12 | 74 | HIGH |
| Keys per channel | median 4.9; p25 3.7; p75 6.9 | 74 | HIGH |
| Catmull-Rom share | 34 percent of keys; 65 percent of clips use it somewhere | 74 | HIGH |
| Pre/post discontinuity | 6 percent of keys | 74 | HIGH |
| Loop closure | 82 percent of looping channels exactly closed | 328 | HIGH |
| Key grid | 1/24 s (10 mobs), 0.05 s tick (armadillo, camel), 0.04 s (axolotl) | 16 | HIGH |
| Walk leg swing, keyed | sniffer 35, camel 22.5, armadillo 50, frog 45 degrees (copper golem biped 60); older cosine ravager 22.9; generic template 80 | 6 | MEDIUM |
| Foot lift | 1 to 4 units (sniffer, camel 4) | 4 | MEDIUM |
| Body bob / roll | bob 0.2 to 1 unit; roll 1.75 to 2.5 degrees | 4 | MEDIUM |
| Head pitch in walk | camel +/-2.5; sniffer -1 to 9 | 2 | LOW |
| Ear / tail swing | ear 7.5 to 22.5; tail 5 to 21 degrees | 4 | LOW |
| Blend transition | 0.2 s x46 of 82; 0.1 x19; 0.5 x10 | 82 | HIGH |
| States per controller | median 2; p75 2; max 13 | 180 | HIGH |
| Particle emitter | instant 129, manual 42, steady 21 | 192 | HIGH |
| Burst count | 87 of 110 numeric bursts are 1; 2 to 20 for puffs; 100 to 500 only terrain debris | 110 | HIGH |
| Steady effect cap | 10 to 50 live (crit, totem 48); ambient up to 2000 | 21 | HIGH |
| Particle lifetime (upper bound) | median 2.0 s; p25 1.0; p75 3.0; hit effects 0.2 to 0.5 s; smoke 0.4 to 1.4 s; campfire 5 to 9 s | 110 | HIGH |
| Particle half-size | median 0.125 (quad 0.25 block); chips 0.0375 | 63 | HIGH |
| Size over life | only 19 of 192 | 192 | HIGH |
| Tinted white base | 70 percent | 192 | HIGH |
| Atlas cell | base atlas 128x128 with 8x8 cells; bespoke sheets 16x16 (campfire, sculk soul, geyser), 32x32 (gust, sonic) | 192 | HIGH |
| Flipbook | 8 frames at 8 fps typical; 12 and 16 frames for large; stretched to lifetime in 82 of 85 | 85 | HIGH |
| Material | alpha test style 86 percent; blend 14 percent | 192 | HIGH |

### (b) Scriptable checks (all derivable from the data above; own proposals, untested on the mod)

On `.geo.json` / `.bbmodel`:
1. Cube count within 5 to 33 (flag above 33; large set pieces above 23 need a note). Bones within 3 to 22, depth at most 5.
2. All cube sizes whole numbers; allow size 0 on one axis (plane); allow origin offsets of 0.5; flag any other fraction.
3. Box UV for every cube of a living mob; per-face UV only for flat or oversize pieces.
4. Cube rotation only in multiples of 22.5 degrees; flag a model with more than 10 percent rotated cubes.
5. Inflate only 0.25, 0.5, or -0.01 to 0.01 (z-fight); flag other values.
6. Bone names snake_case, unique, one root; every bone has a pivot set (not the default 0,0,0 for leg or head bones).
7. Texture size is a multiple of 16 and at least the box-UV area of all cubes at 1 texel per unit.

On `.animation.json`:
8. Loop clips: first key equals last key on every channel and last key time equals `animation_length` (82 percent pass in vanilla; fail is flagged, not forbidden).
9. Key times on a single grid: all multiples of 1/24 s, or all of 0.05 s.
10. Keys per channel per second between 1 and 8 for ground/idle clips; flag above 8 outside one-shots.
11. Animated bones per clip at most 11; walk loop 0.8 to 2.0 s.
12. Walk leg swing 20 to 60 degrees on keyed walk (flag 80 and above as the legacy template); foot lift 1 to 4 units; two legs on the same side do not share identical key times.
13. Playback speed: looping walk must have a speed or distance link (`anim_time_update` or the engine's equivalent in GeckoLib 5; check the mod's mechanism first, UNVERIFIED).
14. Blend between layers 0.1 to 0.5 s, default 0.2 s.

On particle definitions (Java mod equivalent fields):
15. Lifetime between 0.2 and 3.0 s for effects; ambient above 3 s only with a documented cap.
16. A burst of 1 to 20 particles; above 20 needs a stated reason; live cap per effect 10 to 50 (ambient up to 200).
17. Sprite cell size is one of 8x8, 16x16, 32x32 and all frames of a flipbook share it; flipbook 3 to 16 frames, stretched to lifetime.
18. Sprite is grey or white, tint set in code; size over life only if the vanilla analogue has it (10 percent do).
19. Hit effects 0.2 to 0.5 s; gravity effects use a drag (vanilla chips use gravity -9.8 and drag 0.5).

### (c) Where NOT to copy Bedrock practice into the Java mod
- Molang, `lerp_mode` names and `anim_time_update` expressions: GeckoLib 5 supports a Molang subset; check exact support (UNVERIFIED) and use the mod's own speed link. The numbers (amplitudes, lengths) transfer, the syntax may not.
- The 128x128 particle atlas and `particles.png` addressing: Java uses one PNG per sprite; copy only the cell sizes (8x8, 16x16, 32x32) after verifying them against Java 26.x (UNVERIFIED).
- Particle `size` is a radius in blocks and Bedrock gravity is in m/s^2; Java values are different units; always rescale and tune in game.
- Box UV limitations (whole-number rounding) are Bedrock rules; GeckoLib on Java can use per-face UV, but vanilla Bedrock shows box UV is the norm for mobs; keep it as a style choice.
- Manual emitters, behaviour pack events, controllers as JSON: the Java mod drives these in code; copy only the pattern (one action = one layer, 0.2 s blend).
- Microsoft's tutorial mobs (80 degree cosine) are not a quality bar.
- Marketplace technical rules, Molang query set, and scripting `runJob` do not transfer.
- "Fractional origins are common" does not make fractional sizes acceptable; do not read the 40 percent figure as permission for 0.3 sized cubes.

### Audit against project rules (docs/minecraft-art-style-guide.md and .claude/rules/animations.md, parts read)
- CONFIRMED: "Mojang has no public art style document" (still none; the published pack is the measurable substitute). "Use as few cubes as possible" (median 11). 1 texture pixel per unit (box UV, sniffer 15 cubes on 192x192). All models cuboid (Mojang mobs are all cuboid). 16x16 effect sprites (Bedrock campfire smoke, sculk soul, geyser are 16x16 cells). White or grey sprites tinted in code (70 percent). Distance-driven cosine as Mojang method (true for the old mobs).
- CONTRADICTED or refined: "no vanilla per-mob numbers are reachable" (earlier note) is wrong for Bedrock values; "distance-driven cosine is the vanilla method" misses that modern mobs (sniffer, camel, armadillo, creaking, frog) are keyed with speed-scaled playback. "All effect sprites 16x16" is too narrow: vanilla Bedrock mixes 8x8 (base atlas), 16x16 and 32x32. Style guide says no particle or entity file was in its sample; this pass fills that gap on Bedrock only.
- MISSING (rules the project lacks, with data): loop closure test (82 percent); key grid test; key density band (1 to 8 per second); walk amplitude band (20 to 60 degrees keyed); blend default 0.2 s; per-effect numbers (burst of 1 median, lifetime 0.2 to 3 s, live cap 10 to 50); cube rotation in multiples of 22.5; whole-number sizes with .5 origins; the "plane" rule for ears and fins.
- Disagreement with the lead's premise: the premise that Bedrock data gives "AI slop" perception evidence is not supported (section 5). Bedrock data gives a measurable bar, not a perception verdict.

### Gaps
- No Java parity check was run; every range needs a Java spot check before the project writes it as a hard rule (a small decompiled-source lookup of vanilla model and particle classes is the route, subject to the lead).
- Walk amplitude ranges rest on 6 keyed walks and 2 Molang walks; the larger sets (cow, pig, wolf, horse, goat) are Molang variable-driven and were not resolved to degrees.
- Bedrock layers (render controllers, materials) and Marketplace requirements not covered.
