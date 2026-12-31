<template>
  <div class="login-container">
    <div class="login-card">
      <div class="brand-panel">
        <div class="brand-top">
          <img class="brand-logo" src="/logo.svg" alt="CoolChat" />
          <span class="brand-name">CoolChat</span>
        </div>
        <div class="brand-copy">
          <h1>随时随地，<br />轻松连接彼此</h1>
          <p>简洁、流畅的实时在线聊天体验</p>
        </div>
        <ul class="brand-points">
          <li>实时消息，毫秒级送达</li>
          <li>好友在线状态与已读回执</li>
          <li>图片分享与消息撤回</li>
        </ul>
      </div>

      <div class="form-panel">
        <div class="form-head">
          <h2>{{ mode === 'login' ? '欢迎回来' : '创建账号' }}</h2>
          <p class="subtitle">
            {{ mode === 'login' ? '登录你的账号，继续聊天' : '注册一个新账号，开始交流' }}
          </p>
        </div>

        <div class="form-group" v-if="mode === 'register'">
          <label>昵称</label>
          <input v-model="form.nickname" placeholder="可选，默认同用户名" autocomplete="nickname" />
        </div>

        <div class="form-group">
          <label>用户名</label>
          <input
            v-model="form.username"
            placeholder="请输入用户名"
            autocomplete="username"
            @keyup.enter="handleSubmit"
          />
        </div>

        <div class="form-group">
          <label>密码</label>
          <input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            :autocomplete="mode === 'login' ? 'current-password' : 'new-password'"
            @keyup.enter="handleSubmit"
          />
        </div>

        <p v-if="errorMsg" class="error-msg">{{ errorMsg }}</p>

        <button class="submit-btn" :disabled="loading" @click="handleSubmit">
          {{ loading ? '提交中...' : mode === 'login' ? '登录' : '注册' }}
        </button>

        <button class="switch-btn" @click="toggleMode">
          {{ mode === 'login' ? '没有账号？立即注册' : '已有账号？返回登录' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '../stores/userStore'

const router = useRouter()
const userStore = useUserStore()

const mode = ref<'login' | 'register'>('login')
const loading = ref(false)
const errorMsg = ref('')

const form = reactive({
  username: '',
  password: '',
  nickname: '',
})

function toggleMode() {
  mode.value = mode.value === 'login' ? 'register' : 'login'
  errorMsg.value = ''
}

async function handleSubmit() {
  if (!form.username || !form.password) {
    errorMsg.value = '请输入用户名和密码'
    return
  }

  loading.value = true
  errorMsg.value = ''

  try {
    if (mode.value === 'login') {
      await userStore.login(form.username, form.password)
    } else {
      await userStore.register(form.username, form.password, form.nickname || undefined)
      await userStore.login(form.username, form.password)
    }
    router.push('/chat')
  } catch (e: any) {
    errorMsg.value = e.message || '操作失败，请重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  min-height: 100dvh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background:
    radial-gradient(circle at 12% 18%, var(--cc-glow-1), transparent 42%),
    radial-gradient(circle at 88% 82%, var(--cc-glow-2), transparent 40%),
    var(--cc-bg);
}

.login-card {
  width: 880px;
  max-width: 100%;
  min-height: 540px;
  display: flex;
  background: var(--cc-surface);
  border-radius: 24px;
  overflow: hidden;
  box-shadow: var(--cc-shadow-lg);
  border: 1px solid var(--cc-border);
}

.brand-panel {
  width: 46%;
  padding: 44px 40px;
  color: #fff;
  background: var(--cc-gradient);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  position: relative;
  overflow: hidden;
}

.brand-panel::after {
  content: '';
  position: absolute;
  width: 260px;
  height: 260px;
  right: -90px;
  bottom: -90px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.12);
}

.brand-panel::before {
  content: '';
  position: absolute;
  width: 140px;
  height: 140px;
  left: -50px;
  top: 120px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
}

.brand-top {
  display: flex;
  align-items: center;
  gap: 10px;
  position: relative;
  z-index: 1;
}

.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 11px;
  display: block;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.18);
}

.brand-name {
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 0.3px;
}

.brand-copy {
  position: relative;
  z-index: 1;
}

.brand-copy h1 {
  font-size: 32px;
  line-height: 1.3;
  font-weight: 700;
  margin-bottom: 14px;
}

.brand-copy p {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.82);
}

.brand-points {
  list-style: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.9);
  position: relative;
  z-index: 1;
}

.brand-points li {
  display: flex;
  align-items: center;
  gap: 8px;
}

.brand-points li::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.85);
  flex-shrink: 0;
}

.form-panel {
  flex: 1;
  padding: 48px 44px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-head {
  margin-bottom: 26px;
}

.form-head h2 {
  font-size: 24px;
  font-weight: 700;
  color: var(--cc-text);
  margin-bottom: 8px;
}

.subtitle {
  color: var(--cc-text-muted);
  font-size: 13px;
}

.form-group {
  margin-bottom: 16px;
  text-align: left;
}

.form-group label {
  display: block;
  font-size: 13px;
  font-weight: 500;
  color: var(--cc-text-secondary);
  margin-bottom: 7px;
}

.form-group input {
  width: 100%;
  height: 44px;
  padding: 0 14px;
  border: 1px solid var(--cc-border);
  border-radius: 10px;
  background: var(--cc-surface-2);
  font-size: 14px;
  color: var(--cc-text);
  outline: none;
  transition: border-color 0.18s, box-shadow 0.18s, background 0.18s;
}

.form-group input::placeholder {
  color: var(--cc-placeholder);
}

.form-group input:focus {
  border-color: var(--cc-primary);
  background: var(--cc-surface);
  box-shadow: 0 0 0 3px var(--cc-focus-ring);
}

.submit-btn {
  width: 100%;
  height: 44px;
  margin-top: 6px;
  background: var(--cc-gradient);
  color: #fff;
  border: none;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.5px;
  box-shadow: 0 6px 16px rgba(var(--cc-primary-rgb), 0.3);
  transition: transform 0.15s, box-shadow 0.15s, filter 0.15s;
}

.submit-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 8px 20px rgba(var(--cc-primary-rgb), 0.36);
  filter: brightness(1.03);
}

.submit-btn:active:not(:disabled) {
  transform: translateY(0);
}

.submit-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
  box-shadow: none;
}

.switch-btn {
  display: block;
  margin: 16px auto 0;
  background: none;
  border: none;
  color: var(--cc-primary);
  font-size: 13px;
  padding: 4px 6px;
  border-radius: 6px;
  transition: background 0.15s;
}

.switch-btn:hover {
  background: var(--cc-primary-soft);
}

.error-msg {
  margin: 0 0 12px;
  padding: 9px 12px;
  border-radius: 8px;
  background: var(--cc-danger-soft);
  border: 1px solid var(--cc-danger-border);
  color: var(--cc-danger);
  font-size: 12.5px;
  text-align: left;
}

@media (max-width: 760px) {
  .login-container {
    padding: max(14px, env(safe-area-inset-top)) 14px max(14px, env(safe-area-inset-bottom));
    align-items: flex-start;
  }

  .login-card {
    flex-direction: column;
    min-height: 0;
    border-radius: 18px;
  }

  .brand-panel {
    width: 100%;
    padding: 22px 22px;
    gap: 14px;
  }

  .brand-copy h1 {
    font-size: 21px;
    margin-bottom: 6px;
  }

  .brand-copy p {
    font-size: 12.5px;
  }

  .brand-points {
    display: none;
  }

  .form-panel {
    padding: 26px 20px 30px;
  }

  .form-group input {
    height: 46px;
    font-size: 16px;
  }

  .submit-btn {
    height: 46px;
    font-size: 15px;
  }
}
</style>
