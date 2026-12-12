# 코드베이스 요약

> 생성: stage 10 (2026-12-08) · 소비: stage 20, 30, 40
> workitem: `asset-contract-models` · 대상: android, ios, backend + contracts · external_apis: 없음
> 경로는 저장소 루트(`01.PicGather/`) 기준이다.

## 현재 Phase

- Phase: `exempt` (`ai-sdlc/project.yaml` `project.phase`)
- 근거 ADR: `docs/adr/0007-exempt-from-two-phase-flow.md` — 상위 2-Phase 흐름·폴더 구성(`app/`, `react-app/`, `server/`, `api/`)을 적용하지 않음. `contracts/`가 상위의 `api/`, `backend/`가 `server/` 역할.
- 허용 범위 (`project.yaml` `phase_exemption.scope`): Android(Kotlin/Compose) + iOS(Swift/SwiftUI) 네이티브 앱 + Firebase 제어 서버(메타데이터만) + `contracts/` JSON Schema. 마일스톤(`docs/DEVELOPMENT_GUIDE.md` 5장) 순서를 따른다. 새 플랫폼·서버 스택 추가, 서버에 사진 원본 저장, iCloud 비공개 API 사용은 범위 밖(새 ADR 필요).
- 이번 workitem의 Phase 범위 판단: 세 플랫폼의 계약 모델 + fixture 보강만 다루므로 scope 안이다. Firestore 저장·규칙 변경(M2)은 PRD에서 이미 OOS.
- 현재 마일스톤: M0 완료, `docs/TODO.md` 5번(하네스 실전 검증)의 첫 workitem. 다음 마일스톤은 M1 `android-provider-abstraction`.
- Phase 2 이전 작업 아님 (`migration_source: ""`).

## AI 가이드 출처

| 플랫폼 | 1차 출처 | 2차 출처 | 코드 샘플링 (보충) | 신뢰도 |
|---|---|---|---|---|
| 공통 | `CLAUDE.md` (→ `@../CLAUDE.md` 상위 공통 하네스) | `docs/DEVELOPMENT_GUIDE.md` 4·5·8·9장, `docs/adr/0001~0007`, `docs/TODO.md`, `ai-sdlc/project.yaml`, `ai-sdlc/policies/*.yaml` | — | ✅ (모두 2026-12-06 커밋, 최신 커밋과 같음) |
| android | nested 가이드 없음 (`android/CLAUDE.md`·`AGENTS.md` 없음) | `android/README.md`, 가이드 4.2·4.3장 | 설정: `settings.gradle.kts`, `gradle/libs.versions.toml`, `build.gradle.kts`(unitTest 부분), `.editorconfig`. 코드 5개: `core/model/.../Device.kt`, `ContractJson.kt`, `core/model/src/test/.../DeviceContractTest.kt`, `core/testing/.../ContractFixtures.kt`, `core/model/build.gradle.kts` | ✅ |
| ios | nested 가이드 없음 | `ios/README.md`, 가이드 4.3·8장 | 설정: `PicGatherKit/Package.swift`, `.swiftlint.yml`, `project.yml`(일부). 코드 3개: `PicGatherCore/Device.swift`, `Tests/PicGatherCoreTests/DeviceContractTests.swift`, `DesignSystem/Tokens.swift` | ✅ |
| backend | nested 가이드·README 없음 | 가이드 4.2·8장, ADR-0004 | 설정: `package.json`, `tsconfig.json`, `../firebase.json`, `../firestore.rules`, `../.firebaserc`. 코드 3개: `src/contracts/device.ts`, `test/contracts/device.contract.test.ts`, `src/index.ts` | ✅ (backend README 없음 — 후속 제안 참고) |
| contracts | `contracts/README.md` | ADR-0006 | `schemas/asset.schema.json`, `schemas/device.schema.json`, `fixtures/asset/jpeg-image.json`, `scripts/validate.mjs`, `package.json` | ✅ |

샘플링은 플랫폼당 5파일·파일당 100줄 이내 (advisory gate `codebase.minimal_code_reading` 충족).

## 프로젝트 문서 요약

- **상위 공통 하네스** (`../CLAUDE.md`): 하드코딩·비밀키 커밋 금지, 범위 밖 개발 금지, 에러를 조용히 숨기지 않기(빈 catch 금지), 라이브러리 임의 추가 금지, 300줄 넘으면 분리 검토, 작은 단위 진행. AC 중심·플랫폼 태그 필수·두 플랫폼 이상이면 계약 AC를 먼저 만들고 플랫폼별 AC로 분리. TDD에서 skip/only 금지. 파이프라인은 커밋하지 않음.
- **PicGather 규칙** (`CLAUDE.md`, `policies/picgather-rules.yaml`): 플랫폼 간 데이터 형식은 `contracts/`에 먼저 정의하고 각 플랫폼이 fixture 왕복 테스트를 둔다. fixture에 실사진·실제 EXIF(위치) 금지. 문서는 한국어, 식별자는 영어.
- **유효한 ADR**
  - 0001 제어 서버 + BYOC — 서버는 메타데이터(계정·기기·동기화 상태·해시·푸시)만. 원본·썸네일·위치 금지.
  - 0002 icloud.com 비공개 API 금지 — iCloud는 iOS `PHPhotoLibrary`로만.
  - 0003 Google Drive는 `drive.file` 범위만.
  - 0004 제어 서버는 Firebase(Auth, Firestore, FCM, Functions TS). 테스트는 Emulator만.
  - 0005 모노레포 (android/ios/backend/contracts/ai-sdlc).
  - 0006 contracts JSON Schema 2020-12가 단일 출처. 각 플랫폼은 같은 fixture로 역직렬화·재직렬화 테스트. 플랫폼별 스키마 정의 금지.
  - 0007 2-Phase 흐름 면제 (위 "현재 Phase").
- **개발 지침 관련 장**
  - 4.2: 계약 직렬화 = Android kotlinx.serialization / iOS Codable / Backend 수동 파서(`src/contracts/`).
  - 4.3: Android 모듈 추가 시 `settings.gradle.kts`와 루트 `unitTest` 태스크에 함께 등록. iOS `PicGatherKit`에 `Testing` 타깃은 ⏳(아직 없음).
  - 8.3-4: 플랫폼 경계는 계약 테스트로 맞춘다. 실연동 대신 같은 fixture 왕복.
  - 9장: 서버 메타데이터에도 위치 정보를 넣지 않는다.
  - `contracts/README.md`: 스키마를 바꾸면 `schemaVersion`을 올리고 관련 플랫폼 왕복 테스트를 같은 workitem에서 갱신 (이번 workitem은 스키마 변경 OOS).
- **외부 API 정책 문서** (`docs/providers/`): dropbox, google-drive, google-photos, naver-mybox 존재. 이번 workitem `external_apis: []`라 해당 없음.

## 플랫폼별 구조

### android
- 언어·라이브러리 (`gradle/libs.versions.toml`, `android/README.md`): Kotlin 2.4.21, AGP 9.5.1 / Gradle 9.8.1, kotlinx-serialization-json 1.13.0, Compose BOM 2026.09.00, JUnit 4.13.2, Robolectric 4.18.1, (카탈로그만) MockK 1.14.12·Turbine 1.2.1·coroutines-test 1.11.0.
- 모듈 (`settings.gradle.kts`): `:app`, `:core:model`(순수 Kotlin JVM, `jvmToolchain(21)`), `:core:designsystem`, `:core:testing`.
- 검증: `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` — `project.yaml`·`CLAUDE.md`·가이드 8.2와 일치. `unitTest`는 `:core:model:test` 포함.
- 코드 스타일: ktlint `android_studio` 스타일, 최대 120자(`.editorconfig`). detekt 2.0.0-alpha.6 + compose-rules. 패키지 `app.picgather.core.model`. 계약 모델은 `@Serializable data class` + enum은 `@SerialName("소문자")`. KDoc 첫 줄에 "contracts/schemas/<name>.schema.json (schemaVersion 1) 의 Kotlin 표현." 형식.
- 에러 처리 (현재 Device 패턴): `ContractJson`(`ignoreUnknownKeys = false`, `explicitNulls = false`, `encodeDefaults = false`)이 모르는 필드를 `SerializationException`으로 거부. **schemaVersion·패턴·date-time 검사는 없다** (`Device.schemaVersion: Int`, `createdAt: String`). → AC-4·AC-5를 Android에서 만족하려면 새 검증 방식이 필요 (Grill 항목).
- 테스트 인프라: `core/model/src/test/kotlin/app/picgather/core/model/*ContractTest.kt`. fixture 로더 `ContractFixtures.load("<schema>")` — Gradle 테스트 태스크가 시스템 프로퍼티 `contracts.dir`(= `../contracts`)를 넘김(`core/model/build.gradle.kts`). `fixtures/<schema>/*.json`만 읽고 하위 디렉터리는 읽지 않는다. 비교는 `Json.parseToJsonElement` 동등성.

### ios
- 언어·라이브러리: Swift 6 (`swift-tools-version: 6.0`, `SWIFT_VERSION 6.0`), 외부 패키지 의존성 없음. 테스트는 Swift Testing(`import Testing`).
- 구조 (`PicGatherKit/Package.swift`): 타깃 `PicGatherCore`, `DesignSystem`, 테스트 타깃 `PicGatherCoreTests`. 앱 타깃 `PicGather/`(XcodeGen `project.yml`).
- 검증: `ios/scripts/check.sh` — `project.yaml`·`CLAUDE.md`와 일치. "APP TESTS WERE NOT RUN" 경고 시 앱 테스트 미실행 처리(picgather gate). 이번 작업은 패키지 테스트(`swift test`)에만 기댄다.
- 코드 스타일: `public struct <Name>: Codable, Equatable, Sendable`, 중첩 `enum ...: String, Codable, Sendable`, 기본값 있는 public memberwise init(`schemaVersion: Int = 1`), `private enum CodingKeys: String, CodingKey, CaseIterable`. SwiftLint(`--strict`, `identifier_name` 예외는 토큰 이름뿐).
- 에러 처리 (Device 패턴): 커스텀 `init(from:)`에서 모르는 키 → `ContractError.unknownField(String)`, `schemaVersion != 1` → `ContractError.unsupportedVersion(Int)`. 패턴·enum 외 형식 검사는 없음(enum은 Codable 디코딩 실패로 거부). `createdAt: String`.
- **공통 코드 위치 문제**: `ContractError`와 `private struct AnyKey`가 `Device.swift` 안에 있다. Asset에서 재사용하려면 `AnyKey`의 `private`을 풀거나 별도 파일로 옮겨야 한다 (Search-Before-Create 대상, 30 단계에서 결정·기록).
- 테스트 인프라: `PicGatherKit/Tests/PicGatherCoreTests/DeviceContractTests.swift`가 `#filePath`에서 상위로 5단계 올라가 `contracts/fixtures/device`를 찾는다. 공유 fixture 로더 없음(가이드상 `Testing` 타깃 ⏳). 비교는 `JSONSerialization` → `NSDictionary` 동등성.

### backend
- 언어·라이브러리 (`backend/functions/package.json`): TypeScript ^6.0.3 (ESM, `module: NodeNext`, `strict`, `noUncheckedIndexedAccess`, `exactOptionalPropertyTypes`), firebase-functions ^7.4.0, firebase-admin ^14.5.1, Vitest ^4.1.12, ESLint ^10 + typescript-eslint, firebase-tools ^15.37.0, @firebase/rules-unit-testing ^6.0.0.
- 구조: `src/index.ts`(`health` HTTPS 함수, region `asia-northeast3`), `src/health.ts`, `src/contracts/device.ts`. 테스트 `test/`(Vitest), `test-emulator/firestore.rules.test.ts`(Emulator).
- 검증: `npm run lint && npm run typecheck && npm test && npm run build && npm run test:emulator` — 일치.
- 코드 스타일: 파일 첫 줄 주석 "contracts/schemas/<name>.schema.json 의 TypeScript 표현 (ADR-0006: 스키마가 단일 출처)". `export interface` + 리터럴 유니언 타입, `schemaVersion: 1` 리터럴. 정규식·허용 키 집합은 모듈 상수(`DEVICE_ID`, `KEYS`). import 경로는 `.js` 확장자.
- 에러 처리: `parseDevice(input: unknown)` 수동 파서가 객체 여부 → 모르는 키 → schemaVersion → 필드별 형식을 검사해 `ContractError`(`device.ts`에 정의)를 던진다. `createdAt`은 `Date.parse` 결과가 NaN인지만 본다 (RFC 3339 엄격 검사 아님). **`ContractError`가 `device.ts`에 있으므로 Asset 파서는 재사용 위치를 정해야 함** (예: `src/contracts/errors.ts`로 이동 — 30 단계 결정).
- 테스트 인프라: `test/contracts/device.contract.test.ts` — `import.meta.dirname` 기준 `../../../../contracts/fixtures/device`를 `readdirSync`로 읽어 `it.each` 왕복(`JSON.parse(JSON.stringify(parse(raw)))` toEqual raw) + 모르는 필드 거부.
- Firestore / 규칙 / 트리거 (`codebase_hints.backend_summary`):
  - 컬렉션: 아직 없음. 스키마 description상 예정 경로 `users/{uid}/devices/{deviceId}`, `users/{uid}/assets/{sha256}` (M2).
  - 보안 규칙 `backend/firestore.rules`: 모든 경로 `allow read, write: if false` (M0). 이번 workitem에서 변경하지 않음(OOS).
  - Functions 트리거: `health`(onRequest)뿐. Firestore 트리거 없음.
  - Emulator: `firebase.json` auth 9099 / firestore 8080 / functions 5001, 프로젝트 `demo-picgather`(`.firebaserc`), runtime `nodejs22`.
  - 인증 방식: 미구현 (M2 Firebase Auth 예정).

### contracts
- `schemas/asset.schema.json` (title `Asset`, `additionalProperties: false`, 모든 필드 required):
  `schemaVersion` const 1 · `sha256` `^[a-f0-9]{64}$` · `sourceDeviceId` `^[A-Za-z0-9_-]{8,64}$` · `mediaType` enum `image|video` · `mimeType` enum `image/jpeg|image/heic|image/png|video/mp4|video/quicktime` · `byteSize` integer ≥ 1 · `capturedAt` string `format: date-time`.
- fixture: `fixtures/asset/jpeg-image.json` 1개(image/jpeg). video fixture 없음 → AC-1에서 추가 필요.
- `scripts/validate.mjs`: Ajv2020(`strict: true`) + ajv-formats로 `fixtures/<name>/*.json`을 모두 **유효해야 하는** 데이터로 검증. fixture 디렉터리의 하위 폴더는 무시. 즉 "거부돼야 하는 잘못된 fixture"를 `fixtures/asset/`에 두면 validate가 실패한다.

## 플랫폼 제약

| 항목 | android | ios | backend |
|---|---|---|---|
| SDK / 런타임 버전 | compileSdk 37 / targetSdk 36 / minSdk 29 (`app/build.gradle.kts`, `android/README.md`). `core:model`은 JVM `jvmToolchain(21)`. 빌드 JDK 21(Android Studio JBR) | iOS 17.0 배포 타깃(`project.yml`), 패키지 `.iOS(.v17), .macOS(.v14)`, Swift 6. Xcode 27.2 / iOS 27.2 시뮬레이터(`docs/TODO.md`) | Node 22 (`engines`, `firebase.json` runtime `nodejs22`). 로컬 설치 Node는 v25.3.0 (engines와 다름 — 현재 검증 통과 이력 있음, 참고만). Emulator 테스트는 JDK 필요 |
| 선언된 권한 | 없음 (`AndroidManifest.xml`: "M0: 권한 없음") | 사진 usage description 없음 (`project.yml`은 생성 Info.plist, 사진 키 없음) | 해당 없음 (규칙은 전부 거부) |
| 백그라운드 실행 | 해당 없음 (WorkManager 미도입, M1.5 예정) | 해당 없음 (BGTask·푸시 미도입, M3 예정) | 해당 없음 (Firestore·스케줄 트리거 없음) |

이번 workitem은 권한·백그라운드와 무관하다.

## 공통 코드 / 재사용 자산

### 인벤토리
| 플랫폼 | 카테고리 | 경로 | 이름 | 용도 |
|---|---|---|---|---|
| android | 직렬화 설정 | `android/core/model/src/main/kotlin/app/picgather/core/model/ContractJson.kt` | `ContractJson` | 계약 JSON 설정(모르는 필드 거부). Asset도 이것을 쓴다 |
| android | 계약 모델(참고 패턴) | `.../core/model/Device.kt` | `Device`, `Platform` | Asset 모델 작성 패턴 |
| android | 테스트 fixture 로더 | `android/core/testing/src/main/kotlin/app/picgather/core/testing/ContractFixtures.kt` | `ContractFixtures.load(schema)` | `contracts/fixtures/<schema>/*.json` 로드. `load("asset")`로 재사용 |
| android | 테스트 패턴 | `android/core/model/src/test/kotlin/app/picgather/core/model/DeviceContractTest.kt` | `DeviceContractTest` | fixturesExist / everyFixtureRoundTrips / unknownFieldIsRejected |
| ios | 계약 모델 + 에러 | `ios/PicGatherKit/Sources/PicGatherCore/Device.swift` | `Device`, `ContractError`(unknownField, unsupportedVersion), `AnyKey`(private) | Asset 디코딩에서 재사용 대상. `AnyKey`는 현재 파일 private |
| ios | 테스트 패턴 | `ios/PicGatherKit/Tests/PicGatherCoreTests/DeviceContractTests.swift` | `DeviceContractTests` | fixture 디렉터리 탐색 + 왕복 + 모르는 필드 거부 (로더는 테스트 안에 static으로 있음) |
| backend | 계약 파서 + 에러 | `backend/functions/src/contracts/device.ts` | `Device`, `parseDevice`, `ContractError`, `DEVICE_ID` 정규식 | `ContractError` 재사용 대상. `DEVICE_ID` 패턴은 Asset `sourceDeviceId`와 **같은 정규식** |
| backend | 테스트 패턴 | `backend/functions/test/contracts/device.contract.test.ts` | — | fixture 왕복 + 모르는 필드 거부 |
| contracts | 스키마 검증 | `contracts/scripts/validate.mjs` | `npm run validate` | 모든 fixture 검증 |

플랫폼 간 같은 개념이 따로 있는 곳 (cross-boundary 중복 후보, ADR-0006에 따라 "각 플랫폼 대응 코드"는 허용되는 중복):
- 기기 ID 패턴 `^[A-Za-z0-9_-]{8,64}$`: device 스키마 `deviceId`와 asset 스키마 `sourceDeviceId`가 같다. backend는 `DEVICE_ID` 상수로 이미 가짐 → Asset에서 재사용 가능.
- `ContractError`: iOS·backend에 각각 있고 Android는 `SerializationException`에 의존. 이름은 같지만 의미·형태가 다르다.

### Location-of-Truth 매핑
| 플랫폼 | 카테고리 | 표준 위치 | 새 코드 작성 규칙 |
|---|---|---|---|
| 공통 | 플랫폼 간 데이터 형식 | `contracts/schemas/`, `contracts/fixtures/<name>/` | 플랫폼별 스키마 정의 금지 (ADR-0006). 스키마 변경은 이번 OOS |
| android | 도메인·계약 모델 | `android/core/model` (`app.picgather.core.model`) | `Asset.kt` + enum. `ContractJson` 사용 |
| android | 계약 테스트 | `android/core/model/src/test/kotlin/app/picgather/core/model/` | `AssetContractTest.kt` |
| android | 테스트 Fake·fixture 로더 | `android/core/testing` | `ContractFixtures` 재사용, 새 로더 금지 |
| android | 디자인 토큰·컴포넌트 | `android/core/designsystem` | 이번 작업 무관 |
| android | 클라우드 어댑터 | `android/provider/<name>` (인터페이스 `provider/api`) — 예정 | 이번 작업 무관 |
| android | 로컬 DB·Repository | `android/core/data` — 예정 | Room 엔터티는 OOS |
| android | 미디어 스캔·해시·EXIF | `android/core/media` — 예정 | SHA-256 계산·MIME 판별은 OOS |
| android | 워커·업로드 큐 | `android/core/sync` — 예정 | 무관 |
| ios | 도메인·계약 모델 | `ios/PicGatherKit/Sources/PicGatherCore` | `Asset.swift`. `ContractError` 재사용 |
| ios | 계약 테스트 | `ios/PicGatherKit/Tests/PicGatherCoreTests` | `AssetContractTests.swift` |
| ios | 테스트 지원(fixture 로더) | `PicGatherKit` `Testing` 타깃 — 예정(없음) | 이번에 만들지 않는 것을 기본으로 함(Device 패턴대로 테스트 안에서 경로 계산). 공유 로더가 필요하면 Grill에서 결정 |
| ios | 디자인 토큰·컴포넌트 | `ios/PicGatherKit/Sources/DesignSystem` | 무관 |
| ios | 앱 타깃 | `ios/PicGather/` (App/, Tests/) | 무관 |
| backend | 계약 파서 | `backend/functions/src/contracts` | `asset.ts` (`Asset`, `parseAsset`) |
| backend | 계약 테스트 | `backend/functions/test/contracts` | `asset.contract.test.ts` |
| backend | Cloud Functions | `backend/functions/src` | 무관 (Asset용 함수 추가 금지) |
| backend | Firestore 보안 규칙 | `backend/firestore.rules` (+ `backend/functions/test-emulator/`) | 변경 OOS |
| backend | 저장소·Repository | 없음 (Firestore 접근 코드 미존재, M2) | OOS |

## 디자인 시스템

| 플랫폼 | 컴포넌트 | 토큰 (색상·간격·타이포) | 정의 파일 |
|---|---|---|---|
| android | `PicGatherTheme(darkTheme, content)` (MaterialTheme 래퍼). 공통 컴포넌트 없음 | `PgSpacing`(xs 4 / sm 8 / md 16 / lg 24 / xl 32 dp), `PgTheme.spacing`(`LocalPgSpacing`), Brand 색 | `android/core/designsystem/src/main/kotlin/app/picgather/core/designsystem/Theme.kt` |
| ios | 없음 | `PGSpacing`(xs~xl, Android와 같은 값), `PGColor.brand` | `ios/PicGatherKit/Sources/DesignSystem/Tokens.swift` |
| backend | 해당 없음 (`kind: server`) | — | — |

이번 workitem은 UI가 없어 디자인 시스템을 쓰지 않는다.

## 계약 ↔ 모델 매핑

| 계약 항목 | android | ios | backend | fixture 왕복 테스트 |
|---|---|---|---|---|
| `device.schema.json` | `core/model/.../Device.kt` (`Device`, `Platform`) | `PicGatherCore/Device.swift` (`Device`, `Device.Platform`) | `src/contracts/device.ts` (`Device`, `parseDevice`) | 3개 플랫폼 모두 있음 (왕복 + 모르는 필드 거부). schemaVersion 거부 테스트는 3곳 모두 없음, 구현은 iOS·backend만 |
| `asset.schema.json` | **없음** → `core/model/Asset.kt` 예정 | **없음** → `PicGatherCore/Asset.swift` 예정 | **없음** → `src/contracts/asset.ts` 예정 | 없음 (이번 workitem 대상) |

Device 패턴에서 읽은 플랫폼별 검사 수준 차이 (AC-4·AC-5 Grill 입력):

| 검사 | android (Device) | ios (Device) | backend (Device) |
|---|---|---|---|
| 모르는 필드 거부 | ✅ `ContractJson` | ✅ `ContractError.unknownField` | ✅ `ContractError` |
| schemaVersion == 1 | ❌ 없음 | ✅ `unsupportedVersion` | ✅ |
| enum 값 | ✅ (직렬화 실패) | ✅ (디코딩 실패) | ✅ |
| 문자열 패턴 | ❌ | ❌ | ✅ 정규식 |
| date-time | ❌ (String) | ❌ (String) | △ `Date.parse` NaN만 |
| 숫자 범위 | 해당 필드 없음 | 해당 필드 없음 | 길이 검사만 |

Asset 고유 고려 사항 (Grill에서 확인 권장):
1. `byteSize` 타입: 동영상은 2 GiB를 넘을 수 있다. Android `Long`, iOS `Int`(64비트), TS `number`(2^53까지 정확) 권장. 스키마에는 최댓값이 없다.
2. `mediaType`↔`mimeType` 일관성(예: `image` + `video/mp4`)은 스키마가 막지 않는다. 플랫폼에서 추가로 막으면 스키마보다 엄격해져 "스키마가 단일 출처" 원칙(ADR-0006)과 어긋날 수 있다. 스키마 변경은 OOS이므로 기본은 "검사하지 않음"을 권장.
3. `capturedAt` date-time 엄격도: 스키마는 RFC 3339 `date-time`. 플랫폼별 String 유지 + 검사 수준을 Grill에서 결정(AC-5에 이미 명시).
4. 잘못된 입력 테스트 데이터 위치: `validate.mjs`가 `fixtures/asset/*.json`을 모두 유효 데이터로 검사하므로 무효 fixture는 그 폴더에 둘 수 없다. 각 플랫폼 테스트 안에서 유효 fixture를 변형하는 방식(Device의 unknownField 테스트와 같음)이 기존 패턴이다.
5. Android는 schemaVersion 검사가 없으므로 AC-4를 위해 디코딩 후 검증(예: `init` 블록 `require`, 별도 validate 함수)이 필요하다. 방식 선택 시 Device도 함께 맞출지(범위 밖 수정 여부) Grill에서 결정 — 기본은 Device 미변경.

## 외부 API 정책 재확인

| API | 범위 / 인증 | 쿼터 | 심사 요건 | 확인일 | 출처 | 기존 기록과 차이 |
|---|---|---|---|---|---|---|
| (없음) | — | — | — | 2026-12-08 | `workitem.yaml` `external_apis: []` | 해당 없음 |

gate `codebase.external_api_policy_rechecked`: 대상 API가 없으므로 재확인할 항목 없음. advisory `picgather.provider_doc_updated`: 해당 없음.

## 비밀값 관리

- `.gitignore`(루트): `.env*`, `*.keystore`, `*.jks`, `google-services.json`, `GoogleService-Info.plist`, `**/secrets/`, `*.p8`, `*.p12`, `*.mobileprovision`, `android/local.properties`, `backend/**/*-debug.log`, `.omc/`.
- android: `android/local.properties`(존재, gitignore 대상 — SDK 경로). `google-services.json` 미도입.
- ios: xcconfig·`GoogleService-Info.plist` 없음.
- backend: `.firebaserc`는 `demo-picgather`(실 프로젝트 아님). 서비스 계정·`.env` 없음.
- 이번 workitem 유의: fixture의 `sha256`·`sourceDeviceId`는 가짜 값이어야 하고, 실사진 해시·실제 기기 ID를 쓰지 않는다. `secret_patterns`(`project.yaml`) 중 `.env`는 부분 문자열 검사 시 오탐 가능성이 있다(아래 후속 제안).

## 후속 제안
(이번 작업에서는 수정하지 않음)

1. `backend/` README(또는 nested 가이드) 없음 — Firestore 컬렉션·규칙·Emulator 사용법을 정리한 `backend/README.md` 추가 검토 (M2 때).
2. iOS `ContractError`·`AnyKey`, backend `ContractError`가 `Device` 파일 안에 있다. Asset 추가를 계기로 공통 파일(`ContractError.swift`, `src/contracts/errors.ts`)로 옮기는 리팩터는 30 단계 Search-Before-Create에서 결정하고 impl-report.md에 기록.
3. Android `Device`는 schemaVersion을 검사하지 않아 iOS·backend와 동작이 다르다. Asset에서 검사 방식을 정한 뒤 Device 정렬은 별도 workitem 후보.
4. iOS 공유 fixture 로더(가이드 4.3의 `Testing` 타깃 ⏳)가 없어 테스트마다 `#filePath` 5단계 경로 계산을 복사하게 된다. 계약이 늘면 공통화 후보.
5. `contracts/validate.mjs`는 "거부돼야 하는" fixture를 지원하지 않는다. 플랫폼 간 거부 사례를 공유하려면 `fixtures-invalid/<name>/` 같은 규약을 새로 정해야 한다 (스키마·도구 변경이므로 별도 workitem/ADR).
6. 스키마가 `mediaType`↔`mimeType` 조합을 제약하지 않는다. 필요하면 schemaVersion 2 검토(별도 workitem).
7. 로컬 Node v25.3.0 vs `engines.node: "22"`. 검증은 통과해 왔으나 Cloud Functions 런타임과 맞추려면 nvm 등으로 22 사용 권장 (문서화 후보).
8. 가이드 8.3-2의 fixture 위치(`core/testing/fixtures/`, iOS `Testing/Fixtures/`)는 HTTP 기록 응답용이고 아직 없다. 계약 fixture(`contracts/fixtures/`)와 구분된다는 점을 가이드에 한 줄 명시하면 혼동이 줄어듦.
9. `project.yaml` `secret_patterns`의 `.env`, `.p8` 등은 단순 부분 문자열로 검사하면 오탐(예: `.environment`, 문서 속 언급)이 날 수 있다. 40 단계에서 "파일명 패턴"과 "내용 패턴"을 구분해 적용하는지 하네스 지시문 점검 필요.
