# Part 4 · Look and feel outside the creature bodies

## A. Sound

A buried Coralosaur gives itself away by sleeping. A buried Lushsaur goes quiet. A flying Chorusoatl layers air movement and a wing stroke on the same animation frame. These are three different playback decisions in code. `CoralosaurEntity.java:1048–1076`, `LushsaurEntity.java:566–568`, `ChorusoatlEffects.java:57–65`.

**How to read the sound tables.** The event column gives the last part of the `sounds.json` key. For example, `bite` in the Chorusoatl table means `sounds.json → mob.chorusoatl.bite`. Each duration is one OGG variant, in file order, in seconds at source pitch, rounded to the nearest millisecond. Thus `0.600, 0.600` means two recordings of equal length. `MC` identifies a reference to a Minecraft event. The subtitle column gives the English meaning, usually omitting the repeated species name. Each row cites the event’s `sounds` and `subtitle` keys through this convention. `archies_jar/assets/ec_ad/sounds.json → mob.chorusoatl.flap_up`, `lang/en_us.json → subtitles.ec_ad.mob.chorusoatl.flap_up`, `work/feel/measure.py:7–30`.

All **173 OGG files are mono Vorbis at 32,000 Hz**. Of these, 171 appear in the sound definitions. The other two are Sculkraptor movement recordings. Length was measured from the final Ogg granule position divided by the rate in the Vorbis identification header. Clip markers below are in animation seconds. An explicitly labelled **tick** is an action or game tick. `work/feel/measure.py:7–30`, `work/feel/measured.txt:142–145`, `AnimationEventTrack.java:52–69,77–111`.

### Lushsaur

| What the player hears | Event and variant lengths in seconds | Subtitle meaning and playback evidence |
|---|---|---|
| An exposed animal grumbles, cries when hurt, and gives a death call. | `idle` 3.816, 1.176, 1.680, 2.088, 0.936 · `hurt` 1.320, 1.320, 1.320 · `death` 2.688 | Grumbles, hurts, dies. Voice volume **1.5**. Buried state suppresses the entity sound call. `LushsaurEntity.java:566–568,585–598`. |
| Headbutt, bite, tail stomp and tail swing each have their own attack recording. | `attack1` 0.528 · `attack2` 0.696 · `attack3` 1.248 · `attack4` 1.320 | All four subtitles say it attacks. All start with the action. Contact follows at ticks **10, 8, 18, 20**, respectively. The third recording is the stomp, the fourth the swing. `ADSoundEvents.java:32–35`, `LushsaurEntity.java:149–196`. |
| A second, deeper impact lands under the stomp. A struck player can then hear ringing. | `stomp_explosion` MC `entity.generic.explode` · `ear_ringing` 6.048 | Stomps, ears ring. Impact at tick **18**, volume **1.25**, pitch **0.6–<1.1**. Dazed starts the ringing for the affected player at **0.5/1** volume/pitch. `LushsaurEntity.java:179–196`, `MobEffectDazed.java:19–27`. |
| It roars before charging. | `roar` 2.064 · `run_attack` 1.056 | Roars, charges. Roar at action tick **10**. Charge sound when the warning phase ends and forward pursuit starts. `LushsaurEntity.java:202–205`, `LushsaurAI.java:60`, `GoalChargeMeleeAttack.java:153–168`. |
| Footfalls bunch up in a run. The tail swing also makes a footfall. | `step` 0.480, 0.648, 0.600, 0.552 | Generic footsteps. Walk **0, 0.5, 1, 1.5**. Run **0, 0.2, 0.3**. Tail swing **1.0**. Grounded only. Volume **1**, adult pitch **0.8–<1.2**, baby **1.1–<1.5**. `LushsaurEffects.java:56–64,71–79,95–103`. |
| It settles, eats, disappears underground, or comes back up. | `rest` 4.056 · `eat` 4.056 · `down` 2.616 · `up` 2.472 | Sleeps, eats, hides, emerges. Rest at clip **0** with a particle. Eat at tick **3** if the target block was consumed. Bury and emerge sound at action start. Burial takes effect at the end. `LushsaurEffects.java:29–36`, `LushsaurClient.java:121–125`, `LushsaurEntity.java:207–220`. |
| Shearing has a familiar tool sound. | `shear` MC `entity.sheep.shear` | Sheared. Volume/pitch **1/1** at shearing. `LushsaurEntity.java:758`, `sounds.json → mob.lushsaur.shear`. |

### Therimoss

| What the player hears | Event and variant lengths in seconds | Subtitle meaning and playback evidence |
|---|---|---|
| Grumble, hurt cry, death call. | `idle` 3.997, 1.267, 2.632, 2.632 · `hurt` 1.267, 1.267 · `death` 2.632 | Grumbles, hurts, dies. Standard entity hooks. `TherimossEntity.java:636–647`. |
| One attack sound introduces a series of swipes. The beak strike and throw have different starts. | `melee` 2.632 · `beak` 3.419 · `throw` 2.562 | Attacks, stomps, throws dirt. All start with the action. Swipe hits **11, 20, 27** ticks. Beak hits at **35**. The block appears at **12** and releases at **34**. `TherimossActions.java:60–71,96–118,128–147`. |
| The thrown block contributes its own takeoff and impact sounds. | `block.throw`, `block.land` both MC `block.gravel.break` | Block thrown, block collides. Both **1/1**. These are projectile calls in addition to the creature’s throw recording. `TherimossProjectileEntity.java:52,95–104`. |
| Walking and running use the same set of footfalls. | `step` 0.356, 0.350, 0.324, 0.302 | Generic footsteps. Walk **0, 0.6**. Run **0, 0.5**. Grounded, volume **1**, adult pitch **0.8–<1.2**, baby **1.1–<1.5**. A jump also requests `step` at tick **10** through the entity voice helper. `TherimossEffects.java:27–28,57–67`, `TherimossActions.java:151–159`. |
| Climbing sounds the same going up and down. A sufficiently long fall ends with a landing sound. | `climb_up` 0.750 · `climb_down` 0.750 · `land` 1.476 | Both climb tracks call **`climb_up` at 0**, so both use the climbs-up subtitle through this path. Landing requires a previous fall and at least **8** air ticks. `TherimossEffects.java:36–39`, `TherimossClient.java:150–151`, `TherimossEntity.java:262–273`. |
| Feeding gets a dedicated sound. | `eat` 5.363 | Eats, at tick **10**. `TherimossActions.java:52–56`. |
| Other supplied fall sounds. | `fall` 0.993 · `land_bigger` 1.454 | Falls, lands. Both are registered. The baby clip contains a bare `fall` effect ID. The confirmed landing call above uses `land`. `ADSoundEvents.java:22–26`, `models/entity/therimoss_baby.astemirmodel → animations[].effects.sound`, `TherimossEntity.java:268–273`. |

### Coralosaur

| What the player hears | Event and variant lengths in seconds | Subtitle meaning and playback evidence |
|---|---|---|
| A buried sleeper sounds different from a surfaced animal. | `sleep` 2.606 · `idle` 4.573, 4.438, 3.625 | Sleeps, snarls. Buried state selects `sleep` as ambient and admits it through the sound gate. Ambient interval parameter **900 ticks**, voice volume **1.5**. `CoralosaurEntity.java:182–184,1048–1051,1067–1080`. |
| A bite sounds before the hit. | `bite` 2.606 | Bites. Sound on action start, hit at tick **20**. `CoralosaurEntity.java:534–541`. |
| A long awakening begins before the seabed breaks. | `wake` 10.424 · `bury` 5.212 | Awakens, buries. Wake clears buried state before playing. Terrain changes at ticks **30** and **80**. The camouflage action sounds at entry and removes the animal at its end. `CoralosaurEntity.java:559–574`. |
| Hurt cry and death call. | `hurt` 1.324, 1.076, 1.074 · `death` 2.606 | Hurts, dies. The buried sound gate still applies. `CoralosaurEntity.java:1048–1051,1071–1076`. |
| The special makes a visible summons. | No separate species step, summon or roar entry | The special emits effects at **0.5417** and **0.625**, recruits marine mobs and attempts to spawn guardians at tick **25**. Its action has no sound call. `CoralosaurEffects.java:67–69`, `CoralosaurEntity.java:543–558`, `sounds.json → mob.coralosaur.*`. |

### Obsidiceratops

| What the player hears | Event and variant lengths in seconds | Subtitle meaning and playback evidence |
|---|---|---|
| Grunts, hurt cries, death call. | `idle` 3.048, 2.808, 2.928, 2.688 · `hurt` 0.648, 0.648, 0.600 · `death` 2.784 | Grunts, hurts, dies. Standard hooks. `ObsidiceratopsEntity.java:530–541`. |
| A warning roar leads into a charge. Both close attacks draw from the same sound set. | `agro` 3.360 · `charge_agro` 0.864 · `attack` 1.680, 1.776 | Roars, charges, attacks. Warning and attack sounds start their actions. Charge sound starts pursuit. Head hit at tick **10**, tail at **20**. `ObsidiceratopsEntity.java:243–266`, `ObsidiceratopsAI.java:41`, `GoalChargeMeleeAttack.java:153–168`. |
| Separate contacts mark the gait. | `step` 0.432, 0.504, 0.432, 0.600 | Generic footsteps. Walk **0.125, 0.5417, 1.125, 2.125**. Run **0.0417, 0.1667, 0.2917, 0.5833**. Charge **0, 0.2, 0.3**. Tail action **0.5, 1.0**. Requires ground contact and excludes the block below identified as `Blocks.field_10164`. Volume **1**, adult pitch **0.8–<1.2**, baby **1.1–<1.5**. `ObsidiceratopsEffects.java:27–33,50–56,64–90,100–111`. |
| Drinking can be short or long. Handling lava and scorching an egg use familiar item sounds. | `drink` 2.880, 7.056 · `feed_lava`, `harvest_lava` MC `entity.cow.milk` · `egg.scorch` MC `item.firecharge.use` | Drinks, fed lava, lava harvested, egg scorches. Both drink actions request the **same** two-variant event. Egg scorch uses **0.5/1.2**. `ObsidiceratopsEntity.java:259–264,373–381`, `ObsidiceratopsEggItem.java:26`. |
| Additional recordings in the registry. | `charge_attack` 1.008 · `eat` 7.176 · `run` 1.008 · `walk` 2.232 | Rams, eats, runs, walks. I found registration for these IDs. The traced eating action and movement graphs use an eating pose and timed footfalls. `ADSoundEvents.java:66–77`, `ObsidiceratopsEntity.java:241–244`, `ObsidiceratopsClient.java:160–165`. |

### Chorusoatl

| What the player hears | Event and variant lengths in seconds | Subtitle meaning and playback evidence |
|---|---|---|
| Grumble, hurt cry, death call. | `idle` 1.536, 1.008, 2.496 · `hurt` 0.335, 0.491, 0.336 · `death_ground` 1.875 | Grumbles, hurts, dies. Voice volume **2**. The death-sound getter always returns `death_ground`, including for an animal with a separate falling-death animation. `ChorusoatlEntity.java:435–455,649–665`. |
| Wing strokes sit over a longer air sound. | `glide` 4.536, 4.440 · `flap_up` 0.600, 0.600 · `flap_down` 0.600, 0.600 | Glides, flaps wings. Glide-only clip starts air at **0** and **2.56**. Powered flight starts glide **and** upstroke at **0**, downstroke at **0.5**. Hover uses the two strokes at **0/0.5**. Volume **2** with entity pitch. `ChorusoatlEffects.java:57–65`, `ChorusoatlClient.java:154–165`, `AnimationEvent.java:315–325`. |
| Heavy and light steps alternate. | `step_light` 0.360, 0.360 · `step_heavy` 0.312, 0.312 | Generic footsteps. Light at **0** with adult-only dust and sound, heavy at **0.36**, light at **0.88**, heavy at **1.36**. Another dust cue at **1.04** has no paired step. Default clip volume **1** and entity pitch. The vanilla step override is empty. `ChorusoatlEffects.java:46–56`, `ChorusoatlEntity.java:723–724`, `AnimationEvent.java:315–325`. |
| Bite and spit give advance notice. A scream can alert the flock. | `bite` 1.512 · `spit` 1.248 · `scream` 5.064 | Attacks, spits, screams. Ground bite sounds at tick **5**, hits **14**. Flying bite sounds **5**, hits **16**. Spit sounds **5**, launches **16**. Scream sounds at start, acts on ticks **23–90**, alerts others at **27**. The separate close hit lands at **22** without a dedicated sound call. `ChorusoatlEntity.java:111–152,177–187`. |
| Additional air-death and movement recordings. | `death_air` 3.500 · `death_air_ground` 1.375 · `death_falling` 2.000 · `land` 0.936 · `stomp` 1.944 · `tame` 2.304, 3.402 · `up` 1.728 | Dies, lands, falls, lands, stomps, purrs, emerges. These are registered. The traced landing track emits a particle at **0.2**. The falling-death code changes state on ground contact. I could not establish a playback call for these seven IDs. `ADSoundEvents.java:48–65`, `ChorusoatlEffects.java:25–36`, `ChorusoatlEntity.java:435–455,659–660`. |

### Sculkraptor

| What the player hears | Event and variant lengths in seconds | Subtitle meaning and playback evidence |
|---|---|---|
| Snarls, hurt cries, death call. | `idle` 1.381, 0.875, 1.848 · `hurt` 0.375, 0.479, 0.367 · `death` 1.785 | Snarls, hurts, dies. Standard hooks. `SculkraptorEntity.java:434–443`. |
| Bite, ranged windup and pack scream sound immediately. | `bite_attack` 1.073 · `ranged_attack` 1.833, 0.625 · `scream` 2.000 | Attacks, shoots, explodes. Bite hits at tick **15**. Shot releases at **30** with a head particle at clip **1.5**. The scream behaviour waits for nearby raptors’ readiness. `SculkraptorEntity.java:157–175`, `SculkraptorEffects.java:23–25`, `SculkraptorSonicBoom.java:51–81`. |
| Footfalls become audible as running takes over. | `step` 0.336, 0.288, 0.336 | Generic footsteps. Walk markers **0.13, 0.54**, run **0.08, 0.33**. **Both** test run weight `> 0.5`. Volume **1**, pitch **0.8–<1.2**. This helper has no age or ground test. Separate `run.ogg` **0.535** and `walk.ogg` **0.782** have no `sounds.json` entry. `SculkraptorEffects.java:21–22,36–43`, `work/feel/measured.txt:144–145`. |
| Sniffing and sensing sound different. | `sniff` 2.979 · `tendril_clicks` MC `entity.warden.tendril_clicks` | Sniffs, tendrils click. Sniff behaviour starts at **5/1**. Vibration callbacks, including the nest alarm, click at volume **1** and entity pitch. `SculkraptorSniffing.java:53–55`, `SculkraptorEntity.java:584–591,640`. |
| The marked target pulses. The nest makes a short collection sound. | `sculk_tracker` 2.064, 2.064 · `nest.egg` MC `entity.chicken.egg` | Tracker resonates, nest harvested. Tracker sounds **at the target**, volume **3**, pitch **0.75–<1**. Its tick test uses remaining duration modulo `80 − amplifier/5` with integer division. Harvest uses volume **1**, pitch `1 + 0.2 × (random − random)`. `MobEffectTracker.java:23–44`, `SculkraptorNestEntity.java:206–212`. |
| A separate projectile recording is supplied. | `sculk_projectile` 0.744 | Spits. Registered. The traced projectile clip starts two attached particle emitters at **0.01**. `ADSoundEvents.java:105`, `SculkraptorEffects.java:23–32`. |

### Sculksaur

| What the player hears | Event and variant lengths in seconds | Subtitle meaning and playback evidence |
|---|---|---|
| Snarl, hurt cry, sustained death sound. | `idle` 1.320, 1.044, 3.528 · `hurt` 0.648, 0.816 · `death` 6.552 | Snarls, hurts, dies. Voice volume **4**, ambient interval parameter **300 ticks**. The death file has a further sound-definition volume multiplier of **4**. `SculksaurEntity.java:206–207,728–741`, `sounds.json → mob.sculksaur.death.sounds[0].volume`. |
| Running bite, standing bite and tail swipe announce the attack. | `charge_bite` 1.392 · `attack` 1.392 · `tail_attack` 2.184 | Bites, attacks, swings tail. All start at action entry. Bites hit at tick **8**, tail at **18**. These calls use the monster helper, volume **1**, pitch **1–<1.25**. `SculksaurEntity.java:265–289`, `AbstractComplexMonster.java:77–80`. |
| The explosion has a long audible windup. The ordinary roar is separate. | `explosion` 7.632 · `roar` 5.568 | Explodes, roars. Explosion starts at **5/1**. Damage wave begins at tick **100**. Roar starts at volume **5**, entity pitch. `SculksaurEntity.java:224–239,291–294`. |
| The entrance is louder than the roar. | `spawn` 5.220 | Spawns. Volume/pitch **15/1** on entry to an **11.04-second** action. The sound ends well before the entrance animation. `SculksaurEntity.java:296–302`, `work/feel/measured.txt:122`. |
| Heavy steps, loose ground and camera shake coincide. | `step` 0.672, 0.528, 0.720, 0.792 | Generic footsteps. Walk **0, 1.0**, run **0, 0.44**. Grounded only, volume **1**, pitch **0.8–<1.2**. Ground material supplies particle appearance. `SculksaurEffects.java:45–50,122–135`. |
| Listening produces a sniff with clicks underneath. | `sniff` 6.960 · `tendril_clicks` MC `entity.warden.tendril_clicks` | Sniffs, tendrils click. Listen starts sniff at **5/1**, adds clicks every **10** ticks from **30 through 100** at **5/1**. The sniff behaviour also calls sniff at **5/1** after starting its associated action. Sense starts clicks at **5/entity pitch**. Anger feedback separately requests the anger level’s sound at **10/entity pitch**. `SculksaurEntity.java:304–313,548`, `SculksaurSniffing.java:36–45`, `ActionBehaviour.java:35–42`. |
| A popped weak point has a wet break sound. | `wart_pop` MC `block.slime_block.break` | Wart pops. Volume **1**, entity pitch, with a toxin drop and item particles. `PopZitMessage.java:74–103`. |

### Archie

| What the player hears | Event suffixes and variant lengths in seconds | Playback |
|---|---|---|
| The companion introduces himself, greets the player, agrees or declines. | `intro` 6.935 · `friend` 2.304 · `accept` 1.632 · `deny` 2.760 | One recording per ID. Intro/friend selected on opening. Follow/decline have voiced replies. Previous dialogue audio is stopped before the next line plays at the listener. Volume/pitch **1/1**. `ArchieDialogScreen.java:64–72,174–186,232–269`, `ArchieSpeechMessage.java:44–49`. |
| He comments on a nearby wild dinosaur. | `_1 / _2` by subject: `lushsaur` 5.280 / 4.920 · `therimoss` 6.696 / 4.944 · `coralosaur` 3.696 / 4.392 · `obsidiceratops` 4.704 / 4.056 · `chorusoatl` 3.984 / 3.480 · `sculk_raptor` 3.552 / 4.320 · `sculksaur` 4.944 / 4.920 | Each pair is two explicit single-recording events. Every **20 ticks**, check a **24-block** expanded box. With a player owner and the speech cooldown clear, the creature-comment roll is **1 in 4**. Pick one of the pair and set cooldown **6,000 ticks**. `ArchieEntity.java:326–337,345–377,573–596`. |
| He also comments on the surroundings. | `aboveground_1/2` 4.440 / 4.008 · `underground_1/2` 6.312 / 5.616 · `dimensions_1/2` 6.168 / 4.800 | Environment roll **1 in 60** on the same check. Biome tags choose the pair. Same **6,000-tick** cooldown. Voice and translated chat go to nearby players in a **32-block expanded box**. Archie’s sound entries omit `subtitle`. `ArchieEntity.java:380–400,533–546,598–599`, `ArchieSpeechMessage.java:91–96`, `sounds.json → mob.archie.*`. |

### Common sound rules

- **Voice and footsteps have separate controls.** The tameable base uses the entity’s volume and voice pitch unless silent. The Sculksaur’s monster helper explicitly randomises ordinary action pitch. A library clip sound defaults to volume **1** and the living entity’s pitch. The three explicit baby footstep ranges above apply only to those contact helpers. `AbstractComplexMob.java:367–374`, `AbstractComplexMonster.java:77–80`, `AnimationEvent.java:315–345`, `LushsaurEffects.java:95–103`, `TherimossEffects.java:57–67`, `ObsidiceratopsEffects.java:100–111`.
- **Idle timing comes from the mob ambient hook.** The two interval overrides found are **900** for Coralosaur and **300** for Sculksaur. They are inputs to Minecraft’s ambient scheduler. The OGG duration does not schedule the next call. The other species supply ambient sound getters. `CoralosaurEntity.java:182–184,1067–1069`, `SculksaurEntity.java:728–734`, `ChorusoatlEntity.java:654–655`, `LushsaurEntity.java:585–586`, `ObsidiceratopsEntity.java:530–531`, `SculkraptorEntity.java:434–435`, `TherimossEntity.java:636–637`.
- **Sound range and camera-shake range are separate.** The mod registers variable-range sound events and supplies no `attenuation_distance` in its sound definitions. The contact helpers pass a position and volume. Distances passed to `ShakeUtil` describe the shake. `ADSoundEvents.java:155–164`, `sounds.json → mob.sculksaur.step, mob.sculksaur.spawn`, `AnimationEvent.java:337–345`, `SculksaurEffects.java:125–134`.
- **A list of files supplies alternatives.** Simultaneous sounds require another call, such as glide plus upstroke. A Java clip event track takes precedence over the embedded track. The embedded Lushsaur rest and baby Therimoss sound labels are bare IDs such as `rest` and `land`. The loader looks up the supplied ID directly. It does not prepend the species event name. `sounds.json → mob.chorusoatl.glide.sounds`, `AnimationEvent.java:43–47,445–464`, `ClipNode.java:34–46`, `models/entity/lushsaur.astemirmodel → animations[rest].effects.sound`, `models/entity/therimoss_baby.astemirmodel → animations[land].effects.sound`.
- **Eggs and equipment borrow familiar sounds.** Egg break/crack/hatch/lay use turtle events, pickup uses item pickup, saddle equip uses horse armour. Ordinary break/crack/hatch use volume **0.7**, lay **0.3**, pitch **0.9–<1.1**. Obsidiceratops’ failed egg break uses **0.8**. Pickup uses volume **0.2** and pitch `1 + 0.2 × (random − random)`. Saddle equip uses **0.5/1**. `sounds.json → mob.dino.egg.*, mob.dino.equip`, `DinoEggBlock.java:109,161–168,175–184`, `ObsidiceratopsEggBlock.java:64–67`, `GoalLayEgg.java:61`, `AbstractComplexMount.java:49–62`.
- **Held gear has its own mix.** Scythe attack **1.389/1.381 s** at **1/1**, spin **0.832 s** at **3/1**. Mace attack borrows sweep at **0.5/1**, spin **1.632 s** at **3/1**. Claws **1.320 s** at **1/1**. Horn **3.117 s** at **1/1**. Sculksaur armour explosion **3.239 s** at **3/1**. Chorusoatl armour calls the Enderman teleport event at both departure and arrival, **1/1**. Armour equip maps Chorusoatl, Lushsaur and Obsidiceratops to chain, the other three sets to leather. `sounds.json → item.*`, `work/feel/measured.txt:1–14`, `ChorusScytheItem.java:248–269`, `LushsaurMaceItem.java:110,183–187`, `TherimossClawsItem.java:78–82`, `ScorchingHornItem.java:58–63`, `SculksaurArmorItem.java:142–146`, `ChorusoatlArmorItem.java:96–98`.

## B. Feedback on hits and states

A successful hit flashes red. The death sequence can then play in its normal colours. All seven dinosaur renderers and Archie request the **hurt-only** living overlay. The library tests the hurt timer `> 0` and supplies zero white-flash progress. Its OptiFine bridge explicitly sets red RGBA **(1, 0, 0, 0.6)** for the hurt overlay. That alpha is specific to the bridge. `OverlayComponent.java:9–11`, `AstemirEntityRenderer.java:73–78`, `OptifineOverlayBridge.java:21–31`, `LushsaurClient.java:225`, `TherimossClient.java:282`, `CoralosaurClient.java:200`, `ObsidiceratopsClient.java:232`, `ChorusoatlClient.java:188`, `SculkraptorClient.java:134`, `SculksaurClient.java:201`, `ArchieClient.java:105`.

**How far a hit pushes.** These are strengths, not distances travelled. The ordinary hit reads attack knockback, applies the server enchantment calculation, multiplies by the move factor, then calls the target’s knockback method on a successful hit. The table gives default strength before target resistance or additional effects. `ServerConfig.java:219–238,263–269`, `EntityUtils.java:112–133,141–160`.

| Attacker | Default attack knockback × move factor | Evidence |
|---|---|---|
| Lushsaur | Base **1**. Headbutt **×0.2**, bite **×0.1**, tail swing and stomp **×1**. | `LushsaurEntity.java:108,149–196` |
| Therimoss | Base **0.5**. Each swipe **×0.8 = 0.4**. Beak **×2 = 1**. | `TherimossEntity.java:102`, `TherimossActions.java:96–108` |
| Obsidiceratops | Base **1.5**. Head **×0.2 = 0.3**, tail **×0.8 = 1.2**. | `ObsidiceratopsEntity.java:89,243–256` |
| Coralosaur | Base **1.5**. Forward bite **×1 = 1.5**. Bite radius **2** for baby, **4** for adult. | `CoralosaurEntity.java:136,534–541` |
| Chorusoatl | Base **0**. Bite **×0.2**, close hit and flying bite **×0.4**. Scream separately passes **0.05** baby or **0.15** adult, over **6/15** blocks. | `ChorusoatlEntity.java:79,111–117,133–145,180–186` |
| Sculkraptor | Base **0**, bite **×0.1**. Sonic push separately scales direction by **2.5 horizontal, 0.5 vertical**, each multiplied by `1 − resistance`. It also applies Dazed for **60 ticks** on damage. | `SculkraptorEntity.java:97,169–175`, `SculkraptorSonicBoom.java:98–111` |
| Sculksaur | Base **1.5**. Both bites **×0.1 = 0.15**, tail **×1 = 1.5**. Explosion uses the separate **2.5 horizontal / 0.5 vertical** resistance-adjusted push. | `SculksaurEntity.java:130,249–257,265–289` |
| Archie | Base **0.5**, attack **×0.1 = 0.05**. | `ArchieEntity.java:103,264` |

| State | What the player sees or hears | Evidence |
|---|---|---|
| Dazed | Green face with yellow motes. **18×18**, **52** distinct RGBA values. Ear ringing accompanies application to a player. The supporting vanilla effects have their particle and icon flags off. | `textures/mob_effect/dazed.png`, `work/feel/measured.txt:333`, `MobEffectDazed.java:19–28`, `lang/en_us.json → effect.ec_ad.dazed` |
| Tracked | Small teal sculk-like mark. **18×18**, **36** colours. The victim emits a repeating sound/game event and a client particle. | `textures/mob_effect/tracked.png`, `work/feel/measured.txt:336`, `MobEffectTracker.java:23–44`, `lang/en_us.json → effect.ec_ad.tracked` |
| Fall Negation | Blue-topped bucket icon. **18×18**, **13** colours. | `textures/mob_effect/fall_negation.png`, `work/feel/measured.txt:334`, `ADMobEffects.java:10–11`, `lang/en_us.json → effect.ec_ad.fall_negation` |
| Hunger Reduction | Brown food icon over a pale starburst. **18×18**, **8** colours. | `textures/mob_effect/hunger_reduction.png`, `work/feel/measured.txt:335`, `ADMobEffects.java:12–13`, `lang/en_us.json → effect.ec_ad.hunger_reduction` |
| Boss health | Sculksaur shows a named Minecraft boss bar to tracking players when `is_boss` is enabled, as it is by default. Fill is current health divided by maximum health. Renaming updates the label. The constructor specifies colour `field_5783`, overlay `field_5795` and `method_5406(true)`. | `SculksaurEntity.java:130,153–154,419–425,579–580,594,623–628` |
| Boss weak point | A wart group disappears, a wet pop plays, particles appear and **1–2** toxin items drop. Each of **6** intact groups subtracts **3/20** from incoming damage. With all groups intact, the multiplier is **0.1**. | `PopZitMessage.java:74–103`, `SculksaurEntity.java:468–478` |

| Screen feedback | Where and when it appears | Evidence |
|---|---|---|
| Danger and companion messages | Coralosaur dragging the player down sends a **bold action-bar** burial warning. A nearby Archie spawn sends **yellow chat**. Archie speaks when he needs cover. A tame animal’s death can send its death message to its owner. | `CoralosaurEntity.java:491–503`, `ArchieHandler.java:92–103`, `ArchieEntity.java:434–444,533–546`, `AbstractComplexMob.java:354–364`, `lang/en_us.json → message.ec_ad.status.buried, message.ec_ad.archie.*` |
| Armour feedback | Action bar reports an incomplete set, no active power, a water requirement, or cooldown percentage. Errors use dark red. Cooldown uses aqua around a dark-red number. Sculksaur charge draws brackets, **25** filled/unfilled strokes and a rounded percentage. | `UseArmorAbilityMessage.java:86,101`, `ADArmorItem.java:150`, `CoralosaurArmorItem.java:63,80`, `SculksaurArmorItem.java:173–185`, `lang/en_us.json → message.ec_ad.armor.*` |
| Collection and travel | A failed totem placement names the missing species mastery in the action bar. Pet recall sends system text for success, missing/dead pet, or unavailable dimension. The latter two translations contain `%s`, while the failure calls supply no substitution argument. The book’s configuration tab closes the book and posts a configuration-file hint. | `TotemItem.java:30–41`, `TeleportPetMessage.java:72,97–102`, `CategoryTabs.java:53–60`, `lang/en_us.json → message.ec_ad.totem.cant_place, message.ec_ad.pet_*, ec_ad.config.book` |
| Equipment conflict | A two-handed main-hand item draws a **16×16** lock over the offhand inventory slot. | `AbstractContainerScreenMixin.java:21–34,39–51`, `textures/gui/locked_slot.png` |

**Mount controls.** Primary defaults to left mouse, special to right mouse, armour ability to **I**. The two attack bindings are active while riding a `Mount` and check the passenger cooldown before sending the command. The book renders the **bound key** beside the move description. `ADKeyMappings.java:23–49,52–63`, `MountControlMessage.java:42–46`, `XmlReader.java:164–165,195`, `lang/en_us.json → ec_ad.mount_primary_attack, ec_ad.mount_special_attack, ec_ad.armor`.

| Mount | Primary / special as shown to the rider | Evidence |
|---|---|---|
| Lushsaur | Terrain-breaking headbutt / tail swing. | `guidebook/en_us.xml:147–154`, `LushsaurEntity.java:431–438` |
| Therimoss | Triple swipe / throw dirt. The page also explains jumping and climbing. | `guidebook/en_us.xml:265–277`, `TherimossEntity.java:312–320` |
| Coralosaur | Wide forward bite / command nearby sea life. | `guidebook/en_us.xml:401–406`, `CoralosaurEntity.java:925–933` |
| Obsidiceratops | Headbutt / tail whip. | `guidebook/en_us.xml:530–535`, `ObsidiceratopsEntity.java:349–353` |
| Chorusoatl | Bite / ranged spit. Primary switches to the flying attack in the air. The page shows the jump binding for takeoff and landing. | `guidebook/en_us.xml:724–732`, `ChorusoatlEntity.java:329–342` |

## C. Interface

### Screens and slots

| Screen | What the player sees | Dimensions, layout and behaviour |
|---|---|---|
| Dino inventory | Mount preview above a saddle and the player’s inventory. The preview turns with the pointer. | Centred **176×188**. Preview at **(88,57)**, scale **6**. Saddle at **(80,70)**. Player inventory is **3×9** from **(8,106)** with **18** spacing. Hotbar at **y164**. Preview yaw uses `atan(dx/40)` and pitch uses `−0.35 × atan(dy/40)`. `DinoScreen.java:35–72`, `DinoMenu.java:33–46`. |
| Therimoss inventory | Saddle and claw equipment side by side. | **176×188**. Slots **(71,70)** and **(89,70)**, same player grid. The claw slot checks item type, occupancy and mount eligibility. Preview uses the shared helper, but this screen’s render method never updates its `xMouse/yMouse` fields. `TherimossScreen.java:21–22,28–54`, `TherimossMenu.java:19–40`. |
| Coralosaur inventory | The animal sits between two banks of chest slots. Each chest has its own Open button. | **176×188**. Saddle **(80,70)**. Eight chest slots at **x44/116**, **y16/34/52/70**. Eight **36×18** buttons beside them. Saddle state changes the slot artwork. A button enables when saddled and that chest exists. Preview follows the mouse. `CoralosaurMenu.java:19–40`, `CoralosaurScreen.java:37–45,50–87,101–133`, `lang/en_us.json → gui.ec_ad.coralosaur.open_button`. |
| Archie dialogue | Live Archie portrait, bold name, wrapped speech, then response buttons. | Centred **256×256** background. Portrait box **(5,20)–(73,130)** relative to the art, scale **45**. Relative to the container origin, title **(75,−40)**, colour `#404040`. Speech **(48,−20)**, wrap **160**, line step **9**, colour `#101010`, standard screen font, no shadow. Intro offers **4** buttons **230×25**. Friend offers **3** at **230×35**. Species menu has **6** at **110×25** plus a full-width Sculksaur button. Replies can close the screen, post speech, follow, stop, trade or open the species menu. `ArchieDialogScreen.java:39–48,64–72,108–144,174–236,275–304`, `lang/en_us.json → gui.ec_ad.archie.*`. |
| Scorching Horn pet list | Searchable name-and-location cards. A selected card turns blue and enables Teleport. | Centred **256×172**. Search at **(18,20)**, **220×14**, limit **30** characters. List at **(18,40)**, **220×96**, row height **28**, content width **196**. Buttons at **(18,143)** and **(132,143)**, both **106×20**. Search matches lowercase name or dimension and resets selection and scroll. Teleport sends the selected pet and closes the screen. The horn gathers loaded owned entities across server levels when **10 of 70** use ticks remain. `ScorchingHornScreen.java:32–100,103–126,148–157,175–221`, `ScorchingHornItem.java:40–54,67–69`. |
| Guidebook | A centred two-page spread, side tabs, bottom bookmarks and page arrows. Small windows shrink the entire spread and its hitboxes together. | Logical **576×320**, base scale **0.75**, thus **432×240** before extra fit-to-window scaling. Arrows **32×30** at **(64,280)** and **(480,280)**. Top-level tabs open a chapter, subtabs open a spread. Bottom bookmarks open credits, configuration guidance and stamps. Book and pet list both allow the world to keep running. `GuidebookScreen.java:17–24,39–72,97–99`, `Viewport2D.java:24–49`, `NavigationArrows.java:21–44`, `CategoryTabs.java:39–73,81–112`, `ScorchingHornScreen.java:125–127`. |

The pet list uses the screen font. Its title is `#3F3F3F`, list interior `#141414`, outer border `#373737`. Normal cards use `#1C1C1C` with name/location `#CCCCCC/#666666`. Hover uses `#282828`, border `#4A4A4A`, text `#FFFFFF/#AAAAAA`. Selected uses `#243447`, border `#4F80B0`, text `#FFFFFF/#88B8E6`. The card shows dimension and integer XYZ below the name. These colours switch with state. `ScorchingHornScreen.java:103–115,175–215`.

### Guidebook pages and motion

The English book has **23 spreads**. Introduction has **2**, each of the six tameable species has **3**, Sculksaur has **2**, credits has **1**. The stamp spread is built separately. The loader tries `guidebook/<client-language>.xml`, then `guidebook/en_us.xml`. XML order is reading order. A category supplies `id` and optional `no-markers`. A page supplies `src`. Category background, marker sheets and page images resolve beneath `textures/gui/guidebook/categories/<id>/`. `guidebook/en_us.xml:1–55,187–188,335–336,455–456,585–586,667–668,782–783,811,877–912`, `GuidebookData.java:19–39,43–96`, `RootContainer.java:38–45`, `CategoryTabs.java:35–37`.

A spread combines illustration and editable text. A typical first spread puts diet, biome, drop and habitat on the left and behaviour callouts on the right. XML positions `label`, `image`, `container` and `recipe` elements. An image can fill the whole spread while its clickable container covers only the pictured subject. `popup` selects enlarged art and `popup-content` adds children. Labels support wrapping, alignment, scale, styled spans, links and live key names. The book uses Minecraft’s font. Default label colour is `#3F3F3F`, shadow off. English articles commonly use dark brown `#573D19` and lighter `#947546`. Hovered links blend **45%** toward `#00E7FF`. `guidebook/en_us.xml:54–76,145–154,837–843,878–890`, `ElementFactories.java:58–75,118–153,156–177`, `XmlReader.java:164–195,251–259`, `UIContext.java:337–340`, `TextLabel.java:94–101,196–213,245–249`.

Recipe popups query crafting recipes by result. They draw a **3×3** input grid on **17-pixel** spacing, an output and item tooltips. An ingredient with alternatives changes its displayed stack every **20 ticks**. Stamps instead read advancement completion. The six tameable species have **spot, kill, tame, master**. Sculksaur has **spot, kill, master**. Each stamp is **36×35**, with **38-pixel** horizontal spacing, locked/unlocked art and the advancement description on hover. `RecipeViewer.java:29–44,52–78,84–121`, `BadgesPage.java:30–51,62–83,88–110`.

| Motion the player sees | Full transition from rest | Evidence |
|---|---|---|
| Book rises and scales into place | Starts **1.5 book heights** below centre. Position step **0.15**, **7 ticks**. Scale **0→1**, step **0.12**, **9 ticks**. Both use Back Out, overshoot parameter **1.2**. | `RootContainer.java:50–70` |
| Popup comes forward and dims the page | Starts **0.8 book heights** below. Same **7/9 ticks**, Back Out on open, Back In on close. Alpha follows clamped scale. Black background reaches alpha **117/255**. Popup receives clicks first. Escape or the inventory key closes it. | `PopupManager.java:23–55,61–98`, `GuidebookScreen.java:80–94` |
| Arrows and bottom bookmarks slide into view | Slide and crop by their own height, step **0.3**, **4 ticks**, Sine Out. | `AppearAnimation.java:45–51,64–72`, `NavigationArrows.java:21–36`, `CategoryTabs.java:39–68` |
| Side tabs ease outward on hover | Exposed strip **48**. Chapter tabs travel **12.8** right, page tabs **8** left. Hover step **0.3**, **4 ticks**, Sine Out. Side appearance step **0.1**, **10 ticks**, Sine Out. | `CategoryTabs.java:85–91,104–112`, `HoverAnimation.java:37–39,51–74`, `AppearAnimation.java:76–105` |
| Illustration grows under the pointer | XML `hover-animation="scale"` grows to **1.05×** about centre. Step **0.1**, **10 ticks**, Smooth Step. | `guidebook/en_us.xml:55–58`, `HoverAnimation.java:77–99` |
| Bottom bookmark swings when clicked | Damped swing, **10°** maximum angle, **3** cycles, pivot **50% across / 15% down**. Step **0.1**, **10 ticks**, Sine Out. The library also defines a parameterised sine squish. | `CategoryTabs.java:39–68`, `ClickAnimation.java:37–39,52–73` |
| One page curls over. Long jumps flick through faster. | Single turn **12 ticks**, step **0.09**, Quad In-Out. Multi-turn start **5 ticks** at **0.22**, Quad In. Middle **2 ticks** at **0.62**, linear. Final **7 ticks** at **0.16**, Quad Out, subject to the single-step branch. With more than **3** spreads remaining it can advance **2** at a time. Stamp overlay turn **7 ticks**, Quad Out. | `AnimatedBookFlipper.java:47–64,75–116,127–142,154–160` |
| The turning sheet bends and makes a page sound | Source and destination buffers feed a **32-slice** curl. Lift parameter **18** normal, **26** fast. Turn sound volume **0.85**, pitch `0.95 + 1.2 × flipStep + random[0,0.15)`, cooldown **2 ticks**. | `AnimatedBookFlipper.java:33–34,108–124`, `PageCurlMesh.java:19–37,47–55` |

The tick counts above come from the tween implementation. It adds the stated step **once per tick**, snaps at **0.99999**, and interpolates between previous and current progress for rendering. A value such as **0.3** is a progress increment, not a duration in seconds. `TweenFloat.java:24–45,49–59`, `GuidebookScreen.java:70–73`.

### GUI texture measurements

Counts below are distinct **decoded RGBA tuples**, including transparent pixels. Dimensions describe the PNG canvas. A button can occupy a small rectangle within a full-spread transparent sheet. `work/feel/measure.py:31–35`, `BadgesPage.java:62–69`, `CategoryTabs.java:85–89`.

| GUI PNGs | Canvas | Colours in listed order | Measurement |
|---|---:|---|---|
| `back`, `locked_slot` | 16×16 | 10, 23 | `work/feel/measured.txt:147,243` |
| `coralo`, `dino`, `scorching_horn`, `talk`, `therimoss` | 256×256 | 10, 8, 5, 10, 8 | `work/feel/measured.txt:148–149,244–246` |
| Book background, arrows off/on, common markers off/on | 576×320 | 30 · 11/10 · 133/128 | `work/feel/measured.txt:150–152,240–241` |
| Badges background, info, stamps off/on | 576×320 | 16, 638, 18/102 | `work/feel/measured.txt:153–156` |
| Recipe viewer | 128×64 | 9 | `work/feel/measured.txt:242` |

Every category PNG below is **576×320**. Columns correspond to `background.png`, `infos/N.png`, `images/N.png`, `markers/off.png` and `on.png`, and `popups/N.png`. Numbered files are in ascending order. `work/feel/measured.txt:157–239`.

| Chapter | Background | Info | Images | Markers off/on | Popups | Measurement |
|---|---:|---|---|---|---|---|
| Introduction | 16 | 170, 86 | — | — | — | `work/feel/measured.txt:183–185` |
| Lushsaur | 37 | 83, 85, 15 | 217, 34 | 8/9 | 313, 872, 105, 114 | `work/feel/measured.txt:186–197` |
| Therimoss | 27 | 61, 52, 22 | 212, 86 | 10/9 | 575, 864, 88, 122 | `work/feel/measured.txt:228–239` |
| Coralosaur | 53 | 64, 59, 31 | 54, 86 | 8/8 | 179, 2773, 194, 211 | `work/feel/measured.txt:169–180` |
| Obsidiceratops | 41 | 59, 108, 14 | 271, 70 | 8/9 | 133, 1011, 131, 174 | `work/feel/measured.txt:198–209` |
| Sculkraptor | 37 | 69, 410, 25 | 63 | 8/8 | 434 | `work/feel/measured.txt:210–217` |
| Chorusoatl | 27 | 78, 88, 21 | 140, 43 | 8/8 | 118, 465, 94, 148 | `work/feel/measured.txt:157–168` |
| Sculksaur | 37 | 68, 21 | 141, 32 | 8/8 | 105, 38, 128 | `work/feel/measured.txt:218–227` |
| Credits | 16 | 18 | — | — | — | `work/feel/measured.txt:181–182` |

## D. Items and blocks

### Inventory sprites

The loose item sprites directly under `textures/item/` are **16×16**. The numbers below are distinct RGBA counts per PNG, using the same method as the GUI audit. Two larger loose model sheets sit in `textures/item/model/`. `work/feel/measure.py:31–35`, `work/feel/measured.txt:247–312`.

| Species | Helmet / chestplate / leggings / boots | Placeable egg / spawn egg | Measurement |
|---|---|---|---|
| Chorusoatl | 16 / 17 / 13 / 15 | 14 / 12 | `work/feel/measured.txt:252–257` |
| Coralosaur | 25 / 20 / 18 / 18 | — / 25 | `work/feel/measured.txt:260–264` |
| Lushsaur | 16 / 17 / 20 / 11 | 15 / 14 | `work/feel/measured.txt:268–273` |
| Obsidiceratops | 14 / 25 / 13 / 13 | 13 / 14 | `work/feel/measured.txt:278–283` |
| Sculkraptor | — | 13 / 12 | `work/feel/measured.txt:294–295` |
| Sculksaur | 13 / 16 / 7 / 10 | — / 13 | `work/feel/measured.txt:296–300` |
| Therimoss | 17 / 17 / 15 / 13 | 13 / 15. The additional `therimoss_leggins.png` also has 15. | `work/feel/measured.txt:306–312` |

| Other item sprites | Colours in listed order | Measurement |
|---|---|---|
| Amber, amber chain, amber lamp, chorus fossil, chorus scythe | 16, 5, 15, 14, 19 | `work/feel/measured.txt:247–251` |
| Coral rib, coral stew, guidebook, lush core, lush mace | 8, 28, 22, 16, 16 | `work/feel/measured.txt:258–259,265–267` |
| Mossy claw, obsidian horn, ooze-tipped arrow, raptor talon | 8, 7, 13, 9 | `work/feel/measured.txt:276–277,284–285` |
| Rib bow, pulling 0/1/2, standby | 28, 33, 33, 32, 28 | `work/feel/measured.txt:286–290` |
| Scorching horn, sculk bow, sculk toxin | 20, 14, 8 | `work/feel/measured.txt:291–293` |
| Copper, diamond, gold, iron, netherite claw icons | 25 each | `work/feel/measured.txt:301–305` |
| Loose model sheets | Chorus scythe **128×128**, 24. Lushsaur mace **64×32**, 13. | `work/feel/measured.txt:274–275` |

### What animates in the hand

The item and the player can have different clips for the same move. In the table, *first* and *third* identify the view. Player clip lengths come from `animations/player/attachable/<item>.astemiranim → [name].length`. Held-model clips come from `models/attachable/<item>.astemirmodel → animations[].name`. `AstemirModelLoader.java:91–119`, `ChorusScytheAttachable.java:42–66`, `ChorusScytheAnimations.java:28–45`.

| Held item | Held-model clips | Player motion and material |
|---|---|---|
| Chorus scythe | First `hold`, `attack_1`, `attack_2`, `spin`. Third `hold`. | Player attacks **1.25/1.2917 s**, spin **1.875 s**. Sheet **128×128**, **24** colours. `ChorusScytheAttachable.java:42–66`, `chorus_scythe.astemiranim → [name].length`, `models/attachable/chorus_scythe.astemirmodel → chorus_scythe.png`. |
| Lushsaur mace | First `hold`, `attack`, `spin`. Third `hold`. | Player attack **1 s**, spin **2.75 s**. Sheet **64×32**, **13** colours. `LushsaurMaceAttachable.java:40–57`, `lushsaur_mace.astemiranim → [name].length`, `models/attachable/lushsaur_mace.astemirmodel → main.png`. |
| Rib bow | First `hold`, `charge`, `release`. Third `hold`, `charge`. | Player charge **0.72 s**, release **0.2917 s**. Sheet **128×128**, **45** colours. `RibBowAttachable.java:41–48,64–70`, `rib_bow.astemiranim → [name].length`, `models/attachable/rib_bow.astemirmodel → rib_bow.png`. |
| Sculk bow | First `hold`, `charge`, `release`. Third `hold`, `charge`. Asset also contains `third_person_release`. | Player charge **0.72 s**, release **0.2917 s**. Main sheet **48×32**, **25** colours. Embedded `_mer.tga` is **48×32**, **1** colour. The render setup binds only the main sheet. `SculkBowAttachable.java:42–49,65–80`, `sculk_bow.astemiranim → [name].length`, `models/attachable/sculk_bow.astemirmodel → animations, sculk_bow.png, sculk_bow_mer.tga`. |
| Scorching horn | First and third each have `hold` and `use`. | Player blow **3.5 s**. Main and glow sheets **64×64**, **18/10** colours. Glow uses a two-sided eyes layer and unlit bloom. Ring visibility checks use time `>10`. `ScorchingHornAttachable.java:47–53,73–79,89–98`, `scorching_horn.astemiranim → [name].length`, `models/attachable/scorching_horn.astemirmodel → main.png, glow.png`. |
| Therimoss claws | First `hold`, `attack`. Third `hold`. | Player attack **1.25 s**, wall slide **1 s**. Five **32×32** sheets. Copper/diamond/gold/iron/netherite have **21/22/21/21/21** colours. `TheriClawsAttachable.java:51–68`, `therimoss_claws.astemiranim → [name].length`, `models/attachable/therimoss_claws.astemirmodel → theri_claw_*.png`. |

### Blocks, eggs and nests

| What the player sees | State and material measurements | Evidence |
|---|---|---|
| Amber masonry and chain | **16×16** sheets. Bricks **11**, cracked bricks **11**, carved amber **13**, polished amber **12**, raw amber block **9**, ore **15**, chain **6**. Ore emits light **10**. Brick and polished families include stairs, slab and wall variants. Chain rotates by axis. | `work/feel/measured.txt:313–327`, `ADBlocks.java:83–120,126–163`, `blockstates/amber_chain.json → variants`, `blockstates/amber_brick_wall.json → multipart`, `blockstates/polished_amber_stairs.json → variants` |
| Lamp rests on a surface or hangs from above | Standing/hanging models selected by `hanging`. Waterlogging retains that choice. Lantern sheet **32×256**, **17** colours. **8** frames, **3 ticks** each, interpolated. Emits world light **15**. | `blockstates/amber_lamp.json → variants`, `textures/block/amber_lantern.png.mcmeta → animation`, `work/feel/measured.txt:315`, `AmberLampBlock.java:13–23`, `ADBlocks.java:167–174` |
| A carved totem faces the player’s chosen direction and shines on use | Seven **64×64** sheets. Lush **14**, burning **13**, tropic **14**, soaring **12**, tidal **12**, echo **13**, fearful **12** colours. Same species model across powered/waterlogged states. North/east/south/west rotate **0/90/180/270°**. Collision occupies **(3,0,3)–(13,16,13)** in block-model units. Tagged fuel powers it. World light changes **0→5**. Placement adds particles. Ordinary use plays the species sound at **1/1** and emits shine. | `work/feel/measured.txt:317–332`, `blockstates/lush_totem.json → variants`, `TotemBlock.java:80–86,110–137,165–191`, `ADBlocks.java:36–79` |
| An egg acquires a more cracked shell | Five species use block-entity models. `hatch=0…4` selects a numbered shell layer. A successful growth tick advances the stage and cracks audibly. The next success at stage **4** hatches it. Wax holds the current stage. An axe clears wax. | `DinoEggBlock.java:65–91,119–147,175–189`, `DinoEggClient.java:25–75`, `blockstates/lushsaur_egg.json → variants[""]` |
| Obsidiceratops egg glows through its shell | Each numbered shell layer uses render light **10**. A separate emissive sheet uses light **15** and the unlit bloom pass. These are renderer settings, distinct from a totem’s emitted world light. | `DinoEggClient.java:39–54`, `TotemBlock.java:132–137` |
| A Sculkraptor nest loses its visible eggs when harvested | It is a placed **entity** with a synced `HAS_EGG` flag. Empty state selects `remove_eggs` and lowers collision height to **0.5**. Successful unguarded harvest drops an egg and clears the flag. The Coralosaur nest is a separate world structure. | `SculkraptorNestClient.java:24–40`, `SculkraptorNestEntity.java:99–118,206–222`, `worldgen/structure/coralosaur_nest.json → setups` |

The loose block egg PNG is the first count in each row below. Stage counts are direct measurements of the numbered embedded material images, ordered by **stage name**, including when file storage order differs. `work/feel/model.py:5–18`, `DinoEggClient.java:39–45,65–75`.

| Egg | Sheet size | Loose PNG colours | Embedded shell colours, stages 0 through 4 | Source |
|---|---:|---:|---|---|
| Chorusoatl | 32×32 | 14 | 14, 16, 16, 16, 16 | `textures/block/chorusoatl_egg.png`, `models/block/chorusoatl_egg.astemirmodel → chorusoatl_egg_0…4.png` |
| Lushsaur | 64×64 | 13 | 13, 16, 16, 16, 16 | `textures/block/lushsaur_egg.png`, `models/block/lushsaur_egg.astemirmodel → lushsaur_egg_0…4.png` |
| Obsidiceratops | 32×32 | 12 | 12, 13, 13, 15, 15. Emissive sheet **6**. | `textures/block/obsidiceratops_egg.png`, `models/block/obsidiceratops_egg.astemirmodel → obsidiceratops_egg_0…4.png, emissive.png` |
| Sculkraptor | 16×16 | 16 | 16, 16, 16, 17, 17 | `textures/block/sculkraptor_egg.png`, `models/block/sculkraptor_egg.astemirmodel → sculkraptor_egg_0…4.png` |
| Therimoss | 32×32 | 13 | 13, 14, 15, 16, 16. Asset includes a `hatch` clip and the block entity defines a **0.5-second** hatch action. | `textures/block/therimoss_egg.png`, `models/block/therimoss_egg.astemirmodel → therimoss_egg_0…4.png, animations[hatch]`, `BlockEntityTherimossEgg.java:17–31` |

## E. World presentation

| Creature | What gives it away | Warning, young and death presentation |
|---|---|---|
| **Lushsaur** | The underground template places it already buried in Lush Caves. The adult-only template has weight **9**, adult-with-young **1**. Both animals in the latter template start buried. The book also names Dripstone Caves, while the shipped structure biome tag contains Lush Caves alone. | Buried entity sounds are suppressed. Emergence throws ground effects at **0.33** and **1.45 s**. A charge faces the target, stops to warn for **46 ticks**, then runs. Roar effects start at **0.58/0.625 s**. Adult stomp raises ground material. The baby uses a weaker shake. Death holds the last frame, with adult ground shake at **1 s** and removal at **60 ticks**. `worldgen/structure/lushsaur.json → biomes, setups[0].structure_locations`, `spawns_lushsaurs.json → values`, `structure/lushsaur{,_kid}.nbt → entities[].nbt.{Age,State}`, `LushsaurState.java:3–12`, `guidebook/en_us.xml:60–70`, `LushsaurEntity.java:213–220,443–451,566–568`, `LushsaurAI.java:60`, `LushsaurEffects.java:29–54,66–68`. |
| **Therimoss** | An adult is placed in a land-surface template in the jungle biome tag. Its idle track adds flies at clip **0**. | Swipes show effects at **0.5, 0.875, 1.1667 s**. Beak waits until tick **35** to hit, with ground particles and shake at **1.7917 s**. A throw visibly holds the projectile from tick **12** until **34**. Baby steps are higher and skip adult shake. Death action **2.38 s**, adult ground impact **1.85 s**, removal **80 ticks**. `worldgen/structure/therimoss.json → biomes, setups[0].placement`, `spawns_therimoss.json → values`, `structure/therimoss.nbt → entities[].nbt`, `TherimossEffects.java:25–34,45–67`, `TherimossActions.java:72,96–118,128–147`, `TherimossEntity.java:298–306`. |
| **Coralosaur** | Bubbles rise from sand before the animal emerges. The warm-ocean nest uses sunken placement, depth parameter **−42**, forced water and a buried animal. The sleep track starts head and body bubble emitters at **0**, and the animal can audibly sleep. | Successful stew taming at the buried head starts wake. Damaging the buried animal can queue wake then special. Wake lasts **15 s**, with staged terrain breaks at ticks **30/80**. The bite gives **20 ticks** from sound to hit. Baby bite radius halves. Death action **3 s**, water effect at **0**, removal **60 ticks**. `worldgen/structure/coralosaur_nest.json → biomes, setups[0]`, `structure/coralosaur_nest.nbt → entities[].nbt.State`, `CoralosaurState.java:3–12`, `CoralosaurEffects.java:38–54,72–73`, `coralosaurus_sleep_head.particle.json → particle_effect.description.basic_render_parameters.texture`, `CoralosaurEntity.java:201–217,534–541,559–569,937–945,991–994,1067–1069`. |
| **Obsidiceratops** | An idle adult is placed in a Nether template. The biome tag includes **Crimson Forest and Soul Sand Valley**. Archie points the player toward extreme heat. | The charge warning lasts **81 ticks**. Jaw effect at **0.5833 s**, pawing and nose steam at **2.0417/2.5417 s**. Close attacks hit after **10/20 ticks**. Young use higher footsteps and skip adult step shake. Death action **1.5 s**, adult ground shake **1 s**, removal **60 ticks**. `worldgen/structure/obsidiceratops.json → biomes, setups[0].placement`, `spawns_obsidiceratopses.json → values`, `structure/obsidiceratops.nbt → entities[].nbt`, `lang/en_us.json → gui.ec_ad.archie.on_obsidiceratops`, `ObsidiceratopsAI.java:41`, `ObsidiceratopsEffects.java:38–45,57–62,100–111`, `ObsidiceratopsEntity.java:241–256,358–364`. |
| **Chorusoatl** | Look up on the outer End islands. Natural spawn entry weight **2**, group **3–5**. Tags include barrens, highlands, midlands and small End islands. Spawn setup rolls **0.35** for baby and **0.75** for the up action. | Adult scream starts with an effect at **0**, shake at **0.9 s**, layered effects at **1.16 s**. Its first gameplay pulse is tick **23**. Baby scream has shorter reach and weaker strength. A grounded death plays its ground action. An airborne animal falls, stops on ground contact and plays its landing-death action. The grounded death counter advances to at least **200** and removal occurs at **260**. `ADEntityTypes.java:68–77`, `spawns_chorusoatls.json → values`, `ChorusoatlEntity.java:111–129,203–204,258–267,435–467`, `ChorusoatlEffects.java:35–45`. |
| **Sculkraptor** | Look in the Deep Dark. The natural spawn entry is weight **10**, min/max **1/1**. A pack nest forms later. Every **80 ticks**, a wild raptor checks for at least **3 other raptors** within its **32-block** search and for an existing nest. An approaching player within **4 blocks** can trip the nest, and the responding raptor clicks. | Bite gives **15 ticks**, ranged shot **30**. Pack scream checks readiness, stares at the target, then draws a line of sonic particles and pushes it. The step helper has the same pitch formula for both ages. Death holds the last frame of a **1.88-second** action and removes at **38 ticks**. `ADEntityTypes.java:79–88`, `spawns_sculkraptors.json → values`, `SculkraptorEntity.java:157–179,333–345,369–375,584–591`, `SculkraptorNestEntity.java:156–169,194–196`, `SculkraptorSonicBoom.java:51–81,84–111`, `SculkraptorEffects.java:36–43`. |
| **Sculksaur** | The book directs the player to an Ancient City and a Warden. The spawn code checks the Warden, elapsed time, world cooldown and suitable ground. With default settings its UUID-seeded threshold is **600–1,800 ticks** and cooldown **18,000 ticks**. The entrance sounds immediately, shakes at **0.1 s**, then disturbs the ground in stages through **10.36 s**. | The blast starts audibly, then alternating foot impacts accelerate from **1.12** to **2.64 s**. Abdomen and wart effects follow before the wave hits at ticks **100–115**. Death starts with a particle at **1.92 s**, ground shake at **2**, further effects at **2.4/2.76**, final ground effect at **4.32**, removal at **132 ticks**. Its stamp set omits tame. `lang/en_us.json → gui.ec_ad.archie.on_sculksaur`, `WardenMixin.java:24–35`, `SculksaurHandler.java:40–56,83–107`, `SculksaurEntity.java:130,224–257,295–302,631–637`, `SculksaurEffects.java:53–94`, `BadgesPage.java:43–45`. |
| **Archie** | A yellow nearby-spawn message introduces him. The handler checks player biomes in the union of the dinosaur spawn tags after more than **1,200 ticks** without an Archie. He can crouch near wild dinosaurs and comment on the one he detects. | Dialogue, crouching and requests for cover communicate his state. On damage he can play a hurt action. His low-health branch can recover or decline to follow depending on settings and state. `spawns_archie.json → values`, `ArchieHandler.java:85–103`, `ArchieEntity.java:345–377,410–415,425–446`, `lang/en_us.json → message.ec_ad.archie.spawn, message.ec_ad.archie.low`. |

The four creature structures have distinct random-spread settings. Spacing/separation in chunks is **6/5 Lushsaur**, **7/6 Therimoss**, **7/5 Coralosaur**, **4/2 Obsidiceratops**. These are world-generation placement parameters. The encounter itself comes from the entity stored in the chosen template. The other landmark sets include amber ribcage fossils **18/9**, craters **24/12** and big craters **36/18**. `worldgen/structure_set/{lushsaur,therimoss,coralosaur_nest,obsidiceratops,amber_fossil,crater,big_crater}.json → placement.spacing, placement.separation`, `worldgen/structure/amber_fossil.json → setups[0].structure_locations`, `work/feel/structure.py:16–20`.

## F. Written tone

| Where the player reads it | How it speaks | Evidence |
|---|---|---|
| Guidebook encounter page | A field-guide entry first identifies diet, habitat and drop. A short paragraph describes temperament. Adjacent captions explain what to look for and what the animal can do. The Lushsaur entry moves from reclusive behaviour to practical details about concealment, charging and tail defence. | `guidebook/en_us.xml:54–76` |
| Guidebook care and gear pages | The voice changes to direct instructions. It tells the reader what to offer, when to wait, which key to press and what will happen. Pictures open onto recipes or equipment details without interrupting the main description. | `guidebook/en_us.xml:77–107,145–180,256–279,724–760` |
| Archie | He talks like someone scouting alongside the player. He asks them to look, listen or hold back, points out a local sign, then says what it means. Underwater he notices the bubbles; in the End he warns that one call can alert the flock. His own uncertainty and need for cover appear in the dialogue. | `lang/en_us.json → gui.ec_ad.archie.intro, gui.ec_ad.archie.talk.coralosaur_1, gui.ec_ad.archie.talk.chorusoatl_2, gui.ec_ad.archie.talk.sculk_raptor_2, message.ec_ad.archie.low` |
| Items and advancements | Item names are short title-case noun phrases. Materials name their source or substance. Armour repeats species plus equipment slot. Tooltips switch to action verbs and highlight ranges, damage and cooldowns. Advancement titles consistently ask the player to spot, defeat or tame a named animal. Mastery uses the species name followed by Master. Descriptions supply the habitat or completion task. | `lang/en_us.json → item.ec_ad.coral_rib, item.ec_ad.scorching_horn, item.ec_ad.therimoss_helmet, item.ec_ad.desc.lush_mace, advancement.spot_lushsaur.*, advancement.kill_lushsaur.*, advancement.tame_lushsaur.*, advancement.master_lushsaur.*` |

## Rules a maker can follow

1. Give the player a sign they can notice before the reveal. Coralosaur uses both bubbles and sleep audio. `CoralosaurEffects.java:38–43`, `CoralosaurEntity.java:1067–1069`.
2. Decide which sounds survive concealment. Lushsaur’s burial suppresses its usual voice. `LushsaurEntity.java:566–568`.
3. Write down the first audible cue and first damaging tick separately for each attack. Chorusoatl spit sounds at **5** and launches at **16**. `ChorusoatlEntity.java:147–156`.
4. Give charge warnings their own stopped phase, then sound the transition to forward movement. `GoalChargeMeleeAttack.java:117–121,153–168`.
5. Place footsteps at authored contacts and check the movement state when each marker fires. `TherimossEffects.java:27–28,57–67`, `SculkraptorEffects.java:36–43`.
6. Establish age through pitch, impact and reach. A baby can share the recording while producing a smaller event. `LushsaurEffects.java:37–45,95–103`, `ChorusoatlEntity.java:115–117`.
7. Give a second simultaneous sound its own playback call. Chorusoatl layers glide and upstroke at the same marker. `ChorusoatlEffects.java:57–62`, `AnimationEvent.java:43–47`.
8. Check the subtitle reached by the actual call. A descending Therimoss requests the climb-up event. `TherimossEffects.java:36–39`, `sounds.json → mob.therimoss.climb_up.subtitle`.
9. Keep independent reactions on the object that causes them. Therimoss owns the throw voice; the projectile owns its gravel sounds. `TherimossActions.java:68–71`, `TherimossProjectileEntity.java:52,95–104`.
10. Let a death have a contact beat, a settling beat and a removal time. Sculksaur’s last ground effect precedes removal. `SculksaurEffects.java:80–94`, `SculksaurEntity.java:631–637`.
11. Render help text from the current binding so a remapped control stays legible. `guidebook/en_us.xml:147–154`, `XmlReader.java:164–165,195`.
12. Tie collection marks to saved progress and explain each one on hover. `BadgesPage.java:62–83,88–99`.
13. Distinguish emitted world light from a glowing render layer when specifying an asset. `TotemBlock.java:132–137`, `DinoEggClient.java:39–54`.
14. Check an encounter against both the biome tag and the stored template state. The Lushsaur’s guide entry, biome tag and buried template each answer a different question. `guidebook/en_us.xml:60–70`, `spawns_lushsaurs.json → values`, `structure/lushsaur.nbt → entities[].nbt.State`.

## Could not determine

| Question | Limit of the supplied evidence |
|---|---|
| Exact audible distance in blocks, inherited adult/baby voice-pitch formula, and realised time between ordinary ambient calls | The mod delegates these to Minecraft. The supplied definitions establish the overrides, volumes and explicit contact pitch ranges. `ADSoundEvents.java:155–160`, `AbstractComplexMob.java:367–374`, `AnimationEvent.java:315–345`, `CoralosaurEntity.java:182–184`, `SculksaurEntity.java:728–734`. |
| Duration and variant count behind a borrowed Minecraft event | The asset gives the target event name. Its vanilla sound list and recordings are outside the supplied OGG set. `sounds.json → mob.dino.egg.hatches.sounds, mob.sculkraptor.tendril_clicks.sounds`, `work/feel/measure.py:18–30`. |
| Playback of the registration-only recordings, or a second working species voice from bare embedded effect names | Registration, clip metadata and a working playback path are different evidence. The clip loader uses direct registry lookup and Java tracks can replace embedded tracks. `ADSoundEvents.java:16–30,48–80,95–106`, `AnimationEvent.java:445–464`, `ClipNode.java:34–46`. |
| Human-readable boss-bar colour/overlay enum names and an always-visible riding-controls HUD | The bar uses intermediary fields. Controls are verifiable in key registration, the Controls menu strings and the guidebook. A separate always-visible hint renderer could not be established from those sources. `SculksaurEntity.java:153–154`, `ADKeyMappings.java:23–49`, `lang/en_us.json → ec_ad.mount_primary_attack, ec_ad.mount_special_attack`, `guidebook/en_us.xml:147–154`. |
| Final perceived loudness, occlusion and visual timing on a particular player’s client | The measurements establish source audio, action ticks and authored animation markers. The player’s mix, frame rate and rendered session were unavailable. `work/feel/measure.py:7–24`, `AnimationEvent.java:337–345`, `AnimationEventTrack.java:77–111`. **Could not determine** |