# limp: low-health walk

**Open rows:** Tyrannosaurus: Placeholder (stand-in: the rex file `injured` clip). Velociraptor: Missing twice (Nublar model and Sorna JP3 model). Dilophosaurus: Missing. Triceratops: Placeholder (stand-in: `injured`). Brachiosaurus: Missing. Gallimimus: Missing (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** below 30 % health the limp replaces the walk (`behaviour.limp_health_fraction` 0.30, a config value; D92; "Animations, sounds and visual effects per species" animation rules). Each species needs its own limp clip.
**Length and loop:** loop, one full stride (both feet). Mid biped: 1.3 s from head dip to head dip (`actiongames-isle-galli-limp-01`). Big theropod: about 1.8 s per stride (`documentaries-bal-allo-limp-01`, first-pass time). Lame birds take shorter strides over shorter stride times (`science-caplen-broiler-limp-01`), so keep the limp cycle no longer than the species walk (inference). House walks: T. rex 2.25 s, Velociraptor 0.96 s, Dilophosaurus 1.33 s, Triceratops 3 s, Brachiosaurus 4.04 s, Gallimimus 1.875 s (`research_notes/Animation clip references/01_house_numbers.md`). No house limp exists; the Triceratops stand-in `injured` is a 3.17 s one-shot.

## Beats

Pick one hurt leg and keep it for the whole clip (inference). In a biped the limp reads from the head more than from the legs (`actiongames-isle-galli-limp-01`). The head bob is the one fast part; the body stays slow (guide rule 14).

**Small and mid biped (Velociraptor, Dilophosaurus, Gallimimus).** Times on the 1.3 s Gallimimus cycle; scale to the species cycle (inference).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 | neck, head | Low point: neck folded into a tight S, beak near the breast, head at shoulder height (`actiongames-isle-galli-limp-01` 1.1 s and 2.4 s). One upper leg is flexed behind the body (same record 3.75 s). | Tail angled down behind (same record 1.1 s). |
| 0 to 0.65 | neck | Neck extends up and forward; head reaches its high point 0.65 s after the dip (same record 1.1 to 1.75 s, 2.4 to 3.05 s). | Body levels (inference). |
| 0.65 to 1.3 | neck, head | Neck folds back down to the next dip at 1.3 s (same record 1.75 to 2.4 s). | Loop closes on the dip pose. |
| Feet over the cycle | sound leg | Steps unequal: one long reach well ahead of the breast, then a short step; the feet draw close under the body between them (`science-knowles-broiler-limp-01` 0.5 s and 0.75 s, long reach about once per second; first-pass times). | Back sways sideways more than in the walk (`science-caplen-broiler-limp-01`). |

Support order: long stance on the sound leg, short stance on the hurt leg, the hurt foot held clear for much of the stride (`gapfill-alanjeffrey-elephant-limp-01` shows it on a hind leg; inference for a biped). Double support stays short (inference).

**Big biped (Tyrannosaurus).** Times on a 1.8 s stride (`documentaries-bal-allo-limp-01`, first-pass time); stretch to the 2.25 s house walk if needed.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.4 | head, neck | Head carried low; it drops further as the hurt foot loads (`documentaries-bal-allo-limp-01` head low; the dip on load is inference). | Tail lifts and dips once per stride (same record). |
| 0.4 to 0.9 | hurt leg | Short stance. The weak foot pitches only about 62 % of the sound foot (18.4° against 29.7°, `minecraft-titans-tyrannosaurus-rex-shamble-01`). | Waist roll up to 6.5° (same record). |
| 0.9 to 1.8 | sound leg | Long stance on the sound leg; hurt foot held low and clear; head swings low and wide (`parksims-pk-rex-sedated-01`). | Head roll up to 13°, returning over two strides (`minecraft-titans-tyrannosaurus-rex-shamble-01`). |

**Heavy quadruped and sauropod (Triceratops, Brachiosaurus).** Same patterns in horse and elephant, so one table. Times on the 3 s Triceratops walk, lateral sequence LH 0, LF p, RH 0.5, RF 0.5 + p, with p taken as 0.25 of the cycle (`research_notes/Animation resources and tools for Beta/06_movement_science.md`, footfall templates; the p value is inference). Brachiosaurus: scale to its 4.04 s walk, p 0.31 to 0.44 (same templates).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| Forefoot hurt, 0.75 | head | Hurt left forefoot lands: head and neck rise to take weight off it (`science-bolt-horse-nod-01`). | Shoulders stay high (inference). |
| Forefoot hurt, 1.5 | hind | Right hind lands. The hurt forelimb swings only about 62 % as far as the sound one (`minecraft-titans-triceratops-shamble-01`). | Waist roll up to 6.3° (same record). |
| Forefoot hurt, 2.25 | head | Sound forefoot lands: head drops (`science-bolt-horse-nod-01`). | Neck nod up to 12° (`minecraft-titans-triceratops-shamble-01`). |
| Hind foot hurt, whole cycle | hurt hind | Hurt hind foot carried flexed, sole turned up, clear of the ground for much of each stride while the other hind foot takes the weight; it touches down short and scuffs (`gapfill-alanjeffrey-elephant-limp-01`; `research_notes/Animation clip references/09_gapfill.md`). Hip on the hurt side hikes higher just before that foot lands (`science-starke-horse-hip-01`). | Head steady, tail held out (09_gapfill.md). Hurt hind lift 0.31 units against 0.50 on the sound side (`minecraft-titans-triceratops-shamble-01`). |

The elephant's flexed-foot lifts come at 0.65, 2.75, 5.35 and 7.15 s, so 1.8 to 2.6 s apart (`gapfill-alanjeffrey-elephant-limp-01`).

## Open first

Two video records per body class, best first, then the blocky files.

- **Small and mid biped:** 1. `actiongames-isle-galli-limp-01` (B, frames, re-timed): Gallimimus limp in the animator's viewport; read the neck fold, the 0.65 s rise and the 1.3 s dip-to-dip clock. Overlays hide the feet: take no foot timing from it. 2. `science-knowles-broiler-limp-01` (A, frames): live biped with unequal steps; read the long reach and the short step. Do not copy the broiler body or speed.
- **Big biped:** 1. `documentaries-bal-allo-limp-01` (B, frames): Big Al, an injured theropod, head low, tail lifting and dipping each stride. Far and mild; first-pass times. 2. `parksims-pk-rex-sedated-01` (B, frames): T. rex staggering with the head low and wide, from t = 12 s. Tranquilised, not hurt.
- **Heavy quadruped and sauropod:** 1. `gapfill-alanjeffrey-elephant-limp-01` (B, frames, re-timed): elephant with a hind foot carried flexed; read how long it stays clear. Rear view: no toe contacts. 2. `science-bolt-horse-nod-01` (B, frames): head up as the painful forefoot loads. Slow replay: take the contact order, not its seconds.
- **Blocky files:** `minecraft-titans-triceratops-shamble-01` and `minecraft-titans-tyrannosaurus-rex-shamble-01` (B, file): left and right sides with different lift and swing. Undead gaits; procedural, no keys.

## Numbers from blocky rigs

- Lengths: 0.47 s (`minecraft-cem-zombie-shamble-01`), 1.2 s oscillator in a 1 s clip (`minecraft-lifespan-player-limp-01`), 2.18 s (`minecraft-titans-triceratops-shamble-01`), legs 4 s in an 8 s loop (`minecraft-titans-tyrannosaurus-rex-shamble-01`). All procedural: zero time keys, 2 to 15 driven bones.
- Side-to-side difference: knee 63.6° against 41.8° (`minecraft-cem-zombie-shamble-01`); foot 29.72° against 18.42°, thigh −21.77° against −14.64° (`minecraft-titans-tyrannosaurus-rex-shamble-01`); thigh −20.20° against −13.67°, lift 0.50 against 0.31 units (`minecraft-titans-triceratops-shamble-01`); one leg held at +18° through both supports (`minecraft-lifespan-player-limp-01`).
- Body: waist or torso roll 5° to 6.5°; head roll 13°; neck nod 12° (same records).
- Weak examples: all are undead shambles or a humanoid. None marks a painful joint or measures load per foot (`research_notes/Animation clip references/06_minecraft.md`, Gaps).
- House stand-in, numbers only: Triceratops `injured` 3.17 s, 20 bones, neck 27.5°, head 25.9°, jaw 20°, body 2.5° (01_house_numbers.md).

## Species notes

- **Velociraptor:** two clips, one per model. Nublar legs: `thighLeft` and `legUpperRight` with calf, ankle, foot, toe (01_house_numbers.md). Sorna rows use the JP3 model in REPO; read its bones there. The sickle toe stays up as in the walk.
- **Dilophosaurus:** neck1 to neck5 carry the dip; legs `thighLeft`, `thighRight`, calf, ankle, foot.
- **Gallimimus:** the reference species. neck1 to neck8 carry the S-fold; legs `legUpperLeft`, `legMiddleLeft`, `legLowerLeft`, `footLeft` hang from `root`.
- **Tyrannosaurus:** a short neck (neck1 to neck4): the dip comes more from hips and chest pitch than from a neck fold (inference). Do not copy a small-bird crouch to the T. rex (`research_notes/Animation resources and tools for Beta/08_live_animal_reference.md` C3).
- **Triceratops:** legs hang from `Root`, not from `hips`; the head nod runs through `neck1` and `head`.
- **Brachiosaurus:** front legs hang from `hips` (D342); neck1 to neck7. In a forelimb limp the neck base leads the nod and the head arrives last (rule 1).

## Code layers

Breathing and its pant stay in code: the pant follows stamina, not health (D338). Footfall bounce stays in code (D347); the biped head dip is the clip's own key. Head look can stay on for yaw while the clip keys neck pitch (inference). Tail lag stays on (D403). Foot placement on slopes stays in code ("Species core").

## Faults to avoid

- A biped with a steady head: the clip reads as a slow walk (`actiongames-isle-galli-limp-01`; rule 19).
- Both legs with the same swing and stance: the asymmetry is what makes the state read (rule 19); the blocky references differ side to side by about 40 %.
- A planted foot that slides because the shorter stride keeps the walk speed (guide section 6: no foot slide; the foot-slide rule in `06_movement_science.md`).
- Keying the per-step body dip that the footfall bounce adds (rule 13).
- Fast body moves or look snaps; only the head bob is fast (rule 14).
- A flexed hurt foot that pokes through the belly or the other shin (guide section 6: no part through the body).

## Gaps

- No record shows which biped foot carries the weight at the head dip; the Isle record hides the feet. The horse rule for a forelimb (head up on the painful foot, `science-bolt-horse-nod-01`) is not proven for a biped.
- No re-timed limp clock for a big theropod or a sauropod. The T. rex stride is first-pass; the quadruped times are the horse and elephant patterns placed on the house walk (inference).
