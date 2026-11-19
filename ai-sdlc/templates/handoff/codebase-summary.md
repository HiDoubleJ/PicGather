# 코드베이스 요약

> 생성: stage 10 · 소비: stage 20, 30, 40

## AI 가이드 출처

| 플랫폼 | 1차 출처 (CLAUDE.md 등) | 2차 출처 (docs/, adr/, providers/) | 코드 샘플링 (보충) | 신뢰도 |
|---|---|---|---|---|
| android | | | | ✅ / ⚠️ |

## 프로젝트 문서 요약

- **유효한 ADR**: (번호 — 한 줄 요약)
- **개발 지침 관련 장**: (DEVELOPMENT_GUIDE.md에서 이번 작업과 관련된 내용)

## 플랫폼별 구조

### android
- 언어·주요 라이브러리 (버전) — 출처
- 모듈 구조
- 빌드/테스트/lint 명령
- 코드 스타일 (네이밍, 패키지, 에러 처리)
- 테스트 인프라 (프레임워크, Fake, fixture 위치)

### ios
(같은 항목)

### backend
(같은 항목 + Firestore 컬렉션, 보안 규칙, Functions 트리거)

## 플랫폼 제약

| 항목 | android | ios |
|---|---|---|
| SDK / 배포 타깃 | minSdk / targetSdk / compileSdk | iOS 배포 타깃 |
| 선언된 권한 | | |
| 백그라운드 실행 | WorkManager 제약 | BGTask / 푸시 |

## 공통 코드 / 재사용 자산

### 인벤토리
| 플랫폼 | 카테고리 | 경로 | 이름 | 용도 |
|---|---|---|---|---|

### Location-of-Truth 매핑
| 플랫폼 | 카테고리 | 표준 위치 | 새 코드 작성 규칙 |
|---|---|---|---|
| android | 도메인 모델 | `core/model` | |
| android | 디자인 토큰·컴포넌트 | `core/designsystem` | |
| android | 테스트 Fake·fixture | `core/testing` | |
| android | 클라우드 어댑터 | `provider/<name>` (인터페이스는 `provider/api`) | |
| ios | 도메인 모델 | `PicGatherKit/Sources/PicGatherCore` | |
| backend | Functions | `functions/src/` | |
| 공통 | 플랫폼 간 데이터 형식 | `contracts/schemas` | 플랫폼별 정의 금지 |

## 디자인 시스템

| 플랫폼 | 컴포넌트 | 토큰 (색상·간격·타이포) | 정의 파일 |
|---|---|---|---|

## Contracts ↔ 모델 매핑

| 스키마 | android | ios | backend | fixture 왕복 테스트 |
|---|---|---|---|---|

## 외부 API 정책 재확인

| API | 범위 / 인증 | 쿼터 | 심사 요건 | 확인일 | 출처 | 기존 기록과 차이 |
|---|---|---|---|---|---|---|

## 비밀값 관리
(설정 파일 위치, gitignore 대상)

## 후속 제안
(문서 갱신 필요, 발견한 문제 — 이번 작업에서는 수정하지 않음)
