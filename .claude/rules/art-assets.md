---
paths:
  - "common/src/main/resources/assets/projectnublar/textures/**"
  - "common/src/main/resources/assets/projectnublar/geckolib/models/**"
  - "**/*.bbmodel"
  - "**/*.png"
  - "docs/plan/art-list.md"
  - "tools/concept-render/**"
  - "tools/dcm2bb/**"
---

# Art assets

- Agents make only GUI sprites (D310), effect art (D330), joint-fix mock-ups on model copies (D332, into the mod only after the lead approves) and clips the lead gives them row by row (D331). Effect art is particle sprites, footprints, species texture overlays, and crops or recolours of existing art. Never make significant new art from scratch (models, item and block textures, new screen art) unasked. The Art list's "Agent makes it" rows plus the rows the lead assigns are the full list.
- Before any art brief, find what the lead already picked or approved for that row: the Art list row, the package ledger, `build/codex-art-trial/`, `build/concept/`, `build/art/` and the sessions that worked on it (search the transcripts for the row's file name). A pick is built, not redrawn. Write every pick into the package ledger the same day.
- Brief Codex the way that worked (job H, 2026-11-30): give it the nearest real sprites as the design base (for an item, the vanilla sprite of the same kind and its variants, e.g. `bundle.png`, `bundle_open_front.png`, `bundle_open_back.png`), tell it to study them pixel by pixel and build the new sprite FROM that design language, name the faults of the rejected tries, and ask for a few variants that differ from the vanilla sprite by colour and one shape feature. Never ask for "different kinds" of the object, and never push it away from the vanilla shape with overlap caps.
- `docs/minecraft-art-style-guide.md` is the check list, not the design brief: every art brief names it, and the maker and a fresh Opus judge answer its checks pass or fail. A draft that fails a check is not shown to the lead.
