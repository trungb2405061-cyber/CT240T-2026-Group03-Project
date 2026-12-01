import { initLayout } from '../components/layout.js'

import {
    showStatus,
    clearStatus,
} from '../components/statusMessage.js'

import { login, getSession, verifySession } from '../auth/auth.js'

import {
    getSafeReturnTo,
    getLoginDestination,
} from '../auth/authGuard.js'

import {
    getFormValue,
    isValidEmail,
    setFormBusy,
    getApiErrorMessage,
    getLoginNotice,
} from '../utils/accountUtils.js'


const form =
    document.getElementById('login-form')

const statusElement =
    document.getElementById('page-status')

const registerLink =
    document.getElementById('register-link')

const params =
    new URLSearchParams(window.location.search)

const returnTo =
    getSafeReturnTo(params.get('returnTo'))


let submitting = false


/**
 * Xử lý biểu mẫu đăng nhập.
 */
async function handleLogin(event) {

    event.preventDefault()

    if (submitting) {
        return
    }

    clearStatus(statusElement)

    const formData = new FormData(form)

    const email =
        getFormValue(formData, 'email').trim()

    const password =
        getFormValue(formData, 'matKhau')


    // ========================================
    // KIỂM TRA DỮ LIỆU
    // ========================================

    if (!isValidEmail(email)) {

        showStatus(
            statusElement,
            'error',
            'Địa chỉ email không hợp lệ.'
        )

        return
    }

    if (!password.trim()) {

        showStatus(
            statusElement,
            'error',
            'Vui lòng nhập mật khẩu.'
        )

        return
    }


    // ========================================
    // GỌI API ĐĂNG NHẬP
    // ========================================

    submitting = true

    setFormBusy(
        form,
        true,
        'Đang đăng nhập...'
    )

    try {

        const session = await login({

            email,

            matKhau: password,
        })

        const destination =
            getLoginDestination(
                session.vaiTro,
                returnTo
            )

        form.reset()

        window.location.replace(destination)

    } catch (error) {

        if (
            error.status === 401 &&
            error.error === 'INVALID_CREDENTIALS'
        ) {

            showStatus(
                statusElement,
                'error',
                'Email hoặc mật khẩu không chính xác.'
            )

        } else {

            showStatus(
                statusElement,
                'error',
                getApiErrorMessage(
                    error,
                    'Không thể đăng nhập.'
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
async function initPage() {

    initLayout()

    const existingSession = getSession()

    if (existingSession) {
        try {
            const active = await verifySession(existingSession)
            if (active && getSession()?.accessToken === active.accessToken) {
                window.location.replace(getLoginDestination(active.vaiTro, returnTo))
                return
            }
            if (getSession()) return
        } catch (error) {
            if (getSession()?.accessToken === existingSession.accessToken) {
                showStatus(statusElement, 'error',
                    'Không thể xác minh phiên hiện tại. Vui lòng tải lại trang hoặc đăng xuất.')
                return
            }
            if (getSession()) return
        }
    }

    // Hiển thị thông báo từ đăng ký, đăng xuất, đổi mật khẩu hoặc hết hạn phiên.
    const notice = getLoginNotice()

    if (notice) {

        showStatus(
            statusElement,
            notice.type,
            notice.message
        )
    }

    // Giữ returnTo khi người dùng chưa có tài khoản.
    if (returnTo) {

        const registerParams =
            new URLSearchParams()

        registerParams.set(
            'returnTo',
            returnTo
        )

        registerLink.href =
            `/pages/register.html?${registerParams}`
    }

    form.addEventListener(
        'submit',
        handleLogin
    )

    setFormBusy(form, false)
}

initPage()