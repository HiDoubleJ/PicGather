# Android: Google Drive 중계 업로드 (android-gdrive-upload)

> 초안 작성: Claude (2026-12-12, 사용자 요청). 마일스톤 M1 (`docs/DEVELOPMENT_GUIDE.md` 5장).

## 목표

PicGather의 목적은 Android 사진을 iCloud 사진에 모으는 것이다 (ADR-0008). 그 첫 구간으로, 사용자가 Android에서 고른 사진을 **원본 그대로 사용자 본인의 Google Drive(중계지)에 올린다.** 이후 iOS 앱(M3)이 이 파일을 받아 iCloud 사진에 저장하고 지운다.

이번 workitem은 사용자가 직접 사진을 골라 올리는 흐름까지만 만든다. 자동 감지·백그라운드 업로드는 M1.5에서 한다.

## 범위 (In Scope)

- Google 계정으로 로그인하고 Drive `drive.file` 권한을 받는다 (ADR-0003)
- 사용자가 사진 1장을 고른다
- 고른 사진을 Drive의 PicGather 중계 폴더에 원본 바이트 그대로 올린다 (재인코딩 금지, EXIF 보존)
- 업로드 파일에 Asset 계약의 메타데이터(sha256, mimeType, byteSize, capturedAt 등)를 붙인다. 위치 정보는 붙이지 않는다
- 같은 사진(같은 SHA-256)을 다시 올리려 하면 올리지 않고 "이미 올림"으로 알린다
- 로그인 상태, 업로드 진행·성공·실패를 화면에 보여 준다 (디자인 시스템 토큰 사용)

## 범위 외 (Out of Scope)

- 새 사진 자동 감지, 백그라운드·예약 업로드, Wi-Fi·충전 조건 (M1.5)
- 여러 장 한 번에 고르기 (M1.5 큐와 함께 검토)
- 동영상 업로드 (사진만. 동영상은 후속 검토)
- 제어 서버(Firebase) 연동: 기기 등록, Asset 메타데이터 저장, iOS로 푸시 (M2)
- iOS 앱의 다운로드·iCloud 저장·Drive 사본 삭제 (M3)
- 로그아웃 이후 데이터 정리, 계정 전환
- 다른 클라우드 (ADR-0008 보류)
- 실기기에서 실제 Google 로그인·실제 Drive 업로드 확인 (수동 QA. Google Cloud 프로젝트에 OAuth 클라이언트를 만든 뒤 진행)

## Acceptance Criteria

- [ ] AC-1: 로그인하지 않은 상태에서는 로그인 버튼이 보이고, 로그인과 `drive.file` 권한 동의를 마치면 계정 표시와 "사진 고르기"가 보인다. 동의를 거부하거나 취소하면 원인을 화면에 표시한다.
- [ ] AC-2: 사용자가 사진 1장을 고르면 원본 바이트로 SHA-256을 계산하고, 사진 파일에서 촬영 시각과 MIME 형식을 읽어 Asset 계약(`contracts/schemas/asset.schema.json`)에 맞는 메타데이터를 만든다. 위치 정보는 메타데이터에 넣지 않는다.
- [ ] AC-3: 고른 사진을 Drive의 PicGather 중계 폴더에 업로드한다. 올라간 파일의 바이트는 원본과 같다(EXIF 포함). 폴더가 없으면 만든다.
- [ ] AC-4: 같은 SHA-256의 사진이 이미 중계 폴더에 있으면 업로드하지 않고 "이미 올림"을 표시한다.
- [ ] AC-5: 업로드 중에는 진행 상태를, 끝나면 성공 또는 실패 원인(네트워크, 권한 만료, Drive 용량 부족 등)을 표시한다. 실패를 성공처럼 보이게 하지 않는다.

## 플랫폼 / 외부 의존성

- 대상 플랫폼: android
- 사용하는 외부 API: Google Drive API (`drive.file`), Google 로그인·권한 요청 (Android용 Google Identity)
- 필요한 권한: 없음을 목표로 함 (Android Photo Picker는 미디어 권한 없이 사용 가능. Grill에서 확인)
- 기타 정책: Android OAuth 클라이언트는 나중에 만들 iOS 클라이언트와 **같은 Google Cloud 프로젝트**에 만든다 (`docs/providers/google-drive.md`). OAuth 클라이언트 값·토큰은 커밋하지 않는다

## 참고사항

- ADR-0001(서버에 사진 없음), ADR-0003(`drive.file`), ADR-0008(범위, Drive는 중계지)
- 계약: `contracts/schemas/asset.schema.json`, Android 모델 `core/model/Asset.kt` (asset-contract-models에서 구현)
- 가이드 4.3절 예정 모듈: `core/media`(해시·EXIF), `provider/gdrive`(Drive 중계), `core/data`(Room)
- 새 라이브러리(Hilt, Google 로그인·Drive 연동, EXIF 읽기 등)는 Grill에서 필요성과 대안을 확인한 뒤 추가한다
- Drive 단순 업로드는 크기 제한이 있어 큰 사진은 재개 가능 업로드가 필요할 수 있다 (stage 10에서 공식 문서 확인)
