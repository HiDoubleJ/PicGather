# Stage 20: Grill (PRD 검증)

## 목적
코드베이스 맥락 위에서 PRD를 질의해 비즈니스와 기술 양쪽의 모호함을 없애고, 구현 가능한 refined-prd.md를 만든다.

## 입력 / 출력
- 입력: `prd.md`, `codebase-summary.md`, `ai-sdlc/project.yaml`
- 출력: `refined-prd.md` (템플릿: `ai-sdlc/templates/handoff/refined-prd.md`)

## 실행 방식
대화형 (main thread). **파이프라인에서 사람이 개입하는 유일한 구간.**

## 기본 원칙
1. **`AskUserQuestion`으로 배치 질문**한다. 자유 텍스트로 질문을 나열하지 않는다.
   - 한 번 호출에 **최대 4개 질문**, 질문당 **선택지 2~4개**. Phase 하나에 질문이 더 많으면 같은 Phase에서 2~3번 연속 호출한다.
   - `header`는 12자 이내 짧은 라벨, `question`은 완전한 문장.
   - **추천 선택지를 첫 번째에 두고 label 끝에 `(Recommended)`**. 근거(코드베이스 패턴, ADR, 정책)는 description에 적는다.
   - "기타" 선택지는 만들지 않는다 (자유 입력은 자동 제공됨).
   - 여러 개를 고를 수 있으면 `multiSelect: true`.
2. **코드베이스·ADR·가이드로 답할 수 있는 것은 묻지 않는다.** 직접 결정하고 refined-prd.md에 근거와 함께 적는다.
3. 이미 결정된 것은 다시 묻지 않는다.
4. 분기는 Phase 사이에서만 생긴다. Phase 순서: 1(비즈니스) → 2(기술) → 3(마무리). 각 Phase 시작 때 한 줄로 알린다.
5. 플랫폼 태그는 `project.yaml`의 `platforms[].tag`와 `contracts.tag`만 쓴다.
6. 시작 전에 `ai-sdlc/policies/ai-behavior.yaml`, `gates.yaml`, `project.yaml`의 `extra_policies` 파일을 읽는다 (main thread라 subagent 프롬프트 주입을 받지 않는다). 프로젝트 고유 원칙(예: 특정 기능은 한 플랫폼에서만 구현)을 AC 분리와 태그에 반영한다.

## Phase 1 — 비즈니스
### 1-A. 사전 분석 (묻지 않음)
- PRD가 건드리는 기존 코드·자산·ADR을 정리한다.
- **Phase 범위 확인**: PRD가 현재 Phase(`project.phase`)에서 허용되는 범위인지 `../CLAUDE.md` 기준으로 본다.
  - Phase 1: 순정 Android `app/` 단독, 로컬 저장. 서버·DB·기기 간 동기화 요구 → 범위 밖 후보.
  - Phase 2: React + Spring Boot + PostgreSQL. 전환은 기능 단위 — 이번 workitem이 옮기는 기능 외의 이전 요구 → 범위 밖 후보.
  - exempt: `phase_exemption.scope`와 해당 ADR 기준. 그 범위 밖 스택·플랫폼 추가 요구 → 범위 밖 후보 (새 ADR이 필요함을 기록).
- 모호한 지점을 분류한다: AC 모호함 / AC 누락 / **플랫폼 분리 미정** / OOS 누락 / 자산 재사용 여부 / **Phase 범위 밖**.

### 1-B. 배치 질문 예시
- AC 누락: "AC-N으로 [동작]을 포함합니까?" → [포함 (Recommended) / 제외 / OOS로 명시]
- 플랫폼 분리: "AC-N은 여러 플랫폼이 관여합니까?" → [계약 + 플랫폼별 AC로 분리 (Recommended) / 한 플랫폼만 / 연동은 OOS]
- Phase 범위 (Phase 1): "AC-N은 Phase 1 범위(서버 없이 로컬 저장)를 넘습니다." → [로컬 저장으로 축소 (Recommended) / OOS로 미룸 / Phase 전환 검토로 기록]
- Phase 범위 (Phase 2): "AC-N은 이번에 옮기는 기능 밖입니다." → [별도 workitem으로 분리 (Recommended) / OOS로 미룸]
- 새 의존성: "AC-N에 [라이브러리]가 필요합니다." → [추가 승인 (Recommended, 필요성·대안을 description에) / 기존 도구로 대체]
- OOS 확정 (`multiSelect: true`)

### 1-C. 응답 반영
- 각 AC에 고유 `AC-*` ID와 플랫폼 태그 하나.
- **두 플랫폼 이상이 관여하면**: ① 계약 AC(`contracts.tag`, 계약 정의 + fixture)를 먼저 만들고 ② 플랫폼별 AC로 나누고 ③ 실연동·실기기 확인은 `OOS-*`로 기록. `contracts.path`가 비어 있는데 여러 플랫폼이 필요하면 미결 사항으로 올린다.
- Phase 범위 밖 요구는 AC에 넣지 않는다. OOS로 적거나 "Phase 전환 검토"로 기록한다 (전환 결정은 사용자 몫).
- 새 분기가 생기면 follow-up 배치를 한 번 더.
- 종료 조건: AC ID + 플랫폼 분리 + OOS 확정 + Phase 범위 확인.

## Phase 2 — 기술
"비즈니스 질문은 끝났습니다. 이제 기술적인 부분을 확인합니다."라고 알린다.

### 2-A. 사전 결정 (묻지 않음)
codebase-summary.md에 기존 패턴이 있으면 그대로 따르고 근거와 함께 기록한다.

### 2-B. 배치 기술 질문 (해당하는 것만)
- **백그라운드**: 실행 조건(Wi-Fi만, 충전 중), 재시도·백오프, 배터리 최적화 예외 요청 여부
- **권한**: 요청 시점(온보딩 vs 첫 사용), 부분 접근 처리, 거부 시 동작
- **미디어·파일**: 형식, 원본 보존, 대용량 처리
- **외부 API**: 인증 범위, 쿼터 초과·429 동작, 토큰 만료·재인증 UX
- **데이터**: 로컬 저장 스키마(Phase 1), 서버 API·DB 스키마(Phase 2), 상태 전이
- **UX**: 진행 상태 표시, 실패 알림, 설정 화면 위치
- `extra_policies` 파일에 `grill_prompts`(business / technical)가 있으면 해당하는 것을 Phase 1·2 질문에 포함한다.

### 2-C. AC 구체화
예: "저장한다" (X) → "Room `NoteEntity`에 저장, 제목 비어 있으면 저장 버튼 비활성, 저장 실패 시 스낵바로 원인 표시" `[Android-only]` (O)

## Phase 3 — 마무리
한 번의 AskUserQuestion으로 묶는다:
- **구현 순서**: 추천 순서(기본값은 `project.yaml`의 `default_impl_order` — 계약 → 서버 → 웹·앱, 의존성과 위험도 순)
- **최종 확인**: AC 목록, 플랫폼 분리, OOS, Phase 범위, 주요 기술 결정 요약 → [진행 (Recommended) / 수정 필요]

종료 조건 (모두 충족해야 refined-prd.md 작성):
- 모든 AC에 고유 ID와 플랫폼 태그
- 여러 플랫폼 AC는 계약 AC + 플랫폼별 AC로 분리
- OOS 명시 (실연동·실기기 항목 포함)
- 모든 AC가 현재 Phase 범위 안
- 기술 결정이 AC에 반영됨
- 구현 순서 합의
- 사용자가 "진행" 선택

## 제어 경계
refined-prd.md만 만든다.
