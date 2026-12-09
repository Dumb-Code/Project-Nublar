Suggested session title: **Sound pipeline: judge footstep sync in clip videos, then approve the design and write the plan**

# Handoff: sound pipeline design and ear tests, paused before approval (2026-11-05)

## Read this first

- **The research and the ear tests are done. Do not repeat them.** The next step is one question to the lead (see "Work left", step 1).
- No tool is built. Nothing is in the mod. Nothing is committed. `docs/plan/*`, the art list and the shared plan tabs are not changed.
- Do not re-read the earlier sound session or re-run a probe to "get context". Everything it found is in this file, in the design, or in saved data files.
- If you need a fact, look in this order: this file, the design, `Sound Files\tools\pipeline\spike\`. Run something new only when none of them has it.

**Sources of truth**

| What | Where |
|---|---|
| The design (406 lines, uncommitted) | `docs/superpowers/specs/2026-11-04-sound-pipeline-design.md` |
| Listening page, all samples and clip videos | `Documents\Minecraft Modding\Sound Files\audition\index.html` |
| Test scripts and saved data | `Documents\Minecraft Modding\Sound Files\tools\pipeline\spike\` |
| Memory | `jwe3-sound-extraction`, `sound-choices-by-ear`, `no-reverse-engineering-game-files` |

`Sound Files\HANDOFF.md` and `Sound Files\NOTES.md` are older, and part of them is wrong. See "Facts that replace older notes".

## Current state

The lead asked for a tool that pulls, converts, maps and crafts sounds for the art list's 161 pending sound rows: 98 Missing, 10 Placeholder, 45 Ready to import, 8 Shared. The design is written and has had its builder check. The lead wanted to settle open items first, by ear, so the session built samples and paused before design approval.

**The question left open:** do the footsteps line up with the feet in the clip videos?

## Do not redo

| Done | Result | Saved in |
|---|---|---|
| Parse the art list's sound rows | 161 pending rows, counted by group in the design's "Why" section | Design |
| Read the earlier session, its handoff and its scripts | Summed up in the design and here | Design |
| Open Prehistoric Kingdom (PK) banks | vgmstream reads `.assets.bank` directly. No new extractor needed. 9,664 readable names | `pk_all_names.json`, `fsb_names.py` |
| Read motion graphs | They are plain XML. Clip-to-sound links read for 6 species, female and juvenile | `mg\`, `links.json`, `mg_links.py`, `final_probe.py` |
| JWE3 name coverage | 58 to 89 % of each species' registered events | Design, "Sources" |
| Review the JWE3 Audio Kit | Adds custom sounds to the game. No name list. Engine name list taken. Do not install or run it | `kit\` (text files only), design |
| Registry check | 15,834 event hashes, no names. Confirms guessed names | `registry_probe.py`, `Sound Files\metadata_extracted\` |
| JWE3 footstep system | One switch-driven system. Theropods 140 sounds (identical list for all sizes), Cerapod 72, Sauropod 61 | `foot_branches.json`, `switch_probe.py` |
| **Building archive name check** | **Closed.** 107 of 165 archives, 0 of 3,365 park names. They hold textures and models. `Main.ovl` not tried; try it only if the lead asks | `building_probe.py` |
| Death clip lookup | Clip order per species. JWE3 clip lengths: T. rex 5.27 s, Triceratops 4.87 s, Brachiosaurus 7.67 s | `death_chains.json`, `death_clips.py`, `manis_read.py` |
| Clip lengths and foot touchdowns | All 12 walk and run clips measured | `foot_contacts.json`, `foot_contacts.py`, design "Footsteps" |
| Machine and egg name search | Named PK candidates found, listed by row group below | `open_items.py` |
| Death chains, 6 chains | Lead: right sounds, no cohesion | Page, "Death chains" |
| Blended death chains, 12 sets | Lead picked `Sc`, `Tc`, `Bc` | Page, `build_blend.py` |
| Blends against repo death files | Lead picked the blends for Triceratops and Brachiosaurus | Page, `add_compare.py` |
| JWE3 footsteps at real timing | Lead: too heavy, except T. rex, Triceratops, Brachiosaurus | Page, `build_steps.py` |
| PK footsteps at measured touchdowns | Lead: better fit | Page, `build_timed_steps.py` |
| Egg and generator layering samples | Built, **not yet judged** | Page, `build_steps.py` |
| **12 rendered clips, 28 videos with sound** | Dust, dirt coat, step dots, synced steps. Sync measured on 4 clips. **Not yet judged** | Page, `clips\`, `silent_clips\`, `clip_video.py`, `mux_clips.py` |
| Builder check on the design | Five gaps found and closed. It was the one allowed round. Do not run it again unless the design changes in a large way | Design |

## Do not ask again: the lead's decisions

- **Sources:** JWE3 banks for all 6 Beta species and shared banks, JWE3 park and UI banks, all PK sound banks. YouTube audio only per clip, with approval. Other games stay out. PK animation stays public videos only.
- **Review:** the tool auto-picks. Only rows the lead approves on a review page reach staging. Output goes to a staging folder, not the mod.
- **Never ask the lead to choose a sound from names.** Build playable audio first, and show clip length beside it.
- **What starts ticked:** JWE3 when its name matches, on Missing and Placeholder rows. PK same species when JWE3 has none. The repo file on Ready rows. PK overlaps are extra variants, marked "two voices".
- **Rows with no recording:** related-sound edit, then stand-in, then gap list. All appear as candidates.
- **Own sound:** a shared sound counts as the species' own if the game plays it on that species, or it has no voice, or video confirms it.
- **Unnamed sounds:** building archive try (done, closed), grouping, sound-alike ranking.
- **Video:** in the design as a backup for sounds with no graph link. Sandbox recordings, Demucs and the baby T. rex clip stay as extras. Each download still needs approval.
- **Death rows:** the strongest blend is the recipe (voice overlap, tone match, shared space, compressor, quiet breath, slow pitch drop, falls duck the voice). The recipe's values are in the design. Triceratops and Brachiosaurus start on the blend, not the repo file. The lead likes dramatic death sounds that run past the clip.
- **Layering:** open for death rows. Other dinosaur rows and non-animal rows stay locked.
- **Footsteps:** PK sets are the better fit. Steps must match the animation.

The design marks each item **Lead**, **My call** or **Reading**. The lead has not yet approved the **My call** and **Reading** items. Approving the design covers them.

**Not decided, and not to be assumed either way:** the audio-tagging model (CLAP). The lead did not pick it. It was not rejected.

## Facts that replace older notes

Each was tested on 2026-11-04 by name, link or measurement. Nobody but the lead has heard a sound.

| Older claim | Fact |
|---|---|
| Motion graph is binary; links unreadable; Cobra does not support JWE | Extracted `.motiongraph` is plain XML. Each clip lists its sounds with a timing curve. Cobra's JWE skip only affects renaming |
| Footsteps not found | `<Group>_FootPlantFront` and `_FootPlantRear` in `sharedCreatures`. The engine starts them |
| T. rex graph does not name drink sets | `TyrannosaurusRex$Drink02` plays `TheropodLarge_drink_large_scoop_begin` |
| Death not found | `Velociraptor_Die`, `Dilophosaurus_Die`, `Gallimimus_DieScream_Selects`. T. rex has only `TheropodLarge_StandDie` and pain and sad calls |
| JWE3 species names decode at 30 to 46 % | That counted all events with one graph. Against registered events it is 58 to 89 % |
| PK needs an FMOD extractor; sounds are per group | vgmstream reads them, and many names are per species |
| Triceratops has no run clip | It is `Sprint ` (0.92 s), with a trailing space |
| A footstep sound can match a fixed rate | `MovementGait` plays leg clips at 0.2 to 2 times speed. Steps must start from keyframes at touchdown |

Still true: JWE3 park names are unsolved (UI 0 of 1,201, buildingGeneric 0 of 444). Gallimimus has no `dead` clip.

## Work done

- **Design** with sections for motion graph links, engine names, death recipe, clip fit, footsteps, and an "Open when work resumes" list.
- **Listening page** with 9 sections: clips with footsteps, PK footsteps, JWE3 footsteps, machine and egg layering, blend against repo, blended chains, plain chains, T. rex death candidates, Gallimimus footstep candidates. 144 files in the folder, plus 28 videos and 12 posters in `clips\`.
- **Spike folder**, 243 MB: all test scripts, data files, 12 motion graphs, kit text, silent clips.
- **Memory:** `sound-choices-by-ear` added; `jwe3-sound-extraction` and `no-reverse-engineering-game-files` updated.

**Named PK candidates for non-animal rows** (not yet in a data file): eggs `Nest_Fracture`, `Nest_Hatch`; incubator `Amb_Incubation_Start`, `_Loop`, `_Stop`; generators `DieselGenerator_Start`, `_Loop_Default`, `_Fail`; doors and lids `Staff_Gate_Open_Mat_Metal`, `Staff_Gate_Close_Buzzer`; done and fault `Notif_*`, `Click_*`, `BuildingPlacement_IndustrialLarge`; fences `Destroy_Fence_Large_Metal_Break_Impact`, `SolarPanel_Fail_Electricity`; feeders `Staff_Foley_Wheelbarrow_Unload_Meat`; vehicles `FossilDepot_Car_StartUp_Engine`, `_Horn`, `LoadingBay_Truck_ShutDown`. No name found: egg wobble, egg placed, shock zap, fence power hum and click, feeder hatch, bait release, tyre skid, boost, slipstream, landing, crash, tour chime.

## Work left, in order

Items 1 to 6 are the design's "Open when work resumes" list. Ask, do not build, unless an answer calls for it.

1. **Footstep sync.** Reopen the page and ask whether steps line up with the feet in the videos. Point to the Velociraptor walk (gaps 0.31 and 0.65 s), the Gallimimus run (0.49 and 0.31 s) and both Triceratops clips. If a clip is off, change its times in `foot_contacts.json` and re-mux that clip. Do not re-render unless the picture must change.
2. **Light species steps:** plain or lighter for Velociraptor, Dilophosaurus, Gallimimus; `HerbSmall` or `TheroSmall` for Gallimimus.
3. **Big species steps:** PK or the JWE3 pool for T. rex, Triceratops, Brachiosaurus. T. rex also has JWE3 "same pool" on the page.
4. **Non-animal layering:** does the layered egg crack and generator start beat the raw sound? The answer opens or keeps the lock.
5. **Velociraptor and Dilophosaurus death:** build blends from `Velociraptor_Die` and `Dilophosaurus_Die` to compare, or keep the repo files? Not asked directly yet. Build only on a yes.
6. **T. rex death:** confirm the **Reading** that `Sc` replaces the earlier A, C and D. A is a Distortus Rex copy, so keeping it means a Placeholder and two voices.
7. **Update the design** with the answers. Delete settled items from the open list. Decide nothing beyond the answers.
8. **Get approval of the design.** Commit it only if the lead says so.
9. **Write the build plan** with `superpowers:writing-plans`, using the Fable plan writer (memory `subagents-on-opus-and-sonnet`).
10. **Build the first slice:** T. rex and the Incubator, end to end, with the review page. It also measures what male and variant graphs add. See the design's "Done means".
11. **Propose one global rule.** The lead set "never ask to pick a sound from its name". The lead's global CLAUDE.md asks for `claude-md-management:revise-claude-md` for a new rule, with a yes before any write. Not done yet.

**Do not start** without the lead's word: art list edits, `docs/plan/*` edits, shared plan tab syncs, anything in the mod tree, downloads of YouTube clips, the audio-tagging model, `Main.ovl`.

## Lessons learned

**Check before you claim.** Each of these was stated as fact and was wrong:
- "Motion graph links are unreadable", repeated from the old notes. One look at the file showed XML.
- "PK needs a new extractor and is per group", said before opening a bank.
- "Triceratops has no run clip", from a regex on clip names. List the clips.
- "Only 4 species lack a death sound" before looking at row status. Most of those rows start on repo files.
- Treat old notes as claims. Test one with a small read before you build a question on it.

**Working with the lead**
- Sound and art choices need the real thing. Names got "how can I pick just based on names dawg".
- The lead reads the question dialog, not the text around it. Put all context in the question, and render tables with `show_widget` first. Set `multiSelect: true`.
- Overlapping multi-select picks usually mean "when each applies". Write your reading down and show it, or ask. An unselected option is not a rejection.
- Replies stay short.
- The lead may be on Remote Control, and `localhost` works only on the lead's PC. Send key files with `SendUserFile`.

**Sound craft**
- Stacking sounds at the game's own timing does not make one sound. The lead heard them as separate. Overlap, one level arc, one shared space and a breath underneath fixed it.
- For death, dramatic effect beats clip fit. For footsteps, fit and timing matter.
- Level-matching footsteps to voices makes them read heavier. Judge steps at a lower level.
- A JWE3 pool is not all footsteps: one sample ran 10.5 s. Filter by length, attack and tone.
- Time steps from measured touchdowns, not clip length divided by feet. The check against the artist's Brachiosaurus keys: walk within 0.08 to 0.14 s, run less well, so these are start values.

**Tool details that cost time**
- `ovl_tool_cmd.py extract` with `--type motiongraph` gives no file. Extract the whole archive and keep the `.motiongraph`.
- `pipe.py` misses nested switch containers and sounds in another bank's media. `build_chains.py` handles both. Some events exist only as `<name>_start`.
- FootPlant events reach the whole footstep system. Use `foot_branches.json` to get one animal type's branch.
- Python's `http.server` has no range support. The audio player's time reads short until a file ends, and seeking does not work. Playback is complete; this was measured.
- Keep data out of the scratchpad. The earlier session lost scripts that way.
- Commands over about a minute belong in the background.

## How to reopen and rerun

- **Page:** `preview_start` with name `sound-sheet` (from `.claude/launch.json`, untracked), then go to `http://localhost:8765/audition/index.html`. Reset any video you mute during a check.
- **Scripts** take `<Sound Files> <spike folder> <third path>`. They are throwaway tests, kept as a reference for the builder, not as the tool. `build_blend.py` and `build_steps.py` load helpers from sibling scripts.
- **Re-mux footsteps:** `mux_clips.py` expects silent clips in `<spike>\video\` with `_frames` folders. They now sit in `<spike>\silent_clips\`, and the frames were deleted. Point it at that folder and skip the poster step: the posters already exist in `audition\clips\`.
- **Re-render a clip:** run `clip_video.py` from the repo root: `<species> <walk|run> 1280 720 2 8 <out> <foot_contacts.json>`. About 8 minutes for 12 clips in parallel.

## Repo state

Branch `m0.p2/port-26.2`, last commit `85a798a`. Untracked and left alone: `.claude/`, `CLAUDE.md`, two 2026-11-03 handoffs, `tools/concept-render/__pycache__/`. Untracked from this work: the design and this handoff. `tools/concept-render/dust_trail.py` is unchanged; `clip_video.py` patches a copy in memory. `Sound Files\tools\pipeline\` has no git repo yet.
