# 진행 기록

## 2026-12-30 전체 점검

### 완료한 작업

- 저장소 지침, 기존 변경 상태, 계층 구조, API 설정, Docker 구성, DB 스키마, 문서와 Bruno Collection을 점검했다.
- HTTP Basic 인증이 최신 코드와 문서·Swagger·Bruno에서 일치하도록 반영했다.
- README에 API 관리자 환경변수와 Bruno 인증 설정 방법을 추가했다.
- SQL 로그를 끄고, 현재 저장소에서 재현할 수 없는 과거 테스트 수치를 현재 결과와 구분했다.
- 기존 사용자 변경인 `Post.java`의 공백 변경은 유지했다.

### 변경된 파일

- `README.md`
- `bruno/Board API/environments/Local.yml`
- `bruno/Board API/opencollection.yml`
- `docs/api-spec.md`
- `docs/architecture.md`
- `docs/progress.md`
- `docs/requirements.md`
- `docs/test-results.md`
- `src/main/java/com/example/board/config/SwaggerConfig.java`
- `src/main/resources/application.yaml`

### 테스트 결과

- `gradlew test --no-daemon --offline`: 성공, 현재 자동화 테스트 1건 통과.
- `docker compose config --quiet`: 성공.
- `git diff --check`: 성공.
- Docker 엔진 접근 권한과 Bruno CLI가 없어 실제 컨테이너/API 회귀 검증은 수행하지 못했다.
- 현재 로컬 `.env`에 `API_ADMIN_USERNAME`, `API_ADMIN_PASSWORD`가 없어 Compose 설정 검사에서 두 변수 누락 경고가 발생했다.

### 미해결 문제 및 다음 작업

- Docker 사용이 가능한 환경에서 인증을 포함한 API·Bruno 회귀 테스트를 실행하고 결과를 갱신한다.
- 로컬 `.env`에 API 관리자 계정/비밀번호를 사용자가 정해 설정하고 Bruno Local secret 변수에도 같은 값을 입력한다.

## 2026-12-30 인증 오류 및 회귀 테스트 보완

- 완료한 작업 및 변경 파일 — SecurityConfig.java에 401·403 공통 JSON 처리를 적용하고 BoardApplicationTests.java에서 H2와 MockMvc로 검증했다. docs/requirements.md, docs/api-spec.md, docs/test-results.md, docs/progress.md에 권한 범위와 검증 내용을 기록했다.
- 테스트 결과 — 오프라인 Gradle 빌드 성공, 테스트 5건 통과. 일반 계정은 테스트에서만 생성하고 제거했다.
- 미해결 문제 및 다음 작업 — 실제 Docker MySQL 환경에서 인증을 적용한 Bruno 요청과 데이터 유지 여부를 확인한다.

## 2026-12-30 실환경 검증

- Docker Compose 기동, Swagger 문서 및 MySQL 스키마 확인을 완료했다. README.md와 docs/test-results.md에 결과와 확인 절차를 반영했다.
- Bruno CLI 인증 변수 전달 방식을 조정한 뒤 요청 13건과 검증 45개가 통과했다. 기존 게시글 12건의 조회 결과는 실행 전후 동일했다.
- DataGrip 창 활성화 실패로 DB 확인은 MySQL CLI에서 수행했다. DataGrip 화면 확인이 남아 있다.

## 2026-12-31 2단계 요구사항 정의

- 변경 파일은 `docs/requirements.md`와 `docs/progress.md`다. 댓글·대댓글 CRUD, 접근 제어, 삭제 무결성, 페이징 및 회귀 검증 기준을 정리했다. 좋아요는 사용자 식별 기능 구현 이후로 미뤘다.
- 1단계 제외 범위와 2단계 확장 범위를 구분했다. 기존 게시글 전체 조회를 유지하고 별도 페이징 API를 추가하기로 했다. 개별 댓글은 논리 삭제하고 게시글 삭제 시에는 소속 댓글과 대댓글까지 원자적으로 물리 삭제한다.
- 저장소 지침, README, API 명세, 아키텍처, ERD를 코드·설정과 대조했다. 기존 FR 7개와 AC 16개가 유지되고 미확정 항목을 포함한 ID 77개에 중복이 없음을 확인했다. 문서만 수정해 빌드와 자동화·실환경 테스트는 실행하지 않았다.
- 다음 단계에서 Q-01~Q-04의 댓글 집계, 삭제 후 응답, 신규 API 계약과 DB 설계를 결정한다. 신규 경로가 현재 보안 설정의 공개 접근 범위에 남지 않도록 확인한다.

## 2026-12-31 댓글과 페이징 구현

- README, requirements, api-spec, architecture, erd에 Q-01~04 결정과 배포 순서를 기록했다. db/init 및 db/migration에 02-comments.sql을 추가했다.
- Comment 엔티티·저장소·서비스·컨트롤러·DTO, Paging, PageResponse, ApiException을 추가하고 PostController, PostService, GlobalExceptionHandler를 확장했다. 기존 보안 경로와 전체 조회 계약을 유지했다.
- BoardApplicationTests 확장 후 빌드와 테스트 9건 통과. 격리 MySQL 설치·업그레이드·HTTP·재생성 검증 결과는 test-results에 기록했다.
- 기존 DB 적용은 보류했다. 승인 후 ERD 절차로 배포하고 Bruno 실행 환경에서 컬렉션을 재검증한다.

## 2026-12-31 Bruno 통합 테스트 확장

- 기존 게시글 요청 13개와 인증 설정을 유지하고 `bruno/Board API/Comment and Paging Scenario.yml`을 14번으로 추가했다. README.md, docs/test-results.md, docs/progress.md를 갱신했다.
- Gradle 9/9, 격리 MySQL 8.4 Bruno 요청 14/14 및 검증 176/176 통과. 테스트 데이터 정리와 기존 게시글 12건 보존을 확인했다. API 결함은 발견되지 않았다.
- 일반 계정 403은 MockMvc에서 통과했다. 일반 계정이 제공되면 README의 선택 변수를 설정해 Bruno에서 재검증한다.

## 2026-12-31 중첩 저장소 Compose 기동 복구

- 하위 저장소의 로컬 .env 네 값이 비어 있어 MySQL 인증이 실패했다. 기존 DB 인증을 확인한 상위 로컬 설정을 하위의 Git 제외 .env에 적용했다. compose.yaml에서 빈 필수 변수는 기동 전에 거부한다. 기존 Health Check와 service_healthy 조건을 유지했다.
- docs/test-results.md에 실행 결과를 기록했다. DB 변경 없이 게시글 12건과 댓글 0건을 보존했다. 두 저장소는 Compose 이름과 볼륨을 공유하므로 이후에도 하위 저장소에서만 기동한다.

## 2026-12-31 Bruno 개별 댓글·페이징 요청 추가

- 기존 13개 게시글 요청 및 14번 통합 Scenario를 변경하지 않고 `bruno/Board API/Comment API/`에 24개 개별 요청과 폴더 메타데이터를 추가했다. README에 실행·정리 방법을 반영했다.
- 기존 게시글 목록을 먼저 보관하고 고유 제목과 응답 ID로 테스트 게시글 소유권을 확인한다. 후속 요청은 런타임 변수를 사용하며, 출처가 불명확한 ID의 변경·삭제를 차단한다. 마지막에 삭제 후 404와 기존 목록의 전체 값 일치를 검증하도록 구성했다.
- YAML·JSON 템플릿 및 JavaScript 구문 검사, 삭제 안전장치 모의 검사 통과. 로컬 Bruno 및 MySQL 환경에는 접근하지 않아 신규 요청 및 기존 회귀 테스트 실제 실행은 미수행이다. 사용자 환경에서 Local을 선택하여 새 폴더를 순차 실행하고 결과와 데이터 정리 여부를 기록해야 한다.
  
## 2026-12-31 개발 및 검증 완료

- 댓글 CRUD 및 1단계 대댓글 기능 구현
- 게시글 및 댓글 페이징 기능 구현
- Bruno 개별 테스트 요청 24개 추가
- 기존 테스트 및 통합 Scenario 유지
- Docker Compose 실행 오류 해결
- Bruno 환경변수 및 인증 연동 오류 해결
- 전체 API 테스트 38/38 통과

## 2026-12-31 3단계 분석 및 설계 (신규 기능 브랜치)

- 기준 main: `4cd84dbccc98ac6a3cc2d669c11996e417009fc9`. 소스·설정·루트/DB/Bruno AGENTS.md·DB 초기화/마이그레이션·기존 API와 Bruno 요청 38개를 정적으로 검토했다.
- 추가: [3단계 요구사항](requirements-v3.md), [3단계 설계](design-v3.md). 회원 기반 식별, 게시글/댓글 좋아요, depth 0~5(루트 0), v1/v2 분리·공유 스키마 호환, 삭제·동시성·마이그레이션·검증 계획을 문서화했다.
- 발견: 기존 개발 지침에 이전 범위 설명이 남아 있고 Bruno Local 환경 파일에 평문 인증 설정 및 중복 secret 선언이 있다. 실제 사용 중인 인증 정보 교체 및 별도 정정 검토 필요. 비밀값은 재현하지 않았다.
- 이번 변경 범위는 MD 3개뿐이다. 기존 Java, SQL, Docker, Bruno 요청/환경을 변경하지 않았다. 로컬 DB에 접근하거나 마이그레이션하지 않았다. Gradle·Bruno·MySQL 테스트는 미실행이며 위 38/38은 과거 실행 기록이다.
- 다음: 설계 검토 및 정책 확정, 별도 보안 정리, 격리 환경에서 구현/회귀 실행. 실제 DB 변경은 백업·복원 검증 및 별도 승인 후 수행한다.

## 3단계-1 회원 관리 초안

- 회원 가입·본인 조회/정보 수정/비밀번호 변경/비활성화 및 ADMIN 회원 조회·비활성화 코드와 회원용 신규 SQL을 작성했다.
- v1 메모리 인증을 유지하고 DB 회원 Principal을 추가했다. 기존 게시글/댓글 테이블, v1 응답/기능, 기존 테스트 및 Bruno Collection은 변경하지 않았다.
- 검증: Gradle Wrapper 배포본 다운로드가 네트워크 제한으로 실패했다. 빌드·JUnit 9+4·Bruno 38개·MySQL은 미실행. 실제 board DB와 볼륨은 변경하지 않았다.
- [회원 단계 검증 계획](member-phase.md)에 격리 테스트와 적용 조건을 기록했다. 다음은 로컬 H2 및 격리 MySQL 검증, 오류 수정 후 작성자/다단계 대댓글 구현이다.


## 3단계-2 다단계 대댓글·좋아요 구현 초안

- v2 게시글/댓글 CRUD, 회원 작성자 권한, depth 0~5 및 부모별 페이지/삭제 조상 마스킹, 게시글·댓글 좋아요(복합 PK/멱등 PUT·DELETE/트랜잭션 잠금)를 작성했다.
- v1 쓰기 내부는 공통 잠금 및 삭제 처리에 연결하되 기존 API 경로·DTO·1단계 대댓글 계약과 요청 파일 38개, 기존 테스트 원본은 유지했다.
- 04-thread-likes 신규/기존 설치 SQL 작성. 독립 DB/볼륨/포트의 compose.v2-test.yaml과 별도 Bruno Board V2 API 컬렉션 1개 Scenario, 신규 JUnit 5개 작성. 실제 DB에는 적용하지 않았다.
- JDK 21의 Java 17 구문 파싱, 신규 YAML/JS 정적 검사, 신규 init/migration 파일 비교, Git diff 검사 수행. Gradle 배포본 다운로드 실패로 컴파일·JUnit 및 Docker/MySQL/Swagger/Bruno 실실행은 미검증.
- 다음: [v2 검증 절차](v2-verification.md)에 따라 로컬 H2 18개 및 격리 MySQL/Bruno 실검증, v1 복제 DB migration·동시성/롤백 테스트 후 오류 수정. 실제 board DB 적용 및 main 병합은 별도 승인.
