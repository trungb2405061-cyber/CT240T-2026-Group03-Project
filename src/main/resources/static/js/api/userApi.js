import { httpClient } from './httpClient.js'

/**
 * Các REST API quản lý hồ sơ cá nhân.
 */
export const userApi = {

    /**
     * Lấy thông tin tài khoản hiện tại.
     *
     * GET /api/users/me
     */
    getProfile(token, options = {}) {

        return httpClient.get(
            '/users/me',
            {
                ...options,
                token,
            }
        )
    },

    /**
     * Cập nhật hồ sơ cá nhân.
     *
     * PUT /api/users/me
     */
    updateProfile(profileData, token) {

        return httpClient.put(
            '/users/me',
            profileData,
            { token }
        )
    },

    /**
     * Đổi mật khẩu.
     *
     * PUT /api/users/me/password
     */
    changePassword(passwordData, token) {

        return httpClient.put(
            '/users/me/password',
            passwordData,
            { token }
        )
    },
}