import { httpClient } from './httpClient'

/**
 * REST API quản lý hồ sơ cá nhân.
 */
export const userApi = {
  /**
   * GET /api/users/me
   */
  getProfile(token, options = {}) {
    return httpClient.get('/users/me', {
      ...options,
      token,
    })
  },

  /**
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
