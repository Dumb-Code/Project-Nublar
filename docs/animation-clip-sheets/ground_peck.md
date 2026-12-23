# ground_peck: Gallimimus grazes low

**Open rows:** Gallimimus: ground peck (graze low) Missing; nothing plays for it today (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** omnivore feeding (00_inventory.md: GroundPeck), and idle grazing: a content Gallimimus pecks a grass or plant block in reach, gains a little hunger, and the block stays (`docs/plan/feature-specs.md` "Dinosaur behaviour", Gallimimus routine and Idle grazing). It is also on the Gallimimus idle list ("Dinosaur behaviour"). A fed herd grazes through the afternoon, each animal on its own block ("Dinosaur behaviour", What the player sees).
**Length and loop:** one-shot of 2 to 4 s holding 2 or 3 pecks, played again for a longer graze (inference from pecks about 1 to 1.3 s apart in `parksims-pz2-ostrich-peck-01`, first-pass time, and `science-degen-ostrich-peck-01`). Cuboid ratite pecks are one-shots of 1.25 to 1.5 s in three variants (`craft-cobblemon-dodrio-groundpeck-01`). The mod has no Gallimimus feeding clip yet; its agent-made `drink` is a 5 s loop (`research_notes/Animation clip references/01_house_numbers.md`).

## Beats

Mid biped (Gallimimus). Both feet planted, legs straight; the weight stays over both feet while the body tips a little forward (`actiongames-isle-galli-graze-01`; `parksims-pz2-ostrich-peck-01`).

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.6 | neck base | Head drops to the ground; the neck bends from its base; the body tips only a little forward (`parksims-pz2-ostrich-peck-01` 0.6 s, first-pass time). | Back near level, tail raised as counterweight (`actiongames-isle-galli-graze-01`; rule 12). |
| 0.6 to 1.1 | head | First peck: the beak goes down to the ground in about 0.45 s, then holds there (`documentaries-pp-mononykus-sentry-01` 0 to 0.45 s; rule 8). In that record the low head then sweeps sideways for about 1 s, holds 0.35 s at the far point and lifts (same record, 0.45 to 1.85 s). | Arms open a little for balance on the jab (`documentaries-pp-mononykus-sentry-01` 0 s; inference for the Gallimimus arm size). |
| 1.1 to 2.4 | head | Short lift and dip without unfolding the neck; in the record a lift takes about 0.25 s and the next dip follows 0.25 s later (`science-abc-emu-peck-01`, first-pass times in screen time, 0.75 to 1 s and 1.38 to 1.63 s). Second peck about 1 to 1.3 s after the first (`parksims-pz2-ostrich-peck-01`, first-pass time; `science-degen-ostrich-peck-01` 1.08 s per ground peck). | The body stays tipped over the same patch (`science-abc-emu-peck-01`). |
| 2.4 to 3.4 | head | Third, shallower peck farther forward of the feet (`science-abc-emu-peck-01` 2.38 to 3.38 s, first-pass time in screen time). Vary the depth and spacing of each peck (`research_notes/Animation clip references/06_minecraft.md`, inference there). | |
| 3.4 to 4 | neck base | Head comes up to rest only at the end of the bout (`parksims-pz2-ostrich-peck-01` 6.0 s, first-pass time); a small theropod is upright 0.7 s after the beak lifts (`documentaries-pp-mononykus-sentry-01` 1.85 to 2.2 s). | Tail lowers last. |

Sound (eat and peck, "Animations, sounds and visual effects per species" Gallimimus) starts on each beak contact.

## Open first

- **Mid biped (Gallimimus), video:** `documentaries-pp-mononykus-sentry-01` (A, frames, timing checked): a 0.45 s beak descent, a low sideways sweep, a 0.35 s hold and the lift, with a balance spread of the arms; a small theropod, so take the speed, not the size; the rock hides single impacts. Then `science-abc-emu-peck-01` (A, frames, first-pass; screen time read at 0.125 s steps): an adult emu keeps feeding height through small lifts.
- **More video:** `parksims-pz2-ostrich-peck-01` (B, frames, first-pass): the neck bends from the base, pecks about 1.3 s apart, head-up between bouts; game timing, steady camera. `actiongames-isle-galli-graze-01` (B, frames): the Gallimimus graze pose (level back, neck arc, beak ahead of the toes, raised tail), no timing; the record is 140 s long, so `grab.py --ref` takes it at a lower frame rate.
- **Blocky file:** `minecraft-nat-bird-peck-01` (A, file): pecks as a change of neck depth over a fixed body pitch.

## Numbers from blocky rigs

- `minecraft-nat-bird-peck-01`: 1 s loop; body held at 22.5°; neck cycles 59.5° to 75.5° (deepest at 0.21 s); tail 62.5° to 72.5°.
- `minecraft-up-talpanas-peck-blend-01`: 2 s, 3 bones; head 80° at 0.333 s, overshoot to 90° at 0.396 s; body 10° at 0.5 s (19.2° between keys); tail −18.7°; second head key at 1.333 s.
- `minecraft-up-telecrex-peck-01`: 2 s, 7 bones; head 90° by 0.125 s, held to 1.5 s, up by 1.667 s; body 20°, wings ±30°.
- Weak: the telecrex holds one pose for 1.4 s (one peck per clip); the talpanas body pitch of 19° is more than the "tips only a little" of the ratite records.

## Species notes

- **Gallimimus:** neck1 to neck8 make the arc; the head and HeadLower take the jab; tail1 to tail4 counter (01_house_numbers.md). Its normal neck is tall and near vertical in a tight S (`research_notes/Animation clip references/02_films.md`), so the drop to the ground is a large neck change; spread it over the lower neck bones first (inference). Arms are short (armLeft1, armRight1 on chest); keep their spread small. Plant bits come from the mouth ("Animations, sounds and visual effects per species" effects).

## Code layers

Neck reach (D333) puts the beak on the block surface: key a nominal ground height. Turn head look down with the control bone during the pecks; let it ease back in when the head comes up. Breathing, tail lag and footfall bounce stay in code.

## Faults to avoid

- The neck unfolds to full height after every peck; the body bobs with each peck (rule 20; `science-gussekloo-rhea-drink-01` warns against full extension).
- A smooth sine bob with no hold at the ground (rule 8).
- Every peck at the same depth and the same spacing (rule 15).
- Head down with no tail lift (rule 12).
- Arms mirrored on every key (rule 16).
- A lift-and-toss swallow: that is the `eat` clip (rule 19).

## Gaps

- No adult ornithomimid grazing in a timed, clear shot: the timing comes from an emu, a game ostrich and pen averages that include pauses (`science-degen-ostrich-peck-01`).
- The arm balance spread is seen on a Mononykus only.
