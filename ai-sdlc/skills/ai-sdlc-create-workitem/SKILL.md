---
name: ai-sdlc-create-workitem
description: AI SDLC workitem을 새로 만드는 helper. ai-sdlc/templates/workitem/의 prd.md와 workitem.yaml을 ai-sdlc/workitems/<slug>/로 복사하고 slug와 대상 플랫폼(ai-sdlc/project.yaml의 platforms 중)을 채운다. PRD 본문은 사용자가 직접 쓴다. "새 workitem 만들어줘" 요청이나 파이프라인 실행 전에 사용.
---
# Skill: Work Item 생성

## 지시사항
1. **프로필 확인**: `ai-sdlc/project.yaml`을 읽는다. `project.name`이 비어 있거나 `platforms`가 없으면 먼저 채우라고 안내하고 중단한다.
2. **slug 결정**: 사용자가 준 값을 쓴다. 없으면 한 번 묻는다. 형식 `^[a-z][a-z0-9-]*[a-z0-9]$` (예: `android-photo-picker`).
3. **충돌 확인**: `ai-sdlc/workitems/<slug>/`가 이미 있으면 알리고 중단한다. 덮어쓰지 않는다.
4. **템플릿 복사**: `ai-sdlc/templates/workitem/prd.md`, `workitem.yaml` → `ai-sdlc/workitems/<slug>/`.
5. **slug 채우기**: `slug: ""` → `slug: <slug>`.
6. **대상 플랫폼**:
   - `platforms`가 하나면 그것을 쓴다.
   - 여럿이고 사용자가 말하지 않았으면 AskUserQuestion(multiSelect)으로 `platforms`의 `role` 중 고르게 한다.
   - 고른 플랫폼마다 `target_repositories`에 `{ path: ../../../<platforms[].path>, role: <role> }`를 넣는다.
   - `contracts.path`가 비어 있지 않으면 `contracts_path: ../../../<contracts.path>`, 비어 있으면 `contracts_path: ""`.
7. **외부 API**: 사용하는 외부 API가 있으면 `external_apis`에 채운다 (예: `google-drive`). 모르면 비워 둔다.
8. **안내**: `ai-sdlc/workitems/<slug>/prd.md`를 작성하라고 알린다. 범위 외(Out of Scope)는 비우면 안 된다. 작성 후 "workitems/<slug> 파이프라인 실행"이라고 요청하면 된다.

## 제약
- PRD 내용은 자동으로 만들지 않는다. 사용자가 직접 쓰는 유일한 문서다.
- 이 skill은 파일 생성까지만 한다. 파이프라인 실행은 `ai-sdlc-pipeline`이 한다.
