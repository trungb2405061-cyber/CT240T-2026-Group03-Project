import {
  useState,
  useRef,
  useEffect,
  useCallback,
  useMemo,
} from 'react'

import { authApi } from '../api/authApi'
import { userApi } from '../api/userApi'

import {
  subscribeUnauthorized,
} from '../api/httpClient'

import {
  createSession,
  readSession,
  writeSession,
} from './authSession'

import {
  AuthContext,
} from './authContextValue'

// Giữ đúng hợp đồng import đã thống nhất.
export { useAuth } from './authContextValue'

/**
 * Cung cấp trạng thái xác thực cho toàn bộ React.
 */
export function AuthProvider({ children }) {
  const [session, setSession] = useState(readSession)

  const [isCheckingSession, setIsCheckingSession] =
    useState(() => Boolean(session))

  // Lưu phiên mới nhất để xử lý các request bất đồng bộ.
  const sessionRef = useRef(session)

  /**
   * Cập nhật phiên trong React và sessionStorage.
   */
  const replaceSession = useCallback((nextSession) => {
    sessionRef.current = nextSession

    writeSession(nextSession)
    setSession(nextSession)
    setIsCheckingSession(false)
  }, [])

  /**
   * Xóa phiên.
   *
   * expectedToken là tham số tùy chọn dùng để
   * tránh xóa nhầm phiên đăng nhập mới.
   */
  const clearSession = useCallback(
    (expectedToken) => {
      const currentSession = sessionRef.current

      if (
        expectedToken &&
        currentSession?.accessToken !== expectedToken
      ) {
        return
      }

      replaceSession(null)
    },
    [replaceSession],
  )

  /**
   * Đăng nhập qua REST API thực tế.
   */
  const login = useCallback(
    async (loginData) => {
      const response = await authApi.login(loginData)

      const nextSession = createSession(response)

      replaceSession(nextSession)

      return nextSession
    },
    [replaceSession],
  )

  /**
   * Đăng xuất và thu hồi token tại backend.
   *
   * Dù backend không phản hồi, phiên phía
   * frontend vẫn được xóa.
   */
  const logout = useCallback(async () => {
    const token = sessionRef.current?.accessToken

    if (!token) {
      clearSession()
      return
    }

    try {
      await authApi.logout(token)
    } finally {
      clearSession(token)
    }
  }, [clearSession])

  /**
   * Lắng nghe token bị backend từ chối.
   */
  useEffect(() => {
    const unsubscribe = subscribeUnauthorized(
      (rejectedToken) => {
        clearSession(rejectedToken)
      },
    )

    return unsubscribe
  }, [clearSession])

  /**
   * Dọn phiên lưu trữ không hợp lệ khi khởi động.
   */
  useEffect(() => {
    if (!sessionRef.current) {
      writeSession(null)
    }
  }, [])

  /**
   * Kiểm tra phiên khôi phục sau khi tải lại trang.
   */
  useEffect(() => {
    if (!session || !isCheckingSession) {
      return
    }

    const controller = new AbortController()
    const token = session.accessToken

    let active = true

    userApi.getProfile(token, {
      signal: controller.signal,
    })
      .then((profile) => {
        if (!active) {
          return
        }

        // Kiểm tra danh tính và vai trò vẫn khớp.
        if (
          profile.maTaiKhoan !== session.maTaiKhoan ||
          profile.vaiTro !== session.vaiTro
        ) {
          clearSession(token)
        }
      })
      .catch((error) => {
        if (!active || error.name === 'AbortError') {
          return
        }

        // HTTP Client đã xử lý UNAUTHENTICATED.
        // Không tự xóa phiên vì lỗi mạng hoặc HTTP 403.
      })
      .finally(() => {
        if (
          active &&
          sessionRef.current?.accessToken === token
        ) {
          setIsCheckingSession(false)
        }
      })

    return () => {
      active = false
      controller.abort()
    }
  }, [
    session,
    isCheckingSession,
    clearSession,
  ])

  /**
   * Theo dõi thời điểm token hết hạn.
   */
  useEffect(() => {
    if (!session) {
      return
    }

    const token = session.accessToken

    let timer

    function checkExpiration() {
      window.clearTimeout(timer)

      const remaining =
        session.expiresAt - Date.now()

      if (remaining <= 0) {
        clearSession(token)
        return
      }

      timer = window.setTimeout(
        checkExpiration,
        Math.min(remaining, 2147483647),
      )
    }

    checkExpiration()

    // Kiểm tra lại khi người dùng quay về tab.
    window.addEventListener(
      'focus',
      checkExpiration,
    )

    document.addEventListener(
      'visibilitychange',
      checkExpiration,
    )

    return () => {
      window.clearTimeout(timer)

      window.removeEventListener(
        'focus',
        checkExpiration,
      )

      document.removeEventListener(
        'visibilitychange',
        checkExpiration,
      )
    }
  }, [session, clearSession])

  /**
   * Hợp đồng xác thực dùng chung cho cả nhóm.
   */
  const contextValue = useMemo(() => ({
    accessToken: session?.accessToken ?? null,

    tokenType: session?.tokenType ?? null,

    maTaiKhoan: session?.maTaiKhoan ?? null,

    vaiTro: session?.vaiTro ?? null,

    expiresAt: session?.expiresAt ?? null,

    isAuthenticated: Boolean(session),

    isCheckingSession,

    login,
    logout,
    clearSession,
  }), [
    session,
    isCheckingSession,
    login,
    logout,
    clearSession,
  ])

  return (
    <AuthContext.Provider value={contextValue}>
      {children}
    </AuthContext.Provider>
  )
}
