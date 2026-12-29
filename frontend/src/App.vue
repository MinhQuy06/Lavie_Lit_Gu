<script setup>
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router';
import { useAuthStore } from './stores/auth';
import { computed, ref, watch } from 'vue';

const authStore = useAuthStore();
const route = useRoute();
const router = useRouter();
const mobileOpen = ref(false);

const isAdminPage = computed(() => route.path.startsWith('/admin'));
const hideChrome = computed(() => isAdminPage.value);

watch(() => route.fullPath, () => {
  mobileOpen.value = false;
});

const goToSection = async (sectionId) => {
  mobileOpen.value = false;
  if (route.path !== '/') {
    await router.push('/');
    setTimeout(() => {
      document.getElementById(sectionId)?.scrollIntoView({ behavior: 'smooth' });
    }, 80);
    return;
  }
  document.getElementById(sectionId)?.scrollIntoView({ behavior: 'smooth' });
};

const handleLogout = () => {
  mobileOpen.value = false;
  authStore.logout();
  router.push('/');
};
</script>

<template>
  <div class="app-container">
    <div v-if="!hideChrome" class="top-notice">
      <div class="container top-notice-inner">
        <span>Bệnh viện Đa khoa <strong>MedBooking</strong> · Đặt lịch khám trực tuyến minh bạch</span>
        <span>Cấp cứu khẩn cấp: <strong>Gọi 115</strong></span>
      </div>
    </div>

    <header v-if="!hideChrome" class="app-header">
      <div class="container header-content">
        <RouterLink to="/" class="logo" aria-label="MedBooking - Trang chủ">
          <span class="logo-mark" aria-hidden="true">
            <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round">
              <path d="M12 5v14M5 12h14" />
            </svg>
          </span>
          <span class="logo-text">Med<span>Booking</span></span>
        </RouterLink>

        <nav class="nav-links" aria-label="Điều hướng chính">
          <RouterLink to="/" class="nav-link" :class="{ 'back-home-link': authStore.isDoctor }">
            {{ authStore.isDoctor ? '← Trang chủ' : 'Trang chủ' }}
          </RouterLink>
          <button type="button" class="nav-link nav-btn" @click="goToSection('chuyen-khoa')">Chuyên khoa</button>
          <button type="button" class="nav-link nav-btn" @click="goToSection('bac-si')">Bác sĩ</button>
          <button type="button" class="nav-link nav-btn" @click="goToSection('thiet-bi')">Thiết bị</button>
          <button type="button" class="nav-link nav-btn" @click="goToSection('tin-tuc')">Tin tức</button>
          <RouterLink v-if="authStore.isPatient" to="/profile" class="nav-link">Hồ sơ của tôi</RouterLink>
          <RouterLink v-if="authStore.isDoctor" to="/doctor-dashboard" class="nav-link">Quản lý lịch khám</RouterLink>
        </nav>

        <div class="header-actions">
          <template v-if="authStore.isAuthenticated">
            <button type="button" class="btn btn-outline btn-header-sm" @click="handleLogout">Đăng xuất</button>
          </template>
          <template v-else>
            <RouterLink to="/admin/login" class="btn btn-outline btn-header-sm admin-link">Admin</RouterLink>
            <RouterLink to="/auth" class="btn btn-primary btn-header-sm">Đăng nhập</RouterLink>
          </template>

          <button
            type="button"
            class="mobile-toggle"
            :aria-expanded="mobileOpen"
            aria-label="Mở menu điều hướng"
            @click="mobileOpen = !mobileOpen"
          >
            <svg v-if="!mobileOpen" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
              <path d="M4 7h16M4 12h16M4 17h16" />
            </svg>
            <svg v-else width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round">
              <path d="M18 6L6 18M6 6l12 12" />
            </svg>
          </button>
        </div>
      </div>

      <Transition name="nav-drawer">
        <nav v-if="mobileOpen" class="mobile-nav" aria-label="Menu di động">
          <RouterLink to="/" class="mobile-item">Trang chủ</RouterLink>
          <button type="button" class="mobile-item" @click="goToSection('chuyen-khoa')">Chuyên khoa nổi bật</button>
          <button type="button" class="mobile-item" @click="goToSection('bac-si')">Đội ngũ bác sĩ</button>
          <button type="button" class="mobile-item" @click="goToSection('thiet-bi')">Công nghệ &amp; Thiết bị</button>
          <button type="button" class="mobile-item" @click="goToSection('dang-ky-nhanh')">Đăng ký khám nhanh</button>
          <button type="button" class="mobile-item" @click="goToSection('tin-tuc')">Tin tức &amp; Chính sách</button>
          <RouterLink v-if="authStore.isPatient" to="/profile" class="mobile-item">Hồ sơ của tôi</RouterLink>
          <RouterLink v-if="authStore.isDoctor" to="/doctor-dashboard" class="mobile-item">Quản lý lịch khám</RouterLink>
          <RouterLink v-if="!authStore.isAuthenticated" to="/admin/login" class="mobile-item">Cổng Quản trị (Admin)</RouterLink>
          <div class="mobile-actions">
            <button v-if="authStore.isAuthenticated" type="button" class="btn btn-outline" style="width:100%" @click="handleLogout">Đăng xuất</button>
            <RouterLink v-else to="/auth" class="btn btn-primary" style="width:100%">Đăng nhập / Đăng ký</RouterLink>
          </div>
        </nav>
      </Transition>
    </header>

    <main class="app-main">
      <RouterView />
    </main>

    <footer v-if="!hideChrome" class="app-footer">
      <div class="container footer-grid">
        <div class="footer-brand">
          <RouterLink to="/" class="logo logo-light">
            <span class="logo-mark logo-mark-light" aria-hidden="true">
              <svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.6" stroke-linecap="round">
                <path d="M12 5v14M5 12h14" />
              </svg>
            </span>
            <span class="logo-text">Med<span>Booking</span></span>
          </RouterLink>
          <p class="footer-desc">
            Hệ thống đặt lịch khám bệnh trực tuyến. Hỗ trợ xác thực OTP Email, chống đặt trùng ca và xem trước tiền hoàn khi hủy lịch.
          </p>
        </div>

        <div>
          <h4>Điều hướng</h4>
          <ul>
            <li><button type="button" class="footer-link-btn" @click="goToSection('chuyen-khoa')">Chuyên khoa khám</button></li>
            <li><button type="button" class="footer-link-btn" @click="goToSection('bac-si')">Đội ngũ bác sĩ</button></li>
            <li><button type="button" class="footer-link-btn" @click="goToSection('thiet-bi')">Thiết bị (dữ liệu mẫu)</button></li>
            <li><button type="button" class="footer-link-btn" @click="goToSection('tin-tuc')">Tin tức (dữ liệu mẫu)</button></li>
          </ul>
        </div>

        <div>
          <h4>Cổng người dùng</h4>
          <ul>
            <li><RouterLink to="/auth">Đăng nhập / Đăng ký</RouterLink></li>
            <li><RouterLink to="/profile">Hồ sơ bệnh nhân</RouterLink></li>
            <li><RouterLink to="/doctor-dashboard">Lịch làm việc Bác sĩ</RouterLink></li>
            <li><RouterLink to="/admin/login">Quản trị viên (Admin)</RouterLink></li>
          </ul>
        </div>

        <div>
          <h4>Lưu ý an toàn</h4>
          <ul>
            <li>Đơn chờ thanh toán tự hủy sau <strong>15 phút</strong>.</li>
            <li>Hủy lịch online trước giờ khám tối thiểu <strong>2 giờ</strong>.</li>
            <li>Cấp cứu khẩn cấp: <strong>Gọi 115 ngay</strong>.</li>
          </ul>
        </div>
      </div>

      <div class="container footer-bottom">
        <span>&copy; 2026 MedBooking — Hệ thống đặt lịch khám bệnh trực tuyến</span>
        <span>Các mục gắn nhãn "Dữ liệu mẫu" chỉ dùng để minh họa giao diện.</span>
      </div>
    </footer>
  </div>
</template>

<style>
.top-notice {
  background: var(--primary-dark);
  color: #dbeafe;
  font-size: 0.82rem;
}

.top-notice-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
  padding: 0.45rem 1.25rem;
  flex-wrap: wrap;
}

.top-notice strong {
  color: #ffffff;
}

.app-header {
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--border-color);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-content {
  min-height: 70px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
}

.logo {
  display: inline-flex;
  align-items: center;
  gap: 0.6rem;
  text-decoration: none;
  flex-shrink: 0;
}

.logo-mark {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  background: var(--primary);
  color: #ffffff;
  display: grid;
  place-items: center;
}

.logo-mark-light {
  background: #ffffff;
  color: var(--primary);
}

.logo-text {
  font-size: 1.25rem;
  font-weight: 800;
  color: var(--primary-dark);
  letter-spacing: -0.02em;
}

.logo-text span {
  color: var(--primary);
}

.logo-light .logo-text,
.logo-light .logo-text span {
  color: #ffffff;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 1.15rem;
}

.nav-link {
  text-decoration: none;
  color: var(--text-secondary);
  font-weight: 600;
  font-size: 0.92rem;
  padding: 0.35rem 0.25rem;
  transition: color var(--dur-fast) ease;
  white-space: nowrap;
}

.nav-btn {
  background: none;
  border: none;
  cursor: pointer;
}

.nav-link:hover,
.nav-link.router-link-exact-active {
  color: var(--primary);
}

.back-home-link {
  padding: 0.4rem 0.85rem;
  border: 1.5px solid var(--primary);
  border-radius: var(--radius-md);
  background: var(--primary-light);
  color: var(--primary) !important;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 0.65rem;
  flex-shrink: 0;
}

.btn-header-sm {
  min-height: 40px;
  padding: 0.45rem 1rem;
  font-size: 0.88rem;
}

.mobile-toggle {
  display: none;
  width: 44px;
  height: 44px;
  border-radius: 10px;
  border: 1px solid var(--border-color);
  background: #ffffff;
  color: var(--primary-dark);
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.mobile-nav {
  border-top: 1px solid var(--border-color);
  background: #ffffff;
  padding: 0.75rem 1.25rem 1.25rem;
  display: flex;
  flex-direction: column;
  gap: 0.15rem;
  box-shadow: var(--shadow-md);
}

.mobile-item {
  width: 100%;
  text-align: left;
  padding: 0.8rem 0.4rem;
  background: none;
  border: none;
  border-bottom: 1px solid var(--primary-soft);
  color: var(--text-primary);
  font-weight: 600;
  font-size: 0.96rem;
  text-decoration: none;
  cursor: pointer;
}

.mobile-item:hover {
  color: var(--primary);
}

.mobile-actions {
  margin-top: 0.85rem;
}

.nav-drawer-enter-active,
.nav-drawer-leave-active {
  transition: opacity 200ms ease, transform 220ms var(--ease-ui);
}

.nav-drawer-enter-from,
.nav-drawer-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

.app-footer {
  background: var(--primary-dark);
  color: #dbeafe;
  padding: 3.25rem 0 2rem;
  margin-top: 0;
}

.app-footer .footer-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr 1fr 1.1fr;
  gap: 2.25rem;
  padding: 0 1.25rem 2.25rem;
  border-bottom: 1px solid rgba(255, 255, 255, 0.16);
}

.footer-desc {
  margin-top: 0.85rem;
  font-size: 0.88rem;
  color: #bfdbfe;
  max-width: 320px;
}

.app-footer h4 {
  color: #ffffff;
  font-size: 0.95rem;
  margin-bottom: 0.85rem;
}

.app-footer ul {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
  font-size: 0.88rem;
}

.app-footer a,
.footer-link-btn {
  color: #cfe3fb;
  text-decoration: none;
  background: none;
  border: none;
  cursor: pointer;
  padding: 0;
  font-size: inherit;
  text-align: left;
  transition: color var(--dur-fast) ease;
}

.app-footer a:hover,
.footer-link-btn:hover {
  color: #ffffff;
  text-decoration: underline;
}

.app-footer .footer-bottom {
  padding: 1.25rem 1.25rem 0;
  display: flex;
  justify-content: space-between;
  gap: 0.75rem;
  flex-wrap: wrap;
  font-size: 0.82rem;
  color: #9fc5f8;
}

@media (max-width: 980px) {
  .nav-links,
  .header-actions .btn-header-sm {
    display: none;
  }
  .mobile-toggle {
    display: inline-flex;
  }
  .app-footer .footer-grid {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 560px) {
  .top-notice-inner {
    font-size: 0.78rem;
  }
  .app-footer .footer-grid {
    grid-template-columns: 1fr;
  }
}
</style>
