import { useState } from 'react'

import {
  Link,
  useNavigate,
} from 'react-router'

import { userApi } from '../api/userApi'
import { useAuth } from '../context/AuthContext'
import StatusMessage from '../components/StatusMessage'

import {
  validateNewPassword,
  getApiErrorMessage,
} from '../utils/accountUtils'

/**
 * Trang đổi mật khẩu dùng chung cho hai vai trò.
 */
export default function ChangePasswordPage() {
  const navigate = useNavigate()

  const {
    accessToken,
    clearSession,
  } = useAuth()

  const [form, setForm] = useState({
    matKhauCu: '',
    matKhauMoi: '',
    xacNhanMatKhauMoi: '',
  })

  const [submitting, setSubmitting] =
    useState(false)

  const [error, setError] =
    useState('')

  function updateField(name, value) {
    setForm((previous) => ({
      ...previous,
      [name]: value,
    }))
  }

  /**
   * Thực hiện đổi mật khẩu.
   */
  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting) {
      return
    }

    setError('')

    if (!form.matKhauCu.trim()) {
      setError(
        'Vui lòng nhập mật khẩu hiện tại.',
      )
      return
    }

    const passwordError =
      validateNewPassword(form.matKhauMoi)

    if (passwordError) {
      setError(passwordError)
      return
    }

    if (
      form.matKhauMoi === form.matKhauCu
    ) {
      setError(
        'Mật khẩu mới phải khác mật khẩu hiện tại.',
      )
      return
    }

    if (
      form.matKhauMoi !==
      form.xacNhanMatKhauMoi
    ) {
      setError(
        'Mật khẩu xác nhận không trùng khớp.',
      )
      return
    }

    setSubmitting(true)

    try {
      await userApi.changePassword(
        {
          matKhauCu: form.matKhauCu,
          matKhauMoi: form.matKhauMoi,
        },
        accessToken,
      )

      // Backend đã thu hồi toàn bộ token khi đổi mật khẩu thành công.
      clearSession(accessToken)

      navigate('/login', {
        replace: true,

        state: {
          notice: {
            type: 'success',

            message:
              'Đổi mật khẩu thành công. Vui lòng đăng nhập lại bằng mật khẩu mới.',
          },
        },
      })
    } catch (error) {
      if (
        error.status === 401 &&
        error.error === 'INVALID_CREDENTIALS'
      ) {
        // Không xóa phiên khi chỉ nhập sai mật khẩu hiện tại.
        setError(
          'Mật khẩu hiện tại không chính xác.',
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

  return (
    <section className="account-page">

      <div className="card account-card">

        <div className="account-heading">
          <h1>Đổi mật khẩu</h1>

          <p>
            Cập nhật mật khẩu để bảo vệ tài khoản.
          </p>
        </div>

        <StatusMessage
          type="info"
          message="Sau khi đổi mật khẩu thành công, bạn cần đăng nhập lại."
        />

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
                htmlFor="matKhauCu"
                className="form-label"
              >
                Mật khẩu hiện tại
              </label>

              <input
                id="matKhauCu"
                type="password"
                className="form-control"
                autoComplete="current-password"
                value={form.matKhauCu}
                onChange={(event) =>
                  updateField(
                    'matKhauCu',
                    event.target.value,
                  )
                }
                required
              />
            </div>

            <div className="form-group">
              <label
                htmlFor="matKhauMoi"
                className="form-label"
              >
                Mật khẩu mới
              </label>

              <input
                id="matKhauMoi"
                type="password"
                className="form-control"
                autoComplete="new-password"
                minLength={8}
                placeholder="Ít nhất 8 ký tự"
                value={form.matKhauMoi}
                onChange={(event) =>
                  updateField(
                    'matKhauMoi',
                    event.target.value,
                  )
                }
                required
              />
            </div>

            <div className="form-group">
              <label
                htmlFor="xacNhanMatKhauMoi"
                className="form-label"
              >
                Xác nhận mật khẩu mới
              </label>

              <input
                id="xacNhanMatKhauMoi"
                type="password"
                className="form-control"
                autoComplete="new-password"
                value={form.xacNhanMatKhauMoi}
                onChange={(event) =>
                  updateField(
                    'xacNhanMatKhauMoi',
                    event.target.value,
                  )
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
                ? 'Đang đổi mật khẩu...'
                : 'Đổi mật khẩu'}
            </button>

          </fieldset>

        </form>

        <p className="account-bottom-text">
          <Link
            to="/profile"
            className="account-link"
          >
            Quay lại hồ sơ
          </Link>
        </p>

      </div>

    </section>
  )
}
