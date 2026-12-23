# drink: head at the water

**Open rows:** Velociraptor: drink Needs export (JP3 file `drink`, `drink2`, bones match). Triceratops: drink 2 Needs export (REPO `drink2`). Gallimimus: `drink` To check in game (agent-made 5 s loop: the body tips forward, the neck arches to the water, two sips with a swallow lift) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** thirst falls below the 75 % seek line, until full (`docs/plan/feature-specs.md` "Dinosaur behaviour", Feeding); head at the water ("Animations, sounds and visual effects per species"). A very thirsty animal that stands in water drinks there ("Dinosaur behaviour", D384). Water runs from the mouth along the jaw seam for about 2.5 s after a drink, and a small splash marks the snout meeting the water ("Animations, sounds and visual effects per species" effects, D503).
**Length and loop:** loop of sips. Mod drinks: Velociraptor `drink` 3.625 s and `drink2` 9.54 s, Triceratops `drink` 7.08 s, Gallimimus `drink` 5 s, T. rex 9.125 s, Brachiosaurus 20.72 s (`research_notes/Animation clip references/01_house_numbers.md`). Per sip: small biped 1.5 to 2 s (`parksims-jwe3-raptor-drink-01`, first-pass time); mid biped about 1.5 to 2.1 s (`science-degen-ostrich-peck-01` 1.56 s per sip; `minecraft-fa-gallimimus-drink-01` 2.1 s); heavy quadruped about 3 s (`minecraft-fa-triceratops-drink-01`).

## Beats

Feet stay planted in all three classes; the quadruped's forelegs bend but do not step (`documentaries-wwd99-placerias-drink-01`). Water sound and drips start as the snout touches and as it lifts.

**Small biped (Velociraptor)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 | head | Quick dip of the head to the water (`parksims-jwe3-raptor-drink-01` 0 s, first-pass time). A big theropod lowers neck and chest together over about 3 s, nose to the surface first (`documentaries-pp-tarbo-drink-01` 11.7 to 14.85 s); a raptor dip is a scaled-down version (inference). | Tail rises as the head goes down (rule 12; `films-reb-rex-sniff-ground-01` shows a rex tail high at the water). |
| 0.5 to 1.7 | jaw | Scoop: the lower jaw dips through the surface and the head presses down about 1 s; the jaw shuts just above the surface (`documentaries-pp-tarbo-drink-01` 15.2 to 16.85 s). Scoop, then tip-up (`science-gussekloo-rhea-drink-01`, order only). | Body still. |
| 1.7 to 2 | head | Snout-up swallow: a small tip-up, not a full neck rise (`parksims-jwe3-raptor-drink-01` 1.7 s, first-pass time; `science-gussekloo-rhea-drink-01`). In the theropod the lifts are small scoops forward and up, about 0.65 s each, the jaw parting as the muzzle leaves the water (`documentaries-pp-tarbo-drink-01` 19.05 to 22.2 s). | Next dip at about 2 s (`parksims-jwe3-raptor-drink-01`, first-pass time). |

**Mid biped (Gallimimus)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.2 | head | Small opposite lift first: head 18.8°, neck1 −5.8° (`minecraft-fa-gallimimus-drink-01` 0.2 s). | |
| 0.2 to 1.4 | neck base | Neck goes down to the water: neck1 59° at 0.8 s, 66° at 1.4 s; jaw opens 45° at 1.4 s (`minecraft-fa-gallimimus-drink-01`). | Lower body tips 11.4° at 1.56 s after the neck (same record); shoulders stay put (`science-waterside-ostrich-drink-01` 2 s, first-pass time). |
| 1.4 to 3 | head | First-pass times: bill lifts a little and the distal neck curls, then the neck extends low again (`science-waterside-ostrich-drink-01` 2 to 3 s). An emu may shake the head during a gulp (`science-menon-emu-forage-01`). | Only the bill and the top of the neck work. |
| 3 to 6.3 | neck | First-pass times: after about three low sips, a tall look-up: S-bend withdrawal, neck up, head high about 2 s (`science-waterside-ostrich-drink-01` 3.67 to 6.3 s). | Legs stay planted throughout (same record). |

**Heavy quadruped (Triceratops)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.8 | head | Head tips down first, 12.4° at 0.82 s (`minecraft-fa-triceratops-drink-01`). | |
| 0.8 to 1.5 | neck | Neck to 25° and beak open 38.7° at 1.48 s; lower forearms bend about −25° and upper body tips 10° at 1.5 s (`minecraft-fa-triceratops-drink-01`). | Tail −5° as counterweight (same record). |
| 1.5 to 5 | head | Head stays low at the water for seconds (`documentaries-wwd99-placerias-drink-01`, no time measured). | Hold drifts 1 to 3° (rule 9). |
| 5 to 7 | neck | Lift and recover; forearms straighten after the head is up (`minecraft-fa-triceratops-drink-01` forearm back at 2.5 s; inference for the order). | |

## Open first

- **Small biped:** `parksims-jwe3-raptor-drink-01` (B, frames, first-pass): a raptor dip and a snout-up swallow, 1.5 to 2 s per sip, and a neighbour that looks up; small in frame. Then `documentaries-pp-tarbo-drink-01` (A, frames, timing checked): a big theropod drink: the chest follows the long neck drop, a pause at the surface, small forward scoops; hindquarters cropped. No other raptor drink is on video.
- **Mid biped:** `science-waterside-ostrich-drink-01` (A, frames, checked_by opus, first-pass): three low sips, then a tall look-up; the neck unfolds on a different rhythm from the bill; feet partly behind a rock. No second video record for this class: read `minecraft-fa-gallimimus-drink-01` (A, file), a 2.1 s sip with an opposite lift first, and `science-gussekloo-rhea-drink-01` (B, page): a scoop and a small tip-up.
- **Heavy quadruped:** `documentaries-wwd99-placerias-drink-01` (B, frames, first-pass): heavy quadrupeds hold the head low for seconds, neighbours lift out of phase; not a dinosaur. No second video record for this class: read `minecraft-fa-triceratops-drink-01` (A, file): the forearms bend to bring the beak to the water.

## Numbers from blocky rigs

- `minecraft-fa-gallimimus-drink-01`: 2.1 s, 13 bones; neck1 66.2° at 1.4 s, neck 59.4° at 1.08 s, head −53° at 1.7 s, jaw 45.2° at 1.4 s; body 11.4°; tail −7.5°; arms −11°.
- `minecraft-fa-triceratops-drink-01`: 3 s, 17 bones; beak 38.7°, neck 25° at 1.48 s; head 12.4° at 0.82 s; lower forearms −24.6° and −25°; hands 20° and 25°; upper body 10°.
- Mod: Velociraptor `drink` neck 49.6°, head 32.5°, body 32.5°; Triceratops `drink` 15 bones, head 16.2°, neck 8.6°; Gallimimus `drink` body 34.1°, neck 36°, head 15.8° (01_house_numbers.md).
- Cuboid elephant `drink` is 2 s (`craft-naturalist-elephant-idle-01`). Weak: the Fossils Triceratops arms nearly mirror.

## Species notes

- **Velociraptor:** the export keeps the JP3 keys. neck1 to neck5 are short; the tail counters the dip.
- **Gallimimus:** neck1 to neck8 make the arc; the shipped agent clip is the one to check in game (00_inventory.md).
- **Triceratops:** neck1 and neck2 are short, so the forelegs bend to bring the beak down (`minecraft-fa-triceratops-drink-01`); the frill stays still.

## Code layers

Neck reach (D333) brings the snout to the water surface: key a nominal water height. Turn head look down with the control bone for the sips; let it ease back in for a look-up. Breathing, tail lag and footfall bounce stay in code.

## Faults to avoid

- A full neck rise after every sip (`science-gussekloo-rhea-drink-01`: water uptake is a scoop and a small tip-up).
- Head down with no tail or body counter (rule 12).
- Sips evenly spaced and identical (rule 15).
- Bent forelegs that slide on the ground (rule 5; quality bar).
- Neighbours drinking in step (rule 25: code starts each animal on its own clock).

## Gaps

- No live heavy quadruped drink with timing; the Triceratops beats rest on a blocky file and 1999 CG.
- No close, steady raptor-sized theropod drink: the raptor sip times are first-pass game times, and the timed theropod drink is a Tarbosaurus, much bigger than the raptor.
