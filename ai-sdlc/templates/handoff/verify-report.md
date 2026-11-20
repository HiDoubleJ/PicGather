# 최종 검증 리포트

> 생성: stage 40 · 소비: ai-sdlc-pipeline (회귀 판단)

## 전체 결과: PASS / FAIL

## 플랫폼별 검증 결과

### android
| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·정적분석 | ./gradlew spotlessCheck detekt lintDebug | | | |
| 단위·통합 테스트 | ./gradlew unitTest | | | N/N |
| 빌드 (컴파일=타입체크) | ./gradlew assembleDebug | | | |

### ios
| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint·패키지 테스트·앱 시뮬레이터 테스트 | ./scripts/check.sh | | | 시뮬레이터 없으면 앱 테스트 미실행 경고 여부 기록 |

### backend
| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| lint | npm run lint | | | |
| 타입체크 | npm run typecheck | | | |
| 테스트 | npm test | | | |
| 빌드 | npm run build | | | |
| 보안 규칙 (Emulator) | npm run test:emulator | | | N/N |

### contracts
| 검증 항목 | 명령어 | Exit Code | 결과 | 비고 |
|---|---|---|---|---|
| 스키마·fixture | npm run validate | | | |

## AC 커버리지

| AC ID | 테스트 존재 | 실행됨 | 통과 | 플랫폼 |
|---|---|---|---|---|

## 정책 점검

- 비밀값 검사: PASS / FAIL (발견 위치)
- skip 검사: PASS / FAIL
- 디자인 시스템: (경고)
- 권한 일치: (경고)

## Diagnose 수정 이력

| 실패 항목 | 가설 | 수정 내용 | 결과 |
|---|---|---|---|

## 미해결 실패

| 실패 항목 | 사유 | 시도 횟수 |
|---|---|---|

## 수동 QA 필요 항목

- [ ] (OOS 중 실기기·실연동 항목)
