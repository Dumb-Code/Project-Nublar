# sniff_air: scenting the air

**Open rows:** Velociraptor: sniff air Needs export (JP3 file `sniffair`, bones match). Triceratops: `sniffair` To check in game (3 bones) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** detection and idle acts; Beta has no scent trails (`docs/plan/feature-specs.md` "Animations, sounds and visual effects per species" "Why each clip is needed"). A hungry animal sniffs air and ground more; an uneasy one looks around and sniffs more ("Dinosaur behaviour", Hunger and Stress). The exhale on each sniff can carry the foggy-breath effect in cold biomes ("Animations, sounds and visual effects per species" effects) and the snort sound ("Animations, sounds and visual effects per species" sounds); nostril effects start at the bone nearest the nostrils (D514).
**Length and loop:** loop. Mod sniff-air clips: Velociraptor 5.79 s, Triceratops 5 s, Dilophosaurus 4.54 s, T. rex 6 s, Gallimimus 7.88 s, Brachiosaurus 10.04 s (`research_notes/Animation clip references/01_house_numbers.md`). Small biped 5.5 to 6 s: aim, bobs, looks, one slow snout turn with an exhale, lower (the beat table below). A heavy quadruped holds the aim 3 s or more (`science-ethogram-elephant-sniff-01` 2.33 to 5.67 s, first-pass time).

## Beats

Feet stay planted in both classes (`science-ethogram-elephant-sniff-01`: feet still). Each sniff pulse is a short sharp exhale; the sound and breath effect start on it.

**Small biped (Velociraptor)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.25 | head | Snout tips up while the neck dips a little: the aim (`minecraft-ac-tremorsaurus-sniff-01`: neck +10°, head −15° at 0.25 s). | Body still. |
| 0.25 to 1 | head | Two quick sniff bobs of about 5°, one every 0.25 s (`minecraft-ac-tremorsaurus-sniff-01`); head and bill move up and back with each sniff (`science-cunningham-kiwi-scent-01`). | Small throat pump under the aimed snout (`science-weldon-alligator-sniff-01`; inference for the size). |
| 1 to 2.5 | head | Hold the aim with small looks in snaps and holds: the snout turns to the front in about 0.95 s, the head rolls about 15° and holds 0.25 s (`films-jp1-raptor-curious-01` 5.15 to 7 s; rule 8). | The lips may part to show the teeth, a small gape held about 0.75 s (same record, 2.05 s). |
| 2.5 to 4.6 | head | The head turns the snout in toward the scent over about 1.2 s and holds it about 0.65 s; then one quick exhale (`films-jp1-raptor-sniff-air-01` 3.6 to 5.45 s). | The breath cloud lasts about 0.75 s (same record). |
| 4.6 to 5.5 | head | Head eases down to about level over about 0.85 s (`films-jp3-raptor-call-01` 1.4 to 2.25 s). | Tail settles last (inference). |

**Heavy quadruped (Triceratops)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 2.3 | snout | The nose lifts and aims first, over about 2 s (`science-ethogram-elephant-sniff-01` 1 to 2.33 s, first-pass time). | Neck follows; shoulders stay still. |
| 2.3 to 5.7 | head | Hold the direction (`science-ethogram-elephant-sniff-01` to 5.67 s, first-pass time) with small snout bobs, about ±10° on a 0.5 s cycle (`minecraft-nat-bear-sniff-01`). | Hold drifts 1 to 3° (rule 9). |
| 5.7 to 8 | shoulders | If the scent is to the side, the shoulders turn after the nose has aimed (`science-ethogram-elephant-sniff-01` take; inference). The head lowers slowly (inference); the class holds 2 s or more (`docs/animation-clip-guide.md` section 3). | |

## Open first

- **Small biped:** `films-jp1-raptor-curious-01` (A, frames, timing checked): the snout to the front, a 15° cock held 0.25 s, then forward; the lips part to show the teeth; two angles split by a cut. Then `films-jp1-raptor-sniff-air-01` (B, frames, timing checked): the head turns the snout in, holds, and one exhale clouds the porthole; the frame hides the nostrils and most of the head. Blocky: `minecraft-ac-tremorsaurus-sniff-01` (A, file, checked_by opus): aim, two 0.25 s bobs, return in 1.5 s; leave its ±1.7° breathing under the clip to code. Bobs: `science-cunningham-kiwi-scent-01` (B, page).
- **Heavy quadruped:** `science-ethogram-elephant-sniff-01` (A, frames, first-pass): the nose aims first and holds the direction with the feet still; a trunk is flexible, so take the aim, rise and hold only. No second video record for this class: `science-elephantvoices-elephant-periscope-01` (B) is a page of stills that `grab.py` cannot fetch. Blocky: `minecraft-nat-bear-sniff-01` (A, file), a 0.5 s snout bob on a four-footed rig.

## Numbers from blocky rigs

- `minecraft-ac-tremorsaurus-sniff-01`: 1.5 s, 2 bones; neck +10° then −10°/−5°; head −15°/−20° alternating every 0.25 s.
- `minecraft-nat-bear-sniff-01`: 0.5 s loop; snout ±10°, neck ±2°.
- `minecraft-bed-warden-sniff-01`: 3.32 s; body yaw 32.5° at 0.56 s before head yaw 40° at 0.68 s, head pitch −35° at 1.52 s, then the other side by 2.8 s.
- `minecraft-bed-sniffer-longsniff-01`: 1 s; head −20° at 0.875 s after the nose stretch. Weak: its nose scale of 3× to 4× breaks the cube limit, and so does `minecraft-bed-sniffer-sniffsniff-01` (2.5× to 3×).
- Mod: Velociraptor `sniffair` 112 bones, body 49.9°, neck 20.2°, head 3.7°; Triceratops `sniffair` 3 bones (head, neck1, shoulder2), neck 17.4°, head 11° (01_house_numbers.md).

## Species notes

- **Velociraptor:** the export keeps the JP3 keys. The mod raptor `sniffair` also keys snout1 to snout4 and the quills (`tools/anim-refs/house_numbers.json`); a nostril flare can be a small snout-bone rotation, never a scale past 1.3 (inference; rule 21).
- **Triceratops:** neck1 and neck2 are short and the frill hangs from the head, so the lift is mostly head pitch with a shoulder2 assist, as in the mod clip (01_house_numbers.md; house_numbers.json). Heavy: holds of 2 s or more (guide section 3).

## Code layers

The clip keys the pitch and the sniff bobs; head look can keep the yaw toward the target (D333; inference). Breathing stays in code and must not double the sniff bobs ("Animations, sounds and visual effects per species", D338). Tail lag and footfall bounce stay in code; neck reach stays off.

## Faults to avoid

- A smooth, continuous head sway with no holds (rule 8).
- Sniff pulses at even, metronome spacing (rule 15).
- A stretched nose cube (rule 21).
- A quadruped that turns the body with the head on the same key (rule 1).
- A head that drops back in a snap: the JP3 raptor lowers over about 0.85 s (`films-jp3-raptor-call-01`).

## Gaps

- No live small theropod or ground bird sniffing the air in a timed, clear shot; the small-biped timing comes from JP1 puppet heads and a blocky file. No record shows the nostrils working: the sniff bobs come from blocky files and a kiwi study.
- The quadruped nose aim comes from an elephant trunk; no horned quadruped sniff record.
