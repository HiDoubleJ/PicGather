# Android: Google Drive 중계 업로드 (android-gdrive-upload) — Refined PRD

> 생성: stage 20 (2026-12-12) · 소비: stage 30, 40

## 목표

사용자가 Android에서 고른 사진 1장을 **위치 EXIF를 포함한 원본 그대로** 사용자 본인의 Google Drive 중계 폴더에 올린다 (ADR-0008). 이후 iOS 앱(M3)이 이 파일을 받아 iCloud 사진에 저장한다. iOS가 읽을 수 있도록 중계 파일의 메타데이터 규칙을 계약으로 먼저 정의하고, Asset 계약에 WebP를 추가한다.

## Phase 범위 확인

- 현재 Phase: `exempt` (ADR-0007). 스택: Android(Kotlin) / iOS(Swift) / Backend(Firebase TS) / contracts(JSON Schema). 범위: ADR-0008 (Android 사진 → iCloud 사진, 중계지는 사용자 Google Drive).
- 범위 밖으로 판단해 제외한 요구: 없음. 새 스택·플랫폼 추가 없음. 새 라이브러리는 아래 승인 목록만.

## 범위 (In Scope)

- 계약: Asset 스키마 v2(`image/webp` 추가), Drive 중계 파일 메타데이터 계약(새 스키마)
- Backend·iOS·Android: Asset v2 모델 반영
- Android: Google 로그인 + `drive.file` 권한, 사진 권한 흐름, MediaStore 사진 목록에서 1장 선택, 원본 바이트(위치 포함) 읽기, 메타데이터 생성, Drive 중계 폴더에 재개 가능 업로드, 중복 확인, 진행·오류 표시

## 범위 외 (Out of Scope)

- OOS-1: 동영상 업로드
- OOS-2: 여러 장 한 번에 고르기
- OOS-3: 새 사진 자동 감지, 백그라운드·예약 업로드, Wi-Fi·충전 조건 (M1.5)
- OOS-4: 제어 서버 연동(기기 등록, Asset 메타데이터 저장, 푸시) (M2)
- OOS-5: iOS가 이미 받아 Drive에서 지운 사진의 재업로드 방지 (M2, Firestore assets로 판단)
- OOS-6: iOS 앱의 다운로드·iCloud 저장·Drive 사본 삭제 (M3)
- OOS-7: GIF, DNG, AVIF 등 WebP 외 추가 형식. 선택하면 "지원하지 않는 형식"으로 안내
- OOS-8: Hilt(DI), Room(로컬 DB), DataStore. 수동 주입과 SharedPreferences로 대신
- OOS-9: 로그아웃, 계정 전환, 로그아웃 후 데이터 정리
- OOS-10: 실기기에서 실제 Google 로그인·실제 Drive 업로드·위치 EXIF 보존 확인 (수동 QA. Google Cloud 프로젝트에 Android OAuth 클라이언트를 만든 뒤 진행. iOS 클라이언트와 같은 프로젝트)
- OOS-11: Play Console의 `READ_MEDIA_IMAGES` 사용 선언(사진 백업 앱 핵심 기능 사유)과 데이터 보안 양식 (출시 준비 단계)
- OOS-12: 계약 v1 데이터 호환 (운영 데이터가 없어 v1은 받지 않음)

## Acceptance Criteria

- AC-1: `contracts/schemas/asset.schema.json`을 v2로 올린다: `schemaVersion` const 2, `mimeType` 열거에 `image/webp` 추가. 기존 asset fixture 3개를 v2로 갱신하고 `webp-image.json`을 추가한다. 새 계약 `contracts/schemas/drive-relay-file.schema.json`을 정의한다: Drive 중계 파일의 이름 규칙(`<sha256>.<확장자>`), 중계 폴더 이름(`PicGather`), `appProperties`(모두 문자열: `schemaVersion`, `sha256`, `sourceDeviceId`, `mediaType`, `mimeType`, `byteSize`, `capturedAt`. 위치 정보 없음, 키+값 124바이트 이내). fixture 1개 이상. `npm run validate` 통과. `[Contracts]`
- AC-2: Backend `parseAsset`이 v2(`schemaVersion` 2, `image/webp`)를 받고 v1은 거부한다. fixture 왕복·거부 테스트 갱신. `[Backend-only]`
- AC-3: iOS `Asset`이 v2를 받고 v1은 거부한다. `MimeType`에 `webp` 추가. fixture 왕복·거부 테스트 갱신. `[iOS-only]`
- AC-4: Android `Asset`이 v2를 받고 v1은 거부한다. `Asset` ↔ Drive 중계 `appProperties`(문자열 맵) 변환을 두고, `drive-relay-file` fixture로 왕복 테스트한다. `[Android-only]`
- AC-5: 고른 사진의 원본 바이트를 스트리밍으로 읽어 SHA-256(소문자 hex)을 계산한다. `capturedAt`은 ① EXIF `DateTimeOriginal`(+`OffsetTimeOriginal`, 없으면 기기 현재 시간대) ② MediaStore `DATE_TAKEN` 순으로 정하고, 둘 다 없으면 "촬영 시각 없음"으로 거부한다. EXIF는 Android 내장 `android.media.ExifInterface`로 읽는다. `sourceDeviceId`는 처음 한 번 계약 형식(`^[A-Za-z0-9_-]{8,64}$`)으로 무작위 생성해 SharedPreferences에 저장하고 이후 재사용한다. 결과 Asset은 v2 계약을 만족한다. `[Android-only]`
- AC-6: Drive REST(OkHttp)로 ① 휴지통이 아닌 `PicGather` 폴더를 찾고 없으면 만든다 ② 그 폴더에서 `appProperties`의 `sha256`이 같은 휴지통 아닌 파일이 있으면 업로드하지 않고 "이미 올림"을 반환한다 ③ 없으면 재개 가능 업로드(resumable)로 AC-1 규칙의 이름·`appProperties`와 함께 올린다. MockWebServer로 요청 형식(경로, 쿼리, 헤더, 메타데이터)과 업로드 본문 바이트가 원본과 같은지 검증한다. `[Android-only]`
- AC-7: 업로드 중 진행률을 내보내고, 끝나면 성공 / 이미 올림 / 실패(원인)를 구분한다. 401은 권한을 한 번 다시 받아 재시도, 403 rate limit·429·5xx는 지수 백오프로 최대 3번 재시도, 403 `storageQuotaExceeded`는 재시도 없이 "Drive 용량 부족", 네트워크 오류는 "네트워크 오류"로 표시한다. 실패를 성공으로 바꾸지 않는다. `[Android-only]`
- AC-8: 로그인하지 않았으면 로그인 버튼을 보인다. Credential Manager(Sign in with Google)로 로그인하고 AuthorizationClient로 `drive.file` 권한을 받으면 계정(이메일)과 "사진 고르기"를 보인다. 취소·거부·오류는 원인을 화면에 표시한다. 토큰은 앱이 저장하지 않는다(Play services 캐시). 로그인·권한 API는 인터페이스로 감싸 Fake로 테스트한다. `[Android-only]`
- AC-9: 처음 "사진 고르기"를 누를 때 사진 권한을 요청한다 (API 33+ `READ_MEDIA_IMAGES`, API 29~32 `READ_EXTERNAL_STORAGE`, 공통 `ACCESS_MEDIA_LOCATION`, API 34+ `READ_MEDIA_VISUAL_USER_SELECTED`). 부분 접근이면 허용한 사진만 보여 주고 "더 선택"과 "전체 접근이 아님" 안내를 표시한다. 거부하면 이유를 안내하고, 다시 요청할 수 있으면 "다시 요청", 영구 거부면 "설정 열기"를 보인다. 위치 권한(`ACCESS_MEDIA_LOCATION`)이 없으면 위치 없는 바이트로 몰래 올리지 않고 원인을 표시한다. `[Android-only]`
- AC-10: MediaStore 이미지 목록을 최신순으로 보여 주고 1장을 고르게 한다. 고른 사진은 `MediaStore.setRequireOriginal`로 위치 EXIF가 포함된 원본을 읽는다. 계약에 없는 MIME(GIF, DNG 등)이면 "지원하지 않는 형식"을 표시하고 올리지 않는다. 화면 상태는 ViewModel에 두어 화면 회전에도 업로드가 이어진다. 디자인 시스템 토큰(`PgSpacing`, `PicGatherTheme`)을 쓴다. `[Android-only]`

## 기술 의사결정

| 항목 | 결정 | 근거 (기존 패턴 / ADR / 사용자 응답) |
|---|---|---|
| 사진 선택 경로 | MediaStore + 사진 권한 (Photo Picker 아님) | 사용자 응답. Picker가 위치 EXIF를 지운다는 보고, 원본 보장 우선 |
| 권한 요청 시점 | 첫 "사진 고르기" 때 | 사용자 응답 |
| 부분 접근 (API 34+) | 허용한 사진만 + "더 선택" | 사용자 응답 |
| 권한 거부 | 이유 안내 + 다시 요청 / 설정 열기 | 사용자 응답 |
| 추가 형식 | WebP만 (Asset v2) | 사용자 응답. 스키마 변경은 버전을 올린다(`contracts/README.md`) |
| v1 호환 | 받지 않음 | 운영 데이터 없음. 세 플랫폼 동시 갱신 |
| 중복 확인 범위 | Drive 중계 폴더(휴지통 제외)만 | 사용자 응답. iCloud로 간 사진은 M2 (OOS-5) |
| 촬영 시각 | EXIF → MediaStore DATE_TAKEN → 없으면 거부 | 사용자 응답 |
| Drive 연동 | REST 직접 호출 + OkHttp, 업로드는 resumable 하나 | 사용자 응답. simple은 5 MB·메타데이터 불가 (codebase-summary 외부 API 재확인) |
| 재시도 | 401 재인가 1회, 429·5xx·rate limit 지수 백오프 최대 3회, 용량 부족은 재시도 없음 | Drive 공식 오류 가이드 (codebase-summary) |
| 중계 메타데이터 | `appProperties` (앱만 보임, 124바이트 제한), 계약으로 정의 | ADR-0006, Drive 문서 |
| 로그인·권한 | Credential Manager + AuthorizationClient(`drive.file`). 구 GoogleSignIn 사용 안 함 | 사용자 응답, 공식 권장 (구 API deprecated) |
| EXIF | Android 내장 `android.media.ExifInterface` | 사용자 응답 (androidx 미승인) |
| 화면 상태 | ViewModel (lifecycle-viewmodel-compose) | 사용자 응답 |
| DI·저장 | 수동 주입, SharedPreferences (Hilt·Room·DataStore 없음) | Hilt AGP 9 호환 미확인, 범위 최소화 (OOS-8) |
| 모듈 | `core/media`(MediaStore 조회, 원본 읽기, 해시, EXIF, 메타데이터), `provider/gdrive`(Drive REST), `app`(로그인, 권한, 화면, ViewModel). 새 모듈은 `settings.gradle.kts`와 루트 `unitTest`에 등록 | 가이드 4.3절, ADR-0008 (`provider/api` 없음) |
| Android 테스트 대역 | 각 모듈 `src/test`에 둔다 (`core/testing`은 순수 JVM). 계약 fixture를 쓰는 모듈은 `contracts.dir` 시스템 프로퍼티를 넘긴다 | codebase-summary |
| 오류 표현 | 결과 sealed 타입(성공 / 이미 올림 / 실패(원인))으로 반환. 빈 catch 금지 | 공통 원칙 no_silent_errors |
| 매니페스트 | `INTERNET`, 사진 권한(AC-9). minSdk 29 유지 | codebase-summary |

### 승인된 신규 의존성

| 라이브러리 | 버전 | 필요성 | 검토한 대안 |
|---|---|---|---|
| `androidx.credentials:credentials`, `credentials-play-services-auth` | 1.6.0 | Google 로그인(계정 확인) | 구 GoogleSignIn (deprecated) |
| `com.google.android.libraries.identity.googleid:googleid` | 1.2.1 | Sign in with Google 자격 증명 | — |
| `com.google.android.gms:play-services-auth` | 22.0.0 | AuthorizationClient로 `drive.file` 토큰 | 구 GoogleSignIn 범위 요청 (deprecated) |
| `com.squareup.okhttp3:okhttp` | 5.5.1 | Drive REST 호출, 재개 가능 업로드 | HttpURLConnection, google-api-services-drive |
| `com.squareup.okhttp3:mockwebserver3` (테스트) | 5.5.1 | Drive 요청·응답 검증 | HTTP 인터페이스 Fake |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.11.x (stage 30에서 최신 정식판 확인) | 화면 상태 유지 | Compose 기본 상태 |

여기 없는 의존성은 추가하지 않는다. 버전은 `libs.versions.toml`에 둔다.

## 계약 변경

| 계약 파일 | 변경 내용 | 버전 | fixture |
|---|---|---|---|
| `contracts/schemas/asset.schema.json` | `schemaVersion` const 2, `mimeType`에 `image/webp` | 1 → 2 | 기존 3개 v2로 갱신, `webp-image.json` 추가 |
| `contracts/schemas/drive-relay-file.schema.json` (신규) | Drive 중계 파일 이름, 폴더 이름, `appProperties` 문자열 맵 | 1 | `fixtures/drive-relay-file/*.json` 1개 이상 |

## 권한·플랫폼 제약

| 플랫폼 | 권한 / 설정 | 요청 시점 | 거부 시 동작 |
|---|---|---|---|
| android | `READ_MEDIA_IMAGES`(33+) / `READ_EXTERNAL_STORAGE`(29~32), `ACCESS_MEDIA_LOCATION`, `READ_MEDIA_VISUAL_USER_SELECTED`(34+) | 첫 "사진 고르기" | 이유 안내 + 다시 요청 / 설정 열기. 부분 접근은 허용분만 + "더 선택" |
| android | `INTERNET` | 설치 시 (일반 권한) | 해당 없음 |
| android | Google 로그인 + `drive.file` 동의 | 첫 실행 로그인 버튼 | 원인 표시, 다시 시도 가능 |
| ios, backend | 없음 (모델만 변경) | 해당 없음 | 해당 없음 |

엣지 케이스: 권한 거부(AC-9), 네트워크 끊김·쿼터 초과·토큰 만료(AC-7), Drive 용량 부족(AC-7), 대용량 사진(resumable, 스트리밍 해시 — 메모리에 전체를 올리지 않음, AC-5·6). 기기 저장공간은 읽기만 하므로 해당 없음.

## 외부 API 정책 확인 결과

codebase-summary.md "외부 API 정책 재확인" (2026-12-12) 인용:
- `drive.file`로 폴더·파일 생성과 `files.list` 검색 가능. `appProperties`는 설정한 앱만 보이고 키+값 124바이트, 앱별 30개.
- 업로드: simple ≤5 MB·메타데이터 불가, multipart ≤5 MB, resumable 권장. 파일 최대 5 TB, 사용자별 750 GB/일.
- 오류: 401 재인가, 403 rate limit·429·5xx 지수 백오프, 403 `storageQuotaExceeded`는 사용자 안내.
- Android 인가: Credential Manager + AuthorizationClient(play-services-auth 22.0.0) 권장, 구 GoogleSignIn deprecated.
- Play 정책: `READ_MEDIA_IMAGES`는 제한된 권한. 사진 백업이 핵심 기능이면 선언으로 사용 가능 (OOS-11).

## 플랫폼 간 연동 검증 (OOS)

- OOS-10: AC-6 + AC-8의 실제 Google 로그인·Drive 업로드는 실기기 수동 QA.
- OOS-6: AC-1 중계 계약을 iOS가 실제로 읽는 것은 M3 + M4 수동 QA. 같은 Cloud 프로젝트 클라이언트 간 `appProperties`·파일 접근 공유는 `docs/TODO.md` 6번 실험으로 확정.

## 구현 순서

1. AC-1 (계약이 나머지의 입력)
2. AC-2 Backend
3. AC-3 iOS
4. AC-4 Android 모델·중계 메타데이터
5. AC-5 해시·촬영 시각·기기 ID (`core/media`)
6. AC-6 Drive 폴더·중복·업로드 (`provider/gdrive`)
7. AC-7 진행·오류·재시도
8. AC-8 로그인·권한 (`app`)
9. AC-9 사진 권한 흐름
10. AC-10 사진 목록·원본 선택·화면

## 전제 조건 / 가정

- Photo Picker의 위치 EXIF 제거는 개발자 보고 기준이며 공식 문서로 확정하지 않았다. 이번에는 MediaStore 경로로 피한다.
- `MediaStore.setRequireOriginal`은 `ACCESS_MEDIA_LOCATION`이 있어야 원본을 준다. 실제 동작은 실기기 QA(OOS-10)로 확인한다. 테스트는 Robolectric·Fake로 한다.
- 같은 Cloud 프로젝트의 Android·iOS 클라이언트 간 `drive.file` 공유는 조사상 가능성이 높으나 미확정 (`docs/providers/google-drive.md`).

## 미결 사항

없음.
