/**
 * Các trường dữ liệu hồ sơ được backend cho phép cập nhật.
 */
const PROFILE_FIELDS = [

    'hoTen',

    'email',

    'soDienThoai',

    'ngaySinh',

    'diaChi',

    'gioiTinh',
]


/**
 * Lấy giá trị chuỗi từ FormData.
 */
export function getFormValue(formData, name) {

    return String(
        formData.get(name) ?? ''
    )
}


/**
 * Chuyển chuỗi tùy chọn rỗng thành null.
 */
function optionalValue(value) {

    const normalized = value.trim()

    return normalized || null
}


/**
 * Đọc dữ liệu biểu mẫu hồ sơ.
 *
 * Kết quả đúng cấu trúc UpdateProfileRequest.
 */
export function readProfileForm(formData) {

    return {

        hoTen:
            getFormValue(formData, 'hoTen').trim(),

        email:
            getFormValue(formData, 'email').trim(),

        soDienThoai:
            getFormValue(formData, 'soDienThoai')
                .replace(/\s+/g, ''),

        ngaySinh:
            optionalValue(
                getFormValue(formData, 'ngaySinh')
            ),

        diaChi:
            optionalValue(
                getFormValue(formData, 'diaChi')
            ),

        gioiTinh:
            optionalValue(
                getFormValue(formData, 'gioiTinh')
            ),
    }
}


/**
 * Điền dữ liệu hồ sơ vào biểu mẫu.
 */
export function fillProfileForm(form, profile) {

    for (const field of PROFILE_FIELDS) {

        const input =
            form.elements.namedItem(field)

        if (input) {

            input.value =
                profile[field] ?? ''
        }
    }
}


/**
 * Lấy ngày hiện tại theo giờ địa phương.
 */
function getLocalToday() {

    const today = new Date()

    const year = today.getFullYear()

    const month = String(
        today.getMonth() + 1
    ).padStart(2, '0')

    const day = String(
        today.getDate()
    ).padStart(2, '0')

    return `${year}-${month}-${day}`
}


/**
 * Giới hạn ngày sinh không nằm trong tương lai.
 */
export function setBirthDateLimit(form) {

    const input =
        form.elements.namedItem('ngaySinh')

    if (input) {

        input.max = getLocalToday()
    }
}


/**
 * Kiểm tra định dạng email tương ứng với backend.
 */
export function isValidEmail(email) {

    const pattern =
        /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/

    return pattern.test(email)
}


/**
 * Kiểm tra thông tin hồ sơ.
 *
 * Trả thông báo lỗi hoặc null nếu hợp lệ.
 */
export function validateProfile(profile) {

    if (!profile.hoTen) {

        return 'Họ và tên không được để trống.'
    }

    if (!isValidEmail(profile.email)) {

        return 'Địa chỉ email không hợp lệ.'
    }

    const phonePattern =
        /^(0[0-9]{9}|\+84[0-9]{9})$/

    if (!phonePattern.test(profile.soDienThoai)) {

        return 'Số điện thoại phải gồm 10 chữ số bắt đầu bằng 0 hoặc sử dụng mã +84.'
    }

    if (
        profile.ngaySinh &&
        profile.ngaySinh > getLocalToday()
    ) {

        return 'Ngày sinh không được nằm trong tương lai.'
    }

    return null
}


/**
 * Kiểm tra mật khẩu mới.
 */
export function validateNewPassword(password) {

    if (!password.trim()) {

        return 'Mật khẩu không được để trống.'
    }

    if (password.length < 8) {

        return 'Mật khẩu phải có ít nhất 8 ký tự.'
    }

    return null
}


/**
 * Hiển thị tên vai trò.
 */
export function getRoleLabel(role) {

    const labels = {

        KHACH_HANG: 'Khách hàng',

        QUAN_LY: 'Quản lý',
    }

    return labels[role] || 'Không xác định'
}


/**
 * Hiển thị trạng thái tài khoản.
 */
export function getAccountStatusLabel(status) {

    const labels = {

        HOAT_DONG: 'Đang hoạt động',

        TAM_KHOA: 'Tạm khóa',

        NGUNG_HOAT_DONG: 'Ngừng hoạt động',
    }

    return labels[status] || 'Không xác định'
}


/**
 * Lấy thông báo lỗi API phù hợp.
 */
export function getApiErrorMessage(
    error,
    fallback = 'Thao tác không thành công.'
) {

    if (
        error.status === 401 &&
        error.error === 'UNAUTHENTICATED'
    ) {

        return 'Phiên đăng nhập không còn hợp lệ. Vui lòng đăng nhập lại.'
    }

    if (error.status === 403) {

        return 'Bạn không có quyền thực hiện chức năng này.'
    }

    if (error.error === 'NETWORK_ERROR') {

        return 'Không thể kết nối đến máy chủ. Vui lòng thử lại.'
    }

    return error.message || fallback
}


/**
 * Vô hiệu hóa biểu mẫu trong khi gửi request.
 */
export function setFormBusy(
    form,
    busy,
    busyText = 'Đang xử lý...'
) {

    const fieldset =
        form.querySelector('fieldset')

    const submitButton =
        form.querySelector('button[type="submit"]')

    if (fieldset) {

        fieldset.disabled = busy
    }

    if (submitButton) {

        if (
            submitButton.dataset.originalText === undefined
        ) {

            submitButton.dataset.originalText =
                submitButton.textContent.trim()
        }

        submitButton.disabled = busy

        submitButton.textContent = busy
            ? busyText
            : submitButton.dataset.originalText
    }
}


/**
 * Thông báo được phép hiển thị tại trang đăng nhập.
 *
 * Không hiển thị trực tiếp nội dung tùy ý từ URL.
 */
export function getLoginNotice() {

    const params =
        new URLSearchParams(window.location.search)

    const notice = params.get('notice')

    const notices = {

        'registered': {

            type: 'success',

            message:
                'Đăng ký thành công. Bạn có thể đăng nhập ngay.',
        },

        'logout-success': {

            type: 'success',

            message:
                'Bạn đã đăng xuất thành công.',
        },

        'logout-uncertain': {

            type: 'info',

            message:
                'Đã đăng xuất trên trình duyệt, nhưng chưa xác nhận được việc thu hồi token tại máy chủ.',
        },

        'session-expired': {

            type: 'info',

            message:
                'Phiên đăng nhập không còn hiệu lực. Vui lòng đăng nhập lại.',
        },

        'login-required': {

            type: 'info',

            message:
                'Vui lòng đăng nhập để tiếp tục.',
        },

        'password-changed': {

            type: 'success',

            message:
                'Đổi mật khẩu thành công. Vui lòng đăng nhập lại bằng mật khẩu mới.',
        },
    }

    return Object.hasOwn(notices, notice)
        ? notices[notice]
        : null
}