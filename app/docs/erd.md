# 데이터베이스 설계

기동 시 schema.sql과 reservations.sql을 적용하고 Hibernate가 매핑을 검증한다. MySQL 8.x / InnoDB / utf8mb4를 사용한다. 시간은 한국 시간으로 정규화한 DATETIME(6)으로 저장한다. 사용자·자원·예약·이력의 id는 BIGINT AUTO_INCREMENT다.

## ERD

```mermaid
erDiagram
    users ||--o{ reservations : requests
    resources ||--o{ reservations : reserves
    resources ||--o| meeting_room_details : has
    resources ||--o| equipment_details : has
    users ||--o{ reservation_events : performs
    reservations ||--|{ reservation_events : records
    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar name
        varchar role
        datetime created_at
    }
    resources {
        bigint id PK
        varchar name
        varchar type
        text description
        varchar location
        varchar status
        boolean active
    }
    meeting_room_details {
        bigint resource_id PK,FK
        int capacity
        text amenities
    }
    equipment_details {
        bigint resource_id PK,FK
        varchar category
        varchar model_name
        varchar management_number UK
    }
    reservations {
        bigint id PK
        bigint user_id FK
        bigint resource_id FK
        datetime start_at
        datetime end_at
        varchar purpose
        varchar status
        bigint version
        datetime created_at
        datetime updated_at
    }
    reservation_events {
        bigint id PK
        bigint reservation_id FK
        bigint actor_id FK
        varchar from_status
        varchar to_status
        varchar reason
        datetime created_at
    }
```

## 컬럼 및 제약 조건

별도 표시가 없으면 NOT NULL이다. created_at과 updated_at은 애플리케이션에서 설정한다. FK 삭제 규칙은 RESTRICT이며 예약·자원 이력을 물리 삭제하지 않는다.

| 테이블 | 컬럼 | 자료형 및 규칙 |
| --- | --- | --- |
| users | email | VARCHAR(254), UNIQUE. 공백 제거·소문자 정규화 후 저장 |
| users | password_hash | VARCHAR(255), BCrypt 해시. 응답 제외 |
| users | name / role | VARCHAR(50) / VARCHAR(10), USER 또는 ADMIN |
| resources | name / type | VARCHAR(100) / VARCHAR(20), MEETING_ROOM 또는 EQUIPMENT |
| resources | description / location | TEXT / VARCHAR(100) |
| resources | status | VARCHAR(20), AVAILABLE·MAINTENANCE·UNAVAILABLE |
| resources | active | BOOLEAN, 기본 true. 소프트 삭제는 false |
| meeting_room_details | resource_id | resources.id와 1:1 PK/FK |
| meeting_room_details | capacity / amenities | INT CHECK(capacity > 0) / TEXT에 JSON 문자열 배열 저장 |
| equipment_details | resource_id | resources.id와 1:1 PK/FK |
| equipment_details | category / model_name | VARCHAR(50) / VARCHAR(100) |
| equipment_details | management_number | VARCHAR(100), UNIQUE. 비활성화 이후에도 재사용 금지 |
| reservations | user_id / resource_id | users.id / resources.id FK |
| reservations | start_at / end_at | DATETIME(6), CHECK(end_at > start_at) |
| reservations | purpose | VARCHAR(500), 공백만 입력 금지 |
| reservations | status | VARCHAR(20), PENDING·APPROVED·REJECTED·CANCELED·COMPLETED·NO_SHOW |
| reservations | version | BIGINT, 기본 0. 상태 갱신 경쟁 감지 |
| reservation_events | reservation_id / actor_id | 예약 / 실제 처리 사용자 FK |
| reservation_events | from_status / to_status | VARCHAR(20). 최초 생성의 from_status만 NULL 허용 |
| reservation_events | reason | VARCHAR(500), NULL 허용. REJECTED 전이는 필수 |

회의실·장비 상세 중 유형에 맞는 한 행만 생성한다. 자원 유형은 생성 이후 변경할 수 없다. 이 교차 테이블 규칙은 서비스 트랜잭션으로 검증한다. 상태 값은 애플리케이션에서 검증한다. demo_seed_history(seed_name VARCHAR(100) PRIMARY KEY)는 모든 프로필에서 스키마 검증을 위해 생성한다. demo 프로필에서만 사용하며, 계정 시드가 먼저 만든 관리자 행을 잠근 뒤 실행 기록을 확인한다. 기록과 자원·예약 데이터는 같은 트랜잭션에서 커밋한다.

## 인덱스

| 인덱스 | 목적 |
| --- | --- |
| reservations(resource_id, status, start_at, end_at) | 중복 시간 검사 |

일반 인덱스만으로 시간 구간 중복을 막을 수 없다. 신청은 트랜잭션에서 자원 행을 SELECT FOR UPDATE로 잠근 뒤 최신 예약을 조회하여 중복 검증하고 저장한다. 격리 수준은 데이터베이스 기본 설정을 따른다.

자원 상태 변경 시 자원 행을 잠근다. 승인은 예약을 조회하고 전이 가능 여부를 확인한 뒤 자원 잠금을 요청한다. 예약 갱신은 JPA의 @Version으로 충돌을 감지해 409를 반환한다. 예약 변경과 reservation_events 삽입은 같은 트랜잭션으로 커밋한다.

## 데이터 보존과 계산

- 반려 사유·승인자·반납 처리자·처리 시각은 reservation_events에 남긴다. 최초 신청도 이벤트 한 건을 생성한다.
- 현재 자원 정보는 예약 상세에 함께 반환한다. 비활성화된 자원도 기존 예약을 통해 조회할 수 있다.
- 미반납 여부는 장비 예약이 APPROVED이고 현재 시각이 end_at을 초과했는지 계산한다. 자동 상태 변경은 하지 않는다.
- 세션은 단일 애플리케이션의 서버 메모리에서 관리한다. 앱 재시작 시 재로그인이 필요하며 이 ERD에는 세션 테이블을 두지 않는다.
