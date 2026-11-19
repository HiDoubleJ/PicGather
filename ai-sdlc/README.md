# ai-sdlc (PicGather)

PRD 하나로 시작해 코드베이스 파악 → Grill(질의) → TDD 구현 → 최종 검증까지 진행하는 개발 하네스.
원본 `tms-core-workspace/ai-sdlc` (OpenCode, 웹 FE/BE)를 Claude Code + Android/iOS/Backend 모노레포용으로 변환했다.

## 사용법
1. "`<slug>` workitem 만들어줘" → `ai-sdlc-create-workitem`
2. `ai-sdlc/workitems/<slug>/prd.md` 직접 작성 (범위 외 빈칸 금지)
3. "workitems/`<slug>` 파이프라인 실행해줘" → `ai-sdlc-pipeline`
4. Grill 질문에 답변 → 이후 자동 진행 → `verify-report.md` 확인

## 구조
| 경로 | 내용 |
|---|---|
| `skills/ai-sdlc-pipeline/` | 진입점: 오케스트레이터 (`.claude/skills/`에 링크) |
| `skills/ai-sdlc-create-workitem/` | 진입점: workitem 생성 (`.claude/skills/`에 링크) |
| `skills/10-*` ~ `40-*` | 내부 stage 지시문 (orchestrator가 파일로 읽게 함) |
| `policies/` | `ai-behavior.yaml`(행동 원칙), `gates.yaml`(차단·경고 기준) |
| `templates/` | workitem, handoff 문서 템플릿 |
| `workitems/` | 실제 작업 아이템 |

## 용어
| 용어 | 뜻 |
|---|---|
| AC | 수용 기준. `AC-*` ID, 테스트와 1:1 |
| OOS | 범위 외. `OOS-*` ID. 비어 있으면 범위 리스크 |
| 플랫폼 태그 | `[Contracts]` `[Backend-only]` `[Android-only]` `[iOS-only]` |
| Handoff 문서 | stage 간에 넘기는 markdown. context 격리 수단 |
| Search-Before-Create | 새 코드 작성 직전 필수 검색 절차 (카탈로그 → 같은 플랫폼 → 다른 플랫폼·contracts → 공통화 판단 → 위치) |
| Location-of-Truth | 카테고리별 새 코드의 표준 위치 |
| deterministic / advisory gate | 실패 시 차단 / 경고만 |

상세 변환 내역: `../docs/DEVELOPMENT_GUIDE.md` 6장, 부록 A·B
