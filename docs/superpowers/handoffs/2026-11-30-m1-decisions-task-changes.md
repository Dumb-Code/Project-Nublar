# M1 decisions: task changes for the builders

Suggested session title: "M1 decisions D465+: apply task changes to F1.10, F1.1 and M0.B00 plans"

The lead's answers of 2026-11-30 (D465 and later), from the open-decisions session. One line per change: package, task, decision, the new rule, and whether the task plan text already holds it. The register rows are in `docs/plan/engineering-backlog.md`. More lines follow after each later batch.

| Package | Task | Decision | New rule or value | Task plan text |
| --- | --- | --- | --- | --- |
| M0.B00 fixes | new Task 9 (fix H) | D465 | On Fabric, a species file whose `fabric:load_conditions` are met loads with its own values; the load-condition key is not an unknown key (`SpeciesValidation.unknownKeys`). Test with a met condition | Listed under "Plan change for the build orchestrator"; no task body yet |
| M0.B00 fixes | new Task 10 (fix I) | D466 | An animal that dies of thirst and of hunger in the same tick dies once, with one death message. Test with both counts at the limit | Listed under "Plan change for the build orchestrator"; no task body yet |
| M0.B00 fixes | Task 8 | D467 | An animal that loads after several dawns counts one day without food and water | Already in the task plan text (as built) |
| M0.B00 fixes | Task 8 | D468 | An animal that loads on a later day drops the old day's hunger and thirst times | Already in the task plan text (as built) |
| BH.1 | Cleanup | D466 | `/data merge entity` on a live dinosaur keeps the pending days-without counts | Backlog only; no M1 task |
| F1.1 | Task 3 | D469 | No `fossils.vein_size.digsite_deposit` key. F4.1 sets the digsite deposit size | Already in the task plan text |
| F1.1 | Task 12 | D469 | Three fossil forms only: `single_ore`, `small_cluster`, `skeleton_cluster`. No `digsite_deposit` configured feature; F4.1 adds it | Rules and table updated. Task plan text still says the old rule in the `FossilForm` enum line (`DIGSITE_DEPOSIT`) and the test `theDigsiteDepositHasN...` in `PlacedFeatureFilesTest` |
| F1.1 | none | D471 | The "Species icon (egg and DNA)" rows belong to F1.3, not F1.1 | Already in the task plan text (N3) |
| F1.1 | Task 2, Art rows table | D473 | An artist's Poor file replaces the agent-made Poor look; the Art list row stays open after Task 2 | Answered list has it; Art rows table may still close the row as Done: check |
| F1.1 | Task 2 | D480 | Poor look = broken in two. For each bone, read only its Common file. Cut a break across the bone at its centre, about 20° off square to its long axis (the main direction of the Common pixels); the break pixels are transparent, so the host stone shows. Move the smaller piece 1 px along the break, else away from it, where it has room; where neither piece has room (sauropod neck, T. rex foot), keep the gap only. Angle, gap and move are start values. Reference script: `build/concept/m1-decisions/round2/make_round2.py` (main checkout, not in git), picture `q1-design2-broken.png`. Note: the sauropod Fragmented file is `sauropod_neck.png`, the other looks `sauroped_neck.png` | Task plan text still says the old rule (Task 2 rule, `PoorLook.recolour`, test `poorDiffersFromFragmentedAndCommon`, commit text) |
| F1.1 | Task 13 | open | The pouch screen look: the lead asked for a proper leather pouch design, not a vanilla chest or a machine frame. New designs are with the lead. The slot grid (3 × 9) and the logic stay | Task plan text still says the vanilla chest look |
| F1.10 | Task 16 | D475 | A far tab (machine more than 8 blocks away) draws its inactive sprite grey at 55 % brightness and 3 px lower than the other tabs (start value), not clickable, tooltip and narration "Too far". No new art. Test P5's picture line checks the lower position | Task plan text still says the old rule (lines "A tab that is out of reach draws its inactive sprite at 55 % brightness ..." and P5) |
| F1.10 | Tasks 14, 18 | D476 | The power symbol shows as the status panel dot only, never on the machine body | Task 18 already draws nothing on the body. G4 line, Task 18 "waits for N1" notes and the coverage rows still say the old rule: text only, no code change |
| F1.10 | Task 9 (upgrades) | D470 | No part-placed or upgrade-installed sound in F1.10 | Already in the task plan text (G10) |
| F1.10 | Task 9 | T5 default | The netherite tank upgrade sprite row is F1.10's import (Art list now says F1.10) | Already in the task plan text |
| F1.10 | Task 13 | T9 default | F1.10 makes the pop-up slot dialog frame sprite; F1.4 writes the widget. The backlog now has the line | Already in the task plan text |
| F1.10 | Task 12 | D474 | `MachineLook.darkTexture` stays. Each machine package's dark texture is made by an agent, by code from the machine texture (darker, lamps and screens off) | Already in the task plan text; nothing for F1.10 |
| F1.3, F1.4, F1.7, F1.8 | future plans | D470, D474 | Each machine may get its own part-placed and upgrade-installed sounds from the artist; until then the normal block place sound. Each gets an agent-made dark texture | Backlog and Art list only |
| F1.3 | future plan | D471 | Import the ready species icons (Dilophosaurus, Brachiosaurus); Velociraptor and Gallimimus wait for the artist | Backlog and Art list only |
| F1.7 | future plan | D479 | The painted marks at the top-left of the Egg Printer screen are its title and stay; no text title | Backlog only |
| F2.5 | future plan | D478 | On arrival the herd members close up to their slot spacing around the leader; the herd test checks it | Backlog only |
| F3.1 | future plan | D477 | Remove the diagonal line between the two strands of each wire row; compare with the 1.12.2 fence | Backlog only |
| BH.1, BH.2 | future plan | D472 | No optimization-mod test matrix at all | Backlog only |
| F4.1 | future plan | D469 | F4.1 adds the digsite deposit form and its vein size | Backlog only |
