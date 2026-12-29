#!/usr/bin/env bash
# client.sh <commit> <tag> <Test,Test> : client GameTests of a commit on the virtual screen, one client start for each test (a failed scene ends its client).
export NUBLAR_JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ALSOFT_DRIVERS=null
S=/tmp/claude-0/s/738416263471/scratchpad
mkdir -p $S/shots/$2
for T in ${3//,/ }; do
  # Each scene takes the lane anew, so that short server runs get their turn between two scenes.
  touch $S/client.waiting; exec 9>$S/heavy.lock; flock 9; rm -f $S/client.waiting
  cd /home/user/nublar-wt/suite || exit 1
  git checkout -q -f --detach "$1" || exit 1
  rm -f fabric/build/run/clientGameTest/config/projectnublar-server.toml
  L=$S/client-$2-$T.log
  bash tools/client-gametest/run_on_xvfb.sh "$T" > $L 2>&1 &
  R=$!
  # A test that fails can hang while its world closes: a log with no new line for 4 minutes ends the client.
  while kill -0 $R 2>/dev/null; do sleep 5; if [ $(( $(date +%s) - $(stat -c %Y $L) )) -gt 150 ]; then echo "HUNG, killed"; for P in $(pgrep -f KnotClient); do /usr/lib/jvm/java-25-openjdk-amd64/bin/jstack $P > $S/hang-$2-$T-$P.txt 2>&1; done; pkill -f KnotClient; sleep 20; fi; done
  wait $R; echo "== $T exit $?"
  cp -r fabric/build/run/clientGameTest/screenshots/. $S/shots/$2/ 2>/dev/null
  grep -nE "Playtest fault|scene stopped|AssertionError|IllegalState|RESULT|went wrong|No tests" $L | cut -c1-300 | sort -u -k3 | head -25
  exec 9>&-
  sleep 4
done
