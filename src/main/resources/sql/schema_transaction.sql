-- ========================================
-- 트랜잭션 연습용 스키마 (계좌 이체 예제)
-- ========================================

-- 기존 테이블 삭제 (필요시)
DROP TABLE IF EXISTS transfer_history;
DROP TABLE IF EXISTS accounts;

-- 계좌 테이블
CREATE TABLE accounts
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_name VARCHAR(100) NOT NULL,
    balance    BIGINT       NOT NULL DEFAULT 0,
    created_at TIMESTAMP             DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP             DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

--     CONSTRAINT chk_balance CHECK (balance >= 0), -- 잔액은 0 이상
    CONSTRAINT uk_owner_name UNIQUE (owner_name) -- 소유자 이름은 유일하게
);

-- 이체 내역 테이블
CREATE TABLE transfer_history
(
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    from_account_id BIGINT      NOT NULL,
    to_account_id   BIGINT      NOT NULL,
    amount          BIGINT      NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'SUCCESS', -- SUCCESS, FAILED
    created_at      TIMESTAMP            DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (from_account_id) REFERENCES accounts (id),
    FOREIGN KEY (to_account_id) REFERENCES accounts (id)
);

-- 샘플 계좌 데이터
INSERT INTO accounts (owner_name, balance)
VALUES ('홍길동', 100000), -- 10만원
       ('김영희', 50000),  -- 5만원
       ('이철수', 30000);
-- 3만원

-- 확인용 조회
SELECT *
FROM accounts;
