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
- Blockbench 5.2.2 runs the GeckoLib plugin "GeckoLib Models & Animations" 4.2.5 (since 2026-11-03). It opens the mod's `post: {vector}` clip keys and exports them again with no change.
