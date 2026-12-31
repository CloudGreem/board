# 게시판 API 명세서

## 1. API 기본 정보

- Base URL: http://localhost:8080
- Content-Type: application/json
- Swagger UI: http://localhost:8080/swagger-ui/index.html

## 2. 인증 및 권한

모든 `/api/posts` 엔드포인트는 HTTP Basic 인증이 필요하다. 조회는 인증된 계정이 사용할 수 있고, 게시글 생성·수정·삭제는 `ADMIN` 역할이 필요하다. 인증 실패는 401, 권한 부족은 403을 반환한다. Swagger UI의 Authorize에서 Basic 계정을 입력할 수 있다.

## 3. API 목록

### 2단계

기존과 동일하게 HTTP Basic 인증, 쓰기는 ADMIN 전용이다. 아래 경로는 /api/posts 기준이다.

| 메서드 | 경로 | 성공 |
|---|---|---|
| GET | /page | 200 게시글 페이지 |
| GET | /{postId}/comments | 200 댓글 페이지 |
| POST | /{postId}/comments | 201 댓글과 단건 Location |
| GET, PUT | /{postId}/comments/{id} | 200 댓글 |
| DELETE | /{postId}/comments/{id} | 204 본문 없음 |

POST는 `{"content":"내용","parentId":1}`에서 parentId 생략 또는 null이면 일반 댓글이다. PUT은 content만 변경한다. 내용은 공백뿐인 값을 제외한 1~500자다.
댓글 data는 id, postId, parentId, parentDeleted, content, deleted, createdAt, updatedAt을 포함한다. parentDeleted는 삭제된 부모가 있을 때만 true다.
목록의 각 부모에는 replies 배열을 추가한다. 부모와 답글 모두 생성 시각, ID 오름차순이다. 삭제된 답글은 제외하고 삭제된 부모는 활성 답글이 있을 때만 deleted=true, content=null로 표시한다.

두 페이지 API의 쿼리는 page(기본 0, 음수 불가), size(기본 10, 1~100)다. data는 items, page, size, totalElements, totalPages, hasPrevious, hasNext를 제공한다. 댓글 집계는 표시되는 부모만 센다. 게시글 정렬은 전체 조회와 같다.
잘못된 페이지는 400 INVALID_PARAMETER, 타 게시글 부모 또는 대댓글 부모는 400 INVALID_PARENT다. 없는 게시글은 404 POST_NOT_FOUND, 없거나 삭제된 댓글(부모 지정, 수정, 반복 삭제 포함)과 경로 소속 불일치는 404 COMMENT_NOT_FOUND다.

### 기존 게시글

| Method | Endpoint | 설명 | 성공 상태 코드 |
| --- | --- | --- | --- |
| POST | /api/posts | 게시글 생성 | 201 |
| GET | /api/posts | 게시글 전체 조회 | 200 |
| GET | /api/posts/{id} | 게시글 단건 조회 | 200 |
| PUT | /api/posts/{id} | 게시글 수정 | 200 |
| DELETE | /api/posts/{id} | 게시글 삭제 | 204 |

## 4. 공통 응답 형식

### 성공 응답

```json
{
  "success": true,
  "data": {}
}
```

### 실패 응답

```json
{
  "success": false,
  "code": "ERROR_CODE",
  "message": "오류 메시지",
  "errors": {}
}
```

게시글 삭제 성공 시에는 204 No Content를 반환하므로
응답 본문이 존재하지 않는다.

## 5. 게시글 생성

POST /api/posts

### Request Body

```json
{
  "title": "첫 번째 게시글",
  "content": "게시판 API 테스트입니다."
}
```

### Response

201 Created

Location: /api/posts/1

```json
{
  "success": true,
  "data": {
    "id": 1,
    "title": "첫 번째 게시글",
    "content": "게시판 API 테스트입니다.",
    "createdAt": "2026-12-29T15:00:00",
    "updatedAt": "2026-12-29T15:00:00"
  }
}
```

## 6. 게시글 전체 조회

GET /api/posts

### Response

200 OK

```json
{
  "success": true,
  "data": [
    {
      "id": 1,
      "title": "첫 번째 게시글",
      "content": "게시판 API 테스트입니다.",
      "createdAt": "2026-12-29T15:00:00",
      "updatedAt": "2026-12-29T15:00:00"
    }
  ]
}
```

- 생성 시간 내림차순으로 정렬한다.
- 생성 시간이 동일하면 ID 내림차순으로 정렬한다.
- 게시글이 없으면 빈 배열을 반환한다.

## 7. 게시글 단건 조회

GET /api/posts/{id}

### Path Variable

| 이름 | 타입 | 필수 여부 | 설명 |
| --- | --- | --- | --- |
| id | Long | 필수 | 게시글 ID |

### Response

200 OK

```json
{
  "success": true,
  "data": {
    "id": 1,
    "title": "첫 번째 게시글",
    "content": "게시판 API 테스트입니다.",
    "createdAt": "2026-12-29T15:00:00",
    "updatedAt": "2026-12-29T15:00:00"
  }
}
```

## 8. 게시글 수정

PUT /api/posts/{id}

### Request Body

```json
{
  "title": "수정된 제목",
  "content": "수정된 게시글 내용입니다."
}
```

### Response

200 OK

```json
{
  "success": true,
  "data": {
    "id": 1,
    "title": "수정된 제목",
    "content": "수정된 게시글 내용입니다.",
    "createdAt": "2026-12-29T15:00:00",
    "updatedAt": "2026-12-29T15:30:00"
  }
}
```

## 9. 게시글 삭제

DELETE /api/posts/{id}

### Response

204 No Content

- 응답 본문 없음
- 존재하지 않는 게시글 삭제 요청 시 404 반환

## 10. 요청 데이터 검증

| Field | Type | Required | Constraint |
| --- | --- | --- | --- |
| title | String | Yes | NotBlank, 최대 100자 |
| content | String | Yes | NotBlank, 최대 200자 |
| id | Long | Yes | Path Variable |

id는 단건 조회, 수정, 삭제 요청에서만 사용한다.

## 11. 오류 응답 예시

### 입력값 검증 실패

400 Bad Request

```json
{
  "success": false,
  "code": "VALIDATION_ERROR",
  "message": "입력값이 올바르지 않습니다.",
  "errors": {
    "title": "제목은 필수입니다."
  }
}
```

### 존재하지 않는 게시글

404 Not Found

```json
{
  "success": false,
  "code": "POST_NOT_FOUND",
  "message": "게시글을 찾을 수 없습니다. ID: 999",
  "errors": {}
}
```

## 12. 오류 코드 목록

| Status | Error Code | 설명 |
| --- | --- | --- |
| 400 | VALIDATION_ERROR | 입력값 검증 실패 |
| 400 | INVALID_JSON | 잘못된 JSON 요청 |
| 400 | INVALID_PARAMETER | 잘못된 요청 파라미터 |
| 401 | UNAUTHORIZED | Basic 인증 누락 또는 실패 |
| 403 | FORBIDDEN | 게시글 변경 권한 부족 |
| 404 | POST_NOT_FOUND | 게시글이 존재하지 않음 |
| 해당 HTTP 상태 | HTTP_ERROR | 기타 HTTP 오류 |
| 500 | INTERNAL_SERVER_ERROR | 서버 내부 오류 |

※ 문서의 게시글 ID 및 날짜는 응답 형식을 설명하기
위한 예시이며 실제 응답값과 다를 수 있다.

## v2 추가 기능 (구현 초안, 검증 대기)

기존 위 계약은 v1으로 유지한다. 신규 회원·게시글·댓글·좋아요 API 경로 및 응답은 [3단계 상세 설계](design-v3.md#5-api-v2-계약예정)와 [v2 검증 안내](v2-verification.md)를 참고한다.
