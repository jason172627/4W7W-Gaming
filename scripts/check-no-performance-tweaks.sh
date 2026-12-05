#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SOURCE_DIR="$ROOT/app/src"

# These patterns are intentionally conservative. Any future feature that needs
# privileged shell access must be designed and reviewed separately, not slipped
# into the app as a general-purpose command runner.
PATTERN='wm[[:space:]]+(size|density)|settings[[:space:]]+put[[:space:]]+(global|system|secure)|killall|pkill|am[[:space:]]+force-stop|setprop|Settings\.(Global|System|Secure)\.put(Int|String|Float|Long)|Process\.killProcess|forceStopPackage|Runtime\.getRuntime\(\)\.exec|ProcessBuilder'

if grep -RInE --include='*.kt' --include='*.java' --include='*.xml' --include='*.gradle' --include='*.gradle.kts' "$PATTERN" "$SOURCE_DIR"; then
  echo "Forbidden device-tuning or unrestricted process-control code found."
  exit 1
fi

echo "No known forbidden device-tuning/process-control patterns found."
