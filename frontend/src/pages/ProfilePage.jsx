import {
  useState,
  useEffect,
} from 'react'

import { Link } from 'react-router'

import { userApi } from '../api/userApi'
import { useAuth } from '../context/AuthContext'

import AccountFields from '../components/AccountFields'
import StatusMessage from '../components/StatusMessage'

import {
  toProfileForm,
  toProfilePayload,
  validateProfile,
  getRoleLabel,
  getApiErrorMessage,
} from '../utils/accountUtils'

/**
 * Thành phần hiển thị và chỉnh sửa hồ sơ sau khi đã tải AccountResponse.
 */
function ProfileEditor({
  initialProfile,
  accessToken,
}) {
  const [profile, setProfile] =
    useState(initialProfile)

  const [form, setForm] = useState(
    () => toProfileForm(initialProfile),
  )

  const [submitting, setSubmitting] =
    useState(false)

  const [error, setError] =
    useState('')

  const [success, setSuccess] =
    useState('')

  /**
   * Cập nhật dữ liệu biểu mẫu.
   */
  function updateField(name, value) {
    setForm((previous) => ({
      ...previous,
      [name]: value,
    }))

    setSuccess('')
  }

  /**
   * Khôi phục dữ liệu đang lưu tại backend.
   */
  function resetForm() {
    setForm(toProfileForm(profile))
    setError('')
    setSuccess('')
  }

  /**
   * Gửi yêu cầu cập nhật hồ sơ.
   */
  async function handleSubmit(event) {
    event.preventDefault()

    if (submitting) {
      return
    }

    setError('')
    setSuccess('')

    const validationError =
      validateProfile(form)

    if (validationError) {
      setError(validationError)
      return
    }

    setSubmitting(true)

    try {
      // Chỉ gửi các trường UpdateProfileRequest.
      const payload = toProfilePayload(form)

      const updatedProfile =
        await userApi.updateProfile(
          payload,
          accessToken,
        )

      // Sử dụng dữ liệu thực tế backend trả về.
      setProfile(updatedProfile)

      setForm(
        toProfileForm(updatedProfile),
      )

      setSuccess(
        'Cập nhật hồ sơ thành công.',
      )
    } catch (error) {
      if (
        error.status === 409 &&
        error.error === 'DUPLICATE_RESOURCE'
      ) {
        setError(
          'Email này đã được tài khoản khác sử dụng.',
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
    <div className="profile-grid">

      {/* Thông tin tài khoản chỉ đọc. */}
      <aside className="card profile-summary">

        <div
          className="profile-avatar"
          aria-hidden="true"
        >
          {profile.hoTen
            ?.trim()
            .charAt(0)
            .toUpperCase() || 'U'}
        </div>

        <h2>{profile.hoTen}</h2>

        <p className="profile-email">
          {profile.email}
        </p>

        <span className="profile-role">
          {getRoleLabel(profile.vaiTro)}
        </span>

        <dl className="profile-details">

          <div>
            <dt>Mã tài khoản</dt>
            <dd>{profile.maTaiKhoan}</dd>
          </div>

          <div>
            <dt>Vai trò</dt>
            <dd>
              {getRoleLabel(profile.vaiTro)}
            </dd>
          </div>

          <div>
            <dt>Trạng thái tài khoản</dt>

            <dd>
              {profile.trangThaiTaiKhoan
                === 'HOAT_DONG'
                ? 'Hoạt động'
                : profile.trangThaiTaiKhoan
                  || 'Không xác định'}
            </dd>
          </div>

          {/* Chỉ hiển thị điểm cho khách hàng. */}
          {profile.vaiTro === 'KHACH_HANG' &&
            profile.diemTichLuy != null && (

              <div>
                <dt>Điểm tích lũy</dt>

                <dd>
                  {profile.diemTichLuy}
                </dd>
              </div>

            )}

        </dl>

        <Link
          to="/profile/password"
          className="btn btn-secondary account-submit"
        >
          Đổi mật khẩu
        </Link>

      </aside>

      {/* Khu vực chỉnh sửa hồ sơ. */}
      <div className="card profile-form-card">

        <h2>Thông tin cá nhân</h2>

        <p className="muted-text">
          Bạn có thể cập nhật thông tin liên hệ
          và thông tin cá nhân của mình.
        </p>

        {error && (
          <StatusMessage
            type="error"
            message={error}
          />
        )}

        {success && (
          <StatusMessage
            type="success"
            message={success}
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

            <p className="account-help">
              Mã tài khoản, vai trò, trạng thái
              và điểm tích lũy không được chỉnh sửa.
            </p>

            <div className="button-group">

              <button
                type="submit"
                className="btn btn-primary"
                disabled={submitting}
              >
                {submitting
                  ? 'Đang lưu...'
                  : 'Lưu thay đổi'}
              </button>

              <button
                type="button"
                className="btn btn-secondary"
                onClick={resetForm}
                disabled={submitting}
              >
                Khôi phục
              </button>

            </div>

          </fieldset>

        </form>

      </div>

    </div>
  )
}

/**
 * Tải hồ sơ thật từ REST API.
 */
function ProfileContent({ accessToken }) {
  const [result, setResult] =
    useState(null)

  const [retryCount, setRetryCount] =
    useState(0)

  useEffect(() => {
    const controller =
      new AbortController()

    let active = true

    userApi.getProfile(accessToken, {
      signal: controller.signal,
    })
      .then((profile) => {
        if (active) {
          setResult({
            type: 'success',
            profile,
          })
        }
      })
      .catch((error) => {
        if (
          !active ||
          error.name === 'AbortError'
        ) {
          return
        }

        setResult({
          type: 'error',
          message: getApiErrorMessage(error),
        })
      })

    return () => {
      active = false
      controller.abort()
    }
  }, [accessToken, retryCount])

  function retry() {
    setResult(null)

    setRetryCount(
      (previous) => previous + 1,
    )
  }

  if (result === null) {
    return (
      <StatusMessage
        type="loading"
        message="Đang tải thông tin tài khoản..."
      />
    )
  }

  if (result.type === 'error') {
    return (
      <div className="card">

        <StatusMessage
          type="error"
          message={result.message}
        />

        <div className="account-retry">
          <button
            type="button"
            className="btn btn-primary"
            onClick={retry}
          >
            Thử lại
          </button>
        </div>

      </div>
    )
  }

  return (
    <ProfileEditor
      initialProfile={result.profile}
      accessToken={accessToken}
    />
  )
}

/**
 * Trang hồ sơ cá nhân.
 *
 * Dùng chung cho KHACH_HANG và QUAN_LY.
 */
export default function ProfilePage() {
  const {
    accessToken,
    maTaiKhoan,
  } = useAuth()

  return (
    <section className="page-section">

      <div className="page-heading">
        <h1>Hồ sơ cá nhân</h1>

        <p>
          Xem và cập nhật thông tin tài khoản.
        </p>
      </div>

      <ProfileContent
        key={maTaiKhoan}
        accessToken={accessToken}
      />

    </section>
  )
}
