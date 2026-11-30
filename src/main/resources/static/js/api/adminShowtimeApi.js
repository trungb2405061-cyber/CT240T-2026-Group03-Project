import { httpClient } from './httpClient.js'

const BASE_URL = '/admin/showtimes'
function encodeCode(value, name) {
    const code = String(value ?? '').trim()
    if (!code) {
        throw new Error(`${name} không được để trống.`)
    }
    return encodeURIComponent(code)
}

/**
 * Lấy toàn bộ suất chiếu.
 */
export function getShowtimes(token) {
    return httpClient.get(BASE_URL, { token })
}

/**
 * Lấy chi tiết suất chiếu.
 */
export function getShowtimeDetail(maSuatChieu, token) {
    const code = encodeCode(maSuatChieu, 'Mã suất chiếu')
    return httpClient.get(`${BASE_URL}/${code}`, { token })
}

/**
 * Tạo suất chiếu.
 */
export function createShowtime(data, token) {
    return httpClient.post(BASE_URL, data, { token })
}

/**
 * Cập nhật thời gian chiếu.
 */
export function updateShowtimeTime(maSuatChieu, data, token) {
    const code = encodeCode(maSuatChieu, 'Mã suất chiếu')
    return httpClient.put(
        `${BASE_URL}/${code}/time`,
        data,
        { token }
    )
}

/**
 * Cập nhật giá vé cơ bản.
 */
export function updateShowtimePrice(maSuatChieu, data, token) {
    const code = encodeCode(maSuatChieu, 'Mã suất chiếu')
    return httpClient.put(
        `${BASE_URL}/${code}/price`,
        data,
        { token }
    )
}

/**
 * Đổi phòng chiếu.
 */
export function updateShowtimeRoom(maSuatChieu, data, token) {
    const code = encodeCode(maSuatChieu, 'Mã suất chiếu')
    return httpClient.put(
        `${BASE_URL}/${code}/room`,
        data,
        { token }
    )
}

/**
 * Cập nhật trạng thái theo quy tắc nghiệp vụ.
 */
export function updateShowtimeStatus(maSuatChieu, data, token) {
    const code = encodeCode(maSuatChieu, 'Mã suất chiếu')
    return httpClient.put(
        `${BASE_URL}/${code}/status`,
        data,
        { token }
    )
}

/**
 * Hủy suất chiếu.
 */
export function cancelShowtime(maSuatChieu, token) {
    const code = encodeCode(maSuatChieu, 'Mã suất chiếu')
    return httpClient.post(
        `${BASE_URL}/${code}/cancel`,
        {},
        { token }
    )
}