# 게시판 ERD

## 1. 엔티티 관계도

```mermaid
erDiagram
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
- MySQL의 기존 테이블 구조와 JPA Entity의 일치 여부를 검증한다.