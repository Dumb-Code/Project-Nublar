# Wave 1: Astemir Re-Lib 1.5.3

Done 2026-12-19. The library Archie's Dinosaurs runs on: animation, models, particles, camera effects, shaders, codecs, world generation.

## License

`fabric.mod.json` says CC0-1.0, but the bundled `LICENSE_Astemir Re-Lib` is MIT (copyright 2026 Astemir). Treated as MIT: Nublar may copy and adapt the code, keeping the copyright notice.

## What was done

- Decompiled (Vineflower 1.12.0) and renamed with Yarn 1.21.1 names (7,653 ids; nested classes now resolve too, after a fix to `yarn_lookup.py`).
- 4 Sonnet 5.5 cataloguers (medium), at most 2 at once: 555 files, 2.8 MB of text.
- Coverage check by script: PASS for every group.
- 1 Opus 5.5 coverage review (medium) of a seeded 10 % sample (57 files): 2 missed, 4 wrong rows, miss rate 1.9 % (the pilot's first pass ran up to 27 %). The controller made the fixes directly; no fix agents.
- 1 Opus 5.5 verdict pass (medium), with the old-research check.

## Rows and verdicts

| Group | What | Files | Rows | in plan | improves plan | decision | later | not a fit | plumbing |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| A | Particles, client effects | 102 | 201 | 19 | 15 | 1 | 0 | 166 | 0 |
| B | Rendering, shaders, client mixins, maths | 140 | 209 | 13 | 5 | 0 | 8 | 183 | 0 |
| C | Model and world code | 120 | 151 | 48 | 6 | 0 | 11 | 85 | 1 |
| D | Core, codecs, actions, networking, assets | 193 | 187 | 19 | 4 | 0 | 18 | 130 | 16 |
| **All** | | **555** | **748** | **99** | **30** | **1** | **37** | **564** | **17** |

Most "not a fit" rows: Nublar already gets the feature from GeckoLib or vanilla, or it needs its own shaders (D355 rules them out). Most "later" rows: riding on a bone (R04).

New decision for the lead: A-146, should a roar's shake kick come from the animal's side, so the player feels where it is?

## Best finds

1. Hatchling footstep pitch 2.5 is clamped by vanilla to 2.0 (`SoundEngine.calculatePitch`): cap the scale or give young animals higher sounds (F2.1 part A).
2. On Fabric the server cannot find a section part by id (`ServerLevel.getEntityOrPart` knows only dragon parts), so a middle-click on a part fails (F2.1 part B).
3. A solid part must not collide with its own dinosaur; vanilla `canBeCollidedWith(Entity)` allows it. GameTest: a walking T. rex is not blocked by its own back (F2.1 part B).
4. Reversed walk clips must still fire footstep keys; a key at tick 0 fires on the first tick; at most 4 repeat fires a tick (F2.3).
5. Soft-clamp the summed camera angles with limit × tanh(v / limit), so a herd plus a roar never over-tilts the view (F2.3).
6. During a crossfade only the higher-weight clip fires events: the fix for the plan's open doubled-footsteps question (F2.3).
7. F3+B shows section-part boxes on both loaders (vanilla draws only dragon parts) (F2.1 part B).
8. Air trails: smooth between points, head at the tip every frame, taper, cut on jumps and teleports (F2.3).
9. Footstep dip as a damped spring (about 8 Hz, damping 0.65) whose peak is solved to D490's 1° (F2.3).
10. Start values for D411's gait band: walk to run from 1.15 to 1.85 × walk speed, idle to walk from 6 % to 70 % (F2.3).

Full lists: `verdicts/A.md` to `D.md`.

## Old research

Of the 31 "improves plan" and "decision" rows, the 2026 study of Archie's 1.0.8 with Astemir 1.2.988 covered 0, mentioned 13 (named but never reached the plan) and missed 18.

## Measured cost

| Step | Cost |
|---|---:|
| Catalogue (4 Sonnet) | $9.59 |
| Coverage review (Opus) | $3.14 |
| Verdicts (Opus) | $4.51 |
| Controller (Opus) | $2.55 |
| **Astemir** | **$19.80** |

About $0.71 per 100 KB of text, against $1.0 per 100 KB for the pilot's cataloguing alone and $58 for the whole pilot. The Yarn-named code from the start and fewer agents removed the fix passes. At this rate wave 1 projects lower than the pilot's $5,500 estimate; the next sources will show whether it holds.

## Left open

- A-146 needs the lead's answer.
- Smaller review points not changed: some row kinds outside the brief's list, and `META-INF/MANIFEST.MF` both cited and in Plumbing.
