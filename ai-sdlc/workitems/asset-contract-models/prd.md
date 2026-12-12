# Asset 계약 모델 (asset-contract-models)

> 초안 작성: Claude (2026-12-08, 사용자 요청). 하네스 실전 검증용 첫 workitem (`docs/TODO.md` 5번).

## 목표

`contracts/schemas/asset.schema.json`(schemaVersion 1)은 스키마와 fixture만 있고, 이를 읽고 쓰는 플랫폼 모델이 없다.
M1(Android 업로드), M2(제어 서버), M3(iOS 저장)가 모두 Asset 메타데이터를 주고받으므로, 세 플랫폼에 같은 계약의 모델을 먼저 만들어 둔다.
이미 있는 Device 모델과 같은 방식(모델 + fixture 왕복 테스트)을 따른다.

## 범위 (In Scope)

- Android `core/model`: `Asset` 모델과 fixture 왕복 테스트
- iOS `PicGatherKit/PicGatherCore`: `Asset` 모델과 fixture 왕복 테스트
- Backend `src/contracts`: `Asset` 타입, `parseAsset` 파서, fixture 기반 테스트
- `contracts/fixtures/asset/`: 동영상 등 스키마의 다른 값을 보여 주는 fixture 보강 (필요할 때)

## 범위 외 (Out of Scope)

- 스키마 자체의 변경 (필드 추가, schemaVersion 올림)
- Firestore 저장·조회 코드, 보안 규칙 변경 (M2)
- 실제 파일에서 SHA-256 계산, EXIF·MIME 판별 (M1 `core/media`)
- 업로드·다운로드 흐름, 로컬 DB(Room 등) 엔터티
- 위치 정보·썸네일 필드 (ADR-0001: 서버에 사진 데이터 없음)
- 실기기·플랫폼 간 실연동 확인

## Acceptance Criteria

- [ ] AC-1: 모든 Asset fixture가 스키마 검증(`npm run validate`)을 통과하고, `mediaType`의 두 값(image, video)을 각각 보여 주는 fixture가 있다.
- [ ] AC-2: 세 플랫폼 모두 Asset fixture를 자기 모델로 읽어 다시 직렬화하면 원본 JSON과 같다.
- [ ] AC-3: 세 플랫폼 모두 스키마에 없는 필드가 있으면 거부한다 (`additionalProperties: false`).
- [ ] AC-4: 세 플랫폼 모두 `schemaVersion`이 1이 아니면 거부한다.
- [ ] AC-5: 스키마의 제약(`sha256` 형식, `sourceDeviceId` 형식, `mediaType`·`mimeType` 열거값, `byteSize` ≥ 1, `capturedAt` date-time)을 어기면 거부한다. 플랫폼별로 어디까지 검사할지는 Grill에서 정한다.

## 플랫폼 / 외부 의존성

- 대상 플랫폼: android, ios, backend (+ contracts fixture)
- 사용하는 외부 API: 없음
- 필요한 권한: 없음
- 기타 정책: 새 라이브러리 추가 없음 (기존 kotlinx.serialization, Codable, TypeScript만 사용)

## 참고사항

- 계약: `contracts/schemas/asset.schema.json`, `contracts/fixtures/asset/jpeg-image.json`
- 기존 패턴: Device 모델 — Android `core/model/Device.kt`·`DeviceContractTest.kt`, iOS `PicGatherCore/Device.swift`·`DeviceContractTests.swift`, Backend `src/contracts/device.ts`
- ADR-0001(BYOC, 서버에 사진 데이터 없음), ADR-0006(contracts JSON Schema 단일 출처)
