Suggested session title: "D340 dust trail: particle type, by-age frames and ground tint"

# D340 dust trail sprites: handoff (2026-11-03, updated after the mock-up rounds)

## State
- Branch `m0.p2/port-26.2`. Commits (local, not pushed): `f6615a4` (approved frames, plan edits), `25dfe47` (dust kicks back behind the feet, starting values per species).
- Later commits: `a94d3f3` (concept renderer in tools/), `fab1045` (dust may follow a fast animal forward where it looks right; committed as one line, because the backlog file also held another session's uncommitted D341-D348 edits).
- Shared plan tabs synced for `fab1045`. Last synced revs: roadmap 166, Feature specs 294, Art list 372, Engineering backlog 462.
- Concept renders (lead reviewed): the mod's Velociraptor, T. rex and Brachiosaurus run clips with the dust, on grass and sand. The renderer is `tools/concept-render/dust_trail.py` (usage in its docstring; output in `build/concept-render/`). It handles per-cube rotation (Brachiosaurus `tail1`) and reads the dust frames from the mod's PNGs.
- Open (lead): on sand the 30 % paler dust nearly vanishes; asked three times, no answer yet.
- The lead approved mock-up v6 after five rounds:
  - 4 grey frames of 16×16, `dust_0` to `dust_3`: a lumpy cloud, then it frays, breaks into clumps, then specks.
  - Style of vanilla campfire smoke, own pixels: opaque flat grey with small light and dark patches, no shine, no centre dot, no holes on the full frame.
  - Each puff plays the frames by age (not a random pick): cloud at the foot, specks as it fades.
  - Tint = block colour 30 % paler (dust is lighter than the ground). The amount is a config value, set in playtest.
- Files:
  - MOD `common/src/main/resources/assets/projectnublar/textures/particle/dust_0.png` to `dust_3.png` (committed). No particle JSON or code yet.
  - Asset repo clone `../ProjectNublar-Assets/assets/particles/dust/` (copied, NOT committed; that clone has other uncommitted work).
  - Art list "Dust trail" row: To check in game.
- Generator: the v6 script lived in this session's scratchpad (seed 21). The PNGs in the mod are the source now.

## What the lead rejected (for other effect sprites)
- v1 round puffs with a top-left shine: "too round and bubble like".
- v2 ragged grains: "too sparse".
- v3 dense lumpy shapes: "looks like poop" (dense, opaque, brown, lumpy).
- v4 soft round puffs with an alpha fade: "weird dot in the middle" (one fainter centre pixel).

## Next steps
1. Nothing until the lead asks. The particle code is part of the F2.3 effects task: a custom particle type with a sprite set played by age, tint from the block under the foot made paler, size and opacity ranges, rise and fade.
2. Open from the scope check: none. D337 turn lean is deferred (`ab7ee47`); per-part splashes (D339) stay in Beta.

## Rules
- Review plan edits with the lead before commit; commit locally, never push; sync the shared tabs with each plan commit.
