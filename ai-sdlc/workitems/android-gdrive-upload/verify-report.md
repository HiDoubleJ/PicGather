# 최종 검증 리포트 — android-gdrive-upload

> 생성: stage 40 (2026-12-12) · 소비: ai-sdlc-pipeline (회귀 판단)
> 모든 명령은 이 단계에서 직접 실행했다. impl-report의 결과를 그대로 옮기지 않았다. Android는 `--rerun-tasks`로 캐시 없이 실행했다.

## 전체 결과: PASS

deterministic gate 위반 없음. 아래 "주의 사항"에 advisory와 판단 기록을 남긴다.

## 플랫폼별 검증 결과

명령은 `ai-sdlc/project.yaml`의 `verify`와 루트 `CLAUDE.md` "검증 명령"이 같다 (차이 없음).

### android (`android/`)
명령: `JAVA_HOME=<Android Studio JBR> ./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug --rerun-tasks --console=plain`

| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | `spotlessCheck detekt lintDebug` | 0 | PASS | 2회차 실행. 1회차 실패는 아래 "환경 문제" 참고 |
| 컴파일·타입체크 | (같은 실행의 compile*Kotlin) | 0 | PASS | |
| 단위·통합 테스트 | `unitTest` (`:app:testDebugUnitTest`, `:core:designsystem:testDebugUnitTest`, `:core:media:testDebugUnitTest`, `:core:model:test`, `:core:testing:test`, `:provider:gdrive:test`) | 0 | PASS | 80/80, 실패 0, skip 0 (JUnit XML 집계, 타임스탬프 이번 실행) |
| 빌드 | `assembleDebug` | 0 | PASS | `BUILD SUCCESSFUL in 47s`, 177 tasks 모두 executed |

환경 문제 (1회차): 같은 명령의 첫 실행이 exit 1. `:spotlessKotlinGradle`이 `app/build/intermediates/.../merged.dir/values-sv`를 읽지 못함 (`Could not read path`). spotless `kotlinGradle`의 `target("**/*.gradle.kts")`가 파일 트리를 훑는 동안 병렬 실행된 `:app:mergeDebugResources`가 `build/` 아래를 바꾼 경합이다. `targetExclude("**/build/**")`는 결과에서 빼지만 탐색 자체는 막지 않는다. spotless 설정은 이번 변경분이 아니고(기존 `android/build.gradle.kts` 11~22행), 같은 명령 재실행에서 통과했으므로 코드 결함이 아니라 환경·설정 경합으로 판단했다. 후속 제안 참고.

### ios (`ios/`)
| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | `./scripts/check.sh` (swiftlint) | 0 | PASS | |
| 컴파일·타입체크 | (패키지 build, xcodegen, 앱 빌드) | 0 | PASS | |
| 단위·통합 테스트 | (패키지 `swift test`, 앱 `xcodebuild test`) | 0 | PASS | 패키지 12 tests in 2 suites 통과. 앱 테스트는 시뮬레이터 iPhone 18 Pro에서 실행됨. "APP TESTS WERE NOT RUN" 경고 없음 |
| 빌드 | (같은 스크립트) | 0 | PASS | |

### backend (`backend/functions/`)
JAVA_HOME = Android Studio JBR (Emulator용). 각 명령을 따로 실행해 exit code를 기록했다.

| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | `npm run lint` | 0 | PASS | |
| 컴파일·타입체크 | `npm run typecheck` | 0 | PASS | |
| 단위·통합 테스트 | `npm test` | 0 | PASS | 3 files, 35/35 |
| 단위·통합 테스트 (Emulator) | `npm run test:emulator` | 0 | PASS | 1 file, 13/13 |
| 빌드 | `npm run build` | 0 | PASS | |

### 계약
| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| 계약·fixture | `npm run validate` (`contracts/`) | 0 | PASS | 8 fixture(s) checked, 0 failure(s) (asset 4, device 2, drive-relay-file 2) |

## AC 커버리지

테스트 존재는 파일을 직접 열어 확인했고, 실행·통과는 이번 실행의 JUnit XML / swift test / vitest 출력으로 확인했다.

| AC ID | 테스트 존재 | 실행됨 | 통과 | 플랫폼 | 근거 |
|---|---|---|---|---|---|
| AC-1 | Y | Y | Y | contracts | `npm run validate` 8/8 (asset v2 4개, drive-relay-file 2개). 스키마 `appProperties`는 `additionalProperties: false`, 필수 7키, 위치 키 없음 |
| AC-2 | Y | Y | Y | backend | `test/contracts/asset.contract.test.ts` (35 passed 중 포함: v2 왕복, v1·v3 거부, webp) |
| AC-3 | Y | Y | Y | ios | `AssetContractTests` — everyFixtureRoundTrips, unsupportedSchemaVersionIsRejected(2 cases), webpMimeTypeIsAccepted |
| AC-4 | Y | Y | Y | android | `AssetContractTest` 11, `DriveRelayFileContractTest` 7 (unknown key `latitude` 거부 포함) |
| AC-5 | Y | Y | Y | android | `AssetReaderTest` 6, `CapturedAtResolverTest` 5, `DeviceIdStoreTest` 2 |
| AC-6 | Y | Y | Y | android | `DriveRelayUploaderTest` 3 (MockWebServer, fixture 비교) |
| AC-7 | Y | Y | Y | android | `DriveRelayUploaderFailureTest` 12 + `UploadViewModelUploadTest`의 진행률·실패 표시 |
| AC-8 | Y | Y | Y | android | `UploadViewModelAuthTest` 7, `CredentialManagerSignInTest` 1 (Fake 경계) |
| AC-9 | Y | Y | Y | android | `PhotoPermissionsTest` 7, `UploadViewModelPhotoAccessTest` 3 |
| AC-10 | Y | Y | Y | android | `MediaStorePhotoLibraryTest` 3, `PhotoFormatsTest` 2, `UploadViewModelUploadTest` 7, `MainActivityTest` 1 |

계약 fixture 왕복 (`verify.contract_fixtures_consistent`): asset 스키마·fixture 변경 → backend·iOS·Android 모두 왕복 테스트 있음·통과. drive-relay-file 신규 → 현재 이 계약을 쓰는 플랫폼은 Android뿐이며 왕복 테스트 통과. iOS 읽는 쪽은 refined-prd에서 M3(OOS-6) 범위로 정했다. PASS로 판단.

## 정책 점검

대상: `git diff` 21개 파일 + untracked 57개 (합 78개, 빌드 전후 동일).

- 비밀값 검사 (`verify.no_secrets_in_diff`): PASS
  - file_names: 변경분에 `google-services.json`, `GoogleService-Info.plist`, `*.p8`, `*.p12`, `*.mobileprovision`, `.env`, `*.jks`, `*.keystore` 없음.
  - content: 코드·리소스·설정·계약 파일에서 일치 없음. 추가로 `apps.googleusercontent.com`, `ya29.`(액세스 토큰)도 찾았고 없음.
  - 판단 기록: handoff 문서 2개(`codebase-summary.md` 170행, `impl-report.md` 176·197행)에 패턴 이름 문자열 자체가 나온다. 모두 "이 패턴을 피하라"는 정책 설명 문장이고 키·토큰 값이 아니다. 패턴 이름 인용은 비밀값이 아니므로 위반으로 보지 않았다. 이 보고서도 같은 이유로 패턴 이름을 인용한다.
  - `android/local.properties`: `.gitignore` 22행으로 제외됨 (`git check-ignore` 확인). 클라이언트 ID는 `app/build.gradle.kts`가 `local.properties` 또는 Gradle 속성에서 읽어 `BuildConfig`로 넣고, 값이 없으면 빈 문자열 → 앱이 "로그인 설정 없음"을 표시한다 (`blankServerClientIdIsReportedAsNotConfigured`). 코드·리소스에 실제 클라이언트 ID 없음.
- skip 검사 (`tdd.no_skipped_tests`): PASS. 변경분 코드에 `@Ignore`, `@Disabled`, `XCTSkip`, `.skip(`, `.only(` 없음. JUnit XML skipped 0.
- 의존성 (`tdd.no_unapproved_dependencies`): PASS. `libs.versions.toml` 추가분은 okhttp·mockwebserver3 5.5.1, credentials·credentials-play-services-auth 1.6.0, googleid 1.2.1, play-services-auth 22.0.0, lifecycle-viewmodel-compose 2.11.1 — 모두 승인 목록과 일치. 모듈 `build.gradle.kts`(`app`, `core/media`, `provider/gdrive`)는 카탈로그 기존 항목(junit, robolectric, kotlinx-coroutines-test, kotlinx-serialization-json)과 승인 항목만 쓴다. 플러그인 추가 없음.
- 실제 네트워크 (`tdd.no_real_network_in_tests`): PASS. Drive 테스트는 모두 `server.url("/")`(MockWebServer)을 `baseUrl`로 넘긴다. 네트워크 오류는 닫힌 로컬 포트로 재현. 테스트 코드에 `googleapis` 등 실제 주소 없음. `MainActivityTest`는 실제 의존성으로 화면만 띄우며 로그인 전이라 요청을 보내지 않는다.
- 빈 catch·실패를 성공으로 바꾸기 (공통 원칙 no_silent_errors): 위반 없음. 모든 catch를 열어 봤다. 대부분 sealed 실패 결과(`SignInResult.Failed`, `DriveAuthorization.Failed`, `UploadFailure.*`)로 바꾸거나 더 구체적인 예외로 다시 던진다. null로 바꾸는 곳은 셋이며 모두 실패가 드러난다: `PhotoSection` 썸네일 IOException → "미리보기 없음" 표시, `CapturedAtResolver` 형식 오류 EXIF → 규칙 ②로 넘어가고 둘 다 없으면 거부 (refined-prd AC-5), `DriveHttp.errorReason` 파싱 실패 → 응답 코드로 실패 분류. `UploadViewModel.refreshPhotos`는 SecurityException을 로그하고 `photosLoadFailed`로 화면에 표시한다.
- 300줄 초과 파일: 없음. 변경분 코드 파일 중 200줄을 넘는 것도 없다.
- 디자인 시스템 (advisory): 경고 없음. `PicGatherTheme`, `PgTheme.spacing`, `MaterialTheme` 토큰 사용. 썸네일 크기를 `spacing.xl * 2`로 계산한 것은 토큰 후보로 impl-report에 기록됨.
- 권한 일치 (`verify.permissions_match_prd`, advisory): 일치. 매니페스트 추가분 = `INTERNET`, `READ_EXTERNAL_STORAGE`(maxSdkVersion 32), `READ_MEDIA_IMAGES`, `READ_MEDIA_VISUAL_USER_SELECTED`, `ACCESS_MEDIA_LOCATION` — refined-prd "권한·플랫폼 제약"과 같다.
- Phase 범위 (`verify.phase_scope_respected`): PASS. `phase: exempt`, scope 안 (Android/iOS/Firebase/contracts). 새 플랫폼·서버 스택 없음. backend 변경은 Asset 파서 2개 파일뿐.
- extra_policies (`picgather-rules.yaml`):
  - `picgather.no_photo_data_on_server`: PASS. backend 변경은 mimeType 열거·schemaVersion뿐이고 Firestore 규칙·스키마에 사진·썸네일·위치 필드 추가 없음. Asset 스키마는 `additionalProperties: false`이고 위치 필드가 없다. drive-relay-file `appProperties`도 7개 고정 키(위치 없음)이며 Android `DriveRelayFile` init이 키 집합을 정확히 검사한다 (`latitude` 키 거부 테스트 있음). 위치 EXIF는 사진 바이트 안에만 있고 사용자 Drive로만 간다 (ADR-0001·0008).
  - `picgather.no_private_icloud_api`: PASS. 변경분 코드에 `icloud.com` 없음.
  - `picgather.ios_app_tests_unrun_is_uncovered`: 해당 없음. 경고 없이 앱 테스트 실행됨.
  - `picgather.contract_fixture_per_schema`: PASS. asset·drive-relay-file 모두 fixture 있음, validate 통과.
  - `picgather.cloud_provider_scope`: PASS. 범위는 `drive.file` 하나 (`DRIVE_FILE_SCOPE`).
  - byoc 규칙 "토큰은 Keystore/Keychain에만": 앱은 토큰을 저장하지 않는다 (메모리만, Play services 캐시). 토큰 로그 출력 없음 (`Log.w` 2곳은 사진 목록·읽기 실패).

## 실패 진단

없음 (PASS).

## 주의 사항

1. **Android 검증 명령의 간헐 실패**: `--rerun-tasks`로 한 번에 돌리면 `spotlessKotlinGradle`이 병렬 리소스 병합과 경합해 실패할 수 있다 (이번 1회차). 이번 workitem 코드 문제가 아니며 재실행으로 통과. 후속 제안: spotless `kotlinGradle` target을 `"*.gradle.kts", "*/*.gradle.kts", "*/*/*.gradle.kts"`처럼 `build/`를 훑지 않는 형태로 좁히는 작은 설정 수정 (별도 작업).
2. **secret 패턴 오탐 가능성**: `secret_patterns.content`의 패턴 이름이 handoff 문서에 정책 설명으로 등장한다. 이번에는 값이 아니라고 판단했지만, 하네스 쪽에서 handoff 문서의 패턴 인용을 어떻게 다룰지 정해 두면 좋다 (`00.TEMPLATE` 개선 후보).
3. **Compose UI 자동 테스트 없음** (advisory `verify.instrumented_tests`): 화면 상태는 ViewModel 테스트로 검증했고 Compose 화면 자체(버튼·안내 문구 노출)는 테스트가 없다. 계측 테스트는 실행하지 않았다.
4. **화면 회전 중 업로드 지속** (AC-10): 상태를 ViewModel에 두는 구조로 충족하지만 회전 자체를 재현하는 테스트는 없다. 수동 QA에 넣었다.
5. drive-relay-file 계약의 iOS 왕복 테스트는 M3에서 추가해야 한다 (impl-report 공통화 후보 "높음").

## 수동 QA 필요 항목

- [ ] OOS-10: 실기기에서 실제 Google 로그인(Credential Manager) + `drive.file` 동의 (Google Cloud 프로젝트에 Android OAuth 클라이언트 생성, `local.properties`에 `picgather.googleServerClientId` 설정 후)
- [ ] OOS-10: 실제 Drive에 `PicGather` 폴더 생성, `<sha256>.<확장자>` 이름과 `appProperties`로 업로드, 같은 사진 재업로드 시 "이미 올림"
- [ ] OOS-10: 업로드된 Drive 파일에 위치 EXIF가 남아 있는지 (`ACCESS_MEDIA_LOCATION` + `setRequireOriginal`)
- [ ] AC-9 실기기: API 34+ 부분 접근("더 선택"), 거부 후 "다시 요청", 영구 거부 후 "설정 열기"
- [ ] AC-10 실기기: 업로드 중 화면 회전 시 진행이 이어지는지
- [ ] AC-7 실기기: 비행기 모드 등 네트워크 끊김 시 "네트워크 오류" 표시
- [ ] OOS-6 / `docs/TODO.md` 6번: 같은 Cloud 프로젝트의 iOS 클라이언트가 Android가 올린 파일·`appProperties`를 읽을 수 있는지 (M3 + M4)

## 수동 QA (OOS-10) — 2026-12-20

에뮬레이터 `medium_phone` (Android 16, Google Play), 테스트 계정, 합성 테스트 사진 3장 (JPEG 2, WebP 1, EXIF 촬영 시각·GPS 포함).

| 항목 | 결과 |
|---|---|
| Google 로그인 + `drive.file` 동의 (요청 범위는 `drive.file` 하나) | ✅ |
| 사진 권한 요청 → 전체 허용 → 목록 표시 | ✅ |
| JPEG·WebP 업로드 (`PicGather` 폴더) | ✅ |
| 같은 사진 재업로드 → "이미 올린 사진입니다." | ✅ |
| Drive에서 받은 파일이 원본과 바이트 단위로 같음 (SHA-256, `cmp`), EXIF 촬영 시각·GPS 유지 | ✅ |
| Drive 오류 표시 (Drive API 꺼짐 → "403 accessNotConfigured" 안내) | ✅ 오류를 숨기지 않음 |

설정 중 겪은 문제 (코드 결함 아님):
- `local.properties`의 클라이언트 ID에 `<…>`가 남아 있으면 로그인 시 "Developer console is not set up correctly" (28444).
- 테스트 사용자 미등록 시 403 `access_denied`. Drive API 미사용 설정 시 업로드 403 `accessNotConfigured`.

미확인: 실기기, 부분 접근(사진 일부만 허용), 권한 거부 흐름, 5MB 넘는 사진(resumable 다중 청크).
