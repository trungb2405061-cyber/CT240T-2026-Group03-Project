import { initLayout } from '../components/layout.js'

import {
    showStatus,
    clearStatus
} from '../components/statusMessage.js'

import { getMovies } from '../api/movieApi.js'
import { createMovieCard } from '../components/movieCard.js'

// Khởi tạo giao diện dùng chung.
initLayout()

const searchForm = document.getElementById('movie-search-form')
const searchInput = document.getElementById('movie-keyword')
const clearButton = document.getElementById('clear-search')

const movieGrid = document.getElementById('movie-grid')
const pageStatus = document.getElementById('page-status')
const resultCount = document.getElementById('movie-result-count')

// Kiểm soát kết quả khi người dùng tìm kiếm liên tiếp.
let requestNumber = 0

/**
 * Tải danh sách phim hoặc kết quả tìm kiếm.
 */
async function loadMovies(keyword = '') {
    const currentRequest = ++requestNumber
    movieGrid.replaceChildren()
    resultCount.textContent = ''
    showStatus(pageStatus,'loading','Đang tải danh sách phim...')

    try {
        const movies = await getMovies(keyword)
        // Bỏ qua kết quả cũ nếu có request mới hơn.
        if (currentRequest !== requestNumber) {
            return
        }
        if (!Array.isArray(movies)) {
            throw new Error('Dữ liệu phim từ máy chủ không hợp lệ.')
        }
        clearStatus(pageStatus)
        if (movies.length === 0) {
            showStatus(pageStatus,'empty','Không tìm thấy phim phù hợp.')
            return
        }
        movies.forEach(movie => {movieGrid.append(createMovieCard(movie))
        })

        resultCount.textContent =`Tìm thấy ${movies.length} phim.`

    } catch (error) {
        if (currentRequest !== requestNumber) {
            return
        }
        showStatus(pageStatus,'error',error.message || 'Không thể tải danh sách phim.')
    }
}

// Xử lý tìm kiếm.
searchForm.addEventListener('submit', event => {
    event.preventDefault()
    const keyword = searchInput.value

    // Từ khóa có nhập nhưng chỉ chứa khoảng trắng.
    if (keyword.length > 0 && keyword.trim() === '') {
        showStatus(pageStatus,'info','Từ khóa tìm kiếm không được chỉ chứa khoảng trắng.')
        return
    }

    loadMovies(keyword.trim())
})

// Xóa từ khóa và tải lại danh sách phim.
clearButton.addEventListener('click', () => {
    searchInput.value = ''
    loadMovies('')
})

// Hỗ trợ khôi phục từ khóa nếu URL có query parameter.
const params = new URLSearchParams(window.location.search)
const initialKeyword = params.get('keyword') || ''

searchInput.value = initialKeyword

// Tải dữ liệu lần đầu.
loadMovies(initialKeyword.trim())
