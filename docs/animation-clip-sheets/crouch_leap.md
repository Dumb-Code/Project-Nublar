# crouch_leap: crouch, then leap

**Open rows:** Velociraptor (Nublar): Missing, only if the lead schedules it. In Beta, raptors leap with the `pounce` clip (`research_notes/Animation clip references/00_inventory.md`). No other species has this row.
**Plays when:** a raptor crouches before it leaps at a target (Art list row text). Hunting and attack leaps belong to the pounce and attack clips ("Animations, sounds and visual effects per species" "Why each clip is needed": Attacks ... pounce). Make it only after the lead schedules the row (D331).
**Length and loop:** one-shot. A perched Velociraptor aims the head 1.05 s before the body moves, sinks for 0.75 s and pushes off 0.25 s later (`documentaries-pp-raptor-crouchleap-01` 6.3, 7.35, 8.1 and 8.35 s). A film raptor lands 0.85 s after its body starts to rise (`films-jp1-raptor-crouch-leap-01`). Blocky splits: start 0.75 s (`minecraft-up-balaur-pounce-start-01`), leap 1 s plus land 0.714 s (`minecraft-fa-velociraptor-leap-01`, `minecraft-fa-velociraptor-land-01`), all hold the last frame. House `pounce`: 2.625 s, one-shot, 33 bones (`research_notes/Animation clip references/01_house_numbers.md`).

## Beats

**Small biped (Velociraptor).** Times from the start of the body sink, on the re-timed Prehistoric Planet clock (`documentaries-pp-raptor-crouchleap-01`, 7.35 s = 0). Times after the push join the film raptor's 0.85 s from rise to landing (`films-jp1-raptor-crouch-leap-01`; joining the two clocks is inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| Hold before −1.05 | — | Low perched crouch held, with only a slight neck drift (`documentaries-pp-raptor-crouchleap-01` 0 to 4.4 s). | Muzzle angles in and down (same record 4.4 s). |
| −1.05 to 0 | head | Head swings up and across toward the target; the beak points over the near shoulder for 0.35 s before the body moves (same record 6.3 to 7.35 s). Face first, torso after (`science-pbs-barnowl-pounce-01`). | Tail starts up: tail2 +22.9° at 0.21 s, tail3 +16.3° at 0.25 s (`minecraft-fa-velociraptor-leap-01`). |
| 0 to 0.75 | hips, knees | Body pivots toward the target over the feet; the breast sinks to its lowest forward lean at 0.75 s (`documentaries-pp-raptor-crouchleap-01` 7.35 to 8.1 s). A guineafowl crouch averages 0.400 s (`science-henry-guineafowl-jump-01`). | Arms unfold and spread wide by the lowest lean (PP record 8.1 s). The guineafowl keeps its wings close until 0.02 s before toe-off (same paper). |
| 0.75 to 1.0 | feet | Push: the two feet extend one after the other, about one tick apart: +120° at 0.375 s and 0.417 s (`minecraft-up-balaur-pounce-start-01`); +119° at 0.5 s and +144° at 0.542 s (`minecraft-fa-velociraptor-leap-01`). Push off at 1.0 s (PP record 8.35 s); guineafowl drive 0.130 s. | Body −40°, then the neck crests later, +36° at 0.535 s (`minecraft-up-balaur-pounce-start-01`). |
| 1.0 to 1.15 | body | Body clears the perch with the legs trailing (PP record 8.5 s). | Arms stay open for balance (balaur arms ±75° roll at 0.68 s). Jaw opens toward the target: 37° at 0.75 s (`minecraft-up-balaur-pounce-start-01`). |
| 1.15 to 1.85 | feet | Feet come forward late in the descent (`science-pbs-barnowl-pounce-01`; owlet feet forward about 0.75 s after its crouch, `science-fuller-barnowl-practice-01`, first-pass time). Touchdown about 0.85 s after the push (film raptor; inference on this clock). | — |
| 1.85 to 2.4 | legs | Landing: knees fold and the body compresses low, snout near the surface, for 0.35 s, then a pause of about 0.2 s (`films-jp1-raptor-crouch-leap-01` 0.85 to 1.4 s). Blocky landing: legs flex deepest at 0.476 s (−82.8° and −73.1°), settle at 0.714 s (`minecraft-fa-velociraptor-land-01`). | Head and chest rise; upright 0.6 s later (film raptor 1.4 to 2.0 s). Tail1 −21° at 0.476 s, neck +28.8° at 0.595 s settle after the legs (FA land). |
| On prey | feet, arms | Feet pin the prey; the body balances above it; the head can lower without the feet letting go (`science-fowler-deinonychus-pin-01`). Arms sweep open again and again to keep balance (`science-fowler-sparrowhawk-pin-01`). | Body settles over the prey (same record). |

Support order: both feet carry the crouch; they leave the ground about one tick apart (records above); both feet take the landing, and the legs reach their deepest flex together at 0.476 s in `minecraft-fa-velociraptor-land-01`. Stagger the touchdown by a tick (inference from the staggered push).

## Open first

Velociraptor is the only class; the two video records come first.

1. `documentaries-pp-raptor-crouchleap-01` (A, frames, re-timed): Velociraptor on a perch: the long low hold, the head first, the body pivot and sink, the arms spread, the push. The landing is out of shot.
2. `films-jp1-raptor-crouch-leap-01` (B, frames, re-timed): the landing compression, pause and rise. Takeoff is hidden behind the counter and the head is cropped at the top.
3. `minecraft-up-balaur-pounce-start-01` (A, file): foot stagger, body pitch, neck after the feet, jaw opening at the end. Feathered dromaeosaur rig with tail fan bones; skip the feather keys.
4. `minecraft-fa-velociraptor-leap-01` (A, file): head pitch first, feet staggered 0.042 s. Open the file before you copy the −88° head pitch: its axis sign depends on the rig.
5. `minecraft-fa-velociraptor-land-01` (A, file): landing flex and the late tail and neck. Recorded as a proposal clip; use it as the last beat.
6. `gapfill-analucia-cassowary-jump-01` (A, frames, re-timed): a large ground bird from crouch to settle in 2.55 s. A vertical jump, not a leap at a target.

## Numbers from blocky rigs

- Lengths: 0.75 s with 20 keyed bones (`minecraft-up-balaur-pounce-start-01`), 1 s with 16 (`minecraft-fa-velociraptor-leap-01`), 0.714 s with 17 (`minecraft-fa-velociraptor-land-01`).
- Feet: +119° to +144° at 0.375 to 0.542 s (balaur, FA leap). Body: −40° at 0.375 s (balaur); lower body +32.5° at 0.357 s on landing (FA land).
- Neck and head: neck +60.8° at 0.333 s, head −88° at 0.167 s (FA leap); neck +36.1° at 0.535 s, head −9.3° at 0.506 s (balaur); landing head −41° at 0.357 s, neck +28.8° at 0.595 s (FA land).
- Jaw: 37.3° at 0.75 s (balaur); 32.5° at 1.0 s (FA leap). Tail: +20° to +23° at 0.21 to 0.36 s (balaur, FA leap).
- Weak: `minecraft-up-megalania-leap-01` is a lizard's 2 s airborne loop with no push-off.
- House, numbers only: `pounce` body 12°, neck 57.4°, head 25.4°, jaw 45°, tail 30.5° (01_house_numbers.md).

## Species notes

- **Velociraptor (Nublar):** root `bone`; `hips` → `shoulders` → neck1 to neck5, `head`; tail1 to tail4; short arms (`bicepLeft`, `forearmLeft`, `leftMiddleFinger`, with quill bones); legs `thighLeft` and `legUpperRight` → calf → ankle → foot → toe (01_house_numbers.md). Digit II is held off the ground (`research_notes/Animation resources and tools for Beta/06_movement_science.md`): the sickle toe stays up through the crouch and the landing. The tail is stiff up and down and bends sideways (06_movement_science.md): keep the tail pitch in one piece; let it bend only in yaw.
- Keep the silhouette apart from `pounce`, so the crouch tells the player what comes next (rule 19; `actiongames-mh-yamazaki-startup-craft-01`). The spread feathered arms before the push are part of that silhouette (`documentaries-pp-raptor-crouchleap-01`).

## Code layers

Head look can hold the head on the target through the crouch; turn it down with the control bone from the push to the landing so it does not fight the clip's head keys (D348; inference). Tail lag stays on (D403). Breathing and footfall bounce stay in code (D338, D347).

## Faults to avoid

- A frozen crouch hold: the reference keeps a slight neck drift through the hold (`documentaries-pp-raptor-crouchleap-01`; rule 9).
- Body pivoting before the head has found the target (rule 1).
- A sink no longer than the push: the references sink 0.4 to 0.75 s against a 0.13 to 0.25 s push (rule 7).
- Head, neck and jaw peaking on one key: the blocky leap peaks the head at 0.167 s, the neck at 0.333 s and the jaw at 1.0 s (`minecraft-fa-velociraptor-leap-01`; rule 2).
- A landing with no absorb and no pause: the film raptor compresses for 0.35 s and pauses about 0.2 s (`films-jp1-raptor-crouch-leap-01`); then one small settle of a few ticks (rule 13).
- Folded arm and quill cubes poking into the chest (guide section 6: no part through the body).

## Gaps

- No live dromaeosaur exists; the flight and impact times of a raptor leap are open (`research_notes/Animation clip references/07_science.md`, Gaps). The flight beats join two clocks: the documentary landing is out of shot and the film takeoff is hidden.
- Landing on prey and landing on the ground are not separated in any record.
