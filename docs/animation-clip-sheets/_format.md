# Sheet format (for sheet writers; not a sheet)

One file per clip type: `docs/animation-clip-sheets/<clip_type>.md`, 40 to 90 lines, in this order. Plain short sentences. Motion facts only, no praise. Every number has a source: a record id in back-ticks (full id as in `tools/anim-refs/refs/*.jsonl`), or the note file name. Mark your own inference with "(inference)".

```
# <clip_type>: <plain name>

**Open rows:** <species: status, from 00_inventory.md; say what stands in today for a Placeholder>
**Plays when:** <the game behaviour, from docs/plan/feature-specs.md "Animations, sounds and visual effects per species" "Why each clip is needed" and the species sections>
**Length and loop:** <recommended length per body class; loop, hold-last-frame or one-shot; the range the mod's own clips of this type have, from 01_house_numbers.md, where they exist>

## Beats

A table per body class that has an open row (classes: small biped = Velociraptor; mid biped = Dilophosaurus, Gallimimus; big biped = Tyrannosaurus; heavy quadruped = Triceratops; sauropod = Brachiosaurus). Merge classes only when the references show the same pattern.

| Time (s) | Leads | What happens | Follows and settles |

Give times as ranges where sources differ. Name the support order (which feet carry the weight) for any clip where feet leave or load the ground.

## Open first

3 to 6 records, best first, each: `id` (tier, verified, checked_by if any): species or stand-in, what to read from it, what not to copy. Prefer tier A with frames, and at least one live-animal or film/documentary record plus one blocky-rig file record where they exist.

## Numbers from blocky rigs

From `minecraft.jsonl` file records of this clip type: clip lengths, how many bones are keyed, peak angles (body, neck, head, jaw, tail) and key times, as ranges with ids. Say which are weak examples.

## Species notes

One or two lines per species with an open row: what is special for its body and its film design, the rig bones that carry the action (from 01_house_numbers.md bone trees), and limits (for example short arms, no eyelids, long neck).

## Code layers

Which code layers the clip must turn down with the control bone (head look, tail lag, neck reach), and which motion to leave to code (breathing, footfall bounce). See docs/animation-clip-guide.md section 1.

## Faults to avoid

3 to 6 specific faults seen in weak references or likely on a cuboid rig, each with the guide rule number it breaks (docs/animation-clip-guide.md section 4).

## Gaps

What no reference shows, and what is therefore an inference. Empty if none.
```
