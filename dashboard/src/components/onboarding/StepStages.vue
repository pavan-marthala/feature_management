<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useOnboardingStore } from '@/stores/onboardingStore'
import { useEnvironmentStore } from '@/stores/environmentStore'
import { workflowService } from '@/services/workflowService'
import {
  ArrowRight, Plus, Check, Loader2, AlertCircle, Sparkles,
} from 'lucide-vue-next'
import type { StageType } from '@/types'
import PipelineVisualization from '@/components/pipeline/PipelineVisualization.vue'

const emit = defineEmits<{ next: [] }>()
const onboarding = useOnboardingStore()
const envStore = useEnvironmentStore()

function openEditType(stage: any) {
  const types: StageType[] = ['MANUAL', 'AUTOMATIC', 'SCHEDULED']
  const currentIndex = types.indexOf(stage.type)
  const nextIndex = (currentIndex + 1) % types.length
  stage.type = types[nextIndex]
}

interface PipelineStage {
  id?: string
  etag?: number
  environmentId: string
  environmentName: string
  type: StageType
}

const pipeline = ref<PipelineStage[]>([])
const savedStageIds = ref<Array<{ id: string; etag: number }>>([])
const savedSignature = ref('')
const saving = ref(false)
const errorMsg = ref('')

const availableEnvs = computed(() =>
  envStore.environments.filter(
    (env) => !pipeline.value.some((s) => s.environmentId === env.id),
  ),
)

const currentSignature = computed(() =>
  JSON.stringify(pipeline.value.map((s) => ({ environmentId: s.environmentId, type: s.type }))),
)

const isUnchangedSaved = computed(
  () => savedStageIds.value.length > 0 && currentSignature.value === savedSignature.value,
)

const suggestedOrder = ['dev', 'staging', 'prod', 'qa', 'canary', 'preview']

onMounted(async () => {
  await envStore.fetchEnvironments(0, 100)

  let wfId = onboarding.createdWorkflowId
  if (!wfId) {
    try {
      const wfs = await workflowService.getWorkflows(0, 1)
      if (wfs.items?.[0]?.id) {
        wfId = wfs.items[0].id
        onboarding.setWorkflowId(wfId)
      }
    } catch {
      // ignore
    }
  }

  if (wfId) {
    try {
      const wf = await workflowService.getWorkflow(wfId)
      if (wf?.stages?.length) {
        const sorted = [...wf.stages].sort((a, b) => a.orderIndex - b.orderIndex)
        pipeline.value = sorted.map((s) => ({
          id: s.id,
          etag: (s as any).etag ?? 0,
          environmentId: s.environmentId,
          environmentName:
            s.environmentName ||
            envStore.environments.find((e) => e.id === s.environmentId)?.name ||
            'Unknown',
          type: s.type,
        }))
        savedStageIds.value = sorted
          .filter((s): s is typeof s & { id: string } => Boolean(s.id))
          .map((s) => ({ id: s.id, etag: (s as any).etag ?? 0 }))
        savedSignature.value = JSON.stringify(
          pipeline.value.map((s) => ({ environmentId: s.environmentId, type: s.type })),
        )
        onboarding.setOnboardingStatus('STAGES_CREATED')
      }
    } catch {
      // ignore
    }
  }
})

function addToPipeline(envId: string, envName: string) {
  pipeline.value.push({ environmentId: envId, environmentName: envName, type: 'MANUAL' })
}

function removeFromPipeline(index: number) {
  pipeline.value.splice(index, 1)
}

function applySuggestedOrder() {
  const sorted = [...envStore.environments].sort((a, b) => {
    const ai = suggestedOrder.indexOf(a.name.toLowerCase())
    const bi = suggestedOrder.indexOf(b.name.toLowerCase())
    return (ai === -1 ? 99 : ai) - (bi === -1 ? 99 : bi)
  })
  pipeline.value = sorted.map((env) => ({
    environmentId: env.id,
    environmentName: env.name,
    type: 'MANUAL' as StageType,
  }))
}

async function handleSave() {
  if (pipeline.value.length < 2) {
    errorMsg.value = 'Add at least 2 stages to your pipeline'
    return
  }
  const wfId = onboarding.createdWorkflowId
  if (!wfId) {
    errorMsg.value = 'No workflow found. Go back and create a workflow first.'
    return
  }

  // If stages match what is already saved on the backend, advance without duplicating
  if (isUnchangedSaved.value) {
    onboarding.setOnboardingStatus('STAGES_CREATED')
    emit('next')
    return
  }

  saving.value = true
  errorMsg.value = ''
  try {
    // Remove previously saved stages if the user modified the pipeline
    for (const old of savedStageIds.value) {
      await workflowService.deleteStage(wfId, old.id, old.etag)
    }

    for (let i = 0; i < pipeline.value.length; i++) {
      const stage = pipeline.value[i]
      if (stage) {
        await workflowService.addStage(wfId, {
          environmentId: stage.environmentId,
          type: stage.type,
          orderIndex: i,
        })
      }
    }
    onboarding.setOnboardingStatus('STAGES_CREATED')
    emit('next')
  } catch {
    errorMsg.value = 'Failed to save pipeline stages. Please try again.'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="step-stages">
    <div class="eb">Step 4 of 7</div>
    <h1 class="h1">Design your promotion pipeline stages</h1>
    <p class="lead">
      Define the order features travel through environments.
      This controls how features get promoted from development to production.
    </p>

    <div class="stages-header">
      <div>
        <div class="stages-header__title">Add stages to pipeline</div>
        <div class="stages-header__sub">Click an environment to add it as a stage</div>
      </div>
      <button
        v-if="pipeline.length === 0 && envStore.environments.length >= 2"
        type="button"
        class="btn btn-s btn-sm"
        @click="applySuggestedOrder"
      >
        <Sparkles :size="16" />
        Use suggested order
      </button>
    </div>

    <div class="env-chips">
      <button
        v-for="env in availableEnvs"
        :key="env.id"
        type="button"
        class="chip"
        @click="addToPipeline(env.id, env.name)"
      >
        <Plus :size="14" :stroke-width="2.5" />
        <span class="mono">{{ env.name }}</span>
      </button>
      <span v-if="availableEnvs.length === 0" class="all-added">
        <Check :size="16" />
        All environments added
      </span>
    </div>

    <div class="lab lab-upper">Live pipeline</div>
    <div class="cbg">
      <div v-if="pipeline.length === 0" class="pipeline-empty">
        Click environments above to build your pipeline
      </div>
      <PipelineVisualization
        v-else
        :stages="(pipeline as any)"
        mode="BUILDER"
        @delete="removeFromPipeline(pipeline.findIndex(s => s.environmentId === $event.environmentId))"
        @reorder="pipeline = ($event as any)"
        @edit="openEditType"
      />
    </div>
    <p v-if="pipeline.length > 0" class="pipeline-hint">
      Drag a stage to reorder. Use the pencil to cycle its promotion strategy: manual, automatic or scheduled.
    </p>

    <div v-if="errorMsg" class="err-msg">
      <AlertCircle :size="16" />
      {{ errorMsg }}
    </div>

    <div class="brow">
      <button
        type="button"
        class="btn btn-p"
        :disabled="saving || pipeline.length < 2"
        @click="handleSave"
      >
        <Loader2 v-if="saving" :size="18" class="spin" />
        <template v-else>
          {{ isUnchangedSaved ? 'Continue' : 'Save Pipeline Stages & Continue' }}
          <ArrowRight :size="18" />
        </template>
      </button>
    </div>
    <p v-if="pipeline.length < 2" class="hint">Add at least 2 stages to continue</p>
  </section>
</template>

<style scoped>
.eb {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 13px;
  font-weight: 500;
  color: var(--ontx);
  margin-bottom: 12px;
}

.h1 {
  margin: 0 0 12px;
  font-size: 40px;
  line-height: 1.1;
  font-weight: 600;
  letter-spacing: -0.03em;
  color: var(--tx);
}

.lead {
  margin: 0 0 32px;
  font-size: 17px;
  line-height: 1.6;
  color: var(--tx2);
  max-width: 60ch;
}

.stages-header {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.stages-header__title {
  font-weight: 600;
  color: var(--tx);
}

.stages-header__sub {
  font-size: 14px;
  color: var(--tx2);
}

.env-chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  align-items: center;
  margin-bottom: 24px;
  min-height: 34px;
}

.chip {
  font: inherit;
  font-size: 13px;
  height: 34px;
  padding: 0 14px;
  border-radius: 17px;
  border: 1px solid var(--bd2);
  background: var(--surf);
  color: var(--tx2);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.chip:hover {
  border-color: var(--pri);
  color: var(--pritx);
}

.mono {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.all-added {
  font-size: 14px;
  color: var(--ontx);
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.lab {
  font-size: 13px;
  font-weight: 500;
  color: var(--tx2);
  margin: 0 0 8px;
  display: block;
}

.lab-upper {
  letter-spacing: 0.04em;
  text-transform: uppercase;
  font-size: 12px;
}

.cbg {
  background-color: var(--bg);
  background-image: radial-gradient(var(--bd2) 1px, transparent 1px);
  background-size: 18px 18px;
  border: 1px solid var(--bd);
  border-radius: 16px;
  padding: 24px 20px;
}

.pipeline-empty {
  border: 1.5px dashed var(--bd2);
  border-radius: 12px;
  padding: 40px 16px;
  text-align: center;
  color: var(--tx3);
  background: var(--surf);
  font-size: 14px;
}

.pipeline-hint {
  margin: 12px 0 0;
  font-size: 13px;
  color: var(--tx3);
}

.err-msg {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 16px;
  color: var(--dtx);
  font-size: 14px;
}

.brow {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 12px;
  margin-top: 32px;
}

.hint {
  margin: 10px 0 0;
  text-align: right;
  font-size: 13px;
  color: var(--tx3);
}

.btn {
  font: inherit;
  font-weight: 500;
  font-size: 15px;
  border-radius: 10px;
  padding: 0 20px;
  height: 46px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  border: 1px solid transparent;
}

.btn-sm {
  height: 38px;
  font-size: 14px;
}

.btn-p {
  background: var(--pri);
  color: var(--on-pri);
}

.btn-p:hover:not(:disabled) {
  background: var(--prih);
}

.btn-p:disabled {
  background: var(--bd);
  color: var(--tx3);
  cursor: not-allowed;
}

.btn-s {
  background: var(--surf);
  color: var(--tx);
  border-color: var(--bd2);
}

.btn-s:hover {
  border-color: var(--pri);
  color: var(--pritx);
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.spin {
  animation: spin 1s linear infinite;
}

@media (max-width: 900px) {
  .h1 {
    font-size: 30px;
  }
}
</style>
