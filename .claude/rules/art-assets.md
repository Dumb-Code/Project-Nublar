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
- Every agent that makes, snaps or judges art (Claude, Codex, a subagent, the controller itself) follows `docs/minecraft-art-style-guide.md`. Read it before the first pixel. Every art brief and every Codex art prompt names the guide by path, says "follow it; it wins over this prompt where they differ", and asks for a pass or fail line per guide check (colour count, outline from the own ramp, shading, fill and margins, context picture at GUI scales 1 to 4). A draft that fails a check is not shown to the lead.
