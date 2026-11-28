import { initLayout } from '../components/layout.js'
import {
    showStatus,
    clearStatus,
} from '../components/statusMessage.js'
import {
    getSession,
    hasRole,
} from '../auth/auth.js'
import {
    requireAuth,
    redirectToLogin,
} from '../auth/authGuard.js'
import { bookingManagementApi } from '../api/bookingManagementApi.js'
import { createBookingCard } from '../components/bookingCard.js'

// ========================================
// 1. CÁC PHẦN TỬ GIAO DIỆN
// ========================================

const pageStatus = document.getElementById('page-status')
const retryActions = document.getElementById('bookings-retry-actions')
const retryButton = document.getElementById('retry-bookings')
const bookingsContent = document.getElementById('bookings-content')
const bookingsCount = document.getElementById('bookings-count')
const bookingsEmpty = document.getElementById('bookings-empty')
const bookingsList = document.getElementById('bookings-list')
const reloadButton = document.getElementById('reload-bookings')

// Ngăn gọi API trùng lặp khi đang tải.
let loading = false

// ========================================
// 2. HIỂN THỊ DANH SÁCH ĐƠN
// ========================================

/**
 * Hiển thị danh sách đơn đặt vé theo đúng thứ tự backend trả về.
 *
 * @param {Array<Object>} bookings Danh sách BookingResponse
 */
function renderBookings(bookings) {
    bookingsList.replaceChildren()
    bookingsCount.textContent = `${bookings.length} đơn đặt vé`

    if (bookings.length === 0) {
        bookingsEmpty.hidden = false
        showStatus(
            pageStatus,
            'empty',
            'Bạn chưa có đơn đặt vé nào.'
        )
        return
    }

    bookingsEmpty.hidden = true
    clearStatus(pageStatus)

    const fragment = document.createDocumentFragment()

    bookings.forEach(booking => {
        fragment.append(createBookingCard(booking))
    })

    bookingsList.append(fragment)
}

// ========================================
// 3. XỬ LÝ LỖI API
// ========================================

/**
 * Hiển thị thông báo lỗi phù hợp theo mã lỗi thống nhất.
 *
 * @param {Error} error Đối tượng ApiError hoặc Error
 */
function handleLoadError(error) {
    // Phiên không còn hợp lệ tại backend -> chuyển về trang đăng nhập.
    if (
        error?.status === 401 &&
        error?.error === 'UNAUTHENTICATED'
    ) {
        if (!getSession()) {
            redirectToLogin('session-expired')
        }
        return
    }

    // Không đủ quyền (403) -> không xóa phiên hợp lệ.
    if (
        error?.status === 403 ||
        error?.error === 'FORBIDDEN'
    ) {
        showStatus(
            pageStatus,
            'error',
            error.message ||
            'Bạn không có quyền truy cập lịch sử đặt vé.'
        )
        return
    }

    // Lỗi kết nối mạng hoặc lỗi máy chủ.
    if (
        error?.status === 0 ||
        error?.error === 'NETWORK_ERROR'
    ) {
        showStatus(
            pageStatus,
            'error',
            error.message ||
            'Không thể kết nối đến máy chủ. Vui lòng thử lại.'
        )
    } else {
        showStatus(
            pageStatus,
            'error',
            error?.message ||
            'Không thể tải lịch sử đặt vé.'
        )
    }

    retryActions.hidden = !getSession()
}

// ========================================
// 4. TẢI LỊCH SỬ ĐẶT VÉ
// ========================================

async function loadBookings() {
    if (loading) {
        return
    }

    loading = true
    reloadButton.disabled = true
    retryButton.disabled = true
    bookingsContent.hidden = true
    bookingsEmpty.hidden = true
    retryActions.hidden = true

    showStatus(
        pageStatus,
        'loading',
        'Đang tải lịch sử đặt vé...'
    )

    try {
        // Chỉ cho phép vai trò KHACH_HANG truy cập lịch sử đặt vé.
        const session = await requireAuth(['KHACH_HANG'])

        if (!session) {
            // Chỉ hiển thị nút thử lại nếu vẫn còn phiên KHACH_HANG cục bộ
            // (trường hợp mất kết nối mạng khi requireAuth gọi backend).
            retryActions.hidden = !hasRole('KHACH_HANG')
            return
        }

        const token = session.accessToken
        const bookings = await bookingManagementApi.getMyBookings(token)

        const activeSession = getSession()

        // Không hiển thị dữ liệu riêng tư nếu phiên đã thay đổi trong lúc chờ API.
        if (
            !activeSession ||
            activeSession.accessToken !== token
        ) {
            return
        }

        if (!Array.isArray(bookings)) {
            throw new Error('Dữ liệu lịch sử đặt vé từ máy chủ không hợp lệ.')
        }

        renderBookings(bookings)
        bookingsContent.hidden = false
    } catch (error) {
        handleLoadError(error)
    } finally {
        loading = false
        reloadButton.disabled = false
        retryButton.disabled = false
    }
}

// ========================================
// 5. KHỞI TẠO TRANG
// ========================================

function initPage() {
    initLayout()

    reloadButton.addEventListener('click', loadBookings)
    retryButton.addEventListener('click', loadBookings)

    loadBookings()
}

initPage()
