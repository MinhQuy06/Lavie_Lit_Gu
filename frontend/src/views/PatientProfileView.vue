<template>
  <div class="container profile-page">
    <!-- Patient Profile Header -->
    <div class="card profile-header-card" v-if="patient">
      <div class="patient-avatar">
        {{ patient.fullName.charAt(0) }}
      </div>
      <div class="patient-details">
        <h1 class="patient-name">{{ patient.fullName }}</h1>
        <div class="patient-meta">
          <span>Ngày sinh: <strong>{{ patient.dob }}</strong></span>
          <span>Giới tính: <strong>{{ formatGender(patient.gender) }}</strong></span>
          <span>SĐT: <strong>{{ patient.phone }}</strong></span>
          <span>Nhóm máu: <strong>{{ patient.bloodType || 'N/A' }}</strong></span>
        </div>
        <div class="patient-address" v-if="patient.address">
          Địa chỉ: {{ patient.address }}
        </div>
      </div>
    </div>

    <!-- Patient Appointments List -->
    <div class="appointments-section">
      <div class="section-header">
        <h2 class="section-title">Lịch Sử Khám Bệnh</h2>

        <!-- Status Filter Pills -->
        <div class="filter-pills">
          <button 
            :class="['filter-btn', { active: activeFilter === 'all' }]"
            @click="activeFilter = 'all'"
          >
            Tất Cả
          </button>
          <button 
            :class="['filter-btn', { active: activeFilter === 'pending' }]"
            @click="activeFilter = 'pending'"
          >
            Chờ Thanh Toán
          </button>
          <button 
            :class="['filter-btn', { active: activeFilter === 'confirmed' }]"
            @click="activeFilter = 'confirmed'"
          >
            Đã Xác Nhận
          </button>
        </div>
      </div>

      <div v-if="loading" class="loading-state">Đang tải lịch khám...</div>

      <div v-else-if="filteredAppointments.length > 0" class="appointments-grid">
        <AppointmentCard 
          v-for="app in filteredAppointments" 
          :key="app.id"
          :appointment="app"
          @pay="openPaymentModal"
          @reschedule="openRescheduleModal"
          @cancel="handleCancel"
          @review="openReviewModal"
        />
      </div>

      <div v-else class="empty-state card">
        Bạn chưa có lịch hẹn khám nào trong danh sách.
      </div>
    </div>

    <CancellationPreviewModal
      v-if="showCancellationModal"
      :appointment="selectedAppointment"
      @close="showCancellationModal = false"
    />

    <!-- Payment Modal -->
    <PaymentModal 
      v-if="showPaymentModal" 
      :appointment="selectedAppointment"
      @close="showPaymentModal = false"
    />

    <!-- Reschedule Modal -->
    <RescheduleModal 
      v-if="showRescheduleModal" 
      :appointment="selectedAppointment"
      @close="showRescheduleModal = false"
    />

    <!-- Review Modal (Đánh giá xác thực cho lịch đã completed) -->
    <BaseModal
      :open="showReviewModal"
      title="Đánh giá bác sĩ"
      :subtitle="selectedAppointment ? `${selectedAppointment.doctorName} · ${selectedAppointment.workDate}` : ''"
      max-width="520px"
      @close="showReviewModal = false"
    >
      <div class="review-form">
        <div class="star-picker" role="group" aria-label="Chọn số sao">
          <button
            v-for="star in 5"
            :key="star"
            type="button"
            class="star-btn"
            :class="{ active: star <= reviewRating }"
            @click="reviewRating = star"
          >
            ★
          </button>
          <span class="star-label">{{ reviewRating }} / 5 sao</span>
        </div>

        <textarea
          v-model="reviewComment"
          rows="3"
          class="review-textarea"
          placeholder="Chia sẻ trải nghiệm buổi khám của bạn (không bắt buộc)..."
        ></textarea>

        <div v-if="reviewError" class="review-error">{{ reviewError }}</div>
        <div v-if="reviewSuccess" class="review-success">{{ reviewSuccess }}</div>
      </div>

      <template #footer>
        <button type="button" class="btn btn-outline" @click="showReviewModal = false">Đóng</button>
        <button
          v-if="!reviewSuccess"
          type="button"
          class="btn btn-primary"
          :disabled="reviewSubmitting"
          @click="submitDoctorReview"
        >
          {{ reviewSubmitting ? 'Đang gửi...' : 'Gửi đánh giá' }}
        </button>
      </template>
    </BaseModal>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue';
import { useAuthStore } from '../stores/auth';
import { useContainer } from '../core/container';
import { EVENTS } from '../patterns/behavioral/EventBus';
import AppointmentCard from '../components/AppointmentCard.vue';
import PaymentModal from '../components/PaymentModal.vue';
import RescheduleModal from '../components/RescheduleModal.vue';
import CancellationPreviewModal from '../components/CancellationPreviewModal.vue';
import BaseModal from '../components/BaseModal.vue';

const { facade, bus } = useContainer();
const authStore = useAuthStore();
const patient = ref(null);
const appointments = ref([]);
const activeFilter = ref('all');
const loading = ref(true);

const showCancellationModal = ref(false);
const showPaymentModal = ref(false);
const showRescheduleModal = ref(false);
const showReviewModal = ref(false);
const selectedAppointment = ref(null);
const reviewRating = ref(5);
const reviewComment = ref('');
const reviewError = ref('');
const reviewSuccess = ref('');
const reviewSubmitting = ref(false);

const fetchData = async () => {
  if (!authStore.user?.userId) return;
  loading.value = true;
  try {
    const overview = await facade.loadPatientOverview(authStore.user.userId);
    patient.value = overview.patient;
    appointments.value = overview.appointments;
  } catch (err) {
    console.error(err);
  } finally {
    loading.value = false;
  }
};

onMounted(fetchData);

// Observer: tự tải lại danh sách khi có đặt/hủy/đổi lịch hoặc thanh toán (không cần modal emit lên).
const unsubscribers = [
  EVENTS.APPOINTMENT_BOOKED, EVENTS.APPOINTMENT_CANCELLED,
  EVENTS.APPOINTMENT_RESCHEDULED, EVENTS.PAYMENT_COMPLETED
].map((event) => bus.subscribe(event, fetchData));
onUnmounted(() => unsubscribers.forEach((off) => off()));

const filteredAppointments = computed(() => {
  if (activeFilter.value === 'all') return appointments.value;
  return appointments.value.filter(a => a.status === activeFilter.value);
});

const openPaymentModal = (app) => {
  selectedAppointment.value = app;
  showPaymentModal.value = true;
};

const openRescheduleModal = (app) => {
  selectedAppointment.value = app;
  showRescheduleModal.value = true;
};

const handleCancel = (appointmentId) => {
  selectedAppointment.value = appointments.value.find(app => app.id === appointmentId);
  if (selectedAppointment.value) showCancellationModal.value = true;
};

const openReviewModal = (app) => {
  selectedAppointment.value = app;
  reviewRating.value = 5;
  reviewComment.value = '';
  reviewError.value = '';
  reviewSuccess.value = '';
  showReviewModal.value = true;
};

const submitDoctorReview = async () => {
  if (!selectedAppointment.value || !authStore.user?.userId) return;
  reviewSubmitting.value = true;
  reviewError.value = '';
  try {
    const res = await facade.submitReview({
      appointmentId: selectedAppointment.value.id,
      patientId: authStore.user.userId,
      rating: reviewRating.value,
      comment: reviewComment.value.trim()
    });
    reviewSuccess.value = 'Đã gửi đánh giá xác thực thành công!';
    if (res) await fetchData();
  } catch (err) {
    reviewError.value = err.message || 'Không gửi được đánh giá.';
  } finally {
    reviewSubmitting.value = false;
  }
};

const formatGender = (gender) => {
  if (gender === 'male') return 'Nam';
  if (gender === 'female') return 'Nữ';
  return 'Khác';
};
</script>

<style scoped>
.profile-page {
  padding-top: 3rem;
  padding-bottom: 5rem;
  display: flex;
  flex-direction: column;
  gap: 2.5rem;
}

.profile-header-card {
  display: flex;
  align-items: center;
  gap: 2rem;
}

.patient-avatar {
  width: 90px;
  height: 90px;
  border-radius: 50%;
  background: var(--primary-light);
  color: var(--primary);
  font-size: 2.5rem;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.patient-name {
  font-size: 1.5rem;
  font-weight: 800;
  margin-bottom: 0.5rem;
}

.patient-meta {
  display: flex;
  gap: 1.5rem;
  font-size: 0.9rem;
  color: var(--text-secondary);
  flex-wrap: wrap;
}

.patient-address {
  font-size: 0.9rem;
  color: var(--text-secondary);
  margin-top: 0.5rem;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 1.5rem;
}

.section-title {
  font-size: 1.35rem;
  font-weight: 800;
}

.filter-pills {
  display: flex;
  gap: 0.5rem;
}

.filter-btn {
  padding: 0.375rem 0.875rem;
  font-size: 0.85rem;
  font-weight: 600;
  border-radius: 9999px;
  border: 1px solid var(--border-color);
  background: #ffffff;
  cursor: pointer;
  transition: all 0.2s;
}

.filter-btn:hover, .filter-btn.active {
  background: var(--primary);
  color: #ffffff;
  border-color: var(--primary);
}

.appointments-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 1.5rem;
}

.review-form {
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

.star-picker {
  display: flex;
  align-items: center;
  gap: 0.35rem;
}

.star-btn {
  background: none;
  border: none;
  font-size: 2rem;
  color: #cbd5e1;
  cursor: pointer;
  line-height: 1;
}

.star-btn.active {
  color: #f59e0b;
}

.star-label {
  margin-left: 0.5rem;
  font-size: 0.9rem;
  font-weight: 700;
  color: var(--primary-dark);
}

.review-textarea {
  width: 100%;
  padding: 0.75rem 0.9rem;
  border: 1.5px solid var(--border-color);
  border-radius: 10px;
  outline: none;
  resize: vertical;
}

.review-error {
  background: #fee2e2;
  color: #991b1b;
  padding: 0.6rem 0.8rem;
  border-radius: 8px;
  font-size: 0.85rem;
  font-weight: 600;
}

.review-success {
  background: #dcfce7;
  color: #166534;
  padding: 0.6rem 0.8rem;
  border-radius: 8px;
  font-size: 0.85rem;
  font-weight: 700;
}

.loading-state, .empty-state {
  text-align: center;
  padding: 3rem;
  color: var(--text-secondary);
}
</style>
