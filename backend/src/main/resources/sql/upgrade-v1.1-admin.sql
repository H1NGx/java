USE emr;
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS admin_account (
    account_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    name VARCHAR(100) NOT NULL,
    login_status VARCHAR(20) DEFAULT '未登录'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO admin_account (account_id, username, password, name, login_status)
SELECT 1, 'admin', '123456',
       CONVERT(UNHEX('E7B3BBE7BB9FE7AEA1E79086E59198') USING utf8mb4),
       CONVERT(UNHEX('E69CAAE799BBE5BD95') USING utf8mb4)
WHERE NOT EXISTS (SELECT 1 FROM admin_account WHERE username = 'admin');

UPDATE admin_account
SET name = CONVERT(UNHEX('E7B3BBE7BB9FE7AEA1E79086E59198') USING utf8mb4),
    login_status = CONVERT(UNHEX('E69CAAE799BBE5BD95') USING utf8mb4)
WHERE username = 'admin';
