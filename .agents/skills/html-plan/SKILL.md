---
name: html-plan
description: "Render a plan, report or design spec as one interactive HTML page with claims, diagrams, code excerpts and decision questions that collect the reader's answers and comments. Use when the user asks to review, reformat or present a project plan (the Beta and Release plans, a chunk plan), a report or a design spec as one interactive HTML page, or says html-plan."
---

# html-plan

> Rebuilt on 2026-12-25 from the packed plan page in this repository, because the original skill
> files were not in the repository. `htmlplan.css` and `htmlplan.js` were extracted unchanged from
> that page. `pack.py` is a re-implementation of the original `pack.mjs`.

The page is plain HTML with `<doc-*>` elements. `htmlplan.js` draws them in the browser. The reader
opens claims, answers decisions, comments on anything, then presses **Respond** and **Copy
response** and pastes the Markdown back into the chat. Nothing is sent from the page.

## When to use it

- The user asks to review, reformat or present a plan, chunk plan, report or design spec as one
  interactive page.
- The lead must make several decisions, and each one needs its evidence beside it.

Do not use it for a short answer in chat.

## Workflow

1. Read the document to render, and check in the repository each fact that the page will show.
2. Write the source page beside that document, with the same name and `.html`
   (`docs/superpowers/plans/<name>.html`).
3. Use this skeleton. Link the two asset files by a relative path to this folder, or copy them
   beside the page. `pack.py` accepts either, and always inlines the copies beside `pack.py`.

```html
<!doctype html>
<html lang="en">
<meta charset="utf-8">
<title>Short Plan Name</title>
<link rel="stylesheet" href="htmlplan.css">
<script src="htmlplan.js" defer></script>
<body>
<header>
  <h1>Short plan name</h1>
  <doc-changes new="2" changed="3"></doc-changes>
  <details class="thread"><summary>Why · 1 request</summary>
    <doc-quote via="prompt" from="the lead">The lead's own words, copied exactly.</doc-quote>
  </details>
</header>
<main>
<doc-plan>
  <doc-claim>
    <p>One short sentence that states the first claim.</p>
    <doc-claim>
      <p>A smaller claim that supports it.</p>
      <doc-note tone="info">The evidence.</doc-note>
    </doc-claim>
  </doc-claim>
  <doc-claim aux="scope">
    <p>Not changing: what stays as it is.</p>
    <ul><li>One item.</li></ul>
  </doc-claim>
</doc-plan>
</main>
</body></html>
```

4. Pick the element that carries the point. Use none where a sentence is enough.

| Point to show | Element |
|---|---|
| Parts and what passes between them | `doc-flow` |
| Order of messages | `doc-seq` |
| States and events | `doc-machine` |
| Which calls a change adds or removes | `doc-calls` |
| Files and folders | `doc-tree` |
| Data shape | `doc-schema` |
| Real code or a diff | `doc-code` with `src` and `lines`, plus `doc-pin` |
| A screen or terminal that does not exist yet | `doc-mock` |
| A real screenshot | `doc-shot` |
| Text the reader must rewrite | `doc-draft` |
| An open decision | `doc-ask` |

5. Put each open decision of the lead in a `doc-ask` with its own `id`, inside the claim it
   belongs to. Check the recommended option in advance; the page labels it "Suggested". Do not
   decide for the lead in the text.
6. Pack it, from any folder:

```bash
python3 <this folder>/pack.py page.html            # writes page.packed.html
python3 <this folder>/pack.py page.html -o out.html --root <repo root>
```

   Paths in `src=` and `@ file:line` start at the repository root. Image paths start at the page.
   An unpacked page shows **no** code for `doc-code src=`, so always check the packed page.
7. Open the packed page in a browser. Check that the console has no error or warning, that no red
   error box shows, and that each diagram drew. Look at it in a narrow window too.
8. Give the user the packed file. When the response comes back, treat the `>` lines and diffs as
   feedback on the plan.

## Writing rules

- One claim for each `doc-claim`, as one short sentence in its first `<p>`. Put the evidence under it.
- A reader who opens nothing must understand the plan from the top-level claims.
- Plain, simple English. Short sentences. Sentence case. No label line above the title.
- Say what is not known, in a `doc-note tone="risk"` or `tone="warn"`.
- Label invented material: `title="... · sketch"`. Never present a sketch as real output.
- Quote the lead exactly in `doc-quote`. Do not tidy the words.
- Note tones: `info` (default) fact, `warn` caution, `risk` danger or unknown, `ok` confirmed,
  `idea` suggestion.
- End with an `aux="scope"` claim that lists what does not change.

## Reference

[REFERENCE.md](REFERENCE.md) has each element, attribute and mini-language. Read it before you
write a diagram, a call tree, a machine or a `doc-ask`.

A complete example page: `docs/superpowers/plans/2026-12-01-agent-rules-and-quality-gates-plan.html`.
