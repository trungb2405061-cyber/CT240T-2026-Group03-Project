import { initLayout } from '../components/layout.js'
import {
	showStatus,
    clearStatus
} from '../components/statusMessage.js'

import { getAvailableShowtimes } from '../api/showtimeApi.js'
import { createShowtimeCard } from '../components/showtimeCard.js'
initLayout()
const pageStatus = document.getElementById('page-status')
const showtimeGrid = document.getElementById('showtime-grid')
const sortSelect = document.getElementById('sort-showtimes')
let requestNumber = 0

/**
 * Tải danh sách suất chiếu theo tiêu chí sắp xếp.
 */
async function loadShowtimes(sort) {
    const currentRequest = ++requestNumber
    showtimeGrid.replaceChildren()
    showStatus(pageStatus,'loading','Đang tải danh sách suất chiếu...')
    try {
        // Việc sắp xếp do backend thực hiện bằng Strategy Pattern.
        const showtimes = await getAvailableShowtimes(sort)
        if (currentRequest !== requestNumber) {
            return
        }
        if (!Array.isArray(showtimes)) {
            throw new Error('Dữ liệu suất chiếu không hợp lệ.')
        }
        clearStatus(pageStatus)
        if (showtimes.length === 0) {
            showStatus(pageStatus,'empty','Hiện chưa có suất chiếu có thể đặt vé.')
            return
        }
        showtimes.forEach(showtime => {
            showtimeGrid.append( createShowtimeCard(showtime))
        })
    } catch (error) {
        if (currentRequest !== requestNumber) {
            return
        }
        showStatus(pageStatus,'error',error.message || 'Không thể tải danh sách suất chiếu.')
    }
}

// Lấy tiêu chí sắp xếp từ URL nếu có.
const params = new URLSearchParams(window.location.search)
const initialSort = params.get('sort')
sortSelect.value = initialSort === 'price' ? 'price' : 'time'

// Thay đổi tiêu chí: gửi lại request đến backend.
sortSelect.addEventListener('change', () => {
    const sort = sortSelect.value
    const url = new URL(window.location.href)
    url.searchParams.set('sort', sort)
    window.history.replaceState(null, '', url)
    loadShowtimes(sort)
})
loadShowtimes(sortSelect.value)
