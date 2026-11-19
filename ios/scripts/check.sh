#!/usr/bin/env bash
# PicGatherKit 검증: (swiftlint) → swift build → swift test
# Xcode 없이 Command Line Tools만 있으면 Swift Testing 프레임워크 경로를 직접 넘긴다.
set -euo pipefail
cd "$(dirname "$0")/../PicGatherKit"

if command -v swiftlint >/dev/null 2>&1; then
  swiftlint --strict
else
  echo "warning: swiftlint not installed — lint skipped (brew install swiftlint)" >&2
fi

swift build

dev_dir="$(xcode-select -p)"
if [[ "$dev_dir" == *CommandLineTools* ]]; then
  fw="$dev_dir/Library/Developer/Frameworks"
  lib="$dev_dir/Library/Developer/usr/lib"
  swift test -Xswiftc -F -Xswiftc "$fw" -Xlinker -F -Xlinker "$fw" \
    -Xlinker -rpath -Xlinker "$fw" -Xlinker -rpath -Xlinker "$lib"
else
  swift test
fi
