# 최종 검증 리포트

> 생성: stage 40 (2026-12-08) · 소비: ai-sdlc-pipeline (회귀 판단)
> workitem: `asset-contract-models` · 검증자는 impl-report의 실행 증거를 쓰지 않고 모든 명령을 직접 다시 실행했다.

## 전체 결과: PASS

## 플랫폼별 검증 결과

명령은 루트 `CLAUDE.md` "검증 명령"과 `ai-sdlc/project.yaml`의 `verify`가 같다 (차이 없음).

### `android` (`android`)
명령: `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (`JAVA_HOME` = Android Studio JBR)

1차 실행은 Gradle 캐시로 113개 중 2개 task만 실행되어(up-to-date), 검증자가 직접 만든 결과로 보기 어려워 `--rerun-tasks --no-configuration-cache`를 붙여 113개 task를 모두 다시 실행했다.

| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | `spotlessCheck detekt lintDebug` | 0 | PASS | 전체 명령의 일부. 재실행 시 113 task 모두 실행 |
| 컴파일·타입체크 | (Kotlin 컴파일, 위 명령에 포함) | 0 | PASS | 컴파일 성공을 타입체크로 봄 |
| 단위·통합 테스트 | `unitTest` | 0 | PASS | 14/14 (AssetContractTest 10, DeviceContractTest 3, MainActivityTest 1), skipped 0 |
| 빌드 | `assembleDebug` | 0 | PASS | BUILD SUCCESSFUL |

### `ios` (`ios`)
명령: `./scripts/check.sh`

| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | `swiftlint lint --strict --quiet` (check.sh 내부) | 0 | PASS | 위반 출력 없음 |
| 컴파일·타입체크 | `swift build` (PicGatherKit) | 0 | PASS | |
| 단위·통합 테스트 | `swift test` | 0 | PASS | Swift Testing 11 tests / 2 suites (AssetContractTests 8 + 매개변수 케이스, DeviceContractTests 3). XCTest 0개 (해당 없음) |
| 빌드·앱 테스트 | `xcodegen generate` + `xcodebuild test` (iPhone 18 Pro 시뮬레이터) | 0 | PASS | "APP TESTS WERE NOT RUN" 경고 없음 → 앱 타깃 테스트 실행됨. `-quiet`라 앱 테스트 개수는 로그에 안 나옴 |

전체 스크립트 exit 0.

### `backend` (`backend/functions`)
명령: `npm run lint && npm run typecheck && npm test && npm run build && npm run test:emulator`

| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | `npm run lint` | 0 | PASS | |
| 컴파일·타입체크 | `npm run typecheck` | 0 | PASS | |
| 단위·통합 테스트 | `npm test`, `npm run test:emulator` | 0 | PASS | Vitest 3 files / 32 tests, Emulator 1 file / 13 tests |
| 빌드 | `npm run build` | 0 | PASS | |

체인 전체 exit 0.

### 계약
| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| 계약·fixture | `npm run validate` (`contracts/`) | 0 | PASS | 5 fixture(s) checked, 0 failure(s): asset 3(heic, jpeg, mp4), device 2 |

## AC 커버리지

| AC ID | 테스트 존재 | 실행됨 | 통과 | 플랫폼 |
|---|---|---|---|---|
| AC-1 | O (`npm run validate`, `fixtures/asset/heic-image.json`·`mp4-video.json` 존재, mp4 byteSize 3221225472 > 2147483647, mimeType 확인) | O | O | contracts |
| AC-2 | O (`backend/functions/test/contracts/asset.contract.test.ts`: 왕복 3 fixture, 거부 20 케이스, 허용 3 케이스) | O | O | backend |
| AC-3 | O (`AssetContractTest.kt` 10 tests, `ContractFixtures.load("asset")` 사용) | O | O | android |
| AC-4 | O (`AssetContractTests.swift`, Swift Testing, `ContractError.invalidField` 추가) | O | O | ios |

계약 fixture 왕복 (`verify.contract_fixtures_consistent`): `asset.schema.json`은 변경되지 않았지만 fixture가 추가됐다. 세 플랫폼 테스트 모두 `contracts/fixtures/asset/` 디렉터리를 동적으로 읽어(backend `readdirSync`, android `ContractFixtures.load`, iOS fixture 디렉터리 열거) 3개 fixture 전부를 왕복하며 통과했다. PASS.

## 정책 점검

검사 대상: `git diff --name-only` + `git ls-files --others --exclude-standard`에서 `ai-sdlc/workitems/` 제외한 14개 파일 (수정 2, 신규 12).

- 비밀값 검사 (deterministic): **PASS**. `secret_patterns` 내용 패턴(`AIza`, `-----BEGIN`, `client_secret`, `refresh_token`, `google-services.json`, `GoogleService-Info.plist`) 매치 없음. 파일명 패턴(`.p8`, `.p12`, `.mobileprovision`, `.env`, `.jks`, `.keystore`) 해당 파일 없음.
- skip 검사 (deterministic): **PASS**. `@Ignore`, `@Disabled`, `XCTSkip`, `.skip(`, `.only(` 없음. android 테스트 XML skipped 0.
- 디자인 시스템 (advisory): 해당 없음. UI 변경 없음 (순수 모델).
- 권한 일치 (advisory): 일치. AndroidManifest·Info.plist·entitlements 변경 없음, refined-prd "권한: 없음"과 같음.
- Phase 범위 (deterministic): **PASS**. `phase: exempt`, 변경은 `phase_exemption.scope`의 기존 스택(Kotlin `core/model`, Swift `PicGatherCore`, Firebase Functions `src/contracts`, `contracts/fixtures`) 안. 새 플랫폼·서버 스택 없음. 의존성 파일(`android/gradle`, `Package.swift`, `package.json`) 변경 없음 → 승인 안 된 의존성 없음.
- extra_policies (`picgather-rules.yaml`):
  - `picgather.no_photo_data_on_server`: PASS. backend 변경은 계약 파서뿐이고 Firestore 저장 코드·규칙 변경 없음. 원본·썸네일·위치 필드 없음 (`thumbnail|gps|latitude|longitude|base64|firestore` 매치 없음).
  - `picgather.no_private_icloud_api`: PASS. `icloud.com`·URL·네트워크 호출 매치 없음.
  - `picgather.ios_app_tests_unrun_is_uncovered`: PASS. 경고 없음, 앱 시뮬레이터 테스트 실행됨.
  - `picgather.contract_fixture_per_schema`: PASS. 스키마 변경 없음, asset·device 모두 fixture 있고 validate 통과.
  - fixture 데이터: sha256·기기 ID는 가짜 값, 위치·실사진 없음 (`byoc_and_photo_privacy`).
- OOS-2 (Device 동작 불변) 점검: diff는 backend `ContractError`를 `errors.ts`로 옮기고 `device.ts`에서 re-export, `DEVICE_ID`에 `export`만 추가. iOS는 `ContractError`·`AnyKey` 정의를 `ContractError.swift`로 옮김. 검사 로직 변경 없음, Device 테스트 3개씩 세 플랫폼에서 통과. refined-prd가 허용한 범위 안.
- 300줄 넘는 변경 파일 없음 (최대 103줄).

### 참고 관찰 (차단 아님)
- iOS 공개 enum `ContractError`에 `invalidField` 케이스가 추가됐다. 패키지 외부에서 exhaustive `switch`를 쓰는 코드가 있으면 소스 호환이 깨지지만, 현재 소비자는 패키지 내부와 앱 타깃뿐이고 앱 테스트가 통과했다. AC-4가 허용한 변경이다.

## Diagnose 수정 이력

| 실패 항목 | 가설 | 수정 내용 | 결과 |
|---|---|---|---|
| — | 실패 없음 | 수정하지 않음 | — |

## 미해결 실패

| 실패 항목 | 사유 | 시도 횟수 |
|---|---|---|
| — | 없음 | — |

## 수동 QA 필요 항목

- [ ] OOS-8: 한 플랫폼이 쓴 Asset을 다른 플랫폼이 실제 Firestore를 거쳐 읽는 교차 실연동 확인 (M4 수동 QA)
