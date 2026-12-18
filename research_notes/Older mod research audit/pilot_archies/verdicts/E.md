# Verdicts, group E: assets (models, clips, rider and item clips, particles, sounds, blocks, items, textures)

Plan base: `m1/fossil-to-egg`, up to D930. "Backlog" = `docs/plan/engineering-backlog.md` line. "12.8 §3" = `docs/codebase-analysis.md` 12.8 and the report `reports/Archies Dinosaurs and Astemir Re-Lib for the plan.md` section 3 ("Left out"): no Bedrock particle runtime, no post effects, no player body clips, no worn gear, no trader or totems.

Rule used for every clip row: agents make no clips (D331) and no clip is treated as available unless Nublar's Art list has it. A fantasy clip is never "waits for art"; only a Nublar row could be.

| ID | Verdict | Plan link | Lands in | Why |
|---|---|---|---|---|
| E-001 | not a fit | 12.8 §3 (trader companion) | — | Rig of the trader NPC; Nublar's people are F4.1 paleontologists and villagers. |
| E-002 | in plan | D333; backlog 5065 (head look) | F2.3 (M2) | Head aim clamped to ±60° by Molang in a 0-length clip; Nublar turns the head in code with per-species limits (`getMaxHeadYRot`). |
| E-003 | in plan | D338, D360; backlog 5090 (breathing sway) | F2.3 (M2) | Breathing written as a sine in the idle clip; Nublar adds it as the IdleSway code layer with a per-animal phase. |
| E-004 to E-011 | not a fit | 12.8 §3 | — | Trader NPC clips. |
| E-012 | not a fit | E-698 | — | Trader clip that no code plays. |
| E-013 | not a fit | D500, D339; backlog 5223 | — | Fantasy flyer rig (All Rights Reserved). Its named locators with offsets (head, bite, foot, passenger) match Nublar's measured effect points in species data, already in plan; the passenger seat point belongs to R04 riding (D487). |
| E-014, E-019 to E-021, E-028 | not a fit | — | — | Fantasy flyer idle, attacks and ground death. |
| E-015 | in plan | D745; backlog 5110 | F2.3 (M2) | Blink by scaling eye bones; Nublar blinks by a swept eyelid texture layer and never scales eye cubes. |
| E-016 | in plan | backlog 3869 (idle acts, "shake body") | F2.3 (M2) | Body shake is a planned idle act for every species. |
| E-017 | in plan | D409; backlog 5142, 5252 | F2.3 (M2) | Walk clip fires foot dust at the claw that lands (0 s and 1.04 s); Nublar's footstep key names the foot. |
| E-018 | in plan | backlog 6616 (threat display), 5210 (roar breath) | F2.6, F2.3 (M2) | A scream warning with its own sound and mouth effects is the planned warning display. |
| E-022, E-026 | later | D392, D484; backlog 8721 | R02e (Release 1) | Takeoff and landing one-shots blended in over 0.15 s and held until the next state, with ground debris at the feet on takeoff: reference for Pteranodon flight once its clips exist. |
| E-023 to E-025 | later | D392; backlog 8722 | R02e (Release 1) | Flap loop, glide loop while gliding and a hover loop weighted by flight motion: reference for the Pteranodon's flap and soar blend. |
| E-027 | later | D392 | R02e (Release 1) | Air attack clip: reference for the Pteranodon dive. |
| E-029 to E-031 | later | D392 ("air death"), D404; backlog 5273 | R02e (Release 1) | Air death in three parts: a fall loop plays while the body falls (`isFallingDead`), then a ground-impact one-shot; the impact is where the D404 `body_impact` key goes. E-029 itself is never played. |
| E-032 to E-051 | not a fit | D155; spec "One adult model per species" | — | Baby flyer model and its clips (E-034 `knock` is never played); Nublar has no baby models, the adult scales down. |
| E-052 | not a fit | — | — | Fantasy sea serpent rig. |
| E-053, E-081 | in plan | D333; backlog 5065 | F2.3 (M2) | Head aim at half the target angle; Nublar's head look spreads the turn over the neck by a weight curve. |
| E-054, E-083 | not a fit | — | — | Empty clips for a water-breathing gift. |
| E-055 | in plan | D403; backlog 5077 (tail lag) | F2.3 (M2) | Tail turned by yaw ÷ 3 per bone (and never played); Nublar uses a damped spring chain per tail bone. |
| E-056, E-082 | in plan | D745 (open eyes while resting awake); backlog 5002 | F2.3 (M2) | Empty or one-key eye clip; Nublar shows eyes by the eyelid layer and counts a 0-bone clip as missing. |
| E-057 to E-061, E-064 to E-068, E-070 to E-075, E-078 to E-080 | not a fit | — | — | Sea serpent idle, sleep, wake, swim, bite, bury, special, camo, death and coral removal clips (adult and baby). |
| E-062, E-063, E-076, E-077 | later | D532; backlog 9082 (prey handling candidates) | Unassigned backlog (candidates) | Grab and drag-down attack: reference for the prey-handling candidate; it needs a contact clip only the artist makes (D331). |
| E-069 | not a fit | D155 | — | Baby sea serpent model. |
| E-084, E-103 | not a fit | — | — | Fantasy shelled quadruped rigs. |
| E-085 to E-092, E-095 to E-097, E-099, E-100 | not a fit | — | — | Shelled quadruped idle, death, gaits, burrow (bury, hide, emerge), attacks and lie-down clips. Their hit ticks are already plan reference numbers (report §5). E-091 hides bones by scale 0 inside a pose clip; Nublar hides bones in code through GeckoLib visibility (backlog 3124). |
| E-093 | in plan | backlog 6627 (charge details) | F2.6 (M2) | A strike played at a run is the planned Triceratops ram. |
| E-094 | in plan | D501, D502; backlog 5210, 5236 | F2.3 (M2) | Roar fires spit at the jaw (0.58 s) and a ring at a head point (0.625 s); Nublar starts roar saliva and rings at measured mouth points from clip events. |
| E-098 | in plan | backlog 5238 (plant bits) | F2.3 (M2) | Leaves fall from the jaw at 0.28 s of the eat clip: the planned plant bits. |
| E-101, E-102 | in plan | backlog 5250 (Zzz) | F2.3 (M2) | Zzz particle and rest sound at the head when the rest clip starts. |
| E-104 to E-120 | not a fit | D155 | — | Baby shelled quadruped clips. |
| E-121 | in plan | backlog 4959, 4963 (B111b) | F2.3 (M2) | The baby rest clip names a locator the model lacks; Nublar's bake fails a bad event name and logs a missing bone once. |
| E-122 | not a fit | — | — | Fantasy horned rig; its IK-named legs are the planned leg IK (F2.1). |
| E-123 to E-126, E-128, E-130, E-132 | not a fit | — | — | Horned quadruped idle, death, gaits, lava-eating and attacks. |
| E-127 | in plan | backlog 6627 | F2.6 (M2) | A charge loop driven by run speed; the Triceratops ram is planned with its own charge rules. |
| E-129 | in plan | backlog 6616, 6630 (Triceratops `roar` then `ramwindup`) | F2.6 (M2) | A 4 s warning clip before the charge is the planned warning display. |
| E-131 | in plan | D341; backlog 5057 (head overlay) | F2.3 (M2) | An attack keyed on the upper body only, played while moving; the plan already marks the Triceratops attack clips as overlay-ready over a walk. |
| E-133, E-134 | in plan | D503; backlog 5237 | F2.3 (M2) | Drink drips fired from clip events at the jaw (2.67 s, 6.54 s); Nublar's water leaves along the mouth seam. |
| E-135 to E-146 | not a fit | D155 | — | Baby horned quadruped. |
| E-147 to E-150, E-152, E-153, E-155 | not a fit | — | — | Blind sculk raptor rig and its gaits, bite, ranged attack and death. |
| E-151 | in plan | backlog 4893 (board clips, SniffAir) | F2.3 (M2) | Sniff clip; every Nublar species has a sniff idle act. |
| E-154 | in plan | F2.3 "Velociraptor threat screech" | F2.3 (M2) | Raptor scream; the Velociraptor screech is planned apart from the pack call. |
| E-156 to E-164 | not a fit | D155 | — | Baby sculk raptor. |
| E-165, E-166 | not a fit | F2.5 nests | — | Nest block-entity model with egg bones; Nublar nests hold placed egg entities, not a nest model. |
| E-167 to E-169 | not a fit | D504 | — | Sonic projectile model; Nublar's only Beta projectile, the Dilophosaurus spit, is drawn as particles. |
| E-170 to E-184 | not a fit | 12.8 §3 (boss) | — | Boss rig and clips (run bites, listen, roar, explosion, warts, tendrils). |
| E-185 to E-198, E-202 to E-205 | not a fit | — | — | Clawed biped rig, gaits, rest, climb, eat and attack combo. |
| E-199 to E-201 | in plan | D754; backlog 4931 | F2.3 (M2) | Jump, fall loop and landing; the Velociraptor plays its `jump/fall` clip during the two-block jump. |
| E-206 to E-232 | not a fit | D155 | — | Baby clawed biped and its effect timelines; E-227 and E-230/E-231 name a missing locator and missing particles, covered by E-121 and E-498. |
| E-233, E-234 | not a fit | — | — | Thrown-block projectile. |
| E-235 to E-267 | not a fit | D494; F4.3 (guns blocked) | — | Weapon held-item models and first- and third-person item clips; the plan has no melee weapons, and an animated in-hand model is decided per item. |
| E-268 to E-272 | in plan | backlog 2907 (F1.9 egg models) | F1.9 (M1, done) | One egg model per species exists in Nublar (asset repo egg models). |
| E-273 | in plan | D895; backlog 2907 (shake in 3 stages) | F1.9 (M1, done) | Squash-and-stretch hatch clip (never played); Nublar's placed egg rocks in 3 stages and comes apart (D895). |
| E-274 to E-279 | not a fit | D155 | — | Adult and baby models share clip names; Nublar has one adult model per species. |
| E-280 | in plan | D333; backlog 5002 | F2.3 (M2) | Pose clips that aim by Molang, and 0-key clips; Nublar aims in code and its clip test fails a 0-bone clip. |
| E-281 | in plan | backlog 5002; F2.3 "a clip with 0 bones counts as missing" | F2.3 (M2) | Empty marker clips; Nublar forbids them. |
| E-282 | not a fit | F2.3 "the task plan maps board names to file clip names" | — | Naming slip. |
| E-283 | not a fit | — | — | Art slip in a baby clip. |
| E-284 | not a fit | backlog 5006 | — | Spring easing is an Astemir-only key form; Nublar's clip test requires keys that GeckoLib and Blockbench both open. |
| E-285 | not a fit | — | — | Nest egg removal clip. |
| E-286 to E-297 | not a fit | 12.8 §3 (no player body clips); D494 | — | Player body clips for weapons. |
| E-300 to E-302, E-304, E-306, E-308 to E-311, E-313 to E-317, E-319 to E-321, E-323, E-325 to E-328, E-333 to E-341, E-343, E-345, E-346, E-348 to E-357, E-359, E-361 to E-377, E-379, E-380, E-382 | later | D487, D761; backlog 8775, 8788 | R04 (Release 1) | Rider pose clips per mount action (idle, gaits, attacks on trigger, eat, drink, death): reference for the R04 riding design. They need a player animation system that the plan leaves out (12.8 §3), so R04 starts from the vanilla seated pose. |
| E-298, E-299, E-303, E-305, E-307, E-312, E-318, E-322, E-324, E-342, E-344, E-347, E-358, E-360, E-378, E-381 | not a fit | E-698 | — | Rider clips that no code plays (`*_auto`, `static`, the legacy `death_air_initial_v1`). |
| E-329 to E-331 | later | D532; backlog 9082 | Unassigned backlog (candidates) | Victim pose clips for a player who is grabbed, dragged and buried: reference for prey handling of a player; needs player animation (left out). |
| E-332 | not a fit | — | — | 0-key reset clip. |
| E-383 | later | D487 | R04 (Release 1) | Rider and mount clips of one action differ in length (up to 0.37 s), so one is cut or held; if R04 adds rider poses, a test should match each to its mount clip. |
| E-384 | later | D487 | R04 (Release 1) | Rider poses exist for only some mounts; R04 must give each rideable species (Triceratops, Gallimimus, Brachiosaurus) a pose or the vanilla seat. |
| E-385, E-386 | not a fit | — | — | Legacy duplicate and naming slips in the rider file. |
| E-387 | not a fit | E-698 | — | Paired `_auto` and `_trigger` rider attack copies; only the triggers play. |
| E-388 | decision | none found ("amber.*particle", "glint", "sparkle"); backlog 2299 (amber ore look) | F1.5b (M1, holds the open ore rule) | Amber ore gives off slow glowing specks (5 per second, 0.5 to 2 s); choice: should Nublar's amber ore show a faint glint so players spot it on cave walls, with an agent-made sprite (D330)? |
| E-389, E-390, E-462, E-483 to E-486 | in plan | backlog 5245 (air trails) | F2.3 (M2) | Bite, beak and tail slash sprites at attack times; Nublar draws an air trail from the striking bone's tip, not a fixed slash sprite. |
| E-391 | in plan | D404; backlog 5273 | F2.3 (M2) | Landing dust; Nublar's body-impact dust covers a body that hits the ground. |
| E-392 | in plan | D340, D409; backlog 5252, 5142 | F2.3 (M2) | Step dust at the claw that lands. |
| E-393 | later | D392 | R02e (Release 1) | Block-textured debris kicked up at takeoff: reference for Pteranodon takeoff. |
| E-394 to E-397 | not a fit | D502 | — | Clean sound-wave rings of a scream; D502 says clean rings read as a special attack. |
| E-398, E-399, E-401 | in plan | D504; backlog 5240 | F2.3, F2.6 (M2) | Spit trail and projectile; the Dilophosaurus spit is planned as a ragged black glob with flecks. |
| E-400 | not a fit | E-700 | — | Area spit that nothing fires. |
| E-402 to E-407 | not a fit | E-700 | — | Unregistered baby particles and the water-breathing bubbles. |
| E-408, E-409, E-433, E-434, E-439, E-440, E-473 to E-475 | in plan | D501, D502; backlog 5210, 5236 | F2.3 (M2) | Roar and warning spit and rings at the jaw; planned as flung saliva and organic rings at mouth points. |
| E-410, E-411, E-432 | in plan | backlog 5250 (Zzz and sleep bubbles) | F2.3 (M2) | Sleep bubbles and Zzz. |
| E-412 to E-424 | later | D484; backlog 4878 | R02d, R02e (Release 1) | Swim wake, surface breach and spray: reference for the aquatic breach and dive effects. |
| E-425 | in plan | D340; backlog 5252 | F2.3 (M2) | A Java-style particle that plays a list of sprites by age, the way Nublar's dust type plays its four frames. |
| E-426 to E-428, E-447, E-448, E-476, E-477, E-481, E-482 | in plan | D340, D357, D406; backlog 5252 | F2.3 (M2) | Run, charge and walk dust, some textured from the block under the foot; Nublar tints dust with vanilla's terrain particle colour. Their "not over lava" check matches the plan's "no dust where the body lands in water". |
| E-429, E-446 | in plan | D404; backlog 5273 | F2.3 (M2) | Ground-strike debris at a tail stomp; planned as body-impact dust for the Brachiosaurus stomp and the Triceratops ram. |
| E-430, E-435 to E-437 | not a fit | — | — | Burrow and emerge debris. |
| E-431, E-443 to E-445, E-487 | in plan | backlog 5238 (plant bits) | F2.3 (M2) | Leaf and chip bits from the jaw at eat-clip times. |
| E-438 | in plan | D409; backlog 6630 (`ramwindup`) | F2.3, F2.6 (M2) | Debris at the pawing foot during the warning; a footstep key on that foot in `ramwindup` gives the same with the planned dust. |
| E-441 | in plan | D514 | F2.3 (M2) | Nose steam at the nostrils on a strike: the planned snort effect at the nostrils. |
| E-442 | in plan | D503; backlog 5237 | F2.3 (M2) | Drink drips. |
| E-449 | not a fit | — | — | Bow arrow trail. |
| E-450 to E-454 | not a fit | — | — | Sonic projectile. |
| E-455 to E-461, E-463 to E-472, E-478 to E-480 | not a fit | 12.8 §3 | — | Boss explosion, death, idle, listen and spawn effects. |
| E-488 | decision | none found ("flies", "fly particle", "carcass") | F2.3 (M2) | Flies circle the creature's head (a 3-frame flipbook); choice: should an F2.1 carcass draw a few flies, with an agent-made sprite (D330)? |
| E-489 to E-491 | not a fit | — | — | Thrown-block and digging effects. |
| E-492 to E-494 | not a fit | 12.8 §3 (totems) | — | Totem effects. |
| E-495 | in plan | D357; backlog 5252 | F2.3 (M2) | 17 effects texture their debris from the block atlas; Nublar uses vanilla `TerrainParticle`'s colour source. |
| E-496 | improves plan | backlog 4955 to 4963 (art checks) | F2.3 (M2) | 19 particle files point at textures that do not exist; add a unit test that every sprite each Nublar particle definition names exists as a png. |
| E-497 | not a fit | — | — | Identifier differs from file name; vanilla keys particle definitions by file name, so this cannot happen in Nublar. |
| E-498 | improves plan | backlog 4963 (B111b) | F2.3 (M2) | Baby clips fire particles that do not exist; extend the B111b bake check to GeckoLib particle keyframes, so a key whose effect id is not a Nublar effect fails the bake. |
| E-499 | in plan | backlog 4959, 4962 | F2.3 (M2) | Clip effect at a locator the model lacks; Nublar logs a missing bone once and has an attachment baseline test. |
| E-500 to E-513 | not a fit | 12.8 §3 (armour, weapons) | — | Armour and weapon sounds. |
| E-514 to E-537 | not a fit | 12.8 §3 | — | Trader NPC voice lines. |
| E-538, E-546, E-547, E-549, E-550, E-553, E-555 to E-562 | not a fit | "No stand-ins" rule | — | Fantasy creature sounds; Nublar sources its own (F2.3). |
| E-539 to E-545, E-548 | later | D392 | R02e (Release 1) | Flyer sounds (air death, fall, flaps, glide, land): reference for the Pteranodon sound list. |
| E-551, E-552 | in plan | D350, D405; backlog 5142 | F2.3 (M2) | Heavy and light step sounds; Nublar footsteps are per species with a loudness class and a herd pool. |
| E-554 | later | R04 (taming) | R04 (Release 1) | A tame sound: reference for R04 taming feedback. |
| E-563 to E-565 | in plan | D892 | F1.9 (M1, done) | Egg break, crack and hatch alias the vanilla turtle egg sounds, as D892 does for Nublar's stand-ins. |
| E-566 | improves plan | D892; backlog 6300 (laying) | F2.5 (M2) | Laying uses vanilla `entity.turtle.lay_egg`; F2.5's nest laying can use the same stand-in (Placeholder on the Art list) until its own sound exists, as D892 does. |
| E-567 | plumbing | — | — | Egg pickup sound alias. |
| E-568 | later | D487 | R04 (Release 1) | Saddle equip sound (vanilla horse armour); reference for riding gear. |
| E-569 to E-574, E-576 to E-640 | not a fit | "No stand-ins" rule | — | Fantasy creature sounds. |
| E-575 | decision | D499 | F2.6 (M2) | An ear-ringing sound for a player hit by the stomp daze; choice: should D499's stomp or close-roar slow also play a short ear ring to that player only, with a sound that does not exist yet (Art list: Dinosaur effects)? |
| E-641 | in plan | D352, D349; backlog 5163, 5164 | F2.3 (M2) | No subtitles on the NPC lines and no attenuation fields; Nublar's plan sets subtitles by class and `attenuation_distance` from one range table. |
| E-642 | improves plan | backlog 5162, 5334 (sound tests) | F2.3 (M2) | Two ogg files are never played; add a unit test that every ogg under `sounds/` is named in `sounds.json` and every named file exists (today only per-machine tests check `sounds.json`). |
| E-643 to E-651 | not a fit | — | — | Sound folders of the fantasy mod. |
| E-652 to E-657, E-679 | later | backlog 9113 (park decoration sets) | Unassigned backlog (candidates) | Amber bricks, slabs, stairs, walls, chain and an animated amber lantern: an amber set could join the park decoration candidates; vanilla block families and `.mcmeta` animation cover the mechanics. |
| E-658 to E-664 | not a fit | 12.8 §3 (totems) | — | Totem blocks. |
| E-665 to E-669, E-710 | in plan | backlog 2907 (placed egg, 3 crack stages) | F1.9 (M1, done) | Egg block with a 0 to 4 hatch property that swaps texture layers; Nublar's placed egg is an entity that reads its crack stage from game time. The emissive egg layer is not a fit. |
| E-670 | plumbing | backlog 133 | — | Spawn egg models. |
| E-671 | in plan | backlog 2907 (egg item sprites) | F1.9 (M1) | Egg item icons. |
| E-672, E-673 | not a fit | 12.8 §3 | — | Armour and claw items. |
| E-674, E-675 | not a fit | F4.3 (guns blocked) | — | Bow pull models; vanilla's bow model covers it if Nublar ever has a bow. |
| E-676 | later | D784; backlog 8850 (Keeper Whistle) | R04 (Release 1) | Horn raised to the mouth by a model swap while tooting; the Keeper Whistle can use vanilla's `ItemUseAnimation.TOOT_HORN` and an `is_using_item` model swap, with no animated model (D494). |
| E-677 | plumbing | — | — | Flat item icons. |
| E-678, E-680, E-682, E-694, E-696 | not a fit | — | — | Another mod's textures (All Rights Reserved). |
| E-681 | not a fit | — | — | Bedrock PBR leftover that Java ignores. |
| E-683 to E-693 | not a fit | — | — | Guidebook and GUI art of another mod; the guidebook mechanics are judged in group F. |
| E-695 | not a fit | D499 | — | Custom status icons; Nublar's effects are vanilla slowness, nausea, blindness and poison. |
| E-697 | improves plan | backlog 8599 (BH.3) | BH.3 (Beta hardening) | Archie's ships a rule for the Punchy attack-animation mod; add player-animation mods to BH.3's list and check that Nublar's use-animated items (syringe, later the tablet) are not intercepted. |
| E-698 | improves plan | backlog 4961 (validate-on-load) | F2.3 (M2) | Many clips are never played; let the clip check also report clips that no clip table or alias names, so dead clips show before art time is spent on them. |
| E-699 | improves plan | backlog 4959, 4961 | F2.3 (M2) | Code asks for clip `down` but the model has `camo`, so the effect never fires; make "every clip the clip table names exists in its species file" a failing unit test, not only a log line or a debug switch. |
| E-700 | improves plan | backlog 5334, "Produces" (particle types) | F2.3 (M2) | 15 particle files are unregistered or never fired; add a test that every registered Nublar particle type has a definition and a spawner, and every definition has a registered type. |
| E-701 | improves plan | backlog 5216 (ring and puff flipbooks), 5252 | F2.3 (M2) | 11 flipbooks run past their sheet; Nublar's flipbooks should pick frames with vanilla `SpriteSet.get(age, lifetime)` from separate sprites, never a hand-computed strip UV. |
| E-702 | in plan | D500; backlog 5223 (mouth line) | F2.3 (M2) | Locators carry a rotation for effect direction; Nublar stores a mouth line with its mouth points. |
| E-703 | improves plan | backlog 4955 (art checks), 5107 (bone map) | F2.3 (M2) | Bones named "right" under a "left" parent; add an art check that flags a left/right name that differs from its parent or from the side of its pivot. |
| E-704 to E-709 | not a fit | D494 | — | Show/hide and scale pulses in weapon clips. |
| E-711 | in plan | D491; backlog 8550 (cheap stand-in on Low) | BH.1 (Beta hardening) | Post effect with a particle fallback when post processing is off; Nublar has no post effects (D355) and checks that a heavy effect has a cheap stand-in. |
| E-712 | not a fit | D494, D727 | — | Weapon bones shown by use time; an animated in-hand model is decided per item. |
| E-713 | later | D487, D761; backlog 3124 | R04 (Release 1) | Saddle, chest and gear bones shown by state: R04 riding and mount storage can use the GeckoLib bone visibility Nublar already uses for machines. The spears hidden forever by `Condition.FALSE` is a bug, not a fit. |

## Summary

713 rows.

| Verdict | Rows |
|---|---|
| in plan | 96 |
| improves plan | 10 |
| decision | 3 |
| later | 116 |
| waits for art | 0 |
| not a fit | 485 |
| plumbing | 3 |

### Decisions and improvements, best first

1. E-699 (improves): a failing unit test that every clip named in a clip table exists in its species file; Archie's camo effect never fires because the code asks for the wrong clip name.
2. E-498 (improves): extend the B111b bake check to particle keyframes; Archie's baby clips fire particles that do not exist.
3. E-700 (improves): test that every particle type has a definition and a spawner, both ways.
4. E-642 (improves): test that every ogg is named in `sounds.json` and every named file exists.
5. E-496 (improves): test that every sprite a particle definition names exists.
6. E-703 (improves): art check for left/right bone names that differ from their parent or their side.
7. E-698 (improves): report clips that no table or alias names.
8. E-388 (decision): a faint glint on amber ore.
9. E-701 (improves): flipbooks pick frames with vanilla `SpriteSet.get(age, lifetime)`.
10. E-697 (improves): add player-animation mods (Punchy) to BH.3.
11. E-575 (decision): an ear ring for a player hit by the stomp daze.
12. E-488 (decision): flies over a carcass.
13. E-566 (improves): the vanilla turtle lay sound as the stand-in for nest laying.
