# 시스템 아키텍처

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
