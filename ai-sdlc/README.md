# ai-sdlc

PRD 하나로 시작해 코드베이스 파악 → Grill(질의) → TDD 구현 → 최종 검증까지 진행하는 개발 하네스.
공통 원본은 `04.AppProject/00.TEMPLATE/ai-sdlc/`이고, 각 프로젝트는 이를 복사해 쓴다. 공통 규칙 요약은 `04.AppProject/CLAUDE.md`의 "AI-SDLC 개발 프로세스".

## 처음 설정
1. `project.yaml`을 채운다: 프로젝트 이름, 현재 Phase, 플랫폼(경로·검증 명령·테스트 도구), 프로젝트 문서 위치.
2. 프로젝트 고유 정책(도메인 규칙, 외부 API 범위 등)이 있으면 `policies/` 아래에 파일을 만들고 `project.yaml`의 `extra_policies`에 등록한다.
3. `.claude/skills/`의 두 링크(`ai-sdlc-pipeline`, `ai-sdlc-create-workitem`)가 살아 있는지 확인한다.

## 사용법
1. "`<slug>` workitem 만들어줘" → `ai-sdlc-create-workitem`
2. `ai-sdlc/workitems/<slug>/prd.md` 직접 작성 (범위 외 빈칸 금지)
3. "workitems/`<slug>` 파이프라인 실행해줘" → `ai-sdlc-pipeline`
4. Grill 질문에 답변 → 이후 자동 진행 → `verify-report.md` 확인

## 구조
| 경로 | 내용 | 프로젝트에서 수정 |
|---|---|---|
| `project.yaml` | 프로젝트 프로필 (Phase, 플랫폼, 검증 명령, 계약 위치) | ✅ 채운다 |
| `skills/ai-sdlc-pipeline/` | 진입점: 오케스트레이터 (`.claude/skills/`에 링크) | ❌ |
| `skills/ai-sdlc-create-workitem/` | 진입점: workitem 생성 (`.claude/skills/`에 링크) | ❌ |
| `skills/10-*` ~ `40-*` | 내부 stage 지시문 (orchestrator가 파일로 읽게 함) | ❌ |
| `policies/ai-behavior.yaml`, `gates.yaml` | 공통 행동 원칙, 차단·경고 기준 | ❌ |
| `policies/<프로젝트>.yaml` | 프로젝트 고유 정책 (선택). 공통 파일과 같은 형식(`principles`, `deterministic_gates`, `advisory_gates`)에 더해 `grill_prompts`(20 stage 추가 질문), `codebase_hints`(10 stage 설정 파일 경로)를 둘 수 있다 | ✅ 추가 |
| `templates/` | workitem, handoff 문서 템플릿 | ❌ |
| `workitems/` | 실제 작업 아이템 | ✅ |

공통 파일(❌)을 고쳐야 할 이유가 생기면 프로젝트에서 바로 고치지 말고 `00.TEMPLATE/ai-sdlc/`에 먼저 반영한 뒤 각 프로젝트로 다시 복사한다.
**`ai-sdlc/` 폴더를 통째로 덮어쓰지 않는다** — `project.yaml`, `workitems/`, 프로젝트 정책 파일이 사라진다. 공통 파일만 복사한다 (프로젝트 루트에서):

```bash
T=../00.TEMPLATE/ai-sdlc
rsync -a --delete "$T/skills/" ai-sdlc/skills/
rsync -a --delete "$T/templates/" ai-sdlc/templates/
cp "$T/policies/ai-behavior.yaml" "$T/policies/gates.yaml" ai-sdlc/policies/
cp "$T/README.md" ai-sdlc/README.md
```

workitem은 작게 쪼갠다. 한 workitem 안에서는 모든 AC를 한 번에 구현하고, 상위 지침의 "작은 단위로 진행"은 workitem 크기로 지킨다.

## 용어
| 용어 | 뜻 |
|---|---|
| AC | 수용 기준. `AC-*` ID, 테스트와 1:1 |
| OOS | 범위 외. `OOS-*` ID. 비어 있으면 범위 리스크 |
| 플랫폼 태그 | `project.yaml`의 각 플랫폼 `tag`와 `contracts.tag` (예: `[Android-only]`, `[Contracts]`) |
| Handoff 문서 | stage 간에 넘기는 markdown. context 격리 수단 |
| Search-Before-Create | 새 코드 작성 직전 필수 검색 절차 (카탈로그 → 같은 플랫폼 → 다른 플랫폼·계약 → 공통화 판단 → 위치) |
| Location-of-Truth | 카테고리별 새 코드의 표준 위치 |
| deterministic / advisory gate | 실패 시 차단 / 경고만 |
