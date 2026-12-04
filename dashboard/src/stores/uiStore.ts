import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Toast, ToastType } from '@/types'

export type ThemeMode = 'system' | 'light' | 'dark'

export const useUiStore = defineStore('ui', () => {
  const sidebarCollapsed = ref(false)
  const toasts = ref<Toast[]>([])
  const globalLoading = ref(false)
  const theme = ref<ThemeMode>('system')
  
  // Modals
  const featureModalOpen = ref(false)
  const workspaceModalOpen = ref(false)
  const environmentModalOpen = ref(false)
  const editingFeatureId = ref<string | null>(null)
  const editingEnvironmentId = ref<string | null>(null)

  function openFeatureModal(id: string | null = null) {
    editingFeatureId.value = id
    featureModalOpen.value = true
  }

  function closeFeatureModal() {
    featureModalOpen.value = false
    editingFeatureId.value = null
  }

  function openEnvironmentModal(id: string | null = null) {
    editingEnvironmentId.value = id
    environmentModalOpen.value = true
  }

  function closeEnvironmentModal() {
    environmentModalOpen.value = false
    editingEnvironmentId.value = null
  }

  function toggleSidebar() {
    sidebarCollapsed.value = !sidebarCollapsed.value
  }

  function addToast(message: string, type: ToastType = 'info', duration = 4000) {
    const id = `toast-${Date.now()}-${Math.random().toString(36).substring(2, 9)}`
    const toast: Toast = { id, message, type, duration }
    toasts.value.push(toast)

    // Auto-remove after duration
    setTimeout(() => {
      removeToast(id)
    }, duration)

    return id
  }

  function removeToast(id: string) {
    const idx = toasts.value.findIndex((t) => t.id === id)
    if (idx !== -1) {
      toasts.value.splice(idx, 1)
    }
  }

  function applyTheme(mode: ThemeMode) {
    let activeTheme = mode
    if (activeTheme === 'system') {
      activeTheme = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
    }
    document.documentElement.setAttribute('data-theme', activeTheme)
  }

  function setTheme(newTheme: ThemeMode) {
    theme.value = newTheme
    localStorage.setItem('feature-mgmt-theme', newTheme)
    applyTheme(newTheme)
  }

  function initTheme() {
    const savedTheme = localStorage.getItem('feature-mgmt-theme') as ThemeMode | null
    if (savedTheme && ['system', 'light', 'dark'].includes(savedTheme)) {
      theme.value = savedTheme
    }
    applyTheme(theme.value)

    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => {
      if (theme.value === 'system') {
        applyTheme('system')
      }
    })
  }

  return {
    sidebarCollapsed,
    toasts,
    globalLoading,
    theme,
    featureModalOpen,
    workspaceModalOpen,
    environmentModalOpen,
    editingFeatureId,
    editingEnvironmentId,
    openFeatureModal,
    closeFeatureModal,
    openEnvironmentModal,
    closeEnvironmentModal,
    toggleSidebar,
    addToast,
    removeToast,
    setTheme,
    initTheme,
  }
})
