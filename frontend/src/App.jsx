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

import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import ProfilePage from './pages/ProfilePage'
import ChangePasswordPage from './pages/ChangePasswordPage'

/**
 * Cấu hình điều hướng chung.
 *
 * - Công khai: phim, suất chiếu, xem ghế.
 * - Hai vai trò: hồ sơ, đổi mật khẩu.
 * - Khách hàng: lịch sử và chi tiết đơn.
 *
 * Công việc sau sẽ bổ sung nhóm route quản lý.
 */
export default function App() {
  return (
    <Routes>

      <Route element={<AppLayout />}>

        {/* =====================================
            TRANG CHỦ
        ===================================== */}

        <Route
          index
          element={
            <Navigate
              to="/movies"
              replace
            />
          }
        />

        {/* =====================================
            TRANG PHIM - THÀNH VIÊN 2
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
            SUẤT CHIẾU VÀ GHẾ - THÀNH VIÊN 2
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
            TÀI KHOẢN CÔNG KHAI - THÀNH VIÊN 1
        ===================================== */}

        <Route
          path="/login"
          element={<LoginPage />}
        />

        <Route
          path="/register"
          element={<RegisterPage />}
        />

        {/* =====================================
            TRANG DÀNH CHO HAI VAI TRÒ
        ===================================== */}

        <Route
          element={
            <ProtectedRoute
              allowedRoles={[
                'KHACH_HANG',
                'QUAN_LY',
              ]}
            />
          }
        >

          <Route
            path="/profile"
            element={<ProfilePage />}
          />

          <Route
            path="/profile/password"
            element={<ChangePasswordPage />}
          />

        </Route>

        {/* =====================================
            TRANG CHỈ DÀNH CHO KHÁCH HÀNG
            THÀNH VIÊN 3
        ===================================== */}

        <Route
          element={
            <ProtectedRoute
              allowedRoles={['KHACH_HANG']}
            />
          }
        >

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

        {/* =====================================
            Nhóm route /admin sẽ được bổ sung và bảo vệ dành riêng cho QUAN_LY.
        ===================================== */}

        {/* TRANG KHÔNG TỒN TẠI */}
        <Route
          path="*"
          element={<NotFoundPage />}
        />

      </Route>

    </Routes>
  )
}
