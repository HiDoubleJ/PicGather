# 코드베이스 요약 — android-gdrive-upload

> 생성: stage 10 (2026-12-12) · 소비: stage 20, 30, 40
> 대상: android (`../../../android`) · 계약: `../../../contracts` · 외부 API: google-drive
> 판단이 필요한 곳은 보수적으로 고르고 "(보수적 선택)"으로 표시했다. 확정은 Grill에서 한다.

## 현재 Phase

- Phase: `exempt` (`ai-sdlc/project.yaml` `project.phase`)
- 근거 ADR: `docs/adr/0007-exempt-from-two-phase-flow.md` — 상위 2-Phase 흐름(순정 Android → React + Spring Boot + PostgreSQL)과 상위 폴더 구성은 적용하지 않음. 상위의 "공통 개발 원칙"과 "AI-SDLC 개발 프로세스"는 따름.
- 허용 범위 (`phase_exemption.scope`): Android(Kotlin/Compose) + iOS(Swift/SwiftUI) 네이티브 앱 + Firebase 제어 서버(메타데이터만) + `contracts/` JSON Schema. 마일스톤(`docs/DEVELOPMENT_GUIDE.md` 5장) 순서를 따름. 새 플랫폼·서버 스택, 서버에 사진 원본 저장, iCloud 비공개 API는 범위 밖(새 ADR 필요).
- 이번 작업의 마일스톤: **M1** (Android: Google Drive 중계 업로드). M1.5(감지·백그라운드 큐), M2(Firebase 연동), M3(iOS) 기능은 이 workitem 범위 밖 — PRD의 범위 외와 일치.
- Phase 2 이전 작업 여부: 아님 (`migration_source: ""`).

## AI 가이드 출처

| 플랫폼 | 1차 출처 | 2차 출처 | 코드 샘플링 (보충) | 신뢰도 |
|---|---|---|---|---|
| android | `CLAUDE.md`(루트, `@../CLAUDE.md` → `04.AppProject/CLAUDE.md`). nested `android/CLAUDE.md`·`AGENTS.md` 없음 | `docs/DEVELOPMENT_GUIDE.md`(4·5·8·9장), `docs/adr/0001~0008`, `docs/providers/google-drive.md`, `docs/TODO.md`, `android/README.md`, `contracts/README.md`, `ai-sdlc/project.yaml`, `ai-sdlc/policies/picgather-rules.yaml` | 5파일: `core/model/.../Asset.kt`(57줄), `core/designsystem/.../Theme.kt`(38), `app/.../MainActivity.kt`(41), `core/testing/.../ContractFixtures.kt`(23), `core/model/src/test/.../AssetContractTest.kt`(앞 100줄). 설정 파일(`libs.versions.toml`, `*.gradle.kts`, `AndroidManifest.xml`, `detekt.yml`, `strings.xml`)은 제외 | ✅ (가이드 최종 커밋 2026-12-12, 최신 커밋과 같음) · 일부 ⚠️ 아래 Phase D 참고 |

### 신뢰도 점검 (Phase D)
- 가이드 최신성: `CLAUDE.md`, `DEVELOPMENT_GUIDE.md`, `android/README.md` 마지막 커밋 2026-12-12 → 오래됨 아님. 작업 트리에 docs 4개 파일이 커밋 전 수정 상태(Drive 클라이언트 간 접근 조사 반영)이며 이 요약은 수정된 내용을 기준으로 함.
- 핵심 도구 확인: detekt `2.0.0-alpha.6` + compose-rules `0.6.8`이 `libs.versions.toml`·루트 `build.gradle.kts`에 실제로 있음 ✅. `unitTest` 루트 태스크 존재 ✅.
- ⚠️ 가이드와 불일치(실제 기준):
  - `project.yaml` `design_system`은 "MaterialTheme + Pg* 토큰·**컴포넌트**"라고 하지만 실제 `core/designsystem`에는 컴포넌트가 없고 `PicGatherTheme`, `PgTheme.spacing`(PgSpacing)만 있다.
  - 가이드 4.2절 "네트워크 OkHttp / Retrofit", "DI Hilt (M1에서 도입)", "로컬 DB Room"은 계획이며 카탈로그에 없다 (아래 "Grill 확인 필요").
  - 가이드 4.2절 "사진 접근: `READ_MEDIA_IMAGES/VIDEO`, `ACCESS_MEDIA_LOCATION`"은 M1.5 이후 계획. 이번 PRD는 Photo Picker로 권한 없이 진행하는 것이 목표.

## 프로젝트 문서 요약

- **상위 공통 하네스 (`04.AppProject/CLAUDE.md`)**: 하드코딩 금지(설정·상수로 분리, 비밀키 커밋 금지), 범위 밖 개발 금지, 에러를 조용히 숨기지 않기(빈 catch·실패를 성공으로 둔갑 금지), 라이브러리 임의 추가 금지(Grill 승인), 300줄 넘으면 분리 검토, 작은 단위로 진행·검증. AC 중심, 모든 AC에 플랫폼 태그(`[Android-only]`, `[Contracts]`), TDD vertical slice, 테스트에서 실제 외부 API 호출 금지, skip/only 금지, Search-Before-Create 결과를 impl-report.md에 기록, 파이프라인은 커밋하지 않음.
- **루트 `CLAUDE.md`**: 문서 한국어·코드 영어. 비밀값(OAuth secret, 토큰, `google-services.json` 운영 값, 실사진, 계정 정보) 커밋 금지. 테스트는 Fake/MockWebServer/Emulator만. 플랫폼 간 데이터 형식은 `contracts/`에 먼저 정의하고 fixture 왕복 테스트.
- **유효한 ADR**:
  - 0001 — 제어 서버 + BYOC. 서버는 메타데이터만, 원본은 클라이언트가 사용자 클라우드로 직접 전송 (단기 중계 저장소는 0008로 철회)
  - 0002 — icloud.com 비공개 API 금지 (Android 작업과 무관하지만 Android에서 iCloud 엔드포인트 호출 금지)
  - 0003 — Google Drive는 `drive.file`만. 범위 확대는 새 ADR
  - 0004 — 제어 서버 Firebase. 이번 범위에서는 연동하지 않음(M2)
  - 0005 — 모노레포
  - 0006 — 계약은 `contracts/` JSON Schema가 단일 출처. **"중계 파일 메타데이터"의 형식도 계약 대상으로 명시**되어 있음
  - 0007 — 2-Phase 흐름 면제
  - 0008 — 범위를 "Android 사진 → iCloud 사진"으로 한정. 중계지는 사용자 Google Drive 하나. iOS가 저장 확인 후 Drive 사본 삭제. 다중 클라우드 추상화(`CloudProvider`) 금지, **Fake를 끼울 만큼만 인터페이스로 감쌈**. Android·iOS OAuth 클라이언트는 같은 Cloud 프로젝트에.
- **개발 지침 관련 장**:
  - 2.1절 원칙: 원본 소스는 `MediaStore`, 중복 판단은 SHA-256, **EXIF·촬영일 보존, 재인코딩 금지**.
  - 4.3절 예정 모듈: `core/data`(Room, Repository), `core/media`(스캔·해시·EXIF), `core/sync`(워커·큐), `provider/gdrive`(Drive 중계), `feature/{onboarding,settings,status}`. 모듈 추가 시 `settings.gradle.kts`와 루트 `unitTest`에 함께 등록.
  - 5장 M1 완료 기준: `drive.file` 로그인, 사진 1장 원본 업로드, 해시 중복 방지, EXIF 보존 (Fake와 MockWebServer로 검증).
  - 8.3절: 실네트워크 금지, 기록된 응답 fixture는 `core/testing/fixtures/`(토큰·개인정보 마스킹), 공개 인터페이스로 검증.
  - 9장: 토큰은 Keystore 기반 암호화 + DataStore (`EncryptedSharedPreferences`는 deprecated). 위치 EXIF가 필요할 때만 `ACCESS_MEDIA_LOCATION`. 메타데이터에 위치 정보 금지. Drive는 앱이 만든 파일만.
- **`docs/TODO.md`**: 6번 Drive 클라이언트 간 접근 — 문서 조사상 같은 프로젝트면 공유 가능성 높음, 실험은 M3 착수 전(👤). 4번 detekt 정식판 확인 항목 "M1 시작 때 한 번 확인"이 열려 있음(이번 stage에서 확인하지 않음 → 후속 제안).

## 플랫폼별 구조

### android
- **언어·빌드** (`android/gradle/libs.versions.toml`, `android/README.md`): AGP 9.5.1(내장 Kotlin, `kotlin-android` 플러그인 없음), Gradle 9.8.1, Kotlin 2.4.21, JDK 21(`jvmToolchain(21)`), configuration cache·build cache 켜짐.
- **카탈로그에 이미 있는 라이브러리**:

  | 라이브러리 | 버전 | 실제 사용 모듈 |
  |---|---|---|
  | Compose BOM (`ui`, `material3`, `ui-tooling(-preview)`) | 2026.09.00 | designsystem(api), app |
  | `androidx.activity:activity-compose` | 1.13.0 | app — **Photo Picker 계약(`PickVisualMedia`, 1.7.0+) 사용 가능** |
  | `androidx.core:core-ktx` | 1.19.1 | app |
  | `androidx.lifecycle:lifecycle-runtime-ktx` | 2.11.0 | app (viewmodel-compose는 카탈로그에 없음) |
  | `kotlinx-serialization-json` | 1.13.0 | core:model |
  | `kotlinx-coroutines-test` | 1.11.0 | 카탈로그만 (코루틴 런타임 `kotlinx-coroutines-core/android`는 직접 선언 없음) |
  | JUnit4 / Robolectric | 4.13.2 / 4.18.1 | app 테스트 |
  | MockK / Turbine | 1.14.12 / 1.2.1 | 카탈로그만 |
  | Spotless(ktlint 1.8.0) / detekt 2.0.0-alpha.6 + compose-rules 0.6.8 | — | 루트 |

  카탈로그에 **없음**: OkHttp, MockWebServer, Retrofit, Google Play services Auth, Credential Manager, Drive 클라이언트, ExifInterface, Hilt/KSP, Room, DataStore, WorkManager, lifecycle-viewmodel-compose.
- **모듈 구조** (`android/settings.gradle.kts`): `:app`, `:core:model`(순수 Kotlin JVM), `:core:designsystem`(Android library), `:core:testing`(순수 Kotlin JVM). 패키지 루트 `app.picgather`, 모듈별 `app.picgather.core.<name>`. 소스는 `src/main/kotlin`, `src/test/kotlin` (detekt `source`가 이 경로만 검사 — 새 모듈도 `kotlin/` 디렉터리 사용 필수).
- **빌드/테스트/lint 명령**: `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (JDK 21). `project.yaml` `verify`와 루트 `CLAUDE.md`가 같음 ✅. `unitTest`는 `:app:testDebugUnitTest`, `:core:designsystem:testDebugUnitTest`, `:core:model:test`, `:core:testing:test`에 의존 — **새 모듈은 여기와 `settings.gradle.kts`에 직접 추가**해야 검증에 포함됨.
- **코드 스타일** (샘플링 근거):
  - ktlint(android_studio 스타일), Kotlin 공식 코드 스타일. 상수는 `private const val SCREAMING_CASE`, 정규식도 `private val` 최상위.
  - 계약 모델은 `@Serializable data class` + `init { require(...) }`로 스키마 제약 검사 → 위반 시 `IllegalArgumentException`. 직렬화는 공용 `ContractJson` 인스턴스 사용(`core/model/ContractJson.kt`).
  - 열거형은 `@SerialName("image/jpeg") IMAGE_JPEG` 형태.
  - 공유 후보 표시 주석 `// SHARED-CANDIDATE: ... 사유: ...` 관례가 있음 (Asset.kt).
  - Compose: `Scaffold` + `PgTheme.spacing.md` 패딩, 문자열은 `stringResource(R.string.*)` (`app/src/main/res/values/strings.xml`). Composable 함수명 PascalCase(detekt `FunctionNaming` 예외), `MagicNumber`는 Composable·Preview·프로퍼티 선언에서 예외.
  - 에러 처리: 현재 결과 타입(`Result`/sealed) 관례 없음 — 새로 정해야 함 (Grill 확인 필요).
- **테스트 인프라**:
  - JVM 단위 테스트(JUnit4). Android 의존 코드는 Robolectric(`app`에 `unitTests.isIncludeAndroidResources = true`).
  - 계약 fixture 로더 `ContractFixtures.load("asset")` — 시스템 프로퍼티 `contracts.dir`를 모듈 test 태스크에서 넘김(`core/model/build.gradle.kts` 참고). 다른 모듈에서 쓰려면 같은 설정 필요.
  - `core/testing`은 순수 JVM 모듈이라 Android 타입(Uri, Context)에 의존하는 Fake는 넣을 수 없음 → Android용 테스트 대역 위치를 정해야 함 (Grill 확인 필요).
  - `core/testing/fixtures/`(가이드 8.3절의 기록 응답 위치)는 아직 없음.
  - 테스트 예: `AssetContractTest` — fixture 왕복, 필드 하나를 바꿔 거부 확인 (`assertRejectedByModel` / `assertRejectedByDecoding` 분리).

## 플랫폼 제약

| 항목 | android |
|---|---|
| SDK / 런타임 버전 | compileSdk 37 / targetSdk 36 / **minSdk 29** (`app/build.gradle.kts`, `core/designsystem/build.gradle.kts`). README: "minSdk 29는 M1 Grill에서 재확인". JDK 21. applicationId·namespace `app.picgather`, versionName 0.1.0 |
| 선언된 권한 | **없음** (`app/src/main/AndroidManifest.xml` 주석 "M0: 권한 없음"). ⚠️ `INTERNET`도 선언되지 않음 — Drive 업로드에 필요(일반 권한, 런타임 요청 불필요). Photo Picker는 미디어 권한 불필요. API 29~30 기기에서 Picker 백포트를 받으려면 매니페스트에 `com.google.android.gms.metadata.ModuleDependencies` 서비스 항목 추가 필요(없으면 `ACTION_OPEN_DOCUMENT`로 자동 대체, 역시 권한 불필요). `allowBackup="false"` |
| 백그라운드 실행 | **해당 없음** (이번 범위는 포그라운드 수동 업로드. WorkManager·ContentObserver는 M1.5). 참고: 업로드 중 프로세스 종료·화면 회전 시 동작은 Grill에서 범위 확인 필요. Picker URI 접근은 기본적으로 앱 종료/재부팅까지 유효(`takePersistableUriPermission`으로 연장 가능, 최대 5,000건) |

## 공통 코드 / 재사용 자산

### 인벤토리
| 플랫폼 | 카테고리 | 경로 | 이름 | 용도 |
|---|---|---|---|---|
| android | 계약 모델 | `core/model/src/main/kotlin/app/picgather/core/model/Asset.kt` | `Asset`, `MediaType`, `MimeType` | Asset 계약 v1. init에서 sha256(소문자 hex 64), sourceDeviceId(`^[A-Za-z0-9_-]{8,64}$`), byteSize≥1, capturedAt(RFC 3339) 검사. **AC-2 메타데이터 생성 시 재사용** |
| android | 계약 모델 | `core/model/.../Device.kt` | `Device` | Device 계약 (검사 수준이 Asset보다 낮음 — 이전 workitem OOS-2) |
| android | 직렬화 | `core/model/.../ContractJson.kt` | `ContractJson` | 계약 JSON 공용 설정 (알 수 없는 필드 거부) |
| android | 검증 헬퍼 | `core/model/.../Rfc3339.kt` | `Rfc3339.isDateTime` | RFC 3339 date-time 검사. capturedAt 생성 결과 검증에 재사용 |
| android | 디자인 시스템 | `core/designsystem/.../Theme.kt` | `PicGatherTheme`, `PgTheme.spacing`, `PgSpacing` | 테마·간격 토큰 |
| android | 테스트 지원 | `core/testing/.../ContractFixtures.kt` | `ContractFixtures.load` | contracts fixture 로더 |
| android | 앱 | `app/.../MainActivity.kt` | `MainActivity`, `HomePlaceholder` | 자리표시 화면. AC-1 화면이 대체할 위치 |
| android | 앱 테스트 | `app/src/test/.../MainActivityTest.kt` | — | Robolectric 스모크 테스트 |
| 없음 | 해시·EXIF·MIME 판별 | — | — | **없음** (이전 workitem OOS-5가 M1 `core/media`로 미룸) |
| 없음 | HTTP·Drive·인증 | — | — | **없음** |
| ios/backend (참고) | 계약 모델 | `ios/PicGatherKit/Sources/PicGatherCore/Asset.swift`, `backend/functions/src/contracts/asset.ts` | `Asset`, `parseAsset` | 같은 Asset 계약의 다른 플랫폼 구현. 중계 파일 메타데이터를 계약화하면 iOS(M3)도 같은 정의를 써야 함 |

### Location-of-Truth 매핑
| 플랫폼 | 카테고리 | 표준 위치 | 새 코드 작성 규칙 |
|---|---|---|---|
| 공통 | 플랫폼 간 데이터 형식 | `contracts/` (`schemas/*.schema.json`, `fixtures/<name>/`) | 플랫폼별 정의 금지. 중계 파일 메타데이터(appProperties 형식)도 여기 먼저 (ADR-0006) |
| android | 도메인·계약 모델 | `core/model` ✅ | 순수 Kotlin. Android 타입 의존 금지 |
| android | 디자인 토큰·컴포넌트 | `core/designsystem` ✅ | 색상·dp 하드코딩 금지. 새 컴포넌트는 impl-report.md에 정당화 |
| android | 테스트 Fake·fixture | `core/testing` ✅ (순수 JVM) | Android 타입이 필요한 대역 위치는 Grill에서 결정 (제안: 각 모듈 `src/test` 또는 `core/testing`을 Android library로 전환) |
| android | 미디어(해시·EXIF·MIME) | `core/media` ⏳ 예정 | SHA-256은 `java.security.MessageDigest`(새 의존성 불필요). 위치 정보는 결과에 넣지 않음 |
| android | Google Drive 중계 (+ 인증 제안) | `provider/gdrive` ⏳ 예정 | 다중 클라우드 공통 모듈·`CloudProvider` 금지 (ADR-0008). Fake를 끼울 인터페이스 하나만 |
| android | 인증·권한(Google 계정, `drive.file`) | **미정** — 제안: `provider/gdrive` 안에 두거나 `core/auth` 신설 | Grill 결정. Play services 호출은 인터페이스로 감싸 Fake 대체 |
| android | 로컬 DB·Repository | `core/data` ⏳ 예정 | 이번 범위에서 필요한지 Grill 결정 (보수적 선택: AC-4는 Drive 조회로 충족 가능 → Room은 M1.5로 미룸 제안) |
| android | 워커·업로드 큐 | `core/sync` ⏳ 예정 | 이번 범위 밖 (M1.5) |
| android | 화면(UI 상태·ViewModel) | `app` 또는 `feature/*` ⏳ 예정 | 가이드 4.3절 `feature/{onboarding,settings,status}`. 이번 화면 위치는 Grill 결정 (보수적 선택: 화면 1개라 `app` 안에 두고 feature 모듈 분리는 보류) |
| android | 설정값(OAuth 서버 클라이언트 ID 등) | **미정** — 제안: `local.properties`/Gradle 속성 → `BuildConfig` | 하드코딩·커밋 금지 |

## 디자인 시스템

| 플랫폼 | 컴포넌트 | 토큰 (색상·간격·타이포) | 정의 파일 |
|---|---|---|---|
| android | **없음** (Pg* 컴포넌트 미구현. Material 3 기본 컴포넌트 `Scaffold`, `Text` 등만 사용) | 색상: `lightColorScheme(primary = 0xFF2F6FED)` / `darkColorScheme(primary = 0xFF9DB8FF)`만 지정, 나머지는 M3 기본값. 간격: `PgTheme.spacing` = xs 4 / sm 8 / md 16 / lg 24 / xl 32 dp. 타이포: M3 기본 `MaterialTheme.typography` (커스텀 없음). `LocalPgSpacing`은 private, detekt 허용 목록 등록 | `android/core/designsystem/src/main/kotlin/app/picgather/core/designsystem/Theme.kt` |

AC-1·AC-5의 상태 표시(로그인 버튼, 진행 표시, 오류 문구)는 M3 기본 컴포넌트(`Button`, `LinearProgressIndicator`/`CircularProgressIndicator`, `Text`)와 `MaterialTheme.colorScheme.error` 등 기존 토큰으로 구현 가능하다. 새 Pg 컴포넌트가 필요하면 impl-report.md에 정당화를 기록한다.

## 계약 (contracts.path가 있을 때)

- 검증 방식 (`contracts/scripts/validate.mjs`, `npm run validate`): Ajv 2020 + ajv-formats, `strict: true`. `schemas/*.schema.json`마다 `fixtures/<name>/*.json` **모든 파일이 유효해야 함**. fixture 폴더가 없거나 비면 실패. **거부 사례(invalid) fixture는 지원하지 않음** — 거부 사례는 각 플랫폼 테스트에서 필드를 바꿔 검사(`AssetContractTest` 방식).
- 규칙 (`contracts/README.md`): 스키마를 바꾸면 `schemaVersion`을 올리고 관련 플랫폼 왕복 테스트를 같은 workitem에서 갱신.

| 스키마 | 버전 | fixture (개수·위치) | 비고 |
|---|---|---|---|
| `asset.schema.json` | `schemaVersion` const 1 | 3개 — `contracts/fixtures/asset/` (`jpeg-image.json`, `heic-image.json`, `mp4-video.json`) | 필수: schemaVersion, sha256, **sourceDeviceId**, mediaType, mimeType(jpeg/heic/png/mp4/quicktime), byteSize, capturedAt(date-time). `additionalProperties: false`. 설명상 Firestore `users/{uid}/assets/{sha256}` 문서 형식. 위치·썸네일 없음 |
| `device.schema.json` | (확인 생략) | 2개 — `contracts/fixtures/device/` | 이번 범위와 직접 관련 없음. `deviceId` 패턴이 Asset `sourceDeviceId`와 같음 |
| (없음) 중계 파일 메타데이터 | — | — | ADR-0006은 "중계 파일 메타데이터"도 계약 대상이라고 함. Drive `appProperties`에 무엇을 어떤 키로 넣을지 정의된 스키마 없음 → Grill 확인 필요 |

## 계약 ↔ 모델 매핑 (계약이 있을 때)

| 계약 항목 | android | ios (참고) | backend (참고) | fixture 왕복 테스트 |
|---|---|---|---|---|
| Asset | `core/model/.../Asset.kt` (`Asset`, `MediaType`, `MimeType`) | `PicGatherKit/Sources/PicGatherCore/Asset.swift` | `functions/src/contracts/asset.ts` (`parseAsset`) | ✅ 세 플랫폼 모두 (`AssetContractTest.kt`, `AssetContractTests.swift`, `asset.contract.test.ts`) |
| Device | `core/model/.../Device.kt` | (PicGatherCore) | (contracts) | ✅ android `DeviceContractTest.kt` |
| 중계 파일 메타데이터 (Drive appProperties) | 없음 | 없음 (M3에서 읽어야 함) | 해당 없음 | 없음 |

## 외부 API 정책 재확인

확인일: **2026-12-12** (공식 문서 웹 재확인). 라이브러리 버전은 같은 날 Maven Central / Google Maven 메타데이터로 확인.

| API | 범위 / 인증 | 쿼터 | 심사 요건 | 확인일 | 출처 | 기존 기록과 차이 |
|---|---|---|---|---|---|---|
| Google Drive API v3 | `drive.file` — 앱이 만들었거나 사용자가 Picker로 앱에 연 파일에 대해 파일 단위 접근. `files.list`의 허용 범위에 `drive.file` 포함. 공식 Java 폴더 생성 예제가 `DriveScopes.DRIVE_FILE`을 사용 → **앱이 만든 폴더·파일 생성과 검색 가능**. 단 "drive.file이면 검색 결과가 앱 접근 가능 파일로 제한된다"는 문장은 문서에 명시 없음(동작상 그렇게 알려져 있음, 실기기 수동 QA로 확인) | 프로젝트 1,000,000 단위/분, 사용자별 325,000 단위/분 (읽기 5, list 100, 쓰기 50, 다운로드 200 단위). 사용자별 업로드 **750 GB/일**, 파일 최대 **5 TB**. 일일 요청 상한 없음. 초과 시 403 `userRateLimitExceeded`/`rateLimitExceeded` 또는 429 | 비민감 범위 → 기본 OAuth 앱 인증(브랜딩·개인정보처리방침 URL)만. 제한 범위 심사·CASA 불필요 | 2026-12-12 | https://developers.google.com/workspace/drive/api/guides/api-specific-auth · https://developers.google.com/workspace/drive/api/guides/limits · https://developers.google.com/workspace/drive/api/reference/rest/v3/files/list · https://developers.google.com/workspace/drive/api/guides/folder | 범위·심사는 기존과 같음. **쿼터·업로드 방식·오류 코드·appProperties는 기존 기록에 없음** → 후속 제안 |
| Drive 업로드 방식 | simple(`uploadType=media`): 5 MB 이하, 메타데이터 없음 → **appProperties를 붙일 수 없어 이번 용도에 부적합**. multipart: 5 MB 이하, 메타데이터+데이터 한 요청(`multipart/related`, JSON 먼저). resumable: 5 MB 초과 권장, 첫 POST에 JSON 메타데이터 → `Location` 헤더의 세션 URI(1주 유효)로 데이터 전송, 청크는 256 KB 배수(마지막 제외), 진행 확인은 빈 PUT + `Content-Range: bytes */N`(308=계속, 200/201=완료, 404=세션 만료). 문서는 resumable을 **작은 파일에도 쓸 수 있는 좋은 기본값**으로 언급 | — | — | 2026-12-12 | https://developers.google.com/workspace/drive/api/guides/manage-uploads | 기존 기록 없음. PRD 참고사항("단순 업로드는 크기 제한")과 일치 |
| Drive 오류 코드 | 400 `badRequest`, 401 `authError`(토큰 만료·범위 누락 → 토큰 갱신, 실패 시 재인증), 403 `storageQuotaExceeded`(사용자 저장 공간 초과 → 사용자에게 안내, 재시도 무의미), 403 `userRateLimitExceeded`/`rateLimitExceeded`·429(지수 백오프 재시도), 403 `dailyLimitExceeded`, 403 `appNotAuthorizedToFile`/`insufficientFilePermissions`, 403 `activeItemCreationLimitExceeded`, 403 `numChildrenInNonRootLimitExceeded`(폴더당 직계 50만 개), 404 `notFound`, 500/502/503/504(지수 백오프). resumable 중 4xx면 새 세션으로 재시작, 5xx·응답 없음은 재개 | — | — | 2026-12-12 | https://developers.google.com/workspace/drive/api/guides/handle-errors | 기존 기록 없음 |
| Drive appProperties / 검색 | `appProperties`는 설정한 앱만 볼 수 있음(`properties`는 모든 앱 공개). 키+값 합계 **124바이트(UTF-8)**, 파일당 앱별 비공개 속성 30개. 검색: `appProperties has { key='sha256' and value='<hex>' }`, `'<folderId>' in parents`, `mimeType = 'application/vnd.google-apps.folder'`, `trashed = false`를 `and`로 결합. `parents`는 직계만. `pageSize` 최대 1000. sha256 hex(64자) + 짧은 키는 124바이트 안에 들어감 | — | — | 2026-12-12 | https://developers.google.com/workspace/drive/api/guides/properties · https://developers.google.com/workspace/drive/api/guides/search-files | 기존 기록 없음. ⚠️ 문서는 비공개 속성 가시성을 "OAuth 2.0 client ID로 인증한 요청"과 연결해 설명하고 Cloud 프로젝트 단위인지 명시하지 않음 → M3에서 iOS가 Android가 쓴 appProperties를 읽을 수 있는지도 TODO 6번 실험에 포함 필요 |
| Android 권한 요청 (Google Identity) | **인증(로그인)은 Credential Manager**(`androidx.credentials` + `googleid`, Sign in with Google), **권한(scope)은 `AuthorizationClient`**(`Identity.getAuthorizationClient(...).authorize(AuthorizationRequest)` → `hasResolution()`이면 `PendingIntent`를 `StartIntentSenderForResult`로 실행). 두 흐름은 분리하고, scope는 필요한 행동 시점에 요청 권장. 액세스 토큰 수명 1시간, Play services가 로컬 캐시하고 이후 `authorize()` 재호출로 사용자 상호작용 없이 재발급. 무효 토큰은 `clearToken()`. 리프레시 토큰은 기기에 저장하지 말 것(서버용 offline access). `revokeAccess()`는 앱의 모든 scope 철회. 권한 응답에는 계정 정보가 없음 → 계정 표시는 Credential Manager 로그인 결과 또는 `openid/email/profile` scope + userinfo 호출로 얻음. 설정: Cloud Console에 Android 클라이언트(패키지명 + SHA-1) + (Credential Manager용) Web 클라이언트 ID | — | Android 클라이언트에는 client secret 없음. Credential Manager의 serverClientId(Web 클라이언트 ID)는 비밀은 아니지만 설정값으로 분리 | 2026-12-12 | https://developer.android.com/identity/authorization · https://developer.android.com/identity/sign-in/legacy-gsi-migration | 기존 기록 없음. **구 `GoogleSignIn`/`GoogleSignInClient`(play-services-auth)는 deprecated, 향후 SDK에서 제거 예정** → 사용 금지 권고 |
| Android Photo Picker | API 30+ (Google System Updates 받는 기기)에서 기본 제공. API 19~29 및 Android Go 11·12는 매니페스트 `ModuleDependencies` 항목으로 Play services 백포트 설치, 불가하면 `ACTION_OPEN_DOCUMENT`로 자동 대체. `androidx.activity` 1.7.0+의 `PickVisualMedia` + `PickVisualMediaRequest(ImageOnly)`. **런타임 권한 불필요** → minSdk 29에서 권한 없이 사용 가능. 공식 문서는 `READ_MEDIA_IMAGES/VIDEO`가 Play 정책상 제한된 권한이며 Picker 사용을 권장 | 앱당 미디어 grant 최대 5,000 | — | 2026-12-12 | https://developer.android.com/training/data-storage/shared/photo-picker · https://developer.android.com/training/data-storage/shared/media | 기존 기록 없음. ⚠️ **위치 EXIF 문제(아래)** |
| Photo Picker와 원본 바이트 | scoped storage에서 시스템은 사진 위치 정보를 **기본으로 숨긴다**. 정확한 원본 바이트는 `ACCESS_MEDIA_LOCATION` 권한 + `MediaStore.setRequireOriginal(uri)`로 얻음(공식). **Photo Picker는 위치 EXIF를 제거한 바이트를 준다는 개발자 보고**가 있고(이슈 트래커 243294058), `ACCESS_MEDIA_LOCATION`이 있어도 Picker URI는 redact된다는 보고가 있음. 2026년 8월 Mainline 업데이트로 Picker에 "위치 포함" 사용자 선택 API가 생겼다는 보도가 있으나 **공식 개발자 문서는 확인하지 못함(미확인)** | — | — | 2026-12-12 | 공식: https://developer.android.com/training/data-storage/shared/media#location-info-photos · 비공식: https://issuetracker.google.com/issues/243294058 , https://www.androidauthority.com/android-photo-picker-location-3683074/ | 기존 기록 없음. **PRD AC-3 "올라간 파일의 바이트는 원본과 같다(EXIF 포함)"와 충돌 가능** → Grill 핵심 결정 |

## 비밀값 관리

- `android/local.properties` — 존재, `sdk.dir`만 있음. 루트 `.gitignore`에 `android/local.properties` 포함 ✅.
- 루트 `.gitignore`: `.env`, `.env.*`, `*.keystore`, `*.jks`, `google-services.json`, `GoogleService-Info.plist`, `**/secrets/`, `*.p8`, `*.p12`, `*.mobileprovision`.
- `project.yaml` `secret_patterns`: 파일명(위 목록) + 내용(`AIza`, `-----BEGIN`, `client_secret`, `refresh_token`). ⚠️ 40단계 gate는 변경분 **내용**에서 `refresh_token` 문자열을 찾으므로, 코드에 이 식별자를 쓰면(예: 주석·변수명) 오탐 차단될 수 있음 — 30단계 주의.
- 이번 작업에서 필요한 설정값: Android OAuth 클라이언트는 패키지명 + 서명 SHA-1로 식별되어 **앱 안에 넣을 값이 없음**. Credential Manager(Sign in with Google)를 쓰면 Web 클라이언트 ID(serverClientId)가 필요 — 비밀은 아니지만 하드코딩 금지 원칙에 따라 `local.properties`/Gradle 속성 → `BuildConfig` 주입 제안 (값이 없을 때 빌드·테스트가 깨지지 않게 기본값 처리 필요).
- 토큰: `AuthorizationClient`가 액세스 토큰을 Play services 안에서 캐시·재발급하므로 **앱이 토큰을 저장할 필요가 없음**(보수적 선택: 저장하지 않음, 메모리에서만 사용, 로그 출력 금지). 가이드 9장 "Keystore + DataStore"는 토큰을 저장해야 할 때의 규칙으로 해석.
- 테스트 fixture: 실사진·실제 EXIF(위치) 금지 → 테스트용 이미지 바이트는 코드로 생성한 최소 JPEG 또는 합성 EXIF로 만들어야 함.

## Grill 확인 필요

### A. 제품·범위 결정 (PRD AC에 직접 영향)

1. **Photo Picker의 위치 EXIF 제거 vs "원본 바이트 그대로" (AC-2, AC-3)** — Picker가 위치를 지운 바이트를 주면 업로드 파일은 원본과 다르고(EXIF 일부 손실), SHA-256도 원본과 달라진다. M1.5에서 `MediaStore` 원본으로 해시하면 같은 사진이 다른 해시가 되어 중복 판단(AC-4, 가이드 2.1 원칙 5)이 깨질 수 있다. 선택지:
   - (a) Picker URI 바이트를 그대로 "원본"으로 정의하고, M1.5에서 해시 기준을 다시 맞춘다 (권한 없음 유지, 위치 손실 허용).
   - (b) Picker로 고른 뒤 `ACCESS_MEDIA_LOCATION` + `MediaStore.setRequireOriginal`로 원본을 읽는다 (런타임 권한 추가, Picker URI에 적용 가능한지 실기기 확인 필요).
   - (c) M1부터 `READ_MEDIA_IMAGES` + MediaStore 직접 조회 (Play 정책상 제한 권한, M1.5와 동일 경로).
   - 보수적 제안: (a)로 시작하되 AC-3 문구를 "Picker가 준 바이트와 같다"로 고치고, 위치 보존·해시 기준은 M1.5 Grill에서 재검토로 기록. 자동 테스트는 어차피 Fake 바이트로 검증하므로 영향은 문구·OOS에 집중.
2. **`sourceDeviceId` 생성 (AC-2)** — Asset 계약 필수 필드인데 기기 등록(Device 저장)은 M2. 제안: 설치별 랜덤 ID(패턴 `^[A-Za-z0-9_-]{8,64}$`)를 로컬에 저장. 저장소(SharedPreferences vs DataStore 추가) 결정 필요.
3. **capturedAt 결정 규칙 (AC-2)** — 계약은 RFC 3339(오프셋 포함) 필수. EXIF `DateTimeOriginal`에는 시간대가 없고 `OffsetTimeOriginal`은 없을 수 있음. 오프셋이 없을 때 기기 시간대를 붙일지, EXIF가 없을 때 `MediaStore.DATE_TAKEN`/파일 수정 시각으로 대체할지, 그래도 없으면 업로드를 거부할지.
4. **지원 MIME (AC-2)** — 계약 enum은 image/jpeg, image/heic, image/png만 사진. Picker는 webp, gif, heif, dng 등도 줄 수 있음 → 계약 밖 형식은 업로드 거부(원인 표시)할지, 스키마를 넓힐지(`[Contracts]` 변경 + schemaVersion 2 → iOS·backend 동반 수정). 보수적 제안: 거부하고 표시, 스키마 변경은 OOS.
5. **중계 파일 메타데이터 계약 (AC-2, AC-3, AC-4)** — ADR-0006상 중계 파일 메타데이터도 `contracts/` 대상. Drive `appProperties`에 Asset 필드를 키별로 넣을지(124바이트/속성, 30개 한도 내), 파일 이름 규칙(`<sha256>.<ext>` 등), 폴더 이름(예: "PicGather")을 계약으로 정의할지. M3 iOS가 같은 규칙으로 읽어야 함 → `[Contracts]` AC 추가 여부 결정. 보수적 제안: `contracts/`에 relay 메타데이터 스키마 + fixture를 추가하는 `[Contracts]` AC를 먼저 둔다 (`default_impl_order` contracts 우선).
6. **계정 표시 방식 (AC-1)** — `AuthorizationClient` 결과에는 계정 정보가 없음. (a) Credential Manager로 로그인 + AuthorizationClient로 `drive.file` (공식 권장, 의존성 3개 + Web 클라이언트 ID 설정), (b) AuthorizationClient만 쓰고 `openid email` scope 추가 + userinfo 호출. "로그인 상태" 유지(앱 재시작 후)도 결정 필요.
7. **업로드 방식** — 메타데이터를 붙여야 하므로 simple 불가. multipart(5 MB 이하) + resumable(초과)를 둘 다 만들지, resumable 하나로 통일할지(문서상 작은 파일에도 좋은 기본값, 요청 1회 추가). 보수적 제안: resumable 하나로 통일, 세션 재개(프로세스 종료 후)는 M1.5 큐로 미룸.
8. **중복 판단의 기준 (AC-4)** — 이번 범위는 "중계 폴더에 같은 sha256 파일이 있으면" Drive 검색으로 판단. iOS가 이미 받아서 지운 사진은 Drive에 없으므로 다시 올라감 → 그 경우는 M2(Firestore Asset) 범위로 OOS 기록 필요. 휴지통(`trashed=true`) 파일 처리, 동시에 같은 폴더가 두 개 생긴 경우(폴더 검색 경합) 처리.
9. **실패 원인 분류 (AC-5)** — 화면에 보일 원인 목록 확정: 네트워크(IO 예외), 권한 만료/철회(401 → 재인증 유도), 용량 부족(403 `storageQuotaExceeded`), 속도 제한(403/429 → 자동 재시도 횟수?), 서버 오류(5xx), 계약 밖 형식, 사진 읽기 실패. 자동 재시도 여부·횟수.
10. **minSdk 29 유지** (`android/README.md`가 M1 Grill 재확인을 요구) — Picker 백포트 매니페스트 항목 추가 여부 포함.
11. **업로드 중 화면 회전·앱 이탈** — ViewModel 범위로 유지만 하고 프로세스 종료 시 실패로 끝낼지(보수적), 이번 범위에서 다루지 않을지.
12. **요금제** (`picgather-rules.yaml` grill_prompts) — 수동 업로드는 가이드 5.2 초안상 Free. 월간 업로드 수 제한은 M5 범위로 OOS 기록 확인.

### B. 새 라이브러리 후보 (카탈로그에 없음 — 승인 전 추가 금지)

버전은 2026-12-12 Maven 메타데이터 기준 최신 정식판.

| 후보 | 필요성 | 대안 | 현재 버전 | 비고 |
|---|---|---|---|---|
| `com.google.android.gms:play-services-auth` (`AuthorizationClient`) | `drive.file` 권한 요청·액세스 토큰. 공식 권장 경로 | AppAuth(브라우저 OAuth, 비권장·클라이언트 설정 복잡) | 22.0.0 | 같은 아티팩트의 구 `GoogleSignIn` API는 deprecated → 사용 금지. Robolectric에서 직접 호출 불가 → 인터페이스 + Fake 필수 |
| `androidx.credentials:credentials` + `credentials-play-services-auth` + `com.google.android.libraries.identity.googleid:googleid` | 로그인·계정 표시 (A-6에서 (a) 선택 시) | A-6 (b): AuthorizationClient + `openid email` scope + userinfo 호출 (의존성 0개 추가, HTTP 호출 1개 추가) | 1.6.0 / 1.6.0 / 1.2.1 | (1.7.0은 alpha). serverClientId(Web 클라이언트 ID) 설정 필요 |
| Drive 연동 (1) REST 직접 + `com.squareup.okhttp3:okhttp` | resumable/multipart 업로드, files.list 검색, 폴더 생성 | (2) 아래 공식 Java 클라이언트 | 5.5.1 | JSON은 기존 kotlinx.serialization 재사용. MockWebServer로 바로 테스트(가이드 8장 명시 도구). 필요한 엔드포인트 3~4개뿐이라 코드 양 작음. Retrofit(3.0.0)은 resumable 세션 처리에 이점이 적어 불필요 제안 |
| Drive 연동 (2) `com.google.apis:google-api-services-drive` + `google-api-client-android` + `google-http-client-gson` | 공식 모델·`MediaHttpUploader`(resumable 내장) | (1) | v3-rev20261206-2.9.3 / 2.9.4 / 2.2.1 | 의존성 크기 큼(Guava 등 전이), `GoogleAccountCredential`은 구 계정 API 기반, `rootUrl`을 바꿔 MockWebServer 테스트는 가능하나 경로가 덜 직접적. 보수적 제안: (1) |
| `com.squareup.okhttp3:mockwebserver3` (테스트) | Drive HTTP 테스트 (`project.yaml` test_tools에 명시) | Fake 인터페이스만으로 테스트(HTTP 계층 미검증) | 5.5.1 | (1)을 고르면 사실상 필수 |
| `androidx.exifinterface:exifinterface` | 촬영 시각(`DateTimeOriginal`, `OffsetTimeOriginal`) 읽기 | 플랫폼 `android.media.ExifInterface`(API 29에서 InputStream·HEIF 지원, 의존성 0) | 1.4.2 (1.5.0은 beta) | androidx판이 기기별 버그 수정을 받음. Robolectric에서 동작 차이 확인 필요. 위치 태그는 읽지 않는다 |
| Hilt (`com.google.dagger:hilt-android` + KSP `com.google.devtools.ksp` + `androidx.hilt:hilt-lifecycle-viewmodel-compose`) | 가이드 4.2 "Hilt (M1에서 도입)" | 수동 생성자 주입 + 앱 컨테이너(의존성 0). 이번 객체 그래프는 작음 | 2.61 / KSP 2.3.15 / 1.4.0 | ⚠️ AGP 9 내장 Kotlin + configuration cache와 Hilt·KSP 플러그인 호환성 확인 필요. 보수적 제안: M1은 수동 주입, Hilt는 모듈이 늘어나는 M1.5에서 재검토 |
| Room (`androidx.room:room-runtime` 등 + KSP) | 업로드 기록·상태 로컬 저장 | Drive 검색만으로 AC-4 충족(이번 범위), 상태는 메모리 | 2.8.5 (Room 3 계열 `androidx.room3` 3.0.3도 존재) | 보수적 제안: M1.5(큐)로 미룸. 도입 시 Room 2 vs 3 결정 필요 |
| `androidx.datastore:datastore-preferences` | sourceDeviceId·로그인 상태 등 작은 값 저장 | `SharedPreferences`(의존성 0) | 1.3.0 | A-2·A-6 결정에 따름 |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | Compose 화면에서 ViewModel 사용 | `lifecycle-runtime-ktx`만으로 상태 holder 직접 관리 | 2.11.x (카탈로그 `lifecycle` 2.11.0 ref 재사용 가능) | 기존 lifecycle 그룹이라 위험 낮음. 그래도 카탈로그에 없으므로 승인 대상 |
| `kotlinx-coroutines-android`/`-core` | 백그라운드 IO(해시 계산, 업로드) | Compose·lifecycle이 전이로 가져오는 코루틴 사용 | 1.11.0 (카탈로그 `coroutines` ref) | 직접 선언 여부만 결정 |
| MockK, Turbine, coroutines-test (테스트) | ViewModel·Flow 테스트 | — | 카탈로그 등록됨(1.14.12 / 1.2.1 / 1.11.0) | **이미 카탈로그에 있음** → 모듈 의존성 추가만 하면 됨 (새 라이브러리 아님) |
| SHA-256 | 해시 계산 | — | — | `java.security.MessageDigest` 사용, **새 라이브러리 불필요** |
| Photo Picker | 사진 1장 선택 | — | `activity-compose` 1.13.0 | **이미 카탈로그에 있음**, 추가 불필요 |

### C. 구조·범위 밖 수정 후보 (직접 판단하지 않음)

1. **모듈 신설 범위** — `core/media`, `provider/gdrive`(+인증 위치), 화면 위치(`app` vs `feature/*`)를 이번에 만들지. 신설 시 `settings.gradle.kts`·루트 `unitTest` 등록 필수. `core/media`는 Android(ContentResolver, ExifInterface) 의존이라 Android library여야 하고, 순수 계산(해시, capturedAt 변환, MIME 매핑)은 순수 Kotlin으로 분리 가능.
2. **Android 테스트 대역 위치** — `core/testing`은 순수 JVM 모듈. Android 타입이 필요한 Fake(예: Uri 기반 사진 소스)를 둘 위치 결정. `core/testing`을 Android library로 바꾸면 기존 `core:model:test` 의존과 `unitTest` 태스크(`:core:testing:test`) 수정 필요 → 범위 밖 수정 후보.
3. **`INTERNET` 권한과 Picker 백포트 매니페스트 항목 추가** — 매니페스트 주석("M1 이후 workitem에서 refined-prd에 맞춰 추가")에 따라 refined-prd에 명시 필요.
4. **결과·오류 타입 관례** — 현재 없음. `sealed interface` 결과 타입 vs 예외. AC-5(실패를 성공처럼 보이지 않게)와 "빈 catch 금지" 원칙에 맞춰 이번에 정하는 규칙이 M1.5·M3의 기준이 됨.
5. **설정값 주입 방식** — `BuildConfig` 사용 시 `buildFeatures.buildConfig = true` 필요(AGP 9 기본 꺼짐). 값이 없는 CI/로컬에서 `assembleDebug`가 실패하지 않게.
6. **`project.yaml` design_system 설명("Pg* 컴포넌트")과 실제 불일치** — 컴포넌트를 이번에 만들지, 설명을 고칠지(문서 수정은 이번 범위 밖).
7. **Device 모델 검사 수준 정렬** (이전 workitem OOS-2, `Asset.kt`의 `SHARED-CANDIDATE` 주석) — 이번 범위에 넣지 않는 것이 보수적. sourceDeviceId를 생성하는 코드가 Device 패턴을 재사용하면 공유 상수 이동 여부가 다시 떠오름.

## 후속 제안

(이번 작업에서는 수정하지 않음)

1. **`docs/providers/google-drive.md` 갱신** (advisory gate `picgather.provider_doc_updated`): 확인일 2026-12-12로 올리고 다음 추가 — 업로드 방식별 기준(simple은 메타데이터 불가, 5 MB 기준, resumable 세션 1주·256 KB 청크), 쿼터(분당 단위, 750 GB/일, 5 TB), 주요 오류 코드와 처리, `appProperties`(앱 전용, 124바이트, 30개)와 검색 문법, Android 인증 권장 방식(Credential Manager + AuthorizationClient, 구 GoogleSignIn deprecated), 출처 URL.
2. **`docs/TODO.md` 6번 실험 항목 확장**: Android가 쓴 `appProperties`를 같은 프로젝트의 iOS 클라이언트가 읽고 검색할 수 있는지도 함께 확인 (문서는 비공개 속성을 OAuth client ID와 연결해 설명).
3. **Photo Picker 위치 EXIF 동작을 provider 또는 가이드 문서에 기록**: Picker는 위치를 제거할 수 있음(비공식 보고, 2026-08 "위치 포함" 선택 API 보도 — 공식 문서 미확인). 가이드 2.1 "EXIF 보존"·원칙 5 "해시 중복 판단"과 M1.5 MediaStore 경로의 해시 일관성을 함께 재검토.
4. **가이드 4.2·9장 보완**: 사진 접근 행에 Photo Picker 추가, `READ_MEDIA_IMAGES/VIDEO`가 Play 정책상 제한 권한임을 명시(M1.5 자동 감지 설계 시 Play 정책 선언 필요 — Phase 전환은 아니지만 M1.5 Grill 검토 대상). 토큰 저장 규칙에 "AuthorizationClient 사용 시 앱은 토큰을 저장하지 않음" 추가.
5. **`docs/TODO.md` 4번**: "정식 detekt 2.0.0 확인 (M1 시작 때)"가 열려 있음 — 이번 stage에서 확인하지 않았으므로 M1 중 별도로 확인.
6. **`project.yaml` design_system 설명**을 실제(토큰만, 컴포넌트 없음)와 맞추거나, 컴포넌트 도입 시점을 기록.
7. **`android/README.md` 테스트 행** 갱신(이번에 OkHttp MockWebServer 등을 추가하면).
8. Phase 전환 검토: 해당 없음 (`exempt`, 이번 범위는 `phase_exemption.scope` 안 — Android 단독, 서버 연동 없음).
