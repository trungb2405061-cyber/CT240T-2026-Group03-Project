import { httpClient } from './httpClient.js'

/**
 * Chuẩn hóa mã đơn đặt vé trước khi gọi REST API.
 *
 * @param {string} maDon Mã đơn đặt vé
 * @returns {string} Mã đơn đã loại bỏ khoảng trắng đầu/cuối
 */
function normalizeBookingId(maDon) {
    const code = String(maDon ?? '').trim()

    if (!code) {
        throw new Error('Mã đơn đặt vé không được để trống.')
    }

    return code
}

/**
 * Kiểm tra Bearer Token trước khi gửi request yêu cầu xác thực.
 *
 * @param {string} token Bearer Token
 */
function requireToken(token) {
    if (typeof token !== 'string' || token.trim() === '') {
        throw new Error('Bạn cần đăng nhập để thực hiện thao tác này.')
    }
}

/**
 * Lấy danh sách lịch sử đặt vé của khách hàng đang đăng nhập.
 *
 * GET /api/bookings/me
 *
 * @param {string} token Bearer Token của khách hàng
 * @param {Object} options Tùy chọn bổ sung (ví dụ: signal)
 * @returns {Promise<Array<Object>>} Danh sách BookingResponse
 */
export function getMyBookings(token, options = {}) {
    requireToken(token)

    return httpClient.get('/bookings/me', {
        ...options,
        token,
    })
}

/**
 * Lấy chi tiết một đơn đặt vé thuộc khách hàng đang đăng nhập.
 *
 * GET /api/bookings/{maDon}
 *
 * @param {string} maDon Mã đơn đặt vé
 * @param {string} token Bearer Token của khách hàng
 * @param {Object} options Tùy chọn bổ sung (ví dụ: signal)
 * @returns {Promise<Object>} BookingResponse
 */
export function getBookingDetail(maDon, token, options = {}) {
    const code = normalizeBookingId(maDon)
    requireToken(token)

    return httpClient.get(
        `/bookings/${encodeURIComponent(code)}`,
        {
            ...options,
            token,
        }
    )
}

/**
 * Hủy toàn bộ đơn đặt vé chưa thanh toán của khách hàng đang đăng nhập.
 *
 * POST /api/bookings/{maDon}/cancel
 * Không gửi mã khách hàng hoặc dữ liệu thừa trong Request Body.
 *
 * @param {string} maDon Mã đơn đặt vé cần hủy
 * @param {string} token Bearer Token của khách hàng
 * @param {Object} options Tùy chọn bổ sung (ví dụ: signal)
 * @returns {Promise<Object>} BookingResponse sau khi hủy
 */
export function cancelBooking(maDon, token, options = {}) {
    const code = normalizeBookingId(maDon)
    requireToken(token)

    return httpClient.post(
        `/bookings/${encodeURIComponent(code)}/cancel`,
        undefined,
        {
            ...options,
            token,
        }
    )
}

/**
 * Module API quản lý đơn đặt vé dùng chung cho Thành viên 3.
 */
export const bookingManagementApi = {
    getMyBookings,
    getBookingDetail,
    cancelBooking,
}
