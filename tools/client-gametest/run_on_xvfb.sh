#!/usr/bin/env bash
# Run the Fabric client GameTests on a virtual screen (Xvfb), for a Linux cloud machine.
# On the lead's Windows PC use run_on_hidden_desktop.py instead.
#
# Usage: tools/client-gametest/run_on_xvfb.sh [TestName,TestName...]
# With no names, every client GameTest runs.
# Pictures: fabric/build/run/clientGameTest/screenshots/ (the next run deletes them).
set -euo pipefail

cd "$(dirname "$0")/../.."
export JAVA_HOME="${NUBLAR_JAVA_HOME:-/usr/lib/jvm/temurin-25}"
# Without these, the game could open on a real Wayland screen, or use a GPU driver.
unset WAYLAND_DISPLAY
export XDG_SESSION_TYPE=x11 LIBGL_ALWAYS_SOFTWARE=1

args=(:fabric:runClientGameTest --no-daemon --console=plain)
if [ -n "${1:-}" ]; then
  args+=("-PclientGameTests=$1")
fi
# The same limit as the Windows launcher: 90 minutes.
exec timeout --kill-after=30 5400 \
  xvfb-run -a -s "-screen 0 1920x1080x24" sh ./gradlew "${args[@]}"
