<script setup>
import { ref, onMounted } from 'vue';
import { useContainer } from '../../core/container';

const { adminApi, notifier } = useContainer();
const requests = ref([]);
const loading = ref(true);

const statusLabels = {
  new: 'Mới tiếp nhận',
  contacted: 'Đã liên hệ',
  completed: 'Hoàn tất',
  cancelled: 'Đã hủy'
};

const fetchRequests = async () => {
  loading.value = true;
  try {
    const res = await adminApi.listBookingRequests();
    if (res.status === 200) requests.value = res.data || [];
  } catch (e) {
    notifier.error(e.message || 'Không tải được danh sách yêu cầu.');
  } finally {
    loading.value = false;
  }
};

const updateStatus = async (req, nextStatus) => {
  try {
    await adminApi.updateBookingRequestStatus(req.id, nextStatus);
    req.status = nextStatus;
  } catch (e) {
    notifier.error(e.message || 'Không cập nhật được trạng thái.');
  }
};

onMounted(fetchRequests);
</script>

<template>
  <div class="admin-page">
    <div class="admin-header">
      <h1>Yêu Cầu Đăng Ký Khám Nhanh</h1>
      <div class="header-actions">
        <router-link to="/admin" class="btn btn-outline btn-sm">← Dashboard</router-link>
        <button type="button" class="btn btn-primary btn-sm" @click="fetchRequests">Làm mới</button>
      </div>
    </div>

    <div v-if="loading" class="empty-box">Đang tải yêu cầu...</div>

    <div v-else-if="requests.length" class="table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>#</th>
            <th>Người gửi</th>
            <th>Số điện thoại</th>
            <th>Chuyên khoa</th>
            <th>Ngày dự kiến</th>
            <th>Ghi chú</th>
            <th>Trạng thái</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in requests" :key="r.id">
            <td>#{{ r.id }}</td>
            <td><strong>{{ r.fullName }}</strong></td>
            <td>{{ r.phone }}</td>
            <td>{{ r.specialtyName }}</td>
            <td>{{ r.preferredDate }}</td>
            <td>{{ r.note || '—' }}</td>
            <td>
              <select
                class="status-select"
                :value="r.status"
                @change="updateStatus(r, $event.target.value)"
              >
                <option v-for="(label, key) in statusLabels" :key="key" :value="key">{{ label }}</option>
              </select>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-else class="empty-box">
      Chưa có yêu cầu đăng ký khám nhanh nào từ trang chủ.
    </div>
  </div>
</template>

<style scoped>
.admin-page { max-width: 1120px; margin: 0 auto; padding: 2rem 1.5rem; }
.admin-header { display: flex; justify-content: space-between; align-items: center; gap: 1rem; margin-bottom: 1.5rem; flex-wrap: wrap; }
.admin-header h1 { font-size: 1.4rem; font-weight: 800; color: var(--primary-dark); }
.header-actions { display: flex; gap: 0.5rem; }
.table-wrap { overflow-x: auto; border: 1px solid var(--border-color); border-radius: 12px; background: #fff; }
.data-table { width: 100%; min-width: 720px; border-collapse: collapse; }
.data-table th, .data-table td { padding: 0.8rem 1rem; text-align: left; border-bottom: 1px solid var(--border-color); font-size: 0.9rem; }
.data-table th { background: var(--primary-soft); font-weight: 700; color: var(--primary-dark); }
.status-select { padding: 0.35rem 0.6rem; border: 1.5px solid var(--border-color); border-radius: 8px; font-size: 0.84rem; font-weight: 600; background: #fff; }
.btn-sm { min-height: 38px; padding: 0.4rem 1rem; font-size: 0.85rem; }
.empty-box { background: #fff; border: 1px dashed var(--border-color); border-radius: 12px; padding: 2.5rem; text-align: center; color: var(--text-secondary); }
</style>
