# eat: feeding at food

**Open rows:** Gallimimus: eat Missing, first in the art queue ("Animations, sounds and visual effects per species"). Velociraptor: eat Needs export (JP3 file `eat`, bones match). Triceratops: eat 2 Needs export (REPO `eat2`). Tyrannosaurus: `eat2` To check in game (13 bones; check that the body moves). Brachiosaurus: `eat1` To check in game (REPO `eatingtall`, 12 bones) (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** hunger below 75 %, at a feeder, an item, a block or a carcass (`docs/plan/feature-specs.md` "Dinosaur behaviour", Feeding); the head is at the food ("Animations, sounds and visual effects per species"). The food type sets the motion (rule 20): carcass for T. rex and Velociraptor; low plants for Triceratops; high leaves for Brachiosaurus; the omnivore Gallimimus takes plants, dropped meat and eggs from the Low Herbivore Feeder and the carnivore feeders ("Dinosaur behaviour"). Gallimimus idle grazing uses `ground_peck`, not this clip ("Dinosaur behaviour", Idle grazing).
**Length and loop:** one bite per play, played again while the animal eats; it starts and ends in the standing pose at the stand point, facing the food (inference: "Dinosaur behaviour" sets a bite time per species, "Eat rate: how long a bite takes", and names no start pose). The mod's eat clips are one-shots except the Brachiosaurus `eat1` (loop) and the Dilophosaurus `eat1` (holds its last frame); they run 3.58 s to 6.82 s; T. rex `eat2` 3.875 s (`research_notes/Animation clip references/01_house_numbers.md`). Gallimimus: 2.5 to 4.2 s for one bite with a swallow and a second reach (inference from the table below).

## Beats

Feet stay planted for the Gallimimus, Triceratops and Brachiosaurus. Carcass feeders may move them: the rex hips turn and the hind feet adjust (`films-jp1-rex-eat-01`), and a loaded pull may take a step back (`science-damore-komodo-pull-01`). Food sounds start on the grip or the first chew.

**Mid biped (Gallimimus: a loose piece from a feeder, an item or a block)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1 | neck base | The neck bends down from its base until the head is level just above the food (inference: no record times a planted ornithomimid or ratite lowering; in `films-ct-galli-eat-01` the animal walks in with the head at one height, 0.9 to 2.4 s). The body tips only a little (`parksims-pz2-ostrich-peck-01`, first-pass time). | Tail rises as counterweight, legs straight, back level (`actiongames-isle-galli-graze-01`; rule 12). |
| 1 to 1.2 | head | Plunge: from the level head the snout drops into the food in 0.1 to 0.2 s (`films-ct-galli-eat-01` 2.4 s). Aim, drive down, grip (`science-beaver-rhea-peck-01`, order only). Sound on contact. | The neck peaks 2 ticks after the head (rule 2). |
| 1.2 to 1.5 | head | The muzzle lifts with the food 0.3 s after the plunge (`films-ct-galli-eat-01` 2.4 to 2.7 s). | Body stays at feeding height (`science-abc-emu-peck-01`). |
| 1.5 to 2.1 | head | Swallow: the head jerks forward, then tips up and back to throw the piece down (rule 20; order from `science-beaver-rhea-peck-01`; catch-and-throw in `science-gussekloo-rhea-drink-01`). Times and size are inference: no video record shows a ratite or ornithomimid swallow. | Jaw shut before the head lands (rule 3). |
| 2.1 to 2.9 | neck | Draw-back to an S-curve: the snout reaches its rearward point, tipped up, 0.55 s after the neck starts back, and dips forward 0.25 s later (`films-ct-galli-eat-01` 8.7 to 9.5 s, a draw-back from a hand, not a swallow). | The S-curve can hold about 0.75 s (same record, 5.4 s). |
| 2.9 to 4.15 | neck | A second reach: the neck starts down and the snout meets the food 1.25 s later (`films-ct-galli-eat-01` 6.95 to 8.2 s). In a bout, pecks come about 1 s apart (`science-degen-ostrich-peck-01` 0.98 s per feed peck). | Full head-up only between bouts (`parksims-pz2-ostrich-peck-01`, first-pass time). |

**Small biped (Velociraptor: carcass, export check)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 2 | head | Dip and rise: a head rises and is back at the meat 0.5 s later; its rises come about 1.95 s apart (`documentaries-dn-rexchicks-eat-01` 0.95, 1.45 and 2.9 s). A strip pull: the loaded head drops and rises again in 0.5 s, then pulls sideways out of the group (same record, 3.65 to 4.5 s). | Feet hold the prey; the body balances over it (`science-fowler-deinonychus-pin-01`). Neighbours dip and rise out of phase (`documentaries-dn-rexchicks-eat-01`). |
| 2 to 3.5 | head | Forward and back tearing, broken by short plucks (`science-yamashina-hawkeagle-tear-01`); a swallow with a head flick up (`films-jw-raptor-eat-01`, first-pass; rule 20). | Tail counters the head (rule 12). |

**Big biped (Tyrannosaurus `eat2`: carcass).** Rows 2 and 3 use the JP1 clock moved to the contact at 1.3 s (inference: two records joined).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1.3 | neck | The neck pitches down, the legs flex and the tail lifts; the nose meets the carcass 1.3 s later (`documentaries-pp-rex-eat-01` 4.35 to 5.65 s). | Tail tip drops toward horizontal 2.5 s after contact and settles near hip height (same record, 8.15 and 9.5 s). |
| 1.3 to 3.15 | head | Work low; the body pivots over the low head; the muzzle draws back with the prey still low (`films-jp1-rex-eat-01` 0.5 to 2.35 s). Bite-tear cycle about 2.5 s (`parksims-pk-feed-rex-01`, first-pass time). | Tail tip curls up, then swings back with the pivot (`films-jp1-rex-eat-01` 1.1 s). |
| 3.15 to 7.8 | head | Lift the prey to knee height, dip back, pull up into a sideways toss, roll back to the ground, stay low about 1 s, lift outward again (`films-jp1-rex-eat-01` 2.35 to 7.0 s). | Hips turn and the hind feet adjust (same record). |
| Swallow variant | head | Steep upward toss in about 0.7 s, held about 3.45 s while the food goes down; the snout comes back to level over about 1.15 s and the neck eases lower over 1.8 s more (`documentaries-dn-spino-swallow-01` 9.9 to 17 s; rule 20). | The return takes about four times as long as the toss (same record). |

**Heavy quadruped (Triceratops `eat2`: low plants)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 1 | head | Head dips about 30° to the plants (`craft-tippett-centrosaurus-look-01` 3.7 s, first-pass time); jaw opens 20° at 0.875 s (`minecraft-up-triceratops-graze-blend-01`). | Neck peaks 17.5° at 1.06 s, after the jaw (same record). |
| 1 to 2 | jaw | Crop with the beak tip, the beak opened only a little (`films-ct-pachy-eat-01`); then a slicing close (`science-erickson-triceratops-eat-01`, inference for the stroke). Head yaw ±8.7° between bites (`minecraft-up-triceratops-graze-blend-01`). | Body still (rule 20). |
| 2 to 4 | head | Head comes up to level over about 2 s, still chewing (`documentaries-pp-trike-lookup-01`, first-pass time). | |

**Sauropod (Brachiosaurus `eat1`: high leaves)**

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 2.6 | head, then neck | Snout reaches down into the leaves, low point at 0.95 s, then draws back up with leaves across the lips and the branch taut at 1.6 s; the leaves clear and the neck keeps drawing back (`films-jp1-brachio-eat-02` 3.1 to 5.7 s). | Neck wave runs up the chain: neck1 at 1.71 s to neck4 at 3.46 s (`minecraft-fa-brachiosaurus-eat-01`). Shoulders stay put (`science-etosha-giraffe-browse-01`). |
| 2.6 to 8.6 | jaw | Chew cycles of about 2 s: jaw drops for 0.75 s to 10 to 15°, closes over 0.8 s, keeps a narrow gap for 0.15 to 0.7 s (`films-sws-brachio-eat-01` 2.05 to 4.05 s); 1.9 s per cycle from below (`films-jp1-brachio-eat-02` 30.35 to 32.25 s). | The jaw slides a little sideways on the return; cycle lengths vary (`films-sws-brachio-eat-01`). |
| 8.6 to 11 | head | Head draws up and away over about 2.4 s (`films-jp1-brachio-eat-02` 35.3 to 37.7 s). | |

## Open first

- **Mid biped:** `films-ct-galli-eat-01` (A, frames, timing checked, checked_by fable): the 0.1 to 0.2 s plunge from a level head and the draw-back to an S-curve; hand-feeding from a basket, so no swallow and no ground feeding. Then `science-abc-emu-peck-01` (A, frames; screen time, not re-checked): the body stays at feeding height through small head lifts.
- **Small biped:** `documentaries-dn-rexchicks-eat-01` (A, frames, timing checked): 0.5 s dips, out of phase; a lift alone is not a swallow. Then `films-jw-raptor-eat-01` (B, frames, first-pass): a catch, a landing and a swallow with a head flick; high angle, small.
- **Big biped:** `documentaries-pp-rex-eat-01` (A, frames, timing checked): the 1.3 s drop through the legs and the slow tail fall; small in frame. Then `films-jp1-rex-eat-01` (A, frames, timing checked): work low, lift, toss; the hips turn and the feet adjust. For the swallow: `documentaries-dn-spino-swallow-01` (A, timing checked).
- **Heavy quadruped:** `documentaries-pp-trike-lookup-01` (B, frames, first-pass): the head comes up from a low bite while chewing. Then `films-ct-pachy-eat-01` (B, frames, first-pass): a ceratopsian takes food with the beak tip.
- **Sauropod:** `films-sws-brachio-eat-01` (A, frames, timing checked): real-time chewing on a locked-off puppet. Then `films-jp1-brachio-eat-02` (B, frames, timing checked): reach, strip, chew, withdraw, across cuts. Blocky neck wave: `minecraft-fa-brachiosaurus-eat-01` (A, file).

## Numbers from blocky rigs

- `minecraft-fa-brachiosaurus-eat-01`: 6.83 s, 6 bones; jaw 26° at 1.29 s; neck1 9° at 1.71 s, neck2 5.36° at 2.0 s, neck3 3.29° at 2.42 s; head −18° at 2.25 s. `minecraft-up-triceratops-graze-blend-01`: 3 s, 5 bones; jaw 20°, neck 17.5°, head 17.5°, body 7.5°, tail −10°.
- `minecraft-up-ulughbegsaurus-eat-blend-01`: 3 s, 7 bones; neck 49.3° at 0.5 s, head 17.2° at 0.70 s, lower jaw 18.4° at 1.46 s. `minecraft-ac-sauropod-eat-leaves-01` (B): jaw 40° at 0.75 s to −10° at 1.25 s, a pluck.
- Mod: T. rex `eat1` jaw 57°, head 29.6°, tail 49.3°; `eat2` keys numeric neck 10° only (76 string values); Triceratops `eat1` 6.67 s, head 20°; Brachiosaurus `eat1` 12 bones, head 18°, jaw 26° (01_house_numbers.md).

## Species notes

- **Gallimimus:** neck1 to neck8, head, HeadLower, jawLower1 to jawLower6. A toothless beak: no tearing; a loose piece goes down with a head-up toss (rule 20). Plant bits, and blood drips after meat ("Animations, sounds and visual effects per species" effects).
- **Tyrannosaurus:** check that `eat2` moves the body (00_inventory.md); legs hang from root. **Velociraptor:** keep the JP3 keys.
- **Triceratops:** short neck1 and neck2; the shoulders carry the reach. **Brachiosaurus:** neck1 to neck7, head1; only the head works (`parksims-pk-feed-brachio-01`). A young sauropod grazes low and lifts the neck to look (`films-cc-babysauropod-graze-01`); the adult clip is the high browse.

## Code layers

Neck reach (D333) adds the height gap between the clip's snout and the food surface, up to the bend budgets (`docs/plan/engineering-backlog.md`, "Scope: procedural layers", Neck reach). No food height for the clip is defined yet: key the snout at the height of the food the clip is made for (ground, item or feeder) and name it in the hand-in. Turn head look down with the control bone while eating. Breathing, tail lag and footfall bounce stay in code.

## Faults to avoid

- Carcass feeding with frozen legs and hips, or a grazer whose body rocks (rule 20).
- A Gallimimus eat with no plunge and no head-up swallow: it then reads as `ground_peck` (rules 19, 20).
- Head down with no tail lift or knee flex (rule 12).
- Jaw, head and neck peaking on one key (rule 2); head landing before the jaw shuts (rule 3); a swallow toss that comes back as fast as it went up (`documentaries-dn-spino-swallow-01`: 0.7 s up, about 3 s back).

## Gaps

- No video record shows a ratite or ornithomimid swallow or a planted lowering to food: those Gallimimus beats are inference. The only Gallimimus record is hand-feeding from a basket.
- No chew rate for Triceratops (`science-erickson-triceratops-eat-01` gives the stroke only); its times are first-pass times.
