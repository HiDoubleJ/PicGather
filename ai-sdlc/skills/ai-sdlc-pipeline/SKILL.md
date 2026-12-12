---
name: ai-sdlc-pipeline
description: AI SDLC 파이프라인을 PRD부터 최종 검증까지 실행하는 오케스트레이터. 10-codebase-understanding → 20-grill → 30-tdd → 40-final-verify를 순차 실행하고, stage 간에는 ai-sdlc/workitems/<slug>/*.md handoff 문서로만 context를 넘긴다. 20-grill만 대화형. 사용자가 "workitems/<slug> 파이프라인 실행" 등을 요청할 때 사용. workitem이 없으면 ai-sdlc-create-workitem을 안내.
---
# Skill: 파이프라인 실행

## 목적
사용자가 작성한 PRD 하나로 시작해 구현 + 테스트 + 검증까지 자율 실행한다. 사람 개입은 20-grill뿐이다.

## 입력
- `ai-sdlc/workitems/<slug>/prd.md`, `workitem.yaml`
- `ai-sdlc/project.yaml` (프로젝트 프로필: Phase, 플랫폼, 검증 명령, 계약 위치, extra_policies)

## 출력
- 모든 stage의 handoff 문서 (`ai-sdlc/workitems/<slug>/`)
- 대상 플랫폼 디렉터리에 코드 + 테스트
- `workitem.yaml`의 `status`: `done` 또는 `blocked` (사유는 `blocked_reason`)

## Stage 실행 방법
4개 stage는 skill로 등록하지 않는다. 지시문 파일을 fresh subagent가 읽고 따른다.

| Stage | 지시문 | 실행 위치 | 입력 | 출력 |
|---|---|---|---|---|
| 10 | `ai-sdlc/skills/10-codebase-understanding/SKILL.md` | Agent (fresh subagent) | workitem.yaml | codebase-summary.md |
| 20 | `ai-sdlc/skills/20-grill/SKILL.md` | **main thread** (AskUserQuestion) | prd.md + codebase-summary.md | refined-prd.md |
| 30 | `ai-sdlc/skills/30-tdd/SKILL.md` | Agent (fresh subagent, 구현 성격) | refined-prd.md + codebase-summary.md (+회귀 시 verify-report.md) | impl-report.md + 코드 |
| 40 | `ai-sdlc/skills/40-final-verify/SKILL.md` | Agent (fresh subagent, 검증 성격) | impl-report.md + refined-prd.md + codebase-summary.md | verify-report.md |

subagent 프롬프트에 반드시 넣을 것:
1. "먼저 `<지시문 파일 절대 경로>`를 읽고 그대로 따르라."
2. workitem 디렉터리 절대 경로
3. 입력 handoff 문서 경로
4. `target_repositories`, `contracts_path`, `external_apis` (workitem.yaml에서 읽은 값)
5. "`ai-sdlc/project.yaml`을 읽어 Phase, 플랫폼별 태그·검증 명령·테스트 도구·디자인 시스템·Location-of-Truth를 확인하라."
6. "`ai-sdlc/policies/ai-behavior.yaml`, `gates.yaml`, 그리고 `project.yaml`의 `extra_policies` 파일을 읽고 해당 stage의 gate를 준수하라."
7. (10/30/40) "사용자에게 질문하지 말고, 판단이 필요하면 보수적으로 선택한 뒤 문서에 기록하라."

각 stage가 끝나면 orchestrator가 직접 확인한다:
- 출력 파일이 실제로 생겼는가
- 해당 stage의 deterministic gate를 충족하는가 (`gates.yaml`과 `extra_policies` 파일의 gate 모두, 문서 내용으로 판단)
미충족이면 같은 stage를 1회 재실행하고, 그래도 미충족이면 `blocked`로 처리한다.

## 실행 순서
1. workitem 디렉터리 확인. 없으면 `ai-sdlc-create-workitem` 사용을 안내하고 중단.
2. `ai-sdlc/project.yaml` 확인. `project.name`이나 `platforms`가 비어 있으면 채우라고 안내하고 중단.
3. `status: in_progress`로 갱신.
4. 10 실행 → 20 실행 → 30 실행 → 40 실행.
5. verify-report.md가 PASS면 `status: done`.
6. FAIL이면 실패 진단(verify-report.md)을 넘겨 30으로 회귀 → 40 재실행. 최대 3회. 40은 코드를 고치지 않으므로 수정은 항상 30에서 한다.
7. 3회 후에도 FAIL이면 `status: blocked` + `blocked_reason`.
8. 사용자에게 결과, 변경 파일, 수동 QA 필요 항목(OOS)을 보고한다. **커밋은 사용자가 요청할 때만** 한다.

## 제어 규칙
- 진행·회귀·중단 결정은 이 skill만 내린다. 개별 stage는 자기 산출물만 만든다.
- 20을 제외한 stage는 사용자에게 질문하지 않는다.
- Phase 전환(1 → 2)은 파이프라인이 결정하지 않는다. 전환이 필요해 보이면 보고서에 제안만 한다.
- 오래 걸리는 빌드·테스트(Gradle, xcodebuild 등)는 백그라운드로 실행해도 되지만, 결과를 확인한 뒤 다음 단계로 간다.
