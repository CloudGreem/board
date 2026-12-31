# Board 개발 지침

## 적용 범위와 작업 순서

저장소 전체에 적용한다. 파일 위치와 관계없이 DB·JPA 매핑·쿼리·MySQL 볼륨 작업 전에는 [DB 지침](db/AGENTS.md)을, Bruno 요청·환경 변경 및 실행 전에는 [Bruno 지침](bruno/AGENTS.md)을 함께 읽는다. 두 영역에 걸치면 모두 확인한다.

1. 기존 변경 사항과 `docs/progress.md`의 최근 결정·미해결 사항을 확인한다. 실행 방법은 `README.md`, 구현 범위와 인수 조건은 `docs/requirements.md`에서 확인한다.
2. `docs/api-spec.md`, `docs/architecture.md`, `docs/erd.md`를 실제 코드·설정과 대조한다. 불일치가 계약에 영향을 주면 먼저 알린다. 기존 댓글과 페이징은 2단계 계약이며, v2는 [3단계 요구사항](docs/requirements-v3.md)과 [설계](docs/design-v3.md)를 확인한다. 별도 결정 전에는 요구사항이나 설계를 임의 변경하지 않는다.
3. 변경 계획과 검증 범위를 정하고 필요한 부분만 수정한다. 기존 사용자 변경을 보존하고 불필요한 의존성을 추가하지 않는다.
4. 변경을 검증하고 결과를 보고한다. AGENTS.md에는 작업 원칙만 두고 기능 요구사항과 진행 이력을 옮겨 적지 않는다.

## 기술 스택과 계층

Java 17, Gradle Wrapper, Spring Boot 4.2.1(Web MVC, Validation, Security, Data JPA), Lombok, springdoc OpenAPI, MySQL 8.4, Docker Compose를 사용한다. 버전과 의존성은 `build.gradle`과 `compose.yaml`을 기준으로 확인한다.

`src/main/java/com/example/board`에서 호출 방향은 Controller → Service → Repository → DB다. 하위 계층이 상위 계층을 호출하거나 Controller가 Repository에 직접 접근하지 않도록 한다.

- `controller`는 요청 매핑, 요청 DTO의 @Valid 검증, HTTP 상태·헤더·응답 처리를 담당한다.
- `service`는 비즈니스 규칙과 트랜잭션을 관리하고 도메인 작업 결과를 응답 DTO로 변환한다.
- `repository`는 Spring Data JPA로 조회와 저장을 담당한다. `domain`의 Entity는 데이터 매핑과 상태 변경을 담당한다.
- `dto`는 요청·응답 모델을 정의한다. Entity를 API 응답에 직접 노출하지 않는다.
- `exception`의 기존 예외와 GlobalExceptionHandler를 우선 사용한다. `config`의 SecurityConfig와 SwaggerConfig에서 보안 정책과 API 문서 설정을 관리한다.

## REST API와 접근 제어

- 기존 경로, 메서드, 상태 코드, 필드와 오류 코드를 임의로 바꾸지 않는다. `/api/posts`의 POST는 201과 Location, GET은 200이다. `/api/posts/{id}`의 GET·PUT은 200, DELETE는 본문 없는 204다.
- 본문이 있는 성공 응답은 ApiResponse의 `success=true`, `data`를 유지한다. 오류는 ApiErrorResponse의 `success=false`, `code`, `message`, `errors`를 유지한다. 생성·수정 시 title과 content는 공백만으로 구성할 수 없고 각각 최대 100자, 200자다.
- 게시글 API는 세션을 사용하지 않는 HTTP Basic 인증을 유지한다. 조회는 인증된 사용자, 생성·수정·삭제는 ADMIN만 허용한다. 인증 누락·실패는 401과 WWW-Authenticate, 권한 부족은 403이다. 보안 필터에서도 공통 오류 JSON을 반환한다. v2는 회원 식별, 작성자 권한, 깊이 0~5 및 좋아요 계약을 별도로 적용한다. 신규 API 경로·메서드의 인증/인가를 명시하고 미등록 API 접근을 차단한다.

## 환경과 데이터 보호

- `.env.example`은 변수명 참고용이다. 실제 자격 증명은 환경변수나 로컬 secret으로 주입한다. 소스·설정에 하드코딩하거나 로그, 응답, 문서, 테스트 결과에 노출하지 않는다. `.env`는 Git에 포함하지 않는다.
- Compose는 MYSQL_ROOT_PASSWORD와 MYSQL_PASSWORD를 사용하며 후자를 앱의 DB_PASSWORD로 전달한다. 앱을 직접 실행할 때는 DB_PASSWORD와 API_ADMIN_USERNAME, API_ADMIN_PASSWORD를 프로세스 환경에 설정한다. DB_URL과 DB_USERNAME은 `src/main/resources/application.yaml`의 기본값을 확인한다.
- 기존 데이터와 볼륨을 보존한다. 사용자 승인 없이 기존 데이터를 삭제하거나 볼륨을 제거하지 않는다. 테스트로 기존 게시글을 변경하지 않는다.

## 검증과 완료 기준

저장소 루트의 PowerShell에서 실행한다. 코드 변경 후 빌드와 관련 테스트를 실행한다. `build`에는 `test`가 포함된다.

| 목적 | 명령 |
| --- | --- |
| 전체 빌드 및 테스트 | `.\gradlew.bat build --no-daemon` |
| 자동화 테스트 | `.\gradlew.bat test --no-daemon` |
| 게시판 통합 테스트 재실행 | `.\gradlew.bat test --tests "com.example.board.BoardApplicationTests" --rerun-tasks --no-daemon` |
| Compose 구성 검사 | `docker compose config --quiet` |

- 의존성 캐시가 준비된 경우 Gradle에 `--offline`을 추가할 수 있다. `src/test`의 JUnit·MockMvc 테스트는 test 프로필과 H2를 사용한다. MySQL 동작이나 실제 HTTP 호출은 해당 환경에서 별도로 검증한다.
- 인수 조건, 정상·예외·경계값과 기존 기능 회귀, 데이터 보존을 확인한다. 문서만 변경하면 경로·명령·설정의 일치와 변경 범위를 점검한다. 최종 diff와 새 파일도 검토한다.
- 단계별 완료 작업, 변경 파일, 테스트 결과, 미해결 문제와 다음 작업은 `docs/progress.md`에, 실제 검증 환경·절차·결과는 `docs/test-results.md`에 기록한다. 문서 수정 범위가 제한되면 허용 범위를 지키고 나머지는 작업 보고에 남긴다.
- 요청 범위를 충족하고 필요한 검증을 통과한 경우에만 완료로 판단한다. 실패·미실행·건너뜀은 사유와 남은 검증을 구분해 보고한다. 이전 기록을 이번 실행 결과로 간주하지 않는다.
