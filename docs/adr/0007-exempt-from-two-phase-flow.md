# ADR-0007: 상위 공통 하네스의 2-Phase 흐름을 적용하지 않음

- 상태: 승인 · 날짜: 2026-12-06

## 맥락
PicGather는 `04.AppProject/` 아래로 옮겨 왔고, 상위 `04.AppProject/CLAUDE.md`(공통 하네스)를 따르기로 했다.
상위 하네스는 새 프로젝트에 2-Phase 흐름을 정한다: Phase 1은 순정 Android `app/` 단독 + 로컬 저장, Phase 2는 React + Spring Boot + PostgreSQL (`react-app/`, `server/`, `api/`).

PicGather는 이 흐름과 맞지 않는다.
- iCloud 사진 업로드는 iOS 네이티브 `PHPhotoLibrary`로만 가능하다 (ADR-0002). iOS 동반 앱이 처음부터 필요하다.
- 제어 서버는 Firebase로 정했다 (ADR-0004). 사진 원본은 서버를 거치지 않는다 (ADR-0001).
- Android·iOS·Backend·contracts를 한 저장소에서 함께 다룬다 (ADR-0005, ADR-0006).

2-Phase 흐름을 그대로 적용하면 iOS·Firebase를 걷어 내고 제품을 다시 설계해야 한다.

## 결정
- 2-Phase 흐름과 상위 폴더 구성(`app/`, `react-app/`, `server/`, `api/`)은 적용하지 않는다. `ai-sdlc/project.yaml`에 `phase: exempt`로 표시한다.
- 기술 스택과 구조는 ADR-0001~0006과 `docs/DEVELOPMENT_GUIDE.md`가 기준이다. 개발 순서는 마일스톤(M0~)을 따른다.
- 상위 하네스의 나머지는 따른다: `CLAUDE.md` 맨 위 `@../CLAUDE.md` import, "공통 개발 원칙", "AI-SDLC 개발 프로세스"(공통 `ai-sdlc/` 하네스 + `project.yaml` + `policies/picgather-rules.yaml`).
- 상위 폴더 의미와의 대응: `contracts/`가 상위의 `api/`(플랫폼 간 계약) 역할, `backend/`가 `server/` 역할을 한다.
- Phase 범위 점검은 `project.yaml`의 `phase_exemption.scope`로 대체한다. React·Spring Boot·PostgreSQL 같은 새 플랫폼·서버 스택을 추가하려면 새 ADR이 필요하다.

## 결과
- 공통 하네스 파일(`ai-sdlc/skills`, `templates`, `policies/ai-behavior.yaml`, `policies/gates.yaml`)은 `04.AppProject/00.TEMPLATE/ai-sdlc/`와 같게 유지하고, 직접 고치지 않는다.
- PicGather 고유 규칙(BYOC·사진 개인정보, iCloud 공개 API만, Drive 범위, contracts JSON Schema)은 `ai-sdlc/policies/picgather-rules.yaml`에 둔다.
