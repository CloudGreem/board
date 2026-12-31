# 게시판 ERD

## 1. 엔티티 관계도

```mermaid
erDiagram
    POSTS ||--o{ COMMENTS : contains
    COMMENTS o|--o{ COMMENTS : replies
    COMMENTS {
        BIGINT id PK
        BIGINT post_id FK
        BIGINT parent_id FK
        VARCHAR(500) content
        BIT deleted
        DATETIME created_at
        DATETIME updated_at
    }
    POSTS {
        BIGINT id PK
        VARCHAR(100) title
        VARCHAR(200) content
        DATETIME created_at
        DATETIME updated_at
    }
```

## 2. 테이블 명세

| 컬럼명 | 데이터 타입 | 제약 조건 | 설명 |
| --- | --- | --- | --- |
| id | BIGINT | PK, AUTO_INCREMENT | 게시글 식별자 |
| title | VARCHAR(100) | NOT NULL | 게시글 제목 |
| content | VARCHAR(200) | NOT NULL | 게시글 본문 |
| created_at | DATETIME(6) | NOT NULL | 생성 일시 |
| updated_at | DATETIME(6) | NOT NULL | 수정 일시 |

## 3. 설계 규칙

- 게시글은 고유한 ID를 가진다.
- 제목은 최대 100자까지 허용한다.
- 본문은 최대 200자까지 허용한다.
- 제목과 본문의 공백 검증은 애플리케이션에서 수행한다.
- 게시글의 생성 및 수정 시간을 기록한다.
- 회원 기능은 구현 범위에서 제외하므로 게시글은
  독립적인 엔티티로 관리한다.

## 4. 스키마 관리

- 테이블 생성 SQL: db/init/01-schema.sql
- Hibernate ddl-auto: validate
- comments는 parent_id만 NULL 가능하며 최상위 댓글을 뜻한다. id는 자동 증가, 시각은 DATETIME(6), deleted는 BIT(1)이다.
- posts.id와 comments.id를 각각 참조하며 두 FK 모두 ON DELETE CASCADE다. 개별 삭제는 UPDATE만 사용한다. 같은 게시글 및 깊이 제한은 서비스에서 부모를 잠그고 확인한다.
- (post_id, parent_id, created_at, id)는 루트 정렬과 답글 조회, (parent_id, deleted)는 활성 자식 존재 확인과 자기 참조 FK에 사용한다.
- MySQL의 기존 테이블 구조와 JPA Entity의 일치 여부를 검증한다.

## 5. 배포 절차

신규 설치는 별도의 빈 데이터 디렉터리에서 MySQL 8.4가 db/init/01-schema.sql, 02-comments.sql 순으로 초기화한다. 기존 볼륨을 비우거나 교체하지 않는다.

기존 설치는 승인 후 아래 순서로 진행한다. 변경은 빈 comments 테이블 추가뿐이며 posts 행은 수정하지 않는다. 기존 앱도 호환되지만 게시글 삭제 시 새 FK가 댓글을 함께 삭제한다.

1. FK 생성 시 메타데이터 잠금이 발생할 수 있으므로 쓰기를 중단한다. 대상 서버, 백업 및 별도 복원 성공을 확인하고 기존 posts 전체 행을 ID 순으로 안전한 곳에 보관한다.
2. 저장소 루트에서 대상 MySQL 클라이언트에 접속한다. 예를 들어 Compose MySQL이 실행 중이면 `docker compose exec mysql mysql -u root -p board`로 접속한다. `SELECT DATABASE(), VERSION(); SHOW GRANTS; SHOW CREATE TABLE posts; SHOW TABLES LIKE 'comments';`로 board, InnoDB, 01-schema.sql과 Post 매핑, CREATE 및 REFERENCES 권한을 확인한다. 불일치하거나 comments가 이미 있으면 실행을 중단하고 구조를 비교한다.
3. 클라이언트를 종료하고 PowerShell에서 다음 명령을 한 번만 실행한다. 컨테이너의 주입된 환경변수를 사용한다.

```powershell
Get-Content -Raw db/migration/02-comments.sql | docker compose exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD mysql -uroot board'
```

4. 종료 코드 0, `SHOW CREATE TABLE comments;`의 FK·인덱스, 댓글 0건 및 기존 게시글 건수와 전체 값 일치를 확인한다. 새 앱을 validate로 기동하고 별도 테스트 글로 CRUD 확인 후 정리한다.
5. 오류 시 후속 배포와 쓰기를 중지한다. DDL은 암시적 커밋되므로 자동 롤백을 기대하지 않는다. 추가 테이블과 데이터를 보존하고 이전 앱으로 복귀한다. 손상이 의심되면 별도 복원본과 대조 후 승인된 복구 절차를 따른다.

## v2 스키마 (검증 대기)

03-members.sql 및 04-thread-likes.sql에 members, post_likes, comment_likes, 작성자 FK 및 댓글 depth를 추가했다. 실제 기존 DB는 변경하지 않았다. 자세한 관계와 적용 전제는 [3단계 ERD](design-v3.md#3-db-설계예정), [v2 검증 안내](v2-verification.md) 참고.
