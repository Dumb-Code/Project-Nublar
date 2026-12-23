# stalk: slow hunting approach

**Open rows:** Tyrannosaurus: Needs export (REPO `dinosaurs/tyrannosaurus/animations/tyrannosaurus.animation.json`, clip `stalk`) (`research_notes/Animation clip references/00_inventory.md`). No other species has a stalk row.
**Plays when:** the T. rex creeps up on prey before an attack (Art list: "Slow hunting approach"; "Animations, sounds and visual effects per species" "Why each clip is needed": attacks include stalk; pounce and stalk belong to "Groups: herds, packs, leaders, breeding, nests" hunting).
**Length and loop:** a locomotion loop (inference). References: one raptor foot goes from mid-carry to flat on the ground in 4.85 s and then stays planted at least 1.65 s (`documentaries-pp-raptor-stalk-01`); blocky sneak loops of 1.16 s (`minecraft-berk-speed-stinger-sneak-01`) and 2 s (`minecraft-up-smilodon-sneak-01`); a crouch entry of 1.5 s to 92 % weight (`minecraft-pr-indominus-stalk-01`). House T. rex walk: 2.25 s (`research_notes/Animation clip references/01_house_numbers.md`); a stalk stride is slower than that (`documentaries-pp-nanuq-stalk-01`: slower steps). The REPO clip is not in the mod, so it has no house numbers.

## Beats

**Big biped (Tyrannosaurus).** Entry from the blocky crouch; the step from the re-timed raptor foot close-up (`documentaries-pp-raptor-stalk-01`), so step times for a T. rex are at least this slow (inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| Entry 0 to 0.5 | hips, knees | Hips lower and knees flex: 57 % of the crouch at 0.5 s (`minecraft-pr-indominus-stalk-01`). | — |
| Entry 0.5 to 1.5 | neck | 81 % at 1 s, 92 % at 1.5 s. At 1 s the neck pitches +13° and the head counters −8.4°, so the muzzle stays steady (same record). | Hips down 2.9 units, shins +21° at 1.5 s (same record). |
| Loop, all beats | head, tail | Body lower, head level and pointed at the prey, held still; tail straight and still (`documentaries-pp-nanuq-stalk-01`; head low and still, eye fixed: `documentaries-pp-raptor-stalk-01` notes). | Chest height changes about 2 units over the stride while the head pitch stays within 6° (`minecraft-berk-speed-stinger-sneak-01`). |
| 0 to 2.45 | swing foot | Foot carried forward slowly in the air, the hooked claw held clear (`documentaries-pp-raptor-stalk-01` 0 to 2.45 s; the lift-off is out of shot). | Stance foot carries the body. |
| 2.45 | toes | The lowest toe tip brushes the ground first (same record 2.45 s). | — |
| 2.45 to 3.45 | toes | The leading toe pad rolls down into contact 1.0 s after the tip touch (same record 3.45 s). | — |
| 3.45 to 4.85 | ankle | The toes flatten along the ground while the ankle advances above them (same record 4.85 s). | Hips pass over the new foot (inference). |
| 4.85 to 6.5 | planted foot | Toes stay planted for at least 1.65 s; the next lift is out of shot (same record). Repeat on the other side (inference). | — |
| Pause (any time) | head | Feet stop while the head keeps sampling; the torso turns to a new heading only when stepping resumes (`science-dupont-secretarybird-stalk-01`, first-pass time). | Long stillness is valid: a heron stands still 76 % of the time, 3 to 4 steps a minute (`science-mock-heron-stalk-01`, an extreme). |

Support order: one foot moves at a time; the body sits on the stance foot through the slow carry and moves over the new foot only as the ankle advances (`documentaries-pp-raptor-stalk-01`). Slow, high-lifted steps (`craft-tippett-struthiomimus-eggs-01`).

## Open first

Tyrannosaurus is the only class; the two video records come first.

1. `documentaries-pp-nanuq-stalk-01` (B, frames): a tyrannosaurid stalk, whole body, steady side view: lower body, level head, still tail. Unofficial re-upload; no beat times.
2. `documentaries-pp-raptor-stalk-01` (A, frames, re-timed): the foot clock: slow carry, tip-first touch, a slower roll onto the pads, a long plant. Only the foot is in frame; lift-off and the next step are out of shot.
3. `science-dupont-secretarybird-stalk-01` (A, frames): feet stop, head keeps searching, torso follows when stepping resumes. Grass hides the toes.
4. `documentaries-wwd99-dromaeo-nest-01` (B, frames): creep with the body low and level and the tail straight back. 1999 CG, far shot.
5. `minecraft-pr-indominus-stalk-01` (A, file): crouch entry with a neck-head counter that steadies the muzzle. Procedural; its state length varies.
6. `minecraft-berk-speed-stinger-sneak-01` (A, file): blocky low sneak loop, steady head over a moving chest. Dragon proportions; take the head steadiness.

## Numbers from blocky rigs

- Indominus crouch at full weight: neck1 +16.0°, head −10.3°, thighs −11.5°, shins +22.9°, metatarsi −12.6°, hips −2.9 units; 11 driven joints, no tail or jaw (`minecraft-pr-indominus-stalk-01`).
- Speed Stinger sneak, 1.16 s loop, 26 driven bones: Neck1 +55.5° at 0.22 s, Neck2 −28° at 0.3 s, head −33° to −27°; thigh +27.5° to −12.5° (0 to 0.6 s); feet −52.5° at 0.27 s; tail ±2° to ±7° (`minecraft-berk-speed-stinger-sneak-01`).
- Smilodon sneak, 2 s loop: legs ±6° at 0.5 and 1.5 s, trunk at a fixed low offset (`minecraft-up-smilodon-sneak-01`). Weak: a cat with tiny angles; take only the fixed trunk height.

## Species notes

- **Tyrannosaurus:** the export keeps the artist's keys; check them against these beats, do not remake them. Bones: `hips` → `shoulders` → neck1 to neck4, `head`; tail1 to tail4; legs `thighLeft` → `calfLeft` → `ankleLeft` → `footLeft` from `root` (01_house_numbers.md). Arms (`bicepLeft`, `forearmLeft`) stay tucked (inference). Do not copy a small-bird crouch depth to the T. rex (`research_notes/Animation resources and tools for Beta/08_live_animal_reference.md` C3).

## Code layers

Head look points the head at the prey (D333); keep the clip's head yaw near neutral so the layer does the aiming (inference). Tail lag stays on; a heavy tail settles slowly (D403). Footfall bounce is light by default (D347); the control bone can turn it down for the soft steps (D348; inference). Breathing stays in code (D338).

## Faults to avoid

- A slowed walk with walk poses: the stalk must read lower, with a level, still head (rule 19).
- Evenly spaced keys through the step; the step is a slow carry, a tip-first touch, a slower roll onto the pads and a long plant (rule 15).
- A planted foot that slides because the stalk speed does not match its foot sweep (guide section 6: no foot slide; the foot-slide rule in `research_notes/Animation resources and tools for Beta/06_movement_science.md`).
- Moving the body over the new foot before it is placed: the body's centre stays over the stance foot (rule 5).
- Keying a per-step body dip on top of the code footfall bounce (rule 13).

## Gaps

- No T. rex-sized stalk with a timed step; the step clock is a raptor foot close-up with the lift-off out of shot, so the full stride length in seconds is open.
- No record times the exit from the stalk into the attack.
