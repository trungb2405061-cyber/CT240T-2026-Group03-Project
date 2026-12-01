import { authApi } from '../api/authApi.js'
import { userApi } from '../api/userApi.js'

import {
    subscribeUnauthorized,
} from '../api/httpClient.js'

import {
    createSession,
    readSession,
    saveSession,
    removeSession,
    isValidSession,
} from './authSession.js'


// Phiên hiện tại của trang.
let currentSession = readSession()

let expirationTimer = null


/**
 * Thông báo cho các thành phần giao diện khi trạng thái xác thực thay đổi.
 */
function notifySessionChanged(reason) {

    window.dispatchEvent(
        new CustomEvent('auth:changed', {
            detail: { reason },
        })
    )
}


/**
 * Xóa bộ hẹn giờ kiểm tra phiên.
 */
function stopExpirationTimer() {

    if (expirationTimer !== null) {

        window.clearTimeout(expirationTimer)

        expirationTimer = null
    }
}


/**
 * Thiết lập thời điểm tự động xóa phiên hết hạn.
 */
function scheduleExpirationCheck() {

    stopExpirationTimer()

    if (!currentSession) {
        return
    }

    const remaining =
        currentSession.expiresAt - Date.now()

    if (remaining <= 0) {

        clearSession(
            currentSession.accessToken,
            'expired'
        )

        return
    }

    expirationTimer = window.setTimeout(
        scheduleExpirationCheck,
        Math.min(remaining, 2147483647)
    )
}


/**
 * Xóa phiên đăng nhập hiện tại.
 *
 * expectedToken:
 * - Không truyền: xóa phiên hiện tại.
 * - Có truyền: chỉ xóa nếu token vẫn trùng khớp.
 *
 * reason: nguyên nhân thay đổi phiên.
 */
export function clearSession(
    expectedToken,
    reason = 'cleared'
) {

    if (
        expectedToken &&
        currentSession?.accessToken !== expectedToken
    ) {

        return
    }

    const hadSession = Boolean(currentSession)

    currentSession = null

    stopExpirationTimer()

    removeSession()

    if (hadSession) {

        notifySessionChanged(reason)
    }
}


/**
 * Lấy phiên đăng nhập còn hạn.
 */
export function getSession() {

    if (!currentSession) {
        return null
    }

    if (!isValidSession(currentSession)) {

        clearSession(
            currentSession.accessToken,
            'expired'
        )

        return null
    }

    // Trả bản sao để tránh thành phần khác
    // sửa trực tiếp đối tượng phiên dùng chung.
    return { ...currentSession }
}

/**
 * Xác minh phiên qua API bảo vệ, không tự điều hướng hoặc gửi lại request ghi.
 */
export async function verifySession(session = getSession()) {
    if (!session || getSession()?.accessToken !== session.accessToken) return null

    const token = session.accessToken
    try {
        const profile = await userApi.getProfile(token, {
            signal: AbortSignal.timeout(10000)
        })
        const active = getSession()
        if (active?.accessToken !== token) return null

        if (profile?.maTaiKhoan !== active.maTaiKhoan || profile?.vaiTro !== active.vaiTro
                || profile?.trangThaiTaiKhoan !== 'HOAT_DONG') {
            clearSession(token, 'invalid')
            return null
        }
        return active
    } catch (error) {
        if (getSession()?.accessToken !== token) return null
        if (error.status === 401 && error.error === 'UNAUTHENTICATED') {
            clearSession(token, 'rejected')
            return null
        }
        throw error
    }
}

/**
 * Kiểm tra trạng thái đăng nhập cục bộ.
 */
export function isAuthenticated() {

    return getSession() !== null
}


/**
 * Kiểm tra vai trò hiện tại.
 */
export function hasRole(role) {

    return getSession()?.vaiTro === role
}


/**
 * Đăng nhập bằng REST API.
 */
export async function login(loginData) {

    const response =
        await authApi.login(loginData)

    const session =
        createSession(response)

    try {

        saveSession(session)

    } catch (error) {

        // Nếu không lưu được phiên, cố gắng thu hồi token vừa cấp thay vì báo đăng nhập thành công.
        try {

            await authApi.logout(
                session.accessToken,
                {
                    signal: AbortSignal.timeout(10000),
                }
            )

        } catch {
            // Không che mất lỗi lưu phiên ban đầu.
        }

        throw error
    }

    currentSession = session

    scheduleExpirationCheck()

    notifySessionChanged('login')

    return { ...session }
}


/**
 * Đăng xuất.
 *
 * Cố gắng thu hồi token tại backend, sau đó luôn xóa phiên tương ứng ở frontend.
 */
export async function logout() {

    const session = getSession()

    if (!session) {

        clearSession()

        return
    }

    const token = session.accessToken

    try {

        await authApi.logout(
            token,
            {
                signal: AbortSignal.timeout(10000),
            }
        )

    } finally {

        clearSession(token, 'logout')
    }
}


// ========================================
// XỬ LÝ TOKEN BỊ BACKEND TỪ CHỐI
// ========================================

subscribeUnauthorized(rejectedToken => {

    clearSession(
        rejectedToken,
        'rejected'
    )
})


// ========================================
// THEO DÕI THỜI HẠN PHIÊN
// ========================================

scheduleExpirationCheck()

let checkingToken = null

/**
 * Xác minh lại phiên khi người dùng quay về cửa sổ hoặc tab hiện tại.
 */
async function recheckVisibleSession() {
    const session = getSession()
    scheduleExpirationCheck()
    if (!session || checkingToken === session.accessToken) return

    const token = session.accessToken
    checkingToken = token
    try {
        await verifySession(session)
    } catch {
        // Mất kết nối hoặc 403 không chứng minh token bị thu hồi.
    } finally {
        if (checkingToken === token) checkingToken = null
    }
}

window.addEventListener('focus', recheckVisibleSession)

document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') recheckVisibleSession()
})