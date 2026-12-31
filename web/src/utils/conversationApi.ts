import request from './request'
import type { Conversation } from '../types'

export function getConversations() {
  return request.get<Conversation[]>('/conversations')
}

export function getOrCreateSingleChat(friendId: number) {
  return request.post<Conversation>('/conversations/single', null, { params: { friendId } })
}

export function markRead(convId: number) {
  return request.post('/conversations/' + convId + '/read', null, { skipErrorToast: true })
}

export function updateConversationSetting(convId: number, data: { pinned?: boolean; muted?: boolean }) {
  return request.put('/conversations/' + convId + '/setting', data)
}

export function clearConversationHistory(convId: number) {
  return request.post('/conversations/' + convId + '/clear')
}
