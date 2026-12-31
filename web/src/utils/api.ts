import request from './request'
import type { Message } from '../types'

export function getMessages(convId: number, before?: number, limit = 50) {
  return request.get<Message[]>('/messages', {
    params: { convId, before, limit },
  })
}

export function syncMessages(convId: number, afterId: number, limit = 100) {
  return request.get<Message[]>('/messages/sync', {
    params: { convId, afterId, limit },
  })
}

export function sendMessage(convId: number, content: string, contentType = 1) {
  return request.post<Message>('/messages', {
    conversationId: convId,
    content,
    contentType,
  })
}

export function recallMessage(msgId: number) {
  return request.post('/messages/recall', { msgId })
}

export function searchMessages(convId: number, keyword: string, limit = 50) {
  return request.get<Message[]>('/messages/search', { params: { convId, keyword, limit } })
}

export function getMessagesByAnchor(convId: number, msgId: number, limit = 50) {
  return request.get<Message[]>('/messages/anchor', { params: { convId, msgId, limit } })
}

export function uploadImage(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<string>('/files/image', form)
}

export function uploadVoice(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<string>('/files/voice', form)
}
