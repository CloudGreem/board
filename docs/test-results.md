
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

## 2026-12-31 댓글 및 페이지 검증

- Windows PowerShell, Java 17, H2 test 프로필, MockMvc에서 `.\gradlew.bat build --offline --no-daemon` 성공. 9건 통과, 실패·오류·건너뜀 0건. 기존 CRUD, 신규 인증·인가, 부모 제한과 삭제 표시, 입력 경계, 삭제 후 강제 예외 롤백을 검증했다.
- 게시글 및 최상위 댓글 각각 동일 시각 21건으로 10·10·1·0건과 ID 순서, 메타데이터, 전체 목록 21건을 확인했다. StatementInspector에서 DB 범위 제한과 페이지당 SQL 4회 이하를 확인했다.
- Docker MySQL 8.4 임시 저장소에서 신규 init 실행 및 별도 posts 스키마에 migration SQL을 적용했다. 샘플 게시글의 모든 값이 일치했고 두 댓글 SQL의 SHA256도 일치했다. 루트 정렬 LIMIT 쿼리 EXPLAIN은 ix_thread를 사용했다. 게시글 삭제 직후 댓글 0건, ROLLBACK 후 2건이었다.
- 동일 DDL로 업그레이드한 격리 DB에서 bootJar validate 기동 후 HTTP로 게시글·댓글·답글 생성, 답글 수정, 부모 삭제, 목록 마스킹, 게시글 삭제, 게시글 페이지를 확인했다. 기존 샘플 1건과 댓글 2건이 남았다. 별도 신규 익명 볼륨의 MySQL 컨테이너를 재생성해 샘플 게시글과 댓글 유지를 확인하고 테스트 자원을 정리했다.
- docker compose config --quiet 종료 코드 0. 기존 board DB 및 외부 볼륨에는 적용하지 않았다. Bruno CLI를 찾지 못해 컬렉션 실행은 0건이다.

## 2026-12-31 Bruno 댓글·페이징 통합 검증

- Windows PowerShell, Java 17에서 `.\gradlew.bat build --offline --rerun-tasks --no-daemon` 성공. H2·MockMvc 9건 성공, 실패·오류·건너뜀 0건. 일반 계정의 변경 거부(403) 포함.
- 기존 MySQL은 읽기 전용으로 조회했다. 별도 MySQL 8.4 컨테이너의 tmpfs에 db/init을 적용하고 생성 시각이 같은 샘플 게시글 12건을 넣었다. 새 bootJar를 127.0.0.1:18789에서 실행했다. 임시 컬렉션 복사본의 Check 환경에서 서버 주소와 프로세스 인증 변수를 연결하고 Bruno CLI 4.4.0으로 `bru run --env Check --bail`을 실행했다.
- 기존 13개 단독 회귀 45/45 통과. 최종 전체 실행은 Runner 요청 14/14, 검증 176/176 통과, 실패 0건. 14번 내부 HTTP 호출 106건은 Runner 요청 수와 별도다. 기존 45개 검증은 총계에 포함된다.
- 두 게시글에서 댓글·답글 CRUD와 1·500·501자, 필수값, 부모 제한, 소속, 삭제 마스킹, 마지막 답글 삭제, 게시글 삭제 후 404와 다른 글 보존을 확인했다. 게시글 14건과 최상위 댓글 11건으로 정렬, 기본값, 크기 1·100, 잘못된 입력, 범위 초과 및 집계를 검증했다. 인증 누락·실패 401 통과. 일반 계정이 없어 Bruno의 선택적 403 검증은 미실행했다.
- 최종 목록 비교 통과. SQL로 격리 DB 게시글 12건, 댓글·대댓글 합계 0건 확인 후 임시 서버와 컨테이너를 종료했다. 기존 board.posts 12건의 ID·제목·본문·생성 및 수정 시각을 실행 전후 비교해 일치를 확인했다.

## 2026-12-31 Docker Compose 기동 검증

- Windows PowerShell, Compose v5.8.1, MySQL 8.4. 중첩 저장소에서 docker volume inspect와 docker ps -a --filter volume=board-mysql-data로 기존 board-mysql은 종료 상태이고 board-mysql-1만 볼륨을 사용 중임을 확인했다.
- docker inspect에서 처음에는 paused 및 unhealthy, 최근 검사 5회 모두 1045 (using password: NO)였다. 일시 정지 해제 후 빈 환경값으로 실패를 재현했다. 상위 로컬 설정으로 기존 계정의 SELECT 1이 성공했고 comments가 존재했다.
- 하위 로컬 설정 복구 후 docker compose config --quiet 및 docker compose up -d --no-build --wait --wait-timeout 120 종료 코드 0. Compose의 이중 달러 표기가 컨테이너에서 단일 달러 변수 참조로 전달됐다. MySQL 검사 종료 코드 0, healthy 이후 app 시작을 확인했다.
- localhost:8080에서 Invoke-WebRequest로 /swagger-ui/index.html, /v3/api-docs, 인증된 /api/posts, /api/posts/page, /api/posts/16/comments?page=0&size=10 모두 HTTP 200. 게시글 총 12건, 댓글 총 0건. 재기동 전후 두 테이블 전체 열을 ID 순으로 비교한 SHA-256 일치.

## 2026-12-31 개별 댓글·페이징 요청 추가 — 실행 대기

| 항목 | 요청 수 | 실제 실행 | 결과 |
| --- | ---: | ---: | --- |
| Comment API 개별 요청 | 24 | 0 | 미검증 |

정상 댓글·대댓글 생성, 댓글 목록·단건 조회·수정·논리 삭제, 삭제 부모 마스킹, 두 페이징 API, 잘못된 부모·페이지·빈 댓글 검증, 테스트용 게시글 정리 및 원본 목록 비교를 구성했다. 기존 통합 Scenario의 검증 범위와 과거 실행 수치는 변경하지 않는다. 신규 요청의 검증은 Local 환경에서 순차 실행한 결과만 기록한다. DB 연쇄 삭제의 실제 레코드 제거 여부는 MySQL 또는 DataGrip SQL로 별도 검증한다.

정적 검사: YAML 24개 요청 및 폴더 메타데이터 파싱, JSON Body 템플릿 파싱, JavaScript 스크립트 53개 구문 검사 통과. 모의 요청 객체로 미확정 상태 23건과 삭제 소유권 검사 4건을 확인했다. 이는 실제 Bruno/HTTP/DB 실행 결과가 아니다.

## 2026-12-31 Bruno 통합 API 테스트

### 테스트 환경
- Spring Boot
- MySQL 8.4
- Docker Compose
- Bruno Collection Runner
- HTTP Basic Authentication

### 테스트 결과

| 테스트 구분 | 요청 수 | 성공 | 실패 |
|---|---:|---:|---:|
| 기존 게시글 API | 13 | 13 | 0 |
| 댓글 및 페이징 통합 Scenario | 1 | 1 | 0 |
| 신규 댓글 및 페이징 개별 API | 24 | 24 | 0 |
| 합계 | 38 | 38 | 0 |

### 검증 범위
- 게시글 CRUD
- 댓글 CRUD
- 대댓글 등록 및 조회
- 댓글 논리적 삭제
- 삭제된 댓글의 대댓글 유지
- 게시글 삭제 시 댓글 연쇄 삭제
- 게시글 및 댓글 페이징
- 입력값 검증 및 예외 처리
- 테스트 데이터 ID 자동 관리 및 정리

### 오류 해결
- Bruno 환경변수 미적용에 따른 URL 오류 해결
- HTTP Basic Auth 인증 정보 불일치 해결
- Docker와 Bruno의 관리자 인증 정보 연동

### 최종 결과
전체 38개 API 테스트 요청 통과. 실패 및 건너뛴 요청 없음.

## 3단계-1 회원 관리 (검증 대기)

- 신규 MemberApplicationTests 4개 작성. 기존 BoardApplicationTests 9개와 Bruno 38개 요청의 소스는 변경하지 않았다.
- Gradle Wrapper 다운로드 실패(Network is unreachable)로 컴파일/JUnit 실행 불가. Docker·MySQL 도구 부재로 실제 환경 검증도 미실행. 기존 38/38 및 176개 검증 기록과 이번 작업을 구분한다.
- 실제 테스트 DB 및 기존 데이터에는 접근하지 않았다. [회원 단계 검증 계획](member-phase.md)의 절차를 수행한 후 결과를 기록한다.
- 정적 검사: JDK 21 JavacTask.parse(-source 17)로 Java 35개 파일 구문 분석 오류 0건(타입 검사, Lombok 처리 및 의존성 컴파일은 미실행), git diff --cached --check 통과, 신규 init/migration SQL 파일 동일. 실행 테스트 성공을 의미하지 않는다.


## 3단계-2 v2 작성자·다단계 댓글·좋아요 (실행 대기)

- 기존 JUnit 9개, 회원 4개, 신규 v2 5개(총 18개 예정) 및 기존 Bruno 38개, 신규 독립 Scenario 1개 작성/유지.
- 이번 환경에서는 Gradle Wrapper 배포본 다운로드 오류로 컴파일 및 테스트가 실행되지 않았다. Java 53개 문법 파싱, 신규 YAML 3개·JS 구문 검사 및 격리 Compose YAML 구조 검사, SQL 파일 동일 비교/공백 검사만 수행했다.
- 실제 MySQL 8.4 설치/이관·경합·롤백·FK·Swagger/Bruno Runner 모두 미검증. 실제 board DB에 접근하지 않았다. [검증 절차](v2-verification.md) 실행 후 성공·실패·미실행 상태를 기록한다.
