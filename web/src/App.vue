<template>
  <router-view />
</template>

<script setup lang="ts">
import { computed, watch } from 'vue'
import { useMessageStore } from './stores/messageStore'
import { useUserStore } from './stores/userStore'
import { useThemeStore } from './stores/themeStore'

const messageStore = useMessageStore()
const userStore = useUserStore()
const themeStore = useThemeStore()
themeStore.init()

const totalUnread = computed(() =>
  messageStore.conversations.reduce((sum, c) => sum + (c.unreadCount || 0), 0)
)

watch(
  [totalUnread, () => userStore.token],
  ([unread, token]) => {
    if (token && unread > 0) {
      document.title = `(${unread > 99 ? '99+' : unread}) CoolChat`
    } else {
      document.title = 'CoolChat'
    }
  },
  { immediate: true }
)
</script>
