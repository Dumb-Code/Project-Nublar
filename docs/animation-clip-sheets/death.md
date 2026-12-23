# death: collapse and carcass pose

**Open rows:** Velociraptor: Needs export (Nublar: use the jptlw file `death`; the mod `dead` misses 17 of 48 bones) and Needs conversion (Sorna: JP3 file `death`, 17 of 48 bones not in the JP3 model). Brachiosaurus: Placeholder (stand-in: `dead` is a copy of the sleep clip; no death clip anywhere). Gallimimus: Missing (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the animal dies; the last pose is the carcass pose ("Animations, sounds and visual effects per species" "Why each clip is needed"). The clip carries a `body_impact` key at the body drop, where the body bone falls fastest and then stops; it starts the body-impact dust and the death sound's body fall (D404; engineering backlog, body-impact dust). The server sends the clip again after a chunk reload.
**Length and loop:** one-shot, hold the last frame. House: T. rex `dead` 0.96 s (32 bones), Velociraptor 1.75 s (48), Dilophosaurus 1.42 s (31), Triceratops 2.25 s (28); body peaks 50.6° to 82.9°; Brachiosaurus stand-in 8.25 s (`research_notes/Animation clip references/01_house_numbers.md`). Game models, start to settle: Velociraptor 2.85 s (`gapfill-jwe2-velociraptor-death-01`), Gallimimus 4.5 s (`gapfill-jwe2-gallimimus-death-01`); a sedated Triceratops sways 6.45 s, then rolls in 1.3 s (`parksims-pk-trike-collapse-01`). Blocky files: small theropod 0.85 s (`minecraft-jr-microraptor-dying-01`), Gallimimus 1.15 s (`minecraft-jr-gallimimus-dying-01`), sauropod 8.75 s (`minecraft-jr-brachiosaurus-dying-01`).

## Beats

**Small biped (Velociraptor).** Times from `gapfill-jwe2-velociraptor-death-01` (re-timed).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.35 | head | Head drops from the upright stance; one stagger step forward under the falling muzzle (same record 0 and 0.35 s). | — |
| 0.7 to 1.5 | body | Snout hangs near knee height; the body sways low on bent legs for about 0.8 s (same record). | — |
| 1.5 to 1.95 | neck, legs | Neck straightens and the jaw opens; the legs fold under the hips as the head reaches forward (1.5 and 1.75 s). Hips hit the ground at 1.95 s and the neck sweeps sharply up, jaws apart: a last gasp from a sitting body (same record). `body_impact` at 1.95 s (inference: the hip drop is the largest fall). | — |
| 1.95 to 2.55 | chest | Chest sinks with the muzzle still high (2.2 s); the head falls sideways as the chest rolls (2.4 s); head and flank reach the ground at 2.55 s (same record). | Tail whips outward at 2.55 s, curls back slightly and settles by 2.85 s (same record). |
| End | — | Flank down with the head on the ground (same record 2.55 s): the flank-down end of rule 24. Still: 1.15 s settled before the dissolve (same record); nothing moving for 5 s or more (`craft-deadsound-rex-death-01`). | — |

Blocky short version: head throw by 0.25 s, legs fold by 0.65 s, tail lands last at 0.85 s (`minecraft-jr-microraptor-dying-01`). Dying in a run: the body nose-dives onto the belly in about 0.7 s and slides on (`parksims-jwe3-rex-tranq-run-01`, first-pass time).

**Mid biped (Gallimimus).** Times from `gapfill-jwe2-gallimimus-death-01` (re-timed).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.1 | neck | Neck stretches forward and the first stumbling step starts; the head drops below the shoulders at 0.55 s as the legs reach unevenly forward; snout lowest at 1.1 s (same record). | — |
| 2.0 to 2.55 | neck | Head turns and the neck rises to a high point as the knees buckle at 2.55 s: the neck goes up before the body goes down (same record). | — |
| 2.55 to 3.3 | hips, chest | Hocks fold and the rump drops (2.85 s); chest drops and the head pitches forward (3.1 s); the muzzle reaches the ground and rolls sideways as the trunk tips (3.3 s) (same record). `body_impact` at the chest drop, about 3.1 s (inference). | — |
| 3.3 to 4.5 | body, neck | Body on its flank, legs out to the side (3.75 s); the neck slides outward, then the snout curls back (4.2 s); head and legs settle at 4.5 s (same record). | Still for 0.45 s before the dissolve (same record). |
| End | — | Flank down, legs folded, neck curled back (`parksims-pk-galli-sedated-01`; `gapfill-jwe2-gallimimus-death-01` 3.75 s): the flank-down end of rule 24; still. | — |

Blocky short version: one arm moves first (−39° at 0.15 s), body roll +75.7° and thigh +86° at 0.9 s, the arm still moves after the body lands (+52° at 1.15 s) (`minecraft-jr-gallimimus-dying-01`).

**Sauropod (Brachiosaurus).** Times from the blocky sauropod (`minecraft-jr-brachiosaurus-dying-01`, 8.75 s), with the re-timed heavy-quadruped collapse and sauropod last breath placed on it.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 3.5 | neck base | Neck lowers slowly from near vertical to about 45°, before the body (`parksims-pk-brachio-sedated-01`, first-pass time). Neck chain peaks between 1.25 and 2.5 s; jaw +21.6° at 2.5 s (JR file). | One front foot moves +79° at 1.25 s (JR file). |
| 3.5 to 6.5 | legs | Body sways and sags; support fails on one side first. A sedated Triceratops rocks from one foreleg to the other at 1.6, 2.8 and 4.2 s before its legs buckle at 6.45 s (`parksims-pk-trike-collapse-01`). Elephants lost the hindquarters before a sideways fall (`science-schiffmann-elephant-collapse-01`); a horse's forelegs buckled in about 0.25 s with the rump high (`science-ise-horse-collapse-01`, first-pass time). | Neck sweeps lower (`parksims-pk-brachio-sedated-01` 3.5 s, first-pass time). |
| 6.5 to 8.0 | hips | Roll onto the side: hips 0° to −86.4° (JR file). The Triceratops takes 1.3 s from buckle to flank contact (`parksims-pk-trike-collapse-01` 6.45 to 7.75 s). `body_impact` at the flank contact, 8.0 s (inference). | Tail settles at 8.0 s (JR file); frill and snout settle 1.15 s after the flank contact (PK Triceratops 8.9 s). |
| 8.0 to 11.4 | jaw | Last breath: the jaw parts a few teeth wide over 0.8 s, lingers 0.45 s, then closes slowly over 2.15 s (`films-jw-apatosaurus-death-01` 0 to 3.4 s). | Then the head holds still 8.2 s (same record; rule 24). |
| End | — | Flank down, neck laid straight along the ground (`parksims-pk-brachio-sedated-01`), head resting on its cheek (`films-jw-apatosaurus-death-01`): the flank-down end of rule 24. | — |

## Open first

Two video records per body class where they exist, then the blocky files.

- **Small biped (Velociraptor):** 1. `gapfill-jwe2-velociraptor-death-01` (A, frames, re-timed): head drop, stagger, low sway, leg fold, last gasp, roll, tail whip. Game model; the dissolve brings in a second animal. No second video record names this class.
- **Mid biped (Gallimimus):** 1. `gapfill-jwe2-gallimimus-death-01` (A, frames, re-timed): neck forward in the stagger, neck up as the knees buckle, chest, roll, neck curl. The head changes direction again after it reaches the ground. 2. `actiongames-mhwilds-quem-death-01` (B, frames): bird-like upright struggle, forward collapse, slow tail settle. High camera; first-pass times.
- **Sauropod (Brachiosaurus):** 1. `films-jw-apatosaurus-death-01` (A, frames, re-timed): the last breath and the stillness after it, on a sauropod head. The eye close cannot be keyed on this model. 2. `parksims-pk-brachio-sedated-01` (B, frames): neck down before the body; side end pose. The collapse is cut; first-pass times. For the sway and roll, add `parksims-pk-trike-collapse-01` (A, frames, re-timed).
- **Blocky files:** `minecraft-jr-brachiosaurus-dying-01`, `minecraft-jr-gallimimus-dying-01`, `minecraft-jr-microraptor-dying-01` (A, file, checked_by opus): support loss, roll to the side, limbs moving after the landing.

## Numbers from blocky rigs

- Lengths and bones: 0.85 s, 44 bones (`minecraft-jr-microraptor-dying-01`); 1.15 s, 35 (`minecraft-jr-gallimimus-dying-01`); 8.75 s, 28 (`minecraft-jr-brachiosaurus-dying-01`); 1 s knockout, 17, body roll −72° at 0.875 s (`minecraft-up-tyrannosaurus-rex-knockout-start-01`); 4.75 s split-death start, 39 keyed bones, centre of mass −175° at 0.667 s (`minecraft-mow-elokosa-death-start-01`).
- Body roll 75.7° to 86.4°; neck 14° to 36°; jaw 21.6° to 41.7°; head −14° to −39°; tail ±10° to ±29° (JR records).
- Weak: `minecraft-rex-rex-death-01` (tier C) rolls one root bone 90° in 0.54 s with no support loss and no settle.

## Species notes

- **Velociraptor:** export and conversion of the artist's `death`; keep its keys. The neck-back curl of fossils is disputed and has no timing (`science-reisdorf-theropod-death-01`, tier C): leave it out of the timed beats.
- **Gallimimus:** neck1 to neck8 carry the rise and the curl back; legs `legUpperLeft` to `footLeft` hang from `root`; arms `armLeft1`, `armRight1`.
- **Brachiosaurus:** replaces the sleep copy. No eye or eyelid bone in the model (model file). Front legs hang from `hips` (D342); neck1 to neck7; tail1 to tail5.
- The death dust spreads along the body (D404); one clear body drop makes it read.

## Code layers

Turn head look and tail lag down with the control bone from the start of the fall and keep them down in the end pose (D348), or the dead head turns toward a target. Breathing must not run on the carcass (code, D338). No footfall bounce.

## Faults to avoid

- Any bone moving more than 1° after the fall and one settle (rule 24).
- A root-only roll with no loss of support under the body (rule 5: name what carries the weight at every key; `minecraft-rex-rex-death-01`).
- Head, body and tail landing on the same key: the references put the hips, then the chest, then the head and tail down at different times (rule 2).
- No settle after the body lands: one small dip and back, a few ticks (rule 13).
- Folded limbs or the neck passing through the body or the ground (guide section 6: no part through the body).

## Gaps

- No real death of any analogue on video; the falls come from game models (JWE2, PK) and blocky files (`research_notes/Animation clip references/04_parksims.md`).
- Which end of a sauropod gives way first is open: the elephant and the horse records disagree. No sauropod collapse is shown uncut.
- Where `body_impact` sits when a body drops twice (hips, then flank) is inference.
