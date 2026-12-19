# Verdicts, group A: client particles and client effects (Astemir Re-Lib 1.5.3)

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (line numbers below), `docs/plan/feature-specs.md`, `docs/codebase-analysis.md` 12.8, the old report `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md`. Vanilla 26.2 checked through the minecraft-modding tools where a row says so (`SingleQuadParticle.FacingCameraMode` has only `LOOKAT_XYZ` and `LOOKAT_Y`).

License: the bundled license is MIT (copyright 2026 Astemir). Where a row is worth taking, Why says copy-and-adapt (keep the notice) or use a Nublar or vanilla mechanism.

Plan context for this group: Nublar draws every planned effect with vanilla particles and its own particle classes (F2.3 "Scope: Dino VFX", backlog 5167-5336), with no own shader or post-processing (D355, backlog 85; D491). The 12.8 study left the Bedrock particle runtime, bloom, distortion and fog out. Screen shake is D324, D395, D396, D489, D490 (backlog 5199).

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| A-001 | not a fit | D355; backlog 5334 | — | Config of the library's own particle renderer; Nublar uses vanilla particles and the BH.1 low-effects switches. |
| A-002 to A-005 | not a fit | 12.8 "left out" | — | Bedrock component registry, hooks and local-space flags of the own particle runtime; vanilla particles cover every planned effect. |
| A-006 | in plan | backlog 5215 | F2.3 (M2) | Rate spread over client ticks with a fraction carried over is the plan's "spawn on the client tick, not per frame". |
| A-007 to A-012 | not a fit | 12.8 "left out" | — | Bedrock JSON burst, expressions, lifetimes, events, billboard size and atlas UV: data format of the own runtime. Vanilla particle classes set these in code. |
| A-013 | in plan | D340; backlog 5252 | F2.3 (M2) | Flipbook by age is vanilla `SpriteSet` by age, as the D340 dust plays its frames. |
| A-014, A-015 | not a fit | 12.8 "left out" | — | Static-upload test and facing field of the own renderer. |
| A-016 | improves plan | backlog 5238, 5249 | F2.3 (M2) | Dry particles (dust, plant bits, blood drips, saliva) should die when their world position enters a water cell; the plan only drops water sprites on dry cells. Use Nublar's own particle tick (a fluid-state test), no copy needed. |
| A-017 to A-020 | not a fit | 12.8 "left out" | — | Initial speed, spin, lifetime and timeline events of the JSON runtime; vanilla `Particle` fields cover them. |
| A-021 | not a fit | — | — | Full-bright default of the own runtime; vanilla `SingleQuadParticle` samples world light, which dust and blood need at night. |
| A-022, A-023 | in plan | backlog 5238 | F2.3 (M2) | One bounce at 10 to 20 % speed is the plan's rule for blood drips, plant bits and chips (12.8 took it from this class). |
| A-024, A-025 | not a fit | 12.8 "left out" | — | Molang dynamic and parametric motion of the own runtime. |
| A-026 | not a fit | D357; backlog 5252 | — | Gradient tint data format; Nublar's dust tint comes from the vanilla `TerrainParticle` colour source. |
| A-027, A-028 | not a fit | 12.8 "left out" | — | JSON shape fields and point shape. |
| A-029 to A-031 | improves plan | D501, D504; backlog 5236, 5240 | F2.3 (M2) | Trap to avoid: the JSON sphere direction is a normalised cube pick (corner-biased) and box faces are not area-weighted. Saliva "in a scattered direction" and the spit splash "outward in all directions" should pick uniform directions (z uniform in -1..1, angle uniform, as A-078); write it in plain Nublar code. |
| A-032 | in plan | D404; backlog 5273 | F2.3 (M2) | Samples along the body box are the death burst that "spreads along the body's length". |
| A-033 to A-040 | not a fit | 12.8 "left out" | — | Shape direction, effect file format, texture ids, curves, compiled pipeline, procedural config, component lookup and JSON reload of the own runtime. |
| A-041 | not a fit | — | — | Own particle atlas pages; vanilla stitches particle sprites into its particle atlas. |
| A-042 to A-047 | not a fit | — | — | Bedrock curve types; Nublar particle values are code constants and config keys. |
| A-048 to A-051 | not a fit | 12.8 "left out" | — | Particle event types (spawn effect, play sound, sequence, randomize) of the JSON runtime; clip events start Nublar effects and sounds. |
| A-052 to A-054 | not a fit | — | — | Particle manager, registration and atlas upload of the own runtime. |
| A-055 | in plan | backlog 5230 | F2.3 (M2) | An emitter bound to a live entity that dies with it is Nublar's own following emitter (vanilla `TrackingEmitter` cannot stop early). |
| A-056 | in plan | D357 | F2.3 (M2) | Block sprite from the model's particle sprite is the vanilla `TerrainParticle` source D357 uses. |
| A-057 | in plan | backlog 5215 | F2.3 (M2) | Vanilla particles already tick at 20 TPS and interpolate by partial tick. |
| A-058 to A-060 | not a fit | — | — | Integration, swap-remove death and emitter loops of the own runtime; vanilla `Particle.tick` does the same job. |
| A-061 | improves plan | D504; backlog 5240, 5246 | F2.3 (M2) | Sub-tick spawn offset: particles spawned in one tick from a moving source (the spit glob's trailing flecks, dust from a running animal) should be spread along the tick's travel and pre-aged by (1 − f) × 0.05 s, so they do not clump in one puff per tick. Copy-and-adapt the idea into Nublar's particle spawn helper. |
| A-062, A-063 | not a fit | — | — | Spawn transforms and render upload of the own runtime. |
| A-064 | in plan | backlog 5232 (32-block line) | F2.3 (M2) | Nublar limits listener effects to 32 blocks; vanilla particle spawning has its own distance gate. |
| A-065 | in plan | backlog 5249 (water budget); 5221 | F2.3 (M2) | Per-emitter caps are the water budget and the "at most once per tick" emitter rule. |
| A-066 to A-068 | not a fit | — | — | Lighting sample, Molang variables and spawn defaults of the own runtime. |
| A-069 | not a fit | backlog 5246 | — | Trails attached to particles; Nublar's only trail is the air trail on a striking bone. |
| A-070, A-071 | not a fit | — | — | Emitter sprite lookup and state hooks of the own runtime. |
| A-072 | not a fit | — | — | Structure-of-arrays particle store is the own runtime's core; vanilla particle objects are what BH.1 measures. |
| A-073, A-074 | not a fit | — | — | Accessor API and module arrays of the own runtime. |
| A-075, A-076 | not a fit | — | — | Code-side value and colour curves over age; a Nublar particle class computes size and alpha over age in a few lines. |
| A-077 | not a fit | — | — | Fluent shape API of the own runtime. |
| A-078 | improves plan | backlog 5236, 5240 | F2.3 (M2) | The correct uniform sphere pick (z uniform, theta uniform, cbrt fill) is the formula A-029 asks for; folded into that point. |
| A-079 to A-083 | not a fit | — | — | Box, disc, cone, line and entity-box code shapes; no planned effect needs a shape library. |
| A-084, A-085 | not a fit | — | — | Gravity and drag modules; vanilla `Particle` has `gravity` and `friction`. |
| A-086 to A-089 | not a fit | — | — | Vortex, orbit, attract and turbulence forces; no planned dinosaur effect swirls or homes. |
| A-090 | in plan | backlog 5238 | F2.3 (M2) | Same bounce as A-022. |
| A-091 | improves plan | backlog 5238 | F2.3 (M2) | Same point as A-016, and it shows the trap: the JSON expire test used emitter + local position, the code test the world position. Test the particle's world position. |
| A-092 | improves plan | D504; backlog 5240 | F2.3 (M2) | The spit's "short streaks that fall behind it" and flung saliva read better as a velocity-aligned stretched quad (length = size + speed × k). Vanilla 26.2 `SingleQuadParticle.FacingCameraMode` has only `LOOKAT_XYZ` and `LOOKAT_Y`, so the Nublar particle class builds its own quad; copy-and-adapt the stretch rule. |
| A-093 | not a fit | — | — | Additive and opaque materials of the own renderer; plan effects use vanilla translucent and opaque particle types. |
| A-094 to A-096 | not a fit | D355; BH.3 backlog 8610 | — | Instanced GPU renderer with a shader-pack fallback; Nublar draws through vanilla pipelines that Iris already handles. |
| A-097 to A-105 | not a fit | — | — | Fluent code builder of the own runtime (spawning, lifetime, size, colour, flipbook, forces, sub-emitters, hooks). |
| A-106, A-107 | not a fit | backlog 5246 | — | Four ribbon shapes and UV modes; the air trail is one camera-facing fading strip. |
| A-108 | in plan | backlog 5246 | F2.3 (M2) | Trail defaults (lifetime 0.4 s, 512 points); Nublar sets 6 points, 0.25 block, translucent. Reference only. |
| A-109 to A-111 | not a fit | — | — | Width curves, glow core and sampling flags beyond the planned plain strip. |
| A-112 | not a fit | backlog 5222 | — | 4,096-trail pool; Nublar's clean-up rule already drops idle effect buffers after 100 ticks. |
| A-113 | not a fit | D355 | — | Post-process trail pass. |
| A-114 | not a fit | — | — | Growing ring buffer; Nublar's trail holds a fixed 6 points. |
| A-115 | improves plan | backlog 5246 | F2.3 (M2) | Air trail: cut (restart) the trail when the tip jumps more than a set distance in one sample (teleport, chunk resend), and skip samples closer than a minimum length, so no long streak crosses the screen. Copy-and-adapt. |
| A-116 | improves plan | backlog 5246 | F2.3 (M2) | Air trail: draw the head from the tip's interpolated position each frame, not from the last tick sample, so the strip never lags behind the claw or tail tip. |
| A-117 | in plan | backlog 5246 | F2.3 (M2) | Point expiry is the plan's fixed point count with a fade. |
| A-118 | not a fit | — | — | Per-point light sampling; a swipe lasts under half a second. |
| A-119, A-120 | not a fit | — | — | Runtime multipliers and per-trail cull of the trail manager. |
| A-121 | improves plan | backlog 5246 | F2.3 (M2) | Air trail: 6 tick samples of a fast tail swing draw a polygon; subdivide with centripetal Catmull-Rom between stored points (subdivision by angle, about 0.06 rad each) so the arc is smooth. Copy-and-adapt the spline. |
| A-122 | improves plan | backlog 5246 | F2.3 (M2) | Air trail: clip the oldest segment by interpolating toward the first live point, so the tail end shrinks smoothly instead of popping off one point per tick. |
| A-123 | improves plan | backlog 5246 | F2.3 (M2) | Air trail: taper the width to a point at the tail and round the head, so the strip reads as motion blur, not a flat ribbon. Same package as A-115 to A-122; one task line. |
| A-124, A-125 | not a fit | — | — | Side-vector and UV per section for the four trail modes; the plan's strip only faces the camera. |
| A-126 | not a fit | — | — | Drift and sine turbulence on trail points; fantasy energy look. |
| A-127 | in plan | backlog 4226 (culling box) | F2.3 (M2) | Trail bounds come inside the animal's posed culling box. |
| A-128 to A-135 | not a fit | D355 | — | Native GPU strip with its own shader, HDR packing, glow layers, generated soft-edge textures, first-person pass and renderer choice; the plan draws the strip with a vanilla translucent render type. |
| A-136 | in plan | backlog 8547 | BH.1 (Beta hardening) | Client switches for shake and effects are the BH.1 low-effects switches; Nublar has no fog, lighting or post-processing to switch. |
| A-137 to A-143 | not a fit | backlog 5199 | — | Generic effect envelope (fade-in, hold, fade-out, hand-over, weight); Nublar's shake is one level that decays, and nothing else needs envelopes. |
| A-144 | in plan | D324; backlog 5199 | F2.3 (M2) | Noise shake scaled by level squared is D324; Astemir's 11 Hz and 1.6 / 1.0 / 1.1° are reference for the playtest. |
| A-145 | improves plan | D490; backlog 5199 | F2.3 (M2) | Footstep dip: drive it as a damped spring (about 8 Hz, damping ratio 0.65) whose kick is solved so the visible peak equals the set degrees (D490's "about 1°"), so the tuned number is what the player sees. Copy-and-adapt the closed-form peak. |
| A-146 | decision | D324, D489; backlog 5199 | F2.3 (M2) | Should a roar's shake kick come from the animal's side (a T. rex roaring on the left rolls the view left), so the player feels where it is? |
| A-147 | in plan | D395 | F2.3 (M2) | Falloff (1 − d ÷ r)² is D395 word for word. |
| A-148 | in plan | D489 | F2.3 (M2) | Ground-only shake for steps is D489. |
| A-149 | in plan | D324 | F2.3 (M2) | The level falls to 0 in about 1 s. |
| A-150 | improves plan | D324, D490; backlog 5199 | F2.3 (M2) | The plan caps the noise level at 1 but sets no cap on noise plus footstep dips summed from a whole herd. Soft-clamp the summed camera angles with limit × tanh(v ÷ limit), so a passing Brachiosaurus herd under a roar never hard-clips or over-tilts. Copy-and-adapt. |
| A-151, A-152 | not a fit | D355 | — | World-positioned post effects and their GPU slots. |
| A-153 to A-157 | not a fit | D355 | — | Shockwave screen distortion: own post shader; Nublar has no such effect. |
| A-158 | not a fit | — | — | Field-of-view effect; nothing in the plan zooms the view, and D396 keeps camera effects tied to the vanilla Distortion setting. |
| A-159 to A-162 | not a fit | — | — | Scripted effect timelines; Nublar effects start from clip events and synced state. |
| A-163 to A-165 | not a fit | — | — | Envelope-driven client sounds; vanilla `AbstractTickableSoundInstance` covers a fading loop. Trap noted: with no hold and no fade-out the sound holds forever. |
| A-166 to A-172 | not a fit | D355 | — | Custom fog engine; no fog is planned. |
| A-173 to A-176 | not a fit | D355, D491 | — | Lightmap brightness and tint override. |
| A-177 to A-184 | not a fit | D491 | Unassigned backlog (coloured flash row) | Coloured dynamic lights and the light voxel grid: own shaders, ruled out now; the D491 row keeps the idea. |
| A-185 to A-201 | not a fit | D355 | — | Full-screen filters (chromatic split, colour, depth of field, hit arc, frost edge, grain, glitch, lens, letterbox, radial blur, blur, fades, speed lines, vignette, wave) and their stacking: own post-processing. |

## Summary, group A

201 rows.

| Verdict | Count |
|---|---|
| in plan | 19 |
| improves plan | 15 |
| decision | 1 |
| later | 0 |
| waits for art | 0 |
| not a fit | 166 |
| plumbing | 0 |

Decision and improves-plan rows, best first:

1. A-150 (improves): soft-clamp the summed shake (noise plus every footstep dip) with tanh, so a herd plus a roar never over-tilts the view.
2. A-121, A-116, A-122, A-123, A-115 (improves): air trail quality: Catmull-Rom subdivision, live head, smooth tail clip, taper, cut on a jump.
3. A-145 (improves): footstep dip as a damped spring whose solved peak equals D490's set degrees.
4. A-061 (improves): sub-tick spawn offset for flecks and dust from a moving source.
5. A-092 (improves): velocity-stretched quads for spit streaks and flung saliva (vanilla 26.2 has no such facing mode).
6. A-016, A-091 (improves): dry particles die on entering water, tested at the world position.
7. A-029 to A-031, A-078 (improves): uniform direction picks for saliva and the spit splash; avoid the corner-biased cube pick.
8. A-146 (decision): directional roar kick.

## Old research

The earlier study (Archie's 1.0.8 with Astemir 1.2.988: `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md`, `docs/codebase-analysis.md` 12.8, `research_notes/Archies Dinosaurs and Astemir Re-Lib/`), searched for each point. Covered: the study put the point into the plan. Mentioned: the notes name it but it did not reach the plan. Missed: not found.

| ID | Old research | Where |
|---|---|---|
| A-016, A-091 | mentioned | note 02 lines 50, 264 list the expire-in-blocks component for bubbles; no rule for Nublar particles in water |
| A-029 to A-031, A-078 | missed | — |
| A-061 | mentioned | note 02 line 112 (sub-tick offsets), not taken |
| A-092 | mentioned | note 02 line 313 proposed velocity-stretched streaks (TAKE small); audit 08 line 27 and 09 line 152 doubted it and it never reached the plan |
| A-115, A-116, A-121 to A-123 | missed | the 1.2.988 notes have no ribbon trail manager; the air trail rule came from elsewhere |
| A-145 | mentioned | note 02 line 176 and D490 took the spring dip; the solved exact peak is new |
| A-146 | mentioned | note 02 line 176 describes the directional impulse; never raised to the lead |
| A-150 | mentioned | report section 5 and note 02 lines 172, 298 give the hard ±8° and ±12° clamp as reference; no total cap in the plan |

Counts, group A (16 rows): covered 0, mentioned 7, missed 9.
