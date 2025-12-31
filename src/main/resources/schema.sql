-- Akasha Knowledge Base System - Database Schema
-- MySQL 8.0+

DROP DATABASE IF EXISTS akasha;
-- Create database
CREATE DATABASE IF NOT EXISTS akasha DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE akasha;

-- =============================================
-- User & Team Module
-- =============================================

-- User table
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(100),
    email VARCHAR(100),
    avatar VARCHAR(500),
    is_admin TINYINT DEFAULT 0 COMMENT '0-user 1-admin',
    status TINYINT DEFAULT 1 COMMENT '0-disabled 1-enabled',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Team table
CREATE TABLE team (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    owner_id BIGINT NOT NULL,
    avatar VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_owner (owner_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Team member table (RBAC - team level roles)
CREATE TABLE team_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    team_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL COMMENT 'owner/admin/member/guest',
    joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_team_user (team_id, user_id),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================
-- Knowledge Base & Catalog Module
-- =============================================

-- Knowledge base table
CREATE TABLE knowledge_base (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    team_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    visibility TINYINT DEFAULT 0 COMMENT '0-private 1-team 2-public',
    created_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_team (team_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Catalog tree table (structured - separated from documents)
CREATE TABLE catalog (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    kb_id BIGINT NOT NULL COMMENT 'Knowledge base ID',
    parent_id BIGINT DEFAULT 0 COMMENT 'Parent directory ID, 0 for root',
    name VARCHAR(200) NOT NULL,
    type TINYINT NOT NULL COMMENT '0-directory 1-document reference',
    doc_id BIGINT COMMENT 'Associated document ID (when type=1)',
    sort_order INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_kb_parent (kb_id, parent_id),
    INDEX idx_doc (doc_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================
-- Document Module (Read-Write Separation)
-- =============================================

-- Document table (metadata)
CREATE TABLE document (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    kb_id BIGINT NOT NULL,
    title VARCHAR(500) NOT NULL,

    -- Draft state (stored in MinIO)
    draft_content_key VARCHAR(500) COMMENT 'MinIO key for draft content',
    draft_updated_at DATETIME,
    draft_updated_by BIGINT,

    -- Published state (stored in MinIO)
    published_content_key VARCHAR(500) COMMENT 'MinIO key for published content',
    published_at DATETIME,
    published_by BIGINT,

    -- Optimistic lock version (for collaboration conflict detection)
    version INT DEFAULT 1,

    -- Collaboration state
    collab_mode TINYINT DEFAULT 0 COMMENT '0-HTTP optimistic lock 1-WebSocket realtime',

    status TINYINT DEFAULT 0 COMMENT '0-draft 1-published 2-archived',
    word_count INT DEFAULT 0,
    created_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,

    INDEX idx_kb_status (kb_id, status),
    INDEX idx_created_by (created_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Attachment table
CREATE TABLE attachment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    doc_id BIGINT NOT NULL,
    filename VARCHAR(500) NOT NULL,
    minio_key VARCHAR(500) NOT NULL,
    file_size BIGINT,
    mime_type VARCHAR(100),
    created_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_doc (doc_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================
-- Permission Module (ACL - Document Level)
-- =============================================

-- Document permission table (ACL single document invitation)
CREATE TABLE doc_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    doc_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    permission TINYINT NOT NULL COMMENT '1-read 2-edit 3-manage',
    invited_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_doc_user (doc_id, user_id),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================
-- Comment Module
-- =============================================

-- Document comment table
CREATE TABLE doc_comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    doc_id BIGINT NOT NULL,
    parent_id BIGINT DEFAULT 0 COMMENT 'Parent comment ID, 0 for top-level',
    content TEXT NOT NULL,
    quote_text VARCHAR(500) COMMENT 'Quoted document content (for selection comments)',
    created_by BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_doc (doc_id),
    INDEX idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================
-- Template Module
-- =============================================

-- Template category table
CREATE TABLE template_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(200),
    sort_order INT DEFAULT 0,
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Document template table
CREATE TABLE doc_template (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    content_key VARCHAR(500) NOT NULL COMMENT 'MinIO key for template content',
    category VARCHAR(50) COMMENT 'Template category: meeting/tech/report etc.',
    cover_url VARCHAR(500) COMMENT 'Template cover image',
    is_system TINYINT DEFAULT 0 COMMENT '0-user template 1-system template',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '0-draft 1-pending 2-approved 3-rejected',
    approved_by BIGINT,
    approved_at DATETIME,
    reject_reason VARCHAR(500),
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted TINYINT DEFAULT 0,
    INDEX idx_category (category),
    INDEX idx_system (is_system),
    INDEX idx_template_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =============================================
-- Audit Log
-- =============================================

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
