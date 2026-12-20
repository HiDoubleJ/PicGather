@../CLAUDE.md

# CLAUDE.md — PicGather

## 프로젝트
Android에서 찍은 사진을 iCloud 사진으로 모으는 앱 (앱 이름 PicGather — 사진을 모아(gather) 함께(together) 본다). 궁극적인 목적은 모든 사진을 iCloud 사진에서 관리하는 것 (ADR-0008).
구조: 제어 서버(Firebase, 메타데이터만) + 사용자 Google Drive 중계(원본은 Android가 Drive에 올리고, iOS 앱이 받아 iCloud 사진에 저장한 뒤 Drive 사본을 지움).
다중 클라우드 백업, 양방향 통합, 앨범 기능은 보류 (ADR-0008). 요청 없이 되살리지 않는다.
iCloud 사진은 iOS 동반 앱의 `PHPhotoLibrary`로만 넣는다. icloud.com 비공개 API는 제품에서 사용 금지 (ADR-0002).

상세: `docs/DEVELOPMENT_GUIDE.md` · 결정 기록: `docs/adr/` · 클라우드별 정책: `docs/providers/`

## 상위 폴더(04.AppProject) 공통 하네스와의 관계
맨 위 `@../CLAUDE.md`로 상위 공통 하네스를 불러온다. 이 프로젝트는 옮겨 온 기존 프로젝트라 다음처럼 적용한다 (ADR-0007).
- **따름**: "공통 개발 원칙"(하드코딩·비밀키 커밋 금지, 범위 밖 개발 금지, 에러 숨기지 않기, 라이브러리 임의 추가 금지, 큰 파일 분리 검토, 작은 단위 진행), "AI-SDLC 개발 프로세스".
- **적용하지 않음 (`phase: exempt`)**: 2-Phase 흐름(순정 Android → React + Spring Boot + PostgreSQL), 상위 폴더 구성(`app/`, `react-app/`, `server/`, `api/`), "새 프로젝트 시작하는 법". 구조·기술 스택은 `docs/adr/`와 `docs/DEVELOPMENT_GUIDE.md`가 기준이다. `contracts/`가 상위의 `api/`, `backend/`가 `server/` 역할을 한다.
- 두 문서가 충돌하면 이 문서가 우선한다.

## 현재 단계
M0·M1·M1.5 완료 (Android: Drive 중계 업로드, 새 사진 자동 감지·백그라운드 업로드. 에뮬레이터 수동 QA는 M1만 완료). 다음: M2 `backend-control-plane`. 미확인 항목: `docs/TODO.md`.

## 디렉터리
| 경로 | 내용 |
|---|---|
| `android/` | Kotlin + Compose, Gradle 멀티모듈 |
| `ios/` | Swift. `PicGatherKit/`(SPM 라이브러리), `PicGather/`(앱 타깃, XcodeGen `project.yml`로 프로젝트 생성) |
| `backend/` | Firebase (Cloud Functions TypeScript, Firestore 규칙) |
| `contracts/` | 플랫폼 간 데이터 계약 JSON Schema + fixture (단일 출처, ADR-0006) |
| `ai-sdlc/` | 개발 하네스 (skills / policies / templates / workitems) |

## 개발 프로세스
- 기능 개발은 ai-sdlc 하네스로 진행한다: `ai-sdlc-create-workitem` → `prd.md` 작성 → `ai-sdlc-pipeline`.
- 프로젝트 값: `ai-sdlc/project.yaml` (플랫폼, 검증 명령, 계약 위치, Phase 예외 범위)
- 정책: 공통 `ai-sdlc/policies/ai-behavior.yaml`, `gates.yaml` + PicGather 고유 `ai-sdlc/policies/picgather-rules.yaml`
- 공통 하네스 파일(`ai-sdlc/skills`, `templates`, 공통 정책 2개)은 여기서 직접 고치지 않는다. `../00.TEMPLATE/ai-sdlc/`에 먼저 반영한 뒤 공통 파일만 다시 복사한다 (명령: `ai-sdlc/README.md`).

## 검증 명령
`ai-sdlc/project.yaml`의 `verify`와 같게 유지한다.

| 플랫폼 | 명령 (각 디렉터리에서) |
|---|---|
| android | `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (JDK 21 필요: `JAVA_HOME` = Android Studio JBR) |
| ios | `./scripts/check.sh` (`ios/`): swiftlint → 패키지 build/test → xcodegen → 앱 시뮬레이터 test. 시뮬레이터 런타임이 없으면 앱은 컴파일만 하고 경고 |
| backend | `npm run lint && npm run typecheck && npm test && npm run build && npm run test:emulator` (`backend/functions`, Emulator 테스트는 JDK 필요) |
| contracts | `npm run validate` (`contracts/`) |

## 규칙
- 비밀값 커밋 금지: OAuth secret, 토큰, `google-services.json`/`GoogleService-Info.plist` 운영 값, 실사진, 계정 정보.
- 테스트에서 실제 외부 API·실제 Firebase 프로젝트 호출 금지 (Fake / MockWebServer / URLProtocol stub / Emulator).
- 플랫폼 간 데이터 형식은 `contracts/`에 먼저 정의하고, 각 플랫폼은 fixture 왕복 테스트를 둔다.
- 문서는 한국어, 코드·식별자는 영어.
