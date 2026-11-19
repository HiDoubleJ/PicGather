# ADR-0004: 제어 서버는 Firebase

- 상태: 승인 · 날짜: 2026-11-19

## 결정
Firebase Auth, Firestore, FCM, Cloud Functions(TypeScript)를 쓴다. 테스트는 Firebase Emulator Suite로 하고, 실제 프로젝트는 테스트에서 호출하지 않는다.

## 근거
1인 개발이라 운영 부담을 최소화한다. 메타데이터만 다루므로(ADR-0001) 비용이 작다.
