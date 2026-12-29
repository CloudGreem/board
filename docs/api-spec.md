# 게시판 ERD

## 게시글 테이블

```mermaid
erDiagram
    POSTS {
        BIGINT id PK
        VARCHAR title
        VARCHAR content
        DATETIME created_at
        DATETIME updated_at
    }
```

## 설계 규칙

- 게시글 ID는 자동 증가한다.
- 제목은 최대 100자이다.
- 본문은 최대 200자이다.
- 모든 컬럼은 NULL을 허용하지 않는다.
- 생성 시간과 수정 시간을 기록한다.
- 게시글은 독립적인 리소스로 관리한다.