import { httpClient } from './httpClient.js'

function encodeCode(value, name) {
    const code = String(value ?? '').trim()
    if (!code) {
        throw new Error(`${name} không được để trống.`)
    }
    return encodeURIComponent(code)
}

function getBaseUrl(maPhong) {
    const roomCode = encodeCode(maPhong, 'Mã phòng chiếu')
    return `/admin/rooms/${roomCode}/seats`
}

/**
 * Lấy danh sách ghế vật lý của phòng.
 */
export function getSeats(maPhong, token) {
    return httpClient.get(getBaseUrl(maPhong), { token })
}

/**
 * Thêm ghế vào phòng.
 */
export function createSeat(maPhong, data, token) {
    return httpClient.post(
        getBaseUrl(maPhong),
        data,
        { token }
    )
}

/**
 * Cập nhật loại ghế và phụ phí.
 */
export function updateSeat(maPhong, maGhe, data, token) {
    const baseUrl = getBaseUrl(maPhong)
    const seatCode = encodeCode(maGhe, 'Mã ghế')

    return httpClient.put(
        `${baseUrl}/${seatCode}`,
        data,
        { token }
    )
}

/**
 * Xóa ghế khỏi phòng.
 */
export function deleteSeat(maPhong, maGhe, token) {
    const baseUrl = getBaseUrl(maPhong)
    const seatCode = encodeCode(maGhe, 'Mã ghế')

    return httpClient.delete(
        `${baseUrl}/${seatCode}`,
        { token }
    )
}