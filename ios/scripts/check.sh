#!/usr/bin/env bash
# iOS 검증: swiftlint → PicGatherKit(swift build/test) → 앱(xcodegen → xcodebuild 시뮬레이터 빌드·테스트)
set -euo pipefail
ios_dir="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ios_dir"

# 개발자 디렉터리가 Command Line Tools여도 Xcode가 설치되어 있으면 Xcode를 쓴다.
# (SwiftLint의 SourceKit, Swift Testing, 시뮬레이터가 Xcode에 들어 있음)
if [[ -z "${DEVELOPER_DIR:-}" && "$(xcode-select -p)" == *CommandLineTools* && -d /Applications/Xcode.app ]]; then
  export DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer
fi
dev_dir="${DEVELOPER_DIR:-$(xcode-select -p)}"

if ! command -v swiftlint >/dev/null 2>&1; then
  echo "error: swiftlint not installed (brew install swiftlint)" >&2
  exit 1
fi
swiftlint lint --strict --quiet

cd "$ios_dir/PicGatherKit"
swift build

if [[ "$dev_dir" == *CommandLineTools* ]]; then
  # Xcode 없이 Command Line Tools만 있을 때: Swift Testing 프레임워크 경로를 직접 넘긴다.
  fw="$dev_dir/Library/Developer/Frameworks"
  lib="$dev_dir/Library/Developer/usr/lib"
  swift test -Xswiftc -F -Xswiftc "$fw" -Xlinker -F -Xlinker "$fw" \
    -Xlinker -rpath -Xlinker "$fw" -Xlinker -rpath -Xlinker "$lib"
else
  swift test
fi

# ── 앱 타깃 (Xcode 필요) ─────────────────────────────────────────────
if [[ "$dev_dir" == *CommandLineTools* ]]; then
  echo "warning: Xcode not found — app target build/test skipped" >&2
  exit 0
fi
cd "$ios_dir"
if ! command -v xcodegen >/dev/null 2>&1; then
  echo "error: xcodegen not installed (brew install xcodegen)" >&2
  exit 1
fi
xcodegen generate --quiet

# 시뮬레이터: IOS_SIMULATOR 환경 변수 > 번호가 붙은 첫 번째 iPhone(예: iPhone 18 Pro) > 사용 가능한 첫 번째 iPhone
available="$(xcrun simctl list devices available | grep -oE 'iPhone[^(]*' | sed 's/ *$//' || true)"
sim="${IOS_SIMULATOR:-$(echo "$available" | grep -m1 -E '^iPhone [0-9]+' || echo "$available" | head -1)}"
echo "iOS simulator: ${sim:-none}"
common=(-project PicGather.xcodeproj -scheme PicGather -derivedDataPath build/DerivedData CODE_SIGNING_ALLOWED=NO -quiet)
if [[ -z "$sim" ]]; then
  # 런타임이 없으면 앱·테스트를 컴파일만 한다. 테스트는 실행되지 않으므로 경고를 남긴다.
  xcodebuild build-for-testing "${common[@]}" -destination 'generic/platform=iOS Simulator'
  echo "warning: no iOS simulator runtime — app compiled, but APP TESTS WERE NOT RUN (xcodebuild -downloadPlatform iOS)" >&2
  exit 0
fi
xcodebuild test "${common[@]}" -destination "platform=iOS Simulator,name=$sim"
