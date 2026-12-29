# AGENTS.md

## 1. Project Overview

Spring Boot와 MySQL 기반 게시판 REST API 프로젝트.

## 2. Technology Stack

- Java 17
- Spring Boot
- Spring Data JPA
- MySQL 8.4
- Gradle
- Lombok
- Docker Compose

## 3. Architecture

- Controller: HTTP 요청 및 응답 처리
- Service: 비즈니스 로직 처리
- Repository: 데이터베이스 접근
- Entity: 데이터 모델 정의
- DTO: 요청 및 응답 데이터 전달

기존 계층형 아키텍처를 유지한다.

## 4. Development Rules

- 기존 API 계약을 임의로 변경하지 않는다.
- 비즈니스 로직은 Service 계층에서 처리한다.
- Entity를 API 응답에 직접 노출하지 않는다.
- 기존 공통 응답 형식을 유지한다.
- 기존 예외 처리 방식을 우선 사용한다.
- 불필요한 의존성을 추가하지 않는다.
- 요구사항과 관계없는 코드는 수정하지 않는다.

## 5. Database Rules

- 데이터베이스 이름: board
- 게시글 테이블: posts
- Hibernate ddl-auto: validate
- 스키마를 임의로 변경하지 않는다.
- 기존 게시글을 임의로 수정하거나 삭제하지 않는다.
- DB 변경이 필요하면 변경 이유와 영향 범위를 설명한다.

## 6. Docker Rules

- MySQL 데이터 Volume: board-mysql-data
- Docker 내부 DB 주소: mysql:3306
- 기존 데이터 볼륨을 유지한다.
- 동일한 데이터 볼륨을 사용하는 MySQL 서버를
  동시에 실행하지 않는다.
- 사용자 승인 없이 Volume이나 데이터를 삭제하지 않는다.
- Docker prune 명령을 임의로 실행하지 않는다.

## 7. Security Rules

- 비밀번호를 소스코드에 하드코딩하지 않는다.
- .env 파일을 Git에 포함하지 않는다.
- 로그 및 응답에 민감정보를 노출하지 않는다.

## 8. Testing Rules

- 코드 변경 후 빌드 및 관련 테스트를 실행한다.
- 정상 케이스와 예외 케이스를 검증한다.
- 기존 기능에 대한 회귀 테스트를 수행한다.
- 실제로 실행하지 않은 테스트를 성공으로 보고하지 않는다.
- 테스트 과정에서 기존 데이터를 훼손하지 않는다.

## 9. Workflow

1. 기존 코드와 요구사항 파악
2. 변경 계획 수립
3. 필요한 범위만 수정
4. 빌드 및 테스트
5. 변경 사항과 검증 결과 보고

## 10. Progress Management

작업 단계별로 다음 내용을 기록한다.

- 완료한 작업
- 변경된 파일
- 테스트 결과
- 미해결 문제
- 다음 작업

기존 진행 기록과 결정 사항을 확인한 후
다음 작업을 진행한다.