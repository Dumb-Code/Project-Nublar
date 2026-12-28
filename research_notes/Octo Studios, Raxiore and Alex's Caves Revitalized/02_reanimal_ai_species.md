# 02. Re:Animal: species AI and behaviour (15 species)

**Source root:** `/home/user/octo-studios/re-animal/`. In the tables, `E/` means `common/src/main/java/it/hurts/shatterbyte/reanimal/common/entity/`, and `R/` means `common/src/main/java/it/hurts/shatterbyte/reanimal/`.

**Scope:** ostrich, giraffe, vulture, pigeon, toucan, red panda, hedgehog, meerkat, kiwi, capybara, butterfly, dragonfly, jellyfish, starfish, sea urchin.

**Files read:** all 40 Java files of the 15 species folders, whole (import, package and blank lines stripped for reading; line numbers are the real ones). **Files not read in scope: none.**

**Read only as far as needed (catalogued by another agent):** `BrainUtil`, `EggLayingBird`, `VariantAnimal`, `PerchingAnimalEntity`, `PerchOnMob`, `PerchObservation`, `PerchReport`, `EatBlockOnSurface`, `ReturnToWater`, `ThrowableEggEntity`, `InsectPanic`, `RestOnSurface`, parts of `FlyingInsectEntity`, `OstrichEggBlock`, `ReAnimalSensorTypes`, the ostrich renderer lines for neck blend. `SurfaceNavigation`, `SurfaceStroll`, `SeekShallowWater`, `BodyBounds`, `AnimalBucketData` were **not** read; rows that touch them state only what the calling species code shows. Animation JSON files were read for clip names, lengths and loop flags only.

Marks: **[inf]** = inference, not shown by the code. **poor fit** = little use for a dinosaur park.

## A. Shared Brain set-up used by these species

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB1 | Land animals run on a static `Brain.Provider` per species: fixed sensor list, then a lambda that builds fresh activity and behaviour objects per entity (so behaviour fields are per animal) | Sensors in most species: nearest living, hurt-by, food temptations, nearest adult | `E/ostrich/OstrichAI.java:20-32` | Good template; matches SmartBrainLib per-species brain |
| RB2 | The activity is re-picked every AI tick from an ordered priority list, so state changes take effect the same tick | e.g. PANIC, then IDLE; some species swap the second entry by a flag (WORK, DIG, AVOID) | `E/ostrich/OstrichAI.java:93-95`, `E/giraffe/GiraffeAI.java:112-114` | Simple and predictable director for dino activities |
| RB3 | An **empty activity** is used to freeze idle behaviour while something outside the brain drives the animal (grazing, digging, fleeing, eating) | `ActivityData.create(X, 0, empty)` for WORK, DIG, AVOID | `E/giraffe/GiraffeAI.java:46`, `E/hedgehog/HedgehogAI.java:49`, `E/pigeon/PigeonAI.java:37`, `E/starfish/StarfishAI.java:55` | Lightweight "busy" lock for feeding or sleeping dinos |
| RB4 | A hit sets `IS_PANICKING` and re-picks the activity at once, so flight starts without waiting for a sensor | Set after any damage that landed; bypasses the panic damage tag [inf] | `E/ostrich/OstrichEntity.java:411-426`, `E/kiwi/KiwiEntity.java:232-243` | Instant reaction; keep the damage-tag filter |
| RB5 | Panic-only activity with no behaviours, gated on the panic memory; the running panic behaviour sits in CORE | `BrainUtil.panicActivity()` | `E/BrainUtil.java:39-41` | Keeps flee movement while idle behaviours stop |
| RB6 | Idle layout shared by most species: glance at player, breed, follow food or parent (one of), random look, then a weighted stroll / walk-to-look-target / wait choice | Look player 6 blocks (8 vulture) for 30-60 t; look-around every 150-250 t, 30 deg; wait 30-60 t | `E/meerkat/MeerkatAI.java:49-78` | Baseline idle for passive dinos |
| RB7 | Parent following and temptation: babies stop 1 block from the tempting player, adults 2 | Speed 1.25 both; adult-follow distance band per species: toucan/pigeon/kiwi/insects/urchin/starfish 2-4, hedgehog 2-5, meerkat/red panda/capybara 3-6, ostrich 4-9, giraffe 5-10 | `E/ostrich/OstrichAI.java:58-59`, `E/giraffe/GiraffeAI.java:77-78` | Scale follow band with body size |
| RB8 | Core behaviours: swim at 0.8 jump chance, look sink 45/90 deg, move sink, two cooldown counters | Capybara move sink time-out 600-800 t | `E/capybara/CapybaraAI.java:67-79` | Standard core set |

## B. Ostrich: riding, sitting, kick, courtship, egg

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB9 | Tame by feeding: each food has a 1 in 3 chance, hearts or smoke | Entity events 7 / 6; food tag `OSTRICH_FOOD`; owner food heals 2 | `E/ostrich/OstrichEntity.java:188-219` | Poor fit for taming (post-M4) but the heal-by-food rule is reusable |
| RB10 | Saddle a tamed adult; the saddle drops on death and riders are ejected | Synced bool `saddled`; NBT `saddled` | `E/ostrich/OstrichEntity.java:224-236`, `:472-484` | Mount system reference |
| RB11 | Riding: mount steers, strafe halved, backing up at quarter speed, boosted speed | strafe x0.5, back x0.25, speed = 0.2 x 1.5 | `E/ostrich/OstrichEntity.java:310-349` | Gallimimus-style mount numbers |
| RB12 | Charged jump leaps mostly forward | power = bar/100; up 0.5 x power; forward 2 x power along look vector | `E/ostrich/OstrichEntity.java:428-446` | Raptor or gallimimus leap |
| RB13 | Riders are thrown off in water; rider sits 1 block lower than default | position add (0,-1,0) | `E/ostrich/OstrichEntity.java:179-180`, `:506-508` | Mount safety rule |
| RB14 | Owner can order sit: sneak, or no saddle, toggles; sitting down and getting up are timed states and movement is blocked in all non-standing states | 4 states STANDING/SITTING_DOWN/SITTING/GETTING_UP, 10 t each way (= 0.5 s clips); hitbox height x0.7 seated (baby 0.95 to 0.74) | `E/ostrich/OstrichEntity.java:139-181`, `:238-290` | Exact model for lie-down and rise states |
| RB15 | Client writes the sit state itself on click so the animation starts before the server replies | client-side `setSitState` | `E/ostrich/OstrichEntity.java:239-243` | Cheap prediction; risk in Faults |
| RB16 | On reload, seated or standing is rebuilt from vanilla "ordered to sit" instead of saving the state | no extra NBT | `E/ostrich/OstrichEntity.java:496-503` | Derive, do not store, transient pose |
| RB17 | Defensive kick: only while panicking, hits the nearest non-creative player in front-box, or the attacker | 12 t clip, damage at tick 4, cooldown 40 t, box inflate 1; 8 damage, knockback 2.5 | `E/ostrich/OstrichEntity.java:364-408` | Stomp or tail-swipe template |
| RB18 | Kick picks a random left or right clip on a second triggerable controller while the main controller stops | triggers `kick`/`left`,`right`; main returns STOP | `E/ostrich/OstrichEntity.java:386`, `:586-603` | Attack variants without state-machine growth |
| RB19 | While kicking or courting the body and head lock to the yaw and the animal does not slide, unless just hurt | `hurtTime == 0` keeps knockback alive | `E/ostrich/OstrichEntity.java:174-177`, `:312-321` | Keeps foot-planted clips from skating, still allows knockback |
| RB20 | Saddled, player-ridden ostrich keeps its neck low when still and takes the run-pose neck only when moving | client weight = min(walk movement x4, 1); renderer multiplies `neck`, `neck1` X rotation | `E/ostrich/OstrichEntity.java:293-308`, `R/client/renderer/ostrich/OstrichRenderer.java:25-46` | Keeps a long neck out of the rider's view [inf] |
| RB21 | Head tracking is switched off while kicking or courting so clips are not overwritten | `HeadTracking.KEEP_ANIMATION` / `FOLLOW` | `R/client/renderer/ostrich/OstrichRenderer.java:27` | Needed for all dino clips that pose the neck |
| RB22 | Main controller blend is 5 t when standing, 0 t during sit transitions | `setTransitionTicks` per state | `E/ostrich/OstrichEntity.java:600` | Avoids blend eating a short transition clip |
| RB23 | Sitting keeps the "sit down then loop" chain if already playing, so it is not restarted | compare current raw animation | `E/ostrich/OstrichEntity.java:606-607` | Small trick for chained clips |
| RB24 | Courtship dance: two in-love ostriches walk together, stop 3 blocks apart, face each other and dance in sync before an egg | dance 100 t (= 5 s clip `courtship`, PLAY_ONCE); walk speed 1; synced bool `COURTING` | `E/ostrich/OstrichCourtship.java:12-108` | Best display-behaviour pattern in the set |
| RB25 | Courtship breaks off on damage, panic, being ridden, loss of sight, or drifting apart; both partners are released | `stopCourtship` erases BREED_TARGET, WALK_TARGET, LOOK_TARGET | `E/ostrich/OstrichCourtship.java:52-59`, `E/ostrich/OstrichEntity.java:113-123`, `:414-421` | Robust pair-behaviour cleanup |
| RB26 | After the dance one parent becomes "gravid" and places an egg block 5-10 s later; both get vanilla breeding cooldown at once | `hasEgg`, `eggTime` 100-199 t; NBT `hasEgg`, `eggTime`; no live baby | `E/ostrich/OstrichEntity.java:555-570` | Courtship to gravid to egg-block flow |
| RB27 | A gravid or seated ostrich cannot mate | `canMate` | `E/ostrich/OstrichEntity.java:572-579` | Same gate for gravid females |
| RB28 | Egg is placed at the feet only if the spot is replaceable, dry and supported, else retried | retry 100 t; chicken egg sound; BLOCK_PLACE game event | `E/ostrich/OstrichEntity.java:635-659` | Never lose an egg to a bad spot |
| RB29 | Egg block cracks twice then hatches a baby on random ticks | `HATCH` 0..2; 1 in 3 per random tick; about 12,000 t (10 min) on average at default random tick speed [inf]; turtle crack/hatch sounds | `R/common/block/OstrichEggBlock.java:105-138` | Cheap incubation with no block entity |
| RB30 | Egg breaks when trampled | 1 in 100 per step (not sneaking), 1 in 3 per fall; mobs need mobGriefing; ostriches, bats, non-living never; zombies never break it by falling | `R/common/block/OstrichEggBlock.java:70-103` | Nest hazard for careless parks |
| RB31 | **There is no egg care:** no nest, guarding, turning, sitting on eggs or parent defence of the egg or chick | only the block above | `E/ostrich/OstrichAI.java:48-77` | Gap to design ourselves |
| RB32 | Egg countdown is shown in the look-at tooltip mod (Jade) for egg-laying birds through a tiny interface | `EggLayingBird`: `getEggTime`, `isEggTimerActive`; data key `NextEggIn` | `E/EggLayingBird.java:3-11`, `R/compat/jade/ReAnimalJadePlugin.java:45-70`, `E/ostrich/OstrichEntity.java:625-633` | Player feedback for gestation timers |
| RB33 | Stats | HP 20, speed 0.2, tempt 10, damage 8, knockback 2.5, follow 16, knockback resist 0.35, step 1.1, safe fall 8 | `E/ostrich/OstrichEntity.java:661-672` | Reference for a mid-size runner |
| RB34 | Baby uses its own clips and sounds for every state | `ostrich_baby.*`, baby idle/hurt/death events | `E/ostrich/OstrichEntity.java:57-62`, `:531-543` | Juvenile voice and clip set |

## C. Giraffe: long-neck feeding and grazing

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB35 | Browsing: finds leaves at exactly head height, walks until the head (not the body) is in range, then eats and removes the block | tag `GIRAFFE_FOOD`; search radius = follow range 8, one Y layer (eye block); reach = ceil(body width) horizontal | `E/giraffe/GiraffeAI.java:116-261` | Sauropod canopy browsing |
| RB36 | Path goal is a **set** of ground cells from which the head would reach the leaf, so the pathfinder picks the best stand point | node offset = (int)(width+1) x 0.5 to model the big-mob node centre | `E/giraffe/GiraffeAI.java:147-174` | Key trick for feeding long-necked giants |
| RB37 | Chewing shows leaf particles and block hit sound every 4 t, then breaks the leaf if mobGriefing allows, fires eat event and `ate()` | 60-100 t; 6 particles, spread 0.3 | `E/giraffe/GiraffeAI.java:205-241` | Feeding feedback without a new clip |
| RB38 | Searches are throttled; a finished meal starts the grazing cooldown | search every 20 t; cooldown 200-400 t; behaviour cap 300 t | `E/giraffe/GiraffeAI.java:117-141`, `:251-254` | Hunger pacing |
| RB39 | Feeding is interrupted by panic, tempting player, breeding, water or the leaf vanishing | memory checks | `E/giraffe/GiraffeAI.java:192-202` | Interrupt list for any feed behaviour |
| RB40 | Ground grazing: rare random bend down, hold, rise, as three timed states with their own clips | chance 1/400 per try when still; down 48 t, hold 200-400 t, up 40 t; cooldown 200-400 t | `E/giraffe/GiraffeAI.java:263-325`, `E/giraffe/GiraffeEntity.java:64-72`, `:376-406` | Down-loop-up pattern for head-down feeding |
| RB41 | Panic, temptation or water during grazing forces the rise clip first, then the animal moves | GETTING_UP is not skipped | `E/giraffe/GiraffeAI.java:289-296` | No pop from head-down to sprint |
| RB42 | The grazing cooldown is counted by its own always-on core behaviour | duration 1200, never stops | `E/giraffe/GiraffeAI.java:327-342` | Poor fit: a plain tick field is simpler |
| RB43 | Hitbox shrinks while the head is down | height x0.5 adult; baby 2.35 to 1.4, eye 2.12 to 0.36 | `E/giraffe/GiraffeEntity.java:106-122` | Lets players jump over or reach a lowered body |
| RB44 | Leash pull while grazing makes it rise first; it does not follow the leash while head-down | | `E/giraffe/GiraffeEntity.java:363-374` | Leash safety for posed animals |
| RB45 | Body rotation control is disabled while grazing or kicking; pitch and head yaw zeroed | custom `BodyRotationControl` | `E/giraffe/GiraffeEntity.java:251-267`, `:302-313` | Stops the body spinning under a posed neck |
| RB46 | Four-way kick chosen by where the attacker stands: front or rear, left or right, turning at most 20 deg per tick; the hit only lands if the attacker is still on that side | 22 t (= 1.1 s clips), hit at tick 8, cooldown 40 t; 12 damage plus knockback 1.5; triggers `front_left`, `front_right`, `rear_left`, `rear_right` | `E/giraffe/GiraffeEntity.java:135-190` | Directional defence for large dinos; dodgeable |
| RB47 | Kick needs the animal to be panicking, adult, on ground, dry, not grazing; never against other giraffes | | `E/giraffe/GiraffeEntity.java:136-145` | No friendly fire inside a herd |
| RB48 | Grazing state, timer and cooldown survive reload | NBT `GrazeState`, `GrazeTime`, `GrazeCooldown` | `E/giraffe/GiraffeEntity.java:269-287` | Resume mid-pose correctly |
| RB49 | Stats | HP 100, damage 12, speed 0.2, follow 8, knockback resist 0.6, step 1.1, tempt 10 | `E/giraffe/GiraffeEntity.java:352-361` | Reference for a sauropod |

## D. Vulture: circling and scavenging

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB50 | Adults take off and soar in a wide ring high above the terrain, then spiral down to where they started | radius 12-20, height = highest of 8 heightmap samples on the ring + 12..18; 600-1000 t aloft; rise +0.005/t; cooldown 200-600 t | `E/vulture/VultureAI.java:111-265` | Pteranodon soaring, almost no pathfinding cost |
| RB51 | Soaring starts only under open sky, on land, idle, not leashed, not a baby, not over fluid | `canSeeSky`, ground fluid check | `E/vulture/VultureAI.java:132-163` | Stops flyers soaring inside aviaries |
| RB52 | Soaring moves the body directly each tick, skipping gravity, drag and navigation | velocity lerps 0.1 toward a point 0.25 rad ahead; speed = flying speed 0.35; `travel` calls `move(SELF)` | `E/vulture/VultureAI.java:225-233`, `E/vulture/VultureEntity.java:127-133` | Cheap smooth flight |
| RB53 | From the air it spots dropped meat and dives on it in a shrinking spiral | every 20 t, 32-block box, needs sight; tag `VULTURE_FOOD`; descent 0.05/t | `E/vulture/VultureAI.java:202-223`, `:236-244` | Scavengers find feed or carcasses |
| RB54 | A wall bump or landing ends the circle; if still airborne it walks to the ground below | heightmap walk target | `E/vulture/VultureAI.java:180-189`, `:246-264` | Safe exit from scripted flight |
| RB55 | Vultures target only badly wounded creatures | health below 25 %; 16 blocks on foot, 48 while soaring; checked every 20 t | `E/vulture/VultureAI.java:292-332` | Predators pick the weak, good park drama |
| RB56 | Valid prey rule: alive, vulnerable, not in water, not a vulture, not creative or spectator, within 64 | | `E/vulture/VultureAI.java:102-109` | Central target filter |
| RB57 | A hit vulture fights back instead of fleeing (no panic activity) | takes `HURT_BY_ENTITY` as target | `E/vulture/VultureAI.java:267-290` | Aggressive scavenger temperament |
| RB58 | Chase and peck | move speed 1.4; hit when within 2 blocks, only on ticks divisible by 20 | `E/vulture/VultureAI.java:334-380` | Poor fit: fixed global tick gives uneven first hit |
| RB59 | On foot it walks to dropped meat and eats one item per arrival | 16-block scan, speed 1.2, eat within about 1.4 blocks with sight | `E/vulture/VultureAI.java:382-480` | Feed-station idea; needs a cooldown and effect |
| RB60 | Low-weight "soar" choice sits in the idle chooser next to long waits | weights soar 2, stroll 1, walk-to-look 1, wait 6 (80-160 t) | `E/vulture/VultureAI.java:82-93` | Weighted rarity of showy behaviour |
| RB61 | Body banks into turns while gliding, client only | roll = yaw change x -6, clamp +-25 deg, lerp 0.15 | `E/vulture/VultureEntity.java:91-96`, `R/client/renderer/vulture/VultureRenderer.java:29` | Cheap flight feel, no new clip |
| RB62 | Babies and swimming vultures use ground movement; dry adults use flying movement; swapped on change | replaces `moveControl` and `navigation` objects; synced bools `CIRCLING`, `GLIDING` | `E/vulture/VultureEntity.java:136-173`, `:232-247` | Juveniles that cannot fly yet |
| RB63 | No fall damage | | `E/vulture/VultureEntity.java:175-183` | Standard for flyers |
| RB64 | Clips: air shows glide or flap, baby in air shows flutter | `gliding`, `fly`, `vulture_baby.flutter` | `E/vulture/VultureEntity.java:272-287` | Flight clip selection |
| RB65 | Lays an egg **item** periodically when on the ground, chicken style | 6000-11999 t; NBT `eggTime` | `E/vulture/VultureEntity.java:65`, `:254-270` | Poor fit (reptile eggs need mating) |
| RB66 | Thrown egg hatches by chance | 1/8 hatch, then 1/32 gives 4; hit entity takes 0; 8 item particles | `E/egg/ThrowableEggEntity.java:27-77`, `E/vulture/VultureEggEntity.java:11-24` | Poor fit: DNA pipeline replaces it |
| RB67 | Spawns only on a tagged block list; stats | tag `VULTURES_SPAWNABLE_ON`; HP 10, speed 0.17, flying 0.35, damage 3, follow 16 | `E/vulture/VultureEntity.java:289-301` | Data-driven spawn surfaces |

## E. Pigeon: flocking pest, perching, droppings

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB68 | Four colour variants picked at random on the server; breeding does **not** inherit them | `VARIANTS` 4, synced int, NBT `variant`, clamped | `E/pigeon/PigeonEntity.java:67-112`, `:244-254`, `:389-398` | Contrast: our genes must inherit |
| RB69 | Startles from attackers, targeting mobs, sprinting or mounted players, and any moving projectile; stops all behaviours and flies off | box 7 x 3 x 7, checked every tick; scared 100 t; synced `SCARED`; own droppings ignored | `E/pigeon/PigeonEntity.java:287-315`, `:410-421`, `E/BrainUtil.java:21-30` | Flock flush when a guest sprints or fires |
| RB70 | Escape heading blends "away from threat" with current heading, flipping the heading if it points at the threat | 50/50, 16 blocks ahead, heightmap target | `E/pigeon/PigeonEntity.java:298-313` | Smooth flee without U-turn jitter |
| RB71 | Panic flight target is chosen in a forward cone; babies and swimmers pick ground spots | speed 2.5; range 5 x 4, cone 90 deg | `E/pigeon/PigeonAI.java:47`, `:87-94` | Flyer panic positions |
| RB72 | Idle choices: perch on a nearby mob or player, stroll, or wait a long time | wait 200-400 t; weights equal | `E/pigeon/PigeonAI.java:72-82` | Compsognathus sitting on things |
| RB73 | Perch approach: picks a random bigger host within 8 x 6 x 8, the server asks the nearest watching client to test the model surface, then flies to it | observer re-checked every 20 t, reply limit 100 t; payload `perch_report`; ride ends after 400-799 t or when host sprints, swings, is hurt, moves over 0.3 b/t, turns over 35 deg | `E/PerchOnMob.java:16-128`, `E/PerchObservation.java:14-89`, `E/PerchingAnimalEntity.java:151-257` | Client-verified attach points on animated dinos |
| RB74 | Leaving a perch plays a takeoff sound, flies 6 blocks sideways and counts as a short scare | 40 t; cooldown 200-399 t | `E/pigeon/PigeonEntity.java:136-151`, `E/PerchingAnimalEntity.java:241-243`, `:309-332` | Takeoff feedback |
| RB75 | Brain does not tick while perched | | `E/pigeon/PigeonEntity.java:172-176` | Sleeping-AI saving for attached animals |
| RB76 | Slow-fall: descent speed is capped | -0.1 b/t | `E/pigeon/PigeonEntity.java:190-195`, `E/toucan/ToucanEntity.java:250-254` | Glide-down feel for small flyers |
| RB77 | While flying it drops a mess now and then | every 400-799 t airborne, spawned 0.3 behind | `E/pigeon/PigeonEntity.java:197-212` | Poor fit as is; idea: enclosure dirt |
| RB78 | Dropping is a harmless projectile that bursts into 3-5 flat splat particles, each ray-cast onto the floor and layered to avoid z-fighting | spread 0.12-0.5, height tolerance 0.25, lift 0.01 + i x 0.004, life 200 t, dies in water, only on top faces | `E/pigeon/PigeonDroppingEntity.java:18-97` | Excellent ground-decal trick (footprints, blood, dung) |
| RB79 | Pecking at the ground is decided entirely on the client: no packet, no server cost | 1/120 per tick when still; 60 t (= 3 s clip); pause 40-99 t; body rotation frozen | `E/pigeon/PigeonEntity.java:122-124`, `:223-237`, `:274-285` | Free idle fidgets |
| RB80 | Silent in the air; baby and adult voices | ambient returns null when airborne | `E/pigeon/PigeonEntity.java:370-386` | Sound tied to posture |
| RB81 | Idle / fly / walk / peck clip choice | `pigeon.*`, `pigeon_baby.*` | `E/pigeon/PigeonEntity.java:423-440` | Selector order reference |
| RB82 | Egg item as vulture (also when perched); throwable egg | 6000-11999 t | `E/pigeon/PigeonEntity.java:457-473`, `E/pigeon/PigeonEggEntity.java:11-24` | Poor fit |
| RB83 | Stats; baby hitbox | HP 4, speed 0.2, flying 0.5, follow 16, step 1.1; baby 0.28 x 0.4 | `E/pigeon/PigeonEntity.java:65`, `:442-450` | Tiny flyer reference |

## F. Toucan: fruit handling and short flights

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB84 | Spots fruit on the ground, walks over, lifts it in the beak, then swallows; the item is visible during the motion | 16 x 4 x 16 search every 20 t; eat 25 t (= 1.25 s), pick up at tick 6 (1 item to main hand), swallow at 20 | `E/toucan/ToucanEntity.java:55-193` | Visible feeding with real item, great feedback |
| RB85 | A hit during the meal makes it drop the food and panic | spawns held stack; drop chance 1 | `E/toucan/ToucanEntity.java:306-328` | No item loss, readable reaction |
| RB86 | Occasional short hop-flight: only commits if a flying path can reach the point, then swaps to flying movement, and back after | cooldown 200-599 t grounded; target +-8, +3..6 up; 100 t max; synced `FLYING` | `E/toucan/ToucanEntity.java:99-101`, `:201-242` | Test the path before changing locomotion |
| RB87 | Brain is skipped while eating or flying | | `E/toucan/ToucanEntity.java:135-144` | Saves cost, but see Faults |
| RB88 | Meal and egg state saved; flight is always reset to ground on load | NBT `eatingTicks`, `eggTime` | `E/toucan/ToucanEntity.java:264-281` | Load into a safe grounded state |
| RB89 | Idle brain: breed, temptation/parent, look, stroll or wait | as section A | `E/toucan/ToucanAI.java:20-95` | Baseline |
| RB90 | Egg item and throwable egg as other birds | 6000-11999 t | `E/toucan/ToucanEntity.java:288-304`, `E/toucan/ToucanEggEntity.java:11-24` | Poor fit |
| RB91 | Clips and voices per age; no fall damage; stats | `toucan_adult.*`, `toucan_baby.*`; HP 6, speed 0.2, flying 0.35, follow 16 | `E/toucan/ToucanEntity.java:330-402` | Small flyer reference |

## G. Meerkat: standing lookout

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB92 | "Sentry" is a timed stand: now and then it rears up, holds, and drops back. There is **no alarm call, no threat check, no group role** | cooldown 200-600 t (first one random at spawn, so a mob is desynced), stand 60-160 t | `E/meerkat/MeerkatEntity.java:56-75`, `:234-262` | Visual only; real sentry must be ours |
| RB93 | Rise and drop are their own states with clips, movement locked meanwhile | ON_ALL_FOURS / ASCENDING / STANDING / DESCENDING, 10 t = 0.5 s clips `ascend`, `standing`, `descend` | `E/meerkat/MeerkatEntity.java:197-207`, `:264-341` | Rear-up or head-raise state pattern |
| RB94 | While upright it turns its head to the nearest player | 6 blocks, look speed 8 | `E/meerkat/MeerkatEntity.java:276-283` | "Aware of you" feedback |
| RB95 | Damage drops it from the stand and starts panic; panic, water, air or leash cancel standing | | `E/meerkat/MeerkatEntity.java:154-170`, `:235-239` | Clean cancel path |
| RB96 | Hitbox grows while upright | height x1.5 | `E/meerkat/MeerkatEntity.java:77-88` | Posture-true hitbox |
| RB97 | Posture saved | NBT `StandState` | `E/meerkat/MeerkatEntity.java:220-232` | Save posture ids |
| RB98 | Brain: breed, temptation/parent, stroll set; no group behaviour at all | | `E/meerkat/MeerkatAI.java:20-97` | Baseline only |
| RB99 | Stats | HP 10, speed 0.2, follow 8 | `E/meerkat/MeerkatEntity.java:212-218` | Small animal |

## H. Kiwi

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB100 | Tiny bird fights back with a hop-kick when panicking | 16 t (= 0.8 s), hop at tick 2 (vertical x1.1, no drift), hit at tick 7, cooldown 40 t; 3 damage, knockback 1.25 | `E/kiwi/KiwiEntity.java:54-57`, `:104-154` | Leaping claw strike for small raptors |
| RB101 | Same target rule, lock-on yaw, body lock and second trigger controller as the ostrich | trigger `kick` | `E/kiwi/KiwiEntity.java:87-90`, `:160-174`, `:251-270` | Shared attack component (they copied it) |
| RB102 | Lays egg item on timer, even mid-air | 6000-11999 t | `E/kiwi/KiwiEntity.java:68`, `:277-291`, `E/kiwi/KiwiEggEntity.java:11-25` | Poor fit |
| RB103 | Brain, clips, saves, stats | baby 0.28 x 0.4; NBT `eggTime`; HP 4, follow 8 | `E/kiwi/KiwiAI.java:20-97`, `E/kiwi/KiwiEntity.java:52`, `:218-230`, `:293-301` | Baseline |

## I. Capybara: babies ride adults, soaking, owned young

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB104 | Swimming babies climb onto a swimming adult's back | checked every 20 t, adult within 4, mounts when boxes within 0.25; speed 1.25 | `E/capybara/CapybaraAI.java:38-65`, `E/capybara/CapybaraEntity.java:100-111` | Juvenile piggyback, charming family sight |
| RB105 | Baby hops off some seconds after the adult leaves water, at once on damage, panic or sit | 20-100 t delay | `E/capybara/CapybaraEntity.java:127-143` | Natural, staggered dismount |
| RB106 | Rider is immobile, cannot steer, copies the carrier's facing and shows the sit clip | `canControlVehicle` false | `E/capybara/CapybaraEntity.java:113-125`, `:145-155`, `:396-400` | Passenger-animal rules |
| RB107 | Idle chooser includes wading into shallow water while standing | `SeekShallowWater` with predicate | `E/capybara/CapybaraAI.java:99-108` | Wallowing behaviour |
| RB108 | A baby of tamed parents is born tamed to their owner; two different owners are picked at random | owner reference copied | `E/capybara/CapybaraEntity.java:318-341` (same in `E/hedgehog/HedgehogEntity.java:447-470`) | Park ownership inheritance for hatchlings |
| RB109 | Sit orders with the same 4-state machine as ostrich; seated cannot mate; damage while sitting does not panic it | 10 t; seated height x1.1; synced `SIT_STATE` | `E/capybara/CapybaraEntity.java:57-84`, `:157-179`, `:257-300`, `:343-354` | Rest state |
| RB110 | Easter egg: a ball dyed orange in all four panels can be given to a capybara to hold; any click takes it back | `CUSTOM_MODEL_DATA` 4 strings all `orange`; guaranteed drop | `E/capybara/CapybaraEntity.java:184-210` | Held-prop idea (enrichment toy) |
| RB111 | Taming and healing as ostrich; stats | 1/3, heal 2; HP 20, speed 0.2, follow 8 | `E/capybara/CapybaraEntity.java:212-243`, `:417-423` | Baseline |

## J. Red panda: threat display, tree hiding

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB112 | Rears up on hind legs whenever any player is close, stares, drops when they leave | 6 blocks, 10 t up/down, height x1.5; not in trees, not while tempted, panicked or leashed | `E/red_panda/RedPandaEntity.java:383-442` | Threat or curiosity display (frill, rear-up) |
| RB113 | When hurt it runs for a treetop and stays there; if on fire, in liquid or no tree, ordinary panic | searches every 20 t; only canopy spots more than one step above; speed 1.5 | `E/red_panda/RedPandaAI.java:108-179` | "Flee to refuge" instead of random flight |
| RB114 | Now and then climbs a tree for fun, later climbs down and waits before the next climb | search box 13 x 13 x 13 (0..12 up); retry 100-199 t; descend check 20 t; re-climb cooldown 600-1200 t | `E/red_panda/RedPandaAI.java:181-212`, `E/red_panda/RedPandaNavigation.java:66-100` | Perch or lookout visits |
| RB115 | Climbable blocks: underside support always, side faces only on tagged non-leaf blocks, leaves passable | tag `RED_PANDA_CLIMBABLE`; node cost 0.4; path length 16; unloaded chunks treated as not tree | `E/red_panda/RedPandaNavigation.java:23-59` | Data-driven climbable surfaces |
| RB116 | Body orientation follows the surface smoothly; hitbox turns onto walls | quaternion slerp 0.25/t; synced `CLIMBING_SIDE`, `CLIMBING_FACING` | `E/red_panda/RedPandaEntity.java:88-101`, `:152-193`, `:208-233` | Wall or cliff climbing for small dinos |
| RB117 | Walk animation also advances while climbing vertically | `calculateEntityAnimation(true)` | `E/red_panda/RedPandaEntity.java:202-206` | Legs move on slopes and walls |
| RB118 | Posture and climbing face saved | NBT `StandState`, `ClimbingSide` | `E/red_panda/RedPandaEntity.java:367-381` | Save attach side |
| RB119 | Leash pull detaches and stops surface movement | | `E/red_panda/RedPandaEntity.java:195-200`, `:208-216` | Leash overrides climbing |
| RB120 | Stats | HP 20, speed 0.2, follow 8 | `E/red_panda/RedPandaEntity.java:359-365` | Baseline |

## K. Hedgehog: curl-up defence, spikes, hunting, digging, carrying

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB121 | Curls into a ball at danger, holds, uncurls when the danger memory is about to run out, re-curls if danger returns | states IDLE, ROLLING 23 t, SCARED 50 t, UNROLLING 23 t; memory `DANGER_DETECTED_RECENTLY` 80 t | `E/hedgehog/HedgehogAI.java:265-327`, `E/hedgehog/HedgehogEntity.java:544-580`, `:676-716` | Ankylosaur hunker-down |
| RB122 | Danger sources: scary creature sensor, incoming projectile, or having just pricked a non-prey creature | own `MobSensor` every 5 t; box 5 x 2 x 5; undead, attacker, sprinting or mounted non-owner player; projectile scan every tick | `R/init/ReAnimalSensorTypes.java:15-18`, `E/hedgehog/HedgehogEntity.java:248-249`, `:265-266`, `:520-542` | Custom sensor writing an expiring memory |
| RB123 | Curl is its own Brain activity, conditioned on danger present and not panicking; walking is blocked while scared | reuses `Activity.PANIC` | `E/hedgehog/HedgehogAI.java:68-80`, `:121-130` | Defence posture as an activity |
| RB124 | Fire or other environmental harm uncurls it and makes it run | `PANIC_ENVIRONMENTAL_CAUSES`, speed 2 | `E/hedgehog/HedgehogAI.java:329-339` | Armoured dino still flees fire |
| RB125 | Meant "peek out" while curled: server sends a one-off event | event 64 every 150-450 t (+50) when danger is fresh (over 75 t left); **no client handler in the mod** | `E/hedgehog/HedgehogAI.java:288-314` | Do not copy half-wired |
| RB126 | Transitions use play-and-hold clips; the unroll sound plays 10 t before the end | `roll`, `scared`, `unroll`; sound at tick 13 | `E/hedgehog/HedgehogEntity.java:66-75`, `:252-257`, `:482-495` | Sound synced to clip by state timer |
| RB127 | State timer resets on the synced state change, on both sides | `inStateTicks` in `onSyncedDataUpdated` | `E/hedgehog/HedgehogEntity.java:86`, `:398-407` | Client can time effects without packets |
| RB128 | Custom enum is synced with its own serializer and saved by name | `HEDGEHOG_STATE`; NBT `state` string | `E/hedgehog/HedgehogEntity.java:77`, `:381`, `:393`, `:682-709` | Name-based save survives enum reorder |
| RB129 | Touching spikes hurt, more when curled; owner and hedgehogs are safe | adults, every tick on overlap: 1 (scared state 5); custom damage type | `E/hedgehog/HedgehogEntity.java:233-250` | Spiked herbivore contact damage |
| RB130 | Punching it bare-handed pricks you | 1 damage back | `E/hedgehog/HedgehogEntity.java:316-328` | Teach armour by feedback |
| RB131 | Spiders keep away | injected `AvoidEntityGoal`, 6 blocks, 1.0/1.2, duplicate check on join; both loaders | `E/hedgehog/HedgehogEntity.java:640-674` | Add fear of dinos to vanilla mobs |
| RB132 | Sneak with empty hand to wear a tamed hedgehog on your head; sneak-click a block to set it down | rides player; shed if player mounts something; fallback spot if blocked | `E/hedgehog/HedgehogEntity.java:137-154`, `:228-229`, `:276-307`, `:591-638` | Carry hatchlings |
| RB133 | A hedgehog on your head hurts phantoms that attack you | 5 thorns | `E/hedgehog/HedgehogEntity.java:652-668` | Poor fit, companion perk idea |
| RB134 | While worn it is saved as a world entity, not inside the player's data | overrides of `save`, `saveAsPassenger`, `shouldBeSaved` | `E/hedgehog/HedgehogEntity.java:356-375` | Persistence trap for worn pets |
| RB135 | Carries one item on its back, shown on the model; you can give and take it; dropped on death | synced `ITEM_STACK`, NBT `stack` | `E/hedgehog/HedgehogEntity.java:156-216`, `:343-354`, `:383-395` | Courier or enrichment item |
| RB136 | Picks up any nearby dropped item onto its back | 8-block scan, walk 1.1, grab within 1.5, 200 t cap | `E/hedgehog/HedgehogAI.java:341-460` | Item-thief dino (compy) |
| RB137 | Hunts tagged small prey | entity tag `HEDGEHOG_PREY`; speed 1.2, attack cooldown 20 t; attack box also taller; off while baby, scared, digging, in love, tempted | `E/hedgehog/HedgehogAI.java:91`, `:132-172`, `E/hedgehog/HedgehogEntity.java:311-314` | Data-driven prey list and hunt gate |
| RB138 | Snuffles and digs at the ground under its nose with soil particles; nothing is produced | tag `HEDGEHOG_DIGGABLE`; 80 t (= 4 s clip), particles every 4 t from 5 to 75; cooldown 600-1200 t; synced `DIGGING` | `E/hedgehog/HedgehogAI.java:174-263` | Foraging or nest-digging ambience |
| RB139 | Quills are short-range arrows that shatter on hit and cannot be picked up | per-tick drag x0.92 and -0.03 before vanilla arrow physics; 8 item particles; pierce respected | `E/hedgehog/QuillArrowEntity.java:15-60` | Tranquiliser dart feel |
| RB140 | Curled hitbox smaller; rotation control off while curled or digging | adult width x0.8; baby 0.35 x 0.33, curled 0.25 x 0.26 | `E/hedgehog/HedgehogEntity.java:81-82`, `:122-128`, `:330-341` | Posture-true collision |
| RB141 | Taming, healing, owned babies; silent while curled; stats | 1/3, heal 2; HP 10, follow 8, damage 2 | `E/hedgehog/HedgehogEntity.java:172-207`, `:428-434`, `:507-514` | Baseline |

## L. Butterfly

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB142 | Five colour variants, random at spawn and for offspring | synced `variant`, NBT `variant` | `E/butterfly/ButterflyEntity.java:66-107`, `:154-166`, `:199-202` | Contrast for inheritance |
| RB143 | Finds a flower, hovers over it in small quarter-turn loops with a bob | flowers within Manhattan 8; radius 1/3, bob = bbHeight/8 x (1+sin 2a); 400-600 t; retry 100-199 t | `E/butterfly/ButterflyAI.java:108-208` | Ambient insects around paddocks |
| RB144 | While hovering the body turns to face where the head looks | custom `LookControl` | `E/butterfly/ButterflyEntity.java:93-103` | Hovering orientation |
| RB145 | Rain sends it to a HIDE activity and shelter; flying in water drowns it | 100 t in water then 1 damage per 20 t; counter drains when dry | `E/butterfly/ButterflyEntity.java:119-145`, `E/butterfly/ButterflyAI.java:101-106`, `E/insect/FlyingInsectEntity.java:184-235` | Weather response for all animals |
| RB146 | Flies from frogs, hedgehogs, attackers and sprinting players | box 5 x 2 x 5 every tick; same blend heading as pigeon, 16 blocks | `E/butterfly/ButterflyEntity.java:214-250` | Prey avoidance |
| RB147 | Weighted idle: flower 5, fly 1, rest on a surface 1, perch on a creature 1, look-target 1, wait 1 | rest search radius 6, one floor/wall/ceiling spot each | `E/butterfly/ButterflyAI.java:83-96`, `E/insect/RestOnSurface.java:15-121` | Variety from one chooser |
| RB148 | Does not spawn in snowy, desert or swamp biomes | convention tags `c:is_snowy`, `c:is_desert`, `c:is_swamp` | `E/butterfly/ButterflyEntity.java:55-57`, `:268-275` | Cross-loader biome filtering |
| RB149 | Clips and stats | idle/walk/fly for adult and baby; HP 2, speed 0.16, follow 8 | `E/butterfly/ButterflyEntity.java:252-285` | Ambient entity |

## M. Dragonfly

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB150 | Hunts tagged insects; chases in a straight line when the way is clear and only paths when it is not | tag `DRAGONFLY_PREY`; speed 1.25; attack cooldown 20 t; give-up beyond follow range 8 | `E/dragonfly/DragonflyAI.java:66-221` | Cheap aerial pursuit for pterosaurs |
| RB151 | In rain, only prey reachable through dry air counts, and the costly path check is staggered across entities | `(gameTime + entityId) % 20 == 0` and idle | `E/dragonfly/DragonflyAI.java:103-125`, `:148-170` | Best cost-spreading trick here |
| RB152 | Drops the hunt in rain or water and hides | HIDE activity | `E/dragonfly/DragonflyAI.java:47`, `:121-134` | Weather overrides hunting |
| RB153 | Flees like the butterfly; scared flag is a plain server field used to block hunting | box 5 x 2 x 5 | `E/dragonfly/DragonflyEntity.java:54`, `:169-211` | Unsynced flags stay server side |
| RB154 | Five variants, no gravity, no fall damage; clips; stats | NBT `variant`; HP 2, damage 2, flying 0.4, follow 8 | `E/dragonfly/DragonflyEntity.java:48-83`, `:109-121`, `:213-235` | Ambient entity |

## N. Jellyfish

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB155 | Pulse swimming: movement surges in step with the bell clip, then glides | phase += pi/40 for the first half (40 t = 2 s clip), then 0.05..0.0785/t by entity id; thrust 0.022 when phase/pi in 0.75..0.9; drag 0.96 | `E/jellyfish/JellyfishEntity.java:80-85`, `:127-132`, `:414-481` | Movement locked to the stroke (plesiosaur, pterosaur flap) |
| RB156 | Server owns the pulse; one entity event restarts the client's phase, the client holds at the end until told | event 19; client clamps at 2 pi | `E/jellyfish/JellyfishEntity.java:416-425`, `:561-567` | Cheapest possible clip-phase sync |
| RB157 | Picks a heading once per pulse, testing 8 turns for 6 blocks of open water, stopping at the first clear one | turns 0, +-45, +-90, +-135, 180; random side; collision + water per step | `E/jellyfish/JellyfishEntity.java:89-90`, `:463-466`, `:509-554` | Cheap aquatic steering without pathfinding |
| RB158 | A new wish only forces a re-pick if it differs enough | dot below 0.9 | `E/jellyfish/JellyfishEntity.java:569-583` | Hysteresis against jitter |
| RB159 | Turns smoothly before the thrust, not during it | lerp 0.1/t, pitch clamp +-60 | `E/jellyfish/JellyfishEntity.java:468-469`, `:498-507` | Readable motion |
| RB160 | Wander picks random drift; stops when no player has been near for a while | reroll 1/80, horizontal 0.08, vertical +-0.14; `noActionTime` above 160 | `E/jellyfish/JellyfishAI.java:150-168` | Idle throttle |
| RB161 | Flees its attacker, faster when closer, without swimming into air | within 10; strength (2 - max(0,d-5)/5)/25 | `E/jellyfish/JellyfishAI.java:62-73`, `:130-148` | Distance-scaled flee speed |
| RB162 | Own breed behaviour in water; baby takes one parent's colour 50/50 and never despawns | 60 t delay, 2 blocks; `setPersistenceRequired` | `E/jellyfish/JellyfishAI.java:75-128`, `E/jellyfish/JellyfishEntity.java:208-228` | The only real colour inheritance here |
| RB163 | Touching stings and cramps; punching it bare-handed too | adults 3 damage + `CRAMPS` 200 t every tick on overlap; retaliation 1 + 100 t | `E/jellyfish/JellyfishEntity.java:348-376` | Status-effect contact hazard |
| RB164 | Glows, pulses, flares when touched or clicked and fades; also lights the world | pulse 100 t offset by id x 31; flare 10 t, fade 40 t, smoothstep; light 15 adult, 8 baby; synced bool `BRIGHTENING` only | `E/jellyfish/JellyfishEntity.java:76-78`, `:144-168`, `:336-353` | Bioluminescence with one synced bit |
| RB165 | On land it flattens and suffocates | height x0.65; progress 0.2/t; drown 2 damage; clip `land` | `E/jellyfish/JellyfishEntity.java:297-316`, `:393-412`, `:600-606` | Beached aquatic reptile pose |
| RB166 | Water bucket capture keeps colour and age lock and stops despawn | `FromBucket`, `variant`; bucket item `JELLYFISH_BUCKET` | `E/jellyfish/JellyfishEntity.java:184-192`, `:230-268` | Transport item keeps genes |
| RB167 | Minimal brain: one sensor, look and move sinks only | stats HP 6, speed 0.1, follow 12 | `E/jellyfish/JellyfishAI.java:29-60`, `E/jellyfish/JellyfishEntity.java:610-615` | Cheap ambient brain |

## O. Starfish and sea urchin

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB168 | Starfish crawl any face, urchins floor and walls but not ceilings; hitbox turns to the face | surface predicate per species; quaternion slerp 0.25; synced `CLIMBING_SIDE`, NBT `ClimbingSide` | `E/starfish/StarfishNavigation.java:11`, `E/sea_urchin/SeaUrchinNavigation.java:9`, `E/starfish/StarfishEntity.java:86-163` | Surface crawlers; mostly poor fit |
| RB169 | Starfish offsets its path so wide flat bodies do not clip edges while tilting | clearance = (width - height) x (1 - alignment), halved on walls | `E/starfish/StarfishNavigation.java:19-32` | Tilt-aware clearance for wide bodies |
| RB170 | Grazes tagged blocks while submerged | 60-100 t, cooldown 200-400 t, retry 20 t; search box = follow range 4 | `E/EatBlockOnSurface.java:28-177` | Generic block-grazer behaviour, parameterised by tag |
| RB171 | Washed ashore, it drops everything and heads back to water | SWIM activity, `stopAll`, retry 20 t | `E/ReturnToWater.java:12-53`, `E/starfish/StarfishAI.java:134-135` | Stranded aquatic reptiles recover |
| RB172 | Starfish hunt urchins; urchins flee adult starfish | range 4; flee speed 1.5, 10 random samples that are farther, keeps a good escape path | `E/starfish/StarfishAI.java:147-151`, `E/sea_urchin/SeaUrchinAI.java:101-153` | Predator-prey pair with stable fleeing |
| RB173 | Pushed, hit or leash-yanked urchins roll, bounce, then right themselves | spin angle = distance/(width/2), max 45 deg/t; 40 t + 100 t righting on ground; bounce x/z 0.35, y 0.25; drag water 0.8, ground 0.9, air 0.98; gravity /16 in water; synced quaternion `ROLL_ROTATION` | `E/sea_urchin/SeaUrchinEntity.java:62-63`, `:94-139`, `:190-227`, `:267-287` | Physics prop: eggs, enrichment balls |
| RB174 | Brain and navigation are off while rolling | | `E/sea_urchin/SeaUrchinEntity.java:84-92`, `E/sea_urchin/SeaUrchinNavigation.java:12-15` | Pause AI during ragdoll states |
| RB175 | Spikes hurt on contact and on bare-hand hits; the two species are immune to each other's spikes | 5 + cramps 200 t; retaliation 3 + 100 t | `E/starfish/StarfishEntity.java:168-175`, `:207-222`, `E/sea_urchin/SeaUrchinEntity.java:134-138`, `:253-265` | Hazard block-mob |
| RB176 | Dry out on land | air to -20 then 2 `dryOut` damage | `E/starfish/StarfishEntity.java:178-200`, `E/sea_urchin/SeaUrchinEntity.java:229-251` | Hydration need |
| RB177 | Heavy knockback interrupts eating | only if velocity changed | `E/starfish/StarfishEntity.java:224-244` | Interrupt on real hits |
| RB178 | No body rotation, no jumping; spawn checks only obstruction | | `E/starfish/StarfishEntity.java:270-297` | Poor fit |
| RB179 | Both can be bucketed; starfish keeps one of 5 colours, urchin has none | `FromBucket`; `STARFISH_BUCKET`, `SEA_URCHIN_BUCKET` | `E/starfish/StarfishEntity.java:331-369`, `E/sea_urchin/SeaUrchinEntity.java:357-395` | Transport item |
| RB180 | Clips and stats | urchin `idle`/`wobbling`; starfish one clip; HP 4, speed 0.025, follow 4 | `E/sea_urchin/SeaUrchinEntity.java:437-457`, `E/starfish/StarfishEntity.java:411-431` | Slow ambient |

## P. Animation triggers and clip timing (cross-check against the JSON files)

| # | Mechanic (in-game effect first) | Numbers and data | Where | Use for a dinosaur park mod |
|---|---|---|---|---|
| RB181 | Server timers equal clip lengths, so hits and state ends line up | match: ostrich kick 12 t = 0.6 s, courtship 100 = 5 s, sit 10 = 0.5 s; giraffe kick 22 = 1.1 s; kiwi kick 16 = 0.8 s; meerkat/red panda rise 10 = 0.5 s; hedgehog roll/unroll 23 = 1.167 s, dig 80 = 4 s; toucan eat 25 = 1.25 s; pigeon peck 60 = 3 s | `assets/reanimal/geckolib/animations/*.animation.json` vs the constants cited above | Make a unit test of this pairing |
| RB182 | Two exceptions: giraffe bend-down and rise states are longer than their clips | state 48 t vs clip `grazing` 2.0 s (40 t); state 40 t vs `getting_up` 1.6 s (32 t) | `E/giraffe/GiraffeEntity.java:64-65`, `giraffe.animation.json` | Fault; see list |
| RB183 | Only three species use server-triggered clips (ostrich, giraffe, kiwi); everything else is chosen from synced state in one predicate | `triggerAnim` on a 0-blend `kick` controller | `E/ostrich/OstrichEntity.java:589-591`, `E/giraffe/GiraffeEntity.java:323-327`, `E/kiwi/KiwiEntity.java:253-254` | State for loops, triggers for one-shots |

## How it works

**Pair courtship (ostrich).** State: partner, `danceEndsAt` (0 = approaching). Start needs: in love, not ridden, a visible ostrich that can mate, is calm and has no breed target. Start writes each into the other's breed-target memory, so the partner's own copy of the behaviour cannot start and one side drives both. Each tick while approaching: keep both walking and looking at each other; when within 3 blocks and both on ground, set `danceEndsAt = now + 100` and raise the synced dance flag on both. While dancing: stop both paths, erase walk targets, yaw A to face B and B = A + 180. At the end run the breeding override (gravid flag, egg timer). The behaviour times out only before the dance begins.

**Guarded one-shot attack (ostrich, kiwi, giraffe).** Fields: target, ticks left, next allowed tick, locked yaw. Idle: if panicking, off cooldown, adult, grounded: choose target, set ticks = duration + 1, set cooldown, set synced flag, trigger clip. Every tick: force yaw to target (giraffe turns 20 deg/t toward a yaw fixed at start, plus 180 for a rear kick). Decrement; on the hit frame re-check attackable, in melee range, line of sight (giraffe also: target still on the chosen front/rear side), then damage. At 0 clear the flag. `travel` zeroes input, and zeroes horizontal velocity only when not just hurt.

**Soar and dive (vulture).** Entry: radius R in 12..20, turn sign +-1, centre placed R to the side of the current heading; landing point = ground under the centre; ride height = max(own y, ground, 8 ring samples) + 12..18. Each tick: angle = atan2(self - centre) + sign x 0.25 rad; goal = centre + R at ride height; velocity = lerp(velocity, direction x min(flying speed, distance), 0.1); yaw follows velocity. The airtime counter (600..1000) runs only once within 2 blocks of ride height. Descent (timer out, food seen, or target set): remember start height and horizontal radius; each tick height = max(centre.y - 0.1, height - 0.05) and R = start radius x (height - centre.y)/(start height - centre.y), giving a cone spiral. If a target exists the centre follows it. Exit on wall hit, ground contact while descending, interrupting memory, or when low enough to attack on foot; then cooldown 200..600.

**Canopy feeding (giraffe).** Every 20 t: walk leaf blocks outward from the head on the head's Y layer. If horizontal distance head-to-block-centre is within reach, eat at once. Else collect every ground cell in a square of half-size reach around the leaf from which a head at that cell centre would be in reach, ask navigation for one path to the set, accept only if it can reach. While walking, the eat counter stays 0; in reach, stop and count to 60..100, particles every 4 t, then break, eat, set cooldown.

**Ground grazing states (giraffe).** STANDING -> (random 1/400 while still) GRAZING_DOWN 48 -> GRAZING 200..400 -> GETTING_UP 40 -> STANDING + cooldown. An abort in the first two jumps to GETTING_UP. The behaviour counts the timer down; the entity holds state (synced, saved), so hitbox and clip follow on both sides.

**Curl defence (hedgehog).** Input: an expiring danger memory (80 t) refreshed by sensor, projectile scan or pricking. Activity "curled" is valid while that memory exists and no panic. Start: stop, cancel love, sound, state ROLLING. ROLLING -> SCARED after 23 t. In SCARED, when remaining memory time < 23 go UNROLLING, so the clip ends about as the memory lapses. In UNROLLING, if remaining > 23 again go back to SCARED. UNROLLING -> IDLE after 23 t (entity tick). A core behaviour also starts unrolling whenever the memory is gone. Fire skips all of it: force IDLE and panic.

**Timed posture (meerkat, red panda, ostrich sit).** Four states with a countdown only in the two transition states (10 t). "Want up" moves ALL_FOURS or DESCENDING to ASCENDING; "want down" moves STANDING or ASCENDING to DESCENDING. In any non-ground state: stop navigation, erase walk target, zero input and horizontal velocity. Meerkat "want" comes from random timers; red panda "want" comes from a player within 6.

**Pulse swim (jellyfish).** A phase accumulates to 2 pi. At wrap the server resets it, sends one event and flags "choose a heading". Phase/pi 0..0.75: turn toward the heading. 0.75..0.9: add 0.022 along the look vector if the next 0.5 block is free. Always multiply velocity by 0.96 and move without vanilla travel. Heading search: rotate the wished horizontal direction by 0, +-45 ... 180, count free water blocks up to 6, return the first with 6, else the best.

**Rolling ball (sea urchin).** While rolling: gravity (1/16 in water), move, reflect x/z by -0.35 on wall hits, y by -0.25 if the fall was faster than 2x gravity, apply medium drag. Orientation is premultiplied by a rotation of `min(distance/(width/2), 45 deg)` about the horizontal axis (move.z, 0, -move.x). A 140 t counter runs only on ground; in its last 100 t orientation slerps to upright by 1/remaining, then rolling ends.

**Hover orbit (butterfly).** Target = top centre of the flower shape. Keep a hover point; when within 0.1 block, advance angle by 90 deg and set point = flower + (cos a / 3, (1 + sin 2a) x h/8, sin a / 3). Each new point must pass a straight-flight check (no collision, no rain on the way) or the behaviour ends.

**Ground splats (pigeon).** 3..5 points: first at the impact, others at random angle, distance 0.12..0.5. For each, ray-cast down from +0.26 to -1.25; reject if inside a block, more than 0.25 above or below the impact, or under fluid. Spawn one particle at floor + 0.01 + i x 0.004.

## Faults not to copy

| Fault | In-game symptom | Where |
|---|---|---|
| Ground-meat eating has no cooldown: after eating one item it picks the same stack again next tick [inf] | A whole stack of meat vanishes in seconds; eating gives no sound, clip or benefit | `E/vulture/VultureAI.java:392-471` |
| Item scans with no throttle run every tick while idle | TPS cost grows with each vulture or hedgehog | `E/vulture/VultureAI.java:400`, `E/hedgehog/HedgehogAI.java:352-362`, `:435-441` |
| Threat scan (`getEntities` / projectile scan) every tick per pigeon, butterfly, dragonfly, hedgehog; contact-damage scan every tick per urchin, starfish, jellyfish, adult hedgehog | Flocks and reefs cost server time all the time | `E/pigeon/PigeonEntity.java:288`, `E/hedgehog/HedgehogEntity.java:234`, `:265`, `E/jellyfish/JellyfishEntity.java:348` |
| One A* path request per candidate food block inside a search loop, repeated each second | Lag spike when a giraffe or starfish stands near many unreachable leaves or weeds | `E/giraffe/GiraffeAI.java:149-175`, `E/EatBlockOnSurface.java:70-89` |
| Leaf search looks at the eye-height layer only | Giraffe ignores canopy one block higher or lower | `E/giraffe/GiraffeAI.java:149`, `:257-260` |
| Red panda tree search scans 13x13x13 and builds surface points for every tree block | Spike in forests, every 20 t while panicking | `E/red_panda/RedPandaAI.java:108-129` |
| Giraffe transition states outlast their PLAY_ONCE clips by 8 t | Model likely snaps to rest pose for 0.4 s before the next clip [inf] | `E/giraffe/GiraffeEntity.java:47`, `:64-65` |
| Peek event has no client handler | Curled hedgehog never peeks | `E/hedgehog/HedgehogAI.java:295` |
| Any non-food item right-clicked on any hedgehog, wild or someone else's, moves the whole stack onto its back; anyone can take it | Players lose stacks by accident; theft in multiplayer | `E/hedgehog/HedgehogEntity.java:156-216` |
| Hedgehog spikes hit everything overlapping except the owner, including other players and pets | Friendly-fire surprises | `E/hedgehog/HedgehogEntity.java:233-246` |
| Panic memory is forced on every damage | Damage types outside the panic tag still cause flight, and a panicking ostrich then kicks bystander players (starve or fire damage) | `E/ostrich/OstrichEntity.java:420`, `:372-376` |
| Optimistic client write of synced sit state | If the server refuses, the client shows the wrong pose | `E/ostrich/OstrichEntity.java:241`, `E/capybara/CapybaraEntity.java:247` |
| Synced int used as a countdown | A data packet every tick of each toucan meal | `E/toucan/ToucanEntity.java:104-106` |
| Skipping the whole brain for flight or eating | Love, temptation and danger memories freeze for those ticks | `E/toucan/ToucanEntity.java:139-143` |
| Melee chase gated by `gameTime % 20` | First hit delayed up to 1 s and all vultures strike on the same tick | `E/vulture/VultureAI.java:367` |
| Variants re-rolled for offspring (pigeon, butterfly, dragonfly, starfish) | Breeding two white birds gives random colours; no genetics | constructors cited above |
| Meerkat and red panda stand logic, sit machine, kick routine and flee-heading code are copy-pasted between classes | A fix in one is missed in the others | `E/red_panda/RedPandaEntity.java:416-442`, `E/meerkat/MeerkatEntity.java:294-320`, `E/butterfly/ButterflyEntity.java:222-236` |
| Starfish declares a wobble animation that is the same clip as idle | No visible difference when moving | `E/starfish/StarfishEntity.java:60-61` |
| Unused local variable (`level` in the meerkat AI step) and raw brain casts | Noise only | `E/meerkat/MeerkatEntity.java:92`, `E/ostrich/OstrichEntity.java:353` |
| Tame animals have sit orders but no follow-owner behaviour in their brains | Tamed pets wander off | `E/ostrich/OstrichAI.java`, `E/capybara/CapybaraAI.java`, `E/hedgehog/HedgehogAI.java` |

Not present in this scope: achievements (only vanilla breeding criteria via `finalizeSpawnChildFromBreeding`), crafting recipes, config, sex or gender, herd or pack logic, alarm calls, nests, genetics beyond the single jellyfish colour pick. Tests: none in these folders.

## Ten strongest ideas

1. **RB36** one path to a set of "head can reach it" stand cells for long-neck feeding.
2. **RB24** synchronised two-animal courtship behaviour with one side driving both, then gravid timer, then egg block.
3. **RB50** cheap soaring ring and cone-spiral dive by direct velocity steering, with client-side banking.
4. **RB121** expiring-danger-memory defence posture timed so the uncurl clip ends as the memory lapses.
5. **RB46** directional four-clip kick that only lands if the victim is still on that side.
6. **RB156** server-owned stroke phase with one entity event per cycle, thrust only in the stroke window.
7. **RB79** client-only idle fidgets (pecking) with zero network or server cost.
8. **RB78** ray-cast, height-checked, layered particle decals on the ground.
9. **RB151** spread costly path checks by `(gameTime + entityId) % 20`, and only path when a straight line fails.
10. **RB104** babies ride swimming adults with staggered dismount, and tamed parents pass ownership to young.
