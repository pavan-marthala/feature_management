<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useUiStore } from '@/stores/uiStore'
import { useWorkspaceStore } from '@/stores/workspaceStore'
import { useFeatureStore } from '@/stores/featureStore'
import { useWorkflowStore } from '@/stores/workflowStore'
import { useEnvironmentStore } from '@/stores/environmentStore'
import ThemeSelector from '@/components/ui/ThemeSelector.vue'
import WorkspaceDropdown from '@/components/workspace/WorkspaceDropdown.vue'
import WorkspaceFormModal from '@/components/modals/WorkspaceFormModal.vue'
import EnvironmentFormModal from '@/components/modals/EnvironmentFormModal.vue'
import FeatureFormModal from '@/components/modals/FeatureFormModal.vue'
import {
  Flag,
  Layers,
  ChevronsLeft,
  ChevronsRight,
  GitBranch,
  Zap,
} from 'lucide-vue-next'

const uiStore = useUiStore()
const workspaceStore = useWorkspaceStore()
const featureStore = useFeatureStore()
const workflowStore = useWorkflowStore()
const environmentStore = useEnvironmentStore()
const route = useRoute()

const navItems = computed(() => [
  {
    to: '/features',
    label: 'Features',
    icon: Flag,
    count: featureStore.pagination.totalItems || featureStore.features.length,
  },
  {
    to: '/workflows',
    label: 'Workflows',
    icon: GitBranch,
    count: workflowStore.pagination.totalItems || workflowStore.workflows.length,
  },
  {
    to: '/environments',
    label: 'Environments',
    icon: Layers,
    count: environmentStore.pagination.totalItems || environmentStore.environments.length,
  },
])

function isActive(item: { to: string }) {
  return route.path.startsWith(item.to)
}

const currentSectionName = computed(() => {
  if (route.path.startsWith('/workflows')) return 'Workflows'
  if (route.path.startsWith('/environments')) return 'Environments'
  return 'Features'
})

function wsInitials(name?: string) {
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
</script>

<template>
  <div class="shell" :class="{ col: uiStore.sidebarCollapsed }">
    <!-- Mobile / Tablet Topbar -->
    <header class="topbar">
      <span class="logo">
        <Zap :size="18" />
      </span>
      <div class="topbar__ws">
        <WorkspaceDropdown />
      </div>
      <div class="spacer" />
      <div class="topbar__theme">
        <ThemeSelector variant="default" />
      </div>
    </header>

    <!-- Desktop Sidebar -->
    <aside class="side" :class="{ col: uiStore.sidebarCollapsed }" id="main-sidebar">
      <div class="srow">
        <span class="logo">
          <Zap :size="18" />
        </span>
        <span v-if="!uiStore.sidebarCollapsed" class="lbl brand">Feature Management</span>
      </div>

      <WorkspaceDropdown :collapsed="uiStore.sidebarCollapsed" />

      <nav class="side__nav" aria-label="Main">
        <RouterLink
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="nav"
          :class="{ act: isActive(item) }"
          :title="uiStore.sidebarCollapsed ? item.label : undefined"
        >
          <component :is="item.icon" :size="18" class="nav__ic" />
          <span v-if="!uiStore.sidebarCollapsed" class="lbl">{{ item.label }}</span>
          <span v-if="!uiStore.sidebarCollapsed && item.count > 0" class="cnt">{{ item.count }}</span>
        </RouterLink>
      </nav>

      <div class="spacer" />
      <div class="sdiv" />

      <div class="side__theme">
        <ThemeSelector variant="sidebar" :collapsed="uiStore.sidebarCollapsed" />
      </div>

      <button
        type="button"
        class="sbtm"
        :title="uiStore.sidebarCollapsed ? 'Expand sidebar' : 'Collapse sidebar'"
        :aria-label="uiStore.sidebarCollapsed ? 'Expand sidebar' : 'Collapse sidebar'"
        id="sidebar-toggle"
        @click="uiStore.toggleSidebar()"
      >
        <ChevronsRight v-if="uiStore.sidebarCollapsed" :size="18" />
        <ChevronsLeft v-else :size="18" />
        <span v-if="!uiStore.sidebarCollapsed" class="lbl">Collapse Menu</span>
      </button>
    </aside>

    <!-- Elevated Main Content Panel -->
    <main class="main" id="main-content">
      <div class="in">
        <div class="crumb">
          <span class="crumb__av">{{ wsInitials(workspaceStore.selectedWorkspace?.name) }}</span>
          <b>{{ workspaceStore.selectedWorkspace?.name || 'Workspace' }}</b>
          <span>/</span>
          <span>{{ currentSectionName }}</span>
        </div>

        <router-view v-slot="{ Component }">
          <Transition name="page" mode="out-in">
            <component :is="Component" />
          </Transition>
        </router-view>
      </div>
    </main>

    <!-- Mobile / Tablet Bottom Tab Bar -->
    <nav class="tabbar" aria-label="Main">
      <RouterLink
        v-for="item in navItems"
        :key="item.to"
        :to="item.to"
        class="tab"
        :class="{ act: isActive(item) }"
      >
        <span class="tdot">
          <component :is="item.icon" :size="18" />
        </span>
        {{ item.label }}
      </RouterLink>
    </nav>

    <!-- Global Modals -->
    <WorkspaceFormModal />
    <EnvironmentFormModal />
    <FeatureFormModal />
  </div>
</template>

<style scoped>
.shell {
  position: relative;
  display: block;
  height: 100vh;
  overflow: hidden;
  background: var(--shellbg);
  color: var(--tx);
}

/* Sidebar */
.side {
  position: fixed;
  left: 0;
  top: 0;
  bottom: 0;
  width: 264px;
  background: transparent;
  color: var(--sx);
  padding: 20px 12px 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  z-index: 30;
  transition: width 0.2s ease;
}

.side.col {
  width: 72px;
}

.srow {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 6px;
  min-height: 40px;
}

.side.col .srow {
  justify-content: center;
  padding: 4px 0;
}

.logo {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--pri);
  color: var(--on-pri);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.brand {
  font-size: 17px;
  font-weight: 600;
  letter-spacing: -0.02em;
  color: var(--tx);
  white-space: nowrap;
}

.side__nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav {
  width: 100%;
  font: inherit;
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 12px;
  height: 42px;
  border-radius: 10px;
  border: 0;
  background: transparent;
  color: var(--sx);
  text-decoration: none;
  cursor: pointer;
  position: relative;
  text-align: left;
  transition: background var(--transition-fast), color var(--transition-fast);
}

.nav:hover {
  background: var(--sxh);
  color: var(--tx);
}

.nav.act {
  background: var(--sact);
  color: var(--tx);
  box-shadow: var(--shadow-sm);
}

.side.col .nav {
  justify-content: center;
  padding: 0;
}

.nav__ic {
  flex: none;
}

.lbl {
  flex: 1;
  white-space: nowrap;
}

.cnt {
  font-size: 12px;
  font-weight: 500;
  color: var(--tx2);
  background: var(--sxh);
  border-radius: 10px;
  padding: 0 8px;
  line-height: 20px;
  flex: none;
}

.nav.act .cnt {
  background: var(--tx);
  color: var(--bg);
}

.spacer {
  flex: 1;
}

.sdiv {
  height: 1px;
  background: var(--sbd);
  margin: 0;
}

.side__theme :deep(.theme-selector__trigger--sidebar) {
  height: 40px;
  padding: 0 12px;
  border-radius: 10px;
  color: var(--sx);
  font-size: 14px;
}

.side.col .side__theme :deep(.theme-selector__trigger--sidebar) {
  justify-content: center;
  align-items: center;
  padding: 0;
  gap: 0;
}

.side.col .side__theme :deep(.theme-selector__menu) {
  left: calc(100% + 18px);
  bottom: 0;
  width: 176px;
}

.sbtm {
  width: 100%;
  font: inherit;
  font-size: 14px;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 12px;
  height: 40px;
  border-radius: 10px;
  border: 0;
  background: transparent;
  color: var(--sx);
  cursor: pointer;
  text-align: left;
}

.sbtm:hover {
  background: var(--sxh);
  color: var(--tx);
}

.side.col .sbtm {
  justify-content: center;
  padding: 0;
}

/* Elevated Main Panel */
.main {
  position: absolute;
  top: 12px;
  bottom: 12px;
  right: 12px;
  left: 276px;
  background: var(--surf);
  border-radius: 24px;
  box-shadow: var(--shadow-lg), 0 0 0 1px var(--bd);
  overflow: auto;
  padding: 20px 32px 48px;
  transition: left 0.2s ease;
}

.shell.col .main {
  left: 84px;
}

.in {
  max-width: 1180px;
  margin: 0 auto;
}

.crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--tx3);
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
  padding: 12px 16px;
  margin-bottom: 28px;
}

.crumb b {
  font-weight: 500;
  color: var(--tx2);
}

.crumb__av {
  width: 20px;
  height: 20px;
  border-radius: 6px;
  background: var(--pri);
  color: var(--on-pri);
  font-size: 9px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

/* Mobile / Tablet Topbar & Tabbar */
.topbar,
.tabbar {
  display: none;
}

.topbar__ws {
  flex: 1;
  max-width: 360px;
  min-width: 0;
}

.topbar__theme :deep(.theme-selector__menu) {
  bottom: auto;
  top: calc(100% + 8px);
  left: auto;
  right: 0;
}

.tab {
  flex: 1;
  font: inherit;
  font-size: 11px;
  font-weight: 500;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 6px 0;
  border: 0;
  background: transparent;
  color: var(--tx3);
  text-decoration: none;
  cursor: pointer;
  border-radius: 10px;
}

.tab.act {
  color: var(--pritx);
}

.tab.act .tdot {
  background: var(--pribg);
}

.tdot {
  width: 48px;
  height: 28px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
}

@media (max-width: 1024px) {
  .side {
    display: none;
  }

  .topbar {
    display: flex;
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    height: 68px;
    z-index: 30;
    align-items: center;
    gap: 10px;
    padding: 10px 16px;
    background: transparent;
    color: var(--tx);
  }

  .tabbar {
    display: flex;
    position: fixed;
    left: 8px;
    right: 8px;
    bottom: 8px;
    z-index: 30;
    background: var(--surf);
    border: 1px solid var(--bd);
    border-radius: 20px;
    box-shadow: var(--shadow-md);
    padding: 6px 8px calc(6px + env(safe-area-inset-bottom));
  }

  .shell.col .main,
  .main {
    left: 8px;
    right: 8px;
    top: 68px;
    bottom: 84px;
    border-radius: 20px;
    padding: 16px 16px 28px;
  }
}
</style>
