# 구현 리포트 — android-media-watch-queue

> 생성: stage 30 (2026-12-20) · 소비: stage 40
> 대상: android (`android/app`, 패키지 `app.picgather.sync`). 계약 변경 없음. 실제 Google/Drive 호출 없음 (Fake·가짜 MediaStore provider·테스트용 WorkManager).
> 진행 중 네트워크 오류(ENETUNREACH)로 한 번 끊겼다. 다시 시작할 때 `git status`와 테스트로 상태를 확인했다(AC-1 GREEN, AC-2 감지 핵심 GREEN). 그 지점부터 이어서 진행했다.

## AC 커버리지

테스트 파일 경로는 `android/app/src/test/kotlin/app/picgather/` 기준이다.

| AC ID | 플랫폼 | 테스트 파일 | 테스트명 | 결과 | 비고 |
|---|---|---|---|---|---|
| AC-1 | [Android-only] | `sync/AutoUploadControllerTest.kt` | enablingWithFullAccessStoresBaselineAndSchedulesDetection, api29BaselineSurvivesRestart, partialAccessIsRefused, missingLocationPermissionIsRefused, missingPhotoPermissionAsksForIt, disablingCancelsScheduledWorkAndPersists, requireChargingPersists, notificationPermissionIsRequestedOnlyOnAndroid13PlusWhenMissing | PASS | 재시작 유지는 새 `AutoUploadSettings` 인스턴스로 다시 읽어 확인. 권한 요청 UI(Activity 런처)는 Compose/Activity UI 테스트 도구가 없어 자동 검증하지 않음 → OOS-12 수동 QA |
| AC-1 | [Android-only] | `sync/AutoUploadViewModelTest.kt` | enablingTurnsOn, partialAccessShowsFullAccessRequired, disablingTurnsOff | PASS | 화면 상태 쪽 |
| AC-2 | [Android-only] | `sync/MediaStoreNewPhotosTest.kt` | api30BaselineIsCurrentGenerationAndVersion, api30QueriesItemsAddedAfterBaselineInOrder, pendingItemHoldsBaselineSoItIsSeenWhenFinished, versionChangeResetsBaselineAndSkipsItems, api29UsesDateAddedAndId, api29BaselineIsNewestRow | PASS | MediaStore는 `FakeMediaStoreProvider`(get_version/get_generation `call` 포함) |
| AC-2 | [Android-only] | `sync/PhotoDetectorTest.kt` | enqueuesSupportedNewPhotosAndAdvancesBaseline, baselineResetIsReported, disabledDoesNotScan | PASS | BackupFilter = M1 `PhotoFormats` |
| AC-2 | [Android-only] | `sync/WorkManagerAutoUploadSchedulerTest.kt` (`WorkManagerAutoUploadSchedulerTest`) | detectionUsesContentUriTriggerAndPeriodicCatchUp, schedulingTwiceKeepsExistingDetectionButRescheduleReplacesTrigger, samePhotoIsQueuedOnce, cancelAllCancelsDetectionAndUploads | PASS | work-testing `WorkManagerTestInitHelper` + `SynchronousExecutor`를 Robolectric에서 실행. 실제 트리거 발생은 OOS-12 |
| AC-2 | [Android-only] | `sync/DetectWorkerTest.kt` | triggerWorkDetectsAndRegistersNextTrigger, periodicWorkDetectsAndRestoresMissingTrigger, disabledDoesNotReschedule, revokedPhotoPermissionFailsButKeepsWatching | PASS | `TestListenableWorkerBuilder` + `SyncWorkerFactory` |
| AC-3 | [Android-only] | `sync/UploadWorkerTest.kt` | uploadsOriginalThroughM1PathAndRecordsSuccess, alreadyUploadedIsASuccessToo | PASS | M1 테스트 Fake(`FakePhotoLibrary`, `FakeReader`, `FakeUpload`) 재사용 |
| AC-3 | [Android-only] | `sync/WorkManagerAutoUploadSchedulerTest.kt` (`UploadConstraintsTest`) | uploadRequiresUnmeteredNetwork, chargingConditionAppliesToNewAndPendingUploads | PASS | |
| AC-3 | [Android-only] | `sync/MediaStoreFindTest.kt` | findsPhotoById, missingPhotoIsNull | PASS | 실행 시점 재조회 |
| AC-3 | [Android-only] | `sync/WorkerWiringTest.kt` | applicationProvidesWorkerFactoryForSyncWorkers | PASS | `PicGatherApplication` = `Configuration.Provider` |
| AC-4 | [Android-only] | `sync/UploadFailureClassificationTest.kt` | transientFailures, permanentDriveFailures, unauthorizedNeedsSignIn, permanentSourceFailures | PASS | |
| AC-4 | [Android-only] | `sync/UploadWorkerRetryTest.kt` | transientFailureRetriesWithoutRecordingFailure, tenthRunStopsRetrying, permanentFailureIsRecordedWithReason, deletedPhotoIsRecordedWithoutName | PASS | 백오프 EXPONENTIAL 30초는 `WorkInfo`에 드러나지 않아 테스트로 보지 못한다(코드 `setBackoffCriteria`로만 확인) |
| AC-5 | [Android-only] | `sync/ReauthPauseTest.kt` | unauthorizedParksPhotoMarksReauthAndNotifies, remainingUploadsDoNotRunWhileReauthRequired, signingInAgainResumesParkedPhotos, signingInWithoutPauseChangesNothing | PASS | |
| AC-5 | [Android-only] | `sync/AndroidReauthNotifierTest.kt` | postsNotificationWhenPermitted, staysSilentWithoutPermission | PASS | Robolectric `ShadowNotificationManager` |
| AC-5 | [Android-only] | `upload/UploadViewModelReauthTest.kt` | driveGrantNotifiesAutoUpload, failedAuthorizationDoesNot | PASS | M1 ViewModel 훅 |
| AC-6 | [Android-only] | `sync/AutoUploadViewModelTest.kt` | offInitially, accessReducedToPartialWhileOnShowsFullAccessRequired, reauthRequiredIsShown, queueAndHistoryCounts, retryReschedulesFailedPhoto, chargingSwitch | PASS | Compose 화면(`AutoUploadSection`) 자체는 UI 테스트 도구(ui-test-junit4 미승인)가 없어 `MainActivityTest` 스모크(화면 구성 시 크래시 없음)만 있다 — M1과 같은 수준 |

### RED → GREEN 기록

(RED는 컴파일 실패가 아니라 동작 이유의 실패. 각 RED는 검증 없는 골격으로 컴파일한 뒤 확인했다.)
명령: `./gradlew :app:testDebugUnitTest --tests 'app.picgather.sync.*'` (`android/`, JAVA_HOME = Android Studio JBR), 실패 메시지는 `build/test-results` XML에서 확인.

| AC | RED 증거 (명령 → 실패 내용) | GREEN 증거 (명령 → 통과 내용) |
|---|---|---|
| AC-1 | 8개 중 7개 실패: `expected:<Enabled> but was:<FullAccessRequired>`, `expected:<DateAdded(key=1766000000, lastId=912)> but was:<null>`, `expected:<LocationRequired> but was:<FullAccessRequired>`, `expected:<1> but was:<0>`(취소 호출) 등. `partialAccessIsRefused`는 골격 반환값이 우연히 맞아 통과 | 같은 명령 → 8/8 통과 |
| AC-2 (감지·필터) | `MediaStoreNewPhotosTest`·`PhotoDetectorTest`: `expected:<Generation(v7, 1234, MAX)> but was:<DateAdded(0, 0)>`, `List is empty`(조회 안 함), `expected:<[11, 13]> but was:<[]>`, `expected:<[Generation(v1, 40, MAX)]> but was:<[]>` 등 8건 | 같은 명령 → 통과. PNG 기대값은 M1 `PhotoFormats`에 맞춰 고침(판단 기록 2) |
| AC-2 (WorkManager 연결) | 25개 중 6개 실패: `getWorkInfosForUniqueWork` 결과 `List is empty`(트리거·주기 작업 없음), `expected:<1> but was:<0>`(업로드 1건, 재등록), DetectWorker `expected:<Success> but was:<Failure>` | 25/25 통과 |
| AC-3 | 32개 중 6개 실패: UploadWorker `expected:<Success> but was:<Failure>` ×2, `find` `expected:<IMG_42.jpg> but was:<null>`, 충전 조건 `AssertionError`, `pendingRescheduled expected:<1> but was:<0>`, `PicGatherApplication cannot be cast to Configuration$Provider` | 앱 전체 `:app:testDebugUnitTest` 통과 (M1 테스트 포함) |
| AC-4 | 40개 중 7개 실패: `Network(...)` 일시로 분류 안 됨, `expected:<STORAGE_QUOTA_EXCEEDED> but was:<DRIVE_ERROR>`, `expected:<AuthRequired(...)>`, `expected:<Retry> but was:<Failure>`, 실패 기록 `List is empty` 등 | 앱 전체 통과 |
| AC-5 | 79개 중 5개 실패: 알림 `List is empty`, 재로그인 재개 `AssertionError`(reauthRequired 유지), 대기 작업 `expected:<Failure> but was:<Success>`(Drive 호출함), ViewModel 훅 `expected:<1> but was:<0>` | 1차 GREEN 뒤 2건이 `Result.failure()` 출력 데이터(`paused_for_authorization`) 차이로 실패 → 의도한 결과라 테스트 기대값을 고침 → 79/79 통과 |
| AC-6 | `AutoUploadViewModelTest` 9개 중 8개 실패: `expected:<FULL_ACCESS_REQUIRED> but was:<OFF>`, `expected:<REAUTH_REQUIRED> but was:<OFF>`, `expected:<3> but was:<0>`(대기 수), `expected:<[3]> but was:<[]>`(다시 시도), `expected:<Enabled> but was:<null>` | 앱 전체 88/88 통과. 이어서 화면·Activity 연결 후에도 통과 |

## 변경된 파일

경로는 `android/` 기준이다.

| 플랫폼 | 파일 경로 | 변경 유형 | 관련 AC |
|---|---|---|---|
| android | `gradle/libs.versions.toml` | 수정 (work 2.12.0, work-runtime·work-testing) | 전체 |
| android | `app/build.gradle.kts` | 수정 (implementation work-runtime, testImplementation work-testing) | 전체 |
| android | `app/src/main/AndroidManifest.xml` | 수정: `POST_NOTIFICATIONS` 선언, `androidx.startup`의 `WorkManagerInitializer` 제거 | AC-1, AC-3, AC-5 |
| android | `app/src/main/kotlin/app/picgather/PicGatherApplication.kt` | 수정: `Configuration.Provider` 구현 | AC-3 |
| android | `app/src/main/kotlin/app/picgather/AppDependencies.kt` | 수정: 자동 업로드 의존성(설정, 감지, 예약, 기록, 업로드 작업, 알림), `workerFactory`, `autoUploadViewModelFactory`. M1 `readAsset`을 공유 변수로 뺌 | AC-1~6 |
| android | `app/src/main/kotlin/app/picgather/MainActivity.kt` | 수정: 자동 업로드 켜기 흐름(사진 권한 → 켜기 → 알림 권한), onResume에 현재 사진 권한 전달 | AC-1, AC-6 |
| android | `app/src/main/kotlin/app/picgather/upload/UploadViewModel.kt` | 수정: `onDriveAuthorized` 매개변수(기본값 `{}`)를 Drive 권한을 받으면 IO에서 호출 | AC-5 |
| android | `app/src/main/kotlin/app/picgather/ui/UploadScreen.kt` | 수정: `autoUpload` 슬롯(M1 내용 아래), 사진 목록을 `Box(Modifier.weight(1f))`로 감쌈 | AC-6 |
| android | `app/src/main/kotlin/app/picgather/ui/UploadRoute.kt` | 수정: 자동 업로드 ViewModel·동작 전달 | AC-6 |
| android | `app/src/main/res/values/strings.xml` | 수정: 자동 업로드 문구 18개 | AC-5, AC-6 |
| android | `app/src/main/kotlin/app/picgather/sync/MediaBaseline.kt` | 추가 | AC-1, AC-2 |
| android | `.../sync/AutoUploadSettings.kt` | 추가 (`AutoUploadSettingsStore` + SharedPreferences 구현) | AC-1, AC-5 |
| android | `.../sync/AutoUploadController.kt` | 추가 (`EnableResult`, 켜기·끄기·충전 조건·재로그인 재개·다시 시도) | AC-1, AC-5, AC-6 |
| android | `.../sync/AutoUploadPermissions.kt` | 추가 | AC-1 |
| android | `.../sync/NewPhotoSource.kt`, `MediaStoreNewPhotos.kt` | 추가 | AC-2, AC-3 |
| android | `.../sync/BackupFilter.kt`, `PhotoDetector.kt` | 추가 | AC-2 |
| android | `.../sync/AutoUploadScheduler.kt`, `WorkManagerAutoUploadScheduler.kt` | 추가 | AC-2, AC-3, AC-6 |
| android | `.../sync/DetectWorker.kt` | 추가 | AC-2 |
| android | `.../sync/UploadWorker.kt`, `AutoUploadTask.kt` | 추가 | AC-3, AC-4, AC-5 |
| android | `.../sync/UploadHistory.kt` | 추가 (`FailureReason`, 성공·실패·멈춘 사진 기록) | AC-3~6 |
| android | `.../sync/ReauthNotifier.kt` | 추가 | AC-5 |
| android | `.../sync/SyncGraph.kt`, `SyncWorkerFactory.kt` | 추가 | AC-3 |
| android | `.../sync/AutoUploadViewModel.kt` | 추가 | AC-6 |
| android | `app/src/main/kotlin/app/picgather/ui/AutoUploadSection.kt` | 추가 | AC-1, AC-6 |
| android | `app/src/test/kotlin/app/picgather/sync/*.kt` (14개) | 추가 | AC-1~6 |
| android | `app/src/test/kotlin/app/picgather/upload/UploadViewModelReauthTest.kt` | 추가 | AC-5 |

### M1 코드 수정 사유 (최소 수정)

- `PicGatherApplication`, 매니페스트 provider 항목: 워커가 `AppDependencies`의 업로더·토큰을 받으려면 WorkManager 수동 초기화가 필요하다 (refined-prd AC-3, 권한·플랫폼 제약 표).
- `AppDependencies`: 수동 DI 한 곳이라 새 의존성을 여기서 만든다. M1 객체(`PlayServicesDriveAuthorization`, `DriveRelayUploader`, `AssetReader`, `MediaStorePhotoLibrary::content`)는 바꾸지 않고 재사용한다.
- `UploadViewModel`: AC-5 "다시 로그인하면 자동 재개"를 알 수 있는 곳이 M1 로그인 흐름뿐이다. 기본값 있는 매개변수 하나만 추가해 M1 테스트는 그대로 컴파일·통과한다.
- `UploadScreen`/`UploadRoute`: AC-6 "M1 업로드 화면 아래" 영역을 붙인다. `LazyColumn` 사진 목록이 남은 높이를 다 차지해 아래 영역이 화면 밖으로 밀려나지 않도록 `weight(1f)` 상자로 감쌌다. 레이아웃 외 동작은 바꾸지 않았다.
- `MainActivity`: Activity 권한 런처가 여기 있다(M1 패턴). 사진 권한 요청은 M1 `requestPhotoPermissions`를 그대로 쓴다.
- M1 `photos/`, `auth/`, `provider/gdrive`, `core/media` 파일은 고치지 않았다.

## 계약 fixture 테스트 (계약이 있을 때)

해당 없음. 계약 변경이 없다 (큐·설정·기록은 기기 안에서만 쓰는 데이터 — refined-prd "계약 변경: 없음"). Drive 중계 파일은 M1 업로더가 기존 `drive-relay-file` 계약 그대로 만든다(M1 `DriveRelayUploaderTest` 왕복 테스트 유지, 이번 verify에서 통과).

## 디자인 시스템 준수 내역

### 재사용한 컴포넌트·토큰
| 플랫폼 | 자산 | 사용 위치 |
|---|---|---|
| android | `PgTheme.spacing.xs/sm` | `AutoUploadSection.kt` (영역·행 간격) |
| android | `MaterialTheme.typography.titleSmall`, `colorScheme.error`(M1 `ErrorText` 경유) | `AutoUploadSection.kt` |
| android | M3 기본 `Switch`, `OutlinedButton`, `Text`, `HorizontalDivider` | `AutoUploadSection.kt` |
| android | M1 `ErrorText`, 문구 `photo_location_missing`, `photo_permission_denied`, `request_again`, `open_settings`, `upload_error_quota`, `upload_error_no_capture_time` | `AutoUploadSection.kt` |

### 새로 만든 컴포넌트·토큰
| 플랫폼 | 이름 | 정당화 사유 | 위치 |
|---|---|---|---|
| android | (없음) | 새 토큰·공용 컴포넌트를 만들지 않았다. `AutoUploadSection` 안의 `SwitchRow`, `FailureList`는 화면 전용 private Composable이다. 색상·dp 하드코딩 없음. 알림 아이콘은 앱 아이콘이 없어(M1 `MissingApplicationIcon` 경고) 플랫폼 `android.R.drawable.stat_notify_error`를 쓴다 | `ui/AutoUploadSection.kt`, `sync/ReauthNotifier.kt` |

## 공통 코드 재사용 내역

| 자산 | 경로 | 사용처 |
|---|---|---|
| `PhotoAccess`, M1 권한 흐름(`PhotoPermissions`, `requestPhotoPermissions`) | `app/.../photos/PhotoPermissions.kt`, `MainActivity.kt` | `AutoUploadController.enable`, `MainActivity.onAutoUploadToggle` |
| `PhotoFormats.contractMimeType` | `app/.../photos/PhotoFormats.kt` | `BackupFilter.SupportedFormats`, `AutoUploadTask` |
| `PhotoItem` | `app/.../photos/PhotoLibrary.kt` | `NewPhotoScan`, `AutoUploadTask` |
| `MediaStorePhotoLibrary.content` (setRequireOriginal, 위치 EXIF 포함 원본) | `app/.../photos/MediaStorePhotoLibrary.kt` | `AutoUploadTask.content` (AppDependencies) |
| `AssetReader.read` (SHA-256 스트리밍, 촬영 시각, 위치 제외) | `core/media/.../AssetReader.kt` | `AutoUploadTask.readAsset` |
| `RelayUpload` / `DriveRelayUploader.upload` (중복 확인, 재개 가능 업로드, 내부 3회 재시도) | `app/.../upload/RelayUpload.kt`, `provider/gdrive/.../DriveRelayUploader.kt` | `AutoUploadTask.relayUpload` |
| `RelayUploadResult`, `UploadFailure` | `provider/gdrive/.../RelayUploadResult.kt` | `AutoUploadTask.classify` |
| `PlayServicesDriveAuthorization`(`AccessTokenSource`) | `app/.../auth/PlayServicesDriveAuthorization.kt` | 업로더를 통해 워커 스레드에서 `token()` 호출 (변경 없음) |
| `DeviceIdStore`의 SharedPreferences + `commit` 확인 패턴 | `core/media/.../DeviceIdStore.kt` | `AutoUploadSettings`, `UploadHistory` |
| 테스트 Fake `FakePhotoLibrary`, `FakeReader`, `FakeUpload`, `testAsset`, `MainDispatcherRule` | `app/src/test/.../upload/` | `sync` 테스트 전반 |

## Search-Before-Create 기록

검색 도구: `grep -rIl`(android 전체 모듈 `src`, `ios/PicGatherKit/Sources`, `ios/PicGather`, `backend/functions/src`, `contracts/schemas`). ios·backend는 `syncjob|queue|retry|backoff|baseline`도 검색했다.

| 작성 대상 | 카테고리 | 검색 키워드 / 도구 | 검색 범위 | 결과 | 결정 | 위치 |
|---|---|---|---|---|---|---|
| `MediaBaseline` | 도메인 상태 | `Baseline`, `getGeneration\|GENERATION_ADDED` | android·ios·backend·contracts | 없음 | 새로 만듦. Android 기기 안에서만 쓰는 값이라 계약 대상 아님 | `app/.../sync` |
| `AutoUploadSettingsStore`/`AutoUploadSettings` | 설정 저장 | `AutoUpload`, `getSharedPreferences` | 동일 | `DeviceIdStore`(기기 ID만) | 패턴 재사용, 새 저장소 | `app/.../sync` |
| `AutoUploadController`, `EnableResult` | 동작·결과 타입 | `AutoUpload`, `Enable` | 동일 | 없음 (`PhotoAccess`가 입력으로 재사용됨) | 새로 만듦 | `app/.../sync` |
| `AutoUploadPermissions` | 권한 판정 | `POST_NOTIFICATIONS`, `Notification` | 동일 | 없음 (`PhotoPermissions`는 사진 권한만) | 새로 만듦 | `app/.../sync` |
| `NewPhotoSource`/`MediaStoreNewPhotos`/`NewPhotoScan` | 미디어 조회 | `NewPhoto`, `addedSince`, `GENERATION_ADDED`, `MediaStore` | 동일 | `MediaStorePhotoLibrary`(최신순 전체 목록, selection 없음) | 기준점 조회가 없어 새로 만듦. 행 읽기 형식(PhotoItem)은 같게 함 | `app/.../sync` (refined-prd: app 모듈 sync 패키지) |
| `BackupFilter` | 검증 | `BackupFilter` | 동일 | 없음 | 새로 만듦, 판정은 `PhotoFormats` 재사용 | `app/.../sync` |
| `PhotoDetector`, `DetectionResult` | 큐 적재 | `Detector`, `queue`, `UploadQueue` | 동일 | 없음 | 새로 만듦 | `app/.../sync` |
| `AutoUploadScheduler`/`WorkManagerAutoUploadScheduler` | 워커·큐 | `Scheduler`, `Worker\b\|WorkManager`, `syncJob` | 동일 | 없음 | 새로 만듦 | `app/.../sync` (location_of_truth `core/sync` 예정이지만 refined-prd가 app 패키지로 결정) |
| `DetectWorker`, `UploadWorker`, `SyncWorkerFactory`, `SyncGraph` | 워커·DI | `Worker`, `WorkerFactory`, `AppDependencies` | 동일 | `AppDependencies`(수동 DI) | 워커는 새로 만듦. DI는 `AppDependencies` 확장 | `app/.../sync`, `AppDependencies.kt` |
| `AutoUploadTask`, `UploadOutcome` | 업로드 경계·결과 | `RelayUpload`, `UploadState`, `retry\|Retry` | 동일 | `RelayUpload`, `RelayUploadResult`, `UploadFailure`, `UploadState`(화면용) | 업로드는 재사용. 큐 단계 분류(일시/영구/인가)는 없어 새 결과 타입 | `app/.../sync` |
| `FailureReason`, `FailureRecord`, `SuccessRecord`, `ParkedPhoto`, `UploadHistory` | 에러 코드·기록 | `FailureReason`, `failure reason`, `UploadError` | 동일 | M1 `UploadError`(화면 상태, 매핑 함수 internal) | `UploadError`는 권한·로그인 등 화면 전용 항목을 포함해 기록용으로 맞지 않음 → 새 enum. 문구는 M1 문자열 일부 재사용 | `app/.../sync` |
| `ReauthNotifier`/`AndroidReauthNotifier` | 알림 | `Notification`, `NotificationCompat` | 동일 | 없음 | 새로 만듦 (core-ktx `NotificationCompat`, 새 의존성 없음) | `app/.../sync` |
| `AutoUploadViewModel`, `AutoUploadUiState`, `AutoUploadStatus` | 화면 상태 | `ViewModel`, `UiState` | 동일 | `UploadViewModel`(수동 업로드) | 책임이 달라 별도 ViewModel. 팩토리 패턴은 M1과 같음 | `app/.../sync` |
| `AutoUploadSection`, `AutoUploadActions` | UI 컴포넌트 | `Section`, `Actions`, `Switch` | android designsystem·app/ui | `UploadActions`, `ErrorText`, `PhotoSection` | 같은 형식으로 새 섹션, `ErrorText` 재사용 | `app/.../ui` |
| 테스트 `FakeMediaStoreProvider` | 테스트 대역 | `FakeMediaProvider` | android test | `MediaStorePhotoLibraryTest.FakeMediaProvider`(중첩 클래스, GENERATION·IS_PENDING·`call` 없음) | 기존 것은 고정 행·컬럼만 지원해 확장 대신 새로 만듦 → 공통화 후보 | `app/src/test/.../sync` |
| `RATE_LIMIT_REASONS`(AutoUploadTask) | 에러 코드 상수 | `rateLimitExceeded` | android | `provider/gdrive/.../DriveCaller.kt` `RATE_LIMIT_REASONS`(internal) | internal이라 import 불가. 같은 값 복제 + `SHARED-CANDIDATE` 주석 | `app/.../sync/AutoUploadTask.kt` |

## 공통화 후보 제안

| 항목 | 후보 사유 | 현재 위치 | 제안 위치 | 우선순위 |
|---|---|---|---|---|
| Drive rate limit reason 집합 | (c) 인프라·에러 코드. 같은 값이 두 곳 (`SHARED-CANDIDATE` 주석) | `provider/gdrive/DriveCaller.kt`(internal), `app/.../sync/AutoUploadTask.kt` | `provider/gdrive`에서 공개 상수 또는 `UploadFailure.Http.isRateLimit()` | 중 |
| 테스트용 가짜 MediaStore provider | 테스트 대역 2개(`MediaStorePhotoLibraryTest.FakeMediaProvider`, `sync/FakeMediaStoreProvider`) | `app/src/test` | 하나로 합치기 (Android 대역이라 `core/testing`은 안 됨, 모듈 `src/test` 유지) | 낮음 |
| MediaStore 행 → `PhotoItem` 읽기 | 같은 컬럼 읽기가 두 곳 | `photos/MediaStorePhotoLibrary`, `sync/MediaStoreNewPhotos` | 가이드 4.3대로 `core/media`로 옮기며 합치기 (M1 판단 기록 3의 이동 제안과 같음, OOS-10·11 범위 정리 때) | 낮음 |
| `sync` 패키지 → `core/sync` 모듈 | location_of_truth "워커·업로드 큐: core/sync (예정)" | `app/.../sync` | `core/sync` (refined-prd OOS-10으로 이번엔 하지 않음) | 낮음 |
| `MainActivity.kt` 136줄, `UploadViewModel.kt` 173줄 | 300줄 미만. 분리 필요 없음 | — | — | — |

## 판단 기록 (자율 실행 중 보수적으로 결정한 것)

1. **DI 방식 (AC-3, 30단계 선택 항목)**: `Configuration.Provider` + `SyncWorkerFactory`를 골랐다. 테스트가 `TestListenableWorkerBuilder.setWorkerFactory`로 Fake를 넣을 수 있다. 매니페스트에서 `WorkManagerInitializer`를 제거했다(merged manifest로 확인: `InitializationProvider`는 남고 WorkManager 초기화 meta-data는 없음). `AppDependencies` lazy 초기화와 WorkManager 초기화가 서로를 부르지 않도록 스케줄러는 `WorkManager`를 람다로 늦게 받는다.
2. **지원 형식에 PNG 포함**: refined-prd AC-2는 "JPEG·HEIC·WebP, M1 `PhotoFormats`"라고 적었지만 M1 `PhotoFormats`(Asset v2 계약 사진 MIME)는 PNG도 지원한다. 단일 출처인 `PhotoFormats`를 따르고 PNG도 대상으로 했다. 수동 업로드와 자동 업로드의 형식이 같아진다.
3. **기록 중인 사진(`IS_PENDING`)**: 카메라 앱은 보통 IS_PENDING으로 넣고 나중에 확정한다. 기본 조회는 이 항목을 빼므로, 기준점을 지나치면 그 사진을 영영 놓친다. 그래서 pending도 함께 조회하고(API 30+ `QUERY_ARG_MATCH_PENDING`, API 29 `setIncludePending`) 첫 pending 항목 앞에서 기준점을 멈춘다. 그 뒤의 완료된 사진은 바로 큐에 넣는다. 그래서 다음 감지 때 다시 보일 수 있다. 이때 대기 중이면 KEEP이 막고, 이미 올렸으면 Drive sha256 확인이 `AlreadyUploaded`로 거른다(최근 성공에 한 번 더 남을 수 있음).
4. **기준점 형식**: (값, `_ID`) 쌍으로 통일했다. API 30+ 켤 때는 `(getGeneration, Long.MAX_VALUE)`, API 29는 가장 최근 행의 `(DATE_ADDED, _ID)`(사진이 없으면 (0, 0))로 잡는다. 조회 조건은 `(key > ?) OR (key = ? AND _id > ?)`이다. API 29에서 30+로 OS가 올라가면 버전 변경과 같이 기준점을 다시 잡는다. `VOLUME_EXTERNAL`의 generation 동작은 실기기 확인 대상이다(OOS-12).
5. **트리거 재등록**: 트리거 작업은 처리를 마친 뒤 `REPLACE`로 자신을 교체해 다시 등록한다. `APPEND`는 실패 시 체인이 끊기므로 쓰지 않았다. 주기 작업은 트리거 작업을 `KEEP`으로 다시 넣어 끊긴 트리거를 되살린다.
6. **감지 중 사진 권한 철회**: `SecurityException`을 잡아 로그를 남기고 `Result.failure()`로 끝낸다. 감시는 계속하도록 트리거는 다시 등록한다. 성공으로 바꾸지 않는다.
7. **업로드 작업 입력은 MediaStore ID만**: 작업이 실행될 때 사진을 다시 조회한다. 지워졌으면 `SOURCE_UNREADABLE` 영구 실패가 된다. ID는 작업 태그(`media:<id>`)에도 넣어, 충전 조건을 바꿀 때 대기 작업을 같은 사진으로 다시 예약(`REPLACE`)할 수 있게 했다. 실행 중인 작업은 그대로 둔다.
8. **충전 조건 변경을 대기 작업에 반영**: AC-3 "requireCharging이면 setRequiresCharging"을 이미 대기 중인 사진에도 적용하려고 `reschedulePendingUploads()`를 두었다. 새 기능이 아니라 AC-3 제약을 지키기 위한 처리로 판단했다.
9. **10회 제한**: `runAttemptCount + 1 >= 10`이고 일시 실패면 `RETRIES_EXHAUSTED` 영구 실패로 기록한다(첫 실행이 runAttemptCount 0). M1 업로더 내부 3회 재시도는 그대로다.
10. **"권한 필요"로 멈추기 (AC-5)**: WorkManager에는 작업 일시정지가 없다. 그래서 `reauthRequired` 플래그를 두고, 이후 실행되는 업로드 작업은 Drive를 부르지 않고 사진을 "멈춤" 목록에 남긴 뒤 `Result.failure(paused_for_authorization=true)`로 끝낸다. 다시 로그인해 Drive 권한을 받으면 플래그를 풀고 멈춘 사진을 `KEEP`으로 다시 넣는다. 아직 대기 중인 작업은 그대로 실행된다. 알림은 처음 인가 실패에서만 한 번 띄운다.
11. **로그인 전에는 켜지 않음 (전제 조건 항목)**: 자동 업로드 영역은 항상 보이지만, 스위치는 화면이 로그인 상태일 때만 켤 수 있다. 끄기는 언제나 된다. 앱을 다시 시작하면 로그인 버튼이 먼저 보여도(M1 판단 8) 상태("다시 로그인 필요" 등)와 끄기는 보인다.
12. **화면 상태 갱신**: SharedPreferences 변경 리스너를 따로 두지 않았다. 워커가 기록을 남긴 뒤 끝나면 WorkInfo Flow가 바뀌므로 그때 기록을 다시 읽는다. 이 화면의 동작 뒤에도 다시 읽는다. 앱 밖에서 기록만 바뀌는 경우는 없다.
13. **"대기 수"** = WorkManager ENQUEUED/BLOCKED + "권한 필요"로 멈춘 사진. "최근 성공"은 최근 50건 기록 수다. 실패 목록은 최근 5건을 보이고 전체 개수를 함께 표시한다(화면 공간). 같은 사진은 마지막 기록만 남기며, 성공하면 그 사진의 실패 기록은 지운다.
14. **실패 기록 저장 형식**: 플랫폼 내장 `org.json`(새 의존성 없음)으로 SharedPreferences에 저장한다. 토큰·계정 정보는 넣지 않는다. 사진 이름과 MediaStore ID만 넣는다.
15. **알림 권한**: 켜기에 성공한 뒤 Android 13+이고 권한이 없을 때만 요청한다. 결과와 상관없이 자동 업로드는 켜진 채다. 알림은 권한과 `areNotificationsEnabled()`가 모두 참일 때만 보낸다. 확인 직후 권한이 철회되는 경합의 `SecurityException`은 로그로 남긴다(화면 상태는 이미 "다시 로그인 필요").
16. **사진 권한 요청 반복 방지**: 켜기 시 사진 권한이 없으면 M1 요청을 한 번 띄운다. 결과로 켜기를 한 번만 다시 시도하고, 그래도 없으면 화면이 거부 이유와 다시 요청·설정 열기를 보인다.
17. **merged manifest**: WorkManager가 `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE` 권한과 `SystemForegroundService`, `RescheduleReceiver`를 병합해 넣는다. 이번 코드는 `setForeground`를 쓰지 않는다(OOS-8). Play 선언 영향은 OOS-13(출시 준비)에서 확인한다.
18. **lint 경고**: 새 코드의 경고는 `InlinedApi`(`MainActivity`의 `POST_NOTIFICATIONS`, SDK 확인 뒤에만 쓰지만 lint가 헬퍼 안의 확인을 따라가지 못함, M1 `PhotoPermissions`와 같은 종류)와 `UseKtx`(`UploadHistory`, KTX `edit`는 `commit()` 결과를 돌려주지 않아 쓰기 실패 확인을 위해 그대로 둠)다. 오류는 0건이다.

## Blocked AC

| AC ID | 사유 | 시도 횟수 |
|---|---|---|
| (없음) | | |

## 실행 증거

| 플랫폼 | 명령어 | Exit Code | 요약 |
|---|---|---|---|
| android | `./gradlew :app:testDebugUnitTest --tests 'app.picgather.sync.*'` (AC별 RED) | 1 | AC별 동작 실패 확인 (위 RED 표) |
| android | `./gradlew :app:testDebugUnitTest` (AC-3 이후 GREEN마다) | 0 | M1 테스트 포함 전체 통과 |
| android | `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (1차) | 1 | detekt 2건: `AutoUploadTask.run` ReturnCount, `UploadHistory` TooManyFunctions → 구조로 고침 (억제하지 않음) |
| android | `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (최종, JAVA_HOME = Android Studio JBR) | 0 | BUILD SUCCESSFUL. lint 0 errors / 22 warnings. 테스트: app 88, core:media 13, core:model 21, provider:gdrive 15, 모두 통과, skipped 0 |
| 공통 | 변경분(코드·빌드 파일)에 `project.yaml`의 `secret_patterns.content`·`skip_patterns` 전체를 grep | 1 (일치 없음) | 위반 없음 |
| 공통 | 변경분 `secret_patterns.file_names` + `local.properties` 확인 | 1 (일치 없음) | 비밀값 파일 없음. `android/local.properties`는 읽거나 바꾸지 않았다 |
