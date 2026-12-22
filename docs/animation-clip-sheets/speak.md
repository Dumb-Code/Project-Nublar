# speak: short vocal

**Open rows:** Gallimimus: Missing. The other five species have a `speak` clip in the mod (`research_notes/Animation clip references/01_house_numbers.md`); no stand-in plays for the Gallimimus today.
**Plays when:** an idle act on every species (`docs/plan/feature-specs.md` "Animations, sounds and visual effects per species" "Why each clip is needed", the T. rex card extras); a satisfied animal greets a mate with it ("Dinosaur behaviour", Company). It is a short head clip that plays over walking through the head overlay (D341).
**Length and loop:** one-shot. The mod's own speak clips run 1.125 s (Velociraptor) to 2.875 s (Tyrannosaurus); Dilophosaurus `speak2` is 1.5 s (01_house_numbers.md). For the Gallimimus use 1.0 to 1.5 s (inference from the 0.68 s emu double whistle in `science-legendary-emu-speak-01`, first-pass time, and the 2 s file clip `minecraft-fa-gallimimus-speak-01`). Keep it shorter than the Gallimimus `calling` clip, 2.625 s (01_house_numbers.md).

## Beats

Mid biped (Gallimimus). Head, neck, jaw and tail bones only.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.15 | head | Small tip of the head about 10° the opposite way to the main accent (`minecraft-ac-tremorsaurus-speak-01`: head +10°, neck −5° at 0.15 s). The neck base lifts a little as the in-breath (inference; a head overlay keys no chest, D341, and rule 18 asks for a chest key only on the three big species). | Jaw stays shut. |
| 0.15 to 0.5 | jaw | Jaw opens to 20 to 26° (`minecraft-fa-gallimimus-speak-01` 25.98° at 0.5 s; `minecraft-up-velociraptor-chatter-blend-01` 22.5° at 0.625 s). First note; the head stays nearly level (`science-legendary-emu-speak-01` 0.2 s, first-pass time). Sound starts here, on the first jaw-open frame. | neck1 follows to about −17° at 0.5 s (`minecraft-fa-gallimimus-speak-01`). |
| 0.45 to 0.7 | head | Second short note about 0.24 s after the first; the head dips down and forward over it (`science-legendary-emu-speak-01` 0.44 to 0.6 s, first-pass time). The jaw gives a smaller second open (inference). | neck6 to neck8 peak 2 ticks after the head, one group at a time (rule 2). |
| 0.7 to 1.2 | jaw | Jaw closes first. The head accent peaks after the jaw peak (`minecraft-fa-gallimimus-speak-01`: head −16.82° at 1.152 s against jaw peak at 0.5 s), then the head returns 0.3 to 0.5 s after the jaw is shut (rule 3). | Tail tip makes one small late drift and settles (inference). |

No feet leave or load the ground; the legs belong to the walk or idle under the overlay.

## Open first

- **Mid biped (Gallimimus), video:** `science-legendary-emu-speak-01` (A, frames, first-pass; read at 25 frames per second): emu chick, two notes 0.24 s apart and a head dip on the second. Do not copy the nearly shut bill; a cuboid beak needs a visible gape to read at distance (inference). Then `films-jp1-dilo-curious-01` (B, frames, first-pass): a mid biped hoots with small head bobs and tilts while the throat moves; night and rain.
- **Blocky files:** `minecraft-fa-gallimimus-speak-01` (A, file): jaw peak first, head accent later; not its slow close (one key from 0.5 s to 2.0 s). `minecraft-ac-tremorsaurus-speak-01` (A, file): an opposite head tip before the gape; copy the order, not the 30° jaw. `minecraft-up-velociraptor-chatter-blend-01` (A, file): spacing of jaw openings; skip its body and arm keys.
- **Speak against call:** `actiongames-isle-rex-call-03` (B, frames, first-pass): the Isle "Voice" has almost no body motion and a small jaw only.

## Numbers from blocky rigs

- Lengths: 0.75 s (`minecraft-ac-tremorsaurus-speak-01`), 2 s (`minecraft-fa-gallimimus-speak-01`), 3 s (`minecraft-up-triceratops-chatter-blend-01`, `minecraft-up-velociraptor-chatter-blend-01`).
- Bones keyed: 3 to 9 (same four records).
- Jaw peak: 22.5° to 30° on theropods and the Gallimimus (`minecraft-up-velociraptor-chatter-blend-01`, `minecraft-fa-gallimimus-speak-01`, `minecraft-ac-tremorsaurus-speak-01`); 51.88° on the Triceratops chatter (`minecraft-up-triceratops-chatter-blend-01`).
- Head pitch: −16.8° to −25° (`minecraft-fa-gallimimus-speak-01`, `minecraft-up-velociraptor-chatter-blend-01`); neck 10° to 21.6° (`minecraft-ac-tremorsaurus-speak-01`, `minecraft-fa-gallimimus-speak-01`).
- Body: 0° in the tremorsaurus and Fossils clips; 15° (`minecraft-up-velociraptor-chatter-blend-01`) and 4.6° (`minecraft-up-triceratops-chatter-blend-01`). Those two are weak examples for a head-only overlay.
- The mod's own speak clips: jaw 12° to 42.25°, head 5.5° to 30°, 5 to 90 bones keyed; the Brachiosaurus `speak` shows 0° peaks, with 8 string values skipped (01_house_numbers.md).

## Species notes

- **Gallimimus:** eight neck bones (neck1 to neck8), head, HeadLower, jawLower1 to jawLower6, jawUpper1 and jawUpper2, tail1 to tail4 (01_house_numbers.md). The neck is held tall in a tight S (`research_notes/Animation clip references/02_films.md`), so put the accent in neck6 to neck8 near the head (inference). A toothless beak: the gape is the whole visible signal. Stay well under the `calling` jaw of 49° and head of 26° (01_house_numbers.md) so speak never reads as the call (inference).

## Code layers

- D341: the clip plays over walking. Key only head, neck, jaw and tail bones. No hips, chest, arms or legs.
- Head look (D333) can stay on: the speak is short and is aimed at a mate (inference). Do not key a head yaw that fights it.
- Leave breathing, tail lag and footfall bounce to code. No control-bone change is needed.

## Faults to avoid

- Keys on the chest, arms or legs: they fight the walk under the overlay (D341).
- Jaw open and head accent on the same key (rule 2). The Fossils clip separates them by 0.65 s.
- One long held gape: speak is one or two short notes, about 0.24 s apart in the emu (`science-legendary-emu-speak-01`).
- The head lands before the jaw shuts (rule 3).
- A gape near the call size: speak then reads as the call (rule 19).
- Keys evenly spaced through the clip (rule 15).

## Gaps

- No adult ornithomimid or ratite short vocal in clear view: the emu is a chick with a near-shut bill. The jaw size is taken from blocky clips.
- The second, smaller jaw pulse and the neck-base in-breath are inference.
