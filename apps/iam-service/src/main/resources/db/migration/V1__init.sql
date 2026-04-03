CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(30) NOT NULL UNIQUE,
    password VARCHAR(80) NOT NULL,
    email VARCHAR(50) NOT NULL UNIQUE,
    created TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    registration_status VARCHAR(30) NOT NULL,
    last_login TIMESTAMP NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);

INSERT INTO users (username, password, email, created, updated, registration_status, last_login, deleted)
VALUES
    ('super_admin', '$2a$10$Vo30CzqTm6.kFBZao3ZDmOmlP4A4v5JOEJIOPjpGRKixxEamKkVyq', 'super_admin@gmail.com', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ACTIVE', CURRENT_TIMESTAMP, FALSE),
    ('admin',       '$2a$10$JbR98YoPo.YEEdKCphGjTOkj0BCNn1r34sPna6JgGTh0goiHsJjBy', 'admin@gmail.com',       CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ACTIVE', CURRENT_TIMESTAMP, FALSE),
    ('user',        '$2a$10$fEjyHRo1/7Qxm3qKtP2mSedcI4nFTTZVHCkXCLXbWlTVw2t8WzHTa', 'user@gmail.com',        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'ACTIVE', CURRENT_TIMESTAMP, FALSE);

CREATE TABLE roles (
    id SERIAL PRIMARY KEY,
    name VARCHAR(64) NOT NULL UNIQUE,
    user_system_role VARCHAR(64) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(50) NOT NULL
);

CREATE TABLE users_roles (
    user_id INTEGER NOT NULL,
    role_id INTEGER NOT NULL,
    PRIMARY KEY (user_id, role_id),
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
);

INSERT INTO roles (name, user_system_role, created_by)
VALUES
    ('SUPER_ADMIN', 'SUPER_ADMIN', 'SUPER_ADMIN'),
    ('ADMIN',       'ADMIN',       'SUPER_ADMIN'),
    ('USER',        'USER',        'SUPER_ADMIN');

INSERT INTO users_roles (user_id, role_id)
VALUES
    (
        (SELECT id FROM users WHERE username = 'super_admin'),
        (SELECT id FROM roles WHERE user_system_role = 'SUPER_ADMIN')
    ),
    (
        (SELECT id FROM users WHERE username = 'admin'),
        (SELECT id FROM roles WHERE user_system_role = 'ADMIN')
    ),
    (
        (SELECT id FROM users WHERE username = 'user'),
        (SELECT id FROM roles WHERE user_system_role = 'USER')
    );

CREATE TABLE refresh_token (
    id SERIAL PRIMARY KEY,
    token VARCHAR(255) NOT NULL UNIQUE,
    created TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_id INTEGER NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);
