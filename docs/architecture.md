# 시스템 아키텍처

## 댓글과 페이징

CommentController와 PostController는 Paging에서 쿼리 입력을 검증한다. 모든 신규 URI가 SecurityConfig의 /api/posts/**에 포함되어 기존 인증 및 ADMIN 쓰기 규칙을 적용받는다.
CommentService는 읽기 전용 트랜잭션에서 게시글 확인, 표시 대상 부모 페이지와 필요 시 건수, 해당 부모들의 활성 답글 IN 조회까지 최대 네 번의 SQL로 목록을 만든다. 답글은 부모를 fetch join하며 컬렉션 조인으로 페이지 범위를 바꾸지 않는다.
쓰기는 별도 쓰기 트랜잭션에서 수정·삭제 대상 또는 답글의 부모에 비관적 쓰기 잠금을 사용한다. 소속과 부모는 변경하지 않는다. 게시글 삭제는 DB FK에 위임하고 JPA REMOVE 전파와 orphanRemoval은 사용하지 않는다.

## 1. 아키텍처 선정

본 프로젝트는 계층형 아키텍처(Layered Architecture)를 적용한다.

계층별 책임을 분리하여 코드의 가독성과 유지보수성을
높이고, 변경에 따른 영향 범위를 줄이는 것을 목적으로 한다.

## 2. 요청 처리 흐름

```mermaid
flowchart TD
    Client --> Controller
    Controller --> Service
    Service --> Repository
    Repository --> MySQL
```

## 3. 패키지별 역할

| 패키지 | 역할 |
| --- | --- |
| config | Swagger 및 HTTP Basic 인증 설정 |
| controller | HTTP 요청 및 응답 처리 |
| domain | JPA Entity 및 도메인 모델 정의 |
| dto | 요청 및 응답 데이터 전달 |
| exception | 공통 예외 처리 |
| repository | 데이터베이스 접근 |
| service | 비즈니스 로직 및 트랜잭션 관리 |

## 4. Lombok 사용 이유

Lombok은 Getter, 생성자, 로그 객체 등 반복적으로
작성해야 하는 코드를 컴파일 시점에 생성하는 라이브러리이다.

본 프로젝트에서는 불필요한 반복 코드를 줄이고
핵심 비즈니스 로직에 집중하기 위해 Lombok을 사용한다.

### 사용한 어노테이션

| 어노테이션 | 역할 |
| --- | --- |
| @Getter | Getter 메서드 자동 생성 |
| @NoArgsConstructor | 기본 생성자 자동 생성 |
| @AllArgsConstructor | 전체 필드를 받는 생성자 자동 생성 |
| @RequiredArgsConstructor | 필수 필드를 받는 생성자 자동 생성 |
| @Slf4j | SLF4J 로그 객체 자동 생성 |

### 장점

- 반복 코드 감소
- 코드 가독성 향상
- 유지보수 편의성 향상
- 생성자 기반 의존성 주입 구현 간소화

### 주의 사항

- Lombok 의존성 및 Annotation Processor 설정이 필요하다.
- 자동 생성되는 메서드와 생성자의 동작을 이해해야 한다.
- Entity의 무분별한 변경을 방지하기 위해
  전체 필드에 대한 Setter 자동 생성은 사용하지 않는다.
