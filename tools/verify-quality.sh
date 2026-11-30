#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
python3 -m unittest discover -s backend/tests -v
python3 tools/test-pass-policy.py
./gradlew :core:domain:test testDebugUnitTest lintDebug assembleDebug \
  --no-daemon --console=plain -Pkotlin.compiler.execution.strategy=in-process "$@"
