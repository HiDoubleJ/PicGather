# Asset 계약 모델 (asset-contract-models) — Refined PRD

> 생성: stage 20 (2026-12-08) · 소비: stage 30, 40

## 목표

`contracts/schemas/asset.schema.json`(schemaVersion 1)을 Android·iOS·Backend가 같은 규칙으로 읽고 쓰는 모델을 만든다. M1(업로드)·M2(제어 서버)·M3(iOS 저장)가 모두 Asset 메타데이터를 주고받기 전에 계약 모델을 먼저 고정한다.

## Phase 범위 확인

- 현재 Phase: `exempt` (ADR-0007, `docs/adr/0007-exempt-from-two-phase-flow.md`). 스택은 Android(Kotlin) / iOS(Swift) / Backend(Firebase TS) / contracts(JSON Schema), ADR 0001~0006 기준.
- 범위 밖으로 판단해 제외한 요구: 없음. 모든 AC가 기존 스택·모듈(`core/model`, `PicGatherCore`, `src/contracts`, `contracts/fixtures`) 안이다.

## 범위 (In Scope)

- `contracts/fixtures/asset/`에 HEIC 사진, MP4 동영상 fixture 추가
- 세 플랫폼의 `Asset` 모델과 fixture 왕복 테스트, 잘못된 입력 거부 테스트

## 범위 외 (Out of Scope)

- OOS-1: `asset.schema.json` 변경 (필드 추가, schemaVersion 올림)
- OOS-2: 기존 Device 모델의 검사 수준 정렬 (Android의 schemaVersion 미검사 등). 별도 workitem 후보. 공통 오류 타입·헬퍼를 별도 파일로 옮기는 것은 Device 동작이 바뀌지 않으면 허용한다.
- OOS-3: `mediaType`과 `mimeType`의 짝 검사 (image ↔ image/*). 스키마가 검사하지 않으므로 모델도 검사하지 않는다. 스키마 v2 후보.
- OOS-4: Firestore 저장·조회 코드, 보안 규칙 변경 (M2)
- OOS-5: 실제 파일에서 SHA-256 계산, EXIF·MIME 판별 (M1 `core/media`)
- OOS-6: 업로드·다운로드 흐름, 로컬 DB 엔터티
- OOS-7: 위치 정보·썸네일 필드 (ADR-0001)
- OOS-8: 플랫폼 간 실연동 확인 (한 플랫폼이 쓴 Asset을 다른 플랫폼이 실제 Firestore에서 읽기). 수동 QA(M4) 범위

## Acceptance Criteria

- AC-1: `contracts/fixtures/asset/`에 `heic-image.json`(mimeType `image/heic`), `mp4-video.json`(mediaType `video`, mimeType `video/mp4`, byteSize > 2147483647)을 추가하고, 기존 `jpeg-image.json`과 함께 `npm run validate`를 통과한다. 거부 대상인 잘못된 fixture는 이 폴더에 두지 않는다 (validate가 모든 fixture를 유효해야 한다고 본다). `[Contracts]`
- AC-2: Backend `src/contracts/asset.ts`에 `Asset` 타입과 `parseAsset(input: unknown): Asset`을 둔다. ① `contracts/fixtures/asset/*.json` 모두 파싱 후 원본과 deep-equal ② 알 수 없는 필드, `schemaVersion ≠ 1`, `sha256` 형식(`^[a-f0-9]{64}$`), `sourceDeviceId` 형식(`^[A-Za-z0-9_-]{8,64}$`), `mediaType`·`mimeType` 열거값 밖, `byteSize`가 정수가 아니거나 1 미만이거나 안전 정수 초과, `capturedAt`이 RFC 3339 date-time(시간대 필수)이 아니면 각각 `ContractError`를 던진다. 거부 케이스는 유효한 fixture를 테스트 안에서 변형해 만든다. `[Backend-only]`
- AC-3: Android `core/model`에 `@Serializable data class Asset`(byteSize `Long`, capturedAt `String`, mediaType·mimeType은 `@SerialName` enum)을 둔다. ① fixture 왕복 시 JSON이 원본과 같다 ② 알 수 없는 필드는 `SerializationException` ③ `schemaVersion ≠ 1`, `sha256`·`sourceDeviceId` 형식, `byteSize < 1`, `capturedAt` RFC 3339 위반은 모델 `init`의 `require`로 거부(`IllegalArgumentException`), 열거값 밖은 `SerializationException`. 테스트는 `core/testing`의 `ContractFixtures.load("asset")`를 쓴다. `[Android-only]`
- AC-4: iOS `PicGatherCore`에 `public struct Asset: Codable, Equatable, Sendable`(byteSize `Int64`, capturedAt `String`, mediaType·mimeType은 `String` raw enum)을 둔다. ① fixture 왕복 시 JSON이 원본과 같다 ② 알 수 없는 필드, `schemaVersion ≠ 1`, `sha256`·`sourceDeviceId` 형식, `byteSize < 1`, `capturedAt` RFC 3339 위반은 `ContractError`(필요하면 케이스 추가)로 거부, 열거값 밖은 `DecodingError`. Swift Testing으로 작성. `[iOS-only]`

## 기술 의사결정

| 항목 | 결정 | 근거 (기존 패턴 / ADR / 사용자 응답) |
|---|---|---|
| 검사 범위 | 세 플랫폼 모두 스키마 제약 전부 검사 | 사용자 응답 (Asset은 기기·서버를 오가므로 어디서든 같은 규칙으로 거부) |
| capturedAt | 문자열 유지 + RFC 3339 형식 검사 (시간대 `Z` 또는 `±hh:mm` 필수, 소수점 초 허용) | 사용자 응답. 왕복 시 원문 보존, Device.createdAt도 문자열 |
| byteSize 타입 | Kotlin `Long`, Swift `Int64`, TS `number` + `Number.isSafeInteger` | 동영상은 2 GiB 초과 가능 (codebase-summary) |
| mediaType·mimeType 짝 | 검사하지 않음 | 사용자 응답. 스키마가 단일 출처 (ADR-0006) |
| Android 검증 방식 | `ContractJson`(알 수 없는 키 거부) + 모델 `init { require(...) }` | 새 라이브러리 없이 가능. kotlinx.serialization은 역직렬화 때 init 블록을 실행 |
| 공통 코드 | iOS `ContractError`·`AnyKey`, Backend `ContractError`·기기 ID 패턴을 공유 파일로 옮길지는 stage 30이 판단 (Device 동작 불변 조건) | codebase-summary 재사용 자산 |
| 잘못된 입력 테스트 | 유효 fixture를 테스트 안에서 변형 | 기존 Device 테스트 패턴, validate.mjs 제약 |
| Device | 수정하지 않음 (OOS-2) | 사용자 응답, 범위 밖 개발 금지 |

### 승인된 신규 의존성

없음. (kotlinx.serialization, Codable, Vitest 등 기존 도구만 사용)

## 계약 변경

| 계약 파일 | 변경 내용 | 버전 | fixture |
|---|---|---|---|
| `contracts/schemas/asset.schema.json` | 변경 없음 | 1 (유지) | `fixtures/asset/heic-image.json`, `fixtures/asset/mp4-video.json` 추가 |

## 권한·플랫폼 제약

| 플랫폼 | 권한 / 설정 | 요청 시점 | 거부 시 동작 |
|---|---|---|---|
| android | 없음 (순수 모델) | 해당 없음 | 해당 없음 |
| ios | 없음 (순수 모델) | 해당 없음 | 해당 없음 |
| backend | 없음 | 해당 없음 | 해당 없음 |

엣지 케이스 검토(advisory `grill.edge_cases_considered`): 권한 거부·네트워크·쿼터·토큰 만료·저장공간은 순수 모델이라 해당 없음. 대용량은 byteSize 2 GiB 초과 fixture로 다룬다.

## 외부 API 정책 확인 결과

없음 (`external_apis: []`, codebase-summary.md).

## 플랫폼 간 연동 검증 (OOS)

- OOS-8: "AC-2 + AC-3 + AC-4 실연동(Firestore를 거친 교차 읽기)은 수동 QA 범위". 자동 검증은 같은 fixture를 세 플랫폼이 각각 왕복하는 것으로 대신한다.

## 구현 순서

1. AC-1 (계약 fixture가 다른 AC의 입력)
2. AC-2 Backend (`default_impl_order`: contracts → server → app)
3. AC-3 Android
4. AC-4 iOS

## 전제 조건 / 가정

- picgather-rules `contract_fixture_per_schema`: asset 스키마에 fixture가 있고 세 플랫폼이 왕복 테스트를 갖게 된다.
- picgather-rules `ios_app_tests_unrun_is_uncovered`: 이번 변경은 `PicGatherKit` 패키지 테스트로 검증된다. 앱 타깃 테스트도 `check.sh`가 함께 실행한다.

## 미결 사항

없음.
