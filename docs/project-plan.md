# Beta and Release 1 project plan

Mirror of the shared page tab "Beta and Release 1 project plan" (the master copy). Updated 2026-12-11.

The Beta is a survival Jurassic Park mod for Minecraft 26.2 on Fabric and NeoForge. The player finds fossils, clones and edits six dinosaur species, and keeps them in a powered, fenced, fed park.

- **Status:** M0 is done; the 12 follow-up fixes of M0.B00 are complete on the M1 branch. M1 is in work.
- **Largest gap:** art. 457 of the 1083 Beta art assets are missing or are placeholders. 352 more need importing, exporting, converting or checking in game.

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
| M1 Fossil to egg | Find fossils and amber, extract and edit DNA, print and incubate an egg, and hatch a baby | Fossils and amber, DNA from animals, Fossil Processor, Sequencer (sequencing, editing, synthesis), Egg Printer, Incubator, eggs and hatching, machine building, lab power, Large Generator, lab recipes | 56 · 63 · 20 · 95 | In progress: the lead started M1 on 2026-11-30. F1.1, F1.10, F1.11, F1.3, F1.4, F1.4b, F1.2 and F1.4c are done and merged into m1/fossil-to-egg. F1.10: done, merged into m1/fossil-to-egg on 2026-12-01 (merge d387354, lead's go; post-merge 5a2feea); 20 of 20 tasks, final reviews, one fix pass and agent playtest (12 Fabric client GameTests) passed; not pushed. F1.1: done, merged into m1/fossil-to-egg on 2026-12-01 (merge 3635d73, lead's yes; follow-up 9183b48). On the merged branch 746 unit tests, all required GameTests (84 Fabric, 85 NeoForge) and all client GameTests pass; the lead played 0.0.27 on 2026-12-01. 0.0.27 playtest fix wave: 10 of 10 tasks built, reviewed and verified on m1/fossil-to-egg (2026-12-02: ore rates, biome shares, overlay level, Fortune, species name option, panel range, half-built machines, Test Machine buffer); the lead marked F1.1 done on 2026-12-03, and the fossil tuning and NeoForge start checks move to the F1.11 playtest; not pushed. F1.11: in work since 2026-12-03 (the lead's go), 17 of 17 tasks done (docs/superpowers/plans/2026-12-02-f1.11-lab-power.md): fence client test cause fixed, power config keys and rules, Power Conduit and networks, Basic Generator, energy flow, overload and hover lines, unloaded chunks, machine tabs on the conduit network (B16), generator screen (T2b steel, bolt meter), Creative Generator look, Basic Generator model, texture and smoke, recipes, other mods' cables, generator sounds, docs, the 5 s run rule, conduit placeholder look; verify, final reviews with one fix pass, and agent playtest (12 lines, both judges passed, 12 captures now golden templates) done; handed back 2026-12-04 (docs/superpowers/handoffs/2026-12-04-f1.11-hand-back.md, jars 0.0.29); marked done by the lead 2026-12-07; not pushed. F1.3: started 2026-12-04 (the lead's go), paused the same day and resumed 2026-12-06 (the lead's go); 15 of 15 tasks done; verify, final reviews with one fix pass and the agent playtest (13 client GameTests, 32 golden pictures) done; handed back 2026-12-06 with jars 0.0.30 and merged into m1/fossil-to-egg the same day (merge c941d2e8, lead's go); played in the 0.0.31 jars; marked done by the lead 2026-12-10 (docs/superpowers/plans/2026-12-04-f1.3-fossil-processor.md; Tasks 17 and 18 are built by F1.4; Task 15 dropped by the lead); not pushed. F1.4: in work since 2026-12-04 (the lead's go), resumed on 2026-12-06, 21 of 21 tasks done; verify and final reviews with one fix pass done; agent playtest skipped by the lead on 2026-12-07; merged into m1/fossil-to-egg on 2026-12-07 (merge bc048672, lead's go; required GameTests: 371 Fabric, 372 NeoForge, all pass); played in the 0.0.31 jars (docs/superpowers/handoffs/2026-12-07-0.0.31-playtest-checklist.md); marked done by the lead 2026-12-10; the playtest feedback and the three known bugs are in the new package F1.4b; the working glow and the start and finished sounds move to F1.2 (D517) (docs/superpowers/plans/2026-12-04-f1.4-sequencer.md); not pushed. F1.2: built on m1/f1.2 (docs/superpowers/plans/2026-12-09-f1.2-dna-from-animals.md), handed back with the 0.0.32 jars and played; marked done by the lead 2026-12-12; merged into m1/fossil-to-egg on 2026-12-12 (the lead's go); not pushed. F1.4b (playtest feedback and bug fixes, D537): done, 21 of 21 tasks and three bugs found during the build (docs/superpowers/plans/2026-12-10-f1.4b-playtest-fixes.md): no warning tab and red or amber status chips (D531, D533), a lighter no-power look and a smaller slot glow (D540), the Sequencer dye on its blue paint (D539), deeper lit tubes and a brighter monitor (D551), more fossil ore by period first (D541 to D543, D557: a default world 2.47 → 5.79 fossil blocks per chunk) with fossils that touch air in 2 of 10 chunks (D553), whole percents and a filter bonus by type (D545, D556), 20 s and 10 s sequencing (D544), the Processor's new working loop and power-on sound (D552), the Tanks item's flat sprite (D550), the door easing, cheaper outlines of the Processor and the Sequencer (D558) and no draw of machines out of view on Fabric, the Power Conduit into the Basic Generator (D555), fence post light and Netherite tank room (D554); verify, final reviews with one fix pass and the agent playtest (14 lines, both judges) done; handed back 2026-12-11 (docs/superpowers/handoffs/2026-12-11-f1.4b-hand-back.md) and merged into m1/fossil-to-egg the same day (merge of the base 2b2ee36e, then a fast-forward; the lead's go "merge f1.4b when done"); marked done by the lead 2026-12-11; the Sequencer screen with motion moves to F2.2 (D311); not pushed. F1.5 (Sequencer gene editing, Edit tab): in work since 2026-12-10 (the lead's go) on m1/f1.5, 26 of 26 tasks done (docs/superpowers/plans/2026-12-10-f1.5-gene-editing.md): editing config keys and the shared edit rules; five new genes, gene groups and the colour lock (the 0.0.31 Color fault); donor gene data on one percent scale; the genome saves colours, Phenotype and look choices and rolled values (D811 folded into the plan); hatch risk and the five stat trade-off pairs; one rebuild turns a genome into the animal's stats (health, regen, attack, armour, speed, size); need, behaviour, breeding and survival genes reach their readers (jump over the low post, heat and poison resistance); the hatch rolls each clone's variation, colours, morph, gender and risk behaviour (a bred young rolls its own); each species has natural colour palettes for each sex, near its own skin colours, with rare dark and light rolls (D587, the lead approved the sheet); hatched clones show their rolled colours in game, also under Iris shader packs (checked with BSL, Super Duper Vanilla, Complementary and MakeUp); bred young are male or female at even odds; the Edit tab sprites are made from the approved mock-ups (the isolated-gene bar has notched ends, the lead's pick); the Edit tab's sliders, DNA mix bar, colour wheel, brightness strip, chips and side panel exist as screen parts; each donor animal has a three-colour set for its swatch, slider and mix bar; a storage drive learns of its clones' hatches and failed eggs the next time it is in a Sequencer, and more hatched clones of a species open more edit slots for it; the server checks every edit against the drive and refuses and logs one it does not allow; the colour buttons (natural, random, reset) roll on the server, and colour presets are saved on the drive; the new Edit page with the sliding Basic/Advanced switch sends edits the server accepts (the old Edit page is gone); the Basic view with donor rows, the DNA mix bar and the animal picker; the animal preview with fit, turn, drag, zoom, Inspect and the black censor below 30 % DNA; the Advanced view with the gene grid, the gene controls, the gender chip and the Phenotype list; the docs and the config reference for gene editing; the narrow-window layout of the Edit tab; the effect panel, the risk strip and the risk line on the Synthesis tab; GameTests on both loaders prove that an edit (speed, gender, a layer colour, a Phenotype pick) reaches the hatched animal; the colour window with wheel, layer list, Apply and drive presets; the agility gene; the final-review fixes, with the server refusing every colour, horn and gene pick the screen does not offer; agent playtest done (8 of 8 pass, pictures judged); merged into m1/fossil-to-egg on 2026-12-13 (the lead's go; merges a5dbe0a3 and 51b75e16), checked line by line on 2026-12-15: 59 of 87 plan lines hold, and the other 28 moved to F1.5b (D877); hand back docs/superpowers/handoffs/2026-12-13-f1.5-hand-back.md; not pushed. F1.4c (the 0.0.32 playtest fixes, D594): new on 2026-12-12, runs beside F1.5: syringe blood colours (D590) and no "Contains" (D593), fossil and amber on cave walls (D591), tooltip colours per item family (D592); done and merged into m1/fossil-to-egg on 2026-12-16 (the lead's go, after the 0.0.33 playtest); 23 of 23 tasks; the rest of the ore rule is in F1.5b (D877); not pushed. F1.4d (the 0.0.33 playtest fixes, D887): in work since 2026-12-16 on m1/f1.4d; 16 of 16 tasks built and reviewed (docs/superpowers/plans/2026-12-16-f1.4d-part-a.md and -part-b.md); four lines stay open in part (the cause of the sex choice that turned sure, variants in the Phenotype gene, fish patterns, the Sequencer default texture); waits for the check in game; not merged; not pushed. F1.5b (gene balance, D867 to D869, and the rest of gene editing, D877): new on 2026-12-15; it also takes the 28 open lines of F1.5 and the ore rule of F1.4c; may start, as F1.4c is merged; runs beside F1.6; task plan not written yet, 0 tasks done. F1.11b (the Large Generator, D830): new on 2026-12-12, moved from F3.2 at the lead's word; runs in lane 2 after F1.9, which runs beside F1.6 (D876); task plan not written yet |
| M2 Dinosaurs | Raise six species that eat, drink, rest, socialise, breed and react to the player | Behaviour model and contentment, species core, appearance, animations and sounds and effects, needs, herds and packs, the player, special genes | 175 · 32 · 186 · 286 | Not started |
| M3 Park | Hold dinosaurs in a powered, fenced paddock with feeders | Fences, fence gates, power grid, feeders, park recipes | 9 · 0 · 27 · 36 | Not started |
| M4 World and vehicles | Find digsites and traders, build and drive the Jeep and the FMTV truck, run Ford Explorer tours, move a sleeping dinosaur in a cage | Digsites and maps, vehicles, dinosaur cages, guns (blocked) | 1 · 0 · 24 · 39 | Not started |
| Beta hardening | Play a fast, stable Beta on both loaders | Performance and cleanup, other-mod compatibility (BH.3, D589), balance playtest, release | Not applicable | Not started |
| Release 1 | Plant a park, clone five new species, and tame, command and ride dinosaurs | Plants and wood sets, five species (with the Pteranodon), their fossils, taming and riding | Not counted yet | Not started |

- **To check:** the asset is in the mod, but nobody has checked it in game.
- **Shared:** the 1077 include 33 shared assets (skin layers both genders may share, generic machine sounds). The artist confirms them.
- **Not counted:** 1 asset that waits on a lead decision, and the guns, which are blocked.

## Waiting on you

Nothing blocks the M1 build. No draft, reading or flag waits for you. The full lists are in the Feature specs and the Decisions register.

**Decisions that you parked**

1. Guns: which kinds and which models ship (D08). The guns stay blocked until you decide. The dart gun is not blocked: it comes with the cages (F4.4).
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
