# M0 후속 TODO — 확인하지 못한 항목 해소

> 작성일: 2026-11-19 · 대상: M0 골격에서 검증하지 못한 5가지
> 담당 표시: 👤 사용자 (비밀번호, GUI, 설치 승인이 필요한 일) · 🤖 AI (Claude가 바로 진행 가능)
> 끝낸 항목은 `[x]`로 바꾸고, 관련 문서(CLAUDE.md, DEVELOPMENT_GUIDE.md 7.2절 등)에 결과를 반영합니다.

## 권장 순서

| 순서 | 묶음 | 이유 |
|---|---|---|
| 1 | [0. M0 첫 커밋](#0-m0-첫-커밋) | 이후 변경을 diff로 추적하기 위해 |
| 2 | [4. detekt 동작 확인](#4-detekt-alpha) | 지금 바로 가능, 5분 |
| 3 | [3. Firebase Emulator](#3-firebase-emulator-테스트) | 설치 없이 npm만으로 진행 가능 |
| 4 | [2. SwiftLint](#2-swiftlint) | brew 설치 1회 |
| 5 | [1. Xcode · iOS 앱 타깃](#1-xcode--ios-앱-타깃) | Xcode 다운로드가 크고 비밀번호가 필요 |
| 6 | [5. 하네스 실전 검증](#5-하네스-파이프라인-실전-검증) | 위 도구가 갖춰진 뒤 파이프라인을 한 번 끝까지 돌려 봄 |

---

## 0. M0 첫 커밋

- [ ] 👤 커밋 승인
- [ ] 🤖 `git add -A`로 86개 파일을 확인하고 첫 커밋 (비밀값과 무시 대상이 빠졌는지 다시 확인)

## 1. Xcode · iOS 앱 타깃

현재 상태: Command Line Tools만 있음 (macOS 26.6.2). `PicGatherKit` 패키지만 macOS에서 빌드·테스트함.

**설치 (사용자)**
- [ ] 👤 App Store에서 최신 Xcode 설치
- [ ] 👤 개발자 디렉터리를 Xcode로 전환 (비밀번호 필요)
  ```bash
  sudo xcode-select -s /Applications/Xcode.app/Contents/Developer
  ```
- [ ] 👤 라이선스 동의와 첫 실행 구성요소 설치
  ```bash
  sudo xcodebuild -license accept
  ```
  ```bash
  xcodebuild -runFirstLaunch
  ```
- [ ] 👤 iOS 시뮬레이터 런타임 설치 (Xcode → Settings → Components, 또는 아래 명령)
  ```bash
  xcodebuild -downloadPlatform iOS
  ```

**앱 타깃 생성 (AI)**
- [ ] 🤖 `xcrun simctl list devices available`로 사용할 시뮬레이터 확인
- [ ] 🤖 앱 프로젝트 생성 방식 결정: XcodeGen(`project.yml`을 git으로 관리, 권장) 또는 Xcode에서 직접 생성
- [ ] 🤖 `ios/PicGather/` 앱 타깃 생성: 번들 ID `app.picgather`, iOS 17 이상, `PicGatherKit`(PicGatherCore, DesignSystem) 의존, `DesignSystem` 토큰을 쓰는 자리표시 화면
- [ ] 🤖 앱 스모크 테스트 1개 (Swift Testing, 시뮬레이터)
- [ ] 🤖 `ios/scripts/check.sh` 확장: Xcode가 있으면 `xcodebuild build`/`test`(시뮬레이터)도 실행. Xcode 전환 뒤에도 `swift test` 분기가 동작하는지 확인
- [ ] 🤖 문서 갱신: `CLAUDE.md` 검증 명령, `ios/README.md` 제약 섹션, `DEVELOPMENT_GUIDE.md` 7.2절, `ai-sdlc/skills/40-final-verify/SKILL.md`, `verify-report.md` 템플릿

완료 기준: `ios/scripts/check.sh`가 패키지 테스트와 앱 시뮬레이터 테스트를 모두 통과.

## 2. SwiftLint

- [ ] 👤 설치 승인 (또는 직접 설치)
  ```bash
  brew install swiftlint
  ```
- [ ] 🤖 `ios/scripts/check.sh` 실행 → 위반 사항 수정
- [ ] 🤖 `.swiftlint.yml`의 `identifier_name` 예외(`c`, `xs`, `sm` 등)가 꼭 필요한 것만 남았는지 정리
- [ ] 🤖 swiftlint가 없으면 경고만 내고 넘어가는 동작을 **실패로 바꿀지** 결정. 권장: 도구 설치 후에는 실패로 처리해서 gate(`verify.lint_pass`)와 맞춤
- [ ] 🤖 (선택) swift-format 도입 여부 결정 (개발지침 4.2절에 선택 항목으로 적혀 있음)

완료 기준: `swiftlint --strict` 통과, `check.sh`의 lint 단계가 실제로 실행됨.

## 3. Firebase Emulator 테스트

현재 상태: Firebase CLI 없음. Firestore 규칙은 모두 거부(deny-all)인데, 이를 확인하는 테스트가 없음.
`demo-picgather` 프로젝트 ID는 `demo-` 접두사라서 **실제 Firebase 프로젝트나 로그인 없이** Emulator만으로 동작합니다.

- [ ] 🤖 `backend/functions`에 개발 의존성 추가: `firebase-tools`, `@firebase/rules-unit-testing` (전역 설치 대신 프로젝트 로컬로)
- [ ] 🤖 Emulator 전용 Vitest 설정 분리 (`vitest.emulator.config.ts`, `test-emulator/**`). 기존 `npm test`는 Emulator 없이 빠르게 유지
- [ ] 🤖 첫 보안 규칙 테스트: 인증 없음 / 인증됨 모두 임의 문서의 읽기·쓰기가 거부되는지 (M0 deny-all 규칙)
- [ ] 🤖 스크립트 추가: `"test:emulator": "firebase emulators:exec --only firestore --project demo-picgather \"vitest run -c vitest.emulator.config.ts\""` (`backend/`의 `firebase.json` 기준으로 경로 확인)
- [ ] 🤖 첫 실행 때 Emulator jar가 내려받아지는지 확인 (Java 24 사용 중, Firestore Emulator의 Java 요구 버전도 확인)
- [ ] 🤖 문서 갱신: `CLAUDE.md`, `DEVELOPMENT_GUIDE.md` 7.2절 Backend 행, `40-final-verify` 지시문

완료 기준: `npm run test:emulator` 통과, 그리고 규칙을 일부러 `allow`로 바꾸면 테스트가 실패하는지 확인.

## 4. detekt (alpha)

현재 상태: Kotlin 2.4.21에 맞는 정식판이 없어 `2.0.0-alpha.6` 사용. 빌드는 통과했지만 **실제로 규칙을 검사하는지는 확인 안 함.**

- [ ] 🤖 동작 확인: 임시 파일에 위반 코드(예: 빈 catch 블록, 매직 넘버)를 넣고 `./gradlew detekt`가 실패하는지 확인한 뒤 원복
- [ ] 🤖 리포트 위치(`build/reports/detekt/`)와 검사 대상 파일 수가 모듈 전체를 포함하는지 확인
- [ ] 🤖 Compose 규칙 추가 여부 결정 (Compose용 detekt 규칙셋이 detekt 2.x와 호환되는지 확인 필요)
- [ ] 🤖 정식 2.0.0이 나오면 `libs.versions.toml` 버전을 올리고 재검증 (M1 시작 때 한 번 확인)
- [ ] 🤖 alpha가 깨지면 대안: 일시적으로 detekt를 빼고 Spotless(ktlint)와 Android Lint만 쓰기. 이 경우 ADR 작성과 gate 설명 수정

완료 기준: 일부러 넣은 위반을 detekt가 잡아냄.

## 5. 하네스 파이프라인 실전 검증

M0는 하네스 자체를 만드는 단계라서 파이프라인으로 진행하지 않았습니다. 작은 실제 작업으로 한 번 끝까지 돌려 봅니다.

- [ ] 🤖 workitem 후보: **`asset-contract-models`** — Asset 스키마는 fixture가 있지만 Android/iOS/Backend 모델과 왕복 테스트가 아직 없음 (실제로 빠져 있는 부분)
- [ ] 👤 `ai-sdlc-create-workitem`으로 생성 후 `prd.md` 작성 (OOS 포함)
- [ ] 👤🤖 `ai-sdlc-pipeline` 실행 → Grill 답변 → 자동 진행
- [ ] 🤖 결과 점검: stage별 handoff 문서 생성 여부, gate 판정이 맞는지, AskUserQuestion 배치(최대 4개)가 자연스러운지, 회귀 루프 동작
- [ ] 🤖 문제점을 하네스 지시문·정책에 반영 (`ai-sdlc/skills`, `policies`)

완료 기준: `verify-report.md`가 PASS이고, 하네스 개선 사항이 반영됨.
