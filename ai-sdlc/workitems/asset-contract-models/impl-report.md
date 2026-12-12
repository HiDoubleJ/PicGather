# 구현 리포트

> 생성: stage 30 (2026-12-08) · 소비: stage 40
> workitem: `asset-contract-models` · 구현 순서: AC-1 → AC-2 → AC-3 → AC-4 (refined-prd.md "구현 순서")

## AC 커버리지

| AC ID | 플랫폼 | 테스트 파일 | 테스트명 | 결과 | 비고 |
|---|---|---|---|---|---|
| AC-1 | contracts | `contracts/scripts/validate.mjs` (`npm run validate`) | `asset/heic-image.json`, `asset/mp4-video.json`, `asset/jpeg-image.json` | PASS | 5 fixture 검사, 실패 0. mp4 byteSize 3221225472 (> 2147483647) |
| AC-2 ① | backend | `backend/functions/test/contracts/asset.contract.test.ts` | `has fixtures`, `round-trips %s` (3개 fixture) | PASS | |
| AC-2 ② | backend | 같은 파일 | `rejects input when %s` (20개 케이스), `accepts capturedAt with %s` (3개) | PASS | 비객체·모르는 필드·필드 누락·schemaVersion·sha256·sourceDeviceId·enum 2종·byteSize(소수, 문자열, 0, 안전 정수 초과)·capturedAt 6종 |
| AC-3 ① | android | `android/core/model/src/test/kotlin/app/picgather/core/model/AssetContractTest.kt` | `fixturesExist`, `everyFixtureRoundTrips` | PASS | |
| AC-3 ② | android | 같은 파일 | `unknownFieldIsRejected`, `valuesOutsideEnumsAreRejected` | PASS | `SerializationException` |
| AC-3 ③ | android | 같은 파일 | `unsupportedSchemaVersionIsRejected`, `malformedSha256IsRejected`, `malformedSourceDeviceIdIsRejected`, `byteSizeBelowOneIsRejected`, `nonRfc3339CapturedAtIsRejected`, `rfc3339CapturedAtVariantsAreAccepted` | PASS | `IllegalArgumentException`이면서 `SerializationException`이 아님을 함께 검사 (아래 판단 기록 4) |
| AC-4 ① | ios | `ios/PicGatherKit/Tests/PicGatherCoreTests/AssetContractTests.swift` | `fixturesExist`, `everyFixtureRoundTrips` | PASS | Swift Testing |
| AC-4 ② | ios | 같은 파일 | `unknownFieldIsRejected`, `unsupportedSchemaVersionIsRejected`, `malformedStringIsRejected` (10개 인자), `byteSizeBelowOneIsRejected`, `valueOutsideEnumIsRejected` (2개), `rfc3339CapturedAtVariantIsAccepted` (3개) | PASS | `ContractError.invalidField(String)` 케이스 추가 |

### RED → GREEN 기록

| AC | RED (실패 확인) | GREEN (통과 확인) |
|---|---|---|
| AC-1 | `ls fixtures/asset/heic-image.json fixtures/asset/mp4-video.json` → exit 1 (파일 없음). 계약 fixture AC는 validate가 "없는 fixture"를 실패로 보지 않아 실패 테스트를 먼저 만들 수 없다 (하네스 모호점 1) | `npm run validate` exit 0, 5 checked / 0 failure |
| AC-2 | `vitest run test/contracts/asset.contract.test.ts` → 모듈 `src/contracts/asset.js`, `errors.js` 없음으로 실패 | `vitest run` 3 files / 32 tests passed |
| AC-3 | 1차: `:core:model:test` 컴파일 실패 (`Asset` 없음). 2차: 검사 없는 `Asset` data class만 두고 실행 → 13개 중 5개 실패 (schemaVersion·sha256·sourceDeviceId·byteSize·capturedAt) | `init { require }` + `Rfc3339` 추가 후 Asset 10 / Device 3 모두 통과 |
| AC-4 | 1차: `swift test` 컴파일 실패 (`Asset` 없음). 2차: Device 패턴(모르는 필드·버전만 검사)의 `Asset`으로 실행 → 11 issues (malformedString 10 + byteSize 1) | 검사 추가 후 11 tests / 2 suites 통과 |

REFACTOR: backend는 GREEN 뒤 enum 검사를 `as` 캐스트 대신 타입 가드(`isMediaType`, `isMimeType`)로 바꾸고, `isRfc3339DateTime`을 모듈 비공개로 돌렸다. android는 detekt `MagicNumber` 위반(그룹 인덱스)을 named group으로 바꿨다. iOS는 SwiftLint(`orphaned_doc_comment`, `trailing_comma`) 위반을 고쳤다. 각 정리 뒤 같은 테스트를 다시 실행해 green을 확인했고, 다음 AC로 가기 전 Device 테스트가 계속 통과하는지 확인했다.

## 변경된 파일

| 플랫폼 | 파일 경로 | 변경 유형 | 관련 AC |
|---|---|---|---|
| contracts | `contracts/fixtures/asset/heic-image.json` | 추가 | AC-1 |
| contracts | `contracts/fixtures/asset/mp4-video.json` | 추가 | AC-1 |
| backend | `backend/functions/src/contracts/asset.ts` | 추가 | AC-2 |
| backend | `backend/functions/src/contracts/errors.ts` | 추가 (`ContractError` 이동) | AC-2 |
| backend | `backend/functions/src/contracts/device.ts` | 수정: `ContractError`를 errors.ts에서 import 후 re-export, `DEVICE_ID`를 export. 파서 동작 불변 | AC-2 |
| backend | `backend/functions/test/contracts/asset.contract.test.ts` | 추가 | AC-2 |
| android | `android/core/model/src/main/kotlin/app/picgather/core/model/Asset.kt` | 추가 (`Asset`, `MediaType`, `MimeType`) | AC-3 |
| android | `android/core/model/src/main/kotlin/app/picgather/core/model/Rfc3339.kt` | 추가 (internal) | AC-3 |
| android | `android/core/model/src/test/kotlin/app/picgather/core/model/AssetContractTest.kt` | 추가 | AC-3 |
| ios | `ios/PicGatherKit/Sources/PicGatherCore/Asset.swift` | 추가 | AC-4 |
| ios | `ios/PicGatherKit/Sources/PicGatherCore/ContractError.swift` | 추가 (`ContractError`·`AnyKey` 이동, `invalidField` 케이스 추가, `AnyKey`는 private → internal) | AC-4 |
| ios | `ios/PicGatherKit/Sources/PicGatherCore/Rfc3339.swift` | 추가 (internal) | AC-4 |
| ios | `ios/PicGatherKit/Sources/PicGatherCore/Device.swift` | 수정: `ContractError`·`AnyKey` 정의 삭제(ContractError.swift로 이동). 디코딩 동작 불변 | AC-4 |
| ios | `ios/PicGatherKit/Tests/PicGatherCoreTests/AssetContractTests.swift` | 추가 | AC-4 |

Device 동작 불변 확인 (OOS-2): backend Device 테스트(3), android `DeviceContractTest`(3), iOS `DeviceContractTests`(3)가 변경 전과 같이 통과. backend `device.ts`의 검사 로직과 오류 메시지는 그대로이고 `ContractError` import 경로(`device.js`)도 유지된다.

## 계약 fixture 테스트 (계약이 있을 때)

| 계약 항목 | fixture | backend | android | ios |
|---|---|---|---|---|
| `asset.schema.json` (v1, 변경 없음) | `jpeg-image.json` | PASS (왕복) | PASS (왕복) | PASS (왕복) |
| | `heic-image.json` (소수점 초 + `+09:00`) | PASS | PASS | PASS |
| | `mp4-video.json` (byteSize 3 GiB) | PASS | PASS (`Long`) | PASS (`Int64`) |
| `device.schema.json` (변경 없음) | 기존 2개 | PASS | PASS | PASS |

## 디자인 시스템 준수 내역

UI 변경 없음 (순수 모델). 디자인 토큰·컴포넌트를 쓰거나 만들지 않았다.

### 재사용한 컴포넌트·토큰
| 플랫폼 | 자산 | 사용 위치 |
|---|---|---|
| — | 해당 없음 | — |

### 새로 만든 컴포넌트·토큰
| 플랫폼 | 이름 | 정당화 사유 | 위치 |
|---|---|---|---|
| — | 해당 없음 | — | — |

## 공통 코드 재사용 내역

| 자산 | 경로 | 사용처 |
|---|---|---|
| `ContractJson` (모르는 키 거부) | `android/core/model/.../ContractJson.kt` | `AssetContractTest` 디코딩·인코딩 |
| `ContractFixtures.load("asset")` | `android/core/testing/.../ContractFixtures.kt` | `AssetContractTest` |
| `ContractError` | `backend/functions/src/contracts/errors.ts` (device.ts에서 이동) | `parseAsset`, `parseDevice` |
| `DEVICE_ID` 정규식 | `backend/functions/src/contracts/device.ts` (export로 변경) | `parseAsset`의 `sourceDeviceId` 검사 |
| `ContractError`, `AnyKey` | `ios/.../PicGatherCore/ContractError.swift` (Device.swift에서 이동) | `Asset.init(from:)`, `Device.init(from:)` |
| fixture 왕복·모르는 필드 거부 테스트 패턴 | 각 플랫폼 Device 계약 테스트 | 세 플랫폼 Asset 계약 테스트 |

## Search-Before-Create 기록

| 작성 대상 | 카테고리 | 검색 키워드 / 도구 | 검색 범위 | 결과 | 결정 | 위치 |
|---|---|---|---|---|---|---|
| fixture `heic-image.json`, `mp4-video.json` | 계약 fixture | `ls contracts/fixtures/*`, `heic`, `video` | contracts | jpeg 1개뿐, 동영상 없음 | 신규 | `contracts/fixtures/asset/` |
| backend `Asset`, `MediaType`, `MimeType` 타입 | 계약 모델 | grep `Asset`, `mediaType`, `mimeType` | backend `src`, android `core/model`, iOS `PicGatherCore`, contracts | 계약 스키마만 있음, 어느 플랫폼에도 모델 없음 | 신규 (ADR-0006: 플랫폼별 표현은 허용, 형식은 스키마가 출처) | `backend/functions/src/contracts/asset.ts` |
| backend `parseAsset` | 계약 파서 | grep `parse`, `ContractError` | backend `src` | `parseDevice` 패턴 있음 | 같은 패턴으로 신규 | `asset.ts` |
| backend `ContractError` | 에러 클래스 | grep `ContractError` | backend, iOS | backend `device.ts`에 있음, iOS에 같은 이름 | 재사용. 두 파서가 공유하도록 `errors.ts`로 옮기고 device.ts에서 re-export | `src/contracts/errors.ts` |
| backend 기기 ID 정규식 | 검증 패턴 | grep `A-Za-z0-9_-` | 세 플랫폼 + contracts | backend `DEVICE_ID`(device.ts), 스키마 2곳 | 재사용 (export) | `device.ts` |
| backend `SHA256` 정규식 | 검증 패턴 | grep `a-f0-9`, `sha256` | 세 플랫폼 + contracts | 스키마에만 있음 | 신규 (모듈 상수) | `asset.ts` |
| backend `isRfc3339DateTime` | 검증(date-time) | grep `Date.parse`, `date-time`, `RFC`, `3339` | 세 플랫폼 + contracts | backend `parseDevice`는 `Date.parse` NaN 검사만 (RFC 3339 엄격 검사 아님, 기술 의사결정과 다름). 다른 플랫폼 없음 | 신규 (모듈 비공개) + SHARED-CANDIDATE 주석 | `asset.ts` |
| android `Asset`, `MediaType`, `MimeType` | 계약 모델 | grep `MediaType`, `MimeType`, `Asset` | android 전체, iOS, backend, contracts | backend에 이번에 만든 TS 표현만 | 신규 | `core/model/Asset.kt` |
| android 기기 ID·sha256 정규식 | 검증 패턴 | grep `Regex(`, `A-Za-z0-9_-` | android 전체 | 없음 (Device는 형식 검사 없음) | 신규 (파일 private) + SHARED-CANDIDATE 주석 | `Asset.kt` |
| android `Rfc3339` | 검증(date-time) | grep `Rfc3339`, `OffsetDateTime`, `DateTimeFormatter`, `date-time` | android 전체 | 없음. `java.time` ISO 포맷터는 초 생략(`23:41Z`)을 허용하고 소문자 t/z와 초 60을 거부해 RFC 3339와 달라 쓰지 않음. 날짜 유효성만 `YearMonth.isValidDay` 재사용 | 신규 (internal) + SHARED-CANDIDATE 주석 | `core/model/Rfc3339.kt` |
| android fixture 로더 | 테스트 지원 | `ContractFixtures` | `core/testing` | 있음 | 재사용 (`load("asset")`) | — |
| iOS `Asset` | 계약 모델 | grep `Asset`, `MediaType`, `MimeType` | iOS 전체, android, backend, contracts | 없음 | 신규 | `PicGatherCore/Asset.swift` |
| iOS `ContractError.invalidField` | 에러 케이스 | grep `ContractError` | iOS | `unknownField`, `unsupportedVersion`만 | 기존 enum에 케이스 추가 (AC-4가 허용) | `ContractError.swift` |
| iOS `AnyKey` | 디코딩 헬퍼 | grep `AnyKey`, `CodingKey` | iOS | Device.swift에 `private` | 재사용. Asset도 쓰도록 `ContractError.swift`로 옮기고 internal로 | `ContractError.swift` |
| iOS `Rfc3339` | 검증(date-time) | grep `ISO8601`, `DateFormatter`, `date-time`, `3339` | iOS 전체 | 없음. `ISO8601DateFormatter`는 소수점 초 옵션을 켜면 소수점 없는 값을 거부하는 등 한 설정으로 기술 의사결정 규칙을 맞출 수 없어 쓰지 않음 | 신규 (internal) + SHARED-CANDIDATE 주석 | `PicGatherCore/Rfc3339.swift` |
| iOS 테스트 fixture 경로 계산 | 테스트 지원 | `fixtureDir`, `#filePath` | iOS Tests | `DeviceContractTests` 안에 static으로 있음 (공유 로더 없음) | 패턴 복사 + SHARED-CANDIDATE 주석 (공유 `Testing` 타깃은 미결정 사항) | `AssetContractTests.swift` |

## 공통화 후보 제안

| 항목 | 후보 사유 | 현재 위치 | 제안 위치 | 우선순위 |
|---|---|---|---|---|
| RFC 3339 date-time 검사 | (b) cross-boundary, (c) 인프라(검증). 세 플랫폼에 같은 규칙. Device.createdAt도 같은 형식 | `asset.ts`, `core/model/Rfc3339.kt`, `PicGatherCore/Rfc3339.swift` | 각 플랫폼 계약 모듈의 공용 검증 파일 (backend `src/contracts/formats.ts` 등). Device 정렬 workitem(OOS-2)과 함께 | 중 |
| 기기 ID 패턴 `^[A-Za-z0-9_-]{8,64}$` | (b) cross-boundary, (d) 외부 계약. device·asset 스키마 2곳 + 플랫폼 코드 | backend `DEVICE_ID`, android `Asset.kt` private, iOS `Asset.swift` 인라인 | 각 플랫폼 공용 패턴 상수. 장기적으로 스키마 `$defs` 공유 (스키마 변경이라 별도 workitem) | 중 |
| 거부 사례 fixture 공유 | (b) 세 플랫폼 테스트가 같은 거부 케이스 목록을 각자 하드코딩 | 각 플랫폼 Asset 계약 테스트 | `contracts/fixtures-invalid/asset/` 규약 + validate.mjs 확장 (codebase-summary 후속 제안 5) | 중 |
| iOS 계약 fixture 로더 | (a) Device·Asset 2회, 다음 계약에서 3회째 | 각 iOS 계약 테스트 | `PicGatherKit` `Testing` 타깃 (가이드 4.3 ⏳) | 낮 |
| Android `ContractError` 부재 | (b) iOS·backend는 `ContractError`, Android는 `SerializationException`/`IllegalArgumentException` | — | Device 정렬 workitem에서 Android 오류 표현 결정 | 낮 |

300줄 넘는 변경 파일 없음.

## 판단 기록 (자율 실행 중 보수적으로 결정한 것)

1. **RFC 3339 엄격도 (세 플랫폼 동일 규칙)**: 정규식 `YYYY-MM-DD[Tt]hh:mm:ss(.frac)?([Zz]|±hh:mm)` + 월 1–12, 일은 해당 월 일수(윤년 반영), 시 ≤ 23, 분 ≤ 59, 초 ≤ 60(윤초 문법 허용, 윤초 발생 시각 검사는 하지 않음), offset 시 ≤ 23·분 ≤ 59. 공백 구분자는 RFC 3339 문법(`T`)에 없으므로 거부했다. ajv-formats의 `date-time`은 공백 구분자를 받고 초 60을 23:59 UTC에서만 받으므로 극단적인 경계에서 스키마 검증기와 미세하게 다를 수 있다. 사진 촬영 시각에서는 실질 영향이 없다고 보고 기록만 한다.
2. **backend `ContractError` 이동**: `errors.ts`로 옮기고 `device.ts`에서 re-export해 기존 import(`device.js`에서 `ContractError`)와 Device 동작을 그대로 두었다 (refined-prd "공통 코드" 결정, OOS-2 허용 조건).
3. **backend `DEVICE_ID` export**: Asset의 `sourceDeviceId`는 스키마상 기기 ID와 같은 패턴이라 새 정규식을 만들지 않고 export만 추가했다. `g` 플래그가 없어 공유해도 `lastIndex` 상태 문제가 없다.
4. **Android 예외 타입 검사**: `SerializationException`은 `IllegalArgumentException`의 하위 클래스라 `assertThrows(IllegalArgumentException)`만으로는 "init의 require로 거부"를 증명하지 못한다. 그래서 "IllegalArgumentException이면서 SerializationException이 아님"을 함께 검사했다. kotlinx.serialization이 init 블록 예외를 감싸지 않는 것을 테스트로 확인했다.
5. **Android `schemaVersion`에 기본값 없음**: `ContractJson.encodeDefaults = false`라 기본값 1을 두면 재직렬화 때 필드가 빠져 왕복이 깨진다. Device와 같이 기본값 없이 두었다.
6. **iOS memberwise init은 검사하지 않음**: Device 패턴(`public init`, non-throwing)을 따랐다. AC-4는 디코딩 거부만 요구한다. 코드에서 만든 잘못된 Asset이 인코딩될 수 있다는 점은 Android(init에서 항상 검사)와 다르다 → Device 정렬 workitem 후보로 기록.
7. **iOS 정규식**: Swift Regex 리터럴(`#/.../#`)을 함수 안에서 만든다. `Regex`가 `Sendable`이 아니어서 Swift 6 strict concurrency에서 static 저장 프로퍼티로 둘 수 없기 때문.
8. **backend `mediaType`·`mimeType` 짝 검사 없음** (OOS-3 그대로).
9. **mp4 fixture의 byteSize**: 3221225472(3 GiB). Int32 범위를 넘어 Android `Long`, iOS `Int64`, TS 안전 정수 경로를 함께 검증한다. fixture의 sha256·기기 ID는 가짜 값이다 (실사진·실기기 아님).
10. **"잘못된 입력" 테스트 범위**: AC-2는 필드 누락·비객체·byteSize 비정수를 명시하지 않았지만 "스키마 제약 전부 검사" 결정(기술 의사결정 1행)과 AC-2의 "byteSize가 정수가 아니거나"에 포함된다고 보고 backend에만 넣었다. Android·iOS는 AC에 적힌 케이스만 테스트했다 (AC에 없는 테스트 금지).

## Blocked AC

| AC ID | 사유 | 시도 횟수 |
|---|---|---|
| — | 없음 | — |

## 실행 증거

| 플랫폼 | 명령어 | Exit Code | 요약 |
|---|---|---|---|
| contracts | `npm run validate` (`contracts/`) | 0 | 5 fixture(s) checked, 0 failure(s) |
| backend | `npx vitest run test/contracts/asset.contract.test.ts` (RED) | 1 | `src/contracts/asset.js` 해석 실패 |
| backend | `npm run lint && npm run typecheck && npm test && npm run build && npm run test:emulator` (`backend/functions`) | 0 | lint·typecheck 통과, Vitest 3 files / 32 tests, build 통과, Emulator 1 file / 13 tests |
| android | `./gradlew :core:model:test` (RED 1차) | 1 | `Unresolved reference 'Asset'` |
| android | `./gradlew :core:model:test` (RED 2차, 검사 없는 모델) | 1 | 13 tests, 5 failed |
| android | `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (`android/`, JAVA_HOME = Android Studio JBR) | 0 | BUILD SUCCESSFUL. 1차 실행은 detekt `MagicNumber`(Rfc3339.kt)로 실패 → named group으로 수정 후 재실행 통과. AssetContractTest 10 / DeviceContractTest 3, skipped 0 |
| ios | `swift test` (RED 1차) | 1 | `cannot find type 'Asset' in scope` |
| ios | `swift test` (RED 2차, 검사 없는 모델) | 1 | 11 issues |
| ios | `./scripts/check.sh` (`ios/`) | 0 | swiftlint --strict 통과(1차 실행 전 `orphaned_doc_comment`·`trailing_comma` 수정), swift build, swift test: Swift Testing 11 tests / 2 suites 통과 (매개변수 케이스 포함), xcodegen, 앱 시뮬레이터 test(iPhone 18 Pro) 통과. "APP TESTS WERE NOT RUN" 경고 없음 |
| 공통 | skip_patterns grep (변경 디렉터리) | 1 (매치 없음) | `@Ignore`·`@Disabled`·`XCTSkip`·`.skip(`·`.only(` 없음 |
| 공통 | secret 내용 패턴 grep (`AIza`, `BEGIN`, `client_secret`, `refresh_token`) | 1 (매치 없음) | 없음 |
