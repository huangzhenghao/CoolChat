<template>
  <div
    class="message-input"
    :class="{ 'drag-over': isDragging }"
    @dragover.prevent="handleDragOver"
    @dragleave.prevent="handleDragLeave"
    @drop.prevent="handleDrop"
  >
    <div class="composer">
      <div v-if="replyTo" class="reply-bar">
        <div class="reply-bar-main">
          <span class="reply-bar-sender">回复 {{ getReplySenderName(replyTo) }}</span>
          <span class="reply-bar-content">{{ replyPreview(replyTo) }}</span>
        </div>
        <button type="button" class="reply-cancel" title="取消引用" @click="emit('cancelReply')">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M6 6l12 12M18 6L6 18" />
          </svg>
        </button>
      </div>
      <div v-if="recording" class="recording-bar">
        <span class="recording-dot"></span>
        <div class="recording-wave" aria-hidden="true">
          <span v-for="i in 5" :key="i" :style="{ animationDelay: `${i * 0.12}s` }"></span>
        </div>
        <span class="recording-time">{{ formatRecordTime(recordSeconds) }}</span>
        <span class="recording-hint">录音中，最多 60 秒</span>
        <button type="button" class="record-cancel" @click="cancelRecording">取消</button>
        <button type="button" class="record-send" @click="finishRecording">发送</button>
      </div>
      <textarea
        v-else
        ref="inputRef"
        v-model="inputText"
        class="composer-input"
        rows="1"
        :placeholder="placeholder || '输入消息...'"
        :disabled="disabled || uploading"
        @input="handleInput"
        @paste="handlePaste"
        @keydown="handleKeydown"
      ></textarea>
      <div class="composer-toolbar">
        <div class="toolbar-left">
          <label
            class="tool-btn img-btn"
            :class="{ disabled: uploading || disabled }"
            :title="uploading ? '上传中...' : '发送图片'"
          >
            <span v-if="uploading" class="spinner"></span>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <rect x="3" y="3" width="18" height="18" rx="3" />
              <circle cx="8.5" cy="8.5" r="1.5" />
              <path d="M21 15l-5-5L5 21" />
            </svg>
            <input
              type="file"
              accept="image/jpeg,image/png,image/gif,image/webp"
              hidden
              :disabled="uploading || disabled"
              @change="handleImageChange"
            />
          </label>
          <button
            type="button"
            class="tool-btn mic-btn"
            :class="{ recording }"
            :title="recording ? '结束录音' : '发送语音'"
            :disabled="disabled || uploading"
            @click="recording ? finishRecording() : startRecording()"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <rect x="9" y="2" width="6" height="12" rx="3" />
              <path d="M5 10a7 7 0 0 0 14 0" />
              <line x1="12" y1="17" x2="12" y2="21" />
              <line x1="8" y1="21" x2="16" y2="21" />
            </svg>
          </button>
          <button
            type="button"
            class="tool-btn emoji-btn"
            title="表情"
            :disabled="disabled"
            @click="showEmoji = !showEmoji"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="9" />
              <path d="M8.5 14.5a4 4 0 0 0 7 0" />
              <path d="M9 9.5h.01M15 9.5h.01" />
            </svg>
          </button>
        </div>
        <button class="send-btn" :disabled="!inputText.trim() || disabled || uploading || recording" @click="handleSend">发送</button>
      </div>
      <div v-if="showEmoji" class="emoji-panel" @click.stop>
        <button
          v-for="emoji in emojis"
          :key="emoji"
          type="button"
          class="emoji-item"
          @click="insertEmoji(emoji)"
        >
          {{ emoji }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onUnmounted, ref, watch } from 'vue'
import { uploadImage, uploadVoice } from '../utils/api'
import { showToast } from '../utils/toast'
import { useUserStore } from '../stores/userStore'
import type { Message } from '../types'

const props = defineProps<{
  placeholder?: string
  disabled?: boolean
  replyTo?: Message | null
  peerNickname?: string
}>()

const emit = defineEmits<{
  (e: 'send', content: string): void
  (e: 'sendImage', url: string): void
  (e: 'sendVoice', url: string, duration: number): void
  (e: 'typing'): void
  (e: 'cancelReply'): void
}>()

const userStore = useUserStore()

const inputText = ref('')
const uploading = ref(false)
const showEmoji = ref(false)
const isDragging = ref(false)
const recording = ref(false)
const recordSeconds = ref(0)
const inputRef = ref<HTMLTextAreaElement | null>(null)
const MAX_INPUT_HEIGHT = 200
const MAX_RECORD_SECONDS = 60

let mediaRecorder: MediaRecorder | null = null
let mediaStream: MediaStream | null = null
let recordChunks: Blob[] = []
let recordTimer: number | null = null
let recordStartedAt = 0
let recordCancelled = false
let recordShouldSend = false

const emojis = [
  '😀', '😄', '😁', '😂', '😊', '😍', '😘', '😎',
  '😭', '😅', '🤔', '😴', '😡', '👍', '👏', '🙏',
  '🎉', '❤️', '🔥', '🌹', '☕', '🍺', '🐶', '🐱',
  '🌙', '☀️', '⭐', '💯', '✅', '❌', '😉', '😜',
  '😇', '🥳', '🤝', '💪', '👌', '🙌', '😢', '😱',
]

function handleSend() {
  if (recording.value) return
  const text = inputText.value.trim()
  if (!text) return
  emit('send', text)
  inputText.value = ''
  showEmoji.value = false
}

function setInputText(text: string) {
  inputText.value = text
  showEmoji.value = false
  nextTick(() => {
    resizeInput()
    inputRef.value?.focus()
  })
}

defineExpose({ setInputText })

function pickAudioMimeType() {
  if (typeof MediaRecorder === 'undefined') return ''
  const candidates = ['audio/webm;codecs=opus', 'audio/webm', 'audio/ogg;codecs=opus', 'audio/mp4']
  for (const type of candidates) {
    if (MediaRecorder.isTypeSupported(type)) return type
  }
  return ''
}

function releaseRecordResources() {
  if (recordTimer) {
    clearInterval(recordTimer)
    recordTimer = null
  }
  if (mediaStream) {
    mediaStream.getTracks().forEach((track) => track.stop())
    mediaStream = null
  }
  mediaRecorder = null
  recording.value = false
}

async function startRecording() {
  if (recording.value || uploading.value || props.disabled) return
  if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
    showToast('当前浏览器不支持语音消息')
    return
  }
  try {
    mediaStream = await navigator.mediaDevices.getUserMedia({ audio: true })
  } catch {
    showToast('无法访问麦克风，请检查浏览器权限')
    return
  }
  const mimeType = pickAudioMimeType()
  let recorder: MediaRecorder
  try {
    recorder = mimeType ? new MediaRecorder(mediaStream, { mimeType }) : new MediaRecorder(mediaStream)
  } catch {
    releaseRecordResources()
    showToast('当前浏览器不支持语音录制')
    return
  }
  mediaRecorder = recorder
  recordChunks = []
  recordCancelled = false
  recordShouldSend = false
  recordStartedAt = Date.now()
  recordSeconds.value = 0

  recorder.ondataavailable = (e) => {
    if (e.data && e.data.size > 0) recordChunks.push(e.data)
  }
  recorder.onstop = () => {
    const chunks = recordChunks
    const mime = recorder.mimeType || mimeType || 'audio/webm'
    const duration = Math.max(1, Math.round((Date.now() - recordStartedAt) / 1000))
    const shouldSend = recordShouldSend && !recordCancelled
    releaseRecordResources()
    recordChunks = []
    recordSeconds.value = 0
    if (!shouldSend || chunks.length === 0) return
    const blob = new Blob(chunks, { type: mime.split(';')[0] })
    if (blob.size < 300) {
      showToast('录音时间太短')
      return
    }
    const ext = mime.includes('mp4') ? 'm4a' : mime.includes('ogg') ? 'ogg' : 'webm'
    uploadAndSendVoice(blob, ext, duration)
  }
  recorder.start()
  recording.value = true
  recordTimer = window.setInterval(() => {
    recordSeconds.value = Math.min(
      MAX_RECORD_SECONDS,
      Math.floor((Date.now() - recordStartedAt) / 1000)
    )
    if (recordSeconds.value >= MAX_RECORD_SECONDS) {
      finishRecording()
    }
  }, 200)
}

function finishRecording() {
  if (!recording.value || !mediaRecorder) return
  recordCancelled = false
  recordShouldSend = true
  if (mediaRecorder.state !== 'inactive') {
    mediaRecorder.stop()
  } else {
    releaseRecordResources()
  }
}

function cancelRecording() {
  recordCancelled = true
  recordShouldSend = false
  if (mediaRecorder && mediaRecorder.state !== 'inactive') {
    mediaRecorder.stop()
  } else {
    releaseRecordResources()
    recordSeconds.value = 0
  }
}

function formatRecordTime(seconds: number) {
  const s = Math.max(0, Math.floor(seconds))
  return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
}

async function uploadAndSendVoice(blob: Blob, ext: string, duration: number) {
  uploading.value = true
  try {
    const file = new File([blob], `voice-${Date.now()}.${ext}`, {
      type: blob.type || 'audio/webm',
    })
    const res: any = await uploadVoice(file)
    const url = typeof res === 'string' ? res : res?.data
    if (url) {
      emit('sendVoice', url, duration)
    }
  } catch (err) {
    console.error('上传语音失败', err)
  } finally {
    uploading.value = false
  }
}

onUnmounted(() => {
  recordCancelled = true
  recordShouldSend = false
  if (mediaRecorder && mediaRecorder.state !== 'inactive') {
    try {
      mediaRecorder.stop()
    } catch {
      // 忽略停止异常
    }
  }
  releaseRecordResources()
})

function handleInput() {
  emit('typing')
}

function resizeInput() {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  const computed = window.getComputedStyle(el)
  const cssMax = parseFloat(computed.maxHeight)
  const limit = Number.isFinite(cssMax) ? cssMax : MAX_INPUT_HEIGHT
  const nextHeight = Math.min(el.scrollHeight, limit)
  el.style.height = `${nextHeight}px`
  el.style.overflowY = el.scrollHeight > limit ? 'auto' : 'hidden'
}

watch(inputText, () => {
  nextTick(resizeInput)
})

watch(
  () => props.replyTo,
  (val) => {
    if (val) nextTick(() => inputRef.value?.focus())
  }
)

function replyPreview(msg: Message) {
  if (msg.contentType === 2) return '[图片]'
  if (msg.contentType === 3) return '[语音]'
  return msg.content
}

function getReplySenderName(msg: Message) {
  if (msg.senderId === userStore.user?.id) return '我'
  return props.peerNickname || '对方'
}

function handleKeydown(e: KeyboardEvent) {
  if (e.key !== 'Enter' || e.isComposing) return
  if (e.shiftKey) return
  e.preventDefault()
  handleSend()
}

function insertEmoji(emoji: string) {
  const el = inputRef.value
  if (!el) {
    inputText.value += emoji
    return
  }
  const start = el.selectionStart ?? inputText.value.length
  const end = el.selectionEnd ?? start
  inputText.value = inputText.value.slice(0, start) + emoji + inputText.value.slice(end)
  nextTick(() => {
    el.focus()
    const pos = start + emoji.length
    el.setSelectionRange(pos, pos)
  })
}

async function handleImageChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  await uploadAndSend(file)
}

async function uploadAndSend(file: File) {
  if (!['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)) {
    showToast('仅支持 jpg/png/gif/webp 格式图片')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    showToast('图片大小不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const res: any = await uploadImage(file)
    const url = typeof res === 'string' ? res : res?.data
    if (url) {
      emit('sendImage', url)
    }
  } catch (err) {
    console.error('上传图片失败', err)
  } finally {
    uploading.value = false
  }
}

function handlePaste(e: ClipboardEvent) {
  const items = e.clipboardData?.items
  if (!items) return
  for (const item of Array.from(items)) {
    if (item.type.startsWith('image/')) {
      const file = item.getAsFile()
      if (file) {
        e.preventDefault()
        uploadAndSend(file)
        return
      }
    }
  }
}

function handleDragOver() {
  if (props.disabled || uploading.value) return
  isDragging.value = true
}

function handleDragLeave() {
  isDragging.value = false
}

function handleDrop(e: DragEvent) {
  isDragging.value = false
  if (props.disabled || uploading.value) return
  const files = e.dataTransfer?.files
  if (!files || files.length === 0) return
  const image = Array.from(files).find((f) => f.type.startsWith('image/'))
  if (!image) {
    showToast('仅支持拖拽图片文件')
    return
  }
  uploadAndSend(image)
}
</script>

<style scoped>
.message-input {
  padding: 12px 16px;
  border-top: 1px solid var(--cc-border);
  background: var(--cc-input-bar-bg);
  backdrop-filter: blur(10px);
  box-shadow: var(--cc-input-shadow);
}

.composer {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 6px 8px 8px;
  background: var(--cc-composer-bg);
  border: 1px solid var(--cc-border-strong);
  border-radius: 14px;
  box-shadow: var(--cc-shadow-md);
  transition: border-color 0.18s, box-shadow 0.18s, background 0.18s;
}

.composer-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 4px;
}

.reply-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px 6px 10px;
  border-radius: 9px;
  background: var(--cc-quote-bg);
  border-left: 3px solid var(--cc-primary);
  box-shadow: inset 0 0 0 1px rgba(var(--cc-primary-rgb), 0.08);
}

.reply-bar-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.reply-bar-sender {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--cc-primary);
}

.reply-bar-content {
  font-size: 12px;
  color: var(--cc-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.reply-cancel {
  width: 24px;
  height: 24px;
  border: none;
  border-radius: 6px;
  background: transparent;
  color: var(--cc-text-muted);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.15s, color 0.15s;
}

.reply-cancel svg {
  width: 13px;
  height: 13px;
}

.reply-cancel:hover {
  background: rgba(15, 23, 42, 0.06);
  color: var(--cc-text);
}

.composer:focus-within {
  background: var(--cc-surface);
  border-color: var(--cc-primary);
  box-shadow: 0 0 0 3px var(--cc-focus-ring), 0 10px 24px rgba(var(--cc-primary-rgb), 0.12);
}

.message-input.drag-over .composer {
  background: var(--cc-primary-soft);
  border-color: var(--cc-primary);
  box-shadow: 0 0 0 3px var(--cc-focus-ring);
}

.tool-btn {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--cc-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: background 0.15s, color 0.15s;
}

.tool-btn svg {
  width: 17px;
  height: 17px;
}

.img-btn {
  cursor: pointer;
  user-select: none;
}

.img-btn:hover:not(.disabled),
.mic-btn:hover:not(:disabled),
.emoji-btn:hover:not(:disabled) {
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
}

.mic-btn.recording {
  color: var(--cc-danger);
  background: var(--cc-danger-soft);
}

.recording-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 106px;
  padding: 8px 6px;
}

.recording-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--cc-danger);
  flex-shrink: 0;
  animation: record-pulse 1.2s ease-in-out infinite;
}

.recording-wave {
  display: flex;
  align-items: center;
  gap: 3px;
  height: 24px;
  flex-shrink: 0;
}

.recording-wave span {
  width: 3px;
  height: 8px;
  border-radius: 2px;
  background: var(--cc-primary);
  animation: record-wave 0.9s ease-in-out infinite;
}

.recording-time {
  font-size: 13px;
  font-weight: 600;
  color: var(--cc-text);
  font-variant-numeric: tabular-nums;
  flex-shrink: 0;
}

.recording-hint {
  flex: 1;
  min-width: 80px;
  font-size: 12px;
  color: var(--cc-text-muted);
}

.record-cancel,
.record-send {
  height: 32px;
  padding: 0 14px;
  border-radius: 9px;
  font-size: 12.5px;
  font-weight: 500;
  flex-shrink: 0;
}

.record-cancel {
  border: 1px solid var(--cc-border);
  background: var(--cc-surface);
  color: var(--cc-text-secondary);
}

.record-send {
  border: none;
  background: var(--cc-gradient);
  color: #fff;
  box-shadow: 0 4px 12px rgba(var(--cc-primary-rgb), 0.25);
}

@keyframes record-pulse {
  0%,
  100% {
    opacity: 1;
    transform: scale(1);
  }
  50% {
    opacity: 0.35;
    transform: scale(0.8);
  }
}

@keyframes record-wave {
  0%,
  100% {
    height: 6px;
  }
  50% {
    height: 22px;
  }
}

.img-btn.disabled,
.emoji-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.spinner {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 2px solid rgba(var(--cc-primary-rgb), 0.25);
  border-top-color: var(--cc-primary);
  animation: spin 0.7s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.composer-input {
  display: block;
  width: 100%;
  min-height: 106px;
  max-height: 200px;
  padding: 8px 4px;
  border: none;
  background: transparent;
  font-size: 14px;
  line-height: 18px;
  color: var(--cc-text);
  outline: none;
  resize: none;
  overflow-y: hidden;
}

.composer-input::placeholder {
  color: var(--cc-placeholder);
}

.composer-input:disabled {
  cursor: not-allowed;
}

.send-btn {
  height: 32px;
  padding: 0 18px;
  border: none;
  border-radius: 10px;
  background: var(--cc-gradient);
  color: #fff;
  font-size: 13.5px;
  font-weight: 600;
  flex-shrink: 0;
  box-shadow: 0 6px 16px rgba(var(--cc-primary-rgb), 0.3), inset 0 1px 0 rgba(255, 255, 255, 0.25);
  transition: transform 0.15s, box-shadow 0.15s, filter 0.15s, background 0.15s, color 0.15s;
}

.send-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  filter: brightness(1.03);
  box-shadow: 0 6px 16px rgba(var(--cc-primary-rgb), 0.32);
}

.send-btn:disabled {
  background: var(--cc-disabled-bg);
  color: var(--cc-disabled-text);
  box-shadow: none;
  cursor: not-allowed;
  transform: none;
}

.emoji-panel {
  position: absolute;
  left: 0;
  bottom: calc(100% + 10px);
  width: 332px;
  max-width: calc(100vw - 48px);
  max-height: 220px;
  overflow-y: auto;
  display: grid;
  grid-template-columns: repeat(8, 1fr);
  gap: 4px;
  padding: 10px;
  background: var(--cc-surface);
  border: 1px solid var(--cc-border);
  border-radius: 14px;
  box-shadow: var(--cc-shadow-lg);
  z-index: 40;
}

.emoji-item {
  padding: 5px 0;
  border: none;
  background: transparent;
  font-size: 19px;
  line-height: 1.2;
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.12s, transform 0.12s;
}

@media (max-width: 768px) {
  .message-input {
    padding: 8px 10px calc(8px + env(safe-area-inset-bottom));
  }

  .composer {
    padding: 6px 8px;
  }

  .composer-input {
    min-height: 78px;
    max-height: 30vh;
    padding: 6px 4px;
    font-size: 16px;
    line-height: 22px;
  }

  .recording-bar {
    min-height: 78px;
    flex-wrap: wrap;
    gap: 8px;
  }

  .recording-hint {
    display: none;
  }

  .tool-btn {
    width: 38px;
    height: 38px;
  }

  .tool-btn svg {
    width: 19px;
    height: 19px;
  }

  .send-btn {
    height: 38px;
    padding: 0 18px;
    font-size: 14px;
  }

  .emoji-panel {
    width: min(332px, calc(100vw - 20px));
    bottom: calc(100% + 8px);
  }
}

.emoji-item:hover {
  background: var(--cc-primary-soft);
  transform: scale(1.12);
}
</style>
