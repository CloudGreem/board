# 3단계 상세 설계 — 회원·좋아요·다단계 대댓글

- 기준: main `4cd84dbccc98ac6a3cc2d669c11996e417009fc9` (원격 조회 시점).
- 상태: 분석/설계만 완료 대상으로 함. 아래의 스키마, 경로, 클래스는 **구현 예정안**이다.
- [요구사항](requirements-v3.md) · [기존 API](api-spec.md) · [기존 ERD](erd.md) · [기존 테스트 기록](test-results.md)

## 1. 현재 저장소 분석

| 영역 | 실제 코드/설정 | 설계 영향 |
| --- | --- | --- |
| 개발 지침 | [루트](../AGENTS.md), [DB](../db/AGENTS.md), [Bruno](../bruno/AGENTS.md) | 계층 및 응답 유지, 승인 없는 DDL/데이터 변경 금지, 별도 MySQL 검증. 루트의 댓글·페이징 범위 제외 문구와 DB 지침의 전체 조회 문구는 이미 구현된 2단계와 불일치한다. 구현 단계에서 별도 정정하되 현재는 변경하지 않는다. |
| SecurityConfig | InMemoryUserDetailsManager, 환경 관리자, BCrypt, STATELESS, v1 POST/PUT/DELETE ADMIN, 기타 v1 인증, anyRequest permitAll | v2는 현재 규칙에 그대로 추가하면 공개된다. 명시적 매처와 서비스 소유권 검증 필요. |
| PostController / PostService | /api/posts 전체 배열 + /page, CRUD, 생성 201 Location, 삭제 204 | 기존 경로/DTO·시간/정렬 불변; v2 별도 컨트롤러 |
| CommentController / CommentService | /api/posts/{postId}/comments CRUD, list roots + replies IN, 부모 활성 잠금·소속 및 1단계 제한, 단건 active 필터 | v1 쿼리와 제한 보존, 신규 깊이와 별도 v2 목록·인가 적용 |
| CommentRepository / CommentResponse | roots는 활성 루트 또는 활성 직접 답글이 있는 삭제 루트, replies는 활성 직접 답글, 삭제 본문 null, 단건 replies=[] | 단순히 깊이만 늘리면 깊은 댓글이 누락되거나 deleted 조상 경로가 끊긴다. v2 조회 별도 설계 필요. |
| Paging / PageResponse | page=0,size=10, 1~100, items,page,size,totalElements,totalPages,hasPrevious,hasNext | 같은 규칙으로 v2 부모 단위 페이지 구성 |
| DB | db/init/01-schema.sql, 02-comments.sql 및 db/migration/02-comments.sql | posts/ comments 기존 FK·값 보존. 신규 설치/기존 볼륨 업그레이드 분리 |
| application.yaml / Compose | validate, SQL init never, 외부 board-mysql-data, 필수 4개 환경변수, MySQL 8.4 | 자동 스키마 갱신 및 볼륨 삭제 금지 |
| 테스트 | BoardApplicationTests 9개 @Test, H2 create-drop, 실제 MySQL 검증은 별도 | readerCanOnlyRead가 InMemoryUserDetailsManager를 주입하여 임시 USER를 생성하므로 기존 Bean 및 테스트 경로를 유지해야 한다. |
| Bruno | 13 게시글 + 1 통합 Scenario + Comment API 24 요청 = 38; Local, Basic inherit, folder seq 15 | 기존 파일/순서/assertion 그대로 보존. 신규 v2 테스트 별도 컬렉션 또는 독립 실행 폴더 추가. |
| 보안 발견 | bruno/Board API/environments/Local.yml에 인증 변수가 일반 값과 secret으로 중복 선언되어 있으며 평문 비밀값이 Git 추적됨 | 값은 여기에 재현하지 않는다. 실제 사용 중이면 즉시 교체하고 노출 범위를 확인한다. 추후 별도 승인 변경으로 일반 값 제거·secret 단일 선언 및 안전한 로컬 주입 검증. 이 문서 커밋은 기존 파일을 변경하지 않는다. |

현재 README 및 test-results의 38/38 성공은 이전 실행 이력이다. 이번에는 원격 파일의 정적 분석만 했으며 로컬 앱, DB, Bruno 실행은 하지 않았다.

## 2. 호환성 전략

신규 v2와 기존 v1은 동일 posts/comments 테이블을 공유한다. 이중 저장 또는 복제는 하지 않는다. 신규 DTO만 새 필드를 노출한다.

| 항목 | 기존 /api/posts (v1) | /api/v2 (신규) |
| --- | --- | --- |
| 게시글 전체/페이지 | GET /api/posts는 배열 전체, GET /page 별도 | GET /api/v2/posts는 페이지 객체 |
| 읽기/변경 권한 | 인증 사용자 읽기, ADMIN만 쓰기 | 활성 회원 읽기/작성, 본인 또는 ADMIN 변경 |
| 댓글 생성 | root/직접 답글만, 활성 대댓글 부모 지정 시 400 INVALID_PARENT | depth 0~5, 6은 400 COMMENT_DEPTH_EXCEEDED |
| 댓글 목록 | root 페이지 + 활성 depth1 replies, 기존 집계 | parentId별 직접 자식 페이지; hasChildren으로 다음 레벨 탐색 |
| 삭제 부모 | v1에서 활성 **직접** 답글이 있는 삭제 루트만 표시; depth1 삭제는 숨김 | 활성 후손까지 고려하여 삭제 조상을 표시, 원문 null |
| 단건/수정/삭제 | 활성 depth 0~1만, 그 외 404 COMMENT_NOT_FOUND | 활성 depth 0~5 (권한/소속 확인) |
| 응답 필드 | 기존 PostResponse, CommentResponse 그대로 | depth, authorId, likeCount, likedByMe, hasChildren 등 별도 DTO |
| 생성/삭제 | 기존 Location 및 204 빈 본문 | v2 Location 및 204 빈 본문 |

- v1의 POST에서 다른 글 또는 활성 depth>=1 부모는 기존 400 INVALID_PARENT를 유지한다. 미존재/삭제 부모는 기존 404. v1 단건 경로에서 v2의 깊은 댓글 ID를 직접 입력해도 접근 불가.
- v1로 등록된 일반 댓글/답글과 v2의 depth 0~1 활성 댓글은 양쪽에서 보인다. v1 ADMIN의 논리 삭제/게시글 물리 삭제가 v2의 활성 후손과 좋아요 정책에도 정확히 적용되도록 삭제 업무를 공통화한다.
- v1 삭제 루트→삭제 depth1→활성 depth2는 v1 목록에서 루트까지 숨겨질 수 있다(기존 직접 자식 규칙 유지). v2에서는 3단계 경로를 모두 볼 수 있다. v1 숨김은 DB 삭제나 v2 소실을 의미하지 않는다. v1에 깊은 댓글 본문/새 필드가 유출되지 않는지 검증한다.
- 기존 사용자에게 v2 작성 권한을 자동 부여하지 않는다. 임시 v1 인증 전용 USER는 v1 조회 가능; v2에서는 영속 member 연결 없이 호출하면 403. 기존 v1 회원·게시글 응답 및 오류 필드/코드 변경 금지.
- v2 배포 이후 v1 요청의 삭제도 신규 FK/좋아요 정리 규칙을 통과해야 한다. 구 버전 바이너리를 단순 재배포하는 것은 깊이 및 소유권 제약과 충돌할 수 있다(7절).

## 3. DB 설계(예정)

```mermaid
erDiagram
    MEMBERS o|--o{ POSTS : authors
    MEMBERS o|--o{ COMMENTS : authors
    POSTS ||--o{ COMMENTS : contains
    COMMENTS o|--o{ COMMENTS : parent
    MEMBERS ||--o{ POST_LIKES : likes
    POSTS ||--o{ POST_LIKES : receives
    MEMBERS ||--o{ COMMENT_LIKES : likes
    COMMENTS ||--o{ COMMENT_LIKES : receives
```

| 테이블/컬럼 | 타입/제약(제안) | 설명 |
| --- | --- | --- |
| members.id | BIGINT PK AUTO_INCREMENT | 안정적인 회원 식별자 |
| members.username | VARCHAR(191) NOT NULL | USER는 3~30 ASCII 소문자; 기존 환경 관리자 로그인 문자열은 그대로 보존(길이 사전 확인) |
| members.username_key | VARCHAR(191) UNIQUE NOT NULL, utf8mb4 binary 비교 | 이름 예약·중복 검사용 정규화 키; USER 소문자 ASCII, 관리자 Locale.ROOT 소문자 변환 후 길이 사전 확인 |
| members.display_name | VARCHAR(50) NOT NULL | 표시명 |
| members.password_hash | VARCHAR(100) NULL | USER BCrypt 해시만 저장, 환경 ADMIN은 NULL |
| members.role | VARCHAR(16) NOT NULL CHECK (USER, ADMIN) | 서버만 권한 지정 |
| members.status | VARCHAR(16) NOT NULL CHECK (ACTIVE, INACTIVE) | 비활성화 시 행·ID 유지 |
| members.legacy_admin_key | TINYINT NULL UNIQUE, CHECK NULL 또는 1 | 환경 관리자 단일 행 식별; 일반 USER는 NULL |
| members.created_at, updated_at | DATETIME(6) NOT NULL | 생성/수정 시각 |
| posts.author_id | BIGINT NULL FK members.id ON DELETE RESTRICT | 기존 행 NULL 유지. 신규 등록은 인증 member ID |
| comments.author_id | BIGINT NULL FK members.id ON DELETE RESTRICT | 작성자 유지 |
| comments.depth | TINYINT UNSIGNED NOT NULL, CHECK 0~5 | 루트 parent_id NULL이면 0, 아니면 1~5; 부모.depth+1 검증 |
| post_likes.member_id, post_id | BIGINT NOT NULL, 복합 PK(member_id,post_id) | members RESTRICT, posts CASCADE |
| comment_likes.member_id, comment_id | BIGINT NOT NULL, 복합 PK(member_id,comment_id) | members RESTRICT, comments CASCADE |
| 각 likes.created_at | DATETIME(6) NOT NULL | 첫 좋아요 시각, 반복 PUT은 변경하지 않음 |

기존 posts(title100/content200/시각), comments(content500/deleted/시각/부모/게시글)의 컬럼 및 FK ON DELETE CASCADE 유지. DB에서 CHECK로 root/parent와 depth 범위를 제한하고 서비스에서 동일 게시글·부모 깊이·불변 관계를 강제한다. 기존 단일 parent FK는 같은 게시글 관계까지 DB에서 보장하지는 않으므로 직접 DML 통제 및 마이그레이션 무결성 검사를 필수로 한다. 복합 FK로 교체하는 것은 별도 MySQL CASCADE 호환 검증 후 결정하며 이번 설계는 기존 FK 교체를 요구하지 않는다.

추가 후보 인덱스: likes(post_id,member_id), likes(comment_id,member_id) 각각 대상 집계 및 삭제, posts(created_at,id), members(created_at,id), author FK에 필요한 인덱스. 기존 ix_thread(post_id,parent_id,created_at,id), ix_children(parent_id,deleted)는 유지한다. 실제 SQL 실행 계획(EXPLAIN)으로 필요성을 판단한다.

별도 좋아요 테이블을 선택한 이유는 다형 대상(type,id) 하나의 FK로는 두 테이블을 직접 참조하기 어렵기 때문이다. 카운터 컬럼은 도입하지 않는다. 실제 관계 행 COUNT와 회원별 EXISTS/batch를 사용해 수와 상태 불일치를 줄인다.

## 4. 인증·인가 및 회원 설계

- 기존 환경 ADMIN은 기존 InMemoryUserDetailsManager/BCrypt/Basic 동작으로 인증한다. 신규 DB USER는 별도 UserDetailsService 또는 composite AuthenticationProvider로 조회하되, 알려진 username의 비밀번호 실패 시 다른 공급자로 우회하지 않는다.
- 기존 InMemoryUserDetailsManager Bean, 임시 reader 생성·삭제 및 test-admin 인증을 보존할 방법을 포함한다. 일반 DB USER와 환경/메모리 계정 간 이름 충돌은 금지한다.
- 초기 관리자 연결: 승인된 앱 초기화 단계에서 환경 username을 읽고 원래 로그인 문자열은 유지한다. 별도의 정규화 예약 키(일반 회원은 소문자 ASCII, 관리자 이름도 대소문자 무시 비교 가능한 예약 키를 사용)로 가입 충돌을 막는다. legacy_admin_key=1 행이 없을 때만 단일 관리자 행을 생성하며 비밀번호 원문이나 해시는 DB에 복제하지 않는다. 동시 부팅은 unique 제약으로 보호한다. H2 test 프로필도 동일한 관리자 연결 초기화를 수행하며 실제 MySQL의 DDL/잠금 검증을 대체하지 않는다. 관리자 이름 변경/충돌 시 자동 재귀속하지 말고 시작을 중단하여 승인된 ID 유지 변경 절차를 요구한다. 기존 관리자 이름이 신규 USER 형식 밖이어도 지원한다. 길이/문자 정규화의 실제 환경 적합성은 비밀 노출 없이 적용 전 확인한다.
- DB USER 가입은 공개 POST 하나(로컬 개발 범위), 정규화/검증 후 BCrypt 인코딩하고 USER 권한만 설정한다. role/status/memberId/authorId/depth 등의 서버 관리 필드 주입은 무시하지 말고 v2에서 400으로 거부한다. 동시 회원 가입 시 특정 username_key 고유 제약만 409로 매핑하고 다른 DB 문제를 삼키지 않는다. 인증 실패/비활성은 401 + WWW-Authenticate. 인증되었으나 영속 member가 없는 임시 v1 reader는 v2 403.
- v2 본인 식별은 요청 body/query가 아니라 인증 Principal에서 memberId를 해석한다. ADMIN의 환경 이름을 사용자 이름과만 비교하여 권한을 부여하지 않는다. 기존 데이터 author_id NULL은 ADMIN만 관리. v1 신규 ADMIN 작성에도 해당 ID를 지정한다.
- v2 profile은 신원/표시명/역할/상태/시각만 반환. 타 회원 작성자 표시는 authorId만 사용. 비밀번호 변경은 본인 현재 비밀번호 검증 후 해시 교체, ADMIN 환경 계정에는 해당 API 미지원(403). 일반 회원 비활성화는 재로그인 불가, 역할 승격·재활성화 미지원. 기존 좋아요와 콘텐츠 보존.
- SecurityConfig 명시 순서: v2 가입 POST permitAll → v2 관리자 회원 경로 ADMIN → 나머지 알려진 v2 authenticated + member 검사 → 기존 v1 ADMIN 쓰기/인증 읽기 → Swagger/OpenAPI 문서 허용 → 알려지지 않은 /api/** 차단. v2 미등록 메서드/경로도 광범위한 authenticated 매처에 의해 허용되지 않도록 등록 경로·메서드를 열거한다. 서비스에서 소유권·소속 검증을 다시 수행한다. 보안 필터 오류도 기존 JSON 유지.
- Basic/기존 CSRF 설정은 로컬 실습 계약을 보존한다. 인터넷 배포 전 TLS, 제한된 CORS, CSRF 대응(특히 브라우저 Basic 저장 인증), 가입·인증 rate limit, 비밀 관리 검토가 별도 출시 조건이다. Swagger v2 회원가입 operation은 인증 불필요로 표시하고 나머지는 basicAuth 및 권한/오류 예시를 명시한다.

## 5. API v2 계약(예정)

기본 경로 /api/v2. 성공은 기존 {success:true,data:...}, 실패는 {success:false,code,message,errors:{...}}. 모든 204는 빈 본문. API가 데이터 반환 시 Content-Type application/json. v1은 기존 계약 유지.

| 메서드/경로 | 권한 | 요청·성공 |
| --- | --- | --- |
| POST /members | 공개 | {username,displayName,password}, 201 + Location: /api/v2/members/{memberId} (가입 직후 본인 인증 필요) |
| GET /members/me | 활성 member/ADMIN | 200 MemberResponse |
| GET /members/{memberId} | 본인/ADMIN | 200 MemberResponse, 타인 USER는 조회 여부와 무관하게 403 |
| PUT /members/me | 본인 USER | {displayName}, 200 MemberResponse |
| PUT /members/me/password | 본인 USER | {currentPassword,newPassword}, 204 |
| DELETE /members/me | 본인 USER | 204 비활성화 |
| GET /admin/members?page=0&size=10 | ADMIN | 200 PageResponse<MemberResponse> |
| GET /admin/members/{memberId} | ADMIN | 200 MemberResponse |
| DELETE /admin/members/{memberId} | ADMIN | USER 비활성화 204, 이미 INACTIVE도 204; ADMIN 대상 403 |
| GET /posts?page=0&size=10 | 활성 member/ADMIN | 200 PageResponse<PostV2Response> |
| POST /posts | 활성 member/ADMIN | {title,content}, 201 + Location /api/v2/posts/{postId} |
| GET /posts/{postId} | 활성 member/ADMIN | 200 PostV2Response |
| PUT /posts/{postId} | 소유자/ADMIN | {title,content}, 200 |
| DELETE /posts/{postId} | 소유자/ADMIN | 204 |
| GET /posts/{postId}/comments?parentId={parentId}&page=0&size=10 | 활성 member/ADMIN | parentId 생략=루트; 지정 시 해당 부모의 직접 자식, 200 PageResponse<CommentV2Response> (빈 parentId 문자열은 400) |
| POST /posts/{postId}/comments | 활성 member/ADMIN | {content,parentId?}, 201 + Location /api/v2/posts/{postId}/comments/{commentId} |
| GET /posts/{postId}/comments/{commentId} | 활성 member/ADMIN | 활성 댓글 단건 200 |
| PUT /posts/{postId}/comments/{commentId} | 소유자/ADMIN | {content}, 200 |
| DELETE /posts/{postId}/comments/{commentId} | 소유자/ADMIN | 204 논리 삭제 |
| PUT /posts/{postId}/likes/me | 활성 member/ADMIN | body 없이 자신의 좋아요 설정, 204 |
| DELETE /posts/{postId}/likes/me | 활성 member/ADMIN | body 없이 자신의 좋아요 취소, 204 |
| PUT /posts/{postId}/comments/{commentId}/likes/me | 활성 member/ADMIN | body 없이 자신의 좋아요 설정, 204 |
| DELETE /posts/{postId}/comments/{commentId}/likes/me | 활성 member/ADMIN | body 없이 자신의 좋아요 취소, 204 |

MemberResponse: id, username, displayName, role, status, createdAt, updatedAt. PostV2Response: 기존 5개 필드 + authorId (nullable), likeCount (long), likedByMe (boolean). CommentV2Response: 기존 id/postId/parentId/parentDeleted/content/deleted/createdAt/updatedAt + depth, authorId, likeCount, likedByMe, hasChildren. v2는 replies 배열을 제공하지 않고 부모별 페이지로 탐색한다. 등록 Location은 접근 가능한 v2 단건 URL이며 회원 가입은 인증 후 본인 또는 ADMIN에게 접근 가능한 고유 ID URL을 의미한다.

예: depth=1 부모 ID가 20이면 GET /api/v2/posts/10/comments?parentId=20&page=0&size=10. 아래 값은 형식 예시이며 실제 ID가 아니다.

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": 21, "postId": 10, "parentId": 20, "parentDeleted": true,
        "depth": 2, "authorId": 7, "content": "예시 답글",
        "deleted": false, "likeCount": 2, "likedByMe": true, "hasChildren": false,
        "createdAt": "2026-12-31T10:00:00", "updatedAt": "2026-12-31T10:00:00"
      }
    ],
    "page": 0, "size": 10, "totalElements": 1, "totalPages": 1,
    "hasPrevious": false, "hasNext": false
  }
}
```

| 조건 | HTTP / code |
| --- | --- |
| 입력 누락/길이/공백/서버 필드 주입 | 400 VALIDATION_ERROR |
| 잘못된 JSON / 경로 ID 또는 페이지 입력 | 400 INVALID_JSON / INVALID_PARAMETER |
| 다른 글의 부모 지정 / 깊이 초과 | 400 INVALID_PARENT / COMMENT_DEPTH_EXCEEDED |
| 인증 실패 | 401 UNAUTHORIZED + WWW-Authenticate |
| 다른 작성자 변경, 회원 관리 권한 부족, 환경 ADMIN 비밀번호 변경/비활성화 시도 | 403 FORBIDDEN |
| 현재 비밀번호 불일치(인증된 자기 변경 요청) | 400 INVALID_CURRENT_PASSWORD |
| 게시글 없음 | 404 POST_NOT_FOUND |
| 댓글 없음/삭제/다른 글 소속/조회 불가능한 부모 | 404 COMMENT_NOT_FOUND |
| 관리자 조회 대상 회원 없음 | 404 MEMBER_NOT_FOUND |
| 가입 username 중복 또는 예약명 | 409 USERNAME_ALREADY_EXISTS |
| 해결되지 않은 일시적 잠금 실패 | 503 REQUEST_RETRY_REQUIRED (v2 신규; 데이터 상태 확인 후 재시도) |

단일 리소스 조회·변경·좋아요에서는 게시글 존재→댓글 소속/활성→소유권 순 검증(인증·라우팅 입력 검증 후). 비활성 회원부터 차단. 같은 대상의 반복 댓글 삭제는 v1/v2 모두 404이지만 좋아요 취소는 활성 대상에서 이미 내 좋아요가 없으면 204. 사라진 대상은 404이다. member 비활성화 반복은 관리자 경로 204, 자기 경로는 인증 실패 401.

## 6. 처리 흐름·동시성·조회

### 계층

신규 MemberController, MemberAdminController, PostV2Controller, CommentV2Controller, LikeController → MemberService, Post/Comment 업무 서비스, LikeService → MemberRepository, PostRepository, CommentRepository, PostLikeRepository, CommentLikeRepository. 신규 Member/PostLike/CommentLike Entity, v2 DTO 분리. 기존 컨트롤러의 경로·서명 및 v1 DTO 유지; 공통 명령 서비스에 삭제와 잠금, 작성자 결정, 깊이 생성 규칙을 위임. Lombok 생성자 주입 및 @Transactional 유지. 기존 ApiException/GlobalExceptionHandler 사용.

### 댓글

1. 인증 member 확인(쓰기에서 ACTIVE 상태 재검증).
2. 대상 post를 잠그고 동일한 post 범위에서 부모를 잠근다; 루트는 depth=0, 활성 부모는 parent.depth+1. v1은 1, v2는 5 초과 거부. parent/post/author/depth 변경 없는 INSERT.
3. 수정·삭제는 동일 잠금과 active/소유권 확인 후 수행. 삭제는 deleted=true, updatedAt 갱신과 해당 댓글 좋아요 삭제를 한 트랜잭션에 처리. 후손의 deleted/내용/좋아요는 바꾸지 않는다.
4. 게시글 삭제는 기존 물리 삭제 및 FK CASCADE로 전체 깊이 댓글과 좋아요 제거. JPA cascade를 추가해 이중 삭제하지 않는다. MySQL 실제 경로와 중간 실패 롤백 확인.

### v2 목록

활성 노드와 활성 후손이 하나라도 있는 삭제 노드만 표시한다. 최대 5 깊이의 재귀 CTE 또는 동등한 bounded SQL을 사용해 활성 노드에서 조상까지 거슬러 visible ID 집합을 구한다. 대상 post_id를 모든 단계에 유지하고 반복 깊이 제한 및 순환 사전 검사를 한다. 요청 parentId의 존재·같은 게시글·표시 가능 여부 확인(삭제 조상도 표시 가능하면 자식 페이지 조회 200). 루트/직접 자식 scope에서 visible ID만 count 및 order/limit/offset 적용. hasChildren은 표시 가능한 직접 자식 존재 여부. likes와 본인 여부는 페이지 ID 기준 GROUP BY/EXISTS 일괄 조회. 삭제 조상은 content=null, likeCount=0, likedByMe=false, 원래 ID/parentId 보존. 모든 후손 삭제 시 조상 숨김, 단건 삭제 댓글은 404 유지. 깊이 제한만으로 폭이 제한되지 않으므로 전체 트리 JSON을 한 번에 반환하지 않는다. 페이지당 N+1 없이 일정한 쿼리 수(예: 부모 확인·페이지·count·hasChildren·likes), 실제 수치와 EXPLAIN은 구현에서 측정한다. 동시 삽입/삭제 중 offset 페이지 경계 이동은 가능하며 정렬 안정성은 쓰기 없는 데이터에서 보장한다.

### 좋아요 및 잠금 규칙

- 쓰기 트랜잭션에서 순서 통일: 인증한 회원 row(활성 재확인) → 대상 post row → 필요한 comment row(동일 post, 여러 개면 ID 오름차순) → likes 행. v1 ADMIN의 게시글 삭제/댓글 삭제/등록도 같은 post lock 규칙 적용. 회원 비활성화는 자신/대상 member row 잠금 후 상태만 변경. 관리자에 의한 회원 상태 변경에서 두 member를 잠그면 ID 순으로 통일한다. DB lock의 역순 진입 금지.
- 좋아요 PUT은 잠근 대상의 존재/활성 검사 후 내 복합 키 조회, 없으면 INSERT. DELETE는 같은 조건에서 내 행만 제거; 부재도 성공. 복합 PK가 최종 중복 방어선이다. 중복 경로가 발생하면 해당 대상 제약 위반만 구분하고 실패 트랜잭션 롤백 후 새 트랜잭션에서 존재/회원/대상 검증하여 이미 설정된 경우 204로 처리한다. 다른 제약 위반은 성공으로 변환하지 않는다.
- post 삭제/댓글 논리 삭제와 좋아요 경합 시 대상 잠금으로 직렬화한다. 먼저 성공한 좋아요가 삭제 트랜잭션에 의해 제거되거나 삭제 이후 PUT이 404를 반환한다. 회원 비활성과 경합 시 비활성화 전 완료한 좋아요는 남고 이후 요청은 401. deadlock/timeout은 작은 bounded retry 또는 rollback 후 명시적 503; 결과를 추정해 무조건 204 처리하지 않는다.
- likedByMe와 likeCount는 동일 읽기 트랜잭션의 일관된 시점으로 조회(실제 MySQL 격리 수준 확인). 요청이 끝난 이후 다른 사용자의 쓰기가 일어나면 수는 자연스럽게 변할 수 있다. likes는 대상 updated_at을 건드리지 않는다. 포스트 단위 직렬화는 학습용 안전성 우선 설계이며 핫 게시글의 처리량은 측정 후 개선한다.

## 7. DB 마이그레이션·복구·배포 계획(실행 금지 상태)

1. 사용자 승인 전에는 실제 DB/볼륨에 연결해 변경하지 않는다. 먼저 별도 MySQL 8.4·별도 볼륨·별도 포트로 신규 설치와 v1 복제 업그레이드 검증. 프로젝트명만 바꾸면 외부 볼륨을 공유하므로 다른 volume 이름과 mount를 명시·검증한다.
2. 신규 설치용 db/init/03-member-likes.sql과 기존 설치용 db/migration/03-member-likes.sql(필요 시 단계별 파일)을 추후 작성한다. 초기 01/02 및 기존 migration은 변경하지 않는다. 대상 스키마, 버전, SHOW CREATE TABLE, 권한, 엔진/콜레이션, FK 및 인덱스, 부모/게시글 소속·고아·순환·기존 깊이 0/1 전제, 스키마 적용 상태, 관리자 이름 조건을 사전 점검. 불일치는 자동 보정하지 않고 중단한다.
3. 쓰기를 중단하고 승인된 백업 및 별도 복원 시험을 완료한다. 원래 posts/comments의 모든 컬럼을 PK 정렬 비교용으로 보관한다. members 생성 → author_id nullable 추가 → comments.depth 임시 nullable 추가 → 기존 root=0/직접 답글=1을 새 열에만 보정 → depth NOT NULL 및 CHECK/FK 추가 → likes 테이블/인덱스 추가 → 구조/데이터 검증. 기존 작성자는 NULL, 과거 시각·본문·삭제 표시는 그대로. DDL은 암시적 커밋이 있으므로 단계별 결과/재개 조건을 기록하고 적용된 DDL을 맹목 재실행하지 않는다.
4. 새 앱 validate 기동(자동 DDL 금지); 관리자 연결 및 기존 Basic 계정 확인. 기존 38개 회귀와 신규 테스트는 격리 환경에서 먼저 통과한 상태여야 한다. 운영 적용 직후 읽기 전용 검증 및 필요 시 소유 확인된 테스트 글로 승인된 smoke test. 기존 원래 열 hash/전체 값, 행 수, FK와 orphan=0, depth/parent 검증, 새 likes=0을 확인한다. init 스크립트가 기존 볼륨에서 자동 실행된다고 가정하지 않는다.
5. 문제 시 쓰기 중단/새 기능 비활성화, 이전 백업과 실제 상태 비교. 이전 바이너리는 depth 필수 열을 채우지 못하고 깊은 댓글을 직접 조회할 수 있으며 댓글 논리 삭제 시 좋아요를 정리하지 못한다. **v2 쓰기 시작 후 단순 구 버전 재배포·컬럼 삭제 금지.** 무손실 우선: v1 호환 새 앱으로 고정/수정 배포, 신규 쓰기만 차단. v2 데이터가 없고 별도 복원이 검증된 경우에만 승인된 전체 롤백/백업 복원을 고려한다. 새 v2 데이터를 잃을 수 있는 복원은 별도 데이터 이전·사용자 승인 필요. 볼륨 삭제, prune, down -v 금지.

## 8. 기존 38개 Bruno 테스트 분석/보존 기준

| 그룹 | 요청 | 고정할 검증 |
| --- | --- | --- |
| 기존 게시글(13) | Create Post, Get All Posts, Get Post, Update Post, Get Updated Post, Delete Post, Get Deleted Post, Empty Title, Blank Title, Empty Content, Title Too Long, Content Too Long, Invalid ID | 201/200/204/404, data 배열·ID/내용·수정 후 값, 400 VALIDATION_ERROR/INVALID_PARAMETER, postId 자동 전달 |
| Scenario(1) | Comment and Paging Scenario | 2개 글, 경계 1/500/501·필수값, 수정/생성 시각, 같은 글/부모, nested 400 INVALID_PARENT, 삭제 부모 404·마스킹, 답글 유지/제거, 401 및 선택적 일반 계정 403, root 및 post 페이지 기본/크기 1·100/경계·순서·집계, 독립 글 보존 및 finally cleanup/전체 스냅숏 |
| Comment API(24) | 01 Create Test Post; 02 Create Comment; 03 Create Reply; 04 Create Second Comment; 05 Get All Comments; 06 Get Comment; 07 Update Comment; 08 Get Updated Comment | 실행 고유 글/스냅숏/소유 검증, 자동 ID, 201 Location, 부모·자식·시각과 수정 값 |
| 같은 그룹 계속 | 09 Get Post Page; 10 Get Next Post Page; 11 Get Comment Page; 12 Get Next Comment Page; 13 Delete Comment; 14 Get Deleted Comment; 15 Get Remaining Replies; 16 Update Deleted Comment; 17 Delete Already Deleted Comment | 2쪽·ID 무중복/집계, 204 빈 본문, 404 COMMENT_NOT_FOUND, 삭제 루트 마스킹과 활성 답글 유지 |
| 같은 그룹 계속 | 18 Create Nested Reply; 19 Create Reply To Deleted Comment; 20 Create Empty Comment; 21 Get Invalid Page; 22 Get Invalid Size; 23 Delete Test Post; 24 Get Comments Of Deleted Post | 400 INVALID_PARENT, 404 삭제 부모, 400 입력/페이지, 검증한 글만 삭제, 404 POST_NOT_FOUND 및 원본 전체 값 비교 |

Bruno 파일과 순서를 유지한다. 01이 기존 목록 스냅숏을 못 얻거나 이전 실행 상태가 남으면 후속 요청이 안전하게 중단된다. 실패를 성공으로 바꾸기 위해 이 보호 장치를 삭제하지 않는다. Local 선택·baseUrl·Basic 인증 실패(401) 해결을 테스트 변경과 구분한다. 기존 추적 인증값 보안 조치는 별도 범위이며 테스트 assertion/Scenario 변경 사유가 되지 않는다. 신규 v2는 별도 Collection(기존 38개 Runner 수 유지)으로 관리자·회원 A·회원 B 계정과 독립 런타임 ID를 사용한다. 새 환경에는 secret 이름만 커밋한다.

## 9. 신규 검증 계획(모두 미실행)

| ID | 시나리오 및 검증 |
| --- | --- |
| T-M1 | 회원 가입, 중복/동시 가입, 예약 ADMIN 이름/대소문자, 길이/누락/공백/UTF-8 바이트, role 주입, DB 해시와 raw 미노출 |
| T-M2 | Basic 로그인·본인 조회·표시명·비밀번호 변경(이전 비번 401), 타 회원 관리 403, ADMIN 조회·비활성화, 비활성 401 및 기존 콘텐츠/좋아요 보존; v1 env ADMIN/임시 reader 회귀 |
| T-A1 | 인증 누락·실패, 모든 v2 경로 보호, USER A 작성/변경, USER B 조회·변경 403, ADMIN 변경, 기존 NULL 소유 데이터 ADMIN만 변경, 교차 게시글 404, 거부 후 값 비교 |
| T-L1 | 양쪽 좋아요 PUT 204 x2, 두 회원 count 2, likedByMe A/B 각각, DELETE 204 x2 및 count 변화, 자기 좋아요, 없는/삭제 댓글 404, 타 게시글 404, timestamp 불변 |
| T-L2 | 별도 DB 연결과 동시 요청 barrier로 같은 회원 동일 대상 PUT 2건 성공 및 PK 1행, 서로 다른 회원 2행; PUT/DELETE 및 대상 삭제 경합의 가능한 최종 상태와 DB orphan/중복 0; 롤백 유도 후 삭제·좋아요 원상 유지; 비활성화 경합 |
| T-R1 | 같은 글 root→depth1…5 연쇄 생성, depth6 400, 다른 글 부모 400, 없는/삭제 부모 404, 빈/공백/500/501자, 순환/부모 변경 방지, 각 depth CRUD 및 소유권 |
| T-R2 | 중간 논리 삭제 후 활성 손자와 depth5 유지, 삭제 부모/중간 경로 본문 숨김, 해당 likes만 제거; 마지막 활성 후손 삭제 시 조상 제외. v1 shallow 목록/총계/깊은 단건 404 및 nested create 400 그대로 |
| T-P1 | post, root, 자식, admin member 21건 page 0/1/2 = 10/10/1, 1/100, 음수/비숫자/0/101, 빈/초과 페이지, 동률 ID 정렬, 부모 scope/삭제 조상 집계, 쿼리 수·EXPLAIN |
| T-D1 | 실제 MySQL 8.4 신규 init와 기존 posts/comments upgrade, 기존 모든 필드 비교, 0/1 depth 보정, FK cascade 모든 깊이에서 실제 행 삭제·rollback, 신규 열/제약/인덱스 확인, 재생성 영속성 및 복구 리허설 |
| T-B1 | 기존 38개 Runner 전부 그대로 실행(9 JUnit/MockMvc도 재실행), 신규 v2 컬렉션 별도 실행, Swagger v1/v2 경로/인증 확인. 실제 요청 수·assertion 수·실패/skip·정리 결과 독립 기록 |

격리 MySQL에서 생성 응답 ID·고유 사용자명/제목 및 사전 스냅숏으로 소유권 확인 후 수정/삭제한다. 사전 존재 ID 또는 목록 첫 항목을 수정/삭제하지 않는다. 기존 38개와 신규 v2는 서로 다른 변수 이름 및 순차 실행. 예상치 못한 생성 성공 시 소유 확인된 리소스만 정리, 실패 시 잔여 ID를 보고하고 불확실하면 삭제 금지. v2 테스트 글 삭제로 댓글·좋아요를 정리하고 테스트 회원 비활성화 확인 후 격리 DB 자원만 제거(회원 물리 삭제 API는 없다). 실제 보존 DB에는 테스트 회원을 만들지 않는다. 실행 전후 원본 posts/comments/회원/좋아요 값을 비교해 회귀와 고아 여부를 확인한다.

## 10. 이후 구현 순서

1. 본 문서 정책 검토/승인 및 보안 발견 별도 조치. 기존 AGENTS의 기능 범위 문구 정정 범위 확인.
2. 격리 DB에서 additive schema와 Member/인증/인가, 작성자 매핑 구현 및 검증.
3. v2 댓글 깊이와 조회, v1 호환 projection 및 공통 삭제 잠금 구현.
4. 좋아요 Entity/서비스/권한/동시성 및 집계 구현.
5. 신규 Bruno, JUnit, 실제 MySQL 검증과 기존 38개 회귀. README/OpenAPI/기존 docs를 구현된 상태에 맞춰 갱신.
6. 마이그레이션 승인 후 실 DB 적용. 커밋·검토·병합은 별도 단계. 이번 브랜치에는 설계 문서만 추가한다.
