# Professional creature animation practice and automated motion-quality checks for long-chain keyframed rigs

Date 2026-12-01. Research only; no project animation file or art was opened. Rule for this file: every sourced claim carries a URL; "derived" means I computed it from a cited formula; "none" means no source gives a number.

Confidence key: HIGH = I read the primary text, slide deck or transcript this session. MEDIUM = primary read in part, or a credible secondary that read the primary, or auto-subtitles with a machine-translated look. LOW = forum, vendor blog, search snippet. UNVERIFIED = I reached only a summary or could not open it.

How I read the main primary material (so the writer can judge it):
- Guerrilla "Bringing Life to the Machines of Horizon Zero Dawn" (Richard Oud, GDC 2018): YouTube auto-subtitles via yt-dlp (second attempt worked after the first got HTTP 429), read in full. The English looks machine-translated (names garbled), so numbers are reliable, wording is not. [YouTube](https://www.youtube.com/watch?v=50mIKB-NACU)
- t3ssel8r "Giving Personality to Procedural Animations using Math": auto-subtitles, read in full; the k1/k2/k3 formulas are drawn on screen, so I took them from a code port (below). [YouTube](https://www.youtube.com/watch?v=KPoeNZZ6H4s)
- Rockstar horse talk (Kleanthous, GDC 2021): the slide deck PDF, text-extracted and read. [PDF](https://gta.com.ua/img/news/making-horses-rdr2-gdc2021.pdf)
- genDESIGN (Tanaka) "The Last Guardian" CEDEC 2017 deck: the Google Slides HTML view, read. [slides](https://docs.google.com/presentation/d/1cYDabTQGYe09w3PyUU4XLrDn2fHy9X5eJIFUjVDt89U/htmlpresent)
- Williams "The Animator's Survival Kit": an archive.org OCR of the book, grepped. The book is hand-lettered, so the OCR is garbled; I use only phrases that came through whole. [archive.org text](https://dn721807.ca.archive.org/0/items/taskav-01/The__Animator%27s_Survival_Kit%5B1%5D_text.pdf)
- PhyMotion (arXiv 2605.14269): PDF text-extracted from the fetch tool's saved copy; appendix J read. [arXiv](https://arxiv.org/abs/2605.14269)
- Not reached: Forbidden West animation talks, JWE GDC talks, Monster Hunter CEDEC animation talks, Sumida lectures, Tippett/ILM animation notes with numbers, RDR2 horse talk audio (slides only), Heglund 1974 and Hutchinson 2006 full text.

---

## 0. Corrections and confirmations against earlier notes

### Takeaway
The Horizon "body 6 frames, tail 12 frames" figure is now verified from the talk, but it is a blend delay on a direction change, not a per-joint keyed overlap. Several named sources have no animation numbers at all.

### Cited Findings
- **Verified, with context**: Oud says Guerrilla split the long-bodied Snapmaw into three bone groups with "feather blends" in NaturalMotion Morpheme. When the machine changes direction the head and neck react instantly, the body follows "six frames behind the original animation", the tail "12 frames behind". Result: slight foot slip while the lagging parts catch up, hidden by tall grass, and the machine "feels and plays much better, adding weight". Before this, "the tail and body are dangling very much", which made the machine "seem much lighter". The frame rate is not stated in the transcript. — [YouTube transcript source](https://www.youtube.com/watch?v=50mIKB-NACU). MEDIUM-HIGH (numbers stated twice; wording machine-translated).
- Guerrilla hired Stuart Sumida to teach a class on animal anatomy and sent animators to animal-animation courses; Oud also says reference came from emus fighting kangaroos, sea lions (all land motion of one machine), and a chicken-scratching video that he copied "frame by frame". — [YouTube transcript source](https://www.youtube.com/watch?v=50mIKB-NACU); consultant claim also in [Game Developer](https://www.gamedeveloper.com/design/making-i-horizon-zero-dawn-i-s-machines-feel-like-living-creatures). MEDIUM-HIGH.
- The Game Developer "Making Horizon Zero Dawn's machines feel like living creatures" article has no overlap numbers; it says turn speed had to be capped because turning too fast made the Behemoth lose its sense of weight, and that weight was sold by animation, sound, particles and camera shake together. — [Game Developer](https://www.gamedeveloper.com/design/making-i-horizon-zero-dawn-i-s-machines-feel-like-living-creatures). HIGH for text.
- The Horizon Forbidden West Game Developer article has no animation numbers (kangaroo-inspired hopping, whip attack from a pouch). — [Game Developer](https://www.gamedeveloper.com/game-platforms/evolving-the-machine-creatures-of-horizon-forbidden-west). HIGH for absence.
- The 80.lv and GameAnim pages for the Oud talk are only summaries with no numbers. — [80.lv](https://80.lv/articles/horizon-zero-dawn-beasts-animation-production), [GameAnim](https://www.gameanim.com/2019/12/14/bringing-life-to-the-machines-of-horizon-zero-dawn/). HIGH for absence.

### Inferences
- A "turn lag" of 6 and 12 frames is a different mechanism from keyed overlap: it delays a whole group of bones against the root motion when the heading changes. It supports a rule "turn response grows head, body, tail" but does not give a per-bone delay along a 6-segment tail.

### Gaps
- The talk's frame rate; any per-joint overlap number from Guerrilla.

---

## 1. Professional creature and animal animation: workflow and numbers

### Takeaway
Professional sources agree on process (animal reference first, few strong poses, main masses before details, tail last, weight from timing and secondary lag) but give almost no numbers for overlap, settle or idle intervals. The few real numbers are: Horizon's 0/6/12 frame group lag, Horizon's idle-variation randomiser (±1.2, new value every 1.5 s, smoothed), Williams' walk step timings for humans, and biomechanics equations (section 3).

### Cited Findings

Process and workflow
- **Guerrilla workflow for a creature (Longleg)**: eight steps: concept art, final model, animation rig, reference footage, blocking with and without controls, animation network, final polish, in game; first versions "felt too much like a bug". — [Game Developer](https://www.gamedeveloper.com/design/making-i-horizon-zero-dawn-i-s-machines-feel-like-living-creatures). HIGH.
- **Reference by energy, then test with few poses**: Oud: take the "energy" of the reference, "test it with a few poses or a quick animation test", then build; sometimes copy frame by frame. — [YouTube transcript source](https://www.youtube.com/watch?v=50mIKB-NACU). MEDIUM-HIGH.
- **Alpha phase**: two animators per creature for 3 months, then polish passes of 2 to 3 weeks per creature with director feedback and a full second feedback loop. — same transcript. MEDIUM-HIGH. (Shows that polish is a human review loop at studio scale.)
- **Trico procedural order**: processing runs "from main parts to details: body, legs, head, then fingers"; the base walk is hand-keyed (no mocap); the walk is a loop of 4 motions, one per leg, with landing-point checks at set timings; feet are pinned so they do not slip; neck first used forward kinematics, later a "Lion Dance Method" that sets head position/rotation and computes the neck afterwards; body bend angle is limited "to avoid extreme contortion". — [genDESIGN CEDEC 2017 deck](https://docs.google.com/presentation/d/1cYDabTQGYe09w3PyUU4XLrDn2fHy9X5eJIFUjVDt89U/htmlpresent). HIGH for slide text; no timings in the deck.
- **Quadruped blocking (animator at Rocket 5 Studios)**: pose four major keys (two stride, two passing); key all major elements on the same frames so timing can be slid; hips, chest and head act as three offset "bouncing balls" for follow-through; animate the tail last, one rotation axis at a time; toes and tails can wait; cycles must be symmetrical or the walk hitches; flat tangents slow the apex; example slow walk cycle of 40 frames; spine flexibility is what separates a rhino from a cheetah. No frame delays given for head or tail. — [Game Developer, Cathy Feraday Miller](https://gamedeveloper.com/art/animating-four-legged-beasts). HIGH for text.
- **Williams (Survival Kit)**: "four legged animals walk like two of us joined together, one slightly ahead of the other, two sets of legs slightly out of phase"; a four-legged walk has two main extremes (chest up, chest down); the head goes down as the chest goes down and comes up "slightly later than the chest", with a delay whose number the OCR garbled ("DELAYED 2 OR ..."); study Muybridge, whose grids show highs and lows; walks of medium animals (horse, dog, large cat) transfer to others by size, weight and "the intervals of their feet landing"; the follow-through list of "hair, fat, tails etc." is the fourth layer after body, then legs, then head; uses "successive breaking of joints". Human walk timing: 8 frames per step = very fast walk (4 steps/s), 12 frames = slow run / cartoon walk (3 steps/s), per the same OCR; frames at 24 per second. — [archive.org OCR](https://dn721807.ca.archive.org/0/items/taskav-01/The__Animator%27s_Survival_Kit%5B1%5D_text.pdf). MEDIUM (OCR; the delay number is not usable).
- **Rockstar horses**: do not couple gait tightly to speed; each gait has an ideal and a full speed range that overlap; transitions as one-shot clips caused uncontrollable speeds, unpredictable foot cycles and slow-mo/super-speed, so they switched to "continuous acceleration and deceleration" cycles whose duration is independent of the asset; canter deceleration is "collected" (compressed legs and body, head up) and acceleration "extended" (head down); "Don't. STOP. Moving": loop-based start and stop with layered head and tail shakes; shared rhythm sync tags and "phase" for fully synced motion; canter and gallop are three-beat gaits with irregular front-foot intervals. No numbers in the deck. — [RDR2 horses GDC 2021 slides](https://gta.com.ua/img/news/making-horses-rdr2-gdc2021.pdf). HIGH for slides.
- **Frontier JWE (animation programmer Oliver Powell, 2019)**: hand-keyed locomotion sets blended across speed and turn curvature; partial/additive twitches, head shakes, sniffs and roars layered out of phase with locomotion; procedural headlook twists neck bones with the physics engine "adding weight and leading the motion"; body rotation and height follow whichever foot is in contact; long-necked quadrupeds keep the head level with the horizon; bipeds pitch into slopes with less roll than quadrupeds; long dragging tails use animation-driven ragdoll with some joints stiffened and some loosened to keep the silhouette. No numbers. — [MCV/Develop](https://mcvuk.com/development-news/animation-frontier-explains-how-the-studio-brought-its-dinosaurs-to-life-in-jurassic-world-evolution). HIGH for text.
- **Prehistoric Kingdom**: moving to bespoke start and stop transitions ("kick off the ground or take a big first step") rather than engine-filled sliding, at higher animation workload; dedicated jiggle bones for fat and muscle on thighs, sides and dewlap of large animals. No numbers. — [devlog 30 mirror](https://devtrackers.gg/prehistoric-kingdom/p/3e476811-devlog-30-june). MEDIUM (a mirror of the devlog).
- **Paleopines (Sarcosuchus)**: reusing a similar dinosaur's animation set as base saves time on pacing, foot placement and clip length; "timing is the biggest priority"; keeping the tail's designed curve while rotating joints for overlap "proved more difficult than expected"; up to 50 animations per species. — [Paleopines](https://paleopines.com/development-blog/dino-diaries-18-sarcosuchus/). MEDIUM (small studio blog).
- **Saurian**: a biomechanics expert (Michael Habib) reviewed the walking and trotting animation of an armoured dinosaur and produced rough speed estimates; no gait numbers published. — [Cliqist](https://cliqist.com/2019/12/18/art-and-science-in-saurian/). MEDIUM (press piece).

Weight, timing, variation
- **Weight = lag plus restraint**: heavier parts lag further and stop more slowly; overlap only what drives the next action; heavy follow-through compensates for skipped anticipation on large fast objects. No numbers. — [Game Developer, Adding Weight part 5](https://gamedeveloper.com/design/adding-weight-to-your-game-design-part-5-follow-through-overlap). MEDIUM (blogger).
- **Heavy animals bob less**: forum advice that a T. rex tail sways side to side as counterweight and that each tail bone's animation should happen "later and later" toward the tip. — [Blender Artists thread](https://blenderartists.org/t/t-rex-test-animation/1444558). LOW (single forum post).
- **Idle variation by blend randomiser (Horizon)**: three loops (centre plus two with body and legs leaning left and right) mixed by a randomiser with range ±1.2, a new value every 1.5 s, smoothed by a smoothing node, to stop the cycle repeating; chosen over physics for control. — [YouTube transcript source](https://www.youtube.com/watch?v=50mIKB-NACU). MEDIUM-HIGH.
- **Turn cycles**: Horizon authored a 0, 90 and 180 degree-per-cycle walk (the 90 degree loop returns to start in four cycles, the 180 in two); curve length rules: for 90 degrees the end point is half the straight distance X to the side, for 180 degrees X/4 doubled; keep foot rhythm identical across clips so blending works. — same transcript. MEDIUM-HIGH.
- **Overlap offsets (vendor blog, unsourced)**: torso to shoulders 1 to 2 frames, shoulders to elbows 2 to 3, elbows to hands 2 to 3, head to hair tips 2 to 4; settle: hair 4 to 8 frames, capes 3 to 6, soft tissue 1 to 3; 2 to 3 frames at 24 fps is about 1/10 s. The blog names no source for the numbers. — [RebusFarm blog](https://rebusfarm.net/blog/follow-through-and-overlapping-action-the-animation-principle-that-prevents-stiff-motion). LOW (vendor, human-body numbers, unsourced).
- **Biological rates (derived from allometry, not animator sources)**: resting breathing frequency of mammals about 0.89 M^-0.26 Hz with M in kg (a 1991 JEB paper agrees with Stahl's 1967 fit); birds about 262 W^-0.26 breaths/min with W in grams. 0.89 Hz is about 53 breaths/min at 1 kg. — [JEB 1991 abstract page via search](https://cob.silverchair.com/jeb/article/161/1/533/6425/The-relationship-between-body-mass-and-ventilation), [Condor 1968](https://sora.unm.edu/sites/default/files/journals/condor/v070n04/p0358-p0365.pdf). MEDIUM (formulas quoted by the search summary; I did not open the PDFs). Using it for a dinosaur is an extrapolation.

### Inferences
- For a 1000 kg animal the mammal formula gives 0.89 x 1000^-0.26 = 0.15 Hz, about 9 breaths per minute, a 6.7 s breath (derived). Dinosaur respiration was not mammalian; use only as an order-of-magnitude check and let the lead pick the visible rate.
- The "later and later toward the tip" rule is common across forum, Williams ("successive breaking of joints") and Guerrilla's group lag; only Guerrilla gives numbers, and those are for turn response.

### Gaps
- No primary source gives blink intervals, idle fidget intervals, or hold lengths. No primary number for overlap delay per joint on a creature chain. No numbers from Shadow of the Colossus, Monster Hunter, Planet Zoo, ARK, ILM/Tippett, Walking with Dinosaurs, Sumida lectures, Muybridge-based frame tables or Jonathan Cooper's book (the excerpt of Cooper's twelve-principles chapter has no frame counts, already in earlier notes).
- Last Guardian: tail, weight and timing values are not in the CEDEC deck. Monster Hunter: searches returned only motion-capture and design coverage; no animation-technique numbers. Jurassic Park: ILM pages describe the Dinosaur Input Device and elephant/rhino reference but no timing numbers ([ILM](https://www.ilm.com/vfx/jurassic-park/), UNVERIFIED for numbers).

---

## 2. Chains (necks, tails, spines): overlap technique and procedural equivalents

### Takeaway
Hand-keyed technique is: key the primary motion first, then offset each chain joint later toward the tip, with the tip lagging most and the heaviest part lagging furthest; do it last and one axis at a time. Published numbers are weak (Horizon 0/6/12 frames for turns; an unsourced 1 to 4 frames per joint for human parts). The best numeric handle is a second-order filter (frequency f, damping zeta, response r) that an agent can run offline on a driver curve and bake into keys.

### Cited Findings

Hand-keyed overlap
- Offset every joint's keys later toward the tip once the main animation is nearly done; the sway of a tail comes from the pelvis shifting toward the stance leg. — [Blender Artists](https://blenderartists.org/t/t-rex-test-animation/1444558). LOW.
- Animate the tail last, one rotational axis at a time; a slow walk cycle example of 40 frames. — [Game Developer, Feraday Miller](https://gamedeveloper.com/art/animating-four-legged-beasts). HIGH.
- Animation-curve shapes (ease, anticipate, overshoot) carry inertia in keyed animation; procedural motion loses that unless it uses a dynamic model. — [t3ssel8r transcript](https://www.youtube.com/watch?v=KPoeNZZ6H4s). HIGH.
- Frontier keeps some ragdoll tail joints stiff and others loose "to preserve each species' silhouette", which shows that an unconstrained chain gives a noodle. — [MCV/Develop](https://mcvuk.com/development-news/animation-frontier-explains-how-the-studio-brought-its-dinosaurs-to-life-in-jurassic-world-evolution). HIGH for text, no numbers.
- Guerrilla's "dangling" tail and body (before the delayed blend) read as light; lagging body then tail made it read as heavy. — [Oud transcript](https://www.youtube.com/watch?v=50mIKB-NACU). MEDIUM-HIGH.
- Trico's neck: head position and rotation first, neck solved afterwards, with rotation axis placed far forward on the head. — [genDESIGN deck](https://docs.google.com/presentation/d/1cYDabTQGYe09w3PyUU4XLrDn2fHy9X5eJIFUjVDt89U/htmlpresent). HIGH.

Second-order dynamics (t3ssel8r), the one fully numeric chain model
- The system y with input x: y + k1 y' + k2 y'' = x + k3 x'. Parameters: f = natural frequency in Hz (speed of response and ringing frequency; "does not affect the shape"), zeta = damping (0 undamped; 0 to 1 underdamped, vibrates; at or above 1 no vibration; 1 is critical damping, what Unity SmoothDamp uses), r = initial response (0: slow start; positive: reacts at once; above 1: overshoot; negative: anticipation; "a value of 2 for r is typical" for a mechanical connection). — [t3ssel8r transcript](https://www.youtube.com/watch?v=KPoeNZZ6H4s). HIGH.
- His own example values: robot body zeta 0.5, r -2 for anticipation before fast moves; body orientation zeta 1, r 0 for smooth turning; head orientation the same but with a smaller f "to make it lag behind the body as a sort of secondary motion". — same. HIGH.
- Constants (code port): k1 = zeta/(pi f), k2 = 1/(2 pi f)^2, k3 = r zeta/(2 pi f); semi-implicit Euler step y += T y'; y' += T (x + k3 x' - y - k1 y')/k2; stability clamp k2 >= max(T^2/2 + T k1/2, T k1). — [Godot/C# port gist](https://gist.github.com/Andicraft/ab605dda924a0321e755abf8f573ebd7); stability bound T < sqrt(4 k2 + k1^2) - k1 stated in the transcript. HIGH for the port (code read), HIGH for the bound (spoken).
- The VRChat docs port gives the same three controls and states that negative R "go[es] backwards at first". — [VRC docs](https://chemicalcrux.github.io/vrc-docs/docs/code/best.crux.animator-dynamics/sources/second-order-dynamics). MEDIUM.
- Other procedural chain techniques named in studio sources: spring-damper for overshoot (Rosen, earlier notes), jiggle bones (Prehistoric Kingdom, above), ragdoll chains (Frontier). Verlet and spring chains: no numeric guidance found in studio sources.

### Inferences (derived, mine)
- Per-joint lag from a chain of filters: give joint i a frequency f_i = f_0 / (1 + c i) (c chosen by project) or run each joint's filter on its parent's output (follow-the-leader). Both produce a delay growing along the chain and amplitude changes set by zeta. No source gives c.
- Standard underdamped second-order results (control theory, not from the sources above, derived): overshoot = exp(-pi zeta / sqrt(1 - zeta^2)): zeta 0.3 gives 37 percent, 0.5 gives 16 percent, 0.7 gives 4.6 percent, 1.0 gives 0. About 2 percent settling time is about 4/(zeta 2 pi f): f 1.5 Hz with zeta 0.5 settles in about 0.85 s, 17 ticks. So the number of visible overshoots before settle is at most about 1 for zeta of 0.5 or higher and rises as zeta falls; a clip of a heavy animal should stay at zeta 0.5 or above (chosen, not published).
- Because a baked clip is just keys, the agent may run this filter offline at 20 or 60 samples per second against a root-driven curve, then reduce keys. This avoids a runtime dependency and keeps the cuboid rig. The T < sqrt(4 k2 + k1^2) - k1 bound is irrelevant offline when T is small; check it only if the project ever runs it live.
- Natural lag of a rigid tail: treat a tail of length L pivoted at the base as a uniform rod; its swing period is T = 2 pi sqrt(2L/(3g)) (derived, standard physical-pendulum result): L 1 m gives 1.64 s (33 ticks), 2 m 2.32 s (46), 3 m 2.84 s (57), 4 m 3.28 s (66), at real-world scale with 1 block = 1 m. A tail swing in a clip much faster than this period needs an active driver (muscle); much slower is a drag. Treat the band as 0.5x to 2x of passive period (chosen).

### Gaps
- No published amplitude growth or decay law along a tail or neck (does the tip swing more or less than the base?). Oud and Williams give timing only. Skinned-mesh "noodle vs rod" avoidance is described qualitatively only (Frontier stiffening, Trico bend limit).

---

## 3. Biomechanics as a check, not a target speed

### Takeaway
Dimensionless equations give plausibility bands for stride period, duty factor and gait order from hip height alone. They agree on period within about 15 percent across sources but disagree on stride length by up to 40 percent for heavy animals, so use wide bands and never set a speed from them.

### Cited Findings
- **Bird regression with a dinosaur worked example (Bishop et al. 2018, PLoS ONE, 45 g to 80 kg birds)**: with v* = v / sqrt(g h) = sqrt(Froude) and S* = stride / hip height, duty factor beta = 0.5278 v*^-0.3651 (r2 0.79); S* = A v* + B with A = -0.2226 log10(m) + 1.4957 and B = -0.1058 log10(m) + 1.2004 (r2 0.92, m in kg); worked example 8000 kg Tyrannosaurus, leg length 3.1 m, 5 m/s: hip height about 2.99 m, v* 0.92, duty factor about 0.54 (never airborne), stride 4.08 m, stance 0.43 s, stride frequency about 1.2 Hz (derived from v/S); extrapolation error claimed about 3 percent or less, hip height and mass uncertain. — [Bishop et al. 2018](https://pmc.ncbi.nlm.nih.gov/articles/PMC5821450). HIGH (read; I re-derived the example).
- **Ground bird (earlier notes, still the best explicit fit)**: relative stride length 2.14 Fr^0.26, duty factor 0.56 Fr^-0.14. — [Hancock et al. 2007](https://people.ohio.edu/stevensn/documents/Hancock%20et%20al%202007%20Tinamous%20early%20view.pdf). HIGH (earlier pass).
- **Elephants (largest living walker)**: lateral-sequence footfall at all speeds, limb phase shifting toward 25 percent as speed rises; duty factor greater for forelimbs than hindlimbs; hindquarters reach an aerial phase at slower speeds; at high speed duty factor falls below 0.5 yet no whole-body aerial phase; speed increases come from stride frequency except at the fastest speeds; smaller elephants use greater relative stride frequency and length; aerial phase at Froude around 1; study of 2400+ strides from 62 elephants at 0.40 to 6.8 m/s. — [Hutchinson et al. 2006 (search summary)](https://cob.silverchair.com/jeb/article/209/19/3812/16362/The-locomotor-kinematics-of-Asian-and-African). MEDIUM (could not open the full text; abstract-level).
- **Stride frequency scales with mass**: at equivalent speeds in each gait, stride frequency scales with about the -0.15 power of body mass; 1988 JEB paper abstract. — [PubMed 3193059](https://www.pubmed.ncbi.nlm.nih.gov/3193059/). HIGH for the abstract. The 1974 Science paper (trot-gallop transition frequency) exists but I could not confirm its fitted exponent. — [Heglund, Taylor, McMahon 1974 listing](https://www.scilit.net/publications/f00aff40fd63ae95b7306dcfa2bf45a2). UNVERIFIED for the number.
- **Walk-run transition**: humans switch near Froude 0.5; the simple inverted-pendulum model cannot walk above Froude 1; reduced-gravity tests kept the same Froude number. — [Kram et al. summary, PMC3639764](https://pmc.ncbi.nlm.nih.gov/articles/PMC3639764/). MEDIUM (search summary of the paper). Quadrupeds change gait near Froude 0.4 to 0.6 (earlier notes).
- **Head bobbing**: hold phase (head still relative to the world) and thrust phase; hold fraction falls linearly as speed rises; hold starts near the onset of single-limb support; at the fastest speeds the bob disappears and the neck stays extended. — [PMC3987125 quail](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC3987125/), [Hancock et al. 2014 listing](https://people.ohio.edu/stevensn/documents/Hancock%20et%20al%202014.pdf). MEDIUM (search summaries). No published head-bob data for theropods.
- **Turning heavy theropods**: a 2007 study estimated a 45 degree turn on one leg took about 1 to 2 s for T. rex (press and secondary summary only). — [NBC News on Hutchinson et al.](https://www.nbcnews.com/id/wbna19070477). LOW-MEDIUM.
- **Tail**: only qualitative (counterbalance, stiffened in later theropods). — earlier notes. No amplitude numbers.
- **Alexander formulas, earlier notes**: relative stride length 2.3 Fr^0.3 (derived there from Alexander 1976). — [Alexander 2006](https://pmc.ncbi.nlm.nih.gov/articles/PMC1634776).

### Inferences (derived, mine)
Formulas an agent can evaluate for hip height h in metres (1 block = 1 m assumed; scale by the lead's block size if different) and g = 9.81:
1. Froude Fr = v^2 / (g h). Use only as a ratio check; the mod sets real speeds in game.
2. Stride period (seconds) T = (S* / v*) sqrt(h / g), with v* = sqrt(Fr) and S* from any of: Alexander 2.3 Fr^0.3; tinamou 2.14 Fr^0.26; Bishop A v* + B for the animal's mass. In ticks, multiply by 20.
3. Duty factor beta = 0.5278 v*^-0.3651 (Bishop); walks have beta above 0.5; a walk cycle whose feet are each down for under half the cycle is a run.
4. Quadruped lateral-sequence walk: contacts at 0, 25, 50, 75 percent of the cycle (hind, same-side fore, opposite hind, opposite fore); trot diagonal pairs 50 percent apart (earlier notes).

Derived numbers (stride period in ticks, Alexander curve vs Bishop 100 kg bird fit, at Froude 0.25, 0.5, 1):

| hip height m | Fr 0.25 (Alex, Bishop) | Fr 0.5 | Fr 1 |
|---|---|---|---|
| 0.5 | 14, 14 | 12, 11 | 10, 9 |
| 1 | 19, 19 | 17, 16 | 15, 13 |
| 2 | 27, 27 | 24, 22 | 21, 18 |
| 3 | 34, 33 | 29, 27 | 25, 23 |

- The two models agree on stride period within about 15 percent. Stride length at Froude 1 for an 8000 kg animal is 1.41 h by the Bishop fit versus 2.3 h by the Alexander curve: a 40 percent spread, so a stride-length check needs a band of at least plus or minus 30 percent (consistent with Alexander's factor 1.5 on speed, earlier notes).
- Stride period scales as sqrt(h): doubling hip height lengthens the period by 1.41. The Heglund -0.15 mass exponent predicts a smaller change (a 10x heavier animal has stride frequency lower by 29 percent).
- Duty factor for the check table: Fr 0.1 gives about 0.80, 0.25 gives 0.68, 0.5 gives 0.60, 1 gives 0.53, 2 gives 0.47.
- Limb pendulum: a leg swinging freely has period of the same form as the rod formula in section 2; at preferred walking speed stride frequency is near passive pendulum frequency in humans. — see [Hansen et al. 2017 summary, via search](https://vbn.aau.dk/ws/files/257753958/art_3A10.1038_2Fs41598_017_01972_1.pdf) (UNVERIFIED, abstract-level). I do not offer a published pendulum threshold.
- Rosen's bob rule (earlier notes): bounce height is proportional to step time squared. A walk bob amplitude should shrink about 4x when stride frequency doubles. Heavy animals bob less (elephant never airborne).

### Gaps
- No published stance-duration or duty-factor tables for quadruped sauropod or ceratopsian dinosaurs beyond the earlier notes; no theropod head-bob numbers; no tail swing amplitude or phase numbers; Heglund 1974 slope unverified; elephant paper not read in full.

---

## 4. Automated motion-quality metrics that need only joint transforms

### Takeaway
Research gives clear definitions for skate, float, penetration, joint-velocity cap, joint limit violation, self-intersection, balance, jerk and spectral smoothness, but almost no thresholds that transfer to a cuboid dinosaur. Most thresholds are for human meshes in metres. Every pass/fail number must come from reference clips the lead approves, or from derived scale-free rules (fractions of hip height, one texel = 1/16 block).

### Cited Findings (definition | published threshold | needs project calibration?)

Contact metrics
- **Foot skate (PhysDiff)**: average horizontal displacement of foot joints that touch the ground in two adjacent frames; no contact threshold stated. **Penetrate / Float**: distance from ground to the lowest mesh vertex below / above the ground, tolerance 5 mm; **Phys-Err** = Penetrate + Float + Skate; baseline values 13 to 32 mm for text-to-motion on human data. — [PhysDiff, ar5iv](https://ar5iv.labs.arxiv.org/html/2212.02500). HIGH for definitions. Calibration needed: yes (human units).
- **Contact detection (PhyMotion, appendix J.2)**: foot in contact when the lowest sole vertex height < 0.02 and sole-position norm < 0.05 (units not stated in the text I read; both likely metres and metres per frame at 16 fps); sliding = contact x displacement x dt; ground penetration depth max(0, -h); floating = foot-to-root displacement ratio outside 0.6 to 1.75; balance = distance from projected centre of mass (pelvis weight 3, other joints 1) to the support polygon (convex hull of contacting ankles), clipped at 0.5 and set to 1.0 with no contact; Fcon = 1 - (sum of four terms)/4. — [PhyMotion appendix](https://arxiv.org/abs/2605.14269). HIGH for definitions and constants as printed; MEDIUM that units are metres. Calibration: yes.
- **Self-penetration**: percent of mesh triangle pairs that intersect per frame; 2 percent treated as normal baseline and above 20 percent as severe for clean SMPL meshes. — same. HIGH. Cuboid rigs have deliberate cube overlap at joints, so the baseline must be measured on the rig at rest, not copied.
- **Joint angular velocity cap**: fraction of joint-frame pairs where the finite-difference angular speed exceeds a per-joint maximum; **joint limits**: fraction of frames where a joint leaves [qmin, qmax]. No creature values. — same. HIGH for definitions; calibration: yes.
- **Skate/float definitions differ**: SimDiff computes penetration on skeleton joints rather than mesh vertices; a survey reports no standard physical-plausibility metric. — [SimDiff](https://arxiv.org/html/2509.20927v1), [Human Motion Generation: A Survey](https://arxiv.org/pdf/2307.10894) (via search summary). MEDIUM.
- **Kovar footskate cleanup (2002)**: constraints pin planted feet with IK; no threshold read. — [Wisconsin page](https://research.cs.wisc.edu/graphics/Gallery/kovar.vol/Cleanup). MEDIUM.

Smoothness
- **Log dimensionless jerk**: LDLJ = -ln[(T^5 / V^2) integral |d2v/dt2|^2 dt] with T duration and V peak speed (v being the speed profile). **SPARC**: arc length of the normalised Fourier magnitude spectrum of the speed profile, SPARC = -integral sqrt((1/wc)^2 + (dV/dw)^2) dw up to an adaptive cutoff wc (lowest frequency beyond which the spectrum stays under 0.05, capped at about 10 Hz in common libraries); both pass the three smoothness properties; SPARC was designed to be insensitive to temporal scaling; no pass/fail threshold in the sources. A 2026 audit argues SAL-style measures grow with recording length. — [monalysa docs](https://monalysa.readthedocs.io/en/latest/smoothness.html), [scikit-digital-health SPARC](https://scikit-digital-health.readthedocs.io/en/latest/ref/generated/skdh.features.SPARC.html), [audit arXiv 2610.17427](https://arxiv.org/pdf/2610.17427). HIGH for formulas; defaults MEDIUM (two libraries disagree on 10 vs 20 Hz). Threshold: none; use as a relative score between versions of one clip or against lead-approved clips of similar length.
- **Motion stability index (MSI)** was used for skeleton-agnostic animal motion: learned model 8.78 vs retargeting 9.93 (x10^3), no pass line. — [How to Move Your Dragon](https://arxiv.org/html/2503.04257v2). MEDIUM.
- **Direction-reversal and flicker counts, loop-seam value and slope mismatch, key beyond clip length**: no published thresholds; earlier project notes list them. Open-source tooling for games reports "pop" (last differs from first, per bone, in degrees or metres) and "speed hitch across the seam" but is hobbyist work. — [Blender animation skill](https://github.com/EL4CTEO/blender-skills/blob/main/skills/blender-animation/SKILL.md), [assetforge PR 40](https://github.com/clockgrove/assetforge/pull/40). LOW (not professional sources).

Keyframe reduction and compression error
- **Object-space error with virtual vertices (ACL)**: error is measured on points a fixed distance from each bone transformed through the hierarchy, because a small parent error can become a large child error (his example: removing a pelvis key moves a fingertip); two orthogonal vertices per bone, since one on the rotation axis can hide error; suggested distances roughly 2 to 10 cm for character bones, 1 to 10 m for root and camera or large objects; the default precision in Unreal's integration is 0.01 cm, "appropriate for cinematographic quality"; ACL does not guarantee the threshold. — [Frechette, accuracy post](https://nfrechette.github.io/2016/11/01/anim_compression_accuracy/), [ACL docs](https://github.com/nfrechette/acl/blob/develop/docs/error_metrics.md), [Unreal ACL docs](https://dev.epicgames.com/documentation/unreal-engine/animation-compression-library-in-unreal-engine). HIGH for definition, MEDIUM for the 0.01 cm default (search summary). Calibration: choose the virtual-vertex distance per bone as the far end of its child cube; the threshold is the project's (derived suggestion below).

Balance and frequency
- **Balance**: projected centre of mass inside the support polygon of contacting feet is a classic static criterion; PhyMotion uses a continuous distance; for non-periodic complex motion contact detection is unreliable, so the check is weak for dynamic gaits. — [PhyMotion](https://arxiv.org/abs/2605.14269), [HumanScore](https://arxiv.org/abs/2604.20157), [virtual-human balance, arXiv 0707.3562](https://arxiv.org/pdf/0707.3562). MEDIUM. Calibration: yes; only meaningful for slow quadruped and biped walks and standing poses, not runs.
- **Periodicity**: DeepPhase extracts a phase and frequency per latent signal from a periodic autoencoder; the author notes that DFT phase shows discontinuities for signals not periodic over the window. — [Periodic Autoencoder explanation](https://ianxmason.github.io/posts/PAE/), [SIGGRAPH history entry](https://history.siggraph.org/?p=214346). MEDIUM. No threshold; a plain FFT of a looped clip (dominant frequency equals 1 / cycle length; low energy in non-harmonic bins) is my derived check.
- **Text-to-motion evaluation (FID, R-Precision, diversity)** needs reference datasets and is not computable for one clip. — [How to Move Your Dragon](https://arxiv.org/html/2503.04257v2). HIGH.
- **Gap noted by the survey**: no standard physical-plausibility metric for generated motion. — [Human Motion Generation: A Survey](https://arxiv.org/pdf/2307.10894). MEDIUM.

### Inferences (derived, mine)
- Scale-free tolerances: express skate and float as a fraction of hip height. The only published human numbers (5 mm on about 1 m stature, 0.02 contact height) suggest 0.5 to 2 percent of leg length as an order of magnitude; the project should pick from approved clips. A finer limit than 1/16 block (one texel) at the rendered scale cannot be seen, so a visibility floor is 1/16 block, or 1/32 block for sub-texel interpolation; derived from the rig scale, not from a source.
- A cuboid chain error budget: measure end-effector error in object space at the far corner of each bone's child cube (the ACL virtual-vertex idea) rather than in local degrees; require less than 1/16 block (derived).
- For cyclic clips, the loop seam is both a value (C0) and a slope (C1) check; Catmull-Rom needs wrap neighbour keys at the seam (earlier notes cite Eyelib). The slope mismatch is best normalised by the mean speed of that channel; no source gives a value.
- Cycle symmetry checks: left/right phase offset of 0.5 for trot, quarter offsets for lateral walk; swing/stance times equal on left and right within a chosen tolerance. Basis: Feraday Miller on symmetry; Hildebrand phases (earlier notes). Tolerance: none.
- Momentum plausibility: no source found; the closest, PhyMotion's dynamic feasibility, needs a human body at 70 kg.

### Gaps
- No studio talk found on "animation linting" for creature clips; all tools found are open-source or hobbyist. No published thresholds for loop seam, jerk, node count versus noise, or symmetry. No ACL source for a character-bone error limit at a visibility level.

---

## 5. Machine-authored animation, 2024 to 2026

### Takeaway
Reported evidence says language models plan motion plausibly but place and time joints poorly; image or video review helps but is not quantified for keyframe quality; the strongest workflows split planning (model) from joint solving (solver, IK, constraints) and add numeric checks. No source tests an agent writing keyframes for a cuboid creature rig.

### Cited Findings
- **How Much Do LLMs Know about Human Motion?** (Kunhang Li, Jason Naradowsky, Yansong Feng, Yusuke Miyao, arXiv 2505.21531): Claude 3.5 Sonnet best body-part placement accuracy 73.52 percent (hierarchical low-level planning), lowest 52.60 percent (Llama-3.1-70B); high-level plan feasibility about 4.5 of 5; whole-animation score 3.29 versus oracle 4.57; timing mostly whole and half seconds; piece-by-piece and hierarchical querying improved results. — [arXiv HTML](https://arxiv.org/html/2505.21531v2). HIGH.
- **Kubrick: Multimodal Agent Collaborations for Synthetic Video Generation** (Liu He, Yizhi Song, Hejun Huang, Pinxin Liu, Yunlong Tang, Daniel Aliaga, Xin Zhou, arXiv 2408.10453): Director, Programmer and Reviewer agents write Blender Python; Reviewer sees screenshots and character motion data and returns feedback; reports higher quality and instruction-following than commercial video generators on five metrics and a user study. Iteration counts and reviewer limits are from the earlier-pass reading. — [arXiv abs](https://arxiv.org/abs/2408.10453), [HTML](https://arxiv.org/html/2408.10453v2). HIGH for abstract; earlier notes for details.
- **ArtiMo: Agent-Driven Articulated Mesh Animation** (Chunyu Zou, Peng Dai, Yi-Hua Huang, Ze Yuan, Jingwei Huang, Yeming Yao, Xiaojuan Qi, arXiv 2608.20699, Aug 2026): zero-shot LLM plus VLM agent combines URDF kinematic constraints with planning; a planner sets timing and joint states, Blender exports glTF animation; a VLM reviews compact rendered keyframes and motion cues and the agent corrects iteratively; introduces a benchmark of 21 articulated-object categories; the abstract gives no metrics or numbers. — [arXiv abs](https://arxiv.org/abs/2608.20699). MEDIUM (abstract only; claims "significantly outperforms baselines").
- **How to Move Your Dragon** (Wonkwang Lee et al., arXiv 2503.04257): text-to-motion for 70+ animal species (Truebones Zoo, about 1K motions augmented to about 26K) on arbitrary skeletons via tree positional and rest-pose encodings; 65.6 percent user preference; no foot-skate metric; limitations: root translation not modelled, augmented skeletons may violate symmetry, balance or anatomy. — [arXiv HTML](https://arxiv.org/html/2503.04257v2). HIGH for the abstract-level and results listing.
- **Joints, Camera, Action!** (Rotstein, Tewel, Tessler, Maron, Chechik, Litany, Kasten, Atzmon, arXiv 2610.28632, Oct 2026): co-generates 3D motion for a supplied rig of any topology plus video, trained on about 200K pairs; supports keyframe-based control; no numbers on the page. — [arXiv abs](https://arxiv.org/abs/2610.28632). MEDIUM (abstract only).
- **Quadruped datasets and generation**: AnimalML3D (3720 descriptions, 1240 motions, 36 animals, Nov 2023), DogML (8048 clips), QUAD-LOCO (about 48,000 pairs from a Spot robot), QuadFM (11,784 clips, March 2026), Uni-Mo/Quad-Imaginarium (7,488 robot motions, 96.7 percent real-robot success on 392 sampled motions; "success" undefined). — [OmniMotionGPT/AnimalML3D](https://arxiv.org/html/2311.18303), [MotionGlot](https://arxiv.org/abs/2410.16623), [QuadFM](https://arxiv.org/abs/2603.24021), [Uni-Mo](https://arxiv.org/abs/2606.28237) (via search and fetch summaries). MEDIUM. These target physical robots or learned skeleton motion, not keyed game clips.
- **In-betweening**: CondMDI (arbitrary sparse keyframes, human only); a 2025 character-agnostic in-betweening plus physics adaptation; NeMF evaluates with FID and foot skating only because reconstruction error is a poor guide. — [CondMDI](https://arxiv.org/abs/2405.11126v2), [scalable in-betweening](https://arxiv.org/html/2504.09413v1), [NeMF](https://arxiv.org/pdf/2206.03287). MEDIUM (search summaries).
- **MotionScript** (Yazdian, Lagasse, Mohammadi, Liu, Cheng, Lim): rule-based natural-language description of 3D human motion; adding its captions improves out-of-distribution generation. — [arXiv abs](https://arxiv.org/abs/2312.12634). MEDIUM.
- **No source found** for LLM agents authoring GeckoLib or Bedrock keyframes, or for IK-first agent authoring with measured quality. The IK-first idea has precedent in Trico (foot landing points chosen, then posture solved) and in footskate cleanup, not in agent papers. — [genDESIGN deck](https://docs.google.com/presentation/d/1cYDabTQGYe09w3PyUU4XLrDn2fHy9X5eJIFUjVDt89U/htmlpresent), [Kovar et al.](https://research.cs.wisc.edu/graphics/Gallery/kovar.vol/Cleanup).
- **Studio-scale review loops are human**: Guerrilla's polish was 2 to 3 weeks per machine with director feedback and a second loop. — [Oud transcript](https://www.youtube.com/watch?v=50mIKB-NACU). MEDIUM-HIGH.

### Inferences
- What reportedly works: hierarchical, piece-by-piece planning; model plans, solver places joints; render review catches coarse faults. What is not shown anywhere: that VLM review improves fine timing, weight or overlap. The earlier-pass finding that reviewers misread subtle 3D detail still holds.
- With 50 to 75 percent placement accuracy (human skeleton, language-only), an agent writing raw rotations for a 30-joint chain should expect to fail on joint-level correctness, so checks (section 4) and bake-from-model (section 2) must carry the correctness load.

### Gaps
- Fetch limits: several 2026 arXiv entries only gave abstract-level content (ArtiMo, Joints Camera Action, QuadFM, Uni-Mo). Re2MoGen and the MLLM keyframe-designer papers named in earlier notes were not re-read. No video-model review study found.

---

## 6. Proposal: authoring order for an agent, and checks before a human looks

### Takeaway
Order: reference table and timing, then contact/passing poses at ticks, then primary body, then head and neck, then chains by offset or baked filter, then polish, with scripted checks at each step. The checks that have published definitions are skate, float, penetration, joint velocity, joint limits, self-intersection, balance, spectral/jerk smoothness and object-space reduction error; most thresholds must come from the project.

### 6A. Authoring order (each step tied to a source; a rig-fit note follows)

| Step | What the agent does | Source | Rig fit |
|---|---|---|---|
| 1. Reference and timing table | Collect real-animal and biomechanical references; fill a table of cycle period (ticks), duty factor, limb phase, bob and head rules from the formulas in section 3; take "energy" from the reference, then test with a few poses | Oud talk ([transcript](https://www.youtube.com/watch?v=50mIKB-NACU)); Bishop 2018 ([paper](https://pmc.ncbi.nlm.nih.gov/articles/PMC5821450)); Williams ([OCR](https://dn721807.ca.archive.org/0/items/taskav-01/The__Animator%27s_Survival_Kit%5B1%5D_text.pdf)) | Works on cuboid rigs. Skip mocap. Only for clips that exist (project rule). |
| 2. Stance and swing plan | Fix, for every foot, the contact ticks and planted positions first (foot-first, like Trico's landing points); check the plan against duty factor and limb phase | Trico deck ([slides](https://docs.google.com/presentation/d/1cYDabTQGYe09w3PyUU4XLrDn2fHy9X5eJIFUjVDt89U/htmlpresent)); Frey (earlier notes) | The agent can compute foot positions by FK from keys and iterate; no runtime IK on cuboids. |
| 3. Primary keys | 4 major keys for a walk (two stride, two passing), all major elements keyed on the same ticks; ease or Catmull-Rom, not linear | Feraday Miller ([article](https://gamedeveloper.com/art/animating-four-legged-beasts)); Rosen (earlier notes) | Directly usable. |
| 4. Body masses | Hips and chest as two offset bounces; bob amplitude set from step time squared; heavy animals use less bob | Feraday Miller; Rosen (earlier notes); Frontier body height follows contact foot ([MCV](https://mcvuk.com/development-news/animation-frontier-explains-how-the-studio-brought-its-dinosaurs-to-life-in-jurassic-world-evolution)) | Usable. |
| 5. Head and neck | Head position and rotation first, then neck joints solved or offset; head stabilisation for birds and long-necked quadrupeds (level with horizon) | Trico ([deck](https://docs.google.com/presentation/d/1cYDabTQGYe09w3PyUU4XLrDn2fHy9X5eJIFUjVDt89U/htmlpresent)); Frontier; bird head-bob phases ([PMC3987125](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC3987125/)) | Neck solve is the agent's own FK/IK script offline; the clip stores keys only. |
| 6. Chains by offset | Tail and neck: delay later toward the tip; base delay and per-joint delay chosen by the project from the table below; or bake the second-order filter with zeta at least 0.5 | Oud (turn lag 0 / 6 / 12 frames); Williams "successive breaking of joints"; t3ssel8r ([transcript](https://www.youtube.com/watch?v=KPoeNZZ6H4s)) | Fits: bake offline. Does not fit: runtime feather blends, ragdoll tails (need engine support). |
| 7. Idle and variation | Out-of-phase partial clips; variation via 2 or 3 near-identical loops mixed in code | Oud (randomiser); Frontier layered idles | Needs controller support; do not author mix logic in the clip. |
| 8. Polish | Anticipation and settle on the heavy actions, hold on contact, check arcs; human review | Cooper excerpt (earlier notes), saint11 (earlier notes), Guerrilla polish loop | Human judgement. |

Suggested starting chain offsets (project choices, flagged): the only primary numbers are 0, 6 and 12 frames at an unknown frame rate for head/neck, body, tail on a turn. If the frame rate is 30 fps, that is 0, 0.2 and 0.4 s, or 0, 4 and 8 ticks (derived; frame rate unverified). For a 6 to 8 segment chain, spread the tail's 8 ticks over the segments (about 1 tick each) and the neck's, then judge by eye. No source gives a value per segment.

### 6B. Checks before a human looks

Status: Published = a source gives the number; Derived = I computed it from a published formula; None = the project must choose it, ideally from lead-approved clips of the same animal class.

| Check | Definition | Basis | Threshold status |
|---|---|---|---|
| Loop seam value (C0) | key value at t=0 equals value at t=length per channel; no keys at or after length | Bedrock keyframe model (earlier notes); Eyelib wrap (earlier notes) | None (use 0.01 degree or 0.01 px as a floor; ACL 0.01 cm default is for compression, [Unreal ACL](https://dev.epicgames.com/documentation/unreal-engine/animation-compression-library-in-unreal-engine)) |
| Loop seam slope (C1) | velocity at seam vs mean channel speed | none published | None |
| Foot skate | horizontal displacement of a planted foot per tick, from FK, in hip heights | PhysDiff, PhyMotion ([PhysDiff](https://ar5iv.labs.arxiv.org/html/2212.02500), [PhyMotion](https://arxiv.org/abs/2605.14269)) | Published definition, human values only (0.02 height, 0.05 speed, 5 mm); project sets fraction of hip height |
| Ground float and penetration | lowest foot cube corner above and below ground during stance | same | Published tolerance 5 mm (human mesh); project sets from texel size 1/16 block |
| Joint angular velocity cap | per-bone deg per tick vs per-bone maximum | PhyMotion J.1 | Definition published, values None |
| Joint limits | fraction of frames outside [qmin, qmax] per bone | PhyMotion J.1 | Definition published, limits from the rig/lead |
| Self-intersection | cube-pair overlap beyond the rest-pose baseline | PhyMotion (2 percent normal, 20 percent severe, human mesh) | Baseline must be measured on the rig at rest |
| Euler flip | consecutive key difference above 180 degrees on an axis | earlier notes | Derived (geometry) |
| Smoothness | LDLJ and SPARC of the speed profile of key points (head tip, tail tip, each foot) | Balasubramanian 2015 via docs ([monalysa](https://monalysa.readthedocs.io/en/latest/smoothness.html)) | Formula published; relative to approved clips only |
| Reversal and flicker count | sign changes of velocity per channel | earlier notes (project drink clip history) | None |
| Stride period plausibility | clip period in ticks within band of T = (S*/v*) sqrt(h/g) x 20, band about plus or minus 25 percent; at least one gait Froude assumption stated | Alexander, Hancock, Bishop | Derived, wide band; speeds not targeted |
| Duty factor | fraction of cycle each foot is down; walk above 0.5 | Bishop 2018 | Published formula (birds); applied to dinosaurs by extrapolation |
| Limb phase | contacts at 0/25/50/75 percent of the cycle in lateral walk, 50 percent diagonal in trot; order check | earlier notes (PMC7805771) | Published (mammals) |
| Left-right symmetry | stance/swing times equal left and right | Feraday Miller (qualitative) | None |
| Chain lag order | per-bone peak time along root to tip is non-decreasing; no two adjacent chain bones peak within 0 ticks in a clip that has chain motion; tip amplitude growth or decay stated | Oud; Williams; Blender Artists | Order: published qualitatively. Per-joint delay: None (Oud's 6 / 12 frames are for turns only) |
| Overshoot count | peaks of the chain's tip about the settled value; at most 1 visible overshoot after the main action for heavy animals | t3ssel8r (zeta), standard second-order results | Derived (zeta 0.5 gives 16 percent first overshoot); limit is a project choice |
| Bounce vs step time | bob amplitude scales with step time squared | Rosen (earlier notes) | Derived |
| Idle foot rule | idle clip leaves all foot transforms equal to the planted walk pose | Frey (earlier notes) | Derived (equality) |
| Reduction error | object-space error at the far corner of each bone's child cube between the original and reduced keys | Frechette ([post](https://nfrechette.github.io/2016/11/01/anim_compression_accuracy/)) | Method published; default 0.01 cm is for film-grade; project: less than 1/16 block |
| Spectral check (cyclic clips) | FFT of key-point motion: dominant frequency equals 1/period; harmonic energy | DeepPhase ([blog](https://ianxmason.github.io/posts/PAE/)) | Method published; thresholds None |
| Balance (slow gaits only) | projected centre of mass distance to support polygon during stance | PhyMotion; classic static criterion | Published clip at 0.5 m for humans; project: fraction of hip height |
| Turn rate cap | head or body angular rate vs weight class | Guerrilla Behemoth article ([Game Developer](https://www.gamedeveloper.com/design/making-i-horizon-zero-dawn-i-s-machines-feel-like-living-creatures)) | None |

### 6C. What remains human judgement no matter what
- Whether the creature reads as heavy, alive or in character; anticipation and settle taste; silhouette readability. Guerrilla used director review loops of weeks per machine even with mocap-free keyframing ([Oud transcript](https://www.youtube.com/watch?v=50mIKB-NACU)); the LLM papers show weak timing and placement, and reviewer VLMs misread subtle 3D ([arXiv 2505.21531](https://arxiv.org/html/2505.21531v2)).
- Choosing the thresholds above, since no source supplies creature-specific values.
- Whether a scientific plausibility band conflicts with the mod's design: the project calibrates speeds in game.
- Any claim about weight sold by sound, particles and camera ([Game Developer](https://www.gamedeveloper.com/design/making-i-horizon-zero-dawn-i-s-machines-feel-like-living-creatures)); these are not clip properties.

### Gaps
- No studio source for a validated overlap table on long chains, idle fidget or blink timing, or creature clip linting. Items needing project-owned references: per-joint chain delay, per-class smoothness limits, skate fraction, seam slope limit. All sourced numbers here are for humans, birds, elephants or human meshes, and transfer to cuboid dinosaur rigs only as stated bands.
