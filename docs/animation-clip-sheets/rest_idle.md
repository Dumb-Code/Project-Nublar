# rest_idle: lying idle, awake

**Open rows:** Dilophosaurus: Placeholder, `restidle` is an empty clip. Triceratops: Placeholder, `restidle` is empty, so the animal stands again after it lies down; it needs a `restidle` that holds the last pose of `rest`. Brachiosaurus: Placeholder, `restidle` is a copy of the sleep clip. Gallimimus: Placeholder, `restidle` is the static idle pose (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the animal rests lying down and awake, from tired or a herd pause until stamina recovers or the leader gets up ("Dinosaur behaviour", Rest). In the stamina "urgent" band it lies down in rest idle while breathing faster ("Dinosaur behaviour", Stamina and sleep; D338). For the Triceratops, rest idle holds the last pose of `rest` for the whole rest ("Animations, sounds and visual effects per species", Triceratops).
**Length and loop:** loop. It starts and ends on the last pose of the species' lie-down clip ("Animations, sounds and visual effects per species" for the Triceratops; the same for the others is inference). Mod rest idles: Tyrannosaurus and Velociraptor `restidle` hold one pose with no motion; Brachiosaurus `restidle` 1 s loop (`research_notes/Animation clip references/01_house_numbers.md`). Blocky rest loops run 4 s (`minecraft-up-ulughbegsaurus-sit-01`) and 8 s (`minecraft-up-triceratops-sit-01`, `minecraft-up-velociraptor-sit-01`). Mid biped 6 to 8 s (`parksims-pk-dilo-restidle-01` repeats every 4.9 to 5.0 s with a side roll in each cycle; slowed, inference). Heavy quadruped 8 to 12 s and sauropod 12 to 16 s (inference: holds of 2 s and 4 s or more, class table).

## Beats

Hold lengths in these loops are inference inside the loop lengths above; each move carries its source.

Mid biped (Dilophosaurus, Gallimimus). Sternal: belly down, legs folded under, neck in a tall S (`parksims-pk-dilo-restidle-01` t=3.75, timing checked). Support: belly and folded legs.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 2.0 | none | Hold the rest pose, head up. A seated bird keeps the head up for seconds before neck tone changes (`science-lesku-ostrich-sleep-01`). | Tail sways about ±10° on its own slow clock; tail2 peaks about 0.67 s after tail1 (`minecraft-up-velociraptor-sit-01`). |
| 2.0 to 3.6 | head | Neck reaches forward and pauses halfway for about 0.6 s; then the head dips again and the chin reaches the ground, 1.6 s in all (`parksims-pk-dilo-restidle-01` t=0 to 1.6). | Neck groups peak 2 ticks (0.1 s) apart, head first (rule 2). |
| 3.6 to 5.5 | none | Hold low; one small head turn (inference). | none |
| 5.5 to 7.5 | head | Neck rises back; the head curls up last into the S (pk-dilo t=3.45 to 3.75). The rise takes longer than the lowering here (inference). Loop closes on the first pose. | none |

The pk-dilo loop rolls onto its side in every cycle (t=1.95 to 3.45, 1.5 s); its own note says the loop may be two clips chained. Do not put that roll in each rest idle loop (rule 22). Gallimimus: a seated bird can hold the head high or low (`science-menon-emu-rest-01`); keep it high here so that sleep can droop (rule 19).

Heavy quadruped (Triceratops). The last pose of `rest`: sternal, legs folded, near forefoot folded out (`films-sws-trike-rest-idle-01` t=0, timing checked). Hold the head up, not on one cheek: both film records show a sick animal (`films-jp1-trike-rest-idle-01` t=0). Live rhinos lying awake stay still for long stretches; ear swivels every 2 to 3 s carry the life, and the head lifts once in about 17 s (`gapfill-jessemoland-rhino-restidle-01` t=1.5 to 16.9, first-pass times). Copy how rare the moves are, not the ears.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 3.0 | none | Hold the rest pose. | none |
| 3.0 to 5.0 | head | Neck pitch drifts about 5° down and back (`minecraft-up-triceratops-sit-01`: +22.5° to +27.5° on an 8 s clock). | none |
| 5.0 to 7.0 | head | Slow head turn inward and down for about 1 s, then back out (`parksims-jwe3-rex-restdown-01` t=16.9 to 17.95, timing checked: a resting rex after a 6.55 s head-up hold). | Shoulders still (inference: lying). |
| 7.0 to 10.0 | none | Hold. Optional slow beak part of up to 10° (`minecraft-up-triceratops-sit-01` jaw 10° at 1.0 s); keep it off the breath rhythm (inference). Loop closes. | none |

Sauropod (Brachiosaurus). Lying on the belly, legs folded under, neck upright in an S (`parksims-jwe3-brachio-lying-01` t=9.0, first-pass time; `science-giraffes-angolan-sleep-01`: rest keeps the neck upright). Awake: the neck stays up. A neck curled back with the head low is the sleepier or nest variant (`documentaries-pp-isisaurus-nest-01`); keep it for sleep (rule 19).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 4.0 | none | Hold 4 s or more (class table). | none |
| 4.0 to 7.0 | neck base | Slow head turn: the neck base turns first and the head arrives last (class table; `parksims-jwe3-brachio-lying-01`: slow head turns). | Neck groups peak 2 ticks (0.1 s) apart, base first, head last (rule 2). |
| 7.0 to 11.0 | none | Hold the turned head (inference). | none |
| 11.0 to 14.0 | neck base | Back to centre; loop closes on the first pose. | none |

## Open first

Mid biped (Dilophosaurus, Gallimimus):
1. `parksims-pk-dilo-restidle-01` (A, frames, timing checked): Dilophosaurus. Read the S-neck pose, the halfway pause and the head curling up last. Do not copy the side roll in each cycle.
2. `science-lesku-ostrich-sleep-01` (A, frames, checked_by opus): seated ostriches. The head stays up for seconds; neighbours never change posture together. Times are source-video seconds.

Heavy quadruped (Triceratops):
3. `films-sws-trike-rest-idle-01` (B, frames, timing checked): full-size animatronic, 57.5 s locked-off view. Copy the folded legs; raise the sick head.
4. `gapfill-jessemoland-rhino-restidle-01` (B, frames): lying rhinos. Read how rarely they move. The brief dog-sit at t=17.0 is part of the rise, not of the idle.
5. `parksims-jwe3-rex-restdown-01` (A, frames, timing checked): resting T. rex, for the 6.55 s head-up hold and the slow inward head turn.

Sauropod (Brachiosaurus):
6. `parksims-jwe3-brachio-lying-01` (B, frames): sauropod lying with the neck up. First-pass times; a medical icon is on screen, so the animal may be sick.
7. `documentaries-pp-isisaurus-nest-01` (B, frames): sauropod lying on its belly, neck curled back; the sleepier pose, not this clip's. The legs are hidden.

## Numbers from blocky rigs

- Lengths 4 s (`minecraft-up-ulughbegsaurus-sit-01`), 8 s (`minecraft-up-triceratops-sit-01`, `minecraft-up-velociraptor-sit-01`), all re-measured loops with no time keys: 13 to 22 bones driven by expressions.
- Neck pitch +22.5° to +27.5° and head pitch up to +7.5° (triceratops); neck1 roll ±5° (velociraptor); head pitch ±1.5° (ulughbegsaurus).
- Tail yaw ±10° with the second segment peaking about 0.67 s later (velociraptor); ±5° and ±10° (ulughbegsaurus).
- Jaw opens 10° (triceratops at 1.0 s; velociraptor at 2.0 s, closed for the other half of the cycle).
- Folded legs: −77.5° (triceratops), −82.5° (velociraptor), −45° and 90° (ulughbegsaurus).
- Weak: the triceratops and velociraptor loops sway the body (−20° to −25°, triceratops) on the 8 s clock, which overlaps the code breath (D338). Copy the pose and the head and tail moves, not the body sway.

## Species notes

- **Dilophosaurus:** the rest lie-down is the "Sit (rest)" row (sit.md). Bones: neck1 to neck5, head, head2, tail1 to tail4, pubis under belly2 (01_house_numbers.md). Keep the frill shut (inference).
- **Gallimimus:** neck1 to neck8, head, HeadLower, legUpper to footLeft and footRight chains. The rest lie-down is its "Sit (rest)" row.
- **Triceratops:** the loop starts and ends on the last pose of the mod `rest` (2.29 s, 01_house_numbers.md). The front legs hang from Root; the chest lowers through hips, body and shoulder.
- **Brachiosaurus:** neck1 to neck7, head1, head2, tail1 to tail5. Do not key body_breathing or shoulder1_breathing (inference: the breath layer). The pose must differ from the sleep pose; the stand-in copies sleep (00_inventory.md).

## Code layers

- Breathing is the main motion of a rest and it is code (D338, D342, D360); the urgent band breathes faster through code, not through the clip.
- Head look can stay on while the animal rests awake (inference); the JWE3 rex looks around while lying (`parksims-jwe3-rex-sleep-getup-01` notes).
- No tail lag or footfall bounce.

## Faults to avoid

- A keyed chest or body sway on the breath rhythm: it doubles the code layer (guide section 1, item 5).
- A loop that does not start on the last pose of the lie-down, or does not close on its first pose: the animal pops (rule 23; guide section 6).
- The sick, head-flat pose of the film Triceratops for a healthy rest; rest idle, sleep and limp must read apart (rule 19).
- The side roll in every loop (rule 22).
- Folded legs as exact mirrors (rule 16).
- Rest idle shares its first 0.5 s of motion with another idle clip of the species (rule 25).

## Gaps

- No healthy ceratopsian lying in clear view: the film references are a sick animatronic, and the live stand-in (rhino) has first-pass times only.
- The sauropod rest pose rests on JWE3 (possibly sick animals, first-pass times) and on giraffe sleep studies; the Dilophosaurus lying idle comes from one game loop.
