const NOTIFY_PREF_KEY = 'coolchat_notify_enabled'

export function isNotifyEnabled(): boolean {
  if (typeof Notification === 'undefined' || Notification.permission !== 'granted') return false
  try {
    return localStorage.getItem(NOTIFY_PREF_KEY) !== '0'
  } catch {
    return true
  }
}

export function setNotifyEnabled(enabled: boolean) {
  try {
    localStorage.setItem(NOTIFY_PREF_KEY, enabled ? '1' : '0')
  } catch {
    // 忽略存储失败
  }
}

export function playNotifySound() {
  if (!isNotifyEnabled()) return
  try {
    const AudioCtx = window.AudioContext || (window as any).webkitAudioContext
    if (!AudioCtx) return
    const ctx = new AudioCtx()
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.type = 'sine'
    osc.frequency.value = 880
    gain.gain.setValueAtTime(0.0001, ctx.currentTime)
    gain.gain.exponentialRampToValueAtTime(0.15, ctx.currentTime + 0.02)
    gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + 0.25)
    osc.connect(gain)
    gain.connect(ctx.destination)
    osc.start()
    osc.stop(ctx.currentTime + 0.28)
    osc.onended = () => {
      ctx.close().catch(() => {})
    }
  } catch {
    // 浏览器限制自动播放时忽略提示音
  }
}

export function showDesktopNotification(title: string, body: string, onClick?: () => void) {
  if (!isNotifyEnabled()) return
  try {
    const notification = new Notification(title, { body })
    notification.onclick = () => {
      window.focus()
      notification.close()
      onClick?.()
    }
  } catch {
    // 通知失败不影响主流程
  }
}

export async function requestNotifyPermission(): Promise<boolean> {
  if (typeof Notification === 'undefined') return false
  if (Notification.permission === 'granted') return true
  if (Notification.permission === 'denied') return false
  try {
    const result = await Notification.requestPermission()
    return result === 'granted'
  } catch {
    return false
  }
}
