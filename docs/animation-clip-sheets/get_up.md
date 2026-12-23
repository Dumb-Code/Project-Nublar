# get_up: stand up from rest or sleep

**Open rows:** Velociraptor: "Get up (wake up)", stand after sleep: Needs conversion, REPO `velociraptor_adult_nublar_wakingUp.dca`. Dilophosaurus: Missing, stand after rest. Triceratops: Placeholder, `getup` is an empty clip, so it needs its own. Gallimimus: Missing, stand after rest (`research_notes/Animation clip references/00_inventory.md`).
**Plays when:** the end of rest and sleep: rest ends when stamina recovers or the leader gets up; sleep ends when the window ends ("Dinosaur behaviour", Rest; ladder: rest, sleep, get up, then idling). Damage or a threat wakes a sleeper ("Dinosaur behaviour"). Rest, rest idle and get up serve rest and stamina ("Animations, sounds and visual effects per species" "Why each clip is needed").
**Length and loop:** hold on the last frame, ending in the standing pose. It starts on the last pose of rest or sleep. Mod get-ups: Tyrannosaurus `getup` 3.04 s, Brachiosaurus `getup` 7 s, both hold last frame (`research_notes/Animation clip references/01_house_numbers.md`). Small biped 1.6 to 2 s (`science-lin-emu-rise-01` 1.33 s, first-pass, plus a head-first lead; `parksims-pk-raptor-guardnest-02` takes about 4 s from head clear to standing, a slow rise off a nest). Mid biped 2.5 to 3 s (`parksims-pz2-ostrich-dustbath-01` 2.3 s from the seated upright pose to standing). Heavy quadruped 3.5 to 4.5 s (`science-wageningen-cow-rise-01` 3.75 s; `science-sanctuary-elephant-rise-01` 4 s; both first-pass times). A 1 s push is too fast for a heavy body (rule 11).

## Beats

Small biped (Velociraptor) and mid biped (Dilophosaurus, Gallimimus). The clock is the emu rise (`science-lin-emu-rise-01`, first-pass times): clip t = emu t + 0.3 s, after a 0.3 s head-first lead (inference). Mid-biped times in brackets are the small-biped times × 1.6 (inference). The PK, JWE3 and ostrich times are timing checked. Support: belly and folded legs, then the feet as the hips rise, then the feet only.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.3 (0 to 0.5) | head | Head comes up first while the hips stay seated (`parksims-pk-raptor-guardnest-02` t=15.85 to 16.85; `parksims-jwe3-rex-sleep-getup-01` t=8.95). Velociraptor "wake up": the eye opens first, then a pause, then the head lifts (`films-fk-rex-wake-01`, first-pass; `documentaries-pp-tarbo-wake-01`: the lids open over 0.6 s; transfer is inference). | Chest still on the ground. |
| 0.3 to 0.63 (0.5 to 1.0) | head | Wind-up: the neck reaches forward and down while the trunk is still low (emu t=0 to 0.33; JWE3 rex t=12.5: 0.5 s before the hips rise). | Weight moves forward over the feet (emu). |
| 0.63 to 0.88 (1.0 to 1.4) | hips | Trunk tips forward and the hips rise; the legs push (emu t=0.33 to 0.58; JWE3 rex t=13.0: hips first). The two feet do not take weight on the same tick (rule 4); which foot goes first and by how much is inference (`science-milner-theropod-shuffle-01`: the trace maker left on its left foot). | Arms out for balance, then in (`minecraft-up-velociraptor-sit-end-01` arm roll ±100° at 0.25 s). |
| 0.88 to 1.47 (1.4 to 2.35) | legs | Legs extend under the trunk; the neck sweeps from the forward reach to upright; the trunk is high with the toes under it (emu t=0.58 to 1.17). | Head comes up to carry height as the legs straighten (JWE3 rex t=14.0). |
| 1.47 to 1.63 (2.35 to 2.6) | none | Hold the new height (emu t=1.17 to 1.33). | Tail settles after the hips (`minecraft-up-velociraptor-sit-end-01`); arms fold last (ostrich wing feathers settle 0.55 s after standing, t=10.0 to 10.55). |

Gallimimus variant (ostrich): it sits upright first with the neck already raised (t=7.7), draws the feet in under the body (t=9.05), and the legs extend in about 0.45 s (t=9.55 to 10.0). The neck does not reach forward in this rise.

Heavy quadruped (Triceratops). The rhino rises forelegs first through a short seated stage (`gapfill-jessemoland-rhino-restidle-01` t=16.9 to 17.4: head up, forelegs straight with the hindquarters down for about 0.3 s, then forequarters up; `science-owensmith-rhino-rest-01`), the same lead as the elephant (`research_notes/Animation clip references/07_science.md`: the rhino is a good Triceratops analogue). The cow raises the rump first (`science-wageningen-cow-rise-01`). The table uses the rhino and elephant order (inference). All times in this table are first-pass times. Support: chest and folded legs, then forefeet and haunches, then four feet.

| Time (s) | Leads | What happens | Follows and settles |
| --- | --- | --- | --- |
| 0 to 0.5 | head | Head lifts and the neck stretches forward (rhino t=16.9; `science-wageningen-cow-rise-01` t=0.5; `minecraft-up-triceratops-sit-end-01`: neck 25° at 0.21 s, before the body at 0.29 s). | Body still on the ground. |
| 0.5 to 2.0 | forelegs | One forefoot reaches and braces in front, then the other, not on the same tick (rule 4; cow t=2.25: the first forefoot swings out); the chest rises (`science-sanctuary-elephant-rise-01` t=1 to 2). | Hind legs stay folded (elephant t=2.75; rhino t=17.0). Support: forefeet and haunches. |
| 2.0 to 3.25 | hind legs | The folded hind legs move out one after the other and the pelvis rises (`science-owensmith-rhino-rest-01`; elephant t=4.0). | Head stays forward as counterweight (inference). |
| 3.25 to 4.0 | body | The back levels; the animal is settled over four feet (cow t=3.25 to 3.75). The hind legs overshoot a little and settle (`minecraft-bed-camel-stand-up-01`: +35° at 1.9 s, 0° at 2.6 s). | Head back to the carry pose last. |

## Open first

Small biped (Velociraptor): 1. `parksims-pk-raptor-guardnest-02` (A, frames, timing checked): head unfolds while the hips stay seated, then chest, then hips (t=15.85 to 20.8). 2. `science-lin-emu-rise-01` (A, frames, checked_by opus): the clock of the table; forward weight shift before the lift, late neck recovery. First-pass times; rails hide part of the far foot.
Mid biped (Dilophosaurus, Gallimimus): 3. `parksims-pz2-ostrich-dustbath-01` (A, frames, timing checked): feet drawn in before the legs extend; skip the dust bath before it. Then the emu (2).
All bipeds: 4. `parksims-jwe3-rex-sleep-getup-01` (A, frames, timing checked): head and tail up, one look, neck low and forward, hips first (t=8.95 to 14.0). The 1 s push is game-quick (rule 11).
Heavy quadruped (Triceratops): 5. `gapfill-jessemoland-rhino-restidle-01` (B, frames): wild rhino, forelegs first through a short seated stage; the view is blocked after t=17.5. 6. `science-sanctuary-elephant-rise-01` (A, frames, checked_by opus): chest first, forefeet braced, pelvis last; the trunk belongs to the stand-in. Then `science-wageningen-cow-rise-01` (A, frames) for the other order and `minecraft-up-triceratops-sit-end-01` (A, file, checked_by opus), whose 1 s is far too fast.

## Numbers from blocky rigs

- Lengths 1 s (`minecraft-up-triceratops-sit-end-01`, `minecraft-up-velociraptor-sit-end-01`), 2.6 s (`minecraft-bed-camel-stand-up-01`), 3 s (`minecraft-bed-sniffer-stand-up-01`); all hold last frame. Bones keyed 9 to 22.
- Head before body: head 10° at 0.17 s, neck 25° at 0.21 s, body −27.5° at 0.29 s (triceratops).
- Legs: from −77.5° to −7.5° by 1.0 s (triceratops); lower leg from 85° to 0° by 0.75 s (velociraptor); camel hind legs −90° until 0.6 s, +35° at 1.9 s, 0° at 2.6 s, foreleg −22.5° at 1.8 s.
- Sniffer legs leave the folded pose front to back, 0.08 to 0.125 s apart (0.458, 0.583, 0.667 s).
- Camel head 65° at 2.0 s, body −17.83° at 1.8 s, tail 55° at 0.4 s. Velociraptor jaw 20° at 0.5 s.
- Weak: the 1 s Unusual Prehistory rises are too fast for the Triceratops (rule 11).

## Species notes

- **Velociraptor:** convert the wakingUp file and check it here. legUpperRight and thighLeft chains, pubis, tail1 to tail4 (01_house_numbers.md).
- **Dilophosaurus:** starts from the rest pose of its "Sit (rest)" row (sit.md). pubis under belly2.
- **Gallimimus:** neck1 to neck8. Two live orders: the emu reaches the neck forward through the push and brings it up last; the ostrich keeps it raised and draws the feet in first. The choice is inference. Arms fold at the end.
- **Triceratops:** starts from the last pose of the mod `rest` (2.29 s). The front legs hang from Root: the forefeet can brace while the body is still low. 6 to 12 t (class table).

## Code layers

- Turn head look down during the push (D348; inference); it can lead a look-round while still lying (`parksims-jwe3-rex-sleep-getup-01`: about 4 s from the head lift to the rise, with one head turn at t=11.35).
- Breathing is code (D338). No tail lag; footfall bounce starts with the first walk step, not here.

## Faults to avoid

- A get-up that is the lie-down with its key times reversed: its timing and head path must differ. A reversed support order is allowed (rule 23).
- The body rises before the head moves (rule 1).
- Two feet take weight on the same tick (rule 4).
- The trunk rotates before the loaded feet are set (rule 5).
- A 1 s rise on a heavy body (rule 11).

## Gaps

- No live or film dinosaur rise; the dinosaur rises are game clips (PK, JWE3). The rest are bird, mammal and blocky stand-ins.
- No heavy-quadruped rise has checked times; all Triceratops times are first-pass.
- The rhino and the cow rise in the reverse order of their own lie-downs, which rule 23 allows. Which order the Triceratops uses is a stand-in choice (inference); make its timing and head path differ from the mod `rest`.
- The Dilophosaurus rests only on the emu, the St. George trace and the game bipeds.
