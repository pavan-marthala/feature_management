<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useOnboardingStore } from '@/stores/onboardingStore'
import { useWorkspaceStore } from '@/stores/workspaceStore'
import { useEnvironmentStore } from '@/stores/environmentStore'
import type { Workspace } from '@/types'
import { ArrowRight, Loader2, AlertCircle, Flag, Layers, Check } from 'lucide-vue-next'

const emit = defineEmits<{ next: [] }>()
const onboarding = useOnboardingStore()
const workspaceStore = useWorkspaceStore()
const envStore = useEnvironmentStore()

const name = ref('')
const description = ref('')
const creating = ref(false)
const errorMsg = ref('')
const existingWorkspace = ref<Workspace | null>(null)

const examples = ['Checkout Service', 'Payment API', 'Auth Module', 'Notification Engine']

onMounted(async () => {
  try {
    await workspaceStore.fetchWorkspaces(0, 50)
    const matched =
      (onboarding.createdWorkspaceId
        ? workspaceStore.workspaces.find((w) => w.id === onboarding.createdWorkspaceId)
        : undefined) ||
      workspaceStore.selectedWorkspace ||
      workspaceStore.workspaces[0]
    if (matched) {
      existingWorkspace.value = matched
      name.value = matched.name
      description.value = matched.description || ''
      workspaceStore.selectWorkspace(matched)
      onboarding.setWorkspaceId(matched.id)
      onboarding.setOnboardingStatus('WORKSPACE_CREATED')
    }
  } catch {
    // ignore
  }
})

const wsInitials = computed(() => {
  const words = name.value.trim().split(/\s+/).filter(Boolean)
  if (words.length === 0) return 'WS'
  if (words.length === 1) return words[0]!.slice(0, 2).toUpperCase()
  return (words[0]![0]! + words[1]![0]!).toUpperCase()
})

function fillExample(example: string) {
  name.value = example
}

function continueWithExisting() {
  if (!existingWorkspace.value) return
  workspaceStore.selectWorkspace(existingWorkspace.value)
  onboarding.setWorkspaceId(existingWorkspace.value.id)
  onboarding.setOnboardingStatus('WORKSPACE_CREATED')
  emit('next')
}

async function handleCreate() {
  const trimmed = name.value.trim()
  if (!trimmed) {
    errorMsg.value = 'Workspace name is required'
    return
  }

  // If workspace with this name already exists, select and continue instead of duplicating
  const duplicate = workspaceStore.workspaces.find(
    (w) => w.name.toLowerCase() === trimmed.toLowerCase(),
  )
  if (duplicate) {
    existingWorkspace.value = duplicate
    workspaceStore.selectWorkspace(duplicate)
    onboarding.setWorkspaceId(duplicate.id)
    onboarding.setOnboardingStatus('WORKSPACE_CREATED')
    emit('next')
    return
  }

  creating.value = true
  errorMsg.value = ''
  try {
    // 1. Create workspace (store internally fetches workspaces to ensure sync)
    const wsResult = await workspaceStore.createWorkspace({
      name: trimmed,
      description: description.value.trim() || undefined,
    })

    // 2. Set active workspace in the store
    const fullWs = workspaceStore.workspaces.find(w => w.id === wsResult.id)
    if (fullWs) {
      workspaceStore.selectWorkspace(fullWs)
    }

    // 3. Update local explicit onboarding state
    onboarding.setWorkspaceId(wsResult.id)
    onboarding.setOnboardingStatus('WORKSPACE_CREATED')

    // 4. Move to next step
    emit('next')
  } catch (err: unknown) {
    const msg = (err && typeof err === 'object' && 'errorMessage' in err)
      ? String((err as Record<string, unknown>).errorMessage)
      : 'Failed to create workspace. Please try again.'
    errorMsg.value = msg
  } finally {
    creating.value = false
  }
}
</script>

<template>
  <section class="step-ws">
    <div class="eb">Step 5 of 7</div>
    <h1 class="h1">Create your first workspace</h1>
    <p class="lead">
      A workspace groups related features under one project boundary.
      Think of it as an organizational scope for a microservice or product area.
    </p>

    <div class="row2">
      <div class="ws-form">
        <label class="lab" for="wsn">
          Workspace name <span class="req">*</span>
        </label>
        <input
          id="wsn"
          v-model="name"
          type="text"
          class="inp"
          placeholder="e.g., Checkout Service"
          :disabled="creating"
        />

        <div class="ws-chips">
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

        <label class="lab" for="wsd">
          Description <span class="opt">(optional)</span>
        </label>
        <textarea
          id="wsd"
          v-model="description"
          class="inp"
          placeholder="Manages payment and checkout feature flags"
          rows="3"
          :disabled="creating"
        />
      </div>

      <div class="card ws-preview">
        <div class="lab ws-preview__label">Preview</div>
        <div class="ws-preview__head">
          <span class="ws-preview__avatar">{{ wsInitials }}</span>
          <div class="ws-preview__meta">
            <div class="ws-preview__title">{{ name || 'Your Workspace' }}</div>
            <div class="ws-preview__envs">{{ envStore.environments.length }} environments</div>
          </div>
        </div>
        <p class="ws-preview__desc">{{ description || 'Your workspace will contain:' }}</p>
        <div class="ws-preview__badges">
          <span class="badge bon">
            <Flag :size="14" />
            Feature flags
          </span>
          <span class="badge bpri">
            <Layers :size="14" />
            Organized features
          </span>
        </div>
      </div>
    </div>

    <div v-if="existingWorkspace" class="existing-banner">
      <div class="existing-banner__info">
        <span class="existing-banner__badge">
          <Check :size="14" :stroke-width="2.5" />
          Already created
        </span>
        <span class="existing-banner__name">{{ existingWorkspace.name }}</span>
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

    <div class="brow" v-if="!existingWorkspace || name.trim().toLowerCase() !== existingWorkspace.name.toLowerCase()">
      <button
        type="button"
        class="btn btn-p"
        :disabled="creating || !name.trim()"
        @click="handleCreate"
      >
        <Loader2 v-if="creating" :size="18" class="spin" />
        <template v-else>
          Create Workspace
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

.row2 {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
  align-items: flex-start;
}

.ws-form {
  flex: 1 1 360px;
  min-width: 0;
}

.lab {
  font-size: 13px;
  font-weight: 500;
  color: var(--tx2);
  margin: 0 0 8px;
  display: block;
}

.opt {
  color: var(--tx3);
  font-weight: 400;
}

.req {
  color: var(--dtx);
}

.inp {
  font: inherit;
  font-size: 15px;
  height: 46px;
  border-radius: 10px;
  border: 1px solid var(--bd2);
  background: var(--field);
  color: var(--tx);
  padding: 0 14px;
  width: 100%;
}

textarea.inp {
  height: auto;
  padding: 12px 14px;
  resize: vertical;
  min-height: 96px;
}

.inp::placeholder {
  color: var(--tx3);
}

.ws-chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin: 12px 0 24px;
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
  padding: 20px;
}

.ws-preview {
  flex: 0 1 300px;
  min-width: 260px;
  width: 100%;
}

.ws-preview__label {
  margin-bottom: 14px;
}

.ws-preview__head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.ws-preview__avatar {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: var(--pri);
  color: var(--on-pri);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  font-size: 17px;
  flex: none;
}

.ws-preview__meta {
  min-width: 0;
}

.ws-preview__title {
  font-weight: 600;
  color: var(--tx);
  overflow-wrap: anywhere;
}

.ws-preview__envs {
  font-size: 13px;
  color: var(--tx3);
}

.ws-preview__desc {
  margin: 0 0 16px;
  font-size: 14px;
  color: var(--tx2);
  overflow-wrap: anywhere;
}

.ws-preview__badges {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 24px;
  padding: 0 10px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.bon {
  background: var(--onbg);
  color: var(--ontx);
}

.bpri {
  background: var(--pribg);
  color: var(--pritx);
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
