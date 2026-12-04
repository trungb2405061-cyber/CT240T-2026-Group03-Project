
import { initLayout } from '../components/layout.js'
import { showStatus, clearStatus } from '../components/statusMessage.js'
import { getSession, verifySession } from '../auth/auth.js'
import { requireAuth, redirectToLogin } from '../auth/authGuard.js'
import { getShowtimeDetail, getShowtimeSeats } from '../api/showtimeApi.js'
import { createBooking, getMyBookings } from '../api/bookingApi.js'
import { formatDateTime, formatCurrency } from '../components/showtimeCard.js'
import { renderSeatGrid, formatSeatTypeLabel } from '../components/seatGrid.js'

// 1. KHỞI TẠO TRANG
initLayout()
const pageStatus = document.getElementById('page-status')
const seatGridContainer = document.getElementById('seat-grid-container')
const selectedSeatList = document.getElementById('selected-seat-list')
const estimatedTotal = document.getElementById('estimated-total')
const confirmButton = document.getElementById('confirm-booking')
const reloadButton = document.getElementById('reload-seats')
const bookingResult = document.getElementById('booking-result')
const uncertainBookingPanel = document.getElementById('uncertain-booking-panel')
const retryUncertainBookingButton = document.getElementById('retry-uncertain-booking')
const continueAfterUncertainButton = document.getElementById('continue-after-uncertain')
const PENDING_BOOKING_PREFIX = 'cinema.pending-booking.'
const params = new URLSearchParams(window.location.search)
const maSuatChieu = (params.get('maSuatChieu') || '').trim()

// Trạng thái dữ liệu và thao tác trên trang.
let seatData = []
let selectedSeatIds = new Set()
let isSubmitting = false
let isLoadingSeats = false
let seatDataFresh = false
let seatRequestVersion = 0
let selectionVersion = 0
let bookingOutcomeUncertain = false
let bookingResultSessionToken = null
let activeBookingToken = null
let activeBookingAccountId = null
let pendingBookingCheck = null

/** Xóa kết quả đặt vé thuộc phiên đăng nhập trước. */
function clearBookingResult() {
    bookingResult.replaceChildren()
    bookingResult.hidden = true
    bookingResultSessionToken = null
}
function pendingBookingStorageKey(maTaiKhoan) {
    return `${PENDING_BOOKING_PREFIX}${encodeURIComponent(maTaiKhoan)}:${encodeURIComponent(maSuatChieu)}`
}
function savePendingBookingCheck(check) {
    try { sessionStorage.setItem(pendingBookingStorageKey(check.maTaiKhoan), JSON.stringify(check)); 
		return true 
	}catch { 
		return false 
	}
	
}
function restorePendingBookingCheck(session = getSession()) {
    if (!session?.maTaiKhoan || !maSuatChieu) return null
    try {
        const raw = sessionStorage.getItem(pendingBookingStorageKey(session.maTaiKhoan))
        if (!raw) return null
        const check = JSON.parse(raw)
        const valid = check.maTaiKhoan === session.maTaiKhoan && check.maSuatChieu === maSuatChieu 
		&& Array.isArray(check.danhSachMaGhe) && check.danhSachMaGhe.length > 0 
		&& (check.danhSachMaDonTruocDo === null || Array.isArray(check.danhSachMaDonTruocDo)) 
		&& Number.isFinite(check.thoiDiemBatDau)
        return valid ? check : null
    } catch { return null }
}
function removePendingBookingCheck(maTaiKhoan) {
    if (!maTaiKhoan) return
    try { 
		sessionStorage.removeItem(pendingBookingStorageKey(maTaiKhoan)) 
	} catch {}
    if (pendingBookingCheck?.maTaiKhoan === maTaiKhoan) pendingBookingCheck = null
}
function refreshPendingBookingState(session = getSession()) {
    pendingBookingCheck = restorePendingBookingCheck(session)
    bookingOutcomeUncertain = Boolean(pendingBookingCheck)
    uncertainBookingPanel.hidden = !bookingOutcomeUncertain
    updateConfirmButton()
}

// Không giữ kết quả đơn đặt vé khi người dùng đổi tài khoản hoặc đăng xuất.
window.addEventListener('auth:changed', () => {
    selectionVersion++
    const session = getSession()
    if (bookingResultSessionToken && session?.accessToken !== bookingResultSessionToken) clearBookingResult()
    const requestTokenChanged = Boolean(activeBookingToken && session?.accessToken !== activeBookingToken)
    if (requestTokenChanged) {
        selectedSeatIds.clear()
        seatDataFresh = false
        showStatus(pageStatus, 'info', 'Phiên đăng nhập đã thay đổi trong khi đặt vé. Không sử dụng tiếp dữ liệu cũ; hãy kiểm tra lại kết quả đặt vé bằng đúng tài khoản đã thực hiện thao tác.')
    } else {
        selectedSeatIds.clear()
    }
    pendingBookingCheck = restorePendingBookingCheck(session)
    bookingOutcomeUncertain = Boolean(pendingBookingCheck) || Boolean(requestTokenChanged && session?.maTaiKhoan === activeBookingAccountId)
    uncertainBookingPanel.hidden = !bookingOutcomeUncertain
    updateConfirmButton()
    renderSeats()
})

// 2. HIỂN THỊ THÔNG TIN SUẤT CHIẾU
function renderShowtimeInfo(showtime) {
    document.getElementById('seat-movie-name').textContent = showtime.tenPhim || 'Chưa cập nhật'
    document.getElementById('seat-showtime-id').textContent = showtime.maSuatChieu || ''
    document.getElementById('seat-room-name').textContent = showtime.tenPhongChieu || 'Chưa cập nhật'
    document.getElementById('seat-showtime-time').textContent = formatDateTime(showtime.thoiGianBatDau)
}

// 3. CẬP NHẬT NÚT XÁC NHẬN
function updateConfirmButton() {
    confirmButton.disabled = selectedSeatIds.size === 0 || isSubmitting || isLoadingSeats || !seatDataFresh || bookingOutcomeUncertain
}

// 4. HIỂN THỊ DANH SÁCH GHẾ ĐÃ CHỌN VÀ TỔNG TIỀN
function renderSelectionSummary() {
    selectedSeatList.replaceChildren()
    const selectedSeats = seatData.filter(seat => selectedSeatIds.has(seat.maGhe))

    if (selectedSeats.length === 0) {
        const emptyMessage = document.createElement('p')
        emptyMessage.className = 'muted-text'
        emptyMessage.textContent = 'Bạn chưa chọn ghế nào.'
        selectedSeatList.append(emptyMessage)
    } else {
        selectedSeats.forEach(seat => {
            const item = document.createElement('span')
            item.className = 'selected-seat-item'
            item.textContent = `${seat.soGhe} - ${formatSeatTypeLabel(seat.loaiGhe)} - ${formatCurrency(seat.giaVeDuKien)}`
            selectedSeatList.append(item)
        })
    }

    const total = selectedSeats.reduce((sum, seat) => sum + Number(seat.giaVeDuKien), 0)
    estimatedTotal.textContent = formatCurrency(total)
    updateConfirmButton()
}

// 5. HIỂN THỊ SƠ ĐỒ GHẾ
function renderSeats() {
    renderSeatGrid(seatGridContainer, seatData, selectedSeatIds, handleSeatToggle)
    renderSelectionSummary()

    if (isSubmitting || isLoadingSeats || !seatDataFresh || bookingOutcomeUncertain) {
        seatGridContainer.querySelectorAll('button').forEach(button => { button.disabled = true })
    }
}

// 6. XỬ LÝ CHỌN VÀ BỎ CHỌN GHẾ
function handleSeatToggle(seat) {
    if (isSubmitting || isLoadingSeats || !seatDataFresh || bookingOutcomeUncertain) return
    if (seat.trangThai !== 'TRONG') return

    if (selectedSeatIds.has(seat.maGhe)) selectedSeatIds.delete(seat.maGhe)
    else selectedSeatIds.add(seat.maGhe)

    clearStatus(pageStatus)
    renderSeats()
}

// 7. TẢI LẠI THÔNG TIN SUẤT CHIẾU VÀ GHẾ
/**
 * Tải dữ liệu mới từ backend; chỉ giữ lại các ghế vẫn còn trống nếu được yêu cầu.
 * @param {boolean} preserveSelection Có giữ lại các ghế vẫn còn trống hay không.
 * @returns {Promise<number>} Số ghế bị loại khỏi danh sách đang chọn.
 */
async function fetchSeatData(preserveSelection = false) {
    const requestVersion = ++seatRequestVersion
    const previousSelection = [...selectedSeatIds]
    const selectionVersionAtStart = selectionVersion

    isLoadingSeats = true
    reloadButton.disabled = true
    updateConfirmButton()
    renderSeats()

    try {
        const [showtime, seats] = await Promise.all([getShowtimeDetail(maSuatChieu), getShowtimeSeats(maSuatChieu)])

        // Bỏ qua response nếu đã có request mới hơn.
        if (requestVersion !== seatRequestVersion) return 0

        if (!showtime || showtime.maSuatChieu !== maSuatChieu) throw new Error('Thông tin suất chiếu không hợp lệ.')
        if (!Array.isArray(seats)) throw new Error('Danh sách ghế nhận được không hợp lệ.')

        const validSeats = seats.every(seat => seat && typeof seat.maGhe === 'string' && typeof seat.soGhe === 'string' && ['TRONG', 'DA_DAT'].includes(seat.trangThai) && Number.isFinite(Number(seat.giaVeDuKien)))

        if (!validSeats) throw new Error('Dữ liệu ghế từ máy chủ không đúng cấu trúc.')

        renderShowtimeInfo(showtime)
        seatData = seats

        if (preserveSelection && selectionVersionAtStart === selectionVersion) {
            const availableSeatIds = new Set(seats.filter(seat => seat.trangThai === 'TRONG').map(seat => seat.maGhe))
            selectedSeatIds = new Set(previousSelection.filter(maGhe => availableSeatIds.has(maGhe)))
        } else {
            selectedSeatIds.clear()
        }

        seatDataFresh = true
        renderSeats()
        return previousSelection.length - selectedSeatIds.size

    } catch (error) {
        // Lỗi của request cũ không được ghi đè trạng thái của request mới.
        if (requestVersion !== seatRequestVersion) return 0

        seatDataFresh = false
        renderSeats()
        throw error

    } finally {
        if (requestVersion === seatRequestVersion) {
            isLoadingSeats = false
            updateConfirmButton()
            renderSeats()
            reloadButton.disabled = isSubmitting
        }
    }
}

// 8. TẢI SƠ ĐỒ GHẾ LẦN ĐẦU
async function loadInitialData() {
    showStatus(pageStatus, 'loading', 'Đang tải thông tin suất chiếu và sơ đồ ghế...')

    try {
        await fetchSeatData(false)
        if (seatDataFresh && !isLoadingSeats) clearStatus(pageStatus)
    } catch (error) {
        showStatus(pageStatus, 'error', error.message || 'Không thể tải thông tin suất chiếu.')
    }
}

// 9. KIỂM TRA VÀ HIỂN THỊ KẾT QUẢ ĐẶT VÉ
function isValidBookingResponse(booking, requestedSeatIds, expectedAccountId) {
    if (!booking || typeof booking.maDon !== 'string' || !booking.maDon.trim() || booking.maKhachHang 
		!== expectedAccountId || booking.maSuatChieu !== maSuatChieu || typeof booking.ngayTao !== 'string' 
		|| !Number.isFinite(Date.parse(booking.ngayTao)) || booking.trangThai !== 'CHUA_THANH_TOAN' 
		|| !Array.isArray(booking.danhSachVe) || booking.tongTien == null || booking.tongTien === '' 
		|| !Number.isFinite(Number(booking.tongTien))) return false
    if (booking.danhSachVe.length !== requestedSeatIds.length) return false
    const returnedSeatIds = new Set(booking.danhSachVe.map(ticket => ticket?.maGhe))
    if (returnedSeatIds.size !== requestedSeatIds.length) return false
    return requestedSeatIds.every(maGhe => returnedSeatIds.has(maGhe)) && booking.danhSachVe.every(ticket => ticket && typeof ticket.maVe === 'string' && typeof ticket.maGhe === 'string' && ticket.trangThai === 'DA_DAT' && Number.isFinite(Number(ticket.giaVe)))
}

function showBookingResult(booking, expectedToken) {
    const activeSession = getSession()

    if (!expectedToken || !activeSession || activeSession.accessToken !== expectedToken) {
        clearBookingResult()
        return false
    }

    bookingResult.replaceChildren()
    bookingResultSessionToken = expectedToken

    const heading = document.createElement('h2')
    heading.textContent = 'Đặt vé thành công!'

    const orderId = document.createElement('p')
    orderId.textContent = `Mã đơn: ${booking.maDon}`

    const createDate = document.createElement('p')
    createDate.textContent = `Ngày tạo: ${formatDateTime(booking.ngayTao)}`

    const status = document.createElement('p')
    status.textContent = `Trạng thái đơn: ${booking.trangThai}`

    const total = document.createElement('p')
    total.textContent = `Tổng tiền chính thức: ${formatCurrency(booking.tongTien)}`

    const ticketHeading = document.createElement('h3')
    ticketHeading.textContent = 'Danh sách vé'

    const ticketList = document.createElement('ul')
    ticketList.className = 'booking-result-list'

    if (Array.isArray(booking.danhSachVe)) {
        booking.danhSachVe.forEach(ticket => {
            const item = document.createElement('li')
            item.textContent = `Mã vé: ${ticket.maVe} | Mã ghế: ${ticket.maGhe} 
			| Giá vé: ${formatCurrency(ticket.giaVe)} | Trạng thái: ${ticket.trangThai}`
            ticketList.append(item)
        })
    }

    const detailLink = document.createElement('a')
    detailLink.className = 'btn btn-primary'
    detailLink.textContent = 'Xem chi tiết đơn đặt vé'

    const query = new URLSearchParams()
    query.set('maDon', booking.maDon)
    detailLink.href = `/pages/booking-detail.html?${query.toString()}`

    bookingResult.append(heading, orderId, createDate, status, total, ticketHeading, ticketList, detailLink)

    // Kiểm tra lại phiên ngay trước khi hiển thị nội dung riêng tư.
    if (getSession()?.accessToken !== expectedToken) {
        clearBookingResult()
        return false
    }

    bookingResult.hidden = false
    bookingResult.scrollIntoView({ behavior: 'smooth', block: 'start' })
    return true
}
function showPossibleBookingMatch(booking, expectedToken) {
    if (getSession()?.accessToken !== expectedToken) {
        clearBookingResult()
        return false
    }
    bookingResult.replaceChildren()
    bookingResultSessionToken = expectedToken
    const heading = document.createElement('h2')
    heading.textContent = 'Tìm thấy một đơn có thông tin phù hợp'
    const warning = document.createElement('p')
    warning.textContent = 'Đơn này có cùng suất chiếu và danh sách ghế với yêu cầu trước đó. Tuy nhiên, chưa thể khẳng định chắc chắn đây chính là đơn được tạo bởi request vừa gửi.'
    const orderId = document.createElement('p')
    orderId.textContent = `Mã đơn cần kiểm tra: ${booking.maDon}`
    const detailLink = document.createElement('a')
    detailLink.className = 'btn btn-secondary'
    detailLink.textContent = 'Kiểm tra đơn này'
    detailLink.href = `/pages/booking-detail.html?${new URLSearchParams({ maDon: booking.maDon })}`
    bookingResult.append(heading, warning, orderId, detailLink)
    bookingResult.hidden = false
    bookingResult.scrollIntoView({ behavior: 'smooth', block: 'start' })
    return true
}

// 10. CHỤP DANH SÁCH ĐƠN TRƯỚC KHI ĐẶT VÉ
/**
 * Lấy các mã đơn hiện có trước khi đặt vé.
 *
 * Nếu mất kết nối trước khi gửi POST, phải dừng
 * để tránh gửi yêu cầu khi không thể kiểm tra kết quả.
 */
async function captureExistingBookingIds(token) {
    try {
        const history = await getMyBookings(token)
        if (!Array.isArray(history)) {
            return null
        }
        return new Set( history .map(booking => booking.maDon) .filter(Boolean))
    } catch (error) {
        // Không gửi POST nếu chưa thể kết nối backend.
        if ( error.status === 0 && error.error === 'NETWORK_ERROR') {
            throw error
        }

        if ((error.status === 401 && error.error === 'UNAUTHENTICATED') 
			|| error.status === 403|| error.error === 'FORBIDDEN' ) {
            throw error
        }
        // Các lỗi đọc dữ liệu khác vẫn cho phép tiếp tục
        // với khả năng đối chiếu lịch sử bị hạn chế.
        return null
    }
}

// 11. ĐỐI CHIẾU ĐƠN KHI REQUEST MẤT KẾT NỐI
/** Chỉ nhận diện đơn mới nếu khớp chính xác suất chiếu và toàn bộ ghế đã gửi. */
function findNewMatchingBookings(history, previousBookingIds, requestedSeatIds, requestStartedAt, requestAccountId) {
    if (!(previousBookingIds instanceof Set) || !Array.isArray(history) || requestedSeatIds.length === 0 || !Number.isFinite(requestStartedAt) || !requestAccountId) return []
    const requestedSet = new Set(requestedSeatIds)
    if (requestedSet.size !== requestedSeatIds.length) return []
    return history.filter(booking => {
        if (!booking || !booking.maDon || previousBookingIds.has(booking.maDon) 
			|| booking.maKhachHang !== requestAccountId || booking.maSuatChieu !== maSuatChieu 
			|| booking.trangThai !== 'CHUA_THANH_TOAN' || !Array.isArray(booking.danhSachVe)) 
				return false
        const createdAt = Date.parse(booking.ngayTao)
        if (!Number.isFinite(createdAt) || createdAt < requestStartedAt - 60000) return false
        if (!booking.danhSachVe.every(ticket => ticket && ticket.trangThai === 'DA_DAT')) return false
        const returnedSeatIds = new Set(booking.danhSachVe.map(ticket => ticket.maGhe))
        return returnedSeatIds.size === requestedSet.size && [...requestedSet].every(maGhe => returnedSeatIds.has(maGhe))
    })
}

/** Đối chiếu lịch sử khi không xác định được backend đã xử lý POST hay chưa; tuyệt đối không gửi lại POST. */
async function recoverUncertainBooking(requestedSeatIds, token, previousBookingIds, requestStartedAt = 
	pendingBookingCheck?.thoiDiemBatDau, requestAccountId = pendingBookingCheck?.maTaiKhoan) {
	bookingOutcomeUncertain = true
	uncertainBookingPanel.hidden = false
	updateConfirmButton()

    let history = null

    try {
        history = await getMyBookings(token)
        if (!Array.isArray(history)) history = null
	} catch (error) {
	    if (error.status === 401 && error.error === 'UNAUTHENTICATED' && getSession()?.accessToken === token) {
	        redirectToLogin('session-expired')
	        return
	    }
	}

	if (getSession()?.accessToken !== token) {
	    clearBookingResult()
	    refreshPendingBookingState(getSession())
	    showStatus(pageStatus, 'error', 'Phiên đăng nhập đã thay đổi. Hãy đăng nhập lại đúng tài khoản đã thực hiện yêu cầu trước đó để tiếp tục đối chiếu kết quả.')
	    return
	}
	const matchedBookings = findNewMatchingBookings(history, previousBookingIds, 
		requestedSeatIds, requestStartedAt, requestAccountId)
	if (matchedBookings.length === 1) {
	    if (!showPossibleBookingMatch(matchedBookings[0], token)) return
	    bookingOutcomeUncertain = true
	    uncertainBookingPanel.hidden = false
	    updateConfirmButton()
	    showStatus(pageStatus, 'error', 'Tìm thấy một đơn có thông tin phù hợp trong lịch sử, nhưng chưa thể khẳng định đó chính là request trước đó. Vui lòng kiểm tra chi tiết đơn trước khi tiếp tục.')
	    try { await fetchSeatData(true) } catch {}
	    return
	}
    let removedCount = 0
    let seatReloadFailed = false
    try {
        removedCount = await fetchSeatData(true)
    } catch {
        seatReloadFailed = true
    }
    bookingOutcomeUncertain = true
    updateConfirmButton()
    let message
	if (history === null) message = 'Không thể kiểm tra lịch sử đặt vé. Chưa xác định được request trước đó đã thành công hay chưa.'
	else if (previousBookingIds === null) message = 'Đã tải lịch sử nhưng không có dữ liệu đối chiếu trước request. Chưa thể xác nhận kết quả đặt vé.'
	else if (matchedBookings.length > 1) message = 'Có nhiều đơn mới cùng phù hợp với yêu cầu. Không thể xác định đơn nào thuộc request trước đó.'
	else message = 'Không tìm thấy đơn mới khớp với yêu cầu vừa gửi. Chưa thể kết luận thao tác đặt vé thất bại.'
    if (removedCount > 0) message += ` Đã loại bỏ ${removedCount} ghế không còn trống.`
    if (seatReloadFailed) message += ' Không thể tải lại sơ đồ ghế.'

    message += ' Vui lòng kiểm tra lịch sử đặt vé; không thực hiện gửi lại yêu cầu khi kết quả vẫn chưa xác định.'
    showStatus(pageStatus, 'error', message)
}

function ensureSentenceEnd(text) {
    const trimmed = String(text ?? '').trim()
    if (!trimmed) return ''
    return /[.!?]$/.test(trimmed) ? trimmed : `${trimmed}.`
}

function formatSeatConflictMessage(rawMessage, currentSeats) {
    const trimmed = String(rawMessage ?? '').trim()
    if (!trimmed) {
        return 'Một hoặc nhiều ghế vừa được khách hàng khác đặt.'
    }

    const prefix = 'Ghế đã được đặt:'
    if (trimmed.startsWith(prefix)) {
        const seatCode = trimmed.slice(prefix.length).trim()
        const matchedSeat = currentSeats.find(seat => seat.maGhe === seatCode)
        const displayLabel = matchedSeat?.soGhe || seatCode
        return `Ghế ${displayLabel} vừa được khách hàng khác đặt.`
    }

    let replaced = trimmed
    currentSeats.forEach(seat => {
        if (seat?.maGhe && seat?.soGhe && replaced.includes(seat.maGhe)) {
            replaced = replaced.replaceAll(seat.maGhe, seat.soGhe)
        }
    })
    return ensureSentenceEnd(replaced)
}

// 12. XỬ LÝ TRANH CHẤP GHẾ
async function handleSeatUnavailable(error) {

    const initialMessage = formatSeatConflictMessage(error?.message, seatData)

    // Hiển thị thông báo ngay khi nhận HTTP 409.
    showStatus(
        pageStatus,
        'error',
        `${initialMessage} Đang cập nhật lại sơ đồ ghế...`
    )

    // Đưa thông báo vào vùng người dùng đang quan sát.
    pageStatus.scrollIntoView({
        behavior: 'smooth',
        block: 'center'
    })

    try {

        // Giữ lại những ghế đã chọn nếu vẫn còn trống.
        const removedCount = await fetchSeatData(true)

        let message = `${initialMessage} Sơ đồ ghế đã được cập nhật.`

        if (removedCount > 0) {
            message += ` Đã bỏ chọn ${removedCount} ghế không còn trống. Vui lòng chọn ghế khác.`
        }

        showStatus(
            pageStatus,
            'error',
            message
        )

    } catch (reloadError) {

        showStatus(
            pageStatus,
            'error',
            `${initialMessage} Tuy nhiên, không thể tải lại sơ đồ ghế: ${ensureSentenceEnd(reloadError?.message || 'Lỗi kết nối')} Vui lòng tải lại sơ đồ trước khi tiếp tục.`
        )
    }
}

// 13. XỬ LÝ CÁC LỖI ĐẶT VÉ
function handleBookingError(error) {
    if (error.status === 401 && error.error === 'UNAUTHENTICATED') {
        redirectToLogin('session-expired')
        return
    }

    if (error.status === 403 || error.error === 'FORBIDDEN') {
        showStatus(pageStatus, 'error', 'Bạn không có quyền thực hiện thao tác đặt vé.')
        return
    }

    if (error.error === 'BOOKING_NOT_ALLOWED') {
        showStatus(pageStatus, 'error', error.message || 'Suất chiếu không còn đủ điều kiện đặt vé.')
        return
    }

    if (error.status === 400 || error.error === 'INVALID_PARAMETER') {
        showStatus(pageStatus, 'error', error.message || 'Thông tin đặt vé không hợp lệ.')
        return
    }

    if (error.status === 404 || error.error === 'NOT_FOUND') {
        showStatus(pageStatus, 'error', error.message || 'Không tìm thấy suất chiếu hoặc ghế.')
        return
    }

    if (error.error === 'DUPLICATE_RESOURCE') {
        showStatus(pageStatus, 'error', error.message || 'Thông tin đặt vé bị trùng.')
        return
    }

    showStatus(pageStatus, 'error', error.message || 'Đặt vé không thành công.')
}
function isKnownBookingRejection(error) {
    if ([400, 401, 403, 404].includes(error.status)) return true
    return error.status === 409 && ['SEAT_UNAVAILABLE', 'BOOKING_NOT_ALLOWED', 'DUPLICATE_RESOURCE'].includes(error.error)
}
// 14. XỬ LÝ XÁC NHẬN ĐẶT VÉ
async function handleConfirmBooking() {
    if (isSubmitting || isLoadingSeats || !seatDataFresh || bookingOutcomeUncertain) return
    const selectedIds = [...selectedSeatIds]
    if (selectedIds.length === 0) {
        showStatus(pageStatus, 'info', 'Vui lòng chọn ít nhất một ghế.')
        return
    }
    const uniqueIds = new Set(selectedIds)
    if (uniqueIds.size !== selectedIds.length) {
        showStatus(pageStatus, 'error', 'Danh sách ghế có mã bị trùng.')
        return
    }
    isSubmitting = true
    confirmButton.disabled = true
    confirmButton.textContent = 'Đang xử lý đặt vé...'
    reloadButton.disabled = true
    renderSeats()
    let accessToken = null
    let previousBookingIds = null
    let bookingRequestStarted = false
	let requestAccountId = null
    try {
        const session = await requireAuth(['KHACH_HANG'])
        if (!session) return
        accessToken = session.accessToken
		requestAccountId = session.maTaiKhoan
        try {
            previousBookingIds = await captureExistingBookingIds(accessToken)
        } catch (error) {
            handleBookingError(error)
            return
        }
        const seatIdsToBook = [...selectedSeatIds]
        if (seatIdsToBook.length === 0) return
        const availableSeatIds = new Set(seatData.filter(seat => seat.trangThai === 'TRONG').map(seat => seat.maGhe))
        const allSeatsAvailable = seatIdsToBook.every(maGhe => availableSeatIds.has(maGhe))
        if (!allSeatsAvailable) {
            showStatus(pageStatus, 'error', 'Một hoặc nhiều ghế không còn trống. Vui lòng tải lại sơ đồ.')
            await fetchSeatData(true)
            return
        }
        // Không gửi POST bằng token của phiên đã bị thay đổi.
        const tokenAtPostStart = getSession()?.accessToken
        if (!tokenAtPostStart || tokenAtPostStart !== accessToken) {
            clearBookingResult()
            showStatus(pageStatus, 'error', 'Phiên đăng nhập đã thay đổi. Vui lòng xác minh lại trước khi đặt vé.')
            return
        }
		pendingBookingCheck = { maTaiKhoan: requestAccountId, maSuatChieu, danhSachMaGhe: [...seatIdsToBook], danhSachMaDonTruocDo: previousBookingIds === null ? null : [...previousBookingIds], thoiDiemBatDau: Date.now() }
		if (!savePendingBookingCheck(pendingBookingCheck)) {
		    pendingBookingCheck = null
		    showStatus(pageStatus, 'error', 'Trình duyệt không thể lưu trạng thái đối chiếu. Yêu cầu đặt vé chưa được gửi để tránh mất khả năng kiểm tra kết quả.')
		    return
		}
		bookingRequestStarted = true
		activeBookingToken = tokenAtPostStart
		activeBookingAccountId = requestAccountId
		const booking = await createBooking(maSuatChieu, seatIdsToBook, tokenAtPostStart)
        // Một response thiếu hoặc sai dữ liệu không chứng minh rằng backend chưa tạo đơn.
        if (!isValidBookingResponse(booking, seatIdsToBook, requestAccountId)) {
            const invalidResponseError = new Error('Máy chủ trả về thông tin đơn đặt vé không hợp lệ.')
            invalidResponseError.code = 'BOOKING_RESPONSE_INVALID'
            throw invalidResponseError
        }

        if (getSession()?.accessToken !== tokenAtPostStart) {
            clearBookingResult()
			removePendingBookingCheck(requestAccountId)
			pendingBookingCheck = restorePendingBookingCheck()
			bookingOutcomeUncertain = Boolean(pendingBookingCheck)
			uncertainBookingPanel.hidden = !bookingOutcomeUncertain
            activeBookingToken = null
            seatDataFresh = false
            selectedSeatIds.clear()
            showStatus(pageStatus, 'info', 'Phiên đăng nhập đã thay đổi. Không hiển thị kết quả thuộc phiên cũ.')

            try {
                await fetchSeatData(false)
            } catch {
                // Không hiển thị đơn cũ; sơ đồ sẽ tiếp tục bị khóa nếu chưa tải được.
            }

            return
        }
		let verifiedSession = null
		try {
		    verifiedSession = await verifySession()
		} catch (error) {
		    removePendingBookingCheck(requestAccountId)
		    pendingBookingCheck = restorePendingBookingCheck()
		    bookingOutcomeUncertain = Boolean(pendingBookingCheck)
		    uncertainBookingPanel.hidden = !bookingOutcomeUncertain
		    clearBookingResult()
		    activeBookingToken = null
		    showStatus(pageStatus, 'error', 'Backend đã xác nhận tạo đơn nhưng không thể xác minh phiên đăng nhập để hiển thị thông tin riêng tư. Hãy đăng nhập lại và kiểm tra lịch sử đặt vé.')
		    return
		}
		if (!verifiedSession || verifiedSession.accessToken !== tokenAtPostStart || verifiedSession.maTaiKhoan !== requestAccountId || getSession()?.accessToken !== tokenAtPostStart) {
		    removePendingBookingCheck(requestAccountId)
		    pendingBookingCheck = restorePendingBookingCheck()
		    bookingOutcomeUncertain = Boolean(pendingBookingCheck)
		    uncertainBookingPanel.hidden = !bookingOutcomeUncertain
		    clearBookingResult()
		    activeBookingToken = null
		    selectedSeatIds.clear()
		    seatDataFresh = false
		    showStatus(pageStatus, 'error', 'Đơn đã được tạo nhưng phiên đăng nhập không còn hợp lệ. Không hiển thị dữ liệu của phiên cũ. Vui lòng đăng nhập lại để xem lịch sử.')
		    return
		}
		removePendingBookingCheck(requestAccountId)
		pendingBookingCheck = null
		uncertainBookingPanel.hidden = true

        activeBookingToken = null
        selectedSeatIds.clear()
        bookingOutcomeUncertain = false

        if (!showBookingResult(booking, tokenAtPostStart)) {
            clearBookingResult()
            return
        }

        showStatus(pageStatus, 'success', 'Đặt vé thành công.')

        try {
            await fetchSeatData(false)
        } catch {
            showStatus(pageStatus, 'success', 'Đặt vé thành công nhưng chưa thể tải lại sơ đồ ghế.')
        }

    } catch (error) {
        if (error.error === 'SEAT_UNAVAILABLE') {
			removePendingBookingCheck(requestAccountId)
			pendingBookingCheck = restorePendingBookingCheck()
			bookingOutcomeUncertain = Boolean(pendingBookingCheck)
			uncertainBookingPanel.hidden = !bookingOutcomeUncertain
            activeBookingToken = null
            await handleSeatUnavailable(error)
		} else if (bookingRequestStarted && ((error.status === 0 && error.error === 'NETWORK_ERROR') || error.error === 'INVALID_RESPONSE' || error.code === 'BOOKING_RESPONSE_INVALID' || (Number.isInteger(error.status) && error.status >= 500) || !isKnownBookingRejection(error))) {
			if (!accessToken) showStatus(pageStatus, 'error', 'Không thể xác định phiên đăng nhập.')
			else await recoverUncertainBooking(selectedIds, accessToken, previousBookingIds)
		} else {
			if (bookingRequestStarted) removePendingBookingCheck(requestAccountId)
			pendingBookingCheck = restorePendingBookingCheck()
			bookingOutcomeUncertain = Boolean(pendingBookingCheck)
			uncertainBookingPanel.hidden = !bookingOutcomeUncertain
            activeBookingToken = null
            handleBookingError(error)
        }
    } finally {
        activeBookingToken = null
        isSubmitting = false
        confirmButton.textContent = 'Xác nhận đặt vé'
        updateConfirmButton()
        reloadButton.disabled = isLoadingSeats
        renderSeats()
    }
}

// 15. SỰ KIỆN TẢI LẠI SƠ ĐỒ GHẾ
reloadButton.addEventListener('click', async () => {
    if (isSubmitting || isLoadingSeats) return

    reloadButton.disabled = true
    showStatus(pageStatus, 'loading', 'Đang cập nhật sơ đồ ghế...')

    try {
        const removedCount = await fetchSeatData(true)
        let message = 'Đã cập nhật tình trạng ghế.'

        if (removedCount > 0) message += ` Đã loại bỏ ${removedCount} ghế không còn trống.`

        if (bookingOutcomeUncertain) {
            message += ' Tuy nhiên, kết quả của request đặt vé trước đó vẫn chưa được xác định. Tải lại sơ đồ ghế không đồng nghĩa với việc request trước đó đã thất bại.'
        }

        showStatus(pageStatus, bookingOutcomeUncertain ? 'error' : 'success', message)
    } catch (error) {
        showStatus(pageStatus, 'error', `Không thể tải lại sơ đồ ghế: ${error.message}`)
    } finally {
        reloadButton.disabled = isSubmitting || isLoadingSeats
    }
})

// 16. SỰ KIỆN XÁC NHẬN ĐẶT VÉ
confirmButton.addEventListener('click', handleConfirmBooking)
retryUncertainBookingButton.addEventListener('click', async () => {
    const session = getSession()
    const check = restorePendingBookingCheck(session)
    if (!check) {
        refreshPendingBookingState(session)
        return
    }
    pendingBookingCheck = check
    const previousIds = Array.isArray(check.danhSachMaDonTruocDo) ? new Set(check.danhSachMaDonTruocDo) : null
    retryUncertainBookingButton.disabled = true
    try { 
		await recoverUncertainBooking(check.danhSachMaGhe, session.accessToken, previousIds, check.thoiDiemBatDau, check.maTaiKhoan) 
	} finally { 
		retryUncertainBookingButton.disabled = false 
	}
})
continueAfterUncertainButton.addEventListener('click', async () => {
    const session = getSession()
    const check = restorePendingBookingCheck(session)
    if (!check || session?.maTaiKhoan !== check.maTaiKhoan) return
    const accepted = window.confirm('Kết quả request trước đó vẫn chưa được xác định. Nếu tiếp tục đặt vé, bạn có nguy cơ tạo đơn trùng. Bạn đã tự kiểm tra lịch sử đặt vé và chấp nhận rủi ro này chưa?')
    if (!accepted) return
    removePendingBookingCheck(session.maTaiKhoan)
    pendingBookingCheck = null
    bookingOutcomeUncertain = false
    uncertainBookingPanel.hidden = true
    selectedSeatIds.clear()
    seatDataFresh = false
    renderSeats()
    showStatus(pageStatus, 'info', 'Bạn đã chủ động tiếp tục sau khi xác nhận rủi ro tạo đơn trùng. Hệ thống đang tải lại sơ đồ ghế.')
    try { await fetchSeatData(false) } catch (error) { showStatus(pageStatus, 'error', `Không thể tải lại sơ đồ ghế: ${error.message}`) }
})

// 17. KHỞI TẠO TRANG
if (!maSuatChieu) {
    showStatus(pageStatus, 'error', 'Thiếu mã suất chiếu trong đường dẫn.')
    confirmButton.disabled = true
    reloadButton.disabled = true
	} else {
	    refreshPendingBookingState()
	    loadInitialData().finally(() => {
	        if (bookingOutcomeUncertain) showStatus(pageStatus, 'error', 'Bạn còn một yêu cầu đặt vé chưa xác định kết quả. Hãy kiểm tra lịch sử đặt vé trước khi thực hiện thao tác mới.')
	    })
	}
