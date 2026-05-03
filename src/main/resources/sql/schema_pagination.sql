-- ========================================
-- Pagination 성능 테스트용 스키마 (100만건 대용량 데이터)
-- ========================================
-- 목적: Offset vs Cursor Pagination 성능 차이를 체감하기 위한 대용량 데이터
--
-- 주의: 100만건 INSERT는 약 1~3분 소요될 수 있습니다.
--
-- 실행 방법:
-- 1. MySQL 접속: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db
-- 2. 이 파일 내용을 복사하여 실행
-- ========================================

-- 기존 테이블 삭제
DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS departments;

-- 부서 테이블
CREATE TABLE departments
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 직원 테이블 (100만건 저장 예정)
CREATE TABLE employees
(
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    department_id BIGINT,
    manager_id    BIGINT,
    salary        INT          NOT NULL,
    email         VARCHAR(200),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    INDEX         idx_salary (salary),         -- salary 정렬용 인덱스
    INDEX         idx_created_at (created_at), -- created_at 정렬용 인덱스
    INDEX         idx_salary_id (salary, id),  -- Seek Method용 복합 인덱스

    FOREIGN KEY (department_id) REFERENCES departments (id),
    FOREIGN KEY (manager_id) REFERENCES employees (id)
);

-- 부서 데이터 (10개)
INSERT INTO departments (name)
VALUES ('개발팀'),
       ('기획팀'),
       ('디자인팀'),
       ('마케팅팀'),
       ('인사팀'),
       ('재무팀'),
       ('영업팀'),
       ('고객지원팀'),
       ('QA팀'),
       ('DevOps팀');

-- ========================================
-- 100만건 대용량 데이터 삽입
-- ========================================
-- 트랜잭션과 배치 INSERT로 성능 최적화

-- autocommit 비활성화 (성능 향상)
SET
autocommit = 0;
SET
unique_checks = 0;
SET
foreign_key_checks = 0;

-- 트랜잭션 시작
START TRANSACTION;

-- 프로시저로 100만건 삽입
DELIMITER
//

DROP PROCEDURE IF EXISTS insert_employees//

CREATE PROCEDURE insert_employees()
BEGIN
    DECLARE
i INT DEFAULT 1;
    DECLARE
batch_size INT DEFAULT 10000;
    DECLARE
total_rows INT DEFAULT 1000000;
    DECLARE
dept_id INT;
    DECLARE
mgr_id BIGINT;
    DECLARE
emp_salary INT;
    DECLARE
emp_name VARCHAR(100);
    DECLARE
emp_email VARCHAR(200);

    -- 첫 번째 직원 (매니저 없음)
INSERT INTO employees (name, department_id, manager_id, salary, email)
VALUES ('CEO_김대표', 1, NULL, 10000000, 'ceo@company.com');

SET
i = 2;

    WHILE
i <= total_rows DO
        -- 부서 랜덤 (1~10)
        SET dept_id = FLOOR(1 + RAND() * 10);

        -- 매니저 랜덤 (이전 직원 중 선택, 10% 확률로 NULL)
        IF
RAND() < 0.1 OR i < 10 THEN
            SET mgr_id = NULL;
ELSE
            SET mgr_id = FLOOR(1 + RAND() * (i - 1));
END IF;

        -- 급여 랜덤 (3000만원 ~ 1억원, 일부 중복값 발생하도록)
        -- Seek Method 테스트를 위해 의도적으로 중복 급여 생성
        SET
emp_salary = FLOOR(30000000 + RAND() * 70000000);
        SET
emp_salary = FLOOR(emp_salary / 100000) * 100000; -- 10만원 단위로 반올림

        -- 이름 생성
        SET
emp_name = CONCAT('직원_', LPAD(i, 7, '0'));
        SET
emp_email = CONCAT('emp', i, '@company.com');

INSERT INTO employees (name, department_id, manager_id, salary, email)
VALUES (emp_name, dept_id, mgr_id, emp_salary, emp_email);

-- 10,000건마다 진행상황 출력 및 커밋
IF
i % batch_size = 0 THEN
            COMMIT;
START TRANSACTION;
SELECT CONCAT('진행중: ', i, ' / ', total_rows, ' (', ROUND(i / total_rows * 100, 1), '%)') AS progress;
END IF;

        SET
i = i + 1;
END WHILE;

COMMIT;
END
//

DELIMITER ;

-- 프로시저 실행 (약 1~3분 소요)
CALL insert_employees();

-- 프로시저 삭제
DROP PROCEDURE IF EXISTS insert_employees;

-- 설정 복원
SET
autocommit = 1;
SET
unique_checks = 1;
SET
foreign_key_checks = 1;

-- ========================================
-- 데이터 확인
-- ========================================
SELECT '=== 데이터 생성 완료 ===' AS message;
SELECT COUNT(*) AS total_employees
FROM employees;
SELECT COUNT(*) AS total_departments
FROM departments;

-- 급여 분포 확인 (Seek Method 테스트용)
SELECT FLOOR(salary / 10000000) * 1000 AS salary_range_만원,
       COUNT(*) AS count
FROM employees
GROUP BY 1
ORDER BY salary_range_만원;

-- 샘플 데이터 확인
SELECT *
FROM employees
ORDER BY id LIMIT 10;
SELECT *
FROM employees
ORDER BY id DESC LIMIT 10;

-- ========================================
-- 성능 테스트 쿼리 예시
-- ========================================
-- 아래 쿼리들로 Offset vs Cursor 성능 차이를 직접 체감해보세요!

-- [Offset - 느림] 90만번째부터 10개 조회
-- SELECT * FROM employees ORDER BY id LIMIT 10 OFFSET 900000;

-- [Cursor - 빠름] ID 900000 이후 10개 조회
-- SELECT * FROM employees WHERE id > 900000 ORDER BY id LIMIT 10;

-- [Seek Method] 급여 5000만원, ID 500000 이후 데이터
-- SELECT * FROM employees
-- WHERE (salary < 50000000) OR (salary = 50000000 AND id > 500000)
-- ORDER BY salary DESC, id ASC
-- LIMIT 10;

-- ========================================
-- EXPLAIN 실행 계획 비교 (인덱스 유무 차이)
-- ========================================
-- Seek Method가 빠르려면 복합 인덱스가 필수입니다.
-- 아래 쿼리로 인덱스 유무에 따른 실행 계획 차이를 확인해보세요.

-- 1) 현재 인덱스 확인
-- SHOW INDEX FROM employees;

-- 2) 인덱스 있을 때 실행 계획 (idx_salary_id 사용)
-- EXPLAIN SELECT * FROM employees
-- WHERE (salary < 50000000) OR (salary = 50000000 AND id > 500000)
-- ORDER BY salary DESC, id ASC
-- LIMIT 10;
-- → type: range, key: idx_salary_id (인덱스 사용!)

-- 3) 인덱스 삭제 후 비교 (테스트용 - 삭제 후 재생성 필수!)
-- DROP INDEX idx_salary_id ON employees;
--
-- EXPLAIN SELECT * FROM employees
-- WHERE (salary < 50000000) OR (salary = 50000000 AND id > 500000)
-- ORDER BY salary DESC, id ASC
-- LIMIT 10;
-- → type: ALL, key: NULL (풀스캔! 느림)
--
-- 인덱스 재생성 (반드시 실행!)
-- CREATE INDEX idx_salary_id ON employees(salary, id);

-- ========================================
-- 실행 계획 해석
-- ========================================
-- | 항목 | 인덱스 있음 | 인덱스 없음 |
-- |------|-------------|-------------|
-- | type | range       | ALL         |
-- | key  | idx_salary_id | NULL      |
-- | rows | ~10         | ~1,000,000  |
-- | Extra| Using index | Using filesort |
--
-- type 값 의미:
-- - ALL: 테이블 풀스캔 (최악)
-- - index: 인덱스 풀스캔
-- - range: 인덱스 범위 스캔 (좋음)
-- - ref: 인덱스를 사용한 동등 조건
-- - const: 상수 (최고)
