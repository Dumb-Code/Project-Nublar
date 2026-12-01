# Image generation and editing routes for Project Nublar sprite drafts (as of 2026-11-30)

Scope note: excluded as already reviewed 2026-11-27: MOSS-Image 16x16 LoRA, FLUX.2 klein pixel LoRA, SpriteKiln on ComfyUI, PixelLab, Antigravity CLI image tool, SpriteCook (paid). I did not check "what changed since 27 Nov" in depth: the only dated item I found is Codex CLI 0.172.0 (2026-11-24), which is before that date. Nothing I fetched is dated after 27 Nov 2026 (unconfirmed that nothing changed).
Tool-call note: several fetches timed out (minecraft.net EULA, minecraft.net usage guidelines, a Minecraft article). Those items are marked unconfirmed.

## 1. OpenAI Codex CLI: built-in image generation on a ChatGPT plan

### Takeaway
Codex has a built-in image generation skill, `$imagegen`, using `gpt-image-2`, billed against the normal Codex plan limits (no API key needed for the built-in tool). It is documented for interactive use; whether `codex exec` headless saves the PNG is NOT confirmed by OpenAI docs and one community source says it does not. Native transparency is not supported by gpt-image-2; a chroma-key workaround is needed. Verdict: trial only (test headless on this machine first).

### Cited Findings
- Built-in image generation uses `gpt-image-2`; in the CLI, include `$imagegen` in the prompt to call the skill explicitly. The docs page lists no config flag to turn it on, and says nothing on headless, save path, size or transparency. — [OpenAI image generation doc](https://learn.chatgpt.com/docs/image-generation.md)
- Reference images: attach with `-i` / `--image` in the CLI. — [same page](https://learn.chatgpt.com/docs/image-generation.md)
- Usage: "counts toward your general Codex usage limits"; image generations use included limits "3-5x faster on average" than similar turns without images. — [same page](https://learn.chatgpt.com/docs/image-generation.md); [pricing](https://learn.chatgpt.com/docs/pricing.md)
- Plan: after included limits are used, image generation draws from credits (paid; do not let this happen). With an API key, API pricing applies instead. No separate image-specific limit is listed. Image generation is not available on Free. Pro plans are listed at $100/$200/$500 per month; Pro "currently has no five-hour limit", weekly limits may still apply; no number is given for the $200 tier. — [pricing](https://learn.chatgpt.com/docs/pricing.md)
- Skill source (openai/skills imagegen): "Use the built-in `image_gen` tool by default for all normal image generation and editing requests." The CLI fallback `scripts/image_gen.py` needs `OPENAI_API_KEY` and the agent must "Never switch to CLI fallback automatically." — [SKILL.md](https://github.com/openai/skills/blob/main/skills/.system/imagegen/SKILL.md) (read via summarising fetch, not raw text)
- Built-in edit: "Built-in edit mode is for images already visible in the conversation context"; for a local file, load it first with `view_image`; "Do not promise arbitrary filesystem-path editing through the built-in tool." Masks, quality and `input_fidelity` belong to the CLI (API-key) path. — [SKILL.md](https://github.com/openai/skills/blob/main/skills/.system/imagegen/SKILL.md)
- Save path: built-in output goes under `$CODEX_HOME/generated_images/` (usually `~/.codex/generated_images/`); the skill is told to move project assets into the workspace. — [SKILL.md](https://github.com/openai/skills/blob/main/skills/.system/imagegen/SKILL.md); [Vaughan, 2026-04-27](https://codex.danielvaughan.com/2026/04/27/codex-cli-image-generation-gpt-image-2-visual-development-workflows/) (third party)
- Sizes: gpt-image-2 stable up to 2K, aspect 3:1 to 1:3, up to 10 images per call (third party, not OpenAI doc). Always a large image; a 16x16 sprite needs a downscale step. — [Vaughan](https://codex.danielvaughan.com/2026/04/27/codex-cli-image-generation-gpt-image-2-visual-development-workflows/)
- Transparency: third party says gpt-image-2 rejects `background=transparent`; workaround is a flat `#00ff00`/`#ff00ff` background plus the bundled `remove_chroma_key.py`; skill may offer gpt-image-1.5 but asks first. The OpenAI skill text I got lists a "background-extraction" use case but no built-in transparency workflow. — [Vaughan](https://codex.danielvaughan.com/2026/04/27/codex-cli-image-generation-gpt-image-2-visual-development-workflows/); [SKILL.md](https://github.com/openai/skills/blob/main/skills/.system/imagegen/SKILL.md)
- Headless: the official non-interactive page does not mention image generation. — [non-interactive doc](https://learn.chatgpt.com/docs/non-interactive-mode.md). Community wrappers say driving the built-in tool via `codex exec` works with no API key and the PNGs appear in `$CODEX_HOME/generated_images/` (diff the folder before and after); one skill page claims the opposite (headless calls the tool but never writes the PNG). — search result summary, see [skillselion codex-imagegen](https://skillselion.com/skills/giulioco/skills/codex-imagegen), [codex-image-gen PyPI](https://pypi.org/project/codex-image-gen/) (pages not opened individually; unconfirmed)
- Changelog: Codex CLI 0.172.0 is dated 2026-11-24; 0.171.0 (2026-11-20) "Add sidebar image previews and present generated images after answers". The changelog page was only half read (first 100,000 of 218,490 characters), so other image entries may exist. — [changelog](https://learn.chatgpt.com/docs/changelog)
- A forum thread titled "Codex app forcing me to pay for and use an api key for imagegen" exists (not opened). — [thread](https://community.openai.com/t/codex-app-forcing-me-to-pay-for-and-use-an-api-key-for-imagegen/1374122)

### Inferences
- Run: `codex exec "$imagegen <prompt>; save the file to <path>"` with `OPENAI_API_KEY` UNSET (an API key would switch to paid billing). Then check `~/.codex/generated_images/<session>/` for the PNG and copy it by script. This is the plan to test; it is not proven.
- For a reference or edit of existing art: the built-in path needs the image in context (`-i file`), so style references work; precise mask inpaint does not (API-key path only, excluded).
- Prompt for a flat magenta/green background, then key it out by code.

### Gaps
- No official statement that `codex exec` saves images headless.
- No documented Pro-tier image cap or per-image cost in plan units.
- The config flag name (if any) for imagegen is not documented in what I read.

## 2. Claude Code / Claude subscriptions: native image generation

### Takeaway
None. Anthropic says Claude does not generate photos or illustrations. It can build diagrams, charts and visuals with HTML/SVG, and read images. Verdict for sprite drafts: no (code-drawn only).

### Cited Findings
- "Claude doesn't generate photos or illustrations the way image-generation tools do"; it can make diagrams, charts and interactive visuals with HTML and SVG (beta on web/desktop). — [Anthropic support](https://support.claude.com/en/articles/9002504-can-claude-produce-images)
- Claude Code image generation needs an external MCP server, skill or API (third-party guides); feature requests for a built-in tool exist. A claudeissues.com entry was reported "closed as resolved in March 2026" but I found no confirmation that a native tool shipped. — [claude-code issue 35893](https://github.com/anthropics/claude-code/issues/35893); [feature request](https://claudeissues.com/issue/22618-feature-built-in-image-generation-for-ui-mockups-assets-and-visual-content) (search result only, not opened)
- Bridging Codex imagegen into Claude Code as skills is documented by community authors. — [DEV post](https://dev.to/kinggyusuh/bridging-codexs-imagegen-tool-into-claude-code-as-codex-image-skills-5d72); [DEV post 2](https://dev.to/leeguoo/let-claude-code-generate-images-with-your-chatgpt-subscription-no-api-key-1fbp) (not opened)

### Inferences
- The controller route (Claude Code starts `codex exec`) is the only subscription route for generated raster images.

### Gaps
- Could not rule out a very recent Anthropic announcement; the support page is the only first-party source.

## 3. OpenAI terms for generated images in a distributed mod

### Takeaway
Consumer terms: you own the Output as far as law permits, and OpenAI assigns its rights. Other users may get similar output. No explicit commercial-use clause in the consumer terms I read. Copyrightability of AI output is a separate legal question.

### Cited Findings
- "You own the Output" as between you and OpenAI, "to the extent applicable law permits"; OpenAI assigns "all our right, title, and interest, if any, in and to Output"; not extended to other users' output or Third Party Output; "other users may receive similar output". Restrictions: no representing Output as human-generated when it was not; no using Output to build competing models; no automatic or programmatic extraction of Output. — [OpenAI terms of use (row)](https://openai.com/policies/row-terms-of-use/)
- Commercial use is not spelled out in the consumer terms; business use falls under separate Business Terms. — [same](https://openai.com/policies/row-terms-of-use/)
- A Microsoft Q&A community answer says DALL-E images are not copyrightable without a human author; this is not an OpenAI statement and is unconfirmed legally. — [Microsoft Q&A](https://learn.microsoft.com/en-us/answers/a/1601462)

### Inferences
- "Not representing output as human-generated" matters if the mod credits or marketing say "hand-drawn". Disclose in credits.
- "Programmatic extraction" is a possible friction point for scripted `codex exec` generation; unconfirmed whether OpenAI treats Codex use this way. I did not find a Codex-specific image-output clause.

### Gaps
- Did not find a ChatGPT-plan/Codex-specific usage-rights page. I did not read the OpenAI usage policies page.

## 4. Local routes on Windows (consumer GPU)

### Takeaway
Realistic and licensed: Z-Image-Turbo (Apache 2.0, 6B, ~16 GB), FLUX.2 klein 4B (Apache 2.0, ~13 GB), Qwen-Image family Apache LoRAs, SDXL with an Apache 16x16 icon LoRA. None produce true 16x16 output; all need a downscale/snap step. Verdict: trial only. Pixel-art quality on Z-Image/Qwen is mixed.

### Cited Findings
- ComfyUI portable: extract the 7z, run `run_nvidia_gpu.bat` (CUDA 13.0 build for modern RTX), UI at http://127.0.0.1:8188; manual: `.\python_embeded\python.exe -s ComfyUI\main.py --windows-standalone-build`; page gives no VRAM spec and does not cover API/headless use. — [ComfyUI docs](https://docs.comfy.org/installation/comfyui_portable_windows)
- FLUX.2 klein 4B: Apache 2.0, about 13 GB VRAM, 4 steps at 1024x1024 in diffusers (`Flux2KleinPipeline`, `enable_model_cpu_offload()`), "under a second" on strong hardware, text-to-image plus multi-reference edit. FLUX.2 klein 9B is under the FLUX Non-Commercial License (do not use). — [HF model card](https://huggingface.co/black-forest-labs/FLUX.2-klein-4B)
- Z-Image-Turbo: Apache 2.0, 6B, "fits 16G VRAM consumer devices", 8 NFEs (`num_inference_steps=9`), guidance 0.0. — [HF model card](https://huggingface.co/Tongyi-MAI/Z-Image-Turbo)
- Z-Image notes (one Mac M1 Max tester): Turbo BF16 ~20 GB (Q4 ~6 GB, untested), Turbo ~75 s per image on M1 Max (not a Windows GPU figure); needs the Comfyui-ZiT-Lora-loader node (standard loader has "zero effect"); do not use `--fp16-vae` (black output); pixel LoRA works in txt2img but img2img failed to give pixel art; Z-Image-Edit unreleased as of April 2026. — [lilting.ch](https://lilting.ch/en/articles/z-image-pixel-art-conversion)
- Pixel LoRAs with Apache 2.0: `artificialguybr/PIXELART-REDMOND-QWENIMAGE` (base Qwen/Qwen-Image-2512, triggers "Pixel Art, PixArFK", general retro/8-16 bit game assets) — [HF](https://huggingface.co/artificialguybr/PIXELART-REDMOND-QWENIMAGE/blob/main/README.md). `lizozom/pixel-icon-lora-sdxl`: LoRA Apache-2.0, base SDXL base 1.0, trained on 522 hand-made 16x16 icons upscaled 32x to 512x512 ("Training data is not published"; derived from a third party's artwork), trigger `yotoicon`, generate 512x512, ~30 steps, guidance 7, LoRA scale 0.6-0.8, sample each 32px block centre to get the 16x16 icon. — [HF](https://huggingface.co/lizozom/pixel-icon-lora-sdxl)
- Other pixel LoRAs seen in search, licences unconfirmed or not compatible: Qwen pixel-portrait LoRA (creativeml-openrail-m), a FLUX.1 [dev] pixel LoRA (non-commercial), Z-Image Turbo pixel LoRAs (licence not shown). — [search listing](https://huggingface.co/svntax-dev/pixel_portrait_lora_v1-lora)
- Model-licence roundups disagree on dates and VRAM (one page is dated "2027"); check each card. Qwen-Image 2.0 is reported API-only by one source, unconfirmed. — [invideo licence matrix](https://invideo.io/blog/open-source-image-models-licenses/); [andrew.ooo](https://andrew.ooo/answers/best-open-weight-image-generation-models-2026-ranked/)

### Inferences
- The lizozom SDXL LoRA is the only local route found that is built around a 16x16 grid. Two traps: SDXL base weights use the CreativeML OpenRAIL++-M licence (not read in this session; unconfirmed), and the LoRA is trained on an undisclosed third party's art, so style and copy risk is unknown. Same Apache label does not clear the training data.
- Agents cannot drive ComfyUI headless from this doc; a diffusers script is simpler for automation. VRAM on the lead's GPU is unknown, so klein 4B (13 GB) or SDXL (small) are the safest first trials.

### Gaps
- No Windows generation-time benchmarks found. No check of ComfyUI API-mode docs. Licence texts of SDXL and Qwen-Image base not opened.

## 5. Deterministic generated-image to pixel-art tools

### Takeaway
Three MIT tools, all scriptable. Best fit: `proper-pixel-art` (Python CLI `ppa`) and Sprite Fusion Pixel Snapper (Rust CLI, supports a fixed palette). Verdict: solid basis for the snap step.

### Cited Findings
- proper-pixel-art (KennethJAllen): MIT; 615 stars; `pip install proper-pixel-art` or `uvx --from proper-pixel-art ppa <input>`; example `ppa blob.png -c 16 -s 25`; options `-c` palette size, `--color-method dominant|palette`, `-t` transparent background, `-s` upscale each pixel, `-w` manual pixel width; auto pixel-size detection via edge lines and colour-variance check; "performs well for images that are already approximately aligned to a grid"; palette `-c` needs tuning; PyAV ships a GPL FFmpeg build (matters only for video/redistribution of the tool). — [GitHub](https://github.com/KennethJAllen/proper-pixel-art)
- Pixel Snapper (Hugo-Dz / Sprite Fusion): MIT; 3.6k stars; `spritefusion-pixel-snapper <INPUT> <OUTPUT> [COLOR_COUNT] [--pixel-size N] [--palette HEX,...]`; batch on a directory; default 16 colours; Rust, needs Rust and Git to build. — [GitHub](https://github.com/Hugo-Dz/spritefusion-pixel-snapper); [Korben review](https://korben.info/en/pixel-snapper-fix-ai-pixel-art.html) (not opened)
- unfake.js (jenissimo): MIT; browser/WASM library plus native CLI (`detect`, `snap`, `downscale`, `quantize`, fixed palettes, reserved chroma colour, JSON manifest); scale detection runs/edge, downscale dominant/median/mode/mean, libimagequant, morph/jaggy cleanup, alpha binarisation; no CLI syntax or Node usage documented in the README. — [GitHub](https://github.com/jenissimo/unfake.js)
- Others named in search, not checked: perfectPixel, spritegrid, DeAI PixelKit (Aseprite). — [search results](https://pypi.org/project/proper-pixel-art/)

### Inferences
- Two-step plan: draft at 512-1024 px (aligned grid), `ppa -w <32> ...` or Pixel Snapper with `--pixel-size`/`--palette` set to the mod's palette, then a code step for exact 16x16 crop, key-colour to alpha and palette check. Forcing the known grid size is safer than auto-detection at 16x16.

### Gaps
- No quality benchmark for 16x16 targets. Licence of dependencies not audited. Commit dates not shown.

## 6. Known quality limits

### Takeaway
Diffusion models have no concept of a pixel grid or fixed palette; fixes come from post-processing. No published head-to-head comparison for game icons found. Consistent light direction and vanilla Minecraft style are not documented anywhere I found.

### Cited Findings
- "AI has no idea what a pixel is": pixel grid inconsistent, fake blended pixels, large near-duplicate palettes, naive nearest-neighbour downscale is messy; some outputs "too messy or painterly" for automation. No model comparison. — [jenissimo, DEV](https://dev.to/jenissimo/how-to-tame-your-ai-pixel-art-3pk5)
- The lizozom card reports grid-16 spread of 6-15 for its LoRA versus 23-99 for base plus an off-the-shelf pixel LoRA (lower is flatter) — author's own metric. — [HF](https://huggingface.co/lizozom/pixel-icon-lora-sdxl)
- Z-Image pixel LoRA i2i did not hold the source image; txt2img worked. — [lilting.ch](https://lilting.ch/en/articles/z-image-pixel-art-conversion)

### Inferences
- Expect: shape/concept drafts are usable; matching the existing palette, light direction and Minecraft's dithering-free shading needs the code snap plus human or reference-conditioned review. A reference via `-i` can steer style but is not a guarantee.

### Gaps
- Nothing on Minecraft-style adherence, light direction or independent comparisons.

## 7. Risks and Minecraft rules

### Takeaway
Main risks: style drift, near-copies of vanilla or other mods' textures, and non-commercial weights. I could not open Mojang's EULA or usage guidelines (timeouts), so what they say about AI assets is unconfirmed.

### Cited Findings
- Via search snippets only: the EULA defines Mods as original creations that do not contain a substantial part of Mojang's copyrightable code or content, and warns the Usage Guidelines can change; no AI-specific text appeared in any result. — [EULA](https://minecraft.net/eula) (search snippet, fetch failed); [Mojang article](https://www.minecraft.net/en-us/article/minecraft-eula-and-commercial-usage-guidelines-updates) (fetch failed)
- A third-party clause tracker's UGC page for the Usage Guidelines had no mod text and no AI mention. — [ConductAtlas](https://conductatlas.com/platform/minecraft/minecraft-usage-guidelines/user-generated-content-and-modification-permissions/)
- Non-commercial traps confirmed on model cards: FLUX.2 klein 9B, FLUX.1 dev LoRAs. — [klein 4B card](https://huggingface.co/black-forest-labs/FLUX.2-klein-4B)

### Inferences
- Do not feed vanilla Minecraft textures as references to a generator without checking the "substantial part of our content" wording; a near-copy of a vanilla sprite would be a risk. Use project art as references only after checking the EULA text yourself.

### Gaps
- Official EULA/usage-guidelines text on AI assets: not read. Needs a direct re-fetch.
