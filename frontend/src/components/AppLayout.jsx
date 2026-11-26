import { Outlet } from 'react-router'

import Header from './Header'
import Footer from './Footer'

/**
 * Layout chung của ứng dụng.
 *
 * Outlet là vị trí hiển thị nội dung của từng trang tương ứng với URL.
 */
export default function AppLayout() {
  return (
    <div className="app-layout">

      <Header />

      <main className="main-content">
        <div className="container">
          <Outlet />
        </div>
      </main>

      <Footer />

    </div>
  )
}