# 3단계-1 회원 관리 구현 초안 및 검증 계획

기준: 설계 커밋 ab7ae47. [요구사항](requirements-v3.md), [설계](design-v3.md).
상태: 구현 초안, 컴파일 및 실행 검증 대기. 실제 DB 적용 승인 없음.

## 변경 범위

- members Entity/Repository/Service, DTO 및 회원·관리자 컨트롤러.
- 기존 InMemoryUserDetailsManager는 유지하고 명시적인 DaoAuthenticationProvider에서 기존 계정 우선, DB USER를 별도 인증한다. DB 회원 Principal은 영속 ID를 보유한다.
- 초기 관리자 ID는 환경 username과 legacy_admin_key=1로 연결한다. 환경 비밀번호를 DB에 복사하지 않는다. 이름 충돌·변경 시 시작을 중단한다.
- 가입은 USER만 가능하며, BCrypt/UTF-8 72바이트 한도/이름 정규화 및 고유 제약 적용. 실제 인증 정보는 코드나 문서에 넣지 않는다.
- 신규 회원 관련 API만 구현했다. 게시글·댓글 작성자 컬럼, v2 게시글·댓글, 좋아요 및 깊이 5는 후속 작업이다. 미등록 v2 경로는 차단한다.
- 기존 v1 API, 기존 9개 테스트 원본 및 Bruno 38개 요청 파일은 그대로 유지한다. 평문 Bruno 인증 설정의 별도 정리는 아직 수행하지 않았다.

## API

| Method | URL | 성공 |
| --- | --- | --- |
| POST | /api/v2/members | 201 + Location (인증 불필요) |
| GET | /api/v2/members/me | 200 |
| GET | /api/v2/members/{memberId} | 200 본인 또는 ADMIN |
| PUT | /api/v2/members/me | 200 표시명 변경 |
| PUT | /api/v2/members/me/password | 204 |
| DELETE | /api/v2/members/me | 204 비활성화 |
| GET | /api/v2/admin/members?page=0&size=10 | 200 ADMIN |
| GET | /api/v2/admin/members/{memberId} | 200 ADMIN |
| DELETE | /api/v2/admin/members/{memberId} | 204 ADMIN |

## DB 변경 절차 (미적용)

db/init/03-members.sql과 db/migration/03-members.sql은 동일한 CREATE TABLE members 스크립트다. posts/comments 및 기존 FK를 변경하지 않는다. 설계의 일괄 03-member-likes.sql 대신 회원 단계부터 03-members.sql로 분리하며 작성자·깊이·좋아요 DDL은 다음 번호로 계획한다. 신규 데이터 디렉터리라면 init 순서 01→02→03. 기존 DB는 members 존재 여부/구조·DB 이름·권한·백업과 별도 복원 확인 후 승인하에 migration을 1회 적용한다. 이미 members가 있으면 무조건 재실행하지 말고 내용/제약을 비교한다. MySQL DDL의 암시적 커밋, 잠금과 복구를 고려한다.

**기존 board-mysql-data에는 아직 적용하지 않는다.** 일반 앱은 ddl-auto=validate이므로 기존 DB에서 이 브랜치를 기동하면 members 누락으로 실패할 수 있다. ddl-auto=update로 우회 금지. 롤백이 필요한 경우 회원 데이터의 존재를 확인하고 이를 제거하지 않은 채 쓰기를 차단한다. 실제 DB 복구나 기존 볼륨 삭제는 별도 승인 사항이다.

## 검증 순서

1. Windows 저장소 루트에서 `.\gradlew.bat test --rerun-tasks --no-daemon` (H2 테스트) 실행. test 프로필의 H2만 사용한다. 기존 9개 및 신규 MemberApplicationTests 4개 테스트 확인.
2. 별도 MySQL 8.4 컨테이너/새 볼륨/별도 포트와 독립 자격증명을 설정한 후 신규 init 전체 및 01·02 기반 복제 스키마에 03 migration을 각각 적용. 기존 Compose의 외부 volume을 그대로 사용하지 않는다.
3. SHOW CREATE TABLE members, 고유 제약/체크, posts/comments 원본 행·값 비교, 초기 관리자 단일 ID 및 비밀번호 해시 NULL 확인. 격리 애플리케이션 validate 기동 및 재기동.
4. 두 세션 동시 중복 가입, 권한 주입/예약 이름/비밀번호 바이트 경계, 비활성 로그인 401, 비밀번호 변경, 관리자/일반 계정 권한, DB USER의 v1 읽기 성공·쓰기 403, 기존 관리자 v1 회귀. 고유 제약 충돌의 실제 이름과 409 처리, 계정 상태 변경 경합 검증. H2 테스트로 MySQL 결과를 대체하지 않는다.
5. Swagger에서 회원가입이 공개로 표시되는지 및 Basic 보안 선언, 미등록 v2 경로 차단 확인. 기존 Bruno는 격리 서버에 연결하여 38개 요청 모두 재실행. 신규 회원 Bruno 시나리오는 후속 단계에서 추가한다.

## 이번 환경의 결과

JDK 21만 사용 가능, Docker/MySQL 실행 도구 없음. ./gradlew --version 및 ./gradlew test --offline --no-daemon을 시도했으나 Gradle 9.9.4 배포본 다운로드가 Network is unreachable로 실패하여 컴파일·테스트 실행 단계에 도달하지 못했다. 기존 테스트 및 Bruno/Swagger/MySQL 실행 결과는 전부 미검증. 실제 board DB 및 외부 볼륨에 연결하지 않았다.

정적 검토: Java 35개 파일 Java 17 문법 파싱 통과(의존성 컴파일 아님), Git diff 공백 검사 및 신규 SQL 두 파일 동일 확인.
