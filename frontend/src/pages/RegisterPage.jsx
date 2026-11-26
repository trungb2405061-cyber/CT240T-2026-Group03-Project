import { useState } from 'react'

import {
  Link,
  Navigate,
  useNavigate,
} from 'react-router'

import { authApi } from '../api/authApi'
import { useAuth } from '../context/AuthContext'

import AccountFields from '../components/AccountFields'
import StatusMessage from '../components/StatusMessage'

import {
  EMPTY_PROFILE,
  toProfilePayload,
  validateProfile,
  validateNewPassword,
  getApiErrorMessage,
} from '../utils/accountUtils'

/**
 * Trang đăng ký tài khoản khách hàng.
 */
export default function RegisterPage() {
  const navigate = useNavigate()

  const {
    isAuthenticated,
    isCheckingSession,
  } = useAuth()

  const [form, setForm] = useState({
    ...EMPTY_PROFILE,
    matKhau: '',
    xacNhanMatKhau: '',
  })

  const [submitting, setSubmitting] =
    useState(false)

  const [error, setError] = useState('')

  /**
   * Cập nhật một trường biểu mẫu.
   */
  function updateField(name, value) {
    setForm((previous) => ({
      ...previous,
      [name]: value,
    }))
  }

  /**
   * Xử lý đăng ký tài khoản.
   */
  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting) {
      return
    }

    setError('')

    // Kiểm tra thông tin cá nhân.
    const profileError = validateProfile(form)

    if (profileError) {
      setError(profileError)
      return
    }

    // Kiểm tra mật khẩu.
    const passwordError =
      validateNewPassword(form.matKhau)

    if (passwordError) {
      setError(passwordError)
      return
    }

    if (
      form.matKhau !== form.xacNhanMatKhau
    ) {
      setError(
        'Mật khẩu xác nhận không trùng khớp.',
      )
      return
    }

    setSubmitting(true)

    try {
      // Chỉ gửi đúng các trường RegisterRequest.
      const registerData = {
        ...toProfilePayload(form),
        matKhau: form.matKhau,
      }

      await authApi.register(registerData)

      navigate('/login', {
        replace: true,

        state: {
          notice: {
            type: 'success',

            message:
              'Đăng ký thành công. Bạn có thể đăng nhập ngay.',
          },

          registeredEmail: form.email.trim(),
        },
      })
    } catch (error) {
      if (
        error.status === 409 &&
        error.error === 'DUPLICATE_RESOURCE'
      ) {
        setError(
          'Email đã được đăng ký. Vui lòng sử dụng email khác.',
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
    return <StatusMessage type="loading" />
  }

  if (isAuthenticated) {
    return (
      <Navigate
        to="/profile"
        replace
      />
    )
  }

  return (
    <section className="account-page">

      <div className="card account-card account-card-wide">

        <div className="account-heading">
          <h1>Đăng ký tài khoản</h1>

          <p>
            Tạo tài khoản khách hàng để sử dụng
            hệ thống đặt vé xem phim.
          </p>
        </div>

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
            <AccountFields
              values={form}
              onChange={updateField}
            />

            <div className="account-fields">

              <div className="form-group">
                <label
                  htmlFor="matKhau"
                  className="form-label"
                >
                  Mật khẩu *
                </label>

                <input
                  id="matKhau"
                  name="matKhau"
                  type="password"
                  className="form-control"
                  autoComplete="new-password"
                  placeholder="Ít nhất 8 ký tự"
                  minLength={8}
                  value={form.matKhau}
                  onChange={(event) =>
                    updateField(
                      'matKhau',
                      event.target.value,
                    )
                  }
                  required
                />
              </div>

              <div className="form-group">
                <label
                  htmlFor="xacNhanMatKhau"
                  className="form-label"
                >
                  Xác nhận mật khẩu *
                </label>

                <input
                  id="xacNhanMatKhau"
                  name="xacNhanMatKhau"
                  type="password"
                  className="form-control"
                  autoComplete="new-password"
                  placeholder="Nhập lại mật khẩu"
                  value={form.xacNhanMatKhau}
                  onChange={(event) =>
                    updateField(
                      'xacNhanMatKhau',
                      event.target.value,
                    )
                  }
                  required
                />
              </div>

            </div>

            <p className="account-help">
              Các trường có dấu * là bắt buộc.
            </p>

            <button
              type="submit"
              className="btn btn-primary account-submit"
              disabled={submitting}
            >
              {submitting
                ? 'Đang đăng ký...'
                : 'Đăng ký'}
            </button>

          </fieldset>

        </form>

        <p className="account-bottom-text">
          Đã có tài khoản?{' '}

          <Link
            to="/login"
            className="account-link"
          >
            Đăng nhập
          </Link>
        </p>

      </div>

    </section>
  )
}
