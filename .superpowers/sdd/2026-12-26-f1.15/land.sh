#!/usr/bin/env bash
# land.sh <base> <register message> <commit> ... : in int, one commit per task on <base>, then the rest of the tree in one commit. main and origin follow.
# A commit written as a+b is a task commit with a fix folded in.
set -e
BASE=$1; MSG=$2; shift 2
cd /home/user/nublar-wt/int
git add -A; git checkout -q m1/f1.15-build -- docs/superpowers  # the ledger moves on beside the gate
TREE=$(git write-tree); git commit -qm wip --allow-empty
git checkout -q --detach "$BASE"; git reset -q --hard "$BASE"
for c in "$@"; do
  first=${c%%+*}; git cherry-pick "$first" >/dev/null 2>&1 || { git cherry-pick --abort; git cherry-pick -X theirs "$first" >/dev/null 2>&1; } || { echo "CONFLICT $first"; exit 1; }
  if [ "$c" != "$first" ]; then for x in $(echo "${c#*+}" | tr + ' '); do git cherry-pick -n "$x" >/dev/null 2>&1 || { echo "CONFLICT $x"; exit 1; }; done; git commit -q --amend --no-edit; fi
done
git read-tree -u --reset "$TREE"
git diff --cached --quiet || git commit -qm "$MSG

Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>
Claude-Session: https://claude.ai/code/session_01F6udGWP5jfWLZpsVZB9UAm"
[ "$(git rev-parse HEAD^{tree})" = "$TREE" ] || { echo "TREE DIFFERS"; exit 1; }
H=$(git rev-parse HEAD); cd /home/user/Project-Nublar; git merge --ff-only "$H" | tail -1; git log --oneline "$BASE"..HEAD | cat
