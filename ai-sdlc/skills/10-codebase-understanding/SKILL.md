# Stage 10: 코드베이스 파악

## 목적
대상 플랫폼의 기존 코드, 공통 자산, 디자인 시스템, 코드 스타일, 플랫폼 제약, 계약, 외부 API 정책, 현재 Phase를 정리해서
후속 stage가 기존 자산을 재사용하고 컨벤션과 Phase 범위를 지키게 한다.

## 입력 / 출력
- 입력: `workitem.yaml` (`target_repositories`, `contracts_path`, `external_apis`), `ai-sdlc/project.yaml`
- 출력: `workitems/<slug>/codebase-summary.md` (템플릿: `ai-sdlc/templates/handoff/codebase-summary.md`)

## 실행 방식
자율. 사용자에게 질문하지 않는다.

## 핵심 원칙: 최소 코드, 최대 md
1. markdown 문서를 먼저 읽는다.
2. markdown으로 답을 얻은 정보는 코드로 다시 확인하지 않는다.
3. 코드 샘플링은 markdown이 다루지 않는 항목에만 한다. **플랫폼당 최대 5개 파일, 파일당 100줄.** 소스·테스트 코드 파일만 센다. 빌드 설정·매니페스트(예: `build.gradle.kts`, `Package.swift`, `package.json`)는 세지 않는다.
4. 가이드와 코드가 명백히 모순될 때만 코드를 우선한다 (Phase D).

## Phase A — 문서 1차 수집 (가장 먼저)

### A-1. AI 가이드 (우선순위 순, 있으면 모두 읽음)
1. 작업 대상에 가까운 nested `CLAUDE.md` / `AGENTS.md` (예: `app/CLAUDE.md`)
2. 루트 `CLAUDE.md` (`@import`가 있으면 따라 읽기 — 상위 `../CLAUDE.md` 공통 하네스 포함)
3. 루트 `AGENTS.md`

### A-2. 프로젝트 문서 (`project.yaml`의 `docs`)
- `docs.guide` (관련 장만)
- `docs.adr_dir/*.md` — 현재 유효한 결정 목록
- `docs.external_api_policies_dir/*.md` — `external_apis`에 해당하는 것
- `contracts_path`가 있으면 계약 파일 — 스키마(또는 API) 이름, 식별자, 필수 필드만
- 각 플랫폼 `README.md` (있으면)

### A-3. 추출 체크리스트 (모두 채운다. 출처 경로를 같이 적는다)
- [ ] **현재 Phase** (`project.yaml`의 `project.phase`)와 그 Phase에서 허용되는 범위 (`../CLAUDE.md`). `exempt`면 `phase_exemption`의 ADR을 읽고 scope를 기록
- [ ] 빌드 / 테스트 / lint 명령 (`project.yaml`의 `verify`와 루트 `CLAUDE.md`가 다르면 표시)
- [ ] 언어·프레임워크·주요 라이브러리 버전
- [ ] 코드 스타일 (네이밍, 패키지 구조, 에러 처리)
- [ ] 모듈 구조와 Location-of-Truth (새 코드가 들어갈 위치)
- [ ] 공통 코드 인벤토리
- [ ] 디자인 시스템 (`kind`가 app/web인 플랫폼의 `design_system`) — 없으면 "없음"
- [ ] 테스트 인프라 (프레임워크, Fake, fixture 위치 — `test_tools`와 대조)
- [ ] **플랫폼 제약**: 대상 플랫폼의 SDK/런타임 버전(예: Android minSdk/targetSdk/compileSdk, iOS 배포 타깃, JDK·Node 버전), 선언된 권한(예: `AndroidManifest.xml`, `Info.plist` usage description)
- [ ] **백그라운드 실행 방식**: 예) WorkManager 제약, BGTask identifier, 스케줄러, 푸시 설정 — 해당 없으면 "해당 없음"
- [ ] **계약** (`contracts_path`가 있을 때): 스키마 목록, fixture 현황(스키마별 개수·위치), 검증 방식(`contracts.verify`가 무엇을 검사하는지 — 예: fixture 폴더의 파일은 모두 유효해야 하는지, 거부 사례 fixture를 지원하는지)
- [ ] **계약 ↔ 플랫폼 모델 매핑** (`contracts_path`가 있을 때): 계약 항목별 각 플랫폼 대응 타입 위치
- [ ] **외부 API 정책 재확인**: `external_apis`마다 **공식 문서를 웹에서 다시 확인**해 범위, 쿼터, 심사 요건, 확인일을 기록. 확인하지 못하면 "미확인"과 이유를 적는다. `external_apis`가 비어 있으면 "없음"이라고 적는다. 바뀐 점이 있으면 `docs.external_api_policies_dir` 갱신을 "후속 제안"에 적는다 (직접 수정하지 않음).
- [ ] 비밀값 관리 방식 (예: `local.properties`, xcconfig, `.env`, 서버 설정 파일 위치)
- [ ] 금지 사항 / 안티패턴

## Phase B — 코드 보충 (Phase A에서 비어 있는 항목만)
`extra_policies` 파일에 `codebase_hints`(build / lint / test / secrets)가 있으면 아래 표의 예시 대신 그 경로를 먼저 본다.

| 비어 있는 항목 | 설정 파일 | 구조 추론 | 코드 샘플링 |
|---|---|---|---|
| 빌드·테스트 명령 | 빌드 스크립트·의존성 목록 (예: `gradle/libs.versions.toml`, `*.gradle.kts`, `package.json`, `Package.swift`) | — | — |
| 정적 분석 | lint 설정 (예: `detekt.yml`, `.editorconfig`, `.swiftlint.yml`, `eslint.config.*`) | — | — |
| 모듈 구조 | 모듈 선언 (예: `settings.gradle.kts`, workspace 설정) | 1 depth 리스팅 | — |
| 디자인 시스템 | 테마·토큰 파일 1개 | 컴포넌트 파일명 리스팅 | 공개 시그니처만 |
| 공통 코드 | — | 공통 모듈 리스팅 (파일명만) | 용도가 불분명한 1~2개 |
| 테스트 인프라 | 테스트 설정 | 테스트 소스셋 위치 | 테스트 1개 |

## Phase C — 플랫폼 간 관계 (대상 플랫폼이 2개 이상이거나 `contracts_path`가 있을 때)
- 계약과 각 플랫폼 모델이 같은 정의를 따르는지 (fixture 왕복 테스트 존재 여부)
- 플랫폼 간에 같은 개념이 따로 정의된 곳 (cross-boundary 중복 후보)
- 기존 코드를 고쳐야 일관성이 맞을 수 있는 지점(범위 밖 수정 후보, 예: 공통 타입이 다른 모델 파일 안에 있음, 플랫폼마다 검증 동작이 다름)은 "Grill 확인 필요"로 기록한다. 직접 판단하지 않는다.
- Phase 2 이전 작업이면(`workitem.yaml`의 `migration_source`가 있으면): 원본(Phase 1 `app/`)의 해당 기능 위치와 동작 — 회귀 비교 기준으로 기록

## Phase D — 신뢰도 점검 (advisory)
1. 가이드 파일 수정일이 최근 커밋보다 6개월 이상 오래됐으면 "⚠️ 오래됨".
2. 가이드가 말하는 핵심 도구 1개가 실제 설정에 있는지 확인.
3. 명백한 모순이면 "⚠️ 가이드와 불일치, 실제 기준"으로 표시.

## Greenfield 처리
코드가 거의 없으면 인벤토리에 "없음"을 적고, Location-of-Truth 표는 `project.yaml`의 `location_of_truth`(비어 있으면 `docs.guide`의 예정 구조)로 채운다. 둘 다 없으면 "미정"과 제안 위치를 적는다.

## 제어 경계
codebase-summary.md만 만든다. 다른 파일은 수정하지 않는다.
