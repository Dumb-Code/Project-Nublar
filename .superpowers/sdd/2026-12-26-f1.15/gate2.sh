#!/usr/bin/env bash
# gate.sh [data]: in the integration worktree: data generator (with "data"), protected list, then the agent gate.
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
S=/tmp/claude-0/s/738416263471/scratchpad
exec 8>$S/heavy.lock; exec 9>$S/heavy2.lock
while true; do
  if flock -n 9; then exec 8>&-; break; fi
  if flock -n 8; then exec 9>&-; break; fi
  sleep 1
done
cd /home/user/nublar-wt/int || exit 1
if [ "$1" = data ]; then
  timeout 900 ./gradlew :neoforge:runData --offline --console=plain > $S/gate-data.log 2>&1; r=$?; echo "runData exit $r"
  [ $r = 0 ] || { grep -nE "error:|Exception|FAILED|went wrong" -A3 $S/gate-data.log | cut -c1-300 | head -40; exit 1; }
fi
LC_ALL=C sort -u -o common/src/test/required-tests.txt common/src/test/required-tests.txt
git add -A
timeout 300 ./gradlew :common:updateProtectedFiles --offline --console=plain > $S/gate-prot.log 2>&1 || { echo "protected list failed"; tail -20 $S/gate-prot.log; }
git add -A; git status --short
timeout 1600 python tools/agent-gate/hook.py check --dir /home/user/nublar-wt/int > $S/gate.log 2>&1; echo "gate exit $?"
tail -30 $S/gate.log | cut -c1-300
git status --short | grep -v '^[AMDR]  '
python $S/junit.py common/build/test-results/test
