# Google Drive

- 확인일: 2026-11-16 (웹 조사)
- 범위: `drive.file` (비민감, 제한 범위 심사·CASA 불필요) — ADR-0003
- 주의: 사용자 기존 파일을 고르게 하려면 Picker가 필요한데, Android용 Picker가 마땅치 않다는 2024년 커뮤니티 제보가 있음 (주 흐름과 무관)
- 출처: https://developers.google.com/workspace/drive/api/guides/api-specific-auth
- 역할: iCloud 사진으로 가는 **유일한 중계지** (ADR-0008). Android 앱이 올리고, iOS 앱이 받아 저장한 뒤 지운다.
- ⚠️ 미확인 (2026-12-12): 같은 Google Cloud 프로젝트의 Android·iOS OAuth 클라이언트가 `drive.file` 접근(앱이 만든 파일 읽기·삭제)을 공유하는지 위 공식 문서에 설명이 없음. M1 착수 전 확인 (`docs/TODO.md`)
- 다음 재확인: M1 `android-gdrive-upload` 10단계
