# M0 후속 TODO — 확인하지 못한 항목 해소

> 작성일: 2026-11-19 · 대상: M0 골격에서 검증하지 못한 5가지
> 담당 표시: 👤 사용자 (비밀번호, GUI, 설치 승인이 필요한 일) · 🤖 AI (Claude가 바로 진행 가능)
> 끝낸 항목은 `[x]`로 바꾸고, 관련 문서(CLAUDE.md, DEVELOPMENT_GUIDE.md 8.2절 등)에 결과를 반영합니다.

## 권장 순서

| 순서 | 묶음 | 이유 |
|---|---|---|
| 1 | ~~[0. M0 첫 커밋](#0-m0-첫-커밋--완료-d1ad9ed)~~ ✅ | 완료 |
| 2 | ~~[4. detekt 동작 확인](#4-detekt-alpha--완료-2026-11-20)~~ ✅ | 완료 |
| 3 | ~~[3. Firebase Emulator](#3-firebase-emulator-테스트--완료-2026-11-20)~~ ✅ | 완료 |
| 4 | ~~[2. SwiftLint](#2-swiftlint--완료-2026-11-20)~~ ✅ | 완료 |
| 5 | ~~[1. Xcode · iOS 앱 타깃](#1-xcode--ios-앱-타깃--완료-2026-11-21)~~ ✅ | 완료 |
| 6 | ~~[5. 하네스 실전 검증](#5-하네스-파이프라인-실전-검증--완료-2026-12-08)~~ ✅ | 완료 |
| 7 | [6. Drive 클라이언트 간 접근 확인](#6-drive-클라이언트-간-접근-확인-m1-착수-전) | 문서 조사 완료(공유 가능성 높음). 실험은 M3 착수 전 |

---

## 0. M0 첫 커밋 — ✅ 완료 (d1ad9ed)

- [x] 👤 커밋 승인
- [x] 🤖 `git add -A`로 86개 파일을 확인하고 첫 커밋 (비밀값과 무시 대상이 빠졌는지 다시 확인)

## 1. Xcode · iOS 앱 타깃 — ✅ 완료 (2026-11-21)

Xcode 27.2, iOS 27.2 시뮬레이터 런타임 설치됨. 앱 테스트가 iPhone 18 Pro 시뮬레이터에서 실행·통과하고, 앱 화면도 확인함.

**설치 (사용자)**
- [x] 👤 Xcode 설치 (27.2)
- [x] 👤 라이선스 동의 (확인됨)
- [x] 👤 (선택) 개발자 디렉터리를 Xcode로 전환 (2026-12-08 확인: `xcode-select -p` = Xcode). `check.sh`는 전환 없이도 Xcode를 자동으로 쓰지만, 터미널의 다른 도구와 맞추려면 권장 (비밀번호 필요)
  ```bash
  sudo xcode-select -s /Applications/Xcode.app/Contents/Developer
  ```
- [x] 👤 **iOS 시뮬레이터 런타임 설치** (2026-11-21, `xcodebuild -downloadPlatform iOS`) — Xcode → Settings → Components, 또는:
  ```bash
  xcodebuild -downloadPlatform iOS
  ```

**앱 타깃 생성 (AI)**
- [x] 🤖 프로젝트 생성 방식: XcodeGen 2.48 (`ios/project.yml`을 git으로 관리, `.xcodeproj`는 생성물로 git 제외)
- [x] 🤖 `ios/PicGather/` 앱 타깃: 번들 ID `app.picgather`, iOS 17+, `PicGatherKit`(PicGatherCore, DesignSystem) 의존, `PGSpacing` 토큰을 쓰는 자리표시 화면
- [x] 🤖 앱 스모크 테스트 1개 (`PicGather/Tests`, Swift Testing) — iPhone 18 Pro(iOS 27.2)에서 실행·통과
- [x] 🤖 `ios/scripts/check.sh` 확장: xcodegen → `xcodebuild test`(시뮬레이터). 런타임이 없으면 컴파일만 하고 경고, Xcode가 없으면 패키지만 검증
- [x] 🤖 문서 갱신: `CLAUDE.md`, `ios/README.md`, `DEVELOPMENT_GUIDE.md` 4장·6장·8장, `40-final-verify` 지시문, `verify-report.md` 템플릿
- [x] 🤖 `ios/scripts/check.sh` 재실행 → 앱 테스트 실행·통과(테스트 결과 파일로 확인), 시뮬레이터에서 "PicGather 준비 중" 화면 확인
- [x] 🤖 시뮬레이터 자동 선택을 번호가 붙은 iPhone(예: iPhone 18 Pro) 우선으로 변경 (목록 첫 기기가 특수 기종일 수 있음)

완료 기준: `ios/scripts/check.sh`가 패키지 테스트와 앱 시뮬레이터 테스트를 모두 통과 → **충족**.

참고: Claude Code의 iOS 시뮬레이터 패널은 시스템 개발자 디렉터리가 Xcode여야 동작합니다 (`sudo xcode-select -s ...`). 검증 스크립트는 이 설정 없이도 동작합니다.

## 2. SwiftLint — ✅ 완료 (2026-11-20)

- [x] 👤 설치 승인 → `brew install swiftlint` (0.65.1)
- [x] 🤖 `swiftlint lint --strict` 실행 → 위반 0건. 단, SourceKit이 Xcode에 들어 있어 Xcode가 필요함 (`check.sh`가 자동 처리)
- [x] 🤖 `identifier_name` 예외 정리: `c`는 변수명을 `container`로 바꿔 제거, 쓰지 않는 `id` 제거. 디자인 토큰 이름(`xs`~`xl`)만 남김
- [x] 🤖 swiftlint가 없으면 **실패**하도록 변경 (gate `verify.lint_pass`와 일치)
- [x] 🤖 설정을 `ios/.swiftlint.yml`로 옮겨 앱 소스(`PicGather/`)까지 검사
- [x] 🤖 (선택) swift-format: 도입하지 않음. SwiftLint로 충분하고, 포맷 도구가 둘이면 규칙이 충돌할 수 있음

완료 기준: `swiftlint --strict` 통과, `check.sh`의 lint 단계가 실제로 실행됨 → **충족**.

## 3. Firebase Emulator 테스트 — ✅ 완료 (2026-11-20)

`demo-picgather` 프로젝트 ID는 `demo-` 접두사라서 **실제 Firebase 프로젝트나 로그인 없이** Emulator만으로 동작합니다.

- [x] 🤖 `backend/functions`에 개발 의존성 추가: `firebase-tools` 15.37, `@firebase/rules-unit-testing` 6.0, `firebase` 13.4 (전역 설치 없이 프로젝트 로컬)
- [x] 🤖 Emulator 전용 Vitest 설정 분리 (`vitest.emulator.config.ts`, `test-emulator/**`). 기존 `npm test`는 Emulator 없이 그대로 유지
- [x] 🤖 첫 보안 규칙 테스트 `test-emulator/firestore.rules.test.ts`: 인증 없음 / 인증됨(u1) 모두 여러 경로의 읽기·쓰기·삭제가 거부되는지 — 13개
- [x] 🤖 스크립트 추가: `npm run test:emulator` (`firebase emulators:exec --only firestore --project demo-picgather ...`). `backend/firebase.json`을 자동으로 찾음
- [x] 🤖 첫 실행 때 `cloud-firestore-emulator-v1.22.0.jar`를 자동으로 내려받음. Java 24에서 정상 동작
- [x] 🤖 문서 갱신: `CLAUDE.md`, `DEVELOPMENT_GUIDE.md` 6장·8장, `40-final-verify` 지시문, `verify-report.md` 템플릿. Emulator 로그(`*-debug.log`)는 `.gitignore`에 추가

결과: `npm run test:emulator` 13개 통과. 규칙을 일부러 `allow ... if true`로 바꾸면 13개 모두 실패하는 것을 확인한 뒤 원복 → **완료 기준 충족**.

## 4. detekt (alpha) — ✅ 완료 (2026-11-20)

현재 상태: Kotlin 2.4.21에 맞는 정식판이 없어 `2.0.0-alpha.6` 사용 (2026-11-20 기준 최신, 2026-08 공개). **실제로 규칙을 검사하는 것을 확인함.**

- [x] 🤖 동작 확인: 빈 catch·너무 넓은 예외·매직 넘버를 넣은 임시 파일로 `./gradlew detekt`가 4건을 보고하고 실패함 → 원복
- [x] 🤖 검사 범위 확인: 4개 모듈(app, core:model, core:designsystem, core:testing)의 `src/main`·`src/test`를 모두 검사함. 리포트는 `android/build/reports/detekt/` (html, md, sarif, xml)
  - 참고: `MagicNumber`는 기본 설정상 테스트 소스를 제외함 (테스트 소스는 `EmptyCatchBlock`으로 확인)
- [x] 🤖 Compose 규칙 추가: `io.nlopez.compose.rules:detekt` 0.6.8 (detekt 2.0.0-alpha.6 기준 빌드) 적용. Composable의 modifier 누락, `remember` 없는 `mutableStateOf`를 잡는 것을 확인. 디자인 시스템 토큰용 `LocalPgSpacing`은 허용 목록에 등록
- [ ] 🤖 정식 2.0.0이 나오면 `libs.versions.toml`의 `detekt`와 `composeRulesDetekt`를 함께 올리고 재검증 (M1 시작 때 한 번 확인)
  - 2026-12-08 확인: 정식판 없음. 최신은 `2.0.0-alpha.7`, compose-rules `0.6.10`. 기준(정식판)에 따라 유지
- [ ] 🤖 alpha가 깨지면 대안: 일시적으로 detekt를 빼고 Spotless(ktlint)와 Android Lint만 쓰기. 이 경우 ADR 작성과 gate 설명 수정 (현재는 불필요)

관찰 사항 (후속 판단용):
- 사용하지 않는 private 프로퍼티는 이번 확인에서 보고되지 않았음. 루트 `detekt` 태스크는 타입 정보 없이 분석하므로, 타입 정보가 필요한 규칙까지 쓰려면 모듈별 타입 분석 태스크 도입을 검토

완료 기준: 일부러 넣은 위반을 detekt가 잡아냄 → **충족**.

## 5. 하네스 파이프라인 실전 검증 — ✅ 완료 (2026-12-08)

M0는 하네스 자체를 만드는 단계라서 파이프라인으로 진행하지 않았습니다. 작은 실제 작업으로 한 번 끝까지 돌려 봅니다.

- [x] 🤖 workitem: **`asset-contract-models`** — Asset 스키마는 fixture가 있지만 Android/iOS/Backend 모델과 왕복 테스트가 아직 없음 (실제로 빠져 있는 부분)
- [x] 👤 `ai-sdlc-create-workitem`으로 생성 후 `prd.md` 작성 (사용자 요청으로 Claude가 초안 작성)
- [x] 👤🤖 `ai-sdlc-pipeline` 실행 → Grill 답변(3회 배치, 질문 6개) → 자동 진행
- [x] 🤖 결과 점검: stage별 handoff 문서 생성 여부, gate 판정이 맞는지, AskUserQuestion 배치(최대 4개)가 자연스러운지, 회귀 루프 동작
- [x] 🤖 문제점을 하네스에 반영: 공통 사항은 `../00.TEMPLATE/ai-sdlc/`에 먼저 반영 후 공통 파일만 복사, PicGather 고유 사항은 `ai-sdlc/project.yaml`·`policies/picgather-rules.yaml` (ADR-0007)

완료 기준: `verify-report.md`가 PASS이고, 하네스 개선 사항이 반영됨 → **충족**.

결과:
- 4개 stage의 handoff 문서가 모두 생성됨. 회귀 없이 첫 실행에 PASS. 회귀 루프는 이번에 동작하지 않아 미검증
- 구현: 계약 fixture 2개(HEIC, 2 GiB 초과 MP4), 세 플랫폼 `Asset` 모델과 왕복·거부 테스트 (`ai-sdlc/workitems/asset-contract-models/`)
- 하네스 개선(공통, `00.TEMPLATE/ai-sdlc/`에 먼저 반영): 계약 AC의 RED 증거, 컴파일 실패는 RED 아님, 40은 코드를 고치지 않음, 빌드 캐시 무시 재실행, 변경분 범위(untracked 포함), `secret_patterns`를 파일명/내용으로 분리, impl-report 템플릿 표 정리 등

후속 후보 (별도 workitem):
- Device 모델 검사 수준을 Asset과 맞추기 (Android schemaVersion 미검사, iOS 공개 생성자 미검사)
- `mediaType`↔`mimeType` 짝 검사를 스키마 v2에 넣을지 결정
- `ios/scripts/check.sh`가 `xcodebuild -quiet`라 앱 테스트 개수가 로그에 남지 않음

## 6. Drive 클라이언트 간 접근 확인 (M1 착수 전)

ADR-0008: Android 앱이 사용자 Drive에 올린 파일을 iOS 앱이 읽고 지워야 합니다. `drive.file`은 "앱이 만든 파일"만 접근할 수 있는데, 같은 Google Cloud 프로젝트의 **Android OAuth 클라이언트와 iOS OAuth 클라이언트가 같은 앱으로 취급되는지** 공식 문서에서 확인하지 못했습니다 (2026-12-12, `api-specific-auth` 문서에 언급 없음).

- [x] 🤖 공식 문서·커뮤니티 자료 조사 (2026-12-12) → **같은 프로젝트면 공유될 가능성이 높음.** Drive는 앱을 Cloud 프로젝트 번호로 식별하고(Picker App ID), OAuth는 프로젝트를 여러 클라이언트로 된 하나의 앱으로 봄. 직접 적은 문서는 없음. 반대 사례(rclone)는 다른 프로젝트로 보임. 상세: `docs/providers/google-drive.md`
  - 판단: M1은 Android만 다루므로 이 확인 없이 시작해도 됨. 조건은 Android OAuth 클라이언트를 iOS와 같은 Cloud 프로젝트에 만드는 것
- [ ] 👤 **M3 착수 전** 실험으로 확정: Google Cloud 프로젝트 하나에 Android·iOS OAuth 클라이언트를 만들고, 테스트 계정으로 한쪽에서 만든 파일을 다른 쪽에서 읽기·삭제해 보기. Android가 쓴 `appProperties`(sha256 등)를 iOS가 읽고 검색할 수 있는지도 함께 확인 (클라이언트 값과 토큰은 커밋하지 않음)
- [x] 🤖 문서 조사 결과를 `docs/providers/google-drive.md`, ADR-0008 "결과", 가이드 3장·5장에 반영
- [ ] 🤖 실험 결과를 같은 문서에 반영. 공유되지 않으면 ADR-0008을 다시 검토 (대안: 중계 폴더를 사용자가 직접 공유, 넓은 범위 + 심사, 다른 중계 방식)

완료 기준: 클라이언트 간 접근 가능 여부가 근거(문서 또는 실험)와 함께 기록됨.

