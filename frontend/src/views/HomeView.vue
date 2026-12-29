<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import { useContainer } from '../core/container';
import DoctorCard from '../components/DoctorCard.vue';
import HomeDetailModals from '../components/HomeDetailModals.vue';
import AnimatedCounter from '../components/AnimatedCounter.vue';
import QuickBookingForm from '../components/QuickBookingForm.vue';
import {
  VALUE_PROPOSITIONS,
  CANCELLATION_POLICIES,
  EQUIPMENT_ITEMS,
  NEWS_ITEMS,
  PORTAL_FEATURES,
  LOCATION_INFO
} from '../data/homeContent';

const { facade } = useContainer();
const router = useRouter();

const specialties = ref([]);
const doctors = ref([]);
const allDoctorsCache = ref([]);
const selectedSpecialty = ref(null);
const searchQuery = ref('');
const loading = ref(true);
const loadError = ref('');
const showAllDoctors = ref(false);

// Popup state (Chuyên khoa, Bác sĩ, Thiết bị, Tin tức)
const activeSpecialtyModal = ref(null);
const activeDoctorModal = ref(null);
const activeEquipmentModal = ref(null);
const activeNewsModal = ref(null);

const featuredNews = computed(() => NEWS_ITEMS.find((n) => n.featured) || NEWS_ITEMS[0]);
const sideNews = computed(() => NEWS_ITEMS.filter((n) => n.id !== featuredNews.value?.id));

const scrollObserver = ref(null);

const setupRevealObserver = async () => {
  await nextTick();
  if (typeof IntersectionObserver === 'undefined') {
    document.querySelectorAll('.reveal').forEach((el) => el.classList.add('is-visible'));
    return;
  }
  scrollObserver.value?.disconnect();
  scrollObserver.value = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          scrollObserver.value?.unobserve(entry.target);
        }
      });
    },
    { threshold: 0.12, rootMargin: '0px 0px -24px 0px' }
  );
  document.querySelectorAll('.reveal').forEach((el) => scrollObserver.value?.observe(el));
};

onMounted(async () => {
  try {
    const data = await facade.loadHome();
    specialties.value = data.specialties || [];
    doctors.value = data.doctors || [];
    allDoctorsCache.value = data.doctors || [];
  } catch (err) {
    console.error('Failed to load home data:', err);
    loadError.value = 'Không tải được dữ liệu từ máy chủ. Bạn vẫn có thể xem các mục hướng dẫn và dữ liệu mẫu bên dưới.';
  } finally {
    loading.value = false;
    await setupRevealObserver();
  }
});

onBeforeUnmount(() => {
  scrollObserver.value?.disconnect();
});

const scrollToId = (id) => {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
};

const filterSpecialty = async (specialtyId, shouldScroll = false) => {
  selectedSpecialty.value = specialtyId;
  showAllDoctors.value = specialtyId !== null;
  loading.value = true;
  loadError.value = '';
  try {
    doctors.value = await facade.listDoctors(specialtyId);
  } catch (err) {
    console.error(err);
    loadError.value = 'Không lọc được danh sách bác sĩ theo chuyên khoa lúc này.';
  } finally {
    loading.value = false;
  }
  if (shouldScroll) scrollToId('bac-si');
};

const filteredDoctors = computed(() => {
  const q = searchQuery.value.trim().toLowerCase();
  if (!q) return doctors.value;
  return doctors.value.filter(
    (d) =>
      d.fullName?.toLowerCase().includes(q) ||
      d.specialtyName?.toLowerCase().includes(q) ||
      d.bio?.toLowerCase().includes(q)
  );
});

const visibleDoctors = computed(() => {
  if (showAllDoctors.value || selectedSpecialty.value !== null || searchQuery.value.trim()) {
    return filteredDoctors.value;
  }
  return filteredDoctors.value.slice(0, 4);
});

const hasMoreDoctors = computed(
  () =>
    !showAllDoctors.value &&
    selectedSpecialty.value === null &&
    !searchQuery.value.trim() &&
    filteredDoctors.value.length > 4
);

const totalSpecialtiesCount = computed(() => specialties.value.length);
const totalDoctorsCount = computed(() => allDoctorsCache.value.length || doctors.value.length);

const openSpecialtyDetail = (specialty) => {
  activeSpecialtyModal.value = specialty;
};

const chooseSpecialtyFromModal = async (specialtyId) => {
  activeSpecialtyModal.value = null;
  await filterSpecialty(specialtyId, true);
};

const handleQuickFormSpecialty = async (specialtyId) => {
  await filterSpecialty(Number(specialtyId) || specialtyId, true);
};

const goToDoctorDetail = (userId) => {
  activeDoctorModal.value = null;
  activeSpecialtyModal.value = null;
  router.push(`/doctors/${userId}`);
};

const goToRoute = (path) => {
  router.push(path);
};

const specialtyIconPath = (name = '') => {
  const n = name.toLowerCase();
  if (n.includes('tim')) return 'M12 21s-7-4.5-9-9.5C1.5 7.5 4.2 4 7.7 4c2 0 3.4 1.1 4.3 2.5C12.9 5.1 14.3 4 16.3 4 19.8 4 22.5 7.5 21 11.5 19 16.5 12 21 12 21z';
  if (n.includes('nhi')) return 'M12 12a4 4 0 100-8 4 4 0 000 8zm-7 9a7 7 0 0114 0';
  if (n.includes('da')) return 'M12 3s6 6.2 6 10.5a6 6 0 11-12 0C6 9.2 12 3 12 3z';
  if (n.includes('răng') || n.includes('nha')) return 'M8 4c-2.2 0-4 1.8-4 4.2 0 3.2 1.6 5.4 2.2 8.8.2 1.4.8 3 2 3s1.6-2 2.2-4c.4-1.3.9-1.8 1.6-1.8s1.2.5 1.6 1.8c.6 2 1 4 2.2 4s1.8-1.6 2-3c.6-3.4 2.2-5.6 2.2-8.8C20 5.8 18.2 4 16 4c-1.8 0-2.8 1-4 1s-2.2-1-4-1z';
  if (n.includes('thần kinh')) return 'M12 3a7 7 0 00-7 7c0 2.5 1.3 4.7 3.3 5.9L9 21h6l.7-5.1A7 7 0 0012 3z';
  return 'M6 18L18 6M8 6H6v2M18 16v2h-2M9 15l6-6';
};

const clearSearchAndFilter = () => {
  searchQuery.value = '';
  filterSpecialty(null, false);
};
</script>

<template>
  <div class="home-page">
    <!-- KHỐI 2A: HERO XANH - TRẮNG -->
    <section class="hero-section">
      <div class="container hero-grid">
        <div class="hero-copy">
          <span class="hero-eyebrow">Bệnh viện Đa khoa MedBooking</span>
          <h1 class="hero-title">Đặt lịch khám bệnh trực tuyến nhanh, rõ giờ, rõ phí</h1>
          <p class="hero-subtitle">
            Tra cứu chuyên khoa và đội ngũ bác sĩ theo thời gian thực. Giữ suất tự động 15 phút, thanh toán linh hoạt và xem trước tiền hoàn khi cần hủy lịch.
          </p>

          <form class="hero-search" @submit.prevent="scrollToId('bac-si')">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1">
              <circle cx="11" cy="11" r="7" /><path d="M20 20l-3.5-3.5" />
            </svg>
            <input
              v-model="searchQuery"
              type="search"
              placeholder="Tìm tên bác sĩ hoặc chuyên khoa..."
              aria-label="Tìm theo tên bác sĩ hoặc chuyên khoa"
            />
            <button type="submit" class="btn btn-amber btn-hero-search">Tìm bác sĩ</button>
          </form>
        </div>

        <div class="hero-visual" aria-hidden="true">
          <div class="hero-panel">
            <div class="hero-panel-top">
              <span class="panel-dot"></span>
              <span>Khung giờ khám mẫu hàng ngày</span>
            </div>
            <div class="panel-slots">
              <div class="panel-slot">
                <strong>08:00 – 09:30</strong>
                <span>Ca sáng 1</span>
              </div>
              <div class="panel-slot">
                <strong>09:30 – 11:00</strong>
                <span>Ca sáng 2</span>
              </div>
              <div class="panel-slot">
                <strong>13:30 – 15:00</strong>
                <span>Ca chiều 1</span>
              </div>
              <div class="panel-slot">
                <strong>14:00 – 16:00</strong>
                <span>Ca chiều 2</span>
              </div>
            </div>
            <div class="hero-panel-foot">
              Xác thực OTP Email · Chống đặt trùng ca · Hoàn tiền minh bạch
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- KHỐI 2B: THANH 4 LỐI TẮT TRUY CẬP NHANH -->
    <div class="container quick-strip-wrap">
      <div class="quick-strip">
        <button type="button" class="quick-item" @click="scrollToId('dang-ky-nhanh')">
          <span class="quick-icon">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="3" /><path d="M16 2v4M8 2v4M3 10h18" /></svg>
          </span>
          <span>
            <strong>Đặt lịch khám</strong>
            <small>Chọn nhanh ngày &amp; chuyên khoa</small>
          </span>
        </button>

        <button type="button" class="quick-item" @click="scrollToId('bac-si')">
          <span class="quick-icon">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="8" r="4" /><path d="M4 20a8 8 0 0116 0" /></svg>
          </span>
          <span>
            <strong>Tìm bác sĩ</strong>
            <small>Xem kinh nghiệm &amp; phí niêm yết</small>
          </span>
        </button>

        <button type="button" class="quick-item" @click="scrollToId('chuyen-khoa')">
          <span class="quick-icon">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 21h18M5 21V7l7-4 7 4v14M9 21v-6h6v6" /></svg>
          </span>
          <span>
            <strong>Chuyên khoa</strong>
            <small>Bấm xem mô tả &amp; bác sĩ</small>
          </span>
        </button>

        <button type="button" class="quick-item quick-emergency" @click="activeNewsModal = NEWS_ITEMS.find(n => n.id === 'emergency-115')">
          <span class="quick-icon quick-icon-red">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M12 9v4M12 17h.01" /><path d="M10.3 3.9L1.8 18a2 2 0 001.7 3h17a2 2 0 001.7-3L13.7 3.9a2 2 0 00-3.4 0z" /></svg>
          </span>
          <span>
            <strong class="text-danger">Cấp cứu: 115</strong>
            <small>Hướng dẫn tình huống khẩn cấp</small>
          </span>
        </button>
      </div>
    </div>

    <!-- KHỐI 2C: SỐ LIỆU THẬT ĐẾM TĂNG -->
    <section class="stats-section reveal">
      <div class="container">
        <div class="stats-grid">
          <div class="stat-item">
            <span class="stat-icon">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 21h18M5 21V7l7-4 7 4v14" /></svg>
            </span>
            <div>
              <div class="stat-num"><AnimatedCounter :target="totalSpecialtiesCount" /></div>
              <div class="stat-label">Chuyên khoa hoạt động</div>
            </div>
          </div>

          <div class="stat-item">
            <span class="stat-icon">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="9" cy="8" r="3.5" /><path d="M2 20a7 7 0 0114 0M17 11a3 3 0 100-6M22 20a6 6 0 00-4-5.6" /></svg>
            </span>
            <div>
              <div class="stat-num"><AnimatedCounter :target="totalDoctorsCount" /></div>
              <div class="stat-label">Bác sĩ trong hệ thống</div>
            </div>
          </div>

          <div class="stat-item">
            <span class="stat-icon">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></svg>
            </span>
            <div>
              <div class="stat-num"><AnimatedCounter :target="15" suffix=" phút" /></div>
              <div class="stat-label">Giữ chỗ chờ thanh toán</div>
            </div>
          </div>

          <div class="stat-item">
            <span class="stat-icon">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" /><path d="M9 12l2 2 4-4" /></svg>
            </span>
            <div>
              <div class="stat-num"><AnimatedCounter :target="100" suffix="%" /></div>
              <div class="stat-label">Hoàn tiền khi hủy ≥ 24h*</div>
            </div>
          </div>
        </div>
        <p class="stats-caption">
          * Số liệu lấy trực tiếp từ hệ thống MedBooking (không bịa thành tích). Với thanh toán thẻ Stripe, trừ 10.000đ phí xử lý thẻ khi hoàn tiền.
        </p>
      </div>
    </section>

    <!-- KHỐI 2D: VÌ SAO CHỌN MEDBOOKING -->
    <section class="section reveal">
      <div class="container">
        <div class="section-heading">
          <h2>Vì sao chọn MedBooking</h2>
          <p>Những cơ chế bảo vệ quyền lợi người bệnh đã có sẵn trong hệ thống.</p>
        </div>

        <div class="values-grid">
          <article v-for="item in VALUE_PROPOSITIONS" :key="item.id" class="card value-card">
            <div class="value-icon" aria-hidden="true">
              <svg v-if="item.icon === 'shield'" width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" /><path d="M9 12l2 2 4-4" /></svg>
              <svg v-else-if="item.icon === 'tag'" width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20.6 13.4l-7.2 7.2a2 2 0 01-2.8 0L2 12V2h10l8.6 8.6a2 2 0 010 2.8z" /><circle cx="7" cy="7" r="1.5" /></svg>
              <svg v-else-if="item.icon === 'card'" width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="2" y="5" width="20" height="14" rx="2" /><path d="M2 10h20" /></svg>
              <svg v-else width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 12a9 9 0 0115-6.7L21 8M21 3v5h-5M21 12a9 9 0 01-15 6.7L3 16M3 21v-5h5" /></svg>
            </div>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </article>
        </div>
      </div>
    </section>

    <!-- KHỐI 3A: CHUYÊN KHOA NỔI BẬT -->
    <section id="chuyen-khoa" class="section section-tint reveal">
      <div class="container">
        <div class="section-heading">
          <h2>Chuyên khoa nổi bật</h2>
          <p>Bấm vào từng chuyên khoa để xem mô tả chi tiết và các bác sĩ phụ trách.</p>
        </div>

        <div v-if="specialties.length" class="specialties-grid">
          <button
            v-for="s in specialties"
            :key="s.id"
            type="button"
            class="specialty-tile"
            :class="{ active: selectedSpecialty === s.id }"
            @click="openSpecialtyDetail(s)"
          >
            <span class="spec-tile-icon" aria-hidden="true">
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">
                <path :d="specialtyIconPath(s.name)" />
              </svg>
            </span>
            <span class="spec-tile-name">{{ s.name }}</span>
            <span class="spec-tile-action">Xem chi tiết →</span>
          </button>
        </div>
        <div v-else-if="!loading" class="empty-box">Chưa tải được danh sách chuyên khoa.</div>
      </div>
    </section>

    <!-- KHỐI 3B: ĐỘI NGŨ BÁC SĨ TIÊU BIỂU -->
    <section id="bac-si" class="section reveal">
      <div class="container">
        <div class="section-heading">
          <h2>Đội ngũ bác sĩ tiêu biểu</h2>
          <p>Chọn lọc theo chuyên khoa hoặc bấm "Xem chi tiết" để mở popup thông tin nhanh.</p>
        </div>

        <div class="filter-bar">
          <div class="specialty-pills">
            <button
              type="button"
              :class="['pill', { active: selectedSpecialty === null }]"
              @click="filterSpecialty(null, false)"
            >
              Tất cả
            </button>
            <button
              v-for="s in specialties"
              :key="s.id"
              type="button"
              :class="['pill', { active: selectedSpecialty === s.id }]"
              @click="filterSpecialty(s.id, false)"
            >
              {{ s.name }}
            </button>
          </div>

          <button
            v-if="selectedSpecialty !== null || searchQuery.trim()"
            type="button"
            class="btn-link"
            @click="clearSearchAndFilter"
          >
            Xóa bộ lọc
          </button>
        </div>

        <div v-if="loadError" class="info-banner">{{ loadError }}</div>

        <div v-if="loading" class="loading-box">Đang tải danh sách bác sĩ...</div>

        <template v-else-if="visibleDoctors.length > 0">
          <div class="doctor-grid">
            <DoctorCard
              v-for="doc in visibleDoctors"
              :key="doc.userId"
              :doctor="doc"
              @quick-view="activeDoctorModal = $event"
            />
          </div>

          <div v-if="hasMoreDoctors" class="section-more">
            <button type="button" class="btn btn-outline" @click="showAllDoctors = true">
              Xem tất cả {{ filteredDoctors.length }} bác sĩ →
            </button>
          </div>
          <div v-else-if="showAllDoctors && selectedSpecialty === null && !searchQuery.trim() && filteredDoctors.length > 4" class="section-more">
            <button type="button" class="btn btn-outline" @click="showAllDoctors = false">
              Thu gọn còn 4 bác sĩ tiêu biểu
            </button>
          </div>
        </template>

        <div v-else class="empty-box">
          Không tìm thấy bác sĩ phù hợp với từ khóa hoặc chuyên khoa đã chọn.
        </div>
      </div>
    </section>

    <!-- KHỐI 4: CÔNG NGHỆ & THIẾT BỊ [Dữ liệu mẫu] + ĐĂNG KÝ KHÁM NHANH -->
    <section id="thiet-bi" class="section section-tint reveal">
      <div class="container dual-highlight">
        <div class="equipment-panel">
          <div class="panel-head-row">
            <span class="sample-badge">Dữ liệu mẫu</span>
          </div>
          <h2>Công nghệ &amp; trang thiết bị</h2>
          <p class="equipment-intro">
            Khu vực này đang dùng dữ liệu minh họa vì cơ sở dữ liệu dự án chưa có bảng thiết bị. Bấm từng thẻ để mở popup chi tiết.
          </p>

          <div class="equipment-grid">
            <button
              v-for="eq in EQUIPMENT_ITEMS"
              :key="eq.id"
              type="button"
              class="equipment-card"
              @click="activeEquipmentModal = eq"
            >
              <span class="eq-icon" aria-hidden="true">
                <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9">
                  <rect x="3" y="4" width="18" height="14" rx="2" /><path d="M8 21h8M12 18v3M7 11h4M13 11h4" />
                </svg>
              </span>
              <strong>{{ eq.name }}</strong>
              <small>{{ eq.category }}</small>
              <span class="eq-more">Xem chi tiết →</span>
            </button>
          </div>
        </div>

        <div id="dang-ky-nhanh" class="quick-form-wrap">
          <QuickBookingForm
            :specialties="specialties"
            @pick-specialty="handleQuickFormSpecialty"
          />
        </div>
      </div>
    </section>

    <!-- KHỐI 5A: CHÍNH SÁCH HỦY/HOÀN TIỀN THẬT (thay lời khen giả) + TIN TỨC [Dữ liệu mẫu] -->
    <section id="tin-tuc" class="section reveal">
      <div class="container news-policy-grid">
        <div class="policy-column">
          <div class="col-heading">
            <h2>Chính sách hủy &amp; hoàn tiền</h2>
            <p class="policy-sub">
              Chúng tôi chưa thu thập đánh giá bệnh nhân xác thực, nên không đăng lời khen giả. Dưới đây là quy định thật của hệ thống:
            </p>
          </div>

          <div class="policy-stack">
            <article v-for="p in CANCELLATION_POLICIES" :key="p.id" class="card policy-item">
              <span class="policy-badge" :class="`tone-${p.tone}`">{{ p.badge }}</span>
              <h3>{{ p.title }}</h3>
              <p>{{ p.detail }}</p>
            </article>
          </div>
        </div>

        <div class="news-column">
          <div class="col-heading news-head">
            <div>
              <h2>Tin tức &amp; hướng dẫn</h2>
              <span class="sample-badge" style="margin-top:0.35rem;">Dữ liệu mẫu</span>
            </div>
          </div>

          <div class="news-layout">
            <button
              v-if="featuredNews"
              type="button"
              class="news-featured"
              @click="activeNewsModal = featuredNews"
            >
              <span class="news-tag">{{ featuredNews.tag }}</span>
              <h3>{{ featuredNews.title }}</h3>
              <p>{{ featuredNews.summary }}</p>
              <span class="news-read">Đọc chi tiết →</span>
            </button>

            <div class="news-list">
              <button
                v-for="item in sideNews"
                :key="item.id"
                type="button"
                class="news-compact"
                @click="activeNewsModal = item"
              >
                <span class="news-tag-sm">{{ item.tag }}</span>
                <strong>{{ item.title }}</strong>
                <small>{{ item.summary }}</small>
              </button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- KHỐI 5B: TIỆN ÍCH CỔNG MEDBOOKING & HƯỚNG DẪN DI CHUYỂN [Dữ liệu mẫu] -->
    <section class="section section-tint reveal">
      <div class="container utility-grid">
        <div class="card utility-card">
          <h2>Tiện ích cổng MedBooking</h2>
          <p class="utility-sub">Dùng trực tiếp trên trình duyệt điện thoại và máy tính, chưa phát hành app riêng.</p>
          <ul class="portal-list">
            <li v-for="feat in PORTAL_FEATURES" :key="feat.title">
              <span class="portal-dot" aria-hidden="true"></span>
              <div>
                <strong>{{ feat.title }}</strong>
                <p>{{ feat.desc }}</p>
              </div>
            </li>
          </ul>
          <div class="utility-cta">
            <router-link to="/auth" class="btn btn-primary">Đăng nhập / Đăng ký</router-link>
            <router-link to="/profile" class="btn btn-outline">Hồ sơ bệnh nhân</router-link>
          </div>
        </div>

        <div class="card location-card">
          <div class="location-head">
            <h2>Hướng dẫn liên hệ &amp; di chuyển</h2>
            <span class="sample-badge">Dữ liệu mẫu</span>
          </div>
          <p class="location-name">{{ LOCATION_INFO.hospitalName }}</p>
          <div class="location-box">
            <div>
              <strong>Địa chỉ</strong>
              <p>{{ LOCATION_INFO.address }}</p>
            </div>
            <div>
              <strong>Khung giờ ca khám mẫu</strong>
              <p>{{ LOCATION_INFO.hours }}</p>
            </div>
            <div>
              <strong>Cấp cứu quốc gia</strong>
              <p class="text-danger" style="font-weight:800;">Gọi {{ LOCATION_INFO.emergency }} khi có triệu chứng nguy kịch</p>
            </div>
          </div>
          <p class="location-note">{{ LOCATION_INFO.note }}</p>
        </div>
      </div>
    </section>

    <!-- BỘ POPUP CHI TIẾT (CHUYÊN KHOA, BÁC SĨ KÈM LỊCH THẬT, THIẾT BỊ & TIN TỨC) -->
    <HomeDetailModals
      :facade="facade"
      :all-doctors="allDoctorsCache.length ? allDoctorsCache : doctors"
      :specialty="activeSpecialtyModal"
      :doctor="activeDoctorModal"
      :equipment="activeEquipmentModal"
      :news="activeNewsModal"
      @close-specialty="activeSpecialtyModal = null"
      @close-doctor="activeDoctorModal = null"
      @close-equipment="activeEquipmentModal = null"
      @close-news="activeNewsModal = null"
      @filter-specialty="chooseSpecialtyFromModal"
      @go-doctor="goToDoctorDetail"
      @go-route="goToRoute"
      @scroll-to="scrollToId"
    />
  </div>
</template>

<style scoped>
.home-page {
  background: var(--bg-main);
}

/* HERO */
.hero-section {
  background: linear-gradient(125deg, #0b57a4 0%, #1168c2 55%, #0ea5e9 100%);
  color: #ffffff;
  padding: 3.5rem 0 5.5rem;
}

.hero-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(0, 0.8fr);
  gap: 2.5rem;
  align-items: center;
}

.hero-eyebrow {
  display: inline-block;
  font-size: 0.8rem;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  padding: 0.35rem 0.85rem;
  border-radius: 9999px;
  background: rgba(255, 255, 255, 0.16);
  border: 1px solid rgba(255, 255, 255, 0.25);
  margin-bottom: 1rem;
}

.hero-title {
  font-size: clamp(1.9rem, 3.6vw, 2.85rem);
  font-weight: 800;
  line-height: 1.16;
  letter-spacing: -0.02em;
  margin-bottom: 1rem;
}

.hero-subtitle {
  font-size: 1.03rem;
  color: #e0f2fe;
  max-width: 560px;
  margin-bottom: 1.75rem;
}

.hero-search {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  background: #ffffff;
  color: var(--text-primary);
  padding: 0.4rem 0.4rem 0.4rem 1rem;
  border-radius: 14px;
  box-shadow: var(--shadow-lg);
  max-width: 540px;
}

.hero-search svg {
  color: var(--text-secondary);
  flex-shrink: 0;
}

.hero-search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  font-size: 0.96rem;
  background: transparent;
}

.btn-hero-search {
  min-height: 44px;
  padding: 0 1.25rem;
  border-radius: 10px;
  flex-shrink: 0;
}

.hero-panel {
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.25);
  border-radius: var(--radius-xl);
  padding: 1.5rem;
  backdrop-filter: blur(8px);
}

.hero-panel-top {
  display: flex;
  align-items: center;
  gap: 0.55rem;
  font-size: 0.88rem;
  font-weight: 700;
  margin-bottom: 1rem;
}

.panel-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #86efac;
}

.panel-slots {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.75rem;
}

.panel-slot {
  background: rgba(255, 255, 255, 0.94);
  color: var(--primary-dark);
  border-radius: 12px;
  padding: 0.85rem;
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
}

.panel-slot strong {
  font-size: 0.95rem;
}

.panel-slot span {
  font-size: 0.78rem;
  color: var(--text-secondary);
}

.hero-panel-foot {
  margin-top: 1rem;
  font-size: 0.8rem;
  color: #dbeafe;
  text-align: center;
}

/* QUICK ACTION STRIP */
.quick-strip-wrap {
  margin-top: -2.75rem;
  position: relative;
  z-index: 10;
}

.quick-strip {
  background: #ffffff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-lg);
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  overflow: hidden;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 0.85rem;
  padding: 1.2rem 1.15rem;
  background: #ffffff;
  border: none;
  border-right: 1px solid var(--border-color);
  text-align: left;
  cursor: pointer;
  transition: background-color var(--dur-fast) ease, transform var(--dur-fast) ease;
}

.quick-item:last-child {
  border-right: none;
}

.quick-item:hover {
  background: var(--primary-soft);
}

.quick-icon {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: var(--primary-light);
  color: var(--primary);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.quick-icon-red {
  background: #fee2e2;
  color: #dc2626;
}

.quick-item strong {
  display: block;
  font-size: 0.93rem;
  color: var(--primary-dark);
}

.quick-item small {
  display: block;
  font-size: 0.78rem;
  color: var(--text-secondary);
}

.text-danger {
  color: #dc2626 !important;
}

/* STATS */
.stats-section {
  padding: 3.25rem 0 1rem;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1.25rem;
}

.stat-item {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.9rem;
  background: #ffffff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-lg);
  padding: 1.15rem 1rem;
  box-shadow: var(--shadow-sm);
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: var(--primary-light);
  color: var(--primary);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.stat-num {
  font-size: 1.45rem;
  font-weight: 800;
  color: var(--primary-dark);
  line-height: 1.15;
}

.stat-label {
  font-size: 0.8rem;
  color: var(--text-secondary);
  font-weight: 600;
}

.stats-caption {
  margin-top: 0.75rem;
  text-align: center;
  font-size: 0.78rem;
  color: var(--text-secondary);
}

/* SHARED SECTIONS */
.section {
  padding: 3.75rem 0;
}

.section-tint {
  background: #eef4fc;
  border-top: 1px solid var(--border-color);
  border-bottom: 1px solid var(--border-color);
}

.section-heading {
  text-align: center;
  margin-bottom: 2.25rem;
}

.section-heading h2 {
  font-size: clamp(1.45rem, 2.6vw, 2rem);
  font-weight: 800;
  color: var(--primary-dark);
  text-transform: uppercase;
  letter-spacing: 0.02em;
  margin-bottom: 0.45rem;
}

.section-heading p {
  color: var(--text-secondary);
  max-width: 620px;
  margin: 0 auto;
  font-size: 0.96rem;
}

/* VALUES */
.values-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1.25rem;
}

.value-card {
  text-align: center;
  padding: 1.75rem 1.25rem;
}

.value-card:hover {
  transform: translateY(-4px);
  border-color: #b7d3f2;
}

.value-icon {
  width: 58px;
  height: 58px;
  margin: 0 auto 1rem;
  border-radius: 16px;
  background: var(--primary-light);
  color: var(--primary);
  display: grid;
  place-items: center;
}

.value-card h3 {
  font-size: 1rem;
  font-weight: 800;
  color: var(--primary-dark);
  margin-bottom: 0.45rem;
}

.value-card p {
  font-size: 0.88rem;
  color: var(--text-secondary);
}

/* SPECIALTIES */
.specialties-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 1rem;
}

.specialty-tile {
  background: #ffffff;
  border: 1.5px solid var(--border-color);
  border-radius: var(--radius-lg);
  padding: 1.4rem 0.9rem;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 0.65rem;
  cursor: pointer;
  transition: transform var(--dur-mid) var(--ease-ui),
              border-color var(--dur-fast) ease,
              box-shadow var(--dur-mid) var(--ease-ui),
              background-color var(--dur-fast) ease;
}

.specialty-tile:hover {
  transform: translateY(-4px);
  border-color: var(--primary);
  box-shadow: var(--shadow-md);
}

.specialty-tile.active {
  background: var(--primary);
  border-color: var(--primary);
  color: #ffffff;
}

.spec-tile-icon {
  width: 52px;
  height: 52px;
  border-radius: 14px;
  background: var(--primary-light);
  color: var(--primary);
  display: grid;
  place-items: center;
}

.specialty-tile.active .spec-tile-icon {
  background: rgba(255, 255, 255, 0.2);
  color: #ffffff;
}

.spec-tile-name {
  font-size: 0.96rem;
  font-weight: 800;
}

.spec-tile-action {
  font-size: 0.78rem;
  font-weight: 600;
  color: var(--primary);
}

.specialty-tile.active .spec-tile-action {
  color: #dbeafe;
}

/* DOCTORS */
.filter-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  flex-wrap: wrap;
  margin-bottom: 1.5rem;
}

.specialty-pills {
  display: flex;
  gap: 0.6rem;
  flex-wrap: wrap;
}

.pill {
  min-height: 38px;
  padding: 0.4rem 1.05rem;
  font-size: 0.87rem;
  font-weight: 600;
  border-radius: 9999px;
  border: 1.5px solid var(--border-color);
  background: #ffffff;
  color: var(--text-primary);
  cursor: pointer;
  transition: all var(--dur-fast) ease;
}

.pill:hover,
.pill.active {
  background: var(--primary);
  color: #ffffff;
  border-color: var(--primary);
}

.btn-link {
  background: none;
  border: none;
  color: var(--primary);
  font-weight: 700;
  font-size: 0.88rem;
  cursor: pointer;
  text-decoration: underline;
}

.doctor-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 1.25rem;
}

.section-more {
  margin-top: 2rem;
  text-align: center;
}

.info-banner {
  background: #fff4db;
  color: #92400e;
  border: 1px solid #f7d992;
  border-radius: var(--radius-md);
  padding: 0.85rem 1rem;
  margin-bottom: 1.25rem;
  font-size: 0.9rem;
}

.loading-box,
.empty-box {
  background: #ffffff;
  border: 1px dashed var(--border-color);
  border-radius: var(--radius-lg);
  padding: 2.5rem 1.25rem;
  text-align: center;
  color: var(--text-secondary);
}

/* EQUIPMENT + QUICK FORM */
.dual-highlight {
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(0, 0.88fr);
  gap: 1.75rem;
  align-items: stretch;
}

.equipment-panel {
  background: linear-gradient(155deg, #ffffff 0%, #e7f1fb 100%);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-xl);
  padding: 1.85rem;
  display: flex;
  flex-direction: column;
}

.panel-head-row {
  margin-bottom: 0.65rem;
}

.equipment-panel h2 {
  font-size: 1.45rem;
  font-weight: 800;
  color: var(--primary-dark);
  text-transform: uppercase;
  margin-bottom: 0.5rem;
}

.equipment-intro {
  color: var(--text-secondary);
  font-size: 0.92rem;
  margin-bottom: 1.5rem;
}

.equipment-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0.85rem;
  margin-top: auto;
}

.equipment-card {
  background: #ffffff;
  border: 1.5px solid var(--border-color);
  border-radius: var(--radius-lg);
  padding: 1.15rem 0.9rem;
  text-align: left;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.45rem;
  transition: transform var(--dur-mid) var(--ease-ui),
              border-color var(--dur-fast) ease,
              box-shadow var(--dur-mid) var(--ease-ui);
}

.equipment-card:hover {
  transform: translateY(-4px);
  border-color: var(--primary);
  box-shadow: var(--shadow-md);
}

.eq-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: var(--primary-light);
  color: var(--primary);
  display: grid;
  place-items: center;
}

.equipment-card strong {
  font-size: 0.9rem;
  color: var(--primary-dark);
  line-height: 1.3;
}

.equipment-card small {
  font-size: 0.78rem;
  color: var(--text-secondary);
}

.eq-more {
  margin-top: auto;
  font-size: 0.78rem;
  font-weight: 700;
  color: var(--primary);
}

/* POLICY & NEWS */
.news-policy-grid {
  display: grid;
  grid-template-columns: minmax(0, 0.95fr) minmax(0, 1.05fr);
  gap: 2rem;
  align-items: start;
}

.col-heading {
  margin-bottom: 1.25rem;
}

.col-heading h2 {
  font-size: 1.35rem;
  font-weight: 800;
  color: var(--primary-dark);
  text-transform: uppercase;
}

.policy-sub {
  margin-top: 0.35rem;
  font-size: 0.88rem;
  color: var(--text-secondary);
}

.policy-stack {
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

.policy-item {
  padding: 1.15rem 1.25rem;
}

.policy-badge {
  display: inline-block;
  font-size: 0.74rem;
  font-weight: 800;
  padding: 0.2rem 0.65rem;
  border-radius: 9999px;
  margin-bottom: 0.45rem;
}

.tone-ok { background: #dcfce7; color: #166534; }
.tone-warn { background: #fef3c7; color: #92400e; }
.tone-danger { background: #fee2e2; color: #991b1b; }

.policy-item h3 {
  font-size: 1rem;
  color: var(--primary-dark);
  margin-bottom: 0.25rem;
}

.policy-item p {
  font-size: 0.88rem;
  color: var(--text-secondary);
}

.news-layout {
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

.news-featured {
  width: 100%;
  text-align: left;
  background: linear-gradient(140deg, var(--primary-dark) 0%, var(--primary) 100%);
  color: #ffffff;
  border: none;
  border-radius: var(--radius-lg);
  padding: 1.5rem;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  transition: transform var(--dur-mid) var(--ease-ui), box-shadow var(--dur-mid) var(--ease-ui);
}

.news-featured:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-lg);
}

.news-tag {
  align-self: flex-start;
  font-size: 0.74rem;
  font-weight: 700;
  padding: 0.2rem 0.65rem;
  border-radius: 9999px;
  background: rgba(255, 255, 255, 0.2);
}

.news-featured h3 {
  font-size: 1.15rem;
  line-height: 1.35;
}

.news-featured p {
  font-size: 0.9rem;
  color: #dbeafe;
}

.news-read {
  font-size: 0.85rem;
  font-weight: 700;
  color: #fde68a;
  margin-top: 0.25rem;
}

.news-list {
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
}

.news-compact {
  width: 100%;
  text-align: left;
  background: #ffffff;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-md);
  padding: 1rem 1.15rem;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  transition: border-color var(--dur-fast) ease, transform var(--dur-fast) ease, box-shadow var(--dur-fast) ease;
}

.news-compact:hover {
  border-color: var(--primary);
  transform: translateX(3px);
  box-shadow: var(--shadow-sm);
}

.news-tag-sm {
  font-size: 0.72rem;
  font-weight: 800;
  color: var(--primary);
  text-transform: uppercase;
}

.news-compact strong {
  font-size: 0.94rem;
  color: var(--primary-dark);
}

.news-compact small {
  font-size: 0.83rem;
  color: var(--text-secondary);
}

/* UTILITY ROW */
.utility-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.5rem;
}

.utility-card h2,
.location-card h2 {
  font-size: 1.25rem;
  font-weight: 800;
  color: var(--primary-dark);
  text-transform: uppercase;
}

.utility-sub {
  color: var(--text-secondary);
  font-size: 0.9rem;
  margin: 0.35rem 0 1.15rem;
}

.portal-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.85rem;
  margin-bottom: 1.4rem;
}

.portal-list li {
  display: flex;
  align-items: flex-start;
  gap: 0.7rem;
}

.portal-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: var(--primary);
  margin-top: 0.45rem;
  flex-shrink: 0;
}

.portal-list strong {
  font-size: 0.93rem;
  color: var(--primary-dark);
}

.portal-list p {
  font-size: 0.85rem;
  color: var(--text-secondary);
}

.utility-cta {
  display: flex;
  gap: 0.75rem;
  flex-wrap: wrap;
}

.location-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  flex-wrap: wrap;
  margin-bottom: 0.65rem;
}

.location-name {
  font-weight: 800;
  color: var(--primary);
  margin-bottom: 0.85rem;
}

.location-box {
  background: var(--primary-soft);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-md);
  padding: 1rem 1.15rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  font-size: 0.9rem;
}

.location-box strong {
  display: block;
  font-size: 0.8rem;
  text-transform: uppercase;
  color: var(--text-secondary);
  margin-bottom: 0.15rem;
}

.location-note {
  margin-top: 0.85rem;
  font-size: 0.82rem;
  color: var(--text-secondary);
}

/* MODAL CONTENT HELPERS */
.modal-lead {
  color: var(--text-primary);
  margin-bottom: 1rem;
  line-height: 1.65;
}

.modal-section-label {
  font-size: 0.86rem;
  text-transform: uppercase;
  letter-spacing: 0.03em;
  color: var(--primary);
  margin: 0.85rem 0 0.6rem;
}

.modal-doc-list {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}

.modal-doc-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0.8rem 0.9rem;
  border: 1px solid var(--border-color);
  border-radius: var(--radius-md);
  background: var(--primary-soft);
}

.modal-doc-item strong {
  display: block;
  font-size: 0.94rem;
  color: var(--primary-dark);
}

.modal-doc-item small {
  color: var(--text-secondary);
  font-size: 0.82rem;
}

.btn-xs {
  min-height: 36px;
  padding: 0.35rem 0.85rem;
  font-size: 0.82rem;
  white-space: nowrap;
}

.modal-kv-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.75rem;
  margin-bottom: 0.85rem;
}

.modal-kv {
  background: var(--primary-soft);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-md);
  padding: 0.85rem 1rem;
}

.modal-kv span {
  display: block;
  font-size: 0.78rem;
  color: var(--text-secondary);
}

.modal-kv strong {
  font-size: 1.08rem;
  color: var(--primary-dark);
}

.modal-hint {
  font-size: 0.85rem;
  color: var(--text-secondary);
  background: var(--bg-main);
  border-radius: 10px;
  padding: 0.7rem 0.9rem;
}

.modal-bullet-list {
  padding-left: 1.2rem;
  display: flex;
  flex-direction: column;
  gap: 0.45rem;
  margin-bottom: 1rem;
}

.modal-warning {
  background: #fff4db;
  color: #92400e;
  border: 1px solid #f7d992;
  border-radius: 10px;
  padding: 0.75rem 0.95rem;
  font-size: 0.85rem;
}

.modal-paragraph {
  margin-bottom: 0.85rem;
  line-height: 1.65;
}

.modal-paragraph:last-child {
  margin-bottom: 0;
}

.modal-empty {
  color: var(--text-secondary);
  font-size: 0.9rem;
}

/* RESPONSIVE */
@media (max-width: 1100px) {
  .specialties-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .doctor-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .values-grid,
  .stats-grid,
  .quick-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .quick-item:nth-child(2) {
    border-right: none;
  }
  .quick-item:nth-child(1),
  .quick-item:nth-child(2) {
    border-bottom: 1px solid var(--border-color);
  }
}

@media (max-width: 900px) {
  .hero-grid,
  .dual-highlight,
  .news-policy-grid,
  .utility-grid {
    grid-template-columns: 1fr;
  }
  .equipment-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 600px) {
  .hero-section {
    padding: 2.25rem 0 4.5rem;
  }
  .hero-search {
    flex-wrap: wrap;
    padding: 0.65rem;
  }
  .btn-hero-search {
    width: 100%;
  }
  .specialties-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .doctor-grid,
  .values-grid,
  .stats-grid,
  .quick-strip {
    grid-template-columns: 1fr;
  }
  .quick-item {
    border-right: none;
    border-bottom: 1px solid var(--border-color);
  }
  .quick-item:last-child {
    border-bottom: none;
  }
  .modal-kv-grid {
    grid-template-columns: 1fr;
  }
  .modal-doc-item {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
