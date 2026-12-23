# run: run cycle (fix and export rows only)

**Open rows:** Gallimimus: Needs conversion. Agent fix (D345): a foot sinks about 1 px into the ground. Velociraptor (Sorna): Needs export (JP3 file `run`, bones match). The Nublar raptor `run` is Done (`research_notes/Animation clip references/00_inventory.md`; Art list).
**Plays when:** chase, pack hunt and flight; the Gallimimus runs from threats (Art list). Run starts at 0.2 blocks per tick (start value); walk and run mix by speed once D292 sets the speeds (D411; engineering backlog, clip wiring).
**Length and loop:** loop. Gallimimus `run` 0.79 s, 67 bones, body 12.8°, neck 33.7°, head 11.9°, tail 19.5°; Velociraptor Nublar `run` 0.71 s (`research_notes/Animation clip references/01_house_numbers.md`). The JP3 `run` is not measured there; read its length in the file.

## Gait research (already done; do not redo)

- Grounded run: left 0.00, right 0.50, duty factor 0.50 to 0.55, no air phase. Aerial run: duty factor below 0.50, air time 1 − 2 × DF (`research_notes/Animation resources and tools for Beta/06_movement_science.md`, footfall templates).
- Gallimimus: grounded run before an aerial run, with an aerial phase at top speed (06_movement_science.md; `research_notes/Animation resources and tools for Beta/08_live_animal_reference.md` species table).
- Ostrich at a run: head height nearly constant while the neck S absorbs the body's rise and fall; body near horizontal, wings half open; a foot stays planted about 0.2 s; the swing foot travels low and lands far ahead of the hip (08_live_animal_reference.md V2). Head level with the neck extended at speed (B4).
- Gallimimus flight on film: neck near vertical in a tight S, head level and high, tail straight back (`films-jp1-galli-startled-run-01`, B).
- Velociraptor: tail stiff up and down, swinging sideways in phase with the legs (06_movement_science.md).

## Gallimimus fix (D345)

- No new motion; keep the artist's poses and timing (D331; guide section 1, item 4).
- Plant the feet with Blockbench IK and "Bake Inverse Kinematics", an IK pole per leg and a null path that closes the loop (Art list, planted feet). Legs `legUpperLeft` to `footLeft` and the right side, from `root` (01_house_numbers.md).
- Sink: the lowest point of a planted foot sits on the ground line. A foot off the ground in an air phase is not a sink (inference).
- Pass: the clip check in the unit tests finds no sink and no slide (D344); the loop ends on its first pose ("Animations, sounds and visual effects per species" quality bar). The changed clip fingerprint brings its footstep sound rows back for review by design (`docs/superpowers/plans/2026-11-05-sound-pipeline.md`).

## Velociraptor Sorna export

Export the JP3 file `run` as it is; its bones match the JP3 model (Art list, Sorna). Run the clip check (D344) and report any slide or sink; the export changes no motion.

## Code layers

Footfall bounce (D347), breathing and panting (D338), head look (D333), tail lag (D403), body lean and feet on slopes ("Species core"): all code, none in the keys.

## Faults to avoid

- Lifting the whole body or adding an air phase to clear the sink (D345: the fix plants the foot; guide section 6: no foot slide).
- Moving a pose while fixing the feet (guide section 1, item 4).
- Keying a body dip at each footfall (rule 13).
