# Art list

Mirror of the shared page sub-tab "Art list" under "Beta and Release 1 project plan". Back to the [roadmap](../project-plan.md).

This page is the only place where asset status lives. The roadmap, the feature specs and the engineering backlog link here and do not repeat a status.

## How to read this page

- **Per thing:** each thing has a short "To make / to import / to fix" block, then tables by art type. One row is one asset.
- **Used for:** the game reason.
- **Feature:** the feature that needs the asset (a package id of the Engineering backlog).
- **Where / reference:** the file or link.
- **MOD** = `common/src/main/resources/assets/projectnublar` in the mod.
- **REPO** = the asset repo `Dumb-Code/ProjectNublar-Assets`, branch master, folder `assets`.
- **Order:** rows in each table are sorted by status, work first.

Status words:
- **Missing**: no right asset anywhere.
- **Placeholder**: something stands in (the row says what). It counts as missing.
- **To check in game**: the asset is in the mod, but nobody has checked it in game or against the video. It counts as work to do, not as done.
- **Needs export**: a REPO Blockbench file holds it.
- **Needs conversion**: a REPO DumbCode file (.tbl, .dcm, .dca) holds it, or the clip names bones that the model does not have.
- **Ready to import**: the right asset is in REPO and works as is.
- **Shared, artist to confirm**: one file serves both genders, or one generic sound serves several machines or species. It is not counted as done or as missing.
- **Done**: the right asset is in the mod and somebody has checked it.
- **Missing, only if the lead approves** (and similar "only if" rows): a proposal or an open scope question. It is listed so that nothing is lost, and it is not counted until the lead decides.
- **No art needed**: code draws it or a vanilla asset serves. Not counted.
- **Not in Beta**: listed only. Not counted.

## Rules for all art

**Who makes GUI sprites** (D310)
- The agent that builds a machine screen makes each GUI sprite that is a flat shape, a frame, a glow, a small icon, or a crop, slice or recolour of art in the mod.
- The artist makes new pictures: models, item textures and new screen art.
- These rows say "Agent makes it" in the last column. They keep their status word and count as work for the screen task.

**Who makes effect art** (D330)
- The agent that builds an effect makes its effect art: particle sprites, footprints, and the overlays on a species texture (bloody mouth, bloody claws, the body coat mask for snow, sand, dirt and mud). These are small frames at particle size, and crops, recolours or paint-overs of art in the mod or of vanilla particles.
- Agents do not make significant new art from scratch. The artist makes models, item and block textures, and new screen art.
- These rows say "Agent makes it (D330)" in the last column. They keep their status word and count as work for the effect task.

**Rows the lead gives to an agent**
- The lead gives single rows outside D310 and D330 to an agent, case by case. In F1.1 these are the Poor quality overlays (D450), the amber ore layer (D452) and the fossil pouch sprite (D451). The pouch sprite and the pouch screen are placeholders: the rows stay Placeholder until the artist's files replace them. In F1.3, F1.4, F1.7 and F1.8 these are the dark textures and the glow masks of the four machines (D474, D483). In F1.2 these are the readout frames, the start sound and the done sound of the Sequencer (D517).
- These rows say "Agent makes it" in the last column. They keep their status word and count as work for their package. The lead checks each one in game.

**No stand-ins**
- A copied file is a Placeholder.
- An empty clip (0 bones) is a Placeholder.
- A clip or sound of another species is a Placeholder.

**How the files were checked**
- Textures were checked as files and hashes, not opened as images.
- The machine block and GUI textures were also opened as images.

**Machine art**
- The current models and textures in the mod are the target art. They differ from the 2022 video.
- The video sets behaviour, timings and screen contents only.
- A machine part never counts as missing because it looks different from the video.
- A screen follows the video for its contents (slots, gauges, tabs, buttons) and the current GUI texture for its art.
- Code-driven machine motion is code work. Its art is the model part with the right pivot, which has its own row.
- If an animation needs a part that the current model lacks, the row says how the animation adapts to existing parts, or it asks the artist for a new part.
- If the cubes exist but sit inside a larger bone, a developer moves them into a bone of their own. No new art, no texture or UV change. Such a row is Done.

**Upgrade looks**
- No upgrade gets a new part.
- The Processor tanks and the Sequencer chip cubes use parts that exist.
- Every other upgrade gets a texture swap on an existing bone.

**Machine sounds**
- Each machine uses its own sound where one exists, and a generic lab sound for the rest.
- The artist also makes sounds of its own for each machine.
- Generators get sounds of their own.
- Style reference: the machinery sounds of Jurassic World Evolution 2 and 3.

**Dinosaur skins**
- Pigment conditions (albino, melanistic, piebald and the rest) are tints of the normal layers, and their patches are masks that code makes. They need no textures of their own (D936).
- The bioluminescence glow mask is one texture per species. All skin sets of that species use it.

**Dinosaur sounds**
- Source the dinosaur sounds from Jurassic World Evolution 3.
- Shared sounds can serve as placeholders until then, but they count as Missing.
- One shared eat sound for all carnivores is acceptable.
- Each species gets its own hatchling sounds, not a higher-pitched adult voice.
- Yawn, sneeze and snort get their own sounds per species.

**Sound files** (D349, D350)
- Each sound class (roar, call, bite, footstep, breath, machine, fence) has one loudness target, set by ear in playtest. A roar is always louder than a footstep by the same amount.
- No file has a true peak above -1 dBFS, so no sound crackles.
- A sound from a place in the world (an animal, a machine, a fence) is mono.
- Clips stay short. Only long loops may stream; every clip under about 10 s plays from memory.

**Glow** (D355)
- Every glow mask, machine screen, lamp and fence light looks lit as a plain full-bright texture, with no shader pack. A soft halo, if wanted, is painted into the texture.

**Dinosaur clips**
- An action that borrows the clip of another action needs its own clip. Until the artist makes it, the borrowed clip is a Placeholder and counts as missing.
- Every species needs the T. rex card extras: startled, shake body, scratch, speak.
- Young animals play with clips that exist (run, raptor pounce). Play needs no new art.
- **Who makes a new clip** (D331): the artist, always. The agent-made Gallimimus `drink` stays a placeholder until the artist replaces it.
- **Quality bar:** no hole or seam beyond the rest pose, no part through the body, no flicker, no sliding foot. A loop ends on its first pose. Engineering backlog F2.12 has the checks.
- **Control bone** (D348): the agent adds one empty control bone per species model that clips can key. The lead approves it.
- **Planted feet** (D345): walk and run clips plant their feet with Blockbench IK and "Bake Inverse Kinematics". Each leg gets an IK pole and a null path that closes the loop. The clip check in the unit tests checks the result. The GeckoLib plugin is "GeckoLib Models & Animations" 4.2.5.

## Summary

| Thing | Done | To check in game | Ready to import | Needs export or conversion | Placeholder or missing | Shared, to confirm | Only if the lead approves (not counted) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | 16 | 38 | 1 | 4 | 29 | 0 | 1 |
| Velociraptor | 29 | 62 | 12 | 3 | 24 | 0 | 1 |
| Dilophosaurus | 32 | 45 | 8 | 3 | 19 | 0 | 1 |
| Triceratops | 37 | 27 | 7 | 6 | 24 | 3 | 0 |
| Brachiosaurus | 2 | 61 | 7 | 0 | 23 | 7 | 0 |
| Gallimimus | 29 | 14 | 8 | 4 | 33 | 11 | 0 |
| Parasaurolophus | 0 | 149 | 6 | 0 | 16 | 0 | 0 |
| Dinosaur effects | 0 | 1 | 0 | 0 | 40 | 0 | 0 |
| Dinosaur hover box | 0 | 0 | 0 | 0 | 2 | 0 | 0 |
| Eggs and hatching | 1 | 12 | 2 | 0 | 17 | 0 | 0 |
| Fossil Processor | 8 | 10 | 0 | 0 | 6 | 2 | 0 |
| Sequencer | 8 | 25 | 0 | 0 | 6 | 1 | 0 |
| Egg Printer | 8 | 16 | 0 | 0 | 6 | 0 | 0 |
| Incubator | 8 | 27 | 0 | 0 | 1 | 2 | 0 |
| Machine shared parts | 0 | 12 | 0 | 0 | 2 | 0 | 0 |
| Lab items | 12 | 4 | 1 | 0 | 6 | 0 | 0 |
| Fossils and amber | 9 | 2 | 8 | 0 | 12 | 0 | 0 |
| Lab power | 0 | 5 | 0 | 0 | 10 | 0 | 0 |
| Park power | 0 | 3 | 1 | 1 | 8 | 0 | 0 |
| Fences | 6 | 0 | 12 | 3 | 14 | 0 | 0 |
| Feeders | 3 | 0 | 0 | 10 | 20 | 0 | 0 |
| Digsites and villagers | 0 | 0 | 1 | 0 | 7 | 0 | 0 |
| Vehicles | 0 | 29 | 1 | 3 | 25 | 0 | 0 |
| Dinosaur cages | 0 | 0 | 5 | 9 | 4 | 0 | 0 |
| **Total (without guns)** | **208** | **542** | **80** | **46** | **354** | **26** | **3** |
| Guns (blocked) | 0 | 0 | 2 | 12 | 2 | 0 | 0 |

- **Counted rows:** 1256 (guns not included).
- **Work left:** 1022 rows (354 to make, 46 to export or convert, 80 to import, 542 to check in game), plus 26 shared files for the artist to confirm.
- **Done:** 208.
- **Not counted:** 3 rows that wait on the lead, 74 rows with no art needed, 51 rows not in Beta (20 of them in the Release 1 part: 8 groups and the 12 R04 rows).
- **Guns:** blocked on D08, and the T. rex `tranqed` row with them. They are not in the total.
- **Per-milestone counts:** the roadmap's milestone table. They come from the Feature column of each row (F1.x is M1, F2.x is M2, F3.x is M3, F4.x is M4), with guns left out.

**Changed since last review:** The skins, eyelids and the two Sorna models of F2.4 are in the mod, to check in game. The Dilophosaurus has no JWD set: its male wears the JWD skin. Only the arm quills of the male Velociraptors still need paint for F2.4. Agents make no new clips, and the six joint fix rows are gone (lead, 2026-12-12, D331, D332). The 12 taming rows (8 mark overlays, 4 keeper tools) move to Release 1 (R04, D804). Snow, bloody mouth and bloody claw overlays are grey fill-order masks, and code makes their 4 steps (D367). Sound files get a loudness target per class, a -1 dBFS peak limit and mono for world sounds; short clips do not stream (D349, D350). Glow must look lit with no shader pack (D355). The Gallimimus walk, run and sentry clips move to Needs conversion for an agent fix: a foot slide and sink, and keys after the end (D345). Walk and run feet are planted with Blockbench IK and the GeckoLib plugin 4.2.5. A quality bar applies to every clip. The T. rex turn clips move to Needs conversion: they hold one pose and key 9 bones the model lacks. Vehicle assembly uses existing groups, so the chassis and engine rows are gone and the wheel split is a Done developer row. Large Generator gets its own ignite, fuel-out and loop rows. Release 1 asset groups listed, not counted. Question 21 settled. One glow mask row per lab machine. Incubator lamp colours set as placeholders. The bird Embryo Syringe takes the 1.12 texture. The dinosaur-embryo syringe needs a new sprite. Edit-tab censor static row added. Generic foot and spine are Missing: no shared sprite exists. The generic pelvis is a Placeholder with the T. rex pelvis art (D446). Nublar widget kit for machine screens (sliders, dropdown arrows, buttons, text boxes), Sequencer style. Triceratops horn sets named: one file per set, one set and one colour per animal. Question 22 on the horn `v2` files and the Black/Yellow overlays. Triceratops rest idle holds the last pose of its lie-down, and it needs a get-up clip. Feeder 2 needs one bone per meat piece. Triceratops species icon imported. Amber ore needs an amber layer cut from the REPO ore texture, and an agent cuts it (D452). Creative Generator textures from 1.12.2 are ready to import. Sequencer screen rows for empty-slot icons, the soft glow and the status chip and event message. Shared scroll bar row. Processor fossil-slot icon row. Upgrade slot rows for the Sequencer, Egg Printer and Incubator screens. Sequencer motion sprites row. Gallimimus Drink clip is in the mod, to check in game. Agents make the Poor overlays (D450) and the fossil pouch sprite (D451, lead to confirm). The generic arm, leg, ribcage, tail and neck overlays and the generic fossil items are Done: the mod files are byte-equal to REPO _common (the tail is in the mod only). The T. rex pelvis item is Done: it draws the mod's overlay file. No hopper reaches the fossil pouch. F1.10: the status bar is Missing, as no screen texture holds it; new rows for the status panel and the hover box frame; agents make the status bar, the power icons and both frames (D310, D455 to D460). One dark texture row per lab machine; agents make them (D474). An artist's Poor overlays replace the agent's (D473). The netherite tank upgrade sprite is F1.10's import. The species icons belong to F1.3 (D471). The fossil pouch screen gets its own leather strap-banner look, made by an agent (D481). Part-placed and upgrade-installed sounds are per machine (D470).

## Questions for the artist and lead

The Decisions register in the Engineering backlog holds the answers to all other questions.

- Q1. **T. rex sounds (artist, D91).**
  - All 37 REPO T. rex sounds have the same bytes as the distortus_rex folder. Which folder holds the real T. rex recordings?
  - Until the artist answers, the 7 T. rex sound rows are Placeholders.
  - Also pick mod or REPO hurt_1 (they differ).
- Q4. **Shared layers (artist).** Can both genders use one file for eyes, teeth, nostrils, claws or toes, mouth and eyelids? The rows say "Shared, artist to confirm".
- Q5. **Possible layer gap (artist).** The Sorna Brachiosaurus has no back layer. Is that right?
- Q7. **Velociraptor arm quills (artist).** The four cubes `quills14` to `quills17` of the Nublar and the Sorna male need paint.
- Q9. **Egg models (artist).**
  - Species map of the REPO egg models: Brachiosaurus `round`, Tyrannosaurus `tyrannosaurus`, Triceratops `tall_3`, Gallimimus `normal`, Velociraptor and Dilophosaurus `velociraptor`.
  - Natural eggs get the colours of their species on these models.
  - Checks of the REPO files (2026-12-16) found the four points below. The artist answers each point:
    - `egg_normal.png` fits the `tall_3` UV exactly, and `tall_3` has no texture. The mod uses it as the `tall_3` shell until the artist says otherwise. Which texture does `normal` use? `Egg_round.png` is the closest fit for `normal` and `round`: it leaves 16 UV pixels empty.
    - `normal` and `velociraptor` have the same cubes, so the Gallimimus and raptor eggs have one shape. Is that intended?
    - `tall` and `tall_2` share one texture that covers 87 % of their UV. Beta does not use these models.
    - The QR-code files are 2048 px, see-through, with one small black QR stamp each. They are not full skins. The mod draws the stamp over the shell texture. Is that the printed look?
- Q10. **Sorna and JP3 models (artist).**
  - The Velociraptor Sorna set uses its own JP3 model and the Sorna clip list (21 clips).
  - Five clips of the list are missing: Call 2, Call 3, Idle 1, Idle 2 and Limp. Rest idle and get up are missing too.
  - Can both models share one clip file?
  - Same check for the Brachiosaurus JP3 model.
- Q11. **Clips that do not fit the model (artist).** Some clips name bones that the model lacks: T. rex swim and injured, Triceratops swim and call, Gallimimus flinch. Re-export or retarget.
- Q12. **Upgrade looks (artist).**
  - Every upgrade changes the look of the machine, with no new parts.
  - The processor tank tiers use their bones (`base_tanks`, `iron_tanks`, `gold_tanks`, `diamond_tanks`).
  - The sequencer chips use the 4 chip cubes, which a developer moves into bones of their own.
  - The incubator bulbs use emissive textures on the lamp cap.
  - Every other upgrade gets a texture swap on an existing bone: the processor chips, the sequencer tanks, the egg printer chips and Leveling Sensor, and the incubator containers.
  - Which bone takes each swap?
- Q14. **Shared sounds (artist).**
  - Machine sounds follow the "Machine sounds" rule at the top of this page.
  - The machine rows marked "Shared, artist to confirm" keep that status until the artist's own sounds replace them.
  - One shared flesh rip and crunch eat sound serves all carnivores.
- Q19. **Pylon head on a fence pole (artist).**
  - The pylon head sits on top of the fence pole block.
  - The player sets any height only for a pole used as a pylon. A fence post keeps 3 or 8 blocks.
  - Does the REPO pylon head (`pylon_pole_head.tbl`) fit on the low and the high fence post?
  - The REPO pylon pole is not used.
- Q20. **Vehicle dye tint (artist).** Dye tints the colours of a vehicle. Which parts of each Jeep and Explorer texture take the tint?

---

## Tyrannosaurus

The large carnivore. It hunts alone or in pairs, roars before it attacks and can break an unpowered fence.
Milestone: Dinosaurs.

**To make (29)**

- Skins, JP set (Rexy female, "Ember" male) (1): Bioluminescence glow mask.
- Animations (5): Roar 3; Guard nest; Hatch; Startled (extra); Limp (placeholder).
- Sounds (23):
  - Missing: Contact call; Nest call; Mating call; Hatchling sounds; Drink; Sleep (snore or slow breath); Footsteps (heavy); Yawn; Sneeze; Snort; Walk breath; Run breath; Attack breath; Idle growl; Walk growl; Eat growl.
  - Placeholder: Roar (10 files); Growl (10 files); Attack snarl (3 files); Bite hit (3 files); Breath (5 files); Hurt (3 files); Death (3 files).

**To import (1)**

- Sounds (1): Eat (flesh rip, crunch).

**To fix (43)**

- Skins, JP set (Rexy female, "Ember" male) (13):
  - Check in game: Female: eyelids (closed eyes); Male: eyelids (closed eyes), teeth, nostrils, base, belly, back, pattern, yellow, feet, mouth, eyes, claws.
- Animations (30):
  - Check in game (25): Sniff air; Walk; Run; Drink; Attack 2; Roar 1; Roar 2; Call; Call 2; Rest; Rest idle; Get up; Idle; Look left and right; Shake head; Sneeze; Stalk (extra); Death; Lay eggs; Shake body, scratch, speak (extra); Swim; Eat 1; Eat 2; Attack 1 (bite); Yawn.
  - Export: Sleep; Sit; Snarl (extra).
  - Convert: Injured; Turn left and right.

**Waits on the lead, not counted:** Mating scrape.

**Elsewhere for this species:**
- Dinosaur effects (Missing): Bloody mouth overlay; Bloody claw overlay; Body coat mask.
- Eggs and hatching: Printed egg, `tyrannosaurus` model (To check in game); Natural egg (Ready to import).
- Fossils and amber (Missing): Special piece, Tyrannosaurus tooth; Tyrannosaurus tooth fresh drop.

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Adult model, female and male | The animal. The male is the Ember model | Done | F2.1 | MOD/geo/entity/tyrannosaurus_rex.geo.json and tyrannosaurus_rex_male.geo.json, exported 2026-12-16. REPO dinosaurs/tyrannosaurus/models/tyrannosaurus_adult.bbmodel and tyrannosaurus_adult_ember.bbmodel |
| Baby model | Young animals scale from the adult | Not in Beta | F2.1 | REPO dinosaurs/tyrannosaurus/models/old/tbl/tyrannosaurus_juvenile.tbl exists, not used (D155) |

### Skins and textures: JP set (Rexy female, "Ember" male)

Mod folder: MOD/textures/entity/tyrannosaurus_rex/<gender>/. REPO: dinosaurs/tyrannosaurus/textures/_skins_/<gender>/.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bioluminescence glow mask | Glow-in-the-dark patterns from the glow squid gene (Special Genes) | Missing | F2.20 | None. One mask per species, for all skin sets |
| Female: eyelids (closed eyes) | Sleep and blinks. Other T. rex sets have eyelids | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/female/eyelids.png. Made by an agent; the lead approved the picture |
| Male: eyelids (closed eyes) | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/eyelids.png. Made by an agent; the lead approved the picture |
| Male: teeth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/teeth.png. The skin "Ember" |
| Male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/nostrils.png. The skin "Ember" |
| Male: base | Colour layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/base.png. The skin "Ember" |
| Male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/belly.png. The skin "Ember" |
| Male: back | Colour layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/back.png. The skin "Ember" |
| Male: pattern | Colour layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/pattern.png. The skin "Ember" |
| Male: yellow | Colour layer, male only | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/yellow.png. The skin "Ember" |
| Male: feet | Colour layer, male only | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/feet.png. The skin "Ember" |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/mouth.png. The skin "Ember" |
| Male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/eyes.png. The skin "Ember" |
| Male: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/tyrannosaurus_rex/male/claws.png. The skin "Ember" |
| Female: base | Body colour layer | Done | F2.4 | female/base.png |
| Female: belly | Colour layer | Done | F2.4 | female/belly.png (own edit, differs from REPO) |
| Female: back | Colour layer | Done | F2.4 | female/back.png (own edit) |
| Female: pattern | Colour layer | Done | F2.4 | female/pattern.png (own edit) |
| Female: mouth | Fixed layer | Done | F2.4 | female/mouth.png |
| Female: teeth | Fixed layer | Done | F2.4 | female/teeth.png |
| Female: eyes | Fixed layer | Done | F2.4 | female/eyes.png |
| Female: nostrils | Fixed layer | Done | F2.4 | female/nostrils.png |
| Female: claws | Fixed layer | Done | F2.4 | female/claws.png |
| JW-look set | Skin versions 1.0 JP/TLW, 2.0 JP3, 3.0 JW/FK, 4.0 JWE | Not in Beta | F2.4 | The Beta JW looks are the Gallimimus JW set, the Nublar male Brachiosaurus and the JP male Dilophosaurus |
| Big Eatie set (17 layers) | Named T. rex set with no gender split | Not in Beta | F2.4 | REPO _skins_/old/big_eatie and working PSD |
| Little Eatie set (16 layers) | Named T. rex set with no gender split | Not in Beta | F2.4 | REPO _skins_/old/little_eatie and working PSD |

### Animations

- **Source:** the artist's files of 2026-12-16 and 2026-12-25 (REPO 1f9e098), dinosaurs/tyrannosaurus/models/tyrannosaurus_adult.bbmodel (female) and tyrannosaurus_adult_ember.bbmodel (male), exported from Blockbench.
- **Mod clip files:** MOD/animations/entity/tyrannosaurus_rex.animation.json and tyrannosaurus_rex_male.animation.json, 35 clips each. The rows name every clip with its length. "Plays today" names when the game uses it; "No use yet" waits for F2.12 or F2.21.
- **REPO clip file ("rex file"), older:** dinosaurs/tyrannosaurus/animations/blockbench/rex.animations.json.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Call 2 | Second call | To check in game | F2.12 | `call_2` (2.88 s). New 2026-12-16. No use yet |
| Roar 3 | Threat variety | Missing | F2.12 | None |
| Guard nest | Adult guards the nest and young | Missing | F2.12 | None |
| Hatch | Young comes out of the egg | Missing | F2.12 | None |
| Yawn | Yawn effect needs the motion | To check in game | F2.12 | `yawn` (4.6 s). New 2026-12-25. Plays today: now and then while it stands |
| Sneeze | Sneeze effect needs the motion | To check in game | F2.12 | `sneeze` (4.71 s). New 2026-12-16; the male has a newer one of 2026-12-27. Plays today: now and then while it stands |
| Startled (extra) | Stand-or-flee reaction. T. rex card extra, wanted for every species | Missing | F2.12 | None in the mod or the rex file |
| Limp | Low-health walk. Replaces the walk below 30 % health, a config value | Placeholder | F2.12 | Stand-in: the Injured clip. Each species needs a new limp clip |
| Swim | Water | To check in game | F2.12 | `swim` (6 s). Not changed: 14 of 35 bones not in the model. Plays today: in water |
| Eat 2 | Hunger, variety | To check in game | F2.12 | `eat2` (3.88 s; `eat_run` in the artist's file). Not changed: 13 bones only. Check that the body moves; the male has a newer one of 2026-12-27. Plays today: eating, at random with Eat 1 |
| Attack 1 (bite) | Attack | To check in game | F2.12 | `attack1` (1 s; `attack_1`). 12 bones, 8 not in the model. Plays today: attack, at random with Attack 2 |
| Call | Warn or gather the pair | To check in game | F2.12 | `call` (2.71 s). New 2026-12-16; the male has a newer one of 2026-12-27. Plays today: the leader calls before a journey |
| Roar 2 (warning) | Warning before attack | To check in game | F2.12 | `roar_2` (3.92 s). New 2026-12-16. F2.21 uses it |
| Sleep | Sleep need | Needs export | F2.12 | Rex file `sleeping` (bones match). Old: tyrannosaurus_adult_sleeping.dca |
| Sit | Short sit in the idle pool. Release 1: tame stay (R04) | Needs export | F2.12 | Rex file `resting/sit` (bones match) |
| Stalk (extra) | Slow hunting approach | To check in game | F2.12 | `stalk` (4.16 s). New version 2026-12-26. No use yet |
| Snarl (extra) | Short warning | Needs export | F2.12 | Rex file `snarl` (3 bones) |
| Attack 2 | Attack | To check in game | F2.12 | `attack2` (2.89 s; `attack_2`). New version 2026-12-25; the male has a newer one of 2026-12-27. Plays today: attack, at random with Attack 1 |
| Injured | Low health | Needs conversion | F2.12 | Rex file `injured`: 36 of 75 bones match. Old: tyrannosaurus_adult_injured.dca |
| Turn left and right | Not used: no dinosaur turns on the spot (lead, 2026-12-27) | Not needed | F2.12 | `turn_left`, `turn_right` hold one body pose with no leg steps. 9 of their 19 bones are not in the model. No use yet |
| Walk | Moving | To check in game | F2.12 | `move.walk` (1.67 s; `walk`). New version 2026-12-26: the feet no longer go into the ground. Plays today: walking |
| Run | Chase and flee | To check in game | F2.12 | `run` (1.25 s). New version 2026-12-25; the male has a newer one of 2026-12-27. Plays today: running |
| Drink | Thirst | To check in game | F2.12 | `drink` (10 s). New version 2026-12-16; the male has a newer one of 2026-12-27. Plays today: drinking |
| Eat 1 | Hunger, carcass | To check in game | F2.12 | `eat1` (7.5 s; was 4.21 s). New version 2026-12-26. Plays today: eating |
| Roar 1 (long roar) | Fights over rank and rare moments | To check in game | F2.12 | `roar` (12.06 s; `roar_1`). New version 2026-12-16, was 7.5 s; the male has a newer one of 2026-12-25. No use yet |
| Rest (lie down) | Rest need | To check in game | F2.12 | `rest` (3.96 s; `rest_get_in`). New version 2026-12-26. Plays today: lying down |
| Rest idle | Lying idle | To check in game | F2.12 | `restidle` (`idle_rest`). New version 2026-12-26: formulas move it as it breathes, was 4.54 s of keys. Plays today: resting |
| Get up | Stand after rest or sleep | To check in game | F2.12 | `getup` (3.38 s; `rest_getup`). New version 2026-12-26. Plays today: getting up |
| Idle | Standing idle | To check in game | F2.12 | `misc.idle` (3.54 s; `idle`). New version 2026-12-16, 6 bones, small sway. Plays today: standing |
| Look left and right | Detection | To check in game | F2.12 | `lookleft`, `lookright` (2.5 s each, head and neck). `lookright` is a new version of 2026-12-16. Plays today: now and then while it stands |
| Sniff air | Detection | To check in game | F2.12 | `sniffair` (6 s). The male has a new version of 2026-12-27. Plays today: now and then while it stands |
| Sniff ground | Detection and idle. Scent trails are not in Beta | Done | F2.12 | `sniffground` (7.58 s). Plays today: now and then while it stands |
| Shake head | Idle | To check in game | F2.12 | `shakehead` (3.33 s; `shake_head`). New version 2026-12-25; the male has a newer one of 2026-12-27. Plays today: now and then while it stands |
| Flinch | Hit reaction | Done | F2.12 | `flinch` (1.42 s). Plays today: when hit |
| Death | Death and carcass | To check in game | F2.12 | `dead` (0.96 s). New version 2026-12-16. Plays today: death. `deadpose` is the still end pose, with no use yet |
| Mating scrape | A pair ready to breed scrapes the ground with the feet, before mating | Missing, only if the lead schedules it | F2.12 | None. The `scratch` clip is a body scratch, not a ground scrape. Motion reference: research_notes/Animation clip references/library/proposal-nest_scrape.md |
| Lay eggs (nesting) | Female lays eggs | To check in game | F2.12 | `nesting` (2.5 s). New version 2026-12-16. No use yet |
| Jump and fall (extra) | Jump gene | Done | F2.12 | `jump/fall` (4 s). No use yet |
| Shake body, scratch, speak (extra) | Idle variety | To check in game | F2.12 | `shakebody` (2.5 s), `scratch` (5.63 s; the male has the 6.67 s one), `scratch_2` (4.58 s), `speak` (2.96 s), all new versions of 2026-12-26 and 2026-12-27, and `snort` (1.5 s, new 2026-12-29). Plays today: now and then while it stands, but `speak` has no use yet |
| Tranquilised | Guns are blocked | Blocked (D08) | F4.7 | Rex file `tranqed` |

### Sounds

- **Mod folder:** MOD/sounds/entity/tyrannosaurus_rex/.
- **REPO sounds are copies:** all 37 REPO T. rex sounds have the same bytes as REPO dinosaurs/distortus_rex/sounds/. A copied file counts as missing. These rows stay Placeholders until the artist names the real T. rex folder (Q1, D91).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Contact call | Warn or gather the pair | Missing | F2.15 | No call file in REPO |
| Nest call | Adults at the nest | Missing | F2.15 | None |
| Mating call | Pair before mating | Missing | F2.15 | None |
| Hatchling sounds | Young animals have their own voice, not a higher-pitched adult voice | Missing | F2.15 | None |
| Drink | Thirst | Missing | F2.15 | None |
| Sleep (snore or slow breath) | Sleep | Missing | F2.15 | None |
| Footsteps (heavy) | Walking and running | Missing | F2.15 | None |
| Yawn | Yawn effect, own sound per species | Missing | F2.15 | None |
| Sneeze | Sneeze effect, own sound per species | Missing | F2.15 | None |
| Snort | Snort effect, own sound per species | Missing | F2.15 | None |
| Roar (10 files) | Threat display | Placeholder | F2.15 | vocals/roar/roar_1..10.ogg: byte copy of distortus_rex |
| Growl (10 files) | Warning before attack | Placeholder | F2.15 | vocals/growl/growl_1..10.ogg: byte copy of distortus_rex |
| Attack snarl (3 files) | Attack | Placeholder | F2.15 | attack/snarl/: byte copy of distortus_rex |
| Bite hit (3 files) | Bite lands | Placeholder | F2.15 | attack/bite/: byte copy of distortus_rex |
| Breath (5 files) | Idle ambient | Placeholder | F2.15 | ambient/breath_1..5.ogg: byte copy of distortus_rex |
| Walk breath | Breathing while walking, every few strides | Missing | F2.15 | None. Plays on clip move.walk |
| Run breath | Hard breathing while running | Missing | F2.15 | None. Plays on clip run |
| Attack breath | Sharp breath in an attack | Missing | F2.15 | None. Plays on clip attack1 |
| Idle growl | Low growl at rest, now and then | Missing | F2.15 | None |
| Walk growl | Low growl while walking, now and then | Missing | F2.15 | None. Plays on clip move.walk |
| Eat growl | Growl over food | Missing | F2.15 | None. Plays on clips eat1, eat2 |
| Hurt (3 files) | Hit reaction | Placeholder | F2.15 | hurt/: byte copy of distortus_rex. Mod hurt_1 (60 KB) differs from REPO hurt_1 (172 KB) |
| Death (3 files) | Death | Placeholder | F2.15 | death/: byte copy of distortus_rex |
| Eat (flesh rip, crunch) | Eating a carcass | Ready to import | F2.15 | REPO dinosaurs/_common/sounds/flesh_rip_1.ogg, flesh_crunch_medium_1, 2. One set for all carnivores |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Raw meat | Drop from a dead animal | Done | F2.1 | MOD/textures/item/meat/tyrannosaurus_rex_raw.png, from REPO sprites/meat/tyrannosaurus/ |
| Cooked meat | Cooked drop | Done | F2.1 | MOD/textures/item/meat/tyrannosaurus_rex_cooked.png, from REPO sprites/meat/tyrannosaurus/ |
| DNA species icon (test tube, syringe, egg) | Egg and tube show the species | Done | F1.3 | MOD/textures/item/dino_overlay/ (T. rex file) |

**Changed since last review:** Sleep is in Beta, so both genders need eyelids. Each species needs its own limp clip, below 30 % health. Startled is wanted for every species. JW-look, Big Eatie and Little Eatie sets are not in Beta.

---

## Velociraptor

The pack hunter. It calls to its pack, screeches before it attacks and pounces on prey.
Milestone: Dinosaurs.

**To make (24)**

- Skins, Nublar set (1): Bioluminescence glow mask.
- Skins, crest and quill variants (2): Nublar male with arm quills: arm-quill layer; Sorna male with arm quills: arm-quill layer.
- Animations: Sorna model (JP3) (7): Call 2, Call 3, Idle 1, Idle 2, Limp, Rest idle, Get up.
- Animations (7): Call 2; Call 3; Limp; Guard nest; Hatch; Idle 1 (placeholder); Threat display (screech) (placeholder).
- Sounds (6): Footsteps; Yawn; Sneeze; Nest call; Mating call; Hatchling sounds.
- Sprites (1): DNA species icon (test tube, syringe, egg).

**To import (12)**

- Sounds (12): Call (2 files); Screech (4 files) and hiss; Growl; Attack snarl and bite (4 files); Pounce charge (3 files); Laugh (2 files); Hurt (2 files); Death (4 files); Exhale and snort (4 files); Snore; Drink (2 files); Eat (flesh rip, crunch).

**To fix (66)**

- Models (1):
  - Check in game: Sorna adult model (JP3 look).
- Skins, Nublar set (2):
  - Check in game: Male: eyelids; Female: eyelids.
- Skins, crest and quill variants (5):
  - Check in game: Nublar female with Sorna crest: crest layer; Nublar male with Sorna crest: crest layer; Nublar male with quills: quill layer; Sorna female with Nublar crest: crest layer; Sorna male with Nublar crest: crest layer.
- Skins, Sorna set (JP3) (22):
  - Check in game: Female: claws, mouth, base, belly, stripes, eye sockets, feet, eyes, eyelids, nostrils; Male: base, belly, red, stripe, eye sockets, quills, claws, mouth, eyes, eyelids, blue, nostrils.
- Skins, sets on the other model (D809) (4):
  - Check in game: Nublar female on the Sorna model, Nublar male on the Sorna model, Sorna female on the Nublar model, Sorna male on the Nublar model.
- Animations: Sorna model (JP3) (16):
  - Check in game: Walk, Run, Jump, Drink, Eat, Attack 2 (claw strikes), Call, Sleep, Sniff air, Sniff ground, Look left and right, Head shake, Swim, Attack (bite), Death.
  - Other: Sit (convert).
- Animations (16):
  - Check in game: Idle 2; Yawn; Run; Scratch, speak (extra); Sniff air; Death; Sniff ground; Turn left and right; Drink; Pounce; Call; Sleep; Look left and right; Lay eggs (nesting).
  - Convert: Sit; Get up (wake up).

**Waits on the lead, not counted:** Crouch-then-leap.

**Elsewhere for this species:**
- Dinosaur effects (Missing): Bloody mouth overlay; Bloody claw overlay; Body coat mask.
- Eggs and hatching: Printed egg, `velociraptor` model (To check in game); Natural egg (Ready to import).
- Fossils and amber: Skull (Ready to import); Generic pelvis (Placeholder: T. rex pelvis art); Special piece, Velociraptor toe claw (Missing); Velociraptor toe claw fresh drop (Missing).
- Guns (blocked, list only): Tranquilised clip for Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus (Missing).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Sorna adult model (JP3 look) | The Sorna set uses its own JP3 model | To check in game | F2.4 | MOD/geckolib/models/entity/velociraptor_sorna.geo.json, exported from REPO models/velociraptor_adult_JP3.bbmodel |
| Nublar adult model (JP and TLW look) | The animal | Done | F2.1 | MOD/geo/entity/velociraptor.geo.json. REPO models/velociraptor_adult_jptlw.bbmodel. For the artist: the cube teethUpperRight1 of that file reads snout skin (texture offset 98, 108); its teeth are painted at 88, 108. The mod has the fix |
| Infant model | Young animals scale from the adult | Not in Beta | F2.1 | REPO models/tbl/velociraptor_infant_novel.tbl |

### Skins and textures: Nublar set

Mod folder: MOD/textures/entity/velociraptor/<gender>/. The renderer draws every layer.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bioluminescence glow mask | Glow-in-the-dark patterns from the glow squid gene (Special Genes) | Missing | F2.20 | None. One mask per species, for all skin sets |
| Male: eyelids | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/male/eyelids.png. Made by an agent; the lead approved the picture |
| Female: eyelids | Fixed layer, sleep and blinks | To check in game | F2.4 | MOD/textures/entity/velociraptor/female/eyelids.png. Made by an agent; the lead approved the picture |
| Female: base layer | Body colour layer | Done | F1.5b | female/base.png, the whole skin |
| Female: belly, and hands and feet | Colour layers | Done | F1.5b | female/belly.png, feet.png. Cut from the skin (D935) |
| Female: back | Colour layer, female only | Done | F1.5b | female/back.png. Cut from the skin (D935) |
| Female: stripes and face mask | Colour layers | Done | F1.5b | female/stripes.png, head.png. Cut from the skin (D935) |
| Female: mouth and nostrils | Fixed layers | Done | F1.5b | female/mouth.png, nostrils.png. Cut from the skin (D935) |
| Female: claws | Fixed layer | Done | F1.5b | female/claws.png. Cut from the skin (D935) |
| Female: eyes | Fixed layer | Done | F1.5b | female/eyes.png. Cut from the skin (D935) |
| Male: base layer | Body colour layer | Done | F1.5b | male/base.png, the whole skin |
| Male: belly, gold band, and hands and feet | Colour layers | Done | F1.5b | male/belly.png, yellow.png, feet.png. Cut from the skin (D935) |
| Male: face mask | Colour layer | Done | F1.5b | male/head.png. Cut from the skin (D935) |
| Male: stripes | Colour layer | Done | F1.5b | male/stripes.png. Cut from the skin (D935) |
| Male: mouth and nostrils | Fixed layers | Done | F1.5b | male/mouth.png, nostrils.png. Cut from the skin (D935) |
| Male: claws | Fixed layer | Done | F1.5b | male/claws.png. Cut from the skin (D935) |
| Male: eyes | Fixed layer | Done | F1.5b | male/eyes.png. Cut from the skin (D935) |
| Named raptors Blue, Charlie, Delta, Echo | Film characters | Not in Beta | F2.4 | REPO textures/_skins/raptor_squad |
| JW-look set | Skin versions 1.0 JP/TLW, 2.0 JP3, 3.0 JW/FK, 4.0 JWE | Not in Beta | F2.4 | The Beta JW looks are the Gallimimus JW set, the Nublar male Brachiosaurus and the JP male Dilophosaurus |

### Skins and textures: crest and quill variants

- **In Beta:** the crest variants and both quill variants. Reference: Velociraptor.docx.
- **One layer each:** each variant is the base set plus one layer (Q7).
- **Male only:** "with quills" and "with arm quills" have no female row.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Nublar male with arm quills: arm-quill layer | Arm-quill variant | Missing | F2.4 | The artist paints the cubes `quills14` to `quills17`. Until then the game does not draw or offer arm quills |
| Sorna male with arm quills: arm-quill layer | Arm-quill variant | Missing | F2.4 | As for the Nublar male |
| Nublar female with Sorna crest: crest layer | Crest variant | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/on_velociraptor/female/crest.png. Made by an agent; the lead approved the picture |
| Nublar male with Sorna crest: crest layer | Crest variant | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/on_velociraptor/male/crest.png. Made by an agent; the lead approved the picture |
| Nublar male with quills: quill layer | Quill variant | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/on_velociraptor/male/quills.png, the head quills. Made by an agent; the lead approved the picture |
| Sorna female with Nublar crest: crest layer | Crest variant | To check in game | F2.4 | MOD/textures/entity/velociraptor/on_velociraptor_sorna/female/crest.png. Made by an agent; the lead approved the picture |
| Sorna male with Nublar crest: crest layer | Crest variant | To check in game | F2.4 | MOD/textures/entity/velociraptor/on_velociraptor_sorna/male/crest.png. Made by an agent; the lead approved the picture |

### Skins and textures: Sorna set (JP3)

Mod folder: MOD/textures/entity/velociraptor/sorna/. The layer files of the REPO fit only an older model, so the layers come from the artist’s finished skin of the JP3 model.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Female: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/shared/claws.png, one file for both genders. Cut by code from the artist’s skin, texel for texel |
| Female: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/shared/mouth.png, one file for both genders. Cut by code from the artist’s skin, texel for texel |
| Female: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/base.png. Cut by code from the artist’s skin, texel for texel |
| Female: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/belly.png. Cut by code from the artist’s skin, texel for texel |
| Female: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/stripes.png. Cut by code from the artist’s skin, texel for texel |
| Female: eye sockets | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/eyesockets.png. Cut by code from the artist’s skin, texel for texel |
| Female: feet | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/feet.png. Cut by code from the artist’s skin, texel for texel |
| Female: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/eyes.png. Cut by code from the artist’s skin, texel for texel |
| Female: eyelids | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/eyelids.png. Made by an agent; the lead approved the picture |
| Male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/base.png. Cut by code from the artist’s skin, texel for texel |
| Male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/belly.png. Cut by code from the artist’s skin, texel for texel |
| Male: red | Colour layer, male only | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/red.png. Cut by code from the artist’s skin, texel for texel |
| Male: stripe | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/stripes.png. Cut by code from the artist’s skin, texel for texel |
| Male: eye sockets | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/eyesockets.png. Cut by code from the artist’s skin, texel for texel |
| Male: quills | Male only | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/quills.png. Cut by code from the artist’s skin, texel for texel |
| Male: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/shared/claws.png, one file for both genders. Cut by code from the artist’s skin, texel for texel |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/shared/mouth.png, one file for both genders. Cut by code from the artist’s skin, texel for texel |
| Male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/eyes.png. Cut by code from the artist’s skin, texel for texel |
| Male: eyelids | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/eyelids.png. Made by an agent; the lead approved the picture |
| Female: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/female/nostrils.png. Cut by code from the artist’s skin, texel for texel |
| Male: blue | Colour layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/blue.png. Cut by code from the artist’s skin, texel for texel |
| Male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/male/nostrils.png. Cut by code from the artist’s skin, texel for texel |

### Skins and textures: sets on the other model (D809)

The agent makes each one with the F2.4 mapping tool: the set's body layers moved onto the other model, with that model's own eyes, mouth, nostrils and claws in the set's colours. The artist accepts it.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Nublar female on the Sorna model | Nublar female look on the Sorna (JP3) model | To check in game | F2.4 | MOD/textures/entity/velociraptor/on_velociraptor_sorna/female/. Made by an agent; the lead approved the pictures, the artist accepts it |
| Nublar male on the Sorna model | Nublar male look on the Sorna (JP3) model | To check in game | F2.4 | MOD/textures/entity/velociraptor/on_velociraptor_sorna/male/. Made by an agent; the lead approved the pictures, the artist accepts it |
| Sorna female on the Nublar model | Sorna female look on the Nublar (JP/TLW) model | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/on_velociraptor/female/. Made by an agent; the lead approved the pictures, the artist accepts it |
| Sorna male on the Nublar model | Sorna male look on the Nublar (JP/TLW) model | To check in game | F2.4 | MOD/textures/entity/velociraptor/sorna/on_velociraptor/male/. Made by an agent; the lead approved the pictures, the artist accepts it |

### Animations

- **Mod clip file:** MOD/animations/entity/velociraptor.animation.json.
- **REPO Nublar Blockbench file ("jptlw file"):** models/velociraptor_adult_jptlw.bbmodel. The mod has its clips of 2026-12-25.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Call 2 | Second call | Missing | F2.12 | None |
| Call 3 | Third call | Missing | F2.12 | None |
| Idle 2 | Standing idle | To check in game | F2.12 | `idle2` (7 s). New 2026-12-29. Plays today: now and then while it stands |
| Limp | Low-health walk. Replaces the walk below 30 % health, a config value | Missing | F2.12 | None. Each species needs a new limp clip |
| Injured or flinch | Hit reaction | Done | F2.12 | `flinch` (1.42 s). Plays today: when hit |
| Guard nest | Adult guards nest and young | Missing | F2.12 | None |
| Hatch | Young comes out of the egg | Missing | F2.12 | None |
| Yawn | Yawn effect needs the motion | To check in game | F2.12 | `yawn` (2.7 s; `yawn_new`). New version 2026-12-29. Plays today: now and then while it stands |
| Shake body (extra) | Idle variety. T. rex card extra, wanted for every species | Done | F2.12 | `shakebody` (1.92 s). Plays today: now and then while it stands |
| Idle 1 | Standing idle | Placeholder | F2.12 | Stand-in: `misc.idle` is a copy of the `startled` clip. The artist's file has no idle clip |
| Threat display (screech) | Warning before attack. Needs its own clip, apart from the pack call | Placeholder | F2.12 | Stand-in: `roar`, the pack call clip |
| Attack 2 (claw strikes) | Attack | Done | F2.12 | `attack2` (1.71 s). Plays today: attack. `left_claw_down` and `right_claw_down` (1 bone each) have no use yet |
| Scratch, speak (extra) | Idle variety | To check in game | F2.12 | `scratch` (new version 2026-12-29). Plays today: now and then while it stands. `speak` (2.96 s), `speak_2`. Head tilt, peek to both sides and claw tap: `head_tilt`, `peek_left`, `peek_right`, `claw_tap`, new 2026-12-29, plays today: now and then while it stands |
| Swim | Water | Done | F2.12 | `swim` (4 s) |
| Attack (bite) | Attack | Done | F2.12 | `attack1` (1.5 s) |
| Death | Death | To check in game | F2.12 | `dead` (1.75 s). New version 2026-12-29 |
| Sniff ground | Detection and idle. Scent trails are not in Beta | To check in game | F2.12 | `sniffground` (4.4 s, was 5.5 s). New version 2026-12-29. Plays today: now and then while it stands |
| Turn left and right | Not used: no dinosaur turns on the spot (lead, 2026-12-27) | Not needed | F2.12 | `turn_left`, `turn_right` (one pose each). New version 2026-12-29. No use yet |
| Sit | Sit in the idle pool. Release 1: tame stay (R04) | Needs conversion | F2.12 | REPO animations/nublar/velociraptor_adult_nublar_sitting.dca |
| Get up (wake up) | Stand after sleep | Needs conversion | F2.12 | REPO animations/nublar/velociraptor_adult_nublar_wakingUp.dca |
| Walk | Moving | Done | F2.12 | `move.walk` |
| Run | Chase, pack hunt, flee | To check in game | F2.12 | `run`. New version 2026-12-25. Plays today: running |
| Drink | Thirst | To check in game | F2.12 | `drink` (6.58 s). New version 2026-12-29 |
| Eat | Hunger | Done | F2.12 | `eat1` |
| Crouch-then-leap | A crouch before the leap. In Beta, raptors leap with the `pounce` clip | Missing, only if the lead schedules it | F2.12 | None |
| Pounce | Pack hunt pounce | To check in game | F2.12 | `pounce`. New version 2026-12-29 |
| Call | Pack call | To check in game | F2.12 | `roar` (2.75 s; `call`). New version 2026-12-29. It is also the stand-in for the threat screech. `bark_signal` (0.9 s) is new and has no use yet |
| Sleep | Sleep need | To check in game | F2.12 | `sleep`. New version 2026-12-29 |
| Rest and rest idle | Rest need | Done | F2.12 | `rest`, `restidle`. The artist's file has no `restidle`: the mod keeps its own, the last pose of `rest` |
| Jump | Jump gene | Done | F2.12 | `jump/fall` |
| Sniff air | Detection | To check in game | F2.12 | `sniffair`, `sniffair_2` (3.8 s, new 2026-12-25). Plays today: now and then while it stands |
| Look left and right | Detection | To check in game | F2.12 | `lookleft`, `lookright` (2.2 s; `look_left_2`, `look_right_2`), `lookaround` (4.6 s; `lookaround_new`). New 2026-12-29. Plays today: now and then while it stands. `lookleft_hold` and `lookright_hold` hold the head to a side and have no use yet |
| Head shake | Idle | Done | F2.12 | `shakehead`, `headshake` |
| Lay eggs (nesting) | Female lays eggs | To check in game | F2.12 | `nesting`. New version 2026-12-29 |
| Sneeze | Sneeze effect | Done | F2.12 | `sneeze` |
| Startled (extra) | Stand-or-flee reaction | Done | F2.12 | `startled` |

### Animations: Sorna model (JP3)

- **Clip list:** the Sorna set uses its own JP3 model and the Sorna clip list. The list is the Nublar list plus head shake, 21 clips.
- **In the mod:** 32 clips, exported from REPO models/velociraptor_adult_JP3.bbmodel under the clip names of the game. Broken numbers in four clips are repaired (`docs/superpowers/handoffs/2026-12-24-f2.4-sorna-clip-faults.md`).
- **Without an idle clip** the animal stands still between its actions.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Call 2 | Second call | Missing | F2.12 | None in the JP3 file |
| Call 3 | Third call | Missing | F2.12 | None |
| Idle 1 | Standing idle | Missing | F2.12 | None |
| Idle 2 | Standing idle | Missing | F2.12 | None |
| Limp | Low-health walk. Replaces the walk below 30 % health, a config value | Missing | F2.12 | None |
| Rest idle | Lies still between rest and get up | Missing | F2.12 | None in the JP3 file. The animal holds the last picture of lying down |
| Get up | Stands up after a rest | Missing | F2.12 | None in the JP3 file |
| Walk | Moving | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `move.walk` |
| Run | Chase, pack hunt, flee | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `run` |
| Jump | Jump gene | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `jump/fall` |
| Drink | Thirst | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `drink` |
| Eat | Hunger | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `eat1` |
| Attack 2 (claw strikes) | Attack | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `attack2` |
| Call | Pack call | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `speak` |
| Sleep | Sleep need | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `sleep` |
| Sniff air | Detection | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `sniffair` |
| Sniff ground | Detection and idle. Scent trails are not in Beta | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `sniffground` |
| Look left and right | Detection | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `lookleft`, `lookright`, `lookaround` |
| Head shake | Idle. Only the Sorna list has it | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `shakehead`, `headshake` |
| Swim | Water | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `swim` |
| Attack (bite) | Attack | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `attack1` |
| Death | Death | To check in game | F2.12 | MOD/geckolib/animations/entity/velociraptor_sorna.animation.json, `dead` |
| Sit | Sit in the idle pool. Release 1: tame stay (R04) | Needs conversion | F2.12 | REPO animations/sorna/velociraptor_adult_sorna_sitting.dca. The JP3 file `rest` can possibly serve: artist to check |

### Sounds

- **Mod:** none of these is in the mod. Today the threat display plays the T. rex roar for every species.
- **REPO folder:** dinosaurs/velociraptor/sounds/ (30 files, all raptor-only).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Footsteps | Walking and running | Missing | F2.15 | None |
| Yawn | Yawn effect, own sound per species | Missing | F2.15 | None |
| Sneeze | Sneeze effect, own sound per species | Missing | F2.15 | None |
| Nest call | Adults at the nest | Missing | F2.15 | None |
| Mating call | Pair before mating | Missing | F2.15 | None |
| Hatchling sounds | Young animals have their own voice, not a higher-pitched adult voice | Missing | F2.15 | None |
| Call (2 files) | Pack contact call | Ready to import | F2.15 | call_1, 2.ogg |
| Screech (4 files) and hiss | Threat display. Its own sounds, apart from the pack call | Ready to import | F2.15 | screech_1..4.ogg, hiss_1.ogg |
| Growl | Warning | Ready to import | F2.15 | growl_1.ogg |
| Attack snarl and bite (4 files) | Attack | Ready to import | F2.15 | attack_snarl_1.ogg, bite_1..3.ogg |
| Pounce charge (3 files) | Pounce | Ready to import | F2.15 | charge_breath_1, 2.ogg, charge_prepare_1.ogg |
| Laugh (2 files) | Pack social call | Ready to import | F2.15 | laugh_1, 2.ogg |
| Hurt (2 files) | Hit reaction | Ready to import | F2.15 | hurt_1, 2.ogg |
| Death (4 files) | Death | Ready to import | F2.15 | death_1..4.ogg |
| Exhale and snort (4 files) | Idle ambient and the snort effect | Ready to import | F2.15 | exhale_1, 2.ogg, snort_1, 2.ogg |
| Snore | Sleep | Ready to import | F2.15 | snore_1.ogg |
| Drink (2 files) | Thirst | Ready to import | F2.15 | swallow_water_1, 2.ogg |
| Eat (flesh rip, crunch) | Hunger | Ready to import | F2.15 | REPO dinosaurs/_common/sounds/. One set for all carnivores |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| DNA species icon (test tube, syringe, egg) | A small head of the animal on its DNA test tube, dinosaur embryo syringe and egg | Missing | F1.3 | None in the mod or REPO dna_icons. Same style as the T. rex, Triceratops and Brachiosaurus icons in REPO sprites/dna_icons: 16 × 16, the head in the lower right corner |
| Raw meat | Drop | Done | F2.1 | MOD/textures/item/meat/velociraptor_raw.png, from REPO sprites/meat/velociraptor/ |
| Cooked meat | Cooked drop | Done | F2.1 | MOD/textures/item/meat/velociraptor_cooked.png, from REPO sprites/meat/velociraptor/ |

**Changed since last review:** The Nublar model has the artist's new clips of 2026-12-17, with a flinch, a second attack and a ground sniff. The Sorna set uses its own JP3 model and clip list. Crest and quill variants are in Beta. The threat screech needs its own clip and sounds. Raptors leap with `pounce`. Named raptors and JW-look set are not in Beta.

---
## Dilophosaurus

The frilled carnivore. It opens its frill and hoots before it attacks, and it spits.
Milestone: Dinosaurs.

**To make (20)**

- Skins, JP set (1): Bioluminescence glow mask.
- Animations (6): Idle 2; Limp; Turn left and right; Guard nest; Hatch; Startled (extra).
- Sounds (11): Bite; Spit launch and spit hit; Drink; Sleep breath; Footsteps; Yawn; Sneeze; Snort; Nest call; Mating call; Hatchling sounds.
- Effects (2): Spit projectile blob; Spit splash on hit.

**To import (8)**

- Sounds (7): Call (13 files); Hoot (10 files); Roar (3 files); Grunt; Hurt (2 files); Death (2 files); Eat (flesh rip, crunch).
- Effects (1): Spit particle.

**To fix (48)**

- Skins, JP set (15):
  - Check in game: Male: base, back, belly, pattern, red, frills, frills red, eyes, claws, frill open look, mouth, teeth, nostrils, eyelids; Female: eyelids.
- Skins, JPTG set (JP3/Sorna group) (14):
  - Check in game: JPTG: nostrils, base, back, belly, pattern, white outline, frills, frills green, mouth, teeth, eyes, claws, frills red, eyelids.
- Animations (18):
  - Check in game: Get up; Jump; Curious; Yawn; Sneeze; Shake body (extra); Sleep; Rest idle; Idle 1; Fold frill; Sit (rest); Flinch; Sniff air; Sniff ground; Head shake.
  - Convert: Threat display (intimidate, open frill); Roar (older); Roar (young).
- Sprites (1): DNA species icon (test tube, syringe, egg) (check in game).

**Waits on the lead, not counted:** Mating scrape.

**Elsewhere for this species:**

- Bloody mouth overlay: Dilophosaurus (Missing, Dinosaur effects)
- Bloody claw overlay: Dilophosaurus (Missing, Dinosaur effects)
- Body coat mask: Dilophosaurus (Missing, Dinosaur effects)
- Printed egg: `velociraptor` model (To check in game, Eggs and hatching)
- Natural egg: Dilophosaurus (Missing, Eggs and hatching)
- Skull: Dilophosaurus (Ready to import, Fossils and amber)
- Generic pelvis (Placeholder: T. rex pelvis art, Fossils and amber)
- Tranquilised clip: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus (Missing, Guns (blocked, list only))

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Adult model | The animal | Done | F2.1 | MOD/geo/entity/dilophosaurus.geo.json. REPO models/Dilophosaurus.bbmodel |

### Skins and textures: JP set

Mod folder: MOD/textures/entity/dilophosaurus/<gender>/. The female has the JP skin, the male the JWD skin. There is no set of its own for the JWD look.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bioluminescence glow mask | Glow-in-the-dark patterns from the glow squid gene (Special Genes) | Missing | F2.20 | None. One mask per species. All skin sets of the species use it |
| Male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/base.png. Cut by code from the artist’s JWD skin |
| Male: back | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/back.png. Cut by code from the artist’s JWD skin |
| Male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/belly.png. Cut by code from the artist’s JWD skin |
| Male: pattern | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/pattern.png. Cut by code from the artist’s JWD skin |
| Male: red | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/red.png. Cut by code from the artist’s JWD skin |
| Male: frills | Frill layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/frills.png. Cut by code from the artist’s JWD skin |
| Male: frills red | Frill colour | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/frillsred.png. Cut by code from the artist’s JWD skin |
| Male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/eyes.png. Cut by code from the artist’s JWD skin |
| Male: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/claws.png. Cut by code from the artist’s JWD skin |
| Male: frill open look | Threat display | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/dilophosaurus_frill_open.png. Cut by code from the artist’s JWD skin |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/mouth.png. Cut by code from the artist’s JWD skin |
| Male: teeth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/teeth.png. Cut by code from the artist’s JWD skin |
| Male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/nostrils.png. Cut by code from the artist’s JWD skin |
| Female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/female/eyelids.png. Made by an agent; the lead approved the picture |
| Male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/male/eyelids.png. Made by an agent; the lead approved the picture |
| Male: white outline | Colour layer | No art needed | F2.4 | The JWD skin has no such layer |
| Male: frills green | Frill colour | No art needed | F2.4 | The JWD skin has no such layer |
| Male: frills white | Frill colour | No art needed | F2.4 | The JWD skin has no such layer |
| Female: base | Body colour layer | Done | F2.4 | female/base.png |
| Female: back | Colour layer | Done | F2.4 | female/back.png |
| Female: belly | Colour layer | Done | F2.4 | female/belly.png |
| Female: pattern | Colour layer | Done | F2.4 | female/pattern.png |
| Female: red | Colour layer | Done | F2.4 | female/red.png |
| Female: white outline | Colour layer | Done | F2.4 | female/whiteoutline.png |
| Female: frills | Frill layer | Done | F2.4 | female/frills.png |
| Female: frills green | Frill colour | Done | F2.4 | female/frillsgreen.png |
| Female: frills white | Frill colour | Done | F2.4 | female/frillswhite.png |
| Female: frills red | Frill colour | Done | F2.4 | female/frillsred.png |
| Female: mouth | Fixed layer | Done | F2.4 | female/mouth.png |
| Female: teeth | Fixed layer | Done | F2.4 | female/teeth.png |
| Female: eyes | Fixed layer | Done | F2.4 | female/eyes.png |
| Female: nostrils | Fixed layer | Done | F2.4 | female/nostrils.png |
| Female: claws | Fixed layer | Done | F2.4 | female/claws.png |
| Female: frill open look | Threat display | Done | F2.4 | dilophosaurus_frill_open.png (flattened file) |
| Damage overlays (cuts, scars) | Full-body wound and scar layers, 3 steps each | Not in Beta | F2.16 | REPO textures/_skins/damage. They fit the asset repo's older dilophosaurus_adult model, not the mod's v2 model. Beta wounds are decals (D485) |

### Skins and textures: JPTG set (JP3/Sorna group)

Mod folder: MOD/textures/entity/dilophosaurus/jptg/shared/. The layer files of the REPO fit only an older model, so the layers come from the artist’s finished skin.

- **One body for both genders.** The female is 10 % larger than the male.
- **Male look.** The male draws the same layers at 65 % of the colour strength. He needs no files of his own.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| JPTG: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/nostrils.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: base | JPTG skin for both genders | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/base.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: back | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/back.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/belly.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: pattern | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/pattern.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: white outline | Colour layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/whiteoutline.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: frills | Frill layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/frills.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: frills green | Frill colour | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/frillsgreen.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/mouth.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: teeth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/teeth.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/eyes.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/claws.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: frills red | Frill colour | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/frillsred.png. Cut by code from the artist’s skin, texel for texel |
| JPTG: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/dilophosaurus/jptg/shared/eyelids.png. Made by an agent; the lead approved the picture |
| JPTG male look | The shared layers at 65 % of the female’s colour strength, the frill too | No art needed | F2.4 | Code draws it |

### Animations

Clip file: MOD/animations/entity/dilophosaurus.animation.json. It has the artist's clips of 2026-12-25; the frill keys are based on the folded frill of the mod's model.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Get up | Stand after rest | To check in game | F2.12 | `getup` (2.93 s; `get_up`). New version 2026-12-26. Plays today: getting up |
| Jump | Jump gene | To check in game | F2.12 | `jump/fall` (2 s). New 2026-12-25. No use yet |
| Idle 2 | Standing idle | Missing | F2.12 | None |
| Limp | Low-health walk. It replaces the walk below 30 % health, a config value | Missing | F2.12 | None. Each species needs a new limp clip |
| Curious | Head tilt toward something new | To check in game | F2.12 | `curious` (4.92 s). New 2026-12-25. Plays today: now and then while it stands |
| Turn left and right | Not used: no dinosaur turns on the spot (lead, 2026-12-27) | Not needed | F2.12 | None |
| Guard nest | Adult guards nest and young | Missing | F2.12 | None |
| Hatch | Young comes out of the egg | Missing | F2.12 | None |
| Yawn | Yawn effect needs the motion | To check in game | F2.12 | `yawn` (3 s). New 2026-12-25. Plays today: now and then while it stands |
| Sneeze | Sneeze effect needs the motion | To check in game | F2.12 | `sneeze` (2.24 s, was 1.6 s). New version 2026-12-26. Plays today: now and then while it stands |
| Startled (extra) | Stand-or-flee reaction. Wanted for every species | Missing | F2.12 | None |
| Shake body (extra) | Idle variety. Wanted for every species | To check in game | F2.12 | `shakebody` (1.92 s). New 2026-12-25. Plays today: now and then while it stands |
| Sleep | Sleep need | To check in game | F2.12 | `sleep` (1.92 s). New 2026-12-25. The clip was empty before |
| Rest idle | Lying idle | To check in game | F2.12 | The last pose of `rest` (new 2026-12-25). Plays today: resting |
| Idle 1 | Standing idle | To check in game | F2.12 | `misc.idle` (3.54 s). New 2026-12-25. Plays today: standing |
| Threat display (intimidate, open frill) | Warning before attack: the intimidate clip. If the player stays, the Dilophosaurus spits | Needs conversion | F2.12 | REPO dinosaurs/dilophosaurus/animations/intimidate.dca |
| Fold frill | Close the frill after the display | To check in game | F2.12 | `fold_frill` (3.58 s). New 2026-12-25. No use yet |
| Roar (older) | Roar clip of its own | Needs conversion | F2.12 | REPO animations/roar_older.dca |
| Roar (young) | Roar clip of its own | Needs conversion | F2.12 | REPO animations/roar_young.dca |
| Sit (rest) | Rest need | To check in game | F2.12 | `rest` (2.88 s). New version 2026-12-26. Plays today: lying down |
| Walk | Moving | Done | F2.12 | `move.walk` |
| Run | Chase and flee | Done | F2.12 | `run` |
| Swim | Water | Done | F2.12 | `swim` |
| Drink | Thirst | Done | F2.12 | `drink` |
| Eat | Hunger | Done | F2.12 | `eat1` |
| Attack 1 (bite) | Attack | Done | F2.12 | `attack1` (11 bones) |
| Attack 2 (spit) | Ranged attack | Done | F2.12 | `spit` |
| Call | Warn or gather | Done | F2.12 | `call` |
| Call 2 | Second call | Done | F2.12 | `call2` |
| Speak | Short vocal | Done | F2.12 | `speak`, `speak2` |
| Flinch | Hit reaction | To check in game | F2.12 | `flinch` (0.71 s). New version 2026-12-25. Plays today: when hit |
| Death | Death | Done | F2.12 | `dead` |
| Sniff air | Detection | To check in game | F2.12 | `sniffair`, `sniffair_2` (3.8 s, new 2026-12-25). Plays today: now and then while it stands |
| Sniff ground | Detection and idle. Scent trails are not in Beta | To check in game | F2.12 | `sniffground` (6.29 s). New version 2026-12-25. Plays today: now and then while it stands |
| Look left and right | Detection | Done | F2.12 | `lookleft`, `lookright` (4 bones, head only) |
| Head shake | Idle | To check in game | F2.12 | `head_shake` (2.04 s). New version 2026-12-25. Plays today: now and then while it stands |
| Scratch (extra) | Idle variety | Done | F2.12 | `scratch` |
| Mating scrape | A pair ready to breed scrapes the ground with the feet, before mating | Missing, only if the lead schedules it | F2.12 | None. The `scratch` clip is a body scratch, not a ground scrape. Motion reference: research_notes/Animation clip references/library/proposal-nest_scrape.md |
| Lay eggs (nesting) | Female builds a nest and lays eggs. This species plays an idle clip | No art needed | F2.12 | Uses an idle clip |

### Sounds

None is in the mod. REPO folder: dinosaurs/dilophosaurus/sounds/ (31 files).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bite | Bite attack | Missing | F2.15 | None |
| Spit launch and spit hit | Ranged attack | Missing | F2.15 | None |
| Drink | Thirst | Missing | F2.15 | None |
| Sleep breath | Sleep | Missing | F2.15 | None |
| Footsteps | Walking and running | Missing | F2.15 | None |
| Yawn | Yawn effect, own sound per species | Missing | F2.15 | None |
| Sneeze | Sneeze effect, own sound per species | Missing | F2.15 | None |
| Snort | Snort effect, own sound per species | Missing | F2.15 | None |
| Nest call | Adults at the nest | Missing | F2.15 | None |
| Mating call | Pair before mating | Missing | F2.15 | None |
| Hatchling sounds | Young animals have their own voice, not a higher-pitched adult voice | Missing | F2.15 | None |
| Call (13 files) | Contact and warning calls | Ready to import | F2.15 | call_1..13.ogg (call_12 and call_13 are the same bytes) |
| Hoot (10 files) | Frill threat display | Ready to import | F2.15 | hoop_1..9, hoop_11.ogg |
| Roar (3 files) | Threat | Ready to import | F2.15 | roar_1..3.ogg |
| Grunt | Idle | Ready to import | F2.15 | grunt_1.ogg |
| Hurt (2 files) | Hit reaction | Ready to import | F2.15 | hurt_1, 2.ogg |
| Death (2 files) | Death | Ready to import | F2.15 | death_1, 2.ogg |
| Eat (flesh rip, crunch) | Hunger | Ready to import | F2.15 | REPO dinosaurs/_common/sounds/. One set for all carnivores |

### Effects

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Spit projectile blob | Physics-based projectile blob: a small ragged black glob with trailing flecks (D504) | Missing | F2.24 | None. Agent makes it to match spitparticles.png (D330). |
| Spit splash on hit | A round splash of black droplets and a splat that stays a short time (D504) | Missing | F2.24 | None. Agent makes it to match spitparticles.png (D330). |
| Spit particle | Spit attack | Ready to import | F2.24 | REPO dinosaurs/dilophosaurus/textures/spitparticles.png |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| DNA species icon (test tube, syringe, egg) | Egg and tube show the species | To check in game | F1.3 | MOD/textures/item/dino_overlay/dilophosaurus.png, from REPO sprites/dna_icons/dilophosaurus_dna_icon.png. The tube shows it |
| Raw meat | Drop | Done | F2.1 | MOD/textures/item/meat/dilophosaurus_raw.png, from REPO sprites/meat/dilophosaurus/ |
| Cooked meat | Cooked drop | Done | F2.1 | MOD/textures/item/meat/dilophosaurus_cooked.png, from REPO sprites/meat/dilophosaurus/ |

---

## Triceratops

The horned herbivore. It grazes low plants, lives in herds and charges a threat instead of running.
Milestone: Dinosaurs.

**To make (25)**

- Skins, Nublar set (JP) (1): Bioluminescence glow mask.
- Animations (14): Jump; Idle 2; Turn left and right; Guard nest; Hatch; Yawn; Sneeze; Startled (extra); Shake body (extra); Scratch (extra); Get up (placeholder); Sleep (placeholder); Sit (placeholder); Limp (placeholder).
- Sounds (10): Eat (plant chew); Drink; Sleep breath; Footsteps (heavy); Nest call; Mating call; Yawn; Sneeze; Hatchling sounds; Hurt 1 (placeholder).

**To import (7)**

- Sounds (7): Call (3) and social (4); Small roar (2) and domination display (2); Growl (7), hiss, snort, exhale; Charge wind-up; Attack and bite; Hurt 2; Death (3 files).

**To fix (36)**

- Skins, Sorna set (JP3) and horns (26):
  - Check in game: Female: base, belly, mid-tone, dark green, purple, feet, toes, mouth, snout, eye sockets, nostrils, eyes, eyelids; Male: base, belly, mid-tone, dark green, feet, white, osteoderms, mouth, eyelids; Horn colour variants (28 layers).
  - Other: Male: nostrils (confirm shared), toes (confirm shared), eyes (confirm shared).
- Animations (10): Attack 1 (horn) (check in game); Attack 2 (check in game); Sniff air (check in game); Look left and right (check in game); Eat 2 (extra) (export); Drink 2 (extra) (export); Call 2 (export); Swim (convert); Call (convert); Idle 1 (convert).

**Elsewhere for this species:**

- Body coat mask: Triceratops (Missing, Dinosaur effects)
- Printed egg: `tall_3` model (Placeholder, Eggs and hatching)
- Natural egg: Triceratops (Missing, Eggs and hatching)
- Skull: Triceratops (Ready to import, Fossils and amber)
- Generic pelvis (Placeholder: T. rex pelvis art, Fossils and amber)
- Special piece: Triceratops horn (Missing, Fossils and amber)
- Triceratops horn: fresh drop (Missing, Fossils and amber)
- Triceratops teeth: fresh drop (Missing, Fossils and amber)
- Tranquilised clip: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus (Missing, Guns (blocked, list only))

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Adult model | The animal | Done | F2.1 | MOD/geo/entity/triceratops.geo.json. REPO models/Triceratops_25_04.bbmodel |

### Skins and textures: Nublar set (JP)

Mod folder: MOD/textures/entity/triceratops/<gender>/. The renderer draws every layer of this set.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bioluminescence glow mask | Glow-in-the-dark patterns from the glow squid gene (Special Genes) | Missing | F2.20 | None. One mask per species. All skin sets of the species use it |
| Female: eye sockets | Colour layer | No art needed | F2.4 | The female skin has no such layer |
| Female: base | Body colour layer | Done | F2.4 | female/base.png (own edit) |
| Female: belly | Colour layer, female only | Done | F2.4 | female/belly.png |
| Female: osteoderms | Colour layer, female only | Done | F2.4 | female/osteoderms.png |
| Female: toes | Fixed layer | Done | F2.4 | female/toes.png |
| Female: mouth | Fixed layer | Done | F2.4 | female/mouth.png |
| Female: nostrils | Fixed layer | Done | F2.4 | female/nostrils.png |
| Female: eyes | Fixed layer | Done | F2.4 | female/eyes.png |
| Female: eyelids | Fixed layer | Done | F2.4 | female/eyelids.png |
| Male: base | Body colour layer | Done | F2.4 | male/base.png (own edit) |
| Male: mid-tone | Colour layer | Done | F2.4 | male/midtone.png |
| Male: darker colour | Colour layer | Done | F2.4 | male/darkercolor.png |
| Male: diamond pattern | Colour layer | Done | F2.4 | male/pattern.png |
| Male: head details | Colour layer | Done | F2.4 | male/head.png |
| Male: brown | Colour layer | Done | F2.4 | male/brown.png |
| Male: green spots | Colour layer | Done | F2.4 | male/spots.png |
| Male: toes | Fixed layer | Done | F2.4 | male/toes.png |
| Male: mouth | Fixed layer | Done | F2.4 | male/mouth.png |
| Male: eye sockets | Colour layer | Done | F2.4 | male/eyesockets.png |
| Male: nostrils | Fixed layer | Done | F2.4 | male/nostrils.png |
| Male: eyes | Fixed layer | Done | F2.4 | male/eyes.png |
| Male: eyelids | Fixed layer | Done | F2.4 | male/eyelids.png |
| JW-look set | Skin versions 1.0 JP/TLW, 2.0 JP3, 3.0 JW/FK, 4.0 JWE | Not in Beta | F2.4 | The Beta JW looks are the Gallimimus JW set, the Nublar male Brachiosaurus and the JP male Dilophosaurus |

### Skins and textures: Sorna set (JP3) and horns

Mod folder: MOD/textures/entity/triceratops/sorna/.

**Horn sets and horn colours** (REPO textures/_skins/horns/, files `Trike_<Colour>_Horn<N>_v1.png` and `_v2.png`):

- The model has four horn sets. Set N is six bones: `hornLeftBottomN`, `hornLeftMiddleN`, `hornLeftTopN` and the same three on the right.
- One file paints one horn set: `Horn1` paints set 2, `Horn2` set 3, `Horn3` set 1 and `Horn4` set 4.
- Each file also paints the shared nose horn, beak and frill spikes.
- Each animal draws one horn set in one horn colour. Horn colour is a choice among the colour files Brown, Grey and Black. It is not a tint layer.
- Yellow horn tips: the Black/Yellow files lie over the horn tips and the nose horn, on any horn colour, when the animal has the yellow-tip gene.
- The Nublar male draws the `v2` files, which also colour the two frill cheeks. Every other look draws the `v1` files.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Female: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/base.png |
| Female: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/belly.png |
| Female: mid-tone | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/midtone.png |
| Female: dark green | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/darkgreen.png |
| Female: purple | Colour layer, female only | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/purple.png |
| Female: feet | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/feet.png |
| Female: toes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/shared/toes.png, one file for both genders |
| Female: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/mouth.png |
| Female: snout | Female only | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/snout.png |
| Female: eye sockets | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/eyesockets.png |
| Female: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/shared/nostrils.png, one file for both genders |
| Female: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/shared/eyes.png, one file for both genders |
| Female: eyelids | Fixed layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/female/eyelids.png |
| Male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/base.png |
| Male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/belly.png |
| Male: mid-tone | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/midtone.png |
| Male: dark green | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/darkgreen.png |
| Male: feet | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/feet.png |
| Male: white | Colour layer, male only | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/white.png |
| Male: osteoderms | Colour layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/osteoderms.png |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/mouth.png |
| Male: eyelids | Fixed layer | To check in game | F2.4 | MOD/textures/entity/triceratops/sorna/male/eyelids.png |
| Horn colour variants (28 layers) | Horn set and horn colour: one file per animal, a choice among the colour files, not a tint layer | To check in game | F2.4 | MOD/textures/entity/triceratops/<gender>/ and sorna/shared/, `horn<N>`, `horn<N>_grey`, `horn<N>_black`, and the tips `horn<N>_yellow` |
| Male: nostrils | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/triceratops/sorna/shared/nostrils.png, same bytes as the female nostrils |
| Male: toes | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/triceratops/sorna/shared/toes.png, same bytes as the female toes |
| Male: eyes | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/triceratops/sorna/shared/eyes.png, same bytes as the female eyes |
| Female: osteoderms | Colour layer | No art needed | F2.4 | The female Sorna skin has no such layer |
| Male: eye sockets | Colour layer | No art needed | F2.4 | The male Sorna skin has no such layer |

### Animations

Clip file: MOD/animations/entity/triceratops.animation.json. REPO file: models/Triceratops_25_04.bbmodel ("REPO model").

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Jump | Jump gene | Missing | F2.12 | None |
| Idle 2 | Standing idle | Missing | F2.12 | None |
| Turn left and right | Not used: no dinosaur turns on the spot (lead, 2026-12-27) | Not needed | F2.12 | None |
| Guard nest | Adult guards nest and young | Missing | F2.12 | None |
| Hatch | Young comes out of the egg | Missing | F2.12 | None |
| Yawn | Yawn effect needs the motion | Missing | F2.12 | None |
| Sneeze | Sneeze effect needs the motion | Missing | F2.12 | None |
| Startled (extra) | Stand-or-flee reaction. Wanted for every species | Missing | F2.12 | None |
| Shake body (extra) | Idle variety. Wanted for every species | Missing | F2.12 | None |
| Scratch (extra) | Idle variety. Wanted for every species | Missing | F2.12 | None |
| Rest idle | Lying idle | No art needed | F2.12 | Code holds the last pose of `rest` until the animal gets up (audit 25). The mod's `restidle` is an empty clip and goes away |
| Get up | Stand after rest, from the rest pose | Placeholder | F2.12 | Stand-in: `getup` is an empty clip. It needs its own `getup` clip |
| Sleep | Sleep need | Placeholder | F2.12 | Stand-in: the rest clip. No own sleep pose |
| Sit | Sit in the idle pool. Release 1: tame stay (R04). The rest clip cannot serve it | Placeholder | F2.12 | Stand-in: `rest` |
| Limp | Low-health walk. It replaces the walk below 30 % health, a config value | Placeholder | F2.12 | Stand-in: `injured`. Each species needs a new limp clip |
| Attack 1 (horn) | Attack | To check in game | F2.12 | `attack1` (2 bones) |
| Attack 2 | Attack | To check in game | F2.12 | `attack2` (3 bones) |
| Sniff air | Detection | To check in game | F2.12 | `sniffair` (3 bones) |
| Look left and right | Detection | To check in game | F2.12 | `lookleft`, `lookright` (2 bones) |
| Eat 2 (extra) | Hunger variety | Needs export | F2.12 | REPO model `eat2` (bones match) |
| Drink 2 (extra) | Thirst variety | Needs export | F2.12 | REPO model `drink2` (bones match) |
| Call 2 | Second call | Needs export | F2.12 | REPO model `call2` (5 bones: check after export) |
| Swim | Water | Needs conversion | F2.12 | `swim`: 18 of 34 bones not in the model (REPO model is the same) |
| Call | Herd call | Needs conversion | F2.12 | `call`: 21 of 27 bones not in the model (REPO model is the same) |
| Idle 1 | Standing idle | Needs conversion | F2.12 | Mod `misc.idle` is empty. REPO models/triceratops_blockbench.bbmodel `weirdidlething`: 8 of 17 bones match |
| Walk | Moving | Done | F2.12 | `move.walk` |
| Run | Charge and flee | Done | F2.12 | `Sprint ` (the name ends with a space) |
| Drink | Thirst | Done | F2.12 | `drink` (15 bones) |
| Graze low plants (eat) | Eats low plants | Done | F2.12 | `eat1` (12 bones) |
| Ram wind-up and ram | Charge attack: Triceratops attacks, does not flee | Done | F2.12 | `ramwindup`, `ram` |
| Threat display (roar) | Warning before attack | Done | F2.12 | `roar` |
| Rest (lie down) | Rest need. Its last pose is the rest pose | Done | F2.12 | `rest` (REPO `rest/sleep`) |
| Injured | Hit reaction | Done | F2.12 | `injured` |
| Death | Death | Done | F2.12 | `dead` |
| Sniff ground | Detection and idle. Scent trails are not in Beta | Done | F2.12 | `sniffground` |
| Head shake | Idle | Done | F2.12 | `headshake` (4 bones) |
| Speak (extra) | Short vocal | Done | F2.12 | `speak` |
| Lay eggs (nesting) | Female builds a nest and lays eggs. This species plays an idle clip | No art needed | F2.12 | Uses an idle clip |

### Sounds

None is in the mod. REPO folder: dinosaurs/triceratops/sounds/ (32 files).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Eat (plant chew) | Grazing | Missing | F2.15 | None. The shared flesh sounds do not fit a herbivore |
| Drink | Thirst | Missing | F2.15 | None |
| Sleep breath | Sleep | Missing | F2.15 | None |
| Footsteps (heavy) | Walking and running | Missing | F2.15 | None |
| Nest call | Adults at the nest | Missing | F2.15 | None |
| Mating call | Pair before mating | Missing | F2.15 | None |
| Yawn | Yawn effect, own sound per species | Missing | F2.15 | None |
| Sneeze | Sneeze effect, own sound per species | Missing | F2.15 | None |
| Hatchling sounds | Young animals have their own voice, not a higher-pitched adult voice | Missing | F2.15 | None |
| Hurt 1 | Hit reaction | Placeholder | F2.15 | Stand-in: hurt_1.ogg is a copy of death_1.ogg |
| Call (3) and social (4) | Herd contact | Ready to import | F2.15 | call_1..3.ogg, social_1..4.ogg |
| Small roar (2) and domination display (2) | Threat display and rank contest | Ready to import | F2.15 | small_roar.ogg, small_roar_1.ogg, domination_display_1, 2.ogg |
| Growl (7), hiss, snort, exhale | Warning, idle and the snort effect | Ready to import | F2.15 | growl_1..7.ogg, hiss_1, snort_1, exhale_1 |
| Charge wind-up | Ram attack | Ready to import | F2.15 | pre_charge.ogg |
| Attack and bite | Attack | Ready to import | F2.15 | attack_2.ogg, attack_1.ogg, bite_1.ogg. attack_1, attack_snarl_1 and attack_snarl_2 are one sound with 3 names |
| Hurt 2 | Hit reaction | Ready to import | F2.15 | hurt_2.ogg |
| Death (3 files) | Death | Ready to import | F2.15 | death_1..3.ogg |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Raw meat | Drop | Done | F2.1 | MOD/textures/item/meat/triceratops_raw.png, from REPO sprites/meat/triceratops/ |
| Cooked meat | Cooked drop | Done | F2.1 | MOD/textures/item/meat/triceratops_cooked.png, from REPO sprites/meat/triceratops/ |
| DNA species icon (test tube, syringe, egg) | Egg and tube show the species | Done | F1.3 | MOD/textures/item/dino_overlay/triceratops.png, from REPO sprites/dna_icons/triceratops_dna_icon.png |

---

## Brachiosaurus

The tall sauropod. It eats high leaves, stays in open ground and calls over long distances.
Milestone: Dinosaurs.

**To make (23)**

- Skins, JP and JP3 sets (1): Bioluminescence glow mask.
- Animations (10): Jump; Limp; Guard nest; Hatch; Startled (extra); Rest idle; Sit (placeholder); Sleep (placeholder); Drink (placeholder); Get up (placeholder).
- Sounds (10): Eat (leaf rip, chew); Footsteps and stomp; Tail whip; Sleep breath; Yawn; Sneeze; Snort; Nest call; Mating call; Hatchling sounds.

**To import (7)**

- Sounds (7): Call (3) and broadcast (6); Roar (5) and bellow (4); Growl (3); Attack snarl (3); Hurt (2); Death (2); Drink (2).

**To fix (69)**

- Models (2):
  - Check in game: Adult model, JP1 look (V2); Adult model, JP3 look.
- Skins, JP and JP3 sets (26):
  - Check in game: JP3 female: base, red, belly, stripes, eyes, mouth, nostrils, toes, eyelids; JP3 male: base, red, stripes, eyelids; JP female: base, belly, back, eyes, mouth, nostrils, toes, eyelids.
  - Other: JP3 male: belly (confirm shared), eyes (confirm shared), mouth (confirm shared), nostrils (confirm shared), toes (confirm shared).
- Skins, JW set (9):
  - Check in game: JW male: base, belly, back, blue, eyes, nostrils, eyelids.
  - Other: JW male: mouth (confirm shared), toes (confirm shared).
- Skins, sets on the other model (D809) (4):
  - Check in game: Nublar female on the Sorna model, Nublar male on the Sorna model, Sorna female on the Nublar model, Sorna male on the Nublar model.
- Animations (27):
  - Check in game: every clip of the V2 file: Stand on hind legs to eat, Call 2, Turn left and right, Yawn, Sneeze, Shake body, Scratch, Death, Rest (lie down), Swim, Eat (second clip), Walk, Run, Eat high leaves, Attack, Tail whip, Call, Threat display, Idle 1, Idle 2, Flinch, Sniff air, Sniff ground, Look left and right, Head shake, Speak; JP3 model clip set.
- Sprites (1): DNA species icon (test tube, syringe, egg) (check in game).

**Elsewhere for this species:**

- Body coat mask: Brachiosaurus (Missing, Dinosaur effects)
- Printed egg: `round` model (To check in game, Eggs and hatching)
- Natural egg: Brachiosaurus (Missing, Eggs and hatching)
- Skull: Brachiosaurus (Ready to import, Fossils and amber)
- Generic pelvis (Placeholder: T. rex pelvis art, Fossils and amber)
- Tranquilised clip: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus (Missing, Guns (blocked, list only))

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Adult model, JP3 look | JP3 set uses its own model | To check in game | F2.4 | MOD/geckolib/models/entity/brachiosaurus_sorna.geo.json, exported from REPO models/brachiosaurus_adult_JP3.bbmodel |
| Adult model, JP1 look | The animal | To check in game | F2.1 | MOD/geckolib/models/entity/brachiosaurus.geo.json, exported from REPO models/brachiosaurus_JP1_V2.bbmodel (V2, 2026-12-29) |

### Skins and textures: JP and JP3 sets

Mod folders: MOD/textures/entity/brachiosaurus/female/ (JP female) and MOD/textures/entity/brachiosaurus/sorna/ (JP3).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bioluminescence glow mask | Glow-in-the-dark patterns from the glow squid gene (Special Genes) | Missing | F2.20 | None. One mask per species. All skin sets of the species use it |
| JP3 female: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/female/base.png |
| JP3 female: red | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/female/red.png |
| JP3 female: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/belly.png, one file for both genders |
| JP3 female: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/female/stripes.png |
| JP3 female: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/eyes.png, one file for both genders |
| JP3 female: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/mouth.png, one file for both genders |
| JP3 female: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/nostrils.png, one file for both genders |
| JP3 female: toes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/toes.png, one file for both genders |
| JP3 male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/male/base.png |
| JP3 male: red | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/male/red.png |
| JP3 male: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/male/stripes.png |
| JP female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/female/eyelids.png. Made by an agent; the lead approved the picture |
| JP3 female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/female/eyelids.png. Made by an agent; the lead approved the picture |
| JP3 male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/male/eyelids.png. Made by an agent; the lead approved the picture |
| JP3 male: belly | Colour layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/belly.png, same bytes as the female |
| JP3 male: eyes | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/eyes.png, same bytes as the female |
| JP3 male: mouth | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/mouth.png, same bytes as the female |
| JP3 male: nostrils | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/nostrils.png, same bytes as the female |
| JP3 male: toes | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/brachiosaurus/sorna/shared/toes.png, same bytes as the female |
| JP3 female: back | Colour layer | No art needed | F2.4 | The artist’s finished skin has no back layer. The artist confirms it (Q5) |
| JP3 male: back | Colour layer | No art needed | F2.4 | The artist’s finished skin has no back layer. The artist confirms it (Q5) |
| JP male: base | Body colour layer | No art needed | F2.4 | The Nublar male is the JW male set (D809) |
| JP male: belly | Colour layer | No art needed | F2.4 | The Nublar male is the JW male set (D809) |
| JP male: back | Colour layer | No art needed | F2.4 | The Nublar male is the JW male set (D809) |
| JP male: eyes | Fixed layer | No art needed | F2.4 | The Nublar male is the JW male set (D809) |
| JP male: mouth | Fixed layer | No art needed | F2.4 | The Nublar male is the JW male set (D809) |
| JP male: nostrils | Fixed layer | No art needed | F2.4 | The Nublar male is the JW male set (D809) |
| JP male: toes | Fixed layer | No art needed | F2.4 | The Nublar male is the JW male set (D809) |
| JP female: base | Body colour layer | To check in game | F2.4 | female/base.png. V2 skin of 2026-12-29 |
| JP female: belly | Colour layer | To check in game | F2.4 | female/belly.png. V2 skin of 2026-12-29 |
| JP female: back | Colour layer | To check in game | F2.4 | female/back.png. V2 skin of 2026-12-29 |
| JP female: eyes | Fixed layer | To check in game | F2.4 | female/eyes.png. V2 skin of 2026-12-29 |
| JP female: mouth | Fixed layer | To check in game | F2.4 | shared/mouth.png. V2 skin of 2026-12-29 |
| JP female: nostrils | Fixed layer | To check in game | F2.4 | female/nostrils.png. V2 skin of 2026-12-29 |
| JP female: toes | Fixed layer | To check in game | F2.4 | shared/toes.png. V2 skin of 2026-12-29 |

### Skins and textures: JW set

The Brachiosaurus JP and JW looks are one Nublar set (D809): the male uses these JW male files, the female uses the JP female files. Mod folder: MOD/textures/entity/brachiosaurus/male/.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| JW male: base | JW skin | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/male/base.png |
| JW male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/male/belly.png |
| JW male: back | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/male/back.png |
| JW male: blue | Colour layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/male/blue.png |
| JW male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/male/eyes.png |
| JW male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/male/nostrils.png |
| JW male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/male/eyelids.png. Made by an agent; the lead approved the picture |
| JW male: mouth | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/brachiosaurus/shared/mouth.png, same bytes as the JP female mouth |
| JW male: toes | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/brachiosaurus/shared/toes.png, same bytes as the JP female toes |
| JW female: base | JW skin | No art needed | F2.4 | The Nublar female is the JP female set (D809) |
| JW female: belly | Colour layer | No art needed | F2.4 | The Nublar female is the JP female set (D809) |
| JW female: back | Colour layer | No art needed | F2.4 | The Nublar female is the JP female set (D809) |
| JW female: blue | Colour layer | No art needed | F2.4 | The Nublar female is the JP female set (D809) |
| JW female: eyes | Fixed layer | No art needed | F2.4 | The Nublar female is the JP female set (D809) |
| JW female: mouth | Fixed layer | No art needed | F2.4 | The Nublar female is the JP female set (D809) |
| JW female: nostrils | Fixed layer | No art needed | F2.4 | The Nublar female is the JP female set (D809) |
| JW female: toes | Fixed layer | No art needed | F2.4 | The Nublar female is the JP female set (D809) |

### Skins and textures: sets on the other model (D809)

The agent makes each one with the F2.4 mapping tool: the set's body layers moved onto the other model, with that model's own eyes, mouth, nostrils and toes in the set's colours. The artist accepts it. Tested on 2026-12-10.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Nublar female on the Sorna model | Nublar female look on the JP3 model | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/on_brachiosaurus_sorna/female/. Made by an agent; the lead approved the pictures, the artist accepts it |
| Nublar male on the Sorna model | Nublar male look on the JP3 model | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/on_brachiosaurus_sorna/male/. Made by an agent; the lead approved the pictures, the artist accepts it |
| Sorna female on the Nublar model | Sorna female look on the JP1 model | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/on_brachiosaurus/female/. The V2 skin of REPO _skins/v2/JP1_V2/jp3_female/, which the lead approved on 2026-12-23 |
| Sorna male on the Nublar model | Sorna male look on the JP1 model | To check in game | F2.4 | MOD/textures/entity/brachiosaurus/sorna/on_brachiosaurus/male/. The V2 skin of REPO _skins/v2/JP1_V2/jp3_male/, which the lead approved on 2026-12-23 |

### Animations

Clip file: MOD/geckolib/animations/entity/brachiosaurus.animation.json. REPO file: models/brachiosaurus_JP1_V2.bbmodel (V2, 31 clips). It has no drink clip and no get-up clip: two stand-ins play until the artist pushes them (D1237).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Stand on hind legs to eat | Reach the highest leaves | To check in game | F2.12 | `eat_tall`. New V2 clip of 2026-12-29. No use yet |
| Call 2 | Second call | To check in game | F2.12 | `call_1` (`call` is the REPO `call_2`). New V2 clip of 2026-12-29. No use yet |
| Jump | Jump gene | Missing | F2.12 | None |
| Limp | Low-health walk. It replaces the walk below 30 % health, a config value | Missing | F2.12 | None. Each species needs a new limp clip |
| Turn left and right | Not used: no dinosaur turns on the spot (lead, 2026-12-27) | Not needed | F2.12 | `turn_left`, `turn_right` (one pose each). New V2 clip of 2026-12-29. No use yet |
| Guard nest | Adult guards nest and young | Missing | F2.12 | None |
| Hatch | Young comes out of the egg | Missing | F2.12 | None |
| Yawn | Yawn effect needs the motion | To check in game | F2.12 | `yawn`. New V2 clip of 2026-12-29 |
| Sneeze | Sneeze effect needs the motion | To check in game | F2.12 | `sneeze`. New V2 clip of 2026-12-29 |
| Startled (extra) | Stand-or-flee reaction. Wanted for every species | Missing | F2.12 | None |
| Shake body (extra) | Idle variety. Wanted for every species | To check in game | F2.12 | `shakebody`. New V2 clip of 2026-12-29 |
| Scratch (extra) | Idle variety. Wanted for every species | To check in game | F2.12 | `scratch`. New V2 clip of 2026-12-29 |
| JP3 model: rest idle | Lies still between rest and get up | Missing | F2.12 | None in the JP3 file. The animal holds the last picture of lying down |
| JP3 model: swim | Water | Missing | F2.12 | None in the JP3 file. The Nublar swim clip plays |
| Rest idle | Lying idle | Missing | F2.12 | None in the V2 file. The animal holds the last picture of lying down |
| Death | Death | To check in game | F2.12 | `dead` (REPO `death`). New V2 clip of 2026-12-29 |
| Rest (lie down) | Rest need. One lying pose cannot serve rest, sit and sleep | To check in game | F2.12 | `rest`, 4.5 s. New V2 clip of 2026-12-29 |
| Sit | Sit in the idle pool. Release 1: tame stay (R04). It needs its own clip | Placeholder | F2.12 | Stand-in: `rest` |
| Sleep | Sleep need, and the ride in the cargo cage (F4.5). It needs its own clip: change this lying pose or make a new one, with the legs tucked in. The V2 adult lies 2.8 blocks wide, 10.3 high with its neck up, and 11.3 long. The cargo cage is 5.0 blocks wide outside, so the width fits (D852) | Placeholder | F2.12, F4.5 | Stand-in: `rest`, 4.5 s |
| Swim | Water | To check in game | F2.12 | `swim`, 3.2 s. New V2 clip of 2026-12-29 |
| Eat (second clip) | Hunger variety | To check in game | F2.12 | `eat1` (REPO `eatingtall`). New V2 clip of 2026-12-29 |
| JP3 model clip set | All clips for the JP3 model | To check in game | F2.12 | MOD/geckolib/animations/entity/brachiosaurus_sorna.animation.json, 24 clips. `dead` is a copy of the artist’s sleep clip |
| Lay eggs (nesting) | Female builds a nest and lays eggs. This species plays an idle clip | No art needed | F2.12 | Uses an idle clip |
| Walk | Moving | To check in game | F2.12 | `move.walk`. New V2 clip of 2026-12-29 |
| Run | Flee | To check in game | F2.12 | `run`. New V2 clip of 2026-12-29 |
| Drink | Thirst | Placeholder | F2.12 | Stand-in: a copy of `sniffground`. The snout stays about 2 blocks over the ground |
| Eat high leaves | Eats high leaves | To check in game | F2.12 | `eatingtall2`. New V2 clip of 2026-12-29 |
| Attack (neck attack, stomp) | Attack | To check in game | F2.12 | `attack1` (REPO `neck_attack_1`), `Stomp`. New V2 clip of 2026-12-29 |
| Tail whip | Defence against predators | To check in game | F2.12 | `tailwhip`. New V2 clip of 2026-12-29 |
| Call | Long-range call | To check in game | F2.12 | `call` (REPO `call_2`). New V2 clip of 2026-12-29 |
| Threat display (roar) | Warning before attack | To check in game | F2.12 | `roar`. New V2 clip of 2026-12-29 |
| Get up | Stand after rest | Placeholder | F2.12 | Stand-in: `rest` played backwards |
| Idle 1 | Standing idle | To check in game | F2.12 | `misc.idle`. New V2 clip of 2026-12-29 |
| Idle 2 | Standing idle | To check in game | F2.12 | `idle2`. New V2 clip of 2026-12-29 |
| Flinch | Hit reaction | To check in game | F2.12 | `flinch`. New V2 clip of 2026-12-29 |
| Sniff air | Detection | To check in game | F2.12 | `sniffair`, `sniffair_2`. New V2 clip of 2026-12-29 |
| Sniff ground | Detection and idle. Scent trails are not in Beta | To check in game | F2.12 | `sniffground`. New V2 clip of 2026-12-29 |
| Look left and right | Detection | To check in game | F2.12 | `lookleft`, `lookright`. New V2 clip of 2026-12-29 |
| Head shake | Idle | To check in game | F2.12 | `shakehead`. New V2 clip of 2026-12-29 |
| Speak (extra) | Short vocal | To check in game | F2.12 | `speak`. New V2 clip of 2026-12-29 |

### Sounds

None is in the mod. REPO folder: dinosaurs/brachiosaurus/sounds/ (30 files).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Eat (leaf rip, chew) | Hunger | Missing | F2.15 | None |
| Footsteps and stomp | Walking, stomp attack | Missing | F2.15 | None |
| Tail whip | Defence attack | Missing | F2.15 | None |
| Sleep breath | Sleep | Missing | F2.15 | None |
| Yawn | Yawn effect, own sound per species | Missing | F2.15 | None |
| Sneeze | Sneeze effect, own sound per species | Missing | F2.15 | None |
| Snort | Snort effect, own sound per species | Missing | F2.15 | None |
| Nest call | Adults at the nest | Missing | F2.15 | None |
| Mating call | Pair before mating | Missing | F2.15 | None |
| Hatchling sounds | Young animals have their own voice, not a higher-pitched adult voice | Missing | F2.15 | None |
| Call (3) and broadcast (6) | Herd contact, long-range call | Ready to import | F2.15 | call_1..3.ogg, broadcast_1..6.ogg |
| Roar (5) and bellow (4) | Threat display | Ready to import | F2.15 | roar_1..5.ogg, bellow_1..4.ogg. roar_1 and call_1 have the same size: listen to check they differ |
| Growl (3) | Warning | Ready to import | F2.15 | growl_1..3.ogg |
| Attack snarl (3) | Attack | Ready to import | F2.15 | attack_snarl_1..3.ogg |
| Hurt (2) | Hit reaction | Ready to import | F2.15 | hurt_1, 2.ogg |
| Death (2) | Death | Ready to import | F2.15 | death_1, 2.ogg |
| Drink (2) | Thirst | Ready to import | F2.15 | swallow_water_1, 2.ogg |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| DNA species icon (test tube, syringe, egg) | Egg and tube show the species | To check in game | F1.3 | MOD/textures/item/dino_overlay/brachiosaurus.png, the Nublar icon of REPO sprites/dna_icons (the lead's pick). The tube shows it |
| Raw meat | Drop | Done | F2.1 | MOD/textures/item/meat/brachiosaurus_raw.png, from REPO sprites/meat/brachiosaurus/ |
| Cooked meat | Cooked drop | Done | F2.1 | MOD/textures/item/meat/brachiosaurus_cooked.png, from REPO sprites/meat/brachiosaurus/ |

---

## Gallimimus

The fast herd omnivore. It watches for danger and runs from threats.
Milestone: Dinosaurs.

**To make (34)**

- Skins, JP set (1): Bioluminescence glow mask.
- Animations (23): Eat; Ground peck (graze low); Call 2; Sleep; Get up; Jump; Idle 2; Limp; Death; Sniff ground; Head shake; Turn left and right; Guard nest; Hatch; Yawn; Sneeze; Shake body (extra); Scratch (extra); Speak (extra); Sit (rest) (placeholder); Rest idle (placeholder); Idle 1 (placeholder); Startled (placeholder).
- Sounds (9): Eat (peck); Footsteps (light); Sleep breath; Yawn; Sneeze; Snort; Nest call; Mating call; Hatchling sounds.
- Sprites (1): DNA species icon (test tube, syringe, egg).

**To import (8)**

- Sounds (8): Broadcast (3), bellow (5), chirp (2); Screech (4); Growl (4); Bite; Burp (3); Hurt (3); Death (3); Drink (2).

**To fix (29)**

- Skins, JP set (4): Male: claws (confirm shared), mouth (confirm shared), nostrils (confirm shared), eyes (confirm shared).
- Skins, JW set (20):
  - Check in game: Female: base, darker colour, belly, stripes, claws, eyelids; Male: base, lighter colour, head light, body spots, white, leg spots, eyelids.
  - Other: Female: mouth (confirm shared), nostrils (confirm shared), eyes (confirm shared); Male: claws (confirm shared), nostrils (confirm shared), mouth (confirm shared), eyes (confirm shared).
- Animations (5):
  - Check in game: Drink.
  - Convert: Flinch.
  - Agent fix (D345): Walk (foot slide and sink), Run (foot sink), Sentry (keys after the end).

Elsewhere for this species: Bloody mouth overlay: Gallimimus (Missing, Dinosaur effects); Body coat mask: Gallimimus (Missing, Dinosaur effects); Printed egg: `normal` model (Placeholder, Eggs and hatching); Natural egg: Gallimimus (Missing, Eggs and hatching); Skull: Gallimimus (Ready to import, Fossils and amber); Generic pelvis (Placeholder: T. rex pelvis art, Fossils and amber); Tranquilised clip: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus (Missing, Guns (blocked, list only)).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Adult model | The animal | Done | F2.1 | MOD/geo/entity/gallimimus.geo.json (newer than REPO models/gallimimus_adult.bbmodel) |

### Skins and textures: JP set

Mod folder: MOD/textures/entity/gallimimus/<gender>/. The male folder also holds 5 unused copies of female layers.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bioluminescence glow mask | Glow-in-the-dark patterns from the glow squid gene | Missing | F2.20 | None. One mask per species. All skin sets of the species use it |
| Male: claws | Fixed layer | Shared, artist to confirm | F2.4 | Female copy. REPO female claws and male toes are the same bytes |
| Male: mouth | Fixed layer | Shared, artist to confirm | F2.4 | Female copy. REPO mouths are the same bytes |
| Male: nostrils | Fixed layer | Shared, artist to confirm | F2.4 | Female copy. REPO files are the same bytes |
| Male: eyes | Fixed layer | Shared, artist to confirm | F2.4 | Female copy. REPO files are the same bytes |
| Female: base | Body colour layer | Done | F2.4 | female/base.png |
| Female: body darkness | Colour layer | Done | F2.4 | female/body-darkness.png |
| Female: peach | Colour layer | Done | F2.4 | female/peach.png |
| Female: tail darkness | Colour layer | Done | F2.4 | female/tail-darkness.png |
| Female: brown | Colour layer | Done | F2.4 | female/brown.png |
| Female: body stripes | Colour layer | Done | F2.4 | female/body-stripes.png |
| Female: tail stripes | Colour layer, female only | Done | F2.4 | female/tail-stripes.png |
| Female: belly | Colour layer | Done | F2.4 | female/belly.png |
| Female: claws | Fixed layer | Done | F2.4 | female/claws.png |
| Female: mouth | Fixed layer | Done | F2.4 | female/mouth.png |
| Female: nostrils | Fixed layer | Done | F2.4 | female/nostrils.png |
| Female: eyes | Fixed layer | Done | F2.4 | female/eyes.png |
| Female: eyelids | Sleep and blinks | Done | F2.4 | female/eyelids.png |
| Male: base | Body colour layer | Done | F2.4 | male/base.png |
| Male: speckle (body spots) | Colour layer | Done | F2.4 | male/speckle.png |
| Male: green (cyan) | Colour layer | Done | F2.4 | male/green.png |
| Male: tail (light blue) | Colour layer | Done | F2.4 | male/tail.png |
| Male: pattern (dark blue) | Colour layer | Done | F2.4 | male/pattern.png |
| Male: body stripes | Colour layer | Done | F2.4 | male/body-stripes.png |
| Male: belly | Colour layer | Done | F2.4 | male/belly.png |
| Male: eyelids | Sleep and blinks | Done | F2.4 | male/eyelids.png |

### Skins and textures: JW set

Mod folder: MOD/textures/entity/gallimimus/jw/.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Female: base | JW skin | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/female/base.png |
| Female: darker colour | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/female/darker-color.png |
| Female: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/female/belly.png |
| Female: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/female/stripes.png |
| Female: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/female/claws.png |
| Female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/female/eyelids.png |
| Male: base | JW skin | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/male/base.png |
| Male: lighter colour | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/male/lighter-color.png |
| Male: head light | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/male/head-light.png |
| Male: body spots | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/male/body-spots.png |
| Male: white | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/male/white.png |
| Male: leg spots | Colour layer | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/male/leg-spots.png |
| Male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/gallimimus/jw/male/eyelids.png |
| Female: mouth | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/gallimimus/jw/shared/mouth.png, same bytes as the JP mouth |
| Female: nostrils | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/gallimimus/jw/shared/nostrils.png, same bytes as the JP nostrils |
| Female: eyes | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/gallimimus/jw/shared/eyes.png, same bytes as the JP eyes |
| Male: claws | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/gallimimus/jw/male/claws.png, same bytes as the JP claws |
| Male: nostrils | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/gallimimus/jw/shared/nostrils.png, same bytes as the JP nostrils |
| Male: mouth | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/gallimimus/jw/shared/mouth.png, same bytes as the JP mouth |
| Male: eyes | Fixed layer | Shared, artist to confirm | F2.4 | MOD/textures/entity/gallimimus/jw/shared/eyes.png, same bytes as the JP eyes |
| Male: belly | Colour layer | No art needed | F2.4 | The layer `white` paints the belly |

### Animations

- Clip file: MOD/animations/entity/gallimimus.animation.json.
- The REPO model holds only 8 clips.
- Neck reach is a code layer on the Drink and Eat clips (D333). Eat comes first in the art queue.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Eat | Hunger. First in the art queue | Missing | F2.12 | None |
| Ground peck (graze low) | Omnivore feeding (GroundPeck) | Missing | F2.12 | None |
| Call 2 | Second call | Missing | F2.12 | None |
| Sleep | Sleep need | Missing | F2.12 | None |
| Get up | Stand after rest | Missing | F2.12 | None |
| Jump | Jump gene | Missing | F2.12 | None |
| Idle 2 | Standing idle | Missing | F2.12 | None |
| Limp | Low-health walk. It replaces the walk below 30 % health (config value) | Missing | F2.12 | None. Each species needs a new limp clip |
| Death | Death | Missing | F2.12 | None |
| Sniff ground | Detection and idle. No scent trails in Beta | Missing | F2.12 | None |
| Head shake | Idle | Missing | F2.12 | None |
| Turn left and right | Not used: no dinosaur turns on the spot (lead, 2026-12-27) | Not needed | F2.12 | None |
| Guard nest | Adult guards nest and young | Missing | F2.12 | None |
| Hatch | Young comes out of the egg | Missing | F2.12 | None |
| Yawn | Yawn effect needs the motion | Missing | F2.12 | None |
| Sneeze | Sneeze effect needs the motion | Missing | F2.12 | None |
| Shake body (extra) | Idle variety. Wanted for every species | Missing | F2.12 | None |
| Scratch (extra) | Idle variety. Wanted for every species | Missing | F2.12 | None |
| Speak (extra) | Short vocal. Wanted for every species | Missing | F2.12 | None |
| Sit (rest) | Rest need | Placeholder | F2.12 | Stand-in: `rest` is a copy of the static idle pose, not a lying pose |
| Rest idle | Lying idle | Placeholder | F2.12 | Stand-in: `restidle` is the same static pose |
| Idle 1 | Standing idle | Placeholder | F2.12 | Stand-in: `misc.idle` is one static pose (8 bones) |
| Startled | Reaction before running | Placeholder | F2.12 | Stand-in: `startled` is a copy of the Velociraptor startled clip |
| Drink | Thirst. A 5 s loop: the body tips forward, the neck arches down to the water, two sips with a swallow lift, then back to the idle pose | To check in game | F2.12 | `drink`. Agent-made with mcblend (D331: the lead gave this row to an agent). Head and neck shape after the Prehistoric Kingdom Update 15 cinematic |
| Flinch | Hit reaction | Needs conversion | F2.12 | `flinch`: 16 of 30 bones not in the model |
| Walk | Moving | Needs conversion | F2.12 | `move.walk`. Agent fix (D345): each foot slides 5 to 7.5 px forward when it lands, and a foot sinks about 1 px into the ground. The clip check finds both |
| Run (flee) | Gallimimus runs from threats | Needs conversion | F2.12 | `run`. Agent fix (D345): a foot sinks about 1 px into the ground |
| Swim | Water | Done | F2.12 | `swim` |
| Attack (kick, bite) | Cornered defence | Done | F2.12 | `attack1`, `attack2` |
| Call | Herd call and alarm call | Done | F2.12 | `calling` |
| Sentry (upright watch) | Alert before fleeing | Needs conversion | F2.12 | `sentry`. Agent fix (D345): 11 bones have a key at 4.75 s in the 4.74 s clip. No new motion |
| Sniff air | Detection | Done | F2.12 | `sniffair` |
| Look left and right | Detection | Done | F2.12 | `lookleft`, `lookright` |
| Threat display | Gallimimus flees instead. The alarm call serves | Not in Beta | F2.12 | Not needed while the species always flees |
| Lay eggs (nesting) | Female builds a nest and lays eggs. This species plays an idle clip | No art needed | F2.12 | Uses an idle clip |

### Sounds

None is in the mod. REPO folder: dinosaurs/gallimimus/sounds/ (30 files).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Eat (peck) | Hunger | Missing | F2.15 | None |
| Footsteps (light) | Walking and running | Missing | F2.15 | None |
| Sleep breath | Sleep | Missing | F2.15 | None |
| Yawn | Yawn effect, own sound per species | Missing | F2.15 | None |
| Sneeze | Sneeze effect, own sound per species | Missing | F2.15 | None |
| Snort | Snort effect, own sound per species | Missing | F2.15 | None |
| Nest call | Adults at the nest | Missing | F2.15 | None |
| Mating call | Pair before mating | Missing | F2.15 | None |
| Hatchling sounds | Young have their own voice, not a higher-pitched adult voice | Missing | F2.15 | None |
| Broadcast (3), bellow (5), chirp (2) | Herd contact calls | Ready to import | F2.15 | broadcast_1..3, bellow_1..5, chirp_1, 2.ogg |
| Screech (4) | Alarm and threat | Ready to import | F2.15 | screech_1..4.ogg |
| Growl (4) | Warning | Ready to import | F2.15 | growl_1..4.ogg |
| Bite | Attack | Ready to import | F2.15 | bite_1.ogg |
| Burp (3) | Idle | Ready to import | F2.15 | burp_1..3.ogg |
| Hurt (3) | Hit reaction | Ready to import | F2.15 | hurt_1..3.ogg |
| Death (3) | Death | Ready to import | F2.15 | death_1..3.ogg |
| Drink (2) | Thirst | Ready to import | F2.15 | drinking_1, 2.ogg |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| DNA species icon (test tube, syringe, egg) | A small head of the animal on its DNA test tube, dinosaur embryo syringe and egg | Missing | F1.3 | None in the mod or REPO dna_icons. Same style as the T. rex, Triceratops and Brachiosaurus icons in REPO sprites/dna_icons: 16 × 16, the head in the lower right corner |
| Raw meat | Drop | Done | F2.1 | MOD/textures/item/meat/gallimimus_raw.png, from REPO sprites/meat/gallimimus/ |
| Cooked meat | Cooked drop | Done | F2.1 | MOD/textures/item/meat/gallimimus_cooked.png, from REPO sprites/meat/gallimimus/ |

---

## Parasaurolophus

The crested herd animal. It walks on four legs, runs on two, and calls the herd over long distances.
Milestone: Dinosaurs.

**To make (16)**

- Animations (6): Limp; Startled; Guard nest; Hatch; Jump; Scratch (extra).
- Sounds (9): Eat; Drink; Footsteps; Yawn; Sneeze; Snort; Nest call; Mating call; Hatchling sounds.
- Sprites (1): DNA species icon (test tube, syringe, egg).

**To import (6)**

- Skins, JW set (1): Bioluminescence glow mask.
- Sounds (5): Call (5); Roar (3); Growl (5); Attack snarl (2); Bite (3).

**To fix (149)**

- Models (1): Adult model (check in game).
- Skins, JP set (29):
  - Check in game: Female: base, green back, purple back, red, yellow, Walkeri crest, Tubicen crest, Cyrtocristatus crest, stripes, feet, belly, mouth, eyes, nostrils, toes, eyelids; Male: base, green back, black back, Walkeri crest, Tubicen crest, Cyrtocristatus crest, stripes, belly, mouth, eyes, nostrils, toes, eyelids.
- Skins, JP3 set (30):
  - Check in game: Female: base, belly, spots, stripes, black stripe, tan stripe, red, Walkeri crest, Tubicen crest, Cyrtocristatus crest, mouth, claws, eyes, nostrils, eyelids; Male: base, dark spots, belly, leg stripes, black stripe, tan stripe, red, Walkeri crest, Tubicen crest, Cyrtocristatus crest, mouth, claws, eyes, nostrils, eyelids.
- Skins, JW set (24):
  - Check in game: Female: base, back, belly, stripes, Walkeri crest, Tubicen crest, Cyrtocristatus crest, mouth, eyes, nostrils, toes, eyelids; Male: base, back, belly, stripes, Walkeri crest, Tubicen crest, Cyrtocristatus crest, mouth, eyes, nostrils, toes, eyelids.
- Skins, TLW set (30):
  - Check in game: Female: base, tan tail, stripe yellow, tan, dark yellow, back striping, brown, claws, Walkeri crest, Tubicen crest, Cyrtocristatus crest, mouth, eyesockets, eyes, nostrils, eyelids; Male: base, tan, feet, yellow, red, brown, claws, Walkeri crest, Tubicen crest, Cyrtocristatus crest, mouth, eyes, nostrils, eyelids.
- Animations (29):
  - Check in game: Walk on four legs; Walk on two legs; Run on two legs; Stand up from four legs; Drop to four legs; Idle on four legs; Idle on two legs; Eat low plants; Eat high leaves; Drink; Rest (lie down); Rest idle; Sleep; Get up; Swim; Attack (two clips); Death; Flinch; Call; Call 2; Speak (extra); Yawn; Sneeze; Sniff air; Sniff ground; Look left and right; Turn left and right; Head shake; Shake body (extra).
- Sounds (4):
  - Check in game: Breath (3); Broadcast (4); Hurt (3); Death (3).
- Sprites (2): Raw meat; Cooked meat (check in game).

**Elsewhere for this species:**

- Body coat mask: Parasaurolophus (Missing, Dinosaur effects)
- Natural egg: Parasaurolophus (Missing, Eggs and hatching)
- Skull: Parasaurolophus (To check in game, Fossils and amber)
- Generic pelvis (Placeholder: T. rex pelvis art, Fossils and amber)
- Tranquilised clip: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus (Missing, Guns (blocked, list only))

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Adult model | The animal, with three crest shapes | To check in game | F2.1 | MOD/geckolib/models/entity/parasaurolophus.geo.json, exported from REPO models/parasaurolophus_adult.bbmodel |

### Skins and textures: JP set

Mod folder: MOD/textures/entity/parasaurolophus/.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Female: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/base.png |
| Female: green back | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/greenback.png, one file for both genders |
| Female: purple back | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/purpleback.png |
| Female: red | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/red.png |
| Female: yellow | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/yellow.png |
| Female: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/crest_walkeri.png |
| Female: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/crest_tubicen.png |
| Female: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/crest_cyrtocristatus.png |
| Female: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/stripes.png |
| Female: feet | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/feet.png |
| Female: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/belly.png |
| Female: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/mouth.png |
| Female: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/eyes.png, one file for both genders |
| Female: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/nostrils.png, one file for both genders |
| Female: toes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/toes.png, one file for both genders |
| Female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/female/eyelids.png |
| Male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/base.png |
| Male: green back | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/greenback.png, one file for both genders |
| Male: black back | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/blackback.png |
| Male: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/crest_walkeri.png |
| Male: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/crest_tubicen.png |
| Male: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/crest_cyrtocristatus.png |
| Male: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/stripes.png |
| Male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/belly.png |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/mouth.png |
| Male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/eyes.png, one file for both genders |
| Male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/nostrils.png, one file for both genders |
| Male: toes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/shared/toes.png, one file for both genders |
| Male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/male/eyelids.png |

### Skins and textures: JP3 set

Mod folder: MOD/textures/entity/parasaurolophus/jp3/.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Female: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/base.png |
| Female: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/belly.png |
| Female: spots | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/spots.png |
| Female: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/stripes.png |
| Female: black stripe | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/black-stripe.png |
| Female: tan stripe | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/tan-stripe.png |
| Female: red | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/red.png |
| Female: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/crest_walkeri.png |
| Female: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/crest_tubicen.png |
| Female: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/crest_cyrtocristatus.png |
| Female: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/mouth.png |
| Female: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/claws.png |
| Female: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/eyes.png |
| Female: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/nostrils.png |
| Female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/female/eyelids.png |
| Male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/base.png |
| Male: dark spots | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/dark-spots.png |
| Male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/belly.png |
| Male: leg stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/leg-stripes.png |
| Male: black stripe | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/black-stripe.png |
| Male: tan stripe | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/tan-stripe.png |
| Male: red | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/red.png |
| Male: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/crest_walkeri.png |
| Male: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/crest_tubicen.png |
| Male: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/crest_cyrtocristatus.png |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/mouth.png |
| Male: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/claws.png |
| Male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/eyes.png |
| Male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/nostrils.png |
| Male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jp3/male/eyelids.png |

### Skins and textures: JW set

Mod folder: MOD/textures/entity/parasaurolophus/jw/.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Bioluminescence glow mask | Glow-in-the-dark patterns from the glow squid gene | Ready to import | F2.20 | REPO textures/_skins/jw/<gender>/biolum/: one mask for each of the three crests, the same bytes for both genders |
| Female: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/base.png |
| Female: back | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/back.png |
| Female: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/belly.png |
| Female: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/stripes.png |
| Female: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/crest_walkeri.png |
| Female: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/crest_tubicen.png |
| Female: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/crest_cyrtocristatus.png |
| Female: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/mouth.png, one file for both genders |
| Female: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/eyes.png, one file for both genders |
| Female: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/nostrils.png, one file for both genders |
| Female: toes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/toes.png, one file for both genders |
| Female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/female/eyelids.png |
| Male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/base.png |
| Male: back | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/back.png |
| Male: belly | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/belly.png |
| Male: stripes | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/stripes.png |
| Male: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/crest_walkeri.png |
| Male: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/crest_tubicen.png |
| Male: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/crest_cyrtocristatus.png |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/mouth.png, one file for both genders |
| Male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/eyes.png, one file for both genders |
| Male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/nostrils.png, one file for both genders |
| Male: toes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/shared/toes.png, one file for both genders |
| Male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/jw/male/eyelids.png |

### Skins and textures: TLW set

Mod folder: MOD/textures/entity/parasaurolophus/tlw/.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Female: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/base.png |
| Female: tan tail | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/tan-tail.png |
| Female: stripe yellow | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/stripe-yellow.png |
| Female: tan | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/tan.png |
| Female: dark yellow | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/dark-yellow.png |
| Female: back striping | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/back-striping.png |
| Female: brown | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/brown.png |
| Female: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/claws.png |
| Female: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/crest_walkeri.png |
| Female: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/crest_tubicen.png |
| Female: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/crest_cyrtocristatus.png |
| Female: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/mouth.png |
| Female: eyesockets | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/eyesockets.png |
| Female: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/eyes.png |
| Female: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/nostrils.png |
| Female: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/female/eyelids.png |
| Male: base | Body colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/base.png |
| Male: tan | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/tan.png |
| Male: feet | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/feet.png |
| Male: yellow | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/yellow.png |
| Male: red | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/red.png |
| Male: brown | Colour layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/brown.png |
| Male: claws | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/claws.png |
| Male: Walkeri crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/crest_walkeri.png |
| Male: Tubicen crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/crest_tubicen.png |
| Male: Cyrtocristatus crest | Drawn on an animal with this crest | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/crest_cyrtocristatus.png |
| Male: mouth | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/mouth.png |
| Male: eyes | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/eyes.png |
| Male: nostrils | Fixed layer | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/nostrils.png |
| Male: eyelids | Sleep and blinks | To check in game | F2.4 | MOD/textures/entity/parasaurolophus/tlw/male/eyelids.png |

### Animations

Clip file: MOD/geckolib/animations/entity/parasaurolophus.animation.json, 34 clips from the REPO model.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Limp | Low-health walk. It replaces the walk below 30 % health, a config value | Missing | F2.12 | None. Each species needs a new limp clip |
| Startled | Reaction before running | Missing | F2.12 | None |
| Guard nest | Adult guards nest and young | Missing | F2.12 | None |
| Hatch | Young comes out of the egg | Missing | F2.12 | None |
| Jump | Jump gene | Missing | F2.12 | None |
| Scratch (extra) | Idle variety. Wanted for every species | Missing | F2.12 | None |
| Walk on four legs | Moving | To check in game | F2.12 | `move.walk` |
| Walk on two legs | 1 in 4 calm walks | To check in game | F2.12 | `move.walk_upright` |
| Run on two legs | Flee | To check in game | F2.12 | `run` |
| Stand up from four legs | Change from four legs to two | To check in game | F2.12 | `quadruped_to_stand` |
| Drop to four legs | Change from two legs to four | To check in game | F2.12 | `drop_to_quadruped` |
| Idle on four legs | Standing idle | To check in game | F2.12 | `misc.idle` |
| Idle on two legs | It looks around on two legs | To check in game | F2.12 | `stood_idle` |
| Eat low plants | Hunger | To check in game | F2.12 | `eat1`, `eat_loop` |
| Eat high leaves | It stands up on two legs to reach them | To check in game | F2.12 | `eat_tall` |
| Drink | Thirst | To check in game | F2.12 | `drink` |
| Rest (lie down) | Rest need | To check in game | F2.12 | `rest` |
| Rest idle | Lying idle | To check in game | F2.12 | `restidle` |
| Sleep | Sleep need | To check in game | F2.12 | `sleep_down` |
| Get up | Stand after rest | To check in game | F2.12 | `getup` |
| Swim | Water | To check in game | F2.12 | `swim` |
| Attack (two clips) | Cornered defence | To check in game | F2.12 | `attack1`, `attack2` |
| Death | Death | To check in game | F2.12 | `dead` |
| Flinch | Hit reaction | To check in game | F2.12 | `flinch` |
| Call | Herd call | To check in game | F2.12 | `call` |
| Call 2 | Second call | To check in game | F2.12 | `call_2`. No use yet |
| Speak (extra) | Short vocal | To check in game | F2.12 | `speak` |
| Yawn | Yawn effect needs the motion | To check in game | F2.12 | `yawn` |
| Sneeze | Sneeze effect needs the motion | To check in game | F2.12 | `sneeze` |
| Sniff air | Detection | To check in game | F2.12 | `sniffair` |
| Sniff ground | Detection and idle | To check in game | F2.12 | `sniffground`. The file also has an old one, `sniffground_old` |
| Look left and right | Detection | To check in game | F2.12 | `lookleft`, `lookright` |
| Turn left and right | Head and body in a turn | To check in game | F2.12 | `turn_left`, `turn_right` (one pose each) |
| Head shake | Idle | To check in game | F2.12 | `shakehead` |
| Shake body (extra) | Idle variety | To check in game | F2.12 | `shakebody` |
| Lay eggs (nesting) | Female builds a nest and lays eggs. This species plays an idle clip | No art needed | F2.12 | Uses an idle clip |

### Sounds

Mod folder: MOD/sounds/entity/parasaurolophus/. REPO folder: dinosaurs/parasaurolophus/sounds/ (31 files).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Eat | Hunger | Missing | F2.15 | None |
| Drink | Thirst | Missing | F2.15 | None |
| Footsteps | Walking and running | Missing | F2.15 | None |
| Yawn | Yawn effect, own sound per species | Missing | F2.15 | None |
| Sneeze | Sneeze effect, own sound per species | Missing | F2.15 | None |
| Snort | Snort effect, own sound per species | Missing | F2.15 | None |
| Nest call | Adults at the nest | Missing | F2.15 | None |
| Mating call | Pair before mating | Missing | F2.15 | None |
| Hatchling sounds | Young have their own voice, not a higher-pitched adult voice | Missing | F2.15 | None |
| Call (5) | Contact calls and the warning call | Ready to import | F2.15 | call_1..5.ogg |
| Roar (3) | Threat | Ready to import | F2.15 | roar_1..3.ogg |
| Growl (5) | Warning | Ready to import | F2.15 | growl_1..5.ogg |
| Attack snarl (2) | Attack | Ready to import | F2.15 | attack_snarl_1, 2.ogg |
| Bite (3) | Attack | Ready to import | F2.15 | bite_1..3.ogg |
| Breath (3) | Calm animal | To check in game | F2.15 | ambient/breath_1..3.ogg |
| Broadcast (4) | Herd call, heard 96 blocks away | To check in game | F2.15 | vocals/broadcast/broadcast_1..4.ogg |
| Hurt (3) | Hit reaction | To check in game | F2.15 | hurt/hurt_1..3.ogg |
| Death (3) | Death | To check in game | F2.15 | death/death_1..3.ogg |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| DNA species icon (test tube, syringe, egg) | A small head of the animal on its DNA test tube, dinosaur embryo syringe and egg | Missing | F1.3 | None in the mod or REPO dna_icons. Same style as the T. rex, Triceratops and Brachiosaurus icons in REPO sprites/dna_icons: 16 × 16, the head in the lower right corner |
| Raw meat | Drop | To check in game | F2.1 | MOD/textures/item/meat/parasaurolophus_raw.png, from REPO sprites/meat/parasaurolophus/ |
| Cooked meat | Cooked drop | To check in game | F2.1 | MOD/textures/item/meat/parasaurolophus_cooked.png, from REPO sprites/meat/parasaurolophus/ |

---

## Dinosaur effects

Shared visual effects for all seven species. All of them are in Beta.
Milestone: Dinosaurs.

- **Omnivore meat effects:** the Gallimimus eats meat, so it gets blood drips and a bloody mouth.
- **Bloody claws:** all three carnivores get them (Tyrannosaurus, Velociraptor, Dilophosaurus).
- **Screen shake:** only the T. rex, Triceratops and Brachiosaurus cause it.
- **Dust trail:** 4 grey dust frames of 16×16, made by an agent (D330): one lumpy cloud that breaks up into specks, played by age. Code tints each puff 30 % paler than the ground under the foot and gives it its own size and opacity (D340).
- **Body impacts:** a death fall, a Triceratops ram and a Brachiosaurus stomp raise a burst of the dust trail frames (D404). No new art.
- **Where effects start:** mouth effects at the jaw or snout, splashes and ripples where a body part crosses the water (D339). The sprites stay the same.
- **Today in the code:** the mod has no custom particle type.

**To make (40)**

- Effects: mouth and body (22): Roar spit particle; Roar breath rings and mist; Drinking water drips; Blood drip particle; Bloody mouth overlay: Tyrannosaurus, Velociraptor (two models), Dilophosaurus, Gallimimus; Bloody claw overlay: Tyrannosaurus, Velociraptor (two models), Dilophosaurus; Plant bits particle; Foggy breath; Yawn effect; Sneeze effect; Snort effect; Camouflage look; Wound decals; Wound decal: puncture; Scar decals.
- Effects: movement (5): Footprint: small biped, large biped, quadruped, sauropod; Air trails.
- Effects: environment and sleep (13): Body coat mask: Tyrannosaurus, Velociraptor (two models), Dilophosaurus, Triceratops, Brachiosaurus (two models), Gallimimus, Parasaurolophus; Splash ring; Water ripples; Sleep Zzz; Sleep bubbles.

**To import (0)**

- Nothing.

**To fix (1)**

- Effects: movement (1): Check in game: Dust trail.

### Effects: mouth and body

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Roar spit particle | Small saliva droplets fly off the teeth, tongue and lips when a dinosaur roars, and thin strands snap between the teeth (D501) | Missing | F2.14 | None. Agent makes it (D330): droplets of 1 to 3 effect pixels and a thin strand. |
| Roar breath rings and mist | Faint, uneven rings of air leave the mouth when a T. rex, Triceratops or Brachiosaurus roars, with faint mist in cold places (D399, D502) | Missing | F2.14 | None. 3 faint ring sprites and 4 faint puff sprites of 16×16, each a short flipbook, built from the dust sprites (D340). Agent makes it (D330). |
| Drinking water drips | Water runs out of the mouth as thin strands after drinking, with a small ripple where it lands on water (D503) | Missing | F2.14 | None. Agent makes it (D330): a thin streak of 3 to 8 effect pixels and a 3-frame ripple. |
| Blood drip particle | Blood drips while a carnivore or the Gallimimus eats meat | Missing | F2.14 | None. Agent makes it (D330). |
| Bloody mouth overlay: Tyrannosaurus | Mouth turns red after eating meat | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Bloody mouth overlay: Velociraptor | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Bloody mouth overlay: Velociraptor, Sorna model | Same, for the second model | Missing | F2.16 | One grey fill-order mask on the UV map of this model: dark pixels fill first, and code makes the 4 steps (D367, audit 753). Agent makes it (D330). |
| Bloody mouth overlay: Dilophosaurus | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Bloody mouth overlay: Gallimimus | The omnivore eats meat too | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Bloody claw overlay: Tyrannosaurus | Claws turn red after an attack | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Bloody claw overlay: Velociraptor | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Bloody claw overlay: Velociraptor, Sorna model | Same, for the second model | Missing | F2.16 | One grey fill-order mask on the UV map of this model: dark pixels fill first, and code makes the 4 steps (D367, audit 753). Agent makes it (D330). |
| Bloody claw overlay: Dilophosaurus | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Plant bits particle | Leaves fall from the mouth while a herbivore eats | Missing | F2.14 | None. Agent makes it (D330). |
| Foggy breath | Breath shows in cold biomes | Missing | F2.14 | None. Agent makes it (D330). |
| Yawn effect | Tired or waking animal | Missing | F2.14 | None. Agent makes it (D330). |
| Sneeze effect | Sneeze puff | Missing | F2.14 | None. Agent makes it (D330). |
| Snort effect | Snort puff from the nostrils | Missing | F2.14 | None. Agent makes it (D330). |
| Camouflage look | Camouflage gene: hard to see while still | Missing | F2.20 | None. A texture or a code effect: artist and developer decide |
| Wound decals: bite, bruise, bruises, scratch, small scratch | A wound where a hit lands, on every Project Nublar animal (D485) | Missing | F2.16 | Agent makes it (D330) from REPO dinosaurs/_common/textures/damage_overlay_*.png (five 16 × 16 tiles). Placeholder until the artist draws the real files. |
| Wound decal: puncture | A small round hole where a shot hits and no arrow stays stuck: a trident or a Piercing arrow (D794) | Missing | F2.16 | Agent makes it (D330) from the same REPO damage_overlay_*.png tiles. Until it exists, a puncture draws with the small-scratch tile. Placeholder until the artist draws the real file. |
| Scar decals: bite, scratch, small scratch | A pale scar where a bite or scratch healed (D485) | Missing | F2.16 | Agent makes it (D330): pale recolours of the bite, scratch and small scratch tiles, cream as the Dilophosaurus scar skins. Placeholder until the artist draws the real files. |

### Effects: movement

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Footprint: small biped | Slow-fading prints (Velociraptor, Dilophosaurus, Gallimimus) | Missing | F2.14 | Prints differ by size and by quadruped or biped. Agent makes it (D330). |
| Footprint: large biped | Tyrannosaurus prints | Missing | F2.14 | None. Agent makes it (D330). |
| Footprint: quadruped | Triceratops prints | Missing | F2.14 | None. Agent makes it (D330). |
| Footprint: sauropod | Brachiosaurus prints | Missing | F2.14 | None. Agent makes it (D330). |
| Air trails | Swipe trails on arm and tail attacks | Missing | F2.14 | None. Agent makes it (D330). |
| Dust trail | Grey dust puffs behind a walking or running animal: 4 frames of 16×16, played by age. Code tints them by the ground and varies their size and opacity. Body impacts use the same frames (D404) | To check in game | F2.14 | MOD `textures/particle/dust_0.png` to `dust_3.png`, also in REPO `particles/dust/` (not committed there yet). Agent-made, lead approved the mock-up (D330, D340). No particle code yet |
| Screen shake | A T. rex, Triceratops or Brachiosaurus walks close or roars. Config can turn it off | No art needed | F2.14 | Code only |

### Effects: environment and sleep

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Body coat mask: Tyrannosaurus | Snow cover and the sand, dirt and mud coats (D370) | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Each coat colours it with its own palette. Agent makes it (D330). |
| Body coat mask: Velociraptor | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Body coat mask: Velociraptor, Sorna model | Same, for the second model | Missing | F2.16 | One grey fill-order mask on the UV map of this model: dark pixels fill first, and code makes the 4 steps (D367, audit 753). Agent makes it (D330). |
| Body coat mask: Dilophosaurus | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Body coat mask: Triceratops | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Body coat mask: Brachiosaurus | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Body coat mask: Brachiosaurus, JW model | Same, for the second model | Missing | F2.16 | One grey fill-order mask on the UV map of this model: dark pixels fill first, and code makes the 4 steps (D367, audit 753). Agent makes it (D330). |
| Body coat mask: Gallimimus | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Body coat mask: Parasaurolophus | Same | Missing | F2.16 | One grey fill-order mask on the species UV map: dark pixels fill first, and code makes the 4 steps (D367). Agent makes it (D330). |
| Splash ring | Large animal enters or moves in water | Missing | F2.14 | None. Agent makes it (D330). |
| Water ripples | Ripples when a large dinosaur is near water | Missing | F2.14 | None. Agent makes it (D330). |
| Sleep Zzz | Sleeping animal | Missing | F2.14 | None. Agent makes it (D330). |
| Sleep bubbles | Sleeping animal | Missing | F2.14 | None. Agent makes it (D330). |

**Changed since last review:** A puncture decal for a shot that leaves no stuck arrow: one new row (D794). The eight mark overlay rows move to Release 1 with taming (R04, D804). Body impacts reuse the dust trail frames, and herd footsteps reuse each species' footstep sounds, so neither adds a row (D404, D405). Each overlay row is one grey fill-order mask; code makes the 4 steps (D367). The snow cover rows became body coat masks: one mask per species serves snow and the sand, dirt and mud coats, so mud needs no row of its own and is in Beta (D370). Wet skin needs no art: it darkens the skin colour (D368). All effects are in Beta. The Gallimimus gets blood drips and a bloody mouth. Screen shake stays with the three large species. All three carnivores get bloody claws. The dust trail is agent-made dust sprites, tinted by the ground (D340). Its 4 frames are in the mod, to check in game. Wounds are in Beta, as agent-made wound and scar decals (D485).

---

## Dinosaur hover box

The look-at box that every player sees on a dinosaur. It is the same hover box as on machines and feeders (F1.10).
Milestone: Dinosaurs.

- **Icons:** the name, a coloured mood face for the contentment band, and the icon of the worst need. A reason line in plain words shows when a reason applies; code draws it, so it needs no art (D715).
- **No band words.**
- **Name:** code draws it.

**To make (2)**

- GUI (2): Mood faces (3): content, uneasy, distressed; Need icons (7): hunger, thirst, tired, lonely, stressed, hurt, threatened.

**To import (0)**

- Nothing.

**To fix (0)**

- Nothing.

### GUI

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Mood faces (3): content, uneasy, distressed | A coloured face for the contentment band. No band words | Missing | F2.17 | None |
| Need icons (7): hunger, thirst, tired, lonely, stressed, hurt, threatened | The icon of the worst need. Two icons when two needs are low | Missing | F2.17 | None |
| Hover box name text | The species name or the given name | No art needed | F2.17 | Code draws the text, as the F1.10 machine hover box. See F2.17 "Contentment" |

---

## Eggs and hatching

The egg the Egg Printer makes, the Incubator warms and the player places on the ground to hatch a baby. Also the natural egg a female lays in a nest.
Milestone: Fossil to egg (natural eggs: Dinosaurs, F2.22).

Egg model per species, from the REPO egg folders:

| Species | Egg model |
| --- | --- |
| Brachiosaurus | `round` |
| Tyrannosaurus | `tyrannosaurus` |
| Triceratops | `tall_3` |
| Gallimimus and Parasaurolophus | `normal` |
| Velociraptor and Dilophosaurus | `velociraptor` |

- **Natural (bred) eggs:** they get the colours of their species on these models.
- **Printed eggs:** one texture per egg model. Code adds a species tint.
- **Both in Beta:** natural and printed egg textures.
- **Nest:** a female builds it from vanilla blocks, so it needs no art.
- **Placed egg:** it is an entity.

**To make (17)**

- Models (2): Broken placed egg (failed hatch) (placeholder); Play ball model.
- Skins (8): Printed egg: `tall_3` model (placeholder), `normal` model (placeholder); Base egg texture for `tall_3` (Triceratops) (placeholder); Natural egg: Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus.
- Sounds (4, all placeholders): Egg wobble (rock tap); Egg crack; Hatch; Egg breaks.
- Sprites (3): Unincubated egg item (placeholder); Incubated egg item (placeholder); Play ball sprite.

**To import (2)**

- Skins (2): Natural egg: Tyrannosaurus, Velociraptor.

**To check in game (12)**

- Models (6): Egg model: Brachiosaurus, Tyrannosaurus, Triceratops, Gallimimus, Velociraptor and Dilophosaurus; Shell pieces of the opening.
- Skins (4): Printed egg: `tyrannosaurus` model, `velociraptor` model, `round` model; Crack stages.
- Effects (2): Shell bits particle; Egg-break effect (failed print).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Broken placed egg (failed hatch) | A failed hatch leaves a broken egg and remains | Placeholder | F1.9 | Stand-in (D892): MOD/models/egg/<model>_broken.json, the same egg model with its top gone |
| Play ball model | A ball that a lone juvenile plays with. The game adds the ball when this art exists (D737) | Missing | F2.22 | None |
| Egg model: Brachiosaurus | Brachiosaurus egg | To check in game | F1.9 | MOD/models/egg/round.json, made from the REPO model by tools/eggs/build_egg_assets.py |
| Egg model: Tyrannosaurus | Tyrannosaurus egg | To check in game | F1.9 | MOD/models/egg/tyrannosaurus.json, made from the REPO model by tools/eggs/build_egg_assets.py |
| Egg model: Triceratops | Triceratops egg | To check in game | F1.9 | MOD/models/egg/tall_3.json, made from the REPO model by tools/eggs/build_egg_assets.py |
| Egg model: Gallimimus | Gallimimus egg | To check in game | F1.9 | MOD/models/egg/normal.json, made from the REPO model by tools/eggs/build_egg_assets.py |
| Egg model: Velociraptor and Dilophosaurus | Velociraptor and Dilophosaurus egg | To check in game | F1.9 | MOD/models/egg/velociraptor.json, made from the REPO model by tools/eggs/build_egg_assets.py |
| Shell pieces of the opening | The egg comes apart at the hatch: 7 pieces per egg model (D895) | To check in game | F1.9 | MOD/models/egg/<model>_piece_0..6.json, cut from the egg models by tools/eggs/build_egg_assets.py. Look: docs/mockups/2026-12-16-egg-crack-apart.png |
| Baby model | Young scale from the adult | Not in Beta | F2.1 | None |
| Nest | Female builds a nest from vanilla blocks of her surroundings and lays eggs | No art needed | F2.22 | Vanilla blocks. No nest model exists |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Printed egg: `tall_3` model | Egg from the printer (Triceratops). One texture per model, tinted per species in code | Placeholder | F1.9 | MOD/textures/item/egg/tall_3_shell.png and tall_3_stamp.png. Stand-in: the stamp of `normal` over egg_normal.png (question 9) |
| Printed egg: `round` model | Egg from the printer (Brachiosaurus) | To check in game | F1.9 | MOD/textures/item/egg/round_shell.png (Egg_round.png, 16 empty pixels filled) and round_stamp.png |
| Printed egg: `normal` model | Egg from the printer (Gallimimus) | Placeholder | F1.9 | MOD/textures/item/egg/normal_shell.png and normal_stamp.png. The stamp is the artist's. Stand-in shell: Egg_round.png, the closest fit (question 9) |
| Base egg texture for `tall_3` (Triceratops) | Triceratops egg model | Placeholder | F1.9 | MOD/textures/item/egg/tall_3_shell.png. Stand-in: eggs/normal/textures/egg_normal.png, which fits the `tall_3` UV exactly (question 9) |
| Crack stages (2 or 3 overlays) | Egg cracks before it hatches | To check in game | F1.9 | MOD/textures/item/egg/<model>_crack_1.png and _crack_2.png, style B (D895): docs/mockups/2026-12-16-egg-cracks.png. Made by tools/eggs/make_cracks.py |
| Natural egg: Dilophosaurus | Laid egg: Dilophosaurus colours on the `velociraptor` model | Missing | F2.22 | None |
| Natural egg: Triceratops | Laid egg: Triceratops colours on the `tall_3` model | Missing | F2.22 | None |
| Natural egg: Brachiosaurus | Laid egg: Brachiosaurus colours on the `round` model | Missing | F2.22 | None |
| Natural egg: Gallimimus | Laid egg: Gallimimus colours on the `normal` model | Missing | F2.22 | None |
| Natural egg: Parasaurolophus | Laid egg: Parasaurolophus colours on the `normal` model | Missing | F2.22 | None |
| Printed egg: `tyrannosaurus` model | Egg from the printer (QR code look) | To check in game | F1.9 | MOD/textures/item/egg/tyrannosaurus_shell.png and tyrannosaurus_stamp.png |
| Printed egg: `velociraptor` model | Egg from the printer (Velociraptor and Dilophosaurus, tinted per species in code) | To check in game | F1.9 | MOD/textures/item/egg/velociraptor_shell.png and velociraptor_stamp.png |
| Natural egg: Tyrannosaurus | Laid egg | Ready to import | F2.22 | REPO eggs/tyrannosaurus/ TyrannosaurusEgg-texturemap.png |
| Natural egg: Velociraptor | Laid egg | Ready to import | F2.22 | REPO eggs/velociraptor/ VelociraptorEgg-pn.png |

### Animations

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Egg wobble while incubating | About 4 degrees side to side every 30 to 90 s | No art needed | F1.9 | Code-driven. Needs the pivot at the egg base (egg model rows) |
| Egg shake before hatching | 60 s shake in 3 stages before the hatch | No art needed | F1.9 | Code-driven. Same pivot |
| Egg comes apart at the hatch | The cap tips off and breaks up, the sides slump down, the baby climbs out, in about 3 s (D895) | No art needed | F1.9 | Code-driven: EggOpening |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Egg wobble (rock tap) | Egg moves in the incubator or on the ground | Placeholder | F1.9 | Stand-in: the vanilla turtle egg crack, quiet |
| Egg crack | Crack stage | Placeholder | F1.9 | Stand-in: the vanilla sniffer egg crack |
| Hatch | Young comes out | Placeholder | F1.9 | Stand-in: the vanilla sniffer egg hatch |
| Egg breaks | Failed hatch, broken placed egg or failed print | Placeholder | F1.9 | Stand-in: the vanilla turtle egg break |

### Effects

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Shell bits particle | Hatching | To check in game | F1.9 | Code-driven: vanilla item bits that take the shell texture of the egg model |
| Egg-break effect (failed print) | The egg on the printer platform breaks on a failed print | To check in game | F1.7 | Code-driven: the shell bits of the species' egg model, as the hatch. Agent makes it (D330) |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Unincubated egg item | Egg Printer output, egg before the incubator | Placeholder | F1.9 | Stand-in: the picture of the old uncracked artificial egg |
| Incubated egg item | Egg after the incubator | Placeholder | F1.9 | Stand-in: the picture of the old uncracked artificial egg |
| Play ball sprite | The play ball as an item (D737) | Missing | F2.22 | None |
| Cracked artificial egg item | Failed-print result: a print fails 10% of the time without the Leveling Sensor. The artificial egg exists only in this form | Done | F1.7 | MOD/textures/item/cracked_artificial_egg.png |

**Changed since last review:** A play ball for a lone juvenile needs a model and a sprite; the game adds the ball when they exist (D737). Printed eggs use one texture per egg model with a species tint in code. Females build nests from vanilla blocks. The artificial egg exists only as the cracked failed-print item.

---

## Fossil Processor

The first lab machine. The player puts in a fossil, water, a filter and an empty test tube, and gets a test tube of genetic material.
Milestone: Fossil to egg.

### References

- **Real-world look:** vertical rotor crushers.
  - http://www.kefid.com/v3/uploads/130702/1-130F20ZI0O9.jpg
  - http://uxacademy.in/images/IMG_1855.jpg
  - http://50.6.0.74/wp-content/themes/salegold/images/products/b-series-deep-rotor-vsi-crusher.jpg
  - http://www.kefid-machinery.com/images/stone-crusher/d-vsi-crusher-01.jpg
  - http://www.kefid.com/v3/uploads/proseo/proli_Sta/Deep-Rotor-VSI-Crusher.jpg
  - http://www.wascrusher.com//wp-content/uploads/2014/03/deep-crusher2.jpg
  - http://processcrusher.com/images/pro-img/crushing/vsi5x-crusher.jpg
- **Video behaviour:** Cloning Guide https://youtu.be/W9cMQUB4EdM 0:23-2:16.

### Art target

- **Target:** the current model and texture in the mod, not the 2022 video look.
- **Model:** MOD/geckolib/models/block/processor.geo.json.
- **Bones:** `FossilProcessor` (root, no cubes), `base`, `body`, `lid`, `tanks`, `water_port`, `power_port`, `base_tanks`, `iron_tanks`, `gold_tanks`, `diamond_tanks`.
- **No moving parts:** no part moves, and none will. The video and the original show no Processor animation.
- **Older state:** REPO machines/fossil_processor/models/Fossil_Processor.bbmodel has one group of 36 cubes and no tank bones.

**To make (5)**

- Skins (1): Chip texture swap per chip tier.
- Sounds (1): Fault: no water or worn filter.
- Sprites (3): Processor base; Processor body; Processor lid.

**To import (0)**

- Nothing.

**To fix (12)**

- Skins (4): Dye mask (check in game); Glow mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid (check in game); Dark texture (no power) (check in game); Console readout strip (check in game).
- Sounds (4): Power-on sound (check in game); Working loop (check in game); Done (confirm shared); Fault: no power (confirm shared).
- Sprites (2): Processor tanks (check in game); Processor (whole machine) (check in game).
- GUI (2): Processor screen (check in game); Empty-slot icon: fossil (check in game).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Machine model with water and power ports | The machine | Done | F1.3 | MOD/geckolib/models/block/processor.geo.json, bones `water_port`, `power_port` |
| Base, drum and lid cap as separate bones | Each placed part shows while the player builds | Done | F1.3 | Bones `base`, `body` and `lid` of MOD/geckolib/models/block/processor.geo.json (no art change). See the notes below |
| Tanks: default | Default tank look | Done | F1.3 | Bone `base_tanks` |
| Tanks: iron tier | Tank upgrade changes the look | Done | F1.3 | Bone `iron_tanks` |
| Tanks: gold tier | Tank upgrade changes the look | Done | F1.3 | Bone `gold_tanks` |
| Tanks: diamond tier | Tank upgrade changes the look (8 buckets) | Done | F1.3 | Bone `diamond_tanks` |
| Processor tanks, netherite | The look of the Processor with a Netherite Tank Upgrade | Missing | none yet | None. The model has iron, gold and diamond tank bones. With a Netherite Tank the machine shows the Diamond tanks (D816) |

Base, drum and lid cap:

- Each build step shows its placed part.
- Bone `base` is the base, `body` is the drum and `lid` is the lid cap. Bone `tanks` holds the four tank bones.

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Chip texture swap per chip tier | Every upgrade changes the look. No new part: a texture swap on an existing bone | Missing | F1.3 | None. The artist proposes the bone. Question 12 |
| Dye mask | The cap, the band under it, the foot and the trim take the dye colour. No screen frame, meter or hazard stripe | To check in game | F1.7 | MOD/textures/block/processor_dye_mask.png, made by tools/machine-looks/make_processor_looks.py --dye: a mask by code from the block texture, as for the Large Generator (D534). Agent makes it. No pixel of the texture changes. Look: docs/mockups/2026-12-08-dyes-fossil-processor.png (D539) |
| Glow mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid | These regions glow whenever the Processor has power and animate while it works. No part moves | To check in game | F1.3 | MOD/textures/block/processor_glow.png. Agent makes it (D483) with the dark texture: one map of the machine's lamp, screen, readout and tank pixels gives both the glow mask (powered: those pixels full-bright, D355) and the dark texture (no power: those pixels off). The lead checks both in game. In the mod (F1.2 Task 13, 2026-12-11): the idle drum meters are empty track, the screens move with the power, the left drum meter shows the run, the right one the tank's water in blue, and the two columns move at random while a run works (D568). |
| Dark texture (no power) | The Processor goes dark when it loses power | To check in game | F1.3 | MOD/textures/block/processor_dark.png. Agent makes it (D474, D483): the block texture darkened by code, with lamps and screens off, from the same pixel map as the glow mask. The lead checks it in game. In the mod (F1.4b Task 3, 2026-12-09): the housing is lighter, the lit pixel times 0.835 (D540). In the mod (F1.2 Task 13, 2026-12-11): the glass of the four screens and the fossil picture is black, and processor_lights_off.png is the texture with its lights off. |
| Console readout strip | While a run works, the console screen scrolls a readout in the Processor's blues; idle, it is still (D569) | To check in game | F1.2 | Agent makes it (D483, D569): MOD/textures/machine/processor_readout.png, 8 × 20, a crop of the Sequencer's readout rows recoloured to the Processor's three blues, made by tools/machine-looks/processor_readout.py. In the mod (F1.2 Task 13, 2026-12-11). |
| Block texture | Machine look | Done | F1.3 | MOD/textures/block/processor.png |

### Animations

None. The video (0:36-2:15) and the original show no Processor animation.

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Fault: no water or worn filter | Machine cannot run | Missing | F1.3 | None |
| Power-on sound | A run begins, or power comes back during a run (event `block.processor.start`) | To check in game | F1.4b | MOD/sounds/block/processor/start.ogg, from REPO machines/incubator/hydraulic_08.ogg, made by tools/machine-sounds/make_processor_sounds.py. The lead picked it by ear (D552) |
| Working loop | Machine runs (DNA Extractor Active) | To check in game | F1.4b | MOD/sounds/block/processor/run.ogg: a mix of REPO machines/_common/sounds/magnet/obj_magnet_hum_02.ogg and layer_gen_loop (Sound Files audition), made by tools/machine-sounds/make_processor_sounds.py. The lead picked the mix and its level by ear (D552) |
| Done | Run finished | Shared, artist to confirm | F1.3 | MOD/sounds/block/processor/finished.ogg, from REPO machines/_common/sounds/obj_light_circuit_on.ogg (generic) |
| Fault: no power | Machine stops with no power | Shared, artist to confirm | F1.3 | MOD/sounds/block/processor/power_down.ogg, from REPO machines/_common/sounds/obj_computerpowerdown.ogg (generic) |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Processor base | Build the processor | Missing | F1.3 | None |
| Processor body | Same | Missing | F1.3 | None |
| Processor lid | Same | Missing | F1.3 | None |
| Processor tanks | Same | To check in game | F1.4b | MOD/textures/item/processor_tanks.png, the lead's pick A (D550): a flat 16 × 16 sprite of the two tanks from the front, a short spout on each tank, made by tools/concept-render/f14b_part_sprites.py. In the mod (F1.4b Task 18, 2026-12-10): the item shows the flat sprite only in the GUI (MOD/models/item/processor_tanks_gui.json); in hand and on the ground it stays the 3D model. Approved picture: docs/mockups/2026-12-10-processor-tanks-sprite-a-approved.png. The lead checks it in game |
| Processor (whole machine) | Creative item | To check in game | F1.3 | MOD/models/item/processor_assembled.json and processor_max_upgraded.json, converted from the machine model with MOD/textures/block/processor.png |

### GUI

Screen contents follow the video. Screen art is the current GUI texture in the mod.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Processor screen | See the list below | To check in game | F1.3 | MOD/textures/gui/processor.png holds every slot, the gauge and the arrow. Check in game that each one works as in the video |
| Empty-slot icon: fossil | A faint fossil icon in the empty fossil slot | To check in game | F1.3 | MOD/textures/gui/sprites/processor/slot_fossil.png. processor.png already draws the outlines of the other empty slots (filter, bucket, test tube, tank, chip). Style reference: the Sequencer's empty-slot icons. Agent makes it from the ribcage fossil overlay (D310). |
| Water gauge fill | Animated water that rises and falls | Done | F1.3 | MOD/textures/gui/fluid_overlay.png |

Processor screen parts: filter slot, bucket slot, water gauge, fossil slot, progress arrow, 3x3 output, test tube slot, tank slot, chip slot.

**Changed since last review:** A new working loop and a power-on sound, picked by ear, are in the mod (D552). The Tanks item's flat sprite is in the mod, in the GUI only, to check in game (D550). Dye mask row added (D539). The art target is the current mod model and texture, not the 2022 video look. The Processor has no animation. Glow mask regions set. Empty fossil-slot icon row added. The tank and chip slots of the screen texture are real upgrade slots.

---

## Sequencer

The second lab machine. It reads DNA onto a drive, edits genes, and synthesises the embryo syringe.
Milestone: Fossil to egg.

### References

- **Real-world look:** Illumina HiSeq X, https://www.illumina.com/systems/sequencing-platforms/hiseq-x.html.
- **Video behaviour:** 2:16-11:12.

### Art target

- **Target:** the current model and texture in the mod.
- **Model:** MOD/geo/block/sequencer.geo.json.
- **Bones:** `Sequencer` (root), `computer`, `monitor_primary`, `mainBody`, `Door`.
- **REPO model:** machines/sequencer/Sequencer.bbmodel has the same groups, with the monitor still inside `computer`.
- **Behind the door:** inside `mainBody`, the model already has a tube tray with 16 tubes, 3 system racks and 4 chip cubes. REPO cube names: `system_rack1` to `3`, `computer_chip01` to `04`.

**To make (6)**

- Skins (1): Tank texture swap per tank tier.
- Sounds (1): Door open and close.
- GUI (4): Empty-slot icons; Soft glow on the next input; Upgrade slots: chip and tank; Motion sprites.

**To import (0)**

- Nothing.

**To fix (26)**

- Skins (4): Lit monitor while powered (check in game); Glow mask (check in game); Dark texture (check in game); Dye mask (check in game).
- Sounds (5): Sequencing complete (check in game); Synthesis complete (check in game); Start (check in game); Working loop (check in game); Fault: no power (confirm shared).
- Sprites (1): Sequencer base (check in game).
- GUI (16): Edit tab: donor rows with sliders, effect panel, chromosome grid, gender and reset buttons, colour wheel with brightness strip, number slider box, risk panel, Basic and Advanced switch, Phenotype list, preview zoom and Inspect, layer controls (check in game); Edit-tab censor static overlay (check in game); Screen frame with turning ring logo (check in game); Sequence tab (check in game); Synthesis tab (check in game); Status chip and event message (check in game).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Base, door, computer and monitor parts | Built part by part | Done | F1.4 | MOD/geo/block/sequencer.geo.json bones `Sequencer`, `Door`, `computer`, `monitor_primary`, `mainBody` |
| Door with hinge pivot | Door swings 90 degrees while the screen is open | Done | F1.4 | Bone `Door`, pivot [23.5, 13.5, -2]. The pivot sits on a vertical door edge (REPO bbmodel: origin x -7.5, door x -8 to 8) |
| Chip look per chip tier | Every upgrade changes the look. See the notes below | Done | F1.4 | Developer splits into its own bone (no art change). See the notes below |

Chip look per chip tier:

- The chip cubes are one of the two upgrade looks that use parts. The original added a computer piece per tier.
- The 4 chip cubes `computer_chip01` to `04` exist inside `mainBody`, behind the door.
- Chips that show: no upgrade 0, iron 1, gold 2, diamond 4 (D918). F1.6 builds it.

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Tank texture swap per tank tier | Every upgrade changes the look. No new part: a texture swap on an existing bone | Missing | F1.6 | None. The artist proposes the bone. Question 12 |
| Dye mask (the blue paint takes the dye colour) | Dye changes the colour of the roof, the stripes and the trim. No screen, screen frame, vent, hazard stripe or logo | To check in game | F1.4b | MOD/textures/block/sequencer_dye_mask.png. Agent made it from the blue paint, with tools/machine-looks/sequencer_looks.py (F1.4b Task 3, 2026-12-09). The lead checks it in game. Look: docs/mockups/2026-12-08-dyes-sequencer.png (D539) |
| Block texture | Machine look | Done | F1.4 | MOD/textures/block/sequencer.png |
| Lit monitor while powered | While the Sequencer works, the monitor scrolls a readout and the whole glow pulses about every 2 s. While it is idle, the glow is lit and still. Both screens have progress meters, a turn-off and a power-up (D518). The original had no glow | To check in game | F1.2 | None. Agent makes it (D517): the readout frames from the glow map, as in D483, and the pulse in code. The still glow is in the mod (the glow mask row). It lights bone `monitor_primary`. The small screen on bone `computer` gets a ring and two meters, in the texture's own colours (D518, mock-up `docs/mockups/2026-12-07-sequencer-screens-glow.html`). The lead checks it in game The readout strip is in the mod (F1.2 Task 9, 2026-12-11): MOD/textures/machine/sequencer_readout.png, 13 × 20, the artist's 7 monitor rows and 13 more rows from the mock-up maker; the motion comes in Tasks 11 and 12. In the mod (F1.2 Task 12, 2026-12-11): the readout scrolls, the meters show real progress, the small screen shows a run ring, and both screens close with the power and open again; the monitor carries the D551 gain at work too. |
| Glow mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid | These regions glow whenever the Sequencer has power and pulse while it works (D517) | To check in game | F1.4 | Agent makes it (D483) with the dark texture: one map of the machine's lamp, screen, readout and tank pixels gives both the glow mask (powered: those pixels full-bright, D355) and the dark texture (no power: those pixels off). The lead checks both in game In the mod (F1.4 Task 6, 2026-12-04): sequencer_glow.png from tools/machine-looks/sequencer_lit_map.png. In the mod (F1.4b Task 17, 2026-12-10): the tube liquid glows one step deeper in the tubes' own colours, and the monitor face 30 % brighter (D551). In the mod (F1.2 Task 9, 2026-12-11): the whole glass of the small screen is in the mask, the three meters are empty, and only the monitor face is 30 % brighter (D518, D551). |
| Dark texture (no power) | The Sequencer goes dark when it loses power | To check in game | F1.4 | Agent makes it (D474, D483): the block texture darkened by code, with lamps and screens off, from the same pixel map as the glow mask. The lead checks it in game In the mod (F1.4 Task 6, 2026-12-04): sequencer_dark.png. In the mod (F1.4b Task 3, 2026-12-09): the housing is lighter, 93 % of the lit mean (D540). In the mod (F1.2 Task 9, 2026-12-11): the glass of both screens is black (D518), and sequencer_lights_off.png is the texture with its lights off. |

### Animations

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Door open and close | 90 degrees, 10 ticks, while the screen is open | No art needed | F1.4 | Code-driven. Turns bone `Door` about Y at its pivot |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Sequencing complete | A sequencing run ends | To check in game | F1.2 | The lead's pick by ear (D567): game UI sound "Message", Sound Files/work/craft/incubator.done/pk__UI_Notif_Message/1.ogg, levelled to the D350 rules. In the mod (4a8c93a8): sounds/block/sequencer/finished.ogg |
| Synthesis complete | A synthesis job ends | To check in game | F1.2 | The lead's pick by ear (D567): game UI sound "ParkIssue Resolved", Sound Files/work/craft/incubator.done/pk__UI_Notif_ParkIssue_Resolved/1.ogg, levelled to the D350 rules. In the mod (4a8c93a8): sounds/block/sequencer/synthesis_finished.ogg, event block.sequencer.synthesis_finished |
| Door open and close | Door swings with the screen | Missing | F1.4 | None. Silent until the artist's sound exists (D517) |
| Start | Sequencing or synthesis begins | To check in game | F1.2 | The lead's pick by ear (D566): game UI sound "Tutorial Start", Sound Files/work/craft/incubator.done/pk__UI_Notif_Tutorial_Start/1.ogg, levelled to the D350 rules. In the mod (4a8c93a8): sounds/block/sequencer/start.ogg |
| Working loop | Sequencing and synthesis run | To check in game | F1.4 | REPO machines/sequencer/sounds/computersound_06.ogg (sequencer sound). In the mod (F1.4 Task 10, 2026-12-04): sounds/block/sequencer/working.ogg |
| Fault: no power | Machine stops | Shared, artist to confirm | F1.4 | REPO machines/_common/sounds/obj_computerpowerdown.ogg (generic). In the mod (F1.4 Task 10, 2026-12-04): sounds/block/sequencer/power_down.ogg |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Sequencer base | Build the sequencer | To check in game | F1.4 | MOD/textures/item/sequencer.png. Check that it shows the base |
| Sequencer door | Same | Done | F1.4 | MOD/textures/item/sequencer_door.png |
| Sequencer computer | Same | Done | F1.4 | MOD/textures/item/sequencer_computer.png |
| Sequencer monitor | Same | Done | F1.4 | MOD/textures/item/sequencer_monitor.png |

### GUI

Screen contents follow the video. Screen art is the current GUI texture in the mod.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Edit tab: donor rows with sliders | Preview with a player for scale, donor rows (colour swatch, name, %, slider), "+ Add donor" and locked rows, DNA mix bar, animal list | To check in game | F1.5 | The page uses the current frame (sequencer.png) and tab (edit_page.png). The rows and sliders have no art. Each animal's three-colour set is data, not art. Agent makes it (D310). |
| Edit tab: effect panel | Effect rows with colour bars and two colour swatches | To check in game | F1.5 | None. Agent makes it (D310). |
| Edit tab: chromosome grid | Gene bars: dim gene-group colours when locked, purple for isolated, red with a white outline for selected, a white outline under the mouse, a colour strip for each group | To check in game | F1.5 | None. Agent makes it (D310). |
| Edit tab: gender and reset buttons | Gender cycles male, female, random | To check in game | F1.5 | None. Agent makes it in the tab shape (D310). |
| Edit tab: colour wheel with brightness strip | Colour genes | To check in game | F1.5 | None. Agent makes it with a script (D310). |
| Edit tab: Phenotype list | The Phenotype gene's list (D811): row grip, pattern tick box (on and off), the lifted shadow of a dragged row, the variant colour dot. The lock note uses the existing alert chip | To check in game | F1.5 | None. Agent makes it (D310). Look: `docs/mockups/2026-12-10-sequencer-phenotype-colour.png`, pictures 1 to 3 |
| Edit tab: preview zoom and Inspect | The zoom chip ("Zoom 3x", on the existing chip frame), the Inspect corner button and the Inspect frame over the Edit page (D811) | To check in game | F1.5 | None. Agent makes it (D310). Look: `docs/mockups/2026-12-10-sequencer-phenotype-colour.png`, pictures 4 and 5 |
| Edit tab: layer controls | Pop-out colour window over the gene grid side with a close mark: large wheel, layer list (every editable layer), saturation, opacity, tint strength, "Save preset" and the preset list (D583, D584; picture C5 option B) | To check in game | F1.5 | None. Not in the video. Agent makes it (D310). |
| Edit tab: number slider box | Number genes such as Immunity | To check in game | F1.5 | None. Agent makes it (D310). |
| Edit tab: risk panel | Incubation failure chance and stat drops | To check in game | F1.5 | None. Not in the video. Agent makes it (D310). |
| Edit tab: Basic and Advanced switch | Two plain words with the cyan underline under the chosen one, and the other word a little darker (D914). F1.5b replaces the trapezoid that is in the mod | To check in game | F1.5 | edit_page.png has the trapezoid at a fixed place (x 14 to 82). The slide needs the trapezoid as a sprite of its own, and the page texture without it. Agent makes it: a crop of the trapezoid, and edit_page.png without it (D310). |
| Edit-tab censor static overlay (preview below 30 % DNA) | A light static over the solid black animal in the preview while the DNA is below 30 % | To check in game | F1.5 | None. Agent makes it: a few noise frames from a script (D310). |
| Empty-slot icons | A faint icon in each empty slot: drive, sample, leftover, water, sugar, bone matter, plant matter, bird-embryo syringe, dinosaur-embryo syringe | Missing | F1.4, F1.6 | None. Vanilla draws its empty armour slots the same way (style reference). Agent makes each icon from its item texture. The dinosaur-embryo syringe icon waits for that item sprite (D310). F1.4's drive, sample and leftover icons are in the mod (F1.4 Task 14, 2026-12-04), to check in game; the other six stay Missing for F1.5 and F1.6. The dark slot well of the Sequencer's pop-ups (slot_well) is in the mod (F1.4 Task 16, 2026-12-06), to check in game. |
| Soft glow on the next input | A soft pulsing glow around the slot, button or list that the player must use next | Missing | F1.3, F1.4 | None. A glow sprite for each shape: slot, button, panel (proposal, lead decides, D305). Agent makes it (D310). The Processor set (glow_slot_warn, glow_slot_ok, glow_arrow in MOD/textures/gui/sprites/processor/) is in the mod, to check in game. The Sequencer set (glow_slot, glow_button, glow_panel) is in the mod (F1.4 Task 14, 2026-12-04), to check in game. F1.4b makes the slot glows 35 % weaker and smaller (D540). |
| Status chip and event message | The machine state chip and the short message after an event: cut-corner frames, and the icons alert, tick, turning ring and dot | To check in game | F1.3, F1.4, F1.6 | Agent makes it (D310). The red look for "No power" and "Output full" (D533), the same frame and alert icon in #DC2828, is in the mod (F1.4b Task 9, 2026-12-10): chip_fault and icon_fault in MOD/textures/gui/sprites/processor/ and chip_alert_fault in MOD/textures/gui/sprites/sequencer/. The Processor set (chip_warn, chip_run, chip_ok, icon_warn, icon_ok, icon_run_ring, message, message_bar_ok, message_bar_water in MOD/textures/gui/sprites/processor/) is in the mod, to check in game. The Sequencer set (chip frame and icons, message frame and accents, isolated and locked badges, contrast variants) is in the mod (F1.4 Task 14, 2026-12-04), to check in game. |
| Upgrade slots: chip and tank | Slot frames with empty-slot icons for the chip and the tank, on the Synthesis tab | Missing | F1.6 | None. synth_page.png has no upgrade slots. One outlined box "Upgrades" at the bottom left, under Sugar (D915, docs/mockups/2026-12-17-synthesis-upgrade-slots-approved.png). Agent makes it, with icons from the item textures (D310). |
| Motion sprites | The light strip, read head and rung flash of the DNA helix. The run icon frames: square, circle and diamond. The pop-up outline frame. The shadow under the animal picker and the gene control | Missing | F1.4, F1.5 | None. Agent makes it. The helix light is a white recolour of dna_spiral.png (D310, D312, D316). F1.4's part (helix light, read head, rung flash, run icons, pop-up outline) is in the mod (F1.4 Task 14, 2026-12-04), to check in game; the F1.5 shadows stay Missing. |
| Screen frame with turning ring logo | All tabs: frame, three tab shapes, "PN" logo with ring arcs that turn | To check in game | F1.4 | MOD/textures/gui/sequencer.png (frame, tabs) and center_pieces.png (5 ring arcs, PN logo). REPO guis/sequencer is another set. Check in game that the rings turn |
| Sequence tab | See the list below | To check in game | F1.4 | MOD/textures/gui/sequencer.png, sequencer_page.png. Check in game that each item from the video is there |
| Synthesis tab | Four ingredient bars, embryo picture that fills, Begin and Cancel button, arrow | To check in game | F1.6 | MOD/textures/gui/synth_page.png, center_pieces.png. Check in game that each item from the video is there. The start animation and the floating embryo move these same pictures by code, with no new art (D930, docs/mockups/2026-12-17-synthesis-start-animation-approved.mp4) |
| DNA helix that grows while sequencing | Progress | Done | F1.4 | MOD/textures/gui/dna_spiral.png |
| Info card beside the 3D model | Name, time period, diet, clone stats, corner brackets | No art needed | F1.4 | Code draws the text. Agent makes the panel and the corner bracket (card_panel, card_bracket; in the mod, F1.4 Task 14, 2026-12-04) |

Sequence tab parts: drive slot, Regular and Isolated toggle, species list, Isolated gene and animal lists, input and leftover slots, DNA track.

**Changed since last review:** The red status chip for "No power" and "Output full" is in the mod, to check in game (D533). The dye mask follows the blue paint (D539), the housing of the dark texture is lighter (D540), and the lit tubes are deeper and the monitor brighter (D551); all are in the mod, to check in game. The monitor glows whenever the Sequencer has power and animates while it works. Each upgrade changes the look with a texture swap, except the chip cubes. Glow mask row added. Edit-tab censor static row added. Rows added for empty-slot icons, the soft glow on the next input, and the status chip and event message. The Basic and Advanced button is now a switch with a sliding trapezoid. Upgrade slot row added for the chip and the tank. Motion sprites row added.

---

## Egg Printer

The third lab machine. It takes the embryo syringe and bone meal and prints an egg.
Milestone: Fossil to egg.

### References

- **Real-world look:** MakerBot Replicator Mini.
  - https://pisces.bbystatic.com/image2/BestBuy_US/images/products/5661/5661223_sd.jpg
  - <https://images-na.ssl-images-amazon.com/images/I/51gXrytuclL._SX522_.jpg>
  - https://www.supplychimp.com/media/extendware/ewimageopt/media/inline/b4/6/makerbot-mp05925-replicator-mini-compact-3d-printer-957.jpg
  - https://img.grouponcdn.com/deal/35nYjBn2hc4fJwbwtJMT/vz-1666x1000/v1/c700x420.jpg
  - http://gadgetsmagazine.com.ph/wp-content/uploads/2016/04/Makerbot-Replicator-Mini.png
- **Video behaviour:** 11:12-12:21.
- **Motion:** programmatic. The original moved 3 parts in code: platform, needle and lid.

### Art target

- **Target:** the current model and texture in the mod.
- **Model:** MOD/geckolib/models/block/egg_printer.geo.json, with the cable port of REPO machines/egg_printer/models/egg_printer.bbmodel (commit `1e21d732`, D973) and its own bones `base`, `rail` and `needle`.
- **Bones:**
  - `Printer` (root).
  - `Panel`: the platform plate, 16 by 14 px, y 2.5-3.5.
  - `base` (8 cubes): the base, its own build step.
  - `Body` (18 cubes): the case, with the two side rails. They are planes at x -2.5 and x 18.5 (y 16-18, z -5 to 6).
  - `power_port` (5 cubes, under `Body`): the cable port on the back.
  - `rail`: the cross-rail, a plane at y 15.5, from x 0 to 16.
  - `needle` (under `rail`): a 1 by 2 px plane under the middle of the cross-rail (x 7.5-8.5, y 13.5-15.5).
  - `Egg` (y 3.5-13.5).
  - `Door`: the glass lid, hinge on the back top edge.
- **Platform room:** `Panel` has only 0.5 px of room below it, so it can lower 0.5 px at most.

**To make (6)**

- Skins (2): Chip texture swap per chip tier; Leveling Sensor texture swap.
- Sprites (4): Egg Printer base; Egg Printer needle; Egg Printer platform; Egg Printer body.

**To import (0)**

- Nothing.

**To fix (16)**

- Models (1): Cable port (check in game).
- Skins (7, all check in game): Emissive texture for the red and green lamps and the 2 by 3 panel; Glow mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid; Dark texture (no power); Dye mask; Glass mask; Light shades on a matching dye; Ghost egg outline (idle printer).
- Sounds (6, all check in game): Start; Done; Fault: broken egg; Lid open and close; Printing loop; Fault: no power.
- Sprites (1): Egg Printer (whole machine) (check in game).
- GUI (1): Upgrade slots: chip and Leveling Sensor (check in game).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Base and body as separate bones | Built part by part, base first | Done | F1.7 | Bones `base` and `Body`, pivot [8, 0, 0]. No art change. The base is its own build step |
| Cross-rail as its own bone | Moves along Z on the side rails for the raster. Also shows the needle build step | Done | F1.7 | Bone `rail`, pivot [8, 15.5, 0] (plane at y 15.5, x 0-16). No art change. The side-rail planes stay in `Body` |
| Needle as its own bone (child of the cross-rail) | The needle moves along X on the cross-rail | Done | F1.7 | Bone `needle` under `rail`, pivot [8, 15.5, 0]. No art change (1 by 2 px plane, x 7.5-8.5, y 13.5-15.5) |
| Platform | The egg rests on it. Build step | Done | F1.7 | Bone `Panel`, pivot [8, 0.5, 0] |
| Lid with hinge | Lid opens 60 degrees while the screen is open or an egg waits | Done | F1.7 | Bone `Door`, pivot [8, 16.62, 7.17] on the back top edge. It turns about X |
| Egg inside the printer | Egg builds from the bottom up | Done | F1.7 | Bone `Egg`, pivot [8, 0.5, 0] |
| Cable port | The power cable goes in at the back. It shows with the body part | To check in game | F1.7 | In the mod: bone `power_port` under `Body` (five cubes), and 24 texture pixels (x 110 to 127 on row 126, x 110 to 115 on row 127), from REPO machines/egg_printer/models/egg_printer.bbmodel (commit `1e21d732`, D973). Picture: `docs/mockups/2026-12-21-egg-printer-cable-port.png` |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Emissive texture for the red and green lamps and the 2 by 3 panel | The lamps and the panel glow whenever the printer has power and animate while it prints | To check in game | F1.7 | In the glow mask MOD/textures/block/egg_printer_glow.png, made by tools/machine-looks/make_printer_looks.py. Agent makes it |
| Glow mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid | These regions glow whenever the Egg Printer has power and animate while it works | To check in game | F1.7 | MOD/textures/block/egg_printer_glow.png, made by tools/machine-looks/make_printer_looks.py. Agent makes it (D483) with the dark texture: one map of the machine's lamp, screen, readout and tank pixels gives both the glow mask (powered: those pixels full-bright, D355) and the dark texture (no power: those pixels off). The lead checks both in game |
| Dark texture (no power) | The Egg Printer goes dark when it loses power | To check in game | F1.7 | MOD/textures/block/egg_printer_dark.png, made by tools/machine-looks/make_printer_looks.py. Agent makes it (D474, D483): the block texture darkened by code, with lamps and screens off, from the same pixel map as the glow mask. The lead checks it in game. The housing keeps about 84 % of its brightness (D540) |
| Chip texture swap per chip tier | Every upgrade changes the look. No new part: a texture swap on an existing bone. The original shows no change | Missing | F1.7 | None. The artist proposes the bone. Question 12 |
| Leveling Sensor texture swap | Same | Missing | F1.7 | None. The artist proposes the bone. Question 12 |
| Dye mask | The shell and the chamber walls take the dye colour. No lid frame, handle, vent or light | To check in game | F1.7 | MOD/textures/block/egg_printer_dye_mask.png, made by tools/machine-looks/make_printer_looks.py. Agent makes it: a mask by code from the block texture, as for the Large Generator (D534). No pixel of the texture changes. Look: docs/mockups/2026-12-08-dyes-egg-printer.png (D539) |
| Glass mask | The window of the lid takes a dye of its own. With no dye it is clear | To check in game | F1.7 | MOD/textures/block/egg_printer_glass_mask.png, made by tools/machine-looks/make_printer_looks.py. Agent makes it: a mask by code from the block texture, as for the Large Generator (D534). No pixel of the texture changes. Look: docs/mockups/2026-12-08-dyes-egg-printer-glass.png (D539). It fills the three empty window areas of bone `Door` |
| Light shades on a matching dye | Red lights on red, yellow on yellow, green on green, blue on light blue and cyan stay easy to see | To check in game | F1.7 | MOD/textures/block/egg_printer_shade_*.png and egg_printer_glow_*.png, one per light colour, made by tools/machine-looks/make_printer_looks.py. Agent makes it: a recolour by code of the light pixels, for the block texture, the dark texture and the glow mask (D539) |
| Ghost egg outline (idle printer) | An idle printer shows a ghost egg outline on the platform | To check in game | F1.7 | MOD/textures/block/egg_printer_ghost.png and MOD/models/item/egg_printer_ghost_egg.json, made by tools/machine-looks/make_printer_looks.py. Agent makes it by code: the plain egg of the printer model, 35 % solid (lead, 2026-12-21, D972). Picture: `docs/mockups/2026-12-21-egg-printer-ghost-egg.png` |
| Block texture | Machine look | Done | F1.7 | MOD/textures/block/egg_printer.png |

### Animations

All code-driven. Numbers are in backlog F1.7 "In scope: animation" and spec F1.7 "Animations". Each row drives a bone of the current model.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Platform lowers with progress | Print motion. The original platform sank one egg length (6.5 px) as the egg grew | No art needed | F1.7 | Code-driven. Moves bone `Panel` down with progress, 0.5 px at most (room below `Panel`) |
| Needle raster sweep | Print motion | No art needed | F1.7 | Code-driven. See the notes below |
| Lid opens and closes | Screen open or egg ready | No art needed | F1.7 | Code-driven. Turns bone `Door` about X at its pivot |
| Egg builds from the bottom up | Print progress. The egg is the species' egg model with the printed texture | No art needed | F1.7 | Code-driven. Shows bone `Egg` from its base (y 3.5) up to the build height |

Needle raster sweep:

- Code moves the needle bone along X on the cross-rail, 2 px each way.
- Code moves the cross-rail bone along Z on the side rails, 2 px each way.
- It needs the developer bone split in the Models table.

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Start | Print begins | To check in game | F1.7 | MOD/sounds/block/egg_printer/start.ogg, from 292_Notif_DialogueBox_Open (Sound Files), made by tools/machine-sounds/make_printer_sounds.py. The lead picked it by ear (D976, D978) |
| Done | Egg ready | To check in game | F1.7 | MOD/sounds/block/egg_printer/finished.ogg, from 302_Notif_DialogueBox_Finish (Sound Files), made by tools/machine-sounds/make_printer_sounds.py. The lead picked it by ear (D976, D978) |
| Fault: broken egg | 10% failed print | To check in game | F1.7 | Event `block.egg_printer.egg_break`. It plays the stand-in of the row "Egg breaks" in Eggs and hatching: the vanilla turtle egg break |
| Lid open and close | Lid hinges open | To check in game | F1.7 | MOD/sounds/block/egg_printer/lid_open.ogg, from 66_Staff_Gate_Open_03, and lid_close.ogg, from 294_Staff_Gate_Close_03 (Sound Files), made by tools/machine-sounds/make_printer_sounds.py. The lead picked them by ear (D976, D978) |
| Printing loop | Machine runs | To check in game | F1.7 | MOD/sounds/block/egg_printer/print_1.ogg and print_2.ogg, from REPO machines/_common/sounds/mechanical/obj_mechanical_01.ogg, 06 (generic) |
| Fault: no power | Machine stops | To check in game | F1.7 | MOD/sounds/block/egg_printer/power_down.ogg, from REPO machines/_common/sounds/obj_computerpowerdown.ogg (generic) |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Egg Printer base | Build the printer | Missing | F1.7 | None. Until the artist's sprite exists, the item shows a model of its piece of the machine |
| Egg Printer needle | Same | Missing | F1.7 | None. Until the artist's sprite exists, the item shows a model of its piece of the machine |
| Egg Printer platform | Same | Missing | F1.7 | None. Until the artist's sprite exists, the item shows a model of its piece of the machine |
| Egg Printer body | Same | Missing | F1.7 | None. Until the artist's sprite exists, the item shows a model of its piece of the machine |
| Egg Printer (whole machine) | Creative item | To check in game | F1.7 | MOD/textures/item/egg_printer.png (226 bytes: check quality) |

### GUI

Screen contents follow the video. Screen art is the current GUI texture in the mod.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Egg Printer screen | Bone meal gauge and slot, syringe slot, egg picture with progress lines, two output slots | Done | F1.7 | MOD/textures/gui/egg_printer.png, bonemeal_bar.png, egg.png |
| Upgrade slots: chip and Leveling Sensor | Slot frames with empty-slot icons for the chip and the Leveling Sensor | To check in game | F1.7 | MOD/textures/gui/sprites/egg_printer/slot_chip.png, slot_sensor.png. The screen draws them. Under the egg picture, side by side (the lead, 2026-12-21, D970). Picture: `docs/mockups/2026-12-21-egg-printer-screen-approved.png`. Agent makes it, with icons from the item textures (D310). |

**Changed since last review:** Rows added for the dye mask, the glass mask and the light shades (D539). The printer lamps glow whenever it has power and animate while it prints. An idle printer shows a ghost egg. The printed egg is the species' egg model with the printed texture. Glow mask row added. Upgrade slot row added for the chip and the Leveling Sensor. Cable port row added (D973). The bone split, the looks, the screen slots and the sounds are in the mod. The idle model and the printer in motion both show the looks. Nobody has seen them in the game yet.

---

## Incubator

The fourth lab machine. It warms up to 9 eggs on a leaf bed while a robotic arm turns them.
Milestone: Fossil to egg.

### References

- **Real-world look:**
  - https://farm4.staticflickr.com/3856/14507585294_1db2f47045_b.jpg
  - http://www.julienslive.com/images/lot/1319/13197_0.jpg
  - http://www.julienslive.com/images/lot/1319/13194_0.jpg
  - http://www.julienslive.com/images/lot/1319/13198_4.jpg
- **Video behaviour:** 12:21-15:05.
- **Arm:** it reaches any egg in range, with no preset positions. It turns each egg every 5 minutes.

### Art target

- **Target:** the current model and texture in the mod.
- **Model:** MOD/geo/block/incubator.geo.json.
- **Bones:**
  - `body`, `nest`, `arm_base`.
  - `cover`: the lid. It has a glass dome, a lamp cap and two small tabs on one edge.
  - Arm chain: `RoboticHand1` (base turn) → `RoboticHand2` (shoulder) → `RoboticHand3` (elbow) → `RoboticHand4` (wrist and hand) → `RoboticHand5` and `RoboticHand6` (the two claw fingers).
- **Texture:** the mod texture is the same file as REPO machines/incubator/textures/incubator_02.png.
- **REPO models:** incubator_02.bbmodel has the same arm groups, with the nest and the arm base still inside `body`. incubator_01.bbmodel and incubator_01.png are an older variant.
- **No lift post:** the current model has no lift post and no separate lamp part. Code moves `cover` straight up.

**To make (1)**

- Skins (1): Container upgrade texture swap.

**To check (29)**

- Models (3): Arm links: base turn, shoulder, elbow, wrist; Nest bed holds 9 eggs; Cable port.
- Skins (9): Dye mask; Glass mask; Light shade on a matching dye; Emissive lamp texture: base lamp, warm bulb, warmer bulb, hot bulb; Glow mask; Dark texture (no power).
- Sounds (11): Start; Lid up and down; Egg placed; Done; Fault: egg dies; Arm: swing; Arm: reach; Arm: claw; Arm: turn; Heater hum (confirm shared); Fault: no power (confirm shared).
- Sprites (1): Incubator base.
- GUI (5): Spot cue; Upgrade slots: bulb and container; Bed fills with plants; Empty plant slot sprout icon; Incubator screen.

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Arm links: base turn, shoulder, elbow, wrist | Arm reaches each egg | To check in game | F1.8 | See the pivots below. Links are 10 px in the game's model (D1063), so the arm reaches the whole nest |
| Nest bed holds 9 eggs | 9 eggs at their real bed spots, at half size (D1065) | To check in game | F1.8 | Bone `nest` |
| Cable port | A cable port on the back of the pedestal (D1066) | To check in game | F1.8 | Bone `power_port` under `body`, from REPO incubator_02.bbmodel |
| Idle model | – | No art needed | F1.8 | The Incubator does not fit one block model, as the Processor. The renderer draws it at all times |
| Two-finger claw | Grip and turn the egg | Done | F1.8 | Bones `RoboticHand5` [-2.99, 31.5, -13.99] and `RoboticHand6` [-0.01, 31.5, -13.99], a mirror pair on `RoboticHand4` |
| Base, nest, lid, arm base, arm | Built part by part | Done | F1.8 | MOD/geo/block/incubator.geo.json bones `body`, `nest`, `cover`, `arm_base`, `RoboticHand1` |
| Lid (glass dome, lamp cap, two small tabs) | The lid lifts straight up while the screen is open or the arm works | Done | F1.8 | Bone `cover`. Code moves it by translation, so no hinge is needed. The two tabs do not change the lift |
| Lamp per bulb tier | Light gets brighter with each bulb upgrade: 9, 11, 13, 15 | No art needed | F1.8 | Adapted: the lamp cap is the top cube of `cover` (10 by 10 px). The 4 emissive textures show the tier. No new part |
| Lift post | No lift post: the lid lifts without one | No art needed | F1.8 | Not in the current model. Code moves `cover` straight up |

Arm link pivots:

- `RoboticHand1` [-1.5, 19.04, 0.04]
- `RoboticHand2` [-1.5, 21.5, -2]
- `RoboticHand3` [-1.5, 31.5, -2.01]
- `RoboticHand4` [-1.5, 31.5, -12.01]

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Container upgrade texture swap (small and large) | Every upgrade changes the look. No new part: a texture swap on an existing bone | Missing | F1.8 | None. The artist proposes the bone. Question 12 |
| Dye mask | The pedestal with its ribbed middle, the arm base and the lid cap take the dye colour. No arm, nest, screen, vent, button or port | To check in game | F1.8 | MOD/textures/block/incubator_dye_mask.png. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Glass mask | The glass dome takes a dye of its own | To check in game | F1.8 | MOD/textures/block/incubator_glass_mask.png, incubator_glass_glint.png (the glints over the dyed glass, D1067). Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Light shade on a matching dye | The blue screen stays easy to see on a light blue body | To check in game | F1.8 | MOD/textures/block/incubator_shade_royal_blue.png, _dark.png, and the four incubator_glow_*_royal_blue.png. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Emissive lamp texture: base lamp | Lamp glow on the lamp cap of `cover` whenever the Incubator has power, also with no egg. The built-in lamp is the base bulb. Light 9. Colour: warm white (placeholder, the artist sets the final colour) | To check in game | F1.8 | MOD/textures/block/incubator_glow_base.png. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Emissive lamp texture: warm bulb | Same. Light 11. Colour: yellow (placeholder) | To check in game | F1.8 | MOD/textures/block/incubator_glow_warm.png. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Emissive lamp texture: warmer bulb | Same. Light 13. Colour: orange (placeholder) | To check in game | F1.8 | MOD/textures/block/incubator_glow_warmer.png. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Emissive lamp texture: hot bulb | Same. Light 15. Colour: red-orange (placeholder) | To check in game | F1.8 | MOD/textures/block/incubator_glow_hot.png. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Glow mask: screens and readouts, indicator lights, lamps and bulbs, tanks and fluid | These regions glow whenever the Incubator has power and animate while it works. The lamp follows the lamp rows | To check in game | F1.8 | MOD/textures/block/incubator_glow_*.png: the screen and the lamp. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Dark texture (no power) | The Incubator goes dark when it loses power | To check in game | F1.8 | MOD/textures/block/incubator_dark.png, incubator_lights_off.png. Agent made it, by tools/machine-looks/make_incubator_looks.py |
| Block texture | Machine look | Done | F1.8 | MOD/textures/block/incubator.png |

### Animations

All code-driven. Numbers are in backlog F1.8 "The arm" and spec F1.8 "Animations". Each row drives a bone of the current model.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Arm reach and egg turn | Turn each egg every 5 minutes | No art needed | F1.8 | Code-driven. See the notes below |
| Lid lifts and lowers | Up while the screen is open or the arm works. It is up before the arm reaches | No art needed | F1.8 | Code-driven. Moves `cover` straight up 16 px with a sine ease over 20 ticks, and lowers it the same way |
| Arm settle shake | Small shake after the arm turns | No art needed | F1.8 | Code-driven. A small shake of the `RoboticHand1` turn. `arm_base` stays still |
| Claw open and close | Grip the egg. Opens while the arm reaches, closes on the egg, opens at release | No art needed | F1.8 | Code-driven. Turns `RoboticHand5` and `RoboticHand6` about Y in opposite directions |

Arm reach and egg turn:

- `RoboticHand1` turns about Y.
- `RoboticHand2` and `RoboticHand3` make the two-link reach.
- `RoboticHand4` aims the hand, rolls the egg to another face and turns it to its new direction.

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Start | Heater turns on | To check in game | F1.8 | MOD/sounds/block/incubator/start.ogg. The lead's pick by ear (D1069) |
| Lid up and down | Lid lifts and lowers | To check in game | F1.8 | MOD/sounds/block/incubator/lid_open.ogg, lid_close.ogg. The lead's pick by ear (D1069) |
| Egg placed | Player puts an egg on the bed | To check in game | F1.8 | MOD/sounds/block/incubator/egg_placed.ogg. The lead's pick by ear (D1069) |
| Done | Egg ready | To check in game | F1.8 | MOD/sounds/block/incubator/egg_done.ogg. The lead's pick by ear (D1069) |
| Fault: egg dies | No power or no plant matter for 5 minutes | To check in game | F1.8 | MOD/sounds/block/incubator/egg_dies.ogg. The lead's pick by ear (D1069) |
| Arm: swing | The arm swings out, and back | To check in game | F1.15 | MOD/sounds/block/incubator/arm_swing.ogg, from Freesound 178147 (CC0). The lead's pick of 2026-12-29 (PT57) |
| Arm: reach | The arm reaches over an egg, and folds | To check in game | F1.15 | MOD/sounds/block/incubator/arm_reach.ogg, from Freesound 532695 (CC0). The lead's pick of 2026-12-29 (PT57) |
| Arm: claw | The claw closes, and opens | To check in game | F1.15 | MOD/sounds/block/incubator/arm_grip.ogg, from Freesound 824121 (CC0). The lead's pick of 2026-12-29 (PT57) |
| Arm: turn | The arm turns an egg | To check in game | F1.15 | MOD/sounds/block/incubator/arm_turn.ogg, from Freesound 532695 (CC0). The lead's pick of 2026-12-29 (PT57) |
| Heater hum | Incubating | Shared, artist to confirm | F1.8 | REPO machines/_common/sounds/magnet/obj_magnet_hum_01.ogg, 02 (generic). In the mod as hum_1.ogg and hum_2.ogg, played at 40 % volume (D1070) |
| Fault: no power | Heater stops | Shared, artist to confirm | F1.8 | REPO machines/_common/sounds/obj_computerpowerdown.ogg (generic). In the mod as power_down.ogg |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Incubator base | Build the incubator | To check in game | F1.8 | MOD/textures/item/incubator.png. Check that it shows the base |
| Incubator nest | Same | Done | F1.8 | MOD/textures/item/incubator_nest.png |
| Incubator lid | Same | Done | F1.8 | MOD/textures/item/incubator_lid.png |
| Incubator arm base | Same | Done | F1.8 | MOD/textures/item/incubator_arm_base.png |
| Incubator arm | Same | Done | F1.8 | MOD/textures/item/incubator_arm.png |
| Incubator lift | No lift build step | No art needed | F1.8 | The current model has no lift part, so the build has no lift step. The video shows one (12:45) |

### GUI

Screen contents follow the video. Screen art is the current GUI texture in the mod.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Spot cue: green and red square with check and cross | Under the held egg: green where it can go, red where it cannot (D1060) | To check in game | F1.8 | MOD/textures/gui/sprites/incubator/cue_*.png. Agent made it (D310) |
| Upgrade slots: bulb and container | Slot frames with empty-slot icons for the bulb and the container | To check in game | F1.8 | MOD/textures/gui/sprites/incubator/slot_bulb.png, slot_container.png. Agent made it (D310) |
| Bed fills with plants | The bed in the pane fills with plants as plant matter goes in, as in 1.12: bare wood, then dark green, then leaves | To check in game | F1.8 | Drawn in the game by code (`LeafPattern`), one plant matter per tick, with its own pattern for each Incubator (D1071). No file is needed. Check that it matches the 1.12 effect |
| Empty plant slot sprout icon | Plant slot when empty | To check in game | F1.8 | In MOD/textures/gui/incubator.png, bottom left of the bed pane beside the plant bar |
| Incubator screen | Leaf bed pane, egg markers, plant matter icon and bar | To check in game | F1.8 | MOD/textures/gui/incubator.png. Check in game that each item from the video is there |

**Changed since last review:** Rows added for the dye mask, the glass mask and the light shade (D539). The lid lifts straight up with no lift post, and the build has no lift step. The lamp cap shows the bulb tier with 4 emissive textures. The claw opens and closes on each egg. The lamp glows whenever powered, in a placeholder colour per tier. Glow mask row added. Upgrade slot row added for the bulb, the container and the plant tank.

---
## Machine shared parts

Screen parts, sounds and looks that all four lab machines share. Each machine's own screen is listed under its machine.
Milestone: Fossil to egg.

**To make (2)**

- Sounds (2): Part placed; Upgrade installed.

**To import (0)**

- Nothing.

**To fix (11)**

- GUI (11): Pop-up slot dialog (check in game); Power symbol: powered and unpowered (check in game); Status bar on the left of each machine screen (check in game); Status panel: frame, bar track and bar fill (check in game); Hover box frame (check in game); Linked-machine tabs (4 machines, active and inactive) (check in game); Slider: track and handle, normal and highlighted (check in game); Dropdown arrows: up and down (check in game); Button frame: normal, highlighted and inactive (check in game); Scroll bar: track and thumb, normal and highlighted (check in game); Text box frame: normal and focused (check in game).

### GUI

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Pop-up slot dialog | "Insert Hard Drive", "Insert Genetic Material", "Collect Leftover Item" | To check in game | F1.10 | MOD/textures/gui/sprites/machine/slot_dialog.png. Agent makes it (D310). |
| Power symbol: powered and unpowered | Shows whether a machine has power, as the dot at the left of the status panel above it (not on the machine body, D476) | To check in game | F1.10 | MOD/textures/gui/sprites/machine/power_on.png and power_off.png. 2 icons, 8 × 8. The unpowered icon has another shape, not only another colour. Agent makes it (D310). |
| Status bar on the left of each machine screen | The green height is the stored energy. A red tick at the top shows that the machine runs | To check in game | F1.10 | MOD/textures/gui/sprites/machine/status_bar.png, status_bar_fill.png and status_bar_tick.png. No screen texture holds it. Frame 8 px wide, nine-sliced to the screen height (8 × 222 on the Processor screen); green fill 3 px wide; red tick 3 × 2. Start values from the 2022 video. Agent makes it (D310). |
| Status panel: frame, bar track and bar fill | The panel that floats above each machine | To check in game | F1.10 | MOD/textures/gui/sprites/machine/status_panel.png, panel_bar_track.png and panel_bar_fill.png. Frame 16 × 16 nine-slice (border 4); track 8 × 3 nine-slice; fill 4 × 3 tile; bars 40 × 3 in the panel (start value). Sequencer style. Agent makes it (D310). |
| Hover box frame | The look-at box on machines, generators, feeders (F3.5) and dinosaurs (F2.17) | To check in game | F1.10 | MOD/textures/gui/sprites/machine/hover_box.png. 16 × 16 nine-slice (border 4). Sequencer style, not the vanilla tooltip frame. Agent makes it (D310). |
| Item tooltip frame and background, one pair per item family (8) | The tooltip of every mod item takes its family colour: Fossils, Amber, DNA, Syringes, Eggs, Machines, Upgrades, Power and fences (D592, set B) | To check in game | F1.4c | MOD/textures/gui/sprites/tooltip/<family>_background.png and _frame.png, vanilla pair recoloured by tools/gui-sprites/make_tooltip_sprites.py |
| Linked-machine tabs (4 machines, active and inactive) | Change machines without leaving the screen. A row along the top-left outside edge of the screen | To check in game | F1.10 | REPO guis/tabs/ (8 PNG, active 28 × 23, inactive 28 × 20), copied unchanged to MOD/textures/gui/sprites/machine/tab_<machine>_active.png and tab_<machine>_inactive.png. No new art |
| Slider: track and handle, normal and highlighted | Every slider on a machine screen, for example the Edit-tab donor and gene sliders | To check in game | F1.10 | MOD/textures/gui/sprites/widget/slider.png, slider_highlighted.png, slider_handle.png and slider_handle_highlighted.png. REPO guis/sequencer/buttons_loading_bars.png (slanted cyan and dark-blue bars) is the style reference for the Sequencer set. Each other machine screen gets its own set in the colours and shapes of its own screen texture and approved mock-up (D513). Agent makes it (D310). |
| Dropdown arrows: up and down | The open and close arrows of the species and animal dropdowns | To check in game | F1.10 | MOD/textures/gui/sprites/widget/dropdown_up.png and dropdown_down.png. REPO guis/sequencer/buttons_loading_bars.png (slanted cyan and dark-blue bars) is the style reference for the Sequencer set. Each other machine screen gets its own set in the colours and shapes of its own screen texture and approved mock-up (D513). Agent makes it (D310). |
| Button frame: normal, highlighted and inactive | Machine screen buttons, for example Begin and Cancel (with a green ready state) and the gene buttons | To check in game | F1.10 | MOD/textures/gui/sprites/widget/button.png, button_highlighted.png and button_disabled.png. Shape: the 45° tab trapezoid of MOD/textures/gui/sequencer.png, or 45° cut corners, with no round ends. REPO guis/sequencer/buttons_loading_bars.png (slanted cyan and dark-blue bars) is the style reference for the Sequencer set. Each other machine screen gets its own set in the colours and shapes of its own screen texture and approved mock-up (D513). Agent makes it (D310). |
| Scroll bar: track and thumb, normal and highlighted | Lists that grow, for example the Sequencer species, gene and animal lists | To check in game | F1.10 | MOD/textures/gui/sprites/widget/scroll_track.png, scroll_thumb.png and scroll_thumb_highlighted.png. A thin bar at the right edge of the list. REPO guis/sequencer/buttons_loading_bars.png is the style reference for the Sequencer set. Each other machine screen gets its own set in the colours and shapes of its own screen texture and approved mock-up (D513). Agent makes it (D310). |
| Text box frame: normal and focused | Search and number boxes on machine screens | To check in game | F1.10 | MOD/textures/gui/sprites/widget/text_box.png and text_box_focused.png. REPO guis/sequencer/buttons_loading_bars.png (slanted cyan and dark-blue bars) is the style reference for the Sequencer set. Each other machine screen gets its own set in the colours and shapes of its own screen texture and approved mock-up (D513). Agent makes it (D310). |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Part placed | Player adds a part to a machine | Missing | F1.3, F1.4, F1.7, F1.8 | None. Each machine may get its own sound from the artist (D470). Until it exists, the normal block place sound plays |
| Upgrade installed | Player right-clicks an upgrade onto a machine | Missing | F1.3, F1.4, F1.7, F1.8 | None. Each machine may get its own sound from the artist (D470). Until it exists, the normal block place sound plays |

---

## Lab items

The small items of the cloning chain: syringes, test tubes, DNA labels, filters, chips, bulbs, drives, tanks and the fossil pouch. Machine part sprites are under each machine.
Milestone: Fossil to egg.

Not in Beta:

- No Identification Tag. Sequencing identifies amber DNA.
- No extra tiers: no emerald tank and no Ender SSD. The Netherite Tank Upgrade works in the Processor (D816); the Processor has no netherite tank model and shows the Diamond tanks.
- No lysine item.
- No DNA label sprite on the tube. The DNA percent shows only in the tooltip.

**To make (6)**

- Sprites: syringes, tubes and labels (4): Syringe with dinosaur embryo; Test tube: Unidentified DNA look, Identified DNA look, Full DNA look.
- Fossil pouch (2): Fossil pouch item (placeholder: agent makes it, the artist replaces it); Fossil pouch screen (placeholder: agent makes the strap banner look, the artist replaces it).

**To import (1)**

- Sprites: upgrades and drives (1): Netherite tank upgrade.

**To fix (1)**

- Sprites: upgrades and drives (1): Leveling sensor (check in game).

### Sprites: syringes, tubes and labels

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Syringe with dinosaur embryo | Synthesis output. A look of its own, apart from the bird Embryo Syringe | Missing | F1.6 | None. No sprite in the mod, REPO or the 1.12 mod is this item: REPO `_old/syringe_embryo.png` is the 1.12 bird texture, REPO `syringe/syringe_embryo.png` is the bird Embryo Syringe (D821), and REPO `syringe/SyringeEmbryo.png` is a variant of it. The artist makes it. Until then F1.6 uses the Embryo Syringe with a pale yellow fill (docs/mockups/2026-12-17-dino-embryo-syringe-sprite.png, D916) |
| Test tube: Unidentified DNA look | DNA state of an amber tube | Missing | F1.1 | None |
| Test tube: Identified DNA look | DNA state of a fossil tube | Missing | F1.1 | None |
| Test tube: Full DNA look | DNA state after synthesis | Missing | F1.1 | None |
| Lysine item | Lysine comes from food only: chicken and eggs | Not in Beta | F2.20 | None |
| Identification Tag item | Sequencing identifies amber DNA, so no tag | Not in Beta | F1.2 | None |
| Tag on a test tube (overlay) | Tagged tube look. No tag in Beta | Not in Beta | F1.2 | None |
| Tag on a syringe (overlay) | No tag in Beta | Not in Beta | F1.2 | None |
| Syringe, empty | Draw DNA from animals | Done | F1.2 | MOD/textures/item/syringe.png |
| Syringe with blood (DNA) | DNA from an animal | Done | F1.2 | MOD/textures/item/syringe_blood.png |
| Syringe with blue blood | Donor with blue blood: Squid, Spider, Cave Spider, Nautilus (D590). Recolour of the red fill by script | To check in game | F1.4c | MOD/textures/item/syringe_blood_blue.png (tools/item-sprites/make_syringe_fills.py) |
| Syringe with glowing blue blood | Glow Squid donor (D590). Blue fill, full bright in the dark | To check in game | F1.4c | MOD/textures/item/syringe_blood_glow.png, syringe_fill_glow.png (the fill mask) |
| Syringe with pale yellow blood | Insect donor: Bee, Silverfish (D590, D813) | To check in game | F1.4c | MOD/textures/item/syringe_blood_yellow.png |
| Embryo Syringe (bird or turtle embryo) | Embryo from a chicken or turtle. Synthesis input. One item for all donors | Done | F1.4c | REPO sprites/syringe/syringe_embryo.png, the new set: the syringe of the set with a pink fill (lead, 2026-12-12, "Sprite 4", D821). It replaces MOD/textures/item/syringe_embryo.png, which is the 1.12 texture today |
| Test tube, empty | Processor input | Done | F1.3 | MOD/textures/item/test_tube.png |
| Test tube with genetic material | Processor output | Done | F1.3 | MOD/textures/item/test_tube_full.png |

- **Amber tubes:** an amber tube always keeps the Unidentified look. Only the Sequencer drive names its species, so its DNA becomes Identified only on the drive.
- **Embryo Syringe tooltip:** the tooltip names the donor.

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Syringe draw | Syringe takes DNA or an embryo from an animal (F1.2). No sound of its own | No art needed | F1.2 | An existing vanilla sound plays. The animal hurt sound is vanilla |

### Sprites: upgrades and drives

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Netherite tank upgrade | Sequencer tank 300%; Processor tank 12 buckets (D816) | Ready to import | F1.10 | REPO sprites/machine_upgrades/NetheriteTankUp. F1.10 registers the item and imports the sprite; F1.6 gives it its use. F1.4c gives it its use in the Processor |
| Leveling sensor | Removes the broken-egg chance | To check in game | F1.7 | MOD/textures/item/leveling_sensor.png, from REPO sprites/machine_upgrades/LevelingSensor.png |
| Filters: iron, gold, diamond | Processor filter | Done | F1.3 | MOD/textures/item/iron_filter.png, gold_filter.png, diamond_filter.png |
| Computer chips: iron, gold, diamond | Faster machine | Done | F1.10 | MOD/textures/item/*_computer_chip.png |
| Bulbs: warm, warmer, hot | Incubator bulb | Done | F1.8 | MOD/textures/item/warm_bulb.png, warmer_bulb.png, hot_bulb.png |
| Hard drive | Sequencer drive | Done | F1.4 | MOD/textures/item/hard_drive.png |
| SSD | Faster drive | Done | F1.4 | MOD/textures/item/ssd.png |
| Tank upgrades: iron, gold, diamond | Processor and sequencer tanks | Done | F1.3 | MOD/textures/item/*_tank_upgrade.png |
| Container upgrades: small, large | Incubator, 150 and 200 plant matter | Done | F1.8 | MOD/textures/item/small_container_upgrade.png, large_container_upgrade.png |
| Drill extractor parts, tablet, tracking beacon | Not in Beta | Not in Beta | F1.12 | REPO sprites/machine_upgrades, tablet, tracking_beacon |

### Tablet model and animations

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Tablet: animated in-hand model and its clips | The tablet in the player's hand (D727). The tablet is accepted only with this approved, working model | Not in Beta | Unassigned backlog | None. New art for the artist |

### Fossil pouch

The pouch has 27 slots.

- It picks up fossils and amber by itself from any inventory slot and merges equal fossils (same species, piece, quality and biome group).
- The player can also put fossils and amber in by hand: in the pouch screen, or with a click on the pouch as on a bundle. A right click on the pouch takes one stack out.
- Use on a Fossil Processor moves the fossils into its input. No hopper reaches the pouch: it is an item.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Fossil pouch item | Collect fossils | Placeholder | F1.1 | None. Agent makes it (D451): a 16 × 16 sprite, drafted, then snapped to the pixel grid and at most 12 colours by code. The lead approves it in game. `MOD/textures/item/fossil_pouch.png`. The row stays open for the artist to replace it. Placeholder: the agent-made look stands in until the artist draws the real file. |
| Fossil pouch screen (27 slots) | View the contents, take fossils out and put fossils in | Placeholder | F1.1 | Agent makes it (D310, D481): a leather panel, about 188 × 178 GUI pixels (start value). The title "Fossil Pouch" sits on a stitched, riveted leather strap that runs past both sides and folds back into notched tails. A second strap labels the player inventory. The slots sit in sunk light-tan trays with thin cream grid lines, so the dark-outlined fossil sprites stand out. Vanilla font and slot size. No fullness bar. Reference mock-up: `build/concept/m1-decisions/round3/` design 1. The lead checks it in game. Placeholder: the agent-made look stands in until the artist draws the real file. |

**Changed since last review:** No Identification Tag or tag overlays. Amber tubes stay Unidentified until the Sequencer drive. No extra tank or SSD tiers. No lysine item. No DNA label sprite. Syringe draw uses a vanilla sound. The bird Embryo Syringe takes the asset repo's new-set sprite (D821). The dinosaur-embryo syringe needs a new sprite. An agent makes the fossil pouch sprite, and the artist may replace it. No hopper reaches the pouch. Pouch stacks keep biome groups apart.

---

## Fossils and amber

Fossil ore in stone, sandstone and deepslate, amber ore, and the items they drop. The ore shows the bone piece and its quality before the player mines it. Fresh pieces from a dead dinosaur are here too.
Milestone: Fossil to egg (fresh drops and soft tissue: Dinosaurs, F2.1).

**To make (12)**

- Skins, ore overlays (7): Special piece: Tyrannosaurus tooth, Velociraptor toe claw, Triceratops horn; Generic pelvis (placeholder: T. rex pelvis art); Generic tail (placeholder: old T. rex tail art); Generic foot; Generic spine.
- Sprites: items (5): Tyrannosaurus tooth: fresh drop; Velociraptor toe claw: fresh drop; Triceratops horn: fresh drop; Triceratops teeth: fresh drop; Soft tissue.

**To import (8)**

- Skins, ore overlays (5): Skull: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus.
- Sprites: items (3): Skull items, 6 species; Amber; Fresh bone items.

**To fix (2)**

- Skins, ore overlays (2): Skull: Parasaurolophus; Amber ore (check in game).

### Skins and textures: ore overlays

Mod folder: MOD/textures/block/fossil_overlay/. The overlay sits on the vanilla stone texture.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Special piece: Tyrannosaurus tooth | Special piece | Missing | F1.1 | None |
| Special piece: Velociraptor toe claw | Special piece | Missing | F1.1 | None |
| Special piece: Triceratops horn | Special piece | Missing | F1.1 | None |
| Generic pelvis | Pelvis piece of every species except the T. rex | Placeholder | F1.1 | Stand-in by the lead's order (D446): the T. rex pelvis art, three looks, copied to `MOD/textures/block/fossil_overlay/common/generic/{fresh,fragmented,fossilized}/pelvis.png` (F1.1 makes the copies). An artist's generic pelvis replaces the three files |
| Generic foot | Foot piece. No species other than the T. rex has a foot block until it exists | Missing | F1.1 | None. No shared sprite exists. The files in common/ are old T. rex copies or empty: common/foot.png is T. rex art. No generic foot in REPO _common |
| Generic spine | Spine piece. No species has a spine block until it exists | Missing | F1.1 | None. No shared sprite exists. The files in common/ are old T. rex copies or empty: common/spine.png is an old T. rex copy. No generic spine in REPO _common |
| Quality looks: fragmented, poor, common, pristine | Ore shows its quality | Done | F1.1 | Fragmented, Common and Pristine have their own files. Poor: agent makes it (D450, D480): a Poor overlay for every bone file, made by code in datagen from its Common file: the Common bone broken in two: a break across the bone at its centre, about 20° off square to its long axis, shows the host stone, and one piece moves 1 px where it has room (break angle, gap and move are start values). Path `fossil_overlay/<folder>/poor/` in the generated resources. An artist's Poor file replaces it (D473). Done (lead, 2026-12-16). |
| Amber ore | Amber. Each amber ore shows its own host stone (stone, deepslate, sandstone) with a see-through amber layer on top | To check in game | F1.1 | In the mod (f13f0164): `MOD/textures/block/fossil_overlay/amber/amber_ore_layer.png`, the amber pixels of REPO blocks/amber_ore/textures/amber_ore.png (D452), one layer for stone, deepslate and sandstone |
| Skull: Velociraptor | Species skull piece | Ready to import | F1.1 | REPO sprites/fossils_bones/velociraptor/ |
| Skull: Dilophosaurus | Species skull piece | Ready to import | F1.1 | REPO sprites/fossils_bones/dilophosaurus/ |
| Skull: Triceratops | Species skull piece | Ready to import | F1.1 | REPO sprites/fossils_bones/triceratops/. The mod triceratops/ files are T. rex copies |
| Skull: Brachiosaurus | Species skull piece | Ready to import | F1.1 | REPO sprites/fossils_bones/brachiosaurus/ |
| Skull: Gallimimus | Species skull piece | Ready to import | F1.1 | REPO sprites/fossils_bones/gallimimus/ |
| Skull: Parasaurolophus | Species skull piece | To check in game | F1.1 | MOD/textures/block/fossil_overlay/parasaurolophus/ (fresh, fragmented, fossilized), from REPO sprites/fossils_bones/parasaurolophus/ |
| Skull: Tyrannosaurus | Special piece with species art | Done | F1.1 | tyrannosaurus_rex/ (fresh, fragmented, rex_skull) |
| Generic arm | Other bones use generic art | Done | F1.1 | `MOD/textures/block/fossil_overlay/common/biped/` (bipedal arm), byte-equal to REPO sprites/fossils_bones/_common |
| Generic leg | Other bones use generic art | Done | F1.1 | `MOD/textures/block/fossil_overlay/common/biped/` (bipedal leg, sickle-claw leg) and `common/quadruped/`, byte-equal to REPO _common |
| Generic ribcage | Other bones use generic art | Done | F1.1 | `MOD/textures/block/fossil_overlay/common/generic/` (ribcage), byte-equal to REPO _common |
| Generic tail | Tail piece of every species | Placeholder | F1.1 | Stand-in: the old T. rex tail, one file in all three looks (`MOD/textures/block/fossil_overlay/common/generic/{fresh,fragmented,fossilized}/tail.png`, byte-equal to REPO sprites/fossils_bones/tyranosaurus/tyrannosaurus_tail.png). The artist draws a generic tail in three looks |
| Generic neck | Every species has a neck piece | Done | F1.1 | `MOD/textures/block/fossil_overlay/common/generic/` (neck) and `common/sauropod/`, byte-equal to REPO _common |
| Generic, trace and terracotta fossils | Not selected for Beta | Not in Beta | F1.1 | REPO blocks/fossils/textures/ |

### Sprites: items

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Fourth quality look for each piece | Beta has 4 qualities. REPO has 3 looks | Done | F1.1 | Agent makes it (D450): the fossil item draws the overlay file, so the Poor overlay of the "Quality looks" row is the Poor item sprite. Done (lead, 2026-12-16). |
| Tyrannosaurus tooth: fossil item | Special piece item | No art needed | F1.1 | The fossil item draws the ore overlay file: see "Special piece: Tyrannosaurus tooth" |
| Velociraptor toe claw: fossil item | Special piece item | No art needed | F1.1 | The fossil item draws the ore overlay file: see "Special piece: Velociraptor toe claw" |
| Triceratops horn: fossil item | Special piece item | No art needed | F1.1 | The fossil item draws the ore overlay file: see "Special piece: Triceratops horn" |
| Tyrannosaurus tooth: fresh drop | Special drop | Missing | F2.1 | None |
| Velociraptor toe claw: fresh drop | Special drop | Missing | F2.1 | REPO _common has a sickle-claw leg, not a claw item |
| Triceratops horn: fresh drop | Special drop | Missing | F2.1 | None |
| Triceratops teeth: fresh drop | Special drop | Missing | F2.1 | None |
| Soft tissue | Remains give DNA | Missing | F2.1 | None |
| Generic pelvis item, 3 looks (fresh, fossilized, fragmented) | Pelvis item of every species except the T. rex | No art needed | F1.1 | The item draws the overlay file: the T. rex pelvis stand-in of the "Generic pelvis" row (D446). The artist draws one set for both |
| Skull items, 6 species | Special piece items | Ready to import | F1.1 | REPO sprites/fossils_bones/<species>/ |
| Amber | Amber item | Ready to import | F1.1 | REPO sprites/amber/amber.png |
| Fresh bone items | Drop from a dead dinosaur | Ready to import | F2.1 | Fresh sprites in REPO sprites/fossils_bones/ |
| Generic fossil pieces, 3 looks each | Fossil items | Done | F1.1 | The fossil item draws the overlay file: `MOD/textures/block/fossil_overlay/common/`, byte-equal to REPO sprites/fossils_bones/_common |
| Pelvis item: Tyrannosaurus | T. rex pelvis item | Done | F1.1 | The fossil item draws the overlay file: `MOD/textures/block/fossil_overlay/tyrannosaurus_rex/{fresh,fragmented,fossilized}/tyrannosaurus_pelvis.png` |
| Skeleton exhibits | After Beta | Not in Beta | F1.1 | REPO assets/skeletons |

---

## Lab power

The Basic Generator and the power conduit that run the four lab machines and a first paddock.
Milestone: Fossil to egg.

**To make (10)**

- Models (3): Power Cable block (placeholder); Gold Power Cable block, texture and item (placeholder); Power Cable item: cable spool sprite.
- Skins (2): Conduit texture (placeholder); Basic Generator flame glow and smoke.
- Sounds (3): Generator start; Generator running loop; Generator stop or out of fuel.
- Sprites (2): Basic Generator item; Conduit item (placeholder).

**To import (0)**

- Nothing.

**To fix (5)**

- Models (1): Basic Generator (check in game).
- Skins (3, all check in game): Basic Generator texture; Creative Generator textures; Basic Generator dye mask.
- GUI (1): Basic Generator screen (check in game).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Power Cable block | Links machines for power and tabs | Placeholder | F1.11 | Agent placeholder in the mod (D511): a 4 px core and arms, generated by the model provider. Next to a Basic Generator the arm reaches into its block on all six sides (D555, F1.4b). To check in game. Artist makes the final. Other mods' cables also work |
| Gold Power Cable block, texture and item | The second conduit tier: less loss per block | Placeholder | F1.4c | The conduit's placeholder model on the vanilla gold block texture (D511, D823). Artist makes the final |
| Power Cable item: cable spool sprite (16×16) | The item of the Power Cable in the hand and the inventory (D891) | Missing | F1.4d | Artist. Today the item draws the block model. Nearest: the fence wire spools, REPO sprites/cables/spool.png |
| Basic Generator | Burns furnace fuel | To check in game | F1.11 | In the mod (da145e80): MOD/models/block/basic_generator.json, converted from REPO machines/basic_power_generator/models/tbl/power_generator_basic.tbl by tools/dcm2bb/tbl2blockmodel.py |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Conduit texture | Conduit look | Placeholder | F1.11 | The placeholder uses the vanilla copper block texture (D511). To check in game. Artist makes the final |
| Basic Generator texture | Machine look | To check in game | F1.11 | In the mod (da145e80): MOD/textures/block/basic_generator.png, copied unchanged from REPO machines/basic_power_generator/textures/basic_power_generator.png |
| Creative Generator textures | Creative Generator look: a plain cube, as in 1.12.2 | To check in game | F1.11 | The five 1.12 textures `Dumb-Code/ProjectNublar` branch `master`, src/main/resources/assets/projectnublar/textures/blocks/coal_generator_bottom.png, coal_generator_front.png, coal_generator_left.png, coal_generator_right.png, coal_generator_top.png. The 1.12 cube model models/block/creative_power.json (parent block/cube) puts bottom on the down and south faces, top up, front north, left east and right west. The item uses the block model |
| Basic Generator flame glow and smoke | The flame glows while it burns. A smoke puff rises every 2 s. Light 13 | Missing | F1.11 | Smoke and light are in the mod (da145e80: vanilla smoke particle every 2 s; light 13 from Task 4). Still missing: an emissive flame texture for the glow |
| Basic Generator dye mask | The black frame takes the dye colour. No control panel, side vent or handle | To check in game | F1.7 | MOD/textures/block/basic_generator_dye_mask.png, made by tools/machine-looks/make_generator_dye.py. Agent makes it: a mask by code from the block texture, as for the Large Generator (D534). No pixel of the texture changes. Look: docs/mockups/2026-12-08-dyes-basic-generator.png (D539) |

### Sounds

Generators get sounds of their own.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Generator start | Fuel lit | Missing | F1.11 | None |
| Generator running loop | Running | Missing | F1.11 | None. REPO machines/_common/sounds/mechanical/ is generic |
| Generator stop or out of fuel | Stops | Missing | F1.11 | None. REPO obj_computerpowerdown.ogg is generic |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Basic Generator item | Inventory | Missing | F1.11 | None |
| Conduit item | Inventory | Placeholder | F1.11 | The item shows the placeholder block model (core and two arms). Artist makes the final |

### GUI

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Basic Generator screen | Fuel slot, bolt meter, stored energy, load, state chip, On/Off switch | To check in game | F1.11 | In the mod (51cb6554): agent-made from the approved concept T2b (D512), MOD/textures/gui/sprites/container/basic_generator.png and MOD/textures/gui/sprites/generator/*.png. coal_generator.png removed. Screen pictures come in the agent playtest |

**Changed since last review:** The Basic Generator gets a lit state: flame glow, smoke puff, light 13. The Creative Generator is the 1.12.2 cube with the five 1.12.2 coal generator textures.

---

## Park power

The Large Generator and the pylons that carry power across a large park to the fences. The Large Generator rows are built in M1, by F1.11b (D830).
Milestone: Park.

- A pylon is a head on top of a fence pole.
- The player sets the height of a pylon pole.
- A fence post keeps its height of 3 or 8 blocks.

**To make (8)**

- Sounds (6): Pylon hum (placeholder); Large Generator running loop (placeholder), ignite, fuel out, overload warning, breaker trip.
- Sprites (1): Pylon head item.
- GUI (1): Large Generator screen.

**To import (1)**

- Skins (1): Pylon textures.

**To fix (5)**

- Models (2): Pylon head (convert); Large Generator (check in game).
- Skins (2): Large Generator texture; Large Generator glow mask, dark texture and dye mask (check in game).
- Sounds (1): Large Generator running loop (confirm shared).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Pylon head | Sits on top of a fence pole and carries power far | Needs conversion | F3.1 | REPO blocks/pylons/models/pylon_pole_head.tbl. Question 19 |
| Large Generator | Park power. A cable port on each side, number displays on the rear door, a breaker with a pump handle, load drawers and a wire rack | To check in game | F1.11b | MOD/geckolib/models/block/large_generator.geo.json, from REPO machines/advanced_power_generator/models/advanced_power_generator.geo.json, with the .bbmodel beside it (D519, D530). `advanced_power_generator_ports_and_screen.json` gives the port positions, the bones of the displays and drawers, the click box of the pump and the smoke points. The old `tbl/power_generator_advanced.tbl` is not used |
| Power line between pylons | Wire. A pylon cable behaves like a fence wire | No art needed | F3.1 | Drawn in code (ElectricWireRenderer). Acceptance is a code task in F3.1 |
| Pylon pole | The fence pole block serves as the pylon pole | No art needed | F3.1 | The fence post model serves. REPO pylon_pole.tbl is not used |
| Backup generator | Not selected for Beta | Not in Beta | F3.1 | None |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Large Generator texture | Machine look, pine green | To check in game | F1.11b | MOD/textures/block/large_generator.png, from REPO machines/advanced_power_generator/textures/advanced_power_generator.png (D519, D530, D534). It holds the fence sign `voltage_warning1.png`. The old base, small details, high-voltage sign, green lights and red lights PNGs are not used |
| Large Generator glow mask, dark texture and dye mask | The displays, the drawers and the lamps glow while it has power. With no power it is dark. The hull takes the dye colour | To check in game | F1.11b | MOD/textures/block/large_generator_glow.png, large_generator_dark.png and large_generator_dye_mask.png, from the same REPO folder: advanced_power_generator_glow.png, advanced_power_generator_dark.png and advanced_power_generator_dye_mask.png (D519, D530, D534). Look on all 16 dyes: docs/mockups/2026-12-08-dyes-large-generator.png (D539) |
| Pylon textures | Pylon look | Ready to import | F3.1 | REPO blocks/pylons/textures/ (4 PNG) |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Pylon hum | A hum loop near a pylon | Placeholder | F3.1 | Stand-in: the fence hum loop obj_electric_fence_lp.ogg |
| Large Generator running loop | Running | Placeholder | F1.11b | Stand-in: REPO `machines/_common/sounds/conveyor/obj_conveyor_lp.ogg` (the lead's pick, D977). It is in the mod as `sounds/block/large_generator/run.ogg`. The artist's loop is still open. Generators get sounds of their own (Machine sounds rule) |
| Large Generator ignite | Fuel starts to burn | Missing | F1.11b | Artist makes it |
| Large Generator fuel out | The last fuel burns out, the buffer runs down | Missing | F1.11b | Artist makes it |
| Large Generator overload warning | The load is more than the supply: at once and every 2.5 s | Missing | F1.14 | Artist makes it |
| Large Generator breaker trip | The breaker trips after an overload. No other event uses it | Missing | F1.14 | Artist makes it |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Pylon head item | Inventory | Missing | F3.1 | None |
| Large Generator item | Inventory | No art needed (the item shows the machine model) | F1.11b | By `tools/generator/make_large_generator_assets.py` |

### GUI

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Large Generator screen | A screen of its own: four fuel slots, the bolt, energy bar, network load | Missing | F1.11b | Agent makes it (D310): the Basic Generator frame, 16 rows taller, with four slot frames and a bolt box; no flame icon. The frame is in the mod (MOD/textures/gui/sprites/container/large_generator.png, by `tools/generator/make_large_generator_assets.py`), but no screen shows it yet: F1.11b Task 8 builds the screen |

**Changed since last review:** A pylon is a head on a fence pole. The REPO pylon pole is not used. Pylon cables behave like fence wires. Pylon hum added. The Large Generator has a new model with cable ports, number displays, load drawers and a pump handle (D519, D530), and it gets its own GUI screen. Its smoke uses the dust sprites, so it needs no new art. Its hull is pine green, and a dye mask lets the player dye it (D534).

---

## Fences

The electric fences that keep dinosaurs in paddocks. 1:1 with the 1.12.2 fence: a low post 3 blocks high with 6 wires, a high post 8 blocks high with 8 wires. A switch cuts a section. Three gate designs open the fence line (F3.3).
Milestone: Park.

**To make (14)**

- Models (2): Voltage sign hanging on a wire; Fence switch block.
- GUI (1): Paddock sign screen.
- Skins (3): Fence switch texture; Paddock sign lettering; Dye masks of the gate doors: modern, JP basic.
- Sounds (6): Shock zap; Wire snap; Power-up hum; Power-down click; Gate door slides; Airlock door and bolt.
- Sprites (2): Fence switch item; Gate part items: modern, JP basic, airlock.

**To import (12)**

- Skins (5): Paddock sign shapes (9); Paddock sign shaded look and name plank; Paddock sign logos (74); Low post: lit and off; High post: lit and off.
- Sounds (1): Hum loop.
- Effects (1): Spark particle.
- Sprites (5): Paddock sign item; Wire spool fill stages 1 to 10 and empty; Fence remover (survival); Fence remover (creative); Voltage warning signs (3).

**To fix (3)**

- Models (3): JWE modern gate, five sizes; JP basic gate, five sizes; Airlock Gate.

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Voltage sign hanging on a wire | Three signs hang on wires. Empty-hand clicks cycle them. A sneak-click removes the sign | Missing | F3.2 | None |
| Fence switch block | A switch or a redstone signal cuts a section. A vanilla lever on a metal post plate | Missing | F3.2 | None. A small new model |
| Low-security post | Fence | Done | F3.2 | MOD/geo/block/low_security_electric_fence_post.geo.json |
| High-security post | Fence | Done | F3.2 | MOD/geo/block/high_security_electric_fence_post.geo.json |
| Lamp parts on posts | Lamps light along the fence | Done | F3.2 | Bones `PoleLight` (low), `SecurityLightBulb`, `PoleLight1`, `PoleLight2` (high) |
| Decorative fence variants | Beta has no decorative fences | Not in Beta | F3.2 | None |
| Wire, straight, sagging and broken | Wire between posts. Cut ends hang bent | No art needed | F3.2 | Drawn in code. Today cut wires are invisible: a code task in F3.2 |
| Stone paddock sign stand | Not used: the sign hangs flat on a wall, a post or a gate (D880) | Not in Beta | F3.4 | REPO blocks/paddock_sign/models/tbl/PaddockSignBlock.tbl |
| JWE modern gate, five sizes | Gate in a fence line. The door slides into the panel | Needs export | F3.3 | REPO blocks/modern_gate |
| JP basic gate, five sizes | Gate in a fence line. The door slides into the panel | Needs export | F3.3 | REPO blocks/jp_basic_gate |
| Airlock Gate | Roofed cage with a door set at each end | Needs export | F3.3 | REPO blocks/airlock_gate |
| Big fence gate, perimeter and overhanging fence | Not selected for Beta | Not in Beta | F3.2 | REPO blocks/big_fence_gate, perimiter_fence |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Fence switch texture | Lever and metal post plate | Missing | F3.2 | None |
| Paddock sign lettering | The name on the plank, in the outlined Jurassic Park style (D884) | Missing | F3.4 | Agent makes it: drawn in the approved mock-up. Eight letters are the artist's, from _common/old/ in REPO blocks/paddock_sign/textures. The other letters, the digits and the tall first letters are drawn to match |
| Dye masks of the gate doors: modern, JP basic | The painted sheet of the door takes the dye colour. No sign, lettering or stripe. The modern gate also needs its lettering and stripes in dark navy, for a white and a yellow door | Missing | F3.3 | Agent makes it: a mask by code from the gate texture, as for the machines (D534, D856). No pixel of the texture changes. Look: docs/mockups/2026-12-15-dyes-modern-gate.png, 2026-12-15-dyes-jp-basic-gate.png |
| Paddock sign shapes (9): eight islands and an octagon | The outline of the sign, which the player picks | Ready to import | F3.4 | REPO blocks/paddock_sign/textures/_common: pdn_split/blank/red_paddock_sign_64x.png and its variants 1 to 7, arrow/arrow_sign_blank_64x.png. Code splits them into layers for the colours. Names: Isla Sorna, Isla Nublar (Jurassic World), Isla Muerta, Isla Tacaño, Isla Pena, Isla Matanceros and Lockwood's Sanctuary for variants 1 to 7, in this order (D886) |
| Paddock sign shaded look and name plank | The shaded style, and the wooden plank under the sign | Ready to import | F3.4 | REPO blocks/paddock_sign/textures/_common/colour, six colours with and without the plank. They show Isla Nublar only. An agent carries the shading to the other seven islands by code and widens the plank from 60 × 16 to 78 × 22 px. The artist can replace any of them |
| Paddock sign logos (74) | The picture on the disc | Ready to import | F3.4 | REPO blocks/paddock_sign/textures: 65 animals (<species>/<species>_icon.png and _common/pdn_split/silhouettes), 5 arrow signs (_common/arrow), 3 voltage signs (sprites/fence_signs), the PN logo. The name of each picture: docs/mockups/2026-12-16-paddock-sign-names.png (D886) |
| Low post: lit and off | Lamp on when powered | Ready to import | F3.2 | REPO electric_light_fence_lit.png, _unlit.png. The mod has one texture |
| High post: lit and off | Lamp on when powered | Ready to import | F3.2 | REPO high_security_fence_lit.png, _off.png. The mod has one texture |

### Sounds

The fence keeps the repair place sound of the 1.12.2 fence. It also gets the five fence sounds and the two gate sounds below.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Hum loop | Plays near a live fence | Ready to import | F3.2 | REPO machines/_common/sounds/obj_electric_fence_lp.ogg |
| Shock zap | Live wire shocks | Missing | F3.2 | None |
| Wire snap | A T. rex breaks a wire | Missing | F3.2 | None |
| Power-up hum | Plays when the fence gets power | Missing | F3.2 | None |
| Power-down click | Plays when the fence loses power | Missing | F3.2 | None |
| Gate door slides | The modern and the JP basic gate open and close | Missing | F3.3 | None |
| Airlock door and bolt | An airlock door set opens and closes | Missing | F3.3 | None |

### Effects

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Spark particle | Broken ends spark, shock sparks | Ready to import | F3.2 | The 17 frames of the original spark particle `Dumb-Code/ProjectNublar` branch `1.16`, src/main/resources/assets/projectnublar/textures/particle/spark_0.png to spark_16.png, with particles/spark.json. Agent imports it (D330). |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Fence switch item | Inventory | Missing | F3.2 | None |
| Gate part items: modern, JP basic, airlock | Inventory | Missing | F3.3 | None |
| Wire spool fill stages 1 to 10 and empty | The spool icon shows 10 fill stages | Ready to import | F3.2 | REPO sprites/cables/spool.png, Spool1.png, spool2..10.png, spoolempty.png |
| Fence remover (survival) | Survival recipe | Ready to import | F3.2 | REPO sprites/fence_removers/fence_remover.png |
| Fence remover (creative) | Creative tool | Ready to import | F3.2 | REPO sprites/fence_removers/creative_fence_remover.png |
| Voltage warning signs (3) | The three sign looks on wires. An empty-hand click cycles them. No sign item | Ready to import | F3.2 | REPO sprites/fence_signs/voltage_warning1..3.png |
| Low post item | Inventory | Done | F3.2 | MOD/textures/item/low_security_electric_fence_post.png |
| High post item | Inventory | Done | F3.2 | MOD/textures/item/high_security_electric_fence_post.png |
| Wire spool | Repair uses 1 spool | Done | F3.2 | MOD/textures/item/wire_spool.png |
| Paddock sign item | Inventory | Ready to import | F3.4 | REPO blocks/paddock_sign/textures/_common/colour/paddock_sign_item.png |
| Enclosure markers | Not selected for Beta | Not in Beta | F3.4 | None |

### GUI

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Paddock sign screen | Panels, tabs, search bar, button groups, switch, list rows, buttons, and the amber nuggets behind the sign | Missing | F3.4 | Agent makes it (D310) from the approved mock-up `docs/mockups/2026-12-16-paddock-sign-screen.html` |

**Changed since last review:** Five fence sounds added: hum, zap, snap, power-up hum, power-down click. Spool shows 10 stages. Signs hang on wires with no sign item. Switch looks like a lever on a post plate. No decorative fences.

---

## Feeders

In-ground feeder hatches that hold food. On a timer, the hatch opens and the food rises. Hungry dinosaurs eat from them. Each feeder fills by hand, hopper or pipe.
Milestone: Park.

#### Which model is which feeder

- Every feeder model is an in-ground hatch. In each model, y = 0 is the ground. Code draws the shaft below the hatch, with no blocks.
- Feeder 1: Small Carnivore Feeder.
- Feeder 2: Large Carnivore Feeder, with more feeding spots.
- Feeders 5, 3, 4 and 6: Low, Medium, Tall and Very Tall Herbivore Feeders, by the height of the food lift. Feeder 5 serves the Triceratops and the Gallimimus. Feeder 6 serves the Brachiosaurus.
- Feeders 3 and 4 ship in Beta.
- Live-Bait Feeder: Feeder 1 with a pole. New art. Code draws the chain.
- Fish Feeder: a cage. Not in Beta.

#### Close clip

Each feeder gets a close clip. No model has one yet. Until the artist makes it, code plays the open clip in reverse.

#### Screens

- Three screens in the lab GUI style of MOD/textures/gui/processor.png.
- The four herbivore feeders share one screen. The two carnivore feeders share one screen.
- Every screen has timer buttons for 2, 5, 10 and 20 min.

**To make (20)**

- Models (1): Live-Bait Feeder: model and texture.
- Animations (1): Close clip for Feeders 1 to 6.
- Skins (5): Feeder 2: empty and full; Feeder 3: empty and full; Feeder 4: empty and full; Feeder 5: empty and full; Feeder 6: empty and full.
- Sounds (3): Hatch open and close; Food drop; Bait release.
- Sprites (7): Feeder 2 (Large Carnivore Feeder) item; Feeder 3 (Medium Herbivore Feeder) item; Feeder 4 (Tall Herbivore Feeder) item; Feeder 5 (Low Herbivore Feeder) item; Feeder 6 (Very Tall Herbivore Feeder) item; Live-Bait Feeder item; Feeder 1 (Small Carnivore Feeder) item (placeholder).
- GUI (3): Herbivore feeder screen; Carnivore feeder screen; Live-bait feeder screen.

**To import (0)**

- Nothing.

**To fix (10)**

- Models (5): Feeder 2, Large Carnivore Feeder: model and texture (export); Feeder 3, Medium Herbivore Feeder: model and texture (export); Feeder 4, Tall Herbivore Feeder: model and texture (export); Feeder 5, Low Herbivore Feeder: model and texture (export); Feeder 6, Very Tall Herbivore Feeder: model and texture (export).
- Animations (5): Feeder 2: "Give me some meat" and "Idle" (export); Feeder 3: "Open Feeder" and "idle(open)" (export); Feeder 4: "Open Feeder" and "idle(open)" (export); Feeder 5: "Open Feeder" and "idle(open)" (export); Feeder 6: "Open Feeder" and "idle2" (export).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Live-Bait Feeder: model and texture | Feeder 1 with a pole. Code draws the chain to the animal that is out, like a lead | Missing | F3.6 | None. Adapt REPO Feeder 1/Feeder 1.bbmodel |
| Feeder 2, Large Carnivore Feeder: model and texture | Large carnivore hatch with more feeding spots. Each meat piece on the platform needs a bone of its own, so the meat disappears piece by piece | Needs export | F3.5 | REPO Feeder 2/ (bbmodel and PNG). Most of its meat cubes sit directly in the platform bone `Food_Panel` |
| Feeder 3, Medium Herbivore Feeder: model and texture | Medium-height herbivore hatch | Needs export | F3.5 | REPO Feeder 3/ |
| Feeder 4, Tall Herbivore Feeder: model and texture | Tall herbivore hatch | Needs export | F3.5 | REPO Feeder 4/ |
| Feeder 5, Low Herbivore Feeder: model and texture | Low herbivore hatch for the Triceratops and the Gallimimus | Needs export | F3.5 | REPO Feeder 5/ |
| Feeder 6, Very Tall Herbivore Feeder: model and texture | Very tall hatch for the Brachiosaurus | Needs export | F3.5 | REPO Feeder 6/ |
| Feeder 1, Small Carnivore Feeder: model | Small carnivore hatch. Its five meat pieces are bones of their own on the platform, so the meat can disappear piece by piece | Done | F3.5 | MOD/geo/block/carnivore_feeder_one.geo.json. REPO Feeder 1/Feeder 1.bbmodel |
| Fish Feeder | Aquatic species are Release 1 | Not in Beta | R06 | REPO Fish Feeder/ |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Feeder 2: empty and full | Meat level | Missing | F3.5 | One texture in REPO |
| Feeder 3: empty and full | Plant level | Missing | F3.5 | Check REPO Feeder 3/ |
| Feeder 4: empty and full | Plant level | Missing | F3.5 | Check REPO Feeder 4/ |
| Feeder 5: empty and full | Plant level | Missing | F3.5 | One texture in REPO |
| Feeder 6: empty and full | Plant level | Missing | F3.5 | One texture in REPO |
| Feeder 1: empty and full | Meat level on the platform | Done | F3.5 | MOD/textures/block/feeder/meat/feeder_one/empty.png, full.png |

### Animations

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Close clip for Feeders 1 to 6 | The hatch closes after the feeding | Missing | F3.5 | None. Until it exists, code plays the open clip in reverse |
| Feeder 2: "Give me some meat" and "Idle" | The hatch opens and the meat rises | Needs export | F3.5 | REPO Feeder 2 bbmodel |
| Feeder 3: "Open Feeder" and "idle(open)" | The hatch opens and the potted tree rises 55 px | Needs export | F3.5 | REPO Feeder 3 bbmodel. Its closed "idle" has no motion |
| Feeder 4: "Open Feeder" and "idle(open)" | The hatch opens and the food rises | Needs export | F3.5 | REPO Feeder 4 bbmodel |
| Feeder 5: "Open Feeder" and "idle(open)" | The hatch opens and the food rises | Needs export | F3.5 | REPO Feeder 5 bbmodel |
| Feeder 6: "Open Feeder" and "idle2" | The hatch opens and a tall tree rises for the Brachiosaurus | Needs export | F3.5 | REPO Feeder 6 bbmodel |
| Feeder 1: open and idle | The doors slide apart and the meat platform rises 14 px. The Live-Bait Feeder uses the same clips | Done | F3.5 | MOD/animations/block/carnivore_feeder_one.animation.json `open`, `idle` |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Hatch open and close | The feeder opens and closes | Missing | F3.5 | None |
| Food drop | Each bite | Missing | F3.5 | None |
| Bait release | One animal comes out on the chain | Missing | F3.6 | None |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Feeder 2 (Large Carnivore Feeder) item | Inventory | Missing | F3.5 | None |
| Feeder 3 (Medium Herbivore Feeder) item | Inventory | Missing | F3.5 | None |
| Feeder 4 (Tall Herbivore Feeder) item | Inventory | Missing | F3.5 | None |
| Feeder 5 (Low Herbivore Feeder) item | Inventory | Missing | F3.5 | None |
| Feeder 6 (Very Tall Herbivore Feeder) item | Inventory | Missing | F3.5 | None |
| Live-Bait Feeder item | Inventory | Missing | F3.6 | None |
| Feeder 1 (Small Carnivore Feeder) item | Inventory. One item per feeder | Placeholder | F3.5 | Stand-in: MOD/textures/item/carnivore_feeder_one.png is the empty block texture |

### GUI

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Herbivore feeder screen | Shared by the four herbivore feeders | Missing | F3.5 | None. Lab GUI style |
| Carnivore feeder screen | Shared by the two carnivore feeders | Missing | F3.5 | None. Lab GUI style |
| Live-bait feeder screen | Live-Bait Feeder | Missing | F3.6 | None. Lab GUI style |

- **Herbivore feeder screen:** 3 × 3 food slots, a green gauge, the food %, "Eating: X of Y" and the timer buttons.
- **Carnivore feeder screen:** 3 × 3 meat slots, a red gauge and the timer buttons.
- **Live-bait feeder screen:** pen count per animal type, interval buttons (2, 5, 10, 20 min), the animal on the chain and the next release.

**Changed since last review:** Every feeder is an in-ground hatch. Feeders 3 and 4 ship. Live-Bait Feeder is Feeder 1 with a pole and a code-drawn chain. Each feeder gets a close clip. Three shared screens with timer buttons. Meat pieces disappear one at a time as dinosaurs eat, so Feeder 2 needs one bone per meat piece.

---

## Digsites and villagers

Digsites with a large fossil deposit, paleontologist traders and loot. Hostile Paleo-Illagers hold some digsites. Maps lead to them.
Milestone: World and vehicles.

- **Structures:** a builder of the team makes the digsite structures and the paleontologist lab house. The 2020 builds are not used.
- **Workstation:** any lab machine is the paleontologist workstation, so no workstation block exists.
- **Paleo-Illager:** it gets its own skin on the vindicator model. Its guards are vanilla pillagers and vindicators.
- **Friendly camps:** a vanilla iron golem guards the camp. The golem holds its fossil like a poppy. The renderer draws the fossil item sprite, so it needs no new art.

**To make (7)****

- Models (4): Dig site buildings: exposed bones, quarries, sleeping tents, machine tents, trailers, storage boxes; Dig site sizes: empty, small, large with machines; Paleontologist lab building (default, spruce, desert); Paleo-Illager site.
- Skins (1): Paleo-Illager.
- Sprites (2): Digsite map item; Dialogue panel.

**To import (1)**

- Skins (1): Paleontologist villager.

**To fix (0)**

- Nothing.

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Paleontologist workstation block | No block: any lab machine is the workstation | Not in Beta | F4.2 | None |
| Dig site buildings: exposed bones, quarries, sleeping tents, machine tents, trailers, storage boxes | Digsite structures | Missing | F4.1 | A builder of the team makes them. The 2020 builds are not used |
| Dig site sizes: empty, small, large with machines | Size range | Missing | F4.1 | The team builder |
| Paleontologist lab building (default, spruce, desert) | Trader house in villages | Missing | F4.2 | No structure file. The team builder makes it |
| Paleo-Illager site | Illager camp around a deposit, guarded by pillagers and vindicators | Missing | F4.2 | The team builder |
| Petrified tree blocks and forest | Tree blocks: Release 1 (R01). Forest: Unassigned backlog | Not in Beta | R01 | None |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Workstation block texture | No block: any lab machine is the workstation | Not in Beta | F4.2 | None |
| Paleo-Illager | Hostile illager. Its own skin on the vindicator model | Missing | F4.2 | None. A retextured vindicator is a stand-in |
| Paleontologist villager | Trader | Ready to import | F4.2 | REPO misc/paleontologist/textures/Paleontologist.png (1.5 KB: check its quality) |
| Paleobotanist villager | Plants are Release 1 | Not in Beta | R01 | None |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Digsite map item | A map leads to a digsite | Missing | F4.1 | None |
| Digsite map marker | Icon on the map | No art needed | F4.1 | The map uses vanilla's red X. An own marker is optional (audit 119) |
| Dialogue panel | Paleontologist dialogue screen (D485) | Missing | F4.2 | None. Agent makes it (D310) |
| Ancient plight effect icon | Not selected for Beta | Not in Beta | F4.2 | None |

**Changed since last review:** The team builder makes all digsite structures and the lab house. No workstation block. Paleo-Illager has its own skin. Friendly camps have an iron golem that holds a fossil.

---

## Vehicles

The Jeep Wrangler and the FMTV truck that the player drives, and the 1992 Ford Explorer tour car that follows a track with stops.
Milestone: World and vehicles.

#### At a glance

- **Variations:** every variation ships. Dye tints the colours of a vehicle. A new Wrench item moves a vehicle to its next variation.
- **No clips:** code drives the wheels and the doors.
- **Tour track:** the track is a visible road-marker block. A chime plays at each stop. The stop marker lamp lights while an Explorer stands at the stop.
- **Assembly:** the player assembles each vehicle from parts, like a lab machine. The creative tab has the three Jeeps and the truck as finished vehicles (F1.15).

#### Assembly order

1. Body (sets the vehicle). For the FMTV truck this is the chassis.
2. 4 wheels, one by one. The FMTV truck takes 6, and its cab and deck.
3. Seats.
4. For the Explorer only: Tour Computer.

- Wheels and seats serve every vehicle. The FMTV truck comes in three body pieces: chassis, cab and deck (D1176). There is no engine part.
- The body and each wheel show on the model. The Explorer seats show the `Salon` group, and the truck seats show the `Salone` group. The Jeep seats get a group from the developer split. The Tour Computer has no model part.
- Asset basis: the REPO models with wheels and the Explorer `Wheels.bbmodel`. A developer splits each wheel into a group of its own. The truck model has a group for each wheel and each door. No new art.

#### Not in Beta

- Vehicle damage, wrecks and repair. They wait for a later release (D206, Unassigned backlog).

**To make (25)**

- Models (2): Tour track piece; Tour stop marker.
- Skins (4): Track piece and stop marker textures; Stop marker lamp: lit and unlit; Dye tint mask: Explorer; Dye masks of wheels, soft top and doors (placeholder in the mod).
- Sounds (1): Tour stop chime.
- Effects (4): Tyre mark: Explorer; Tyre marks: Jeep and FMTV truck (placeholder in the mod); Exhaust backfire on a boost (placeholder in the mod); Slipstream wind lines (placeholder in the mod).
- Sprites (14): Explorer body item; Tour Computer item; Tour track item; Stop marker item; Wheel item (placeholder in the mod); Seats item (placeholder in the mod); Jeep body item (placeholder in the mod); FMTV truck chassis item (placeholder in the mod); FMTV truck cab item (placeholder in the mod); FMTV truck deck item (placeholder in the mod); Wrench item (placeholder in the mod); Jeep Door item (placeholder in the mod); FMTV Truck Door item (placeholder in the mod); Dye masks of the vehicle part items (placeholder in the mod).

**To check in game (28)**

- Models (3): Wheel groups, one per wheel (both vehicles); Jeep Wrangler (3 variations, wheels as separate groups); FMTV truck.
- Skins (4): Dye tint masks: Jeep (body, stripes) and FMTV truck (camouflage); Lamp masks: Jeep and FMTV truck; Jeep textures (3); FMTV truck texture.
- Sounds (21): Engine idle, Jeep and FMTV truck; Engine drive loop, Jeep; Engine drive loop, FMTV truck; Engine start and stop, Jeep and FMTV truck; Horn, Jeep and FMTV truck; Door open and close, Jeep and FMTV truck; Crash, slow; Crash, hard; Tyre skid; Wheels on dirt; Wheels on grass; Wheels on sand; Wheels on mud; Boost burst; Slipstream wind; Landing thud; Landing, heavy; Building: body, wheel, seats; Winch motor; Winch hook comes loose; Drift charge, small and full.
- Sprites (1): Gauge of the Jeep and of the truck.

**To import (1)**

- Skins (1): Ford Explorer textures (4).

**To fix (3)**

- Models (3): Ford Explorer (4 variations, doors, seats, steering wheel, wheels) (export); Ford Explorer wheels (export); Ford Explorer without wheels (4 variations) (export).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Tour track piece | Player lays the track: a visible road-marker block | Missing | F4.4 | None |
| Tour stop marker | Player sets stops. Crafted from a tour track and a redstone lamp | Missing | F4.4 | None |
| Wheel groups, one per wheel (both vehicles) | Each wheel shows when the player places it | To check in game | F4.3 | In the exported models: one bone per wheel, with its own pivot |
| Jeep Wrangler (3 variations, wheels as separate groups) | Player vehicle. All 3 ship: roll bar, soft top, open. A Wrench cycles them | To check in game | F4.3 | MOD/geckolib/models/entity/vehicle/jeep_roll_bar, jeep_soft_top, jeep_open.geo.json. A Blockbench export of a copy; the artist's files are as they were |
| Ford Explorer (4 variations, doors, seats, steering wheel, wheels) | Tour car. All 4 ship. A Wrench cycles them | Needs export | F4.4 | REPO vehicles/explorer_ford_XLT/…/Ford Explorer 1933 JP (1v..4v).bbmodel |
| Ford Explorer wheels | Tour car wheels. Each of the 4 wheels shows when the player places it | Needs export | F4.4 | REPO vehicles/explorer_ford_XLT/…/Wheels.bbmodel |
| Jeep without wheels (3 variations) | Not used: the file with wheels hides the wheels that are not on | No art needed | F4.3 | REPO vehicles/wrangler_jeep/Wrangles Jeep's (Without wheels)/…/Jurassic Wrangles JY (1..3 Variation).bbmodel |
| Ford Explorer without wheels (4 variations) | Assembly stage: the Explorer before its wheels show | Needs export | F4.4 | REPO vehicles/explorer_ford_XLT/Ford Explorer (Without wheels)/…/Ford Explorer 1933 JP (1v..4v).bbmodel |
| FMTV truck | Player vehicle, one variation. It tows the longest flatbed (F4.6) | To check in game | F4.3 | MOD/geckolib/models/entity/vehicle/truck_fmtv.geo.json. Its bones split it into chassis, cab and deck (D1176) |
| Gyrosphere, monorail, aircraft, boats, helicopters, closed truck with trailer | Not selected for Beta | Not in Beta | F4.3 | REPO vehicles/ |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Track piece and stop marker textures | Track look | Missing | F4.4 | None |
| Stop marker lamp: lit and unlit | The lamp lights while an Explorer stands at the stop | Missing | F4.4 | None. A vanilla redstone lamp look can serve. The artist decides |
| Dye tint masks: Jeep (body, stripes) and FMTV truck (camouflage) | Dye colours a vehicle | To check in game | F4.3 | MOD/textures/entity/vehicle/*_dye_body.png, *_dye_stripes.png. Crops of the artist's textures (D330, D1165, D1168) |
| Dye tint mask: Explorer | Dye colours the Explorer | Missing | F4.4 | None. Ask: which parts take the tint (question 20) |
| Lamp masks: Jeep and FMTV truck | Headlights, tail lamps and reverse lamps glow | To check in game | F4.3 | MOD/textures/entity/vehicle/*_lamps_*.png. Crops (D330, D1167). The truck has no white rear lens, so no reverse mask |
| Jeep textures (3) | Jeep look | To check in game | F4.3 | MOD/textures/entity/vehicle/jeep_*.png |
| Ford Explorer textures (4) | Tour car look | Ready to import | F4.4 | One PNG in each REPO variation folder |
| FMTV truck texture | Truck look | To check in game | F4.3 | MOD/textures/entity/vehicle/truck_fmtv.png |

### Animations

Code drives the wheel and door motion on the existing groups. No vehicle needs a clip.

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Jeep wheel spin and steering | Driving | No art needed | F4.3 | Code drives the wheel groups |
| Ford Explorer wheel spin and steering | Driving | No art needed | F4.4 | Code drives the wheel groups |
| Ford Explorer doors open and close | Get in and out | No art needed | F4.4 | Code swings the door groups |
| Drift slide, air tilt, body on springs, wipers, steering wheel | Handling and looks | No art needed | F4.3 | Code turns the model and its groups |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Engine idle, Jeep and FMTV truck | Vehicle on | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Engine drive loop, Jeep | Driving | To check in game | F1.15 | MOD/sounds/vehicle/jeep_engine_driving.ogg, from Freesound 234902 (CC0). The lead's pick of 2026-12-29 (PT54) |
| Engine drive loop, FMTV truck | Driving | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Engine start and stop, Jeep and FMTV truck | The driver gets in or out | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Horn, Jeep and FMTV truck | Player horn: once for a press, and on while the key is held | To check in game | F1.15 | MOD/sounds/vehicle/, `_horn_play` and `_horn_loop`, from Freesound 254907 (Jeep) and 546528 (truck) (CC0). The lead's pick of 2026-12-29 (PT54) |
| Door open and close, Jeep and FMTV truck | Get in and out | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Crash, slow | Collision | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Crash, hard | Collision | To check in game | F1.15 | MOD/sounds/vehicle/crash_hard_crash.ogg, from Freesound 426021 (CC0). The lead's pick of 2026-12-29 (PT54) |
| Tour stop chime | Plays at each tour stop, with "Stop 2 of 4" and the stop name | Missing | F4.4 | None |
| Tyre skid | Drift on a road | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Wheels on dirt | Drive and drift on dirt | To check in game | F1.15 | MOD/sounds/vehicle/drift_and_drive_on_dirt_dirt.ogg, from Freesound 251661 (CC0). The lead's pick of 2026-12-29 (PT54) |
| Wheels on grass | Drive and drift on grass | To check in game | F1.15 | MOD/sounds/vehicle/drift_and_drive_on_grass_grass.ogg, from Freesound 776155 and 251661 (CC0). The lead's pick of 2026-12-29 (PT54) |
| Wheels on sand | Drive and drift on sand | To check in game | F1.15 | MOD/sounds/vehicle/drift_and_drive_on_sand_sand.ogg, from Freesound 564893 and 685231 (CC0). The lead's pick of 2026-12-29 (PT54) |
| Wheels on mud | Drive and drift on mud | To check in game | F1.15 | MOD/sounds/vehicle/drift_and_drive_on_mud_mud.ogg, from Freesound 675266 (CC0). The lead's pick of 2026-12-29 (PT54) |
| Boost burst | A boost fires | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Slipstream wind | Loops while a vehicle rides a slipstream | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Landing thud | A vehicle lands after time in the air | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Landing, heavy | A vehicle lands after a fall of about 6 blocks or more | To check in game | F1.15 | MOD/sounds/vehicle/landing_heavy.ogg, from Freesound 592388 and 843093 (CC0). The lead's pick of 2026-12-29 (PT54) |
| Building: body, wheel, seats | A part goes on | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Winch motor | The winch pulls | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |
| Winch hook comes loose | The hook loses its hold | To check in game | F1.15 | MOD/sounds/vehicle/winch_hook_loose.ogg, from Freesound 843093 (CC0) and the winch motor. The lead's pick of 2026-12-30 |
| Drift charge, small and full | The boost is ready | To check in game | F4.3 | MOD/sounds/vehicle/. The lead's pick of 2026-12-23 (D1164) |

### Effects

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Tyre smoke | Drift. It grows thicker as the boost charges | No art needed | F4.3 | The mod's dust puff in the colour of the ground |
| Tyre marks: Jeep and FMTV truck | Drift and hard braking. They fade in 10 seconds | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/particle/tyre_mark_jeep.png, tyre_mark_truck.png. Made from the tread pixels of the models (D330, D1173) |
| Tyre mark: Explorer | Drift and hard braking | Missing | F4.4 | Agent makes it (D330). Made, in the same folder |
| Exhaust backfire on a boost | A boost fires | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/entity/vehicle/backfire.png. 4 frames of 16 × 16 as on the driving page, no vanilla flame (D330, D1165) |
| Slipstream wind lines | A vehicle rides a slipstream | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/particle/vehicle_wind_line.png (D330) |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Wheel item | Assembly part of every vehicle, placed one by one. 4 per Jeep or Explorer, 6 per FMTV truck | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/item/vehicle_wheel.png |
| Seats item | Assembly part of every vehicle | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/item/vehicle_seats.png. Its seats show on the Jeep, too |
| Jeep body item | The body that makes the vehicle a Jeep | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/item/jeep_body.png |
| Explorer body item | The body that makes the vehicle a Ford Explorer | Missing | F4.4 | None |
| FMTV truck chassis item | The body that makes the vehicle an FMTV truck: frame, axles, engine, tanks | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/item/truck_chassis.png (D1176) |
| FMTV truck cab item | Assembly part of the FMTV truck | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/item/truck_cab.png (D1176) |
| FMTV truck deck item | Assembly part of the FMTV truck: the cargo deck | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/item/truck_deck.png (D1176) |
| Tour Computer item | Last assembly part of the Explorer | Missing | F4.4 | None |
| Tour track item | Lay track. 16 per craft | Missing | F4.4 | None |
| Stop marker item | Set stops | Missing | F4.4 | None |
| Wrench item | A Wrench moves a vehicle to its next variation | Placeholder | F4.3 | **Agent-made stand-in. A human artist replaces it** (lead, 2026-12-23). MOD/textures/item/wrench.png |
| Jeep Door item | Assembly part of the Jeep | Placeholder | F1.15 | **Agent-made stand-in. A human artist replaces it**. MOD/textures/item/jeep_door.png. The sprite shows a mirror. The mirror stays on the Jeep's body, so the new sprite has none (lead, 2026-12-28) |
| FMTV Truck Door item | Assembly part of the FMTV truck | Placeholder | F1.15 | **Agent-made stand-in. A human artist replaces it**. MOD/textures/item/truck_door.png |
| Dye masks of the vehicle part items | A dyed part item shows its colour | Placeholder | F1.15 | **Agent-made stand-in. A human artist replaces it**. MOD/textures/item/: jeep_body_dye_mask, truck_chassis_dye_mask, vehicle_seats_dye_mask and those of the wheel and the two doors |
| Dye masks of wheels, soft top and doors | A dye colours these parts of the Jeep, and the doors of the truck | Placeholder | F1.15 | **Agent-made stand-in. A human artist replaces it**. MOD/textures/entity/vehicle/ |
| Gauge of the Jeep and of the truck (42 sprites) | Speed, engine speed, lamps and marks on the screen of the driver | To check in game | F1.15 | MOD/textures/gui/sprites/vehicle_hud/. Agent-made GUI art (D310) from the approved page (D1217) |

**Changed since last review:** The Jeep, the truck, their textures, masks and sounds are in the mod and wait for the check in game. The 7 item sprites and the 3 effect rows are agent-made placeholders: a human artist replaces them (lead, 2026-12-23). The truck is built from three body pieces. The tyre smoke needs no art. F1.15 adds the two door items, the dye masks of the part items, wheels, soft top and doors, and the 42 sprites of the gauge.

---

## Dinosaur cages

Seven transport cages, the dart gun that puts a dinosaur to sleep, and the flatbeds that the Jeep and the FMTV truck tow (F4.6). A dinosaur rides in a cage lying down, in its sleep or rest pose.
Milestone: World and vehicles.

**To make (4)**

- Sounds (2): Cage door opens and shuts; Dart shot and dart hit.
- Sprites (2): Cage items (7); Flatbed item.

**To import (5)**

- Models (1): Jeep tow hitch.
- Skins (3): Cage textures (7); Cage flatbed texture; Jeep tow hitch texture.
- Sprites (1): Dart.

**To fix (9)**

- Models (9): Cage flatbed, three deck lengths (export); Baby stego cage (export); Raptor cage (export); Para cage (export); Trike cage (export); Stego cage (export); Large cage (export); Cargo cage (export); DAN-Inject JM dart gun (export).

**Clips for the cages** (counted under each species)

- Brachiosaurus: the V2 lying pose is 2.8 blocks wide and fits the cargo cage (5.0 blocks wide outside). The Sorna model still lies wider than the cage.
- Gallimimus and Dilophosaurus: a lying clip. They cannot ride in a cage until it exists.

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Cage flatbed, three deck lengths | The Jeep or the FMTV truck tows a cage on it. A version of the mobile generator's trailer with a longer, wider deck and no generator | Needs export | F4.6 | REPO vehicles/cage_flatbed/models/cage_flatbed_short, _medium, _long.bbmodel |
| Baby stego cage | Hatchlings | Needs export | F4.5 | REPO cages/cage_stego_baby/Small_Cage.bbmodel |
| Raptor cage | Velociraptor | Needs export | F4.5 | REPO cages/cage_raptor/…/Raptor_Cage.bbmodel |
| Para cage | Gallimimus | Needs export | F4.5 | REPO cages/cage_para/…/Blue-Green_Para_Cage.bbmodel |
| Trike cage | Triceratops | Needs export | F4.5 | REPO cages/cage_trike/…/Red_Big_Cage.bbmodel |
| Stego cage | Dilophosaurus | Needs export | F4.5 | REPO cages/cage_stego/…/Light_Blue_Stego_Cage.bbmodel |
| Large cage | Tyrannosaurus | Needs export | F4.5 | REPO cages/cage_large/…/Medium Dino Cage.bbmodel |
| Cargo cage | Brachiosaurus | Needs export | F4.5 | REPO cages/cage_cargo/…/Large Cage (JWFK Concept).bbmodel |
| DAN-Inject JM dart gun | Puts a dinosaur to sleep | Needs export | F4.5 | REPO weapons/daninjectjm |
| Jeep tow hitch | Joins the Jeep and the flatbed | Ready to import | F4.6 | REPO vehicles/jeep_tow_hitch/models |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Cage textures (7) | Cage look | Ready to import | F4.5 | One PNG in each REPO cages/ folder |
| Cage flatbed texture | Flatbed look, one texture for the three lengths | Ready to import | F4.6 | REPO vehicles/cage_flatbed/textures/cage_flatbed.png |
| Jeep tow hitch texture | Hitch look | Ready to import | F4.6 | REPO vehicles/jeep_tow_hitch/textures |

### Animations

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Cage door swing, trailer wheel spin | Open a cage, tow a flatbed | No art needed | F4.5 | Code moves the door and wheel groups. A developer splits the door cubes into a group |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Cage door opens and shuts | Every cage | Missing | F4.5 | None |
| Dart shot and dart hit | Dart gun | Missing | F4.5 | None |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Cage items (7) | Inventory | Missing | F4.5 | None |
| Flatbed item | Inventory | Missing | F4.6 | None |
| Dart | Ammo of the dart gun | Ready to import | F4.5 | REPO sprites/guns_ammo_items/ |

---

## Release 1 (listed only, not counted)

The things that Release 1 adds (backlog R01 to R08). Each row of the first table is a group of assets, not one asset. The R04 tables list single assets (D804). The rows get their own tables, with one row per asset, when Beta ships. Until then they count as "Not in Beta".

| Asset group | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Five plants: Cycad, Serenna Veriformans, West Indian Lilac, Heliconia, Horsetail (block models, textures, item sprites) | Plants grow in the world and on farms | Not in Beta | R01 | REPO plants/: block textures for all five; models for the cycad and serenna only; item sprites for the cycad and the lilac berries |
| Four wood sets and the petrified tree (logs, planks, stairs, slabs, fences, doors, trapdoors, signs) | Building blocks | Not in Beta | R01 | Names not set |
| Paleobotanist villager skin | Trades plants | Not in Beta | R01 | Missing |
| Compsognathus, Microceratus, Mosasaurus, Pteranodon (D484): model, full clip list, complete skin sets per gender, own sounds, hatchling sounds, egg model and textures (no egg for the Mosasaurus, D538) | Four new species | Not in Beta | R02, R07, R08 | REPO (check per species) |
| Gestation tank (D538): empty tank and tank with a Mosasaurus embryo: models, clips, textures, glow, sounds, GUI | Grows the Mosasaurus, which has no egg | Not in Beta | R07 | REPO machines/gestation_tank/: both models, their textures and glow, and the clips exist. Missing: sounds, GUI. Look on all 16 dyes: docs/mockups/2026-12-08-dyes-gestation-tank.png and docs/mockups/2026-12-08-dyes-gestation-tank-glass.png (D539) |
| Raw and cooked meat of the four species: 8 item sprites | Drops from a dead animal | Not in Beta | R02, R07, R08 | REPO sprites/meat/: all 8 exist, 16 × 16, ready to import (folders `compsagnathus`, `microceratus`, `mosasaurus`, `pteranadon`). Not the older files in `_old/` |
| Fossil item sprites and ore overlays for the four species (the Pteranodon's with R08) | Fossils to find | Not in Beta | R02, R07, R08 | Missing |
| Fish Feeder: model, hatch clip, textures, sounds, GUI | Feeds the Mosasaurus | Not in Beta | R06 | REPO machines/feeders/Fish Feeder/: model, 2 textures and the clips `Idle` and `Idle(Without fishes)` exist. Missing: hatch clip, sounds, GUI |

### Taming: mark overlays (R04)

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Mark overlay: Tyrannosaurus | The owner's washable mark (D747) | Not in Beta | R04 | Missing. None. A white patch that code tints with the dye colour, on both flanks and seen from above, flat, no shine |
| Mark overlay: Velociraptor, Nublar model | Same | Not in Beta | R04 | Missing. None. As the Tyrannosaurus row |
| Mark overlay: Velociraptor, Sorna model | Same | Not in Beta | R04 | Missing. None. As the Tyrannosaurus row. The Sorna model is Needs export |
| Mark overlay: Dilophosaurus | Same | Not in Beta | R04 | Missing. None. As the Tyrannosaurus row |
| Mark overlay: Triceratops | Same | Not in Beta | R04 | Missing. None. As the Tyrannosaurus row |
| Mark overlay: Brachiosaurus, JP model | Same | Not in Beta | R04 | Missing. None. As the Tyrannosaurus row |
| Mark overlay: Brachiosaurus, JP3 model | Same | Not in Beta | R04 | Missing. None. As the Tyrannosaurus row. The JP3 model is Needs export |
| Mark overlay: Gallimimus | Same | Not in Beta | R04 | Missing. None. As the Tyrannosaurus row |

- **Mark overlays:** another skin set or gender uses its model's overlay only after the artist confirms that it shares the UV layout. A set with its own layout needs its own overlay. A layout can be marked only once its overlay is Done.

### Taming: keeper tools (R03)

Owner tools for tamed dinosaurs (R04).

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Order wheel | A ring with six order slots and their icons: follow, stay, defend, go there, roam free, guard here (D782) | Not in Beta | R04 | Missing. None. Until Done, the wheel draws six vanilla buttons with text |
| Animal Marker item | Puts the washable mark on an animal (D747) | Not in Beta | R04 | Missing. None. 16 × 16, vanilla item style, with a white part that the game tints with the dye colour |
| Keeper Whistle item | Calls one bound animal (D784) | Not in Beta | R04 | Missing. None. 16 × 16, vanilla item style. The binding is a separate layer in a light neutral tone that the game tints with a dye |
| Keeper Whistle sound | The whistle blow (D784) | Not in Beta | R04 | Missing. None. Until Done the whistle is silent |

---

## Guns (blocked, list only)

Some guns are in Beta, but the kinds are not decided (blocked on D08). Work is blocked. Not counted in the total. The dart gun is under Dinosaur cages (F4.5).
Milestone: World and vehicles.

**To make (2)**

- Animations (1): Tranquilised clip: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus.
- Sounds (1): Shot, reload, taser.

**To import (2)**

- Skins (1): Shared gun textures (metal, details, reticles).
- Sprites (1): Ammo: taser cartridge, shotgun shell.

**To fix (12)**

- Models (12): CODA Net Gun, SIG SG 552, 25mm Olin Flare Gun (export); M16A2 (export); Ingen ACU Taser Rifle (export); Franchi SPAS-12 (export); GE M134 Minigun (export); DRD Tactical Paratus (export); Saab Bofors AT4 (export); Park Staff Electric Rod (export); LAR Grizzly Big Boar (export); Marlin Model 1895SBL (export); UTAS UTS-15 (export); Lindstradt Air Rifle (export).

### Models

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| CODA Net Gun, SIG SG 552, 25mm Olin Flare Gun | Guns List (finished) | Needs export | F4.7 | The models are finished (Guns List). Their files are not in REPO yet |
| M16A2 | Guns List (finished) | Needs export | F4.7 | REPO weapons/marlin1895/m16a2.bbmodel |
| Ingen ACU Taser Rifle | Guns List (finished) | Needs export | F4.7 | REPO weapons/acutaserrifle |
| Franchi SPAS-12 | Guns List | Needs export | F4.7 | REPO weapons/spas12 |
| GE M134 Minigun | Guns List | Needs export | F4.7 | REPO weapons/m134minigun |
| DRD Tactical Paratus | Guns List | Needs export | F4.7 | REPO weapons/tactical paratus |
| Saab Bofors AT4 | Guns List | Needs export | F4.7 | REPO weapons/at4 |
| Park Staff Electric Rod | Guns List | Needs export | F4.7 | REPO weapons/electricrod |
| LAR Grizzly Big Boar | Guns List | Needs export | F4.7 | REPO weapons/grizzly |
| Marlin Model 1895SBL | Guns List | Needs export | F4.7 | REPO weapons/marlin1895 |
| UTAS UTS-15 | Guns List | Needs export | F4.7 | REPO weapons/utauts |
| Lindstradt Air Rifle | Guns List | Needs export | F4.7 | REPO weapons/old/lindstradt (old folder only) |

### Skins and textures

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Shared gun textures (metal, details, reticles) | Guns | Ready to import | F4.7 | REPO weapons/_common/textures/ (7 PNG) |

### Animations

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Tranquilised clip: Velociraptor, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus, Parasaurolophus | An own clip for a tranquilised animal. F4.5 uses the sleep and rest clips | Missing | F4.7 | Only the T. rex has one (REPO rex file `tranqed`, listed under Tyrannosaurus) |

### Sounds

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Shot, reload, taser | Guns | Missing | F4.7 | None in REPO |

### Sprites

| Asset | Used for | Status | Feature | Where / reference |
| --- | --- | --- | --- | --- |
| Ammo: taser cartridge, shotgun shell | Ammo | Ready to import | F4.7 | REPO sprites/guns_ammo_items/ |
