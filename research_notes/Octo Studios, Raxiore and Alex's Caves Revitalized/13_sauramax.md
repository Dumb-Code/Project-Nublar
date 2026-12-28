# SM: SAURAMAX datapack beta 0.01 and resource pack

Scope: `saura_data` (datapack) and `saura_pack` (resource pack). A player morphs into a Spinosaurus or an Ankylosaurus.

Path short forms used in the tables: `F/` = `saura_data/data/sauramax/function/`, `D/` = `saura_data/data/sauramax/`, `AJ/` = `saura_data/animated_java/data/animated_java/function/`, `P/` = `saura_pack/assets/`.

Files: 10579 in scope (9705 mcfunction, 190 json, 612 png, 38 ogg, 29 mcmeta, 2 ajmeta, 1 vsh, 1 bbmodel, 1 txt). Read: every hand-written function in `D/function` (192 files: 89 logic files read whole, 103 animation files; of the animation files, the 3 control files and samples were read whole and the rest were read as their distinct normalised lines, because they are one template; `logged/back_damage_work` is one 3-line block repeated 124 times), all sauramax and minecraft json, `admin guide.TXT`, `pack.mcmeta`, the shader, fonts, sounds.json, atlas, Korean lang.

Not read file by file, with the reason: the generated Animated Java rig files (about 9500 in the overlay; read by pattern: summon, root, locator, control and sample frame files, every event sub-function); `P/minecraft/lang/원본그거ㅗ.json` (426 KB, 5818 keys, a copy of the Korean vanilla language file; searched by script, not read); png and ogg binaries (checked by dimensions, alpha, header; 20 HUD images viewed); `saura_pack/assets.ajmeta` and `burn_pottery_sherd.bbmodel` (exporter metadata, head only or listed); item model json of the blueprint rigs (parsed by script); the 16-file stale base folder `saura_data/data/animated_java` (compared by script).

## Morph, crafting, loop

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM1 | Craft "Sauro DNA", eat it to become a dinosaur, eat another to turn back | Shapeless: 7 glass + 1 sniffer egg + 1 dragon breath, gives 4; result is a gold ingot with `custom_data {skill:"morph"}`, `consumable` 3 s, eat animation | D/recipe/sauro_dna.json; D/advancement/morph.json; F/morph_condition.mcfunction:1-5 | Poor fit for morphing; the "consumable component turns any item into a use-action" trick fits field tools |
| SM2 | Recipe appears in the book for each new player | `recipe give` to anyone without a `DinoID` score | F/tick.mcfunction:1 | Grant park recipes on first join |
| SM3 | While the DNA is being eaten, chat warns to empty hotbar 1-6, 9 and the top-left slot | Advancement on `minecraft:using_item`; only if not already a dinosaur; not revoked until turning back, so it prints once | D/advancement/morphing.json; F/morph_warning.mcfunction:1; F/back_to_human.mcfunction:83 | Warn before an action that overwrites inventory |
| SM4 | Gameplay loop: hunger and water fall every tick, so the player hunts and drinks; fighting causes bleeding and fractures; sitting heals and recovers stamina; sleeping saves the animal before logout; death is "Extinction" | Rows below | F/basic/setting.mcfunction:1-117; `P/minecraft/lang/ko_kr.json` (`deathScreen.title`) | A clean survival loop for a future play-as-dinosaur mode, or for NPC dinosaur needs |
| SM5 | Each species is a tag bundle and a block of numbers set at morph | Spino tags `Spino, L, Dino, Carn, Aqua`: food 20000/25000, water 9000, blood 9000, bone 20000, armor 10, scale 2.4, max health 250. Anky `Anky, L, Dino, Herb`: food 30000/35000, water 25000, blood 20000, bone 20000, armor 27, scale 1.5, health 250 | F/morph/spino.mcfunction:3-44; F/morph/anky.mcfunction:3-43 | Start numbers per species in one data record |
| SM6 | Dinosaur body rules via vanilla attributes | jump_strength 0, step_height 1.5, safe_fall_distance 2.5, fall_damage_multiplier 500, knockback_resistance 1, entity_interaction_range 7, oxygen_bonus 20, water_movement_efficiency 1, attack_damage 1e-23 | F/morph/spino.mcfunction:26-44; F/morph/basic.mcfunction:26-30 | Shows which vanilla attributes give a heavy animal feel |
| SM7 | The human body is hidden and replaced by the rig | Invisibility 1 s reapplied every tick; hearts and armor HUD textures are fully transparent | F/basic/setting.mcfunction:115; P/minecraft/textures/gui/sprites/hud/heart/ | Poor fit (no morphing), but hidden-HUD technique works for a ride or cage view |
| SM8 | Turning back restores every attribute and removes the control items | 19 attributes reset to literal vanilla defaults; `clear` by `custom_data skill:*` | F/back_to_human.mcfunction:74-83; F/reset_attribute.mcfunction:1-19 | Prefer attribute modifiers that can be removed over writing base values |
| SM9 | A human mount and an admin command set exist | `heal`, `teleport {location}` (kills click boxes, moves player and all rig parts by `DinoID`, rebuilds), `back_to_human`, `give_sauro_dna`; bilingual guide file | `saura_data/admin guide.TXT`; F/teleport.mcfunction:1-9; F/heal.mcfunction:1-5 | A one-command "move the whole multi-part animal" debug tool |
| SM10 | Two admin rules stored in a scoreboard | `#useInteraction RuleSet` (1 = click boxes on) and `#saveTick RuleSet` (save time in ticks); neither has a default | F/load.mcfunction:15-21 | Poor fit; a config file with defaults is better |

## Controls and input

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM11 | Attack with the F key (swap hands): the hotbar button item lands in the offhand, the pack reads it and puts it back | Offhand gold ingot with `skill:attack` grants the left-click advancement; hotbar 8 is refilled | F/basic/setting.mcfunction:28; F/lmb.mcfunction:5-7 | A server-only extra keybind for datapack-style features; poor fit where a real keybind exists |
| SM12 | Calls, rest and eat are also hotbar buttons pressed with F | Hotbar 0-3 pottery sherds (calls), 4 eat/drink/hunt, 5 rest/get up, 8 attack; inventory slot 0 is the save button | F/morph/basic.mcfunction:1-24; F/basic/setting.mcfunction:54-57,70,75 | Command wheel as hotbar items; poor fit with GUIs available |
| SM13 | Right click anywhere triggers the heavy attack | Buttons carry `consumable {consume_seconds:10000000, sound:intentionally_empty, has_consume_particles:false}`, so `using_item` fires with no visible effect | F/morph/basic.mcfunction:1-10; D/advancement/rmb2.json; F/rmb2.mcfunction:1-3 | Silent endless-use item as a hold-to-act input (binoculars, scanner, tranquiliser aim) |
| SM14 | Left click works by hitting invisible boxes around the player | `player_hurt_entity` / `target_hit` advancements; optional interaction entities around the player; vanilla damage made 1e-23 | D/advancement/lmb.json; F/basic/reset_click.mcfunction:1-19 | Poor fit; a mod has real input events |
| SM15 | Movement keys are read as data predicates | Predicates for W, A, S, D, four diagonals, idle, sprint, sneak, jump via `type_specific.player.input` | D/predicate/*.json | For datapack work only; a mod reads input directly |
| SM16 | Holding sneak makes the animal crouch | Tag `Crouch`; base speed 0.15 (times vanilla sneak factor) and crouch clips with 10-tick blend | F/basic/standing.mcfunction:26; F/basic/move_speed.mcfunction:3 | Stalking posture for predators |

## Movement, speed, swimming, sitting

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM17 | Heavy walking pace, different per species and state | Spino base: walk 0.06, sprint 0.092, sprint in water 0.12, swim 0.15, swim sprint 0.2, stunned 0. Anky: 0.038, 0.08, 0.08, swim 0.15 | F/basic/move_speed.mcfunction:2-20 | Start values for large-animal speeds |
| SM18 | A tired animal can still run: vanilla blocks sprint at food 6 or less, so the pack swaps base speed by stamina | While stamina >= 7 and moving forward with sprint: 0.07 (the client adds +30 percent); otherwise sprint-key held gives flat 0.092 | F/basic/move_speed.mcfunction:5-6 | Useful when reusing the food bar as stamina |
| SM19 | Spino wades, floats and walks the bottom as three separate states | `InWater` = water at feet; `Swim` = water at feet and below; `underWater` = water at feet and at +2, not below. Water is a block tag of 21 blocks (water, kelp, seagrass, corals, cauldron) | F/swim/spinosaurus.mcfunction:1-3; `saura_data/data/minecraft/tags/block/in_water.json` | Semi-aquatic animals need wade/surface/submerged states and a plant-aware water tag |
| SM20 | Spino hovers in water instead of sinking | Aqua tag: gravity 0 when water at y+0.1, else 0.08 | F/basic/setting.mcfunction:92-93 | Cheap buoyancy for a swimming animal |
| SM21 | Rest: sit down (26 ticks), stay, get up (21 ticks); speed and jump are 0 during the change and while sitting | `Shifting` 26 or 21 counts down and locks another toggle; button label flips to "Get Up"; Spino only, not in water | F/sit/work.mcfunction:1-11; F/sit/spinosaurus/sit.mcfunction:1-2; F/sit/spinosaurus/stand.mcfunction:1-2; F/basic/setting.mcfunction:85-89 | Transition lock timers equal to clip length |
| SM22 | A drop of 2.7 blocks or more breaks the Spino leg | `fall_one_cm` >= 269: 200 fall damage, bone gauge 0, slowness II 300 s, 26-tick stun | F/basic/setting.mcfunction:19; F/fall/spino.mcfunction:1-4 | Fall fracture for giants (the 200 extra damage nearly kills) |
| SM23 | A broken animal limps and cannot sprint or use the heavy attack | `Broken` = player has slowness; limp clips; skill blocked | F/basic/standing.mcfunction:24,27; F/attack/time.mcfunction:4-5 | Injury state that removes abilities, not only speed |

## Turning and head look

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM24 | The body swings round slowly toward the walk direction instead of snapping with the camera | Target point 3 blocks from the player at camera yaw plus key offset (0, ±45, ±90, ±135, 178); follower on a 2.8-block circle steps 1 block of chord per tick; see How it works A | F/basic/turn/spino.mcfunction:11-30,39-47 | Turn-rate limit by geometry; a mod can use angle stepping, same feel |
| SM25 | A sharp reversal stops the animal and it turns on the spot with a turn clip | Follower 2 blocks or more from target: speed 0 (Spino; Anky 1.5); 1.5 or more: `Stop_turn` tag | F/basic/turn/spino.mcfunction:34-36; F/basic/turn/anky.mcfunction:35-36 | Turn-in-place threshold on heading error |
| SM26 | Turn speed depends on the state | Lateral nudge per tick: walk or pivot 0.3, run 0.15, limping 0.2, in water 0.35 (Anky 0.2/0.2/0.1/0.35) | F/basic/turn/spino.mcfunction:39-43; F/basic/turn/anky.mcfunction:39-43 | Per-state turn radius: running turns wide, water turns tight |
| SM27 | Which turn clip plays comes from the sign of the yaw change this tick | old yaw - new yaw, wrapped to ±180: >= 1 left, <= -1 right; only while pivoting | F/basic/turn/spino.mcfunction:9,84-92 | Simple turn-direction detector |
| SM28 | The head looks where the player looks, with its own lag | Second follower pair; head yaw eased (target radius 2.8 Spino, 0.5 Anky), head pitch = camera pitch x 0.8 (Anky 0.5) | F/basic/turn/spino.mcfunction:63-78; F/basic/turn/anky.mcfunction:65-78 | Head as a separate part with damped yaw and scaled pitch |
| SM29 | Head locks forward while grabbing, pitch zeroed while eating or drinking | `EatingLive`: head yaw = body yaw | F/basic/turn/spino.mcfunction:79-81 | Disable look-at during mouth animations |
| SM30 | While sitting the head still follows the look; while saving it snaps to the body | Head-only turn function vs generic reset | F/basic/turn/spino_only_head.mcfunction:1-44; F/basic/turn/generic_save.mcfunction:1-11 | Rest keeps head alive, sleep freezes it |
| SM31 | An Anky tail attack picks left, right or centre from where the head points | Head yaw minus body yaw >= 20 right, <= -20 left, else middle; latched while `Attack`=0 | F/basic/turn/anky.mcfunction:95-106 | Pick a directional attack clip from aim offset |

## Stamina, hunger, thirst, blood, bone, healing

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM32 | Stamina is the vanilla food bar, drawn as claw icons; running drains it | Hunger effect 1 s reapplied: Spino amplifier 25, Anky 30 (about 1 food point per 31 / 26 ticks) [inf from vanilla exhaustion]; no drain while pivoting. Effect renamed "Exerting" | F/load.mcfunction:28; F/lost_stam.mcfunction:1-3; P/minecraft/textures/gui/sprites/hud/food_full.png | Reuse of a synced vanilla value; a mod can use its own attachment |
| SM33 | Stamina comes back only after 250 ticks without running, a little at a time, faster when resting | Every 250 ticks a 1-unit saturation effect (amplifier+1 food points) [inf]: standing 1, sitting Spino 3, Anky 2; walking Spino only if stamina >= 13 | F/basic/setting.mcfunction:82-84; F/regen_stam.mcfunction:1-8 | Delayed recovery, scaled by posture |
| SM34 | An Anky tail swing costs stamina | Needs stamina >= 2; hunger amplifier 100 for 1 s (about 2.5 points) | F/attack/time.mcfunction:7-10 | Heavy attacks cost stamina |
| SM35 | Food and water each drop 1 per tick | Spino full food 25000 = 20.8 min, water 9000 = 7.5 min; Anky 35000 = 29 min, 25000 = 20.8 min | F/basic/starve_and_dehydrate.mcfunction:1-2 | Per-species need drain; thirst faster than hunger for a fisher |
| SM36 | Empty food or water hurts every 10 seconds | 200 ticks at 0: starve 10, dry_out 13 | F/basic/starve_and_dehydrate.mcfunction:4-11 | Separate damage types per need |
| SM37 | Standing in water slowly refills water | +2 per tick against -1 drain | F/basic/setting.mcfunction:95 | Passive soak for semi-aquatic species |
| SM38 | Healing costs extra food | 1 extra food per tick while not at full health (see fault for Anky) | F/basic/heal.mcfunction:6 | Healing tied to hunger |
| SM39 | Health regenerates only when fed and not bleeding, better while resting | Natural regen off; needs food icon step >= 5 (food about 37.5 percent or more) and water >= 1; regeneration I, sitting II, 3 s, Spino only | F/basic/setting.mcfunction:114; F/basic/heal.mcfunction:1-4; F/load.mcfunction:127 | Heal gates: fed, watered, clot closed, resting |
| SM40 | A bite or claw starts a bleed; blood drains faster the more the victim moves | +600 `BleedTick` per hit (cap 36000), clot speed 3 per tick (+10 sitting). Blood per tick: still 2, walking 3, running 4, sitting 3 | F/attack/spino/bite.mcfunction:19; F/basic/bleed.mcfunction:1-5; F/basic/bleed_speed.mcfunction:2-5 | Bleed where moving costs blood and resting clots: a real choice to flee or lie down |
| SM41 | Running out of blood kills | 50 explosion damage every tick at Blood 0 or less | F/basic/bleed.mcfunction:22 | Use a custom damage type and death message |
| SM42 | Blood refills after the bleed closes | +5 per tick (Spino only); HUD shows a white-cross healing icon | F/basic/bleed.mcfunction:15-20; F/ui/action_bar.mcfunction:33,39 | Distinct "recovering" icon from "bleeding" icon |
| SM43 | A bleeding dinosaur leaves a blood trail | Red concrete block particle 1 block behind the head, 2 per tick, within 30 blocks | F/basic/bleed.mcfunction:10 | Trail particles make wounded prey trackable |
| SM44 | Bones have a gauge; a tail hit takes a large piece; at zero the leg breaks | Gauge 20000, Anky hit -7000 (dinosaur victims), refill +1 per tick (1000 s), clamped 0..max; break gives slowness III 500 s and a 26-tick fall clip | F/attack/anky/swing.mcfunction:32-35; F/heal_bone.mcfunction:1-3; F/basic/break.mcfunction:1-2 | Fracture gauge separate from health; three heavy hits break |
| SM45 | A heavy hit also causes shock | Wither VI for 5 s (bite) or 10 s (slash), renamed "Shock" with own icon and death message | F/attack/spino/bite.mcfunction:28; F/attack/spino/slash.mcfunction:29; P/minecraft/lang/ko_kr.json | Reuse vanilla effects as named injuries (rename, re-icon) |
| SM46 | Full heal command | Instant health VI for 10 ticks, bleed 0, blood full, slowness and wither cleared | F/heal.mcfunction:1-5; F/basic/setting.mcfunction:9-11 | A healing timer score is a simple admin and morph reset |

## Attacks and hit tests

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM47 | Spino bite: quick, on left click | Clip 13 ticks, cooldown 13, damage window ticks 2-12 of the countdown; 15 to mobs, 7 to dinosaurs and bodies | F/attack/time.mcfunction:2-3; F/basic/setting.mcfunction:41; F/attack/spino/bite.mcfunction:22-25 | Window inside clip, not on click |
| SM48 | Spino claw slash: heavy, on right click | Clip 26, cooldown 45, window 10-25; 25 / 14 / 14; arm-swing sound at frame 0 | F/attack/time.mcfunction:4-5; F/basic/setting.mcfunction:42; F/attack/spino/slash.mcfunction:23-26 | Light and heavy pair with different windows |
| SM49 | Anky tail club: slow wind-up, short window | Clip 36, cooldown 60, window ticks 17-22 of countdown 35; 50 / 30 / 30; slowness III 500 s on mobs; mace smash sound and 30 mace item particles at the club tip | F/attack/anky/swing.mcfunction:21-36; F/basic/setting.mcfunction:44 | Impact sound and particle only when something is hit |
| SM50 | A standing Anky cannot turn during its swing | `CantTurn` 35 if idle | F/attack/time.mcfunction:7; F/basic/turn/anky.mcfunction:39-42 | Lock rotation through an attack |
| SM51 | Stun cancels attacking and freezes movement | `StunTick` > 0 sets `Stun`: no attack input, speed 0, no new clips | F/basic/setting.mcfunction:23-24,32 | One stun flag checked by every action |
| SM52 | Hits land where the animated jaw, claw or club really is | Invisible locator entities carried by the rig move every tick; a hit is a victim overlapping a 1x1x1 box centred on a locator | F/attack/spino/bite.mcfunction:6-9; AJ/spino_head/root/zzz/3.mcfunction:1 | Bone-attached hit points sampled each active tick |
| SM53 | A large body-mounted box adds reach | Interaction entity 2 wide, 4 or 3 tall, riding a body locator; test is reversed: for each candidate a 1x1x1 box at its feet is checked against the big box, then the nearest candidate is tagged | F/attack/spino/bite.mcfunction:12; F/morph/spino.mcfunction:52-65 | A volume plus points covers both close and tip hits |
| SM54 | Each swing hits each target once | Tag `<DinoID>attacked` added on hit, removed when the swing ends | F/attack/spino/bite.mcfunction:31; F/attack/end.mcfunction:1; F/basic/setting.mcfunction:48-50 | Per-swing hit set |
| SM55 | Dinosaur victims are found by their own large hit box or their player box | 3x5 interaction "Hitbox" follows each player (only when click boxes are on) | F/attack/spino/bite.mcfunction:9,15; F/basic/reset_click.mcfunction:6 | Oversized hurt box for a big model |
| SM56 | Damage ignores the vanilla invulnerability cooldown | Custom damage types `sauramax:no_cool` (message "attack") and `eat`, both in `bypasses_cooldown` | D/damage_type/no_cool.json; `saura_data/data/minecraft/tags/damage_type/bypasses_cooldown.json` | Multi-part and chew damage need a no-cooldown type |
| SM57 | Attacks skip rig and technical entities | Entity tag `save_from_dino` (28 types: displays, interaction, marker, item, projectiles, minecarts...) | `saura_data/data/minecraft/tags/entity_type/save_from_dino.json`; F/attack/anky/swing.mcfunction:7 | Exclusion tag for area damage |
| SM58 | An unused line-of-sight test: march a probe from eyes toward the nearest player | 0.2 blocks x 5 per call x 24 calls = 24 blocks, stops in any non-air block, success within 1 block; crit particles as debug | F/raycast/test.mcfunction:1-7; F/raycast/raycast_tick.mcfunction:1-6 | Poor fit; a mod has clip(); only the debug-particle idea |

## Eating, drinking, hunting

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM59 | The eat button changes to Eat, Drink or Hunt by what is at the mouth | Mouth locator, 1 block back: small prey within 3 = hunt; big prey within 3 and not swimming = hunt; water at or below the mouth or feet = drink; else eat. Icon and label colour change. Hunt beats drink beats eat | F/basic/eat/spino/item_condition.mcfunction:6-30 | Context prompt driven by the animated mouth position |
| SM60 | Small prey is picked up in the jaws, then swallowed | `Eat` 40; frame 6: 0.5 damage and prey rides the mouth locator; frame 25: 500 damage, +1600 food, clamp to max | F/basic/eat/spino/grab.mcfunction:1-15; F/basic/eat/spino/swallow.mcfunction:2-9; AJ/spino_head/animations/eat/zzz/frames/6.mcfunction | Grab and swallow as animation events; prey as passenger of a bone |
| SM61 | A missed grab cancels the eat | No prey at frame 6: `Eating` removed, `Eat` 0 | F/basic/eat/spino/grab.mcfunction:10-15 | Events re-check the target |
| SM62 | Big prey is held and chewed | `Eat` 105: every 10 ticks 5 damage and +500 food; prey pulled 0.2 per tick toward the mouth; five-part chew sounds at frames 0,10,27,40,56 | F/basic/eat/spino/tick.mcfunction:1-7; AJ/spino_head/animations/eat2/zzz/frames/zzz/ | Feeding on a large carcass or live prey as a sustained state |
| SM63 | Moving drops the prey | Any movement key ends eating and drinking; prey dismounted | F/basic/standing.mcfunction:31-36; F/basic/eat/spino/drop.mcfunction:1-5 | Interruptible actions |
| SM64 | Prey size comes from two entity tags | `food_for_spinosaurus` (22 types incl. villagers, fish), `big_food_for_spinosaurus` (12 types incl. ravager, iron golem); size tags M, L, XL exempt dinosaurs | `saura_data/data/minecraft/tags/entity_type/food_for_spinosaurus.json`; `.../big_food_for_spinosaurus.json` | Data-driven diet and prey size class |
| SM65 | Drinking is a head-down animation with splashes; water counts near the end | `Drink` 51; splash particles at frames 27-38, +900 water at frame 31; swim sound pitched 0.5 | F/basic/eat/spino/drink.mcfunction:5-6; AJ/spino_head/animations/drink/zzz/frames/zzz/; F/basic/eat/spino/swallow_water.mcfunction:1-2 | Reward on an animation frame, not on press |
| SM66 | Food and drink refuse to start mid-attack | Needs Attack, Skill, Attacking all 0 and no eat/drink running; hunting needs dry footing for big prey | F/basic/standing.mcfunction:43; F/basic/eat/spino/control.mcfunction:1-3 | Action gating |

## Calls

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM67 | Four calls with named social meanings, one at a time | 1 Broadcast/Roar, 2 Friendly/Affectionate, 3 Threat/Anger, 4 Scream/Retreat. Lock ticks Spino 145, 70, 120, 75; Anky 20, 25, 70, none | F/call/1.mcfunction:1-8; F/call/2.mcfunction; F/call/3.mcfunction; F/call/4.mcfunction; F/basic/setting.mcfunction:59-60 | A four-intent call set maps directly to AI reactions |
| SM68 | A call moves only the head when walking or sitting, the whole body when standing | Head always; body and tail only if not moving and not sitting; sitting call 2 has its own head clip | F/animation/spinosaurus/roar1.mcfunction; F/animation/spinosaurus/roar2.mcfunction | Layered calls: additive head while moving |
| SM69 | Call sound starts from the animated head on frame 0 and carries far | Volume 2-4 (32-64 blocks); all files mono; Spino roar 7.3 s, 3.4 s, 5.6 s, 3.8 s | AJ/spino_head/animations/call_1/zzz/frames/zzz/0.mcfunction; P/sauramax/sounds.json | Sound as a head-bone event, mono files for positioning |
| SM70 | A stunned or eating animal cannot call | Selector guard | F/call/1.mcfunction:1-3 | Guard list |

## Animation system (Animated Java export)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM71 | The model is item displays riding a root display, posed by functions | Three rigs per species (head, body, tail). Bones: spino 3/10/3, anky 8/10/5. Head and tail roots ride body locators, so they turn on their own | F/morph/spino.mcfunction:55-65; AJ/*/summon.mcfunction | Split rig for independent head and tail; GeckoLib does this with bones |
| SM72 | One mcfunction per clip per tick, each bone a matrix | `data merge entity <uuid> {transformation:[16 floats], start_interpolation:0, interpolation_duration:1}`; UUIDs are macro arguments read from a marker; frame 0 lists all bones, later frames only changed ones | AJ/spino_body/animations/idle/zzz/frames/0.mcfunction, 1.mcfunction | Poor fit for GeckoLib; shows delta frames and uuid addressing |
| SM73 | Cross-fade between clips | `tween {to_frame,duration}`: pause others, apply target pose with interpolation = duration, hold that many ticks, then play with interpolation 1. Durations: attack and run 1, hurt and slash 2, most 4, swim 5, crouch 10 | AJ/spino_body/animations/idle/tween.mcfunction; .../zzz/on_tick.mcfunction | Blend length per state pair |
| SM74 | Turn clips start mid-clip | `to_frame 5` of 21 | F/animation/spinosaurus/turn_l.mcfunction | Skip the wind-up when the body already turns |
| SM75 | Head and tail stay in step with the body clip | Frame counter copied from the body rig each tick (idle, run; walk and turn are broken, see faults) | F/animation/spinosaurus/idle.mcfunction:13-15; .../run.mcfunction | Phase sync between parts |
| SM76 | Attack and call layers are protected from locomotion clips | Tags `OnAttackMotion`, `OnRoarMotion` on rig roots block body/tail re-tween until movement starts or the action ends | F/animation/control.mcfunction:6-10; F/animation/spinosaurus/bite.mcfunction | Layer priority: action > idle, movement > action on body |
| SM77 | Biting while running animates only the head | Body and tail bite clips only if `Moving`=0 | F/animation/spinosaurus/bite.mcfunction | Upper-body mask while moving |
| SM78 | Footstep and splash sounds are keyed in walk and run clips and depend on the ground | Walk frames 8, 26; run 5, 16: heavy step sound unless air under foot; splash sound instead if water at +0.2; pitch 1.5, volume 2 | AJ/spino_body/animations/walk/zzz/frames/zzz/0.mcfunction | Footfall keyframes with surface check |
| SM79 | Bite splashes when the head dips into water | Frame 1 tags; frames 6 and 12 splash 100 particles if the head point is in water | AJ/spino_head/animations/bite/zzz/frames/zzz/ | Effect only if the bone is in water |
| SM80 | Hurt flinch and sound on being hit | `entity_hurt_player` sets `HurtSound`; 11-tick flinch, head only unless standing idle; `spino.hurt` volume 3 | D/advancement/hurt.json; F/animation/spinosaurus/control.mcfunction:11-13; .../hurt.mcfunction | Flinch as additive head clip |
| SM81 | Rigs carry a hash so old rigs in the world are flagged | `rigHash` on the data marker; mismatch makes parts glow red with a floating "outdated" text | AJ/spino_head/root/zzz/0.mcfunction | Save-version check for persistent render rigs |
| SM82 | Every item model is dye-tintable | 47 rig items use a `minecraft:dye` tint, default white; not set by the pack | P/animated_java/items/blueprint/ | One tint input for hurt flash or colour variants |
| SM83 | Smooth follow | Main display `teleport_duration` 2, moved to the player +0.2 every tick | F/morph/spino.mcfunction:58-60; F/basic/setting.mcfunction:65-67 | Client interpolation over server teleports |

### Clip list (frame files = ticks at 20 per second)

| Spinosaurus clip | head | body | tail |
|---|---|---|---|
| idle | 81 | 81 | 81 |
| idle_broken | 41 | 41 | 41 |
| idle_crouch | 81 | 81 | 81 |
| idle_water | 101 | 101 | 101 |
| walk | 41 | 41 | 41 |
| walk_broken | 41 | 41 | 41 |
| walk_crouch | 41 | 41 | 41 |
| walk_water | 51 | 51 | 51 |
| run | 24 | 24 | 24 |
| run_water | 31 | 31 | 31 |
| turn_l | 21 | 21 | 21 |
| turn_r | 21 | 21 | 21 |
| swim | 41 | 41 | 41 |
| swim_fast | 64 | 64 | 64 |
| swim_idle | 46 | 46 | 46 |
| bite | 13 | 13 | 121 |
| slash | 26 | 26 | 101 |
| swim_slash | - | 26 | - |
| call_1 | 161 | 161 | 161 |
| call_2 | 71 | 121 | 121 |
| call_2_sit | 71 | - | - |
| call_3 | 121 | 121 | 121 |
| call_4 | 76 | 76 | 76 |
| eat | 36 | 36 | 36 |
| eat2 | 93 | 93 | 93 |
| drink | 51 | 51 | 51 |
| sit | 26 | 26 | 26 |
| sitting | 81 | 81 | 81 |
| stand | 21 | 21 | 21 |
| sleep | 21 | 21 | 21 |
| sleeping | 61 | 61 | 61 |
| wake | 31 | 31 | 31 |
| hurt | 11 | 11 | 11 |
| broken | 26 | 26 | 26 |
| respect (never called) | 41 | 41 | - |

Ankylosaurus (same count on head, body, tail): idle 433, walk 31, run 21, call_1 20, call_2 26, call_3 71, tail_l 36, tail_r 36, tail_hit 36, dig_1 36 (never called). No swim, eat, drink, sit, sleep, hurt, broken or turn clips.

## HUD, feedback, resource pack

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM84 | The whole dinosaur HUD is one action-bar line of font pictures | `title actionbar` with scores printed in custom fonts: each digit maps to one picture of a fill level (health 10, food/water 9, blood 8, save 10) | F/ui/action_bar.mcfunction:31-39; P/sauramax/font/*.json | Server-only HUD trick; poor fit with a real HUD layer, but the "value as glyph index" idea suits tooltips and name tags |
| SM85 | A shader shrinks and anchors the HUD line by a magic text colour | Text colour R=42 G=69 (#2A4500), shadow (10,17): position x0.25, moved to the bottom (`123.5/ScreenSize.y` offset), drawn white. Children of the text array inherit the colour | P/minecraft/shaders/core/rendertype_text.vsh:5-7,39-58 | Poor fit (replaces a core shader); note for why not to |
| SM86 | Icons are placed by invisible spacer characters | `0` maps to a fully transparent glyph = 1 px advance: 487 before the icons, 16 between water and blood; 576 for the human version | F/ui/action_bar.mcfunction:31; P/sauramax/font/meat.json | Vanilla `space` provider does this now |
| SM87 | Icon art shows urgency twice | Each tile drains inside the food/water/blood shape and the frame turns from blue to red when low | P/sauramax/textures/icon/ | Fill level plus colour change for need icons |
| SM88 | Herbivores show a leaf, carnivores a meat icon | Font chosen by diet tag | F/ui/action_bar.mcfunction:31,37 | Diet-specific need icon |
| SM89 | Blood icon appears only when blood is not full | Index 0 (blank) unless bleeding or refilling | F/ui/action_bar.mcfunction:18-24 | Hide status icons when nominal |
| SM90 | Health bar colour and steps | 78x5 bar, step = floor(10 x health / max), clamped 0..9 | F/player/hp_bar.mcfunction:1-9 | Coarse bar is enough |
| SM91 | Saving shows a progress bar in the action bar, then "Saved Done" | `SaveTick*9/#saveTick` picks one of 10 bar pictures; replaces the HUD while saving | F/basic/save/duration.mcfunction:1-10 | Progress for long machine or care actions |
| SM92 | Vanilla HUD art is re-skinned to match | Food icons are claws, hotbar slots colour-coded by function, custom air, XP, jump, crosshair and mob-effect icons | P/minecraft/textures/gui/sprites/hud/; P/minecraft/textures/mob_effect/ | Slot colour coding by action |
| SM93 | Effect and death names are rewritten as dinosaur terms; text keys are the English sentences | Wither=Shock, Slowness=Fracture, Nausea=Infection, Hunger=Exerting, Darkness=Confusion; "Extinct" death screen; disconnect button warns "save or your dinosaur is at risk" | P/minecraft/lang/ko_kr.json | Put the risk warning on the quit button |
| SM94 | 35+ creature sounds registered, many for species not yet in the game | spino, anky, trex, stego, carchar; 2 random variants for bite and footstep | P/sauramax/sounds.json | Sound event naming `species.action_part` |
| SM95 | Join message asks the player to turn FOV effects to 0 | Speed changes would zoom the camera | F/morph/spino.mcfunction:11 | A mod can cancel FOV change itself instead |
| SM96 | Old entity textures with blood stages and paint variants ship unused | 256x256 spino, spino_blood1-4, spino_paint1-4; anky parts have a separate dirt layer as extra bone items (`mud*`) | P/minecraft/textures/entity/spinosaurus/; P/animated_java/textures/blueprint/anky_body/anky_dirt.png | Idea: injury stages and dirt overlay bones |

## Saving, logout, corpse (body)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM97 | Each player gets a number that ties all their entities together | Global counter into `DinoID`; copied to every rig part, box and marker | F/tick.mcfunction:2; F/morph/spino.mcfunction:67 | Use UUIDs in a mod; poor fit |
| SM98 | Save: sit, press save, stay seated; the animal curls up and sleeps | Takes `#saveTick` ticks; standing up or pressing again cancels and plays the wake clip; chat states the time | F/basic/save/start.mcfunction:1-16; F/basic/save/cancel.mcfunction:1-12; F/basic/save/cant.mcfunction:1-7; F/basic/save/done.mcfunction:1-6 | A deliberate safe-logout rite |
| SM99 | Logging out unsaved leaves a real, attackable sleeping body behind | Rig root not claimed by any online player this tick: an invisible persistent pillager (speed 0, no loot, same scale, health copied from the player) takes the rig | F/logged/check.mcfunction:1-11; F/logged/spawn_body/spinosaurus.mcfunction:3-27; F/basic/setting.mcfunction:1-6; F/tick.mcfunction:8-13 | Logout body; for a park: a sedated or sleeping animal stays in the world |
| SM100 | The body finishes "saving" on its own after the save time | Then it vanishes, leaving a save marker and a health marker holding damage taken | F/logged/body_tick.mcfunction:1-7; F/logged/saved.mcfunction:1-15 | Combat-log protection with a timeout |
| SM101 | Damage done to the body is applied to you when you return, after a short grace | Damage = start health - body health, kept on a marker; 80 ticks invulnerable, then applied and a chat message explains why | F/logged/back_health.mcfunction:1-6; F/basic/setting.mcfunction:104-110; F/logged/back_damage.mcfunction:1-10 | Apply offline damage with grace and explanation |
| SM102 | If the body was killed, you die on return | A dead marker stays at the spot; on rejoin with no body or save marker the player is killed | F/logged/dead.mcfunction:1-5; F/back.mcfunction:4 | Permadeath for offline loss |
| SM103 | Returning saved re-morphs you at the stored spot | Log marker within 1 block: teleport to it, run the morph again (fresh needs, not restored) | F/back.mcfunction:1-13; F/basic/setting.mcfunction:106 | Restore state from saved data, not by re-creating |
| SM104 | A clicked box follows the player or body by copying position | `data modify Pos[0..2]` for interaction entities | F/basic/tp_clicker.mcfunction:1-3; F/logged/tp_clicker.mcfunction:1-3 | Poor fit; teleport or riding is cheaper |
| SM105 | State lives in scoreboards, tags, entity data | 85 objectives in load plus about 60 entity tags; no per-player records | F/load.mcfunction:2-123 | Poor fit; use attachments/NBT records |
| SM106 | World rules changed on load for everyone | keepInventory true, naturalRegeneration false, team `Lobby` (no friendly fire, no collision; never joined) | F/load.mcfunction:125-134 | Never change world rules from a mod without config |

## Performance, structure, compatibility, achievements

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| SM107 | Entity cost per player dinosaur | Spino: 3 roots, 16 bone displays, 3 markers, 17 locators, 5 turn entities, up to 4 click boxes = 44-48 entities; all bones rewritten each tick | AJ/*/summon.mcfunction; F/morph/spino.mcfunction:46-53 | Budget reference: why a real entity renderer is far cheaper |
| SM108 | Frames are chosen by macro, one function per frame | about 9500 files, 44 MB, so no math at run time | AJ/ | Poor fit; baked animation trades size for tick cost (Nublar jar limit) |
| SM109 | Locators are teleported every tick by macro even when no attack is active | One `execute as <uuid> positioned ^x ^y ^z` per locator per tick | AJ/spino_head/root/zzz/1.mcfunction | Compute hit points only during the damage window |
| SM110 | Heavy work is gated by tags and states | Turning only when not sitting or shifting; animation tween only when the clip is not already playing; bones re-posed only for playing clips | F/basic/setting.mcfunction:73; F/animation/spinosaurus/idle.mcfunction:6-11; AJ/spino_body/root/on_tick.mcfunction | Change-detection before restarting a clip |
| SM111 | Version overlay for data packs | `pack_format` 61, supported 15-57, overlay `animated_java` for format 61 only; resource pack format 10, supported 10-55 | `saura_data/pack.mcmeta`; `saura_pack/pack.mcmeta` | Data pack overlays; keep the ranges consistent |
| SM112 | Animation and game logic are separate namespaces | `animated_java` generated, `sauramax` hand-written; the link is rig tags and clip-event functions calling back into the game | AJ/spino_head/animations/eat/zzz/frames/zzz/0.mcfunction | Clip events call gameplay: keep the generator output untouched |
| SM113 | Hooks on the generated rig are left empty | `as_root/pre_tick`, `post_tick`, `on_summon`, `on_remove` tags per rig | `saura_data/animated_java/data/animated_java/tags/function/` | Extension points in generated code |
| SM114 | Achievements: none for the player | One hidden root with an `impossible` trigger and one `test` advancement with no criteria; the other seven are used as event listeners, each revoked after firing | D/advancement/sauramax.json; D/advancement/test.json; F/hurt.mcfunction:2 | Advancements as cheap event hooks; add real goals |
| SM115 | Genetics, breeding, growth, AI, pathfinding: none | No mob AI for dinosaurs; the only mob is the logout body with speed 0; no variants or inheritance | whole pack | Poor fit for those topics |

## How it works

**A. Heading follower (rows SM24, SM25, SM26).**
State: model yaw; points A (wanted), B (follower), C (aim). Every tick while standing:
1. A = player position + 3 blocks along camera yaw + key offset (W 0, A -90, D +90, diagonals ±45/±135, S 178, so a reversal always turns the same way).
2. B is placed 2.8 blocks ahead of the model (current yaw), looking at A. If B is within 1 block of A it is snapped to A, else it moves 1 block toward A. B is therefore the wanted direction slid by about 1 block of arc.
3. C is placed 1.8 blocks ahead of the model, looking at B, then pushed k blocks along that look (k = state turn rate, 0.15-0.35; not pushed if no locomotion state).
4. The model looks at C (only if not idle, sitting or stunned). So the yaw step per tick is about atan(k sin e / (1.8 + k cos e)), e = angle to B; at k = 0.3 and e = 90 degrees about 9.5 degrees [inf].
5. distance(A,B) is the heading error: >= 2 zeroes speed, >= 1.5 marks turn-in-place.
In a mod: clamp(targetYaw - yaw, -maxStep(state), maxStep(state)) plus an error threshold for pivot does the same without entities.

**B. Bone hit points (rows SM52, SM53, SM54).** The rig stores per frame the local offset and rotation of each locator. Each tick an entity is moved to that offset from the root. Attack: a countdown starts at clip length; while it is inside the window, for each selected point, any living target whose box overlaps the unit cube around the point is tagged; then body-volume candidates are added; damage, bleed, shock are applied; targets get an "already hit by N" mark removed when the countdown reaches 1.

**C. Tween (row SM73).** Inputs: clip, to_frame, duration d. Stop other clips; write frame 0 then to_frame transforms; set every bone's interpolation_duration = d (the client blends over d ticks); a countdown d holds the clip; at 0 set interpolation_duration = 1 and advance one frame per tick. Loops jump from the last frame back through a -1 counter; one-shots pause on the last frame.

**D. Needs and injuries (rows SM35, SM40, SM44).** Per tick: food--, water-- (+2 in water). Bleed: timer -= 3 (+10 more if sitting), capped 36000; while timer > 0 blood -= 2/3/4 by movement; at timer 0 and blood < max, blood += 5; blood <= 0 is lethal. Bone: +1 per tick to max; heavy hits subtract; <= 0 applies fracture once (guarded by the Broken tag).

**E. Logout body (rows SM99, SM100, SM101).** Each tick remove "claimed" from all rig roots; every online dinosaur claims its root again; an unclaimed root means its owner is gone. If a save marker with the same number exists: delete the rig. Else spawn a stand-in mob with the stored health, mount the rig logic to it, count to the save time. Outcomes: timeout (keep damage amount, delete stand-in), killed (leave death marker), owner back early (move the player to the log marker). On return: death marker kills; damage amount is applied after 80 ticks of grace.

**F. HUD shader (rows SM84, SM85).** The vertex shader reads the vertex colour as 8-bit integers. For (42,69,*) it multiplies clip-space x,y by 0.25 and adds y = -1 + 123.5 / ScreenSize.y x round(ScreenSize.x x ProjMat[0][0] / 3), and outputs white; shadow colour (10,17,*) gives the same place in 25 percent grey. Pictures are authored at 130 px font height so that a quarter is about their native 32 px.

## Faults not to copy

- `F/basic/save/duration.mcfunction:1` with `F/load.mcfunction:17`: `#saveTick` has no default, so on a new world saving never progresses until an admin sets it. Same for `#useInteraction`.
- `F/basic/move_speed.mcfunction:17`: the Anky stamina speed line selects the Spino tag. An Anky sprinting forward gets 0.08 plus the sprint bonus, faster than meant.
- `F/basic/bleed.mcfunction:18`: blood refills only for Spino. An Anky never gets blood back, so wounds add up until death.
- `F/basic/heal.mcfunction:2-4`: regeneration is Spino only; with natural regeneration off an Anky never heals.
- `F/basic/heal.mcfunction:6`: the `unless` form drains 1 extra food per tick from every Anky, bleeding animal or low-health animal, even at full health for Anky.
- `F/ui/action_bar.mcfunction:26`: bleeding is simulated inside the HUD function. It pauses while saving, in creative or spectator: sit and save to stop a bleed.
- `F/basic/bleed_speed.mcfunction:2-3`: sitting matches both lines and loses 3 blood per tick, standing still loses 2.
- `F/basic/setting.mcfunction:48-50`: the swing id lives in one shared storage and is set only during the window. With two players the wrong "already hit" tag is removed, so some targets stay immune to one attacker.
- `F/attack/spino/slash.mcfunction:16`: the slash tests dinosaur hit boxes with the bite point (AttackPoint1), so claw hits on players use the jaw position.
- `F/animation/control.mcfunction:36`: a leftover gives the player a diamond every tick when in the Nether with a rig at the same Overworld coordinates.
- `F/animation/spinosaurus/walk.mcfunction`, `turn_l.mcfunction`, `turn_r.mcfunction`: frame sync writes `aj.run.frame` instead of the walk or turn objective, so head and tail drift out of step with the legs.
- `F/animation/ankylosaurus/control.mcfunction`: most states are commented out. A sitting, swimming, crouching or limping Anky keeps the previous pose; 20+ unused Anky state files still drive Spino rigs.
- `F/call/4.mcfunction:1`: no Anky branch, so Anky call 4 (and its trigger at control line 63) never fires.
- `F/call/set.mcfunction:4`: checks slot 2 for the heart sherd but places the blade sherd, so the slot is rewritten on every call.
- `F/morph/basic.mcfunction:28`: a developer name (`raxiore`) is hard-coded in an attribute command.
- `F/give_sauro_dna.mcfunction:1`: gives a diamond while recipe and advancement use a gold ingot; the advancement predicate writes `item` instead of `items`, so it likely accepts any item with the data [inf].
- `F/player/hp_bar.mcfunction:9` and `F/tick.mcfunction:15`: every non-creative human gets this action bar every tick, overwriting other action-bar messages.
- `F/load.mcfunction:127-134`: forces keepInventory and turns natural regeneration off for the whole world.
- `F/logged/back_damage_work.mcfunction`: 124 copied blocks, run 3 times, deal stored damage in 1-point hits (cap 372 per tick) instead of one macro damage command.
- `F/back.mcfunction:7`: rejoin needs the player within 1 block of the log marker; a pushed body can leave the player unmatched [inf]. Needs and injuries are reset by re-morphing.
- `F/tick.mcfunction` and most functions: unbounded `@e[tag=...]` scans with `sort=nearest` pairing by proximity; cost grows with every entity and two dinosaurs on one spot can cross.
- `F/attack/spino/bite.mcfunction:6` uses an inline type list while the Anky uses the `save_from_dino` tag; lists disagree.
- `AJ/spino_tail/animations/bite` is 121 frames and `slash` 101 against 13 and 26 on the other rigs, so the tail keeps animating long after the attack.
- `P/minecraft/shaders/core/rendertype_text.vsh`: replaces a vanilla core shader for a HUD; breaks with other text shader packs and on newer versions, while the pack claims formats 10-55.
- `P/minecraft/lang`: only Korean is shipped (English players see "Wither", "Slowness"), plus a 426 KB junk copy with a non-ASCII file name; `models/item/*` still point to missing `modelengine:` models.
- No cooldown or bone gauge is shown to the player (a bone font exists, `P/sauramax/font/bone.json`, and is never used); `raycast/`, `test/`, `function.mcfunction`, `DemoCount` and many objectives are dead code.

## Ten strongest ideas

- SM99: Logging out unsaved leaves a sleeping, attackable body; damage is applied on return with grace and a reason.
- SM40: Bleeding costs more blood when you move and clots faster when you lie down.
- SM52: Hit points ride the animated jaw, claw and club and are active only in a clip window.
- SM59: One button reads Eat, Drink or Hunt from what is at the mouth, with its own icon.
- SM25: Heading-error threshold stops the animal and plays turn-in-place; turn rate differs by state.
- SM77: Attacks and calls animate only the head while moving, the whole body when still.
- SM44: Separate bone gauge: heavy hits break it, the animal limps and loses sprint and heavy attack.
- SM67: Four calls with fixed meanings (broadcast, friendly, threat, retreat) that AI can answer.
- SM60: Grab and swallow are clip events: prey rides the mouth, a missed grab cancels.
- SM43: Wounded animals drop a particle trail that predators and players can follow.
