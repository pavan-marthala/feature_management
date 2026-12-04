<script setup lang="ts">
import { onMounted, ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useFeatureStore } from '@/stores/featureStore'
import GlassCard from '@/components/ui/GlassCard.vue'
import Badge from '@/components/ui/Badge.vue'
import ToggleSwitch from '@/components/ui/ToggleSwitch.vue'
import Modal from '@/components/ui/Modal.vue'
import LoadingSkeleton from '@/components/ui/LoadingSkeleton.vue'
import {
  ArrowLeft,
  Pencil,
  Trash2,
  Shield,
  Clock,
  Globe,
  ToggleLeft,
  User,
  Copy,
  Check,
  History,
  GitBranch,
  X,
  Zap,
  ArrowRight,
  Plus,
} from 'lucide-vue-next'
import type { Feature } from '@/types'
import PipelineVisualization from '@/components/pipeline/PipelineVisualization.vue'
import SideDrawer from '@/components/ui/SideDrawer.vue'
import { useWorkflowStore } from '@/stores/workflowStore'
import { useUiStore } from '@/stores/uiStore'

function formatDate(dateStr: string) {
  const date = new Date(dateStr)
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
    hour12: true
  }).format(date)
}

const route = useRoute()
const router = useRouter()
const featureStore = useFeatureStore()
const workflowStore = useWorkflowStore()
const uiStore = useUiStore()
const showDeleteModal = ref(false)
const showAddOwnerModal = ref(false)
const showHistoryDrawer = ref(false)
const newOwnerName = ref('')
const copied = ref(false)

const featureId = computed(() => route.params.id as string)

onMounted(async () => {
  await featureStore.fetchFeature(featureId.value, 'ID')
  await featureStore.fetchPropagationHistory(featureId.value)
  const f = featureStore.selectedFeature
  if (f?.workflowId) {
    await workflowStore.fetchWorkflow(f.workflowId)
  }
})

const feature = computed(() => featureStore.selectedFeature)

function getStrategyInfo(strategy?: string) {
  switch (strategy) {
    case 'BooleanFeatureStrategy':
      return { label: 'Boolean Toggle', variant: 'cyan' as const, icon: ToggleLeft, description: 'Simple on/off toggle' }
    case 'JWTClaimFeatureStrategy':
      return { label: 'JWT Claim', variant: 'indigo' as const, icon: Shield, description: 'Based on JWT token claims' }
    case 'HTTPRequestFeatureStrategy':
      return { label: 'HTTP Request', variant: 'warning' as const, icon: Globe, description: 'Based on HTTP request properties' }
    case 'ScheduleFeatureStrategy':
      return { label: 'Schedule', variant: 'success' as const, icon: Clock, description: 'Time-based feature activation' }
    default:
      return { label: 'Unknown', variant: 'default' as const, icon: ToggleLeft, description: 'Unknown strategy' }
  }
}

async function handleDelete() {
  if (!feature.value) return
  try {
    await featureStore.deleteFeature(feature.value.id, feature.value.etag)
    router.push(`/features`)
  } catch {
    // Toast already shown
  }
  showDeleteModal.value = false
}

async function handleAddOwner() {
  if (!feature.value || !newOwnerName.value.trim()) return
  await featureStore.addOwnerToFeature(feature.value.id, newOwnerName.value.trim())
  newOwnerName.value = ''
  showAddOwnerModal.value = false
}

async function handleRemoveOwner(ownerName: string) {
  if (!feature.value) return
  await featureStore.removeOwnerFromFeature(feature.value.id, ownerName, feature.value.etag)
}

async function handleToggle(f: Feature) {
  await featureStore.toggleFeature(f)
  // Re-fetch to update etag
  await featureStore.fetchFeature(featureId.value, 'ID')
}

function copyId() {
  if (feature.value) {
    navigator.clipboard.writeText(feature.value.id)
    copied.value = true
    setTimeout(() => { copied.value = false }, 2000)
  }
}

async function handlePromote() {
  if (!feature.value) return
  try {
    await featureStore.propagateFeature(feature.value.id)
  } catch (err) {
    console.error('Promotion failed', err)
  }
}

const currentWorkflow = computed(() => {
  return workflowStore.selectedWorkflow
})

const jsonOpen = ref(true)
const copiedJson = ref(false)

function copyJson() {
  if (!feature.value) return
  navigator.clipboard.writeText(JSON.stringify(feature.value, null, 2))
  copiedJson.value = true
  setTimeout(() => { copiedJson.value = false }, 2000)
}

const jsonLines = computed(() => {
  if (!feature.value) return []
  const raw = JSON.stringify(feature.value, null, 2).split('\n')
  return raw.map((line) => {
    const indMatch = line.match(/^(\s*)/)
    const ind = indMatch?.[1] ?? ''
    const rest = line.slice(ind.length)
    const kvMatch = rest.match(/^("[^"]+"):\s*(.+?)(,?)$/)
    if (kvMatch) {
      const val = kvMatch[2] ?? ''
      let cls = ''
      if (val.startsWith('"')) cls = 'js'
      else if (val === 'true' || val === 'false' || val === 'null') cls = 'jb'
      else if (/^-?\d/.test(val)) cls = 'jn'
      return { ind, hasKey: true, key: kvMatch[1] ?? '', val, cls, comma: kvMatch[3] ?? '' }
    }
    const valMatch = rest.match(/^(.+?)(,?)$/)
    const val = valMatch?.[1] ?? rest
    let cls = ''
    if (val.startsWith('"')) cls = 'js'
    else if (val === 'true' || val === 'false' || val === 'null') cls = 'jb'
    else if (/^-?\d/.test(val)) cls = 'jn'
    return { ind, hasKey: false, key: '', val, cls, comma: valMatch?.[2] ?? '' }
  })
})

const cronParts = computed(() => {
  const cron = (feature.value?.configuration as any)?.cron || ''
  const parts = cron.trim().split(/\s+/)
  const labels = ['Minute', 'Hour', 'Day', 'Month', 'Weekday']
  return labels.map((l, i) => ({ l, v: parts[i] || '*' }))
})

const jwtDisplay = computed(() => {
  const cfg = feature.value?.configuration as any
  if (!cfg || cfg.strategy !== 'JWTClaimFeatureStrategy') return null
  const claims = cfg.claims || {}
  if (Array.isArray(claims.scopes)) {
    return { kind: 'scopes' as const, label: 'Scopes', items: claims.scopes as string[] }
  }
  if (Array.isArray(claims.roles)) {
    return { kind: 'roles' as const, label: 'Roles', items: claims.roles as string[] }
  }
  if (Array.isArray(claims.claims)) {
    return {
      kind: 'claims' as const,
      label: 'Custom Claims',
      rows: (claims.claims as Array<{ name: string; value: string }>),
    }
  }
  const entries = Object.entries(claims)
  return {
    kind: 'claims' as const,
    label: 'Claims',
    rows: entries.map(([n, v]) => ({
      name: n,
      value: typeof v === 'string' ? v : JSON.stringify(v),
    })),
  }
})

async function openHistory() {
  await featureStore.fetchPropagationHistory(featureId.value)
  showHistoryDrawer.value = true
}
</script>

<template>
  <div class="feature-detail" v-if="feature">
    <!-- Back -->
    <button class="back-btn" @click="router.push(`/features`)">
      <ArrowLeft :size="18" /> Back to Features
    </button>

    <LoadingSkeleton v-if="featureStore.loading && !feature" variant="card" />

    <template v-else-if="feature">
      <!-- Header -->
      <div class="detail-header animate-fadeInUp">
        <div class="detail-header__info">
          <div class="detail-header__name-row">
            <h1 class="detail-header__name">{{ feature.name }}</h1>
            <Badge v-bind="getStrategyInfo(feature.configuration?.strategy)" />
            <Badge :label="feature.enabled ? 'Enabled' : 'Disabled'"
              :variant="feature.enabled ? 'success' : 'default'" />
          </div>
          <p class="detail-header__desc">{{ feature.description || 'No description provided' }}</p>
        </div>
        <div class="detail-header__actions">
          <ToggleSwitch :model-value="feature.enabled" size="lg" @update:model-value="handleToggle(feature)" />
          <button class="btn btn--ghost" @click="openHistory">
            <History :size="16" /> History
          </button>
          <button class="btn btn--ghost" @click="uiStore.openFeatureModal(feature.id)">
            <Pencil :size="16" /> Edit
          </button>
          <button class="btn btn--danger" @click="showDeleteModal = true">
            <Trash2 :size="16" /> Delete
          </button>
        </div>
      </div>

      <!-- Pipeline Visualization -->
      <GlassCard class="animate-fadeInUp stagger-1 pipeline-section">
        <div class="pipeline-header">
          <h2 class="card-title">
            <GitBranch :size="18" />
            Propagation Pipeline
          </h2>
          <span v-if="currentWorkflow" class="workflow-badge">
            Using: {{ currentWorkflow.name }}
          </span>
        </div>

        <div class="pipeline-wrapper">
          <PipelineVisualization v-if="currentWorkflow && 'stages' in currentWorkflow"
            :stages="(currentWorkflow as any).stages" :current-stage-id="feature.environmentId"
            :loading="featureStore.loading" mode="OPERATIONAL" @promote="handlePromote" />
          <div v-else class="no-workflow glass">
            <p>No propagation workflow assigned to this feature.</p>
            <button class="btn btn--primary btn--sm" @click="router.push('/workflows')">Configure Workflow</button>
          </div>
        </div>
      </GlassCard>

      <!-- Content Grid -->
      <div class="cols">
        <!-- Configuration Card -->
        <div class="card sec animate-fadeInUp stagger-1">
          <div class="sech" style="margin-bottom: 16px;">
            <div class="sect">Configuration</div>
          </div>
          <div class="stratbox">
            <span class="tile stratbox__tile">
              <component :is="getStrategyInfo(feature.configuration?.strategy).icon" :size="20" />
            </span>
            <div>
              <div class="stratbox__name">{{ getStrategyInfo(feature.configuration?.strategy).label }}</div>
              <div class="stratbox__desc">{{ getStrategyInfo(feature.configuration?.strategy).description }}</div>
            </div>
          </div>

          <!-- Boolean Strategy -->
          <template v-if="feature.configuration?.strategy === 'BooleanFeatureStrategy'">
            <div class="cap">Value</div>
            <Badge
              :label="(feature.configuration as any).value ? 'True' : 'False'"
              :variant="(feature.configuration as any).value ? 'success' : 'danger'"
            />
            <p class="config-help">The stored value for this boolean feature.</p>
          </template>

          <!-- JWT Claim Strategy -->
          <template v-else-if="feature.configuration?.strategy === 'JWTClaimFeatureStrategy' && jwtDisplay">
            <div class="cap">Based on {{ jwtDisplay.label }}</div>
            <div v-if="jwtDisplay.kind === 'scopes'" class="tagc-list">
              <span v-for="item in jwtDisplay.items" :key="item" class="tagc">{{ item }}</span>
            </div>
            <div v-else-if="jwtDisplay.kind === 'roles'" class="tagc-list">
              <span v-for="item in jwtDisplay.items" :key="item" class="tagc on">{{ item }}</span>
            </div>
            <div v-else class="claims-stack">
              <div v-for="(row, idx) in jwtDisplay.rows" :key="idx" class="box mono">
                <span style="color: var(--pritx)">{{ row.name }}</span>
                <span style="color: var(--tx3)"> = </span>
                <span style="color: var(--ontx)">{{ row.value }}</span>
              </div>
            </div>
          </template>

          <!-- HTTP Request Strategy -->
          <template v-else-if="feature.configuration?.strategy === 'HTTPRequestFeatureStrategy'">
            <template v-if="(feature.configuration as any).header">
              <div class="cap">Based on HTTP Header</div>
              <div class="box mono">
                <span style="color: var(--pritx)">{{ (feature.configuration as any).header.name }}</span>
                <span style="color: var(--tx3)"> : </span>
                <span style="color: var(--ontx)">{{ (feature.configuration as any).header.value }}</span>
              </div>
            </template>
            <template v-if="(feature.configuration as any).requestBody">
              <div class="cap" style="margin-top: 12px;">Based on Request Body</div>
              <div class="box mono">
                <span style="color: var(--pritx)">{{ (feature.configuration as any).requestBody.path }}</span>
                <span style="color: var(--tx3)"> = </span>
                <span style="color: var(--ontx)">{{ (feature.configuration as any).requestBody.value }}</span>
              </div>
            </template>
            <template v-if="(feature.configuration as any).query">
              <div class="cap" style="margin-top: 12px;">Based on Query Parameter</div>
              <div class="box mono">
                <span style="color: var(--pritx)">{{ (feature.configuration as any).query.name }}</span>
                <span style="color: var(--tx3)"> = </span>
                <span style="color: var(--ontx)">{{ (feature.configuration as any).query.value }}</span>
              </div>
            </template>
          </template>

          <!-- Schedule Strategy -->
          <template v-else-if="feature.configuration?.strategy === 'ScheduleFeatureStrategy'">
            <div class="cap">Schedule</div>
            <div class="cronp">
              <div v-for="p in cronParts" :key="p.l">
                <div class="mono cronp__val">{{ p.v }}</div>
                <div class="cronp__lbl">{{ p.l }}</div>
              </div>
            </div>
            <div class="mono cron-raw">{{ (feature.configuration as any).cron }}</div>
          </template>
        </div>

        <!-- Metadata Card -->
        <div class="card sec animate-fadeInUp stagger-2">
          <div class="sech" style="margin-bottom: 16px;">
            <div class="sect">Metadata</div>
          </div>
          <div class="meta-stack">
            <div>
              <div class="cap">Feature ID</div>
              <div class="meta-id-row">
                <span class="mono meta-id-text">{{ feature.id }}</span>
                <button
                  type="button"
                  class="ib"
                  style="width: 28px; height: 28px;"
                  aria-label="Copy feature ID"
                  :title="copied ? 'Copied' : 'Copy feature ID'"
                  @click="copyId"
                >
                  <Check v-if="copied" :size="16" style="color: var(--on);" />
                  <Copy v-else :size="16" />
                </button>
              </div>
            </div>
            <div>
              <div class="cap">Version (ETag)</div>
              <div class="kvv mono">{{ feature.etag }}</div>
            </div>
            <div>
              <div class="cap">Strategy</div>
              <div class="kvv mono">{{ feature.configuration?.strategy || 'None' }}</div>
            </div>
          </div>
        </div>

        <!-- Owners Card -->
        <div class="card sec animate-fadeInUp stagger-3">
          <div class="sech" style="margin-bottom: 16px;">
            <div class="sect">
              <User :size="18" />
              Owners
            </div>
            <button type="button" class="btn2 btn2--sm" @click="showAddOwnerModal = true">
              <Plus :size="15" />
              Add owner
            </button>
          </div>
          <div v-if="feature.owners?.length" class="owners-list">
            <span v-for="owner in feature.owners" :key="owner" class="owner-pill">
              <span class="owner-pill__av">{{ owner.charAt(0).toUpperCase() }}</span>
              <span class="owner-pill__name">{{ owner }}</span>
              <button
                type="button"
                class="ib"
                style="width: 26px; height: 26px;"
                :aria-label="`Remove ${owner}`"
                @click="handleRemoveOwner(owner)"
              >
                <Trash2 :size="15" />
              </button>
            </span>
          </div>
          <p v-else class="no-data">No owners assigned</p>
          <p class="owners-hint">A feature needs at least one owner.</p>
        </div>
      </div>

      <!-- Raw JSON Card -->
      <div class="card sec animate-fadeInUp stagger-4">
        <div class="sech" :style="{ marginBottom: jsonOpen ? '16px' : '0' }">
          <div class="sect">Raw configuration (JSON)</div>
          <div style="display: flex; gap: 8px;">
            <button type="button" class="btn2 btn2--sm" @click="copyJson">
              <Check v-if="copiedJson" :size="15" style="color: var(--on);" />
              <Copy v-else :size="15" />
              {{ copiedJson ? 'Copied' : 'Copy JSON' }}
            </button>
            <button
              type="button"
              class="btn2 btn2--sm"
              :aria-expanded="jsonOpen"
              @click="jsonOpen = !jsonOpen"
            >
              {{ jsonOpen ? 'Hide' : 'Show' }}
            </button>
          </div>
        </div>
        <div v-if="jsonOpen" class="code" tabindex="0" aria-label="Feature JSON">
          <div v-for="(l, idx) in jsonLines" :key="idx" class="jl">
            <span>{{ l.ind }}</span>
            <template v-if="l.hasKey"><span class="jk">{{ l.key }}</span><span>: </span></template>
            <span :class="l.cls">{{ l.val }}</span><span>{{ l.comma }}</span>
          </div>
        </div>
      </div>
    </template>

    <!-- Delete Modal -->
    <Modal :show="showDeleteModal" title="Delete Feature" size="sm" @close="showDeleteModal = false">
      <p style="color: var(--tx2); font-size: 0.9rem;">
        Are you sure you want to delete <strong>{{ feature?.name }}</strong>? This action cannot be undone.
      </p>
      <template #footer>
        <button class="btn btn--ghost" @click="showDeleteModal = false">Cancel</button>
        <button class="btn btn--danger" @click="handleDelete">Delete</button>
      </template>
    </Modal>

    <Modal :show="showAddOwnerModal" title="Add Owner" size="sm" @close="showAddOwnerModal = false">
      <div class="form-group">
        <label class="form-label">Owner Name or ID</label>
        <input v-model="newOwnerName" type="text" class="form-input" placeholder="e.g. john.doe"
          @keyup.enter="handleAddOwner" />
      </div>
      <template #footer>
        <button class="btn btn--ghost" @click="showAddOwnerModal = false">Cancel</button>
        <button class="btn btn--primary" @click="handleAddOwner" :disabled="!newOwnerName.trim()">Add</button>
      </template>
    </Modal>

    <!-- History Drawer -->
    <SideDrawer :show="showHistoryDrawer" title="Propagation History" @close="showHistoryDrawer = false">
      <div v-if="featureStore.propagationHistory.length === 0" class="history-empty">
        <div class="empty-state-icon">
          <Clock :size="48" />
        </div>
        <p>No promotion history found for this feature.</p>
      </div>
      <div v-else class="premium-timeline">
        <div v-for="log in featureStore.propagationHistory" :key="log.id" class="timeline-event">
          <div class="timeline-event__sidebar">
            <div class="timeline-event__dot" :class="`timeline-event__dot--${log.status.toLowerCase()}`">
              <Check v-if="log.status === 'SUCCESS'" :size="12" />
              <Clock v-else-if="log.status === 'PENDING'" :size="12" />
              <X v-else :size="12" />
            </div>
            <div class="timeline-event__line"></div>
          </div>

          <div class="timeline-event__card">
            <div class="event-header">
              <div class="event-user">
                <div class="user-avatar">{{ log.promotedBy.charAt(0).toUpperCase() }}</div>
                <span class="user-name">{{ log.promotedBy }}</span>
              </div>
              <span class="event-time">{{ formatDate(log.createdAt) }}</span>
            </div>

            <div class="event-details">
              <div class="propagation-path">
                <div class="env-node">
                  <Globe :size="12" />
                  {{ log.sourceEnvironmentId.split('-')[0] }}
                </div>
                <ArrowRight :size="14" class="path-arrow" />
                <div class="env-node env-node--target">
                  <Zap :size="12" />
                  {{ log.targetEnvironmentId.split('-')[0] }}
                </div>
              </div>

              <Badge :label="log.status"
                :variant="log.status === 'SUCCESS' ? 'success' : log.status === 'PENDING' ? 'warning' : 'danger'"
                size="sm" />
            </div>
          </div>
        </div>
      </div>
    </SideDrawer>
  </div>
</template>

<style scoped>
.detail-page {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: none;
  border: none;
  color: var(--tx2);
  font-size: 0.85rem;
  font-family: inherit;
  cursor: pointer;
  padding: 6px 0;
  transition: color var(--transition-fast);
  width: fit-content;
}

.back-btn:hover {
  color: var(--pritx);
}

/* Header */
.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1rem;
  flex-wrap: wrap;
}

.detail-header__name-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.detail-header__name {
  font-size: 28px;
  line-height: 1.2;
  font-weight: 600;
  letter-spacing: -0.02em;
}

.detail-header__desc {
  color: var(--tx2);
  font-size: 0.9rem;
  margin-top: 6px;
}

.detail-header__actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

/* Cards & Grid (Dashboard.dc.html) */
.cols {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 16px;
}

.card {
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
}

.sec {
  padding: 24px;
}

.sech {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.sect {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 17px;
  font-weight: 600;
  color: var(--tx);
}

.cap {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--tx3);
  margin-bottom: 6px;
}

.mono {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.tile {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.stratbox {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 12px;
  background: var(--bg);
  border: 1px solid var(--bd);
  margin-bottom: 20px;
}

.stratbox__tile {
  width: 40px;
  height: 40px;
  background: var(--pribg);
  color: var(--pritx);
}

.stratbox__name {
  font-weight: 600;
  color: var(--tx);
}

.stratbox__desc {
  font-size: 13px;
  color: var(--tx2);
}

.config-help {
  margin: 10px 0 0;
  font-size: 13px;
  color: var(--tx3);
}

.tagc-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.tagc {
  display: inline-flex;
  align-items: center;
  height: 28px;
  padding: 0 12px;
  border-radius: 14px;
  background: var(--pribg);
  color: var(--pritx);
  font-size: 13px;
  font-weight: 500;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.tagc.on {
  background: var(--onbg);
  color: var(--ontx);
}

.claims-stack {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.box {
  border: 1px solid var(--bd);
  background: var(--bg);
  border-radius: 12px;
  padding: 12px 14px;
  font-size: 13px;
  overflow-wrap: anywhere;
}

.cronp {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 8px;
}

.cronp > div {
  text-align: center;
  padding: 10px 4px;
  border-radius: 10px;
  background: var(--bg);
  border: 1px solid var(--bd);
}

.cronp__val {
  font-size: 15px;
  color: var(--pritx);
}

.cronp__lbl {
  font-size: 10px;
  color: var(--tx3);
  margin-top: 2px;
}

.cron-raw {
  font-size: 12px;
  color: var(--tx3);
  margin-top: 10px;
}

/* Metadata */
.meta-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.meta-id-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.meta-id-text {
  font-size: 13px;
  color: var(--tx);
  overflow-wrap: anywhere;
}

.kvv {
  font-size: 14px;
  color: var(--tx);
  overflow-wrap: anywhere;
}

/* Icon & Outlined Buttons */
.ib {
  border: 0;
  background: transparent;
  color: var(--tx3);
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex: none;
  transition: background var(--transition-fast), color var(--transition-fast);
}

.ib:hover {
  background: var(--bd);
  color: var(--tx);
}

.btn2 {
  font: inherit;
  font-weight: 500;
  font-size: 14px;
  height: 38px;
  padding: 0 14px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  border: 1px solid var(--bd2);
  background: var(--surf);
  color: var(--tx);
  white-space: nowrap;
  transition: border-color var(--transition-fast), color var(--transition-fast);
}

.btn2--sm {
  height: 34px;
}

.btn2:hover {
  border-color: var(--pri);
  color: var(--pritx);
}

/* Owners */
.owners-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.owner-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 6px;
  border-radius: 19px;
  border: 1px solid var(--bd2);
  background: var(--surf);
  color: var(--tx2);
}

.owner-pill__av {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: var(--pri);
  color: var(--on-pri);
  font-size: 11px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.owner-pill__name {
  font-size: 14px;
  color: var(--tx);
}

.owners-hint {
  margin: 12px 0 0;
  font-size: 12px;
  color: var(--tx3);
}

/* Raw JSON Code Block */
.code {
  background: var(--bg);
  border: 1px solid var(--bd);
  border-radius: 12px;
  padding: 16px 18px;
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 13px;
  line-height: 1.7;
  overflow: auto;
  max-height: 340px;
  color: var(--tx);
}

.jl {
  white-space: pre;
}

.jk {
  color: var(--pritx);
}

.js {
  color: var(--ontx);
}

.jn {
  color: var(--wtx);
}

.jb {
  color: #8B5CF6;
}

/* Owners */
.owners-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.owner-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  background: var(--bg);
  border: 1px solid var(--bd2);
  border-radius: var(--radius-full);
  font-size: 0.8rem;
}

.owner-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--pri);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 0.65rem;
  font-weight: 600;
  color: var(--on-pri);
}

.owner-remove-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: none;
  border: none;
  color: var(--tx3);
  cursor: pointer;
  transition: all var(--transition-fast);
  margin-left: 2px;
}

.owner-remove-btn:hover {
  background: var(--dbg);
  color: var(--dtx);
}

.owners-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1rem;
}

.owners-header .card-title {
  margin-bottom: 0;
}

.no-data {
  color: var(--tx3);
  font-size: 0.85rem;
}

/* Buttons */
.btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: var(--radius-md);
  font-size: 0.85rem;
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  border: none;
  transition: all var(--transition-fast);
  white-space: nowrap;
}

.btn--ghost {
  background: transparent;
  color: var(--tx2);
  border: 1px solid var(--bd2);
}

.btn--ghost:hover {
  background: var(--bg);
  color: var(--tx);
}

.btn--danger {
  background: var(--dbg);
  color: var(--dtx);
  border: 1px solid var(--dbg);
}

.btn--danger:hover {
  filter: brightness(0.95);
}

.btn--primary {
  background: var(--pri);
  color: var(--on-pri);
  border: none;
  box-shadow: var(--shadow-sm);
}

.btn--primary:hover:not(:disabled) {
  background: var(--prih);
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.btn--primary:disabled {
  background: var(--bd);
  color: var(--tx3);
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
}

.btn--sm {
  padding: 4px 10px;
  font-size: 0.75rem;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 16px;
}

.form-label {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--tx2);
}

.form-input {
  background: var(--field);
  border: 1px solid var(--bd2);
  border-radius: var(--radius-md);
  padding: 10px 14px;
  color: var(--tx);
  font-family: inherit;
  font-size: 0.95rem;
  transition: border-color var(--transition-fast), box-shadow var(--transition-fast);
}

.form-input:focus {
  border-color: var(--pri);
  outline: none;
  box-shadow: none;
}

@media (max-width: 640px) {
  .detail-header {
    flex-direction: column;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }
}

/* Pipeline Section */
.pipeline-section {
  margin-bottom: 1.5rem;
}

.pipeline-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
  margin-bottom: 1.25rem;
}

.pipeline-header .card-title {
  margin-bottom: 0;
}

.pipeline-wrapper {
  width: 100%;
  overflow: hidden;
}

.pipeline-section {
  overflow: hidden;
}

.workflow-badge {
  font-size: 0.75rem;
  font-weight: 600;
  color: var(--tx2);
  background: var(--bg);
  padding: 4px 10px;
  border-radius: var(--radius-full);
}

.no-workflow {
  padding: 2rem;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: var(--tx2);
}

/* Premium Timeline Styles */
.premium-timeline {
  display: flex;
  flex-direction: column;
  padding: 1rem 0.5rem;
}

.timeline-event {
  display: flex;
  gap: 1.25rem;
}

.timeline-event:last-child .timeline-event__line {
  display: none;
}

.timeline-event__sidebar {
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 24px;
}

.timeline-event__dot {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2;
  border: 2px solid var(--surf);
  box-shadow: var(--shadow-sm);
}

.timeline-event__dot--success {
  background: var(--onbg);
  color: var(--ontx);
}

.timeline-event__dot--pending {
  background: var(--wbg);
  color: var(--wtx);
}

.timeline-event__dot--failed {
  background: var(--dbg);
  color: var(--dtx);
}

.timeline-event__line {
  flex: 1;
  width: 2px;
  background: var(--bd);
  margin: 4px 0;
}

.timeline-event__card {
  flex: 1;
  background: var(--bg);
  border: 1px solid var(--bd);
  border-radius: var(--radius-lg);
  padding: 1rem;
  margin-bottom: 1.5rem;
  transition: all 0.2s;
}

.timeline-event__card:hover {
  background: var(--surf);
  border-color: var(--pri);
  transform: translateX(2px);
}

.event-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.75rem;
}

.event-user {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-avatar {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--pri);
  color: var(--on-pri);
  font-size: 0.6rem;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.user-name {
  font-size: 0.85rem;
  font-weight: 600;
  color: var(--tx);
}

.event-time {
  font-size: 0.75rem;
  color: var(--tx3);
}

.event-details {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.propagation-path {
  display: flex;
  align-items: center;
  gap: 10px;
}

.env-node {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 0.8rem;
  font-weight: 700;
  color: var(--tx2);
  background: var(--surf);
  border: 1px solid var(--bd);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  text-transform: uppercase;
}

.env-node--target {
  color: var(--pritx);
  background: var(--pribg);
  border-color: var(--pribg);
}

.path-arrow {
  color: var(--tx3);
}

.history-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 4rem 2rem;
  text-align: center;
  color: var(--tx3);
}

.empty-state-icon {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: var(--bg);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 1.5rem;
  color: var(--tx3);
}

.history-empty p {
  font-size: 0.95rem;
  max-width: 200px;
}

@media (max-width: 768px) {
  .pipeline-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .workflow-badge {
    width: 100%;
  }
}
</style>
