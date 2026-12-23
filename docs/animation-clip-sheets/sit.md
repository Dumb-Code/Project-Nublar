# sit: sit down (tame stay, short sit, and the "Sit (rest)" rows)

**Open rows:** Tyrannosaurus: Needs export, Rex file `resting/sit`. Velociraptor: two rows Need conversion, REPO `velociraptor_adult_nublar_sitting.dca` and `velociraptor_adult_sorna_sitting.dca` (JP3 `rest`, `rest2` may serve: artist to check). Triceratops: Placeholder, `rest` stands in; sit needs its own clip. Brachiosaurus: Placeholder, `rest2` stands in; it needs its own clip. Dilophosaurus "Sit (rest)": Needs conversion, REPO `dilophosaurus_adult_resting.dca` (older rig: check fit); the mod `rest` is empty. Gallimimus "Sit (rest)": Placeholder, `rest` is a copy of the static idle pose (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** sit serves the tame "stay" command ("Animations, sounds and visual effects per species" "Why each clip is needed"); a staying animal sleeps on its spot ("Dinosaur behaviour"). Short sits are idle acts ("Dinosaur behaviour", Rest); sit is in the idle lists of all six: "short sit (rest)" for the Tyrannosaurus, "sit (own clip)" for the Triceratops and the Brachiosaurus ("Dinosaur behaviour"). The Dilophosaurus and Gallimimus "Sit (rest)" rows serve the rest need (00_inventory.md): there the clip is the rest lie-down, and rest idle starts on its last pose.
**Length and loop:** hold on the last frame (the mod `rest` lie-downs hold the last frame, `research_notes/Animation clip references/01_house_numbers.md`); the stand-up is get up, not this clip reversed (rule 23). No mod sit clip exists to measure. Small biped 2 to 2.5 s (`parksims-pk-raptor-guardnest-01`: belly down at 1.7 s; `documentaries-pd-oviraptorid-sitnest-01`: 1.2 s sink). Big biped 4.5 to 5.5 s (`parksims-jwe3-rex-restdown-01`: 4.8 s from the head tipping down to the body steady; rule 11: about 3 s from the first knee bend to belly contact). Mid biped rest 3 to 3.5 s (pk-raptor: neck up in the settled pose at 3.35 s). Heavy quadruped about 5 s (the lead found a 4 s Triceratops draft fast and slippery, 2026-12-04; the beat table below is on a 4 s base, so stretch it by 1.3) and sauropod 7 to 8 s (inference; `minecraft-bed-camel-sit-down-01` 2 s on a vanilla rig). All video times here are timing checked unless marked first-pass.

## Beats

Small biped (Velociraptor) and big biped (Tyrannosaurus): tame sit. Big-biped times in brackets, from `parksims-jwe3-rex-restdown-01` with its t=2.7 as clip 0. Support: two feet, then feet and metatarsi, then metatarsi and pubis (`science-milner-theropod-shuffle-01`: feet, metatarsi and pelvic callosity on the ground).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.3 (0 to 0.85) | head | Head tips toward the ground as the knees flex (`parksims-pk-raptor-guardnest-01` t=0; muzzle near the ground at t=0.8). Big biped: the head tips down first, and the muzzle is below the chest when the knees bend (jwe3 t=2.7 to 3.55). | Small biped: arms swing out for balance (`minecraft-up-velociraptor-sit-start-01` arm roll ±100° at 0.25 s). |
| 0.3 to 1.5 (0.85 to 4.15) | hips | Knees fold and the body sinks straight down with no step; the head comes down with the hips (`documentaries-pd-oviraptorid-sitnest-01` t=2.9 to 4.1, 1.2 s). Big biped: the head rises again while the hips keep sinking (jwe3 t=4.25); the chest makes its last drop (t=6.0); belly contact 3.3 s after the knee bend (t=6.85; rule 11). One leg folds 2 ticks before the other (`minecraft-nat-bear-sit-01`: 0.1 s apart; rule 4). | Tail sweeps up as the hips drop (pk-raptor t=1.15; rule 12). |
| 1.5 to 2.0 (4.15 to 4.8) | hips | Metatarsi and pubis meet the ground (pk-raptor belly at t=1.7, tail at its steepest). The body sinks a little further and stays; a small biped may come back a little, a multi-ton animal has no rebound (rule 13; lead, 2026-12-04); the rex raises dust there (jwe3 t=6.85). | Tail curves back down; low and straight by pk-raptor t=2.75. |
| 2.0 to 2.5 (4.8 to 5.3) | neck | Neck comes up, head level and watchful (pk-raptor t=1.95 to 3.35; jwe3 t=7.5: body steady, neck raised). Keep the chest a little higher than in rest and the neck higher than in sleep (inference; rule 19). | Hold the last frame. |

Mid biped (Dilophosaurus, Gallimimus): the "Sit (rest)" rows, a lie-down into the rest pose. Support: two feet, then folded legs, then belly and folded legs.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.8 | head | Head tips down as the knees flex; the muzzle nears the ground (`parksims-pk-raptor-guardnest-01` t=0 to 0.8). | Feet planted. |
| 0.8 to 1.7 | hips | Knees fold and the body sinks straight down. Gallimimus: the raised neck and head come down with the hips (`documentaries-pd-oviraptorid-sitnest-01` t=2.9). | Tail sweeps up as counterweight, steepest at belly contact (PK raptor t=1.15 to 1.7; rule 12). |
| 1.7 to 2.75 | hips | Belly reaches the ground (PK raptor t=1.7); one small settle (rule 13). The neck starts to lift (t=1.95). | Tail unrolls low and straight behind the hips (t=2.75). |
| 2.75 to 3.5 | neck | Neck settles into the tall S of the rest pose (PK raptor t=3.35; `parksims-pk-dilo-restidle-01` t=3.75). This is the first pose of rest idle. | Hold the last frame. |

Heavy quadruped (Triceratops) and sauropod (Brachiosaurus): a seat on the haunches with the forelegs straight. An elephant juvenile holds this dog-sit for about 5 s, then slides into chest lying (`gapfill-elephantvoices-juvenile-sit-01` t=0 to 10.5, first-pass times). No source times the seat itself: all times in this table are inference; sauropod times in brackets. Support: four feet, then forefeet and one hind foot with the tucked haunch, then forefeet and both haunches.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 (0 to 1.0) | head; sauropod: neck base | Head lowers a little; the feet shuffle (`science-owensmith-rhino-rest-01`). | Weight on all four feet. |
| 0.5 to 2.0 (1.0 to 4.0) | one hind leg | One hind leg tucks inward and that haunch lowers (`science-owensmith-rhino-rest-01`). Sauropod: the hindquarters lower while the forelegs stay braced (`science-mckay-elephant-down-01`). | Forelegs stay straight (the rhino's seated stage, same record). |
| 2.0 to 3.0 (4.0 to 6.0) | other hind leg | The second hind leg folds later, not on the same tick (rule 4); the rump settles. | The rump arrives, sinks a little further and stays: no rebound (rule 13; lead, 2026-12-04). |
| 3.0 to 4.0 (6.0 to 8.0) | head; sauropod: neck base, head last | Head comes up to level and holds (`documentaries-pp-juvtrike-sit-01`: sits back on its haunches and turns the head 30°, first-pass). | Hold the last frame. |

Do not use the camel's full fold for this seat: all four legs at −90° by 2.0 s (`minecraft-bed-camel-sit-down-01`) is a lying silhouette (rule 19). The rhino's 0.3 s dog-sit is a pass-through in its rise, not a seat (`gapfill-jessemoland-rhino-restidle-01` t=17.0).

## Open first

Small biped (Velociraptor), and the first two for the mid biped (Dilophosaurus, Gallimimus) too:
1. `parksims-pk-raptor-guardnest-01` (A, frames, timing checked): head tip, tail sweep, belly contact at 1.7 s, neck up at 3.35 s. Skip the later camera orbit.
2. `documentaries-pd-oviraptorid-sitnest-01` (B, frames, timing checked): small theropod; the 1.2 s sink with the head coming down with the hips. The camera crops the feet.
Big biped (Tyrannosaurus):
3. `parksims-jwe3-rex-restdown-01` (A, frames, timing checked): head down first, head up as the hips sink, belly contact 3.3 s after the knee bend. Skip the dust.
4. `documentaries-pp-rexfemale-liedown-01` (B, frames, timing checked): T. rex; head leading down, 2 s sink. Unofficial re-upload; the legs are cropped.
Mid biped, after 1 and 2: 5. `science-lin-emu-rise-01` (A, frames, checked_by opus): the seated emu at t=0, body low, neck upright. Its rise belongs to get up.
Heavy quadruped (Triceratops) and sauropod (Brachiosaurus):
6. `gapfill-elephantvoices-juvenile-sit-01` (B, frames): the only video of a held quadruped dog-sit. A juvenile at play; first-pass times.
7. `documentaries-pp-juvtrike-sit-01` (B, frames): juvenile Triceratops sitting back on its haunches. Infrared, first-pass times. For the sauropod, the next source is `science-mckay-elephant-down-01` (B, page, no timing).

## Numbers from blocky rigs

- Lengths 0.8 s (`minecraft-nat-bear-sit-01`, re-measured), 1 s (`minecraft-up-velociraptor-sit-start-01`), 2 s (`minecraft-bed-camel-sit-down-01`), all hold last frame. Bones keyed 7 to 22.
- Legs: −91.2° at 0.4 s and the other at 0.5 s (bear); forelegs −30° at 1.0 s, all −90° at 2.0 s (camel); lower leg 70° at 0.667 s, 85° at 1.0 s (velociraptor).
- Body pitch −28° (bear), 30° at 1.3 s (camel), −20° (velociraptor). Neck 25.9° at 0.6 s (bear), head −27.5° at 0.7 s (camel), neck1 17.8° (velociraptor). Tail 80° at 1.9 s (camel), 20.6° (velociraptor), 17° (bear).
- Weak: 0.8 s and 1 s are too fast for the big four (rule 11).

## Species notes

- **Tyrannosaurus:** export `resting/sit` and check it here. Legs hang from root, apart from hips (01_house_numbers.md).
- **Velociraptor:** two conversions, Nublar and Sorna. pubis under belly2 can meet the ground; the arms (bicepLeft, bicepRight) balance the drop.
- **Dilophosaurus:** older-rig resting file: check the fit. pubis under belly2; the St. George trace is Dilophosaurus-like (`research_notes/Animation clip references/07_science.md`).
- **Gallimimus:** no pubis bone; belly2 and lowerbody carry the contact. neck1 to neck8 rise into the S after contact.
- **Triceratops:** the front legs hang from Root; the seat moves hips, body and the hind chains. Must differ from `rest` ("Animations, sounds and visual effects per species").
- **Brachiosaurus:** front legs hang from hips; hind legs from Root. Must differ from `rest2` and sleep (00_inventory.md).

## Code layers

- Turn head look down during the drop (D348; inference); it can come back once seated and watchful (inference).
- Breathing is code (D338). No tail lag or footfall bounce.

## Faults to avoid

- A drop that reads as a fall (rule 11); `documentaries-wwd25-torvo-liedown-01` drops in 0.5 s.
- Two legs fold or touch on the same tick (rule 4), or fold as exact mirrors (rule 16).
- The body moves before the loaded feet are set (rule 5).
- No counterweight in the tail (rule 12).
- Sit, rest and sleep share one silhouette (rule 19).
- A get-up that is this clip with its key times reversed; it needs its own timing and head path (rule 23).

## Gaps

- No reference shows a biped tame-stay sit apart from a lie-down; the biped sit silhouette (chest up) is inference.
- The quadruped and sauropod seat has a held silhouette (elephant juvenile) but no timed descent.
