-- Add review/publish workflow fields for user templates
ALTER TABLE doc_template
    ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT '0-draft 1-pending 2-approved 3-rejected' AFTER is_system,
    ADD COLUMN approved_by BIGINT NULL AFTER status,
    ADD COLUMN approved_at DATETIME NULL AFTER approved_by,
    ADD COLUMN reject_reason VARCHAR(500) NULL AFTER approved_at;

CREATE INDEX idx_template_status ON doc_template(status);

