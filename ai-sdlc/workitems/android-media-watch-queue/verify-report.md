# 최종 검증 리포트 — android-media-watch-queue

> 생성: stage 40 (2026-12-20) · 소비: ai-sdlc-pipeline (회귀 판단)
> 대상: android (`android/`). 계약 변경 없음, contracts는 회귀 확인만 했다. 코드·테스트·설정은 고치지 않았다.

## 전체 결과: PASS

## 플랫폼별 검증 결과

명령은 루트 `CLAUDE.md` "검증 명령"과 `ai-sdlc/project.yaml` `platforms[android].verify`가 같다 (차이 없음). 캐시를 피하려고 `--rerun-tasks`를 붙여 실행했다. 결과: `177 actionable tasks: 177 executed`. `UP-TO-DATE`/`SKIPPED`/`NO-SOURCE`로 표시된 task는 준비 단계(`pre*Build`, `generate*Assets`, `checkKotlinGradlePluginConfigurationErrors`)이거나 소스가 없는 모듈(`core:designsystem` 테스트 등)뿐이다. 테스트·lint·detekt·spotless task는 모두 실제로 실행됐다. 테스트 결과 XML의 시각(2026-12-20T13:49Z = 22:49 KST)이 이번 실행 시각과 같다.

### android (`android/`)

명령: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug --rerun-tasks` → **exit 0**, `BUILD SUCCESSFUL in 13s` (설정 캐시는 다시 썼고 task 실행에는 영향 없음)

| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | `spotlessCheck`, `detekt`, `lintDebug` (위 한 명령) | 0 | PASS | lint `app`: 오류 0건, 경고 22건 (아래 참고). detekt·spotless 위반 0건 |
| 컴파일·타입체크 | `assembleDebug`와 테스트 컴파일 (Kotlin) | 0 | PASS | 컴파일 성공을 타입체크로 본다 |
| 단위·통합 테스트 | `unitTest` (Robolectric + work-testing 포함) | 0 | PASS | 137/137 통과 (app 88, core:media 13, core:model 21, provider:gdrive 15). 실패 0, 오류 0, skipped 0 |
| 빌드 | `assembleDebug` | 0 | PASS | |

lint 경고 22건 종류: `NewerVersionAvailable` 7, `GradleDependency` 4, `InlinedApi` 4, `AndroidGradlePluginVersion` 3, `DataExtractionRules` 1, `MissingApplicationIcon` 1, `OldTargetApi` 1, `UseKtx` 1. 이번 변경과 관련된 것은 `InlinedApi`(`POST_NOTIFICATIONS`, SDK 확인 뒤에만 사용)와 `UseKtx`(`UploadHistory`, `commit()` 결과 확인 때문에 의도적으로 둠)이다. 둘 다 impl-report 판단 기록 18과 같다. 나머지는 M1부터 있던 버전·설정 경고다.

빌드 로그 경고 1건: `:app:mergeDebugUnitTestManifest`에서 "`meta-data#androidx.work.WorkManagerInitializer` was tagged … to remove other declarations but no other declaration present". 단위 테스트용 manifest 병합 단계에서만 나오며, 앱의 병합 manifest(`app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml`)에는 `InitializationProvider`가 남고 `WorkManagerInitializer` meta-data는 없다. 즉 의도대로 제거됐다. 차단 사유가 아니다.

### 계약 (회귀 확인)

| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| 계약·fixture | `npm run validate` (`contracts/`) | 0 | PASS | `8 fixture(s) checked, 0 failure(s)`. 스키마·fixture 변경 없음 (`git status`에 `contracts/` 변경 없음) |

## AC 커버리지

테스트 결과 XML(`android/app/build/test-results/testDebugUnitTest/`)에서 클래스별로 확인했다. 모든 클래스가 failures 0, errors 0, skipped 0이다.

| AC ID | 테스트 존재 | 실행됨 | 통과 | 플랫폼 |
|---|---|---|---|---|
| AC-1 | ✅ `AutoUploadControllerTest`(8), `AutoUploadViewModelTest`(일부) | ✅ | ✅ | [Android-only] |
| AC-2 | ✅ `MediaStoreNewPhotosTest`(6), `PhotoDetectorTest`(3), `WorkManagerAutoUploadSchedulerTest`(4), `DetectWorkerTest`(4) | ✅ | ✅ | [Android-only] |
| AC-3 | ✅ `UploadWorkerTest`(2), `UploadConstraintsTest`(2), `MediaStoreFindTest`(2), `WorkerWiringTest`(1) | ✅ | ✅ | [Android-only] |
| AC-4 | ✅ `UploadFailureClassificationTest`(4), `UploadWorkerRetryTest`(4) | ✅ | ✅ | [Android-only] |
| AC-5 | ✅ `ReauthPauseTest`(4), `AndroidReauthNotifierTest`(2), `upload/UploadViewModelReauthTest`(2) | ✅ | ✅ | [Android-only] |
| AC-6 | ✅ `AutoUploadViewModelTest`(9, 화면 상태), `MainActivityTest` 스모크 | ✅ | ✅ | [Android-only] |

참고 (차단 아님, impl-report에 기록된 테스트 한계):
- AC-4 백오프 EXPONENTIAL 30초는 `WorkInfo`로 드러나지 않아 테스트로 보지 않았다. 코드 `WorkManagerAutoUploadScheduler.kt`의 `setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS=30L, SECONDS)`로 확인했다. 10회 제한은 `UploadWorkerRetryTest.tenthRunStopsRetrying`이 검증한다 (`MAX_UPLOAD_RUNS = 10`).
- AC-6 Compose 화면(`AutoUploadSection`) 자체는 UI 테스트 도구가 승인되지 않아 ViewModel 상태 테스트 + Activity 스모크까지만 있다 (M1과 같은 수준). 화면 렌더링은 수동 QA에 넣었다.
- AC-1 권한 요청 UI(Activity 런처)와 AC-2 실제 content URI 트리거 발생은 수동 QA(OOS-12) 범위다.

계약 fixture 왕복 (`verify.contract_fixtures_consistent`): 계약 변경이 없어 해당 없음. M1 `drive-relay-file` 왕복 테스트(`provider:gdrive`)는 이번 실행에서 통과했다.

## 정책 점검

변경분 = `git diff`(tracked 10개 파일) + untracked 40개 파일 (handoff 문서 5개 포함), 합계 50개.

- **비밀값 검사 (`verify.no_secrets_in_diff`): PASS**
  - `file_names`: 변경분 경로 중 `google-services.json`, `GoogleService-Info.plist`, `*.p8`, `*.p12`, `*.mobileprovision`, `.env`, `*.jks`, `*.keystore`에 맞는 것 없음.
  - `content` (`AIza`, `-----BEGIN`, `client_secret`, `refresh_token`): `git diff`의 추가 줄에는 일치 없음. untracked 파일에서는 `ai-sdlc/workitems/android-media-watch-queue/codebase-summary.md:233` 한 곳이 일치했다. 이 줄은 "40단계 gate가 `secret_patterns.content`(`refresh_token`, `client_secret` 등)를 찾으니 식별자·주석에 쓰지 말라"는 **정책 설명 산문**이고, 값(키·토큰·client ID)이 아니라 패턴 이름만 백틱으로 인용한다. 그래서 위반이 아니라고 판단했다 (M1 `android-gdrive-upload` verify-report의 같은 판단을 선례로 따름). 코드·빌드 파일에서는 일치 없음.
  - `android/local.properties`(OAuth client ID 포함): `git ls-files` 결과 추적되지 않음, `.gitignore:22`로 제외됨. 내용은 열거나 출력하지 않았다.
- **skip 검사 (`tdd.no_skipped_tests`): PASS** — `@Ignore`, `@Disabled`, `XCTSkip`, `.skip(`, `.only(`가 코드 변경분에 없음. untracked에서는 위와 같은 `codebase-summary.md:233` 줄(`.skip(`를 피하라는 설명)만 일치했다. 테스트 코드가 아니라 handoff 문서라 코드 검사 대상에서 빠진다(SKILL Phase C). 테스트 결과 skipped 0.
- **실제 네트워크 호출 (`tdd.no_real_network_in_tests`): PASS** — 새 테스트(`sync/*`, `UploadViewModelReauthTest`)에 `https?://`, `googleapis.com`, `URL(`, `openConnection`, `OkHttpClient(`가 없다. Fake 업로더·토큰·`FakeMediaStoreProvider`·`WorkManagerTestInitHelper`만 쓴다.
- **의존성 (`tdd.no_unapproved_dependencies`): PASS** — `libs.versions.toml`에 `work = "2.12.0"`, `androidx-work-runtime`, `androidx-work-testing`만 추가. `app/build.gradle.kts`에 `implementation(libs.androidx.work.runtime)`, `testImplementation(libs.androidx.work.testing)`만 추가. refined-prd "승인된 신규 의존성"과 같다. `work-runtime-ktx` 없음. 알림은 기존 core-ktx `NotificationCompat`, 기록 직렬화는 플랫폼 `org.json`.
- **파일 크기 (300줄): PASS** — 변경된 코드·테스트 파일은 모두 250줄 이하. 250줄 넘는 변경분은 handoff 문서 `codebase-summary.md`(286줄)뿐이다.
- **디자인 시스템 (advisory): 경고 없음** — `AutoUploadSection.kt`·`UploadScreen.kt`에 `Color(`, 16진 색상, `N.dp`/`N.sp` 하드코딩 없음. 간격은 `PgTheme.spacing`, 글꼴·색은 `MaterialTheme`. 새 공용 컴포넌트·토큰 없음 (화면 전용 private Composable만).
- **권한 일치 (advisory): 일치, 참고 1건** — 앱 manifest에 새로 선언한 권한은 `POST_NOTIFICATIONS` 하나로 refined-prd "권한·플랫폼 제약"과 같다. `WorkManagerInitializer` 제거 선언도 같은 표에 있다. 참고: WorkManager 라이브러리가 `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE` 권한과 `SystemForegroundService`·`RescheduleReceiver`를 병합해 넣는다. 코드는 `setForeground`/`ForegroundInfo`를 쓰지 않는다(OOS-8). Play 선언 영향은 OOS-13(출시 준비)에서 확인한다 (impl-report 판단 기록 17).
- **Phase 범위 (`verify.phase_scope_respected`): PASS** — `phase: exempt`, 변경분은 Android 앱(`android/app`)뿐이다. 새 플랫폼·서버 스택·DB 없음. `backend/`·`ios/`·`contracts/` 변경 없음.
- **OOS 미구현 확인: PASS** — `sync/`·`AutoUploadSection`·`MainActivity`·`AppDependencies`에서 `setForeground`, `ForegroundInfo`, `setExpedited`, `OutOfQuotaPolicy`, 동영상(`Video`), Room 직접 사용, DataStore, Hilt/Dagger, Firebase/Firestore, iCloud, 앨범·버킷 선택, 배터리 최적화 예외 요청, 로그아웃·계정 전환, 업로드 세션 URI 저장을 검색했다. 일치는 `AutoUploadSettings.kt:27`의 "DataStore 없음" 주석 하나뿐이다. 과거 사진 백업은 기준점이 켠 시점이라 대상이 아니다(`MediaStoreNewPhotosTest`). 새 모듈 없음 (코드는 `app.picgather.sync` 패키지).
- **extra_policies (`picgather-rules.yaml`)**
  - `picgather.no_photo_data_on_server`: PASS — `backend/` 변경 없음.
  - `picgather.no_private_icloud_api`: PASS — 변경분에 icloud 관련 코드 없음.
  - `picgather.ios_app_tests_unrun_is_uncovered`: 해당 없음 (iOS 대상 아님).
  - `picgather.contract_fixture_per_schema`: 해당 없음 (스키마 추가·변경 없음). 회귀 `npm run validate` 통과.
  - 원칙 `byoc_and_photo_privacy`: `sync/`에 토큰을 로그로 남기는 `Log.*(…token…)` 없음. 실패 기록에는 사진 이름·MediaStore ID만 저장(impl-report 판단 14). 테스트는 Fake 데이터만 쓴다.
  - 원칙 `cloud_provider_scope`: Drive 범위는 M1 `PlayServicesDriveAuthorization`을 그대로 쓰며 `sync/`에 새 범위 요청 없음.

## 실패 진단

없음 (PASS).

## 후속 참고 (차단 아님)

1. **handoff 문서의 패턴 인용 오탐**: M1에 이어 이번에도 `codebase-summary.md`의 정책 설명이 `secret_patterns`·`skip_patterns`에 걸렸다. 하네스(`00.TEMPLATE`)에서 handoff 문서를 내용 검사에서 어떻게 다룰지(예: 백틱 인용 허용) 정하면 좋다.
2. **단위 테스트 manifest 병합 경고**: 위 `WorkManagerInitializer` 경고는 무해하지만 매 빌드 로그에 남는다. 원하면 30 이후 정리 단계에서 검토.
3. OOS-11 문서 정리(android/README, 가이드 4.2·4.3, `project.yaml` location_of_truth, CLAUDE.md "현재 단계", `docs/providers/google-drive.md`)는 사용자 결정대로 파이프라인 뒤 따로 한다.

## 수동 QA 필요 항목

refined-prd OOS 중 실기기·실연동 항목 (OOS-12, OOS-13) + 자동 테스트가 닿지 않는 화면·권한 UI:

- [ ] 앱을 완전히 종료한 뒤 촬영한 사진이 감지되고(content URI 트리거) Wi-Fi에서 Drive 중계 폴더에 올라가는지
- [ ] 트리거가 놓쳐도 6시간 주기 보정 작업이 새 사진을 큐에 넣는지
- [ ] 재부팅 후 남은 업로드 작업이 이어서 처리되는지
- [ ] Wi-Fi ↔ 모바일 데이터 전환: 데이터에서는 대기, Wi-Fi에서 재개되는지
- [ ] "충전 중에만" 켬: 충전하지 않으면 대기, 충전하면 업로드되는지 (대기 중이던 작업에도 반영되는지)
- [ ] Doze·앱 대기 버킷, 제조사 배터리 최적화 환경에서 결국 업로드되는지
- [ ] 백그라운드에서 Drive 토큰이 UI 없이 획득되는지 (`AuthorizationClient`)
- [ ] Drive 동의 철회 → 상태 "다시 로그인 필요" + 알림(알림 권한 있을 때) → 알림 탭으로 앱 열림 → 다시 로그인 후 멈춘 사진이 자동 재개되는지
- [ ] Android 13+ 알림 권한 거부 시에도 자동 업로드가 켜지고 화면 상태로만 문제를 보이는지
- [ ] 사진 부분 접근(Android 14+)에서 켜기가 거부되고 "전체 사진 접근 필요" 안내·다시 요청·설정 이동이 동작하는지, 켠 뒤 부분 접근으로 바뀌면 상태가 바뀌는지
- [ ] `ACCESS_MEDIA_LOCATION` 거부 시 사유 표시 후 켜지지 않는지
- [ ] 5MB 넘는 사진이 재개 가능 업로드로 올라가는지
- [ ] 켜기 전에 있던 사진, 지원하지 않는 형식(동영상 등)이 큐에 들어가지 않는지
- [ ] 자동 업로드 영역 화면: 스위치 2개, 상태, 대기 수, 진행 중, 최근 성공 수, 실패 목록(파일 이름 + 사유), "다시 시도"가 보이고 동작하는지 (M1 사진 목록 아래에 밀려나지 않고 보이는지)
- [ ] 출시 준비(OOS-13): WorkManager가 병합한 `FOREGROUND_SERVICE`·`RECEIVE_BOOT_COMPLETED` 등에 대한 Play Console 정책 선언 필요 여부

## 에뮬레이터 수동 QA (OOS-12 일부) — 2026-12-21

에뮬레이터 `medium_phone` (Android 16, Google Play), 테스트 계정(M1에서 `drive.file` 동의 완료), 합성 테스트 사진 7장. 업로드 확인은 WorkManager 로그의 `UploadWorker` 결과와 앱 상태 화면으로 했다.

| 항목 | 결과 |
|---|---|
| 자동 업로드 켜기 → 알림 권한 요청 → 허용 → "켜짐 · 대기 0장" | ✅ |
| 앱 프로세스가 없는 상태에서 새 사진 추가 → 감지·업로드 (3장, 추가 후 약 18초) | ✅ (아래 주의 참고) |
| "충전 중에만" 켬 + 충전 안 함 → "대기 1장" 유지, 충전 연결 후 15초 안에 업로드 | ✅ |
| Wi-Fi 끔(모바일 데이터만) → "대기 1장" 유지, Wi-Fi 켠 뒤 20초 안에 업로드 | ✅ |
| 대기 중 재부팅 → 부팅 후 Wi-Fi 켜자 20초 안에 업로드 | ✅ |
| 재부팅 후 새 사진 추가 → 트리거가 살아 있어 15초 안에 업로드 | ✅ |
| 상태 화면 수치(대기·최근 성공) 갱신 | ✅ |

주의 (앱 결함 아님, 동작 특성):
- `adb shell am kill`로 프로세스를 끝내면 종료 사유가 "USER REQUESTED"로 남고, WorkManager(API 30+)가 다음 시작 때 이를 강제 종료로 보고 모든 작업을 다시 예약한다. 이때 실행 중이던 감지 작업이 중단되고 그 변경 알림은 버려진다. 저장된 기준점 덕분에 다음 사진이 추가되거나 6시간 주기 확인이 돌면 놓친 사진도 함께 올라간다 (실제로 다음 트리거에서 앞의 2장까지 같이 올라감). 시스템이 메모리 때문에 끝낸 경우(신호 종료)에는 이 문제가 없었다.
- 사용자가 설정에서 "강제 종료"하면 Android가 예약 작업을 모두 지우므로, 앱을 다시 열기 전까지 자동 업로드가 멈춘다 (Android 정책).

미확인 (실기기 또는 별도 준비 필요):
- 동의 철회 → "다시 로그인 필요" 알림 → 다시 로그인 후 자동 재개 (Google 계정 설정에서 앱 접근 권한을 지워야 함)
- 부분 사진 접근일 때 안내, 권한 거부 흐름
- Doze·앱 대기 버킷, 제조사 배터리 최적화, 장시간 동작, 5MB 넘는 사진
