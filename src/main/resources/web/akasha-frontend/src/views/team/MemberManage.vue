<template>
  <div class="page-container">
    <div class="page-header">
      <h1>成员管理</h1>
      <a-tooltip content="无权限邀请成员" :disabled="canManageMembers">
        <a-button type="primary" :disabled="!canManageMembers" @click="openAdd">
        <template #icon><icon-plus /></template>
        邀请成员
        </a-button>
      </a-tooltip>
    </div>

    <a-table :data="members" :loading="loading" :pagination="false" row-key="userId">
      <template #columns>
        <a-table-column title="用户" :width="260">
          <template #cell="{ record }">
            <a-space>
              <a-avatar :size="32" :image-url="record.avatar || undefined">
                {{ (record.nickname || record.username || 'U').charAt(0) }}
              </a-avatar>
              <div class="user-info">
                <div class="name">{{ record.nickname || record.username }}</div>
                <div class="sub">{{ record.username }}</div>
              </div>
            </a-space>
          </template>
        </a-table-column>
        <a-table-column title="角色" :width="160">
          <template #cell="{ record }">
            <a-select
              v-model="record.role"
              :disabled="record.role === 'owner' || !canManageMembers"
              @change="() => handleRoleChange(record.userId, record.role as TeamRole)"
            >
              <a-option value="owner" disabled>{{ TEAM_ROLE_LABEL.owner }}</a-option>
              <a-option value="admin">{{ TEAM_ROLE_LABEL.admin }}</a-option>
              <a-option value="member">{{ TEAM_ROLE_LABEL.member }}</a-option>
              <a-option value="guest">{{ TEAM_ROLE_LABEL.guest }}</a-option>
            </a-select>
          </template>
        </a-table-column>
        <a-table-column title="加入时间">
          <template #cell="{ record }">
            {{ record.joinedAt }}
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="140">
          <template #cell="{ record }">
            <a-button
              size="small"
              status="danger"
              :disabled="record.role === 'owner' || !canManageMembers"
              @click="handleRemove(record)"
            >
              移除
            </a-button>
          </template>
        </a-table-column>
      </template>
    </a-table>

    <a-modal v-model:visible="addVisible" title="添加成员" :ok-loading="adding" @ok="submitAdd" @cancel="resetAdd">
      <a-form :model="addForm" layout="vertical">
        <a-form-item label="用户名" required>
          <a-input v-model="addForm.username" placeholder="请输入用户名（个人资料里的 username）" />
        </a-form-item>
        <a-form-item label="角色" required>
          <a-select v-model="addForm.role">
            <a-option value="admin">{{ TEAM_ROLE_LABEL.admin }}</a-option>
            <a-option value="member">{{ TEAM_ROLE_LABEL.member }}</a-option>
            <a-option value="guest">{{ TEAM_ROLE_LABEL.guest }}</a-option>
          </a-select>
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Message, Modal } from '@arco-design/web-vue'
import { addTeamMember, getTeamCapabilities, getTeamMembers, removeMember, updateMemberRole } from '@/api/team'
import { resolveUser } from '@/api/user'
import { useUserStore } from '@/stores/user'
import type { TeamMember, TeamRole } from '@/types'

const route = useRoute()
const userStore = useUserStore()

const TEAM_ROLE_LABEL: Record<TeamRole, string> = {
  owner: '拥有者',
  admin: '管理员',
  member: '成员',
  guest: '访客'
}

const teamId = computed(() => Number(route.params.teamId))
const loading = ref(false)
const members = ref<TeamMember[]>([])

const canManageMembers = ref(false)

// myRole 可用于未来 UI 展示；当前权限控制使用后端 capabilities 为准
const myRole = computed<TeamRole | null>(() => {
  const me = members.value.find(m => m.userId === userStore.userId)
  return (me?.role as TeamRole) || null
})

async function fetchCapabilities() {
  const caps = await getTeamCapabilities(teamId.value)
  canManageMembers.value = !!caps.canManageMembers
}

async function fetchMembers() {
  loading.value = true
  try {
    members.value = await getTeamMembers(teamId.value)
    await fetchCapabilities()
  } finally {
    loading.value = false
  }
}

onMounted(fetchMembers)

async function handleRoleChange(userId: number, role: TeamRole) {
  await updateMemberRole(teamId.value, userId, { role })
  Message.success('角色已更新')
  await fetchMembers()
}

function handleRemove(member: TeamMember) {
  Modal.confirm({
    title: '确认移除成员？',
    content: `将移除 ${member.nickname || member.username} 的团队成员身份`,
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      await removeMember(teamId.value, member.userId)
      Message.success('已移除')
      await fetchMembers()
    }
  })
}

const addVisible = ref(false)
const adding = ref(false)
const addForm = reactive<{ username: string; role: TeamRole }>({
  username: '',
  role: 'member'
})

function openAdd() {
  addVisible.value = true
}

function resetAdd() {
  addVisible.value = false
  addForm.username = ''
  addForm.role = 'member'
}

async function submitAdd() {
  const username = addForm.username.trim()
  if (!username) return Message.warning('请输入用户名')
  const u = await resolveUser(username)
  if (!u?.id) return Message.error('未找到该用户名')
  const userId = Number(u.id)

  adding.value = true
  try {
    await addTeamMember(teamId.value, { userId, role: addForm.role })
    Message.success('添加成功')
    resetAdd()
    await fetchMembers()
  } finally {
    adding.value = false
  }
}
</script>

<style scoped>
.page-container { max-width: 900px; margin: 0 auto; padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-header h1 { margin: 0; }
.user-info { display: flex; flex-direction: column; }
.user-info .name { font-weight: 500; color: var(--akasha-text-title); line-height: 1.2; }
.user-info .sub { font-size: 12px; color: var(--akasha-text-secondary); line-height: 1.2; }
</style>
