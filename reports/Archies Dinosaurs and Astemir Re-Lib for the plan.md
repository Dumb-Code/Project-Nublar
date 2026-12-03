# Archie's Dinosaurs and Astemir Re-Lib: what goes into the plan

Date: 2026-12-02. Status: D487 to D499 are in the plan and on the shared pages. D500 to D505, from the effect mock-up review, are drafted and not committed. D505 is open.

Studied: the mod Archie's Dinosaurs 1.0.8 and its library Astemir Re-Lib 1.2.988 (both jars, decompiled), the mod's wiki and pages, and its showcase video. File names with line numbers below point into the two mods' source. Detail is in `research_notes/Archies Dinosaurs and Astemir Re-Lib/`. The reference numbers for makers are in `reports/Archies Dinosaurs reference guide for agents and artists.md`.

## 1. Summary

- **34 items go into the plan:** 19 game decisions (D487 to D505, one still open), 7 improvements that need no decision, and 8 small checks for tasks that already exist.
- **Most of what these mods do well was already in Nublar's plan**, often in a stronger form: leg IK, tail lag, head look, hit markers, screen shake, path limits, pack alarm.
- **Their game loop does not carry over.** It is find, fight, tame, ride and craft armour, led by a trader companion. Nublar stays fossil, DNA, egg, paddock. What carries over is small: taming details, commands, feedback effects.
- **The "territory system" is world generation**, not animal behaviour (`Territory.java:26-38`). Nublar's rule of no home territory (D165, D166) stands.
- **Nothing becomes a dependency.** Every item is an idea built in Nublar's own code.

## 2. What goes into the plan

### 2.1 Game decisions

| D | What changes in game | Package | What the mods do |
|---|---|---|---|
| D487 | **Riding, later.** Players will ride the Triceratops, the Gallimimus and the Brachiosaurus. Not in Beta; a backlog row holds it. | Unassigned backlog | The owner boards a tamed adult; steering needs a saddle; left and right click are two mounted attacks (`MountComponent.java:70-174`) |
| D488 | **Two server switches**, both on by default: wild dinosaurs may target players; tamed dinosaurs may attack other players. | M0.B00, F2.4, F2.6 | The same two settings per species (`AbstractComplexMob.java:281-302, 452-458`) |
| D489 | **Footsteps and stomps shake only a player on the ground** (or on a grounded mount). A player who jumps, falls or flies feels none. Roars shake everyone in range. | F2.3 | Steps, stomps and death falls check the ground; roars and screams do not (`ShakeInstance.java:289-297`) |
| D490 | **A footstep is one short downward dip of the view**, stronger for heavier animals. Roars keep the smooth noise. This changes D324 for footsteps. | F2.3 | A single spring dip of about 1.1° at the feet of a mid-size animal, 0.3 s; roars are a kick plus noise (`ShakeUtil.java:10-29, 62-95`) |
| D491 | **A coloured light flash, not now.** A fence short circuit or a lab accident may need one, so a backlog row holds it. It needs own shaders, which D355 rules out today. | Unassigned backlog | Used once: the boss explosion lights 20 blocks teal for 2 s through the mod's own post-processing (`SculksaurEffects.java:151-168`; `ColoredLightPass.java:47-104`) |
| D492 | **A hungry animal warns before it starves.** It is short-tempered: it warns a player in its space sooner and attacks if the player stays. | F2.4, F2.6 | An animal low on its resource tolerates a nearby target for a while, then attacks; an empty one attacks at once (`ObsidiceratopsTargetGoal.java:18-53`) |
| D493 | **Three advancements per species:** first hatched, first raised to adult, first tamed. No defeat step. | F1.12, F2.1, F2.6 | Stamps per creature for spot, defeat, tame and master (`BadgesPage.java:37-45`) |
| D494 | **Animated in-hand models are decided per item** when the item is planned. The tablet and the tracking beacon may use one. | Global constraints, Unassigned backlog | Six weapons have an animated model in first and third person (`CommonClient.java:98-108`) |
| D495 | **A feeder builds a little trust.** An animal that eats from a feeder trusts the last player who filled it by hand a little more. A hopper fill gives none. Start value +2, set in playtest (a hand-feed gives +10). | F2.6, F3.3 | Not in the mods; Nublar's own idea |
| D496 | **A "go there" command** for tamed animals, in Beta, beside follow, stay and defend. | F2.6 | An item sends owned raptors to the block the player points at (`RaptorTalonItem.java:26-58`) |
| D497 | **A badly timed feed has a cost.** A stressed animal refuses the food, plays its warning and gains a little stress. A stressed carnivore may also snap. | F2.6 | A failed tame makes the flyer scream and attack the feeder (`ChorusoatlEntity.java:538-545`) |
| D498 | **Animals react to a wrecked habitat.** Breaking a feeder, a nest block or a feeding tree near an animal raises its stress. Parents attack a player who breaks their nest or egg. | F2.0, F2.5, F2.6 | 1 in 4 chance to turn on a player who breaks a log within 16 blocks (`BlockMixin.java:19-35`) |
| D499 | **Status effects on the player.** A big stomp and a close T. rex roar slow the player for about 2 s. Venom attacks use blindness, nausea and poison. The Dilophosaurus spit keeps 30 s of blindness and gets a short nausea; going into water washes the spit and its effects off. Each effect has its own server switch, on by default. | F2.6, F2.7 | Stomp and pack scream give 3 s of "Dazed", which adds 5 s of nausea, slowness and blindness (`MobEffectDazed.java:19-30`) |
| D500 | **Mouth effects start inside the mouth**, between the upper and the lower jaw, at points measured on each posed model. Never at a jaw tip. This changes D339 for mouth effects. | F2.3 | The first mock-up started the roar spit at the lower jaw tip, as D339's "bone nearest the tip" gave. Archie's uses marked points (`ModelLocator.java:14-21`) |
| D501 | **Roar saliva is flung, not sprayed.** Small droplets fly off the teeth, tongue and lips at uneven moments. It is not a jet from the throat and not an even rate. Strands between the teeth hold a moment before they snap. | F2.3, Art list | No footage of flying roar saliva was found in the films or games sampled (guide 2f) |
| D502 | **The roar breath is organic rings plus mist.** The D399 rings stay but become uneven, wobbling and larger, about a head length across; clean small rings read as a special attack. Faint mist joins them where it fits, in cold places. | F2.3, Art list | A bull elk's breath in cold air: a wisp that grows to a head length and fades (guide 2f). Archie's uses rings (`LushsaurEffects.java:66-68`) |
| D503 | **Water after a drink comes out of the mouth**, along the seam between the jaws, as several thin strands that thin out in about 2.5 s. Not one drop and not points under the jaw. | F2.3, Art list | Prehistoric Planet and Jurassic World Evolution 3 drinking shots (guide 2f) |
| D504 | **The Dilophosaurus spit is black.** A small ragged glob with trailing flecks flies in an arc and lands as a round splash; a splat stays on the target a short time. | F2.3, F2.6, Art list | Jurassic Park (1993) and ARK (guide 2f); the glob shape comes from the mod's own `spitparticles.png` |
| D505 | **Open: when the spit leaves.** The plan fires it at tick 20. In the clip the mouth is widest at tick 7 and nearly shut at tick 20. Default: tick 7. | F2.6 | Measured on the posed model (`build/concept-render/vfx/placement-dilophosaurus.png`) |

### 2.2 Improvements that need no decision

| What changes in game | Package | What the mods do |
|---|---|---|
| **No pose snap when an action interrupts a blend.** An attack, flinch or roar that starts just after the animal begins to walk blends from the pose on screen, not from the walk's first frame. Nublar's own code comments name this gap (`DinoAnimator` class comment). | F2.3 | Copies the last drawn pose when a transition is interrupted (`TransitionNode.java:35-60, 200-210`) |
| **Blood drips, plant bits and ground chips bounce once on solid ground and settle; roar saliva vanishes when it hits something.** A drip keeps 10 to 20 % of its speed after the hit. Vanilla particles do not bounce. Water after a drink follows D503. | F2.3 | `ParticleMotionCollisionComponent.java:81-127`; for example `obsidiceratops_drink.particle.json:50` |
| **Charge details for the Triceratops ram.** Start only from 6 blocks or more; stop and aim until within 15° or 15 ticks pass; warn; run with a time limit of 7 to 9 s; refresh the path every 4 to 8 ticks; end the charge if the target leaves range. | F2.6 | `GoalChargeMeleeAttack.java:57-90, 104-180`. Two faults in theirs not to copy: a charge can end with no attack, and it never checks range |
| **A tamed animal runs to catch up, then walks**, with a gap between the two limits so it does not flicker. The task plan sets the distances. | F2.6 | The companion runs at twice the speed when far behind (`FollowFriendGoal.java:88-107`) |
| **Effects start at measured points, not at a bone's centre**: mouth points inside the mouth (D500) and offsets from a bone elsewhere, such as the sole. They are held in species data. No model change. | F2.3 | Named points with their own offset (`ModelLocator.java:14-21`; `LushsaurEffects.java:66-70`) |
| **Less network load in big herds.** Code rule: no per-tick countdown in synced entity data; sync an end time once. | Java guide | Their animals write three synced counters every tick (`LushsaurEntity.java:363-379`) |
| **The smooth-motion check (D427) uses named clips**: Velociraptor, Triceratops and Brachiosaurus, which have the most unevenly spaced keys (22.9 %, 20.7 %, 16.9 %). No new curve code unless the comparison shows a difference. | F2.3 | Their curve uses the key times; GeckoLib's does not (`Keyframe.java:154-199`) |

### 2.3 Checks added to existing tasks

| Check | Why it matters in game | Package |
|---|---|---|
| Does a clip that fades out still fire its sound and particle markers? | Doubled footsteps when a walk blends into idle | F2.3 |
| Does a hidden clip's clock keep running? | A head or tail clip that restarts mid-way | F2.3 |
| Does a one-shot hold its last frame while it blends out? | A "stuck" frame at the end of an attack | F2.3 |
| Use vanilla's entity-following emitter for effects that must stay on a moving animal. | Drips that trail behind the animal | F2.3 |
| Do young animals shake the screen? Start value: adults only. | Constant shake in a paddock with young | F2.3 |
| Low effects preset: does a heavy effect get a cheap stand-in? | A stomp with no feedback at all on Low | BH.1 |
| Path arrival height for tall animals (half the body height above 2 blocks). | A Brachiosaurus that circles a point on a slope | F2.5 |
| An animal does not turn during a sweep or a stomp. | A tail sweep that tracks the player like a turret | F2.6 |

The first three run on GeckoLib 5.5.8, after the version move in D412.

## 3. Left out, and why

| Item | Reason |
|---|---|
| The Bedrock-format particle runtime | It has its own renderer, skips the vanilla Particles setting and caps only per emitter (`ComponentType.java:23-46`; `InstancedParticleRenderer.java:34-61`). Vanilla particles cover every planned effect; the useful parts are taken one by one in 2.2 |
| Bloom, screen distortion, fog | Own post-processing shaders; D355 |
| Push out of walls | The mod still deals the damage and its push direction is unreliable (`AbstractComplexMob.java:305-337`). Nublar gives in-wall damage to the body on purpose |
| Worn gear on dinosaurs | Saddles and chests are bones inside each dinosaur model, shown by state (`CoralosaurClient.java:128-132`). Nothing in Nublar's plan asks for worn gear; riding is D487, later |
| Clips on the player's body | Nothing planned needs player animation (`VirtualModelManager.java:42-49`) |
| Territories and a raptor home range | World generation; home territory is ruled out (D165, D166). Nest guarding is already in F2.5 |
| Totems, a trader companion, a boss with weak points, armour sets | A different reward loop |
| A stolen egg that hatches tame | A Nublar hatchling starts wild (D17) |
| A guidebook with stamps | A guide book is an unassigned backlog row; kept as reference |

Already in Nublar's plan, so nothing to add: late-viewer animation sync (F2.1), parents that help a hatch (unassigned backlog), need states that change temper (F2.0, F2.4), pack courage and shared alarm (F2.4, F2.5), sneaking with food (D287).

## 4. How Archie's Dinosaurs plays

A trader companion appears near the player in a creature's biome, follows on request and trades. Each creature has stamps: spot, defeat, tame, master. Master needs the first three plus that creature's crafted armour, and unlocks a totem that gives a permanent buff within 40 blocks (`TotemBlock.java:173-194, 234-242`).

| Creature | Health, speed | Where | What it does | How it is tamed |
|---|---|---|---|---|
| Lushsaur (shelled, 11.5 blocks) | 120, 0.2 | One buried adult per Lush Caves site | Flees a player who is not sneaking. Buries itself; three hits dig it out. Headbutt, bite, tail swing, stomp, charge | Glow berries: the 5th and each later one has a 1 in 5 chance (`LushsaurEntity.java:552-562`) |
| Therimoss (clawed biped, 7 blocks) | 98, 0.3 | One adult per jungle site | May turn on a player who breaks a log nearby. Claw combo, beak slam, thrown dirt. Climbs walls | A cluster of 20 food blocks; after it eats twice, each hand-feed has a 14 % chance (`GoalTherimossEatPile.java:168-214`) |
| Coralosaur (sea serpent, 20 blocks) | 224, 0.2 | Buried in a Warm Ocean nest | Gives water breathing to nearby players while buried. Grabs, drags down and buries a victim. Turns fish and guardians on its target | Five coral stews at its buried head (`CoralosaurEntity.java:202-217`) |
| Obsidiceratops (horned, 9 blocks) | 100, 0.3 | One adult per Nether site | Lava reserve of three states; the lower it is, the sooner it attacks. Drinks lava. Horn, tail, charge | Magma blocks: the 14th and each later one has a 1 in 10 chance (`ObsidiceratopsEntity.java:485-495`) |
| Chorusoatl (flyer, 9 blocks) | 140, 0.2 (flying 1.0) | Flocks of 3 to 5 in the End | Screams a warning that pushes intruders back and calls the flock. Bite, hit, spit, air strike | One chorus fruit, 50 %; a failure makes it attack (`ChorusoatlEntity.java:538-545`) |
| Sculkraptor (3 blocks) | 34, 0.4 | Spawns alone in the Deep Dark | Blind; hunts by sound. Alone it flees; four together build and guard a nest | Not tameable. The nest egg hatches owned by whoever placed it |
| Sculksaur (boss, 12 blocks) | 500, 0.4 | Appears 30 to 90 s after a Warden | Takes 10 % damage until six wart groups are shot off. Sonic blast with a 5 s wind-up | Not tameable |

- **Breeding:** two fed adults within 4 blocks; one carries an egg and lays it on the right ground. No male or female (`GoalBreedWithEgg.java:52-102`).
- **Eggs:** five growth steps on random ticks. Two adults within 16 blocks triple a Lushsaur egg's chance per step. An Obsidiceratops egg breaks without lava within 5 blocks. Honeycomb pauses an egg (`DinoEggBlock.java:53-199`).
- **Growth:** about 20 minutes from hatch to adult; food speeds it up.
- **Faults in theirs worth a test in ours:** a config stat that is never applied and a baby health rule that never runs (`ServerConfig.java:262-272`; `PetComponent.java:87-105`); a tame counter that is not saved (`CoralosaurEntity.java:202-231`); owner checks that can fail after a reload (`RaptorTalonItem.java:26-58`).

## 5. Reference numbers for animation and effects

Another mod's values, for agents and animators to compare against. Nublar's plan values win where they exist.

**Walk and run** (cycle time and stride at steady speed; from clip data and the gait code)

| Creature (length) | Walk | Run |
|---|---|---|
| Raptor (3 blocks) | 0.60 s, 1.2 blocks | 0.42 s, 2.0 blocks |
| Biped (7 blocks) | 1.25 s, 2.5 blocks | 0.75 s, 3.6 blocks |
| Horned quadruped (9 blocks) | 1.52 s, 3.0 blocks | 0.52 s, 2.5 blocks |
| Shelled quadruped (11.5 blocks) | 1.43 s, 2.9 blocks | 0.48 s, 2.3 blocks |
| Boss biped (12 blocks) | 1.37 s, 2.7 blocks | 0.67 s, 5.3 blocks |
| Sea serpent (20 blocks), swimming | 2.14 s, 4.3 blocks | — |

- The leg cycle follows distance moved, so feet match ground speed; it switches to the run clip above 0.20 blocks per tick (`EntityLocomotion.java:80-139`).
- Turning on the spot moves the legs: above 1.5° per tick, each extra degree counts as 0.012 blocks walked (`EntityLocomotion.java:97-118`). A start value for D346.
- Turn lean: roll against the turn rate × 0.8 to 1.3, limit 15° to 20°, eased 0.2 to 0.3 per tick (`CommonRootOperations.java:124-134`). A start value for D337.

**Attacks**

| Move | Clip length | Hit |
|---|---|---|
| Quick bite, 11.5-block animal | 0.79 s | tick 8 (`LushsaurEntity.java:158-165`) |
| Headbutt, same animal | 0.75 s | tick 10 |
| Headbutt, horned quadruped | 2.63 s | tick 10 |
| Tail swing, 11.5-block animal | — | tick 20, reaches 4 blocks |
| Boss bite; tail attack; roar | 1.38 s; 2.28 s; 5.72 s | bite at tick 8, tail at tick 18 |
| Charge warning before the run | 2.3 s and 4.05 s | — |

**Camera shake**

| Event | Reach | Shape |
|---|---|---|
| Footstep, by body mass | 9.5 to 14 blocks: `min(18, 5 + 2√mass)` | One downward dip, 0.3 s, fading in a straight line with distance |
| Tail stomp, death fall | 6 to 15 blocks | A hard kick plus light noise, 0.7 to 1.2 s |
| Roar | 15 to 20 blocks | One kick, then noise for up to 5 s |
| All shakes together | — | Added up, then limited to ±8° tilt and turn, ±12° roll (`ScreenShake.java:77-101`) |

**Dust.** The main dust sprite is ten 16×16 frames in campfire-smoke style, played once over the puff's life (`sculksaur_walk_2.particle.json:35-45`). Ground chips take the texture of the block under the foot.

**Seen in the video:** the red hit tint on a creature lasts about 0.5 s; a large animal turns from head-on to broadside in about 1.7 s and steps as it turns.

## 6. How this was checked

- **The two mods:** every statement above about their code was checked against the decompiled source by two Codex astra xhigh audits (notes 09 and 10). I checked five of those lines myself.
- **Nublar's plan:** I read the plan text behind each item on 2026-12-02. The packages and decision numbers above are the reference.
- **Not covered:** sound design (the audio could not be analysed), the frame cost of any effect, and behaviour with shader packs.
