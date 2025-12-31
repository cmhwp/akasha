# Akasha 知识库系统 - 前端开发规划

> 版本: 1.0
> 技术栈: Vue 3 + TypeScript + Vite + Arco Design Vue + Pinia

---

## 一、项目概述

### 1.1 项目目标
构建一个对标语雀(Yuque)的企业级知识库前端系统，核心特性：
- 目录树与文档分离的结构化管理
- 草稿/发布双态文档管理
- 实时多人协作编辑
- 全文搜索与高亮
- 现代化的 Markdown 编辑体验

### 1.2 技术选型

| 模块 | 技术方案 | 版本 | 说明 |
|------|----------|------|------|
| 核心框架 | Vue 3 (Composition API) | ^3.5 | Script Setup 语法 |
| 构建工具 | Vite | ^7.x | 极速开发体验 |
| UI 组件库 | Arco Design Vue | ^2.x | 字节跳动出品，风格现代 |
| 状态管理 | Pinia | ^3.x | Vue 官方推荐 |
| 路由 | Vue Router | ^4.x | SPA 路由管理 |
| HTTP 请求 | Axios | ^1.x | 支持拦截器 |
| 编辑器 | Vditor | ^3.x | 所见即所得 Markdown |
| WebSocket | @stomp/stompjs | ^7.x | STOMP 协议客户端 |
| 工具库 | VueUse | ^10.x | 组合式工具函数 |
| 图标 | @arco-design/web-vue/icon | - | Arco 官方图标 |

---

## 二、目录结构设计

```
src/
├── api/                      # API 接口层
│   ├── request.ts            # Axios 封装 & 拦截器
│   ├── auth.ts               # 认证相关接口
│   ├── team.ts               # 团队管理接口
│   ├── kb.ts                 # 知识库接口
│   ├── catalog.ts            # 目录接口
│   ├── doc.ts                # 文档接口
│   ├── comment.ts            # 评论接口
│   ├── template.ts           # 模板接口
│   ├── search.ts             # 搜索接口
│   └── admin.ts              # 管理后台接口
│
├── assets/                   # 静态资源
│   ├── images/
│   ├── icons/
│   └── styles/
│       ├── variables.css     # CSS 变量 (主题色)
│       ├── global.css        # 全局样式
│       └── vditor.css        # 编辑器样式覆盖
│
├── components/               # 公共组件
│   ├── common/               # 通用组件
│   │   ├── AppLogo.vue
│   │   ├── UserAvatar.vue
│   │   ├── EmptyState.vue
│   │   └── ConfirmDialog.vue
│   ├── layout/               # 布局组件
│   │   ├── Navbar.vue        # 顶部导航栏
│   │   ├── Sidebar.vue       # 侧边栏容器
│   │   ├── TeamSwitcher.vue  # 团队切换器
│   │   └── UserDropdown.vue  # 用户下拉菜单
│   ├── editor/               # 编辑器相关
│   │   ├── VditorEditor.vue  # Vditor 封装
│   │   ├── EditorToolbar.vue # 自定义工具栏
│   │   └── CollabCursors.vue # 协作光标显示
│   ├── catalog/              # 目录树相关
│   │   ├── CatalogTree.vue   # 目录树组件
│   │   ├── CatalogNode.vue   # 目录节点
│   │   └── CatalogActions.vue# 目录操作菜单
│   ├── comment/              # 评论相关
│   │   ├── CommentList.vue   # 评论列表
│   │   ├── CommentItem.vue   # 评论项 (递归)
│   │   └── CommentForm.vue   # 评论输入框
│   └── search/               # 搜索相关
│       ├── SearchModal.vue   # 搜索弹窗
│       └── SearchResult.vue  # 搜索结果项
│
├── composables/              # 组合式函数 (Hooks)
│   ├── useAuth.ts            # 认证相关
│   ├── useTeam.ts            # 团队相关
│   ├── useKb.ts              # 知识库相关
│   ├── useCatalog.ts         # 目录树逻辑
│   ├── useDoc.ts             # 文档操作
│   ├── useEditor.ts          # 编辑器逻辑
│   ├── useWebSocket.ts       # WebSocket 封装
│   ├── useCollab.ts          # 协作逻辑
│   └── useSearch.ts          # 搜索逻辑
│
├── stores/                   # Pinia 状态管理
│   ├── user.ts               # 用户状态
│   ├── team.ts               # 团队状态
│   ├── kb.ts                 # 知识库状态
│   ├── doc.ts                # 当前文档状态
│   └── app.ts                # 应用全局状态
│
├── router/                   # 路由配置
│   ├── index.ts              # 路由入口
│   ├── routes.ts             # 路由定义
│   └── guards.ts             # 路由守卫
│
├── views/                    # 页面视图
│   ├── auth/                 # 认证页面
│   │   ├── Login.vue
│   │   └── Register.vue
│   ├── dashboard/            # 工作台
│   │   ├── Index.vue         # 工作台首页
│   │   ├── TeamList.vue      # 团队列表
│   │   └── RecentDocs.vue    # 最近文档
│   ├── team/                 # 团队管理
│   │   ├── TeamCreate.vue    # 创建团队
│   │   ├── TeamSettings.vue  # 团队设置
│   │   └── MemberManage.vue  # 成员管理
│   ├── kb/                   # 知识库
│   │   ├── KbIndex.vue       # 知识库首页 (三栏布局)
│   │   ├── KbSettings.vue    # 知识库设置
│   │   └── KbCreate.vue      # 创建知识库
│   ├── doc/                  # 文档页面
│   │   ├── DocView.vue       # 文档阅读
│   │   └── DocEdit.vue       # 文档编辑
│   ├── template/             # 模板管理
│   │   └── TemplateList.vue
│   ├── admin/                # 管理后台
│   │   ├── AdminLayout.vue
│   │   ├── UserManage.vue    # 用户管理
│   │   └── SystemStats.vue   # 系统统计
│   └── user/                 # 用户中心
│       ├── Profile.vue       # 个人资料
│       └── Settings.vue      # 账号设置
│
├── types/                    # TypeScript 类型定义
│   ├── api.d.ts              # API 响应类型
│   ├── user.d.ts
│   ├── team.d.ts
│   ├── kb.d.ts
│   ├── doc.d.ts
│   └── index.d.ts
│
├── utils/                    # 工具函数
│   ├── storage.ts            # LocalStorage 封装
│   ├── format.ts             # 格式化工具
│   ├── tree.ts               # 树形结构处理
│   └── constants.ts          # 常量定义
│
├── App.vue                   # 根组件
└── main.ts                   # 入口文件
```

---

## 三、开发阶段规划

### 阶段一：项目初始化与基础架构 (Sprint 1)

**目标**: 搭建项目骨架，完成基础配置

**任务清单**:

| 序号 | 任务 | 优先级 | 预估 |
|------|------|--------|------|
| 1.1 | 安装依赖 (Arco, Axios, VueUse, Vditor, STOMP) | P0 | 0.5h |
| 1.2 | 配置 Arco Design 按需引入 | P0 | 0.5h |
| 1.3 | 配置 CSS 主题变量 (云杉绿配色) | P0 | 1h |
| 1.4 | 封装 Axios (请求/响应拦截器, Token 注入) | P0 | 2h |
| 1.5 | 配置路由框架与守卫 | P0 | 1h |
| 1.6 | 配置 Pinia 存储结构 | P0 | 1h |
| 1.7 | 创建通用布局组件骨架 | P1 | 2h |

**交付物**:
- 项目可正常运行
- API 请求封装完成
- 路由守卫可拦截未登录请求

---

### 阶段二：认证模块 (Sprint 2)

**目标**: 完成登录注册流程

**任务清单**:

| 序号 | 任务 | 优先级 | API 对接 |
|------|------|--------|----------|
| 2.1 | 登录页面 UI | P0 | POST /auth/login |
| 2.2 | 注册页面 UI | P0 | POST /auth/register |
| 2.3 | Token 存储与自动刷新 | P0 | - |
| 2.4 | 用户状态管理 (Pinia) | P0 | GET /auth/me |
| 2.5 | 退出登录逻辑 | P0 | - |
| 2.6 | 个人资料编辑页 | P1 | PUT /auth/profile |
| 2.7 | 修改密码功能 | P1 | PUT /auth/password |
| 2.8 | 头像上传功能 | P1 | POST /auth/avatar |

**交付物**:
- 完整的登录注册流程
- Token 自动注入请求头
- 用户信息持久化

---

### 阶段三：团队与知识库管理 (Sprint 3)

**目标**: 团队 CRUD，知识库列表展示

**任务清单**:

| 序号 | 任务 | 优先级 | API 对接 |
|------|------|--------|----------|
| 3.1 | 工作台布局 (Dashboard Layout) | P0 | - |
| 3.2 | 团队列表展示 | P0 | GET /teams |
| 3.3 | 创建团队弹窗 | P0 | POST /teams |
| 3.4 | 团队切换器组件 | P0 | - |
| 3.5 | 知识库卡片列表 | P0 | GET /kbs/team/{teamId} |
| 3.6 | 创建知识库弹窗 | P0 | POST /kbs |
| 3.7 | 团队成员管理 | P1 | GET/POST/PUT/DELETE /teams/{id}/members |
| 3.8 | 团队设置页面 | P1 | PUT /teams/{id} |
| 3.9 | 知识库设置页面 | P1 | PUT /kbs/{id} |

**交付物**:
- 工作台首页
- 团队/知识库的完整 CRUD
- 成员角色管理

---

### 阶段四：目录树核心功能 (Sprint 4) ⭐ 核心

**目标**: 实现知识库左侧目录树

**任务清单**:

| 序号 | 任务 | 优先级 | API 对接 |
|------|------|--------|----------|
| 4.1 | 知识库三栏布局 (KbIndex.vue) | P0 | - |
| 4.2 | 目录树组件封装 (CatalogTree.vue) | P0 | GET /kbs/{kbId}/catalog |
| 4.3 | 树形数据格式转换 | P0 | - |
| 4.4 | 创建目录/文档节点 | P0 | POST /kbs/{kbId}/catalog |
| 4.5 | 重命名节点 | P0 | PUT /catalog/{id} |
| 4.6 | 删除节点 | P0 | DELETE /catalog/{id} |
| 4.7 | 拖拽排序实现 | P0 | PUT /catalog/{id}/move |
| 4.8 | 右键菜单 (新建/重命名/删除) | P1 | - |
| 4.9 | 目录折叠状态持久化 | P2 | LocalStorage |

**技术难点**:
```typescript
// 拖拽排序核心逻辑
const handleDrop = (data: DropData) => {
  const { dragNode, dropNode, dropPosition } = data
  const targetParentId = dropPosition === 0
    ? dropNode.id  // 拖入子级
    : dropNode.parentId  // 拖为兄弟
  const targetIndex = calculateIndex(dropPosition)

  await catalogApi.move(dragNode.id, { targetParentId, targetIndex })
  refreshTree()
}
```

**交付物**:
- 完整的目录树交互
- 拖拽排序功能
- 右键菜单操作

---

### 阶段五：文档编辑器集成 (Sprint 5) ⭐ 核心

**目标**: 集成 Vditor 编辑器，实现草稿保存与发布

**任务清单**:

| 序号 | 任务 | 优先级 | API 对接 |
|------|------|--------|----------|
| 5.1 | Vditor 组件封装 (VditorEditor.vue) | P0 | - |
| 5.2 | 加载草稿内容 | P0 | GET /docs/{id}/draft |
| 5.3 | 加载已发布内容 | P0 | GET /docs/{id}/published |
| 5.4 | 自动保存 (防抖 3s) | P0 | PUT /docs/{id}/draft |
| 5.5 | 手动保存 (Ctrl+S) | P0 | PUT /docs/{id}/draft |
| 5.6 | 版本冲突提示 | P0 | 处理 1301 错误码 |
| 5.7 | 发布文档 | P0 | POST /docs/{id}/publish |
| 5.8 | 图片/附件上传 | P0 | POST /docs/{id}/attachments |
| 5.9 | 附件列表管理 | P1 | GET/DELETE /attachments |
| 5.10 | 编辑/阅读模式切换 | P1 | - |

**Vditor 配置要点**:
```typescript
const vditor = new Vditor('vditor', {
  height: '100%',
  mode: 'ir', // 即时渲染模式
  upload: {
    url: '', // 不使用默认上传
    handler: async (files) => {
      // 自定义上传到 /docs/{id}/attachments
      const formData = new FormData()
      formData.append('file', files[0])
      const res = await docApi.uploadAttachment(docId, formData)
      return res.data.url
    }
  },
  after: () => {
    // 编辑器初始化完成后加载内容
    loadContent()
  }
})
```

**交付物**:
- 完整的文档编辑体验
- 自动保存与版本控制
- 图片上传功能

---

### 阶段六：评论与文档权限 (Sprint 6)

**目标**: 文档评论功能与协作权限

**任务清单**:

| 序号 | 任务 | 优先级 | API 对接 |
|------|------|--------|----------|
| 6.1 | 评论列表组件 (树形) | P0 | GET /docs/{docId}/comments |
| 6.2 | 发表评论 | P0 | POST /docs/{docId}/comments |
| 6.3 | 回复评论 | P0 | POST /comments (parentId) |
| 6.4 | 编辑/删除评论 | P1 | PUT/DELETE /comments/{id} |
| 6.5 | 划词评论 (quoteText) | P2 | - |
| 6.6 | 协作者列表 | P1 | GET /docs/{id}/permissions |
| 6.7 | 邀请协作者 | P1 | POST /docs/{id}/permissions |
| 6.8 | 修改权限等级 | P1 | PUT /permissions/{id} |
| 6.9 | 移除协作者 | P1 | DELETE /permissions/{id} |

**交付物**:
- 树形评论系统
- 文档协作权限管理

---

### 阶段七：搜索与导出 (Sprint 7)

**目标**: 全局搜索与文档导出

**任务清单**:

| 序号 | 任务 | 优先级 | API 对接 |
|------|------|--------|----------|
| 7.1 | 全局搜索弹窗 (Cmd+K) | P0 | GET /search |
| 7.2 | 搜索结果高亮显示 | P0 | - |
| 7.3 | 键盘导航 (上下选择, Enter跳转) | P1 | - |
| 7.4 | 搜索历史记录 | P2 | LocalStorage |
| 7.5 | 导出 Markdown | P1 | GET /docs/{id}/export/markdown |
| 7.6 | 导出 PDF | P1 | GET /docs/{id}/export/pdf |
| 7.7 | 导出 Word | P1 | GET /docs/{id}/export/word |

**交付物**:
- 全局搜索功能
- 多格式导出

---

### 阶段八：WebSocket 实时协作 (Sprint 8) ⭐ 高级

**目标**: 多人实时协作编辑

**任务清单**:

| 序号 | 任务 | 优先级 | WS 端点 |
|------|------|--------|---------|
| 8.1 | STOMP 客户端封装 | P0 | ws://host/ws |
| 8.2 | 连接鉴权 (Token in headers) | P0 | - |
| 8.3 | 进入文档加入协作 | P0 | /app/doc/{id}/join |
| 8.4 | 离开文档退出协作 | P0 | /app/doc/{id}/leave |
| 8.5 | 在线用户列表显示 | P0 | /topic/doc/{id} |
| 8.6 | 协作状态指示 | P0 | GET /collab/status |
| 8.7 | 光标位置同步 | P2 | /topic/doc/{id}/cursor |
| 8.8 | 内容变更同步 | P2 | /topic/doc/{id}/content |

**WebSocket 封装示例**:
```typescript
// composables/useWebSocket.ts
export function useWebSocket() {
  const client = new Client({
    brokerURL: `ws://${location.host}/ws`,
    connectHeaders: {
      Authorization: `Bearer ${getToken()}`
    },
    onConnect: () => {
      console.log('WebSocket connected')
    }
  })

  const joinDoc = (docId: number) => {
    client.publish({ destination: `/app/doc/${docId}/join` })
    client.subscribe(`/topic/doc/${docId}`, (msg) => {
      handleMessage(JSON.parse(msg.body))
    })
  }

  return { client, joinDoc }
}
```

**交付物**:
- 实时在线用户显示
- 协作模式自动升级

---

### 阶段九：模板与管理后台 (Sprint 9)

**目标**: 文档模板与管理员功能

**任务清单**:

| 序号 | 任务 | 优先级 | API 对接 |
|------|------|--------|----------|
| 9.1 | 模板列表页面 | P1 | GET /templates |
| 9.2 | 从模板创建文档 | P1 | POST /templates/{id}/create-doc |
| 9.3 | 保存为模板 | P2 | POST /templates |
| 9.4 | 管理后台布局 | P1 | - |
| 9.5 | 用户列表 (分页) | P1 | GET /admin/users |
| 9.6 | 禁用/启用用户 | P1 | PUT /admin/users/{id}/status |
| 9.7 | 设置管理员 | P1 | PUT /admin/users/{id}/admin |
| 9.8 | 删除用户 | P2 | DELETE /admin/users/{id} |

**交付物**:
- 模板系统
- 管理后台

---

### 阶段十：优化与完善 (Sprint 10)

**目标**: 性能优化、暗黑模式、响应式

**任务清单**:

| 序号 | 任务 | 优先级 |
|------|------|--------|
| 10.1 | 暗黑模式适配 | P1 |
| 10.2 | 移动端响应式 | P2 |
| 10.3 | 骨架屏加载 | P1 |
| 10.4 | 图片懒加载 | P2 |
| 10.5 | 路由懒加载 | P1 |
| 10.6 | 错误边界处理 | P1 |
| 10.7 | 国际化 (i18n) | P3 |
| 10.8 | 单元测试 | P2 |

---

## 四、页面路由规划

```typescript
const routes = [
  // 认证页面 (无需登录)
  { path: '/login', component: Login },
  { path: '/register', component: Register },

  // 需要登录的页面
  {
    path: '/',
    component: MainLayout,
    meta: { requiresAuth: true },
    children: [
      { path: '', redirect: '/dashboard' },
      { path: 'dashboard', component: Dashboard },

      // 团队
      { path: 'teams/create', component: TeamCreate },
      { path: 'teams/:teamId/settings', component: TeamSettings },
      { path: 'teams/:teamId/members', component: MemberManage },

      // 知识库
      { path: 'kb/create', component: KbCreate },
      { path: 'kb/:kbId', component: KbIndex },  // 三栏布局
      { path: 'kb/:kbId/settings', component: KbSettings },

      // 文档
      { path: 'doc/:docId', component: DocView },
      { path: 'doc/:docId/edit', component: DocEdit },

      // 用户
      { path: 'profile', component: Profile },
      { path: 'settings', component: Settings },

      // 模板
      { path: 'templates', component: TemplateList },
    ]
  },

  // 管理后台 (需要管理员)
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      { path: '', redirect: '/admin/users' },
      { path: 'users', component: UserManage },
      { path: 'stats', component: SystemStats },
    ]
  },

  // 404
  { path: '/:pathMatch(.*)*', component: NotFound }
]
```

---

## 五、状态管理设计 (Pinia)

### 5.1 用户状态 (user.ts)
```typescript
export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(null)
  const userInfo = ref<User | null>(null)
  const isAdmin = computed(() => userInfo.value?.isAdmin === 1)

  const login = async (credentials: LoginDTO) => { ... }
  const logout = () => { ... }
  const fetchUserInfo = async () => { ... }

  return { token, userInfo, isAdmin, login, logout, fetchUserInfo }
})
```

### 5.2 团队状态 (team.ts)
```typescript
export const useTeamStore = defineStore('team', () => {
  const teams = ref<Team[]>([])
  const currentTeamId = ref<number | null>(null)
  const currentTeam = computed(() =>
    teams.value.find(t => t.id === currentTeamId.value)
  )

  return { teams, currentTeamId, currentTeam }
})
```

### 5.3 知识库状态 (kb.ts)
```typescript
export const useKbStore = defineStore('kb', () => {
  const currentKbId = ref<number | null>(null)
  const catalog = ref<CatalogNode[]>([])
  const expandedKeys = ref<string[]>([])

  return { currentKbId, catalog, expandedKeys }
})
```

### 5.4 文档状态 (doc.ts)
```typescript
export const useDocStore = defineStore('doc', () => {
  const currentDoc = ref<Document | null>(null)
  const draftContent = ref<string>('')
  const version = ref<number>(1)
  const isDirty = ref<boolean>(false)
  const onlineUsers = ref<OnlineUser[]>([])

  return { currentDoc, draftContent, version, isDirty, onlineUsers }
})
```

---

## 六、关键组件设计

### 6.1 目录树组件 (CatalogTree.vue)
```vue
<template>
  <a-tree
    :data="treeData"
    :draggable="true"
    :selected-keys="selectedKeys"
    @select="handleSelect"
    @drop="handleDrop"
  >
    <template #title="{ node }">
      <div class="catalog-node">
        <component :is="node.type === 0 ? FolderIcon : FileIcon" />
        <span>{{ node.name }}</span>
      </div>
    </template>
    <template #extra="{ node }">
      <a-dropdown trigger="click">
        <icon-more />
        <template #content>
          <a-doption @click="handleRename(node)">重命名</a-doption>
          <a-doption @click="handleDelete(node)">删除</a-doption>
        </template>
      </a-dropdown>
    </template>
  </a-tree>
</template>
```

### 6.2 Vditor 编辑器封装 (VditorEditor.vue)
```vue
<template>
  <div ref="editorRef" class="vditor-container"></div>
</template>

<script setup lang="ts">
import Vditor from 'vditor'
import 'vditor/dist/index.css'

const props = defineProps<{
  docId: number
  mode: 'edit' | 'preview'
}>()

const emit = defineEmits<{
  save: [content: string]
  change: [content: string]
}>()

const editorRef = ref<HTMLElement>()
let vditor: Vditor | null = null

onMounted(() => {
  vditor = new Vditor(editorRef.value!, {
    height: '100%',
    mode: props.mode === 'edit' ? 'ir' : 'preview',
    input: (value) => emit('change', value),
    // ... 其他配置
  })
})

// Ctrl+S 保存
useEventListener('keydown', (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key === 's') {
    e.preventDefault()
    emit('save', vditor?.getValue() || '')
  }
})
</script>
```

---

## 七、接口约定

### 7.1 请求封装
```typescript
// api/request.ts
const request = axios.create({
  baseURL: '/api',
  timeout: 30000
})

// 请求拦截器 - 注入 Token
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器 - 统一错误处理
request.interceptors.response.use(
  (response) => response.data,
  (error) => {
    const code = error.response?.data?.code
    if (code === 1001) {
      // Token 过期，跳转登录
      router.push('/login')
    }
    Message.error(error.response?.data?.message || '请求失败')
    return Promise.reject(error)
  }
)
```

### 7.2 API 模块示例
```typescript
// api/doc.ts
export const docApi = {
  create: (data: CreateDocDTO) =>
    request.post<DocumentVO>('/docs', data),

  getDraft: (id: number) =>
    request.get<DocumentContentVO>(`/docs/${id}/draft`),

  saveDraft: (id: number, data: SaveDraftDTO) =>
    request.put<DocumentVO>(`/docs/${id}/draft`, data),

  publish: (id: number) =>
    request.post<DocumentVO>(`/docs/${id}/publish`),

  uploadAttachment: (id: number, file: FormData) =>
    request.post<AttachmentVO>(`/docs/${id}/attachments`, file)
}
```

---

## 八、开发规范

### 8.1 命名规范
- 组件: PascalCase (如 `CatalogTree.vue`)
- 组合式函数: camelCase + use 前缀 (如 `useCatalog.ts`)
- API 模块: camelCase + Api 后缀 (如 `docApi`)
- 常量: UPPER_SNAKE_CASE (如 `MAX_FILE_SIZE`)

### 8.2 Git 提交规范
```
feat: 新功能
fix: 修复 Bug
docs: 文档更新
style: 样式调整
refactor: 重构
perf: 性能优化
test: 测试
chore: 构建/工具
```

### 8.3 代码风格
- 使用 ESLint + Prettier
- Vue 组件使用 `<script setup>` 语法
- 优先使用 Composition API
- 类型定义使用 TypeScript interface

---

## 九、里程碑计划

| 阶段 | 内容 | 完成标准 |
|------|------|----------|
| M1 | 项目初始化 + 认证 | 可登录/注册 |
| M2 | 团队 + 知识库 | 可创建团队和知识库 |
| M3 | 目录树 | 目录拖拽排序正常 |
| M4 | 编辑器 | 文档保存/发布正常 |
| M5 | 评论 + 权限 | 评论和协作权限可用 |
| M6 | 搜索 + 导出 | 全局搜索可用 |
| M7 | WebSocket | 多人在线状态显示 |
| M8 | 模板 + 后台 | 管理功能完整 |
| M9 | 优化 + 测试 | 性能达标，主流程无 Bug |

---

## 十、风险与注意事项

1. **Vditor 图片上传**: 需要适配后端 API 返回格式
2. **目录树性能**: 大量节点时考虑虚拟滚动
3. **WebSocket 重连**: 实现自动重连与心跳机制
4. **版本冲突**: 前端需优雅处理 1301 错误码
5. **权限控制**: 前端路由守卫 + 按钮级权限隐藏
