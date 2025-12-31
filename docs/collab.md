# Collaboration (协作编辑)

## 模式

- `HTTP_SOLO`：单人编辑，不连接 WebSocket；自动保存走 HTTP `saveDraft`。
- `WS_COLLAB`：多人协作，启用 STOMP WebSocket：
  - 客户端发送内容快照到 `/app/doc/{docId}/content`
  - 服务端广播给其他协作者 `/user/queue/doc/{docId}/content`
  - 服务端 debounce 落库，并广播 `/user/queue/doc/{docId}/ack` 更新 `version`

## 冲突策略（当前实现）

当前协作属于“快照同步（last-write-wins）”模型：同时编辑同一位置时，后到达的内容会覆盖先到达的内容。

为避免“悄悄丢字”，前端在收到远端 `CONTENT` 且本地仍处于未保存状态时：

- 先把本地内容备份到 `sessionStorage`（key 形如 `akasha:doc:{docId}:conflict:{ts}`）
- 尝试把本地内容复制到剪贴板（失败则仅保留 sessionStorage 备份）
- 然后再应用远端内容

## 后续可增强方向

- 改为“patch 同步”（发送增量补丁），减少覆盖与网络开销
- 引入 CRDT/OT（更接近语雀/飞书文档的体验）
- 在 UI 上提供“冲突恢复”入口（列出 sessionStorage 备份并一键恢复/对比）
