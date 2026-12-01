import { httpClient } from './httpClient.js'

const BASE_URL = '/admin/movies'

function encodeMovieCode(maPhim) {
    const code = String(maPhim ?? '').trim()
    if (!code) {
        throw new Error('Mã phim không được để trống.')
    }
    return encodeURIComponent(code)
}

/**
 * Lấy toàn bộ danh sách phim trong khu vực quản lý (bao gồm phim đã ngừng kinh doanh).
 *
 * @param {string} token Access token của tài khoản QUAN_LY
 * @returns {Promise<Array>}
 */
export function getMovies(token) {
    return httpClient.get(BASE_URL, { token })
}

/**
 * Lấy thông tin chi tiết một phim theo mã trong khu vực quản lý.
 *
 * @param {string} maPhim Mã phim
 * @param {string} token Access token của tài khoản QUAN_LY
 * @returns {Promise<Object>}
 */
export function getMovieDetail(maPhim, token) {
    const code = encodeMovieCode(maPhim)
    return httpClient.get(`${BASE_URL}/${code}`, { token })
}

/**
 * Thêm phim mới.
 *
 * @param {Object} data Dữ liệu theo CreateMovieRequest
 * @param {string} token Access token của tài khoản QUAN_LY
 * @returns {Promise<Object>}
 */
export function createMovie(data, token) {
    return httpClient.post(BASE_URL, data, { token })
}

/**
 * Cập nhật thông tin quản lý của một phim hiện có.
 *
 * @param {string} maPhim Mã phim cần cập nhật
 * @param {Object} data Dữ liệu theo UpdateMovieRequest
 * @param {string} token Access token của tài khoản QUAN_LY
 * @returns {Promise<Object>}
 */
export function updateMovie(maPhim, data, token) {
    const code = encodeMovieCode(maPhim)
    return httpClient.put(`${BASE_URL}/${code}`, data, { token })
}

/**
 * Ngừng kinh doanh một phim.
 *
 * @param {string} maPhim Mã phim
 * @param {string} token Access token của tài khoản QUAN_LY
 * @returns {Promise<Object>}
 */
export function deactivateMovie(maPhim, token) {
    const code = encodeMovieCode(maPhim)
    return httpClient.post(`${BASE_URL}/${code}/deactivate`, undefined, { token })
}

/**
 * Mở lại kinh doanh một phim đã ngừng kinh doanh.
 *
 * @param {string} maPhim Mã phim
 * @param {string} token Access token của tài khoản QUAN_LY
 * @returns {Promise<Object>}
 */
export function activateMovie(maPhim, token) {
    const code = encodeMovieCode(maPhim)
    return httpClient.post(`${BASE_URL}/${code}/activate`, undefined, { token })
}
