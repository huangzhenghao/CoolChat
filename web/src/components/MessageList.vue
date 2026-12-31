<template>
  <div class="message-list" ref="listRef" @scroll="handleScroll">
    <div v-if="loading" class="loading">加载中...</div>
    <div v-else-if="messages.length === 0" class="empty">暂无消息，开始聊天吧</div>
    <div v-if="!loading && hasMore" class="load-more" @click="handleLoadMore">
      {{ loadingMore ? '加载中...' : '点击加载更早的消息' }}
    </div>
    <template v-for="(msg, idx) in messages" :key="msg.id">
      <div v-if="showDateDivider(idx)" class="date-divider">
        <span>{{ formatDateLabel(msg.createdAt) }}</span>
      </div>
      <div
        class="msg-item"
        :class="{ own: isOwn(msg), highlight: highlightMsgId === msg.id }"
        :data-msg-id="msg.id"
        @contextmenu.prevent.stop="openContextMenu($event, msg)"
        @touchstart.passive="handleTouchStart($event, msg)"
        @touchmove.passive="handleTouchMove"
        @touchend="handleTouchEnd"
        @touchcancel="clearLongPress"
      >
        <UserAvatar :url="getAvatarUrl(msg)" :name="getSenderName(msg)" :size="32" />
        <div class="msg-body">
          <div class="msg-sender">{{ getSenderName(msg) }}</div>
          <div
            v-if="msg.status !== 2 && msg.replyToId"
            class="msg-quote"
            title="点击跳转到原消息"
            @click="handleJump(msg.replyToId)"
          >
            <div class="quote-sender">{{ getReplySenderName(msg) }}</div>
            <div class="quote-content">{{ msg.replyToContent || '' }}</div>
          </div>
          <div v-if="msg.status === 2" class="msg-content recalled">
            消息已撤回
            <button
              v-if="canReedit(msg)"
              type="button"
              class="reedit-btn"
              @click.stop="handleReedit(msg)"
            >
              重新编辑
            </button>
          </div>
          <img
            v-else-if="msg.contentType === 2"
            class="msg-image"
            :src="msg.content"
            alt="图片"
            @click="previewUrl = msg.content"
          />
          <div
            v-else-if="msg.contentType === 3"
            class="msg-content voice-bubble"
            :class="{ playing: playingId === msg.id }"
            :style="{ width: voiceBubbleWidth(msg) }"
            @click="toggleVoice(msg)"
          >
            <button
              type="button"
              class="voice-play-btn"
              :aria-label="playingId === msg.id ? '暂停语音' : '播放语音'"
            >
              <svg v-if="playingId === msg.id" viewBox="0 0 24 24" fill="currentColor">
                <rect x="6" y="5" width="4" height="14" rx="1" />
                <rect x="14" y="5" width="4" height="14" rx="1" />
              </svg>
              <svg v-else viewBox="0 0 24 24" fill="currentColor">
                <path d="M8 5.5v13a1 1 0 0 0 1.5.86l11-6.5a1 1 0 0 0 0-1.72l-11-6.5A1 1 0 0 0 8 5.5z" />
              </svg>
            </button>
            <div class="voice-wave" aria-hidden="true">
              <span
                v-for="(h, i) in VOICE_BARS"
                :key="i"
                :style="{ height: `${h}px`, animationDelay: `${i * 0.07}s` }"
              ></span>
            </div>
            <span class="voice-duration">{{ formatVoiceDuration(msg.duration) }}</span>
          </div>
          <div v-else class="msg-content">{{ msg.content }}</div>
          <div class="msg-time">
            <span>{{ formatTime(msg.createdAt) }}</span>
            <span v-if="isOwn(msg) && msg.status === 0" class="send-state">发送中...</span>
            <span v-else-if="isOwn(msg) && msg.status === 3" class="send-state failed">
              发送失败
              <button class="retry-btn" @click="handleRetry(msg)">重试</button>
            </span>
            <span
              v-else-if="isOwn(msg) && msg.status !== 2 && msg.id > 0"
              class="read-state"
              :class="{ read: msg.id <= (peerLastReadMsgId ?? 0) }"
            >
              {{ msg.id <= (peerLastReadMsgId ?? 0) ? '已读' : '未读' }}
            </span>
          </div>
        </div>
      </div>
    </template>
    <div v-if="previewUrl" class="img-preview-mask" @click="previewUrl = ''">
      <div class="img-preview-content" @click.stop>
        <img :src="previewUrl" alt="图片预览" />
        <a class="img-download" :href="previewUrl" :download="previewFilename" target="_blank" rel="noopener">
          下载图片
        </a>
      </div>
    </div>
    <Teleport to="body">
      <div
        v-if="contextMenu.visible"
        class="context-menu"
        :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }"
        @click.stop
      >
        <button type="button" class="context-menu-item" @click="handleContextReply">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 14L4 9l5-5" />
            <path d="M4 9h10a6 6 0 0 1 6 6v5" />
          </svg>
          引用回复
        </button>
        <button type="button" class="context-menu-item" @click="handleContextForward">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15 14l5-5-5-5" />
            <path d="M20 9H10a6 6 0 0 0-6 6v5" />
          </svg>
          转发消息
        </button>
        <button
          v-if="contextMenu.msg && canRecall(contextMenu.msg)"
          type="button"
          class="context-menu-item danger"
          @click="handleContextRecall"
        >
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M3 6h18" />
            <path d="M8 6V4h8v2" />
            <path d="M19 6l-1 14H6L5 6" />
            <path d="M10 11v6M14 11v6" />
          </svg>
          撤回消息
        </button>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch, nextTick, onMounted, onUnmounted } from 'vue'
import UserAvatar from './UserAvatar.vue'
import { useUserStore } from '../stores/userStore'
import { showToast } from '../utils/toast'
import type { Message } from '../types'

const props = defineProps<{
  messages: Message[]
  loading: boolean
  peerNickname?: string
  peerAvatarUrl?: string
  peerLastReadMsgId?: number
  hasMore?: boolean
  loadingMore?: boolean
  highlightMsgId?: number | null
}>()

const emit = defineEmits<{
  (e: 'recall', msgId: number): void
  (e: 'loadMore'): void
  (e: 'retry', msg: Message): void
  (e: 'reply', msg: Message): void
  (e: 'forward', msg: Message): void
  (e: 'jump', msgId: number): void
  (e: 'reedit', msg: Message): void
}>()

const listRef = ref<HTMLElement | null>(null)
const userStore = useUserStore()
const previewUrl = ref('')
const previewFilename = computed(() => {
  if (!previewUrl.value) return 'image'
  const name = previewUrl.value.split('/').pop()?.split('?')[0]
  return name || 'image'
})

const RECALL_LIMIT_MS = 2 * 60 * 1000
const VOICE_BARS = [6, 11, 16, 9, 20, 13, 7, 15, 19, 10, 14, 8]
const playingId = ref<number | null>(null)
let voiceAudio: HTMLAudioElement | null = null

function voiceDurationOf(msg: Message) {
  return Math.max(1, Math.round(msg.duration || 1))
}

function formatVoiceDuration(seconds?: number) {
  const total = Math.max(1, Math.round(seconds || 0))
  if (total < 60) return `${total}"`
  const m = Math.floor(total / 60)
  const s = total % 60
  return `${m}:${String(s).padStart(2, '0')}`
}

function voiceBubbleWidth(msg: Message) {
  const duration = voiceDurationOf(msg)
  return `${Math.min(260, Math.max(140, 120 + duration * 4))}px`
}

function stopVoice() {
  if (voiceAudio) {
    voiceAudio.pause()
    voiceAudio.src = ''
    voiceAudio = null
  }
  playingId.value = null
}

function toggleVoice(msg: Message) {
  if (msg.status === 2 || !msg.content) return
  if (playingId.value === msg.id) {
    stopVoice()
    return
  }
  stopVoice()
  const audio = new Audio(msg.content)
  voiceAudio = audio
  playingId.value = msg.id
  audio.onended = () => {
    if (voiceAudio === audio) stopVoice()
  }
  audio.onerror = () => {
    if (voiceAudio === audio) {
      stopVoice()
      showToast('语音播放失败')
    }
  }
  audio.play().catch(() => {
    if (voiceAudio === audio) {
      stopVoice()
      showToast('语音播放失败')
    }
  })
}

watch(
  () => props.messages[0]?.conversationId,
  () => stopVoice()
)

function isOwn(msg: Message) {
  return msg.senderId === userStore.user?.id
}

function canRecall(msg: Message) {
  if (!isOwn(msg) || msg.status !== 1 || msg.id <= 0) return false
  const created = new Date(msg.createdAt).getTime()
  if (Number.isNaN(created)) return true
  return Date.now() - created <= RECALL_LIMIT_MS
}

function canReply(msg: Message) {
  return msg.status !== 2 && msg.id > 0
}

function canReedit(msg: Message) {
  return isOwn(msg) && msg.contentType === 1 && !!msg.content
}

function handleReedit(msg: Message) {
  emit('reedit', msg)
}

const contextMenu = ref<{
  visible: boolean
  x: number
  y: number
  msg: Message | null
}>({ visible: false, x: 0, y: 0, msg: null })

let longPressTimer: number | null = null
let touchStartX = 0
let touchStartY = 0
let longPressFired = false
let ignoreNextClick = false
const LONG_PRESS_DELAY = 500

function showContextMenuAt(x: number, y: number, msg: Message) {
  const menuWidth = 148
  const menuHeight = (canRecall(msg) ? 3 : 2) * 38 + 12
  contextMenu.value = {
    visible: true,
    x: Math.max(8, Math.min(x, window.innerWidth - menuWidth - 8)),
    y: Math.max(8, Math.min(y, window.innerHeight - menuHeight - 8)),
    msg,
  }
}

function openContextMenu(e: MouseEvent, msg: Message) {
  if (longPressFired) return
  if (!canReply(msg)) {
    closeContextMenu()
    return
  }
  showContextMenuAt(e.clientX, e.clientY, msg)
}

function clearLongPress() {
  if (longPressTimer) {
    clearTimeout(longPressTimer)
    longPressTimer = null
  }
}

function handleTouchStart(e: TouchEvent, msg: Message) {
  if (e.touches.length !== 1) return
  const touch = e.touches[0]
  touchStartX = touch.clientX
  touchStartY = touch.clientY
  longPressFired = false
  clearLongPress()
  longPressTimer = window.setTimeout(() => {
    longPressTimer = null
    if (!canReply(msg)) return
    longPressFired = true
    ignoreNextClick = true
    window.setTimeout(() => {
      ignoreNextClick = false
    }, 400)
    showContextMenuAt(touchStartX, touchStartY, msg)
  }, LONG_PRESS_DELAY)
}

function handleTouchMove(e: TouchEvent) {
  if (!longPressTimer || e.touches.length === 0) return
  const touch = e.touches[0]
  if (Math.abs(touch.clientX - touchStartX) > 10 || Math.abs(touch.clientY - touchStartY) > 10) {
    clearLongPress()
  }
}

function handleTouchEnd(e: TouchEvent) {
  clearLongPress()
  if (longPressFired) {
    e.preventDefault()
    longPressFired = false
  }
}

function handleWindowClick() {
  if (ignoreNextClick) {
    ignoreNextClick = false
    return
  }
  closeContextMenu()
}

function closeContextMenu() {
  if (contextMenu.value.visible) {
    contextMenu.value.visible = false
    contextMenu.value.msg = null
  }
}

function handleContextReply() {
  const msg = contextMenu.value.msg
  closeContextMenu()
  if (msg) emit('reply', msg)
}

function handleContextForward() {
  const msg = contextMenu.value.msg
  closeContextMenu()
  if (msg) emit('forward', msg)
}

function handleJump(msgId?: number) {
  if (msgId) emit('jump', msgId)
}

function handleWindowKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape') closeContextMenu()
}

onMounted(() => {
  window.addEventListener('click', handleWindowClick)
  window.addEventListener('contextmenu', closeContextMenu)
  window.addEventListener('scroll', closeContextMenu, true)
  window.addEventListener('keydown', handleWindowKeydown)
})

onUnmounted(() => {
  stopVoice()
  clearLongPress()
  window.removeEventListener('click', handleWindowClick)
  window.removeEventListener('contextmenu', closeContextMenu)
  window.removeEventListener('scroll', closeContextMenu, true)
  window.removeEventListener('keydown', handleWindowKeydown)
})

function handleContextRecall() {
  const msg = contextMenu.value.msg
  closeContextMenu()
  if (msg) emit('recall', msg.id)
}

function handleRetry(msg: Message) {
  emit('retry', msg)
}

function getAvatarUrl(msg: Message) {
  if (isOwn(msg)) return userStore.user?.avatarUrl || ''
  return props.peerAvatarUrl || ''
}

function getSenderName(msg: Message) {
  if (isOwn(msg)) return '我'
  return props.peerNickname || '对方'
}

function getReplySenderName(msg: Message) {
  if (msg.replyToSenderId === userStore.user?.id) return '我'
  return msg.replyToSenderName || props.peerNickname || '对方'
}

function isSameDay(a: Date, b: Date) {
  return (
    a.getFullYear() === b.getFullYear() &&
    a.getMonth() === b.getMonth() &&
    a.getDate() === b.getDate()
  )
}

function showDateDivider(index: number) {
  if (index === 0) return true
  const cur = new Date(props.messages[index].createdAt)
  const prev = new Date(props.messages[index - 1].createdAt)
  if (Number.isNaN(cur.getTime()) || Number.isNaN(prev.getTime())) return false
  return !isSameDay(cur, prev)
}

function formatDateLabel(dateStr?: string) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return ''
  const now = new Date()
  const dayMs = 24 * 60 * 60 * 1000
  const todayStart = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime()
  const targetStart = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime()
  if (targetStart === todayStart) return '今天'
  if (targetStart === todayStart - dayMs) return '昨天'
  if (d.getFullYear() === now.getFullYear()) return `${d.getMonth() + 1}月${d.getDate()}日`
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`
}

function formatTime(dateStr?: string) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return ''
  const h = String(d.getHours()).padStart(2, '0')
  const m = String(d.getMinutes()).padStart(2, '0')
  if (isSameDay(d, new Date())) return `${h}:${m}`
  const mm = String(d.getMonth() + 1).padStart(2, '0')
  const dd = String(d.getDate()).padStart(2, '0')
  return `${mm}-${dd} ${h}:${m}`
}

function handleLoadMore() {
  if (props.hasMore && !props.loadingMore) {
    emit('loadMore')
  }
}

function handleScroll() {
  const el = listRef.value
  if (!el) return
  if (el.scrollTop <= 20 && props.hasMore && !props.loadingMore) {
    emit('loadMore')
  }
}

watch(
  () => props.highlightMsgId,
  (id) => {
    if (!id) return
    nextTick(() => {
      const node = listRef.value?.querySelector(`[data-msg-id="${id}"]`) as HTMLElement | null
      if (node) {
        node.scrollIntoView({ block: 'center', behavior: 'smooth' })
      }
    })
  }
)

let prevFirstId: number | null = null
let prevLastId: number | null = null

watch(
  () => `${props.messages.length}-${props.messages[0]?.id ?? ''}-${props.messages[props.messages.length - 1]?.id ?? ''}`,
  () => {
    const el = listRef.value
    const firstId = props.messages[0]?.id ?? null
    const lastId = props.messages[props.messages.length - 1]?.id ?? null

    if (props.messages.length === 0) {
      prevFirstId = null
      prevLastId = null
      return
    }

    const isPrepend = prevFirstId !== null && firstId !== null && firstId < prevFirstId
    const oldHeight = el ? el.scrollHeight : 0
    const oldTop = el ? el.scrollTop : 0

    nextTick(() => {
      const node = listRef.value
      if (!node) return
      if (isPrepend) {
        // 加载更早消息后保持当前阅读位置
        node.scrollTop = node.scrollHeight - oldHeight + oldTop
      } else if (lastId !== prevLastId) {
        node.scrollTop = node.scrollHeight
      }
      prevFirstId = firstId
      prevLastId = lastId
    })
  }
)
</script>

<style scoped>
.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 20px 22px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.msg-item.highlight {
  animation: msg-flash 1.6s ease;
  border-radius: 10px;
}

@keyframes msg-flash {
  0%,
  55% {
    background: rgba(var(--cc-primary-rgb), 0.12);
  }
  100% {
    background: transparent;
  }
}

.date-divider {
  display: flex;
  justify-content: center;
  margin: 4px 0;
}

.date-divider span {
  font-size: 11px;
  color: var(--cc-text-muted);
  background: var(--cc-surface-translucent);
  border: 1px solid var(--cc-border);
  padding: 3px 12px;
  border-radius: 999px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.05);
}

.load-more {
  align-self: center;
  color: var(--cc-primary);
  font-size: 12px;
  padding: 6px 14px;
  cursor: pointer;
  user-select: none;
  background: var(--cc-surface);
  border: 1px solid var(--cc-border);
  border-radius: 999px;
  box-shadow: var(--cc-shadow-sm);
  transition: all 0.15s;
}

.load-more:hover {
  border-color: var(--cc-primary);
  background: var(--cc-primary-soft);
}

.loading,
.empty {
  text-align: center;
  color: var(--cc-text-muted);
  padding: 48px 0;
  font-size: 13px;
}

.msg-item {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.msg-item.own {
  flex-direction: row-reverse;
}

.msg-body {
  max-width: 72%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.msg-item.own .msg-body {
  align-items: flex-end;
}

.msg-sender {
  font-size: 11px;
  color: var(--cc-text-muted);
  margin-bottom: 4px;
  padding: 0 2px;
}

.msg-quote {
  max-width: 100%;
  padding: 6px 10px;
  margin-bottom: 4px;
  border-left: 3px solid var(--cc-primary);
  border-radius: 7px;
  background: var(--cc-quote-bg);
  box-shadow: 0 2px 6px rgba(var(--cc-primary-rgb), 0.06);
  text-align: left;
  cursor: pointer;
  transition: background 0.15s, box-shadow 0.15s;
}

.msg-quote:hover {
  background: var(--cc-quote-bg-hover);
}

.quote-sender {
  font-size: 11px;
  font-weight: 600;
  color: var(--cc-primary);
  margin-bottom: 2px;
}

.quote-content {
  font-size: 12px;
  line-height: 1.45;
  color: var(--cc-text-secondary);
  white-space: pre-wrap;
  word-break: break-word;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.msg-content {
  padding: 9px 13px;
  background: var(--cc-surface);
  border: 1px solid var(--cc-border);
  border-radius: 4px 14px 14px 14px;
  font-size: 14px;
  line-height: 1.55;
  color: var(--cc-text);
  display: inline-block;
  word-break: break-word;
  white-space: pre-wrap;
  box-shadow: var(--cc-msg-other-shadow);
}

.msg-item.own .msg-content {
  background: var(--cc-gradient);
  border-color: transparent;
  color: var(--cc-on-primary);
  border-radius: 14px 4px 14px 14px;
  box-shadow: var(--cc-msg-own-shadow);
}

.voice-bubble {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 9px 14px;
  cursor: pointer;
  user-select: none;
  min-width: 140px;
}

.voice-play-btn {
  width: 28px;
  height: 28px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: rgba(var(--cc-primary-rgb), 0.12);
  color: var(--cc-primary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: transform 0.15s, background 0.15s;
}

.voice-play-btn svg {
  width: 15px;
  height: 15px;
}

.voice-bubble:hover .voice-play-btn {
  transform: scale(1.08);
}

.msg-item.own .voice-play-btn {
  background: rgba(255, 255, 255, 0.24);
  color: var(--cc-on-primary);
}

.voice-wave {
  display: flex;
  align-items: center;
  gap: 3px;
  flex: 1;
  min-width: 60px;
  height: 22px;
}

.voice-wave span {
  width: 3px;
  border-radius: 2px;
  background: var(--cc-primary);
  opacity: 0.65;
  transform-origin: center;
}

.msg-item.own .voice-wave span {
  background: var(--cc-on-primary);
}

.voice-bubble.playing .voice-wave span {
  animation: voice-wave 0.8s ease-in-out infinite;
}

@keyframes voice-wave {
  0%,
  100% {
    transform: scaleY(0.45);
    opacity: 0.55;
  }
  50% {
    transform: scaleY(1);
    opacity: 1;
  }
}

.voice-duration {
  font-size: 11.5px;
  color: var(--cc-text-muted);
  flex-shrink: 0;
  font-variant-numeric: tabular-nums;
}

.msg-item.own .voice-duration {
  color: rgba(255, 255, 255, 0.85);
}

.msg-content.recalled {
  background: var(--cc-surface-2);
  border: 1px dashed var(--cc-border-strong);
  color: var(--cc-text-muted);
  font-style: italic;
  box-shadow: none;
}

.msg-item.own .msg-content.recalled {
  background: var(--cc-surface-2);
  color: var(--cc-text-muted);
}

.reedit-btn {
  margin-left: 8px;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--cc-primary);
  font-size: 12px;
  font-style: normal;
  cursor: pointer;
  transition: opacity 0.15s;
}

.reedit-btn:hover {
  opacity: 0.75;
  text-decoration: underline;
}

.msg-time {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 10.5px;
  color: var(--cc-text-muted);
  margin-top: 4px;
  padding: 0 2px;
}

.msg-image {
  max-width: 240px;
  max-height: 240px;
  border-radius: 12px;
  cursor: zoom-in;
  display: block;
  border: 1px solid var(--cc-border);
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.1), 0 1px 3px rgba(15, 23, 42, 0.05);
  transition: transform 0.16s, box-shadow 0.16s;
}

.msg-image:hover {
  transform: scale(1.015);
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.14);
}

.msg-item.own .msg-image {
  border-color: transparent;
  box-shadow: 0 8px 20px rgba(var(--cc-primary-rgb), 0.18);
}

.img-preview-mask {
  position: fixed;
  inset: 0;
  background: rgba(10, 15, 30, 0.82);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
  cursor: zoom-out;
  padding: 24px;
}

.img-preview-content {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
  cursor: default;
}

.img-preview-mask img {
  max-width: 90vw;
  max-height: 80vh;
  border-radius: 10px;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.45);
}

.img-download {
  padding: 9px 22px;
  border-radius: 999px;
  background: var(--cc-gradient);
  color: #fff;
  font-size: 13px;
  font-weight: 500;
  text-decoration: none;
  cursor: pointer;
  box-shadow: 0 6px 18px rgba(var(--cc-primary-rgb), 0.4);
  transition: transform 0.15s, filter 0.15s;
}

.img-download:hover {
  transform: translateY(-1px);
  filter: brightness(1.05);
}

.read-state {
  color: var(--cc-text-muted);
}

.read-state.read {
  color: var(--cc-primary);
  font-weight: 500;
}

.context-menu {
  position: fixed;
  z-index: 3000;
  min-width: 132px;
  padding: 4px;
  background: var(--cc-surface);
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  box-shadow: var(--cc-shadow-lg);
}

.context-menu-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px 12px;
  border: none;
  border-radius: 7px;
  background: transparent;
  color: var(--cc-text);
  font-size: 13.5px;
  cursor: pointer;
  text-align: left;
  transition: background 0.12s, color 0.12s;
}

.context-menu-item:hover {
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
}

.context-menu-item.danger {
  color: var(--cc-danger);
}

.context-menu-item.danger:hover {
  background: var(--cc-danger-soft);
  color: var(--cc-danger);
}

.context-menu-item svg {
  width: 15px;
  height: 15px;
  flex-shrink: 0;
}

.send-state {
  color: var(--cc-text-muted);
}

.send-state.failed {
  color: var(--cc-danger);
}

.retry-btn {
  margin-left: 2px;
  background: none;
  border: none;
  color: var(--cc-primary);
  font-size: 10.5px;
  cursor: pointer;
  padding: 0;
}

.retry-btn:hover {
  text-decoration: underline;
}

@media (max-width: 768px) {
  .message-list {
    padding: 14px 12px;
    gap: 12px;
  }

  .msg-body {
    max-width: 82%;
  }

  .msg-content {
    font-size: 15px;
  }

  .context-menu {
    min-width: 148px;
  }

  .context-menu-item {
    padding: 11px 14px;
    font-size: 14px;
  }
}
</style>
