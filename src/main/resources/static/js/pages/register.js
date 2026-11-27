import { initLayout } from '../components/layout.js'

import {
    showStatus,
    clearStatus,
} from '../components/statusMessage.js'

import { authApi } from '../api/authApi.js'

import { getSession } from '../auth/auth.js'

import {
    getSafeReturnTo,
    buildLoginUrl,
} from '../auth/authGuard.js'

import {
    getFormValue,
    readProfileForm,
    validateProfile,
    validateNewPassword,
    setBirthDateLimit,
    setFormBusy,
    getApiErrorMessage,
} from '../utils/accountUtils.js'


const form =
    document.getElementById('register-form')

const statusElement =
    document.getElementById('page-status')

const loginLink =
    document.getElementById('login-link')

const params =
    new URLSearchParams(window.location.search)

const returnTo =
    getSafeReturnTo(params.get('returnTo'))


let submitting = false


/**
 * Xử lý đăng ký tài khoản.
 */
async function handleRegister(event) {

    event.preventDefault()

    if (submitting) {
        return
    }

    clearStatus(statusElement)

    // Đọc dữ liệu trước khi vô hiệu hóa fieldset.
    const formData = new FormData(form)

    const profile =
        readProfileForm(formData)

    const password =
        getFormValue(formData, 'matKhau')

    const confirmPassword =
        getFormValue(
            formData,
            'xacNhanMatKhau'
        )


    // ========================================
    // KIỂM TRA DỮ LIỆU
    // ========================================

    const validationError =
        validateProfile(profile) ||

        validateNewPassword(password) ||

        (
            password !== confirmPassword
                ? 'Mật khẩu xác nhận không khớp.'
                : null
        )

    if (validationError) {

        showStatus(
            statusElement,
            'error',
            validationError
        )

        return
    }


    // ========================================
    // TẠO REQUEST DTO
    // ========================================

    const registerData = {

        ...profile,

        matKhau: password,
    }


    // ========================================
    // GỌI API ĐĂNG KÝ
    // ========================================

    submitting = true

    setFormBusy(
        form,
        true,
        'Đang đăng ký...'
    )

    try {

        await authApi.register(registerData)

        form.reset()

        window.location.replace(
            buildLoginUrl(
                returnTo,
                'registered'
            )
        )

    } catch (error) {

        if (
            error.status === 409 &&
            error.error === 'DUPLICATE_RESOURCE'
        ) {

            showStatus(
                statusElement,
                'error',
                'Địa chỉ email đã được sử dụng.'
            )

        } else {

            showStatus(
                statusElement,
                'error',
                getApiErrorMessage(
                    error,
                    'Không thể đăng ký tài khoản.'
                )
            )
        }

    } finally {

        submitting = false

        setFormBusy(form, false)
    }
}


/**
 * Khởi tạo trang.
 */
function initPage() {

    initLayout()

    // Người dùng đã có phiên thì sử dụng hồ sơ hoặc đăng xuất trước khi đăng ký tài khoản khác.
    if (getSession()) {

        window.location.replace(
            '/pages/profile.html'
        )

        return
    }

    setBirthDateLimit(form)

    // Giữ lại trang cần quay về nếu đăng ký từ luồng yêu cầu đăng nhập để đặt vé.
    loginLink.href =
        buildLoginUrl(returnTo)

    form.addEventListener(
        'submit',
        handleRegister
    )

    setFormBusy(form, false)
}


initPage()