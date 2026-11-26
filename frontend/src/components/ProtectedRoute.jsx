import {
  Navigate,
  Outlet,
  useLocation,
} from 'react-router'

/**
 * Khung bảo vệ các trang cần đăng nhập.
 */
export default function ProtectedRoute({
  isAuthenticated = false,
  children,
}) {
  const location = useLocation()

  if (!isAuthenticated) {
    return (
      <Navigate
        to="/login"
        replace
        state={{ from: location }}
      />
    )
  }

  return children ?? <Outlet />
}
