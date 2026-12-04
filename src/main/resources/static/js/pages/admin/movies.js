import { initAdminLayout } from '../../components/adminLayout.js'
import { showStatus, clearStatus } from '../../components/statusMessage.js'
import { getSession } from '../../auth/auth.js'
import {
    renderPosterInto,
    readAndValidatePosterFile,
} from '../../utils/posterUtils.js'
import {
    getMovies,
    getMovieDetail,
    createMovie,
    updateMovie,
    deactivateMovie,
    activateMovie,
} from '../../api/adminMovieApi.js'

const pageStatus = document.getElementById('page-status')
const adminContent = document.getElementById('admin-content')

const movieFormCard = document.getElementById('movie-form-card')
const movieFormTitle = document.getElementById('movie-form-title')
const movieFormSubtitle = document.getElementById('movie-form-subtitle')
const movieForm = document.getElementById('movie-form')
const movieRatingSummary = document.getElementById('movie-rating-summary')
const movieFormStatusText = document.getElementById('movie-form-status-text')
const movieFormRatingText = document.getElementById('movie-form-rating-text')
const movieFormReviewCountText = document.getElementById('movie-form-review-count-text')

const movieCodeInput = document.getElementById('movie-code')
const movieTitleInput = document.getElementById('movie-title')
const movieReleaseDateInput = document.getElementById('movie-release-date')
const movieDurationInput = document.getElementById('movie-duration')
const movieDirectorInput = document.getElementById('movie-director')
const movieCountryInput = document.getElementById('movie-country')
const movieDescriptionInput = document.getElementById('movie-description')
const movieActorsInput = document.getElementById('movie-actors')
const moviePosterInput = document.getElementById('movie-poster-input')
const moviePosterPreview = document.getElementById('movie-poster-preview')
const moviePosterStatus = document.getElementById('movie-poster-status')
const clearPosterButton = document.getElementById('clear-poster-btn')

const genreRowsContainer = document.getElementById('genre-rows')
const addGenreButton = document.getElementById('add-genre-btn')
const movieSubmitButton = document.getElementById('movie-submit-btn')
const movieCancelButton = document.getElementById('movie-cancel-btn')
const closeFormButton = document.getElementById('close-form-btn')

const movieDetailCard = document.getElementById('movie-detail-card')
const detailTitle = document.getElementById('detail-title')
const detailSubtitle = document.getElementById('detail-subtitle')
const detailGrid = document.getElementById('detail-grid')
const detailExtra = document.getElementById('detail-extra')
const detailEditButton = document.getElementById('detail-edit-btn')
const detailCloseButton = document.getElementById('detail-close-btn')

const statusFilterSelect = document.getElementById('status-filter')
const openCreateFormButton = document.getElementById('open-create-form-btn')
const reloadMoviesButton = document.getElementById('reload-movies-btn')
const moviesTableBody = document.getElementById('movies-table-body')

let accessToken = null
let allMovies = []
let formMode = 'create'
let editingMovieCode = null
let activeDetailCode = null
let isMutating = false
let isLoadingMovies = false
let movieLoadVersion = 0
let selectedPosterBase64 = null
let existingPosterBase64 = null

function updatePosterPreviewUi(statusMessage = null) {
    const posterToShow = selectedPosterBase64 ?? existingPosterBase64
    const hasPoster = renderPosterInto(moviePosterPreview, posterToShow, 'Xem trước ảnh bìa phim', {
        placeholderLabel: 'Chưa có ảnh',
    })
    clearPosterButton.hidden = selectedPosterBase64 === null

    if (statusMessage) {
        moviePosterStatus.textContent = statusMessage
        return
    }
    if (selectedPosterBase64) {
        moviePosterStatus.textContent = 'Đã chọn ảnh bìa mới. Ảnh sẽ được gửi khi lưu biểu mẫu.'
    } else if (formMode === 'edit') {
        moviePosterStatus.textContent = hasPoster
            ? 'Đang hiển thị ảnh hiện tại. Nếu không chọn ảnh mới, hệ thống sẽ giữ nguyên ảnh cũ.'
            : 'Phim chưa có ảnh bìa. Bạn có thể chọn ảnh mới hoặc để trống.'
    } else {
        moviePosterStatus.textContent = 'Chưa chọn ảnh. Hệ thống sẽ hiển thị khung giữ chỗ nếu bỏ trống.'
    }
}

async function handlePosterFileChange() {
    const file = moviePosterInput.files?.[0]
    if (!file) {
        selectedPosterBase64 = null
        updatePosterPreviewUi()
        return
    }

    try {
        const result = await readAndValidatePosterFile(file)
        selectedPosterBase64 = result.base64
        updatePosterPreviewUi(
            `Đã chọn ảnh hợp lệ (${result.width} × ${result.height} px, ${Math.ceil(file.size / 1024)} KB).`
        )
        clearStatus(pageStatus)
    } catch (error) {
        moviePosterInput.value = ''
        selectedPosterBase64 = null
        updatePosterPreviewUi()
        showStatus(pageStatus, 'error', error.message || 'Ảnh bìa không hợp lệ.')
    }
}

/**
 * Lấy token hiện tại và bảo đảm phiên quản lý không bị thay đổi.
 */
function getCurrentAccessToken() {
    const session = getSession()
    if (!session || session.accessToken !== accessToken) {
        throw new Error('Phiên quản lý đã thay đổi hoặc hết hạn. Vui lòng tải lại trang và đăng nhập lại.')
    }
    return session.accessToken
}

/**
 * Lỗi mà không xác định chắc chắn backend đã ghi dữ liệu hay chưa.
 */
function isUncertainError(error) {
    return error?.error === 'NETWORK_ERROR' || error?.error === 'INVALID_RESPONSE'
}

function formatRating(xepHang, soLuongDanhGia) {
    const count = Number(soLuongDanhGia ?? 0)
    if (count <= 0) {
        return 'Chưa có đánh giá'
    }
    const score = Number(xepHang ?? 0).toFixed(1)
    return `${score}/5 (${count})`
}

function createStatusBadge(dangKinhDoanh) {
    const badge = document.createElement('span')
    badge.className = 'admin-badge'
    if (dangKinhDoanh) {
        badge.classList.add('admin-badge-active')
        badge.textContent = 'Đang kinh doanh'
    } else {
        badge.classList.add('admin-badge-inactive')
        badge.textContent = 'Ngừng kinh doanh'
    }
    return badge
}

function createActionButton(label, className, onClick) {
    const button = document.createElement('button')
    button.type = 'button'
    button.className = className
    button.textContent = label
    button.addEventListener('click', onClick)
    return button
}

/**
 * Tạo một dòng nhập thể loại gồm mã, tên và mô tả.
 */
function createGenreRow(genre = { maTheLoai: '', tenTheLoai: '', moTa: '' }) {
    const row = document.createElement('div')
    row.className = 'genre-row'

    const codeInput = document.createElement('input')
    codeInput.type = 'text'
    codeInput.className = 'form-control genre-code-input'
    codeInput.placeholder = 'Mã thể loại (VD: TL01)'
    codeInput.maxLength = 30
    codeInput.value = genre.maTheLoai ?? ''

    const nameInput = document.createElement('input')
    nameInput.type = 'text'
    nameInput.className = 'form-control genre-name-input'
    nameInput.placeholder = 'Tên thể loại'
    nameInput.maxLength = 100
    nameInput.value = genre.tenTheLoai ?? ''

    const descInput = document.createElement('input')
    descInput.type = 'text'
    descInput.className = 'form-control genre-desc-input'
    descInput.placeholder = 'Mô tả thể loại (tùy chọn)'
    descInput.maxLength = 250
    descInput.value = genre.moTa ?? ''

    const removeButton = createActionButton('Xóa', 'btn btn-outline btn-small', () => {
        row.remove()
        if (genreRowsContainer.children.length === 0) {
            genreRowsContainer.append(createGenreRow())
        }
    })

    row.append(codeInput, nameInput, descInput, removeButton)
    return row
}

function setGenreRows(genres) {
    genreRowsContainer.replaceChildren()
    if (Array.isArray(genres) && genres.length > 0) {
        genres.forEach(item => {
            genreRowsContainer.append(createGenreRow(item))
        })
    } else {
        genreRowsContainer.append(createGenreRow())
    }
}

function collectGenres() {
    const rows = Array.from(genreRowsContainer.querySelectorAll('.genre-row'))
    const genres = []

    for (let i = 0; i < rows.length; i += 1) {
        const maTheLoai = rows[i].querySelector('.genre-code-input').value.trim()
        const tenTheLoai = rows[i].querySelector('.genre-name-input').value.trim()
        const moTa = rows[i].querySelector('.genre-desc-input').value.trim()

        if (!maTheLoai && !tenTheLoai && !moTa) {
            continue
        }

        if (!maTheLoai || !tenTheLoai) {
            throw new Error(`Thể loại dòng ${i + 1} cần nhập đầy đủ mã thể loại và tên thể loại.`)
        }

        genres.push({ maTheLoai, tenTheLoai, moTa })
    }

    return genres
}

function collectActors() {
    const raw = movieActorsInput.value.trim()
    if (!raw) {
        return []
    }
    return raw
        .split(/[\n,]+/)
        .map(name => name.trim())
        .filter(Boolean)
}

function resetAndHideForm() {
    formMode = 'create'
    editingMovieCode = null
    selectedPosterBase64 = null
    existingPosterBase64 = null
    movieForm.reset()
    moviePosterInput.value = ''
    movieCodeInput.readOnly = false
    movieRatingSummary.hidden = true
    setGenreRows([])
    updatePosterPreviewUi()
    movieFormCard.hidden = true
}

function openCreateForm() {
    formMode = 'create'
    editingMovieCode = null
    selectedPosterBase64 = null
    existingPosterBase64 = null
    movieForm.reset()
    moviePosterInput.value = ''
    movieCodeInput.readOnly = false
    movieFormTitle.textContent = 'Thêm phim mới'
    movieFormSubtitle.textContent = 'Nhập đầy đủ thông tin bắt buộc để thêm phim ở trạng thái đang kinh doanh.'
    movieSubmitButton.textContent = 'Lưu phim'
    movieRatingSummary.hidden = true
    setGenreRows([])
    updatePosterPreviewUi()
    movieFormCard.hidden = false
    movieCodeInput.focus()
}

function fillEditForm(movie) {
    formMode = 'edit'
    editingMovieCode = movie.maPhim
    selectedPosterBase64 = null
    existingPosterBase64 = movie.hinhAnh ?? null
    moviePosterInput.value = ''

    movieFormTitle.textContent = `Cập nhật phim: ${movie.maPhim}`
    movieFormSubtitle.textContent = 'Mã phim, trạng thái kinh doanh và thống kê đánh giá được giữ nguyên theo hệ thống.'
    movieSubmitButton.textContent = 'Lưu thay đổi'

    movieCodeInput.value = movie.maPhim ?? ''
    movieCodeInput.readOnly = true
    movieTitleInput.value = movie.tenPhim ?? ''
    movieReleaseDateInput.value = movie.ngayPhatHanh ?? ''
    movieDurationInput.value = movie.thoiLuong != null ? String(movie.thoiLuong) : ''
    movieDirectorInput.value = movie.tenDaoDien ?? ''
    movieCountryInput.value = movie.quocGia ?? ''
    movieDescriptionInput.value = movie.moTa ?? ''
    movieActorsInput.value = Array.isArray(movie.dienVien) ? movie.dienVien.join(', ') : ''
    setGenreRows(movie.theLoai)
    updatePosterPreviewUi()

    movieFormStatusText.textContent = movie.dangKinhDoanh ? 'Đang kinh doanh' : 'Ngừng kinh doanh'
    movieFormRatingText.textContent = Number(movie.xepHang ?? 0).toFixed(1)
    movieFormReviewCountText.textContent = String(movie.soLuongDanhGia ?? 0)
    movieRatingSummary.hidden = false

    movieFormCard.hidden = false
    movieTitleInput.focus()
}

function createDetailItem(label, valueNodeOrText) {
    const wrapper = document.createElement('div')
    wrapper.className = 'movie-detail-item'

    const labelEl = document.createElement('span')
    labelEl.className = 'movie-detail-label'
    labelEl.textContent = label

    const valueEl = document.createElement('div')
    valueEl.className = 'movie-detail-value'
    if (valueNodeOrText instanceof Node) {
        valueEl.append(valueNodeOrText)
    } else {
        valueEl.textContent = String(valueNodeOrText ?? '-')
    }

    wrapper.append(labelEl, valueEl)
    return wrapper
}

function renderMovieDetail(movie) {
    activeDetailCode = movie.maPhim
    detailTitle.textContent = `${movie.maPhim} — ${movie.tenPhim}`
    detailSubtitle.textContent = `Đạo diễn: ${movie.tenDaoDien} | Quốc gia: ${movie.quocGia}`

    detailGrid.replaceChildren(
        createDetailItem('Mã phim', movie.maPhim),
        createDetailItem('Ngày phát hành', movie.ngayPhatHanh || '-'),
        createDetailItem('Thời lượng', `${movie.thoiLuong} phút`),
        createDetailItem('Trạng thái kinh doanh', createStatusBadge(movie.dangKinhDoanh)),
        createDetailItem('Đánh giá', formatRating(movie.xepHang, movie.soLuongDanhGia)),
        createDetailItem('Quốc gia', movie.quocGia || '-')
    )

    detailExtra.replaceChildren()

    const posterBlock = document.createElement('div')
    posterBlock.className = 'movie-detail-block'
    const posterHeading = document.createElement('h3')
    posterHeading.textContent = 'Ảnh bìa'
    const posterFrame = document.createElement('div')
    posterFrame.className = 'admin-detail-poster'
    renderPosterInto(posterFrame, movie.hinhAnh, `Ảnh bìa ${movie.tenPhim}`, {
        placeholderLabel: 'Chưa có ảnh',
    })
    posterBlock.append(posterHeading, posterFrame)

    const genresBlock = document.createElement('div')
    genresBlock.className = 'movie-detail-block'
    const genresHeading = document.createElement('h3')
    genresHeading.textContent = 'Thể loại'
    genresBlock.append(genresHeading)

    const genresWrap = document.createElement('div')
    genresWrap.className = 'movie-genre-list'
    if (Array.isArray(movie.theLoai) && movie.theLoai.length > 0) {
        movie.theLoai.forEach(item => {
            const chip = document.createElement('span')
            chip.className = 'movie-genre-chip'
            chip.textContent = item.moTa
                ? `${item.maTheLoai} - ${item.tenTheLoai} (${item.moTa})`
                : `${item.maTheLoai} - ${item.tenTheLoai}`
            genresWrap.append(chip)
        })
    } else {
        const emptyText = document.createElement('span')
        emptyText.className = 'muted-text'
        emptyText.textContent = 'Chưa khai báo thể loại.'
        genresWrap.append(emptyText)
    }
    genresBlock.append(genresWrap)

    const actorsBlock = document.createElement('div')
    actorsBlock.className = 'movie-detail-block'
    const actorsHeading = document.createElement('h3')
    actorsHeading.textContent = 'Diễn viên'
    const actorsText = document.createElement('p')
    actorsText.textContent = Array.isArray(movie.dienVien) && movie.dienVien.length > 0
        ? movie.dienVien.join(', ')
        : 'Chưa khai báo diễn viên.'
    actorsBlock.append(actorsHeading, actorsText)

    const descBlock = document.createElement('div')
    descBlock.className = 'movie-detail-block'
    const descHeading = document.createElement('h3')
    descHeading.textContent = 'Mô tả'
    const descText = document.createElement('p')
    descText.textContent = movie.moTa ? movie.moTa : 'Chưa có mô tả.'
    descBlock.append(descHeading, descText)

    detailExtra.append(posterBlock, genresBlock, actorsBlock, descBlock)
    movieDetailCard.hidden = false
}

function getFilteredMovies() {
    const filter = statusFilterSelect.value
    if (filter === 'ACTIVE') {
        return allMovies.filter(movie => Boolean(movie.dangKinhDoanh))
    }
    if (filter === 'INACTIVE') {
        return allMovies.filter(movie => !movie.dangKinhDoanh)
    }
    return allMovies
}

function createMovieRow(movie) {
    const row = document.createElement('tr')

    const posterCell = document.createElement('td')
    posterCell.className = 'movie-thumb-cell'
    const thumbFrame = document.createElement('div')
    thumbFrame.className = 'admin-movie-thumb'
    renderPosterInto(thumbFrame, movie.hinhAnh, `Poster ${movie.tenPhim}`, {
        compact: true,
    })
    posterCell.append(thumbFrame)

    const codeCell = document.createElement('td')
    codeCell.textContent = movie.maPhim

    const titleCell = document.createElement('td')
    titleCell.className = 'movie-title-cell'
    const titleSpan = document.createElement('span')
    titleSpan.textContent = movie.tenPhim
    const metaSpan = document.createElement('span')
    metaSpan.className = 'movie-submeta'
    metaSpan.textContent = `${movie.ngayPhatHanh || '-'} · ${movie.quocGia || '-'}`
    titleCell.append(titleSpan, metaSpan)

    const durationCell = document.createElement('td')
    durationCell.textContent = `${movie.thoiLuong} phút`

    const genresCell = document.createElement('td')
    const genreWrap = document.createElement('div')
    genreWrap.className = 'movie-genre-list'
    if (Array.isArray(movie.theLoai) && movie.theLoai.length > 0) {
        movie.theLoai.forEach(item => {
            const chip = document.createElement('span')
            chip.className = 'movie-genre-chip'
            chip.textContent = item.tenTheLoai || item.maTheLoai
            genreWrap.append(chip)
        })
    } else {
        const emptyChip = document.createElement('span')
        emptyChip.className = 'muted-text'
        emptyChip.textContent = 'Chưa có'
        genreWrap.append(emptyChip)
    }
    genresCell.append(genreWrap)

    const ratingCell = document.createElement('td')
    ratingCell.textContent = formatRating(movie.xepHang, movie.soLuongDanhGia)

    const statusCell = document.createElement('td')
    statusCell.append(createStatusBadge(movie.dangKinhDoanh))

    const actionCell = document.createElement('td')
    actionCell.className = 'movie-actions-cell'
    const actionsGroup = document.createElement('div')
    actionsGroup.className = 'movie-actions-group'

    const viewButton = createActionButton('Xem', 'btn btn-outline btn-small', async () => {
        await handleViewMovieDetail(movie.maPhim, viewButton)
    })

    const editButton = createActionButton('Sửa', 'btn btn-outline btn-small', async () => {
        await handleStartEditMovie(movie.maPhim, editButton)
    })

    const toggleButton = movie.dangKinhDoanh
        ? createActionButton('Ngừng kinh doanh', 'btn btn-danger btn-small', async () => {
            await handleToggleMovieStatus(movie, false, toggleButton)
        })
        : createActionButton('Mở lại kinh doanh', 'btn btn-primary btn-small', async () => {
            await handleToggleMovieStatus(movie, true, toggleButton)
        })

    actionsGroup.append(viewButton, editButton, toggleButton)
    actionCell.append(actionsGroup)

    row.append(
        posterCell,
        codeCell,
        titleCell,
        durationCell,
        genresCell,
        ratingCell,
        statusCell,
        actionCell
    )
    return row
}

function renderMoviesTable({ clearBanner = true } = {}) {
    const visibleMovies = getFilteredMovies()
    moviesTableBody.replaceChildren()

    if (visibleMovies.length === 0) {
        const emptyRow = document.createElement('tr')
        const emptyCell = document.createElement('td')
        emptyCell.colSpan = 8
        emptyCell.className = 'muted-text'
        emptyCell.textContent = allMovies.length === 0
            ? 'Chưa có phim nào trong hệ thống.'
            : 'Không có phim phù hợp với bộ lọc trạng thái hiện tại.'
        emptyRow.append(emptyCell)
        moviesTableBody.append(emptyRow)

        if (clearBanner) {
            showStatus(
                pageStatus,
                'empty',
                allMovies.length === 0
                    ? 'Chưa có phim nào trong hệ thống.'
                    : 'Không có phim phù hợp với bộ lọc hiện tại.'
            )
        }
        return
    }

    const fragment = document.createDocumentFragment()
    visibleMovies.forEach(movie => fragment.append(createMovieRow(movie)))
    moviesTableBody.append(fragment)

    if (clearBanner) {
        clearStatus(pageStatus)
    }
}

async function loadMovies({ showLoading = true, showError = true, clearBanner = true } = {}) {
    const requestVersion = ++movieLoadVersion
    isLoadingMovies = true
    reloadMoviesButton.disabled = true

    if (showLoading) {
        showStatus(pageStatus, 'loading', 'Đang tải danh sách phim...')
    }

    try {
        const token = getCurrentAccessToken()
        const movies = await getMovies(token)

        if (requestVersion !== movieLoadVersion || getSession()?.accessToken !== token) {
            return false
        }

        if (!Array.isArray(movies)) {
            throw new Error('Danh sách phim từ máy chủ không hợp lệ.')
        }

        allMovies = movies
        renderMoviesTable({ clearBanner })

        if (activeDetailCode) {
            const refreshedDetail = allMovies.find(item => item.maPhim === activeDetailCode)
            if (refreshedDetail) {
                renderMovieDetail(refreshedDetail)
            }
        }

        return true
    } catch (error) {
        if (requestVersion === movieLoadVersion) {
            allMovies = []
            moviesTableBody.replaceChildren()
            if (showError) {
                showStatus(pageStatus, 'error', error.message || 'Không thể tải danh sách phim.')
            }
        }
        return false
    } finally {
        if (requestVersion === movieLoadVersion) {
            isLoadingMovies = false
            reloadMoviesButton.disabled = isMutating
        }
    }
}

async function executeMutation(triggerButton, successMessage, action) {
    if (isMutating) {
        return null
    }

    isMutating = true
    if (triggerButton) {
        triggerButton.disabled = true
    }
    reloadMoviesButton.disabled = true
    openCreateFormButton.disabled = true

    try {
        const token = getCurrentAccessToken()
        const result = await action(token)

        const refreshed = await loadMovies({
            showLoading: false,
            showError: false,
            clearBanner: false,
        })

        showStatus(
            pageStatus,
            refreshed ? 'success' : 'info',
            refreshed
                ? successMessage
                : `${successMessage} Tuy nhiên, chưa thể tải lại danh sách phim mới nhất.`
        )
        return result
    } catch (error) {
        if (isUncertainError(error)) {
            await loadMovies({ showLoading: false, showError: false, clearBanner: false })
            showStatus(
                pageStatus,
                'error',
                'Chưa xác định được thao tác có thành công hay không. '
                + 'Danh sách đã được tải lại để bạn kiểm tra trước khi thực hiện lại.'
            )
        } else {
            showStatus(pageStatus, 'error', error.message || 'Không thể thực hiện thao tác.')
        }
        return null
    } finally {
        isMutating = false
        if (triggerButton) {
            triggerButton.disabled = false
        }
        reloadMoviesButton.disabled = isLoadingMovies
        openCreateFormButton.disabled = false
    }
}

async function handleViewMovieDetail(maPhim, triggerButton) {
    if (isMutating) {
        return
    }

    triggerButton.disabled = true
    try {
        const token = getCurrentAccessToken()
        const movie = await getMovieDetail(maPhim, token)
        if (getSession()?.accessToken !== token) {
            return
        }
        renderMovieDetail(movie)
        movieDetailCard.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
    } catch (error) {
        showStatus(pageStatus, 'error', error.message || 'Không thể tải chi tiết phim.')
    } finally {
        triggerButton.disabled = false
    }
}

async function handleStartEditMovie(maPhim, triggerButton) {
    if (isMutating) {
        return
    }

    if (triggerButton) {
        triggerButton.disabled = true
    }

    try {
        const token = getCurrentAccessToken()
        const movie = await getMovieDetail(maPhim, token)
        if (getSession()?.accessToken !== token) {
            return
        }
        fillEditForm(movie)
        movieFormCard.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
    } catch (error) {
        showStatus(pageStatus, 'error', error.message || 'Không thể tải thông tin phim để chỉnh sửa.')
    } finally {
        if (triggerButton) {
            triggerButton.disabled = false
        }
    }
}

async function handleToggleMovieStatus(movie, shouldActivate, triggerButton) {
    const confirmMessage = shouldActivate
        ? `Bạn có chắc muốn mở lại kinh doanh phim "${movie.tenPhim}" (${movie.maPhim})?`
        : `Bạn có chắc muốn ngừng kinh doanh phim "${movie.tenPhim}" (${movie.maPhim})?`

    if (!window.confirm(confirmMessage)) {
        return
    }

    const updatedMovie = await executeMutation(
        triggerButton,
        shouldActivate
            ? `Đã mở lại kinh doanh phim ${movie.maPhim}.`
            : `Đã ngừng kinh doanh phim ${movie.maPhim}.`,
        token => (shouldActivate
            ? activateMovie(movie.maPhim, token)
            : deactivateMovie(movie.maPhim, token))
    )

    if (updatedMovie && activeDetailCode === updatedMovie.maPhim) {
        renderMovieDetail(updatedMovie)
    }

    if (updatedMovie && formMode === 'edit' && editingMovieCode === updatedMovie.maPhim && !movieFormCard.hidden) {
        movieFormStatusText.textContent = updatedMovie.dangKinhDoanh
            ? 'Đang kinh doanh'
            : 'Ngừng kinh doanh'
    }
}

function validateAndBuildPayload() {
    const maPhim = movieCodeInput.value.trim()
    const tenPhim = movieTitleInput.value.trim()
    const ngayPhatHanh = movieReleaseDateInput.value.trim()
    const thoiLuongRaw = movieDurationInput.value.trim()
    const tenDaoDien = movieDirectorInput.value.trim()
    const quocGia = movieCountryInput.value.trim()
    const moTa = movieDescriptionInput.value.trim()

    if (formMode === 'create' && !maPhim) {
        throw new Error('Mã phim không được để trống.')
    }
    if (!tenPhim) {
        throw new Error('Tên phim không được để trống.')
    }
    if (!/^\d{4}-\d{2}-\d{2}$/.test(ngayPhatHanh)) {
        throw new Error('Ngày phát hành không hợp lệ (định dạng YYYY-MM-DD).')
    }

    const thoiLuong = Number(thoiLuongRaw)
    if (!Number.isInteger(thoiLuong) || thoiLuong <= 0) {
        throw new Error('Thời lượng phim phải là số nguyên lớn hơn 0.')
    }
    if (!tenDaoDien) {
        throw new Error('Tên đạo diễn không được để trống.')
    }
    if (!quocGia) {
        throw new Error('Quốc gia không được để trống.')
    }

    const theLoai = collectGenres()
    const dienVien = collectActors()

    if (formMode === 'create') {
        const payload = {
            maPhim,
            tenPhim,
            ngayPhatHanh,
            thoiLuong,
            tenDaoDien,
            quocGia,
            moTa,
            theLoai,
            dienVien,
        }
        if (selectedPosterBase64 !== null) {
            payload.hinhAnh = selectedPosterBase64
        }
        return payload
    }

    const payload = {
        tenPhim,
        ngayPhatHanh,
        thoiLuong,
        tenDaoDien,
        quocGia,
        moTa,
        theLoai,
        dienVien,
    }
    if (selectedPosterBase64 !== null) {
        payload.hinhAnh = selectedPosterBase64
    }
    return payload
}

async function handleFormSubmit(event) {
    event.preventDefault()
    if (isMutating) {
        return
    }

    let payload
    try {
        payload = validateAndBuildPayload()
    } catch (error) {
        showStatus(pageStatus, 'error', error.message)
        return
    }

    if (formMode === 'create') {
        const created = await executeMutation(
            movieSubmitButton,
            `Thêm phim ${payload.maPhim} thành công.`,
            async token => {
                const response = await createMovie(payload, token)
                resetAndHideForm()
                return response
            }
        )
        if (created) {
            renderMovieDetail(created)
        }
        return
    }

    const targetCode = editingMovieCode
    const updated = await executeMutation(
        movieSubmitButton,
        `Cập nhật phim ${targetCode} thành công.`,
        async token => {
            const response = await updateMovie(targetCode, payload, token)
            resetAndHideForm()
            return response
        }
    )

    if (updated && activeDetailCode === updated.maPhim) {
        renderMovieDetail(updated)
    }
}

async function initPage() {
    showStatus(pageStatus, 'loading', 'Đang xác minh quyền quản lý...')

    try {
        const session = await initAdminLayout()
        if (!session) {
            return
        }

        const activeSession = getSession()
        if (!activeSession || activeSession.accessToken !== session.accessToken) {
            return
        }

        accessToken = session.accessToken
        adminContent.hidden = false

        openCreateFormButton.addEventListener('click', () => {
            if (isMutating) return
            openCreateForm()
        })

        closeFormButton.addEventListener('click', resetAndHideForm)
        movieCancelButton.addEventListener('click', resetAndHideForm)

        addGenreButton.addEventListener('click', () => {
            genreRowsContainer.append(createGenreRow())
        })

        detailCloseButton.addEventListener('click', () => {
            activeDetailCode = null
            movieDetailCard.hidden = true
        })

        detailEditButton.addEventListener('click', async () => {
            if (!activeDetailCode) return
            await handleStartEditMovie(activeDetailCode, detailEditButton)
        })

        statusFilterSelect.addEventListener('change', () => {
            renderMoviesTable({ clearBanner: true })
        })

        reloadMoviesButton.addEventListener('click', async () => {
            if (isMutating || isLoadingMovies) return
            await loadMovies()
        })

        moviePosterInput.addEventListener('change', handlePosterFileChange)
        clearPosterButton.addEventListener('click', () => {
            moviePosterInput.value = ''
            selectedPosterBase64 = null
            updatePosterPreviewUi()
        })

        movieForm.addEventListener('submit', handleFormSubmit)

        await loadMovies()
    } catch (error) {
        showStatus(pageStatus, 'error', error.message || 'Không thể khởi tạo trang quản lý phim.')
    }
}

window.addEventListener('auth:changed', () => {
    if (accessToken && getSession()?.accessToken !== accessToken) {
        adminContent.hidden = true
        movieFormCard.hidden = true
        movieDetailCard.hidden = true
        moviesTableBody.replaceChildren()
        allMovies = []
        showStatus(
            pageStatus,
            'error',
            'Phiên quản lý đã thay đổi. Vui lòng tải lại trang để xác minh quyền truy cập.'
        )
    }
})

initPage()
