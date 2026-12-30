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
