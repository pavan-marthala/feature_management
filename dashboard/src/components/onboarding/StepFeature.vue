<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useOnboardingStore } from '@/stores/onboardingStore'
import { useEnvironmentStore } from '@/stores/environmentStore'
import { useWorkspaceStore } from '@/stores/workspaceStore'
import { useFeatureStore } from '@/stores/featureStore'
import { workflowService } from '@/services/workflowService'
import { featureService } from '@/services/featureService'
import {
  ArrowRight, Loader2, AlertCircle, Layers, Plus, X, ToggleLeft, Shield, Globe, Clock, Check,
} from 'lucide-vue-next'
import type { Feature, FeatureConfiguration, FeatureStrategyType, FeatureCreateRequest } from '@/types'

const emit = defineEmits<{ next: [] }>()
const onboarding = useOnboardingStore()
const envStore = useEnvironmentStore()
const workspaceStore = useWorkspaceStore()
const featureStore = useFeatureStore()

const existingFeature = ref<Feature | null>(null)

const name = ref('')
const description = ref('')
const enabled = ref(true)
const creating = ref(false)
const errorMsg = ref('')
const firstEnvName = ref('first stage')
const firstEnvId = ref('')

const owners = ref<string[]>([])
const newOwner = ref('')

const strategy = ref<FeatureStrategyType>('BooleanFeatureStrategy')
const booleanValue = ref(false)

const jwtClaimType = ref<'scopes' | 'roles' | 'custom'>('scopes')
const jwtScopes = ref<string[]>([''])
const jwtRoles = ref<string[]>([''])
const jwtCustomClaims = ref<{ name: string; value: string }[]>([{ name: '', value: '' }])

const httpType = ref<'header' | 'requestBody' | 'query'>('header')
const httpName = ref('')
const httpValue = ref('')
const httpPath = ref('')

const cronExpression = ref('')

const strategyOptions: { value: FeatureStrategyType; label: string; desc: string; icon: typeof ToggleLeft }[] = [
  { value: 'BooleanFeatureStrategy', label: 'Boolean Toggle', desc: 'Simple on/off toggle.', icon: ToggleLeft },
  { value: 'JWTClaimFeatureStrategy', label: 'JWT Claim', desc: 'Target users based on JWT scopes, roles, or custom claims.', icon: Shield },
  { value: 'HTTPRequestFeatureStrategy', label: 'HTTP Request', desc: 'Match incoming HTTP headers, body paths, or query parameters.', icon: Globe },
  { value: 'ScheduleFeatureStrategy', label: 'Schedule', desc: 'Activate automatically on a recurring cron schedule.', icon: Clock },
]

const activeStrategyOption = computed(
  () => strategyOptions.find((s) => s.value === strategy.value) || strategyOptions[0]!,
)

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
        const firstStage = sorted[0]
        if (firstStage) {
          firstEnvId.value = firstStage.environmentId
          firstEnvName.value = firstStage.environmentName || envStore.environments.find(e => e.id === firstStage.environmentId)?.name || 'first stage'
        }
      }
    } catch {
      // fallback
    }
  }

  // Restore existing feature if already created
  const wsId = onboarding.createdWorkspaceId || workspaceStore.activeWorkspaceId
  if (onboarding.createdFeatureId) {
    try {
      const { feature: feat } = await featureService.getFeature(onboarding.createdFeatureId, 'ID')
      if (feat) {
        existingFeature.value = feat
        name.value = feat.name
        description.value = feat.description || ''
        enabled.value = feat.enabled
        onboarding.setFeatureId(feat.id)
        onboarding.setOnboardingStatus('FEATURE_CREATED')
      }
    } catch {
      // ignore
    }
  } else if (wsId && firstEnvId.value) {
    try {
      await featureStore.fetchWorkspaceFeatures(wsId, firstEnvId.value, 0, 10)
      const feat = featureStore.features[0]
      if (feat) {
        existingFeature.value = feat
        name.value = feat.name
        description.value = feat.description || ''
        enabled.value = feat.enabled
        onboarding.setFeatureId(feat.id)
        onboarding.setOnboardingStatus('FEATURE_CREATED')
      }
    } catch {
      // ignore
    }
  }
})

function continueWithExistingFeature() {
  if (!existingFeature.value) return
  onboarding.setFeatureId(existingFeature.value.id)
  onboarding.setOnboardingStatus('FEATURE_CREATED')
  emit('next')
}

const stageLabel = computed(() => firstEnvName.value)

function addOwner() {
  if (newOwner.value.trim() && !owners.value.includes(newOwner.value.trim())) {
    owners.value.push(newOwner.value.trim())
    newOwner.value = ''
  }
}
function removeOwner(idx: number) { owners.value.splice(idx, 1) }

function addJwtScope() { jwtScopes.value.push('') }
function removeJwtScope(idx: number) { jwtScopes.value.splice(idx, 1) }
function addJwtRole() { jwtRoles.value.push('') }
function removeJwtRole(idx: number) { jwtRoles.value.splice(idx, 1) }
function addJwtCustom() { jwtCustomClaims.value.push({ name: '', value: '' }) }
function removeJwtCustom(idx: number) { jwtCustomClaims.value.splice(idx, 1) }

function buildConfiguration(): FeatureConfiguration {
  switch (strategy.value) {
    case 'BooleanFeatureStrategy':
      return { strategy: 'BooleanFeatureStrategy', value: booleanValue.value }
    case 'JWTClaimFeatureStrategy': {
      let claims: any[]
      if (jwtClaimType.value === 'scopes') {
        claims = [{ scopes: jwtScopes.value.filter(s => s.trim()) }]
      } else if (jwtClaimType.value === 'roles') {
        claims = [{ roles: jwtRoles.value.filter(r => r.trim()) }]
      } else {
        claims = [jwtCustomClaims.value.filter(c => c.name.trim())]
      }
      return { strategy: 'JWTClaimFeatureStrategy', claims }
    }
    case 'HTTPRequestFeatureStrategy': {
      const config: any = { strategy: 'HTTPRequestFeatureStrategy' }
      if (httpType.value === 'header') {
        config.header = { name: httpName.value, value: httpValue.value }
      } else if (httpType.value === 'requestBody') {
        config.requestBody = { path: httpPath.value, value: httpValue.value }
      } else {
        config.query = { name: httpName.value, value: httpValue.value }
      }
      return config
    }
    case 'ScheduleFeatureStrategy':
      return { strategy: 'ScheduleFeatureStrategy', cron: cronExpression.value }
  }
}

async function handleCreate() {
  if (!name.value.trim()) {
    errorMsg.value = 'Feature name is required'
    return
  }
  if (!firstEnvId.value) {
    errorMsg.value = 'Could not determine target environment'
    return
  }
  if (!onboarding.createdWorkspaceId) {
    errorMsg.value = 'No workspace selected'
    return
  }
  if (!onboarding.createdWorkflowId) {
    errorMsg.value = 'No workflow selected'
    return
  }

  creating.value = true
  errorMsg.value = ''
  try {
    const config = buildConfiguration()
    const payload: FeatureCreateRequest = {
      name: name.value.trim(),
      description: description.value.trim() || undefined,
      environmentId: firstEnvId.value,
      workspaceId: onboarding.createdWorkspaceId,
      workflowId: onboarding.createdWorkflowId,
      configuration: config,
      owners: owners.value.length ? owners.value : undefined,
      enabled: enabled.value,
    }
    const result = await featureService.createFeature(payload)
    onboarding.setFeatureId(result.id)
    emit('next')
  } catch {
    errorMsg.value = 'Failed to create feature. Please try again.'
  } finally {
    creating.value = false
  }
}
</script>

<template>
  <section class="step-feat">
    <div class="eb">Step 6 of 7</div>
    <h1 class="h1">Create your first feature flag</h1>
    <p class="lead">
      This feature will be created in your first environment (<strong class="mono lead-env">{{ stageLabel }}</strong>).
      You'll promote it through your pipeline next.
    </p>

    <div class="ctx-pill">
      <Layers :size="18" />
      <span>Creating in <strong class="mono ctx-pill__env">{{ stageLabel }}</strong> (Stage 1)</span>
    </div>

    <div class="row2">
      <div class="feat-form">
        <div>
          <label class="lab" for="fn">Feature name <span class="req">*</span></label>
          <input
            id="fn"
            v-model="name"
            type="text"
            class="inp"
            placeholder="e.g., DarkMode"
            :disabled="creating"
          />
        </div>

        <div>
          <label class="lab" for="fd">Description <span class="opt">(optional)</span></label>
          <input
            id="fd"
            v-model="description"
            type="text"
            class="inp"
            placeholder="Enable dark mode for beta users"
            :disabled="creating"
          />
        </div>

        <div>
          <span class="lab">Strategy type <span class="req">*</span></span>
          <div class="chips-row" role="group" aria-label="Strategy type">
            <button
              v-for="opt in strategyOptions"
              :key="opt.value"
              type="button"
              class="chip"
              :class="{ sel: strategy === opt.value }"
              :aria-pressed="strategy === opt.value"
              @click="strategy = opt.value"
            >
              <component :is="opt.icon" :size="16" />
              {{ opt.label }}
            </button>
          </div>
          <p class="strat-desc">{{ activeStrategyOption.desc }}</p>
        </div>

        <!-- Strategy Fields -->
        <div class="sfx">
          <!-- Boolean Strategy -->
          <div v-if="strategy === 'BooleanFeatureStrategy'" class="sfx-row">
            <div>
              <div class="sfx-t">Default value</div>
              <div class="sfx-s">Returned when no rule matches</div>
            </div>
            <div class="sfx-r">
              <span class="sfx-v">{{ booleanValue ? 'True' : 'False' }}</span>
              <button
                type="button"
                role="switch"
                :aria-checked="booleanValue"
                aria-label="Default value"
                class="sfx-sw"
                :class="{ on: booleanValue }"
                @click="booleanValue = !booleanValue"
              >
                <span />
              </button>
            </div>
          </div>

          <!-- JWT Claim Strategy -->
          <template v-else-if="strategy === 'JWTClaimFeatureStrategy'">
            <div>
              <span class="sfx-l">Claim type</span>
              <div class="sfx-opts" role="group" aria-label="Claim type">
                <button
                  type="button"
                  class="sfx-opt"
                  :class="{ sel: jwtClaimType === 'scopes' }"
                  :aria-pressed="jwtClaimType === 'scopes'"
                  @click="jwtClaimType = 'scopes'"
                >
                  Scopes
                </button>
                <button
                  type="button"
                  class="sfx-opt"
                  :class="{ sel: jwtClaimType === 'roles' }"
                  :aria-pressed="jwtClaimType === 'roles'"
                  @click="jwtClaimType = 'roles'"
                >
                  Roles
                </button>
                <button
                  type="button"
                  class="sfx-opt"
                  :class="{ sel: jwtClaimType === 'custom' }"
                  :aria-pressed="jwtClaimType === 'custom'"
                  @click="jwtClaimType = 'custom'"
                >
                  Custom Claims
                </button>
              </div>
            </div>

            <div class="sfx-panel">
              <span class="sfx-l">
                {{ jwtClaimType === 'roles' ? 'Roles' : jwtClaimType === 'custom' ? 'Custom claims' : 'Scopes' }}
              </span>

              <template v-if="jwtClaimType === 'scopes'">
                <div v-for="(_, idx) in jwtScopes" :key="idx" class="sfx-line">
                  <input
                    v-model="jwtScopes[idx]"
                    class="sfx-in sfx-mono"
                    :aria-label="`Scope ${idx + 1}`"
                    placeholder="e.g., read:features"
                  />
                  <button
                    v-if="jwtScopes.length > 1"
                    type="button"
                    class="sfx-x"
                    :aria-label="`Remove Scope ${idx + 1}`"
                    @click="removeJwtScope(idx)"
                  >
                    <X :size="16" />
                  </button>
                </div>
                <button type="button" class="sfx-add" @click="addJwtScope">
                  <Plus :size="16" /> Add Scope
                </button>
              </template>

              <template v-else-if="jwtClaimType === 'roles'">
                <div v-for="(_, idx) in jwtRoles" :key="idx" class="sfx-line">
                  <input
                    v-model="jwtRoles[idx]"
                    class="sfx-in sfx-mono"
                    :aria-label="`Role ${idx + 1}`"
                    placeholder="e.g., admin"
                  />
                  <button
                    v-if="jwtRoles.length > 1"
                    type="button"
                    class="sfx-x"
                    :aria-label="`Remove Role ${idx + 1}`"
                    @click="removeJwtRole(idx)"
                  >
                    <X :size="16" />
                  </button>
                </div>
                <button type="button" class="sfx-add" @click="addJwtRole">
                  <Plus :size="16" /> Add Role
                </button>
              </template>

              <template v-else>
                <div v-for="(claim, idx) in jwtCustomClaims" :key="idx" class="sfx-line two">
                  <input
                    v-model="claim.name"
                    class="sfx-in sfx-mono"
                    aria-label="Claim name"
                    placeholder="Claim name"
                  />
                  <input
                    v-model="claim.value"
                    class="sfx-in sfx-mono"
                    aria-label="Claim value"
                    placeholder="Claim value"
                  />
                  <button
                    v-if="jwtCustomClaims.length > 1"
                    type="button"
                    class="sfx-x"
                    aria-label="Remove claim"
                    @click="removeJwtCustom(idx)"
                  >
                    <X :size="16" />
                  </button>
                </div>
                <button type="button" class="sfx-add" @click="addJwtCustom">
                  <Plus :size="16" /> Add Claim
                </button>
              </template>
            </div>
          </template>

          <!-- HTTP Request Strategy -->
          <template v-else-if="strategy === 'HTTPRequestFeatureStrategy'">
            <div>
              <span class="sfx-l">Match type</span>
              <div class="sfx-opts" role="group" aria-label="Match type">
                <button
                  type="button"
                  class="sfx-opt"
                  :class="{ sel: httpType === 'header' }"
                  :aria-pressed="httpType === 'header'"
                  @click="httpType = 'header'"
                >
                  HTTP Header
                </button>
                <button
                  type="button"
                  class="sfx-opt"
                  :class="{ sel: httpType === 'requestBody' }"
                  :aria-pressed="httpType === 'requestBody'"
                  @click="httpType = 'requestBody'"
                >
                  Request Body
                </button>
                <button
                  type="button"
                  class="sfx-opt"
                  :class="{ sel: httpType === 'query' }"
                  :aria-pressed="httpType === 'query'"
                  @click="httpType = 'query'"
                >
                  Query Parameter
                </button>
              </div>
            </div>

            <div v-if="httpType !== 'requestBody'">
              <label class="sfx-l" for="sfx-hn">{{ httpType === 'header' ? 'Header' : 'Parameter' }} name *</label>
              <input
                id="sfx-hn"
                v-model="httpName"
                class="sfx-in sfx-mono"
                :placeholder="httpType === 'header' ? 'X-Feature-Flag' : 'feature'"
              />
            </div>

            <div v-else>
              <label class="sfx-l" for="sfx-hp">JSON path *</label>
              <input
                id="sfx-hp"
                v-model="httpPath"
                class="sfx-in sfx-mono"
                placeholder="$.user.role"
              />
            </div>

            <div>
              <label class="sfx-l" for="sfx-hv">Value *</label>
              <input
                id="sfx-hv"
                v-model="httpValue"
                class="sfx-in sfx-mono"
                placeholder="Expected value"
              />
            </div>
          </template>

          <!-- Schedule Strategy -->
          <template v-else-if="strategy === 'ScheduleFeatureStrategy'">
            <div>
              <label class="sfx-l" for="sfx-cr">Cron expression *</label>
              <input
                id="sfx-cr"
                v-model="cronExpression"
                class="sfx-in sfx-mono"
                placeholder="0 0 * * MON-FRI"
                autocomplete="off"
              />
            </div>
          </template>
        </div>

        <!-- Owners -->
        <div>
          <label class="lab" for="fo">Owners</label>
          <form class="owners-form" @submit.prevent="addOwner">
            <input
              id="fo"
              v-model="newOwner"
              class="inp"
              placeholder="Add owner..."
            />
            <button type="submit" class="btn btn-s">
              <Plus :size="16" /> Add
            </button>
          </form>
          <div v-if="owners.length" class="owners-list">
            <span v-for="(owner, idx) in owners" :key="idx" class="chip sel owner-chip">
              <span>{{ owner }}</span>
              <button
                type="button"
                class="ib owner-chip__remove"
                :aria-label="`Remove ${owner}`"
                @click="removeOwner(idx)"
              >
                <X :size="14" />
              </button>
            </span>
          </div>
        </div>
      </div>

      <!-- Flag Preview Card -->
      <div class="card flag-preview">
        <div class="lab flag-preview__label">Flag preview</div>
        <div class="flag-preview__head">
          <div class="flag-preview__meta">
            <div class="mono flag-preview__name">{{ name || 'your-flag' }}</div>
            <div class="flag-preview__desc">{{ description || 'No description' }}</div>
          </div>
          <button
            type="button"
            role="switch"
            :aria-checked="enabled"
            aria-label="Enabled"
            class="sw"
            :class="{ on: enabled }"
            @click="enabled = !enabled"
          >
            <span />
          </button>
        </div>
        <div class="flag-preview__badges">
          <span class="badge" :class="enabled ? 'bon' : 'boff'">{{ enabled ? 'On' : 'Off' }}</span>
          <span class="badge bpri">{{ activeStrategyOption.label }}</span>
          <span class="badge boff mono">{{ stageLabel }}</span>
        </div>
        <div class="flag-preview__hint">
          Use the switch to set Enabled before you create the flag.
        </div>
      </div>
    </div>

    <div v-if="existingFeature" class="existing-banner">
      <div class="existing-banner__info">
        <span class="existing-banner__badge">
          <Check :size="14" :stroke-width="2.5" />
          Already created
        </span>
        <span class="existing-banner__name mono">{{ existingFeature.name }}</span>
      </div>
      <button
        type="button"
        class="btn btn-p"
        @click="continueWithExistingFeature"
      >
        Continue to Finish
        <ArrowRight :size="18" />
      </button>
    </div>

    <div v-if="errorMsg" class="err-msg">
      <AlertCircle :size="16" />
      {{ errorMsg }}
    </div>

    <div class="brow" v-if="!existingFeature || name.trim().toLowerCase() !== existingFeature.name.toLowerCase()">
      <button
        type="button"
        class="btn btn-p"
        :disabled="creating || !name.trim()"
        @click="handleCreate"
      >
        <Loader2 v-if="creating" :size="18" class="spin" />
        <template v-else>
          Create Feature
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
  margin: 0 0 20px;
  font-size: 17px;
  line-height: 1.6;
  color: var(--tx2);
  max-width: 60ch;
}

.lead-env {
  font-size: 15px;
  color: var(--tx);
}

.mono {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.ctx-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 10px;
  background: var(--pribg);
  color: var(--pritx);
  font-size: 14px;
  margin-bottom: 28px;
}

.ctx-pill__env {
  font-size: 13px;
}

.row2 {
  display: flex;
  flex-wrap: wrap;
  gap: 24px;
  align-items: flex-start;
}

.feat-form {
  flex: 1 1 380px;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 24px;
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

.inp::placeholder {
  color: var(--tx3);
}

.chips-row {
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
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.chip:hover {
  border-color: var(--pri);
  color: var(--pritx);
}

.chip.sel {
  background: var(--pribg);
  border-color: var(--pri);
  color: var(--pritx);
}

.strat-desc {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--tx3);
}

/* StrategyFields styles */
.sfx {
  display: flex;
  flex-direction: column;
  gap: 20px;
  font-size: 14px;
  line-height: 1.4;
  color: var(--tx);
}

.sfx-l {
  display: block;
  margin: 0 0 8px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.05em;
  text-transform: uppercase;
  color: var(--tx3);
}

.sfx-in {
  width: 100%;
  height: 44px;
  border-radius: 12px;
  border: 1px solid var(--bd2);
  background: var(--field);
  color: var(--tx);
  font: inherit;
  font-size: 14px;
  padding: 0 14px;
}

.sfx-in::placeholder {
  color: var(--tx3);
}

.sfx-mono {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.sfx-opts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.sfx-opt {
  font: inherit;
  font-size: 13px;
  height: 34px;
  padding: 0 14px;
  border-radius: 17px;
  border: 1px solid var(--bd2);
  background: var(--surf);
  color: var(--tx2);
  cursor: pointer;
}

.sfx-opt:hover {
  border-color: var(--pri);
  color: var(--pritx);
}

.sfx-opt.sel {
  background: var(--pribg);
  border-color: var(--pri);
  color: var(--pritx);
}

.sfx-panel {
  border: 1px solid var(--bd);
  background: var(--bg);
  border-radius: 14px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sfx-panel .sfx-l {
  margin: 0;
}

.sfx-line {
  display: flex;
  gap: 8px;
  align-items: center;
}

.sfx-x {
  flex: none;
  width: 40px;
  height: 44px;
  border-radius: 12px;
  border: 1px solid var(--bd2);
  background: var(--surf);
  color: var(--tx3);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.sfx-x:hover {
  color: var(--dtx);
  border-color: var(--dtx);
}

.sfx-add {
  font: inherit;
  font-weight: 500;
  font-size: 14px;
  height: 42px;
  border-radius: 12px;
  border: 1px solid var(--bd2);
  background: var(--surf);
  color: var(--tx2);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  width: 100%;
}

.sfx-add:hover {
  border-color: var(--pri);
  color: var(--pritx);
}

.sfx-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border: 1px solid var(--bd);
  border-radius: 12px;
  background: var(--surf);
}

.sfx-t {
  font-weight: 500;
}

.sfx-s {
  font-size: 13px;
  color: var(--tx3);
}

.sfx-r {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sfx-v {
  font-size: 14px;
  font-weight: 500;
  color: var(--tx2);
  min-width: 36px;
  text-align: right;
}

.sfx-sw,
.sw {
  position: relative;
  width: 44px;
  height: 26px;
  border-radius: 13px;
  border: 0;
  background: var(--off);
  cursor: pointer;
  padding: 0;
  flex: none;
}

.sfx-sw span,
.sw span {
  position: absolute;
  top: 3px;
  left: 3px;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: var(--on-pri);
  transition: left 0.15s;
}

.sfx-sw.on,
.sw.on {
  background: var(--on);
}

.sfx-sw.on span,
.sw.on span {
  left: 21px;
}

.owners-form {
  display: flex;
  gap: 8px;
}

.owners-list {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-top: 10px;
}

.owner-chip {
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

.owner-chip__remove {
  width: 20px;
  height: 20px;
}

.owner-chip__remove:hover {
  color: var(--dtx);
}

/* Preview Card */
.card {
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
  padding: 20px;
}

.flag-preview {
  flex: 0 1 300px;
  min-width: 260px;
  width: 100%;
}

.flag-preview__label {
  margin-bottom: 14px;
}

.flag-preview__head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 16px;
}

.flag-preview__meta {
  min-width: 0;
}

.flag-preview__name {
  font-size: 16px;
  font-weight: 600;
  color: var(--tx);
  overflow-wrap: anywhere;
}

.flag-preview__desc {
  font-size: 13px;
  color: var(--tx3);
  overflow-wrap: anywhere;
}

.flag-preview__badges {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.flag-preview__hint {
  font-size: 12px;
  color: var(--tx3);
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

.boff {
  background: var(--bd);
  color: var(--tx2);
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

@media (max-width: 480px) {
  .sfx-line.two {
    flex-wrap: wrap;
  }

  .sfx-line.two .sfx-in {
    flex: 1 1 100%;
  }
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
