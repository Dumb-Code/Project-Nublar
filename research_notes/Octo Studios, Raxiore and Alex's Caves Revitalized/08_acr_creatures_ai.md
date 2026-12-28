# Alex's Caves Revitalized 0.5.0: creatures and creature AI

## Scope, files, conventions

- Scope: `server/entity` (80 files: registry, ai, living, projectile, util) and all of `mixin` (64 files).
- Files read: 144 of 144. Files not read: none. Reading was on a copy with imports, blank lines, lone braces and `@Override` removed; line numbers are the original ones.
- Root: `acr_src/com/alexscavesrevitalized/`. In "Where": `L/` = `server/entity/living/`, `A/` = `server/entity/ai/`, `U/` = `server/entity/util/`, `P/` = `server/entity/projectile/`, `M/` = `mixin/`. `.java` omitted.
- Method names re-checked: the decompile first had wrong method names (overloads mixed up); after the source files were fixed, the Mth, entity, level and pose calls behind formulas, conditions and numbers were checked again and the rows corrected.
- Alex's Caves base classes (DinosaurEntity, SubterranodonEntity, LegSolver and others) are outside this source. Where behaviour comes from them, the row says what this mod calls or overrides.
- Units: t = ticks, speeds = movement attribute unless "b/t" (blocks per tick). [inf] = inference.

## Species stats

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA1 | Quakeosaurus, huge tameable theropod | HP 175, armour 16, attack 15, speed .264 (run .3369), follow 32, knockback resist .9, step 1.1; hitbox 2.8x3.05; tracking 10 | L/QuakeosaurusEntity:107-193; RevitalizedEntityRegistry:67-73 | Boss-size carnivore baseline |
| CA2 | Caveotaurus, charging theropod | HP 80, armour 8, kb resist .9, attack 10, speed .2382 (nav x1.98), follow 32, step 1.0; 1.7x2.55 | L/CaveotaurusEntity:89-154 | Mid carnivore baseline |
| CA3 | Trekjara, rideable pterosaur | HP 30, attack 4, rest inherited from Subterranodon; flight 600 t at 0.4 b/t; 1.75x1.2; tracking 12, update interval 1 | L/TrekjaraEntity:48-90; RevitalizedEntityRegistry:118-120 | Flying mount baseline |
| CA4 | Grottomimus, small egg thief | HP 15, speed .2382, follow 32, step 1.1; 0.9x1.5 | L/GrottomimusEntity:104,129-131 | Small ornithomimid baseline |
| CA5 | Pitolophus, crested hadrosaur mount | HP 40, armour 0, attack 6, speed .2382 (run .3369, nav x1.4144), follow 32; 1.4x2.7 | L/PitolophusEntity:75-98 | Herd herbivore baseline |
| CA6 | Shaftosaurus, heavy sauropod-like herbivore | HP 70, armour 8, attack 10, speed .215 (run .264), follow 32, kb resist .9; 3.0x3.0 | L/ShaftosaurusEntity:81-93 | Tank herbivore baseline |
| CA7 | Sundile, sail-backed basker (extends Monster) | HP 30, attack 5, speed .215 (run .282), follow 40; 1.7x1.4 | L/SundileEntity:64-89 | Ambush reptile baseline |
| CA8 | Sunkocanthus, schooling fish | HP 10, attack 3, speed .15, follow 16; 0.65x0.55; spawn cluster 4 | L/SunkocanthusEntity:52-88,350 | Aquatic prey baseline |
| CA9 | Whirlterror, saw-crested swimmer | HP 18, attack 5, speed .18, follow 32, xp 5; 1.65x1.1 | L/WhirlterrorEntity:58-90 | Aquatic hunter baseline |
| CA10 | Chimaerad, stinging insect | HP 15, attack 2, speed .2406 (+.0997 flee modifier), follow 24; 0.85x1.125 | L/ChimaeradEntity:68-94 | Compy-like pest baseline |
| CA11 | Creenetic, magnetic exploder | HP 15, speed .186, follow 24, xp 5; 1.05x2.45 | L/CreeneticEntity:75-84 | Poor fit: fantasy exploder |
| CA12 | Gummy Shark | HP 20, attack 5, speed .143, follow 30; 1.65x0.9; max cluster 2 | L/GummySharkEntity:94-111,173 | Leaping water predator baseline |
| CA13 | Barreleye, deep fish | HP 4, speed .18 (.125 b/t); 0.55x0.4; max cluster 2 | L/BarreleyeEntity:48-67,115 | Small fish baseline |
| CA14 | Pelican Eel | HP 6, speed .18 (walk .125, run .225 b/t), follow 16; 1.1x0.75 | L/PelicanEelEntity:45-64 | Poor fit: fantasy, but its pouch storage is reusable |
| CA15 | Prickler, plant-mimic ambusher | HP 20, attack 5, speed .2382 (+.0987 run modifier), follow 24, xp 5; 0.95x0.95 | L/PricklerEntity:64-100 | Ambush predator baseline |
| CA16 | Hideophis, flying serpent | HP 25, speed .15 cruise, .35 panic, follow 32; 1.0x0.8 head, 5 tail parts | L/HideophisEntity:76-120 | Long-neck or serpent multipart baseline |
| CA17 | Incendinsect, boss swarm insect | HP 10, move .25 flying .35; 0.65x0.45; fire immune; update interval 2 | L/IncendinsectEntity:80-82; RevitalizedEntityRegistry:37-44 | Parasite or symbiont baseline |
| CA18 | Raydiate, rideable acid ray | HP 30, armour 10, speed .25, follow 24; swim .2 wild, .3 ridden, .4 boosted; 1.5x0.65 | L/RaydiateEntity:74-108 | Aquatic mount baseline |
| CA19 | Network settings per species | client tracking range 4-12 chunks; update interval 1-3 for mobs and chakram, 20 for the arrow | RevitalizedEntityRegistry:33-120 | Lower update rate for slow large animals |

## Shared dinosaur base and group behaviour

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA20 | Packs are a chain: each follower knows the one before and after it | PackAnimal prior/after links; no central group object | L/RevitalizedDinosaurEntity:23-61 | Cheap follow-the-leader herd |
| CA21 | Who may lead | same class, same level, alive, not tame, not already a follower | L/RevitalizedDinosaurEntity:54-60 | Tamed animals never pull a wild herd |
| CA22 | Hurt dinosaurs heal slowly | 2 HP every 100 t; off while "Scorned" | L/RevitalizedDinosaurEntity:31-35 | Passive care-free healing |
| CA23 | Large dinosaurs path without teleport | Citadel AdvancedPathNavigateNoTeleport | L/RevitalizedDinosaurEntity:63-65 | Pathing that accounts for big width |
| CA24 | Breed and egg-lay goals take a "may I now" test from each species | lay goal interval 100 | L/RevitalizedDinosaurEntity:67-86 | One factory, per-species gate |
| CA25 | Laying an egg sends a client event | entity event 78 | L/RevitalizedDinosaurEntity:89-93 | Lay feedback without a packet type |
| CA26 | Join-pack goal factory | interval 60, default max 3, not tame | L/RevitalizedDinosaurEntity:123-137 | Species set herd size with one number |
| CA27 | Followers wander toward the leader | random point within 10 wide, 7 high, 90 degree cone toward leader; else 16/7 | L/RevitalizedDinosaurEntity:139-161 | Loose herd movement without flocking maths |
| CA28 | Dinosaurs dance to a jukebox | synced Optional<BlockPos>; server update; stops navigation | L/RevitalizedDinosaurEntity:98-118 | Cheap park "enrichment" reaction |
| CA29 | Jukebox search reads loaded chunks' block entity maps, not blocks | range 15 (sq 225), only every 20 t, offset by entity id; kept while still playing | U/DinosaurDance:29-72 | Best way to find feeders, toys, lamps |
| CA30 | Same dance added to Alex's Caves Grottoceratops by a tick event | WeakHashMap entity to record; packet on change and every 20 t | U/DinosaurDance:75-97 | Poor fit: external species patch |
| CA31 | Pterosaurs only flock with their own exact type | redirects the pack leader check in canUse and canContinue | M/PterosaurFlockingMixin:22-36 | Stop mixed-species trains |
| CA32 | Roar makes nearby mobs forget targets and flee | box grown 30/10/30; skips immune tag and allies; clears target and last attacker; on ground: horizontal speed x0.7 plus 0.1 jitter; flee point 15/7 at speed 2.0; sitting pets exempt | U/DinosaurRoar:17-43 | Intimidation call for large carnivores |
| CA33 | A tamed animal's roar also weakens everything in range | Weakness I, 200 t | U/DinosaurRoar:45-46 | Tamed payoff |
| CA34 | Mounted Pitolophus and its rider are not scared by a Tremorsaurus roar | alliance answered "true" only if the call stack (6 frames) holds `scareMobs` | M/DinosaurRoarAllianceMixin:23-39 | Want the effect, not the stack walk |
| CA35 | Pitolophus bellow weakens others | radius 15 (sq 225), Weakness 200 t; Pitolophus and riders immune | U/PitolophusBellow:27-43 | Defensive herd call |
| CA36 | A rider's bellow buffs allies | Strength 200 t to rider, pets and allies within 15; not Scorned | U/PitolophusBellow:46-64 | Mount support ability |
| CA37 | Immunity is enforced twice | denies the effect event and strips it every living tick | U/PitolophusBellow:67-78 | The tick strip costs every entity; do only the deny |
| CA38 | Eating throws food crumbs from the mouth | 12 item particles; mouth = (forward, height) x scale rotated by head pitch and yaw; spread .18/.14/.18 | U/DinosaurFeeding:14-30 | Cheap, readable feeding feedback for any species |
| CA39 | Animation time comes from a synced start game-tick | (gameTime - start + partial)/20, floored at 0 | U/ActionClock:7-8 | Server and client share one clip clock |
| CA40 | Natural spawns of dinosaurs are filtered by biome | per-type allow table; volcanic fields carnivores only; dinosaurs may spawn on dry cave ground that vanilla rejects | M/DinosaurHabitatSpawnMixin:20-39; U/PrimordialSpawnRules:54-77 | Biome-faction spawn table |
| CA41 | Dry ground test | block below in spawnable tag, no fluid at or below | U/PrimordialSpawnRules:26-29 | Simple land spawn predicate |
| CA42 | Frogs in these biomes spawn on dry ground as the Alex's Caves "primordial" variant | overrides spawn rule and sets variant after finalizeSpawn | M/GoldenFrogSubBiomeMixin:33-56; U/PrimordialSpawnRules:47-51 | Variant by habitat |
| CA43 | (World, affects creatures) boss magma melts to lava only while the boss is active | 3 phases: solid, molten, permanent source | M/PrimalMagmaActivationMixin:31-68 | Encounter-bound arena hazard |
| CA44 | Luxtructosaurus slam no longer cuts ravines | cancels placeFissureRing | M/LuxtructosaurusSlamMixin:14-20 | Lesson: big-animal attacks should not wreck builds |
| CA45 | Boss tephra keeps the ground and leaves short-lived lava | only boss or ownerless tephra; up to 3 blocks, 1/3 each, temporary lava | M/TephraLavaMixin:23-58 | Non-destructive explosive effect |
| CA46 | Pterosaur cliff nests use the local stone | swaps limestone for siltstone beside siltstone or in scrublands | M/SubterranodonRoostMixin:27-34 | Match nest material to biome |
| CA47 | Ocean worldgen blocks pterosaurs, swaps them in scrublands for Trekjara, and egg blocks likewise | keeps position, rotation, home point; egg count kept | M/RearOceanWorldGenMixin:36-72 | Species replacement by region at worldgen |

## Quakeosaurus

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA48 | One synced action state drives all clips | 0 none, 1 bite, 2 claw, 3 roar, 4 speak, 5 fish, 6 catch; ACTION plus ACTION_START | L/QuakeosaurusEntity:93-119 | Clean action model for GeckoLib triggers |
| CA49 | Bite: damage lands on tick 5, action ends tick 10 | TREMORSAURUS_BITE sound | L/QuakeosaurusEntity:963-1020 | Hit frame table |
| CA50 | Claw: impact tick 12, ends tick 25 | RELICHEIRUS_SCRATCH sound | L/QuakeosaurusEntity:963-1020 | Second, slower attack |
| CA51 | Reach grows with both bodies | own width + target width + 3 x scale; hit allows +1 and needs line of sight | L/QuakeosaurusEntity:488-501 | Reach that works for any target size |
| CA52 | Damage | 15; x1.5 against water creatures; knockback 0.5 | L/QuakeosaurusEntity:492-509 | Fisher bonus |
| CA53 | Roar cooldown and idle roar | cooldown 600 t; idle and still: 1/600 per tick | L/QuakeosaurusEntity:397-404,952-958 | Ambient threat calls |
| CA54 | Roar clip and scare window | sound tick 5 at volume 4; scare tick 5-40, scatter flag 30; ends tick 40; melee goal tries a roar first | L/QuakeosaurusEntity:963-1020; A/QuakeosaurusMeleeGoal:36-50 | Roar opens a fight |
| CA55 | Speak | sound tick 5, ends tick 10 | L/QuakeosaurusEntity:963-1020 | Idle call as an action |
| CA56 | Footstep screen shake by distance walked, not by animation | shake and stomp sound (vol 2) each 2 x scale blocks; shake decays .34/t; only on ground, not sitting/dancing/roaring/submerged; per-tick move in (0.005, 2] | U/QuakeosaurusStomp:17-49 | Footfalls that match any gait with no keyframes |
| CA57 | Roar holds the shake | shake = 1 from 0.25 s to 2.0 s | U/QuakeosaurusStomp:41-45 | Roar camera feedback |
| CA58 | Riders feel the shake | ShakesScreen interface on the entity | L/QuakeosaurusEntity:1022-1032 | Mounted weight |
| CA59 | Two-leg terrain solver | LegSolver offsets (0.4757, +/-0.7778 or -1.0903, 1.0) | L/QuakeosaurusEntity:120 | Foot placement on slopes |
| CA60 | Head turn limit and look goals | 105 degrees; look goals priority 8/9 | L/QuakeosaurusEntity:207-253,727-742 | Stops neck snapping |
| CA61 | Goal order | sit 0, melee 1, follow 2, breed 3, lay 4, fish 5, shore wander 6, swim wander 7 (stroll interval 30), look 8-9 | L/QuakeosaurusEntity:207-253 | Priority template |
| CA62 | Hunting targets come from an entity tag | owner hurt/hurt-by (alerts species), then tag quakeo_prey every ~80 t, not fishing prey, not tamed | L/QuakeosaurusEntity:207-253 | Data-pack diet list |
| CA63 | Melee chase | repath every 10 t; stop while roaring | A/QuakeosaurusMeleeGoal:36-50 | Cheap chase throttle |
| CA64 | Taming shows as a red boss bar | keys gui.acr.quakeosaurus.challenge / submitted | L/QuakeosaurusEntity:121-125,356-381 | Visible taming progress |
| CA65 | Taming start: feed Seething Stew to a full-health adult | stage 0 to 1; stores challenger UUID; it attacks that player | L/QuakeosaurusEntity:512-593 | Taming as a duel |
| CA66 | Only the challenger's bare-handed direct hits count | main hand empty; health actually lost is summed; 100 gives stage 2 (submitted) | L/QuakeosaurusEntity:511-534 | Anti-cheese: no help, no weapons |
| CA67 | Then it asks for foods, one at a time | random from trilocaris tail, tea, dinosaur chop, crest tag; 6 correct feeds tames; bowls returned | L/QuakeosaurusEntity:556-609; U/QuakeosaurusFood:21-30 | Request-based taming mini-game |
| CA68 | Taming survives reload | TamingStage, TamingDamage, FoodsFed, RequestedFood, Challenger | L/QuakeosaurusEntity:1060-1098 | Save every step of long taming |
| CA69 | Mounting | owner, tamed, adult only | L/QuakeosaurusEntity:623-633 | Standard |
| CA70 | Ridden input | forward x0.8 (back 0.4), strafe .35; rider turns body only while giving input; pitch x0.25 | L/QuakeosaurusEntity:646-681 | Heavy-mount feel |
| CA71 | Ridden land speed clamp and forced run | horizontal cap .25; rider forces running | L/QuakeosaurusEntity:687-702,934-937 | Stops modifier stacking |
| CA72 | Held ascend key keeps swimming up without packet spam | key refreshes a 6 t window; ascent at least .8 input; pitch steers vertical | L/QuakeosaurusEntity:635-664 | Held-input pattern |
| CA73 | Mounted attack aim | action 0 or 4; view raytrace 8 within reach, else nearest within a box grown 5 with forward dot > 0.35; random bite or claw | L/QuakeosaurusEntity:407-467 | Forgiving rider targeting |
| CA74 | Mounted roar | separate key, same cooldown | L/QuakeosaurusEntity:407-467 | Rider ability |
| CA75 | Seat follows scale, legs and water | back 0.75 x scale, up 2.85 x scale minus higher leg offset x scale x 0.8 x (1 - swim weight) | L/QuakeosaurusEntity:705-725 | Seat that stays on the back on slopes |
| CA76 | Commands | shift = command; 1 sit, 2 follow | L/QuakeosaurusEntity:727-742 | Standard |
| CA77 | Switches to semi-aquatic navigation only when wet or heading to shore | SemiAquaticPathNavigatorNoSpin; vertical swim control (0.8, 10) in water only | L/QuakeosaurusEntity:748-763 | One big animal, two navigators |
| CA78 | Server pushes it out of water over ledges | direct target up to 14 blocks; lift .12-.25; box clearance test; step up to .25; yaw 12/t | L/QuakeosaurusEntity:769-832 | Fix for big animals stuck at banks |
| CA79 | Water motion | speed cap .25; ridden lerp .45, wander .25; drag .8; x0.6 per tick while an action locks movement | L/QuakeosaurusEntity:839-882 | Tuning values |
| CA80 | Swim pose blend by depth | probe 3 blocks up; weight = depth/2, clamped 0..1 | L/QuakeosaurusEntity:267-297 | Wade-to-swim blend with one number |
| CA81 | Run speed set by rewriting the base value | only if base is one of .264 / .3369 / .215 | L/QuakeosaurusEntity:942-949 | Do not copy; use a modifier |
| CA82 | Old saves upgraded on load | health 170/200 to 175, armour 5/15 to 16, speed .215 to .264 | L/QuakeosaurusEntity:1060-1098 | Use a saved data version instead |
| CA83 | Cooldowns saved | RoarCooldown, FishingCooldown | L/QuakeosaurusEntity:1060-1098 | Reload cannot reset cooldowns |
| CA84 | Name-tag easter egg swaps every sound | name "Jp3" or "Asset 87" | L/QuakeosaurusEntity:1040-1057 | Cheap secret |
| CA85 | Follow owner without teleport | command 2; start over 5 blocks, stop at 2; fights continue until owner is over 30; repath 20 t only if owner moved over 2 | A/QuakeosaurusFollowOwnerGoal:23-72 | Follow goal for huge animals |
| CA86 | Wander across the shoreline on purpose | retry 100-200 t; 24 samples r 3-12; y scan up 6 or down 12; water needs depth; fallback surface raise 4..1; deadline 240; give up if under 0.4 blocks in 40 t | A/QuakeosaurusShoreWanderGoal:31-110 | Makes semi-aquatic animals use both |
| CA87 | Swim wander checks the whole body path | retry 12-30; 12 samples r 3-10, y +/-3, plus 6 short; box swept in 1-block steps all water and clear; deadline 120; progress each 20 | A/QuakeosaurusSwimWanderGoal:27-110 | No wall-nosing for big swimmers |
| CA88 | When it fishes | adult, idle, out of water, cooldown 0, no target, wild or command 0 | U/QuakeosaurusFishing:13-21 | Ambient behaviour gate |
| CA89 | Finds a bank to fish from | retry 40-80; water check in rings 1-4, y +1..-4, needs open water with a water neighbour; candidates r 12 (all within 5, every 2nd farther), y +/-5, nearest first; per-position cache; at most 8 paths; deadline 240; start within 3 | A/QuakeosaurusFishingGoal:42-153 | Model for drinking and fishing spots |
| CA90 | Fish drift toward the fisher | every 10 t up to 8 fish within 12: velocity x0.65 + dir x0.07, cap .15, collision probe | A/QuakeosaurusFishingGoal:180-268 | Prey cooperates so the show happens |
| CA91 | Catch and reward | after 30 t, check each 10 t; prey within 4.5; action 6 resolves tick 10, ends 20; damage max(20, prey HP); heals 30, cooldown 2400 | A/QuakeosaurusFishingGoal:180-268; U/QuakeosaurusFishing:28-57 | Visible feeding with a cooldown |

## Caveotaurus

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA92 | Turns in place before walking when the path is far off its nose | heading error over 38 degrees on ground: stop, rotate 16/t, velocity x.25 | L/CaveotaurusEntity:112-128 | Removes crab-sliding on large bipeds |
| CA93 | Turn rate by gait | walk 16, sprint 5, charge 2.5 degrees per tick | L/CaveotaurusEntity:86-88,140 | Momentum feel |
| CA94 | Two-leg solver | LegSolver (-0.5, +/-0.58) | L/CaveotaurusEntity:98 | Slope feet |
| CA95 | Attack choice | charge if cooldown 0, 4-16 blocks, line of sight, 1/35 per tick (instant if soup-primed); else bite if within width x0.5 + 2; else chase, repath 10 | L/CaveotaurusEntity:207-305 | Random delay makes charges unpredictable |
| CA96 | Bite | hit tick 8, ends tick 20, needs reach and sight | L/CaveotaurusEntity:488-499 | Hit frame |
| CA97 | Idle call is an action | ends tick 10 | L/CaveotaurusEntity:500,715-717 | Clip-bound sounds |
| CA98 | Charge windup tracks the target, then locks the heading | 15 t; turn 16 (5 running); CAVEOTAURUS_CHARGE sound | L/CaveotaurusEntity:315-409 | Telegraph that players can dodge |
| CA99 | Charge steers only a little | 2.5/t and only while target within +/-45 of the locked heading; none when soup-primed | L/CaveotaurusEntity:410-419 | Dodge window |
| CA100 | Charge motion | velocity forced to 0.5 b/t along the heading; max 200 t | L/CaveotaurusEntity:424,442-447 | Simple, path-free charge |
| CA101 | Charge damage | each victim once (UUID set); box grown .65/.15/.65; 20 damage, knockback 1.3; allies skipped | L/CaveotaurusEntity:427-433 | Sweep-through trample |
| CA102 | Wall detection | horizontal collision with forward progress under 0.1 for 2 t | L/CaveotaurusEntity:451,422 | Robust crash test |
| CA103 | Crash result | velocity x.15, cooldown 400; self-damage 6 (fly-into-wall); wild: 1/4 to lose a horn (item drops) | L/CaveotaurusEntity:334-343 | Punishes charging into fences |
| CA104 | Horns regrow | 2 horns, synced; 12000 t each | L/CaveotaurusEntity:84,162,343,477-479 | Shed and regrow resource |
| CA105 | Stun after baited crash | needs soup prime + Haste; Stunned 150-299 t; client effect message type 3 | L/CaveotaurusEntity:347-362 | Wall-bait mechanic |
| CA106 | Only the charge stun opens the feeding window | flag cleared if the stun comes from elsewhere | L/CaveotaurusEntity:368-391 | Stops potion cheese |
| CA107 | Primordial Soup enrages it | Haste 800 t, targets and charges the feeder | L/CaveotaurusEntity:520-531 | Risky setup step |
| CA108 | Feed dinosaur chop while stunned | tame if over 8 tries, or over 1 try and 50%; heart/smoke events 7/6; fires Forge tame event | L/CaveotaurusEntity:543-590 | Guaranteed-by-attempts odds |
| CA109 | Hatchlings are tame | tamesFromHatching true | L/CaveotaurusEntity:601 | Breeding as a tame route |
| CA110 | Any player can steer an adult | controlling passenger is any Player; canOwnerMount checks only baby/dancing (ownership not visible here) | L/CaveotaurusEntity:605-615 | Check ownership yourself |
| CA111 | Rider sprint | 10 t window, refreshed | L/CaveotaurusEntity:617-619 | Held-key pattern |
| CA112 | Mounted charge key, press again to cancel | aim = look x10 | L/CaveotaurusEntity:623-633 | Player-steered charge |
| CA113 | Mounted bite | raytrace 10; not when stunned | L/CaveotaurusEntity:636-654 | Rider attack |
| CA114 | Ridden input | running: no strafe or reverse; walk forward .8 (back .4), strafe .35; head clamp +/-45 from body; speed .162 run, .073 walk | L/CaveotaurusEntity:657-683 | Commitment when sprinting |
| CA115 | Seat from leg solver | 1.89 x scale minus smooth-min of both leg heights (k .1, x.8) x scale; back .1; rider look clamp 105 | L/CaveotaurusEntity:686-706 | No seat popping on uneven ground |
| CA116 | Follow owner | start 5, stop 2, speed 1.98, command 2 | L/CaveotaurusEntity:275-289 | Standard |
| CA117 | Targets | owner goals, retaliation, close players (interval 50, 8 blocks), Grottoceratops 100, Subterranodon 100, Relicheirus 250 | L/CaveotaurusEntity:295-301 | Rarer interest in bigger prey |
| CA118 | Sitting, dancing, stunned animals do not charge; not in water or lava | one state gate | L/CaveotaurusEntity:196-201,315-324 | One gate method |
| CA119 | Saved data and migration | TameAttempts, Horns (clamped 0-2), HornRegrowth, ChargeCooldown, SoupPrimed, ChargeStun; armour 0/4 to 8, kb 0 to .9 | L/CaveotaurusEntity:735-762 | Clamp loaded values |

## Grottomimus

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA120 | Run is one speed modifier; clips scale to real speed | walk .125 b/t, run .75 b/t; multiply-base sqrt(6)-1, id 4ba0c9db-... | L/GrottomimusEntity:74-81,184-202,578-583 | Modifier instead of base rewrites |
| CA121 | Slows before jumps and walls | nav speed x.55 when target is 0.35+ higher or colliding while running | L/GrottomimusEntity:105-118 | Fast animals stop overshooting ledges |
| CA122 | Goal order | flee 1, rub 1, escape 2, lay 3, breed 4, steal 5, coax 6, join pack 7 (max 8), wander 8 (interval 60) | L/GrottomimusEntity:144-160 | Priority template |
| CA123 | Sprint kicks dust | when running on ground, speed sq over .02; client side | L/GrottomimusEntity:320-335 | Speed readability |
| CA124 | Hurting one panics the pack | linked pack plus any within 30; visited set stops loops; flee 200 t from attacker (or from 4 behind) | L/GrottomimusEntity:247-316 | Herd alarm |
| CA125 | Flee path tries far then near | 32/7, then 16/5, then 8/3; repath 20 t | L/GrottomimusEntity:954-968 | Fallback radii avoid freezing |
| CA126 | Coaxes other dinosaurs to breed | scan 20 t, box 12; adult without egg or target, with a same-species mate within gap 8; approach repath 20, expire 200, abort over 24; at gap 1: love 600 t; cooldown 4800 t | L/GrottomimusEntity:592-687 | A "nanny" species that helps breeding |
| CA127 | Partner distance is the gap between hitboxes | per axis max(0, separation); squared sum | L/GrottomimusTuning:14-19 | Correct distance for large animals |
| CA128 | Egg search skips chunk sections with no egg | radius 24, y +/-8; section palette test before block loop; ties by z, y, x; skips relocated, rubbed, wrong-habitat eggs | L/GrottomimusEntity:846-903 | Best cheap block search here |
| CA129 | Steals an egg | search every 40 + (id & 7) t; give up 160 t; range 32; take within 1.5 | L/GrottomimusEntity:813-925 | Staggered searches |
| CA130 | Runs off with the egg block | egg state stored; synced carried item; persists while carrying | L/GrottomimusEntity:499-547 | Visible carried egg |
| CA131 | Takes the egg 60+ blocks away | flee radius clamp(ceil(60 - travelled), 4, 24); max 1200 t; then places within +/-2, y +/-1 in proper habitat | L/GrottomimusEntity:700-760,510-522 | Theft that moves, not destroys |
| CA132 | World remembers relocated eggs | SavedData `acr_relocated_eggs`, long array "Positions" | U/RelocatedDinosaurEggs:13-44 | Per-block flags without block entities |
| CA133 | Rubs the egg and doubles its hatch roll | stay within 1, turn 6/t; second growth roll if the first fails | L/GrottomimusEntity:265-276,355-366; M/DinosaurEggHatchMixin:84-87 | Incubation care behaviour |
| CA134 | Hatchlings from a rubbed egg get a foster parent | parent box +3 around egg; stored in hatchling data `GrottomimusFather` (UUID) | L/GrottomimusEntity:463-475; A/GrottomimusFatherFollowGoal:23-33 | Imprinting |
| CA135 | Young follow the foster parent | start over 3, stop at 2; repath 20 if parent moved 2 | A/GrottomimusFatherFollowGoal:36-65 | Cheap follow |
| CA136 | Young defend the foster parent | targets whoever hurt it, never a Grottomimus | A/GrottomimusFatherDefendGoal:22-46 | Family defence |
| CA137 | Vanilla follow-owner (teleport) is disabled for foster young | owner is a Grottomimus | M/GrottomimusFollowOwnerMixin:19-37 | Block teleport for animal owners |
| CA138 | Drops the egg on death or timeout | next search +200 t | L/GrottomimusEntity:551-572 | No lost eggs |
| CA139 | Egg hatch mixin passes the position through a ThreadLocal; clears relocation on hatch, new egg or trample | randomTick head/return | M/DinosaurEggHatchMixin:37-72 | Poor fit: you own your egg block |
| CA140 | Saved data | CoaxNext, FleeTicks, CarriedEgg (block state), EggCarryTicks, EggDestinationReached, EggSource, RubbedEgg (all prefixed Grottomimus); bad state caught | L/GrottomimusEntity:405-453 | Carried block survives reload |
| CA141 | Faces what it rubs | body yaw 6/t, head look | L/GrottomimusEntity:265-276 | Contact pose |

## Pitolophus

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA142 | Actions and hit frames | 1 attack impact .25 s end .5 s; 2 roar effect .5 end 1.5; 3 graze break .5 end 1.0; 4 idle sound .25 end 1.0 | L/PitolophusEntity:486-550 | Time-in-seconds table per action |
| CA143 | Two-leg solver | (-.1875, .6875 / -.5) | L/PitolophusEntity:73 | Slope feet |
| CA144 | Body turn is rate-limited to the head turn speed | body yaw moves toward the new yaw by at most getHeadRotSpeed per tick; Pitolophus only when it carries nobody; Shaftosaurus always | L/PitolophusEntity:469-471; L/ShaftosaurusEntity:264 | Stops heavy bodies snapping round |
| CA145 | Which dinosaurs count as a threat | not ally, not Vallumraptor, wider than me, and (wild Tremorsaurus, or targets me, or hurt me) | L/PitolophusEntity:143-149 | Size-based fear rule |
| CA146 | Flees larger predators | scan every 8-12 t, box 16; stop at 20; escape 16/7 repath 20 | A/PitolophusFleeGoal:24-60 | Jittered threat scan |
| CA147 | Melee | stop and hit at 3 with sight; else repath 10; attack cooldown 20 | A/PitolophusMeleeGoal:33-42; L/PitolophusEntity:376-383 | Simple |
| CA148 | Bellows when half dead | HP 50% or less with a target or attacker within 15; cooldown 600; volume 1.5 | L/PitolophusEntity:439-442,553-557 | Low-health defence |
| CA149 | Grazes fiddleheads | radius 2.0; heals 5; config PITO_GRAZING; plant removed only if within 3 | L/PitolophusEntity:151-159,213-228,533-541 | Food plants restore health |
| CA150 | Takes less from some attackers | Vallumraptor direct hits: 5 armour points unless bypass; dinosaurs both narrower and shorter deal half | L/PitolophusEntity:446-452 | Size-class damage |
| CA151 | Tame with tea | 1/3 chance; bowl back; Forge tame event | L/PitolophusEntity:273-301 | Standard |
| CA152 | Fiddlehead heals 5 and starts a graze clip; also used on love | crumb particles at (2.15, 0.85) | L/PitolophusEntity:303-325 | Feeding always animates |
| CA153 | Any player steers | controlling passenger | L/PitolophusEntity:330-332 | Check ownership |
| CA154 | Ridden input | strafe .35, forward .8 (back .4); speed = attribute x0.6801/0.8; pitch x.25 | L/PitolophusEntity:334-350 | Potions still affect mounts |
| CA155 | Seat | back .375 x scale, up 1.56 x scale minus leg body height | L/PitolophusEntity:352-374 | Seat from legs |
| CA156 | Mounted bite | view ray (6) within 4, else nearest within 3 (box grown 3) with forward dot 0.65+ | L/PitolophusEntity:391-430 | Cone assist |
| CA157 | Rider hit picks its target again at the impact frame | if gone, over 3 or unseen | L/PitolophusEntity:497-503 | No whiffs from early targeting |
| CA158 | Mounted roar key | triggers ally buff | L/PitolophusEntity:432-442 | Rider support |
| CA159 | Step sound | RELICHEIRUS_STEP vol .45 pitch 1.1 | L/PitolophusEntity:578 | Reuse by pitch |
| CA160 | Saved and migrated | PitoRoarCooldown clamped 0-600; attack 3 to 6, speed .058 to .2382 | L/PitolophusEntity:614-629 | Clamp on load |

## Shaftosaurus

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA161 | Four-leg terrain solver | LegSolverQuadruped(0, .85, .85, 1.05, 1.0) | L/ShaftosaurusEntity:66 | Quadruped foot placement |
| CA162 | Synced mood and action | condition 0 normal, 1 frenzy, 2 exhausted; action 1 attack, 2 graze, 3 love eat, 4 idle | L/ShaftosaurusEntity:96-123,273 | Mood drives texture/animation |
| CA163 | Tail or head strike | sound at start; hit on tick 7; ends 15 t; cooldown 20; reach widths + 1; knockback 1.55 | L/ShaftosaurusEntity:121,297-328,532-534 | Heavy hit frame |
| CA164 | Attacks while still moving | starts when distance under hit range + 2 | A/ShaftosaurusHuntGoal:60-68 | No stop-and-swing |
| CA165 | Chase repath is throttled three ways | skip if target moved under 2 (5 t); 10 t after success; 20 t after failure | A/ShaftosaurusHuntGoal:81-90 | Best cheap repath rule here |
| CA166 | Hunts certain plant-eaters' rivals | prey Grottoceratops and alexscaves:dryodelvis within 10; search every 10 t; not while breeding, dancing, egg or baby; give up over 10 unless it attacked | L/ShaftosaurusEntity:67,352-365,412-417 | Territorial aggression |
| CA167 | Grazes horsetail | radius 3.0; plant broken at 0.5 s within 4; heals 5 | L/ShaftosaurusEntity:169-188,312-322 | Plant food |
| CA168 | Love-food shows an eat clip and heals | action 3, ends 1.0 s, heals 5 | L/ShaftosaurusEntity:215-222,328-330 | Feedback on breeding feed |
| CA169 | Idle grunt synced to clip | sound at tick 5, ends 1 s | L/ShaftosaurusEntity:287-295 | Sound on frame |
| CA170 | Tea gives a mining frenzy, then exhaustion | frenzy 600 t, exhausted 400 t; NBT Frenzy, Exhausted | L/ShaftosaurusEntity:234,339,611-612 | Animal as a timed work tool |
| CA171 | Finds limestone | cube +/-8 x/z, 0..5 y every 20 t; ignores the last failed rock | L/ShaftosaurusEntity:502-518 | Work-animal search; palette-skip it |
| CA172 | Gives up on unreachable rock | under 0.25 progress for 100 t: blacklist 100 t | A/ShaftosaurusHuntGoal:140-152 | Stuck detector |
| CA173 | Walks to a point beside the rock | 2.5 out from it, y at most own +1 | A/ShaftosaurusHuntGoal:154-159 | Pathing to a solid block |
| CA174 | One swing breaks a patch | range width + 2; up to 18 softer blocks and 18 limestone, nearest first, no block entity or fluid; drops; obeys mobGriefing | L/ShaftosaurusEntity:420-500 | Capped area work with safety filters |
| CA175 | A very long fall makes a nuclear explosion | fall 73+; size 1; griefing rule; advancement dream_on for the pusher remembered 600 t | L/ShaftosaurusEntity:274,537-575 | Poor fit: joke; the pusher credit is useful |
| CA176 | Tempted by food | speed 1.0 | L/ShaftosaurusEntity:167 | Standard |
| CA177 | Retaliation alerts the herd | HurtByTarget alerts same class | L/ShaftosaurusEntity:196 | Herd defence |
| CA178 | Step sound | GROTTOCERATOPS_STEP vol .7 pitch .85 | L/ShaftosaurusEntity:127 | Pitch for size |
| CA179 | Run state set from base value each tick | .264 or .215 | L/ShaftosaurusEntity:270 | Use a modifier |
| CA180 | Migration | armour 4 to 8, kb .65 to .9, speed .2/.264 to .215; LastPusher, PushAge | L/ShaftosaurusEntity:584-615 | Versioned migration instead |

## Sundile

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA181 | Rare spawn | candy cavity only; natural roll 1/10 | L/SundileEntity:92-100 | Rarity gate |
| CA182 | Bite | hit tick 8, ends 10, cooldown 20; range 1.5 + half widths; sight | L/SundileEntity:427-446,498-501 | Hit frame |
| CA183 | Attack goal | repath 5 in range, 10 out; stop at half widths + .2; cancels basking and waits for wake | A/SundileAttackGoal:30-57 | Wake-up delay before attacking |
| CA184 | Sleeping animals notice only loud players | while basking: within 5 and not sneaking; scan every 5 t | L/SundileEntity:183-219 | Sneaking past sleepers |
| CA185 | Basking | needs sun block within 3, rechecked every 20 t (staggered); up to 2400 t; heals 1 per 40 t; then cooldown 1200 | L/SundileEntity:232-250,394-411 | Heat-lamp behaviour |
| CA186 | Turns toward the heat source | 6/t | L/SundileEntity:261-272 | Readable basking |
| CA187 | Finds a basking spot on a budget | retry 30-50; sun blocks radius 16/5; stand points within 3 on sturdy floor; cache 160-200 t or origin moves 4; per try 12 checks and 2 paths, resume where left off; timeout 400 | A/SundileBaskGoal:34-133 | Template for any "find a station" AI |
| CA188 | Sun block search skips sections without it | section palette test first | U/NearbyTerrain:67-103 | Cheap furniture search |
| CA189 | After basking it walks away | LandRandomPos away 10/4 until over 6; retry 20; timeout 160 | A/SundileLeaveBaskGoal:21-58 | Frees the lamp for others |
| CA190 | No movement while basking or waking | horizontal velocity and input zeroed | L/SundileEntity:392,448 | Clip holds |
| CA191 | Bask pose blend | client 10 t ramp | L/SundileEntity:129-130,356 | Smooth lie-down |
| CA192 | Harvest teeth by shooting it with a gumball while it basks | 6 teeth, synced; all fall, 1-3 random items drop; advancement candy_crusher; ends basking | L/SundileEntity:323-348 | Non-lethal harvest |
| CA193 | Teeth regrow only while basking | 1200 t to full | L/SundileEntity:404-405 | Care loop: give lamps to get product |
| CA194 | Seven tooth colours, 1% gilded | random drop | U/SundileUtil:26-29 | Rare-variant drop |
| CA195 | Frozen by a frosted food: attacks everything | except sundiles and creepers; raw gummy unfreezes; immune to freezing | L/SundileEntity:171-190,276-290,379 | Status that changes allegiance |
| CA196 | Loot in code | vanilla ice cream 1-3, 50% giant sweetberry | L/SundileEntity:452-458 | Use loot tables |
| CA197 | Saved | SundileFrozen, Teeth, ToothRegen, Basking, BaskCooldown, BaskElapsed, DepartSun (old BaskTicks) | L/SundileEntity:507-529 | Resume timers |
| CA198 | Teeth as brewing ingredients | green/gilded make new potions; other colours stand in for vanilla ingredients; redstone and glowstone extend | U/SundileUtil:32-82 | Animal products in brewing |
| CA199 | Devouring effect (from a gilded tooth) makes the player hungrier | each direct melee hit removes 2 food points; saturation capped to food level; not in creative | U/SundileUtil:88-97 | Poor fit: player debuff, not a creature mechanic |

## Trekjara and pterosaur flight

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA200 | Flight stamina | 600 t, spent only in ridden flight; +3/t when supported; shown as the inherited meter; exhausted at 0 | L/TrekjaraEntity:48-57,258-272 | Flight budget with fast recovery |
| CA201 | Rider hangs under the animal, not sitting | offset down = rider standing height x .78 | L/TrekjaraEntity:393-407 | Grip-carry pose |
| CA202 | Mount and hanging rider collide as one shape | union of both boxes; step-up logic re-done; no step when flying | L/TrekjaraEntity:365-387 | Riders never clip through floors |
| CA203 | Suppresses in-wall damage for the hanging rider | override | L/TrekjaraEntity:389 | Needed with hang seats |
| CA204 | Dismount at the feet if free | fall distance reset | L/TrekjaraEntity:409-421 | No fall damage on dismount |
| CA205 | Up/down keys with a timeout | -1..1; expires after 8 t without refresh | L/TrekjaraEntity:195-200 | Lost-packet safe input |
| CA206 | Ridden ground input | strafe .25, forward .5, back .25 | L/TrekjaraEntity:283-286 | Clumsy on land |
| CA207 | Flight acceleration | per axis lerp .22 toward input, .5 when stopping, snap under .005; cap .4 b/t | L/TrekjaraEntity:320-354 | Responsive braking |
| CA208 | Hover near the floor settles | vertical -.08 when floor support found (collide -0.08) | L/TrekjaraEntity:299-300,334-335 | Clean landing |
| CA209 | Exhausted fall keeps some control | horizontal .4 with input; fall .04/t to -1.96 | L/TrekjaraEntity:303-319 | Soft failure |
| CA210 | Free glide cancels the parent's fall damping, so it sinks faster | downward velocity divided by 0.6 each tick while flying | L/TrekjaraEntity:254-257 | Poor fit: patch over parent |
| CA211 | Unridden flight speed cap | .4 | L/TrekjaraEntity:344-360 | Stops dives into chunks |
| CA212 | Preening | 1/180 per tick when still; 30 t; entity events 68 start, 69 cancel | L/TrekjaraEntity:208,237-251 | Client-only idle life with 1 byte |
| CA213 | Idle call clock | event 67; client counts 15 t | L/TrekjaraEntity:63-81,128-131,204 | Sync without synced data |
| CA214 | Taming and food | tempt raw sunkocanthus 1.1; 1/3 tame; wild refuses trilocaris tail; 1-3 eggs per clutch | L/TrekjaraEntity:112-175 | Multi-egg block |
| CA215 | Retaliation stays in the family | alert only same tame state and owner, not ridden or sitting | L/TrekjaraEntity:93-110 | Tamed and wild do not mix |
| CA216 | Client: not pickable while the local rider rides | so the rider's aim passes through | L/TrekjaraEntity:401-402 | Mounted aiming |
| CA217 | Saved | TrekjaraFlightTicks (clamped 0-600), TrekjaraExhausted | L/TrekjaraEntity:423-434 | Stamina survives relog |
| CA218 | Alex's Caves mount-lift code accepts the new species | redirects getType() to Subterranodon inside interaction | M/TrekjaraMountLiftMixin:13-37 | Poor fit: parent-mod hack |
| CA219 | Energy-style glide model (Subterranodon rider) | see How it works; max 4 b/t, stall .24, cruise 1.1-1.65 | U/SubterranodonGlide:14-82 | Full gliding physics for pterosaurs |
| CA220 | Rider glide: flap powers lift, look steers | pitch -65..75; lift = speed attribute only while forward and meter; client controlled | M/SubterranodonTravelMixin:114-132 | Player flight |
| CA221 | Wild pterosaurs use the same physics toward their move target | pitch -15..55; speed limit min(1.3, max(.12, distance/8)); blend .65/.35 on final approach; back to vanilla travel if the box sweep 6x ahead (1x within 12) is blocked | M/SubterranodonTravelMixin:52-110 | AI flight that banks and swoops |
| CA222 | Occasional dive and recovery | 1/100 when target over 24 away, clear air max(8, speed x20) below; 24 t dive up to 30 degrees, 30 t pull-up -18 | M/SubterranodonTravelMixin:60-88 | Cheap flight spectacle |
| CA223 | Glide only when well above ground | solid within 1.25 below cancels; hover only then | M/SubterranodonFlightMixin:68-74 | Ground-effect hover |
| CA224 | Removes parent's fall damping while gliding; flap amount from input | 0.6 to 1.0; flap .1 or 0 | M/SubterranodonFlightMixin:53-116 | Flap only when powering |
| CA225 | Ignores server position and velocity lerp for the local pilot | keeps teleports | M/SubterranodonFlightMixin:120-149 | Removes rubber-banding on fast mounts |
| CA226 | Body pitch, roll and tail lag computed client side | pitch from velocity clamp -50..65 (0.55 blend to rider pitch when coasting); bank = turn x7 clamp 52 x speed/.3; smoothing .22 pitch, .055 roll; tail lags body yaw, clamp 42, lerp .2 | M/SubterranodonFlightMixin:158-182 | Procedural flight pose with no clips |
| CA227 | Wing sweep and asymmetric bank added after the model's animation | sweep = pitch/60 clamp -.55..1 x (1.22 dive, .61 climb) x flight x (.65+.35 glide); tips x.65; roll gains .32/.14 and -.48/-.23 | M/SubterranodonWingMixin:50-70 | Additive bone pose on top of clips |
| CA228 | Rider placed at the midpoint of the two foot bones | average position and slerped rotation of both leg chains | M/SubterranodonWingMixin:75-92 | Carry from talons |
| CA229 | Rider drawn hanging at that point; hidden in first person | height x.78 | M/SubterranodonGripRiderMixin:51-75 | Bone-attached passenger rendering |
| CA230 | Passenger server position centred under body | y - rider height - 0.5 | M/SubterranodonFlightMixin:89-99 | Matches the visual |
| CA231 | Removes the parent's first-person mount arm pose | require=0, two name variants | M/SubterranodonPassengerPoseMixin:33-56 | Poor fit: parent patch |
| CA232 | Third-person camera 2 blocks farther on pterosaurs | 4 to 6 | M/SubmarineCameraMixin:30-35 | Bigger mounts need more zoom |

## Aquatic creatures and shared water tools

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA233 | Beached swimmers look for water on a budget | recheck only if moved 2+; retry 20 found, 40-60 not; drop invalid target | U/AquaticRecovery:25-39 | Stranded-animal rescue |
| CA234 | Nearest water with a preferred fluid | offset list sorted by distance once (10 wide, 4 down/up); first preferred wins, else first valid | U/AquaticRecovery:42-60; U/NearbyTerrain:17-35 | Precomputed spiral search |
| CA235 | Flop toward water | horizontal .055-.09, up .32-.38 | U/AquaticBallistics:20-22 | Beach flopping |
| CA236 | Simulated leap checked before jumping | drag .91/.98, gravity .08; box test every 3 ticks and at apex; lands falling on liquid at two points | U/AquaticBallistics:50-84 | Safe breach and pounce test |
| CA237 | Pick a leap that hits a target | flight 10-28 t; vy .2-1.15, horizontal max .8; sort by \|speed - nominal\| + .12 vy; test best 6 | U/AquaticBallistics:114-163 | Pounce aiming for raptors |
| CA238 | Jump speed for a wanted height by bisection | 24 steps | U/AquaticBallistics:90-111 | Ledge jumps |
| CA239 | "Is there water near" from chunk sections | section palette test only | U/NearbyTerrain:44-64 | Cheap habitat check |
| CA240 | Never test boxes in unloaded chunks | hasChunksAt on the box corners | U/NearbyTerrain:38-42 | Avoids chunk loads |
| CA241 | Swim navigation for custom fluids | liquid predicate; lava excluded | A/CandyAcidSwimNavigation:13-24 | Custom fluid pathing |
| CA242 | Schooling with a leader | max 20; join root with lowest id within 8; leave over 11; check every 100-119 t (first 40-99) | L/SunkocanthusEntity:80,172-177,306-319 | Deterministic herd merging |
| CA243 | School sometimes mills in a ring | every 100-249 t for 100-299 t; angle = +/-elapsed x10 deg + id x2.4; radius 1.75 + 2 x remaining; y sin x0.6; repath 10 | L/SunkocanthusEntity:533-555 | Formation from the id, no shared state |
| CA244 | Followers keep near and wander | go to leader over 1.5; else random 6 | L/SunkocanthusEntity:561-567 | Loose school |
| CA245 | Hit one: a school of 3+ fights, a small group flees | fight 300 t, flee 200 t; box 11 | L/SunkocanthusEntity:252-293 | Group-size courage |
| CA246 | Fish bite | reach 1 + half target width; cooldown 20; repath 10 | L/SunkocanthusEntity:465-479 | Simple |
| CA247 | The fish is a one-use living anvil | opens anvil menu; fish frozen; dies on use; within 8 | L/SunkocanthusEntity:357-412 | Poor fit: novelty |
| CA248 | Out of water | air runs down, 2 damage at -20; flops .5 up | L/SunkocanthusEntity:190-205 | Standard |
| CA249 | Client swim clock scales with speed; pitch from vertical speed | rate .12 + .88 x speed/.15; land blend .2/t; pitch clamp +/-80 | L/SunkocanthusEntity:161-167 | Procedural fish pose |
| CA250 | Lured fish stop their own movement | 3 t override refreshed by the lure | L/SunkocanthusEntity:123-135 | Self-expiring control flag |
| CA251 | Fish move control | add .025 x speed modifier per tick, cap .15, arrive sq .16, yaw 10/t | L/SunkocanthusEntity:215-220,589-596 | Smooth swimming |
| CA252 | Whirlterror dash | target within 21: 100 t at .35 b/t (from .15), cooldown 600; baby x.75; NBT DashCooldown | L/WhirlterrorEntity:264-265,354-356; U/WhirlterrorRules:16-17 | Burst sprint |
| CA253 | Bite | 10 t, hit tick 5, cooldown 20, reach box grown .65 | L/WhirlterrorEntity:273,303-318 | Hit frame |
| CA254 | Body-contact saw | 1 damage every 20 t in a 0.95 x scale box ahead (width x.75) | L/WhirlterrorEntity:280,321-333 | Contact hazard from head features |
| CA255 | Dries out slowly | 2 damage per 20 t after 300 t; flops every 10 | L/WhirlterrorEntity:286-292 | Grace period |
| CA256 | Offspring never attacks its breeders | TrustedFirst, TrustedSecond, Breeder UUIDs | L/WhirlterrorEntity:126-135,361-380 | Bred animals trust the park |
| CA257 | Prey by tag and reachability | tag acr:whirlterror_prey (or alexscavesrevitalized); in water or within 2 | L/WhirlterrorEntity:129,138-143 | Data-driven diet |
| CA258 | Hunt repath | 8 on success, 12 on failure; skip if target moved under 1 | L/WhirlterrorEntity:416-420 | Throttle |
| CA259 | Swim control steers straight when the way is clear | velocity lerp .35; yaw 10/t; arrive sq .04 | L/WhirlterrorEntity:436-468 | Path-free close combat |
| CA260 | Wander | 1/4 when idle without target; 15 tries 11x5x11; timeout 40 | L/WhirlterrorEntity:482-514 | Cheap |
| CA261 | Advancement for seeing one up close | every 20 t, players within 12: dentists_fear_him | L/WhirlterrorEntity:240-242 | Sighting achievement |
| CA262 | Client clocks wrap | swim, saw (faster when aggressive) wrap at 1024 with previous value | L/WhirlterrorEntity:218-230 | Float precision safety |
| CA263 | Spawn | scrublands or aquifer water 2 deep; path weight 10 in water, -1 dry | L/WhirlterrorEntity:93-105 | Water-only spawns |
| CA264 | Five gummy colours | synced; NBT GummyColor | L/GummySharkEntity:121,571-577; U/GummySharkUtil:14-32 | Colour variant matched to food |
| CA265 | Feeding calms it | 600 t; heart particles; advancement fish_are_friends; NBT Pacified | L/GummySharkEntity:260-286 | Temporary truce by food |
| CA266 | Sighting advancement | every 20 t within 12 (shark_bait) | L/GummySharkEntity:312-318 | Sighting achievement |
| CA267 | Targets | players within 8 (sq 64) every 10 t; sweetish fish | L/GummySharkEntity:199-214 | Short aggro |
| CA268 | Ambushes people on land | finds water surface near prey: up max 4, within sq 40, box clear and line of sight from apex; rejected spots remembered; windup 8 t; search every 40-60 | A/GummySharkHuntGoal:110-190 | Shore ambush, Spinosaurus-like |
| CA269 | Leap with late forward push | up .85; forward .35 released at clearance height; hit once for 10; cooldown 60; air limit 24 t | L/GummySharkEntity:352-389,475-484 | Breach that clears the lip |
| CA270 | Water bite | hit at .25 s; reach widths + .8; cooldown 20 | L/GummySharkEntity:325-328,544-546 | Hit frame |
| CA271 | Leaps to knock hanging fruit | 1/100 every 40 t; 5 up (100 with config EXTREME_LEAPS); no fall damage then; mobGriefing | L/GummySharkEntity:339-341,422-436,512-513 | Enrichment leap |
| CA272 | Beached flop toward water | .09/.38; flop sound | L/GummySharkEntity:400-414 | Readable stranding |
| CA273 | Air | 400 t, 2 damage at -20 | L/GummySharkEntity:220-228 | Slow dry-out |
| CA274 | Land and pitch blends | land 0..5 step 1; pitch from vertical speed x172, clamp +/-80, 5/t | L/GummySharkEntity:138-143,298-300 | Procedural pose |
| CA275 | Deep-water only | below sea level -30 | L/BarreleyeEntity:70-71 | Depth niche |
| CA276 | Hurting it angers the Deep One nation | reputation -3 hurt, -8 kill | L/BarreleyeEntity:196-224 | Faction reaction to harming protected animals |
| CA277 | Leash it and show a player | within 12 every 20 t: walking_my_fish_in_public_prank | L/BarreleyeEntity:141-143 | Fun achievement |
| CA278 | Client clocks | land .2/t, pitch 8/t, swim rate lerp .25 by speed/.125, wrap 1024 | L/BarreleyeEntity:150-176 | Procedural fish |
| CA279 | Swim control | speed .125 x modifier x attribute/.18; velocity lerp .35; yaw 10 | L/BarreleyeEntity:258-265 | Attribute-aware custom movement |
| CA280 | Bucketable interface with defaults | persistent-data flag RevitalizedFromBucket, persistence, FILLED_BUCKET criterion | U/RevitalizedBucketable:17-54 | Shared capture-item code |
| CA281 | Pouch holds up to 3 lanternfish | each digested after 2400 t; consume clip 30 t | L/PelicanEelEntity:42-44,129-155 | Prey stored as timers, not entities |
| CA282 | Capture | target within 12, chase to 16; capture within 1.8; repath 8 | L/PelicanEelEntity:259-301 | Hunting loop |
| CA283 | Death releases live fish in a ring | 0.65 out, push .08 | L/PelicanEelEntity:189-199 | Nothing lost |
| CA284 | Run blend is a synced float | .16/t toward 0/1 | L/PelicanEelEntity:48,129 | Compute client side instead |
| CA285 | Wander | 1/40; 60-119 t; 1/4 run; 20 spot tries 8x3 | L/PelicanEelEntity:223-233,349-364 | Gait variety |
| CA286 | Saved as remaining ticks | PelicanEelFishExpiry int array | L/PelicanEelEntity:206-214 | Reload-safe timers |
| CA287 | Acid-only spawn | toxic caves, acid block; not peaceful | L/RaydiateEntity:111-115 | Fluid niche |
| CA288 | Heal with iron | 5 HP, consumes ingot | L/RaydiateEntity:247-255 | Repair food |
| CA289 | Steer with bait-on-a-stick | yaw follows rider 20/t; look direction is swim direction | L/RaydiateEntity:199-213,459-465 | Item-steered mount |
| CA290 | Boost | 140-980 t at .4; synced end time | L/RaydiateEntity:224-234 | Synced end-tick boosts |
| CA291 | Breach out of liquid and glide | look up over 20 deg with speed; forward = max(1.35, speed x3.92), up 1.4; glide max 70 t; cooldown 100; 3 weaker tries, else wait 20 | L/RaydiateEntity:362-385,448-510; U/AquaticBallistics:32-43 | Checked big leap |
| CA292 | Wild ones breach too | in acid, every 80 t or at a wander surface target | L/RaydiateEntity:168-169,485 | Spectacle |
| CA293 | Client predicts its own cooldown | max(synced end, predicted end) for HUD charge bar | L/RaydiateEntity:335-359 | Lag-free cooldown bar |
| CA294 | Server infers a rider's breach from motion | ridden, was swimming, rose over .32 in a tick | L/RaydiateEntity:572-586 | Client-driven vehicle sync |
| CA295 | Liquid travel | velocity lerp .25; upward speed limited to immersion - .2 | L/RaydiateEntity:459-478 | No bobbing out |
| CA296 | Wander with surface leaps | 12 tries 17x7x17; 1/4 pick a surface point 3+ away; deadline 200 | A/RaydiateWanderGoal:23-87 | Wander that feeds the leap |
| CA297 | Damage shows in 4 stages | over 75, 50, 25%; golem crack sound on stage change | L/RaydiateEntity:542-607 | Readable health without bars |
| CA298 | Fluid at death picks the ending | acid: small nuclear blast at tick 14; soda: frost blast power 4, advancement fanta_ray for players within 32/16/32; griefing obeyed; loot after blast | L/RaydiateEntity:607-680 | Poor fit: explosions; delayed loot trick useful |
| CA299 | Saved | RaydiateDeathKind, RaydiateJumpCooldown (remaining, clamped 0-100), RaydiateExploded, RaydiatePendingSpires | L/RaydiateEntity:692-703 | Mid-death reload safe |
| CA300 | Softer falls | fall damage minus 5, floor 0 | L/RaydiateEntity:538-539 | Leapers need it |
| CA301 | Follows the bait item | priority 1, only swimming and unridden | L/RaydiateEntity:156-163 | Standard |

## Small land and air creatures

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA302 | Sting encounter is a plain state machine, unit-testable | idle, approach, sting, flee; counters only | U/ChimaeradEncounter:3-71 | Keep encounter logic outside the entity |
| CA303 | Sting approach | give up after 24 t or over 6 blocks; repath 5 | L/ChimaeradEntity:420-425; U/ChimaeradEncounter:32-36 | Short commit window |
| CA304 | Sting | hold at max(1.5, half widths), repath 3; poison 200 t on tick 6; ends 10; reach 2.6 + half attacker width; bee sting sound | L/ChimaeradEntity:271-272,430-448 | Hit-and-run venom |
| CA305 | Flee until it loses you | 16/7 away, repath 10 (4 if failed); ends at 20 blocks or 100 t unseen; flee speed modifier | L/ChimaeradEntity:461-466; U/ChimaeradEncounter:56-62 | Real escape condition |
| CA306 | Eats radseed blocks | search 12/4; 18 t; cooldown 160-319 (40 if interrupted); sin(pi x t/18) weight for a chewing bob | L/ChimaeradEntity:246-253,305-371 | Block feeding with pose weight |
| CA307 | Path costs | water -1, fire danger 8, fire damage -1 | L/ChimaeradEntity:84-86 | Hazard avoidance |
| CA308 | Spawn on natural ground | radrock, metal swarf, mud, packed mud, dirt, grass; path value 10; cluster 4 | L/ChimaeradEntity:135-171 | Ground tag |
| CA309 | Standard breeding, tempting, follow parent | food radseed; follow 1.1 | L/ChimaeradEntity:126-128,174-183 | Standard |
| CA310 | Creeper fuse that unwinds smoothly | 30 t; client computes swell from phase start tick and value at start | L/CreeneticEntity:125-144 | Two synced values replace a per-tick one |
| CA311 | Fuse rules | start under 3 with sight; cancel over 7 or unseen; repath 10 | A/CreeneticFuseGoal:48-72 | Telegraphed danger |
| CA312 | Weaker animal, bigger blast | (3 + 3 x clamp((15-HP)/14)) x2 if charged | L/CreeneticEntity:159-160 | Poor fit: exploder |
| CA313 | Pulls players wearing magnetic gear | every 2nd tick; radius 5 (9); strength .045 (.115) x falloff; y x.55; closing speed cap .3; sight | L/CreeneticEntity:280-293,356 | Capped pull force |
| CA314 | Blast on clip frame 5 of 10; fires once | detonated flag; packet/particle within 64 | L/CreeneticEntity:322-351 | Frame-locked effect |
| CA315 | Shockwave is a server list ticked per level | 32 t; radius = power x2, ease-out cubic from .45 over 12 t; push .32 (.44) with cap 1.05 (1.35) | U/CreeneticShockwave:43-99; U/CreeneticBlastProfile:12-22 | Expanding effect without an entity |
| CA316 | Goals locked during detonation; flint and steel ignites; flees cats, ocelots, Gravidaus | flee speed 1.0/1.5 | L/CreeneticEntity:195-251 | Fear species |
| CA317 | Saved | Charged, Detonated, Ignited, IgnitedSwell (clamped 0-30) | L/CreeneticEntity:170-184 | No double blast after reload |
| CA318 | Mimics a plant block | after 6000 t without target (retry 40) replaces thornwood or guanostone with a proxy block, sits 0.23 out, no gravity, not pickable or despawnable | L/PricklerEntity:246,274-332 | Camouflage ambush |
| CA319 | Half of natural spawns start hidden | random mode timer | L/PricklerEntity:122-124 | World is pre-seeded with ambushes |
| CA320 | Bursts out | player within 6 with sight; roar; alerts hidden ones within 10 | L/PricklerEntity:253-265,351-383 | Ambush chain |
| CA321 | Breaking its hiding block | silk touch kills with drops; else angry | L/PricklerEntity:336-350 | Tool choice matters |
| CA322 | Attack choice by range | shot (up to 12, cooldown 200), melee (1.5, 20), leap (1.5-8, 60, on ground); else chase, repath 10 | L/PricklerEntity:577-595 | Range-banded moveset |
| CA323 | Frames | roar 20 t; leap 20 t, jump tick 4 (.7 forward, .48 up), contact hit; melee 12 t hit 6; shot 12 t at 6 | L/PricklerEntity:448-500 | Hit table |
| CA324 | Thorn shot | damage 2, speed 1.6, spread 4, arc +0.15 x horizontal distance | L/PricklerEntity:494-500 | Ranged spit |
| CA325 | Hops when stuck | .22 forward .55 up, cooldown 15 | L/PricklerEntity:239-241 | Unstuck |
| CA326 | Targeting a player grants an advancement | mylo_monday | L/PricklerEntity:168-173 | Encounter achievement |
| CA327 | Saved, clamped | ModeTicks (0-6000), ShotCooldown (0-200), HidePos, HideFacing | L/PricklerEntity:517-539 | Stays hidden after reload |
| CA328 | Stuck arrow: stacking root effect | Ensnared 300 t, amplifier +1 up to 3, keeps longer duration; not on Pricklers | P/ImmobilizingArrowEntity:30-46; U/EnsnaredStacking:3-11 | Tranquiliser dart stacking |
| CA329 | Chakram sticks on the target's head and saws | 1 damage each 20 t for 100 t, then returns as item | P/WhorlChakramEntity:51-103; U/WhirlterrorRules:20-21 | Attached tag-dart or tracker |
| CA330 | Only one per victim | victim data RevitalizedWhorlChakram (+Until), expires on its own | P/WhorlChakramEntity:106-132 | Self-healing exclusive lock |
| CA331 | Saved | AttachedTarget, AttachedTicks | P/WhorlChakramEntity:159-172 | Reload-safe attach |
| CA332 | Data-pack damage type for the saw | acr:whorl_saw | U/WhorlDamage:11-17 | Own death messages per attack |
| CA333 | Flight move control with acceleration limits | arrive sq .49; accel .012 / .025 panic; brake .008; yaw 10, pitch +/-45 at 5/t | L/HideophisEntity:553-604 | Smooth flyers |
| CA334 | Tail follows the path the head flew | 128-entry yaw/pitch ring; 5 parts (offsets -1.0..-.6) at delays 4,8,12,16,20; chained; angle lerp between samples | L/HideophisEntity:88-90,197-234,717-724 | Long necks and tails without IK |
| CA335 | Parts are not saved; hits forwarded | client part hit sends a packet to the parent | L/HideophisEntity:727-769 | Multipart hitboxes |
| CA336 | Bank and animation rate | roll -= yaw change x0.8, clamp +/-45, returns 2.5/t; rate .5 when speed in .1125-.1875 | L/HideophisEntity:251-259 | Procedural bank |
| CA337 | Hears vibrations | warden vibration system, range 20; noise cooldown 20; custom particle sprite | L/HideophisEntity:382-390,825-845; U/HideophisVibration:20-46; M/HideophisVibrationMixin:22-24 | Noise-sensitive animals |
| CA338 | Startle | flee 100 t to a point 22 away (y +/-2) at 2.35 | L/HideophisEntity:396-418 | Flight response |
| CA339 | Its alarm moves other mobs to the noise | box grown by 28 wide, 18 high, 28 deep; speed 1.25 | L/HideophisEntity:421-428 | Sentinel animal |
| CA340 | Stew: frenzy lures every mob | 200 t (synced end time), roar, pull every 10 t at 1.35; noise then costs 1 HP per 20 t; NBT HideophisFrenzyEnd | L/HideophisEntity:345-390,432-438 | Living lure |
| CA341 | Grouping | join nearest within 16 if over 6; split if 3+ within 18 and nearest over 3 | L/HideophisEntity:443-450,664-696 | Cluster size cap |
| CA342 | Flies under ceilings | 24 tries; hang 6-12 below roof; needs 3 air | L/HideophisEntity:455-485 | Perch height logic |
| CA343 | Spawn | air 3 high with ceiling 3-10 above | L/HideophisEntity:123-132 | Cave flyer spawn |
| CA344 | Seeks dropped stew | radius 16, speed 1.1 | L/HideophisEntity:781-813 | Dropped-food interest |
| CA345 | Saved | FleeTicks, FleeX/Y/Z, HasFleeSource (Hideophis prefix) | L/HideophisEntity:509-523 | Clamped |
| CA346 | Insects attach to reserved points on big dinosaurs | per-species socket table (bone part, offset, roll); babies 1 slot | U/IncendinsectSockets:12-118,164-171 | Fixed attach points for parasites, saddles, trackers |
| CA347 | Slot bookkeeping | weak maps of attached and reserved; random free slot; duplicate owner resolved by lowest UUID | U/IncendinsectAttachments:29-207 | No two on one spot |
| CA348 | Swarm shares one host list | refresh 10 t; box 32 around boss; dropped after 200 t | U/IncendinsectHostCache:22-40 | One query for many minions |
| CA349 | Picking a host | every 20 t staggered within 14; boss itself gets 1/3 within 18; attach within 0.8 | L/IncendinsectEntity:300-331 | Staggered swarm targeting |
| CA350 | Steering without pathfinding | probe every 4 t: direct, sides, diagonals, up/down .7; best clear dot with target; .75 lookahead; blend .65/.35 | L/IncendinsectEntity:425-481 | Cheap flyer avoidance |
| CA351 | Line-of-sight cache | 4 t unless target moved 0.5 | L/IncendinsectEntity:493-506 | Cache raycasts |
| CA352 | Orbit points around the boss | 8 tries at width x.55 + 2..7, 65-130% height, within 24; else toward boss; 18-42 t | L/IncendinsectEntity:343-374 | Ambient swarm |
| CA353 | Idle roam without boss | 10 tries 17x9x17; 35-79 t | L/IncendinsectEntity:512-523 | Fallback |
| CA354 | Detach launch decays | .65 + .35 x t/28; detach push up .16 | L/IncendinsectEntity:239,404-422 | Eased take-off |
| CA355 | Attached insects heal the host | every 100 t | L/IncendinsectEntity:189,217 | Symbiont |
| CA356 | Insects soak damage aimed at the host | up to own HP; attacker set on fire 4 s | L/IncendinsectEntity:135-159; U/IncendinsectAttachments:210-211 | Living armour |
| CA357 | Waits for a missing host | 60 t after load | L/IncendinsectEntity:228 | Load-order safety |
| CA358 | Not pushable, no fall damage, bucket with primordial lava | SwarmBoss, SpawningBoss, AttachmentHost/Slot/Yaw/Ticks | L/IncendinsectEntity:116-123,163-189,539-547 | Saved attachment |
| CA359 | Flight pitch from velocity | client, at most 25 per tick | L/IncendinsectEntity:193-197,534 | Procedural pitch |
| CA360 | Socket world position without the model | (pivot+offset)/16, flip, 1.501 height, turn by body yaw, baby scale | U/IncendinsectSockets:193-203 | Server-side bone position estimate |
| CA361 | Idle animals look at each other | 2% per tick start; 40-79 t; box range x3 high; tag excludes | A/LookAtNearbyMobGoal:24-61 | Social life, cheap |
| CA362 | Reusable graze goal | MoveToBlock 16/6, restart delay 200-399; callbacks for available/idle/chewing/begin/finish | A/AnimalGrazeGoal:25-92 | One goal, any herbivore |

## Scorned faction (boss converts dinosaurs)

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA363 | Any dinosaur can be converted and restored | synced 0 none, 1 scorned, 2 enraged; full heal on convert | M/ScornedDinosaurMixin:63-129; U/Scorned:14-25 | Temporary "diseased/frenzied" overlay |
| CA364 | Goals are removed and remembered, then put back | removes all targets; suspends goals whose class name holds Flee, FollowOwner, Breed, LayEgg, Tempt, Graze, Nibble, EatPlants, JoinPack, LootChests, Fishing, PushTrees | M/ScornedDinosaurMixin:133-184,191-218 | Mode switch; use tags or interfaces, not names |
| CA365 | Conversion saves command and sitting, ejects riders, stops dancing and love | restored exactly | M/ScornedDinosaurMixin:119-145,216-218 | Non-destructive to player pets |
| CA366 | Allegiance override | not tame, undead type, allied with boss and insects, hostile to players and normal dinosaurs | M/ScornedDinosaurMixin:222-261; U/Scorned:26-35 | Faction check in one place |
| CA367 | Converted young also fight | melee goal for babies | A/ScornedJuvenileCombatGoal:10-20 | Babies join in a frenzy |
| CA368 | Saved | RevitalizedScornedBoss, State (1/2 only), Command, OrderedSit, Sitting | M/ScornedDinosaurMixin:71-96; U/ScornedLifecycle:31-32 | Invalid data restores |
| CA369 | Boss encounter registry survives unload | SavedData acr_scorned_encounters_v2: Boss, Enraged, Alive, ReleaseAt; release 120 t after death; range 256 | U/ScornedBosses:20-156; U/ScornedLifecycle:3-28 | Minions revert even if the boss is unloaded |
| CA370 | Native regeneration suppressed for converted species | stack walk: only the class's own tick healing 2.0 (Tremorzilla healEveryTick); hook site not in scope [inf] | U/ScornedPassiveHealing:15-33 | Do not copy |
| CA371 | Converted skins, glow layer and insect layer added to every living renderer | render type by visibility | M/ScornedRenderMixin:36-54 | Layer by state; add only to your renderers |
| CA372 | Per-species converted textures | 3 renderer overrides | M/ScornedAtlatitanRendererMixin:22-25; M/ScornedTremorzillaRendererMixin:22-25; M/ScornedVallumraptorRendererMixin:22-25 | Variant texture hook |

## Variants added to other mods' mobs

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA373 | Caniac gets 3 speed variants | speed x1.0 / 1.25 / 0.75, random at creation; NBT ACRCaniacVariant (validated 0-2) | M/CaniacVariantMixin:34-75; U/CaniacVariant:7-10 | Temperament gene |
| CA374 | Animation and arm spin run at the variant speed | fractional tick accumulator calls the animation update 0, 1 or more times | M/CaniacVariantMixin:105-131 | Clip speed follows the gene |
| CA375 | Speed modifier re-applied only when wrong | UUID 6c4ef0a2-..., multiply total | M/CaniacVariantMixin:84-94 | Idempotent modifier |
| CA376 | Variant renderer replaces the parent's | rewrites the renderer map | M/CaniacRendererDispatchMixin:24-27 | Poor fit: you own renderers |
| CA377 | Lunge keeps walking instead of stopping | replaces nav.stop with moveTo while farther than both widths | M/CaniacMeleeGoalMixin:55-62 | Attack-move fix |
| CA378 | Gossamer worm red variant | 50%, synced, ACRGossamerWormRed; texture override | M/GossamerWormVariantMixin:35-61; M/GossamerWormRendererMixin:28-29 | Colour morph |
| CA379 | Lanternfish body and glow colours vary independently | 3 x 3; ACRBodyColor, ACRGlowColor validated | M/LanternfishVariantMixin:37-72 | Two independent colour genes |
| CA380 | Renderer swaps body texture and glow layer | removes parent layer by class name | M/LanternfishRendererMixin:39-50 | Layered pattern + colour |
| CA381 | Elder Vallumraptor scale respected by attach points | 1.1 | U/IncendinsectSockets:189-190 | Life-stage scale |

## Mod-compatibility mixin that touches riders

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA382 | Resource-pack player animations see hanging/mounted riders correctly | optional (@Pseudo, require 0) overrides of EMF variables: riding false when hanging, ground true, limb motion 0, water/sneak false, own head yaw/pitch/swing | M/EmfRidingMixin:28-166 | Compatibility for rider poses |

## Other mixins read, outside creature scope

| # | Mechanic | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA383 | Guide book link hover and click fixed for two-column pages | 15 rows per column | M/BookEntryLinkMixin:25-69 | Guide-book hit test |
| CA384 | Block-entity light rays skip shader shadow pass, textured variant under shaders | 1x256 gradient texture | M/CaveAmbersolBatchMixin:31-121; M/CaveAmbersolShineMixin:31-50 | Shader-safe glow |
| CA385 | Cave biome size scaled by config | size x scale, separation grows by the difference | M/CaveBiomeSizeMixin:25-28 | Config worldgen |
| CA386 | Shader-pack fallbacks for custom render types | emissive or translucent vanilla types | M/CaveDarkArrowMixin:25-26; M/CaveEffectRenderMixin:22-36; M/CaveExtinctionSpearMixin:26-27 | Shader compatibility |
| CA387 | Ghost dinosaur texture generated and cached | red = max channel x.9, alpha x.5; cleared on resource reload | M/CaveDinosaurSpiritRendererMixin:38-83 | Runtime-tinted holograms |
| CA388 | Holograms rendered through a saved/restored framebuffer under shaders | push/restore/pop scope | M/CaveHologramBatchMixin:35-70; M/CaveHologramEntityMixin:20-22; M/CaveHologramSceneMixin:20-22; M/CaveHologramRenderMixin:51-92; M/CaveHologramTintMixin:23-28; M/CaveHologramOculusMixin:22-24 | Exhibit hologram compatibility |
| CA389 | Post effects keep the hand masked | save scene, restore, mask | M/CavePostEffectFramebufferMixin:21-60; M/CaveHandDepthMixin:21-31; M/CaveForgeRenderMixin:5-9; M/CaveNativeFogAccessor:13-15 | Shader compatibility |
| CA390 | Shader-pack source patching for cave light and fog | regex wraps and string replaces, cached | M/CaveShaderTransformMixin:25-389; M/CaveShaderLightingUniformMixin:52-156; M/CaveShaderFogMixin:24-27; M/CaveShaderSkyMixin:26-30 | Poor fit: very fragile |
| CA391 | Sub-biome ambient light, fog, sky values | 0.125 light, 0.5 fog; ocean 0, -0.4, 0.4 | M/PrimordialBiomeVisualsMixin:23-73 | Biome mood values |
| CA392 | Central volcano placement, carving and cabin exclusion | pieces per chunk out to radius x1.47; y -34; cabins excluded within 24; bowl weights cached per chunk | M/CentralVolcanoStructureMixin:29-53; M/VolcanicBowlMixin:68-191; M/VolcanicFieldsCabinMixin:26-34; M/VolcanoStructurePieceMixin:39-50 | Large landmark generation |
| CA393 | Sword sweep replaced with a green particle arc | sound + particle at yaw offset | M/RadbladeSweepMixin:29-73 | Poor fit: weapon |
| CA394 | Submarine handling rewrite | yaw rate max 2.5 (accel .4, brake .5), pitch max 50, pitch rate max 2 with sqrt braking curve, bank; seat and camera follow hull; 3 propellers | M/SubmarineEntityMixin:83-294; U/SubmarineOrientation:3-103; U/SubmarineMotion:3-10; M/SubmarineModelMixin:46-77; M/SubmarineRendererMixin:43-164; M/SubmarineCameraMixin:42-52; M/SubmarineCameraAccessor:12-22 | Heavy vehicle feel for park boats |

## How it works

**Action clock (all dinosaurs).** State: synced action id and synced start game-tick. The server starts an action by writing both, then each tick computes elapsed ticks, fires the effect once at the impact tick (a "done" flag), and clears the action at the end tick. The client computes clip time as (now - start + partial)/20, so late joiners see the right frame.

**Distance-based footfalls.** Keep last x/z. Each tick add the horizontal step to an accumulator if on ground and the step is between 0.005 and 2. When the sum passes 2 x scale, keep the remainder, set shake to 1 and play the stomp. Shake falls by 0.34 per tick. Teleports and air time reset the sum.

**Charge.** Phases: windup (15 t, rotate to target, then freeze the heading) and charge (up to 200 t). Each charge tick: if the target is within 45 degrees of the heading, rotate the heading 2.5 degrees toward it; set horizontal velocity to 0.5 along the heading; damage each new entity in the slightly grown box; count a blocked tick if colliding and forward progress (movement dotted with heading) is under 0.1. Two blocked ticks = crash. All ends set a 400 t cooldown.

**Turn-in-place move control.** If the angle between heading and waypoint is over 38 degrees and on ground, rotate 16 degrees, zero forward input and keep a quarter of horizontal velocity. Otherwise move normally with a turn cap per gait.

**Duel taming.** Stage 0: feed the trigger food to a full-health adult, store the player. Stage 1: only that player's empty-hand direct hits add the health lost to a total; 100 ends the duel. Stage 2: the animal shows one requested item; each correct feed counts, 6 tames. A boss bar shows progress. All fields are saved.

**Semi-aquatic movement.** Two navigators, chosen by wetness. A shore-wander goal picks dry targets from water and wet targets from land, samples 24 points and keeps the nearest valid one. When the path climbs or collides in water, the server adds a small upward lift after checking the body box is free.

**Station search with a budget (basking).** Collect candidate blocks with the section-palette test; build stand points around them; cache the list 160-200 t. Each activation tests at most 12 candidates and computes at most 2 paths, stores the index and continues next time. Short delay while candidates remain, long delay when exhausted.

**Palette-skip block search.** For each chunk in range (loaded only) and each vertical section: skip if empty or if the section palette cannot contain the wanted block; only then loop its cells clipped to the search box.

**Egg theft loop.** Search (staggered), walk, take the block into entity data, flee in steps of up to 24 blocks until 60 from the source or 1200 t, place in valid habitat nearby, record the position as relocated (so it is not stolen again), stay and rub. A rubbed egg gets a second hatch roll; its hatchling stores the carer's UUID.

**Leap checking.** Simulate the arc with vanilla drag and gravity. Every 3 ticks and at the apex, test the swept box for clearance. Accept only if the arc leaves liquid, returns while falling, and the landing point (and a point 0.75 of a step on) is safe. If not, try 80% and 60% strength, else wait.

**Target-hitting leap.** For each flight time 10-28, solve the start velocity from the accumulated drag and gravity sums; keep those within speed limits; sort by closeness to a preferred speed with a small penalty on height; trace the best 6 against blocks and return the first that arrives within 0.4.

**Glide step (pterosaur).** Grounded without lift: walk at 0.34 x input. Gliding starts with forward input and stops on landing, or on back input below horizontal speed 0.24. Without lift or brake: move the flight-path angle 12% toward the look pitch (clamped -45..55); below horizontal speed 0.24 force at least 0.12 rad nose down. Speed gains 0.002 + 0.12 x descent speed (only when descending) and loses 0.16 x sine of climb angle x speed, clamped 0..4. Turn the horizontal velocity toward the look yaw by at most 5 + 3/(1+speed) degrees. With forward held, pitch -2..10, not rising and below a cruise speed (1.65 at level pitch down to 1.1 at pitch -30), add 12% of the gap. Add lift when flapping. Drag .91 braking; .9995 in level or rising coast; else 1. Clamp total speed to 4.

**Head-trail tail.** Ring buffer of 128 head yaw/pitch values. Part n reads the value 4n ticks old (angle-interpolated), rotates its fixed offset by it, and places itself relative to the previous part.

**Schooling and ring.** Each fish may hold a leader reference. Unled fish join the eligible root with the lowest id in range, so merges converge. Ring mode: the root picks a centre; every member computes its own point from elapsed time and its id.

**Attach sockets.** Table per species: list of (bone group, offset, roll) in model pixels. A reservation map hands out free indices; attached insects are re-checked and ties go to the lowest UUID.

**Goal suspension.** On mode entry: save owner command and sit flags; remove target goals and listed movement goals into two lists; add hostile goals. On exit: remove added goals, re-add saved ones with their priorities, restore flags.

## Faults not to copy

| # | Fault and in-game symptom | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| CA395 | Sundile reload rule is inverted: a saved tooth count below 6 loads as 0, anything else as 6 | harvest state is flattened on reload | L/SundileEntity:523 | Load the number, clamp it |
| CA396 | Grottomimus flee time is saved but dropped on load: a panicking herd calms after reload | GrottomimusFleeTicks | L/GrottomimusEntity:408,424-433 | Save only what you restore |
| CA397 | Coax cooldown stores game time as int; breaks in very old worlds | nextCoaxAt | L/GrottomimusEntity:244,431 | Use long |
| CA398 | Speeds are changed by rewriting the attribute base against magic numbers: any other change (command, datapack, mutation) stops run switching or is overwritten | .215/.264/.3369 | L/QuakeosaurusEntity:942-949; L/ShaftosaurusEntity:270; L/SundileEntity:422 | Transient modifier |
| CA399 | Save upgrade by comparing attribute doubles: a deliberate value equal to the old one is "upgraded" | several species | L/CaveotaurusEntity:745-755; L/QuakeosaurusEntity:1060-1098 | Data version field |
| CA400 | Stack walking to decide alliance or healing: breaks silently on method rename or other mixins; runs on a hot path | StackWalker | M/DinosaurRoarAllianceMixin:35-39; U/ScornedPassiveHealing:25-33 | Pass a flag or own the method |
| CA401 | Goals suspended by class-name substring: renamed or obfuscated third-party goals are missed, unrelated ones hit | 12 substrings | M/ScornedDinosaurMixin:158-184 | Marker interface |
| CA402 | Immunity re-stripped on every living entity tick | LivingTickEvent | U/PitolophusBellow:74-78 | Effect-applicable hook only |
| CA403 | Caveotaurus and Pitolophus accept any player as driver in these classes: possible theft of tamed mounts (parent may gate it) | controlling passenger | L/CaveotaurusEntity:605-615; L/PitolophusEntity:330-332 | Test ownership |
| CA404 | Quake roar rescans a 61-wide box repeatedly through a 35 t window: lag with many mobs | every few ticks [inf] | L/QuakeosaurusEntity:145-179; U/DinosaurRoar:19-24 | One scan, store the list |
| CA405 | Limestone search loops a 17x6x17 cube every 20 t per frenzied animal | 1734 reads | L/ShaftosaurusEntity:502-518 | Palette skip |
| CA406 | A blend value synced every tick while changing: needless packets | RUN_BLEND | L/PelicanEelEntity:129 | Sync the boolean |
| CA407 | Each fish and flyer re-implements swim control, wander and clock code: fixes must be repeated | 6+ copies | L/BarreleyeEntity:250-265; L/PelicanEelEntity:319-335; L/WhirlterrorEntity:436-468 | Shared move controls |
| CA408 | Entity data accessors defined from mixins on other mods' classes: id order can clash with other addons | SynchedEntityData in mixin | M/ScornedDinosaurMixin:37; M/CaniacVariantMixin:34 | Only on your own entities |
| CA409 | Static weak maps keyed by entity hold shared state (attachments, records, shockwaves): lost on reload | WeakHashMap | U/IncendinsectAttachments:15-16; U/DinosaurDance:27 | Store on the entity |
| CA410 | Animals can create nuclear explosions from falls or death: base-destroying surprise | fall 73; acid death | L/ShaftosaurusEntity:556-566; L/RaydiateEntity:649-659 | Never for park animals |

## Ten strongest ideas

1. Turn in place when the path is far off the nose (CA92).
2. Screen shake and stomp from distance walked, no animation events needed (CA56).
3. Palette-skip block search for eggs, food and lamps (CA128).
4. Budgeted, resumable station finding with cache and path cap (CA187).
5. Simulated, clearance-checked leaps and target-hitting pounce arcs (CA236, CA237).
6. Telegraphed charge with limited homing, wall-crash stun and horn loss (CA99, CA103).
7. Duel-then-requests taming with a progress bar and saved stages (CA66).
8. Care loop: basking gives healing and regrows a non-lethal harvest (CA193).
9. Procedural pterosaur flight pose, wing sweep and energy glide (CA226, CA219).
10. Three-way chase repath throttle plus stall blacklist (CA165, CA172).

