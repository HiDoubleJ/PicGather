# 구현 리포트 — android-gdrive-upload

> 생성: stage 30 (2026-12-12) · 소비: stage 40
> 진행 중 네트워크 오류(Maven ENOTFOUND)로 한 번 중단됐고 AC-6부터 이어서 진행했다. 재개할 때 작업 트리를 확인했다. AC-1~5 변경과 빈 `provider/gdrive` 골격만 있었고 손상된 것은 없었다.

## AC 커버리지

| AC ID | 플랫폼 | 테스트 파일 | 테스트명 | 결과 | 비고 |
|---|---|---|---|---|---|
| AC-1 | contracts | `contracts/scripts/validate.mjs` (`npm run validate`) | asset 4개 + drive-relay-file 2개 + device 2개 fixture | PASS | 거부 사례는 validate가 지원하지 않아 AC-2~4 플랫폼 테스트에서 검사 |
| AC-2 | backend | `backend/functions/test/contracts/asset.contract.test.ts` | round-trips ×4, rejects schemaVersion 1 / 3, accepts image/webp (v2) 외 기존 거부 케이스 | PASS | |
| AC-3 | ios | `ios/PicGatherKit/Tests/PicGatherCoreTests/AssetContractTests.swift` | everyFixtureRoundTrips, unsupportedSchemaVersionIsRejected(1, 3), webpMimeTypeIsAccepted 외 | PASS | 앱 타깃 시뮬레이터 테스트도 실행됨 (iPhone 18 Pro) |
| AC-4 | android | `core/model/.../AssetContractTest.kt`, `core/model/.../DriveRelayFileContractTest.kt` | unsupportedSchemaVersionIsRejected, webpMimeTypeIsAccepted, everyFixtureRoundTrips, everyFixtureRoundTripsThroughAsset, assetBecomesContractNameFolderAndAppProperties, everyMimeTypeHasContractExtension, everyAppPropertyFitsDriveByteLimit, invalidRelayFilesAreRejected | PASS | |
| AC-5 | android | `core/media/.../AssetReaderTest.kt`, `CapturedAtResolverTest.kt`, `DeviceIdStoreTest.kt` | jpegWithExifBecomesV2Asset, knownVectorHashIsLowerCaseHex, largeContentIsHashedCompletely, exifWithoutOffsetUsesDeviceZone, noCaptureTimeIsRejected, readFailureIsReportedNotHidden, CapturedAtResolver 5개, DeviceIdStore 2개 | PASS | EXIF는 코드로 만든 합성 JPEG (실사진·위치 없음) |
| AC-6 | android | `provider/gdrive/.../DriveRelayUploaderTest.kt` | createsFolderWhenMissingAndUploadsOriginalBytesWithContractMetadata, existingFolderIsReused, sameHashInFolderIsNotUploadedAgain | PASS | MockWebServer. 메타데이터는 drive-relay-file fixture와 비교 |
| AC-7 | android | `provider/gdrive/.../DriveRelayUploaderFailureTest.kt` (+ 표시: `app/.../UploadViewModelUploadTest.kt` uploadFailuresKeepTheirCause, alreadyUploadedIsDistinct) | progressIsReportedUntilAllBytesAreSent, unauthorizedIsRetriedOnceWithFreshToken, unauthorizedAfterReauthorizationFails, unavailableTokenFailsWithoutRequests, rateLimitAndServerErrorsAreRetriedWithExponentialBackoff, retriesStopAfterThreeAttempts, rateLimitExhaustionIsReported, storageQuotaExceededIsNotRetried, otherForbiddenIsNotRetried, networkErrorIsReported, unreadableSourceIsNotReportedAsNetworkError, interruptedUploadResumesFromServerOffset | PASS | 네트워크 오류는 닫힌 로컬 포트로 재현 |
| AC-8 | android | `app/.../upload/UploadViewModelAuthTest.kt`, `app/.../auth/CredentialManagerSignInTest.kt` | signedOutInitially, signInThenDriveGrantShowsAccount, consentIsRequestedThenGranted, rejectedConsentShowsCause, authorizationFailureShowsCause, signInProblemsShowCause, retryClearsPreviousError, blankServerClientIdIsReportedAsNotConfigured | PASS | Credential Manager·AuthorizationClient 실제 호출은 OOS-10 수동 QA |
| AC-9 | android | `app/.../photos/PhotoPermissionsTest.kt`, `app/.../upload/UploadViewModelPhotoAccessTest.kt` | requiredPermissionsDependOnApiLevel, notRequestedBeforeFirstPick, fullAccess, partialAccessOnApi34, missingLocationPermissionIsVisible, deniedCanBeAskedAgainWhenRationaleIsShown, permanentlyDeniedNeedsSettings, partialAccessShowsOnlyAllowedPhotosWithNotice, deniedAccessShowsNoPhotos, missingLocationPermissionBlocksUploadWithCause | PASS | |
| AC-10 | android | `app/.../photos/MediaStorePhotoLibraryTest.kt`, `PhotoFormatsTest.kt`, `app/.../upload/UploadViewModelUploadTest.kt`, `app/.../MainActivityTest.kt` | listsImagesNewestFirst, contentReadsOriginalWithLocation, originalWithoutLocationPermissionIsASecurityFailure, contractImageTypesAreSupported, otherTypesAreUnsupported, uploadShowsProgressThenSuccess, unsupportedFormatIsNotUploaded, readProblemsShowCause, uploadRequiresSignIn, photoListFailureIsShown, launchesWithoutCrash | PASS | MediaStore는 Robolectric 가짜 ContentProvider. Compose UI 자체는 자동 테스트 없음 (아래 판단 기록 6) |

### RED → GREEN 기록

| AC | RED 증거 (명령 → 실패 내용) | GREEN 증거 (명령 → 통과 내용) |
|---|---|---|
| AC-1 | fixture를 먼저 v2로 바꾸고 `webp-image.json`을 추가한 뒤 `npm run validate` → exit 1, 4 failures (`schemaVersion must be equal to constant 1`, `mimeType must be equal to one of the allowed values`). `drive-relay-file`은 validate가 스키마 기준으로만 순회해 fixture만으로는 실패시킬 수 없음 → 대체 증거: `ls schemas/drive-relay-file.schema.json` → No such file | 스키마 v2 + `drive-relay-file.schema.json` 추가 → `npm run validate` exit 0, 8 fixture(s) checked, 0 failure(s) |
| AC-2 | `npx vitest run test/contracts/asset.contract.test.ts` → 9 failed (round-trips ×4 `ContractError: unsupported schemaVersion`, schemaVersion 1이 거부되지 않음, webp 거부) | 같은 명령 → 35 passed |
| AC-3 | `swift test` (webp case 골격만 추가) → round-trip·webp·기존 케이스가 `.unsupportedVersion(2)`로 실패 | `swift test` → 12 tests in 2 suites passed |
| AC-4 | `./gradlew :core:model:test` (webp enum + DriveRelayFile 골격) → 21 tests, 8 failed (Asset v2 IllegalArgumentException, `toAsset` UnsupportedOperationException, from() 결과 불일치, 거부 안 됨) | 같은 명령 → BUILD SUCCESSFUL |
| AC-5 | `./gradlew :core:media:testDebugUnitTest` (골격: 항상 NoCaptureTime / null / 빈 ID) → 13 tests, 11 failed (ClassCastException·AssertionError) | 같은 명령 → BUILD SUCCESSFUL. 이후 EXIF 오프셋 검증을 `-05:00`으로 강화해 재통과 |
| AC-6 | `./gradlew :provider:gdrive:test` (골격: 요청 없이 `Uploaded("")`) → 3 tests, 3 failed (AssertionError) | 같은 명령 → BUILD SUCCESSFUL |
| AC-7 | 같은 명령 (AC-6 구현만, 재시도·분류 없음) → 15 tests, 11 failed (재시도 없음, `ConnectException`·`DriveAuthorizationException`·`SourceReadException`이 그대로 던져짐 등). `otherForbiddenIsNotRetried`는 AC-6 기본 동작으로 이미 통과 | `DriveCaller` 추가 후 → 15 tests, 0 failed |
| AC-8 | `./gradlew :app:testDebugUnitTest` (VM 메서드·SignIn 골격) → 9 tests, 7 failed (AssertionError) | 같은 명령 → BUILD SUCCESSFUL |
| AC-9 | 같은 명령 (PhotoPermissions 골격) → 19 tests, 9 failed (`notRequestedBeforeFirstPick`은 골격 기본값과 같아 처음부터 통과) | 같은 명령 → BUILD SUCCESSFUL |
| AC-10 | 같은 명령 (PhotoFormats·MediaStorePhotoLibrary·upload 골격) → 31 tests, 11 failed (NoSuchElementException, AssertionError) | 같은 명령 → 1 failed (진행률 수집 테스트가 StateFlow 합치기로 `Uploading(1,3)`을 놓침 — 테스트가 상태를 동기로 관찰하도록 고침, 구현 변경 없음) → 31 tests, 0 failed |

## 변경된 파일

| 플랫폼 | 파일 경로 | 변경 유형 | 관련 AC |
|---|---|---|---|
| contracts | `contracts/schemas/asset.schema.json` | 수정 (v2) | AC-1 |
| contracts | `contracts/schemas/drive-relay-file.schema.json` | 신규 | AC-1 |
| contracts | `contracts/fixtures/asset/{jpeg-image,heic-image,mp4-video}.json` | 수정 (schemaVersion 2) | AC-1 |
| contracts | `contracts/fixtures/asset/webp-image.json` | 신규 | AC-1 |
| contracts | `contracts/fixtures/drive-relay-file/{jpeg-image,webp-image}.json` | 신규 | AC-1 |
| backend | `backend/functions/src/contracts/asset.ts` | 수정 | AC-2 |
| backend | `backend/functions/test/contracts/asset.contract.test.ts` | 수정 | AC-2 |
| ios | `ios/PicGatherKit/Sources/PicGatherCore/Asset.swift` | 수정 (`currentSchemaVersion = 2`, `.webp`) | AC-3 |
| ios | `ios/PicGatherKit/Tests/PicGatherCoreTests/AssetContractTests.swift` | 수정 | AC-3 |
| android | `android/settings.gradle.kts`, `android/build.gradle.kts` | 수정 (`:core:media`, `:provider:gdrive` 등록, `unitTest`에 추가) | AC-5, AC-6 |
| android | `android/gradle/libs.versions.toml` | 수정 (승인된 의존성만) | AC-6, AC-8, AC-10 |
| android | `android/core/model/src/main/kotlin/app/picgather/core/model/Asset.kt` | 수정 (v2, `IMAGE_WEBP`, `Asset.SCHEMA_VERSION` 공개) | AC-4 |
| android | `android/core/model/src/main/kotlin/app/picgather/core/model/DriveRelayFile.kt` | 신규 | AC-4 |
| android | `android/core/model/src/test/kotlin/app/picgather/core/model/AssetContractTest.kt` | 수정 | AC-4 |
| android | `android/core/model/src/test/kotlin/app/picgather/core/model/DriveRelayFileContractTest.kt` | 신규 | AC-4 |
| android | `android/core/media/build.gradle.kts` | 신규 모듈 | AC-5 |
| android | `android/core/media/src/main/kotlin/app/picgather/core/media/{PhotoContent,AssetReader,CapturedAtResolver,DeviceIdStore}.kt` | 신규 | AC-5 |
| android | `android/core/media/src/test/kotlin/app/picgather/core/media/{AssetReaderTest,CapturedAtResolverTest,DeviceIdStoreTest,FakePhotoContent,SyntheticJpeg}.kt` | 신규 | AC-5 |
| android | `android/provider/gdrive/build.gradle.kts` | 신규 모듈 (순수 Kotlin JVM) | AC-6 |
| android | `android/provider/gdrive/src/main/kotlin/app/picgather/provider/gdrive/{AccessTokenSource,RelayUploadResult,DriveRelayUploader,DriveHttp,ContentRequestBody}.kt` | 신규 | AC-6 |
| android | `android/provider/gdrive/src/main/kotlin/app/picgather/provider/gdrive/DriveCaller.kt` | 신규 | AC-7 |
| android | `android/provider/gdrive/src/test/kotlin/app/picgather/provider/gdrive/{DriveTestSupport,DriveRelayUploaderTest,DriveRelayUploaderFailureTest}.kt` | 신규 | AC-6, AC-7 |
| android | `android/app/build.gradle.kts` | 수정 (의존성, `buildConfig`, `GOOGLE_SERVER_CLIENT_ID`) | AC-8 |
| android | `android/app/src/main/kotlin/app/picgather/auth/{AuthModels,CredentialManagerSignIn,PlayServicesDriveAuthorization}.kt` | 신규 | AC-8 |
| android | `android/app/src/main/kotlin/app/picgather/photos/{PhotoPermissions}.kt` | 신규 | AC-9 |
| android | `android/app/src/main/kotlin/app/picgather/photos/{PhotoLibrary,PhotoFormats,MediaStorePhotoLibrary}.kt` | 신규 | AC-10 |
| android | `android/app/src/main/kotlin/app/picgather/upload/{UploadViewModel,UploadState,RelayUpload}.kt` | 신규 | AC-8~10 |
| android | `android/app/src/main/kotlin/app/picgather/ui/{UploadRoute,UploadScreen,UploadActions,UploadStatus,PhotoSection}.kt` | 신규 | AC-8~10 |
| android | `android/app/src/main/kotlin/app/picgather/{AppDependencies,PicGatherApplication}.kt` | 신규 (수동 주입) | AC-8~10 |
| android | `android/app/src/main/kotlin/app/picgather/MainActivity.kt` | 수정 (자리표시 화면 → 업로드 화면, 사진 권한 런처) | AC-9, AC-10 |
| android | `android/app/src/main/AndroidManifest.xml` | 수정 (권한, Application) | AC-9, AC-10 |
| android | `android/app/src/main/res/values/strings.xml` | 수정 (`home_placeholder` 삭제, 화면 문구 추가) | AC-8~10 |
| android | `android/app/src/test/kotlin/app/picgather/upload/{UploadTestFakes,MainDispatcherRule,UploadViewModelAuthTest,UploadViewModelPhotoAccessTest,UploadViewModelUploadTest}.kt` | 신규 | AC-8~10 |
| android | `android/app/src/test/kotlin/app/picgather/auth/CredentialManagerSignInTest.kt` | 신규 | AC-8 |
| android | `android/app/src/test/kotlin/app/picgather/photos/{PhotoPermissionsTest,PhotoFormatsTest,MediaStorePhotoLibraryTest}.kt` | 신규 | AC-9, AC-10 |

추가한 의존성 (모두 refined-prd "승인된 신규 의존성"): okhttp 5.5.1, mockwebserver3 5.5.1 (테스트), credentials·credentials-play-services-auth 1.6.0, googleid 1.2.1, play-services-auth 22.0.0, lifecycle-viewmodel-compose 2.11.1 (2.11.x 최신 정식판, 2026-12-12 Google Maven 확인). 이미 카탈로그에 있던 junit, robolectric, kotlinx-coroutines-test, kotlinx-serialization-json은 모듈 의존성만 추가했다. 빌드 플러그인은 추가하지 않았다.

## 계약 fixture 테스트 (계약이 있을 때)

| 플랫폼 | 테스트 파일 | fixture | 결과 |
|---|---|---|---|
| contracts | `npm run validate` | asset ×4, drive-relay-file ×2, device ×2 | PASS (8/8) |
| backend | `test/contracts/asset.contract.test.ts` | asset ×4 (왕복) | PASS |
| ios | `AssetContractTests.swift` | asset ×4 (왕복) | PASS |
| android | `AssetContractTest.kt` | asset ×4 (왕복) | PASS |
| android | `DriveRelayFileContractTest.kt` | drive-relay-file ×2 (JSON 왕복 + Asset 경유 왕복) | PASS |
| android | `DriveRelayUploaderTest.kt` | drive-relay-file/jpeg-image.json (업로드 요청의 name·mimeType·appProperties와 비교) | PASS |

iOS는 drive-relay-file 모델이 아직 없다 (M3에서 읽는 쪽 구현, OOS-6). 이번 AC-3 범위는 Asset v2뿐이다.

## 디자인 시스템 준수 내역

### 재사용한 컴포넌트·토큰
| 플랫폼 | 자산 | 사용 위치 |
|---|---|---|
| android | `PicGatherTheme` | `MainActivity` |
| android | `PgTheme.spacing` (sm, md, xl) | `UploadScreen`, `PhotoSection` (간격, 썸네일 크기 `xl * 2`) |
| android | `MaterialTheme.colorScheme.error`, `MaterialTheme.typography` | `ErrorText`, 계정 표시 |
| android | M3 `Scaffold`, `Button`, `OutlinedButton`, `Text`, `CircularProgressIndicator`, `LinearProgressIndicator`, `LazyColumn` | 화면 전반 |

### 새로 만든 컴포넌트·토큰
| 플랫폼 | 이름 | 정당화 사유 | 위치 |
|---|---|---|---|
| android | (없음) — `ErrorText`는 화면 내부 `internal` 헬퍼 (색·타이포는 테마 토큰만 사용) | 디자인 시스템 컴포넌트로 올리지 않음 | `app/.../ui/UploadScreen.kt` |

색상·dp 하드코딩 없음. 썸네일 크기는 새 토큰 대신 `PgTheme.spacing.xl * 2`를 썼다 (아래 공통화 후보 참고).

## 공통 코드 재사용 내역

| 자산 | 경로 | 사용처 |
|---|---|---|
| `Asset`, `MimeType`, `MediaType` | `core/model/Asset.kt` | `AssetReader`, `DriveRelayFile`, `DriveRelayUploader`, `PhotoFormats` |
| `ContractJson` | `core/model/ContractJson.kt` | `DriveRelayFile` (enum 문자열 변환) |
| `Rfc3339` (Asset init 경유) | `core/model/Rfc3339.kt` | `AssetReader` 결과 검증 |
| `ContractFixtures.load` | `core/testing` | `DriveRelayFileContractTest`, `provider/gdrive` 테스트 (`contracts.dir` 프로퍼티 추가) |
| `PicGatherTheme`, `PgTheme.spacing` | `core/designsystem` | 화면 |
| `DriveRelayFile.from` / `MimeType.value` | `core/model/DriveRelayFile.kt` | `DriveRelayUploader`, `PhotoFormats` |

## Search-Before-Create 기록

(공개 타입·함수와 검증 단위. private 헬퍼는 제외. 검색 도구: `grep -rn` (android/ios/backend/contracts), codebase-summary 인벤토리. `migration_source` 없음)

| 작성 대상 | 카테고리 | 검색 키워드 / 도구 | 검색 범위 | 결과 | 결정 | 위치 |
|---|---|---|---|---|---|---|
| `drive-relay-file.schema.json` | 계약 | `appProperties`, `relay`, `PicGather` 폴더 | contracts, android, ios, backend | 없음 (codebase-summary: 정의된 스키마 없음) | 신규 계약 | `contracts/schemas` |
| `Asset.SCHEMA_VERSION` (공개 상수) | 계약 모델 | `SCHEMA_VERSION`, `schemaVersion` | android core/model, ios `Asset.swift`, backend `asset.ts` | android private const, ios 리터럴, backend 리터럴 | android 상수 공개, ios `currentSchemaVersion`, backend `SCHEMA_VERSION` const로 각각 정리 | 각 플랫폼 Asset |
| `DriveRelayFile` | 계약 모델 | `Relay`, `appProperties`, `fileExtension` | android, ios, backend, contracts | 없음 | 신규. 계약 단일 출처는 스키마 | `core/model` |
| `MimeType.value`, `MimeType.fileExtension` | 계약 모델 | `SerialName`, `mimeType.*string`, `extension` | android 전체 | 없음 (SerialName 애노테이션만) | 신규 확장 프로퍼티 | `core/model/DriveRelayFile.kt` |
| `PhotoContent` | 미디어 | `InputStream`, `PhotoSource`, `openInputStream` | android 전체 | 없음 | 신규 인터페이스 | `core/media` |
| `AssetReader`, `AssetReadResult` | 미디어(해시·EXIF) | `MessageDigest`, `sha256`, `ExifInterface` | android, ios(`PicGatherCore`), backend | android 없음, ios·backend는 sha256 형식 검사만 | 신규 | `core/media` |
| `CapturedAtResolver` (internal 검증 단위) | 검증(date-time) | `DateTimeOriginal`, `OffsetDateTime`, `Rfc3339` | android, ios, backend | `Rfc3339.isDateTime`(검사만, 생성 없음) | 신규 생성기, 결과 검증은 Asset init(Rfc3339) 재사용 | `core/media` |
| `DeviceIdStore` | 저장 | `deviceId`, `SharedPreferences`, `DEVICE_ID` | android, ios, backend(`device.ts`), contracts(device 스키마) | 패턴 정규식만 존재 (Asset.kt private, device.ts) | 신규. 패턴은 테스트로 확인 (SHARED-CANDIDATE 기존 주석 유지) | `core/media` |
| `AccessTokenSource`, `DriveAuthorizationException`, `Sleeper` | Drive 중계 | `token`, `Authorization`, `sleep` | android 전체 | 없음 | 신규 | `provider/gdrive` |
| `DriveRelayUploader`, `DriveEndpoints` | Drive 중계 | `googleapis`, `drive/v3`, `OkHttp` | android, ios, backend | 없음 | 신규 (다중 클라우드 추상화 없음, ADR-0008) | `provider/gdrive` |
| `RelayUploadResult`, `UploadFailure` | 오류 표현 | `sealed interface.*Result`, `Failure` | android 전체 | 없음 (codebase-summary: 결과 타입 관례 없음) | 신규 sealed 결과 | `provider/gdrive` |
| `DriveCaller` (internal 재시도 정책) | 인프라(오류·재시도) | `retry`, `backoff` | android, backend | 없음 | 신규 | `provider/gdrive` |
| `ContentRequestBody`, `SourceReadException` | 인프라(HTTP 본문) | `RequestBody`, `progress` | android | 없음 | 신규 | `provider/gdrive` |
| `SignInResult`, `DriveAuthorization`, `DriveAuthorizationGateway`, `AccountState`, `AuthError` | 인증 | `SignIn`, `Authorization`, `Credential` | android, ios | 없음 | 신규. 위치는 app (refined-prd 모듈 결정) | `app/auth` |
| `CredentialManagerSignIn`, `PlayServicesDriveAuthorization`, `DRIVE_FILE_SCOPE` | 인증 | `drive.file`, `CredentialManager`, `AuthorizationClient` | android, docs/providers | 범위 문자열은 문서에만 | 신규 | `app/auth` |
| `PhotoAccess`, `PhotoPermissions` | 권한 | `READ_MEDIA`, `permission` | android | 없음 (매니페스트에 권한 없음) | 신규 | `app/photos` |
| `PhotoItem`, `PhotoLibrary`, `MediaStorePhotoLibrary` | 미디어 조회 | `MediaStore`, `ContentResolver` | android | 없음 | 신규. MediaStore 조회는 AC 문맥상 화면용이라 app에 둠 (판단 기록 3) | `app/photos` |
| `PhotoFormats` | 검증(MIME) | `image/`, `MimeType` | android core/model, ios, backend | Asset enum만 | enum + `MimeType.value` 재사용, 사진 형식 필터만 신규 | `app/photos` |
| `RelayUpload`, `UploadViewModel`, `UploadUiState`, `UploadState`, `UploadError` | 화면 상태 | `ViewModel`, `UiState` | android | 없음 | 신규 | `app/upload` |
| `UploadRoute`, `UploadScreen`, `UploadActions`, `UploadStatus`, `PhotoSection` | UI | `Composable`, `Pg` | android, core/designsystem | 디자인 시스템 컴포넌트 없음 (토큰만) | M3 기본 + 토큰 | `app/ui` |
| `AppDependencies`, `PicGatherApplication` | DI | `Application`, `Factory` | android | 없음 | 수동 주입 (OOS-8) | `app` |

## 공통화 후보 제안

| 항목 | 후보 사유 | 현재 위치 | 제안 위치 | 우선순위 |
|---|---|---|---|---|
| drive-relay-file 모델 (iOS) | cross-boundary: iOS M3가 같은 계약을 읽어야 함 | android `core/model/DriveRelayFile.kt`만 | iOS `PicGatherCore` (M3 workitem에서 fixture 왕복 테스트와 함께) | 높음 |
| MIME ↔ 확장자 표 | 외부 계약: 스키마 description에 표로 적었고 Android 코드에 같은 표가 있음 | `contracts/schemas/drive-relay-file.schema.json` description, `DriveRelayFile.kt` `fileExtension` | iOS 구현 시 같은 fixture로 검증 | 중간 |
| 기기 ID 패턴 | rule-of-three: Asset.kt, device 스키마, DeviceIdStore 생성 규칙 | android Asset.kt(private), backend device.ts | 기존 SHARED-CANDIDATE 주석 그대로 (OOS-2 범위) | 낮음 |
| 썸네일 크기 토큰 | 디자인 토큰 후보: 지금은 `spacing.xl * 2`로 계산 | `app/ui/PhotoSection.kt` | `core/designsystem`에 크기 토큰 추가 검토 | 낮음 |
| `MainDispatcherRule`, app 테스트 Fake | 테스트 지원: 다음 화면이 생기면 재사용 | `app/src/test` | Android 테스트 지원 모듈 (core/testing은 순수 JVM) | 낮음 |

300줄을 넘는 파일은 없다 (가장 큰 소스는 `UploadViewModel.kt` 168줄, `DriveRelayUploader.kt` 163줄).

## 판단 기록 (자율 실행 중 보수적으로 결정한 것)

1. **drive-relay-file 계약 형태**: fixture는 Drive 파일 리소스 형태(`folderName`, `name`, `mimeType`, `appProperties`). 버전은 `appProperties.schemaVersion = "1"`로 중계 계약 자체의 버전을 둔다 (Drive에 실제로 저장되는 곳이 appProperties라서). Asset v2와는 별개 번호. 124바이트 제한은 JSON Schema로 직접 표현할 수 없어 값을 ASCII 패턴·`maxLength`로 묶어 보장하고, Android는 init에서 바이트 수를 검사한다. 이름의 sha256·확장자가 appProperties와 같아야 한다는 규칙은 스키마로 표현할 수 없어 description과 플랫폼 검사로 둔다.
2. **EXIF 읽기 I/O 오류**: 촬영 시각 fallback(②)으로 넘기지 않고 `ReadFailed`로 실패시킨다 (실패를 성공으로 바꾸지 않음). 값이 비었거나 형식이 틀린 EXIF(`0000:00:00 00:00:00`, 공백)만 "없음"으로 보고 DATE_TAKEN으로 넘어간다. 형식이 틀린 `OffsetTimeOriginal`은 기기 시간대로 대체.
3. **MediaStore 조회 위치**: refined-prd 모듈 표는 `core/media`에 "MediaStore 조회"를 두라고 했지만 AC-10은 화면 목록 조회와 권한 상태에 강하게 묶여 있다. 원본 바이트 읽기 경계(`PhotoContent`)·해시·EXIF는 `core/media`에, 목록 조회(`MediaStorePhotoLibrary`)는 `app/photos`에 두었다. M1.5 자동 감지에서 재사용하게 되면 `core/media`로 옮기는 것을 제안한다.
4. **네트워크 오류 재시도 없음**: AC-7은 네트워크 오류를 "네트워크 오류"로 표시하라고만 해서 IOException은 재시도하지 않는다. 재시도는 429·5xx·403 rate limit만, 1s→2s→4s (지터 없음), 최대 3번.
5. **401 재인가 범위**: 업로드 1회(폴더 조회~데이터 전송 전체)에서 한 번만. 두 번째 401은 `Unauthorized`. 토큰을 받을 수 없으면(재동의 필요) 요청 없이 `Unauthorized`.
6. **재개(resumable)**: 데이터 PUT이 재시도 대상 오류로 끝나면 `Content-Range: bytes */N`로 받은 위치를 묻고 그다음 바이트부터 보낸다. 세션 만료(404)는 새 세션을 열지 않고 실패(`DriveError(404)`)로 둔다. 프로세스 종료 후 이어 올리기는 범위 밖 (M1.5 큐).
7. **중계 폴더가 여러 개일 때**: `createdTime` 순으로 가장 오래된 폴더를 쓴다. 위치는 Drive 어디든 (`drive.file`이라 앱이 만든 것만 보임). 동시 생성 경합은 다루지 않는다.
8. **계정 이메일과 로그인 유지**: 이메일은 메모리(ViewModel)에만 두고 저장하지 않는다. 앱을 다시 시작하면 로그인 버튼부터 다시 보인다 (토큰은 Play services 캐시, 개인정보 최소화. 로그아웃·계정 전환은 OOS-9).
9. **영구 거부 판단**: 요청 전에는 rationale이 항상 false라 "이번 실행에서 요청했는지"를 Activity가 기억(회전 시 저장)하고, 요청 전에는 `NotRequested`로 본다. 앱을 다시 시작하면 첫 요청 결과로 영구 거부를 판단한다.
10. **위치 권한 없음**: 업로드 전에 차단(`LocationPermissionMissing`)하고, 그래도 플랫폼이 원본 요청을 거부하면(`UnsupportedOperationException`) `SecurityException`으로 바꿔 `ReadFailed`로 표시한다. 위치 없는 바이트로 대신 올리지 않는다.
11. **업로드 중 재요청**: 진행 중(`Preparing`/`Uploading`)에는 다른 사진 탭을 무시한다.
12. **썸네일**: 새 이미지 라이브러리 없이 `ContentResolver.loadThumbnail`(API 29+). 실패하면 "미리보기 없음"을 보이고 항목은 그대로 고를 수 있다.
13. **Compose UI 자동 테스트**: `ui-test-junit4`는 승인 목록에 없어 추가하지 않았다. 화면 상태는 ViewModel 테스트로, 화면 구성은 Robolectric `MainActivityTest` 스모크(실행·크래시 없음)로만 검증한다. 버튼·문구 표시는 수동 QA (OOS-10).
14. **lifecycle-viewmodel-compose 버전**: 2.11.1 (2.11.x 최신 정식판)을 별도 버전 키로 추가. 기존 `lifecycle` 2.11.0 키는 건드리지 않았다 (lifecycle 아티팩트 간 Gradle 제약으로 2.11.1로 맞춰짐).
15. **서버 클라이언트 ID 설정**: `local.properties`(커밋 안 됨) `picgather.googleServerClientId` 또는 Gradle 속성 `-Ppicgather.googleServerClientId=...` → `BuildConfig.GOOGLE_SERVER_CLIENT_ID`. 비어 있으면 Credential Manager를 부르지 않고 "로그인 설정이 없습니다"를 표시한다 (테스트 있음).
16. **gate 오탐 회피**: 원본 건너뛰기에 `InputStream.skip(`을 쓰면 `skip_patterns`(`.skip(`)에 걸리므로 읽고 버리는 방식으로 바꿨다. 코드에 `refresh_token`·`client_secret` 문자열은 없다.
17. **`strings.xml`의 `home_placeholder`**: 자리표시 화면이 업로드 화면으로 바뀌어 쓰지 않게 되어 삭제했다.

### 범위 밖에서 발견한 것 (기록만)
- lint 경고 18개(오류 0): `NewerVersionAvailable`·`GradleDependency`·`AndroidGradlePluginVersion`(버전), `OldTargetApi`(targetSdk 36 < compile 37), `MissingApplicationIcon`, `DataExtractionRules`, `InlinedApi` ×3(API별 권한 상수 — 코드에서 SDK로 분기함). 이번 AC와 무관하거나 의도된 것.
- `docs/providers/google-drive.md`·`android/README.md`의 테스트·의존성 설명 갱신은 stage 10 후속 제안 그대로 남아 있다 (이번 stage에서 문서는 고치지 않음).

## Blocked AC

| AC ID | 사유 | 시도 횟수 |
|---|---|---|
| (없음) | | |

## 실행 증거

| 플랫폼 | 명령어 | Exit Code | 요약 |
|---|---|---|---|
| contracts | `npm run validate` (`contracts/`) | 0 | 8 fixture(s) checked, 0 failure(s) |
| backend | `npm run lint && npm run typecheck && npm test && npm run build && npm run test:emulator` (`backend/functions`) | 0 | vitest 3 files 35 passed, emulator 1 file 13 passed |
| ios | `./scripts/check.sh` (`ios/`) | 0 | swiftlint 통과, PicGatherKit 12 tests 통과, 앱 시뮬레이터(iPhone 18 Pro) test 실행·통과. "APP TESTS WERE NOT RUN" 경고 없음 |
| android | `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug --rerun-tasks` (JDK 21 JBR) | 0 | app 31, core:media 13, core:model 21, provider:gdrive 15 tests — failures 0, skipped 0. lint 오류 0 (경고 18) |
| 전체 | `grep -rnE "AIza\|-----BEGIN\|client_secret\|refresh_token\|\.skip\(\|\.only\(\|@Ignore\|@Disabled\|XCTSkip"` (변경 범위) | 1 (일치 없음) | 비밀값·skip 패턴 없음. `secret_patterns.file_names`에 맞는 새 파일 없음 |
