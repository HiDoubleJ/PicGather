# Stage 20: Grill (PRD 검증)

## 목적
코드베이스 맥락 위에서 PRD를 질의해 비즈니스와 기술 양쪽의 모호함을 없애고, 구현 가능한 refined-prd.md를 만든다.

## 입력 / 출력
- 입력: `prd.md`, `codebase-summary.md`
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

## Phase 1 — 비즈니스
### 1-A. 사전 분석 (묻지 않음)
- PRD가 건드리는 기존 코드·자산·ADR을 정리한다.
- 모호한 지점을 분류한다: AC 모호함 / AC 누락 / **플랫폼 분리 미정** / OOS 누락 / 자산 재사용 여부.

### 1-B. 배치 질문 예시
- AC 누락: "AC-N으로 [동작]을 포함합니까?" → [포함 (Recommended) / 제외 / OOS로 명시]
- 플랫폼 분리: "AC-N은 Android와 iOS가 모두 관여합니까?" → [계약 + 플랫폼별 AC로 분리 (Recommended) / 한 플랫폼만 / 연동은 OOS]
- OOS 확정 (`multiSelect: true`)
- 요금제: "이 기능은 Free/Pro 중 어디에 속합니까?"

### 1-C. 응답 반영
- 각 AC에 고유 `AC-*` ID와 플랫폼 태그(`[Android-only]` / `[iOS-only]` / `[Backend-only]` / `[Contracts]`).
- **두 플랫폼 이상이 관여하면**: ① `[Contracts]` AC(스키마 + fixture)를 먼저 만들고 ② 플랫폼별 AC로 나누고 ③ 실연동·실기기 확인은 `OOS-*`로 기록.
- 새 분기가 생기면 follow-up 배치를 한 번 더.
- 종료 조건: AC ID + 플랫폼 분리 + OOS 확정.

## Phase 2 — 기술
"비즈니스 질문은 끝났습니다. 이제 기술적인 부분을 확인합니다."라고 알린다.

### 2-A. 사전 결정 (묻지 않음)
codebase-summary.md에 기존 패턴이 있으면 그대로 따르고 근거와 함께 기록한다.

### 2-B. 배치 기술 질문 (해당하는 것만)
- **백그라운드**: 실행 조건(Wi-Fi만, 충전 중), 재시도·백오프, 배터리 최적화 예외 요청 여부
- **권한**: 요청 시점(온보딩 vs 첫 사용), 부분 접근(Android 14 선택 사진, iOS limited) 처리
- **미디어**: HEIC/JPEG/동영상/모션포토, 원본 보존, 해시 계산 시점, 대용량 파일
- **외부 API**: OAuth 범위, 쿼터 초과·429 동작, 토큰 만료·재인증 UX
- **데이터**: Firestore 문서 구조, 로컬 DB 스키마, 동기화 상태 전이
- **UX**: 진행 상태 표시, 실패 알림, 설정 화면 위치

### 2-C. AC 구체화
예: "업로드한다" (X) → "WorkManager 고유 작업으로 실행, Wi-Fi 제약, 실패 시 지수 백오프 최대 5회, 동일 SHA-256이면 건너뜀" `[Android-only]` (O)

## Phase 3 — 마무리
한 번의 AskUserQuestion으로 묶는다:
- **구현 순서**: 추천 순서(기본값 `[Contracts]` → `[Backend-only]` → 앱, 의존성과 위험도 순)
- **최종 확인**: AC 목록, 플랫폼 분리, OOS, 주요 기술 결정 요약 → [진행 (Recommended) / 수정 필요]

종료 조건 (모두 충족해야 refined-prd.md 작성):
- 모든 AC에 고유 ID와 플랫폼 태그
- 여러 플랫폼 AC는 계약 AC + 플랫폼별 AC로 분리
- OOS 명시 (실연동·실기기 항목 포함)
- 기술 결정이 AC에 반영됨
- 구현 순서 합의
- 사용자가 "진행" 선택

## 제어 경계
refined-prd.md만 만든다.
