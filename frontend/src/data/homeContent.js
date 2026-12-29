/**
 * Nội dung trang chủ tách riêng giữa:
 * - Dữ liệu THẬT phản ánh đúng nghiệp vụ / database của MedBooking (isSample: false)
 * - Dữ liệu MẪU minh họa cho các mục chưa có bảng DB/API (isSample: true) — luôn gắn nhãn "Dữ liệu mẫu" trên UI.
 * Tuyệt đối KHÔNG tự bịa thành tích lịch sử (vd: "24+ năm", "5 triệu lượt khám"), thông số máy chưa kiểm chứng hay lời khen bệnh nhân giả.
 */

export const VALUE_PROPOSITIONS = [
  {
    id: 'concurrency',
    icon: 'shield',
    title: 'Chống đặt trùng ca',
    desc: 'Khóa giao dịch theo từng ca khám giúp số lượt đặt không bao giờ vượt quá suất tối đa của bác sĩ.'
  },
  {
    id: 'transparent-fee',
    icon: 'tag',
    title: 'Phí khám niêm yết rõ',
    desc: 'Mức phí cố định từng bác sĩ từ 350.000đ đến 600.000đ hiển thị trực tiếp trước khi bạn đặt lịch.'
  },
  {
    id: 'payment',
    icon: 'card',
    title: 'Thanh toán linh hoạt',
    desc: 'Hỗ trợ tiền mặt tại quầy hoặc thẻ trực tuyến (Stripe), tự động giữ suất trong 15 phút chờ thanh toán.'
  },
  {
    id: 'refund-policy',
    icon: 'refresh',
    title: 'Đổi & hủy minh bạch',
    desc: 'Luôn xem trước số tiền hoàn dự kiến trước khi hủy: ≥ 24 giờ hoàn 100%, 2–24 giờ trừ 30% phí hủy muộn.'
  }
];

export const CANCELLATION_POLICIES = [
  {
    id: 'early',
    tone: 'ok',
    badge: 'Trước ≥ 24 giờ',
    title: 'Hoàn 100% phí khám',
    detail: 'Áp dụng cho lịch đã thanh toán. Nếu thanh toán bằng thẻ (Stripe), trừ phí xử lý thẻ 10.000đ.'
  },
  {
    id: 'late',
    tone: 'warn',
    badge: 'Từ 2 giờ đến < 24 giờ',
    title: 'Trừ 30% phí hủy muộn',
    detail: 'Hoàn 70% tiền khám đã thanh toán. Giao dịch bằng thẻ (Stripe) trừ thêm tối đa 10.000đ (không âm).'
  },
  {
    id: 'blocked',
    tone: 'danger',
    badge: 'Dưới 2 giờ / Đã quá giờ',
    title: 'Không hỗ trợ hủy trực tuyến',
    detail: 'Lịch đã hoàn thành, đã hủy hoặc sắp diễn ra dưới 2 giờ không thể hủy online. Đơn chưa thanh toán tự thu hồi sau 15 phút.'
  }
];

export const BOOKING_STEPS = [
  { step: '1', title: 'Chọn bác sĩ & ca trống', desc: 'Xem phí niêm yết và số suất còn lại trước khi đặt.' },
  { step: '2', title: 'Giữ chỗ trong 15 phút', desc: 'Thanh toán tiền mặt tại quầy hoặc thẻ trực tuyến (Stripe).' },
  { step: '3', title: 'Nhận email xác nhận', desc: 'Dễ dàng đổi lịch hoặc xem trước tiền hoàn nếu cần hủy.' }
];

export const EQUIPMENT_ITEMS = [
  {
    id: 'ct-photon',
    isSample: true,
    visual: 'ct',
    code: 'CT-MAU',
    name: 'Hệ thống chụp CT chẩn đoán',
    shortDesc: 'Nhóm thiết bị cắt lớp vi tính hỗ trợ bác sĩ quan sát cấu trúc mô, xương và mạch máu khi cần khảo sát chuyên sâu.',
    category: 'Chẩn đoán hình ảnh',
    relatedSpecialties: ['Tim Mạch', 'Thần Kinh', 'Cơ Xương Khớp'],
    highlights: [
      'Thường được bác sĩ chỉ định khi cần đánh giá chi tiết tổn thương vùng đầu, ngực, bụng hoặc xương khớp.',
      'Người bệnh cần thông báo trước nếu đang mang thai, dị ứng thuốc cản quang hoặc có bệnh lý nền.',
      'Kết quả và chỉ định thực hiện luôn do bác sĩ chuyên khoa quyết định sau khi thăm khám trực tiếp.'
    ],
    note: 'Dữ liệu mẫu: Cơ sở dữ liệu MedBooking chưa lưu danh mục thiết bị thật, thông số máy và model cụ thể chưa được cập nhật.'
  },
  {
    id: 'mri-3t',
    isSample: true,
    visual: 'mri',
    code: 'MRI-MAU',
    name: 'Hệ thống cộng hưởng từ (MRI)',
    shortDesc: 'Phương pháp tạo ảnh bằng từ trường không dùng tia X, thường hỗ trợ khảo sát hệ thần kinh, não bộ và mô mềm.',
    category: 'Thần kinh & Cơ xương khớp',
    relatedSpecialties: ['Thần Kinh', 'Cơ Xương Khớp'],
    highlights: [
      'Hữu ích trong đánh giá dây chằng, sụn khớp, cột sống và các bất thường vùng thần kinh.',
      'Trước khi chụp cần tháo bỏ vật dụng kim loại và báo bác sĩ nếu có thiết bị cấy ghép trong cơ thể.',
      'Thời gian chụp và yêu cầu chuẩn bị thay đổi tùy từng vùng khảo sát.'
    ],
    note: 'Dữ liệu mẫu: Thông tin mang tính minh họa chuyên mục thiết bị, chưa liên kết lịch chụp trực tuyến hoặc model máy thật.'
  },
  {
    id: 'dsa',
    isSample: true,
    visual: 'dsa',
    code: 'DSA-MAU',
    name: 'Hệ thống chụp mạch số hóa (DSA)',
    shortDesc: 'Hệ thống hỗ trợ hiển thị hình ảnh mạch máu rõ nét, phục vụ theo dõi và can thiệp chuyên khoa tim mạch.',
    category: 'Tim mạch can thiệp',
    relatedSpecialties: ['Tim Mạch'],
    highlights: [
      'Hỗ trợ bác sĩ đánh giá vị trí hẹp, tắc nghẽn hoặc bất thường của hệ mạch máu.',
      'Là kỹ thuật chuyên sâu, chỉ thực hiện tại cơ sở có chỉ định và theo dõi sát của ê-kíp chuyên môn.',
      'Bệnh nhân có triệu chứng đau ngực dữ dội hoặc khó thở cấp cần gọi 115 thay vì chờ đặt lịch.'
    ],
    note: 'Dữ liệu mẫu: Chưa có hồ sơ thiết bị thực tế hay chứng chỉ đi kèm trong cơ sở dữ liệu dự án.'
  }
];

export const NEWS_ITEMS = [
  {
    id: 'otp-flow',
    isSample: true,
    featured: true,
    date: 'Hướng dẫn hệ thống',
    readTime: '2 phút đọc',
    tag: 'Hướng dẫn',
    title: 'Quy trình đăng ký tài khoản & xác thực mã OTP qua Email',
    summary: 'Hướng dẫn bệnh nhân tạo tài khoản, nhập mã OTP hiệu lực 5 phút và đặt lịch khám trực tuyến an toàn.',
    keyPoints: [
      'Mã OTP được gửi về email đăng ký và có hiệu lực trong 5 phút.',
      'Hệ thống giới hạn số lần gửi lại mã (tối đa 5 lần / giờ) để tránh spam.',
      'Chỉ sau khi xác thực email thành công, bệnh nhân mới đặt được lịch khám.'
    ],
    paragraphs: [
      'Để đảm bảo mỗi lịch khám đều gắn với đúng người bệnh, MedBooking yêu cầu xác thực địa chỉ email bằng mã OTP một lần trước khi đăng nhập và đặt lịch.',
      'Mã OTP trong hệ thống được băm bảo mật (BCrypt), tự động hết hạn sau 5 phút. Nếu chưa thấy email, bạn nên kiểm tra hộp thư rác (Spam) trước khi nhấn gửi lại.',
      'Sau khi đặt lịch thành công, hệ thống gửi email xác nhận đầy đủ thông tin: bác sĩ phụ trách, chuyên khoa, ngày giờ khám, triệu chứng đã mô tả và mức phí niêm yết.'
    ],
    ctaLabel: 'Đi tới Đăng nhập / Đăng ký',
    ctaRoute: '/auth'
  },
  {
    id: 'auto-expire-15m',
    isSample: true,
    featured: false,
    date: 'Chính sách giữ chỗ',
    readTime: '1 phút đọc',
    tag: 'Chính sách',
    title: 'Lưu ý thời gian giữ suất 15 phút cho đơn chờ thanh toán',
    summary: 'Các lịch ở trạng thái pending chưa thanh toán quá 15 phút sẽ tự động trả lại suất trống.',
    keyPoints: [
      'Mỗi ca khám có giới hạn số bệnh nhân tối đa (3–5 suất tùy ca mẫu).',
      'Đơn chờ thanh toán (pending) giữ chỗ tối đa 15 phút.',
      'Hệ thống tự quét mỗi 5 phút để hủy đơn quá hạn và mở lại suất trống.'
    ],
    paragraphs: [
      'Nhằm tránh tình trạng giữ chỗ ảo khiến người bệnh thật không còn khung giờ phù hợp, MedBooking chỉ giữ tạm suất khám trong vòng 15 phút kể từ khi tạo đơn.',
      'Bạn có thể hoàn tất bằng tiền mặt tại quầy hoặc thanh toán thẻ trực tuyến qua Stripe để lịch hẹn chuyển sang trạng thái đã xác nhận (confirmed).'
    ],
    ctaLabel: 'Tìm bác sĩ & đặt lịch',
    ctaScroll: 'bac-si'
  },
  {
    id: 'cancel-preview',
    isSample: true,
    featured: false,
    date: 'Quy định hoàn tiền',
    readTime: '2 phút đọc',
    tag: 'Quy định',
    title: 'Cách xem trước tiền hoàn dự kiến trước khi hủy lịch khám',
    summary: 'Hệ thống tính rõ phần trăm hoàn tiền và phí xử lý thẻ (nếu có) trước khi bạn xác nhận hủy.',
    keyPoints: [
      'Trước ≥ 24 giờ: hoàn 100% tiền khám (thẻ Stripe trừ 10.000đ phí xử lý).',
      'Từ 2 giờ đến dưới 24 giờ: trừ 30% phí hủy muộn (thẻ trừ tối đa 10.000đ).',
      'Dưới 2 giờ hoặc đã quá giờ bắt đầu khám: không hỗ trợ hủy trực tuyến.'
    ],
    paragraphs: [
      'Trước khi xác nhận hủy bất kỳ lịch khám nào, trang Hồ sơ bệnh nhân sẽ gọi API xem trước tiền hoàn (cancellation-preview) để bạn biết rõ điều kiện và số tiền nhận lại.',
      'Lịch đã hoàn thành (completed) hoặc đã hủy (cancelled) là trạng thái cuối và không thể hủy lại hay đổi sang ca khác.'
    ],
    ctaLabel: 'Mở Hồ sơ bệnh nhân',
    ctaRoute: '/profile'
  },
  {
    id: 'emergency-115',
    isSample: true,
    featured: false,
    date: 'Khuyến cáo an toàn',
    readTime: '1 phút đọc',
    tag: 'An toàn y tế',
    title: 'Khi nào cần gọi cấp cứu 115 thay vì đặt lịch khám chờ?',
    summary: 'Dấu hiệu nguy kịch như đau ngực dữ dội, khó thở cấp, ngất hoặc chảy máu nặng cần cấp cứu ngay.',
    keyPoints: [
      'Đau thắt ngực dữ dội, lan ra tay trái hoặc hàm.',
      'Khó thở cấp tính, tím tái, lơ mơ hoặc ngất xỉu đột ngột.',
      'Chảy máu nặng không cầm được hoặc chấn thương nghiêm trọng.'
    ],
    paragraphs: [
      'Hệ thống đặt lịch trực tuyến MedBooking chỉ phục vụ các lượt khám theo kế hoạch. Trong các tình huống nguy kịch, thời gian chờ khung giờ hẹn có thể gây nguy hiểm.',
      'Vui lòng gọi ngay tổng đài cấp cứu quốc gia 115 hoặc nhờ người thân đưa đến khoa cấp cứu của cơ sở y tế gần nhất. Mọi nội dung trên website không thay thế chẩn đoán của bác sĩ.'
    ],
    ctaLabel: 'Tôi đã hiểu',
    ctaClose: true
  }
];

export const PORTAL_FEATURES = [
  { icon: 'calendar', title: 'Đặt lịch trực tuyến 24/7', desc: 'Xem khung giờ còn trống và đặt suất trực tiếp trên web.' },
  { icon: 'history', title: 'Theo dõi lịch sử khám', desc: 'Xem trạng thái pending, confirmed, completed và cancelled.' },
  { icon: 'card', title: 'Thanh toán minh bạch', desc: 'Chọn tiền mặt tại quầy hoặc thẻ trực tuyến (Stripe).' },
  { icon: 'doctor', title: 'Cổng Bác sĩ & Quản trị', desc: 'Quản lý lịch làm việc tuần và vận hành phòng khám tách biệt.' }
];

export const LOCATION_INFO = {
  isSample: true,
  hospitalName: 'Bệnh viện Đa khoa MedBooking',
  address: 'Chưa cập nhật địa chỉ chính thức (dữ liệu mẫu — vui lòng cấu hình trong hệ thống)',
  hours: 'Khung giờ ca khám mẫu: 08:00–11:00 và 13:30–16:00',
  emergency: '115',
  note: 'Dự án chưa có bảng dữ liệu địa chỉ/bản đồ thật. Khi có tọa độ chính thức có thể thay thế tại đây.'
};
