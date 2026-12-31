import { defineStore } from 'pinia'

interface ChatState {
  conversations: any[]
  currentConvId: number | null
}

export const useChatStore = defineStore('chat', {
  state: (): ChatState => ({
    conversations: [],
    currentConvId: null,
  }),
  actions: {
    setConversations(convos: any[]) {
      this.conversations = convos
    },
    setCurrentConv(id: number | null) {
      this.currentConvId = id
    },
  },
})
