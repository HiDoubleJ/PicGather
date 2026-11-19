# Stage 10: 코드베이스 파악

## 목적
대상 플랫폼의 기존 코드, 공통 자산, 디자인 시스템, 코드 스타일, 플랫폼 제약, 계약, 외부 API 정책을 정리해서
후속 stage가 기존 자산을 재사용하고 컨벤션을 지키게 한다.

## 입력 / 출력
- 입력: `workitem.yaml` (`target_repositories`, `contracts_path`, `external_apis`)
- 출력: `workitems/<slug>/codebase-summary.md` (템플릿: `ai-sdlc/templates/handoff/codebase-summary.md`)

## 실행 방식
자율. 사용자에게 질문하지 않는다.

## 핵심 원칙: 최소 코드, 최대 md
1. markdown 문서를 먼저 읽는다.
2. markdown으로 답을 얻은 정보는 코드로 다시 확인하지 않는다.
3. 코드 샘플링은 markdown이 다루지 않는 항목에만 한다. **플랫폼당 최대 5개 파일, 파일당 100줄.**
4. 가이드와 코드가 명백히 모순될 때만 코드를 우선한다 (Phase D).

## Phase A — 문서 1차 수집 (가장 먼저)

### A-1. AI 가이드 (우선순위 순, 있으면 모두 읽음)
1. 작업 대상에 가까운 nested `CLAUDE.md` / `AGENTS.md` (예: `android/CLAUDE.md`)
2. 루트 `CLAUDE.md` (`@import`가 있으면 따라 읽기)
3. 루트 `AGENTS.md`

### A-2. 프로젝트 문서
- `docs/DEVELOPMENT_GUIDE.md` (관련 장만)
- `docs/adr/*.md` — 현재 유효한 결정 목록
- `docs/providers/*.md` — `external_apis`에 해당하는 것
- `contracts/schemas/*.schema.json` — 스키마 이름과 `$id`, 필수 필드만
- 각 플랫폼 `README.md` (있으면)

### A-3. 추출 체크리스트 (모두 채운다. 출처 경로를 같이 적는다)
- [ ] 빌드 / 테스트 / lint 명령
- [ ] 언어·프레임워크·주요 라이브러리 버전
- [ ] 코드 스타일 (네이밍, 패키지 구조, 에러 처리)
- [ ] 모듈 구조와 Location-of-Truth (새 코드가 들어갈 위치)
- [ ] 공통 코드 인벤토리 (`core/*`, `Testing`, `src/lib` 등)
- [ ] 디자인 시스템 (Compose `core/designsystem`, SwiftUI `DesignSystem`) — 없으면 "없음"
- [ ] 테스트 인프라 (프레임워크, Fake, fixture 위치)
- [ ] **플랫폼 제약**: Android minSdk/targetSdk/compileSdk, iOS 배포 타깃, 선언된 권한(`AndroidManifest.xml`, `Info.plist` usage description)
- [ ] **백그라운드 실행 방식**: WorkManager 제약, BGTask identifier, 푸시 설정
- [ ] **계약 ↔ 플랫폼 모델 매핑**: 스키마별로 Android/iOS/Backend 대응 타입 위치
- [ ] **외부 API 정책 재확인**: `external_apis`마다 **공식 문서를 웹에서 다시 확인**해 범위, 쿼터, 심사 요건, 확인일을 기록. 확인하지 못하면 "미확인"과 이유를 적는다. 바뀐 점이 있으면 `docs/providers/<name>.md` 갱신을 "후속 제안"에 적는다 (직접 수정하지 않음).
- [ ] 비밀값 관리 방식 (`local.properties`, xcconfig, Firebase 설정 파일 위치)
- [ ] 금지 사항 / 안티패턴

## Phase B — 코드 보충 (Phase A에서 비어 있는 항목만)

| 비어 있는 항목 | 설정 파일 | 구조 추론 | 코드 샘플링 |
|---|---|---|---|
| 빌드·테스트 명령 | `android/gradle/libs.versions.toml`, `android/*.gradle.kts`, `ios/**/Package.swift`, `backend/functions/package.json` | — | — |
| 정적 분석 | `android/config/detekt/detekt.yml`, `.editorconfig`, `ios/**/.swiftlint.yml`, `backend/functions/eslint.config.*` | — | — |
| 모듈 구조 | `android/settings.gradle.kts`, `Package.swift`의 targets | 1 depth 리스팅 | — |
| 디자인 시스템 | `core/designsystem`의 테마 파일 1개, `DesignSystem`의 토큰 파일 1개 | 컴포넌트 파일명 리스팅 | 공개 시그니처만 |
| 공통 코드 | — | `core/*`, `Testing/`, `src/` 리스팅 (파일명만) | 용도가 불분명한 1~2개 |
| 테스트 인프라 | `core/testing/`, `firebase.json` | 테스트 소스셋 위치 | 테스트 1개 |

## Phase C — 플랫폼 간 관계
- 계약(`contracts/`)과 각 플랫폼 모델이 같은 스키마를 따르는지 (fixture 왕복 테스트 존재 여부)
- 플랫폼 간에 같은 개념이 따로 정의된 곳 (cross-boundary 중복 후보)

## Phase D — 신뢰도 점검 (advisory)
1. 가이드 파일 수정일이 최근 커밋보다 6개월 이상 오래됐으면 "⚠️ 오래됨".
2. 가이드가 말하는 핵심 도구 1개가 실제 설정에 있는지 확인.
3. 명백한 모순이면 "⚠️ 가이드와 불일치, 실제 기준"으로 표시.

## Greenfield 처리
코드가 거의 없으면 인벤토리에 "없음"을 적고, Location-of-Truth 표는 `docs/DEVELOPMENT_GUIDE.md` 4.3절의 **예정 위치**로 채운다.

## 제어 경계
codebase-summary.md만 만든다. 다른 파일은 수정하지 않는다.
