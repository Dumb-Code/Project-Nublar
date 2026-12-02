# Archie's Dinosaurs and Astemir Re-Lib: particles, shaders and screen effects

Read on 2026-12-02. Read-only study of decompiled code and jar files. Nothing was run from them.

- Astemir Re-Lib 1.2.988, Fabric 1.21.1, decompiled with Mojang names. Paths below start at `com/astemir/astemirlib/re/` (called `A/`).
- Archie's Dinosaurs code: `com/eternal_creations/archies_dino_mod/` (called `AD/`). Assets: `assets/ec_ad/` (called `ec_ad/`).
- Nublar side: Minecraft 26.2, GeckoLib 5.5.6 (NeoForge) and 5.5.5 (Fabric), plan in `docs/plan/engineering-backlog.md` (called "backlog").
- "(INF)" marks my inference. Everything else is read from code, JSON or PNG files.
- The "142 files" in the brief: `assets/ec_ad` has 142 paths that contain "particle". The particle folder holds 107 files: 106 Bedrock `*.particle.json` files and 1 vanilla `dust_pillar.json`. The 29 sprites are in `ec_ad/textures/emitter/`.

## 1. Astemir's Bedrock particle system

### 1.1 What it is

A client-side copy of the Bedrock particle engine with its own Molang compiler, its own sprite atlas and its own GL renderer. Main classes:

| Class | Job |
|---|---|
| `A/client/particle/BedrockParticleManager` | Singleton. Holds configs, live emitters, an emitter pool, the atlases. Ticks and owns the renderer. |
| `A/client/particle/ParticleConfigLoader` | Reload listener. Reads `<path>.particle.json`, packs all textures into own atlas pages of up to 4096 px. |
| `A/client/particle/ParticleEmitterConfig` | Parsed file: `basic_render_parameters`, `curves`, `components`, `events`. |
| `A/client/particle/ClientParticleEmitter` | One emitter and all its particles (fixed pool). Tick, spawn, upload. |
| `A/client/particle/component/ComponentType` | The list of supported components (table 1.2). |
| `A/client/particle/ParticleCurve` | `linear`, `bezier`, `catmull_rom`, `bezier_chain` curves. |
| `A/client/particle/ParticleEvent` | Events: `particle_effect`, `sound_effect`, `sequence`, `randomize`. |
| `A/client/particle/data/ParticleDataBuffer` | Struct-of-arrays float storage per emitter. |
| `A/client/particle/render/...` | Instanced renderer (default) and a "compatibility" renderer that uses the vanilla Tesselator. |
| `A/common/world/particle/ParticleEmitterType` | Server-side id. `spawn(level, ...)` sends a packet; `spawnClient(...)` spawns locally. |

Format version: the loader does not read `format_version` at all. It reads the `particle_effect` object. All 106 Archie files say `1.10.0` (the Snowstorm / Blockbench default).

### 1.2 Supported components (from `ComponentType`)

| Bedrock component | Supported | Notes from the code |
|---|---|---|
| `emitter_local_space` | Yes | position, rotation, velocity flags. |
| `emitter_initialization` | Part | Only `creation_expression`. `per_update_expression` is ignored. |
| `emitter_lifetime_once` / `_looping` | Yes | `active_time` is Molang. `sleep_time` of looping is ignored. |
| `emitter_lifetime_expression` | Part | Only `activation_expression`. `expiration_expression` is ignored. |
| `emitter_lifetime_events` | No | Ignored with no warning. |
| `emitter_rate_instant` | Part | `num_particles` must be a plain integer, not Molang. |
| `emitter_rate_steady` | Part | `spawn_rate`, `max_particles` must be plain integers, not Molang. |
| `emitter_rate_manual` | No | Falls back to the default steady rate (20/s, max 100). |
| `emitter_shape_point`, `_disc`, `_sphere`, `_box`, `_entity_aabb` | Yes | `offset`, `direction` (`outwards`, `inwards`, vector), `surface_only`. Disc `plane_normal` as axis or vector. |
| `emitter_shape_custom` | No | |
| `particle_initial_speed` | Yes | Number or vector. |
| `particle_initial_spin` | Yes | `rotation`, `rotation_rate`. |
| `particle_lifetime_expression` | Part | `max_lifetime` only. `expiration_expression` ignored. |
| `particle_lifetime_events` | No | Ignored. |
| `particle_expire_if_in_blocks` / `_not_in_blocks` | Yes | |
| `particle_kill_plane` | No | |
| `particle_initialization` (per-update and per-render expressions) | No | |
| `particle_motion_dynamic` | Yes | linear acceleration, linear drag, rotation acceleration, rotation drag. |
| `particle_motion_parametric` | Yes | `relative_position`, `rotation`. `direction` not read. |
| `particle_motion_collision` | Yes | `enabled`, `collision_drag`, `coefficient_of_restitution`, `collision_radius`, `expire_on_contact`, `events` with `min_speed`. Sphere test against blocks. |
| `particle_appearance_billboard` | Yes | `size` (Molang), `uv` with `flipbook` (`base_UV`, `size_UV`, `step_UV`, `max_frame`, `frames_per_second`, `stretch_to_lifetime`, `loop`), `facing_camera_mode`. The `direction` block (derive from velocity, speed threshold) is not read; `lookat_direction` uses the velocity in the shader. |
| `particle_appearance_tinting` | Yes | Molang RGBA, `#AARRGGBB` hex, or gradient (array or keyed object) with an interpolant. |
| `particle_appearance_lighting` | Yes | Takes world light at the particle. Without it: full bright. |

Facing modes: all 11 Bedrock modes, plus two own ones (`FIRST_PERSON`, `GUI`). Materials: `particles_opaque`, `particles_alpha` (cut-out, default), `particles_blend`, `particles_add`. Textures: any namespaced PNG, `atlas.terrain` (block sprite from a set `BlockState`), `atlas.items` (item sprite), `atlas.particle` (Astemir's own copy of the vanilla particle sheet, `astemirlib_re:textures/emitter/particles.png`, 128×128).

Molang variables set per emitter and particle: `emitter_age`, `emitter_lifetime`, `emitter_random_1..4`, `particle_age`, `particle_lifetime`, `particle_random_1..4`, and fixed `dig_particle_texture_*` values (0 and 1) for block chips. Curves become `variable.<name>`. I did not audit the Molang function list; Archie's files use `math.random`, `math.cos`, `math.sin`, `math.floor`, `math.pow` and `? :`.

Gaps that hit Archie's own files (found by scan):

| File | Uses | Effect in game (INF from code) |
|---|---|---|
| `coralosaur/coralosaurus_upwater_3`, `_4` | `particle_lifetime_events` (expiration: splash + ripple) | No ripple or rain splash when drops land. |
| `coralosaur/coralosaurus_wake_2` | `emitter_lifetime_events` (creates `wake_4`) | `wake_4` never shows; the code spawns only wake 1, 2, 3, 5. |
| `coralosaur/coralosaurus_upwater_event` | `emitter_rate_manual` | Runs the default 20/s rate instead. It is only called from the dead event above. |
| `rib_bow` | `expiration_expression` | Ignored; emitter is `instant 1`, so no visible change. |

Loader risk: one bad file (parse error or missing file) makes the loader throw at the end of the reload, so all particle configs fail, not only that one.

### 1.3 How emitters are spawned

| Path | Code | Notes |
|---|---|---|
| Animation event on a locator | `A/client/model/core/animation/event/AnimationEvent.Context.spawnParticle(config, locator, scale)` | Client only. Resolves the locator to a `Transform` once, then `createEmitterOnEntity`. |
| Ground variant | `spawnGroundParticle` | Same, plus sets the block under the entity, for `atlas.terrain` files. |
| Block / item variant | `spawnBlockParticle`, `spawnItemParticle` | Sets the state or stack used as texture. |
| From the server | `ParticleEmitterType.spawn(level, pos or builder)` | Sends `PacketEmitterSpawn` (id, position, optional entity id, scale, track-alive flag, block state, item stack) to every player within 90 blocks (`8100` squared, `A/platform/FabricServerNetworkPlatformHelper`). |
| Local client call | `ParticleEmitterType.spawnClient(level, positionSupplier, rotation, scale)` | No packet. Archie uses this from common code inside `isClientSide` checks. |
| Command | `A/common/command/EmitterCommand` | Debug. |

Attach to entity: `createEmitterOnEntity` makes a position supplier from the entity position plus the locator transform, and an alive condition (`!entity.isRemoved()`). The locator offset is fixed at spawn time; the emitter follows the entity body, not later bone motion (INF from `PositionSupplier.ofEntityTransform`; I did not open that class).

Animation keyframes: Astemir's own animation format has an `effects` object with `sound`, `particle` and `timeline` arrays. A `particle` entry has `time`, `locator`, `scale`, `effect`. `AnimationEventTrack` fires events that the clip time passed since last tick, at most 4 per event per tick, also on loops and in reverse. Archie writes almost all tracks in Java (`AnimationEventTrack.of().addEvent(time, ...)`), not in JSON.

### 1.4 Render path

- Hook: one mixin on `LevelRenderer.renderLevel` right at the vanilla `ParticleEngine.render` call (`A/mixin/client/MixinLevelRenderer`). Astemir particles draw in the same slot as vanilla particles.
- Default renderer `InstancedParticleRenderer`: raw OpenGL. One quad mesh, one instance VBO, `glDrawArraysInstanced`. Batches by material × atlas page. Up to 10,000 instances per batch buffer, then it flushes. Own GLSL shader `particle.glsl` does the billboard math, light-map lookup, alpha discard and linear fog.
- `CompatibilityParticleRenderer` (config `particle_compatibility_mode`): vanilla `Tesselator` quads with the vanilla particle shader. Stops after 10,000 quads per frame in total.
- No depth sort. Blend and additive particles draw with depth write off, in emitter order.
- Light: per particle `LevelRenderer.getLightColor` at its block position when the lighting component is present, otherwise full bright.

### 1.5 Caps, culling, LOD, speed

| Measure | Value | Source |
|---|---|---|
| Particles per emitter | `max_particles` (default 100), or `num_particles` for instant. Fixed arrays, slots reused. | `ClientParticleEmitter.setMaxParticleCount` |
| Emitter objects | Pooled in an `ArrayDeque`; swap-remove when dead. | `BedrockParticleManager.tick` |
| Particle data | Struct of float arrays, no object per particle. | `ParticleDataBuffer` |
| Distance cull | Whole emitter skipped beyond 96 blocks from the camera (`9216` squared). | `ClientParticleEmitter.checkForCameraCull` |
| Frustum cull | Per particle, AABB of its size. | `uploadToBuffer` |
| Server send radius | 90 blocks. | Fabric network helper |
| Per-frame quad cap | 10,000 per batch (instanced) or per frame (compatibility). | both renderers |
| Global emitter cap | None found. | |
| LOD (fewer particles far away) | None found. | |
| Vanilla Particles setting (All/Decreased/Minimal) | Not read anywhere in the jar. | grep |
| Tick | 20 Hz; motion uses `exp(-drag/20)` per tick; spawn sub-tick offsets so steady rates look smooth. | `tick`, `spawnParticle` |

## 2. Catalogue of Archie's 106 Bedrock particle files

Totals from the scan: materials `particles_blend` 43, `particles_alpha` 30, `particles_add` 33. Shapes: box 62, disc 16, point 16, sphere 12. Rates: steady 85, instant 20, manual 1. 64 files use curves (137 linear, 44 Catmull-Rom). 87 use tinting, 47 use world lighting, 37 use collision. Facing: `rotate_xyz` 48, `lookat_xyz` 41, `lookat_direction` 11, `emitter_transform_xz` 3, `direction_z` 2, `rotate_y` 1.

Note on rates: most bursts are written as "steady 30 to 100 per second with a small `max_particles`" and a short `active_time`. The real count is then `max_particles` (or rate × active time if smaller).

### 2.1 Groups

| Group | Files (about) | Shape | Count | Emitter time | Particle life | Size (blocks) | Colour / tint | Texture and frames | Motion | Blend | Representative |
|---|---|---|---|---|---|---|---|---|---|---|---|
| A. Smoke-puff dust (steps, stomps, bites, landings, nose steam) | 15 | disc r 0.5 to 1, `surface_only`, outwards; or box 0.3 to 0.5 thrown back (dir z −1) | 2 to 20 (max_particles) | 0.2 to 0.5 s | random 0.5 to 1 s | 0.4 to 0.5 fixed (0.2 nose steam) | grey `#787F7F7F` (47 % alpha) or `#4D7F7F7F` (30 %) fading to `#00FFFFFF` over age; world light on | `smoke.png` 160×16: 10 frames of 16×16, `max_frame` 9, stretched over life | speed 2.5 to 20 out (walk: 0 to 9 back), accel +1 up, drag 1 to 6 | blend | `sculksaur/walk/sculksaur_walk_2` |
| B. Ground chips (block debris) | 17 | box half 0.5 to 3 (flat) or disc | 15 to 100/s, or instant 30 to 100 | 0.2 to 2.5 s | random 2 to 3 s | 0.0375 to 0.075 | none (block colour); light on | `atlas.terrain`, a random quarter of the block sprite | speed 4 to 44 up and out, gravity −24 to −27, drag 3; collision drag 10, bounce 0.2, radius 0.1 | alpha | `sculksaur/run/sculksaur_run_1` |
| C. Glow sparks and drips (embers, lava, sculk spit) | 12 | small box or sphere | 3 to 50/s | 0.5 to 4 s | 0.5 to 1.5 s | 0.04 to 0.6, stretched along velocity by curve 2.46 → 1 | hot gradients by random (red → yellow, cyan, magenta) | `glow_pixel.png` 8×8 cell of a 128 sheet, soft halo | speed 3 to 60, gravity −15 to −24 (or rise +12), drag 3 to 4, `expire_on_contact` | add | `obsidiceratops/agro/obsidiceratops_agro_2` |
| D. Sculk and End magic bits | 14 | point or sphere r 0.2 to 3 | instant 2 to 15, or 4 to 200/s | 0.2 to 3.8 s | 0.3 to 1 s | 0.15 to 0.5 | cyan, purple, by random | `end_dust.png` 252×18 (14 frames of 18, 12 used), `sculk_charge.png` 16×112 (7 frames), `sculk_charge_pop`, `signal.png` 112×16 (7 frames), `glow_pixel_rotated` | mixed; some gravity −4 to −20 | add (charge: alpha) | `chorusoatl/scream/chorusoatl_scream_3` |
| E. Rings, slashes, shock decals | 10 | point | 1 (instant) or 9 to 25/s | 1 to 3 s | 0.2 to 1 s | 0.5 to 4 | white or tinted, fade over age | big strips: `ring.png` 594×66 (9×66), `ring_4.png` 768×128 (6×128), `sonic_explosion.png` 32×512 (16×32), `tail_slash.png` 1280×128 (10×128), `claw.png` 256×64 (8×32), `sculk_raptor.png` 90×15 (6×15), `wind.png` 384×32 (12×32), `projectile_impact.png` 16×80 (5×16) | none, or 6 to 15 along the emitter axis | add (claw: blend) | `sculksaur/attacks/tail/sculksaur_tail` |
| F. Water (bubbles, drops, mist, ripples) | 28 | box up to 4×2×8 around the body | 2 to 100/s | 0.5 to 8 s | 0.5 to 30 s (bubbles long) | 0.1 drops, 0.12 to 0.15 bubbles, 0.5 mist | pale cyan / pink by random | vanilla sheet cell 8×8 (bubble), `bubble.png` 104×104, `smoke_2.png` (white smoke, tinted), `ripples.png` 32×192 (6×32) | Catmull-Rom wobble curves on x and z, rise 3 to 60 × random, drops fall −20 | blend (bubbles add) | `coralosaur/coralosaurus_swim` |
| G. Ambient and idle (flies, Zzz, leaves, stars) | 8 | small box or sphere | 2 to 15/s | 0.4 to 3 s | 1 to 4 s | 0.1 to 0.3 | grey flies, white Z, green leaves, gold stars | `flies.png` 50×150 (3 frames, 12 fps loop), `z.png` 16×16, `leaves.png` 32×8 (4 cells), `stars.png` 42×7 (6×7) | slow; Z rises at 1; leaves fall −7 with spin ±60°/s | blend or alpha | `lushsaur/lushsaur_rest` |
| H. Item and block effects (totem, amber, rib bow) | 5 | point or box | 1 to 5 | 1 s | 0.25 to 2 s | 0.025 to 8 (growing flash) | warm gradients | `light_2.png` 256×256 soft glow, `glow_pixel` | mixed | add | `totem/trophy_place` |

### 2.2 Sprite style (looked at, upscaled)

| Sprite | Style |
|---|---|
| `smoke.png` | 10 frames of 16×16. One lumpy beige-grey cloud (about 3 tones, no outline, no black) that shrinks and splits into 2 to 4 specks, then a single pixel. Very close to vanilla campfire smoke. |
| `smoke_2.png` | Same frames in white, for code or JSON tint. |
| `end_dust.png` | 14 frames of 18×18. A dot grows into an 8-arm white star with a soft grey halo, then shrinks. |
| `signal.png` | 7 frames of 16×16. Sculk-sensor arc that widens and fades. |
| `sculk_charge*.png`, `projectile_impact.png` | 16×16 frames, teal with a 3-tone ramp; rings that break into dashes. |
| `stars.png`, `leaves.png`, `z.png`, `pixel.png` | Tiny, 1 to 2 tones, hard pixels. |
| `glow_pixel.png`, `bubble.png`, `box.png`, `light_2*.png` | Not pixel-scale: a small hard square or ring on a 104 to 256 px canvas with a blurred halo. The halo needs the additive material to look right. |
| `sculk_tentacles_1.png` | 160×3520, 22 frames of 160×160; the largest sprite (50 KB). |

Palette rule seen: dust and smoke are grey or white and get colour from the gradient; magic and lava sprites carry their own colour. Frame counts in use: 3, 4, 5, 6, 7, 9, 10, 12, 16, 22.

## 3. Shaders and post effects

| Part | What it does | Hook | Sodium / Iris risk |
|---|---|---|---|
| `A/client/shader/ShaderManager`, `A/core/graphics/shader/*` | Own GLSL loader with `#include` preprocessor, std140 uniform buffer (`GlobalUniformBuffer`: matrices, time, fog). | reload listener | Own GL programs; bypass vanilla and Iris shader replacement. |
| `shaders/particle.glsl` | Instanced billboards (all facing modes), light map, alpha discard, linear fog. | `LevelRenderer` mixin at particle render | Iris shader packs do not see these particles as particles (INF). Compatibility mode exists for that. |
| `shaders/model_unlit.glsl`, `blit.glsl` | Unlit model pass, full-screen copy. | post engine | |
| `PostProcessEngine` | Copies the scene FBO, runs passes, copies back. Stages: before hand, after hand, after GUI. Uses Iris API (by reflection) only to detect the shadow pass. | `MixinGameRenderer` wraps `LevelRenderer.renderLevel`, injects at the tail of `renderLevel` and `render` | High. Raw `glBlitFramebuffer` on whatever FBO is bound; reads depth format by GL query. Iris uses its own framebuffers. |
| `MeshRenderPass` | Draws registered meshes into a mask target. | post | |
| `BloomPass` | Masked bloom: only geometry drawn into its buffer source glows. 5 mip levels, prefilter, down/up sample, composite. | post | High (extra full-screen passes on top of a shader pack). |
| `DistortionPass` + `ShockwaveEngine` | Screen-space ring distortion. Up to 8 waves. Radius eases out (cubic), force fades by (1−t)². | post | High. |
| `ColoredLightPass` + `ColoredLightEngine` | Up to 32 point or cone lights; volumetric pass with bilateral blur and depth threshold. `getPackedLightAt` also brightens entities and the held item. | post + `MixinEntityRenderer`, `MixinItemInHandRenderer` | High. |
| `A/client/effect/FogManager`, `LightManager` + `MixinFogRenderer`, `MixinLightTexture` | Per-area "atmosphere": fog colour and distance, ambient light colour, eased at 0.1 per tick. | vanilla fog and light-texture mixins | Medium (Iris overrides fog in packs). |

Client config `config/astemirlib_re/client.json`: `particle_compatibility_mode`, `immediate_model_rendering`, `enable_post_processing`, `enable_screen_shake`, `enable_fog_effects`, `enable_lighting_effects`.

Archie uses post effects in one place: the Sculksaur explosion. If post is on, it spawns a teal point light (colour 0, 0.5, 0.5; intensity 20; radius 20; 40 ticks; fade out) and a shockwave (radius 20, thickness 3.5, force 0.8, 40 ticks). If post is off, it spawns the `sculksaur_explosion_6` ring particle instead (`AD/client/particle/effect/SculksaurEffects.explosionFinalEvent`). The fallback-to-particle pattern is the useful lesson.

Port note: Astemir's render code calls `RenderSystem.enableBlend` and raw GL. On 26.2, `RenderSystem.enableBlend` does not exist and `com.mojang.blaze3d.pipeline.RenderPipeline` does (checked with the Minecraft symbol tool). None of this render code would port as is.

## 4. Screen shake

### 4.1 Model (`A/client/effect/shake/ShakeInstance`, `ScreenShake`)

- Each shake is its own instance in a list. The engine sums all instances per axis, then clamps: pitch and yaw ±8°, roll ±12°.
- Trauma: starts at `min(1, intensity)` and falls linearly to 0 over `duration` seconds.
- Power: `trauma ^ traumaExponent` (default 2, so small shakes stay small).
- Noise part: sum of 3 sines, `sin(t)·0.55 + sin(1.73t)·0.3 + sin(2.61t)·0.15`, with `t = time × frequency` (rad/s; default 24 ≈ 3.8 Hz). Each axis has a phase offset and a frequency factor (yaw 0.916, roll 0.791). Amplitude = max angle per axis.
- Spring part: one damped spring per axis (default stiffness 160, damping 18). A "directional impulse" kicks it once at start: pitch gets `front × trauma × impulsePower`, yaw `side × … × 0.6`, roll `−side × … × 1.2`.
- Output per axis = `spring × springWeight × distance + noise × power × distance × noiseWeight × fadeIn`.
- Distance falloff: `(1 − d / radius) ^ falloffExponent` (default 2); 0 past the radius.
- Conditions: `groundOnly` (camera entity's vehicle on ground), `inWaterOnly`, `firstPersonOnly`.
- Defaults: max pitch 2.5°, yaw 2.5°, roll 4°; impulse power 8; noise weight 1; spring weight 0.5; no fade-in.
- Time: real frame time (nanoTime), capped at 0.1 s per frame, paused in pause menus.
- Applied by multiplying the camera rotation quaternion right after `Camera.setup` (`MixinGameRenderer`). It turns the view only, not the player's yaw and pitch.
- Off switch: `enable_screen_shake`. It does not read the vanilla Distortion Effects slider.

### 4.2 Archie's presets (`AD/client/util/ShakeUtil`)

| Preset | Formula and settings |
|---|---|
| `shakeStep(entity, mass)` | radius `min(18, 5 + 2·√mass)`; intensity `clamp(0.4 + log10(1 + 0.2·mass), 0.4, 3)` (trauma caps at 1); 0.3 s; ground only; pure spring; pitch only; linear falloff; impulse front −1 × 40; spring 110 / 12. (INF) Peak pitch dip about 1° at the foot. |
| `shakeTailSlam(entity, i, radius)` | Randomised per call: impulse power 95 to 135, stiffness 220 to 320, damping 5.5 to 8.5, frequency 10 to 16, duration 0.7 to 1.2 s; angles 2.5 / 1.5 / 3°; noise weight 0.3, spring 1; exponent 1.5; ground only; linear falloff. |
| `shakeRoar(entity, dur, i, radius)` | 4 layers: a spring kick (140 / 9, impulse 14, first 0.7 s max) plus three noise layers (68, 81 and 12 rad/s; angles 0.7 to 2.2°; fade-in 0.15 to 0.25 s; exponent 0.7 to 1; falloff 0.7). |
| `shakeUltrasonicScreech` | Mixed noise and spring: frequency 85, angles 0.8 / 1.6 / 1.8°, impulse 80, spring 180 / 14, fade-in 0.03 s. |
| `shakeExplosion(entity, i, radius)` | 3 layers: spring 260 / 7 with impulse 130·g (1.2 s); noise 85 rad/s, angles 5 / 4 / 8°·g (1.6 s); noise 38 rad/s, 3 / 2 / 7°·g (2.8 s). `g = clamp(i, 1, 2.5)`. |

### 4.3 Who calls it

| Animal / moment | Call |
|---|---|
| Sculksaur walk and run steps | `shakeStep(mass 20)` per footstep |
| Sculksaur explosion attack steps | `shakeStep(10)` ×5, then `shakeExplosion(1, radius 20)` |
| Sculksaur roar | `shakeRoar(5 s, 1, 20)` at the jaw frame |
| Sculksaur spawn (boss rise) | `shakeRoar(15 s, 0.85, 15)` |
| Sculksaur death | `shakeTailSlam(1.4, 12)` on body landing (only on ground) |
| Lushsaur steps | `shakeStep(5)` walk/run, `shakeStep(10)` tail swing; none for babies |
| Lushsaur tail stomp | `shakeTailSlam(2, 15)` adult, `(1, 8)` baby; death `(1.2, 8)` |
| Obsidiceratops | `shakeStep(6)` steps, `shakeTailSlam(1, 6)` death |
| Therimoss | `shakeStep(8)` steps, `shakeTailSlam(1, 8)` death, `shakeExplosion(0.85, 10)` on a hit |
| Chorusoatl scream | `shakeUltrasonicScreech(4.5 s, 2, 20)` |

All of these run on the client inside animation events, so no packet is needed.

## 5. How Archie uses all this, by gameplay moment

| Moment | Effects (file → locator) | Shake / sound |
|---|---|---|
| Footsteps (all land species) | Smoke puff (A) at the foot; ground chips (B) under the second foot on runs | step shake, step sound with pitch 0.8 to 1.2 |
| Charge / run trail (Lushsaur) | Ground chips + smoke + moss bits at `ground3` and `moss`, only when run weight > 0.5 and adult | |
| Roar | Spit / drops at the jaw (C), magic rings (D, E), ground chips at the feet | roar shake |
| Bite / beak attack | Smoke ring (A) at the mouth; chips (B) on the ground | |
| Claw attack | `claw.png` slash (E), one particle, 0.2 s | |
| Tail attack | `tail_slash.png` arc (E), 4 blocks wide, flat (`emitter_transform_xz`), local space | |
| Eat / drink | Leaves (G) or magma bits + sparks at the jaw | |
| Rest / sleep | Zzz at the head (Lushsaur); bubbles at head and body (Coralosaur) | |
| Swim / surface / wake (Coralosaur) | Body-size bubble boxes, mist, drops, ripples, from `body_adult` / `body_baby` / legs | |
| Spawn and death | Chips, smoke, sculk tentacles and charge bits from `ground`, `body` | slam or roar shake |
| Projectiles | Trail emitters every tick on the spit entity; impact burst on hit (some by server packet, `TherimossProjectileEntity`) | |
| Blocks and items | Totem place flash and shine, amber ore glow, rib-bow arrow trail, Therimoss claws item hit | |
| Mob effect | `AD/common/effect/MobEffectTracker` spawns an emitter that follows the entity | |

Locators: species models carry named locators (`foot_left`, `foot_left2`, `jaw`, `head2`, `tail`, `ground`, `wart1..12`, `h_tendril1..2`, `claw_attack`, `upwater1..3` ...). Adult and baby get separate locators (`body_adult`, `body_baby`) and some baby-only files (`coralosaur/baby/*`), so baby effects are smaller by data, not by a scale factor. Tracks can carry a condition (`AnimationEventTrack.of(Entity::onGround)`, `AbstractComplexMob::isAdult`).

## 6. Fit check against Nublar

What Nublar already has or has decided (graphify query, then the backlog):

- No particle Java code yet. Only `tools/concept-render/dust_trail.py` (concept renders).
- Backlog F2.3 "Dino VFX" table and rules: D340 dust sprites (4 frames 16×16, campfire style, tinted), D357 ground tint source, D339 / D343 bone positions from GeckoLib, D358 chance-per-tick fallback, D359 slow updates for long-lived particles, D374 walk dust, D398 fade near the camera, D399 roar breath rings, D404 body-impact dust, D406 / D410 ground factors, D324 / D395 / D396 shake rule. Global: D355 glow without shaders, D362 vanilla-style particle JSON per id. BH.1: low-effects switches and the Effects quality preset (D356), D329 pending.
- GeckoLib 5.5.6 (checked in the jar): `AnimationController.setParticleKeyframeHandler` with `ParticleKeyframeData` (`effect`, `locator`). It parses Bedrock-style `particle_effects` keyframes (`effect`, `locator`, `pre_effect_script`, `bind_to_actor`) but spawns nothing itself.
- Vanilla 26.2 (checked): `SingleQuadParticle.setSpriteFromAge(SpriteSet)` exists (flipbook by age). `Options.screenEffectScale()` exists (Distortion Effects slider).
- NeoForge 26.2.0.93 (checked in the jar): `ViewportEvent.ComputeCameraAngles` with `setYaw`, `setPitch`, `setRoll`. In a quick scan of the cached Fabric API jars I found no camera-angle event, so the Fabric side probably needs a small mixin (verify against Fabric API docs first).

### 6.1 Is a small own Bedrock-format runtime realistic?

Yes for a subset, and Astemir shows the shape: about 20 small component classes, one emitter class with struct-of-arrays data, and a renderer. The costly parts are the Molang compiler and the raw GL renderer. The renderer does not port to 26.2, and a raw renderer would also break D355-style shader-pack safety and skip the vanilla Particles setting.

A Nublar version would only be light if it:
1. renders each particle as a vanilla `SingleQuadParticle` spawned through `ClientLevel.addParticle` (so vanilla batching, the Particles setting, fog and shader-pack handling all apply), and
2. reads a fixed subset with no full Molang: numbers, `math.random(a, b)`, `particle_random_1..4`, `particle_age / particle_lifetime`, and linear curves.

Subset that covers every effect in the F2.3 table and every Archie group except the event-driven ones:

| Keep | Drop |
|---|---|
| `emitter_rate_instant`, `emitter_rate_steady` (integers) | `emitter_rate_manual` |
| `emitter_lifetime_once` | looping, expression, lifetime events |
| shapes `point`, `disc`, `box`, `sphere` with `offset`, `direction`, `surface_only` | `entity_aabb`, `custom` |
| `particle_lifetime_expression` (`max_lifetime` as number or random range) | particle events, kill plane |
| `particle_initial_speed`, `particle_initial_spin` | `emitter_local_space` |
| `particle_motion_dynamic` (constant acceleration and drag) | `particle_motion_parametric` |
| `particle_motion_collision` (radius, restitution, drag, `expire_on_contact`) | collision events |
| `particle_appearance_billboard` (`size` with a linear curve over age; `uv`; `flipbook` with `stretch_to_lifetime`; facing `rotate_xyz`, `lookat_direction`, `emitter_transform_xz`, `direction_*`) | `lookat_xyz` (vanilla camera facing is close enough) and other rare modes; Catmull-Rom and Bezier curves |
| `particle_appearance_tinting` (gradient over age; multiplied by a code tint such as the D357 ground colour) | Molang colour expressions |
| `particle_appearance_lighting` | |
| `particle_expire_if_in_blocks` (for bubbles, splashes) | |

Two ways to use Blockbench / Snowstorm authoring without a runtime: (a) an offline converter that turns a `.particle.json` into Nublar's own particle spec or Java constants; (b) the runtime subset above. Both are own code. Which one, and whether artists will author effects at all, is a lead decision (see NEEDS_CONTEXT in the summary). The plan today keeps effect numbers as config values in code, which needs neither.

## 7. VFX reference sheet

One line per rule or number. Source file in brackets. Numbers are Archie's; Nublar's own plan values win where they exist.

- Footstep smoke puff: 2 to 10 puffs, emitter open 0.2 to 0.5 s, life 0.5 to 1 s, size 0.4 to 0.5 block, speed 2.5 to 12 outward from a ring of radius 0.5 to 1, rise accel +1 block/s², drag 1.5 to 6, alpha 47 % → 0 over life, 10-frame smoke stretched over life, world lit, blend [`sculksaur/walk/sculksaur_walk_2`, `chorusoatl/chorusoatl_stomp`].
- Walk dust thrown back: box 0.5 × 0.5 at the foot, direction (±0.25, 0, −1), speed 0 to 9 back, max 5 puffs, drag 1 [`sculksaur/walk/sculksaur_walk_1`].
- Light impact puff (bite, landing): alpha 30 % start, speed 10 to 20, drag 4 to 6, max 10 to 20 [`chorusoatl/chorusoatl_land`, `chorusoatl_bite`].
- Nose steam: max 4 puffs, size 0.2, speed 2, drag 1, 47 % light grey [`obsidiceratops/agro/obsidiceratops_agro_4`].
- Ground chips: size 0.0375 to 0.075, one quarter of the block sprite, life 2 to 3 s, gravity −24 to −27, drag 3, bounce 0.2, collision drag 10, radius 0.1 [`sculksaur/run/sculksaur_run_1`].
- Heavy landing chips: instant 30 to 100, box half 2 to 3, speed up to 44 [`sculksaur/spawn/sculksaur_spawn_3`, `lushsaur/lushsaur_attack3`].
- Spark streak: size 0.04 wide, length × 2.46 at birth easing to × 1, speed 3 to 18, gravity −24, drag 4, `expire_on_contact`, additive [`obsidiceratops/agro/obsidiceratops_agro_2`].
- Drink drips: 8/s for 0.5 s, size 0.04, life 0.5 to 1.5 s, gravity −24, drag 4, bounce 0.2 [`obsidiceratops/drink/obsidiceratops_drink`].
- Plant bits from the mouth: 15/s for 0.4 s, size 0.15, life 1.5 to 2 s, gravity −7, spin ±60°/s, random of 4 leaf cells, cut-out [`lushsaur/lushsaur_eat`].
- Zzz: 2/s for 2 s, size 0.3, life 1 to 2 s, speed 1, accel +1, grey-white fade [`lushsaur/lushsaur_rest`].
- Sleep bubbles: 3 to 6/s, size 0.12 to 0.15, life 2 to 15 s, Catmull-Rom side wobble, dies in blocks [`coralosaur/coralosaurus_sleep_head`].
- Water ripple: 6 frames of 32×32, flat on the surface, size 0.5, life 0.7 s [`coralosaur/coralosaurus_upwater_event`].
- Splash drops: 15 to 30/s, size 0.1, speed 15 up, gravity −20, stretched along velocity, bounce 0.01 [`coralosaur/coralosaurus_upwater_3`].
- Roar ring: 9 to 12 rings/s while open, life 0.5 s, speed 6 to 15 forward, size 0.5 to 3, `direction_z` facing, additive, 7-frame ring growing [`lushsaur/roar/lushsaur_roar_2`, `chorusoatl/scream/chorusoatl_scream_1`].
- Roar spit: 15/s for 1.5 s, size 0.12 stretched, speed 3 to 18, gravity −35, drag 3, dies on contact, cyan to blue [`lushsaur/roar/lushsaur_roar`].
- Claw slash: 1 particle, 8 frames of 32×32, life 0.2 s, size 1.5 [`therimoss/attack/therimoss_attack_1`].
- Tail swipe arc: 1 particle, 10 frames of 128×128, life 0.5 s, 4 blocks wide, flat, local to the tail [`sculksaur/attacks/tail/sculksaur_tail`].
- Big shock ring: 1 particle, 6 frames of 128, life 1 s, size 2 × curve [`sculksaur/attacks/explosion/sculksaur_explosion_6`].
- Flipbook rule: frames in one row or column, `stretch_to_lifetime` true for one-shot effects; fixed fps only for loops (flies 12 fps) [all files].
- Frame size rule: small effects 7 to 18 px frames; big decals 32 to 160 px frames [sprites in `ec_ad/textures/emitter/`].
- Dust colour rule: sprite grey or white, colour from the tint gradient; alpha starts 30 to 47 %, ends 0 [`smoke.png`, `smoke_2.png`].
- Material rule: dust and smoke blend; chips, leaves and drops cut-out; glows, rings and magic additive [scan totals].
- Fallback rule: when a heavy effect is off, spawn a cheap particle version instead of nothing [`SculksaurEffects.explosionFinalEvent`].
- Distance: whole emitter skipped beyond 96 blocks; server sends within 90 blocks [`ClientParticleEmitter`, Fabric network helper]. Nublar plan: 32 blocks.
- Step shake: radius `min(18, 5 + 2√mass)`, 0.3 s, pitch-only spring dip of about 1°, ground only, linear falloff [`ShakeUtil.shakeStep`].
- Roar shake: 4 layers, about 0.7 to 2.2° per axis, fade-in 0.15 to 0.25 s, radius 15 to 20 [`ShakeUtil.shakeRoar`].
- Shake caps: sum clamped to ±8° pitch and yaw, ±12° roll; defaults 2.5° pitch, 4° roll (same start values as Nublar D395) [`ScreenShake`, `ShakeInstance.Properties`].

## 8. Ideas

| Idea | Where | Verdict | Nublar counterpart or gap | Effort |
|---|---|---|---|---|
| Full Bedrock particle runtime (Molang, events, own renderer) | `A/client/particle/*` | LEAVE | Duplicates the vanilla particle engine; renderer cannot port to 26.2; skips the vanilla Particles setting | L |
| Bedrock-subset reader onto vanilla particles, or offline converter, for Blockbench / Snowstorm authoring | §6.1 | Lead decision | Real gap only if artists author effects; plan keeps numbers in code config | M |
| Instanced raw-GL particle renderer | `InstancedParticleRenderer`, `particle.glsl` | LEAVE | Vanilla `ParticleEngine` batching; shader-pack risk; D355 | L |
| Own particle atlas pages | `ParticleConfigLoader` | COVERED | Vanilla particle atlas plus `particles/<id>.json` (D362) | – |
| Flipbook played by age, stretched to life | billboard flipbook | COVERED | `SingleQuadParticle.setSpriteFromAge` (D340 already uses it) | – |
| Tint gradient over age times a code tint | `ParticleTintComponent` | COVERED | Own particle class sets colour and alpha each tick; D357 tint | S |
| Size curve over age | billboard `size` + curves | COVERED | Own particle class (`quadSize` per tick) | S |
| Block chips from the ground block | `atlas.terrain` files | COVERED | Vanilla `minecraft:block` particle (`BlockParticleOption`); D340 chose dust sprites, chips only if the lead wants them for stomps | – |
| Bouncy collision and `expire_on_contact` for drips | `ParticleMotionCollisionComponent` | TAKE (small) | Vanilla particles stop on collision but do not bounce or die on contact; add to the drip and spit particle classes | S |
| Velocity-stretched streaks (`lookat_direction`) for spit and drops | shader facing modes | TAKE (small) | Own `SingleQuadParticle` that stretches its quad along velocity; for roar spit and drips in F2.3 | S |
| Flat ground decals (`emitter_transform_xz`) for ripples and slash arcs | ripple, tail slash | TAKE (small) | Own particle that renders a horizontal quad; for F2.3 ripples and footprints (plan says "particles or decals") | S |
| Particle keyframes with locator in clips | Astemir `effects.particle` | COVERED | GeckoLib 5.5.6 `setParticleKeyframeHandler` (effect + locator); plan uses footstep and `body_impact` keys plus D339 bone listener | – |
| Effects follow the entity while alive | `createEmitterOnEntity` | COVERED | F2.3 spawns on the client tick from bone positions; projectiles draw their own trail | – |
| Server spawn packet with a 90-block radius | `PacketEmitterSpawn` | COVERED | Plan: effects run on the client from synced state, no packet; vanilla `ServerLevel.sendParticles` if ever needed | – |
| Per-emitter particle cap and pooled data | `max_particles`, `ParticleDataBuffer` | COVERED | Fixed puffs per footstep, D358 per-animal cap, vanilla engine limits | – |
| Distance and frustum cull | `checkForCameraCull`, `uploadToBuffer` | COVERED | Plan: effects within 32 blocks; D359; vanilla frustum handling | – |
| Fail-soft loading (one bad file never breaks all) | `ParticleConfigLoader` throws for all | TAKE (rule) | Rule for any Nublar data loader: log and skip the bad entry | S |
| Trauma shake with squared power and distance falloff | `ShakeInstance` | COVERED | D324, D395, D396 (Nublar's start values equal Astemir's defaults) | – |
| Ground-only shake (no shake while the player is in the air or flying) | `Properties.groundOnly` | TAKE (proposal, lead decides) | Not in D324; one condition in the shake code | S |
| Footstep as a short pitch-only spring dip, roar as noise | `ShakeUtil.shakeStep`, `shakeRoar` | TAKE (proposal, lead decides) | D324 uses noise only; a pitch dip reads as weight; tune in playtest | S |
| Shake mass formula `radius = min(18, 5 + 2√m)` | `ShakeUtil.shakeStep` | LEAVE | Nublar sets range per species in the task plan (D395) | – |
| Apply shake to the camera, not the player | `MixinGameRenderer` | COVERED | D324; NeoForge `ViewportEvent.ComputeCameraAngles`; Fabric likely a small mixin (verify) | S |
| Bloom pass for glows | `BloomPass` | LEAVE | D355: glow looks lit without shaders | – |
| Shockwave screen distortion | `DistortionPass` | LEAVE | Shader-pack risk; D399 breath rings are particles | – |
| Fallback to a particle when an effect is off | `SculksaurEffects.explosionFinalEvent` | COVERED | Effects quality preset (D356) and switches; keep the pattern in mind for the Low preset | – |
| Coloured dynamic lights | `ColoredLightEngine` | LEAVE | No Nublar plan item; shader-pack risk | – |
| Per-area fog and ambient light | `FogManager`, `LightManager` | LEAVE | Outside the asked areas and no plan item | – |
| Separate baby effect files and locators | `coralosaur/baby/*`, `body_baby` | COVERED | Nublar scales puffs by body size (D374, F2.3) | – |
| Soft-halo glow sprites on big canvases | `glow_pixel.png`, `light_2.png` | LEAVE | Not pixel-consistent; Nublar style is 16×16 campfire style (D340) | – |
