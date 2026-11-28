import { httpClient } from './httpClient.js'
/**
 * Tạo đơn đặt vé.
 *
 * @param {string} maSuatChieu Mã suất chiếu
 * @param {Array<string>} danhSachMaGhe Danh sách mã ghế
 * @param {string} token Bearer Token
 * @returns {Promise<Object>} BookingResponse
 */
export function createBooking( maSuatChieu,danhSachMaGhe, token) {
    const code = String(maSuatChieu ?? '').trim()
    if (!code) {
        throw new Error('Mã suất chiếu không được để trống.')
    }
    if (!Array.isArray(danhSachMaGhe) ||
        danhSachMaGhe.length === 0) {
        throw new Error('Bạn chưa chọn ghế.')
    }
    if (!token) {
        throw new Error('Bạn cần đăng nhập để đặt vé.')
    }
    // Chỉ gửi hai trường theo CreateBookingRequest.
    const requestBody = {
        maSuatChieu: code,
        danhSachMaGhe: [...danhSachMaGhe]
    }
    return httpClient.post('/bookings', requestBody,{ token })
}
/**
 * Lấy lịch sử đặt vé của khách hàng hiện tại.
 *
 * Sử dụng để đối chiếu khi request đặt vé bị mất kết nối
 * và chưa xác định được backend đã tạo đơn hay chưa.
 *
 * @param {string} token Bearer Token
 */
export function getMyBookings(token) {
    if (!token) {
        throw new Error('Bạn cần đăng nhập.')
    }
    return httpClient.get('/bookings/me', { token } )
}
