# Craft: fan dinosaur animation, blocky creature animation, creature-animation craft

> **Times in this note are first-pass readings.** The video records were re-read from contact sheets afterwards. Where a time here differs from a record with `timing_checked`, or from a sheet in `docs/animation-clip-sheets/`, the record and the sheet are right.

Workstream `craft`, 2026-12-04. Records: `tools/anim-refs/refs/craft.jsonl` (34 records: 3 tier A, 23 tier B, 8 tier C).

This note adds to these files and does not repeat them: `research_notes/Minecraft art animation VFX code practice/animation_clips.md` (vanilla style, the 12 principles on blocky rigs, clip checks), `research_notes/Animation resources and tools for Beta/05_procedural_animation_talks.md` (Rosen, Frey, Bereznyak, Oud, Skovbo Johansen, Frontier), `08_live_animal_reference.md` (elephant breathing 5.8 per minute), and section 3 of `reports/Archies Dinosaurs reference guide for agents and artists.md` (attack timing table, blends, idle variety). The science workstream (`07_science.md`) already holds the lie-down and get-up orders for rhino, elephant, cow, horse and emu, the Milner resting trace, the Dickerson shake data and the Massen yawn data. This note cites those record ids and does not copy them.

Labels: `[seen]` = I read the frames. `[page]` = a page or file listing I opened says it. `[inf]` = my inference.

Access: YouTube blocked downloads with a bot check for about an hour of the session; Vimeo and ArtStation asked for a human check; PMC, Royal Society, TV Tropes and the Animation Mentor blog gave 403. I did not try to get past any check. Frames come from the periods when YouTube worked.

## 1. Best sources

Worth an animator's time:

1. **Bill Nguyen, "Lazy Morning" and "Bone Bed"** (Blender paleo shorts). Steady side camera, whole body in frame, real holds and overlap. The best fan source for theropod rest, yawn and display timing. `[seen]`
2. **Cobblemon** (open source, GitLab `cable-mc/cobblemon`, folder `common/src/main/resources/assets/cobblemon/bedrock/pokemon/animations/`). Hundreds of Bedrock-format cuboid clips with a shared naming scheme: `ground_idle`, `*_quirk`, `sleep`, `faint`, `cry`, `blink`. Best dinosaur-like files: `0697_tyrantrum`, `0696_tyrunt`, `0699_aurorus`, `0111_rhyhorn`, `0411_bastiodon`, `0409_rampardos`, `0450_hippowdon`, `0357_tropius`, `0085_dodrio`, `0084_doduo`, `0389_torterra`, `0232_donphan`, `0881_arctozolt`. Posers in `.../bedrock/pokemon/posers/` say when quirks play. I listed clip names and lengths only; another agent should read the keys. `[page]`
3. **Naturalist** (open source, GitHub `crispytwig/Naturalist`, `src/main/resources/assets/naturalist/animations/`). GeckoLib cuboid savanna animals: `elephant`, `rhino`, `giraffe`, `hippo`, `alligator`, `bear`, `lion`, `deer`. The closest blocky stand-ins for Triceratops and Brachiosaurus. `[page]`
4. **Jonathan Cooper, Game Anim excerpt** (Game Developer, 2019). Short, concrete rules on anticipation against response, overlap and holds. `[page]`
5. **Eva Seyeux on Total War: Warhammer II beasts** (80.lv, 2018). Weight rules for big creatures seen from far away, which is the Minecraft camera case. `[page]`
6. **Minecraft Wiki pages for camel, armadillo, sniffer.** The vanilla behaviour structure for idle quirks, startle states and the sniff, lie, dig, rise chain. `[page]`
7. **Hytale dev blog "An Introduction to Making Models for Hytale"** (Dec 2025). The one first-party number for cube stretch limits. `[page]`
8. **Dead Sound, "The Last Tyrant"** (Dinosauria series). Graphic 2D cut-out style: rigid parts, few poses, long holds. Its staging and hold lengths transfer to cuboid rigs better than smooth CG does. `[seen]`

Overrated as timing reference:

- **Phil Tippett, "Prehistoric Beast" (1984)**: the famous fight (6:00 to 7:45) is dark, motion-blurred and cut every 1 to 2 s. Only the Centrosaurus browse (2:17 to 2:35) reads. `[seen]`
- **Tippett, Deinonychus and Struthiomimus sequence (1985)**: fast cuts, small and dark subjects. Ideas only. `[seen]`
- **Dinosauria "Old Buck"**: graphic close-ups and short cuts. Ideas only. `[seen]`
- **Sketchfab dinosaur clip sets**: many models list rich clip menus, but I could not step frames in the viewer. Records are pointers (tier C).

## 2. Per clip type

Times are seconds from the start of the action.

**`yawn`** (T. rex: `craft-billnguyen-rex-yawn-01`, tier A).
- Pattern: head lifts slightly off the ground (1 s), quiet hold (about 2 s), jaw and head pitch start together (0), jaw 30 deg and head 20 deg up at +0.5 s, peak jaw 45 deg and head 30 deg at +1.0 s, peak held about 1 s, jaw closes from +2.2 s while the head is still high, jaw shut at +3.5 s, head lands about 0.5 s after the jaw, then small settles. `[seen]`
- Length: 3.5 s from jaw-open to jaw-shut fits the mammal average of 3.40 s in Massen et al. (record `science-massen-emu-yawn-01`; the bird average is 1.46 s). Big theropods: 3 to 4 s. Velociraptor and Gallimimus: 1.5 to 2 s with the bird value `[inf]`. The ostrich and buzzard sequences are in `07_science.md`.

**`threat_display`, `call`, `roar`** (T. rex display: `craft-billnguyen-rex-display-01`, tier A; nest hiss: `craft-deadsound-rex-guardnest-01`).
- Display call: jaw pulses of 0.7 to 1 s, each with a 10 to 15 deg head toss, body nearly still, three pulses, then a slow step with the head low and level. `[seen]`
- Held threat: open jaw about 50 deg, head level and forward, held about 3 s with small drift, then the head draws back as the jaw closes. `[seen]`
- Horned quadruped warning: Naturalist rhino has a 2 s `foot` clip (paw the ground) before `charge` (0.75 s), then `stunned` after the hit. `[page]`
- Cuboid roar lengths: Cobblemon Tyrantrum `cry` 4 s and `battle_cry` 3 s; Aurorus `cry` 3.5 s; Rhyhorn `cry` 2.1 s; Dodrio `cry` 1.2 s. Bigger body, longer call. `[page]`

**`guard_nest`** (`craft-deadsound-rex-guardnest-01`).
- Stand astride the nest with the feet either side of the eggs, turn the head to the threat in about 1 s, then hold the open-mouth threat about 3 s. After the threat: a pair head-rub of about 4 s. `[seen]`

**`look`, `curious`** (Centrosaurus: `craft-tippett-centrosaurus-look-01`; Tropius `look_quirk` 5 s).
- Heavy quadruped: the head moves in small separate turns of 10 to 15 deg with holds of 0.5 to 1 s between them; the body stays planted. A dip of the head (about 30 deg) toward the ground comes first and takes about 2 s down and 1 s up. `[seen]`

**`sniff_ground`** (`craft-billnguyen-rex-display-01` second shot).
- Big theropod: the head and neck bow together to the ground in about 1.5 s, stay low about 4 s with small nods, then lift. `[seen]`
- Sniffer chain (vanilla): snout to the ground while walking, then lie down and dig, stand up, a happy beat; every step has its own sound. `[page]`

**`ground_peck`** (`craft-tippett-struthiomimus-eggs-01`, `craft-cobblemon-dodrio-groundpeck-01`).
- Short neck bobs with the body held still. Cobblemon makes each peck a one-shot of 1.25 to 1.5 s and keeps two or three variants, so repeats differ. `[seen]` `[page]`

**`rest_idle`, `sleep`, `rest_down`** (`craft-billnguyen-rex-yawn-01`, `craft-pucora2019-herbivores-restdown-01`, Cobblemon `hippowdon`, `bastiodon`).
- Large mammals lie on their side more often than small ones; elephants lie on their side most; ruminants nearly always lie on the chest; old elephants avoid lying down. `[page]`
- Use the chest (sternal) pose for `rest_idle` and allow a side pose only for deep `sleep` on Triceratops and Brachiosaurus `[inf]`.
- Cuboid sleep sets keep a rare variant: Hippowdon `quirk_sleep` 6 s, Bastiodon `sleep_snore_quirk` 4 s over the `sleep` loop. `[page]`
- Lie-down and get-up orders per body type: see `07_science.md` and records `science-milner-theropod-shuffle-01`, `science-lin-emu-rise-01`, `science-sanctuary-elephant-rise-01`, `science-wageningen-cow-rise-01`.

**`sit`, `get_up`** (Naturalist bear: `sit` 0.8 s, `sit_idle` loop, `unsit` 0.9 s; camel sits 2 to 7 s at random).
- Make a sit three clips: down, loop, up. The up clip is its own clip, not the down clip reversed (Naturalist keeps them apart; 0.9 s against 0.8 s). `[page]`

**`death`** (`craft-deadsound-rex-death-01`; Cobblemon `faint` 3 s on Bastiodon, Torterra, Tropius, Rampardos).
- The end pose reads from stillness: chest down, chin on the ground, eye open, nothing moves for 5 s or more. `[seen]`
- Cuboid fall clips run about 3 s. `[page]`

**`startled`** (`craft-minecraft-armadillo-startled-01`).
- Three states: react, hold with occasional peeks, recover after 3 s with no threat. Each state has its own sound. `[page]`

**`idle`** (Cobblemon `ground_idle` 4 to 8 s plus `*_quirk` 4 to 6 s; Naturalist elephant `idle` 17.6 s; camel idle beat).
- Two ways to hide the loop: one long idle (17.6 s on the elephant) or a short base idle plus rare quirk clips. `[page]`
- Vanilla camel idle beat: every few seconds the head rises a little, the ears wiggle twice, the head lowers, and the tail wags slightly. `[page]`

**`shake_body`**: data in `science-dickerson-mammals-shake-01`. The craft rule is in the taste notes (rule 14).

**`attack`, `injured_flinch`, `limp`**: rules only (Cooper, Seyeux); see rules 3 to 6 and 17.

## 3. Taste notes

Each rule has a check that an agent can run on a finished clip (keys or a contact sheet) and a source. At 20 game ticks per second, 1 tick = 0.05 s; "frame" below means 1/24 s unless a tick is named.

1. **No two linked parts peak on the same key.** Head, neck, body and tail reach each extreme at different times; a chain that starts or arrives together reads as "junior work". Check: for each extreme of a clip, the peak times of linked bones differ by at least 0.1 s (2 ticks), leader first. Source: Cooper (`craft-gameanim-cooper-principles-01`); the 6 and 12 frame lag of HZD is already in `05_procedural_animation_talks.md` H1.
2. **The return reverses the lead.** On the way out the head and jaw (or neck) start together; on the way back the smaller part (jaw) finishes first and the bigger part (head) lands 0.3 to 0.5 s later. Check: in yawn, roar, call and eat clips, the jaw-closed key comes before the head-rest key. Source: `craft-billnguyen-rex-yawn-01` `[seen]`.
3. **Anticipation grows with the effect.** A bigger hit or louder call gets a longer wind-up in the opposite direction. Check: the move before the main action goes the other way, and its length ranks with the action's force (bite < roar < charge). Source: Cooper; Archie's attack table gives before-shares of 19 to 72 %.
4. **Heavy is slow-in, fast middle, long settle, not slow everywhere.** Big creatures use a large anticipation and a hold, then a fast snap to the next pose; weight comes from the slow-out and the follow-through, because fast motion alone reads light. Check: in big-animal actions the main arc takes fewer frames than either the wind-up or the settle. Source: Seyeux (`craft-80lv-seyeux-beasts-01`), Cooper.
5. **Hold the extreme, but never freeze it.** Display and threat extremes are held 0.7 to 3 s, yawn peaks about 1 s; during the hold the head still drifts 1 to 3 deg. Check: the peak segment has at least two keys that differ by 1 to 3 deg, not one held key. Source: `craft-deadsound-rex-guardnest-01` (3 s hiss), `craft-billnguyen-rex-display-01` (0.7 to 1 s pulses), `craft-billnguyen-rex-yawn-01` (1 s) `[seen]`; the drift size is `[inf]`.
6. **A heavy footfall shakes the body.** When a big animal plants a foot, a small shake runs up through the body. Check: walk and limp clips of T. rex, Triceratops and Brachiosaurus have a 1 to 2 tick body or neck dip after each heavy contact. Source: Seyeux.
7. **Pass the action from limb to limb.** Multi-limb actions (get up, scratch, turn in place) move one limb at a time, not all together. Check: no two legs leave or touch the ground on the same tick in `get_up`, `turn` or `scratch`. Source: Seyeux; the cow rise order (`science-wageningen-cow-rise-01`) is one example.
8. **No twinning.** Left and right limbs, and two animals in a group, do not mirror each other on the same frame. Check: paired bones (left and right arm, leg, eye) differ by at least 2 ticks in timing or by at least 20 % in angle at every extreme of idle, sit and rest clips. Keep exact symmetry only for one deliberate forceful beat. Source: Animator Island (`craft-animatorisland-poses-idle-01`); the 2-tick and 20 % thresholds are `[inf]`.
9. **Vocal display is pulses, not one long open mouth.** A call or display is two to four jaw pulses of 0.7 to 1 s, each with a small head toss (10 to 15 deg), while the body stays nearly still. Check: a `call` or `threat_display` clip has at least two separate jaw-open peaks; the body bone moves less than the head. Source: `craft-billnguyen-rex-display-01` `[seen]`.
10. **The breath drives the voice.** A call starts with an in-breath (chest rises, a scale-up within the limit of rule 13) before the jaw opens, and ends with the out-breath. Check: in `call`, `roar` and `speak`, the chest or body key rises at least 0.2 s before the first jaw-open key. Source: Robyn Luckham (DNEG) on building creature speech as breathe in, speak, breathe out (VFX Voice, Apr 2026, page read, no record); the 0.2 s is `[inf]`.
11. **Breath period follows body mass.** Use the mammal line f = 0.891 M^-0.26 breaths per second (M in kg; Birchard's "Size and Animal Biology" table labels the unit "/min", but only per second matches the measured elephant). It gives 9.7 s for a 4 t elephant; the measured value is 10.3 s (`08_live_animal_reference.md` I1). Periods: Velociraptor (15 to 20 kg) 2.3 to 2.4 s; Dilophosaurus (about 400 kg) 5.3 s; Gallimimus (400 to 490 kg) 5.5 s; T. rex (about 7.2 t) 11.3 s; Triceratops (6 to 12 t assumed) 10.8 to 12.9 s; Brachiosaurus (28.7 t) 16.2 s. Big animals pause after the out-breath (elephant: in 3.1 s, out 1.9 s, pause 5.1 s). Check: the breathing loop length is within 25 % of the value above, and clips of animals over 1 t have a still phase in the breath. Source: Birchard table (page read), masses from `06_movement_science.md`; the computed periods are `[inf]`.
12. **Blink is a separate, short clip.** A blink takes about 0.17 to 0.25 s: it closes faster than it opens (regular blink 2 frames close, 1 hold, 3 open). Play it on its own clock over the idle. Add a blink when the head turns fast. Check: the blink lasts 3 to 5 ticks with the close shorter than the open; `turn` and `look` clips with a head yaw over 45 deg in under 0.5 s include a blink. Source: Bloop (`craft-bloop-eyes-blink-01`), Cobblemon `blink` 0.16667 s on every species (`craft-cobblemon-allspecies-blink-01`).
13. **Cube scale stays between 0.7 and 1.3 per axis.** Beyond that the stretched texture pixels show. Breathing scale is far smaller (Archie's: ±1 % on Therimoss). Check: no scale key outside 0.7 to 1.3 on any axis; breathing keys within 0.97 to 1.03 `[inf]`. Source: Hytale (`craft-hytale-models-scale-01`).
14. **Shake fast on small animals, shudder on giants.** Shake frequency falls with mass (f ~ M^-0.22) and levels off near 4 Hz from about 100 to 260 kg; the paper says elephants need not shake. Give Velociraptor, Dilophosaurus and Gallimimus a 4 to 6 Hz torso roll of a few cycles; give T. rex, Triceratops and Brachiosaurus a slow 1 to 2 Hz shudder that runs head to tail. Check: `shake_body` roll period is 4 to 5 ticks per cycle on the small three, 10 to 20 ticks on the big three. Source: `science-dickerson-mammals-shake-01`; the big-animal shudder is `[inf]`.
15. **Look-arounds are steps, not sweeps.** A heavy animal looks in small separate head turns (10 to 15 deg) with 0.5 to 1 s holds; the body stays planted. Check: in `look` and `curious`, the head-yaw curve has flat hold segments between turns, and the body yaw changes less than 5 deg. Source: `craft-tippett-centrosaurus-look-01` `[seen]`.
16. **Two animals never move in sync.** In a pair or a group, the second head starts its move at least 0.3 s after the first. Check: in group play or paired clips, no two animals share start keys. Source: Tippett Deinonychus pair (`craft-tippett-deinonychus-look-01`); the 0.3 s is `[inf]`.
17. **Injury changes the breath and the head.** An injured body breathes, moves and attacks differently. Check: `limp` and the low-health idle use a shorter, deeper breath than the healthy idle and a lower head carriage. Source: Seyeux; the direction of change is `[inf]`.
18. **Few poses, long holds, on rigid parts.** Cut-out and cuboid animation reads with 5 to 7 key poses for a 3 s action and holds between them; many evenly spaced keys look robotic. Check: count the distinct extremes; flag a clip where more than half of the keys are evenly spaced in time. Source: Dinosauria "The Last Tyrant" (`craft-deadsound-rex-guardnest-01`) `[seen]`; Rosen's 13 keyframes are in `05_procedural_animation_talks.md`.
19. **Idles hide their loop.** Either make one long idle (Naturalist elephant: 17.6 s) or a base idle of 4 to 8 s with rare quirk clips (Cobblemon: `idle_quirk` 5 s, `quirk_idle` 6 s, `look_quirk` 5 s). A quirk is one small, clear act (head raise, ear or crest twitch, look) and then back. Check: a big-animal idle loop under 4 s has at least one quirk clip; no quirk moves more than two body regions. Source: `craft-naturalist-elephant-idle-01`, `craft-cobblemon-rhyhorn-idle-01`, `craft-minecraft-camel-idle-01`.
20. **States have three clips: in, hold, out.** Sit, startle and rest each get an entry clip, a loop and a separate exit clip; the exit is not the entry reversed. Check: for each state clip in the inventory, both a transition-in and a transition-out exist and their keys are not mirror copies. Source: Naturalist bear `sit`/`sit_idle`/`unsit`, armadillo roll up, peek, unroll.
21. **Death ends in stillness.** The last 5 s of a death hold is still apart from at most one last exhale; the chin is on the ground. Check: in the final pose of `death`, no bone moves more than 1 deg after the fall ends. Source: `craft-deadsound-rex-death-01` `[seen]`; Cobblemon `faint` clips run about 3 s.
22. **Yawn length by body plan.** Big theropods and quadrupeds 3 to 4 s; small bird-like theropods 1.5 to 2 s. Check: `yawn` jaw-open to jaw-shut time is in that range. Source: rule 2 record, `science-massen-emu-yawn-01`.
23. **Eyes carry interest.** In curious and look clips the eyes or head point at the target before the body moves. Check: the head-yaw key toward the target comes at least 0.1 s before any body-yaw key. Source: Hytale blog ("eyes express emotion and interest") plus rule 1.

## 4. Proposal candidates

| Name | Species | What it looks like | Seen in | Trigger |
|---|---|---|---|---|
| `proposal:nudge_partner` | T. rex, Triceratops, Brachiosaurus | Walk up slowly, lower the head to a resting partner, hold about 6 s; the partner lifts its head and yawns | `craft-billnguyen-rex-nudge-01` | A herd or pair member rests while the other is awake at dawn |
| `proposal:head_rub` | T. rex (pair), Dilophosaurus | Slow rub of the head along the partner's head and neck, about 4 s, after a threat | `craft-deadsound-rex-guardnest-01` | After a nest threat ends, or a bonded pair meets |
| Display bow | T. rex, Dilophosaurus | Head and neck bow to the ground in 1.5 s, low 4 s with small nods, lift | `craft-billnguyen-rex-display-01` | Courtship or appeasement to a larger animal |
| `proposal:peek` | Velociraptor, Gallimimus | During a startle hold, the head comes up to look, then down again | `craft-minecraft-armadillo-startled-01` | Threat still near after a startle |
| Foot-paw warning | Triceratops | Paw the ground with one forefoot for about 2 s before the charge | `craft-naturalist-rhino-threat-01` | Player within warning range of an adult |
| Snore variant | Triceratops, Brachiosaurus, T. rex | A rare 4 to 6 s variant over the sleep loop: deeper breath, head shift | `craft-cobblemon-bastiodon-sleep-01`, `craft-cobblemon-hippowdon-restidle-01` | Random during long sleep |
| Rest re-settle | Dilophosaurus | Shuffle forward on folded legs and sit again | `07_science.md` (Milner) | Long rest |
| `proposal:blink` | all | 3 to 5 tick blink on its own clock, plus on fast head turns | `craft-cobblemon-allspecies-blink-01`, `craft-bloop-eyes-blink-01` | Always on, if the model has eyelid cubes |

## 5. Gaps

- **No tier A for most clip types.** Tier A only for `yawn`, `rest_idle`, `threat_display`, `call`, `sniff_ground` (video) and the general craft rules (Cooper). No tier A for: `guard_nest`, `hatch`, `sneeze`, `startled`, `limp`, `shake_body`, `sleep`, `turn`, `idle`, `jump`, `sit`, `rest_down`, `get_up`, `scratch`, `death`, `roar`, `frill`, `eat`, `ground_peck`, `rear_feed`, `crouch_leap`, `curious`, `injured_flinch`, `shake_head`, `sniff_air`, `speak`, `swim`, `stalk`, `sentry`, `attack`, `drink`, `look`.
- **Nothing found for** `hatch` (fan or blocky), `rear_feed`, `frill`, `crouch_leap`, `scratch`, `swim` in my families.
- **Not watched (blocked):** Dead Sound making-of videos (chapters "Art and Animation": Old Buck 12:23 to 14:08, The Last Tyrant 10:29 to 14:23), "Great Maia", "Monsters Down Under", "Hunted by Moonlight", "Our Frozen Past"; Mark Masters "Make Creature Roars Feel MASSIVE" (YouTube 47TrCS3RB_c); Stephen "Animal Gaits for Animators" (grGYAnFae7c); GDC "Animation Bootcamp: Establishing an Ecology for NPCs" (-Ytyd_3Jrts); Amy Drobeck, GDC 2013 creature talk (ndOmxVsUvMc); Tobias Karlsson, GDC 2016 animal companions (9Su5es3mL7c); Minecraft Dungeons animation reel (JP96cR6Tb4E, a fan re-upload). These are the next sources to watch for roar weight, quadruped acting and idles.
- **Vimeo** asked for a human check: Elena Heller "Reel Prehistoric Planet 2" (vimeo.com/853180499) and Matt DiBB "Jurassic Animation Test: How Did T-Rex Stand Up?" (vimeo.com/47552080) are the best unwatched leads for `get_up` and creature acting.
- **Mojang**: I found no public Mojang animator talk or post on mob animation. Eric Luhta's Develop 2023 talk "Minecraft Legends: Building A Unique Animation Style True To Minecraft" exists (Game Anim post), but I found no video, slides or write-up. His ArtStation has a Minecraft Legends album that the browser tool could not read.
- **Mowzie's Mobs** (`BobMowzie/MowziesMobs-Public`): GeckoLib files only for humanoid mobs (umvuthana, sculptor); the big creatures use code animation. **Alex's Mobs** animates in Java code. Neither gives clip files for quadrupeds.
- **Sketchfab**: the viewer clip menu could not be driven; three model records hold the clip names from descriptions only. JoseDiaz "Toon Dinosaur" models (T. rex, Velociraptor, Triceratops, Brachiosaurus, Dilophosaurus, 19 to 20 clips each) do not list clip names in the description.
- **Breathing**: bird breathing rates (emu about 7 per minute, from a Condor 1968 search snippet) are slower than the mammal line, but I could not open the paper. Rule 11 uses the mammal line only.
