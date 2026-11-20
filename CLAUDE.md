# CLAUDE.md — PicGather

## 프로젝트
Android ↔ iOS 사진 동기화 + 다중 클라우드 백업 앱 (앱 이름 PicGather — 사진을 모아(gather) 함께(together) 본다).
구조: 제어 서버(Firebase, 메타데이터만) + BYOC(사진 원본은 클라이언트가 사용자 클라우드로 직접 전송).
iCloud 사진은 iOS 동반 앱의 `PHPhotoLibrary`로만 넣는다. icloud.com 비공개 API는 제품에서 사용 금지 (ADR-0002).

상세: `docs/DEVELOPMENT_GUIDE.md` · 결정 기록: `docs/adr/` · 클라우드별 정책: `docs/providers/`

## 현재 단계
M0 (모노레포·하네스 골격). 남은 확인 항목: `docs/TODO.md`. 다음: M1 `android-provider-abstraction`.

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
- 정책: `ai-sdlc/policies/ai-behavior.yaml`, `ai-sdlc/policies/gates.yaml`

## 검증 명령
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
