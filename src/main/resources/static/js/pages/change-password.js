import { initLayout } from '../components/layout.js'

import {
    showStatus,
    clearStatus,
} from '../components/statusMessage.js'

import { userApi } from '../api/userApi.js'

import {
    getSession,
    clearSession,
} from '../auth/auth.js'

import {
    requireAuth,
    buildLoginUrl,
} from '../auth/authGuard.js'

import {
    getFormValue,
    validateNewPassword,
    setFormBusy,
    getApiErrorMessage,
} from '../utils/accountUtils.js'


const form =
    document.getElementById('password-form')

const statusElement =
    document.getElementById('page-status')


let submitting = false

let pageToken = null


/**
 * Xử lý biểu mẫu đổi mật khẩu.
 */
async function handleChangePassword(event) {

    event.preventDefault()

    if (submitting) {
        return
    }

    const requestToken = pageToken
    if (!requestToken || getSession()?.accessToken !== requestToken) return
    clearStatus(statusElement)

    const formData =
        new FormData(form)

    const oldPassword =
        getFormValue(
            formData,
            'matKhauCu'
        )

    const newPassword =
        getFormValue(
            formData,
            'matKhauMoi'
        )

    const confirmPassword =
        getFormValue(
            formData,
            'xacNhanMatKhauMoi'
        )


    // ========================================
    // KIỂM TRA DỮ LIỆU
    // ========================================

    let validationError = null

    if (!oldPassword.trim()) {

        validationError =
            'Vui lòng nhập mật khẩu hiện tại.'

    } else {

        validationError =
            validateNewPassword(newPassword)
    }

    if (
        !validationError &&
        oldPassword === newPassword
    ) {

        validationError =
            'Mật khẩu mới phải khác mật khẩu hiện tại.'
    }

    if (
        !validationError &&
        newPassword !== confirmPassword
    ) {

        validationError =
            'Mật khẩu xác nhận không khớp.'
    }

    if (validationError) {

        showStatus(
            statusElement,
            'error',
            validationError
        )

        return
    }


    // ========================================
    // GỌI API ĐỔI MẬT KHẨU
    // ========================================

    submitting = true

    setFormBusy(
        form,
        true,
        'Đang đổi mật khẩu...'
    )

    try {

        const session =
            await requireAuth()

        if (!session) {
            return
        }

        const token =
            session.accessToken

        if (token !== requestToken) {

            form.hidden = true

            showStatus(
                statusElement,
                'error',
                'Phiên đăng nhập đã thay đổi. Vui lòng tải lại trang.'
            )

            return
        }

        const passwordData = {

            matKhauCu: oldPassword,

            matKhauMoi: newPassword,
        }

        await userApi.changePassword(
            passwordData,
            token
        )
        if (getSession()?.accessToken !== requestToken) return

        // Backend trả HTTP 204 và đã thu hồi tất cả token của tài khoản.
        form.reset()

        clearSession(
            token,
            'password-changed'
        )

        window.location.replace(
            buildLoginUrl(
                null,
                'password-changed'
            )
        )

    } catch (error) {
        if (getSession()?.accessToken !== requestToken) return

        if (
            error.status === 401 &&
            error.error === 'INVALID_CREDENTIALS'
        ) {

            showStatus(
                statusElement,
                'error',
                'Mật khẩu hiện tại không chính xác.'
            )

        } else {

            showStatus(
                statusElement,
                'error',
                getApiErrorMessage(
                    error,
                    'Không thể đổi mật khẩu.'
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
 * Khởi tạo trang đổi mật khẩu.
 */
async function initPage() {

    initLayout()
    window.addEventListener('auth:changed', () => {
        pageToken = null
        form.reset()
        form.hidden = true
        setFormBusy(form, true)
    })

    showStatus(
        statusElement,
        'loading',
        'Đang kiểm tra phiên đăng nhập...'
    )

    const session =
        await requireAuth()

    if (!session) {
        return
    }

    // Bảo đảm phiên chưa thay đổi trong lúc xác minh.
    if (
        getSession()?.accessToken !==
        session.accessToken
    ) {

        return
    }

    pageToken =
        session.accessToken

    form.addEventListener(
        'submit',
        handleChangePassword
    )

    clearStatus(statusElement)

    form.hidden = false

    setFormBusy(form, false)
}


initPage()