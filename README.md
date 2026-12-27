# 울산 재난관리 통합관제 플랫폼

**11개 모듈로 구성된 재난관리 통합관제 플랫폼을 단독 개발했습니다.**

재난·시설·계측·기상 정보를 하나의 지도와 관제 화면에서 확인하고, 상황전파와 재난예경보 업무를 지원하는 플랫폼입니다. 외부 시스템의 데이터를 수집·변환하는 백엔드부터 실시간 관제 화면까지 설계하고 구현했습니다.

## 핵심 문제 해결

### 신규 이벤트만 저장하고 전달

외부 시스템이 최근 이벤트 목록을 반복 응답하는 문제를, **복합 식별자 일괄 조회 → 신규 이벤트 선별 → 건별 저장 → SSE 전송**으로 해결했습니다. 저장 실패는 건별로 격리합니다.

```mermaid
flowchart LR
    A["외부 이벤트 목록"] --> B["일괄 중복 판정"]
    B --> C["신규 건 저장"]
    C --> D["SSE · 관제 화면"]
    B -. "기존 건 제외" .-> E["종료"]
```

### 운영 연결 상태를 별도 관리

이벤트 수신 여부와 외부 시스템의 연결 상태를 구분하고, 상태 변경 시점과 최근 점검 시점을 관리자 화면에 제공하는 방식으로 운영 가시성을 개선했습니다.

**2026.12 코드 갱신** — 실제 개발 원본에서 상황전파 연결 상태 관리 변경을 선별 반영했습니다.

- [OwlEventPoller.java](modules/owl-web/src/main/java/com/eseict/ulsan/owlweb/ingest/OwlEventPoller.java) — 외부 조회 결과마다 연결 상태 기록
- [OwlConnectionStatus.java](modules/owl-web/src/main/java/com/eseict/ulsan/owlweb/ingest/OwlConnectionStatus.java) — 불변 레코드와 `volatile`로 현재 상태·변경 시각·점검 시각을 함께 제공
- [OwlStatusController.java](modules/owl-web/src/main/java/com/eseict/ulsan/owlweb/ingest/OwlStatusController.java) — 연결 상태 조회 API

```mermaid
flowchart LR
    A[외부 이벤트 폴링] --> B{연결 결과}
    B -->|성공| C[연결 상태 기록]
    B -->|실패| D[미연결 상태 기록]
    C --> E[불변 상태 스냅샷]
    D --> E
    E --> F[상태 조회 API]
```

서버 자원 표기 유틸리티 [HostSizes.java](modules/server/src/main/java/com/eseict/ulsan/server/collector/HostSizes.java)도 실제 원본에서 선별했습니다. 해당 유틸리티의 최신 호출부·화면과 기타 모듈은 이번 갱신에 포함되지 않았습니다.

### 운영 상태와 재시작 시각 계산

수집 시각과 가동 시간을 함께 활용해 재시작 시각을 계산합니다. 분 단위로 절삭해 조회마다 몇 초씩 값이 흔들리지 않도록 했고 가동 시간이 없으면 null로 처리합니다.

- [ServerService.java](modules/server/src/main/java/com/eseict/ulsan/server/service/ServerService.java) — 재시작 시각 계산과 상세 응답
- [ServerDetailResponse.java](modules/server/src/main/java/com/eseict/ulsan/server/dto/ServerDetailResponse.java) — 운영 상세 조회 DTO
- [RestartedAtTest.java](modules/server/src/test/java/com/eseict/ulsan/server/service/RestartedAtTest.java) — 계산과 미수신 값 처리 테스트
- [PumpHeader.tsx](modules/dashboard/source-review/refactor-v2/src/app/wall/menus/pump/PumpHeader.tsx) — 전체 요약과 선택된 시설 표시를 분리하는 최신 화면 원본 선별본 (운영 설비 자료 제외)
- [CAP XML 검증 및 저장 코드](modules/cap) — 재난 메시지 XML의 필수 값 검증, 외부 엔티티 차단, 순번 기반 파일 보관 일부 (연계·송수신 설정 제외)

```mermaid
flowchart LR
  A[서버 상태 수집] --> B[수집 시각·가동 시간]
  B --> C[재시작 시각 계산]
  C --> D[분 단위 값]
  D --> E[상세 조회 DTO]
```

## 담당 역할

| 구분 | 담당 범위 |
| --- | --- |
| 개발 구성 | 단독 개발 |
| 설계 | 모듈 구성, 데이터 흐름, API, DB 구조와 업무별 데이터 관리 책임 |
| 프론트엔드 | 지도·관제 패널, 업무별 화면, API 연동과 상태 처리 |
| 백엔드 | 데이터 수집·변환·저장·조회, 실시간 전송과 외부 시스템 연계 |
| 공통 서비스 | 기존 운영관리·암호화 서비스의 울산 맞춤 수정 및 적용·연동 |
| 검증·운영 | 테스트 환경 구성, 기능 검증, 배포와 운영 대응 |

## 11개 모듈과 구현 범위

| 모듈 | 역할 | 직접 구현·적용한 내용 |
| --- | --- | --- |
| `dashboard` | 통합 GIS 관제 화면 | 지도·관제 패널과 업무별 화면, 모듈 API 연결, 기능별 구조 정리와 mock·테스트 환경 |
| `api` | 공통 데이터와 시설물 조회 | 지도·시설물 조회 API, 주소검색 연계, 응답·오류 처리, DB 구조와 화면 서빙 |
| `server` | 서버·네트워크 운영 상태 | 장비별 상태 수집, 수집값 저장·조회, 상태 판정과 운영 현황 API |
| `owl` | 상황전파 메시지 연계 | 외부 메시지 조회·변환, 주소·좌표 정보 보강과 최근 메시지 제공 |
| `owl-web` | 상황전파 데이터 서비스 | 메시지 중복 방지 저장, 지역 매핑·검색과 SSE 실시간 전달 |
| `earthquake` | 지진 계측과 이벤트 수집 | 계측 스트림 구독·검증·재연결, 계측기 조회와 지진 이벤트 수집 |
| `slope` | 급경사지 계측과 상태 관리 | 계측 현황·차트·발령 필요 상태 조회, 캐시·조회 실패 대응과 단계 구간 이력 |
| `broadcast` | 자동음성·문자전광판 연계 | 매체별 전송 어댑터, 요청 처리, 단말·문구 관리와 전송 결과·이력 저장 |
| `weather` | 기상·대기 정보 수집 | 기상 실황·예보·특보·레이더·대기질 API 연계, 데이터 변환과 주기 수집·조회 |
| `oms` | 사용자·부서·이벤트 권한 | 기존 운영관리 제품의 울산 맞춤 수정, 권한 검증과 호출 이력 연계 |
| `crypt` | 공통 암호화 서비스 | 기존 암호화 서비스의 울산 적용과 연동 구성 |

## 전체 구조

모듈별 역할과 주요 데이터 흐름을 정리한 개념도입니다.

```mermaid
flowchart TB
    subgraph Query[공통 조회와 운영 상태]
        api[api]
        server[server]
    end

    subgraph Event[상황전파]
        owl[owl]
        owlweb[owl-web]
        owl --> owlweb
    end

    subgraph Domain[계측과 환경 정보]
        earthquake[earthquake]
        slope[slope]
        weather[weather]
    end

    subgraph UI[통합 화면]
        dashboard[dashboard]
    end

    subgraph Action[재난예경보]
        broadcast[broadcast]
    end

    subgraph Common[공통 서비스]
        oms[oms 사용자와 권한]
        crypt[crypt 암호화]
    end

    Query --> UI
    Event --> UI
    Domain --> UI
    dashboard --> broadcast
```

각 업무 모듈이 담당 데이터의 수집·변환·저장·조회를 맡고, 대시보드가 업무별 API를 활용하도록 구성했습니다. 공통 지도 데이터와 업무별 데이터의 관리 책임을 구분하고, 기존 사용자·권한 및 암호화 서비스를 함께 적용했습니다.

## 주요 설계와 해결한 문제

### 외부 데이터 수집과 화면 갱신 분리

외부 시스템마다 조회 주기와 응답 형식이 달라, 수집 단계에서 데이터를 변환하고 화면에 필요한 응답 모델을 분리했습니다.

상황전파는 `owl`이 외부 메시지를 조회·변환하고, `owl-web`이 중복 저장을 방지하며 신규 메시지를 SSE(Server-Sent Events)로 전달하도록 구성했습니다. 외부 조회와 화면 구독을 분리해 화면 접속 수에 따라 외부 요청이 반복되는 것을 방지했습니다.

### 연결 중단과 일시적인 조회 실패 대응

실시간 계측 스트림에는 수신값 검증과 재연결을, 화면 SSE에는 연결 유지 처리를 적용했습니다. 급경사지 조회에는 캐시와 마지막 성공값 제공을 구현해, 외부 조회가 일시적으로 실패해도 이전에 수집한 정보를 제공하도록 했습니다.

### 계측 시계열과 단계 이력 모델링

계측 데이터의 현재값·시계열·단계 변화를 각각의 용도에 맞게 처리했습니다. 급경사지 단계는 변화 시점을 기준으로 구간 이력을 관리하고, 원천 데이터의 시간 기준과 저장·표시 기준을 구분해 시간대 차이로 인한 오류를 다뤘습니다.

### 업무별 데이터와 모듈 경계 정리

공통 지도·시설물 조회, 상황전파, 계측, 방송, 운영 상태를 별도 모듈로 나눴습니다. 각 모듈이 관리하는 DB 구조와 조회 API를 구분해 데이터 변경 책임을 명확히 했습니다.

`broadcast`는 자동음성과 문자전광판의 서로 다른 전송 방식을 어댑터로 분리하고, 요청 처리 결과와 통신 이력을 저장하도록 구현했습니다. `oms`는 울산 업무에 맞게 사용자·부서·이벤트 권한 검증과 호출 이력을 연계했습니다.

### 화면과 백엔드의 독립적인 검증 환경

대시보드에 mock 서버와 테스트 도구를 구성해 백엔드 연결 없이 화면 동작을 확인할 수 있도록 했습니다. 응답 지연과 조회 실패 상황을 재현하는 경로를 마련하고, 백엔드 단위 테스트와 화면 테스트를 기능별로 구성했습니다.

## 기술 구성

| 구분 | 주요 기술 |
| --- | --- |
| 업무 백엔드 | Java 17, Spring Boot 3.4, Spring Data JPA |
| 기존 공통 서비스 | Java·Spring, JPA·QueryDSL, JSP·jQuery |
| 대시보드 | TypeScript, React, Vite |
| 데이터 저장·조회 | PostgreSQL, 모듈별 외부 데이터 연계 |
| DB 스키마 관리 | Flyway, 모듈별 SQL |
| 실시간 통신 | SSE |
| 빌드 | Gradle, Maven, pnpm |
| 테스트 | 백엔드 단위 테스트, Vitest, Playwright |

## 추가 코드 사례: 예보와 통계·이력 처리

- [기상 예보 누락 보완](modules/weather/source-review/grid-observation): null 값 덮어쓰기 방지, 초기 발표로 당일 최고·최저값 보완, 테스트 코드.
- [송출 통계](modules/broadcast/source-review/cast-stats): 기간 구간 생성 및 결과 분류, 응답 DTO.
- [단계 변화 이력](modules/slope/source-review/area-event-history): 구간 경계의 중복 이벤트 방지 및 조회 필터.

기존 공개 모듈과 별도 보관한 원본 선별본입니다. 운영용 전체 소스 동기화가 아닙니다.

## 추가 코드 사례: 레이어 조회 실패 복구와 화면 전환 부하 분리

[최신 화면 원본 선별본](modules/dashboard/source-review/loading-and-transition/)은 공유 레이어 최초 조회 실패 시 재시도, 조회 주기 상하한과 지도 이동 중 미디어 로딩 지연을 포함합니다.

```mermaid
flowchart LR
  A[레이어 조회] --> B{응답}
  B -->|성공| C[좌표 정규화·캐시 갱신]
  B -->|최초 통신 실패| D[30초 후 재조회]
  D --> A
  E[지도에서 시설 선택] --> F[지도 전환 대기]
  F --> G[3D·영상 로딩]
```

일반 화면에서 시설을 고르면 지연 없이 유지하고, 지도 보기에서는 고정 대기 시간 후 미디어를 렌더링하는 실제 훅을 포함합니다. 실제 시설 정보·영상·3D 자산은 제공하지 않습니다.
