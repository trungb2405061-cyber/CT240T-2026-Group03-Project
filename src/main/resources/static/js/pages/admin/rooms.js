import { initAdminLayout } from '../../components/adminLayout.js'
import { showStatus, clearStatus } from '../../components/statusMessage.js'
import { getSession } from '../../auth/auth.js'
import {
    getRooms,
    createRoom,
    updateRoom,
    updateRoomStatus,
} from '../../api/adminRoomApi.js'

const pageStatus = document.getElementById('page-status')
const adminContent = document.getElementById('admin-content')
const roomForm = document.getElementById('room-form')
const roomsTableBody = document.getElementById('rooms-table-body')
const reloadButton = document.getElementById('reload-rooms')

let accessToken = null
let isMutating = false
let isLoadingRooms = false
let roomLoadVersion = 0

/** Lấy token hiện tại và bảo đảm phiên chưa bị thay đổi. */
function getCurrentAccessToken() {
    const session = getSession()
    if (!session || session.accessToken !== accessToken) {
        throw new Error('Phiên quản lý đã thay đổi hoặc hết hạn. Vui lòng tải lại trang và đăng nhập lại.')
    }
    return session.accessToken
}

/** Lỗi mà ta không biết backend đã xử lý yêu cầu hay chưa. */
function isUncertainError(error) {
    return error?.error === 'NETWORK_ERROR' || error?.error === 'INVALID_RESPONSE'
}

function createButton(text, className, onClick) {
    const button = document.createElement('button')
    button.type = 'button'
    button.className = className
    button.textContent = text
    button.addEventListener('click', onClick)
    return button
}

function createOption(value, text) {
    const option = document.createElement('option')
    option.value = value
    option.textContent = text
    return option
}

function createStatusBadge(status) {
    const badge = document.createElement('span')
    badge.className = 'admin-badge'
    if (status === 'HOAT_DONG') {
        badge.classList.add('admin-badge-active')
        badge.textContent = 'Hoạt động'
    } else if (status === 'BAO_TRI') {
        badge.classList.add('admin-badge-warning')
        badge.textContent = 'Bảo trì'
    } else {
        badge.classList.add('admin-badge-inactive')
        badge.textContent = 'Ngừng hoạt động'
    }
    return badge
}

/**
 * Thực hiện một thao tác ghi.
 * - Chặn bấm lặp bằng isMutating.
 * - Kiểm tra lại phiên trước khi gửi.
 * - Tải lại bảng TRƯỚC, báo thành công SAU (để thông báo không bị xóa).
 * - Nếu không xác định được kết quả: tải lại dữ liệu, KHÔNG gửi lại.
 * @returns {Promise<boolean>} true nếu thao tác thành công
 */
async function executeMutation(button, successMessage, action) {
    if (isMutating) return false

    isMutating = true
    button.disabled = true
    reloadButton.disabled = true

    try {
        await action(getCurrentAccessToken())

        const refreshed = await loadRooms({ showLoading: false, showError: false })
        showStatus(
            pageStatus,
            refreshed ? 'success' : 'info',
            refreshed ? successMessage : `${successMessage} Tuy nhiên, chưa thể tải lại danh sách phòng.`
        )
        return true

    } catch (error) {
        if (isUncertainError(error)) {
            await loadRooms({ showLoading: false, showError: false })
            showStatus(
                pageStatus,
                'error',
                'Chưa xác định được thao tác có thành công hay không. ' +
                'Danh sách đã được tải lại, hãy kiểm tra kết quả trước khi thực hiện lại. ' +
                'Hệ thống không tự gửi lại yêu cầu.'
            )
        } else {
            showStatus(pageStatus, 'error', error.message || 'Không thể thực hiện thao tác.')
        }
        return false

    } finally {
        isMutating = false
        button.disabled = false
        reloadButton.disabled = isLoadingRooms
    }
}

function createRoomRow(room) {
    const row = document.createElement('tr')

    const codeCell = document.createElement('td')
    codeCell.textContent = room.maPhongChieu

    const nameCell = document.createElement('td')
    nameCell.textContent = room.tenPhongChieu

    const statusCell = document.createElement('td')
    statusCell.append(createStatusBadge(room.trangThai))

    const seatCountCell = document.createElement('td')
    seatCountCell.textContent = String(room.soLuongGhe)

    const actionCell = document.createElement('td')
    actionCell.className = 'admin-actions-cell'

    // Sửa tên phòng.
    const editButton = createButton('Sửa tên', 'btn btn-outline btn-small', async () => {
        const tenMoi = window.prompt('Nhập tên phòng chiếu mới:', room.tenPhongChieu)
        if (tenMoi === null) return

        const tenHopLe = tenMoi.trim()
        if (!tenHopLe) {
            showStatus(pageStatus, 'error', 'Tên phòng không được để trống.')
            return
        }

        await executeMutation(
            editButton,
            'Cập nhật tên phòng thành công.',
            token => updateRoom(room.maPhongChieu, { tenPhongChieu: tenHopLe }, token)
        )
    })

    // Đổi trạng thái phòng.
    const statusSelect = document.createElement('select')
    statusSelect.className = 'form-control admin-status-select'
    statusSelect.append(
        createOption('HOAT_DONG', 'Hoạt động'),
        createOption('BAO_TRI', 'Bảo trì'),
        createOption('NGUNG_HOAT_DONG', 'Ngừng hoạt động')
    )
    statusSelect.value = room.trangThai

    const statusButton = createButton('Cập nhật trạng thái', 'btn btn-outline btn-small', async () => {
        const trangThaiMoi = statusSelect.value
        if (trangThaiMoi === room.trangThai) return

        if (!window.confirm(`Bạn có chắc muốn chuyển phòng ${room.maPhongChieu} sang trạng thái mới?`)) {
            statusSelect.value = room.trangThai
            return
        }

        const ok = await executeMutation(
            statusButton,
            'Cập nhật trạng thái phòng thành công.',
            token => updateRoomStatus(room.maPhongChieu, { trangThai: trangThaiMoi }, token)
        )

        // Nếu thất bại, trả ô chọn về trạng thái thật của phòng.
        if (!ok) statusSelect.value = room.trangThai
    })

    // Liên kết sang trang quản lý ghế.
    const seatLink = document.createElement('a')
    seatLink.className = 'btn btn-primary btn-small'
    seatLink.textContent = 'Quản lý ghế'
    seatLink.href = `/pages/admin/seats.html?maPhong=${encodeURIComponent(room.maPhongChieu)}`

    actionCell.append(editButton, statusSelect, statusButton, seatLink)
    row.append(codeCell, nameCell, statusCell, seatCountCell, actionCell)
    return row
}

function renderRooms(rooms) {
    if (!Array.isArray(rooms)) {
        throw new Error('Danh sách phòng chiếu từ máy chủ không hợp lệ.')
    }

    roomsTableBody.replaceChildren()

    if (rooms.length === 0) {
        showStatus(pageStatus, 'empty', 'Chưa có phòng chiếu nào.')
        return
    }

    const fragment = document.createDocumentFragment()
    rooms.forEach(room => fragment.append(createRoomRow(room)))
    roomsTableBody.append(fragment)
    clearStatus(pageStatus)
}

/** Tải danh sách phòng; bỏ qua response cũ nếu đã có request mới hơn. */
async function loadRooms({ showLoading = true, showError = true } = {}) {
    const requestVersion = ++roomLoadVersion
    isLoadingRooms = true
    reloadButton.disabled = true

    if (showLoading) {
        showStatus(pageStatus, 'loading', 'Đang tải danh sách phòng chiếu...')
    }

    try {
        const token = getCurrentAccessToken()
        const rooms = await getRooms(token)

        if (requestVersion !== roomLoadVersion || getSession()?.accessToken !== token) {
            return false
        }

        renderRooms(rooms)
        return true

    } catch (error) {
        if (requestVersion === roomLoadVersion) {
            roomsTableBody.replaceChildren()
            if (showError) {
                showStatus(pageStatus, 'error', error.message || 'Không thể tải danh sách phòng chiếu.')
            }
        }
        return false

    } finally {
        if (requestVersion === roomLoadVersion) {
            isLoadingRooms = false
            reloadButton.disabled = isMutating
        }
    }
}

async function handleCreateRoom(event) {
    event.preventDefault()
    if (isMutating) return

    const maPhongChieu = document.getElementById('room-code').value.trim()
    const tenPhongChieu = document.getElementById('room-name').value.trim()

    if (!maPhongChieu || !tenPhongChieu) {
        showStatus(pageStatus, 'error', 'Vui lòng nhập đầy đủ mã phòng và tên phòng.')
        return
    }

    const submitButton = roomForm.querySelector('button[type="submit"]')

    await executeMutation(
        submitButton,
        'Thêm phòng chiếu thành công.',
        async token => {
            await createRoom({ maPhongChieu, tenPhongChieu }, token)
            roomForm.reset()
        }
    )
}

async function initPage() {
    showStatus(pageStatus, 'loading', 'Đang xác minh quyền quản lý...')

    try {
        const session = await initAdminLayout()
        if (!session) return

        const activeSession = getSession()
        if (!activeSession || activeSession.accessToken !== session.accessToken) return

        accessToken = session.accessToken
        adminContent.hidden = false

        roomForm.addEventListener('submit', handleCreateRoom)
        reloadButton.addEventListener('click', async () => {
            if (isMutating || isLoadingRooms) return
            await loadRooms()
        })

        await loadRooms()

    } catch (error) {
        showStatus(pageStatus, 'error', error.message || 'Không thể khởi tạo trang quản lý phòng.')
    }
}

// Nếu phiên đổi (đăng xuất, đổi tài khoản), ẩn dữ liệu quản lý ngay.
window.addEventListener('auth:changed', () => {
    if (accessToken && getSession()?.accessToken !== accessToken) {
        adminContent.hidden = true
        roomsTableBody.replaceChildren()
        showStatus(pageStatus, 'error', 'Phiên quản lý đã thay đổi. Vui lòng tải lại trang để xác minh quyền truy cập.')
    }
})

initPage()