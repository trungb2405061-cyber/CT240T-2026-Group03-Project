import { httpClient } from './httpClient.js'

/**
 * Lấy danh sách phim đang kinh doanh.
 *
 * @param {string} keyword Từ khóa tìm kiếm
 * @returns {Promise<Array>}
 */
export function getMovies(keyword = '') {

    const normalizedKeyword = keyword.trim()

    // Không có từ khóa: lấy danh sách phim.
    if (normalizedKeyword === '') {
        return httpClient.get('/movies')
    }

    // Có từ khóa: gửi đến MovieService thông qua REST API.
    const params = new URLSearchParams({
        keyword: normalizedKeyword
    })

    return httpClient.get(
        `/movies?${params.toString()}`
    )
}
/**
 * Lấy chi tiết một phim theo mã.
 *
 * @param {string} maPhim Mã phim
 * @returns {Promise<Object>}
 */
export function getMovieDetail(maPhim) {

    const code = String(maPhim ?? '').trim()

    if (!code) {
        throw new Error('Mã phim không được để trống.')
    }

    return httpClient.get(
        `/movies/${encodeURIComponent(code)}`
    )
}
