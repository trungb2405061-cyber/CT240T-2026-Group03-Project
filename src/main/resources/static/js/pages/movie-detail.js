import { initLayout } from '../components/layout.js'
import {showStatus,clearStatus
} from '../components/statusMessage.js'
import { getMovieDetail } from '../api/movieApi.js'
import { getMovieShowtimes } from '../api/showtimeApi.js'
import { createShowtimeCard } from '../components/showtimeCard.js'
import { initReviewSection }
    from '../components/reviewSection.js'
import { renderPosterInto } from '../utils/posterUtils.js'
initLayout()
const pageStatus = document.getElementById('page-status')
const movieContent = document.getElementById('movie-content')
const showtimeStatus = document.getElementById('showtime-status')
const showtimeGrid = document.getElementById('movie-showtime-grid')
/**
 * Tạo một dòng thông tin chi tiết phim.
 */
function addDetailItem(container, label, value) {
    const term = document.createElement('dt')
    term.textContent = label
    const description = document.createElement('dd')
    description.textContent = value || 'Chưa cập nhật'
    container.append(term, description)
}

/**
 * Hiển thị chi tiết phim.
 */
function renderMovie(movie) {
    const posterContainer = document.getElementById('movie-poster')
    if (posterContainer) {
        renderPosterInto(posterContainer, movie.hinhAnh, movie.tenPhim || 'Ảnh bìa phim', {
            placeholderLabel: 'Chưa có ảnh',
        })
    }
    document.getElementById('movie-title').textContent = movie.tenPhim || 'Chưa cập nhật'
    const details = document.getElementById('movie-details')
    details.replaceChildren()
    addDetailItem(details, 'Mã phim', movie.maPhim)
    addDetailItem(details, 'Ngày phát hành', movie.ngayPhatHanh)
    addDetailItem(details, 'Thời lượng', `${movie.thoiLuong} phút`)
    addDetailItem(details, 'Đạo diễn', movie.tenDaoDien)
    addDetailItem(details, 'Quốc gia', movie.quocGia)
    addDetailItem(details,'Thể loại',Array.isArray(movie.theLoai)? movie.theLoai.join(', '): 'Chưa cập nhật')
    addDetailItem(details,'Diễn viên', Array.isArray(movie.dienVien)? movie.dienVien.join(', '): 'Chưa cập nhật')
    const description =document.getElementById('movie-description')
    description.textContent =movie.moTa || 'Chưa có mô tả phim.'
    const rating =document.getElementById('movie-rating')
    if (Number(movie.soLuongDanhGia) > 0) {
        rating.textContent =`${Number(movie.xepHang).toFixed(1)} / 5 ` + `(${movie.soLuongDanhGia} đánh giá)`
    } else {
        rating.textContent = 'Chưa có đánh giá'
    }
    movieContent.hidden = false
}
/**
 * Lấy và hiển thị suất chiếu theo phim.
 */
async function loadMovieShowtimes(maPhim) {
    showtimeGrid.replaceChildren()
    showStatus(showtimeStatus,'loading','Đang tải suất chiếu...')
    try {
        const showtimes = await getMovieShowtimes(maPhim, 'time')
        if (!Array.isArray(showtimes)) {
			throw new Error('Dữ liệu suất chiếu không hợp lệ.')
        }
        if (showtimes.length === 0) {
            showStatus(showtimeStatus,'empty','Phim hiện chưa có suất chiếu có thể đặt vé.')
            return
        }
        clearStatus(showtimeStatus)
        showtimes.forEach(showtime => {
            showtimeGrid.append(createShowtimeCard(showtime))
        })
    } catch (error) {
        showStatus(showtimeStatus,'error', error.message || 'Không thể tải suất chiếu.')
    }
}
/**
 * Khởi tạo trang chi tiết phim.
 */
async function initPage() {
    const params =new URLSearchParams(window.location.search)
    const maPhim = params.get('maPhim')
    if (!maPhim || maPhim.trim() === '') {
        showStatus(pageStatus,'error','Thiếu mã phim trong đường dẫn.')
        return
    }
    showStatus(pageStatus,'loading','Đang tải thông tin phim...')
    try {
        const movie = await getMovieDetail(maPhim)
        renderMovie(movie)
        clearStatus(pageStatus)
        // Khởi tạo khu vực đánh giá độc lập.
        initReviewSection(maPhim.trim(), movie)
        // Giữ nguyên chức năng tải suất chiếu.
        await loadMovieShowtimes(maPhim)
    } catch (error) {
        movieContent.hidden = true
        showStatus(pageStatus,'error',error.message || 'Không tìm thấy thông tin phim.')
    }
}
initPage()
