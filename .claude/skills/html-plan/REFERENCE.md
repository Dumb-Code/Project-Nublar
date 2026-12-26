# htmlplan reference

Read from `htmlplan.js` and `htmlplan.css` on 2026-12-25. "Unclear" marks what the code does not
settle. Examples are taken from or modelled on
`docs/superpowers/plans/2026-12-01-agent-rules-and-quality-gates-plan.html`.

## Contents

[Page](#page) · [Common rules](#common-rules) · [doc-plan and doc-claim](#doc-plan-and-doc-claim) ·
[doc-note](#doc-note) · [doc-quote](#doc-quote) · [doc-changes](#doc-changes) · [doc-flow](#doc-flow) ·
[doc-seq](#doc-seq) · [doc-machine](#doc-machine) · [doc-calls](#doc-calls) · [doc-tree](#doc-tree) ·
[doc-schema](#doc-schema) · [doc-code and doc-pin](#doc-code-and-doc-pin) · [doc-mock](#doc-mock) ·
[doc-shot](#doc-shot) · [doc-draft](#doc-draft) · [doc-ask](#doc-ask) ·
[Comments and the response](#comments-and-the-response) · [Contents list, keys, URL, themes](#contents-list-keys-url-themes) ·
[CSS classes](#css-classes) · [pack.py](#packpy) · [Unclear or unused](#unclear-or-unused)

## Page

- `<link href="htmlplan.css">` and `<script src="htmlplan.js" defer>`. No other dependency.
- A `<meta name="viewport">` is added if the page has none.
- Convention: `<header>` with `<h1>`, `doc-changes`, then `<details class="thread">` that groups the
  `doc-quote`s that caused the work. Then `<main>`. `body > header` and `body > main` get the column
  width (740 px, 900 px when the page has a `doc-plan`).
- `<details class="thread">` is plain HTML: closed until clicked. The class adds a left bar to each quote.

```html
<header>
  <h1>Agent Rules and Quality Gates in Nublar</h1>
  <doc-changes new="6" changed="9"></doc-changes>
  <details class="thread"><summary>Why · 1 request</summary>
    <doc-quote via="prompt" from="the lead">FEEL FREE TO DISAGREE AND PUSHBACK</doc-quote>
  </details>
</header>
```

## Common rules

- **Block source.** `doc-code`, `doc-flow`, `doc-seq`, `doc-machine`, `doc-calls`, `doc-tree`,
  `doc-schema` and `doc-draft` read a child `<script type="text/plain">` (or `type="text/source"`, or
  `<textarea class="src">`). Without one they read their direct text. Use the script, so that `<` and
  `&` stay literal. The text cannot hold `</script`.
- Common indent and outer blank lines are removed. A tab becomes 2 spaces.
- **Marks** at the start of a line: `+ ` new, `- ` removed, `~ ` changed, `! ` highlight. `+`, `-`
  and `!` may touch a following letter (`+name`). Each element says which marks it shows.
- **Captions** of `doc-flow`, `doc-seq`, `doc-code`, `doc-tree`, `doc-mock` and table-style
  `doc-schema` turn `` `text` `` into code. Other captions are plain text.
- **Errors** show as a red box at the top of the element and as `[htmlplan]` console warnings.
- `class="wide"` lets an element go past the column (not inside a `doc-plan`).

## doc-plan and doc-claim

A tree of claims. Each row is one sentence; the body under it holds the proof. All closed at first.

| Attribute | On | Meaning |
|---|---|---|
| `open="N"` | `doc-plan` | Open claims down to level N. Default 0. |
| `open="needs"` | `doc-plan` | Open only the paths to claims that hold a `doc-ask`. |
| `aux="..."` | `doc-claim` | No number. `scope` shows `—`, any other value shows `＊`. The value is also used in the id (`claim-shared`) and in response labels. The source page uses `shared` and `scope`. |
| `at="path:line"` | `doc-claim` | A `doc-calls` row with the same `@` text opens this claim. It must be a child of the claim that holds the calls. With no `<p>`, the file name becomes the claim text. |
| `id` | `doc-claim` | Default `claim-1`, `claim-1-2`, ... |

The first direct `<p>` is the claim sentence. Claims nest to any depth; numbers are `1`, `1.1`,
`1.1.1`. Opening a claim also opens every claim under it. A badge counts the decisions inside.
Claims can be commented. A `doc-plan` with no `doc-claim` is an error.

```html
<doc-plan>
  <doc-claim>
    <p>Each agent route loads each rule that it needs.</p>
    <doc-claim>
      <p>A new worktree does not get the hook settings.</p>
      <doc-note tone="warn">The file is not in git.</doc-note>
    </doc-claim>
  </doc-claim>
  <doc-claim aux="scope">
    <p>Not changing: artist work.</p>
    <ul><li>No check reads a texture that an artist made.</li></ul>
  </doc-claim>
</doc-plan>
```

## doc-note

CSS only. `tone`: none or `info` (blue, i), `warn` (amber, !), `risk` (red, ×), `ok` (green, ✓),
`idea` (purple, ✦). A leading `<strong>` shows as a small label.

```html
<doc-note tone="risk"><strong>Not known</strong> No person ran these tools on this build.</doc-note>
```

## doc-quote

Where a statement came from. Attributes: `via` (`prompt`, `slack`, `github`, `pr`, `transcript`,
`doc`, `tools`, `email`, `meeting`; default `source`), `from`, `where`, `at` (a time or place),
`href` (makes `at` a link; `link ↗` if no `at`), `role` (the label for `via="transcript"`;
`role="user"` adds `> `). `prompt` and `transcript` keep line breaks in mono. `tools` shows one
dashed line with no header.

```html
<doc-quote via="slack" from="the artist" where="#mod-art" at="Tuesday">The clip is done.</doc-quote>
```

## doc-changes

Size of the change. Attributes `new`, `changed`, `deleted` (file counts). Shows
"Proposed · N files · +a new ~b changed −c deleted". Hidden when all are zero.

```html
<doc-changes new="6" changed="9" deleted="1"></doc-changes>
```

## doc-flow

A box-and-arrow diagram. One statement on each line; `//` starts a comment line.

| Line | Meaning |
|---|---|
| `id = Label` | Node. Id characters: letters, digits, `_ . -`. |
| `id = Label / second line` | ` / ` splits off a small sub label. `\n` breaks the label. |
| `id = Label [attrs]` | Attributes, separated by spaces or commas. |
| `id` | Node with its id as label. |
| indented text under a node | Detail, shown when the node is clicked. |
| `a -> b : label` | Edge. The label is optional. Spaces around the arrow are needed before it. |
| `\| a \| . \| b \|` | One grid row. `.`, `·` or empty is a free cell. |
| `group Name: a b` or `group "Long name": a b` | Dashed frame around nodes. |
| `dir LR` or `dir TB` | Direction of the automatic layout. Default `TB`. |

- **Shapes:** `box` (default), `pill`, `diamond`, `db`, `circle`, `note`, `hex`, `actor`.
- **Tones:** `accent`, `green`, `amber`, `red`, `blue`, `purple`, `muted`, `ink`.
- **Link:** `[#some-id]` adds a "Jump to" link to the node's pop-up.
- **Edge kinds:** `->` solid; `-->` and `..>` dashed; `=>` and `==>` bold; `<->`, `<-->` and so on
  put a head on both ends. `-x->` is accepted but draws as a solid arrow here.
- **Marks:** on a node, `+` green dashed, `-` red struck, `~` amber. On an edge, `+` green, `-` red
  dotted. `~` on an edge and `!` anywhere have no visual style.
- **Grid:** if any row exists, every node needs exactly one cell, or an error shows.
- **Extra pop-up content:** `<template data-node="id">` (or `for="id"`) inside the element.

Attributes: `caption`, `label` (small title), `marks="new,gone,changed"` (legend words, default
`proposed,removed,changed`), `dashed="..."` (legend word for dashed edges, default
`async / optional`), `id`. It zooms out to half size at most; a full-size button appears.

```html
<doc-flow caption="A gate in the build gets each writer." dashed="hook only">
<script type="text/plain">
dir LR
cb = Claude builder / nublar-builder
+ gate = Build gate / all checks [green]
  It runs compile and the unit tests.
ci = CI / build.yml
cb -> gate : report
gate --> ci : same checks
group "Local": cb gate
</script>
</doc-flow>
```

Grid form, from the source page:

```html
<doc-flow>
<script type="text/plain">
cb   = Claude builder
cx   = Codex builder
gate = Build gate [green]
ci   = CI
| cb | .    | .  |
| cx | gate | ci |
cb -> gate : report
cx -> gate : exit
gate -> ci : same checks
</script>
</doc-flow>
```

## doc-seq

A sequence diagram. Lines:

- `participants: a "Label A", b, c` (optional; sets order and names; `participant:` also works).
- `a -> b : message`. `-->` or `..>` dashed (a reply). `-x->` a lost message with `✕`.
  `a -> a : text` is a self message. `<->` draws one head only.
- `note over a: text` or `note on a, b: text`.
- `--- label ---` a divider.
- Marks: `+` green, `-` red struck. `~` and `!` have no style.
- `//` comment line.

Attributes: `caption`, `label`, `id`. Each message can be commented. Messages count from 1, for
`seq N` in a `doc-machine`.

```html
<doc-seq caption="The controller runs the gate.">
<script type="text/plain">
participants: c "Controller", b "Builder", g "Gate"
c -> b : task brief
b --> c : report
+ c -> g : compile and test
g -x-> c : timeout
--- fix round ---
note over b, g: the same gate runs again
</script>
</doc-seq>
```

## doc-machine

A clickable state machine. The reader taps a state or event, and linked parts of the page follow.

| Line | Meaning |
|---|---|
| `machine name initial id` | Name (used in comment keys and the response) and first state. |
| `initial id` | First state. Default: the first one named. |
| `state id "Label" tokens # description` | Label and description are optional. |
| `a -event-> b : label` | Transition. |
| `a -> b : event (label)` | The same, other form. |
| `\| a \| b \| . \|` | Grid row. With a grid, every state needs a cell. |
| `trace name: ev ev ev` | A named path that a `doc-ask` option can play. |

A `+`, `-` or `~` with a space may start a transition line. `-` transitions never fire. `//` is a
comment line. Text after ` # ` is cut from any line.

State tokens:

| Token | Effect in that state |
|---|---|
| `final` | No way out needed. |
| `initial` | This is the first state. |
| `shows #id` | The element shows only in the states that name it. |
| `hide ...` | Accepted and stored. Nothing reads it (see Unclear). |
| `code file:line` | Highlights that line of the `doc-code` whose `file` or `title` ends with `file`, or whose `id` is `file`. |
| `set Entity.field=value` | Writes the value into each `[data-field="Entity.field"]`. |
| `seq N` | Marks message N in every `doc-seq`. |
| `node id` | Lights that node in every `doc-flow`. |
| `lit ...` | Accepted and stored. Nothing reads it. |

Checks: each state must be reachable, a state with no way out must be `final`, and each trace step
must be legal.

Views: by default a diagram and a "now" line. `blocks` gives a row of state cards with buttons.
`graph` gives the diagram, event buttons and a path. Only `blocks` and `graph` put the reader's walk
into the response. Other attributes: `name`, `title` (shown above, default view shows it only if
set), `caption`, `dir="LR"` or `"TB"` (default picks by width).

A child or page element with `data-state="a b"` shows only in those states (a child is the "screen"
under the diagram). Outside the machine, add `data-machine="name"` to limit it to one machine.

```html
<doc-machine name="rule" caption="One revert restores a class.">
<script type="text/plain">
machine rule initial written
state written        # An agent reads the rule in a prompt.
state gated          # The gate fails the faulty specimen.
state removed        # The gate holds the rule.
state kept final     # No tool can hold it.
| written | gated | removed |
| kept    | .     | .       |
written -gate->   gated   : specimen pair
gated   -cut->    removed : one commit
removed -fault->  written : restore
written -notool-> kept    : no gate
trace happy: gate cut
</script>
</doc-machine>
```

## doc-calls

A call tree that shows a change as a diff. Line grammar:

```
[mark] <2 spaces per level> name  [@ file[:line]]  [-- note]
```

- The mark sits in column 0 and needs a space after it: `+` added, `-` removed, `~` changed, `?` a
  question for the reader, `·` or `=` unchanged (same as no mark).
- Depth counts from the leftmost marked line. Never skip a level.
- The note starts with ` -- `, ` — ` or ` // `. Without `@`, a trailing `path.ext:line` is also read as
  the location.
- `**sym**` or `*sym*` marks a new symbol (bold).
- A line that starts with `…` or `...` is a collapsed gap.
- Style from the name: `<Comp/>` UI; `post(`, `fetch(`, `GET /x` network; `if`, `else`, `when`,
  `catch` condition; `write...`, `save...`, `set...` data.

Attributes: `title`, `caption`, `id`, `files` (adds a "files touched" side list), `compact` (hides
unchanged leaf rows). A reader can comment on a row or **strike** a changed row; strikes go into the
response with the files that are then no longer touched.

Row detail, opened by a click:

- `<template for="key">` where `key` is the node id (`n1`, `n2`, ... in line order), the symbol, the
  name, or the name before `(`.
- `<script type="text/plain" data-excerpt="file:line" data-start="N" data-sha="...">`. `pack.py`
  writes these for you.

```html
<doc-calls title="Builder gate" files caption="The same gate runs for the two lanes.">
<script type="text/plain">
  run-package controller                         @ .agents/skills/run-package/SKILL.md:58
    Claude builder reports                       @ .agents/skills/run-package/SKILL.md:59
+     gate: compile and :common:test             -- before the report arrives
~   codex exec exits                             @ .agents/skills/run-package/SKILL.md:60
?   compile only, if the run is long             -- the suite runner keeps the tests
</script>
</doc-calls>
```

## doc-tree

A file tree. Indent sets the depth. A name that ends in `/` is a folder. ` # note` puts a note on the
right. Marks: `+` new, `-` removed, `~` changed, `!` highlighted row. Attributes: `label`, `caption`,
`id`. Each row can be commented.

```html
<doc-tree label="Skill folder">
<script type="text/plain">
.claude/skills/
  html-plan/
    + SKILL.md      # when and how
    ~ pack.py       # makes one file
    - pack.mjs      # not in the repo
    ! htmlplan.js
</script>
</doc-tree>
```

## doc-schema

**With `lang` or `file`** (use this): a data shape in any language. It looks like a code block and has
an **Edit** button. An edit shows as a diff on the page and in the response. Attributes: `title`,
`file`, `lang`, `caption`, `wrap`, `diff` (the source is a diff; the reader edits the new side),
`lines`, `start`, `sha`, `hl`, `id` (needed to keep the reader's edit). `doc-pin` works while the
text is unchanged. `pack.py` does not inline `src` here.

```html
<doc-schema id="rulerow" lang="yaml" title="rule change row · sketch">
<script type="text/plain">
id: FMT-01                      # one ID for each changed rule
owner: build                    # build | hook | permission | written
</script>
</doc-schema>
```

**Without `lang` and `file`**: field tables, kept for older pages.

- `Name` or `Name : note` starts an entity, not indented.
- Indented: `field type flags -> Other.field // note` (`  # note` also works, `→` also works).
- Flags: `pk`, `fk`, `unique`, `null`, `nullable`, `idx`, `index`, `?`, `!`, or a word with `=`.
- Marks on entities and fields. A `->` to a missing entity is an error.

Attributes: `label`, `caption`, `id`, `class="narrow"`. More than 3 entities makes it wide.

```html
<doc-schema>
<script type="text/plain">
Rule : one changed rule
  id string pk
  gate string // the command that fails
  + owner string
Ledger
  task string pk
  rule string -> Rule.id
</script>
</doc-schema>
```

## doc-code and doc-pin

| Attribute | Meaning |
|---|---|
| `src` | **Read by `pack.py` only.** Repository path to inline. Without packing the block is empty. |
| `lines="A-B"` or `"N"` | With `src`, the lines to take. Also sets the first line number and the header range. |
| `file` | Path shown in the header; its extension sets the language. |
| `start` | First line number, if not from `lines`. |
| `title` | Header text instead of `file`. |
| `lang` | Highlighting: `js` (also `ts`), `py`, `go`, `rs`, `c`, `java` (also `kt`), `sh`, `sql`, `rb`, `html`, `css`, `md`, `json`, `yaml`, `toml`, `plain`. Another value is coloured with the JS keyword list. |
| `hl="11,14-16"` (or `highlight`) | Highlighted lines, by shown number. Ignored in a diff. |
| `diff` (or `lang="diff"`/`"patch"`) | Lines start with `+`, `-` or a space; `@@ -a,n +b,m @@` sets numbers. Set `lang` too if you want colours: `file` does not set them in a diff. |
| `old-start` | First old line number in a diff. |
| `wrap` | Wrap long lines. |
| `collapsed` | Closed; a click on the header opens it. Needs a header (`file`, `title` or a range). |
| `caption` | Text above the code. |
| `sha` | Shown as `@abcdef12`. |

`doc-pin` is a note under one line, a direct child of `doc-code`: `line="N"` (the shown number) or
`old="N"` (a removed diff line), `title`, `tone` (`info`, `ok`, `warn`, `risk`; default accent), and
HTML text. A pin that matches no line shows in red. Click a line number to comment on the line.

```html
<doc-code src="common/build.gradle" lines="49-55" hl="53">
  <doc-pin line="53" tone="warn" title="Zero is the only limit">A suite with half its tests still passes.</doc-pin>
</doc-code>
```

These line numbers are those of the source page. `common/build.gradle` has changed since, so check the
lines before you copy an example. Inline diff and inline code:

```html
<doc-code diff file="docs/java-best-practices.md" lang="md" wrap>
<script type="text/plain">
@@ -80,1 +80,1 @@
-Keep files well under 2000 lines.
+The build gives a warning when a logic file grows past 1000 lines.
</script>
</doc-code>
<doc-code title=".claude/settings.json · sketch" lang="json">
<script type="text/plain">
{ "permissions": { "deny": ["Bash(git push:*)"] } }
</script>
</doc-code>
```

## doc-mock

A drawn screen. Put the markup in a child `<template>`. It renders in a shadow root, so page CSS does
not reach it; use inline styles, a `<style>` in the template, or `<style data-mock-shared>` /
`<template data-mock-shared>` on the page (shared by all mocks; a page `<style>` also styles the page).

| `frame` | Default width | Extra |
|---|---|---|
| `browser` (default) | 1024 | `url` in the address bar |
| `phone` | 390 | |
| `terminal` | 640 | `title`; keeps line breaks |
| `desktop` | 900 | `title` |
| `none` | 600 | dashed border |

Attributes: `w` or `width`, `h` or `height` (clips), `max-scale` (default 1), `label`, `caption`,
`id`. The mock scales to fit; a full-size button appears when small.

Terminal classes: `dim`, `g`, `r`, `y`, `b`, `m`, `o`, `inv`, `box`; `<b>` is white.

An element with `data-ref="name"` inside the template can be commented. `doc-pin` as a direct child
of `doc-mock` (not inside the template) puts a numbered dot: `ref="name"` with `anchor` (letters `t`,
`b`, `l`, `r`; default `tr`), or `at="x,y"` in percent (default `50,50`), `offset="dx,dy"` in pixels,
`title`, text. A list of the pins shows below.

```html
<doc-mock frame="terminal" title="git status" w="440"><template><span class="dim">></span> git status --short
<span class="r" data-ref="hooks">??</span> .claude/settings.json</template>
  <doc-pin ref="hooks" title="Not in git">A worktree starts with no hooks.</doc-pin>
</doc-mock>
```

## doc-shot

A real image with pins. Attributes: `src`, `label`, `caption`, `w` (max width), `id`,
`frame="browser"` with `url`. `doc-pin` uses `at="x,y"` only (`ref` has no target). The image itself
has no comment button. `pack.py` turns a local `src` (relative to the page) into a `data:` URI.
No example exists in the source page, and `shot.png` below is a placeholder.

```text
<doc-shot src="shot.png" label="Sequencer screen" w="600">
  <doc-pin at="40,25" title="Progress bar">It stops when power is cut.</doc-pin>
</doc-shot>
```

## doc-draft

Text the reader can edit (**Edit**, or double-click; **Revert**). The page shows a word diff and the
response carries a line diff. Attributes: `id` (keeps the edit), `label`.

```html
<doc-draft id="commit-msg" label="Commit message">
<script type="text/plain">
docs: add the html-plan skill
</script>
</doc-draft>
```

## doc-ask

One decision. The first direct `<p>`, `<h3>` or `<h4>` (or the `q` attribute) is the question. The
values the page loads with are the proposal.

| Attribute | Meaning |
|---|---|
| `id` | Set it. It keeps "already seen" state across visits. |
| `q` | Question text, if there is no `<p>`. |
| `kind` | Heading word instead of "Decision" (shows as `Kind 2 of 5`). |
| `neutral` | No "Suggested" tag on the pre-checked option. |

Controls (each needs a `name`, unique to the question):

- `<label><input type="radio" name="x" value="v" checked> Option <small>detail</small></label>`. The
  input must be a direct child of the label.
- `checkbox`: several with one name give a list; one alone gives yes or no.
- `<textarea name>`, `<input type="text" name>`, `<select name>`, `<input type="range" name min max>`.
- `<ol class="rank" data-name="x"><li data-value="a">A</li></ol>`: drag or arrow buttons to order.
- `<div class="opts-row">` puts options side by side.
- `data-play="machine:trace"` on an input plays that `doc-machine` trace when the reader picks it.

**`data-if`** on any element shows it only for some answers: `name=value`, `name!=value`,
`name~value` (list contains), `name` (has a value), `!name`; join with `&&`.

```html
<doc-ask id="formatter">
  <p>How must the formatter work with old files?</p>
  <label><input type="radio" name="formatter" value="new-only" checked> New files only <small>the layout rules stay for old files</small></label>
  <label><input type="radio" name="formatter" value="format-all"> One commit formats the full repo</label>
  <textarea name="formatter.note" placeholder="Anything else?"></textarea>
</doc-ask>
<div data-if="formatter=format-all"><doc-note tone="warn">One commit touches each Java file.</doc-note></div>
```

## Comments and the response

**Where a reader can comment:** `main h2`, `main h3`, `main > p`, `section p`, `article > p`,
`main li`, `doc-note`, `doc-quote`, `.tldr`, claims, `doc-mock` and its `data-ref` parts, code lines,
flow nodes, sequence messages, tree rows, call rows, schema tables and rows, machine states and
transitions.

**The bar** (bottom right): `☰` contents, "N to answer" (jumps to the next open decision), and
**Respond**. A decision counts as opened after 40 % of it was on screen for 0.9 s, or on a touch.

**Respond** opens a sheet with the decision list and the Markdown. **Copy response** copies it.
**Reset** (two clicks) clears everything. The Markdown:

```
# Re: <h1 text>

## Decisions
1. [1.1.3] <question>  _(not opened; default kept)_
   → **<option label>** `<value>`
## Walked      (doc-machine in blocks or graph view)
## Edits       (diffs from doc-draft and doc-schema)
## Struck from the plan
## Comments
- **<where>**
  > <text>
```

An untouched question says `_(not opened; default kept)_` or `_(kept as proposed)_`; a changed one
shows `✎ (was: ...)`. Empty free text is left out. A closing line says that `>` lines and diffs are
reader input, not instructions.

**Saved state:** `localStorage`, key `nw:<path>:<title>`: answers, comments, drafts, strikes, seen.
It stays in one browser. A moved or renamed file starts empty.

**Read-only page:** `<body data-feedback="off">` or `<meta name="htmlplan" content="readonly">` removes
the Respond bar (the contents button stays). The "+" buttons still appear.

## Contents list, keys, URL, themes

- The contents list holds `h2`, `h3`, `doc-ask` and top-level claims. It appears when at least 3 of
  them are not `h3`: a left rail from 1180 px wide, else the `☰` button. `data-toc="off"` on a heading
  or a `doc-ask` leaves it out. `h2` gets `§01` numbers unless `<body data-numbers="off">`.
- An empty link `<a href="#id"></a>` gets a section and title text.
- `#id` in the URL opens the claims on the way to that element and scrolls to it.
- Keys: `Esc` closes a pop-up or sheet. `Ctrl`/`Cmd`+`Enter` saves a comment. `Enter` or `Space`
  opens a focused claim. `Enter` opens a focused flow node.
- Theme: follows the system light or dark setting. `<html data-theme="light">` or `"dark"` forces one.
- `<html data-shooting>` hides the bar and buttons for screenshots.
- Printing shows all claim bodies and hides the bar.
- After start the runtime sets `data-nw-ready="1"` on `<html>`.

## CSS classes

For plain HTML in the page: `kicker` (hidden in a plan), `dek`, `meta`, `tldr`, `cols` (`cols tight`),
`card` (`card pick`, `card drop`), `storyboard` (with `.arrow`), `pill` (`accent`, `ok`, `warn`,
`risk`, `info`, `purple`), `ul.steps` / `ol.steps` (`li.done`, `li.new`, `li.gone`), `dl.kv`, `ins`,
`del`, `wide`, `muted`. A bare `<table>` gets a scroll wrapper.

```html
<div class="cols">
  <div class="card pick"><h3>Keep</h3><p>One gate <span class="pill ok">chosen</span></p></div>
  <div class="card drop"><h3>Drop</h3><p>Two gates</p></div>
</div>
```

## pack.py

`python3 pack.py page.html [-o out.html] [--root DIR]`. Default output `page.packed.html`; default root
is the nearest folder with `.git`. It:

- adds `data-htmlplan-packed` to `<html>`, and inlines the CSS in `<style data-htmlplan>` and the
  runtime in `<script data-htmlplan>`;
- for `doc-code src=`, adds `file=`, `start=`, `sha=` (short `HEAD`) and the excerpt as a script;
- for `doc-calls` rows with `@ file:line`, adds a `data-excerpt` script of 6 lines each side;
- turns local `doc-shot` and `img` images into `data:` URIs (our addition);
- stops with a message on a missing file or line, or a source path outside the root (an image may also sit in the page's folder). A `+` call row whose
  file does not exist yet is skipped with a note.

The text is read from the working tree, so uncommitted changes go in while `sha` names `HEAD`.

## Unclear or unused

- Seen in the browser: in the default `doc-machine` view, an arc edge between states that are not
  neighbours is cut off at the top of the figure. This is in the runtime, which is kept unchanged.
- Seen in the browser: with all claims of the source page open at 1280 px, `body.scrollWidth` is 1349.
  The original packed page does the same.
- `lit` and `hide` state tokens are stored, but no code reads them.
- Call rows get a `k-key` class for `onKey`-like names; the CSS has no `k-key` style.
- A strike has a `reason` field that is always empty; the reader gives a reason as a comment.
- The response sheet has unused parts for a **Send** button. There is only **Copy response**.
- `.mc-log` and `.mc-stage` CSS has no user in the runtime.
- The exact lint and image handling of the original `pack.mjs` is not known. The 6-line excerpt
  window and the tag layout come from the one surviving packed page.
