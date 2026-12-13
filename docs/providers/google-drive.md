# Google Drive

- 확인일: 2026-11-16 (웹 조사)
- 범위: `drive.file` (비민감, 제한 범위 심사·CASA 불필요) — ADR-0003
- 주의: 사용자 기존 파일을 고르게 하려면 Picker가 필요한데, Android용 Picker가 마땅치 않다는 2024년 커뮤니티 제보가 있음 (주 흐름과 무관)
- 출처: https://developers.google.com/workspace/drive/api/guides/api-specific-auth
- 역할: iCloud 사진으로 가는 **유일한 중계지** (ADR-0008). Android 앱이 올리고, iOS 앱이 받아 저장한 뒤 지운다.
- 클라이언트 간 `drive.file` 접근 (조사 2026-12-12, `docs/TODO.md` 6번):
  - 판단: **같은 Google Cloud 프로젝트 안이면 Android·iOS 클라이언트가 공유할 가능성이 높음.** 문서에 직접 쓰인 문장은 없어 실험으로 확정한다 (M3 착수 전).
  - 근거 1 (공식): Drive는 앱을 **Cloud 프로젝트 번호(App ID)** 로 식별한다. Picker 문서는 "앱이 사용자 파일에 접근하도록" App ID를 프로젝트 번호로 설정하라고 한다. https://developers.google.com/workspace/drive/picker/guides/web-picker
  - 근거 2 (공식): OAuth에서 프로젝트는 여러 구성 요소(Android, iOS, 웹)로 된 하나의 앱이고, 각 구성 요소가 클라이언트 ID를 가진다. 한 클라이언트에서 받은 동의는 같은 프로젝트의 다른 클라이언트에도 적용된다. https://developers.google.com/identity/protocols/oauth2/cross-client-identity
  - 반대 사례 (비공식): rclone 문서는 client_id를 바꾸면 이전 client_id로 만든 파일이 보이지 않는다고 한다. 다만 사용자가 자기 프로젝트에 새 client_id를 만드는 경우라 **다른 프로젝트**일 가능성이 크다. https://rclone.org/drive/
  - 조건: Android·iOS OAuth 클라이언트를 **반드시 같은 Cloud 프로젝트**에 만든다.
- 다음 재확인: M1 `android-gdrive-upload` 10단계
