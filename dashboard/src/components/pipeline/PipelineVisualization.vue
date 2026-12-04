<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import {
  Check,
  Pencil,
  Trash2,
  Zap,
  Clock,
  Shield,
  ArrowRight,
  Loader2,
  Flag,
} from 'lucide-vue-next'
import type { Stage, StageType } from '@/types'

const props = defineProps<{
  stages: Stage[]
  currentStageId?: string
  mode: 'BUILDER' | 'OPERATIONAL'
  loading?: boolean
}>()

const emit = defineEmits<{
  (e: 'add'): void
  (e: 'edit', stage: Stage): void
  (e: 'delete', stage: Stage): void
  (e: 'reorder', stages: Stage[]): void
  (e: 'promote'): void
}>()

// Internal copy for drag reorder in builder mode
const localStages = ref<Stage[]>([])
watch(() => props.stages, (val) => {
  localStages.value = [...val]
}, { immediate: true, deep: true })

const activeStage = computed(() => {
  if (props.mode !== 'OPERATIONAL') return null

  const currentIndex = props.stages.findIndex(
    s => s.environmentId === props.currentStageId
  )

  const current = props.stages[currentIndex]
  if (!current) return null

  return {
    current,
    next: props.stages[currentIndex + 1] || null,
    currentIndex
  }
})

// --- Drag & Drop ---
const dragIdx = ref<number | null>(null)
const overIdx = ref<number | null>(null)

function onDragStart(gi: number) {
  if (props.mode !== 'BUILDER') return
  dragIdx.value = gi
}

function onDragOver(e: DragEvent, gi: number) {
  if (props.mode !== 'BUILDER' || dragIdx.value === null) return
  e.preventDefault()
  overIdx.value = gi
  if (dragIdx.value === gi) return
  const items = [...localStages.value]
  const item = items.splice(dragIdx.value, 1)[0]!
  items.splice(gi, 0, item)
  localStages.value = items
  dragIdx.value = gi
}

function onDrop() {
  if (props.mode !== 'BUILDER') return
  dragIdx.value = null
  overIdx.value = null
  emit('reorder', localStages.value)
}

function onDragEnd() {
  dragIdx.value = null
  overIdx.value = null
}

// --- Status helpers ---
function status(gi: number): string {
  if (props.mode !== 'OPERATIONAL') return 'default'

  if (!props.currentStageId) {
    return 'upcoming'
  }

  const ci = props.stages.findIndex(
    s => s.environmentId === props.currentStageId
  )
  if (ci === -1) return 'upcoming'
  if (gi < ci) return 'completed'
  if (gi === ci) return 'active'
  return 'upcoming'
}

function gateIcon(t?: StageType) {
  return t === 'AUTOMATIC' ? Zap : t === 'SCHEDULED' ? Clock : Shield
}

function gateText(t?: StageType) {
  return t === 'AUTOMATIC' ? 'Auto' : t === 'SCHEDULED' ? 'Scheduled' : 'Approval'
}

function typeLabel(t: StageType) {
  return t === 'AUTOMATIC' ? 'Automatic' : t === 'SCHEDULED' ? 'Scheduled' : 'Manual'
}

function stageSub(stage: Stage, i: number): string {
  if (props.mode !== 'OPERATIONAL') return typeLabel(stage.type)
  const st = status(i)
  if (st === 'completed') return 'Live'
  if (st === 'active') return i === localStages.value.length - 1 ? 'Fully promoted' : 'Ready to promote'
  return 'Not yet'
}

function envBorderColor(name?: string): string {
  const n = (name || '').toLowerCase()
  if (n === 'staging') return 'var(--pri)'
  if (n === 'prod') return 'var(--tx)'
  if (n === 'dev') return 'var(--tx3)'
  return 'var(--on)'
}

function dotStyle(stage: Stage, i: number) {
  if (props.mode !== 'OPERATIONAL') {
    return {
      background: 'var(--surf)',
      borderColor: envBorderColor(stage.environmentName),
      color: 'var(--tx2)',
    }
  }
  const st = status(i)
  if (st === 'completed') {
    return {
      background: 'var(--on)',
      borderColor: 'var(--on)',
      color: 'var(--on-pri)',
    }
  }
  if (st === 'active') {
    return {
      background: 'var(--surf)',
      borderColor: 'var(--pri)',
      color: 'var(--pritx)',
    }
  }
  return {
    background: 'var(--surf)',
    borderColor: 'var(--bd2)',
    color: 'var(--tx3)',
  }
}
</script>

<template>
  <div class="plx" :class="{ 'plx-p': mode === 'OPERATIONAL', ed: mode === 'BUILDER' }">
    <div class="plx-scroll">
      <div class="plx-row">
        <template v-for="(stage, i) in localStages" :key="stage.id || stage.environmentId || i">
          <div
            class="plx-st"
            :class="{
              lndn: mode === 'OPERATIONAL' && status(i) === 'completed',
              drg: dragIdx === i,
              ovr: mode === 'BUILDER' && dragIdx !== null && overIdx === i && dragIdx !== i,
            }"
            :draggable="mode === 'BUILDER'"
            @dragstart="onDragStart(i)"
            @dragover="onDragOver($event, i)"
            @drop="onDrop"
            @dragend="onDragEnd"
          >
            <span v-if="mode === 'OPERATIONAL' && status(i) === 'active'" class="plx-tag">
              <Flag :size="12" />
              Feature is here
            </span>

            <span
              class="plx-dot"
              :class="{ hr: mode === 'OPERATIONAL' && status(i) === 'active' }"
              :style="dotStyle(stage, i)"
            >
              <Check v-if="mode === 'OPERATIONAL' && status(i) === 'completed'" :size="13" :stroke-width="3" />
              <span v-else>{{ i + 1 }}</span>
            </span>

            <div class="plx-info">
              <span class="plx-name">{{ stage.environmentName || 'Stage' }}</span>
              <span class="plx-sub">{{ stageSub(stage, i) }}</span>

              <div v-if="mode === 'BUILDER'" class="plx-ops">
                <button
                  type="button"
                  class="plx-btn"
                  :aria-label="`Edit ${stage.environmentName || 'stage'}`"
                  title="Edit stage"
                  @click="emit('edit', stage)"
                >
                  <Pencil :size="15" />
                </button>
                <button
                  type="button"
                  class="plx-btn del"
                  :aria-label="`Remove ${stage.environmentName || 'stage'}`"
                  title="Remove stage"
                  @click="emit('delete', stage)"
                >
                  <Trash2 :size="15" />
                </button>
              </div>
            </div>
          </div>

          <div
            v-if="i < localStages.length - 1"
            class="plx-seg"
            :class="{ dn: mode === 'OPERATIONAL' && status(i) === 'completed' }"
          >
            <span
              class="plx-gate"
              :class="{
                auto: localStages[i + 1]?.type === 'AUTOMATIC' || localStages[i + 1]?.type === 'SCHEDULED',
              }"
            >
              <component :is="gateIcon(localStages[i + 1]?.type)" :size="13" />
              {{ gateText(localStages[i + 1]?.type) }}
            </span>
          </div>
        </template>
      </div>
    </div>

    <!-- Operational Action Panel -->
    <div v-if="mode === 'OPERATIONAL' && activeStage" class="op-panel">
      <div class="op-panel__info">
        <div class="op-panel__badge">Current Environment</div>
        <div class="op-panel__env">{{ activeStage.current.environmentName }}</div>
        <div v-if="activeStage.next" class="op-panel__next">
          Next Target: <strong>{{ activeStage.next.environmentName }}</strong>
        </div>
      </div>

      <button
        v-if="activeStage.next"
        type="button"
        class="op-panel__btn"
        :disabled="loading"
        @click="emit('promote')"
      >
        <Loader2 v-if="loading" :size="14" class="spin" />
        <template v-else>
          Promote to {{ activeStage.next.environmentName }}
          <ArrowRight :size="14" />
        </template>
      </button>
    </div>
  </div>
</template>

<style scoped>
.plx {
  container-type: inline-size;
  width: 100%;
  color: var(--tx);
  font-size: 14px;
  line-height: 1.4;
}

.plx-scroll {
  overflow-x: auto;
  padding: 2px 4px 6px;
}

.plx-row {
  display: flex;
  align-items: flex-start;
  width: max-content;
  min-width: 100%;
  padding-top: 6px;
}

.plx-p .plx-row {
  padding-top: 36px;
}

.plx-st {
  flex: none;
  width: 104px;
  display: flex;
  flex-direction: column;
  align-items: center;
  position: relative;
}

.plx.ed .plx-st {
  cursor: grab;
}

.plx-st.drg {
  opacity: 0.4;
}

.plx.ed .plx-st.ovr {
  outline: 2px dashed var(--pri);
  outline-offset: 4px;
  border-radius: 12px;
}

.plx-dot {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: 3px solid;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 600;
  flex: none;
  transition: all 0.25s;
}

.plx-dot.hr {
  box-shadow: 0 0 0 6px var(--pribg);
}

.plx-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  margin-top: 10px;
  gap: 1px;
}

.plx-name {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 14px;
  font-weight: 500;
  color: var(--tx);
}

.plx-sub {
  font-size: 12px;
  color: var(--tx3);
}

.plx-tag {
  position: absolute;
  top: -33px;
  left: 50%;
  transform: translateX(-50%);
  display: inline-flex;
  align-items: center;
  gap: 5px;
  background: var(--pri);
  color: var(--on-pri);
  font-size: 11px;
  font-weight: 500;
  border-radius: 6px;
  padding: 1px 8px;
  white-space: nowrap;
}

.plx-tag::after {
  content: '';
  position: absolute;
  bottom: -4px;
  left: 50%;
  margin-left: -4px;
  border: 4px solid transparent;
  border-bottom: 0;
  border-top-color: var(--pri);
}

.plx-seg {
  flex: 1;
  min-width: 84px;
  margin-top: 10px;
  height: 4px;
  border-radius: 2px;
  position: relative;
  background: var(--bd);
  transition: background 0.25s;
}

.plx-seg.dn {
  background: var(--on);
}

.plx-gate {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 26px;
  padding: 0 10px;
  border-radius: 13px;
  border: 1px solid var(--bd2);
  background: var(--surf);
  font: inherit;
  font-size: 12px;
  font-weight: 500;
  color: var(--tx2);
  white-space: nowrap;
}

.plx-gate.auto {
  color: var(--ontx);
}

.plx-ops {
  display: flex;
  gap: 2px;
  margin-top: 6px;
}

.plx-btn {
  width: 26px;
  height: 26px;
  border-radius: 7px;
  border: 0;
  background: transparent;
  color: var(--tx3);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.plx-btn:hover:not(:disabled) {
  background: var(--bd);
  color: var(--tx);
}

.plx-btn.del:hover:not(:disabled) {
  background: var(--dbg);
  color: var(--dtx);
}

/* Operational Action Panel */
.op-panel {
  margin-top: 1.5rem;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  width: 100%;
  padding: 1rem 1.25rem;
  border: 1px solid var(--bd);
  background: var(--bg);
  border-radius: var(--radius-lg);
}

.op-panel__info {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.op-panel__badge {
  font-size: 0.7rem;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: var(--tx3);
  font-weight: 700;
}

.op-panel__env {
  font-size: 1rem;
  font-weight: 800;
  color: var(--tx);
}

.op-panel__next {
  font-size: 0.82rem;
  color: var(--tx2);
}

.op-panel__btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  padding: 0.85rem 1.25rem;
  border: none;
  border-radius: var(--radius-md);
  background: var(--pri);
  color: var(--on-pri);
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.op-panel__btn:hover:not(:disabled) {
  transform: translateY(-1px);
  background: var(--prih);
}

.op-panel__btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

@container (max-width: 560px) {
  .plx .plx-scroll {
    overflow: visible;
  }

  .plx .plx-row {
    flex-direction: column;
    align-items: stretch;
    width: auto;
    min-width: 0;
    padding-top: 0;
  }

  .plx .plx-st {
    flex-direction: row;
    align-items: flex-start;
    width: auto;
    gap: 14px;
    padding-bottom: 0;
  }

  .plx .plx-st:not(:last-child)::after {
    content: '';
    position: absolute;
    left: 10px;
    top: 30px;
    bottom: 0;
    width: 4px;
    border-radius: 2px;
    background: var(--bd);
  }

  .plx .plx-st.lndn::after {
    background: var(--on);
  }

  .plx .plx-info {
    align-items: flex-start;
    text-align: left;
    padding-top: 1px;
    margin-top: 0;
  }

  .plx .plx-tag {
    position: static;
    transform: none;
    margin-top: 6px;
  }

  .plx .plx-tag::after {
    display: none;
  }

  .plx .plx-seg {
    width: 4px;
    height: auto;
    min-height: 52px;
    min-width: 0;
    margin: 0 0 6px 10px;
    flex: none;
  }

  .plx .plx-gate {
    left: 20px;
    top: 50%;
    transform: translateY(-50%);
  }
}

.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}
</style>
