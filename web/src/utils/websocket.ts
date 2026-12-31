class WebSocketClient {
  private ws: WebSocket | null = null
  private url: string
  private reconnectTimer: number | null = null
  private heartbeatTimer: number | null = null
  private shouldReconnect = true

  constructor(url: string) {
    this.url = url
  }

  connect(): void {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) return

    this.ws = new WebSocket(this.url)

    this.ws.onopen = () => {
      console.log('[WS] connected')
      this.startHeartbeat()
      if (this.reconnectTimer) {
        clearTimeout(this.reconnectTimer)
        this.reconnectTimer = null
      }
    }

    this.ws.onmessage = (event: MessageEvent) => {
      const data = JSON.parse(event.data)
      this.handleMessage(data)
    }

    this.ws.onclose = () => {
      console.log('[WS] disconnected')
      this.stopHeartbeat()
      if (this.shouldReconnect) {
        this.reconnect()
      }
    }

    this.ws.onerror = (error: Event) => {
      console.error('[WS] error:', error)
    }
  }

  close(): void {
    this.shouldReconnect = false
    if (this.ws) {
      this.ws.close()
      this.ws = null
    }
    this.stopHeartbeat()
  }

  send(payload: object): void {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(payload))
    } else {
      console.warn('[WS] not connected, cannot send')
    }
  }

  private reconnect(): void {
    this.reconnectTimer = window.setTimeout(() => {
      this.connect()
    }, 3000)
  }

  private startHeartbeat(): void {
    this.heartbeatTimer = window.setInterval(() => {
      this.send({ type: 'ping', ts: Date.now() })
    }, 30000)
  }

  private stopHeartbeat(): void {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  private handleMessage(data: any): void {
    switch (data.type) {
      case 'pong':
        break
      case 'msg':
        // TODO: 处理新消息
        break
      case 'read':
        // TODO: 处理已读回执
        break
      default:
        console.log('[WS] unknown type:', data.type)
    }
  }
}

export function createWebSocket(url: string): WebSocketClient {
  return new WebSocketClient(url)
}

export default WebSocketClient
