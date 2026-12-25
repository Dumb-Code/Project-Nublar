# F2.4: the lead's answers (AskUserQuestion, 2026-12-23)
B1. Eyeshine Tyrannosaurus: "A Green-yellow" = RGB 200, 240, 60.
B2. Eyeshine Velociraptor: "C Amber gold" = RGB 255, 185, 60.
B3. Eyeshine Dilophosaurus: "A Green-yellow" = RGB 200, 240, 60.
Pictures: build/concept/f2.4/eyeshine-*.png (worktree f2.4). Pupil 55 % of the colour, highlight white.
B4. Model of a young of two skin sets: "Model of the base parent" (the parent whose base it takes).
B5. Far animals leave out tiny cubes beyond 48 blocks (D299): "No, draw all cubes". No code, no key `detail.d326_gap_blocks`.
B6. Quills, the lead's words: "Male sorna always comes with head quills, bald and arm quills come from editing or breeding". Changes D248 (random roll of the two quill sets) and the acceptance line "Over 20 male Sorna clones, both quill sets appear".
B7. Split F2.4 into appearance and pigment genes? "Keep it as one package".
B8. Piebald patterns (build/concept/pigment/patterns/patterns.png, 2026-12-21): all four: "A Extremities, B Splashes, C Rounded spots, D Mottled". Each piebald animal rolls one, then its own patches.
B9. Vitiligo patterns: both: "A Frosting, B Face first".
B10. Vitiligo: "Not on animals with a condition": an animal that shows a pigment condition never gets vitiligo.
B11. Chimera: "Each half rolls its own": each half rolls its own pigment genes from the same parents.
B12. Lab clone with two conditions at once: "1 in 500 clones", "Tune in playtest" (a start value, a config key). Besides that each gene rolls apart (2026-12-21). Two conditions stack "both, dark gene first" (2026-12-21).
B13. Dilophosaurus JWD: "One skin, male fainter" and "Artist paints a second sex" (see the follow-up for how they go together).
B14. Raptor skins on the other raptor model (D809): "One more try, pictures first".
B15. V2 models: "Today's models now" and "Wait for V2" (see the follow-up).
B16. JPTG male colour strength against the female's: "65%" (the lead's own number; OKLab chroma x 0.65, lightness unchanged, colour layers only). The question said that the JWD male gets the same value.
B17. Female Dilophosaurus: "+10 %" larger than the male (3.31 against 3.01 blocks).
B18. Horns of a Triceratops clone with no pick: "All 12 equally likely", saved at hatch.
B19. JWD: "Faint male now, artist's later": F2.4 counts as done with the fainter male; the artist's second skin goes on the list and replaces it when it arrives.
B20. Brachiosaurus cross-body skins (D809): "Make them for today's models". V2 replaces them in a later package. (Settles B15.)
B21. The lead's words: "the JWD skin is the male skin btw", then "One set: JP female + JWD male". So the Dilophosaurus has two sets: JP (JP female, JWD male) and JPTG (one body, male at 65 %). There is no separate JWD set. River fossils give the JP set. This replaces B13, B19 and the JWD part of B16.
B22. Arm quills late: "Merge and go on": F2.4 merges, F2.5 starts, arm quills cannot be picked until the paint arrives; the plan shows F2.4 as waiting for art.

## Q6, 2026-12-24
Question: a look and gene edits at 100 % DNA, then a drive with less than 100 %: keep the gene edits?
Answer: No. The edits belong to the drive; old data do not carry over when the drive is swapped, as files do not move to a new storage drive.
Built as: no edits carry over to any other drive (Task 13, round 1).

- 2026-12-24 (06:00 UTC), lead, word for word: "for scene 4 measure the performance". Sent to the scene writer: stages of scene 4 with median/95/99/longest of the frame, dinosaurs, skin job, memory; the same crowd in the old drawing at 270ae678 (CrowdCostClientGameTest). Logged only, no pass or fail. Run alone, with no agent at work.

- 2026-12-24, lead on the measurements: "no GPU means worse performance right? it'll give us a baseline to ensure we get the mod working smoothly on low end computers". So the numbers of scene 4 also go into docs/performance-baseline.md as a baseline of this machine (software drawing), with what they can and cannot show.

- 2026-12-24 (07:0x UTC), AskUserQuestion on the male JPTG Dilophosaurus: "Fade it too (Recommended)": the frill goes to 65 % like the body, as on the approved sheet; eyes, mouth, teeth and claws stay as painted. Changes B16 ("detail layers untouched").

- 2026-12-24 (07:3x UTC), lead: "push" (answer to: may I push m1/f2.4 to GitHub as a backup, with no merge and no pull request).

- 2026-12-24, AskUserQuestion on the merge of m1/f2.4 into m1/fossil-to-egg: "After the checks (Recommended)": Claude 1 runs its review and the frame rate test, the lead plays it, then it merges.
