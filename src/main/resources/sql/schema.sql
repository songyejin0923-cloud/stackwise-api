DROP TABLE IF EXISTS members;

CREATE TABLE members
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    email      VARCHAR(200) NOT NULL UNIQUE,
    age        INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT INTO members (name, email)
VALUES ('삼예진', 'three-yejin@test.com');

INSERT INTO members (name, email, age)
VALUES
    ('홍길동', 'hong@email.com', 25),
    ('김영희', 'kim@email.com', 20),
    ('이철수', 'lee@email.com', 22);

SELECT * FROM members;