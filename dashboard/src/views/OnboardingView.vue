<script setup lang="ts">
import { computed, onMounted } from "vue";
import { useOnboardingStore } from "@/stores/onboardingStore";
import OnboardingStepper from "@/components/onboarding/OnboardingStepper.vue";
import ThemeSelector from "@/components/ui/ThemeSelector.vue";
import StepWelcome from "@/components/onboarding/StepWelcome.vue";
import StepEnvironments from "@/components/onboarding/StepEnvironments.vue";
import StepWorkspace from "@/components/onboarding/StepWorkspace.vue";
import StepWorkflow from "@/components/onboarding/StepWorkflow.vue";
import StepStages from "@/components/onboarding/StepStages.vue";
import StepFeature from "@/components/onboarding/StepFeature.vue";
import StepComplete from "@/components/onboarding/StepComplete.vue";
import { Zap, ArrowLeft } from "lucide-vue-next";

const onboarding = useOnboardingStore();
const step = computed(() => onboarding.currentStep);
const stepIndex = computed(() => onboarding.currentStepIndex);

onMounted(() => {
  onboarding.resolveStep();
});

function handleNext() {
  onboarding.nextStep();
}

function handleBack() {
  onboarding.prevStep();
}
</script>

<template>
  <div class="shell">
    <!-- Left Sidebar -->
    <aside class="side">
      <div class="brand">
        <span class="brand__icon">
          <Zap :size="18" />
        </span>
        <span class="brand__name">Feature Management</span>
      </div>

      <OnboardingStepper
        :current-step="stepIndex"
        :total-steps="7"
        class="side__ledger"
      />

      <div class="side__theme">
        <ThemeSelector variant="sidebar" />
      </div>
    </aside>

    <!-- Elevated Main Panel -->
    <main class="main">
      <div class="mtop">
        <button
          v-if="stepIndex >= 1 && stepIndex < 6"
          type="button"
          class="skip-btn"
          @click="onboarding.goToStep('COMPLETED')"
        >
          Skip setup
        </button>
      </div>

      <div class="wrap">
        <!-- Mobile / Tablet Progress Bar -->
        <div class="mbar" aria-hidden="true">
          <div class="mbar__text">
            <span>Step {{ stepIndex + 1 }} of 7</span>
          </div>
          <div class="mbar__segs">
            <span
              v-for="i in 7"
              :key="i"
              class="mbar__seg"
              :class="{
                'mbar__seg--done': i - 1 < stepIndex,
                'mbar__seg--curr': i - 1 === stepIndex,
              }"
            />
          </div>
        </div>

        <Transition name="step-slide" mode="out-in">
          <StepWelcome v-if="step === 'WELCOME'" :key="0" @next="handleNext" />
          <StepEnvironments v-else-if="step === 'ENV_SETUP'" :key="1" @next="handleNext" />
          <StepWorkflow v-else-if="step === 'WORKFLOW_SETUP'" :key="2" @next="handleNext" />
          <StepStages v-else-if="step === 'STAGES_SETUP'" :key="3" @next="handleNext" />
          <StepWorkspace v-else-if="step === 'WORKSPACE_SETUP'" :key="4" @next="handleNext" />
          <StepFeature v-else-if="step === 'FEATURE_SETUP'" :key="5" @next="handleNext" />
          <StepComplete v-else-if="step === 'COMPLETED'" :key="6" />
        </Transition>

        <!-- Footer navigation -->
        <div v-if="stepIndex > 0 && stepIndex < 6" class="onboarding__footer">
          <button type="button" class="nav-btn nav-btn--back" @click="handleBack">
            <ArrowLeft :size="18" />
            Back
          </button>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
.shell {
  position: relative;
  height: 100vh;
  overflow: hidden;
  background: var(--shellbg);
  color: var(--tx);
}

.side {
  position: fixed;
  left: 0;
  top: 0;
  bottom: 0;
  width: 300px;
  background: transparent;
  color: var(--tx);
  padding: 28px 24px 20px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 32px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand__icon {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: var(--pri);
  color: var(--on-pri);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.brand__name {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: -0.02em;
  color: var(--tx);
}

.side__ledger {
  flex: 1 1 auto;
}

.side__theme {
  flex: none;
}

.main {
  position: absolute;
  top: 12px;
  bottom: 12px;
  left: 312px;
  right: 12px;
  background: var(--surf);
  border-radius: 24px;
  box-shadow: var(--shadow-lg), 0 0 0 1px var(--bd);
  overflow: auto;
  padding: 24px 56px 72px;
  display: flex;
  flex-direction: column;
}

.mtop {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  min-height: 40px;
  margin-bottom: 24px;
}

.skip-btn {
  background: transparent;
  border: 1px solid transparent;
  color: var(--tx2);
  font: inherit;
  font-size: 14px;
  font-weight: 500;
  height: 36px;
  padding: 0 12px;
  border-radius: 10px;
  cursor: pointer;
  transition: color var(--transition-fast);
}

.skip-btn:hover {
  color: var(--tx);
}

.wrap {
  width: 100%;
  max-width: 820px;
  margin: 0 auto;
}

.mbar {
  display: none;
  margin-bottom: 24px;
}

.mbar__text {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: var(--tx2);
  margin-bottom: 8px;
}

.mbar__segs {
  display: flex;
  gap: 4px;
}

.mbar__seg {
  flex: 1;
  height: 4px;
  border-radius: 2px;
  background: var(--bd);
}

.mbar__seg--done {
  background: var(--on);
}

.mbar__seg--curr {
  background: var(--pri);
}

.onboarding__footer {
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid var(--bd);
  display: flex;
  justify-content: flex-start;
}

.nav-btn--back {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  padding: 0 10px;
  border: 0;
  border-radius: 10px;
  background: transparent;
  color: var(--tx2);
  font: inherit;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: color var(--transition-fast);
}

.nav-btn--back:hover {
  color: var(--tx);
}

/* Step transitions */
.step-slide-enter-active {
  transition: all 0.25s cubic-bezier(0.4, 0, 0.2, 1);
}

.step-slide-leave-active {
  transition: all 0.15s cubic-bezier(0.4, 0, 0.2, 1);
}

.step-slide-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.step-slide-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@media (max-width: 900px) {
  .shell {
    height: auto;
    min-height: 100vh;
    overflow: visible;
    display: flex;
    flex-direction: column;
  }

  .side {
    position: static;
    width: auto;
    flex: none;
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
    padding: 14px 20px;
    gap: 12px;
  }

  .side__theme :deep(.theme-selector--sidebar) {
    width: auto;
  }

  .side__theme :deep(.theme-selector__label) {
    display: none;
  }

  .side__theme :deep(.theme-selector__menu) {
    bottom: auto;
    top: calc(100% + 4px);
    left: auto;
    right: 0;
  }

  .main {
    position: static;
    margin: 0 8px 8px;
    border-radius: 20px;
    padding: 16px 16px 48px;
    flex: 1;
  }

  .mbar {
    display: block;
  }
}
</style>
