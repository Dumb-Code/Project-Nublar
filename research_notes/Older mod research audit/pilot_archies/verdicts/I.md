# Verdicts, group I: mixins, networking, platform, utilities, handlers, server config, structure code, creative tab, trigger

Plan base: `m1/fossil-to-egg`, up to D930. "Backlog" = `docs/plan/engineering-backlog.md` line; "hitbox design" = `docs/dinosaur-hitboxes-and-movement-design.md`. Armour, weapons, the trader, totems and the boss are left out (`docs/codebase-analysis.md` 12.8, report section 3). Riding is R04 with no design yet (D487).

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| I-001 to I-006 | not a fit | 12.8 §3 | — | Bow arrow flag, underwater flight, arrow trail, boss wart hit checks and bow zoom. |
| I-007 | not a fit | backlog 7972 (jigsaw with `beard_thin`) | — | Beardifier mixins for custom structure pieces; Nublar's digsites use vanilla jigsaw terrain adaptation. |
| I-008 | in plan | D498 | F2.0, F2.5, F2.6 (M2) | Breaking a protected block near a creature angers it; D498 raises stress when a habitat is wrecked and makes parents defend a nest. |
| I-009, I-010, I-013, I-034, I-047, I-048, I-056 | plumbing | — | — | Accessors and invokers. |
| I-011, I-012, I-014, I-016 to I-021, I-026 to I-029, I-038 to I-041 | not a fit | 12.8 §3 | — | Arrow damage type, armour set effects, two-handed weapon rules, claw wall slide, mod effects and an attack cooldown gate. |
| I-015 | later | D783; backlog 8848 | R04 (Release 1) | Keys that act only in a context (mounted attack keys on the attack and use buttons): reference for R04's mounted attacks; Nublar's call-off key is already a remappable key. |
| I-022 | not a fit | — | — | Click a chest on a mob's body by locator angle. |
| I-023, I-070 | in plan | D439 | M0.B00 (M0, done) | The server sends its server config to each client on join; Nublar's server file is sent to clients so progress bars match. |
| I-024, I-094 | later | D727; BD-9 | Unassigned backlog (tablet field guide) | A scan every 40 ticks for creatures in sight within 25 blocks fires a "spotted" trigger: reference for filling the field guide from what each player sees. |
| I-025 | not a fit | — | — | Range check compares a distance with a squared distance, so range never fails; a bug. |
| I-030 to I-032 | not a fit | — | — | Handlers saved in `level.dat` through mixins; vanilla `SavedData` does this job. |
| I-033 | later | D487 | R04 (Release 1) | Third-person camera moved back for a large mount; vanilla 26.2 has the `camera_distance` attribute (`Attributes.CAMERA_DISTANCE`), so R04 needs no camera mixin. |
| I-035 | not a fit | — | — | Thrown-block projectile drawn attached. |
| I-036, I-046 | later | D487 | R04 (Release 1) | The mount draws its rider in its own pass (so the rider follows the posed saddle bone), with upright name tags; reference for R04. Vanilla `getPassengerRidingPosition` is the first thing to try. |
| I-037 | not a fit | — | — | Guidebook opens its screen. |
| I-042 to I-045 | not a fit | — | — | Sea creature tows a boat on a lead. |
| I-049 to I-052 | in plan | D06; backlog 4347, 4353, 4393 | F2.1 (M2) | Part entities that forward damage, are not tracked by `ChunkMap`, live in a per-level map and join entity queries; Nublar's section parts do the same on both loaders. |
| I-053 | improves plan | hitbox design 286 to 308; backlog 4353 | F2.1 (M2) | A melee hit on a part costs the held weapon durability and runs its post-hit effects on the parent; Nublar's part rules cover damage, sweeps and potions, but no line says that a hit on a part wears the weapon and applies its enchantment effects as a hit on the dinosaur does. Add it with a GameTest. |
| I-054 | in plan | hitbox design 941 (debug hitbox renderer) | F2.1 (M2) | Parts drawn with F3+B. |
| I-055, I-057 to I-061, I-098 | not a fit | 12.8 §3 (boss) | — | Boss summoned by a Warden, its cooldown, settings and spawn-site rule. |
| I-062 to I-064 | in plan | D721; backlog 8012 | F4.1 (M4) | An NPC that appears near a player once, with save data; Nublar's paleontologist visits each player once after the first fossil. |
| I-065 | plumbing | — | — | Platform service layer. |
| I-066 | plumbing | — | — | Network registration. |
| I-067, I-099 | not a fit | backlog 8007 (dialogue text in the screen, no voice) | — | NPC lines posted to chat as a player-style message with a voice. |
| I-068, I-072 | not a fit | — | — | The client decides a hit on a boss wart and the server trusts it. |
| I-069, I-074 | not a fit | backlog 9032 (park list "never loads a chunk") | — | Pet list and a teleport that loads a chunk at a position the client sends; Nublar's park list never loads a chunk. |
| I-071 | later | D761 | R04 (Release 1) | Add or open a chest on a mount by packet: reference for mount storage. |
| I-073 | in plan | backlog 7999 | F4.1 (M4) | Dialogue choices sent to the server, which opens trades. |
| I-075 | later | D487 | R04 (Release 1) | Mounted attack packet with a server cooldown: reference for R04's two mounted attacks. |
| I-076 | not a fit | 12.8 §3 | — | Armour ability packet. |
| I-077 to I-079 | in plan | M0.B00; D436 | M0.B00 (M0, done) | JSON config with defaults and per-creature stat records; Nublar has its config foundation and species data files. |
| I-080 | not a fit | — | — | Helper that clears blocks for a wall attack. |
| I-081 | plumbing | — | — | Tooltip placeholder helper. |
| I-082, I-092, I-093, I-095, I-096 | plumbing | — | — | Registry holder, processor registration, creative tab, access transformer and build metadata. |
| I-083 to I-089, I-091 | not a fit | D165, D166; backlog 7972 | — | Creature site and crater structures with custom placement and processors; Nublar's digsites use vanilla jigsaw and processors first. |
| I-090 | later | backlog 9049; H-240 | Unassigned backlog | A processor puts one raw amber block into each surface fossil skeleton: reference with H-240 for a surface fossil find, built on vanilla `minecraft:fossil`. |
| I-097 | not a fit | — | — | Every arrow tick scans every client entity; a performance slip. |

## Summary

99 rows.

| Verdict | Rows |
|---|---|
| in plan | 15 |
| improves plan | 1 |
| decision | 0 |
| later | 9 |
| waits for art | 0 |
| not a fit | 59 |
| plumbing | 15 |

### Decisions and improvements, best first

1. I-053 (improves): a melee hit on a section part wears the weapon and applies its post-hit effects as a hit on the dinosaur does.
