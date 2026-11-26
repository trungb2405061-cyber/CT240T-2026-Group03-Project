import {
  Routes,
  Route,
  Navigate,
} from 'react-router'

import AppLayout from './components/AppLayout'
import ProtectedRoute from './components/ProtectedRoute'
import ApiConnectionCheck from './components/ApiConnectionCheck'

import PlaceholderPage from './pages/PlaceholderPage'
import NotFoundPage from './pages/NotFoundPage'

/**
 * Cấu hình điều hướng chung của hệ thống.
 *
 * Đợt 1: chuẩn bị đầy đủ route.
 * Các đợt tiếp theo thay thế PlaceholderPage bằng những trang chức năng thực tế.
 */
export default function App() {
  return (
    <Routes>

      <Route element={<AppLayout />}>

        {/* Trang chủ */}
        <Route
          index
          element={<Navigate to="/movies" replace />}
        />

        {/* =====================================
            NHÓM TRANG PHIM - THÀNH VIÊN 2
        ===================================== */}

        <Route
          path="/movies"
          element={
            <PlaceholderPage
              title="Danh sách phim"
              description="Khám phá các bộ phim đang kinh doanh."
              owner="Thành viên 2"
            >
              <ApiConnectionCheck />
            </PlaceholderPage>
          }
        />

        <Route
          path="/movies/:maPhim"
          element={
            <PlaceholderPage
              title="Chi tiết phim"
              description="Thông tin chi tiết và suất chiếu của phim."
              owner="Thành viên 2"
            />
          }
        />

        {/* =====================================
            NHÓM TRANG SUẤT CHIẾU VÀ GHẾ
            THÀNH VIÊN 2
        ===================================== */}

        <Route
          path="/showtimes"
          element={
            <PlaceholderPage
              title="Suất chiếu"
              description="Danh sách suất chiếu có thể đặt vé."
              owner="Thành viên 2"
            />
          }
        />

        <Route
          path="/showtimes/:maSuatChieu"
          element={
            <PlaceholderPage
              title="Chi tiết suất chiếu"
              description="Thông tin thời gian, phòng chiếu và giá vé."
              owner="Thành viên 2"
            />
          }
        />

        <Route
          path="/showtimes/:maSuatChieu/seats"
          element={
            <PlaceholderPage
              title="Chọn ghế và đặt vé"
              description="Sơ đồ ghế của suất chiếu."
              owner="Thành viên 2"
            />
          }
        />

        {/* =====================================
            NHÓM TRANG TÀI KHOẢN - TV1 ĐỢT 2
        ===================================== */}

        <Route
          path="/login"
          element={
            <PlaceholderPage
              title="Đăng nhập"
              description="Đăng nhập vào tài khoản Cinema Booking."
              owner="Thành viên 1 - Đợt 2"
            />
          }
        />

        <Route
          path="/register"
          element={
            <PlaceholderPage
              title="Đăng ký"
              description="Tạo tài khoản khách hàng mới."
              owner="Thành viên 1 - Đợt 2"
            />
          }
        />

        {/* =====================================
            NHÓM TRANG YÊU CẦU ĐĂNG NHẬP

            Đợt 1: mặc định chưa đăng nhập.
            Đợt 2: kết nối AuthContext.
        ===================================== */}

        <Route element={<ProtectedRoute />}>

          {/* Hồ sơ - Thành viên 1 */}
          <Route
            path="/profile"
            element={
              <PlaceholderPage
                title="Hồ sơ cá nhân"
                description="Xem và cập nhật thông tin tài khoản."
                owner="Thành viên 1 - Đợt 2"
              />
            }
          />

          <Route
            path="/profile/password"
            element={
              <PlaceholderPage
                title="Đổi mật khẩu"
                description="Thay đổi mật khẩu tài khoản hiện tại."
                owner="Thành viên 1 - Đợt 2"
              />
            }
          />

          {/* Quản lý đơn - Thành viên 3 */}
          <Route
            path="/bookings"
            element={
              <PlaceholderPage
                title="Lịch sử đặt vé"
                description="Danh sách đơn đặt vé của khách hàng."
                owner="Thành viên 3"
              />
            }
          />

          <Route
            path="/bookings/:maDon"
            element={
              <PlaceholderPage
                title="Chi tiết đơn đặt vé"
                description="Thông tin hóa đơn và các vé đã đặt."
                owner="Thành viên 3"
              />
            }
          />

        </Route>

        {/* Đường dẫn không tồn tại */}
        <Route
          path="*"
          element={<NotFoundPage />}
        />

      </Route>

    </Routes>
  )
}
