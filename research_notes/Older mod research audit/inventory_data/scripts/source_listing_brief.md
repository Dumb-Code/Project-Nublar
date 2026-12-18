# Source inventory brief (read-only extraction, no web access)

You are building part of an inventory of every SOURCE that Project Nublar's earlier research used or mentioned.
Project Nublar is a Minecraft Java mod (Jurassic Park park-builder). The earlier research notes and reports are
plain Markdown files under /tmp/claude-0/s/558249303995/scratchpad/inv/src/ . Read only the files your task names.
Read every file in full, in pieces if large (use offset/limit). Do not skim and do not sample: the point of this job
is that nothing is left out. Do not browse the web.

A SOURCE is anything the research read, watched, cited or merely named as a reference: a Minecraft mod, a library,
a datapack, a resource pack, a Bedrock add-on, a modpack, a video game, a game wiki page set, a video, a GDC talk,
a research paper, a book, an article, a tool (Blockbench, etc.), a code repository, a forum thread, a Minecraft
version's own code. Mods named only in passing (in a list, a table, a "see also") count too.

For each distinct source, write one JSON object per line (JSONL) with these keys:
- "name": the source's usual name (e.g. "Alex's Mobs", "GeckoLib", "Jurassic World Evolution 2")
- "kind": one of mod | library | datapack | resourcepack | bedrock_addon | modpack | game | wiki | video | talk | paper | book | article | tool | repo | forum | vanilla_code | other
- "urls": list of URLs the notes give for it (may be empty)
- "version": version or Minecraft version studied, if the notes say ("" if not)
- "loader": fabric | neoforge | forge | quilt | bedrock | multi | n/a | "" (unknown)
- "depth": how deeply the earlier research engaged with it: "source_read" (decompiled or source code read),
  "docs_read" (wiki/docs/page/video actually read or watched), "described" (features described from second hand),
  "named_only" (just mentioned)
- "topics": what aspects it was consulted for, short (e.g. "multipart hitboxes; boss AI")
- "files": list of the note/report file paths (relative to src/) that mention it
- "mechanics_noted": rough count of distinct mechanics/features of this source that the notes describe (integer)
- "notes": anything that matters for re-auditing it (e.g. "closed source", "jar not found", "only 1.12.2", "license: MIT" if stated)

Merge duplicates (same source named differently, or several URLs into one repo). Keep sources that look irrelevant:
list them anyway; relevance is judged later.

Write the JSONL to the output file your task names. Then reply with only: the number of sources, a count by kind,
and any file you could not read fully. No other summary.
