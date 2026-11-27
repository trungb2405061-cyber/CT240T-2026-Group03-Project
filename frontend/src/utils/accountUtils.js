/**
 * Các hàm hỗ trợ biểu mẫu tài khoản.
 */

/**
 * Dữ liệu ban đầu của biểu mẫu hồ sơ.
 */
export const EMPTY_PROFILE = {
  hoTen: '',
  email: '',
  soDienThoai: '',
  ngaySinh: '',
  diaChi: '',
  gioiTinh: '',
}

/**
 * Chuyển AccountResponse thành dữ liệu biểu mẫu.
 */
export function toProfileForm(account = {}) {
  return {
    hoTen: account.hoTen ?? '',
    email: account.email ?? '',
    soDienThoai: account.soDienThoai ?? '',
    ngaySinh: account.ngaySinh ?? '',
    diaChi: account.diaChi ?? '',
    gioiTinh: account.gioiTinh ?? '',
  }
}

/**
 * Tạo Request Body đúng UpdateProfileRequest.
 *
 * Chỉ gửi các trường được backend cho phép.
 */
export function toProfilePayload(form) {
  return {
    hoTen: form.hoTen.trim(),

    email: form.email.trim(),

    soDienThoai: form.soDienThoai.trim(),

    ngaySinh: form.ngaySinh || null,

    diaChi: form.diaChi.trim() || null,

    gioiTinh: form.gioiTinh.trim() || null,
  }
}

/**
 * Kiểm tra định dạng email.
 */
export function isValidEmail(email) {
  const pattern =
    /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/

  return pattern.test(email.trim())
}

/**
 * Kiểm tra dữ liệu tài khoản trước khi gửi API.
 *
 * Backend vẫn là nơi kiểm tra nghiệp vụ cuối cùng.
 */
export function validateProfile(form) {
  if (!form.hoTen.trim()) {
    return 'Họ tên không được để trống.'
  }

  if (!isValidEmail(form.email)) {
    return 'Địa chỉ email không hợp lệ.'
  }

  const phone =
    form.soDienThoai.replace(/\s+/g, '')

  const phonePattern =
    /^(0[0-9]{9}|\+84[0-9]{9})$/

  if (!phonePattern.test(phone)) {
    return 'Số điện thoại phải gồm 10 chữ số bắt đầu bằng 0 hoặc sử dụng mã +84.'
  }

  if (form.ngaySinh) {
    const now = new Date()

    const year = now.getFullYear()

    const month = String(
      now.getMonth() + 1,
    ).padStart(2, '0')

    const day = String(
      now.getDate(),
    ).padStart(2, '0')

    const today = `${year}-${month}-${day}`

    if (form.ngaySinh > today) {
      return 'Ngày sinh không được ở tương lai.'
    }
  }

  return null
}

/**
 * Kiểm tra mật khẩu mới.
 */
export function validateNewPassword(password) {
  if (!password.trim()) {
    return 'Mật khẩu không được để trống.'
  }

  if (password.length < 8) {
    return 'Mật khẩu phải có ít nhất 8 ký tự.'
  }

  return null
}

/**
 * Chuyển mã vai trò thành tên dễ đọc.
 */
export function getRoleLabel(role) {
  const labels = {
    KHACH_HANG: 'Khách hàng',
    QUAN_LY: 'Quản lý',
  }

  return labels[role] || 'Không xác định'
}

/**
 * Lấy thông báo lỗi phù hợp để hiển thị.
 */
export function getApiErrorMessage(error) {
  if (error?.error === 'UNAUTHENTICATED') {
    return 'Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.'
  }

  if (error?.error === 'FORBIDDEN') {
    return 'Bạn không có quyền thực hiện thao tác này.'
  }

  return error?.message ||
    'Đã xảy ra lỗi. Vui lòng thử lại.'
}

/**
 * Xác định đường dẫn sau khi đăng nhập.
 *
 * Chỉ cho phép quay lại những route nội bộ đã được xác định trong Công việc IV.
 */
export function getLoginDestination(role, from) {
  // Sau này sẽ đổi đích mặc định của quản lý thành /admin.
  if (role === 'QUAN_LY') {
    return {
      to: '/profile',
      state: undefined,
    }
  }

  const pathname = from?.pathname

  const allowedPaths = [
    /^\/$/,
    /^\/movies$/,
    /^\/movies\/[^/]+$/,
    /^\/showtimes$/,
    /^\/showtimes\/[^/]+$/,
    /^\/showtimes\/[^/]+\/seats$/,
    /^\/bookings$/,
    /^\/bookings\/[^/]+$/,
    /^\/profile$/,
    /^\/profile\/password$/,
  ]

  if (
    role === 'KHACH_HANG' &&
    typeof pathname === 'string' &&
    allowedPaths.some(
      (pattern) => pattern.test(pathname),
    )
  ) {
    return {
      to: {
        pathname,
        search: from.search || '',
        hash: from.hash || '',
      },
      state: from.state,
    }
  }

  return {
    to: '/movies',
    state: undefined,
  }
}
