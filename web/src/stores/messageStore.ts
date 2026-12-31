import { defineStore } from 'pinia'
import { getMessages, getMessagesByAnchor, syncMessages } from '../utils/api'
import type { Conversation, Message } from '../types'

const PAGE_SIZE = 50

interface MessageState {
  currentConvId: number | null
  messages: Message[]
  conversations: Conversation[]
  loading: boolean
  loadingMore: boolean
  hasMore: boolean
}

export const useMessageStore = defineStore('message', {
  state: (): MessageState => ({
    currentConvId: null,
    messages: [],
    conversations: [],
    loading: false,
    loadingMore: false,
    hasMore: false,
  }),

  actions: {
    setCurrentConv(convId: number | null) {
      if (convId !== this.currentConvId) {
        this.messages = []
        this.hasMore = false
      }
      this.currentConvId = convId
    },

    setConversations(convos: Conversation[]) {
      this.conversations = convos
    },

    async fetchHistory(convId: number) {
      this.loading = true
      this.hasMore = false
      try {
        const res = await getMessages(convId, undefined, PAGE_SIZE)
        const msgs = Array.isArray(res) ? res : (res as any).data || []
        if (convId !== this.currentConvId) return
        // 后端按 id 倒序返回，前端按时间正序展示
        this.messages = [...msgs].reverse()
        this.hasMore = msgs.length >= PAGE_SIZE
      } catch (e) {
        console.error('加载历史消息失败', e)
      } finally {
        this.loading = false
      }
    },

    async fetchMore(convId: number) {
      if (this.loadingMore || !this.hasMore || this.messages.length === 0) return
      if (convId !== this.currentConvId) return
      const oldestId = this.messages[0].id
      this.loadingMore = true
      try {
        const res = await getMessages(convId, oldestId, PAGE_SIZE)
        const msgs = Array.isArray(res) ? res : (res as any).data || []
        if (convId !== this.currentConvId) return
        if (msgs.length < PAGE_SIZE) {
          this.hasMore = false
        }
        if (msgs.length > 0) {
          // 历史消息倒序返回，反转后插到列表前面
          this.messages = [...msgs].reverse().concat(this.messages)
        }
      } catch (e) {
        console.error('加载更多消息失败', e)
      } finally {
        this.loadingMore = false
      }
    },

    async fetchByAnchor(convId: number, msgId: number) {
      this.loading = true
      this.hasMore = false
      try {
        const res = await getMessagesByAnchor(convId, msgId, PAGE_SIZE)
        const msgs = Array.isArray(res) ? res : (res as any).data || []
        if (convId !== this.currentConvId) return
        this.messages = [...msgs].reverse()
        this.hasMore = msgs.length >= PAGE_SIZE
      } catch (e) {
        console.error('加载定位消息失败', e)
      } finally {
        this.loading = false
      }
    },

    addMessage(msg: Message) {
      this.messages.push(msg)
    },

    replaceByClientMsgId(clientMsgId: string, msg: Message) {
      const idx = this.messages.findIndex((m) => m.clientMsgId === clientMsgId)
      if (idx >= 0) {
        this.messages.splice(idx, 1, msg)
      } else if (!this.messages.some((m) => m.id === msg.id)) {
        this.messages.push(msg)
      }
    },

    markStatus(clientMsgId: string, status: number) {
      const target = this.messages.find((m) => m.clientMsgId === clientMsgId && m.id <= 0)
      if (target) {
        target.status = status
      }
    },

    confirmMessage(clientMsgId: string, msgId: number) {
      const target = this.messages.find((m) => m.clientMsgId === clientMsgId)
      if (target && target.id <= 0) {
        target.id = msgId
        target.status = 1
      }
    },

    async syncAfter(convId: number) {
      if (convId !== this.currentConvId) return
      let cursor = this.messages.reduce((max, m) => (m.id > max ? m.id : max), 0)
      if (cursor <= 0) return
      try {
        for (let page = 0; page < 5; page++) {
          const res = await syncMessages(convId, cursor, 100)
          const msgs = (Array.isArray(res) ? res : (res as any).data || []) as Message[]
          if (convId !== this.currentConvId || msgs.length === 0) return
          for (const msg of msgs) {
            if (!this.messages.some((m) => m.id === msg.id)) {
              const firstTempIdx = this.messages.findIndex((m) => m.id <= 0)
              if (firstTempIdx >= 0) {
                this.messages.splice(firstTempIdx, 0, msg)
              } else {
                this.messages.push(msg)
              }
            }
          }
          cursor = msgs[msgs.length - 1].id
          if (msgs.length < 100) return
        }
      } catch (e) {
        console.error('同步增量消息失败', e)
      }
    },

    clearMessages() {
      this.messages = []
      this.hasMore = false
    },
  },
})
