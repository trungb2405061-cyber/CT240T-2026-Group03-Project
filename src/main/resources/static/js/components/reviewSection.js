import { reviewApi } from '../api/reviewApi.js'
import { getMovieDetail } from '../api/movieApi.js'
import { userApi } from '../api/userApi.js'
import { getSession, clearSession } from '../auth/auth.js'
import { requireAuth } from '../auth/authGuard.js'
import { showStatus, clearStatus } from './statusMessage.js'

/** Khởi tạo khu vực đánh giá trên trang chi tiết phim công khai. */
export function initReviewSection(maPhim, initialMovie) {
    const byId = id => document.getElementById(id)
    const list = byId('review-list')
    const listStatus = byId('review-list-status')
    const actionStatus = byId('review-action-status')
    const summaryStatus = byId('review-summary-status')
    const access = byId('review-access')
    const form = byId('review-form')
    const score = byId('review-score')
    const text = byId('review-text')
    const submit = byId('review-submit')
    const cancel = byId('review-cancel')
    const reload = byId('review-reload')
    const resume = byId('review-resume')

    let reviews = []
    let editId = null
    let verifiedToken = null
    let loading = false
    let loaded = false
    let busy = false
    let uncertain = false
    let sequence = 0
    let readController = null
    const tokenNow = () => getSession()?.accessToken ?? null

    function element(tag, value, className) {
        const el = document.createElement(tag)
        if (className) el.className = className
        el.textContent = value ?? ''
        return el
    }

    function button(label, className, callback) {
        const el = element('button', label, className)
        el.type = 'button'
        el.addEventListener('click', callback)
        return el
    }

    function renderSummary(movie) {
        const count = Number(movie.soLuongDanhGia)
        const value = count > 0
            ? `${Number(movie.xepHang).toFixed(1)} / 5 (${count} đánh giá)`
            : 'Chưa có đánh giá'
        byId('movie-rating').textContent = value
        byId('review-summary').textContent = value
    }

    function resetForm() {
        editId = null
        form.reset()
    }

    function canWrite() {
        const session = getSession()
        return loaded && session?.vaiTro === 'KHACH_HANG'
            && verifiedToken !== null && session.accessToken === verifiedToken
    }

    function render() {
        const session = getSession()
        const allowed = canWrite()
        const blocked = busy || loading || uncertain
        const own = allowed ? reviews.find(r => r.cuaToi === true) : null
        access.replaceChildren()
        if (!session) {
            access.append(button('Đăng nhập để đánh giá', 'btn btn-outline',
                async () => { await requireAuth(['KHACH_HANG']) }))
        } else if (session.vaiTro !== 'KHACH_HANG') {
            access.append(element('p', 'Quản lý chỉ có thể xem đánh giá.'))
        } else if (!allowed && !loading) {
            access.append(element('p', 'Chưa xác minh được dữ liệu hoặc phiên. Hãy tải lại đánh giá.'))
        } else if (own && !editId) {
            access.append(element('p', 'Bạn đã đánh giá phim này. Có thể sửa hoặc xóa bên dưới.'))
        }
        if (editId && (!own || own.maDanhGia !== editId)) resetForm()
        form.hidden = !allowed || Boolean(own && !editId)
        byId('review-form-title').textContent = editId ? 'Chỉnh sửa đánh giá' : 'Gửi đánh giá'
        submit.textContent = busy ? 'Đang xử lý...' : (editId ? 'Lưu đánh giá' : 'Gửi đánh giá')
        score.disabled = text.disabled = submit.disabled = blocked
        cancel.hidden = !editId
        cancel.disabled = blocked
        reload.disabled = busy || loading
        resume.hidden = !uncertain || !allowed || loading || busy
        list.replaceChildren()
        for (const review of reviews) {
            const item = element('article', '', 'review-item')
            const header = element('div', '', 'review-item-header')
            const stars = element('span', '★'.repeat(review.diem) + '☆'.repeat(5 - review.diem)
                + ` ${review.diem}/5`, 'review-stars')
            header.append(element('strong', review.tenKhachHang, 'review-item-name'), stars)
            const date = new Date(review.ngayDanhGia)
            const time = Number.isNaN(date.getTime()) ? String(review.ngayDanhGia ?? '')
                : date.toLocaleString('vi-VN')
            item.append(header, element('p', time, 'review-meta'),
                element('p', review.noiDung || 'Không có nhận xét.', 'review-content'))
            if (allowed && review.cuaToi === true) {
                const actions = element('div', '', 'review-actions')
                actions.setAttribute('data-private', '')
                const edit = button('Chỉnh sửa', 'btn btn-outline', () => {
                    if (!canWrite() || busy || loading || uncertain) return
                    editId = review.maDanhGia
                    score.value = String(review.diem)
                    text.value = review.noiDung ?? ''
                    render()
                    form.scrollIntoView({ block: 'nearest' })
                    score.focus()
                })
                const remove = button('Xóa', 'btn btn-outline review-delete', () => {
                    if (window.confirm('Bạn có chắc muốn xóa đánh giá này?')) {
                        mutate('delete', review.maDanhGia)
                    }
                })
                edit.disabled = remove.disabled = blocked
                actions.append(edit, remove)
                item.append(actions)
            }
            list.append(item)
        }
    }

    function validReview(r) {
        return r && typeof r.maDanhGia === 'string' && r.maDanhGia.length > 0
            && r.maPhim === maPhim && Number.isInteger(r.diem) && r.diem >= 1 && r.diem <= 5
            && typeof r.cuaToi === 'boolean'
    }

    /** Xác minh phiên khách hàng mà không chuyển hướng trang công khai. */
    async function verifySession(session, signal) {
        if (session?.vaiTro !== 'KHACH_HANG') return null
        const profile = await userApi.getProfile(session.accessToken, { signal })
        if (profile?.maTaiKhoan !== session.maTaiKhoan || profile?.vaiTro !== 'KHACH_HANG') {
            clearSession(session.accessToken, 'invalid')
            return null
        }
        return session.accessToken
    }

    /** Tải danh sách và thống kê độc lập; bỏ qua response của lần tải/phiên cũ. */
    async function refresh({ stats = true } = {}) {
        const session = getSession()
        const token = session?.accessToken ?? null
        const request = ++sequence
        readController?.abort()
        const controller = new AbortController()
        readController = controller
        const current = () => request === sequence && tokenNow() === token
        loading = true
        loaded = false
        verifiedToken = null
        showStatus(listStatus, 'loading', 'Đang tải đánh giá...')
        render()
        try {
            let verified = null
            try {
                verified = await verifySession(session, controller.signal)
            } catch (error) {
                if (!current() || error.name === 'AbortError') return false
                // Lỗi xác minh không làm mất quyền đọc công khai; khóa thao tác ghi.
                showStatus(actionStatus, 'error', error.message || 'Không xác minh được phiên.')
            }
            if (!current()) return false
            const [result, movieResult] = await Promise.allSettled([
                reviewApi.getReviews(maPhim, verified, { signal: controller.signal }),
                stats ? getMovieDetail(maPhim) : Promise.resolve(null),
            ])
            if (!current()) return false
            if (movieResult.status === 'fulfilled' && movieResult.value) {
                renderSummary(movieResult.value)
                clearStatus(summaryStatus)
            } else if (movieResult.status === 'rejected') {
                showStatus(summaryStatus, 'error', 'Chưa cập nhật được thống kê phim. Hãy tải lại.')
            }
            if (result.status === 'rejected') throw result.reason
            if (!Array.isArray(result.value) || !result.value.every(validReview)) {
                throw new Error('Dữ liệu đánh giá không hợp lệ.')
            }
            reviews = result.value
            verifiedToken = verified
            loaded = true
            if (reviews.length === 0) showStatus(listStatus, 'empty', 'Phim chưa có đánh giá.')
            else clearStatus(listStatus)
            return true
        } catch (error) {
            if (!current() || error.name === 'AbortError') return false
            reviews = []
            showStatus(listStatus, 'error', error.message || 'Không thể tải đánh giá.')
            return false
        } finally {
            if (current()) {
                loading = false
                render()
            }
        }
    }

    /** Không tự động gửi lại POST/PUT/DELETE khi kết quả không xác định. */
    async function mutate(kind, id, data) {
        if (!canWrite() || busy || loading || uncertain) return
        const token = tokenNow()
        busy = true
        clearStatus(actionStatus)
        render()
        try {
            const session = await requireAuth(['KHACH_HANG'])
            if (!session || session.accessToken !== token || tokenNow() !== token) return
            if (kind === 'create') {
                const response = await reviewApi.createReview(maPhim, data, token)
                if (!validReview(response) || response.cuaToi !== true) {
                    throw new Error('Không xác định được kết quả gửi đánh giá.')
                }
            } else if (kind === 'update') {
                if (await reviewApi.updateReview(id, data, token) !== null) {
                    throw new Error('Phản hồi cập nhật đánh giá không đúng hợp đồng.')
                }
            } else {
                if (await reviewApi.deleteReview(id, token) !== null) {
                    throw new Error('Phản hồi xóa đánh giá không đúng hợp đồng.')
                }
            }
            if (tokenNow() !== token) return
            resetForm()
            showStatus(actionStatus, 'success', kind === 'create' ? 'Đã gửi đánh giá.'
                : kind === 'update' ? 'Đã cập nhật đánh giá.' : 'Đã xóa đánh giá.')
            await refresh()
        } catch (error) {
            if (tokenNow() !== token) return
            if (error.status === 0 || error.status >= 500 || error.error === 'INVALID_RESPONSE'
                    || typeof error.status !== 'number' || error.name === 'AbortError') {
                uncertain = true
                resetForm()
                showStatus(actionStatus, 'error', 'Chưa xác định thao tác đã thành công hay chưa. '
                    + 'Hệ thống sẽ tải lại dữ liệu, không tự gửi lại yêu cầu. Hãy kiểm tra trước khi tiếp tục.')
                await refresh()
            } else {
                showStatus(actionStatus, 'error', error.message || 'Thao tác bị từ chối.')
                if (error.status === 404 || error.error === 'DUPLICATE_RESOURCE') {
                    resetForm()
                    await refresh()
                }
            }
        } finally {
            busy = false
            // Phiên có thể đã đổi sau khi request cũ được gửi. Không đưa dữ liệu riêng tư cũ vào UI.
            if (tokenNow() !== token) await refresh()
            render()
        }
    }

    form.addEventListener('submit', event => {
        event.preventDefault()
        if (!canWrite() || busy || loading || uncertain) return
        const diem = Number(score.value)
        if (!Number.isInteger(diem) || diem < 1 || diem > 5) {
            showStatus(actionStatus, 'error', 'Điểm phải là số nguyên từ 1 đến 5.')
            return
        }
        const data = { diem, noiDung: text.value }
        mutate(editId ? 'update' : 'create', editId, data)
    })
    cancel.addEventListener('click', () => { resetForm(); render() })
    reload.addEventListener('click', () => { resetForm(); refresh() })
    resume.addEventListener('click', () => {
        if (!canWrite() || busy || loading || !uncertain) return
        if (!window.confirm('Kết quả yêu cầu trước có thể chưa chắc chắn. Bạn đã kiểm tra danh sách mới và muốn tiếp tục?')) return
        uncertain = false
        clearStatus(actionStatus)
        render()
    })
    window.addEventListener('auth:changed', () => {
        ++sequence
        readController?.abort()
        verifiedToken = null
        loaded = false
        reviews = []
        uncertain = false
        resetForm()
        form.hidden = true
        list.replaceChildren()
        clearStatus(actionStatus)
        // Không đọc lại phiên trong callback đồng bộ của getSession().
        queueMicrotask(() => refresh())
    })
    renderSummary(initialMovie)
    // Chi tiết phim vừa được tải ở initPage; không cần gọi lại lần đầu.
    refresh({ stats: false })
}
