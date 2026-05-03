-- JOIN 연습용 스키마
-- 실행 방법: docker exec -it Stackwise-Mysql mysql -u root -pverysecret stackwise-db

-- 기존 테이블 삭제 (의존성 순서 주의)
DROP TABLE IF EXISTS employees;
DROP TABLE IF EXISTS departments;

-- 부서 테이블
CREATE TABLE departments
(
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
);

-- 직원 테이블
CREATE TABLE employees
(
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    department_id BIGINT, -- NULL 허용 (부서 미배정 직원)
    manager_id    BIGINT, -- NULL 허용 (최고 관리자는 매니저 없음)
    salary        INT          NOT NULL DEFAULT 0,
    created_at    TIMESTAMP             DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_manager FOREIGN KEY (manager_id) REFERENCES employees (id)
);

-- 부서 데이터
INSERT INTO departments (id, name)
VALUES (1, '개발팀'),
       (2, '기획팀'),
       (3, '인사팀'),
       (4, '마케팅팀');
-- 소속 직원 없는 부서 (RIGHT JOIN 테스트용)

-- 직원 데이터
-- manager_id가 NULL인 경우: 최고 관리자 (CEO)
-- department_id가 NULL인 경우: 부서 미배정
INSERT INTO employees (id, name, department_id, manager_id, salary)
VALUES (1, '김대표', 1, NULL, 10000), -- CEO, 개발팀 소속, 매니저 없음
       (2, '이팀장', 1, 1, 8000),     -- 개발팀장, 김대표가 매니저
       (3, '박개발', 1, 2, 5000),     -- 개발팀원, 이팀장이 매니저
       (4, '최개발', 1, 2, 4500),     -- 개발팀원, 이팀장이 매니저
       (5, '정기획', 2, 1, 6000),     -- 기획팀, 김대표가 매니저
       (6, '한인사', 3, 1, 5500),     -- 인사팀, 김대표가 매니저
       (7, '신입사', NULL, NULL, 3000);
-- 부서 미배정, 매니저 미배정 (LEFT JOIN 테스트용)

-- 데이터 확인
SELECT '=== departments ===' AS '';
SELECT *
FROM departments;

SELECT '=== employees ===' AS '';
SELECT *
FROM employees;

-- JOIN 예제 쿼리들

-- 1. INNER JOIN: 직원 + 부서 (부서가 있는 직원만)
SELECT '=== INNER JOIN ===' AS '';
SELECT e.id, e.name AS employee_name, d.name AS department_name
FROM employees e
         INNER JOIN departments d ON e.department_id = d.id;

-- 2. LEFT JOIN: 모든 직원 + 부서 (부서 없는 직원도 포함)
SELECT '=== LEFT JOIN ===' AS '';
SELECT e.id, e.name AS employee_name, COALESCE(d.name, '미배정') AS department_name
FROM employees e
         LEFT JOIN departments d ON e.department_id = d.id;

-- 3. RIGHT JOIN: 모든 부서 + 직원 (직원 없는 부서도 포함)
SELECT '=== RIGHT JOIN ===' AS '';
SELECT d.name AS department_name, COALESCE(e.name, '없음') AS employee_name
FROM employees e
         RIGHT JOIN departments d ON e.department_id = d.id;

-- 4. SELF JOIN: 직원 + 매니저 이름
SELECT '=== SELF JOIN ===' AS '';
SELECT e.name                 AS employee_name,
       COALESCE(m.name, '없음') AS manager_name
FROM employees e
         LEFT JOIN employees m ON e.manager_id = m.id;

-- 5. 복합 JOIN: 직원 + 부서 + 매니저
SELECT '=== 복합 JOIN ===' AS '';
SELECT e.name                  AS employee_name,
       COALESCE(d.name, '미배정') AS department_name,
       COALESCE(m.name, '없음')  AS manager_name,
       e.salary
FROM employees e
         LEFT JOIN departments d ON e.department_id = d.id
         LEFT JOIN employees m ON e.manager_id = m.id
ORDER BY e.id;