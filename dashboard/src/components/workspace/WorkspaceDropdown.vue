<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useWorkspaceStore } from '@/stores/workspaceStore'
import { useUiStore } from '@/stores/uiStore'
import {
  ChevronsUpDown,
  Plus,
  Check,
  Search,
} from 'lucide-vue-next'

defineProps<{
  collapsed?: boolean
}>()

const workspaceStore = useWorkspaceStore()
const uiStore = useUiStore()

const isOpen = ref(false)
const searchQuery = ref('')
const dropdownRef = ref<HTMLElement | null>(null)

const filteredWorkspaces = computed(() => {
  if (!searchQuery.value) return workspaceStore.workspaces
  const q = searchQuery.value.toLowerCase()
  return workspaceStore.workspaces.filter(
    w => w.name.toLowerCase().includes(q) || w.description?.toLowerCase().includes(q)
  )
})

function initials(name?: string) {
  if (!name) return 'W'
  return (
    name
      .trim()
      .split(/\s+/)
      .map(w => w[0])
      .join('')
      .slice(0, 2)
      .toUpperCase() || 'W'
  )
}

function toggle() {
  isOpen.value = !isOpen.value
  if (isOpen.value) {
    searchQuery.value = ''
  }
}

function handleSelect(workspace: typeof workspaceStore.workspaces[0]) {
  workspaceStore.switchWorkspace(workspace)
  isOpen.value = false
}

function handleCreate() {
  isOpen.value = false
  uiStore.workspaceModalOpen = true
}

function handleClickOutside(event: MouseEvent) {
  if (dropdownRef.value && !dropdownRef.value.contains(event.target as Node)) {
    isOpen.value = false
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

<template>
  <div class="wsw" :class="{ col: collapsed }" ref="dropdownRef">
    <button
      type="button"
      class="wsb"
      :class="{ open: isOpen }"
      aria-haspopup="listbox"
      :aria-expanded="isOpen"
      :title="workspaceStore.selectedWorkspace?.name || 'Select Workspace'"
      @click="toggle"
    >
      <span class="av">{{ initials(workspaceStore.selectedWorkspace?.name) }}</span>
      <span v-if="!collapsed" class="wst">
        <b>{{ workspaceStore.selectedWorkspace?.name || 'No Workspace' }}</b>
        <i>Workspace</i>
      </span>
      <ChevronsUpDown v-if="!collapsed" :size="16" class="wsb__chev" />
    </button>

    <Transition name="dropdown">
      <div v-if="isOpen" class="pop pws" role="listbox">
        <div class="pws__search">
          <Search :size="16" class="pws__search-ic" />
          <input
            v-model="searchQuery"
            type="text"
            class="pws__search-inp"
            placeholder="Search workspaces..."
            @click.stop
          />
        </div>

        <div class="pws__list">
          <button
            v-for="ws in filteredWorkspaces"
            :key="ws.id"
            type="button"
            class="pi"
            :class="{ sel: ws.id === workspaceStore.activeWorkspaceId }"
            role="option"
            :aria-selected="ws.id === workspaceStore.activeWorkspaceId"
            @click="handleSelect(ws)"
          >
            <span class="av av--sm">{{ initials(ws.name) }}</span>
            <span class="pi__info">
              <span class="pi__name">{{ ws.name }}</span>
              <span v-if="ws.description" class="pi__desc">{{ ws.description }}</span>
            </span>
            <Check
              v-if="ws.id === workspaceStore.activeWorkspaceId"
              :size="16"
              :stroke-width="2.5"
              class="pi__check"
            />
          </button>

          <div v-if="filteredWorkspaces.length === 0" class="pws__empty">
            No workspaces found
          </div>
        </div>

        <div class="pws__div" />
        <button type="button" class="pi" @click="handleCreate">
          <Plus :size="18" />
          <span>Create workspace</span>
        </button>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.wsw {
  position: relative;
  width: 100%;
}

.wsb {
  width: 100%;
  font: inherit;
  text-align: left;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px;
  border-radius: 12px;
  background: var(--sbg);
  border: 1px solid var(--sbd);
  color: var(--tx);
  cursor: pointer;
  transition: border-color var(--transition-fast);
}

.wsb:hover,
.wsb.open {
  border-color: var(--bd2);
}

.wsw.col .wsb {
  padding: 4px;
  justify-content: center;
  background: transparent;
  border-color: transparent;
}

.av {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: var(--pri);
  color: var(--on-pri);
  font-size: 12px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.av--sm {
  width: 30px;
  height: 30px;
  border-radius: 8px;
}

.wst {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
  line-height: 1.25;
}

.wst b {
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.wst i {
  font-style: normal;
  font-size: 11px;
  color: var(--tx3);
}

.wsb__chev {
  color: var(--tx3);
  flex: none;
}

/* Popover */
.pop {
  position: absolute;
  z-index: 200;
  background: var(--surf);
  color: var(--tx);
  border: 1px solid var(--bd);
  border-radius: 14px;
  box-shadow: var(--shadow-lg);
  padding: 6px;
}

.pws {
  left: 0;
  right: 0;
  top: calc(100% + 8px);
  min-width: 240px;
}

.wsw.col .pws {
  left: calc(100% + 18px);
  right: auto;
  top: 0;
  width: 288px;
}

.pws__search {
  position: relative;
  padding: 4px 4px 6px;
}

.pws__search-ic {
  position: absolute;
  left: 14px;
  top: 14px;
  color: var(--tx3);
  pointer-events: none;
}

.pws__search-inp {
  font: inherit;
  font-size: 13px;
  height: 36px;
  border-radius: 10px;
  border: 1px solid var(--bd2);
  background: var(--field);
  color: var(--tx);
  padding: 0 12px 0 34px;
  width: 100%;
}

.pws__search-inp::placeholder {
  color: var(--tx3);
}

.pws__list {
  max-height: 240px;
  overflow-y: auto;
}

.pi {
  width: 100%;
  font: inherit;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 9px;
  border: 0;
  background: transparent;
  color: var(--tx);
  cursor: pointer;
  text-align: left;
}

.pi:hover {
  background: var(--bg);
}

.pi.sel {
  background: var(--pribg);
  color: var(--pritx);
}

.pi__info {
  flex: 1;
  min-width: 0;
  line-height: 1.25;
}

.pi__name {
  display: block;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pi__desc {
  display: block;
  font-size: 12px;
  color: var(--tx3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pi__check {
  color: var(--on);
  flex: none;
}

.pws__empty {
  padding: 12px;
  font-size: 13px;
  color: var(--tx3);
  text-align: center;
}

.pws__div {
  height: 1px;
  background: var(--bd);
  margin: 6px 4px;
}

/* Transitions */
.dropdown-enter-active,
.dropdown-leave-active {
  transition: opacity 0.15s ease, transform 0.15s ease;
}

.dropdown-enter-from,
.dropdown-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
