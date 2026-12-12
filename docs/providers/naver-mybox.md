# 네이버 MYBOX

> ⏸ **보류 (ADR-0008).** 1차 범위(Android → iCloud 사진) 밖. 되살릴 때를 위한 조사 기록이다.

- 확인일: 2026-11-16 (웹 조사, **공식 문서 직접 확인 못 함**)
- 2026-08 Open API 공개로 추정 (developers.mybox.naver.com)
- 인증: 개인 액세스 토큰(PAT). 사용자가 웹에서 직접 발급, 최대 180일, 계정당 5개.
- 제약: 요금제별 호출 한도, 암호·공유 폴더 접근 불가, 업로드 바이트 전송 단계가 공식 문서에 없다는 서드파티 보고.
- 상태: 보류. 제3자 앱용 OAuth 지원 여부와 상업적 이용 조건을 공식 문서로 확인한 뒤 결정.
- 출처(서드파티): https://packagist.org/packages/minhyung/mybox , https://docs.raidrive.com/gui/storage/personal/naver-mybox/
