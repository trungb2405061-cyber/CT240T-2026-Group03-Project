import { httpClient } from './httpClient.js'

/**
 * Các REST API xác thực tài khoản.
 *
 * Tương ứng với AuthController của backend.
 */
export const authApi = {

    /**
     * Đăng ký tài khoản khách hàng.
     *
     * POST /api/auth/register
     */
    register(registerData) {

        return httpClient.post(
            '/auth/register',
            registerData
        )
    },

    /**
     * Đăng nhập bằng email và mật khẩu.
     *
     * POST /api/auth/login
     */
    login(loginData) {

        return httpClient.post(
            '/auth/login',
            loginData
        )
    },

    /**
     * Đăng xuất và thu hồi Bearer Token hiện tại.
     *
     * POST /api/auth/logout
     */
    logout(token, options = {}) {
        return httpClient.post(
            '/auth/logout',
            undefined,
            {
                ...options,
                token,
            }
        )
    },
}