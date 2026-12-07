# Proposed new dinosaur animations

A proposal for the lead. Nothing here is in the plan or the Art list. Each row can be answered by its number.

- **Source:** the December 2026 reference research (films, documentaries, park sims, action games, Minecraft mods, papers and live animals). Record ids such as `documentaries-pp-rex-liedown-01` are in `tools/anim-refs/refs/`; `python tools/anim-refs/grab.py --ref <id>` shows the frames.
- **Cost words:** *Design only* = an open Art list row gets a clearer design, no new row. *Variant* = a second version of a clip that exists or is on the list. *Transition* = a short clip between two states. *New clip* = a new row per species. *Code or effect* = no keyframe clip.
- **Fit:** the triggers use behaviours that Beta already has (needs, herds, nests, threat displays). Where a row needs something more (a model part, a new piece of behaviour, two animals lined up), its row says "Needs". Rows that cannot work in Beta are in part D.
- **Reference strength:** "seen" = the cited record shows this motion. "idea" = the record shows something close and the rest is a proposal.
- **Who can make it:** the kind of clip decides whether an agent can make a placeholder (`docs/animation-clip-guide.md`, section 1). *Agent* = the body stays upright and the feet stay planted. *Agent, lead sees the first pass* = a slow change of posture with the feet on the ground. *Artist only* = the body turns over or leaves the ground, a gait, a limb free in the air, or contact with another animal. The column does not hand out rows: the lead still gives each row.

## A. Designs for rows that are already on the list

These rows are Missing or Placeholder today and most say only "second call" or "idle variety". The research gives each one a concrete motion. No new rows. Rows the artists have already made (Done, Needs export) are left out.

| # | Open row | Proposed design: what the player sees | Why | References | Who can make it |
| --- | --- | --- | --- | --- | --- |
| A1 | Tyrannosaurus Call 2 | A boom with the mouth shut or nearly shut: a small dip, then the whole body pitches up on the hips, the snout points up, it holds about 4 s, then drops fast | Big archosaurs can call with the mouth shut; it reads as a different call from the roar at any distance | Seen: `actiongames-isle-rex-call-02` (the head is cropped in the hold, so the jaw is not clear), `science-crocodiles-world-alligator-bellow-01` | Agent |
| A2 | Tyrannosaurus Roar 3 | A short low threat: head down and forward, jaw half open, two or three short pulses with small head tosses, body still | Roar 1 is 7.5 s. A short pulsed threat gives a warning step below it | Idea: no clear reference for a threat of this kind. The pulse-and-toss pattern is from a courtship display (`craft-billnguyen-rex-display-01`) | Agent |
| A3 | Velociraptor Call 2 and Call 3 | Call 2: two or three short barks with a head toss each, and a nearby pack member answers about 2 s later with a smaller lift. Call 3: a low, soft contact call with the head level | Calls by meaning: gather against contact | `films-jp3-raptor-call-01`, `actiongames-isle-rex-call-03` | Agent |
| A4 | Idle 2, Velociraptor | Preen: the hand turns out, the neck comes down to it, a few nibbles, back | One small act, then back; bird-like | `minecraft-up-velociraptor-preen1-01`, `actiongames-isle-beipi-scratch-01` | Agent |
| A5 | Idle 2, Gallimimus | Fly snap: body planted, the beak whips at a fly, holds, then snaps the other way | Cheap, funny, very readable | Seen: one snap in `documentaries-pp-deino-scratch-01`. The repeat is a proposal | Agent |
| A6 | Idle 2, Dilophosaurus | Listen: the head tilts and lowers one side toward the ground or a log, holds about 2 s, lifts | Fits its curious character. It is the same motion family as the open Curious row, so the two can be made together: Curious turns toward a target, this one has none | Seen: `documentaries-pp-mononykus-curious-01` | Agent |
| A7 | Idle 2, Triceratops | A slow weight shift from one front foot to the other, a small head roll and one tail swish | Rhino-style standing idle | Idea: `gapfill-bobhumphries-rhino-idle-01` and `films-ct-pachy-idle-01` show the stillness and small head moves; the weight shift and the swish are a proposal | Agent |
| A8 | Scratch, Triceratops and Brachiosaurus | Rub on an object: rump or flank to a tree or log, sway about 1 s per side, the tail lifts, rock off | A heavy quadruped cannot reach itself with a foot the way the T. rex clip does. Needs: the animal must find a tree or log and line up on it, which is a new piece of behaviour. With no object, a slow lean and skin shudder in place is the fallback | Seen: `parksims-pz-elephant-scratch-02`, `documentaries-pp-deino-rub-01` | Agent: the lean in place. The rub on an object waits for the behaviour |
| A9 | Scratch, Gallimimus | Head scratch with one foot, standing on the other leg, a few fast strokes | Birds scratch the head with a foot | Idea: the only record is a gull (`science-birding-gull-scratch-01`); no ratite or ornithomimid was found doing it | Artist only: one leg is in the air |
| A10 | Shake body, Brachiosaurus | A slow wave from the neck base to the head and one tail swing, not a fast shake | Shake speed falls with mass; elephants hardly shake | `science-dickerson-mammals-shake-01` | Agent |
| A11 | Jump, Triceratops and Brachiosaurus | A heavy step-down: front feet drop one at a time, the body dips and settles. No airborne phase | Animals of this mass do not jump. The row says "jump gene", so this needs the lead's ruling. No video of a heavy animal stepping down a drop was found; the landing order comes from a horse record | `09_gapfill.md` (jump), `docs/animation-clip-sheets/jump.md` | Artist only: the feet leave the ground in turn |
| A12 | Sit, Triceratops | Rhino seat: the hindquarters go down with one hind leg tucked, the front legs stay straight | A clear pose between standing and lying, so sit, rest and sleep differ | `science-owensmith-rhino-rest-01` | Agent, lead sees the first pass. A draft exists, not approved |
| A13 | Sleep, Triceratops and Brachiosaurus | Triceratops: on the belly, chin down; a rare side-lying variant. Brachiosaurus: legs folded, neck laid forward or curled to the side | One lying pose cannot serve rest, sit and sleep (already a plan rule) | Seen: `documentaries-ia-elasmo-wallow-01` (side-lying). Idea: no source shows a sauropod asleep | Agent, lead sees the first pass. The side-lying variant: artist only |
| A14 | Sleep, Gallimimus | Bird sleep: on the belly, legs folded, head turned back and tucked on the body | Matches the fossil sleeping pose of small theropods | Seen: `actiongames-isle-beipi-sleep-01`; `07_science.md` (Mei long) | Agent, lead sees the first pass |
| A15 | Guard nest, Brachiosaurus | Stand over the nest and lower the head to it slowly now and then; no brooding | Two papers argue against it: sauropod eggs were incubated by ground heat, and a Rapetosaurus hatchling grew fast and fed itself. The nearest acting reference is elephant cows standing over calves | `09_gapfill.md` (guard nest) | Agent |
| A16 | Guard nest, small and mid bipeds | Settle on or beside the nest with a tail lift, watch with snap-and-hold looks, hiss at a threat from the nest without standing | The best nest reference found | `parksims-pk-raptor-guardnest-01`, `-02` | Agent, lead sees the first pass |
| A17 | Startled, Dilophosaurus and Gallimimus | In place: a quick crouch and a head snap toward the source, a freeze of 0.5 to 1 s, then the next state. No jump | The film animals startle without leaving the ground | Seen: `films-jp1-raptor-startled-01` (dark, body partly hidden), `science-africam-ostrich-startled-01` | Agent |
| A18 | Limp, all | The head carries the limp: it bobs once per stride, the stride is short, the hurt foot is held up | In the best limp found, the head moves more than the legs | Seen: the head rhythm in `actiongames-isle-galli-limp-01`. The foot carriage is hidden there, so it is a proposal | Artist only: a gait |

## B. Small additions with a large effect

Transitions and variants on behaviours that exist. These make the animals look alive for little work.

| # | Addition | Species | What the player sees | When | Cost | References | Who can make it |
| --- | --- | --- | --- | --- | --- | --- | --- |
| B1 | Wake and look round | All | The head lifts, it looks left and right for about 4 s while lying, then gets up | Waking from sleep, before Get up. The plan already says the T. rex "wakes with a yawn and a shake" (F2.0), and the Velociraptor has a "Get up (wake up)" row: this would be the same beat for the other species | Transition, per species | Seen: `parksims-jwe3-rex-sleep-getup-01`, `documentaries-pp-tarbo-wake-01` | Agent, lead sees the first pass: the body is lying |
| B2 | Nod off | All | Standing or lying: the head sinks slowly over several seconds, jerks up once, sinks again and settles | Start of the sleep window, before Sleep | Transition, per species | `documentaries-dr-allo-sleepy-01` (idea), `science-lesku-ostrich-sleep-01` | Agent, lead sees the first pass |
| B3 | Drink look-up | Brachiosaurus, Triceratops, Gallimimus first | Mid-drink the head lifts high (the neck base leads), scans, lowers again. Herd members do it at different times | Random during Drink, or a sound nearby | Variant of Drink (it replaces the drink clip's own neck keys, so it is not a head overlay) | Seen: `documentaries-pp-sauropod-drink-01`, `science-africam-ostrich-drink-look-01`, `parksims-jwe3-raptor-drink-01` | Agent |
| B4 | Eat look-up | All | Between bites the head lifts and looks round while chewing | Random during Eat | Variant of Eat | Seen: `documentaries-pp-trike-lookup-01`; chewing with the head up in `films-sws-brachio-eat-01` | Agent |
| B5 | Carcass shake | Tyrannosaurus (then Velociraptor) | The head lifts the food, shakes it, then tosses it back to swallow | Variant of Eat at a carcass. Needs: a piece of food drawn in the mouth | Variant | Seen: `films-jp1-rex-eat-01`, `documentaries-dn-spino-swallow-01` | Agent, after the food piece exists |
| B6 | Other rest side | Triceratops, Brachiosaurus, Dilophosaurus | The animal lies down on the other flank next time; in a long rest it rolls from belly to side and back | Each new rest; rare during Rest idle | Variant (mirror plus one roll) | `science-schiffmann-elephant-side-01`, `parksims-pk-dilo-restidle-01` | Artist only: the roll. The mirror is not a new clip |
| B7 | Stretch | Gallimimus, Velociraptor | After getting up: weight on one leg, the arm and leg of the other side stretch back, then settle | After Get up | New short clip | `science-sauer-ostrich-yawn-01` | Artist only: one leg is in the air |
| B8 | Nest check | All with a nest | The head lowers to the eggs, hovers, nudges one, lifts. Slow | Idle act at the nest, and after a threat leaves | Design only where a Guard nest row exists (the guard-nest sheet has this beat). New short clip for the nest-building idle of the four species that play a plain idle there today | Seen: `parksims-pk-raptor-guardnest-02`, `films-jp3-raptor-guard-nest-01` (interrupted by cuts) | Agent |
| B9 | Call answer | Velociraptor, Triceratops, Brachiosaurus | A second animal answers a call about 2 s later with a smaller head lift | A herd or pack member calls in range | Code: plays the existing Speak or Call clip with a delay | `films-jp3-raptor-call-01` | No clip (code) |
| B10 | Paw the ground | Triceratops | Head low, one front foot scrapes back once or twice | End of the threat display, before the ram wind-up. The existing `ramwindup` clip already keys one front leg: check it in game first, this may be covered | New short clip, only if `ramwindup` does not read as pawing | Idea: `craft-naturalist-rhino-threat-01` (blocky file); `actiongames-pot-eotri-threat-01` shows a foot lift, the scrape is hard to see | Artist only: a foot leaves the ground |
| B11 | Peek after a startle | Velociraptor, Gallimimus | During the freeze the head comes up to look, then down again | Threat still near after Startled | Variant | `minecraft-bed-armadillo-peek-01` | Agent |
| B13 | Blink | All | A 3 to 5 tick blink on its own clock, and on a fast head turn | Always | Needs eyelid cubes or an eye texture swap per model: a model question for the artist first | `craft-cobblemon-allspecies-blink-01` | No clip (model question) |
| B14 | Landing recovery | Velociraptor | After a leap the legs flex deep, the head counters, it settles in about 0.7 s | End of Pounce and Jump | Transition | `minecraft-fa-velociraptor-land-01` | Artist only: a landing |

Not listed because the plan already has them: foggy breath in cold biomes and the snort effect (F2.3 effects table, all six species). The research only adds a reference for timing them to the breath at rest: `parksims-jwe3-rex-restdown-01` (dust at the nostrils on each breath out).

## C. New behaviours that fit Beta systems

Each is a new clip per species named, plus a small behaviour rule.

| # | Behaviour | Species | What the player sees | When | References | Who can make it |
| --- | --- | --- | --- | --- | --- | --- |
| C1 | Courtship display | Tyrannosaurus: stands tall, snout up, still, small arm or head motion. Dilophosaurus: crests shown, slow head sway. Velociraptor: rears, then a low bow with the tail high. Gallimimus: arms spread, tail fan up, neck bow, a circling walk. Brachiosaurus: two necks rise and dip together. Triceratops: head low, slow frill tilt side to side | The male shows off before a pair mates | Breeding: a calm, fed pair (F2.5). Today mating has no clip. Needs: the Brachiosaurus version is two animals facing each other | Seen: `documentaries-pp-rex-courtship-01`, `documentaries-dn-dilo-display-01`, `actiongames-isle-utah-display-01`, `parksims-pk-galli-courtship-01`, `documentaries-wwd25-lusotitan-neckdisplay-01`. Idea: Triceratops (no reference) | Agent, except the Gallimimus circling walk (artist only) |
| C2 | Nuzzle | Tyrannosaurus pair; Triceratops and Tyrannosaurus with young | A slow head drop to the partner or the young, a hold near its head. Nothing fast | A bonded pair rests together; an adult stands by its own young. Needs: two animals close and facing; a head drop that stops short of contact avoids exact alignment | Seen: `documentaries-lop-rex-nuzzle-01`, `documentaries-pp-rex-guardyoung-01`, `documentaries-wwd25-pachy-nuzzle-01` | Agent |
| C3 | Dust bath | Gallimimus (Velociraptor lighter) | Lies down, arms flap, rolls to one side with leg kicks, back to the belly, dust settles, gets up neck first. About 11 s | Rest on sand or dirt; rare idle | `parksims-pz2-ostrich-dustbath-01`, `science-calgary-ostrich-dust-01` | Artist only: a roll with leg kicks |
| C4 | Mud wallow | Triceratops | Lies in mud, slumps to the side, two bouts of leg kicks, settles | Idle in mud or swamp | `documentaries-ia-elasmo-wallow-01` | Artist only: on the side with leg kicks |
| C5 | Ground roll | Tyrannosaurus | Lying: rubs the face on the ground, rolls onto the back with the legs up for 2 s, rolls back | Rare, while resting at full health | `parksims-jwe2reel-theropod-roll-01` | Artist only. The agent draft was stopped after 10 passes (2026-12-07) |
| C6 | Bluff charge | Triceratops | A short run that stops before contact, head toss, steps back | A step of the threat display before a real ram (F2.6) | Prehistoric Kingdom diary 45 (page only) | Artist only: a run |
| C7 | Freeze when watched | Velociraptor | During a stalk it stops and stands still when the target looks at it | Stalking a player who turns toward it. Code plus a still pose | `documentaries-wwd99-rex-nest-01` (idea) | Agent: a still pose |
| C8 | Circle the prey | Velociraptor pack | A slow circle, head low, tail high, before the leader attacks | The pack has a target and waits for the leader | `films-jp3-raptor-stalk-01` | Artist only: a gait |
| C9 | Stumble and knockdown | All | A heavy hit makes the animal stumble or fall and get up; a fleeing animal below the limp level can trip | Heavy damage; flight at low health | Prehistoric Kingdom Update 17 (page only); `actiongames-mhwilds-*-death-01` for the fall | Artist only: a fall |
| C10 | Dazed sway | Triceratops, Tyrannosaurus | Head held low, swaying side to side for 1 to 2 s | After a ram hits a wall or a fence shock | `minecraft-bed-ravager-stun-01` | Agent |
| C11 | Investigate the fallen | Dilophosaurus, Velociraptor | Short nose nudges at a fallen target before it displays or attacks | A player at low health or a fresh carcass | `films-jp1-dilo-sniff-01` (idea) | Agent |
| C12 | Sniff the kill | Tyrannosaurus, Velociraptor | Sniffs the carcass, then eats. No roar | After a kill. Uses the Sniff ground clip: code only | Prehistoric Kingdom diary 46 (page only) | No clip (code) |
| C13 | Wade and float | Brachiosaurus | Stands chest-deep and lowers the neck to the surface; in deep water the back floats and the front legs walk the bottom | Variant of Drink and Swim | Idea only: `films-jp1-brachio-herd-lake-01` (distant), Prehistoric Kingdom wiki (text) | Artist only: wading and floating |
| C14 | Pick up and carry | Tyrannosaurus, Dilophosaurus | A slow head lower, a quick snap, a lift and turn with the food in the mouth | Picking a dropped food item off the ground. Needs: the item drawn in the mouth | Seen: `documentaries-wwd25-spino-pickup-01` | Agent, after the item in the mouth exists |

## D. Set aside for now

Listed so they are not lost. Each needs something Beta does not have, or the lead has ruled on it.

| Idea | Why it waits |
| --- | --- |
| Play fight (Tyrannosaurus pair, raptor pack), Triceratops horn lock and Brachiosaurus rearing neck fight (`documentaries-pp-dread-rearfight-01`) | Two-animal partner clips. The animation plan review of 2026-11-03 left partner fights out because no clips exist, and Play uses existing clips (F2.3). Good references exist if this is reopened: `parksims-jwe3-social-rex-01`, `parksims-jwe3-social-raptor-01`, JWE2 and Prehistoric Kingdom horn lock |
| Hatchling acts: first look-round with a tail whip, backing out with the shell cap on the head, begging with the neck stretched up, feeding frenzy, chick freeze on a parent's alarm, juvenile play roll | Baby model clips are not in Beta (F2.3). The egg wobble before a hatch is an egg effect and could come earlier |
| Adult feeds the young (lowers the head, short heave) | Needs the begging clip and a feeding rule for young |
| Herd defence ring and shielding the young while fleeing | Mostly herd behaviour code; the clips it needs (turn on the spot, run) are on the list |
| Herd greeting, socialise in a circle | Weak references (idea only) |
| Tonic immobility (playing dead from fright) | Easy to mistake for a death |
| Standing on a wreck, shifting weight | Needs vehicle destruction |
| Fall asleep with a stagger and a sideways fall | Fits the tranquilised row, which is blocked with the guns (D08) |

## Rulings the sheets need

The per-clip sheets left these open because they change what the player sees. They are about rows on the Art list, not about new clips. (Two technical choices, the lie-down order of the Brachiosaurus and the foot order of a biped turn, are taken in the sheets and marked there as inference.)

| # | Question | What the references say |
| --- | --- | --- |
| R1 | Do Triceratops and Brachiosaurus jump at all (A11)? | Nothing of that mass jumps. A step-down clip is the honest version |
| R2 | Does the Brachiosaurus guard its nest (A15)? | The science says no. A stand-over with slow head drops is the nearest fit |
| R3 | Does the Dilophosaurus roar open the frill? | The sheet keeps the frill closed in the roar, so the open frill means one thing: the warning before the spit |
| R4 | Can the models blink (B13)? | Needs eyelid cubes or an eye texture swap; the artist decides |

## What I recommend

1. **Part A first.** It costs no new rows and it gives the open rows a concrete motion before any agent or the artist starts them. R1 to R3 need a ruling.
2. **From part B:** B1, B3, B4 and B8. They touch what the player watches most: sleeping, drinking, eating and nests.
3. **From part C:** C1 (mating has no clip at all today), then C3 and C4 as the first "comfort" behaviours.
4. **B13 (blink)** only after the artist says whether the models can carry eyelids.
