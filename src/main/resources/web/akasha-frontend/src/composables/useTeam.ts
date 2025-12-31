import { ref, computed } from 'vue'
import { useTeamStore } from '@/stores/team'

export function useTeam() {
  const teamStore = useTeamStore()
  const loading = ref(false)

  const teams = computed(() => teamStore.teams)
  const currentTeam = computed(() => teamStore.currentTeam)
  const currentTeamId = computed(() => teamStore.currentTeamId)

  async function fetchTeams() {
    loading.value = true
    try {
      return await teamStore.fetchTeams()
    } finally {
      loading.value = false
    }
  }

  function setCurrentTeam(teamId: number) {
    teamStore.setCurrentTeam(teamId)
  }

  return {
    teams,
    currentTeam,
    currentTeamId,
    loading,
    fetchTeams,
    setCurrentTeam
  }
}
