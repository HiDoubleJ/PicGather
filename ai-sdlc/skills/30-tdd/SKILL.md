# Stage 30: TDD (테스트 주도 구현)

## 목적
refined-prd.md의 AC를 vertical slice(RED → GREEN → REFACTOR)로 하나씩 구현한다.

## 입력 / 출력
- 입력: `refined-prd.md`, `codebase-summary.md`, (회귀 시) `verify-report.md`
- 출력: `impl-report.md` (템플릿: `ai-sdlc/templates/handoff/impl-report.md`) + 대상 플랫폼 코드·테스트

## 실행 방식
자율. 사용자에게 질문하지 않는다. 판단이 필요하면 보수적으로 선택하고 impl-report.md에 기록한다.

## Phase A — 준비
1. refined-prd.md의 AC, 구현 순서, 기술 의사결정, 계약 변경, 권한·플랫폼 제약을 읽는다.
2. codebase-summary.md의 코드 스타일, 공통 자산, 디자인 시스템, Location-of-Truth, 테스트 인프라를 숙지한다.
3. 회귀 실행이면 verify-report.md의 실패 항목만 고친다.

## Phase B — AC 단위 반복
기본 순서: `[Contracts]` → `[Backend-only]` → `[Android-only]` / `[iOS-only]` (refined-prd.md의 순서가 우선).

### RED
- AC에 대응하는 테스트를 먼저 쓰고, **실패하는 것을 실행해서 확인**한다.
- 공개 인터페이스로 동작을 검증한다. 구현 세부사항을 테스트하지 않는다.
- 플랫폼별 도구:
  - **Contracts**: `contracts/fixtures/<schema>/`에 fixture 추가 → `npm run validate`
  - **Android**: JUnit + MockK + Turbine + kotlinx-coroutines-test. Android 의존 코드는 Robolectric, HTTP는 OkHttp MockWebServer, 워커는 `androidx.work:work-testing`.
  - **iOS**: Swift Testing (기존이 XCTest면 XCTest). HTTP는 `URLProtocol` stub. PhotoKit은 프로토콜로 감싸고 Fake로 대체.
  - **Backend**: Vitest. Firestore·보안 규칙은 Firebase Emulator + `@firebase/rules-unit-testing`.
- 계약을 쓰는 플랫폼은 **같은 fixture를 읽어 모델로 바꾸고 다시 직렬화하는 왕복 테스트**를 둔다.

### GREEN
테스트를 통과시키는 최소 코드를 쓰고, 통과를 확인한다.

#### Search-Before-Create (모든 신규 타입·함수·컴포넌트 작성 직전 필수)
1. **카탈로그 재확인**: codebase-summary.md의 공통 자산, 디자인 시스템, Location-of-Truth.
2. **같은 플랫폼 검색**: `grep` / `ast-grep`으로 이름, 시그니처, 기능 키워드.
3. **다른 플랫폼 + `contracts/` 검색**: 같은 개념(예: `AssetHash`, `SyncState`, 에러 코드)이 다른 플랫폼에 있는지.
4. **공통화 후보 판단**: (a) 3번째 등장(rule-of-three) (b) 여러 플랫폼에 같은 의도(cross-boundary) (c) 인프라 성격(검증, 포맷, 에러) (d) 외부 계약(스키마, 에러 코드, 푸시 payload). 해당하면 후보로 기록. cross-boundary 데이터 형식이면 `contracts/` 스키마로 올릴 것을 제안.
5. **위치 결정**: Location-of-Truth를 따른다. 매핑이 없으면 새 위치를 impl-report.md에 적는다.

결과는 impl-report.md "Search-Before-Create 기록"에 한 줄씩 남긴다. **못 찾은 경우도 기록한다.**

공통화 후보인데 지금 공통화하지 않으면 코드에 주석을 단다:
`// SHARED-CANDIDATE: <카테고리>. 사유: <이유>.`

#### 디자인 시스템
- Compose: `MaterialTheme`과 `core/designsystem`의 토큰·컴포넌트만 사용. 색상·dp·sp 하드코딩 금지.
- SwiftUI: `DesignSystem` 모듈의 토큰·컴포넌트만 사용.
- 새 컴포넌트·토큰은 impl-report.md에 정당화를 적는다.

### REFACTOR
green 상태에서 정리하고, 다시 green인지 확인한다. 다음 AC로 가기 전에 이전 테스트가 깨지지 않았는지 확인한다.

## Phase C — Diagnose 루프
테스트가 예상대로 동작하지 않으면: 가설 → 최소 실험 → 수정 → 전체 스위트 재실행.
**같은 AC에서 3회 연속 실패하면 `blocked`로 기록**하고 다음 AC로 간다.

## Phase D — 보고서
모든 AC를 처리한 뒤 impl-report.md를 작성한다. 실행한 명령과 exit code를 "실행 증거"에 남긴다.

## 금지 사항
- AC에 없는 기능이나 테스트를 추가하지 않는다.
- 테스트 없이 코드를 쓰지 않는다. 테스트를 한꺼번에 쓰고 구현을 나중에 하지 않는다 (horizontal slice 금지).
- **테스트에서 실제 외부 API나 실제 Firebase 프로젝트를 호출하지 않는다.**
- **`@Ignore`, `XCTSkip`, `.skip`, `.only`로 테스트를 우회하지 않는다.** 안 되면 blocked로 기록한다.
- **비밀값, 실사진, 실계정 정보를 코드나 fixture에 넣지 않는다.**
- `contracts/`를 거치지 않고 플랫폼별로 따로 데이터 형식을 정의하지 않는다.
- 관련 없는 코드를 고치지 않는다. 발견한 문제는 기록만 한다.
- Search-Before-Create와 공통화 후보 검토를 건너뛰지 않는다.
- 커밋하지 않는다 (orchestrator가 사용자 요청 시 처리).

## 제어 경계
코드 + impl-report.md만 만든다.
