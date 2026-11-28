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
import {
    formatDateTime,
    formatCurrency,
    getBookingStatusInfo,
    getTicketStatusInfo,
    createStatusBadge,
} from '../components/bookingCard.js'

// ========================================
// 1. CÁC PHẦN TỬ GIAO DIỆN
// ========================================

const pageStatus = document.getElementById('page-status')
const fallbackActions = document.getElementById('detail-fallback-actions')
const retryButton = document.getElementById('retry-booking-detail')
const detailContent = document.getElementById('booking-detail-content')

const maDonHeading = document.getElementById('detail-ma-don')
const statusBadgeContainer = document.getElementById('detail-status-badge')
const maSuatChieuEl = document.getElementById('detail-ma-suat-chieu')
const ngayTaoEl = document.getElementById('detail-ngay-tao')
const trangThaiTextEl = document.getElementById('detail-trang-thai-text')
const soLuongVeEl = document.getElementById('detail-so-luong-ve')
const tongTienEl = document.getElementById('detail-tong-tien')
const statusNoteEl = document.getElementById('detail-status-note')
const ticketsBody = document.getElementById('detail-tickets-body')

const openCancelButton = document.getElementById('open-cancel-confirm')
const reloadButton = document.getElementById('reload-booking-detail')
const seatsLink = document.getElementById('view-showtime-seats-link')

const cancelConfirmPanel = document.getElementById('cancel-confirm-panel')
const confirmCancelButton = document.getElementById('confirm-cancel-booking')
const dismissCancelButton = document.getElementById('dismiss-cancel-confirm')

// ========================================
// 2. TRẠNG THÁI TRANG
// ========================================

const urlParams = new URLSearchParams(window.location.search)
const maDonParam = (urlParams.get('maDon') || '').trim()

let currentBooking = null
let pageToken = null
let loading = false
let cancelling = false

// ========================================
// 3. HIỂN THỊ DỮ LIỆU ĐƠN VÀ DANH SÁCH VÉ
// ========================================

/**
 * Đóng hộp thoại xác nhận hủy đơn.
 */
function closeCancelConfirm() {
    cancelConfirmPanel.hidden = true
}

/**
 * Mở hộp thoại xác nhận hủy đơn khi đơn còn ở trạng thái cho phép hủy.
 */
function openCancelConfirm() {
    if (
        loading ||
        cancelling ||
        !currentBooking ||
        currentBooking.trangThai !== 'CHUA_THANH_TOAN'
    ) {
        return
    }

    cancelConfirmPanel.hidden = false
    dismissCancelButton.focus()
}

/**
 * Hiển thị ghi chú nghiệp vụ theo đúng trạng thái backend cung cấp.
 * Không suy diễn trạng thái thanh toán hay thông báo hoàn tiền.
 *
 * @param {string} status TrangThaiHoaDon
 */
function updateStatusNote(status) {
    if (status === 'CHUA_THANH_TOAN') {
        statusNoteEl.textContent =
            'Đơn đang ở trạng thái chưa thanh toán. ' +
            'Bạn có thể yêu cầu hủy toàn bộ đơn trước khi suất chiếu bắt đầu.'
        statusNoteEl.hidden = false
        return
    }

    if (status === 'DA_HUY') {
        statusNoteEl.textContent =
            'Đơn đặt vé này đã bị hủy. ' +
            'Tất cả vé trong đơn không còn hiệu lực và ghế đã được giải phóng.'
        statusNoteEl.hidden = false
        return
    }

    if (status === 'DA_THANH_TOAN') {
        statusNoteEl.textContent =
            'Đơn đặt vé đã thanh toán không hỗ trợ thao tác hủy trên giao diện.'
        statusNoteEl.hidden = false
        return
    }

    statusNoteEl.textContent = ''
    statusNoteEl.hidden = true
}

/**
 * Hiển thị bảng danh sách vé thuộc đơn.
 *
 * @param {Array<Object>} tickets Danh sách BookedTicketResponse
 */
function renderTickets(tickets) {
    ticketsBody.replaceChildren()

    if (!Array.isArray(tickets) || tickets.length === 0) {
        const emptyRow = document.createElement('tr')
        const emptyCell = document.createElement('td')
        emptyCell.colSpan = 5
        emptyCell.className = 'muted-text'
        emptyCell.textContent = 'Không có vé nào trong đơn đặt vé này.'
        emptyRow.append(emptyCell)
        ticketsBody.append(emptyRow)
        return
    }

    const fragment = document.createDocumentFragment()

    tickets.forEach((ticket, index) => {
        const row = document.createElement('tr')

        const indexCell = document.createElement('td')
        indexCell.textContent = String(index + 1)

        const ticketIdCell = document.createElement('td')
        ticketIdCell.className = 'ticket-code-cell'
        ticketIdCell.textContent = ticket.maVe || 'Không xác định'

        const seatIdCell = document.createElement('td')
        seatIdCell.textContent = ticket.maGhe || 'Không xác định'

        const priceCell = document.createElement('td')
        priceCell.className = 'ticket-price-cell'
        priceCell.textContent = formatCurrency(ticket.giaVe)

        const statusCell = document.createElement('td')
        statusCell.append(
            createStatusBadge(getTicketStatusInfo(ticket.trangThai))
        )

        row.append(
            indexCell,
            ticketIdCell,
            seatIdCell,
            priceCell,
            statusCell
        )
        fragment.append(row)
    })

    ticketsBody.append(fragment)
}

/**
 * Hiển thị chi tiết đơn từ BookingResponse do backend trả về.
 *
 * @param {Object} booking BookingResponse
 */
function renderBookingDetail(booking) {
    currentBooking = booking

    const statusInfo = getBookingStatusInfo(booking.trangThai)
    const ticketCount = Array.isArray(booking.danhSachVe)
        ? booking.danhSachVe.length
        : 0

    maDonHeading.textContent = booking.maDon || ''

    statusBadgeContainer.replaceChildren()
    statusBadgeContainer.append(createStatusBadge(statusInfo))

    maSuatChieuEl.textContent = booking.maSuatChieu || 'Chưa cập nhật'
    ngayTaoEl.textContent = formatDateTime(booking.ngayTao)
    trangThaiTextEl.textContent = statusInfo.label
    soLuongVeEl.textContent = `${ticketCount} vé`

    // Hiển thị đúng tổng tiền theo BookingResponse, không tự tính lại.
    tongTienEl.textContent = formatCurrency(booking.tongTien)

    updateStatusNote(booking.trangThai)

    // Cập nhật liên kết xem sơ đồ ghế của suất chiếu tương ứng.
    if (booking.maSuatChieu) {
        const seatsParams = new URLSearchParams()
        seatsParams.set('maSuatChieu', booking.maSuatChieu)
        seatsLink.href = `/pages/seats.html?${seatsParams.toString()}`
        seatsLink.hidden = false
    } else {
        seatsLink.hidden = true
    }

    // Chỉ hiển thị nút hủy khi đơn đang ở trạng thái CHUA_THANH_TOAN.
    const canRequestCancel = booking.trangThai === 'CHUA_THANH_TOAN'
    openCancelButton.hidden = !canRequestCancel
    openCancelButton.disabled = !canRequestCancel || cancelling

    if (!canRequestCancel) {
        closeCancelConfirm()
    }

    renderTickets(booking.danhSachVe)
}

// ========================================
// 4. XỬ LÝ LỖI TẢI ĐƠN
// ========================================

function handleLoadError(error) {
    if (
        error?.status === 401 &&
        error?.error === 'UNAUTHENTICATED'
    ) {
        if (!getSession()) {
            redirectToLogin('session-expired')
        }
        return
    }

    if (
        error?.status === 403 ||
        error?.error === 'FORBIDDEN'
    ) {
        showStatus(
            pageStatus,
            'error',
            error.message ||
            'Bạn không có quyền truy cập đơn đặt vé này.'
        )
        return
    }

    if (
        error?.status === 404 ||
        error?.error === 'NOT_FOUND'
    ) {
        // Không tiết lộ sự tồn tại của đơn thuộc khách hàng khác.
        showStatus(
            pageStatus,
            'error',
            'Không tìm thấy đơn đặt vé hoặc bạn không có quyền truy cập đơn này.'
        )
        retryButton.hidden = true
        fallbackActions.hidden = false
        return
    }

    if (
        error?.status === 400 ||
        error?.error === 'INVALID_PARAMETER'
    ) {
        showStatus(
            pageStatus,
            'error',
            error.message || 'Mã đơn đặt vé không hợp lệ.'
        )
        retryButton.hidden = true
        fallbackActions.hidden = false
        return
    }

    showStatus(
        pageStatus,
        'error',
        error?.message || 'Không thể tải thông tin đơn đặt vé.'
    )

    const canRetry = Boolean(getSession())
    retryButton.hidden = !canRetry
    fallbackActions.hidden = false
}

// ========================================
// 5. TẢI CHI TIẾT ĐƠN ĐẶT VÉ
// ========================================

/**
 * Kiểm tra dữ liệu BookingResponse cơ bản trước khi hiển thị.
 */
function isValidBookingResponse(booking) {
    return Boolean(
        booking &&
        typeof booking === 'object' &&
        typeof booking.maDon === 'string' &&
        booking.maDon.trim() !== '' &&
        Array.isArray(booking.danhSachVe)
    )
}

async function loadBookingDetail() {
    if (loading || cancelling) {
        return
    }

    loading = true
    reloadButton.disabled = true
    retryButton.disabled = true
    detailContent.hidden = true
    fallbackActions.hidden = true
    retryButton.hidden = true
    closeCancelConfirm()
    currentBooking = null
    pageToken = null

    showStatus(
        pageStatus,
        'loading',
        'Đang tải chi tiết đơn đặt vé...'
    )

    try {
        // Luôn kiểm tra xác thực và vai trò KHACH_HANG trước khi đọc/tải dữ liệu đơn.
        const session = await requireAuth(['KHACH_HANG'])

        if (!session) {
            if (hasRole('KHACH_HANG')) {
                retryButton.hidden = false
                fallbackActions.hidden = false
            }
            return
        }

        if (!maDonParam) {
            showStatus(
                pageStatus,
                'error',
                'Thiếu mã đơn đặt vé trên đường dẫn. Vui lòng chọn đơn từ lịch sử đặt vé.'
            )
            retryButton.hidden = true
            fallbackActions.hidden = false
            return
        }

        const token = session.accessToken
        const booking = await bookingManagementApi.getBookingDetail(
            maDonParam,
            token
        )

        const activeSession = getSession()

        // Không hiển thị dữ liệu riêng tư nếu phiên đã thay đổi.
        if (
            !activeSession ||
            activeSession.accessToken !== token
        ) {
            return
        }

        if (!isValidBookingResponse(booking)) {
            throw new Error('Dữ liệu chi tiết đơn đặt vé từ máy chủ không hợp lệ.')
        }

        pageToken = token
        renderBookingDetail(booking)
        clearStatus(pageStatus)
        detailContent.hidden = false
    } catch (error) {
        handleLoadError(error)
    } finally {
        loading = false
        reloadButton.disabled = false
        retryButton.disabled = false
    }
}

// ========================================
// 6. ĐỐI CHIẾU LẠI ĐƠN KHI HỦY BỊ MẤT KẾT NỐI
// ========================================

/**
 * Kiểm tra lại trạng thái thực tế của đơn từ máy chủ khi thao tác hủy
 * gặp lỗi kết nối mạng (không tự động gửi lại POST /cancel).
 *
 * @param {string} maDon Mã đơn đặt vé
 * @param {string} token Bearer Token
 */
async function reconcileAfterUncertainCancel(maDon, token) {
    try {
        const latestBooking = await bookingManagementApi.getBookingDetail(
            maDon,
            token
        )

        const activeSession = getSession()

        if (
            !activeSession ||
            activeSession.accessToken !== token
        ) {
            return
        }

        if (!isValidBookingResponse(latestBooking)) {
            showStatus(
                pageStatus,
                'error',
                'Mất kết nối trong quá trình hủy đơn và không thể xác minh trạng thái mới. ' +
                'Vui lòng tải lại đơn để kiểm tra.'
            )
            return
        }

        renderBookingDetail(latestBooking)

        if (latestBooking.trangThai === 'DA_HUY') {
            showStatus(
                pageStatus,
                'info',
                'Đã kiểm tra lại từ máy chủ: đơn đặt vé hiện đang ở trạng thái Đã hủy.'
            )
            return
        }

        showStatus(
            pageStatus,
            'error',
            'Mất kết nối trong quá trình hủy đơn. ' +
            'Dữ liệu mới nhất từ máy chủ cho thấy đơn chưa bị hủy.'
        )
    } catch (checkError) {
        if (
            checkError?.status === 401 &&
            checkError?.error === 'UNAUTHENTICATED'
        ) {
            if (!getSession()) {
                redirectToLogin('session-expired')
            }
            return
        }

        showStatus(
            pageStatus,
            'error',
            'Mất kết nối đến máy chủ trong quá trình hủy đơn và chưa thể kiểm tra lại trạng thái đơn. ' +
            'Vui lòng tải lại đơn để xác nhận kết quả trước khi thử lại.'
        )
    }
}

/**
 * Đồng bộ lại dữ liệu đơn khi backend từ chối hủy (ví dụ 409 BOOKING_NOT_ALLOWED)
 * mà không ghi đè thông báo lỗi nghiệp vụ hiện tại.
 */
async function syncLatestBookingSilently(maDon, token) {
    try {
        const latestBooking = await bookingManagementApi.getBookingDetail(
            maDon,
            token
        )

        const activeSession = getSession()

        if (
            activeSession &&
            activeSession.accessToken === token &&
            isValidBookingResponse(latestBooking)
        ) {
            renderBookingDetail(latestBooking)
        }
    } catch {
        // Không ghi đè thông báo lỗi hủy đơn ban đầu.
    }
}

// ========================================
// 7. XỬ LÝ HỦY ĐƠN ĐẶT VÉ
// ========================================

function setCancelControlsBusy(busy) {
    openCancelButton.disabled = busy
    reloadButton.disabled = busy
    confirmCancelButton.disabled = busy
    dismissCancelButton.disabled = busy
    confirmCancelButton.textContent = busy
        ? 'Đang hủy đơn...'
        : 'Xác nhận hủy đơn'
}

async function handleConfirmCancel() {
    if (
        loading ||
        cancelling ||
        !currentBooking ||
        currentBooking.trangThai !== 'CHUA_THANH_TOAN'
    ) {
        return
    }

    const maDonToCancel = currentBooking.maDon

    cancelling = true
    setCancelControlsBusy(true)

    let activeToken = null

    try {
        // Kiểm tra lại phiên đăng nhập và vai trò KHACH_HANG trước khi gửi request hủy.
        const session = await requireAuth(['KHACH_HANG'])

        if (!session) {
            closeCancelConfirm()
            return
        }

        activeToken = session.accessToken

        if (pageToken && activeToken !== pageToken) {
            detailContent.hidden = true
            retryButton.hidden = false
            fallbackActions.hidden = false
            showStatus(
                pageStatus,
                'error',
                'Phiên đăng nhập đã thay đổi. Vui lòng tải lại trang để kiểm tra đơn.'
            )
            return
        }

        const updatedBooking = await bookingManagementApi.cancelBooking(
            maDonToCancel,
            activeToken
        )

        const activeSession = getSession()

        if (
            !activeSession ||
            activeSession.accessToken !== activeToken
        ) {
            return
        }

        if (!isValidBookingResponse(updatedBooking)) {
            throw new Error('Phản hồi hủy đơn từ máy chủ không hợp lệ.')
        }

        closeCancelConfirm()
        renderBookingDetail(updatedBooking)

        showStatus(
            pageStatus,
            'success',
            'Hủy đơn đặt vé thành công. Trạng thái đơn, vé và tổng tiền đã được cập nhật.'
        )
    } catch (error) {
        closeCancelConfirm()

        if (
            error?.status === 401 &&
            error?.error === 'UNAUTHENTICATED'
        ) {
            if (!getSession()) {
                redirectToLogin('session-expired')
            }
            return
        }

        if (
            error?.status === 403 ||
            error?.error === 'FORBIDDEN'
        ) {
            showStatus(
                pageStatus,
                'error',
                error.message ||
                'Bạn không có quyền hủy đơn đặt vé này.'
            )
            return
        }

        if (
            error?.status === 404 ||
            error?.error === 'NOT_FOUND'
        ) {
            showStatus(
                pageStatus,
                'error',
                'Không tìm thấy đơn đặt vé hoặc bạn không có quyền truy cập đơn này.'
            )
            return
        }

        if (
            error?.status === 409 ||
            error?.error === 'BOOKING_NOT_ALLOWED'
        ) {
            showStatus(
                pageStatus,
                'error',
                error.message ||
                'Đơn đặt vé hiện không đủ điều kiện để hủy.'
            )

            if (activeToken) {
                await syncLatestBookingSilently(maDonToCancel, activeToken)
            }
            return
        }

        if (
            (error?.status === 0 || error?.error === 'NETWORK_ERROR') &&
            activeToken
        ) {
            await reconcileAfterUncertainCancel(maDonToCancel, activeToken)
            return
        }

        showStatus(
            pageStatus,
            'error',
            error?.message || 'Không thể hủy đơn đặt vé.'
        )
    } finally {
        cancelling = false
        setCancelControlsBusy(false)

        if (currentBooking) {
            const canRequestCancel =
                currentBooking.trangThai === 'CHUA_THANH_TOAN'
            openCancelButton.hidden = !canRequestCancel
            openCancelButton.disabled = !canRequestCancel
        }
    }
}

// ========================================
// 8. KHỞI TẠO TRANG
// ========================================

function initPage() {
    initLayout()

    reloadButton.addEventListener('click', loadBookingDetail)
    retryButton.addEventListener('click', loadBookingDetail)
    openCancelButton.addEventListener('click', openCancelConfirm)
    dismissCancelButton.addEventListener('click', closeCancelConfirm)
    confirmCancelButton.addEventListener('click', handleConfirmCancel)

    document.addEventListener('keydown', event => {
        if (
            event.key === 'Escape' &&
            !cancelConfirmPanel.hidden &&
            !cancelling
        ) {
            closeCancelConfirm()
            openCancelButton.focus()
        }
    })

    loadBookingDetail()
}

initPage()
