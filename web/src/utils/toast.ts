let container: HTMLDivElement | null = null

export function showToast(message: string, duration = 2500) {
  if (!message) return
  if (!container) {
    container = document.createElement('div')
    container.style.cssText =
      'position:fixed;top:20px;left:50%;transform:translateX(-50%);z-index:9999;display:flex;flex-direction:column;gap:8px;align-items:center;pointer-events:none;'
    document.body.appendChild(container)
  }
  const el = document.createElement('div')
  el.textContent = message
  el.style.cssText =
    'background:rgba(0,0,0,0.78);color:#fff;padding:8px 16px;border-radius:4px;font-size:13px;line-height:1.4;box-shadow:0 2px 8px rgba(0,0,0,0.15);transition:opacity .2s;'
  container.appendChild(el)
  window.setTimeout(() => {
    el.style.opacity = '0'
    window.setTimeout(() => el.remove(), 200)
  }, duration)
}
