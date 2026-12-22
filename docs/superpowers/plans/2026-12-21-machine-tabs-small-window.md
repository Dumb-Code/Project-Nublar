# Machine tabs in small windows (D982, D983)

**State:** built and reviewed on 2026-12-21 (`7c4f90a6`), after the lead's "Build it". Both loaders' GameTests passed. The shared in-game round of 2026-12-21 passed (`MachineTabsClientGameTest`). The fix pass of the same day renewed the six golden pictures of the conduit tab scenes that showed the old look; no run has compared them yet.

**Goal, in game:** the tabs of linked machines are never cut off by the top of the window. They lie behind the machine's screen, so the screen covers their lower part. In a window with too little room above, the screen slides down to give them as much room as there is.

**Approved look:** `docs/mockups/2026-12-21-machine-tabs-behind-the-screen.png` (the lead picked C "stay on top, slide down", then: "the tabs need to sit behind the GUIs").

## What happens today

- The tabs are 20 px high and stand on the top edge of the screen frame. The open tab is drawn over the frame.
- A machine screen of height h needs a window of h + 40 GUI px. The smallest full window is 240 GUI px high.

| Screen | Height | Needs | At 240 px today | At 240 px with this plan |
| --- | --- | --- | --- | --- |
| Egg Printer | 230 | 270 | 5 px of a tab | 10 px |
| Fossil Processor | 222 | 262 | 9 px | 18 px |
| Sequencer | 199 | 239 | 20 px, all | 20 px, all |

- This is common: with the GUI scale on "Auto", a full screen of 2560 × 1440 or 3840 × 2160 is exactly 240 GUI px high. 1920 × 1080 is 270.
- The generators and the Fossil Pouch have no tabs. The Large Generator (F1.11b) is not a machine screen with tabs. No change there.

## Rules

1. **Place of the screen.** With c = (window height - screen height) / 2, the top edge is c when c is 20 or more. Else it is the smaller of 20 and (window height - screen height), and never above c.
2. The rule holds with and without tabs, so the screen does not jump when the first linked machine arrives. In a 240 px window a machine with no links stands 5 px (Egg Printer) or 9 px (Processor) lower than today.
3. **Behind the screen.** The tab row is drawn after the darkened world and before the machine's own art, in every window. The open tab no longer covers the frame. Its dark sprite and its place, 2 px lower, still mark it.
4. **Row.** The row's top is 20 px above the frame, but never above the window. Each tab keeps its shape and its drop (open 2 px, too far 3 px).
5. **Mouse.** A tab takes the mouse only where it shows: above the frame's top edge. The slots and buttons of the screen are never blocked by a covered tab.
6. The row shows nothing outside its own box, so a seventh tab that reaches past the frame ends at the frame's top edge too.
7. Tooltip, narration, click sound and the "Too far" tab stay as they are. No new texture.

## Task 1 (high; Astra builds, a fresh Opus reviews)

Rules: `docs/java-best-practices.md`, `.claude/rules/gui.md`. Run `graphify query` before a code search. No Gradle by the builder.

**Files**
- `common/.../client/machine/MachineScreen.java`: a package-private static `screenTop(int windowHeight, int screenHeight)` for rule 1. `init()` sets `topPos` from it right after `super.init()`, before the status bar and the tabs. The tab row becomes a widget that is not in the render list (`addWidget`). `extractBackground` draws it between the darkened world and `extractMachine`.
- `nublar-gui/.../widget/TabBarWidget.java`: rules 4 and 5. Its class text says that the row is drawn before the screen's art.
- `common/src/test/.../client/machine/MachineScreenTest.java`, a new `TabBarWidgetTest` beside it.
- Client scenes that hold the old place: `ProcessorScene` (the corner of the screen is counted from the middle of the window) and `MachineTabsClientGameTest` ("the active tab did not overlap the panel by five pixels"). Search for others that count `(screen.height - …) / 2` or a 5 px overlap.

**Steps**
- [x] Write the tests: `aTallWindowKeepsTheScreenInTheMiddle` (290 and 230 give 30), `aShortWindowGivesTheTabsAllTheRoom` (240: 230 gives 10, 222 gives 18, 199 gives 20), `aWindowOf256PxShowsWholeTabs` (230 gives 20), `aScreenTallerThanTheWindowStaysInTheMiddle` (200 and 230 give -15), `theRowNeverStartsAboveTheWindow`, `aCoveredTabTakesNoClick`, `aVisiblePartOfATabTakesTheClick`, `theOpenTabStandsTwoPxLower`.
- [x] Build the two classes.
- [x] Check in the 26.2 source, and write into the report, that the background is drawn before the slots, and that a widget outside the render list still gets clicks and narration.
- [x] Change the client scenes. In `MachineTabsClientGameTest`, add one picture at 427 × 240 GUI px for the Egg Printer and one for the Fossil Processor, beside the approved picture.

**Gate:** the agent gate and both loaders' GameTests, once. No client run: the two pictures join the shared in-game round. Golden pictures of the Processor screen are cut from the screen's own corner, so they stay valid when `ProcessorScene` uses the new place.

## Acceptance

- [x] At 240 GUI px, 10 px of each tab show on the Egg Printer and 18 px on the Fossil Processor, and a click on that part opens the machine.
- [x] No tab covers the frame of any machine, in any window.
- [ ] In a window of h + 40 px or more, the screens stand where they stand today.
- [ ] No slot, button or inventory row leaves the window at 320 × 240.

## Open for the lead

None. On the Egg Printer only the upper half of each icon shows at 240 px (the lead saw this in the picture). The tooltip names the machine.
