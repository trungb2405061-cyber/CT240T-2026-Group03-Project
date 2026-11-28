import { initLayout } from '../components/layout.js'
import {
    showStatus,clearStatus
} from '../components/statusMessage.js'
import {
    getShowtimeDetail
} from '../api/showtimeApi.js'
import {
    formatDateTime,formatCurrency
} from '../components/showtimeCard.js'
initLayout()

const pageStatus = document.getElementById('page-status')
const showtimeContent = document.getElementById('showtime-content')

/**
 * Hiển thị chi tiết suất chiếu.
 */
function renderShowtime(showtime) {
    document.getElementById('showtime-movie-name').textContent =showtime.tenPhim || 'Chưa cập nhật'
    document.getElementById('showtime-id').textContent =showtime.maSuatChieu || 'Chưa cập nhật'
    document.getElementById('showtime-room').textContent =showtime.tenPhongChieu || 'Chưa cập nhật'
    document.getElementById('showtime-room-id').textContent = showtime.maPhongChieu || 'Chưa cập nhật'
    document.getElementById('showtime-start').textContent =formatDateTime(showtime.thoiGianBatDau)
    document.getElementById('showtime-end').textContent =formatDateTime(showtime.thoiGianKetThuc)
    document.getElementById('showtime-price').textContent =formatCurrency(showtime.giaVeCoBan)
    document.getElementById('showtime-status').textContent =showtime.trangThai || 'Chưa cập nhật'
    const params = new URLSearchParams()
    params.set('maSuatChieu', showtime.maSuatChieu)
    document.getElementById('choose-seats-link').href =`/pages/seats.html?${params.toString()}`
    showtimeContent.hidden = false
}

/**
 * Khởi tạo trang.
 */
async function initPage() {
    const params =new URLSearchParams(window.location.search)
    const maSuatChieu = params.get('maSuatChieu')

    if (!maSuatChieu || maSuatChieu.trim() === '') {
        showStatus(pageStatus,'error', 'Thiếu mã suất chiếu trong đường dẫn.')
        return
    }
    showStatus(pageStatus,'loading','Đang tải thông tin suất chiếu...')
    try {
        const showtime = await getShowtimeDetail(maSuatChieu)
        renderShowtime(showtime)
        clearStatus(pageStatus)
    } catch (error) {
        showtimeContent.hidden = true
        showStatus(pageStatus, 'error',error.message || 'Không thể tải thông tin suất chiếu.')
    }
}

initPage()
