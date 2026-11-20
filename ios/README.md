# ios

| 경로 | 내용 |
|---|---|
| `project.yml` | XcodeGen 프로젝트 정의. `PicGather.xcodeproj`는 생성물이라 git에 넣지 않음 → `xcodegen generate` |
| `PicGather/App/` | 앱 타깃 (SwiftUI, iOS 17+, 번들 ID `app.picgather`) |
| `PicGather/Tests/` | 앱 테스트 (Swift Testing, 시뮬레이터) |
| `PicGatherKit/` | SPM 패키지. `PicGatherCore`(도메인·계약 모델), `DesignSystem`(SwiftUI 토큰) |
| `.swiftlint.yml` | SwiftLint 설정 (앱 + 패키지 전체) |
| `scripts/check.sh` | 검증: swiftlint → 패키지 build/test → xcodegen → 앱 시뮬레이터 test |

## 필요한 도구
Xcode, SwiftLint(`brew install swiftlint`), XcodeGen(`brew install xcodegen`), iOS 시뮬레이터 런타임(`xcodebuild -downloadPlatform iOS`).

## check.sh 동작
- `xcode-select`가 Command Line Tools를 가리켜도 `/Applications/Xcode.app`이 있으면 Xcode를 사용한다 (`DEVELOPER_DIR`을 직접 지정해도 됨).
- 시뮬레이터는 `IOS_SIMULATOR` 환경 변수로 지정하고, 없으면 사용 가능한 첫 번째 iPhone을 쓴다.
- 시뮬레이터 런타임이 없으면 앱·테스트를 **컴파일만** 하고 `APP TESTS WERE NOT RUN` 경고를 낸다.
- Xcode가 아예 없으면 `PicGatherKit`만 검증하고 앱 단계는 건너뛴다.

## Xcode에서 열기
```bash
cd ios && xcodegen generate && open PicGather.xcodeproj
```
