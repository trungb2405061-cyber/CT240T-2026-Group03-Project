import { Link } from 'react-router'

/**
 * Trang giữ chỗ trong giai đoạn xây dựng nền tảng.
 */
export default function PlaceholderPage({
  title,
  description,
  owner,
  children,
}) {
  return (
    <section className="page-section">

      <div className="page-heading">
        <h1>{title}</h1>
        <p>{description}</p>
      </div>

      <div className="placeholder-panel">

        <span className="placeholder-icon" aria-hidden="true">
          🎬
        </span>

        <h2>Chức năng đang được phát triển</h2>

        <p>
          Trang này đã được chuẩn bị trong hệ thống Router.
        </p>

        <p className="muted-text">
          Phụ trách: {owner}
        </p>

        <Link to="/movies" className="btn btn-primary">
          Về danh sách phim
        </Link>

      </div>

      {children}

    </section>
  )
}
