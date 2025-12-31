import { ref, onUnmounted } from 'vue'
import { Client, type IMessage } from '@stomp/stompjs'
import { getToken } from '@/utils/storage'

export interface WebSocketOptions {
  onConnect?: () => void
  onDisconnect?: () => void
  onError?: (error: any) => void
}

export function useWebSocket(options: WebSocketOptions = {}) {
  const client = ref<Client | null>(null)
  const connected = ref(false)
  const connecting = ref(false)
  const currentBrokerUrl = ref<string | null>(null)

  function connect(brokerURL?: string) {
    const url = brokerURL || `${location.protocol === 'https:' ? 'wss:' : 'ws:'}//${location.host}/ws`
    if (connecting.value) return
    if (client.value && currentBrokerUrl.value !== url) {
      disconnect()
    }

    const token = getToken()

    // If we already have a client for this URL, just (re)activate it.
    if (client.value && currentBrokerUrl.value === url) {
      connecting.value = true
      client.value.activate()
      return
    }

    connecting.value = true
    const stompClient = new Client({
      brokerURL: url,
      connectHeaders: {
        Authorization: token ? `Bearer ${token}` : ''
      },
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      beforeConnect: async () => {
        connecting.value = true
      },
      onConnect: () => {
        connected.value = true
        connecting.value = false
        options.onConnect?.()
      },
      onDisconnect: () => {
        connected.value = false
        connecting.value = false
        options.onDisconnect?.()
      },
      onWebSocketClose: () => {
        connected.value = false
        // Keep `connecting` true while stomp retries; `beforeConnect` will set it on each attempt.
        options.onDisconnect?.()
      },
      onStompError: (frame) => {
        console.error('STOMP error:', frame)
        connecting.value = false
        options.onError?.(frame)
      },
      onWebSocketError: (error) => {
        console.error('WebSocket error:', error)
        connecting.value = false
        options.onError?.(error)
      }
    })

    stompClient.activate()
    client.value = stompClient
    currentBrokerUrl.value = url
  }

  function disconnect() {
    if (client.value) {
      client.value.deactivate()
      client.value = null
      connected.value = false
      connecting.value = false
      currentBrokerUrl.value = null
    }
  }

  function subscribe(destination: string, callback: (message: IMessage) => void) {
    if (!client.value || !connected.value) {
      console.warn('WebSocket not connected, cannot subscribe to:', destination)
      return null
    }

    return client.value.subscribe(destination, callback)
  }

  function publish(destination: string, body: any = {}) {
    if (!client.value || !connected.value) {
      console.warn('WebSocket not connected, cannot publish to:', destination)
      return
    }

    client.value.publish({
      destination,
      body: JSON.stringify(body)
    })
  }

  onUnmounted(() => {
    disconnect()
  })

  return {
    client,
    connected,
    connecting,
    connect,
    disconnect,
    subscribe,
    publish
  }
}
