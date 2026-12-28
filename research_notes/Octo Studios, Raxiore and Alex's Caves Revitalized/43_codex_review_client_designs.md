# Codex review — client, systems, GUI, movement, world and water

**Verdict — keep the research, revise the designs before implementation.** There are worthwhile optimizations here, especially the fossil search, shared animation timing, bounded particle work and GUI rendering. The main problems are in integration, saved state, gameplay correctness and tests that exercise isolated helpers without exercising their proposed callers.

I reviewed the five requested files with three specialist reviewers and checked their findings against the supplied sources.

**Evidence key**

- **✓ Checked in the code** — directly established from the supplied source, design, test or plan.
- **? Suspected** — credible integration or runtime fault requiring an implementation or game test.
- `BL` means `docs/plan/engineering-backlog.md`. Numbered files refer to the supplied research directory. `Report` means the compact Octo Studios, Raxiore, ACR and SAURAMAX report. `MC` means the supplied vanilla 26.2 sources.

The findings are ordered by severity. Costs are calculated bounds unless explicitly identified as measured.

## 1. Critical — broken gameplay, saves and integration

- **✓ 33:1330–1341, C2 — An awake dinosaur darted inside a closed cage never falls asleep.** Only `advanced()` creates `sleepUntil` at 33:1039–1046, but the cage explicitly skips it. This breaks BL:10677,10716–10721. Advance the drug until sleep begins, then freeze the sleeping state.
- **✓ 33:1340–1341, C2 — Opening a cage early leaves the animal asleep.** `advanced()` retains an unexpired sleep at 33:1039–1041. BL:10679,10691 requires waking on successful release or cage destruction. Clear sedation explicitly after verifying the exit.
- **✓ 33:1336–1341, C2 — Caged animals continue ageing and consuming needs.** MC `LivingEntity.java:3058–3064` suppresses movement through `isImmobile()` while Nublar `Dinosaur.java:3082–3089,3105–3124` still advances its systems. BL:10693,10723 requires frozen clocks. Suspend and rebase those clocks across saves while retaining body-part updates.
- **✓ 33:1007–1019,1035–1048, C2 — Unloading can extend sedation or let one dart immediately resedate a recovered animal.** Sleep starts from observation time, and `isFalling()` retains expired state until advancement. BL:10695,10725 requires the original expiry. Normalize before hits and loads, derive expiry from `fallsAt`, and discard elapsed states.
- **✓ 34:645–653, E2 — Switching machines can silently lose a genome edit.** `EditCandidate.java:423–427,441–451` queues changes during Apply, `SequencerScreen.java:1025–1037` flushes on close, but `MachineScreen.java:199–201` switches directly and `SwitchMachineTabPayload.java:85–86` closes the menu. Flush before either keyboard or mouse switching and test a delayed Apply response.
- **✓ 33:50–58,804–818, C1 — The strand board has no complete client synchronization.** `SequencerMenu.java:343–368` currently sends Edit state, while `ProjectNublarFabric.java:163–164` and `NeoForgeModEvents.java:48–49` register distinct clientbound payloads. A second viewer or reconnecting player cannot reliably reconstruct the running board. Send the authoritative run, progress and frozen risk on open and change.
- **✓ 33:512–548,809–815, C1 — A delayed strand move can penalize the next synthesis run.** The request identifies a menu, gap and fragment, although `SequencerBlockEntity.java:514–543,551–556` permits cancel and restart in that menu. Include and validate the run identity before counting a try.
- **✓ 33:808–818, C1 — The proposed ownership of strand progress is inconsistent.** The block entity changes `strand`, while `SynthesisTask` creates, saves and scores it. The player can solve a board whose result never reaches the syringe. Give `SynthesisTask` sole ownership and delegate mutations to it.
- **? 33:814, C1 — Old synthesis saves can reach a null genome.** `SynthesisTask.java:137–159` handles missing legacy genome information, while the proposed unconditional `genome.withStrandCheck(...)` dereferences it. Preserve the existing guard and clear strand state on successful completion as well as cancellation.
- **✓ 35:50–59, MV1 — The proposed movement integration does not compile as written.** `TurnCircle.java:32–39,113–114,122–165` exposes no `leastRadius()` and its `isRunning()` is package-private. Use `Dinosaur.isRunning()` at `Dinosaur.java:732–735` and the existing `turnDegrees()` calculations.
- **✓ 32:882,913, B3 — The head-pitch integration has the wrong Java type and vanilla semantics.** MC `Mob.java:757` returns `int`, whereas `reach()` returns `double`. MC `LookControl.java:35–55` uses that value as rotation speed. Keep the appropriate integer override and separately clamp actual upward and downward pitch before distributing it.
- **✓ 34:613–616,649, E2 — The tab constructor and rebuild instructions cannot be used literally.** `TabBarWidget.java:80–89` needs its dimensions during superclass construction, and `MachineScreen.java:156–161` discards the old widget. Construct the window through a delegated constructor and expose its saved offset before removal.
- **✓ 34:804–811, E3 — `this.needPulse` cannot be used in the existing static extraction method.** `HoverBoxOverlay.java:103` is static. Put the pulse state on the dinosaur provider and maintain separate state for mood and the two possible needs required by BL:7342.
- **✓ 34:1347–1354, E6 — The subtitle integration references inaccessible variables.** `KeyList.java:26` makes `LINE_HEIGHT` private, while `VehicleHud.java:202–220,255–261` separates the two drawing methods. Read the setting once in the caller, pass it to both and use the font's line height.
- **✓ 34:1400,1427,1455,1532, E7 — The damage edge cannot be called from all named screens.** Package-private `client.machine.HurtEdge` is inaccessible to `client.screen.GeneratorScreen.java:58` and `AdvancedGeneratorScreen.java:34`. Expose a single public client drawing entry point.
- **✓ 33:1712,1795–1796, C5 — The reveal passes a component to a string method and bypasses fitted text.** `SpeciesRow.java:50,105–130,207` already handles localized, fitted labels under D353, BL:12559. Decode the localized string and reuse the existing fitting path.
- **✓ 32:1725, B6 — The stated trail insertion point lacks the final animated bone position.** `DinosaurRenderer.java:491–499` starts submission before the relevant pose work, and `PosedBody.java:180–194,254–268,379–380` uses deferred pose processing. Capture the final transformed tip during pose preparation and publish a per-animal result without blocking the renderer.

## 2. High — decisions, combat, movement and player controls

- **✓ 32:1051,1441–1449, B4 — The camera shakes with Nublar's shake setting switched off.** Only vanilla Distortion Effects is consulted. BL:6888 D396 explicitly retains `client.screen_shake`. Check both settings.
- **✓ 34:1037–1039, E4 — Opening the proposed wheel stops normal walking and can clear held Use.** MC `Gui.java:256–259`, `KeyboardHandler.java:511,553–559` and `KeyboardInput.java:26–32` conflict with BL:11502,11542. Preserve movement input and handle physical release of the bound mouse button or key.
- **✓ 34:1037, E4 — A flick and release in one frame can select the previous order.** MC `MouseHandler.java:91–94,119,266–301,328–334` dispatches release coordinates before pending movement is processed at `Minecraft.java:1204`. Consume the final coordinates once, send one PICK and clear pending motion before recapturing the mouse.
- **✓ 34:306,348–355, E1 — The looked-at panel cannot reliably win at the lead's chosen ten blocks.** `HoverBoxOverlay.java:74–77,143–151` uses normal targeting, limited by MC `LocalPlayer.java:1265–1292` and `Attributes.java:28–30` to approximately 4.5 blocks. Add a client visibility ray over the panel range without changing interaction reach.
- **✓ 33:1103–1107,1332–1333, C2 — The slowdown is applied twice through the movement calculation.** `GroundSpeed.java:79–81` squares the effective speed contribution. A proposed 60% becomes approximately 36% at fixed input. Reuse `MassRules.java:199–205`'s attribute conversion, as `SwimTravel.java:152–155` already does.
- **✓ 33:859–861,1085–1094,1330–1333, C2 — Drowsiness can remain visually unchanged while the animal slows.** The immutable sedation object remains identical during most of the fall, although the stage changes with time. Compare the quantized stage independently and always remove the speed modifier on recovery.
- **✓ 33:929–933, C2 — The promised five-to-ten-second fall can exceed ten seconds.** A 1.08 size ratio gives a Brachiosaurus 216 ticks before polling delay. `MassRules.java:57–74`, `CloneRoll.java:642–651` permit larger animals. Clamp the deadline to 100–200 ticks and process the actual deadline.
- **✓ 33:837–847,853,1348, C2 — The design attributes unapproved numbers to the lead.** `lead-words.md:63,67` establishes five to ten seconds by weight and faster falls with extra darts. It does not establish exact species times or one second per extra dart. Mark those as proposed tuning values.
- **✓ 33:835,940–942,1225–1229, C2 — The overdose promise contradicts the formula and test.** The description says the second spare dart harms the animal, while thirteen darts are explicitly safe for an eleven-dart Brachiosaurus. Choose one safety rule and test every species against it.
- **✓ 33:867,1336 and 36:95,222–232 — Sedation has no authoritative lying-pose integration.** `DinoBodyRotationControl.java:59–60` tracks sitting/resting/rising, while `DinoAnimator.java:615–628` prioritizes actions. An immobilized animal can retain standing or combat presentation and incorrect bleeding activity. Share one sleeping state across animation, combat and movement.
- **✓ 33:867, C2 — `rest` alone does not describe the complete resting loop.** `ModelClips.java:251–270` and `AnimationChoice.java:44–45` distinguish entering rest from resting idle. Reuse the existing rest sequence and the available sleep animation where present.
- **✓ 35:28,44,50–54,1976, MV1 — The proposed call activates the longer turn ramp despite its stated off status.** BL:13273 D965 retains the existing acceleration relationship. Keep the current five-tick default until the change is approved.
- **✓ 35:126–137, MV1 — Reversing direction can exceed the current permitted turning rate.** With previous rate +10, allowed 2 and ramp 5, the method returns +9.2. This violates the running-circle constraints in BL:13427,13438 D1100/D1111. Clamp the reversal branch too, preferably within existing `TurnEasing.java:46–57`.
- **✓ 35:50–54 and 37:626–632,672–677 — A charging Triceratops can move and strike along a different heading from its eased yaw.** `Dinosaur.java:2659–2672` changes requested yaw, while G1 uses raw charge direction for movement and hits. Commit one authoritative charge heading for movement, body and collision.
- **✓ 35:66, MV1 — Lowering the turn threshold introduces stationary foot movement.** `DinoBodyRotationControl.java:128–137` and its test at `DinoBodyRotationControlTest.java:307–308` reject small corrections. BL:6006 requires pinned feet below the specified thresholds. Separate genuine turning intent from correction noise.
- **✓ 35:287,319–324, MV2 — The fixed rate limits discard species and hatchling tuning.** BL:5827 permits rates from 0.2 through a hatchling maximum of 3.5. The proposed 0.25–2 clamp also breaks the claimed 90° cycle for long clips. Use the existing size-dependent gait limits.
- **✓ 35:1894–1904, MV8 — The proposed 35° tight-ground rule changes exact planned behaviour.** BL:4563 requires a stop in tight ground, and `TurnGateTest.java:26–40` covers the current threshold. Keep this as an explicit gameplay proposal and change `BendBrake` and the tests together only if accepted.
- **✓ 32:583,610–616,2039, B2 — Body lean conflicts with D337.** BL:12529 defers lean until after Beta and after independent leg IK works. Keep approved turning behaviour and defer the roll component.
- **✓ 35:900,911–915, MV4 — The pupil logic contradicts itself and CO8.** It promises resting glances, then excludes rest, and picks the nearest player while 36:1673,1782–1789 selects a visible brain target. `DinosaurLookAtTarget.java:43–54` already consumes that target. Reuse it and retain D745's disabled default at BL:13003.
- **✓ 32:1715,1725, B6 — An attack without air-trail events has no specified start in the proposed caller.** BL:6924 already supplies a fallback from four ticks before impact through two after. Apply that fallback to confirmed hit times, including 31:929–941's right-side Brachiosaurus whip and the lead's safe left flank at `lead-words.md:63`.
- **✓ 32:2033 — Lighting every compatible slot conflicts with the approved Sequencer presentation.** BL:12459 D300 permits one glow at a time. Highlight the next appropriate slot using the existing hint mechanism.
- **✓ 33:62,823, C1 — The proposed default enables a gameplay-changing lab addition that still awaits approval.** D931 at BL:13220 preserves the existing synthesis workflow. Keep the strand game disabled pending the stated post-Beta decision.

## 3. High — animation, rendering, water and frame cost

- **✓ 35:437,450–465, MV3 — Running footsteps use the walk cycle.** The Brachiosaurus walk and run have different durations at `brachiosaurus.animation.json:522–524,1838–1840`. The proposed clock can therefore generate the wrong number of steps as well as wrong timing. Select the active gait's cycle and landing data.
- **✓ 35:454–459,666–680, MV3 — Swimming or otherwise moving dinosaurs can generate land tremors from their body centre.** `DinoAnimator.java:283–289,513–515` allows moving swimmers through `legsMove()`. Require grounded, living animals and use the landing foot's position.
- **✓ 35:461–462,486–505, MV3 — Drawing a frame mutates the footfall clock.** That conflicts with BL:6035 and 32:16. A phase correction can cross the same landing twice or skip it. Maintain one tick-owned unwrapped gait phase, including reverse movement and gait changes.
- **✓ 35:437,450, MV3 — The proposed second footfall mechanism duplicates planned infrastructure.** BL:5823,7095–7099 already defines shared gait timing, dominant clips, foot identities and one event per landing. Feed sound, dust, rings and B4 shake from that event.
- **✓ 35:440,699–700,750–764, MV3 — Dry ground costs up to 34,680 block reads per second.** An empty search forces another 17 × 17 × 6 scan every tick while waves exist. The stated maximum is about 1,700. Cache empty results and expire them normally.
- **✓ 35:634,677–680,708–740, MV3 — Water effects violate the shared budget and nearest-first rule.** BL:6927,7001 requires a configurable shared budget with zero disabling water sprites. This code spends a separate fixed sixteen in scan order. Submit candidates to the common allocator.
- **✓ 35:448,677–680,715–728, MV3 — A herd can discard the nearest warning and retain eight distant ones.** FIFO removal retains the newest eight, with up to 2,560 distance calculations and square roots per tick. Keep the best nearby waves and reject cells with squared-distance bounds before calculating strength.
- **✓ 35:439,565,587–590,874, MV3 — A 32-block warning becomes invisible beyond approximately 27.5 blocks.** The threshold removes the remaining signal, despite the lead's 32-block answer at `lead-words.md:63`. Preserve a detectable outer band or revise the claimed range.
- **✓ 35:724–778, MV3 — Cached water can produce rings after removal or beneath obstructions.** Source water includes waterlogged blocks, and the cauldron path skips the upper-block test. MC `SlabBlock.java:59–63,102` and BL:6927 establish the problem. Revalidate the surface and clearance before emission.
- **✓ 35:740,894, MV3 — The vanilla fishing particle cannot satisfy the finished ripple requirements.** MC `WakeParticle.java:10–51` and `SingleQuadParticle.java:41–47` provide a camera-facing particle. BL:6980–6981 requires flat, biome-coloured water effects. Keep fishing only as a temporary diagnostic.
- **✓ 32:1370–1375, 35:689–703 and 34:311 — Static client state survives some dimension changes.** MC `ClientPacketListener.java:1255–1275` can replace a level directly. Old waves, entity IDs and panel claims can appear in another world. Reset on level identity changes using both loaders' existing client lifecycle hooks.
- **✓ 32:70–87, B1 — The tail combines the previous rendered animation point with current tick gait.** `RestartableAnimationController.java:321–322,494–531` advances through rendering, while `LegClock.java:19–36` owns tick progress. Hidden animals and gait changes can produce phase jumps. Use the shared tick gait phase.
- **✓ 32:109, B1 — Taking the fractional part of `ageInTicks` loses a partial tick of exactly 1.** MC `EntityRenderer.java:170` and `DeltaTracker.java:107–111` permit that sample. Use the actual render partial tick to prevent endpoint snapping.
- **✓ 32:294,718, B1/B2 — The new animation state lacks the required restart wiring.** BL:6036 D397 covers teleports, re-entry, zero weight and missed updates. `DinosaurRenderer.java:229–238` and `FarPose.java:105–115` already supply visibility information. Reset both layers through that path.
- **✓ 32:96–100,317–324, B1 — Zero-weight animals still request tail snapshots.** BL:6031 forbids bone work at zero weight. Four joints across 100 rendered animals mean up to 400 unnecessary snapshot accesses per pass. Exit before walking the bone list.
- **? 32:21,43,615–616,753, B1/B2 — Individually valid rotations can exceed the combined tail budget.** BL:6060–6066 requires proximity to hit parts and exclusion from legs and ground. Apply the final constraint after wave, lag, bend and authored pose composition.
- **✓ 32:50,145–158, B1 — The proposed species configuration is ignored.** `TailWave` uses a fixed registry-path map regardless of the optional data block. Load wave settings through the existing species projection and retain measured phase constants separately.
- **✓ 32:1059,1386–1421, B4 — Distant roars cannot reliably shake with the sound.** BL:7124,7128,7157–7159 supports untracked sources and delayed playback, including fourteen ticks at sixty blocks. The proposed API requires a live entity. Use the sound event's source identity, position and scheduled time.
- **✓ 32:1059,1605, B4 — The event coverage and duration exceed or omit existing decisions.** BL:6882–6891,6983 covers the current roar duration and other impacts, while the proposed callers name footsteps and roars only. Route stomp, ram, landing and fall through the same mechanism and retain D324 until revised.
- **✓ 32:1197–1207,1314, B4 — Distant events can evict strong nearby shaking, and opposite roar directions produce identical weighting.** Age-based replacement and `Math.abs` erase those distinctions. Retain strongest active contributors and preserve signed direction for directional feedback.
- **✓ 32:1216–1220,1325–1329, B4 — An interrupted roar can continue growing louder visually.** A cutoff during the initial six-tick swell leaves the swell active. Capture the current envelope at interruption and fade from that value.
- **✓ 32:1053,1259–1296,1306–1329, B4 — The cost estimate understates per-frame work.** Separate tilt and roll passes evaluate up to 32 source contributions and sixteen exponentials. Compute both axes together and reuse envelopes and direction calculations.
- **✓ 32:1615–1621, B5 — Fitting carried items costs substantially more than one division.** MC `ItemModelResolver.java:41–44` resets the render state, and `ItemStackRenderState.java:94–127` computes transformed bounds using temporary objects. At 100 carriers this can repeat 100 times per frame. Retain BL:6541's configurable scale until a stable-context cache is measured.
- **✓ 32:1717,1721,1742–1751,1793–1799, B6 — Twelve stored positions cannot retain six ticks at three accepted positions per tick.** High-frame-rate swipes lose history after approximately four ticks. Keep BL:6924's configurable point count and distribute samples across the intended lifetime.
- **✓ 32:1868–1871, B6 — The trail can follow the recovering limb after the strike.** `curve()` appends a fresh tip at full opacity after sampling stops. Freeze the final strike position and fade the stored trail independently.
- **? 32:1723–1725, B6 — The shared output buffer can become unsafe with deferred geometry collection.** `PosedBody.java:254–268,379–380` establishes deferred rendering. At 100 simultaneous swipes the design also permits 2,300 quads per pass. Capture immutable submitted geometry or use bounded per-frame storage and distance prioritization.
- **? 35:917,934–939,1002–1014, MV4 — Moving pupils can conflict with static eyeshine.** `EyeshineMask.java:90–91,170–175` and `DinoGlowLayer.java:42,103–124` retain the original luminous eye positions. Share the mask calculation and shift or suppress eyeshine consistently before enabling up to 100 extra passes.

## 4. Performance, world generation and lightweight techniques

- **✓ 35:1163–1181,1293–1299,1367–1396, MV5 — Keep the near-first fossil search.** Existing `AirSeek.java:59–85` scans the full shell. The proposed squared-distance bound and original tie ordering are useful. The supplied 2,400 synthetic searches support a search-level improvement, with whole-chunk performance still unmeasured.
- **✓ 35:1170,1186–1196, MV5 — Palette rejection is less effective than the design claims.** MC `PalettedContainerFactory.java:24,39`, `LinearPalette.java:40–65` and `GlobalPalette.java:21–22` permit unused air entries and conservative positive answers. Treat `maybeHas` as an optional rejection hint and measure actual rejected sections.
- **✓ 35:1186–1196, MV5 — The scratch implementation does not exercise the proposed production palette adapter.** Scratch `AmberOreFeature.java:144–175` lacks the override, while `AirSeek.java:56–58` defaults to true. Benchmark the real guarded world-generation path before attributing gains to palette skipping.
- **✓ 35:1553–1565, MV6 — The integration omits the per-period selection and breaks existing callers if the signature is replaced.** `VeinPick.java:36–50,95–115` and `VeinPickTest.java:63,168–185` use the existing signature. Preserve it, use `numberFor(period)` and bypass formation work entirely at strength one.
- **✓ 35:1541–1563,1595–1612, MV6 — The disabled feature still performs formation work as shown.** Nine candidate cells each perform three mixing operations. Skip all 27 when disabled and keep the original `nextInt` sequence to preserve D542 seed behaviour at BL:12882.
- **✓ 35:1595–1612, MV6 — A 3 × 3 search cannot guarantee the nearest freely positioned formation centre.** Near a cell corner, a second-ring centre can be closer than all nine candidates. Compare against a 5 × 5 reference, then prune by minimum possible cell distance.
- **✓ 35:1797–1805, MV7 — The ground cache can return the wrong floor.** Heights 64 and 67 share the key despite calling the reader with different exact heights. The bridge test at 35:1874–1877 only checks different bands. Cache a complete canonical band or include exact height.
- **? 35:1732–1738, MV7 — Sharing collision answers for ten ticks can give different species the same unsafe footing.** BL:4555, `BlockFilter.java:130–146` and MC `PowderSnowBlock.java:114–129` require context-sensitive treatment. Cache raw block information for a short period and apply species and moving-block rules afterward.
- **✓ 35:1732–1736,1761–1763, MV7 — The table already exceeds its 64 KB estimate.** Two 4,096-element long arrays consume 64 KiB before the reference array and cached results, making the minimum approximately 80 KiB with compressed references. One hundred quadrupeds require up to 2,000 lookups per solve. Measure hit rate and retained memory before adopting it.
- **✓ 33:861,1330–1334, C2 — The cost estimate omits attribute synchronization.** One hundred sedated animals produce 400 five-tick polls per second plus modifier updates. MC `Attributes.java:77–79`, `AttributeMap.java:26–30` and `ServerEntity.java:348–350` establish network cost. Quantize changes and measure transmitted updates.
- **✓ 33:1359–1361,1658–1664, C4 — Five checks per tick is an average, not a guaranteed peak.** Entity IDs and tick counts can align. One full trail also expands to 1,016 interpolated segments. Stagger by stable identity and cache the rendered line per received snapshot.
- **✓ 34:51,170–189,317–329, E1 — Panel cost excludes sorting and repeated projection work.** Twenty reverse-ranked nonoverlapping panels can require 190 sort comparisons plus 190 intersection tests. At 64, each pass can reach 2,016. Check the step before scaling and reuse `StatusDisplay.java:188–209,335,379`'s projection work.
- **✓ 34:400–488,1212, E2/E5 — The new scrolling implementation repeats existing GUI code.** `ListScroll.java:51–55,93–105,122–140` already handles spring motion, clamping, wheel input and revealing an entry. Extract its one-axis state and retain only tab-specific spacing and visibility rules.
- **✓ 33:1440–1460,1543–1549, C4 — Custom coordinate packing is unnecessary.** MC `BlockPos.java:74–84,110–114` supplies compatible packing and extraction. Reuse it to remove duplicate signed-coordinate logic.
- **✓ 33:817–818, C1 — The existing egg-risk calculation is the correct single integration point.** `DinoData.java:725–735`, `EggTooltip.java:188,207` and `IncubatorBlockEntity.java:643` already share that calculation. Keep the proposed reduction there and synchronize the server's actual reduction setting.

## 5. GUI, compatibility and remaining save faults

- **✓ 34:628–636, E2 — Tab scrolling will fail on several machine screens.** MC `AbstractContainerScreen.java:143–154` handles hovered-slot actions, while `SequencerScreen.java:751–756` alone forwards widget scrolling. Route tab-wheel events through `MachineScreen` before vanilla processing.
- **✓ 34:624–626, E2 — Translated tabs remain drawable outside the tab window.** `TabBarWidget.java:132–155` draws every tab. Apply scissoring and exclude nonvisible tabs from extraction.
- **✓ 34:516–523, E2 — With no represented open tab, traversal can skip the last tab.** `MachineMenu.java:394–410` and BL:3228 allow an open machine outside the first 32. Starting from −1 and iterating fewer than `count` misses index 31 in either direction. Handle the missing-open case separately.
- **✓ 34:100–107,311–337, E1 — Status coverage is resolved from the previous time window.** Sampling wall-clock time per machine splits frames and delays new focus. `MachineRenderer.java:916–924,943–948` separates extraction from submission. Collect one frame's candidates and resolve them before submitting that frame.
- **✓ 34:128–130,283–293, E1 — Panel 65 can cover the focused machine.** The overflow test explicitly accepts this despite `lead-words.md:65`. Reserve the focused panel and collapse excess panels to dots.
- **? 34:353, E1 — Filtering only the update loop can leave stale or null incubator rows.** `StatusDisplay.java:277–307,402–409,444,458` measures and draws every slot. `IncubatorBlockEntity.java:985–1021` already synchronizes egg occupancy. Use a compact visible index list for all passes and invalidate on occupancy change.
- **✓ 34:1073,1132–1137,1175–1181, E5 — Keyboard navigation skips the first search result.** Down from −1 in a six-column grid selects index five, or remains −1 for one result. BL:9625 requires selecting the first match. Handle the search field explicitly and reset selection on filtering.
- **✓ 34:1255,1276–1293,1336–1359, E6 — Six subtitles can overlap the driver key list.** MC `SubtitleOverlay.java:80–112` has no five-line maximum, and `VehicleHud.java:187–196` already adjusts narrow left-handed layouts. Reserve a separate horizontal area when space conflicts.
- **✓ 34:1383, E7 — The assumed two-hit-per-second limit is unreliable.** MC `LivingEntity.java:1217–1230` admits cooldown-bypassing damage and `LocalPlayer.java:348–361` responds to health decreases. Cap repeated brightening and use a steady edge during bursts or reduced motion.
- **✓ 34:1373,1450,1520, E7 — The damage edge is not guaranteed to draw over tooltips.** MC `Screen.java:107–112` and `GuiGraphicsExtractor.java:1155–1164` defer tooltips. Specify the actual drawing order and allow readable tooltips above the effect.
- **✓ 33:281–284,432–434,466–467, C1 — Malformed saved progress can award a perfect strand score.** With one gap and `filled=2`, the unrelated bit counts as a successful attempt. Mask or reject bits outside the valid gap count during decoding.
- **✓ 33:1085–1089,1132–1154, C2 — The sedation codec accepts invalid phase combinations.** Equal `enoughAt` and `fallsAt` can produce NaN during interpolation. `docs/java-best-practices.md:150–152` calls for bounded validation. Validate finite values, ranges, ordering and phase consistency.
- **✓ 33:865,929–947, C2 — Configuration values do not control the shown rules.** The implementation uses fixed constants for threshold, drain and sleep duration. Pass the validated server configuration into the rule factory.
- **✓ 33:1404–1417,1658–1664, C4 — A tracking trail lacks dimension identity.** BL:11701 already includes dimension in the park roster. Nearby coordinates across portals can become an impossible path. Clear the trail when the roster dimension changes.
- **✓ 33:1491–1494,1661, C4 — The save decoder allocates an unrestricted long array before truncation.** `LongStream::toArray` runs before the 128-point limit is applied. Decode through a bounded representation and reject incomplete pairs.
- **? 33:1791–1796, C5 — Variant or synthetic sequencing gains can identify the wrong reveal row.** `SequenceTabRules.java:115–141` permits different gain entry forms. Preserve `SequencePage.java:914–924`'s existing guards and identify the revealed row by species.
- **✓ 33:1727, C5 — Every fourth unrevealed character can remain stationary.** The time coefficient is `5 + place`, divisible by four at positions 3, 7 and 11. Use an odd per-position time increment so every unlocked character changes.

## 6. Original Alex's Caves — swimming and water effects

**Yes, Alex's Caves had already been researched.** The previous survey in `alexs_caves_dinosaurs.md:49,302,415` covers earlier dinosaur research. File 15 correctly treats the original water effects as a separate investigation. I checked those original sources again.

- **✓ 15:5,14, WA6 — Swimming is not shown exclusively through the tail.** `TremorzillaModel.java:537–548` and `HullbreakerModel.java:284–296` also animate body, head and flippers. Retain that observation for whole-body swimming coordination while preserving Nublar's existing swim clips and D742.
- **✓ 15:5,9, WA1 — Foam belongs to the wave entity, which has more than one originating caller.** `WaveEntity.java:210–216` and `OrtholanceItem.java:74–80` establish that a Deep One Mage is not the only source. Treat the particle as a general wave technique. I found no original swimming-animal foam emitter in the inspected paths.
- **✓ 15:9,18, WA1 — The source emission count scales with wave size.** `WaveEntity.java:210–216` generates five foam and five splash particles per scale iteration. One hundred unit-scale sources could request 500 foam particles per tick alone. Reuse the colour transition under Nublar's nearest-first water budget.
- **✓ 15:9, WA1 — Keep the inexpensive biome-colour transition.** `WaterFoamParticle.java:23–27,43–55` obtains water colour and interpolates toward it using simple arithmetic. Calculate tint once per emitted particle and use normalized lifetime for the fade.
- **✓ 15:10 and Report:154, WA2 — The compact report contradicts both the design and acceptance test.** BL:6990,7043 requires twelve to sixty-two mass-scaled drops and one sound. The report caps splashes at forty based on speed and width. Keep the mass counts, use entry speed for eligibility and stagger the emission.
- **✓ 15:10, WA2 — Twenty ticks is not a universal splash lifetime.** `BigSplashParticle.java:43–53,92–97`, `DeepOneBaseEntity.java:392` and `WaterBoltEntity.java:167` establish input-dependent lifetimes. Derive the delayed jet from normalized splash progress, as `SplashModel.java:45–50` does.
- **✓ 15:10, WA2 — Avoid copying the original splash rendering pipeline.** `BigSplashParticle.java:71–81` performs multiple passes and a batch flush. Many simultaneous entries would interrupt batching. Keep the staggered timing and use Nublar's existing particle submission.
- **✓ 15:10, WA2 — Vanilla already creates water-entry effects.** MC `Entity.java:1639,1658–1685` provides the entry path. Replace the qualifying dinosaur splash there to prevent duplicate drops and sounds, preserving slow-wading rules from BL:6990.
- **✓ 15:11, WA3 — Original water tremors provide useful surface-removal behaviour absent from MV3.** `WaterTremorParticle.java:30–40,61` checks whether water remains. Retain that lifecycle rule and use the proposed expanding wave with corrected caching.
- **✓ 15:12, WA4 — The submarine example is more specific than the summary suggests.** `SubmarineEntity.java:230–237` uses `BUBBLE_COLUMN_UP`, a propulsion threshold and a newly sampled count. Use a bounded emission count under the shared water budget for qualifying submerged swimmers.

The strongest water additions are the breast foam colour transition, staggered mass-scaled entry splash and coordinated expanding footfall ripples. None requires importing the original wave entity, its combat behaviour or the splash model.

## 7. Tests that pass without establishing their claim

| Mark and location | What the test misses | Smallest correction |
|---|---|---|
| ✓ Report:271–273 | The reported 368 passing tests explicitly exclude the `text` and `diff` integration callers. | Compile actual callers on both loaders before declaring integration ready. |
| ✓ 33:579–589 | The DNA pairing test executes zero assertions when no fragment fits. | Require exactly one matching fragment before checking bases. |
| ✓ 33:600–605 | The same-seed test compares fragments only. | Compare gaps, ordering and all fitting relationships. |
| ✓ 33:821 | A 40% donor genome does not universally mean 12% failure. `GenomeRisk.java:12–19,105–106` gives donor-specific risk. | Specify donor composition, edit count and expected uncapped risk. |
| ✓ 33:821 | Another player's menu ID can equal the sender's. MC `ServerPlayer.java:1329–1330` cycles per-player IDs. | Test stale run identity and a sender lacking the correct active menu. |
| ✓ 33:1190–1197 | The cage assertion checks a freshly sleeping flag without exercising a cage. | Test awake boarding, darting, long confinement, reload, early release and destruction. |
| ✓ 33:1218–1221 | The speed test checks a numerical factor without measuring ground travel. | Assert distance travelled under the real speed modifier. |
| ✓ 33:1234–1237 | The test named “drug does not wear off” explicitly asserts that the level dropped. | Rename it to test irreversible onset and separately verify drug decay. |
| ✓ 33:1252–1256 | The overdose test omits the Brachiosaurus counterexample. | Parameterize all species and size extremes. |
| ✓ 33:1767–1769 | Comparing two complete names allows stationary unlocked characters. | Check each still-unlocked position over successive changes. |
| ✓ 32:358,441–480 | The thigh-back test calculates a first harmonic, which need not equal the actual extremum. | Sample the authored interpolation and compare the true landing or extremum phase. |
| ✓ 32:367–371 | Summed joint angles do not establish final tip position or clearance. | Measure the transformed tip through the composed skeleton. |
| ✓ 32:976–982 | Equal opposite rotations do not establish a level tail in world space. `tyrannosaurus_rex.geo.json:24–27,1542–1545` uses different pivots. | Assert transformed head and tail positions. |
| ✓ 32:1478–1488 | The interrupted-roar test only checks whether a source exists after interruption at tick ten. | Interrupt during the swell and assert declining amplitude. |
| ✓ 32:1510–1528 | The direction and capacity assertions do not establish opposite roar bearings or strong-source retention. | Compare mirrored roars and an overcrowded mixed-distance herd. |
| ✓ 32:1683–1685 | A tall 0.2 × 3 × 0.2 item passes by longest dimension while its scaled width is only 0.04. | Test actual projected mouth-axis width and item orientation. |
| ✓ 32:1933–1945 | The frame-rate test ends at 3.1 ticks, before the six-tick history overflows. | Compare retained history and spatial length beyond six ticks at multiple frame rates. |
| ✓ 32:1962–1965 | `out[4]` checks a midpoint coordinate instead of opacity. | Check the opacity component at index seven. |
| ✓ 32:1999–2006 | The teleport test manually clears the trail. | Exercise the caller that should detect a teleport and trigger clearing. |
| ✓ 34:283–293 | The panel-overflow test approves an extra full panel over the focused machine. | Test a focused 65th arrival with overlapping candidates. |
| ✓ 34:355 | The second machine can be fourteen blocks away, beyond `NublarConfig.java:1620–1622`'s default twelve. No overlap can pass trivially. | Assert two visible, overlapping candidates, one dot and a changed winner. |
| ✓ 34:594–597 | The rebuild test merely clamps an offset inside one helper. | Rebuild `MachineScreen.java:156–187` during scrolling and check preserved offset and selection. |
| ✓ 34:1039 | The wheel test omits walking, rebound controls, release coordinates and click-release duplication. | Test real input routing and exactly one PICK. |
| ✓ 34:1359 | Three subtitles cannot establish the five-row assumption. | Render six or more distinct subtitles at narrow width and left-handed settings. |
| ✓ 35:213–216 | The turn test checks that movement increases without enforcing the instantaneous permitted rate. | Test abrupt speed-limit reductions during reversal. |
| ✓ 35:378–387 | The 90° gait test uses a steady unclamped example. | Exercise long clips, smoothing transitions and hatchling limits. |
| ✓ 35:836–843 | The frame-alignment test always supplies a zero phase correction. | Introduce a genuine correction across a landing and require exactly one event. |
| ✓ 35:864,874 | Crossing 31.5 blocks is tested independently of whether any visible ripple can occur. | Assert nonzero emission eligibility at the promised warning distance. |
| ✓ 35:894 | A single fishing particle over a cauldron does not establish surface orientation, budget, colour or removal. | Test particle properties, dry removal, occlusion and competing emitters. |
| ✓ 35:1199 | The relaxed full-shell read upper bound can pass with no useful pruning. | Preserve uniqueness and containment checks and add a strict near-hit read bound. |
| ✓ 35:1446–1451 | The section-skipping test counts total reads against a synthetic exact air index. | Record accessed section identities and test real palette false positives. |
| ✓ 35:1674–1685 | The fossil-formation test covers one line through the world. | Compare border and corner samples against a wider nearest-centre reference. |
| ✓ 35:1874–1877 | The bridge test uses different height bands and cannot expose aliasing. | Test heights 64 and 67 in both read orders, then block removal and reload. |

## 8. What is worth taking for performance

| Priority | Technique | Recommendation |
|---|---|---|
| 1 | MV5 near-first cave-wall search | **Keep.** Preserve deterministic ties and profile full chunk generation. |
| 2 | Shared gait and footfall events | **Keep.** One calculation for animation, sound, dust, footprints, shake and water. |
| 3 | Common nearest-first particle allocator | **Keep.** Enforce the existing budget across every water emitter. |
| 4 | Empty-result caching and squared-distance rejection | **Keep.** These directly remove avoidable MV3 work. |
| 5 | GUI clipping and visible-row submission | **Keep.** Reuse existing scrolling infrastructure and measure real draw counts. |
| 6 | Tick-owned procedural animation with early exits | **Keep.** Respect existing visibility, pose and reset infrastructure. |
| 7 | Ground sampling reuse | **Prototype.** Fix cache correctness and measure hit rate before retaining it. |
| 8 | Fixed-size trail and shake collections | **Keep with changes.** Prioritize meaningful sources and prevent frame-dependent history. |
| 9 | Dynamic item bounds and extra pupil passes | **Defer.** Current benefit does not establish the additional cost. |
| 10 | Fossil formations | **Keep disabled.** This is a gameplay distribution change requiring a decision. |

The previous `reports/Optimization and tech mod survey for Beta.md:25,28,177–184` remains relevant. The new findings strengthen the case for measuring world-generation reads, pose work, allocation, synchronization traffic and cache effectiveness separately.

## 9. Coverage and verification

### Read and checked

- All of `15_original_alexs_caves_water.md`, `32_designs_client.md`, `33_designs_systems.md`, `34_designs_gui.md` and `35_designs_movement_world.md`, including their embedded Java and tests.
- The lead's supplied answers, the compact report, repository instructions, project plan, Java guidance, art and GUI rules, and relevant feature specifications, backlog decisions and Art list rows.
- Relevant sections of designs 31, 36, 37 and 38, animation analysis 14, supporting research and ledger entries.
- Nublar dinosaur movement, animation controllers, pose processing, rendering layers, world generation, block filtering, synthesis, genome risk, machine screens, networking and shared GUI code.
- Fabric and NeoForge registration, client ticks, camera mixins, menu and HUD integration.
- Relevant supplied vanilla 26.2 sources, original Alex's Caves water particles, entities and swimming models, Relics input handling and earlier Alex's Caves and optimization research.
- The supplied scratch build's production wiring, compiled helpers and existing test results. The inspected suites include **42 client, 44 systems and 39 GUI helper tests**, plus movement and world-generation suites.

### Not reached or independently verified

- A complete second audit of every raw reference mod, every animation clip, every ledger row or all 3,077 original research entries.
- Full upstream GeckoLib internals and runtime compatibility with shaders, replacement renderers and other mods. The GeckoLib findings use Nublar's actual controller and rendering integration.
- The referenced machine mock-ups and unavailable concept directories. No artist asset audit was performed.
- Fresh Java compilation, Fabric or NeoForge GameTests, live save migration, multiplayer verification, visual playback or profiling at 100 animals. Existing scratch results were inspected without rerunning them.
- The local `graphify-out/` directory was unavailable. The connected graph was from an older repository state, so the findings were verified against current local sources. The Minecraft-modding MCP was unavailable, and the supplied 26.2 source tree was used directly.

**Changes made — none.** Only read-only inspection and review were performed. No files were edited or created, no downloads or builds were run, and no commit, push, merge, pull request or GitHub comment was made.