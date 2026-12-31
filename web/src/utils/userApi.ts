import request from './request'
import type { User } from '../types'

export function updateProfile(nickname: string) {
  return request.put<User>('/users/profile', { nickname })
}

export function uploadAvatar(file: File) {
  const form = new FormData()
  form.append('file', file)
  return request.post<User>('/files/avatar', form)
}
