import { httpClient } from './httpClient'

/**
 * REST API quản lý hồ sơ cá nhân.
 *
 * Tương ứng UserController.java của backend.
 */
export const userApi = {
  /**
   * Xem thông tin tài khoản đang đăng nhập.
   *
   * GET /api/users/me
   */
  getProfile(token) {
    return httpClient.get(
      '/users/me',
      { token },
    )
  },

  /**
   * Cập nhật thông tin cá nhân.
   *
   * PUT /api/users/me
   */
  updateProfile(profileData, token) {
    return httpClient.put(
      '/users/me',
      profileData,
      { token },
    )
  },

  /**
   * Đổi mật khẩu của tài khoản hiện tại.
   *
   * PUT /api/users/me/password
   */
  changePassword(passwordData, token) {
    return httpClient.put(
      '/users/me/password',
      passwordData,
      { token },
    )
  },
}
