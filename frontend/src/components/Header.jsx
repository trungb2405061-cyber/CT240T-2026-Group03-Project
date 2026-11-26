import { NavLink } from 'react-router'

/**
 * Thanh điều hướng dùng chung của hệ thống.
 *
 */
export default function Header() {
  return (
    <header className="site-header">
      <div className="container header-content">

        <NavLink to="/" className="brand">
          <span className="brand-icon" aria-hidden="true">
            🎬
          </span>

          <span>Cinema Booking</span>
        </NavLink>

        <nav
          className="main-nav"
          aria-label="Điều hướng chính"
        >
          <NavLink to="/movies" className="nav-link">
            Phim
          </NavLink>

          <NavLink to="/showtimes" className="nav-link">
            Suất chiếu
          </NavLink>

          <NavLink to="/bookings" className="nav-link">
            Vé của tôi
          </NavLink>
        </nav>

        <div className="header-actions">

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

        </div>
      </div>
    </header>
  )
}