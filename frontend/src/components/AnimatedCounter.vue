<script setup>
import { ref, watch, onMounted, onBeforeUnmount } from 'vue';

const props = defineProps({
  target: { type: Number, required: true },
  suffix: { type: String, default: '' },
  duration: { type: Number, default: 750 }
});

const displayValue = ref(props.target);
const el = ref(null);
let observer = null;
let rafId = null;
let hasAnimated = false;

const animate = () => {
  if (typeof window === 'undefined') {
    displayValue.value = props.target;
    return;
  }
  const prefersReduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
  if (prefersReduced || props.target <= 0) {
    displayValue.value = props.target;
    return;
  }

  cancelAnimationFrame(rafId);
  const start = performance.now();
  const endValue = props.target;

  const step = (now) => {
    const progress = Math.min((now - start) / props.duration, 1);
    const eased = 1 - Math.pow(1 - progress, 3);
    displayValue.value = Math.round(eased * endValue);
    if (progress < 1) {
      rafId = requestAnimationFrame(step);
    } else {
      displayValue.value = endValue;
    }
  };
  rafId = requestAnimationFrame(step);
};

watch(() => props.target, (next) => {
  if (hasAnimated) {
    animate();
  } else {
    displayValue.value = next;
  }
});

onMounted(() => {
  if (typeof IntersectionObserver === 'undefined' || !el.value) {
    displayValue.value = props.target;
    return;
  }
  displayValue.value = 0;
  observer = new IntersectionObserver(
    (entries) => {
      if (entries.some((entry) => entry.isIntersecting)) {
        hasAnimated = true;
        animate();
        observer?.disconnect();
      }
    },
    { threshold: 0.25 }
  );
  observer.observe(el.value);
});

onBeforeUnmount(() => {
  observer?.disconnect();
  cancelAnimationFrame(rafId);
});
</script>

<template>
  <span ref="el" class="counter-value">{{ displayValue }}{{ suffix }}</span>
</template>

<style scoped>
.counter-value {
  font-variant-numeric: tabular-nums;
}
</style>
