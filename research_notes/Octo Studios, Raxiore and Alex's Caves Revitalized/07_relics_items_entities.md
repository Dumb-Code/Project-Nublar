# Relics 0.12.15 (NeoForge 1.21.1): items, entities, effects, blocks, tiles and data

Scope: `src/main/java/it/hurts/sskirillss/relics/{items,entities,effects,blocks,tiles}` and `src/main/resources/data`. Client code and the core API are catalogued elsewhere.

Files read: 109 (44 items, 21 entities, 10 effects, 1 block, 1 tile interface, 32 data files). Java was read with import, blank and brace-only lines stripped. Files not read: none.

Paths are relative to `src/main/java/it/hurts/sskirillss/relics/` unless they start with `src/`. Some rows cite the ability declaration or method start rather than the exact statement. Stat ranges read "rolled start range to fully levelled value". [inf] marks inference.

## 1. Status effects

Custom `MobEffect` classes. Behaviour is done in event handlers, not attribute modifiers.

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC1 | Anti-heal: the target cannot heal at all | Cancels every heal event while present; colour 0x6836AA family | effects/AntiHealEffect.java:23 | Gene or venom "coagulant block" debuff on a wound |
| LC2 | Bleeding: periodic health loss | Every 20 t, magic damage = min(10, current health x 0.05) | effects/BleedingEffect.java:20 | Raptor claw or bite bleed; percent damage scales to huge dinosaurs, cap stops one-shot |
| LC3 | Confusion: the player's movement inputs are reversed | Client-side only input flip | effects/ConfusionEffect.java:22 | Spitter venom or sedative side effect; poor fit for mobs (client input only) |
| LC4 | Temporary creative-style flight | Persistent tag `relics:flight_effect`; forces mayfly+flying each tick, fallDistance = 0; restores on expiry unless creative/spectator | effects/FlightEffect.java:12 | Poor fit: no flight need in a park; the tag-guarded restore idea suits any temporary ability grant |
| LC5 | Marker effect with no logic of its own | Glitch: only presence is tested by other code | effects/GlitchEffect.java:6 | Cheap "tagged" or "marked" state for tracking-dart targets, auto-expires and syncs for free |
| LC6 | Immortality: all incoming damage cancelled | Cancels the whole damage event | effects/ImmortalityEffect.java:19 | Short invulnerability for hatch, capture or cutscene windows (exclude void and /kill) |
| LC7 | Paralysis: the player cannot move, jump or sneak | Zeroes client movement input | effects/ParalysisEffect.java:22 | Tranquiliser stage for the player; for dinosaurs disable the brain/goals on the server instead |
| LC8 | Stun: clicks blocked, no block outline | Cancels attack/use input and block highlight | effects/StunEffect.java:31 | Stunned-by-roar or shock-prod state |
| LC9 | Stun: stars orbit above the victim's head | count = round(width x 10); ring radius (1 + count x 0.15) x 0.25; height = bbHeight + 0.25; angle = ticks/20 + 2pi i/n; bob = sin(ticks x 0.15 + 0.75 i) x 0.25 | effects/StunEffect.java:50 | Readable sedation/stun indicator sized by dinosaur width; cache the model once |
| LC10 | Stun: camera zooms in, then eases back | FOV factor 0.5, ramps back to 1 during the last 80 t | effects/StunEffect.java:93 | Tranquiliser-hit feedback with a visible recovery cue |
| LC11 | Tremor: the attacker's hits do nothing | Victim of the hit takes nothing when the attacker has Tremor | effects/TremorEffect.java:27 | "Terrified" debuff near a large predator |
| LC12 | Tremor: no item use, no block breaking, no clicks | Three separate event cancels | effects/TremorEffect.java:36 | Fear/panic state for guests or players |
| LC13 | Tremor: held hand shakes | offset = sin/cos(age x 20) x 0.01 | effects/TremorEffect.java:68 | Shaky aim when a tyrannosaur is close; very cheap |
| LC14 | Vanishing: entity and empty hand are not drawn | Cancels entity render and empty-hand render | effects/VanishingEffect.java:22 | Camouflage gene (chameleon splice); note AI must be told separately |

## 2. Items, blocks, tiles and shared item plumbing

The `blocks` folder holds only `PhantomBlock.java`, entirely commented out; `tiles` holds one interface.

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC15 | Items declare their own creative-tab entries | Each item implements a content interface and fills a constructor object (tab, visibility, stacks) | items/misc/ICreativeTabContent.java:1, items/misc/CreativeContentConstructor.java:1 | Keeps tab code beside each dart, tool or egg variant |
| LC16 | No re-equip hand animation when item data changes | shouldCauseReequipAnimation returns true only when the slot changes | items/relics/base/RelicItem.java:23 | Essential for dart gun, tracker or scanner that rewrite components every tick |
| LC17 | Shared base item: epic rarity, stack 1 | RelicItem default properties | items/relics/base/RelicItem.java:12 | Base class for unique park tools |
| LC18 | Worn item grants attributes and extra equipment slots from one place | Two overridable builders (attribute modifiers, slot modifiers); default multiply-total operation; per-slot attribute ids | items/relics/base/WearableRelicItem.java:34, items/relics/base/data/RelicAttributeModifier.java:1 | Keeper suit or lab-coat gear; needs an accessory API (poor fit otherwise) |
| LC19 | Global template registry for items | Static map from item to immutable template | items/relics/base/data/RelicStorage.java:1 | Poor fit: a static mutable map is inferior to a datapack registry |
| LC20 | Item levelling data template | Scaling model + initialCost 100, step 100, maxRank 5, rankupCost 2000 defaults; builder has toBuilder | items/relics/base/data/leveling/LevelingTemplate.java:14 | Field-scanner or dart-gun mastery track |
| LC21 | Two tiny enums for upgrade gem look | GemColor 7 values, GemShape 2 | items/relics/base/data/leveling/misc/GemColor.java:1 | Poor fit: cosmetic of their upgrade screen |
| LC22 | Per-item puzzle defined as a star map | Card 22x31, scale 5; star index+x+y; undirected links stored as (min,max) | items/relics/base/data/research/ResearchTemplate.java:1 | Genome-assembly minigame: link fragments to complete a sequence |
| LC23 | Puzzle layout has a content hash | Lazy murmur3_128 id of stars and links; used to drop stale saved progress [inf] | items/relics/base/data/research/ResearchTemplate.java:36 | Invalidate saved sequencing progress when a species' layout changes |
| LC24 | Loot placement is data on the item | List of entries (dimension, biome, table regexes, weight); converts to a config record so servers can edit | items/relics/base/data/loot/LootTemplate.java:1, items/relics/base/data/loot/LootEntry.java:1 | Amber, fossils and blueprints placed by regex, server-tunable |
| LC25 | Ready-made loot presets by biome keyword | WILDCARD, OVERWORLD, NETHER_LIKE (weight 500), THE_NETHER, END_LIKE, THE_END, DESERT, SAVANNA, FOREST, MOUNTAIN, AQUATIC, TROPIC, TAIGA, PLAINS, SWAMP, FROST, CAVE, SCULK, VILLAGE, BASTION, MINESHAFT; weights 100/300/500 | items/relics/base/data/loot/misc/LootEntries.java:6 | Fossil sites by habitat (aquatic, savanna, frost) that also match modded biomes |
| LC26 | Meatball food, cooked | nutrition 8, saturation 0.8; wolf and meat tags | items/CookedMeatballItem.java:12 | Carnivore feed item |
| LC27 | Meatball food, raw | nutrition 3, saturation 0.3 | items/RawMeatballItem.java:12 | Bait and carnivore feed |
| LC28 | Eating speed changes with worn gear | Use duration divided by the chef-hat multiplier; server notifies the hat when finished | items/CookedMeatballItem.java:18, items/CookedMeatballItem.java:29 | Perk or tool hooks on feeding; poor fit for dinosaur eating itself |
| LC29 | Golden tooth is piglin currency and crafting input | Uncommon; isPiglinCurrency true | items/GoldenToothItem.java:12 | Poor fit (piglin barter); tooth-to-resource drop idea works for shed dinosaur teeth |
| LC30 | Pet's remains revive it later | Component PET_BONE_DATA: entity_type, entity_data NBT, required_health, collected_health, owner UUID | items/PetBoneItem.java:114 | Store a lost dinosaur's genome and record for re-cloning |
| LC31 | Revival item use | Needs collected >= required; strips UUID, Pos, Motion, Rotation; full heal; TOTEM sound 0.8 vol 1.1 pitch; item consumed | items/PetBoneItem.java:29 | Incubator/re-clone step with proper NBT cleaning |
| LC32 | Revival progress shown on the item | 13 px bar, hue = progress/3; enchant foil when full | items/PetBoneItem.java:76 | DNA sample completeness bar on a vial |
| LC33 | Throwable XP bottle | Sound on throw; velocity 0.7, inaccuracy 1, pitch offset -20 | items/RelicExperienceBottleItem.java:28 | Throw arc for tranquiliser flask or bait |
| LC34 | Same bottle works from a dispenser | Implements ProjectileItem; foil | items/RelicExperienceBottleItem.java:54 | Dispenser support for darts or feed pellets (automated enclosure defences) |

## 3. Ability framework usage and loot/levelling patterns as used by items

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC35 | Each ability declares stats with min/max roll, scaling model and rounding, plus ranks that unlock sub-perks | Ranks 1, 3, 5 (some 7) gate perks; modes toggle enabled/disabled or variants | items/relics/ChorusStaffItem.java:64, items/relics/back/MidnightMantleItem.java:64 | Dart or gene stat rolls with quality tiers and unlockable traits |
| LC36 | Ability XP has named sources with per-source weights | Every ability grants XP only for its own use (hits, blocks blinked, damage) and records statistics metrics | items/relics/ClotOfTimeItem.java:63, entities/FallingStarShockwaveBlockEntity.java:37 | "Level by doing" for tools and keeper skills; metrics double as achievement counters |
| LC37 | Several worn copies of one ability combine by a stacking rule | Lookup by owner + item + ability returns entries; one controller entry, others mirrored | items/relics/necklace/JellyfishNecklaceItem.java:473 | Stacking rule for duplicate gene splices |

## 4. Astral Satchel (portable inner space)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC38 | Huge single-item storage with fixed caps | MAX_AMOUNT 1e9 per entry, DEFAULT_RADIUS 8, MERGE_RANGE 5, REACH_MULTIPLIER 2, MIN_ENTRY_GAP 1.3, PUSH_BOUNCES 3, RETURN_TIME 600 t | items/AstralSatchelItem.java:75 | DNA/sample bank in one item: counts, not stacks |
| LC39 | Ability stats and rank perks | Radius 8-12 up to threshold 4..48; cooldown 60 to 30 s; window scale 10-25 to 100 (step 5); immortality 1-3 to 7.5 s; ranks: 1 emergency exit, 3 storage management, 5 infinite stacks; loot End | items/AstralSatchelItem.java:85 | Template for an upgradeable specimen case |
| LC40 | Held slot resolution | Uses the locked slot if one is open, else the stacking lookup | items/AstralSatchelItem.java:173 | Guard against the player swapping the tool mid-menu |
| LC41 | Item cooldown kept in components, shown as bar | ASTRAL_SATCHEL_COOLDOWN and _DURATION, decremented in inventoryTick; bar colour 0x55AAFF, 13 px | items/AstralSatchelItem.java:197 | Per-item cooldown for dart gun reload (vanilla item cooldown is per item type) |
| LC42 | Withdrawal expiry pauses while the menu is open | On close, expiresAt shifted by time spent open | items/AstralSatchelItem.java:265 | Timers that must not run while a lab screen is open |
| LC43 | Opening the item moves the camera into a private space and restores it on close | Return position stored in ASTRAL_SATCHEL_RETURN_POSITION | items/AstralSatchelItem.java:298 | Inside-the-amber or DNA-viewer scene without a new dimension |
| LC44 | Server validates client camera position | Reject non-finite; clamp to radius - 1 | items/AstralSatchelItem.java:361 | Always validate client camera or cursor positions from screens |
| LC45 | Refuses contents that would corrupt the save | Encodes entries to NBT, writes to a buffer bounded at default quota - 1, reads back with depth limit MAX_DEPTH - 13; message `relics.message.astral_satchel.contents_too_large` | items/AstralSatchelItem.java:381 | Hard protection for any item or entity that stores other items or dinosaur NBT |
| LC46 | Position clamp helper | Keeps entries inside the sphere | items/AstralSatchelItem.java:406 | Keep placed specimen markers inside a viewer volume |
| LC47 | Server owns thrown-entry flights, clients are told the motion | Flight list server side; S2CAstralSatchelMotion packet | items/AstralSatchelItem.java:438 | Server-authoritative UI physics |
| LC48 | Thrown entries auto-merge with a matching item nearby | Same item within MIN_ENTRY_GAP when flight ends | items/AstralSatchelItem.java:449 | Auto-stacking in a free-form sample board |
| LC49 | Free drop spot search | Spiral rings step 1.4, ring x 6 samples, keeps the candidate with the largest gap | items/AstralSatchelItem.java:501 | Spawn or placement spot search for eggs, hatchlings, markers |
| LC50 | Merge request validated | Same components, distance <= MERGE_RANGE + 0.5, amount limit | items/AstralSatchelItem.java:548 | Server re-check of every menu action |
| LC51 | 2D screen point mapped into a 3D sphere | Screen (u,v) disc-to-square mapping; depth clamped by sqrt((1-x^2)(1-y^2)) | items/AstralSatchelItem.java:593 | Radar/tracker screen to world direction maths |
| LC52 | Move, split and distribute entry operations | Server-side handlers per action | items/AstralSatchelItem.java:604 | Sample splitting between vials |
| LC53 | Store action checks slot and pickup permission | Server validates slot and mayPickup | items/AstralSatchelItem.java:660 | Same checks for any lab inventory packet |
| LC54 | Deposit at aimed entry re-checks the taken result | Verifies safeTake return before adding | items/AstralSatchelItem.java:753 | Prevents duplication |
| LC55 | Store and withdraw chime | AMETHYST_BLOCK_CHIME vol 0.6, pitch 1.4 store, 0.8 withdraw | items/AstralSatchelItem.java:820 | Two pitches of one sound as in/out feedback |
| LC56 | Double-click collects matching items | Two passes | items/AstralSatchelItem.java:839 | Inventory convenience |
| LC57 | Hotbar number-key swap | Server swap handler | items/AstralSatchelItem.java:895 | Inventory convenience |
| LC58 | Take actions include creative clone and throw | CLONE creative only, THROW | items/AstralSatchelItem.java:941 | Permission-gated actions |
| LC59 | Bulk withdraw with full-inventory notice | Sends an inventory-full packet | items/AstralSatchelItem.java:982 | Clear failure feedback |
| LC60 | Anti-farm XP ledger | ASTRAL_SATCHEL_WITHDRAWALS: item to (amount, expires = open + 600 t); re-storing what you took gives no XP; XP = newly added x 0.1 | items/AstralSatchelItem.java:1044 | Stops loop farming of DNA sequencing or feeding XP |
| LC61 | Thrown-entry path bounces inside the sphere | Ray length 6-7, up to 3 bounces, remaining x 0.6 after each; exit t = -p.d + sqrt(max((p.d)^2 - (p^2 - R^2), 0)) | items/AstralSatchelItem.java:1091 | Ricochet maths for dart or ball in a dome enclosure |
| LC62 | Entries push each other apart | Push step on collision | items/AstralSatchelItem.java:1122 | Poor fit: UI flourish only |
| LC63 | Flight easing | Thrown 0.9 s ease-out cubic; slide 1.25 s critically damped 1 - e^(-6p)(1+6p), normalised; first segment arc adds min(seg,4) x 0.45 x t(1-t) | items/AstralSatchelItem.java:1152 | Easing curves for HUD and camera moves |
| LC64 | Config codec accepts the old format | Codec.withAlternative maps old single float to new scale record; base 11x6 | items/AstralSatchelItem.java:1217 | Save migration when a component changes shape |
| LC65 | Entry record codec | id UUID, stack count 1, position Vec3, amount 1..1e9 | items/AstralSatchelItem.java:1264 | Store (prototype stack, big count, id) instead of many stacks |
| LC66 | Item is locked while its space is open | Blocks hand swap, slot clicks and all world interactions | items/AstralSatchelItem.java:1299 | Lock the held tool during a scan or lab screen |
| LC67 | Sparse ticking | Every 2 t unless flights exist; movement XP at 1/s only if the camera moved | items/AstralSatchelItem.java:1346 | Throttle plus activity gate for passive XP |
| LC68 | State reset on login, logout, respawn and dimension change | Four events close the space | items/AstralSatchelItem.java:1389 | Never leave a player stuck in a camera or scan mode |
| LC69 | Lethal hit ejects the player and saves them | LOWEST priority: cancel death, health 1, immortality, cooldown, close packet | items/AstralSatchelItem.java:1393 | Keeper "panic button" gear against dinosaur attacks |
| LC70 | Right-click enters the space on the client | Client-only entry | items/AstralSatchelItem.java:1442 | Open a viewer from the item |

## 5. Chorus Staff (blink)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC71 | Blink to the aimed point | Distance 10-15 up to 30; charges 3-5 up to 40; cooldown 30-15 down to 5 s (min 1) | items/relics/ChorusStaffItem.java:64 | Keeper or grapple escape tool |
| LC72 | Rank 1 flicker: hunters lose you | Mobs within 32 that target you drop the target | items/relics/ChorusStaffItem.java:297 | Smoke-flare or scent-masking tool against predators |
| LC73 | Rank 3 safe fall | Component CHORUS_STAFF_SAFE_FALL; next fall damage 0; only one staff armed | items/relics/ChorusStaffItem.java:381 | One-shot landing forgiveness flag |
| LC74 | Rank 5 ascent through ceilings | Searches up through blocks to first 2-air gap within remaining range | items/relics/ChorusStaffItem.java:184 | Safe-position search for teleporting an escaped dinosaur back into its pen |
| LC75 | Charges refill one per cooldown | Component CHORUS_STAFF_CHARGE; refill when tickCount % (cooldown x 20) == 0 | items/relics/ChorusStaffItem.java:342 | Dart magazine auto-refill (use stored timestamps instead) |
| LC76 | Blink ray keeps momentum | Collider clip; if no block hit, impulse look x (1.25 + min(known speed, 5)); if block below hit is not solid, drop 1 | items/relics/ChorusStaffItem.java:64 | Momentum-preserving dash |
| LC77 | Trail then teleport one tick later | Wobbled points one per block, amplitude 1 + 0.5 sin(t pi); 12 sub-particles per segment; motion packet sent twice 1 t apart | items/relics/ChorusStaffItem.java:64 | Telegraph then move; send one path packet, not many particles |
| LC78 | Blink screen feedback | Shake amplitude 0.2 for 5 t, or FOV amplitude 0.35 for 10 t speed 2; chromatic aberration 0.075 for 10 t | items/relics/ChorusStaffItem.java:64 | Dart impact or sedation screen feedback |
| LC79 | Charge bar on item | Hue = charge/max/3; max damage = max charge | items/relics/ChorusStaffItem.java:359 | Ammo bar on the dart gun |

## 6. Clot of Time (rewind)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC80 | Hold to retrace your own path | Rewind history 3-5 up to 30 s; use pose BLOCK, duration 72000 | items/relics/ClotOfTimeItem.java:63 | Security-camera style replay of a dinosaur escape (poor fit as player time travel) |
| LC81 | Path recorded only when the block position changes | CLOT_OF_TIME_PATH: x,y,z,yaw,pitch,health,dimension; ring buffer length = seconds x 20; cursor component CLOT_OF_TIME_REWIND_CURSOR | items/relics/ClotOfTimeItem.java:137, items/relics/ClotOfTimeItem.java:405 | Tracking-tag breadcrumb trail with almost no writes while standing still |
| LC82 | Accelerating rewind speed | 1.05 + min(3, ticks x 0.01) points per tick | items/relics/ClotOfTimeItem.java:209 | Fast-forward scrubber for tracker playback |
| LC83 | Smooth path playback | Catmull-Rom position and look vector; teleport if step > 16 blocks else moveTo; stops after crossing a dimension | items/relics/ClotOfTimeItem.java:227, items/relics/ClotOfTimeItem.java:425 | Smooth replay or cinematic camera along recorded points |
| LC84 | Cooldown equals the time you used | Cooldown = ticks rewound, then counts down | items/relics/ClotOfTimeItem.java:509 | Fair cooldown for variable-length tools |
| LC85 | Rank 1 invulnerable while rewinding | Damage cancelled during use | items/relics/ClotOfTimeItem.java:456 | Poor fit: player-only protection |
| LC86 | Rank 3 oblivion | Mobs within 16 lose target | items/relics/ClotOfTimeItem.java:500 | Aggro reset tool |
| LC87 | Rank 5 health rewind | Raise health to the recorded value, never lower | items/relics/ClotOfTimeItem.java:336 | Poor fit: time magic; "never lower" clamp is reusable for heal stations |
| LC88 | Spark ring particles | 6-point rotating ring per 2-5 substeps, hue from 0.58, sent as packets | items/relics/ClotOfTimeItem.java:292 | Scanner-ring effect; spawn it client-side |
| LC89 | Camera smoothing per render frame | Rotation lerp 0.45, setPos each frame | items/relics/ClotOfTimeItem.java:552 | Frame-rate smoothing for forced camera motion |
| LC90 | XP for using | 1/20 per tick | items/relics/ClotOfTimeItem.java:63 | Trickle XP while a tool runs |

## 7. Rider Flute (mounts in an item)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC91 | Stores ridden mounts inside the item and releases them | Slots 1-2 up to about 4; heal 0.05-0.1 to 0.5 HP/s; damage resistance 5-10% to 50% | items/relics/RiderFluteItem.java:72 | Capture crate or transport tranquiliser case for small dinosaurs |
| LC92 | Rank 1 regeneration of stored mounts | Heals stored entities | items/relics/RiderFluteItem.java:203 | Vet bay: stored dinosaurs recover over time |
| LC93 | Rank 3 recall | Every 20 t, deployed mount farther than 16 blocks is stored again | items/relics/RiderFluteItem.java:254 | Automatic recall of a tagged dinosaur that strays |
| LC94 | Rank 5 shared resistance | Reduces damage to rider or mount | items/relics/RiderFluteItem.java:802 | Armoured saddle |
| LC95 | Stored entity format | saveWithoutId minus UUID, Pos, Motion, Rotation; record(entity_type, entity_data, deployed_uuid); components RIDER_FLUTE_SLOTS and _SELECTED_SLOT_INDEX | items/relics/RiderFluteItem.java:878 | Canonical "boxed dinosaur" format |
| LC96 | Release and catch | Released at player with velocity = look; caught by interact or while riding; sneak release is permanent | items/relics/RiderFluteItem.java:473, items/relics/RiderFluteItem.java:532, items/relics/RiderFluteItem.java:551 | Deploy and recapture controls |
| LC97 | Only your tamed or saddled mounts | Ownership or saddle check | items/relics/RiderFluteItem.java:394 | Permission check before boxing a park animal |
| LC98 | Catch and release sounds | CHICKEN_EGG catch, BEEHIVE_EXIT release vol 0.9/1 | items/relics/RiderFluteItem.java:473 | Reuse vanilla sounds as capture feedback |
| LC99 | Sneak+scroll cycles the stored slot | C2SCycleRiderFluteSlot packet, action-bar message | items/relics/RiderFluteItem.java:851 | Cycle dart type or stored specimen |
| LC100 | Tooltip shows stored animals with hearts without creating entities | Reads NBT only; selected entry blinks while ticks % 30 <= 15 | items/relics/RiderFluteItem.java:602 | Vial or crate tooltip listing species and health cheaply |
| LC101 | XP while riding | Movement x 0.025 | items/relics/RiderFluteItem.java:72 | Riding skill progression |

## 8. Shield of Retaliation (parry)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC102 | Timed parry stats | Window 0.5-0.75 to 1.5 s; extension 0.5-0.75 to 2.5 s; cooldown 1.5-1 to 0.25 s; stun 0.5-1 to 2.5 s in radius 1-2.5 to 5 | items/relics/ShieldOfRetaliationItem.java:84 | Riot shield against charging dinosaurs |
| LC103 | Missed parry is punished | Next hit +100-75% down to +10% damage for 5-3.5 down to 1 s | items/relics/ShieldOfRetaliationItem.java:84, items/relics/ShieldOfRetaliationItem.java:873 | Risk/reward on a timed defence |
| LC104 | Only the front half is protected | Hemisphere test on attack direction | items/relics/ShieldOfRetaliationItem.java:287 | Directional block against bites |
| LC105 | Recoil scales with damage | 0.18 + clamp(sqrt(damage) x 0.13, 0, 1.65), sent as motion packet | items/relics/ShieldOfRetaliationItem.java:321 | Charge impact pushback that stays bounded for huge hits |
| LC106 | Rank 1 projectile capture | Projectiles held in front (offsets forward 0.75..2.25, right +-1.35, up +-0.9), no gravity, repositioned each tick and each frame; component CAPTURED_PROJECTILES | items/relics/ShieldOfRetaliationItem.java:382, items/relics/ShieldOfRetaliationItem.java:661 | Catch a spitter's venom blob on the shield |
| LC107 | Proactive catch box | Sweep from eye to 1.4 ahead inflated 1.25/1/1.25, search inflate 12 | items/relics/ShieldOfRetaliationItem.java:442 | Catch fast projectiles before they collide |
| LC108 | Release volley | Aim ray 64 blocks (block and entity), speed 3.5, owner changed; persistent double `relics:shield_of_retaliation_projectile_damage` multiplies damage (+25-50% to 250%) then removed | items/relics/ShieldOfRetaliationItem.java:573, items/relics/ShieldOfRetaliationItem.java:796 | Return-to-sender; one-shot damage multiplier stored on the projectile |
| LC109 | Rank 3 stun on parry | Stuns front targets nearby | items/relics/ShieldOfRetaliationItem.java:507 | Shock shield stuns an attacking carnivore |
| LC110 | Rank 5 guard stays up after a block | No drop on success | items/relics/ShieldOfRetaliationItem.java:84 | Upgrade perk |
| LC111 | Feedback scales with captured count | Shake 0.15 + min(n x 0.05, 0.25) for 10 t speed 2.5; chromatic 0.025 + min(n x 0.025, 0.1) fade 2/2; three own sounds (projectile, release, deflect) | items/relics/ShieldOfRetaliationItem.java:573 | Impact feedback scaling with hit strength |
| LC112 | Release packet retried | Client resends C2SShieldOfRetaliationRelease for 5 t after key up | items/relics/ShieldOfRetaliationItem.java:899 | Robust key-release handling (better: server-side timeout) |
| LC113 | Cooldown/parry state in components | COOLDOWN(_DURATION), PARRY_TICKS, PARRY_DURATION, PARRY_SUCCEEDED, MISSED, MISSED_TICKS, RELEASE_LOCKED | items/relics/ShieldOfRetaliationItem.java:71 | Explicit parry state machine |
| LC114 | XP from blocking | random x damage | items/relics/ShieldOfRetaliationItem.java:287 | Poor fit: random XP feels noisy |
| LC115 | Loot placement | Nether-like and Nether | items/relics/ShieldOfRetaliationItem.java:84 | Loot table choice |

## 9. Sphere of Self Sacrifice (blood magic)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC116 | Spend health for stacks that heal back | Cost 33% max health (magic, never below 1); stacks 1-2 to about 10 (logarithmic); each heals 2x cost over 200 t | items/relics/SphereOfSelfSacrifice.java:57, items/relics/SphereOfSelfSacrifice.java:156 | Poor fit: blood magic; the "pay now, refund later" heal curve suits a stimulant syringe |
| LC117 | Stack refresh and overflow | Adding refreshes all timers, drops the oldest | items/relics/SphereOfSelfSacrifice.java:138 | Sedative dose stacking rule |
| LC118 | Back-loaded heal curve | per tick = total x p^3 / ((n+1)^2/(4n)), p = (elapsed+1)/n | items/relics/SphereOfSelfSacrifice.java:328, items/relics/SphereOfSelfSacrifice.java:338 | Delayed-action sedative or antidote curve |
| LC119 | Healing entry codec | heal_per_tick, remaining_ticks, optional total_ticks | items/relics/SphereOfSelfSacrifice.java:310 | Optional field keeps old saves loading |
| LC120 | Rank 1 resistance per stack | 1-2.5% to about 5% per stack | items/relics/SphereOfSelfSacrifice.java:386 | Stacking armour buff |
| LC121 | Rank 3 salvo | Sneak-use: ray 64 for a non-allied living target; one homing projectile per stack, ring radius 0.6 behind eye 0.75, launched 2 t apart, damage = remaining heal | items/relics/SphereOfSelfSacrifice.java:170 | Multi-dart volley at a locked target |
| LC122 | Rank 5 salvation | If a hit exceeds the cost and a stack slot is free, damage is clamped to the cost and a stack added | items/relics/SphereOfSelfSacrifice.java:351 | Damage cap gear against one-shot attacks |
| LC123 | Item bar | Hue by stacks | items/relics/SphereOfSelfSacrifice.java:52 | Charge display |

## 10. Ghostly Mantle

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC124 | Fog trail ability stats | Duration 3-5 to 15 s; radius 0.5-1 to 2.5; air loss 1-2 to 10 per tick; suffocation damage +10-25% to 100%; tremor 1-2 to 5 s; modes enabled/disabled; loot Nether | items/relics/back/GhostlyMantleItem.java:60 | Gas-emitting gene or gas-grenade stats |
| LC125 | Trail is laid by distance walked, not time | One cloud every radius of travel, at most 8 per tick, ignores teleports > 16 blocks; snaps to ground with search depth from jump strength and simulated gravity (step 0.25, max 3) | items/relics/back/GhostlyMantleItem.java:295 | Scent trail for trackers or dung/pheromone trail; even spacing at any speed |
| LC126 | Exposure credit counted once per tick across copies | Record(ownerId, tick, targetIds) | items/relics/back/GhostlyMantleItem.java:384 | Dedupe XP when several area sources overlap |
| LC127 | Fog boosts suffocation damage | Persistent tags `relics:ghostly_mantle_fog_suffocation_damage` and `_until` checked on in-wall damage | items/relics/back/GhostlyMantleItem.java:517 | Short-lived per-target modifier with an expiry stamp |
| LC128 | Gaze ability stats (level 5) | Range 5-10 to 30; charges 1-3 to 10; weakness 0.5-1% to 7.5% per charge; damage +1-2.5% to 15% (rank 3) | items/relics/back/GhostlyMantleItem.java:120 | Intimidation stat for alpha predators |
| LC129 | Being looked at builds charges | Each 20 t an enemy looks (dot > 0.85 and line of sight) +1; decays 1 per 20 t unseen; component map uuid to (charges, look_ticks, decay_ticks) | items/relics/back/GhostlyMantleItem.java:414 | Predator stalking/stare-down meter; dinosaur notices being watched |
| LC130 | Charges weaken that attacker and boost you | Incoming reduced per charge; dread rank adds your damage by total charges | items/relics/back/GhostlyMantleItem.java:590 | Confidence/fear mechanic |
| LC131 | Death escape (level 10) stats | Cooldown 125-100 to 25 s; duration 1-3 to 10 s; damage 50-100% to 1000% | items/relics/back/GhostlyMantleItem.java:171 | Poor fit: cheat-death magic |
| LC132 | Death turns into flight and immortality | Death cancelled, both effects applied; XP = 5% of a level | items/relics/back/GhostlyMantleItem.java:613 | Emergency evacuation gear |
| LC133 | Rank 5 reprisal marks the killer | One-time bonus damage mark set | items/relics/back/GhostlyMantleItem.java:531 | Grudge memory: dinosaur remembers who hurt it |

## 11. Glitchy Mantle

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC134 | Attacks miss and the attacker is disoriented | Miss 10-25% to 50%; rank 1 spins attacker to random yaw, mob drops target and paths 3 blocks that way; Glitch 10 t | items/relics/back/GlitchyMantleItem.java:56, items/relics/back/GlitchyMantleItem.java:515 | Decoy or dazzle effect that visibly breaks a carnivore's attack |
| LC135 | Decoy copies of you (level 5) stats | Interval 15-10 to 2.5 s; life 2.5-5 to 10 s; stun 0.5-1 to 5 s in radius 1-3 to 5 | items/relics/back/GlitchyMantleItem.java:81 | Holographic lure to draw dinosaurs |
| LC136 | Decoy copies pose and facing | Spawned 0.95 blocks behind the player with copied rotations | items/relics/back/GlitchyMantleItem.java:81 | Animatronic/hologram decoy; see entity section |
| LC137 | Rank 3 echo strikes | Each own decoy within reach x (0.25-0.5 to 2.5) repeats your hit; ThreadLocal recursion guard; i-frames reset | items/relics/back/GlitchyMantleItem.java:512, items/relics/back/GlitchyMantleItem.java:605 | Recursion guard for any damage that triggers damage |
| LC138 | Walk on air (level 10) | Collision on air via mixin; standing still on air for 1-3 to 10 s forces a fall; fall damage +250-200% down to +25% | items/relics/back/GlitchyMantleItem.java:161, items/relics/back/GlitchyMantleItem.java:383 | Poor fit: parkour magic |
| LC139 | Rank 5 phase through blocks | Phase time 2.5-5 to 10 s; over limit rolls back to last safe position with ENDERMAN_TELEPORT | items/relics/back/GlitchyMantleItem.java:469 | Rollback-to-safe-position for dinosaurs stuck in walls |
| LC140 | Phasing cancels suffocation and the block overlay | Damage and screen overlay events cancelled | items/relics/back/GlitchyMantleItem.java:566, items/relics/back/GlitchyMantleItem.java:657 | Same two cancels for large-entity stuck recovery or ride camera |
| LC141 | Electric synergy between two items | Damage 2.5..10 comes from pairing with the jellyfish necklace | items/relics/back/GlitchyMantleItem.java:161 | Gene synergy: two splices unlock a third effect |
| LC142 | Ten ability state components | STAND_TICKS, FORCED_FALL(_PENDING,_START_Y), PHASE_TICKS, LAST_AIR_TICK, LAST_PHASE_TICK, LAST_SAFE_POS, ILLUSION_COOLDOWN | items/relics/back/GlitchyMantleItem.java:338 | Shows the cost of putting movement state on an item; use entity data |

## 12. Leafy Mantle

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC143 | Hide in leaves to heal | Progress 0-10 while the bbox is in leaves; jump climbs at 0.25 (client); heal 0.1-0.25 to 2.5/s; cooldown 15-10 to 5 s after any interaction or hurt | items/relics/back/LeafyMantleItem.java:59, items/relics/back/LeafyMantleItem.java:431 | Ambush predators hiding in vegetation: same hide meter and break conditions |
| LC144 | Full hide grants bonus absorption | MAX_ABSORPTION modifier id `leafy_mantle/absorption` 1-3 to 20 (rank 3) | items/relics/back/LeafyMantleItem.java:289 | Temporary bonus pool via removable modifier |
| LC145 | Rank 5 disappearance | Vanishing effect while hidden | items/relics/back/LeafyMantleItem.java:59 | Camouflage gene |
| LC146 | No fall damage onto leaves | Fall event cancelled | items/relics/back/LeafyMantleItem.java:317 | Arboreal gene (microraptor, climbing) |
| LC147 | Leaves shield you from death (level 5) | Radius 5-10 to 25 cube; heal 0.5-1 to 5 per leaf; damage 0.5-1 to 5; paralysis 0.5-1 to 5 s (rank 1); takes nearest leaf blocks, each flies to you after rand(10) t; damage capped to health - 0.1 | items/relics/back/LeafyMantleItem.java:102, items/relics/back/LeafyMantleItem.java:332 | Poor fit: eats world leaves; the sorted-nearest-blocks then staggered-flight trick suits herbivore foraging visuals |
| LC148 | Components and loot | LEAFY_MANTLE_HIDING, _PROGRESS, _INVISIBILITY_COOLDOWN; loot Forest, Tropic | items/relics/back/LeafyMantleItem.java:59 | Habitat-themed loot |

## 13. Midnight Mantle

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC149 | Item levels much slower than others | Levelling 1000/100, maxRank 7 | items/relics/back/MidnightMantleItem.java:64 | Endgame tool curve |
| LC150 | Moon-phase stat mode | Full moon: attack and speed 25-50% to 250%; new moon: max health and regen 25-50% to 150%; rank 1 switch boost 10-25% to 150% for 5-10 to 120 s | items/relics/back/MidnightMantleItem.java:64, items/relics/back/MidnightMantleItem.java:623 | Nocturnal/diurnal gene or lunar breeding bonus |
| LC151 | Effect strength from circular moon distance | 0 in daytime; else 1 - circular phase distance/4 (target 0 full, 4 new) | items/relics/back/MidnightMantleItem.java:378 | Smooth activity rhythm for species instead of on/off |
| LC152 | Attributes rebuilt every tick | Remove and add each tick | items/relics/back/MidnightMantleItem.java:445 | What NOT to do: update only when the value changes |
| LC153 | Invisibility in the dark (level 5) | Light threshold 10-25% to 75%; cooldown 15-10 to 1 s; strike +25-50% to 250% | items/relics/back/MidnightMantleItem.java:137 | Night stalker stealth |
| LC154 | Effective light formula | ((1 - skyDarken/11) x sky light + block light) / 15 | items/relics/back/MidnightMantleItem.java:410 | One light value for dinosaur vision, stealth and activity |
| LC155 | Cooldown frozen while watched | No progress while a mob within 16 targets you with line of sight | items/relics/back/MidnightMantleItem.java:465 | Ambush ability only recharges when unseen |
| LC156 | Star mines around you (level 10) | Chance on hurt 10-20% to 90%; spawn radius 5-7 to 25; tremor 0.25-1 to 10 s; blast 0.5-1 to 7.5, damage 1-5 to 50; life 10-15 to 120 s; rank 5 stun 1-2.5 to 10 s | items/relics/back/MidnightMantleItem.java:185, items/relics/back/MidnightMantleItem.java:631 | Proximity flare/shock mines around an enclosure |
| LC157 | Meteor on hit (level 15) | Chance 10-25% to 75%; radius 1-2 to 10; damage 25-50% to 500% of hit; stun 0.25-0.5 to 10 s; rank 7 bounce 5-15% to 50%; spawns 25-49 up, +-10, only with a clear ray, speed 2; cooldown 20 t | items/relics/back/MidnightMantleItem.java:260, items/relics/back/MidnightMantleItem.java:676 | Air-dropped supply or tranquiliser strike; clear-sky ray check before spawning from above |
| LC158 | Loot | The End, End-like | items/relics/back/MidnightMantleItem.java:64 | Loot placement |

## 14. Belts

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC159 | Belt grants extra charm slots | Slots = stat amount; transient modifier `belt_slot_stacking` recomputed on equipment and research change events | items/relics/belt/SlotBeltItem.java:28 | Accessory system only (poor fit without one); event-driven recompute is the reusable part |
| LC160 | Hunting belt: pack damage and pet radius | Slots 1-2 to 12; pet damage +25-50% to 300%; radius 3-5 to 15; boosted through OwnableEntity check | items/relics/belt/HuntingBeltItem.java:51, items/relics/belt/HuntingBeltItem.java:148 | Handler bonus for tamed raptor pack within radius |
| LC161 | Pack resistance | 1-5% to 10% per nearby pet, max 5 pets, cap 90%; rank removes pet i-frames ("relentless") | items/relics/belt/HuntingBeltItem.java:66, items/relics/belt/HuntingBeltItem.java:160 | Pack-size defence bonus with cap |
| LC162 | Pet death drops a revival bone | Saves NBT, clears normal drops through persistent tag `relics:hunting_belt_bone_drop` | items/relics/belt/HuntingBeltItem.java:257, items/relics/belt/HuntingBeltItem.java:309 | Drop a genome sample when your dinosaur dies, without duping loot |
| LC163 | Owner kills feed the bones | Victim max health added to required pool; revival cost 10x-7.5x down to about 1x base health; server blacklist config | items/relics/belt/HuntingBeltItem.java:234, items/relics/belt/HuntingBeltItem.java:257 | Earn re-cloning progress through play; blacklist config for bosses |
| LC164 | Kinetic belt: hold jump to glide | Gravity reduced by 25-35% to 100% (cap 0.9) as ADD_MULTIPLIED_TOTAL; client detects key, C2SSetActive; component KINETIC_BELT_ACTIVE | items/relics/belt/KineticBeltItem.java:58 | Parachute or pterosaur glide handling |
| LC165 | Glide bonuses | Projectile damage +10-25% to 250%; resistance 5-15% to 75%; rank 1 no fall damage | items/relics/belt/KineticBeltItem.java:73, items/relics/belt/KineticBeltItem.java:363 | Sniping from a gyrocopter perch |
| LC166 | Fall distance bleeds off while gliding | fallDistance decays with sqrt((7.5 - vy)/7.25) per tick; component _LANDED | items/relics/belt/KineticBeltItem.java:276, items/relics/belt/KineticBeltItem.java:353 | Fair fall damage after a glide |
| LC167 | Wingtip spark trails | Two points +-0.4 to the sides, lag 0.3-0.85, spawn step 0.075, client-only particles | items/relics/belt/KineticBeltItem.java:299 | Pterosaur wingtip trails computed on the client |
| LC168 | Electric wake synergy | Chain entity segments linked to previous one (>=1 and <=100 sqr apart); id in KINETIC_BELT_LAST_ELECTRICITY_ID; damage 1..5, life 2..10 | items/relics/belt/KineticBeltItem.java:195 | Electric fence drawn between moving nodes |
| LC169 | Belt loot | Hunting: Village; Kinetic: The End, End-like | items/relics/belt/HuntingBeltItem.java:51, items/relics/belt/KineticBeltItem.java:58 | Loot placement |

## 15. Experience Disperser (charm)

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC170 | Shares item XP with other worn items | Share 5-15% to 100%; same-item bonus 15-25% to 100% (rank 1); ignores its own `dispersion`/`trigger` sources to stop recursion | items/relics/charm/ExperienceDisperserItem.java:41, items/relics/charm/ExperienceDisperserItem.java:101 | XP sharing between keeper tools; source tag as recursion guard |
| LC171 | Skims player XP orbs | Player XP ratio 2.5-5% to 50% (rank 3); subtracts from orb value | items/relics/charm/ExperienceDisperserItem.java:101 | Poor fit: taxes vanilla XP |
| LC172 | Fractional XP accumulator | Only whole-unit deltas are credited to the metric | items/relics/charm/ExperienceDisperserItem.java:261 | Accumulate fractional research points without rounding loss |
| LC173 | Loot everywhere; rank 5 max level | WILDCARD | items/relics/charm/ExperienceDisperserItem.java:41 | Universal rare loot |

## 16. Feet

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC174 | Cut Glass Boot: carry fluids and walk on them | Capacity 1-5 to 50 buckets; 1-2 to 10 fluid types; speed 1-5% to 10% per stored bucket unit; maxRank 0; loot Aquatic | items/relics/feet/CutGlassBootItem.java:85 | Poor fit: fluid walking; multi-fluid storage could suit an incubator/feeder |
| LC175 | Stands on stored fluid | Cancels fluid collision unless sneaking or already inside | items/relics/feet/CutGlassBootItem.java:705 | Water-running gene (basilisk-like small theropods) |
| LC176 | Speed blends in and out | 0..20 t ramp; components CUT_GLASS_BOOT_SPEED_BLEND/_BONUS; -50% base penalty on fluid | items/relics/feet/CutGlassBootItem.java:85, items/relics/feet/CutGlassBootItem.java:492 | Ramp speed changes instead of snapping |
| LC177 | Scoop and place fluids with use | 1000 mB, BucketPickup/LiquidBlock, vaporise in nether, mayUseItemAt check | items/relics/feet/CutGlassBootItem.java:379 | Protection-respecting fluid tool |
| LC178 | Fluid handler capability on the item | IFluidHandlerItem | items/relics/feet/CutGlassBootItem.java:766 | Compatibility: expose tanks to other mods |
| LC179 | Tooltip fluid bar | 160x16 tiled fluid sprites with flask overlay; sneak+scroll selects | items/relics/feet/CutGlassBootItem.java:510 | Tank/serum tooltip |
| LC180 | Roller Skate: speed builds while sprinting | 10-25% to 250% over 100 t (ROLLER_SKATE_DURATION); step height +0.6-1 to 3 (rank 1) | items/relics/feet/RollerSkateItem.java:49 | Run-up charge gene for gallimimus; step height for big dinosaurs |
| LC181 | Momentum resistance | 10-25% to 100% (rank 3) | items/relics/feet/RollerSkateItem.java:49 | Cap below 100% |
| LC182 | Sharp turns throw sparks | speed > 0.25 and input dot motion < 0.75: client sends C2SCreateSpark x clamp(speed x 10, 1, 20); sparks 1-2.5 to 10 damage, ignite 1-2 to 10 s (rank 5) | items/relics/feet/RollerSkateItem.java:49, items/relics/feet/RollerSkateItem.java:223 | Skid dust on hard turns (make it pure client visual) |
| LC183 | Low friction while skating | Friction 0.6 to 1.0; speed factor forced to 1 (ignores soul sand) | items/relics/feet/RollerSkateItem.java:256 | Terrain-penalty immunity gene |
| LC184 | Springy Boot: leap backward-up | Power 50-75% to 200%; dir = (-look.x, max(look.y,0), -look.z) + 0.5 up, normalised; motion packet; cooldown 5 t; SPRING_BOING vol 5 pitch 0.5; rank 1 disappearance | items/relics/feet/SpringyBootItem.java:54, items/relics/feet/SpringyBootItem.java:185 | Pounce launch for small predators or evasive jump |
| LC185 | Landing dust disc | 12 + ceil(power x 5) fog particles, radius max(1.1, power x 0.85), surface Y search +-4 | items/relics/feet/SpringyBootItem.java:255 | Footfall/landing dust for heavy dinosaurs |
| LC186 | Chained bounces raise damage | damage = base x (1 + leaps x 5-15% to 50%); radius 1-3 to 10; damage 2.5-5 to 30; stun 0.25-0.5 to 5 s; ranks 3 strike, 5 shockwave; SPRINGY_BOOT_LEAPS | items/relics/feet/SpringyBootItem.java:54 | Trample combo damage for a charging dinosaur |

## 17. Head

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC187 | Chef Hat: kills drop food | Chance 10-15% to 75%; cooked if fire, fire aspect or rank 5; loot Village | items/relics/head/ChefHatItem.java:38, items/relics/head/ChefHatItem.java:141 | Carcass-to-meat drop rule for feed supply |
| LC188 | Food heals extra and faster | Heal 1-2 to 10 (x2 cooked); eats 3x faster per hat | items/relics/head/ChefHatItem.java:38 | Poor fit: player food buff |
| LC189 | Piglin Mask: faction neutrality | Piglins neutral; rank 1: piglins within 32 with line of sight attack your target or attacker via ANGRY_AT memory + setTarget | items/relics/head/PiglinMaskItem.java:50, items/relics/head/PiglinMaskItem.java:268 | Command calls: trained pack assists the handler through brain memories (SmartBrainLib) |
| LC190 | Better bartering | Trades 1-3 to 11.75; items 1-4 to 64 (rank 3) | items/relics/head/PiglinMaskItem.java:69 | Poor fit: piglin barter |
| LC191 | Looting teeth from kills (level 5) | Chance 10-15% to 75%; rolls = ceil(maxHealth / (10-7.5 to 2.5)); spawns a tooth pickup per roll | items/relics/head/PiglinMaskItem.java:105, items/relics/head/PiglinMaskItem.java:268 | Trophy/sample drop count scales with animal size |
| LC192 | Tooth stacks give frenzy | Attack damage 0.5-1% to 3%, attack speed 0.5-1% to 7% per stack; max 32, x3 at max; decays 1/s after 5-10 to 30 s; loot Bastion | items/relics/head/PiglinMaskItem.java:201 | Blood-frenzy meter for carnivores |

## 18. Necklaces

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC193 | Jellyfish: stronger in water or rain | Max health +10-20% to 150%, regen +15-35% to 200%; rank 3 extra health becomes absorption on leaving water | items/relics/necklace/JellyfishNecklaceItem.java:60, items/relics/necklace/JellyfishNecklaceItem.java:315, items/relics/necklace/JellyfishNecklaceItem.java:489 | Aquatic-reptile buff in water, with graceful exit |
| LC194 | Shock rings that recharge | 1-2 to 10 rings, one per 120-60 to 10 s; radius 0.25-0.5 to 5; knockback 25-50% to 250%; paralysis 1-2.5 to 10 s | items/relics/necklace/JellyfishNecklaceItem.java:89, items/relics/necklace/JellyfishNecklaceItem.java:396 | Charges of an electric-fence or stun-collar defence |
| LC195 | Contact triggers once per touch | Bbox inflate 0.5; consumes a ring; affected list blocks retrigger until contact ends; knockback y halved | items/relics/necklace/JellyfishNecklaceItem.java:396 | Electric fence contact logic: one shock per contact |
| LC196 | Chain spark from the contact | Arc 2.5-5 to 20 blocks, 1-3 to 25 bounces, damage 2.5-5 to 20 (rank 1 +25-50% to 500% when wet) | items/relics/necklace/JellyfishNecklaceItem.java:89 | Arcing fence or stun dart chaining through a herd |
| LC197 | Rank 5 charged body | 2.5-5 to 30 s; melee hits paralyse each target once | items/relics/necklace/JellyfishNecklaceItem.java:570 | Stun-prod charge window |
| LC198 | State lists as UUID strings in components | JELLYFISH_NECKLACE_COOLDOWN, _DURATION, _RINGS, _DAMAGED_ENTITIES, _AFFECTED_ENTITIES; heal hook server-thread check; loot Aquatic | items/relics/necklace/JellyfishNecklaceItem.java:396, items/relics/necklace/JellyfishNecklaceItem.java:544 | Server-thread guard is good; UUID lists on items are not |
| LC199 | Reflective: being hurt stores orbs | Chance 10-25% to 100% on damage >= 1; orb damage 25-50% to 250% of hit; life 5-10 to 60 s; pierce 1-3 to 20; stun 0.25-0.5 to 2.5 s; bounces 1-2 to 50 | items/relics/necklace/ReflectiveNecklaceItem.java:42, items/relics/necklace/ReflectiveNecklaceItem.java:128 | Spines/quills gene: stored retaliation charges |
| LC200 | Orbs fire when you attack | Idle own orbs within 16, sorted by distance, launched at target plus its velocity, 2 t apart; XP damage x 0.1; loot Nether | items/relics/necklace/ReflectiveNecklaceItem.java:128 | Target leading and staggered volley for dart turrets |

## 19. Ring of the Seven Deadly Sins

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC201 | Seven abilities on one item, each a trade-off | levelContribution 10 each, maxRank 0; loot Nether; metrics retention_time and unequip_attempts | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:72 | Unstable gene package: every splice gives a gain and a cost |
| LC202 | Pride: height advantage | x 2.5-5% to 10% per block of eye height difference, both directions | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:72, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:490 | Size/high-ground damage factor between dinosaurs |
| LC203 | Envy: underdog scaling | diff = (other HP - yours)/5; outgoing +0.5-1.5% to 2.5% per step; incoming penalty 75-50% to 25% | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:208, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:675 | Pack-hunting bonus against bigger prey |
| LC204 | Wrath: timed follow-up hits | Window 1-2 to 5 s from last hit; first half bonus 10-25% to 100% x (1 - d/mid); second half penalty 100-75% to 25% x t; record WrathData(lastHitTick) | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:246, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:594, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:937 | Combo timing for stun baton |
| LC205 | Sloth: stand still for protection | Still (position and rotation) 10-7.5 to 1 s gives Immortality 5 t; damage taken + speed x (100-75% to 25%); any interaction resets | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:100, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:378, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:899 | Stillness camouflage against a T. rex (motion-based vision) |
| LC206 | Greed: luck with a risk | Fortune and looting 1-3 to 10; chance 10-7.5% to 1% that a loot table yields nothing | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:134, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:807 | Poor fit: loot punishment |
| LC207 | Gluttony: hunger scales every attribute | (hunger - 10) x (bonus 0.25-0.5% to 10%, or penalty 10-5% to 1%) on EVERY attribute except a config blacklist, each tick | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:177, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:355 | Hunger-affects-performance idea for dinosaurs, on a chosen short list only |
| LC208 | Lust: more babies, then parents die | 1-3 to 13 extra (random); parents get persistent `relicsLustDeadline` after 360-420 to 720 s | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:277, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:743, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:910 | Breeding-boost gene with a lifespan cost, deadline stored on the entity |
| LC209 | XP from doing the sin | Mob kills, food nutrition eaten | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:820, items/relics/ring/RingOfTheSevenDeadlySinsItem.java:829 | Activity-based XP |
| LC210 | Cursed item cannot be taken off normally | Slot click cancelled; client sends C2SHurtPlayer | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:851 | Poor fit: annoying; a tracking collar that cannot be removed without a tool is the variant |
| LC211 | Equip from use only with a free slot | canEquipFromUse check | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:457 | Do not silently swap equipped gear |
| LC212 | Sloth state codec | x,y,z,yaw,pitch,still_ticks | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:918 | Stillness detector record |

## 20. Projectile and area entities

All use synced data for stats, NBT for persistence and most keep the source ItemStack so hits can grant XP.

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC213 | Electric chain node: a line that hurts between two entities | Each node holds previous id + UUID; segment valid if 0.01 <= d^2 <= 100; dies after lifetime x 20 t; gravity 0 | entities/ChainedElectricityEntity.java:131, entities/ChainedElectricityEntity.java:111 | Fence wire between posts: pair of nodes, no block scan |
| LC214 | Segment damage test | AABB of segment inflated 0.35, then box.inflate(0.1).clip(start,end); thrown damage; relies on vanilla i-frames | entities/ChainedElectricityEntity.java:160 | Laser/electric fence hit test |
| LC215 | Jagged lightning particles client-side | Random blue 120-170 / 190-240 / 255; createLightning(3 branches, 3, 0.25, 14, 0.005) | entities/ChainedElectricityEntity.java:195 | Electric fence arcs |
| LC216 | Chain link survives reload | Entity id synced for client, UUID saved and resolved on server | entities/ChainedElectricityEntity.java:70, entities/ChainedElectricityEntity.java:141 | Correct way to link entities (collar to tracker, post to post) |
| LC217 | Chaining spark jumps between targets | Target pick weighted by (range - distance); skips last, bounced and blacklisted; bounced set cleared when exhausted; max 250 t | entities/ElectricSparkEntity.java:102, entities/ElectricSparkEntity.java:113 | Stun dart chain through a herd; weighted pick favours near targets without being fixed |
| LC218 | Instant hop with client arc | If eye distance > 1.5 it is moved onto the target; arc particles drawn from node to target | entities/ElectricSparkEntity.java:174, entities/ElectricSparkEntity.java:210 | Cheap hitscan-like chaining with lag-proof hit |
| LC219 | Wet bonus and refusal blacklist | +damage x modifier in liquid or rain; target that refuses damage is blacklisted; i-frames reset | entities/ElectricSparkEntity.java:177 | Water conducts fence shock |
| LC220 | Target synced by packet | S2CSyncEntityTargetPacket to trackers on setTarget; interface ITargetableEntity (getTarget/setTarget) | entities/ElectricSparkEntity.java:291, entities/misc/ITargetableEntity.java:7 | One interface and one packet for every homing dart |
| LC221 | Stationary gas cloud entity | noPhysics, zero motion; fields owner, lifetime (100), radius (1.2), air drain (2), suffocation, tremor | entities/GhostlyFogEntity.java:44, entities/GhostlyFogEntity.java:177 | Gas grenade, spitter cloud, sedative mist |
| LC222 | Cloud server effect | Each tick: living within radius; tags target for 5 t; air -= drain (floor -20); tremor; at air <= -20 deals 1 in-wall damage every 20 t | entities/GhostlyFogEntity.java:146 | Tranquiliser gas build-up through a meter |
| LC223 | Cloud client particle | One fog particle per tick with random offset x radius, y 0-2, falling 0.025; particle life tied to remaining life (55 + rand 35 elsewhere) | entities/GhostlyFogEntity.java:126 | Cheap volume: particles never outlive the cloud |
| LC224 | Owner resolved by id then UUID | Client uses synced id; server falls back to saved UUID | entities/GhostlyFogEntity.java:55 | Robust owner lookup after reload |
| LC225 | Decoy entity wearing the owner's pose | noPhysics; synced owner, lifetime, stun, echo ticks, echo item, head pitch, snapshot pitch | entities/GlitchyIllusionEntity.java:40, entities/GlitchyIllusionEntity.java:524 | Holographic lure for dinosaurs |
| LC226 | Echo swing | Faces target; 6 t attack; progress = clamp((6 - ticks + partial)/6, 0, 1); shows a copy of the item | entities/GlitchyIllusionEntity.java:131, entities/GlitchyIllusionEntity.java:159 | Tiny procedural attack for decoys, no animation file |
| LC227 | Decoy detonates when touched | Any harmful target inside its box, or the owner's own hit or projectile (bbox inflate 0.12 and segment clip from old position) triggers; stun+glitch in radius | entities/GlitchyIllusionEntity.java:332, entities/GlitchyIllusionEntity.java:373, entities/GlitchyIllusionEntity.java:395 | Flashbang decoy; swept projectile check |
| LC228 | Lines between decoys | Lowest-id decoy owns the chain, sorted by id within 96; one hit per target per tick; client draws lightning | entities/GlitchyIllusionEntity.java:229 | Leader election for a shared effect: compute once |
| LC229 | Detonation burst | 90-150 ring sparks, 120-200 sphere sparks, 7-12 streaks of 28-46 points (t^1.35), 18-30 rising columns, ENDERMAN_TELEPORT 0.65 pitch 1.45-1.8 | entities/GlitchyIllusionEntity.java:427, entities/GlitchyIllusionEntity.java:447 | Layered burst recipe (ring, sphere, streaks, columns); send one packet and expand on client |
| LC230 | Magnet pickup with merge | Gravity 0.03; after 15 t merges overlapping; nearest eligible player within 16; pull = (16 - d)/160 toward mid-body; collect at width x 1.25; friction, bounce -0.9, life 1000 t | entities/GoldenToothEntity.java:48 | Collectable DNA sample or amber shard drop |
| LC231 | Pickup goes to gear or inventory | Adds stacks to a worn mask and refreshes its timer, always also gives the item; ARMOR_EQUIP_GOLD 0.5 pitch 1.25-2 | entities/GoldenToothEntity.java:78 | Sample auto-logs into the field scanner |
| LC232 | XP orb variant | Value merge up to 10; 5 size stages 0.15 + 0.05 x stage, refreshDimensions on sync; 25% spill to a second item; custom render distance = size x 64 | entities/RelicExperienceOrbEntity.java:41, entities/RelicExperienceOrbEntity.java:61, entities/RelicExperienceOrbEntity.java:193 | Research-point orbs that grow with value |
| LC233 | Thrown XP bottle | Gravity 0.07; levelEvent 2002 splash in luck colour; 10-19 orbs of 1-3 with random scatter | entities/ThrownRelicExperienceBottle.java:31 | Feed bucket or sample jar burst |
| LC234 | Flying block shockwave | Block state + centre synced; up velocity, -0.075 gravity, self-moves, discards at 20 t; knockback away from centre raised 1 block; players get a motion packet | entities/ShockwaveBlockEntity.java:87, entities/ShockwaveBlockEntity.java:101 | Ground-pound ripple for sauropod stomp or T. rex landing |
| LC235 | Meteor shockwave variant | Explosion-type damage and stun, skips other shockwave blocks, records metrics | entities/FallingStarShockwaveBlockEntity.java:18 | Stomp damage carried by the visual blocks |
| LC236 | Boot shockwave variant | Copy of the base loop with XP and metrics added | entities/SpringyBootShockwaveBlockEntity.java:21 | Code duplication: use a hit callback instead |
| LC237 | Leaf missile that homes | noPhysics; factor = clamp(t x 0.035) used as speed and lerp weight; 200 t; impacted list; 3 sparks/t; others can shoot it down | entities/LeavesBlockEntity.java:94, entities/LeavesBlockEntity.java:124, entities/LeavesBlockEntity.java:155 | Thrown-foliage or debris that can be intercepted |
| LC238 | Life essence: homing heal | 5 t free flight then turn factor (t-5) x 0.1 clamped 1; heals on arrival within 1; 250 t; trail length 5 | entities/LifeEssenceEntity.java:56 | Healing dart from a vet drone (class is never spawned in this build) |
| LC239 | Death essence: homing damage | Same steering; i-frames reset (never spawned) | entities/DeathEssenceEntity.java:57 | Dart steering template |
| LC240 | Self-sacrifice bolt: distance-scaled turn rate | Speed fixed 0.75; turn 0.025 at 24+ blocks up to 0.35 near; renormalise; 200 t, max 64 away | entities/SelfSacrificeProjectileEntity.java:85 | Best homing maths for guided dart: lazy far, tight near, constant speed |
| LC241 | Shadow glaive: bouncing blade | Nearest non-ally within 16; max bounces 10; clone chance; 250 t (never spawned) | entities/ShadowGlaiveEntity.java:97, entities/ShadowGlaiveEntity.java:162 | Ricochet dart; clone chance is unbounded (do not copy) |
| LC242 | Spore: gravity projectile with horizontal homing | Steers only x/z, random target in 32, factor t x 0.05; puff sound PUFFER_FISH_BLOW_UP and 3 particle balls on removal; hit applies anti-heal 100 t, passes fire (never spawned) | entities/SporeEntity.java:96, entities/SporeEntity.java:111, entities/SporeEntity.java:126 | Venom/spore glob that arcs naturally yet tracks |
| LC243 | Roller spark: bouncing ember | Gravity 0.03; block bounce reflect x 0.7; dies after 100 t, speed < 0.1 or in liquid; ignite takes the max of current and new | entities/RollerSparkEntity.java:68, entities/RollerSparkEntity.java:82, entities/RollerSparkEntity.java:104 | Ricochet shot; fire refresh without shortening |
| LC244 | Reflective orb: hover then fire | 10 t noPhysics rise with damped x/z, drag 0.9, fire at synced TARGET with speed 1.5; lifetime +100 once fired | entities/ReflectiveOrbEntity.java:146 | Deployable quill/turret shot |
| LC245 | Invisible dome bounce | Orb reflects off a sphere radius 16 around owner; hex shard particles (6 wedges, step 0.25) at the barrier | entities/ReflectiveOrbEntity.java:136, entities/ReflectiveOrbEntity.java:184 | Visible containment-field ripple for an energy fence |
| LC246 | Exact bounce maths | v' = v - 2(v.n)n; push out by abs(n) dot half-extents + 1e-3 | entities/ReflectiveOrbEntity.java:243 | Correct ricochet without sticking |
| LC247 | Constellation star mine | Sticks on block (pushed out 0.1); explodes on harmful contact or random expiry (1/20 per 5 t after lifetime); can be popped | entities/relic/midnight_mantle/ConstellationStarEntity.java:131, entities/relic/midnight_mantle/ConstellationStarEntity.java:342, entities/relic/midnight_mantle/ConstellationStarEntity.java:364 | Proximity mine that lingers then fades naturally |
| LC248 | Mines auto-wire into a web | BFS over stars within link radius; each stuck star links to up to 2 nearest; segment 0.5 box + clip applies tremor | entities/relic/midnight_mantle/ConstellationStarEntity.java:155, entities/relic/midnight_mantle/ConstellationStarEntity.java:201, entities/relic/midnight_mantle/ConstellationStarEntity.java:246 | Laser tripwire net that assembles itself between placed posts |
| LC249 | Helix line particles, red when crossed | Spacing 0.15, amplitude 0.05, wavelength 2, speed 0.05; red jitter when a body crosses | entities/relic/midnight_mantle/ConstellationStarEntity.java:288 | Fence state readable at a glance (armed vs triggered) |
| LC250 | Mine blast visuals | Removal hook only when destroyed: 100-150 ring, 250-350 sphere, 10 streaks x 25 points (t^1.5) | entities/relic/midnight_mantle/ConstellationStarEntity.java:376, entities/relic/midnight_mantle/ConstellationStarEntity.java:413 | Removal-reason check so chunk unload does not explode |
| LC251 | Falling star impact | Shake amp 0.075, 5 t, radius 16; rings of block shockwaves one ring per tick to radius r - bounces (min 1), ground search +-8; dust per column; sound pitch rises per bounce | entities/relic/midnight_mantle/FallingStarEntity.java:113, entities/relic/midnight_mantle/FallingStarEntity.java:176 | Expanding stomp ring staged over ticks |
| LC252 | Star bounce | Chance to reflect, speed 0.5 + r x 0.075; life 250 + 150 per bounce | entities/relic/midnight_mantle/FallingStarEntity.java:248, entities/relic/midnight_mantle/FallingStarEntity.java:106 | Skipping boulder or debris |
| LC253 | Projectile trail provider | Per entity: position offset, update every tick, grow condition, max length 3-10, two ARGB colours, width 0.01-0.25 | entities/DeathEssenceEntity.java:115, entities/relic/midnight_mantle/FallingStarEntity.java:321 | Ribbon trails for darts as a small per-projectile config, replaces particle spam |

## 21. Data pack content

| # | Mechanic (in-game effect first) | Numbers and data | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC254 | Accessory slot tags per body part | feet, ring, back, charm, head, belt, hands (empty), necklace | src/main/resources/data/curios/tags/item/back.json:1 | Accessory API data (poor fit without one) |
| LC255 | Slot definitions | Size 1 each, hands 2, feet 2 with order 240 and own icon, plus `curio` | src/main/resources/data/relics/curios/slots/feet.json:1 | Same |
| LC256 | Slots given to the player | modifier.json lists feet twice | src/main/resources/data/relics/curios/entities/modifier.json:1 | Duplicate entry: validate data |
| LC257 | Two global loot modifiers, no conditions | `relics:relic_loot` and `relics:greed_loot`; all filtering in code | src/main/resources/data/neoforge/loot_modifiers/global_loot_modifiers.json:1 | One modifier that injects amber/fossils by data rules |
| LC258 | Vanilla tag hooks | meat and wolf_food for meatballs; piglin_loved for tooth | src/main/resources/data/minecraft/tags/item/meat.json:1 | Put dinosaur meat in vanilla meat tags |
| LC259 | Cooking recipes, three stations | smelting 200 t, smoking 100 t, campfire 600 t, each 0.35 XP | src/main/resources/data/relics/recipe/cooked_meatball_from_smelting_raw_meatball.json:1 | Standard trio for dinosaur meat |
| LC260 | Recycling recipes | 3 teeth to 1 gold ingot; 1 tooth to 3 nuggets (lossless both ways) | src/main/resources/data/relics/recipe/gold_ingot_from_golden_tooth.json:1 | Give trophy drops a use |
| LC261 | Own item tag and compat tags | `relics:relic` (21 ids); same list in reliquified_artifacts mimic_loot and mimificable | src/main/resources/data/relics/tags/item/relic.json:1 | One tag per concept plus optional compat tags |
| LC262 | No advancements and no crafted relics | Relics come only from loot; progression is item level and research | src/main/resources/data/relics/recipe/cooked_meatball_from_smoking_raw_meatball.json:1 | Gap to fill: use advancements to teach the park loop |

## How it works

**Contents quota guard (LC45).** State: proposed entry list. Steps: encode to NBT; write into a size-limited buffer one byte under the default network/NBT quota; read it back with an accounter whose depth limit is the maximum minus 13 (the wrapping the component will gain in a saved player file). Any failure rejects the action with a message. It tests the real serialisation instead of estimating.

**Anti-farm ledger (LC60).** State: per item, amount withdrawn and an expiry. On withdraw, add to the ledger. On store, first consume matching ledger amount; only the remainder is "new" and earns 0.1 XP each. Entries expire 600 t after the space was opened; time with the menu open does not count.

**Breadcrumb path and rewind (LC81).** State: capped list of samples and a fractional cursor. Record only when the block position differs from the last sample; drop the oldest past capacity. While used, cursor moves back by 1.05 + min(3, 0.01 x ticks) per tick; position is Catmull-Rom between four neighbouring samples; look direction is interpolated as a vector, then converted to yaw/pitch.

**Parry state machine (LC106).** Idle, then parry window (ticks counting down). A front hit or projectile inside the window marks success; projectiles are stored as (uuid, local forward/right/up) and re-placed from the player's view each tick. Key release fires all of them along the 64-block aim ray. Window ending without success enters "missed", where the next hit is amplified. Then cooldown.

**Delayed heal curve (LC118).** n = duration in ticks, p = (elapsed+1)/n. Tick heal = total x p^3 divided by (n+1)^2/(4n), which is the sum of p^3 over n ticks, so the parts add up to the total. Little arrives early, most at the end.

**Distance-laid trail (LC125).** Keep the last drop point. Each tick measure the travel; place one cloud per radius of distance along the segment (max 8), skip if the jump is over 16 blocks, then push each point down to ground within a depth derived from how high the player can jump.

**Gaze meter (LC129).** For each nearby enemy: if the dot of its look and the direction to you exceeds 0.85 and it has line of sight, accumulate look ticks, and every 20 add a charge up to the cap; otherwise accumulate decay ticks, every 20 remove a charge. Drop empty entries.

**Light and moon rhythm (LC154, LC151).** Light = ((1 - skyDarken/11) x sky + block)/15, giving 0..1. Moon factor: circular distance between current phase and target phase on an 8-phase wheel, factor 1 - distance/4, zero by day.

**Easing (LC204 and satchel flights).** Ease-out cubic for throws; critically damped step 1 - e^(-6p)(1+6p), divided by its value at p=1, for slides (no overshoot). Wrath splits its window in two halves: falling bonus, then rising-to-falling penalty on the normalised half time.

**Weighted nearest-ish chain (LC217).** Candidates within range excluding owner, last target, already bounced and blacklisted. If none, clear the bounced set and retry. Weight = range - distance; draw a random point on the cumulative sum. Each successful hit lowers the bounce counter; end at 0, 250 t, or no target.

**Distance-scaled homing (LC240).** t = 1 - min(dist/24, 1); turn = 0.025 + 0.325 t; v = v + (desired - v) x turn, where desired is the unit direction to the target eye x 0.75; then rescale v to 0.75. The essence entities instead use a time ramp: free flight 5 t, then turn = (t-5) x 0.1.

**Magnet pickup (LC230).** Each tick: gravity, unstick from blocks, merge after 15 t, find nearest eligible player within 16, add a pull that grows linearly as the gap closes, move, apply block friction and a damped bounce.

**Self-wiring mine web (see section 20).** Flood fill from this mine over mines within the link radius; for each stuck mine sort others by squared distance and add up to two new edges; each mine only tests and draws the edges that start at itself, so work is shared.


## Faults not to copy

| # | Fault in their code | In-game symptom | Where (file:line) | Use for a dinosaur park mod |
|---|---|---|---|---|
| LC263 | Flight expiry strips `mayfly` granted by another source | Other mods' flight stops mid-air | effects/FlightEffect.java:42 | Avoid in our code |
| LC264 | Immortality cancels every damage type | Player cannot die to void or /kill | effects/ImmortalityEffect.java:19 | Avoid in our code |
| LC265 | Paralysis is client input only | A modified or lagging client keeps moving; mobs are unaffected | effects/ParalysisEffect.java:22 | Avoid in our code |
| LC266 | A new star model is allocated per star per frame | Garbage-collection stutter with several stunned mobs | effects/StunEffect.java:50 | Avoid in our code |
| LC267 | Server flight timing uses System.nanoTime | Animation ignores pause and low TPS | items/AstralSatchelItem.java:1152 | Avoid in our code |
| LC268 | Refill uses `tickCount % (cooldown x 20)` with int truncation | First charge arrives early or late; fractional cooldowns round | items/relics/ChorusStaffItem.java:342 | Avoid in our code |
| LC269 | Path effect sends one particle packet per particle | Network spike on long blinks | items/relics/ChorusStaffItem.java:64 | Avoid in our code |
| LC270 | Rewind speed differs between client (0.03) and server (0.01) factor | Camera drifts then snaps during long rewinds | items/relics/ClotOfTimeItem.java:209, items/relics/ClotOfTimeItem.java:578 | Avoid in our code |
| LC271 | Whole path list rewritten into a component every tick | Heavy sync and inventory packet traffic | items/relics/ClotOfTimeItem.java:532 | Avoid in our code |
| LC272 | Rewind sparks sent as server packets | Bandwidth cost per rewinding player | items/relics/ClotOfTimeItem.java:292 | Avoid in our code |
| LC273 | Stored mounts exist only in the item | Losing or copying the item loses or duplicates the animal [inf] | items/relics/RiderFluteItem.java:473 | Avoid in our code |
| LC274 | Regeneration builds a throwaway entity every second per stored slot | Server lag with many flutes | items/relics/RiderFluteItem.java:203 | Avoid in our code |
| LC275 | Full inventory scan each render frame | Frame cost grows with inventory size | items/relics/ShieldOfRetaliationItem.java:929 | Avoid in our code |
| LC276 | Healing stacks component rewritten every tick | Constant item sync; hand may re-sync | items/relics/SphereOfSelfSacrifice.java:227 | Avoid in our code |
| LC277 | Damage handler scans all players' inventories on every damage event | Combat lag on busy servers | items/relics/back/GhostlyMantleItem.java:531 | Avoid in our code |
| LC278 | Ten movement-state values live on an item | State lost when the item is moved; heavy sync | items/relics/back/GlitchyMantleItem.java:338 | Avoid in our code |
| LC279 | Leaf search streams a cube up to 51^3 boxed positions | Server freeze on a lethal hit | items/relics/back/LeafyMantleItem.java:332 | Avoid in our code |
| LC280 | Heal in the worn-item tick also runs on the client | Health bar flickers or desyncs | items/relics/back/LeafyMantleItem.java:431 | Avoid in our code |
| LC281 | Attributes reset every tick | Attribute packet churn | items/relics/back/MidnightMantleItem.java:445 | Avoid in our code |
| LC282 | Cooldown set in seconds without x 20 | Cooldown is 20 times shorter than shown | items/relics/back/MidnightMantleItem.java:583 | Avoid in our code |
| LC283 | Star lifetime cast to int; reflective stun cast to int | Fractions lost; stun under 1 s becomes no stun | items/relics/back/MidnightMantleItem.java:657, items/relics/necklace/ReflectiveNecklaceItem.java:149 | Avoid in our code |
| LC284 | Spark damage is computed on the client and trusted by the server | A hacked client deals any damage | items/relics/feet/RollerSkateItem.java:223 | Avoid in our code |
| LC285 | Resistance stat can reach 100% | Full immunity while skating | items/relics/feet/RollerSkateItem.java:49 | Avoid in our code |
| LC286 | Fluid ids compared as `FluidType.toString()` against registry keys | Walking on a modded fluid can silently fail [inf] | items/relics/feet/CutGlassBootItem.java:153, items/relics/feet/CutGlassBootItem.java:400, items/relics/feet/CutGlassBootItem.java:719 | Avoid in our code |
| LC287 | Gluttony edits every attribute every tick | Unpredictable effects on modded attributes and lag | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:355 | Avoid in our code |
| LC288 | Entity tick event on all animals for one ring perk | Server cost even with no ring in the world | items/relics/ring/RingOfTheSevenDeadlySinsItem.java:792 | Avoid in our code |
| LC289 | Trail/orb helpers allocate a new Color and particle options per particle | Client garbage churn in big fights | entities/relic/midnight_mantle/ConstellationStarEntity.java:413 | Avoid in our code |
| LC290 | Bursts of 250-600 particles sent as one packet each | Network flood and client lag on every impact | entities/relic/midnight_mantle/FallingStarEntity.java:130, entities/GlitchyIllusionEntity.java:447 | Avoid in our code |
| LC291 | Mine web BFS plus entity queries run per mine per tick on both sides | Cost grows with mine count squared | entities/relic/midnight_mantle/ConstellationStarEntity.java:155 | Avoid in our code |
| LC292 | Homing target is not saved | Reloaded projectile vanishes in mid-air | entities/DeathEssenceEntity.java:37, entities/LeavesBlockEntity.java:83, entities/SelfSacrificeProjectileEntity.java:30 | Avoid in our code |
| LC293 | Leaf, orb and essence `hurt` lets any non-owner destroy them, spore/glaive/essence classes are never spawned | Dead registered code ships in the jar | entities/LifeEssenceEntity.java:36, entities/ShadowGlaiveEntity.java:49, entities/SporeEntity.java:57 | Avoid in our code |
| LC294 | Boot shockwave duplicates the base target loop | Fixes must be made twice | entities/SpringyBootShockwaveBlockEntity.java:21 | Avoid in our code |
| LC295 | XP orbs and teeth query nearest player with an inventory search each tick | Lag when many drop at once | entities/RelicExperienceOrbEntity.java:81, entities/GoldenToothEntity.java:67 | Avoid in our code |
| LC296 | Player data accessory list repeats `feet` | Confusing data; harmless today [inf] | src/main/resources/data/relics/curios/entities/modifier.json:1 | Avoid in our code |

## Ten strongest ideas

1. LC45: Test real serialisation size and depth before letting an item or crate store more NBT (boxed dinosaurs, sample banks).
2. LC240: Guided-dart steering: constant speed, turn rate rising as the target nears.
3. LC125: Lay scent or gas trails by distance walked with ground snap, giving even spacing at any speed.
4. LC221: A stationary cloud entity with synced radius and life for sedative gas or spitter venom, building up through the air meter.
5. LC95: Boxed-animal format (entity NBT minus identity and motion) with NBT-only tooltip, for capture crates.
6. LC81: Breadcrumb trail written only when the block position changes, for tracking tags and escape replay.
7. LC213: Fence or tripwire as linked node entities with segment clip damage and id+UUID linking.
8. LC129: Stare meter (dot > 0.85 plus line of sight, gain and decay per second) for predator stalking.
9. LC60: Withdrawal ledger that stops store/take XP farming in sequencing or feeding.
10. LC16: Return re-equip only on slot change so data-ticking tools do not bob in the hand.
