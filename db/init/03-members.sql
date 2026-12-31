CREATE TABLE members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(191) NOT NULL,
    username_key VARCHAR(191) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    display_name VARCHAR(50) NOT NULL,
    password_hash VARCHAR(100) NULL,
    role VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    legacy_admin_key TINYINT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_member_username_key UNIQUE (username_key),
    CONSTRAINT uk_member_legacy_admin UNIQUE (legacy_admin_key),
    CONSTRAINT ck_member_role CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT ck_member_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_member_kind CHECK (
        (role = 'USER' AND legacy_admin_key IS NULL AND password_hash IS NOT NULL)
        OR (role = 'ADMIN' AND legacy_admin_key IS NOT NULL AND legacy_admin_key = 1
            AND password_hash IS NULL AND status = 'ACTIVE')
    ),
    INDEX ix_member_created (created_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
