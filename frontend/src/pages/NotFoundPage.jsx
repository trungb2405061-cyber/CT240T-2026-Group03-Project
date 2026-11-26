import { Link } from 'react-router'

/**
 * Hiển thị khi người dùng truy cập đường dẫn không tồn tại trên frontend.
 */
export default function NotFoundPage() {
  return (
    <section className="placeholder-panel">

      <span className="error-code">404</span>

      <h1>Không tìm thấy trang</h1>

      <p>Đường dẫn bạn truy cập không tồn tại.</p>

      <Link to="/movies" className="btn btn-primary">
        Quay về trang chủ
      </Link>

    </section>
  )
}
