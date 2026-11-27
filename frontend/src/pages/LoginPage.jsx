import { useState } from 'react'

import {
  Link,
  Navigate,
  useLocation,
  useNavigate,
} from 'react-router'

import { useAuth } from '../context/AuthContext'
import StatusMessage from '../components/StatusMessage'

import {
  isValidEmail,
  getApiErrorMessage,
  getLoginDestination,
} from '../utils/accountUtils'

/**
 * Trang đăng nhập dùng chung cho hai vai trò.
 */
export default function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()

  const {
    login,
    isAuthenticated,
    isCheckingSession,
    vaiTro,
  } = useAuth()

  const [email, setEmail] = useState(
    location.state?.registeredEmail || '',
  )

  const [matKhau, setMatKhau] =
    useState('')

  const [submitting, setSubmitting] =
    useState(false)

  const [error, setError] =
    useState('')

  const notice = location.state?.notice

  /**
   * Gửi yêu cầu đăng nhập.
   */
  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting) {
      return
    }

    setError('')

    if (!isValidEmail(email)) {
      setError('Địa chỉ email không hợp lệ.')
      return
    }

    if (!matKhau.trim()) {
      setError('Vui lòng nhập mật khẩu.')
      return
    }

    setSubmitting(true)

    try {
      // AuthContext gọi API và lưu phiên.
      const session = await login({
        email: email.trim(),
        matKhau,
      })

      // Điều hướng dựa trên vai trò từ backend.
      const destination = getLoginDestination(
        session.vaiTro,
        location.state?.from,
      )

      navigate(destination.to, {
        replace: true,
        state: destination.state,
      })
    } catch (error) {
      if (
        error.status === 401 &&
        error.error === 'INVALID_CREDENTIALS'
      ) {
        setError(
          'Email hoặc mật khẩu không chính xác.',
        )
      } else {
        setError(
          getApiErrorMessage(error),
        )
      }
    } finally {
      setSubmitting(false)
    }
  }

  if (isCheckingSession) {
    return (
      <StatusMessage
        type="loading"
        message="Đang kiểm tra phiên đăng nhập..."
      />
    )
  }

  // Người dùng đã đăng nhập không cần đăng nhập lại.
  if (isAuthenticated) {
    const destination = getLoginDestination(
      vaiTro,
      location.state?.from,
    )

    return (
      <Navigate
        to={destination.to}
        state={destination.state}
        replace
      />
    )
  }

  return (
    <section className="account-page">

      <div className="card account-card">

        <div className="account-heading">

          <span
            className="account-icon"
            aria-hidden="true"
          >
            🎬
          </span>

          <h1>Đăng nhập</h1>

          <p>
            Chào mừng bạn đến với Cinema Booking.
          </p>

        </div>

        {notice && !error && (
          <StatusMessage
            type={notice.type}
            message={notice.message}
          />
        )}

        {error && (
          <StatusMessage
            type="error"
            message={error}
          />
        )}

        <form onSubmit={handleSubmit}>

          <fieldset
            className="account-fieldset"
            disabled={submitting}
          >

            <div className="form-group">
              <label
                htmlFor="loginEmail"
                className="form-label"
              >
                Email
              </label>

              <input
                id="loginEmail"
                name="email"
                type="email"
                className="form-control"
                autoComplete="username"
                placeholder="Nhập địa chỉ email"
                value={email}
                onChange={(event) =>
                  setEmail(event.target.value)
                }
                required
              />
            </div>

            <div className="form-group">
              <label
                htmlFor="loginPassword"
                className="form-label"
              >
                Mật khẩu
              </label>

              <input
                id="loginPassword"
                name="matKhau"
                type="password"
                className="form-control"
                autoComplete="current-password"
                placeholder="Nhập mật khẩu"
                value={matKhau}
                onChange={(event) =>
                  setMatKhau(event.target.value)
                }
                required
              />
            </div>

            <button
              type="submit"
              className="btn btn-primary account-submit"
              disabled={submitting}
            >
              {submitting
                ? 'Đang đăng nhập...'
                : 'Đăng nhập'}
            </button>

          </fieldset>

        </form>

        <p className="account-bottom-text">
          Chưa có tài khoản?{' '}

          <Link
            to="/register"
            className="account-link"
          >
            Đăng ký ngay
          </Link>
        </p>

      </div>

    </section>
  )
}
