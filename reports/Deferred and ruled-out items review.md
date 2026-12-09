# Deferred and ruled-out items review

2026-12-02. I checked every item that the plan leaves out of Beta, defers, blocks or rules out: 147 items in `docs/project-plan.md` and `docs/plan/`.

**Short answer:** most items are fine. 89 have a lead decision or a clear home. The other 58 fall into three groups. Some entries below group a few related items.

**Status (2026-12-02):** all three groups are done and committed locally: A in `9e55032`, B in `c1ec55f`, C in `74cbda6` (D484 to D486). Wounds (C2) are the one open item: they come into Beta, and their design is open in the separate wound-design session. The shared plan pages match `74cbda6`.

| Group | Entries | What happens |
| --- | --- | --- |
| A. Fixed in the plan | 6 | Done, commit `9e55032`. |
| B. Plan tidy-ups | 30 | No game change: a missing row, a wrong pointer, an old citation. Done, commit `c1ec55f`. |
| C. Your calls | 14 | Game-facing. Answered, commit `74cbda6`, except the wound design. |
| (Fine as is) | 89 | Listed at the end, for reference only. |

Line numbers are lines in `docs/plan/engineering-backlog.md` unless the line names another file.

---

## A. Fixed in the plan (draft, not committed)

1. **The M2 tests needed an M3 feeder.** The Gallimimus herd test used a Herbivore Feeder, which F3.3 (M3) builds after M2. Now the M2 herd grazes, and the shared herbivore feeder test is only in F3.3.
2. **Raptor crouch before a pounce.** F2.3 and F2.5 pointed at each other. Now both say it waits only on the Art list row "Crouch-then-leap" (D53). No code until that clip exists.
3. **Leader fight chase, and the leader's water and food detour.**
   - The fight chase waited for flee and attack, which M2 builds. F2.6 now has "Herd while its leader fights": the herd moves off, waits and regroups (herd decision 32). See C14 for one detail.
   - The detour is already done by the herd water trip (D273), herd meals (D385) and the urgent detour (D36). Removed from "Not in Beta".
4. **Gallimimus warning.** D218 says a fleeing animal gives no warning. F2.6 now says: it flees at once and plays its alarm call as it starts to run (D230).
5. **Fish Feeder art.** The Art list said "Missing". The model, 2 textures and 2 idle clips exist in the asset repo. Only the hatch clip, sounds and GUI are missing. Its other Art list row now says R03, not F3.3 (D264).
6. **Size-linked stats.** The line said "Not in Beta", but D45 already makes a bigger animal slower and hungrier. It now says only "hits harder and has more health because it is bigger" is out.

---

## B. Plan tidy-ups I can do without you

None of these changes the game. Each puts a lost item on a list, fixes a pointer or updates a citation.

**Items that say "later" but sit on no list.** I would add each to the Unassigned list (or Candidates), with its decision:

1. Vehicle damage, wrecks and repair (D206 says "a later release").
2. Gene editing by data pack (D30 says "after Beta").
3. Turn lean (D337 says "after Beta, once the leg IK works"). The leg IK is not built yet.
4. Control-room alarms and status board (D28 says "after Beta").
5. Nest-site sediment and nest fossils (line 772).
6. Petrified logs and the petrified forest (line 772, Art list 2645). R01 has only the petrified tree blocks.
7. Amber that drops a plant sample (line 774). Its reason says "Release 1", but R01 does not list it.
8. Sea lamprey ore (lines 1018, 5407). Its reason is "no sea animal in Beta", but R03 does not list it.
9. A bedding block or a nest bonus that speeds a hatch (lines 2049, 2320). Nests are in Beta; only the speed-up is out. Line 2320 points to an F2.5 list that does not have it.
10. Generator failure in a thunderstorm (line 2728).
11. Paleo-Illagers in raids and patrols (line 6228).
12. Librarian map trades, Nitwits at digsites, trailer houses, Hatchery and Paleobotany Lab buildings (line 6234). The line says "the lead assigns them".
13. Helicopters, FMTV truck and trailer (Art list 2723). The art exists.
14. One random block per second for slow world jobs (line 6689).

**Tests that run before the package that builds their part** (same kind of fix as A1):

15. The F2.5 test samples a laid egg with a syringe, but egg sampling is in F2.7, which comes later (lines 1017, 5155). Same for the tissue from a failed nest egg (D255).
16. The F3.2 test crafts the Large Generator in survival, but F3.4 adds its recipe after F3.2 (lines 5915, 5933, 6154).

**Old pointers and citations:**

17. Look-around cites D14 (line 3244). D333 and D341 answered it. The codebase analysis 11.14 still says "not decided".
18. The codebase analysis 11.14 still lists neck reach as open. D333 answered it (drinking now, eating once an eat clip exists), and the Gallimimus now has a drink clip.
19. The codebase analysis 11.10 says home territory is open. D166 decided: no home territory.
20. F1.12 hands a lysine recipe to F2.7 (line 2870). D170: no lysine item, food only.
21. Reinforced blocks and iron-tier block breaking (line 5556): the reason "wire health replaces it" is wrong. The plan has no wire health (line 5827). Fence parity is the reason.
22. D78 still lists an Identification Tag recipe. D83 removed the tag.
23. Disease says "a later release" (codebase analysis 11.6). It is on the Unassigned list.
24. The guns' `tranqed` clip rows say "Not in Beta" (Art list 317, 405 and others). Guns are in Beta but blocked (D08). They should say "Blocked (D08)".
25. R02 and R03 both claim the fossil sets of the Release 1 species (lines 6803, 6828). The Art list gives them to R03.
26. Art list 237 says the T. rex has no baby model. `tyrannosaurus_juvenile.tbl` exists. D155 (young scale from the adult) still stands.
27. Art list 2792 says "check" for the plants. Block textures exist for all five plants.
28. Trailer houses cite section 11.3, which does not name them (feature specs line 3727).

**Lines with no source at all.** I would record where each came from, or delete it if nothing backs it:

29. The generic "unidentified" fossil piece, rock strata by age, the refined-processing upgrade, Fossil Processor particles, the sped-up synthesis animation (no such clip exists).
30. Reasons that only a reference-mod survey gave, for small technical or tuning items: tour junctions, vehicle camera keys, the feeder experience magnet, shelter search before sleep, baby health curve, leader stat bonus, "leaves cost 8", taming by stun (it waits on guns, D08), and the Unassigned lines with no decision (mutation, coprolites, skeletal builder, JEI).

---

## C. Your calls (game-facing)

Each one has my proposal. None of them blocks M1.

1. **Aquatic breach and dive effects** (line 3881). This is the item you asked about. No decision put it out. It was just never given a home.
   - Its source is `PN Feature Docs/Dino VFX.txt`: "breaching anims" for mosasaurs, "diving anims for pterosaurs".
   - The general water splashes and ripples are already in Beta (D339). Only the breach and the dive are out, because no Beta species breaches or dives.
   - **Proposal:** put the breach splash in the Mosasaurus package (R02d). Put the dive splash on the Pteranodon line. Note: no splash art exists yet, and the Mosasaurus has only a `jumping` clip that may be a breach.
2. **Wound overlays (cuts, scars)** (Art list 681, 1468). Out with no decision, and the art exists in the asset repo. **Proposal:** add them to F2.2 or F2.3.
3. **Live-bearers** (line 2053). Out because no Beta species bears live young. **Proposal:** decide with the Mosasaurus (R02d). In science the Mosasaurus bore live young.

Items 4 to 13 were left out only because a reference-mod survey recommended it. **Proposal for all:** keep them out, and record your yes as the reason.

4. A DNA carrier with 3 synthesis charges (line 1275).
5. Light that warms an egg outside an Incubator (line 2050).
6. A machine that keeps its contents when broken (line 2458).
7. Upgrade cards (line 2458).
8. Dialogue with NPCs (line 6229).
9. Vehicles that break leaves and vines (line 6361).
10. Taming by stun and calming food (line 5194). Normal taming of a calm animal is in Beta.
11. Baby health on a square-root curve (line 3391). Young animals still grow stronger with age in Beta.
12. A stat bonus for the leader: extra health, damage or speed (line 3392). Dominance still decides the leader in Beta.
13. A desperate animal that walks through leaves at a path cost of 8 (line 4770). In Beta, leaves pass or break by species config.

One detail from fix A3:

14. **A herd that sees the threat coming while its leader fights.** Herd decision 32 says the herd flees. But the Brachiosaurus never flees (D50), and the Triceratops stands. I wrote: a flee species' herd flees, a standing species' herd stands. **Proposal:** keep it. Say if standing herds should flee too.

---

## Fine as is (89, for reference)

**Kept out by your decision (50).** For example: the jacket step (D74), the Identification Tag (D83), the Ender SSD (D142), the netherite Processor tank (D143), the power meter and comparator output (D27), decorative fences (D35), the film's four fence kinds (D185), fuel (D07), the guns (D08, blocked), scent (D16, D48), Big and Little Eatie (D87), the JW look and the named raptors (lead 2026-10-12), animation speed by body size (D14, parked), the play clip (D107), home territory (D166), Lysine Pills (D170), the cocoa allergy quirk (lead 2026-10-13). Also some technical rule-outs with a technical reason, such as pathfinding on a thread pool ("measure first").

**Deferred, with a home (39).** For example:
- Already on the Unassigned list: terracotta, trace and generic fossils, skeleton exhibits, the drill extractor, the DNA server, disease, hybrids, false eggs, turf wars, gates, backup generators, Dino Feed, gyrosphere and monorail, the tablet, the Pteranodon.
- In Release 1: plants, wood sets, the paleobotanist, the four new species, the Fish Feeder.
- Owned by another Beta package: special-gene effects (F2.7), hitboxes (F2.1), the `tranqed` clip (F4.3).

The art exists for several of these: fossil host textures, skeleton models, the gate, the paddock signs, the plant textures, goat and frog models, and the Parasaurolophus with 20 clips.

---

## How this was checked

- Each decision row cited here was read in the Decisions register or in section 11 of the codebase analysis.
- Asset claims were checked in `ProjectNublar-Assets`, the mod's resources and the original 1.12.2 and 1.16 repos.
- A fresh Opus reviewer checked the group A edits against the cited decisions. I applied its fixes: two more lines that still said the Gallimimus warns, the D36 detour covers the leader too, and the F3.3 feeder test keeps "the leader eats first".
- Codex (read-only) gave a second opinion. I checked its finds and added the true ones. I rejected two of them: the F1.5 "machine tabs" line and the Ender SSD.
- **Not verified:** a source for the items in B29; whether the Mosasaurus `jumping.dca` is a breach clip.
