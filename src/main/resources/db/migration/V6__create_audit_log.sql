-- Audit log table
CREATE TABLE audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    team_id BIGINT NOT NULL,
    kb_id BIGINT,
    doc_id BIGINT,
    actor_user_id BIGINT NOT NULL,
    target_user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    detail TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_team_created (team_id, created_at),
    INDEX idx_kb_created (kb_id, created_at),
    INDEX idx_doc_created (doc_id, created_at),
    INDEX idx_actor_created (actor_user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

