
# 게시판 테스트 결과 보고서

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

## 8. 테스트 결과 요약

### 기존 테스트

- 전체: 23건
- 성공: 23건
- 확인 필요: 0건

### Bruno 테스트

- 전체: 13건
- 성공: 13건
- 실패: 0건
- 성공률: 100%

## 9. 테스트 결과 관리

- 실제 실행하여 기대 결과와 일치한 경우 성공으로 기록한다.
- 기대 결과와 일치하지 않으면 실패로 기록한다.
- 실행 기록을 확인할 수 없는 경우 확인 필요로 기록한다.
- 테스트용으로 생성한 게시글은 검증 후 삭제한다.
- 기존 게시글 데이터는 보존한다.
- Bruno Collection을 Git으로 관리한다.
- 비밀번호 등 민감한 정보는 저장소에 포함하지 않는다.
