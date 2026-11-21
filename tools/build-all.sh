#!/bin/bash
# 依次构建全部版本并输出到 dist/
set -u
cd "$(dirname "$0")/.."
mkdir -p dist logs
VERSIONS="1.20.1 1.20.4 1.20.6 1.21.1 1.21.4 1.21.5 1.21.8 1.21.11 26.1.2 26.3 26.4-snapshot-10 24w14potato 25w14craftmine 26w14a"
for v in $VERSIONS; do
  echo "=== $v $(date +%H:%M:%S)"
  ( cd "versions/$v" && /workspace/.tools/gradle-9.9.2/bin/gradle build --no-daemon --console=plain ) > "logs/$v.log" 2>&1
  rc=$?
  if [ $rc -eq 0 ]; then
    jar=$(ls "versions/$v/build/libs/liquid-music-$v-1.0.0.jar" 2>/dev/null | head -1)
    if [ -n "$jar" ]; then
      cp "$jar" dist/
      echo "OK  $v -> $(basename "$jar")"
    else
      echo "OK  $v (jar not found)"
    fi
  else
    echo "FAIL $v (see logs/$v.log)"
    tail -15 "logs/$v.log"
  fi
done
echo "=== done $(date +%H:%M:%S)"
