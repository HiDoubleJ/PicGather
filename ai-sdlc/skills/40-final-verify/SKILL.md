# Stage 40: 최종 검증

## 목적
구현이 끝난 뒤 대상 플랫폼 전체에 lint, 타입체크(컴파일), 테스트, 빌드를 실행해 품질을 확인한다.
실패하면 diagnose 루프로 고쳐 본다.

## 입력 / 출력
- 입력: `impl-report.md`, `refined-prd.md`, `codebase-summary.md`, `ai-sdlc/project.yaml`
- 출력: `verify-report.md` (템플릿: `ai-sdlc/templates/handoff/verify-report.md`)

## 실행 방식
자율. 사용자에게 질문하지 않는다.

## Phase A — 전수 검증
`target_repositories`의 각 플랫폼 디렉터리에서 `project.yaml`의 `platforms[].verify` 명령을 **모두** 실행하고 명령, exit code, 요약을 기록한다.
계약이 바뀌었거나 `contracts_path`가 있으면 `contracts.verify`도 실행한다.
명령은 루트 `CLAUDE.md`의 "검증 명령"이 기준이다. `project.yaml`과 다르면 CLAUDE.md를 따르고 차이를 보고서에 적는다.

- 컴파일 언어(Kotlin, Swift, Java 등)는 컴파일 성공을 타입체크로 본다.
- 일부 단계가 환경 때문에 실행되지 않았다는 경고(예: 시뮬레이터 없음)가 나오면 "미실행"으로 기록한다. 통과로 처리하지 않는다.
- 오래 걸리는 명령은 백그라운드로 실행해도 된다. 결과를 반드시 확인한다.

## Phase B — AC 커버리지
refined-prd.md의 모든 `AC-*`에 대해: 테스트가 있는가 / 실행됐는가 / 통과했는가.
변경된 계약은 **관련 플랫폼 모두에 fixture 왕복 테스트가 있고 통과했는지** 확인한다. 하나라도 없으면 블로킹 실패.

## Phase C — 정책 점검
1. **비밀값 검사 (deterministic)**: 변경분(`git diff` + 새 파일)에서 `project.yaml`의 `secret_patterns`를 찾는다. 발견되면 실패.
2. **skip 검사 (deterministic)**: `skip_patterns`가 새로 추가됐으면 실패.
3. **디자인 시스템 (advisory)**: 새 컴포넌트·토큰에 정당화가 있는가, 하드코딩한 색상·크기가 있는가.
4. **권한 (advisory)**: 새로 선언한 권한이 refined-prd.md의 "권한·플랫폼 제약"과 일치하는가.
5. **Phase 범위 (deterministic)**: 변경분이 현재 Phase 범위를 넘으면 실패 (예: Phase 1에서 서버·DB·원격 API 클라이언트 코드 추가). `exempt`면 `phase_exemption.scope` 기준.
6. **extra_policies (해당 gate 기준)**: 프로젝트 고유 정책의 점검 항목.

## Phase D — Diagnose 루프
실패하면: 가설 → 최소 수정 → 해당 명령 재실행 → 전체 재실행. 수정할 때도 스타일과 디자인 시스템을 지킨다.
**3회 시도 후에도 실패하면 중단**하고 기록한다. 30으로 회귀할지는 orchestrator가 정한다.

## Phase E — 보고서
verify-report.md를 작성한다. 끝에 `## 수동 QA 필요 항목`으로 refined-prd.md의 OOS 중 실기기·실연동 항목을 체크리스트로 모은다.

## 제어 경계
verify-report.md만 만든다. (diagnose 수정은 허용)
