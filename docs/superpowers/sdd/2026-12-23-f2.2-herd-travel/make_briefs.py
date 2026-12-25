"""usage: make_briefs.py <task> ...  Writes briefs/task-<n>.md: the task text and the fixed sections of the plan, word for word."""
import re,sys
D='.superpowers/sdd/2026-12-23-f2.2-herd-travel/'
t=open('docs/superpowers/plans/2026-12-23-f2.2-herd-travel.md',encoding='utf-8').read()
def sec(h):
    a=t.index('\n'+h)+1; m=re.compile(r'\n(## |### Task )').search(t,a+5); return t[a:m.start()].rstrip()+'\n'
paths=re.search(r'\*\*Paths:\*\*.*',t)[0]
pairs=re.search(r'- \*\*Package pairs.*?(?=\n- \*\*The view-cone)',t,re.S)[0]
head='''# Brief of Task {n} of F2.2, Herd travel (Project Nublar)

You are the builder of ONE task. Worktree: /home/user/Project-Nublar/.claude/worktrees/f2.2 (branch m1/f2.2). Work only there. Other builders of the same group work in the same worktree at the same time, on other files: never touch a file that your task does not list, and expect that a name of another task does not exist yet (write against "Shared names").

First read, in this order: `AGENTS.md`, `CLAUDE.md`, `docs/java-best-practices.md`. Then this brief to its end. The plan itself is `docs/superpowers/plans/2026-12-23-f2.2-herd-travel.md` (read other parts of it when your task points there).

- Run `graphify query "<question>"` before your first code search; confirm its answers in the files.
- Vanilla sources: `common/build/moddev/artifacts/vanilla-26.2-1-sources.jar` (unzip single files into your scratch folder /tmp/claude-0/s/710832795560/scratchpad/t{n}/). NeoForge, GeckoLib and SmartBrainLib jars lie under ~/.gradle/caches. Check a member there before you use it. There is no minecraft-modding MCP server here.
- No Gradle, no commit, no `git stash`, no `git checkout` or `git restore` of any file, no push. The controller compiles after the group and sends you each failure. So read your own code twice for compile errors, imports and unused imports.
- Tests first, then the code. A test must fail when its feature is broken.
- A line of the task that you cannot build as written: stop and report NEEDS_CONTEXT with a proposal. Never drop or narrow it in silence.
- Report to `.superpowers/sdd/2026-12-23-f2.2-herd-travel/task-{n}-report.md` as "Global constraints", point "Report", says. Your last message: at most 15 lines: done or NEEDS_CONTEXT, the files, and what the owner of a shared file must add.

# The task (word for word from the plan)

'''
for n in sys.argv[1:]:
    b=head.format(n=n).replace('# The task (word',open(D+'state.md',encoding='utf-8').read()+'\n# The task (word')+sec(f'### Task {n}:')+'\n# Fixed sections of the plan (word for word)\n\n'+paths+'\n\n'+'\n'.join(sec(h) for h in ('## The herd model','## The body: boxes, trunk and reach','## Global constraints','## Shared names'))+'\n## From "Technical choices"\n\n'+pairs+'\n'
    open(D+f'briefs/task-{n}.md','w',encoding='utf-8').write(b); print(n,len(b))
