<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useEnvironmentStore } from "@/stores/environmentStore";
import { useUiStore } from "@/stores/uiStore";
import GlassCard from "@/components/ui/GlassCard.vue";
import Modal from "@/components/ui/Modal.vue";
import LoadingSkeleton from "@/components/ui/LoadingSkeleton.vue";
import PaginationComp from "@/components/ui/Pagination.vue";
import SearchInput from "@/components/ui/SearchInput.vue";
import { Plus, Layers, Pencil, Trash2, Eye, Users } from "lucide-vue-next";
import type { Environment } from "@/types";
import { useRouter } from "vue-router";
const envStore = useEnvironmentStore();
const uiStore = useUiStore();
const router = useRouter();

const searchQuery = ref("");
const showDeleteModal = ref(false);
const envToDelete = ref<Environment | null>(null);

onMounted(async () => {
  if (envStore.environments.length === 0 && !envStore.loading) {
    await envStore.fetchEnvironments(0, 25);
  }
});

function filteredEnvs() {
  if (!searchQuery.value) return envStore.environments;
  const q = searchQuery.value.toLowerCase();
  return envStore.environments.filter(
    (e) => e.name.toLowerCase().includes(q) || e.description?.toLowerCase().includes(q),
  );
}

function confirmDelete(env: Environment) {
  envToDelete.value = env;
  showDeleteModal.value = true;
}

async function handleDelete() {
  if (!envToDelete.value) return;
  try {
    await envStore.deleteEnvironment(envToDelete.value.id, envToDelete.value.etag);
  } catch {
    // Toast already shown
  }
  showDeleteModal.value = false;
  envToDelete.value = null;
}

function onPageChange(page: number) {
  envStore.fetchEnvironments(page - 1, envStore.pagination.size);
}

function getEnvColor(envName: string) {
  const n = envName.toLowerCase();
  if (n === "staging") return "var(--pri)";
  if (n === "prod") return "var(--tx)";
  if (n === "dev") return "var(--tx3)";
  return "var(--on)";
}
</script>

<template>
  <div class="envs-page">
    <div class="envs-page__header animate-fadeInUp">
      <div>
        <h1 class="envs-page__title">Environments</h1>
        <p class="envs-page__subtitle">Manage deployment environments for your features</p>
      </div>
      <button
        class="btn btn--primary"
        @click="uiStore.environmentModalOpen = true"
        id="create-env-btn"
      >
        <Plus :size="18" />
        Create Environment
      </button>
    </div>

    <div class="envs-page__filters animate-fadeInUp stagger-1">
      <SearchInput v-model="searchQuery" placeholder="Search environments..." />
    </div>

    <LoadingSkeleton v-if="envStore.loading && envStore.environments.length === 0" variant="card" />

    <div v-else-if="filteredEnvs().length === 0" class="empty-state animate-fadeInUp">
      <div class="empty-state__card glass">
        <Layers :size="56" class="empty-state__icon" />
        <h3>{{ searchQuery ? "No matching environments" : "No environments yet" }}</h3>
        <p>
          {{
            searchQuery
              ? "Try adjusting your search."
              : "Create environments like Development, Staging, Production."
          }}
        </p>
        <button
          v-if="!searchQuery"
          class="btn btn--primary"
          @click="uiStore.environmentModalOpen = true"
        >
          <Plus :size="18" /> Create Environment
        </button>
      </div>
    </div>

    <div v-else class="envs-grid animate-fadeInUp stagger-2">
      <GlassCard
        v-for="env in filteredEnvs()"
        :key="env.id"
        hover
        gradient
        class="env-card"
        @click="router.push(`/environments/${env.id}`)"
      >
        <div class="env-card__header">
          <div class="env-card__icon">
            <Layers :size="20" />
          </div>
          <div class="env-card__actions">
            <button
              class="action-btn"
              title="Edit"
              @click.stop="uiStore.openEnvironmentModal(env.id)"
            >
              <Pencil :size="16" />
            </button>
            <button
              class="action-btn action-btn--danger"
              title="Delete"
              @click.stop="confirmDelete(env)"
            >
              <Trash2 :size="16" />
            </button>
          </div>
        </div>
        <h3 class="env-card__name">
          <span class="env-card__dot" :style="{ background: getEnvColor(env.name) }" />
          <span class="mono">{{ env.name }}</span>
        </h3>
        <p class="env-card__desc">{{ env.description || "No description" }}</p>
        <div v-if="env.owners?.length" class="env-card__footer">
          <Users :size="14" />
          <span>{{ env.owners.length }} owner(s)</span>
        </div>
      </GlassCard>
    </div>

    <PaginationComp
      :page="envStore.pagination.page"
      :total-pages="envStore.pagination.totalPages"
      :total-items="envStore.pagination.totalItems"
      :size="envStore.pagination.size"
      @update:page="onPageChange"
    />

    <!-- Delete Modal -->
    <Modal
      :show="showDeleteModal"
      title="Delete Environment"
      size="sm"
      @close="showDeleteModal = false"
    >
      <p style="color: var(--tx2); font-size: 0.9rem">
        Are you sure you want to delete <strong>{{ envToDelete?.name }}</strong
        >? This cannot be undone.
      </p>
      <template #footer>
        <button class="btn btn--ghost" @click="showDeleteModal = false">Cancel</button>
        <button class="btn btn--danger" @click="handleDelete">Delete</button>
      </template>
    </Modal>
  </div>
</template>

<style scoped>
.envs-page {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.envs-page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 1rem;
}

.envs-page__title {
  font-size: 28px;
  line-height: 1.2;
  font-weight: 600;
  letter-spacing: -0.02em;
  color: var(--tx);
  margin: 0 0 4px;
}

.envs-page__subtitle {
  color: var(--tx2);
  font-size: 15px;
  margin: 0;
}

.envs-page__filters {
  max-width: 340px;
}

/* Grid */
.envs-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
}

.env-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  cursor: pointer;
}

.env-card__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.env-card__icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: var(--pribg);
  color: var(--pritx);
  display: flex;
  align-items: center;
  justify-content: center;
}

.env-card__actions {
  display: flex;
  gap: 4px;
}

.env-card__name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  cursor: pointer;
  transition: color var(--transition-fast);
}

.env-card__dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex: none;
}

.mono {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.env-card__name:hover {
  color: var(--pritx);
}

.env-card__desc {
  color: var(--tx3);
  font-size: 0.8rem;
  flex: 1;
}

.env-card__footer {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 0.75rem;
  color: var(--tx2);
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid var(--bd);
}

/* Actions */
.action-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border: none;
  background: transparent;
  color: var(--tx3);
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition: all var(--transition-fast);
}

.action-btn:hover {
  background: var(--bg);
  color: var(--tx);
}

.action-btn--danger:hover {
  color: var(--dtx);
  background: var(--dbg);
}

/* Empty */
.empty-state {
  display: flex;
  justify-content: center;
  padding: 2rem 0;
}

.empty-state__card {
  text-align: center;
  padding: 3rem;
  max-width: 400px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.empty-state__icon {
  color: var(--tx3);
}
.empty-state__card h3 {
  font-size: 1.1rem;
  font-weight: 600;
}
.empty-state__card p {
  color: var(--tx3);
  font-size: 0.85rem;
}

/* Buttons */
.btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 10px 20px;
  border-radius: var(--radius-md);
  font-size: 0.85rem;
  font-weight: 600;
  font-family: inherit;
  cursor: pointer;
  border: none;
  transition: all var(--transition-fast);
}

.btn--primary {
  background: var(--pri);
  color: var(--on-pri);
  box-shadow: var(--shadow-sm);
}

.btn--primary:hover {
  background: var(--prih);
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.btn--ghost {
  background: transparent;
  color: var(--tx2);
  border: 1px solid var(--bd2);
}

.btn--ghost:hover {
  background: var(--bg);
  color: var(--tx);
}

.btn--danger {
  background: var(--dbg);
  color: var(--dtx);
  border: 1px solid var(--dbg);
}

.btn--danger:hover {
  filter: brightness(0.95);
}
</style>
