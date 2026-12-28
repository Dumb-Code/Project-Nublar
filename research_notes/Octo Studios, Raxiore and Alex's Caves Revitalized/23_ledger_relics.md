# 23 · Ledger: Relics against Project Nublar

One line for each row of `05_relics_core.md` (LA1 to LA235) and `07_relics_items_entities.md` (LC1 to LC296).

- **J** = `common/src/main/java/net/dumbcode/projectnublar`. **BL** = `docs/plan/engineering-backlog.md`, with its line.
- **C1 to C7** = the designs in `33_designs_systems.md`.
- "none" under **Nublar today** means that a search of the code and the plan found nothing, or that the row has nothing to compare. A D-number there is a ruling; the verdict beside it is on merit.
- **FAULT** = a fault of Relics. The line says if Nublar has the same kind of fault.
- Vanilla claims were checked in the unpacked 26.2 sources.

| Row | Verdict | Why, in game terms | Nublar today | Goes to |
|---|---|---|---|---|
| LA1 | SAME | Nothing the player sees; one holder class per content type | `J/registry/*Init.java` has the same split | none |
| LA2 | POOR FIT | Only two outside mods, a team mod and a shader mod, that the park does not need | No optional mod hook of this kind in Nublar | none |
| LA3 | POOR FIT | A registry for puzzles and curves makes sense with many add-ons; Nublar has one puzzle at most (C1) | Genes sit in a Java registry until after Beta (D30) | none |
| LA4 | POOR FIT | Changes the game's registration order to cover a design slip | Nublar uses lazy holders in `J/registry` | none |
| LA5 | NUBLAR BETTER | A missing file is found before a player sees a black screen; Nublar tests it before release and checks species files on load | Species files fail on load (D436); sprite, language and mixin tests (audit 322) | none |
| LA6 | SAME | Saves typing only | `J/registry/ItemInit.java` | none |
| LA7 | SAME | Creative tab filled from the items | `J/registry/CreativeTabInit.java`; tab rows in F1.6 and F1.12 | none |
| LA8 | POOR FIT | Fluid in a boot has no place in the lab | The Sequencer has a real tank: `J/block/entity/SynthesisTask.java` (WaterTank) | none |
| LA9 | POOR FIT | A dispenser that throws darts would tranquilise with no keeper and no aim; the plan has no place for it | F4.5: darts come from the dart gun (BL 10668) | none |
| LA10 | SAME | One tintable particle in place of many | `J/client/particle/DustPuffParticle.java` takes colour and scale | none |
| LA11 | IMPROVE | Bleeding and drowsiness are worth having; both fit the wound and dart states better than status effects, which milk clears | Wounds D707, sleep state F4.5 | C2, CO1 |
| LA12 | POOR FIT | Entities for magic items | none needed | none |
| LA13 | POOR FIT | Own core shaders are ruled out while plain textures do the work | D355, D491 | none |
| LA14 | SAME | Looks registered at start-up | `J/client/CommonClientClass.java`, `J/registry/ParticleInit.java` | none |
| LA15 | SAME | Held keys read each tick | Order wheel and call-off keys are planned with key bindings (D782, D783) | none |
| LA16 | SAME | Each action of a machine has a sound | Own sound events per machine and state (F1.10, `J/registry/SoundInit.java`) | none |
| LA17 | SAME | Loot added by data | `J/api/loot/functions/FossilItemFunction.java`, `AmberItemFunction.java` | none |
| LA18 | SAME | Typed command arguments | `J/machine/command/*`, `/projectnublar drive <dinosaur>` (BL 1812) | none |
| LA19 | POOR FIT | Wide helper types; vanilla's 26.2 codecs take enough fields | `StreamCodec.composite` in `J/network` | none |
| LA20 | SAME | A field added to a vanilla entity | Nublar keeps its own state on its own classes | none |
| LA21 | SAME | Balance changes reach old animals, because the animal stores only its own state | Species data in `J/data/SpeciesRegistry.java`, genome in `J/api/dinosaur/DinoData.java` | none |
| LA22 | SAME | A variant is the species plus changes | Skin sets with own body values: `BodyMass.profile` in `J/entity/dinosaur/BodyMass.java` | none |
| LA23 | POOR FIT | A cache for templates that events change; Nublar's gene effects are rebuilt once and saved with a stamp | GenomeEffects rebuild (BL 1904-1910) | none |
| LA24 | SAME | A bounded cache that is safe between threads | Bounded step-texture and mask rules (audit 753); the one open-ended cache is known (BL 9108) | none |
| LA25 | SAME | Growth changes the numbers through one stamp | `Dinosaur#commitSize`, `J/entity/dinosaur/BodyMass.java` | none |
| LA26 | SAME | All state of a sample in one component | `DNA_DATA`, `DINO_DATA` in `J/registry/DataComponentInit.java` | none |
| LA27 | NUBLAR BETTER | Seventy loose fields on items | Grouped records in `DataComponentInit.java` | none |
| LA28 | SAME | A default component, so no null check | `FossilPouchItem.java:35` sets an empty container | none |
| LA29 | SAME | Old saves load | Optional keys with defaults in `DinoData.java:227-240` and `:1026-1045` | none |
| LA30 | SAME | A bad value costs one field, not the animal | `lenientOptionalFieldOf` for the gender choice, `DinoData.java:1030` | none |
| LA31 | POOR FIT | Where each point of item XP came from; Nublar has no item XP | Trust outcomes keep their reason (D715 `reasons.outcome_slots`) | none |
| LA32 | POOR FIT | One block of state per ability; animals have drives and memories instead | F2.x brain memories | none |
| LA33 | SAME | A gene is its roll plus an own edit | Variation is saved apart from the edits: `DinoData.withVariation` | none |
| LA34 | POOR FIT | A cosmetic switch per item | Pigment and look choices are part of the genome (F1.5b) | none |
| LA35 | SAME | Data changed only through immutable copies | `DriveData.withSample/withHatch` | none |
| LA36 | NUBLAR BETTER | Theirs writes on a read | `DinoData` decodes defaults and never writes in a getter | none |
| LA37 | POOR FIT | Rolls on load would change an animal that the player knows | Rolls are never rolled again (BD-30, BL 1939) | none |
| LA38 | SAME | Each gene of a clone differs a little | ±8 % at hatch (D725) | none |
| LA39 | POOR FIT | A quality grade for genes | The lab shows percent, 1:1 with the video | none |
| LA40 | POOR FIT | A fair overall grade makes some clones "bad" by one number; the lead wants single animals to differ, not to be ranked | D725 rolls each gene alone | none |
| LA41 | POOR FIT | A "perfect" animal invites a reroll chase that throws animals away | none by design | none |
| LA42 | POOR FIT | The same grade for the whole item | none by design | none |
| LA43 | POOR FIT | One completion bar; the drive already shows DNA percent per species | `SpeciesRow` percent bar | none |
| LA44 | POOR FIT | A gold skin for a perfect item breaks the natural look | Pigment conditions are the rare looks (D936-D948) | none |
| LA45 | POOR FIT | Goes with the gold skin | none | none |
| LA46 | POOR FIT | A new roll of one gene for XP | BD-30: no reroll | none |
| LA47 | POOR FIT | XP as lab money | Lab costs are DNA, matter and power | none |
| LA48 | POOR FIT | One click that rolls until perfect | BD-30: no reroll | none |
| LA49 | POOR FIT | Chance that repeats; clutch size has its own rule | Clutches in F2.22 | none |
| LA50 | POOR FIT | An item level cap | no item levels | none |
| LA51 | POOR FIT | An item level curve | no item levels | none |
| LA52 | SAME | A bar that shows 100 % only when it is true | The run percent shows 99 until the end: `SynthesisRunTest`, "the last tick is still open" | none |
| LA53 | POOR FIT | XP curve | no item levels | none |
| LA54 | POOR FIT | XP carry over levels | no item levels | none |
| LA55 | POOR FIT | XP events | no item levels | none |
| LA56 | POOR FIT | Rank-up with XP | Machine upgrades are parts that the player builds (F1.10) | none |
| LA57 | IMPROVE | A surplus tube of a species that is already at 100 % is dead weight in Nublar: the chip only says "Already at 100%". The paleontologist could buy it | `SequenceTabRules.java:181` SAMPLE_FULL starts no run; trades in F4.2 have no DNA tube | F4.2, one trade row (lead decision) |
| LA58 | SAME | Knowledge per species that death does not take | DNA sits on the drive, an item that survives (D486) | none |
| LA59 | SAME | A repeated click does its work once | Request id and answer: `UpdateEditInfoPacket`, `EditAnswerPayload` | none |
| LA60 | SAME | How old an animal is | `BIRTH_STAMP`, `Dinosaur.java:385`, a stamp and no counter | none |
| LA61 | POOR FIT | Counters per ability; the field guide is the better form for an animal | D727 field guide | none |
| LA62 | POOR FIT | Seven named curves; Nublar's rules are few and each has its own tested formula | `GrowthCurve`, `GenomeRisk.java:93` | none |
| LA63 | POOR FIT | Solves a factor from start and end value; Nublar's files hold the end values themselves | Species data JSON | none |
| LA64 | SAME | A full-grown animal has exactly the values of its file | Growth ends at the base values (BL 4154) | none |
| LA65 | POOR FIT | Finds "lower is better" from numbers | Effect colours follow the gene's kind | none |
| LA66 | POOR FIT | Seven ways to switch a power | Tools use vanilla use and charge rules | none |
| LA67 | SAME | The player reads why a button does nothing | `J/sequencer/rule/SynthesisBlock.java`, Begin names the reason (D276) | none |
| LA68 | SAME | An action that can no longer run ends cleanly | `SynthesisTask.finish` with `endWithoutResult` | none |
| LA69 | SAME | One gate function for one action | `SynthesisTask.canBegin` | none |
| LA70 | SAME | A cooldown drawn as a part of its whole | Vanilla item cooldown overlay (not used yet; free for F4.5) | none |
| LA71 | POOR FIT | Modes on one item; the order wheel is clearer | D782 | none |
| LA72 | POOR FIT | A builder default | none | none |
| LA73 | SAME | An unlocked perk can be taken off | Upgrades are parts in slots (F1.10) | none |
| LA74 | SAME | Facts stay hidden until seen | D727: an unseen fact shows "?" | none |
| LA75 | POOR FIT | Search over worn copies | No accessory slots | none |
| LA76 | POOR FIT | The same with an accessory mod | No accessory slots | none |
| LA77 | SAME | A held item named safely over the network | `J/network/c2s/OpenMenus.java` with the menu id | none |
| LA78 | SAME | Two bonuses never remove each other | Own modifier ids are planned: the leg wound has its own (D707) | none |
| LA79 | POOR FIT | Half value for each extra copy; the plan already limits repeats | Trust and enrichment caps (D715); room need by herd size (BL 7347) | none |
| LA80 | POOR FIT | Six ways to add bonuses | One formula per rule | none |
| LA81 | POOR FIT | Rounded parts that add up to the total | Donor shares are whole percents that sum to 100 (F1.5) | none |
| LA82 | POOR FIT | Only like values add | One formula per rule | none |
| LA83 | POOR FIT | "Also stacks with" line | no stacks | none |
| LA84 | POOR FIT | A set bonus for things that stand together | Machines have own upgrades; a bonus for a set would hide why a machine is fast | none |
| LA85 | POOR FIT | Pairs copies into sets | no sets | none |
| LA86 | POOR FIT | Strength of a set | no sets | none |
| LA87 | POOR FIT | Sets with modes | no sets | none |
| LA88 | IMPROVE | Nine groups with help and harm switches; the owner's guard animals already have the needed ones | D488 `targeting.tamed_attack_other_players`, target filter in R04 (audit 125) | none now; note for R04 if owners ask for more switches |
| LA89 | SAME | A choice that follows the owner | Owner memory in R04 | none |
| LA90 | SAME | Sorts a creature into a group | Prey by clade and `PreyRules.java` | none |
| LA91 | SAME | A guard never harms its owner, and obeys the server's PvP rule | R04 audit 125: not a player whom the owner may not harm | none |
| LA92 | SAME | Allies by owner, also when offline | Vanilla team and owner tests in R04 (BL 11231-11546) | none |
| LA93 | POOR FIT | A plug-in point for team mods; a second consumer does not exist | Vanilla teams only | none |
| LA94 | POOR FIT | FTB Teams support | Not a named mod in the plan | none |
| LA95 | SAME | One gate for harm | R04 target filter | none |
| LA96 | SAME | The nearest valid target, not one behind a wall | Prey score D520, sight F2.21 | none |
| LA97 | IMPROVE | Unlock, read, join: Nublar's lab has the same three steps with real goods. The join step has no play in it | Sequence, Edit, Synthesis tabs (F1.4-F1.6) | C1 |
| LA98 | IMPROVE | One layout feeds every puzzle; for the park, the board can come from the genome with nothing drawn by hand | none | C1 |
| LA99 | POOR FIT | Six puzzles for one step. A lab step repeats often, so one short puzzle is enough | none | none |
| LA100 | IMPROVE | Leaving and opening again cannot give an easier board | none | C1: the seed is saved with the run |
| LA101 | POOR FIT | Pay XP for another puzzle | Lab costs are not XP | none |
| LA102 | POOR FIT | Prepares the next puzzle; a strand board takes microseconds | none | none |
| LA103 | SAME | A genome with nothing to repair has no puzzle | none needed | C1 (no donor DNA, no board) |
| LA104 | IMPROVE | Progress of a puzzle as a few whole numbers | none | C1 saves five numbers |
| LA105 | IMPROVE | An update that changes the boards drops only unfinished ones | none | C1 `StrandRun.LAYOUT` |
| LA106 | IMPROVE | A server can switch the puzzle off | none | C1 `editing.strand_check.enabled` |
| LA107 | POOR FIT | Two halves of a bar | One step in C1 | none |
| LA108 | TAKE | Joining the strand by hand. A wrong try costs no goods | none | C1 |
| LA109 | POOR FIT | A paid pointer to the next star; the base letters tell the answer already | none | none |
| LA110 | POOR FIT | Hold a lens still on the exact pixel; hard with a controller or shaky hands | none | none |
| LA111 | POOR FIT | Sliding tiles; no link to DNA | none | none |
| LA112 | POOR FIT | Memory game; tiring at the tenth egg | none | none |
| LA113 | POOR FIT | Reading coordinates; no link to DNA | none | none |
| LA114 | POOR FIT | Untangling ropes looks like DNA, but one board takes 1 to 3 minutes and needs a generator with 200,000 search steps | none | none; C1 takes 20 to 40 s |
| LA115 | POOR FIT | Drawing one route through a grid; needs a long explanation | none | none |
| LA116 | POOR FIT | Hints for XP | none | none |
| LA117 | POOR FIT | One hint at a time | none | none |
| LA118 | SAME | The server knows the board and the client sends only the move | `SequencerPayloadChecks.java`, `OpenMenus.java` | C1 follows it |
| LA119 | SAME | The server says what the screen may offer | `EditViewPayload` | none |
| LA120 | SAME | An event when something is learned | Advancement triggers of F1.12 (BL 3665-3766) | none |
| LA121 | POOR FIT | Knowledge on the player. Ruled for the drive: a lab team shares one drive | D486: drives stay the only store | none |
| LA122 | SAME | Other players do not see private progress | D727 and D748: per player, notes private | none |
| LA123 | SAME | Data is there after login, death and a change of dimension | Species, genes and clock sync payloads in `J/network/s2c` | none |
| LA124 | SAME | One place to set how much is found | Fossil and amber config (F1.1) | none |
| LA125 | SAME | What you find depends on where you dig | Biome groups as tags (BL 853), place read in `FossilItemFunction.java` | none |
| LA126 | SAME | The list is built once | Tag and species reload builds it | none |
| LA127 | POOR FIT | Destroys the player's loot for XP | none by design | none |
| LA128 | POOR FIT | Bulk trade with piglins | Villager trades take stacks as vanilla does (F4.2) | none |
| LA129 | POOR FIT | XP as lab money | DNA, matter, power | none |
| LA130 | POOR FIT | Shows costs in levels | no XP costs | none |
| LA131 | SAME | Defaults in code, own files on request | Data packs override each species file | none |
| LA132 | SAME | Every number can be changed | Species JSON and `J/config/*` | none |
| LA133 | SAME | A reload changes the game at once | `J/config/RuleReloads.java` | none |
| LA134 | SAME | Lists that keep some creatures out | Entity tags, for example the low-risk donors in `GenomeRisk.java` | none |
| LA135 | POOR FIT | Changes the player's GUI scale for one screen | Screens work at scale 2, 3 and 4 (BL 2444) | none |
| LA136 | SAME | Commands that finish or fill things for a test | `machine finish/turbo/layout/kit`, `drive` (BL 1812, 4293) | none |
| LA137 | POOR FIT | Debug commands for levels and puzzles | C1 needs none: a tester can switch it off | none |
| LA138 | SAME | The command suggests what exists | `PresetCommand.java:79` suggests what the preset has | none |
| LA139 | SAME | One command makes a full test set-up | `/projectnublar drive`, `machine kit` | none |
| LA140 | NUBLAR BETTER | Theirs hides a version mismatch, so the player joins and things fail later | `NeoForgeModEvents.java:47` registers version "1" and not as optional | none |
| LA141 | SAME | A click counts only while the menu is open, near and yours | `J/network/c2s/OpenMenus.java` | none |
| LA142 | SAME | A click on an old picture does nothing | View version gives STALE_VIEW: `UpdateEditInfoPacket` | none |
| LA143 | SAME | The player reads why it was refused | `EditAnswerPayload`, status chip D531 | none |
| LA144 | TAKE | The first DNA of a species is the lab's best moment, and today it reads like every later run | `SequencePage.java:912-936` shows "+4% … DNA" also for the first one | C5 |
| LA145 | SAME | Others see the state of an animal | Synced entity data in `Dinosaur.java:271-407` | C2 syncs two values on change |
| LA146 | SAME | The head looks where the animal looks | Look target and head rules of F2.5 | none |
| LA147 | SAME | Bulk moves are checked on the server | `J/menutypes/FossilPouchMenu.java` uses vanilla slot clicks | none |
| LA148 | POOR FIT | Items fly in a private room | none | none |
| LA149 | SAME | Any step of a wheel is wrapped | Order wheel D782 sends a checked id | none |
| LA150 | SAME | Small packets with shared checks | `SequencerPayloadChecks.java` | none |
| LA151 | SAME | Dust grows with the force of a landing | Landing dust per foot, F2.14 (BL 6955) | none |
| LA152 | SAME | A giant shakes the view of those near it | D324, D395, D489, D490 | B4 |
| LA153 | IMPROVE | The shake follows the animal. For footsteps the place of the foot is enough | none planned | B4 |
| LA154 | SAME | Weaker with distance, soft start and end | D395 (1 − distance ÷ range)², D490 | none |
| LA155 | TAKE | You feel from which side the T. rex comes, also behind you | D324 and D490 have no side | B4 |
| LA156 | POOR FIT | The view zooms on a roar; more players get sick from zoom than from a dip | D396 limits distortion | none |
| LA157 | SAME | A herd adds up, with a limit | One level from 0 to 1 (D324) | B4 keeps four dips with a limit |
| LA158 | POOR FIT | Colours split; needs own post shaders | D355, D491 | none |
| LA159 | POOR FIT | Runs code before the item exists | none | none |
| LA160 | IMPROVE | A name that moves draws the eye; the park uses it once, for a new species, not for ever | Message text is still: `EventMessage` | C5 |
| LA161 | SAME | A line that tells which key does what | Tooltips and the field labels of the lab screens | none |
| LA162 | IMPROVE | A mark on a sample that the drive in the machine still needs saves the player from comparing names. It never marks an unidentified tube | The chip speaks only after the tube is in: SAMPLE_FULL, `SequenceTabRules.java:181` | F1.4 polish: a small dot in the open Sequencer screen |
| LA163 | POOR FIT | Hand item that spins | Hand models follow the real item (D494) | none |
| LA164 | POOR FIT | Full-screen looks through own shaders | D355, D491 | none |
| LA165 | POOR FIT | Order of particle layers by number breaks with other mods | Vanilla layers: `DustPuffParticle.getLayer` | none |
| LA166 | POOR FIT | Loose particles in a screen | Screen motion follows the approved mock-ups | none |
| LA167 | POOR FIT | A detail of slot dragging | none | none |
| LA168 | POOR FIT | Clicks as events for item-on-item use | The pouch uses vanilla's own hooks: `FossilPouchItem.java` | none |
| LA169 | POOR FIT | Drops fly into a bag | The pouch picks up on touch: `FossilPouchPickup.java` | none |
| LA170 | POOR FIT | A private sky | none | none |
| LA171 | POOR FIT | Repeats vanilla's animation maths in a mixin | GeckoLib layers | none |
| LA172 | POOR FIT | Takes the player's camera and keys away | Blindness and slowness are enough (D714, F2.21) | none |
| LA173 | SAME | An animal does not see the player | Sight score with cover, dark and sneak (D723) | none |
| LA174 | SAME | Ground changes the speed | Path costs and terrain rules: `J/entity/dinosaur/PathCosts.java` | none |
| LA175 | SAME | Large animals go through leaves | `J/entity/dinosaur/LeafShapes.java`, `ThinCover.java` | none |
| LA176 | SAME | Wading and swimming by body height | `WaterNodes.java`, `SwimTravel.java` | none |
| LA177 | SAME | A stomp sends a ring over the ground | Ring to 6 blocks, 1 block per 2 ticks, jump over it (BL 8171, audit 205) | none |
| LA178 | POOR FIT | A captured animal cannot use a portal | The animal rides in the cage; vanilla rules hold | none |
| LA179 | SAME | The tool goes before the animal's own click | Item use on an animal: `DebugStick.interactLivingEntity`; feed and lead rules in F2.13 | none |
| LA180 | SAME | Works beside Lithium | The leaf rule sits in the block shape for this reason (BL 4658, audit 288) | none |
| LA181 | POOR FIT | Looks into bags inside bags | No nested pouches: `J/item/pouch/PouchContents.java` | none |
| LA182 | POOR FIT | Menus of one backpack mod | none | none |
| LA183 | POOR FIT | Events for add-ons | Data packs are the add-on way (D30) | none |
| LA184 | POOR FIT | A link to a web page | The guide lives in the tablet (D727) | none |
| LA185 | SAME | A book with chapters that hide when empty | Tablet pages from species data (BL 11698) | none |
| LA186 | SAME | Pages show when their time has come | D727, unread mark (BL 11705) | none |
| LA187 | SAME | One object gives both the test and its words | `SynthesisBlock.java`, `SynthesisTask.block` | none |
| LA188 | SAME | Later steps of a short effect | Client clock and stamps: `ClientClock` | none |
| LA189 | SAME | An item is given, not lost, when the bag is full | `placeItemBackInInventory` in `J/machine/UpgradeInstaller.java:55`, `VehicleRadio.java:46` | none |
| LA190 | SAME | What the player looks at | Hover test planned with one line per tick (audit 385) | none |
| LA191 | POOR FIT | Pushes a body to a point | Animals use real paths | none |
| LA192 | SAME | A dust ring that follows the ground | Stomp ring and dust of F2.14 and F2.21 (BL 8171, 7020) | none |
| LA193 | SAME | A burst as an egg hatches | `J/client/particle/EggShellBitParticle.java` | none |
| LA194 | SAME | Arc at a cut wire | Uneven flicker, at most 3 per second (audit 747) | none |
| LA195 | POOR FIT | Sphere scan of blocks | Nublar scans use tags, budgets and vanilla helpers | none |
| LA196 | SAME | Finds the ground | Landing place tests: hatch room (BL 3043), `BodyRoom.java` | none |
| LA197 | SAME | Saves typing | One base block entity for machines, `J/machine/MachineBlockEntity.java` | none |
| LA198 | SAME | Moving sprites from a file | Vanilla GUI sprites with `.mcmeta` | none |
| LA199 | POOR FIT | An own drawing helper | `nublar-gui` widgets with nine-slice sprites | none |
| LA200 | POOR FIT | Cuts a drawing to a box; vanilla has it | `GuiGraphicsExtractor.enableScissor` (26.2) | none |
| LA201 | SAME | Screen motion does not stop with the ticks | `frameSeconds` in the Sequencer screen | none |
| LA202 | SAME | A saved place with its dimension | `GlobalPos` in `J/entity/dinosaur/LabHatchling.java` | none |
| LA203 | FAULT | A changed client could deal any damage. Not in Nublar: no payload carries damage | No word "damage" or "hurt" in `J/network/c2s`; positions checked in `VehicleDeck.java:393-426` | none |
| LA204 | FAULT | A packet could fill the server's memory. Not in Nublar: lists and texts have limits | `DinoData.WISH_STREAM_CODEC`, 16 donors, 64 genes, 96 colours | none |
| LA205 | FAULT | Any text was taken as a mode. Not in Nublar | `ColourButton.byId` refuses an unknown id, `SequencerMenu.java:93` | none |
| LA206 | FAULT | An unknown name crashed the handler. Not in Nublar | `checkShown` gives a verdict: `ColourButtonPayload.handle` | none |
| LA207 | FAULT | The client chose the stage of an action. Not in Nublar | Machines run on the server; vehicles clamp in `VehicleStatePayload` | none |
| LA208 | FAULT | A list with no limit. Not in Nublar | Limits as in LA204 | C1 sends three numbers, no list |
| LA209 | FAULT | A server could fail to start on a client class. Not found in Nublar | Checks are in common code: `OpenMenus.java`, `SequencerPayloadChecks.java` | none |
| LA210 | FAULT | A wrong name gave an error in place of a message. Not found | Vanilla argument types, `DebugWatchCommand.java:47` | none |
| LA211 | FAULT | "Reset" left some values | Not applicable: no item levels | none |
| LA212 | FAULT | Suggestions tied to the client | Not found: arguments use vanilla types | none |
| LA213 | FAULT | Looking at an item changed it. Not in Nublar | Hatch rolls once on the server: `EggHatch.roll`, `PlacedEggEntity.java:494` | none |
| LA214 | FAULT | An item saved itself each second. Not in Nublar: the Incubator writes only at a whole percent | `IncubatorBlockEntity.writePercent` | none |
| LA215 | FAULT | Loops on each draw | Not applicable: no XP bar | none |
| LA216 | FAULT | Heavy maths in a hot place. Not in Nublar: gene factors are built once | GenomeEffects stamp (BL 1904) | none |
| LA217 | FAULT | A limit that was above zero by mistake. Not found | Ranges in `EditingConfig.java`, defaults tested | none |
| LA218 | FAULT | One missing field lost the item. Not in Nublar | All keys optional, `DinoData.java:1026-1045` | none |
| LA219 | FAULT | Two selectors gave none | Not applicable | none |
| LA220 | FAULT | A wrong name in a file crashed later. Not in Nublar | `J/data/ReferenceReport.java` checks references on load | none |
| LA221 | FAULT | A reload could not bring the defaults back. Not in Nublar | Reload builds new sets: `SpeciesReloadListener.java` | none |
| LA222 | FAULT | Two numbers were missing in the file | Not found: D-numbered values have keys | none |
| LA223 | FAULT | Wrong biome at negative places. Not in Nublar | Loot functions read the state and vanilla origin: `FossilItemFunction.java` | none |
| LA224 | FAULT | The loot list of the first world stayed. Not in Nublar | Caches per level or per reload | none |
| LA225 | FAULT | A shake could not be stopped | F2.14 sends no shake packet; the step key plays on each client | B4 |
| LA226 | FAULT | The shake jumped to the world's start when the animal left | F2.14 is not built | B4 keeps the place of the foot, so it cannot happen |
| LA227 | FAULT | Old shakes after leaving the world | F2.14 is not built | B4 `clear()` on leaving |
| LA228 | FAULT | Four hooks on each collision test. Not in Nublar | `LeafShapes.java` is one hook with an early way out | none |
| LA229 | FAULT | A stomp made up to 2,000 entities. Not in the plan: the ring is one server test and client dust | BL 8171 | none |
| LA230 | FAULT | A badge checked everything in each frame | Rule for the dot of LA162: test on a slot change only | none |
| LA231 | FAULT | Hooks for missing mods in a required file. Not found | Mixin audit GameTests (audit 322) | none |
| LA232 | FAULT | A client list cleared by the server thread. Not found | Client state and server state are apart (`ClientClock`) | none |
| LA233 | FAULT | A look test searched a far too large box | Hover test takes one line (audit 385) | none |
| LA234 | FAULT | One shared drawing object | Not found: widgets are own objects | none |
| LA235 | FAULT | Lists whose order depends on load order. Not found | Vanilla registries: `J/registry` | none |
| LC1 | POOR FIT | No healing at all while bitten; Nublar already stops healing by hunger and splits it by contentment | D771, `contentment.effect.*.regen` | none |
| LC2 | IMPROVE | A deep wound that costs a little more health each second makes a raptor claw feared. On top of the slow leg (D707) it can kill the weak animal in a long flight that the player did not see. The trail is the safer half of the idea | Wounds have slow leg and weak strike, no blood loss (D707, BL 7167) | CO1; blood loss is a lead decision there |
| LC3 | POOR FIT | Turned-round keys; the player fights the controls, not the animal | Spit blinds (D714) | none |
| LC4 | POOR FIT | Flight | none | none |
| LC5 | SAME | A mark that others can read and that ends by itself | Washable mark D747; synced flags in `Dinosaur.java:362-377` | none |
| LC6 | POOR FIT | No harm at all for a time; protects the player from the park | none by design | none |
| LC7 | POOR FIT | The player cannot move | Slowness from heavy strikes (F2.21) | none |
| LC8 | POOR FIT | The player cannot click | none | none |
| LC9 | POOR FIT | Cartoon stars over the head; a sedated animal shows it by its gait | F4.5 sleep pose | C2 shows sway and slow steps |
| LC10 | POOR FIT | The view zooms when hit | D396 limits distortion | none |
| LC11 | POOR FIT | A hit that does nothing with no visible cause | A frightened animal flees (F2.21) | none |
| LC12 | POOR FIT | Fear takes the player's hands away | none | none |
| LC13 | POOR FIT | The held item trembles near a T. rex. The hands stay still by ruling | D995: hands and crosshair stay still | none |
| LC14 | SAME | Hard to see | Camouflage gene D871 (BL 7815) | none |
| LC15 | SAME | Tab entries beside the item | `J/registry/CreativeTabInit.java` | none |
| LC16 | IMPROVE | The Fossil Pouch dips in the hand at each fossil that you pick up. Checked in 26.2: only a changed `damage` value is ignored (`DataComponents.java:117`) | `generated/.../items/fossil_pouch.json` has no `hand_animation_on_swap` | Fault N3; also the dart gun (F4.5) |
| LC17 | SAME | One stack, one look | `FossilPouchItem.java:35` | none |
| LC18 | POOR FIT | Worn slots of an accessory mod | none; no new library | none |
| LC19 | POOR FIT | An open map in place of a registry | Data packs (`SpeciesRegistry.java`) | none |
| LC20 | POOR FIT | Tools with levels | Upgrades are parts | none |
| LC21 | POOR FIT | Gem colours of their screen | none | none |
| LC22 | TAKE | A small board where pieces join | none | C1 |
| LC23 | IMPROVE | An update cannot leave a puzzle that has no answer | none | C1 `StrandRun.LAYOUT` |
| LC24 | SAME | Where loot lies is data | Loot tables; inject pool for digsites (BL 10126) | none |
| LC25 | SAME | Places by kind of land, also in land from other mods | Biome groups with `#c:is_*` (BL 853) | none |
| LC26 | SAME | Cooked meat for the feeder | Meat items 8 hunger, 0.8 (D962, BL 4247) | none |
| LC27 | SAME | Raw meat | 3 hunger, 0.3 (D962) | none |
| LC28 | POOR FIT | Faster eating by gear | Eat clip length sets it (F2.13) | none |
| LC29 | POOR FIT | Piglin money | Teeth are special fossil pieces (BL 866, 4249) | none |
| LC30 | POOR FIT | A bone brings the same pet back; in the park, death is real and the DNA on the drive makes a new animal | D486; the dead animal leaves a carcass, `CarcassEntity.java` | none |
| LC31 | POOR FIT | The same, at use | none | none |
| LC32 | SAME | A bar shows how full the sample is | Percent on tubes and drives (F1.3, F1.4) | none |
| LC33 | POOR FIT | Throwing a flask of sleep drug: too strong with no aim | F4.5 dart | none |
| LC34 | POOR FIT | The same from a dispenser | F4.5 dart gun only | none |
| LC35 | POOR FIT | Item stats with rolls | none | none |
| LC36 | POOR FIT | Item XP by use | none | none |
| LC37 | POOR FIT | Rule for two worn copies | One gene has one value | none |
| LC38 | NUBLAR BETTER | A billion items in one bag ends storage building; the pouch holds fossils and still asks for a store room | `J/item/pouch/PouchContents.java` | none |
| LC39 | POOR FIT | Bag with levels and an escape | none | none |
| LC40 | SAME | You cannot swap the open bag away | Held slot is locked: `FossilPouchMenu.java` | none |
| LC41 | SAME | A cooldown on one item | Vanilla cooldown group; dart gun F4.5 | none |
| LC42 | POOR FIT | Timer waits while the screen is open; Nublar's machines go on, as real ones do | F1.10 | none |
| LC43 | POOR FIT | A private room behind the item | none | none |
| LC44 | SAME | The server checks places from the client, also "not a number" | `VehicleStatePayload.java`, `VehicleDeck.java:393-426` | none |
| LC45 | POOR FIT | Weighs its contents before it saves them; the pouch has few slots and takes no pouches, and the cage is an entity | `PouchContents.java`; D851 | none |
| LC46 | POOR FIT | Keeps things in a ball-shaped room | none | none |
| LC47 | SAME | The server owns the motion and the client draws it | Incubator arm: `J/incubator/rule/ArmTimeline.java` | none |
| LC48 | POOR FIT | Loose items join | Vanilla stacks | none |
| LC49 | SAME | Finds a free place near by | `J/entity/dinosaur/BodyRoom.java`; unstuck rule audit 344 | none |
| LC50 | SAME | Each menu act is checked again | Vanilla slot clicks in `FossilPouchMenu.java` | none |
| LC51 | POOR FIT | Screen point to a place in a ball | none | none |
| LC52 | POOR FIT | Splitting in the private room | Vanilla slots | none |
| LC53 | SAME | Slot and right to take are checked | Vanilla `Slot.mayPickup` in the machine menus | none |
| LC54 | SAME | No item appears twice | `FossilPouchItem.insert` counts what was taken | none |
| LC55 | POOR FIT | A chime for each item in and out; vanilla menus move items with no sound | No sound in `J/item/pouch`, as in vanilla menus | none |
| LC56 | SAME | Double click collects | Vanilla menu | none |
| LC57 | SAME | Number keys swap | Vanilla menu | none |
| LC58 | SAME | Creative copy, throw | Vanilla menu | none |
| LC59 | SAME | You see why nothing moved | Status chip "Output full" (D533) | none |
| LC60 | POOR FIT | Stops XP by putting in and taking out; no XP in the lab. A sample is used up when it is read | BL 1426 | none |
| LC61 | POOR FIT | Bouncing path in a ball | none | none |
| LC62 | POOR FIT | Items push apart | none | none |
| LC63 | SAME | Soft motion with no overshoot | Springs and steps of the approved mock-ups (BL 2048) | none |
| LC64 | SAME | An old form still loads | `DinoData.java:1026-1045`, `ConfigMigration.java` | none |
| LC65 | POOR FIT | One entry for a billion items | none | none |
| LC66 | SAME | The open tool cannot leave the hand | `FossilPouchMenu.java` | none |
| LC67 | SAME | Work only when something happened | Rules check on a slot change: `SynthesisTask.updateBlock` | none |
| LC68 | SAME | No player stays in a special view | Vehicle seats restore on leave: `VehicleView.java` | none |
| LC69 | POOR FIT | Cheats death | none by design: no protection from the own park | none |
| LC70 | SAME | Click opens | `FossilPouchItem.java` use | none |
| LC71 | POOR FIT | Teleport | none | none |
| LC72 | POOR FIT | All hunters forget you at a click; the park has real ways: break the line of sight, water, heat | D723, D870; flare in the gun spec | none |
| LC73 | POOR FIT | One free fall | none | none |
| LC74 | SAME | Finds head room | Room test before growth and hatch (BL 3043, 4321) | none |
| LC75 | POOR FIT | Magazine that fills by itself | Darts are items (F4.5) | none |
| LC76 | POOR FIT | Dash with momentum | none | none |
| LC77 | POOR FIT | Teleport trail | none | none |
| LC78 | POOR FIT | Colour split and zoom on a teleport | D355, D396 | none |
| LC79 | IMPROVE | A bar on the dart gun shows how many darts are in it | Ammunition in a component (BL 10809), no bar named | F4.5: vanilla item bar, one line |
| LC80 | POOR FIT | The player goes back in time | none | none |
| LC81 | TAKE | Where has the escaped raptor been? A trail that costs nothing while the animal rests | Park list has only the last place (BL 11701) | C4 |
| LC82 | POOR FIT | Playback that gets faster | none | C4 uses one speed |
| LC83 | IMPROVE | The trail is a smooth line and not a zigzag | none | C4 `smooth` |
| LC84 | POOR FIT | Cooldown as long as the use | none | none |
| LC85 | POOR FIT | No harm while in use | none | none |
| LC86 | POOR FIT | Hunters forget you | as LC72 | none |
| LC87 | POOR FIT | Health from the past | none | none |
| LC88 | POOR FIT | A ring of sparks round the player | none | none |
| LC89 | SAME | Smooth forced camera | `VehicleView.java` | none |
| LC90 | POOR FIT | XP while held | none | none |
| LC91 | POOR FIT | A live animal in the pocket | D851: no cage with an animal as an item | none |
| LC92 | POOR FIT | Heals while stored; time stands still in a cage | audit 260 | none |
| LC93 | POOR FIT | A stray animal jumps back by itself; finding it is the game | Tracking beacon (BL 11733), D786 | none |
| LC94 | POOR FIT | Armour from an item | R05 mounts | none |
| LC95 | NUBLAR BETTER | The stored copy drops the identity | The cage keeps the same animal with UUID and name (BL 10660) | none |
| LC96 | SAME | Let out and take in | Cage door and click (F4.5) | none |
| LC97 | SAME | Only your own animals | Owner rules R04 | none |
| LC98 | SAME | Known sounds for in and out | Cage sounds come with F4.5 | none |
| LC99 | SAME | Wheel changes the choice | D782 | none |
| LC100 | SAME | You see who is inside | Look through the bars shows the box (audit 237) | none |
| LC101 | POOR FIT | XP for riding | none | none |
| LC102 | POOR FIT | A shield window of a second; vanilla's shield already has its own timing | Shield rules audits 261, 534 | none |
| LC103 | POOR FIT | Punishes a missed block | none | none |
| LC104 | SAME | The shield covers the front, seen from the bone that strikes | audit 261 (BL 5509) | none |
| LC105 | SAME | A heavy blow moves you back, but never without limit | Half push through a shield (BL 8172) | none |
| LC106 | POOR FIT | Catches shots in the air | A shield stops the spit (D1041) | none |
| LC107 | POOR FIT | A box that catches fast shots | none | none |
| LC108 | POOR FIT | Throws shots back | none | none |
| LC109 | POOR FIT | A shield stuns a T. rex | Heavy blow can stop a bite (BL 5488) | none |
| LC110 | POOR FIT | Block that stays up | Vanilla shield | none |
| LC111 | POOR FIT | More shake for more shots | D324 sets who shakes the view | none |
| LC112 | POOR FIT | Sends the key release five times | Vanilla use-release is enough | none |
| LC113 | SAME | Clear steps of a state | Attack state and lock (F2.7) | none |
| LC114 | POOR FIT | Random XP | none | none |
| LC115 | POOR FIT | Nether loot | none | none |
| LC116 | POOR FIT | Pays with health | none | none |
| LC117 | IMPROVE | A further dose adds to what is still in the body, with a limit | Dart adds points (audit 110), no rule for more darts over time | C2 |
| LC118 | TAKE | The drug does little at first and most at the end: the animal runs on, slows and falls | "Above the threshold" at once (BL 10669) | C2, with an own curve |
| LC119 | SAME | A new number in an old save | Optional keys | none |
| LC120 | POOR FIT | Armour by stacks | none | none |
| LC121 | POOR FIT | A volley that finds its target | none | none |
| LC122 | POOR FIT | A cap on one hit for the player | none by design | none |
| LC123 | IMPROVE | The bar of the item shows its charge | as LC79 | F4.5, with LC79 |
| LC124 | POOR FIT | A cloud that chokes; gas in Nublar needs a lead decision first | none | C2, open question on gas |
| LC125 | TAKE | Drops every so many blocks: the same trail from a slow and a fast animal | Blood drips only while it eats (BL 6865) | CO1 |
| LC126 | POOR FIT | XP counted once | none | none |
| LC127 | SAME | A short mark with an end time | Wound end time (BL 7180-7190) | none |
| LC128 | POOR FIT | Stare power for the player | none | none |
| LC129 | TAKE | A hunter that sees that you see it. In the plan only prey animals can end a stalk; a player who looks at the raptor changes nothing | D521 (BL 7612): threat memory or herd alarm, which a player does not have | H1 |
| LC130 | POOR FIT | Weakens who looks at you | none | none |
| LC131 | POOR FIT | Cheats death | none | none |
| LC132 | POOR FIT | The same | none | none |
| LC133 | SAME | The animal remembers who hurt it | Threat memory D706 | none |
| LC134 | POOR FIT | Attacks miss by a die roll | Side-step is real (audit 199) | none |
| LC135 | POOR FIT | False copies of the player | none | none |
| LC136 | POOR FIT | The same | none | none |
| LC137 | SAME | A hit that makes a hit cannot run for ever | One resolve per damage (BD-30, BL 7216) | none |
| LC138 | POOR FIT | Walking on air | none | none |
| LC139 | SAME | Back to the last safe place | Unstuck rule inside a fence, audit 344 | none |
| LC140 | POOR FIT | No harm in walls for the player | none | none |
| LC141 | POOR FIT | Two items make a third effect | Special genes stand alone (F2.20) | none |
| LC142 | POOR FIT | Ten numbers on an item | Entity data | none |
| LC143 | SAME | A hunter hides in cover and waits | Ambush D709, hidden spot (BL 7618) | none |
| LC144 | POOR FIT | Extra hearts | none | none |
| LC145 | SAME | Hard to see while hidden | D871 | none |
| LC146 | POOR FIT | No fall harm on leaves | No fall rule for leaves in the plan | none |
| LC147 | POOR FIT | Eats the world's leaves to save the player | none | none |
| LC148 | SAME | Loot by land | Biome groups | none |
| LC149 | POOR FIT | Slower levels | none | none |
| LC150 | POOR FIT | Moon powers | Not picked by the lead: "moon freeze was not picked" (D938) | none |
| LC151 | SAME | Soft change between active and not | Sleep windows and drives (F2.12) | none |
| LC152 | POOR FIT | Sets values again each tick | see LC281 | none |
| LC153 | SAME | Better hidden in the dark | Melanism (D938, D944) | none |
| LC154 | SAME | One light number for sight | Vanilla's darkened sky light: eyeshine uses it (BL 5159), D723 | none |
| LC155 | IMPROVE | A hunter that is watched does not get on with its plan | D521 | H1: the hold under a look |
| LC156 | POOR FIT | Mines round the player | Fences F3.2 | none |
| LC157 | POOR FIT | Meteor | none | none |
| LC158 | POOR FIT | End loot | none | none |
| LC159 | POOR FIT | More worn slots | none | none |
| LC160 | POOR FIT | Pets hit harder near the owner; the animal's genes and mood should count, not the owner's belt | Leader bonus ruled out (D486) | none |
| LC161 | POOR FIT | Armour by pack size | the same | none |
| LC162 | POOR FIT | A bone when the pet dies | The carcass keeps the meat: `CarcassEntity.java` (BL 4335) | none |
| LC163 | POOR FIT | Pay by kills for a new pet | DNA work pays (F1.x) | none |
| LC164 | POOR FIT | Gliding belt | none | none |
| LC165 | POOR FIT | Bonus in the air | none | none |
| LC166 | POOR FIT | Less fall while gliding | none | none |
| LC167 | POOR FIT | Lines at wing tips; no flying animal in Beta | R-later | none |
| LC168 | POOR FIT | Harmful line behind a belt | none | none |
| LC169 | POOR FIT | Belt loot | none | none |
| LC170 | POOR FIT | Shares item XP | none | none |
| LC171 | POOR FIT | Takes the player's XP | none | none |
| LC172 | SAME | Small parts add up and are not lost | DNA in hundredths: `DriveData.percentHundredths` | none |
| LC173 | POOR FIT | Loot anywhere | none | none |
| LC174 | POOR FIT | Boot full of fluid | Sequencer tank | none |
| LC175 | POOR FIT | Runs on water; the frog and chicken lines of the gene list have other gains | F2.20 list (BL 7775-7906) | none |
| LC176 | SAME | Speed changes in steps, not with a jump | Start-up and braking (F2.1, audit 520); C2 slows in a line | none |
| LC177 | SAME | Bucket that asks for the right to build | Vanilla bucket; `SynthesisTask.takeWaterBucket` | none |
| LC178 | SAME | Pipes of other mods fill the tank | `SynthesisTask.waterTank` | none |
| LC179 | SAME | The tank shows its level | Synthesis tab levels (F1.6) | none |
| LC180 | SAME | A run builds up its speed | Start-up of body speed (F2.1) | none |
| LC181 | POOR FIT | Harder to hurt at a run | none | none |
| LC182 | POOR FIT | Sparks at a turn; the turn is limited by the body instead | Turn rate rules (F2.1, D757) | none |
| LC183 | POOR FIT | No slow ground | `PathCosts.java` | none |
| LC184 | SAME | A leap at the prey | Pounce of the Velociraptor with its own clip (D709; clip `pounce` is in `velociraptor.animation.json`) | none |
| LC185 | SAME | Dust where it lands | BL 6955 | none |
| LC186 | POOR FIT | Each jump hits harder | none | none |
| LC187 | SAME | Meat from a kill | Carcass and harvest: `CarcassEntity.java` (BL 4335) | none |
| LC188 | POOR FIT | Food heals more | none | none |
| LC189 | SAME | The pack helps the owner | Defend order R04; pack hunt F2.19 | none |
| LC190 | POOR FIT | Better piglin trade | none | none |
| LC191 | SAME | A large animal gives more | The meat pool follows the species' hunger and the growth (BL 4251) | none |
| LC192 | POOR FIT | A blood frenzy counter | Hunger and aggression gene drive it (D709) | none |
| LC193 | POOR FIT | Stronger in water; no sea animal in Beta | R06 | none |
| LC194 | POOR FIT | Shock rings round the player | Fences F3.2 | none |
| LC195 | SAME | One shock per contact, not twenty | audit 622 (BL 9267) | none |
| LC196 | POOR FIT | A spark that runs through a herd | Fence hits who touches it | none |
| LC197 | POOR FIT | Charged fists | Taser in the gun spec (F4.7, parked) | none |
| LC198 | POOR FIT | Lists of who was hit on an item | none | none |
| LC199 | POOR FIT | Stored shots when hurt | none | none |
| LC200 | SAME | The shot aims ahead of a runner | Spit aims ahead (D1041, audit 895) | none |
| LC201 | SAME | Each gain has its price | Trade-offs of the genome: `GenomeRisk.java:121` | none |
| LC202 | POOR FIT | High ground hits harder | none | none |
| LC203 | SAME | Brave against larger prey in a pack | Threat numbers of a pack (F2.19, audit 233) | none |
| LC204 | POOR FIT | Hit in the beat | none | none |
| LC205 | POOR FIT | Stand still and be safe. The film's idea, but the lead moved it out of Beta | "Movement-based vision" is Unassigned (BL 11723) | none |
| LC206 | POOR FIT | Loot that can vanish | none | none |
| LC207 | SAME | Hunger weakens | Harmful needs line (feature spec 2056), wounds pause (D707) | none |
| LC208 | POOR FIT | More young, then the parents die | Clutch size and rest (F2.22) | none |
| LC209 | POOR FIT | XP for greed | none | none |
| LC210 | POOR FIT | A ring that does not come off | none | none |
| LC211 | SAME | Nothing is swapped without a word | Upgrade slots give the old part back: `UpgradeInstaller.java:55` | none |
| LC212 | POOR FIT | Stillness record | with LC205 | none |
| LC213 | POOR FIT | A wire made of entities | Wires are blocks with a drawn line (F3.2) | none |
| LC214 | SAME | A thin line hits exactly | Wire contact in F3.2 (F25) | none |
| LC215 | SAME | Zigzag light at the wire | audit 747 | none |
| LC216 | SAME | A link survives a reload | Id for the client, UUID in the save: `CarcassEntity`, vehicles F4.3 | none |
| LC217 | POOR FIT | Jumps to near targets | none | none |
| LC218 | POOR FIT | The same, at once | none | none |
| LC219 | POOR FIT | Water makes a shock stronger; the fence is 1:1 with 1.12.2 | F3.2 parity table (BL 9100-9160) | none |
| LC220 | POOR FIT | One packet for all homing shots | No homing shot in the plan | none |
| LC221 | POOR FIT | A gas cloud that stays. Vanilla's cloud entity does the same work with no new class | `BodyHits.java` lets vanilla clouds reach each body part | C2, open question on gas |
| LC222 | IMPROVE | The dose grows while the animal stands in the gas | none | C2: `withDart` takes any amount of points |
| LC223 | POOR FIT | Mist that ends with its cloud | Vanilla cloud | none |
| LC224 | SAME | The owner is found again after a reload | Vanilla projectile owner; F4.5 dart | none |
| LC225 | POOR FIT | A false player | none | none |
| LC226 | POOR FIT | The false player strikes | none | none |
| LC227 | POOR FIT | The false player blows up | none | none |
| LC228 | SAME | One member works for all | Herd leader does the shared work: `GroupManager` | none |
| LC229 | POOR FIT | 600 particles at once | Budgets in F2.14 | none |
| LC230 | POOR FIT | Drops fly to the player | Vanilla pickup; `FossilPouchPickup.java` | none |
| LC231 | SAME | A found piece goes into the right bag | `FossilPouchPickup.java` | none |
| LC232 | POOR FIT | Growing XP balls | none | none |
| LC233 | POOR FIT | Bursting XP bottle | none | none |
| LC234 | POOR FIT | Blocks jump up at a stomp. It looks strong, but each block is an entity; dust and the ring do the work | Ring and dust (BL 8171, 7020) | none |
| LC235 | POOR FIT | The same with harm | the ring hits once (BL 8171) | none |
| LC236 | POOR FIT | A copy of the same | none | none |
| LC237 | POOR FIT | Leaves that fly at you | none | none |
| LC238 | POOR FIT | A healing ball | Healing by food and rest | none |
| LC239 | POOR FIT | A harming ball | none | none |
| LC240 | POOR FIT | A dart that steers itself takes the aim away | Dart flies like an arrow (gun spec 124) | none |
| LC241 | POOR FIT | A blade that bounces | none | none |
| LC242 | SAME | A blob that flies in an arc | Spit projectile F2.24 | none |
| LC243 | POOR FIT | Bouncing spark | Fence sparks fall (D330) | none |
| LC244 | POOR FIT | A ball that waits, then shoots | none | none |
| LC245 | POOR FIT | A force dome | Fences F3.2 | none |
| LC246 | POOR FIT | Exact bounce | Ground chips bounce once (BL 6920) | none |
| LC247 | POOR FIT | Mines | none | none |
| LC248 | POOR FIT | Mines that join to a web | none | none |
| LC249 | SAME | You see if a line is live or was touched | Lamp and glow states (F3.2, D1004) | none |
| LC250 | SAME | Nothing blows up because a chunk unloads | `EggShellEntity.java:117`, `Companion.java:394` | none |
| LC251 | SAME | The ring grows step by step | 1 block per 2 ticks (BL 8171) | none |
| LC252 | POOR FIT | Stars that bounce | none | none |
| LC253 | POOR FIT | Ribbon behind a dart; a dart is small and quick and stays in the skin | Stuck arrow layer (D764) | none |
| LC254 | POOR FIT | Tags of an accessory mod | none | none |
| LC255 | POOR FIT | Slots of an accessory mod | none | none |
| LC256 | POOR FIT | The same | none | none |
| LC257 | SAME | One hook adds the loot, data decides | Loot functions in the ore tables; inject pool F4.1 | none |
| LC258 | SAME | Other mods know our meat | `#minecraft:meat`, `#c:foods/*` (D962) | none |
| LC259 | SAME | Furnace, smoker, campfire | Fire cooks the meat (D962, BL 4247) | none |
| LC260 | POOR FIT | Teeth to gold | Special pieces give 1.5 times the DNA (BL 921) | none |
| LC261 | SAME | One tag per idea | `J/registry/TagInit.java` | none |
| LC262 | NUBLAR BETTER | No goals and no recipes | F1.12: advancement tree and data recipes (BL 3665) | none |
| LC263 | FAULT | Took away another mod's flight | Not applicable: Nublar grants no abilities | none |
| LC264 | FAULT | Not even `/kill` worked. Rule for F4.5: a caged, sleeping animal must still die by `/kill` and in the void | F4.5 not built; `/kill` on the cage is in its acceptance (audit 236) | F4.5 rule |
| LC265 | FAULT | Only the client stood still. Not in the plan | Sleep uses `isImmobile()` on the server (audit 769) | C2 keeps it |
| LC266 | FAULT | New model for each star and frame. Not found | Models are cached by GeckoLib | none |
| LC267 | FAULT | Real time on the server. Not in Nublar | Game time and `ClientClock`; `nanoTime` only measures herd work | none |
| LC268 | FAULT | First load came too early or too late. Not in Nublar | Stamps in place of `tickCount %` for player times | C2 uses stamps |
| LC269 | FAULT | One packet for each spark. Not in Nublar | Few, batched `sendParticles`, for example `MachineBlockEntity.java:980` | none |
| LC270 | FAULT | Client and server used two speeds | Not found: shared rules in `common` | none |
| LC271 | FAULT | A long list saved each tick. Not in Nublar | `IncubatorBlockEntity.writePercent` | C4 writes at 8 blocks |
| LC272 | FAULT | Sparks from the server | as LC269 | none |
| LC273 | FAULT | The animal was lost with its item. Not in the plan | The cage is an entity; the animal is its passenger (D849-D855) | none |
| LC274 | FAULT | Made an animal each second to heal it. Not in Nublar | The Edit preview keeps one animal: `PreviewSubject` | none |
| LC275 | FAULT | Searched the bag in each frame. Not found | No bag scan in client code | none |
| LC276 | FAULT | An item changed each tick. Not in Nublar | as LC271 | none |
| LC277 | FAULT | Each hit searched all players' bags. No bag search in Nublar, but each animal looks at each player of its dimension every tick, for a spectator, a fishing hook or a spin attack | `BodyHits.java:143` | Cheap checks; measure at 100 animals and many players before a change |
| LC278 | FAULT | Movement state on an item. Not in Nublar | Entity data | none |
| LC279 | FAULT | Read 130,000 blocks at one hit. Not found; large leaf work waits in a queue | 8 units per tick (BL 4656) | none |
| LC280 | FAULT | Healed on both sides. Not in Nublar | Needs and regen run on the server: `DinoNeedsUtils.java` | none |
| LC281 | FAULT | Values set again each tick. Not in Nublar | Set only at a rebuild: `DinoNeedsUtils.java:357-398` | none |
| LC282 | FAULT | Seconds taken as ticks. Not found | Names carry the unit: `runTicks`, `synthesisMinutes` | none |
| LC283 | FAULT | Half a second became none. Not found | Ticks are whole; rounding in one place | none |
| LC284 | FAULT | The client chose the damage. Not in Nublar | as LA203: no damage in `J/network/c2s` | none |
| LC285 | FAULT | A bonus could reach 100 %. Not in Nublar | Slider ±30 %; risk stops at 100 %: `GenomeRisk.java` | none |
| LC286 | FAULT | Compared names in place of things. Not found | Tags and registry holders | none |
| LC287 | FAULT | Changed every value of the player. Not in Nublar | Own list of attributes | none |
| LC288 | FAULT | Asked every animal for one ring. Not in Nublar | Work sits in `Dinosaur` itself | none |
| LC289 | FAULT | New colour object per particle. Small risk only | Particle options are made per puff, few per step (F2.14) | none |
| LC290 | FAULT | 600 packets for one burst. Not in Nublar | Splash from one packet with a seed (audit 117) | none |
| LC291 | FAULT | Cost grew with the square of the mines. Not in Nublar | Herd work once per herd: `GroupManager` | none |
| LC292 | FAULT | A shot lost its target at a reload. Rule for the dart: it needs none | F4.5 | none |
| LC293 | FAULT | Dead classes in the jar. Nublar has a few, and the plan lists them | BH.1 list (BL 10836) | none new |
| LC294 | FAULT | The same loop twice. Not judged as a fault in Nublar | Shared bases: `MachineTask`, `MachineBlockEntity` | none |
| LC295 | FAULT | Each drop looked for a player each tick. Not in Nublar | Pickup on touch: `FossilPouchPickup.java` | none |
| LC296 | FAULT | One name twice in a list. Not found | `ReferenceReport.java` checks references | none |

## Tally

| Verdict | LA | LC | All |
|---|---|---|---|
| TAKE | 3 | 5 | 8 |
| IMPROVE | 12 | 9 | 21 |
| SAME | 90 | 79 | 169 |
| NUBLAR BETTER | 4 | 3 | 7 |
| POOR FIT | 93 | 166 | 259 |
| FAULT | 33 | 34 | 67 |
| **All** | **235** | **296** | **531** |

## Faults found in Nublar

Each was read in the code. None was reproduced in a running game.

### N1. Eggs that die in the Incubator are missing from the drive's "Failed" count

- **Where:** `J/block/entity/IncubatorBlockEntity.java`. `finishEgg` (:637) and `eggStalled` (:760) call `killEgg` (:656). `killEgg` puts a cracked egg in place and writes nothing to the ledger. The only caller of `HatchLedger.recordFailedEgg` is `J/entity/dinosaur/PlacedEggEntity.java:503`.
- **What the player sees:** an edited egg dies in the Incubator, but the Sequencer's card still shows the old "Failed" number. The clone also does not count toward the next edit slot.
- **Rule:** a failed egg counts the same as a hatch (D304; BL 1449 and 2974).
- **Fix:** in `killEgg`, before `replaceEgg`, read the genome from `eggStack(place)` and call `HatchLedger.recordFailedEgg(server, genome)`. Catch `ArithmeticException` and log it, as `PlacedEggEntity` does. A GameTest with a genome of certain failure expects `Failed` to go up by 1 when the drive is in the Sequencer again.

### N2. The Debug Stick changes herds for any player who holds it

- **Where:** `J/item/DebugStick.java`, `interactLivingEntity` (:112). The info dump asks `mayRead(player)` (:136). The off-hand use (herd visuals) and the sneak-use (`DebugFlags.fixedTravelSpacing`, one switch for the whole server) come before it and ask nothing.
- **What the player sees:** a survival player with the stick sneak-clicks one dinosaur, and every herd on the server walks with another spacing. It stays so until someone clicks again or the server restarts.
- **Fix:** test `mayRead(player)` in both branches. Low weight: the stick is a developer item, and F1.12 moves it to the operator tab (audit 485).

### N3. The Fossil Pouch dips in the hand at each fossil that it picks up

- **Where:** `common/src/generated/resources/assets/projectnublar/items/fossil_pouch.json` has no `hand_animation_on_swap`, and `FossilPouchItem.insert` writes the container component. In 26.2 `ItemInHandRenderer.shouldInstantlyReplaceVisibleItem` (:608) ignores only components that ask for it, and only `damage` does (`DataComponents.java:117`).
- **What the player sees:** with the pouch in the hand, each picked-up fossil makes the hand go down and up again, as if the player changes the item.
- **Fix:** in `ModModelProvider.java:220`, give the pouch `new ClientItem.Properties(false, false, 1.0F)` through `itemModels.itemModelOutput.accept(item, model, properties)`. Side effect: the pouch also appears at once, with no raise, when the player switches to it. The dart gun (F4.5) keeps its darts in a component of its own: build that component type with `.ignoreSwapAnimation()`, which has no side effect.

### Known already, not new

- `NORMAL_CACHE` in `J/block/api/geometry/MathUtils.java:121,133` grows without a limit. The plan has it (BL 9108).
