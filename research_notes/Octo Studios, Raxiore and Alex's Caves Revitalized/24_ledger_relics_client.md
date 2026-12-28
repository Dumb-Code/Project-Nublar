# Ledger: Relics client (LB-1 to LB-419)

One verdict per row of `06_relics_client.md`. The verdict is on merit. Where a plan decision also rules a row out, its D-number stands beside it.

- Paths: `C/` = `common/src/main/java/net/dumbcode/projectnublar/client/`; `S/` = `C/sequencer/screen/`; `W/` = `nublar-gui/src/main/java/net/dumbcode/projectnublar/gui/widget/`; `M/` = `nublar-gui/.../gui/motion/`; `gui/` = `nublar-gui/.../gui/`; other paths without a root start at `common/src/main/java/net/dumbcode/projectnublar/`.
- `P:n` = line n of `docs/plan/engineering-backlog.md`. "Gun" = `reports/Gun design spec for F4.7.md`.
- "none" in the Nublar column = no such thing in Nublar's code or plan that this review found. "Unassigned" = the Unassigned backlog list.
- FAULT = a fault of Relics. The column "Nublar today" says whether Nublar has the same class of fault. E-numbers are the designs in `34_designs_gui.md`; "fault n" is the list at the end.

| Row | Verdict | Why, in game terms | Nublar today | Goes to |
| --- | --- | --- | --- | --- |
| LB-1 | POOR FIT | A walk-in 3D store for stacks is a second inventory world; the lab keeps its goods in machine slots and pipes, and the body stands helpless while the camera flies | no such scene planned; machines hold real slots (`C/machine/MachineScreen.java:101`) | nothing |
| LB-2 | SAME | A slide or fade that turns round without a jump is right for every tab and pop-up | `M/ExactSpring.java:73` (new target from the present value and speed); `W/SlotPopup.java:124` | F1.10 done |
| LB-3 | NUBLAR BETTER | Half linear, half smooth is cheap, but starts with a jerk | `M/Easing.java` STANDARD and two emphasised curves | F1.10 done |
| LB-4 | POOR FIT | A colour fringe on the whole view for opening a screen makes some players sick and hides the paddock behind it. D491 and D355 rule it out too | none | nothing |
| LB-5 | POOR FIT | A free-flying camera needs an empty world to fly in; the animal preview is better turned by hand | `S/PreviewHand.java:19` drag turns, wheel zooms, right drag pans | nothing |
| LB-6 | SAME | While a screen is open the body does not act on the same keys. The order wheel is the one exception, where the player keeps walking | vehicle keys return 0 with a screen open, `C/vehicle/VehicleKeys.java:77`; order wheel P:11502 | R04 |
| LB-7 | IMPROVE | The click that opened something must not also pick in it. The order wheel opens on a held key, so it needs this guard | nothing written yet; plan P:11445 | R04, design E4 |
| LB-8 | IMPROVE | Sticky aim stops the choice flickering between two close targets: two raptors side by side, or two wheel slots | dinosaur box takes the nearer animal and lingers 10 ticks (P:7359), no stickiness between two; wheel not planned | F2.17 note, R04 design E4 |
| LB-9 | NUBLAR BETTER | The look costs no packet at all | `C/machine/HoverBoxOverlay.java:74` client only; P:7358 "No packet goes out for the look" | F2.17 |
| LB-10 | SAME | A scene closes on death, dimension change or when its block is gone | `machine/MachineMenu.java:458` stillValid; P:3412 screen closes when the machine is broken or the player leaves (D434) | F1.10 done |
| LB-11 | POOR FIT | A sphere sky for a room that does not exist | none | nothing |
| LB-12 | FAULT | A still mesh rebuilt each frame. Nublar does not do this: machine and body meshes are kept | `C/renderer/CubeMeshes.java`, `C/renderer/bake` | none |
| LB-13 | POOR FIT | One record for a colour theme is tidy, but each machine has its own drawn art, so there is nothing to recolour | machine art per screen, D513 (P:12774); families `TooltipFamily.java` | nothing |
| LB-14 | POOR FIT | An own offscreen target needs own render code on both loaders; vanilla's picture-in-picture path does previews | `S/PreviewPicture.java` | nothing |
| LB-15 | POOR FIT | 150 drifting motes behind a machine screen are decoration on approved looks. Bubbles in tanks belong to the machine model | tanks and beds are drawn by the machine's art, `C/incubator/PlantBed.java` | nothing |
| LB-16 | POOR FIT | Only useful with LB-15 | none | nothing |
| LB-17 | POOR FIT | A trail behind a moving item icon is decoration; one glow at a time is the screen rule | egg flight without trail, `C/incubator/IncubatorScreen.java:97` | nothing |
| LB-18 | SAME | Even scatter inside a ball: normalise and cube root. Known maths | scatter for herds uses floor cells, not a ball (P:4197) | nothing |
| LB-19 | SAME | An item that goes in is seen going in | egg picture flies slot to bed in 0.4 s, `C/incubator/IncubatorScreen.java:97,372` | F1.8 done |
| LB-20 | NUBLAR BETTER | A pulse hit again half-way must not snap; the exact spring keeps its speed by nature | `M/ExactSpring.java:73-98` | F1.10 done |
| LB-21 | SAME | Three buckets in a row read as one "+N", not three lines | `C/processor/ProcessorMessages.java:48` adds up the gain | F1.3 done |
| LB-22 | POOR FIT | Stacks that merge by themselves over seconds only make sense for floating items | slots merge at once by vanilla rules | nothing |
| LB-23 | SAME | Things of one kind must not move in step | animals start idle clips at their own offset, P:5270 "Half of a sleeping herd lies on its other side" | F2.10 |
| LB-24 | POOR FIT | Bounce path of a thrown icon: no such throw in the lab | none | nothing |
| LB-25 | SAME | A server correction eases in, no jump | vehicles carry the same idea in `C/vehicle/BodyMotion.java:142`; screens use springs | done |
| LB-26 | POOR FIT | Floating item models that face the player; machines show their content as real parts in the model | `C/printer/EggOnPlatform.java:213`, `C/incubator/EggsInNest.java:298` | nothing |
| LB-27 | SAME | A wider view when fast gives speed | a boost opens the view by up to 11 degrees under vanilla FOV Effects, P:10429; `C/vehicle/VehicleView.java:45` | F4.3 done |
| LB-28 | SAME | Nothing behind the camera or outside the view costs anything | `C/machine/MachineRenderer.java:1046` box test per frame | done |
| LB-29 | POOR FIT | An automatic glow around every item breaks the rule of one glow at a time | glow only on the next input, `W/NextInputGlow.java` | nothing |
| LB-30 | POOR FIT | Lines between stacks that will merge: no such merge | none | nothing |
| LB-31 | TAKE | A player bitten while a machine screen fills the view gets only the sound and a tilt behind the art. A red window edge tells it at once | none: no hurt cue in `C/machine/MachineScreen.java` | F1.10 follow-up, design E7 |
| LB-32 | SAME | A vignette without a texture is a few fills | speed disc drawn as strips, `C/vehicle/VehicleHud.java:46` DISC | E7 uses strips |
| LB-33 | FAULT | One draw call per item. Nublar submits through vanilla's collector and GUI batches | `C/machine/StatusDisplay.java:397` submitCustomGeometry | none |
| LB-34 | FAULT | Aim worked out in the draw code depends on fps. Nublar counts looks in the tick | `C/machine/HoverBoxOverlay.java:74` clientTick | none |
| LB-35 | POOR FIT | A portal wipe over the whole view for opening a lab screen. Own shader, ruled out by D309 and D355 too | pages slide 10 px and cross-fade, `S/SequencerScreen.java` | nothing |
| LB-36 | SAME | A window that grows out of the clicked slot shows where it came from | `W/SlotPopup.java:124` outline 0.3 s in, 0.2 s out (D312) | F1.4 done |
| LB-37 | POOR FIT | Windows the player resizes need art that stretches; lab screens are drawn at one size and fit 320 x 240 | `S/SequencerFrameLayout.java:18` narrow frame | nothing |
| LB-38 | POOR FIT | Disc to square mapping of floating positions: no floating positions | none | nothing |
| LB-39 | SAME | Shift, double click, number keys and drag must all work in own slots | menus use real vanilla slots, `machine/MachineMenu.java` | done |
| LB-40 | POOR FIT | Stacks larger than 64 held outside the cursor: Nublar has no oversize stacks | none | nothing |
| LB-41 | SAME | The creative inventory runs on the client and must not lose items | machine menus are never opened inside the creative screen; vanilla slots | done |
| LB-42 | SAME | A window over a slot closes when the slot changes | pop-up closes with its page, Esc top window first (P:3888) | F1.14 |
| LB-43 | POOR FIT | Random free spot for a floating stack | eggs lie on fixed or searched bed spots (`block/entity/IncubatorBlockEntity.java:104`) | nothing |
| LB-44 | SAME | What just arrived shows once | `C/incubator/IncubatorScreen.java:349` the new part of the bar is white during the arrival | done |
| LB-45 | NUBLAR BETTER | Text shrunk to fit becomes unreadable; cut text with the full text on hover stays readable | `gui/TextFit.java`, D353 P:3243 | done |
| LB-46 | SAME | The mod's tooltips use vanilla's tooltip style component, so other mods keep working | `TooltipFamily.java` styleId | done |
| LB-47 | POOR FIT | A 3D star field in a window is a backdrop for a screen nobody has here | none | nothing |
| LB-48 | IMPROVE | Big numbers grouped by the player's own language. Today the number groups are always with commas | `C/screen/GeneratorScreen.java:304` Locale.ROOT; `C/screen/AdvancedGeneratorScreen.java:195` | small: BH.1 language pass |
| LB-49 | TAKE | Labels take room nearest first and never lie over each other. A lab row needs this now, animal bars will need it later | none: every panel draws, `C/machine/MachineRenderer.java:942` | F1.10 follow-up, design E1 |
| LB-50 | SAME | Far panels fade out before they are too small | `C/machine/StatusDisplay.java:177` opacity, D819 P:12944 | done |
| LB-51 | NUBLAR BETTER | Details beside the thing looked at, always inside the window | `C/machine/HoverBoxOverlay.java:135` place | done |
| LB-52 | SAME | A refusal shows where the player looks: at the egg in the hand, not in chat | `C/incubator/IncubatorScreenRules.java:112` cue OK or FULL at the pointer | done |
| LB-53 | SAME | HUD parts lie under chat and tooltips. But one corner clash is open: subtitles over the vehicle HUD | `VehicleHud` above the hotbar, `neoforge/.../NeoForgeClientEvents.java:249`; clash see fault 1 | design E6 |
| LB-54 | NUBLAR BETTER | Looking at a machine shows its state | `C/machine/HoverBoxOverlay.java`: 5 ticks, faults in red, keys; lines rebuilt only on change | done |
| LB-55 | POOR FIT | Leaves from the corners while hidden: Nublar has no hiding rule for players that a HUD could show | no player stealth in the plan (tall grass appears only for looks, P:7358) | nothing |
| LB-56 | SAME | A HUD part draws only when it applies | `VehicleHud.extract` returns at once with no vehicle | done |
| LB-57 | FAULT | A dead file in the jar. Nublar has the same class: old widgets with no user | see fault 6 | BH.1 |
| LB-58 | POOR FIT | Teeth at the screen edges as a counter are a new HUD look for a number Nublar shows as wounds on the body | wounds and blood are on the animal, F2.16 | nothing |
| LB-59 | SAME | Two copies of one bonus do not add up by accident | upgrade slots take one tier per slot, `machine/MachineBlockEntity.java` | done |
| LB-60 | POOR FIT | Dark bands for a stunned player. Player effects use vanilla's blindness, nausea and slowness instead (D499) | P:8158 | nothing |
| LB-61 | FAULT | Fade in steps because the partial tick is missing. Nublar frames take the partial tick | `VehicleHud.extract` lerps with partialTick | none |
| LB-62 | IMPROVE | Hold a key, pick by direction, let go: an order in half a second while the player walks on | planned as a wheel with clicks, P:11445; walking stays on, P:11502 | R04, design E4 |
| LB-63 | TAKE | The pick needs no free mouse: small moves count, and the pointer cannot run away | none | R04, design E4 |
| LB-64 | SAME | No punch or block placed by the pick | a screen takes the clicks; P:11445 the use key is held back | R04 |
| LB-65 | POOR FIT | A spiral opening costs a third of a second before the player can read. Order wheel must be instant | none | nothing |
| LB-66 | NUBLAR BETTER | Waiting for the opening motion would delay the pick; motion never delays content here | `W/SlotPopup.java:136` content timing; E4 picks from the first frame | R04, design E4 |
| LB-67 | POOR FIT | A wheel that turns by itself makes a learned direction useless: "stay" must always be at the same place | six fixed slots, D782 | nothing |
| LB-68 | POOR FIT | Pages in a wheel; six orders fit one ring | six slots, D782 | nothing |
| LB-69 | TAKE | Wheel notches step round the ring, for players who cannot aim | planned only Tab and Enter, P:11445 | R04, design E4 |
| LB-70 | POOR FIT | Bounce and tilt of the picked card; the wheel closes on the pick, so nobody sees it | none | nothing |
| LB-71 | SAME | What cannot be used looks unusable | far tabs grey and lower, `W/TabBarWidget.java:50` (D475) | done |
| LB-72 | SAME | The name of the choice stands in words | plan: each slot has text and narration, P:11445 | R04 |
| LB-73 | SAME | Start, hold and end always come in pairs, also when the screen closes | vehicle keys forget presses when a screen opens, `C/vehicle/VehicleKeys.java` release | done |
| LB-74 | SAME | A click sounds on a pick | vanilla click in `W/TabBarWidget.java:186` | done |
| LB-75 | FAULT | The whole inventory scanned several times per frame. Nublar rebuilds texts only on change | `C/machine/HoverBoxOverlay.java:88` key check | none |
| LB-76 | FAULT | Dead parameter | none found of this kind in the live screens | none |
| LB-77 | TAKE | Hit areas larger than the picture. In a wheel the whole sector counts | none | R04, design E4 |
| LB-78 | POOR FIT | A registry of mini-games; Nublar has no research games, the machines work while the player is away | labs run by themselves, F1.15 | nothing |
| LB-79 | SAME | The item picture shows its state | `C/model/FossilTextureProperty.java`, `SyringeDonorProperty.java`, `TestTubeOverlayProperty.java` | done |
| LB-80 | SAME | One place where client parts are registered | `C/ClientRegistrationHolder.java`, `C/CommonClientClass.java` | done |
| LB-81 | POOR FIT | Eight extra layers on every player for worn gear; no worn gear planned | none | nothing |
| LB-82 | IMPROVE | Hold a key on an item to open its page: good once there is a guide to open | tablet field guide D727, P:11698, Unassigned; no item link in it | Unassigned: tablet |
| LB-83 | SAME | Works in the creative menu and in other mods' boxes | only needed with LB-82; vanilla slots elsewhere | with LB-82 |
| LB-84 | FAULT | Fifty text parts made anew per frame. Nublar keeps its lines | `C/machine/MachineTooltip.java:53` splits only for a new text | none |
| LB-85 | POOR FIT | Worn gear display | none | nothing |
| LB-86 | POOR FIT | Worn gear display | none | nothing |
| LB-87 | POOR FIT | Worn gear display | none | nothing |
| LB-88 | POOR FIT | Box models for worn gear | animals and machines use GeckoLib | nothing |
| LB-89 | POOR FIT | Crossed flat planes as glints; small effects here are sprites or particles | `C/particle/DustPuffParticle.java:13` | nothing |
| LB-90 | POOR FIT | An inside-out cube for a glass look; machine glass is part of the models | glass zone in `block/entity/IncubatorBlockEntity.java:907` | nothing |
| LB-91 | POOR FIT | Left and right gear | none | nothing |
| LB-92 | POOR FIT | A halo on a player; the tame crown and marks sit on the animal instead | mark overlay D747, P:11472 | nothing |
| LB-93 | FAULT | Models built in a layer and changed while drawing. Nublar changes render states only | `C/renderer/layer/DinoLayer.java` | none |
| LB-94 | SAME | One particle kind with its colour and size in the options | `particle/DustPuffOptions.java` | done |
| LB-95 | SAME | A puff that shrinks smoothly | `C/particle/DustPuffParticle.java:43` | done |
| LB-96 | POOR FIT | Marks through walls for hunting animals; the box round a broken fence already does this for a helper's click | marker boxes round a broken fence show through hills, P:9455 (audit 559) | F3.1 |
| LB-97 | FAULT | Blend state changed inside a particle. Nublar particles use vanilla's layers | `C/particle/DustPuffParticle.java` | none |
| LB-98 | SAME | Soft puffs that grow and fade: breath, dust | `DustPuffParticle`; breath planned F2.14 P:6912 | F2.14 |
| LB-99 | IMPROVE | The cloud's puffs end with the cloud. Venom mist and smoke should not hang on after their source | roar rings, mist and saliva stop with the clip, P:6903 | F2.14 has it for clips |
| LB-100 | FAULT | New objects per puff per frame. Vanilla's quad particle does not | `DustPuffParticle extends SingleQuadParticle` | none |
| LB-101 | POOR FIT | A manager for full-screen effects; none are allowed or needed (D491) | P:11738 | nothing |
| LB-102 | POOR FIT | Fringe on a roar. The camera shake does this job and has a switch | shake follows Distortion Effects, P:6888 | nothing |
| LB-103 | POOR FIT | Glitch on a status effect | vanilla effects, D499 | nothing |
| LB-104 | POOR FIT | Shader on damage; a red edge in machine screens is enough | E7 | nothing |
| LB-105 | POOR FIT | Switched off by its own author | none | nothing |
| LB-106 | POOR FIT | A post effect for one animal only is clever; Nublar has no cloaked animal in Beta | D491 | nothing |
| LB-107 | FAULT | New buffers per animal per frame. Nublar reuses its own | `C/renderer/CubeMeshes.java` keeps the meshes | none |
| LB-108 | FAULT | Effect time jumps with the frame rate. Nublar's screens use the clock | `S/SequencerScreen.java:342` nanoTime | none |
| LB-109 | POOR FIT | Shader glows; a glow sprite does the same on both loaders (D305) | `W/NextInputGlow.java` | nothing |
| LB-110 | SAME | Offset per object from its id | P:5270 half of a sleeping herd lies on its other side | F2.10 |
| LB-111 | POOR FIT | Shader lines | wires and helix have sprites, `S/HelixTrack.java` | nothing |
| LB-112 | POOR FIT | Bobbing pickup star | none | nothing |
| LB-113 | POOR FIT | Light rays from a falling star | none | nothing |
| LB-114 | POOR FIT | A copy of a player that acts by itself; no such mechanic. A frozen pose of an animal exists for far animals | `C/renderer/FarPose.java` | nothing |
| LB-115 | FAULT | Maps by entity id that never empty. Checked: Nublar's client maps are weak or cleared | `C/machine/MachineRenderer.java:230` and `network/c2s/SequencerPayloadChecks.java:28` are WeakHashMaps | none |
| LB-116 | POOR FIT | A spinning tooth as a drop; Nublar's items drop as vanilla items | vanilla item entity | nothing |
| LB-117 | POOR FIT | A flying leaf block as a projectile; no such attack | trees break by species config, no thrown blocks (P:4461) | nothing |
| LB-118 | POOR FIT | Blocks that jump up round a stomp are eye-catching, but each is a drawn block per frame and the ground looks broken; dust and shake carry a stomp | stomp planned with dust and shake, F2.14, P:6888 | nothing |
| LB-119 | SAME | A carrier that draws nothing | vanilla has an empty renderer | nothing |
| LB-120 | POOR FIT | A stretching ball; no such projectile | none | nothing |
| LB-121 | POOR FIT | Orbs in stages; vanilla experience orbs are used | none | nothing |
| LB-122 | POOR FIT | Spinning blade and growing spore | venom is a black glossy spit with its own art, P:8679 | nothing |
| LB-123 | FAULT | Models baked anew per frame. Nublar bakes once | `C/renderer/CubeMeshes.java` | none |
| LB-124 | SAME | A paused game stands still | machine poses come from the game clock, `util` ClientClock as in `C/machine/StatusDisplay.java` | done |
| LB-125 | POOR FIT | Worn gear follows the player's pose | none | nothing |
| LB-126 | POOR FIT | Worn boots | none | nothing |
| LB-127 | SAME | Glow parts of a body in the dark | `C/renderer/layer`, `C/renderer/mask/EyeshineMask.java`, `C/model/GlowMasks.java` | done |
| LB-128 | POOR FIT | Shaking wings on a belt | none | nothing |
| LB-129 | POOR FIT | Cape-like lag of a worn item | animal tail and neck lag is planned on bones, F2.11 | nothing |
| LB-130 | POOR FIT | A swinging pendant on the player; the same maths on an animal is in F2.11 | F2.11 head, tail and body motion | nothing |
| LB-131 | POOR FIT | Arcs round a pendant show charges; Nublar shows charges as wells | `W/SlotPopup.java` wells | nothing |
| LB-132 | FAULT | Models built in the draw call. Not in Nublar | `C/renderer/CubeMeshes.java` | none |
| LB-133 | SAME | A small shared base for renderers | `C/machine/MachineRenderer.java`, `C/renderer/layer/DinoLayer.java` | done |
| LB-134 | POOR FIT | Automatic aura behind each item icon; too many glows at once | tooltip families give the colour, `TooltipFamily.java` | nothing |
| LB-135 | POOR FIT | Override for LB-134 | none | nothing |
| LB-136 | POOR FIT | Drawing order for LB-134 | none | nothing |
| LB-137 | POOR FIT | A sky of its own for one worn item | vanilla sky | nothing |
| LB-138 | SAME | Even directions on a ball; known maths | not needed on the client | nothing |
| LB-139 | POOR FIT | Twinkle formula for own stars | vanilla sky | nothing |
| LB-140 | SAME | The part that matters, a fade that is the same at every frame rate, is already exact | `M/ExactSpring.java:98` | done |
| LB-141 | POOR FIT | Rules for an own sky | vanilla sky | nothing |
| LB-142 | POOR FIT | Rules for an own sky | vanilla sky | nothing |
| LB-143 | POOR FIT | Star figures from research graphs; charming, but Nublar has no research graphs | none | nothing |
| LB-144 | POOR FIT | Placement of star figures | none | nothing |
| LB-145 | IMPROVE | Every item of a list comes once before one repeats, with no stored shuffle. Good for quiet idle choices such as variant sounds | hurt and idle sounds vary by pitch only, D351 P:12557 | F2.15 note |
| LB-146 | POOR FIT | Pixel lines in the sky | none | nothing |
| LB-147 | POOR FIT | Star figures that draw themselves | none | nothing |
| LB-148 | SAME | Built once, cleared on reload | `C/model/SkinReload.java` | done |
| LB-149 | FAULT | 3,600 moving squares sent each frame. Nublar's meshes stay on the card | `C/renderer/bake` | none |
| LB-150 | SAME | Small opt-in parts for screens | `C/machine/MachineScreen.java` hooks contentTooltip, contentFocusTip | done |
| LB-151 | SAME | Tooltips lie over everything | `C/machine/MachineScreen.java:229` drawn last in their own stratum | done |
| LB-152 | SAME | The screen follows the real machine | synced data slots and tabs, `C/machine/MachineScreen.java:319` | done |
| LB-153 | SAME | The page opens where the chosen entry is | `S/ListScroll.java` reveal; machine tabs lack it, see fault 2 | design E2 |
| LB-154 | POOR FIT | Five hits on a chain to unlock what is already earned is a delay | machines open at once | nothing |
| LB-155 | POOR FIT | Escalating shake for LB-154 | none | nothing |
| LB-156 | POOR FIT | Shaking card on a refused click; a word is better and is there | chip names the fault, `W/StatusChip.java` (D531) | nothing |
| LB-157 | NUBLAR BETTER | Locked, unknown and owned look different by more than colour | colour plus shape D354, P:3247; lock icon `S/GeneControl.java:738` | done |
| LB-158 | IMPROVE | An unseen fact in the guide should look like a gap to fill, not like a bug. "?" is the calm form; trembling runes are hard to read | D727 shows "?", P:11698 | Unassigned: tablet, "?" is enough |
| LB-159 | SAME | Always say the next step | status chip "Insert a filter", D531 P:1204 | done |
| LB-160 | POOR FIT | A progress line round a card; a species page already has room for a normal bar | `S/PercentBar.java` | nothing |
| LB-161 | POOR FIT | Stars for quality; Nublar shows fossil quality in words and looks, genes in percent | Quality block state P:372 | nothing |
| LB-162 | SAME | A sound only when the click did something | `W/TabBarWidget.java:186` only for a closed, reachable tab | done |
| LB-163 | SAME | An answer for an old request is dropped | view versions in `S/EditCandidate.java:35` | done |
| LB-164 | IMPROVE | A guide page that says how to see the missing fact, without giving it away | "?" only, P:11698 | Unassigned: tablet, one hint line per open fact |
| LB-165 | POOR FIT | Mode arrows on an ability | orders use cycle and wheel, D782 | nothing |
| LB-166 | FAULT | Old state flashes after a click. Nublar shows the new choice at once and lets the server win | `S/EditCandidate.java:179` follow | none |
| LB-167 | SAME | Wheel and drag move a row of cards | `S/ListScroll.java` wheel and dragTo | design E2 for tabs |
| LB-168 | POOR FIT | Two parts squash on one click | none | nothing |
| LB-169 | IMPROVE | Name, dots, value lines read well in a guide; plain text, no cost | tablet pages not designed yet, P:11697 | Unassigned: tablet |
| LB-170 | TAKE | The value that just changed marks itself for a moment | numbers glide in 0.15 s (`M/Easing.java` VALUE_CHANGE_SECONDS); the hover box just swaps | F2.17, design E3 |
| LB-171 | POOR FIT | Target switches per ability; orders and the "never attack" rules are fixed in the plan | P:11436 defend filter | nothing |
| LB-172 | POOR FIT | On and off per ability | machines have no such switch | nothing |
| LB-173 | TAKE | One short swell, sized by how much it matters | none in the hover box | F2.17, design E3 |
| LB-174 | POOR FIT | More sparks for a better result; synthesis has its own approved ending | `S/SynthesisMotion.java` | nothing |
| LB-175 | POOR FIT | Floating "+0.5" over a card | `C/processor/ProcessorMessages.java` for gains | nothing |
| LB-176 | POOR FIT | Five stars | see LB-161 | nothing |
| LB-177 | SAME | The marker slides to the new choice | `M/ExactSpring.java:16` MARKER; `W/MarkerLine.java` | done |
| LB-178 | POOR FIT | Pictures that breathe in brightness; one glow at a time | none | nothing |
| LB-179 | POOR FIT | Background picked by colour distance; cards have one approved ground | `S/InfoCard.java` | nothing |
| LB-180 | SAME | Short tooltip first, more on Shift: vanilla players know this | item lore by family, `TooltipFamily.java`; gene rows give the full text on hover | done |
| LB-181 | POOR FIT | Reroll button in four looks; Nublar never rolls a gene for the player's money | genes are set, not rolled, `S/EditCandidate.java` | nothing |
| LB-182 | SAME | The cost shows before the click | tank bars show the use, `S/SynthesisPage.java:846` | done |
| LB-183 | FAULT | One fixed book size cut off in small windows. Nublar has a narrow frame, but its tab row runs out of the window | `S/SequencerFrameLayout.java:18`; fault 2 | design E2 |
| LB-184 | SAME | Parts that do not apply are not there | speed disc for drivers only, `C/vehicle/VehicleHud.java` showsSpeed | done |
| LB-185 | POOR FIT | A 4,096 px high moving background; costs memory for an effect nobody reads | none | nothing |
| LB-186 | SAME | The screen closes when its machine is gone | D434 P:3412 | done |
| LB-187 | POOR FIT | Floating link buttons | none | nothing |
| LB-188 | POOR FIT | Logo that bursts on six clicks | none | nothing |
| LB-189 | SAME | A rising pitch as progress cue is good; hatching already grows by cracks and shakes | egg opening D895, P:13208 | done |
| LB-190 | POOR FIT | Undo of LB-188 | none | nothing |
| LB-191 | POOR FIT | Embers from a logo | none | nothing |
| LB-192 | FAULT | A button that does nothing shipped to players. None found in Nublar's live screens | checked `C/machine`, `S` | none |
| LB-193 | SAME | A bar that ends one run and starts the next must first be seen full | `S/HelixTrack.java:152` finish sweep | done |
| LB-194 | POOR FIT | Plates that always sway | none | nothing |
| LB-195 | TAKE | The changed part swells once and goes back; same idea as LB-173 | none in the hover box | F2.17, design E3 |
| LB-196 | SAME | "+n" beside a gauge on a gain | `C/processor/ProcessorMessages.java:48` | done |
| LB-197 | SAME | The number waits for the flying thing | egg bar white during the flight, `C/incubator/IncubatorScreen.java:349` | done |
| LB-198 | POOR FIT | Turning rays behind a complete species; a normal advancement does this | D493, D727 | nothing |
| LB-199 | FAULT | Rounding by cutting text also damages 10.05. Nublar rounds numbers | `S/PercentBar.java:16` rounds down | none |
| LB-200 | POOR FIT | Switches inside running text | none | nothing |
| LB-201 | SAME | A switch that cannot act is grey | `S/GeneControl.java:738` lock | done |
| LB-202 | SAME | A list glides and stops by itself | `S/ListScroll.java` spring 260, critical | done |
| LB-203 | POOR FIT | A thumb that stretches; the ribbed thumb has an approved look | `S/ScrollingRows.java:237` | nothing |
| LB-204 | SAME | The wheel works over the whole list, the thumb keeps its grab | `S/ScrollingRows.java:298`; two controls jump, see fault 3 | fix 3 |
| LB-205 | SAME | Tooltip as wide as its text, at most a set width | `C/machine/MachineTooltip.java:53` MAX_WIDTH | done |
| LB-206 | SAME | One base for button sounds | vanilla widgets' playDownSound | done |
| LB-207 | SAME | All sprite names in one class per screen family | `C/machine/MachineSprites.java`, `S/SequencerSprites.java` | done |
| LB-208 | POOR FIT | Motes that fly to a counter; the egg's flight is the one flight that matters | `C/incubator/IncubatorScreen.java:97` | nothing |
| LB-209 | SAME | Nothing stored for a trail that a formula gives | helix light from the clock, `S/HelixTrack.java:114` | done |
| LB-210 | POOR FIT | Own screen particles | none | nothing |
| LB-211 | SAME | A missing picture must not show pink and black | poor-look files checked by test, `PoorLookFilesTest`; glow masks by `GlowMasks.java` | done |
| LB-212 | POOR FIT | Text colours that pulse; no fading text on lab screens | chip colour is steady, `W/StatusChip.java` | nothing |
| LB-213 | NUBLAR BETTER | Frames of any size: vanilla's nine-slice does it from a data file | `C/machine/MachineSprites.java` HOVER_BOX by blitSprite | done |
| LB-214 | SAME | A tooltip never leaves the window | `C/machine/MachineTooltip.java:103` place | done |
| LB-215 | POOR FIT | How copies of one worn item add up; no worn items | none | nothing |
| LB-216 | SAME | The server checks each click again | `network/c2s/SequencerPayloadChecks.java`; `machine/MachineMenu.java:458` | done |
| LB-217 | POOR FIT | Justified text with number boxes; left-aligned text reads better in narrow columns | vanilla font split | nothing |
| LB-218 | SAME | Arabic and Hebrew text must run the right way | vanilla `Font` does it; rule in `.claude/rules/gui.md` | done |
| LB-219 | POOR FIT | Fixed layout of one page | none | nothing |
| LB-220 | POOR FIT | A ceremony that locks the page while an item is destroyed; no such button in Nublar | none | nothing |
| LB-221 | POOR FIT | Flying chain links | none | nothing |
| LB-222 | POOR FIT | Golden dots on buttons | none | nothing |
| LB-223 | POOR FIT | Sparks in a screen | fence sparks are in the world, F3.1 | nothing |
| LB-224 | POOR FIT | Shows what a reroll would change; no rerolls | edit preview shows the new animal, `S/EditPreview.java` | nothing |
| LB-225 | IMPROVE | Unknown lines that stay the same shape while unknown; "?" is easier to read | D727 | Unassigned: tablet |
| LB-226 | NUBLAR BETTER | Text at half size is hard to read; Nublar keeps the full font and scrolls | `S/ScrollingRows.java` | done |
| LB-227 | SAME | Hover on a value tells where it comes from | donor list on hover, `S/GeneControl.java:772` | done |
| LB-228 | POOR FIT | Buttons with sparks | none | nothing |
| LB-229 | POOR FIT | Page shake on rank up | none | nothing |
| LB-230 | POOR FIT | Level counter rolling down | numbers glide 0.15 s | nothing |
| LB-231 | SAME | Colour from the look itself | `S/CardModel.java:133` median colour of a layer | done |
| LB-232 | SAME | A turning animal on its card | `S/PreviewHand.java`, `S/CardModel.java:323` | done |
| LB-233 | POOR FIT | Half stars | see LB-161 | nothing |
| LB-234 | POOR FIT | Level tooltip on a card | none | nothing |
| LB-235 | SAME | Tabs rise under the mouse and turn back half-way without a jump | `S/SequencerScreen.java:135` tabHover springs | done |
| LB-236 | SAME | A tab change slides about 10 px | `M/Easing.java` TAB_CHANGE_SECONDS 0.24 | done |
| LB-237 | SAME | The open tab looks open and is silent | `W/TabBarWidget.java:48` 2 px lower, own sprite | done |
| LB-238 | FAULT | Asks the graphics card for a picture size at each test. Nublar takes sizes from constants | no GL11 call in `C` or nublar-gui (grep) | none |
| LB-239 | FAULT | A widget searches the screen for its scroll bar. Nublar's list owns its scroll state | `S/ScrollingRows.java:106` | none |
| LB-240 | POOR FIT | Five hits to destroy; Nublar has no destroy button in a screen. The breaking of a machine drops its goods | give and release ask once by sneak-use, D719 | nothing |
| LB-241 | SAME | An upgrade click carries what the player saw, so an old click does nothing | `S/EditCandidate.java:35` version | done |
| LB-242 | SAME | A bar that fills softly and marks its end | `S/PercentBar.java:113`, `S/HelixTrack.java:152` | done |
| LB-243 | SAME | Exact numbers on hover | `C/screen/GeneratorScreen.java:226` "stored / capacity" | done |
| LB-244 | POOR FIT | A text wall that explains the buttons; the next-input glow teaches while playing | D305, `W/NextInputGlow.java` | nothing |
| LB-245 | POOR FIT | Option rows per item | none | nothing |
| LB-246 | IMPROVE | Lifetime facts of one animal (age, young, fights) make a keeper care for it. Cheap: counters on the animal | park list D728 has mood, needs, wounds and place only, P:11701 | Unassigned: tablet, park list |
| LB-247 | SAME | One shared scrolled list | `S/ScrollingRows.java:25` | done |
| LB-248 | POOR FIT | One base for all puzzle games | none | nothing |
| LB-249 | SAME | The server owns the result, the client sends inputs | `network/c2s/UpdateEditInfoPacket.java`, `SequencerPayloadChecks.java` | done |
| LB-250 | SAME | The screen acts only on a change | `C/machine/MachineScreen.java:319` list object compare | done |
| LB-251 | SAME | Motion survives a rebuild | Sequencer keeps pages across a resize, `S/PresetSave.java:15` | done |
| LB-252 | POOR FIT | Choose another puzzle | none | nothing |
| LB-253 | SAME | The end of a run draws one sweep | `S/HelixTrack.java:24` | done |
| LB-254 | SAME | A picture of what is not made yet is held back | below 30 % DNA the Edit preview is obscured, P:2155 | done |
| LB-255 | SAME | A fixed order of layers | `C/machine/MachineScreen.java:314` | done |
| LB-256 | SAME | Texts laid out again only when the language or the text changes | `C/machine/HoverBoxOverlay.java:83`; `gui/TextFit.java` CutCache | done |
| LB-257 | POOR FIT | Goal panel built from rows | none | nothing |
| LB-258 | SAME | Errors in words | status chip, D531 | done |
| LB-259 | SAME | The server ends it, the screen follows | D434 | done |
| LB-260 | SAME | One name space per part | `gui.projectnublar.*`, `task.projectnublar.*` in the lang file | done |
| LB-261 | IMPROVE | Four corners from one picture mark a target without hiding it | F4.7 crosshairs are per class, Gun section 11.3 | F4.5: dart sight corners, one 8 px sprite |
| LB-262 | POOR FIT | Extra offscreen pass so glows do not burn white; no overlapping glows here | one glow at a time | nothing |
| LB-263 | POOR FIT | Same buffer through a fog shader | none | nothing |
| LB-264 | FAULT | A buffer never freed. Nublar closes its texture | `C/incubator/PlantBed.java:70` | none |
| LB-265 | SAME | A strand whose pattern does not stretch | `S/HelixTrack.java` fixed rungs (D316) | done |
| LB-266 | POOR FIT | A thread fading red | none | nothing |
| LB-267 | POOR FIT | Threads that breathe | none | nothing |
| LB-268 | SAME | Icon and count with a hover text | `W/StatusChip.java` | done |
| LB-269 | SAME | The inventory key goes back, the game runs on | audit 63, P:3888 | F1.14 |
| LB-270 | POOR FIT | Aim at the crossing point of two picture strips; the lab works while the player is away | F1.15 lab speed | nothing |
| LB-271 | IMPROVE | Say which part was wrong. In Nublar: which need, which input | chip names the missing input (D531); hover box names the need (P:7343) | done, E3 marks the change |
| LB-272 | IMPROVE | The corners close as the hold fills: a clear charge sign for the dart gun | timed press bar 60 x 4 in Gun section 11.5; dart gun has no charge in the plan, P:10668 | F4.7 only if a hold comes |
| LB-273 | SAME | A lost release does not leave a drag hanging | `C/incubator/IncubatorScreen.java:152` spentButtons | done |
| LB-274 | POOR FIT | Puzzle pieces cut from existing art | none | nothing |
| LB-275 | IMPROVE | A self-playing demonstration in place of text: strong for the four machines | Ponder waits for a 26.2 build, P:11775 | Unassigned: Ponder; no own system |
| LB-276 | POOR FIT | Find the detail on a picture; a chore for each fossil | Processor extracts by itself | nothing |
| LB-277 | POOR FIT | Memory of searched places | none | nothing |
| LB-278 | POOR FIT | Bought hint | none | nothing |
| LB-279 | POOR FIT | Drag lines between stars | none | nothing |
| LB-280 | SAME | The click shows at once, the server confirms | `S/EditCandidate.java:179` | done |
| LB-281 | POOR FIT | Faint rays as hints | none | nothing |
| LB-282 | POOR FIT | The card gets dark under fog | none | nothing |
| LB-283 | IMPROVE | Put a picture or a skeleton together by swapping pieces with a preview of the move: fits a skeleton exhibit, once per find, not per fossil | skeletal builder listed without a design, P:11731 | Unassigned: skeletal builder, lead decision |
| LB-284 | NUBLAR BETTER | Fast clicks are neither lost nor queued up: the last state wins | `S/EditCandidate.java:203` | done |
| LB-285 | IMPROVE | Pieces that sit right look right at once | as LB-283 | Unassigned: skeletal builder |
| LB-286 | POOR FIT | Tiles that light the fog | none | nothing |
| LB-287 | FAULT | Four states by colour alone. Nublar needs a shape too (D354) | P:3247; hover cue has check and cross icons, `C/incubator/IncubatorScreenRules.java:237` | none |
| LB-288 | POOR FIT | Memory game | none | nothing |
| LB-289 | SAME | The instruction follows the step | status chip per state, `C/processor/ProcessorScreen.java` | done |
| LB-290 | SAME | One chip widget for all counts | `W/StatusChip.java:28` | done |
| LB-291 | POOR FIT | Fog over a card with holes; own shaders | D309, D355 | nothing |
| LB-292 | POOR FIT | A trail in the fog. Fossil brushing in Nublar is vanilla-like block work | F1.1 | nothing |
| LB-293 | SAME | Closing plays the opening backwards | `W/SlotPopup.java:199` | done |
| LB-294 | SAME | One page changes into the next | cross-fade, `S/SequencerScreen.java` | done |
| LB-295 | POOR FIT | Fog clears as a wave | none | nothing |
| LB-296 | POOR FIT | Fog follows progress | none | nothing |
| LB-297 | IMPROVE | Same as LB-275 | P:11775 | Unassigned: Ponder |
| LB-298 | POOR FIT | A side panel with rules for a puzzle | none | nothing |
| LB-299 | SAME | Paragraphs kept until text or language changes | `C/machine/MachineTooltip.java:53`; `gui/TextFit.java` | done |
| LB-300 | TAKE | Only what shows is drawn: 150 logos cost as much as 30 | `S/ScrollingRows.java` does it for rows; no grid yet; F3.4 needs one, P:9621 | F3.4, design E5 |
| LB-301 | SAME | A message for two seconds, inside the panel | `W/EventMessage.java`, MESSAGE_STAY_SECONDS 1.9 | done |
| LB-302 | POOR FIT | Paper burning away; not a lab look | none | nothing |
| LB-303 | SAME | Contents change softly in place | VIEW_CHANGE_SECONDS 0.18 | done |
| LB-304 | FAULT | Copies the screen with old GL calls; would not run on 26.2. Not used in Nublar | no GL11 call (grep) | none |
| LB-305 | POOR FIT | Embers round a window | none | nothing |
| LB-306 | POOR FIT | Start points for LB-302 | none | nothing |
| LB-307 | SAME | Add-on species bring their own words | names by registry id; guide text from species data, P:11699 | done |
| LB-308 | IMPROVE | Untangle ropes: a poor lab chore, as LB-283 a possible exhibit puzzle | none | Unassigned: skeletal builder, second choice |
| LB-309 | SAME | Before letting go the player sees if it fits | `C/incubator/IncubatorScreen.java:376` cue under the held egg | done |
| LB-310 | NUBLAR BETTER | Own moves do not jump back while the server answers | `S/EditCandidate.java:35` versions in place of a queue of states | done |
| LB-311 | POOR FIT | Brackets that pulse for ever | none | nothing |
| LB-312 | SAME | Few draw calls: sort by picture | 26.2 batches GUI sprites from one atlas; `C/machine/StatusDisplay.java:397` one submit per layer | done |
| LB-313 | POOR FIT | Rope ends | none | nothing |
| LB-314 | POOR FIT | Red crossing points | none | nothing |
| LB-315 | IMPROVE | Hold still to scan; moving off cancels. A good form for reading a wild animal, if the tablet gets a scanner | hover box shows after 5 ticks, no hold, P:7358 | Unassigned: tablet |
| LB-316 | SAME | Follow that is equal at 30 and 200 fps | `M/ExactSpring.java:98` | done |
| LB-317 | SAME | A light runs over the thing being read | `S/HelixTrack.java` read head | done |
| LB-318 | POOR FIT | Draw a path through corners | none | nothing |
| LB-319 | POOR FIT | A thread that reels in | none | nothing |
| LB-320 | POOR FIT | A thread that can be resumed | none | nothing |
| LB-321 | POOR FIT | Grid lines of two fills; lab art is sprites (gui.md) | none | nothing |
| LB-322 | POOR FIT | Puzzle seeds | none | nothing |
| LB-323 | POOR FIT | Puzzle grid | none | nothing |
| LB-324 | SAME | A fast mouse does not jump over a target | drags read the place at each event, `S/ListScroll.java` dragTo; `S/RightDrag.java` | done |
| LB-325 | POOR FIT | Guess what a drawn line means | none | nothing |
| LB-326 | POOR FIT | A drawn line that straightens | none | nothing |
| LB-327 | POOR FIT | Small value type for an edge | none | nothing |
| LB-328 | POOR FIT | A thread on a grid | none | nothing |
| LB-329 | POOR FIT | Thread reels back | none | nothing |
| LB-330 | POOR FIT | Thread tint record | none | nothing |
| LB-331 | POOR FIT | Motes on the rim of a hole | none | nothing |
| LB-332 | POOR FIT | Screen motes | none | nothing |
| LB-333 | SAME | A puff that grows and fades | `C/particle/DustPuffParticle.java:13` | done |
| LB-334 | POOR FIT | Reroll a puzzle for experience | none | nothing |
| LB-335 | POOR FIT | Hint bulb | none | nothing |
| LB-336 | SAME | Say why a button does nothing | `S/SynthesisPage.java:406` | done |
| LB-337 | SAME | A missing name falls back | entity type description of the donor, `S/GeneControl.java:784` | done |
| LB-338 | SAME | The bar hides when all fits | `S/ListScroll.java` canScroll | done |
| LB-339 | SAME | One tab widget twice | `W/TabBarWidget.java`, SequencerScreen tabs | done |
| LB-340 | POOR FIT | Stars with orbiting dots | none | nothing |
| LB-341 | IMPROVE | A row of cards stays inside its window | machine tabs do not, fault 2 | design E2 |
| LB-342 | POOR FIT | Trembling rune title | see LB-158 | nothing |
| LB-343 | FAULT | Screen rebuilt while drawing. Nublar also swaps the tab row in the draw call, but only when the list object changed, before anything is drawn | `C/machine/MachineScreen.java:319`; no visible effect | none |
| LB-344 | IMPROVE | "3 of 7 facts seen" on a species page tells the player to go on | complete page gives an advancement, P:11698; no count named | Unassigned: tablet |
| LB-345 | FAULT | Dead branches in the shipped screen. Same class in Nublar: unused widgets | fault 6 | BH.1 |
| LB-346 | POOR FIT | Rattle on a locked card | chip in words | nothing |
| LB-347 | POOR FIT | Cards that swell on hover; lab rows light up instead | `S/RowHighlight.java` | nothing |
| LB-348 | POOR FIT | Progress round a card | see LB-160 | nothing |
| LB-349 | IMPROVE | How many conditions are open | breeding line names the first failed gate, P:7340 (D430) | done, one reason is enough |
| LB-350 | POOR FIT | Mode arrows | see LB-165 | nothing |
| LB-351 | FAULT | Shows the old mode after a click. Not in Nublar | `S/EditCandidate.java:179` | none |
| LB-352 | IMPROVE | A row longer than its window needs the wheel | machine tabs have none, fault 2 | design E2 |
| LB-353 | POOR FIT | Target switches | see LB-171 | nothing |
| LB-354 | POOR FIT | "?" until a set is complete | D727 for species facts | nothing |
| LB-355 | FAULT | Copies of one container class. Nublar has one list base | `S/ScrollingRows.java:25` | none |
| LB-356 | FAULT | Particle lists by screen class, never cleared. Nublar screens hold their own state | `C/incubator/IncubatorScreen.java:133` | none |
| LB-357 | NUBLAR BETTER | Nine-slice by vanilla's sprite data | `C/machine/WorldNineSlice.java` in the world, blitSprite in screens | done |
| LB-358 | POOR FIT | Rune text for unknown names; screen readers read rubbish | D727 "?" | nothing |
| LB-359 | SAME | The marker slides between choices | `S/ViewSwitch.java`, `W/MarkerLine.java` | done |
| LB-360 | SAME | A number runs to its new value, and snaps at first | `M/ExactSpring.java:86` snap; VALUE_CHANGE_SECONDS | done |
| LB-361 | SAME | A rebuilt row knows what it did before | tab scroll must keep its place over a rebuild | design E2 takes it over |
| LB-362 | POOR FIT | Click with a wobble | vanilla press and sound | nothing |
| LB-363 | SAME | One total while the value still moves | `C/processor/ProcessorMessages.java:48` | done |
| LB-364 | POOR FIT | Floating texts; one message at a time | `W/EventMessage.java` | nothing |
| LB-365 | POOR FIT | Five clicks and the server's yes to destroy an item | none | nothing |
| LB-366 | POOR FIT | Reward motes | see LB-208 | nothing |
| LB-367 | NUBLAR BETTER | Flashes follow the vanilla switch. Nublar adds reduced motion for all screens; one spot was missed | `C/machine/MachineClientHooks.java:62`; missed at `C/screen/GeneratorScreen.java:407`, fault 4 | fix 4, E7 |
| LB-368 | SAME | If the thing changes, its effect ends | arrival dropped when done, `C/incubator/IncubatorScreen.java:254` | done |
| LB-369 | POOR FIT | Crack shader on an item icon; egg cracks are drawn as pictures and pieces (D892, D895) | P:13205-13208 | nothing |
| LB-370 | POOR FIT | Grey copy of any picture; lab icons have their own empty-slot art | `W/EmptySlotIcon.java` | nothing |
| LB-371 | POOR FIT | Level-up burst | none | nothing |
| LB-372 | POOR FIT | Good burst and bad crumble; the printer already breaks a failed egg | P:2478 | nothing |
| LB-373 | POOR FIT | Bar with sparks | `S/PercentBar.java` wave (approved) | nothing |
| LB-374 | POOR FIT | Sparks along any outline | none | nothing |
| LB-375 | POOR FIT | Screen shake in a menu | world shake with switch, P:6888 | nothing |
| LB-376 | POOR FIT | Finds the change by comparing numbers. E3 uses the same thought for one value | `C/machine/HoverBoxOverlay.java:87` lines key | design E3 |
| LB-377 | POOR FIT | Damage that heals between hits | vanilla block breaking does this | nothing |
| LB-378 | SAME | A switch whose knob slides | `S/ViewSwitch.java`, `S/ListCardSwitch.java` | done |
| LB-379 | POOR FIT | Shared spark spawner | none | nothing |
| LB-380 | SAME | Each family of items has its own tooltip | `TooltipFamily.java` 8 families, D592 | done |
| LB-381 | SAME | Pictures found by name | vanilla tooltip style id gives `tooltip/<id>_frame` | done |
| LB-382 | SAME | Drawn frames round a tooltip | `textures/gui/sprites/tooltip/*_frame.png` | done |
| LB-383 | POOR FIT | Frame colour that breathes for ever | still frames | nothing |
| LB-384 | POOR FIT | Stars with a glint over a tooltip | quality is in the name and look | nothing |
| LB-385 | POOR FIT | Embers from a tooltip. The idea to start an emitter as if it had run is good, but no screen emitter exists | none | nothing |
| LB-386 | SAME | Native pictures are closed on reload | `C/model/SkinReload.java`, `C/incubator/PlantBed.java:70` | done |
| LB-387 | FAULT | Reads files while drawing a tooltip. Nublar's tooltips are sprites | `TooltipFamily.java` | none |
| LB-388 | FAULT | 16 pixels taken as "missing". Not in Nublar | no size test in `C` (grep) | none |
| LB-389 | POOR FIT | A light dot from a shader; a small sprite does it without own shaders (D305) | `W/NextInputGlow.java` | nothing |
| LB-390 | POOR FIT | Wavy glow | as LB-389 | nothing |
| LB-391 | POOR FIT | Twinkle star | as LB-389 | nothing |
| LB-392 | POOR FIT | Layers in one mesh by vertex number | as LB-389 | nothing |
| LB-393 | POOR FIT | Line glow for wires and tracks | `C/renderer/ElectricWireRenderer.java`, textures | nothing |
| LB-394 | POOR FIT | Fog of war for a map; vanilla's explorer maps already uncover by walking | F4.1 uses vanilla maps, P:10092-10196 | nothing |
| LB-395 | POOR FIT | Boiling fog edge | as LB-394 | nothing |
| LB-396 | POOR FIT | Burning page | none | nothing |
| LB-397 | POOR FIT | Windows that grow with fibres | `W/SlotPopup.java` | nothing |
| LB-398 | POOR FIT | Black void closing in; vanilla blindness and darkness do it | D499 P:8158 | nothing |
| LB-399 | POOR FIT | A computed nebula sky | vanilla sky | nothing |
| LB-400 | FAULT | 160 hashes per pixel each frame. Nublar ships no live shader; two dead files remain | `shaders/core/incubator_bed.*`, removal planned D364 | BH.1 |
| LB-401 | POOR FIT | A picture cracks into five solid pieces in one quad. The best trick of the mod, but the egg already comes apart as real pieces | 7 pieces per egg model, D895, `C/renderer/EggShellRenderer.java` | nothing |
| LB-402 | SAME | Cracks open step by step as time goes on | D892 to D895, vanilla crack pictures by stage | F1.9 done |
| LB-403 | POOR FIT | Fringe shader | D491 | nothing |
| LB-404 | POOR FIT | Torn camera picture; park cameras are in no package yet | cameras Unassigned | nothing |
| LB-405 | POOR FIT | Torn picture for one animal | D491 | nothing |
| LB-406 | POOR FIT | Magnifying glass over a screen | Inspect view zooms toward the pointer, D811, `S/PreviewHand.java:19` | nothing |
| LB-407 | POOR FIT | Red world for a curse | E7 for hits only | nothing |
| LB-408 | POOR FIT | Full-screen effects as data files; vanilla has this format | D491 | nothing |
| LB-409 | FAULT | Fast flashing with no switch. Nublar: at most 3 flashes a second and reduced motion | Gun section 11.6; one miss, fault 4 | fix 4 |
| LB-410 | SAME | Two particle kinds are enough | `particle/DustPuffOptions.java` | done |
| LB-411 | SAME | Different sounds for done, refused and wait | 69 events with subtitles in `sounds.json` | done |
| LB-412 | FAULT | All sounds on the master slider, no subtitles. Nublar's go to Blocks, Neutral and Records and have subtitles | `machine/MachineBlockEntity.java:1021`, `C/vehicle/VehicleLoop.java`; see fault 7 for dead keys | none |
| LB-413 | SAME | Text keys made from ids | `TooltipFamily.java`, `ColourRules.java:475` | done |
| LB-414 | IMPROVE | One plain sentence per open goal | advancement texts F1.12, D493; guide shows "?" only | Unassigned: tablet, with LB-164 |
| LB-415 | POOR FIT | A test that all languages have the same keys; Nublar has one language file | `common/src/generated/.../lang/en_us.json` only | when a second language comes |
| LB-416 | SAME | Text names the key the player has bound | `C/vehicle/KeyList.java` getTranslatedKeyMessage | done |
| LB-417 | SAME | Moving item pictures by frame strips | vanilla feature; no moving item sprite needed now | nothing |
| LB-418 | POOR FIT | A glint every few seconds on a frame | still frames | nothing |
| LB-419 | FAULT | Frame times written out one by one; only larger files. No such file in Nublar | `common/src/main/resources`: no animated mcmeta outside the GUI (find) | none |

## Tally

| Verdict | Rows |
| --- | --- |
| TAKE | 9 |
| IMPROVE | 26 |
| SAME | 128 |
| NUBLAR BETTER | 14 |
| POOR FIT | 205 |
| FAULT | 37 |
| **Sum** | **419** |

## Faults found in Nublar

1. **Subtitles cover the vehicle HUD.** `C/vehicle/VehicleHud.java:34` and `:49`. Vanilla draws subtitles in the lower right corner, from 30 pixels above the edge upwards and over the HUD (26.2 `SubtitleOverlay.extractRenderState`). The speed number is at 19 to 33 and the key list at 50 to 99. With subtitles on, a player who boards a Jeep reads "Jeep door closes", "Jeep starts" and "Jeep idles" on top of the last key lines, and the first subtitle cuts the top of the speed. The class comment (line 25) wants subtitles drawn over the HUD, but nothing keeps the two apart. Found by comparing the two draw codes, not seen in game. Fix: design E6.
2. **Machine tabs past the window edge cannot be reached.** `W/TabBarWidget.java:102` (row width) and `:119` (`tabAt`). A lab can link 32 machines, but the row does not scroll. In a window 427 GUI pixels wide about 10 tabs fit, at 320 about 8; the others lie outside. The row takes the keyboard focus but no key does anything. The plan does not cover it. Fix: design E2.
3. **The wheel jumps in the gene control and the effect panel.** `S/GeneControl.java:762` and `S/EffectPanel.java:533` (called at `:551`). Both ignore how far the wheel moved. One touchpad swipe sends many small events, and each moves a whole step, so the donor row or the effects fly to the end. In `GeneControl` a sideways swipe (`dy` = 0) moves one step back. Fix: one vanilla `ScrollWheelHandler` per control, use `onMouseScroll(dx, dy).y`, do nothing at 0. It adds small moves up to whole steps; the in-game hotbar uses it. `ListScroll` moves smoothly and is right.
4. **The generator's bolt pulses with reduced motion on.** `C/screen/GeneratorScreen.java:407` takes `GeneratorMenu.pulseFrame(tick)` and does not ask `MotionSettings.reducedMotion()`. Both generator screens use it. A player who asked for no pulses still sees one (against D313). Fix: with reduced motion use frame 4, the peak, because `Easing.pulse` also holds its full value then.
5. **Status panels in a lab row cover each other, and the Incubator's panel has nine rows for any number of eggs.** `C/machine/MachineRenderer.java:942` draws every panel in range with no overlap rule. `C/machine/StatusDisplay.java:277` builds a line for each task, and the Incubator has a task per egg place (`block/entity/IncubatorMachine.java:116`). An empty Incubator shows "Egg 1 0 %" to "Egg 9 0 %"; the plan says one bar per egg (P:3281). The overlap is calculated, not seen in game: from about 8 blocks, for machines 3 blocks apart. Fix: design E1.
6. **Unused GUI classes are shipped.** No user in any module: `W/ProgressWidget`, `W/NGLSlider`, `W/DataDisplayWidget`, `C/widget/LegacySequencerHelpers`. Used only by tests or by each other: `W/FilteredSelectionWidget` (978 lines), `W/EditBox` (591 lines), `W/ParentWidget`, `W/TooltipRenderer`, `W/AbstractSliderButton`, `W/SliderSprites`, `W/DropdownSprites`. `W/ScrollingButtonListWidget` gives only its sprite names and one width to `S/ScrollingRows`. No effect for a player, only a larger jar. Fix: add them to the BH.1 list "Remove unused classes". Check first whether the sign screen (F3.4) wants the text box sprite.
7. **The key "category" in `sounds.json` does nothing.** `common/src/main/resources/assets/projectnublar/sounds.json`, 69 events. Vanilla 26.2 reads only `replace`, `subtitle` and `sounds`; the volume slider comes from the `SoundSource` in the code, and Nublar sets that right. No effect for a player. Fix: remove the keys, or leave them.
