<template>
  <a-dropdown trigger="click" @select="handleSelect">
    <a-button class="team-switcher">
      <a-avatar :size="24" class="team-avatar">
        {{ currentTeamName?.charAt(0) || 'T' }}
      </a-avatar>
      <span class="team-name">{{ currentTeamName || '选择空间' }}</span>
      <icon-down />
    </a-button>
    <template #content>
      <a-doption v-for="team in teams" :key="team.id" :value="team.id">
        <a-avatar :size="20" class="team-avatar-small">
          {{ team.name.charAt(0) }}
        </a-avatar>
        <span>{{ team.name }}</span>
      </a-doption>
      <a-divider style="margin: 4px 0" />
      <a-doption value="manage">
        <icon-settings />
        <span>管理空间</span>
      </a-doption>
    </template>
  </a-dropdown>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useTeamStore } from '@/stores/team'

const router = useRouter()
const teamStore = useTeamStore()

const teams = computed(() => teamStore.teams)
const currentTeamName = computed(() => teamStore.currentTeam?.name)

onMounted(() => {
  if (teams.value.length === 0) {
    teamStore.fetchTeams()
  }
})

function handleSelect(value: string | number | Record<string, any> | undefined) {
  if (value === 'manage') {
    router.push('/app/spaces')
  } else if (typeof value === 'number') {
    teamStore.setCurrentTeam(value)
    router.push('/app/dashboard')
  }
}
</script>

<style scoped>
.team-switcher {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 8px;
  height: 36px;
  border: none;
  background: transparent;
}

.team-switcher:hover {
  background-color: var(--color-fill-2);
}

.team-avatar {
  background-color: var(--akasha-primary);
  color: white;
  font-size: 12px;
}

.team-avatar-small {
  background-color: var(--akasha-primary-light);
  color: var(--akasha-primary);
  font-size: 10px;
  margin-right: 8px;
}

.team-name {
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
