// @vitest-environment jsdom
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { mount, flushPromises } from '@vue/test-utils';
import { createRouter, createMemoryHistory } from 'vue-router';
import { CONTAINER_KEY } from '../core/container';
import { EventBus } from '../patterns/behavioral/EventBus';
import BaseModal from '../components/BaseModal.vue';
import QuickBookingForm from '../components/QuickBookingForm.vue';
import HomeView from '../views/HomeView.vue';

const makeRouter = () =>
  createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/doctors/:id', component: { template: '<div />' } },
      { path: '/auth', component: { template: '<div />' } },
      { path: '/profile', component: { template: '<div />' } }
    ]
  });

beforeEach(() => {
  document.body.innerHTML = '';
  document.body.style.overflow = '';
});

describe('BaseModal', () => {
  it('đóng được bằng nút X, phím Esc và bấm ra ngoài backdrop', async () => {
    const wrapper = mount(BaseModal, {
      props: { open: true, title: 'Chi tiết thử nghiệm' },
      slots: { default: '<p>Nội dung popup</p>' },
      attachTo: document.body
    });
    await flushPromises();

    expect(document.body.textContent).toContain('Chi tiết thử nghiệm');

    // Nút X
    document.querySelector('.mb-modal-close').click();
    expect(wrapper.emitted('close')).toHaveLength(1);

    // Phím Esc
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    expect(wrapper.emitted('close')).toHaveLength(2);

    // Bấm ra ngoài backdrop
    document.querySelector('.mb-modal-backdrop').click();
    expect(wrapper.emitted('close')).toHaveLength(3);

    wrapper.unmount();
  });
});

describe('QuickBookingForm', () => {
  const specialties = [{ id: 1, name: 'Tim Mạch' }, { id: 2, name: 'Nhi Khoa' }];

  it('báo lỗi khi bỏ trống, sai số điện thoại và chọn ngày quá khứ', async () => {
    const wrapper = mount(QuickBookingForm, { props: { specialties } });

    await wrapper.find('form').trigger('submit');
    expect(wrapper.text()).toContain('Vui lòng nhập họ và tên.');
    expect(wrapper.text()).toContain('Vui lòng nhập số điện thoại liên hệ.');
    expect(wrapper.text()).toContain('Vui lòng chọn chuyên khoa muốn khám.');
    expect(wrapper.text()).toContain('Vui lòng chọn ngày khám dự kiến.');

    await wrapper.find('#qb-name').setValue('Lê Văn An');
    await wrapper.find('#qb-phone').setValue('12345');
    await wrapper.find('#qb-spec').setValue('1');
    await wrapper.find('#qb-date').setValue('2020-01-01');
    await wrapper.find('form').trigger('submit');

    expect(wrapper.text()).toContain('Số điện thoại không hợp lệ');
    expect(wrapper.text()).toContain('không được ở trong quá khứ');
  });

  it('gửi yêu cầu thật qua facade.createBookingRequest khi dữ liệu hợp lệ và cho chọn bác sĩ khoa đó', async () => {
    const facade = {
      createBookingRequest: vi.fn(async (payload) => ({ id: 9, ...payload, specialtyName: 'Tim Mạch' }))
    };
    const wrapper = mount(QuickBookingForm, {
      props: { specialties },
      global: { provide: { [CONTAINER_KEY]: { facade } } }
    });
    const futureDate = '2099-12-30';

    await wrapper.find('#qb-name').setValue('Lê Văn An');
    await wrapper.find('#qb-phone').setValue('0901234567');
    await wrapper.find('#qb-spec').setValue('1');
    await wrapper.find('#qb-date').setValue(futureDate);
    await wrapper.find('form').trigger('submit');
    await flushPromises();

    expect(facade.createBookingRequest).toHaveBeenCalledWith({
      fullName: 'Lê Văn An',
      phone: '0901234567',
      specialtyId: 1,
      preferredDate: futureDate,
      note: ''
    });
    expect(wrapper.find('.quick-success').exists()).toBe(true);
    expect(wrapper.text()).toContain('#9');
    expect(wrapper.text()).toContain('Tim Mạch');

    await wrapper.find('.quick-success button.btn-amber').trigger('click');
    expect(wrapper.emitted('pick-specialty')?.[0]).toEqual([1]);
  });
});

describe('HomeView redesign interactions', () => {
  const sampleSpecialties = [
    { id: 1, name: 'Tim Mạch', description: 'Chẩn đoán bệnh lý tim mạch.' },
    { id: 2, name: 'Nhi Khoa', description: 'Chăm sóc trẻ em.' }
  ];
  const sampleDoctors = [
    { userId: 1, specialtyId: 1, specialtyName: 'Tim Mạch', fullName: 'BS. Nguyễn Văn Hùng', experienceYears: 15, consultationFee: 500000, bio: 'Tim mạch can thiệp.' },
    { userId: 2, specialtyId: 2, specialtyName: 'Nhi Khoa', fullName: 'TS. BS Trần Thị Mai', experienceYears: 12, consultationFee: 450000, bio: 'Trưởng khoa Nhi.' },
    { userId: 3, specialtyId: 1, specialtyName: 'Tim Mạch', fullName: 'TS. BS Lê Văn Thái', experienceYears: 18, consultationFee: 550000, bio: 'Cao huyết áp.' },
    { userId: 4, specialtyId: 2, specialtyName: 'Nhi Khoa', fullName: 'BS. CKII Phạm Thu Trang', experienceYears: 14, consultationFee: 480000, bio: 'Dinh dưỡng trẻ em.' },
    { userId: 5, specialtyId: 1, specialtyName: 'Tim Mạch', fullName: 'BS. Minh Quân', experienceYears: 9, consultationFee: 420000, bio: 'Nội tim mạch.' }
  ];

  const mountHome = async () => {
    const router = makeRouter();
    const facade = {
      loadHome: vi.fn(async () => ({ specialties: sampleSpecialties, doctors: sampleDoctors })),
      listDoctors: vi.fn(async (id) => (id === null ? sampleDoctors : sampleDoctors.filter((d) => d.specialtyId === id))),
      listSchedules: vi.fn(async () => [
        { id: 1, workDate: '2026-12-30', startTime: '08:00:00', endTime: '09:30:00', maxPatients: 5, bookedPatients: 1, isAvailable: true }
      ])
    };
    const wrapper = mount(HomeView, {
      attachTo: document.body,
      global: {
        plugins: [router],
        provide: { [CONTAINER_KEY]: { facade, bus: new EventBus(), notifier: { error: vi.fn() } } }
      }
    });
    await flushPromises();
    return { wrapper, facade, router };
  };

  it('hiển thị 4 bác sĩ tiêu biểu mặc định, mở rộng đủ 5 bác sĩ khi bấm Xem tất cả', async () => {
    const { wrapper } = await mountHome();
    expect(wrapper.findAll('.doctor-card')).toHaveLength(4);
    await wrapper.find('.section-more button').trigger('click');
    expect(wrapper.findAll('.doctor-card')).toHaveLength(5);
    wrapper.unmount();
  });

  it('mở popup chi tiết cho chuyên khoa, bác sĩ, thiết bị (Dữ liệu mẫu) và tin tức (Dữ liệu mẫu)', async () => {
    const { wrapper } = await mountHome();

    // Popup chuyên khoa
    await wrapper.find('.specialty-tile').trigger('click');
    await flushPromises();
    expect(document.body.textContent).toContain('Chẩn đoán bệnh lý tim mạch.');
    document.querySelector('.mb-modal-close').click();
    await flushPromises();

    // Popup bác sĩ (tải lịch ca thật & tính tiền hoàn thật)
    await wrapper.find('.doctor-card button.btn-outline').trigger('click');
    await flushPromises();
    expect(document.body.textContent).toContain('Xem lịch trống & Đặt khám');
    expect(document.body.textContent).toContain('08:00 – 09:30');
    expect(document.body.textContent).toContain('Còn 4/5 suất');
    expect(document.body.textContent).toContain('490.000đ');
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    await flushPromises();

    // Popup thiết bị (có nhãn Dữ liệu mẫu)
    await wrapper.find('.equipment-card').trigger('click');
    await flushPromises();
    expect(document.body.textContent).toContain('Dữ liệu mẫu');
    expect(document.body.textContent).toContain('Hệ thống chụp CT chẩn đoán');
    document.querySelector('.mb-modal-backdrop').click();
    await flushPromises();

    // Popup tin tức (có nhãn Dữ liệu mẫu)
    await wrapper.find('.news-featured').trigger('click');
    await flushPromises();
    expect(document.body.textContent).toContain('Quy trình đăng ký tài khoản & xác thực mã OTP qua Email');
    document.querySelector('.mb-modal-close').click();
    await flushPromises();

    wrapper.unmount();
  });
});
