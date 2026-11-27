import { useState } from 'react'

import {
  NavLink,
  useNavigate,
} from 'react-router'

import { useAuth } from '../context/AuthContext'

import {
  getRoleLabel,
} from '../utils/accountUtils'

/**
 * Thanh điều hướng dùng chung, hiển thị theo trạng thái xác thực và vai trò.
 */
export default function Header() {
  const navigate = useNavigate()

  const {
    isAuthenticated,
    isCheckingSession,
    vaiTro,
    logout,
  } = useAuth()

  const [loggingOut, setLoggingOut] =
    useState(false)

  const isCustomer =
    isAuthenticated &&
    vaiTro === 'KHACH_HANG'

  /**
   * Đăng xuất tài khoản.
   */
  async function handleLogout() {
    if (loggingOut) {
      return
    }

    setLoggingOut(true)

    let notice = {
      type: 'success',
      message: 'Đăng xuất thành công.',
    }

    try {
      await logout()
    } catch (error) {
      if (
        error.status === 401 &&
        error.error === 'UNAUTHENTICATED'
      ) {
        notice = {
          type: 'info',

          message:
            'Phiên đăng nhập đã không còn hiệu lực.',
        }
      } else {
        notice = {
          type: 'info',

          message:
            'Đã xóa phiên trên trình duyệt, nhưng chưa thể xác nhận việc thu hồi token tại máy chủ.',
        }
      }
    } finally {
      setLoggingOut(false)

      navigate('/login', {
        replace: true,
        state: { notice },
      })
    }
  }

  return (
    <header className="site-header">

      <div className="container header-content">

        <NavLink
          to="/"
          className="brand"
        >
          <span
            className="brand-icon"
            aria-hidden="true"
          >
            🎬
          </span>

          <span>Cinema Booking</span>
        </NavLink>

        <nav
          className="main-nav"
          aria-label="Điều hướng chính"
        >

          <NavLink
            to="/movies"
            className="nav-link"
          >
            Phim
          </NavLink>

          <NavLink
            to="/showtimes"
            className="nav-link"
          >
            Suất chiếu
          </NavLink>

          {/* Chỉ khách hàng có menu Vé của tôi. */}
          {isCustomer && (
            <NavLink
              to="/bookings"
              className="nav-link"
            >
              Vé của tôi
            </NavLink>
          )}

        </nav>

        <div className="header-actions">

          {isCheckingSession ? (

            <span className="header-session-label">
              Đang kiểm tra phiên...
            </span>

          ) : isAuthenticated ? (

            <>
              <span className="header-role">
                {getRoleLabel(vaiTro)}
              </span>

              <NavLink
                to="/profile"
                className="btn btn-outline"
              >
                Hồ sơ
              </NavLink>

              <button
                type="button"
                className="btn btn-primary"
                onClick={handleLogout}
                disabled={loggingOut}
              >
                {loggingOut
                  ? 'Đang đăng xuất...'
                  : 'Đăng xuất'}
              </button>
            </>

          ) : (

            <>
              <NavLink
                to="/login"
                className="btn btn-outline"
              >
                Đăng nhập
              </NavLink>

              <NavLink
                to="/register"
                className="btn btn-primary"
              >
                Đăng ký
              </NavLink>
            </>

          )}

        </div>

      </div>

    </header>
  )
}
