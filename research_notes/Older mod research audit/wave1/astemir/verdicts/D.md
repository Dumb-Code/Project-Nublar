# Verdicts, group D: common core, networking, actions, codecs, common mixins, shaders and assets (Astemir Re-Lib 1.5.3)

Plan read: `docs/plan/engineering-backlog.md` on `m1/fossil-to-egg` (line numbers below), `docs/plan/feature-specs.md`, `docs/codebase-analysis.md` 12.8, the old report. Vanilla 26.2 checked through the minecraft-modding tools: `ServerLevel.getEntityOrPart(int)` (line 1415) resolves entity ids for packets such as pick-item (`ServerGamePacketListenerImpl` line 737) and knows only Ender Dragon parts; `SoundEngine.calculatePitch` clamps to 0.5-2.0.

Plan context: config is Forge Config API Port TOML with Nublar's own screen (backlog 448, 542-548; D434). Networking is vanilla custom payloads (D263). The F2.1 pose state is server-owned, carried in spawn data, with an explicit action id per name (D744). Riding is R04 (D487).

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| D-001, D-002 | plumbing | — | — | Mod id helper and codec registration at init. |
| D-003 | not a fit | — | — | Dead example-mod loader behind a system property. |
| D-004 | in plan | backlog 8846 | R04 (Release 1); F2.1 (M2) | Server accepts a client action request only for the sender itself: Nublar's payload checks (sender owns the animal, reach, rate) follow the same rule. |
| D-005 | later | D487 | R04 (Release 1) | Dismount request with a client-given child id; warns that the R04 riding design must check ownership on the server. |
| D-006 | not a fit | backlog 4396 | — | Rig preload at server start; Nublar bakes clip tables at build time. |
| D-007 | in plan | backlog 4342-4345 | F2.1 part B (M2) | Current action state sent when a player starts tracking: spawn data carries the pose state. |
| D-008, D-009 | plumbing | — | — | Command tree and packet registration. |
| D-010 | not a fit | backlog 542-548; D434 | — | Own client TOML file; Nublar uses Forge Config API Port. |
| D-011 to D-013 | not a fit | — | — | Eager init of the library's render systems, reload order of its own reloaders, GPU setup. |
| D-014 | not a fit | — | — | Tick order of the library's effect engines. |
| D-015 | in plan | backlog 5222 | F2.3 (M2) | Effect state dropped on a level change and on disconnect. |
| D-016, D-017 | not a fit | — | — | Shutdown clean-up and global clock of the library. |
| D-018 | in plan | backlog 4342-4345, 4452 | F2.1 part B (M2) | Clients play from the synced start tick with an offset, no echo. |
| D-019, D-020 | not a fit | backlog 5218 | — | Action rebuild packet and server-sent emitter spawns; Nublar sends no packet per effect. |
| D-021 | later | D487 | R04 (Release 1) | Attachment packet retried once when the child is not yet known: a riding sync detail. |
| D-022, D-023 | not a fit | BH.3 backlog 8599 | — | Entity Model Features and OptiFine bridges for the library's own model renderer; GeckoLib renders Nublar models. |
| D-024 | not a fit | D355; backlog 8610 | — | Shader-pack detection to skip own post passes; Nublar has none and tests Iris in BH.3. |
| D-025 to D-027 | not a fit | 12.8 "left out" | — | Attachable and vanilla model part extensions. |
| D-028 | improves plan | backlog 4327-4333 | F2.1 part A (M2) | Same point as B-008: vanilla clamps pitch to 0.5-2.0, so the planned 2.5 hatchling footstep pitch plays at 2.0. |
| D-029 | not a fit | — | — | Tracking sound instance; vanilla `EntityBoundSoundInstance` follows a moving animal. |
| D-030, D-031 | not a fit | — | — | In-memory PNG texture and resource helpers. |
| D-032 to D-041 | later | D487; backlog 8949 | R04 (Release 1) | Client wiring for riders on a bone: sneak dismount, frame cache, eye and view vectors, camera modes, head limits, pose stack. Riding reference. |
| D-042, D-043 | not a fit | — | — | World-render flag and scripted action sequences. |
| D-044 | in plan | backlog 4342 | F2.1 part B (M2) | A timed action with id, start tick and loop is the synced pose state. |
| D-045 | in plan | backlog 4450 | F2.1 part B (M2) | "Start if not playing" and "restart" are the plan's two calls. Trap noted: Astemir's force-play skips the condition, then fades out at once. |
| D-046 | in plan | backlog 4932 | F2.3 (M2) | Clip speed from a value is the swim clip rate rule. |
| D-047, D-048 | in plan | backlog 4451 | F2.1 part B (M2) | The server ends a clip; a hold clip stays on its last frame until the server clears it. |
| D-049 | not a fit | — | — | Query helpers of the action system. |
| D-050 | in plan | D403 | F2.3 (M2) | Eased fade weights are the layer fades. |
| D-051, D-052 | not a fit | — | — | Action evaluator hook and block-entity action targets. |
| D-053 | in plan | D744 | F2.1 part B (M2) | Trap: Astemir sends registration-order ids. Nublar uses an explicit id per lower-case action name, never the ordinal. |
| D-054 to D-057 | not a fit | — | — | Player action factories, client-predicted actions, holder ticking and the player mixin; Nublar actions are server-owned and players get none. |
| D-058 | in plan | D436 | M0.B00 (M0) | Unknown registry entry errors with a path: a broken species file falls back and the log names it. |
| D-059 | not a fit | D434 | — | Self-healing TOML config manager; Forge Config API Port already writes commented TOML. |
| D-060 | in plan | backlog 4321 | F2.1 part A (M2) | `/action ... play` is Nublar's operator `debug pose <action or clip>` command. |
| D-061, D-062 | not a fit | — | — | `/emitter` and `/attach` commands for library systems Nublar does not use. |
| D-063 to D-065 | not a fit | D165, D166; 12.8 | — | Territory regeneration command and its terrain rules. |
| D-066 to D-072 | not a fit | — | — | Block-entity and player extensions, per-holder transform systems, item conditions, entity predicates and position suppliers. |
| D-073 | improves plan | D762; backlog 4382-4392 | F2.1 part B (M2) | Same point as C-090: parts must not collide with or push their own parent and siblings. |
| D-074 to D-079 | later | D487 | R04 (Release 1) | Rider positioning on a bone, mount rules, attachment save, physics off, eye and view overrides, tick hooks: riding reference. Their broad Entity mixins are a warning for the R04 design (prefer vanilla passenger hooks). |
| D-080 | in plan | D762; backlog 4386 | F2.1 part B (M2) | Clearing the floating kick counter for an attached player is the plan's "a stander does not count as floating". |
| D-081 | not a fit | — | — | Global cache on vanilla `CubeVoxelShape` coordinates; a performance mod's job, not Nublar's. |
| D-082 | plumbing | — | — | Accessor mixins. |
| D-083 to D-087 | not a fit | D165, D166; 12.8 | — | Territory worldgen mixins. Trap noted: D-087 cancels `markPosForPostprocessing` for every chunk. |
| D-088 | in plan | backlog 4353-4356 | F2.1 part B (M2) | Parts are never tracked or sent as entities; clients rebuild them from the parent id. |
| D-089 | in plan | backlog 4393 | F2.1 part B (M2) | Parts added to `Level.getEntities` results. |
| D-090 | improves plan | backlog 4355 | F2.1 part B (M2) | The plan forwards a use or an attack on a part to the parent, but not a spectator's click: a spectator who clicks a section part must spectate the parent (`ServerPlayer.setCamera`), or the camera sits on a fake entity. Add it to the forward list with a GameTest. |
| D-091 | improves plan | backlog 4353-4355 | F2.1 part B (M2) | On Fabric the server must find a part by id: vanilla 26.2 `ServerLevel.getEntityOrPart` knows only Ender Dragon parts, and the pick-item packet (middle-click) uses it. A middle-click on a section part should act as on the parent. Name the hook in the Fabric part mixin set; NeoForge `PartEntity` covers it. |
| D-092 | in plan | backlog 4347-4356 | F2.1 part B (M2) | A non-saved part entity sized from the layout and placed each tick. |
| D-093 | not a fit | — | — | Own particle and trail render injection. |
| D-094 | in plan | D744 | F2.1 part B (M2) | Enum ordinals on the wire are the trap D744 avoids. |
| D-095, D-096 | not a fit | backlog 5218 | — | Emitter spawn and attachment packet formats. |
| D-097, D-098 | plumbing | — | — | Resource registry and load phases. |
| D-099 to D-120 | not a fit | D263, D434 | — | Own codec framework, JSON and TOML readers and writers, atomic file write, field aliases, reflective auto codecs, annotations and type tokens; vanilla `Codec` and Forge Config API Port do these jobs. |
| D-121 to D-123 | not a fit | — | — | Functional helpers, cached supplier and reflection helpers. |
| D-124 | in plan | D328 (open, lead decides) | F2.1 part B (M2) | "Active if drawn in the last 2 frames" is the skip-if-not-drawn proposal already in front of the lead as D328; not raised again. |
| D-125 | plumbing | — | — | Platform service layer. |
| D-126 | not a fit | — | — | Server asset override folder; data packs and resource packs already override Nublar data. |
| D-127 | plumbing | — | — | Fabric registration of resource holders. |
| D-128, D-129 | not a fit | — | — | Emitter broadcast radius and packet recipients; vanilla entity tracking sends Nublar's synced data. |
| D-130 to D-132 | plumbing | — | — | Renderer, attribute, platform and part-creation helpers. |
| D-133 to D-181 | not a fit | D355 | — | GLSL: uniform block, fog, blit, depth of field, unlit and glTF model shaders, particle and trail shaders, bloom, coloured light, volumetrics, blurs, screen filters, fades, speed lines, vignette, wave, shockwave and distortion mask. Nublar has no own shaders. |
| D-182 | not a fit | 12.8 "left out" | — | Steve and Alex rigs for player animation. |
| D-183 | not a fit | — | — | The library's particle atlas sheet. |
| D-184 to D-187 | plumbing | — | — | Mixin configs, access widener, mod metadata and optional-class registration. |

## Summary, group D

187 rows.

| Verdict | Count |
|---|---|
| in plan | 19 |
| improves plan | 4 |
| decision | 0 |
| later | 18 |
| waits for art | 0 |
| not a fit | 130 |
| plumbing | 16 |

Improves-plan rows, best first:

1. D-091: Fabric section parts must resolve through `ServerLevel.getEntityOrPart`; middle-click on a part acts as on the parent.
2. D-090: a spectator's click on a part spectates the parent.
3. D-073: same as C-090 (no part-parent collision).
4. D-028: same as B-008 (pitch clamp).

## Old research

Same sources and terms as group A.

| ID | Old research | Where |
|---|---|---|
| D-028 | missed | — (same point as B-008) |
| D-073 | missed | — (same point as C-090) |
| D-090 | missed | — |
| D-091 | missed | — |

Counts, group D (4 rows): covered 0, mentioned 0, missed 4.

All groups (31 "improves plan" and "decision" rows): covered 0, mentioned 13, missed 18.
