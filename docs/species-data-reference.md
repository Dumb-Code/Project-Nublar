# Species data reference

Each Beta species has one file, `data/projectnublar/species/<species>.json`. The file name is the path of the entity id: `tyrannosaurus_rex.json` holds `projectnublar:tyrannosaurus_rex`. A data pack can replace a file.

The keys sit in blocks, such as `stats` and `group`. Each block has a `_basis` note that names the source of its values. A key that starts with `_` is a note, and the game skips it. Any other unknown key stops the file from loading, also inside an object such as `dominance_weights` or a list entry such as a `sleep_windows` window. One list is different: a mistake in an entry of `look.variants` leaves out only that skin set (see "Skin sets"). Both load-condition keys are allowed at the top level. Fabric reads only `fabric:load_conditions`, and NeoForge reads only `neoforge:conditions`. Each loader ignores the other loader's key. A file whose conditions are met loads with its own values. The keys of `prey_preferences` and the entries of `avoids` and `never_attacks` are clade names (see "Clades and prey lists"); an unknown name does not stop the file. The keys of `idle.acts` are names of clips; a name that no model has does nothing, and it does not stop the file. The keys of `idle.act_chances` are names of acts, with the same rule. The keys of `fossil.biomes` must match the biome groups listed below. A value that breaks a rule also stops the file from loading. Every number must be finite: a number too large to read, such as `1e400`, reads as infinity and stops the file.

How to read the table:

- Block "root" means the key is at the top of the file, outside a block.
- "Whole number" rejects a fraction: `45.5` is an error, not 45.
- "Read by" names the class that reads the key. `SpeciesReloadListener` loads and checks every file. The other classes read their keys from the loaded record of the dinosaur's species, on the server.
- "planned: <package>" means no code reads the key yet. That work package adds the reader.
- A `carried_over` key keeps a 1.20.1 value under its old name. Three do not: F1.15 added `hunger_drain_days` and `thirst_drain_days` and set `uncomfortable_threshold`. "until <package>" names the work package that replaces it. "until M2" means no package is named yet.
- The blocks `movement`, `look`, `body`, `mouth` and `eyeshine` are optional. All seven Beta files have `movement`, `look`, `body` and `eyeshine`, and none has `mouth` yet.

## Keys

| Key | Block | Type | Rule | Read by |
| --- | --- | --- | --- | --- |
| `entity_type` | root | id | Required. A registered entity type. At most one file for each type; a second file that names the same type does not load | `SpeciesReloadListener` |
| `clade` | root | string | Optional. The clade of the species, which the prey lists of other species name (see "Clades and prey lists") | `CladeResolution` |
| `max_health` | `stats` | number | Required. Not negative | `DinoNeedsUtils` |
| `health_regen_ticks_per_half_heart` | `stats` | whole number | Optional. Not negative. Ticks to heal half a heart (1 health point) for an animal that is left alone; the health regen gene divides it by its factor. Absent: the species does not heal by itself. All seven Beta files have it (D922) | `GenomeEffects` (from F1.5b); planned: F2.5 |
| `attack_damage` | `stats` | number | Required. Not negative | `DinoNeedsUtils` |
| `defense` | `stats` | number | Required. Not negative. Sets the armour value | `DinoNeedsUtils` |
| `speed` | `stats` | number | Required. 0.05 to 2.0. It sets no speed of the animal: no code reads it. The body speeds are `movement.walk_speed` and `movement.run_speed` | planned: F2.5 |
| `energy` | `stats` | number | Required. Not negative. The stamina maximum | `DinoNeedsUtils` |
| `hunger` | `stats` | number | Required. Not negative | `CarcassEntity` (the food in the carcass); planned: F2.5 |
| `thirst` | `stats` | number | Required. Not negative | planned: F2.5 |
| `drink_seconds_to_full` | `stats` | number | Required. 1 to 600. In seconds. An empty thirst bar gets full after so much time of the drink clip. The animal drinks whole rounds of its clip, so it can take a little longer. Tyrannosaurus 20, Velociraptor 13, Dilophosaurus 12, Triceratops 21, Brachiosaurus 41, Gallimimus 10, Parasaurolophus 21 | `Drink` |
| `stay_after_drink_ticks` | `stats` | list of 2 whole numbers: the least and the most | Required. 0 to 12,000, in ticks. An animal with no herd that drank until it was full takes no stroll for a time between the two. A walk to food or water, a hunt and a flight do not wait. One number, not in a list, is the least and the most | `Drink` |
| `stay_after_meal_ticks` | `stats` | list of 2 whole numbers: the least and the most | Required. 0 to 12,000, in ticks. An animal with no herd that ate from the ground or from a feeder until it was full, or until the food was gone, takes no stroll for a time between the two. A walk to food or water, a hunt and a flight do not wait. One number, not in a list, is the least and the most | `RoundMeal` |
| `group_size_min` | `group` | whole number | Required. At most `group_size_max`. In animals | planned: F2.5 |
| `group_size_max` | `group` | whole number | Required. In animals. The group capacity | planned: F2.10 |
| `dominance_weights` | `group` | object: `age`, `size`, `aggression` (numbers) | Required. Each weight 0 to 1, and the three sum to 1 (to 0.001) | `Dominance` |
| `band_limit` | `group` | whole number | Optional. At least 2. The largest herd that walks as one band. A larger herd walks in bands of `band_size` animals. Absent: the species never makes bands. 24 for the Gallimimus, 6 for the Triceratops, 5 for the Brachiosaurus, 20 for the Parasaurolophus; the three hunters have none (D1112) | `Band`, `DinoGroup` |
| `band_size` | `group` | whole number | Optional. At least 2 and at most `band_limit`. The most animals of one band. Absent: the value of `band_limit`. 12, 6 and 5 for the same three species (D1112) | `Band`, `DinoGroup` |
| `band_gap_blocks` | `group` | number | Optional, default 12. 0 to 24. The free ground between two bands on a relaxed journey in open ground, in blocks. In a narrow place and on an urgent trip there is no gap. 12, 12 and 16 for the same three species (D1113) | `Band` |
| `roams_freely` | `group` | boolean | Optional, default true. With false, the group makes a roaming journey only when its home area lacks food or water. False for the Tyrannosaurus, the Velociraptor and the Dilophosaurus (D1114) | `LeaderJourney`, `HerdLeading` |
| `pitch_open_blocks` | `group` | number | Optional. Above 0, at most 32. The distance between two rows of a herd in open ground, in blocks. Absent: the tail reach of the animal ahead plus the chest reach of the follower. No Beta file sets it | `DinoGroup` |
| `pitch_tight_blocks` | `group` | number | Optional. Above 0, at most 32. The same in tight ground and on an urgent trip. Absent: the body length and the personal space give it. No Beta file sets it | `DinoGroup` |
| `egg_clutch_min` | `breeding` | whole number | Required. At most `egg_clutch_max` | planned: F2.22 |
| `egg_clutch_max` | `breeding` | whole number | Required | planned: F2.22 |
| `hatch_success` | `breeding` | number | Required. 0 to 1. The chance that a nest egg hatches | planned: F2.22 |
| `lab_hatch_success` | `breeding` | number | Required. 0 to 1. The chance that a lab egg hatches | planned: F1.9 |
| `incubation_minutes` | `breeding` | whole number | Required. In minutes | planned: F1.9 |
| `growth_days` | `growth` | whole number | Required. Not negative. In-game days from hatch to full size. With 0 each animal is an adult at once | `GrowthPass`, `Dinosaur`, `SpeciesProjection` |
| `base_height_blocks` | `growth` | number | Required. 0.01 to 15. The adult height, in blocks. The hitbox and the models of a species are made for the value of the mod. Each animal is drawn at its own height ÷ this value. So another value changes neither the hitbox nor the model as long as no height limit holds the animal's height: `height_range_min` and `height_range_max` are in blocks and do not change with it. A limit that holds the height makes the hitbox and the model smaller or larger. For example, a Tyrannosaurus file with 6 in place of 4 and the same limits gives an average adult 6.2 blocks, not 7.5, and it is drawn at 1.03 times the model, not 1.25. An average adult has another height when `gender_size_weights` is not 1. This value also changes the height that counts in water, and the size of a set with an adult height of its own (`overrides`), which counts against this value | `CloneRoll` (the height range of the size roll), `GrowthPass`, `SkinSets` |
| `height_range_min` | `growth` | number | Optional. 0.01 to 15. At most `height_range_max`. The size roll at hatch gives no adult below it: the factor is at least `height_range_min` ÷ `base_height_blocks` | `CloneRoll`, `GrowthPass` |
| `height_range_max` | `growth` | number | Optional. 0.01 to 15. The size roll at hatch gives no adult above it: the factor is at most `height_range_max` ÷ `base_height_blocks` | `CloneRoll`, `GrowthPass` |
| `young_size_ratios` | `growth` | object: `hatchling`, `infant` (numbers) | Required. Fractions of the adult height, each above 0 and at most 1. `hatchling` is at most `infant` | `GrowthPass` |
| `size_variation_percent` | `growth` | number | Optional. 0 to 50. How far in percent the size of a clone can differ from the average of its sex, up or down. Absent: `editing.variation_percent` of the server file (8). The Triceratops has 17, the Tyrannosaurus 24 and the Brachiosaurus 13 | `CloneRoll` |
| `gender_size_weights` | `growth` | object: `male`, `female` (numbers) | Optional. The size roll at hatch multiplies the rolled size by the weight of the rolled gender; 1 with no weights. A Parasaurolophus with the Cyrtocristatus crest gets 1.191 on top of it, from the code (`CrestLook`). So base height × weight is the height of an average adult, as long as the height range does not hold it and no gene changes the size: 3.5 blocks for a Triceratops, 5 for a Tyrannosaurus. The size factor of an animal, from its roll and its size gene, is at least 0.25: with a base height of 4 and a weight of 0.1 an average adult is 1 block high, not 0.4. Each weight times `base_height_blocks` is 0.01 to 15 | `CloneRoll`, `SpeciesProjection` (for the previews of the Sequencer) |
| `activity_window` | `behaviour` | one of `diurnal`, `nocturnal`, `cathemeral` | Required | `SleepHours`, `Dinosaur` |
| `sleep_windows` | `behaviour` | list of objects: `start`, `end` (day ticks) | Optional, default empty. A cathemeral species needs it. Each window is inside 0 to 24,000 and starts before it ends | `SleepHours` (for `Dinosaur`) |
| `shifted_sleep_windows` | `behaviour` | list of objects: `start`, `end` (day ticks) | Optional, default empty. The windows of a diurnal animal whose nocturnal gene is at 50 % or more. Without them its usual window moves by `genes.nocturnal.edge_shift_hours_max` of the server file | `SleepHours` (for `Dinosaur`) |
| `call_interval_ticks` | `behaviour` | whole number | Required. Ticks between two calls | planned: F2.18 |
| `stress_threshold` | `behaviour` | whole number | Required | planned: F2.5 |
| `flee_or_stand` | `behaviour` | one of `flees`, `stands`, `stands_or_retreats`, `defends` | Required | planned: F2.21 |
| `personal_space_radius` | `behaviour` | number | Required. In blocks | planned: F2.21 |
| `intelligence_rating_min` | `behaviour` | number | Required. At most `intelligence_rating_max` | planned: F2.21 |
| `intelligence_rating_max` | `behaviour` | number | Required | planned: F2.21 |
| `default_special_gene` | `behaviour` | string | Optional. The gene every animal carries from hatch | planned: F2.20 |
| `tracking_range_chunks` | `behaviour` | whole number | Required. 1 to 32, in chunks (1 chunk is 16 blocks). How far the server sends the animal to a player; the view distance can make it smaller. An animal that is in the world gets a new value when it is next added to a level. The seven Beta files say 10 (D964); a data pack may set another value (lead, 2026-12-22) | `SpeciesTracking` |
| `follow_range` | `behaviour` | number | Optional. In blocks | planned: F2.21 |
| `view_cone_degrees` | `behaviour` | number | Optional. In degrees | planned: F2.21 |
| `attack_reach` | `behaviour` | number | Optional. In blocks, for the hit tick | planned: F2.11 |
| `hearing` | `behaviour` | number | Optional, default 1.0. 0 to 2. Multiplies the distance at which the species hears a sound. No Beta file sets it | planned: F2.21 |
| `blind_spot_degrees` | `behaviour` | number | Optional, default 0. Not negative. The angle ahead of the snout in which the species sees nothing. Above 0 it needs `view_cone_degrees`, and it is at most 0.6 of half of `view_cone_degrees`. 0 in all seven Beta files (D717) | planned: F2.21 |
| `cornered_defence` | `behaviour` | boolean | Optional, default false. A cornered adult attacks the threat. True only in the files of the Gallimimus and the Parasaurolophus; true in another species' file stops that file (D711) | planned: F2.21 |
| `lead_snap_distance` | `behaviour` | number | Optional, default 12. 4 to 32. The distance at which a lead on the animal snaps, in blocks. 12 in all seven Beta files (D788) | planned: F2.23 |
| `idle` | `behaviour` | object: `calm_ticks` (list of 2 whole numbers: the least and the most), `acts` (object: name of a clip to whole number), `strolls` (list of objects), `looks` (object), `act_chances` (object: key of an act to number), `relaxed_after_ticks` (list of 2 whole numbers), `used_to_ticks` (whole number), `shallows` (number) | Optional (see "Idle"). Absent: calm for 240 to 440 ticks, each act as often as the others, and the default of each other key. All seven Beta files have it | `SpeciesProjection` (`calm_ticks` and `acts`, for `IdleRhythm` on the clients); the other keys have no reader yet (F2.3) |
| `walk_speed` | `movement` | number | Optional. 0.5 to 8, in blocks per second. The normal pace of an adult: its ground speed at the speed modifier 1.0 (D960). A file has both `walk_speed` and `run_speed`, or neither | `GenomeEffects` |
| `run_speed` | `movement` | number | Optional. 0.5 to 12, in blocks per second, and at or above `walk_speed`. The run of an adult to its attack target, through `Dinosaur.runModifier` (D960, D969). A file has both speeds, or neither | `Dinosaur` |
| `turn_rate_deg_per_tick` | `movement` | number | Optional, default 10. 2 to 30. The top turn rate of an adult, in degrees per tick. No Beta file sets it | `Dinosaur`, `SpeciesProjection` |
| `hatchling_turn_rate_deg_per_tick` | `movement` | number | Optional. 2 to 30. The top turn rate at hatch, in degrees per tick. Absent: the rate of the adult (D965) | `Dinosaur`, `SpeciesProjection` |
| `two_block_jump` | `movement` | boolean | Optional, default false. The species jumps a rise of two blocks. True only in the files of the Velociraptor and the Gallimimus; true in another species' file stops that file (D754) | `JumpRules`, `HerdMoveControl` |
| `turn_radius_blocks` | `movement` | number | Optional, default 0. 0 to 32. The radius of the tightest circle of an adult at its run speed, in blocks; 0 is no limit, and only in a file with no `pace`. Tyrannosaurus 5, Velociraptor 2, Dilophosaurus 2.5, Gallimimus 2.5, Triceratops 4, Brachiosaurus 6, Parasaurolophus 3.5 | `Dinosaur`, `BendBrake` |
| `adult_step_height_blocks` | `movement` | number | Optional. 0.5 to 4. The highest bank that an adult steps up, in blocks. Absent: the height of the movement box gives it. Only the file of the Brachiosaurus sets it: 2.5 | `GrowthPass` |
| `path_node_cap` | `movement` | whole number | Optional, default 200. 50 to 2,000. The most places that one path search of the animal looks at on land; one that comes to water in which it swims looks at 560, or at this number when it is higher. 200 in all seven Beta files | `PathCosts` |
| `leaves` | `movement` | object: `mode` (one of `pass`, `break`, `solid`), `break_from_growth` (number) | Optional (see "Leaves"). The Tyrannosaurus and the Triceratops break leaves from a growth of 0.75, the Brachiosaurus from 0.5; the other three pass them (D1103) | `BlockFilter`, `BodyBreaks` |
| `breaks_logs_on_charge` | `movement` | boolean | Optional, default false. The animal breaks logs while it charges. True for the Tyrannosaurus, the Triceratops and the Brachiosaurus | `BlockFilter` |
| `pace` | `movement` | object (see "Pace, heights and gait") | Optional. The slowest pace of an adult, and how it turns and changes its speed while it is calm. Needs both speeds and a `turn_radius_blocks` above 0 | `Dinosaur`, `SkinNumbers`; the turn and the change of speed: planned: F2.2 |
| `heights` | `movement` | object (see "Pace, heights and gait") | Optional. The free height that an adult needs to walk, in blocks. Absent: the height of the movement box | planned: F2.2 |
| `gait` | `movement` | object (see "Pace, heights and gait") | Optional. How the walk clip and the run clip of the model step. Absent: the walk clip at every pace | `SkinNumbers`; the legs: planned: F2.2 |
| `gait_by_model` | `movement` | object: the name of a model to an object as `gait` | Optional, default empty. At most 8 entries. The gait of each model that does not step as the model of the species does. Set for `tyrannosaurus_rex_male`, `brachiosaurus_sorna` and `velociraptor_sorna` | `SkinNumbers`; the legs: planned: F2.2 |
| `jumps_with_gene` | `movement` | boolean | Optional. An animal with a raised jump gene jumps as high as the gene gives (D47, D575). Absent: the value of `two_block_jump`. True for the Gallimimus, the Velociraptor and the Dilophosaurus | planned: F2.2 |
| `egg_model` | `look` | id | Optional. A registered shell shape. Defaults to `projectnublar:normal` | `EggModels`, `SpeciesValidation`, `SpeciesRegistry` |
| `egg_scale` | `look` | number | Optional, default 1. 0.5 to 2. The size of the egg in the world: the placed egg, its hit box, the shell pieces and the egg in the Egg Printer. 1.5 in the file of the Brachiosaurus | `SpeciesRegistry`, `SpeciesValidation` |
| `egg_tint` | `look` | hex colour | Optional. Shell tint in `#RRGGBB`. Defaults to white (`#FFFFFF`) | `SpeciesRegistry`, `EggVisual` |
| `variants` | `look` | list of objects (see "Skin sets") | Optional, default empty. At most 16 entries. The skin sets of the species beside its base set. A value that is no list, or a list that is too long, stops the file; a mistake in one entry leaves out only that set. Every Beta file but the one of the Tyrannosaurus has one | `SkinSets`, `BaseSpecies`, `SkinLooks`, `SpeciesValidation` |
| `named_variants` | `look` | list of objects (see "Named variants") | Optional, default empty. At most 16 entries. Variants with a name and gene values of their own, which the player picks in the Variant row of the Edit tab. No Beta file sets it | `BaseSpecies`, `SpeciesValidation` |
| `palettes` | `look` | list of objects (see below) | Optional, default empty. At most 96 entries. Each variant and layer can have one entry per sex or one for both. The hatch rolls natural colours for layers with an applicable entry | `CloneRoll`, layer recolour |
| `colour_range` | `look` | number | Optional, default 1.0. 0 to 3. Scales how far each rolled colour lies from its layer's centre: below 1 narrows the species' colours, above 1 widens them | `CloneRoll` |
| `colour_families` | `look` | list of objects (see "Colour families and links") | Optional, default empty. Layers that often hatch in a colour near their lead layer. No Beta file sets it | `ColourUnits`, `SpeciesValidation` |
| `colour_links` | `look` | list of objects (see "Colour families and links") | Optional, default empty. Layers that always follow the colour of another layer. No Beta file sets it | `ColourUnits`, `SpeciesValidation` |
| `diet` | `diet` | id | Required. The diet file, `data/projectnublar/diet/<path>.json` | `Dinosaur` (through `DietReloadListener`) |
| `prey_preferences` | `diet` | object: clade to number | Optional, default empty. The clades that the species hunts, each with its weight. No code reads the weight yet: F2.19's prey score takes it. A clade is in one of `prey_preferences`, `avoids` and `never_attacks` at most | `PreyRules`; planned: F2.19 |
| `avoids` | `diet` | list of strings | Optional, default empty. The clades that the species hunts only when it starves (D438). A clade is in one of the three lists at most | `PreyRules` |
| `never_attacks` | `diet` | list of strings | Optional, default empty. The clades that the species never hunts (D438). A clade is in one of the three lists at most | `PreyRules` |
| `period` | `fossil` | string | Required. At most 32 bytes in UTF-8. The geological period of the species' fossils. A species without a depth pair needs a configured period band to enter the table | `FossilTable` |
| `depth_min` | `fossil` | whole number | Optional. A y level, may be negative. Give both depth ends or neither. At most `depth_max`. With neither, the species takes its period's band | `FossilTable` |
| `depth_max` | `fossil` | whole number | Optional. The inclusive upper y level, paired with `depth_min` | `FossilTable` |
| `biomes` | `fossil` | object of biome groups to whole percentages | Required. Each percentage is 0 to 100. Fossil placement requires a positive percentage for the origin's group | `FossilTable` |
| `fossil_set` | `fossil` | id string | Optional in the file. The species needs a loaded set to enter the table. All seven Beta files use `projectnublar:<species>` | `FossilTable` |
| `amber_weight` | `fossil` | number | Optional. Relative weight for selecting a species from amber. The default is 0. All seven Beta files set `0.05` | `FossilTable` |
| `weight_class` | `body` | string | Required in the block. The name of a class of the weight class file (see "Weight class file"). A class that is not there stops the file (D758) | `SpeciesReloadListener` |
| `adult_mass_kg` | `body` | number | Optional. 0.1 to 200,000. The mass of an adult of the height `base_height_blocks`, in kilograms. Absent: the value of the class. All seven Beta files set it (D741) | `BodyProfile` (for `BodyMass`), `SpeciesProjection` |
| `acceleration_ticks` | `body` | whole number | Optional. 1 to 200. The ticks that an adult takes from rest to full speed. Absent: the value of the class. No Beta file sets it | `BodyProfile` (for `BodyMass`) |
| `wade_max_blocks` | `body` | number | Optional. 0.01 to 15. The animal swims in deeper water than this, in blocks, whatever its height, so a tall one is not caught in a pond with a steep bank. The Triceratops has 1.85 and the Tyrannosaurus 2.85 | `BodyProfile` (as `wade_share`) |
| `wade_share` | `body` | number | Optional. 0.2 to 1.0. The water depth above which the animal swims, as a share of its height. Absent: the value of the class. The files of the Gallimimus and the Dilophosaurus have 0.52 | `BodyProfile` (for `SwimTravel`, `SwimEffort`, `WaterNodes`) |
| `waterline` | `body` | number | Optional. 0.2 to 0.9. The share of its height that is under water while the animal floats. Absent: the value of the class. All seven Beta files set it, each for its own model (D742) | `BodyProfile` (for `SwimTravel`, `SwimEffort`, `WaterNodes`) |
| `spine` | `body` | object (see "Body spine") | Optional. The reaches and the trunk of an adult, in blocks. Absent: the trunk is the box of the animal, and nothing reaches out of it. All seven Beta files set it | `Dinosaur`, `LevelBodies`, `HerdSpacing` |
| `spit_opening` | `mouth` | object: `side`, `up`, `forward` (numbers) | Optional. The point where the spit leaves the mouth, in blocks from the feet of an adult of the height `base_height_blocks`. `side` is toward the animal's right. Each number is −16 to 16. No Beta file sets it: F2.14 measures it on the model | planned: F2.24 |
| `colour` | `eyeshine` | hex colour | Required in the block. The colour of the iris in the dark, in `#RRGGBB`. The Tyrannosaurus has `#C8F03C`, the Dilophosaurus `#D9D93A`, the Velociraptor `#FFB93C`, the Triceratops `#FF5A1E`, the Brachiosaurus `#96FFAA`, the Gallimimus `#96D7FF`, the Parasaurolophus `#E4F06A`. The eyes of a species with no block stay dark (D812) | `SkinData`, `GlowMasks` |
| `pupil` | `eyeshine` | number | Optional, default 0.55. 0 to 1. How bright the pupil is, as a share of `colour` (D812) | `SkinData`, `GlowMasks` |
| `eat_rate_per_day` | `carried_over` | number | Required. Above 0, at most 100: a safety ceiling for the daily need schedule, not a balance value. The hunger steps of an animal in a day. It takes one at dawn and the others at random times of its active hours. When several are due at once, because its chunk was unloaded, it takes one | `DinoNeedsUtils`, `Dinosaur`; until F2.5 |
| `drink_rate_per_day` | `carried_over` | number | Required. Above 0, at most 100: a safety ceiling for the daily need schedule, not a balance value. The thirst steps of an animal in a day, with the rules of `eat_rate_per_day` and random times of their own | `DinoNeedsUtils`, `Dinosaur`; until F2.5 |
| `hunger_drain_days` | `carried_over` | number | Required. 0.25 to 30. The in-game days in which the hunger steps empty a full bar. An empty hunger bar costs 1 health each 4 seconds. All seven Beta files set 2 (D258) | `DinoNeedsUtils`; until F2.5 |
| `thirst_drain_days` | `carried_over` | number | Required. 0.25 to 30. The in-game days in which the thirst steps empty a full bar. An empty thirst bar costs 1 health each 2 seconds. All seven Beta files set 1 (D259) | `DinoNeedsUtils`; until F2.5 |
| `stamina_drain_per_second` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.5 |
| `uncomfortable_threshold` | `carried_over` | number | Required. A fraction of the thirst maximum. Below it the animal looks for water, until its bar is full. All seven Beta files set 0.75 | `DinoNeedsUtils`; until F2.5 |
| `rage_threshold` | `carried_over` | number | Required. A fraction of a need's maximum | `DinoNeedsUtils`, `HerdNeeds`; until F2.5 |
| `can_form_group` | `carried_over` | boolean | Required | planned: F2.10; until M2 |
| `max_social_need` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.5 |
| `taming_trust_threshold` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.21 |
| `vision_quality` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.21 |
| `aggression_level` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.21 |
| `intelligence` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.21 |
| `fertility_chance` | `carried_over` | number | Required | `DinoNeedsUtils`; until F2.22 |
| `immunity` | `carried_over` | number | Required | `DinoNeedsUtils`; until M2 (no package named yet) |

The fossil biome groups are `caves`, `hills`, `desert`, `badlands`, `plains`, `forest`, `taiga`, `swamp` and `river`, in priority order. The tag `projectnublar:fossil_group/none` excludes a biome from every group. Amber selection uses species whose depth overlaps the amber's period band and whose `biomes` object gives the amber's group a positive percentage. If no candidate has positive weight, selection falls back to the nearest depth, breaking ties by species id.

## Idle

A standing animal is calm in its main idle for a time between the two `calm_ticks`. Then it does one act, such as a sniff or a look, from its start to its end, and it is calm again. After a walk, a meal, a hit or a rest it starts with a calm time. It does not repeat one of its last two acts while it has a third one. While its herd travels or it floats, it does no act.

| Key | Type | Rule |
| --- | --- | --- |
| `calm_ticks` | list of 2 whole numbers | Required in the object. 0 to 600, in ticks |
| `acts` | object: name of a clip to whole number | Optional. 0 to 100: how often the act comes against the others. An act that is not named has 1, and one with 0 never comes. At most 24 weights that are not 1; a name has at most 32 bytes in UTF-8 |

The acts are the clips `idle2`, `sniffair`, `sniffair_2`, `sniffground`, `lookleft`, `lookright`, `lookaround`, `shakehead`, `headshake`, `head_shake`, `shakebody`, `scratch`, `scratch_2`, `sneeze`, `yawn` and `curious`. An act that the model of the animal lacks drops out.

| Species | `calm_ticks` | `acts` |
| --- | --- | --- |
| Tyrannosaurus | 240 to 440 | `sniffair` 3, `sniffground` 3, `lookleft` 2, `lookright` 2 |
| Velociraptor | 120 to 240 | `lookleft` 3, `lookright` 3, `lookaround` 3, `sniffair` 2, `sniffground` 2 |
| Dilophosaurus | 320 to 560 | `curious` 3, `lookleft` 2, `lookright` 2 |
| Triceratops | 240 to 440 | `sniffground` 3, `lookleft` 2, `lookright` 2 |
| Brachiosaurus | 240 to 400 | `lookleft` 2, `lookright` 2, `sniffair` 2 |
| Gallimimus | 100 to 200 | `lookleft` 3, `lookright` 3 |
| Parasaurolophus | 160 to 320 | `quadruped_to_stand` 4, `sniffground` 3, `lookleft` 2, `lookright` 2 |

### Strolls, looks and small acts

These keys are on the server only. They do nothing in the game yet: the later tasks of F2.3 read them.

| Key | Type | Rule |
| --- | --- | --- |
| `strolls` | list of objects | Optional. 1 to 8 kinds of walk, each with the stand after it. Absent: one kind, a walk of 100 to 200 ticks and a stand of 200 to 600 |
| `strolls.name` | text | Required. What a message about the kind calls it |
| `strolls.walk_ticks` | list of 2 whole numbers | The least and the most time of the walk. 20 to 2,400, in ticks. A kind has `walk_ticks` or `walk_blocks`: both or neither stops the file |
| `strolls.walk_blocks` | list of 2 whole numbers | The least and the most way of the walk. 1 to 64, in blocks |
| `strolls.stand_ticks` | list of 2 whole numbers | Required. The least and the most time of the stand. 20 to 2,400, in ticks |
| `strolls.weight` | whole number | Optional. 1 to 100, default 1. How often the kind comes against the others |
| `looks` | object | Optional. An object that leaves out one of its keys stops the file. Absent: 0.5, 16, 400, 600 and 1,200, in the order of the next rows |
| `looks.chance` | number | 0 or more and below 1. The chance of a look at somebody who walks by |
| `looks.range_blocks` | whole number | 4 to 32, in blocks. How near somebody must be for that look |
| `looks.again_after_ticks` | whole number | 0 to 24,000, in ticks. How long the same one gets no further look |
| `looks.check_every_ticks` | whole number | 20 to 24,000, in ticks. The middle of the time between two looks for danger. Each time is drawn anew, from 0.5 to 1.5 times this number |
| `looks.own_group_every_ticks` | whole number | 0 to 24,000, in ticks. The time between two looks at its own group |
| `act_chances` | object: key of an act to number | Optional. 0 or more and below 1: the chance of the act when it has its reason. An act that is not named has 0 |
| `relaxed_after_ticks` | list of 2 whole numbers | Optional. The least and the most time, each 0 to 24,000, default 400 to 600, in ticks. A least above the most stops the file. How long it stands with nobody near and no need before one relaxed act |
| `used_to_ticks` | whole number | Optional. 1 to 24,000, default 2,400, in ticks. How long somebody stays around until the animal is used to them |
| `shallows` | number | Optional. 0 to 4, default 0. How much the animal likes to stand in shallow water |

The keys of `act_chances` are `look_around`, `sniff_air`, `sniff_ground`, `sneeze`, `shake_head`, `shake_body`, `yawn`, `scratch`, `second_pose`, `claw_tap`, `peek`, `head_tilt`, `snort`, `two_legs` and `greet`. A key for an act that the model of the animal has no clip for does nothing, and it does not stop the file. A look to one side has no key: its chance is `looks.chance`. No chance can be 1, so no file makes a small act certain.

| Species | Kind | Walk | Stand, in ticks |
| --- | --- | --- | --- |
| Tyrannosaurus | `pen_crossing` | 200 to 400 ticks | 200 to 500 |
| Tyrannosaurus | `long_patrol` | 800 to 1,800 ticks | 300 to 600 |
| Velociraptor | `prowl` | 160 to 300 ticks | 100 to 300 |
| Velociraptor | `long_patrol` | 600 to 1,200 ticks | 300 to 800 |
| Dilophosaurus | `wait_and_move` | 80 to 200 ticks | 400 to 1,200 |
| Dilophosaurus | `curious_wander` | 60 to 120 ticks | 160 to 400 |
| Dilophosaurus | `long_roam` | 400 to 800 ticks | 400 to 800 |
| Triceratops | `steps` | 2 to 3 blocks | 600 to 1,800 |
| Triceratops | `new_patch` | 7 to 14 blocks | 600 to 1,800 |
| Triceratops | `pen_part` | 14 to 28 blocks | 300 to 900 |
| Triceratops | `long_walk` | 300 to 600 ticks | 600 to 1,200 |
| Brachiosaurus | `tree_to_tree` | 22 to 45 blocks | 300 to 900 |
| Brachiosaurus | `body_length` | 16 blocks | 300 to 900 |
| Brachiosaurus | `long_walk` | 400 to 1,200 ticks | 600 to 1,800 |
| Gallimimus | `ostrich` | 380 to 500 ticks | 80 to 440 |
| Gallimimus | `pecking_steps` | 3 to 6 blocks | 200 to 600 |
| Parasaurolophus | `grazer` | 60 to 120 ticks | 400 to 1,200 |
| Parasaurolophus | `wander` | 160 to 300 ticks | 200 to 600 |

| Species | `chance` | `range_blocks` | `again_after_ticks` | `check_every_ticks` | `shallows` |
| --- | --- | --- | --- | --- | --- |
| Tyrannosaurus | 0.75 | 16 | 400 | 600 | 0.5 |
| Velociraptor | 0.75 | 16 | 60 | 600 | 0.0 |
| Dilophosaurus | 0.75 | 16 | 400 | 600 | 1.0 |
| Triceratops | 0.5 | 12 | 400 | 600 | 1.0 |
| Brachiosaurus | 0.2 | 16 | 400 | 600 | 1.0 |
| Gallimimus | 0.75 | 24 | 400 | 300 | 0.5 |
| Parasaurolophus | 0.75 | 24 | 400 | 300 | 1.0 |

All seven have `own_group_every_ticks` 1,200, `relaxed_after_ticks` 400 to 600 and `used_to_ticks` 2,400. In the next table, "-" is an absent key: no model of the species has a clip of the act.

| Act | Tyrannosaurus | Velociraptor | Dilophosaurus | Triceratops | Brachiosaurus | Gallimimus | Parasaurolophus |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `look_around` | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 |
| `sniff_air` | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 |
| `sniff_ground` | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | - | 0.5 |
| `sneeze` | 0.125 | 0.125 | 0.125 | - | 0.125 | - | 0.125 |
| `shake_head` | 0.33 | 0.33 | 0.33 | 0.33 | 0.33 | - | 0.33 |
| `shake_body` | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | - | 0.5 |
| `yawn` | 0.33 | 0.33 | 0.33 | - | 0.33 | - | 0.33 |
| `scratch` | 0.33 | 0.33 | 0.33 | - | 0.33 | - | - |
| `second_pose` | - | 0.5 | - | - | 0.5 | - | - |
| `claw_tap` | - | 0.5 | - | - | - | - | - |
| `peek` | - | 0.67 | - | - | - | - | - |
| `head_tilt` | - | 0.67 | 0.67 | - | - | - | - |
| `snort` | 0.5 | - | - | - | - | - | - |
| `two_legs` | - | - | - | - | - | - | 0.33 |
| `greet` | 0.0 | 0.0 | 0.0 | 0.0 | 0.0 | - | 0.0 |

## Body spine

`body.spine` says how far the body of an adult reaches from its origin and where its trunk is. It decides how much room the animal needs to turn, and how far the animals of a herd stay apart. All values are in blocks, for an adult of the height `base_height_blocks`; a smaller animal has them in its own size. An object that leaves out one of these keys stops the file.

| Key | In | Type | Rule |
| --- | --- | --- | --- |
| `nose_reach` | `spine` | number | Required. 0 to 32. From the origin ahead to the tip of the nose |
| `chest_reach` | `spine` | number | Required. 0 to 32. From the origin ahead to the front of the trunk |
| `hip_reach` | `spine` | number | Required. 0 to 32. From the origin back to the end of the trunk |
| `tail_reach` | `spine` | number | Required. 0 to 32. From the origin back to the tip of the tail |
| `half_width` | `spine` | number | Required. 0 to 32. Half the width of the torso and the legs |
| `trunk` | `spine` | list of objects | Required. Exactly two boxes, each a square seen from above: the front one, then the rear one |
| `ahead` | `trunk` | number | Required. −16 to 16. The centre of the box ahead of the origin; a negative value lies behind it |
| `side` | `trunk` | number | Required. Above 0, at most 16. The side of the square |
| `bottom`, `top` | `trunk` | number | Required. −16 to 32. The bottom and the top of the box, up from the feet. `bottom` is below `top` |

## Leaves

`movement.leaves` says what the animal does at the leaves of a tree.

| Key | Type | Rule |
| --- | --- | --- |
| `mode` | one of `pass`, `break`, `solid` | Optional, default `pass`. With `pass` the animal goes through leaves, and they stay. With `break` it goes through them, and it breaks the leaves that its body touches while it runs or charges. With `solid` leaves stop it |
| `break_from_growth` | number | Optional, default 0. 0 to 1. For `break` only: the growth from which the animal breaks leaves. A smaller one goes through them, and they stay |

## Pace, heights and gait

`movement.pace`, `movement.heights` and `movement.gait` hold the motion of an adult of the height `base_height_blocks`. The walking of F2.2 reads them: an animal then walks at any pace from `amble_speed` to `run_speed`. Even steps of its wish are even factors of its speed: half way, a Tyrannosaurus goes 3.82 blocks per second. A smaller animal has these lengths times its size ratio.

| Key | Object | Type | Rule |
| --- | --- | --- | --- |
| `amble_speed` | `pace` | number | Required. Above 0 and below `run_speed`, in blocks per second. The slowest pace |
| `calm_half_turn_seconds` | `pace` | number | Required. 0.5 to 30. The time of a calm half turn on the circle of `turn_radius_blocks`, at the fastest calm pace on it |
| `speed_up_per_second` | `pace` | number | Required. Above 0. How much faster a calm animal gets in a second, in blocks per second |
| `brake_per_second` | `pace` | number | Required. Above 0. How much slower it gets in a second, in blocks per second |
| `walk` | `heights` | number | Required. Above 0. The free height that it needs upright, in blocks |
| `duck` | `heights` | number | Optional. Above 0 and below `walk`. The same with the body low. Absent: the species does not duck. Only the Tyrannosaurus does |
| `feet_settle_seconds` | `gait` | number | Optional. Above 0. How long after a stop the legs go back to the default pose. Absent: the feet stay as they landed, as those of the Triceratops and the Brachiosaurus |
| `walk_clip_speed`, `run_clip_speed` | `gait` | number | Required. Above 0, in blocks per second. The ground speed that each clip is made for: its way per cycle over its length. Only the walk clip shows up to 1.1 of the first one, only the run clip from 0.97 of the second one on, and a mix of both between them. So 1.1 of the first one is below 0.97 of the second one |
| `walk_cycle_blocks`, `run_cycle_blocks` | `gait` | number | Required. Above 0. The way of one step cycle of each clip, in blocks |
| `stalk_cycle_blocks` | `gait` | number | Optional, for a species with `heights.duck`. Above 0. The way of one step cycle of its stalk clip, in blocks |
| `run_shift` | `gait` | number | Required. −1 to 1. How far the run clip is behind the walk clip, in step cycles, so that both have the same foot on the ground |
| `leg_shifts` | `gait` | object | Required. The same for each leg against the body: `left` and `right`, the hind legs, and for an animal on four legs also `front_left` and `front_right`. Each −1 to 1 |
| `upright_walk` | `gait` | object | Optional, for a species that walks on four legs and runs on two, as the Parasaurolophus. Its walk on two legs: `clip_speed`, the ground speed that the clip is made for, and `cycle_blocks`, the way of one step cycle. Both above 0, and 1.1 of the speed below 0.97 of `run_clip_speed`. On four legs such an animal shows its walk clip alone at every pace, and on two a mix of this walk and the run: `run_shift` and `leg_shifts` are between those two |

A model of its own, such as that of the male Tyrannosaurus, has other steps than the model of the species. Its `gait` is in `movement.gait_by_model`, by the name of its model files with no namespace, at most 64 bytes in UTF-8. Such an entry has all keys of `gait`; nothing is taken from the species.

## Weight class file

The body values that species of about one size share are in one file, `data/projectnublar/body/weight_classes.json` (D758). A species names its class in `body.weight_class`, and each other key of its `body` block replaces one value of the class. A data pack can replace the file. The file of the top data pack counts whole: the classes of two packs do not mix.

```json
{
  "classes": {
    "light": {
      "adult_mass_kg": 150,
      "acceleration_ticks": 6,
      "wade_share": 0.55,
      "waterline": 0.5
    }
  }
}
```

| Key | Type | Rule |
| --- | --- | --- |
| `classes` | object: class name to class | Required. At least one class. A name has 1 to 32 characters: small letters, digits and `_` |
| `adult_mass_kg` | number | Required in each class. 0.1 to 200,000 |
| `acceleration_ticks` | whole number | Required in each class. 1 to 200 |
| `wade_share` | number | Required in each class. 0.2 to 1.0 |
| `waterline` | number | Required in each class. 0.2 to 0.9 |

A key that starts with `_` is a note. Any other unknown key stops the file from loading. When the file does not load, the last good classes stay, and the log gets one error. At the first load the mod's built-in classes take their place.

The shipped classes, each with `wade_share` 0.55 and `waterline` 0.5:

| Class | `adult_mass_kg` | `acceleration_ticks` | Species |
| --- | --- | --- | --- |
| `light` | 150 | 6 | Velociraptor, Gallimimus |
| `medium` | 900 | 8 | Dilophosaurus |
| `heavy` | 2,400 | 20 | Tyrannosaurus, Triceratops, Parasaurolophus |
| `titanic` | 8,000 | 30 | Brachiosaurus |

What a species file gets:

- With a `body` block: the values of its class, each replaced by the value in the block. A class that the weight class file does not have stops the species file. The species then uses the mod's built-in file, and the log names the class. The built-in file also knows the mod's built-in classes, so a data pack that leaves out a class takes no species of the mod out of the game.
- With no `body` block, for a species of the mod: the file loads with its own values and takes the `body` block of the mod's built-in file. The log gets one info line.
- With no `body` block, for any other species: an adult mass of 400 kg, 8 ticks to full speed, a wade share of 0.55 and a waterline of 0.5. The log gets one warning.

## Clades and prey lists

A species file puts its prey into three lists of clades. The clade of the target decides what the hunter does:

| The clade of the target is in | In game |
| --- | --- |
| `prey_preferences` | The species may hunt the target |
| `avoids` | The species may hunt the target only when it starves (its hunger is 0) |
| `never_attacks` | The species never hunts the target |
| no list, or the target has no clade | The lists say nothing: the species hunts the target by its other rules, as it hunts a cow, a pig or a player |

The lists do not replace the other hunt rules: a hunter that does not starve also leaves a target that is stronger than it is, and no hunter takes its own species. One exception: a hunter that starves also hunts its own species when the clade is in its `avoids` list, but never its family. They judge a hunt only, not the fight of two large carnivores over their place. A hunt ends when its prey comes into a clade that the hunter avoids or never attacks, for example after a `/reload`.

The clades of the shipped species:

| Species | `clade` |
| --- | --- |
| Tyrannosaurus | `tyrannosauridae` |
| Triceratops | `ceratopsia` |
| Parasaurolophus | `hadrosaurid` |
| Gallimimus | `ornithomimosaurid` |
| Brachiosaurus | `sauropodomorpha` |
| Velociraptor | `paraves` |
| Dilophosaurus | none (D963) |

Only the Tyrannosaurus has prey lists. It avoids `paraves` and `tyrannosauridae`, so it hunts a Velociraptor only when it starves, and another Tyrannosaurus only when it starves, and never its family. No shipped file has a `never_attacks` list: the key is for data packs. The Dilophosaurus has no clade, so no prey list can name it: each hunter judges it by its other rules.

### Animals of other mods

An entity type with no species file takes its clade from an entity type tag, `projectnublar:clade/<clade>`. The mod ships no such tag. A data pack adds one in `data/projectnublar/tags/entity_type/clade/<clade>.json`:

```json
{
  "values": [
    "minecraft:pig",
    { "id": "othermod:deer", "required": false }
  ]
}
```

Set `required` to `false` for an animal of another mod. Then the tag also loads when that mod is not there.

At each data load, the log gets one warning for each of these faults:

- A type that has a species file is in a clade tag. The tag has no effect on it, because only its species file can give its clade. This is so for a species file with no `clade` too.
- A type is in more than one clade tag. It gets no clade. The warning names the type and the tags.
- A species file has unknown names in its prey lists: `<id>: <n> unknown prey clades: <names>`. The file loads, and an unknown name has no effect. A name is known when a loaded species has it as its `clade`, when a clade tag has it, or when it is one of the 16 clades of the Tyrannosaurus prey table (`docs/codebase-analysis.md`, "Prey preferences on the card").

## Colour palettes

The `look.palettes` list gives the natural colours of the colour layers. At hatch, the game uses the entries for the rolled sex and the entries for both sexes. For an uncoloured layer with palettes, it picks a palette by weight, then rolls hue, saturation and lightness inside its ranges. It resolves offsets after the palette rolls. A layer with no player colour or applicable roll keeps its texture colour. Albino and melanistic hatches skip the palette roll.

Each entry names a `layer` (the layer's texture name, `base` for the base pass). Omit `variant` for the animal's own set. Set `sex` to `male` or `female`, or omit it for both sexes. Give each entry either a non-empty `palettes` list or an `offset`.

| Key | Type | Rule |
| --- | --- | --- |
| `palettes` | list of objects | Each palette has `hue`, `saturation`, `lightness` and an optional `weight`. An empty list stops the file. A palette with the same three ranges as one before it is left out, and the log gets one warning for the layer |
| `hue` | range of whole numbers | Required in each palette. `[20, 40]`, or one number for a range of one value. Degrees, 0 to 359. The start is at most the end; a red that crosses 0 is two palettes |
| `saturation`, `lightness` | range of whole numbers | Required in each palette. HSL percent, 0 to 100 |
| `weight` | whole number | Optional, default 10. Above 0. A weight of 0 or less stops the file |
| `offset` | object: `from` (a layer name), `hue`, `saturation`, `lightness` (whole numbers) | Shifts the source colour. Hue offset −180 to 180, saturation and lightness offsets −100 to 100. The source must have palettes in the same variant. A sex-specific entry can use a source for its sex or both sexes. A shared entry needs a shared source |
| `median` | object: `saturation`, `lightness` (numbers from 0 to 100) | Optional. The texture layer's median saturation and lightness. The renderer uses these values to apply the colour while keeping the texture detail |

The shipped natural palettes use the measured colour spread of each texture layer, from the 10th to the 90th percentile. The base is measured without the texels that another layer repeats in the same colour. A layer with a median saturation below 12 is near-grey: each of its palettes has one hue, the mean hue of the texels by chroma, and its rolls end at most 2 saturation points from the median after `colour_range`. Palettes of one layer with equal ranges are one palette with the sum of their weights. `tools/palettes/draft_palettes.py` writes `look.palettes` and `look._basis` and keeps the other keys. The Natural button uses the species palettes. The Random button uses any hue with saturation 20 to 35 and lightness 26 to 38.

### Colour families and links

The lists name layers of `look.palettes` by their layer name. A family or a link holds in every variant and sex that has its lead layer. Where the lead is missing, the other layers of the entry are layers like any other.

| Key | List | Type | Rule |
| --- | --- | --- | --- |
| `lead` | `colour_families` | layer name | Required. The layer that the members match. It is not in its own `members` |
| `members` | `colour_families` | list of layer names | Required. At least one |
| `chance` | `colour_families` | number | Optional. 0 to 1. The chance that a member hatches in a colour near the lead's. Default: `colors.family_chance` of the server config |
| `hue_span` | `colour_families` | whole number | Optional. 0 to 180. How far in degrees, each way, the hue of a match can be from the lead's. Default: `colors.family_hue_span` |
| `lead` | `colour_links` | layer name | Required. The layer that the follower follows |
| `follower` | `colour_links` | layer name | Required. It always takes a colour near the lead's |

Each name must be a layer with `palettes`, not a layer with an `offset`. A layer is in one family and in one link at most. A link follower is in no family and leads no link.

A species that lists no family has one by itself: the lead is the layer `base`, else `body`, and the members are all other layers but link followers and offset layers. A species with neither layer has no family. A species that lists a family has only the listed ones.

### A shade for each layer

No two colour layers of an animal may look the same shade. So each species needs palettes that can give every layer of the animal's own set a shade of its own, for each sex. The game checks this at each data pack load, after the other rules. It goes through the layers in this order: family leads, family members, link leads, then the others. An offset layer and a link follower go with the layer that they follow. Each layer takes the first colour of its palettes that is at least `colors.min_difference` (3.5 ΔE00) from the layers before it, on the colour that the game draws. The check tries hues in steps of 5 degrees, saturations in steps of 5 and lightnesses in steps of 2, and both ends of each range. A link follower must have palette colours inside its lead's hue ± `colors.family_hue_span` and lightness ± `colors.lightness_step`.

A layer that an animal of the set draws only on another model, such as the `crest` of the Velociraptor, is left out of the check.

When a layer finds no colour, the file does not load, and the log names the species, the sex and the layer. When a built-in file of the mod fails with the `colors` values of the server config, the whole game uses the default `colors.min_difference`, `colors.family_hue_span` and `colors.lightness_step` until these values change, and the log gets one line. The game tests the values at each data load and each time the server config loads or changes. At a world start the data packs load before the server config, so the files are checked with the default values first, and again when the config loads with other ones. A later change of the config checks the files at the next `/reload`.

## Skin sets

A skin set is one look of a species, for example the Sorna skin of the Velociraptor. Every species has a base set: the skin in its own texture folder. The list `look.variants` adds more sets. A set has its own textures. It can also have its own model, and its animals can be larger, smaller, faster or slower than the others of the species.

```json
"variants": [
  {
    "id": "sorna",
    "texture_set": "sorna",
    "biome_groups": ["badlands", "hills", "caves"],
    "model": {
      "files": "projectnublar:velociraptor_sorna",
      "height_blocks": 3.515,
      "bounds_width": 10.348,
      "bounds_height": 3.515
    },
    "overrides": {
      "growth": { "base_height_blocks": 2.3 }
    }
  }
]
```

| Key | Type | Rule |
| --- | --- | --- |
| `id` | string | Required. 1 to 32 bytes in UTF-8. Once in each file |
| `texture_set` | string | Required. The texture folder of the set, inside the folder of the species. 1 to 32 bytes: small letters, digits, `/`, `.`, `_` and `-` |
| `biome_groups` | list of biome groups | Optional, default empty. The biome groups whose fossils give the set. The base set has every group that no entry names |
| `biome_group` | biome group | Optional. The older key for one group. It counts as one more entry of `biome_groups` |
| `male_colour_strength` | number | Optional, default 1. 0.1 to 1. How strong the colours of a male are. At 0.65 they have 65 % of the chroma of a female's. The frill fades with them; eyes, mouth, teeth and claws do not |
| `model` | object (see below) | Optional. The model of the set. Without the key, the set draws on the model of the species |
| `files` | id, in `model` | Required in the object. At most 64 bytes in UTF-8. `projectnublar:velociraptor_sorna` names `geckolib/models/entity/velociraptor_sorna.geo.json` and `geckolib/animations/entity/velociraptor_sorna.animation.json`. The server reads the lengths of the clips from the files of the mod. For a model of a resource pack it uses fixed lengths |
| `height_blocks` | number, in `model` | Required in the object. 0.01 to 15. The height of the model at rest, as measured, in blocks. The game scales the model so that it is as high as the model of the species |
| `bounds_width`, `bounds_height` | numbers, in `model` | Required in the object. Above 0, at most 64. The space that the model needs, in blocks. The game draws the animal while a part of that space is on the screen |
| `overrides` | object | Optional. The values that the animals of the set have in place of those of the species |

The object `overrides` can hold only these keys. Each has the type and the range that it has in the block of the species.

- `growth`: `base_height_blocks`, `height_range_min`, `height_range_max`
- `movement`: `walk_speed`, `run_speed`, `turn_rate_deg_per_tick`, `hatchling_turn_rate_deg_per_tick`
- `body`: `acceleration_ticks`, `wade_share`, `waterline`

The game lays the overrides over the blocks of the species and checks the result with the rules of those blocks. So a set that names only `walk_speed` must not walk faster than the species runs, and a set of 14 blocks breaks a rule when the female size weight of the species is 1.1 (15.4 blocks). `stats.speed` is no override, because no code reads it.

A mistake costs as little as it can:

| Mistake | In game | Log |
| --- | --- | --- |
| An entry has no `id` or no `texture_set`, an unknown key, a wrong type, a value outside its range, an unknown biome group, or the `id` of an earlier entry | That skin set is not there. A named variant that wears it is not there either. The rest of the file loads | One error with the file, the entry and those named variants |
| `overrides` has an unknown key, a wrong type or a value that breaks a rule | The set is there with its look and its biomes. Its animals have every value of the species | One error with the file and the entry |
| Two entries name one biome group | The first one in the file gets the fossils of that group | One warning |

An animal with an `id` that its species does not have, for example after a data pack is gone, wears the base set and has the values of the species. It keeps its `id`: when the set comes back, the animal wears it again.

### The skin sets of the mod

Every biome group that this table does not name for a species gives the base set of that species. The Tyrannosaurus has only its base set.

| Species | `id` | Look | Model | Biome groups |
| --- | --- | --- | --- | --- |
| Velociraptor | `sorna` | Sorna, with the Sorna crest. The male has quills on his head | `velociraptor_sorna` | badlands, hills, caves |
| Dilophosaurus | `jptg` | One body for both sexes. The colours of the male are weaker (`male_colour_strength` 0.65) | of the species | badlands |
| Triceratops | `sorna` | Sorna | of the species | badlands, forest, taiga, hills |
| Parasaurolophus | `tlw` | TLW | of the species | plains, desert |
| Parasaurolophus | `jp3` | JP3 | of the species | forest, swamp, taiga |
| Parasaurolophus | `jw` | JW | of the species | badlands, caves |
| Brachiosaurus | `sorna` | Sorna | `brachiosaurus_sorna` | desert, forest, hills |
| Gallimimus | `jw` | JW | of the species | badlands, caves |

### The textures of a skin set

The class `SpeciesLayers` lists the layers of each set of the mod. A set that it does not know, such as one of a data pack, has the layers of the base set and its own files. `docs/art/f2.4-art-manifest.md` lists every file. A path starts at `assets/projectnublar/textures/entity/<species>/`:

| File | What |
| --- | --- |
| `<male or female>/<layer>.png` | A layer of the base set |
| `<texture_set>/<male or female>/<layer>.png` | A layer of another set |
| `shared/<layer>.png` in place of the folder of the sex | A layer with one file for both sexes. Its row in `SpeciesLayers` says so |
| `on_<model>/` in front of the folder of the sex | A layer that was painted again for the model of another set, so a young of two sets can wear it. For example `sorna/on_velociraptor/male/quills.png` |

A player whose game lacks a file of a set sees its animals in the base set, and the log of that game names the set and the file once. This holds for a texture, and for the model file and the animation file of a set with its own `model`, also when GeckoLib cannot read them. The animals then have the model and the clips of the species, at the height that the set gives them. The layer `crest` of a Velociraptor set has files for the other model only, because the body layers paint the crest of their own model.

### Colours of a pigment condition

An albino, a melanistic or another animal with a pigment condition takes its colours from `assets/projectnublar/pigment/<species>.json`. That file has one entry for each skin set and sex, with the layers by their names here. A resource pack can replace it. `tools/pigment/README.md`, "The table", describes the keys.

## Named variants

A named variant is a skin set with a name and gene values of its own, for example a Velociraptor with the name `blue`. The player can pick one in the Variant row of the Edit tab at 100 % DNA of the species. A pick puts on the skin set and sets the genes. It uses no edit slot.

```json
"named_variants": [
  {
    "id": "blue",
    "genes": { "aggression": 40, "intelligence": 25, "agility": 10 }
  }
]
```

| Key | Type | Rule |
| --- | --- | --- |
| `id` | string | Required. 1 to 32 characters: small letters, digits and `_`. Once in each file |
| `skin` | string | Optional. The skin set: an `id` of `look.variants` (see "Skin sets"). Without the key, the variant has the species' own set. An empty text or `null` is no `id` and stops the file, and so does an `id` that the file never lists. |
| `genes` | object: gene name to number | Required. At least one gene. The percent of each gene, −100 to 100. Only these genes: `aggression`, `intelligence`, `social`, `tamability`, `nocturnal`, `stress_tolerance`, `agility` |

The animal gets each value cut to the range of the gene sliders at 100 % DNA, `editing.slider_range.at_full` in the [server config](config-reference.md). With a range of 30, `40` gives +30 and `-45` gives −30. The log names each gene that the range cuts.

A fault in one entry, or a list that is too long, stops the file from loading. One case is different: a named variant whose skin set has a mistake goes with that set, and the rest of the file loads.

## Fossil set files

Place a set at `data/<namespace>/fossil_sets/<path>.json` and refer to it with `<namespace>:<path>` in the species file's `fossil.fossil_set`. A data pack can replace a set by providing the same id. The server loads the sets and rebuilds `FossilTable` on data pack reload.

| Key | Type | Rule |
| --- | --- | --- |
| `pieces` | list of objects | Required. Each piece name occurs once. The weights must sum to a positive number at most 2,147,483,647 |
| `piece` | string | Required in each entry. Use the saved name in `FossilPiece` for a piece registered for this species |
| `weight` | whole number | Required in each entry. Relative draw weight from 0 to 2,147,483,647 |
| `quantity_max` | whole number | Required in each entry. Skeleton cluster limit from 1 to 2,147,483,647. `fossils.over_max_chance` controls rolls above the limit |

Keys starting with `_` are notes at the root and inside piece entries. Other unknown keys and invalid values cause the loader to log and omit the set. `FossilTable` omits and logs species with no usable depth, no loaded set or no registered block pieces. An entry with no block for that species keeps its weight. If drawn, its position stays host stone and the table logs a warning about the entry when it rebuilds.

## Keys that are not in the files yet

These keys are in the backlog, but no format is settled. The codec does not know them, so a file that has one does not load.

| Key | Status |
| --- | --- |
| `flee_list` | Not in the codec; added by F2.21 |
| `reach_band` | Not in the codec; added by F2.9 |
| `idle_weights` | Not in the codec; added by F2.3 |

`risk_behaviours` is also outside the species codec. The settings apply to all species and live under `editing.risk_behaviour` in the [server config](config-reference.md).
