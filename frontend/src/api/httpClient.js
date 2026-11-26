/**
 * HTTP Client dùng chung cho toàn bộ frontend.
 *
 * Sử dụng Fetch API để giao tiếp với Spring Boot REST API.
 */

const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL || '/api'
).replace(/\/+$/, '')

/**
 * Biểu diễn lỗi API hoặc lỗi kết nối.
 *
 * Cấu trúc tương thích với ApiErrorResponse của backend Spring Boot.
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
 * @param {string} path Đường dẫn API
 * @param {object} options Cấu hình request
 * @returns {Promise<unknown>} Dữ liệu từ backend
 */
async function request(
  path,
  {
    method = 'GET',
    body,
    token,
    signal,
  } = {},
) {
  // Ví dụ: /api + /movies = /api/movies
  const normalizedPath = path.startsWith('/')
    ? path
    : `/${path}`

  const url = `${API_BASE_URL}${normalizedPath}`

  // Khởi tạo HTTP Header
  const headers = {
    Accept: 'application/json',
  }

  // Chỉ thêm Content-Type khi thực sự có JSON Body.
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

  // Chỉ gửi Bearer Token khi được cung cấp.
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }

  const fetchOptions = {
    method,
    headers,
    credentials: 'omit',
    signal,
  }

  if (body !== undefined) {
    fetchOptions.body = JSON.stringify(body)
  }

  let response

  // 1. Gửi request
  try {
    response = await fetch(url, fetchOptions)
  } catch (cause) {
    // Request bị hủy chủ động không phải lỗi nghiệp vụ.
    if (cause?.name === 'AbortError') {
      throw cause
    }

    throw new ApiError({
      status: 0,
      error: 'NETWORK_ERROR',
      message: 'Không thể kết nối đến máy chủ.',
      path: normalizedPath,
    })
  }

  // 2. HTTP 204 không chứa Response Body.
  if (response.status === 204) {
    return null
  }

  // 3. Đọc dữ liệu phản hồi.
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

  let data = null

  if (responseText) {
    try {
      data = JSON.parse(responseText)
    } catch {
      // Xử lý riêng bên dưới nếu phản hồi
      // không có định dạng JSON hợp lệ.
      data = null
    }
  }

  // 4. Xử lý lỗi HTTP từ backend.
  if (!response.ok) {
    throw new ApiError({
      status: response.status,
      error: data?.error || 'HTTP_ERROR',
      message:
        data?.message ||
        `Yêu cầu thất bại (HTTP ${response.status}).`,
      path: data?.path || normalizedPath,
    })
  }

  // 5. API thành công nhưng không trả JSON hợp lệ.
  if (data === null) {
    throw new ApiError({
      status: response.status,
      error: 'INVALID_RESPONSE',
      message: 'Máy chủ trả về dữ liệu không hợp lệ.',
      path: normalizedPath,
    })
  }

  // 6. Trả dữ liệu JSON thành công.
  return data
}

/**
 * Các phương thức HTTP dùng chung.
 */
export const httpClient = {
  get(path, options = {}) {
    return request(path, {
      ...options,
      method: 'GET',
    })
  },

  post(path, body, options = {}) {
    return request(path, {
      ...options,
      method: 'POST',
      body,
    })
  },

  put(path, body, options = {}) {
    return request(path, {
      ...options,
      method: 'PUT',
      body,
    })
  },
}
