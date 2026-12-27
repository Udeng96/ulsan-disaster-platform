# dashboard

지도와 관제 화면의 원본 소스에서 운영자료를 제외한 코드입니다.

원본 설정·DB 시드·시설 데이터·배포 스크립트·Git 이력·벤더 바이너리를 포함하지 않습니다.

## 로컬 화면

```sh
npm install --ignore-scripts
npm run dev
```

Vite는 로컬 mock API를 사용하며 운영 서버 프록시를 포함하지 않습니다.
seed.json은 가상 레코드로 새로 만들었고 원본 화면 이미지는 대체 이미지로 바꿨습니다.
실제 장비 송신과 운영 권한 검증을 수행하지 않습니다.

## 최신 기능 브랜치의 추가 선별본

[loading-and-transition](source-review/loading-and-transition/)에 최신 레이어 조회 및 지도 이동 후 미디어 로딩 전환의 실제 코드 일부를 보관했습니다. 기존 로컬 데모와는 별도로 검토하는 코드이며 직접 연결해 실행하지 않습니다.
