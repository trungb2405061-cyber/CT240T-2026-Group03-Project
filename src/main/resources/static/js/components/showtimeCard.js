/**
 * Định dạng thời gian nhận từ LocalDateTime của backend.
 */
export function formatDateTime(value) {
    if (!value) {
        return 'Chưa cập nhật'
    }
    const date = new Date(value)
    if (Number.isNaN(date.getTime())) {
        return String(value)
    }
    return new Intl.DateTimeFormat('vi-VN', {
        dateStyle: 'short',
        timeStyle: 'short'
    }).format(date)
}

/**
 * Định dạng tiền Việt Nam.
 */
export function formatCurrency(value) {
    const amount = Number(value)
    if (!Number.isFinite(amount)) {
        return 'Chưa cập nhật'
    }
    return new Intl.NumberFormat('vi-VN', {
        style: 'currency',currency: 'VND'
    }).format(amount)
}

/**
 * Chuyển trạng thái suất chiếu thành nhãn hiển thị.
 */
function getShowtimeStatusLabel(status) {
    const labels = {
        SAP_CHIEU: 'Sắp chiếu',
        DANG_CHIEU: 'Đang chiếu',
        DA_KET_THUC: 'Đã kết thúc',
        DA_HUY: 'Đã hủy'
    }
    return labels[status] || status || 'Chưa cập nhật'
}

/**
 * Tạo thẻ hiển thị suất chiếu.
 *
 * @param {Object} showtime SuatChieuResponse
 */
export function createShowtimeCard(showtime) {
    const article = document.createElement('article')
    article.className = 'showtime-card card'
    const title = document.createElement('h3')
    title.textContent =showtime.tenPhim || 'Chưa cập nhật tên phim'
    const room = document.createElement('p')
    room.textContent =`Phòng chiếu: ${showtime.tenPhongChieu || 'Chưa cập nhật'}`

    const start = document.createElement('p')
    start.textContent =`Bắt đầu: ${formatDateTime(showtime.thoiGianBatDau)}`

    const end = document.createElement('p')
    end.textContent =`Kết thúc: ${formatDateTime(showtime.thoiGianKetThuc)}`

    const price = document.createElement('p')
    price.className = 'showtime-price'
    price.textContent =`Giá vé cơ bản: ${formatCurrency(showtime.giaVeCoBan)}`

    const status = document.createElement('span')
    status.className = 'showtime-status'
    status.textContent =getShowtimeStatusLabel(showtime.trangThai)

    const detailLink = document.createElement('a')
    detailLink.className = 'btn btn-primary'
    detailLink.textContent = 'Xem suất chiếu'

    const params = new URLSearchParams()
    params.set('maSuatChieu', showtime.maSuatChieu)

    detailLink.href =`/pages/showtime-detail.html?${params.toString()}`
    article.append(title,room,start,end,price,status,detailLink)
    return article
}
