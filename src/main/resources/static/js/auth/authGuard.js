import { getSession, verifySession } from './auth.js'

import {
    showStatus,
} from '../components/statusMessage.js'


/**
 * Các trang giao diện được phép quay lại sau khi đăng nhập.
 *
 * Chỉ giữ các query parameter cần thiết.
 */
const allowedPages = new Map([

    ['/', []],

    ['/index.html', []],

    ['/pages/movies.html', ['keyword']],

    ['/pages/movie-detail.html', ['maPhim']],

    ['/pages/showtimes.html', ['sort']],

    ['/pages/showtime-detail.html', ['maSuatChieu']],

    ['/pages/seats.html', ['maSuatChieu']],

    ['/pages/bookings.html', []],

    ['/pages/booking-detail.html', ['maDon']],

    ['/pages/profile.html', []],

    ['/pages/change-password.html', []],

    ['/pages/admin/index.html', []],

    ['/pages/admin/movies.html', []],

    ['/pages/admin/rooms.html', []],

    ['/pages/admin/seats.html', ['maPhong']],

    ['/pages/admin/showtimes.html', []],
])


let redirecting = false


/**
 * Kiểm tra URL quay lại có thuộc hệ thống hay không.
 *
 * Không giữ các query parameter không cần thiết.
 */
export function getSafeReturnTo(value) {

    if (
        typeof value !== 'string' ||
        !value.startsWith('/') ||
        value.startsWith('//') ||
        value.includes('\\')
    ) {

        return null
    }

    try {

        const url = new URL(
            value,
            window.location.origin
        )

        if (
            url.origin !== window.location.origin ||
            url.username ||
            url.password ||
            !allowedPages.has(url.pathname)
        ) {

            return null
        }

        const safeParams = new URLSearchParams()

        const keys = allowedPages.get(url.pathname)

        for (const key of keys) {

            const value =
                url.searchParams.get(key)

            if (value && value.trim() !== '') {

                safeParams.set(key, value)
            }
        }

        const query = safeParams.toString()

        return url.pathname +
            (query ? `?${query}` : '')

    } catch {

        return null
    }
}


/**
 * Tạo URL đăng nhập.
 */
export function buildLoginUrl(
    returnTo,
    notice
) {

    const params = new URLSearchParams()

    const safeReturnTo =
        getSafeReturnTo(returnTo)

    if (safeReturnTo) {

        params.set('returnTo', safeReturnTo)
    }

    if (notice) {

        params.set('notice', notice)
    }

    const query = params.toString()

    return '/pages/login.html' +
        (query ? `?${query}` : '')
}


/**
 * Chuyển đến trang đăng nhập.
 *
 * Lưu lại đường dẫn giao diện hiện tại.
 */
export function redirectToLogin(
    notice = 'login-required'
) {

    if (redirecting) {
        return
    }

    redirecting = true

    const returnTo =
        window.location.pathname +
        window.location.search

    window.location.replace(
        buildLoginUrl(returnTo, notice)
    )
}


/**
 * Xác định trang đích sau khi đăng nhập dựa theo vai trò và returnTo hợp lệ.
 */
export function getLoginDestination(
    role,
    returnTo
) {

    const safeReturnTo =
        getSafeReturnTo(returnTo)

    const returnPathname = safeReturnTo
        ? new URL(safeReturnTo, window.location.origin).pathname
        : null

    if (role === 'QUAN_LY') {

        const managerDisallowedPaths = [
            '/pages/bookings.html',
            '/pages/booking-detail.html',
            '/pages/seats.html',
        ]

        if (
            safeReturnTo &&
            returnPathname &&
            !managerDisallowedPaths.includes(returnPathname)
        ) {

            return safeReturnTo
        }

        return '/pages/admin/index.html'
    }

    if (role === 'KHACH_HANG') {

        if (
            safeReturnTo &&
            returnPathname &&
            !returnPathname.startsWith('/pages/admin/')
        ) {

            return safeReturnTo
        }

        return '/pages/movies.html'
    }

    return '/pages/movies.html'
}


/**
 * Hiển thị lỗi kiểm tra quyền truy cập.
 */
function showGuardError(message) {

    const statusElement =
        document.getElementById('page-status')

    showStatus(
        statusElement,
        'error',
        message
    )
}


/**
 * Kiểm tra xác thực và phân quyền.
 *
 * allowedRoles = []: Cho phép cả hai vai trò đã xác thực.
 *
 * allowedRoles = ['KHACH_HANG']: Chỉ cho phép khách hàng.
 *
 * allowedRoles = ['QUAN_LY']: Chỉ cho phép quản lý.
 *
 * Trả về phiên khi hợp lệ, null khi thất bại.
 */
export async function requireAuth(allowedRoles = []) {
    const session = getSession()
    if (!session) {
        redirectToLogin()
        return null
    }

    try {
        const active = await verifySession(session)
        if (!active || getSession()?.accessToken !== active.accessToken) {
            if (!getSession()) redirectToLogin('session-expired')
            return null
        }

        if (allowedRoles.length > 0 && !allowedRoles.includes(active.vaiTro)) {
            showGuardError('Bạn không có quyền sử dụng chức năng này.')
            return null
        }
        return active
    } catch (error) {
        if (getSession()?.accessToken !== session.accessToken) return null
        showGuardError(error.status === 403
            ? 'Bạn không có quyền truy cập tài nguyên này.'
            : error.message || 'Không thể kiểm tra phiên đăng nhập.')
        return null
    }
}