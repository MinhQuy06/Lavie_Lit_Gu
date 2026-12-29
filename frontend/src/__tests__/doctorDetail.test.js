// @vitest-environment jsdom
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { mount, flushPromises } from '@vue/test-utils';
import { createPinia, setActivePinia } from 'pinia';
import { createRouter, createMemoryHistory } from 'vue-router';
import { CONTAINER_KEY } from '../core/container';
import { EventBus } from '../patterns/behavioral/EventBus';
import { useAuthStore } from '../stores/auth';
import DoctorDetailView from '../views/DoctorDetailView.vue';

const makeRouter = (id = '2') =>
  createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/doctors/:id', component: DoctorDetailView },
      { path: '/auth', component: { template: '<div />' } },
      { path: '/profile', component: { template: '<div />' } }
    ]
  });

beforeEach(() => {
  localStorage.clear();
});

describe('DoctorDetailView redesigned booking UX', () => {
  it('hiển thị đúng monogram TM, tự chọn ngày sắp tới có ca trống, tính hoàn tiền thật và đặt lịch thành công', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);
    useAuthStore().saveSession({ token: 't', userId: 13, role: 'patient', fullName: 'Lê Văn An' });

    const futureDate = '2099-01-10';
    const doctor = {
      userId: 2,
      specialtyName: 'Nhi Khoa',
      fullName: 'TS. BS Trần Thị Mai',
      experienceYears: 12,
      consultationFee: 450000,
      bio: 'Trưởng khoa Nhi, giàu kinh nghiệm chăm sóc trẻ sơ sinh.'
    };
    const schedules = [
      { id: 10, workDate: futureDate, startTime: '08:00:00', endTime: '09:30:00', maxPatients: 4, bookedPatients: 1, isAvailable: true }
    ];

    const facade = {
      getDoctor: vi.fn(async () => doctor),
      listSchedules: vi.fn(async () => schedules),
      bookAppointment: vi.fn(async () => ({ appointmentId: 99 }))
    };

    const router = makeRouter('2');
    await router.push('/doctors/2');
    await router.isReady();

    const wrapper = mount(DoctorDetailView, {
      global: {
        plugins: [pinia, router],
        provide: { [CONTAINER_KEY]: { facade, bus: new EventBus(), notifier: { error: vi.fn() } } }
      }
    });
    await flushPromises();

    // Monogram đúng "TM" (không phải "T")
    expect(wrapper.find('.doc-avatar').text()).toBe('TM');
    // Tự nhảy sang ngày sắp tới có ca trống
    expect(wrapper.text()).toContain('10/01/2099');
    expect(wrapper.text()).toContain('Còn 3/4 suất');
    // Bảng hoàn tiền thật theo 450.000đ (450k - 10k = 440k, 70% = 315k, -10k = 305k)
    expect(wrapper.text()).toContain('440.000đ');
    expect(wrapper.text()).toContain('315.000đ');
    expect(wrapper.text()).toContain('305.000đ');

    // Chọn ca + tag triệu chứng + đặt lịch
    await wrapper.find('.slot-tile').trigger('click');
    await wrapper.find('.tag-btn').trigger('click');
    await wrapper.find('.btn-book-main').trigger('click');
    await flushPromises();

    expect(facade.bookAppointment).toHaveBeenCalledWith({
      patientId: 13,
      doctorId: 2,
      scheduleId: 10,
      symptoms: 'Khám định kỳ'
    });
  });

  it('báo rõ khi DB chỉ có ca cũ đã qua ngày và nhắc đăng nhập nếu chưa login', async () => {
    const pinia = createPinia();
    setActivePinia(pinia);

    const doctor = {
      userId: 2,
      specialtyName: 'Nhi Khoa',
      fullName: 'TS. BS Trần Thị Mai',
      experienceYears: 12,
      consultationFee: 450000,
      bio: 'Trưởng khoa Nhi.'
    };
    const facade = {
      getDoctor: vi.fn(async () => doctor),
      listSchedules: vi.fn(async (id, date) =>
        date ? [] : [{ id: 6, workDate: '2026-12-24', startTime: '08:00:00', endTime: '09:30:00', maxPatients: 4, bookedPatients: 1, isAvailable: true }]
      ),
      bookAppointment: vi.fn()
    };

    const router = makeRouter('2');
    await router.push('/doctors/2');
    await router.isReady();

    const wrapper = mount(DoctorDetailView, {
      global: {
        plugins: [pinia, router],
        provide: { [CONTAINER_KEY]: { facade, bus: new EventBus(), notifier: { error: vi.fn() } } }
      }
    });
    await flushPromises();

    expect(wrapper.text()).toContain('Các ca mẫu cũ trong DB (đã qua ngày)');
    expect(wrapper.text()).toContain('24/12/2026');
    expect(wrapper.text()).toContain('Đăng nhập để đặt lịch');
  });
});
