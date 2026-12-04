import { renderPosterInto } from '../utils/posterUtils.js'

/**
 * Tạo thẻ hiển thị thông tin một phim.
 * Chỉ sử dụng dữ liệu MovieResponse từ backend.
 *
 * @param {Object} movie Dữ liệu phim
 * @returns {HTMLElement}
 */
export function createMovieCard(movie) {

    const article = document.createElement('article')
    article.className = 'movie-card card'

    // Khu vực poster tỷ lệ 2:3 (hiển thị ảnh JPEG/PNG hợp lệ hoặc placeholder).
    const poster = document.createElement('div')
    poster.className = 'movie-poster-frame'
    renderPosterInto(poster, movie.hinhAnh, movie.tenPhim || 'Ảnh bìa phim', {
        placeholderLabel: 'Chưa có ảnh',
    })

    // Nội dung phim.
    const content = document.createElement('div')
    content.className = 'movie-card-content'

    const title = document.createElement('h2')
    title.className = 'movie-card-title'
    title.textContent = movie.tenPhim || 'Chưa cập nhật tên phim'

    const duration = document.createElement('p')
    duration.className = 'movie-card-info'
    duration.textContent = `Thời lượng: ${movie.thoiLuong ?? 'Chưa cập nhật'} phút`

    const releaseDate = document.createElement('p')
    releaseDate.className = 'movie-card-info'
    releaseDate.textContent = `Ngày phát hành: ${movie.ngayPhatHanh || 'Chưa cập nhật'}`

    const director = document.createElement('p')
    director.className = 'movie-card-info'
    director.textContent = `Đạo diễn: ${movie.tenDaoDien || 'Chưa cập nhật'}`

    const genres = document.createElement('div')
    genres.className = 'movie-tags'

    if (Array.isArray(movie.theLoai) && movie.theLoai.length > 0) {
        movie.theLoai.forEach(name => {
            const tag = document.createElement('span')
            tag.className = 'movie-tag'
            tag.textContent = name
            genres.append(tag)
        })
    } else {
        const tag = document.createElement('span')
        tag.className = 'movie-tag'
        tag.textContent = 'Chưa cập nhật thể loại'
        genres.append(tag)
    }

    // Điểm đánh giá do backend cung cấp.
    const rating = document.createElement('p')
    rating.className = 'movie-rating'

    if (Number(movie.soLuongDanhGia) > 0) {
        rating.textContent =
            `★ ${Number(movie.xepHang).toFixed(1)} / 5 `
            + `(${movie.soLuongDanhGia} đánh giá)`
    } else {
        rating.textContent = 'Chưa có đánh giá'
    }

    // Liên kết đến trang chi tiết.
    const detailLink = document.createElement('a')
    detailLink.className = 'btn btn-primary'
    detailLink.textContent = 'Xem chi tiết'

    const params = new URLSearchParams()
    params.set('maPhim', movie.maPhim)

    detailLink.href = `/pages/movie-detail.html?${params.toString()}`

    content.append(title, duration, releaseDate, director, genres, rating, detailLink)

    article.append(poster, content)

    return article
}
