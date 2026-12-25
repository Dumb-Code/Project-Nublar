# Fifteen guns for the park and for PvP

**F4.7 compact report. Project Nublar, Minecraft 26.2, NeoForge and Fabric. 2026-12-25. About 15 minutes.**

**One gun system can carry all 15 guns, because the server decides every hit from the player's eyes, whatever the camera does.** Automatics kill in 0.45 to 0.8 s from no armour to full netherite, and in 1.2 s through Protection IV. The strongest damage enchantment shortens that to 0.35 to 0.65 s, and to 0.85 to 1.0 s through Protection IV. Players without armour then die faster than the 0.5 s goal, so a preset for matches switches enchantments off. Every modelled part does something. Two problems are bigger than the guns: at night the game has only 0.1 ms of frame time to spare, and the artist still has to export 12 models, find 3 and make every clip.

- **PROPOSED** = our start value, to tune in play. All tables are PROPOSED unless they say otherwise.
- **(calc)** = worked out from the 26.2 code. **~** = seen only in a search summary.
- "Spec 2.1" = part of `Gun design spec for F4.7.md`, which has every detail and source.
- **Nothing was run in the game yet.**

## 1. The design in 12 lines

1. Bullets are instant server rays. Darts, nets, flares, 40 mm grenades and rockets fly and can be seen.
2. Bullets ignore half of the armour and half of the Protection enchantments. Pellets ignore no armour.
3. A lone rifleman stops a raptor in 1 s. A T. rex takes three of his magazines.
4. Darts fill a sleep meter by body mass. Too many darts harm the animal. The dart itself never does.
5. First person, both F5 views and an optional shoulder camera all use the same gun with the same damage.
6. Long guns use the vanilla crossbow pose, which animation mods already know.
7. 19 part items. They go on at the smithing table or on a swap screen, one key away.
8. The minigun shield stops shots on foot and on the mount.
9. Riders shoot from their seats. The driver may too, with double spread.
10. Guns wear, stop at zero and get repaired. Nine gun enchantments, plus Unbreaking and Mending.
11. Gunfire cuts fence wires and breaks weak blocks, after asking claim mods.
12. Servers control everything by setting, datapack and command. No match tools are built in.

## 2. What the lead decided

| Topic | Decision | Spec |
| --- | --- | --- |
| Kinds and models | Sleep, stun and capture, lethal, and the flare gun. All 14 models plus the DAN-Inject of F4.5 | 5 |
| Kill time | 0.5 to 0.8 s for automatics, balanced up to enchanted netherite | 2.1 |
| Views | First and third person. F5 by default; shoulder camera optional, last task of F4.7 | 3 |
| Parts | Items. Smithing table and swap screen. Each has a real effect | 4 |
| Driver | May fire any gun, less accurately. D1157 stays | 8 |
| Wear, enchantments | Both, also damage enchantments | 2.12, 2.13 |
| Overdose | Exists, with a server switch | 6.1 |
| Gunfire | A danger for dinosaurs, built with F2.21 | 6.5 |
| Ammo | Eight items. 40 mm is the eighth, with three loads | 2.10 |
| Recipes, costs, trades, loot | **Not in F4.7.** Own package | 10 |
| Match tools | None | 7 |

**Still open, two small ones** (the build uses the default if you say nothing):

1. **Gun at zero durability:** stops firing until repaired (default), fires badly, or breaks for good.
2. **Gun enchantments at the enchanting table:** yes (default; they then also appear on blank books there), or only by books from the later package.

## 3. The 15 guns

Rate = shots a minute. Reload = seconds with rounds left / empty. "Heard" = blocks, for an awake animal.

| Gun | Role | Shot | Magazine | Rate | Reload | Comes with | Heard | Sets it apart |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **DAN-Inject JM** (F4.5) | Sleep | Dart, 20 / 40 / 60 blocks | 1 or 2 | Single | 4.0; both barrels 5.0 | Short barrel | 16 | Its barrel sets range and dart count |
| **Lindstradt** | Sleep | Fast dart, 60 | 1 | Single | 3.0 | Holo, built in | 16 | Flattest dart, works in 1 s |
| **CODA net gun** | Capture | Net, 12 | 1 | Single | 4.0 | - | 32 | Holds without a drug |
| **InGen ACU taser rifle** | Stun | Ray, 16 | 4 | 60 | 2.6 | - | 16 | Stops a raptor in mid-run |
| **Electric rod** | Stun | Touch, 3 | 20 shocks | 30 | Refills by itself | - | 16 | Needs no ammo |
| **25 mm flare gun** | Lure, signal | Flare, 60, burns 10 s | 1 | Single | 2.5 | - | 64 | Moves an animal without touching it |
| **SPAS-12** | Lethal, close | 8 pellets, 16 damage, 24 | 6 | 86 pump, 120 semi | 0.65 a shell | Foldable stock | 96 | Two fire modes, reload between shots |
| **UTS-15** | Lethal, close | Same shot | 7 + 7 | 75 | 0.65 a shell | - | 96 | 14 shells, only gun with a flashlight |
| **M16A2** | Lethal, mid | 4.5, 96 | 30 | Bursts of 3, each 0.35 s | 1.9 / 2.65 | Iron sight | 96 | Exact bursts and a grenade launcher |
| **SG 552** | Lethal, short to mid | 3.9, 64 | 30 | 600 | 2.1 / 2.6 | No parts known yet | 96 | True automatic for corridors |
| **Marlin 1895SBL** | Lethal, big game | 9, dinosaurs ×1.5, 96 | 6 | 100 | 0.7 a round | - | 96 | Best light gun against giants |
| **Big Boar** | Lethal, giants | 22, dinosaurs ×2, 128 | 1 | Single | 4.0 | - | 128 | 4 shots for a T. rex |
| **Paratus** | Lethal, far | 7, 112 | 20 | 200 | 2.4 / 2.9 | Iron sights | 128 | Most parts |
| **M134** | Lethal, area | 2 a round, 64 | 500 | 2,400 | 6.0 | Hand grip, mounting rod | 128 | Holds a place; carried or mounted |
| **AT4** | Lethal, blast | Rocket, 60 + blast, 100 | 1, then gone | Single | None | Iron sights | 128 | Opens stone, 2 for a T. rex |

- **M134:** 0.75 s to spin up (0.5 mounted). Overheats after 8 s and locks for 5 s. Half speed when carried.
- **Aim:** 0.18 to 0.28 s for most guns, 0.32 Paratus, 0.40 Big Boar, 0.45 AT4.
- **Films:** search summaries suggest the M16A2 in Jurassic Park and The Lost World and the AT4 in Jurassic World~. Not confirmed.
- Recoil, spread and draw times: spec 2.8.

## 4. Every part

| Part | Guns | Effect | Cost | Others notice |
| --- | --- | --- | --- | --- |
| **Holo sight** | SPAS-12, UTS-15, Paratus, Marlin, taser, M134; built into the Lindstradt | ×1.25, steadier while moving. On a mounted M134: spread −15 % | Aim +0.02 s | Lit glass |
| **Iron sights** | M16A2, Paratus, AT4 | ×1.1, fastest aim. AT4: a mark each 25 blocks | Little zoom | - |
| **ACOG** | M16A2, UTS-15 | ×3. UTS-15: pellets 15 % tighter | Aim +0.05 s | Scope |
| **Long scope** | DAN-Inject ×4, Marlin ×4, Paratus ×6, Big Boar ×8 | Far aim | Aim +0.15 s, sway | Glint |
| **Short scope** | DAN-Inject | ×2 | Aim +0.03 s | Small scope |
| **Night-vision scope** | AT4 | ×3, clear at night to 48 blocks | Aim +0.1 s, no use by day | Green glow |
| **Laser** | M16A2, Paratus | Hip spread −30 % | Seen by others | Beam |
| | SPAS-12, UTS-15 | Hip pellets −20 % | Same | Beam |
| | Taser rifle | Dot turns solid in range | Same | Beam |
| | M134 (instead of the holo) | Shows where the barrels point; carried spread −15 % | Same | Beam |
| | AT4 | Reads the range, marks the drop | Same | Beam |
| **Flashlight** | UTS-15 | You see 24 blocks in the dark. Dazzles players within 8 blocks at night. Raptors warn, a T. rex comes to look | Gives you away | Bright lens |
| **Silencer** | M16A2, Paratus | Heard at 32 blocks, no flash | Range −15 %, aim +0.02 s | Hardly anything |
| **Vertical grip** | SPAS-12, Paratus | Recoil −20 % | Aim +0.02 s | Grip |
| | Taser rifle | Spread −30 % while you follow an animal | Aim +0.02 s | Grip |
| **Bipod** | Paratus (instead of the grip) | Recoil −60 %, no sway | You must stay still; 0.4 s | Legs open |
| **Foldable stock** | SPAS-12 | Aim −0.04 s, draw −0.1 s | Recoil +20 % | Folded |
| **Fixed stock** | SPAS-12 | Recoil −15 %, pellets 10 % tighter | Aim +0.04 s | Long stock |
| **Extended magazine** | SPAS-12 | 8 shells, not 6 | Aim +0.03 s, draw +0.05 s | Longer tube |
| **Extended barrel** | UTS-15 | Range +20 %, pellets 15 % tighter | Aim +0.04 s | Longer gun |
| **Dart barrels** | DAN-Inject | Short 20 blocks and quick; long 60; double 40 with two darts | Long: slower. Double: 5 s to load | One or two tubes |
| **Ammo holder** | Marlin | Each round loads 30 % faster | Draw +0.1 s | Rounds vanish from the stock |
| **40 mm launcher** | M16A2 | One grenade: explosive, buckshot or stun | Aim +0.05 s, slower walk, 3.0 s reload | Deep thump |
| **Gas canisters** | Big Boar | Also fires heavy darts: double dose, 80 blocks, heard at 16. Works with lethal guns off | Aim +0.1 s, slower walk; a shot uses 25 % of the gas | Twin tanks, hiss |
| **Gun shield** | M134 | See below | Speed 40 %, not 50 %; blocks some view | Sparks, clang |
| **Hand grip, mounting rod** | M134 | Carry it, or set it down | Slow, or no walking | Post |
| **Black or tan paint** | Paratus | Looks only, the one exception | - | Colour |

- The canisters come from the film: hunters' Big Boars were dressed as air-powered Lindstradts with twin CO2 tanks~.
- **Shield:** the modelled plate, 0.875 × 1.06 blocks, stops bullets, arrows and darts that would cross it. It holds 40 damage carried and 100 mounted, comes back at 8 a second, and drops for 5 s when broken. Bites from the front do half damage. Legs, sides and back are open. The Big Boar goes through at half damage; a rocket breaks it.
- **Smithing table:** puts a part on a free place. **Swap screen (key N):** shows the gun side-on, swaps and removes parts, and shows each value that changes. The server checks every change.
- Net gun, SG 552 and flare gun have no model file in the repo. We cannot plan their parts. More: spec 4.

## 5. Kill times against players

Seconds for body hits in close range, 20 health, no healing (calc).

**Without a damage enchantment**

| Gun | None | Leather | Copper | Gold | Chain | Iron | Diamond | Netherite | Netherite, Prot IV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **SG 552** | 0.5 | 0.5 | 0.6 | 0.6 | 0.6 | 0.6 | 0.8 | 0.8 | 1.2 |
| **M16A2** | 0.45 | 0.45 | 0.5 | 0.5 | 0.5 | 0.5 | 0.8 | 0.8 | 1.15 |
| **M134** | 0.45 | 0.55 | 0.6 | 0.6 | 0.6 | 0.65 | 0.8 | 0.8 | 1.2 |
| **Paratus** | 0.6 | 0.9 | 0.9 | 0.9 | 0.9 | 0.9 | 1.2 | 1.2 | 1.8 |
| **Marlin** | 1.2 | 1.2 | 1.2 | 1.2 | 1.2 | 1.2 | 1.8 | 1.8 | 3.0 |
| **SPAS-12 semi** | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 1.5 | 1.5 | 2.5 |
| **UTS-15** | 0.8 | 0.8 | 0.8 | 0.8 | 0.8 | 0.8 | 2.4 | 2.4 | 4.0 |
| **Big Boar** | 1 hit | 1 hit | 1 hit | 1 hit | 1 hit | 1 hit | 4.0 | 4.0 | 4.0 |
| *Netherite sword, Sharpness V* | 0.6 | 0.6 | 1.3 | 1.3 | 1.3 | 1.3 | 3.1 | 3.8 | 10.6 |
| *Bow, Power V* | 1.0 | 1.0 | 1.0 | 1.0 | 1.0 | 1.0 | 3.0 | 4.0 | 11.0 |

**With Stopping Power III, the strongest damage enchantment (+20 %)**

| Gun | None | Leather | Copper | Gold | Chain | Iron | Diamond | Netherite | Netherite, Prot IV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| **SG 552** | 0.4 | 0.4 | 0.5 | 0.5 | 0.5 | 0.5 | 0.6 | 0.6 | 1.0 |
| **M16A2** | 0.35 | 0.45 | 0.45 | 0.45 | 0.45 | 0.45 | 0.5 | 0.5 | 0.85 |
| **M134** | 0.4 | 0.45 | 0.5 | 0.5 | 0.5 | 0.55 | 0.65 | 0.65 | 1.0 |
| **Paratus** | 0.6 | 0.6 | 0.6 | 0.6 | 0.6 | 0.9 | 0.9 | 0.9 | 1.5 |
| **Marlin** | 0.6 | 0.6 | 1.2 | 1.2 | 1.2 | 1.2 | 1.2 | 1.2 | 2.4 |
| **SPAS-12 semi** | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | 1.0 | 1.0 | 2.0 |
| **UTS-15** | 0.8 | 0.8 | 0.8 | 0.8 | 0.8 | 0.8 | 1.6 | 1.6 | 3.2 |
| **Big Boar** | Not allowed: it would kill full netherite in one body hit | | | | | | | | |

- **The 0.5 to 0.8 s goal holds only without a damage enchantment, and only up to netherite.** With it, bare players die in 0.35 to 0.4 s.
- **The cap is +20 %.** Then a full shotgun hit does 19.2 of 20 health. From +25 % on, one shell would kill.
- With vanilla armour rules alone, Prot IV netherite would take 6 s. No single damage value fixes that. So bullets ignore half.
- A mace with Density V and an 8-block fall still kills full netherite in one hit, and Prot IV in two (calc).
- An AT4 hit kills everybody except Prot IV, who keeps 2 health.

| Server preset | Automatics, none / netherite / Prot IV | Use |
| --- | --- | --- |
| Standard (default) | 0.5 / 0.8 / 1.2 | Survival |
| Level | 0.5 / 0.6 / 0.7 | Fair fights in any armour |
| **Match** | As Level; no gun enchantments, no wear | Tournaments |
| Flat | 0.5 for all | Minigames |
| Fast | 0.3 / 0.5 / 0.7 | Quick rounds |
| Vanilla armour | 0.5 / 2.2 / 6.1 | Purists |

## 6. Dinosaurs

**Hits to kill a healthy adult: plain gun / with Big Game III** (calc). Big Game is the enchantment against dinosaurs only, +45 %.

| | Velociraptor | Dilophosaurus | Gallimimus | Triceratops | T. rex | Brachiosaurus |
| --- | --- | --- | --- | --- | --- | --- |
| **SG 552** | 10 / 7 | 11 / 8 | 11 / 8 | 81 / 55 | 85 / 58 | 156 / 107 |
| **M16A2** | 9 / 6 | 10 / 7 | 9 / 7 | 70 / 48 | 73 / 50 | 135 / 92 |
| **M134** (seconds) | 0.9 / 0.6 | 1.0 / 0.7 | 1.0 / 0.7 | 9.6 / 6.5 | 10.1 / 6.9 | 18.5 / 12.7 |
| **Paratus** | 6 / 4 | 6 / 4 | 6 / 4 | 26 / 17 | 27 / 18 | 50 / 33 |
| **Marlin** | 3 / 2 | 3 / 3 | 3 / 3 | 13 / 8 | 13 / 9 | 24 / 16 |
| **Big Boar** | 1 / 1 | 1 / 1 | 1 / 1 | 4 / 3 | 4 / 3 | 7 / 5 |
| **Shotguns** | 3 / 2 | 3 / 2 | 3 / 2 | 19 / 12 | 19 / 12 | 33 / 21 |
| **AT4** | 1 | 1 | 1 | 2 | 2 | 4 |
| **Darts to sleep / safe darts** | 1 / 2 | 1 / 2 | 2 / 3 | 4 / 5 | 3 / 4 | 11 / 13 |
| **Net holds (s)** | 12 | 12 | 12 | 5, slowed | 5, slowed | 3, slowed |
| **Stun (s)** | 4 | 4 | 4 | 2 | 2 | 1.5 |

- **Sleep:** half full, the animal sways. Full, it falls. It sleeps 3 minutes (small) or 5 (giant). The meter drains when you stop.
- **Overdose:** past the safe darts, the bar shows a hatched red zone, the breath rattles, and the animal loses 1 % health a second. One dart too many costs a raptor about half its health.
- **Repeated stuns and nets** within a minute last 100, 70, 45, then 25 %.

**What they do**

| | Raptor, Dilophosaurus | T. rex | Gallimimus | Triceratops | Brachiosaurus |
| --- | --- | --- | --- | --- | --- |
| **Shot nearby** | Step back | Faces you, warns | Herd runs | Bunch up, face you | Looks |
| **When hit** | Attack or retreat | Turns on you | Herd runs | Charges | Turns, stomps if near |
| **Flare** | Keep 12 blocks away | Goes to it for 10 s~ | Keeps 16 away | Faces it | Ignores it |

- How far shots are heard is in the gun table. Running animals hear 40 % of it, sleeping ones a third.
- **Today dinosaurs have no hearing and no herd alarm.** Until F2.21 and F2.18 exist, only hit animals run. Head, neck and tail hits wait for F2.6. More: spec 6.

## 7. First and third person

| | First person | F5 from behind | F5 from the front | Shoulder camera (option) |
| --- | --- | --- | --- | --- |
| **Crosshair** | By gun class | Ours, at the centre, and true | None | Ours, plus a mark where cover stops the shot |
| **Aiming** | Gun to the eye | Zoom ×1.1, tighter | Tighter | Camera moves in: 0.75 to the side, 2.5 back |
| **Scopes, ×2 and up** | Full-screen picture | First person while you hold the key | Same | Same |
| **Ammo count** | On the gun | HUD | HUD | HUD |
| **Damage, spread** | Same in all | Same | Same | Same |

- **Other players see:** both arms on the gun, reload hands, tracer from the muzzle, beam, glint, open bipod.
- Only the M134, the AT4 and the rod need poses of our own.
- The shoulder camera turns the player to the target, so the server rule stays the same. It steps aside when Shoulder Surfing, Leawind or Freecam is in charge.
- **Server view rule:** any, no shoulder camera, first person when aiming, first person only. A changed client can break it; the server cannot see the view.
- More: spec 3.

## 8. Vehicles

| Seat | Guns | Spread |
| --- | --- | --- |
| **Driver** | All, except the carried M134 and the AT4 | ×2 while driving |
| **Jeep passengers** | Same. The front seat is the dart seat | ×1 to ×1.5 with speed |
| **Truck cab** | Same, out of the own window | Same |
| **Standing on the deck or in an open rear** | All | As walking |

- **Mounted M134:** on the roll-bar Jeep (existing rod, if it fits), on the open Jeep and on the truck (both need a post from the artist). Not on the soft top or the tour Explorer.
- It turns all round, at most 120° a second. The gunner stands in the open, because vehicles cannot be destroyed.
- Shots pass the own car. Darts do not take over the car's speed, so the crosshair stays true. More: spec 8.

## 9. HUD

- **Panel, lower right, at most 90 × 24:** icon, `24 / 120`, mode. It moves up in a vehicle and when subtitles are on.
- **Over the animal:** a bar with a notch for sleep and a hatched OVERDOSE end. A pale block shows where your next dart would put it.
- **M134:** heat, spin-up and shield bars. **Big Boar:** gas gauge.
- **Reload bar** under the crosshair. A server can switch on a timed press: 25 % faster in the zone, 20 % slower on a miss.
- **Hit marks:** 0.25 s, kill 0.4 s, each with its own shape and sound.
- **Options:** scale to 200 %, place, colours, hold or toggle, shake and flash from 0 to 100 %. No state is shown by colour alone. More: spec 11.

## 10. Wear and enchantments

| Gun | Shots until zero | With Unbreaking III |
| --- | --- | --- |
| Net gun, flare gun | 120 | 480 |
| Big Boar | 200 | 800 |
| DAN-Inject, Lindstradt | 250 | 1,000 |
| Taser rifle / rod | 300 / 400 | 1,200 / 1,600 |
| Shotguns, Marlin | 500 | 2,000 |
| Paratus | 800 | 3,200 |
| M16A2, SG 552 | 3,000 | 12,000 |
| M134 | 10,000 | 40,000 |

- **At zero** the gun clicks and stays in your hand with its parts, as a worn trident does in vanilla. No jams before that.
- **Repair:** iron ingots on the anvil, a quarter each, or Mending. Merging two guns is blocked, because vanilla would swallow the second one's parts.

| Enchantment | Best level | Guns |
| --- | --- | --- |
| **Stopping Power** III | Damage +20 % | Lethal guns, not Big Boar and AT4 |
| **Big Game** III (not with Stopping Power) | +45 % against dinosaurs | Lethal guns, not AT4 |
| **Fast Hands** III | Reload −25 % | All that reload |
| **Steady** III | Recoil −30 % | Lethal, not AT4 |
| **Deep Magazine** II | +20 % rounds | Guns with 4 or more |
| **Soft Shot** II | Heard 30 % less far | Lethal, not M134 and AT4; flare gun |
| **Deep Sleep** III | Dose +40 %. A T. rex needs 2 darts, but has no spare | Dart guns |
| **Long Hold** III | Stun and net +45 % on animals | Taser, rod, net gun |
| **Sure Shot** III | Flies 30 % faster and farther | Dart, net and flare guns |

- The two damage enchantments work by data and one call in our hit code. The other seven need effect types of our own.
- Vanilla's Sharpness, Power and Breach do not fit guns: they add a fixed amount to every small hit or cut armour a second time. Power V would let the M134 kill in 0.15 s (calc).
- Read in the 26.2 code, not tried. More: spec 2.12, 2.13.

## 11. What the artist must deliver

No gun file has a clip today, and agents make none.

| For | Needed |
| --- | --- |
| **3 missing models** | Net gun, SG 552, flare gun |
| **All guns** | Two exports (vanilla item models, GeckoLib), hand, muzzle and sight points, a flat spot for the digits |
| **Clips, all** | Draw, put away, fire |
| **Reload clips** | DAN-Inject, Lindstradt, net gun, taser, flare gun, Big Boar: load. M16A2, SG 552, Paratus: reload and empty reload. SPAS-12, UTS-15, Marlin: start, one round, end, and pump or lever. M16A2 launcher. M134: box |
| **Other clips** | Rod: jab. AT4: shoulder, throw away. Paratus: bipod |
| **Split into groups** | Magazines, bolts, pumps, lever, shells, bipod legs. Lindstradt and rod: everything |
| **Sounds** | Per gun 3 close shots, 2 for others, reload parts. Shared: far shots, silenced, casings, hits, zero click |
| **Sprites** | Rifle round, heavy round, flare, net, 40 mm in 3 loads, wrench |
| **Vehicles** | One M134 post; a check of the rod on the roll bar |

Third-person poses are code. Times for each clip: spec 12.4.

## 12. Speed: the 101 fps problem

| Our test (max settings, 1440p, one run) | fps now | With 0.5 ms for guns (calc) |
| --- | --- | --- |
| 8 vehicles past 30 walking dinosaurs, day | 118 | 111 |
| **The same at night** | **101** | **96: under the 100 floor** |
| 100 Gallimimus walking | 68 | Fails already |

- **Guns cannot pass the floor at night by being cheap.** About 0.1 ms is free. Dinosaurs and vehicles must get cheaper first, or gun effects must shrink when a frame runs late. The spec plans the second and needs the first.
- **Budgets:** all gun effects 0.5 ms a frame. Server rays 2 ms a tick for 20 shooters. 12 gun voices. 64 tracers. 4 flying things a player.
- Other players' guns are still models. No live picture in scopes, no moving light, no shader. More: spec 14.

## 13. Compatibility

F4.7 follows the rules in its own code. Test runs and hooks belong to BH.2 (D589).

| Group | Mods | What we do |
| --- | --- | --- |
| **Player animation** | Not Enough Animations, Emotecraft, Player Animation Library, Better Combat | Vanilla poses; the other mod wins while it plays; guns have no attack damage |
| **First-person body** | First-person Model, Real Camera | Gun is a normal held item. First-person Model needs a small hook (BH.2) |
| **Camera** | Shoulder Surfing, Leawind, Freecam, Camera Overhaul | Our camera steps aside. Small plugin for Shoulder Surfing (BH.2) |
| **Player models** | Customizable Player Models, 3D Skin Layers, Female Gender | Vanilla arms and crossbow pose. Our 3 own poses show plain arms in the first one |
| **Zoom** | Zoomify, Ok Zoomer, Just Zoom | Zoom is multiplied, not replaced |
| **Must work** | Sodium, Iris on OpenGL, Entity Culling, Lithium, ImmediatelyFast, FerriteCore, JEI, Mouse Tweaks, Controlling, Inventory Profiles Next, Open Parties and Claims | Tested and fixed in BH.2 |
| **Best effort** | Minimaps, voice chat, backpacks, graves, dynamic lights, controllers, Sound Physics, replay mods | One test each |
| **Source not read** | Punchy, Hold My Items, Essential | Test before any promise |
| **Not possible** | Epic Fight, Figura, Yes Steve Model, Better Third Person, ParCool, Create | No 26.2 build |

- Shader packs do not run on Vulkan in 26.2. Nobody can promise the same look under every pack.
- Mods ranked by downloads, and each clash: spec 13.

## 14. Not in F4.7

| Topic | Goes to |
| --- | --- |
| Recipes, costs, trades, loot, unlocks, enchanted-book sources | A new package, "Gun supply". **Until it is built, survival players cannot get a gun**; commands and the creative tab work |
| Match tools: teams, rounds, buy menus | Not planned. Datapacks and other mods |
| Tests with other mods | BH.2 |
| Armed Paleo-Illagers | With or after F4.2. F4.7 only lets any creature use the gun code |
| Dinosaur hearing, herd alarm, head hits | F2.21, F2.18, F2.6 |

## 15. Not verified

- **Nothing was run in the game.** Kill times are worked out from code. Feel, balance and frame cost need play tests.
- **Film facts marked ~** come from search summaries. The wikis could not be read.
- **No source** gives a timed-press zone, an overdose meter or the best shield size. Those values are ours.
- **Hiding single parts in GeckoLib** is read in its 5.5.8 source, not tried. Test it first.
- **New enchantment effect types** on both loaders are read in the code, not tried.
- **DAN-Inject recipes:** F4.5 still plans them. The lead moved gun recipes to their own package. The plan must say where these two go.

## Sources

All links are in the spec: `reports/Gun design spec for F4.7.md`, beside each claim and in part 17.2. The main ones are the decompiled 26.2 code, the data files of TACZ, Superb Warfare, Counter-Strike 2 and Quake III, the game wikis, and our own `docs/performance-baseline.md`.
