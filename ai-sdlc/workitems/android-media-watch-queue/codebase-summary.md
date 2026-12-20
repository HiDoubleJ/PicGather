# 코드베이스 요약 — android-media-watch-queue

> 생성: stage 10 (2026-12-20) · 소비: stage 20, 30, 40
> 대상: android (`../../../android`) · 계약: `../../../contracts` · 외부 API: google-drive
> 마일스톤 M1.5 (새 사진 감지 + 백그라운드 업로드 큐). 직전 M1 `android-gdrive-upload`가 완료(verify PASS, 수동 QA 2026-12-20)된 상태에서 시작한다.
> 판단이 필요한 곳은 보수적으로 고르고 "(보수적 선택)"으로 표시했다. 확정은 Grill에서 한다. 이 문서 외의 파일은 고치지 않았다.

## 현재 Phase

- Phase: `exempt` (`ai-sdlc/project.yaml` `project.phase`)
- 근거 ADR: `docs/adr/0007-exempt-from-two-phase-flow.md`. 상위 `04.AppProject/CLAUDE.md`의 2-Phase 흐름과 폴더 구성은 적용하지 않는다. "공통 개발 원칙"과 "AI-SDLC 개발 프로세스"는 따른다.
- 허용 범위 (`phase_exemption.scope`): Android(Kotlin/Compose), iOS(Swift/SwiftUI) 네이티브 앱, Firebase 제어 서버(메타데이터만), `contracts/` JSON Schema. 마일스톤 순서(`docs/DEVELOPMENT_GUIDE.md` 5장)를 따른다. 새 플랫폼·서버 스택, 서버에 사진 원본 저장, iCloud 비공개 API는 범위 밖이다(새 ADR 필요).
- 이번 마일스톤: **M1.5**. 완료 기준은 "`MediaStore` 변경 감지 → WorkManager 업로드, 재시도·제약(Wi-Fi, 충전)"이다 (가이드 5장). 제어 서버 연동(M2), iOS(M3), 요금제 게이트(M5)는 범위 밖이며 PRD의 범위 외와 일치한다.
- Phase 2 이전 작업인지: 아니다 (`migration_source: ""`).

## AI 가이드 출처

| 플랫폼 | 1차 출처 | 2차 출처 | 코드 샘플링 (보충) | 신뢰도 |
|---|---|---|---|---|
| android | 루트 `CLAUDE.md` (`@../CLAUDE.md` → `04.AppProject/CLAUDE.md`). nested `android/CLAUDE.md`·`AGENTS.md`는 없다 | `docs/DEVELOPMENT_GUIDE.md`(2.1, 4.2, 4.3, 5, 5.1, 5.2, 8, 9장), `docs/adr/0001~0008`, `docs/providers/google-drive.md`, `docs/TODO.md`, `android/README.md`, **M1 handoff 문서 4개**(`ai-sdlc/workitems/android-gdrive-upload/{codebase-summary,refined-prd,impl-report,verify-report}.md`), `ai-sdlc/project.yaml`, `ai-sdlc/policies/{ai-behavior,gates,picgather-rules}.yaml` | **5파일 (각 100줄 이하 전체)**: `app/.../auth/PlayServicesDriveAuthorization.kt`(80), `provider/gdrive/.../AccessTokenSource.kt`(21), `provider/gdrive/.../RelayUploadResult.kt`(29), `app/.../photos/MediaStorePhotoLibrary.kt`(62), `app/.../AppDependencies.kt`(39). 보조로 공개 시그니처만 grep으로 추출했다(본문은 읽지 않음): `core/media/*.kt`, `DriveRelayUploader.kt`(생성자·`upload` 시그니처 25~40행), `DriveCaller.kt`(백오프 상수), `upload/{RelayUpload,UploadState}.kt`, `photos/{PhotoPermissions,PhotoLibrary,PhotoFormats}.kt`, `auth/AuthModels.kt`. 설정 파일(`settings.gradle.kts`, 루트·모듈 `build.gradle.kts`, `libs.versions.toml`, `AndroidManifest.xml`)은 세지 않았다 | ✅ (M1 handoff 문서는 2026-12-12~20 작성, 최신 커밋 `0d389d1` 2026-12-20). 일부 ⚠️ (아래) |

### 신뢰도 점검 (Phase D)

- 최신성: `CLAUDE.md`, `DEVELOPMENT_GUIDE.md`의 마지막 커밋은 2026-12-12~13, 최신 커밋은 2026-12-20이다. 6개월 기준으로 보면 오래되지 않았다.
- 핵심 도구 확인: 루트 `unitTest` 태스크가 6개 모듈(`:app`, `:core:designsystem`, `:core:media`, `:core:model`, `:core:testing`, `:provider:gdrive`)에 의존하는 것을 확인했다 ✅. detekt 2.0.0-alpha.6과 compose-rules 0.6.8이 카탈로그에 있다 ✅.
- ⚠️ **문서가 M1 결과를 따라가지 못했다 (실제 코드 기준으로 판단)**:
  - `android/README.md`는 여전히 M0 상태다. 모듈 표에 `core:media`, `provider:gdrive`가 없고, `app`을 "M0은 자리표시 화면"으로 설명하며, 테스트 행에 MockWebServer가 빠져 있다.
  - `docs/DEVELOPMENT_GUIDE.md` 4.3절은 `core/media/`와 `provider/gdrive/`를 ⏳(예정)로 표시하지만 둘 다 이미 있다(M1). 4.2절의 "DI Hilt (M1에서 도입)"와 "로컬 DB Room"은 M1에서 OOS-8로 미뤘다. 실제로는 수동 주입과 SharedPreferences를 쓴다.
  - `ai-sdlc/project.yaml` `location_of_truth`도 `core/media`를 "(예정)"으로 적었다.
  - `docs/providers/google-drive.md`의 확인일은 2026-11-16이다. M1 stage 10의 후속 제안(쿼터·업로드 방식·오류 코드·appProperties·인증 방식 추가)이 반영되지 않았다.
  - `project.yaml` `design_system`은 "Pg* 토큰·**컴포넌트**"라고 하지만 `core/designsystem`에는 토큰만 있다(M1과 같은 상태).
- ⚠️ PRD 용어: PRD는 `setTriggerContentUri`라고 썼지만 WorkManager의 실제 API 이름은 `Constraints.Builder.addContentUriTrigger(uri, triggerForDescendants)`다. 플랫폼 JobScheduler의 이름은 `JobInfo.Builder.addTriggerContentUri`다 (아래 외부 API 표). 의미는 같다.

## 프로젝트 문서 요약

- **상위 공통 하네스 (`04.AppProject/CLAUDE.md`)**:
  - 공통 개발 원칙: 하드코딩 금지(설정·상수로 분리, 비밀키 커밋 금지), 범위 밖 개발 금지, 에러를 조용히 숨기지 않기(빈 catch 금지, 실패를 성공으로 바꾸지 않기), 라이브러리 임의 추가 금지(Grill 승인), 300줄이 넘으면 분리 검토, 작은 단위로 진행하고 단위마다 검증.
  - 파이프라인 규칙: AC 중심, 모든 AC에 플랫폼 태그(`[Android-only]`), AC 단위 TDD vertical slice, 테스트에서 실제 외부 API 호출 금지, skip/only 금지, Search-Before-Create 결과를 impl-report.md에 기록, 파이프라인은 커밋하지 않음.
- **루트 `CLAUDE.md`**: 문서는 한국어, 코드는 영어. 비밀값(OAuth secret, 토큰, `google-services.json` 운영 값, 실사진, 계정 정보)은 커밋하지 않는다. 테스트는 Fake/MockWebServer/Emulator만 쓴다. 플랫폼 간 데이터 형식은 `contracts/`에 먼저 정의한다. 현재 단계 표기는 "M0 완료, 다음 M1"로 남아 있다(⚠️ 오래됨, 후속 제안).
- **유효한 ADR** (이번 작업과 관련된 것):
  - 0001 — 서버에는 메타데이터만 둔다. 원본은 클라이언트가 사용자 클라우드로 직접 보낸다. 이번 작업은 서버 연동이 없다.
  - 0003 — Google Drive는 `drive.file`만 쓴다. 백그라운드 토큰도 같은 범위다.
  - 0006 — 플랫폼 간 데이터 형식은 `contracts/`가 단일 출처다. 이번 큐 상태는 Android 기기 안에만 있는 데이터라 계약 대상이 아니다 (판단 근거는 아래 "계약" 절).
  - 0008 — 범위는 Android 사진 → iCloud 사진, 중계지는 사용자 Drive 하나다. 다중 클라우드 추상화는 만들지 않고, Fake를 끼울 만큼만 인터페이스로 감싼다. 앨범 선택 백업은 보류했다.
- **개발 지침 관련 장**:
  - 2.1절 원칙 4~6: 원본 소스는 `MediaStore`, 중복 판단은 SHA-256, EXIF와 촬영일 보존, 재인코딩 금지.
  - 4.2절: 백그라운드는 "WorkManager (+ `ContentObserver`)", 로컬 DB는 Room(계획), 테스트에 work-testing이 명시되어 있다.
  - 4.3절: 워커와 업로드 큐의 예정 위치는 `core/sync/`, Room과 Repository는 `core/data/`, 화면은 `feature/{onboarding,settings,status}`. 모듈을 추가하면 `settings.gradle.kts`와 루트 `unitTest`에 함께 등록한다.
  - 5.1절: **M1.5 큐를 만들 때 "백업 대상 판정"을 `BackupFilter` 같은 별도 단계로 분리**한다 (보류한 앨범 선택 백업을 나중에 붙이기 위함). 보조 필터 "스크린샷 제외"는 보류한 기능 메모에만 있다.
  - 5.2절(초안): Free는 수동 업로드, Pro는 백그라운드 자동 동기화. PRD는 이번에 요금제 게이트를 두지 않고 모두 쓸 수 있게 한다(M5에서 결정).
  - 8.1절: 실기기 백그라운드 동작은 수동 검증 대상이다. 8.3절 3: "`UploadWorker`를 실행했을 때 Provider에 올바른 바이트와 메타데이터가 전달되는가"를 공개 인터페이스로 검증한다는 예시가 있다.
  - 9장: 토큰은 Keystore + DataStore에 저장하는 것이 규칙이다. M1은 AuthorizationClient 캐시를 써서 앱이 토큰을 저장하지 않는다. 권한은 최소로 요청한다. Play 데이터 보안 양식이 필요하다.
- **M1 결과 (이번 작업의 출발점)**:
  - refined-prd OOS-3이 이번 workitem이다: 자동 감지, 백그라운드·예약 업로드, Wi-Fi·충전 조건.
  - OOS-8: Hilt, Room, DataStore를 쓰지 않는다. 수동 주입과 SharedPreferences를 쓴다. 이번 큐 저장소를 정할 때 다시 검토해야 한다.
  - impl-report 판단 기록:
    - 3: `MediaStorePhotoLibrary`를 `app/photos`에 두었다. M1.5에서 재사용하게 되면 `core/media`로 옮기자고 제안했다.
    - 4: 네트워크 IOException은 재시도하지 않는다.
    - 5: 401 재인가는 업로드 1회에 한 번만 한다.
    - 6: resumable 세션이 만료(404)되면 새 세션 없이 실패로 끝낸다. 프로세스가 종료된 뒤 이어 올리기는 M1.5 큐로 미뤘다.
    - 8: 계정 이메일은 메모리에만 둔다. 앱을 다시 시작하면 로그인 버튼부터 보인다.
  - 수동 QA (2026-12-20, 에뮬레이터 Android 16): 로그인, `drive.file` 동의, JPEG·WebP 업로드, 중복 안내, 원본 바이트·EXIF 보존을 ✅ 확인했다. 실기기, 부분 접근, 권한 거부, 5 MB가 넘는 사진은 확인하지 않았다.
- **`docs/TODO.md`**: 6번(Drive 클라이언트 간 접근 실험)은 M3 착수 전에 한다. 4번(detekt 정식판)은 아직 열려 있다. 이번 작업과는 직접 관련이 없다.

## 플랫폼별 구조

### android

- **언어·빌드** (`android/gradle/libs.versions.toml`, `android/README.md`): AGP 9.5.1(내장 Kotlin), Gradle 9.8.1, Kotlin 2.4.21, JDK 21. Gradle 데몬 JVM은 `gradle/gradle-daemon-jvm.properties`로 21에 고정했다(최신 커밋). configuration cache와 build cache가 켜져 있다.
- **카탈로그 라이브러리** (현재):

  | 라이브러리 | 버전 | 사용 모듈 |
  |---|---|---|
  | Compose BOM (ui, material3, tooling) | 2026.09.00 | designsystem, app |
  | activity-compose / core-ktx / lifecycle-runtime-ktx | 1.13.0 / 1.19.1 / 2.11.0 | app (`NotificationCompat`은 core에 포함) |
  | lifecycle-viewmodel-compose | 2.11.1 | app |
  | kotlinx-serialization-json | 1.13.0 | core:model, provider:gdrive |
  | credentials, credentials-play-services-auth / googleid / play-services-auth | 1.6.0 / 1.2.1 / 22.0.0 | app |
  | okhttp / mockwebserver3(테스트) | 5.5.1 | provider:gdrive(api), app |
  | kotlinx-coroutines-test, junit, robolectric | 1.11.0 / 4.13.2 / 4.18.1 | 테스트 |
  | mockk / turbine | 1.14.12 / 1.2.1 | **카탈로그에만 있고 쓰지 않음** |

  카탈로그에 **없는 것**: WorkManager(`androidx.work`), Room, DataStore, Hilt/KSP, androidx ExifInterface, Compose UI test.
- **모듈 구조** (`android/settings.gradle.kts`):
  - `:app` (Android app, 패키지 `app.picgather`, 하위 패키지 `auth`, `photos`, `upload`, `ui`)
  - `:core:model` (순수 Kotlin JVM)
  - `:core:designsystem` (Android library)
  - `:core:testing` (순수 Kotlin JVM)
  - `:core:media` (Android library, `api(:core:model)`)
  - `:provider:gdrive` (순수 Kotlin JVM, `api(okhttp)`)
  - 소스는 `src/main/kotlin`, `src/test/kotlin`에 둔다. detekt는 이 경로만 검사한다.
- **빌드/테스트/lint 명령**: `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (JDK 21). `project.yaml`의 `verify`, 루트 `CLAUDE.md`, 가이드 8.2절이 모두 같다 ✅. 새 모듈(예: `core:sync`)을 만들면 `settings.gradle.kts`와 루트 `unitTest`의 `dependsOn`에 직접 추가해야 검증에 포함된다.
- **코드 스타일** (샘플링 근거):
  - ktlint(android_studio 스타일). 상수는 `private const val SCREAMING_CASE`. KDoc에 관련 AC 번호를 적는다(예: "(AC-8)").
  - **결과는 sealed 타입**으로 표현한다. 예: `RelayUploadResult`(Uploaded / AlreadyUploaded / Failed(UploadFailure)), `UploadFailure`(Unauthorized, StorageQuotaExceeded, RetriesExhausted(code), Network(IOException), SourceUnreadable, Http(code, reason), UnexpectedResponse), `AssetReadResult`, `DriveAuthorization`, `UploadError`. 빈 catch를 쓰지 않고, 잡은 예외는 원인을 담은 결과로 바꾼다.
  - 외부 SDK(Play services, ContentResolver)는 인터페이스(`AccessTokenSource`, `DriveAuthorizationGateway`, `PhotoLibrary`, `PhotoContent`)로 감싸 Fake로 바꿔 끼운다.
  - 블로킹 I/O는 KDoc에 "작업 스레드에서 호출"이라고 표시하고, 코루틴 쪽은 `CoroutineDispatcher`를 주입한다(`io = Dispatchers.IO`).
  - DI는 수동이다: `AppDependencies(context)`를 `PicGatherApplication`이 한 벌 만든다. ViewModel은 `viewModelFactory { initializer { ... } }`로 만든다.
  - 재시도 대기는 `Sleeper` fun interface로 주입해 테스트가 실제로 기다리지 않게 한다.
- **테스트 인프라**:
  - JUnit4. Android 의존 코드는 Robolectric을 쓴다(`unitTests.isIncludeAndroidResources = true`, `app`과 `core:media`).
  - HTTP는 MockWebServer(`provider/gdrive/src/test/.../DriveTestSupport.kt`). 네트워크 오류는 닫힌 로컬 포트로 재현한다.
  - 계약 fixture는 `ContractFixtures.load(name)`로 읽는다. 쓰는 모듈의 test 태스크에 `systemProperty("contracts.dir", ...)`를 넘겨야 한다(`provider/gdrive/build.gradle.kts` 참고).
  - 테스트 대역은 각 모듈 `src/test`에 둔다. 예: `core/media/.../FakePhotoContent.kt`, `SyntheticJpeg.kt`(코드로 만든 합성 JPEG, 실사진·위치 없음), `app/.../upload/UploadTestFakes.kt`, `MainDispatcherRule.kt`. `core/testing`은 순수 JVM이라 Android 타입 대역을 둘 수 없다.
  - Compose UI 자동 테스트는 없다(`ui-test-junit4`가 미승인). `MainActivityTest`는 Robolectric 스모크 테스트만 한다.
  - work-testing은 `project.yaml` `test_tools`와 가이드 4.2·8.1에 이미 계획되어 있지만 카탈로그에는 없다(승인 대상).

## 플랫폼 제약

| 항목 | android |
|---|---|
| SDK / 런타임 버전 | compileSdk 37 / **targetSdk 36** / **minSdk 29** (`app/build.gradle.kts`. `core:media`는 minSdk 29, test targetSdk 36). JDK 21. applicationId `app.picgather`, versionName 0.1.0. WorkManager 2.12.0 요구사항(minSdk 24 이상, compileSdk 33 이상)을 만족한다 ✅ |
| 선언된 권한 (`app/src/main/AndroidManifest.xml`) | `INTERNET`, `READ_EXTERNAL_STORAGE`(maxSdkVersion 32), `READ_MEDIA_IMAGES`, `READ_MEDIA_VISUAL_USER_SELECTED`, `ACCESS_MEDIA_LOCATION`. **없는 것**: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `RECEIVE_BOOT_COMPLETED`(WorkManager가 자기 매니페스트로 병합해 가져온다 — 30에서 merged manifest로 확인). `<application android:name=".PicGatherApplication" allowBackup="false">`, Activity는 `MainActivity` 하나. 서비스·리시버 선언은 없다 |
| 백그라운드 실행 | **현재 없음.** M1 업로드는 `UploadViewModel` 범위의 포그라운드 작업이고, 프로세스가 종료되면 끝난다. 이번 작업에서 처음 도입한다. 공식 문서로 확인한 제약은 아래 "외부 API 정책 재확인 — Android 플랫폼" 표에 있다. 요약: ① content URI 트리거는 일회성(one-time) 작업에만 쓸 수 있고, 실행 후 다시 등록해야 한다 ② expedited 작업은 네트워크·저장공간 제약만 허용한다(충전 제약과 함께 쓸 수 없다) ③ targetSdk 34 이상에서 long-running worker는 포그라운드 서비스 유형 선언이 필수다(`dataSync`). targetSdk 35 이상에서는 dataSync 시간이 24시간에 6시간으로 제한되고, BOOT_COMPLETED에서 시작할 수 없다 ④ Doze와 대기 버킷 때문에 실행 시점은 보장되지 않는다 |

## 공통 코드 / 재사용 자산

### 인벤토리 (M1 산출물 중심 — Search-Before-Create 1차 검색 대상)

| 플랫폼 | 카테고리 | 경로 (`android/` 기준) | 이름 | 용도 / M1.5 재사용 방법 |
|---|---|---|---|---|
| android | 계약 모델 | `core/model/src/main/kotlin/app/picgather/core/model/Asset.kt` | `Asset`, `MediaType`, `MimeType`(JPEG, HEIC, PNG, WEBP …), `Asset.SCHEMA_VERSION`(=2) | 큐 항목을 업로드할 때 메타데이터로 그대로 쓴다 |
| android | 계약 모델 | `core/model/.../DriveRelayFile.kt` | `DriveRelayFile.from(asset)`, `MimeType.value`, `MimeType.fileExtension` | 중계 파일 이름·appProperties. 업로더가 내부에서 쓴다 |
| android | 계약 보조 | `core/model/.../{ContractJson,Rfc3339,Device}.kt` | `ContractJson`, `Rfc3339.isDateTime`, `Device` | 큐 상태를 JSON으로 저장한다면 `ContractJson`이 아닌 별도 설정을 써야 한다(계약용은 알 수 없는 필드를 거부함) |
| android | 미디어 | `core/media/src/main/kotlin/app/picgather/core/media/PhotoContent.kt` | `interface PhotoContent { val dateTakenMillis: Long?; fun open(): InputStream }` | 원본 바이트 경계. 워커도 같은 경계로 읽는다 |
| android | 미디어(해시·EXIF) | `core/media/.../AssetReader.kt` | `AssetReader(deviceId: () -> String, zone: () -> ZoneId).read(photo, mimeType): AssetReadResult` (Success / NoCaptureTime / ReadFailed(cause)) | 큐 항목 → Asset 변환. SHA-256 스트리밍과 촬영 시각 결정(EXIF → DATE_TAKEN)을 그대로 재사용한다 |
| android | 미디어 | `core/media/.../CapturedAtResolver.kt` (internal) | `CapturedAtResolver.resolve(...)` | AssetReader 내부 |
| android | 저장(기기 ID) | `core/media/.../DeviceIdStore.kt` | `DeviceIdStore(context).deviceId()` | SharedPreferences 기반 저장 패턴의 선례. 자동 업로드 설정(켜짐, 켠 시각)을 저장할 때도 같은 방식을 쓸 수 있다 |
| android | Drive 중계 | `provider/gdrive/src/main/kotlin/app/picgather/provider/gdrive/DriveRelayUploader.kt` | `DriveRelayUploader(client: OkHttpClient, tokens: AccessTokenSource, baseUrl, sleeper).upload(asset, onProgress, content: () -> InputStream): RelayUploadResult`, `DriveEndpoints.BASE_URL` | 폴더 찾기·생성 → sha256 중복 확인 → resumable 업로드. 블로킹 호출이라 Worker의 작업 스레드에서 바로 쓸 수 있다. `content`는 호출할 때마다 새 스트림을 돌려줘야 한다 |
| android | Drive 오류·재시도 | `provider/gdrive/.../DriveCaller.kt` (internal) | `DriveCaller`, `DriveCallFailed` | 401 재인가 1회, 429·5xx·403 rate limit 지수 백오프(1s→2s→4s, 최대 3번, `BASE_BACKOFF_MS = 1_000L`). 네트워크 IOException은 재시도하지 않고 `Network`로 반환한다. **큐 단계의 재시도(WorkManager backoff)와 겹치는 부분은 Grill에서 정해야 한다** |
| android | Drive 결과 | `provider/gdrive/.../RelayUploadResult.kt` | `RelayUploadResult`, `UploadFailure` | 큐의 일시/영구 실패 분류에 바로 대응시킬 수 있다 (아래 Grill B-6) |
| android | 토큰 | `provider/gdrive/.../AccessTokenSource.kt` | `AccessTokenSource { token(); refresh(rejected) }`, `DriveAuthorizationException`, `Sleeper` | 백그라운드 토큰 공급 경계. 토큰을 받을 수 없으면 `DriveAuthorizationException`을 던진다 → 업로더가 `UploadFailure.Unauthorized`로 바꾼다 |
| android | HTTP 본문 | `provider/gdrive/.../{ContentRequestBody,DriveHttp}.kt` | `ContentRequestBody`, `SourceReadException` | 업로더 내부 |
| android | 인증(권한) | `app/src/main/kotlin/app/picgather/auth/PlayServicesDriveAuthorization.kt` | `PlayServicesDriveAuthorization(context, io)`: `DriveAuthorizationGateway` + `AccessTokenSource`, `DRIVE_FILE_SCOPE` | **이미 applicationContext로 `Identity.getAuthorizationClient(context.applicationContext)`를 만들고, `token()`은 `Tasks.await(client.authorize(request))`로 블로킹 호출한다. `hasResolution()`이면 `DriveAuthorizationException("Drive consent is required again")`을 던진다.** 백그라운드 워커에서 그대로 재사용할 수 있는 구조다 (AC-5 근거) |
| android | 인증 모델 | `app/.../auth/AuthModels.kt` | `SignInResult`, `DriveAuthorization`(Granted / NeedsConsent(intentSender) / Failed), `DriveAuthorizationGateway`, `AccountState`, `AuthError` | "다시 로그인 필요" 화면 흐름에 재사용한다 |
| android | 인증(로그인) | `app/.../auth/CredentialManagerSignIn.kt` | `CredentialManagerSignIn(serverClientId)` | 다시 로그인할 때 재사용한다 |
| android | 사진 권한 | `app/.../photos/PhotoPermissions.kt` | `PhotoPermissions.required(sdkInt)`, `PhotoPermissions.evaluate(...)`, `PhotoAccess`(NotRequested / Granted(partial, location) / Denied(canAskAgain)) | AC-1 "M1 권한 흐름 재사용". 부분 접근(`partial`)과 위치 권한을 이미 구분한다 |
| android | 사진 목록·원본 | `app/.../photos/MediaStorePhotoLibrary.kt` | `MediaStorePhotoLibrary(resolver)`: `PhotoLibrary { suspend list(); content(item) }` | `list()`는 `_ID, DISPLAY_NAME, MIME_TYPE, DATE_TAKEN`을 DATE_TAKEN 내림차순으로 조회하고 selection·페이지는 쓰지 않는다. `content()`는 `setRequireOriginal` + `openInputStream`을 쓰며, `UnsupportedOperationException`을 `SecurityException`으로 바꾼다. **새 사진 감지에 필요한 조회(예: `DATE_ADDED`/`GENERATION_ADDED` 기준, `_ID > 마지막 ID`)는 없다.** 위치가 `app/photos`라 워커 모듈(`core/sync` 예정)에서 쓰려면 이동이 필요하다 (Grill C-1) |
| android | 사진 모델 | `app/.../photos/PhotoLibrary.kt` | `PhotoItem(id, uri, displayName, mimeType, dateTakenMillis)` | 큐 항목 키 후보(`id`/`uri`) |
| android | 형식 판정 | `app/.../photos/PhotoFormats.kt` | `PhotoFormats.contractMimeType(mediaStoreMimeType): MimeType?` | AC-2 "지원 형식" 판정과 `BackupFilter`에서 재사용한다 |
| android | 업로드 경계 | `app/.../upload/RelayUpload.kt` | `fun interface RelayUpload { upload(asset, onProgress, content): RelayUploadResult }` | ViewModel이 쓰는 업로더 경계. 워커에서도 같은 경계를 쓰면 Fake를 공유할 수 있다 |
| android | 화면 상태·오류 | `app/.../upload/{UploadState,UploadViewModel}.kt` | `UploadState`, `UploadError`(LocationPermissionMissing, NotSignedIn, UnsupportedFormat, NoCaptureTime, ReadFailed, Network, StorageQuotaExceeded, Unauthorized, TemporarilyUnavailable, DriveError), `RelayUploadResult.toUploadState()`(internal) | 큐 화면의 실패 사유 표시 문구와 매핑을 재사용할 수 있다. `UploadViewModel.kt`는 168줄 |
| android | 화면 | `app/.../ui/{UploadRoute,UploadScreen,UploadActions,UploadStatus,PhotoSection}.kt` | 업로드 화면 Composable | 자동 업로드 설정·상태 UI를 붙일 위치 후보 |
| android | DI | `app/.../{AppDependencies,PicGatherApplication}.kt` | `AppDependencies(context)`(driveAuthorization, deviceIds, uploader, signIn, uploadViewModelFactory) | 워커에 의존성을 넘기려면 `WorkerFactory`나 `Configuration.Provider` 연결이 필요하다 (Grill C-3) |
| android | 디자인 시스템 | `core/designsystem/.../Theme.kt` | `PicGatherTheme`, `PgTheme.spacing` | 아래 디자인 시스템 표 |
| android | 테스트 지원 | `core/testing/.../ContractFixtures.kt`, `core/media/src/test/.../{FakePhotoContent,SyntheticJpeg}.kt`, `provider/gdrive/src/test/.../DriveTestSupport.kt`, `app/src/test/.../upload/{UploadTestFakes,MainDispatcherRule}.kt` | — | 워커 테스트에서 재사용한다(같은 모듈이 아니면 복사나 이동이 필요하다 — 공통화 후보) |
| 없음 | 큐 저장·감지·워커·알림 | — | — | **없다.** 워커, ContentObserver, 알림 채널, 큐 저장소, 자동 업로드 설정은 모두 새로 만들어야 한다 |
| ios/backend (참고) | 계약 모델 | `ios/PicGatherKit/Sources/PicGatherCore/Asset.swift`, `backend/functions/src/contracts/asset.ts` | — | 이번 작업은 바꾸지 않는다 |

### Location-of-Truth 매핑

| 플랫폼 | 카테고리 | 표준 위치 | 새 코드 작성 규칙 |
|---|---|---|---|
| 공통 | 플랫폼 간 데이터 형식 | `contracts/` (`schemas/*.schema.json`, `fixtures/<name>/`) | 플랫폼별로 정의하지 않는다. 이번 큐 상태와 설정은 Android 안에서만 쓰므로 계약 대상이 아니다(보수적 판단 — Grill 확인). Drive 중계 파일 형식은 기존 `drive-relay-file` 계약을 그대로 쓴다 |
| android | 도메인·계약 모델 | `core/model` ✅ | 순수 Kotlin. Android 타입에 의존하지 않는다. 큐 항목 상태 모델(순수 값)도 여기 둘 수 있지만 계약 모델과는 구분한다 |
| android | 디자인 토큰·컴포넌트 | `core/designsystem` ✅ | 색상·dp를 하드코딩하지 않는다. 새 컴포넌트를 만들면 impl-report.md에 정당화를 적는다 |
| android | 테스트 Fake·fixture | `core/testing` ✅ (순수 JVM) + 각 모듈 `src/test` | Android 타입이 필요한 대역은 모듈 `src/test`에 둔다(M1 결정) |
| android | Google Drive 중계 | `provider/gdrive` ✅ | 다중 클라우드 추상화를 만들지 않는다(ADR-0008). 큐는 `DriveRelayUploader`를 재사용하고 새 HTTP 코드를 만들지 않는다 |
| android | 미디어(원본 읽기·해시·EXIF) | `core/media` ✅ (`project.yaml`에는 "예정"으로 남아 있음 ⚠️) | 새 사진 감지 조회(MediaStore 쿼리)도 여기에 두는 것이 가이드 4.3절("MediaStore 스캔")과 맞다 |
| android | MediaStore 목록 조회(화면용) | `app/photos` (M1 판단 기록 3) | M1.5에서 재사용하면 `core/media`로 옮기자는 제안이 있다 → Grill C-1 |
| android | 워커·업로드 큐 | `core/sync` ⏳ 예정 (`project.yaml`, 가이드 4.3) | 신설하면 Android library로 만들고 `settings.gradle.kts`와 루트 `unitTest`에 등록한다. WorkManager 의존은 이 모듈(과 app)에만 둔다 |
| android | 로컬 DB·Repository (큐 저장소) | `core/data` ⏳ 예정 (Room 전제) | Room은 M1 OOS-8로 미뤘다. 큐 저장소 방식(Room / 파일 / SharedPreferences)은 Grill에서 정한다(PRD 명시). Room을 쓰지 않으면 `core/data`를 만들지 않고 `core/sync` 안에 둘 수 있다 |
| android | 인증·토큰 | `app/auth` ✅ | Play services 호출은 인터페이스(`AccessTokenSource`)로 감싼다. 워커가 `app/auth`의 구현을 직접 참조하지 않고 `AccessTokenSource`만 받게 한다 |
| android | 설정값(자동 업로드 on/off, 켠 시각, 충전 조건) | **미정** — 제안: SharedPreferences(`DeviceIdStore` 선례) | DataStore는 미승인(OOS-8). 하드코딩하지 않는다 |
| android | 알림(채널·"다시 로그인 필요"·포그라운드 알림) | **미정** — 제안: `core/sync` 또는 `app` | 문구는 `strings.xml`에 둔다. 채널 ID 같은 상수는 한 곳에 둔다 |
| android | 화면(UI 상태·ViewModel) | `app/ui`, `app/upload` ✅ (가이드 4.3은 `feature/{settings,status}` 예정) | M1처럼 `app` 안에 두는 것이 보수적 선택이다. feature 모듈 분리는 Grill에서 정한다 |
| android | 설정값(OAuth 서버 클라이언트 ID) | `local.properties` → `BuildConfig.GOOGLE_SERVER_CLIENT_ID` ✅ (M1) | 그대로 쓴다 |

## 디자인 시스템

| 플랫폼 | 컴포넌트 | 토큰 (색상·간격·타이포) | 정의 파일 |
|---|---|---|---|
| android | **없음** (Pg* 컴포넌트가 없다. M1 화면은 M3 기본 `Scaffold`, `Button`, `OutlinedButton`, `Text`, `CircularProgressIndicator`, `LinearProgressIndicator`, `LazyColumn`을 쓰고, 화면 내부 `ErrorText` 헬퍼가 있다) | 색상: `lightColorScheme(primary = 0xFF2F6FED)` / `darkColorScheme(primary = 0xFF9DB8FF)`, 나머지는 M3 기본값. 간격: `PgTheme.spacing` xs 4 / sm 8 / md 16 / lg 24 / xl 32 dp. 타이포: `MaterialTheme.typography` 기본 | `android/core/designsystem/src/main/kotlin/app/picgather/core/designsystem/Theme.kt` |

AC-1·AC-6 화면(자동 업로드 스위치, 충전 조건 스위치, 대기 수·진행 중·최근 성공/실패 목록, 다시 시도 버튼)은 M3 기본 `Switch`, `ListItem`, `Text`, `Button`과 기존 토큰으로 만들 수 있다. 알림 아이콘에는 drawable 리소스가 필요할 수 있다. 앱 아이콘이 없다는 lint 경고 `MissingApplicationIcon`이 M1에서 이미 나왔다.

## 계약 (contracts.path가 있을 때)

- 검증 방식 (`contracts/scripts/validate.mjs`, `npm run validate`): Ajv 2020 + ajv-formats, strict 모드. 각 `schemas/*.schema.json`마다 `fixtures/<name>/*.json`이 **모두 유효해야 한다.** fixture 폴더가 없거나 비어 있으면 실패한다. 거부 사례 fixture는 지원하지 않으므로 거부 검사는 플랫폼 테스트에서 한다(M1 codebase-summary 기준, 이번에 다시 확인하지 않음).

| 스키마 | 버전 | fixture (개수·위치) | 비고 |
|---|---|---|---|
| `asset.schema.json` | `schemaVersion` const 2 (M1) | 4개 — `contracts/fixtures/asset/` (jpeg, heic, mp4, webp) | 이번 작업에서 바꾸지 않는다 |
| `drive-relay-file.schema.json` | appProperties `schemaVersion` "1" | 2개 — `contracts/fixtures/drive-relay-file/` (jpeg, webp) | 업로더가 그대로 쓴다. 바꾸지 않는다 |
| `device.schema.json` | — | 2개 — `contracts/fixtures/device/` | 관련 없다 |
| (없음) 업로드 큐 상태 | — | — | **계약 대상 아님 (보수적 판단)**: 큐는 Android 기기 안에서만 쓰고 iOS·backend가 읽지 않는다. M2에서 syncJobs·assets 상태를 서버에 보고할 때 계약을 정의한다(가이드 5장 M2). Grill에서 확인한다 |

## 계약 ↔ 모델 매핑 (계약이 있을 때)

| 계약 항목 | android | ios (참고) | backend (참고) | fixture 왕복 테스트 |
|---|---|---|---|---|
| Asset v2 | `core/model/.../Asset.kt` | `PicGatherCore/Asset.swift` | `functions/src/contracts/asset.ts` | ✅ 세 플랫폼 모두 |
| Drive 중계 파일 | `core/model/.../DriveRelayFile.kt` | 없음 (M3) | 해당 없음 | ✅ android `DriveRelayFileContractTest.kt`, `DriveRelayUploaderTest.kt` |
| Device | `core/model/.../Device.kt` | PicGatherCore | contracts | ✅ android `DeviceContractTest.kt` |

이번 작업은 계약을 바꾸지 않는 것이 보수적이다. 플랫폼 간 중복 후보는 새로 생기지 않는다.

## 외부 API 정책 재확인

확인일: **2026-12-20** (공식 문서 웹 재확인). 라이브러리 버전은 같은 날 Google Maven(`dl.google.com/android/maven2`)으로 확인했다.

### Google Drive API (`external_apis: [google-drive]`)

| API | 범위 / 인증 | 쿼터 | 심사 요건 | 확인일 | 출처 | 기존 기록과 차이 |
|---|---|---|---|---|---|---|
| Google Drive API v3 | `drive.file`은 여전히 "recommended" 비민감 범위다("Create new Drive files, or modify existing files, that you open with an app"). 업로드 방식·오류 코드·appProperties는 M1 확인(2026-12-12)과 같다고 보고 다시 확인하지 않았다 | 프로젝트당 분당 1,000,000 단위, 사용자·프로젝트당 분당 325,000 단위. 사용자당 업로드 750 GB/일, 파일 최대 5 TB. 분당 쿼터만 지키면 일일 요청 수에는 상한이 없다. 403 `userRateLimitExceeded` / 429는 지수 백오프(2^n초 + 최대 1초 무작위, 최대 32~64초)로 재시도한다. **새로 확인한 것: 쿼터 등급(Standard / Scaled Tier)이 생겼다.** Standard Tier는 기본이고 무료이며 등록이 필요 없다. "5,000 requests/day" 제한은 **MCP 서버에만** 적용되고 REST API에는 적용되지 않는다. 2026-11-24부터는 Scaled Tier에 등록하거나 internal-use를 확인받아야 추가 쿼터를 요청할 수 있다. 2027-04-01부터 등록하지 않은 프로젝트는 Standard Tier 한도로 돌아간다. 1 TiB/일 egress는 아직 강제하지 않는다 | 비민감 범위라 기본 OAuth 앱 인증(브랜딩, 개인정보처리방침 URL)만 필요하다. 제한 범위 심사와 CASA는 필요 없다 | 2026-12-20 | https://developers.google.com/workspace/drive/api/guides/api-specific-auth · https://developers.google.com/workspace/drive/api/guides/limits · https://developers.google.com/workspace/guides/quota-usage-tiers | 범위와 심사는 같다. **쿼터 등급 제도(Standard/Scaled Tier, 2026-11-24·2027-04-01 일정)는 `docs/providers/google-drive.md`에 없다** → 후속 제안. 개인 백업 앱 규모라 Standard Tier로 충분해 보인다. 큐의 일괄 업로드가 분당 한도에 닿을 가능성은 낮다 |
| AuthorizationClient (백그라운드 토큰, PRD 확인 요청 2) | 공식 문서: "call `AuthorizationClient.authorize()` once; in subsequent sessions, and as long as the granted permissions are not removed by the user, call the same method to obtain an access token ... **without any user interaction**." 액세스 토큰 수명은 1시간이고 로컬에 캐시된다. 만료되면 캐시에서 자동으로 지워지고, 무효가 된 토큰은 `clearToken()`으로 지운다. `hasResolution()`은 "결과에 실행해야 할 resolution이 있다"는 뜻이며 이때 `PendingIntent`로 동의 화면을 띄운다. `Identity.getAuthorizationClient`에는 **`Context` 오버로드와 `Activity` 오버로드가 둘 다 있다.** 공식 문서는 Context로 만든 클라이언트의 제약이나 백그라운드 호출 가능 여부를 **명시하지 않는다(미확인)**. `revokeAccess()`는 앱의 모든 범위를 철회하고 캐시도 지운다. 리프레시 토큰은 서버용 offline access로만 받고 기기에 저장하지 말라고 한다 | — | — | 2026-12-20 | https://developer.android.com/identity/authorization · https://developers.google.com/android/reference/com/google/android/gms/auth/api/identity/Identity · https://developers.google.com/android/reference/com/google/android/gms/auth/api/identity/AuthorizationResult | M1과 같다. **판단 (보수적)**: 이미 동의한 `drive.file`이면 Activity 없이 `Context`로 `authorize()`를 불러 토큰을 받을 수 있다고 본다. 문서의 "without any user interaction"과 Context 오버로드가 근거이고, M1 `PlayServicesDriveAuthorization.token()`이 이미 이렇게 동작한다. **동의가 철회되었거나 다시 필요하면 결과가 `hasResolution() == true`로 온다. 백그라운드에서는 PendingIntent를 띄울 수 없으므로(Android 백그라운드 Activity 시작 제한) 큐를 멈추고 "다시 로그인 필요" 알림·화면으로 넘겨야 한다** — M1 코드는 이미 `DriveAuthorizationException("Drive consent is required again")`을 던지고 업로더가 `UploadFailure.Unauthorized`로 바꾼다. 알림에 PendingIntent(앱 열기)를 넣어 사용자가 앱에서 다시 동의하게 하는 방식이 일반적이다. 실제 백그라운드 동작(프로세스가 막 시작된 직후, Doze 중 Play services 응답)은 **실기기 수동 QA로 확인해야 한다** |

### Android 플랫폼 (PRD 확인 요청 1·3·4 — 외부 API는 아니지만 공식 문서를 다시 확인함)

| 항목 | 공식 문서 확인 결과 | 확인일 | 출처 | 이번 작업에 주는 의미 |
|---|---|---|---|---|
| WorkManager 버전 | **최신 안정판 2.12.0 (2026-09-23).** 현재 진행 중인 alpha/beta/rc는 없다. 2.12.0에서 minSdk가 24로 올라갔고(2.11.0에서 23), compileSdk는 33 이상이 필요하다. 2.9.0부터 `CoroutineWorker`가 `work-runtime`에 들어가 `work-runtime-ktx`는 빈 아티팩트다. `work-runtime` 2.12.0 POM은 **`room-runtime` 2.7.0, `kotlinx-coroutines-android` 1.9.0, `startup-runtime` 1.1.1, `lifecycle-service`/`lifecycle-livedata` 2.6.2를 전이 의존성으로 가져온다** | 2026-12-20 | https://developer.android.com/jetpack/androidx/releases/work · https://dl.google.com/android/maven2/androidx/work/work-runtime/2.12.0/work-runtime-2.12.0.pom | minSdk 29와 compileSdk 37을 만족한다. **Room을 직접 쓰지 않아도 WorkManager가 Room 런타임을 앱에 넣는다** → "Room 미승인(OOS-8)"과 충돌하지는 않지만, Grill에서 큐 저장소를 고를 때 고려할 사실이다 (B-2). 전이 의존성 버전(lifecycle 2.6.2 등)은 앱의 상위 버전으로 맞춰진다 |
| content URI 트리거 | WorkManager API: `Constraints.Builder.addContentUriTrigger(uri, triggerForDescendants)` (@RequiresApi 24), `setTriggerContentUpdateDelay`, `setTriggerContentMaxDelay`. "identical to `JobScheduler`"라고 설명한다. JobScheduler 문서: "trigger URIs can not be used in combination with `setPeriodic(long)`" — **주기 작업과 함께 쓸 수 없고, 계속 감시하려면 실행이 끝날 때마다 같은 URI로 새 작업을 등록해야 한다.** 작업이 실행되는 동안에도 시스템이 변경을 계속 모아 다음 작업에 넘겨주므로 변경을 놓치지 않는다. 다만 처리 전에 다시 등록하면 현재 작업이 중단된다. 트리거 URI가 있는 작업을 JobScheduler에서 persist하는 것은 "모든 Android 버전에서 지원하지 않는다"(지원하지 않는 버전에서 `setPersisted(true)`와 함께 쓰면 `IllegalArgumentException`). WorkManager는 자체 DB로 작업을 보존하므로 이 제약을 직접 받지 않는다고 본다(보수적 해석 — 재부팅 후 트리거가 다시 걸리는지는 실기기 QA 대상). 2.9.0에서 content URI 작업 수 제한(`Configuration.Builder.setContentUriTriggerWorkersLimit`)이 생겼다 | 2026-12-20 | https://developer.android.com/reference/androidx/work/Constraints.Builder · https://developer.android.com/reference/android/app/job/JobInfo.Builder (`addTriggerContentUri`, `setPersisted`) · https://developer.android.com/jetpack/androidx/releases/work | 프로세스가 없어도 시스템이 감시하므로 앱이 종료돼도 감지할 수 있다. 감지 후 처리 → 재등록 루프를 직접 관리해야 하고, 트리거는 "무엇이 바뀌었는지"(URI 목록)만 알려줄 뿐 정확한 새 항목 목록을 보장하지 않는다 → **감지 후 MediaStore를 다시 조회해 "켠 시각 이후 + 아직 큐에 없음"으로 판정하는 단계가 따로 필요하다.** 재부팅 직후, 트리거를 잃은 경우에 대비한 보조 확인(앱 시작 시 또는 주기 작업으로 누락 스캔)이 필요한지는 Grill에서 정한다 |
| ContentObserver | `JobInfo.Builder.addTriggerContentUri` 설명이 "monitored with a `ContentObserver`"라고 한다. 앱이 직접 `ContentResolver.registerContentObserver`로 등록하면 그 프로세스가 살아 있는 동안만 동작한다(일반 플랫폼 동작. 별도 공식 문단은 이번에 확인하지 않음) | 2026-12-20 | 위 JobInfo.Builder | 앱 프로세스가 종료되면 감지가 멈추므로 **"앱을 열지 않아도" 목표에는 단독으로 부족하다.** 앱이 실행 중일 때 빠르게 반응하는 보조 수단으로만 의미가 있다 |
| MediaStore generation | `MediaStore.getGeneration(context, volumeName)`은 API 30부터 있다(R Extensions 1). 값은 단조 증가하고 비교할 수 있으며, `DATE_ADDED`/`DATE_MODIFIED`보다 견고하다(파일 시각 변경이나 시스템 시계 변경에 영향받지 않음). 비교 전에 `getVersion(context, volume)`(API 29)이 바뀌었는지 먼저 봐야 하고, 바뀌었으면 generation이 초기화된 것으로 보고 전체 동기화를 한다. 컬럼 `MediaColumns.GENERATION_ADDED`/`GENERATION_MODIFIED`도 API 30부터다. `DATE_ADDED`는 초 단위 epoch(API 1). `IS_PENDING` 항목(기록 중인 사진)은 기본 쿼리에서 빠진다 | 2026-12-20 | https://developer.android.com/reference/android/provider/MediaStore (`getGeneration`, `getVersion`) · https://developer.android.com/reference/android/provider/MediaStore.MediaColumns · https://developer.android.com/training/data-storage/shared/media#detect-updates-media-files | **minSdk 29라 API 29 기기에서는 generation을 쓸 수 없다** → API 29는 `DATE_ADDED`(+ `_ID`)로 대체하고 30 이상은 generation을 쓰는 분기가 필요하다. 이는 "무엇이 새 사진인가" 판정 방법이고, 트리거(언제 확인하나)와는 별개다. 카메라가 기록 중인 사진(`IS_PENDING=1`)은 기록이 끝난 뒤의 다음 변경 알림에서 잡힌다 |
| 감지 방법 비교 (요약) | — | 2026-12-20 | 위 문서 종합 | ① **WorkManager content URI 트리거**: 프로세스 없이도 시스템이 감시하고, 이미 승인 후보인 WorkManager 하나로 끝난다. 일회성이라 재등록 루프가 필요하다. 지연은 `setTriggerContentUpdateDelay`/`MaxDelay`로 조정한다. ② **ContentObserver**: 프로세스에 묶여 백그라운드 목표에 부족하다. ③ **generation/`DATE_ADDED` 주기 확인**(PeriodicWorkRequest, 최소 15분): 트리거를 잃어도 반드시 따라잡는다. 다만 즉시성은 떨어진다. **보수적 제안**: ①을 주 감지로 하고, 판정은 ③의 "마지막 확인 지점 이후 조회"(API 30+는 generation, 29는 DATE_ADDED·_ID)로 한다. 누락 보정용 주기 확인을 둘지는 Grill에서 정한다 |
| expedited 작업 | `setExpedited(OutOfQuotaPolicy)` (2.7.0+). 짧은 작업("complete within a few minutes")용이고, 대기 버킷 기반 쿼터가 있으며, 앱이 포그라운드에 있으면 쿼터를 소모하지 않는다. JobScheduler 문서: "Expedited jobs may only set network, storage-not-low, and persistence constraints" — **충전 제약과 함께 쓸 수 없다.** Android 12 미만에서는 포그라운드 서비스로 대체되므로 `getForegroundInfo()` 구현이 필수다(없으면 런타임 크래시). `setForeground()`는 Android 12 이상에서 백그라운드 시작 제한으로 예외를 던질 수 있다 | 2026-12-20 | https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work · JobInfo.Builder `setExpedited` | PRD는 "즉시성은 요구하지 않는다"고 했다 → **expedited는 필요 없다(보수적 선택: 쓰지 않음)**. 충전 조건과도 맞지 않는다 |
| long-running worker / 포그라운드 서비스 유형 | 10분을 넘는 작업에는 `setForeground()`로 WorkManager가 포그라운드 서비스를 띄운다. **targetSdk 34 이상이면 모든 long-running worker에 포그라운드 서비스 유형 선언이 필수다**(매니페스트에서 `androidx.work.impl.foreground.SystemForegroundService`에 `foregroundServiceType` 병합 + `ForegroundInfo`에 유형 지정). 업로드는 `dataSync` 유형이며 `FOREGROUND_SERVICE_DATA_SYNC` 권한이 필요하고 런타임 전제조건은 없다. **targetSdk 35 이상**: dataSync는 24시간 중 합계 6시간까지만 실행되고, 넘으면 `onTimeout` → 몇 초 안에 멈추지 않으면 크래시한다. 소진 후 새 dataSync를 시작하면 `ForegroundServiceStartNotAllowedException`이 난다(사용자가 앱을 열면 초기화). BOOT_COMPLETED 리시버에서 dataSync를 시작할 수 없다. **Android 16부터는 long-running worker가 앱의 job 쿼터를 소진할 수 있다.** Play Console에 포그라운드 서비스 유형 선언이 필요하다(targetSdk 34 이상). 공식 대안 문서는 "사용자가 시작하지 않은 백그라운드 미디어 업로드"에 **WorkManager(10분 미만 작업)를 권장**하고, 사용자 시작 전송에는 UIDT를 권장한다 | 2026-12-20 | https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running · https://developer.android.com/develop/background-work/services/fgs/service-types · https://developer.android.com/about/versions/15/behavior-changes-15 · https://developer.android.com/develop/background-work/background-tasks/data-transfer-options | **보수적 제안: 포그라운드 서비스를 쓰지 않고 일반 WorkManager 작업을 사진 1장(또는 짧은 묶음) 단위로 짧게 끊는다.** 시스템이 중단해도 resumable과 큐 재시도로 이어갈 수 있게 한다. 이렇게 하면 `FOREGROUND_SERVICE*` 권한, Play 선언, 6시간 제한, 백그라운드 FGS 시작 예외가 모두 생기지 않는다. 대용량 사진 1장이 10분을 넘는 경우는 드물다고 보지만 실기기 QA로 확인한다. PRD도 "포그라운드 서비스가 필요한지는 Grill에서 확인"이라고 했다 → Grill B-4 |
| UIDT (user-initiated data transfer job) | API 34+ `JobInfo.Builder.setUserInitiated`. 앱이 포그라운드에 있을 때만 예약할 수 있고, "should NOT be used for automatic features"라고 명시되어 있다. `RUN_USER_INITIATED_JOBS` 권한과 알림이 필요하다. WorkManager에는 이 API가 없다(JobScheduler 전용) | 2026-12-20 | JobInfo.Builder `setUserInitiated` · data-transfer-options | **자동 업로드에는 쓸 수 없다.** AC-6 "실패한 항목 다시 시도"처럼 사용자가 시작하는 경우에만 후보가 되지만, 범위를 넓히는 것이므로 쓰지 않는 것이 보수적이다 |
| 제약·재시도 백오프 | `Constraints`: `setRequiredNetworkType(NetworkType.UNMETERED)`(Wi-Fi·비데이터 요금), `setRequiresCharging(true)`, `setRequiresBatteryNotLow`, `setRequiresStorageNotLow`, `setRequiredNetworkRequest`(2.10.0+, API 28+). 실행 중 제약이 깨지면 워커를 멈추고, 조건이 다시 맞으면 재시도한다. `Result.retry()` → 백오프 기본값은 **EXPONENTIAL 30초**, 최소 `MIN_BACKOFF_MILLIS` 10초. LINEAR/EXPONENTIAL 두 가지(지연은 정확하지 않지만 최소값보다 짧지는 않음). 주기 작업의 최소 간격은 15분. 2.11.0-alpha01에 시스템 중단 시 백오프를 적용하는 실험 API가 추가됐다(이름은 미확인) | 2026-12-20 | define-work 문서 · Constraints.Builder | AC-3의 "기본 Wi-Fi, 선택 시 충전"은 `UNMETERED` + `setRequiresCharging(설정값)`으로 바로 표현된다. AC-4의 일시 실패는 `Result.retry()`, 영구 실패는 `Result.failure()` 또는 큐 항목을 "실패"로 기록하고 `success()`로 끝내는 방식 중에서 고른다(Grill B-6). 업로더 내부의 3회 즉시 재시도(1s→2s→4s)와 WorkManager 백오프가 겹친다 |
| 재부팅·프로세스 종료 | WorkManager 작업은 자체 DB에 저장되어 재부팅 후에도 다시 예약된다(WorkManager의 기본 특성. 이번에 별도 문단은 확인하지 않음). `RECEIVE_BOOT_COMPLETED`는 WorkManager 매니페스트에서 병합된다(30에서 merged manifest로 확인) | 2026-12-20 | https://developer.android.com/develop/background-work/background-tasks/persistent | AC-3 "재부팅해도 남은 큐 처리"는 WorkManager 작업 + 큐 저장소로 충족할 수 있다. 실제 재부팅 동작은 수동 QA 대상이다 |
| 테스트 도구 (work-testing) | `androidx.work:work-testing` 2.12.0. `WorkManagerTestInitHelper.initializeTestWorkManager(context, config)`, `SynchronousExecutor`, `TestDriver`(`setAllConstraintsMet`, `setInitialDelayMet`, `setPeriodDelayMet`). **`CoroutineWorker`는 `TestListenableWorkerBuilder`로 테스트하는 것을 강하게 권장한다**(work-testing의 기본 실행기는 `Dispatchers.Default`를 쓰기 때문). 공식 문서는 `androidTestImplementation`(계측 테스트) 예시만 보여 준다. **Robolectric(local unit test)에서 쓸 수 있다는 문장은 공식 문서에 없다(미확인)** — 실무에서는 Robolectric과 함께 흔히 쓰지만, 30 단계에서 실제로 돌려 확인해야 한다. content URI 트리거를 시뮬레이션하는 API(`TestDriver`)는 문서에 없다 | 2026-12-20 | https://developer.android.com/develop/background-work/background-tasks/testing/persistent/integration-testing · https://developer.android.com/jetpack/androidx/releases/work | 프로젝트 검증 명령에는 계측 테스트(`connectedAndroidTest`)가 없다(가이드 8.1). 따라서 work-testing을 **`testImplementation` + Robolectric**으로 써야 AC를 자동으로 검증할 수 있다. 트리거 발생 자체는 테스트하기 어려우므로 "트리거 후 판정·큐 적재 로직"을 순수 함수나 Fake로 분리해 검증하고, 실제 트리거 발생은 수동 QA로 넘기는 것이 현실적이다 |
| POST_NOTIFICATIONS (Android 13+) | 런타임 권한이다. targetSdk 33 이상 앱이 새로 설치되면 알림은 기본적으로 꺼져 있다. 앱이 요청 시점을 정하며, 사용자 행동에 맞춰 요청하라고 권장한다(예: 기능을 켤 때). 거부하면 모든 채널이 차단되고, FGS 알림은 서랍에는 안 보이고 작업 관리자에만 보인다. FGS를 시작하는 데는 이 권한이 필요 없다. 보내기 전에 `areNotificationsEnabled()`로 확인하라고 한다 | 2026-12-20 | https://developer.android.com/develop/ui/views/notifications/notification-permission | AC-5의 "다시 로그인 필요" 알림은 이 권한이 있어야 보인다. **요청 시점 제안: 자동 업로드를 켤 때 사진 권한과 함께 요청한다.** 거부되면 화면 표시(AC-5·AC-6)만으로 알리고 실패를 숨기지 않는다. 매니페스트에 선언이 필요하다(현재 없음). API 29~32에서는 런타임 권한이 없다 |
| 부분 사진 접근 (READ_MEDIA_VISUAL_USER_SELECTED, API 34+) | 부분 접근이면 MediaStore 쿼리는 사용자가 고른 사진만 돌려준다("the same approach works whether the granted access is partial or full"). 접근은 "eventually expires"하므로 임시로 다뤄야 한다. 권한 상태는 앱이 백그라운드로 갈 때나 설정 변경, 권한 자동 초기화, 앱 hibernation으로 바뀔 수 있으므로 **저장하지 말고 매번 `checkSelfPermission`으로 확인하라**고 한다. Android 15 이상(또는 Play 시스템 업데이트를 받은 14)에서는 `QUERY_ARG_LATEST_SELECTION_ONLY`로 마지막 선택만 조회할 수 있다. targetSdk 36 + Android 16 기기에서는 부분 접근을 고를 때 앱이 소유한 사진이 미리 선택되어 보인다 | 2026-12-20 | https://developer.android.com/about/versions/14/changes/partial-photo-video-access · https://developer.android.com/training/data-storage/shared/media | **새로 찍은 사진은 사용자가 고르지 않았으므로 부분 접근 상태의 MediaStore 쿼리에 나오지 않는다**(문서 서술에서 추론, 공식 문장은 아님 — 실기기 QA로 확인). 따라서 **부분 접근 상태에서는 자동 감지가 사실상 동작하지 않는다.** 보수적 제안: 자동 업로드는 전체 접근(API 33+ `READ_MEDIA_IMAGES`, 29~32 `READ_EXTERNAL_STORAGE`)을 전제로 하고, 부분 접근이면 켜기 전에 이유를 안내한다. 워커는 실행할 때마다 권한을 다시 확인하고, 권한이 없으면 "권한 없음"으로 멈춘 상태를 표시한다. `ACCESS_MEDIA_LOCATION`이 없으면 M1처럼 원본(위치 포함)을 읽을 수 없어 업로드를 막는다 (M1 판단 기록 10과 같다) |
| Play 정책 | `READ_MEDIA_IMAGES/VIDEO`는 Play 정책상 제한된 권한이라 Photo Picker를 권장한다(media 문서 경고). targetSdk 34 이상에서 FGS를 쓰면 Play Console에 유형을 선언해야 한다 | 2026-12-20 | media 문서, fgs/service-types | PRD OOS(Play Console 정책 선언)와 일치한다. FGS를 쓰지 않으면 FGS 선언은 필요 없다 |

## 비밀값 관리

- `android/local.properties`(gitignore 대상)의 `picgather.googleServerClientId`나 Gradle 속성을 `BuildConfig.GOOGLE_SERVER_CLIENT_ID`에 넣는다(M1). 이번 작업에서는 새 비밀값이 필요 없다.
- 루트 `.gitignore`: `.env*`, `*.keystore`, `*.jks`, `google-services.json`, `GoogleService-Info.plist`, `**/secrets/`, `*.p8`, `*.p12`, `*.mobileprovision`, `android/local.properties`.
- 토큰: 앱은 저장하지 않는다(AuthorizationClient 캐시). 큐 저장소에 토큰이나 계정 이메일을 넣지 않는다. 로그에 토큰을 출력하지 않는다(`picgather-rules.yaml`).
- ⚠️ 40단계 gate는 `secret_patterns.content`(`refresh_token`, `client_secret` 등)와 `skip_patterns`(`.skip(` 등)를 변경분 내용에서 찾는다. M1처럼 식별자·주석·`InputStream.skip(` 사용을 피해야 한다(M1 판단 기록 16).
- 테스트 fixture: 실사진·실제 EXIF(위치)는 쓰지 않는다. `SyntheticJpeg`를 재사용한다.

## Grill 확인 필요

### A. 제품·범위 결정 (PRD AC에 직접 영향)

1. **감지 방식 (AC-2)**: 위 "감지 방법 비교" 참고. 보수적 제안은 WorkManager content URI 트리거(`MediaStore.Images.Media.EXTERNAL_CONTENT_URI`, descendants 포함)를 주 감지로 쓰고, 실행할 때마다 다시 등록하는 것이다. 판정은 "마지막 확인 지점 이후" 조회로 한다(API 30+ generation, 29는 `DATE_ADDED`·`_ID`). 누락 보정용 주기 확인(15분 이상)을 둘지, 앱이 실행 중일 때 ContentObserver를 쓸지 정해야 한다.
2. **"켠 시점 이후 사진"의 기준 (AC-1, AC-2)**: 기준을 무엇으로 할지 정해야 한다 — 켠 시각(벽시계)과 `DATE_ADDED`를 비교할지, 켠 시점의 generation/`_ID` 최댓값을 기록할지. `DATE_TAKEN`은 촬영 시각이라 다른 앱에서 복사해 온 옛 사진이 "새로 생긴 사진"인지 애매하다. 보수적 제안: "켠 뒤 MediaStore에 새로 추가된 항목"(generation 또는 `_ID`·`DATE_ADDED`)을 기준으로 하고 촬영 시각은 보지 않는다. 스크린샷·다운로드 이미지도 대상이 되는지는 `BackupFilter` 범위 문제다(이번에는 형식만 판정한다는 것이 PRD 결정).
3. **부분 접근 상태 (AC-1)**: 자동 업로드를 전체 접근에서만 켤 수 있게 할지 정해야 한다. 부분 접근에서는 새 사진이 보이지 않는다(추론). 부분 접근에서 켜려고 하면 "전체 접근 필요" 안내와 다시 요청을 보이는 방식을 제안한다. `ACCESS_MEDIA_LOCATION`이 없을 때의 동작은 M1과 같게 업로드를 막고 사유를 표시하는 것이 맞는지도 확인해야 한다.
4. **POST_NOTIFICATIONS 요청 시점과 거부 시 동작 (AC-5)**: 자동 업로드를 켤 때 요청하자고 제안한다. 거부되면 알림 없이 화면 상태만으로 알린다.
5. **"다시 로그인" 후 큐 재개 (AC-5)**: 앱이 다시 실행될 때 계정 이메일은 메모리에만 있어 로그인 버튼부터 보인다(M1 판단 8). 백그라운드에서는 계정 이메일 없이 `authorize()`만으로 토큰을 받는다(Credential Manager가 정한 기본 계정 기준). 다시 로그인하면 멈춘 큐를 어떻게 재개할지(작업 재등록, 실패 항목 상태 초기화) 정해야 한다. 앱 재시작 후 "로그인 상태"를 어떻게 판단할지도 이번 범위에 포함되는지 확인해야 한다. 자동 업로드는 앱을 열지 않아도 돌아야 하므로, 화면의 로그인 상태와 백그라운드 토큰 가능 여부가 따로 놀 수 있다.
6. **"이미 올린 사진" 판정 (AC-2)**: 판정 방법을 정해야 한다 — 큐 저장소에 남긴 기록(MediaStore ID 또는 sha256)으로 할지, 업로드 시점의 Drive sha256 검색(M1 `AlreadyUploaded`)에 맡길지. iOS가 받아서 지운 사진이 다시 올라가는 문제는 PRD OOS(M2)다. M1에서 수동으로 올린 사진은 Drive 검색으로 걸러진다.
7. **실패 항목 다시 시도 (AC-6)**: 영구 실패 항목을 사용자가 다시 시도하면 즉시 실행할지(제약은 그대로), 제약을 무시할지 정해야 한다. 보수적 제안은 같은 제약으로 다시 등록하는 것이다.
8. **요금제** (`picgather-rules.yaml` grill_prompts): 가이드 5.2 초안은 "백그라운드 자동 동기화 = Pro"다. PRD는 게이트를 M5로 미루고 이번에는 모두 쓸 수 있게 했다 → OOS로 기록할지 확인해야 한다.

### B. 기술 결정·새 라이브러리 (카탈로그에 없음 — 승인 전 추가 금지)

버전은 2026-12-20 Google Maven 기준 최신 정식판이다. Room과 DataStore는 M1(2026-12-12) 기록을 인용했다.

| # | 후보 | 필요성 | 대안 | 현재 버전 | 비고 |
|---|---|---|---|---|---|
| B-1 | `androidx.work:work-runtime` (+ 테스트 `androidx.work:work-testing`) | 조건부 실행(UNMETERED, 충전), 재시도 백오프, 재부팅 후 이어가기, content URI 트리거. 가이드 4.2·8.1과 `project.yaml` test_tools에 이미 계획되어 있다 | JobScheduler 직접 사용: 의존성은 0개지만 재부팅 보존(트리거 작업의 persist 제한), 재시도 관리, 테스트 도구(work-testing)를 직접 만들어야 한다 | 2.12.0 | `work-runtime-ktx`는 빈 아티팩트라 필요 없다. 전이 의존성으로 room-runtime 2.7.0, coroutines-android, startup-runtime이 들어온다. 기본 자동 초기화(androidx.startup)를 쓸지, 수동 DI용 `Configuration.Provider` + `WorkerFactory`를 쓸지 정해야 한다(C-3). work-testing을 Robolectric에서 쓸 수 있는지는 30 단계에서 확인한다 |
| B-2 | 큐 저장소: Room (`androidx.room:room-runtime` + KSP 플러그인 + compiler) | 큐 항목(상태, 사유, 시도 횟수, 시각) 질의·갱신, 화면 Flow 관찰 | (a) WorkManager 자체를 큐로 쓴다: 항목마다 unique work + 태그 + `WorkInfo` 관찰(`getWorkInfosByTagFlow`). 저장소가 필요 없지만 "실패 사유"·"최근 성공" 같은 기록은 WorkInfo outputData와 prune 정책에 묶인다. (b) SharedPreferences/파일 JSON: 의존성 0개, 항목 수가 많아지면 동시성·성능 문제가 생긴다 | Room 2.8.5 (M1 기록). WorkManager가 이미 room-runtime 2.7.0을 전이로 가져온다 | ⚠️ AGP 9 내장 Kotlin + configuration cache와 KSP 플러그인 호환성은 M1에서도 확인하지 못했다(Hilt와 같은 이유로 미뤘다). 보수적 제안: (a) 또는 (b)를 먼저 검토하고, Room은 정당화가 있을 때만 쓴다 |
| B-3 | `androidx.datastore:datastore-preferences` | 자동 업로드 설정(켜짐, 켠 시점, 충전 조건)을 Flow로 관찰 | SharedPreferences(`DeviceIdStore` 선례, 의존성 0개) | 1.3.0 (M1 기록) | M1 OOS-8과 같은 이유로 SharedPreferences를 제안한다 |
| B-4 | 포그라운드 서비스(dataSync) 사용 여부 | 10분 넘는 대용량 업로드 보호 | 사진 1장 단위의 짧은 작업 + resumable 재개 + 큐 재시도 | — | 쓰면 `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, 매니페스트 병합 선언, 알림, Play 선언, targetSdk 35+ 6시간 제한 처리, Android 12+ 백그라운드 FGS 시작 예외 처리, Android 16 job 쿼터 소진 위험이 따라온다. 보수적 제안: 쓰지 않는다 |
| B-5 | expedited 작업 | 즉시 실행 | 일반 작업 | — | PRD가 즉시성을 요구하지 않고 충전 제약과 함께 쓸 수 없다 → 쓰지 않는다 |
| B-6 | 실패 분류 ↔ WorkManager 결과 매핑 | AC-4 | — | — | `UploadFailure` 기준 제안: **일시** = `Network`, `RetriesExhausted(429/5xx)`, `Http(403, rateLimitExceeded…)` → `Result.retry()`(EXPONENTIAL). **영구** = `StorageQuotaExceeded`, `SourceUnreadable`(파일 삭제됨·권한 없음), 지원하지 않는 형식, `AssetReadResult.NoCaptureTime`, `Http(4xx 기타)`, `UnexpectedResponse` → 항목을 "실패(사유)"로 기록. **인가** = `Unauthorized` → 큐 전체 정지 + 알림(AC-5). 업로더 내부의 3회 즉시 재시도와 WorkManager 재시도를 모두 둘지, 백오프 기본 30초를 그대로 쓸지, 최대 시도 횟수(`runAttemptCount`)를 둘지 정해야 한다. M1은 네트워크 IOException을 재시도하지 않았지만 큐에서는 재시도 대상이다(PRD) |
| B-7 | `androidx.work` 외 알림 | `NotificationCompat`(core-ktx 1.19.1에 이미 있음) | — | — | 새 의존성은 필요 없다 |

### C. 구조·범위 밖 수정 후보 (직접 판단하지 않음)

1. **`MediaStorePhotoLibrary`와 `PhotoItem`/`PhotoLibrary`/`PhotoFormats`의 위치**: 지금은 `app/photos`에 있다. 워커 모듈(`core/sync`)에서 MediaStore 조회와 원본 읽기를 하려면 `core/media`로 옮기거나, 워커를 `app`에 두어야 한다. 옮기면 M1 코드를 고치게 된다(범위 밖 수정 후보, M1 판단 기록 3이 이미 이동을 제안함). 새 사진 조회(generation/`DATE_ADDED` 기준) 함수를 같은 클래스에 넣을지 따로 둘지도 정해야 한다.
2. **모듈 신설**: `core/sync`(워커, 큐, `BackupFilter`)를 만들지, 처음에는 `app`에 둘지 정해야 한다. 만들면 `settings.gradle.kts`와 루트 `unitTest` 등록이 필요하다. `core/data`(Room)는 B-2 결정에 따른다.
3. **WorkManager 초기화와 DI**: 워커가 `AccessTokenSource`, `DriveRelayUploader`, `AssetReader`를 받으려면 `PicGatherApplication`이 `Configuration.Provider`를 구현하고 매니페스트에서 기본 초기화(`androidx.startup`의 WorkManagerInitializer)를 제거하는 수정이 필요하다. 아니면 워커 안에서 `(applicationContext as PicGatherApplication).dependencies`로 꺼내 쓴다. `AppDependencies`와 `PicGatherApplication`을 고치는 일이다.
4. **`PlayServicesDriveAuthorization`의 위치와 백그라운드 사용**: `app/auth`에 있으므로 워커가 `app`에 없으면 `AccessTokenSource` 인터페이스로만 주입받아야 한다. 프로세스가 막 시작된 백그라운드 상태에서 `Tasks.await`가 메인 스레드에서 호출되지 않도록 보장해야 한다(Worker는 백그라운드 스레드에서 실행).
5. **업로드 경계 공유**: `RelayUpload`(app/upload)를 워커에서도 쓸지, `DriveRelayUploader`를 직접 쓸지 정해야 한다. 수동 업로드(M1 ViewModel)와 자동 업로드(워커)가 같은 사진을 동시에 올리는 경합도 있다. Drive sha256 검색은 동시 업로드를 막지 못한다.
6. **resumable 세션 재개**: 프로세스가 종료된 뒤 이어 올리려면 세션 URI(1주 유효)를 큐에 저장해야 한다. M1 판단 6은 "M1.5 큐로 미룸"이었다. 이번 AC에 넣을지(보수적 제안: 넣지 않고 처음부터 다시 올린다. 사진은 대부분 작다), 세션 URI가 비밀값이나 토큰처럼 다뤄져야 하는지 정해야 한다.
7. **매니페스트 변경**: `POST_NOTIFICATIONS`를 추가해야 한다. FGS를 쓰면 `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `SystemForegroundService` 병합 선언이 필요하다. WorkManager 초기화 제거(C-3)도 매니페스트 수정이다. refined-prd에 명시해야 한다(M1 매니페스트 주석 관례).
8. **테스트 대역 공유**: `UploadTestFakes`, `FakePhotoContent`, `SyntheticJpeg`, `DriveTestSupport`는 모듈별 `src/test`에 있어 새 모듈에서 쓰려면 복사하거나 테스트 지원 모듈이 필요하다(M1 impl-report 공통화 후보 "낮음"). `core/testing`은 순수 JVM이라 Android 대역을 넣을 수 없다.
9. **문서 불일치 정리**: `android/README.md`, 가이드 4.2·4.3, `project.yaml` `location_of_truth`, 루트 `CLAUDE.md` "현재 단계"가 M1 결과를 반영하지 않았다. 이번 workitem에서 고칠지(문서 수정은 범위 밖 후보), 따로 할지 정해야 한다.

## 후속 제안

(이번 작업에서는 수정하지 않는다)

1. **`docs/providers/google-drive.md` 갱신** (advisory gate `picgather.provider_doc_updated`): 확인일을 2026-12-20으로 올린다. M1 stage 10 후속 제안 1(업로드 방식, 쿼터, 오류 코드, appProperties, Android 인증 방식)이 아직 반영되지 않았다. 여기에 **쿼터 등급(Standard/Scaled Tier, 2026-11-24·2027-04-01 일정, REST API는 일일 요청 상한 없음)**과 **백그라운드 토큰 동작**(동의 후에는 `authorize()`로 UI 없이 토큰을 받음, 철회되면 `hasResolution()` → 앱에서 다시 동의)을 추가한다.
2. **`android/README.md` 갱신**: 모듈 표에 `core:media`, `provider:gdrive`를 추가하고 `app`의 현재 역할을 적는다. 테스트 행에 MockWebServer를 추가한다(이번 작업 후에는 work-testing도). M1 이후 결정(수동 DI, SharedPreferences, OkHttp)을 적는다.
3. **가이드 4.2·4.3절 갱신**: `core/media`, `provider/gdrive`를 ✅로 바꾼다. "DI Hilt (M1에서 도입)"을 실제 결정(수동 주입, M1 OOS-8)으로 고친다. 백그라운드 행에 content URI 트리거 우선(ContentObserver는 프로세스에 묶임)과 FGS 사용 여부 결정을 적는다.
4. **`ai-sdlc/project.yaml` `location_of_truth`**: `core/media (예정)` → 존재로 고친다. 이번 결정에 따라 `core/sync`·`core/data` 상태를 갱신한다. `design_system` 설명은 토큰만 있다는 실제와 맞춘다(M1 후속 제안 6과 같음).
5. **루트 `CLAUDE.md` "현재 단계"**: "다음: M1"을 "M1 완료, 다음 M1.5"로 바꾼다.
6. **가이드 9장 / Play 준비 메모**: 자동 백업에 `READ_MEDIA_IMAGES` 전체 접근이 사실상 필요하다는 점(부분 접근에서는 새 사진이 보이지 않음), FGS를 쓰면 Play 선언과 dataSync 6시간 제한이 생긴다는 점을 출시 준비 항목으로 기록한다.
7. **수동 QA 체크리스트(M4 또는 이번 verify-report)**: 실기기에서 확인할 항목 — 앱을 종료한 뒤 촬영하면 감지·업로드되는지, 재부팅 후 큐가 이어지는지, Wi-Fi/데이터 전환, 충전 조건, Doze, 제조사 배터리 최적화, 백그라운드 토큰 획득, 동의 철회 → "다시 로그인 필요" 알림, 부분 접근에서 새 사진이 안 보이는지, 5 MB가 넘는 사진. M1에서 확인하지 못한 항목(실기기, 부분 접근, 권한 거부, 5 MB 초과)도 함께 확인한다.
8. Phase 전환 검토: 해당 없음 (`exempt`, 이번 범위는 Android 단독으로 `phase_exemption.scope` 안이다).
