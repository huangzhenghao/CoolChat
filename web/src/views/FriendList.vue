<template>
  <div class="friend-page">
    <div class="page-header">
      <div class="header-left">
        <button class="back-btn" @click="router.push('/chat')">← 返回会话</button>
        <h2>好友</h2>
      </div>
      <div class="search-box">
        <input
          v-model="keyword"
          placeholder="搜索用户名或昵称"
          @input="debounceSearch"
          @keyup.enter="doSearch"
        />
        <button @click="doSearch" :disabled="!keyword.trim()">搜索</button>
      </div>
    </div>

    <div class="section">
      <div class="section-title">
        <h3>待确认</h3>
        <span v-if="pending.length" class="section-count">{{ pending.length }}</span>
      </div>
      <div v-if="pending.length === 0" class="empty">暂无待确认的好友申请</div>
      <div v-for="p in pending" :key="p.friendId" class="friend-row">
        <UserAvatar :url="p.avatarUrl" :name="p.nickname" :size="36" />
        <div class="friend-info">
          <div class="friend-name">{{ p.nickname }}</div>
          <div class="friend-username">@{{ p.username }}</div>
          <div v-if="p.applyMessage" class="apply-message">
            <span class="apply-label">附言</span>{{ p.applyMessage }}
          </div>
        </div>
        <div class="friend-actions">
          <button class="btn-reject" @click="rejectFriend(p.friendId)">拒绝</button>
          <button class="btn-confirm" @click="confirmFriend(p.friendId)">确认</button>
        </div>
      </div>
    </div>

    <div class="section">
      <div class="section-title">
        <h3>我的好友</h3>
        <span v-if="friends.length" class="section-count">{{ friends.length }}</span>
      </div>
      <div v-if="friends.length === 0" class="empty">暂无好友，试试搜索添加</div>
      <div v-for="f in friends" :key="f.friendId" class="friend-row">
        <div class="avatar-wrap">
          <UserAvatar :url="f.avatarUrl" :name="f.nickname" :size="36" />
          <span class="online-dot" :class="{ online: f.online }"></span>
        </div>
        <div class="friend-info">
          <div class="friend-name">
            {{ f.remark || f.nickname }}
            <span v-if="f.remark" class="friend-origin">({{ f.nickname }})</span>
            <span class="friend-username">@{{ f.username }}</span>
          </div>
          <div class="friend-status" :class="{ online: f.online }">{{ presenceText(f) }}</div>
        </div>
        <div class="friend-actions">
          <button class="btn-remark" @click="editRemark(f)">备注</button>
          <button class="btn-block" @click="blockFriend(f)">拉黑</button>
          <button class="btn-delete" @click="deleteFriend(f.friendId)">删除</button>
          <button class="btn-chat" @click="startChat(f.friendId)">开始聊天</button>
        </div>
      </div>
    </div>

    <div class="section">
      <div class="section-title">
        <h3>黑名单</h3>
        <span v-if="blocked.length" class="section-count">{{ blocked.length }}</span>
      </div>
      <div v-if="blocked.length === 0" class="empty">暂无黑名单用户</div>
      <div v-for="b in blocked" :key="b.friendId" class="friend-row">
        <UserAvatar :url="b.avatarUrl" :name="b.nickname" :size="36" />
        <div class="friend-info">
          <div class="friend-name">
            {{ b.nickname }}<span class="friend-username">@{{ b.username }}</span>
          </div>
        </div>
        <div class="friend-actions">
          <button class="btn-confirm" @click="unblockUser(b.friendId)">解除拉黑</button>
        </div>
      </div>
    </div>

    <div v-if="searchResults.length > 0" class="section">
      <div class="section-title">
        <h3>搜索结果</h3>
        <span class="section-count">{{ searchResults.length }}</span>
      </div>
      <div v-for="u in searchResults" :key="u.friendId" class="friend-row">
        <UserAvatar :url="u.avatarUrl" :name="u.nickname" :size="36" />
        <div class="friend-info">
          <div class="friend-name">
            {{ u.nickname }}<span class="friend-username">@{{ u.username }}</span>
          </div>
        </div>
        <div class="friend-actions">
          <button
            class="btn-add"
            :disabled="u.status === 1 || u.status === 2"
            @click="openApplyModal(u)"
          >
            {{ u.status === 2 ? '已是好友' : u.status === 1 ? '已申请' : '添加好友' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="applyTarget" class="modal-mask" @click.self="closeApplyModal">
      <div class="modal">
        <h3>添加好友</h3>
        <p class="modal-target">
          向 <strong>{{ applyTarget.nickname }}</strong>
          <span class="modal-username">@{{ applyTarget.username }}</span> 发送好友申请
        </p>
        <div class="modal-field">
          <label>附言（选填）</label>
          <textarea
            v-model="applyMessage"
            rows="3"
            maxlength="100"
            placeholder="介绍一下自己，让对方更容易通过申请..."
          ></textarea>
          <span class="char-count">{{ applyMessage.length }}/100</span>
        </div>
        <div class="modal-actions">
          <button class="btn-cancel" :disabled="applying" @click="closeApplyModal">取消</button>
          <button class="btn-send-apply" :disabled="applying" @click="submitApply">
            {{ applying ? '发送中...' : '发送申请' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import UserAvatar from '../components/UserAvatar.vue'
import { getFriends, applyFriend as apiApplyFriend, confirmFriend as apiConfirmFriend, rejectFriend as apiRejectFriend, deleteFriend as apiDeleteFriend, getPendingRequests, searchUsers, updateFriendRemark, blockFriend as apiBlockFriend, unblockFriend, getBlockedFriends } from '../utils/friendApi'
import { getOrCreateSingleChat } from '../utils/conversationApi'
import { useMessageStore } from '../stores/messageStore'
import { useUserStore } from '../stores/userStore'
import { useWsStore } from '../stores/wsStore'
import { showToast } from '../utils/toast'
import { playNotifySound, showDesktopNotification } from '../utils/webNotify'
import type { Friend } from '../types'

const router = useRouter()
const messageStore = useMessageStore()
const userStore = useUserStore()
const wsStore = useWsStore()

const friends = ref<Friend[]>([])
const pending = ref<Friend[]>([])
const blocked = ref<Friend[]>([])
const searchResults = ref<Friend[]>([])
const keyword = ref('')
let searchTimer: number | null = null
const applyTarget = ref<Friend | null>(null)
const applyMessage = ref('')
const applying = ref(false)

async function loadFriends() {
  try {
    const [fr, pd, bl] = await Promise.all([getFriends(), getPendingRequests(), getBlockedFriends()])
    friends.value = Array.isArray(fr) ? fr : (fr as any).data || []
    pending.value = Array.isArray(pd) ? pd : (pd as any).data || []
    blocked.value = Array.isArray(bl) ? bl : (bl as any).data || []
  } catch (e) {
    console.error('加载好友失败', e)
  }
}

function formatLastSeen(dateStr?: string) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return ''
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const sameDay =
    d.getFullYear() === now.getFullYear() &&
    d.getMonth() === now.getMonth() &&
    d.getDate() === now.getDate()
  if (sameDay) return `今天 ${pad(d.getHours())}:${pad(d.getMinutes())}`
  if (d.getFullYear() === now.getFullYear()) {
    return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  }
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function presenceText(f: Friend) {
  if (f.online) return '在线'
  if (f.lastSeenAt) return `最后在线 ${formatLastSeen(f.lastSeenAt)}`
  return '离线'
}

async function editRemark(f: Friend) {
  const input = window.prompt('设置备注名（留空清除）', f.remark || '')
  if (input === null) return
  const remark = input.trim()
  if (remark.length > 50) {
    showToast('备注不能超过50个字符')
    return
  }
  try {
    await updateFriendRemark(f.friendId, remark)
    f.remark = remark || undefined
    showToast('备注已更新')
  } catch (e) {
    console.error('更新备注失败', e)
  }
}

async function blockFriend(f: Friend) {
  if (!window.confirm(`确定将 ${f.remark || f.nickname} 加入黑名单吗？拉黑后将解除好友关系并清空会话记录`)) return
  try {
    await apiBlockFriend(f.friendId)
    friends.value = friends.value.filter((x) => x.friendId !== f.friendId)
    removeLocalConversation(f.friendId)
    await loadFriends()
    showToast('已加入黑名单')
  } catch (e) {
    console.error('拉黑失败', e)
  }
}

async function unblockUser(friendId: number) {
  try {
    await unblockFriend(friendId)
    blocked.value = blocked.value.filter((b) => b.friendId !== friendId)
    showToast('已解除拉黑')
  } catch (e) {
    console.error('解除拉黑失败', e)
  }
}

function removeLocalConversation(friendId: number) {
  const conv = messageStore.conversations.find((c) => c.ownerId === friendId)
  if (conv && conv.id === messageStore.currentConvId) {
    messageStore.setCurrentConv(null)
  }
  messageStore.setConversations(messageStore.conversations.filter((c) => c.ownerId !== friendId))
}

async function doSearch() {
  const kw = keyword.value.trim()
  if (!kw) return
  try {
    const res = await searchUsers(kw)
    searchResults.value = Array.isArray(res) ? res : (res as any).data || []
  } catch (e) {
    console.error('搜索失败', e)
  }
}

function debounceSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = window.setTimeout(() => doSearch(), 400)
}

async function confirmFriend(friendId: number) {
  try {
    await apiConfirmFriend(friendId)
    pending.value = pending.value.filter((p) => p.friendId !== friendId)
    loadFriends()
  } catch (e) {
    console.error('确认好友失败', e)
  }
}

async function rejectFriend(friendId: number) {
  try {
    await apiRejectFriend(friendId)
    pending.value = pending.value.filter((p) => p.friendId !== friendId)
  } catch (e) {
    console.error('拒绝好友申请失败', e)
  }
}

async function deleteFriend(friendId: number) {
  if (!window.confirm('确定删除该好友吗？删除后将同时清空你们的会话记录')) return
  try {
    await apiDeleteFriend(friendId)
    friends.value = friends.value.filter((f) => f.friendId !== friendId)
    const conv = messageStore.conversations.find((c) => c.ownerId === friendId)
    if (conv && conv.id === messageStore.currentConvId) {
      messageStore.setCurrentConv(null)
    }
    messageStore.setConversations(messageStore.conversations.filter((c) => c.ownerId !== friendId))
    doSearch()
  } catch (e) {
    console.error('删除好友失败', e)
  }
}

function openApplyModal(user: Friend) {
  applyTarget.value = user
  applyMessage.value = ''
}

function closeApplyModal() {
  if (applying.value) return
  applyTarget.value = null
  applyMessage.value = ''
}

async function submitApply() {
  if (!applyTarget.value) return
  applying.value = true
  try {
    await apiApplyFriend(applyTarget.value.username, applyMessage.value.trim() || undefined)
    applyTarget.value = null
    applyMessage.value = ''
    showToast('好友申请已发送')
    doSearch()
  } catch (e) {
    console.error('申请好友失败', e)
  } finally {
    applying.value = false
  }
}

async function startChat(friendId: number) {
  try {
    const res = await getOrCreateSingleChat(friendId)
    const conv = (res as any).data || res
    if (conv?.id) {
      messageStore.setCurrentConv(conv.id)
      router.push('/chat')
    }
  } catch (e) {
    console.error('打开会话失败', e)
  }
}

onMounted(() => {
  wsStore.connect()
  wsStore.onNewMessage((data) => {
    if (data.type === 'friendApply' || data.type === 'friendAccept') {
      loadFriends()
    } else if (data.type === 'friendDelete' && data.userId) {
      const peerId = data.userId
      friends.value = friends.value.filter((f) => f.friendId !== peerId)
      pending.value = pending.value.filter((p) => p.friendId !== peerId)
      removeLocalConversation(peerId)
      showToast('对方已将你删除')
    } else if (data.type === 'presence' && data.userId) {
      const target = friends.value.find((f) => f.friendId === data.userId)
      if (target) {
        target.online = !!data.online
        if (data.lastSeenAt) target.lastSeenAt = data.lastSeenAt
      }
    } else if (data.type === 'msg' && data.senderId !== userStore.user?.id) {
      const conv = messageStore.conversations.find((c) => c.id === data.conversationId)
      if (conv) {
        conv.lastMsgId = data.id
        conv.lastMsgPreview =
          data.contentType === 2 ? '[图片]' : data.contentType === 3 ? '[语音]' : data.content || ''
        conv.lastMsgTime = data.createdAt || ''
        conv.unreadCount = (conv.unreadCount || 0) + 1
      }
      const preview =
        data.contentType === 2 ? '[图片]' : data.contentType === 3 ? '[语音]' : data.content || ''
      if (!conv?.muted) {
        showToast(`收到新消息：${preview.length > 20 ? preview.slice(0, 20) + '...' : preview}`)
        showDesktopNotification(conv?.ownerRemark || conv?.ownerNickname || '新消息', preview, () => {
          router.push('/chat')
        })
        playNotifySound()
      }
    }
  })
  loadFriends()
})

onUnmounted(() => {
  wsStore.onNewMessage(null)
  wsStore.close()
})
</script>

<style scoped>
.friend-page {
  max-width: 820px;
  margin: 0 auto;
  padding: 28px 24px 48px;
  height: 100vh;
  height: 100dvh;
  overflow-y: auto;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.back-btn {
  height: 34px;
  padding: 0 13px;
  border: 1px solid var(--cc-border);
  background: var(--cc-surface);
  color: var(--cc-text-secondary);
  border-radius: 999px;
  font-size: 12.5px;
  box-shadow: var(--cc-shadow-sm);
  transition: all 0.15s;
}

.back-btn:hover {
  border-color: var(--cc-primary);
  color: var(--cc-primary);
  background: var(--cc-primary-soft);
}

.page-header h2 {
  font-size: 22px;
  font-weight: 700;
  color: var(--cc-text);
}

.search-box {
  display: flex;
  gap: 8px;
  align-items: center;
}

.search-box input {
  height: 38px;
  width: 220px;
  padding: 0 13px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface);
  font-size: 13px;
  color: var(--cc-text);
  outline: none;
  transition: border-color 0.18s, box-shadow 0.18s;
}

.search-box input::placeholder {
  color: var(--cc-placeholder);
}

.search-box input:focus {
  border-color: var(--cc-primary);
  box-shadow: 0 0 0 3px var(--cc-focus-ring);
}

.search-box button {
  height: 38px;
  padding: 0 18px;
  background: var(--cc-gradient);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 13px;
  font-weight: 500;
  box-shadow: 0 4px 12px rgba(var(--cc-primary-rgb), 0.25);
  transition: transform 0.15s, filter 0.15s;
}

.search-box button:hover:not(:disabled) {
  transform: translateY(-1px);
  filter: brightness(1.03);
}

.search-box button:disabled {
  opacity: 0.45;
  cursor: not-allowed;
  box-shadow: none;
  transform: none;
}

.section {
  background: var(--cc-surface);
  border: 1px solid var(--cc-border);
  border-radius: var(--cc-radius-lg);
  padding: 18px 20px;
  margin-bottom: 18px;
  box-shadow: var(--cc-shadow-sm);
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.section-title h3 {
  font-size: 14px;
  font-weight: 600;
  color: var(--cc-text-secondary);
}

.section-count {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
  font-size: 11px;
  font-weight: 600;
  line-height: 20px;
  text-align: center;
}

.empty {
  color: var(--cc-text-muted);
  font-size: 13px;
  padding: 20px 0 12px;
  text-align: center;
}

.friend-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 2px;
  border-bottom: 1px solid var(--cc-border-soft);
}

.friend-row:last-child {
  border-bottom: none;
  padding-bottom: 4px;
}

.friend-name {
  display: flex;
  align-items: center;
  gap: 5px;
  flex-wrap: wrap;
  font-size: 14px;
  font-weight: 500;
  color: var(--cc-text);
}

.friend-username {
  color: var(--cc-text-muted);
  font-size: 12px;
  font-weight: 400;
}

.friend-origin {
  color: var(--cc-text-muted);
  font-size: 12px;
  font-weight: 400;
}

.friend-info {
  flex: 1;
  min-width: 0;
}

.friend-status {
  font-size: 11.5px;
  color: var(--cc-text-muted);
  margin-top: 3px;
}

.friend-status.online {
  color: var(--cc-success);
}

.avatar-wrap {
  position: relative;
  flex-shrink: 0;
}

.online-dot {
  position: absolute;
  right: -1px;
  bottom: -1px;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #c0c4cc;
  border: 2px solid var(--cc-surface);
}

.online-dot.online {
  background: var(--cc-success);
}

.friend-actions {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  justify-content: flex-end;
  flex-shrink: 0;
}

.btn-confirm,
.btn-chat,
.btn-add,
.btn-reject,
.btn-delete,
.btn-remark,
.btn-block {
  height: 30px;
  padding: 0 12px;
  border-radius: 8px;
  font-size: 12px;
  border: 1px solid transparent;
  transition: all 0.15s;
  white-space: nowrap;
}

.btn-confirm,
.btn-chat {
  background: var(--cc-primary);
  color: #fff;
  box-shadow: 0 2px 8px rgba(var(--cc-primary-rgb), 0.25);
}

.btn-confirm:hover,
.btn-chat:hover {
  background: var(--cc-primary-600);
  transform: translateY(-1px);
}

.btn-add {
  border-color: var(--cc-primary);
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
  font-weight: 500;
}

.btn-add:hover:not(:disabled) {
  background: var(--cc-primary);
  color: #fff;
}

.btn-add:disabled {
  border-color: var(--cc-border);
  background: var(--cc-surface-2);
  color: var(--cc-text-muted);
  cursor: not-allowed;
}

.btn-remark {
  border-color: var(--cc-border);
  background: var(--cc-surface-2);
  color: var(--cc-text-secondary);
}

.btn-remark:hover {
  border-color: var(--cc-primary);
  color: var(--cc-primary);
  background: var(--cc-primary-soft);
}

.btn-reject,
.btn-delete {
  border-color: var(--cc-border);
  background: var(--cc-surface);
  color: var(--cc-text-secondary);
}

.btn-reject:hover,
.btn-delete:hover {
  border-color: var(--cc-danger-border);
  background: var(--cc-danger-soft);
  color: var(--cc-danger);
}

.btn-block {
  border-color: var(--cc-danger-border);
  background: var(--cc-danger-soft);
  color: var(--cc-danger);
}

.btn-block:hover {
  background: var(--cc-danger);
  color: #fff;
}

.apply-message {
  margin-top: 6px;
  padding: 6px 10px;
  border-radius: 8px;
  background: var(--cc-primary-soft);
  color: var(--cc-text-secondary);
  font-size: 12.5px;
  line-height: 1.5;
  word-break: break-word;
}

.apply-label {
  display: inline-block;
  margin-right: 6px;
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--cc-primary);
  color: #fff;
  font-size: 11px;
  line-height: 16px;
  vertical-align: 1px;
}

.modal-mask {
  position: fixed;
  inset: 0;
  z-index: 50;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: var(--cc-mask);
  backdrop-filter: blur(4px);
}

.modal {
  width: min(420px, 100%);
  padding: 22px;
  border-radius: 18px;
  background: var(--cc-surface);
  box-shadow: 0 24px 60px rgba(15, 23, 42, 0.2);
}

.modal h3 {
  margin: 0 0 8px;
  font-size: 17px;
  color: var(--cc-text);
}

.modal-target {
  margin: 0 0 16px;
  font-size: 13px;
  color: var(--cc-text-secondary);
  line-height: 1.6;
}

.modal-target strong {
  color: var(--cc-text);
}

.modal-username {
  margin-left: 4px;
  color: var(--cc-text-tertiary);
}

.modal-field {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.modal-field label {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--cc-text-secondary);
}

.modal-field textarea {
  width: 100%;
  padding: 10px 12px 24px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface-2);
  color: var(--cc-text);
  font-size: 14px;
  line-height: 1.6;
  font-family: inherit;
  resize: vertical;
  min-height: 88px;
  outline: none;
  transition: border-color 0.18s, box-shadow 0.18s;
}

.modal-field textarea:focus {
  border-color: var(--cc-primary);
  box-shadow: 0 0 0 3px var(--cc-focus-ring);
}

.char-count {
  position: absolute;
  right: 10px;
  bottom: 8px;
  font-size: 11.5px;
  color: var(--cc-text-tertiary);
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}

.btn-cancel,
.btn-send-apply {
  height: 36px;
  padding: 0 16px;
  border-radius: 10px;
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.15s, color 0.15s, border-color 0.15s, opacity 0.15s;
}

.btn-cancel {
  border: 1px solid var(--cc-border);
  background: var(--cc-surface);
  color: var(--cc-text-secondary);
}

.btn-cancel:hover:not(:disabled) {
  background: var(--cc-surface-2);
  color: var(--cc-text);
}

.btn-send-apply {
  border: none;
  background: var(--cc-gradient, linear-gradient(135deg, #5b7cfa 0%, #3b82f6 55%, #22b8cf 100%));
  color: #fff;
}

.btn-send-apply:hover:not(:disabled) {
  filter: brightness(1.04);
}

.btn-cancel:disabled,
.btn-send-apply:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@media (max-width: 640px) {
  .friend-page {
    padding: 18px 14px calc(36px + env(safe-area-inset-bottom));
  }

  .page-header {
    align-items: flex-start;
  }

  .search-box {
    width: 100%;
  }

  .search-box input {
    flex: 1;
    width: auto;
    font-size: 16px;
  }

  .friend-row {
    flex-wrap: wrap;
  }

  .friend-actions {
    width: 100%;
    justify-content: flex-start;
    padding-left: 48px;
  }

  .modal-mask {
    padding: 12px;
  }

  .modal {
    padding: 18px;
  }

  .modal-field textarea {
    font-size: 16px;
  }
}
</style>
