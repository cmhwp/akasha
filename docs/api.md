# Akasha 知识库系统 - API 接口文档

> 基础路径: `/api`
> 认证方式: JWT Bearer Token (除登录/注册外，所有接口需在请求头携带 `Authorization: Bearer <token>`)

---

## 1. 认证模块 `/api/auth`

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/auth/login` | 用户登录 | 否 |
| POST | `/auth/register` | 用户注册 | 否 |
| GET | `/auth/me` | 获取当前用户信息 | 是 |
| PUT | `/auth/profile` | 更新个人资料 | 是 |
| PUT | `/auth/password` | 修改密码 | 是 |
| POST | `/auth/avatar` | 上传头像 | 是 |

### 1.1 用户登录
```
POST /api/auth/login
Content-Type: application/json

Request:
{
  "username": "string",
  "password": "string"
}

Response:
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": 1,
      "username": "admin",
      "nickname": "管理员",
      "email": "admin@example.com",
      "avatar": "https://..."
    }
  }
}
```

### 1.2 用户注册
```
POST /api/auth/register
Content-Type: application/json

Request:
{
  "username": "string",      // 必填，4-50字符
  "password": "string",      // 必填，6-50字符
  "nickname": "string",      // 可选
  "email": "string"          // 可选
}

Response:
{
  "code": 200,
  "data": {
    "id": 1,
    "username": "newuser",
    "nickname": "新用户",
    "email": null,
    "avatar": null
  }
}
```

### 1.3 更新个人资料
```
PUT /api/auth/profile
Content-Type: application/json

Request:
{
  "nickname": "string",      // 可选
  "email": "string",         // 可选
  "avatar": "string"         // 可选，头像URL
}
```

### 1.4 修改密码
```
PUT /api/auth/password
Content-Type: application/json

Request:
{
  "oldPassword": "string",
  "newPassword": "string"    // 6-50字符
}
```

### 1.5 上传头像
```
POST /api/auth/avatar
Content-Type: multipart/form-data

Request:
  file: <图片文件，最大5MB>

Response:
{
  "code": 200,
  "data": "https://minio.example.com/avatars/1/xxx.jpg"
}
```

---

## 2. 团队模块 `/api/teams`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/teams` | 创建团队 |
| GET | `/teams` | 获取我的团队列表 |
| GET | `/teams/{id}` | 获取团队详情 |
| PUT | `/teams/{id}` | 更新团队信息 |
| DELETE | `/teams/{id}` | 解散团队 |
| GET | `/teams/{id}/members` | 获取团队成员列表 |
| POST | `/teams/{id}/members` | 添加团队成员 |
| PUT | `/teams/{id}/members/{userId}` | 更新成员角色 |
| DELETE | `/teams/{id}/members/{userId}` | 移除成员 |

### 2.1 创建团队
```
POST /api/teams
Content-Type: application/json

Request:
{
  "name": "string",          // 必填
  "description": "string",   // 可选
  "avatar": "string"         // 可选
}
```

### 2.2 添加成员
```
POST /api/teams/{id}/members
Content-Type: application/json

Request:
{
  "username": "string",      // 用户名
  "role": "member"           // admin/member/guest
}
```

### 2.3 更新成员角色
```
PUT /api/teams/{id}/members/{userId}
Content-Type: application/json

Request:
{
  "role": "admin"            // owner/admin/member/guest
}
```

---

## 3. 知识库模块 `/api/kbs`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/kbs` | 创建知识库 |
| GET | `/kbs/team/{teamId}` | 获取团队下的知识库列表 |
| GET | `/kbs/{id}` | 获取知识库详情 |
| PUT | `/kbs/{id}` | 更新知识库 |
| DELETE | `/kbs/{id}` | 删除知识库 |

### 3.1 创建知识库
```
POST /api/kbs
Content-Type: application/json

Request:
{
  "teamId": 1,
  "name": "string",
  "description": "string",
  "visibility": 1            // 0-私有 1-团队可见 2-公开
}
```

---

## 4. 目录模块 `/api/catalog`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/kbs/{kbId}/catalog` | 获取目录树 |
| POST | `/kbs/{kbId}/catalog` | 创建目录/文档节点 |
| PUT | `/catalog/{id}` | 更新节点 |
| DELETE | `/catalog/{id}` | 删除节点 |
| PUT | `/catalog/{id}/move` | 移动节点 |
| PUT | `/kbs/{kbId}/catalog/sort` | 批量排序 |

### 4.1 创建目录/文档节点
```
POST /api/kbs/{kbId}/catalog
Content-Type: application/json

Request:
{
  "parentId": 0,             // 父目录ID，0为根目录
  "name": "string",
  "type": 0                  // 0-目录 1-文档引用
}
```

### 4.2 移动节点
```
PUT /api/catalog/{id}/move
Content-Type: application/json

Request:
{
  "targetParentId": 1,       // 目标父目录ID
  "targetIndex": 0           // 目标位置索引
}
```

### 4.3 批量排序
```
PUT /api/kbs/{kbId}/catalog/sort
Content-Type: application/json

Request:
[1, 3, 2, 5, 4]              // 排序后的目录ID数组
```

---

## 5. 文档模块 `/api/docs`

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/docs` | 创建文档 |
| GET | `/docs/{id}` | 获取文档元信息 |
| GET | `/docs/{id}/draft` | 获取草稿内容 |
| GET | `/docs/{id}/published` | 获取已发布内容 |
| PUT | `/docs/{id}/draft` | 保存草稿 |
| POST | `/docs/{id}/publish` | 发布文档 |
| DELETE | `/docs/{id}` | 删除文档 |
| GET | `/docs/{id}/attachments` | 获取附件列表 |
| POST | `/docs/{id}/attachments` | 上传附件 |
| DELETE | `/docs/attachments/{attachmentId}` | 删除附件 |

### 5.1 创建文档
```
POST /api/docs
Content-Type: application/json

Request:
{
  "kbId": 1,
  "title": "string",
  "content": "string",           // 可选，初始内容
  "parentCatalogId": 0           // 可选，父目录ID
}
```

### 5.2 保存草稿
```
PUT /api/docs/{id}/draft
Content-Type: application/json

Request:
{
  "title": "string",             // 可选
  "content": "string",           // 可选
  "version": 1                   // 必填，乐观锁版本号
}

Response:
{
  "code": 200,
  "data": {
    "id": 1,
    "version": 2,                // 新版本号
    ...
  }
}
```

### 5.3 上传附件
```
POST /api/docs/{id}/attachments
Content-Type: multipart/form-data

Request:
  file: <文件>

Response:
{
  "code": 200,
  "data": {
    "id": 1,
    "filename": "image.png",
    "fileSize": 102400,
    "mimeType": "image/png",
    "url": "https://..."
  }
}
```

---

## 6. 文档权限模块 `/api/docs/permissions`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/docs/{docId}/permissions` | 获取协作者列表 |
| POST | `/docs/{docId}/permissions` | 添加协作者 |
| PUT | `/docs/permissions/{permissionId}` | 更新权限 |
| DELETE | `/docs/permissions/{permissionId}` | 移除协作者 |

### 6.1 添加协作者
```
POST /api/docs/{docId}/permissions
Content-Type: application/json

Request:
{
  "username": "string",
  "permission": 2                // 1-只读 2-编辑 3-管理
}
```

### 6.2 更新权限
```
PUT /api/docs/permissions/{permissionId}?permission=2
```

---

## 7. 评论模块 `/api/comments`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/docs/{docId}/comments` | 获取评论列表 (树形) |
| POST | `/docs/{docId}/comments` | 发表评论 |
| PUT | `/comments/{commentId}` | 编辑评论 |
| DELETE | `/comments/{commentId}` | 删除评论 |

### 7.1 发表评论
```
POST /api/docs/{docId}/comments
Content-Type: application/json

Request:
{
  "content": "string",
  "parentId": 0,                 // 可选，回复的评论ID
  "quoteText": "string"          // 可选，引用的文档内容
}
```

---

## 8. 模板模块 `/api/templates`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/templates` | 获取模板列表 |
| GET | `/templates/{id}` | 获取模板内容 |
| POST | `/templates` | 创建用户模板 |
| POST | `/templates/{id}/create-doc` | 从模板创建文档 |
| DELETE | `/templates/{id}` | 删除模板 |

### 8.1 获取模板列表
```
GET /api/templates?category=meeting

Query Parameters:
  category: string (可选) - 模板分类
```

### 8.2 创建模板
```
POST /api/templates
Content-Type: application/json

Request:
{
  "name": "string",
  "description": "string",
  "content": "string",           // Markdown 内容
  "category": "meeting"          // 可选，分类
}
```

### 8.3 从模板创建文档
```
POST /api/templates/{id}/create-doc?kbId=1&parentCatalogId=0&title=新文档

Query Parameters:
  kbId: number (必填) - 目标知识库ID
  parentCatalogId: number (可选) - 父目录ID
  title: string (可选) - 文档标题，默认使用模板名称
```

---

## 9. 导出模块 `/api/docs/{id}/export`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/docs/{id}/export/markdown` | 导出 Markdown |
| GET | `/docs/{id}/export/pdf` | 导出 PDF |
| GET | `/docs/{id}/export/word` | 导出 Word |

> 响应类型为文件下载，Content-Disposition 包含文件名

---

## 10. 搜索模块 `/api/search`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/search` | 全文搜索 |

### 10.1 全文搜索
```
GET /api/search?q=关键词&kbId=1&teamId=1&status=1&page=1&size=20

Query Parameters:
  q: string - 搜索关键词
  kbId: number (可选) - 限定知识库
  teamId: number (可选) - 限定团队
  status: number (可选) - 文档状态 0-草稿 1-已发布
  page: number - 页码，默认 1
  size: number - 每页条数，默认 20

Response:
{
  "code": 200,
  "data": {
    "total": 100,
    "hits": [
      {
        "id": 1,
        "title": "文档标题",
        "highlight": "...包含<em>关键词</em>的内容...",
        "kbId": 1,
        "kbName": "知识库名称",
        "teamId": 1,
        "teamName": "团队名称",
        "status": 1,
        "creatorName": "作者",
        "createdAt": "2024-01-01T00:00:00",
        "score": 10.5
      }
    ]
  }
}
```

---

## 11. 协作状态模块 `/api/docs/{docId}/collab`

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/docs/{docId}/collab/online` | 获取在线用户列表 |
| GET | `/docs/{docId}/collab/status` | 获取协作状态 |
| POST | `/docs/{docId}/collab/handshake` | 按需协作握手（决定是否启用 WebSocket） |
| POST | `/v1/docs/{docId}/collab/handshake` | 同上（兼容路径） |

### 11.0 协作握手（On-Demand）
```
POST /api/docs/{docId}/collab/handshake

Response:
{
  "code": 200,
  "data": {
    "mode": "HTTP_SOLO"         // 或 "WS_COLLAB"
    // "wsUrl": "ws://host/ws"  // 当 mode=WS_COLLAB 时返回
  }
}
```

### 11.1 获取协作状态
```
GET /api/docs/{docId}/collab/status

Response:
{
  "code": 200,
  "data": {
    "onlineCount": 2,
    "useWebSocket": true,
    "collabMode": "websocket"    // "http" 或 "websocket"
  }
}
```

---

## 12. 管理后台模块 `/api/admin` (需要管理员权限)

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/admin/users` | 获取用户列表 (分页) |
| PUT | `/admin/users/{id}/status` | 更新用户状态 (启用/禁用) |
| PUT | `/admin/users/{id}/admin` | 设置/取消管理员 |
| DELETE | `/admin/users/{id}` | 删除用户 |

### 12.1 获取用户列表
```
GET /api/admin/users?page=1&size=20&keyword=test

Query Parameters:
  page: number - 页码，默认 1
  size: number - 每页条数，默认 20
  keyword: string (可选) - 搜索关键词 (用户名/昵称/邮箱)

Response:
{
  "code": 200,
  "data": {
    "total": 100,
    "pages": 5,
    "current": 1,
    "size": 20,
    "records": [
      {
        "id": 1,
        "username": "admin",
        "nickname": "管理员",
        "email": "admin@example.com",
        "avatar": "https://...",
        "status": 1,
        "isAdmin": 1,
        "createdAt": "2024-01-01T00:00:00"
      }
    ]
  }
}
```

### 12.2 更新用户状态
```
PUT /api/admin/users/{id}/status
Content-Type: application/json

Request:
{
  "status": 0                    // 0-禁用 1-启用
}
```

### 12.3 设置管理员
```
PUT /api/admin/users/{id}/admin
Content-Type: application/json

Request:
{
  "isAdmin": 1                   // 0-普通用户 1-管理员
}
```

---

## 13. WebSocket 协作端点

### 连接地址
```
ws://host:port/ws
```

### STOMP 消息格式

#### 13.1 加入文档协作
```
SEND /app/doc/{docId}/join
```

#### 13.2 离开文档协作
```
SEND /app/doc/{docId}/leave
```

#### 13.3 发送内容变更
```
SEND /app/doc/{docId}/content

{
  "content": "string",
  "version": 1
}
```

#### 13.4 发送光标位置
```
SEND /app/doc/{docId}/cursor

{
  "cursor": {
    "line": 10,
    "column": 5
  }
}
```

#### 13.5 发送选区范围
```
SEND /app/doc/{docId}/selection

{
  "selection": {
    "startLine": 10,
    "startColumn": 5,
    "endLine": 12,
    "endColumn": 20
  }
}
```

### 订阅频道

| 频道 | 说明 |
|------|------|
| `/topic/doc/{docId}` | 文档公共消息 (加入/离开通知) |
| `/topic/doc/{docId}/cursor` | 光标位置广播 |
| `/topic/doc/{docId}/selection` | 选区范围广播 |
| `/user/queue/doc/{docId}/sync` | 文档同步消息 (私有) |
| `/user/queue/doc/{docId}/content` | 内容变更消息 (私有) |

---

## 错误码说明

| 错误码 | 说明 |
|--------|------|
| 200 | 操作成功 |
| 500 | 操作失败 |
| 1001 | 未登录或 token 已过期 |
| 1002 | 没有权限访问 |
| 1003 | 用户名或密码错误 |
| 1004 | 用户不存在 |
| 1005 | 用户已被禁用 |
| 1006 | 用户名已存在 |
| 1007 | 邮箱已被注册 |
| 1008 | 密码错误 |
| 1009 | 需要管理员权限 |
| 1100 | 参数错误 |
| 1101 | 参数校验失败 |
| 1200 | 资源不存在 |
| 1201 | 资源冲突 |
| 1300 | 文档不存在 |
| 1301 | 文档版本冲突 |
| 1302 | 没有文档访问权限 |
| 1400 | 团队不存在 |
| 1401 | 您不是该团队成员 |
| 1402 | 没有团队操作权限 |
| 1500 | 知识库不存在 |
| 1501 | 没有知识库访问权限 |

---

## 统一响应格式

### 成功响应
```json
{
  "code": 200,
  "message": "操作成功",
  "data": { ... }
}
```

### 错误响应
```json
{
  "code": 1001,
  "message": "未登录或token已过期",
  "data": null
}
```

### 分页响应
```json
{
  "code": 200,
  "data": {
    "total": 100,
    "pages": 10,
    "current": 1,
    "size": 10,
    "records": [ ... ]
  }
}
```
