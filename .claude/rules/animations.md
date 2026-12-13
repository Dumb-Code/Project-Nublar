---
paths:
  - "common/src/main/resources/assets/projectnublar/geckolib/**"
  - "**/*.animation.json"
  - "**/*.bbmodel"
  - "common/src/main/java/**/entity/**"
  - "docs/plan/**"
  - "docs/superpowers/plans/**"
---

# Animations

- Never write code, tests, plan rules or questions for an animation clip that does not exist; check the clip files first (`common/src/main/resources/assets/projectnublar/geckolib/animations/entity/<species>.animation.json`).
- Agents make no new clips (lead, 2026-12-12, D331). The artist makes every new clip. Do not plan, brief or start an agent clip in Blender or Blockbench. Agents may still fix existing clips with no new motion (bone renames, static keys, keys past the end, hold clips) and export or convert clips that exist.
- The agent-made Gallimimus `drink` stays in the mod as a placeholder until the artist replaces it.
- Blockbench 5.2.2 runs the GeckoLib plugin "GeckoLib Models & Animations" 4.2.5 (since 2026-11-03). It opens the mod's `post: {vector}` clip keys and exports them again with no change.
