<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useEnvironmentStore } from '@/stores/environmentStore'
import { useUiStore } from '@/stores/uiStore'
import Modal from '@/components/ui/Modal.vue'
import { Plus, X } from 'lucide-vue-next'

const envStore = useEnvironmentStore()
const uiStore = useUiStore()

const isEdit = computed(() => !!uiStore.editingEnvironmentId)

const name = ref('')
const description = ref('')
const owners = ref<string[]>([])
const newOwner = ref('')
const submitting = ref(false)
const errors = ref<Record<string, string>>({})

watch(() => uiStore.environmentModalOpen, async (open) => {
  if (open) {
    errors.value = {}
    if (isEdit.value && uiStore.editingEnvironmentId) {
      const env = await envStore.fetchEnvironment(uiStore.editingEnvironmentId)
      if (env) {
        name.value = env.name
        description.value = env.description || ''
        owners.value = env.owners ? [...env.owners] : []
      }
    } else {
      name.value = ''
      description.value = ''
      owners.value = []
      newOwner.value = ''
    }
  }
})

function close() {
  uiStore.closeEnvironmentModal()
  name.value = ''
  description.value = ''
  owners.value = []
  newOwner.value = ''
  errors.value = {}
}

function validate(): boolean {
  errors.value = {}
  if (!name.value || name.value.length < 2 || name.value.length > 36) {
    errors.value.name = 'Name must be 2-36 characters'
  }
  if (name.value && !/^[a-zA-Z0-9]+$/.test(name.value)) {
    errors.value.name = 'Name can only contain letters and numbers'
  }
  if (description.value && description.value.length > 255) {
    errors.value.description = 'Description must be 255 characters or less'
  }
  return Object.keys(errors.value).length === 0
}

async function handleSubmit() {
  if (!validate()) return
  submitting.value = true

  try {
    if (isEdit.value && uiStore.editingEnvironmentId) {
      await envStore.updateEnvironment(
        uiStore.editingEnvironmentId,
        {
          name: name.value,
          description: description.value || undefined,
          owners: owners.value.length ? owners.value : undefined,
        },
        envStore.selectedEtag
      )
      await envStore.fetchEnvironment(uiStore.editingEnvironmentId)
      close()
    } else {
      const result = await envStore.createEnvironment({
        name: name.value,
        description: description.value || undefined,
        owners: owners.value.length ? owners.value : undefined,
      })

      if (result) {
        // Re-fetch environments to update globally
        await envStore.fetchEnvironments(0, 100)
        close()
      }
    }
  } catch {
    // Toast already shown via store
  } finally {
    submitting.value = false
  }
}

function addOwner() {
  if (newOwner.value.trim() && !owners.value.includes(newOwner.value.trim())) {
    owners.value.push(newOwner.value.trim())
    newOwner.value = ''
  }
}

function removeOwner(idx: number) {
  owners.value.splice(idx, 1)
}
</script>

<template>
  <Modal :show="uiStore.environmentModalOpen" :title="isEdit ? 'Edit Environment' : 'Create Environment'" size="md" @close="close">
    <form @submit.prevent="handleSubmit" class="form">
      <div class="form-group">
        <label class="form-label" for="env-name">Environment Name *</label>
        <input
          id="env-name"
          v-model="name"
          type="text"
          class="form-input"
          :class="{ 'form-input--error': errors.name }"
          placeholder="e.g., Development, Staging, Production"
          maxlength="36"
        />
        <span v-if="errors.name" class="form-error">{{ errors.name }}</span>
        <span class="form-hint">Alphanumeric, 2-36 characters</span>
      </div>

      <div class="form-group">
        <label class="form-label" for="env-desc">Description</label>
        <textarea
          id="env-desc"
          v-model="description"
          class="form-input form-textarea"
          placeholder="Describe this environment..."
          rows="3"
          maxlength="255"
        ></textarea>
        <span v-if="errors.description" class="form-error">{{ errors.description }}</span>
      </div>

      <div class="form-group">
        <label class="form-label">Owners</label>
        <div class="owners-input">
          <input
            v-model="newOwner"
            class="form-input"
            placeholder="Add owner..."
            @keydown.enter.prevent="addOwner"
          />
          <button type="button" class="btn btn--ghost btn--sm" @click="addOwner">
            <Plus :size="16" /> Add
          </button>
        </div>
        <div v-if="owners.length" class="owner-chips">
          <div v-for="(owner, idx) in owners" :key="idx" class="owner-chip">
            <span>{{ owner }}</span>
            <button type="button" class="owner-chip__remove" @click="removeOwner(idx)">
              <X :size="14" />
            </button>
          </div>
        </div>
      </div>
    </form>

    <template #footer>
      <button type="button" class="btn btn--ghost" @click="close">Cancel</button>
      <button type="button" class="btn btn--primary" @click="handleSubmit" :disabled="submitting">
        {{ submitting ? (isEdit ? 'Saving...' : 'Creating...') : (isEdit ? 'Save Changes' : 'Create Environment') }}
      </button>
    </template>
  </Modal>
</template>

<style scoped>
.form {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.form-label {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--tx2);
  text-transform: uppercase;
  letter-spacing: 0.04em;
}

.form-input {
  padding: 10px 14px;
  background: var(--field);
  border: 1px solid var(--bd2);
  border-radius: var(--radius-md);
  color: var(--tx);
  font-size: 0.875rem;
  font-family: inherit;
  transition: all var(--transition-fast);
}

.form-input:focus {
  border-color: var(--pri);
  outline: 2px solid var(--pri);
  outline-offset: 2px;
  box-shadow: none;
}

.form-input--error { border-color: var(--dtx); }
.form-input::placeholder { color: var(--tx3); }
.form-textarea { resize: vertical; min-height: 80px; }
.form-error { font-size: 0.75rem; color: var(--dtx); }
.form-hint { font-size: 0.75rem; color: var(--tx3); }

.owners-input {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.owners-input .form-input { flex: 1; }

.owner-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.owner-chip {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  background: var(--bg);
  border: 1px solid var(--bd2);
  border-radius: var(--radius-full);
  font-size: 0.8rem;
}

.owner-chip__remove {
  background: none;
  border: none;
  color: var(--tx3);
  cursor: pointer;
  display: flex;
  padding: 2px;
  border-radius: 50%;
  transition: all var(--transition-fast);
}

.owner-chip__remove:hover { color: var(--dtx); }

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

.btn--primary:hover:not(:disabled) {
  background: var(--prih);
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.btn--primary:disabled {
  background: var(--bd);
  color: var(--tx3);
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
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

.btn--sm { padding: 6px 14px; font-size: 0.8rem; }
</style>
