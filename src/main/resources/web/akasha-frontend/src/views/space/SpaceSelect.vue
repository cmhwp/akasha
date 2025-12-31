<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h1>选择空间</h1>
        <div class="sub">空间用于承载成员、知识库与文档协作。</div>
      </div>
      <a-space>
        <a-button type="primary" @click="router.push('/app/teams/create')">
          <template #icon><icon-plus /></template>
          创建空间
        </a-button>
      </a-space>
    </div>

    <a-spin :loading="loading" style="width: 100%">
      <a-row :gutter="16">
        <a-col v-for="team in teams" :key="team.id" :xs="24" :sm="12" :md="8">
          <a-card class="space-card" hoverable @click="select(team.id)">
            <a-card-meta :title="team.name" :description="team.description || '空间'">
              <template #avatar>
                <a-avatar :size="36" :image-url="team.avatar || undefined">
                  {{ team.name.charAt(0) }}
                </a-avatar>
              </template>
            </a-card-meta>
            <div class="space-meta">
              <a-space>
                <a-tag color="blue" v-if="team.myRole">{{ team.myRole }}</a-tag>
                <span class="muted">成员 {{ team.memberCount ?? '-' }}</span>
              </a-space>
            </div>
          </a-card>
        </a-col>
      </a-row>

      <a-empty v-if="!loading && teams.length === 0" description="暂无空间">
        <a-button type="primary" @click="router.push('/app/teams/create')">创建空间</a-button>
      </a-empty>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useTeamStore } from '@/stores/team'

const router = useRouter()
const teamStore = useTeamStore()
const loading = ref(false)

const teams = computed(() => teamStore.teams)

onMounted(async () => {
  loading.value = true
  try {
    await teamStore.fetchTeams()
  } finally {
    loading.value = false
  }
})

function select(teamId: number) {
  teamStore.setCurrentTeam(teamId)
  router.push('/app/dashboard')
}
</script>

<style scoped>
.page-container { max-width: 1200px; margin: 0 auto; padding: 24px; }
.page-header { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 16px; }
.page-header h1 { margin: 0; }
.sub { margin-top: 6px; color: var(--akasha-text-secondary); }
.space-card { cursor: pointer; }
.space-meta { margin-top: 12px; color: var(--akasha-text-secondary); }
.muted { font-size: 12px; color: var(--akasha-text-disabled); }
</style>
