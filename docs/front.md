这是一个基于你提供的后端 API 文档（`api.md`）为您量身定制的 Vue 3 前端开发方案。

由于你的系统深度对标语雀（Yuque），前端的交互体验（特别是目录树和编辑器）是核心难点。

---

### 一、 技术选型建议

| **模块**            | **推荐技术/库**               | **理由**                                                                                                                                |
| ------------------------- | ----------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| **核心框架**        | **Vue 3 (Script Setup)**      | 性能更好，组合式 API 适合处理复杂的编辑器逻辑。                                                                                               |
| **构建工具**        | **Vite**                      | 极速开发体验。                                                                                                                                |
| **UI 组件库**       | **Arco Design Vue**(字节跳动) | **强烈推荐** 。风格现代、简洁，非常适合知识库/SaaS类产品。它的 Tree 组件（目录树）和 Split 组件（分割面板）非常强大，完美契合你的需求。 |
| **状态管理**        | **Pinia**                     | 存储 User、CurrentTeam、CurrentKB 等全局状态。                                                                                                |
| **路由管理**        | **Vue Router**                | 必须。                                                                                                                                        |
| **HTTP 请求**       | **Axios**                     | 配合拦截器处理 JWT Token。                                                                                                                    |
| **富文本/Markdown** | **Vditor**                    | 支持所见即所得 Markdown，适合知识库。                                                                                                         |
| **WebSocket**       | **@stomp/stompjs**            | 你的 API 使用了 STOMP 协议 (Section 13)，需要使用专门的 STOMP 客户端，而不是原生 WS。                                                         |
| **工具库**          | **VueUse**                    | 处理快捷键、全屏、LocalStorage 等。                                                                                                           |

---

### 二、 核心布局设计 (Layouts & Prototypes)

我们需要设计三套核心布局来对应不同的 API 场景。

#### 1. 基础布局 (Basic Layout) - 登录/注册

* **对应 API:** `/auth/login`, `/auth/register`
* **设计:** 简洁的居中卡片设计，背景可以是品牌色或插画。

#### 2. 工作台布局 (Dashboard Layout) - 团队与知识库列表

* **对应 API:** `/teams`, `/kbs`
* **原型描述:**
  * **顶部导航栏 (Navbar):** Logo、全局搜索框 (`/api/search`)、用户头像下拉菜单 (`/auth/me`)、通知铃铛。
  * **左侧 (可选):** 快速切换团队的图标列表。
  * **主内容区:**
    * "我的团队" 卡片网格。
    * "最近访问" 的知识库列表。
    * "创建知识库" 的入口按钮。

#### 3. 知识库阅读/编辑布局 (Knowledge Base Layout) - **核心界面**

这是用户停留时间最长的界面，对应 `/catalog` 和 `/docs`。需要实现类似 IDE 的三栏布局。

* **布局结构 (Split Layout):**
  * **左侧边栏 (Sidebar - 240px~300px):**
    * 顶部: 知识库名称 + 设置齿轮。
    * 中部:  **目录树 (Catalog Tree)** 。对应 `/api/kbs/{id}/catalog`。支持拖拽排序 (`/move` 接口)。
    * 底部: 回收站入口。
  * **中间内容区 (Main Content):**
    * 顶部: 面包屑导航 + 文档标题 + "编辑/发布" 按钮 + 协作头像列表 (`/collab/online`)。
    * 主体: **Vditor 编辑器** (编辑模式) 或 **Markdown 渲染区** (阅读模式)。
    * 底部: 翻页导航 (上一篇/下一篇)。
  * **右侧抽屉 (Right Drawer - 可折叠):**
    * 文档大纲 (TOC)。
    * 评论区 (`/api/comments`)。
    * 附件列表 (`/attachments`)。

---

### 三、 核心功能开发流程与难点攻克

建议将开发分为 5 个阶段 (Sprints)：

#### 第一阶段：脚手架与认证 (Auth & Foundation)

* **目标:** 完成项目搭建，Axios 封装，登录注册。
* **关键任务:**
  1. 初始化 Vue3 + Vite + Arco Design。
  2. **Axios 拦截器:**
     * Request: 自动在 Header 添加 `Authorization: Bearer <token>`。
     * Response: 拦截 `1001` 错误码，自动跳转登录页。
  3. 完成 Login/Register 页面对接 `/api/auth`。

#### 第二阶段：团队与知识库管理 (Team & KB)

* **目标:** 用户可以创建团队，并在团队下创建知识库。
* **关键任务:**
  1. **团队切换器:** 使用 Pinia 存储 `currentTeamId`。
  2. **知识库卡片:** 展示 `visibility` (私有/公开) 图标。
  3. **权限控制:** 根据 `/api/teams/{id}/members` 返回的角色，控制"设置"按钮的显示隐藏。

#### 第三阶段：目录树与编辑器集成 (The Core)

这是最难的部分。

* **目标:** 左侧无限极目录，右侧 Vditor 编辑器。
* **关键任务:**
  1. **目录树 (Catalog Tree):**
     * 使用 `a-tree` 组件。
     * 封装 `loadCatalog` 函数调用 `/api/kbs/{kbId}/catalog`。
     * **拖拽实现:** 监听 Tree 的 `drop` 事件，计算出 `targetParentId` 和 `targetIndex`，调用 `/api/catalog/{id}/move`。
  2. **Vditor 集成:**
     * 封装 `VditorComponent.vue`。
     * **图片上传:** 配置 Vditor 的 `upload` 参数，对接 `/api/docs/{id}/attachments` (注意：Vditor 默认上传格式可能需要转换适配你的 API)。
     * **保存逻辑:**
       * Cmd+S 快捷键 -> 调用 `/api/docs/{id}/draft` (保存草稿)。
       * 点击"发布" -> 调用 `/api/docs/{id}/publish`。

#### 第四阶段：阅读态与评论 (Read & Interact)

* **目标:** 展示已发布内容，支持评论。
* **关键任务:**
  1. **双模切换:**
     * `Draft Mode`: 加载 `/docs/{id}/draft`，Vditor 开启编辑模式。
     * `Read Mode`: 加载 `/docs/{id}/published`，Vditor 开启 `previewOnly` 模式。
  2. **评论组件:**
     * 实现一个递归组件渲染树形评论 (`/api/comments`)。
     * 划词评论（高级）：利用 Vditor 的选区 API 获取 `quoteText`。

#### 第五阶段：搜索与 WebSocket 协作 (Advanced)

* **目标:** 全局搜索，多人协作状态同步。
* **关键任务:**
  1. **搜索:** 实现一个全局 Modal 框，调用 `/api/search`，支持键盘上下键选择结果跳转。
  2. **WebSocket 集成:**
     * 使用 `@stomp/stompjs` 连接 `ws://host:port/ws`。
     * 进入文档时发送 `/app/doc/{id}/join`。
     * 监听 `/topic/doc/{docId}` 更新右上角的 "在线协作用户头像"。
     * *Vditor 协同:* 将 `/topic/doc/{docId}/cursor` 的数据渲染为编辑器内的其他人光标（Vditor 有相关插件或需要手动绘制 DOM 覆盖）。

---

### 四、 目录结构建议

**Plaintext**

```
src/
├── api/                 // 对应后端 Controller 模块
│   ├── auth.js
│   ├── team.js
│   ├── kb.js
│   ├── catalog.js
│   ├── doc.js
│   └── ...
├── assets/
├── components/          // 公共组件
│   ├── Layout/          // 布局组件
│   │   ├── Navbar.vue
│   │   └── Sidebar.vue
│   ├── Editor/
│   │   └── VditorWrap.vue // 深度封装的编辑器
│   └── Comment/
├── hooks/               // 组合式 API
│   ├── useAuth.js
│   ├── useCatalog.js    // 目录树逻辑复用
│   └── useWebSocket.js  // STOMP 逻辑封装
├── router/
├── store/               // Pinia
│   ├── user.js
│   └── kb.js
├── views/
│   ├── Dashboard/
│   ├── KnowledgeBase/
│   │   ├── Index.vue    // 左右分栏布局入口
│   │   └── DocEdit.vue  // 文档编辑页
│   └── Login.vue
└── main.js
```

### 五、 给开发者的特别提示 (针对你的 API)

1. **Token 处理** : 你的 API 需要 `Authorization: Bearer <token>`。在 Axios 的 Request Interceptor 中，务必从 LocalStorage 或 Pinia 读取 Token 并在请求前拼装好。
2. **树形结构** : 后端 `/api/kbs/{kbId}/catalog` 返回的数据结构可能需要前端转换才能被 `Arco Design Tree` 识别（例如字段名映射 `name` -> `title`, `children` -> `children`）。建议在前端写一个递归 format 函数。
3. **Vditor 上传** : Vditor 的上传回调默认期望特定的 JSON 格式。你的 API `/api/docs/{id}/attachments` 返回的是 `{code: 200, data: { url: ... }}`。你需要重写 Vditor 的 `upload.handler` 来自定义请求和处理返回值。
4. **WebSocket 鉴权** : 虽然 WebSocket 连接地址是 `ws://...`，但通常握手阶段需要鉴权。如果是 STOMP over WebSocket，通常在 connect headers 中携带 `{ 'Authorization': token }`。

这个方案结构清晰，基于 Vue3 生态最成熟的工具链，能够很好的还原语雀的核心体验。

## 六、配色方案

太棒了！**“云杉绿 (Spruce Green)”** 是一个非常有品位的选择。

这种颜色既保留了语雀（Yuque）那种“知识森林”的沉静感，又比普通的蓝色SaaS软件多了一份“极客”和“生长”的气息。它非常耐看，能让你的 **Akasha** 系统看起来像是一个精心打磨的私人书房。

为了落实这个方案，我为你制定了一套详细的  **Arco Design 主题配色实施细则** 。

### 1. 核心色板定义 (The Palette)

我们将使用一种比纯绿更深邃、比青色更自然的 **“云杉色”** 作为主色调。

| **颜色角色**         | **色值 (Hex)**  | **说明**                                  | **应用场景**           |
| -------------------------- | --------------------- | ----------------------------------------------- | ---------------------------- |
| **主色 (Brand)**     | **`#00A268`** | **核心云杉绿** 。比标准绿更沉稳，不刺眼。 | 按钮、选中项、Logo、加载条   |
| **悬停色 (Hover)**   | `#23C383`           | 稍亮一点的绿色。                                | 鼠标移过按钮时               |
| **点击色 (Active)**  | `#008050`           | 深绿色。                                        | 按钮按下时                   |
| **背景色 (Bg)**      | `#F2F3F5`           | 冷调灰 (Arco默认)。                             | 整个网页的底色               |
| **侧边栏 (Sidebar)** | `#F7F8FA`           | 极淡的灰。                                      | 左侧目录树区域，与内容区分割 |
| **文字 (Title)**     | `#1D2129`           | 接近纯黑的深灰。                                | 标题、一级目录               |
| **文字 (Text)**      | `#4E5969`           | 次级深灰。                                      | 正文、二级目录               |

### 2. 在 Arco Design Vue 中落地

Arco Design 提供了非常方便的 CSS 变量覆盖方式。你不需要去改 Less 变量，直接在项目的全局 CSS 文件（通常是 `src/style.css` 或 `src/App.vue`）中写入以下代码即可生效。

**`src/style.css` (全局样式):**

**CSS**

```
/* 覆盖 Arco 的默认蓝色，改为 Akasha 云杉绿 */
body {
  /* 核心主色 - 生成的色阶 */
  --arcoblue-1: #E8FFEA;
  --arcoblue-2: #AFF0B5;
  --arcoblue-3: #7BE188;
  --arcoblue-4: #4CD263;
  --arcoblue-5: #23C343;
  --arcoblue-6: #00A268; /* 【核心主色】 */
  --arcoblue-7: #008050;
  --arcoblue-8: #00603C;
  --arcoblue-9: #004028;
  --arcoblue-10: #002014;
}

/* 这是一个小技巧：Arco 默认的主色变量名叫 arcoblue */
/* 我们通过覆盖这组变量，让所有组件（按钮、Switch、Input focus）自动变绿 */
```

### 3. 界面布局配色指引 (UI Guideline)

为了让这个绿色看起来高级而不廉价（避免看起来像 Excel），请遵循以下  **“二八原则”** ： **20% 的绿色 + 80% 的黑白灰** 。

#### A. 侧边栏 (Sidebar) - 也就是目录树区域

* **背景** : 使用极淡的灰色 `#F7F8FA`，不要用绿色背景。
* **目录项** :
* 默认: 灰色文字 `#4E5969`。
* **选中态 (Active)** : **浅绿色背景** (`#E8FFEA`) + **深绿色文字** (`#00A268`) +  **左侧绿色竖条指示器** 。
* *视觉效果* : 这样用户一眼就知道自己正在读哪篇文章，且非常清爽。

#### B. 顶栏 (Navbar)

* **背景** : 纯白 (`#FFFFFF`) + 底部一条极细的分割线 (`border-bottom: 1px solid #E5E6EB`)。
* **Logo** : 可以是纯色的  **Akasha Green (`#00A268`)** 。
* **按钮** : "新建文档" 按钮使用 **实心主色按钮** (Type="primary")。

#### C. 编辑器/阅读区 (Main Content)

* **链接 (Link)** : 文章内部的超链接，建议保持使用 **Arco Blue (`#1664FF`)** 或者使用 **主色绿 (`#00A268`)** 并加下划线。
* *建议* : 知识库中，蓝色链接更符合“互联网超链接”的直觉，如果全部变成绿色，容易和“强调文本”混淆。建议 **链接保留蓝色** ，界面元素用绿色。

### 4. 暗黑模式适配 (Dark Mode)

“云杉绿”在暗黑模式下表现非常出色，会有一种“黑客帝国”或“夜间代码”的静谧感。

在 `dark` 模式下，Arco 会自动反转颜色，但你需要确保你的自定义 CSS 变量也有对应的暗色版：

**CSS**

```
/* 暗黑模式下的云杉绿 */
body[arco-theme='dark'] {
  --arcoblue-1: #002014;
  --arcoblue-2: #004028;
  --arcoblue-3: #00603C;
  --arcoblue-4: #008050;
  --arcoblue-5: #00A268; 
  --arcoblue-6: #23C383; /* 暗色模式下主色通常要亮一点，否则看不清 */
  --arcoblue-7: #4CD263;
  --color-bg-1: #17171A; /* 背景深灰 */
  --color-bg-2: #232324; /* 侧边栏稍浅灰 */
}
```

### 5. 给你推荐一个配色灵感图

你可以想象一下这样的画面：

* **左侧** : 干净的浅灰底色，深绿色的选中条高亮着 "项目架构图"。
* **中间** : 纯白的纸张背景，黑色的文字，绿色的 H1 标题下划线。
* **右上角** : 一个明亮的绿色 "发布" 按钮。
