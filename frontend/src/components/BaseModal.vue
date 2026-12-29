<script setup>
import { watch, onBeforeUnmount, ref, nextTick } from 'vue';

const props = defineProps({
  open: { type: Boolean, default: false },
  title: { type: String, default: '' },
  subtitle: { type: String, default: '' },
  maxWidth: { type: String, default: '680px' },
  isSample: { type: Boolean, default: false }
});

const emit = defineEmits(['close']);
const closeBtn = ref(null);
const titleId = `modal-title-${Math.random().toString(36).slice(2, 8)}`;

const close = () => emit('close');

const onKeydown = (e) => {
  if (e.key === 'Escape' && props.open) {
    close();
  }
};

const onBackdropClick = (e) => {
  if (e.target === e.currentTarget) {
    close();
  }
};

watch(
  () => props.open,
  async (isOpen) => {
    if (isOpen) {
      document.addEventListener('keydown', onKeydown);
      document.body.style.overflow = 'hidden';
      await nextTick();
      closeBtn.value?.focus();
    } else {
      document.removeEventListener('keydown', onKeydown);
      document.body.style.overflow = '';
    }
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  document.removeEventListener('keydown', onKeydown);
  document.body.style.overflow = '';
});
</script>

<template>
  <Teleport to="body">
    <Transition name="mb-modal">
      <div
        v-if="open"
        class="mb-modal-backdrop"
        role="dialog"
        aria-modal="true"
        :aria-labelledby="titleId"
        @click="onBackdropClick"
      >
        <div class="mb-modal-panel" :style="{ maxWidth }">
          <header class="mb-modal-header">
            <div class="mb-modal-heading">
              <slot name="header">
                <div v-if="isSample" class="mb-modal-sample">
                  <span class="sample-badge">Dữ liệu mẫu</span>
                </div>
                <h3 :id="titleId" class="mb-modal-title">{{ title }}</h3>
                <p v-if="subtitle" class="mb-modal-subtitle">{{ subtitle }}</p>
              </slot>
            </div>
            <button
              ref="closeBtn"
              type="button"
              class="mb-modal-close"
              aria-label="Đóng hộp thoại"
              @click="close"
            >
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round">
                <path d="M18 6L6 18M6 6l12 12" />
              </svg>
            </button>
          </header>

          <div class="mb-modal-body">
            <slot />
          </div>

          <footer v-if="$slots.footer" class="mb-modal-footer">
            <slot name="footer" />
          </footer>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<style scoped>
.mb-modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1200;
  background: rgba(7, 31, 61, 0.56);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1rem;
}

.mb-modal-panel {
  width: 100%;
  max-height: min(90vh, 800px);
  background: #ffffff;
  border-radius: 22px;
  box-shadow: 0 28px 65px rgba(7, 31, 61, 0.3);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.mb-modal-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
  padding: 1.35rem 1.5rem 1.1rem;
  border-bottom: 1px solid var(--border-color);
  background: linear-gradient(135deg, #f0f6fd 0%, #ffffff 70%);
}

.mb-modal-heading {
  min-width: 0;
  flex: 1;
}

.mb-modal-sample {
  margin-bottom: 0.45rem;
}

.mb-modal-title {
  font-size: 1.28rem;
  font-weight: 800;
  color: var(--primary-dark);
  line-height: 1.3;
}

.mb-modal-subtitle {
  margin-top: 0.25rem;
  font-size: 0.9rem;
  color: var(--text-secondary);
}

.mb-modal-close {
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border-radius: 11px;
  border: 1px solid var(--border-color);
  background: #ffffff;
  color: var(--text-secondary);
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: background-color 200ms ease, color 200ms ease, border-color 200ms ease;
}

.mb-modal-close:hover {
  background: var(--primary-light);
  border-color: var(--primary);
  color: var(--primary);
}

.mb-modal-close:focus-visible {
  outline: 3px solid rgba(14, 165, 233, 0.45);
  outline-offset: 2px;
}

.mb-modal-body {
  padding: 1.35rem 1.5rem 1.5rem;
  overflow-y: auto;
  font-size: 0.95rem;
  color: var(--text-primary);
}

.mb-modal-footer {
  padding: 1rem 1.5rem;
  border-top: 1px solid var(--border-color);
  background: var(--bg-main);
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
  flex-wrap: wrap;
}

/* Chuyển cảnh 220-260ms */
.mb-modal-enter-active,
.mb-modal-leave-active {
  transition: opacity 220ms cubic-bezier(0.22, 1, 0.36, 1);
}

.mb-modal-enter-active .mb-modal-panel,
.mb-modal-leave-active .mb-modal-panel {
  transition: transform 250ms cubic-bezier(0.22, 1, 0.36, 1), opacity 220ms ease;
}

.mb-modal-enter-from,
.mb-modal-leave-to {
  opacity: 0;
}

.mb-modal-enter-from .mb-modal-panel,
.mb-modal-leave-to .mb-modal-panel {
  opacity: 0;
  transform: translateY(16px) scale(0.97);
}

@media (max-width: 560px) {
  .mb-modal-backdrop {
    align-items: flex-end;
    padding: 0;
  }
  .mb-modal-panel {
    border-radius: 22px 22px 0 0;
    max-height: 92vh;
  }
}
</style>
