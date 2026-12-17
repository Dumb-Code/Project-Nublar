# Films workstream: Jurassic franchise motion references

> **Times in this note are first-pass readings.** The video records were re-read from contact sheets afterwards. Where a time here differs from a record with `timing_checked`, or from a sheet in `docs/animation-clip-sheets/`, the record and the sheet are right.

Records: `tools/anim-refs/refs/films.jsonl` (72 records: 32 tier A, 34 B, 6 C). All 72 are frame-checked: each record's moment was cut into a contact sheet and read for beats. In a record, "t=0" is given in `notes` when it is not the `start` time.

Sources: for each moment, the upload that shows it best (whole animal in frame, steady, uncut, bright), official or fan. Fan uploads cut to one behaviour and fan screen-time compilations are valid sources. Each record's `notes` says which kind it is. Official sources used: Movieclips, the Jurassic World channel, Jurassic World Kids, Netflix Family and Stan Winston School.

## 1. Best sources

- **Jurassic Park (1993), the kitchen** (`films-jp1-raptor-*`, official "The Kitchen Chase"). This is the densest raptor reference in the franchise. It has nostril fog on the window (sniff_air), looks in snaps with holds, an in-place startle at the ladle and a tilt after it. A CG raptor jumps onto a counter, sniffs, then crouches and leaps along it in one wide side view. The light is dark but readable.
- **JP1, first sight of the Brachiosaurus** (`films-jp1-brachio-rear-feed-01`). This is the only clear rear-up in the franchise: a locked-off wide side view of the whole body, from rise to hold to drop.
- **JP1, the sick Triceratops** plus **Stan Winston School "Triceratops Part 1"** (`films-jp1-trike-rest-idle-01`, `films-sws-trike-rest-idle-01`). The film gives the pose. The school video holds an 80 s locked-off wide shot of the whole lying animal, which is better than anything in the film.
- **JP1, the tree and the sneeze** (`films-jp1-brachio-sneeze-01`, `films-jp1-brachio-eat-02`). This scene has the only sneeze. It also has close sauropod feeding on a real-time puppet.
- **JP1, the Dilophosaurus** (`films-jp1-dilo-*`). Use it for the curious hoot and the frill timing. It is dark and rainy, so read it together with the series compilation (`films-anim-dilo-frill-01`), which shows the whole display in daylight.
- **Jurassic Park III, returning the eggs and the Udesky trap** (`films-jp3-raptor-*`). This is the only real call, guard_nest and sentry material for raptors. It has short call barks with answers, a threat screech, a slow inspection and a gentle pick-up of the egg.
- **Jurassic World Rebirth, T. rex on the river** (`films-reb-rex-*`). It has a clear sleep pose in daylight and the best big-theropod swim (head only above water).
- **JW (2015) dying Apatosaurus** (`films-jw-apatosaurus-death-01`). This is the best death reference for any of our animals: a sauropod stand-in with a last breath and the eye closing, on an animatronic.
- **Chaos Theory, "Darius The Dinosaur Whisperer"** (official, `films-ct-pachy-*`). A Pachyrhinosaurus in bright daylight is the best standing ceratopsian in the franchise: an alert head-up, a threat posture, a calm idle with a slow blink and a take of food from a hand.
- **Camp Cretaceous, "Baby Dino Daycare"** (official, `films-cc-babytrike-*`). A baby Triceratops in a bright lab and on grass: standing idle with head turns, a bleat, and a lie-down in one uncut side shot.
- **Chaos Theory season 2, Geba the Gallimimus** (fan compilation, `films-ct-galli-*`). The only clear, slow Gallimimus material: an 8 s standing idle and a head-in-the-basket feed.
- **Stan Winston School "Brachiosaurus Feeding Demonstration"** (`films-sws-brachio-eat-01`). It shows a calm chew cycle and head idle on a locked-off camera, and it is better than the film shots for timing.

Overrated as motion reference (famous, poor to read):
- The T. rex paddock breakout (`films-jp1-rex-turn-01`). It is night and rain, with cuts every 2 to 3 s. Use it only for the head-leads-the-turn idea.
- The Lost World trailer and ship-hold scenes (`films-tlw-*`). They are dark and the heads are behind glass. They show nothing clear of the parents guarding the infant.
- The Fallen Kingdom Brachiosaurus on the dock (`films-fk-brachio-death-01`). It is a silhouette in smoke.
- Battle at Big Rock (`films-bbr-nasuto-guard-nest-01`). It is almost black. The ceratopsian parent and calf are not readable.
- The Gallimimus flock (`films-jp1-galli-*`). It is iconic, but the animals cross the lens with motion blur. Walk and run are already covered elsewhere.

## 2. Per clip type

Times are seconds from the start of the action, read off contact sheets at 2 to 10 frames per second.

**roar** (T. rex). Open `films-jp1-rex-roar-01`. The head starts low (it was over the kill). It rises over about 1 s, and the jaw starts to open as the head passes level. At the peak the head is 40 to 50 deg above level and the jaw is wide. The animal holds the roar for about 4 s, with the chest up and the tail sweeping opposite to a small body turn. The jaw closes as the head comes down. The roar is a hold, not a pulse. A raptor screech (`films-jp3-raptor-threat-01`) is the opposite: the head goes forward and low, the jaw opens wide with the quills up, and the screech is short, under 1 s.

**threat_display / frill** (Dilophosaurus). Open `films-jp1-dilo-frill-01` and `films-anim-dilo-frill-01`. The sequence is sniff, a small step back with the head up (anticipation), then the frill snaps open. It opens in 0.3 to 0.4 s, and the mouth opens and the head rises at the same moment. The display then holds with a quiver or side-to-side head sways, and the animal can advance with the head low and forward while the frill is open. Folding happens in the startle or retreat (series 12.3 s): the frill folds as the body turns away. In `films-cc-dilo-call-01` (fog, B) the stalk, stare and frill-open call come in one sequence.

**threat_display** (Triceratops stand-in, B). Open `films-ct-pachy-threat-01`. The head drops so the horns and frill face forward, the mouth opens and the animal steps in once. The shot ends before a charge.

**curious** (head tilt). Raptor: `films-jp1-raptor-startled-01`, `films-jp1-raptor-look-01`, `films-jp1-raptor-curious-01`, `films-jw-raptor-sentry-01`. Dilophosaurus: `films-jp1-dilo-curious-01`. The tilt is quick (about 0.2 to 0.3 s), 15 to 30 deg, and then held for 1 to 2 s. It often follows a head snap toward a sound. In a group, a second animal copies the tilt with a delay. In the Dilophosaurus, the tilts come with small head bobs and a soft hoot.

**look / sentry** (raptor; Gallimimus as idea). Open `films-jp1-raptor-look-01`, `films-jp3-raptor-sentry-01`, `films-jw-raptor-sentry-01`. The body is upright and still and the tail hangs low. The head turns in snaps with holds of 1 to 2 s, never in a smooth pan. A held group still has life: each head makes small independent twitches every 0.5 to 1 s.

**startled**. Raptor in place (`films-jp1-raptor-startled-01`): one fast head snap toward the sound in about 0.3 s, a still hold, then a tilt. The body does not jump. Dilophosaurus (`films-anim-dilo-frill-01` at 12.3 s): a flinch, the frill folds and the body turns to flee. Gallimimus flock (`films-jp1-galli-startled-02`, B): no shared anticipation pose. The animals scatter sideways within a few frames. A single Gallimimus (`films-ct-galli-startled-01`, B) shoots its neck up to full height and holds the head still. Triceratops stand-in (`films-ct-pachy-startled-01`, A): the head rises over about 1 s, holds high for about 1.5 s and comes down over about 1 s. The body does not move.

**sniff_air / sniff_ground** (raptor). Open `films-jp1-raptor-sniff-air-01`: short, sharp exhales 2 to 4 s apart, with small eye and head looks between them. In `films-jp3-raptor-call-01` the head lowers slowly after a call while the nostrils work. For sniff_ground, `films-jp1-raptor-crouch-leap-01` (1.25 s) shows the animal crouched low with the head near the surface.

**crouch_leap / jump**. Raptor: `films-jp1-raptor-crouch-leap-01`. The crouch is short (0.3 to 0.4 s): the knees bend, the body drops, the head lowers and the tail rises. Then comes the launch. In flight the body is horizontal, the tail is straight back and the head stays level. The legs tuck, then reach forward to land. Gallimimus (`films-jp1-galli-jump-01`, B) jumps from a run with no crouch: it is a long stride with the legs folded, and the run continues after it.

**call** (raptor). Open `films-jp3-raptor-call-01`. A call is a series of barks: the jaw is open 0.15 to 0.4 s, at 25 to 35 deg, each with a small head lift. Between barks the head drops and scents. A second animal answers about 2 s later. Triceratops: `films-cc-babytrike-call-01` (B), a juvenile bleat with the beak open over about 0.5 s and closed over about 1 s, and `films-cc-sino-call-01` (B), an adult ceratopsian bellow with the head up. Dilophosaurus: `films-cc-dilo-call-01` (B). The Brachiosaurus "singing" at night in JP1 is too dark to record. The lake herd (`films-jp1-brachio-herd-lake-01`, C) is only an idea.

**guard_nest**. Raptor: `films-jp3-raptor-guard-nest-01`. The sequence is alert (the head lifts at a sound, the quills rise), a slow inspection of the threat (tilts and close sniffs, over about 20 s), then a careful low reach to the eggs with the snout hovering, a nudge, and a gentle lift in the tip of the jaws. The care is in the slowness (seconds, not frames). T. rex (`films-tlw-rex-guard-young-01`, B): the parent stands still over the prey, head low, and watches the infant act.

**hatch**. Raptor: `films-jp1-raptor-hatch-01`. Pushes last under 1 s, with rests of 1 to 3 s between them. The shell breaks at the top first. The head comes out before the arms, and the hatchling ends wet, with its head and arms over the rim. Quadruped: `films-cc-bumpy-hatch-01` (Ankylosaurus stand-in for the Triceratops and the Brachiosaurus). The break is low on the egg, the animal backs out wearing the top shell as a cap, and the face reveal is a separate, later beat.

**rear_feed** (Brachiosaurus). Open `films-jp1-brachio-rear-feed-01`. The rise is slow, about 3 s: the weight goes back over the hips, then the forefeet leave the ground at about 4.75 s. The hold lasts about 5 s, with the body at 60 to 70 deg, the tail on the ground as a third support, and only the head working in the leaves. The drop is fast, about 1.3 s, with a heavy forefoot strike. Then the neck goes straight back up to the canopy.

**sneeze** (Brachiosaurus). Open `films-jp1-brachio-sneeze-01`. The wind-up is about 1.5 s: the head draws back and up in two steps, the second smaller. The release snaps forward and down about half a head length in about 0.3 s. The ratio of wind-up to release is about 5:1. The settle is cut in the film. For other species this is an inference: scale the same two-step wind-up down.

**eat**. Brachiosaurus: `films-sws-brachio-eat-01`, `films-jp1-brachio-eat-02`. The mouth closes on the leaves, the head pulls back about one head length to strip them, then chews slowly. A chew cycle is about 2 s with the jaw open a third of the time. Small head turns and blinks come between cycles. A young sauropod crops grass with the neck down, then lifts it to look (`films-cc-babysauropod-graze-01`, B). Gallimimus: `films-ct-galli-eat-01` (A). The head goes down on an S-curve neck, pokes in, lifts and draws back; each move takes about 0.5 to 1 s with short holds. Triceratops stand-in: `films-ct-pachy-eat-01` (B), a take from a hand with a small beak opening. T. rex: `films-jp1-rex-eat-01` (see also shake_head). The body is a still platform with the tail up. The head grips, pulls in short tugs of about 10 cm, lifts the carcass to knee height, re-grips, then shakes it side to side 2 to 3 times per second at the top.

**attack**. T. rex ambush (`films-jp1-rex-attack-01`): the head leads and the body follows. At the bite the head ends lower than the hips. It takes about 1.5 s from coming out of cover to the grab. A raptor puppet lunge (`films-sws-raptor-attack-test-01`, B): the strike is fast, the recovery is slower, and the neck extends at the end of the lunge.

**rest_idle / sleep**. Triceratops: `films-sws-trike-rest-idle-01`, `films-jp1-trike-rest-idle-01`. The pose is on the belly, legs folded with the elbows out, head flat on one cheek, and the horn tips touching the ground. The breath shows as a slow beak open and close every 6 to 8 s. This animal is sick, so for a healthy rest_idle, raise the head. T. rex: `films-reb-rex-sleep-01`. The pose is on the belly, legs folded, lower jaw flat on the ground, neck in a low curve and tail along the ground. The animal is nearly still. `films-reb-rex-settle-01` (A) shows the head coming back down to the grass in about 1.5 s with a small swing. `films-cc-rex-rest-01` (B) shows a lying rex where only the eye opens.

**yawn** (T. rex, B). Open `films-reb-rex-yawn-01`. The head stays on the ground and only the jaw moves: it opens over about 0.5 to 0.75 s and holds wide for over 1 s. The cut comes before it closes. In the film this reads as a sleeping breath; use it as the yawn beat.

**rest_down** (Triceratops, A). Open `films-cc-babytrike-restdown-01`. The front legs fold first and the chest drops, then the body rolls onto its side, all in about 1.5 s. This is a baby at play: for an adult keep the front-first order but end on the belly.

**death** (Brachiosaurus via Apatosaurus). Open `films-jw-apatosaurus-death-01`. The head lies on its cheek. One slow mouth open of about 15 deg takes about 1.5 s, then the mouth closes over about 1 s. The eye closes slowly. After that there is no movement at all. The end pose in the wide shot: the animal lies on its side, with the neck flat along the ground and the legs out.

**swim** (T. rex). Open `films-reb-rex-swim-01`. The animal goes from wading (high knee lifts, head high) to almost under water in about 3 s. While it swims, only the top of the head and the eyes are above the surface. The head is low and level like a crocodile's, with a V wake behind and no visible leg strokes.

**idle** (standing). Brachiosaurus head: `films-sws-brachio-eat-01`. Raptor group: `films-jw-raptor-sentry-01`. Raptor suit head: `films-sws-jp3-raptor-idle-01` (B). Gallimimus: `films-ct-galli-idle-01` (A), the body still and the head turning in moves of 1 to 2 s on an upright neck. Triceratops: `films-cc-babytrike-idle-01` (A), the legs planted and slow head turns of about 1 s each way; `films-ct-pachy-idle-01` (B), nearly still with a slow blink of about 1 s. Dilophosaurus: `films-ct-dilo-idle-01` (B), the body planted, the tail swinging slowly, the head rising to look down. What they share: the breath shows in the mouth, small turns and tilts are separated by holds, and blinks are spaced irregularly.

**turn**. T. rex (B): `films-jp1-rex-turn-01`. The head leads by about one step, the body follows over two steps, and the tail swings wide on the outside of the turn. Triceratops: the head turns of `films-cc-babytrike-idle-01` (A) and the turn away on the spot in `films-cc-sino-call-01` (B).

**drink** (B). Open `films-cc-waterhole-drink-01` and `films-reb-rex-sniff-ground-01`. A big theropod puts its head down past the knees with the tail high, and lifts it with water running from the jaw. A sauropod rests its snout in the water and sips with the head still.

### Differences by body type

- **Big theropod (T. rex).** The motion is weight-led. Head moves start slowly, travel fast and settle with an overshoot (the full-size robot in `films-sws-rex-rehearsal-01` shows this from real mass). The tail always counters the head: up when the head goes down to feed or drink, and swept opposite in a roar or a turn. In a feed, the legs stay planted while only the neck works.
- **Small theropod (raptor, Dilophosaurus).** Bird timing: snaps and holds, quick tilts, short barks, a short crouch. The body stays still while the head does the acting. The Dilophosaurus adds the frill, which opens fast and folds as it retreats.
- **Quadruped (Triceratops).** The films give only lying material; the series give the standing animal. The legs stay planted and the head does the acting, in slow moves of about 1 s. The head-up alert, the head-down threat and the bleat all come from the series.
- **Sauropod (Brachiosaurus).** Everything is slow except the rear-up drop and the sneeze release. The head works at the end of a nearly still neck. The tail is a ground support in the rear-up.
- **Ornithomimid (Gallimimus).** The neck is held tall and nearly vertical in a tight S. It moves as a flock with individual swerves, jumps without a crouch, and pecks in a fast in-and-out. Alone, it holds the body still and turns the head on the upright neck; the neck shoots up when alarmed and goes level with the back when it approaches something on the ground (`films-ct-galli-sniff-01`, B).

## 3. Taste notes

These are specific and checkable.

1. **Snap, then hold.** In every good raptor and Dilophosaurus shot, the head moves in snaps of 0.2 to 0.3 s and then holds for 1 to 2 s. A smooth pan reads as machine-made. Phil Tippett's team built the raptor and T. rex timing from pantomime and stopwatch beats. Randal Dutra said slipping the T. rex head turns "a few frames" changed how intelligent the animal looked ([befores & afters, DID oral history](https://beforesandafters.com/2020/03/15/the-oral-history-of-the-dinosaur-input-device-or-how-to-survive-the-near-death-of-stop-motion/)).
2. **Long anticipation, short release** for big events: the sneeze is 1.5 s against 0.3 s, the rear-up rise 3 s against a 1.3 s drop, and the roar's head rise about 1 s before the jaw opens. A clip with equal in and out timing will look wrong.
3. **The head leads, the body follows a step later, and the tail counters.** Check this in every turn, roar and lunge.
4. **Small actions are irregular and independent.** In a group idle each animal twitches on its own clock (`films-jw-raptor-sentry-01`). Never loop the same twitch on every animal.
5. **Real mass settles.** The animatronic material (the Triceratops, the Brachiosaurus head, the T. rex robot) is real-time. Moves have soft starts, an overshoot and a settle, because the puppets weigh a great deal. Copy that settle, not the CG snap, for the big animals.
6. **"Animals, not monsters."** Spielberg's brief to the ILM and Tippett animators was that the dinosaurs should not perform like monsters ([same oral history](https://beforesandafters.com/2020/03/15/the-oral-history-of-the-dinosaur-input-device-or-how-to-survive-the-near-death-of-stop-motion/)). The best moments are behaviour: a sniff before a strike, a check of the eggs, a chew between looks.
7. **Care reads as slowness.** The JP3 egg pick-up and the dying Apatosaurus both stretch their beats to seconds. Use slow timing where the animal should look careful or weak.

## 4. Proposal candidates

- **`proposal:breath_fog`** (all species, strongest on the raptor). This is an effect beat on a short sharp exhale every 2 to 4 s, seen in `films-jp1-raptor-sniff-air-01`. Trigger: idle or sniff in cold or wet biomes, or at night.
- **`proposal:wake_up`** (T. rex, then all species). The eye opens first (about 0.7 s), the pupil narrows, the animal pauses, then the head lifts fast and the body follows (`films-fk-rex-wake-01`, B). Trigger: the transition from sleep into get_up, or being hit while asleep.
- **`proposal:circle_prey`** (raptor). A slow circle with the head low and the tail high, before the pack strikes (`films-jp3-raptor-stalk-01`). Trigger: the pack has a target but is waiting for the leader's attack.
- **`proposal:call_answer`** (raptor, then Brachiosaurus and Triceratops herds). A second animal answers a call about 2 s later with a smaller head lift (`films-jp3-raptor-call-01`). Trigger: a pack or herd member calls within range.
- **`proposal:nest_check`** (all species with eggs). The head lowers to the eggs, the snout hovers and nudges an egg, then lifts (`films-jp3-raptor-guard-nest-01` at 34 to 42 s). Trigger: a periodic idle at the nest, or after a threat leaves.
- **`proposal:hatch_shell_cap`** (Triceratops, Brachiosaurus). A quadruped hatchling that backs out low with the shell cap still on its head, then shakes it off (`films-cc-bumpy-hatch-01`). This is a variant of hatch.
- **`proposal:investigate_downed`** (Dilophosaurus, raptor). Short nose nudges at a fallen target before a display or an attack (`films-jp1-dilo-sniff-01`, C). Trigger: a player at low health, or lying in a bed nearby.
- **`proposal:carcass_shake`** (T. rex). The top beat of feeding: the head lifts the carcass and shakes it 2 to 3 times per second (`films-jp1-rex-eat-01`). This is a variant of eat for large prey.
- **`proposal:stand_on_object`** (T. rex, B). Weight shifts foot to foot while the animal stands on a wreck (`films-jp1-rex-attack-03`). Trigger: after destroying a vehicle or block. This one is low priority.
- **`proposal:wading_herd`** (Brachiosaurus). The animal stands chest-deep and lowers the neck to the surface (`films-jp1-brachio-herd-lake-01`, C). This is a variant of drink in deep water.
- **Variants:** a frill fold on retreat (fold while turning away, `films-anim-dilo-frill-01`); an in-place startle with no jump for small theropods; a group sentry where each head twitches on its own clock; and a look-up between chews during eat (`films-sws-brachio-eat-01`).

## 5. Gaps

- **No reference at all** in films or series for: `limp`, `shake_body`, `sit`, `scratch`, `injured_flinch`, `ground_peck`, `death` for the Gallimimus and the Dilophosaurus, `sleep` for the Dilophosaurus. Live-animal and documentary sources must carry them. The Chaos Theory Pachyrhinosaurus has its leg caught in wire (`_rR4NziJCMI` at 3:09), but only the leg is in frame and it walks off normally, so it gives no limp.
- **B only:** `yawn`, `get_up`, `speak`, `stalk`, `drink`, `threat_display` for the Triceratops, `call` for the Triceratops and the Dilophosaurus, `startled` for the Gallimimus.
- **Species gaps:**
  - Gallimimus: no sleep, get_up, death or ground peck in any upload found. Its eat and idle are now tier A (series).
  - Triceratops: no adult standing call in good light, and no adult get_up or death.
  - Dilophosaurus: no sleep; the series idle and call are in mist or fog.
  - There are no T. rex parents at a nest in a readable shot.
- **Checked and not used:** "To Wake a Sleeping Sinoceratops" (`X0pHzHXQf-g`, red and dark), "DINO STAMPEDE!" (`uJ9N2SXQTYo`, dusk), "Adorable Dino Encounter Goes Wrong!" (`d4QuQ00ltdE`), "Bumpy's Best Moments" (`fJ68wIvj5i8`, no hatch; Bumpy head rubs only), and the Camp Cretaceous season 3 Gallimimus compilation (`5FQq92ltMUY`, a large watermark over the middle of the frame).
- **Still no official upload** of the JP1 sneeze, the JP1 hatchery or the JW dying Apatosaurus (searched again on 2026-12-04). The fan uploads stay: they show the whole scene uncut.
- **Not reviewed in the time available:** Stan Winston School "JURASSIC PARK's Spitter" (3IJQjhdLbbo), "Triceratops Part 2" (3uCX5leGng0, downloaded but not read), "Raptor Leg Rig Test" (5-X3MZ8SLac), TLW "Behind the Male T-Rex" (kR9jTYzbHlg), "JP3 T-Rex Rod Puppet Tests" (LPVKkLcYuGw), the Dominion prologue (585pQJRlnz0), the Rebirth Titanosaurus clips, the T. rex in the TLW camp scene (tkzED6IPbu8), and fan compilations not yet opened: Chaos Theory season 4 Gallimimus (KvddddiTMKk), "Jurassic Saga Gallimimus Screen Time" (iBM_0ZGgxUo), "Atrociraptor Red Vs Gallimimus Geba!" (T_YjrXX2824) and "Every Dinosaur Death in Jurassic World Camp Cretaceous" (zoVFpwZuj6o), the two leads for a series death, and the Jurassic World Kids clips "Sneaking Into the T.rex Nest" (07C3vy6GsVo) and "ASMR Calming Dinosaur Sounds (Slow Breathing)" (fas0rnUcHBU, a possible sleep source).
- **YouTube rate limit:** a burst of parallel requests caused a temporary "confirm you're not a bot" block of about 15 minutes. Run downloads one at a time, 20 s apart.
