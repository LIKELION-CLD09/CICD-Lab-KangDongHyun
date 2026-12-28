# 사내 회의실 · 공용 장비 예약 관리 시스템

(주)라이온테크 직원이 회의실과 장비를 검색해 예약하고, 총무팀이 승인부터 반납·노쇼까지 처리하는 웹 애플리케이션이다. 같은 자원에서 대기 또는 승인된 예약과 시간이 겹치면 신청을 차단한다.

강동현 · 2026.12.04 ~ 2026.12.11 · Java 21 / Spring Boot 3.5.6 / Spring Data JPA / MySQL 8.4 / React·Vite

## 시스템 아키텍처

Docker 빌드 시 Vite가 만든 React 정적 파일을 Spring Boot JAR에 포함한다. 직원과 관리자는 브라우저에서 `127.0.0.1:8080`에 접속하고, 같은 서버에서 화면을 내려받고 API를 호출한다. 앱은 Compose 내부 네트워크로 MySQL과 MinIO에 연결한다. DB 데이터는 `mysql-data`, 업로드 파일은 `minio-data` 볼륨에 보관한다.

```mermaid
flowchart LR
    browser["브라우저 · React"]
    subgraph app["app 컨테이너 · Spring Boot"]
        security["Spring Security"]
        controller["REST 컨트롤러"]
        service["서비스"]
        repo["JPA 리포지토리"]
        security --> controller --> service
        service --> repo
    end
    browser -->|"/api 요청"| security
    repo --> db[("mysql 컨테이너 · MySQL 8.4")]
    controller -->|"/api/files"| storage[("minio 컨테이너 · S3")]
```

**예약 신청 한 건의 처리 흐름**

1. React가 세션 쿠키와 CSRF 토큰을 담아 `POST /api/reservations`를 호출한다. Spring Security가 요청을 검사하고, 컨트롤러가 입력값을 검증한 뒤 로그인한 계정과 예약 정보를 서비스에 전달한다.
2. `ReservationService`는 트랜잭션 안에서 해당 자원 행을 잠근다. 이용 시간과 자원 상태를 확인하고, 대기·승인 예약과 시간이 겹치면 `409 RESERVATION_OVERLAP`을 반환한다.
3. 검증을 통과하면 대기 예약과 최초 신청 이력을 각각의 JPA 리포지토리로 저장한다. 두 기록은 같은 트랜잭션에서 함께 커밋된다. 성공 응답은 `201 Created`이며 `Location` 헤더에 예약 상세 경로가 담긴다.

## Docker Compose로 실행

Docker Compose가 설치된 환경에서 `app` 폴더를 열고 PowerShell로 실행한다. 처음 실행할 때 `.env.example`을 `.env`로 복사하고 `DB_PASSWORD`를 입력한다. 테스트 계정과 예시 예약도 생성하려면 같은 파일에서 `SPRING_PROFILES_ACTIVE=demo`로 바꾸고 시드 계정 비밀번호 세 개를 채운다.

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
notepad .env
docker compose up -d --build
```

MinIO가 준비되면 `minio-init`이 `lab-uploads` 버킷을 자동으로 생성한다. MySQL과 버킷이 준비되면 앱이 시작된다. [예약 화면](http://localhost:8080/)과 [Swagger UI](http://localhost:8080/swagger-ui/index.html)는 같은 서버에서 제공한다. 기동 상태는 `docker compose ps -a`, 버킷 생성 로그는 `docker compose logs minio-init`으로 확인한다. 초기화에 성공한 `minio-init`은 종료 코드 0으로 표시된다.

[MinIO 콘솔](http://localhost:9001/)에는 `.env`의 `S3_ACCESS_KEY`와 `S3_SECRET_KEY`로 로그인한다. 기본 호스트 포트는 S3 API `9000`, 콘솔 `9001`이다. 기존 서비스가 이 포트를 사용 중이면 `.env`에서 `MINIO_API_PORT`와 `MINIO_CONSOLE_PORT`를 바꿀 수 있다. Compose는 MinIO 호환 [PGSTY Silo 이미지](https://hub.docker.com/r/pgsty/minio)를 사용한다.

## 테스트 계정

| 역할 | 이메일 | 로그인 비밀번호 |
| --- | --- | --- |
| 총무 관리자 | admin@liontech.test | 최초 생성 시 설정한 `SEED_ADMIN_PASSWORD` |
| 직원 1 | employee@liontech.test | 최초 생성 시 설정한 `SEED_USER1_PASSWORD` |
| 직원 2 | employee2@liontech.test | 최초 생성 시 설정한 `SEED_USER2_PASSWORD` |

demo 프로필은 회의실 5개, 장비 5개와 예시 예약을 준비한다. 같은 DB에서 재기동하면 기존 계정의 비밀번호가 유지된다.

## 구현 범위

| 구분 | 기능 | 확인할 동작 |
| --- | --- | --- |
| 필수 | 회원가입·세션 로그인 | 가입자는 USER이며 관리자 API는 ADMIN만 호출한다. |
| 필수 | 자원 관리 | 유형별 상세, 상태 변경, 비활성화 후에도 과거 예약 보존 |
| 필수 | 예약 신청·취소 | 분 단위, 최대 8시간, 과거·시간 중복·사용 제한 자원 차단, 시작 전 본인 취소 |
| 필수 | 관리자 예약 처리 | 승인·사유를 포함한 반려·이용 또는 반납 완료·노쇼 |
| 권장 | 검색·페이징·오류 응답 | 자원 및 예약 필터, 검증·권한·충돌 오류를 JSON으로 반환 |
| 권장 | API 문서·배포 | Swagger의 세션·CSRF 인증, React 빌드 결과를 포함한 앱과 MySQL의 Compose 실행 |
| 선택 | 직원·관리자 웹 화면과 운영 이력 | 예약 조회·처리, 장비 미반납 표시, 상태 변경 이력 저장 |

로컬 백엔드 개발에는 Java 21과 MySQL이 필요하다. `.env`의 DB 연결 정보를 설정한 후 `.\gradlew.bat bootRun`으로 실행한다. 통합 테스트는 H2를 사용하며 `.\gradlew.bat test`로 실행한다.

## MinIO 파일 API

Compose에서 앱은 `http://minio:9000`으로 연결한다. 앱을 Gradle로 직접 실행하면 기본 S3 주소는 `http://localhost:9000`이다. 다른 호스트 포트나 별도 MinIO를 사용하면 `.env`에서 `S3_ENDPOINT`를 지정하고 해당 인스턴스의 `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`에 맞춘다.

[Swagger UI](http://localhost:8080/swagger-ui/index.html)에서 `GET /api/auth/csrf`로 받은 토큰을 등록해 로그인한다. 로그인 후 새 토큰을 받아 등록하면 아래 요청을 확인할 수 있다. 로그인한 사용자는 버킷의 파일을 함께 사용한다.

| 요청 | 동작 |
| --- | --- |
| `POST /api/files/upload` | 멀티파트의 `file`을 저장하고 `bucket`과 `key`를 반환한다. 파일과 전체 요청에 각각 10MB 제한을 적용한다. |
| `GET /api/files` | 저장된 객체 키를 배열로 반환한다. |
| `GET /api/files/{key}` | 업로드 응답의 키로 파일을 다운로드한다. |

앱을 AWS S3에 연결해 별도로 실행하려면 `S3_ENDPOINT`를 빈 값으로 두고 `S3_PATH_STYLE=false`를 설정한다. `S3_REGION`과 `S3_BUCKET`을 실제 버킷에 맞추고 AWS SDK의 기본 자격 증명 체인으로 접근 권한을 제공한다. [AWS SDK 자격 증명 문서](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/credentials-chain.html)

[요구사항·운영 정책](docs/requirements.md) · [ERD](docs/erd.md) · [API 명세](docs/api.md) · [트러블슈팅·회고](docs/RETROSPECTIVE.md)
