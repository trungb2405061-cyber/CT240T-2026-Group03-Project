/**
 * Các hàm quản lý dữ liệu phiên xác thực.
 *
 * sessionStorage chỉ được sử dụng trong phạm vi demo đồ án, không phải giải pháp production.
 */

const STORAGE_KEY = 'cinema-booking.auth-session'

const SUPPORTED_ROLES = [
  'KHACH_HANG',
  'QUAN_LY',
]

/**
 * Kiểm tra cấu trúc và thời hạn của phiên.
 */
function isValidSession(session) {
  return (
    session !== null &&
    typeof session === 'object' &&
    typeof session.accessToken === 'string' &&
    session.accessToken.length > 0 &&
    session.tokenType === 'Bearer' &&
    typeof session.maTaiKhoan === 'string' &&
    session.maTaiKhoan.length > 0 &&
    SUPPORTED_ROLES.includes(session.vaiTro) &&
    Number.isFinite(session.expiresAt) &&
    session.expiresAt > Date.now()
  )
}

/**
 * Chuyển LoginResponse thành phiên frontend.
 *
 * expiresIn: thời hạn tính bằng giây.
 * expiresAt: thời điểm hết hạn tính bằng mili giây.
 */
export function createSession(loginResponse) {
  if (
    !loginResponse ||
    !Number.isFinite(loginResponse.expiresIn) ||
    loginResponse.expiresIn <= 0
  ) {
    throw new Error(
      'Thông tin phiên đăng nhập không hợp lệ.',
    )
  }

  const session = {
    accessToken: loginResponse.accessToken,
    tokenType: loginResponse.tokenType,
    maTaiKhoan: loginResponse.maTaiKhoan,
    vaiTro: loginResponse.vaiTro,
    expiresAt:
      Date.now() + loginResponse.expiresIn * 1000,
  }

  if (!isValidSession(session)) {
    throw new Error(
      'Dữ liệu đăng nhập từ máy chủ không hợp lệ.',
    )
  }

  return session
}

/**
 * Đọc phiên đã lưu khi tải lại trang.
 */
export function readSession() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)

    if (!raw) {
      return null
    }

    const session = JSON.parse(raw)

    return isValidSession(session)
      ? session
      : null
  } catch {
    return null
  }
}

/**
 * Lưu hoặc xóa phiên đăng nhập.
 */
export function writeSession(session) {
  try {
    if (session) {
      sessionStorage.setItem(
        STORAGE_KEY,
        JSON.stringify(session),
      )
    } else {
      sessionStorage.removeItem(STORAGE_KEY)
    }
  } catch {
    // Nếu trình duyệt không cho phép sessionStorage, ứng dụng vẫn có thể duy trì phiên trong React.
  }
}
