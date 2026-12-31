<template>
  <div
    class="chat-page"
    :class="{ 'mobile-chat-open': mobileView === 'chat' && messageStore.currentConvId }"
  >
    <div class="sidebar">
      <nav class="nav-rail" aria-label="主导航">
        <div class="rail-brand">
          <img class="brand-mark" src="/logo.svg" alt="CoolChat" />
        </div>
        <div class="rail-nav">
          <button
            type="button"
            class="rail-item"
            :class="{ active: sidebarTab === 'conversations' }"
            title="会话"
            @click="switchSidebarTab('conversations')"
          >
            <span class="rail-icon-wrap">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.38 8.38 0 0 1 3.8-.9h.5a8.48 8.48 0 0 1 8 8v.5z" />
              </svg>
              <span v-if="totalUnreadCount > 0" class="rail-badge">
                {{ totalUnreadCount > 99 ? '99+' : totalUnreadCount }}
              </span>
            </span>
            <span class="rail-label">会话</span>
          </button>
          <button
            type="button"
            class="rail-item"
            :class="{ active: sidebarTab === 'contacts' }"
            title="联系人"
            @click="switchSidebarTab('contacts')"
          >
            <span class="rail-icon-wrap">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                <circle cx="9" cy="7" r="4" />
                <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
                <path d="M16 3.13a4 4 0 0 1 0 7.75" />
              </svg>
              <span v-if="pendingCount > 0" class="rail-dot"></span>
            </span>
            <span class="rail-label">联系人</span>
          </button>
        </div>
        <div class="rail-footer">
          <button
            type="button"
            class="rail-theme-btn"
            title="外观主题"
            aria-label="外观主题"
            @click="showThemeModal = true"
          >
            <svg v-if="!themeStore.isDark" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="12" cy="12" r="4" />
              <path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M4.93 19.07l1.41-1.41M17.66 6.34l1.41-1.41" />
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z" />
            </svg>
          </button>
        </div>
      </nav>
      <div class="sidebar-panel">
      <div class="sidebar-header">
        <div class="sidebar-title">
          <h2>{{ sidebarTab === 'conversations' ? '会话' : '联系人' }}</h2>
          <span class="sidebar-subtitle">
            {{ sidebarTab === 'conversations' ? (totalUnreadCount > 0 ? `${totalUnreadCount} 条未读消息` : '保持联系，随时开聊') : `${friends.length} 位联系人` }}
          </span>
        </div>
        <button class="header-logout-btn" title="退出登录" aria-label="退出登录" @click="showLogoutConfirm = true">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
            <polyline points="16 17 21 12 16 7" />
            <line x1="21" y1="12" x2="9" y2="12" />
          </svg>
        </button>
      </div>
      <div class="conv-search">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
          <circle cx="11" cy="11" r="7" />
          <path d="M21 21l-4.3-4.3" />
        </svg>
        <input
          v-model="sidebarKeyword"
          type="text"
          :placeholder="sidebarTab === 'conversations' ? '搜索昵称或备注' : '搜索联系人'"
          :aria-label="sidebarTab === 'conversations' ? '搜索会话' : '搜索联系人'"
          @keydown.esc="sidebarKeyword = ''"
        />
        <button v-if="sidebarKeyword" class="conv-search-clear" title="清空搜索" @click="sidebarKeyword = ''">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <path d="M6 6l12 12M18 6L6 18" />
          </svg>
        </button>
      </div>
      <div class="conv-list">
        <Transition name="panel-slide" mode="out-in">
          <div v-if="sidebarTab === 'conversations'" key="conversations" class="panel-content">
            <div
              v-for="conv in filteredConversations"
              :key="conv.id"
              class="conv-item"
              :class="{ active: messageStore.currentConvId === conv.id, muted: conv.muted }"
              @click="selectConv(conv)"
            >
              <UserAvatar :url="conv.ownerAvatarUrl" :name="convDisplayName(conv)" :size="42" />
              <div class="conv-info">
                <div class="conv-top">
                  <div class="conv-name">
                    <span class="conv-name-text">{{ convDisplayName(conv) || '未知' }}</span>
                    <span v-if="conv.pinned" class="conv-tag pinned-tag">置顶</span>
                    <span v-if="conv.muted" class="conv-tag muted-tag">免打扰</span>
                  </div>
                  <span class="conv-time">{{ formatConvTime(conv.lastMsgTime) }}</span>
                </div>
                <div class="conv-bottom">
                  <div class="conv-preview">{{ conv.lastMsgPreview || '暂无消息' }}</div>
                  <span v-if="conv.unreadCount" class="unread-badge" :class="{ muted: conv.muted }">
                    {{ conv.unreadCount > 99 ? '99+' : conv.unreadCount }}
                  </span>
                </div>
              </div>
              <button class="conv-more" title="会话设置" @click.stop="toggleConvMenu(conv.id)">⋯</button>
              <div v-if="menuConvId === conv.id" class="conv-menu" @click.stop>
                <button @click="togglePinned(conv)">{{ conv.pinned ? '取消置顶' : '置顶会话' }}</button>
                <button @click="toggleMuted(conv)">{{ conv.muted ? '取消免打扰' : '消息免打扰' }}</button>
                <button class="danger" @click="clearHistory(conv)">清空聊天记录</button>
              </div>
            </div>
            <div v-if="messageStore.conversations.length === 0" class="conv-empty">
              <p>暂无会话</p>
              <button class="btn-add" @click="router.push('/friends')">去添加好友</button>
            </div>
            <div v-else-if="filteredConversations.length === 0" class="conv-empty">
              <p>未找到匹配的会话</p>
              <button class="btn-add" @click="convKeyword = ''">清空搜索</button>
            </div>
          </div>
          <div v-else key="contacts" class="panel-content">
            <button
              v-if="!contactKeyword.trim()"
              type="button"
              class="contact-entry"
              @click="router.push('/friends')"
            >
              <span class="contact-entry-icon">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
                  <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
                  <circle cx="9" cy="7" r="4" />
                  <path d="M19 8v6M22 11h-6" />
                </svg>
              </span>
              <span class="contact-entry-info">
                <span class="contact-entry-title">新的朋友</span>
                <span class="contact-entry-desc">{{ pendingCount > 0 ? `${pendingCount} 条待处理申请` : '添加与管理好友' }}</span>
              </span>
              <span v-if="pendingCount > 0" class="contact-entry-badge">
                {{ pendingCount > 99 ? '99+' : pendingCount }}
              </span>
              <svg class="contact-entry-arrow" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <polyline points="9 18 15 12 9 6" />
              </svg>
            </button>
            <div v-if="friendsLoading && friends.length === 0" class="conv-empty">
              <p>加载中...</p>
            </div>
            <div v-else-if="friends.length === 0" class="conv-empty">
              <p>暂无联系人</p>
              <button class="btn-add" @click="router.push('/friends')">去添加好友</button>
            </div>
            <div v-else-if="filteredFriends.length === 0" class="conv-empty">
              <p>未找到匹配的联系人</p>
              <button class="btn-add" @click="contactKeyword = ''">清空搜索</button>
            </div>
            <div
              v-for="f in filteredFriends"
              :key="f.friendId"
              class="conv-item contact-item"
              :class="{ active: currentConversation?.ownerId === f.friendId }"
              @click="openFriendChat(f)"
            >
              <div class="contact-avatar-wrap">
                <UserAvatar :url="f.avatarUrl" :name="f.remark || f.nickname" :size="42" />
                <span class="contact-online-dot" :class="{ online: f.online }"></span>
              </div>
              <div class="conv-info">
                <div class="conv-top">
                  <div class="conv-name">
                    <span class="conv-name-text">{{ f.remark || f.nickname || f.username }}</span>
                    <span v-if="f.remark" class="contact-origin">({{ f.nickname }})</span>
                  </div>
                </div>
                <div class="conv-bottom">
                  <div class="conv-preview" :class="{ online: f.online }">
                    {{ contactStatusText(f) }}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </Transition>
      </div>
      <div class="sidebar-footer">
        <div class="user-card" @click="openProfile">
          <UserAvatar :url="userStore.user?.avatarUrl" :name="userStore.user?.nickname" :size="32" />
          <div class="user-meta">
            <span class="user-nickname">{{ userStore.user?.nickname || userStore.user?.username || '' }}</span>
            <span class="profile-hint">查看个人资料</span>
          </div>
        </div>
        <div class="footer-actions">
          <button class="footer-btn" title="好友" aria-label="好友" @click="router.push('/friends')">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
              <circle cx="9" cy="7" r="4" />
              <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
              <path d="M16 3.13a4 4 0 0 1 0 7.75" />
            </svg>
            <span v-if="pendingCount" class="pending-badge">
              {{ pendingCount > 99 ? '99+' : pendingCount }}
            </span>
          </button>
          <button
            class="footer-btn notify-btn"
            :class="{ enabled: notifyEnabled }"
            :title="notifyEnabled ? '点击关闭桌面通知' : '点击开启桌面通知'"
            aria-label="通知"
            @click="toggleNotification"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" />
              <path d="M13.73 21a2 2 0 0 1-3.46 0" />
              <path v-if="!notifyEnabled" d="M3 3l18 18" />
            </svg>
            <span v-if="notifyEnabled" class="notify-dot"></span>
          </button>
        </div>
      </div>
      </div>
    </div>

    <div class="chat-room">
      <template v-if="messageStore.currentConvId">
        <div class="chat-header">
          <button
            class="mobile-back-btn"
            title="返回会话列表"
            aria-label="返回会话列表"
            @click="handleMobileBack"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <path d="M15 18l-6-6 6-6" />
            </svg>
          </button>
          <UserAvatar :url="currentConversation?.ownerAvatarUrl" :name="convDisplayName(currentConversation)" :size="34" />
          <div class="chat-title-wrap">
            <span class="chat-title">{{ convDisplayName(currentConversation) || '会话' }}</span>
            <span class="chat-status" :class="{ online: currentConversation?.peerOnline, typing }">
              {{ chatStatusText }}
            </span>
          </div>
          <button
            class="search-toggle"
            :class="{ active: showSearch }"
            :title="showSearch ? '关闭搜索' : '搜索聊天记录'"
            :aria-label="showSearch ? '关闭搜索' : '搜索聊天记录'"
            @click="toggleSearch"
          >
            <svg v-if="showSearch" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M6 6l12 12M18 6L6 18" />
            </svg>
            <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
              <circle cx="11" cy="11" r="7" />
              <path d="M21 21l-4.3-4.3" />
            </svg>
          </button>
        </div>
        <div v-if="showSearch" class="search-bar">
          <input v-model="searchKeyword" placeholder="搜索聊天记录" @input="onSearchInput" />
          <span v-if="searching" class="search-hint">搜索中...</span>
          <span v-else-if="searched && searchKeyword.trim() && searchResults.length === 0" class="search-hint">
            无匹配结果
          </span>
          <span v-else-if="searchResults.length > 0" class="search-hint">{{ searchResults.length }} 条结果</span>
        </div>
        <div v-if="showSearch && searchResults.length > 0" class="search-results">
          <div
            v-for="item in searchResults"
            :key="item.id"
            class="search-result-item"
            @click="jumpToMessage(item)"
          >
            <div class="search-result-content" v-html="highlightKeyword(item.content)"></div>
            <div class="search-result-meta">{{ formatSearchTime(item.createdAt) }}</div>
          </div>
        </div>
        <MessageList
          :messages="messageStore.messages"
          :loading="messageStore.loading"
          :peer-nickname="convDisplayName(currentConversation)"
          :peer-avatar-url="currentConversation?.ownerAvatarUrl || ''"
          :peer-last-read-msg-id="currentConversation?.peerLastReadMsgId ?? 0"
          :has-more="messageStore.hasMore"
          :loading-more="messageStore.loadingMore"
          :highlight-msg-id="highlightMsgId"
          @recall="handleRecall"
          @load-more="handleLoadMore"
          @retry="handleRetry"
          @reply="handleReply"
          @forward="openForwardModal"
          @jump="jumpToMessageId"
          @reedit="handleReedit"
        />
        <MessageInput
          ref="messageInputRef"
          :reply-to="replyTarget"
          :peer-nickname="convDisplayName(currentConversation)"
          @send="handleSend"
          @send-image="handleSendImage"
          @send-voice="handleSendVoice"
          @typing="handleTyping"
          @cancel-reply="replyTarget = null"
        />
      </template>
      <div v-else class="chat-placeholder">
        <div class="placeholder-icon">💬</div>
        <p>请选择一个会话开始聊天</p>
      </div>
    </div>

    <div v-if="showProfile" class="modal-mask" @click.self="showProfile = false">
      <div class="modal">
        <h3>个人资料</h3>
        <div class="profile-avatar-row">
          <UserAvatar :url="userStore.user?.avatarUrl" :name="userStore.user?.nickname" :size="68" />
          <label class="upload-btn">
            {{ uploading ? '上传中...' : '更换头像' }}
            <input
              type="file"
              accept="image/jpeg,image/png,image/gif,image/webp"
              hidden
              @change="handleAvatarChange"
            />
          </label>
        </div>
        <div class="profile-field">
          <label>昵称</label>
          <input v-model="profileNickname" maxlength="20" placeholder="请输入昵称" />
        </div>
        <div class="modal-actions">
          <button class="btn-cancel" @click="showProfile = false">取消</button>
          <button class="btn-save" :disabled="savingProfile" @click="saveProfile">
            {{ savingProfile ? '保存中...' : '保存' }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="showThemeModal" class="modal-mask" @click.self="showThemeModal = false">
      <div class="modal theme-modal">
        <h3>外观主题</h3>
        <div class="theme-section">
          <span class="theme-label">显示模式</span>
          <div class="theme-options">
            <button
              v-for="m in THEME_MODES"
              :key="m.value"
              type="button"
              class="theme-option"
              :class="{ active: themeStore.mode === m.value }"
              @click="themeStore.setMode(m.value)"
            >
              {{ m.label }}
            </button>
          </div>
        </div>
        <div class="theme-section">
          <span class="theme-label">主题配色</span>
          <div class="palette-grid">
            <button
              v-for="p in THEME_PALETTES"
              :key="p.value"
              type="button"
              class="palette-option"
              :class="{ active: themeStore.palette === p.value }"
              @click="themeStore.setPalette(p.value)"
            >
              <span class="palette-swatch" :style="{ background: p.gradient }"></span>
              {{ p.label }}
            </button>
          </div>
        </div>
        <div class="modal-actions">
          <button class="btn-save" @click="showThemeModal = false">完成</button>
        </div>
      </div>
    </div>

    <div v-if="forwardTarget" class="modal-mask" @click.self="closeForwardModal">
      <div class="modal forward-modal">
        <h3>转发消息</h3>
        <div class="forward-preview">
          <span class="forward-preview-label">转发内容</span>
          <span class="forward-preview-content">{{ forwardPreview }}</span>
        </div>
        <div class="forward-search">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <circle cx="11" cy="11" r="7" />
            <path d="M21 21l-4.3-4.3" />
          </svg>
          <input v-model="forwardKeyword" type="text" placeholder="搜索昵称或备注" />
        </div>
        <div class="forward-list">
          <button
            v-for="conv in forwardConversations"
            :key="conv.id"
            type="button"
            class="forward-item"
            @click="submitForward(conv)"
          >
            <UserAvatar :url="conv.ownerAvatarUrl" :name="convDisplayName(conv)" :size="36" />
            <span class="forward-name">{{ convDisplayName(conv) || '未知' }}</span>
            <span v-if="conv.id === messageStore.currentConvId" class="forward-current">当前会话</span>
          </button>
          <div v-if="forwardConversations.length === 0" class="forward-empty">
            {{ messageStore.conversations.length === 0 ? '暂无可转发的会话' : '没有匹配的会话' }}
          </div>
        </div>
        <div class="modal-actions forward-actions">
          <button class="btn-cancel" @click="closeForwardModal">取消</button>
        </div>
      </div>
    </div>

    <div v-if="showLogoutConfirm" class="modal-mask" @click.self="showLogoutConfirm = false">
      <div class="modal confirm-modal">
        <div class="confirm-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
            <polyline points="16 17 21 12 16 7" />
            <line x1="21" y1="12" x2="9" y2="12" />
          </svg>
        </div>
        <h3>退出登录</h3>
        <p class="confirm-text">确定要退出当前账号吗？退出后需要重新登录。</p>
        <div class="modal-actions confirm-actions">
          <button class="btn-cancel" @click="showLogoutConfirm = false">取消</button>
          <button class="btn-logout-confirm" @click="confirmLogout">退出登录</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import MessageList from '../components/MessageList.vue'
import MessageInput from '../components/MessageInput.vue'
import UserAvatar from '../components/UserAvatar.vue'
import { useMessageStore } from '../stores/messageStore'
import { useUserStore } from '../stores/userStore'
import { useWsStore } from '../stores/wsStore'
import { useThemeStore } from '../stores/themeStore'
import { THEME_MODES, THEME_PALETTES } from '../utils/theme'
import { getConversations, getOrCreateSingleChat, markRead, updateConversationSetting, clearConversationHistory } from '../utils/conversationApi'
import { getFriends, getPendingRequests } from '../utils/friendApi'
import { searchMessages } from '../utils/api'
import { updateProfile, uploadAvatar } from '../utils/userApi'
import { showToast } from '../utils/toast'
import { isNotifyEnabled, playNotifySound, requestNotifyPermission, setNotifyEnabled, showDesktopNotification } from '../utils/webNotify'
import type { Conversation, Friend, Message } from '../types'

const router = useRouter()
const userStore = useUserStore()
const messageStore = useMessageStore()
const wsStore = useWsStore()
const themeStore = useThemeStore()
const showThemeModal = ref(false)
const pendingCount = ref(0)
const showSearch = ref(false)
const searchKeyword = ref('')
const searchResults = ref<Message[]>([])
const searching = ref(false)
const searched = ref(false)
const highlightMsgId = ref<number | null>(null)
const replyTarget = ref<Message | null>(null)
const sidebarTab = ref<'conversations' | 'contacts'>('conversations')
const convKeyword = ref('')
const contactKeyword = ref('')
const friends = ref<Friend[]>([])
const friendsLoading = ref(false)
const mobileView = ref<'list' | 'chat'>('list')
let mobileMediaQuery: MediaQueryList | null = null
let searchTimer: number | null = null
let highlightTimer: number | null = null
let tempMsgSeq = 0
let typingTimer: number | null = null
let lastTypingSentAt = 0
const menuConvId = ref<number | null>(null)
const typing = ref(false)
const notifyEnabled = ref(isNotifyEnabled())

function nextClientMsgId() {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

function formatLocalDateTime(d = new Date()) {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function formatConvTime(dateStr?: string) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return ''
  const now = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  const sameDay =
    d.getFullYear() === now.getFullYear() &&
    d.getMonth() === now.getMonth() &&
    d.getDate() === now.getDate()
  if (sameDay) return `${pad(d.getHours())}:${pad(d.getMinutes())}`
  const yesterday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 1)
  if (
    d.getFullYear() === yesterday.getFullYear() &&
    d.getMonth() === yesterday.getMonth() &&
    d.getDate() === yesterday.getDate()
  ) {
    return '昨天'
  }
  if (d.getFullYear() === now.getFullYear()) {
    return `${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  }
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

function toggleSearch() {
  showSearch.value = !showSearch.value
  if (!showSearch.value) {
    clearSearch()
  }
}

function clearSearch() {
  if (searchTimer) {
    clearTimeout(searchTimer)
    searchTimer = null
  }
  searchKeyword.value = ''
  searchResults.value = []
  searching.value = false
  searched.value = false
}

function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  const kw = searchKeyword.value.trim()
  if (!kw) {
    searchResults.value = []
    searched.value = false
    searching.value = false
    return
  }
  searchTimer = window.setTimeout(doSearch, 300)
}

async function doSearch() {
  const convId = messageStore.currentConvId
  const kw = searchKeyword.value.trim()
  if (!convId || !kw) return
  searching.value = true
  try {
    const res: any = await searchMessages(convId, kw)
    if (convId !== messageStore.currentConvId) return
    searchResults.value = Array.isArray(res) ? res : res?.data || []
    searched.value = true
  } catch (e) {
    console.error('搜索消息失败', e)
  } finally {
    searching.value = false
  }
}

function escapeHtml(text: string) {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function highlightKeyword(text: string) {
  const kw = searchKeyword.value.trim()
  const safe = escapeHtml(text || '')
  if (!kw) return safe
  const escapedKw = escapeHtml(kw).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return safe.replace(new RegExp(escapedKw, 'gi'), (m) => `<mark>${m}</mark>`)
}

function formatSearchTime(dateStr?: string) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function highlightMessage(id: number) {
  highlightMsgId.value = null
  if (highlightTimer) {
    clearTimeout(highlightTimer)
    highlightTimer = null
  }
  nextTick(() => {
    highlightMsgId.value = id
    highlightTimer = window.setTimeout(() => {
      highlightMsgId.value = null
    }, 2000)
  })
}

async function jumpToMessage(msg: Message) {
  const convId = messageStore.currentConvId
  if (!convId) return
  const exists = messageStore.messages.some((m) => m.id === msg.id)
  if (!exists) {
    await messageStore.fetchByAnchor(convId, msg.id)
  }
  highlightMessage(msg.id)
}

function jumpToMessageId(msgId: number) {
  jumpToMessage({ id: msgId } as Message)
}

function handleReply(msg: Message) {
  replyTarget.value = msg
}

const messageInputRef = ref<InstanceType<typeof MessageInput> | null>(null)

function handleReedit(msg: Message) {
  if (msg.contentType !== 1 || !msg.content) return
  messageInputRef.value?.setInputText(msg.content)
}

const showProfile = ref(false)
const showLogoutConfirm = ref(false)
const forwardTarget = ref<Message | null>(null)
const forwardKeyword = ref('')
const profileNickname = ref('')
const uploading = ref(false)
const savingProfile = ref(false)

function openProfile() {
  profileNickname.value = userStore.user?.nickname || ''
  showProfile.value = true
}

async function handleAvatarChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return
  if (!['image/jpeg', 'image/png', 'image/gif', 'image/webp'].includes(file.type)) {
    showToast('仅支持 jpg/png/gif/webp 格式图片')
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    showToast('头像大小不能超过 2MB')
    return
  }
  uploading.value = true
  try {
    const res: any = await uploadAvatar(file)
    const data = res?.data ?? res
    if (data && userStore.user) {
      userStore.setUser({ ...userStore.user, avatarUrl: data.avatarUrl })
      showToast('头像已更新')
    }
  } catch (err) {
    console.error('上传头像失败', err)
  } finally {
    uploading.value = false
  }
}

async function saveProfile() {
  const nickname = profileNickname.value.trim()
  if (!nickname) {
    showToast('昵称不能为空')
    return
  }
  if (nickname.length > 20) {
    showToast('昵称不能超过 20 个字符')
    return
  }
  savingProfile.value = true
  try {
    const res: any = await updateProfile(nickname)
    const data = res?.data ?? res
    if (data && userStore.user) {
      userStore.setUser({ ...userStore.user, nickname: data.nickname })
      showToast('资料已保存')
      showProfile.value = false
    }
  } catch (err) {
    console.error('保存资料失败', err)
  } finally {
    savingProfile.value = false
  }
}

async function loadPendingCount() {
  try {
    const res = await getPendingRequests()
    const list = Array.isArray(res) ? res : (res as any).data || []
    pendingCount.value = list.length
  } catch (e) {
    console.error('加载待确认好友申请失败', e)
  }
}

async function loadFriends() {
  friendsLoading.value = true
  try {
    const res = await getFriends()
    friends.value = Array.isArray(res) ? res : (res as any).data || []
  } catch (e) {
    console.error('加载联系人失败', e)
  } finally {
    friendsLoading.value = false
  }
}

function switchSidebarTab(tab: 'conversations' | 'contacts') {
  if (sidebarTab.value === tab) return
  sidebarTab.value = tab
  menuConvId.value = null
  if (tab === 'contacts') {
    loadFriends()
  }
}

const sidebarKeyword = computed({
  get: () => (sidebarTab.value === 'conversations' ? convKeyword.value : contactKeyword.value),
  set: (value: string) => {
    if (sidebarTab.value === 'conversations') {
      convKeyword.value = value
    } else {
      contactKeyword.value = value
    }
  },
})

const filteredFriends = computed(() => {
  const kw = contactKeyword.value.trim().toLowerCase()
  if (!kw) return friends.value
  return friends.value.filter((f) => {
    const nickname = (f.nickname || '').toLowerCase()
    const remark = (f.remark || '').toLowerCase()
    const username = (f.username || '').toLowerCase()
    return nickname.includes(kw) || remark.includes(kw) || username.includes(kw)
  })
})

const totalUnreadCount = computed(() =>
  messageStore.conversations.reduce((sum, c) => sum + (c.unreadCount || 0), 0)
)

function contactStatusText(friend: Friend) {
  if (friend.online) return '在线'
  if (friend.lastSeenAt) return `最后在线 ${formatLastSeen(friend.lastSeenAt)}`
  return '离线'
}

async function openFriendChat(friend: Friend) {
  try {
    const res: any = await getOrCreateSingleChat(friend.friendId)
    const conv = res?.data ?? res
    if (!conv?.id) return
    let target = messageStore.conversations.find((c) => c.id === conv.id)
    if (!target) {
      await loadConversations()
      target = messageStore.conversations.find((c) => c.id === conv.id)
    }
    if (target) {
      sidebarTab.value = 'conversations'
      selectConv(target)
    }
  } catch (e) {
    console.error('打开会话失败', e)
  }
}

const currentConversation = computed(() =>
  messageStore.conversations.find((c) => c.id === messageStore.currentConvId)
)

function convDisplayName(conv?: Conversation | null) {
  if (!conv) return ''
  return conv.ownerRemark || conv.ownerNickname || ''
}

const filteredConversations = computed(() => {
  const kw = convKeyword.value.trim().toLowerCase()
  if (!kw) return messageStore.conversations
  return messageStore.conversations.filter((c) => {
    const nickname = (c.ownerNickname || '').toLowerCase()
    const remark = (c.ownerRemark || '').toLowerCase()
    return nickname.includes(kw) || remark.includes(kw)
  })
})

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

const chatStatusText = computed(() => {
  if (typing.value) return '对方正在输入...'
  const conv = currentConversation.value
  if (!conv) return ''
  if (conv.peerOnline) return '在线'
  if (conv.peerLastSeenAt) return `最后在线 ${formatLastSeen(conv.peerLastSeenAt)}`
  return '离线'
})

function sortConversations() {
  messageStore.conversations.sort((a, b) => {
    const pa = a.pinned ? 1 : 0
    const pb = b.pinned ? 1 : 0
    if (pa !== pb) return pb - pa
    return (b.lastMsgTime || '').localeCompare(a.lastMsgTime || '')
  })
}

function toggleConvMenu(convId: number) {
  menuConvId.value = menuConvId.value === convId ? null : convId
}

function closeConvMenu() {
  menuConvId.value = null
}

async function togglePinned(conv: Conversation) {
  menuConvId.value = null
  try {
    const next = !conv.pinned
    await updateConversationSetting(conv.id, { pinned: next })
    conv.pinned = next
    sortConversations()
    showToast(next ? '会话已置顶' : '已取消置顶')
  } catch (e) {
    console.error('设置置顶失败', e)
  }
}

async function toggleMuted(conv: Conversation) {
  menuConvId.value = null
  try {
    const next = !conv.muted
    await updateConversationSetting(conv.id, { muted: next })
    conv.muted = next
    showToast(next ? '已开启消息免打扰' : '已关闭消息免打扰')
  } catch (e) {
    console.error('设置免打扰失败', e)
  }
}

async function clearHistory(conv: Conversation) {
  menuConvId.value = null
  if (!window.confirm('确定清空该会话的聊天记录吗？仅对你可见')) return
  try {
    await clearConversationHistory(conv.id)
    conv.lastMsgPreview = ''
    conv.unreadCount = 0
    if (conv.id === messageStore.currentConvId) {
      messageStore.clearMessages()
    }
    showToast('聊天记录已清空')
  } catch (e) {
    console.error('清空聊天记录失败', e)
  }
}

async function toggleNotification() {
  if (notifyEnabled.value) {
    setNotifyEnabled(false)
    notifyEnabled.value = false
    showToast('桌面通知已关闭')
    return
  }
  const ok = await requestNotifyPermission()
  notifyEnabled.value = ok
  setNotifyEnabled(ok)
  if (ok) {
    showToast('桌面通知已开启')
  } else {
    showToast('浏览器未授予通知权限')
  }
}

function handleTyping() {
  const convId = messageStore.currentConvId
  if (!convId) return
  const now = Date.now()
  if (now - lastTypingSentAt < 2000) return
  lastTypingSentAt = now
  wsStore.send({ type: 'typing', conversationId: convId })
}

function clearTyping() {
  typing.value = false
  if (typingTimer) {
    clearTimeout(typingTimer)
    typingTimer = null
  }
}

async function loadConversations() {
  try {
    const res = await getConversations()
    const convos = Array.isArray(res) ? res : (res as any).data || []
    messageStore.setConversations(convos)
    if (messageStore.currentConvId) {
      const current = convos.find((c: Conversation) => c.id === messageStore.currentConvId)
      if (current) current.unreadCount = 0
    }
  } catch (e) {
    console.error('加载会话失败', e)
  }
}

function selectConv(conv: Conversation) {
  if (!conv.id) return
  showSearch.value = false
  clearSearch()
  highlightMsgId.value = null
  replyTarget.value = null
  menuConvId.value = null
  clearTyping()
  messageStore.setCurrentConv(conv.id)
  mobileView.value = 'chat'
  if (conv.unreadCount) conv.unreadCount = 0
  messageStore.fetchHistory(conv.id)
  markRead(conv.id).catch((e) => console.error('标记已读失败', e))
}

function handleMobileBack() {
  mobileView.value = 'list'
  closeConvMenu()
}

function handleMobileMediaChange(e: MediaQueryListEvent) {
  if (e.matches && messageStore.currentConvId) {
    mobileView.value = 'chat'
  }
}

function sendMessageOptimistic(content: string, contentType: number, replyTo?: Message | null, duration?: number) {
  const convId = messageStore.currentConvId
  if (!convId) return
  clearTyping()
  const clientMsgId = nextClientMsgId()
  const replyInfo =
    replyTo && replyTo.id > 0
      ? {
          replyToId: replyTo.id,
          replyToSenderId: replyTo.senderId,
          replyToSenderName:
            replyTo.senderId === userStore.user?.id
              ? '我'
              : convDisplayName(currentConversation.value) || '对方',
          replyToContent:
            replyTo.contentType === 2
              ? '[图片]'
              : replyTo.contentType === 3
                ? '[语音]'
                : replyTo.content.slice(0, 100),
        }
      : {}
  const temp: Message = {
    id: -(Date.now() + ++tempMsgSeq),
    conversationId: convId,
    senderId: userStore.user?.id ?? 0,
    contentType,
    content,
    duration: contentType === 3 ? duration : undefined,
    status: 0,
    createdAt: formatLocalDateTime(),
    clientMsgId,
    ...replyInfo,
  }
  messageStore.addMessage(temp)
  const payload: Record<string, unknown> = {
    type: 'msg',
    conversationId: convId,
    content,
    contentType,
    clientMsgId,
  }
  if (contentType === 3 && duration) {
    payload.duration = duration
  }
  if ('replyToId' in replyInfo) {
    payload.replyToId = replyInfo.replyToId
  }
  const sent = wsStore.send(payload)
  if (!sent) {
    messageStore.markStatus(clientMsgId, 3)
    showToast('连接已断开，请稍后重试')
  }
}

function handleSend(content: string) {
  sendMessageOptimistic(content, 1, replyTarget.value)
  replyTarget.value = null
}

function handleSendImage(url: string) {
  sendMessageOptimistic(url, 2, replyTarget.value)
  replyTarget.value = null
}

function handleSendVoice(url: string, duration: number) {
  sendMessageOptimistic(url, 3, replyTarget.value, duration)
  replyTarget.value = null
}

function handleRetry(msg: Message) {
  if (!msg.clientMsgId || msg.id > 0) return
  messageStore.markStatus(msg.clientMsgId, 0)
  const payload: Record<string, unknown> = {
    type: 'msg',
    conversationId: msg.conversationId,
    content: msg.content,
    contentType: msg.contentType,
    clientMsgId: msg.clientMsgId,
  }
  if (msg.contentType === 3 && msg.duration) {
    payload.duration = msg.duration
  }
  if (msg.replyToId) {
    payload.replyToId = msg.replyToId
  }
  const sent = wsStore.send(payload)
  if (!sent) {
    messageStore.markStatus(msg.clientMsgId, 3)
    showToast('连接已断开，请稍后重试')
  }
}

function handleLoadMore() {
  if (messageStore.currentConvId) {
    messageStore.fetchMore(messageStore.currentConvId)
  }
}

function handleRecall(msgId: number) {
  const sent = wsStore.send({ type: 'recall', msgId })
  if (!sent) {
    showToast('连接已断开，请稍后重试')
  }
}

const forwardPreview = computed(() => {
  if (!forwardTarget.value) return ''
  if (forwardTarget.value.contentType === 2) return '[图片]'
  if (forwardTarget.value.contentType === 3) return '[语音]'
  return forwardTarget.value.content
})

const forwardConversations = computed(() => {
  const kw = forwardKeyword.value.trim().toLowerCase()
  if (!kw) return messageStore.conversations
  return messageStore.conversations.filter((c) => {
    const nickname = (c.ownerNickname || '').toLowerCase()
    const remark = (c.ownerRemark || '').toLowerCase()
    return nickname.includes(kw) || remark.includes(kw)
  })
})

function openForwardModal(msg: Message) {
  if (msg.status === 2) return
  forwardTarget.value = msg
  forwardKeyword.value = ''
}

function closeForwardModal() {
  forwardTarget.value = null
  forwardKeyword.value = ''
}

function submitForward(conv: Conversation) {
  const msg = forwardTarget.value
  if (!msg || !conv.id) return
  const clientMsgId = nextClientMsgId()
  const contentType = msg.contentType
  const content = msg.content
  const duration = contentType === 3 ? msg.duration : undefined
  const isCurrent = conv.id === messageStore.currentConvId
  if (isCurrent) {
    messageStore.addMessage({
      id: -(Date.now() + ++tempMsgSeq),
      conversationId: conv.id,
      senderId: userStore.user?.id ?? 0,
      contentType,
      content,
      duration,
      status: 0,
      createdAt: formatLocalDateTime(),
      clientMsgId,
    })
  }
  const sent = wsStore.send({
    type: 'msg',
    conversationId: conv.id,
    content,
    contentType,
    clientMsgId,
    ...(duration ? { duration } : {}),
  })
  closeForwardModal()
  if (!sent) {
    if (isCurrent) messageStore.markStatus(clientMsgId, 3)
    showToast('连接已断开，请稍后重试')
    return
  }
  showToast(`已转发给 ${convDisplayName(conv) || '对方'}`)
}

function confirmLogout() {
  showLogoutConfirm.value = false
  handleLogout()
}

function handleLogout() {
  forwardTarget.value = null
  replyTarget.value = null
  mobileView.value = 'list'
  wsStore.close()
  messageStore.setCurrentConv(null)
  messageStore.clearMessages()
  messageStore.setConversations([])
  userStore.logout()
  router.push('/')
}

onMounted(() => {
  wsStore.connect()
  wsStore.onReconnected(() => {
    loadConversations()
    loadFriends()
    if (messageStore.currentConvId) {
      if (messageStore.messages.some((m) => m.id > 0)) {
        messageStore.syncAfter(messageStore.currentConvId)
      } else {
        messageStore.fetchHistory(messageStore.currentConvId)
      }
      markRead(messageStore.currentConvId).catch((e) => console.error('标记已读失败', e))
    }
  })
  wsStore.onNewMessage((data) => {
    if (data.type === 'msg' && data.id && data.conversationId) {
      const msg: Message = {
        id: data.id,
        conversationId: data.conversationId,
        senderId: data.senderId ?? 0,
        contentType: data.contentType ?? 1,
        content: data.content ?? '',
        duration: data.duration,
        status: data.status ?? 1,
        clientMsgId: data.clientMsgId,
        replyToId: data.replyToId,
        replyToSenderId: data.replyToSenderId,
        replyToSenderName: data.replyToSenderName,
        replyToContent: data.replyToContent,
        createdAt: data.createdAt ?? '',
      }
      const isOwn = data.senderId === userStore.user?.id
      const isCurrent = data.conversationId === messageStore.currentConvId
      if (isCurrent) {
        if (data.clientMsgId) {
          messageStore.replaceByClientMsgId(data.clientMsgId, msg)
        } else if (!messageStore.messages.some((m) => m.id === msg.id)) {
          messageStore.addMessage(msg)
        }
        if (!isOwn) {
          clearTyping()
          markRead(data.conversationId).catch((e) => console.error('标记已读失败', e))
        }
      }
      const conv = messageStore.conversations.find((c) => c.id === data.conversationId)
      if (conv) {
        conv.lastMsgId = msg.id
        conv.lastMsgPreview =
          msg.contentType === 2 ? '[图片]' : msg.contentType === 3 ? '[语音]' : msg.content
        conv.lastMsgTime = msg.createdAt
        if (!isCurrent && !isOwn) {
          conv.unreadCount = (conv.unreadCount || 0) + 1
        }
      } else if (!isOwn) {
        loadConversations()
      }
      if (!isOwn) {
        const muted = !!conv?.muted
        if (!muted && (!isCurrent || document.hidden)) {
          const preview =
            msg.contentType === 2 ? '[图片]' : msg.contentType === 3 ? '[语音]' : msg.content
          showDesktopNotification(convDisplayName(conv) || '新消息', preview, () => {
            if (conv) selectConv(conv)
          })
          playNotifySound()
        }
      }
    } else if (data.type === 'read' && data.conversationId) {
      const conv = messageStore.conversations.find((c) => c.id === data.conversationId)
      if (conv && data.userId !== userStore.user?.id) {
        conv.peerLastReadMsgId = data.lastReadMsgId
      }
    } else if (data.type === 'recall' && data.msgId) {
      const target = messageStore.messages.find((m) => m.id === data.msgId)
      if (target) {
        target.status = 2
      }
      if (replyTarget.value?.id === data.msgId) {
        replyTarget.value = null
      }
      const conv = messageStore.conversations.find((c) => c.id === data.conversationId)
      if (conv && conv.lastMsgId === data.msgId) {
        conv.lastMsgPreview = '消息已撤回'
      }
    } else if (data.type === 'ack' && data.clientMsgId) {
      messageStore.confirmMessage(data.clientMsgId, data.msgId ?? 0)
    } else if (data.type === 'presence' && data.userId) {
      messageStore.conversations.forEach((c) => {
        if (c.ownerId === data.userId) {
          c.peerOnline = !!data.online
          if (data.lastSeenAt) c.peerLastSeenAt = data.lastSeenAt
        }
      })
      friends.value.forEach((f) => {
        if (f.friendId === data.userId) {
          f.online = !!data.online
          if (data.lastSeenAt) f.lastSeenAt = data.lastSeenAt
        }
      })
    } else if (data.type === 'typing' && data.conversationId && data.userId !== userStore.user?.id) {
      if (data.conversationId === messageStore.currentConvId) {
        typing.value = true
        if (typingTimer) clearTimeout(typingTimer)
        typingTimer = window.setTimeout(() => {
          typing.value = false
          typingTimer = null
        }, 3000)
      }
    } else if (data.type === 'friendApply') {
      loadPendingCount()
      showToast('收到新的好友申请')
    } else if (data.type === 'friendAccept') {
      loadFriends()
      showToast('对方已通过你的好友申请')
    } else if (data.type === 'friendDelete' && data.userId) {
      const peerId = data.userId
      const conv = messageStore.conversations.find((c) => c.ownerId === peerId)
      if (conv && conv.id === messageStore.currentConvId) {
        messageStore.setCurrentConv(null)
        mobileView.value = 'list'
      }
      messageStore.setConversations(messageStore.conversations.filter((c) => c.ownerId !== peerId))
      friends.value = friends.value.filter((f) => f.friendId !== peerId)
      showToast('对方已将你删除')
    } else if (data.type === 'error') {
      if (data.clientMsgId) {
        messageStore.markStatus(data.clientMsgId, 3)
      }
      showToast(data.message || '操作失败')
    }
  })
  window.addEventListener('click', closeConvMenu)
  mobileMediaQuery = window.matchMedia('(max-width: 768px)')
  mobileMediaQuery.addEventListener('change', handleMobileMediaChange)
  if (messageStore.currentConvId) {
    mobileView.value = 'chat'
  }
  loadConversations()
  loadPendingCount()
  loadFriends()
  if (messageStore.currentConvId) {
    messageStore.fetchHistory(messageStore.currentConvId)
    markRead(messageStore.currentConvId).catch((e) => console.error('标记已读失败', e))
  }
})

onUnmounted(() => {
  if (searchTimer) clearTimeout(searchTimer)
  if (highlightTimer) clearTimeout(highlightTimer)
  clearTyping()
  if (mobileMediaQuery) {
    mobileMediaQuery.removeEventListener('change', handleMobileMediaChange)
    mobileMediaQuery = null
  }
  window.removeEventListener('click', closeConvMenu)
  wsStore.onReconnected(null)
  wsStore.onNewMessage(null)
  wsStore.close()
})
</script>

<style scoped>
.chat-page {
  display: flex;
  height: 100vh;
  height: 100dvh;
  overflow: hidden;
  background:
    radial-gradient(circle at 15% 10%, var(--cc-glow-1), transparent 42%),
    radial-gradient(circle at 85% 90%, var(--cc-glow-2), transparent 40%),
    var(--cc-bg);
}

.sidebar {
  width: 364px;
  flex-shrink: 0;
  border-right: 1px solid var(--cc-border);
  display: flex;
  flex-direction: row;
  background: var(--cc-sidebar-bg);
  box-shadow: var(--cc-sidebar-shadow);
  z-index: 2;
}

.nav-rail {
  width: 64px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 16px 0 14px;
  background: var(--cc-rail-bg);
  border-right: 1px solid var(--cc-border-soft);
}

.rail-brand {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 4px;
}

.rail-nav {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  width: 100%;
}

.rail-footer {
  position: relative;
  margin-top: auto;
  width: 100%;
  display: flex;
  justify-content: center;
  padding-top: 12px;
}

.rail-footer::before {
  content: '';
  position: absolute;
  top: 0;
  left: 16px;
  right: 16px;
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--cc-border), transparent);
}

.rail-theme-btn {
  position: relative;
  width: 44px;
  height: 44px;
  border-radius: 14px;
  border: 1px solid rgba(var(--cc-primary-rgb), 0.2);
  background: linear-gradient(135deg, rgba(var(--cc-primary-rgb), 0.16), rgba(var(--cc-primary-rgb), 0.06));
  color: var(--cc-primary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.28), 0 5px 14px rgba(var(--cc-primary-rgb), 0.12);
  transition: transform 0.22s ease, box-shadow 0.22s ease, background 0.22s ease, color 0.22s ease, border-color 0.22s ease;
}

.rail-theme-btn svg {
  width: 21px;
  height: 21px;
  transition: transform 0.45s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.rail-theme-btn:hover {
  color: var(--cc-on-primary);
  background: var(--cc-gradient);
  border-color: transparent;
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(var(--cc-primary-rgb), 0.35), inset 0 1px 0 rgba(255, 255, 255, 0.3);
}

.rail-theme-btn:hover svg {
  transform: rotate(45deg) scale(1.06);
}

.rail-theme-btn:active {
  transform: translateY(0) scale(0.94);
}

.rail-item {
  position: relative;
  width: 48px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  padding: 8px 0 7px;
  border: none;
  border-radius: 14px;
  background: transparent;
  color: var(--cc-text-muted);
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, transform 0.18s ease;
}

.rail-item:hover {
  color: var(--cc-primary);
  background: rgba(var(--cc-primary-rgb), 0.08);
}

.rail-item.active {
  color: var(--cc-primary);
  background: linear-gradient(135deg, rgba(var(--cc-primary-rgb), 0.18), rgba(var(--cc-primary-rgb), 0.08));
  box-shadow: inset 0 0 0 1px rgba(var(--cc-primary-rgb), 0.18), 0 4px 12px rgba(var(--cc-primary-rgb), 0.1);
}

.rail-item.active::before {
  content: '';
  position: absolute;
  left: -8px;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 24px;
  border-radius: 0 4px 4px 0;
  background: var(--cc-primary);
  box-shadow: 0 0 10px rgba(var(--cc-primary-rgb), 0.55);
}

.rail-icon-wrap {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.rail-icon-wrap svg {
  width: 22px;
  height: 22px;
}

.rail-label {
  font-size: 10.5px;
  font-weight: 500;
  line-height: 1;
  letter-spacing: 0.2px;
}

.rail-item.active .rail-label {
  font-weight: 600;
}

.rail-badge {
  position: absolute;
  top: -6px;
  right: -10px;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  border-radius: 999px;
  background: var(--cc-danger);
  color: #fff;
  font-size: 9px;
  font-weight: 600;
  line-height: 16px;
  text-align: center;
  border: 1.5px solid var(--cc-surface);
  box-shadow: 0 2px 6px rgba(239, 68, 68, 0.35);
}

.rail-dot {
  position: absolute;
  top: -2px;
  right: -3px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--cc-danger);
  border: 1.5px solid var(--cc-surface);
  box-shadow: 0 0 0 2px rgba(239, 68, 68, 0.15);
}

.sidebar-panel {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.sidebar-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 18px 14px 14px 16px;
  border-bottom: 1px solid var(--cc-border-soft);
  background: var(--cc-sidebar-header-bg);
}

.sidebar-title {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: block;
  box-shadow: 0 6px 14px rgba(var(--cc-primary-rgb), 0.32), inset 0 1px 0 rgba(255, 255, 255, 0.4);
}

.sidebar-title h2 {
  font-size: 19px;
  font-weight: 700;
  color: var(--cc-text);
}

.sidebar-subtitle {
  font-size: 11px;
  color: var(--cc-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sidebar-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 10px 12px;
  border-top: 1px solid var(--cc-border);
  background: var(--cc-sidebar-footer-bg);
  box-shadow: var(--cc-footer-shadow);
  flex-shrink: 0;
}

.user-card {
  display: flex;
  align-items: center;
  gap: 9px;
  flex: 1;
  min-width: 0;
  padding: 4px 6px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.15s;
}

.user-card:hover {
  background: var(--cc-surface-2);
}

.user-meta {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.user-nickname {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13px;
  font-weight: 600;
  color: var(--cc-text);
}

.profile-hint {
  font-size: 10.5px;
  color: var(--cc-text-muted);
}

.footer-actions {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}

.footer-btn,
.header-logout-btn {
  position: relative;
  width: 32px;
  height: 32px;
  border-radius: 9px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--cc-text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all 0.15s;
}

.footer-btn svg,
.header-logout-btn svg {
  width: 17px;
  height: 17px;
}

.footer-btn:hover {
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
}

.footer-btn.notify-btn.enabled {
  color: var(--cc-success-strong);
  background: var(--cc-success-soft);
}

.footer-btn.notify-btn.enabled:hover {
  color: var(--cc-success-strong);
  background: var(--cc-success-soft-hover);
}

.header-logout-btn:hover {
  background: var(--cc-danger-soft);
  color: var(--cc-danger);
}

.notify-dot {
  position: absolute;
  top: 5px;
  right: 5px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--cc-success);
  border: 1.5px solid var(--cc-surface);
}

.pending-badge {
  position: absolute;
  top: -3px;
  right: -4px;
  min-width: 15px;
  height: 15px;
  padding: 0 4px;
  border-radius: 999px;
  background: var(--cc-danger);
  color: #fff;
  font-size: 9.5px;
  font-weight: 600;
  line-height: 15px;
  text-align: center;
  border: 1.5px solid var(--cc-surface);
}

.conv-search {
  position: relative;
  display: flex;
  align-items: center;
  height: 36px;
  margin: 10px 12px 4px;
  padding: 0 10px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface);
  box-shadow: inset 0 1px 2px rgba(15, 23, 42, 0.04);
  transition: border-color 0.15s, box-shadow 0.15s, background 0.15s;
}

.conv-search:focus-within {
  background: var(--cc-surface);
  border-color: var(--cc-primary);
  box-shadow: 0 0 0 3px var(--cc-focus-ring), 0 4px 12px rgba(var(--cc-primary-rgb), 0.08);
}

.conv-search > svg {
  width: 15px;
  height: 15px;
  color: var(--cc-text-muted);
  flex-shrink: 0;
}

.conv-search input {
  flex: 1;
  min-width: 0;
  height: 100%;
  padding: 0 8px;
  border: none;
  background: transparent;
  font-size: 13px;
  color: var(--cc-text);
  outline: none;
}

.conv-search input::placeholder {
  color: var(--cc-placeholder);
}

.conv-search-clear {
  width: 22px;
  height: 22px;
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

.conv-search-clear svg {
  width: 12px;
  height: 12px;
}

.conv-search-clear:hover {
  background: rgba(15, 23, 42, 0.06);
  color: var(--cc-text);
}

.conv-list {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 8px 8px 12px;
}

.panel-content {
  display: flex;
  flex-direction: column;
}

.panel-slide-enter-active,
.panel-slide-leave-active {
  transition: opacity 0.16s ease, transform 0.16s ease;
}

.panel-slide-enter-from {
  opacity: 0;
  transform: translateX(10px);
}

.panel-slide-leave-to {
  opacity: 0;
  transform: translateX(-10px);
}

.contact-entry {
  display: flex;
  align-items: center;
  gap: 11px;
  width: 100%;
  padding: 10px;
  margin-bottom: 6px;
  border: none;
  border-radius: 12px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  transition: background 0.15s, box-shadow 0.15s;
}

.contact-entry:hover {
  background: var(--cc-hover-gradient);
  box-shadow: 0 3px 10px rgba(15, 23, 42, 0.04);
}

.contact-entry-icon {
  width: 42px;
  height: 42px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: linear-gradient(135deg, rgba(var(--cc-primary-rgb), 0.18), rgba(var(--cc-primary-rgb), 0.08));
  color: var(--cc-primary);
}

.contact-entry-icon svg {
  width: 21px;
  height: 21px;
}

.contact-entry-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.contact-entry-title {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--cc-text);
}

.contact-entry-desc {
  font-size: 11.5px;
  color: var(--cc-text-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.contact-entry-badge {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: var(--cc-danger);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  line-height: 20px;
  text-align: center;
  flex-shrink: 0;
  box-shadow: 0 2px 6px rgba(239, 68, 68, 0.3);
}

.contact-entry-arrow {
  width: 16px;
  height: 16px;
  color: var(--cc-text-muted);
  flex-shrink: 0;
}

.contact-avatar-wrap {
  position: relative;
  flex-shrink: 0;
}

.contact-online-dot {
  position: absolute;
  right: -1px;
  bottom: -1px;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #c0c4cc;
  border: 2px solid var(--cc-surface);
}

.contact-online-dot.online {
  background: var(--cc-success);
}

.contact-origin {
  font-size: 11px;
  font-weight: 400;
  color: var(--cc-text-muted);
}

.contact-item .conv-preview.online {
  color: var(--cc-success);
}

.conv-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 11px 10px;
  margin-bottom: 3px;
  border-radius: 12px;
  cursor: pointer;
  transition: background 0.15s, box-shadow 0.15s;
}

.conv-item:hover {
  background: var(--cc-hover-gradient);
  box-shadow: 0 3px 10px rgba(15, 23, 42, 0.04);
}

.conv-item.active {
  background: var(--cc-active-gradient);
  box-shadow: 0 6px 16px rgba(var(--cc-primary-rgb), 0.16), inset 0 0 0 1px rgba(var(--cc-primary-rgb), 0.16);
}

.conv-info {
  flex: 1;
  min-width: 0;
}

.conv-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.conv-name {
  display: flex;
  align-items: center;
  gap: 5px;
  min-width: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--cc-text);
}

.conv-name-text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.conv-time {
  font-size: 10.5px;
  color: var(--cc-text-muted);
  flex-shrink: 0;
}

.conv-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 4px;
}

.conv-preview {
  font-size: 12.5px;
  color: var(--cc-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
  min-width: 0;
}

.conv-tag {
  font-size: 10px;
  padding: 0 5px;
  border-radius: 4px;
  line-height: 16px;
  flex-shrink: 0;
  font-weight: 500;
}

.pinned-tag {
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
}

.muted-tag {
  background: var(--cc-tag-bg);
  color: var(--cc-text-muted);
}

.unread-badge {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: var(--cc-danger);
  color: #fff;
  font-size: 11px;
  font-weight: 600;
  line-height: 20px;
  text-align: center;
  flex-shrink: 0;
  box-shadow: 0 2px 6px rgba(239, 68, 68, 0.3);
}

.unread-badge.muted {
  background: var(--cc-text-muted);
  box-shadow: none;
}

.conv-more {
  border: none;
  background: transparent;
  color: var(--cc-text-muted);
  cursor: pointer;
  font-size: 16px;
  line-height: 1;
  padding: 4px;
  border-radius: 6px;
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.15s, background 0.15s, color 0.15s;
}

.conv-item:hover .conv-more,
.conv-item.active .conv-more {
  opacity: 1;
}

.conv-more:hover {
  background: rgba(var(--cc-primary-rgb), 0.1);
  color: var(--cc-primary);
}

.conv-menu {
  position: absolute;
  right: 10px;
  top: 50px;
  z-index: 20;
  width: 150px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 6px;
  background: var(--cc-surface);
  border: 1px solid var(--cc-border);
  border-radius: 12px;
  box-shadow: var(--cc-shadow-lg);
}

.conv-menu button {
  border: none;
  background: transparent;
  padding: 8px 10px;
  text-align: left;
  font-size: 12.5px;
  color: var(--cc-text);
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.12s;
}

.conv-menu button:hover {
  background: var(--cc-surface-2);
}

.conv-menu button.danger {
  color: var(--cc-danger);
}

.conv-menu button.danger:hover {
  background: var(--cc-danger-soft);
}

.conv-item.muted .conv-preview {
  color: var(--cc-placeholder);
}

.conv-empty {
  padding: 48px 16px;
  text-align: center;
  color: var(--cc-text-muted);
  font-size: 13px;
}

.btn-add {
  margin-top: 14px;
  background: var(--cc-primary-soft);
  border: 1px solid rgba(var(--cc-primary-rgb), 0.25);
  color: var(--cc-primary);
  padding: 7px 16px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 500;
  transition: all 0.15s;
}

.btn-add:hover {
  background: var(--cc-primary);
  color: #fff;
  border-color: var(--cc-primary);
}

.chat-room {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background:
    radial-gradient(circle at 18% 0%, var(--cc-glow-1), transparent 46%),
    radial-gradient(circle at 88% 96%, var(--cc-glow-2), transparent 42%),
    var(--cc-chat-bg-base);
}

.chat-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  background: var(--cc-header-bg);
  backdrop-filter: blur(14px);
  border-bottom: 1px solid var(--cc-border);
  box-shadow: var(--cc-header-shadow);
  position: relative;
  z-index: 5;
}

.chat-title-wrap {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.chat-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--cc-text);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-status {
  font-size: 11.5px;
  color: var(--cc-text-muted);
  margin-top: 2px;
}

.chat-status.online {
  color: var(--cc-success);
}

.chat-status.typing {
  color: var(--cc-primary);
}

.search-toggle {
  width: 34px;
  height: 34px;
  padding: 0;
  border: 1px solid transparent;
  background: transparent;
  color: var(--cc-text-secondary);
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.search-toggle svg {
  width: 18px;
  height: 18px;
}

.search-toggle:hover {
  color: var(--cc-primary);
  background: var(--cc-primary-soft);
}

.search-toggle.active {
  color: var(--cc-primary);
  background: var(--cc-primary-soft);
}

.mobile-back-btn {
  display: none;
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: var(--cc-text-secondary);
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  cursor: pointer;
  transition: background 0.15s, color 0.15s;
}

.mobile-back-btn svg {
  width: 20px;
  height: 20px;
}

.mobile-back-btn:hover {
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 20px;
  border-bottom: 1px solid var(--cc-border);
  background: var(--cc-header-bg);
  backdrop-filter: blur(10px);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.03);
}

.search-bar input {
  flex: 1;
  height: 36px;
  padding: 0 13px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface-2);
  font-size: 13px;
  color: var(--cc-text);
  outline: none;
  transition: border-color 0.18s, box-shadow 0.18s, background 0.18s;
}

.search-bar input::placeholder {
  color: var(--cc-placeholder);
}

.search-bar input:focus {
  border-color: var(--cc-primary);
  background: var(--cc-surface);
  box-shadow: 0 0 0 3px var(--cc-focus-ring);
}

.search-hint {
  font-size: 12px;
  color: var(--cc-text-muted);
  flex-shrink: 0;
}

.search-results {
  max-height: 240px;
  overflow-y: auto;
  padding: 6px 10px;
  border-bottom: 1px solid var(--cc-border);
  background: var(--cc-surface);
}

.search-result-item {
  padding: 9px 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.12s;
}

.search-result-item:hover {
  background: var(--cc-surface-2);
}

.search-result-content {
  font-size: 13px;
  color: var(--cc-text);
  word-break: break-all;
}

.search-result-content :deep(mark) {
  background: var(--cc-mark-bg);
  color: var(--cc-mark-text);
  padding: 0 2px;
  border-radius: 3px;
}

.search-result-meta {
  font-size: 11px;
  color: var(--cc-text-muted);
  margin-top: 3px;
}

.chat-placeholder {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--cc-text-muted);
  font-size: 14px;
}

.placeholder-icon {
  width: 64px;
  height: 64px;
  border-radius: 20px;
  background: var(--cc-surface);
  border: 1px solid var(--cc-border);
  box-shadow: var(--cc-shadow-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
}

.modal-mask {
  position: fixed;
  inset: 0;
  background: var(--cc-mask);
  backdrop-filter: blur(2px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: 20px;
}

.modal {
  width: 360px;
  max-width: 100%;
  background: var(--cc-surface);
  border-radius: 18px;
  padding: 24px;
  box-shadow: var(--cc-shadow-lg);
}

.modal h3 {
  font-size: 17px;
  font-weight: 600;
  color: var(--cc-text);
  margin-bottom: 18px;
}

.profile-avatar-row {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-bottom: 18px;
}

.upload-btn {
  height: 34px;
  padding: 0 14px;
  display: inline-flex;
  align-items: center;
  border: 1px solid rgba(var(--cc-primary-rgb), 0.3);
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.15s;
}

.upload-btn:hover {
  background: var(--cc-primary);
  color: #fff;
}

.profile-field {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 22px;
}

.profile-field label {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--cc-text-secondary);
}

.profile-field input {
  height: 40px;
  padding: 0 12px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface-2);
  font-size: 13.5px;
  color: var(--cc-text);
  outline: none;
  transition: border-color 0.18s, box-shadow 0.18s, background 0.18s;
}

.profile-field input:focus {
  border-color: var(--cc-primary);
  background: var(--cc-surface);
  box-shadow: 0 0 0 3px var(--cc-focus-ring);
}

.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.btn-cancel,
.btn-save {
  height: 36px;
  padding: 0 18px;
  border-radius: 10px;
  font-size: 13px;
  transition: all 0.15s;
}

.btn-cancel {
  border: 1px solid var(--cc-border);
  background: var(--cc-surface);
  color: var(--cc-text-secondary);
}

.btn-cancel:hover {
  background: var(--cc-surface-2);
}

.btn-save {
  border: none;
  background: var(--cc-gradient);
  color: #fff;
  font-weight: 500;
  box-shadow: 0 4px 12px rgba(var(--cc-primary-rgb), 0.28);
}

.btn-save:hover:not(:disabled) {
  transform: translateY(-1px);
  filter: brightness(1.03);
}

.btn-save:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  box-shadow: none;
}

.confirm-modal {
  width: 340px;
  text-align: center;
}

.confirm-icon {
  width: 48px;
  height: 48px;
  margin: 0 auto 14px;
  border-radius: 14px;
  background: var(--cc-danger-soft);
  color: var(--cc-danger);
  display: flex;
  align-items: center;
  justify-content: center;
}

.confirm-icon svg {
  width: 22px;
  height: 22px;
}

.confirm-modal h3 {
  margin-bottom: 8px;
}

.confirm-text {
  margin: 0 0 22px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--cc-text-secondary);
}

.confirm-actions {
  justify-content: center;
}

.btn-logout-confirm {
  height: 36px;
  padding: 0 18px;
  border: none;
  border-radius: 10px;
  background: var(--cc-danger);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(239, 68, 68, 0.28);
  transition: transform 0.15s, filter 0.15s, box-shadow 0.15s;
}

.btn-logout-confirm:hover {
  transform: translateY(-1px);
  filter: brightness(1.04);
  box-shadow: 0 6px 16px rgba(239, 68, 68, 0.34);
}

.forward-modal {
  width: 420px;
  max-width: 100%;
}

.forward-preview {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 9px 12px;
  margin-bottom: 12px;
  border-radius: 10px;
  background: var(--cc-surface-2);
  border: 1px solid var(--cc-border);
}

.forward-preview-label {
  font-size: 11px;
  color: var(--cc-text-muted);
}

.forward-preview-content {
  font-size: 13px;
  line-height: 1.5;
  color: var(--cc-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.forward-search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 10px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface);
  box-shadow: inset 0 1px 2px rgba(15, 23, 42, 0.04);
  transition: border-color 0.15s, box-shadow 0.15s;
}

.forward-search:focus-within {
  border-color: var(--cc-primary);
  box-shadow: 0 0 0 3px var(--cc-focus-ring);
}

.forward-search svg {
  width: 15px;
  height: 15px;
  color: var(--cc-text-muted);
  flex-shrink: 0;
}

.forward-search input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: none;
  background: transparent;
  font-size: 13px;
  color: var(--cc-text);
  outline: none;
}

.forward-search input::placeholder {
  color: var(--cc-placeholder);
}

.forward-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  max-height: 280px;
  overflow-y: auto;
  margin-top: 10px;
  padding-right: 2px;
}

.forward-item {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 8px 10px;
  border: none;
  border-radius: 10px;
  background: transparent;
  cursor: pointer;
  text-align: left;
  transition: background 0.12s;
}

.forward-item:hover {
  background: var(--cc-primary-soft);
}

.forward-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  color: var(--cc-text);
}

.forward-current {
  flex-shrink: 0;
  padding: 2px 7px;
  border-radius: 999px;
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
  font-size: 11px;
}

.forward-empty {
  padding: 28px 12px;
  text-align: center;
  color: var(--cc-text-muted);
  font-size: 13px;
}

.forward-actions {
  margin-top: 14px;
}

.theme-modal {
  width: 380px;
}

.theme-section {
  margin-bottom: 18px;
}

.theme-label {
  display: block;
  margin-bottom: 8px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--cc-text-secondary);
}

.theme-options {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.theme-option {
  height: 36px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface-2);
  color: var(--cc-text-secondary);
  font-size: 12.5px;
  transition: all 0.15s;
}

.theme-option:hover {
  border-color: var(--cc-primary);
  color: var(--cc-primary);
}

.theme-option.active {
  border-color: var(--cc-primary);
  background: var(--cc-primary-soft);
  color: var(--cc-primary);
  font-weight: 600;
  box-shadow: 0 0 0 2px var(--cc-focus-ring);
}

.palette-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}

.palette-option {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 11px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface-2);
  color: var(--cc-text-secondary);
  font-size: 12.5px;
  text-align: left;
  transition: all 0.15s;
}

.palette-option:hover {
  border-color: var(--cc-primary);
  color: var(--cc-text);
}

.palette-option.active {
  border-color: var(--cc-primary);
  color: var(--cc-text);
  box-shadow: 0 0 0 2px var(--cc-focus-ring);
}

.palette-swatch {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  flex-shrink: 0;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.28), 0 2px 6px rgba(15, 23, 42, 0.18);
}

@media (hover: none) {
  .conv-more {
    opacity: 0.7;
  }
}

@media (max-width: 820px) {
  .sidebar {
    width: 320px;
  }

  .nav-rail {
    width: 60px;
  }

  .rail-item {
    width: 44px;
  }

  .rail-item.active::before {
    left: -8px;
  }
}

@media (max-width: 640px) {
  .sidebar {
    width: 100%;
  }

  .nav-rail {
    width: 56px;
    padding: 12px 0;
  }

  .rail-item {
    width: 44px;
  }

  .rail-item.active::before {
    left: -6px;
  }

  .sidebar-header {
    padding: 14px 10px 10px;
  }

  .profile-hint {
    display: none;
  }

  .sidebar-footer {
    padding: 8px;
    gap: 4px;
  }

  .user-card {
    gap: 6px;
    padding: 4px;
  }

  .footer-btn,
  .header-logout-btn {
    width: 28px;
    height: 28px;
  }

  .chat-header {
    padding: 10px 12px;
  }

  .search-bar {
    padding: 8px 12px;
  }
}

@media (max-width: 768px) {
  .sidebar {
    width: 100%;
    border-right: none;
    box-shadow: none;
  }

  .chat-page:not(.mobile-chat-open) .chat-room {
    display: none;
  }

  .chat-page.mobile-chat-open .sidebar {
    display: none;
  }

  .chat-page.mobile-chat-open .chat-room {
    display: flex;
    width: 100%;
  }

  .mobile-back-btn {
    display: inline-flex;
  }

  .sidebar-header {
    padding: 14px 14px 12px;
  }

  .sidebar-footer {
    padding: 8px 12px calc(8px + env(safe-area-inset-bottom));
  }

  .footer-btn,
  .header-logout-btn {
    width: 36px;
    height: 36px;
  }

  .conv-search {
    height: 40px;
    margin: 10px 12px 4px;
  }

  .conv-search input,
  .search-bar input {
    font-size: 16px;
  }

  .conv-list {
    padding: 8px 10px 12px;
  }

  .conv-item {
    padding: 12px 10px;
  }

  .conv-more {
    width: 34px;
    height: 34px;
    font-size: 18px;
  }

  .conv-menu button {
    padding: 10px 12px;
    font-size: 13.5px;
  }

  .chat-header {
    padding: 10px 12px;
    gap: 10px;
  }

  .search-toggle {
    width: 38px;
    height: 38px;
  }

  .search-bar {
    padding: 8px 12px;
  }

  .search-bar input {
    height: 40px;
  }

  .modal {
    width: 100%;
    max-width: 420px;
    padding: 20px;
  }

  .forward-search input {
    font-size: 16px;
  }

  .forward-list {
    max-height: 40vh;
  }

  .forward-item {
    padding: 10px;
  }
}
</style>
