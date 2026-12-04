<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, computed } from "vue";
import { useRouter } from "vue-router";
import { useFeatureStore } from "@/stores/featureStore";
import { useEnvironmentStore } from "@/stores/environmentStore";
import { useWorkspaceStore } from "@/stores/workspaceStore";
import { useUiStore } from "@/stores/uiStore";
import SearchInput from "@/components/ui/SearchInput.vue";
import ToggleSwitch from "@/components/ui/ToggleSwitch.vue";
import Badge from "@/components/ui/Badge.vue";
import LoadingSkeleton from "@/components/ui/LoadingSkeleton.vue";
import PaginationComp from "@/components/ui/Pagination.vue";
import GlassCard from "@/components/ui/GlassCard.vue";
import { Plus, Flag, Pencil, Trash2, Filter, Layers, ChevronDown, Check } from "lucide-vue-next";

const featureStore = useFeatureStore();
const envStore = useEnvironmentStore();
const workspaceStore = useWorkspaceStore();
const uiStore = useUiStore();
const router = useRouter();

const workspaceId = computed(() => workspaceStore.activeWorkspaceId);
const environmentId = computed(() => envStore.activeEnvironmentId);

async function loadFeatures() {
  if (!workspaceId.value) return;
  await featureStore.fetchWorkspaceFeatures(workspaceId.value, environmentId.value, 0, 25);
}

const openFilterDropdown = ref<"env" | "status" | "strategy" | null>(null);
const filterGroupRef = ref<HTMLElement | null>(null);

function toggleFilterDropdown(key: "env" | "status" | "strategy") {
  openFilterDropdown.value = openFilterDropdown.value === key ? null : key;
}

function handleDocumentClick(event: MouseEvent) {
  if (filterGroupRef.value && !filterGroupRef.value.contains(event.target as Node)) {
    openFilterDropdown.value = null;
  }
}

function handleDocumentKeydown(event: KeyboardEvent) {
  if (event.key === "Escape") {
    openFilterDropdown.value = null;
  }
}

onMounted(async () => {
  document.addEventListener("click", handleDocumentClick);
  document.addEventListener("keydown", handleDocumentKeydown);
  await loadFeatures();
  if (featureStore.strategies.length === 0) {
    await featureStore.fetchStrategies();
  }
  if (envStore.environments.length === 0) {
    await envStore.fetchEnvironments(0, 100);
  }
});

onUnmounted(() => {
  document.removeEventListener("click", handleDocumentClick);
  document.removeEventListener("keydown", handleDocumentKeydown);
});

// Auto-refresh when workspace or environment changes
watch([() => workspaceStore.selectedWorkspace, () => envStore.selectedEnvironment], () => {
  loadFeatures();
});

function getEnvironmentName(id: string) {
  const env = envStore.environments.find((e) => e.id === id);
  return env ? env.name : "Unknown";
}

function getStrategyBadge(strategy?: string) {
  switch (strategy) {
    case "BooleanFeatureStrategy":
      return { label: "Boolean", variant: "cyan" as const };
    case "JWTClaimFeatureStrategy":
      return { label: "JWT Claim", variant: "indigo" as const };
    case "HTTPRequestFeatureStrategy":
      return { label: "HTTP Request", variant: "warning" as const };
    case "ScheduleFeatureStrategy":
      return { label: "Schedule", variant: "success" as const };
    default:
      return { label: "Unknown", variant: "default" as const };
  }
}

function getStatusBadge(enabled: boolean) {
  return enabled
    ? { label: "Enabled", variant: "success" as const }
    : { label: "Disabled", variant: "default" as const };
}

function getEnvColor(envName: string) {
  const n = envName.toLowerCase();
  if (n === "staging") return "var(--pri)";
  if (n === "prod") return "var(--tx)";
  if (n === "dev") return "var(--tx3)";
  return "var(--on)";
}

function onPageChange(page: number) {
  if (!workspaceId.value) return;
  featureStore.fetchWorkspaceFeatures(
    workspaceId.value,
    environmentId.value,
    page - 1,
    featureStore.pagination.size,
  );
}

const currentEnvName = computed(() => {
  const env = envStore.environments.find((e) => e.id === envStore.activeEnvironmentId);
  return env ? env.name : "No Environments";
});

const statusOptions = [
  { value: "all" as const, label: "All Status" },
  { value: "enabled" as const, label: "Enabled" },
  { value: "disabled" as const, label: "Disabled" },
];

const currentStatusLabel = computed(() => {
  return statusOptions.find((o) => o.value === featureStore.statusFilter)?.label || "All Status";
});

const strategyOptions = computed(() => {
  const dynamic =
    featureStore.strategies.length > 0
      ? featureStore.strategies.map((s) => ({
          value: s.name,
          label: s.name.replace("FeatureStrategy", ""),
        }))
      : [
          { value: "BooleanFeatureStrategy", label: "Boolean" },
          { value: "JWTClaimFeatureStrategy", label: "JWT Claim" },
          { value: "HTTPRequestFeatureStrategy", label: "HTTP Request" },
          { value: "ScheduleFeatureStrategy", label: "Schedule" },
        ];
  return [{ value: "all", label: "All Strategies" }, ...dynamic];
});

const currentStrategyLabel = computed(() => {
  return (
    strategyOptions.value.find((o) => o.value === featureStore.strategyFilter)?.label ||
    "All Strategies"
  );
});

function selectEnvironment(envId: string) {
  const env = envStore.environments.find((e) => e.id === envId);
  if (env) {
    envStore.switchEnvironment(env);
  }
  openFilterDropdown.value = null;
}

function selectStatus(status: "all" | "enabled" | "disabled") {
  featureStore.statusFilter = status;
  openFilterDropdown.value = null;
}

function selectStrategy(strategy: string) {
  featureStore.strategyFilter = strategy as typeof featureStore.strategyFilter;
  openFilterDropdown.value = null;
}
</script>

<template>
  <div class="features-page">
    <!-- Header -->
    <div class="features-page__header animate-fadeInUp">
      <div>
        <h1 class="features-page__title">Features</h1>
        <p class="features-page__subtitle">Manage your feature flags and rollout strategies</p>
      </div>
      <button
        class="btn btn--primary"
        @click="uiStore.openFeatureModal()"
        id="create-feature-btn"
      >
        <Plus :size="18" />
        Create Feature
      </button>
    </div>

    <!-- Filters Bar -->
    <div class="features-page__filters animate-fadeInUp stagger-1">
      <SearchInput v-model="featureStore.searchQuery" placeholder="Search features..." />
      <div class="features-page__filter-group" ref="filterGroupRef">
        <!-- Environment Dropdown -->
        <div class="ddw">
          <button
            type="button"
            class="dd"
            :class="{ open: openFilterDropdown === 'env' }"
            aria-haspopup="listbox"
            :aria-expanded="openFilterDropdown === 'env'"
            aria-label="Filter by environment"
            id="environment-filter"
            @click.stop="toggleFilterDropdown('env')"
          >
            <Layers :size="16" class="dd__ic" />
            <span class="dd__lbl mono">{{ currentEnvName }}</span>
            <ChevronDown :size="16" class="dd__chev" />
          </button>
          <div v-if="openFilterDropdown === 'env'" class="pop ddp" role="listbox">
            <button
              v-for="env in envStore.environments"
              :key="env.id"
              type="button"
              class="pi"
              :class="{ sel: env.id === envStore.activeEnvironmentId }"
              role="option"
              :aria-selected="env.id === envStore.activeEnvironmentId"
              @click="selectEnvironment(env.id)"
            >
              <span class="mono" style="flex: 1">{{ env.name }}</span>
              <span v-if="env.id === envStore.activeEnvironmentId" class="pi__check">
                <Check :size="16" />
              </span>
            </button>
            <div v-if="envStore.environments.length === 0" class="dd__empty">
              No Environments
            </div>
          </div>
        </div>

        <!-- Status Dropdown -->
        <div class="ddw">
          <button
            type="button"
            class="dd"
            :class="{ open: openFilterDropdown === 'status' }"
            aria-haspopup="listbox"
            :aria-expanded="openFilterDropdown === 'status'"
            aria-label="Filter by status"
            id="status-filter"
            @click.stop="toggleFilterDropdown('status')"
          >
            <Filter :size="16" class="dd__ic" />
            <span class="dd__lbl">{{ currentStatusLabel }}</span>
            <ChevronDown :size="16" class="dd__chev" />
          </button>
          <div v-if="openFilterDropdown === 'status'" class="pop ddp" role="listbox">
            <button
              v-for="opt in statusOptions"
              :key="opt.value"
              type="button"
              class="pi"
              :class="{ sel: featureStore.statusFilter === opt.value }"
              role="option"
              :aria-selected="featureStore.statusFilter === opt.value"
              @click="selectStatus(opt.value)"
            >
              <span style="flex: 1">{{ opt.label }}</span>
              <span v-if="featureStore.statusFilter === opt.value" class="pi__check">
                <Check :size="16" />
              </span>
            </button>
          </div>
        </div>

        <!-- Strategy Dropdown -->
        <div class="ddw">
          <button
            type="button"
            class="dd"
            :class="{ open: openFilterDropdown === 'strategy' }"
            aria-haspopup="listbox"
            :aria-expanded="openFilterDropdown === 'strategy'"
            aria-label="Filter by strategy"
            id="strategy-filter"
            @click.stop="toggleFilterDropdown('strategy')"
          >
            <Filter :size="16" class="dd__ic" />
            <span class="dd__lbl">{{ currentStrategyLabel }}</span>
            <ChevronDown :size="16" class="dd__chev" />
          </button>
          <div v-if="openFilterDropdown === 'strategy'" class="pop ddp" role="listbox">
            <button
              v-for="opt in strategyOptions"
              :key="opt.value"
              type="button"
              class="pi"
              :class="{ sel: featureStore.strategyFilter === opt.value }"
              role="option"
              :aria-selected="featureStore.strategyFilter === opt.value"
              @click="selectStrategy(opt.value)"
            >
              <span style="flex: 1">{{ opt.label }}</span>
              <span v-if="featureStore.strategyFilter === opt.value" class="pi__check">
                <Check :size="16" />
              </span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Loading -->
    <LoadingSkeleton
      v-if="featureStore.loading && featureStore.features.length === 0"
      variant="table-row"
      :rows="8"
    />

    <!-- Empty State -->
    <div
      v-else-if="featureStore.filteredFeatures.length === 0"
      class="empty-state animate-fadeInUp"
    >
      <div class="empty-state__card glass">
        <Flag :size="56" class="empty-state__icon" />
        <h3>
          {{
            featureStore.searchQuery ||
            featureStore.statusFilter !== "all" ||
            featureStore.strategyFilter !== "all"
              ? "No matching features"
              : "No features yet"
          }}
        </h3>
        <p>
          {{
            featureStore.searchQuery ||
            featureStore.statusFilter !== "all" ||
            featureStore.strategyFilter !== "all"
              ? "Try adjusting your search or filters."
              : "Create your first feature flag to get started."
          }}
        </p>
        <button
          v-if="
            !featureStore.searchQuery &&
            featureStore.statusFilter === 'all' &&
            featureStore.strategyFilter === 'all'
          "
          class="btn btn--primary"
          @click="uiStore.openFeatureModal()"
        >
          <Plus :size="18" /> Create Feature
        </button>
      </div>
    </div>

    <!-- Feature Table (Desktop) -->
    <div v-else class="features-table animate-fadeInUp stagger-2">
      <div class="desktop-features glass">
        <table class="features-table__table">
          <thead>
            <tr>
              <th>Feature Name</th>
              <th>Environment</th>
              <th>Status</th>
              <th>Strategy</th>
              <th>Description</th>
              <th>Toggle</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody class="clickable-tbody">
            <tr
              v-for="feature in featureStore.filteredFeatures"
              :key="feature.id"
              class="features-table__row"
              :class="{
                'features-table__row--propagating':
                  featureStore.propagatingFeatureId === feature.id,
              }"
              @click="
                featureStore.propagatingFeatureId === feature.id
                  ? null
                  : router.push(`/features/${feature.id}`)
              "
            >
              <td>
                <span class="feature-name">
                  <span
                    v-if="featureStore.propagatingFeatureId === feature.id"
                    class="propagating-spinner"
                  ></span>
                  {{ feature.name }}
                </span>
              </td>
              <td>
                <span class="env-pill">
                  <span
                    class="env-pill__dot"
                    :style="{ background: getEnvColor(getEnvironmentName(feature.environmentId)) }"
                  />
                  <span class="mono">{{ getEnvironmentName(feature.environmentId) }}</span>
                </span>
              </td>
              <td>
                <Badge v-bind="getStatusBadge(feature.enabled)" />
              </td>
              <td>
                <Badge v-bind="getStrategyBadge(feature.configuration?.strategy)" />
              </td>
              <td>
                <span class="feature-desc">{{ feature.description || "—" }}</span>
              </td>
              <td @click.stop>
                <ToggleSwitch
                  :model-value="feature.enabled"
                  size="sm"
                  :disabled="featureStore.propagatingFeatureId === feature.id"
                  @update:model-value="featureStore.toggleFeature(feature)"
                />
              </td>
              <td @click.stop>
                <div class="actions">
                  <span
                    v-if="featureStore.propagatingFeatureId === feature.id"
                    class="propagating-text"
                    >Propagating to staging...</span
                  >
                  <template v-else>
                    <button
                      class="action-btn"
                      title="Edit"
                      @click="uiStore.openFeatureModal(feature.id)"
                    >
                      <Pencil :size="16" />
                    </button>
                    <button
                      class="action-btn action-btn--danger"
                      title="Delete"
                      @click="featureStore.deleteFeature(feature.id, feature.etag)"
                    >
                      <Trash2 :size="16" />
                    </button>
                  </template>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Mobile Feature Cards -->
      <div class="mobile-features">
        <GlassCard
          v-for="feature in featureStore.filteredFeatures"
          :key="feature.id"
          class="feature-card"
          :class="{ 'feature-card--propagating': featureStore.propagatingFeatureId === feature.id }"
          hover
          @click="
            featureStore.propagatingFeatureId === feature.id
              ? null
              : router.push(`/features/${feature.id}`)
          "
        >
          <div class="feature-card__header">
            <h3 class="feature-card__name">
              <span
                v-if="featureStore.propagatingFeatureId === feature.id"
                class="propagating-spinner"
              ></span>
              {{ feature.name }}
            </h3>
            <div class="feature-card__status" @click.stop>
              <ToggleSwitch
                :model-value="feature.enabled"
                size="sm"
                :disabled="featureStore.propagatingFeatureId === feature.id"
                @update:model-value="featureStore.toggleFeature(feature)"
              />
            </div>
          </div>

          <p class="feature-card__desc">{{ feature.description || "No description" }}</p>
          <p v-if="featureStore.propagatingFeatureId === feature.id" class="propagating-text">
            Propagating to staging...
          </p>

          <div class="feature-card__badges">
            <span class="env-pill">
              <span
                class="env-pill__dot"
                :style="{ background: getEnvColor(getEnvironmentName(feature.environmentId)) }"
              />
              <span class="mono">{{ getEnvironmentName(feature.environmentId) }}</span>
            </span>
            <Badge v-bind="getStatusBadge(feature.enabled)" />
            <Badge v-bind="getStrategyBadge(feature.configuration?.strategy)" />
          </div>

          <div class="feature-card__footer" @click.stop>
            <div class="feature-card__actions">
              <button
                class="btn btn--ghost btn--sm"
                @click="uiStore.openFeatureModal(feature.id)"
              >
                <Pencil :size="14" /> Edit
              </button>
              <button
                class="btn btn--danger btn--sm"
                @click="featureStore.deleteFeature(feature.id, feature.etag)"
              >
                <Trash2 :size="14" /> Delete
              </button>
            </div>
          </div>
        </GlassCard>
      </div>

      <!-- Pagination -->
      <PaginationComp
        :page="featureStore.pagination.page + 1"
        :total-pages="featureStore.pagination.totalPages"
        :total-items="featureStore.pagination.totalItems"
        :size="featureStore.pagination.size"
        @update:page="onPageChange"
      />
    </div>
  </div>
</template>

<style scoped>
.features-page {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.features-page__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 1rem;
}

.features-page__title {
  font-size: 28px;
  line-height: 1.2;
  font-weight: 600;
  letter-spacing: -0.02em;
  color: var(--tx);
  margin: 0 0 4px;
}

.features-page__subtitle {
  color: var(--tx2);
  font-size: 15px;
  margin: 0;
}

/* Filters */
.features-page__filters {
  position: relative;
  z-index: 20;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
}

.features-page__filters :deep(.search-input) {
  flex: 1 1 260px;
  max-width: 340px;
}

.features-page__filters :deep(.search-input__field) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
  font-size: 14px;
}

.features-page__filter-group {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.ddw {
  position: relative;
}

.dd {
  font: inherit;
  font-size: 14px;
  height: 40px;
  min-width: 150px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 12px;
  border-radius: 10px;
  border: 1px solid var(--bd2);
  background: var(--field);
  color: var(--tx);
  cursor: pointer;
  white-space: nowrap;
  transition: border-color var(--transition-fast);
}

.dd:hover,
.dd.open,
.dd:focus-visible {
  border-color: var(--pri);
  outline: none;
}

.dd__ic {
  color: var(--tx3);
  flex: none;
}

.dd__lbl {
  flex: 1;
  text-align: left;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dd__chev {
  color: var(--tx3);
  margin-left: auto;
  flex: none;
  transition: transform 0.15s ease;
}

.dd.open .dd__chev {
  transform: rotate(180deg);
}

.pop.ddp {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  min-width: 100%;
  width: max-content;
  max-width: 260px;
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 12px;
  box-shadow: var(--shadow-lg);
  padding: 6px;
  z-index: 41;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.pi {
  width: 100%;
  font: inherit;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 8px;
  border: 0;
  background: transparent;
  color: var(--tx);
  cursor: pointer;
  text-align: left;
}

.pi:hover {
  background: var(--bg);
}

.pi.sel {
  background: var(--pribg);
  color: var(--pritx);
  font-weight: 500;
}

.pi__check {
  color: var(--pritx);
  display: flex;
  margin-left: auto;
}

.dd__empty {
  padding: 10px 12px;
  font-size: 13px;
  color: var(--tx3);
  text-align: center;
}

/* Table & Cards Toggle */
.desktop-features {
  display: block;
  overflow-x: auto;
  background: var(--surf);
  border: 1px solid var(--bd);
  border-radius: 14px;
}

.mobile-features {
  display: none;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 1rem;
  margin-bottom: 1.5rem;
}

/* Table */
.features-table {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.features-table__table {
  width: 100%;
  border-collapse: collapse;
}

.features-table__table th {
  text-align: left;
  padding: 0 14px;
  height: 44px;
  font-size: 11px;
  font-weight: 600;
  color: var(--tx3);
  background: var(--bg);
  text-transform: uppercase;
  letter-spacing: 0.06em;
  border-bottom: 1px solid var(--bd);
  white-space: nowrap;
}

.features-table__table td {
  padding: 12px 14px;
  font-size: 14px;
  border-bottom: 1px solid var(--bd);
  vertical-align: middle;
}

.features-table__table tbody tr:last-child td {
  border-bottom: none;
}

.features-table__row {
  transition: background var(--transition-fast);
  cursor: pointer;
}

.features-table__row:hover {
  background: var(--bg);
}

.feature-name {
  font-weight: 600;
  color: var(--tx);
  transition: color var(--transition-fast);
}

.features-table__row:hover .feature-name {
  color: var(--pritx);
}

.env-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 26px;
  padding: 0 10px;
  border-radius: 13px;
  background: var(--bg);
  border: 1px solid var(--bd);
  font-size: 12px;
  font-weight: 500;
  color: var(--tx);
  white-space: nowrap;
}

.env-pill__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex: none;
}

.mono {
  font-family: 'JetBrains Mono', ui-monospace, monospace;
}

.feature-desc {
  color: var(--tx3);
  font-size: 14px;
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  display: block;
}

/* Actions */
.actions {
  display: flex;
  gap: 4px;
}

.action-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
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

/* Responsive Cards (Mobile Features) */
.feature-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  cursor: pointer;
}

.feature-card__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.feature-card__name {
  font-size: 1.05rem;
  font-weight: 600;
  color: var(--tx);
  word-break: break-all;
}

.feature-card__desc {
  color: var(--tx3);
  font-size: 0.85rem;
  line-height: 1.4;
}

.feature-card__badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 4px;
}

.feature-card__footer {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--bd);
  display: flex;
  justify-content: flex-end;
}

.feature-card__actions {
  display: flex;
  gap: 8px;
}

/* Empty State */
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
  margin-bottom: 10px;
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
  justify-content: center;
  gap: 8px;
  padding: 0 16px;
  height: 42px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 500;
  font-family: inherit;
  cursor: pointer;
  border: 1px solid transparent;
  transition: background var(--transition-fast);
  white-space: nowrap;
}

.btn--primary {
  background: var(--pri);
  color: var(--on-pri);
}

.btn--primary:hover {
  background: var(--prih);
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

.btn--sm {
  padding: 6px 12px;
  font-size: 0.75rem;
}

@media (max-width: 1024px) {
  .desktop-features {
    display: none;
  }

  .mobile-features {
    display: grid;
  }
}

@media (max-width: 768px) {
  .features-page__filters {
    flex-direction: column;
    align-items: stretch;
  }

  .features-page__filters :deep(.search-input) {
    flex: none;
    max-width: 100%;
    width: 100%;
  }

  .features-page__filter-group {
    flex-direction: row;
    flex-wrap: wrap;
  }

  .ddw {
    flex: 1 1 140px;
  }

  .dd {
    width: 100%;
    min-width: 0;
  }
}

@media (max-width: 640px) {
  .features-page__header {
    flex-direction: column;
    align-items: flex-start;
  }
}

.features-table__row--propagating {
  opacity: 0.6;
  pointer-events: none;
  background: var(--bg) !important;
}

.feature-card--propagating {
  opacity: 0.6;
  pointer-events: none;
}

.propagating-spinner {
  display: inline-block;
  width: 14px;
  height: 14px;
  margin-right: 6px;
  border: 2px solid var(--bd);
  border-top-color: var(--pri);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  vertical-align: middle;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

.propagating-text {
  font-size: 0.75rem;
  color: var(--pritx);
  font-style: italic;
}
</style>
