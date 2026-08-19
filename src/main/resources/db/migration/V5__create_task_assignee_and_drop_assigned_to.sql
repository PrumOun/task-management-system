CREATE TABLE task_assignee (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    task_id     BIGINT   NOT NULL,
    user_id     BIGINT   NOT NULL,
    assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assignee_task FOREIGN KEY (task_id) REFERENCES task(id) ON DELETE CASCADE,
    CONSTRAINT fk_assignee_user FOREIGN KEY (user_id) REFERENCES user(id) ON DELETE CASCADE,
    CONSTRAINT uq_task_user UNIQUE (task_id, user_id)
);

ALTER TABLE task DROP FOREIGN KEY fk_task_assignee;
ALTER TABLE task DROP COLUMN assigned_to;