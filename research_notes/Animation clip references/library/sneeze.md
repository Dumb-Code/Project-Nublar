# sneeze

[Library index](index.md)

## Tier A

### minecraft-bed-panda-sneeze-01 (A, file, file checked by opus)

Tyrannosaurus, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus — panda

[Minecraft Bedrock vanilla resource pack — panda.animation.json (animation.panda.sneezing)](<https://raw.githubusercontent.com/Mojang/bedrock-samples/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack/animations/panda.animation.json>)

Beats are sampled values of the clip file, not hand-set keys, unless the record says so.
| Beat (s) | Motion |
| --- | --- |
| 0 | Head X starts at 0°. |
| 0.7 | Counter 14 reaches −45°. |
| 0.75 | Counter 15 starts the return from −45°. |
| 1 | Counter 20 gives a 0° target before layer compensation. |

**Take** Spend fourteen ticks lifting the head and five returning it.

**Avoid** —

**Notes** 1 s is the 20-counter motion window at 20 ticks/s. The layer loops while enabled. Body, jaw and tail have no rotation channels.

### minecraft-dtn-dog-sniff-sneeze-01 (A, file, file checked by opus)

Triceratops, Tyrannosaurus, Dilophosaurus — dog interrupting a sniff

[Doggy Talents Next — sniff\_sneeze.json (sniff\_sneeze)](<https://raw.githubusercontent.com/DashieDev/DoggyTalentsNext/1e5a0e84e9938c8687687a59508bca3df7d1c906/src/main/resources/assets/doggytalents/doggytalents/dog_animations/sniff_sneeze.json>)

Beats are sampled values of the clip file, not hand-set keys, unless the record says so.
| Beat (s) | Motion |
| --- | --- |
| 0.0 | Head local XYZ \[0, 0, 0\]°. |
| 0.25 | Head local XYZ \[-10.0, 0.0, 0.0\]°. |
| 0.375 | Head local XYZ \[7.5, 0.0, 0.0\]°. |
| 0.5 | Head local XYZ \[-10.0, 0.0, 0.0\]°. |
| 0.75 | Head local XYZ \[7.5, 0.0, 0.0\]°. |
| 1.25 | Head local XYZ \[57.87, 28.93, 20.62\]°. |
| 1.375 | Head local XYZ \[-57.81, -34.35, 46.09\]°. |
| 1.5834333 | Head local XYZ \[5.54, -34.16, -32.53\]°. |
| 1.875 | Head local XYZ \[-17.1, -2.65, 74.55\]°. |
| 2.1676664 | Head local XYZ \[-3.01, -10.36, -29.68\]°. |
| 2.5 | Head local XYZ \[0, 0, 0\]°. |

**Take** Keep the preparatory sniff bobs small. Let the head break sharply out of that pattern and regain level over several keys.

**Avoid** —

**Notes** Seconds are authored contact times. The sniff is a lead-in to the sneeze; use the full clip for that interruption.

### minecraft-up-edaphosaurus-sneeze-01 (A, file, file checked by opus)

Triceratops, Tyrannosaurus, Brachiosaurus — edaphosaurus

[Unusual Prehistory — edaphosaurus.animation.json (Open animation.edaphosaurus.sneeze under animations.)](<https://raw.githubusercontent.com/Peeko32213/Unusual-Prehistory/c49f49a5075fa66bb58668344c2c46e25ec68238/src/main/resources/assets/unusualprehistory/animations/edaphosaurus.animation.json>)

Beats are sampled values of the clip file, not hand-set keys, unless the record says so.
| Beat (s) | Motion |
| --- | --- |
| 0.0 | Head X rotation 0°, Neck X rotation 0°, Tail X rotation 0°. |
| 0.5 | Head X rotation -29.34°, Neck X rotation -22.29°, Tail X rotation 1.67°. |
| 0.625 | Tail X rotation -4.83°. |
| 0.75 | Head X rotation 20°, Neck X rotation 10°. |
| 2.0 | Head X rotation 0°, Neck X rotation 0°, Tail X rotation 0°. |

**Take** Let the neck take the sharp recoil. Keep the residual body shake smaller.

**Avoid** —

**Notes** Signed local rotation peaks by bone and XYZ axis as \[degrees, seconds\]. Time-only expressions on unkeyed channels sampled at 120 Hz across the clip. Timed expressions evaluated at authored keys. Empty group = no identified rotation track. Unknown axes are null. Runtime inputs and spline overshoot are excluded.

## Tier B

### films-jp1-brachio-sneeze-01 (B, frames, beat times re-read by astra)

Brachiosaurus — Brachiosaurus (Stan Winston animatronic head and neck), adult

[Jurassic Park (1993) — Jurassic Park brachiosaurus scene (1:19 – 1:21.95)](<https://www.youtube.com/watch?v=8LIjT2iKAUY&t=79>)

Beat 0 is at 80.85 s in the source video.
| Beat (s) | Motion |
| --- | --- |
| 0 | Snout starts drawing upward and away from the outstretched hand. |
| 0.5 | Head reaches its high point, about half a snout depth back. |
| 0.55 | Head reverses sharply down and forward. |
| 0.8 | Muzzle reaches its low point; neck stays angled toward Lex. |
| 1.1 | Cut to spray crossing Lex's face. |

**Take** Draw the muzzle slightly back, then drive it down in a quarter second before the reaction cut.

**Avoid** The frames support one preparatory lift.

**Notes** Fan upload of the film scene; kept: a 2026-12-04 search again found no official upload of the sneeze. The dark, blurred release and immediate cut hide the settle. Re-timed 2026-12-04: the downward head thrust moved from t=1.9 s to t=0.55 s.

### gapfill-elephantvoices-calf-sneeze-01 (B, frames, beat times first-pass)

Brachiosaurus, Triceratops — African elephant calf

[ElephantVoices, The Elephant Ethogram — Sneeze. Context: Maintenance (1) (0:13 – 0:15.50)](<https://player.vimeo.com/video/370833517?h=ea526212de>)

Beat 0 is at 0:13 s in the source video.
| Beat (s) | Motion |
| --- | --- |
| 0.33 | Trunk flung forward and up, 0.33 to 1.67. |
| 2.0 | Settles. |

**Take** Sneeze as one sharp forward throw of the trunk (head end) over about 1.3 s, then a quick settle.

**Avoid** Trunk-specific; blurry footage.

### gapfill-leaveonlybubbles-rhino-sneeze-01 (B, frames, beat times first-pass)

Triceratops — Black rhino cow with calf

[LeaveOnlyBubbles — black rhino sneezing (with calf) (0:03.50 – 0:06.60)](<https://www.youtube.com/watch?v=vBoUDDarMxc&t=3>)

Beat 0 is at 0:03.90 s in the source video.
| Beat (s) | Motion |
| --- | --- |
| 0 | Lips part, small head dip starts. |
| 0.3 | Sharp blast on the audio, 0.3 to 0.5 (sneeze). |
| 1.5 | Second shorter blast, 1.5 to 1.8. |
| 1.8 | Ears flick, 1.8 to 2.5. |

**Take** Big-head sneeze: small head dip and lip part about 0.3 s before the blast, a second smaller blast about 1.2 s later, then an ear flick.

**Avoid** Frontal only, so the head dip is hard to measure.

**Notes** Fan upload. Blast times from an audio loudness trace of the clip; head motion from frames.

### science-commons-cattle-sneeze-01 (B, frames)

Triceratops, Brachiosaurus — Cattle feeding in a pasture

[Oakley413 / Wikimedia Commons — File:Cows eating grass AppletonFarms Massachusetts 2023-11.webm (0:17.50 – 0:19)](<https://commons.wikimedia.org/wiki/File:Cows_eating_grass_AppletonFarms_Massachusetts_2023-11.webm>)

**Take** A grazing group gives the scale of a quadruped sneeze. The event does not send the surrounding herd into a large recoil.

**Avoid** The exact muzzle and head impulse are difficult to separate at this distance. Use the cockatoo study for the respiratory cue.

**Notes** Contact sheet sampled at 8 fps. The owner's description identifies the event.

### minecraft-java-panda-sneeze-01 (B, file, file checked by opus)

Tyrannosaurus, Dilophosaurus, Triceratops, Brachiosaurus, Gallimimus — panda

[Minecraft Java (public source snapshot) — PandaModel.java (setupAnim / isSneezing)](<https://raw.githubusercontent.com/mahtomedi/minecraft/6ac5fe18be48a7395be84148be051908111d6772/src/main/java/net/minecraft/client/model/PandaModel.java>)

Beats are sampled values of the clip file, not hand-set keys, unless the record says so.
| Beat (s) | Motion |
| --- | --- |
| 0 | Head X starts at 0°. |
| 0.7 | Head reaches −45° at counter 14. |
| 0.95 | At counter 19 integer division still yields zero, holding −45°. |
| 1 | Counter 20 exits the special head branch. |

**Take** Compare the held Java release against the five graduated Bedrock steps.

**Avoid** —

**Notes** At 20 ticks/s. Body, jaw and tail receive no sneeze-specific rotation. The branch limit and integer division apply to this pinned Java revision.

### science-saunders-cockatoo-sneeze-01 (B, page)

Gallimimus, Velociraptor, Dilophosaurus, Tyrannosaurus — White-tailed black cockatoo

[D. A. Saunders, University of Western Australia (1979) — The biology of the short-billed form of the White-tailed Black Cockatoo, Calyptorhynchus funereus latirostris Carnaby (Ethogram 9.4.2(i)(n) for sneezing and (h) for scratching)](<https://library.dbca.wa.gov.au/FullTextFiles/021160.pdf#page=254>)

**Take** The sharp nasal exhalation coincides with a head bob, sometimes just after a young bird drinks. For the underwing scratch, the foot rises under the wing as the head lowers toward it. The long middle toe moves vertically against the head.

**Avoid** No sneeze duration given. The penguin film is a salt shake analogue.
