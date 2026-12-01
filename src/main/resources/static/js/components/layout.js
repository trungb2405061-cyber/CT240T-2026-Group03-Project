import { renderHeader } from './header.js'
import { renderFooter } from './footer.js'
import { showStatus } from './statusMessage.js'

import {
    getSession,
    logout,
} from '../auth/auth.js'

import {
    redirectToLogin,
    buildLoginUrl,
} from '../auth/authGuard.js'


let initialized = false
let logoutInProgress = false

/**
 * Kiểm tra đây có phải trang yêu cầu đăng nhập.
 */
function isProtectedPage() {

    const protectedPaths = [

        '/pages/profile.html',

        '/pages/change-password.html',

        '/pages/bookings.html',

        '/pages/booking-detail.html',
    ]

    const pathname = window.location.pathname

    return (
        protectedPaths.includes(pathname) ||

        pathname.startsWith('/pages/admin/') ||

        document.body.hasAttribute(
            'data-auth-required'
        )
    )
}


/**
 * Ẩn nội dung riêng tư khi phiên không còn hợp lệ.
 */
function hidePrivateContent() {

    document.querySelectorAll('[data-private]')
        .forEach(element => {

            element.hidden = true
        })
}


/**
 * Xử lý thao tác đăng xuất từ Header.
 */
async function handleLogout(event) {

    if (logoutInProgress) {
        return
    }

    const button = event?.currentTarget

    logoutInProgress = true

    if (button) {

        button.disabled = true
        button.textContent = 'Đang đăng xuất...'
    }

    let notice = 'logout-success'

    try {

        if (getSession()) {

            await logout()

        } else {

            notice = 'session-expired'
        }

    } catch (error) {

        if (
            error.status === 401 &&
            error.error === 'UNAUTHENTICATED'
        ) {

            notice = 'session-expired'

        } else {

            notice = 'logout-uncertain'
        }
    }

    logoutInProgress = false
    // Không điều hướng nếu một phiên mới đã được thiết lập trong lúc chờ đăng xuất.
    if (getSession()) return

    // Nếu chưa xác nhận được việc thu hồi token, giữ trang hiện tại để hiển thị thông báo.
    if (notice === 'logout-uncertain') {      
        const statusElement = document.getElementById('page-status')
        showStatus(
            statusElement,
            'info',
            'Đã đăng xuất trên trình duyệt, nhưng chưa xác nhận được việc thu hồi token tại máy chủ. Bạn có thể đăng nhập lại khi máy chủ hoạt động.'
        )
        return
    }

    window.location.replace(
        buildLoginUrl(null, notice)
    )
}


/**
 * Cập nhật Header theo phiên hiện tại.
 */
function refreshHeader() {

    renderHeader({

        session: getSession(),

        onLogout: handleLogout,
    })
}

/**
 * Ẩn dữ liệu riêng tư và cập nhật giao diện khi trạng thái phiên thay đổi.
 */
function handleSessionChanged(event) {
    const reason = event.detail?.reason
    hidePrivateContent()
    refreshHeader()

    const session = getSession()
    if (!isProtectedPage()) return

    if (session) {
        window.location.reload()
        return
    }

    if (!logoutInProgress && ['expired', 'rejected', 'invalid'].includes(reason)) {
        redirectToLogin('session-expired')
    }
}


/**
 * Khởi tạo layout dùng chung.
 */
export function initLayout() {

    if (initialized) {

        refreshHeader()

        return
    }

    initialized = true

    refreshHeader()

    renderFooter()

    // Cập nhật giao diện khi đăng nhập, đăng xuất hoặc token không còn hiệu lực.
    window.addEventListener(
        'auth:changed',
        handleSessionChanged
    )

    // Không giữ nội dung riêng tư hiển thị trong trang được trình duyệt lưu để quay lại.
    window.addEventListener('pagehide', () => {

        hidePrivateContent()
    })

    // Kiểm tra lại toàn bộ trang khi người dùng quay lại bằng bộ nhớ đệm điều hướng.
    window.addEventListener('pageshow', event => {

        if (event.persisted) {

            window.location.reload()
        }
    })
}