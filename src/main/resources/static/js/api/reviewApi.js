import { httpClient } from './httpClient.js'

function code(value) {
    const normalized = String(value ?? '').trim()

    if (!normalized) {
        throw new Error('Thiếu mã định danh.')
    }

    return encodeURIComponent(normalized)
}

/**
 * Các REST API đánh giá phim.
 * Token chỉ bắt buộc đối với thao tác ghi.
 */
export const reviewApi = {

    getReviews(maPhim, token, options = {}) {
        return httpClient.get(
            `/movies/${code(maPhim)}/reviews`,
            { ...options, token }
        )
    },

    createReview(maPhim, data, token) {
        return httpClient.post(
            `/movies/${code(maPhim)}/reviews`,
            data,
            { token }
        )
    },

    updateReview(maDanhGia, data, token) {
        return httpClient.put(
            `/reviews/${code(maDanhGia)}`,
            data,
            { token }
        )
    },

    deleteReview(maDanhGia, token) {
        return httpClient.delete(
            `/reviews/${code(maDanhGia)}`,
            { token }
        )
    },
}