# VFX references: venom spit, roar saliva, drinking drips

Research date: 2026-12-02. Public web pages only. No video was watched frame by frame.
No video tool was used. Search and page fetch returned text only. So there are no video
timestamps in this file. Where a fact needs a video, it is listed under "Not found".
Every statement tagged "(inference)" is a guess, not a source fact.

Reliability note: the page fetcher summarises pages with a small model. Treat each fact as
"as reported by the fetch". Check key facts again before you rely on them.

---

## 1. Dilophosaurus venom spit

### What it looks like

Jurassic Park (1993), Nedry scene:
- The effect was practical. Stan Winston Studio built animatronic Dilophosaurus puppets.
  There was no CGI for this animal. https://www.fangoria.com/original/ten-effects-from-jurassic-park-that-still-hold-up/
- The goo was a mix of KY Jelly (and methacyl) with food colouring.
  https://www.jurassic-pedia.com/?p=14897
- The spit was fired by a paintball-style air mechanism. Tubing ran to two holes under the
  tongue. Air pressure pushed the goo out. Same page. This means two small outlets, not one
  big mouth opening (inference: two thin streams or a split glob).
- The frill opens and the spit fires during the attack screech. Same page.
- Colour: Spielberg first asked for a yellow-green mix. He dropped it because it looked like
  the pea soup in The Exorcist. The crew changed to black food colouring. The result was a
  thick, sticky black spray (the commercial goo is named UltraSlime).
  https://www.syfy.com/syfy-wire/how-the-exorcist-shaped-dilophosaurus-in-jurassic-park
- On Wayne Knight: Shane Mahan of Stan Winston Studio fired the goo from air cannons at
  Knight, in a staged rainstorm. Same Syfy page.
- Two sources call it "dark" or "black, sticky goo" and "dark brown, tar-like". Search
  summaries only. https://shmoop.com/study-guides/jurassic-park-movie/scene-17-summary.html
- Crichton's novel calls it "a dripping glob of foam". Same Syfy page.
- The fetch did not give: distance, speed, arc, glob count, windscreen splat shape, drips.

Jurassic World Evolution 1, 2 and 3:
- A forum poster says the Dilophosaurus spits venom in fights and at a visitor in
  Evolution 1, and that it does not spit in Evolution 2.
  https://forums.frontier.co.uk/threads/differentiating-venoms.638760 (search summary only;
  the thread page itself returned 403 when fetched).
- A wish-list thread asks that Dilophosaurus spit at prey in Evolution 3. This suggests
  it did not at the time of the post. The date is not shown.
  https://forums.frontier.co.uk/threads/proposal-dilophosaurus-spit-range-to-consider-when-building-the-enclosure.621327
- The JW wiki lists "paralyzing venom" and a "Venom Blast" skill. No look is given.
  https://jurassicworld.wiki.gg/wiki/Dilophosaurus
- No page or video was found that shows the spit projectile in the Evolution games.

### Other games and sources

- ARK: Survival Evolved / Ascended. The Dilophosaur spits a "blob of green venom". The hit
  gives a venom debuff: 10 s, 50% slower, damage over time, reduced vision. The animal
  raises its frill, hisses and pulls its head back first. A player guide says the frill
  flashes before the spit. The wiki page does not mention a screen overlay.
  https://ark.wiki.gg/wiki/Dilophosaur and
  https://www.dododex.com/tips/dilophosaur/176561/they-have-an-attack-which-squirts-venom-which-makes-your-screen-hard-to-see
  (the tip text says it "makes your screen hard to see", so some screen effect exists).
  Take: green blob, short wind-up with frill, vision effect on hit.
- Primal Carnage (and Extinction): the Dilophosaurus is a playable "Spitter". The spit
  blinds enemy players. In Extinction, the Cryolophosaurus has an acidic burning spit and
  its vision effect fades in half the time.
  https://primalcarnage.fandom.com/wiki/Category:Spitters and
  https://www.player.one/primal-carnage-extinction-some-dinosaur-changes-and-improvements-have-been-147611
  Take: the main effect is on the victim's view, not the projectile.
- Path of Titans: only a general "Venom" status (slows stamina regeneration, stacks) was
  found. No Dilophosaurus spit look. https://path-of-titans.fandom.com/wiki/Combat
- Camp Cretaceous: a fan wiki says one Dilophosaurus dodges another's venom spit. No look
  given. https://jurassicpark.fandom.com/wiki/File:Kenji_Darius_and_Dilo.jpg
- Minecraft llama spit (vanilla): hitbox 0.25 x 0.25 blocks, launch speed 3 m/tick,
  gravity -0.06, drag 0.99. Sound entity.llama.spit.
  https://minecraft.wiki/w/Llama_Spit
  Take: a small round glob that flies in an arc is already "Minecraft-readable".
- Minecraft mods: a Bedrock add-on and an MCreator question exist for a spitting
  Dilophosaurus. No particle look found.
  https://www.curseforge.com/minecraft-bedrock/addons/dilophosaurus-titans-of-extinction-apocalypse
  https://mcreator.net/node/79703
  The Prehistoric World mod has a "Blinding Spit" ability (Hypsilophodon): blinds 15 s,
  1 heart damage.
  https://sites.google.com/view/the-prehistoric-world-guide/dinosaurs/dinosaur-abilities
  Take: blind plus small damage is an established pattern in mods.
- Spitting cobra (real analogue): the cobra can hit a target up to about 2 m away; venom
  leaves the fang through a bent channel at high speed. Spray patterns vary: some species
  make a mist or weak spray, others make a tight geometric pattern.
  https://pmc.ncbi.nlm.nih.gov/articles/PMC3645995 (search summary; page itself blocked)
  https://atsu.edu/research-portal/uploads/Functional Bases of the Spatial Dispersal of Venom during Cobra Spitting.pdf
  Droplet break-up detail was not found.
- Not covered, no useful public page found: The Isle, Prehistoric Kingdom, Saurian,
  Jurassic World Alive, Jurassic World: The Game, LEGO Jurassic World, Operation Genesis,
  Second Extinction, Dino Crisis, Dominion, Telltale, King Kong, Walking with Dinosaurs,
  Prehistoric Planet, Chaos Theory.

### For a particle artist

- Colour: choose from two real references. Film: near black, glossy, wet (sticky goo).
  Games: green (ARK). A black glob reads well on skin and glass. Green reads well in
  flight. (inference: use dark olive-black core with a lighter green-yellow highlight to
  link both.)
- Opacity: film goo is opaque. Spray edge droplets may be thinner (inference).
- Shape: a thick glob and a fine spray, not a clean beam. Film outlets were two holes
  under the tongue (Jurassic-pedia). (inference: two small globs plus 3 to 6 tiny flecks.)
- Number and timing: one burst per spit, timed with the frill opening and the screech.
  The llama spit model gives one projectile (0.25 block).
- Motion: arc with gravity, like the llama spit (gravity -0.06, drag 0.99).
- Impact: splat, then slow drips down the surface (inference from "sticky goo"; no source
  describes the windscreen). On the player: blur or dark overlay for a few seconds.

### What most sources agree on

- It is thick and sticky, not a thin liquid (Crichton "glob of foam"; KY Jelly mix).
- It is dark or green, never clear.
- The animal shows a warning pose first (frill opens; ARK head pull-back).
- The main game effect is blinding or vision loss.

### Where they differ

- Colour: film black (final), novel and ARK green-yellow.
- Single glob (llama spit, ARK blob) against fine spray (film air cannon; cobra).

### Not found

- Film distance, speed and arc; windscreen splat shape and drips.
- Any JWE2 or JWE3 spit video, and any timestamps (no video tool used).
- Screen overlay look in ARK and Primal Carnage.
- Spit looks in Camp Cretaceous, Dominion, The Isle, Path of Titans, Saurian.
- Cobra droplet break-up numbers.
- Particle setup in any dinosaur mod.

---

## 2. Roar saliva (large theropods)

### What it looks like

- For Jurassic World: Fallen Kingdom, the crew built a full-size T. rex animatronic that
  could roar. They spread a homemade slime mix by hand on the teeth and mouth to look like
  saliva. So the practical look is wet gloss and some strands, not flying spray.
  https://jurassicpark.fandom.com/wiki/Tyrannosaurus_rex_animatronic_(Fallen_Kingdom)
  (seen only in a search summary; the page returned 402 when fetched).
- The original 1993 rain scene is wet because of the rain, not saliva. (inference)
- No VFX breakdown, article or video description was found that says how much saliva
  flies off during a roar in the films or in Evolution 2 and 3.
- Monster Hunter and other creature games: no VFX source found for drool or breath mist.
  A general drool technique page says drool is drawn as curves (strands) from particles.
  https://80.lv/articles/creating-a-creepy-monster-in-maya-houdini-arnold/
  (search summary).

### Other games and sources

- None with a usable written description. Minecraft vanilla (Sniffer, Ravager roar) was not
  checked. The Minecraft wiki particle list had no saliva particle.
  https://minecraft.wiki/w/Particles_(Java_Edition)

### For a particle artist (all inference, because no source describes it)

- Strands: 1 to 3 thin, light, semi-clear lines between the jaws while the mouth opens.
  They stretch, thin out and break.
- Flecks: 2 to 5 tiny dots from the back of the mouth or tongue, on the loud part of the
  roar, not steady.
- Colour: pale, near clear with a white highlight. Opacity 50 to 70%.
- Motion: small forward push, then gravity. Short life (about 10 to 20 ticks).
- Breath: faint white mist only in cold biomes. Not a heat shimmer.

### What most sources agree on

- Only one point: saliva on a T. rex is built as wet gloss on teeth and mouth (practical
  effect). No other source agreed or disagreed.

### Where they differ

- Nothing to compare.

### Not found

- Any film, VFX or game description of roar saliva and breath mist.
- Real-animal slow-motion sources (lion, bear, hippo, crocodilian, bird in cold air).
- Videos and timestamps.

---

## 3. Water dripping from the mouth after drinking

### What it looks like

- A veterinary reference says most horses chew a few times after drinking and drip some
  water from the mouth. https://www.taylorfrancis.com/books/9781482221138/chapters/10.1201%2Fb16494-17
  (search summary).
- A horse drinks by pursing the lips and lowering the tongue to make low pressure.
  https://equusmagazine.com/behavior/is-your-horse-a-quirky-drinker
- Stock-footage titles describe "water drops falling from horse's muzzle" in slow motion,
  with no detail. https://www.motionelements.com/stock-video-11120921-black-horse-drinks-lake-water-in-summer-in-slo-mo
- No Evolution 2 or 3 page or video describing drinking drips was found. A fan wiki shows
  drinking images only. https://jurassicworld-evolution.fandom.com/wiki/Dinosaur_Requirements

### Other games and sources

- Minecraft vanilla: particle list shows `splash` (made when water particles hit ground),
  `bubble`, `rain` (rain splash). Appearance not described on the page.
  https://minecraft.wiki/w/Particles_(Java_Edition)
  The first 100000 characters of the page were read. Dripping-water and dripstone drip
  particles were not in that part.
- No dinosaur-mod drinking effect found.

### For a particle artist (inference, not sourced)

- Water leaves at the lower lip or chin, often both mouth corners. Colour: water blue-white.
- First 0.5 s: 2 to 3 short streams. Then fast drips, 4 to 6 per second, for about 1 s.
  Then slow drips, 1 per second, for 1 to 2 s.
- Drop: 1 to 2 pixels, a teardrop (taller than wide). Falls with gravity.
- Impact on water: one ring (expanding 1 to 2 px) and a tiny splash.

### What most sources agree on

- Horses drip after drinking, and drops fall from the muzzle. That is all the sources say.

### Where they differ

- Nothing to compare.

### Not found

- Cattle, rhino and elephant footage descriptions.
- Stream-to-drip timing, drop size, string behaviour, ring behaviour.
- Evolution 2 and 3 drinking animations.
- Any timestamps.
