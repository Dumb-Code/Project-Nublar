#!/usr/bin/env bash
# bundle.sh <tag> <regex>: gate the int worktree with new data, commit its generated files as wip, then the server GameTests of the regex on both loaders.
S=/tmp/claude-0/s/738416263471/scratchpad
$S/gate2.sh data | grep -vE '^[AMDR]  '
cd /home/user/nublar-wt/int; git add -A; git commit -qm "wip: generated data, bundle $1"; H=$(git rev-parse HEAD); echo "bundle commit $H"
$S/gt.sh $H $1 "fabric neoforge" "$2"
