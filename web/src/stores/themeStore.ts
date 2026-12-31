import { defineStore } from 'pinia'
import {
  THEME_MODE_KEY,
  THEME_PALETTE_KEY,
  type ThemeMode,
  type ThemePalette,
} from '../utils/theme'

const darkMedia =
  typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    ? window.matchMedia('(prefers-color-scheme: dark)')
    : null

function readPalette(): ThemePalette {
  try {
    const value = localStorage.getItem(THEME_PALETTE_KEY)
    if (value === 'aurora' || value === 'mint' || value === 'sakura' || value === 'cyber') {
      return value
    }
  } catch {
    // 忽略存储读取失败
  }
  return 'aurora'
}

function readMode(): ThemeMode {
  try {
    const value = localStorage.getItem(THEME_MODE_KEY)
    if (value === 'light' || value === 'dark' || value === 'system') {
      return value
    }
  } catch {
    // 忽略存储读取失败
  }
  return 'light'
}

let mediaBound = false

export const useThemeStore = defineStore('theme', {
  state: () => ({
    palette: readPalette(),
    mode: readMode(),
    systemDark: darkMedia ? darkMedia.matches : false,
  }),

  getters: {
    resolvedMode(state): 'light' | 'dark' {
      if (state.mode === 'system') {
        return state.systemDark ? 'dark' : 'light'
      }
      return state.mode
    },
    isDark(): boolean {
      return this.resolvedMode === 'dark'
    },
  },

  actions: {
    init() {
      this.apply()
      if (darkMedia && !mediaBound) {
        mediaBound = true
        darkMedia.addEventListener('change', (e) => {
          const store = useThemeStore()
          store.systemDark = e.matches
          if (store.mode === 'system') {
            store.apply()
          }
        })
      }
    },

    apply() {
      const root = document.documentElement
      root.dataset.theme = this.palette
      root.dataset.mode = this.resolvedMode
      root.style.colorScheme = this.resolvedMode
    },

    setPalette(palette: ThemePalette) {
      this.palette = palette
      try {
        localStorage.setItem(THEME_PALETTE_KEY, palette)
      } catch {
        // 忽略存储失败
      }
      this.apply()
    },

    setMode(mode: ThemeMode) {
      this.mode = mode
      try {
        localStorage.setItem(THEME_MODE_KEY, mode)
      } catch {
        // 忽略存储失败
      }
      this.apply()
    },
  },
})
