<script setup>
import { ref, computed, watch } from 'vue';
import BaseModal from './BaseModal.vue';
import { BOOKING_STEPS } from '../data/homeContent';

const props = defineProps({
  facade: { type: Object, required: true },
  allDoctors: { type: Array, default: () => [] },
  specialty: { type: Object, default: null },
  doctor: { type: Object, default: null },
  equipment: { type: Object, default: null },
  news: { type: Object, default: null }
});

const emit = defineEmits([
  'close-specialty',
  'close-doctor',
  'close-equipment',
  'close-news',
  'filter-specialty',
  'go-doctor',
  'go-route',
  'scroll-to'
]);

const doctorSchedules = ref([]);
const loadingSchedules = ref(false);
const scheduleError = ref('');
const specialtyServices = ref([]);
const loadingServices = ref(false);

const splitTags = (raw) =>
  raw ? String(raw).split(';').map((s) => s.trim()).filter(Boolean) : [];

const formatPrice = (price) => {
  if (price === undefined || price === null) return 'Chưa cập nhật';
  return `${new Intl.NumberFormat('vi-VN').format(price)}đ`;
};

const formatDateVi = (iso) => {
  if (!iso) return '';
  const parts = String(iso).split('-');
  if (parts.length !== 3) return iso;
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
};

const formatTimeShort = (t) => (t ? String(t).slice(0, 5) : '');

const getInitials = (name = 'BS') =>
  name
    .trim()
    .split(/\s+/)
    .slice(-2)
    .map((p) => p.charAt(0).toUpperCase())
    .join('') || 'BS';

const specialtyIconPath = (name = '') => {
  const n = name.toLowerCase();
  if (n.includes('tim')) return 'M12 21s-7-4.5-9-9.5C1.5 7.5 4.2 4 7.7 4c2 0 3.4 1.1 4.3 2.5C12.9 5.1 14.3 4 16.3 4 19.8 4 22.5 7.5 21 11.5 19 16.5 12 21 12 21z';
  if (n.includes('nhi')) return 'M12 12a4 4 0 100-8 4 4 0 000 8zm-7 9a7 7 0 0114 0';
  if (n.includes('da')) return 'M12 3s6 6.2 6 10.5a6 6 0 11-12 0C6 9.2 12 3 12 3z';
  if (n.includes('răng') || n.includes('nha')) return 'M8 4c-2.2 0-4 1.8-4 4.2 0 3.2 1.6 5.4 2.2 8.8.2 1.4.8 3 2 3s1.6-2 2.2-4c.4-1.3.9-1.8 1.6-1.8s1.2.5 1.6 1.8c.6 2 1 4 2.2 4s1.8-1.6 2-3c.6-3.4 2.2-5.6 2.2-8.8C20 5.8 18.2 4 16 4c-1.8 0-2.8 1-4 1s-2.2-1-4-1z';
  if (n.includes('thần kinh')) return 'M12 3a7 7 0 00-7 7c0 2.5 1.3 4.7 3.3 5.9L9 21h6l.7-5.1A7 7 0 0012 3z';
  return 'M6 18L18 6M8 6H6v2M18 16v2h-2M9 15l6-6';
};

// Dữ liệu thống kê THẬT của chuyên khoa đang mở
const doctorsInSpecialty = computed(() => {
  if (!props.specialty) return [];
  return props.allDoctors.filter(
    (d) =>
      String(d.specialtyId) === String(props.specialty.id) ||
      d.specialtyName === props.specialty.name
  );
});

const specialtyFeeRange = computed(() => {
  const fees = doctorsInSpecialty.value
    .map((d) => Number(d.consultationFee))
    .filter((f) => Number.isFinite(f) && f > 0);
  if (!fees.length) return 'Chưa cập nhật';
  const min = Math.min(...fees);
  const max = Math.max(...fees);
  return min === max ? formatPrice(min) : `${formatPrice(min)} – ${formatPrice(max)}`;
});

const specialtyExpRange = computed(() => {
  const exps = doctorsInSpecialty.value
    .map((d) => Number(d.experienceYears))
    .filter((x) => Number.isFinite(x) && x > 0);
  if (!exps.length) return 'Chưa rõ';
  const min = Math.min(...exps);
  const max = Math.max(...exps);
  return min === max ? `${min} năm` : `${min} – ${max} năm`;
});

// Tính số tiền hoàn THẬT theo phí khám của bác sĩ đang mở
const refundPreview = computed(() => {
  const fee = Number(props.doctor?.consultationFee);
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

// Tải dịch vụ thật của chuyên khoa khi mở popup chuyên khoa
watch(
  () => props.specialty,
  async (spec) => {
    specialtyServices.value = [];
    if (!spec || typeof props.facade?.listServices !== 'function') return;
    loadingServices.value = true;
    try {
      const list = await props.facade.listServices(spec.id);
      specialtyServices.value = Array.isArray(list) ? list : [];
    } catch (err) {
      console.error(err);
    } finally {
      loadingServices.value = false;
    }
  }
);

// Tải lịch ca khám THẬT của bác sĩ khi mở popup
watch(
  () => props.doctor,
  async (doc) => {
    doctorSchedules.value = [];
    scheduleError.value = '';
    if (!doc || typeof props.facade?.listSchedules !== 'function') return;
    loadingSchedules.value = true;
    try {
      const list = await props.facade.listSchedules(doc.userId);
      doctorSchedules.value = Array.isArray(list) ? list : [];
    } catch (err) {
      console.error(err);
      scheduleError.value = 'Chưa tải được lịch ca khám trực tiếp. Bấm "Xem lịch trống & Đặt khám" để kiểm tra trên trang bác sĩ.';
    } finally {
      loadingSchedules.value = false;
    }
  }
);

const todayIso = computed(() => {
  const t = new Date();
  const y = t.getFullYear();
  const m = String(t.getMonth() + 1).padStart(2, '0');
  const d = String(t.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
});

const groupedSchedules = computed(() => {
  const sorted = [...doctorSchedules.value].sort((a, b) => {
    const da = a.workDate >= todayIso.value ? 0 : 1;
    const db = b.workDate >= todayIso.value ? 0 : 1;
    if (da !== db) return da - db;
    return `${a.workDate} ${a.startTime}`.localeCompare(`${b.workDate} ${b.startTime}`);
  });
  return sorted.slice(0, 6).map((s) => ({
    ...s,
    remaining: Math.max(0, (s.maxPatients || 0) - (s.bookedPatients || 0)),
    isPast: Boolean(s.workDate && s.workDate < todayIso.value)
  }));
});

const handleNewsCta = () => {
  const item = props.news;
  emit('close-news');
  if (!item) return;
  if (item.ctaRoute) emit('go-route', item.ctaRoute);
  else if (item.ctaScroll) emit('scroll-to', item.ctaScroll);
};
</script>

<template>
  <!-- 1. POPUP CHI TIẾT CHUYÊN KHOA -->
  <BaseModal
    :open="Boolean(specialty)"
    max-width="760px"
    @close="emit('close-specialty')"
  >
    <template #header>
      <div v-if="specialty" class="rich-head">
        <div class="rich-head-icon">
          <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <path :d="specialtyIconPath(specialty.name)" />
          </svg>
        </div>
        <div>
          <span class="head-eyebrow">Chuyên khoa khám · Dữ liệu hệ thống</span>
          <h3 class="head-title">{{ specialty.name }}</h3>
          <p class="head-sub">{{ specialty.description || 'Chưa có mô tả chi tiết cho chuyên khoa này.' }}</p>
        </div>
      </div>
    </template>

    <template v-if="specialty">
      <div class="stat-strip">
        <div class="strip-box">
          <span>Bác sĩ phụ trách</span>
          <strong>{{ doctorsInSpecialty.length }} bác sĩ</strong>
        </div>
        <div class="strip-box">
          <span>Phí khám niêm yết</span>
          <strong>{{ specialtyFeeRange }}</strong>
        </div>
        <div class="strip-box">
          <span>Kinh nghiệm</span>
          <strong>{{ specialtyExpRange }}</strong>
        </div>
      </div>

      <h4 class="block-label">Đội ngũ bác sĩ thuộc khoa</h4>
      <div v-if="doctorsInSpecialty.length" class="spec-doc-grid">
        <div v-for="d in doctorsInSpecialty" :key="d.userId" class="spec-doc-card">
          <div class="spec-doc-top">
            <div class="avatar-sm">{{ getInitials(d.fullName) }}</div>
            <div class="spec-doc-info">
              <strong>{{ d.fullName }}</strong>
              <span class="doc-submeta">
                {{ d.experienceYears !== undefined ? `${d.experienceYears} năm kinh nghiệm` : '' }}
              </span>
            </div>
          </div>
          <p v-if="d.bio" class="spec-doc-bio">{{ d.bio }}</p>
          <div class="spec-doc-foot">
            <span class="price-strong">{{ formatPrice(d.consultationFee) }}</span>
            <button type="button" class="btn btn-primary btn-xs" @click="emit('go-doctor', d.userId)">
              Chọn ca khám
            </button>
          </div>
        </div>
      </div>
      <p v-else class="empty-note">Chưa có bác sĩ trong danh sách hiện tại.</p>

      <template v-if="loadingServices || specialtyServices.length">
        <h4 class="block-label" style="margin-top: 1.25rem;">Dịch vụ khám thuộc chuyên khoa</h4>
        <div v-if="loadingServices" class="schedule-state">Đang tải dịch vụ...</div>
        <div v-else class="services-mini-list">
          <div v-for="sv in specialtyServices" :key="sv.id" class="service-mini-item">
            <div>
              <strong>{{ sv.name }}</strong>
              <p>{{ sv.description }}</p>
            </div>
            <div class="service-mini-meta">
              <span class="price-strong">{{ formatPrice(sv.referenceFee) }}</span>
              <small>{{ sv.durationMinutes }} phút</small>
            </div>
          </div>
        </div>
      </template>

      <h4 class="block-label" style="margin-top: 1.25rem;">Quy trình đặt lịch</h4>
      <div class="steps-mini">
        <div v-for="st in BOOKING_STEPS" :key="st.step" class="step-mini">
          <span class="step-dot">{{ st.step }}</span>
          <div>
            <strong>{{ st.title }}</strong>
            <p>{{ st.desc }}</p>
          </div>
        </div>
      </div>
    </template>

    <template #footer>
      <button type="button" class="btn btn-outline" @click="emit('close-specialty')">Đóng</button>
      <button
        v-if="specialty"
        type="button"
        class="btn btn-primary"
        @click="emit('filter-specialty', specialty.id)"
      >
        Lọc toàn bộ bác sĩ khoa {{ specialty.name }}
      </button>
    </template>
  </BaseModal>

  <!-- 2. POPUP XEM NHANH BÁC SĨ (KÈM LỊCH THẬT & TÍNH TIỀN HOÀN THẬT) -->
  <BaseModal
    :open="Boolean(doctor)"
    max-width="760px"
    @close="emit('close-doctor')"
  >
    <template #header>
      <div v-if="doctor" class="rich-head">
        <div class="avatar-lg">{{ getInitials(doctor.fullName) }}</div>
        <div>
          <span class="head-eyebrow">{{ doctor.specialtyName || 'Bác sĩ chuyên khoa' }}</span>
          <h3 class="head-title">{{ doctor.fullName }}</h3>
          <p v-if="doctor.position" class="head-position">{{ doctor.position }}</p>
          <p class="head-sub">{{ doctor.bio || 'Chưa cập nhật tiểu sử chi tiết.' }}</p>
        </div>
      </div>
    </template>

    <template v-if="doctor">
      <div class="stat-strip">
        <div class="strip-box">
          <span>Kinh nghiệm</span>
          <strong>{{ doctor.experienceYears ?? 'Chưa rõ' }} năm</strong>
        </div>
        <div class="strip-box">
          <span>Phí khám cố định</span>
          <strong class="price-strong">{{ formatPrice(doctor.consultationFee) }}</strong>
        </div>
        <div class="strip-box">
          <span>Phòng khám &amp; Ngôn ngữ</span>
          <strong>{{ doctor.roomNumber || 'Chưa cập nhật' }}</strong>
          <small style="display:block; color: var(--text-secondary); font-size:0.74rem;">{{ doctor.languages || 'Tiếng Việt' }}</small>
        </div>
      </div>

      <div v-if="splitTags(doctor.expertise).length || doctor.education || doctor.workHistory" class="doc-extra-info">
        <div v-if="splitTags(doctor.expertise).length" class="chip-group" style="margin-bottom: 0.7rem;">
          <span class="chip-label">Thế mạnh chuyên môn:</span>
          <span v-for="tg in splitTags(doctor.expertise)" :key="tg" class="info-chip">{{ tg }}</span>
        </div>
        <p v-if="doctor.education" class="extra-line"><strong>Đào tạo:</strong> {{ doctor.education }}</p>
        <p v-if="doctor.workHistory" class="extra-line"><strong>Kinh nghiệm công tác:</strong> {{ doctor.workHistory }}</p>
        <p class="extra-line">
          <strong>Đánh giá xác thực:</strong>
          <template v-if="doctor.reviewCount > 0"> ★ {{ doctor.averageRating }} / 5 ({{ doctor.reviewCount }} lượt)</template>
          <template v-else> Chưa có đánh giá xác thực (chỉ ghi nhận từ lịch khám đã hoàn thành).</template>
        </p>
      </div>

      <h4 class="block-label">Ca khám trong hệ thống</h4>
      <div v-if="loadingSchedules" class="schedule-state">Đang tải lịch làm việc của bác sĩ...</div>
      <div v-else-if="scheduleError" class="schedule-warn">{{ scheduleError }}</div>
      <div v-else-if="groupedSchedules.length" class="slot-grid">
        <button
          v-for="s in groupedSchedules"
          :key="s.id"
          type="button"
          class="slot-card"
          :class="{ 'slot-past': s.isPast, 'slot-full': !s.isAvailable || s.remaining === 0 }"
          @click="emit('go-doctor', doctor.userId)"
        >
          <span class="slot-date">
            {{ formatDateVi(s.workDate) }}
            <em v-if="s.isPast" class="tag-past">Ca cũ</em>
          </span>
          <strong class="slot-hours">{{ formatTimeShort(s.startTime) }} – {{ formatTimeShort(s.endTime) }}</strong>
          <span class="slot-cap" :class="s.remaining > 0 && s.isAvailable ? 'cap-ok' : 'cap-full'">
            {{ s.remaining > 0 && s.isAvailable ? `Còn ${s.remaining}/${s.maxPatients} suất` : 'Đã hết suất' }}
          </span>
        </button>
      </div>
      <div v-else class="schedule-state">
        Chưa có ca khám nào trả về từ lịch tuần này. Bấm nút bên dưới để chọn ngày khác.
      </div>

      <template v-if="refundPreview">
        <h4 class="block-label" style="margin-top: 1.25rem;">Chính sách hoàn tiền ước tính ({{ formatPrice(doctor.consultationFee) }})</h4>
        <div class="refund-table">
          <div class="refund-row">
            <span class="refund-pill tone-ok">Trước ≥ 24 giờ</span>
            <span>Hoàn tiền mặt: <strong>{{ refundPreview.earlyCash }}</strong> · Hoàn thẻ Stripe: <strong>{{ refundPreview.earlyCard }}</strong></span>
          </div>
          <div class="refund-row">
            <span class="refund-pill tone-warn">2 giờ – &lt; 24 giờ</span>
            <span>Hoàn tiền mặt: <strong>{{ refundPreview.lateCash }}</strong> · Hoàn thẻ Stripe: <strong>{{ refundPreview.lateCard }}</strong></span>
          </div>
          <div class="refund-row">
            <span class="refund-pill tone-danger">Dưới 2 giờ</span>
            <span>Không hỗ trợ hủy trực tuyến. Đơn chưa thanh toán tự thu hồi sau <strong>15 phút</strong>.</span>
          </div>
        </div>
      </template>
    </template>

    <template #footer>
      <button type="button" class="btn btn-outline" @click="emit('close-doctor')">Đóng</button>
      <button
        v-if="doctor"
        type="button"
        class="btn btn-primary"
        @click="emit('go-doctor', doctor.userId)"
      >
        Xem lịch trống &amp; Đặt khám
      </button>
    </template>
  </BaseModal>

  <!-- 3. POPUP THIẾT BỊ (DỮ LIỆU MẪU) -->
  <BaseModal
    :open="Boolean(equipment)"
    max-width="700px"
    @close="emit('close-equipment')"
  >
    <template #header>
      <div v-if="equipment" class="rich-head">
        <div class="rich-head-icon">
          <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
            <rect x="3" y="4" width="18" height="14" rx="2" /><path d="M8 21h8M12 18v3M7 11h4M13 11h4" />
          </svg>
        </div>
        <div>
          <span class="sample-badge" style="margin-bottom: 0.35rem;">Dữ liệu mẫu</span>
          <h3 class="head-title">{{ equipment.name }}</h3>
          <p class="head-sub">{{ equipment.category }}</p>
        </div>
      </div>
    </template>

    <template v-if="equipment">
      <!-- Minh họa vector gọn, không copy ảnh bên ngoài -->
      <div class="eq-banner" aria-hidden="true">
        <svg v-if="equipment.visual === 'ct'" width="120" height="72" viewBox="0 0 120 72" fill="none">
          <circle cx="48" cy="36" r="28" stroke="#0b57a4" stroke-width="7" fill="#e7f1fb" />
          <circle cx="48" cy="36" r="14" stroke="#0ea5e9" stroke-width="3" fill="#ffffff" />
          <rect x="44" y="34" width="66" height="8" rx="4" fill="#0b57a4" />
          <rect x="74" y="42" width="12" height="18" rx="3" fill="#93c5fd" />
        </svg>
        <svg v-else-if="equipment.visual === 'mri'" width="120" height="72" viewBox="0 0 120 72" fill="none">
          <rect x="14" y="10" width="54" height="52" rx="22" fill="#e7f1fb" stroke="#0b57a4" stroke-width="5" />
          <circle cx="41" cy="36" r="12" fill="#ffffff" stroke="#0ea5e9" stroke-width="3" />
          <path d="M36 36h68" stroke="#0b57a4" stroke-width="7" stroke-linecap="round" />
          <rect x="82" y="40" width="18" height="20" rx="4" fill="#93c5fd" />
        </svg>
        <svg v-else width="120" height="72" viewBox="0 0 120 72" fill="none">
          <path d="M22 54a26 26 0 0152 0" stroke="#0b57a4" stroke-width="6" stroke-linecap="round" fill="none" />
          <rect x="42" y="12" width="12" height="16" rx="3" fill="#0ea5e9" />
          <rect x="20" y="52" width="84" height="8" rx="4" fill="#93c5fd" />
          <path d="M84 26l14 0M91 19l0 14" stroke="#0b57a4" stroke-width="3" stroke-linecap="round" />
        </svg>
        <div class="eq-banner-meta">
          <strong>{{ equipment.code }}</strong>
          <span>Minh họa vector giao diện MedBooking</span>
        </div>
      </div>

      <p class="body-lead">{{ equipment.shortDesc }}</p>

      <div class="chip-group">
        <span class="chip-label">Chuyên khoa liên quan:</span>
        <span v-for="sp in equipment.relatedSpecialties" :key="sp" class="info-chip">{{ sp }}</span>
      </div>

      <h4 class="block-label" style="margin-top: 1.15rem;">Thông tin tham khảo khi thăm khám</h4>
      <ul class="check-list">
        <li v-for="(line, i) in equipment.highlights" :key="i">{{ line }}</li>
      </ul>

      <div class="sample-callout">
        <strong>Lưu ý minh bạch:</strong> {{ equipment.note }}
      </div>
    </template>

    <template #footer>
      <button type="button" class="btn btn-outline" @click="emit('close-equipment')">Đóng</button>
      <button type="button" class="btn btn-primary" @click="emit('close-equipment'); emit('scroll-to', 'bac-si')">
        Xem bác sĩ chuyên khoa
      </button>
    </template>
  </BaseModal>

  <!-- 4. POPUP CHI TIẾT TIN TỨC (DỮ LIỆU MẪU) -->
  <BaseModal
    :open="Boolean(news)"
    max-width="720px"
    @close="emit('close-news')"
  >
    <template #header>
      <div v-if="news" class="news-modal-head">
        <div class="news-meta-row">
          <span class="head-eyebrow">{{ news.tag }}</span>
          <span class="sample-badge">Dữ liệu mẫu</span>
          <span v-if="news.readTime" class="meta-muted">· {{ news.readTime }}</span>
        </div>
        <h3 class="head-title">{{ news.title }}</h3>
        <p class="head-sub">{{ news.date }} — {{ news.summary }}</p>
      </div>
    </template>

    <template v-if="news">
      <div v-if="news.keyPoints?.length" class="takeaway-box">
        <strong>Điểm cần nhớ nhanh</strong>
        <ul>
          <li v-for="(pt, i) in news.keyPoints" :key="i">{{ pt }}</li>
        </ul>
      </div>

      <p v-for="(p, i) in news.paragraphs" :key="i" class="article-para">{{ p }}</p>

      <div class="sample-callout">
        Nội dung bài viết thuộc nhóm <strong>Dữ liệu mẫu</strong> để minh họa trải nghiệm đọc tin trên MedBooking. Các quy tắc OTP, 15 phút giữ chỗ và hoàn tiền phản ánh đúng đặc tả hệ thống.
      </div>
    </template>

    <template #footer>
      <button type="button" class="btn btn-outline" @click="emit('close-news')">Đóng</button>
      <button
        v-if="news && news.ctaLabel && !news.ctaClose"
        type="button"
        class="btn btn-primary"
        @click="handleNewsCta"
      >
        {{ news.ctaLabel }}
      </button>
    </template>
  </BaseModal>
</template>

<style scoped>
.rich-head {
  display: flex;
  align-items: flex-start;
  gap: 1rem;
}

.rich-head-icon {
  width: 54px;
  height: 54px;
  border-radius: 14px;
  background: var(--primary);
  color: #ffffff;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.avatar-lg {
  width: 66px;
  height: 66px;
  border-radius: 50%;
  background: linear-gradient(145deg, var(--primary), #1d74d6);
  color: #ffffff;
  font-size: 1.4rem;
  font-weight: 800;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  box-shadow: 0 8px 18px rgba(11, 87, 164, 0.22);
}

.head-eyebrow {
  display: inline-block;
  font-size: 0.74rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--primary);
  background: var(--primary-light);
  padding: 0.2rem 0.6rem;
  border-radius: 9999px;
  margin-bottom: 0.35rem;
}

.head-title {
  font-size: 1.3rem;
  font-weight: 800;
  color: var(--primary-dark);
  line-height: 1.3;
}

.head-position {
  font-size: 0.84rem;
  font-weight: 700;
  color: var(--primary);
  margin-top: 0.15rem;
}

.doc-extra-info {
  background: #f8fbff;
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 0.9rem 1rem;
  margin-bottom: 1.1rem;
  font-size: 0.86rem;
}

.extra-line {
  color: var(--text-secondary);
  margin-top: 0.35rem;
  line-height: 1.48;
}

.extra-line strong {
  color: var(--primary-dark);
}

.services-mini-list {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}

.service-mini-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  padding: 0.75rem 0.9rem;
  background: #ffffff;
  border: 1px solid var(--border-color);
  border-radius: 12px;
}

.service-mini-item strong {
  font-size: 0.9rem;
  color: var(--primary-dark);
}

.service-mini-item p {
  font-size: 0.8rem;
  color: var(--text-secondary);
  margin-top: 0.15rem;
}

.service-mini-meta {
  text-align: right;
  white-space: nowrap;
}

.service-mini-meta small {
  display: block;
  font-size: 0.75rem;
  color: var(--text-secondary);
}

.head-sub {
  margin-top: 0.25rem;
  font-size: 0.9rem;
  color: var(--text-secondary);
  line-height: 1.5;
}

.stat-strip {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0.75rem;
  margin-bottom: 1.25rem;
}

.strip-box {
  background: var(--primary-soft);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 0.8rem 0.9rem;
}

.strip-box span {
  display: block;
  font-size: 0.76rem;
  color: var(--text-secondary);
  margin-bottom: 0.15rem;
}

.strip-box strong {
  font-size: 0.98rem;
  color: var(--primary-dark);
}

.price-strong {
  color: var(--primary) !important;
  font-weight: 800;
}

.block-label {
  font-size: 0.82rem;
  font-weight: 800;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  color: var(--primary);
  margin-bottom: 0.7rem;
}

/* Specialty doctor grid inside modal */
.spec-doc-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.85rem;
}

.spec-doc-card {
  border: 1px solid var(--border-color);
  border-radius: 14px;
  padding: 0.95rem;
  background: #ffffff;
  display: flex;
  flex-direction: column;
  gap: 0.65rem;
}

.spec-doc-top {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.avatar-sm {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--primary-light);
  color: var(--primary);
  font-weight: 800;
  font-size: 0.95rem;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.spec-doc-info strong {
  display: block;
  font-size: 0.94rem;
  color: var(--primary-dark);
  line-height: 1.3;
}

.doc-submeta {
  font-size: 0.78rem;
  color: var(--text-secondary);
}

.spec-doc-bio {
  font-size: 0.82rem;
  color: var(--text-secondary);
  line-height: 1.48;
  flex: 1;
}

.spec-doc-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
  padding-top: 0.55rem;
  border-top: 1px solid var(--primary-soft);
}

.btn-xs {
  min-height: 36px;
  padding: 0.35rem 0.85rem;
  font-size: 0.82rem;
  border-radius: 9px;
  white-space: nowrap;
}

/* Mini steps */
.steps-mini {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0.75rem;
}

.step-mini {
  display: flex;
  align-items: flex-start;
  gap: 0.6rem;
  background: var(--bg-main);
  border: 1px solid var(--border-color);
  border-radius: 12px;
  padding: 0.75rem;
}

.step-dot {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--primary);
  color: #fff;
  font-size: 0.78rem;
  font-weight: 800;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.step-mini strong {
  display: block;
  font-size: 0.84rem;
  color: var(--primary-dark);
}

.step-mini p {
  font-size: 0.78rem;
  color: var(--text-secondary);
  margin-top: 0.15rem;
}

/* Doctor Schedule Slots */
.schedule-state {
  background: var(--bg-main);
  border: 1px dashed var(--border-color);
  border-radius: 12px;
  padding: 1rem;
  text-align: center;
  font-size: 0.88rem;
  color: var(--text-secondary);
}

.schedule-warn {
  background: #fff4db;
  color: #92400e;
  border: 1px solid #f7d992;
  border-radius: 12px;
  padding: 0.85rem 1rem;
  font-size: 0.86rem;
}

.slot-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0.7rem;
}

.slot-card {
  border: 1.5px solid var(--border-color);
  border-radius: 12px;
  padding: 0.75rem 0.8rem;
  background: #ffffff;
  text-align: left;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  transition: border-color 180ms ease, transform 180ms ease, box-shadow 180ms ease;
}

.slot-card:hover {
  border-color: var(--primary);
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

.slot-past {
  background: #f8fafc;
  opacity: 0.82;
}

.slot-date {
  font-size: 0.76rem;
  color: var(--text-secondary);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.3rem;
}

.tag-past {
  font-style: normal;
  font-size: 0.68rem;
  font-weight: 700;
  color: #64748b;
  background: #e2e8f0;
  padding: 0.08rem 0.4rem;
  border-radius: 999px;
}

.slot-hours {
  font-size: 0.92rem;
  color: var(--primary-dark);
}

.slot-cap {
  font-size: 0.76rem;
  font-weight: 700;
}

.cap-ok { color: #166534; }
.cap-full { color: #991b1b; }

/* Refund preview table */
.refund-table {
  border: 1px solid var(--border-color);
  border-radius: 12px;
  overflow: hidden;
}

.refund-row {
  display: flex;
  align-items: center;
  gap: 0.85rem;
  padding: 0.7rem 0.9rem;
  font-size: 0.85rem;
  border-bottom: 1px solid var(--primary-soft);
  flex-wrap: wrap;
}

.refund-row:last-child {
  border-bottom: none;
}

.refund-pill {
  font-size: 0.74rem;
  font-weight: 800;
  padding: 0.2rem 0.65rem;
  border-radius: 999px;
  min-width: 118px;
  text-align: center;
}

.tone-ok { background: #dcfce7; color: #166534; }
.tone-warn { background: #fef3c7; color: #92400e; }
.tone-danger { background: #fee2e2; color: #991b1b; }

/* Equipment */
.eq-banner {
  background: linear-gradient(135deg, #f2f7fd 0%, #e1eefb 100%);
  border: 1px solid var(--border-color);
  border-radius: 16px;
  padding: 1.15rem 1.35rem;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  margin-bottom: 1.1rem;
  flex-wrap: wrap;
}

.eq-banner-meta strong {
  display: block;
  color: var(--primary-dark);
  font-size: 0.92rem;
}

.eq-banner-meta span {
  font-size: 0.8rem;
  color: var(--text-secondary);
}

.body-lead {
  font-size: 0.96rem;
  line-height: 1.65;
  color: var(--text-primary);
  margin-bottom: 1rem;
}

.chip-group {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  flex-wrap: wrap;
}

.chip-label {
  font-size: 0.84rem;
  font-weight: 700;
  color: var(--text-secondary);
}

.info-chip {
  font-size: 0.78rem;
  font-weight: 700;
  color: var(--primary);
  background: var(--primary-light);
  padding: 0.22rem 0.65rem;
  border-radius: 999px;
}

.check-list {
  padding-left: 1.2rem;
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  font-size: 0.9rem;
  margin-bottom: 1.15rem;
}

.sample-callout {
  background: #fff8e6;
  border: 1px solid #f5dfa2;
  color: #7c4a03;
  border-radius: 12px;
  padding: 0.8rem 1rem;
  font-size: 0.83rem;
  line-height: 1.5;
  margin-top: 1rem;
}

/* News */
.news-meta-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  flex-wrap: wrap;
  margin-bottom: 0.35rem;
}

.news-meta-row .head-eyebrow {
  margin-bottom: 0;
}

.meta-muted {
  font-size: 0.8rem;
  color: var(--text-secondary);
  font-weight: 600;
}

.takeaway-box {
  background: var(--primary-soft);
  border-left: 4px solid var(--primary);
  border-radius: 0 12px 12px 0;
  padding: 0.95rem 1.1rem;
  margin-bottom: 1.15rem;
}

.takeaway-box strong {
  display: block;
  font-size: 0.86rem;
  color: var(--primary-dark);
  text-transform: uppercase;
  letter-spacing: 0.03em;
  margin-bottom: 0.45rem;
}

.takeaway-box ul {
  padding-left: 1.15rem;
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
  font-size: 0.89rem;
}

.article-para {
  margin-bottom: 0.85rem;
  line-height: 1.68;
  color: var(--text-primary);
}

.empty-note {
  font-size: 0.9rem;
  color: var(--text-secondary);
}

@media (max-width: 680px) {
  .stat-strip,
  .spec-doc-grid,
  .steps-mini,
  .slot-grid {
    grid-template-columns: 1fr;
  }
  .rich-head {
    gap: 0.75rem;
  }
  .head-title {
    font-size: 1.15rem;
  }
}
</style>
