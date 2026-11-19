---
name: ai-sdlc-create-workitem
description: PicGather AI SDLC workitem을 새로 만드는 helper. ai-sdlc/templates/workitem/의 prd.md와 workitem.yaml을 ai-sdlc/workitems/<slug>/로 복사하고 slug와 대상 플랫폼(android/ios/backend)을 채운다. PRD 본문은 사용자가 직접 쓴다. "새 workitem 만들어줘" 요청이나 파이프라인 실행 전에 사용.
---
# Skill: Work Item 생성

## 지시사항
1. **slug 결정**: 사용자가 준 값을 쓴다. 없으면 한 번 묻는다. 형식 `^[a-z][a-z0-9-]*[a-z0-9]$` (예: `android-gdrive-upload`).
2. **충돌 확인**: `ai-sdlc/workitems/<slug>/`가 이미 있으면 알리고 중단한다. 덮어쓰지 않는다.
3. **템플릿 복사**: `ai-sdlc/templates/workitem/prd.md`, `workitem.yaml` → `ai-sdlc/workitems/<slug>/`.
4. **slug 채우기**: `slug: ""` → `slug: <slug>`.
5. **대상 플랫폼**: 사용자가 말하지 않았으면 AskUserQuestion(multiSelect)으로 android / ios / backend 중 고르게 하고, 선택되지 않은 항목은 `target_repositories`에서 지운다.
6. **외부 API**: 사용하는 클라우드 API가 있으면 `external_apis`에 채운다 (예: `google-drive`). 모르면 비워 둔다.
7. **안내**: `ai-sdlc/workitems/<slug>/prd.md`를 작성하라고 알린다. 범위 외(Out of Scope)는 비우면 안 된다. 작성 후 "workitems/<slug> 파이프라인 실행"이라고 요청하면 된다.

## 제약
- PRD 내용은 자동으로 만들지 않는다. 사용자가 직접 쓰는 유일한 문서다.
- 이 skill은 파일 생성까지만 한다. 파이프라인 실행은 `ai-sdlc-pipeline`이 한다.
