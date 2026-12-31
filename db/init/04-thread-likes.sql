-- Apply after 03-members.sql. Existing 0/1-depth threads must pass preflight.
ALTER TABLE posts
    ADD COLUMN author_id BIGINT NULL,
    ADD CONSTRAINT fk_post_author FOREIGN KEY (author_id) REFERENCES members(id) ON DELETE RESTRICT;

ALTER TABLE comments
    ADD COLUMN author_id BIGINT NULL,
    ADD COLUMN depth TINYINT UNSIGNED NULL,
    ADD CONSTRAINT fk_comment_author FOREIGN KEY (author_id) REFERENCES members(id) ON DELETE RESTRICT;

UPDATE comments SET depth = CASE WHEN parent_id IS NULL THEN 0 ELSE 1 END WHERE depth IS NULL;
ALTER TABLE comments
    MODIFY COLUMN depth TINYINT UNSIGNED NOT NULL,
    ADD CONSTRAINT ck_comment_depth CHECK (
        depth BETWEEN 0 AND 5 AND
        ((parent_id IS NULL AND depth = 0) OR (parent_id IS NOT NULL AND depth BETWEEN 1 AND 5))
    );

CREATE TABLE post_likes (
    member_id BIGINT NOT NULL,
    post_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (member_id, post_id),
    INDEX ix_post_likes_target (post_id, member_id),
    CONSTRAINT fk_post_like_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE RESTRICT,
    CONSTRAINT fk_post_like_post FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE comment_likes (
    member_id BIGINT NOT NULL,
    comment_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (member_id, comment_id),
    INDEX ix_comment_likes_target (comment_id, member_id),
    CONSTRAINT fk_comment_like_member FOREIGN KEY (member_id) REFERENCES members(id) ON DELETE RESTRICT,
    CONSTRAINT fk_comment_like_comment FOREIGN KEY (comment_id) REFERENCES comments(id) ON DELETE CASCADE
) ENGINE=InnoDB;
