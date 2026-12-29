# Board API

Spring Boot와 MySQL을 기반으로 구현한 게시판 REST API 프로젝트입니다.

## 프로젝트 목적

- REST API 설계 및 구현
- 계층형 아키텍처 적용
- 데이터베이스 연동 및 예외 처리
- Docker를 활용한 실행 환경 통합

## 기술 스택

- Java 17
- Spring Boot
- Spring Data JPA
- MySQL 8.4
- Gradle
- Lombok
- Swagger
- Docker / Docker Compose

## 주요 기능

- 게시글 생성
- 게시글 전체 조회
- 게시글 단건 조회
- 게시글 수정
- 게시글 삭제
- 공통 응답 및 예외 처리

## 시스템 아키텍처

Client → Controller → Service → Repository → MySQL

## API 명세

| Method | URL | 설명 |
| --- | --- | --- |
| POST | /api/posts | 게시글 생성 |
| GET | /api/posts | 게시글 전체 조회 |
| GET | /api/posts/{id} | 게시글 단건 조회 |
| PUT | /api/posts/{id} | 게시글 수정 |
| DELETE | /api/posts/{id} | 게시글 삭제 |

## 실행 방법

### 1. 환경변수 설정

.env.example 파일을 참고하여 .env 파일을 생성합니다.

MYSQL_ROOT_PASSWORD와 MYSQL_PASSWORD를 설정합니다.

### 2. Docker Volume 확인

```bash
docker volume inspect board-mysql-data
```

볼륨이 없는 신규 환경에서는 다음 명령어로 생성합니다.

```bash
docker volume create board-mysql-data
```

### 3. Docker Compose 실행

```bash
docker compose up -d --build
```

### 4. 실행 상태 확인

```bash
docker compose ps
```

### 5. Swagger 접속

http://localhost:8080/swagger-ui/index.html

## 데이터 영속성

MySQL 데이터는 외부 Docker Volume인 board-mysql-data에 저장합니다.
컨테이너를 재생성하더라도 기존 데이터를 유지하도록 구성했습니다.

## 테스트

- 게시글 CRUD API 테스트
- 존재하지 않는 게시글 조회 테스트
- Docker 환경 API 회귀 테스트
- 컨테이너 재생성 후 데이터 영속성 검증

## 종료 방법

```bash
docker compose stop
```

## 보안

- 데이터베이스 비밀번호는 환경변수로 관리합니다.
- .env 파일은 Git 저장소에 포함하지 않습니다.