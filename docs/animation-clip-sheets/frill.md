# frill: Dilophosaurus frill fold (and the held-open frill)

**Open rows:** Dilophosaurus: fold frill Needs conversion (REPO `fold_frills.dca`). Nothing folds the frill today; the intimidate that opens it is also a conversion (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** after the intimidate display, to close the frill (00_inventory.md), when the target leaves the personal space and the display stops (`docs/plan/feature-specs.md` "Dinosaur behaviour", Conflict: "the clip ends. Then it attacks, or stops if the target left"). The open frill and its hoot belong to the intimidate ("The player: threat displays, detection, keeper memory"); see `threat_display.md`.
**Length and loop:** one-shot, 0.65 to 1 s (inference: a calm fold slower than the 0.45 to 0.65 s open in `films-anim-dilo-frill-01` and `films-jp1-dilo-frill-01`). The blocky fold `minecraft-rift-dilophosaurus-become-calm-01` is 0.52 s. No frill-only clip exists in the mod; `spit` (1.92 s) keys all twelve frill bones (`research_notes/Animation clip references/01_house_numbers.md`; `tools/anim-refs/house_numbers.json`).

## Beats

Mid biped (Dilophosaurus). Both feet planted, unless the fold plays as the animal turns away (then the walk carries the feet).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.24 | jaw | Jaw shuts while the frill stays at full spread (`minecraft-rift-dilophosaurus-become-calm-01`: roots held at ±75° to 0.24 s). Jaw first, frill after (`science-lane-frilledlizard-fold-01`: jaw almost shut at 1.67 s while the edges still hang wide; first-pass time, edited film, not real time). | Head eases toward rest (inference). |
| 0.24 to 0.52 | frill roots | frillLeft1 and frillRight1 swing in from ±75° to about ±17° yaw (`minecraft-rift-dilophosaurus-become-calm-01` 0.52 s). The outer panel folds back about 30° at the same time (same record). | Each next frill bone peaks 2 ticks behind the one before (rule 2). |
| 0.52 to 1.0 | frill tips | frillLeft4 to 6 and frillRight4 to 6 settle last, close along the neck (`science-lane-frilledlizard-fold-01`: edges lie closer by 4.34 s; first-pass time, edited film, not real time). | One small settle, no bounce (inference). |
| Recoil variant, 0 to 0.4 | head | The frill collapses toward the neck as the head recoils; the body wheels round 0.4 s later and springs away (`films-anim-dilo-frill-01` 12.45 s and 12.85 s). | The frill finishes folding during the first steps (inference). |

**Held-open frill (inside the intimidate, for reference).** Open: the folds start out as the head lifts, the edges clear the head at 0.3 s, full span at 0.65 s (`films-jp1-dilo-frill-01`); in the series the frill fans from 2.55 s to full span at 3.0 s as the mouth gapes (`films-anim-dilo-frill-01`). Both panels clear the cheeks by 0.5 s (`minecraft-honeyfrost-dilophosaurus-frill-01`, first-pass time). On a blocky rig the outer panels unfold first (−30° to 0° by 0.24 s), then the roots reach ±75° at 0.52 s (`minecraft-rift-dilophosaurus-become-angry-01`). Hold: the frill stays spread 2.15 s across the film's angles (`films-jp1-dilo-frill-01`) and follows the head sways (`films-anim-dilo-frill-01` 5.45 s). A quiver loop of 0.167 s, about ±5° on the lower panels and −7.5° on the upper, exists only on a blocky rig (`minecraft-jur-dilophosaurus-rattle-01`).

No sound is listed for the fold ("Animations, sounds and visual effects per species" Dilophosaurus sounds); the hoot stops before the jaw shuts (inference).

## Open first

- **Mid biped (Dilophosaurus), video:** `films-anim-dilo-frill-01` (A, frames, timing checked): the fold as a recoil, with the body wheeling away 0.4 s later; series design. Then `films-jp1-dilo-frill-01` (A, frames, timing checked): the 0.65 s open and the spread hold the fold starts from; night and rain, cuts between angles.
- **Fold order:** `science-lane-frilledlizard-fold-01` (B, frames, first-pass): a live frilled lizard shuts the jaw before the frill edges settle; edited film with no time factor, so copy the order, not the 4.3 s. `minecraft-honeyfrost-dilophosaurus-frill-01` (A, frames, first-pass): front three-quarter silhouette of the folded and open frill; the shot cuts before the fold.
- **Blocky files:** `minecraft-rift-dilophosaurus-become-calm-01` (A, file): full spread held 0.24 s, closed in 0.28 s; take the order, not the speed (faster than the 0.45 s open). `minecraft-jur-dilophosaurus-rattle-01` (B, file): the quiver loop.

## Numbers from blocky rigs

- Open, `minecraft-rift-dilophosaurus-become-angry-01`: 2.12 s, 7 bones; roots ±75° yaw at 0.52 s, then X −26° and Z ±27° at 0.68 s; outer panels −30° to 0° by 0.24 s; neck −15°, head 15° at 0.24 s; jaw 25° at 0.52 s.
- Fold, `minecraft-rift-dilophosaurus-become-calm-01`: 0.52 s, 6 bones; roots ±75° to ±17.41°, X −8.61° at 0.52 s; outer panels back to −30° at 0.52 s.
- Rattle, `minecraft-jur-dilophosaurus-rattle-01`: 0.1667 s loop, 4 frill bones, ±5° and −7.49°; jaw held at 45°.
- Mod `spit`: 1.92 s, jaw 79°, neck 60° (01_house_numbers.md). Weak: the Rift files move left and right on the same keys, mirror exact. A game rig opens the frill for about 1.25 s at a kill and closes it before feeding (`parksims-jwe2-dilo-frill-01`, first-pass times).

## Species notes

- **Dilophosaurus:** frillLeft1 to frillLeft6 and frillRight1 to frillRight6, each a chain from neck5; crest1L, crest2L, crest1R, crest2R on the head; neckFlap1 and neckFlap2 on throat4 (model file). At rest the frill lies folded on the neck: the open starts from a narrow neck silhouette (`films-jp1-dilo-frill-01` 0 s). The crests do not move with the frill (inference).

## Code layers

Head look comes back as the fold starts; it eases in, never pops (D403). Neck reach stays off. Tail lag, breathing and footfall bounce stay in code.

## Faults to avoid

- A calm fold as fast as the open (inference; rule 10 is written for whole-body actions).
- The frill shutting before the jaw (rule 3; `science-lane-frilledlizard-fold-01`).
- All six frill bones on one side reaching the folded pose on one key (rule 2).
- The fold built as the open played backward (rule 23).
- A folded frill that cuts into the neck or head cubes (rule 21; check the contact sheet at the folded pose).
- Left and right folding on the very same ticks: offset one side by 2 ticks (inference; rule 16 is written for idle, sit and rest clips).

## Gaps

- No record gives a calm fold speed: the lizard films have no camera-speed factor, the Rift file is fast and the series fold is a recoil. The 0.65 to 1 s length and the tip settle are inference.
- No record shows the Nublar (JP) frill folding in the film; the order comes from the lizard and the series. The quiver in the hold has no film record.
