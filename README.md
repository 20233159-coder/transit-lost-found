# 다시, 만남 — 대중교통 통합 분실물센터

Oracle Database + Spring Boot로 실제 실행하는 데이터베이스프로그래밍 과제입니다.

**이 PC에서 실행:** `웹사이트_실행.cmd`를 더블클릭한 뒤 http://127.0.0.1:8088 에 접속합니다.

| 구분 | 아이디 | 시연 비밀번호 |
|---|---|---|
| 일반 회원 | user01 | User2026! |
| 관리자 | admin | Admin2026! |

공개된 교육용 계정이며 모든 초기 물품·회원 정보는 가상 데이터입니다. 실제 기관에 신고·전송되지 않습니다.

## 구현 내용

- Spring Boot3.5.16, Java21, Spring Security, JDBC/JdbcTemplate, Oracle JDBC
- 기존 7개 핵심 개체 + 반환 기록·감사 이력: 업무 테이블9개, 초기화 관리 테이블1개, 외래키16개
- 저장 프로시저5개: 이관, 반환,180일 장기 물품 폐기, 재고 재계산(OUT매개변수), 노쇼 기록
- 트리거5개: 습득물 재고·감사·상태/날짜 검증, 분실 신고 날짜/상태 검증, 회원등급 갱신
- 참고 보고서의9개 검색 질의, 다중조건 검색, 신고/습득물 등록, 매칭 후보, 마이페이지, 관리자 처리
- BCrypt 비밀번호, 세션 로그인, CSRF, 관리자·소유권 검사, 바인딩된SQL, 트랜잭션·행 잠금·중복 반환 방지

## 실행 안내

Windows와 Oracle 설정, 시연 순서는 [사용자 실행 안내](docs/11_사용자_실행안내.md)를 참고하세요.

## 실제 검증

`오라클_검증.cmd` 또는 `powershell -File scripts/test.ps1`로 별도 Oracle 테스트 스키마에서35개 검증을 실행합니다. H2/SQLite 대체DB는 사용하지 않습니다. 1만행 검색·페이지 이동·재고, INSERT/UPDATE/DELETE 트리거, CallableStatement,9개 질의, 권한·CSRF, 동시 반환 단일 성공을 포함합니다.

- 자동 결과: `target/surefire-reports/`
- 1만행 측정: `target/volume-result.json` (현재PC의 단일 측정)

## 다른 PC에서 준비

Oracle Database 18c 이상과 열린 PDB가 필요합니다. 관리자 OS 인증이 가능한 Windows Oracle 설치를 기준으로 합니다.

1. `scripts/setup-tools.ps1` — 공식 JDK21·Maven 다운로드 및 체크섬 검증
2. `scripts/setup-oracle.ps1` — 전용 앱·테스트 계정 생성 (기존 사용자·테이블 초기화 없음)
3. `scripts/test.ps1` — 실제 Oracle 테스트 및 JAR 생성
4. `scripts/start.ps1 -Port 8088` — PC내부에서 웹서버 실행

상세 매개변수는 실행 안내 문서를 참조하세요. DB 설정은 `.local/oracle.env`, 테스트 DB는 `.local/oracle-test.env`, 도구 경로는 `.local/tools.env`에 저장됩니다. `.local`과 `.tools`는 제출 ZIP에서 제외합니다. 새 PC에서는 설정 스크립트를 다시 실행하세요.

기존 PC의 XEPDB1은 프로젝트 시작 전부터 제한 모드였습니다. 기존 Oracle 설정을 바꾸지 않고 전용 두 계정에만 RESTRICTED SESSION 로그인 권한을 추가했습니다. 일반 계정에 DBA 권한을 부여하지 않았습니다.

서버 종료는 `서버_종료.cmd`입니다. 다른 프로그램을 종료하지 않도록 서버의 JAR 경로·실행 파일·시작 시간을 확인합니다.

## 공식 기술 문서

- [Spring Boot3.5시스템 요구사항](https://docs.spring.io/spring-boot/3.5/system-requirements.html)
- [Oracle JDBC 다운로드·지원DB](https://www.oracle.com/database/technologies/appdev/jdbc-downloads.html)
