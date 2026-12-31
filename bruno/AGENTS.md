# Bruno API 테스트 지침

[루트 지침](../AGENTS.md)과 함께 적용한다. 아래 항목은 테스트 작성·검토 기준이다. 현재 컬렉션의 실행 결과는 별도로 기록한다.

## 실행 환경

- Bruno에서 `bruno/Board API` 컬렉션을 열고 `environments/Local.yml`의 Local을 선택한다. `baseUrl` 기본값은 `http://localhost:8080`이다. 실행 전 테스트 대상 서버와 연결된 DB를 확인한다.
- `opencollection.yml`의 HTTP Basic 설정을 일반 요청에서 `auth: inherit`으로 상속한다. `apiAdminUsername`과 `apiAdminPassword`는 각각 서버의 API_ADMIN_USERNAME과 API_ADMIN_PASSWORD에 맞춰 로컬 secret으로 입력한다.
- 실제 계정·비밀번호·Authorization 값을 YAML, 스크립트, CLI 명령문에 하드코딩하지 않는다. 내보낸 환경 파일과 실행 로그에도 인증 정보를 남기지 않는다. 인증 예외 검증은 해당 요청에만 별도 설정을 적용한다.

## 순서와 데이터 보호

1. Collection Runner에서 seq 순서로 실행한다. 생성 → 목록 → 단건 → 수정 → 수정 확인 → 삭제 → 삭제 후 조회 흐름을 유지한다. 같은 환경의 postId를 공유하는 실행을 병렬로 돌리지 않는다.
2. Create Post 직전에 `bru.setEnvVar("postId", "")`로 이전 값을 비운다. 201, success=true와 유효한 data.id를 확인하고 `bru.setEnvVar("postId", String(body.data.id))`로 전달한다.
3. 후속 요청은 `{{baseUrl}}/api/posts/{{postId}}`를 사용한다. 생성 실패, ID 누락 또는 출처 불명 시 의존 요청을 중단한다. 고정 ID나 목록 첫 항목을 수정·삭제 대상으로 쓰지 않는다.
4. 이번 실행에서 만든 리소스만 정리한다. 삭제 후 같은 ID의 404를 확인한 다음 postId를 비운다. 중단되거나 예외 테스트가 뜻밖에 생성에 성공하면 생성 응답으로 소유가 확인된 데이터만 정리한다. 불확실하면 삭제하지 말고 잔여 항목을 보고한다. 실행 전후 기존 게시글의 ID와 값이 동일한지 확인한다.

## 검증 기준

- HTTP 상태와 루트의 공통 응답을 함께 검증한다. 생성은 201, Location과 data.id의 일치, 조회·수정은 200과 실제 필드 값, 삭제는 204와 빈 본문을 확인한다. 목록은 배열 여부, 생성 ID 포함 여부와 정렬을 검증한다. 기존 건수나 ID 순번을 가정하지 않는다.
- 오류는 success=false, 예상 code, 비어 있지 않은 message, errors 객체를 확인한다. 검증 오류는 대상 필드까지 확인한다. 잘못된 JSON, 숫자가 아닌 ID, 입력 검증 실패는 각각 400의 INVALID_JSON, INVALID_PARAMETER, VALIDATION_ERROR다. 삭제된 게시글은 404 POST_NOT_FOUND다.
- 생성·수정 모두 누락, null, 빈 문자열, 공백만 있는 값과 길이 경계를 점검한다. 제목 100자·본문 200자는 성공, 각각 101자·201자는 실패해야 한다. 실패 후 저장 상태도 확인한다.
- 인증 누락·오류는 401 UNAUTHORIZED와 WWW-Authenticate, 인증된 비관리자의 변경은 403 FORBIDDEN을 검증한다. 기본 서버는 관리자만 등록한다. 비관리자 계정이 없는 환경에서는 MockMvc 검증과 Bruno 미실행을 구분한다.
- 변경 후 기존 CRUD와 예외 요청을 순서대로 회귀 검증한다. 실행 환경, 요청 수와 검증 수, 실패·건너뜀, 정리 결과를 기록한다. 실행하지 않은 요청은 성공으로 보고하지 않는다.
