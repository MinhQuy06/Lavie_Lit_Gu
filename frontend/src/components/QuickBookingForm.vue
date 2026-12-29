<script setup>
import { ref, computed, inject } from 'vue';
import { CONTAINER_KEY } from '../core/container';

const props = defineProps({
  specialties: { type: Array, default: () => [] }
});

const emit = defineEmits(['pick-specialty']);
const container = inject(CONTAINER_KEY, null);

const fullName = ref('');
const phone = ref('');
const specialtyId = ref('');
const preferredDate = ref('');
const note = ref('');
const errors = ref({});
const submitError = ref('');
const submitting = ref(false);
const submittedData = ref(null);

const todayStr = computed(() => {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
});

const selectedSpecialtyName = computed(() => {
  const found = props.specialties.find((s) => String(s.id) === String(specialtyId.value));
  return found?.name || '';
});

const validate = () => {
  const e = {};
  const trimmedName = fullName.value.trim();
  const cleanedPhone = phone.value.replace(/[\s.-]/g, '');

  if (!trimmedName) {
    e.fullName = 'Vui lòng nhập họ và tên.';
  } else if (trimmedName.length < 2) {
    e.fullName = 'Họ và tên cần ít nhất 2 ký tự.';
  }

  if (!cleanedPhone) {
    e.phone = 'Vui lòng nhập số điện thoại liên hệ.';
  } else if (!/^(0|\+84)[0-9]{9}$/.test(cleanedPhone)) {
    e.phone = 'Số điện thoại không hợp lệ (ví dụ: 0901234567).';
  }

  if (!specialtyId.value) {
    e.specialtyId = 'Vui lòng chọn chuyên khoa muốn khám.';
  }

  if (!preferredDate.value) {
    e.preferredDate = 'Vui lòng chọn ngày khám dự kiến.';
  } else if (preferredDate.value < todayStr.value) {
    e.preferredDate = 'Ngày khám dự kiến không được ở trong quá khứ.';
  }

  errors.value = e;
  return Object.keys(e).length === 0;
};

const clearFieldError = (field) => {
  if (errors.value[field]) {
    const next = { ...errors.value };
    delete next[field];
    errors.value = next;
  }
};

const handleSubmit = async () => {
  submittedData.value = null;
  submitError.value = '';
  if (!validate()) return;

  const payload = {
    fullName: fullName.value.trim(),
    phone: phone.value.replace(/[\s.-]/g, ''),
    specialtyId: Number(specialtyId.value),
    preferredDate: preferredDate.value,
    note: note.value.trim()
  };

  if (typeof container?.facade?.createBookingRequest === 'function') {
    submitting.value = true;
    try {
      const saved = await container.facade.createBookingRequest(payload);
      submittedData.value = {
        ...payload,
        id: saved?.id,
        specialtyName: saved?.specialtyName || selectedSpecialtyName.value,
        persisted: true
      };
    } catch (err) {
      submitError.value = err.message || 'Không gửi được yêu cầu lúc này. Vui lòng thử lại.';
    } finally {
      submitting.value = false;
    }
    return;
  }

  submittedData.value = {
    ...payload,
    specialtyName: selectedSpecialtyName.value,
    persisted: false
  };
};

const handleReset = () => {
  fullName.value = '';
  phone.value = '';
  specialtyId.value = '';
  preferredDate.value = '';
  note.value = '';
  errors.value = {};
  submitError.value = '';
  submittedData.value = null;
};

const goChooseDoctor = () => {
  if (!submittedData.value) return;
  emit('pick-specialty', submittedData.value.specialtyId);
};
</script>

<template>
  <div class="quick-form-card">
    <div class="quick-form-head">
      <div class="quick-badge-row">
        <span class="quick-demo-pill">Lưu trực tiếp vào hệ thống</span>
      </div>
      <h2>Đăng ký khám nhanh</h2>
      <p>Để lại thông tin để bệnh viện liên hệ xếp lịch, hoặc chọn ngay bác sĩ có ca trống.</p>
    </div>

    <div v-if="submittedData" class="quick-success" role="status" aria-live="polite">
      <div class="success-title">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">
          <path d="M20 6L9 17l-5-5" />
        </svg>
        <template v-if="submittedData.persisted">Đã gửi yêu cầu thành công (#{{ submittedData.id }})</template>
        <template v-else>Đã ghi nhận thông tin hợp lệ</template>
      </div>
      <p class="success-detail">
        Cảm ơn <strong>{{ submittedData.fullName }}</strong> ({{ submittedData.phone }}).
        Nhu cầu khám <strong>{{ submittedData.specialtyName }}</strong> ngày <strong>{{ submittedData.preferredDate }}</strong>
        <template v-if="submittedData.persisted"> đã được lưu vào hệ thống quản trị MedBooking.</template>
        <template v-else> (chế độ cục bộ).</template>
      </p>
      <div class="success-actions">
        <button type="button" class="btn btn-amber btn-sm-full" @click="goChooseDoctor">
          Chọn bác sĩ {{ submittedData.specialtyName }}
        </button>
        <button type="button" class="btn btn-outline-light btn-sm-full" @click="handleReset">
          Nhập yêu cầu khác
        </button>
      </div>
    </div>

    <form v-else class="quick-form" novalidate @submit.prevent="handleSubmit">
      <div class="field-grid">
        <div class="field">
          <label for="qb-name">Họ và tên <span>*</span></label>
          <input
            id="qb-name"
            v-model="fullName"
            type="text"
            placeholder="Ví dụ: Lê Văn An"
            :aria-invalid="Boolean(errors.fullName)"
            :aria-describedby="errors.fullName ? 'qb-name-err' : undefined"
            @input="clearFieldError('fullName')"
          />
          <p v-if="errors.fullName" id="qb-name-err" class="field-error" role="alert">{{ errors.fullName }}</p>
        </div>

        <div class="field">
          <label for="qb-phone">Số điện thoại <span>*</span></label>
          <input
            id="qb-phone"
            v-model="phone"
            type="tel"
            placeholder="0901234567"
            :aria-invalid="Boolean(errors.phone)"
            :aria-describedby="errors.phone ? 'qb-phone-err' : undefined"
            @input="clearFieldError('phone')"
          />
          <p v-if="errors.phone" id="qb-phone-err" class="field-error" role="alert">{{ errors.phone }}</p>
        </div>

        <div class="field">
          <label for="qb-spec">Chuyên khoa <span>*</span></label>
          <select
            id="qb-spec"
            v-model="specialtyId"
            :aria-invalid="Boolean(errors.specialtyId)"
            :aria-describedby="errors.specialtyId ? 'qb-spec-err' : undefined"
            @change="clearFieldError('specialtyId')"
          >
            <option value="">Chọn chuyên khoa</option>
            <option v-for="s in specialties" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
          <p v-if="errors.specialtyId" id="qb-spec-err" class="field-error" role="alert">{{ errors.specialtyId }}</p>
        </div>

        <div class="field">
          <label for="qb-date">Ngày khám dự kiến <span>*</span></label>
          <input
            id="qb-date"
            v-model="preferredDate"
            type="date"
            :min="todayStr"
            :aria-invalid="Boolean(errors.preferredDate)"
            :aria-describedby="errors.preferredDate ? 'qb-date-err' : undefined"
            @change="clearFieldError('preferredDate')"
          />
          <p v-if="errors.preferredDate" id="qb-date-err" class="field-error" role="alert">{{ errors.preferredDate }}</p>
        </div>
      </div>

      <div class="field">
        <label for="qb-note">Triệu chứng / ghi chú (không bắt buộc)</label>
        <input
          id="qb-note"
          v-model="note"
          type="text"
          placeholder="Mô tả ngắn lý do khám..."
        />
      </div>

      <div v-if="submitError" class="submit-error-banner" role="alert">{{ submitError }}</div>

      <button type="submit" class="btn btn-amber btn-submit" :disabled="submitting">
        {{ submitting ? 'Đang gửi yêu cầu...' : 'Gửi yêu cầu đặt khám nhanh' }}
      </button>

      <p class="form-footnote">
        Yêu cầu sẽ được gửi tới bộ phận Quản trị MedBooking để liên hệ xác nhận lịch khám.
      </p>
    </form>
  </div>
</template>

<style scoped>
.quick-form-card {
  background: linear-gradient(155deg, var(--primary) 0%, var(--primary-dark) 100%);
  color: #ffffff;
  border-radius: var(--radius-xl);
  padding: 1.85rem;
  box-shadow: var(--shadow-lg);
  height: 100%;
  display: flex;
  flex-direction: column;
}

.quick-form-head {
  text-align: center;
  margin-bottom: 1.25rem;
}

.quick-badge-row {
  margin-bottom: 0.6rem;
}

.quick-demo-pill {
  display: inline-block;
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.03em;
  text-transform: uppercase;
  padding: 0.22rem 0.65rem;
  border-radius: 9999px;
  background: rgba(255, 255, 255, 0.16);
  color: #e0f2fe;
  border: 1px solid rgba(255, 255, 255, 0.24);
}

.quick-form-head h2 {
  font-size: 1.4rem;
  font-weight: 800;
  margin-bottom: 0.35rem;
}

.quick-form-head p {
  font-size: 0.9rem;
  color: #cfe3fb;
}

.quick-form {
  display: flex;
  flex-direction: column;
  gap: 0.95rem;
}

.field-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.85rem;
}

.field label {
  display: block;
  font-size: 0.82rem;
  font-weight: 700;
  color: #e0f2fe;
  margin-bottom: 0.35rem;
}

.field label span {
  color: #fde68a;
}

.field input,
.field select {
  width: 100%;
  min-height: 44px;
  padding: 0.55rem 0.85rem;
  border-radius: 10px;
  border: 1.5px solid rgba(255, 255, 255, 0.25);
  background: #ffffff;
  color: var(--text-primary);
  font-size: 0.92rem;
  outline: none;
  transition: border-color var(--dur-fast) ease, box-shadow var(--dur-fast) ease;
}

.field input:focus,
.field select:focus {
  border-color: var(--cta-amber);
  box-shadow: 0 0 0 3px rgba(245, 158, 11, 0.3);
}

.field input[aria-invalid="true"],
.field select[aria-invalid="true"] {
  border-color: #fca5a5;
  background: #fff5f5;
}

.field-error {
  margin-top: 0.3rem;
  font-size: 0.78rem;
  font-weight: 600;
  color: #fecaca;
}

.submit-error-banner {
  background: rgba(254, 226, 226, 0.95);
  color: #991b1b;
  border-radius: 10px;
  padding: 0.65rem 0.85rem;
  font-size: 0.84rem;
  font-weight: 700;
}

.btn-submit {
  width: 100%;
  min-height: 48px;
  font-size: 0.98rem;
  margin-top: 0.25rem;
}

.form-footnote {
  text-align: center;
  font-size: 0.78rem;
  color: #bfdbfe;
}

.quick-success {
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.26);
  border-radius: var(--radius-lg);
  padding: 1.25rem;
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
  margin-top: 0.5rem;
}

.success-title {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-weight: 800;
  font-size: 1.02rem;
  color: #bbf7d0;
}

.success-detail {
  font-size: 0.9rem;
  color: #e0f2fe;
  line-height: 1.55;
}

.success-actions {
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.btn-sm-full {
  width: 100%;
  min-height: 42px;
  font-size: 0.9rem;
}

.btn-outline-light {
  background: transparent;
  border: 1.5px solid rgba(255, 255, 255, 0.45);
  color: #ffffff;
}

.btn-outline-light:hover {
  background: rgba(255, 255, 255, 0.14);
}

@media (max-width: 560px) {
  .quick-form-card {
    padding: 1.35rem;
  }
  .field-grid {
    grid-template-columns: 1fr;
  }
}
</style>
