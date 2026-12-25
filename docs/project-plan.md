# Beta and Release 1 project plan

Mirror of the shared page tab "Beta and Release 1 project plan" (the master copy). Updated 2026-12-22.

The Beta is a survival Jurassic Park mod for Minecraft 26.2 on Fabric and NeoForge. The player finds fossils, clones and edits six dinosaur species, and keeps them in a powered, fenced, fed park.

- **Status:** M0 is done; the 12 follow-up fixes of M0.B00 are complete on the M1 branch. M1 is in work.
- **Largest gap:** art. 354 of the 1073 Beta art assets are missing or are placeholders. 442 more need importing, exporting, converting or checking in game.

## Roadmap

```mermaid
flowchart LR
  M0["M0 Port and foundation"] --> M1["M1 Fossil to egg"] --> M2["M2 Dinosaurs"] --> M3["M3 Park"] --> M4["M4 World and vehicles"] --> BH["Beta hardening and release"] --> R1["Release 1"]
```

- Work runs left to right.
- Each milestone finishes all of its features together: screens, animations, sounds, recipes and art.
- A gate follows each step. The port must build and run on both loaders. Each milestone ends with a playtest that decides whether the next one starts. Agents play it first with scripted client tests and fix what they find; the tester then plays what only a person can judge. One exception: the species core (F2.1) starts before the M1 playtest, once F1.5, F1.4c, F1.5b and F1.9 are done.

## Milestones

| Milestone | When it ends, the player can | Features | Art: done · to check · to import or export · missing | Status |
| --- | --- | --- | --- | --- |
| M0 Port and foundation | Play the current mod on 26.2, on both loaders | Branch merge, CI, port to 26.2, config and species data | Not applicable | In progress: M0.P0, M0.P1, M0.P2 and M0.B00 are merged (M0.B00: pull request Dumb-Code/Project-Nublar#72, 2026-11-30). The lead accepted the M0 exit gate on 2026-11-30. The follow-up fixes of M0.B00 are built and reviewed on the M1 branch: 12 of 12 tasks, final reviews done, and the one fix wave built, re-reviewed, re-verified and playtested by agents (2026-12-01). They are complete on the M1 branch |
| M1 Fossil to egg | Find fossils and amber, extract and edit DNA, print and incubate an egg, and hatch a baby | Fossils and amber, DNA from animals, Fossil Processor, Sequencer (sequencing, editing, synthesis), Egg Printer, Incubator, eggs and hatching, machine building, lab power, Large Generator, lab recipes | 70 · 114 · 8 · 61 | In progress: the lead started M1 on 2026-11-30. m1/fossil-to-egg was last pushed on 2026-12-24, with F1.8, F1.14, F2.1, F2.2, F2.4 and F4.3 in it. The 0.0.34 test jars and their checklist went to the testers on 2026-12-22 (docs/superpowers/handoffs/2026-12-21-0.0.34-playtest-checklist.md). F1.1, F1.10, F1.11, F1.3, F1.4, F1.4b, F1.2, F1.4c, F1.4d, F1.5, F1.5b, F1.6, F1.7, F1.9, F1.11b and F1.13 are done and merged into m1/fossil-to-egg. F1.10: done, merged into m1/fossil-to-egg on 2026-12-01 (merge d387354, lead's go; post-merge 5a2feea); 20 of 20 tasks, final reviews, one fix pass and agent playtest (12 Fabric client GameTests) passed. F1.1: done, merged into m1/fossil-to-egg on 2026-12-01 (merge 3635d73, lead's yes; follow-up 9183b48). On the merged branch 746 unit tests, all required GameTests (84 Fabric, 85 NeoForge) and all client GameTests pass; the lead played 0.0.27 on 2026-12-01. 0.0.27 playtest fix wave: 10 of 10 tasks built, reviewed and verified on m1/fossil-to-egg (2026-12-02: ore rates, biome shares, overlay level, Fortune, species name option, panel range, half-built machines, Test Machine buffer); the lead marked F1.1 done on 2026-12-03, and the fossil tuning and NeoForge start checks move to the F1.11 playtest. F1.11: in work since 2026-12-03 (the lead's go), 17 of 17 tasks done (docs/superpowers/plans/2026-12-02-f1.11-lab-power.md): fence client test cause fixed, power config keys and rules, Power Conduit and networks, Basic Generator, energy flow, overload and hover lines, unloaded chunks, machine tabs on the conduit network (B16), generator screen (T2b steel, bolt meter), Creative Generator look, Basic Generator model, texture and smoke, recipes, other mods' cables, generator sounds, docs, the 5 s run rule, conduit placeholder look; verify, final reviews with one fix pass, and agent playtest (12 lines, both judges passed, 12 captures now golden templates) done; handed back 2026-12-04 (docs/superpowers/handoffs/2026-12-04-f1.11-hand-back.md, jars 0.0.29); marked done by the lead 2026-12-07. F1.3: started 2026-12-04 (the lead's go), paused the same day and resumed 2026-12-06 (the lead's go); 15 of 15 tasks done; verify, final reviews with one fix pass and the agent playtest (13 client GameTests, 32 golden pictures) done; handed back 2026-12-06 with jars 0.0.30 and merged into m1/fossil-to-egg the same day (merge c941d2e8, lead's go); played in the 0.0.31 jars; marked done by the lead 2026-12-10 (docs/superpowers/plans/2026-12-04-f1.3-fossil-processor.md; Tasks 17 and 18 are built by F1.4; Task 15 dropped by the lead). F1.4: in work since 2026-12-04 (the lead's go), resumed on 2026-12-06, 21 of 21 tasks done; verify and final reviews with one fix pass done; agent playtest skipped by the lead on 2026-12-07; merged into m1/fossil-to-egg on 2026-12-07 (merge bc048672, lead's go; required GameTests: 371 Fabric, 372 NeoForge, all pass); played in the 0.0.31 jars (docs/superpowers/handoffs/2026-12-07-0.0.31-playtest-checklist.md); marked done by the lead 2026-12-10; the playtest feedback and the three known bugs are in the new package F1.4b; the working glow and the start and finished sounds move to F1.2 (D517) (docs/superpowers/plans/2026-12-04-f1.4-sequencer.md). F1.2: built on m1/f1.2 (docs/superpowers/plans/2026-12-09-f1.2-dna-from-animals.md), handed back with the 0.0.32 jars and played; marked done by the lead 2026-12-12; merged into m1/fossil-to-egg on 2026-12-12 (the lead's go). F1.4b (playtest feedback and bug fixes, D537): done, 21 of 21 tasks and three bugs found during the build (docs/superpowers/plans/2026-12-10-f1.4b-playtest-fixes.md): no warning tab and red or amber status chips (D531, D533), a lighter no-power look and a smaller slot glow (D540), the Sequencer dye on its blue paint (D539), deeper lit tubes and a brighter monitor (D551), more fossil ore by period first (D541 to D543, D557: a default world 2.47 → 5.79 fossil blocks per chunk) with fossils that touch air in 2 of 10 chunks (D553), whole percents and a filter bonus by type (D545, D556), 20 s and 10 s sequencing (D544), the Processor's new working loop and power-on sound (D552), the Tanks item's flat sprite (D550), the door easing, cheaper outlines of the Processor and the Sequencer (D558) and no draw of machines out of view on Fabric, the Power Conduit into the Basic Generator (D555), fence post light and Netherite tank room (D554); verify, final reviews with one fix pass and the agent playtest (14 lines, both judges) done; handed back 2026-12-11 (docs/superpowers/handoffs/2026-12-11-f1.4b-hand-back.md) and merged into m1/fossil-to-egg the same day (merge of the base 2b2ee36e, then a fast-forward; the lead's go "merge f1.4b when done"); marked done by the lead 2026-12-11; the Sequencer screen with motion moves to F2.4 (D311). F1.5 (Sequencer gene editing, Edit tab): done, marked done by the lead 2026-12-21; in work since 2026-12-10 (the lead's go) on m1/f1.5, 26 of 26 tasks done (docs/superpowers/plans/2026-12-10-f1.5-gene-editing.md): editing config keys and the shared edit rules; five new genes, gene groups and the colour lock (the 0.0.31 Color fault); donor gene data on one percent scale; the genome saves colours, Phenotype and look choices and rolled values (D811 folded into the plan); hatch risk and the five stat trade-off pairs; one rebuild turns a genome into the animal's stats (health, regen, attack, armour, speed, size); need, behaviour, breeding and survival genes reach their readers (jump over the low post, heat and poison resistance); the hatch rolls each clone's variation, colours, morph, gender and risk behaviour (a bred young rolls its own); each species has natural colour palettes for each sex, near its own skin colours, with rare dark and light rolls (D587, the lead approved the sheet); hatched clones show their rolled colours in game, also under Iris shader packs (checked with BSL, Super Duper Vanilla, Complementary and MakeUp); bred young are male or female at even odds; the Edit tab sprites are made from the approved mock-ups (the isolated-gene bar has notched ends, the lead's pick); the Edit tab's sliders, DNA mix bar, colour wheel, brightness strip, chips and side panel exist as screen parts; each donor animal has a three-colour set for its swatch, slider and mix bar; a storage drive learns of its clones' hatches and failed eggs the next time it is in a Sequencer, and more hatched clones of a species open more edit slots for it; the server checks every edit against the drive and refuses and logs one it does not allow; the colour buttons (natural, random, reset) roll on the server, and colour presets are saved on the drive; the new Edit page with the sliding Basic/Advanced switch sends edits the server accepts (the old Edit page is gone); the Basic view with donor rows, the DNA mix bar and the animal picker; the animal preview with fit, turn, drag, zoom, Inspect and the black censor below 30 % DNA; the Advanced view with the gene grid, the gene controls, the gender chip and the Phenotype list; the docs and the config reference for gene editing; the narrow-window layout of the Edit tab; the effect panel, the risk strip and the risk line on the Synthesis tab; GameTests on both loaders prove that an edit (speed, gender, a layer colour, a Phenotype pick) reaches the hatched animal; the colour window with wheel, layer list, Apply and drive presets; the agility gene; the final-review fixes, with the server refusing every colour, horn and gene pick the screen does not offer; agent playtest done (8 of 8 pass, pictures judged); merged into m1/fossil-to-egg on 2026-12-13 (the lead's go; merges a5dbe0a3 and 51b75e16), checked line by line on 2026-12-15: 59 of 87 plan lines hold, and the other 28 moved to F1.5b (D877); hand back docs/superpowers/handoffs/2026-12-13-f1.5-hand-back.md. F1.4c (the 0.0.32 playtest fixes, D594): new on 2026-12-12, runs beside F1.5: syringe blood colours (D590) and no "Contains" (D593), fossil and amber on cave walls (D591), tooltip colours per item family (D592); done and merged into m1/fossil-to-egg on 2026-12-16 (the lead's go, after the 0.0.33 playtest); 23 of 23 tasks; the rest of the ore rule is in F1.5b (D877). F1.4d (the 0.0.33 playtest fixes, D887): done, marked done by the lead 2026-12-17; reopened by the lead 2026-12-17 to finish four lines; its first 16 tasks are built, reviewed and merged into m1/fossil-to-egg (2026-12-16, the lead's go) (docs/superpowers/plans/2026-12-16-f1.4d-part-a.md and -part-b.md); the reopened part (tasks A11 to A14) is built, reviewed and merged into m1/fossil-to-egg (7fdc51f2, 2026-12-17, the lead's go): only a click makes the sex choice sure (D906), the coat of a donor in Basic (D904), natural sheep colours (D902) and the Sequencer screens during the door move; the lead dropped animals in the Phenotype gene (D901) and fish patterns (D903); the check in game goes on the list of the next shared test build. F1.5b (gene balance, D867 to D869, and the rest of gene editing, D877): done, marked done by the lead 2026-12-21; new on 2026-12-15; it also takes the 28 open lines of F1.5 and the ore rule of F1.4c; in work since 2026-12-17 (the lead's go) on m1/f1.5b, 27 of 27 tasks done (docs/superpowers/plans/2026-12-17-f1.5b-gene-balance-and-edit-tab.md): the base keeps 50 % of the mix, the × on each donor row with full names, the Basic and Advanced switch, gradients, the three colour sliders, the Triceratops horn picks, the slow preview with pause, a colour set and two swatches for every donor, the donor tint, the balance of intelligence, bird DNA and speed, no fossil or Amber Ore in a structure, the ore chance 0.47 (0.42 gave 25 and 0.51 gave 34 of 100 chunks in the shared in-game round; the goal is about 30), one layer table for client and server, each species heals in its own time, the size roll in the height range, an Edit tab on old data is refused, the colours of a lab clone follow color families and no two color layers get the same shade, the blue of the male Brachiosaurus takes a color, the Velociraptor has color layers for each part of both sexes (D935), Apply keeps two color layers apart, an edited layer keeps its old color as a hidden color, named variants in species files, the Edit tab and the server, with a log line and `/projectnublar debug preset`, and the five client scenes of Task 27 for the shared in-game round; final reviews and one fix pass done; handed back 2026-12-21 (docs/superpowers/handoffs/2026-12-21-f1.5b-hand-back.md); merged into m1/fossil-to-egg 2026-12-21 (the lead's go); the shared in-game round ran 2026-12-21 (Codex, merged fc2235bb); open in game: the Triceratops horns, the ore count at 0.47 and the desert temple picture. F1.6 (Sequencer synthesis): done, marked done by the lead 2026-12-21; in work since 2026-12-17 (the lead's go) on m1/f1.6; 8 of 9 tasks done and the five in-game scenes of the ninth written (docs/superpowers/plans/2026-12-17-f1.6-synthesis.md); final reviews and one fix pass done; handed back 2026-12-18 (docs/superpowers/handoffs/2026-12-18-f1.6-hand-back.md); merged into m1/fossil-to-egg 2026-12-18 (the lead's go); the shared in-game round ran 2026-12-21 (Codex, merged fc2235bb); open in game: the floating embryo at GUI scales 3 and 4. F1.9 (eggs and hatching): done, merged into m1/fossil-to-egg on 2026-12-16 (the lead's go) and marked done by the lead 2026-12-17; 10 of 10 tasks built and reviewed (docs/superpowers/plans/2026-12-16-f1.9-eggs-and-hatching.md); `machine finish` hatches the egg that the player looks at; the check in game goes on the list of the next shared test build. F1.7 (Egg Printer): done, marked done by the lead 2026-12-21; in work since 2026-12-21 on m1/f1.7; 18 of 18 tasks done (docs/superpowers/plans/2026-12-21-f1.7-egg-printer.md): built, reviewed and handed back 2026-12-21 (docs/superpowers/handoffs/2026-12-21-f1.7-hand-back.md), merged into m1/fossil-to-egg 2026-12-21 (the lead's go: "tell the 1.7 session to merge when it's done"). The shared in-game round ran 2026-12-21 (Codex): eight of its nine scenes passed. The fix pass of the same day put the ghost egg behind the dyed glass, and the failed scene now passes. The placeholder art stays open (looks of installed upgrades, four part sprites). F1.11b (the Large Generator, D830): done, marked done by the lead 2026-12-21; new on 2026-12-12, moved from F3.1 at the lead's word; runs in lane 2 after F1.9 (D876); in work since 2026-12-21 (the lead's answers, D977) on m1/f1.11b; 16 of 16 tasks built, final reviews and the fix pass done, handed back 2026-12-21 (docs/superpowers/handoffs/2026-12-21-f1.11b-hand-back.md), merged into m1/fossil-to-egg 2026-12-21 (the lead's go). The shared in-game round ran 2026-12-21 (Codex): its five new scenes (Task 11) and the Basic Generator screen pass. Built (docs/superpowers/plans/2026-12-21-f1.11b-large-generator.md): the model, textures and item model are in the mod; the generator base takes a third kind; the rules for cells, breaker and displays; the smoke particle; the power network lets a Large Generator run on its stored energy in an overload; the screen frame; the stand-in running loop; the block with its 16 cells, with placing, breaking, fuel and power through any cell; the pump, the overload on stored energy, the trip and the saves; the menu, sounds and smoke; the renderer with live displays, lamps, pump and shake; the screen; the hull dye; the recipe, which crafts in survival. The gate passed, with all required GameTests (NeoForge 946 of 946, Fabric 945 of 945), and both dedicated servers start. Three sound rows stay open (D977). The fix pass of the same day gave the switch its own hover text while the engine starts and saved the comparison pictures of the screen. F1.13 (GeckoLib 5.5.8 on both loaders, D412): done, marked done by the lead 2026-12-21; in work since 2026-12-21 (the lead's go) on m1/f1.13; 5 of 5 tasks done (docs/superpowers/plans/2026-12-21-f1.13-geckolib-5.5.8.md): both loaders build on 5.5.8 and all unit tests pass, no bone jumps when a clip changes from a settled pose and the old animation clock is gone, a unit test guards the feeder's smooth clip past 58 hours, the docs name 5.5.8, final reviews passed and the last fix keeps a carcass lying down after it was out of view, 2,965 unit tests and all required server tests pass on both loaders, merged into m1/fossil-to-egg 2026-12-21 (the lead's go); its four scenes passed on 5.5.8 in the shared in-game round of 2026-12-21. F1.8 (Incubator): in work since 2026-12-22 (the lead's go), all 20 tasks done (docs/superpowers/plans/2026-12-22-f1.8-incubator.md): the arm with 10 px links and the cable port, the screen sprites, the dye, glass, lamp, glow and dark textures, and all nine sounds (the lead's picks by ear, D1069). The bed holds 9 eggs, and the containers raise the plant matter limit (D1060 to D1069). Built, reviewed, through the agents' in-game round and merged into m1/fossil-to-egg on 2026-12-22 (the lead's go), pushed on 2026-12-23; it waits for the lead's in-game check. F1.14 (fixes to the finished lab): done (2026-12-24) and merged into m1/fossil-to-egg: 43 of 43 tasks (docs/superpowers/plans/2026-12-23-f1.14-lab-fixes.md); only the lead's playtest is open. F1.15 (the lab works while you are away): the task plan is written and reviewed, 0 of 7 tasks done; it waits for that check and the lead's go |
| M2 Dinosaurs | Raise six species that eat, drink, rest, socialise, breed and react to the player | Species core, herd travel, behaviour model, appearance, body-part hits, legs and necks on terrain, clips, body motion, needs, food and water, dust and water effects, sounds, wounds, contentment, calls and leaders, hunting, special genes, detection and warnings, breeding, hand-feeding, Dilophosaurus spit, natural swimming | 172 · 184 · 69 · 224 | In progress: F2.1 (species core) is done (marked by the lead 2026-12-23), merged into m1/fossil-to-egg and pushed on 2026-12-23: all 42 tasks done, played in the game on Fabric on 2026-12-23, the Codex review done and its 19 findings fixed. F2.2 (herd travel) is done (2026-12-24) and merged into m1/fossil-to-egg: 32 of 32 tasks (herds in bands that close up at a gap, turns on a curve, pens and gates, dry ways round water, packs that look for food and water), the Codex review done and its findings fixed. F2.4 (appearance) is done (marked by the lead 2026-12-24) and merged into m1/fossil-to-egg: 31 of 31 tasks (skin sets by biome, one skin for each look, pigment conditions, vitiligo and chimeras, shining eyes, the Sequencer's Pigment row), the Codex review done and its findings fixed, the shader pack test passed; the herds draw at more than 100 fps at 1440p on Fancy, also in a regular world (docs/performance-baseline.md). The lead's in-game list stays open. The later packages no longer wait for F2.1, F2.2 and F2.4 |
| M3 Park | Hold dinosaurs in a powered, fenced paddock with feeders | Power grid, fences, fence gates, paddock signs, feeders, Live-Bait Feeder, park recipes, hidden power cables | 9 · 0 · 27 · 36 | Not started |
| M4 World and vehicles | Find digsites and traders, build and drive the Jeep and the FMTV truck, run Ford Explorer tours, move a sleeping dinosaur in a cage | Digsites and maps, paleontologists and illagers, Jeep and truck, Explorer tours, cages and dart gun, flatbeds and towing | 0 · 21 · 19 · 32 | In progress: F4.3 (Jeep and truck) is done (marked by the lead 2026-12-24) and merged into m1/fossil-to-egg on 2026-12-24: 28 of 28 tasks done, the Codex review done and its findings fixed (docs/superpowers/handoffs/2026-12-24-f4.3-codex-findings.md). The fix round after the merge is pushed too: eight vehicles average at least 100 fps in a regular world at the highest settings (docs/performance-baseline.md). Still open there: a drive in the NeoForge client, the sounds by ear, and the final art of the item icons and effect sprites. The lead pulled it ahead of M2 and M3 (D1150) |
| Beta hardening | Play a fast, stable Beta on both loaders | Performance and cleanup, other-mod compatibility (BH.2, D589), balance playtest, release | Not applicable | Not started |
| Release 1 | Plant a park, clone five new species, and tame, command and ride dinosaurs | Plants and wood sets, five species (with the Pteranodon), their fossils, taming and riding | Not counted yet | Not started |

- **To check:** the asset is in the mod, but nobody has checked it in game.
- **Shared:** the 1073 include 26 shared assets (skin layers both genders may share, generic machine sounds). The artist confirms them.
- **Not counted:** 1 asset that waits on a lead decision, and the guns, which are blocked.

## What waits for what

These packages are not done yet. The numbers are the build order: no package waits for a later number. The Engineering backlog says what each package takes from the ones before it, and it has a table from the old numbers to the new ones.

| Package | Waits for |
| --- | --- |
| F1.8 Incubator | Nothing. It is built and waits for the lead's in-game check |
| F1.12 Lab recipes and advancements | F1.8 |
| F1.15 The lab works while you are away | F1.8 and your go. Its task plan is written |
| F2.3 Behaviour model and gene effects | Nothing. Its task plan is next |
| F2.5 Clip timing and baked poses | F2.3 |
| F2.6 Body parts that take hits | F2.5 |
| F2.7 Attacks | F2.3, F2.5, F2.6 |
| F2.8 Standing on a back and body push | F2.6 |
| F2.9 Legs, necks and tails on terrain | F2.5, F2.6 |
| F2.10 Animation clips | F2.5 |
| F2.11 Head, tail and body motion | F2.9, F2.10 |
| F2.12 Needs, stress and sleep | F2.3, F2.6, F2.10 |
| F2.13 Food, water and shared feeding | F2.11, F2.12 |
| F2.14 Dust, footprints, water and breath | F2.10, F2.11, F2.13 |
| F2.15 Sounds | F2.10, F2.14 |
| F2.16 Wounds, stuck arrows and dirt on the skin | F2.6, F2.7, F2.12, F2.14 |
| F2.17 Contentment and hover box | F2.12, F2.13, F2.16 |
| F2.18 Calls, leaders and rivals | F2.12, F2.15, F2.17 |
| F2.19 Hunting | F2.13, F2.16, F2.18 |
| F2.20 Special genes and dinosaur DNA | F2.12 |
| F2.21 Detection, warnings, fight or flee | F2.6, F2.7, F2.17, F2.18, F2.19, F2.20 |
| F2.22 Breeding, nests and young | F2.17, F2.21 |
| F2.23 Keepers and hand-feeding | F2.13, F2.21 |
| F2.24 Dilophosaurus spit | F2.14, F2.21 |
| F2.25 Natural swimming | F2.9, F2.11 |
| F3.1 Power grid | M2 exit gate |
| F3.2 Fences | F3.1, M2 exit gate |
| F3.3 Fence gates | F3.2, M2 exit gate |
| F3.4 Paddock signs | F3.2, F3.3, M2 exit gate |
| F3.5 Feeders | F3.2, M2 exit gate |
| F3.6 Live-Bait Feeder | F3.5, M2 exit gate |
| F3.7 Park recipes | F3.1 to F3.6, M2 exit gate |
| F3.8 Hidden power cables | F3.2, M2 exit gate |
| F4.1 Digsites and maps | M3 exit gate |
| F4.2 Paleontologists and illagers | F4.1, M3 exit gate |
| F4.4 Explorer tours | M3 exit gate |
| F4.5 Cages and dart gun | M3 exit gate |
| F4.6 Flatbeds and towing | F4.5, M3 exit gate |
| F4.7 Guns (parked until D08) | Your decision D08. No other package waits for it |
| BH.1 Cleanup and performance pass | M4 exit gate |
| BH.2 Other-mod compatibility | BH.1 |
| BH.3 Balance playtest and release | BH.2 |
| R01 Plants and wood sets | the Beta release |
| R02 Land species and fossils | R01, the Beta release |
| R03 Taming | R02, the Beta release |
| R04 Orders and tools | R03, the Beta release |
| R05 Riding | R03, R04, the Beta release |
| R06 Water systems | R05, the Beta release |
| R07 Mosasaurus | R02, R06, the Beta release |
| R08 Pteranodon | R02, R07, the Beta release, and its clips from the artist (D392) |

## Waiting on you

Nothing blocks the M1 build. No draft, reading or flag waits for you. The full lists are in the Feature specs and the Decisions register.

**Decisions that you parked**

1. Guns: which kinds and which models ship (D08). The guns stay blocked until you decide. The dart gun is not blocked: it comes with the cages (F4.5). The guns do not hold up the Beta.
2. Animation speed that follows body size (D14). The plan does not build it. Look-around is now a code head look, with head clips played through a Nublar bone updater (D333, D341).

**For the artist**

3. Which asset-repo folder holds the real T. rex sounds, and mod or REPO `hurt_1` (D91, Art list question 1)? Can both genders share the eye, teeth, nostril and claw layers (question 4)?
4. Art list questions 5, 7, 9, 10, 11, 12, 13, 14, 19, 20 and 22:
    - the possible layer gaps per species
    - whether each raptor crest and quill variant is one texture layer or also a model part
    - the egg model findings
    - whether the Sorna and JP3 models can share the clip files, and which extra clips they need
    - the clips that name bones the model does not have
    - the upgrade texture swaps
    - the reach of the Incubator arm
    - the shared machine and carnivore eat sounds
    - the pylon head on a fence pole
    - the parts of each vehicle that take the dye tint
    - the Triceratops horn `v2` files and the Black/Yellow overlays.
5. New art from your answers is on the Art list. The raptor crouch-then-leap clip waits for later.
    - bloody claws for the T. rex and the Dilophosaurus, the generic pelvis set, the Wrench sprite
    - the Egg Printer lamp glow, a close clip for each feeder, the fence power-up and power-down sounds
    - 3 mood faces and 7 need icons, the lever switch, the Paleo-Illager skin, and the digsite and lab house structures from the team builder
    - the vehicle part sprites, the assembly-stage parts and the stop marker lamp.

## The other pages

- [Feature specs](plan/feature-specs.md): each feature in player terms. How it plays, screens, animations, sounds, numbers and open questions.
- [Art list](plan/art-list.md): every art asset by species, machine and block, with its status. For artists.
- [Engineering backlog](plan/engineering-backlog.md): work packages per milestone, with scope and acceptance tests. For developers and agents. It ends with the recipe table, the conflicts and the Decisions register.
- [Codebase analysis](codebase-analysis.md): the codebase analysis and the lead's design decisions (section 11).

## Rules this plan follows

- **Cloning parity.** The cloning system works 1:1 like the 2022 Cloning Guide video: flow, timings and screen contents. The newer spec (`_Cloning Process.docx`) and the lead's decisions win where they differ. The machines look like the current models, not the 2022 ones.
- **Fence parity.** The fence is 1:1 with the original 1.12.2 fence.
- **No stand-ins.** An asset counts only when it is the right one. A T. rex roar does not count for any other species. A copied file counts as missing.
- **Sources over code.** Requirements come from the design docs, the videos, the boards and the lead's decisions. Today's code shows only the current state.
