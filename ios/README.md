# ios

| 경로 | 내용 |
|---|---|
| `PicGatherKit/` | SPM 패키지. `PicGatherCore`(도메인 모델, 계약), `DesignSystem`(SwiftUI 토큰) |
| `scripts/check.sh` | 검증: swiftlint(설치 시) → `swift build` → `swift test` |

## 현재 제약 (2026-11-19)
- 이 Mac에는 Xcode가 없고 Command Line Tools만 있다. 그래서 **iOS 앱 타깃(.xcodeproj)은 아직 없다.**
  패키지는 macOS 호스트에서 빌드·테스트한다 (`platforms: .iOS(.v17), .macOS(.v14)`).
- Xcode 설치 후 할 일: 앱 타깃 생성(PicGatherKit 의존), `sudo xcode-select -s /Applications/Xcode.app`,
  시뮬레이터에서 `xcodebuild test`, 루트 `CLAUDE.md`의 검증 명령 갱신.
- SwiftLint 미설치 → `brew install swiftlint` 후 lint가 자동으로 켜진다.
