import {
    formatDateTime,
    formatCurrency,
} from './showtimeCard.js'

export {
    formatDateTime,
    formatCurrency,
}

/**
 * Ánh xạ trạng thái hóa đơn từ backend sang nhãn hiển thị và lớp CSS.
 *
 * @param {string} status Trạng thái TrangThaiHoaDon
 * @returns {{ label: string, badgeClass: string }}
 */
export function getBookingStatusInfo(status) {
    const map = {
        CHUA_THANH_TOAN: {
            label: 'Chưa thanh toán',
            badgeClass: 'booking-badge-unpaid',
        },
        DA_THANH_TOAN: {
            label: 'Đã thanh toán',
            badgeClass: 'booking-badge-paid',
        },
        DA_HUY: {
            label: 'Đã hủy',
            badgeClass: 'booking-badge-cancelled',
        },
    }

    return map[status] || {
        label: status || 'Không xác định',
        badgeClass: 'booking-badge-neutral',
    }
}

/**
 * Ánh xạ trạng thái vé từ backend sang nhãn hiển thị và lớp CSS.
 *
 * @param {string} status Trạng thái TrangThaiVe
 * @returns {{ label: string, badgeClass: string }}
 */
export function getTicketStatusInfo(status) {
    const map = {
        DA_DAT: {
            label: 'Đã đặt',
            badgeClass: 'ticket-badge-booked',
        },
        DA_HUY: {
            label: 'Đã hủy',
            badgeClass: 'ticket-badge-cancelled',
        },
    }

    return map[status] || {
        label: status || 'Không xác định',
        badgeClass: 'booking-badge-neutral',
    }
}

/**
 * Tạo phần tử huy hiệu trạng thái dùng chung cho đơn và vé.
 *
 * @param {{ label: string, badgeClass: string }} statusInfo
 * @returns {HTMLSpanElement}
 */
export function createStatusBadge(statusInfo) {
    const badge = document.createElement('span')
    badge.className = `booking-badge ${statusInfo.badgeClass}`
    badge.textContent = statusInfo.label
    return badge
}

/**
 * Tạo dòng cặp khóa-giá trị cho phần tử <dl>.
 *
 * @param {string} label Nhãn hiển thị
 * @param {string} value Giá trị hiển thị
 * @param {string} [valueClass] Lớp CSS tùy chọn cho <dd>
 * @returns {HTMLDivElement}
 */
function createMetaRow(label, value, valueClass = '') {
    const row = document.createElement('div')
    row.className = 'booking-meta-row'

    const term = document.createElement('dt')
    term.textContent = label

    const desc = document.createElement('dd')
    desc.textContent = value
    if (valueClass) {
        desc.className = valueClass
    }

    row.append(term, desc)
    return row
}

/**
 * Tạo thẻ hiển thị một đơn đặt vé trong danh sách lịch sử.
 *
 * Giữ nguyên dữ liệu và trạng thái do backend trả về,
 * sử dụng textContent/createElement để tránh chèn HTML không tin cậy.
 *
 * @param {Object} booking BookingResponse từ backend
 * @returns {HTMLElement} Thẻ <article> hiển thị đơn
 */
export function createBookingCard(booking) {
    const article = document.createElement('article')
    article.className = 'booking-card card'

    // Phần đầu thẻ: mã đơn và huy hiệu trạng thái.
    const header = document.createElement('div')
    header.className = 'booking-card-header'

    const codeWrapper = document.createElement('div')
    codeWrapper.className = 'booking-code-group'

    const codeLabel = document.createElement('span')
    codeLabel.className = 'booking-code-label'
    codeLabel.textContent = 'Mã đơn'

    const codeHeading = document.createElement('h2')
    codeHeading.className = 'booking-code'
    codeHeading.textContent = booking.maDon || 'Không xác định'

    codeWrapper.append(codeLabel, codeHeading)

    const statusBadge = createStatusBadge(
        getBookingStatusInfo(booking.trangThai)
    )

    header.append(codeWrapper, statusBadge)

    // Thông tin chính của đơn đặt vé.
    const metaList = document.createElement('dl')
    metaList.className = 'booking-card-meta'

    const ticketCount = Array.isArray(booking.danhSachVe)
        ? booking.danhSachVe.length
        : 0

    metaList.append(
        createMetaRow(
            'Mã suất chiếu',
            booking.maSuatChieu || 'Chưa cập nhật'
        ),
        createMetaRow(
            'Ngày tạo',
            formatDateTime(booking.ngayTao)
        ),
        createMetaRow(
            'Số lượng vé',
            `${ticketCount} vé`
        ),
        createMetaRow(
            'Tổng tiền',
            formatCurrency(booking.tongTien),
            'booking-total-value'
        )
    )

    // Liên kết xem chi tiết đơn.
    const actions = document.createElement('div')
    actions.className = 'booking-card-actions'

    const detailLink = document.createElement('a')
    detailLink.className = 'btn btn-primary'
    detailLink.textContent = 'Xem chi tiết đơn'

    const params = new URLSearchParams()
    params.set('maDon', booking.maDon || '')
    detailLink.href = `/pages/booking-detail.html?${params.toString()}`

    actions.append(detailLink)

    article.append(header, metaList, actions)
    return article
}
