# Animation clip sheets

> **Retired 2026-12-12 (lead, D331).** Agents make no new clips. The artist makes every new clip. This page stays only for clip fixes that add no new motion (bone renames, static keys, keys past the end, hold clips) and as reference.

One sheet per clip type. Read [the guide](../animation-clip-guide.md) first. The format of a sheet is in [_format.md](_format.md).

Each sheet has: when the clip plays, its length, timed beats per body class, the references to open first, numbers from good blocky-rig clips, species notes, the code layers it touches, faults to avoid, and what is still an inference.

Times marked "first-pass time" come from a video record that was not re-read; check the frames before you copy them. Open rows come from `tools/anim-refs/inventory.json` (run `python tools/anim-refs/inventory.py` after the Art list changes).

## Rest, sleep and idle

| Sheet | Open rows |
| --- | --- |
| [rest_down](rest_down.md) | Brachiosaurus: Placeholder |
| [rest_idle](rest_idle.md) | Dilophosaurus: Placeholder; Triceratops: Placeholder; Brachiosaurus: Placeholder; Gallimimus: Placeholder |
| [sit](sit.md) | Tyrannosaurus: Export; Velociraptor: Conversion, Conversion; Dilophosaurus: Conversion; Triceratops: Placeholder; Brachiosaurus: Placeholder; Gallimimus: Placeholder |
| [sleep](sleep.md) | Tyrannosaurus: Export; Velociraptor: Export; Dilophosaurus: Placeholder; Triceratops: Placeholder; Brachiosaurus: Placeholder; Gallimimus: Missing |
| [get_up](get_up.md) | Velociraptor: Conversion; Dilophosaurus: Missing; Triceratops: Placeholder; Gallimimus: Missing |
| [idle](idle.md) | Velociraptor: Missing, Placeholder, Missing, Missing; Dilophosaurus: Missing, Placeholder; Triceratops: Missing, Conversion; Gallimimus: Missing, Placeholder |
| [yawn](yawn.md) | Tyrannosaurus: Missing; Velociraptor: Missing; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [sneeze](sneeze.md) | Tyrannosaurus: Missing; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [shake_body](shake_body.md) | Velociraptor: Missing; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [shake_head](shake_head.md) | Velociraptor: Export; Gallimimus: Missing |
| [scratch](scratch.md) | Velociraptor: To check; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [look](look.md) | Velociraptor: Export; Triceratops: To check |
| [curious](curious.md) | Dilophosaurus: Missing |

## Movement and reactions

| Sheet | Open rows |
| --- | --- |
| [limp](limp.md) | Tyrannosaurus: Placeholder; Velociraptor: Missing, Missing; Dilophosaurus: Missing; Triceratops: Placeholder; Brachiosaurus: Missing; Gallimimus: Missing |
| [turn](turn.md) | Tyrannosaurus: Conversion; Velociraptor: Export; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [jump](jump.md) | Velociraptor: Export; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [crouch_leap](crouch_leap.md) | Velociraptor: Missing |
| [swim](swim.md) | Tyrannosaurus: To check; Velociraptor: Export, Conversion; Triceratops: Conversion; Brachiosaurus: To check |
| [stalk](stalk.md) | Tyrannosaurus: Export |
| [startled](startled.md) | Tyrannosaurus: Missing; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Placeholder |
| [sentry](sentry.md) | Gallimimus: Conversion |
| [injured_flinch](injured_flinch.md) | Tyrannosaurus: Conversion; Velociraptor: Missing; Gallimimus: Conversion |
| [death](death.md) | Velociraptor: Export, Conversion; Brachiosaurus: Placeholder; Gallimimus: Missing |
| [attack](attack.md) | Tyrannosaurus: To check, Conversion; Velociraptor: To check, Export, Export, Conversion; Triceratops: To check, To check |
| [walk](walk.md) | Velociraptor: Export; Gallimimus: Conversion |
| [run](run.md) | Velociraptor: Export; Gallimimus: Conversion |

## Calls, nests and feeding

| Sheet | Open rows |
| --- | --- |
| [call](call.md) | Tyrannosaurus: Missing, Export; Velociraptor: Missing, Missing, Missing, Missing, Export; Triceratops: Export, Conversion; Brachiosaurus: Missing; Gallimimus: Missing |
| [speak](speak.md) | Gallimimus: Missing |
| [roar](roar.md) | Tyrannosaurus: Missing, Export; Dilophosaurus: Conversion, Conversion |
| [threat_display](threat_display.md) | Tyrannosaurus: Export; Velociraptor: Placeholder; Dilophosaurus: Conversion |
| [frill](frill.md) | Dilophosaurus: Conversion |
| [guard_nest](guard_nest.md) | Tyrannosaurus: Missing; Velociraptor: Missing; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [hatch](hatch.md) | Tyrannosaurus: Missing; Velociraptor: Missing; Dilophosaurus: Missing; Triceratops: Missing; Brachiosaurus: Missing; Gallimimus: Missing |
| [eat](eat.md) | Tyrannosaurus: To check; Velociraptor: Export; Triceratops: Export; Brachiosaurus: To check; Gallimimus: Missing |
| [ground_peck](ground_peck.md) | Gallimimus: Missing |
| [rear_feed](rear_feed.md) | Brachiosaurus: Missing |
| [drink](drink.md) | Velociraptor: Export; Triceratops: Export; Gallimimus: To check |
| [sniff_air](sniff_air.md) | Velociraptor: Export; Triceratops: To check |
| [sniff_ground](sniff_ground.md) | Velociraptor: Export, Export; Gallimimus: Missing |
