# PicGather 개발 지침

> Android ↔ iOS 사진 동기화 + 다중 클라우드 백업 앱
> 작성일: 2026-11-19 · 상태: M0 골격 완료 (후속 확인 항목은 `docs/TODO.md`)
> 앱 이름: **PicGather** (2026-11-19 확정) — 사진을 모아(gather) 함께(together) 본다는 뜻.
> 같은 폴더의 `AnD/`(icloud.com 비공개 API를 쓰는 개인용 PoC)와는 **별개 프로젝트**입니다.

---

## 목차

1. [제품 개요](#1-제품-개요)
2. [아키텍처 원칙과 초기 ADR](#2-아키텍처-원칙과-초기-adr)
3. [외부 API 조사 결과 (2026-11 기준)](#3-외부-api-조사-결과-2026-11-기준)
4. [저장소 구조와 기술 스택](#4-저장소-구조와-기술-스택)
5. [개발 순서 (마일스톤)](#5-개발-순서-마일스톤)
6. [AI SDLC 하네스 (Claude Code용 변환본)](#6-ai-sdlc-하네스-claude-code용-변환본)
7. [검증 모델과 명령어](#7-검증-모델과-명령어)
8. [보안·개인정보·스토어 정책](#8-보안개인정보스토어-정책)
9. [부록 A — 하네스 파일 원문](#부록-a--하네스-파일-원문)
10. [부록 B — 원본 하네스 대비 변경점](#부록-b--원본-하네스-대비-변경점)

---

## 1. 제품 개요

### 1.1 목표

| 단계 | 목표 |
|---|---|
| 1차 | Android에서 찍은 사진을 **iCloud 사진 보관함**에 자동으로 넣는다 |
| 2차 | Google Drive / Google Photos / Dropbox / OneDrive / (조건부) 네이버 MYBOX로 백업 대상을 확장한다 |
| 3차 | iOS와 Android에서 찍은 사진을 **한곳(사용자가 고른 클라우드)** 에 통합 보관한다 (양방향) |
| 4차 | **앨범 기반 선택 백업**(정리한 사진만 올림)과 **날짜·위치 기반 자동 앨범 생성** |
| 수익화 | 기능 중심 구독 (Free / Pro) |

### 1.2 핵심 사실 (설계의 전제)

- iCloud 사진에 사진을 넣는 공식 경로는 iOS/macOS의 `PHPhotoLibrary`뿐입니다. 그래서 **iOS 동반 앱이 필수**입니다.
- CloudKit은 앱 자신의 컨테이너에만 접근할 수 있고, 사용자의 iCloud 사진 보관함에는 접근할 수 없습니다.
- icloud.com 비공개 API는 약관, 계정 잠금, 스토어 심사 측면에서 위험합니다. **제품에서는 사용하지 않습니다** (ADR-0002).

---

## 2. 아키텍처 원칙과 초기 ADR

### 2.1 구조: 제어 서버 + BYOC(사용자 본인 클라우드)

```
            ┌──────── 제어(Control) 서버 (Firebase) ────────┐
            │ 계정 · 기기 목록 · 동기화 상태/해시 · FCM 푸시    │
            │ 구독 상태 검증 (RevenueCat 웹훅)                │
            └───────▲──────────────────────▲────────────────┘
                    │ 메타데이터만            │
   [Android 앱] ────┘                      └──── [iOS 앱]
       │  사진 원본은 클라이언트가 직접 전송          │
       ├──▶ Google Drive / Dropbox / OneDrive ──▶ (iOS 앱이 내려받음)
       │                                            │
       └──▶ 단기 중계 저장소 (선택, TTL 7일) ─────────┘
                                                    ▼
                                          PHPhotoLibrary → iCloud 사진
```

**원칙**

1. **사진 원본은 서버를 거치지 않습니다.** 서버에는 메타데이터(해시, 상태, 기기 정보)만 둡니다. 사용자가 늘어도 서버 비용이 거의 늘지 않습니다.
2. **클라우드는 어댑터로 추상화합니다.** `CloudProvider` 인터페이스(`upload`, `list`, `download`, `delete`)를 두고, 클라우드마다 구현체를 하나씩 추가합니다.
3. **iCloud는 특수한 Provider입니다.** Android는 중계지(사용자의 Drive 등)에 올리기만 하고, iOS 앱이 받아서 `PHPhotoLibrary`에 저장합니다.
4. **원본 소스는 기기의 로컬 보관함**(Android `MediaStore`, iOS PhotoKit)입니다. Google Photos는 읽기 소스로 쓸 수 없습니다 (3장 참조).
5. **중복 판단은 콘텐츠 해시(SHA-256)** 로 합니다. 파일명이나 경로로 판단하지 않습니다.
6. **EXIF와 촬영일을 보존합니다.** 재인코딩을 금지합니다. 포맷 변환이 필요하면 명시적인 기능으로 만듭니다.

### 2.2 초기 ADR (M0에서 `docs/adr/`에 파일로 생성)

| ADR | 결정 | 근거 |
|---|---|---|
| ADR-0001 | 제어 서버 + BYOC 구조. 원본은 클라이언트가 직접 전송 | 다중 클라우드 확장과 수익 구조(낮은 원가) |
| ADR-0002 | 제품에서 icloud.com 비공개 API를 쓰지 않음 | 약관, 2FA/ADP, 잦은 변경, 심사 거절 위험 |
| ADR-0003 | Google Drive는 `drive.file` 범위만 사용 | 비민감 범위라서 제한 범위 심사와 CASA가 필요 없음 |
| ADR-0004 | 제어 서버는 Firebase(Auth, Firestore, FCM, Cloud Functions/TypeScript) | 1인 개발, 운영 부담 최소화 |
| ADR-0005 | 모노레포(`android/`, `ios/`, `backend/`, `contracts/`) | 플랫폼 간 계약(contracts)을 한 커밋에서 관리 |
| ADR-0006 | 플랫폼 간 데이터 계약은 `contracts/`의 JSON Schema가 단일 출처(source of truth) | cross-boundary 중복 방지 |

---

## 3. 외부 API 조사 결과 (2026-11 기준)

> 정책은 자주 바뀝니다. 각 Provider 작업(workitem)을 시작할 때 **10-codebase-understanding 단계에서 공식 문서를 다시 확인**하고, 결과를 `docs/providers/<name>.md`에 갱신합니다.

| 대상 | 공식 API | 인증 | 핵심 제약 | 판단 |
|---|---|---|---|---|
| Google Drive | ○ | OAuth, `drive.file` | `drive.file`은 비민감 범위. 전체 Drive(`drive`, `drive.readonly`)는 제한 범위라서 심사가 필요하고, 서버 저장·전송 시 보안 평가(CASA)까지 받아야 함. 기존 파일을 고르게 하려면 Picker가 필요한데, Android용 Picker가 마땅치 않다는 2024년 제보가 있음 | ✅ 1순위, iCloud 중계지 |
| Google Photos | △ | OAuth | 2025-03-31부터 Library API는 앱이 만든 콘텐츠만 읽고 관리 가능. readonly·sharing 범위 제거. 업로드와 앨범 생성은 그대로 가능. 사용자 라이브러리 선택은 Picker API로만 | ✅ 업로드 전용 대상 |
| Dropbox | ○ | OAuth | 사용자 50명을 넘기려면 Production 승인 필요 | ✅ 2순위 |
| OneDrive | ○ | OAuth (Microsoft Graph) | — | ✅ 2순위 |
| 네이버 MYBOX | △ | **개인 액세스 토큰(PAT)** | 2026-08 Open API 공개로 추정(developers.mybox.naver.com). PAT는 사용자가 웹에서 직접 발급하며 최대 180일, 계정당 5개. 요금제별 호출 한도 있음. 암호·공유 폴더 접근 불가. 업로드 바이트 전송 단계가 공식 문서에 없다는 서드파티 보고. **공식 문서는 아직 직접 확인 못 함** | ⏸ 공식 문서에서 OAuth 지원 여부 확인 후 결정 |
| iCloud 사진 | ✗ (Apple 기기 밖) | — | iOS `PHPhotoLibrary`를 거쳐서만 가능 | ✅ iOS 동반 앱으로 처리 |

출처: [Google Photos API 변경](https://developers.googleblog.com/en/google-photos-picker-api-launch-and-library-api-updates/), [Drive 범위 선택](https://developers.google.com/workspace/drive/api/guides/api-specific-auth), [MYBOX PHP SDK(서드파티)](https://packagist.org/packages/minhyung/mybox), [RaiDrive MYBOX 문서](https://docs.raidrive.com/gui/storage/personal/naver-mybox/)

---

## 4. 저장소 구조와 기술 스택

### 4.1 모노레포 구조

```
PicGather/
├── CLAUDE.md                     # 루트 AI 가이드 (이 문서 요약 + 규칙 + 하네스 진입점)
├── docs/
│   ├── DEVELOPMENT_GUIDE.md      # 이 문서
│   ├── adr/                      # ADR-0001 ~
│   └── providers/                # 클라우드별 정책·제약 노트
├── contracts/                    # 플랫폼 간 계약 (JSON Schema) — 단일 출처
│   ├── firestore/                # devices, assets, syncJobs 문서 스키마
│   ├── fcm/                      # 푸시 payload 스키마
│   └── relay/                    # 중계 파일 명명 규칙, 메타데이터 sidecar 스키마
├── android/                      # Kotlin / Compose (Gradle 멀티모듈)
├── ios/                          # Swift / SwiftUI (SPM 모듈)
├── backend/                      # Firebase Cloud Functions (TypeScript) + 보안 규칙
├── ai-sdlc/                      # 하네스 본체 (6장)
│   ├── skills/  policies/  templates/  workitems/
└── .claude/
    └── skills/                   # ai-sdlc/skills의 진입점 2개를 심볼릭 링크
```

### 4.2 기술 스택 (권장안 — M0 workitem의 Grill 단계에서 확정)

| 영역 | Android | iOS | Backend |
|---|---|---|---|
| 언어 | Kotlin | Swift 6 | TypeScript (Node LTS) |
| UI | Jetpack Compose + Material 3 | SwiftUI | — |
| DI | Hilt | 생성자 주입 (프레임워크 없음) | — |
| 비동기 | Coroutines / Flow | async/await | — |
| 백그라운드 | WorkManager (+ `ContentObserver`) | BGTaskScheduler, 무음 푸시 | Cloud Functions 트리거 |
| 로컬 DB | Room | SwiftData 또는 SQLite | Firestore |
| 네트워크 | OkHttp / Retrofit | URLSession | — |
| 사진 접근 | `MediaStore`, `READ_MEDIA_IMAGES/VIDEO`, `ACCESS_MEDIA_LOCATION`, Android 14 부분 접근 | PhotoKit (`PHPhotoLibrary`) | — |
| 테스트 | JUnit + MockK + Turbine + coroutines-test + Robolectric + MockWebServer + work-testing | Swift Testing / XCTest + `URLProtocol` stub | Vitest + Firebase Emulator Suite |
| 정적 분석 | ktlint(Spotless) + detekt + Android Lint | SwiftLint (+ swift-format) | ESLint + Prettier |
| 결제 | Play Billing (RevenueCat) | StoreKit 2 (RevenueCat) | RevenueCat 웹훅 |

### 4.3 Android 모듈 (초안)

```
android/
├── app/
├── core/model/          # Asset, SyncJob 등 도메인 모델 (contracts에서 생성 또는 수동 동기화)
├── core/data/           # Room, Repository
├── core/media/          # MediaStore 스캔, 해시, EXIF 처리
├── core/sync/           # WorkManager 워커, 업로드 큐
├── core/designsystem/   # 테마·토큰·공통 컴포넌트 (Location-of-Truth)
├── core/testing/        # Fake, 테스트 규칙, fixture
├── provider/api/        # CloudProvider 인터페이스
├── provider/gdrive/
├── provider/dropbox/    # (M5)
└── feature/{onboarding,settings,status}/
```

iOS도 같은 개념으로 SPM 패키지(`Core`, `Media`, `Sync`, `DesignSystem`, `Providers/GDrive`, `Testing`)를 나눕니다.

---

## 5. 개발 순서 (마일스톤)

각 마일스톤은 하나 이상의 **workitem**(6장)으로 진행합니다. 표의 `slug`는 workitem 이름 제안입니다.

| M | 목표 | workitem slug (제안) | 대상(target) | 완료 기준 |
|---|---|---|---|---|
| **M0** | 모노레포·하네스·CI 골격 | `bootstrap-monorepo` | android, ios, backend | 3개 플랫폼 모두 빈 프로젝트에서 7장의 검증 명령이 전부 통과. ADR 0001~0006 파일 생성 |
| **M1** | Android: `CloudProvider` 추상화 + Google Drive 업로드 | `android-provider-abstraction`, `android-gdrive-upload` | android | `drive.file` 로그인, 사진 1장 업로드, 해시 중복 방지, EXIF 보존 (Fake와 MockWebServer로 검증) |
| **M1.5** | Android: 새 사진 감지 + 백그라운드 큐 | `android-media-watch-queue` | android | `MediaStore` 변경 감지 → WorkManager 업로드, 재시도·제약(Wi-Fi, 충전). 백업 대상 판정(`BackupFilter`)을 별도 단계로 분리 (M8 대비) |
| **M2** | 제어 서버 | `backend-control-plane` | backend, contracts | Auth, devices/assets/syncJobs 스키마, 보안 규칙 테스트, FCM 발송 함수 (Emulator로 검증) |
| **M3** | iOS 동반 앱: Drive에서 받아 iCloud 사진에 저장 | `ios-relay-to-photos` | ios | 푸시 수신 → Drive 다운로드 → `PHPhotoLibrary` 저장 → 상태 보고 (stub으로 검증) |
| **M4** | 플랫폼 간 통합 수동 QA | (workitem 아님, 체크리스트) | — | 실기기에서 Android 촬영 → iPhone 사진 앱에 표시 (OOS 통합 검증 항목 일괄 확인) |
| **M5** | Provider 확장 | `android-dropbox`, `android-onedrive`, `android-gphotos-upload` | android (+ios) | 어댑터만 추가하고 core는 수정하지 않음 (변경이 생기면 공통화 후보로 기록) |
| **M6** | 구독 결제 | `billing-subscription` | android, ios, backend | Free/Pro 권한 게이트, RevenueCat 웹훅 → Firestore 권한 반영 |
| **M7** | 양방향 통합 보관 | `ios-upload-source`, `unified-timeline` | ios, android, backend | iOS 사진 → 선택한 클라우드 업로드, 기기 간 해시 중복 제거 |
| (조건부) | 네이버 MYBOX | `android-mybox` | android | 공식 문서에서 인증 방식을 확인한 뒤 착수 여부 결정 |
| **M8** | 앨범 기반 선택 백업 | `album-scoped-backup` | android, ios, contracts | 사용자가 고른 앨범의 사진만 백업 대상. 스크린샷·임시 사진은 앨범에 넣지 않는 한 올라가지 않음 |
| **M9** | 자동 앨범 생성 | `auto-album-suggest` | android, ios | 촬영 날짜·위경도로 사진을 묶어 앨범을 제안하고, 사용자가 확인하면 생성. 위치 정보는 기기 안에서만 사용 |

### 5.1 확장 기능 설계 메모 (M8·M9)

> 2026-11-19 추가. 착수 시 각 workitem의 Grill 단계에서 확정합니다.

**M8 — 앨범 기반 선택 백업**

목적: 캡처, 영수증, 임시로 찍은 사진까지 클라우드에 올라가지 않게, **사용자가 앨범으로 정리한 사진만** 백업합니다.

| 항목 | 메모 |
|---|---|
| "앨범"의 정의 | 플랫폼마다 다릅니다. iOS는 사용자 앨범(`PHAssetCollection`)이 있지만, Android에는 기기 전체 공통 앨범 개념이 없고 폴더(`MediaStore`의 `BUCKET_ID`/`RELATIVE_PATH`)뿐입니다. Google 포토 앱의 앨범은 API로 읽을 수 없습니다 (3장 Google Photos 참조). |
| 권장 방향 | **PicGather 자체 앨범**(앱 로컬 DB에 저장)을 기본으로 하고, iOS 사용자 앨범과 Android 폴더는 "가져오기·연결" 소스로 지원합니다. 플랫폼마다 동작이 같아지고, 기기 간 앨범 공유(M7)와도 연결됩니다. |
| 백업 규칙 | 백업 모드를 둡니다: ① 전체 ② 선택한 앨범만(M8 기본 권장) ③ 전체에서 제외 규칙 적용. 앨범에서 빠진 사진을 클라우드에서도 지울지는 별도 결정이 필요합니다 (기본값: 지우지 않음). |
| 보조 필터 | 앨범 모드와 별개로 "스크린샷 제외" 토글. iOS는 `PHAssetMediaSubtype.photoScreenshot`, Android는 `Screenshots` 폴더(`RELATIVE_PATH`)로 판별합니다. |
| 계약 | `contracts/`에 `album.schema.json`(앨범 ID, 이름, 생성 방식 manual/auto/imported, 멤버 해시 목록)을 추가하고 `asset`과의 관계를 정의합니다. |
| 선행 준비 | **M1.5(업로드 큐)를 만들 때 "백업 대상 판정"을 `BackupFilter` 같은 별도 단계로 분리**해 두면, M8에서 큐를 다시 짜지 않고 앨범 필터만 추가할 수 있습니다. |
| 요금제 | 앨범 선택 백업은 Free에서도 1개 앨범, Pro는 무제한 같은 구분이 가능합니다 (M6에서 확정). |

**M9 — 자동 앨범 생성 (메타데이터 기반)**

목적: 촬영 날짜와 위경도로 "여행", "행사" 같은 묶음을 찾아 앨범을 **제안**합니다. 사용자가 확인해야 생성합니다.

| 항목 | 메모 |
|---|---|
| 입력 메타데이터 | 촬영 시각(EXIF `DateTimeOriginal`, 없으면 `MediaStore.DATE_TAKEN`·`PHAsset.creationDate`), 위경도(EXIF GPS, `PHAsset.location`) |
| 묶는 방법 (초안) | ① 시간 간격으로 1차 분할(예: 사진 사이가 몇 시간 이상 비면 끊기) ② 위치 군집으로 2차 분할(거리 기반) ③ 평소 위치(집, 회사)에서 멀리 떨어진 묶음을 "여행" 후보로 우선 제안. 기준값은 설정으로 조정 가능하게 둡니다. |
| 앨범 이름 | 기기 내 역지오코딩(Android `Geocoder`, iOS `CLGeocoder`)으로 "2026-11 제주" 같은 이름을 제안합니다. 지오코딩이 안 되면 날짜만 씁니다. |
| 개인정보 (필수) | 위치 정보는 **기기 안에서만** 처리하고, 서버(Firestore)에는 위경도나 지명을 저장하지 않습니다 (ADR-0001, 8장). 서버에는 앨범 ID와 해시 목록만 둡니다. |
| 권한 | Android는 EXIF 위치를 읽으려면 `ACCESS_MEDIA_LOCATION`이 필요합니다. 위치 없는 사진은 날짜 기준으로만 묶습니다. |
| 실행 시점 | 새 사진이 쌓였을 때 백그라운드에서 계산하고(WorkManager, BGProcessingTask), 결과는 알림 또는 앱 안 제안 카드로 보여 줍니다. |
| 테스트 | 묶는 알고리즘은 순수 함수로 만들고, 가짜 메타데이터 목록(fixture)으로 단위 테스트합니다. 실사진이나 실제 위치 데이터는 fixture에 쓰지 않습니다. |
| 확장 여지 | 이후 얼굴·장면 인식(기기 내 ML)으로 넓힐 수 있지만, 생체 정보 성격이라 별도 정책 검토가 필요합니다 (M9 범위 밖). |

**수익화 플랜 초안 (M6 Grill에서 확정)**

| 플랜 | 내용 |
|---|---|
| Free | 수동 업로드, 대상 1개, 월간 업로드 수 제한 |
| Pro | 백그라운드 자동 동기화, 다중 대상, 원본·동영상, 기기 간 중복 제거, iCloud 연동 |
| 후속 | 자체 저장소(원가 발생), 통합 타임라인 뷰어 |

---

## 6. AI SDLC 하네스 (Claude Code용 변환본)

원본: `tms-core-workspace/ai-sdlc` (OpenCode용, 웹 FE/BE 기준)
변환 대상: Claude Code(+oh-my-claudecode)에서 **Android / iOS / Backend 모노레포**를 개발하는 흐름

### 6.1 흐름 요약

```
사용자: workitems/<slug>/prd.md 작성 (사람이 쓰는 유일한 문서)
   │
   ▼
10-codebase-understanding [자율, fresh subagent]
   AI 가이드·docs·ADR·contracts·플랫폼 제약 분석 → codebase-summary.md
   ▼
20-grill [대화형, main thread — 사람이 개입하는 유일한 구간]
   AskUserQuestion으로 배치 질의 → AC 확정, 플랫폼 분리, 계약 정의, 구현 순서 → refined-prd.md
   ▼
30-tdd [자율, fresh subagent]
   AC 단위 RED→GREEN→REFACTOR, Search-Before-Create, 실네트워크 금지 → impl-report.md
   ▼
40-final-verify [자율, fresh subagent]
   플랫폼별 lint/정적분석 + 컴파일(타입체크) + 테스트 + 빌드 → verify-report.md
   ├─ PASS → done
   └─ FAIL → 30-tdd 회귀 (최대 3회, 이후 blocked)
```

### 6.2 설치 (M0에서 1회)

```bash
mkdir -p .claude/skills
```

```bash
ln -s ../../ai-sdlc/skills/ai-sdlc-pipeline .claude/skills/ai-sdlc-pipeline
```

```bash
ln -s ../../ai-sdlc/skills/ai-sdlc-create-workitem .claude/skills/ai-sdlc-create-workitem
```

- Claude Code는 `.claude/skills/<name>/SKILL.md`를 자동으로 발견합니다. 진입점 skill 2개만 링크합니다.
- 4개 stage(10/20/30/40)는 skill로 등록하지 않습니다. orchestrator가 **파일 경로로 읽게 하는** 내부 지시문입니다 (원본과 동일).
- 루트 `CLAUDE.md`에는 아래 내용을 넣습니다.
  ```markdown
  ## 개발 프로세스
  - 기능 개발은 ai-sdlc 하네스로 진행한다: `ai-sdlc-create-workitem` → prd.md 작성 → `ai-sdlc-pipeline`.
  - 정책: ai-sdlc/policies/ai-behavior.yaml, ai-sdlc/policies/gates.yaml
  - 상세 지침: docs/DEVELOPMENT_GUIDE.md
  ```

### 6.3 사용법

```text
1) "photo-upload-queue 라는 workitem 만들어줘"          → ai-sdlc-create-workitem
2) ai-sdlc/workitems/photo-upload-queue/prd.md 직접 작성
3) "workitems/photo-upload-queue 파이프라인 실행해줘"   → ai-sdlc-pipeline
4) Grill 질문에 답변 → 이후 자동 진행 → verify-report.md 확인
```

### 6.4 OpenCode → Claude Code 대응표

| 원본 (OpenCode) | 변환 (Claude Code) |
|---|---|
| `.opencode/skills/` 자동 발견 | `.claude/skills/` 자동 발견 |
| `opencode.json` | 불필요 (권한은 `.claude/settings.json`) |
| `task(run_in_background=true)` | `Agent` 도구로 fresh subagent 실행 (`general-purpose`, 구현은 `oh-my-claudecode:executor`, 검증은 `oh-my-claudecode:verifier`도 가능) |
| `question` 도구, 한 Phase에 5~10개 질문 | `AskUserQuestion`: **한 번에 최대 4개 질문, 질문당 선택지 2~4개**. 한 Phase를 2~3회 호출로 나눔. 추천 선택지는 첫 번째에 두고 `(Recommended)` 표기 |
| target: FE / BE 저장소 | target: 모노레포 하위 경로 `android` / `ios` / `backend` (+ 계약 `contracts`) |
| Cross-stack(FE+BE) 분리 | **Cross-platform 분리**: `[Android-only]` / `[iOS-only]` / `[Backend-only]` + 계약은 `contracts/`에 정의 |
| 웹 디자인 시스템 (컴포넌트·토큰) | Compose `core/designsystem`, SwiftUI `DesignSystem` 패키지 |
| MSW / testcontainers | MockWebServer, `URLProtocol` stub, Firebase Emulator, `CloudProvider` Fake |

### 6.5 workitem.yaml (변환)

```yaml
slug: ""
status: pending            # pending | in_progress | done | blocked
target_repositories:       # 이번 작업에서 실제로 건드리는 것만 남긴다
  - path: ../../../android
    role: android
  - path: ../../../ios
    role: ios
  - path: ../../../backend
    role: backend
contracts_path: ../../../contracts
external_apis: []          # 예: [google-drive, dropbox] — 10단계에서 공식 문서 재확인 대상
```

> 경로 기준은 `ai-sdlc/workitems/<slug>/`입니다.

### 6.6 PRD 템플릿 (변환)

```markdown
# [기능명]

## 목표
(왜 필요한지, 어떤 사용자 문제를 해결하는지)

## 범위 (In Scope)

## 범위 외 (Out of Scope)
(빈칸 금지)

## Acceptance Criteria
- [ ] AC-1: ...
- [ ] AC-2: ...

## 플랫폼 / 외부 의존성
- 대상 플랫폼: Android / iOS / Backend
- 사용하는 외부 API: (예: Google Drive drive.file)
- 필요한 권한: (예: READ_MEDIA_IMAGES, 사진 보관함 추가 권한)

## 참고사항
(관련 ADR, contracts 스키마, 디자인 시안 등)
```

---

## 7. 검증 모델과 명령어

### 7.1 검증 범위

이 파이프라인은 **실기기 E2E, 플랫폼 간 실연동, 실제 클라우드 API 호출을 하지 않습니다.**
이 항목들은 `OOS-*`로 기록하고 M4 같은 수동 QA에 넘깁니다.

| 플랫폼 | 자동 검증 (deterministic) | 수동·선택 (advisory) |
|---|---|---|
| Android | Spotless/ktlint, detekt, Android Lint, Kotlin 컴파일(=타입체크), JVM 단위·통합 테스트(Robolectric, MockWebServer, work-testing), `assembleDebug` | 계측 테스트(`connectedAndroidTest`), 실기기 백그라운드 동작 |
| iOS | SwiftLint, Swift 컴파일(=타입체크), 시뮬레이터 `xcodebuild test`, 빌드 | UI 테스트, 실기기 BGTask·푸시 |
| Backend | ESLint, `tsc --noEmit`, Vitest + Firebase Emulator(보안 규칙 테스트 포함), `npm run build` | 실 프로젝트 배포 smoke |
| Contracts | JSON Schema 유효성(스키마 자체 + fixture 검증) | — |

### 7.2 명령어 (M0에서 확정, 2026-11-19)

| 플랫폼 | lint / 정적분석 | 타입체크 | 테스트 | 빌드 |
|---|---|---|---|---|
| Android | `./gradlew spotlessCheck detekt lintDebug` | (컴파일에 포함) | `./gradlew unitTest` | `./gradlew assembleDebug` |
| iOS | `ios/scripts/check.sh`가 swiftlint(설치 시) → `swift build` → `swift test`를 실행 | (빌드에 포함) | (스크립트에 포함) | (스크립트에 포함). Xcode 설치 후 앱 타깃은 `xcodebuild build`/`test` 추가 |
| Backend (`backend/functions`) | `npm run lint` | `npm run typecheck` | `npm test` (Emulator 테스트는 M2에서 `firebase emulators:exec`로 추가) | `npm run build` |
| Contracts (`contracts/`) | `npm run validate` | — | 스키마별 fixture 검증 (fixture 없는 스키마는 실패) | — |

- 오래 걸리는 Gradle·xcodebuild 명령은 백그라운드로 실행합니다.
- 시뮬레이터 이름은 설치된 것에 맞춰 조정합니다 (`xcrun simctl list devices`).
- Android는 JDK 21이 필요합니다 (`JAVA_HOME`=Android Studio JBR). `unitTest`는 루트에 정의한 묶음 태스크라서 모듈을 추가하면 `android/build.gradle.kts`에도 추가해야 합니다.
- Command Line Tools만 있으면 `swift test`가 Swift Testing 모듈을 찾지 못하므로 `check.sh`가 프레임워크 경로를 넘겨줍니다.

### 7.3 테스트 원칙

1. **실네트워크 금지**: 단위·통합 테스트에서 실제 Google, Dropbox, Firebase 프로젝트를 호출하지 않습니다. Fake `CloudProvider`, MockWebServer, `URLProtocol` stub, Emulator를 씁니다.
2. **기록된 응답(fixture)** 은 `core/testing/fixtures/`(Android)와 `Testing/Fixtures/`(iOS)에 두고, 토큰과 개인정보는 마스킹합니다.
3. **공개 인터페이스로 검증**합니다. 예: `UploadWorker`를 실행했을 때 Provider에 올바른 바이트와 메타데이터가 전달되는가.
4. **플랫폼 경계는 계약 테스트로 맞춥니다.** 각 플랫폼은 같은 `contracts/` fixture를 직렬화·역직렬화하는 테스트를 가집니다. 실제 연동 대신 이 방식으로 일관성을 보장합니다.

---

## 8. 보안·개인정보·스토어 정책

| 항목 | 규칙 |
|---|---|
| 토큰 저장 | Android: Keystore 기반 암호화 + DataStore. Jetpack Security(`EncryptedSharedPreferences`)는 deprecated 상태이므로 도입 시 최신 권장안을 확인합니다. iOS: Keychain |
| 커밋 금지 | OAuth client secret, `google-services.json`/`GoogleService-Info.plist`의 운영 값, 토큰, 테스트 계정 비밀번호, 실사진. `.gitignore`와 pre-commit 검사로 막습니다 |
| 권한 최소화 | Android는 필요한 미디어 권한만 요청하고, 위치 EXIF가 필요할 때만 `ACCESS_MEDIA_LOCATION`을 요청합니다. iOS는 가능하면 "추가 전용(add-only)" 사진 권한부터 시작합니다 |
| 서버 데이터 | 사진 원본과 썸네일은 저장하지 않습니다(BYOC). 메타데이터에도 위치 정보는 넣지 않습니다 |
| 단기 중계 저장소 | TTL 7일 자동 삭제, 사용자별 접근 규칙 적용, 전송 완료 즉시 삭제 |
| 스토어 | Play 데이터 보안(Data safety), App Store 개인정보 라벨, 개인정보처리방침 URL, 구독 해지 안내 |
| 외부 API 정책 | Provider별 약관, 브랜드 가이드, 쿼터를 `docs/providers/`에 기록합니다. 범위를 바꿀 때는 ADR을 새로 작성합니다 |

---

## 부록 A — 하네스 파일 원문

> 아래 내용을 `ai-sdlc/` 아래에 그대로 파일로 만들면 하네스가 동작합니다.
> 원본에서 바뀌지 않은 부분(Phase 구조, 템플릿 섹션)은 원본을 그대로 따르고, **변경·추가된 규칙만 명시**했습니다. 원본 파일은 `tms-core-workspace/ai-sdlc/`에서 복사한 뒤 이 부록대로 수정하면 됩니다.

### A-1. `ai-sdlc/skills/ai-sdlc-pipeline/SKILL.md`

```markdown
---
name: ai-sdlc-pipeline
description: PicGather AI SDLC 파이프라인을 PRD부터 최종 검증까지 실행하는 오케스트레이터. 10-codebase-understanding → 20-grill → 30-tdd → 40-final-verify를 순차 실행하고, stage 간에는 ai-sdlc/workitems/<slug>/*.md handoff 문서로만 context를 넘긴다. 20-grill만 대화형. 사용자가 "workitems/<slug> 파이프라인 실행" 등을 요청할 때 사용. workitem이 없으면 ai-sdlc-create-workitem을 안내.
---
# Skill: 파이프라인 실행

## 입력
- ai-sdlc/workitems/<slug>/prd.md, workitem.yaml

## 출력
- 모든 stage의 handoff 문서 + 대상 플랫폼 코드/테스트
- workitem.yaml의 status를 done 또는 blocked(사유)로 갱신

## Stage 실행 방법
| Stage | 지시문 파일 | 실행 | 입력 | 출력 |
|---|---|---|---|---|
| 10 | ai-sdlc/skills/10-codebase-understanding/SKILL.md | Agent(fresh subagent) | workitem.yaml | codebase-summary.md |
| 20 | ai-sdlc/skills/20-grill/SKILL.md | **main thread** (AskUserQuestion) | prd.md + codebase-summary.md | refined-prd.md |
| 30 | ai-sdlc/skills/30-tdd/SKILL.md | Agent(fresh subagent) | refined-prd.md + codebase-summary.md (+회귀 시 verify-report.md) | impl-report.md + 코드 |
| 40 | ai-sdlc/skills/40-final-verify/SKILL.md | Agent(fresh subagent) | impl-report.md + refined-prd.md + codebase-summary.md | verify-report.md |

subagent 프롬프트에는 반드시 다음을 넣는다:
1. "먼저 <지시문 파일>을 읽고 그대로 따르라"
2. workitem 디렉토리 절대 경로
3. 입력 handoff 문서 경로
4. target_repositories, contracts_path, external_apis
5. "ai-sdlc/policies/ai-behavior.yaml, gates.yaml을 읽고 준수하라"
6. "사용자에게 질문하지 말고, 판단이 필요하면 보수적으로 선택한 뒤 기록하라" (10/30/40)

각 stage가 끝나면 출력 파일이 실제로 생겼는지, 해당 stage의 deterministic gate를 충족하는지 orchestrator가 직접 확인한다. 미충족이면 같은 stage를 1회 재실행하고, 그래도 미충족이면 blocked 처리한다.

## 실행 순서
1. workitem 디렉토리 확인. 없으면 ai-sdlc-create-workitem 안내 후 중단.
2. status: in_progress로 갱신.
3. 10 → 20 → 30 → 40 순서로 실행.
4. verify-report.md가 PASS면 status: done.
5. FAIL이면 실패 내역을 넘겨 30으로 회귀한 뒤 40을 다시 실행. 최대 3회.
6. 3회 후에도 FAIL이면 status: blocked와 사유를 기록.
7. 마지막에 사용자에게 결과 요약, 변경 파일, OOS(수동 QA 항목)를 보고한다. 커밋은 사용자 요청이 있을 때만 한다.

## 제어 규칙
- 진행·회귀·중단 결정은 이 skill만 내린다.
- 20을 제외한 stage는 사용자에게 질문하지 않는다.
```

### A-2. `ai-sdlc/skills/ai-sdlc-create-workitem/SKILL.md`

```markdown
---
name: ai-sdlc-create-workitem
description: PicGather AI SDLC workitem을 새로 만드는 helper. ai-sdlc/templates/workitem/의 prd.md, workitem.yaml을 ai-sdlc/workitems/<slug>/로 복사하고 slug와 대상 플랫폼을 채운다. PRD 본문은 사용자가 직접 쓴다. "새 workitem 만들어줘" 요청이나 파이프라인 실행 전에 사용.
---
# Skill: Work Item 생성

1. slug 결정: 사용자가 준 값을 쓴다. 없으면 한 번 묻는다. 형식은 `^[a-z][a-z0-9-]*[a-z0-9]$`.
2. ai-sdlc/workitems/<slug>/가 이미 있으면 알리고 중단한다 (덮어쓰기 금지).
3. 템플릿 2개를 복사하고 slug를 채운다.
4. 대상 플랫폼(android/ios/backend)을 AskUserQuestion(multiSelect)으로 묻고, 선택되지 않은 항목은 target_repositories에서 지운다.
5. 사용하는 외부 API가 있으면 external_apis에 채운다.
6. 다음 단계를 안내한다: prd.md 작성(OOS 빈칸 금지) → "workitems/<slug> 파이프라인 실행".

제약: PRD 내용을 자동으로 만들지 않는다. 이 skill은 파일 생성만 담당한다.
```

### A-3. `10-codebase-understanding/SKILL.md` — 원본 대비 변경점

원본의 **"최소 코드, 최대 md"** 원칙과 Phase A~D 구조는 그대로 유지하고, 아래를 바꿉니다.

- **A-1 AI 가이드 파일**: 루트 `CLAUDE.md`, 플랫폼별 `android/CLAUDE.md`·`ios/CLAUDE.md`·`backend/CLAUDE.md`(있으면), `AGENTS.md`를 이 순서로 읽습니다. 작업 대상에 가까운 nested 파일이 우선합니다.
- **A-2 문서**: `docs/DEVELOPMENT_GUIDE.md`, `docs/adr/**`, `docs/providers/**`, `contracts/**`(스키마 목록과 버전).
- **A-3 체크리스트 추가 항목**
  - [ ] 플랫폼 제약: Android minSdk/targetSdk/compileSdk, iOS deployment target, 선언된 권한(`AndroidManifest.xml`, `Info.plist`의 usage description)
  - [ ] 백그라운드 실행 방식: WorkManager 제약, BGTask identifier, 푸시 설정
  - [ ] 계약(contracts) 목록과 각 플랫폼의 대응 모델 위치
  - [ ] `external_apis`별 최신 정책: **공식 문서를 웹에서 재확인**하고 범위, 쿼터, 심사 요건, 변경일을 기록. 확인 못 하면 "미확인"이라고 적음
  - [ ] 비밀값 관리 방식 (`local.properties`, xcconfig, Firebase 설정 파일 위치)
- **Phase B fallback 표 대체**

  | 비어 있는 항목 | 설정 파일 | 구조 추론 | 코드 샘플링 |
  |---|---|---|---|
  | 빌드·테스트 명령 | `android/build.gradle.kts`, `gradle/libs.versions.toml`, `ios/*.xcodeproj`·`Package.swift`, `backend/package.json` | — | — |
  | 정적 분석 | `detekt.yml`, `.editorconfig`, `.swiftlint.yml`, `eslint.config.*` | — | — |
  | 모듈 구조 | `settings.gradle.kts`, `Package.swift` targets | 1 depth 리스팅 | — |
  | 디자인 시스템 | `core/designsystem/` 테마 파일 1개, `DesignSystem/` 토큰 파일 1개 | 컴포넌트 파일명 리스팅 | 공개 시그니처만 |
  | 공통 코드 | — | `core/*`, `Testing/` 리스팅 | 용도 불명 1~2개 |
  | 테스트 인프라 | `core/testing/`, `firebase.json`(emulator) | 테스트 소스셋 위치 | 테스트 1개 |

- **Phase C(저장소 간 관계)**: "FE↔BE 인터페이스" 대신 **contracts ↔ 플랫폼 모델 매핑**(Android 모델, iOS 모델, Backend 타입이 같은 스키마를 따르는지)을 정리합니다.
- **Greenfield 처리**: 코드가 거의 없으면 "인벤토리 없음"을 명시하고, Location-of-Truth 표는 4.3절 모듈 구조로 **예정 위치**를 채웁니다.

### A-4. `20-grill/SKILL.md` — 원본 대비 변경점

- **질문 도구**: `AskUserQuestion`을 씁니다. 한 번에 최대 4개 질문, 질문당 선택지 2~4개입니다. 원본의 "Phase당 5~10개"는 **같은 Phase 안에서 2~3회 연속 호출**로 나눕니다. 추천 선택지를 첫 번째에 두고 label 끝에 `(Recommended)`를 붙이며, 근거는 description에 적습니다. "기타" 선택지는 만들지 않습니다 (자동 제공됨).
- **Cross-stack → Cross-platform 분리**
  - 각 AC에 `[Android-only]` / `[iOS-only]` / `[Backend-only]` / `[Contracts]` 태그를 붙입니다.
  - 두 플랫폼 이상이 관여하면 ① `[Contracts]` AC(스키마와 fixture 정의)를 먼저 만들고 ② 플랫폼별 AC로 나누며 ③ 실연동은 `OOS-*`(수동 QA)로 기록합니다.
- **Phase 2 기술 질의 영역 추가**
  - 백그라운드: 실행 조건(Wi-Fi만, 충전 중), 재시도·백오프, 배터리 최적화 예외 요청 여부
  - 권한: 요청 시점(온보딩 vs 첫 사용), 부분 접근(Android 14, iOS limited) 처리
  - 미디어: HEIC/JPEG/동영상/모션포토 처리, 원본 보존, 해시 계산 시점
  - 외부 API: OAuth 범위, 쿼터 초과 시 동작, 토큰 만료·재인증 UX
  - 수익화: 이 기능이 Free인지 Pro인지 (권한 게이트 위치)
- **refined-prd.md 추가 섹션**: `## 계약(Contracts) 변경`(스키마 파일, 버전, fixture), `## 권한·플랫폼 제약`, `## 외부 API 정책 확인 결과`(10단계 결과를 인용).

### A-5. `30-tdd/SKILL.md` — 원본 대비 변경점

- **실행 순서**: `[Contracts]` AC → `[Backend-only]` → `[Android-only]` / `[iOS-only]`. refined-prd.md의 구현 순서가 있으면 그쪽을 우선합니다.
- **RED 단계 테스트 도구**
  - Android: JUnit + MockK + Turbine + coroutines-test. Android 의존 코드는 Robolectric, HTTP는 MockWebServer, 워커는 `work-testing`
  - iOS: Swift Testing(또는 기존 XCTest 패턴). HTTP는 `URLProtocol` stub. PhotoKit은 프로토콜로 감싼 뒤 Fake로 대체
  - Backend: Vitest + Firebase Emulator. 보안 규칙은 `@firebase/rules-unit-testing`
  - Contracts: 각 플랫폼에 fixture 왕복 직렬화 테스트
- **금지 사항 추가**
  - 테스트에서 실제 외부 API나 실제 Firebase 프로젝트 호출 금지
  - 비밀값·실사진·실계정 정보를 코드나 fixture에 넣는 것 금지
  - `contracts/`를 거치지 않고 플랫폼별로 따로 스키마를 정의하는 것 금지 (cross-boundary 중복)
  - `@Ignore`, `XCTSkip`, `.skip`/`.only`로 테스트를 우회하는 것 금지 (blocked로 기록할 것)
- **Search-Before-Create**: 원본 5단계를 그대로 따르되, 3단계 "다른 저장소 검색"은 **다른 플랫폼 디렉토리 + `contracts/`** 를 검색합니다. 같은 개념(예: `AssetHash`, `SyncState`)이 Android와 iOS에 따로 있으면 cross-boundary 공통화 후보로 표시하고, 계약 스키마로 승격할 것을 제안합니다.
- **의도적 중복 주석**: Kotlin/Swift/TS 모두 `// SHARED-CANDIDATE: <카테고리>. 사유: ...`를 씁니다.
- **디자인 시스템**: Compose는 `MaterialTheme`과 `core/designsystem` 토큰만 사용하고, SwiftUI는 `DesignSystem` 패키지만 사용합니다. 하드코딩한 색상·dp·pt 값은 위반입니다. 새 컴포넌트를 만들면 impl-report에 정당화를 적습니다.

### A-6. `40-final-verify/SKILL.md` — 원본 대비 변경점

- **Phase A**: 7.2절 명령을 target 플랫폼별로 모두 실행하고 명령어, exit code, 요약을 기록합니다. Kotlin·Swift는 컴파일 성공을 타입체크로 간주합니다.
- **Phase B**: AC 커버리지 + **계약 fixture 테스트가 관련 플랫폼 모두에 존재하는지** 확인합니다.
- **Phase C(advisory)**: 디자인 시스템 준수, 새 권한 선언이 refined-prd의 "권한·플랫폼 제약"과 일치하는지, `git diff`에 비밀값 패턴(`AIza`, `-----BEGIN`, `client_secret` 등)이 있는지 확인합니다. **비밀값이 발견되면 deterministic 실패**입니다.
- **verify-report.md 저장소 섹션**: `### android` / `### ios` / `### backend` / `### contracts`.
- **수동 QA 체크리스트 출력**: refined-prd의 OOS 중 실기기·실연동 항목을 `## 수동 QA 필요 항목`으로 모아 보고서 끝에 붙입니다.

### A-7. `ai-sdlc/policies/gates.yaml` (변환 전문)

```yaml
# deterministic: 실패 시 진행 차단 / advisory: 경고만

deterministic_gates:
  # === 10-codebase-understanding ===
  - id: codebase.summary_produced
    stage: 10
    description: codebase-summary.md가 생성되어야 한다.
  - id: codebase.project_docs_checked
    stage: 10
    description: CLAUDE.md, docs/DEVELOPMENT_GUIDE.md, docs/adr/, docs/providers/ 요약이 포함되어야 한다.
  - id: codebase.ai_guidance_sources_recorded
    stage: 10
    description: 플랫폼별 "AI 가이드 출처"가 기록되어야 한다 (없으면 "없음" + 샘플링 범위).
  - id: codebase.location_of_truth_mapped
    stage: 10
    description: 존재하거나 예정된 모든 카테고리(모델, repository, provider, worker, designsystem, testing, contracts)의 Location-of-Truth 표가 채워져야 한다.
  - id: codebase.platform_constraints_recorded
    stage: 10
    description: 대상 플랫폼의 SDK 버전, 권한, 백그라운드 실행 방식이 기록되어야 한다.
  - id: codebase.external_api_policy_rechecked
    stage: 10
    description: workitem.yaml의 external_apis마다 공식 문서 재확인 결과(범위, 쿼터, 심사, 확인일 또는 "미확인")가 기록되어야 한다.
  - id: codebase.design_system_catalogued
    stage: 10
    description: android/ios가 대상이면 디자인 시스템 인벤토리(없으면 "없음")가 기록되어야 한다.

  # === 20-grill ===
  - id: grill.refined_prd_produced
    stage: 20
    description: refined-prd.md가 생성되어야 한다.
  - id: grill.ac_ids_unique
    stage: 20
    description: 모든 AC-* ID가 고유해야 한다.
  - id: grill.ac_single_platform_verifiable
    stage: 20
    description: 모든 AC에 플랫폼 태그가 있고, 단일 플랫폼에서 독립 검증 가능해야 한다.
  - id: grill.contract_defined_for_cross_platform
    stage: 20
    description: 2개 이상 플랫폼이 관여하면 [Contracts] AC와 계약 변경 섹션이 있어야 한다.
  - id: grill.oos_explicit
    stage: 20
    description: OOS가 명시되어야 하며, 실연동·실기기 검증은 OOS로 기록되어야 한다.
  - id: grill.impl_order_defined
    stage: 20
    description: AC 구현 순서가 정의되어야 한다.

  # === 30-tdd ===
  - id: tdd.impl_report_produced
    stage: 30
    description: impl-report.md가 생성되어야 한다.
  - id: tdd.all_ac_covered
    stage: 30
    description: 모든 AC에 대응 테스트가 있어야 한다 (AC 없는 테스트, 테스트 없는 AC 모두 위반).
  - id: tdd.tests_pass
    stage: 30
    description: blocked AC를 제외한 모든 테스트가 통과해야 한다.
  - id: tdd.vertical_slice_followed
    stage: 30
    description: AC 단위 RED→GREEN→REFACTOR를 지켜야 한다.
  - id: tdd.search_before_create_logged
    stage: 30
    description: 모든 신규 타입·함수·컴포넌트에 Search-Before-Create 기록이 있어야 한다.
  - id: tdd.cross_platform_search_performed
    stage: 30
    description: 대상이 2개 이상이면 검색 범위에 다른 플랫폼과 contracts/가 포함되어야 한다.
  - id: tdd.no_real_network_in_tests
    stage: 30
    description: 테스트가 실제 외부 API나 실제 Firebase 프로젝트를 호출하지 않아야 한다.
  - id: tdd.no_skipped_tests
    stage: 30
    description: "@Ignore, XCTSkip, .skip, .only로 우회한 테스트가 없어야 한다."

  # === 40-final-verify ===
  - id: verify.report_produced
    stage: 40
    description: verify-report.md가 생성되어야 한다.
  - id: verify.lint_pass
    stage: 40
    description: 대상 플랫폼의 lint와 정적 분석(spotless/detekt/Android Lint, SwiftLint, ESLint)이 통과해야 한다.
  - id: verify.typecheck_pass
    stage: 40
    description: Kotlin·Swift 컴파일, tsc --noEmit이 통과해야 한다.
  - id: verify.all_tests_pass
    stage: 40
    description: 대상 플랫폼의 단위·통합 테스트(Emulator 포함)가 통과해야 한다.
  - id: verify.build_pass
    stage: 40
    description: 대상 플랫폼 빌드가 성공해야 한다.
  - id: verify.ac_coverage_complete
    stage: 40
    description: 모든 AC의 테스트가 존재하고, 실행되고, 통과해야 한다.
  - id: verify.contract_fixtures_consistent
    stage: 40
    description: 변경된 계약의 fixture 테스트가 관련 플랫폼 모두에서 통과해야 한다.
  - id: verify.no_secrets_in_diff
    stage: 40
    description: 변경분에 비밀값(키, 토큰, 개인키, 운영 설정 파일)이 없어야 한다.

advisory_gates:
  - id: codebase.guidance_freshness_checked
    stage: 10
    description: 가이드 파일이 오래되었거나 설정과 불일치하면 ⚠️ 표시.
  - id: codebase.minimal_code_reading
    stage: 10
    description: 플랫폼당 코드 샘플링 5파일, 파일당 100줄 이내.
  - id: grill.batch_questions_used
    stage: 20
    description: AskUserQuestion으로 배치(최대 4개씩) 질문했고, 추천 선택지와 근거를 넣었는가.
  - id: grill.edge_cases_considered
    stage: 20
    description: 권한 거부, 네트워크 끊김, 쿼터 초과, 토큰 만료, 저장공간 부족, 대용량 동영상을 고려했는가.
  - id: tdd.design_system_compliance
    stage: 30
    description: Compose/SwiftUI 디자인 시스템 토큰만 사용했는가. 새 컴포넌트에 정당화가 있는가.
  - id: tdd.code_style_match
    stage: 30
    description: 기존 코드 스타일과 일치하는가.
  - id: tdd.test_quality
    stage: 30
    description: 공개 인터페이스로 동작을 검증하는가.
  - id: tdd.shared_candidates_proposed
    stage: 30
    description: 공통화 후보(특히 플랫폼 간 동일 개념)를 기록했는가.
  - id: verify.permissions_match_prd
    stage: 40
    description: 새로 선언한 권한이 refined-prd의 권한 섹션과 일치하는가.
  - id: verify.instrumented_tests
    stage: 40
    description: (선택) 계측 테스트·UI 테스트를 실행했다면 결과를 기록한다.
```

### A-8. `ai-sdlc/policies/ai-behavior.yaml` — 변경점

원본의 원칙(`prd_driven`, `reuse_first`, `respect_project_docs`, `match_code_style`, `tdd_vertical_slice`, `surgical_changes`, `autonomous_execution`, `shared_module_governance`)은 **그대로 복사**합니다. 아래 항목만 바꾸거나 추가합니다.

```yaml
  design_system_compliance:          # 변경: 웹 → Compose / SwiftUI
    summary: UI 구현은 core/designsystem(Compose)·DesignSystem(SwiftUI)을 따른다.
    rules:
      - MaterialTheme / DesignSystem 토큰 외의 색상·크기·폰트 하드코딩 금지.
      - 기존 컴포넌트의 파라미터로 해결 가능하면 새 컴포넌트 금지.
      - 새 컴포넌트·토큰은 impl-report.md에 정당화를 기록.

  cross_platform_separation:         # cross_stack_separation 대체
    summary: 여러 플랫폼이 관여하는 AC는 계약(contracts) + 플랫폼별 AC로 나눈다.
    rules:
      - 계약은 contracts/의 JSON Schema + fixture가 단일 출처.
      - Android 테스트는 JVM·Robolectric·MockWebServer, iOS는 시뮬레이터·URLProtocol stub, Backend는 Emulator만 사용.
      - 실기기·실연동 검증은 OOS로 기록하고 수동 QA로 넘긴다.

  external_api_hygiene:              # 신규
    summary: 외부 클라우드 API는 정책을 확인한 범위 안에서만, 테스트에서는 절대 실제로 호출하지 않는다.
    rules:
      - 최소 범위(예: drive.file)만 요청. 범위를 넓히려면 ADR이 필요.
      - 쿼터·429 처리와 지수 백오프를 기본 구현.
      - 정책 근거와 확인일을 docs/providers/에 기록.

  privacy_and_secrets:               # 신규
    summary: 사진과 토큰은 사용자 자산이다.
    rules:
      - 비밀값·실사진·실계정을 커밋하거나 로그에 남기지 않는다 (마스킹 ***).
      - 서버에는 원본·썸네일·위치 정보를 저장하지 않는다.
      - 토큰은 Keystore/Keychain 기반 저장소에만 둔다.
```

### A-9. 템플릿 변경 요약 (`templates/handoff/`)

| 파일 | 변경 |
|---|---|
| `codebase-summary.md` | "BE 구조" 섹션을 `## 플랫폼별 구조 (android / ios / backend)`로 바꾸고, `## 플랫폼 제약`, `## Contracts ↔ 모델 매핑`, `## 외부 API 정책 재확인` 섹션 추가. 디자인 시스템 섹션은 Compose/SwiftUI 기준 |
| `refined-prd.md` | AC 태그를 플랫폼 태그로 변경. `## 계약(Contracts) 변경`, `## 권한·플랫폼 제약`, `## 외부 API 정책 확인 결과` 추가 |
| `impl-report.md` | 저장소 구분을 플랫폼 구분으로 변경. `## 계약 fixture 테스트` 표 추가 |
| `verify-report.md` | 플랫폼별 결과 표, `## 비밀값 검사`, `## 수동 QA 필요 항목` 추가 |

---

## 부록 B — 원본 하네스 대비 변경점

| 영역 | 원본 (tms-core ai-sdlc v2) | PicGather 변환본 | 이유 |
|---|---|---|---|
| 실행 도구 | OpenCode | Claude Code (+OMC) | 현재 사용 환경 |
| Skill 위치 | `.opencode/skills/` | `.claude/skills/` (심볼릭 링크) | Claude Code 자동 발견 경로 |
| Subagent | `task(run_in_background)` | `Agent` 도구 (fresh context) | 동일한 context 격리 |
| Grill 질문 | `question` 5~10개/회 | `AskUserQuestion` 최대 4개/회 | 도구 제약 |
| 대상 | FE·BE 별도 저장소 | 모노레포 하위 android/ios/backend | 1인 개발, 계약 동시 변경 |
| 분리 기준 | Cross-stack (FE/BE) | Cross-platform + Contracts | 모바일 2종 + 서버 |
| 검증 | npm lint/tsc/test/build | Gradle·xcodebuild·npm + Emulator | 플랫폼별 툴체인 |
| 신규 gate | — | 플랫폼 제약 기록, 외부 API 정책 재확인, 계약 정의, 실네트워크 금지, skip 금지, 비밀값 검사 | 외부 API·개인정보 리스크 |
| 유지 | 4-stage, handoff 문서, Search-Before-Create, 공통화 후보, 최대 3회 회귀, 사람 개입은 Grill만 | 동일 | 검증된 구조 |
