# walk: walk cycle (fix and export rows only)

**Open rows:** Gallimimus: Needs conversion. Agent fix (D345): each foot slides 5 to 7.5 px forward when it lands, and a foot sinks about 1 px into the ground; the clip check finds both. Velociraptor (Sorna): Needs export (JP3 file `walk`, bones match). The Nublar raptor `move.walk` is Done (`research_notes/Animation clip references/00_inventory.md`; Art list).
**Plays when:** movement ("Animations, sounds and visual effects per species" "Why each clip is needed"). Walk starts at 0.05 blocks per tick (start value); walk and run mix by speed once D292 sets the speeds (D411; engineering backlog, clip wiring).
**Length and loop:** loop. Gallimimus `move.walk` 1.875 s, 29 bones, body 3.5°, neck 13°, head 8°, tail 7°; Velociraptor Nublar `move.walk` 0.96 s (`research_notes/Animation clip references/01_house_numbers.md`). The JP3 `walk` is not measured there; read its length in the file.

## Gait research (already done; do not redo)

- Biped walk footfalls: left 0.00, right 0.50; duty factor 0.60 to 0.70; both feet down for 2 × DF − 1 of the cycle (`research_notes/Animation resources and tools for Beta/06_movement_science.md`, footfall templates).
- Foot-slide rule: clip stride L = S / DF, no-slide speed L / T, and the planted foot stays fixed for DF × T (06_movement_science.md, the foot-slide rule).
- Gallimimus walk at Froude 0.1 to 0.25: 1.4 to 2.2 m/s, stride 2.2 to 2.9 m, cycle 1.3 to 1.6 s. Velociraptor: 0.7 to 1.1 m/s, stride 0.5 to 0.7 m, cycle 0.7 to 0.8 s (06_movement_science.md, Froude ladder and species rows).
- Ostrich: the head holds still in space at a walk, then thrusts forward; the swing shank swings a little outward (`research_notes/Animation resources and tools for Beta/08_live_animal_reference.md` B4, B1). The catalogue adds only tier B walks: big theropods (`documentaries-wwd25-torvo-walk-01`, `documentaries-lop-rex-courtwalk-01`, `minecraft-mcmv-tyrannosaurus-walk-01`) and a CG Gallimimus walking head-low (`films-ct-galli-sniff-01`). None of them bears on the foot fix.

## Gallimimus fix (D345)

- No new motion. Keep the artist's poses and timing (D331: fixes with no new motion are agent work; guide section 1, item 4).
- Plant the feet with Blockbench IK and "Bake Inverse Kinematics": an IK pole per leg and a null path that closes the loop (Art list, planted feet). Legs: `legUpperLeft` → `legMiddleLeft` → `legLowerLeft` → `footLeft`, and the right side, from `root` (01_house_numbers.md).
- Slide: after the fix each foot stays fixed from touchdown to lift-off. Sink: the lowest point of a planted foot sits on the ground line.
- Pass: the clip check in the unit tests finds no slide and no sink (D344), and the loop ends on its first pose ("Animations, sounds and visual effects per species" quality bar).
- The fix changes the clip fingerprint, so the Gallimimus footstep sound rows come back for review by design (`docs/superpowers/plans/2026-11-05-sound-pipeline.md`).

## Velociraptor Sorna export

Export the JP3 file `walk` as it is; its bones match the JP3 model (Art list, Sorna). Run the clip check on it (D344) and report any slide or sink it finds; changing the motion is not part of an export.

## Code layers

Footfall bounce (D347), breathing (D338), head look (D333), tail lag (D403), body lean and foot placement on slopes ("Species core"): all code, none in the keys.

## Faults to avoid

- Hiding the slide by changing the clip speed or stride instead of planting the feet (D345; guide section 6: no foot slide).
- Moving a pose while fixing the feet (guide section 1, item 4).
- Keying a body dip at each footfall (rule 13).
