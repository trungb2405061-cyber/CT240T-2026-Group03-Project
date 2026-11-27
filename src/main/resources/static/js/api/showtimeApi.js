import { httpClient } from './httpClient.js'

/**
 * Kiểm tra tiêu chí sắp xếp.
 */
function normalizeSort(sort = 'time') {
    const value = String(sort).trim().toLowerCase()
    if (value !== 'time' && value !== 'price') {
        throw new Error('Tiêu chí sắp xếp không hợp lệ.')
    }
    return value
}

/**
 * Lấy danh sách suất chiếu có thể đặt vé.
 *
 * @param {string} sort time hoặc price
 */
export function getAvailableShowtimes(sort = 'time') {
    const params = new URLSearchParams({
        sort: normalizeSort(sort)
    })
    return httpClient.get(`/showtimes/available?${params.toString()}`)
}

/**
 * Lấy danh sách suất chiếu theo phim.
 *
 * @param {string} maPhim Mã phim
 * @param {string} sort Tiêu chí sắp xếp
 */
export function getMovieShowtimes(maPhim, sort = 'time') {
    const code = String(maPhim ?? '').trim()
    if (!code) {
        throw new Error('Mã phim không được để trống.')
    }
    const params = new URLSearchParams({
        sort: normalizeSort(sort)
    })
    return httpClient.get(`/movies/${encodeURIComponent(code)}/showtimes?${params.toString()}`)
}

/**
 * Lấy chi tiết suất chiếu.
 *
 * @param {string} maSuatChieu Mã suất chiếu
 */
export function getShowtimeDetail(maSuatChieu) {
    const code = String(maSuatChieu ?? '').trim()
    if (!code) {
        throw new Error('Mã suất chiếu không được để trống.')
    }
    return httpClient.get(`/showtimes/${encodeURIComponent(code)}`)
}

/**
 * Lấy danh sách ghế và tình trạng ghế.
 *
 * @param {string} maSuatChieu Mã suất chiếu
 */
export function getShowtimeSeats(maSuatChieu) {
    const code = String(maSuatChieu ?? '').trim()
    if (!code) {
        throw new Error('Mã suất chiếu không được để trống.')
    }
    return httpClient.get(`/showtimes/${encodeURIComponent(code)}/seats`)
}
