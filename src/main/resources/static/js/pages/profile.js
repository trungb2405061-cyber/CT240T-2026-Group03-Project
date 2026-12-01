import { initLayout } from '../components/layout.js'

import {
    showStatus,
    clearStatus,
} from '../components/statusMessage.js'

import { userApi } from '../api/userApi.js'

import { getSession } from '../auth/auth.js'

import {
    requireAuth,
} from '../auth/authGuard.js'

import {
    readProfileForm,
    fillProfileForm,
    validateProfile,
    setBirthDateLimit,
    setFormBusy,
    getRoleLabel,
    getAccountStatusLabel,
    getApiErrorMessage,
} from '../utils/accountUtils.js'


// ========================================
// CÁC PHẦN TỬ GIAO DIỆN
// ========================================

const form =
    document.getElementById('profile-form')

const statusElement =
    document.getElementById('page-status')

const profileContent =
    document.getElementById('profile-content')

const resetButton =
    document.getElementById('reset-profile')

const retryButton =
    document.getElementById('retry-profile')


// ========================================
// TRẠNG THÁI TRANG
// ========================================

let currentProfile = null

let pageToken = null

let loading = false

let submitting = false


/**
 * Gán nội dung văn bản an toàn cho phần tử HTML.
 */
function setText(id, value) {

    const element =
        document.getElementById(id)

    if (element) {

        element.textContent =
            String(value ?? '')
    }
}


/**
 * Kiểm tra dữ liệu hồ sơ có khớp phiên hiện tại.
 */
function matchesSession(profile, session) {
    return Boolean(profile && session
        && profile.maTaiKhoan === session.maTaiKhoan
        && profile.vaiTro === session.vaiTro
        && profile.trangThaiTaiKhoan === 'HOAT_DONG')
}


/**
 * Hiển thị dữ liệu hồ sơ.
 */
function renderProfile(profile) {

    currentProfile = profile


    // ========================================
    // THÔNG TIN TÀI KHOẢN
    // ========================================

    const name =
        profile.hoTen || 'Người dùng'

    const initial =
        Array.from(name.trim())[0] || '?'

    setText(
        'profile-avatar',
        initial.toUpperCase()
    )

    setText('profile-name', name)

    setText(
        'profile-email',
        profile.email
    )

    setText(
        'profile-id',
        profile.maTaiKhoan
    )

    setText(
        'profile-role',
        getRoleLabel(profile.vaiTro)
    )

    setText(
        'profile-status',
        getAccountStatusLabel(
            profile.trangThaiTaiKhoan
        )
    )

    const accountStatus =
        document.getElementById('profile-status')

    accountStatus.classList.toggle(

        'profile-active',

        profile.trangThaiTaiKhoan === 'HOAT_DONG'
    )


    // ========================================
    // ĐIỂM TÍCH LŨY
    // ========================================

    const pointsRow =
        document.getElementById('profile-points-row')

    const showPoints = (

        profile.vaiTro === 'KHACH_HANG' &&

        profile.diemTichLuy !== null &&

        profile.diemTichLuy !== undefined
    )

    pointsRow.hidden = !showPoints

    if (showPoints) {

        setText(
            'profile-points',
            `${profile.diemTichLuy} điểm`
        )

    } else {

        setText('profile-points', '')
    }


    // ========================================
    // ĐIỀN DỮ LIỆU BIỂU MẪU
    // ========================================

    fillProfileForm(
        form,
        profile
    )
}


/**
 * Tải dữ liệu hồ sơ từ backend.
 */
async function loadProfile() {

    if (loading || submitting) {
        return
    }

    const requestToken = getSession()?.accessToken
    loading = true

    profileContent.hidden = true

    retryButton.hidden = true

    currentProfile = null

    pageToken = null

    setFormBusy(form, true)

    showStatus(
        statusElement,
        'loading',
        'Đang tải hồ sơ cá nhân...'
    )

    try {

        // Cho phép cả KHACH_HANG và QUAN_LY.
        const session =
            await requireAuth()

        if (!session) {

            // Cho phép thử lại nếu lỗi kết nối nhưng phiên cục bộ vẫn tồn tại.
            retryButton.hidden =
                !getSession()

            return
        }

        const token =
            session.accessToken

        const profile =
            await userApi.getProfile(token)

        const activeSession =
            getSession()

        // Không hiển thị dữ liệu của phiên cũ.
        if (
            !activeSession ||
            activeSession.accessToken !== token
        ) {

            return
        }

        if (
            !matchesSession(
                profile,
                activeSession
            )
        ) {

            throw new Error(
                'Thông tin hồ sơ không khớp với phiên đăng nhập.'
            )
        }

        pageToken = token

        renderProfile(profile)

        clearStatus(statusElement)

        profileContent.hidden = false

        setFormBusy(form, false)

    } catch (error) {
        if (getSession()?.accessToken !== requestToken) return

        showStatus(
            statusElement,
            'error',
            getApiErrorMessage(
                error,
                'Không thể tải hồ sơ cá nhân.'
            )
        )

        retryButton.hidden =
            !getSession()

    } finally {

        loading = false
    }
}


/**
 * Xử lý cập nhật hồ sơ.
 */
async function handleUpdateProfile(event) {

    event.preventDefault()

    if (
        loading ||
        submitting ||
        !currentProfile
    ) {

        return
    }
    const requestToken = pageToken
    if (!requestToken || getSession()?.accessToken !== requestToken) return
    clearStatus(statusElement)

    const formData =
        new FormData(form)

    const profileData =
        readProfileForm(formData)

    const validationError =
        validateProfile(profileData)

    if (validationError) {

        showStatus(
            statusElement,
            'error',
            validationError
        )

        return
    }

    submitting = true

    setFormBusy(
        form,
        true,
        'Đang lưu...'
    )

    try {

        // Kiểm tra lại phiên trước thao tác cập nhật.
        const session =
            await requireAuth()

        if (!session) {
            return
        }

        const token =
            session.accessToken

        if (token !== requestToken) {

            profileContent.hidden = true

            retryButton.hidden = false

            showStatus(
                statusElement,
                'error',
                'Phiên đăng nhập đã thay đổi. Vui lòng tải lại hồ sơ.'
            )

            return
        }

        const updatedProfile =
            await userApi.updateProfile(
                profileData,
                token
            )

        const activeSession =
            getSession()

        if (
            !activeSession ||
            activeSession.accessToken !== token
        ) {

            return
        }

        if (
            !matchesSession(
                updatedProfile,
                activeSession
            )
        ) {

            profileContent.hidden = true

            retryButton.hidden = false

            throw new Error(
                'Dữ liệu phản hồi không khớp với tài khoản hiện tại.'
            )
        }

        // Cập nhật từ AccountResponse thực tế.
        renderProfile(updatedProfile)

        showStatus(
            statusElement,
            'success',
            'Cập nhật hồ sơ thành công.'
        )

    } catch (error) {
        if (getSession()?.accessToken !== requestToken) return

        if (
            error.status === 409 &&
            error.error === 'DUPLICATE_RESOURCE'
        ) {

            showStatus(
                statusElement,
                'error',
                'Địa chỉ email đã được sử dụng bởi tài khoản khác.'
            )

        } else {

            showStatus(
                statusElement,
                'error',
                getApiErrorMessage(
                    error,
                    'Không thể cập nhật hồ sơ.'
                )
            )
        }

    } finally {
        submitting = false
        if (getSession()?.accessToken === requestToken) {
            setFormBusy(form, false)
        }
    }
}


/**
 * Khôi phục dữ liệu đã lưu gần nhất.
 */
function handleResetProfile() {

    if (!currentProfile || submitting) {
        return
    }

    fillProfileForm(
        form,
        currentProfile
    )

    clearStatus(statusElement)
}


/**
 * Khởi tạo trang hồ sơ.
 */
function initPage() {

    initLayout()
    window.addEventListener('auth:changed', () => {
        currentProfile = null
        pageToken = null
        profileContent.hidden = true
        retryButton.hidden = true
        fillProfileForm(form, {})
        setFormBusy(form, true)
    })

    setBirthDateLimit(form)

    form.addEventListener(
        'submit',
        handleUpdateProfile
    )

    resetButton.addEventListener(
        'click',
        handleResetProfile
    )

    retryButton.addEventListener(
        'click',
        loadProfile
    )

    loadProfile()
}


initPage()