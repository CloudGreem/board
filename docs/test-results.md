
# 게시판 테스트 결과 보고서

> 3~7절은 인증 적용 전 기록이다. 인증 적용 후 자동화 테스트 및 Docker 실환경 결과는 8절에 기록한다.

## 1. 테스트 목적

게시판 CRUD 기능, 입력값 검증, 공통 예외 처리 및
Docker 실행 환경의 정상 동작 여부를 검증한다.

Swagger UI와 Bruno를 활용하여 API 요청 및 응답을 검증하고,
반복 실행 가능한 API 테스트 환경을 구성한다.

## 2. 테스트 환경

| 항목 | 환경 |
| --- | --- |
| OS | Windows |
| Java | Java 17 |
| Framework | Spring Boot |
| Database | MySQL 8.4 |
| API 테스트 도구 | Swagger UI / Bruno |
| DB 관리 도구 | DataGrip |
| 실행 환경 | IntelliJ / Docker Compose |
| Base URL | http://localhost:8080 |

## 3. 정상 기능 테스트

| ID | 테스트 항목 | 기대 결과 | 실제 결과 |
| --- | --- | --- | --- |
| TC-01 | 게시글 생성 | 201 Created | 성공  |
| TC-02 | 게시글 전체 조회 | 200 OK | 성공 |
| TC-03 | 게시글 단건 조회 | 200 OK | 성공  |
| TC-04 | 게시글 수정 | 200 OK | 성공  |
| TC-05 | 게시글 삭제 | 204 No Content | 성공  |

## 4. 예외 및 경계값 테스트

| ID | 테스트 항목 | 기대 결과 | 실제 결과 |
| --- | --- | --- | --- |
| TC-06 | 빈 제목 입력 | 400 | 성공 |
| TC-07 | 공백 제목 입력 | 400 | 성공 |
| TC-08 | 빈 본문 입력 | 400 | 성공 |
| TC-09 | 제목 100자 입력 | 201 | 성공 |
| TC-10 | 제목 101자 입력 | 400 | 성공 |
| TC-11 | 본문 200자 입력 | 201 | 성공 |
| TC-12 | 본문 201자 입력 | 400 | 성공 |
| TC-13 | 존재하지 않는 게시글 조회 | 404 | 성공 |
| TC-14 | 존재하지 않는 게시글 수정 | 404 | 성공 |
| TC-15 | 존재하지 않는 게시글 삭제 | 404 | 성공 |
| TC-16 | 문자열 ID 입력 | 400 | 성공 |
| TC-17 | 잘못된 JSON 요청 | 400 | 성공 |

## 5. Docker 환경 테스트

| ID | 테스트 항목 | 기대 결과 | 실제 결과 |
| --- | --- | --- | --- |
| TC-18 | Docker 이미지 빌드 | 빌드 성공 | 성공 |
| TC-19 | MySQL 컨테이너 실행 | Healthy | 성공 |
| TC-20 | Spring Boot 컨테이너 실행 | 정상 실행 | 성공 |
| TC-21 | Docker 환경 Swagger 접속 | 접속 성공 | 성공 |
| TC-22 | 기존 게시글 조회 | 기존 데이터 유지 | 성공 |
| TC-23 | 컨테이너 재생성 | 데이터 유지 | 성공 |

## 6. 데이터 보존 검증

- Database: board
- Table: posts
- Docker Volume: board-mysql-data

전환 전 확인한 데이터:

- 게시글 개수: 6개
- 게시글 ID: 1, 2, 3, 4, 7, 8

Docker Compose 전환 후 기존 데이터가 유지되는지
게시글 조회 API를 통해 확인하였다.

## 7. Bruno API 테스트

### 7.1 Collection 구성

- Collection: Board API
- Environment: Local
- baseUrl: http://localhost:8080
- postId: 게시글 생성 응답에서 추출

### 7.2 테스트 실행 순서

1. Create Post
2. Get All Posts
3. Get Post
4. Update Post
5. Get Updated Post
6. Delete Post
7. Get Deleted Post

### 7.3 요청 간 데이터 연결

게시글 생성 응답에서 게시글 ID를 추출하여
postId 환경변수에 저장하도록 구성한다.

이후 단건 조회, 수정, 삭제 요청에서 해당 ID를
공통으로 사용하도록 설정한다.

이를 통해 게시글 ID를 매번 수동으로 변경하지 않고
CRUD 테스트를 반복 실행할 수 있도록 한다.

### 7.4 Bruno 테스트 결과

| ID | 테스트 항목 | 기대 결과 | 실제 결과 |
| --- | --- | --- | --- |
| BR-01 | Create Post | 201 | 성공 |
| BR-02 | Get All Posts | 200 | 성공 |
| BR-03 | Get Post | 200 | 성공 |
| BR-04 | Update Post | 200 | 성공 |
| BR-05 | Get Updated Post | 200 | 성공 |
| BR-06 | Delete Post | 204 | 성공 |
| BR-07 | Get Deleted Post | 404 | 성공 |
| BR-08 | Create Post - Empty Title | 400 | 성공 |
| BR-09 | Create Post - Blank Title | 400 | 성공 |
| BR-10 | Create Post - Empty Content | 400 | 성공 |
| BR-11 | Create Post - Title Too Long | 400 | 성공 |
| BR-12 | Create Post - Content Too Long | 400 | 성공 |
| BR-13 | Get Post - Invalid ID | 400 | 성공 |

Bruno Collection Runner를 사용하여 전체 API 요청을 순차적으로 실행하였다. 정상 CRUD 기능, 수정 데이터 재조회, 삭제 후 조회 실패, 입력값 검증 및 예외 응답이 기대 결과와 일치함을 확인하였다.

### 7.5 자동 검증 항목

- HTTP 상태 코드 일치 여부
- 공통 응답 success 필드 검증
- 게시글 ID 일치 여부
- 게시글 제목 및 본문 일치 여부
- 예외 응답 code 필드 검증
- 삭제 후 게시글 조회 실패 여부

## 8. 인증 적용 후 점검 기록

### 8.1 최신 자동화 검증 (2026-12-30)

`gradlew.bat build --offline --no-daemon` 빌드 성공. H2와 MockMvc를 사용한 테스트 5건 모두 통과했다.

- 애플리케이션 컨텍스트 로드
- 관리자 CRUD, 최대 길이 허용, 수정 후 재조회 및 삭제 후 404
- 인증 누락 및 잘못된 비밀번호에 대한 401, 인증 헤더 및 공통 오류 응답
- 임시 일반 계정의 조회 성공과 생성·수정·삭제 시 403 공통 오류 응답
- 생성·수정 시 공백과 길이 초과 거부, 잘못된 JSON 및 ID에 대한 400

### Docker Compose 및 Bruno CLI 실환경 검증 (2026-12-30)

- 앱 이미지 빌드와 MySQL 8.4 상태 검사를 통과했다. Swagger UI가 200을 반환했고 OpenAPI 문서에서 게시글 경로 두 개와 Basic 인증 설정을 확인했다.
- 미인증 조회는 401과 UNAUTHORIZED를 반환했다. Bruno 첫 시도는 환경변수 전달 문제로 401에서 중단됐다. CLI 실행 시 인증 변수를 직접 지정해 재실행한 결과 7.4절의 요청 13건, 검증 45개가 모두 통과했다.
- 생성 응답에서 받은 ID로 수정 및 삭제했다. 실행 전후 전체 조회 결과가 일치했다. MySQL에서 직접 확인한 board.posts는 12행이며 5개 열의 타입과 제약 조건이 ERD와 일치했다.
- DataGrip 창 활성화에 실패해 해당 UI에서 조회 결과를 확인하지 못했다. 이번 실행에서는 DB 컨테이너 재생성 검증을 반복하지 않았다.

### 8.2 이전 점검 당시 기록

- 체크아웃된 자동화 테스트 코드는 `BoardApplicationTests.contextLoads` 1건이다. 이 테스트는 애플리케이션 컨텍스트 로드만 확인한다.
- 앞서 기록된 자동화 테스트 23건 및 Bruno 테스트 13건은 이 저장소의 현재 테스트 코드에서 재현할 수 없고, 인증 기능 추가 전 기록이다.
- 프로젝트 내부 `.gradle`을 Gradle 사용자 캐시로 지정한 뒤 `gradlew.bat test --no-daemon --offline`을 실행해 `BUILD SUCCESSFUL`을 확인했다. 체크아웃된 컨텍스트 로드 테스트 1건이 통과했다.
- Docker Compose 구문 검사는 통과했지만, 로컬 `.env`에 API 관리자 자격변수가 없어 경고가 발생했다. Docker 엔진 파이프 연결 권한도 없어 컨테이너 통합 검증은 수행하지 못했다.
- Bruno Collection은 Basic 인증 설정을 추가했으며, Bruno Runner가 없어 실제 API 실행은 확인하지 못했다.
- 따라서 위 미실행 항목은 성공으로 집계하지 않는다.

## 9. 테스트 결과 관리

- 실제 실행하여 기대 결과와 일치한 경우 성공으로 기록한다.
- 기대 결과와 일치하지 않으면 실패로 기록한다.
- 실행 기록을 확인할 수 없는 경우 확인 필요로 기록한다.
- 테스트용으로 생성한 게시글은 검증 후 삭제한다.
- 기존 게시글 데이터는 보존한다.
- Bruno Collection을 Git으로 관리한다.
- 비밀번호 등 민감한 정보는 저장소에 포함하지 않는다.
