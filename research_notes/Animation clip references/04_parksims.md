# Park and zoo sims: clip references and behaviour lists

> **Times in this note are first-pass readings.** The video records were re-read from contact sheets afterwards. Where a time here differs from a record with `timing_checked`, or from a sheet in `docs/animation-clip-sheets/`, the record and the sheet are right.

Workstream `parksims`. Records: `tools/anim-refs/refs/parksims.jsonl` (39 records: 12 A, 21 B, 6 C). Every A record and most B records were checked on contact sheets made with `tools/anim-refs/grab.py` or with YouTube storyboard sheets (both in `.cache/anim-refs/`). Times in this note are video times (m:ss) unless a line says "from the start of the action".

Builds on `Animation resources and tools for Beta/07_science_led_game_diaries.md` (PK diaries 1 to 40, the Frontier MCV article, the Planet Zoo layer notes). New here: per-clip motion beats, PK diaries 43 to 50 and the Update 17 page for behaviour names, and the behaviour lists per game.

## 1. Best sources

1. **Prehistoric Kingdom raptor nesting video** (1MoGame, `k0kp_PYfZ-k`, 2:02 to 3:20). Steady game camera on one raptor: scrape, settle with a tail-fan lift, brood watch, egg tending, a hiss from the nest, a tail-wrap sleep curl and the get-up. The best guard_nest reference found. Records `parksims-pk-raptor-guardnest-01`, `-02`.
2. **Planet Zoo elephant species breakdown** (SimplySavannah, `31C5iBulHDU`, chapter "Elephant animations" 5:05 to 11:08). Steady side shots of object rubbing, a calf lying down onto its side, mud wallow and swimming. Best scratch and quadruped rest_down source.
3. **Alberto Munoz Sanchez Planet Zoo reel** (`Vkh62MAk770`). Frontier animator reel with playblast and in-game views side by side: elephant rump rub, elephant trunk at an enrichment post, crocodile tugging a feeder, lion cub lying.
4. **JWE2 reel captioned "Amy Hook, Principal Animator (Lead)"** (`0hJBXWU2CC0`, re-upload by an archive channel). Steady shots: a large theropod face rub and back roll (1:11), a crested theropod sniff and tail-up ground rub (1:26), rex play fight (0:00). Species are not named on screen.
5. **JWE3 Throneful T. rex gameplay** (`AlyAy53oUKk`, 5:25 to 5:52). The clearest big-theropod lie-down and rest idle found, side view, with dust on belly contact and on each exhale.
6. **JWE3 Cool Dinosaurs "All Abilities & Interactions" T. rex and Velociraptor** (`5ps1d23DMF8`, `QZ2UynKfAwE`). Staged flat test map, steady side cameras: sleep, wake, get-up, drink, tranquiliser collapse.
7. **Planet Zoo 2 bird nesting video** (BlueChimp, `DmGTnrGi5XA`, chapter "Ostrich" 3:30 to 4:21). Ostrich ground peck, chicks pecking, and a dust bath that ends in a clean get-up. Best Gallimimus stand-in source here.
8. **JWE3 "18 Amazing Dinosaur Social Behaviours"** (JWEDinosaurs, `0_2DiOXPN3Y`). Chaptered, staged, steady. Rex play fight frame-checked; raptor, Brachiosaurus and Triceratops chapters exist.
9. **PK dev diary 8 showcase** (BestInSlot, `usCtYnXZzz8`, 2:25 to 3:34). Isolated Dilophosaurus loops: standing sniff and alert, lying rest idle.
10. **PK feeder compilation** (JWEDinosaurs, `-GCb-me9_0Q`). Every species at a feeder with an on-screen species caption; steady but far.

Overrated or misleading:
- Hatching compilations (`xFkzLUDFkuY` for JWE3) show no egg break: in JWE3 the babies appear in the nest and walk out; in PK the eggs cross-fade to open shells (`vYgj8kvGNQU` 4:26). Neither game animates a crack or an emerge.
- "ALL DINOSAURS ... ARE PUT TO SLEEP IN PREHISTORIC KINGDOM" (`NKvhdaEIZrw`) is tranquiliser darts, not natural sleep. Useful only for sedated wobble and collapse end poses; most collapses are hidden by camera cuts.
- "Jurassic World Evolution 2 death animation dilophosaurus" (`kCOqi1p7hj8`) is a guest kill; the Dilophosaurus does not die.
- "ALL THEROPOD ATTACKS AND CALLS - Prehistoric Kingdom" (Rolm, `fyov0EPFnfg`): far, front-on camera, species not readable at frame size. Poor for call or roar timing.
- Throneful gameplay videos: long UI and map stretches, drifting camera, small animals. Mine them with a storyboard sheet first.
- The 1MoGame and Benny T cinematics cut every 2 to 5 s; use them for poses and ideas, not timing.

## 2. Per clip type

### guard_nest
- Pattern (PK raptor, `parksims-pk-raptor-guardnest-01`): settle in about 2.7 s from first knee bend to belly on the nest: head dips to check the nest (0.7 s), hips drop with the tail lifting and the tail fan opening (1.4 to 2.0 s), body flat and tail back down (2.7 s). Rest with the neck flat for about 3.5 s, then lift into a brooding sit. Brooding sit: arms slightly out over the eggs, head turns every 2 to 3 s, body still.
- Variety inside the guard state (`-02`): head swings down to the eggs and back (about 1.4 s, egg tending); a low-head hiss with open jaws held about 1.3 s, without standing up; a tail-wrap curl with the head tucked (sleep on the nest).
- Ground-bird version (PK Gallimimus, `parksims-pk-galli-hatch-01`): lies beside the clutch, neck upright, slow head turns; after the hatch the parent lowers its head into the shells and lifts it again.
- JWE3: parents stand near the nest (`parksims-jwe3-hatch-trike-01`); per-species parent and juvenile chapters in `ZxjahD2l9NY` (record `parksims-jwe3-babyparent-chapters-01`, not frame-checked).
- Body types: small theropod = sit on the nest; ornithomimid = lie beside it with the neck up; quadrupeds in JWE3 stand beside it. No sauropod nest guarding was seen.

### hatch
- No source in this family animates the egg break (see section 1). What they do give: hatchling first steps and a look-round (JWE3 raptor 33:58 to 34:06: walks out, stops, head tilts up, then a tight tail-whip spin to look back at 34:05), and a hatchling head tilt in PK Gallimimus (4:37). Records `parksims-jwe3-hatch-raptor-01`, `parksims-jwe3-hatch-trike-01`, `parksims-pk-galli-hatch-01`.

### rest_down, rest_idle, sleep, get_up
- Big theropod lie-down (JWE3 rex, `parksims-jwe3-rex-restdown-01`): knees fold first, chest goes down before the hips finish, belly contact at about 2.7 s with a dust puff, then a 2.5 s settle. Rest idle: slow breathing, a head turn about every 8 s, chin down onto the sand, a small dust puff in front of the nostrils on each exhale (2 to 3 s apart).
- Rex sleep and wake (`parksims-jwe3-rex-sleep-getup-01`): flat on the belly with the head on the ground; wakes head first, looks left and right for about 3 s while still lying, then a short forward-down anticipation, then the body rises. JWE3's rise takes about 1 s; stretch it to 2 to 3 s for weight.
- Small theropod sleep (PK raptor): tail wrapped round the body, head tucked against the flank.
- Dilophosaurus rest idle (PK, `parksims-pk-dilo-restidle-01`): a loop of about 4.7 to 5 s: S-neck up, head forward and down, chin on the ground, a quick roll onto the side (about 0.7 s), back up. Use the roll as a rare variant.
- Quadruped lie-down (Planet Zoo elephant calf, `parksims-pz-elephant-liedown-01`): front knees, then hind, then roll to the side; about 3.5 s from first bend to flat on the side for a calf.
- Sauropod lying idle (JWE3, `parksims-jwe3-brachio-lying-01`): legs folded under, neck upright in an S, slow head turns; sleepier variant with the neck curled forward and the tail wrapped round. (On-screen medical icon: may be a sick state.)
- Ground-bird get-up (PZ2 ostrich, `parksims-pz2-ostrich-dustbath-01`): neck reaches forward and low, the body rises behind it, the neck comes up last; about 2.7 s from the reach to upright.
- Shared rule across all body types: the head leads both into and out of rest (head checks the ground before the drop; head lifts before the body rises).

### scratch
- Large quadruped (Planet Zoo, `parksims-pzreel-elephant-scratch-01`, `parksims-pz-elephant-scratch-02`): rump pressed back on an object, swayed sideways about 1 s per sway; trunk curls up and the tail lifts as relief signs; rocks forward off the object to end. Calf version rubs the flank while walking past.
- Big theropod without a prop (JWE2 reel, `parksims-jwe2reel-theropod-roll-01`): lying face rub along the ground, roll to the side, roll onto the back with the legs up and a 2 s wriggle, roll back. Each roll about 1 s, holds 2 to 3 s.
- Mid-size theropod (JWE2 reel, `parksims-jwe2reel-crested-sniff-01`): head down at the ground, tail lifted near vertical as counterweight while the head rubs.

### death (collapse and end pose)
- Heavy quadruped (PK Triceratops, `parksims-pk-trike-collapse-01`): a long wobble with the head hanging low (about 6 s), then the legs buckle and the body rolls onto the side in about 1 s; end pose on the side, frill on the ground, legs out.
- Collapse while running (JWE3 rex, `parksims-jwe3-rex-tranq-run-01`): nose-dive forward onto the belly in about 0.7 s, keeps sliding forward.
- End poses: sauropod on its side with the neck laid straight along the ground (`parksims-pk-brachio-sedated-01`); ornithomimid on its side with the legs folded and the neck curled back (`parksims-pk-galli-sedated-01`); Triceratops lying with the head lowering over 2 s (`parksims-jwe2-trike-lying-01`).
- All of these are tranquiliser or knockout states, not true death clips. Neither JWE nor PK showed a staged natural-death animation in the sources checked.

### limp, injured_flinch, startled, sentry
- Sedated stagger (PK rex, `parksims-pk-rex-sedated-01`): head swings low and wide, jaw open, uneven steps, then a low crouch. A model for a low-health walk overlay.
- Dart hit (PK Triceratops 14:36 to 14:38, PK rex 1:13): sharp turn toward the source with the head up and the body twisting. Use as injured_flinch or startled.
- Gallimimus alert stop (PK, `parksims-pk-galli-sedated-01`): after the flight the neck goes fully vertical, the wings are held slightly out, small sways while still.
- PK Update 17 adds stumbles, knockdowns and trips on damage, and a trip for low-health animals that flee (`parksims-pk-update17-knockdown-01`, page only).

### idle, look, sniff_ground, turn
- Rex standing idle (JWE3, `parksims-jwe3-rex-idle-01`): body still, a new head direction every 6 to 8 s.
- Dilophosaurus standing loop (PK, `parksims-pk-dilo-loop-01`): sniff low, then a tall upright alert; the change in neck height is what reads. Loop about 8.7 s.
- Raptor idle before play (JWE3, `parksims-jwe3-social-raptor-01`): too still to copy.
- Turn in place: only the hatchling tail-whip spin (JWE3 raptor 34:05). PK notes (07) cover the smoothed turn for heavy species.

### threat_display, frill, roar
- Rex face-off (JWE3, `parksims-jwe3-social-rex-01`): two body lengths apart, heads bob, jaws open, then a charge and a neck-over-neck push.
- Triceratops threat (JWE2, `parksims-jwe2-trike-display-01`): head low with the horns aimed, a sideways head toss at 3 s, a bellow at 6.25 s, then a low hold.
- Dilophosaurus frill (JWE2, `parksims-jwe2-dilo-frill-01`): opens for about 1.25 s at the kill and closes before feeding.
- Raptor hiss from the nest (PK): low head, open jaws, about 1.3 s, no step forward.
- No usable roar or call timing in this family (see Gaps).

### eat, ground_peck, drink
- Rex at a meat feeder (PK, `parksims-pk-feed-rex-01`): bite with the head down, lift-and-pull tear, about 2.5 s a cycle.
- Brachiosaurus high browse (PK, `parksims-pk-feed-brachio-01`): neck raised to about 60 degrees, only the head works, body planted. PK does not rear up to feed.
- Ostrich ground peck (PZ2, `parksims-pz2-ostrich-peck-01`): neck bends at its base, the body tips only a little, pecks about 1.3 s apart, full head-up between bouts.
- Raptor drink (JWE3, `parksims-jwe3-raptor-drink-01`): quick dip and a snout-up swallow, 1.5 to 2 s per sip; a neighbour looks up while the other drinks.

## 3. Taste notes

- The head leads every state change: it checks the ground before a lie-down, lifts before a get-up and looks round before the body rises (PK raptor, JWE3 rex). A clip where the body moves first reads as machine-made.
- A counterweight reaction sells a drop: the raptor tail lifts and the fan opens as the hips go down; the crested theropod's tail rises as its head goes to the ground.
- Rest states carry small breathing effects: JWE3 puts a dust puff at the nostrils on each exhale (2 to 3 s apart) and a bigger puff at belly contact. Cheap in Minecraft (particles), high payoff.
- Idles hold still for long stretches and change one thing at a time: the JWE3 rex changes head direction every 6 to 8 s and nothing else moves.
- Secondary relief signals: elephants lift the trunk and the tail while rubbing; check that a scratch clip has one non-contact part reacting.
- Contrast of neck height carries ornithomimid and Dilophosaurus clips (sniff low, then tall alert).
- Weight scaling: JWE3 rises are too fast (about 1 s for an adult rex, under 0.5 s on a revive). Planet Zoo and PK give heavier timing (3.5 s calf lie-down, 6 s pre-collapse wobble).
- Where both games show the same beat, PK's version has more overlap and settle; JWE's is quicker and cleaner to read at distance.

## 4. Proposal candidates

### 4a. Behaviour and animation lists per game (confirmed only)

Mark ★ = not in Nublar's inventory as a clip type (`00_inventory.md`). "Seen" = frames I looked at; "chapter" = a chapter title only; "page" = text only.

**Jurassic World Evolution 3**
- Tyrannosaurus: lie down and rest idle with nostril dust (seen); sleep flat, wake look-round, get up (seen); standing head-look idle (seen); ★ play fight: face-off, charge, neck-over-neck push (seen); drink at a shore and eat at a feeder (storyboard only); collapse while running (seen); ★ parent-juvenile interaction (chapter); juveniles that grow up challenge for alpha (TheSixthAxis preview, page).
- Velociraptor: drink with a neighbour look-up (seen); ★ play: leap-in, wrestle roll, chase (seen); hatchling look-round and tail-whip spin (seen); ★ parent-juvenile (chapter; JWE wiki says "parental bonding"); "teenage raptor mood swings" (preview, page).
- Triceratops: hatchlings at a nest with an adult beside it (seen); ★ parent-juvenile (chapter); social (chapter 2:43 in `0_2DiOXPN3Y`, not checked).
- Brachiosaurus: lying in water with the neck up, curled lying variant (seen, maybe sick state); ★ parent-juvenile (chapter); social (chapter 2:00, not checked); juveniles need low food (feature-focus press text).
- Gallimimus: sits at the nest (seen, far); lying and rising (seen, 8:12); wading (storyboard); ★ parent-juvenile (chapter).
- Dilophosaurus: hatch and parent-juvenile chapters only (not checked).
- All species: hatch = baby appears in the nest (seen); "some species fiercely protective of their young, others let them merge with the herd; some juveniles follow adults of other species" (Feature Focus press release, page).

**Jurassic World Evolution 2**
- Triceratops: head-low threat with head toss and bellow (seen); ★ horn-lock sparring between two adults (storyboard 2:26 to 2:40 of `Pj1W6pPa2po`); lying head-lower (seen).
- Dilophosaurus: frill flare at a kill (seen).
- Tyrannosaurus: ★ play fighting and ★ sharing a feeder (JWE wiki citing the Frontier Species Field Guide, page).
- Velociraptor: pack hunt, socialising, ★ fence-climb escape (JWE wiki, page; video titles).
- Reel (species unnamed): ★ big-theropod face rub and back roll (seen); mid-size theropod tail-up ground rub and hiss (seen); dromaeosaur head toss with food (seen).

**Jurassic World Evolution 1** (JWE wiki "Dinosaur Behavior", page): ★ socialise in a circle (chirp, roar, hiss); ★ territorial square-up without blows; ★ "Dying" lie-down state like sleep; sleep added in update 1.5; panicking; attacking a fence.

**Prehistoric Kingdom**
- Velociraptor: courtship (storyboard 0:24 to 0:34; inference from the video's title and order); ★ nest scrape and settle, brood watch, ★ egg tending, hiss from the nest, ★ tail-wrap sleep on the nest, get up from the nest (all seen); drink or bathe in water (storyboard 4:30); carcass feeding (storyboard 1:18); ★ head crest that unfurls in some animations, magpie-like calls (PK wiki, page); ★ scuffle partner animation (diaries 49 and 50, page).
- Tyrannosaurus: sedated stagger (seen); feeder bite-tear (seen); ★ sniff the kill instead of roaring after a kill (diary 46, testing, page); slow-walk and strafe in battle, leap-and-chomp lunge (diary 45, page); partner interaction (U17 chapter 1:59 in `1S0QIw5nmos`); courtship and nesting (`oVdOBvHfbb8`, not checked).
- Triceratops: sedated wobble and roll-over collapse (seen); ★ three horn-lock variants (U17 page); courtship, nest, baby (`5aUTovEj2z8`, not checked).
- Brachiosaurus: high browse (seen); ★ floating swim with hindquarters up and forelegs walking the bottom (PK wiki, page); ★ close-range kick (diary 46, page); side-lying end pose (seen).
- Dilophosaurus: lying rest loop with a side roll (seen); standing sniff and tall alert loop (seen); ★ crest display and birdlike vocal performance (PK wiki, page); close-range kicks and slashes (diary 46, page).
- Gallimimus: ★ courtship display (seen); brooding beside the eggs and ★ shell inspection (seen); hatchling head tilt (seen); alert stop (seen); lying, wading (storyboard).
- All species (U17 page, diaries 45 and 46): ★ stumble, knockdown and trip on damage; ★ trip while fleeing at low health; ★ bluff charge; ★ circling a rival and backing off when tired; smoother exits from eat and drink states.

**Planet Zoo and Planet Zoo 2** (stand-ins)
- Elephant: ★ rump and flank rub on an object (seen); calf lie-down onto the side (seen); trunk probing an enrichment post (seen); ★ mud wallow and swim (storyboard 9:13 and 10:42 of `31C5iBulHDU`).
- Ostrich (PZ2): ground peck (seen); chicks peck (seen); ★ dust bath (seen); get-up (seen); egg to chick by swap (seen).
- Crocodile (reel): grips and tugs a hanging feeder (seen, 0:12 of `Vkh62MAk770`).
- Planet Zoo 2 exists and is out: announced 28 May 2026 (official announce trailer `G6-yj80Guxg`), launched 13 Oct 2026 (official "OUT NOW" launch trailer `_zqLJeOiFbE`).

### 4b. Proposals for Nublar

| Proposal | Species | What it looks like (beats) | Seen in | Trigger in game |
| --- | --- | --- | --- | --- |
| `dust_bath` | Gallimimus | lie, wings flap 0.7 s, roll to side with leg kicks 2 s, back to sternal, dust settles, get up neck-first (about 11 s) | `parksims-pz2-ostrich-dustbath-01` | rest need on sand or dirt; rare idle |
| `ground_roll` (back roll) | Tyrannosaurus; Velociraptor as a lighter variant | lying face rub, side roll, back roll with legs up 2 s, roll back | `parksims-jwe2reel-theropod-roll-01` | idle while resting, full health |
| object rub (scratch variant) | Triceratops, Brachiosaurus | rump to a tree or block, sway about 1 s per side, tail lifts, rock off | `parksims-pz-elephant-scratch-02` | idle next to a solid block or log |
| `play_fight` | Tyrannosaurus (pair), Velociraptor (pack) | face-off, charge, neck-over-neck push, separate (rex, about 20 s); leap-in, wrestle roll, chase (raptor, about 4 s) | `parksims-jwe3-social-rex-01`, `parksims-jwe3-social-raptor-01` | two healthy, fed adults of one group near each other |
| `horn_lock` | Triceratops | two adults lock horns and push; PK has three lengths | JWE2 `Pj1W6pPa2po` 2:26; PK U17 page | herd social or breeding rivalry |
| `courtship_display` | Gallimimus (also raptor in PK) | tail fan up, wings spread, neck bow, wings-low circling walk | `parksims-pk-galli-courtship-01` | breeding readiness, female nearby |
| nest settle and tail-wrap brood sleep (guard_nest variants) | Velociraptor | settle 2.7 s with tail-fan lift; sleep curled round the eggs | `parksims-pk-raptor-guardnest-01`, `-02` | guard_nest at night |
| `egg_tend` | Velociraptor, Gallimimus | head down to the eggs and back, about 1.4 s; Gallimimus checks the shells after hatching | same, `parksims-pk-galli-hatch-01` | idle while on or beside a nest |
| `dust_snort` (effect plus small head motion) | Tyrannosaurus, Triceratops | dust puff at the nostrils on each exhale, 2 to 3 s apart, chin on the ground | `parksims-jwe3-rex-restdown-01` | rest_idle and sleep on sand or dirt |
| wake look-round (get_up variant) | all | head up, looks left and right about 3 s while lying, then rises | `parksims-jwe3-rex-sleep-getup-01` | waking from sleep |
| lie-on-side shift (rest variant) | Dilophosaurus, Triceratops, Brachiosaurus | from sternal, roll to the side and back (0.7 s raptor-size, slower for heavy) | `parksims-pk-dilo-restidle-01`, `parksims-pz-elephant-liedown-01` | long rest, rare |
| `knockdown` and low-health trip | all | stumble or fall on a heavy hit; a fleeing animal below the limp threshold trips | PK U17 page | heavy damage; flee at low health |
| `bluff_charge` | Triceratops | short forward lunge that stops before contact | PK diary 45 (page) | threat from a player or predator before attack |
| post-kill sniff | Tyrannosaurus, Velociraptor | sniff the carcass instead of roaring | PK diary 46 (page) | after a kill |
| drink look-up by a neighbour | Velociraptor, Gallimimus | one drinks, the next raises its head and scans | `parksims-jwe3-raptor-drink-01` | herd or pack member drinking |
| hatchling first look-round | all babies | stops, head tilts up, tail-whip spin to look back | `parksims-jwe3-hatch-raptor-01` | first seconds after hatch |
| parent-juvenile interaction | all | per-species clips in JWE3 (not checked) | `parksims-jwe3-babyparent-chapters-01` | adult and baby of one family near each other |
| `socialise_circle` | herd and pack species | group stands in a circle and calls | JWE wiki (page) | herd idle |
| floating swim posture (swim variant) | Brachiosaurus | hindquarters float, forelegs walk the bottom | PK wiki (page) | deep water |

## 5. Gaps

- **No tier A**: yawn, sneeze, shake_body, call, roar, jump, crouch_leap, stalk, swim, rear_feed, curious, sit (tame stay), turn, speak, sniff_air, attack, frill, hatch (egg break), limp (only a sedated stagger, B). These games do not stage yawns, sneezes or body shakes on screen in anything I found; the PK and JWE showcase videos show feeding, social, rest and fight states instead.
- **rear_feed**: PK's Brachiosaurus browses a tall feeder with the neck only; no rear-up was seen.
- **Gallimimus in PK feeders**: the feeder compilation (Feb 2025) predates PK's Gallimimus (Update 15, Aug 2025).
- **Not frame-checked, worth a later look**: JWE3 parent-juvenile chapters (all six species); JWE3 social chapters for Velociraptor, Brachiosaurus and Triceratops; PK U17 partner interactions (rex 1:59, Triceratops 4:15 in `1S0QIw5nmos`); PK rex and Triceratops courtship and nesting videos (`oVdOBvHfbb8`, `5aUTovEj2z8`); PK young-herd chapters (`-Q4V3B6POIo`); Jack O'Callaghan Planet Zoo pack reels (`3pT3XhKfdQU`, `33Ysc9QU_SU`, `JMApv6NLS40`, `FzI1YsUerNA`; storyboards made, not read); the lion cub at the end of the Munoz reel (possible yawn, 1:36 to 1:40, not checked).
- **Animator reels**: only two found that show these creatures in isolation (Munoz, Planet Zoo; the JWE2 reel captioned Amy Hook, re-uploaded by an archive channel). No Blue Meridian (PK) animator reel and no JWE3 reel found on YouTube; ArtStation and Vimeo web searches returned none.
- **Could not reach**: forums.frontier.co.uk and jurassicworldevolution.com (403; the Species Field Guides and the JWE3 "Bringing dinosaurs to life" post), the JWE3 in-game dinosaurs guide page (403), fandom HTML (402; read through the MediaWiki API instead). YouTube blocked this machine for about 15 minutes after a burst of metadata requests (429 and a bot check); I waited, did not use cookies, and ran later requests one at a time.
- **Not checked**: Zoo Tycoon, Jurassic Park: Operation Genesis and Parkasaurus. JWE and PK filled the time and nothing pointed to clips there that the others lack.
