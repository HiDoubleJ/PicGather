# android

Kotlin + Jetpack Compose, Gradle 멀티모듈. 검증: `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (JDK 21)

| 모듈 | 내용 |
|---|---|
| `app` | 앱 진입점과 기능 패키지: `auth`(Google 로그인·Drive 권한), `photos`(MediaStore 사진 목록·권한), `upload`(수동 업로드 화면 상태), `sync`(자동 업로드: 새 사진 감지, WorkManager 워커, 큐 상태), `ui`(Compose 화면). 수동 주입은 `AppDependencies` |
| `core:model` | 도메인 모델·계약 모델 (순수 Kotlin, kotlinx.serialization). `Asset`, `DriveRelayFile` |
| `core:media` | 원본 읽기·SHA-256·촬영 시각(EXIF → MediaStore)·기기 ID (`AssetReader`, `DeviceIdStore`) |
| `core:designsystem` | Compose 테마·토큰 (`PicGatherTheme`, `PgTheme.spacing`). 공통 컴포넌트는 아직 없음 |
| `core:testing` | 테스트 지원 (`ContractFixtures` — contracts/fixtures 로더) |
| `provider:gdrive` | Google Drive 중계 업로드 (순수 JVM, OkHttp REST, 재개 가능 업로드, 중복 확인, 재시도). `DriveRelayUploader` |

로그인용 OAuth 클라이언트 ID는 `local.properties`(git 제외)의 `picgather.googleServerClientId`에 넣는다 (웹 클라이언트 ID, 꺾쇠괄호 없이). 없으면 앱이 "로그인 설정 없음"을 표시한다.

## M0 결정 (2026-11-19)
| 항목 | 값 | 비고 |
|---|---|---|
| AGP / Gradle | 9.5.1 / 9.8.1 | AGP 9 내장 Kotlin 사용 (kotlin-android 플러그인 없음) |
| Kotlin | 2.4.21 | |
| compileSdk / targetSdk / minSdk | 37 / 36 / 29 | Compose BOM 2026.09.00이 compileSdk 37 요구. minSdk 29는 M1 Grill에서 재확인 |
| 정적 분석 | Spotless(ktlint 1.8.0, android_studio 스타일), detekt 2.0.0-alpha.6 + Compose 규칙(compose-rules 0.6.8), Android Lint | detekt는 Kotlin 2.4 대응 정식판이 없어 alpha 사용. 설정: `config/detekt/detekt.yml`, 리포트: `build/reports/detekt/` |
| 테스트 | JUnit4, Robolectric 4.18.1 | MockK·Turbine은 카탈로그에만 등록 (M1·M1.5에서 coroutines-test, MockWebServer, work-testing 사용) |

## M1·M1.5 결정 (2026-12-12, 2026-12-20)
상세: `ai-sdlc/workitems/android-gdrive-upload/`, `ai-sdlc/workitems/android-media-watch-queue/`의 refined-prd·impl-report.

| 항목 | 값 | 비고 |
|---|---|---|
| DI | 수동 주입 (`AppDependencies`, WorkManager는 `SyncWorkerFactory`) | Hilt는 AGP 9 호환 미확인으로 보류 |
| 로컬 저장 | SharedPreferences (기기 ID, 자동 업로드 설정·기록) | Room·DataStore 없음. WorkManager가 내부용으로 Room 런타임을 가져옴 |
| Google 로그인·권한 | Credential Manager 1.6.0 + googleid 1.2.1, `AuthorizationClient`(play-services-auth 22.0.0) | 구 GoogleSignIn은 deprecated. 앱은 토큰을 저장하지 않음 |
| Drive HTTP | OkHttp 5.5.1 (REST 직접 호출), 테스트는 MockWebServer | Google API 클라이언트 라이브러리는 쓰지 않음 |
| 백그라운드 | WorkManager 2.12.0. 감지는 content URI 트리거 + 6시간 주기 보정, 업로드는 사진 1장 = 작업 1개, Wi-Fi(+ 선택 시 충전) | 포그라운드 서비스·expedited 작업 쓰지 않음. 수동 초기화(`Configuration.Provider`) |
| 사진 형식 | JPEG, HEIC, WebP, PNG | 동영상은 범위 밖 |
| 권한 | `READ_MEDIA_IMAGES`(부분 접근 처리), `ACCESS_MEDIA_LOCATION`, `POST_NOTIFICATIONS` | 자동 업로드는 전체 사진 접근이 있어야 켤 수 있음 |
