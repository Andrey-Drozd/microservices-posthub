CREATE TABLE posts (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    content VARCHAR(500) NOT NULL,
    created TIMESTAMP NOT NULL,
    updated TIMESTAMP NOT NULL,
    likes INTEGER NOT NULL DEFAULT 0,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    author_user_id INTEGER NOT NULL,
    created_by VARCHAR(50),
    UNIQUE (title)
);

CREATE INDEX idx_posts_author_user_id ON posts(author_user_id);
CREATE INDEX idx_posts_deleted ON posts(deleted);

INSERT INTO posts (title, content, created, updated, likes, deleted, author_user_id, created_by) VALUES
    ('First Post (post-service)',
     'This is content of the first post (post-service)',
     CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP,
     10,
     FALSE,
     1,
     'seed'),
    ('Second Post (post-service)',
     'This is content of the second post (post-service)',
     CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP,
     3,
     FALSE,
     1,
     'seed');
