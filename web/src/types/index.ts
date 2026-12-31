export interface User {
  id: number
  username: string
  nickname: string
  avatarUrl?: string
  status?: number
}

export interface Message {
  id: number
  conversationId: number
  senderId: number
  contentType: number
  content: string
  duration?: number
  status: number
  clientMsgId?: string
  replyToId?: number
  replyToSenderId?: number
  replyToSenderName?: string
  replyToContent?: string
  createdAt: string
}

export interface Conversation {
  id: number
  type: number
  ownerId: number
  ownerNickname?: string
  ownerRemark?: string
  ownerAvatarUrl?: string
  lastMsgId?: number
  lastMsgPreview?: string
  lastMsgTime?: string
  unreadCount?: number
  peerLastReadMsgId?: number
  pinned?: boolean
  muted?: boolean
  peerOnline?: boolean
  peerLastSeenAt?: string
}

export interface Friend {
  friendId: number
  username: string
  nickname: string
  avatarUrl?: string
  status: number
  remark?: string
  applyMessage?: string
  online?: boolean
  lastSeenAt?: string
}

export interface Group {
  id: number
  groupName: string
  ownerId: number
  avatarUrl?: string
  memberCount: number
}
