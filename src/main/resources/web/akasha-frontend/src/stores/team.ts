import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { Team, TeamMember } from '@/types'
import { getMyTeams, getTeam, getTeamMembers } from '@/api/team'
import { getItem, removeItem, setItem } from '@/utils/storage'

const CURRENT_TEAM_KEY = 'akasha_current_team'

export const useTeamStore = defineStore('team', () => {
  // 状态
  const teams = ref<Team[]>([])
  const currentTeamId = ref<number | null>(getItem<number>(CURRENT_TEAM_KEY))
  const currentTeamDetail = ref<Team | null>(null)
  const currentTeamMembers = ref<TeamMember[]>([])
  const loading = ref(false)

  // 计算属性
  const currentTeam = computed(() => {
    if (currentTeamId.value) {
      return teams.value.find(t => t.id === currentTeamId.value) || currentTeamDetail.value
    }
    return null
  })

  const hasTeams = computed(() => teams.value.length > 0)

  // 获取团队列表
  async function fetchTeams() {
    loading.value = true
    try {
      teams.value = await getMyTeams()
      if (currentTeamId.value && !teams.value.some(t => t.id === currentTeamId.value)) {
        currentTeamId.value = null
        removeItem(CURRENT_TEAM_KEY)
      }
      return teams.value
    } finally {
      loading.value = false
    }
  }

  // 设置当前团队
  function setCurrentTeam(teamId: number) {
    currentTeamId.value = teamId
    setItem(CURRENT_TEAM_KEY, teamId)
  }

  // 获取团队详情
  async function fetchTeamDetail(teamId: number) {
    currentTeamDetail.value = await getTeam(teamId)
    return currentTeamDetail.value
  }

  // 获取团队成员
  async function fetchTeamMembers(teamId: number) {
    currentTeamMembers.value = await getTeamMembers(teamId)
    return currentTeamMembers.value
  }

  // 添加团队到列表
  function addTeam(team: Team) {
    teams.value.push(team)
  }

  // 更新团队信息
  function updateTeam(teamId: number, data: Partial<Team>) {
    const index = teams.value.findIndex(t => t.id === teamId)
    if (index !== -1) {
      teams.value[index] = { ...teams.value[index], ...data } as Team
    }
    if (currentTeamDetail.value?.id === teamId) {
      currentTeamDetail.value = { ...currentTeamDetail.value, ...data } as Team
    }
  }

  // 从列表移除团队
  function removeTeam(teamId: number) {
    teams.value = teams.value.filter(t => t.id !== teamId)
    if (currentTeamId.value === teamId) {
      currentTeamId.value = null
      removeItem(CURRENT_TEAM_KEY)
    }
  }

  // 清除状态
  function clearState() {
    teams.value = []
    currentTeamId.value = null
    currentTeamDetail.value = null
    currentTeamMembers.value = []
    removeItem(CURRENT_TEAM_KEY)
  }

  return {
    teams,
    currentTeamId,
    currentTeam,
    currentTeamDetail,
    currentTeamMembers,
    hasTeams,
    loading,
    fetchTeams,
    setCurrentTeam,
    fetchTeamDetail,
    fetchTeamMembers,
    addTeam,
    updateTeam,
    removeTeam,
    clearState
  }
})
