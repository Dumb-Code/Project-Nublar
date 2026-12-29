#!/usr/bin/env bash
# start.sh <worktree> <lock> <commit> <task> <seconds after ready> <ready-regex> <xvfb|-> <log>
S=/tmp/claude-0/s/738416263471/scratchpad; export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ALSOFT_DRIVERS=null LIBGL_ALWAYS_SOFTWARE=1 XDG_SESSION_TYPE=x11
exec 9>$S/$2; flock 9; cd /home/user/nublar-wt/$1 || exit 1; git checkout -q -f --detach $3
L=$S/$8; : > $L
if [ $7 = xvfb ]; then setsid xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew $4 --no-daemon --offline --console=plain > $L 2>&1 & else setsid ./gradlew $4 --no-daemon --offline --console=plain > $L 2>&1 & fi
P=$!
for i in $(seq 1 100); do sleep 3; grep -qE "$6" $L && break; kill -0 $P 2>/dev/null || break; done
sleep $5; grep -E "$6" $L | head -1 | cut -c1-200
kill -TERM -- -$P 2>/dev/null; sleep 6; kill -KILL -- -$P 2>/dev/null
echo "== $4 warnings and errors:"; grep -nE "WARN|ERROR|Exception|Missing|missing" $L | grep -iE "nublar|Unable to load model|Missing texture|Missing block|Exception" | cut -c1-260 | sort -u -k4 | head -20
