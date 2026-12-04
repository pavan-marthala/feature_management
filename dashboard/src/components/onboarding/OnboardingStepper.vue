<script setup lang="ts">
import { Check, Zap, Layers, GitBranch, SlidersHorizontal, FolderKanban, Flag, CheckCircle2 } from "lucide-vue-next";

defineProps<{
  currentStep: number;
  totalSteps: number;
}>();

const steps = [
  { label: "Welcome", icon: Zap },
  { label: "Environments", icon: Layers },
  { label: "Workflow", icon: GitBranch },
  { label: "Stages", icon: SlidersHorizontal },
  { label: "Workspace", icon: FolderKanban },
  { label: "Feature", icon: Flag },
  { label: "Complete", icon: CheckCircle2 },
];
</script>

<template>
  <nav class="ledger" aria-label="Setup progress">
    <div v-for="(step, idx) in steps" :key="idx" class="lrow">
      <div class="lcol">
        <span
          class="lt"
          :class="{
            dn: idx < currentStep,
            cu: idx === currentStep,
            td: idx > currentStep,
          }"
        >
          <Check v-if="idx < currentStep" :size="18" :stroke-width="2.5" />
          <component :is="step.icon" v-else :size="18" />
        </span>
        <div
          v-if="idx < steps.length - 1"
          class="lline"
          :class="{ dn: idx < currentStep }"
        ></div>
      </div>
      <div class="lbody">
        <div
          class="ltt"
          :class="{
            dn: idx < currentStep,
            cu: idx === currentStep,
          }"
        >
          {{ step.label }}
        </div>
      </div>
    </div>
  </nav>
</template>

<style scoped>
.ledger {
  display: flex;
  flex-direction: column;
}

.lrow {
  display: flex;
  gap: 14px;
}

.lcol {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.lt {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
  transition: all var(--transition-fast);
}

.lt.dn {
  background: var(--onbg);
  color: var(--ontx);
}

.lt.cu {
  background: var(--pri);
  color: var(--on-pri);
  box-shadow: 0 0 0 4px var(--pribg);
}

.lt.td {
  background: var(--sbg);
  color: var(--tx3);
  border: 1px solid var(--bd2);
}

.lline {
  width: 2px;
  flex: 1;
  min-height: 14px;
  margin: 4px 0;
  background: var(--bd2);
  border-radius: 1px;
  transition: background var(--transition-fast);
}

.lline.dn {
  background: var(--on);
}

.lbody {
  padding-bottom: 18px;
  min-width: 0;
}

.ltt {
  font-size: 14px;
  font-weight: 500;
  color: var(--tx3);
  line-height: 38px;
  transition: color var(--transition-fast);
}

.ltt.cu {
  color: var(--tx);
  font-weight: 600;
}

.ltt.dn {
  color: var(--tx2);
}

@media (max-width: 900px) {
  .ledger {
    display: none;
  }
}
</style>
