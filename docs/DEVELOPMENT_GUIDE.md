# PicGather 개발 지침

> Android에서 찍은 사진을 iCloud 사진으로 모으는 앱 (범위: ADR-0008)
> 앱 이름 **PicGather** — 사진을 모아(gather) 함께(together) 본다는 뜻.
> 현재 단계: M0 완료 · 다음: M1

---

## 목차

1. [제품 개요](#1-제품-개요)
2. [아키텍처 원칙과 ADR](#2-아키텍처-원칙과-adr)
3. [외부 API 조사 결과 (2026-11 기준)](#3-외부-api-조사-결과-2026-11-기준)
4. [저장소 구조와 기술 스택](#4-저장소-구조와-기술-스택)
5. [개발 순서 (마일스톤)](#5-개발-순서-마일스톤)
6. [개발 환경 준비](#6-개발-환경-준비)
7. [개발 프로세스 (ai-sdlc 하네스)](#7-개발-프로세스-ai-sdlc-하네스)
8. [검증 모델과 명령어](#8-검증-모델과-명령어)
9. [보안·개인정보·스토어 정책](#9-보안개인정보스토어-정책)

---

## 1. 제품 개요

### 1.1 목표

| 단계 | 목표 |
|---|---|
| 궁극적인 목적 | 모든 사진을 **iCloud 사진**에서 관리한다 |
| 1차 | Android에서 찍은 사진을 **iCloud 사진 보관함**에 자동으로 넣는다. 중계지는 사용자 Google Drive이고, iCloud 저장을 확인하면 Drive 사본을 지운다 |
| 수익화 | 기능 중심 구독 (Free / Pro) |

다중 클라우드 백업, 양방향 통합 보관, 앨범 기반 기능은 **보류**했습니다 (ADR-0008, [5.1절](#51-보류한-기능-adr-0008)).

### 1.2 핵심 사실 (설계의 전제)

- iCloud 사진에 사진을 넣는 공식 경로는 iOS/macOS의 `PHPhotoLibrary`뿐입니다. 그래서 **iOS 동반 앱이 필수**입니다.
- CloudKit은 앱 자신의 컨테이너에만 접근할 수 있고, 사용자의 iCloud 사진 보관함에는 접근할 수 없습니다.
- 따라서 사용자에게 **iPhone 또는 iPad**와 PicGather iOS 앱이 필요합니다. Android 사진은 사용자 Google Drive를 거쳐 iOS 앱이 받습니다 (ADR-0008).
- icloud.com 비공개 API는 약관, 계정 잠금, 스토어 심사 측면에서 위험합니다. **제품에서는 사용하지 않습니다** (ADR-0002).

---

## 2. 아키텍처 원칙과 ADR

### 2.1 구조: 제어 서버 + BYOC(사용자 본인 클라우드)

```
            ┌──────── 제어(Control) 서버 (Firebase) ────────┐
            │ 계정 · 기기 목록 · 동기화 상태/해시 · FCM 푸시    │
            │ 구독 상태 검증 (RevenueCat 웹훅)                │
            └───────▲──────────────────────▲────────────────┘
                    │ 메타데이터만            │
   [Android 앱] ────┘                      └──── [iOS 앱]
       │ ① 원본 업로드                 ② 다운로드 · ④ 사본 삭제 │
       └──────▶ 사용자 Google Drive (중계) ◀────────────┤
                                                    ▼ ③ 저장
                                          PHPhotoLibrary → iCloud 사진
```

**원칙**

1. **사진 원본은 서버를 거치지 않습니다.** 서버에는 메타데이터(해시, 상태, 기기 정보)만 둡니다. 사용자가 늘어도 서버 비용이 거의 늘지 않습니다.
2. **중계지는 사용자 Google Drive 하나입니다.** 다중 클라우드 추상화는 만들지 않고, 테스트에서 Fake를 끼울 수 있을 만큼만 인터페이스로 감쌉니다 (ADR-0008).
3. **Drive는 거쳐 가는 곳입니다.** Android는 Drive에 올리기만 하고, iOS 앱이 받아서 `PHPhotoLibrary`에 저장합니다. 저장을 확인하면 iOS 앱이 Drive 사본을 지웁니다.
4. **원본 소스는 Android 기기의 로컬 보관함**(`MediaStore`)입니다. Google Photos는 읽기 소스로 쓸 수 없습니다 (3장 참조).
5. **중복 판단은 콘텐츠 해시(SHA-256)** 로 합니다. 파일명이나 경로로 판단하지 않습니다.
6. **EXIF와 촬영일을 보존합니다.** 재인코딩을 금지합니다. 포맷 변환이 필요하면 명시적인 기능으로 만듭니다.

### 2.2 ADR 목록 (원문: `docs/adr/`)

| ADR | 결정 | 근거 |
|---|---|---|
| ADR-0001 | 제어 서버 + BYOC 구조. 원본은 클라이언트가 직접 전송 (단기 중계 저장소는 ADR-0008로 철회) | 수익 구조(낮은 원가), 서버에 사진을 두지 않음 |
| ADR-0002 | 제품에서 icloud.com 비공개 API를 쓰지 않음 | 약관, 2FA/ADP, 잦은 변경, 심사 거절 위험 |
| ADR-0003 | Google Drive는 `drive.file` 범위만 사용 | 비민감 범위라서 제한 범위 심사와 CASA가 필요 없음 |
| ADR-0004 | 제어 서버는 Firebase(Auth, Firestore, FCM, Cloud Functions/TypeScript) | 1인 개발, 운영 부담 최소화 |
| ADR-0005 | 모노레포(`android/`, `ios/`, `backend/`, `contracts/`) | 플랫폼 간 계약(contracts)을 한 커밋에서 관리 |
| ADR-0006 | 플랫폼 간 데이터 계약은 `contracts/`의 JSON Schema가 단일 출처(source of truth) | cross-boundary 중복 방지 |
| ADR-0007 | 상위 `04.AppProject` 공통 하네스의 2-Phase 흐름은 적용하지 않음 (`phase: exempt`). 공통 개발 원칙·AI-SDLC 프로세스는 따름 | iOS 네이티브(ADR-0002)·Firebase(ADR-0004)가 처음부터 필요 |
| ADR-0008 | 제품 범위를 "Android 사진 → iCloud 사진"으로 한정. 중계지는 사용자 Google Drive, 저장 확인 후 사본 삭제. 다중 클라우드·양방향·앨범 기능은 보류 | 궁극적인 목적(모든 사진을 iCloud에서 관리)에 집중 |

---

## 3. 외부 API 조사 결과 (2026-11 기준)

> 1차에서 쓰는 것은 **Google Drive(중계)와 iCloud 사진**뿐입니다. 나머지는 보류한 기능을 위한 조사 기록입니다 (ADR-0008).
>
> 정책은 자주 바뀝니다. 각 Provider 작업(workitem)을 시작할 때 **하네스 stage 10에서 공식 문서를 다시 확인**하고, 결과를 `docs/providers/<name>.md`에 갱신합니다.

| 대상 | 공식 API | 인증 | 핵심 제약 | 판단 |
|---|---|---|---|---|
| Google Drive | ○ | OAuth, `drive.file` | `drive.file`은 비민감 범위. 전체 Drive(`drive`, `drive.readonly`)는 제한 범위라서 심사가 필요하고, 서버 저장·전송 시 보안 평가(CASA)까지 받아야 함. 기존 파일을 고르게 하려면 Picker가 필요한데, Android용 Picker가 마땅치 않다는 2024년 제보가 있음 | ✅ iCloud 중계지 (유일). Android·iOS OAuth 클라이언트는 같은 Cloud 프로젝트에 둔다 (`drive.file` 접근은 프로젝트 단위로 공유될 가능성이 높음, 실험으로 확정 — `docs/providers/google-drive.md`) |
| Google Photos | △ | OAuth | 2025-03-31부터 Library API는 앱이 만든 콘텐츠만 읽고 관리 가능. readonly·sharing 범위 제거. 업로드와 앨범 생성은 그대로 가능. 사용자 라이브러리 선택은 Picker API로만 | ⏸ 보류 (ADR-0008) |
| Dropbox | ○ | OAuth | 사용자 50명을 넘기려면 Production 승인 필요 | ⏸ 보류 (ADR-0008) |
| OneDrive | ○ | OAuth (Microsoft Graph) | — | ⏸ 보류 (ADR-0008) |
| 네이버 MYBOX | △ | **개인 액세스 토큰(PAT)** | 2026-08 Open API 공개로 추정(developers.mybox.naver.com). PAT는 사용자가 웹에서 직접 발급하며 최대 180일, 계정당 5개. 요금제별 호출 한도 있음. 암호·공유 폴더 접근 불가. 업로드 바이트 전송 단계가 공식 문서에 없다는 서드파티 보고. **공식 문서는 아직 직접 확인 못 함** | ⏸ 보류 (ADR-0008) |
| iCloud 사진 | ✗ (Apple 기기 밖) | — | iOS `PHPhotoLibrary`를 거쳐서만 가능 | ✅ iOS 동반 앱으로 처리 |

출처: [Google Photos API 변경](https://developers.googleblog.com/en/google-photos-picker-api-launch-and-library-api-updates/), [Drive 범위 선택](https://developers.google.com/workspace/drive/api/guides/api-specific-auth), [MYBOX PHP SDK(서드파티)](https://packagist.org/packages/minhyung/mybox), [RaiDrive MYBOX 문서](https://docs.raidrive.com/gui/storage/personal/naver-mybox/)

---

## 4. 저장소 구조와 기술 스택

### 4.1 모노레포 구조

```
PicGather/
├── CLAUDE.md                 # AI 가이드 (규칙, 검증 명령, 하네스 진입점)
├── docs/
│   ├── DEVELOPMENT_GUIDE.md  # 이 문서
│   ├── TODO.md               # 미해결 확인 항목
│   ├── adr/                  # 결정 기록
│   └── providers/            # 클라우드별 정책·제약 메모
├── contracts/                # 플랫폼 간 데이터 계약 — 단일 출처 (ADR-0006)
│   ├── schemas/              # <name>.schema.json (JSON Schema 2020-12)
│   ├── fixtures/<name>/      # 예시 데이터. 각 플랫폼 왕복 테스트가 사용
│   └── scripts/validate.mjs  # 모든 fixture를 스키마로 검증
├── android/                  # Kotlin / Compose, Gradle 멀티모듈
├── ios/
│   ├── project.yml           # XcodeGen 정의 (PicGather.xcodeproj는 생성물, git 제외)
│   ├── PicGather/            # 앱 타깃 (App/, Tests/)
│   ├── PicGatherKit/         # SPM 패키지 (PicGatherCore, DesignSystem)
│   └── scripts/check.sh      # iOS 검증 스크립트
├── backend/                  # Firebase 설정·Firestore 규칙
│   └── functions/            # Cloud Functions (TypeScript)
├── ai-sdlc/                  # 개발 하네스 (7장). 공통 파일 + project.yaml + policies/picgather-rules.yaml
└── .claude/skills/           # 하네스 진입점 skill 2개 (ai-sdlc/skills로의 심볼릭 링크)
```

### 4.2 기술 스택

| 영역 | Android | iOS | Backend |
|---|---|---|---|
| 언어 | Kotlin 2.4 | Swift 6 | TypeScript (Node 22) |
| UI | Jetpack Compose + Material 3 | SwiftUI | — |
| DI | 수동 주입 (`AppDependencies`, Hilt 보류) | 생성자 주입 | — |
| 비동기 | Coroutines / Flow | async/await | — |
| 백그라운드 | WorkManager (content URI 트리거 + 주기 보정, 포그라운드 서비스 없음) | BGTaskScheduler, 무음 푸시 | Cloud Functions 트리거 |
| 로컬 저장 | SharedPreferences (Room·DataStore는 필요해지면 검토) | SwiftData 또는 SQLite | Firestore |
| 네트워크 | OkHttp (Drive REST 직접 호출) | URLSession | — |
| 사진 접근 | `MediaStore`, `READ_MEDIA_IMAGES`(Play 정책상 제한 권한, 출시 때 선언), `ACCESS_MEDIA_LOCATION`, Android 14 부분 접근(자동 업로드는 전체 접근 필요) | PhotoKit (`PHPhotoLibrary`) | — |
| 직렬화 (계약) | kotlinx.serialization | Codable | 수동 파서 (`src/contracts/`) |
| 테스트 | JUnit4 + Robolectric + coroutines-test, MockWebServer, work-testing (MockK·Turbine은 카탈로그에만) | Swift Testing + `URLProtocol` stub | Vitest + Firebase Emulator (`@firebase/rules-unit-testing`) |
| 정적 분석 | Spotless(ktlint) + detekt(+ Compose 규칙) + Android Lint | SwiftLint | ESLint (typescript-eslint) |
| 결제 | Play Billing (RevenueCat) | StoreKit 2 (RevenueCat) | RevenueCat 웹훅 |

Android 빌드 도구·SDK 버전은 `android/README.md`와 `android/gradle/libs.versions.toml`이 기준입니다.

### 4.3 모듈 구성

**Android** (✅ 존재 · ⏳ 예정)

```
android/
├── app/                 ✅ 앱 진입점 + 기능 패키지 auth·photos·upload·sync(자동 업로드 워커·큐)·ui
├── core/model/          ✅ 도메인·계약 모델 (순수 Kotlin)
├── core/designsystem/   ✅ 테마·토큰 (Location-of-Truth). 공통 컴포넌트는 아직 없음
├── core/testing/        ✅ 테스트 지원 (ContractFixtures)
├── core/media/          ✅ 원본 읽기, SHA-256, 촬영 시각(EXIF), 기기 ID (M1)
├── provider/gdrive/     ✅ Google Drive 중계 (M1). 다중 클라우드용 공통 모듈은 만들지 않음 (ADR-0008)
├── core/sync/           ⏳ 필요해지면 app/sync를 분리 (M1.5는 app 안에 둠)
├── core/data/           ⏳ Room·Repository가 필요해지면
└── feature/{onboarding,settings,status}/  ⏳
```

모듈을 추가하면 `android/settings.gradle.kts`와 루트 `unitTest` 태스크(`android/build.gradle.kts`)에 함께 등록합니다.

**iOS** — `PicGatherKit`: `PicGatherCore` ✅, `DesignSystem` ✅, 이후 `Media`, `Sync`, `Providers/GDrive`, `Testing` ⏳. 앱 타깃(`ios/PicGather/`, iOS 17+, 번들 ID `app.picgather`) ✅ — 프로젝트 파일은 `xcodegen generate`로 만듭니다.

---

## 5. 개발 순서 (마일스톤)

각 마일스톤은 하나 이상의 **workitem**(7장)으로 진행합니다. 표의 `slug`는 workitem 이름 제안입니다.

| M | 목표 | workitem slug (제안) | 대상(target) | 완료 기준 |
|---|---|---|---|---|
| **M0** ✅ | 모노레포·하네스 골격 | — | 전체 | 완료. 모든 플랫폼의 검증 명령 통과, ADR 0001~0006. 미확인 항목은 `docs/TODO.md` |
| **M1** ✅ | Android: Google Drive 중계 업로드 | `android-gdrive-upload` (Grill에서 로그인·업로드로 나눌 수 있음) | android | `drive.file` 로그인, 사진 1장 원본 업로드, 해시 중복 방지, EXIF 보존 (Fake와 MockWebServer로 검증). Android OAuth 클라이언트는 iOS와 같은 Cloud 프로젝트에 만든다 |
| **M1.5** ✅ | Android: 새 사진 감지 + 백그라운드 큐 | `android-media-watch-queue` | android | `MediaStore` 변경 감지 → WorkManager 업로드, 재시도·제약(Wi-Fi, 충전) |
| **M2** | 제어 서버 | `backend-control-plane` | backend, contracts | Auth, devices/assets/syncJobs 스키마, 보안 규칙 테스트, FCM 발송 함수 (Emulator로 검증) |
| **M3** | iOS 동반 앱: Drive에서 받아 iCloud 사진에 저장 | `ios-relay-to-photos` | ios | 착수 전 클라이언트 간 Drive 접근 실험 (`docs/TODO.md` 6번). 푸시 수신 → Drive 다운로드 → `PHPhotoLibrary` 저장 → 저장 확인 후 Drive 사본 삭제 → 상태 보고 (stub으로 검증) |
| **M4** | 플랫폼 간 통합 수동 QA | (workitem 아님, 체크리스트) | — | 실기기에서 Android 촬영 → iPhone 사진 앱에 표시 (OOS 통합 검증 항목 일괄 확인) |
| **M5** | 구독 결제 | `billing-subscription` | android, ios, backend | Free/Pro 권한 게이트, RevenueCat 웹훅 → Firestore 권한 반영 |

### 5.1 보류한 기능 (ADR-0008)

1차 목적(모든 사진을 iCloud 사진에서 관리)과 직접 관련이 없어 로드맵에서 뺐습니다. 되살리려면 새 ADR을 쓰고 마일스톤에 다시 넣습니다.

| 기능 | 기존 위치 | 남겨 둔 자료 |
|---|---|---|
| 다중 클라우드 백업 (Google Photos, Dropbox, OneDrive, 네이버 MYBOX) | 기존 2차, M5 | 3장 표, `docs/providers/` |
| 양방향 통합 보관 (iOS 사진 → 사용자가 고른 클라우드, 통합 타임라인) | 기존 3차, M7 | — |
| 앨범 기반 선택 백업 | 기존 4차, M8 | 아래 설계 메모 |
| 날짜·위치 기반 자동 앨범 | 기존 4차, M9 | 아래 설계 메모 |
| 자체 단기 중계 저장소 (TTL 7일) | ADR-0001 선택 기능 | — |

아래 앨범 기능 메모는 보류 상태로 남겨 둔 설계 자료입니다. 기존 계획(여러 클라우드 대상) 기준으로 쓰였으므로, 되살릴 때 iCloud 기준으로 다시 검토합니다.

**(보류) 앨범 기반 선택 백업**

목적: 캡처, 영수증, 임시로 찍은 사진까지 클라우드에 올라가지 않게, **사용자가 앨범으로 정리한 사진만** 백업합니다.

| 항목 | 메모 |
|---|---|
| "앨범"의 정의 | 플랫폼마다 다릅니다. iOS는 사용자 앨범(`PHAssetCollection`)이 있지만, Android에는 기기 전체 공통 앨범 개념이 없고 폴더(`MediaStore`의 `BUCKET_ID`/`RELATIVE_PATH`)뿐입니다. Google 포토 앱의 앨범은 API로 읽을 수 없습니다 (3장 Google Photos 참조). |
| 권장 방향 | **PicGather 자체 앨범**(앱 로컬 DB에 저장)을 기본으로 하고, iOS 사용자 앨범과 Android 폴더는 "가져오기·연결" 소스로 지원합니다. 플랫폼마다 동작이 같아지고, 기기 간 앨범 공유(보류한 양방향 통합)와도 연결됩니다. |
| 백업 규칙 | 백업 모드를 둡니다: ① 전체 ② 선택한 앨범만(기본 권장) ③ 전체에서 제외 규칙 적용. 앨범에서 빠진 사진을 클라우드에서도 지울지는 별도 결정이 필요합니다 (기본값: 지우지 않음). |
| 보조 필터 | 앨범 모드와 별개로 "스크린샷 제외" 토글. iOS는 `PHAssetMediaSubtype.photoScreenshot`, Android는 `Screenshots` 폴더(`RELATIVE_PATH`)로 판별합니다. |
| 계약 | `contracts/`에 `album.schema.json`(앨범 ID, 이름, 생성 방식 manual/auto/imported, 멤버 해시 목록)을 추가하고 `asset`과의 관계를 정의합니다. |
| 선행 준비 | **M1.5(업로드 큐)를 만들 때 "백업 대상 판정"을 `BackupFilter` 같은 별도 단계로 분리**해 두면, 이 기능을 되살릴 때 큐를 다시 짜지 않고 앨범 필터만 추가할 수 있습니다. |
| 요금제 | 앨범 선택 백업은 Free에서도 1개 앨범, Pro는 무제한 같은 구분이 가능합니다 (구독 결제 마일스톤에서 확정). |

**(보류) 자동 앨범 생성 (메타데이터 기반)**

목적: 촬영 날짜와 위경도로 "여행", "행사" 같은 묶음을 찾아 앨범을 **제안**합니다. 사용자가 확인해야 생성합니다.

| 항목 | 메모 |
|---|---|
| 입력 메타데이터 | 촬영 시각(EXIF `DateTimeOriginal`, 없으면 `MediaStore.DATE_TAKEN`·`PHAsset.creationDate`), 위경도(EXIF GPS, `PHAsset.location`) |
| 묶는 방법 (초안) | ① 시간 간격으로 1차 분할(예: 사진 사이가 몇 시간 이상 비면 끊기) ② 위치 군집으로 2차 분할(거리 기반) ③ 평소 위치(집, 회사)에서 멀리 떨어진 묶음을 "여행" 후보로 우선 제안. 기준값은 설정으로 조정 가능하게 둡니다. |
| 앨범 이름 | 기기 내 역지오코딩(Android `Geocoder`, iOS `CLGeocoder`)으로 "2026-11 제주" 같은 이름을 제안합니다. 지오코딩이 안 되면 날짜만 씁니다. |
| 개인정보 (필수) | 위치 정보는 **기기 안에서만** 처리하고, 서버(Firestore)에는 위경도나 지명을 저장하지 않습니다 (ADR-0001, 9장). 서버에는 앨범 ID와 해시 목록만 둡니다. |
| 권한 | Android는 EXIF 위치를 읽으려면 `ACCESS_MEDIA_LOCATION`이 필요합니다. 위치 없는 사진은 날짜 기준으로만 묶습니다. |
| 실행 시점 | 새 사진이 쌓였을 때 백그라운드에서 계산하고(WorkManager, BGProcessingTask), 결과는 알림 또는 앱 안 제안 카드로 보여 줍니다. |
| 테스트 | 묶는 알고리즘은 순수 함수로 만들고, 가짜 메타데이터 목록(fixture)으로 단위 테스트합니다. 실사진이나 실제 위치 데이터는 fixture에 쓰지 않습니다. |
| 확장 여지 | 이후 얼굴·장면 인식(기기 내 ML)으로 넓힐 수 있지만, 생체 정보 성격이라 별도 정책 검토가 필요합니다 (이 기능 범위 밖). |

### 5.2 수익화 플랜 초안 (M5 Grill에서 확정)

| 플랜 | 내용 |
|---|---|
| Free | 수동 업로드, 월간 업로드 수 제한 |
| Pro | 백그라운드 자동 동기화, 원본·동영상, 여러 Android 기기 |

---

## 6. 개발 환경 준비

| 도구 | 용도 | 비고 |
|---|---|---|
| JDK 21 | Android 빌드 | `JAVA_HOME`이 JDK 21을 가리켜야 함 (Android Studio 내장 JBR 사용 가능) |
| Android SDK | Android 빌드 | `compileSdk` 플랫폼 설치 (`android/README.md` 참조). `android/local.properties`에 `sdk.dir` 지정 (git 제외) |
| Node.js 22 이상 | backend, contracts | `backend/functions`, `contracts`에서 각각 `npm install` |
| Xcode | iOS 앱 빌드·시뮬레이터, SwiftLint 실행 | `xcode-select`가 Command Line Tools를 가리켜도 `/Applications/Xcode.app`이 있으면 `check.sh`가 자동으로 사용. 없으면 `PicGatherKit`만 검증 |
| iOS 시뮬레이터 런타임 | 앱 테스트 | `xcodebuild -downloadPlatform iOS` (용량 큼). 없으면 `check.sh`가 앱을 컴파일만 하고 경고 |
| SwiftLint | iOS lint | 필수 (`brew install swiftlint`). 없으면 `check.sh` 실패 |
| XcodeGen | iOS 프로젝트 생성 | 필수 (`brew install xcodegen`) |
| Firebase CLI | Emulator 테스트 | `backend/functions`의 개발 의존성(`firebase-tools`)으로 함께 설치됨. 전역 설치·로그인 불필요 (`demo-` 프로젝트 ID) |
| JDK | Firestore Emulator | Emulator가 Java로 실행됨. 첫 실행 때 Emulator jar를 자동으로 내려받음 |
| Claude Code | 하네스 실행 | 저장소 루트에서 실행해야 `.claude/skills/`가 인식됨 |

처음 받은 뒤 확인 순서:

```bash
cd contracts && npm install && npm run validate
```

```bash
cd backend/functions && npm install && npm run lint && npm run typecheck && npm test && npm run build && npm run test:emulator
```

```bash
cd ios && ./scripts/check.sh
```

```bash
cd android && ./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug
```

---

## 7. 개발 프로세스 (ai-sdlc 하네스)

기능 개발은 `ai-sdlc/` 하네스로 진행합니다. 사람이 쓰는 문서는 PRD 하나이고, 사람이 개입하는 구간은 Grill(질의응답)뿐입니다.
하네스는 `04.AppProject` 공통 하네스(`../00.TEMPLATE/ai-sdlc/`, 규칙 요약은 `../CLAUDE.md` "AI-SDLC 개발 프로세스")를 복사해 쓰고, PicGather 고유 값만 따로 둡니다 (ADR-0007).

| 파일 | 내용 | 여기서 수정 |
|---|---|---|
| `ai-sdlc/skills/`, `templates/`, `policies/ai-behavior.yaml`, `policies/gates.yaml` | 공통 지시문·원칙·gate·템플릿 | 하지 않음. 공통 원본에 먼저 반영 후 복사 (`ai-sdlc/README.md`) |
| `ai-sdlc/project.yaml` | 플랫폼(android, ios, backend)별 경로·태그·검증 명령·테스트 도구·디자인 시스템·Location-of-Truth, `contracts/`, Phase 예외 범위 | 함 |
| `ai-sdlc/policies/picgather-rules.yaml` | BYOC·사진 개인정보, iCloud 공개 API만, Drive 범위, contracts JSON Schema, Grill 추가 질문(요금제·미디어 등), PicGather 전용 gate | 함 |

### 7.1 흐름

```
사용자: ai-sdlc/workitems/<slug>/prd.md 작성
   ▼
10 codebase-understanding [자율]  → codebase-summary.md
   AI 가이드·docs·ADR·contracts·플랫폼 제약·외부 API 정책 재확인
   ▼
20 grill [대화형 — 유일한 사람 개입]  → refined-prd.md
   배치 질문으로 AC 확정, 플랫폼 분리, 계약 정의, 구현 순서 합의
   ▼
30 tdd [자율]  → impl-report.md + 코드
   AC 단위 RED→GREEN→REFACTOR, Search-Before-Create, 실네트워크 금지
   ▼
40 final-verify [자율]  → verify-report.md
   플랫폼별 lint + 컴파일 + 테스트 + 빌드 + 비밀값·skip 검사
   ├─ PASS → done
   └─ FAIL → 30 회귀 (최대 3회, 이후 blocked)
```

### 7.2 사용법

```text
1) "<slug> workitem 만들어줘"              → ai-sdlc-create-workitem
2) ai-sdlc/workitems/<slug>/prd.md 작성   (범위 외 빈칸 금지)
3) "workitems/<slug> 파이프라인 실행해줘"  → ai-sdlc-pipeline
4) Grill 질문에 답변 → 자동 진행 → verify-report.md 확인
```

### 7.3 핵심 규칙

| 규칙 | 내용 |
|---|---|
| AC 플랫폼 태그 | 모든 AC에 `[Contracts]` / `[Backend-only]` / `[Android-only]` / `[iOS-only]` 중 하나 |
| 플랫폼 분리 | 두 플랫폼 이상이 관여하면 계약 AC를 먼저 만들고 플랫폼별 AC로 나눔. 실연동·실기기 확인은 `OOS-*`(수동 QA) |
| 구현 순서 | 기본 `[Contracts]` → `[Backend-only]` → 앱 |
| Search-Before-Create | 새 코드 작성 전 카탈로그 → 같은 플랫폼 → 다른 플랫폼·contracts 검색. 결과를 impl-report.md에 기록 |
| Phase 범위 | 2-Phase 대신 `project.yaml`의 `phase_exemption.scope`로 점검. 새 플랫폼·서버 스택 추가는 새 ADR 필요 |
| 차단 기준 | `ai-sdlc/policies/gates.yaml` + `picgather-rules.yaml`의 gate (deterministic = 차단, advisory = 경고) |
| 행동 원칙 | `ai-sdlc/policies/ai-behavior.yaml` + `picgather-rules.yaml` |
| 커밋 | 파이프라인은 커밋하지 않음. 사용자가 요청할 때만 |

---

## 8. 검증 모델과 명령어

### 8.1 검증 범위

자동 검증은 **실기기 E2E, 플랫폼 간 실연동, 실제 클라우드 API 호출을 하지 않습니다.** 이 항목들은 `OOS-*`로 기록하고 M4 같은 수동 QA에 넘깁니다.

| 플랫폼 | 자동 검증 | 수동·선택 |
|---|---|---|
| Android | Spotless/ktlint, detekt, Android Lint, Kotlin 컴파일, JVM 단위·통합 테스트(Robolectric, MockWebServer, work-testing), `assembleDebug` | 계측 테스트(`connectedAndroidTest`), 실기기 백그라운드 동작 |
| iOS | SwiftLint, Swift 컴파일, `swift test`, 시뮬레이터 `xcodebuild test` (앱 스모크 테스트) | UI 테스트, 실기기 BGTask·푸시 |
| Backend | ESLint, `tsc --noEmit`, Vitest, Firebase Emulator 보안 규칙 테스트, 빌드 | 실 프로젝트 배포 smoke |
| Contracts | 스키마별 fixture 검증 (fixture 없는 스키마는 실패) | — |

### 8.2 명령어

| 플랫폼 (실행 위치) | 명령 |
|---|---|
| Android (`android/`) | `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` |
| iOS (`ios/`) | `./scripts/check.sh` — swiftlint → `swift build`/`swift test` → `xcodegen generate` → `xcodebuild test` (시뮬레이터는 `IOS_SIMULATOR`로 지정 가능) |
| Backend (`backend/functions/`) | `npm run lint && npm run typecheck && npm test && npm run build && npm run test:emulator` |
| Contracts (`contracts/`) | `npm run validate` |

- Backend의 `npm test`는 Emulator 없이 도는 빠른 단위 테스트(`test/`), `npm run test:emulator`는 Firestore Emulator를 띄워 보안 규칙을 검사하는 테스트(`test-emulator/`)입니다. 규칙을 바꾸면 같은 작업에서 `test-emulator/`의 테스트도 함께 고칩니다.
- `unitTest`는 모든 모듈의 단위 테스트를 묶은 루트 태스크입니다 (Android 모듈은 `testDebugUnitTest`, 순수 Kotlin 모듈은 `test`).
- Gradle·xcodebuild처럼 오래 걸리는 명령은 백그라운드로 실행해도 됩니다.

### 8.3 테스트 원칙

1. **실네트워크 금지**: 단위·통합 테스트에서 실제 Google Drive, Firebase 프로젝트를 호출하지 않습니다. Fake 중계지(Drive), MockWebServer, `URLProtocol` stub, Emulator를 씁니다.
2. **기록된 응답(fixture)** 은 `core/testing/fixtures/`(Android)와 `Testing/Fixtures/`(iOS)에 두고, 토큰과 개인정보는 마스킹합니다.
3. **공개 인터페이스로 검증**합니다. 예: `UploadWorker`를 실행했을 때 Provider에 올바른 바이트와 메타데이터가 전달되는가.
4. **플랫폼 경계는 계약 테스트로 맞춥니다.** 각 플랫폼은 같은 `contracts/` fixture를 직렬화·역직렬화하는 테스트를 가집니다. 실제 연동 대신 이 방식으로 일관성을 보장합니다.

---

## 9. 보안·개인정보·스토어 정책

| 항목 | 규칙 |
|---|---|
| 토큰 저장 | Android: 앱이 토큰을 저장하지 않습니다. `AuthorizationClient`가 매번 토큰을 주고 캐시도 관리합니다. 직접 저장해야 하는 비밀값이 생기면 Keystore 기반 암호화를 쓰고, Jetpack Security(`EncryptedSharedPreferences`)는 deprecated이므로 최신 권장안을 확인합니다. iOS: Keychain |
| 커밋 금지 | OAuth client secret, `google-services.json`/`GoogleService-Info.plist`의 운영 값, 토큰, 테스트 계정 비밀번호, 실사진. `.gitignore`와 pre-commit 검사로 막습니다 |
| 권한 최소화 | Android는 필요한 미디어 권한만 요청하고, 위치 EXIF가 필요할 때만 `ACCESS_MEDIA_LOCATION`을 요청합니다. iOS는 가능하면 "추가 전용(add-only)" 사진 권한부터 시작합니다 |
| 서버 데이터 | 사진 원본과 썸네일은 저장하지 않습니다(BYOC). 메타데이터에도 위치 정보는 넣지 않습니다 |
| Drive 중계 사본 | iOS 앱이 iCloud 저장을 확인한 뒤 바로 삭제합니다. 앱이 만든 파일만 다룹니다(`drive.file`). 삭제가 실패하면 재시도하고 상태로 드러냅니다 (조용히 남기지 않음) |
| 스토어 | Play 데이터 보안(Data safety), App Store 개인정보 라벨, 개인정보처리방침 URL, 구독 해지 안내 |
| 외부 API 정책 | Provider별 약관, 브랜드 가이드, 쿼터를 `docs/providers/`에 기록합니다. 범위를 바꿀 때는 ADR을 새로 작성합니다 |
