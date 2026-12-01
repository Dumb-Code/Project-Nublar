# Agent tooling for Blockbench cuboid models and GeckoLib clips (state at 2026-11-30)

Method note: GitHub numbers (stars, licence, push date) come from the GitHub REST API (`https://api.github.com/repos/<owner>/<repo>`), read on 2026-11-30. Source code was read through the GitHub contents API. Coverage is partial; see Gaps in each section. I ran out of research budget before checking hole-detection literature, three.js renderers beyond bb-render, and Blender MCP internals.

## 1. Blockbench 5.x automation and what changed

### Takeaway
Blockbench 5.2.4 shipped today (2026-11-30). I found no built-in batch, headless or CLI export mode in the releases or source. The only command-line behaviour I confirmed is that the desktop app opens the last argv path as a file. Built-in validator checks are plugin-style and few; the useful geometry and animation checks live in the headless MCP server, not in Blockbench.

### Cited Findings
- Release list: 5.2.4 (30 Nov 2026), 5.2.3 (28 Nov), 5.2.2 (8 Oct), 5.2.1 (21 Sep), 5.2.0 (18 Sep). Page shows no mention of CLI, headless or validator changes. — [Releases](https://github.com/JannisX11/blockbench/releases); release tags and dates confirmed through the [releases API](https://api.github.com/repos/JannisX11/blockbench/releases)
- 5.2.x animation changes that matter: IK jitter and spinning fix when a parent of the chain is animated (5.2.4); per-animator quaternion interpolation fix and bezier handle fix when one keyframe is linear (5.2.3); IK baking of pre-rotated bones fix (5.2.2); IK is toggled per animation (5.2.1); "Select Keyframes Before/After Playhead" and variable placeholder tools (5.2.0). — [Releases](https://github.com/JannisX11/blockbench/releases)
- 5.2.x Bedrock changes: Bedrock resource-pack particles and sounds load automatically (5.2.0); Bedrock block collision import (5.2.3). — [Releases](https://github.com/JannisX11/blockbench/releases)
- 5.0 beta introduced a new design, armatures and mesh deformation, splines, billboards, and breaking plugin API changes. — search summary of [Blockbench 5 Beta](https://gamefromscratch.com/blockbench-5-beta/) and [newreleases.io v5.0.0-beta.1](https://newreleases.io/project/github/JannisX11/blockbench/release/v5.0.0-beta.1) (snippets only; I did not open the full 5.0.0 notes, so the exact breaking-change list is unconfirmed)
- Desktop launch: in `js/desktop.ts` the app reads `electron.process.argv.last()` as a file path to open at startup (line 132-133 in the file I read). No other flag was found by grep for `argv`. — [js/desktop.ts](https://github.com/JannisX11/blockbench/blob/master/js/desktop.ts)
- The validator is a framework: `new ValidatorCheck(id, {condition, update_triggers, run})`, with errors and warnings capped at 100 each. Built-in checks I found: `bedrock_binding` (attachable with no bound bone), `unused_animators` (animation panel), `generated_item_model_elements` (Java block). Cube-size limit warning is in `js/validator.js`. — [js/validator.js](https://github.com/JannisX11/blockbench/blob/master/js/validator.js), [bedrock.js](https://github.com/JannisX11/blockbench/blob/master/js/formats/bedrock/bedrock.js), [animation.js](https://github.com/JannisX11/blockbench/blob/master/js/animations/animation.js)
- The web app is a file-in-URL target for the headless server: `bbmodel_web_url` makes a link that carries the file in the URL (nothing uploaded). — tool instructions of the installed `blockbench-headless` MCP server; same project as [headless README](https://raw.githubusercontent.com/jasonjgardner/blockbench-mcp-plugin/main/headless/README.md)

### Inferences
- Agents cannot batch-export through the Blockbench CLI. Automation therefore means (a) the headless file tools, (b) the live-app MCP bridge, or (c) your own Python reading the JSON.
- The built-in validator is not a gap detector. It will not flag holes at joints.

### Gaps
- Official docs for plugin API automation, GIF/video export of animations (a `lib/gif.worker.js` exists in the repo, so GIF export exists; not opened), and the full 5.0.0 notes were not read.
- I did not confirm whether any `--no-sandbox`/headless Electron route works. Unconfirmed.

## 2. GeckoLib plugin 4.x, GeckoLib 5 runtime, clip keys

### Takeaway
`post: {vector}` is valid GeckoLib 5 input and is what plugin 4.2.5 writes for split keyframes. The plugin source is MIT, lives in the Blockbench plugin repo, and was last touched 2026-04-19. I found no runtime check of clip bone names against the model (unconfirmed, not searched in the loader).

### Cited Findings
- Plugin "GeckoLib Models & Animations": version 4.2.5, MIT, authors Eliot Lash, Tslat, Gecko, McHorse; `min_version` 5.0.0, `max_version` 6.0.0; last commit to its folder 2026-04-19. — [plugins.json](https://github.com/JannisX11/blockbench-plugins/blob/master/plugins.json), [package.json](https://github.com/JannisX11/blockbench-plugins/blob/master/plugins/geckolib/src/package.json), [commits API](https://api.github.com/repos/JannisX11/blockbench-plugins/commits?path=plugins/geckolib)
- Changelog: 4.2.2 auto-creates `.png.mcmeta` for animated textures; 4.2.3 fixes model-type property save and animation import with sound keyframes; 4.2.4 keyframe icon fix; 4.2.5 "Fixed an issue where importing an existing animation.json file will cause GeckoLib frame keys to be reset". — [changelog.json](https://github.com/JannisX11/blockbench-plugins/blob/master/plugins/geckolib/changelog.json)
- Export code (`geckolibGetArray`): for a keyframe with more than one data point, it writes `{pre, post, easing}`; if pre equals post and no easing, it collapses to `{vector, easing}`; bezier writes `{vector, easing:"bezier", left, left_time, right, right_time}`; `easingArgs` added for argument easings. — [src/ts/keyframe.ts](https://github.com/JannisX11/blockbench-plugins/blob/master/plugins/geckolib/src/ts/keyframe.ts)
- Easing names in the plugin: linear, step, and ease In/Out/InOut variants of Sine, Quad, Cubic, Quart, Quint, Expo, Circ, Back, Elastic, Bounce (grep of `src/ts/easing.ts`; catmullRom listed by GeckoLib wiki, not found in my grep). — [easing.ts](https://github.com/JannisX11/blockbench-plugins/blob/master/plugins/geckolib/src/ts/easing.ts), [GeckoLib 4 changes](https://github.com/bernie-g/geckolib/wiki/Geckolib-4-Changes) ("catmullRom/smooth easing" and Bedrock animation format support)
- GeckoLib 5 runtime (package `com.geckolib`) reads each keyframe object with keys `vector`, `lerp_mode` or `easing`, `easingArgs`, `pre`, `post`; `pre` and `post` are themselves keyframe objects, and children inherit the parent's easing. A keyframe with no values, pre or post logs a warning. — [ActorBoneAnimationKeyframe.java](https://github.com/bernie-g/geckolib/blob/main/common/src/main/java/com/geckolib/loading/definition/animation/ActorBoneAnimationKeyframe.java)
- GeckoLib repo: 852 stars, MIT, pushed 2026-11-30. The GitHub Releases page is empty (releases are distributed elsewhere). — [API](https://api.github.com/repos/bernie-g/geckolib), [Releases](https://github.com/bernie-g/geckolib/releases)
- Wiki: the "Making Your Models (Blockbench)" page covers plugin install and easing curves; wiki pages have no Geckolib 5 format page except render layers. No validation page. — [wiki repo](https://github.com/bernie-g/geckolib/wiki), cloned file list read locally

### Inferences
- Plugin 4.2.5 round-trips `pre`/`post` and does not strip them, consistent with the lead's note. A scripted check can parse `pre`/`post` as nested keyframes and treat `post.vector` as the value after the time.
- Loop continuity checks must read the `post` value at the last key, not `vector`.

### Gaps
- GeckoLib 5 bone-name validation between model and clips: not found, not searched in `loading/`. Unconfirmed; write your own check (see section 5).
- Known export bugs beyond the changelog: I did not read the issue tracker.

## 3. Blockbench MCP servers and skills

### Takeaway
Your two installed servers are one project (jasonjgardner). The only real alternative is sosadly/blockbench-mcp, which has useful animation preview tools but also plugin install and code-run capability. Neither was independently evaluated that I could find.

### Cited Findings
| Project | Publisher | Stars | Licence | Last push | Notes |
|---|---|---|---|---|---|
| blockbench-mcp-plugin | jasonjgardner | 649 | GPL-3.0 | 2026-11-07 | Desktop plugin (HTTP, port 3000) plus headless stdio server. `risky_eval` runs any JS and can be disabled in settings; no authentication on the port; loopback only by default. Headless needs Node and a mandatory `--root`. Repo has a `benchmarks/` harness (162 trials, 9 models) but I did not read results. |
| blockbench-mcp-project | jasonjgardner | 30 | Apache-2.0 | 2026-09-26 | Example prompts and agent skills |
| sosadly/blockbench-mcp | sosadly | 103 | MIT | 2026-11-07 (release v1.10.1 on 2026-10-16) | MCP server plus Blockbench plugin. Tools seen in `src/tools.ts`: request_review, ask_user, get_reference, find_references, load_reference, compare_reference, get_texture, analyze_animation, preview_animation, screenshot, screenshot_views, inspect_model. Search summary says it can install plugins; not confirmed in code I read. Has a `skills/` folder. |
| enfp-dev-studio/blockbench-mcp | enfp-dev-studio | 34 | MIT | 2026-11-25 | Socket plugin plus Node server; README itself warns it executes code in Blockbench |
| others (zkonikishi, Ru1n-dev, ...) | various | 0-5 | mixed | mixed | Not evaluated |

Sources: [jasonjgardner repo API](https://api.github.com/repos/jasonjgardner/blockbench-mcp-plugin), [README](https://github.com/jasonjgardner/blockbench-mcp-plugin), [benchmarks README](https://github.com/jasonjgardner/blockbench-mcp-plugin/tree/main/benchmarks), [sosadly API](https://api.github.com/repos/sosadly/blockbench-mcp), [tools.ts](https://github.com/sosadly/blockbench-mcp/blob/main/src/tools.ts), [enfp-dev-studio](https://github.com/enfp-dev-studio/blockbench-mcp), [search listing](https://github.com/search?q=blockbench+mcp&type=repositories).

Install commands (from the jasonjgardner README): desktop plugin URL `https://jasonjgardner.github.io/blockbench-mcp-plugin/mcp.js`; headless `claude mcp add bbmodel --transport stdio -- npx -y github:jasonjgardner/blockbench-mcp-plugin --root /path/to/models`. Verdict: installed pair = solid basis for headless file work; the live-app server = trial only while `risky_eval` is on (turn it off).
sosadly: verdict trial only; read `analyze_animation` and `preview_animation` source before use. enfp-dev-studio: no (code execution by design, small).

### Inferences
- The `npx github:` install pulls unpinned code; pin a commit or version (your setup pins v1.10.1 for the sosadly-style tag; the jasonjgardner install line shown has no pin).

### Gaps
- Independent evaluations: none found. Benchmark results in jasonjgardner `benchmarks/results` not read.
- I did not read the full tool list of the live-app plugin; geckolib easing listing tool exists in your session (`geckolib_list_easings`).

## 4. Libraries and renderers

### Takeaway
The best faithful non-app renderer I found is the headless server's WebGPU renderer (port of bb-render, using the three and three-blockbench packages). It draws still frames only, PNG textures only, and the lead's pain (one default texture on entity formats) is a likely limit.

### Cited Findings
- `bbmodel_render` / `bbmodel_contact_sheet`: built-in WebGPU renderer, a trimmed port of bb-render; needs Node 23.6+ and a GPU; first run downloads about 130 MB (three, three-blockbench, Dawn); stills only; PNG textures only; textures outside the roots are skipped with a warning. — [headless README](https://raw.githubusercontent.com/jasonjgardner/blockbench-mcp-plugin/main/headless/README.md)
- `bbmodel_validate` checks: broken outliner, slivers, block-size limits, floating parts, parts passing through each other, broken left/right symmetry, plus GeckoLib rules on GeckoLib models; `self_test` proves each check still fires. `bbmodel_validate_animations` samples each clip and flags parts sinking into the ground or limbs detaching from their parent; it uses numeric keyframes only, treats bezier as straight, skips Molang channels and lists both omissions. `bbmodel_sample_pose` returns bone positions and bounds at a time. — same README
- Other repos: Hoodgail/three-blockbench (2 stars, pushed 2026-10-29, no licence in listing); Bkm016/bbmodel-preview (3 stars, MIT, Windows thumbnails, Rust); EaseCation/blockbench-bbmodel-text (2 stars, MIT). Not evaluated. — [repo search](https://github.com/search?q=bbmodel&type=repositories)
- Mojang/bedrock-samples: 1,843 stars, licence NOASSERTION, pushed 2026-11-20; reference Bedrock files. — [API](https://api.github.com/repos/Mojang/bedrock-samples)

### Inferences
- For pass/fail numeric checks, script your own Python on the `.geo.json` and `.animation.json` (pure JSON, no renderer needed); use the WebGPU render only for looks.
- The renderer faithful-to-game question is unanswered: no comparison with in-game screenshots was found. Keep your in-game screenshot tool as ground truth.

### Gaps
- No Python library for `.bbmodel`/Bedrock animation read-write was found in my search (search "bedrock geometry animation python" returned nothing). The `gh search` for "bedrock model renderer" and "bedrock animation json" also returned nothing relevant. Unconfirmed that none exists.
- No hole/gap detection tool or paper for box rigs found (not searched beyond the validator's "parts passing through each other"; gap detection is unconfirmed).

## 5. Scriptable animation checks

### Takeaway
Everything below is simple JSON and vector maths that an agent can run with a small script; I found no published tool for it. The headless server covers only ground sink and detached limbs.

### Cited Findings
- Covered by `bbmodel_validate_animations`: ground sink, detached limbs; Molang channels skipped. — [headless README](https://raw.githubusercontent.com/jasonjgardner/blockbench-mcp-plugin/main/headless/README.md)
- GeckoLib key format that a parser must handle: `vector`, `lerp_mode`/`easing`, `easingArgs`, nested `pre`, `post`. — [ActorBoneAnimationKeyframe.java](https://github.com/bernie-g/geckolib/blob/main/common/src/main/java/com/geckolib/loading/definition/animation/ActorBoneAnimationKeyframe.java)

### Inferences
Proposed checks (my design, not from a source):
1. Bone names: every key in `animations.*.bones` exists in the geo `bones` list.
2. Keyframe time greater than `animation_length`.
3. Loop: for `loop: true` clips, value at 0 equals value at the last key (use the `post` value if present), per bone and channel.
4. Rotation jump: successive rotation keys differing by more than 180 degrees on any axis.
5. Foot slide: evaluate foot world position over the stance phase; compare with root motion speed.
6. Joint gap: for each parent/child cube pair in the geo, sample poses from `bbmodel_sample_pose` or your own forward-kinematics; compute minimum distance between the two boxes (oriented boxes, separating-axis distance) and flag above a threshold (for example 0.01 block). Intersections: negative distance. Run at key times and 4 in-between samples.
7. Joint limits: per-bone min/max rotation table from the lead; flag keys outside.

### Gaps
- Published tools or papers for hole detection on box rigs: none found.

## 6. Blender routes

### Takeaway
Mcblend is current (v13.0.0 for Blender 5.2, 2026-08-30) and MIT, but exports Bedrock animations, not GeckoLib `pre`/`post` keys. Headless use on Windows unverified.

### Cited Findings
- Nusiq/mcblend: 122 stars, MIT, pushed 2026-09-12. Releases: v13.0.0 for Blender 5.2 (2026-08-30), v12.1.0 for Blender 4.5 (2026-06-12). README: Blender 5.2 plugin; exports and imports Bedrock models, exports animations, generates UV maps. — [API](https://api.github.com/repos/Nusiq/mcblend), [README](https://github.com/Nusiq/mcblend), [releases API](https://api.github.com/repos/Nusiq/mcblend/releases)
- Blender MCP servers: bpy-dev/blender-mcp (102 stars, GPL-3.0, pushed 2026-11-26), sandraschi/blender-mcp (70, MIT, 2026-11-20), seehiong/blender-mcp-bridge (143, MIT, 2026-09-13). Not opened. — [search](https://github.com/search?q=blender+mcp&type=repositories)

### Inferences
- Blender route is for IK baking: bake to keys in Blender, export Bedrock animation with mcblend, then convert to GeckoLib. The conversion step has no tool I verified. Blender MCP servers typically run Python in Blender, which is a code-execution risk (unconfirmed for these three).

### Gaps
- Install command for mcblend, headless (`blender -b`) use on Windows, IK bake workflow: not checked.
- ssyyhhrr/geckolib-animation-converter (2 stars, Python, pushed 2026-11-08) appeared in search; not evaluated. — [search](https://github.com/search?q=geckolib+animation+converter&type=repositories)

## 7. Evidence on AI agents producing keyframe animation

### Takeaway
I found no measured evidence for AI agents animating blocky rigs. Related academic work targets human motion and faces.

### Cited Findings
- "How Much Do Large Language Models Know about Human Motion?" has an LLM plan poses per body part and a mapper turns the plan into Unity code. — [arXiv 2505.21531](https://arxiv.org/html/2505.21531v2)
- T2MBench: out-of-distribution text-to-motion benchmark with LLM-based evaluation; not LLM-authored keyframes. — [arXiv 2602.13751](https://arxiv.org/html/2602.13751)
- KeyframeFace: facial keyframe dataset (2,100 scripts). — [arXiv 2512.11321](https://arxiv.org/abs/2512.11321)
- jasonjgardner repo has a benchmark harness for modeling agents (asset quality and task completion). Results not read. — [benchmarks](https://github.com/jasonjgardner/blockbench-mcp-plugin/tree/main/benchmarks)

### Inferences
- The lead's 20-version drink clip is the only local evidence. The checks in section 5 before any human look are the best-supported way to cut iterations, but no source measures that.

### Gaps
- Evidence on pose references, key-pose-first workflow and automated pre-checks for agent animation: none found.
