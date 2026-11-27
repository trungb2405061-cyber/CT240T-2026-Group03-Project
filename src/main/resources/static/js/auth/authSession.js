/**
 * Quản lý dữ liệu phiên xác thực trong sessionStorage.
 */

const STORAGE_KEY = 'cinema-booking.auth-session'

const SUPPORTED_ROLES = [
    'KHACH_HANG',
    'QUAN_LY',
]


/**
 * Kiểm tra cấu trúc và thời hạn của phiên đăng nhập.
 */
export function isValidSession(session) {

    return Boolean(
        session &&
        typeof session === 'object' &&

        typeof session.accessToken === 'string' &&
        session.accessToken.trim() !== '' &&

        session.tokenType === 'Bearer' &&

        typeof session.maTaiKhoan === 'string' &&
        session.maTaiKhoan.trim() !== '' &&

        SUPPORTED_ROLES.includes(session.vaiTro) &&

        Number.isFinite(session.expiresAt) &&
        session.expiresAt > Date.now()
    )
}


/**
 * Tạo phiên frontend từ LoginResponse của backend.
 */
export function createSession(loginResponse) {

    if (
        !loginResponse ||
        !Number.isFinite(loginResponse.expiresIn) ||
        loginResponse.expiresIn <= 0
    ) {

        throw new Error(
            'Thông tin phiên đăng nhập không hợp lệ.'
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
            'Máy chủ trả về phiên đăng nhập không hợp lệ.'
        )
    }

    return session
}


/**
 * Đọc phiên đã lưu trong trình duyệt.
 */
export function readSession() {

    try {

        const rawSession =
            sessionStorage.getItem(STORAGE_KEY)

        if (!rawSession) {
            return null
        }

        const session = JSON.parse(rawSession)

        if (!isValidSession(session)) {

            removeSession()

            return null
        }

        return session

    } catch {

        // Phiên không đọc được hoặc JSON bị sai định dạng.
        removeSession()

        return null
    }
}


/**
 * Lưu phiên đăng nhập.
 */
export function saveSession(session) {

    if (!isValidSession(session)) {

        throw new Error(
            'Không thể lưu phiên đăng nhập không hợp lệ.'
        )
    }

    try {

        sessionStorage.setItem(
            STORAGE_KEY,
            JSON.stringify(session)
        )

    } catch {

        throw new Error(
            'Trình duyệt không cho phép lưu phiên đăng nhập.'
        )
    }
}


/**
 * Xóa phiên đăng nhập đã lưu.
 */
export function removeSession() {

    try {

        sessionStorage.removeItem(STORAGE_KEY)

    } catch {

        // Không làm gián đoạn việc xóa phiên trong bộ nhớ
        // nếu trình duyệt không cho phép truy cập storage.
    }
}