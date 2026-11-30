
import { initAdminLayout } from '../../components/adminLayout.js'
import { showStatus, clearStatus } from '../../components/statusMessage.js'
import { getSession } from '../../auth/auth.js'
import { getMovies } from '../../api/movieApi.js'
import { getRooms } from '../../api/adminRoomApi.js'
import {
    getShowtimes,
    createShowtime,
    updateShowtimeTime,
    updateShowtimePrice,
    updateShowtimeRoom,
    updateShowtimeStatus,
    cancelShowtime,
} from '../../api/adminShowtimeApi.js'

const pageStatus = document.getElementById('page-status')
const adminContent = document.getElementById('admin-content')
const showtimeForm = document.getElementById('showtime-form')
const showtimesTableBody = document.getElementById('showtimes-table-body')
const movieSelect = document.getElementById('movie-select')
const roomSelect = document.getElementById('room-select')
const reloadButton = document.getElementById('reload-showtimes')

let accessToken = null
let activeRooms = []
let isMutating = false
let isLoadingShowtimes = false
let showtimeLoadVersion = 0

/** Lấy token hiện tại và bảo đảm phiên chưa bị thay đổi. */
function getCurrentAccessToken() {
    const session = getSession()

    if (!session || session.accessToken !== accessToken) {
        const message = 'Phiên quản lý đã thay đổi hoặc hết hạn. ' +
            'Vui lòng tải lại trang và đăng nhập lại.'
        throw new Error(message)
    }
    return session.accessToken
}

/** Tạo một option cho phần tử select. */
function createOption(value, text) {
    const option = document.createElement('option')
    option.value = value
    option.textContent = text
    return option
}

/** Tạo nút và gắn sự kiện xử lý. */
function createButton(text, className, onClick) {
    const button = document.createElement('button')
    button.type = 'button'
    button.className = className
    button.textContent = text
    button.addEventListener('click', onClick)
    return button
}

/** Định dạng ngày giờ nhận từ API để hiển thị. */
function formatDateTime(value) {
    return value ? String(value).replace('T', ' ') : '—'
}

/** Định dạng giá vé; không hiển thị NaN nếu dữ liệu không hợp lệ. */
function formatMoney(value) {
    const amount = Number(value)
    return Number.isFinite(amount)
        ? `${amount.toLocaleString('vi-VN')} đ`
        : '—'
}

/** Kiểm tra định dạng, thời gian tương lai và thứ tự hai mốc thời gian. */
function validateDateTimeRange(start, end) {
    const pattern = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2})?$/

    if (!pattern.test(start) || !pattern.test(end)) {
        throw new Error(
            'Thời gian phải có định dạng YYYY-MM-DDTHH:mm hoặc YYYY-MM-DDTHH:mm:ss.'
        )
    }

    const startDate = new Date(start)
    const endDate = new Date(end)

    if (Number.isNaN(startDate.getTime()) || Number.isNaN(endDate.getTime())) {
        throw new Error('Định dạng thời gian không hợp lệ.')
    }

    if (startDate.getTime() <= Date.now()) {
        throw new Error('Thời gian bắt đầu phải ở tương lai.')
    }

    if (endDate.getTime() <= startDate.getTime()) {
        throw new Error('Thời gian kết thúc phải sau thời gian bắt đầu.')
    }
}

/** Tạo nhãn trạng thái suất chiếu. */
function createStatusBadge(status) {
    const badge = document.createElement('span')
    badge.className = 'admin-badge'

    switch (status) {
        case 'SAP_CHIEU':
            badge.classList.add('admin-badge-info')
            badge.textContent = 'Sắp chiếu'
            break

        case 'DANG_CHIEU':
            badge.classList.add('admin-badge-active')
            badge.textContent = 'Đang chiếu'
            break

        case 'DA_KET_THUC':
            badge.classList.add('admin-badge-warning')
            badge.textContent = 'Đã kết thúc'
            break

        case 'DA_HUY':
            badge.classList.add('admin-badge-inactive')
            badge.textContent = 'Đã hủy'
            break

        default:
            badge.textContent = status || 'Không xác định'
    }

    return badge
}

/** Nạp các phòng đang hoạt động vào select tạo suất chiếu. */
function renderRoomOptions(rooms) {
    if (!Array.isArray(rooms)) {
        throw new Error('Danh sách phòng chiếu từ máy chủ không hợp lệ.')
    }

    roomSelect.replaceChildren(createOption('', '-- Chọn phòng chiếu --'))
    activeRooms = rooms.filter(room => room && room.trangThai === 'HOAT_DONG')

    activeRooms.forEach(room => {
        roomSelect.append(
            createOption(room.maPhongChieu, `${room.maPhongChieu} - ${room.tenPhongChieu}`)
        )
    })
}

/** Tải danh sách phim đang kinh doanh và phòng đang hoạt động. */
async function loadFormOptions() {
    const token = getCurrentAccessToken()
    const [movies, rooms] = await Promise.all([
        getMovies(),
        getRooms(token),
    ])

    if (getSession()?.accessToken !== token) {
        throw new Error('Phiên quản lý đã thay đổi trong khi tải dữ liệu.')
    }

    if (!Array.isArray(movies)) {
        throw new Error('Danh sách phim từ máy chủ không hợp lệ.')
    }

    movieSelect.replaceChildren(createOption('', '-- Chọn phim --'))

    movies.forEach(movie => {
        if (movie?.maPhim && movie?.tenPhim) {
            movieSelect.append(
                createOption(movie.maPhim, `${movie.maPhim} - ${movie.tenPhim}`)
            )
        }
    })

    renderRoomOptions(rooms)
}

/** Tạo một dòng trong bảng danh sách suất chiếu. */
function createShowtimeRow(showtime) {
    const row = document.createElement('tr')

    const codeCell = document.createElement('td')
    codeCell.textContent = showtime.maSuatChieu || '—'

    const movieCell = document.createElement('td')
    movieCell.textContent = showtime.tenPhim || '—'

    const roomCell = document.createElement('td')
    roomCell.textContent =
        `${showtime.maPhongChieu || '—'} - ${showtime.tenPhongChieu || '—'}`

    const startCell = document.createElement('td')
    startCell.textContent = formatDateTime(showtime.thoiGianBatDau)

    const endCell = document.createElement('td')
    endCell.textContent = formatDateTime(showtime.thoiGianKetThuc)

    const priceCell = document.createElement('td')
    priceCell.textContent = formatMoney(showtime.giaVeCoBan)

    const statusCell = document.createElement('td')
    statusCell.append(createStatusBadge(showtime.trangThai))

    const actionCell = document.createElement('td')
    actionCell.className = 'admin-actions-cell'

    // Chỉ cho phép chỉnh sửa thông thường đối với suất SAP_CHIEU.
    if (showtime.trangThai === 'SAP_CHIEU') {

        // Cập nhật thời gian.
        const timeButton = createButton(
            'Sửa thời gian',
            'btn btn-outline btn-small',
            async () => {
                const start = window.prompt(
                    'Nhập thời gian bắt đầu mới (YYYY-MM-DDTHH:mm):',
                    showtime.thoiGianBatDau
                )

                if (start === null) return

                const end = window.prompt(
                    'Nhập thời gian kết thúc mới (YYYY-MM-DDTHH:mm):',
                    showtime.thoiGianKetThuc
                )

                if (end === null) return

                try {
                    validateDateTimeRange(start.trim(), end.trim())

                    await executeMutation(
                        timeButton,
                        'Cập nhật thời gian thành công.',
                        token => updateShowtimeTime(
                            showtime.maSuatChieu,
                            {
                                thoiGianBatDau: start.trim(),
                                thoiGianKetThuc: end.trim(),
                            },
                            token
                        )
                    )
                } catch (error) {
                    showStatus(pageStatus, 'error', error.message)
                }
            }
        )

        // Cập nhật giá vé.
        const priceButton = createButton(
            'Sửa giá',
            'btn btn-outline btn-small',
            async () => {
                const input = window.prompt(
                    'Nhập giá vé cơ bản mới:',
                    showtime.giaVeCoBan
                )

                if (input === null) return

                const price = Number(input)

                if (!Number.isFinite(price) || price <= 0) {
                    showStatus(pageStatus, 'error', 'Giá vé phải là số lớn hơn 0.')
                    return
                }

                await executeMutation(
                    priceButton,
                    'Cập nhật giá vé thành công.',
                    token => updateShowtimePrice(
                        showtime.maSuatChieu,
                        { giaVeCoBan: price },
                        token
                    )
                )
            }
        )

        // Select phòng chiếu mới.
        const roomSelectInRow = document.createElement('select')
        roomSelectInRow.className = 'form-control admin-status-select'
        roomSelectInRow.append(createOption('', '-- Chọn phòng mới --'))

        activeRooms.forEach(room => {
            roomSelectInRow.append(
                createOption(room.maPhongChieu, `${room.maPhongChieu} - ${room.tenPhongChieu}`)
            )
        })

        // Đổi phòng chiếu.
        const roomButton = createButton(
            'Đổi phòng',
            'btn btn-outline btn-small',
            async () => {
                const newRoomCode = roomSelectInRow.value

                if (!newRoomCode) {
                    showStatus(pageStatus, 'error', 'Vui lòng chọn phòng mới.')
                    return
                }

                if (newRoomCode === showtime.maPhongChieu) {
                    showStatus(pageStatus, 'info', 'Suất chiếu đang sử dụng phòng này.')
                    return
                }

                await executeMutation(
                    roomButton,
                    'Đổi phòng chiếu thành công.',
                    token => updateShowtimeRoom(
                        showtime.maSuatChieu,
                        { maPhongChieu: newRoomCode },
                        token
                    )
                )
            }
        )

        // Chuyển từ SAP_CHIEU sang DANG_CHIEU.
        const statusSelect = document.createElement('select')
        statusSelect.className = 'form-control admin-status-select'
        statusSelect.append(createOption('DANG_CHIEU', 'Đang chiếu'))

        const statusButton = createButton(
            'Cập nhật trạng thái',
            'btn btn-outline btn-small',
            async () => {
                await executeMutation(
                    statusButton,
                    'Cập nhật trạng thái thành công.',
                    token => updateShowtimeStatus(
                        showtime.maSuatChieu,
                        { trangThai: statusSelect.value },
                        token
                    )
                )
            }
        )

        // Hủy suất chiếu bằng endpoint riêng.
        const cancelButton = createButton(
            'Hủy suất chiếu',
            'btn btn-danger btn-small',
            async () => {
                if (!window.confirm(
                    `Bạn có chắc muốn hủy suất chiếu ${showtime.maSuatChieu}?`
                )) return

                await executeMutation(
                    cancelButton,
                    'Đã hủy suất chiếu.',
                    token => cancelShowtime(showtime.maSuatChieu, token)
                )
            }
        )

        actionCell.append(
            timeButton, priceButton, roomSelectInRow, roomButton,
            statusSelect, statusButton, cancelButton
        )

    } else if (showtime.trangThai === 'DANG_CHIEU') {

        // Chỉ cho phép chuyển từ DANG_CHIEU sang DA_KET_THUC.
        const statusSelect = document.createElement('select')
        statusSelect.className = 'form-control admin-status-select'
        statusSelect.append(createOption('DA_KET_THUC', 'Đã kết thúc'))

        const statusButton = createButton(
            'Cập nhật trạng thái',
            'btn btn-outline btn-small',
            async () => {
                await executeMutation(
                    statusButton,
                    'Cập nhật trạng thái thành công.',
                    token => updateShowtimeStatus(
                        showtime.maSuatChieu,
                        { trangThai: statusSelect.value },
                        token
                    )
                )
            }
        )

        actionCell.append(statusSelect, statusButton)

    } else {
        actionCell.textContent = 'Không còn thao tác cập nhật thông thường.'
    }

    row.append(
        codeCell, movieCell, roomCell, startCell,
        endCell, priceCell, statusCell, actionCell
    )

    return row
}

/** Hiển thị danh sách suất chiếu hoặc trạng thái rỗng. */
function renderShowtimes(showtimes) {
    if (!Array.isArray(showtimes)) {
        throw new Error('Danh sách suất chiếu từ máy chủ không hợp lệ.')
    }

    showtimesTableBody.replaceChildren()

    if (showtimes.length === 0) {
        showStatus(pageStatus, 'empty', 'Chưa có suất chiếu nào.')
        return
    }

    const fragment = document.createDocumentFragment()
    showtimes.forEach(showtime => fragment.append(createShowtimeRow(showtime)))
    showtimesTableBody.append(fragment)

    clearStatus(pageStatus)
}

/** Tải danh sách; bỏ qua response cũ nếu có request mới hơn. */
async function loadShowtimes({ showLoading = true, showError = true } = {}) {
    const requestVersion = ++showtimeLoadVersion

    isLoadingShowtimes = true
    reloadButton.disabled = true

    if (showLoading) {
        showStatus(pageStatus, 'loading', 'Đang tải danh sách suất chiếu...')
    }

    try {
        const token = getCurrentAccessToken()
        const showtimes = await getShowtimes(token)

        if (requestVersion !== showtimeLoadVersion ||
            getSession()?.accessToken !== token) {
            return false
        }

        renderShowtimes(showtimes)
        return true

    } catch (error) {
        if (requestVersion === showtimeLoadVersion) {
            showtimesTableBody.replaceChildren()

            if (showError) {
                showStatus(
                    pageStatus, 'error',
                    error.message || 'Không thể tải danh sách suất chiếu.'
                )
            }
        }

        return false

    } finally {
        if (requestVersion === showtimeLoadVersion) {
            isLoadingShowtimes = false
            reloadButton.disabled = isMutating
        }
    }
}

/** Thực hiện một thao tác ghi, khóa các thao tác ghi khác và tải lại bảng. */
async function executeMutation(button, successMessage, action) {
    if (isMutating) return

    isMutating = true
    button.disabled = true
    reloadButton.disabled = true

    try {
        await action(getCurrentAccessToken())

        const refreshed = await loadShowtimes({
            showLoading: false,
            showError: false,
        })

        const message = refreshed
            ? successMessage
            : `${successMessage} Tuy nhiên, chưa thể tải lại danh sách suất chiếu.`

        showStatus(pageStatus, refreshed ? 'success' : 'info', message)

    } catch (error) {
        showStatus(pageStatus, 'error', error.message || 'Không thể thực hiện thao tác.')

    } finally {
        isMutating = false
        button.disabled = false
        reloadButton.disabled = isLoadingShowtimes
    }
}

/** Xử lý gửi biểu mẫu tạo suất chiếu. */
async function handleCreateShowtime(event) {
    event.preventDefault()
    if (isMutating) return

    const maSuatChieu = document.getElementById('showtime-code').value.trim()
    const maPhim = movieSelect.value
    const maPhongChieu = roomSelect.value
    const thoiGianBatDau = document.getElementById('start-time').value
    const thoiGianKetThuc = document.getElementById('end-time').value
    const giaVeCoBan = Number(document.getElementById('base-price').value)

    if (!maSuatChieu || !maPhim || !maPhongChieu ||
        !thoiGianBatDau || !thoiGianKetThuc) {
        showStatus(pageStatus, 'error', 'Vui lòng nhập đầy đủ thông tin suất chiếu.')
        return
    }

    if (!Number.isFinite(giaVeCoBan) || giaVeCoBan <= 0) {
        showStatus(pageStatus, 'error', 'Giá vé cơ bản phải là số lớn hơn 0.')
        return
    }

    try {
        validateDateTimeRange(thoiGianBatDau, thoiGianKetThuc)
    } catch (error) {
        showStatus(pageStatus, 'error', error.message)
        return
    }

    const submitButton = showtimeForm.querySelector('button[type="submit"]')

    await executeMutation(
        submitButton,
        'Tạo suất chiếu thành công.',
        async token => {
            await createShowtime({
                maSuatChieu,
                maPhim,
                maPhongChieu,
                thoiGianBatDau,
                thoiGianKetThuc,
                giaVeCoBan,
            }, token)

            showtimeForm.reset()
        }
    )
}

/** Khởi tạo trang sau khi xác minh phiên và quyền QUAN_LY. */
async function initPage() {
    showStatus(pageStatus, 'loading', 'Đang xác minh quyền quản lý...')

    try {
        const session = await initAdminLayout()
        if (!session) return

        const activeSession = getSession()
        if (!activeSession || activeSession.accessToken !== session.accessToken) return

        accessToken = session.accessToken
        adminContent.hidden = false

        await loadFormOptions()

        showtimeForm.addEventListener('submit', handleCreateShowtime)

        reloadButton.addEventListener('click', async () => {
            if (isMutating || isLoadingShowtimes) return
            await loadShowtimes()
        })

        await loadShowtimes()

    } catch (error) {
        showStatus(
            pageStatus, 'error',
            error.message || 'Không thể khởi tạo trang quản lý suất chiếu.'
        )
    }
}

// Ẩn dữ liệu quản lý nếu token hiện tại không còn là token đã xác minh.
window.addEventListener('auth:changed', () => {
    if (accessToken && getSession()?.accessToken !== accessToken) {
        adminContent.hidden = true
        showtimesTableBody.replaceChildren()

        const message = 'Phiên quản lý đã thay đổi. ' +
            'Vui lòng tải lại trang để xác minh quyền truy cập.'

        showStatus(pageStatus, 'error', message)
    }
})

initPage()
