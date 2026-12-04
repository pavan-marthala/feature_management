<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useOnboardingStore } from '@/stores/onboardingStore'
import { useEnvironmentStore } from '@/stores/environmentStore'
import { environmentService } from '@/services/environmentService'
import { Plus, Check, X, Loader2, AlertCircle, ArrowRight } from 'lucide-vue-next'

const emit = defineEmits<{ next: [] }>()
const onboarding = useOnboardingStore()
const envStore = useEnvironmentStore()

interface PresetEnv {
  name: string
  description: string
  color: string
  creating: boolean
  created: boolean
  id: string | null
}

const presets = ref<PresetEnv[]>([
  { name: 'dev', description: 'Development', color: 'var(--tx3)', creating: false, created: false, id: null },
  { name: 'staging', description: 'Staging', color: 'var(--pri)', creating: false, created: false, id: null },
  { name: 'prod', description: 'Production', color: 'var(--tx)', creating: false, created: false, id: null },
])

const customName = ref('')
const customCreating = ref(false)
const errorMsg = ref('')

const createdEnvs = ref<Array<{ id: string; name: string }>>([])

onMounted(async () => {
  // Restore any already-created environments
  await envStore.fetchEnvironments(0, 100)
  for (const env of envStore.environments) {
    createdEnvs.value.push({ id: env.id, name: env.name })
    // Mark presets as created
    const preset = presets.value.find((p) => p.name === env.name)
    if (preset) {
      preset.created = true
      preset.id = env.id
    }
    if (!onboarding.createdEnvironmentIds.includes(env.id)) {
      onboarding.addEnvironmentId(env.id)
    }
  }
})

async function createPreset(preset: PresetEnv) {
  if (preset.created || preset.creating) return
  preset.creating = true
  errorMsg.value = ''
  try {
    const result = await environmentService.createEnvironment({ name: preset.name, description: preset.description })
    preset.created = true
    preset.id = result.id
    createdEnvs.value.push({ id: result.id, name: preset.name })
    onboarding.addEnvironmentId(result.id)
  } catch {
    errorMsg.value = `Failed to create "${preset.name}"`
  } finally {
    preset.creating = false
  }
}

async function createCustom() {
  const name = customName.value.trim().toLowerCase()
  if (!name) return
  if (createdEnvs.value.some((e) => e.name === name)) {
    errorMsg.value = `"${name}" already exists`
    return
  }
  customCreating.value = true
  errorMsg.value = ''
  try {
    const result = await environmentService.createEnvironment({ name })
    createdEnvs.value.push({ id: result.id, name })
    onboarding.addEnvironmentId(result.id)
    customName.value = ''
  } catch {
    errorMsg.value = `Failed to create "${name}"`
  } finally {
    customCreating.value = false
  }
}

async function removeEnv(env: { id: string; name: string }) {
  try {
    const fetched = await environmentService.getEnvironment(env.id)
    await environmentService.deleteEnvironment(env.id, Number(fetched.etag))
    createdEnvs.value = createdEnvs.value.filter((e) => e.id !== env.id)
    onboarding.removeEnvironmentId(env.id)
    const preset = presets.value.find((p) => p.name === env.name)
    if (preset) {
      preset.created = false
      preset.id = null
    }
  } catch {
    errorMsg.value = `Failed to remove "${env.name}"`
  }
}

function canProceed() {
  return createdEnvs.value.length >= 2
}

function handleNext() {
  if (!canProceed()) {
    errorMsg.value = 'Create at least 2 environments to continue'
    return
  }
  emit('next')
}

function dotColor(name: string) {
  if (name === 'dev') return 'var(--tx3)'
  if (name === 'staging') return 'var(--pri)'
  if (name === 'prod') return 'var(--tx)'
  return 'var(--on)'
}
</script>

<template>
  <section class="step-env">
    <div class="eb">Step 2 of 7</div>
    <h1 class="h1">Set up your environments</h1>
    <p class="lead">
      Environments are deployment targets like dev, staging, and production.
      They're shared across all workspaces.
    </p>

    <span class="lab">Quick create</span>
    <div class="tiles">
      <button
        v-for="preset in presets"
        :key="preset.name"
        type="button"
        class="tile"
        :class="{ sel: preset.created }"
        :aria-pressed="preset.created"
        :disabled="preset.created || preset.creating"
        @click="createPreset(preset)"
      >
        <span class="tile__top">
          <span class="dot" :style="{ background: preset.color }" />
          <span class="mono tile__name">{{ preset.name }}</span>
          <Loader2 v-if="preset.creating" :size="16" class="spin tile__icon-muted" />
          <Check v-else-if="preset.created" :size="18" :stroke-width="2.5" class="tile__icon-on" />
          <Plus v-else :size="18" class="tile__icon-muted" />
        </span>
        <span class="tile__desc">{{ preset.description }}</span>
      </button>
    </div>

    <label class="lab" for="envc">Or add a custom environment</label>
    <form class="custom-form" @submit.prevent="createCustom">
      <input
        id="envc"
        v-model="customName"
        type="text"
        class="inp"
        placeholder="e.g., qa, canary, preview"
        :disabled="customCreating"
      />
      <button
        type="submit"
        class="btn btn-s"
        :disabled="customCreating || !customName.trim()"
      >
        <Loader2 v-if="customCreating" :size="16" class="spin" />
        <Plus v-else :size="16" />
        Add
      </button>
    </form>

    <div class="card env-list-card">
      <div class="env-list-header">
        <span class="env-list-title">Created environments</span>
        <span class="badge bpri">{{ createdEnvs.length }}</span>
      </div>
      <div v-if="createdEnvs.length === 0" class="env-list-empty">
        No environments yet
      </div>
      <div v-else class="env-chips">
        <span v-for="env in createdEnvs" :key="env.id" class="chip sel env-chip">
          <span class="dot-sm" :style="{ background: dotColor(env.name) }" />
          <span class="mono">{{ env.name }}</span>
          <button
            type="button"
            class="ib env-chip__remove"
            :aria-label="`Remove ${env.name}`"
            title="Remove"
            @click="removeEnv(env)"
          >
            <X :size="14" />
          </button>
        </span>
      </div>
    </div>

    <div v-if="errorMsg" class="err-msg">
      <AlertCircle :size="16" />
      {{ errorMsg }}
    </div>

    <div class="brow">
      <button
        type="button"
        class="btn btn-p"
        :disabled="!canProceed()"
        @click="handleNext"
      >
        Continue to workflow
        <ArrowRight :size="18" />
      </button>
    </div>
    <p v-if="!canProceed()" class="hint">
      Create at least 2 environments to continue
    </p>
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

.mono {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.tiles {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 12px;
  margin-bottom: 28px;
}

.tile {
  font: inherit;
  text-align: left;
  background: var(--surf);
  border: 1px solid var(--bd2);
  border-radius: 14px;
  padding: 16px;
  cursor: pointer;
  color: var(--tx);
  display: flex;
  flex-direction: column;
  gap: 6px;
  transition: border-color var(--transition-fast), background var(--transition-fast);
}

.tile:hover:not(:disabled) {
  border-color: var(--pri);
}

.tile.sel {
  border-color: var(--pri);
  background: var(--pribg);
  box-shadow: 0 0 0 1px var(--pri);
  cursor: default;
}

.tile__top {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tile__name {
  font-size: 16px;
  flex: 1;
}

.tile__desc {
  font-size: 13px;
  color: var(--tx2);
}

.tile__icon-on {
  color: var(--ontx);
}

.tile__icon-muted {
  color: var(--tx3);
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex: none;
}

.dot-sm {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex: none;
}

.custom-form {
  display: flex;
  gap: 8px;
  max-width: 520px;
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

.inp::placeholder {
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
  flex: none;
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

.btn-s:hover:not(:disabled) {
  border-color: var(--pri);
  color: var(--pritx);
}

.btn-s:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.card {
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
}

.env-list-card {
  margin-top: 28px;
  padding: 16px 20px;
}

.env-list-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.env-list-title {
  font-weight: 600;
  font-size: 14px;
  color: var(--tx);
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

.bpri {
  background: var(--pribg);
  color: var(--pritx);
}

.env-list-empty {
  font-size: 14px;
  color: var(--tx3);
}

.env-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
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
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.chip.sel {
  background: var(--pribg);
  border-color: var(--pri);
  color: var(--pritx);
}

.env-chip {
  cursor: default;
}

.ib {
  border: 0;
  background: transparent;
  color: var(--pritx);
  border-radius: 8px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex: none;
}

.env-chip__remove {
  width: 20px;
  height: 20px;
}

.env-chip__remove:hover {
  color: var(--dtx);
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
