<template>
  <div class="dashboard">
    <div class="dashboard-header">
      <div>
        <h1>{{ currentSpace?.name ? `${currentSpace.name} · 控制台` : '控制台' }}</h1>
        <p>欢迎回来，{{ nickname }}</p>
      </div>
      <a-space>
        <a-button v-if="currentSpaceId" @click="router.push('/app/spaces')">切换空间</a-button>
        <a-button v-else type="primary" @click="router.push('/app/spaces')">选择空间</a-button>
      </a-space>
    </div>

    <a-empty v-if="!currentSpaceId" description="请先选择一个空间">
      <a-button type="primary" @click="router.push('/app/spaces')">去选择</a-button>
    </a-empty>

    <template v-else>
      <div class="quick-actions">
        <a-tooltip content="guest 角色无权限创建知识库" :disabled="canCreateKb">
          <a-card class="action-card" :hoverable="canCreateKb" :class="{ disabled: !canCreateKb }" @click="goCreateKb">
            <icon-folder-add :size="32" />
            <span>新建知识库</span>
          </a-card>
        </a-tooltip>
        <a-card class="action-card" hoverable @click="router.push('/app/templates')">
          <icon-apps :size="32" />
          <span>模板中心</span>
        </a-card>
        <a-card class="action-card" hoverable @click="router.push(`/app/teams/${currentSpaceId}/members`)">
          <icon-user-group :size="32" />
          <span>成员与邀请</span>
        </a-card>
      </div>

      <div class="grid">
        <a-card class="space-card" title="空间成员" :bordered="false">
          <template #extra>
            <a-space>
              <a-button
                v-if="canManageTeam"
                size="small"
                @click="router.push(`/app/teams/${currentSpaceId}/settings`)"
              >
                空间设置
              </a-button>
              <a-button size="small" type="primary" :disabled="!canManageMembers" @click="inviteVisible = true">
                邀请成员
              </a-button>
            </a-space>
          </template>

          <a-spin :loading="membersLoading" style="width: 100%">
            <a-space v-if="members.length > 0" wrap>
              <a-tooltip v-for="m in membersPreview" :key="m.userId" :content="m.nickname || m.username || ''">
                <a-avatar :size="32" :image-url="m.avatar || undefined">
                  {{ (m.nickname || m.username || 'U').charAt(0) }}
                </a-avatar>
              </a-tooltip>
              <a-tag v-if="members.length > membersPreview.length" color="gray">
                +{{ members.length - membersPreview.length }}
              </a-tag>
            </a-space>
            <a-empty v-else description="暂无成员信息" />
          </a-spin>
        </a-card>

        <div class="right-col">
          <a-card class="kb-card-wrap" title="空间知识库" :bordered="false">
            <template #extra>
              <a-button type="text" :disabled="!canCreateKb" @click="goCreateKb">
                <template #icon><icon-plus /></template>新建
              </a-button>
            </template>

            <a-spin :loading="kbLoading" style="width: 100%">
              <div v-if="kbs.length > 0" class="kb-grid">
                <a-card
                  v-for="kb in kbs"
                  :key="kb.id"
                  class="kb-card"
                  hoverable
                  @click="router.push(`/app/kb/${kb.id}`)"
                >
                  <template #cover>
                    <div class="kb-cover"><icon-book :size="40" /></div>
                  </template>
                  <a-card-meta :title="kb.name" :description="kb.description || '暂无描述'" />
                </a-card>
              </div>
              <a-empty v-else description="暂无知识库">
                <a-button type="primary" :disabled="!canCreateKb" @click="router.push('/app/kb/create')">创建知识库</a-button>
              </a-empty>
            </a-spin>
          </a-card>

          <a-card class="recent-card" title="近期" :bordered="false">
            <a-spin :loading="recentLoading" style="width: 100%">
              <div v-if="recentDocs.length > 0" class="recent-list">
                <div
                  v-for="d in recentDocs"
                  :key="d.docId"
                  class="recent-item"
                  @click="router.push(`/app/kb/${d.kbId}/doc/${d.docId}`)"
                >
                  <div class="recent-title">{{ d.title }}</div>
                  <div class="recent-sub">{{ d.kbName || `KB#${d.kbId}` }} · {{ d.updatedAt }}</div>
                </div>
              </div>
              <a-empty v-else description="暂无近期更新" />
            </a-spin>
          </a-card>
        </div>
      </div>

      <a-modal
        v-model:visible="inviteVisible"
        title="邀请成员"
        :ok-loading="inviting"
        @ok="submitInvite"
        @cancel="resetInvite"
      >
        <a-form :model="inviteForm" layout="vertical">
          <a-form-item label="用户名" required>
            <a-input v-model="inviteForm.username" placeholder="请输入用户名（个人资料里的 username）" />
          </a-form-item>
          <a-form-item label="角色" required>
            <a-select v-model="inviteForm.role">
              <a-option value="admin">admin</a-option>
              <a-option value="member">member</a-option>
              <a-option value="guest">guest</a-option>
            </a-select>
          </a-form-item>
        </a-form>
      </a-modal>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { addTeamMember, getTeamCapabilities, getTeamRecentDocs } from '@/api/team'
import { resolveUser } from '@/api/user'
import { useKbStore } from '@/stores/kb'
import { useTeamStore } from '@/stores/team'
import { useUserStore } from '@/stores/user'
import type { RecentDoc, TeamCapabilities, TeamMember, TeamRole } from '@/types'

const router = useRouter()
const userStore = useUserStore()
const teamStore = useTeamStore()
const kbStore = useKbStore()

const nickname = computed(() => userStore.nickname)
const currentSpaceId = computed(() => teamStore.currentTeamId)
const currentSpace = computed(() => teamStore.currentTeam)

const kbs = computed(() => kbStore.kbs)
const kbLoading = computed(() => kbStore.loading)

const members = computed<TeamMember[]>(() => teamStore.currentTeamMembers)
const membersLoading = ref(false)
const membersPreview = computed(() => members.value.slice(0, 8))

const myRole = computed<TeamRole | null>(() => {
  const me = members.value.find(m => m.userId === userStore.userId)
  return (me?.role as TeamRole) || null
})

const caps = ref<TeamCapabilities | null>(null)
const canManageTeam = computed(() => caps.value?.canManageTeam ?? false)
const canManageMembers = computed(() => caps.value?.canManageMembers ?? false)
const canCreateKb = computed(() => caps.value?.canCreateKb ?? (myRole.value !== 'guest'))

const recentLoading = ref(false)
const recentDocs = ref<RecentDoc[]>([])

async function refreshBySpace(spaceId: number) {
  membersLoading.value = true
  recentLoading.value = true
  try {
    const [recent, teamCaps] = await Promise.all([
      getTeamRecentDocs(spaceId, 12),
      getTeamCapabilities(spaceId),
      kbStore.fetchKbs(spaceId),
      teamStore.fetchTeamMembers(spaceId)
    ])
    recentDocs.value = recent
    caps.value = teamCaps
  } finally {
    membersLoading.value = false
    recentLoading.value = false
  }
}

onMounted(async () => {
  await teamStore.fetchTeams()
  if (teamStore.currentTeamId) await refreshBySpace(teamStore.currentTeamId)
})

watch(currentSpaceId, async (spaceId) => {
  if (spaceId) await refreshBySpace(spaceId)
})

const inviteVisible = ref(false)
const inviting = ref(false)
const inviteForm = reactive<{ username: string; role: TeamRole }>({
  username: '',
  role: 'member'
})

function resetInvite() {
  inviteVisible.value = false
  inviteForm.username = ''
  inviteForm.role = 'member'
}

async function submitInvite() {
  const spaceId = currentSpaceId.value
  if (!spaceId) return

  const username = inviteForm.username.trim()
  if (!username) return Message.warning('请输入用户名')
  const u = await resolveUser(username)
  if (!u?.id) return Message.error('未找到该用户名')
  const userId = Number(u.id)

  inviting.value = true
  try {
    await addTeamMember(spaceId, { userId, role: inviteForm.role })
    Message.success('已邀请')
    resetInvite()
    await teamStore.fetchTeamMembers(spaceId)
  } finally {
    inviting.value = false
  }
}

function goCreateKb() {
  if (!canCreateKb.value) {
    Message.error('当前为 guest 角色，无法创建知识库')
    return
  }
  router.push('/app/kb/create')
}
</script>

<style scoped>
.dashboard { max-width: 1200px; margin: 0 auto; padding: 24px; }
.dashboard-header { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 24px; }
.dashboard-header h1 { font-size: 24px; font-weight: 600; color: var(--akasha-text-title); margin: 0; }
.dashboard-header p { margin-top: 8px; color: var(--akasha-text-secondary); }
.quick-actions { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 24px; }
.action-card { cursor: pointer; text-align: center; }
.action-card :deep(.arco-card-body) { display: flex; flex-direction: column; align-items: center; gap: 8px; padding: 24px; color: var(--akasha-primary); }
.action-card.disabled { cursor: not-allowed; opacity: 0.6; }
.grid { display: grid; grid-template-columns: 360px 1fr; gap: 16px; }
.right-col { display: flex; flex-direction: column; gap: 16px; }
.space-card { height: fit-content; }
.kb-card-wrap { min-height: 260px; }
.kb-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 16px; }
.kb-card { cursor: pointer; }
.kb-cover { height: 100px; display: flex; justify-content: center; align-items: center; background: linear-gradient(135deg, var(--akasha-primary-light) 0%, var(--akasha-bg-sidebar) 100%); color: var(--akasha-primary); }
.recent-card { min-height: 200px; }
.recent-list { display: flex; flex-direction: column; gap: 10px; }
.recent-item { padding: 10px 12px; border-radius: 8px; cursor: pointer; border: 1px solid var(--color-neutral-3); }
.recent-item:hover { border-color: var(--akasha-primary); background: var(--color-neutral-1); }
.recent-title { font-weight: 600; color: var(--akasha-text-title); }
.recent-sub { margin-top: 4px; font-size: 12px; color: var(--akasha-text-secondary); }
</style>
