import { defineStore } from 'pinia'
import { useUserStore } from './userStore'

const WS_HOST = location.host
const WS_PROTOCOL = location.protocol === 'https:' ? 'wss' : 'ws'
const HEARTBEAT_INTERVAL = 30000
const HEARTBEAT_TIMEOUT = 60000
const RECONNECT_BASE_DELAY = 1000
const RECONNECT_MAX_DELAY = 30000

type WsData = {
  type: string
  id?: number
  msgId?: number
  clientMsgId?: string
  message?: string
  conversationId?: number
  senderId?: number
  content?: string
  contentType?: number
  status?: number
  createdAt?: string
  [key: string]: any
}

let ws: WebSocket | null = null
let heartbeatTimer: number | null = null
let reconnectTimer: number | null = null
let reconnectAttempts = 0
let lastAliveAt = 0
let manualClose = false
let listenersBound = false
let authCheckInFlight = false
let onMessage: ((data: WsData) => void) | null = null
let onReconnect: (() => void) | null = null

function clearReconnectTimer() {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
}

function bindNetworkListeners() {
  if (listenersBound) return
  listenersBound = true
  window.addEventListener('online', () => {
    if (manualClose) return
    const store = useWsStore()
    reconnectAttempts = 0
    clearReconnectTimer()
    store.connect()
  })
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState !== 'visible' || manualClose) return
    const store = useWsStore()
    if (!ws && useUserStore().token) {
      reconnectAttempts = 0
      store.connect()
    }
  })
}

export const useWsStore = defineStore('ws', {
  state: () => ({
    connected: false,
  }),

  getters: {
    isConnected: (state) => state.connected,
  },

  actions: {
    connect() {
      const userStore = useUserStore()
      if (!userStore.token) return
      if (ws && (ws.readyState === WebSocket.OPEN || ws.readyState === WebSocket.CONNECTING)) return

      bindNetworkListeners()
      manualClose = false
      clearReconnectTimer()

      const url = `${WS_PROTOCOL}://${WS_HOST}/ws/chat?token=${encodeURIComponent(userStore.token)}`
      const socket = new WebSocket(url)
      ws = socket

      socket.onopen = () => {
        if (ws !== socket) return
        const isReconnect = reconnectAttempts > 0
        reconnectAttempts = 0
        lastAliveAt = Date.now()
        this.connected = true
        this.startHeartbeat()
        if (isReconnect && onReconnect) {
          onReconnect()
        }
      }

      socket.onmessage = (event: MessageEvent) => {
        if (ws !== socket) return
        lastAliveAt = Date.now()
        try {
          const data = JSON.parse(event.data as string) as WsData
          if (onMessage) onMessage(data)
        } catch (e) {
          console.warn('[WS] parse error:', event.data)
        }
      }

      socket.onclose = () => {
        if (ws !== socket) return
        this.connected = false
        this.stopHeartbeat()
        ws = null
        if (!manualClose) {
          this.handleSocketClosed()
        }
      }

      socket.onerror = () => {
        console.error('[WS] error')
      }
    },

    async handleSocketClosed() {
      if (manualClose) return
      const userStore = useUserStore()
      if (!userStore.token) return
      if (!authCheckInFlight) {
        authCheckInFlight = true
        try {
          const valid = await this.checkTokenValid()
          if (valid === false) return
        } finally {
          authCheckInFlight = false
        }
      }
      if (!manualClose) {
        this.scheduleReconnect()
      }
    },

    async checkTokenValid(): Promise<boolean | null> {
      try {
        const { default: request } = await import('../utils/request')
        const res: any = await request.get<any>('/auth/me', { skipErrorToast: true })
        return res?.code === 200
      } catch (e: any) {
        if (e?.code === 401) return false
        return null
      }
    },

    scheduleReconnect() {
      if (manualClose || reconnectTimer) return
      const userStore = useUserStore()
      if (!userStore.token) return
      const delay = Math.min(
        RECONNECT_BASE_DELAY * Math.pow(2, reconnectAttempts),
        RECONNECT_MAX_DELAY
      )
      reconnectAttempts += 1
      reconnectTimer = window.setTimeout(() => {
        reconnectTimer = null
        this.connect()
      }, delay)
    },

    send(payload: object): boolean {
      if (ws && ws.readyState === WebSocket.OPEN) {
        ws.send(JSON.stringify(payload))
        return true
      }
      console.warn('[WS] not connected, cannot send')
      return false
    },

    close() {
      manualClose = true
      clearReconnectTimer()
      reconnectAttempts = 0
      if (ws) {
        const socket = ws
        ws = null
        socket.close()
      }
      this.stopHeartbeat()
      this.connected = false
    },

    onNewMessage(handler: ((data: WsData) => void) | null) {
      onMessage = handler
    },

    onReconnected(handler: (() => void) | null) {
      onReconnect = handler
    },

    startHeartbeat() {
      this.stopHeartbeat()
      heartbeatTimer = window.setInterval(() => {
        if (!ws || ws.readyState !== WebSocket.OPEN) return
        if (Date.now() - lastAliveAt >= HEARTBEAT_TIMEOUT) {
          console.warn('[WS] heartbeat timeout, reconnecting')
          ws.close()
          return
        }
        ws.send(JSON.stringify({ type: 'ping', ts: Date.now() }))
      }, HEARTBEAT_INTERVAL)
    },

    stopHeartbeat() {
      if (heartbeatTimer) {
        clearInterval(heartbeatTimer)
        heartbeatTimer = null
      }
    },
  },
})
