/**
 * HTTP Client dùng chung cho toàn bộ frontend.
 */
const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL || '/api'
).replace(/\/+$/, '')

/**
 * Danh sách các hàm lắng nghe sự kiện khi backend từ chối Bearer Token.
 */
const unauthorizedListeners = new Set()

/**
 * Đăng ký lắng nghe sự kiện phiên không hợp lệ.
 * Trả về hàm hủy đăng ký.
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
    listener(token)
  }
}

/**
 * Biểu diễn lỗi API theo ApiErrorResponse.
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
  const normalizedPath = path.startsWith('/')
    ? path
    : `/${path}`

  const url = `${API_BASE_URL}${normalizedPath}`

  const headers = {
    Accept: 'application/json',
  }

  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }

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

  try {
    response = await fetch(url, fetchOptions)
  } catch (cause) {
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

  // HTTP 204 không chứa Response Body.
  if (response.status === 204) {
    return null
  }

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
      data = null
    }
  }

  // Xử lý lỗi HTTP.
  if (!response.ok) {
    const apiError = new ApiError({
      status: response.status,
      error: data?.error || 'HTTP_ERROR',
      message:
        data?.message ||
        `Yêu cầu thất bại (HTTP ${response.status}).`,
      path: data?.path || normalizedPath,
    })

    // Chỉ thông báo khi token thực sự bị từ chối.
    if (
      token &&
      apiError.status === 401 &&
      apiError.error === 'UNAUTHENTICATED'
    ) {
      notifyUnauthorized(token)
    }

    throw apiError
  }

  // Response thành công nhưng không có JSON hợp lệ.
  if (data === null) {
    throw new ApiError({
      status: response.status,
      error: 'INVALID_RESPONSE',
      message: 'Máy chủ trả về dữ liệu không hợp lệ.',
      path: normalizedPath,
    })
  }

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
