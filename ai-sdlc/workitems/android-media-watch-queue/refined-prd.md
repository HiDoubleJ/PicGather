# Android: 새 사진 감지 + 백그라운드 업로드 큐 (android-media-watch-queue) — Refined PRD

> 생성: stage 20 (2026-12-20) · 소비: stage 30, 40

## 목표

사용자가 앱을 열지 않아도, 자동 업로드를 켠 뒤 휴대폰에 새로 생긴 사진이 백그라운드에서 Google Drive 중계 폴더에 올라가게 한다 (ADR-0008). 실제 업로드·중복 확인·메타데이터는 M1(`android-gdrive-upload`)의 것을 그대로 쓴다. 실행 시점의 즉시성은 요구하지 않고 "언젠가 반드시 올라감"을 목표로 한다.

## Phase 범위 확인

- 현재 Phase: `exempt` (ADR-0007). 이번 범위는 Android 단독이며 `phase_exemption.scope`(ADR-0008) 안이다.
- 범위 밖으로 판단해 제외한 요구: 요금제 게이트(M5), 서버 연동(M2) → OOS. 새 스택·플랫폼 추가 없음.

## 범위 (In Scope)

- 자동 업로드 설정(켜짐·켠 시점·충전 조건)과 그에 필요한 권한 흐름
- 새 사진 감지(WorkManager content URI 트리거 + 6시간 주기 보정), 백업 대상 판정 단계(`BackupFilter`), 업로드 큐
- 백그라운드 업로드 워커(사진 1장 = 작업 1개), 실패 분류·재시도
- Drive 권한 만료 시 큐 정지·알림, 다시 로그인하면 자동 재개
- 자동 업로드 상태 화면(설정, 대기 수, 진행 중, 최근 성공·실패, 실패 항목 다시 시도)

## 범위 외 (Out of Scope)

- OOS-1: 자동 업로드를 켜기 전에 있던 사진(과거 사진 전체) 백업. 별도 workitem으로 검토
- OOS-2: 동영상 업로드 (M1과 같이 사진만)
- OOS-3: 앨범·폴더 선택 백업 (ADR-0008 보류). 이번에는 `BackupFilter` 단계만 분리하고 판정은 "켠 뒤 새로 추가됨 + 지원 형식"만 한다. 카메라·스크린샷·받은 이미지를 구분하지 않는다 (사용자 응답)
- OOS-4: 제어 서버 연동(기기 등록, Asset 메타데이터 저장, iOS로 푸시) (M2)
- OOS-5: iOS가 이미 받아 Drive에서 지운 사진의 재업로드 방지 (M2)
- OOS-6: 요금제(Free/Pro) 권한 게이트 (M5, 사용자 응답). 이번에는 누구나 자동 업로드를 쓸 수 있다
- OOS-7: 로그아웃, 계정 전환 (M1 OOS-9와 동일)
- OOS-8: 포그라운드 서비스(dataSync), expedited 작업 (사용자 응답: 쓰지 않음)
- OOS-9: resumable 업로드 세션 URI 저장·이어 올리기. 작업이 중단되면 처음부터 다시 올린다
- OOS-10: 새 모듈(`core/sync`, `core/data`) 신설, Room, DataStore, Hilt. 코드는 `app` 모듈 `sync` 패키지에 둔다 (사용자 응답)
- OOS-11: 문서 정리(android/README, 가이드 4.2·4.3, `project.yaml` location_of_truth, 루트 CLAUDE.md "현재 단계", `docs/providers/google-drive.md`). 파이프라인이 끝난 뒤 따로 한다 (사용자 응답)
- OOS-12: 실기기 수동 QA — 앱을 종료한 뒤 촬영한 사진이 감지·업로드되는지, 재부팅 후 큐가 이어지는지, Wi-Fi/데이터 전환, 충전 조건, Doze·앱 대기 버킷, 제조사 배터리 최적화, 백그라운드 토큰 획득, 동의 철회 → "다시 로그인 필요" 알림, 부분 접근에서 새 사진이 보이지 않는지, 5MB 넘는 사진
- OOS-13: Play Console 정책 선언(백그라운드 작업 관련), 배터리 최적화 예외 요청 (출시 준비 단계)
- OOS-14: 수동 업로드(M1 화면)와 자동 업로드가 같은 사진을 같은 순간에 올리는 경합 방지. 순차 상황은 Drive sha256 확인으로 걸러진다 (아래 가정 참고)

## Acceptance Criteria

- AC-1: 자동 업로드 설정을 켜고 끌 수 있고 앱을 다시 시작해도 유지된다. 설정은 SharedPreferences(`AutoUploadSettings` 등)에 `enabled`, 켠 시점의 기준점(API 30+는 `MediaStore.getGeneration` 값과 `MediaStore.getVersion`, API 29는 `DATE_ADDED`(초)와 `_ID` 최댓값), `requireCharging`(기본 false)을 저장한다. 켤 때 순서: ① 사진 권한이 없으면 M1 권한 흐름으로 요청, 부분 접근이면 켜지 않고 "자동 업로드에는 전체 사진 접근이 필요합니다" 안내와 다시 요청·설정 이동을 보인다. `ACCESS_MEDIA_LOCATION`이 없으면 M1과 같이 사유를 표시하고 켜지 않는다. ② Android 13+에서 `POST_NOTIFICATIONS`를 요청한다. 거부해도 자동 업로드는 켜진다(문제는 화면으로만 알림). 끄면 예약된 감지·업로드 작업을 취소한다(이미 올린 사진은 그대로). `[Android-only]`
- AC-2: 자동 업로드가 켜져 있으면 WorkManager 일회성 감지 작업을 `Constraints.addContentUriTrigger(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true)`로 등록하고, 실행할 때마다 다시 등록한다. 같은 감지 로직을 6시간 주기 작업으로도 실행한다(누락 보정). 감지 작업은 저장된 기준점 이후 추가된 항목을 조회하고(API 30+ `GENERATION_ADDED > 기준점`, `getVersion`이 바뀌었으면 기준점을 현재 값으로 다시 잡고 그 사이 항목은 건너뜀을 기록, API 29 `DATE_ADDED`·`_ID` 기준), `BackupFilter`로 지원 형식(JPEG·HEIC·WebP, M1 `PhotoFormats`)만 통과시킨다. 통과한 사진마다 고유 작업 이름(MediaStore ID 기반)으로 업로드 작업을 `ExistingWorkPolicy.KEEP`으로 넣어 같은 사진이 큐에 두 번 들어가지 않게 하고, 처리한 뒤 기준점을 갱신한다. 켠 시점 이전 사진, 지원하지 않는 형식은 큐에 넣지 않는다. 이미 Drive에 올라간 사진은 업로드 시점의 sha256 확인(M1 `AlreadyUploaded`)으로 건너뛴다. `[Android-only]`
- AC-3: 업로드 작업은 제약 `NetworkType.UNMETERED`(+ `requireCharging`이면 `setRequiresCharging(true)`)로 실행된다. 작업은 M1의 원본 읽기(`AssetReader`, 위치 EXIF 포함 원본, 메타데이터에 위치 제외)와 `DriveRelayUploader`(재개 가능 업로드, 중복 확인)를 그대로 쓰며, 의존성은 `PicGatherApplication`의 `AppDependencies`에서 받는다(`Configuration.Provider` + `WorkerFactory` 또는 애플리케이션 객체 조회 — 30단계가 고르고 기록). 작업 상태는 WorkManager가 보존하므로 앱 프로세스가 종료되거나 재부팅해도 남은 작업이 처리된다. 성공(업로드됨 또는 이미 올림)하면 최근 기록에 남긴다. `[Android-only]`
- AC-4: 실패 분류: **일시** = 네트워크 오류, 429·5xx 재시도 소진, 403 `rateLimitExceeded`/`userRateLimitExceeded` → `Result.retry()`(WorkManager EXPONENTIAL, 시작 30초). 실행 횟수가 10회에 이르면 더 시도하지 않고 영구 실패로 처리한다. **영구** = 용량 부족(`storageQuotaExceeded`), 원본을 읽을 수 없음(파일 삭제됨·권한 없음), 지원하지 않는 형식, 촬영 시각 없음, 그 밖의 4xx, 예상하지 못한 응답 → `Result.failure()` + 실패 기록(사진 식별자, 파일 이름, 사유, 시각). **인가** = 토큰을 받을 수 없음·401 → AC-5. M1 업로더 내부의 짧은 재시도(3회)는 그대로 둔다. 실패를 성공처럼 기록하거나 표시하지 않는다. `[Android-only]`
- AC-5: 백그라운드에서 Drive 토큰을 받을 수 없으면(`AuthorizationClient`가 동의 화면을 요구 = `hasResolution()`, 또는 401) 해당 작업은 "권한 필요"로 기록하고, 자동 업로드 상태를 "다시 로그인 필요"로 바꾸고, 남은 업로드 작업을 멈춘다(새 작업 실행을 막는다). 알림 권한이 있으면 알림을 띄운다(탭하면 앱 열기). 사용자가 앱에서 다시 로그인하고 Drive 권한을 받으면 상태를 되돌리고, 대기 중이던 사진과 "권한 필요"로 멈춘 사진을 같은 제약으로 다시 예약한다(사용자 조작 없이). `[Android-only]`
- AC-6: 화면에 자동 업로드 영역을 추가한다(M1 업로드 화면 아래, 디자인 시스템 토큰 사용): 켜기·끄기 스위치, "충전 중에만" 스위치, 상태(꺼짐 / 켜짐 / 다시 로그인 필요 / 전체 사진 접근 필요), 대기 수, 진행 중 여부, 최근 성공 몇 건, 실패 목록(파일 이름 + 사유). 실패 항목마다 "다시 시도"를 누르면 같은 제약으로 다시 예약한다. 상태는 WorkManager `WorkInfo` Flow와 SharedPreferences 기록에서 읽는다. `[Android-only]`

## 기술 의사결정

| 항목 | 결정 | 근거 (기존 패턴 / ADR / 사용자 응답) |
|---|---|---|
| 백그라운드 실행 | WorkManager 2.12.0 | 사용자 승인. 조건·재시도·재부팅 보존·content URI 트리거 기본 제공. 가이드 4.2·8.1 계획 |
| 큐 저장 | WorkManager 자체(고유 작업 이름 + 태그) + 최근 성공·실패 기록은 SharedPreferences | 사용자 응답. M1 OOS-8(Room·DataStore 없음), `DeviceIdStore` 선례 |
| 감지 | content URI 트리거(일회성, 매번 재등록) + 6시간 주기 보정 | 사용자 응답. ContentObserver는 프로세스에 묶여 쓰지 않음 (stage 10) |
| 새 사진 기준 | MediaStore에 켠 뒤 추가된 항목. API 30+ generation, 29 `DATE_ADDED`·`_ID`. 촬영 시각은 보지 않음 | stage 10 보수적 제안. 다른 앱에서 받은 옛 사진도 "새로 추가됨"이면 대상 (사용자 응답: 새로 추가된 모든 사진) |
| 포그라운드 서비스 | 쓰지 않음, expedited도 쓰지 않음 | 사용자 응답. expedited는 충전 제약과 함께 못 씀 (stage 10) |
| 재시도 | 일시 실패는 EXPONENTIAL 30초, 최대 10회 실행 후 영구 실패 | 사용자 응답 |
| 코드 위치 | `app` 모듈 `app.picgather.sync` 패키지. M1 코드는 옮기지 않음 | 사용자 응답 |
| 재로그인 후 | 멈춘 큐 자동 재예약 | 사용자 응답 |
| 부분 사진 접근 | 자동 업로드를 켜지 않고 전체 접근 안내 | 사용자 응답 |
| 알림 권한 | 자동 업로드를 켤 때 요청, 거부해도 켜짐 | 사용자 응답 |
| 알림 구현 | `NotificationCompat`(core-ktx에 포함), 채널 1개 | 새 의존성 없음 (stage 10 B-7) |
| 백그라운드 토큰 | M1 `PlayServicesDriveAuthorization.token()`을 워커 스레드에서 호출. `DriveAuthorizationException` → AC-5 | stage 10: 동의 후 `authorize()`는 UI 없이 토큰 반환. 실기기 확인은 OOS-12 |
| 업로드 세션 | 세션 URI 저장 안 함 | OOS-9, 사진은 대부분 작음 |
| 테스트 | Robolectric + work-testing(`TestListenableWorkerBuilder`, `WorkManagerTestInitHelper`/`TestDriver`), Fake 토큰·업로더, MockWebServer. 실제 Drive 호출 금지 | `project.yaml` test_tools, M1 패턴. work-testing의 Robolectric 동작은 30단계에서 확인하고 안 되면 워커 로직을 순수 클래스로 분리해 테스트 |

### 승인된 신규 의존성

| 라이브러리 | 버전 | 필요성 | 검토한 대안 |
|---|---|---|---|
| `androidx.work:work-runtime` | 2.12.0 | 조건부 백그라운드 실행, 재시도, 재부팅 보존, content URI 트리거 | JobScheduler 직접 사용 (직접 구현량·위험 큼) |
| `androidx.work:work-testing` (testImplementation) | 2.12.0 | 워커·제약 테스트 | 워커 로직 분리 후 순수 단위 테스트만 (보조로 병행 가능) |

(`work-runtime-ktx`는 빈 아티팩트라 추가하지 않는다. 전이 의존성 room-runtime·startup-runtime·coroutines는 WorkManager 내부용이며 앱 코드에서 Room을 직접 쓰지 않는다.)

## 계약 변경

없음. Drive 중계 파일 형식은 M1의 `drive-relay-file` 계약 그대로다.

## 권한·플랫폼 제약

| 플랫폼 | 권한 / 설정 | 요청 시점 | 거부 시 동작 |
|---|---|---|---|
| android | `READ_MEDIA_IMAGES`(33+) / `READ_EXTERNAL_STORAGE`(≤32), 부분 접근 `READ_MEDIA_VISUAL_USER_SELECTED`(34+) | 자동 업로드를 켤 때 (M1 흐름 재사용) | 켜지 않음. 부분 접근이면 전체 접근 안내 + 다시 요청·설정 이동 |
| android | `ACCESS_MEDIA_LOCATION` | 같은 시점 | M1과 같이 사유 표시, 켜지 않음 |
| android | `POST_NOTIFICATIONS`(33+), 매니페스트에 새로 선언 | 자동 업로드를 켤 때 | 켜지되 알림 없이 화면 상태로만 알림 |
| android | 매니페스트: WorkManager 수동 초기화를 쓰면 `androidx.startup` WorkManagerInitializer 제거 선언 | — | — |

## 외부 API 정책 확인 결과

stage 10 (2026-12-20) 인용:
- Drive `drive.file`은 비민감 범위, 분당 쿼터·750GB/일 동일. REST API는 일일 요청 상한 없음(쿼터 등급 Standard/Scaled, 2027-04-01 일정). 429·5xx·403 rate limit은 지수 백오프.
- `AuthorizationClient`: 이미 동의한 범위는 이후 `authorize()`가 사용자 상호작용 없이 토큰을 준다. 철회되면 `hasResolution()` → 앱에서 다시 동의해야 함.
- WorkManager 2.12.0: content URI 트리거는 일회성 작업만, 주기 작업과 함께 못 씀. 백오프 기본 EXPONENTIAL 30초, 최소 10초.

## 플랫폼 간 연동 검증 (OOS)

- OOS-12: AC-2~AC-5의 실제 기기 동작(앱 종료 상태 감지, 재부팅, Doze, 실제 토큰·Drive 업로드)은 수동 QA 범위.

## 구현 순서

1. AC-1 (설정·권한: 이후 모든 AC의 전제)
2. AC-2 (감지·BackupFilter·큐 넣기)
3. AC-3 (업로드 워커, M1 업로더 연결)
4. AC-4 (실패 분류·재시도)
5. AC-5 (권한 만료 정지·재개)
6. AC-6 (상태 화면: 앞 단계 상태를 보여 줌)

## 전제 조건 / 가정

- 사용자의 Drive 동의는 M1 화면에서 이미 받았다고 가정한다. 자동 업로드는 로그인한 적이 없으면 켤 수 없게 한다(켜기 시 M1 로그인 상태를 확인하거나, 토큰 획득 실패 시 AC-5 상태가 된다 — 30단계가 단순한 쪽을 고르고 기록).
- 같은 사진의 수동·자동 동시 업로드는 드물다고 보고 막지 않는다(OOS-14). 순차적으로 올리면 Drive sha256 확인이 걸러 낸다.
- 감지 기준점은 단조 증가한다고 보지만, MediaStore 버전이 바뀌면(재색인) 기준점을 다시 잡는다(그 사이 놓친 사진은 OOS-1 과거 백업 범위).
- `ACCESS_MEDIA_LOCATION`·사진 권한이 나중에 철회되면 원본 읽기 실패 = 영구 실패로 기록하고, 상태 화면에 사유를 보인다.

## 미결 사항

없음.
