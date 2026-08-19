-- Speeds up findAllByProject_IdAndDeletedFalse — your most common task query
CREATE INDEX idx_task_project_deleted ON task (project_id, deleted);

-- Speeds up "find all tasks assigned to this user" (a query you don't have yet,
-- but will almost certainly want soon — e.g. "my tasks" dashboard)
CREATE INDEX idx_task_assignee_lookup ON task_assignee (user_id);

-- Speeds up findByProject_IdAndUser_Id on ProjectMember — called on nearly every request
CREATE INDEX idx_project_member_lookup ON project_member (project_id, user_id);