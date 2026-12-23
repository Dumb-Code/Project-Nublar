# threat_display: warning before an attack

**Open rows:** Velociraptor: threat screech Placeholder (stand-in today: `roar`, the pack call clip). Dilophosaurus: intimidate with the frill open Needs conversion (REPO `intimidate.dca`). Tyrannosaurus: snarl (extra) Needs export (rex file `snarl`, 3 bones) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** a player or rival that the animal will attack; the answer follows when the clip ends (`docs/plan/feature-specs.md` "Dinosaur behaviour", Conflict; "The player: threat displays, detection, keeper memory"). The Velociraptor leader screeches, then the pack attacks; the screech is its own clip and sound, apart from the pack call ("Animations, sounds and visual effects per species", "Dinosaur behaviour"). The Dilophosaurus plays the intimidate with a hoot; if the player stays, it spits ("Animations, sounds and visual effects per species", "The player: threat displays, detection, keeper memory"). The T. rex snarl is a short warning (00_inventory.md).
**Length and loop:** one-shot; the warning lasts as long as the clip ("The player: threat displays, detection, keeper memory"). The stand-in Velociraptor `roar` is 2.75 s; Dilophosaurus `spit` is 1.92 s (`research_notes/Animation clip references/01_house_numbers.md`). Small biped 2.5 to 3 s (`parksims-pk-raptor-guardnest-02` 5.9 to 7.7 s, `films-jp3-raptor-threat-01`; inference: two clocks joined); blocky display 2 s (`minecraft-fa-velociraptor-display-01`). Mid biped 5 to 7 s: rise, pause, frill snap and hold (`films-anim-dilo-frill-01` 0 to 6.8 s). Big biped snarl 4 to 6 s (`craft-deadsound-rex-guardnest-01` 6.3 to 11.3 s, first-pass times).

## Beats

**Small biped (Velociraptor screech).** Both feet planted; no step in the hiss (`parksims-pk-raptor-guardnest-02`).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.8 | head | Head comes down and forward and pauses about 0.8 s (`parksims-pk-raptor-guardnest-02` 5.9 s); a straighter neck presents the head low (`science-wdfw-goose-threat-01`). This is the dip (rule 6). | Blocky: lower body −32.5° at 0.625 s, neck 40° at 0.667 s (`minecraft-fa-velociraptor-display-01`); keep the body under the head's move (rule 17). |
| 0.8 to 1.45 | jaw | Jaw opens to about 45° over 0.4 to 0.65 s (`films-jp3-raptor-threat-01` 0 to 0.4 s, opening partly off camera; `parksims-pk-raptor-guardnest-02` 6.7 to 7.35 s). Screech starts with the jaw. | Arms spread ±67.5° at 0.29 s and ±87.5° at 1.125 s on the blocky rig (`minecraft-fa-velociraptor-display-01`). |
| 1.45 to 2.15 | head | Hold the open jaw: the head swings across toward the pack 0.2 s after full gape, then the muzzle lowers and turns away 0.7 s after it (`films-jp3-raptor-threat-01` 0.6 s and 1.1 s). | Hold drifts 1 to 3° (rule 9). Tail curves high on the rear raptor (same record, 1.95 s). |
| 2.15 to 2.8 | jaw | Jaw narrows as the neck draws in (`parksims-pk-raptor-guardnest-02` 7.7 s); head back 0.3 to 0.5 s after the jaw shuts (rule 3; inference for the timing). | Quills lower last (inference). |

**Mid biped (Dilophosaurus intimidate).** Feet planted; the records show no step before the snap.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 2 | head | Frill folded; the head rises toward the target, comes level at 0.7 s and pauses about 1.3 s (`films-anim-dilo-frill-01`). | Body still. |
| 2 to 2.55 | head, chest | Head draws back and the chest straightens: the anticipation (`films-anim-dilo-frill-01` 2.0 s). | Tail lifts a little (inference). |
| 2.55 to 3.0 | frill | Frill halves fan out to full span in 0.45 to 0.65 s (`films-anim-dilo-frill-01` 2.55 to 3.0 s; `films-jp1-dilo-frill-01` 0 to 0.65 s); the mouth gapes as the frill reaches full span (`films-anim-dilo-frill-01` 3.0 s; `science-perez-martinez-lizard-frill-01`). Hoot starts here. | frillLeft1 to 6 and frillRight1 to 6 peak 2 ticks apart from root to tip (rule 2): six bones span 0.5 s, inside the 0.45 to 0.65 s open (inference). |
| 3.0 to 7 | head | Hold: wide gape inside the spread frill, held 0.5 s or more (`films-jp1-dilo-frill-01` 2.3 s); the head sways side to side and the frill follows (`films-anim-dilo-frill-01` 5.45 s); the muzzle turns and rises in front of the frill (same record, 6.8 s). A frilled lizard holds about 1.5 s before it surges (`science-field-lizard-threat-01`). | Body still; only frill and head perform (rule 17). |
| end | | Hands over to `spit` or to the frill fold clip; the intimidate does not fold the frill itself ("The player: threat displays, detection, keeper memory"; inventory `frill` row). | |

**Big biped (Tyrannosaurus snarl).** Both feet planted.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1 | head | Head turns to the threat in about 1 s (`craft-deadsound-rex-guardnest-01` 6.3 s, first-pass time). | Body follows late (rule 1). |
| 1 to 2 | jaw | Jaw opens wide, about 50°, head level and thrust forward (`craft-deadsound-rex-guardnest-01` 7.3 s, first-pass time; Isle "Aggressive", `actiongames-isle-rex-call-03`). A timed rex face-off takes 1 s to open the jaw (`craft-billnguyen-rex-display-01` 3.15 to 4.15 s). Snarl sound starts with the jaw. | Muzzle tips up slightly as the jaw parts (`craft-billnguyen-rex-display-01`). |
| 2 to 4.7 | jaw | Hold about 3 s with small drift (`craft-deadsound-rex-guardnest-01` 8.0 s, first-pass time). | |
| 4.7 to 5.7 | jaw | Jaw closes in about 0.85 s (`craft-billnguyen-rex-display-01` 4.7 to 5.55 s); the head draws back (`craft-deadsound-rex-guardnest-01` 11.3 s, first-pass time). | Head lands after the jaw (rule 3). |

## Open first

- **Small biped:** `parksims-pk-raptor-guardnest-02` (A, frames, timing checked): a raptor hiss: head down, 0.8 s pause, jaw open over 0.65 s, 0.35 s at widest, no step. Then `films-jp3-raptor-threat-01` (B, frames, timing checked): the JP3 screech, gape about 45°, the head swings toward the pack with the jaw open; the opening is off camera and the quills cannot be read; skip the second raptor's sidestep. Blocky: `minecraft-fa-velociraptor-display-01` (A, file), arms spread; check its 32.5° body drop against rule 17.
- **Mid biped:** `films-anim-dilo-frill-01` (A, frames, timing checked): the whole intimidate in daylight: rise, pause, draw back, frill snap, sways, fold on retreat; series design, not the film puppet. Then `films-jp1-dilo-frill-01` (A, frames, timing checked): the frill reaches full span in 0.65 s; the wide gape comes after a cut; night and rain.
- **Big biped:** `craft-billnguyen-rex-display-01` (A, frames, timing checked): a rex face-off jaw pulse, 1 s open, 0.55 s hold, 0.85 s close. Then `craft-deadsound-rex-guardnest-01` (B, frames, first-pass): a 3 s open-mouth hold over a nest; copy the holds, not the 2D spacing.

## Numbers from blocky rigs

- `minecraft-fa-velociraptor-display-01`: 2 s, 10 bones; arms Z ±67.5° at 0.29 s and ±87.5° at 1.125 s, lower body −32.5° at 0.625 s, neck 40° at 0.667 s, head 21° at 1.29 s, tail2 and tail3 10.9° at 0.375 s.
- `minecraft-up-triceratops-warn-blend-01`: 4 s, 9 bones; neck 29.17° at 0.385 s before the jaw peak of 50.06° at 1.19 s; head −23.7° at 2.25 s. A quadruped, but the same neck-before-jaw order.
- Frill on a blocky rig: roots ±75° yaw by 0.52 s, open through 2.12 s (`minecraft-rift-dilophosaurus-become-angry-01`).
- Mod: Velociraptor `roar` jaw 36.9°, head 40.5°, body 29.5°; Dilophosaurus `spit` jaw 79°, neck 60°, head 47.5° with frill keys (01_house_numbers.md).
- Weak: `minecraft-up-balaur-warn-01` is a copy of the idle (record notes); do not use it.

## Species notes

- **Velociraptor:** quills1 to quills3 on head, quills4 to quills12 on neck5, neck4 and neck3, quills14 to quills17 on the arms (model file). The screech must read apart from the pack call ("Animations, sounds and visual effects per species"): head forward and low, gape near 45° against the call's 30° (`films-jp3-raptor-call-01`). Raised quills are inference. Short arms: spread them sideways, not forward (inference).
- **Dilophosaurus:** frillLeft1 to 6 and frillRight1 to 6 hang from neck5; neck1 to neck5, head, jawLower1 to jawLower7 (model file; 01_house_numbers.md). The clip is a conversion of the REPO `intimidate.dca`: keep its keys and check them against these beats.
- **Tyrannosaurus:** the snarl is an export of the artist's 3-bone clip; keep its keys.

## Code layers

Turn head look off with the control bone for the display (D348); the clip aims the head. Neck reach stays off. Tail lag, breathing and footfall bounce stay in code.

## Faults to avoid

- A screech whose head lifts as in the call: the two clips read the same (rule 19).
- Body moving more than the frill, jaw or head (rule 17).
- No dip, pause or draw-back before the snap (rule 6).
- A hold that freezes on one key (rule 9).
- Ending the intimidate by playing the opening backward; the fold is its own clip (rule 23).
- All twelve frill bones on one key (rule 2).

## Gaps

- The JP3 shot is the only filmed raptor screech, and it shows neither the jaw opening nor the quills. The raptor clock joins it to a hiss record (inference). The arm spread rests on a blocky file and a Planet Dinosaur oviraptorid (`documentaries-pd-oviraptorid-threat-01`, B).
- No record gives a camera-speed factor for the frilled-lizard shots, so the frill snap speed comes from film and series CG only.
- The T. rex snarl hold has stylised and game references at first-pass times only; its jaw speed comes from a courtship face-off.
