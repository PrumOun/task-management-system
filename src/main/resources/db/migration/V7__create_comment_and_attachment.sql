CREATE TABLE comment (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    message     VARCHAR(2000) NOT NULL,
    task_id     BIGINT        NOT NULL,
    user_id     BIGINT        NOT NULL,
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_comment_task FOREIGN KEY (task_id) REFERENCES task(id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES user(id) ON DELETE CASCADE
);

CREATE TABLE attachment (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    file_name        VARCHAR(255) NOT NULL,
    stored_file_name VARCHAR(255) NOT NULL,
    content_type     VARCHAR(100),
    file_size        BIGINT,
    task_id          BIGINT       NOT NULL,
    uploaded_by      BIGINT       NOT NULL,
    uploaded_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_attachment_task FOREIGN KEY (task_id) REFERENCES task(id) ON DELETE CASCADE,
    CONSTRAINT fk_attachment_uploader FOREIGN KEY (uploaded_by) REFERENCES user(id) ON DELETE CASCADE
);

CREATE INDEX idx_comment_task ON comment (task_id);
CREATE INDEX idx_attachment_task ON attachment (task_id);