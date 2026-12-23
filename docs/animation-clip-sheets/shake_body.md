# shake_body: whole-body shake

**Open rows:** Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus: Missing (`research_notes/Animation clip references/00_inventory.md`). Nothing stands in. The Velociraptor `shakebody` clip in the mod is a head shake, not a body shake (00_inventory.md). The Tyrannosaurus has its `shakebody` clip and no open row.
**Plays when:** an idle act on every species, one of the T. rex card extras ("Animations, sounds and visual effects per species" "Why each clip is needed"). Shake body is in the idle list of all six ("Dinosaur behaviour"). A T. rex wakes with a yawn and a shake ("Dinosaur behaviour", Tyrannosaurus routine).
**Length and loop:** one-shot. The mod's T. rex `shakebody` is 2.5 s, not looped, 10 bones (`research_notes/Animation clip references/01_house_numbers.md`). Small biped 1.2 to 1.8 s and mid biped 1.5 to 2 s (`science-discovery-dog-shake-01` 1.81 s, first-pass; `minecraft-java-wolf-wet-shake-01` 2 s). Heavy quadruped 2 to 2.5 s (`minecraft-up-triceratops-shake-blend-01` 2 s). Sauropod about 3 s (`minecraft-up-brachiosaurus-shake-01` 3 s). Rate (class table): small biped 4 to 6 Hz, mid biped about 4 Hz, heavy quadruped 1 to 2 Hz shudder, sauropod a slow neck wave with no fast shake (`science-dickerson-mammals-shake-01`: 4.5 Hz in dogs; frequency falls with mass).

## Beats

Small biped (Velociraptor) and mid biped (Dilophosaurus, Gallimimus). The dog and wolf records serve all three; only the rate and the length differ. The dog times are first-pass times. All feet stay planted and carry the weight the whole time (`science-dickerson-mammals-shake-01`: four paws planted).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.25 | head | Neck rises and the muzzle angles up (`science-discovery-dog-shake-01` t=0.24). | Body still. |
| 0.25 to 0.65 | head | Roll starts at the head and runs into the shoulders (dog t=0.62). Head, shoulders, trunk and tail peak in turn, 0.04 to 0.08 s apart (`minecraft-java-wolf-wet-shake-01` 0.90, 0.98, 1.06, 1.10 s). Spine roll stays small, a few degrees on the trunk (`research_notes/Animation clip references/07_science.md`: keep skeletal roll smaller than the skin swing). | Arms swing out against the trunk roll (`science-ortega-hummingbird-shake-01` wings twist opposite the body; inference for arms). |
| 0.65 to 1.2 | trunk | Two to four cycles at the class rate, each smaller than the last (inference). The rump and tail still oscillate after the head steadies (dog t=1.43). | Quills and fingers peak 1 tick after the arm (inference). |
| 1.2 to 1.6 | head | Head settles first; the tail rebounds once and stops (dog t=1.81). Mid biped: stretch every time by about 1.2 (inference). | Feet never move. |

Rule 2's 2-tick step between peaks would put neighbours near opposite phase at 4 to 6 Hz; the wolf steps its peaks 1 to 2 ticks apart, and this sheet keeps 1 tick (inference).

Heavy quadruped (Triceratops).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.3 | head | Head lifts a little before the shake (dog t=0.24; transfer is inference). | Four feet planted. |
| 0.3 to 1.6 | head and neck | Roll at 2 Hz: neck and head about ±10°, the head 30° of phase ahead of the neck; trunk only about ±2.5°; tail answers about ±5° (`minecraft-up-triceratops-shake-blend-01`). The wave runs head to tail (inference, from the big-biped row of the class table). | Hips and tail peak after the neck (rule 2). |
| 1.6 to 2.3 | head | Amplitude dies out; the head settles before the tail (inference). | The file stops the tail at 1.92 s, before the head and neck at 2.0 s; let the tail stop last (inference). |

Sauropod (Brachiosaurus). A slow wave, not a shake.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.35 | trunk | The trunk rolls first, about −2.2° (`minecraft-up-brachiosaurus-shake-01` body roll at 0.33 s). | Four feet planted. |
| 0.35 to 1.0 | tail | Tail rolls about −4.3° (same, 1.0 s). | Head dips −1.7° at 0.67 s (same). |
| 1.0 to 1.5 | neck base | Neck pitch peaks +4.83° at 1.25 s; the head peaks last, +4.98° at 1.42 s (same; class table). | none |
| 1.5 to 3.0 | neck | Neck and head back to rest by 2.0 s; tail by 2.46 s (same). | Hold still to the end. |

## Open first

All classes: the only body-shake videos are dogs. 1. `science-discovery-dog-shake-01` (A, frames): wet dog, side view, feet in frame. Read the order: muzzle up, head, shoulders, then rump and tail. First-pass times; skin and ears swing more than the spine. 2. `science-bbc-dog-shake-01` (B, frames): planted limbs around a twisting chest. Extreme slow motion: use it for order only, its seconds are not real time.
Small biped (Velociraptor) and mid biped (Dilophosaurus, Gallimimus), after 1 and 2: 3. `minecraft-java-wolf-wet-shake-01` (A, file, checked_by opus): head-to-tail peaks 4 ticks in all at equal −27°; use smaller trunk angles. 4. `science-dickerson-mammals-shake-01` (B, page): 4.5 Hz and the mass rule; the 90° is loose skin, not bone.
Heavy quadruped (Triceratops), after 1 and 2: 5. `minecraft-up-triceratops-shake-blend-01` (A, file, checked_by opus): trunk ±2.5°, neck and head ±10°, 2 Hz; no leg keys.
Sauropod (Brachiosaurus), after 1 and 2: 6. `minecraft-up-brachiosaurus-shake-01` (A, file, checked_by opus): trunk first, neck then head, all near 5°.

## Numbers from blocky rigs

- Lengths 1 s (`minecraft-up-talpanas-shake-blend-01`), 2 s (`minecraft-java-wolf-wet-shake-01`, `minecraft-up-triceratops-shake-blend-01`), 3 s (`minecraft-up-brachiosaurus-shake-01`), 4 s (`minecraft-up-ulughbegsaurus-shake-blend-01`), 4.5 s (`minecraft-up-tyrannosaurus-rex-shake-blend-01`).
- Bones keyed or driven: 4 (wolf, triceratops) to 7 (ulughbegsaurus, tyrannosaurus).
- Trunk roll: ±2.5° (triceratops), −2.17° (brachiosaurus), ±10° on a 1 s cycle between keys (tyrannosaurus). Neck and head roll: ±10° (triceratops); pitch about 5° (brachiosaurus).
- Talpanas (re-measured) spreads the wings to ±100° at 0.375 s while the trunk pitches ±5° and rolls up to 10° at 0.31 s: an idea for the Gallimimus arms, at much smaller angles (inference).
- Weak: `minecraft-up-ulughbegsaurus-shake-blend-01` pitches the body 25° and the neck 25°; it is not a roll. The tyrannosaurus clip ends with an open jaw at 40°, which is not part of a body shake.
- Mod T. rex `shakebody`: body 1.66°, neck 10°, head 10°, tail 1.08° (01_house_numbers.md).

## Species notes

- **Velociraptor:** hips, shoulders, neck1 to neck5, tail1 to tail4, bicepLeft and bicepRight with quills14 to quills17 (01_house_numbers.md). The quills can trail the arms.
- **Dilophosaurus:** hips, shoulders, neck1 to neck5, tail1 to tail4, tailLower. About 400 kg: about 4 Hz (class table).
- **Gallimimus:** hips, chest, neck1 to neck8, armRight1 and armLeft1 chains, tail1 to tail4. The long neck can carry a visible wave (inference).
- **Triceratops:** hips, body, shoulder, neck1, neck2, tail1 to tail4. The front legs hang from Root, not from the body: a trunk roll does not move them, so check the shoulder joint for seams.
- **Brachiosaurus:** hips, body, neck1 to neck7, tail1 to tail5. About 29 t: no fast shake (class table).

## Code layers

- Turn head look down with the control bone for the whole clip (D348).
- Breathing stays code (D338); tail lag does not apply, because the animal does not turn (D403).
- No footfall bounce: no foot moves.

## Faults to avoid

- Spine roll as large as the dog's skin swing: seams open at the joints (rule 21).
- Head, shoulders, hips and tail peak on the same key (rule 2); the head leads, as in the dog's lift at t=0.24.
- Equal amplitude for the whole shake; let each cycle be smaller. Rule 15's two poses per second does not fit a shake: the class table sets the rate.
- Left and right arms swing as mirrors (rule 16).
- A foot slides under the rolling trunk: the feet carry the weight throughout (rule 5; guide section 6).

## Gaps

- No dinosaur, crocodilian or bird body shake in clear view in any family (`research_notes/Animation clip references/03_documentaries.md` and `research_notes/Animation clip references/05_actiongames.md` gaps). The beats rest on dog, wolf and blocky clips.
- The 1 to 2 Hz shudder for the big three is an inference (`research_notes/Animation clip references/08_craft.md` rule 14).
- No reference sets how many cycles a small biped makes; two to four is inference.
- The two timing-checked records filed under this clip show no shake in their beats: `documentaries-ia-elasmo-wallow-01` is a mud roll and `parksims-pz2-ostrich-dustbath-01` is a dust bath. They do not fill the gap.
