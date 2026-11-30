/**
 * HTTP Client dùng chung cho frontend.
 *
 * Frontend và backend được phục vụ bởi Spring Boot trên cùng một origin.
 */
const API_BASE_URL = '/api'


/**
 * Danh sách các hàm lắng nghe sự kiện khi backend từ chối Bearer Token.
 *
 * Sẽ được sử dụng trong Đợt 2.
 */
const unauthorizedListeners = new Set()


/**
 * Đăng ký lắng nghe sự kiện token không hợp lệ.
 *
 * @param {Function} listener
 * @returns {Function} Hàm hủy đăng ký
 */
export function subscribeUnauthorized(listener) {

    unauthorizedListeners.add(listener)

    return () => {
        unauthorizedListeners.delete(listener)
    }
}


/**
 * Thông báo token bị backend từ chối.
 */
function notifyUnauthorized(token) {

    for (const listener of unauthorizedListeners) {

        try {
            listener(token)
        } catch {
            // Không để lỗi của listener che mất lỗi API.
            console.warn(
                'Không thể xử lý sự kiện xác thực.'
            )
        }
    }
}


/**
 * Biểu diễn lỗi API theo cấu trúc ApiErrorResponse.
 */
export class ApiError extends Error {

    constructor({
        status,
        error,
        message,
        path,
    }) {

        super(message)

        this.name = 'ApiError'
        this.status = status
        this.error = error
        this.path = path
    }
}


/**
 * Gửi HTTP Request đến backend.
 *
 * @param {string} path Đường dẫn không chứa tiền tố /api
 * @param {Object} options
 */
async function request(
    path,
    {
        method = 'GET',
        body,
        token,
        signal,
    } = {}
) {

    // Chuẩn hóa đường dẫn.
    const normalizedPath = path.startsWith('/')
        ? path
        : `/${path}`

    const url = `${API_BASE_URL}${normalizedPath}`


    // ========================================
    // 1. CHUẨN BỊ REQUEST HEADER
    // ========================================

    const headers = {
        Accept: 'application/json',
    }

    // Chỉ thêm Content-Type khi có JSON Body.
    if (body !== undefined) {

        headers['Content-Type'] = 'application/json'
    }

    // Thêm Bearer Token khi request yêu cầu xác thực.
    if (token) {

        headers.Authorization = `Bearer ${token}`
    }


    // ========================================
    // 2. CHUẨN BỊ FETCH OPTIONS
    // ========================================

    const fetchOptions = {
        method,
        headers,
        credentials: 'omit',
        signal,
        cache: 'no-store',
    }

    if (body !== undefined) {

        fetchOptions.body = JSON.stringify(body)
    }


    // ========================================
    // 3. GỬI HTTP REQUEST
    // ========================================

    let response

    try {

        response = await fetch(url, fetchOptions)

    } catch (cause) {

        // Request bị hủy chủ động.
        if (cause?.name === 'AbortError') {

            throw cause
        }

        // Không kết nối được đến backend.
        throw new ApiError({
            status: 0,
            error: 'NETWORK_ERROR',
            message: 'Không thể kết nối đến máy chủ.',
            path: normalizedPath,
        })
    }


    // ========================================
    // 4. XỬ LÝ HTTP 204 NO CONTENT
    // ========================================

    if (response.status === 204) {

        return null
    }


    // ========================================
    // 5. ĐỌC RESPONSE BODY
    // ========================================

    let responseText

    try {

        responseText = await response.text()

    } catch (cause) {

        if (cause?.name === 'AbortError') {

            throw cause
        }

        throw new ApiError({
            status: 0,
            error: 'NETWORK_ERROR',
            message: 'Không thể đọc phản hồi từ máy chủ.',
            path: normalizedPath,
        })
    }


    // Chuyển JSON thành đối tượng JavaScript.
    let data = null

    if (responseText) {

        try {

            data = JSON.parse(responseText)

        } catch {

            data = null
        }
    }


    // ========================================
    // 6. XỬ LÝ LỖI HTTP
    // ========================================

    if (!response.ok) {

        const apiError = new ApiError({

            status: response.status,

            error:
                data?.error || 'HTTP_ERROR',

            message:
                data?.message ||
                `Yêu cầu thất bại (HTTP ${response.status}).`,

            path:
                data?.path || normalizedPath,
        })

        // Chỉ thông báo nếu request có token và backend xác định phiên không hợp lệ.
        if (
            token &&
            apiError.status === 401 &&
            apiError.error === 'UNAUTHENTICATED'
        ) {

            notifyUnauthorized(token)
        }

        throw apiError
    }


    // ========================================
    // 7. KIỂM TRA RESPONSE THÀNH CÔNG
    // ========================================

    if (data === null) {

        throw new ApiError({
            status: response.status,
            error: 'INVALID_RESPONSE',

            message:
                'Máy chủ trả về dữ liệu không hợp lệ.',

            path: normalizedPath,
        })
    }


    // Trả dữ liệu cho module gọi API.
    return data
}


/**
 * Các phương thức HTTP dùng chung.
 */
export const httpClient = {

    /**
     * Gửi GET Request.
     */
    get(path, options = {}) {

        return request(path, {
            ...options,
            method: 'GET',
        })
    },


    /**
     * Gửi POST Request.
     */
    post(path, body, options = {}) {

        return request(path, {
            ...options,
            method: 'POST',
            body,
        })
    },


    /**
     * Gửi PUT Request.
     */
    put(path, body, options = {}) {

        return request(path, {
            ...options,
            method: 'PUT',
            body,
        })
    },


    /**
     * Gửi DELETE Request.
     */
    delete(path, options = {}) {

        return request(path, {
            ...options,
            method: 'DELETE',
        })
    },
}