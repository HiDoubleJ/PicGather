# android

Kotlin + Jetpack Compose, Gradle 멀티모듈. 검증: `./gradlew spotlessCheck detekt lintDebug unitTest assembleDebug` (JDK 21)

| 모듈 | 내용 |
|---|---|
| `app` | 앱 진입점 (`MainActivity`, M0은 자리표시 화면) |
| `core:model` | 도메인 모델·계약 모델 (순수 Kotlin, kotlinx.serialization) |
| `core:designsystem` | Compose 테마·토큰 (`PicGatherTheme`, `PgTheme.spacing`) |
| `core:testing` | 테스트 지원 (`ContractFixtures` — contracts/fixtures 로더) |

## M0 결정 (2026-11-19)
| 항목 | 값 | 비고 |
|---|---|---|
| AGP / Gradle | 9.5.1 / 9.8.1 | AGP 9 내장 Kotlin 사용 (kotlin-android 플러그인 없음) |
| Kotlin | 2.4.21 | |
| compileSdk / targetSdk / minSdk | 37 / 36 / 29 | Compose BOM 2026.09.00이 compileSdk 37 요구. minSdk 29는 M1 Grill에서 재확인 |
| 정적 분석 | Spotless(ktlint 1.8.0, android_studio 스타일), detekt 2.0.0-alpha.6 + Compose 규칙(compose-rules 0.6.8), Android Lint | detekt는 Kotlin 2.4 대응 정식판이 없어 alpha 사용. 설정: `config/detekt/detekt.yml`, 리포트: `build/reports/detekt/` |
| 테스트 | JUnit4, Robolectric 4.18.1 | MockK·Turbine·coroutines-test는 카탈로그에만 등록 |
