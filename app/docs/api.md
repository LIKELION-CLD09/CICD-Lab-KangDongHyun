# REST API 명세

기본 경로는 /api이며 JSON 요청·응답을 사용한다. 인증은 JSESSIONID 세션 쿠키다. 표의 로그인 사용자는 USER·ADMIN 모두를 포함한다.

## 공통 계약

- 일시는 ISO 8601 오프셋 포함 문자열로 주고받으며 응답은 +09:00으로 통일한다. 예약 시간은 초·소수초가 0인 분 단위만 허용한다.
- 이메일은 trim·소문자 정규화한다. 회원가입 비밀번호는 8~72 UTF-8 바이트로 제한하며 공백 제거 등 값을 변형하지 않는다.
- 페이지는 0부터 시작하고 size 기본 10, 최대 100이다. 음수 페이지·범위 초과 size는 400이다.
- 자원 정렬은 id 오름차순, 예약 정렬은 startAt 내림차순·id 내림차순으로 고정한다.
- POST·PUT·PATCH·DELETE에는 X-CSRF-TOKEN 헤더가 필요하다. 미인증 보호 요청은 401, 인증된 요청의 CSRF 실패는 403이다.
- 등록 요청에서 예약자·상태를 직접 지정할 수 없다. 회원가입의 role 지정은 400이며 항상 USER로 생성한다.

## 인증

| 메서드 | 경로 | 권한 | 요청 | 성공 |
| --- | --- | --- | --- | --- |
| GET | /auth/csrf | 공개 | 없음 | 200, CSRF 토큰 |
| POST | /auth/signup | 공개 + CSRF | email, password, name | 201, 사용자 정보 |
| POST | /auth/login | 공개 + CSRF | email, password | 200, 사용자 정보 및 세션 쿠키 |
| POST | /auth/logout | 로그인 + CSRF | 없음 | 204, 세션 무효화 |
| GET | /auth/me | 로그인 | 없음 | 200, 사용자 정보 |

```json
{"token":"발급된-CSRF-토큰","headerName":"X-CSRF-TOKEN"}
```

위 응답은 GET /auth/csrf 예시다. 쿠키를 유지한 채 해당 토큰으로 로그인하고, 로그인 후 CSRF 토큰을 다시 조회한다. Swagger UI도 같은 순서를 사용한다.

```json
{"email":"employee@liontech.test","password":"ExamplePass123!","name":"홍길동"}
```

회원가입 요청 예시다. 로그인 요청은 email·password만 전달한다. 가입·로그인·내 정보 응답은 다음 형태이며 비밀번호와 해시는 제외한다.

```json
{"id":2,"email":"employee@liontech.test","name":"홍길동","role":"USER"}
```

## 자원

| 메서드 | 경로 | 권한 | 요청 | 성공 |
| --- | --- | --- | --- | --- |
| GET | /resources | 로그인 | type, status, minCapacity, keyword, page, size | 200, 자원 페이지 |
| GET | /resources/{id} | 로그인 | 없음 | 200, 활성 자원 상세 |
| POST | /admin/resources | ADMIN | 자원 생성 본문 | 201, 자원 상세 |
| PUT | /admin/resources/{id} | ADMIN | 기본 정보 및 유형별 상세 전체 | 200, 자원 상세 |
| PATCH | /admin/resources/{id}/status | ADMIN | status | 200, 자원 상세 |
| DELETE | /admin/resources/{id} | ADMIN | 없음 | 204, 비활성화 |

자원 목록은 active=true만 반환한다. minCapacity는 회의실에만 적용하며 EQUIPMENT와 함께 전달하면 400이다. keyword는 이름 또는 위치의 부분 일치다. 비활성 자원 직접 조회는 404이며 기존 예약 상세에는 계속 포함된다.

생성 예시이며 status를 생략하면 AVAILABLE이다. 회의실·장비 상세 중 하나만 전달한다. 자원 상태는 AVAILABLE, MAINTENANCE, UNAVAILABLE 중 하나다. PUT은 name, description, location과 해당 상세 전체를 전달하며 type·status·active 변경은 허용하지 않는다.

```json
{
  "name":"3층 대회의실",
  "type":"MEETING_ROOM",
  "description":"팀 회의용",
  "location":"3층 301호",
  "status":"AVAILABLE",
  "meetingRoom":{"capacity":12,"amenities":["화이트보드","모니터"]}
}
```

장비는 type을 EQUIPMENT로 지정하고 meetingRoom 대신 아래 필드를 사용한다.

```json
{"equipment":{"category":"노트북","modelName":"업무용 모델 A","managementNumber":"LAPTOP-001"}}
```

자원 상세 응답 예시다. 장비 응답은 meetingRoom 대신 equipment를 포함한다.

```json
{
  "id":1,"name":"3층 대회의실","type":"MEETING_ROOM",
  "description":"팀 회의용","location":"3층 301호",
  "status":"AVAILABLE","active":true,
  "meetingRoom":{"capacity":12,"amenities":["화이트보드","모니터"]}
}
```

상태 변경 요청 예시는 {"status":"MAINTENANCE"}다. 비활성화는 반복 호출해도 204이며, 존재하지 않는 ID는 404다. 비활성 자원 수정·상태 변경은 409다.

## 예약

| 메서드 | 경로 | 권한 | 요청 | 성공 |
| --- | --- | --- | --- | --- |
| POST | /reservations | 로그인 | resourceId, startAt, endAt, purpose | 201, 예약 상세 |
| GET | /reservations | 로그인 | status, from, to, resourceId, page, size | 200, 본인 예약 페이지 |
| GET | /reservations/{id} | 예약자 또는 ADMIN | 없음 | 200, 예약 상세 |
| PATCH | /reservations/{id}/cancel | 예약자 | 없음 | 200, 변경된 예약 상세 |
| GET | /admin/reservations | ADMIN | status, from, to, resourceId, page, size | 200, 전체 예약 페이지 |
| PATCH | /admin/reservations/{id}/approve | ADMIN | 없음 | 200, 변경된 예약 상세 |
| PATCH | /admin/reservations/{id}/reject | ADMIN | reason | 200, 변경된 예약 상세 |
| PATCH | /admin/reservations/{id}/complete | ADMIN | 없음 | 200, 변경된 예약 상세 |
| PATCH | /admin/reservations/{id}/no-show | ADMIN | 없음 | 200, 변경된 예약 상세 |

관리자도 자신의 예약을 신청할 수 있다. 취소 API는 관리자에게도 본인 소유 검증을 적용한다. 직원이 타인 상세·취소를 요청하면 403이며 존재하지 않는 예약은 404다.

from과 to는 조회 구간이며 startAt < to AND endAt > from으로 검색한다. 한쪽만 입력하면 해당 조건만 적용하고 from >= to면 400이다. 날짜 예시는 형식을 설명하기 위한 값으로 실제 테스트에서는 미래 시각을 사용한다.

```json
{
  "resourceId":1,
  "startAt":"2026-12-10T10:00:00+09:00",
  "endAt":"2026-12-10T11:00:00+09:00",
  "purpose":"주간 업무 회의"
}
```

예약 상세 응답 예시다. 생성 시 Location: /api/reservations/100을 반환한다.

```json
{
  "id":100,
  "user":{"id":2,"name":"홍길동"},
  "resource":{"id":1,"name":"3층 대회의실","type":"MEETING_ROOM","status":"AVAILABLE","active":true},
  "startAt":"2026-12-10T10:00:00+09:00",
  "endAt":"2026-12-10T11:00:00+09:00",
  "purpose":"주간 업무 회의","status":"PENDING",
  "rejectionReason":null,"overdue":false,
  "createdAt":"2026-12-09T09:00:00+09:00",
  "updatedAt":"2026-12-09T09:00:00+09:00"
}
```

반려 요청은 {"reason":"해당 일정은 사내 행사에 사용됩니다."}다. 성공 응답은 같은 예약 상세 구조에서 status가 REJECTED, rejectionReason이 요청 사유로 변경된다. 다른 상태 변경도 동일한 상세 구조를 반환한다.

## 페이지 응답

자원 목록의 content는 자원 상세 객체 배열, 예약 목록의 content는 예약 상세 객체 배열이다. 아래는 size=20으로 요청했을 때 검색 결과가 없는 경우다.

```json
{"content":[],"page":0,"size":20,"totalElements":0,"totalPages":0}
```

## 실패 응답

| HTTP | code | 발생 조건 |
| --- | --- | --- |
| 400 | VALIDATION_ERROR | 필수값·길이·형식 오류, 정의되지 않은 enum, 음수 수용 인원 |
| 400 | INVALID_RESERVATION_TIME | 과거 시작, 시작 >= 종료, 8시간 초과, 분 단위 위반 |
| 400 | VALIDATION_ERROR | DTO에 없는 필드 전달(예: 회원가입의 role) |
| 401 | UNAUTHENTICATED | 보호 API에 유효한 세션 없음 |
| 401 | INVALID_CREDENTIALS | 이메일 또는 비밀번호 불일치 |
| 403 | FORBIDDEN | 관리자 기능 호출 권한 또는 예약 소유권 없음 |
| 403 | CSRF_INVALID | 요구되는 CSRF 토큰 누락·불일치 |
| 404 | RESOURCE_NOT_FOUND | 없는 자원 또는 일반 조회에서 비활성 자원 |
| 404 | RESERVATION_NOT_FOUND | 없는 예약 |
| 409 | EMAIL_DUPLICATED | 중복 이메일 |
| 409 | MANAGEMENT_NUMBER_DUPLICATED | 중복 장비 관리 번호 |
| 409 | RESOURCE_UNAVAILABLE | 점검중·사용불가·비활성 자원 신청 또는 승인 |
| 409 | RESERVATION_OVERLAP | 동일 자원의 대기·승인 예약과 시간 겹침 |
| 409 | INVALID_STATUS_TRANSITION | 허용되지 않은 상태 전이, 중복 처리 |
| 409 | CANCELLATION_CLOSED | 시작 시각 이후 취소 |
| 409 | APPROVAL_CLOSED | 시작 시각 이후 승인 |
| 409 | OPERATION_TOO_EARLY | 시작 전 완료·노쇼 처리 |
| 409 | CONCURRENT_MODIFICATION | 상태 갱신 시 version 충돌 |

```json
{
  "status":409,
  "code":"RESERVATION_OVERLAP",
  "message":"RESERVATION_OVERLAP"
}
```

보호 API는 인증·역할 검사 후 데이터 존재 여부, 소유권, 업무 조건 순서로 검증한다. 사용자에게 다른 예약자의 이름·목적이나 내부 SQL·스택 추적을 오류로 노출하지 않는다. 중복 신청 경쟁에서도 최종 한 건만 저장되며 패자는 409를 받는다.
