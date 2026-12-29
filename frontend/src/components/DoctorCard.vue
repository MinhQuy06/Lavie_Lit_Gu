<script setup>
import { computed } from 'vue';

const props = defineProps({
  doctor: {
    type: Object,
    required: true
  },
  showQuickView: {
    type: Boolean,
    default: true
  }
});

const emit = defineEmits(['quick-view']);

const initials = computed(() => {
  const parts = (props.doctor?.fullName || 'BS').trim().split(/\s+/);
  const lastTwo = parts.slice(-2).map((p) => p.charAt(0).toUpperCase());
  return lastTwo.join('') || 'BS';
});

const formatPrice = (price) => {
  if (price === undefined || price === null) return 'Chưa cập nhật';
  return `${new Intl.NumberFormat('vi-VN').format(price)}đ`;
};
</script>

<template>
  <article class="card doctor-card">
    <div class="doctor-avatar" aria-hidden="true">
      <div class="avatar-placeholder">{{ initials }}</div>
    </div>

    <div class="doctor-info">
      <div v-if="doctor.specialtyName" class="specialty-badge">{{ doctor.specialtyName }}</div>
      <h3 class="doctor-name">{{ doctor.fullName }}</h3>
      <p v-if="doctor.position" class="doctor-position">{{ doctor.position }}</p>
      <p v-if="doctor.bio" class="doctor-bio">{{ doctor.bio }}</p>

      <div class="doctor-meta">
        <div class="meta-chips">
          <span v-if="doctor.experienceYears !== undefined" class="exp-pill">
            {{ doctor.experienceYears }} năm KN
          </span>
          <span v-if="doctor.roomNumber" class="room-pill">
            {{ doctor.roomNumber }}
          </span>
          <span v-if="doctor.reviewCount > 0" class="rating-pill">
            ★ {{ doctor.averageRating }} ({{ doctor.reviewCount }})
          </span>
        </div>
        <span v-if="doctor.consultationFee !== undefined" class="doctor-fee">
          {{ formatPrice(doctor.consultationFee) }}
        </span>
      </div>

      <div class="doctor-actions">
        <button
          v-if="showQuickView"
          type="button"
          class="btn btn-outline btn-card"
          @click="emit('quick-view', doctor)"
        >
          Xem chi tiết
        </button>
        <router-link :to="`/doctors/${doctor.userId}`" class="btn btn-primary btn-card">
          Đặt lịch khám
        </router-link>
      </div>
    </div>
  </article>
</template>

<style scoped>
.doctor-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 1rem;
  height: 100%;
  padding: 1.5rem 1.25rem;
}

.doctor-card:hover {
  transform: translateY(-4px);
  border-color: #b7d3f2;
}

.doctor-avatar {
  width: 84px;
  height: 84px;
  border-radius: 50%;
  background: linear-gradient(145deg, var(--primary-light), #cde4fc);
  border: 3px solid #ffffff;
  box-shadow: 0 6px 16px rgba(11, 87, 164, 0.14);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.avatar-placeholder {
  font-size: 1.55rem;
  font-weight: 800;
  color: var(--primary);
  letter-spacing: 0.02em;
}

.doctor-info {
  width: 100%;
  display: flex;
  flex-direction: column;
  flex: 1;
  align-items: center;
}

.specialty-badge {
  display: inline-block;
  font-size: 0.75rem;
  font-weight: 700;
  color: var(--primary);
  background: var(--primary-light);
  padding: 0.22rem 0.7rem;
  border-radius: 9999px;
  margin-bottom: 0.5rem;
}

.doctor-name {
  font-size: 1.06rem;
  font-weight: 800;
  color: var(--primary-dark);
  line-height: 1.35;
  margin-bottom: 0.4rem;
}

.doctor-bio {
  font-size: 0.85rem;
  color: var(--text-secondary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-bottom: 0.85rem;
  min-height: 2.65em;
}

.doctor-meta {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
  margin-top: auto;
  margin-bottom: 1rem;
  align-items: center;
}

.doctor-position {
  font-size: 0.78rem;
  font-weight: 600;
  color: var(--primary);
  margin-bottom: 0.35rem;
}

.meta-chips {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.35rem;
}

.room-pill {
  font-size: 0.76rem;
  font-weight: 600;
  color: var(--text-secondary);
  background: #f8fafc;
  border: 1px solid var(--border-color);
  padding: 0.2rem 0.6rem;
  border-radius: 9999px;
}

.rating-pill {
  font-size: 0.76rem;
  font-weight: 700;
  color: #92400e;
  background: #fef3c7;
  border: 1px solid #fde68a;
  padding: 0.2rem 0.6rem;
  border-radius: 9999px;
}

.exp-pill {
  font-size: 0.76rem;
  font-weight: 700;
  color: var(--primary);
  background: var(--primary-soft);
  border: 1px solid var(--border-color);
  padding: 0.2rem 0.6rem;
  border-radius: 9999px;
}

.doctor-fee {
  font-size: 1rem;
  font-weight: 800;
  color: var(--primary-dark);
}

.doctor-actions {
  width: 100%;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.5rem;
}

.btn-card {
  min-height: 40px;
  padding: 0.45rem 0.65rem;
  font-size: 0.84rem;
  border-radius: 10px;
}

@media (max-width: 420px) {
  .doctor-actions {
    grid-template-columns: 1fr;
  }
}
</style>
