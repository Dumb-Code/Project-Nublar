# CG documentary references

> **Times in this note are first-pass readings.** The video records were re-read from contact sheets afterwards. Where a time here differs from a record with `timing_checked`, or from a sheet in `docs/animation-clip-sheets/`, the record and the sheet are right.

Scene-level motion reference from CG dinosaur documentaries for the six Project Nublar species. Each record ID below is a row in the [machine-readable records](../../tools/anim-refs/refs/documentaries.jsonl). The row holds the URL, the start and end time, the view, the beats and what to copy. All IDs start with `documentaries-`; this note drops that prefix.

All 78 records were checked against frames from the video (31 tier A with beats, 47 tier B). Times are positions in the YouTube upload named in the record, not in the episode. Official and fan uploads are both used: the record names the one that shows the moment best (whole animal, steady, uncut, bright), and its `notes` say when it is a fan upload. Prehistoric Planet's making-of lessons (show the walk to a scientist, no ceratopsian gallop, do not overact) are already in [07, section 7](../Animation%20resources%20and%20tools%20for%20Beta/07_science_led_game_diaries.md); this note adds the scenes.

Stand-ins by body type: large theropod (Tarbosaurus, Torvosaurus, Allosaurus, Spinosaurus, a feathered tyrannosauroid) for Tyrannosaurus; small feathered theropod (Mononykus, Corythoraptor, oviraptorid, Anchiornis, dromaeosaur) for Velociraptor and Dilophosaurus; ornithomimid and ratite (Deinocheirus, Ornithomimus, moa) for Gallimimus; ceratopsian or heavy quadruped (Pachyrhinosaurus, Elasmotherium, glyptodont) for Triceratops; brachiosaurid or titanosaur (Lusotitan, Isisaurus, Dreadnoughtus) for Brachiosaurus.

## 1. Best sources

Ranked by use to an animator. "Median shot" is the median time between cuts that ffmpeg scene detection found in the clips reviewed (approximate; it undercounts in dark footage).

1. **Prehistoric Planet S1 and S2 (Apple TV+, 2022 and 2023; VFX by MPC).** The best motion in the family. Long held shots (median shot 5 to 8.5 s in the scene clips), whole bodies in frame, restrained acting, weight that reads. Most tier A records come from here, from the Apple TV channel and from fan uploads cut to one scene. The "Uncovered" segments are about half talking heads and graphics; "Velociraptor feathers" and "Hunt in packs" have almost no dinosaur footage.
2. **Life on Our Planet (Netflix, 2023; VFX by ILM).** The Netflix Family compilation "Surviving the Age of Dinosaurs!" holds shots for about 8.1 s (median) and has the best T. rex pair sequence found: roar, courtship walk and nuzzle, all wide and side-on (`lop-rex-roar-01`, `lop-rex-courtwalk-01`, `lop-rex-nuzzle-01`). "The Fall of the Dinosaurs" (median 5.2 s) adds a staggered sauropod drink (`lop-sauropod-drink-01`).
3. **Prehistoric Planet: Ice Age (Apple TV+, 2025; VFX by Framestore).** Same restraint. Mammals, so only body stand-ins, but the heavy-quadruped transitions (`ia-elasmo-wallow-01`) are the best found for Triceratops. Official clips are mostly vertical shorts (median shot 5 to 6 s).
4. **The Dinosaurs (Netflix, 6 March 2026).** Four episodes (Rise, Conquest, Empire, Fall), Silverback Films with Amblin, VFX by ILM. The "T. rex babies" clip holds shots for about 12.6 s (median) and gives the best chick group (`dn-rexchicks-eat-01`). The "Ultimate Dinosaur Battles" compilation (median 5.7 s) gives a clean big-theropod kill and a Spinosaurus swallow; "Sinraptor vs Anchiornis" (median 5.1 s) gives a small-theropod hop-turn. The Pachycephalosaurus clip cuts faster (median 3.5 s). Trailers cut at about 1 s.
5. **Walking with Dinosaurs (BBC and PBS, 2025).** Good long shots (median 6 to 11.5 s), many unbroken side-on views (`wwd25-torvo-walk-01`, 18 s). Acting is more human: faster drops, more posing. Several clips are too dark to read (the Albertosaurus matriarch clip).
6. **Walking with Dinosaurs (BBC, 1999) and The Ballad of Big Al (2000).** Dated CG and stiff bodies, but long shots (median 6 s over a 239-shot BBC Earth compilation) and clear behaviour ideas: sauropod rear-feeding, drinking, nest guarding, and Big Al's trip, limp and death. Use for staging and timing, never for the body motion. A fan compilation of every WWD 1999 death has a 2.7 s median shot and shows bodies already down, not the collapse.
7. **Planet Dinosaur (BBC, 2011).** Some clean small-theropod sits (`pd-oviraptorid-sitnest-01`), but a roving camera, graphic overlays and fast cuts (median 2.7 to 5.8 s).

Overrated or not usable as animation reference:

- **Dinosaur Revolution (Discovery, 2011).** Cartoon acting and slapstick (median shot 3.1 s). Only the nod-off idea in `dr-allo-sleepy-01` is worth keeping.
- **Trailers of every show.** Cuts of about 1 s (WWD 2025 trailer median 1.1 s, The Dinosaurs trailer 1.1 s). No beat survives.
- **"Best moments" compilations.** Prehistoric Planet "Cutest Dino Moments" has a 2 s median shot; Netflix "5 Dinos we loved" 2.2 s.
- **Netflix "Sound of Dinosaurs".** Mostly graphics.
- **Dinosaurs: The Final Day (BBC).** The official clip found shows the fossil dig only; no CG was seen.
- **Planet Dinosaur "Dinosaur Massacre".** Dark, smoky and hand-held; no beat can be read.

## 2. Per clip type

Timing patterns are from the record beats. "Inference" marks a step taken from the silhouette, not seen directly.

| Clip | Beats and timing seen | Body-type differences | Records |
| --- | --- | --- | --- |
| `guard_nest` | Parent head drops slowly (about 1.5 s), holds low for about 4 s, rises slower (about 1 s), then scans outward; legs do not move. Small theropod brood: careful foot placement, quick fold, arms spread like a tent. | Large theropod checks from standing; small theropods sit on the clutch; ceratopsians rub the young with the cheek; sauropods lie with the neck curled back near the eggs. | A: `pp-rex-guardyoung-01`, `pp-coryth-brood-01`, `pd-oviraptorid-sitnest-01`, `wwd25-pachy-nuzzle-01`. B: `dn-rex-guardyoung-01`, `pp-isisaurus-nest-01`, `pp-pachyrhino-ring-01`, `pd-oviraptorid-threat-01`, `wwd99-rex-nest-01`, `lop-trike-shieldcalf-01` |
| `hatch` | Buried sauropod nest: push up through the sand, pause and look, then the neck rises with an open-mouth call. | Only sauropod hatching found. | A: `pp-isisaurus-hatch-01` |
| `yawn` | Large theropod: rise about 0.6 s with the head tipping back, full gape held about 2.5 s, close about 0.6 s, settle. | Cartoon version: about 1.5 s open after a 12 s nod-off. | A: `pp-tarbo-yawn-01`. B: `dr-allo-sleepy-01` |
| `startled` | Head leads the body by about 0.3 s; body follows; long still holds before and after. Ornithomimid: freeze tall, head snaps with holds, then the neck dips as the turn to run starts. Wake from sleep: eye, then head, then the roll to the belly. Small theropod: springs up and turns in the air (see `turn`). | Small and bird-like animals snap the head or hop; big animals lift the head. | A: `pp-juvrex-sniffground-01`, `pp-tarbo-wake-01`, `pp-ornitho-sentry-01`, `dn-anchiornis-hopturn-01` |
| `turn` | Small theropod hop-turn: springs straight up at 0.4 s, turns about 180 degrees in the air, lands crouched with the arms out at 0.9 s, stands facing the other way at 1.25 s. | No large-animal turn in place found. | A: `dn-anchiornis-hopturn-01` |
| `jump` and `crouch_leap` | Velociraptor: crouch held still for about 6.5 s with small weight shifts, a short look, a small rise and sink as the wind-up (about 0.25 s), then the launch with the arms opening at take-off. Hop-turn above for a short vertical jump. | | A: `pp-raptor-crouchleap-01`, `dn-anchiornis-hopturn-01` |
| `limp` | Big Al: slow steps (about 1.8 s per stride), head low, tail lifting and dipping each stride (inference: it favours one leg). Injured sauropod lying: half-shut eye, slow breath lifts. | | B: `bal-allo-limp-01`, `wwd25-lusotitan-lying-01` |
| `injured_flinch` | Trip at a run: legs go out, the body pitches forward and rolls, the tail flips high, then about 1 s lying still. Hit from the side: thrown about 1 s, then a roll to the belly and a 1 s push up, head first. | | B: `bal-allo-trip-01`, `wwd25-torvo-getup-01`, `wwd25-lusotitan-lying-01` |
| `death` | Only final poses: lying on the side (Big Al) or on the lower jaw with the neck along the ground (The Dinosaurs T. rex); no movement for 15 to 19 s. No collapse into the pose was seen clearly in any source. | | B: `bal-allo-dying-01`, `dn-rex-dying-01` |
| `shake_body` | No dinosaur shake found. Heavy quadruped rolling in mud: kick bouts of about 0.5 s per kick with 2 s stills between. Ornithomimid flank rub: slow 2 s strokes. | | A: `ia-elasmo-wallow-01`. B: `pp-deino-rub-01` |
| `call` | Large theropod and sauropod calls: the head rises about 15 degrees as the jaw opens. Walking call: jaw open on one step, held about 1.5 s, stride unbroken. Chicks beg with heads up at about 45 degrees in short beak pulses, each chick on its own rhythm. | Ceratopsian calls are short and the frill stays still; the jaw does the work. | A: `pp-rex-courtship-01`, `pp-isisaurus-hatch-01`, `wwd25-lusotitan-neckdisplay-01`, `lop-rex-roar-01`. B: `pp-trike-call-01`, `wwd99-rex-call-01`, `dn-rexchicks-call-01`, `ia-moa-idle-01`, `pp-trike-threat-01`, `wwd25-trike-threat-01`, `pp-juvtrike-sit-01`, `pp-ornitho-display-01`, `dn-dilo-display-01` |
| `roar` | T. rex roar in two pulses: jaw opens with a small head lift (0.5 s), full gape held about 1 s, half close, a second gape with the head pushed forward and a little down, held about 1 s, then close and head drop; legs still. Single roar: head lifts about 15 degrees, holds about 3 s with a small side shake. | | A: `lop-rex-roar-01`. B: `wwd25-rex-roar-01`, `wwd25-spino-gape-01`, `wwd99-rex-call-01`, `pp-trike-call-01` |
| `sleep` | Large theropod sleeps on its side with the legs out. Heavy quadruped: chin flat on the ground, no reaction to touch, only breath. Belly to side is a quick slump (about 0.7 s), not a slow lean. | Ceratopsians sleep on the belly with the beak flat and the frill upright. | A: `ia-elasmo-wallow-01`, `pp-tarbo-wake-01`. B: `pp-trike-sleep-01`, `ia-glyptodont-sleep-01`, `dr-allo-sleepy-01` |
| `idle` | Big theropod: stands still for 12 s or more, slow head turn of about 10 degrees with holds, mouth a little open in heat; the body does not move. Watching idle: slow head drift of a few degrees; breath in the chest. Sauropod idle: slow tail swing. Ratite: neck in a tall S, slow head turns with long holds. | | A: `pp-tarbo-drink-01`. B: `pp-rexbrothers-idle-01`, `lop-rex-idle-01`, `dn-yuty-look-01`, `pp-sauropod-browse-01`, `ia-moa-idle-01` |
| `rest_idle` | Lying awake: the neck stays raised and the head moves; injured or tired animals lay the head flat. | | A: `pp-rex-liedown-01`. B: `wwd25-torvo-liedown-01`, `wwd25-lusotitan-lying-01`, `pp-trike-sleep-01`, `pp-isisaurus-nest-01`, `wwd99-rex-nest-01`, `bal-allo-dying-01`, `dn-rex-dying-01` |
| `sit` and `rest_down` | Small theropod: 2 s vertical sink with the neck upright and still. PP T. rex: head leads down, then the legs fold; a steady 1.5 s lowering, head and tail trade height. WWD 2025 Torvosaurus: 0.5 s drop. | Prehistoric Planet lowers big animals slowly and with control; WWD 2025 drops them. | A: `pd-oviraptorid-sitnest-01`, `pp-rex-liedown-01`, `pp-rexfemale-liedown-01`. B: `wwd25-torvo-liedown-01`, `pp-juvtrike-sit-01` |
| `get_up` | Wake and rise: eye, head, roll to belly, legs push, about 1 s for the push. Small theropod pops off a nest in about 0.7 s. | | A: `pp-tarbo-wake-01`. B: `pd-oviraptorid-threat-01`, `wwd25-torvo-getup-01`, `pp-juvtrike-sit-01` |
| `scratch` and `shake_head` | Ornithomimid: the beak whips at flies in fast neck snaps (0.1 to 0.2 s) with holds; the body stays planted. | | A: `pp-deino-scratch-01`. B: `pp-deino-rub-01` |
| `threat_display` | Ceratopsian: head turns to show the frill side-on, short call, then horns forward and hold; or a horn sweep of about 40 degrees, about 1 s per swing. Theropod display: stand tall, snout up, hold still while one small part moves fast (Carnotaurus arms). Small theropod: arms spread wide and low like a wall. | | A: `pp-rex-courtship-01`. B: `pp-trike-threat-01`, `wwd25-trike-threat-01`, `pp-trike-fight-01`, `pp-carno-display-01`, `pd-oviraptorid-threat-01`, `pp-ornitho-display-01`, `dn-dilo-display-01`, `dn-pachy-clash-01`, `wwd25-rex-roar-01`, `wwd25-spino-gape-01`, `pp-pachyrhino-ring-01` |
| `attack` | Big theropod kill: bite and hold the neck, drag with braced legs (about 2 s), pull down, release, a short open-jaw head lift (about 0.4 s), then a second pinning bite held low. Sauropod fight: rear up to a tripod pose, close in on the hind legs, swing the necks into each other at about 3 s and press. Head-first clash: rear up tall, lunge, contact in about 0.5 s. | Theropods attack with the head and hold; sauropods use the neck and body mass from a reared pose. | A: `dn-yuty-attack-01`, `pp-dread-rearfight-01`. B: `pp-trike-fight-01`, `dn-pachy-clash-01` |
| `eat` | Large theropod on a carcass: deep knee flex, the tail rises as a counterweight, tugs come from the neck. Chicks: fast dip, short backward tug, head toss to swallow, out of phase. Swallow: food held crosswise, then the head goes up to vertical and gulps for about 3 s, then lowers over about 2 s. Ground pick-up: slow 2 s head lower, 0.25 s snap, lift and turn in one move. | Ceratopsian: chewing continues while the head comes up over about 2 s. | A: `pp-rex-eat-01`, `dn-rexchicks-eat-01`, `dn-spino-swallow-01`. B: `wwd99-allo-eat-01`, `wwd25-spino-pickup-01`, `pp-trike-lookup-01`, `pp-sauropod-browse-01` |
| `ground_peck` | Fast jabs with a balance spread of the arms, from a tall sentry pose. | | A: `pp-mononykus-sentry-01`. B: `wwd25-spino-pickup-01` |
| `rear_feed` | Hind legs and tail make a tripod; body near vertical; the reared animal shuffles on the hind legs and only the neck swings. Titanosaurs rear the same way to fight. | | A: `pp-dread-rearfight-01`. B: `wwd99-diplo-rearfeed-01` |
| `curious` and `look` | Head snaps of 0.1 to 0.2 s with holds of 0.3 to 0.7 s, often with a roll (tilt); the neck stays still under it. | Big animals turn the head slowly with long holds instead of snaps. | A: `pp-mononykus-curious-01`, `pp-juvrex-sniffground-01`, `pp-rex-guardyoung-01`, `pp-mononykus-sentry-01`, `pp-ornitho-sentry-01`. B: `ia-moa-idle-01`, `pp-rexbrothers-idle-01`, `pp-trike-lookup-01`, `wwd99-dromaeo-nest-01`, `dn-yuty-look-01`, `lop-rex-idle-01`, `lop-raptor-ambush-01` |
| `sniff_ground` | Long still sniff holds with the nose on the ground; small animal listens with the side of the head on a log for 2 s. | | A: `pp-juvrex-sniffground-01`, `pp-mononykus-curious-01` |
| `sniff_air` | Nostril flare and small head lifts in a close-up; head held high with slow turns and 2 to 3 s holds (the sniff is an inference). | | B: `pp-rexbrothers-idle-01`, `dn-yuty-look-01` |
| `swim` | T. rex: alternating hind-leg paddle at about 1.5 s per cycle under a still, level body; the head stays steady at the surface. | | A: `pp-rex-swim-01`. B: `pp-rex-swim-02` |
| `stalk` | Slow lift, toes-first place, long weight shift (about 2 s per step); the sickle claw stays up. Body lower, head level and pointed at the prey, tail straight and still. Pack wait: three stand close in shade with heads in a row, then crouch in cover. | | A: `pp-raptor-stalk-01`. B: `pp-nanuq-stalk-01`, `wwd99-dromaeo-nest-01`, `lop-raptor-ambush-01`, `wwd25-torvo-walk-01` |
| `sentry` | Tall and still with the neck vertical; only the head moves, in snaps. | | A: `pp-mononykus-sentry-01`, `pp-ornitho-sentry-01`. B: `wwd99-dromaeo-nest-01`, `lop-raptor-ambush-01` |
| `drink` | Sauropod herd: each neck goes down in one arc of about 1.2 s, staggered by about 1 s between animals; bodies still. Big theropod: knees bend and the whole body sinks so the head reaches the water (about 1.5 s), then the jaw scoops for about 2.5 s. Look-up from the water to high in about 2 s with the neck base leading. Heavy quadruped: front legs planted, head low for seconds, neighbours lift out of phase. | Sauropods reach down with the neck only; theropods lower the whole body. | A: `lop-sauropod-drink-01`, `pp-tarbo-drink-01`. B: `pp-sauropod-drink-01`, `wwd99-diplo-drink-01`, `wwd99-placerias-drink-01` |
| `walk` | T. rex courtship walk: slow, head low and level, side by side for about 10 s, out of step. One 18 s unbroken side-on large theropod walk. Walk and run are covered in note 06 of the Beta research. | | A: `lop-rex-courtwalk-01`. B: `wwd25-torvo-walk-01`, `bal-allo-limp-01` |

## 3. Taste notes

What separates Prehistoric Planet and Life on Our Planet from the average shows, as checkable rules:

- **The head leads.** The head moves about 0.3 s before the body in a startle (`pp-juvrex-sniffground-01`). In sauropods the neck base leads and the head follows (`wwd25-lusotitan-neckdisplay-01`, `pp-sauropod-drink-01`).
- **Fast events between long stills.** Snaps of 0.1 to 0.2 s, holds of 0.3 to 0.7 s for small animals; holds of 4 s or more for big ones. A Velociraptor holds its crouch about 6.5 s before a leap that takes under 1 s (`pp-raptor-crouchleap-01`). Average work keeps everything moving all the time.
- **Slow near the young and the mate.** Every parent shot with young uses slow head drops (about 1.5 s) and long holds; the T. rex pair rubs heads slowly with the legs still (`lop-rex-nuzzle-01`).
- **Counterweight.** When a big theropod's head goes down, the tail goes up and the knees flex (`pp-rex-eat-01`, `pp-rex-liedown-01`, `pp-tarbo-drink-01`).
- **Out of phase in groups.** Chicks, herd drinkers and sauropods never move in sync; each starts its cycle at a different time (`lop-sauropod-drink-01`: about 1 s apart).
- **Held extremes.** A yawn holds full gape about 2.5 s; a roar holds about 1 to 3 s and can come in two pulses. The open and close are faster than the hold.
- **Controlled big-body transitions.** PP lowers a T. rex over 1.5 to 2 s. WWD 2025 drops a Torvosaurus in 0.5 s. Use the PP timing for a 1:1 scale animal; the WWD drop reads as a fall.
- **Only one part moves in a display.** Carnotaurus stands still and flicks the arms; the Dilophosaurus stands still and sways the head; the T. rex points the snout up and holds.
- **A small wind-up before a launch.** The leap starts with a small rise and sink (about 0.25 s), not a long crouch-down.
- **Keep the feet in frame when you choose a reference.** Many PP shots frame out the feet (07 says the same). Records note this under "avoid".

## 4. Proposal candidates

Behaviours not in the inventory. In-game triggers are suggestions.

| Name | Species | Beats | Seen in | Trigger |
| --- | --- | --- | --- | --- |
| `fly_snap` | Gallimimus, Velociraptor | Body planted; the beak whips at a fly in a 0.1 to 0.2 s snap, hold, snap the other way; 2 to 4 snaps. | `pp-deino-scratch-01` | Random idle in warm biomes or near water |
| `flank_rub` | Gallimimus, Triceratops | Leans the flank into a tree or bush and slides forward and back in slow 2 s strokes; eyes half shut. | `pp-deino-rub-01` | Idle next to leaves or a log |
| `courtship_display` | Tyrannosaurus, Dilophosaurus, Velociraptor | Stand tall, snout up, hold still; one small part moves fast (arms, head sway, crest show). | `pp-rex-courtship-01`, `pp-carno-display-01`, `dn-dilo-display-01` | Two adults of opposite sex in love mode |
| `courtship_parallel_walk` | Tyrannosaurus | The pair walks slowly side by side for about 10 s, heads low and level, out of step; then roars and a nuzzle. | `lop-rex-courtwalk-01`, `lop-rex-roar-01` | Two adults in love mode, before breeding |
| `courtship_neck_display` | Brachiosaurus | Two animals face each other; necks rise and dip in mirror, about 2.5 to 3 s per cycle; legs planted. | `wwd25-lusotitan-neckdisplay-01` | Two adults in love mode |
| `rear_neck_fight` | Brachiosaurus | Two males rear to a tripod, shuffle closer on the hind legs, swing the necks into each other and press. | `pp-dread-rearfight-01` | Two adult males near a female |
| `wing_display` | Velociraptor, Gallimimus | Arms spread wide and held, beak open in a call, then a strut with the arms out. | `pp-ornitho-display-01` | Love mode, or a variant of `threat_display` |
| `nuzzle_young` | Triceratops, Tyrannosaurus | Slow head drop to the young, cheek rub on its face, hold; no fast motion. | `wwd25-pachy-nuzzle-01`, `pp-rex-guardyoung-01` | Adult next to its own baby, idle |
| `nuzzle_mate` | Tyrannosaurus | Standing: snout slides along the other's jaw, heads take turns going high, necks cross, about 12 s; lying: one lowers its head to touch the other's snout. | `lop-rex-nuzzle-01`, `pp-rexfemale-liedown-01` | Bonded pair idle or resting together |
| `chick_feeding_frenzy` | Tyrannosaurus, Velociraptor babies | Several babies dip, tug and toss the head to swallow, each on its own rhythm; begging calls with heads up at 45 degrees between bites. | `dn-rexchicks-eat-01`, `dn-rexchicks-call-01` | Babies at a carcass or feeder |
| `herd_defence_ring` | Triceratops | Adults turn to face out in a ring with the young inside; each steps and turns in place to keep the horns toward the threat. | `pp-pachyrhino-ring-01` | Predator near a herd with babies |
| `shield_young_run` | Triceratops | The parent keeps its body between the threat and the calf; the calf runs tight on the far flank; the parent's head swings toward the threat. | `lop-trike-shieldcalf-01` | Herd flees with babies |
| `mud_wallow` | Triceratops | Lie on the belly in mud, slump onto the side in about 0.7 s, leg kicks of about 0.5 s, still, second kick bout, settle. | `ia-elasmo-wallow-01` | Idle in mud or swamp on hot days |
| `wash_wound` | Tyrannosaurus | Steady 1.5 s lowering into shallow water, lie still with the head up. | `pp-rex-liedown-01` | Low health next to water |
| `trip_fall` | Tyrannosaurus, Gallimimus | At a run the legs go out, the body pitches forward and rolls with the tail flipping up, about 1 s still, then `get_up`. | `bal-allo-trip-01` | Rare event when running hurt, or a knock-back variant |
| `heat_pant` (variant) | Tyrannosaurus | Standing idle with the mouth a little open for several seconds, small head drift. | `pp-tarbo-drink-01` | Idle in hot biomes before `drink` |
| `swallow_toss` (variant) | Tyrannosaurus, Dilophosaurus | Hold the food crosswise, throw the head up to vertical, gulp for about 3 s, lower over 2 s. | `dn-spino-swallow-01` | End of `eat` with a whole item |
| `hop_turn` (variant) | Velociraptor, Dilophosaurus | Turn of about 180 degrees made in one jump, arms out on landing, about 1.5 s. | `dn-anchiornis-hopturn-01` | Startle from behind, or a sharp turn at a standstill |
| `pin_bite` (variant) | Tyrannosaurus | After the first bite and drag, a short open-jaw head lift, then a second bite held low on the prey. | `dn-yuty-attack-01` | Finishing move of `attack` on a downed target |
| `nod_off` | all | Head sinks very slowly over about 10 s, eyelids drop, a yawn, head settles low; transition into `sleep`. | `dr-allo-sleepy-01` (idea only) | Night, before sleep |
| `drink_look_up` (variant) | Brachiosaurus, Triceratops, Gallimimus | Mid-drink, the head lifts high in about 2 s (neck base leads), looks around, lowers again. Neighbours do it out of phase. | `pp-sauropod-drink-01`, `wwd99-placerias-drink-01` | Random during `drink`, or a nearby sound |
| `side_sleep` (variant) | Tyrannosaurus, Triceratops | Second sleep pose on the side with legs out; entered with a quick slump. | `pp-tarbo-wake-01`, `ia-elasmo-wallow-01` | Deep sleep, chosen at random |
| `wake_sequence` (transition) | all | Eye opens, then the head lifts, then the roll to the belly, then `get_up`. | `pp-tarbo-wake-01` | Waking from side sleep |
| `lying_awake` (variant) | Tyrannosaurus | Lying on the belly with the neck held up and the head moving, not resting on the ground. | `pp-rexfemale-liedown-01`, `wwd25-torvo-liedown-01` | `rest_idle` while alert |
| `brood_listen` (variant) | Velociraptor, Dilophosaurus | Lowers the side of the head to the ground or a log and holds about 2 s (listening). | `pp-mononykus-curious-01` | Variant of `sniff_ground` |
| `freeze_when_watched` | Velociraptor | During a creep the animal stops and stands upright and still when the target looks up. | `wwd99-rex-nest-01` (notes) | Stalking when the target turns toward it |
| `pack_wait` | Velociraptor | Three stand close in shade, heads in a row turning together, then crouch in cover with heads just above it. | `lop-raptor-ambush-01` | Pack near prey before a hunt |
| `fish_pick_up` | Tyrannosaurus, Dilophosaurus | Slow 2 s head lower, 0.25 s snap, lift and turn away with the food in one move; then carry and set down. | `wwd25-spino-pickup-01` | Picking a dropped food item off the ground |

Seen but not recorded (no record or weak frames): Ornithomimus colony pecking and lying on nests (`tJB3DiEVKzo` 0:28 to 0:36 and 1:04 to 1:15, small in frame), WWD 1999 Diplodocus mating rear with a tail whip, Planet Dinosaur therizinosaur arm-raise threat, a giant short-faced bear rolling on its back and scratching (Ice Age short `4r9_qPXcSUM`, 0:18 to 0:47; a `back_roll` idea, but no close body match), a wounded Postosuchus lying and dying among Coelophysis (fan compilation `5NxxmP0Zoz4`, 1:59 to 2:17; crocodile-line body, short cuts).

## 5. Gaps

**No tier A record:** `sneeze`, `limp`, `death`, `frill`, `injured_flinch`, `sniff_air`, `speak`, `run`. Of these, `sneeze`, `frill` and `run` have no record at all (`run` is covered in note 06 of the Beta research). `limp`, `death`, `injured_flinch` and `sniff_air` have tier B only:

- **Death:** documentaries show bodies already down. The WWD 1999 death compilation, Big Al's death and The Dinosaurs extinction scene all cut from the blow to the lying body. The only collapse seen (the young sauropod in `dn-yuty-attack-01`, 3.0 to 3.5 s) is hidden by the predator. Use the final poses in `bal-allo-dying-01` and `dn-rex-dying-01` and build the collapse from the trip in `bal-allo-trip-01` (inference).
- **Limp:** Big Al's limp is mild and far; no close, clear limping walk was found.
- **Sneeze:** none in any source. Only `ia-elasmo-wallow-01` 0:13 to 0:17 gives a nose-wrinkle that could start one.

**Species gaps:** no theropod hatch (only sauropod); no Dilophosaurus scene except a dark fan upload of the Netflix courtship (`dn-dilo-display-01`); Brachiosaurus has only brachiosaurid and titanosaur stand-ins.

**Fan uploads used.** Eighteen records point to fan uploads (scene clips of Prehistoric Planet, The Dinosaurs and The Ballad of Big Al), ten of them tier A. Each one says so in its `notes`; the scene and episode are named so it can be found again if the upload goes.

**Could not reach or not reviewed:**

- Dinosaur Planet, T. rex: An Evolutionary Journey, March of the Dinosaurs and When Dinosaurs Roamed America: not reviewed in this pass. For When Dinosaurs Roamed America only one Discovery UK clip was found (`pY_4ekCHUbA`), and its footage does not look like the 2001 show (inference).
- YouTube showed a "confirm you're not a bot" check for part of the session. Downloads waited until it cleared and then ran one at a time with a 20 s gap; no other route around the check was used.
