# Re:Animal AI core: navigation, perching, eggs, water/land, crocodile, seal, hippopotamus, penguin, insect base

Scope: `re-animal/common/src/main/java/it/hurts/shatterbyte/reanimal/common/entity`, every file directly in it plus `crocodile/`, `seal/`, `hippopotamus/`, `penguin/`, `insect/`, `egg/`. All paths below are relative to that `entity` folder (commit 1e06d91).

Files read whole: 34 of 34 (19 direct, 2 crocodile, 2 seal, 2 hippopotamus, 3 penguin, 5 insect, 1 egg). Files not read: none. Also opened for context, outside scope: `client/renderer/ObservedPerch.java`, part of `common/block/CrocodileEggBlock.java`, and caller greps.

Rows: 130. [inf] marks inference.

## Shared Brain structure and AI patterns

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA1 | Each species builds its Brain from one static provider: a sensor list plus a factory that returns fresh activity packages per entity, so behaviour timers are per animal | Activities used: CORE (0), IDLE, PANIC (10), FIGHT (10), PLAY (0), REST (0), SWIM | crocodile/CrocodileAI.java:40-54; seal/SealAI.java:37-50; hippopotamus/HippopotamusAI.java:41-56; penguin/PenguinAI.java:37-49 | Base layout for every species |
| RA2 | Animals only sense what they use: four or five sensors each | NEAREST_LIVING_ENTITIES, HURT_BY, FOOD_TEMPTATIONS, NEAREST_ADULT; croc and hippo add NEAREST_PLAYERS; seal and penguin do not | crocodile/CrocodileAI.java:41-47; seal/SealAI.java:38-43; hippopotamus/HippopotamusAI.java:42-48; penguin/PenguinAI.java:38-43 | Per-species sensor budget |
| RA3 | Panic as an empty activity: a CORE panic behaviour sets IS_PANICKING, and an activity with no behaviours, gated on that memory, simply switches idle and fight off | requirement IS_PANICKING present; zero behaviours | BrainUtil.java:39-41; crocodile/CrocodileAI.java:49-53; hippopotamus/HippopotamusAI.java:49-55 | Cheap way to mute all other AI while fleeing |
| RA4 | Activity priority is re-chosen every server tick from an ordered list; the first one whose memory conditions hold wins | croc/hippo PANIC>FIGHT>IDLE; seal PANIC>(PLAY if ball)>IDLE; penguin PANIC>IDLE | crocodile/CrocodileAI.java:127-129; seal/SealAI.java:138-148; hippopotamus/HippopotamusAI.java:134-145; penguin/PenguinAI.java:140-142 | Simple, debuggable state selection |
| RA5 | When the chosen activity changes, all running behaviours are stopped so no half-finished action carries over | stopAll only on change (seal: activity differs; hippo: REST flag flips) | seal/SealAI.java:146-147; hippopotamus/HippopotamusAI.java:138-139 | Prevents stuck walk targets on state switch |
| RA6 | A predator keeps chasing its current target without line of sight, but needs sight to pick a new one | current ATTACK_TARGET: attackable ignoring LOS; other: full attackable test | BrainUtil.java:32-37 | Stops carnivores dropping prey behind a tree |
| RA7 | Animals get startled by scary entities or by any moving projectile in a box around them | caller-given H and V ranges; projectile counts if delta movement squared > 0; pigeon droppings excluded; first hit only | BrainUtil.java:21-30 | Herd startle from arrows and thrown items |
| RA8 | Food in either hand makes the predator ignore you and drop you as a target | item tags CROCODILE_FOOD, HIPPOPOTAMUS_FOOD; also erases CANT_REACH memory | crocodile/CrocodileAI.java:164-166; crocodile/CrocodileEntity.java:476-483; hippopotamus/HippopotamusAI.java:183-185; hippopotamus/HippopotamusEntity.java:150-155 | Bait-as-pacifier for keepers |
| RA9 | Whoever last hurt the croc or hippo becomes the target at once, every tick while still valid | reads getLastHurtByMob before brain tick | crocodile/CrocodileEntity.java:473-474; hippopotamus/HippopotamusEntity.java:147-148 | Retaliation without a sensor |
| RA10 | Predators skip own species, all Monster mobs, and targets outside the leash home unless already in bite range or grabbed | follow range 16 | crocodile/CrocodileAI.java:156-162; hippopotamus/HippopotamusAI.java:177-181 | Tethered or penned predator cannot chase out |
| RA11 | Player is preferred over other prey: the nearest visible player is tried first, then the closest visible living entity | both limited to follow range squared | crocodile/CrocodileAI.java:145-153; hippopotamus/HippopotamusAI.java:166-174 | Target priority for carnivores |
| RA12 | Animals glance at players now and then | 6 blocks, every 30-60 ticks | crocodile/CrocodileAI.java:80; seal/SealAI.java:100; hippopotamus/HippopotamusAI.java:84; penguin/PenguinAI.java:74 | Cheap awareness feel |
| RA13 | Baby and tempt movement share one weighted pick: follow the food holder, or follow an adult | speed 1.25; stop distance baby 1, adult 2; follow-adult band 3-6 (croc, seal), 4-8 (hippo), 2-4 (penguin); weights 1/1 | crocodile/CrocodileAI.java:83-90; seal/SealAI.java:103-111; hippopotamus/HippopotamusAI.java:86-95; penguin/PenguinAI.java:76-84 | Juvenile following |
| RA14 | Idle filler is a weighted random pick so animals do not all stroll | look-around 150-250 ticks, yaw 30; DoNothing 30-60 ticks | crocodile/CrocodileAI.java:91-108; hippopotamus/HippopotamusAI.java:96-108; penguin/PenguinAI.java:87-103 | Natural idle variety |

## Surface pathfinder (walls, ceilings, seabed)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA15 | Small animals path over floors, walls and ceilings with a custom A* that still returns a vanilla Path, so WALK_TARGET and MoveToTargetSink keep working | node = (block cell, exact position, face side); see How it works A | SurfaceNavigation.java:138-232, 629-693 | Climbing raptor, gecko, insect or cliff pterosaur |
| RA16 | Search size scales with range and stops hard | max closed nodes = ceil(maxPathLength x 16); cells farther than maxPathLength from the mob are skipped | SurfaceNavigation.java:143, 147, 176, 208 | Bounded path budget |
| RA17 | Surface searches never force-load chunks: unloaded blocks read as void air and unloaded cells give no nodes | getChunkNow; private CollisionGetter view; ground height falls back to current y | SurfaceNavigation.java:58-60, 235-247, 425-427, 632-676 | Stops AI from causing sync chunk loads |
| RA18 | Ground pathing is used first; the surface search runs only if the ground path fails or ends on a spot the body cannot rest on | partial ground path kept as last fallback; active surface path to same target is reused | SurfaceNavigation.java:110-136 | Keep vanilla cost for the common case |
| RA19 | Animals will not grip hazard blocks; walls and ceilings need a full face, floors only need a non-empty shape | isBlockDangerous; isFaceFull | SurfaceNavigation.java:457-470 | Climbers avoid cactus, fire, fences as walls |
| RA20 | A climber is held on only where its body touches a support within a small reach; path edges are sampled so it never crosses a gap | GRIP_REACH 0.125 blocks; support checked at every 0.125 step | SurfaceNavigation.java:37, 481-491, 529-556 | No floating mid-edge |
| RA21 | Corners are turned in two legs: outer and inner L corners are tried, then a computed turn point when the body box differs between faces | corner adds an extra node; see How it works A | SurfaceNavigation.java:558-606 | Smooth edge wrap for long bodies |
| RA22 | Entities and the world border also block surface moves | noEntityCollision + noBorderCollision on the swept box | SurfaceNavigation.java:608-619 | Correct behaviour at park borders |
| RA23 | The hitbox used for climbing can be reshaped per face by the animal | on a side face: depth along wall = height, height = width, centred | SurfaceClimber.java:12-14; BodyBounds.java:12-23; SurfaceNavigation.java:621-627 | Flat body against walls |
| RA24 | Speed on surfaces is a fraction of the movement attribute, and facing follows travel only when on the floor | speed = MOVEMENT_SPEED x modifier x multiplier (insect 0.2, aquatic 0.04); step = min(speed, distance) | SurfaceNavigation.java:363-401; insect/InsectSurfaceNavigation.java:18; AquaticSurfaceNavigation.java:17 | Different crawl speed without new attributes |
| RA25 | Path recomputes after block changes are rate limited, and delayed ones run later | at most once per 20 ticks | SurfaceNavigation.java:286-309, 315-316 | Avoids recompute storms near active building |
| RA26 | Stuck detection is vanilla's, with the timeout cleared whenever the next node's cell changes | timeoutTimer reset on new cell | SurfaceNavigation.java:403-406 | Reuse, not rewrite |
| RA27 | The long walk behaviour never times out a climber that is on a surface path | timedOut false while on surface path and WALK_TARGET exists | SurfaceMoveToTargetSink.java:10-28 | Slow creatures finish long walks |
| RA28 | Surface stroll picks a random climbable cell and only starts when a path exists | 10 samples in a cube of radius 4 (starfish, urchin); max length 2 x radius; behaviour duration 1 | SurfaceStroll.java:28-53 | Wander that never starts a failing walk |
| RA29 | A leash yank cancels the surface path for that tick | flag = tickCount of last pull | SurfaceNavigation.java:66-75, 155-156 | Leash/capture rope interplay |

## Water and land switching

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA30 | Sea-floor animals that leave water drop everything and head back | Activity.SWIM entered when not in water; stopAll, erase WALK_TARGET; retry every 20 ticks once path is done; speed x25 (1/0.04) on the way back | ReturnToWater.java:19-53; AquaticSurfaceNavigation.java:63-68 | Stranded aquatic reptiles return to lagoon |
| RA31 | Outside that emergency, their paths may not leave water at all | segment sampled every 0.125 blocks for water | AquaticSurfaceNavigation.java:39-61 | Keep marine animals in the tank |
| RA32 | Wading animals seek water no deeper than their own body | next search 400-800 ticks; radius 8 (32 for birthing hippo); samples radius^2/2; max 8 path tries; water height < limit, no collision, air above, sturdy floor | SeekShallowWater.java:20-64, 110-120 | Hippo-like hadrosaur or spinosaur wading |
| RA33 | The whole path to the shallows is checked so the animal never walks through a deep channel | every node footprint int(width+1) square; deep water or unloaded = reject | SeekShallowWater.java:95-108 | Non-swimmers stay out of moats |
| RA34 | Water path cost is set to 0 only for the one path request, then restored | PathType.WATER malus | SeekShallowWater.java:73-79; hippopotamus/HippopotamusAI.java:280-286 | Per-request cost without changing the species |
| RA35 | Shore animals wander on land but stay near the last water they stood in | water remembered while submerged; forgotten beyond 16 chessboard blocks or if drained; LandRandomPos 10x7 with -inf score farther than 16; new search only after moving 16 | ShoreStroll.java:14-41 | Keeps semi-aquatic species by the paddock pool without POI |
| RA36 | A remembered water block is accepted only if seen or reachable | Manhattan scan 16; clear ray from eyes, else path must reach | ShoreStroll.java:43-65 | Ignore water behind walls |
| RA37 | Penguins alternate land rest and swimming on two countdowns, and their water path cost flips with the mood | land rest 1200-2400 ticks, swim 600-1200; malus 0 when in water or wanting to swim, else default; both timers reset on leaving water | penguin/PenguinEntity.java:82-83, 149-151, 295-309 | Daily-rhythm swim urge without schedule |
| RA38 | The switch behaviour walks to a reachable land or water spot when mood and place disagree | 40 surface samples in follow range (16); retry 20 ticks; duration 400; speed 1.2 | penguin/PenguinAI.java:264-347 | Deliberate shore exit and entry |
| RA39 | Seals switch between land and water on a roll | after 400 ticks since last success, 10% per check; 40 heightmap samples radius 16; no reach test | seal/SealAI.java:592-682; seal/SealAI.java:115 | Cheap habitat alternation (add a reach test) |
| RA40 | Adult penguins swap move control, hitbox and animation the tick they enter or leave water | swim control: max turn 85/10, in-water 0.4, out 1.0; swim height x0.625 | penguin/PenguinEntity.java:112-126, 195-208 | One entity, two locomotion modes |
| RA41 | Swimmers get their own travel: thrust, move, drag, and a hop when pushing a bank | croc and seal thrust speed x0.25, drag 0.9; penguin x0.375, drag 0.9 (0.98 gliding deep); exit hop vy 0.3 | crocodile/CrocodileEntity.java:643-653; seal/SealEntity.java:482-503; penguin/PenguinEntity.java:442-465 | Swim feel and climbing out |
| RA42 | Seal hops at a bank only when its path actually leads out of the water | target above and not water | seal/SealEntity.java:486-487, 499-500 | No wall-bunny-hopping under water |
| RA43 | Gliding penguin floats to the surface | when no input: vy += (min(fluidHeight, width) - width/2) x 0.02 | penguin/PenguinEntity.java:446-456 | Buoyant idle for swimmers |
| RA44 | Hippo cannot swim: it walks the bottom and ignores input while off the ground in water | input zeroed unless onGround; max air 6000 ticks | hippopotamus/HippopotamusEntity.java:99-107 | Bottom-walking heavy animal |
| RA45 | Hippo goes up for air as a separate activity that overrides everything, and stays until full | enter below 1/3 air (2000); leave at full; erases target/walk memories; 64 samples radius 32 on OCEAN_FLOOR with dry head height, multi-target path, speed 1.5, re-search 40 ticks; stands still once head is out | hippopotamus/HippopotamusAI.java:113-150, 209-302 | Air-breathing marine reptiles; needs-driven override |
| RA46 | Panicking swimmers flee to water, land animals to land | seal on land: scan 16x4x16 for reachable surface water, else away from attacker (16,4); in water: 10 samples away from attacker | seal/SealAI.java:165-196; hippopotamus/HippopotamusAI.java:187-201; crocodile/CrocodileAI.java:65-66 | Flee into the lagoon |

## Crocodile: ambush, bask, attack, grab, eggs

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA47 | Croc lurks just under the surface facing the bank, motionless | start check 200 ticks, lasts 600-1200, cooldown 200-400; hover at surface - 0.75 x height; vy = clamp(gap x 0.2, +-0.4 x speed); weight 2 of 5 | crocodile/CrocodileAI.java:250-325 | Spinosaur or Deinosuchus ambush |
| RA48 | Shore spot finder: surface water the body fits, with standable ground 1-3 blocks away | scan follow range x 4 y; 4 directions; basking also needs sky above | crocodile/CrocodileAI.java:206-245 | Water-edge point selection |
| RA49 | Croc hauls out to sunbathe on fine days, then returns to the water | day, no rain; lasts 1200-1800; cooldown 1200-2400; horizontal motion zeroed; sets walk back to water on normal stop | crocodile/CrocodileAI.java:327-397; crocodile/CrocodileEntity.java:621-627 | Basking behaviour for reptiles |
| RA50 | How far the croc will attack depends on what it is doing | baby: any; basking: 3 blocks; in water vs dry target: 6 blocks and water within 2 of the target; else follow range | crocodile/CrocodileAI.java:168-187 | Situational aggression radius |
| RA51 | Bite hits only what the snout can reach: a segment in front of the head, thickened, tested against the target box, with line of sight | adult 10/16 to 24.5/16 forward at 4/16 high, radius 4/16; baby 5/16-7/16, radius 2/16; scaled; pitched with swim angle | crocodile/CrocodileEntity.java:88-97, 228-246 | Honest jaw hitbox from model units |
| RA52 | Croc turns onto the target before biting | 10 degrees per tick | crocodile/CrocodileEntity.java:85, 248-262; crocodile/CrocodileAI.java:440-445 | No side-facing bites |
| RA53 | Short dash lunge at prey it is already facing | 10 ticks at 0.45 water / 0.28 land; reach = speed x 10 + jaw reach; needs distance >= 2, yaw error <= 10, LOS, grounded or in water; cooldown 80-159 ticks; ends on wall hit | crocodile/CrocodileEntity.java:295-330, 519-520, 635-641 | Charge or lunge for predators |
| RA54 | Damage lands on a set tick of the bite, not at its start | bite 20 ticks, hit tick 9 (1 if dashing); spin 32 ticks, hit 18, damage x2 (20); cooldown 20 | crocodile/CrocodileAI.java:56-58, 628-673; crocodile/CrocodileEntity.java:656-668 | Animation-synced hits |
| RA55 | Half of bites on small enough prey become a grab, and the croc drags it to deep water | 50% on hit; target width <= croc width, not riding; deep water = 2 blocks within 8x4x8 that fits and is reachable; drag speed 1.4; releases if no water | crocodile/CrocodileAI.java:189-204, 414-434, 658-664; crocodile/CrocodileEntity.java:345-381 | Grab-and-drag signature attack |
| RA56 | Once both are under water it death-rolls | spin attack while prey is passenger and both in water | crocodile/CrocodileAI.java:620-636 | Phase two of a grab |
| RA57 | Held prey is carried in the jaws and never pushed inside blocks | attach 4/16 up, 23/16 forward, rotated by swim pitch; y lifted to top of block at mouth | crocodile/CrocodileEntity.java:414-436 | Mouth-carry without suffocation |
| RA58 | Grab ends cleanly: passenger removal clears the synced reference; death of either releases | synced GRABBED_PREY entity reference; also NBT grabbed_prey | crocodile/CrocodileEntity.java:383-392, 522-525, 546, 554 | Safe capture state |
| RA59 | Baby crocodile has its own box and does 20% damage | 0.5 x 0.34; ADD_MULTIPLIED_TOTAL -0.8 transient modifier set at age boundary | crocodile/CrocodileEntity.java:93, 99-100, 161-176 | Juvenile scaling |
| RA60 | Panic depends on age: babies flee any harm, adults only environmental harm | PANIC_CAUSES vs PANIC_ENVIRONMENTAL_CAUSES; speed 2.5 | crocodile/CrocodileAI.java:65-66 | Adults fight, young flee |
| RA61 | Stroll on land runs for a bounded burst then rests | run 50-100 ticks, rest 100-200; LandRandomPos 10x7 | crocodile/CrocodileAI.java:534-605 | Burst-and-rest gait |
| RA62 | Head and look control freeze during ambush, bask, attack and dash; body yaw is locked to entity yaw when attacking | head turn speed 5, max head pitch 5 | crocodile/CrocodileEntity.java:143-155, 178-186, 264-270 | Stops neck fighting the clip |
| RA63 | Swim pitch is eased from velocity and the move control keeps it between ticks | clamp +-35 degrees, scaled by speed/move speed, lerp 0.15; frozen while attacking | crocodile/CrocodileEntity.java:130-142, 496-506 | Body tilt in water |
| RA64 | Base stats | HP 20, speed 0.2, follow 16, step 1.1, attack 10, tempt 10 | crocodile/CrocodileEntity.java:731-739 | Tuning reference |
| RA65 | Breeding gives the mother an egg state, not a baby | synced HAS_EGG; XP and cooldown given; gravid animals cannot mate | crocodile/CrocodileEntity.java:587-612 | Egg-laying reptile loop |
| RA66 | Gravid female picks a dry nest spot and walks to it | 40 heightmap samples in 17x17; multi-target path; sand or overworld substrate with dry air; re-search 200 ticks; behaviour aborts if walk target is replaced | crocodile/CrocodileAI.java:468-532; crocodile/CrocodileEntity.java:770-797 | Nest-site search in one path call |
| RA67 | Eggs are placed as a block holding a clutch | 1-4 eggs; TURTLE_LAY_EGG sound; BLOCK_PLACE game event | crocodile/CrocodileEntity.java:754-768, 799-808 | Clutch block |
| RA68 | (context, block outside this scope) Eggs crack in stages at dawn and can be trampled | stages 0-2 on random tick at day time 22300-23000 or 1/500; step 1/100, fall 1/3 to break one egg | ../block/CrocodileEggBlock.java:54-135 | Nest defence gameplay |

## Seal: rest, young, play, hunting

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA69 | Seal lies down, rests, gets up as a 4-state machine on a synced int | 1/600 per check when still on land; down 14 ticks, lie 400-800, up 14, cooldown 200-400 | seal/SealAI.java:342-405; seal/SealEntity.java:637-689 | Rest/sleep state with clip transitions |
| RA70 | Rest is interrupted by panic, temptation, water or a leash yank, always through the get-up clip | abort to GETTING_UP; panic start force-finishes | seal/SealAI.java:368-376, 199-205; seal/SealEntity.java:629-635 | Interruptible rest |
| RA71 | Hitbox changes with the pose on both sides | refreshDimensions on synced LAY_STATE; seal height x1.33, hippo x0.72 while lying | seal/SealEntity.java:164-175; hippopotamus/HippopotamusEntity.java:82-97 | Sleeping dinosaurs shrink hitbox |
| RA72 | Body and head stay frozen while lying | custom BodyRotationControl; head yaw = body yaw | seal/SealEntity.java:235-244, 597-608; hippopotamus/HippopotamusEntity.java:168-174, 344-355 | No head twitch in sleep clips |
| RA73 | A player within 3 blocks makes a resting seal slap its belly | client-side animation pick only | seal/SealEntity.java:531-536 | Free reactive idle, no network |
| RA74 | Swimming seals do barrel rolls and backstrokes | cooldown 160-320; roll 40 ticks 360 degrees; backstroke 100 ticks, 20-tick ease to 180 and back; needs eye under water, moving, water below; cancelled by hurt/panic | seal/SealEntity.java:255-296 | Playful swim flourish |
| RA75 | Swimmers bank into turns and tilt into dives, computed on the client | bank = clamp(yaw delta x 3, +-20), eased 0.2; pitch +-35 (12 at surface), eased 0.15 | seal/SealEntity.java:222-233, 340-347 | Pure client polish |
| RA76 | Seal pups climb onto a swimming adult's back | checked every 20 ticks, adult within 4, mounts when boxes within 0.25; follow speed 1.25 | seal/SealAI.java:52-79; seal/SealEntity.java:309-320 | Young carried by parent |
| RA77 | Pup gets off 1-5 s after the parent leaves water, or at once if either is hurt | 20-100 ticks; pup immobile and yaw-locked while riding | seal/SealEntity.java:327-375 | Dismount rules |
| RA78 | Seals run from a polar bear nearby | checked every 20 ticks, box 12x6x12, no sight test | seal/SealEntity.java:183-184, 462-474 | Predator-species fear (use a sensor or tag instead) |
| RA79 | Any hit sets panic and switches activity in the same tick | IS_PANICKING memory set in hurtServer | seal/SealEntity.java:450-460; penguin/PenguinEntity.java:549-564 | Instant reaction |
| RA80 | Seals eat floating fish items or hunt live fish | items in water within 16 preferred; take reach 1.5; fish reach 2, attack every 20 ticks | seal/SealAI.java:684-855 | Feeding by throwing food in the pool |
| RA81 | Tame seals play ball; on land they nose the ball back toward water | kick horizontal 0.85 + up 0.3 within 1.5 blocks, every 25 ticks; water re-search 40 ticks; behaviour 1200 | seal/SealAI.java:209-323; seal/SealEntity.java:183-188 | Enrichment toy (BallPlay class is outside this scope) |
| RA82 | Taming and care | 1 in 3 per food item, events 6/7 for hearts; owner feeding heals 2 | seal/SealEntity.java:383-422 | Keeper bonding |
| RA83 | Base stats and spawn | HP 20, speed 0.2, follow 16, step 1.1, attack 4; spawns on sturdy top face with no fluid | seal/SealEntity.java:549-563 | Tuning reference |

## Hippopotamus: territorial fight, rest, pregnancy

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA84 | Adults attack on sight; babies never attack or deal damage | HP 60, speed 0.2, follow 16, attack 10, knockback resist 0.85, step 1.1; hit tick 11 of 12, cooldown 20 | hippopotamus/HippopotamusAI.java:58-60, 156-181, 449-512; hippopotamus/HippopotamusEntity.java:263-265, 313-322 | Territorial heavy herbivore |
| RA85 | Arrows and other arrow-type projectiles do nothing | immune when direct entity is AbstractArrow and damage is projectile (tridents included [inf]) | hippopotamus/HippopotamusEntity.java:218-226 | Armoured-hide trait |
| RA86 | Long chase walks are allowed longer before giving up | MoveToTargetSink 600-800 ticks | hippopotamus/HippopotamusAI.java:71 | Big animals on long routes |
| RA87 | Hippo breeds by pregnancy: no baby at mating, the mother later walks to shallow water and gives birth there | IS_PREGNANT memory; search radius 32; deadline 400 ticks then births wherever it is; cannot fall in love or lie down while pregnant | hippopotamus/HippopotamusEntity.java:246-256, 374-375; hippopotamus/HippopotamusAI.java:304-363 | Live-bearing species with a birth site |
| RA88 | Lie-down behaviour adds love, pregnancy and combat to the abort list | down 15, lie 200-400, up 15, cooldown 200-400 | hippopotamus/HippopotamusEntity.java:66-69, 365-399; hippopotamus/HippopotamusAI.java:382-447 | Rest rules for guarded states |
| RA89 | Each attack shows one of two clips | client picks at random when ATTACKING turns true | hippopotamus/HippopotamusEntity.java:58-61, 297-311 | Attack variety (sync the index instead) |

## Penguin: dive, belly slide, eggs, hunting

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA90 | Walking toward water, an adult penguin leaps in head first | next path node is water; jump + 0.35 horizontal; brain paused while DIVING; body yaw/pitch follow velocity; ends in water, on ground or mounted | penguin/PenguinEntity.java:232-246, 327-349 | Dive entry for seabirds or marine reptiles |
| RA91 | On long straight ice or snow walks it flops and slides | target on same Y and >= 3 blocks past stop; whole route checked every half width with slide box; speed 0.28, decel 0.02, cooldown 100; brain paused | penguin/PenguinEntity.java:351-431, 466-480 | Species locomotion shortcut verified before start |
| RA92 | Slide ends smoothly at the target | speed = max(min(0.28, sqrt(2 x 0.02 x remaining)), speed - 0.02), capped at remaining | penguin/PenguinEntity.java:467-480 | Braking curve without overshoot |
| RA93 | Sliding sprays block particles to both sides | client only; 2 tries per side per tick with chance speed/0.28; block under the nose (snow layer or below) | penguin/PenguinEntity.java:258-289 | Footfall/skid dust from the real block |
| RA94 | Penguins lay a throwable egg item on a timer while standing on land, no mate needed | 6000-11999 ticks; adults on ground out of water; NBT eggTime | penguin/PenguinEntity.java:92, 543, 599-618; EggLayingBird.java:3-10 | Feather-bird egg income; timer pauses when conditions fail |
| RA95 | Thrown eggs sometimes hatch | 1/8 hatch, then 1/32 of those gives 4; 8 item particles via entity event 3; hit does 0 damage | egg/ThrowableEggEntity.java:27-77; penguin/PenguinEggEntity.java:11-24 | Reusable egg projectile base |
| RA96 | Penguins pick up and eat dropped fish one at a time, else chase live fish | range 16; item reach 1.5; 20 ticks per bite; hunt cooldown 400-800 (applies to live fish only); duration 400 | penguin/PenguinAI.java:144-261 | Hand-feeding by dropping food |
| RA97 | Only babies use the float-to-surface swim goal | Swim 0.8 gated on isBaby; canFloat true for babies | penguin/PenguinEntity.java:119-123; penguin/PenguinAI.java:56-61 | Young bob, adults dive |
| RA98 | Base stats | HP 8, speed 0.175, follow 16, attack 4; hitbox adult sliding half height, baby 0.25x0.5 (sliding 0.35) | penguin/PenguinEntity.java:73-74, 178-193, 624-631 | Tuning reference |

## Flying insects: flight, rain shelter, landing

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA99 | Smooth insect flight with acceleration and drag | accel = speed x 0.02; top speed = accel / (1 - 0.91); steering change capped at top speed, or at accel for the hurt window | insect/FlyingInsectEntity.java:37-38, 61-95 | Small flyer steering (pterosaur chicks, bugs) |
| RA100 | Rain drives insects under cover: brain tasks stop, they drop to surfaces and crawl to a dry spot | on exposure change: clear memories, gravity on; every 20 ticks path to nearest dry point else crawl | insect/FlyingInsectEntity.java:184-235, 412-422 | Weather shelter for small fauna |
| RA101 | While still dry in rain, flight paths refuse wet air | node evaluator drops precipitated nodes; path aborts and sets CANT_REACH if the next leg gets wet | insect/InsectNavigation.java:16-72; insect/FlyingInsectEntity.java:147-180; insect/InsectSurfaceNavigation.java:26-29 | Weather-aware pathing |
| RA102 | Rain spots score as unwalkable for random wandering | -infinity walk value | insect/FlyingInsectEntity.java:164-167 | Cheap shelter bias |
| RA103 | Insects land on flower tops, walls or ceilings with one candidate per kind, then pick one | radius 6; max 3 candidates; fail delay 100-199; approach limit 200; rest duration 400-600 | insect/RestOnSurface.java:16-95 | Perch variety (ground, trunk, ceiling) |
| RA104 | While landed it crawls a little now and then | every 40 idle ticks; radius 2 shuffled targets | insect/RestOnSurface.java:96-113; insect/InsectSurfaceNavigation.java:38-54 | Living idle on surfaces |
| RA105 | Takeoff pushes off the surface, then landing is locked out | move one body width along face; 100-199 ticks | insect/FlyingInsectEntity.java:360-399, 424-431 | No instant re-landing |
| RA106 | Body rotation eases onto the surface on the client | 10-tick blend; quaternion slerp 0.25; yaw follows crawl direction | insect/FlyingInsectEntity.java:285-321 | Clean wall alignment |
| RA107 | Falling insects and grounded-rest rules | downward speed x0.6 each tick with gravity on; no push while resting; observed perch host never pushes | insect/FlyingInsectEntity.java:278-283, 468-483 | Feather-fall for small flyers |
| RA108 | Insects panic unless sheltering | speed 2.5, vertical 0 | insect/InsectPanic.java:6-14 | Guarded panic |

## Perching on mobs and players

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA109 | Birds, butterflies and dragonflies land on larger calm mobs and players | search 8x6x8; random candidate; approach limit 400; stay 400-799; cooldown 200-399 | PerchOnMob.java:14-97; PerchingAnimalEntity.java:229, 241-243 | Oxpecker or small pterosaur riding sauropods |
| RA110 | Host must be calm: any sharp movement, fight, fire, water or hit shakes the rider off | speed > 0.3 h or 0.2 v; body/head turn > 35/tick; pitch > 45 (walkers); sprint, sleep, glide, swing, target set | PerchingAnimalEntity.java:151-158, 245-256 | Disturbance rules for symbiosis |
| RA111 | The rider is not a passenger: it is re-positioned every tick from a host-relative offset and normal | offset from top of host box, rotated by body yaw; travel zeroed; not pushable | PerchingAnimalEntity.java:164-184, 291-306, 353-369 | Attach without blocking riding or saddles |
| RA112 | A nearby client measures where the model's surface really is and reports it; the server validates | see How it works B; re-check 20 ticks; reply deadline 100; nearest tracking player | PerchObservation.java:14-88; PerchReport.java:13-44; (client) ../../client/renderer/ObservedPerch.java:97-171 | Exact attach points on animated models without server model data |
| RA113 | Server trusts nothing: finite unit normal, tilt limit, inside host bounds, free of blocks and other riders; packet must match host id, seed and chosen observer | normal.y >= cos 45 for walkers | PerchingAnimalEntity.java:186-221; PerchReport.java:25-28; PerchObservation.java:73-75 | Pattern for any client-measured value |
| RA114 | Takeoff hops sideways to open ground | 6 blocks at +-90 degrees, motion-blocking heightmap | PerchingAnimalEntity.java:309-332 | Clean departure |
| RA115 | Perch state survives reload, and old riding-based saves are converted | NBT perch_seed, perch_host, perch_ticks, perch_offset, perch_normal | PerchingAnimalEntity.java:265-275, 371-403 | Save-format migration pattern |

## Grazing

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA116 | Water animals graze blocks in a food tag, with chewing particles and sound, then eat the block | search every 20 ticks in follow range; chew 60-100; particles+hit sound every 4; destroy only with mobGriefing; cooldown 200-400 after success, 20 after abort | EatBlockOnSurface.java:29-31, 60-173 | Browsing herbivores eating plant blocks |
| RA117 | Grazing yields to fight, panic, temptation and breeding | memory gates; only in IDLE and in water; callback refreshes activity | EatBlockOnSurface.java:46-58, 106-117; SurfaceGrazer.java:3-11 | Priority gating |

## Animation triggering (GeckoLib 5)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA118 | Croc layers animation: base locomotion, an always-on additive pose, an additive jaw, an additive spin | 4 controllers: main(5), pose(5, additive), mouth(0, or 3 while holding), spin(0) | crocodile/CrocodileEntity.java:675-729 | Jaw/hold/roll layered over walk and swim without extra clips per combination |
| RA119 | One-shot bite and spin are server triggers; continuous states are picked from synced booleans | triggerAnim bite/baby_bite/spin; ATTACKING, AMBUSHING, BASKING, DASHING, SPINNING | crocodile/CrocodileEntity.java:81-108, 272-293 | Trigger for events, sync for states |
| RA120 | Holding prey uses a hold-on-last-frame clip; bite is allowed to finish, then the jaw controller resets | thenPlayAndHold; PLAY_ONCE | crocodile/CrocodileEntity.java:70, 680-697 | Clamp pose |
| RA121 | Sound and particle keyframes drive effects | auto sound keyframe handler; particle keyframe sets a render-state flag | seal/SealEntity.java:61, 510-515 | Belly-slap style impact synced to clip |
| RA122 | Baby and adult use separate clip names chosen in one predicate | animation.<name>_baby.* | seal/SealEntity.java:517-547; hippopotamus/HippopotamusEntity.java:278-295; penguin/PenguinEntity.java:576-592 | Juvenile clip set |
| RA123 | Walk/swim clips run while moving only vertically | calculateEntityAnimation(useY) in water or resting | penguin/PenguinEntity.java:490-493; insect/FlyingInsectEntity.java:269-272 | Vertical swimmers animate |

## Sync, save data, items and structure

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| RA124 | Synced data is small and typed | croc: 6 booleans + 1 entity ref; seal: LAY_STATE int, SWIM_ROLL float; hippo: ATTACKING, LAY_STATE; penguin: SLIDING, DIVING, GLIDING; insect: RESTING_FACE (-1 none) | crocodile/CrocodileEntity.java:102-108; seal/SealEntity.java:80-81; hippopotamus/HippopotamusEntity.java:63-64; penguin/PenguinEntity.java:69-71; insect/FlyingInsectEntity.java:33 | One flag per visible state |
| RA125 | Saved NBT keys | hasEgg, grabbed_prey; LayState, LayTime, LayCooldown; eggTime, landRestTicks, swimTicks; RestingFace; reads use getXOr defaults | crocodile/CrocodileEntity.java:541-555; seal/SealEntity.java:573-595; hippopotamus/HippopotamusEntity.java:324-342; penguin/PenguinEntity.java:530-546; insect/FlyingInsectEntity.java:495-507 | Tolerant loading |
| RA126 | State enums use a continuous by-id lookup that falls back to the first value | ByIdMap ZERO | seal/SealEntity.java:670-689 | Safe against bad saves |
| RA127 | Bucketed animals keep variant, age and age lock | component BUCKET_ENTITY_DATA keys variant, Age, AgeLocked | AnimalBucketData.java:15-44 | Capture-jar data carry (used by jellyfish, starfish, urchin) |
| RA128 | Capabilities are tiny interfaces shared across species | VariantAnimal, SurfaceClimber, SurfaceGrazer, EggLayingBird (also read by a Jade tooltip plugin) | VariantAnimal.java:3-7; SurfaceClimber.java:7-15; SurfaceGrazer.java:3-11; EggLayingBird.java:3-10 | Composition over deep class trees |
| RA129 | Loader-specific hooks are injected into common code as a function | tracking-player lookup set by Fabric and NeoForge entry points | PerchObservation.java:15, 31-33 | Multiloader seam |
| RA130 | Foods and grazing targets are data tags | *_food item tags; STARFISH_FOOD, SEA_URCHIN_FOOD block tags; penguin spawn block tag | crocodile/CrocodileEntity.java:562-565; penguin/PenguinEntity.java:620-622; EatBlockOnSurface.java:72 | Pack-tunable diets |

## How it works

### A. Surface A* (SurfaceNavigation)
1. A node is a triple: block cell, the exact body position in that cell, and the face it clings to. A cell yields up to 6 nodes, one per face.
2. A face qualifies if the neighbour block on that side is a valid support (loaded, passes the species filter, not dangerous; full face for walls/ceilings; any collision shape for floors), the body box placed flush against it collides with nothing, support is within 0.125 of the box, and the cell is occupiable (dry for land climbers, water or dry for aquatic).
3. Position: floor = cell centre x/z at ground height; other faces = cell centre pushed toward the face by (0.5 - half body extent on that axis), minus half height.
4. Start: connect the mob's real position to every node in the surrounding 3x3x3.
5. Priority = accumulated distance + straight distance to the closest target centre. Searches for "any place matching a test" (dry, in water) use no bias, so they are Dijkstra and find the nearest.
6. Neighbours of a node: the same cell, the 4 cells sideways to its face, each of those shifted once more toward the face (wraps over outer edges), and along the face axis only if the animal may climb unsupported or can drop through a passable block below. Cells beyond maxPathLength from the mob are skipped. Node lists are computed once per cell per search and cached.
7. Edge test: if the two faces are on different axes, try to build a corner (change one axis first; if that fails the mirrored L; if body boxes differ per face, a turn point offset by the box difference). Otherwise the straight swept box must be clear and every 0.125 step must touch some support. Cost = leg lengths.
8. Stop on goal (within Manhattan reachRange of a target, or the predicate), on empty queue, or after ceil(maxPathLength x 16) closed nodes. No partial path is returned.
9. Following: advance past nodes closer than the vanilla minimum-speed distance; change clung face only when the new face is clear at the current spot; each tick move min(speed, remaining) toward the node, keeping the old face if the new one would lose grip; stop if the support vanished or the move is not connected.

### B. Client-measured perch point
1. Server behaviour picks a host, rolls a random seed, syncs observed-host id, and picks the tracking player nearest the host who also tracks the bird.
2. That client only: captures the host's rendered model as oriented boxes and the bird's own seated model; derives the foot footprint.
3. Site choice (deterministic from the seed): candidate yaws = one random yaw plus it snapped to 90 degrees and the 3 other quarter turns; for each upward face (tilt <= 45; any face for clingers) lay a grid with cell about one bird width, skip occupied or blocked points, require the whole bird volume to fit; keep a random one (walkers) or the nearest (clingers and already perched).
4. Client sends animal id, host id, seed, result (AVAILABLE/BLOCKED/UNREADABLE), offset (host-yaw-local, from host feet) and normal. It resends only on change, or when the surface moved more than half the foot span.
5. Server converts the offset to "from top of host box", stores it in synced data, and from then positions the bird itself; other clients place the visual with their own model.
6. No reply in 100 ticks or UNREADABLE: that player is excluded and the next nearest asked. BLOCKED: abandon.

### C. Lie-down state machine
STANDING -> LAYING_DOWN (fixed transition timer) -> LAYING (random duration) -> GETTING_UP (same fixed timer) -> STANDING + cooldown. Abort conditions only redirect the first two states into GETTING_UP. If the behaviour is stopped from outside, it jumps straight to STANDING. Cooldown is counted by a separate always-running CORE behaviour, so it ticks in every activity.

### D. Timed attack
Behaviour start: count = 0, set synced flag, trigger clip. Each tick count++; at the hit tick re-test reach and apply damage once. Ends at clip length; stop() clears the flag and writes ATTACK_COOLING_DOWN with a 20-tick expiry. Start is refused while that memory exists.

### E. Penguin slide
Start test (every tick when not already sliding): off cooldown, on ground, dry, not hurt/leashed/riding; walk target on the same block height; distance minus stop distance >= 3; full box clear at the end; then step every half width along the route checking ice/snow underfoot and the low box. Run: brain not ticked; speed follows min(0.28, sqrt(2 a d)) with a = 0.02; abort on lost ground, water, wall, hurt, non-slide surface.

## Faults not to copy

| Fault | In-game symptom | Where |
|---|---|---|
| Graze search walks the whole follow-range cube (about 33^3 = 36k blocks at range 16) every 20 ticks and runs a surface A* per matching block until one works; no loaded check, no attempt cap | Server tick spikes near many grazers, worst when food is unreachable | EatBlockOnSurface.java:67-91 |
| Water/shore searches call createPath once per candidate with no cap (croc deep water, shore finder, seal water) | Lag spike when a pool is visible but not reachable | crocodile/CrocodileAI.java:190-245; seal/SealAI.java:150-163 |
| Behaviours built without a duration get vanilla's default 60 ticks [inf from vanilla], so 50-100 tick land strolls are cut at 60, seal fish hunting restarts every 3 s, and seal walk-to-target stops and restarts | Jerky walking, hunts that reset | crocodile/CrocodileAI.java:545; seal/SealAI.java:411, 483, 599, 694 |
| Seal environment target is chosen without a reach test and blocks hunting, swimming and strolling until reached or re-rolled after 400+ ticks; WALK_TARGET rewritten every tick while pursuing | Seal stands pushing at a wall about 20 s | seal/SealAI.java:437-461, 622-676 |
| Seal eats a whole dropped stack in one action (penguin correctly takes one) | 64 fish vanish at once | seal/SealAI.java:822-825 |
| Polar-bear panic does not pass the bear as the threat | Seal may flee toward the bear | seal/SealEntity.java:466-470; seal/SealAI.java:172-185 |
| Gravid croc lays on the first valid dry block it stands on, even without walking to the chosen nest | Nest search mostly irrelevant; eggs right where mating happened | crocodile/CrocodileEntity.java:754-768 |
| Grabbed players are ordinary passengers; no code here or in mixins blocks sneak dismount [inf] | Player presses sneak and leaves the death roll | crocodile/CrocodileEntity.java:350-374 |
| Attack variant picked on the client and the synced ATTACKING flag written from the animation predicate | Players see different attack clips; a client can miss an attack | hippopotamus/HippopotamusEntity.java:297-311 |
| Seal swim roll synced as a float that changes every tick | Entity-data packet per seal per tick during rolls; should sync type and start tick | seal/SealEntity.java:271-295 |
| Behaviour cooldown fields live in behaviour objects, not memories or NBT | Cooldowns reset on reload | crocodile/CrocodileAI.java:252, 329; SeekShallowWater.java:25 |
| Mother's birth calls getBreedOffspring(self, self); father is not stored | No inheritance possible from two parents | hippopotamus/HippopotamusAI.java:349 |
| Birth deadline ignores failure to path | Calf born on dry land or far from water | hippopotamus/HippopotamusAI.java:325-362 |
| Entity box queries and nearest-player lookups inside per-tick or per-frame paths (getPerchedAnimals via canPerch each approach tick, getNearestPlayer in the animation predicate) | Extra cost with many animals | PerchingAnimalEntity.java:139-145; seal/SealEntity.java:532 |
| Packet enum decoded by raw array index | A bad packet throws instead of being rejected | PerchReport.java:40-42 |
| Clip names with a typo ("spinn") and near-duplicate lie-down, stroll and attack behaviours copied per species | Maintenance drift | crocodile/CrocodileEntity.java:74; seal/SealAI.java:325-546; hippopotamus/HippopotamusAI.java:365-447 |

## The ten strongest ideas of this scope

1. RA51: Jaw hitbox as a thickened segment in model units plus line of sight.
2. RA54: Damage on a fixed tick of the clip with synced flag and cooldown memory.
3. RA118: Additive GeckoLib layers (pose, jaw/hold, roll) over one locomotion controller.
4. RA55: Grab, drag to deep water, death roll, with a suffocation-safe mouth carry.
5. RA45: Needs-driven override activity (breathe air) that stops everything and restores after.
6. RA35: ShoreStroll: remember last water and leash land wandering to it, no POI needed.
7. RA32: Shallow-water seeking that checks the whole path and sets water cost only for that request.
8. RA17: Pathfinding through a loaded-chunks-only collision view with a hard node budget.
9. RA112: Client-measured attach points on the real model, strictly validated on the server.
10. RA69: Four-state rest machine with transition clips, safe aborts and pose-sized hitbox.
