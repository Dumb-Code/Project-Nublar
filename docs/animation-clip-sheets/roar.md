# roar: held open-jaw roar

**Open rows:** Tyrannosaurus: roar 3 Missing; roar 2 Needs export (rex file `roar2`, bones match). Dilophosaurus: roar older and roar young Need conversion (REPO `roar_older.dca`, `roar_young.dca`). The mod `roar` (T. rex) is the only roar that plays today (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the T. rex warning before an attack (`docs/plan/feature-specs.md` "The player: threat displays, detection, keeper memory" warning clips: Roar); threat variety and rank contests ("Animations, sounds and visual effects per species" "Why each clip is needed"). A roar scares passive mobs and villagers ("The player: threat displays, detection, keeper memory"). The Dilophosaurus roars are its own clips; its warning is the intimidate display ("Animations, sounds and visual effects per species", "The player: threat displays, detection, keeper memory").
**Length and loop:** one-shot. The warning lasts as long as the clip ("The player: threat displays, detection, keeper memory"). Mod roars: T. rex 7.54 s, Triceratops 3.54 s, Brachiosaurus 9.5 s, Velociraptor 2.75 s (`research_notes/Animation clip references/01_house_numbers.md`). Big biped: 8 to 10 s for a full roar (rise and hold of at least 6.45 s in `films-jp1-rex-roar-01`, plus the 3.75 s close of `actiongames-isle-rex-call-01`; inference: two records joined); 3.75 to 4.65 s for a two-pulse roar (`documentaries-lop-rex-roar-01`); 2 to 4 s for a short warning roar (`minecraft-rift-tyrannosaurus-roar-01`, `minecraft-up-tyrannosaurus-rex-roar-blend-01`). Mid biped: 2 to 3.5 s (inference from the class table, `docs/animation-clip-guide.md` section 3, and the Dilophosaurus `call` of 2.5 s in 01_house_numbers.md).

## Beats

The feet stay planted through the rise and hold; the knees carry the dip and the chest lift. One hind foot steps back under the body in the close (`actiongames-isle-rex-call-01` 7.6 s; the record does not say which foot). Sound starts as the teeth part, when the snout passes level (`films-jp1-rex-roar-01` 1.2 s).

**Big biped (Tyrannosaurus roar 3)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.2 | neck, head | Rise from a low muzzle (over a kill): the neck uncoils upward; the snout reaches level and the teeth part at 1.2 s (`films-jp1-rex-roar-01`). Or start with a dip: the head and chest drop to just above the ground by 1.4 s, then rise (`actiongames-isle-rex-call-01` 0.4 to 1.55 s). | Knees bend in the dip; tail tip stays raised (`actiongames-isle-rex-call-01`; rule 12). |
| 1.2 to 2.05 | head, then jaw | Head points up, jaws wide at 2.05 s (`films-jp1-rex-roar-01`). After a dip the rise to a gape of about 45° takes 2.3 s (`actiongames-isle-rex-call-01` 1.55 to 3.85 s). | Neck peaks 0.6 s after the head (`minecraft-up-tyrannosaurus-rex-roar-blend-01`: head 1.875 s, neck 2.5 s). Tail starts its sweep at 2.05 s (`films-jp1-rex-roar-01`). |
| 2.05 to 6.45 | head | Hold with the head high for 4.4 s or more; the film cuts at 6.45 s with the head still up (`films-jp1-rex-roar-01`). Small side-to-side head shake in a 3 s hold (`documentaries-wwd25-rex-roar-01`, first-pass time). | Tail curls across the other way (`films-jp1-rex-roar-01` 4.95 s); tail yaw −9.5° then +10° (`minecraft-up-tyrannosaurus-rex-roar-blend-01` 1.33 s and 3.33 s). |
| 6.45 to 10.2 | head | Close: the muzzle starts down with the gape still wide; the jaw narrows 0.95 s later; the head passes the shoulder line at 2.05 s in, the jaw is at rest at 3.45 s in, level stance at 3.75 s in (`actiongames-isle-rex-call-01` 4.7 to 8.45 s, joined to this clock: inference). | Head stops with one overshoot and settle (`films-sws-rex-rehearsal-01`). Tail swings up in the last settle (`actiongames-isle-rex-call-01`). |
| Two-pulse variant, 0 to 4.65 | jaw | First gape high at 0.55 s, held 0.65 s; jaw narrows to a small gap from 1.2 s; the head pushes down and forward into a lower second gape at 2.45 s, held 0.8 s; mouth shut at 3.75 s; head stays low 0.9 s (`documentaries-lop-rex-roar-01`). | Head draws back as the jaw closes (same record). |
| Short roar, 0 to 2.08 | body, neck | Body −20° and neck +20° wind-up at 0.32 s; reverse to body +15°, neck −15° with jaw 22.5° at 0.64 s; jaw held to 1.76 s while the head rolls ±7.5° every 0.16 s; shut at 1.92 s (`minecraft-rift-tyrannosaurus-roar-01`). | Body back at 2.08 s (same record). |

**Mid biped (Dilophosaurus roar older and roar young)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.3 | head | Wind-up: head draws back and a little down, the dip before a forceful action (rule 6; length inference). | Tail tip lifts (inference). |
| 0.3 to 0.7 | head, jaw | Head snaps up and forward in about 0.4 s (guide section 3, mid biped) as the jaw opens wide. | Neck peaks 2 ticks after the head (rule 2). |
| 0.7 to 2.5 | jaw | Hold about 1.8 s (inference inside the class hold of 1 to 4 s, guide section 3) with small forward jerks of the head (`documentaries-wwd25-spino-gape-01`, 2 to 3 s gape, first-pass time). | Head drift 1 to 3° (rule 9). |
| 2.5 to 3.5 | jaw | Jaw shuts; the head lands 0.3 to 0.5 s later (rule 3). The way back (1 s) is longer than the way out (0.7 s) (rule 10). | Tail settles last. |

## Open first

- **Big biped:** `films-jp1-rex-roar-01` (B, frames, timing checked): the rise from the low muzzle, the teeth parting at level and the 4.4 s hold with the tail sweep; the banner hides the jaw mid-roar and the cut hides the close. Then `actiongames-isle-rex-call-01` (A, frames, timing checked): the dip before the rise and the 3.75 s close with one foot step; a call, so take the timing, not the meaning. Also `documentaries-lop-rex-roar-01` (A, timing checked): two pulses, legs hidden.
- **Big biped, blocky:** `minecraft-up-tyrannosaurus-rex-roar-blend-01` (A, file): head reversal 0.6 s ahead of the neck and a tail counter-yaw; its jaw follows movement speed in game, so read no gape from it. `minecraft-rift-tyrannosaurus-roar-01` (A, file, checked_by opus): a 2.08 s roar with body and neck wind-up and a held jaw.
- **Mid biped:** `documentaries-wwd25-spino-gape-01` (B, frames, first-pass): a mid-size theropod gape held 2 to 3 s with small forward jerks; heads only. Then `science-crocodiles-world-alligator-bellow-01` (A, frames, first-pass): the chest swell of a shut-mouth roar, not the jaw.

## Numbers from blocky rigs

- Lengths: 1 s (`minecraft-bed-ravager-roar-01`), 2.08 s (`minecraft-rift-tyrannosaurus-roar-01`), 4 s (`minecraft-up-tyrannosaurus-rex-roar-blend-01`), 4.2 s (`minecraft-bed-warden-roar-01`). Cuboid cries 3 to 4 s (`craft-cobblemon-tyrantrum-roar-01`).
- Jaw: 22.5° held 1.12 s (`minecraft-rift-tyrannosaurus-roar-01`); 40° half-sine (`minecraft-bed-ravager-roar-01`). Head −31° at 1.875 s, neck −22.5° at 2.5 s (`minecraft-up-tyrannosaurus-rex-roar-blend-01`). Body −20° then +15° (`minecraft-rift-tyrannosaurus-roar-01`).
- Mod T. rex `roar`: 90 bones, jaw 60.2°, head 32°, neck 22.4°, body 20°, tail 10.3° (01_house_numbers.md).
- Weak: the ravager keys only the jaw; the warden's arm swing of −120° is humanoid; use only its body rock (+50° at 2.82 s).

## Species notes

- **Tyrannosaurus:** neck1 to neck4, head, head2, jawLower1 to jawLower5, lowerJaw6B, jawUpper1, jawUpper2, throat1 to throat5, tail1 to tail4 (01_house_numbers.md). Roar 2 is an export of the artist's `roar2`: keep its keys. Roar 3 needs a silhouette apart from `roar` and `roar2` (inference). Spit particles, breath rings and screen shake come with the roar ("Animations, sounds and visual effects per species" effects) and start inside the mouth (D500), so the jaw must be open at the sound frame.
- **Dilophosaurus:** neck1 to neck5, head, head2, jawLower1 to jawLower7, jawUpper1, jawUpper2; frillLeft1 to 6 and frillRight1 to 6 hang from neck5 (model file). Leave the frill to the intimidate and spit clips so it keeps one meaning (inference; rule 19). Spit particles come with its roar ("Animations, sounds and visual effects per species" effects).

## Code layers

Turn head look off with the control bone from the wind-up to the end of the close (D348 names the roar). Neck reach stays off. Tail lag can stay on; keep the clip's tail keys near the 10° of the mod roar (01_house_numbers.md). Breathing and footfall bounce stay in code.

## Faults to avoid

- Starting straight from idle with no dip or low head (rule 6).
- A peak that freezes on one key, or a short pulse in place of the hold (rule 9).
- Head and neck reaching the peak on the same key (rule 2).
- Head and tail swinging the same way during the hold (rule 1: the tail counters).
- Head landing before the jaw shuts (rule 3); a way back, from the end of the hold to rest, shorter than the way out (rule 10).
- A Dilophosaurus roar that opens the frill and reads as the intimidate (rule 19).

## Gaps

- No mid-size theropod roar in clear, whole-body view. The Dilophosaurus beats are inference from the class table and a heads-only Spinosaurus gape.
- No single record shows a full rex roar from rise to rest: the film cuts during the hold, so the close comes from a call record. No record times the sound onset against the jaw; the sound start at the level crossing is read from `films-jp1-rex-roar-01`.
