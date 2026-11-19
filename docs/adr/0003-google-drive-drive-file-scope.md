# ADR-0003: Google Drive는 drive.file 범위만 사용

- 상태: 승인 · 날짜: 2026-11-19

## 결정
`https://www.googleapis.com/auth/drive.file`만 요청한다. 앱이 만든 파일만 접근하므로 이 앱의 용도(업로드 + iOS 중계)에 충분하다.

## 근거
`drive.file`은 비민감 범위다. 전체 Drive 범위는 제한 범위라서 심사가 필요하고, 서버에 저장·전송하면 보안 평가(CASA)까지 받아야 한다. 범위를 넓히려면 새 ADR이 필요하다.

참고: `docs/providers/google-drive.md`
