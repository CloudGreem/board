# Board API

> 기능 브랜치 작업 중 — 회원 관리 API 초안이 추가되었다. 아직 빌드·MySQL 검증 대기 중이며 기존 DB에 적용하지 않았다. 이 브랜치의 애플리케이션은 members 테이블을 요구한다. 기존 board 볼륨에 그대로 기동하지 말고 [회원 단계 검증 계획](docs/member-phase.md)을 먼저 확인한다.


Spring Boot와 MySQL을 기반으로 구현한 게시판 REST API 프로젝트입니다.
게시글 및 댓글 CRUD, 1단계 대댓글, 페이징, 인증·인가, 입력값 검증을 제공하며 Docker Compose로 일관된 실행 환경을 구성합니다.

## 1. 주요 기능

| 구분 | 구현 내용 |
| --- | --- |
| 게시글 | 등록, 전체 조회, 단건 조회, 수정, 삭제 |
| 댓글·대댓글 | 등록, 목록 조회, 단건 조회, 수정, 논리 삭제, 1단계 대댓글 |
| 페이징 | 게시글 및 댓글의 DB 기반 페이지 조회 |
| 데이터 무결성 | 게시글 삭제 시 소속 댓글·대댓글 연쇄 삭제 |
| 인증·인가 | HTTP Basic 인증, ADMIN 역할 기반 쓰기 권한 제어 |
| 공통 처리 | 입력값 검증, 공통 응답, 전역 예외 처리 |
| 개발 환경 | Swagger UI, Bruno, DataGrip, Docker Compose |

### 기능 정책

- 게시글 제목은 최대 100자, 본문은 최대 200자, 댓글·대댓글은 최대 500자다. 빈 문자열, NULL 및 공백만으로 구성된 입력은 허용하지 않는다.
- 댓글과 대댓글은 개별 삭제 시 DB 레코드를 유지하는 논리 삭제(Soft Delete)를 적용한다.
- 대댓글은 일반 댓글에만 등록할 수 있으며, 다른 게시글의 댓글이나 삭제된 댓글을 부모로 지정할 수 없다.
- 삭제된 부모에 활성 대댓글이 남아 있으면 본문을 `null`로 표시하고 대댓글을 유지한다. 삭제된 댓글의 단건 조회·수정·반복 삭제는 404를 반환한다.
- 게시글은 물리 삭제하며, 소속 댓글과 대댓글도 FK의 `ON DELETE CASCADE`로 함께 물리 삭제한다.
- 기존 게시글 전체 조회 API의 계약을 유지하고 별도의 페이징 API를 제공한다.
- 좋아요는 사용자 식별 기능 도입 이후 구현할 예정이며, 현재 범위에는 포함하지 않는다.

상세 인수 조건은 [기능 요구사항](docs/requirements.md)을 참고한다.

## 2. 기술 스택

| 구분 | 기술 |
| --- | --- |
| Language / Build | Java 17, Gradle Wrapper |
| Framework | Spring Boot 4.2.1, Spring MVC, Spring Security, Jakarta Validation |
| Persistence | Spring Data JPA, Hibernate, MySQL 8.4 |
| Library | Lombok |
| API 문서 및 검증 | springdoc OpenAPI / Swagger UI, Bruno |
| 자동화 테스트 | JUnit, MockMvc, H2 |
| DB 관리 | DataGrip |
| 실행 환경 | Docker, Docker Compose |

## 3. 아키텍처 및 저장소 구조

계층형 아키텍처(Layered Architecture)를 적용해 HTTP 처리, 비즈니스 로직, 데이터 접근의 책임을 분리한다.

```mermaid
flowchart LR
    Client --> Security[Spring Security]
    Security --> Controller
    Controller --> Service
    Service --> Repository
    Repository --> MySQL[(MySQL)]
    Controller -. 예외 처리 .-> Handler[GlobalExceptionHandler]
```

```text
board/
├── src/
│   ├── main/
│   │   ├── java/com/example/board/
│   │   │   ├── config/       # 인증·인가 및 Swagger 설정
│   │   │   ├── controller/   # HTTP 요청·응답 및 입력 검증
│   │   │   ├── domain/       # Post, Comment 엔티티
│   │   │   ├── dto/          # 요청·응답 및 페이지 모델
│   │   │   ├── exception/    # 공통 예외 처리
│   │   │   ├── repository/   # JPA 데이터 접근
│   │   │   └── service/      # 비즈니스 로직 및 트랜잭션
│   │   └── resources/        # 애플리케이션 설정
│   └── test/                 # 자동화 테스트
├── db/
│   ├── init/                 # 신규 DB 스키마 초기화
│   ├── migration/            # 기존 DB 스키마 변경
│   └── AGENTS.md
├── bruno/
│   ├── Board API/            # API 테스트 컬렉션
│   └── AGENTS.md
├── docs/                     # 요구사항·ERD·API 명세·검증 기록
├── Dockerfile
├── compose.yaml
├── .env.example
├── build.gradle
├── AGENTS.md
└── README.md
```

- Controller는 Service를 호출하고 Service는 Repository를 통해 DB에 접근한다.
- Entity를 API 응답에 직접 노출하지 않고 DTO로 변환한다.
- Spring의 생성자 기반 의존성 주입(DI)과 트랜잭션을 활용한다.
- Lombok의 `@Getter`, `@RequiredArgsConstructor` 등을 사용해 반복적인 Getter·생성자 코드를 줄이고 핵심 로직의 가독성을 높인다. Gradle Annotation Processor로 컴파일 시 코드를 생성한다.

## 4. 데이터베이스 설계

```mermaid
erDiagram
    POSTS ||--o{ COMMENTS : contains
    COMMENTS o|--o{ COMMENTS : replies
    POSTS {
        bigint id PK
        varchar title
        varchar content
        datetime created_at
        datetime updated_at
    }
    COMMENTS {
        bigint id PK
        bigint post_id FK
        bigint parent_id FK
        varchar content
        bit deleted
        datetime created_at
        datetime updated_at
    }
```

- `posts`와 `comments`는 1:N 관계이며, `comments.parent_id` 자기 참조 FK로 대댓글을 표현한다. 일반 댓글의 `parent_id`는 NULL이다.
- 댓글 조회 인덱스와 안정적인 정렬 기준을 적용한다. 페이징은 DB에서 수행한다.
- Hibernate의 `ddl-auto: validate`로 Entity와 실제 DB 스키마의 일치 여부를 검사한다.
- MySQL 데이터는 외부 Docker Volume `board-mysql-data`에 저장되어 컨테이너 재생성 후에도 유지된다.

상세 컬럼, 제약 조건, 인덱스 및 마이그레이션은 [ERD](docs/erd.md)를 참고한다.

## 5. REST API

Base URL: `http://localhost:8080`

| Method | Endpoint | 설명 | 성공 상태 |
| --- | --- | --- | --- |
| POST | `/api/posts` | 게시글 등록 | 201 |
| GET | `/api/posts` | 기존 게시글 전체 조회 | 200 |
| GET | `/api/posts/page` | 게시글 페이징 조회 | 200 |
| GET | `/api/posts/{id}` | 게시글 단건 조회 | 200 |
| PUT | `/api/posts/{id}` | 게시글 수정 | 200 |
| DELETE | `/api/posts/{id}` | 게시글 삭제 | 204 |
| POST | `/api/posts/{postId}/comments` | 댓글·대댓글 등록 | 201 |
| GET | `/api/posts/{postId}/comments` | 댓글 페이징 조회 | 200 |
| GET | `/api/posts/{postId}/comments/{id}` | 댓글·대댓글 단건 조회 | 200 |
| PUT | `/api/posts/{postId}/comments/{id}` | 댓글·대댓글 수정 | 200 |
| DELETE | `/api/posts/{postId}/comments/{id}` | 댓글·대댓글 논리 삭제 | 204 |

리소스 중심 URI와 HTTP 메서드를 사용한다. 생성 성공 시 201 Created와 Location 헤더를 반환하며, 삭제 성공 시 204 No Content로 응답 본문을 반환하지 않는다.

모든 게시글·댓글 API는 HTTP Basic 인증이 필요하다. 조회는 인증된 계정, 등록·수정·삭제는 ADMIN 역할만 허용한다.

### 페이징

| 파라미터 | 기본값 | 허용 범위 |
| --- | --- | --- |
| `page` | 0 | 0 이상의 정수 |
| `size` | 10 | 1~100 |

- 게시글: 생성 시각 내림차순, 동일 시각이면 ID 내림차순.
- 댓글·대댓글: 생성 시각 오름차순, 동일 시각이면 ID 오름차순.
- 댓글 페이지는 활성 일반 댓글과 활성 대댓글이 남은 삭제 부모를 집계하며, 각 부모에 `replies` 배열을 포함한다.
- 유효한 페이지 번호가 범위를 초과하면 200과 빈 목록을 반환한다.

호출 예시: `GET /api/posts/page?page=0&size=10`, `GET /api/posts/1/comments?page=0&size=10` (1은 실제 게시글 ID로 변경).

페이지 응답의 `data`에는 `items`, `page`, `size`, `totalElements`, `totalPages`, `hasPrevious`, `hasNext`가 포함된다.

### 공통 응답 및 예외 처리

본문이 있는 성공 응답은 `success: true`, `data`를 반환한다. 실패 응답은 `success: false`, `code`, `message`, `errors`를 포함한다. 전역 예외 처리와 보안 필터에서 공통 오류 형식을 유지한다.

| HTTP 상태 | 처리 상황 |
| --- | --- |
| 400 | 입력값 검증 실패, 잘못된 JSON·파라미터, 허용되지 않는 부모 댓글 |
| 401 | 인증 누락 또는 실패 |
| 403 | 권한 부족 |
| 404 | 존재하지 않는 게시글, 없거나 삭제된 댓글 또는 경로 소속 불일치 |
| 500 | 서버 내부 오류 |

세부 요청·응답 구조와 오류 코드는 [API 명세](docs/api-spec.md)를 참고한다.

## 6. 실행 방법

### 6.1 사전 준비

Docker 및 Docker Compose가 필요하다. 로컬 Gradle 빌드·테스트에는 Java 17이 필요하다.

신규 환경에서는 저장소를 복제한다. 기존 프로젝트가 있다면 해당 디렉터리에서 실행한다.

```powershell
git clone https://github.com/CloudGreem/board.git
cd board
if (!(Test-Path .env)) { Copy-Item .env.example .env }
```

기존 `.env`는 덮어쓰지 않는다.

### 6.2 환경변수 설정

프로젝트 루트의 `.env`에 다음 값을 설정한다.

| 변수명 | 용도 |
| --- | --- |
| MYSQL_ROOT_PASSWORD | MySQL root 비밀번호 |
| MYSQL_PASSWORD | MySQL board_user 비밀번호 |
| API_ADMIN_USERNAME | API 관리자 계정 |
| API_ADMIN_PASSWORD | API 관리자 비밀번호 |

기존 DB를 사용하는 경우 실제 DB 계정의 비밀번호와 일치해야 한다. `.env`는 Git에 포함하지 않는다.

### 6.3 데이터베이스 준비

```powershell
docker volume inspect board-mysql-data
```

볼륨이 없는 **신규 설치**에만 다음 명령으로 생성한다.

```powershell
docker volume create board-mysql-data
```

신규 DB는 `db/init/01-schema.sql`, `02-comments.sql`을 순서대로 실행해 초기화한다.

> **기존 DB 사용 시:** 초기화 SQL은 기존 볼륨에 자동 재적용되지 않는다. 댓글 테이블이 없다면 앱을 새 버전으로 기동하기 전에 데이터 백업·복원 검증 및 승인 후 [댓글 스키마 마이그레이션 절차](docs/erd.md#5-배포-절차)를 따른다. 이미 적용된 테이블은 구조만 확인한다. 기존 볼륨을 삭제하거나 새로 만들지 않는다.

### 6.4 Docker Compose 기동

Docker 엔진이 실행 중인 상태에서 다음 명령을 실행한다.

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

MySQL이 healthy 상태이고 app이 실행 중인지 확인한다. 정상 기동하지 않으면 로그를 확인한다.

```powershell
docker compose ps -a
docker compose logs --tail 100 app
docker compose logs --tail 100 mysql
```

| 서비스 | 접속 주소 |
| --- | --- |
| Swagger UI | [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) |
| OpenAPI JSON | [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs) |
| MySQL (호스트) | 127.0.0.1:3306 |
| MySQL (Compose 내부) | mysql:3306 |

### 6.5 Swagger로 API 호출

Swagger UI의 **Authorize**에서 `.env`에 설정한 API 관리자 계정으로 인증한다.

`POST /api/posts`로 샘플 게시글을 등록한다.

```json
{
  "title": "게시판 API 테스트",
  "content": "Spring Boot 게시판 샘플입니다."
}
```

생성 응답의 `data.id`로 단건 조회를 수행하고, 해당 ID를 postId로 사용하여 `POST /api/posts/{postId}/comments`로 일반 댓글을 등록한다.

```json
{
  "content": "댓글 등록 테스트"
}
```

대댓글 등록 시에는 `content`와 실제 일반 댓글의 `parentId`를 함께 전달한다. 댓글 목록과 게시글 페이지 API를 호출하여 등록 결과를 확인한다.

### 6.6 종료

```powershell
docker compose stop
```

외부 데이터 볼륨은 유지한다.

## 7. 테스트

### 7.1 Gradle 자동화 테스트

Windows PowerShell에서 실행한다.

```powershell
.\gradlew.bat build --no-daemon
```

테스트만 다시 실행하려면:

```powershell
.\gradlew.bat test --rerun-tasks --no-daemon
```

JUnit·MockMvc 테스트는 H2 테스트 환경에서 정상·예외·경계값, 인증·인가, 페이징, 롤백 및 기존 기능 회귀를 검증한다.

### 7.2 Bruno API 테스트

1. [Bruno](https://www.usebruno.com/downloads)를 설치하고, 댓글 스키마가 적용된 테스트 서버를 실행한다.
2. Open Collection에서 `bruno/Board API`를 열고 **Local** 환경을 선택한다.
3. 다음 변수를 설정한다.

| 변수명 | 설정값 |
| --- | --- |
| `baseUrl` | `http://localhost:8080` 또는 격리 테스트 서버 주소 |
| `postId` | 초기값 없이 생성 응답에서 동적으로 저장 |
| `apiAdminUsername` | `.env`의 API_ADMIN_USERNAME과 동일 |
| `apiAdminPassword` | `.env`의 API_ADMIN_PASSWORD와 동일 |

관리자 인증 변수는 로컬 secret으로 관리한다. 일반 계정으로 권한을 검증하는 별도 환경이 있다면 `apiReaderUsername`, `apiReaderPassword`도 secret으로 설정한다. 기본 앱에는 관리자 계정 한 개만 등록된다.

**기존 회귀·통합 테스트:** Runner에서 기존 1~14번 요청을 순서대로 선택해 실행한다. 새 Comment API 폴더는 별도로 실행할 수 있다. 생성에 실패하면 후속 변경·삭제 요청을 중단한다.

| 범위 | 검증 내용 |
| --- | --- |
| 1~7 | 게시글 CRUD, 수정 후 재조회, 삭제 후 404 |
| 8~13 | 공백·빈 값, 길이 초과, 잘못된 ID |
| 14 — Comment and Paging Scenario | 댓글·대댓글 CRUD, 부모 제약, 논리 삭제, 연쇄 삭제, 페이징, 인증, 테스트 데이터 정리 |

Bruno CLI가 설치되어 환경 secret이 CLI에도 전달되는 경우, 아래 명령은 전체 컬렉션(신규 폴더 포함)을 실행한다. 실패 시 중단한다.

```powershell
cd "bruno/Board API"
bru run --env Local --bail
```

Request Chaining으로 생성 응답의 ID를 전달하고, 테스트 전용 데이터만 수정·삭제한다. 기존 데이터 보존 확인을 위해 격리된 테스트 서버를 권장하며 실행 중 다른 쓰기 작업은 피한다.

### 개별 댓글·페이징 요청 (Comment API)

기존 게시글 요청 13개와 `Comment and Paging Scenario`(14번)는 그대로 유지한다.
추가된 `Comment API` 폴더에는 독립적으로 열어볼 수 있는 24개 요청이 있으며, 전체 컬렉션은 총 38개 Runner 요청으로 구성된다.

1. Bruno에서 `bruno/Board API`를 열고 Local 환경을 선택한다.
2. `Comment API` 폴더만 Runner에서 선택해 seq 1~24 순서로 실행한다. 또는 01부터 개별 Send로 실행한다. 병렬 실행하지 않으며 실패 시 중단한다.
3. 첫 요청은 기존 게시글 목록을 저장하고 고유한 제목의 테스트 게시글을 등록한다. 이후 생성 응답에서 받은 ID를 런타임 변수로 자동 전달한다.
4. 마지막 두 요청은 이번 실행에서 생성한 게시글만 삭제하고 삭제 후 404 및 기존 게시글 전체 값 일치를 확인한다.

생성 또는 검증 실패 시 다음 쓰기 요청을 진행하지 않는다. 같은 세션에서 테스트 게시글 ID와 고유 제목이 확인되면 23번 Delete Test Post와 24번 Get Comments Of Deleted Post를 순서대로 실행해 정리할 수 있다. 응답 유실이나 앱 재시작으로 소유권을 확인할 수 없다면 로그의 테스트 제목 및 실제 조회 결과를 대조하고 직접 생성한 데이터인지 확인한 뒤 정리한다. 불확실한 데이터는 삭제하지 않는다. 런타임 변수를 수동으로 입력하거나 기존 게시글 ID를 대입하지 않는다.

통합 Scenario는 500자 경계값, 다른 게시글의 부모 지정, 대댓글 수정·삭제, 페이지 경계, 인증 및 선택적 403 등 더 넓은 검증을 제공하므로 유지하여 별도로 실행한다. 신규 24개 요청의 실제 실행 결과는 아직 미검증이며 아래 176개는 이전 실행 기록이다.

### 7.3 검증 결과

2026-12-31 [테스트 결과 보고서](docs/test-results.md)에 기록된 검증 결과다.

| 검증 항목 | 통과 | 실패 |
| --- | ---: | ---: |
| Gradle 빌드 | 1 | 0 |
| JUnit·MockMvc | 9 | 0 |
| Bruno Runner 요청 (초기 검증) | 14 | 0 |
| Bruno 자동 검증 (초기 검증) | 176 | 0 |
| Bruno Runner 요청 (최종 검증) | 38 | 0 |

초기 Bruno 자동 검증 176개에는 기존 게시글 회귀 검증 45개와 신규 통합 시나리오 검증 131개가 포함된다. 요청 수와 자동 검증 항목 수는 별도 지표다.

#### 최종 Bruno 테스트 구성

| 테스트 구분 | 요청 수 | 통과 | 실패 |
| --- | ---: | ---: | ---: |
| 기존 게시글 API | 13 | 13 | 0 |
| 댓글 및 페이징 통합 Scenario | 1 | 1 | 0 |
| 댓글 및 페이징 개별 API | 24 | 24 | 0 |
| **합계** | **38** | **38** | **0** |

#### 주요 검증 내용

- 게시글 및 댓글 CRUD
- 1단계 대댓글 등록 및 조회
- 댓글 논리적 삭제 및 기존 대댓글 유지
- 게시글 삭제 시 댓글 FK 연쇄 삭제
- 게시글 및 댓글 페이징
- 입력값 검증 및 예외 처리
- HTTP Basic Auth 인증
- 테스트 데이터 ID 자동 관리 및 정리

#### 실행 환경 및 데이터 보존

- 격리 MySQL 8.4에서 신규 스키마, 기존 DB 마이그레이션, FK 연쇄 삭제 및 데이터 영속성을 검증했다.
- 초기 검증에서 테스트용 데이터 정리 및 기존 게시글 12건의 모든 필드가 실행 전후 동일함을 확인했다.
- Docker Compose 실행 오류 및 Bruno 환경변수·인증 오류를 해결했다.
- 로컬 Docker Compose 환경에서 최종 Bruno Collection Runner 요청 38개가 모두 통과했다.
- 일반 계정의 403 권한 검증은 MockMvc에서 통과했다. Bruno에서는 일반 계정이 제공되지 않아 해당 선택 검증을 실행하지 않았다.

## 8. DataGrip 데이터 확인

MySQL 데이터 소스를 다음 정보로 연결한다.

| 항목 | 값 |
| --- | --- |
| Host | 127.0.0.1 |
| Port | 3306 |
| Database | board |
| User | board_user |
| Password | 로컬 `.env`의 MYSQL_PASSWORD |

Swagger에서 등록한 샘플 게시글과 댓글을 아래 SQL로 조회하고 API 응답의 ID·내용과 대조한다.

```sql
SELECT id, title, content, created_at, updated_at
FROM board.posts
ORDER BY id DESC
LIMIT 10;

SELECT id, post_id, parent_id, content, deleted, created_at, updated_at
FROM board.comments
ORDER BY id DESC
LIMIT 20;
```

최종 통합 검증의 DB 데이터 보존 확인은 MySQL CLI에서 수행했다.

## 9. 보안 및 향후 개선

- HTTP Basic 인증 및 BCrypt 비밀번호 해시, 세션을 사용하지 않는 인증 정책을 적용한다.
- DB 비밀번호와 API 관리자 자격 증명은 환경변수 및 로컬 secret으로 관리한다.
- 민감정보를 소스코드, Git, Docker 이미지 빌드 컨텍스트에 포함하지 않는다.
- SQL 실행문 출력은 비활성화하며 서버 내부 오류 상세를 응답에 노출하지 않는다.
- 현재 로컬 학습용 API이며 실제 외부 서비스로 배포할 경우 HTTPS와 사용자별 인증·권한 정책을 추가해야 한다.
- 회원가입, 사용자별 계정 관리, 좋아요, 검색, 첨부파일, 프론트엔드는 현재 구현 범위에 포함되지 않는다.

## 10. 프로젝트 문서

| 문서 | 내용 |
| --- | --- |
| [기능 요구사항](docs/requirements.md) | 기능 정책과 인수 조건 |
| [ERD](docs/erd.md) | 테이블 관계, 스키마, 마이그레이션 |
| [아키텍처](docs/architecture.md) | 계층형 구조, Lombok, 데이터 처리 방식 |
| [API 명세](docs/api-spec.md) | API 계약, 요청·응답, 오류 코드 |
| [테스트 결과](docs/test-results.md) | 환경별 실제 검증 기록 및 유보 사항 |
| [진행 기록](docs/progress.md) | 요구사항 결정과 변경 이력 |
| [AGENTS.md](AGENTS.md) | 저장소 공통 개발 지침 |
| [DB 지침](db/AGENTS.md) | 스키마 및 데이터 보호 규칙 |
| [Bruno 지침](bruno/AGENTS.md) | API 테스트 및 인증 정보 관리 |
