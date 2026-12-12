# Stage 30: TDD (테스트 주도 구현)

## 목적
refined-prd.md의 AC를 vertical slice(RED → GREEN → REFACTOR)로 하나씩 구현한다.

## 입력 / 출력
- 입력: `refined-prd.md`, `codebase-summary.md`, `ai-sdlc/project.yaml`, (회귀 시) `verify-report.md`
- 출력: `impl-report.md` (템플릿: `ai-sdlc/templates/handoff/impl-report.md`) + 대상 플랫폼 코드·테스트

## 실행 방식
자율. 사용자에게 질문하지 않는다. 판단이 필요하면 보수적으로 선택하고 impl-report.md에 기록한다.

## Phase A — 준비
1. refined-prd.md의 AC, 구현 순서, 기술 의사결정, 계약 변경, 권한·플랫폼 제약을 읽는다.
2. codebase-summary.md의 코드 스타일, 공통 자산, 디자인 시스템, Location-of-Truth, 테스트 인프라를 숙지한다.
3. `project.yaml`에서 대상 플랫폼의 `test_tools`, `design_system`, `location_of_truth`를 확인한다.
4. 회귀 실행이면 verify-report.md "실패 진단"의 항목만 고친다.

## Phase B — AC 단위 반복
순서는 refined-prd.md의 "구현 순서"를 따른다 (없으면 `default_impl_order`).

### RED
- AC에 대응하는 테스트를 먼저 쓰고, **실패하는 것을 실행해서 확인**한다.
- **컴파일 실패만으로는 RED가 아니다.** 최소 골격(검증 없는 타입·함수)으로 컴파일되게 한 뒤, 테스트가 동작 이유(기대값 불일치, 거부되지 않음 등)로 실패하는 것을 RED로 기록한다.
- 실패하는 테스트를 먼저 만들 수 없는 AC(예: 계약 fixture만 추가하는 AC)는 대체 증거(예: 파일 부재 확인)를 RED로 남기고 이유를 적는다.
- AC가 규칙 집합을 가리키면(예: "스키마 제약 전부 검사") 그 집합에 속한 거부 케이스는 AC 범위 안이다.
- 공개 인터페이스로 동작을 검증한다. 구현 세부사항을 테스트하지 않는다.
- 도구는 대상 플랫폼의 `test_tools`를 따른다. 기존 테스트가 다른 프레임워크를 쓰면 기존 것을 따른다.
- 계약 AC: `contracts_path`에 계약과 fixture를 추가하고 `contracts.verify`로 확인한다.
- 계약을 쓰는 플랫폼은 **같은 fixture를 읽어 모델로 바꾸고 다시 직렬화하는 왕복 테스트**를 둔다.

### GREEN
테스트를 통과시키는 최소 코드를 쓰고, 통과를 확인한다.

#### Search-Before-Create (모든 신규 공개 타입·함수·컴포넌트와 검증 단위 작성 직전 필수. private 헬퍼는 제외)
1. **카탈로그 재확인**: codebase-summary.md의 공통 자산, 디자인 시스템, Location-of-Truth.
2. **같은 플랫폼 검색**: `grep` / `ast-grep`으로 이름, 시그니처, 기능 키워드.
3. **다른 플랫폼 + 계약 검색**: 같은 개념(도메인 모델, 상태, 에러 코드)이 다른 플랫폼이나 `contracts_path`에 있는지. `migration_source`가 있으면 그 원본도 검색한다.
4. **공통화 후보 판단**: (a) 3번째 등장(rule-of-three) (b) 여러 플랫폼에 같은 의도(cross-boundary) (c) 인프라 성격(검증, 포맷, 에러) (d) 외부 계약(스키마, 에러 코드, 푸시 payload). 해당하면 후보로 기록. cross-boundary 데이터 형식이면 계약으로 올릴 것을 제안.
5. **위치 결정**: Location-of-Truth를 따른다. 매핑이 없으면 새 위치를 impl-report.md에 적는다.

결과는 impl-report.md "Search-Before-Create 기록"에 한 줄씩 남긴다. **못 찾은 경우도 기록한다.**

공통화 후보인데 지금 공통화하지 않으면 코드에 주석을 단다:
`// SHARED-CANDIDATE: <카테고리>. 사유: <이유>.`
- 해당 언어의 주석 문법을 쓴다 (예: Kotlin·Swift·TS `//`, YAML·셸 `#`).
- 선언의 doc comment **위**에 둔다. doc comment와 선언 사이에 두지 않는다 (예: SwiftLint `orphaned_doc_comment` 위반).

#### 디자인 시스템 (`kind`가 app/web인 플랫폼)
- `design_system`의 토큰·컴포넌트(없으면 프레임워크 기본 테마, 예: `MaterialTheme`)만 사용. 색상·크기·폰트 하드코딩 금지.
- 새 컴포넌트·토큰은 impl-report.md에 정당화를 적는다.

### REFACTOR
green 상태에서 정리하고, 해당 테스트를 다시 실행해 green인지 확인한다. 다음 AC로 가기 전에 이전 테스트가 깨지지 않았는지 확인한다.

## Phase C — Diagnose 루프
테스트가 예상대로 동작하지 않으면: 가설 → 최소 실험 → 수정 → 전체 스위트 재실행.
**같은 AC에서 3회 연속 실패하면 `blocked`로 기록**하고 다음 AC로 간다.

## Phase D — 보고서
모든 AC를 처리한 뒤, impl-report.md를 쓰기 전에 대상 플랫폼의 `verify` 명령 전체(lint·정적분석 포함)를 한 번 실행한다. 실패하면 고치고 다시 실행한다.
그다음 impl-report.md를 작성한다. 실행한 명령과 exit code를 "실행 증거"에, AC별 RED·GREEN 증거를 "RED → GREEN 기록"에 남긴다.

## 금지 사항
- AC에 없는 기능이나 테스트를 추가하지 않는다. 현재 Phase 범위 밖 구현(예: Phase 1에서 서버·DB)을 하지 않는다.
- 테스트 없이 코드를 쓰지 않는다. 테스트를 한꺼번에 쓰고 구현을 나중에 하지 않는다 (horizontal slice 금지).
- **테스트에서 실제 외부 API나 실제 서버·클라우드 프로젝트를 호출하지 않는다.** Fake, stub, MockWebServer, Emulator, Testcontainers 같은 대역을 쓴다.
- **`project.yaml`의 `skip_patterns`로 테스트를 우회하지 않는다.** 안 되면 blocked로 기록한다.
- **비밀값, 실사용자 데이터, 실계정 정보를 코드나 fixture에 넣지 않는다.** `project.yaml`의 `secret_patterns.file_names`에 맞는 파일을 만들지 않고, `secret_patterns.content`에 맞는 내용을 쓰지 않는다.
- 계약이 있는 프로젝트에서 계약을 거치지 않고 플랫폼별로 따로 데이터 형식을 정의하지 않는다.
- 빈 catch, 실패를 성공으로 바꾸는 처리로 에러를 숨기지 않는다.
- 라이브러리·프레임워크를 새로 추가하지 않는다. 꼭 필요하면 blocked로 기록하고 필요성과 대안을 impl-report.md에 적는다.
- 관련 없는 코드를 고치지 않는다. 발견한 문제는 기록만 한다.
- Search-Before-Create와 공통화 후보 검토를 건너뛰지 않는다.
- 커밋하지 않는다 (orchestrator가 사용자 요청 시 처리).

## 제어 경계
코드 + impl-report.md만 만든다.
