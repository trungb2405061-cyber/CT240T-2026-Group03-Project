import { httpClient } from './httpClient.js'

const BASE_URL = '/admin/rooms'
function encodeCode(value, name) {
    const code = String(value ?? '').trim()
    if (!code) {
        throw new Error(`${name} không được để trống.`)
    }
    return encodeURIComponent(code)
}

/**
 * Lấy danh sách phòng chiếu.
 */
export function getRooms(token) {
    return httpClient.get(BASE_URL, { token })
}

/**
 * Lấy chi tiết phòng chiếu.
 */
export function getRoomDetail(maPhong, token) {
    const code = encodeCode(maPhong, 'Mã phòng chiếu')
    return httpClient.get(`${BASE_URL}/${code}`, { token })
}

/**
 * Tạo phòng chiếu.
 */
export function createRoom(data, token) {
    return httpClient.post(BASE_URL, data, { token })
}

/**
 * Cập nhật tên phòng chiếu.
 */
export function updateRoom(maPhong, data, token) {
    const code = encodeCode(maPhong, 'Mã phòng chiếu')
    return httpClient.put(`${BASE_URL}/${code}`, data, { token })
}

/**
 * Cập nhật trạng thái phòng chiếu.
 */
export function updateRoomStatus(maPhong, data, token) {
    const code = encodeCode(maPhong, 'Mã phòng chiếu')
    return httpClient.put( `${BASE_URL}/${code}/status`, data, { token })
}