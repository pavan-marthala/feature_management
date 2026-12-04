<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useOnboardingStore } from '@/stores/onboardingStore'
import { useEnvironmentStore } from '@/stores/environmentStore'
import { useWorkspaceStore } from '@/stores/workspaceStore'
import { workflowService } from '@/services/workflowService'
import { featureService } from '@/services/featureService'
import {
  Layers, FolderKanban, Flag, ArrowRight, Loader2, Check, GitBranch,
} from 'lucide-vue-next'

const router = useRouter()
const onboarding = useOnboardingStore()
const envStore = useEnvironmentStore()
const workspaceStore = useWorkspaceStore()

interface StageInfo { name: string; promoted: boolean }

const stages = ref<StageInfo[]>([])
const promoting = ref(false)
const promoted = ref(false)
const featureName = ref('')
const workspaceName = ref('Your Workspace')
const workflowName = ref('Your Workflow')

onMounted(async () => {
  await envStore.fetchEnvironments(0, 100)
  const wfId = onboarding.createdWorkflowId
  if (wfId) {
    try {
      const wf = await workflowService.getWorkflow(wfId)
      if (wf?.stages?.length) {
        const sorted = [...wf.stages].sort((a, b) => a.orderIndex - b.orderIndex)
        stages.value = sorted.map((s, i) => ({
          name: s.environmentName || envStore.environments.find(e => e.id === s.environmentId)?.name || `Stage ${i + 1}`,
          promoted: i === 0, // first stage already has the feature
        }))
      }
      workflowName.value = wf?.name || 'Your Workflow'
    } catch { /* ignore */ }
  }
  // Get feature name
  const fId = onboarding.createdFeatureId
  if (fId) {
    try {
      const { feature } = await featureService.getFeature(fId, 'ID')
      featureName.value = feature.name
    } catch { featureName.value = 'Your Feature' }
  }
})

async function handlePromote() {
  const fId = onboarding.createdFeatureId
  if (!fId) return
  promoting.value = true
  try {
    await featureService.propagateFeature(fId)
    promoted.value = true
    if (stages.value.length >= 2 && stages.value[1]) {
      stages.value[1].promoted = true
    }
  } catch { /* ignore */ }
  finally { promoting.value = false }
}

async function goToDashboard() {
  onboarding.completeOnboarding()

  // Ensure workspaces are loaded so we can auto-select the new one
  await workspaceStore.initActiveWorkspace()

  const wsId = onboarding.createdWorkspaceId
  if (wsId) {
    const ws = workspaceStore.workspaces.find(w => w.id === wsId)
    if (ws) {
      workspaceStore.switchWorkspace(ws)
    }
  }

  router.push('/features')
}
</script>

<template>
  <section class="step-done">
    <span class="done-badge">
      <Check :size="28" :stroke-width="2.25" />
    </span>
    <h1 class="h1">You're all set!</h1>
    <p class="lead">Your workspace is ready. Here's what you've built:</p>

    <div class="tiles summary-tiles">
      <div class="card summary-card">
        <div class="summary-card__head summary-card__head--pri">
          <Layers :size="18" />
          <span>Environments</span>
        </div>
        <div class="summary-card__val">{{ onboarding.createdEnvironmentIds.length }} created</div>
      </div>

      <div class="card summary-card">
        <div class="summary-card__head summary-card__head--pri">
          <GitBranch :size="18" />
          <span>Workflow</span>
        </div>
        <div class="summary-card__val">{{ workflowName }}</div>
      </div>

      <div class="card summary-card">
        <div class="summary-card__head summary-card__head--pri">
          <FolderKanban :size="18" />
          <span>Workspace</span>
        </div>
        <div class="summary-card__val">{{ workspaceName }}</div>
      </div>

      <div class="card summary-card">
        <div class="summary-card__head summary-card__head--on">
          <Flag :size="18" />
          <span>Feature</span>
        </div>
        <div class="summary-card__val">{{ featureName || 'Feature' }}</div>
        <div class="summary-card__sub">Created in {{ stages[0]?.name || 'dev' }}</div>
      </div>
    </div>

    <div v-if="stages.length >= 2" class="card promo-card">
      <div class="promo-card__head">
        <div>
          <h2 class="promo-card__title">Ready to promote your feature?</h2>
          <p class="promo-card__sub">Move it one stage at a time through your pipeline.</p>
        </div>
        <div>
          <button
            v-if="!promoted"
            type="button"
            class="btn btn-s"
            :disabled="promoting"
            @click="handlePromote"
          >
            <Loader2 v-if="promoting" :size="16" class="spin" />
            <template v-else>
              Promote to {{ stages[1]?.name || 'next stage' }}
              <ArrowRight :size="16" />
            </template>
          </button>
          <span v-else class="badge bon promo-done-badge">
            <Check :size="16" />
            Successfully promoted to {{ stages[1]?.name }}!
          </span>
        </div>
      </div>

      <!-- Metro-line mini pipeline -->
      <div class="plx-scroll">
        <div class="plx-row">
          <template v-for="(stage, idx) in stages" :key="idx">
            <div class="plx-st">
              <span
                class="plx-dot"
                :class="{
                  'plx-dot--done': stage.promoted,
                  'plx-dot--todo': !stage.promoted,
                }"
              >
                <Check v-if="stage.promoted" :size="13" :stroke-width="3" />
                <span v-else>{{ idx + 1 }}</span>
              </span>
              <div class="plx-info">
                <span class="plx-name">{{ stage.name }}</span>
                <span class="plx-sub">{{ stage.promoted ? 'Live' : 'Not yet' }}</span>
              </div>
            </div>
            <div
              v-if="idx < stages.length - 1"
              class="plx-seg"
              :class="{ dn: stages[idx + 1]?.promoted }"
            />
          </template>
        </div>
      </div>
    </div>

    <div class="done-cta">
      <button type="button" class="btn btn-p done-btn" @click="goToDashboard">
        Go to Dashboard
        <ArrowRight :size="18" />
      </button>
    </div>
  </section>
</template>

<style scoped>
.done-badge {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  background: var(--onbg);
  color: var(--ontx);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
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
  margin: 0 0 28px;
  font-size: 17px;
  line-height: 1.6;
  color: var(--tx2);
  max-width: 60ch;
}

.tiles {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 12px;
}

.summary-tiles {
  margin-bottom: 32px;
}

.card {
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
  padding: 24px;
}

.summary-card {
  padding: 18px;
}

.summary-card__head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 500;
}

.summary-card__head--pri {
  color: var(--pritx);
}

.summary-card__head--on {
  color: var(--ontx);
}

.summary-card__val {
  font-weight: 600;
  color: var(--tx);
  overflow-wrap: anywhere;
}

.summary-card__sub {
  font-size: 13px;
  color: var(--tx3);
  margin-top: 2px;
}

.promo-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.promo-card__title {
  margin: 0 0 2px;
  font-size: 20px;
  font-weight: 600;
  color: var(--tx);
}

.promo-card__sub {
  margin: 0;
  font-size: 14px;
  color: var(--tx2);
}

.promo-done-badge {
  height: 34px;
  padding: 0 14px;
  font-size: 14px;
}

.badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border-radius: 12px;
  font-weight: 500;
}

.bon {
  background: var(--onbg);
  color: var(--ontx);
}

/* Metro-line mini pipeline */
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

.plx-st {
  flex: none;
  width: 104px;
  display: flex;
  flex-direction: column;
  align-items: center;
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
  transition: all 0.25s;
}

.plx-dot--done {
  background: var(--on);
  border-color: var(--on);
  color: var(--on-pri);
}

.plx-dot--todo {
  background: var(--surf);
  border-color: var(--bd2);
  color: var(--tx3);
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

.plx-seg {
  flex: 1;
  min-width: 84px;
  margin-top: 10px;
  height: 4px;
  border-radius: 2px;
  background: var(--bd);
  transition: background 0.25s;
}

.plx-seg.dn {
  background: var(--on);
}

.done-cta {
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

.done-btn {
  height: 54px;
  padding: 0 30px;
  font-size: 16px;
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
