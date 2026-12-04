<script setup lang="ts">
import { Layers, FolderKanban, Flag, ArrowRight } from 'lucide-vue-next'

const emit = defineEmits<{ next: [] }>()
</script>

<template>
  <section class="welcome">
    <div class="welcome__hero">
      <div class="eb">Guided setup · about 2 minutes</div>
      <h1 class="h1 hero-h">Welcome to Feature Management</h1>
      <p class="lead">
        Set up your environments, workspace, and workflow in under 2 minutes.
      </p>
      <p class="welcome__hint">
        This guided setup will walk you through everything step by step.
      </p>
      <button type="button" class="btn btn-p welcome__cta" @click="emit('next')">
        Let's Get Started
        <ArrowRight :size="18" />
      </button>
    </div>

    <div class="tiles welcome__cards">
      <div class="card welcome__card">
        <span class="welcome__card-icon welcome__card-icon--pri">
          <Layers :size="20" />
        </span>
        <div class="welcome__card-title">Environments</div>
        <div class="welcome__card-desc">Deployment targets like dev, staging, and production.</div>
      </div>

      <div class="card welcome__card">
        <span class="welcome__card-icon welcome__card-icon--pri">
          <FolderKanban :size="20" />
        </span>
        <div class="welcome__card-title">Workspaces</div>
        <div class="welcome__card-desc">A project boundary for a service or product area.</div>
      </div>

      <div class="card welcome__card">
        <span class="welcome__card-icon welcome__card-icon--on">
          <Flag :size="20" />
        </span>
        <div class="welcome__card-title">Features</div>
        <div class="welcome__card-desc">Flags you promote safely through your pipeline.</div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.welcome__hero {
  max-width: 640px;
  margin-bottom: 40px;
}

.eb {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
  font-size: 13px;
  font-weight: 500;
  color: var(--ontx);
  margin-bottom: 12px;
}

.h1 {
  margin: 0 0 12px;
  font-size: 56px;
  line-height: 1.08;
  font-weight: 600;
  letter-spacing: -0.04em;
  color: var(--tx);
}

.lead {
  margin: 0 0 8px;
  font-size: 19px;
  line-height: 1.6;
  color: var(--tx2);
  max-width: 60ch;
}

.welcome__hint {
  margin: 0 0 32px;
  color: var(--tx3);
  font-size: 15px;
}

.btn {
  font: inherit;
  font-weight: 500;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  border: 1px solid transparent;
  transition: background var(--transition-fast);
}

.btn-p {
  background: var(--pri);
  color: var(--on-pri);
}

.btn-p:hover {
  background: var(--prih);
}

.welcome__cta {
  height: 54px;
  padding: 0 30px;
  font-size: 16px;
}

.tiles {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
}

.card {
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
  padding: 20px;
}

.welcome__card-icon {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
}

.welcome__card-icon--pri {
  background: var(--pribg);
  color: var(--pritx);
}

.welcome__card-icon--on {
  background: var(--onbg);
  color: var(--ontx);
}

.welcome__card-title {
  font-weight: 600;
  margin-bottom: 2px;
  color: var(--tx);
}

.welcome__card-desc {
  font-size: 14px;
  color: var(--tx2);
  line-height: 1.5;
}

@media (max-width: 900px) {
  .hero-h {
    font-size: 38px;
  }
}
</style>
