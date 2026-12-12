# Stage 40: 최종 검증

## 목적
구현이 끝난 뒤 대상 플랫폼 전체에 lint, 타입체크(컴파일), 테스트, 빌드를 실행해 품질을 확인한다.
**코드를 고치지 않는다.** 실패하면 원인을 진단해 verify-report.md에 적고, 수정은 30 회귀에서 한다 (파이프라인이 결정).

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
- **캐시된 결과가 아니라 실제 실행이어야 한다.** 테스트 task가 캐시 때문에 건너뛰어졌으면(up-to-date, from cache 등) 캐시를 무시하는 옵션으로 다시 실행하고 그 결과를 기록한다 (예: Gradle `--rerun-tasks`).
- exit code는 명령별로 실행하고 바로 `$?`를 기록한다. 셸이 zsh일 수 있으므로 파이프(`| tail` 등)로 exit code를 잃지 않게 한다 (필요하면 `bash -c '...; echo $?'`).

## Phase B — AC 커버리지
refined-prd.md의 모든 `AC-*`에 대해: 테스트가 있는가 / 실행됐는가 / 통과했는가.
계약 스키마 또는 fixture가 바뀌었으면 **관련 플랫폼 모두에 fixture 왕복 테스트가 있고 통과했는지** 확인한다. 하나라도 없으면 블로킹 실패.

## Phase C — 정책 점검
**변경분** = `git diff`(tracked 변경) + `git status`의 untracked 파일. `ai-sdlc/workitems/`의 handoff 문서는 비밀값 검사만 하고 나머지 코드 검사 대상에서는 뺀다.

1. **비밀값 검사 (deterministic)**: 변경분 파일 경로를 `project.yaml`의 `secret_patterns.file_names`(glob·파일 이름)와, 변경분 내용을 `secret_patterns.content`(정규식·문자열)와 대조한다. 하나라도 맞으면 실패.
2. **skip 검사 (deterministic)**: `skip_patterns`가 새로 추가됐으면 실패.
3. **디자인 시스템 (advisory)**: 새 컴포넌트·토큰에 정당화가 있는가, 하드코딩한 색상·크기가 있는가.
4. **권한 (advisory)**: 새로 선언한 권한이 refined-prd.md의 "권한·플랫폼 제약"과 일치하는가.
5. **Phase 범위 (deterministic)**: 변경분이 현재 Phase 범위를 넘으면 실패 (예: Phase 1에서 서버·DB·원격 API 클라이언트 코드 추가). `exempt`면 `phase_exemption.scope` 기준.
6. **extra_policies (해당 gate 기준)**: 프로젝트 고유 정책의 점검 항목.

## Phase D — 실패 진단
실패하면 코드를 고치지 않고 원인만 진단한다: 실패 명령·출력 요약 → 가설 → 근거(로그, 파일 위치) → 30에서 고칠 지점.
환경 문제로 보이면(예: 캐시, 도구 미설치) 같은 명령을 조건만 바꿔 다시 실행해 확인할 수 있다. 결과를 FAIL로 기록하면 파이프라인이 30으로 회귀한다.

## Phase E — 보고서
verify-report.md를 작성한다. 끝에 `## 수동 QA 필요 항목`으로 refined-prd.md의 OOS 중 실기기·실연동 항목을 체크리스트로 모은다.

## 제어 경계
verify-report.md만 만든다. 코드·테스트·설정은 수정하지 않는다.
