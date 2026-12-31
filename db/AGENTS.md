# DB 및 MySQL 작업 지침

[루트 지침](../AGENTS.md)과 함께 적용한다.

## 연결과 볼륨

- DB는 `board`, 게시글 테이블은 `posts`다. Compose 내부에서는 `mysql:3306`, 호스트에서는 `localhost:3306`을 사용한다.
- `compose.yaml`의 mysql_data는 외부 볼륨 `board-mysql-data`를 /var/lib/mysql에 연결한다. 기동 전 `docker volume inspect board-mysql-data`와 `docker ps -a --filter volume=board-mysql-data`로 대상과 사용 컨테이너를 확인한다. 동일 볼륨을 사용하는 MySQL 서버를 동시에 실행하지 않는다.
- 기존 게시글을 임의로 수정·삭제하지 않는다. 초기화나 오류 해결을 위해 볼륨을 재생성하거나 Docker prune을 실행하지 않는다. 데이터·볼륨 삭제는 루트의 승인 규칙을 따른다.

## 스키마 변경과 적용

1. 임의로 스키마를 변경하지 않는다. 변경 이유, 영향받는 행과 API, 기존 앱과의 호환성, 잠금·중단 가능성, 복구 방법을 먼저 설명한다. 대상 DB와 SHOW CREATE TABLE 결과를 `db/init/01-schema.sql`, Entity, `docs/erd.md`와 대조한다.
2. Compose는 `db/init`을 `/docker-entrypoint-initdb.d`에 읽기 전용으로 마운트한다. 초기 SQL은 빈 MySQL 데이터 디렉터리를 처음 초기화할 때만 실행된다. 기존 볼륨에서는 재시작이나 이미지 재빌드로 변경 SQL이 적용되지 않는다.
3. 변경이 확정되면 신규 설치용 SQL과 별도로 기존 DB용 변경 SQL을 준비한다. 적용 전제, 순서, 중복 적용 방지 조건을 명시하고 격리된 MySQL 8.4에서 신규 설치와 기존 구조 업그레이드를 각각 검증한다.
4. 기존 DB는 백업과 복원 가능성을 확인한 뒤 대상과 권한을 확인한 MySQL 클라이언트에서 검토한 ALTER 및 데이터 보정 SQL만 순서대로 적용한다. 초기 SQL을 통째로 재실행하지 않는다. MySQL DDL은 암시적 커밋이 발생할 수 있으므로 트랜잭션 롤백만 믿지 않는다.
5. 적용 후 구조·제약·행 수·기존 값과 앱 기동 및 CRUD를 확인한다. 불일치 시 후속 적용을 멈추고 복구 계획을 따른다. 일반 실행은 Hibernate `ddl-auto: validate`와 `spring.sql.init.mode: never`를 유지한다. 검증 실패를 자동 스키마 변경으로 우회하지 않는다.

## 무결성과 조회

- posts.id는 BIGINT AUTO_INCREMENT PK다. title VARCHAR(100), content VARCHAR(200), created_at·updated_at DATETIME(6)은 모두 NOT NULL이다. 입력 검증, Entity 매핑과 SQL 길이를 일치시킨다.
- posts와 comments의 기존 FK 및 v2의 members/likes 고유 제약을 보존한다. 확정된 규칙에 따라 제약을 추가할 때는 중복·NULL·고아 행을 먼저 검사한다. 기존 값을 임의로 삭제하거나 채우지 않는다.
- FK는 참조 키와 타입·부호를 맞춘다. 삭제 시 참조 차단, 연쇄 삭제, NULL 허용 여부를 명시하고 JPA cascade·orphanRemoval과 DB 동작을 함께 검증한다. 결정 없이 연쇄 삭제를 도입하지 않는다.
- Service의 조회는 기본 readOnly, 쓰기는 @Transactional로 처리한다. 여러 변경은 업무 단위로 묶어 중간 실패 시 롤백을 검증한다.
- v1 게시글 전체 및 페이지 조회의 정렬은 `created_at DESC, id DESC`다. v2 댓글은 부모별 직접 자식 페이지이며 활성 후손이 있는 삭제 조상을 포함한다. 페이징이 확정된 경우에만 Repository 쿼리에서 DB가 정렬과 조회 범위 제한을 수행하도록 한다. 전체 조회 후 메모리에서 자르지 않는다.
- 인덱스는 실제 필터·정렬·조인 조건과 EXPLAIN 결과를 근거로 검토한다. 중복 인덱스와 쓰기 비용도 확인한다.

## 테스트 격리

`src/test/resources/application-test.yaml`의 `create-drop`은 인메모리 H2 전용이다. MySQL 검증에는 별도 DB와 독립 볼륨을 사용한다. Compose 프로젝트명만 바꿔도 명시된 외부 볼륨은 공유되므로 실제 연결을 확인한다. 테스트 DML은 롤백하거나 이번 실행에서 만든 행만 식별해 정리하고 기존 데이터가 그대로인지 비교한다.

- v2 격리 실행은 `compose.v2-test.yaml`과 독립 DB/볼륨을 사용한다. 기존 board-mysql-data와 혼용하지 않는다. 03/04 migration 파일은 실제 DB에 승인 없이 실행하지 않는다.
