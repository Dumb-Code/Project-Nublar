# turn: stepping turn on the spot

**Open rows:** Tyrannosaurus: Needs conversion (`turn_left`, `turn_right` hold one body pose with no leg steps; 9 of 23 bones not in the model). Velociraptor: Needs export (mod clips miss 10 of 23 bones; use the jptlw file `turn_left`, `turn_right`). Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus: Missing (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** a standing animal turns in tight ground. The body turn rate falls as ground speed falls, and a standing animal turns only while its legs step: its turn clip, or the walk at a slow pace. No species spins with still legs (D346; "Animations, sounds and visual effects per species" "Why each clip is needed").
**Length and loop:** one clip per side. Loop one foot cycle while the body turns (inference; the pivot records pace the feet by yaw travel). At 6° body yaw per tick, Prehistoric Reborn's pivots take 1.167 s per foot cycle on Gallimimus, 0.583 s on Triceratops, 0.729 s on Brachiosaurus (`minecraft-pr-gallimimus-pivot-01`, `minecraft-pr-triceratops-pivot-01`, `minecraft-pr-brachiosaurus-pivot-01`): 140°, 70° and 87.5° of body yaw per cycle (record notes, arithmetic). Live pace: a heavy quadruped turns about 180° in about 5 s (`gapfill-ecanimal-elephant-turn-01`, first-pass time); a light biped about 90° per stride, about 0.5 s (`gapfill-dickbob0-secretarybird-turn-01`). House turn clips hold one pose: keys at 0 s only, 22 to 23 bones (`research_notes/Animation clip references/01_house_numbers.md`).

## Beats

Order in every class: head first, then the body over the steps (`films-jp1-rex-turn-01`; `gapfill-ecanimal-elephant-turn-01`; rule 1). The tail's swing behind the turn is the code tail lag; key the tail only as a counterweight (rule 1; D403). One foot moves at a time (rule 4).

**Small and mid biped (Velociraptor, Dilophosaurus, Gallimimus).** Times on the 1.167 s Gallimimus pivot cycle; scale to the species (inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 | head | Head and neck yaw toward the new heading; the head gets there about 0.17 s before the body (`gapfill-dickbob0-secretarybird-turn-01`). Feet still for this beat (`science-dupont-secretarybird-stalk-01`: head turns sideways while the chest still faces front). | Chest still square to the old heading. |
| 0.17 to 0.29 | foot on the turn side | That foot lifts and sets down opened toward the new heading while the other foot carries the hips (`minecraft-pr-gallimimus-pivot-01` 0.29 s; side chosen by inference). | Hips roll about ±1.15° and yaw about ±1.03°; the torso counters with yaw ±0.69° and roll ±0.46° (same record). |
| 0.58 | other foot | Legs exchange: the second foot lifts half a cycle after the first and closes the stance (same record). | Neck1 bobs about ±0.69°; the head counters at 85 % (same record). |
| 1.167 | — | Back on the first pose; the loop repeats while the turn lasts. | The torso joins the new heading only as the feet step (`science-dupont-secretarybird-stalk-01`). |

Support order: one foot always down; single support on the outside foot while the turn-side foot steps (`minecraft-pr-gallimimus-pivot-01`; which foot goes first is inference).

**Big biped (Tyrannosaurus).** Times on the 2.25 s house walk. No big biped turns on the spot with the feet in view; the head lead and step pace borrow the elephant's weight timing (`research_notes/Animation clip references/09_gapfill.md`; inference for this body).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 | head | Head turns to the new heading first and stays locked on it (`films-jp1-rex-turn-01`; `actiongames-hzd-oud-reel-craft-01`). Head lead about 0.5 s, the heavy-species value of guide section 1, item 1; rule 1's 0.1 to 0.3 s is for the light bipeds (`gapfill-ecanimal-elephant-turn-01`, first-pass time; inference for the T. rex). | Body stays low and level (`actiongames-hzd-oud-reel-craft-01`). |
| 0.5 to 1.1 | loaded leg | Body pivots over one loaded leg while the other swings round, or yaws on both planted legs: the two turn models in `science-snively-tyrannosaur-pivot-01`. | Chest follows the head by about a step (`films-jp1-rex-turn-01`). |
| 1.1 to 2.25 | other leg | Second step; the body has followed the head over two steps (`films-jp1-rex-turn-01`). | Tail swings wide on the outside (same record): code tail lag, not keys (D403). |

**Heavy quadruped and sauropod (Triceratops, Brachiosaurus).** Same order in elephant, rhino and the CG Triceratops calf, so one table. Times for a 90° turn: half of the elephant's 180° in about 5 s (`gapfill-ecanimal-elephant-turn-01`, first-pass time; arithmetic). Brachiosaurus: slower (inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 | head | Head swings toward the new heading while the body is still (`gapfill-ecanimal-elephant-turn-01`; `science-elephantvoices-elephant-pivot-01` 0 s). Feet stay under the torso while only the head turns (`films-cc-babytrike-idle-01` 0 to 2.3 s). Sauropod: the neck base leads, the head arrives last (rule 1). | Shoulders turn with the head (`research_notes/Animation clip references/05_actiongames.md` taste notes). |
| 0.5 | body | Body starts to follow, about 0.5 s after the head (`gapfill-ecanimal-elephant-turn-01`). | — |
| 0.5 to 2.5 | hindquarters | A forefoot step about every 0.6 s, about 4 forefoot steps per quarter turn (same record; the step count is its inference). One forefoot stays loaded as the pivot; a rear leg trails outside the trunk, then the nearer hind leg steps inward as the shoulders rotate (`science-elephantvoices-elephant-pivot-01`, first-pass time). | Hips roll about ±1°, torso about ±1.3° a quarter cycle later (`minecraft-pr-triceratops-pivot-01`). |
| 2.5 to 3 | forefeet | Forefeet set under the chest; rear legs finish stepping under the hips; chest square to the new heading, hold. A little forward travel is normal (`science-elephantvoices-elephant-pivot-01`). | Neck nod 0.8°, head counter-nod 0.56° (`minecraft-pr-triceratops-pivot-01`). |

Support order: lateral sequence, a forefoot a quarter cycle after its same-side hind foot (`minecraft-pr-triceratops-pivot-01`, `minecraft-pr-brachiosaurus-pivot-01`; `research_notes/Animation resources and tools for Beta/06_movement_science.md`). A fast 90° wheel with the head up in 0.6 s (`gapfill-krugerclicks-rhino-startled-01` 0.2 to 0.8 s) is a startled move, not this clip.

## Open first

Two video records per body class, best first, then the blocky files.

- **Small and mid biped:** 1. `gapfill-dickbob0-secretarybird-turn-01` (B, frames, re-timed): light biped, head 0.17 s ahead of the body, 90° per stride. A walking turn, not on the spot. 2. `science-dupont-secretarybird-stalk-01` (A, frames): feet stop while the head turns; the torso joins when stepping resumes. Grass hides the toes; first-pass times.
- **Big biped:** 1. `films-jp1-rex-turn-01` (B, frames): head leads by a step, body over two steps, tail out wide. Night and rain: shapes only. 2. `actiongames-hzd-oud-reel-craft-01` (B, frames): Thunderjaw head locked on the target while the legs step the low body round. Cannot be downloaded with `grab.py`: the Vimeo page needs a login and there is no cached sheet; the record's frames were read in a browser at 2:59 to 3:03.
- **Heavy quadruped and sauropod:** 1. `gapfill-ecanimal-elephant-turn-01` (B, frames): a full heavy turn of about 180°; read the 0.5 s head lead and the forefoot step rate. First-pass times; a mound hides the feet at the end. 2. `science-elephantvoices-elephant-pivot-01` (A, frames): loaded forefoot, hindquarters stepping round. Part of a turn only.
- **Blocky files:** `minecraft-pr-gallimimus-pivot-01` and `minecraft-pr-triceratops-pivot-01` (A, file, checked_by opus): feet paced by yaw travel, small hip and torso counter-rolls. Procedural; their seconds depend on the turn rate.

## Numbers from blocky rigs

- Cycles at 6° per tick: 0.583 s (`minecraft-pr-triceratops-pivot-01`), 0.729 s (`minecraft-pr-brachiosaurus-pivot-01`), 1.167 s (`minecraft-pr-gallimimus-pivot-01`). All procedural, zero time keys.
- Body: hips roll ±1.03° to ±1.15°, torso ±0.46° to ±1.26°; neck ±0.69° to ±0.80°; head counters at 70 % to 85 %; tail swing 0.012 to 0.016 rad (same records).
- House, numbers only: T. rex and Velociraptor turn clips hold one pose: body 5°, neck 10°, head 3.7° to 4.1°, tail 10° (`01_house_numbers.md`).
- Weak: all three pivots come from one mod's stride-phase code (`research_notes/Animation clip references/06_minecraft.md`, Gaps). No keyed stepping turn exists in `minecraft.jsonl`.

## Species notes

- **Velociraptor:** the jptlw export keeps the artist's keys; legs `thighLeft` and `legUpperRight` (Nublar). A light tail: tail lag overshoots a little (D403).
- **Dilophosaurus, Gallimimus:** long necks (neck1 to neck5, neck1 to neck8) carry the head lead; legs hang from the root bone.
- **Tyrannosaurus:** today's turn clips hold one pose with no steps, which D346 rules out. A heavy tail settles slowly with no overshoot (D403).
- **Triceratops:** legs hang from `Root`; the frill turns with `neck1` and `head`, and the shoulders turn with the head.
- **Brachiosaurus:** front legs hang from `hips` (D342); neck1 to neck7. Turn the neck base first.

## Code layers

Head look can carry the head toward a target; keep the clip's head yaw small so the two do not add up (inference). Tail lag swings the tail out behind the turn (D403): no tail-swing keys. Body lean into the turn is a later code layer (D337): no lean keys beyond the small weight-shift rolls above. Breathing and footfall bounce stay in code (D338, D347). Feet on slopes stay in code ("Species core").

## Faults to avoid

- Legs still while the body yaws: the spin that D346 forbids (rule 4: the turn passes from limb to limb). The JWE3 hatchling tail-whip spin (`parksims-jwe3-hatch-raptor-01`) is exactly this; do not copy it.
- Two feet leaving or landing on the same tick (rule 4).
- Body turning before the head (rule 1).
- The pivot foot sliding while the body turns over it (guide section 6: no foot slide).
- Keyed tail swing behind the turn: that swing is the code tail lag; key the tail only as a counterweight (rule 1; D403).

## Gaps

- No footage in the catalogue shows a biped of any size stepping round on the spot with the feet in view. The light-biped records are a walking turn (secretary bird), a hop (`documentaries-dn-anchiornis-hopturn-01`) and a display spin (`gapfill-royhess-ostrich-turn-01`); the gap-fill search found no ratite, cassowary or game clip with a clean spot turn (`09_gapfill.md`, turn, "Not filled"). Do not search again. The biped foot order, the side that steps first and the T. rex times stay inference.
- Degrees of body yaw per foot cycle: the elephant gives about 4 forefoot steps per quarter turn (first-pass); the pivot mod uses 70° to 140° per cycle. Set it in playtest.
