# contracts

플랫폼 간 데이터 계약의 단일 출처 (ADR-0006).

- `schemas/<name>.schema.json` — JSON Schema 2020-12
- `fixtures/<name>/*.json` — 예시 데이터. 각 플랫폼은 이 fixture를 자기 모델로 읽고 다시 직렬화하는 테스트를 가진다.
- `npm run validate` — 모든 fixture를 스키마로 검증 (fixture가 없는 스키마는 실패)

규칙: 스키마를 바꾸면 `schemaVersion`을 올리고, 관련 플랫폼의 왕복 테스트를 같은 workitem에서 갱신한다.
