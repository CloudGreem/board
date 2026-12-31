
# Board API

Spring Boot와 MySQL을 기반으로 구현한 게시판 REST API 프로젝트입니다.

## 프로젝트 목적

- REST API 설계 및 구현
- 계층형 아키텍처 적용
- 데이터베이스 연동 및 예외 처리
- Docker를 활용한 실행 환경 통합
- Bruno를 활용한 API 테스트 및 반복 검증

## 기술 스택

- Java 17
- Spring Boot
- Spring Data JPA
- MySQL 8.4
- Gradle
- Lombok
- Swagger UI
- Bruno
- DataGrip
- Docker / Docker Compose

## 주요 기능

- 게시글 생성
- 게시글 전체 조회
- 게시글 단건 조회
- 게시글 수정
- 게시글 삭제
- 입력값 검증
- 공통 응답 및 예외 처리
- HTTP Basic 인증 및 게시글 변경 권한 제어

## 시스템 아키텍처

Client → Controller → Service → Repository → MySQL

## API 명세

| Method | URL | 설명 | 성공 응답 |
| --- | --- | --- | --- |
| POST | /api/posts | 게시글 생성 | 201 Created |
| GET | /api/posts | 게시글 전체 조회 | 200 OK |
| GET | /api/posts/{id} | 게시글 단건 조회 | 200 OK |
| PUT | /api/posts/{id} | 게시글 수정 | 200 OK |
| DELETE | /api/posts/{id} | 게시글 삭제 | 204 No Content |

## 실행 방법

댓글·대댓글 및 별도 게시글 페이지 API는 [API 명세](docs/api-spec.md)를 참고하세요.
기존 DB는 새 앱 기동 전에 승인 및 백업 후 [댓글 테이블 적용 절차](docs/erd.md#5-배포-절차)를 따라야 합니다. 재시작만으로는 테이블이 생성되지 않습니다.

### 1. 환경변수 설정

.env.example 파일을 참고하여 .env 파일을 생성합니다.

`MYSQL_ROOT_PASSWORD`, `MYSQL_PASSWORD`, `API_ADMIN_USERNAME`, `API_ADMIN_PASSWORD`를 설정합니다. 마지막 두 값은 API Basic 인증에 사용됩니다. 설정값은 저장소에 올리지 마세요.

### 2. Docker Volume 확인

```bash
docker volume inspect board-mysql-data
```

볼륨이 없는 신규 환경에서는 다음 명령어로 생성합니다.

```bash
docker volume create board-mysql-data
```

### 3. Docker Compose 실행

```bash
docker compose up -d --build
```

### 4. 실행 상태 확인

```bash
docker compose ps
```

### 5. Swagger 접속

http://localhost:8080/swagger-ui/index.html

## 데이터 영속성

MySQL 데이터는 외부 Docker Volume인 board-mysql-data에 저장합니다.
컨테이너를 재생성하더라도 기존 데이터를 유지하도록 구성했습니다.

## 테스트

- 게시글 CRUD API 테스트
- 입력값 유효성 검증
- 입력값 경계값 테스트
- 존재하지 않는 게시글 조회 테스트
- 공통 예외 응답 검증
- Docker 환경 API 회귀 테스트
- 컨테이너 재생성 후 데이터 영속성 검증

## Bruno API 테스트

Bruno를 활용하여 게시판 REST API의 정상 동작과
입력값 검증 및 예외 처리 여부를 확인합니다.

API 요청을 Collection으로 관리하고,
Tests 스크립트를 통해 응답 상태 코드와 응답 데이터를
반복적으로 검증할 수 있도록 구성합니다.

### 1. Bruno 설치

공식 홈페이지에서 Bruno를 다운로드하여 설치합니다.

https://www.usebruno.com/downloads

### 2. Collection 실행

1. Docker Compose로 애플리케이션과 MySQL을 실행합니다.
2. Bruno를 실행합니다.
3. Open Collection을 선택합니다.
4. 프로젝트의 bruno 디렉터리에 저장된 Collection을 엽니다.
5. Local 환경을 선택합니다.

### 3. 환경변수 설정

| 변수명 | 값 | 설명 |
| --- | --- | --- |
| baseUrl | http://localhost:8080 | API 서버 주소 |
| postId | 초기값 없음 | 테스트 게시글 ID |
| apiAdminUsername | API_ADMIN_USERNAME과 같은 값 | API Basic 인증 계정 |
| apiAdminPassword | API_ADMIN_PASSWORD와 같은 값 | API Basic 인증 비밀번호 |

게시글 생성 응답에서 반환된 ID를 postId에 저장하여
단건 조회, 수정, 삭제 요청에 재사용합니다.

게시글 API는 Basic 인증이 필요합니다. 조회는 인증된 계정, 생성·수정·삭제는 ADMIN 권한이 필요합니다. Bruno Local 환경의 `apiAdminUsername`과 `apiAdminPassword`를 secret으로 설정하고 `.env`와 같은 값을 입력하세요.

### 4. 정상 기능 테스트 실행 순서

| 순서 | Request | Method | 기대 상태 코드 |
| --- | --- | --- | --- |
| 1 | Create Post | POST | 201 |
| 2 | Get All Posts | GET | 200 |
| 3 | Get Post | GET | 200 |
| 4 | Update Post | PUT | 200 |
| 5 | Get Updated Post | GET | 200 |
| 6 | Delete Post | DELETE | 204 |
| 7 | Get Deleted Post | GET | 404 |

게시글 생성에 실패한 경우 후속 수정 및 삭제 요청을
실행하지 않습니다.

### 5. 예외 및 경계값 테스트

| 테스트 항목 | 기대 상태 코드 |
| --- | --- |
| 빈 제목 입력 | 400 |
| 공백 제목 입력 | 400 |
| 빈 본문 입력 | 400 |
| 제목 101자 입력 | 400 |
| 본문 201자 입력 | 400 |
| 문자열 ID 입력 | 400 |
| 삭제된 게시글 조회 | 404 |

### 6. 요청 간 데이터 연결

게시글 생성 응답의 ID를 환경변수에 저장하는
Request Chaining 방식을 적용합니다.

이를 통해 게시글 ID를 매번 수동으로 입력하지 않고
CRUD 테스트를 반복할 수 있습니다.

### 7. 자동 검증 항목

- HTTP 상태 코드
- 공통 응답 success 필드
- 게시글 ID 일치 여부
- 게시글 제목 및 본문 일치 여부
- 예외 응답 code 필드
- 게시글 삭제 후 조회 실패 여부

테스트용으로 생성한 게시글은 검증 후 삭제하며,
기존 게시글 데이터는 보존합니다.

### 8. 테스트 결과

2026-12-31 격리 MySQL 8.4에서 기존 게시글 13개와 신규 시나리오 1개가 통과했습니다. Bruno 검증은 총 176개입니다. 기존 DB의 게시글 12건은 실행 전후 값이 같았습니다.

댓글 스키마가 적용된 테스트 서버로 Local의 `baseUrl`을 지정하고 Collection Runner에서 1~14번을 순서대로 실행하세요. CLI에서는 인증 변수가 설정된 환경으로 컬렉션 디렉터리에서 `bru run --env Local --bail`을 실행합니다. 14번 `Comment and Paging Scenario`는 전체 목록을 보관하고 `bru.sendRequest`로 댓글·대댓글, 두 페이지 API와 인증을 검증한 뒤 생성한 게시글을 정리하고 목록을 비교합니다. 실행 중 다른 쓰기 작업을 피하세요.

일반 계정이 있으면 `apiReaderUsername`과 `apiReaderPassword`를 환경 secret으로 함께 지정하세요. 두 값이 있어야 조회 성공과 댓글 등록·수정·삭제의 403 검증이 실행됩니다.

### 9. DataGrip에서 샘플 게시글 확인

DataGrip에서 MySQL 데이터 소스를 추가하고 호스트 `127.0.0.1`, 포트 `3306`, 데이터베이스 `board`, 사용자 `board_user`, 비밀번호는 로컬 `.env`의 `MYSQL_PASSWORD` 값으로 연결합니다. Swagger UI에서 Authorize를 선택하고 관리자 계정으로 인증한 뒤 POST /api/posts로 샘플 글을 작성합니다. 아래 결과에서 생성 응답의 ID와 제목을 대조합니다.

```sql
SELECT id, title, created_at, updated_at
FROM board.posts
ORDER BY id DESC
LIMIT 10;
```

상세 테스트 결과 및 검증 현황은 다음 문서를 참고합니다.

- [테스트 결과 보고서](docs/test-results.md)
## 프로젝트 문서

| 문서 | 설명 |
| --- | --- |
| [기능 요구사항](docs/requirements.md) | 기능 및 입력값 검증 요구사항 |
| [ERD](docs/erd.md) | 데이터베이스 설계 및 테이블 구조 |
| [아키텍처](docs/architecture.md) | 계층형 구조 및 패키지별 역할 |
| [API 명세](docs/api-spec.md) | REST API 요청 및 응답 명세 |
| [테스트 결과](docs/test-results.md) | API 및 Docker 환경 검증 결과 |
| [진행 기록](docs/progress.md) | 점검 단계별 변경 및 검증 현황 |
| [AGENTS.md](AGENTS.md) | AI 에이전트 작업 지침 |

## 종료 방법

```bash
docker compose stop
```

## 보안

- 데이터베이스 비밀번호는 환경변수로 관리합니다.
- .env 파일은 Git 저장소에 포함하지 않습니다.
- Bruno Collection에 비밀번호 및 민감한 정보를 저장하지 않습니다.
- Docker 빌드 시 불필요한 파일과 민감한 정보가 포함되지 않도록 관리합니다.
- 게시글 API는 HTTP Basic 인증을 사용하며 비밀번호는 BCrypt로 검증합니다.
- SQL 실행문을 애플리케이션 로그에 출력하지 않습니다.
