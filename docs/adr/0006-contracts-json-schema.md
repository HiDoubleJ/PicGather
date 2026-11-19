# ADR-0006: 플랫폼 간 계약은 contracts/의 JSON Schema가 단일 출처

- 상태: 승인 · 날짜: 2026-11-19

## 결정
Firestore 문서, FCM payload, 중계 파일 메타데이터의 형식은 `contracts/schemas/*.schema.json`(JSON Schema 2020-12)로 정의한다. 예시 데이터는 `contracts/fixtures/<schema>/*.json`에 둔다.

## 결과
- `contracts/`의 `npm run validate`가 모든 fixture를 스키마로 검증한다.
- 각 플랫폼은 같은 fixture를 자기 모델로 역직렬화·재직렬화하는 테스트를 가진다.
- 플랫폼별로 따로 스키마를 정의하는 것은 금지한다.
