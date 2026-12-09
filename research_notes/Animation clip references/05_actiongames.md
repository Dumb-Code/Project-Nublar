# 05 Action and survival games: clip references

> **Times in this note are first-pass readings.** The video records were re-read from contact sheets afterwards. Where a time here differs from a record with `timing_checked`, or from a sheet in `docs/animation-clip-sheets/`, the record and the sheet are right.

Workstream `actiongames`. Records: `tools/anim-refs/refs/actiongames.jsonl` (36 records: 4 tier A, 23 tier B, 9 tier C). Builds on `research_notes/Animation resources and tools for Beta/07_science_led_game_diaries.md` (dev-diary lessons for Saurian, Path of Titans, The Isle); this note adds per-clip motion only.

How the frames were read: `tools/anim-refs/grab.py` contact sheets, plus cropped 4 to 6 fps sheets cut from the same cached clips. Vimeo frames were read in the built-in browser because yt-dlp needs a Vimeo login. Times in record ids are video times; beat times are seconds from the record's `start`.

## 1. Best sources

Worth an animator's time:

- **Kouga, "EVRIMA GUIDE - Tyrannosaurus Rex" (The Isle)**, chapter Calls, 0:00 to 1:03. Six labelled rex calls in one steady three-quarter shot, daylight, no cuts. Best call reference found. `actiongames-isle-rex-call-01`, `-02`, `-03`.
- **DinoNerds, "Gallimimus broken leg and arm animations" (The Isle animator Bryan Phillips on stream)**, 1:13 to 1:45. An in-place limp loop in side view in the animator's own viewport. Only clean limp loop found. `actiongames-isle-galli-limp-01`.
- **Jay-Tano, "Path of Titans-Eotriceratops-Calls and Emotes"**. Chaptered calls, shake, look-around and threat emotes in one steady view. Best quadruped threat. `actiongames-pot-eotri-threat-01`.
- **DinoNerds, "New Beipiaosaurus animations, Gallimimus graze" (Bryan Phillips stream)**. Feathered theropod scratch, preen, bird-style sleep, side-lying, get-up; Gallimimus graze pose. Poses only, the animator scrubs. `actiongames-isle-beipi-*`, `actiongames-isle-galli-graze-01`.
- **Kouga, "EVRIMA GUIDE - Nesting System (2025)"**, chapter Hatchlings. Egg wobble, hatch, stand, begging, parent feeding. `actiongames-isle-nest-hatch-01`, `actiongames-isle-nest-beg-01`.
- **MonsterSlayer Squad, "All Monster Death Sequence / Animation / Ecology in Monster Hunter Wilds"**. Every Wilds death, chaptered. High camera, but the full stagger-fall-settle arc is visible. `actiongames-mhwilds-*-death-01`.
- **Jurassic Rim "Animation Showcase" videos**. Monster Hunter clips on a plain grey stage with a slow orbit. Cleanest way to see Monster Hunter monster acting. `actiongames-mh-jagras-*`.

Overrated as reference (a finding):

- **Monster Hunter gameplay captures** (Viperline "Monster Naptime", limp and yawn clips): the camera is close and moves with the hunter, there is a HUD, and the nest and night scenes are dark. The "Injured rest" and yawn moments cannot be read. Use them for the idea only.
- **Saurian "Tyrannosaurus Animations (WIP)"**: dark model on black, the view cuts between side and front every 2 s, each clip plays once, on-screen labels lag the chapters.
- **Horizon Zero Dawn reels** (Richard Oud, Peer Lemmers on Vimeo): excellent combat, but 2 to 5 s cuts of attacks and strafes. No idle, rest or ambient material in the parts checked.
- **Official Monster Hunter ecology trailers** (Barroth): cinematic cuts every 2 s.
- **Path of Titans gameplay clips** (Zhuchengtyrannus sit and sleep, Brachiosaurus broadcast): player camera, cuts, emote wheel over the frame.

## 2. Per clip type

### call (priority 1)

- Pattern (Isle rex broadcast, `actiongames-isle-rex-call-01`): dip 1 s (head and chest drop to knee height, knees bend, tail tip rises), rise 1.5 s (head sweeps forward, then up, jaw opens on the way up), peak hold 1 to 1.5 s (snout about 35 deg up, jaw about 45 deg, a small head shake), recovery 2 s (head down first, jaw closes behind it). Total about 8 s.
- Second call for Tyrannosaurus (`actiongames-isle-rex-call-02`): closed-mouth upright call. Small anticipation 0.75 s, slow pitch-up of the whole body around the hips 1.25 s to 60 to 70 deg, tail on the ground, hold about 5 s with a slow sway, fast drop 0.5 s.
- Call variants by meaning (`actiongames-isle-rex-call-03`): friendly = head low, jaw half open, soft; aggressive = head forward and low, short; danger = head tossed high, abrupt; short vocal (`speak`) = body still, jaw only.
- Quadruped (`actiongames-pot-eotri-call-01`): one slow head raise of 30 to 40 deg, mouth open, hold about 3 s, the body barely moves.
- Sauropod: no usable source; the Path of Titans broadcast is filmed from behind the neck (`actiongames-pot-brachio-call-01`, tier C).
- Body type rule: big theropod calls use the whole body (dip and pitch); quadruped calls use the head and neck only.

### limp (priority 1)

- Pattern (`actiongames-isle-galli-limp-01`, Gallimimus): once per stride the neck folds down and back into a tight S and the head drops to shoulder height; on the next step the neck re-extends and the head is at its highest. The hurt foot is held up with curled toes and stays off the ground longer. The body pitches forward on the dip, the tail tip rises. Cycle about 1.25 to 1.33 s.
- Lesson: the limp reads from the head bob more than from the legs. A limp with a steady head looks like a slow walk.
- Monster Hunter monsters limp away when weak (`actiongames-mh-jho-limp-01`, VICE interview in `actiongames-mh-fujioka-easytells-craft-01`), but no capture shows it clearly.
- Big theropod, quadruped, sauropod: nothing usable found in this family.

### hatch and guard_nest (priority 1)

- Hatch (`actiongames-isle-nest-hatch-01`): egg rocks about 10 deg side to side for about 3 s; shell bursts; the hatchling flops out onto its side with the head up; it lies on the belly with the head low for about 2 s; it stands head first, legs second, and the neck is upright about 4 s after the burst; first steps. Total about 9 s.
- Hatchling posture (`actiongames-saur-babyraptor-idle-01`): upright stance, large head, arms tucked, short quick steps.
- Nest care (`actiongames-isle-nest-beg-01`): young stretch the neck straight up toward the parent and may rear onto the hind legs; the parent lowers its head to the ground beside them. No source showed an adult guarding a nest against a threat.

### sleep, rest_down, rest_idle, sit, get_up (priority 1)

- Three sleep shapes seen:
  1. Chin flat on the ground, jaw slack and a little open, very slow breathing (Monster Hunter, `actiongames-mh-anja-sleep-01`). Fits Tyrannosaurus.
  2. C-curl: head and tail brought round to one side (Path of Titans Zhuchengtyrannus, `actiongames-pot-zhucheng-sleep-01`). Fits big theropods.
  3. Bird style: on the belly, legs folded, head turned back over the shoulder and tucked into the body (Beipiaosaurus, `actiongames-isle-beipi-sleep-01`). Fits feathered Velociraptor and Gallimimus.
- A side-lying sprawl variant (Beipiaosaurus) gives a second rest pose.
- Lying idle with the head raised and the mouth wide open (Beipiaosaurus at 7:00) is unlabelled: a lying call or a yawn.
- Falling asleep from a drug (Monster Hunter): stagger with a dropping head, then a sideways fall, then the jaw goes slack.
- No tier A source; all of these are poses without clean timing.

### death (priority 1)

- Pattern (`actiongames-mhwilds-anja-death-01`, `actiongames-mhwilds-quem-death-01`): a last action first (2 to 4 s of drunken side steps for the theropod body, or an upright struggle of about 1.75 s for the bird body), then a fast fall of about 0.5 s onto the side or chest, then a long settle of about 4 to 5 s where the head and tail move last.
- Bird body falls forward onto the chest; big theropod falls onto its side.

### threat_display and roar (priority 2)

- Quadruped (`actiongames-pot-eotri-threat-01`, tier A): small lift 0.25 s; head drops sharply with horns forward and front legs bent; hold low 2.5 s while the head yaws about 20 deg each way; hook the head up and lift one front foot; drop again and paw the ground; head up with the mouth open; settle. About 8 s.
- Raptor (`actiongames-isle-utah-display-01`): rear up near vertical, then a low bow with the tail raised high and curled, about 3 s per pair.
- Big theropod snarl: Isle "Aggressive" call, head forward and low, short open jaw.

### idle, look, shake_head (priority 1 and 2)

- Monster Hunter idle (`actiongames-mh-jagras-idle-01`): a short shake, then slow head turns over the shoulder; feet stay planted.
- Quadruped look (`actiongames-pot-eotri-look-01`): the shoulders turn about 45 deg with the head; to the far side first, then to the near side until front-on; about 10 s.
- Quadruped head shake (`actiongames-pot-eotri-shake-01`): head drops to its lowest point, then quick small yaw shakes for about 0.8 s. The torso does not move, so this is not a `shake_body` source.
- `shake_body`: no source found in this family.

### eat and ground_peck (priority 2)

- Eat start (`actiongames-mh-jagras-eat-01`): rear up 0.5 s, then slam down onto the food, then repeated tearing.
- Gallimimus graze pose (`actiongames-isle-galli-graze-01`): back level, neck arcs down so the beak is on the ground ahead of the toes, tail raised as a counterweight, legs straight.

### scratch (priority 1)

- Feathered theropod (`actiongames-isle-beipi-scratch-01`): hand up to the face, claws at the beak; and a preen where the beak nibbles the raised arm. Poses only.

### turn (priority 1)

- Big theropod reposition (`actiongames-hzd-oud-reel-craft-01`): the head stays locked on the target while the legs step the low, level body round under it.

## 3. Taste notes

What separates the best clips in this family from average ones. Each line can be checked on a clip.

- **The start-up is the tell.** Capcom's lead monster animator says he can name an attack from its start-up alone (`actiongames-mh-yamazaki-startup-craft-01`). Every Nublar action clip needs a distinct first 0.3 to 1 s where the head and the weight move first.
- **Big actions have a dip before them.** The Isle rex broadcast dips for a full second before the call; the Eotriceratops threat lifts for 0.25 s before the drop; the Jagras rears before it bites food. Clips that start straight from idle look machine-made.
- **Holds are long.** Peak holds are 1 to 1.5 s for a roar-type call and up to 5 s for a closed-mouth call. Average clips go in and out of the peak with no hold.
- **Recovery is slower than the action.** Isle call: rise 1.5 s, recovery 2 s. Monster Hunter death: fall 0.5 s, settle 4 to 5 s. The head and tail arrive last.
- **State reads from the silhouette.** Capcom gives each monster distinct poses for alarmed, enraged, exhausted and weakened (`actiongames-mh-fujioka-tells-craft-01`). Test: pause any frame of limp, sleep, threat and call side by side; each must read without sound.
- **One pose means one thing.** Early monsters get easy tells so that a given pose always leads to the same action (`actiongames-mh-fujioka-easytells-craft-01`).
- **Injury is in the head.** The Isle limp moves the head more than the legs.
- **Angle the action to show the silhouette.** Guerrilla found head-on attacks unreadable and angled them (`actiongames-hzd-fireclaw-craft-01`).
- **Quadrupeds turn the shoulders with the head.** The Path of Titans look-around moves the whole front body.
- **Hide repetition.** Guerrilla blends at random between several walk variants (`actiongames-hzd-fireclaw-craft-01`).

## 4. Proposal candidates

Behaviours not in `00_inventory.md` that these games use.

| Name | Species | What it looks like | Seen in | Trigger in game |
| --- | --- | --- | --- | --- |
| `proposal:upright_boom_call` | Tyrannosaurus | Small dip, slow pitch-up on the hips to 60 to 70 deg, tail on the ground, closed mouth, hold about 5 s, fast drop | `actiongames-isle-rex-call-02` | Second call; territory call at dawn or dusk |
| `proposal:beg_food` | all hatchlings | Neck stretched straight up toward the adult's head; may rear onto the hind legs | `actiongames-isle-nest-beg-01` | Baby is hungry and an adult of its species is near |
| `proposal:regurgitate_feed` | all adults | Head lowered to the ground beside the young, short heave | `actiongames-isle-nest-beg-01` | Adult near a begging baby |
| `proposal:courtship_display` | Velociraptor | Rear up near vertical, then a low bow with the tail high and curled, repeated | `actiongames-isle-utah-display-01` | Breeding pair; could also open a threat |
| `proposal:paw_ground` | Triceratops | One front foot lifts and scrapes back once or twice, head low | `actiongames-pot-eotri-threat-01` | End of threat display, before a charge |
| `proposal:preen` | Velociraptor, Gallimimus | Arm raised, the beak nibbles the arm; or the hand claws at the face | `actiongames-isle-beipi-scratch-01` | Idle variety; after rain or a swim |
| `proposal:sleep_head_tuck` | Velociraptor, Gallimimus | On the belly, legs folded, head turned back and tucked into the body | `actiongames-isle-beipi-sleep-01` | Sleep variant for feathered species |
| `proposal:fall_asleep` | all | Stagger with the head dropping, sideways fall, jaw goes slack | `actiongames-mh-anja-sleep-01` | Very tired animal; also fits the blocked `tranquilised` row later |
| `proposal:herd_greeting` | Triceratops | Two animals meet head to head and circle before the group settles (idea only) | `actiongames-saur-trike-social-01` | Herd members meet after a split |

Variants and transitions:

- Sleep on the side (sprawl) as a second rest pose for feathered species (`actiongames-isle-beipi-sleep-01`).
- C-curl sleep for Tyrannosaurus (`actiongames-pot-zhucheng-sleep-01`).
- Death with a last action: stagger steps for theropods, an upright struggle for the bird body (`actiongames-mhwilds-*-death-01`).
- Call variants by meaning: friendly low and soft, danger tossed high (`actiongames-isle-rex-call-03`).
- Egg wobble before the hatch as its own short loop on the egg (`actiongames-isle-nest-hatch-01`).

## 5. Gaps

- **No tier A** for: `guard_nest`, `hatch`, `yawn`, `sneeze`, `startled`, `shake_body`, `sleep`, `turn`, `idle`, `jump`, `rest_idle`, `sit`, `rest_down`, `get_up`, `scratch`, `death`. Tier A exists only for `call`, `limp`, `threat_display` (and `roar` through the rex broadcast).
- **Nothing at all** for `sneeze`, `jump`, `shake_body`, `rear_feed`, `crouch_leap`, `curious`, `injured_flinch`, `sniff_ground`, `sniff_air`, `swim`, `stalk`.
- **Species**: Brachiosaurus has no usable source here. Dilophosaurus only through stand-ins.
- **Not covered for lack of time**: Beasts of Bermuda, Primal Carnage, ARK, Dino Crisis, Exoprimal, Red Dead Redemption 2, Zelda: Breath of the Wild, Second Extinction; Horizon idle and alert states (the reels checked hold only combat); Monster Hunter turf wars (Deviljho turf war compilation `GIReuJ1mduQ` found, not viewed); Path of Titans emote wheel update video (`9esrL-SYb8A`, found, not viewed); Isle calls compilation for all species (`LWUnGaDXAK4`, 29 min, found, not viewed).
- **Animators**: The Isle animation work is streamed by Bryan Phillips (Twitch `ti_bryanphillips`, named in the DinoNerds video descriptions; his job title is not confirmed from an official source); recaps of those streams are the best Isle source. No ArtStation or Vimeo reel for The Isle, Path of Titans, Saurian or Monster Hunter animators was found. Capcom staff named in interviews: Ken Yamazaki (Sunbreak monster lead animator), Kenji Yamaguchi (monster animation lead), Kaname Fujioka (director).
- **Talks not read**: GDC "Animation Bootcamp: Bringing Life to the Machines of Horizon Zero Dawn" (Richard Oud, `50mIKB-NACU`) and "A Study of Creature Animation in Film and Games" (Jalil Sadool, `tBz7LlbvXFI`): caption download returned HTTP 429. No CEDEC talk on Monster Hunter monster animation was found; the CEDEC 2018 Monster Hunter: World report on gamer.ne.jp returned 403.
- **Blocked routes**: YouTube rate-limited this machine for about 15 minutes (HTTP 429, bot check); the bot check was not bypassed. Bilibili search returned HTTP 412. Fandom wikis returned 402 to the page fetcher. Vimeo needs a login for yt-dlp, so Vimeo frames were read in the built-in browser.
