import { computed, onUnmounted, ref, watch } from 'vue'
import type { Ref } from 'vue'
import type { IMessage } from '@stomp/stompjs'
import { useWebSocket } from './useWebSocket'
import { collabHandshake, getOnlineUsers, type CollabHandshakeResponse } from '@/api/doc'
import { useDocStore } from '@/stores/doc'

export type CollabMode = 'HTTP_SOLO' | 'WS_COLLAB'

export function useCollab(docId: Ref<number> | number) {
  const ws = useWebSocket()
  const docStore = useDocStore()

  const mode = ref<CollabMode>('HTTP_SOLO')
  const wsUrl = ref<string | null>(null)
  const polling = ref(false)
  const started = ref(false)
  const subscription = ref<any>(null)
  const joined = ref(false)
  let timer: number | null = null

  const resolvedDocId = computed(() => (typeof docId === 'number' ? docId : docId.value))

  async function refreshOnlineUsers() {
    const users = await getOnlineUsers(resolvedDocId.value)
    docStore.setOnlineUsers(users)
  }

  function onTopicMessage(message: IMessage) {
    try {
      const data = JSON.parse(message.body || '{}')
      const t = String(data.type || '')
      if (t === 'JOIN' || t === 'LEAVE') {
        refreshOnlineUsers()
      }
    } catch {
      // ignore
    }
  }

  async function applyHandshake(res: CollabHandshakeResponse) {
    mode.value = res.mode
    wsUrl.value = res.wsUrl || null

    if (mode.value === 'WS_COLLAB') {
      ws.connect(wsUrl.value || undefined)
      await waitConnected()
      return
    }

    await teardownWs()
    docStore.setOnlineUsers([])
  }

  async function waitConnected() {
    if (ws.connected.value) return
    await new Promise<void>((resolve) => {
      const start = Date.now()
      const i = window.setInterval(() => {
        if (ws.connected.value) {
          window.clearInterval(i)
          resolve()
        } else if (Date.now() - start > 8000) {
          window.clearInterval(i)
          resolve()
        }
      }, 50)
    })
  }

  async function pollOnce() {
    if (polling.value) return
    polling.value = true
    try {
      const res = await collabHandshake(resolvedDocId.value)
      await applyHandshake(res)
    } finally {
      polling.value = false
    }
  }

  function setPollingInterval(intervalMs: number) {
    if (timer != null) {
      window.clearInterval(timer)
      timer = null
    }
    timer = window.setInterval(pollOnce, intervalMs)
  }

  async function start(intervalMs = 5000) {
    if (started.value) return
    started.value = true

    await pollOnce()
    // Fast detect collaborator presence in SOLO, then slow down once WS mode is active.
    // Presence manager uses `handshake` touch, so we keep polling to refresh TTL.
    setPollingInterval(mode.value === 'WS_COLLAB' ? intervalMs : 1000)
  }

  async function teardownWs() {
    joined.value = false
    if (subscription.value) subscription.value.unsubscribe()
    subscription.value = null
    ws.disconnect()
  }

  async function stop() {
    if (!started.value) return
    started.value = false

    if (timer != null) {
      window.clearInterval(timer)
      timer = null
    }
    await teardownWs()
    mode.value = 'HTTP_SOLO'
    wsUrl.value = null
    docStore.setOnlineUsers([])
  }

  // Re-join & re-subscribe on every successful (re)connect.
  watch(ws.connected, async (connected) => {
    if (!connected) {
      joined.value = false
      if (subscription.value) subscription.value.unsubscribe()
      subscription.value = null
      return
    }
    if (mode.value !== 'WS_COLLAB') return

    // Ensure topic subscription is re-established after reconnects
    if (subscription.value) subscription.value.unsubscribe()
    subscription.value = ws.subscribe(`/topic/doc/${resolvedDocId.value}`, onTopicMessage)

    if (!joined.value) {
      ws.publish(`/app/doc/${resolvedDocId.value}/join`)
      joined.value = true
      await refreshOnlineUsers()
    }
  })

  // Adapt polling frequency when mode flips.
  watch(mode, (m) => {
    if (!started.value) return
    if (m === 'WS_COLLAB') {
      setPollingInterval(5000)
    } else {
      setPollingInterval(1000)
    }
  })

  onUnmounted(() => {
    stop()
  })

  return {
    mode,
    ws,
    wsUrl,
    wsEnabled: computed(() => mode.value === 'WS_COLLAB'),
    connected: ws.connected,
    start,
    stop,
    pollOnce,
    refreshOnlineUsers
  }
}
