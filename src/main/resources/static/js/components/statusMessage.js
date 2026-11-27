/**
 * Các trạng thái và thông báo mặc định.
 */
const defaultMessages = {
    loading: 'Đang tải dữ liệu...',
    empty: 'Không có dữ liệu.',
    error: 'Đã xảy ra lỗi.',
    success: 'Thao tác thành công.',
    info: 'Thông tin hệ thống.',
}

/**
 * Hiển thị thông báo trạng thái.
 *
 * @param {HTMLElement} element
 * @param {string} type
 * @param {string} message
 */
export function showStatus(
    element,
    type = 'info',
    message
) {

    if (!element) {
        return
    }

    // Kiểm tra loại thông báo hợp lệ.
    const validType = Object.hasOwn(
        defaultMessages,
        type
    )
        ? type
        : 'info'

    element.replaceChildren()

    element.className =
        `status-message status-${validType}`

    element.hidden = false

    element.setAttribute(
        'role',
        validType === 'error'
            ? 'alert'
            : 'status'
    )

    // Thêm biểu tượng loading khi đang tải.
    if (validType === 'loading') {

        const spinner = document.createElement('span')

        spinner.className = 'loading-spinner'

        spinner.setAttribute(
            'aria-hidden',
            'true'
        )

        element.append(spinner)
    }

    // Sử dụng textContent để hiển thị văn bản an toàn.
    const messageElement =
        document.createElement('span')

    messageElement.textContent =
        message ?? defaultMessages[validType]

    element.append(messageElement)
}

/**
 * Xóa thông báo trạng thái.
 *
 * @param {HTMLElement} element
 */
export function clearStatus(element) {

    if (!element) {
        return
    }

    element.replaceChildren()
    element.className = ''
    element.hidden = true
    element.removeAttribute('role')
}