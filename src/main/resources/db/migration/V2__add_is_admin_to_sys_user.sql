SET @akasha_has_is_admin := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_user'
      AND COLUMN_NAME = 'is_admin'
);

SET @akasha_sql := IF(
    @akasha_has_is_admin = 0,
    'ALTER TABLE sys_user ADD COLUMN is_admin TINYINT DEFAULT 0 COMMENT ''0-user 1-admin''',
    'SELECT 1'
);

PREPARE akasha_stmt FROM @akasha_sql;
EXECUTE akasha_stmt;
DEALLOCATE PREPARE akasha_stmt;
