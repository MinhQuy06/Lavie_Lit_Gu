<script setup>
import { ref, computed, onMounted } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { useAuthStore } from '../stores/auth';
import { useContainer } from '../core/container';

const { facade } = useContainer();
const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

const doctor = ref(null);
const allSchedules = ref([]);
const daySchedules = ref([]);
const specialtyServices = ref([]);
const reviewSummary = ref({ averageRating: null, reviewCount: 0, reviews: [] });
const selectedSchedule = ref(null);
const symptoms = ref('');

const loading = ref(true);
const loadError = ref('');
const loadingSchedules = ref(false);
const submitting = ref(false);
const errorMsg = ref('');

const todayDate = computed(() => {
  const t = new Date();
  const y = t.getFullYear();
  const m = String(t.getMonth() + 1).padStart(2, '0');
  const d = String(t.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
});

const selectedDate = ref(todayDate.value);

const quickSymptomTags = ['Khám định kỳ', 'Tái khám', 'Tư vấn kết quả', 'Triệu chứng mới xuất hiện'];

const addQuickSymptom = (tag) => {
  const current = symptoms.value.trim();
  if (!current) {
    symptoms.value = tag;
  } else if (!current.toLowerCase().includes(tag.toLowerCase())) {
    symptoms.value = `${current}; ${tag}`;
  }
};

const doctorInitials = computed(() => {
  const parts = (doctor.value?.fullName || 'BS').trim().split(/\s+/);
  return parts.slice(-2).map((p) => p.charAt(0).toUpperCase()).join('') || 'BS';
});

const expertiseTags = computed(() =>
  doctor.value?.expertise
    ? String(doctor.value.expertise).split(';').map((s) => s.trim()).filter(Boolean)
    : []
);

const addDaysIso = (baseIso, days) => {
  const [y, m, d] = baseIso.split('-').map(Number);
  const dt = new Date(y, m - 1, d);
  dt.setDate(dt.getDate() + days);
  const ny = dt.getFullYear();
  const nm = String(dt.getMonth() + 1).padStart(2, '0');
  const nd = String(dt.getDate()).padStart(2, '0');
  return `${ny}-${nm}-${nd}`;
};

const getWeekdayShort = (iso) => {
  const [y, m, d] = iso.split('-').map(Number);
  const day = new Date(y, m - 1, d).getDay();
  return ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'][day];
};

const availableDatesMap = computed(() => {
  const map = {};
  for (const s of allSchedules.value) {
    if (!s.workDate) continue;
    if (!map[s.workDate]) map[s.workDate] = { total: 0, open: 0 };
    map[s.workDate].total += 1;
    if (s.isAvailable && (s.maxPatients - s.bookedPatients) > 0) {
      map[s.workDate].open += 1;
    }
  }
  return map;
});

const quickDateOptions = computed(() => {
  const base = todayDate.value;
  return Array.from({ length: 7 }, (_, i) => {
    const iso = addDaysIso(base, i);
    const [, m, d] = iso.split('-');
    const info = availableDatesMap.value[iso];
    return {
      iso,
      labelTop: i === 0 ? 'Hôm nay' : i === 1 ? 'Ngày mai' : getWeekdayShort(iso),
      labelDate: `${d}/${m}`,
      openCount: info?.open || 0,
      totalCount: info?.total || 0
    };
  });
});

const upcomingDates = computed(() => {
  return Object.keys(availableDatesMap.value)
    .filter((d) => d >= todayDate.value && availableDatesMap.value[d].open > 0)
    .sort();
});

const pastSampleSchedules = computed(() => {
  return allSchedules.value
    .filter((s) => s.workDate && s.workDate < todayDate.value)
    .slice(-4)
    .reverse();
});

const refundInfo = computed(() => {
  const fee = Number(doctor.value?.consultationFee);
  if (!Number.isFinite(fee) || fee <= 0) return null;
  const earlyCard = Math.max(0, fee - 10000);
  const lateCash = Math.round(fee * 0.7);
  const lateCard = Math.max(0, lateCash - 10000);
  return {
    earlyCash: formatPrice(fee),
    earlyCard: formatPrice(earlyCard),
    lateCash: formatPrice(lateCash),
    lateCard: formatPrice(lateCard)
  };
});

const fetchSchedulesForDate = async () => {
  if (!doctor.value) return;
  loadingSchedules.value = true;
  selectedSchedule.value = null;
  errorMsg.value = '';
  try {
    daySchedules.value = await facade.listSchedules(doctor.value.userId, selectedDate.value);
  } catch (err) {
    console.error(err);
    daySchedules.value = [];
    errorMsg.value = 'Không tải được khung giờ của ngày đã chọn.';
  } finally {
    loadingSchedules.value = false;
  }
};

const pickDate = async (iso) => {
  selectedDate.value = iso;
  await fetchSchedulesForDate();
};

onMounted(async () => {
  try {
    const [doc, scheds, rev] = await Promise.all([
      facade.getDoctor(route.params.id),
      facade.listSchedules(route.params.id).catch(() => []),
      typeof facade.listDoctorReviews === 'function'
        ? facade.listDoctorReviews(route.params.id).catch(() => ({ averageRating: null, reviewCount: 0, reviews: [] }))
        : Promise.resolve({ averageRating: null, reviewCount: 0, reviews: [] })
    ]);
    doctor.value = doc;
    allSchedules.value = Array.isArray(scheds) ? scheds : [];
    reviewSummary.value = rev || { averageRating: null, reviewCount: 0, reviews: [] };

    if (doc?.specialtyId && typeof facade.listServices === 'function') {
      specialtyServices.value = await facade.listServices(doc.specialtyId).catch(() => []);
    }

    // Nếu hôm nay không có ca nhưng có ngày sắp tới còn chỗ -> tự chuyển sang ngày gần nhất để đỡ trống!
    if (!availableDatesMap.value[todayDate.value]?.open && upcomingDates.value.length > 0) {
      selectedDate.value = upcomingDates.value[0];
    }

    await fetchSchedulesForDate();
  } catch (err) {
    console.error(err);
    loadError.value = 'Không tải được hồ sơ bác sĩ. Vui lòng quay lại trang chủ và thử lại.';
  } finally {
    loading.value = false;
  }
});

const selectSchedule = (sched) => {
  selectedSchedule.value = sched;
  errorMsg.value = '';
};

const handleBook = async () => {
  if (!authStore.isAuthenticated) {
    router.push('/auth');
    return;
  }
  if (!selectedSchedule.value) {
    errorMsg.value = 'Vui lòng chọn một khung giờ khám còn trống ở Bước 2.';
    return;
  }

  submitting.value = true;
  errorMsg.value = '';

  try {
    await facade.bookAppointment({
      patientId: authStore.user.userId,
      doctorId: doctor.value.userId,
      scheduleId: selectedSchedule.value.id,
      symptoms: symptoms.value.trim()
    });
    router.push('/profile');
  } catch (err) {
    errorMsg.value = err.message || 'Đặt lịch không thành công. Vui lòng thử lại.';
  } finally {
    submitting.value = false;
  }
};

const formatDateDisplay = (dateStr) => {
  if (!dateStr) return '';
  const parts = String(dateStr).split('-');
  return parts.length === 3 ? `${parts[2]}/${parts[1]}/${parts[0]}` : dateStr;
};

const formatTimeShort = (t) => (t ? String(t).slice(0, 5) : '');

const formatPrice = (price) => {
  if (price === undefined || price === null) return '0đ';
  return `${new Intl.NumberFormat('vi-VN').format(price)}đ`;
};

const isSessionMorning = (startTime = '') => {
  const hour = Number(String(startTime).split(':')[0]);
  return Number.isFinite(hour) && hour < 12;
};
</script>

<template>
  <div class="detail-shell">
    <div v-if="loading" class="container state-box">
      <p>Đang tải hồ sơ và lịch khám của bác sĩ...</p>
    </div>

    <div v-else-if="loadError || !doctor" class="container state-box">
      <h2>Không tìm thấy thông tin bác sĩ</h2>
      <p>{{ loadError || 'Vui lòng quay lại trang chủ để chọn bác sĩ khác.' }}</p>
      <router-link to="/" class="btn btn-primary" style="margin-top: 1rem;">← Quay lại trang chủ</router-link>
    </div>

    <div v-else class="container detail-page">
      <!-- Breadcrumb -->
      <nav class="breadcrumb" aria-label="Đường dẫn trang">
        <router-link to="/" class="back-btn">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">
            <path d="M15 18l-6-6 6-6" />
          </svg>
          Quay lại
        </router-link>
        <span class="crumb-sep">/</span>
        <router-link to="/#chuyen-khoa" class="crumb-link">{{ doctor.specialtyName }}</router-link>
        <span class="crumb-sep">/</span>
        <span class="crumb-current">{{ doctor.fullName }}</span>
      </nav>

      <!-- Hero hồ sơ bác sĩ -->
      <section class="card doc-hero">
        <div class="doc-avatar" aria-hidden="true">{{ doctorInitials }}</div>

        <div class="doc-hero-main">
          <div class="doc-badges">
            <span class="specialty-badge">{{ doctor.specialtyName }}</span>
            <span class="exp-badge">{{ doctor.experienceYears }} năm kinh nghiệm</span>
            <span v-if="doctor.roomNumber" class="exp-badge">{{ doctor.roomNumber }}</span>
            <span v-if="reviewSummary.reviewCount > 0" class="rating-hero-badge">
              ★ {{ reviewSummary.averageRating }} ({{ reviewSummary.reviewCount }} đánh giá)
            </span>
          </div>
          <h1 class="doc-name">{{ doctor.fullName }}</h1>
          <p v-if="doctor.position" class="doc-position">{{ doctor.position }}</p>
          <p class="doc-bio">{{ doctor.bio || 'Chưa cập nhật mô tả chi tiết cho bác sĩ.' }}</p>

          <div v-if="expertiseTags.length" class="expertise-row">
            <span v-for="tag in expertiseTags" :key="tag" class="expertise-tag">{{ tag }}</span>
          </div>

          <div class="doc-highlights">
            <div class="hl-item">
              <span>Phí khám cố định</span>
              <strong class="hl-fee">{{ formatPrice(doctor.consultationFee) }}</strong>
            </div>
            <div class="hl-item">
              <span>Ngôn ngữ tư vấn</span>
              <strong>{{ doctor.languages || 'Tiếng Việt' }}</strong>
            </div>
            <div class="hl-item">
              <span>Hình thức thanh toán</span>
              <strong>Tiền mặt / Thẻ Stripe</strong>
            </div>
            <div class="hl-item">
              <span>Giữ suất chờ trả</span>
              <strong>Tối đa 15 phút</strong>
            </div>
          </div>
        </div>
      </section>

      <!-- Hồ sơ chi tiết + Dịch vụ + Đánh giá xác thực -->
      <section v-if="doctor.education || doctor.workHistory || specialtyServices.length" class="profile-extra-grid">
        <div v-if="doctor.education || doctor.workHistory" class="card extra-card">
          <h2>Hồ sơ chuyên môn</h2>
          <div v-if="doctor.education" class="extra-block">
            <span class="extra-label">Đào tạo / học vị</span>
            <p>{{ doctor.education }}</p>
          </div>
          <div v-if="doctor.workHistory" class="extra-block">
            <span class="extra-label">Quá trình công tác</span>
            <p>{{ doctor.workHistory }}</p>
          </div>
        </div>

        <div v-if="specialtyServices.length" class="card extra-card">
          <h2>Dịch vụ khám khoa {{ doctor.specialtyName }}</h2>
          <div class="service-rows">
            <div v-for="sv in specialtyServices" :key="sv.id" class="service-row">
              <div>
                <strong>{{ sv.name }}</strong>
                <p>{{ sv.description }}</p>
              </div>
              <div class="service-fee">
                <strong>{{ formatPrice(sv.referenceFee) }}</strong>
                <small>{{ sv.durationMinutes }} phút</small>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- Bố cục 2 cột: Đặt lịch (trái) + Tóm tắt (phải) -->
      <div class="booking-grid">
        <div class="booking-steps">
          <!-- Bước 1: Chọn ngày -->
          <section class="card step-card">
            <div class="step-head">
              <span class="step-num">1</span>
              <div>
                <h2>Chọn ngày khám</h2>
                <p>Chấm xanh báo hiệu ngày bác sĩ có ca khám còn suất trống.</p>
              </div>
            </div>

            <div class="quick-days" role="group" aria-label="Chọn nhanh 7 ngày tới">
              <button
                v-for="day in quickDateOptions"
                :key="day.iso"
                type="button"
                class="day-chip"
                :class="{ active: selectedDate === day.iso, 'has-slots': day.openCount > 0 }"
                @click="pickDate(day.iso)"
              >
                <span class="day-top">{{ day.labelTop }}</span>
                <strong class="day-date">{{ day.labelDate }}</strong>
                <span class="day-status">
                  <template v-if="day.openCount > 0">● {{ day.openCount }} ca trống</template>
                  <template v-else>Chưa mở</template>
                </span>
              </button>
            </div>

            <div class="date-custom">
              <label for="custom-date">Hoặc chọn ngày khác:</label>
              <input
                id="custom-date"
                v-model="selectedDate"
                type="date"
                :min="todayDate"
                class="date-input"
                @change="fetchSchedulesForDate"
              />
              <span class="date-picked">Đang xem: <strong>{{ formatDateDisplay(selectedDate) }}</strong></span>
            </div>

            <div v-if="upcomingDates.length" class="upcoming-hint">
              Ngày sắp tới có ca còn trống:
              <button
                v-for="d in upcomingDates.slice(0, 4)"
                :key="d"
                type="button"
                class="hint-pill"
                @click="pickDate(d)"
              >
                {{ formatDateDisplay(d) }}
              </button>
            </div>
          </section>

          <!-- Bước 2: Chọn khung giờ -->
          <section class="card step-card">
            <div class="step-head">
              <span class="step-num">2</span>
              <div>
                <h2>Chọn khung giờ khám</h2>
                <p>Ngày đang chọn: <strong>{{ formatDateDisplay(selectedDate) }}</strong></p>
              </div>
            </div>

            <div v-if="loadingSchedules" class="inline-state">Đang tải danh sách khung giờ...</div>

            <div v-else-if="daySchedules.length > 0" class="slots-grid">
              <button
                v-for="s in daySchedules"
                :key="s.id"
                type="button"
                class="slot-tile"
                :class="{
                  selected: selectedSchedule?.id === s.id,
                  disabled: !s.isAvailable || (s.maxPatients - s.bookedPatients) <= 0
                }"
                :disabled="!s.isAvailable || (s.maxPatients - s.bookedPatients) <= 0"
                @click="selectSchedule(s)"
              >
                <span class="slot-period">{{ isSessionMorning(s.startTime) ? 'Buổi sáng' : 'Buổi chiều' }}</span>
                <strong class="slot-time">{{ formatTimeShort(s.startTime) }} – {{ formatTimeShort(s.endTime) }}</strong>
                <span
                  class="slot-left"
                  :class="s.isAvailable && (s.maxPatients - s.bookedPatients) > 0 ? 'left-ok' : 'left-full'"
                >
                  {{
                    s.isAvailable && (s.maxPatients - s.bookedPatients) > 0
                      ? `Còn ${s.maxPatients - s.bookedPatients}/${s.maxPatients} suất`
                      : 'Đã hết chỗ'
                  }}
                </span>
              </button>
            </div>

            <div v-else class="empty-schedule-box">
              <div class="empty-title">Bác sĩ chưa có ca khám ngày {{ formatDateDisplay(selectedDate) }}</div>
              <p v-if="upcomingDates.length" class="empty-desc">
                Bạn có thể bấm vào ngày có chấm xanh ở Bước 1 để xem các ca còn trống.
              </p>
              <template v-else>
                <p class="empty-desc">
                  Hiện chưa có ca khám nào từ hôm nay trở đi trong cơ sở dữ liệu. Vui lòng chọn bác sĩ khác hoặc để Bác sĩ tạo ca làm việc mới trên cổng quản lý lịch khám.
                </p>
                <div v-if="pastSampleSchedules.length" class="past-samples">
                  <span class="past-samples-label">Các ca mẫu cũ trong DB (đã qua ngày):</span>
                  <div class="past-chips">
                    <span v-for="ps in pastSampleSchedules" :key="ps.id" class="past-chip">
                      {{ formatDateDisplay(ps.workDate) }} · {{ formatTimeShort(ps.startTime) }}–{{ formatTimeShort(ps.endTime) }}
                    </span>
                  </div>
                </div>
              </template>
            </div>
          </section>

          <!-- Bước 3: Triệu chứng / ghi chú -->
          <section class="card step-card">
            <div class="step-head">
              <span class="step-num">3</span>
              <div>
                <h2>Ghi chú triệu chứng <span class="opt-tag">Không bắt buộc</span></h2>
                <p>Giúp bác sĩ nắm trước lý do khám của bạn.</p>
              </div>
            </div>

            <div class="symptom-tags">
              <button
                v-for="tag in quickSymptomTags"
                :key="tag"
                type="button"
                class="tag-btn"
                @click="addQuickSymptom(tag)"
              >
                + {{ tag }}
              </button>
            </div>

            <textarea
              v-model="symptoms"
              rows="3"
              class="symptom-input"
              placeholder="Ví dụ: Đau tức ngực nhẹ khi vận động, muốn kiểm tra huyết áp..."
              aria-label="Mô tả triệu chứng hoặc lý do khám"
            ></textarea>
          </section>
        </div>

        <!-- Cột phải: Phiếu tóm tắt sticky -->
        <aside class="booking-aside">
          <div class="card summary-card">
            <h3>Tóm tắt lịch khám</h3>

            <dl class="summary-list">
              <div>
                <dt>Bác sĩ</dt>
                <dd>{{ doctor.fullName }}</dd>
              </div>
              <div>
                <dt>Chuyên khoa</dt>
                <dd>{{ doctor.specialtyName }}</dd>
              </div>
              <div>
                <dt>Ngày khám</dt>
                <dd>{{ formatDateDisplay(selectedDate) }}</dd>
              </div>
              <div>
                <dt>Khung giờ</dt>
                <dd :class="{ 'text-muted': !selectedSchedule }">
                  {{
                    selectedSchedule
                      ? `${formatTimeShort(selectedSchedule.startTime)} – ${formatTimeShort(selectedSchedule.endTime)}`
                      : 'Chưa chọn ca'
                  }}
                </dd>
              </div>
              <div class="summary-total">
                <dt>Phí khám</dt>
                <dd>{{ formatPrice(doctor.consultationFee) }}</dd>
              </div>
            </dl>

            <div v-if="!authStore.isAuthenticated" class="auth-notice">
              Bạn chưa đăng nhập. Bấm nút bên dưới để đăng nhập bằng Email trước khi xác nhận giữ suất.
            </div>

            <div v-if="errorMsg" class="error-banner" role="alert">{{ errorMsg }}</div>

            <button
              type="button"
              class="btn btn-primary btn-book-main"
              :disabled="submitting || (authStore.isAuthenticated && !selectedSchedule)"
              @click="handleBook"
            >
              <template v-if="submitting">Đang xử lý đặt lịch...</template>
              <template v-else-if="!authStore.isAuthenticated">Đăng nhập để đặt lịch</template>
              <template v-else-if="!selectedSchedule">Hãy chọn khung giờ ở Bước 2</template>
              <template v-else>Xác nhận đặt lịch khám</template>
            </button>

            <p class="hold-note">
              Đơn chờ thanh toán được giữ suất tối đa <strong>15 phút</strong>. Hỗ trợ tiền mặt tại quầy hoặc thẻ Stripe.
            </p>
          </div>

          <div v-if="refundInfo" class="card refund-card">
            <h4>Quy định hủy &amp; hoàn tiền</h4>
            <ul>
              <li>
                <span class="dot dot-ok"></span>
                <span><strong>Trước ≥ 24h:</strong> Hoàn {{ refundInfo.earlyCash }} (thẻ Stripe: {{ refundInfo.earlyCard }})</span>
              </li>
              <li>
                <span class="dot dot-warn"></span>
                <span><strong>2h – &lt; 24h:</strong> Hoàn {{ refundInfo.lateCash }} (thẻ Stripe: {{ refundInfo.lateCard }})</span>
              </li>
              <li>
                <span class="dot dot-no"></span>
                <span><strong>Dưới 2h / quá giờ:</strong> Không hỗ trợ hủy trực tuyến</span>
              </li>
            </ul>
          </div>
        </aside>
      </div>
      <!-- Đánh giá xác thực từ bệnh nhân đã khám hoàn thành -->
      <section class="card reviews-section">
        <div class="reviews-head">
          <div>
            <h2>Đánh giá xác thực từ bệnh nhân</h2>
            <p>Chỉ bệnh nhân có lịch khám ở trạng thái <strong>Hoàn thành</strong> mới được gửi đánh giá.</p>
          </div>
          <div v-if="reviewSummary.reviewCount > 0" class="review-score-box">
            <strong>★ {{ reviewSummary.averageRating }}</strong>
            <span>{{ reviewSummary.reviewCount }} lượt đánh giá</span>
          </div>
        </div>

        <div v-if="reviewSummary.reviews?.length" class="review-list">
          <article v-for="rv in reviewSummary.reviews" :key="rv.id" class="review-item">
            <div class="review-top">
              <strong>{{ rv.patientName }}</strong>
              <span class="review-stars">{{ '★'.repeat(rv.rating) }}{{ '☆'.repeat(5 - rv.rating) }}</span>
            </div>
            <p v-if="rv.comment">{{ rv.comment }}</p>
            <p v-else class="text-muted">Người bệnh không để lại nhận xét bằng chữ.</p>
          </article>
        </div>
        <div v-else class="empty-schedule-box">
          <div class="empty-title">Chưa có đánh giá xác thực</div>
          <p class="empty-desc">Hệ thống không hiển thị đánh giá giả. Sau khi hoàn thành buổi khám, bệnh nhân có thể đánh giá trực tiếp tại trang <strong>Hồ sơ của tôi</strong>.</p>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.detail-shell {
  background: var(--bg-main);
  min-height: 70vh;
}

.detail-page {
  padding: 1.75rem 1.25rem 4rem;
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.state-box {
  padding: 5rem 1.25rem;
  text-align: center;
  color: var(--text-secondary);
}

/* Breadcrumb */
.breadcrumb {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  flex-wrap: wrap;
  font-size: 0.88rem;
  color: var(--text-secondary);
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
  padding: 0.35rem 0.75rem;
  border-radius: 9px;
  border: 1px solid var(--border-color);
  background: #ffffff;
  color: var(--primary-dark);
  font-weight: 700;
  text-decoration: none;
  transition: border-color var(--dur-fast) ease, color var(--dur-fast) ease;
}

.back-btn:hover {
  border-color: var(--primary);
  color: var(--primary);
}

.crumb-sep {
  color: #94a3b8;
}

.crumb-link {
  color: var(--text-secondary);
  text-decoration: none;
}

.crumb-link:hover {
  color: var(--primary);
  text-decoration: underline;
}

.crumb-current {
  color: var(--primary-dark);
  font-weight: 700;
}

/* Hero doctor card */
.doc-hero {
  display: flex;
  gap: 1.75rem;
  align-items: center;
  background: linear-gradient(135deg, #ffffff 0%, #f0f6fd 100%);
  border-top: 4px solid var(--primary);
  padding: 1.75rem 2rem;
}

.doc-avatar {
  width: 96px;
  height: 96px;
  border-radius: 50%;
  background: linear-gradient(145deg, var(--primary), #1d74d6);
  color: #ffffff;
  font-size: 2rem;
  font-weight: 800;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  box-shadow: 0 10px 24px rgba(11, 87, 164, 0.22);
}

.doc-hero-main {
  flex: 1;
  min-width: 0;
}

.doc-badges {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 0.5rem;
}

.specialty-badge {
  font-size: 0.78rem;
  font-weight: 700;
  color: var(--primary);
  background: var(--primary-light);
  padding: 0.25rem 0.75rem;
  border-radius: 9999px;
}

.exp-badge {
  font-size: 0.78rem;
  font-weight: 700;
  color: var(--text-secondary);
  background: #ffffff;
  border: 1px solid var(--border-color);
  padding: 0.25rem 0.75rem;
  border-radius: 9999px;
}

.doc-name {
  font-size: clamp(1.4rem, 2.5vw, 1.85rem);
  font-weight: 800;
  color: var(--primary-dark);
  margin-bottom: 0.35rem;
}

.doc-position {
  font-size: 0.92rem;
  font-weight: 700;
  color: var(--primary);
  margin-bottom: 0.35rem;
}

.rating-hero-badge {
  font-size: 0.78rem;
  font-weight: 700;
  color: #92400e;
  background: #fef3c7;
  border: 1px solid #fde68a;
  padding: 0.25rem 0.75rem;
  border-radius: 9999px;
}

.expertise-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
  margin-top: 0.85rem;
}

.expertise-tag {
  font-size: 0.78rem;
  font-weight: 700;
  color: var(--primary);
  background: #ffffff;
  border: 1px solid #b7d3f2;
  padding: 0.24rem 0.7rem;
  border-radius: 9999px;
}

.profile-extra-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 1.25rem;
}

.extra-card h2,
.reviews-section h2 {
  font-size: 1.12rem;
  font-weight: 800;
  color: var(--primary-dark);
  margin-bottom: 0.85rem;
}

.extra-block {
  margin-bottom: 0.85rem;
}

.extra-block:last-child {
  margin-bottom: 0;
}

.extra-label {
  display: block;
  font-size: 0.76rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.03em;
  color: var(--primary);
  margin-bottom: 0.2rem;
}

.extra-block p {
  font-size: 0.92rem;
  color: var(--text-primary);
}

.service-rows {
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
}

.service-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1rem;
  padding: 0.75rem 0.9rem;
  border-radius: 12px;
  background: var(--primary-soft);
  border: 1px solid var(--border-color);
}

.service-row strong {
  font-size: 0.9rem;
  color: var(--primary-dark);
}

.service-row p {
  font-size: 0.8rem;
  color: var(--text-secondary);
  margin-top: 0.15rem;
}

.service-fee {
  text-align: right;
  white-space: nowrap;
}

.service-fee strong {
  color: var(--primary);
  display: block;
}

.service-fee small {
  font-size: 0.75rem;
  color: var(--text-secondary);
}

.reviews-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1rem;
  flex-wrap: wrap;
  margin-bottom: 1rem;
}

.reviews-head p {
  font-size: 0.86rem;
  color: var(--text-secondary);
}

.review-score-box {
  background: #fef3c7;
  border: 1px solid #fde68a;
  color: #92400e;
  border-radius: 12px;
  padding: 0.55rem 0.95rem;
  text-align: center;
}

.review-score-box strong {
  display: block;
  font-size: 1.2rem;
}

.review-score-box span {
  font-size: 0.76rem;
  font-weight: 600;
}

.review-list {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.review-item {
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 0.95rem 1rem;
  background: #fafcff;
}

.review-top {
  display: flex;
  justify-content: space-between;
  gap: 0.5rem;
  margin-bottom: 0.35rem;
}

.review-stars {
  color: #d97706;
  font-weight: 700;
  letter-spacing: 0.05em;
}

.doc-bio {
  color: var(--text-secondary);
  font-size: 0.95rem;
  max-width: 680px;
}

.doc-highlights {
  display: flex;
  flex-wrap: wrap;
  gap: 1.25rem 2rem;
  margin-top: 1.15rem;
  padding-top: 1rem;
  border-top: 1px solid var(--border-color);
}

.hl-item span {
  display: block;
  font-size: 0.76rem;
  color: var(--text-secondary);
}

.hl-item strong {
  font-size: 0.96rem;
  color: var(--primary-dark);
}

.hl-fee {
  color: var(--primary) !important;
  font-size: 1.15rem !important;
  font-weight: 800;
}

/* 2-col Booking layout */
.booking-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(300px, 0.85fr);
  gap: 1.5rem;
  align-items: start;
}

.booking-steps {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.step-card {
  padding: 1.5rem;
}

.step-head {
  display: flex;
  align-items: flex-start;
  gap: 0.85rem;
  margin-bottom: 1.15rem;
}

.step-num {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--primary);
  color: #ffffff;
  font-weight: 800;
  font-size: 0.92rem;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.step-head h2 {
  font-size: 1.12rem;
  font-weight: 800;
  color: var(--primary-dark);
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
}

.step-head p {
  font-size: 0.86rem;
  color: var(--text-secondary);
  margin-top: 0.15rem;
}

.opt-tag {
  font-size: 0.72rem;
  font-weight: 600;
  color: var(--text-secondary);
  background: var(--primary-soft);
  border: 1px solid var(--border-color);
  padding: 0.12rem 0.55rem;
  border-radius: 9999px;
}

/* Quick 7-day strip */
.quick-days {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 0.5rem;
  margin-bottom: 1rem;
}

.day-chip {
  padding: 0.65rem 0.35rem;
  border-radius: 12px;
  border: 1.5px solid var(--border-color);
  background: #ffffff;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.18rem;
  transition: all var(--dur-fast) ease;
}

.day-chip:hover {
  border-color: var(--primary);
  background: var(--primary-soft);
}

.day-chip.active {
  background: var(--primary);
  border-color: var(--primary);
  color: #ffffff;
}

.day-top {
  font-size: 0.72rem;
  font-weight: 600;
  color: var(--text-secondary);
}

.day-chip.active .day-top {
  color: #dbeafe;
}

.day-date {
  font-size: 0.9rem;
}

.day-status {
  font-size: 0.68rem;
  font-weight: 700;
  color: #94a3b8;
  white-space: nowrap;
}

.day-chip.has-slots .day-status {
  color: #15803d;
}

.day-chip.active .day-status {
  color: #bbf7d0;
}

.date-custom {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  flex-wrap: wrap;
  padding-top: 0.85rem;
  border-top: 1px dashed var(--border-color);
  font-size: 0.88rem;
  color: var(--text-secondary);
}

.date-input {
  min-height: 40px;
  padding: 0.4rem 0.8rem;
  border: 1.5px solid var(--border-color);
  border-radius: 10px;
  background: #ffffff;
  outline: none;
}

.date-input:focus {
  border-color: var(--primary);
}

.date-picked strong {
  color: var(--primary-dark);
}

.upcoming-hint {
  margin-top: 0.75rem;
  display: flex;
  align-items: center;
  gap: 0.45rem;
  flex-wrap: wrap;
  font-size: 0.84rem;
  color: var(--text-secondary);
}

.hint-pill {
  padding: 0.25rem 0.65rem;
  border-radius: 9999px;
  border: 1px solid #86efac;
  background: #f0fdf4;
  color: #166534;
  font-size: 0.8rem;
  font-weight: 700;
  cursor: pointer;
}

/* Time slots */
.inline-state {
  padding: 1.25rem;
  text-align: center;
  color: var(--text-secondary);
  font-size: 0.92rem;
}

.slots-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0.75rem;
}

.slot-tile {
  padding: 0.95rem 0.85rem;
  border-radius: 14px;
  border: 1.5px solid var(--border-color);
  background: #ffffff;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0.25rem;
  text-align: left;
  transition: all var(--dur-fast) ease;
}

.slot-tile:hover:not(:disabled) {
  border-color: var(--primary);
  background: var(--primary-soft);
  transform: translateY(-2px);
}

.slot-tile.selected {
  border-color: var(--primary);
  background: var(--primary-light);
  box-shadow: 0 0 0 2px rgba(11, 87, 164, 0.2);
}

.slot-tile.disabled {
  opacity: 0.52;
  cursor: not-allowed;
}

.slot-period {
  font-size: 0.72rem;
  font-weight: 700;
  text-transform: uppercase;
  color: var(--text-secondary);
}

.slot-time {
  font-size: 1.05rem;
  color: var(--primary-dark);
}

.slot-left {
  font-size: 0.78rem;
  font-weight: 700;
}

.left-ok { color: #166534; }
.left-full { color: #991b1b; }

.empty-schedule-box {
  background: var(--primary-soft);
  border: 1px dashed #b7d3f2;
  border-radius: 14px;
  padding: 1.25rem;
}

.empty-title {
  font-weight: 800;
  color: var(--primary-dark);
  margin-bottom: 0.35rem;
}

.empty-desc {
  font-size: 0.88rem;
  color: var(--text-secondary);
  line-height: 1.55;
}

.past-samples {
  margin-top: 0.9rem;
  padding-top: 0.85rem;
  border-top: 1px solid var(--border-color);
}

.past-samples-label {
  display: block;
  font-size: 0.78rem;
  font-weight: 700;
  color: var(--text-secondary);
  margin-bottom: 0.45rem;
}

.past-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
}

.past-chip {
  font-size: 0.78rem;
  font-weight: 600;
  padding: 0.25rem 0.65rem;
  border-radius: 8px;
  background: #ffffff;
  border: 1px solid var(--border-color);
  color: var(--text-secondary);
}

/* Symptom step */
.symptom-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 0.75rem;
}

.tag-btn {
  padding: 0.35rem 0.75rem;
  border-radius: 9999px;
  border: 1px solid var(--border-color);
  background: var(--primary-soft);
  color: var(--primary);
  font-size: 0.82rem;
  font-weight: 600;
  cursor: pointer;
  transition: background-color var(--dur-fast) ease, border-color var(--dur-fast) ease;
}

.tag-btn:hover {
  background: var(--primary-light);
  border-color: var(--primary);
}

.symptom-input {
  width: 100%;
  padding: 0.8rem 0.95rem;
  border: 1.5px solid var(--border-color);
  border-radius: 12px;
  outline: none;
  resize: vertical;
  font-size: 0.93rem;
}

.symptom-input:focus {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(14, 165, 233, 0.16);
}

/* Right sticky summary */
.booking-aside {
  position: sticky;
  top: 88px;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.summary-card {
  padding: 1.5rem;
  border-top: 4px solid var(--primary);
}

.summary-card h3 {
  font-size: 1.12rem;
  font-weight: 800;
  color: var(--primary-dark);
  margin-bottom: 1rem;
}

.summary-list {
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
  margin-bottom: 1.15rem;
}

.summary-list > div {
  display: flex;
  justify-content: space-between;
  gap: 0.75rem;
  font-size: 0.9rem;
}

.summary-list dt {
  color: var(--text-secondary);
}

.summary-list dd {
  font-weight: 700;
  color: var(--primary-dark);
  text-align: right;
}

.text-muted {
  color: #94a3b8 !important;
  font-weight: 600 !important;
}

.summary-total {
  padding-top: 0.75rem;
  margin-top: 0.25rem;
  border-top: 1px dashed var(--border-color);
  align-items: center;
}

.summary-total dd {
  font-size: 1.25rem;
  font-weight: 800;
  color: var(--primary);
}

.auth-notice {
  background: var(--primary-soft);
  border: 1px solid #bfdbfe;
  color: var(--primary-dark);
  border-radius: 10px;
  padding: 0.7rem 0.85rem;
  font-size: 0.82rem;
  margin-bottom: 0.9rem;
  line-height: 1.48;
}

.error-banner {
  background: var(--status-cancelled-bg);
  color: var(--status-cancelled-text);
  padding: 0.65rem 0.85rem;
  border-radius: 10px;
  font-size: 0.84rem;
  font-weight: 600;
  margin-bottom: 0.9rem;
}

.btn-book-main {
  width: 100%;
  min-height: 48px;
  font-size: 0.96rem;
}

.hold-note {
  margin-top: 0.75rem;
  font-size: 0.78rem;
  color: var(--text-secondary);
  text-align: center;
  line-height: 1.48;
}

.refund-card {
  padding: 1.25rem 1.35rem;
}

.refund-card h4 {
  font-size: 0.94rem;
  font-weight: 800;
  color: var(--primary-dark);
  margin-bottom: 0.75rem;
}

.refund-card ul {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  font-size: 0.83rem;
  color: var(--text-secondary);
}

.refund-card li {
  display: flex;
  align-items: flex-start;
  gap: 0.5rem;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-top: 0.4rem;
  flex-shrink: 0;
}

.dot-ok { background: #16a34a; }
.dot-warn { background: #d97706; }
.dot-no { background: #dc2626; }

@media (max-width: 1024px) {
  .booking-grid {
    grid-template-columns: 1fr;
  }
  .booking-aside {
    position: static;
  }
}

@media (max-width: 720px) {
  .doc-hero {
    flex-direction: column;
    align-items: flex-start;
    padding: 1.35rem;
  }
  .quick-days {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
  .slots-grid {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 480px) {
  .quick-days {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .slots-grid {
    grid-template-columns: 1fr;
  }
}
</style>
