<template>
  <div class="not-found">
    <div class="not-found-code">404</div>
    <h1>页面不存在</h1>
    <p>抱歉，您访问的页面不存在或已被删除。</p>
    <div class="not-found-actions">
      <a-button type="primary" @click="$router.push('/app/spaces')">返回空间选择</a-button>
      <a-button @click="$router.back()">返回上一页</a-button>
    </div>
  </div>
</template>

<style scoped>
.not-found { display: flex; flex-direction: column; justify-content: center; align-items: center; min-height: 100vh; text-align: center; }
.not-found-code { font-size: 120px; font-weight: 700; color: var(--akasha-primary); opacity: 0.3; }
.not-found h1 { font-size: 24px; color: var(--akasha-text-title); margin: 16px 0 8px; }
.not-found p { color: var(--akasha-text-secondary); margin-bottom: 24px; }
.not-found-actions { display: flex; gap: 12px; }
</style>

