/**
 * Phần chân trang dùng chung.
 */
export default function Footer() {
  return (
    <footer className="site-footer">
      <div className="container footer-content">

        <div>
          <strong>Cinema Booking</strong>

          <p>Hệ thống đặt vé xem phim</p>
        </div>

        <div className="footer-info">
          <p>
            Đồ án CT240 - Nguyên lý xây dựng phần mềm
          </p>

          <p>
            © {new Date().getFullYear()} Cinema Booking
          </p>
        </div>

      </div>
    </footer>
  )
}
