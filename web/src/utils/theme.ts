export type ThemePalette = 'aurora' | 'mint' | 'sakura' | 'cyber'
export type ThemeMode = 'light' | 'dark' | 'system'

export const THEME_PALETTE_KEY = 'coolchat_theme_palette'
export const THEME_MODE_KEY = 'coolchat_theme_mode'

export const THEME_PALETTES: { value: ThemePalette; label: string; gradient: string }[] = [
  { value: 'aurora', label: '极光蓝', gradient: 'linear-gradient(135deg, #5b7cfa 0%, #3b82f6 55%, #22b8cf 100%)' },
  { value: 'mint', label: '薄荷绿', gradient: 'linear-gradient(135deg, #34d399 0%, #10b981 55%, #22b8cf 100%)' },
  { value: 'sakura', label: '樱花粉', gradient: 'linear-gradient(135deg, #f472b6 0%, #ec4899 55%, #a855f7 100%)' },
  { value: 'cyber', label: '赛博紫', gradient: 'linear-gradient(135deg, #8b5cf6 0%, #6366f1 50%, #06b6d4 100%)' },
]

export const THEME_MODES: { value: ThemeMode; label: string }[] = [
  { value: 'light', label: '浅色' },
  { value: 'dark', label: '深色' },
  { value: 'system', label: '跟随系统' },
]
