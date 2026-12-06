# ADR-0002: 제품에서 icloud.com 비공개 API를 쓰지 않음

- 상태: 승인 · 날짜: 2026-11-19

## 맥락
Apple은 Apple 기기 밖에서 iCloud 사진 보관함에 쓰는 공식 API를 제공하지 않는다. icloud.com 웹 API를 역공학하면 동작은 하지만 2FA 처리, 고급 데이터 보호(ADP) 계정 차단, 잦은 변경, 약관·심사 위험이 있다.

## 결정
iCloud 사진 업로드는 iOS 동반 앱이 `PHPhotoLibrary`로 수행한다. 비공개 API는 제품 코드에서 사용하지 않는다. (icloud.com 비공개 API를 쓰는 개인용 PoC `AnD`는 이 저장소와 무관한 별개 프로젝트다.)
