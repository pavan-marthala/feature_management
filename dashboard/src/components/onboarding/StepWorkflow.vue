<script setup lang="ts">
import { ref, nextTick, onMounted } from 'vue'
import { useOnboardingStore } from '@/stores/onboardingStore'
import { workflowService } from '@/services/workflowService'
import type { WorkflowBase } from '@/types'
import {
  GitBranch, ArrowRight, Loader2, AlertCircle, Layers, Shield, Check,
} from 'lucide-vue-next'

const emit = defineEmits<{ next: [] }>()
const onboarding = useOnboardingStore()

const name = ref('')
const creating = ref(false)
const loadingExisting = ref(false)
const errorMsg = ref('')
const existingWorkflows = ref<WorkflowBase[]>([])
const existingWorkflow = ref<WorkflowBase | null>(null)

const examples = ['Standard Pipeline', 'Fast Track', 'Hotfix Flow', 'Enterprise Delivery']

onMounted(async () => {
  loadingExisting.value = true
  try {
    const res = await workflowService.getWorkflows(0, 50)
    existingWorkflows.value = res.items || []
    const matched =
      (onboarding.createdWorkflowId
        ? existingWorkflows.value.find((w) => w.id === onboarding.createdWorkflowId)
        : undefined) || existingWorkflows.value[0]
    if (matched?.id) {
      existingWorkflow.value = matched
      name.value = matched.name
      onboarding.setWorkflowId(matched.id)
      onboarding.setOnboardingStatus('WORKFLOW_CREATED')
    }
  } catch {
    // ignore
  } finally {
    loadingExisting.value = false
  }
})

function fillExample(example: string) {
  name.value = example
}

function continueWithExisting() {
  if (!existingWorkflow.value?.id) return
  onboarding.setWorkflowId(existingWorkflow.value.id)
  onboarding.setOnboardingStatus('WORKFLOW_CREATED')
  emit('next')
}

async function handleCreate() {
  const trimmed = name.value.trim()
  if (!trimmed) {
    errorMsg.value = 'Workflow name is required'
    return
  }

  // If a workflow with this name already exists, reuse it instead of duplicating
  const duplicate = existingWorkflows.value.find(
    (w) => w.name.toLowerCase() === trimmed.toLowerCase(),
  )
  if (duplicate?.id) {
    existingWorkflow.value = duplicate
    onboarding.setWorkflowId(duplicate.id)
    onboarding.setOnboardingStatus('WORKFLOW_CREATED')
    emit('next')
    return
  }

  creating.value = true
  errorMsg.value = ''
  try {
    const wfResultId = await workflowService.createWorkflow({
      name: trimmed,
      status: 'DRAFT',
    })

    onboarding.setWorkflowId(wfResultId)
    await nextTick()
    onboarding.setOnboardingStatus('WORKFLOW_CREATED')

    emit('next')
  } catch (err: unknown) {
    const msg = (err && typeof err === 'object' && 'errorMessage' in err)
      ? String((err as Record<string, unknown>).errorMessage)
      : 'Failed to create workflow. Please try again.'
    errorMsg.value = msg
  } finally {
    creating.value = false
  }
}
</script>

<template>
  <section class="step-wf">
    <div class="eb">Step 3 of 7</div>
    <h1 class="h1">Create your workflow</h1>
    <p class="lead">
      A workflow is a reusable deployment strategy that defines how features propagate across environments.
      In the next step, you'll map environments to pipeline stages.
    </p>

    <label class="lab" for="wfn">
      Workflow name <span class="req">*</span>
    </label>
    <input
      id="wfn"
      v-model="name"
      type="text"
      class="big"
      placeholder="e.g., Standard Pipeline"
      :disabled="creating"
    />

    <div class="try-row">
      <span class="try-label">Try:</span>
      <button
        v-for="ex in examples"
        :key="ex"
        type="button"
        class="chip"
        @click="fillExample(ex)"
      >
        {{ ex }}
      </button>
    </div>

    <div class="card wf-preview">
      <div class="wf-preview__head">
        <span class="wf-preview__icon">
          <GitBranch :size="18" />
        </span>
        <div class="wf-preview__meta">
          <div class="wf-preview__title">{{ name || 'Your Workflow' }}</div>
          <div class="wf-preview__sub">The deployment lifecycle container for your platform.</div>
        </div>
      </div>
      <div class="tiles wf-preview__tiles">
        <div class="wf-pill">
          <GitBranch :size="18" class="wf-pill__icon" />
          <span>Propagation stages</span>
        </div>
        <div class="wf-pill">
          <Shield :size="18" class="wf-pill__icon" />
          <span>Promotion rules</span>
        </div>
        <div class="wf-pill">
          <Layers :size="18" class="wf-pill__icon" />
          <span>Environment mapping</span>
        </div>
      </div>
    </div>

    <div v-if="existingWorkflow" class="existing-banner">
      <div class="existing-banner__info">
        <span class="existing-banner__badge">
          <Check :size="14" :stroke-width="2.5" />
          Already created
        </span>
        <span class="existing-banner__name">{{ existingWorkflow.name }}</span>
      </div>
      <button
        type="button"
        class="btn btn-p"
        @click="continueWithExisting"
      >
        Continue
        <ArrowRight :size="18" />
      </button>
    </div>

    <div v-if="errorMsg" class="err-msg">
      <AlertCircle :size="16" />
      {{ errorMsg }}
    </div>

    <div class="brow" v-if="!existingWorkflow || name.trim().toLowerCase() !== existingWorkflow.name.toLowerCase()">
      <button
        type="button"
        class="btn btn-p"
        :disabled="creating || !name.trim()"
        @click="handleCreate"
      >
        <Loader2 v-if="creating" :size="18" class="spin" />
        <template v-else>
          Create Workflow
          <ArrowRight :size="18" />
        </template>
      </button>
    </div>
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

.lab {
  font-size: 13px;
  font-weight: 500;
  color: var(--tx2);
  margin: 0 0 8px;
  display: block;
}

.req {
  color: var(--dtx);
}

.big {
  font: inherit;
  font-size: 30px;
  font-weight: 600;
  letter-spacing: -0.02em;
  height: 64px;
  border: 0;
  border-bottom: 2px solid var(--bd2);
  background: transparent;
  color: var(--tx);
  width: 100%;
  padding: 0;
  border-radius: 0;
}

.big::placeholder {
  color: var(--bd2);
}

.big:focus {
  outline: none;
  border-bottom-color: var(--pri);
}

.try-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 16px;
  align-items: center;
}

.try-label {
  font-size: 13px;
  color: var(--tx3);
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

.card {
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
  padding: 24px;
}

.wf-preview {
  margin-top: 36px;
}

.wf-preview__head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 4px;
}

.wf-preview__icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  background: var(--pri);
  color: var(--on-pri);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.wf-preview__meta {
  min-width: 0;
}

.wf-preview__title {
  font-weight: 600;
  color: var(--tx);
  overflow-wrap: anywhere;
}

.wf-preview__sub {
  font-size: 13px;
  color: var(--tx3);
}

.wf-preview__tiles {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
  gap: 12px;
  margin-top: 20px;
}

.wf-pill {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
  border-radius: 10px;
  background: var(--bg);
  font-size: 14px;
  color: var(--tx);
}

.wf-pill__icon {
  color: var(--pritx);
  flex: none;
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

  .big {
    font-size: 24px;
  }
}

.existing-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 14px 16px;
  margin-top: 16px;
  border-radius: 12px;
  background: var(--onbg);
  border: 1px solid var(--on);
}

.existing-banner__info {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.existing-banner__badge {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ontx);
}

.existing-banner__name {
  font-size: 14px;
  font-weight: 600;
  color: var(--tx);
}
</style>
