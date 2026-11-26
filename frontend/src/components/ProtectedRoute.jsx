import {
  Navigate,
  Outlet,
  Link,
  useLocation,
} from 'react-router'

import { useAuth } from '../context/AuthContext'
import StatusMessage from './StatusMessage'

/**
 * Bảo vệ trang dựa trên trạng thái xác thực và vai trò được phép truy cập.
 */
export default function ProtectedRoute({
  allowedRoles,
  children,
}) {
  const location = useLocation()

  const {
    isAuthenticated,
    isCheckingSession,
    vaiTro,
  } = useAuth()

  // Đang kiểm tra phiên đăng nhập đã lưu.
  if (isCheckingSession) {
    return (
      <StatusMessage
        type="loading"
        message="Đang kiểm tra phiên đăng nhập..."
      />
    )
  }

  // Chưa đăng nhập.
  if (!isAuthenticated) {
    return (
      <Navigate
        to="/login"
        replace
        state={{ from: location }}
      />
    )
  }

  // Đã đăng nhập nhưng không có quyền phù hợp.
  if (
    allowedRoles &&
    !allowedRoles.includes(vaiTro)
  ) {
    return (
      <section className="placeholder-panel">

        <span className="error-code">403</span>

        <h1>Không đủ quyền truy cập</h1>

        <p>
          Vai trò tài khoản hiện tại không được phép
          sử dụng chức năng này.
        </p>

        <div className="button-group">

          <Link
            to="/movies"
            className="btn btn-primary"
          >
            Xem phim
          </Link>

          <Link
            to="/profile"
            className="btn btn-secondary"
          >
            Hồ sơ cá nhân
          </Link>

        </div>

      </section>
    )
  }

  return children ?? <Outlet />
}
