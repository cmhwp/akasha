# 数据库升级说明

## 背景

系统已新增 `sys_user.is_admin` 字段用于管理员权限判断。

## 自动升级（推荐）

项目已接入 Flyway，启动应用时会自动执行迁移脚本：

- `src/main/resources/db/migration/V2__add_is_admin_to_sys_user.sql`

如果你是已有库（非空库），会使用 `baseline-on-migrate` 进行基线化后再执行后续迁移。

## 手动升级（可选）

如果你不希望自动迁移，可自行执行：

```sql
ALTER TABLE sys_user ADD COLUMN is_admin TINYINT DEFAULT 0 COMMENT '0-user 1-admin';
```

