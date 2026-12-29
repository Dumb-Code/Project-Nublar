#!/usr/bin/env bash
# gt.sh <commit> <tag> <loaders> [name-regex]: server GameTests in the suite worktree, one heavy run at a time.
# With a regex only the test instances whose file name matches it run. Known failing optional tests are left out.
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
S=/tmp/claude-0/s/738416263471/scratchpad
# Two lanes: the first one is shared with the client scenes (client.sh) and the gate, the second one is for server GameTests only.
exec 8>$S/heavy.lock; exec 9>$S/heavy2.lock
while true; do
  # The file `prio` holds the start of the tag that goes first.
  if [ -e $S/prio ] && [[ "$2" != "$(cat $S/prio)"* ]]; then sleep 3; continue; fi
  if flock -n 9; then W=suite2; exec 8>&-; break; fi
  if [ ! -e $S/client.waiting ] && flock -n 8; then W=suite; exec 9>&-; break; fi
  sleep 3
done
cd /home/user/nublar-wt/$W || exit 1; echo "in $W"
git checkout -q -f --detach "$1" || exit 1
D=common/src/generated/resources/data/projectnublar/test_instance
grep -l '"required": false' $D/*.json | xargs -r rm
[ -n "$4" ] && ls $D | grep -vE "$4" | sed "s|^|$D/|" | xargs -r rm
echo "$(ls $D | wc -l) test instances"
# Each run writes its own default settings.
rm -f fabric/build/run/gameTest/config/projectnublar-server.toml neoforge/runs/gameTestServer/config/projectnublar-server.toml
# A run that failed leaves its labs in the world folder; each run starts in a new world.
rm -rf fabric/build/run/gameTest/world neoforge/runs/gameTestServer/world
for l in $3; do
  [ $l = fabric ] && t=:fabric:runGameTest || t=:neoforge:runGameTestServer
  timeout 2700 ./gradlew $t --offline --console=plain > $S/gt-$2-$l.log 2>&1; echo "== $l exit $?"
  grep -hE "required tests? (passed|failed)|All [0-9]+ required|   - projectnublar:|GAME TESTS COMPLETE|exit value|error:" $S/gt-$2-$l.log | cut -c1-300 | head -40
done
git checkout -q -f .
