import request from './request'
import type { Friend } from '../types'

export function getFriends() {
  return request.get<Friend[]>('/friends')
}

export function applyFriend(targetUsername: string, applyMessage?: string) {
  return request.post('/friends/apply', { targetUsername, applyMessage })
}

export function confirmFriend(friendId: number) {
  return request.post('/friends/confirm', { friendId })
}

export function rejectFriend(friendId: number) {
  return request.post('/friends/reject', { friendId })
}

export function deleteFriend(friendId: number) {
  return request.post('/friends/delete', { friendId })
}

export function updateFriendRemark(friendId: number, remark: string) {
  return request.put('/friends/remark', { friendId, remark })
}

export function blockFriend(friendId: number) {
  return request.post('/friends/block', { friendId })
}

export function unblockFriend(friendId: number) {
  return request.post('/friends/unblock', { friendId })
}

export function getBlockedFriends() {
  return request.get<Friend[]>('/friends/blocked')
}

export function getPendingRequests() {
  return request.get<Friend[]>('/friends/pending')
}

export function searchUsers(keyword: string) {
  return request.get<Friend[]>('/friends/search', { params: { keyword } })
}
