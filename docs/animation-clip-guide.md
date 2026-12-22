# Animation clip guide

> **Retired 2026-12-12 (lead, D331).** Agents make no new clips. The artist makes every new clip. This page stays only for clip fixes that add no new motion (bone renames, static keys, keys past the end, hold clips) and as reference.

For every agent (Claude or Codex) that makes, fixes or reviews a dinosaur clip in F2.15. It tells you where the references are, how to read them, and the taste rules a clip must pass. It does not repeat the tool guides: the clip tools are in `tools/anim-clip/README.md`, and Blockbench, GeckoLib and IK baking in general are in `reports/Animation resources and tools for Beta.md` and the `blockbench-use`, `blockbench-animation` and `geckolib` skills.

- **Per-clip sheets:** [animation-clip-sheets/](animation-clip-sheets/README.md). One file per clip type that has a row (a new idea such as the ground roll has none yet): beats with times per body class, the records to open first, numbers from good blocky-rig clips, species notes and faults to avoid.
- **Reference catalogue:** `tools/anim-refs/refs/*.jsonl`, about 580 records. Browse it at `research_notes/Animation clip references/library/index.html`.
- **Reference tools:** `tools/anim-refs/README.md`.
- **Clip tools** (the route, the helpers, the checks, the Codex briefs): `tools/anim-clip/README.md`.
- **Research notes** (the long form behind this page): `research_notes/Animation clip references/02_films.md` to `09_gapfill.md`.

## 1. Before you start

1. **The row is yours.** An agent makes a new clip only when the lead gave that Art list row to an agent (D331). The row then says "Agent-made (D331)". If the row in `docs/plan/art-list.md` does not say so and your task does not name the row, stop and report. A draft that the lead orders directly stays a draft outside the mod until the lead approves it.

   **The kind of clip must be in scope** (D516, lead 2026-12-07). A row from the lead is still needed for every clip; the table says which kinds an agent can take at all. An agent clip is a placeholder until the artist replaces it. Find the kind before the beat plan. If any part of the clip falls in the last row, the whole clip is the artist's: stop and report, even when the task names the row.

   | Who | Kind of clip | Examples |
   | --- | --- | --- |
   | Agent | The body stays upright and the feet stay planted. The head, neck, jaw, arms, trunk and tail do the acting | Idle variants, look around, call, roar, yawn, sneeze, sniff, head shake, eat, drink |
   | Agent, and the lead sees the first full pass | A slow change of posture with the feet on the ground the whole time | Sit, lie down, get up, sleep, rest idle |
   | Artist only | The whole body turns over or leaves the ground. A gait cycle. A limb that is free in the air. Contact with another animal | Roll, fall, death, jump, landing; walk, run, limp, swim, turn on the spot; scratch with a foot, kick; attack, fight |

   Why the line is there: a planted foot fixes a leg, so the checks can tell right from wrong. A free leg has nothing to fix it, and each pass trades one fault for the next. The Gallimimus drink is in the mod; the Triceratops sit took few passes; the Tyrannosaurus ground roll was stopped after 10 passes with the legs still wrong. A fix to the keys of a clip that exists (D345) is not a new clip and is not limited by this table.
2. **A row is not a clip.** Never write code, tests, plan rules or questions for a clip until its file exists: check the animation file, not the Art list. New ideas go to the lead as a proposal (see `reports/Proposed new dinosaur animations.md`), not into a clip file.
3. **Joint fix first** (D332). The species model has its approved joint fix before its next new clip. If the species' "Joint fix (seams)" row is still Missing, you can write the beat plan, and you stop before keying, unless the lead orders a draft on the present model.
4. **Artist clips are not yours to judge.** Read the mod's own clips for their numbers (`research_notes/Animation clip references/01_house_numbers.md`). Do not audit, rank or "improve" them.
5. **These belong to code layers. Do not key them into a clip.** Not every layer runs yet (`docs/plan/feature-specs.md`, "Animations, sounds and visual effects per species", says which do); a clip still leaves the motion to the layer, and the hand-in says which layers could not be seen with the clip:
   - breathing sway and panting (D338, D342, D360)
   - head look toward a target (D333)
   - tail lag behind a turn (D403)
   - footfall bounce (D347)
   - neck reach to water or food (D333)
   - body lean on slopes and foot placement on steps (F2.14)

   A clip turns a layer down with the control bone when it needs the head or tail to itself, for example head look off during a roar (D348). The control bone comes with the species' joint fix. On a model that has it, key it. Until then, name in your hand-in which layer the clip needs turned down and when.
6. **Quality bar** (F2.15): no hole or seam beyond the rest pose, no part through the body, no flicker, no sliding planted foot, a loop ends on its first pose.

## 2. Workflow for one clip

1. **Read the row.** `tools/anim-refs/inventory.json` gives the status and what the clip is used for. Read `docs/plan/feature-specs.md`: "Animations, sounds and visual effects per species" ("Why each clip is needed" and the species section) and, for when the behaviour starts and stops, F2.11.
2. **Read the sheet**: `docs/animation-clip-sheets/<clip_type>.md`. A clip type with no sheet (the ground roll had none) works from its brief and its catalogue page; say so in the hand-in. A task brief that limits folders, downloads or catalogue edits wins over the steps below.
3. **Pick the references.** Start with the sheet's "Open first" list: it is the chosen set for that clip. For more, or for a species the sheet treats lightly: `python tools/anim-refs/lookup.py <Species> <clip_type>` (add `--tier A` to narrow). Lookup says for each record whether its beat times were re-read, where beat 0 is in the source video, and any warning in its notes.
4. **Look at the motion.** For the first two video records: `python tools/anim-refs/grab.py --ref <id>` and open the PNG it prints. Each frame shows its time in the source video; subtract the record's beat-0 time to compare with its beats. If the download fails (a sandbox with no network, a certificate error, a site yt-dlp cannot read), open the cached sheet that the tool names (`retime_<id>.png` or `verify_<id>.png` in `.cache/anim-refs/sheets/`). If there is neither, use the next record and say so in the hand-in. For a `file` record, open the source clip file; its "beats" are sampled values and may come from expressions, not hand-set keys. One download at a time; YouTube blocks bursts.
5. **Read the rig, then map it.** `research_notes/Animation clip references/01_house_numbers.md` has the whole bone tree per species and what the mod's own clips of that species do (lengths, bones keyed, largest angles). A house "largest angle" is the largest single-axis rotation found on any bone of that chain in that clip. It tells you the scale the artists work at. It is not a budget per joint: do not put that angle on every joint of a chain. For the pose a clip starts from, read the last keys of the clip that plays before it.
   Then make the model map in the live Blockbench app, before the first pose (lead, 2026-12-04):
   - A numbered cube map: every cube in its own colour with a number, from the left, right, top, underside, front and rear and from close views of the head, trunk, hindquarters and forequarters, with a table (number, bone, parent bone, size, world box).
   - A joint sheet for the rest pose and, as you get them, for each extreme pose: the textured model with the real cube outlines drawn through the skin, the joint pivots named with their heights, the segment lengths and the ground line.
   - The model map as data (`__modelMap`, lead, 2026-12-05): `model_map.md` and `model_map.json` for the bind pose. It has the bone tree with pivots and cube numbers; every joint with its pivot, how far the two sides overlap or gape at rest, and which faces each side hides of the other; every cube with what it is, its size, and each of its six faces as open, partly hidden (how much, toward which edge, by which cube) or hidden; and every pair of cubes within 1 px, with the seams the default model already has. Read the rows of the parts the clip moves before you pose them: a face that is hidden at rest shows as soon as its cover moves away, and a joint that overlaps 4 px at rest has that much room to slide.
   - From the map, write down which cubes hang from an unexpected parent, which limbs hang from the root, and which cubes cover which joints. Examples are in `build/anim-drafts/triceratops_sit_v2/cube_map/` and `build/anim-drafts/rex_ground_roll_v2/cube_map/`.
6. **Write the beat plan before any key.** A table: time, which part leads, what it does, how far, what follows, what settles. Five to seven poses for a 3 s action. Check the plan against section 4 before you key anything.
7. **Block the key poses in the live Blockbench app.** Set a pose, render four to six views into one picture, look at it, change it. A pose is accepted on the picture, not on its numbers. Blocky animation uses big rotations on few bones, hides cubes inside the body and slides bones with position keys. Use the position keys to their full extent: every pose may move a bone in x, y and z as well as turn it, and that is the tool that keeps a folded foot or ankle out of the other cubes of its leg. Do not invent limits ("no cube may overlap", "the knee stops at 60 degrees") and then call them rig limits. A limit is real when the cube map or a render shows it.
8. **Do the mechanics in Blender 5.2 with mcblend.** Timing curves from the blocked poses, ground contact measured on the mesh, planted or stepping feet, bake, mcblend export. Limbs that hang from the root are carried with the body: the upper leg goes with the shoulder or hip, the foot stays planted or takes a step. A pose table in a script is the right source for the keys. Never write the animation JSON by hand, and never describe a file conversion as animating.
9. **Block, then offset, then settle.** Key the main poses on the leading part. Then delay the followers down each chain. Then add the settle. Then the small secondary action.
10. **Run every check after every rebuild** (section 6), with the bind pose as the baseline: exposed faces, seams, jank and cubes pushed through in the live Blockbench app; feet, landing and the export comparison in the Blender build. Then look at a whole-clip filmstrip and at close-ups of every part that anyone has complained about so far. A fix in one place can break its neighbour: on 2026-12-04 the tail-base, under-tail, belly and thigh fixes each did. The mod's clip check (unit tests, D344) is a planned F2.15 task and was not built when this guide was written (2026-12-04); say in the hand-in that it did not run.
11. **Effects and export.** In Blockbench: the particle key at a locator, then the GeckoLib animation file and the `.bbmodel`, then reopen the export and compare it with the working clip (steps in the tools readme). Look at the frames where an effect fires; a key that is in the file but was never seen drawn is reported as such. Sound keys have no tried procedure yet.
12. **Fresh-eye review, then hand in.** A model that did not build the clip judges fresh sheets of the final export against section 4 (`tools/anim-clip/briefs/review.md`). A review covers one export; a rebuild needs a new one. Check each finding against the clip before you act on it, and write down what happened to each. Hand in with the beat plan, the record ids you used, your sheets beside the reference sheets, the check lists, the review, and the list of rules in section 4 you could not meet and why. Say what is still wrong before the lead finds it.

Only the controller drives the live Blockbench app. A Codex builder gets the map (step 5) and the blocked poses (step 7) from the controller as files, does steps 8 and 9 in Blender with its own versions of the checks, and hands in to the controller, who runs steps 10 to 12.

## 3. Body classes

Timing depends on mass more than on species. The sheets give beats per class.

| Class | Species | Mass used | Head snap, then hold | Typical action share | Shake |
| --- | --- | --- | --- | --- | --- |
| Small biped | Velociraptor | 15 to 20 kg (the fossil animal; the film design is bigger, so tune in game) | 0.3 to 0.5 s, hold 0.3 to 2 s | quick wind-up, quick settle | 4 to 6 Hz, a few cycles |
| Mid biped | Dilophosaurus, Gallimimus | about 400 to 490 kg | about 0.4 s, hold 1 to 4 s | wind-up about equal to the action | about 4 Hz |
| Big biped | Tyrannosaurus | about 7 t | 0.5 to 1 s, hold 2 to 8 s | long wind-up, fast middle, long settle | 1 to 2 Hz shudder, head to tail |
| Heavy quadruped | Triceratops | 6 to 12 t | the head and neck turn in steps; in a whole-body clip the shoulders follow (a head-only overlay clip keys head, neck, jaw and tail only, D341); hold 2 s or more | same as big biped | 1 to 2 Hz shudder |
| Sauropod | Brachiosaurus | about 29 t | the neck base leads, the head arrives last; hold 4 s or more | everything slow; the drop from a rear is the one quick move (1.25 s) | slow neck wave, no fast shake |

Breathing is a code layer. Its period per species (for the tuning task, not for clips): Velociraptor about 2.4 s, Dilophosaurus 5.3 s, Gallimimus 5.5 s, Tyrannosaurus 11 s, Triceratops 11 to 13 s, Brachiosaurus 16 s. These come from the mammal mass line, so they are start values for playtest.

## 4. Taste rules

Each rule has a check you can run on the keys or on a contact sheet. One game tick is 0.05 s. In the sheets and records, a beat time `t` is seconds from the start of the action in real playback time. Sources are record ids in the catalogue or the notes in `research_notes/Animation clip references/`.

- Check the rules twice: on the beat plan, then on the finished keys. Rules 13, 19, 21 and 25 need a render or the running game, so they wait for the second check.
- A rule about a part that the clip does not move does not apply. Say "does not apply" and why; do not add motion to satisfy a rule.
- Where a sheet gives a number for a species or class and a rule gives a general range, the sheet wins. A ruling of the lead on the clip wins over both. The controller puts it into the sheet; a builder whose brief limits its folder reports it instead.
- A fast shake (4 to 6 cycles per second) is a vibration: rules 2 and 15 do not apply to its cycles. Use the sheet's step and rate.

**Order and offset**

1. **The head leads.** In a state change, a startle and a lunge the head moves first and the body follows. Sauropod: the neck base leads and the head arrives last. *Check:* on the curves, the head or neck starts toward the new pose before the body does (measure when each has moved 0.5 degrees or 0.25 px; a lead that only shows in a picture is reported as seen, not measured): 0.1 to 0.3 s on Velociraptor, Dilophosaurus and Gallimimus, about 0.5 s on Tyrannosaurus, Triceratops and Brachiosaurus (`docs/animation-clip-sheets/turn.md`, `startled.md`, `rest_down.md` give the value per clip). The tail's swing behind a turn is the code layer; a clip keys the tail only as a counterweight (rule 12).
2. **No two linked parts peak on the same key.** *Check:* along a neck or a tail, and between jaw, head and neck, the times of the peaks (not of the starts) step from one joint group to the next, leader first. Use 2 ticks (0.1 s) as the step; the principle is from `craft-gameanim-cooper-principles-01`, the 2 ticks are this guide's working value.
3. **The return reverses the lead.** Out: head and jaw start together (a closed-mouth head lift before the yawn is its own beat). Back: the jaw closes first, the head lands 0.3 to 0.5 s later. *Check:* in yawn, roar, call and eat, the jaw-closed key is before the head-rest key. (`craft-billnguyen-rex-yawn-01`.)
4. **Pass the action from limb to limb.** *Check:* in get-up, lie-down, turn and scratch no two feet leave or touch the ground on the same tick. (`craft-80lv-seyeux-beasts-01`; cow and elephant rise in note 07.)
5. **Find the loaded feet before you rotate the body.** A rise or a lie-down has a support order. *Check:* at every main pose, name the feet (or belly, haunches, chest) that carry the weight; the hips or the chest, whichever is being lifted, is above something that is on the ground. (`science-sanctuary-elephant-rise-01`, `science-wageningen-cow-rise-01`.)

**Timing and weight**

6. **A dip before a forceful action.** Forceful means a roar, a loud call, a charge, a ram, a bite, a leap. *Check:* the move before the main action goes the other way, and its length ranks with the force: bite under roar under charge. A quiet action (yawn, look, sit, sleep entry) needs no dip; the timed yawns have none. (The Isle rex call lifts a little and then dips for 0.8 s before it rises: `actiongames-isle-rex-call-01`. The crouch before a leap: `documentaries-pp-raptor-crouchleap-01`.)
7. **Long wind-up, short release, long settle.** This is for actions with a strike or a drop in them: bite, ram, sneeze, pounce, the drop from a rear. Heavy is not slow everywhere. *Check:* the fastest part (the release) takes fewer ticks than the wind-up before it and fewer than the settle after it. Examples: the JP Brachiosaurus sneeze draws back for 0.5 s and snaps down in 0.25 s (`films-jp1-brachio-sneeze-01`); its rear-up rises for 3.55 s, holds 5.75 s and drops in 1.25 s (`films-jp1-brachio-rear-feed-01`). Slow actions with no strike (a call, a lie-down, a sleep entry) follow rules 6, 9 and 10 instead.
8. **Snap, then hold.** Small and mid bipeds move the head in snaps and then hold still. A smooth pan reads as machine-made. *Check:* the head-yaw curve of look, curious, sentry and sniff clips has flat holds between short moves (class table, section 3). (JP kitchen; `craft-tippett-centrosaurus-look-01`.)
9. **Hold the extreme, never freeze it.** Roar and display peaks hold 1 to 3 s on the big species and about 0.5 to 1 s on the small ones; a small bird-like yawn holds its gape only about 0.3 s (`docs/animation-clip-sheets/yawn.md`). A yawn peak holds 0.6 to 2.75 s (`craft-billnguyen-rex-yawn-01`, `documentaries-pp-tarbo-yawn-01`). *Check:* the hold has at least two keys that differ by 1 to 3 degrees.
10. **A whole-body action settles slower than it went out.** *Check:* measure the way out from the start of the main move (after the dip of rule 6) to the start of the hold, and the way back from the end of the hold to rest; the hold belongs to neither. For roars, calls, attacks and rear-ups the way back takes longer than the main move into the hold, counted without its wind-up (The Isle rex call: a 1.55 s wind-up, 2.3 s up, 3.75 s back), except in a collapse or a drop. For a head-only glance or a head check there is no fixed rule; use the sheet's times.
11. **Controlled big-body transitions.** A big theropod takes about 3 s from the first bend of the legs to belly contact, with the head checking the ground first (`parksims-jwe3-rex-restdown-01`: 3.3 s); a 0.5 s drop reads as a fall. The JWE3 adult rex stands up in about 1 s, hips first (`parksims-jwe3-rex-sleep-getup-01`): quick and game-like, so use the order and give it more time. *Check:* lie-down and get-up lengths against the sheet's class row.
12. **Counterweight.** When a big theropod's head goes down, the tail goes up and the knees flex. When a raptor's hips drop, its tail lifts. *Check:* in eat, drink, sniff ground and lie-down, the tail tip rises while the snout falls. (`documentaries-pp-rex-eat-01`, `parksims-pk-raptor-guardnest-01`.)
13. **A heavy contact shows in the body.** *Check:* at belly contact, a dropped forefoot or a fall, the body arrives, sinks a little further and stays; dust belongs there as an effect (`parksims-jwe3-rex-restdown-01`: dust at belly contact). For a multi-ton animal there is no rebound: the lead rejected even a 1.5 px recovery as a bounce (2026-12-04). A small animal may come back a little. The footfall bounce in walk and run is the code layer; do not key it there. The size of the sink has no settled value: the sit draft sinks 0.3 px after contact; tune it in game.
14. **Care and weakness read as slowness.** Near eggs and young, beats stretch and nothing moves fast. *Check:* in guard nest and hatch (adult part) a head move toward the eggs or young takes 0.75 s or more (`parksims-pk-raptor-guardnest-02`, `documentaries-pp-rex-guardyoung-01`: a 2.7 s drop); a threat beat is the exception. A limp has a short stride and a slow body; its head bob keeps the step rhythm and is the one fast part.

**Shape of the motion**

15. **Few poses, long holds.** *Check:* count the main poses of the leading part (not the delayed keys of its followers): about two per second at most, so 5 to 7 for a 3 s action and 3 to 4 for a 1.5 s one. A slow entry of 6 s or more may have fewer. Then list the gaps between those poses: if more than half of the gaps are equal within 1 tick, the clip is robotic.
16. **No twinning.** *Check:* left and right limbs differ by at least 2 ticks or 20 % in angle at each main pose of idle, sit and rest clips. Exact symmetry only for one deliberate forceful beat. (Principle: `craft-animatorisland-poses-idle-01`; the 2 ticks and 20 % are this guide's working values.)
17. **In a display, one part performs.** This is for the frill, a threat pose and a courtship pose: the body stands still and one part moves (the frill, a head sway, the arms). *Check:* in frill and threat-display clips the hips bone moves less than the performing part. It is not for calls and roars, which use the whole body (rule 18). (`documentaries-dn-dilo-display-01`, `documentaries-pp-carno-display-01`.)
18. **A call is never one flat open mouth.** It is pulses, or one held gape with drift, and on the big species the body works for it: the chest or the hips move before the jaw opens. *Check:* at least two jaw-open peaks, or one held peak that passes rule 9. On Tyrannosaurus, Triceratops and Brachiosaurus a body or chest key comes before the first jaw-open key. Pulse lengths differ by species (short barks on the raptor, pulses over a second on the big ones): take them from `docs/animation-clip-sheets/call.md`. A call with the mouth nearly shut is valid for big archosaurs (`science-crocodiles-world-alligator-bellow-01`).
19. **The silhouette says the state.** *Check (on a render):* put one side-view frame each of limp, sleep, threat, call and idle of one species side by side at small size (for one new clip: its held pose beside idle and the clips it must differ from, side and front). Each must differ from the idle frame in the outline of the head, the back line or the tail, with no label. (Monster Hunter state poses: `actiongames-mh-fujioka-tells-craft-01`.)
20. **Show what the animal works against.** Pulling food off a carcass uses the legs and a backward pull; swallowing a loose piece tips the head up and back; grazing leaves the body still. *Check:* the beat plan names the food (carcass, loose piece, leaves, ground plants, feeder) and the clip's motion matches the sheet's variant for it.
21. **Cube limits.** No scale is the default. If a clip scales a cube, keys stay within 0.7 to 1.3 per axis (`craft-hytale-models-scale-01`). No bend opens a joint past the species' approved joint fix. *Check:* the seam and exposed-face checks of section 6 (and the mod's clip check once it is built), plus a contact sheet at the most extreme pose.

**Loops and states**

22. **Idles hide their loop.** A base idle of 4 to 8 s changes one thing at a time; rare quirk clips (one small act, then back) break it up. Long stillness is correct. *Check:* in a quirk clip, bones outside the acting part (head and neck, or tail, or one limb) and its direct parent stay within 2 degrees of the idle pose. A scratch, a rub, a shake or a yawn is a full action with its own sheet, not a quirk.
23. **States have three clips: in, loop, out.** The exit is not the entry played backward. *Check:* the get-up is not the lie-down with its key times reversed: its timing and its head path differ. The support order may be the reverse of the lie-down; real animals often do that (cow, rhino). Take each order from its own sheet.
24. **Death ends in stillness.** *Check:* after the fall and one settle, no bone moves more than 1 degree, and the head and the body rest on the ground (chin down or flank down, as the sheet gives for the species).
25. **Animals in a group are out of phase.** This is mostly code: each animal starts its idle acts on its own clock. *Check for clips:* no two idle or quirk clips of one species share the same first 0.5 s of motion.

## 5. Sources: what to open, what to skip

**Open first**

| For | Source | Why |
| --- | --- | --- |
| Restraint, weight, parents and young | Prehistoric Planet seasons 1 and 2 (official Apple TV scene clips) | 5 to 8.5 s shots, whole body, best motion of any CG source |
| Raptor and Dilophosaurus acting | Jurassic Park kitchen, JP3 egg return, JP Dilophosaurus plus the daylight series compilation | The look of our own designs; snap-and-hold timing |
| Lying, breathing, big-animal settle | Stan Winston School Triceratops and Brachiosaurus videos | Real-time puppets on a locked-off camera |
| Rest, sleep, nest and idle loops | Prehistoric Kingdom (raptor nest video, dev diary showcases), JWE3 staged "abilities and interactions" videos | Steady game camera on one animal. PK is heavier and better; JWE is quicker |
| Calls, limp | The Isle (Kouga species guides; Bryan Phillips animation streams) | Labelled calls in one steady shot; a clean limp loop |
| Real support order and timing | Live-animal records in `science.jsonl` (emu rise, rhino rest, ostrich startle, elephant rise) | The only source for which foot carries the weight |
| Numbers on a blocky rig | `minecraft.jsonl`: Bedrock vanilla samples, Unusual Prehistory, Naturalist, Fossils and Archeology, Alex's Caves | Key times and peak angles from real clip files |

**Skip as timing reference** (use for an idea only): trailers and "best moments" compilations (cuts every 1 to 2 s); the JP paddock breakout, the Lost World trailer scene, the Fallen Kingdom dock scene, Battle at Big Rock (dark or hidden animal); the JP Gallimimus flock (motion blur); Monster Hunter gameplay captures (close moving camera, HUD); Saurian WIP videos (dark, cuts every 2 s); Horizon reels (combat only); Dinosaur Revolution (cartoon acting); Walking with Dinosaurs 1999 for body motion (use it for staging). Hatching in JWE3 and Prehistoric Kingdom shows no egg break.

**Trust in a record**

- **Beat times:** a video record with `timing_checked` was re-read from a 6 to 8 frames per second contact sheet; its beats count from `action_start` (a time in the source video) and are good to about 0.15 s on most records; fast moves under 0.3 s can be off by more, so read those at `--fps 12`. About 90 records have it. A video record without it has the right poses and order, but its times can be off by 0.5 s or more: grab the frames and read them yourself before you copy a time.
- `checked_by` means a second model tested the record against its source. Prefer records with `timing_checked` or `checked_by`.
- Tier A means the whole body, or the acting part, is clear for the whole action. Many famous film shots are tier B after the re-read: a cut, a prop or the frame edge hides part of the move. The `notes` of a tier B record say what the frames do and do not show.
- In `minecraft.jsonl`, key times and key angles were found correct in every clip checked. A peak angle can be up to about 10 degrees larger between keys. Open the file before you copy an amplitude. Treat the `take` line as a pointer and read the keys yourself.
- Fan uploads are as valid as official ones; the catalogue keeps whichever shows the moment best. A fan upload can go offline. If `grab.py` fails on one, search for another upload of the same scene (fan or official) and add it as a new record.
- Game and film timing is not real timing. Where a live-animal record and a game record disagree, take the support order from the animal and the readability from the game.

## 6. Check before you hand in

Run the measured checks after every rebuild, not only at the end. The settings, units and limits of each check are in one table in `tools/anim-clip/README.md` ("Check settings"); the numbers below are the same ones. A listed line is a fault, an inherited fault of a given start or end pose (name it and the ruling that fixes that pose), or a place that another cube covers (say which).

**Measured, every tick, bind pose as the baseline**

- [ ] **Exposed faces.** No cube face that is hidden from all 62 sampled directions in the bind pose shows during the clip (37 views from the horizon up, ground in). From 25 summed screen pixels up (one model pixel of area in one view) it is a fault: fix it or name it with its time. The mouth interior with the jaw open is exempt.
- [ ] **Seams.** Every cube pair that touches in the bind pose and comes more than 0.4 model px further apart than it was there is looked at from two sides. It is a fault if a player can notice it: you can see through it or see a notch. A joint does not have to be fully covered; the models have seams in their default state, and a seam of that size is fine (lead, 2026-12-05). Teeth against the opposite jaw, a leg leaving the belly and a place another cube covers are fine. A gap of 0 is not enough: look for a V-shaped notch on the far edge of the joint, above all on the underside at the ground.
- [ ] **Jank.** No bone has two or more sharp reversals (a change of direction with more than 1.2 degrees or 0.25 px on both sides). No step over 9 degrees or 1.6 model px in one tick outside a fast beat that the beat plan names.
- [ ] **Cubes pushed through.** Every cube that goes more than 2 model px deeper into a cube of an unrelated bone than in the bind pose is looked at from the far side; the second list (`poke_joint`) does the same for a bone and its direct parent. A folded leg hidden inside the trunk is how a pose is made; the cubes of one limb are not exempt from each other (a foot or ankle that shows through its own shin or thigh is a fault: slide it clear with position keys); a cube that shows on the far side, or that passes through a part it should go round, is a fault. A clean list does not prove that nothing comes out on the far side.
- [ ] **Limbs.** `__limbCheck`: no limb segment is buried in the one above it by much more than in the default pose or the given rest pose (volume share); a limb's root joint stays at its place on the body (a few px, slow); a limb channel has no chatter (reversals under 2 degrees or 0.3 px). Then the opposite fault: in a span where a limb is free, every one of its joints moves, inside the range the animal has (a knee never straighter than standing, a hinge never bent the wrong way), and the limb is never moved as one rigid bar.
- [ ] **Feet.** One lift per step, no two feet in the air that the gait does not call for, a planted foot moves less than 0.4 model px per tick, feet stay flat on the ground.
- [ ] **Landing.** For a multi-ton animal: arrive, sink a little, stay. The heights of the hips and the shoulders only go down through the contact; no rebound. Print the curves; do not judge weight from still poses.
- [ ] **Ground.** Nothing floats: check the lowest point of the part that carries the weight, not only that one foot touches. A few model pixels of sink are fine (lead, 2026-12-04); a corner that points down through the ground line is not.
- [ ] **Limbs with the body.** Every limb that hangs from the root is carried when the body moves. A nearly straight limb gets an authored flex, not one solved from distance.
- [ ] **Ends.** The first frame is the pose the clip starts from, the last frame is the pose it must end on, a loop closes.
- [ ] **Export.** The exported keys match the baked motion, and the reopened export has the same length, loop mode and end poses as the working clip. The hand-in names the export's SHA-256.

**By eye, on your own renders**

- [ ] Beat plan written before keying, with record ids.
- [ ] Reference sheet and own sheet side by side at the same frame rate.
- [ ] A whole-clip filmstrip from the side, a three-quarter view and the top, and every-tick sheets of the fast parts.
- [ ] Close-ups from two sides where a chain meets the body (tail base to hips, neck base to chest, thigh to hip) and of every part named in an earlier complaint.
- [ ] For each check, enlarge the three frames with its largest listed values to twice their size and look at them yourself before you report. A fault you can see is reported with its size and the unit (model px or screen px), never as "a narrow seam".
- [ ] Each contact (a foot catch, a landing) can be seen in a view a player has, not only found on a curve.
- [ ] Ordinary outer faces in ugly places: a thigh that sits on the flank like a plate, a corner that points down, a belly that sags or is sucked in. The exposed-face check cannot see these.
- [ ] Rule 19 on a render: side view and front view at small size, beside the clips it must differ from.

**On paper**

- [ ] Rules 1 to 25: each one pass, or named with a reason.
- [ ] Length and largest angles compared with the mod's own clips of that species (`01_house_numbers.md`); a clip far outside them says why.
- [ ] No keys on code-layer motion (section 1, item 5); control bone keys where the clip needs the head or tail and the model has the bone.
- [ ] Hit marker on attack clips (D335).
- [ ] The hand-in says how the motion was made, what was checked and what was not (in game, effects seen drawn, fresh-eye review of this export), and what happened to each review finding.

## 7. Faults already made

These cost a day on 2026-12-04 (Triceratops sit, Tyrannosaurus ground roll). Each line is a fault and the rule that came out of it.

| Fault | Rule |
| --- | --- |
| Pose tables were pushed through windowless Blender and the result was called "built in Blender". Sheets were rendered, but the pairs and angles that were looked at missed the hole the lead saw at once. | Say how the motion was made. Look after every pose, from more than the build's own cameras. |
| "No cube may overlap", "the knee stops at 60 degrees" and "at most 2 px of slide" were invented, then reported as rig limits. | A limit is real when the map or a render shows it. |
| Thirty bones and 5,500 keys for a sit. | Few bones, big moves; bake density is a last step, not the design. |
| Blockbench editor values were read as file values: the body pitched the wrong way. | Sign rule in the tools readme; one test render per axis. |
| The forelegs stood still while the body slid over them; then they pivoted like sticks; then the elbow wobbled and snapped. | Carry root-hung limbs with the body; author the flex of a nearly straight limb. |
| A rebound at the landing, then a smaller one, both rejected. | Arrive, sink, stay. Check that the heights only go down. |
| The neck sank into the shoulders, was pulled out too far, then the head pointed up. | Share a bend along the chain; look at the neck close-up after every change to the trunk. |
| One neck joint folded 128 degrees with the head counter-twisted 109 degrees (a contact solver's answer). | No joint of a neck over about 45 degrees; a solver may trim, never shape. |
| The tail left the rump in one 60 degree kink; a fix opened a wedge; a ground clamp threw the tail into the air; a later clamp over-rotated the base by 11 degrees. | Solve the rump, tail base and under-tail cube together on one progress value; clamp only a segment's far end. |
| The under-tail cube hung below the thigh, was tucked away (a notch opened), was "solved" into a diamond that stabbed the ground. | Faces that were buried must stay buried; a gap-only solve is not enough. |
| The tail rose as one straight stick; the body tipped like a plank. | Every chain is a curve; share a roll between ribs, hips and tail with a delay. |
| A leg passed through the torso on the roll back. | Cubes-pushed-through check; a leg goes round the body. |
| The rex's ankles and feet sat up to 4.5 px inside the thigh and shin of their own leg for most of the roll; the brief had exempted "a folded leg against its own thigh". | No exemption inside a limb. Position keys on shin, ankle and foot lay the segments against each other. |
| The rex's legs were the output of per-tick fits: the hip joints wandered up to 19 px along the flank, each leg channel changed direction 20 to 30 times, and 75 % of a shin sat inside its thigh while the depth list read "4.5 px". | Author limbs as key poses with holds; the hip stays at the hips; measure buried limbs by volume share (`__limbCheck`), not by depth. |
| To stop the wobble the brief said "a leg that is not doing anything holds still" and capped the changes of direction. The legs froze on the back (hock and toes on one angle for 2.5 s, knees straighter than standing) and were lifted as rigid posts. | Limit chatter (reversals under 2 degrees), never motion. Pose limbs as joint angles inside the animal's range: hinges fold one way, a lifted or limp leg folds, a pushing leg unfolds, a limp limb obeys gravity. Check that every joint of a limb moves in a span where the limb is free. |
| The rex roll went through 10 passes. Each pass fixed the legs one way and broke them another: overlap, then wobble, then stiff posts, then exposed ankle caps. | Some kinds of clip are not an agent's (section 1, item 1; D516). After two rounds that trade one fault for another, say that this is the limit and recommend a stop. |
| Every joint was driven to full cover, at the cost of exposed faces elsewhere. | The default models have seams. A seam is a fault only when a player can notice it. |
| One foot was on the ground while the trunk hovered 8 to 10 px above it. | Measure the lowest point of the part that carries the weight. |
| A foot catch was timed right on the curve and hidden behind the belly in every view. | A contact counts when a player's view shows it. |
| The lead cut the cheek rub; the builder still had the old target picture. | A new brief says what no longer applies before the run resumes. |
| Checks ran every second tick against the clip's first frame, with limits that differed from the guide's. | One table of settings: bind pose, every tick, one set of limits. |
| A review said no to pass 14 and pass 5; later passes went out under those reviews. | A review covers one export. |
| A review point was fixed by dropping the thighs and folding the shins to 105 degrees: the legs were crushed. | A fix for a reviewer's point goes through the same checks and close-ups as any other change. |
| A build with a seam already measured was sent to the lead. | A build with a known fault is not handed over as ready. When the lead asked to see passes, it goes as a progress report with the fault named first. |
