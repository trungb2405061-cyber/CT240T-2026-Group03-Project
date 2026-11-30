import { initAdminLayout } from '../../components/adminLayout.js'
import { showStatus, clearStatus } from '../../components/statusMessage.js'
import { getSession } from '../../auth/auth.js'
import { getRoomDetail } from '../../api/adminRoomApi.js'
import {
    getSeats,
    createSeat,
    updateSeat,
    deleteSeat,
} from '../../api/adminSeatApi.js'

const pageStatus = document.getElementById('page-status')
const adminContent = document.getElementById('admin-content')
const roomInformation = document.getElementById('room-information')
const seatForm = document.getElementById('seat-form')
const seatsTableBody = document.getElementById('seats-table-body')
const reloadButton = document.getElementById('reload-seats')
const maPhong = (new URLSearchParams(window.location.search).get('maPhong') || '').trim()

let accessToken = null
let isMutating = false
let isLoadingSeats = false
let seatLoadVersion = 0

function getCurrentAccessToken() {
    const session = getSession()
    if (!session || session.accessToken !== accessToken) {
        throw new Error('Phiên quản lý đã thay đổi hoặc hết hạn. Vui lòng tải lại trang và đăng nhập lại.')
    }
    return session.accessToken
}

function isUncertainError(error) {
    return error?.error === 'NETWORK_ERROR' || error?.error === 'INVALID_RESPONSE'
}

function createOption(value, text) {
    const option = document.createElement('option')
    option.value = value
    option.textContent = text
    return option
}

function createButton(text, className, onClick) {
    const button = document.createElement('button')
    button.type = 'button'
    button.className = className
    button.textContent = text
    button.addEventListener('click', onClick)
    return button
}

/** Đọc ô phụ phí; trả về null nếu không hợp lệ. */
function readFee(rawValue) {
    const text = String(rawValue ?? '').trim()
    if (text === '') return null
    const fee = Number(text)
    return Number.isFinite(fee) && fee >= 0 ? fee : null
}

async function executeMutation(button, successMessage, action) {
    if (isMutating) return false

    isMutating = true
    button.disabled = true
    reloadButton.disabled = true

    try {
        await action(getCurrentAccessToken())

        const refreshed = await loadSeats({ showLoading: false, showError: false })
        showStatus(
            pageStatus,
            refreshed ? 'success' : 'info',
            refreshed ? successMessage : `${successMessage} Tuy nhiên, chưa thể tải lại danh sách ghế.`
        )
        return true

    } catch (error) {
        if (isUncertainError(error)) {
            await loadSeats({ showLoading: false, showError: false })
            showStatus(
                pageStatus,
                'error',
                'Chưa xác định được thao tác có thành công hay không. ' +
                'Danh sách ghế đã được tải lại, hãy kiểm tra kết quả trước khi thực hiện lại. ' +
                'Hệ thống không tự gửi lại yêu cầu.'
            )
        } else {
            showStatus(pageStatus, 'error', error.message || 'Không thể thực hiện thao tác.')
        }
        return false

    } finally {
        isMutating = false
        button.disabled = false
        reloadButton.disabled = isLoadingSeats
    }
}

function createSeatRow(seat) {
    const row = document.createElement('tr')

    const codeCell = document.createElement('td')
    codeCell.textContent = seat.maGhe

    const numberCell = document.createElement('td')
    numberCell.textContent = seat.soGhe

    const typeCell = document.createElement('td')
    const typeSelect = document.createElement('select')
    typeSelect.className = 'form-control admin-status-select'
    typeSelect.append(
        createOption('GHE_THUONG', 'Ghế thường'),
        createOption('GHE_VIP', 'Ghế VIP'),
        createOption('GHE_DOI', 'Ghế đôi')
    )
    typeSelect.value = seat.loaiGhe
    typeCell.append(typeSelect)

    const feeCell = document.createElement('td')
    const feeInput = document.createElement('input')
    feeInput.className = 'form-control admin-fee-input'
    feeInput.type = 'number'
    feeInput.min = '0'
    feeInput.step = '0.01'
    feeInput.value = seat.phuPhi
    feeCell.append(feeInput)

    const actionCell = document.createElement('td')
    actionCell.className = 'admin-actions-cell'

    const updateButton = createButton('Lưu thay đổi', 'btn btn-primary btn-small', async () => {
        const phuPhi = readFee(feeInput.value)
        if (phuPhi === null) {
            showStatus(pageStatus, 'error', 'Phụ phí phải là một số không âm.')
            return
        }

        await executeMutation(
            updateButton,
            `Đã cập nhật ghế ${seat.maGhe}.`,
            token => updateSeat(maPhong, seat.maGhe, { loaiGhe: typeSelect.value, phuPhi }, token)
        )
    })

    const deleteButton = createButton('Xóa ghế', 'btn btn-danger btn-small', async () => {
        if (!window.confirm(`Bạn có chắc muốn xóa ghế ${seat.maGhe}?`)) return

        await executeMutation(
            deleteButton,
            `Đã xóa ghế ${seat.maGhe}.`,
            token => deleteSeat(maPhong, seat.maGhe, token)
        )
    })

    actionCell.append(updateButton, deleteButton)
    row.append(codeCell, numberCell, typeCell, feeCell, actionCell)
    return row
}

function renderSeats(seats) {
    if (!Array.isArray(seats)) {
        throw new Error('Danh sách ghế từ máy chủ không hợp lệ.')
    }

    seatsTableBody.replaceChildren()

    if (seats.length === 0) {
        showStatus(pageStatus, 'empty', 'Phòng chiếu chưa có ghế nào.')
        return
    }

    const fragment = document.createDocumentFragment()
    seats.forEach(seat => fragment.append(createSeatRow(seat)))
    seatsTableBody.append(fragment)
    clearStatus(pageStatus)
}

async function loadSeats({ showLoading = true, showError = true } = {}) {
    const requestVersion = ++seatLoadVersion
    isLoadingSeats = true
    reloadButton.disabled = true

    if (showLoading) {
        showStatus(pageStatus, 'loading', 'Đang tải danh sách ghế...')
    }

    try {
        const token = getCurrentAccessToken()
        const seats = await getSeats(maPhong, token)

        if (requestVersion !== seatLoadVersion || getSession()?.accessToken !== token) {
            return false
        }

        renderSeats(seats)
        return true

    } catch (error) {
        if (requestVersion === seatLoadVersion) {
            seatsTableBody.replaceChildren()
            if (showError) {
                showStatus(pageStatus, 'error', error.message || 'Không thể tải danh sách ghế.')
            }
        }
        return false

    } finally {
        if (requestVersion === seatLoadVersion) {
            isLoadingSeats = false
            reloadButton.disabled = isMutating
        }
    }
}

async function handleCreateSeat(event) {
    event.preventDefault()
    if (isMutating) return

    const maGhe = document.getElementById('seat-code').value.trim()
    const soGhe = document.getElementById('seat-number').value.trim()
    const loaiGhe = document.getElementById('seat-type').value
    const phuPhi = readFee(document.getElementById('seat-extra').value)

    if (!maGhe || !soGhe) {
        showStatus(pageStatus, 'error', 'Mã ghế và số ghế không được để trống.')
        return
    }

    if (phuPhi === null) {
        showStatus(pageStatus, 'error', 'Phụ phí phải là một số không âm.')
        return
    }

    const submitButton = seatForm.querySelector('button[type="submit"]')

    await executeMutation(
        submitButton,
        'Thêm ghế thành công.',
        async token => {
            await createSeat(maPhong, { maGhe, soGhe, loaiGhe, phuPhi }, token)
            seatForm.reset()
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

        if (!maPhong) {
            showStatus(pageStatus, 'error', 'Không tìm thấy mã phòng chiếu trong đường dẫn.')
            return
        }

        const room = await getRoomDetail(maPhong, accessToken)
        roomInformation.textContent = `${room.maPhongChieu} — ${room.tenPhongChieu} — ${room.trangThai}`
        adminContent.hidden = false

        seatForm.addEventListener('submit', handleCreateSeat)
        reloadButton.addEventListener('click', async () => {
            if (isMutating || isLoadingSeats) return
            await loadSeats()
        })

        await loadSeats()

    } catch (error) {
        showStatus(pageStatus, 'error', error.message || 'Không thể khởi tạo trang quản lý ghế.')
    }
}

window.addEventListener('auth:changed', () => {
    if (accessToken && getSession()?.accessToken !== accessToken) {
        adminContent.hidden = true
        seatsTableBody.replaceChildren()
        showStatus(pageStatus, 'error', 'Phiên quản lý đã thay đổi. Vui lòng tải lại trang để xác minh quyền truy cập.')
    }
})

initPage()