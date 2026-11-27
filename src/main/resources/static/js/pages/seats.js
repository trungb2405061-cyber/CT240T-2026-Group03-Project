import { initLayout } from '../components/layout.js'
import {
    showStatus,
    clearStatus
} from '../components/statusMessage.js'
import {
    requireAuth,
    redirectToLogin
} from '../auth/authGuard.js'
import {
    getShowtimeDetail,
    getShowtimeSeats
} from '../api/showtimeApi.js'
import {
    createBooking,
    getMyBookings
} from '../api/bookingApi.js'
import {
    formatDateTime,
    formatCurrency
} from '../components/showtimeCard.js'
import {
    renderSeatGrid
} from '../components/seatGrid.js'
// ========================================
// 1. KHỞI TẠO TRANG
// ========================================

initLayout()
const pageStatus =document.getElementById('page-status')
const seatGridContainer =document.getElementById('seat-grid-container')
const selectedSeatList = document.getElementById('selected-seat-list')
const estimatedTotal =document.getElementById('estimated-total')
const confirmButton =document.getElementById('confirm-booking')
const reloadButton =document.getElementById('reload-seats')
const bookingResult = document.getElementById('booking-result')
// Lấy mã suất chiếu từ URL.
const params =new URLSearchParams(window.location.search)
const maSuatChieu =params.get('maSuatChieu')

// Danh sách ghế thực tế từ backend.
let seatData = []

// Các mã ghế đang được khách hàng chọn.
let selectedSeatIds = new Set()

// Ngăn gửi nhiều request đặt vé cùng lúc.
let isSubmitting = false

// Đánh dấu request trước chưa xác định được kết quả.
// Phải kiểm tra lại trước khi cho phép đặt tiếp.
let bookingOutcomeUncertain = false


// ========================================
// 2. HIỂN THỊ THÔNG TIN SUẤT CHIẾU
// ========================================

function renderShowtimeInfo(showtime) {
    document.getElementById('seat-movie-name').textContent =showtime.tenPhim || 'Chưa cập nhật'
    document.getElementById('seat-showtime-id') .textContent =showtime.maSuatChieu || ''
    document.getElementById('seat-room-name').textContent = showtime.tenPhongChieu || 'Chưa cập nhật'
    document.getElementById('seat-showtime-time') .textContent = formatDateTime(showtime.thoiGianBatDau)
}
// ========================================
// 3. CẬP NHẬT NÚT XÁC NHẬN
// ========================================
function updateConfirmButton() {
    confirmButton.disabled =
        selectedSeatIds.size === 0 ||
        isSubmitting ||
        bookingOutcomeUncertain
}


// ========================================
// 4. HIỂN THỊ DANH SÁCH GHẾ VÀ TỔNG TIỀN
// ========================================
function renderSelectionSummary() {
    selectedSeatList.replaceChildren()
    const selectedSeats = seatData.filter(
        seat => selectedSeatIds.has(seat.maGhe)
    )
    // Trường hợp chưa chọn ghế.
    if (selectedSeats.length === 0) {
        const emptyMessage =document.createElement('p')
        emptyMessage.className = 'muted-text'
        emptyMessage.textContent ='Bạn chưa chọn ghế nào.'
        selectedSeatList.append(emptyMessage)
    } else {
        // Hiển thị từng ghế đang chọn.
        selectedSeats.forEach(seat => {
            const item =document.createElement('span')
            item.className = 'selected-seat-item'
            item.textContent = `${seat.soGhe} - ${seat.loaiGhe} - ` + formatCurrency(seat.giaVeDuKien)
            selectedSeatList.append(item)
        })
    }
    // Tính tổng tiền dự kiến từ giá backend cung cấp.
    const total = selectedSeats.reduce(
        (sum, seat) => {
            return sum + Number(seat.giaVeDuKien)
        },0
    )
    estimatedTotal.textContent =formatCurrency(total)
    updateConfirmButton()
}

// ========================================
// 5. HIỂN THỊ SƠ ĐỒ GHẾ
// ========================================
function renderSeats() {
    renderSeatGrid(
        seatGridContainer,
        seatData,
        selectedSeatIds,
        handleSeatToggle
    )
    renderSelectionSummary()
    // Không cho thay đổi ghế trong khi đang đặt vé.
    if (isSubmitting) {
        seatGridContainer .querySelectorAll('button').forEach(button => {button.disabled = true})
    }
}

// ========================================
// 6. XỬ LÝ CHỌN VÀ BỎ CHỌN GHẾ
// ========================================
function handleSeatToggle(seat) {
    if (isSubmitting || bookingOutcomeUncertain) {
        return
    }
    // Chỉ cho phép chọn ghế còn trống.
    if (seat.trangThai !== 'TRONG') {
        return
    }
    if (selectedSeatIds.has(seat.maGhe)) {
        selectedSeatIds.delete(seat.maGhe)

    } else {
        selectedSeatIds.add(seat.maGhe)
    }
    clearStatus(pageStatus)
    renderSeats()
}
// ========================================
// 7. TẢI LẠI THÔNG TIN SUẤT CHIẾU VÀ GHẾ
// ========================================
/**
 * Tải lại dữ liệu thực tế từ backend.
 *
 * @param {boolean} preserveSelection
 *        Giữ lại những ghế vẫn còn trống.
 *
 * @returns {Promise<number>}
 *        Số ghế bị loại khỏi danh sách đang chọn.
 */
async function fetchSeatData(
    preserveSelection = false
) {
    // Lưu danh sách ghế đang chọn trước khi tải.
    const previousSelection = [...selectedSeatIds]
    // Gọi API đồng thời.
    const [showtime, seats] = await Promise.all([
        getShowtimeDetail(maSuatChieu),
        getShowtimeSeats(maSuatChieu)
    ])
    if (
        !showtime ||
        showtime.maSuatChieu !== maSuatChieu
    ) {
        throw new Error('Thông tin suất chiếu không hợp lệ.')
    }
    if (!Array.isArray(seats)) {
        throw new Error('Danh sách ghế nhận được không hợp lệ.' )
    }
    // Kiểm tra dữ liệu ghế trước khi hiển thị.
    const validSeats = seats.every(seat => {
        return (
            seat &&
            typeof seat.maGhe === 'string' &&
            typeof seat.soGhe === 'string' &&
            ['TRONG', 'DA_DAT'].includes(seat.trangThai) &&
            Number.isFinite(Number(seat.giaVeDuKien))
        )
    })

    if (!validSeats) {
        throw new Error('Dữ liệu ghế từ máy chủ không đúng cấu trúc.' )
    }
    // Cập nhật thông tin suất chiếu.
    renderShowtimeInfo(showtime)
    // Cập nhật danh sách ghế.
    seatData = seats
    if (preserveSelection) {
        // Chỉ giữ những ghế còn trống.
        const availableSeatIds = new Set(
            seats .filter(seat => seat.trangThai === 'TRONG').map(seat => seat.maGhe) )
        selectedSeatIds = new Set(
            previousSelection.filter( maGhe => availableSeatIds.has(maGhe) )
        )
    } else {
        selectedSeatIds.clear()
    }
    renderSeats()
    // Trả về số ghế không còn trong danh sách chọn.
    return (previousSelection.length - selectedSeatIds.size)
}
// ========================================
// 8. TẢI SƠ ĐỒ GHẾ LẦN ĐẦU
// ========================================
async function loadInitialData() {
    showStatus(pageStatus,'loading','Đang tải thông tin suất chiếu và sơ đồ ghế...' )
    try {
        await fetchSeatData(false)
        clearStatus(pageStatus)

    } catch (error) {
        showStatus(pageStatus,'error',error.message || 'Không thể tải thông tin suất chiếu.')
    }
}
// ========================================
// 9. HIỂN THỊ KẾT QUẢ ĐẶT VÉ
// ========================================
function showBookingResult(booking) {
    bookingResult.replaceChildren()
    const heading = document.createElement('h2')
    heading.textContent ='Đặt vé thành công!'
    const orderId =document.createElement('p')
    orderId.textContent =`Mã đơn: ${booking.maDon}`
    const createDate =document.createElement('p')
    createDate.textContent = `Ngày tạo: ${formatDateTime(booking.ngayTao)}`
    const status = document.createElement('p')
    status.textContent = `Trạng thái đơn: ${booking.trangThai}`
    const total = document.createElement('p')
    total.textContent =`Tổng tiền chính thức: ${formatCurrency(booking.tongTien)}`
    const ticketHeading =document.createElement('h3')
    ticketHeading.textContent = 'Danh sách vé'
    const ticketList =document.createElement('ul')
    ticketList.className ='booking-result-list'
    if (Array.isArray(booking.danhSachVe)) {
        booking.danhSachVe.forEach(ticket => {
            const item = document.createElement('li')
            item.textContent =
                `Mã vé: ${ticket.maVe} | ` +
                `Mã ghế: ${ticket.maGhe} | ` +
                `Giá vé: ${formatCurrency(ticket.giaVe)} | ` +
                `Trạng thái: ${ticket.trangThai}`
            ticketList.append(item)
        })
    }
    // Liên kết đến trang chi tiết đơn của Thành viên 3.
    const detailLink =document.createElement('a')
    detailLink.className = 'btn btn-primary'
    detailLink.textContent ='Xem chi tiết đơn đặt vé'
	const query = new URLSearchParams()
	query.set('maDon', booking.maDon)
	detailLink.href =`/pages/booking-detail.html?${query.toString()}`
	bookingResult.append(
	    heading,
	    orderId,
	    createDate,
	    status,
	    total,
	    ticketHeading,
	    ticketList,
	    detailLink
	)
    bookingResult.hidden = false
    bookingResult.scrollIntoView({
        behavior: 'smooth',
        block: 'start'
    })
}
// ========================================
// 10. CHỤP DANH SÁCH ĐƠN TRƯỚC KHI ĐẶT VÉ
// ========================================

/**
 * Lấy danh sách mã đơn hiện có trước khi gửi POST.
 *
 * Dữ liệu này được dùng để đối chiếu khi request bị mất kết nối.
 *
 * Nếu không lấy được lịch sử vì lỗi mạng, vẫn cho phép
 * tiếp tục thao tác đặt vé.
 *
 * @param {string} token Bearer Token
 * @returns {Promise<Set<string> | null>}
 */
async function captureExistingBookingIds(token) {
    try {
        const history = await getMyBookings(token)
        if (!Array.isArray(history)) {
            return null
        }
        return new Set( history.map(booking => booking.maDon).filter(Boolean))
    } catch (error) {

        // Phiên không hợp lệ: không tiếp tục thao tác đặt vé.
        if (
            error.status === 401 &&
            error.error === 'UNAUTHENTICATED'
        ) {

            throw error
        }

        if (
            error.status === 403 ||
            error.error === 'FORBIDDEN'
        ) {

            throw error
        }

        // Các lỗi khác không làm thay đổi nghiệp vụ đặt vé.
        return null
    }
}


// ========================================
// 11. ĐỐI CHIẾU ĐƠN KHI REQUEST MẤT KẾT NỐI
// ========================================

/**
 * Kiểm tra xem có đơn mới nào khớp với request vừa gửi không.
 *
 * Chỉ xác nhận đơn nếu:
 * - Có thể lấy lịch sử trước khi POST.
 * - Mã đơn chưa xuất hiện trong lịch sử trước đó.
 * - Suất chiếu trùng khớp.
 * - Danh sách ghế trùng khớp hoàn toàn.
 * - Trạng thái đơn phù hợp.
 */
function findNewMatchingBooking(
    history,
    previousBookingIds,
    requestedSeatIds
) {

    if (
        !(previousBookingIds instanceof Set) ||
        !Array.isArray(history)
    ) {

        return null
    }

    const requestedSet =
        new Set(requestedSeatIds)

    const matches = history.filter(booking => {

        if (
            !booking.maDon ||
            previousBookingIds.has(booking.maDon) ||
            booking.maSuatChieu !== maSuatChieu ||
            booking.trangThai !== 'CHUA_THANH_TOAN' ||
            !Array.isArray(booking.danhSachVe)
        ) {

            return false
        }

        const returnedSeatIds = new Set(

            booking.danhSachVe.map(
                ticket => ticket.maGhe
            )
        )

        return (

            returnedSeatIds.size === requestedSet.size &&

            [...requestedSet].every(
                maGhe => returnedSeatIds.has(maGhe)
            )
        )
    })

    // Chỉ chấp nhận khi tìm được đúng một đơn mới phù hợp.
    return matches.length === 1
        ? matches[0]
        : null
}


/**
 * Xử lý khi không xác định được kết quả POST.
 *
 * Không tự động gửi lại request.
 */
async function recoverUncertainBooking(
    requestedSeatIds,
    token,
    previousBookingIds
) {

    let history = null

    // 1. Kiểm tra lịch sử đặt vé hiện tại.
    try {

        history =
            await getMyBookings(token)

        if (!Array.isArray(history)) {
            history = null
        }

    } catch (error) {

        if (
            error.status === 401 &&
            error.error === 'UNAUTHENTICATED'
        ) {

            redirectToLogin('session-expired')

            return
        }
    }

    // 2. Tìm đơn mới khớp với request vừa gửi.
    const matchedBooking = findNewMatchingBooking(
        history,
        previousBookingIds,
        requestedSeatIds
    )

    // 3. Nếu tìm thấy đúng một đơn mới.
    if (matchedBooking) {

        selectedSeatIds.clear()

        bookingOutcomeUncertain = false

        showBookingResult(matchedBooking)

        showStatus(
            pageStatus,
            'success',
            'Đã xác nhận đơn đặt vé trong lịch sử.'
        )

        // Tải lại sơ đồ ghế sau khi xác nhận.
        try {

            await fetchSeatData(false)

        } catch {
            // Không làm mất kết quả đặt vé đã xác nhận.
        }

        return
    }

    // 4. Không thể xác nhận đơn: tải lại trạng thái ghế.
    let removedCount = 0

    try {

        removedCount =
            await fetchSeatData(true)

    } catch {
        // Giữ lại thông tin ghế hiện tại nếu API không phản hồi.
    }

    // 5. Đánh dấu chưa xác định được kết quả.
    // Không cho gửi POST tiếp ngay lập tức.
    bookingOutcomeUncertain = true

    updateConfirmButton()

    let message

    if (history === null) {

        message =
            'Không thể kiểm tra lịch sử đặt vé. ' +
            'Chưa xác định được request trước đó đã thành công hay chưa.'

    } else if (previousBookingIds === null) {

        message =
            'Đã tải lịch sử nhưng không có dữ liệu đối chiếu trước request. ' +
            'Chưa thể xác nhận kết quả đặt vé.'

    } else {

        message =
            'Không tìm thấy đơn mới khớp với yêu cầu vừa gửi. ' +
            'Chưa thể kết luận thao tác đặt vé thất bại.'
    }

    if (removedCount > 0) {

        message +=
            ` Đã loại bỏ ${removedCount} ghế không còn trống.`
    }

    message +=
        ' Vui lòng kiểm tra lại lịch sử và tải lại sơ đồ ghế ' +
        'trước khi thực hiện thao tác tiếp theo.'

    showStatus(
        pageStatus,
        'error',
        message
    )
}


// ========================================
// 12. XỬ LÝ TRANH CHẤP GHẾ
// ========================================

/**
 * Xử lý khi một hoặc nhiều ghế vừa được người khác đặt.
 */
async function handleSeatUnavailable(error) {

    let removedCount = 0

    try {

        // Tải lại dữ liệu và giữ các ghế vẫn còn trống.
        removedCount =
            await fetchSeatData(true)

    } catch (reloadError) {

        showStatus(
            pageStatus,
            'error',
            'Ghế đã bị thay đổi nhưng không thể tải lại sơ đồ: ' +
            reloadError.message
        )

        return
    }

    let message =
        error.message ||
        'Một hoặc nhiều ghế vừa được khách hàng khác đặt.'

    message +=
        ' Sơ đồ ghế đã được cập nhật.'

    if (removedCount > 0) {

        message +=
            ` Đã loại bỏ ${removedCount} ghế không còn trống.`
    }

    showStatus(
        pageStatus,
        'error',
        message
    )
}


// ========================================
// 13. XỬ LÝ CÁC LỖI ĐẶT VÉ
// ========================================

function handleBookingError(error) {

    // Token bị backend từ chối.
    if (
        error.status === 401 &&
        error.error === 'UNAUTHENTICATED'
    ) {

        redirectToLogin('session-expired')

        return
    }

    // Không đủ quyền.
    if (
        error.status === 403 ||
        error.error === 'FORBIDDEN'
    ) {

        showStatus(
            pageStatus,
            'error',
            'Bạn không có quyền thực hiện thao tác đặt vé.'
        )

        return
    }

    // Suất chiếu không còn đủ điều kiện đặt vé.
    if (
        error.error === 'BOOKING_NOT_ALLOWED'
    ) {

        showStatus(
            pageStatus,
            'error',
            error.message ||
            'Suất chiếu không còn đủ điều kiện đặt vé.'
        )

        return
    }

    // Dữ liệu đầu vào không hợp lệ.
    if (
        error.status === 400 ||
        error.error === 'INVALID_PARAMETER'
    ) {

        showStatus(
            pageStatus,
            'error',
            error.message ||
            'Thông tin đặt vé không hợp lệ.'
        )

        return
    }

    // Không tìm thấy dữ liệu.
    if (
        error.status === 404 ||
        error.error === 'NOT_FOUND'
    ) {

        showStatus(
            pageStatus,
            'error',
            error.message ||
            'Không tìm thấy suất chiếu hoặc ghế.'
        )

        return
    }

    // Lỗi dữ liệu trùng.
    if (
        error.error === 'DUPLICATE_RESOURCE'
    ) {

        showStatus(
            pageStatus,
            'error',
            error.message ||
            'Thông tin đặt vé bị trùng.'
        )

        return
    }

    // Lỗi hệ thống hoặc lỗi khác.
    showStatus(
        pageStatus,
        'error',
        error.message ||
        'Đặt vé không thành công.'
    )
}


// ========================================
// 14. XỬ LÝ XÁC NHẬN ĐẶT VÉ
// ========================================

async function handleConfirmBooking() {

    // 1. Lấy danh sách ghế đang chọn.
    const selectedIds = [...selectedSeatIds]

    if (selectedIds.length === 0) {

        showStatus(
            pageStatus,
            'info',
            'Vui lòng chọn ít nhất một ghế.'
        )

        return
    }

    // 2. Kiểm tra mã ghế trùng lặp.
    const uniqueIds = new Set(selectedIds)

    if (uniqueIds.size !== selectedIds.length) {

        showStatus(
            pageStatus,
            'error',
            'Danh sách ghế có mã bị trùng.'
        )

        return
    }

    // 3. Không cho gửi đồng thời hoặc gửi lại khi chưa rõ kết quả.
    if (
        isSubmitting ||
        bookingOutcomeUncertain
    ) {

        return
    }

    // 4. Đánh dấu đang gửi request.
    isSubmitting = true

    confirmButton.disabled = true
    reloadButton.disabled = true

    renderSeats()

    // Khai báo ngoài try để có thể sử dụng trong catch.
    let accessToken = null

    // Lưu danh sách mã đơn có trước request.
    let previousBookingIds = null

    try {

        // 5. Xác thực và kiểm tra quyền khách hàng.
        const session =
            await requireAuth(['KHACH_HANG'])

        if (!session) {
            return
        }

        accessToken = session.accessToken

        // 6. Chụp lịch sử trước khi POST để có thể
        // phân biệt đơn mới và đơn cũ nếu mất kết nối.
        try {

            previousBookingIds =
                await captureExistingBookingIds(accessToken)

        } catch (error) {

            handleBookingError(error)

            return
        }

        // 7. Kiểm tra lại danh sách ghế hiện đang chọn.
        const seatIdsToBook =
            [...selectedSeatIds]

        if (seatIdsToBook.length === 0) {
            return
        }

        // 8. Kiểm tra những ghế này vẫn còn trống theo dữ liệu mới nhất.
        const availableSeatIds = new Set(

            seatData
                .filter(seat => seat.trangThai === 'TRONG')
                .map(seat => seat.maGhe)
        )

        const allSeatsAvailable =
            seatIdsToBook.every(
                maGhe => availableSeatIds.has(maGhe)
            )

        if (!allSeatsAvailable) {

            showStatus(
                pageStatus,
                'error',
                'Một hoặc nhiều ghế không còn trống. Vui lòng tải lại sơ đồ.'
            )

            await fetchSeatData(true)

            return
        }

        // 9. Gửi POST Request đến backend.
        // Chỉ gửi maSuatChieu và danhSachMaGhe.
        const booking = await createBooking(
            maSuatChieu,
            seatIdsToBook,
            accessToken
        )

        // 10. Kiểm tra BookingResponse.
        if (
            !booking ||
            !booking.maDon ||
            !Array.isArray(booking.danhSachVe)
        ) {

            const invalidResponseError =
                new Error(
                    'Máy chủ trả về thông tin đơn đặt vé không hợp lệ.'
                )

            invalidResponseError.code =
                'BOOKING_RESPONSE_INVALID'

            throw invalidResponseError
        }

        // 11. Backend đã xác nhận tạo đơn thành công.
        selectedSeatIds.clear()

        bookingOutcomeUncertain = false

        showBookingResult(booking)

        showStatus(
            pageStatus,
            'success',
            'Đặt vé thành công.'
        )

        // 12. Tải lại ghế sau khi backend đã đặt vé.
        try {

            await fetchSeatData(false)

        } catch {

            showStatus(
                pageStatus,
                'success',
                'Đặt vé thành công nhưng chưa thể tải lại sơ đồ ghế.'
            )
        }

    } catch (error) {

        // 13. Ghế vừa bị khách hàng khác đặt.
        if (
            error.error === 'SEAT_UNAVAILABLE'
        ) {

            await handleSeatUnavailable(error)

        // 14. Mất kết nối hoặc phản hồi JSON không hợp lệ.
        // Không tự động gửi lại POST.
        } else if (
            (
                error.status === 0 &&
                error.error === 'NETWORK_ERROR'
            ) ||
            error.code === 'BOOKING_RESPONSE_INVALID'
        ) {

            if (!accessToken) {

                showStatus(
                    pageStatus,
                    'error',
                    'Không thể xác định phiên đăng nhập.'
                )

            } else {

                await recoverUncertainBooking(
                    selectedIds,
                    accessToken,
                    previousBookingIds
                )
            }

        } else {

            // 15. Các lỗi nghiệp vụ và lỗi HTTP còn lại.
            handleBookingError(error)
        }

    } finally {

        // 16. Khôi phục trạng thái nút bấm.
        isSubmitting = false

        confirmButton.disabled =
            selectedSeatIds.size === 0 ||
            bookingOutcomeUncertain

        reloadButton.disabled = false

        renderSeats()
    }
}


// ========================================
// 15. SỰ KIỆN TẢI LẠI SƠ ĐỒ GHẾ
// ========================================

reloadButton.addEventListener(
    'click',
    async () => {

        if (isSubmitting) {
            return
        }

        reloadButton.disabled = true

        showStatus(
            pageStatus,
            'loading',
            'Đang cập nhật sơ đồ ghế...'
        )

        try {

            // Tải lại ghế và giữ những ghế vẫn còn trống.
            const removedCount =
                await fetchSeatData(true)

            // Chỉ sau khi tải dữ liệu thành công,
            // mới cho phép người dùng tiếp tục thao tác.
            bookingOutcomeUncertain = false

            updateConfirmButton()

            let message =
                'Đã cập nhật tình trạng ghế.'

            if (removedCount > 0) {

                message +=
                    ` Đã loại bỏ ${removedCount} ghế không còn trống.`
            }

            showStatus(
                pageStatus,
                'success',
                message +
                ' Hãy kiểm tra lại trước khi xác nhận đặt vé.'
            )

        } catch (error) {

            showStatus(
                pageStatus,
                'error',
                error.message ||
                'Không thể tải lại sơ đồ ghế.'
            )

        } finally {

            reloadButton.disabled = false
        }
    }
)


// ========================================
// 16. SỰ KIỆN XÁC NHẬN ĐẶT VÉ
// ========================================

confirmButton.addEventListener(
    'click',
    handleConfirmBooking
)


// ========================================
// 17. KHỞI TẠO TRANG
// ========================================

if (
    !maSuatChieu ||
    maSuatChieu.trim() === ''
) {

    showStatus(
        pageStatus,
        'error',
        'Thiếu mã suất chiếu trong đường dẫn.'
    )

    confirmButton.disabled = true
    reloadButton.disabled = true

} else {

    loadInitialData()
}
