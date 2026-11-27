import { initLayout } from '../components/layout.js'

import {
    showStatus,
    clearStatus,
} from '../components/statusMessage.js'

import {
    requireAuth,
} from '../auth/authGuard.js'

import { httpClient } from '../api/httpClient.js'


// ========================================
// 1. KHỞI TẠO BỐ CỤC TRANG
// ========================================

initLayout()

// Kiểm tra quyền truy cập các trang quản lý đơn đang ở trạng thái giữ chỗ.
const customerOnlyPages = [

    '/pages/bookings.html',

    '/pages/booking-detail.html',
]


async function protectBookingPlaceholder() {

    const currentPath =
        window.location.pathname

    if (!customerOnlyPages.includes(currentPath)) {

        return
    }

    const card =
        document.querySelector('main .card')

    if (card) {

        card.hidden = true

        card.setAttribute(
            'data-private',
            ''
        )
    }

    const session =
        await requireAuth(['KHACH_HANG'])

    if (session && card) {

        card.hidden = false
    }
}

protectBookingPlaceholder()

// ========================================
// 2. LẤY CÁC PHẦN TỬ KIỂM TRA API
// ========================================

const publicButton =
    document.getElementById('check-public-api')

const protectedButton =
    document.getElementById('check-protected-api')

const statusElement =
    document.getElementById('api-check-status')

// ========================================
// 3. QUẢN LÝ TRẠNG THÁI ĐANG TẢI
// ========================================

function setLoading(isLoading) {

    if (publicButton) {
        publicButton.disabled = isLoading
    }

    if (protectedButton) {
        protectedButton.disabled = isLoading
    }

    if (isLoading) {

        showStatus(
            statusElement,
            'loading',
            'Đang kiểm tra kết nối...'
        )
    }
}

// ========================================
// 4. KIỂM TRA API CÔNG KHAI
// ========================================

async function checkPublicApi() {

    clearStatus(statusElement)

    setLoading(true)

    try {

        const movies = await httpClient.get('/movies')

        if (!Array.isArray(movies)) {

            showStatus(
                statusElement,
                'error',
                'API phim không trả về một danh sách.'
            )

            return
        }

        showStatus(
            statusElement,
            'success',
            `Kết nối thành công! Backend trả về ${movies.length} phim.`
        )

    } catch (error) {

        showStatus(
            statusElement,
            'error',
            error.message || 'Không thể kết nối backend.'
        )

    } finally {

        setLoading(false)
    }
}

// ========================================
// 5. KIỂM TRA API YÊU CẦU XÁC THỰC
// ========================================

async function checkProtectedApi() {

    clearStatus(statusElement)

    setLoading(true)

    try {

        // Cố ý không gửi Bearer Token.
        await httpClient.get('/users/me')

        // Nếu API cho truy cập thì có lỗi phân quyền.
        showStatus(
            statusElement,
            'error',
            'Không có token nhưng API vẫn cho phép truy cập.'
        )

    } catch (error) {

        // Kết quả mong đợi: HTTP 401.
        if (
            error.status === 401 &&
            error.error === 'UNAUTHENTICATED'
        ) {

            showStatus(
                statusElement,
                'success',
                'Kiểm tra thành công: HTTP 401 - UNAUTHENTICATED.'
            )

        } else {

            showStatus(
                statusElement,
                'error',
                error.message || 'Lỗi kiểm tra xác thực.'
            )
        }

    } finally {

        setLoading(false)
    }
}

// ========================================
// 6. ĐĂNG KÝ SỰ KIỆN
// ========================================

if (publicButton) {

    publicButton.addEventListener(
        'click',
        checkPublicApi
    )
}

if (protectedButton) {

    protectedButton.addEventListener(
        'click',
        checkProtectedApi
    )
}