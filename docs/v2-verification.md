# 3단계-2 v2 구현 초안 및 검증 절차

기능 브랜치의 회원 관리 다음 단계. [요구사항](requirements-v3.md) · [상세 설계](design-v3.md) · [회원 단계](member-phase.md).
상태: 코드/테스트 작성 및 정적 검사. 컴파일, JUnit, MySQL, Swagger, Bruno 실행은 검증 대기. main 미병합.

## 구현

- v2 게시글 및 댓글 CRUD, 소유자/관리자 변경 정책, 작성자 ID, 좋아요 집계.
- 댓글 depth 0~5, 같은 게시글의 활성 부모만 허용, 변경 불가한 부모/소속/작성자. v1은 0~1만 생성/단건 접근, 기존 DTO와 목록 규칙 유지.
- v2 댓글 페이지는 parentId 생략 시 루트, 지정 시 직접 자식. 활성 후손이 있는 삭제 조상은 내용 null 및 좋아요 0/false; hasChildren으로 탐색. 5단계의 bounded EXISTS 조회로 페이지와 count를 DB에서 처리한다.
- 회원별 복합 PK와 게시글 row 잠금 및 활성 댓글 잠금을 사용한다. 회원 → 게시글 → 댓글 → 좋아요 순으로 잠금. 중복 PUT/반복 DELETE 204, 삭제 댓글은 404. MySQL 1062의 대상 PRIMARY 제약 충돌만 이전 트랜잭션 롤백 후 한 번 재검증한다. 실패한 잠금은 v2에서 503으로 보고한다.
- 논리 삭제 시 해당 댓글의 좋아요만 제거하고 후손은 보존한다. 게시글 삭제는 기존 물리 삭제와 FK CASCADE로 모든 깊이의 댓글 및 좋아요를 제거한다. 실제 FK 및 rollback은 검증 필요.
- v1에서 새로 만든 데이터에도 ADMIN member를 작성자로 지정하지만 기존 값은 NULL을 유지한다. 원래 API DTO와 Bruno 38개 요청, 기존 JUnit 원본을 수정하지 않는다.

## SQL 적용 순서와 사전 검사 (기존 DB 적용 금지 상태)

파일: db/init/03-members.sql, 04-thread-likes.sql 및 동일한 db/migration 파일. 신규 DB는 01→02→03→04 자동 초기화. 기존 볼륨은 재시작만으로 변경되지 않는다. 기존 DB 업그레이드는 별도 승인 후 백업/격리 복원을 완료하고 대상 DB/권한/구조 및 신청된 버전 확인 후 실행한다.

v1 복제 스키마에서 아래 쿼리가 **0행**인지 확인해야 한다. 고아, 외부 게시글 부모, 기존 depth 2 이상, 자기 참조를 발견하면 중단한다(DDL 실행 전 검사).

```sql
SELECT c.id, c.post_id, c.parent_id
FROM comments c
LEFT JOIN posts p ON p.id = c.post_id
LEFT JOIN comments par ON par.id = c.parent_id
WHERE p.id IS NULL
   OR (c.parent_id IS NOT NULL
       AND (par.id IS NULL OR par.post_id <> c.post_id OR par.parent_id IS NOT NULL));
```

SHOW CREATE TABLE posts/comments/members와 신규 컬럼/likes 테이블 존재 여부를 확인하고 03, 04를 순차 적용한다. 이미 일부 적용된 경우 SQL 전체 재실행 금지. 04는 author_id NULL 추가 및 depth만 보정하며 기존 컬럼·ID·시간을 바꾸지 않는다. DDL은 암시적 커밋이므로 중간 오류 시 쓰기를 멈추고 실제 적용 상태와 백업을 비교한다. 기존 바이너리 롤백은 필수 depth 누락·v2 데이터 삭제 규칙 등을 깨뜨릴 수 있어 v2 데이터 작성 후 단순 구버전 재배포 금지.

## 기존 데이터와 완전히 분리된 신규 검증 환경

PowerShell 저장소 루트에서 다음 명령을 사용한다. 기존 board Compose를 실행하지 않는다.

```powershell
.\gradlew.bat test --rerun-tasks --no-daemon
Copy-Item .env.v2-test.example .env.v2-test
```

.env.v2-test에 강한 **테스트 전용** 4개 값을 직접 설정한다. 기존 .env와 같은 비밀번호를 재사용하지 않는다. 이 파일은 Git 제외다.

```powershell
git check-ignore .env.v2-test
docker compose --env-file .env.v2-test -f compose.v2-test.yaml config --quiet
docker compose --env-file .env.v2-test -f compose.v2-test.yaml up -d --build
docker compose --env-file .env.v2-test -f compose.v2-test.yaml ps
docker inspect board-v2-test-mysql-1 --format '{{json .Mounts}}'
```

MySQL 컨테이너가 healthy이고 애플리케이션이 정상 실행되는지 확인한다. 볼륨은 board-v2-test-mysql-data, DB는 board_v2_test, MySQL 호스트 포트 13307, 앱 18080이다. 기존 board-mysql-data가 보이면 즉시 중단한다. 컨테이너 이름은 실제 ps 결과에 맞춘다. 이미 사용한 격리 볼륨에 필요한 스키마가 없으면 새 이름의 격리 볼륨을 별도 검토하여 사용하거나 격리 migration을 검증한다. 기존 볼륨을 삭제하지 않는다.

- Swagger: http://127.0.0.1:18080/swagger-ui/index.html
- 기존 Bruno: Board API → Local 환경에서 baseUrl을 http://127.0.0.1:18080으로 임시 지정하고 테스트 전용 관리자 secret 값 설정 → 38개 순차 실행 → 원래 환경 설정 복원. 기존 요청 파일/Scenario를 수정할 필요 없음.
- 신규 Bruno: bruno/Board V2 API를 별도 Collection으로 열고 Isolated 환경 선택. apiAdminUsername/API password secret은 .env.v2-test의 V2_TEST_ADMIN_USERNAME/V2_TEST_ADMIN_PASSWORD와 일치시키고 **독립 DB 확인 후에만** isolatedV2Write=true 설정. Runner에서 신규 통합 Scenario 1개 실행. 기존 38개 Runner와 별개다. 테스트 회원은 논리 비활성화하므로 격리 DB에 이력이 남는다. 타 데이터 삭제 금지. 실패 시 출처가 검증된 ID만 정리한다.

DataGrip: 127.0.0.1:13307 / board_v2_test / board_v2_user / 테스트 비밀번호. SHOW TABLES와 FK/PK를 조회한다. 테스트 종료:

```powershell
docker compose --env-file .env.v2-test -f compose.v2-test.yaml stop
```

볼륨 삭제는 수행하지 않는다. 기존 MySQL을 대상으로 한 migration 시험은 별도 **v1 복제 DB**와 독립 볼륨에서 실시하는 작업이며 이 Compose 신규 초기화만으로는 대체할 수 없다.

## 검증 계획

| 항목 | 예정 |
| --- | --- |
| 기존 JUnit | 9개 |
| 회원 JUnit | 4개 |
| 신규 v2 JUnit | 5개: 깊이/v1 호환, 소유권/검증, 양쪽 좋아요/삭제, 페이징, H2 동시성 |
| 기존 Bruno | 38개 원본 |
| 신규 Bruno | 독립 Scenario 1개 (내부 호출/검증 수 별도 집계) |
| MySQL | 신규 설치, 기존 구조 업그레이드 및 데이터 비교, FK cascade/rollback, 두 연결의 동일·상이 회원 좋아요 경합, 댓글/게시글 삭제와 좋아요 경합, 중복 가입·비활성 경합, EXPLAIN 및 쿼리 수 |

H2 동시성 테스트는 실제 InnoDB 동작을 증명하지 않는다. 통과 기준은 빌드/실행 결과, 실제 데이터/제약/삭제 상태 및 테스트 데이터 정리 확인이다. 이 작업에서는 실제 DB에 접근하지 않고 성공 수를 보고하지 않는다.
