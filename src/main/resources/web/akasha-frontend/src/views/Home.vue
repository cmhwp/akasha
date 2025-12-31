<template>
  <div class="home">
    <div class="hero">
      <div class="hero-background"></div>
      <div class="hero-content">
        <div class="brand-logo">
          <icon-book class="brand-icon" />
          <span class="brand-text">Akasha</span>
        </div>
        <h1 class="title">一个面向团队协作的知识库系统</h1>
        <p class="subtitle">
          团队空间 · 知识库 · 目录树 · Markdown 编辑 · 草稿与发布 · 权限协作 · 搜索与导出
        </p>

        <a-space size="large" class="hero-actions">
          <a-button
            v-if="!userStore.isLoggedIn"
            type="primary"
            size="large"
            @click="router.push('/login')"
          >
            <template #icon><icon-user /></template>
            立即登录
          </a-button>
          <a-button
            v-if="!userStore.isLoggedIn"
            size="large"
            @click="router.push('/register')"
          >
            <template #icon><icon-user-add /></template>
            免费注册
          </a-button>

          <a-button
            v-else
            type="primary"
            size="large"
            @click="router.push(hasCurrentSpace ? '/app/dashboard' : '/app/spaces')"
          >
            <template #icon><icon-apps /></template>
            {{ hasCurrentSpace ? '进入控制台' : '选择空间' }}
          </a-button>
          <a-button
            v-if="userStore.isLoggedIn"
            size="large"
            @click="router.push('/app/spaces')"
          >
            <template #icon><icon-swap /></template>
            切换空间
          </a-button>
        </a-space>
      </div>
    </div>

    <div class="section features-section">
      <h2 class="section-title">
        <icon-fire class="title-icon" />
        核心功能
      </h2>
      <a-row :gutter="[24, 24]">
        <a-col :xs="24" :sm="12" :md="8">
          <div class="feature-card">
            <div class="feature-icon">
              <icon-user-group />
            </div>
            <h3 class="feature-title">空间（团队）</h3>
            <div class="feature-text">以空间为边界管理成员、权限与资源，支持团队协作与管理。</div>
          </div>
        </a-col>
        <a-col :xs="24" :sm="12" :md="8">
          <div class="feature-card">
            <div class="feature-icon">
              <icon-folder-add />
            </div>
            <h3 class="feature-title">知识库与目录树</h3>
            <div class="feature-text">结构化目录树管理文档，支持拖拽移动与排序。</div>
          </div>
        </a-col>
        <a-col :xs="24" :sm="12" :md="8">
          <div class="feature-card">
            <div class="feature-icon">
              <icon-edit />
            </div>
            <h3 class="feature-title">编辑与发布</h3>
            <div class="feature-text">草稿/发布双态，支持自动保存与版本冲突提示。</div>
          </div>
        </a-col>
        <a-col :xs="24" :sm="12" :md="8">
          <div class="feature-card">
            <div class="feature-icon">
              <icon-safe />
            </div>
            <h3 class="feature-title">权限协作</h3>
            <div class="feature-text">按文档邀请协作者并配置权限；多人编辑时按需启用协作模式。</div>
          </div>
        </a-col>
        <a-col :xs="24" :sm="12" :md="8">
          <div class="feature-card">
            <div class="feature-icon">
              <icon-search />
            </div>
            <h3 class="feature-title">搜索</h3>
            <div class="feature-text">全局搜索知识库与文档内容，支持高亮展示。</div>
          </div>
        </a-col>
        <a-col :xs="24" :sm="12" :md="8">
          <div class="feature-card">
            <div class="feature-icon">
              <icon-export />
            </div>
            <h3 class="feature-title">导出</h3>
            <div class="feature-text">支持导出 Markdown / PDF / Word，便于归档与分享。</div>
          </div>
        </a-col>
      </a-row>
    </div>

    <div class="section steps-section">
      <h2 class="section-title">
        <icon-thunderbolt class="title-icon" />
        快速开始
      </h2>
      <div class="steps-wrapper">
        <a-steps :current="userStore.isLoggedIn ? 1 : 0" line-less>
          <a-step>
            <template #icon><icon-user-add /></template>
            <template #title>注册/登录</template>
            <template #description>登录后将自动创建个人空间</template>
          </a-step>
          <a-step>
            <template #icon><icon-apps /></template>
            <template #title>选择空间</template>
            <template #description>进入空间后管理成员与知识库</template>
          </a-step>
          <a-step>
            <template #icon><icon-folder-add /></template>
            <template #title>创建知识库</template>
            <template #description>在空间内创建并管理知识库</template>
          </a-step>
          <a-step>
            <template #icon><icon-file-add /></template>
            <template #title>新建文档</template>
            <template #description>在目录树中创建文档并开始编写</template>
          </a-step>
        </a-steps>
      </div>
    </div>

    <div class="section scenarios-section">
      <h2 class="section-title">
        <icon-star class="title-icon" />
        适用场景
      </h2>
      <a-row :gutter="[24, 24]">
        <a-col :xs="24" :sm="12" :md="8">
          <div class="scenario-card">
            <div class="scenario-icon">
              <icon-archive />
            </div>
            <h3 class="scenario-title">团队知识沉淀</h3>
            <div class="scenario-text">把规范、方案、复盘与文档集中管理，减少碎片化与重复沟通。</div>
          </div>
        </a-col>
        <a-col :xs="24" :sm="12" :md="8">
          <div class="scenario-card">
            <div class="scenario-icon">
              <icon-relation />
            </div>
            <h3 class="scenario-title">项目协作与评审</h3>
            <div class="scenario-text">基于权限邀请协作者，支持草稿与发布，保障内容可追溯。</div>
          </div>
        </a-col>
        <a-col :xs="24" :sm="12" :md="8">
          <div class="scenario-card">
            <div class="scenario-icon">
              <icon-book />
            </div>
            <h3 class="scenario-title">个人空间管理</h3>
            <div class="scenario-text">注册后自动创建个人空间，支持独立知识库与长期笔记整理。</div>
          </div>
        </a-col>
      </a-row>
    </div>

    <div class="footer">
      <div class="footer-content">
        <div class="footer-brand">Akasha</div>
        <div class="footer-text">企业级知识库协作系统</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useTeamStore } from '@/stores/team'
import { computed } from 'vue'

const router = useRouter()
const userStore = useUserStore()
const teamStore = useTeamStore()

const hasCurrentSpace = computed(() => !!teamStore.currentTeamId)
</script>

<style scoped>
.home {
  min-height: 100vh;
  background: var(--akasha-bg-base);
}

/* Hero Section */
.hero {
  position: relative;
  padding: 100px 24px 80px;
  overflow: hidden;
  background: linear-gradient(135deg, rgba(0, 162, 104, 0.08) 0%, rgba(0, 162, 104, 0.02) 50%, transparent 100%);
}

.hero-background {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-image: radial-gradient(circle at 20% 50%, rgba(0, 162, 104, 0.1) 0%, transparent 50%),
    radial-gradient(circle at 80% 80%, rgba(0, 162, 104, 0.08) 0%, transparent 50%);
  pointer-events: none;
}

.hero-content {
  position: relative;
  max-width: 1100px;
  margin: 0 auto;
  text-align: center;
}

.brand-logo {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 24px;
  padding: 8px 20px;
  background: var(--akasha-bg-card);
  border-radius: 50px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
  transition: transform 0.3s ease;
}

.brand-logo:hover {
  transform: translateY(-2px);
}

.brand-icon {
  font-size: 28px;
  color: var(--akasha-primary);
}

.brand-text {
  font-size: 24px;
  font-weight: 700;
  color: var(--akasha-primary);
  letter-spacing: 0.5px;
}

.title {
  margin: 0 0 20px;
  font-size: 48px;
  font-weight: 700;
  line-height: 1.3;
  color: var(--akasha-text-title);
  background: linear-gradient(135deg, var(--akasha-text-title) 0%, var(--akasha-primary) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.subtitle {
  margin: 0 0 40px;
  color: var(--akasha-text-secondary);
  font-size: 18px;
  line-height: 1.8;
  max-width: 800px;
  margin-left: auto;
  margin-right: auto;
}

.hero-actions {
  justify-content: center;
}

/* Section */
.section {
  max-width: 1100px;
  margin: 0 auto;
  padding: 60px 24px;
}

.section-title {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin: 0 0 48px;
  font-size: 32px;
  font-weight: 600;
  color: var(--akasha-text-title);
  text-align: center;
}

.title-icon {
  font-size: 32px;
  color: var(--akasha-primary);
}

/* Feature Cards */
.features-section {
  background: var(--akasha-bg-content);
}

.feature-card {
  height: 100%;
  padding: 32px 24px;
  background: var(--akasha-bg-card);
  border-radius: 12px;
  border: 1px solid var(--akasha-border-light);
  transition: all 0.3s ease;
  cursor: default;
}

.feature-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 12px 28px rgba(0, 162, 104, 0.12);
  border-color: var(--akasha-primary);
}

.feature-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  margin-bottom: 20px;
  background: linear-gradient(135deg, rgba(0, 162, 104, 0.1), rgba(0, 162, 104, 0.05));
  border-radius: 12px;
  font-size: 28px;
  color: var(--akasha-primary);
  transition: all 0.3s ease;
}

.feature-card:hover .feature-icon {
  transform: scale(1.1);
  background: linear-gradient(135deg, var(--akasha-primary), rgba(0, 162, 104, 0.8));
  color: white;
}

.feature-title {
  margin: 0 0 12px;
  font-size: 18px;
  font-weight: 600;
  color: var(--akasha-text-title);
}

.feature-text {
  margin: 0;
  color: var(--akasha-text-secondary);
  line-height: 1.7;
  font-size: 14px;
}

/* Steps Section */
.steps-section {
  background: linear-gradient(
    to bottom,
    var(--akasha-bg-base) 0%,
    rgba(0, 162, 104, 0.02) 50%,
    var(--akasha-bg-base) 100%
  );
}

.steps-wrapper {
  max-width: 900px;
  margin: 0 auto;
  padding: 40px;
  background: var(--akasha-bg-card);
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
}

/* Scenario Cards */
.scenarios-section {
  background: var(--akasha-bg-content);
}

.scenario-card {
  height: 100%;
  padding: 32px 24px;
  background: var(--akasha-bg-card);
  border-radius: 12px;
  border: 2px solid transparent;
  transition: all 0.3s ease;
  cursor: default;
  text-align: center;
}

.scenario-card:hover {
  border-color: var(--akasha-primary);
  box-shadow: 0 8px 24px rgba(0, 162, 104, 0.15);
}

.scenario-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  margin: 0 auto 20px;
  background: linear-gradient(135deg, var(--akasha-primary), rgba(0, 162, 104, 0.7));
  border-radius: 50%;
  font-size: 32px;
  color: white;
  transition: all 0.3s ease;
}

.scenario-card:hover .scenario-icon {
  transform: rotate(10deg) scale(1.1);
}

.scenario-title {
  margin: 0 0 12px;
  font-size: 18px;
  font-weight: 600;
  color: var(--akasha-text-title);
}

.scenario-text {
  margin: 0;
  color: var(--akasha-text-secondary);
  line-height: 1.7;
  font-size: 14px;
}

/* Footer */
.footer {
  padding: 48px 24px;
  background: linear-gradient(135deg, rgba(0, 162, 104, 0.05), transparent);
  border-top: 1px solid var(--akasha-border-light);
}

.footer-content {
  max-width: 1100px;
  margin: 0 auto;
  text-align: center;
}

.footer-brand {
  font-size: 24px;
  font-weight: 700;
  color: var(--akasha-primary);
  margin-bottom: 8px;
}

.footer-text {
  font-size: 14px;
  color: var(--akasha-text-secondary);
}

/* Responsive */
@media (max-width: 768px) {
  .hero {
    padding: 60px 20px 50px;
  }

  .title {
    font-size: 32px;
  }

  .subtitle {
    font-size: 16px;
  }

  .section {
    padding: 40px 20px;
  }

  .section-title {
    font-size: 24px;
    margin-bottom: 32px;
  }

  .steps-wrapper {
    padding: 24px;
  }

  .feature-card,
  .scenario-card {
    padding: 24px 20px;
  }
}

@media (max-width: 576px) {
  .hero-actions {
    flex-direction: column;
    width: 100%;
  }

  .hero-actions :deep(.arco-btn) {
    width: 100%;
  }
}
</style>
