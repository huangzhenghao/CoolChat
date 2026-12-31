<template>
  <div class="user-avatar" :style="sizeStyle">
    <img v-if="url && !imgFailed" :src="url" alt="" @error="imgFailed = true" />
    <span v-else>{{ initial }}</span>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    url?: string
    name?: string
    size?: number
  }>(),
  { size: 32 }
)

const imgFailed = ref(false)
watch(
  () => props.url,
  () => {
    imgFailed.value = false
  }
)

const palettes = [
  ['#6366f1', '#3b82f6'],
  ['#8b5cf6', '#ec4899'],
  ['#06b6d4', '#3b82f6'],
  ['#10b981', '#14b8a6'],
  ['#f59e0b', '#ef4444'],
]

const initial = computed(() => props.name?.trim()?.[0]?.toUpperCase() || '?')

const palette = computed(() => {
  const name = props.name || ''
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = (hash * 31 + name.charCodeAt(i)) >>> 0
  }
  return palettes[hash % palettes.length]
})

const sizeStyle = computed(() => ({
  width: `${props.size}px`,
  height: `${props.size}px`,
  fontSize: `${Math.max(10, Math.round(props.size / 2.5))}px`,
  background: `linear-gradient(135deg, ${palette.value[0]}, ${palette.value[1]})`,
}))
</script>

<style scoped>
.user-avatar {
  border-radius: 50%;
  color: #fff;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
  box-shadow: 0 2px 6px rgba(31, 41, 55, 0.12);
  user-select: none;
}

.user-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
</style>
