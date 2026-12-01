
import { initLayout } from '../components/layout.js'
import { showStatus, clearStatus } from '../components/statusMessage.js'
import { getSession } from '../auth/auth.js'
import { requireAuth, redirectToLogin } from '../auth/authGuard.js'
import { getShowtimeDetail, getShowtimeSeats } from '../api/showtimeApi.js'
import { createBooking, getMyBookings } from '../api/bookingApi.js'
import { formatDateTime, formatCurrency } from '../components/showtimeCard.js'
import { renderSeatGrid } from '../components/seatGrid.js'

// 1. KHỞI TẠO TRANG
initLayout()
const pageStatus = document.getElementById('page-status')
const seatGridContainer = document.getElementById('seat-grid-container')
const selectedSeatList = document.getElementById('selected-seat-list')
const estimatedTotal = document.getElementById('estimated-total')
const confirmButton = document.getElementById('confirm-booking')
const reloadButton = document.getElementById('reload-seats')
const bookingResult = document.getElementById('booking-result')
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

/** Xóa kết quả đặt vé thuộc phiên đăng nhập trước. */
function clearBookingResult() {
    bookingResult.replaceChildren()
    bookingResult.hidden = true
    bookingResultSessionToken = null
}

// Không giữ kết quả đơn đặt vé khi người dùng đổi tài khoản hoặc đăng xuất.
window.addEventListener('auth:changed', () => {
    selectionVersion++
    const session = getSession()

    if (bookingResultSessionToken && session?.accessToken !== bookingResultSessionToken) {
        clearBookingResult()
    }

    if (activeBookingToken && session?.accessToken !== activeBookingToken) {
        selectedSeatIds.clear()
        seatDataFresh = false
        bookingOutcomeUncertain = true
        updateConfirmButton()
        renderSeats()
        showStatus(pageStatus, 'info', 'Phiên đăng nhập đã thay đổi trong khi đang đặt vé. Không sử dụng tiếp dữ liệu cũ; hãy tải lại trang sau khi xác minh phiên.')
    } else {
        selectedSeatIds.clear()
        renderSeats()
    }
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
            item.textContent = `${seat.soGhe} - ${seat.loaiGhe} - ${formatCurrency(seat.giaVeDuKien)}`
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
function isValidBookingResponse(booking, requestedSeatIds) {
    if (!booking || typeof booking.maDon !== 'string' || !booking.maDon.trim() || booking.maSuatChieu !== maSuatChieu || typeof booking.ngayTao !== 'string' || !booking.ngayTao || typeof booking.trangThai !== 'string' || !booking.trangThai || !Array.isArray(booking.danhSachVe) || !Number.isFinite(Number(booking.tongTien))) return false

    if (booking.danhSachVe.length !== requestedSeatIds.length) return false

    const returnedSeatIds = new Set(booking.danhSachVe.map(ticket => ticket?.maGhe))

    if (returnedSeatIds.size !== requestedSeatIds.length) return false

    return requestedSeatIds.every(maGhe => returnedSeatIds.has(maGhe)) && booking.danhSachVe.every(ticket => ticket && typeof ticket.maVe === 'string' && typeof ticket.maGhe === 'string' && typeof ticket.trangThai === 'string' && Number.isFinite(Number(ticket.giaVe)))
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
            item.textContent = `Mã vé: ${ticket.maVe} | Mã ghế: ${ticket.maGhe} | Giá vé: ${formatCurrency(ticket.giaVe)} | Trạng thái: ${ticket.trangThai}`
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

// 10. CHỤP DANH SÁCH ĐƠN TRƯỚC KHI ĐẶT VÉ
/** Lấy các mã đơn hiện có để đối chiếu nếu response POST bị mất. */
async function captureExistingBookingIds(token) {
    try {
        const history = await getMyBookings(token)
        if (!Array.isArray(history)) return null
        return new Set(history.map(booking => booking.maDon).filter(Boolean))
    } catch (error) {
        if ((error.status === 401 && error.error === 'UNAUTHENTICATED') || error.status === 403 || error.error === 'FORBIDDEN') throw error
        return null
    }
}

// 11. ĐỐI CHIẾU ĐƠN KHI REQUEST MẤT KẾT NỐI
/** Chỉ nhận diện đơn mới nếu khớp chính xác suất chiếu và toàn bộ ghế đã gửi. */
function findNewMatchingBooking(history, previousBookingIds, requestedSeatIds) {
    if (!(previousBookingIds instanceof Set) || !Array.isArray(history) || requestedSeatIds.length === 0) return null

    const requestedSet = new Set(requestedSeatIds)
    if (requestedSet.size !== requestedSeatIds.length) return null

    const matches = history.filter(booking => {
        if (!booking.maDon || previousBookingIds.has(booking.maDon) || booking.maSuatChieu !== maSuatChieu || booking.trangThai !== 'CHUA_THANH_TOAN' || !Array.isArray(booking.danhSachVe)) return false

        const returnedSeatIds = new Set(booking.danhSachVe.map(ticket => ticket.maGhe))
        return returnedSeatIds.size === requestedSet.size && [...requestedSet].every(maGhe => returnedSeatIds.has(maGhe))
    })

    return matches.length === 1 ? matches[0] : null
}

/** Đối chiếu lịch sử khi không xác định được backend đã xử lý POST hay chưa; tuyệt đối không gửi lại POST. */
async function recoverUncertainBooking(requestedSeatIds, token, previousBookingIds) {
    bookingOutcomeUncertain = true
    updateConfirmButton()

    let history = null

    try {
        history = await getMyBookings(token)
        if (!Array.isArray(history)) history = null
    } catch (error) {
        if (error.status === 401 && error.error === 'UNAUTHENTICATED') {
            redirectToLogin('session-expired')
            return
        }
    }

    if (getSession()?.accessToken !== token) {
        clearBookingResult()
        showStatus(pageStatus, 'error', 'Phiên đăng nhập đã thay đổi trong khi đặt vé nên không thể xác minh kết quả bằng tài khoản hiện tại. Vui lòng tải lại trang và kiểm tra trạng thái ghế trước khi tiếp tục.')
        return
    }

    const matchedBooking = findNewMatchingBooking(history, previousBookingIds, requestedSeatIds)

    if (matchedBooking) {
        if (!showBookingResult(matchedBooking, token)) return

        activeBookingToken = null
        selectedSeatIds.clear()
        bookingOutcomeUncertain = false
        showStatus(pageStatus, 'success', 'Đã xác nhận đơn đặt vé trong lịch sử.')

        try {
            await fetchSeatData(false)
        } catch {
            showStatus(pageStatus, 'success', 'Đã xác nhận đơn đặt vé nhưng chưa thể tải lại sơ đồ ghế.')
        }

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
    else message = 'Không tìm thấy đơn mới khớp với yêu cầu vừa gửi. Chưa thể kết luận thao tác đặt vé thất bại.'

    if (removedCount > 0) message += ` Đã loại bỏ ${removedCount} ghế không còn trống.`
    if (seatReloadFailed) message += ' Không thể tải lại sơ đồ ghế.'

    message += ' Vui lòng kiểm tra lịch sử đặt vé; không thực hiện gửi lại yêu cầu khi kết quả vẫn chưa xác định.'
    showStatus(pageStatus, 'error', message)
}

// 12. XỬ LÝ TRANH CHẤP GHẾ
async function handleSeatUnavailable(error) {

    const initialMessage = error.message || 'Một hoặc nhiều ghế vừa được khách hàng khác đặt.'

    // Hiển thị thông báo ngay khi nhận HTTP 409.
    showStatus(
        pageStatus,
        'error',
        `${initialMessage} Đang cập nhật lại sơ đồ ghế.`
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

        if (removedCount > 0) 
            message += ` Đã loại bỏ ${removedCount} ghế không còn trống.`

        showStatus(
            pageStatus,
            'error',
            message
        )

    } catch (reloadError) {

        showStatus(
            pageStatus,
            'error',
            `${initialMessage} Tuy nhiên, không thể tải lại sơ đồ ghế: ${reloadError.message}. Vui lòng tải lại sơ đồ trước khi tiếp tục.`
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

    try {
        const session = await requireAuth(['KHACH_HANG'])
        if (!session) return

        accessToken = session.accessToken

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

        bookingRequestStarted = true
        activeBookingToken = tokenAtPostStart

        const booking = await createBooking(maSuatChieu, seatIdsToBook, tokenAtPostStart)

        // Một response thiếu hoặc sai dữ liệu không chứng minh rằng backend chưa tạo đơn.
        if (!isValidBookingResponse(booking, seatIdsToBook)) {
            const invalidResponseError = new Error('Máy chủ trả về thông tin đơn đặt vé không hợp lệ.')
            invalidResponseError.code = 'BOOKING_RESPONSE_INVALID'
            throw invalidResponseError
        }

        if (getSession()?.accessToken !== tokenAtPostStart) {
            clearBookingResult()
            activeBookingToken = null
            bookingOutcomeUncertain = false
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
            activeBookingToken = null
            bookingOutcomeUncertain = false
            await handleSeatUnavailable(error)
        } else if (bookingRequestStarted && ((error.status === 0 && error.error === 'NETWORK_ERROR') || error.error === 'INVALID_RESPONSE' || error.code === 'BOOKING_RESPONSE_INVALID' || (Number.isInteger(error.status) && error.status >= 500))) {
            if (!accessToken) showStatus(pageStatus, 'error', 'Không thể xác định phiên đăng nhập.')
            else await recoverUncertainBooking(selectedIds, accessToken, previousBookingIds)
        } else {
            activeBookingToken = null
            bookingOutcomeUncertain = false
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

// 17. KHỞI TẠO TRANG
if (!maSuatChieu) {
    showStatus(pageStatus, 'error', 'Thiếu mã suất chiếu trong đường dẫn.')
    confirmButton.disabled = true
    reloadButton.disabled = true
} else {
    loadInitialData()
}
