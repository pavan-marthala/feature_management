# Color Migration Audit — Featurix Palette

## 1. Current Theming Implementation

- **Mechanism**: CSS custom properties defined in `dashboard/src/assets/main.css`.
  - `:root` defines the default (dark) palette, typography, radii, shadows, and transitions.
  - `html[data-theme="light"]` overrides background, glass surface, text, and shadow tokens for light mode.
  - Tailwind CSS v4 (`@tailwindcss/vite`) is loaded via `@import "tailwindcss";` in `main.css`, but **no Tailwind color utility classes** (`bg-*`, `text-*`, `border-*`, etc.) are used in templates; components rely on scoped CSS (`<style scoped>`) referencing CSS variables and hard-coded values.
  - No third-party Vue UI component library (e.g. Vuetify, PrimeVue, Element Plus) is used; all UI primitives (`Badge`, `Modal`, `SideDrawer`, `ToggleSwitch`, `SearchInput`, `Pagination`, `ToastContainer`, etc.) are custom components in `dashboard/src/components/ui/`, with icons from `lucide-vue-next`.
- **Light / Dark / System Switcher**:
  - Managed by Pinia store `dashboard/src/stores/uiStore.ts` (`theme: 'system' | 'light' | 'dark'`, persisted in `localStorage` key `feature-mgmt-theme`).
  - `initTheme()` (called in `dashboard/src/App.vue` on mount) and `setTheme()` call `applyTheme()`, which resolves `'system'` via `window.matchMedia('(prefers-color-scheme: dark)').matches` and sets `document.documentElement.setAttribute('data-theme', activeTheme)`.
  - A `matchMedia` `'change'` listener updates `data-theme` dynamically when `theme === 'system'`.
  - UI control is `dashboard/src/components/ui/ThemeSelector.vue`.

---

## 2. Distinct Colors Currently Used (Grouped by Purpose)

### Page & Shell Backgrounds
- `#0f172a` (`--bg-primary` dark) / `#eef2f6` (`--bg-primary` light)
- `#1e293b` (`--bg-secondary` dark) / `#f8fafc` (`--bg-secondary` light)
- `#334155` (`--bg-tertiary` dark) / `#e2e8f0` (`--bg-tertiary` light)
- `rgba(15, 23, 42, 0.6)` (`--navbar-bg` dark) / `rgba(255, 255, 255, 0.7)` (`--navbar-bg` light)
- `rgba(15, 23, 42, 0.8)` (`--sidebar-bg` dark) / `rgba(238, 242, 246, 0.85)` (`--sidebar-bg` light)
- Ambient radial gradients on `.bg-ambient::before` (`main.css`) and `.onboarding-page` (`OnboardingView.vue`): `rgba(99, 102, 241, 0.04–0.1)`, `rgba(34, 211, 238, 0.06–0.08)`

### Cards, Surfaces, Dropdowns & Inputs
- `rgba(255, 255, 255, 0.04)` (`--glass-bg` dark) / `rgba(255, 255, 255, 0.55)` (`--glass-bg` light)
- `rgba(255, 255, 255, 0.08)` (`--glass-bg-hover` dark) / `rgba(255, 255, 255, 0.8)` (`--glass-bg-hover` light)
- `rgba(30, 41, 59, 0.85)` (`--glass-menu-bg` dark) / `rgba(255, 255, 255, 0.85)` (`--glass-menu-bg` light)
- Hard-coded translucent surfaces: `rgba(255, 255, 255, 0.02)`, `rgba(255, 255, 255, 0.03)`, `rgba(255, 255, 255, 0.04)`, `rgba(255, 255, 255, 0.05)`, `rgba(255, 255, 255, 0.06)`, `rgba(255, 255, 255, 0.08)`, `rgba(255, 255, 255, 0.1)`, `rgba(0, 0, 0, 0.1)`, `rgba(0, 0, 0, 0.2)`, `rgba(0, 0, 0, 0.3)`, `rgba(0, 0, 0, 0.4)`

### Borders & Dividers
- `rgba(255, 255, 255, 0.08)` (`--glass-border` dark) / `rgba(255, 255, 255, 0.6)` (`--glass-border` light)
- `rgba(255, 255, 255, 0.15)` (`--glass-border-hover` dark) / `rgba(255, 255, 255, 1)` (`--glass-border-hover` light)
- Hard-coded borders: `rgba(255, 255, 255, 0.03)`, `rgba(255, 255, 255, 0.05)`, `rgba(34, 211, 238, 0.2)`, `rgba(34, 211, 238, 0.3)`, `rgba(99, 102, 241, 0.25)`, `rgba(251, 113, 133, 0.2)`, `rgba(244, 63, 94, 0.2)`, `rgba(16, 185, 129, 0.2)`

### Text
- `#f1f5f9` (`--text-primary` dark) / `#0f172a` (`--text-primary` light)
- `#94a3b8` (`--text-secondary` dark) / `#475569` (`--text-secondary` light)
- `#64748b` (`--text-muted`)
- `white` / `#fff` (on primary buttons, active pagination, toggle thumb, step badges, pipeline icons)
- `rgba(255, 255, 255, 0.1)` (decorative watermark in `FeatureDetailView.vue`)

### Primary / Accent / Interactive
- `#22d3ee` (`--accent-cyan`, also hard-coded in `OnboardingStepper.vue`, `ThemeSelector.vue`, `SearchInput.vue`, `EnvironmentDropdown.vue`, `WorkspaceDropdown.vue`, `StageCard.vue`, `FeaturesListView.vue`, `FeatureDetailView.vue`)
- `#6366f1` (`--accent-indigo`, also hard-coded in `Badge.vue`, `PipelineVisualization.vue`, `StepStages.vue`, `FeatureDetailView.vue`, `EnvironmentDetailView.vue`)
- `#4f46e5` (gradient stop in `dashboard/public/favicon.svg`)
- `rgba(6, 182, 212, 0.15)` (input focus ring in `FeatureDetailView.vue` and `EnvironmentDetailView.vue`)
- `rgba(34, 211, 238, 0.04–0.3)` (active/selected backgrounds, focus rings, selection highlight)
- `rgba(99, 102, 241, 0.06–0.15)` (pipeline active tint, stage badges)

### Status: Success / On, Danger, Warning, Neutral
- **Success / On**: `#34d399` (`--accent-emerald`), `rgba(52, 211, 153, 0.15)`, `rgba(16, 185, 129, 0.1)` / `0.2`
- **Danger**: `#fb7185` (`--accent-rose`), `rgba(251, 113, 133, 0.1–0.25)`, `rgba(244, 63, 94, 0.1–0.2)`
- **Warning**: `#fbbf24` (`--accent-amber`), `rgba(251, 191, 36, 0.05–0.15)`
- **Neutral**: `rgba(148, 163, 184, 0.15)` (`Badge.vue`)

### Gradients
- `--gradient-accent`: `linear-gradient(135deg, #22d3ee, #6366f1)` (buttons, logo tiles, toggles, headings, borders)
- `--gradient-success`: `linear-gradient(135deg, #34d399, #22d3ee)`
- `--gradient-danger`: `linear-gradient(135deg, #fb7185, #f472b6)`
- `--gradient-warning`: `linear-gradient(135deg, #fbbf24, #f97316)`
- `dashboard/public/favicon.svg`: `#22d3ee` → `#4f46e5`

### Shadows & Scrims
- Neutral shadows: `rgba(0, 0, 0, 0.02–0.4)` (`--shadow-sm/md/lg`, dropdowns, drawers)
- Colored glows: `rgba(34, 211, 238, 0.1–0.4)` (buttons, toggles, stepper, focus rings), `rgba(99, 102, 241, 0.15–0.35)` (buttons, pipeline), `rgba(52, 211, 153, 0.35)` (pipeline)
- Modal/drawer scrims: `rgba(0, 0, 0, 0.4)` (`SideDrawer.vue`, `DashboardLayout.vue`), `rgba(0, 0, 0, 0.6)` (`Modal.vue`)

### SVGs
- `dashboard/public/favicon.svg`: `#22d3ee`, `#4f46e5`, `#fff`
- `dashboard/src/layouts/DashboardLayout.vue`: inline logo SVG with `fill="#fff"`, `stroke="#fff"`
- `dashboard/src/assets/logo.svg`: unused Vue starter logo (`#41b883`, `#34495e`)

---

## 3. Files with Hard-Coded Colors / Gradients

- **Stylesheets & Assets**: `main.css`, `public/favicon.svg`, `assets/logo.svg`
- **Layout**: `layouts/DashboardLayout.vue`
- **UI Components**: `Badge.vue`, `GlassCard.vue`, `LoadingSkeleton.vue`, `Modal.vue`, `Pagination.vue`, `SearchInput.vue`, `SideDrawer.vue`, `StatCard.vue`, `ThemeSelector.vue`, `ToastContainer.vue`, `ToggleSwitch.vue`
- **Feature / Domain Components**: `PipelineVisualization.vue`, `StageCard.vue`, `EnvironmentDropdown.vue`, `WorkspaceDropdown.vue`
- **Modals**: `EnvironmentFormModal.vue`, `FeatureFormModal.vue`, `WorkspaceFormModal.vue`
- **Onboarding**: `OnboardingStepper.vue`, `StepComplete.vue`, `StepEnvironments.vue`, `StepFeature.vue`, `StepStages.vue`, `StepWelcome.vue`, `StepWorkflow.vue`, `StepWorkspace.vue`
- **Views**: `DashboardView.vue`, `EnvironmentDetailView.vue`, `EnvironmentsView.vue`, `FeatureDetailView.vue`, `FeaturesListView.vue`, `OnboardingView.vue`, `WorkflowDetailView.vue`, `WorkflowsListView.vue`, `WorkspaceSelectorView.vue`
